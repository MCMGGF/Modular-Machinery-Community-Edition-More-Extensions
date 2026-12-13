---
name: mmceme-authoring
description: "为 Minecraft 1.12.2 的 MMCE 更多扩展（MMCEME，原 MMCEGE / MMCE GUI Edit）编写、修改和排查整合包 JSON、Forge cfg 与 CraftTweaker ZS。用于 mmce_gui_ext 控制器、字体与换行、工厂线程槽、模态窗口、动态仪表、按钮和虚拟数据端口、自定义仓口、ME 混合总线、Long 配方及额外并行等级。纯 MMCE 结构和普通配方无需加载。"
---

# MMCE 更多扩展写法

独立使用时，将 [Skill 仓库](https://github.com/MCMGGF/mmceme-authoring) 克隆到整合包项目的 `.agents/skills/mmceme-authoring/`。[模组仓库](https://github.com/MCMGGF/Modular-Machinery-Community-Edition-More-Extensions) 在同一路径内置了一份。其他 AI 可直接读取本文件，再按任务打开下方参考页。

适用于 Minecraft 1.12.2、Forge / Cleanroom、Modular Machinery Community Edition（KasumiNova 分支）和 Mekanism。先核对实际 JAR 的 `mcmod.info`。`1.4.2-beta.1` 入口常量仍为 `1.4.1`。

| 目标版本 | 可用写法和约束 |
| --- | --- |
| `1.4.1` | 控制器、动态显示、仓口、经典 ME 总线、实验性 Long V2、静态并行等级。混合输出省略容量卡槽 |
| `1.4.2-beta.1` | 增加仓口爆炸掉落数据与 Cleanroom Mixin 修复。输出容量卡限制同上 |
| `1.4.2` | 混合输出支持容量卡。Long 数量修正、AE 断网重试、旧气体存档迁移见对应参考页 |
| `1.5.0` | 新增嵌套文字样式、工厂线程槽、模态窗口选项和三类 ME 总线的外链样式 |

## 从需求定位写法

只读本次所需的参考页。`assets/config` 和 `assets/scripts` 对应通用写法，`assets/1.5.0/config` 单独提供 1.5.0 的新增写法。把选中的 `config` 内容合入实例同名路径，模板各自独立，按需要选取。以用户的机器注册名、脚本和资源为准。

| 要做什么 | 入口 |
| --- | --- |
| 给现有机器加界面、翻页、子窗口、热键、槽位，调整工厂队列 | [控制器与布局](references/controller.md) |
| 1.5.0 文字样式、ME 外链样式、工厂线程槽、模态点击与拖动 | [1.5.0 界面写法](references/gui-1.5.md) |
| 按钮事件、滑块、Smart Interface、DataPort、动态文本、ZS 回写 | [交互与脚本](references/events.md) |
| 配方进度、温度条、仪表盘、曲线、数值换图、PNG 动画 | [动态显示](references/visuals.md) |
| JSON 注册物品、流体、气体、能量或复合仓口，自定义滚动槽位、分级外观 | [仓口与外观](references/hatches.md) |
| ME 物品输入、混合输入与输出、容量卡 | [AE2 总线](references/ae.md) |
| 超过 int 的配方、静态并行等级、兼容边界 | [Long 与并行](references/recipes.md) |
| 下游 Java 附属接入、追踪解析类或定位配置失效 | [源码与排查](references/integration.md) |

## 先确定落点

1. 读目标实例 `mods/`、`config/mmceguiext/client.cfg` 和现有机器 JSON 的 `registryname`。确认普通控制器或集成控制器、是否联机、已有同名样式和脚本。仅写示例时可沿用 `demo_press`，明确需要替换的名字。
2. 改界面优先复用现有定义。独立样式放 `config/mmceguiext/styles/`，也能把 `mmce_gui_ext` 合入 `config/modularmachinery/machinery/` 中原有机器根对象。样式文件只负责绑定已有机器。保留 `parts`、注册名和既有交互，向原数组合并新增条目。无需改 MMCE 本体。
3. 区分四种标识。模组和方块域为 `mmceguiext`，机器扩展节点为 `mmce_gui_ext`，ZS 包为 `mods.mmceguiext`，运行时指令前缀为 `mmcege:`。机器、方块和资源贴图可来自不同域。
4. 对新配置用 UTF-8 严格 JSON，避免注释、重复键和尾逗号。扩展文件上限由 `general` 中的 `I:maxGuiConfigFileSizeMiB` 控制，默认 8，范围 1–64。`*.var.json` 会被机器样式扫描跳过。仓口、总线、容量卡只读取各自目录直属的 `.json`，不要再套子目录。

## 按需开关

Forge 会把嵌套配置类别写成小写。下表是 `config/mmceguiext/client.cfg` 中 `general { ... }` 内的条目，保留实例生成的分组和其余值。按需把对应布尔量写成 `B:字段名=true`。

| 分组 | 字段 | 默认值 |
| --- | --- | --- |
| `general` 自身 | `enabled`，界面替换总开关 | true |
| `machinecontroller` / `factorycontroller` | `replaceGui` | true |
| `customcontent` | `enableCustomHatches` / `enableCustomAEBuses` | 各 false |
| `experimental` | `enableLongFluidGasRequirements` / `enableCustomParallelControllerTiers` | 各 false |

注册方块、改实验开关或并行等级后完整重启。联机时同服同端对齐注册定义、依赖和相关开关。带交互的样式与子窗口也要给服务端读取，按钮及编辑键有服务端校验。客户端加载材质，使用 `.zs` 时安装 CraftTweaker。

## 最快上手

打开 [普通控制器样式](assets/config/mmceguiext/styles/demo_press.json)、[配套脚本](assets/scripts/demo_press.zs) 和 [子窗口](assets/config/mmceguiext/subgui/demo_help.json)。将三处的 `demo_press` 改为已有机器的注册路径。点击一次计数应加一，拖动滑块应改变绿色填充，切页可调参数，按 H 打开说明。只需要无脚本界面时移除 `event` 按钮和对应显示，保留原生配方进度或滑块联动。

交付时给出实际文件落点、替换项、依赖与开关，说明怎样观察结果。缺失的注册名、贴图和数据生产者要点明。可在 Skill 根目录运行下列只读检查，也可把 `assets` 换成待交付目录或多个具体 JSON 文件。

```sh
python -X utf8 scripts/check.py assets --target 1.5.0 --zs assets/scripts/demo_press.zs
python -X utf8 scripts/check.py assets/config --target 1.4.2 --zs assets/scripts/demo_press.zs
```

`--target` 选上表中的版本，默认 `1.5.0`。检查器覆盖严格 JSON、文字和线程槽、模态选项、输出容量卡的版本限制、部分字段与索引、Long 数量、子窗口引用等。可选 `--zs` 对照脚本内直接注册的机器名和按钮 ID，支持重复传入。遇到旧别名、动态脚本或外部定义，先用目标版本解析逻辑复核提示。另查 `logs/latest.log`、`crafttweaker.log`、界面和实际配方收发，按实际完成的验证报告结果。
