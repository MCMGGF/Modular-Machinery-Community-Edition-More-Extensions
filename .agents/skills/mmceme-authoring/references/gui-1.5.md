# MMCEME 1.5.0 界面写法

给 1.4.1、1.4.2-beta.1 或 1.4.2 写配置时，沿用 [控制器与布局](controller.md) 的扁平文字和队列写法。以下模板以 `assets/1.5.0/` 为游戏根目录，机器注册名和虚拟键按实际项目替换。

## 控制器文字、按钮与输入

[普通控制器样式](../assets/1.5.0/config/mmceguiext/styles/demo_styled_press.json) 用同一个 `rate` 键演示编辑框和滑块。`texts[]` 先读旧的平铺参数，再逐字段覆盖 `textStyle`。例如在原有 `texts` 数组中放入一项。

```json
{"x": 92, "y": 8, "value": "当前产线 {factory.threads.current}", "shadow": true,
 "textStyle": {"scale": 1.1, "color": "#BDE7FF", "align": "center", "charSpacing": 0.5, "wrap": true, "maxWidth": 150, "lineSpacing": 2}}
```

- `scale` 范围 0.05–8。`align` 可写 `left`、`center`、`right`，`x` 为对齐锚点。`color` 推荐 `#RRGGBB` 或 `AARRGGBB`。`shadow` 用布尔值。`charSpacing` 和 `lineSpacing` 都参与缩放。
- 普通文本自动折行同时写 `wrap: true` 与正整数 `maxWidth`，上限 8192，宽度按缩放后 GUI 像素计。文本内也可用 `\n`。按钮和滑块数值按控件矩形对齐，开启换行时默认用控件宽度。
- `buttons[].textStyle` 控制标签，`cycleStates[].textStyle` 在其上局部覆盖。悬停和禁用色用 `hoverTextColor`、`disabledTextColor`。事件仍用 `action: "event"` 配 `buttonId`，脚本对照 `event.buttonId`。
- `sliders[].label` 显示在滑块上方，预留文字高度。`labelTextStyle` 控制标签，`showText: true` 配 `valueTextStyle` 控制数值。`smartInterfaceEditors[]` 使用 `titleTextStyle`、`infoTextStyle`、`controlTextStyle`、`inputTextStyle`。输入框保留单行编辑和横向滚动，测试聚焦、选择、输入和 OK 回写。

## 集成控制器线程槽

[工厂与说明窗](../assets/1.5.0/config/mmceguiext/styles/demo_slot_factory.json) 在 `mmce_gui_ext.factoryController` 内使用 `threadLayout: "slots"` 和 `threadSlots[]`。常规列表写 `threadLayout: "queue"`。单槽给出 `x/y/width/height`，最小 24×16，坐标为 GUI 局部非负整数，最大值 4096。`visible`、`page` 筛选后按 `priority` 从小到大分配，同优先级按定义顺序。每个线程只分配一次，把 `auto` 放在指定槽后。没有匹配线程时该槽留空。

| `match` | 选择方式 |
| --- | --- |
| `core` | 核心线程，`index` 从 0 开始，默认 0 |
| `core_name` | `threadName` 精确匹配核心线程名 |
| `normal_index` | `index` 只算普通线程，从 0 开始 |
| `index` | `index` 先算核心，再算普通，从 0 开始 |
| `auto` | 取下一个未分配的线程 |

按槽设置 `showBackground`、`showProgress`、`showText`，默认均为 true。`threadQueueMode: "tooltip"` 改为背景加悬停提示，`"hidden"` 隐藏线程区。槽模式使用指定坐标，滚动条只用于队列。全局 `general.factorycontroller` 也能写 `S:threadLayout=slots` 与字符串列表 `threadSlots`，每项格式为 `id,match,index或名称,x,y,width,height[,page,priority]`，会与机器 JSON 合并。

## 模态子窗口

`subGuis[]` 条目或独立 `subgui/*.json` 的窗口根节点写 `mode: "modal"`，打开控件用 `openMode: "modal"`。推荐显式给出以下字段，尤其是普通与工厂共用的模板。

| 字段 | 行为 |
| --- | --- |
| `modalMask`、`modalMaskColor` | 遮罩开关和 ARGB，默认色 `60000000`。普通控制器默认开启，工厂默认关闭 |
| `closeOnOutsideClick` | true 时点外部关闭窗口并消费本次点击，默认 false |
| `consumeOutsideClick` | 保持窗口打开时，true 拦截外部点击和滚轮，false 允许底层处理。普通默认 true，工厂默认 false |
| `clampToScreen` | 显式 true 同时限制初始位置和拖动范围。省略时沿用原定位并限制拖动，false 可拖出屏幕 |

窗口内保留 `close_subgui` 按钮，验证点外部、拖动跨边界、文本输入和切页。拖动区域的 `dragX/Y/Width/Height` 按窗口自身坐标填写。

小型说明窗应显式指定背景纹理、源图宽高和内置状态行开关，避免默认控制器底图及机器信息超出窗口。示例使用原版灰色混凝土纹理，工厂窗口还设置了 `threadQueueMode: "hidden"`。

## 仓口与 ME 总线

[混合输出定义](../assets/1.5.0/config/mmceguiext/custom_ae_mixed_output_buses/demo_me_styled_out.json) 配 [外链样式](../assets/1.5.0/config/mmceguiext/styles/demo_bus_style.json)。三个经典 ME 总线都在定义根写 `"styleFile": "demo_bus_style.json"`，路径相对 `config/mmceguiext/styles/`。外链文件直接写 `textStyle`、`texts[]`、`background` 和 `layers`。ME 内置标签用根文字参数，新增文本先继承根，再读每行平铺字段及嵌套 `textStyle`。槽、罐及卡位仍写到总线定义。

普通物品总线、流体仓和升级总线分别使用 `client.cfg` 内 `general.itembus`、`general.fluidhatch`、`general.upgradebus` 的 `S:styleFile`。自定义仓口定义根用 `guiStyleFile`，其 `gui.components` 文字沿用平铺字段，嵌套样式放在外链 `texts[]`。用不同缩放比例检查长标题、储量变化、分行和悬停。
