# 按钮、数据端口与 CraftTweaker

工作示例以 [demo_press.json](../assets/config/mmceguiext/styles/demo_press.json)、[demo_press.zs](../assets/scripts/demo_press.zs) 和 [demo_help.json](../assets/config/mmceguiext/subgui/demo_help.json) 为一组。三个文件都替换 `demo_press`。JSON 放在实例 `config/mmceguiext` 对应子目录，脚本放 `scripts/`。示例计数条到 10 格满，文字继续显示实际次数。

## 选对动作

| 目标 | `action` | 配套字段和效果 |
| --- | --- | --- |
| 修改现有参数 | `smart_set` | `key` 和数值或字符串 `value`，如 `mode` 写 `"auto"` |
| 增减参数 | `smart_add` | `key`、数值 `value`、可选 `min/max`。负数递减 |
| 自定义服务端逻辑 | `event` | 明写 `buttonId`，与 ZS `event.buttonId` 完全一致 |
| 本地跳转 | `page` / `subgui` / `close_subgui` | 见[控制器](controller.md)，无需注册服务端事件 |

可见按钮写 `x/y/width/height`、`label` 或图像。可加 `texture`、`hoverTexture`、`pressedTexture`、`disabledTexture`，搭配 `u/v`、`hoverU/V`、`pressedU/V`、`disabledU/V` 和源图尺寸。`id` 标识控件，`buttonId` 标识事件，`key` 绑定数据。新写法尽量分开命名。旧配置中的 `data_port_add/set`、`switch_state` 分别对应 `smart_add/set`、`page`。

数值按钮支持 `shiftValue`、`ctrlValue`、`ctrlShiftValue`。服务端按动作、键、基础值和修饰值匹配。`cycle` / `cycleStates` 虽可解析，客户端提交的是 `smart_set`，该版本服务端校验按 `smart_set` 查找。需要可靠的循环切换时优先用 `event` 加服务端逻辑，例如以下独立示例。

```json
{
  "buttons": [
    {"id": "next_mode", "x": 184, "y": 56, "width": 80, "height": 20,
     "label": "切换模式", "action": "event", "buttonId": "mode_next"}
  ]
}
```

```zenscript
import mods.mmceguiext.MMCEGEEvents;
import mods.mmceguiext.ControllerButtonClickEvent;

MMCEGEEvents.onControllerButtonClick("demo_press", function(event as ControllerButtonClickEvent) {
    if (event.buttonId == "mode_next") {
        val oldMode = event.getCustomFloat("mode") as int;
        event.setCustomFloat("mode", ((oldMode + 1) % 3) as float);
    }
});
```

使用 `mods.mmceguiext.ControllerButtonClickEvent`。事件提供 `controller`、`buttonId`、`customData`、`hasCustomKey(key)`、`getCustomFloat(key[, fallback])`、`setCustomFloat(key, value)`、`addCustomFloat(key, delta)` 和 `syncController()`。以上写入函数已经触发同步。复合修改可读出 `event.customData`，修改后赋回 `event.customData`。避免重复注册相同回调或在每帧渲染时扣料。

## 参数输入和读取

以下为控制器对象片段。三种控件共享 `speed`，写成机器已有键也可以。编辑框的 `virtualKey` 和滑块的 `key` 位置不同。

```json
{
  "enableSmartInterfaceEditor": true,
  "hideDefaultSmartInterfaceEditor": true,
  "smartInterfaceEditors": [
    {"id": "speed_box", "x": 186, "y": 24, "inputWidth": 64, "virtualKey": "speed",
     "title": "速度", "showTitle": true, "showInfo": false, "showControls": true}
  ],
  "sliders": [
    {"id": "speed_slider", "x": 186, "y": 90, "width": 96, "height": 12, "key": "speed",
     "min": 0, "max": 10, "step": 0.5, "value": 0, "showText": true,
     "trackColor": "66000000", "fillColor": "FF4CA3FF", "thumbColor": "FFFFFFFF"}
  ],
  "buttons": [
    {"x": 186, "y": 118, "width": 52, "height": 18, "action": "smart_add",
     "key": "speed", "value": 0.5, "shiftValue": 2, "min": 0, "max": 10, "label": "+0.5"}
  ]
}
```

竖向滑块加 `direction: "vertical"`，宽高随之调整。仅用默认编辑器可配 `smartInterfaceEditorVirtualKey`、`smartInterfaceEditorX/Y`、`smartInterfaceEditorInputWidth`。输入值要由机器逻辑读取才会影响生产。`value` 可作界面初值，不能代替服务端初始化。对影响配方或倍率的值，在使用处再限制范围。

要登记 MMCE 原生接口时使用 `MachineModifier.addSmartInterfaceType`。仅需虚拟编辑键时直接用配置键。以下片段同时演示原生优先读取与空值回退。

```zenscript
import mods.modularmachinery.MachineModifier;
import mods.modularmachinery.SmartInterfaceType;
import mods.modularmachinery.IMachineController;

MachineModifier.addSmartInterfaceType("demo_press",
    SmartInterfaceType.create("speed", 0).setHeaderInfo("速度").setValueInfo("%.1f"));

function readSpeed(ctrl as IMachineController) as float {
    val port = ctrl.getSmartInterfaceData("speed");
    if (!isNull(port)) {
        return port.value as float;
    }
    val saved = ctrl.customData.asMap()["speed"];
    return isNull(saved) ? (0.0 as float) : saved.asFloat();
}
```

在机器事件里用 `readSpeed(event.controller)`。纯 CraftTweaker 4.1.20.715 的 `IData` 支持 `asMap()`、`asFloat()`、`asInt()`。旧示例中的 `data.getFloat(key, fallback)` 和控制器底层 NBT 方法可能依赖额外扩展。计数和参数写入使用容易表示的小数值，精确大整数保留在服务端。

## 渲染事件

`mods.modularmachinery.MMEvents.onControllerGUIRender` 使用机器注册路径，回调类型为 `mods.modularmachinery.ControllerGUIRenderEvent`。按模板将本次新增行组成 `string[]` 后赋给 `event.extraInfo`。MMCE 的 setter 会追加，先读取旧数组再整体回写会重复。示例指令每条独占一行。

| 字符串 | 用途 |
| --- | --- |
| `[panel:log]当前速度 5` | 送往已定义的 `log` 面板 |
| `[mmcege:si.hide_key]`、`[mmcege:si.show_key]` | 隐藏或显示键值 |
| `[mmcege:si.hide_title]`、`[mmcege:si.show_title]` | 隐藏或显示标题 |
| `[mmcege:si.title=参数 {index}/{count} {key}]`、`[mmcege:si.clear_title]` | 设置或清除编辑器标题 |
| `[mmcege:layer.lamp.alpha=0.5]`、`[mmcege:layer.lamp.rotation=45]` | 修改 `textureLayers` 中 `id=lamp` 的层，也可写 `x/y/scale/scaleX/scaleY/priority/visible` |
| `[mmcege:layer.lamp.reset]`、`[mmcege:layer.reset_all]` | 清除单层或全部运行时覆盖 |

联机核对服务端与客户端的同一台机器、同一类控制器、同一按钮值和子窗口定义。重新打开界面观察值是否回退。若只发生本地变化，查 `ControllerButtonPolicyManager` 的匹配和已打开容器，再查脚本报错及键的读写位置。
