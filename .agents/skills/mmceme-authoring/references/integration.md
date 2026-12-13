# 版本复核和下游接入

复核基线为 `MCMGGF/Modular-Machinery-Community-Edition-More-Extensions` 的 `3c149a8`、`b12ba49`、`47c4f20` 和 1.5.0 的 `0b4f44f`。本页 Java 符号相对于 `src/main/java/com/fushu/mmceguiext/`。读取目标版本字段时优先追到实际消费位置，确认 JSON 解析、客户端渲染与服务端行为都实现。旧示例可能含注释、空 `parts`、缺失的演示贴图或仅在额外脚本扩展下可用的方法。

## 按症状定位

| 症状 | 先查什么 | 代码入口 |
| --- | --- | --- |
| GUI 保持原样 | `enabled`、`replaceGui`、实际控制器类型、机器注册名、样式覆盖条件、有无 `.var.json` 后缀 | `client/ClientGuiEventHandler`、`client/config/MachineGuiStyleParser`、`MachineGuiStyleManager` |
| 独立窗口打不开 | 子窗口路径、`controller`、`id`、`targetSubGui`、模式、当前页 | `client/config/SubGuiConfigLoader` |
| 按钮只在本地变化 | 服务端同机同页定义、事件 ID、`key`、`value`、容器、CT 错误 | `common/config/ControllerButtonPolicyManager`、`common/network/PktControllerButtonAction`、`PktControllerSmartInterfaceUpdate` |
| 脚本找不到方法 | 对照 `@ZenClass`、`@ZenGetter` 和 `@ZenMethod`，注意 MMCE 与 MMCEME 各自的包 | `common/integration/crafttweaker/MMCEGEEvents`、`ControllerButtonClickEvent` |
| 仪表始终为空 | 数据有没有写入和同步，`source` 是字符串还是对象，原始值与归一化阈值是否混淆 | `client/config/ProgressBarStyleSupport`、`client/gui/DynamicVisualRenderer`、两个 `Gui*ControllerResizable` |
| 注册后搜不到仓口或总线 | 开关、完整重启、重复路径、文件字节上限、AE 依赖、旧版输出端容量卡异常 | `MMCEGuiExtConfig`、`common/registry/Custom*Registry`、`common/integration/ae/AEIntegrationState` |
| 能看见仓口但机器不消费 | `parts` 里实际注册名、组件方向、槽位索引、容量和配方类型 | `common/tile/TileCustomHatch`、`common/requirement/RequirementTypeLong*`、`LongRequirementAmounts` |
| 静态等级没增加 | 完整启动日志、WhimCraft 配置冲突、等级数量 | `core/MMCEGuiExtEarlyMixinLoader`、`mixin/MixinParallelControllerData` |

样式缓存一般有 5 秒的重扫间隔，变更后等过间隔再重开界面。`novaEngCoreCompatibilityMode` 可能固定缓存，必要时完整重启。附属的控制器界面走 Forge `GuiOpenEvent`，多组件识别、配方及并行扩展还使用 Mixin。专用服务器另查客户端类误加载和双方定义是否一致。

## Forge 配置片段

目标为 `config/mmceguiext/client.cfg`。例如需要同时新增仓口和经典 ME 总线时，将相应条目合并到已有 `general` 中。`customcontent` 为 Forge 小写分组名，字段保留驼峰。仅用控制器时无需开启这两项注册。

```ini
general {
    B:enabled=true
    I:maxGuiConfigFileSizeMiB=8
    machinecontroller {
        B:replaceGui=true
    }
    factorycontroller {
        B:replaceGui=true
    }
    customcontent {
        B:enableCustomHatches=true
        B:enableCustomAEBuses=true
        B:registerGenericCustomHatch=true
    }
}
```

`registerGenericCustomHatch` 默认 true，旧存档可能引用 `mmceguiext:custom_hatch`。`customhatchtop` 控制 The One Probe 的 `showDisplayName/showDefinitionId/showItemInfo/showFluidInfo/showGasInfo/showEnergyInfo`。实验选项写法见 [Long 与并行](recipes.md)。

## 内置仓口 GUI 全局皮肤

`client.cfg` 的 `general.itembus`、`general.upgradebus`、`general.fluidhatch` 可用 `S:styleFile=bus_skin.json` 指向 `config/mmceguiext/styles/bus_skin.json`。此类文件由 `GlobalGuiStyleManager` 按文件名读取。顶层可用 `background`、`tank`、`texts`、`layers`、`defaultCharSpacing`，不同界面只消费其中部分字段。流体仓口示意如下，先准备实际的 `pack` 资源。

```json
{
  "background": {"texture": "pack:textures/gui/tank.png", "textureWidth": 176, "textureHeight": 166},
  "tank": {"x": 80, "y": 16, "width": 16, "height": 56},
  "texts": [{"x": 8, "y": 6, "value": "流体仓", "color": "404040"}]
}
```

## Java 附属按需读取

公共包前缀 `com.fushu.mmceguiext`。通过 `MMCEGuiExtApi.isApiLevelAtLeast(1)` 检查 API 等级。可选依赖先确认模组存在，将引用其类型的代码隔离在兼容类内。

- `api.gui.IMachineGuiStyleProvider#getMachineControllerGuiStyle()` 返回 `ResourceLocation`，为自有控制器指定独立样式键。同步检查服务端策略使用的机器键。
- `api.gui.MachineGuiBridge.createMachineControllerScreen(ContainerController)` 和 `createFactoryControllerScreen(ContainerFactoryController)` 返回客户端 `GuiScreen`。服务端创建匹配的容器，公共类避免直接引用 `GuiScreen`。
- `api.gui.SlotLayoutProvider#getSlotGroups()` 及 `getPlayerInventory()` 提供布局描述。为 `SlotGroupDescriptor` 使用稳定 `id`，让下游 JSON 只覆盖几何字段。槽位的实际数量、权限和 Shift 点击路径由容器实现。
- `api.machine.IMultiMachineComponentProvider#provideMachineComponents()` 返回 `Collection<MachineComponent<?>>`。`getMachineComponentGroupId()` 提供生命周期内稳定的非负组号，负值回退到首个组件的组号。

## 随附检查器

在 Skill 根运行 `python -X utf8 scripts/check.py assets --zs assets/scripts/demo_press.zs`。检查实际交付物时传入相关目录或文件，避免把整个实例的第三方 JSON 当作扩展配置。目录按模板的惯用子目录识别，单文件也可以直接指定。退出码 0 表示所检查规则通过，1 表示存在错误，2 表示用法或输入范围有误。`WARN` 提醒核对跨文件引用和兼容格式。

`--zs` 只做文本级预检，识别 `MMCEGEEvents.onControllerButtonClick("短名", …)` 与简单字符串变量，查找 `.buttonId == "字面值"` 或 `!=`。动态分派、通配处理、注释、函数封装和多行构造都要人工复核。检查器不会编译脚本、装载游戏注册表、验证贴图或执行配方。
