# 控制器与布局

完整样式见 [普通机器](../assets/config/mmceguiext/styles/demo_press.json) 和 [集成工厂](../assets/config/mmceguiext/styles/demo_factory.json)。以下片段都按注明的层级合入，示例的 `pack` 材质域需要替换为实例中真实存在的资源。

## 绑定机器

为已有 `alloy_furnace` 创建 `config/mmceguiext/styles/alloy_furnace.json`。

```json
{
  "registryname": "alloy_furnace",
  "mmce_gui_ext": {
    "machineController": {
      "guiWidth": 300, "guiHeight": 213, "centerFullGui": true,
      "defaultPanelId": "status",
      "customPanels": ["status,10,10,156,104", "log,184,10,108,100"],
      "texts": [{"x": 184, "y": 118, "value": "运行记录", "color": "FF404040", "scale": 0.9}]
    }
  }
}
```

- `registryname` 用机器实际注册名。短名默认对应 `modularmachinery:<短名>`，精确域名匹配优先。`factoryController` 可以与 `machineController` 同级。只向实际能打开的界面添加布局。
- 客户端按机器内嵌样式、独立样式、子窗口的顺序合并。后层已提供的标量覆盖前层，多个组件数组会追加。一个控件保留一处定义，尤其要避开同名样式与旧按钮重复。扫描跳过 `.var.json`。
- 仅设置 `replaceGui` 并不能描述机器界面，写入有效机器级覆盖。普通基础画布 176×213，工厂 280×213。右扩展放在基础宽度之外，`disableRightExtension: true` 限制右扩展。预留原槽位和玩家背包，额外指定状态面板以免默认信息覆盖新控件。

## 背景、文本和面板

下列为控制器对象内的字段。纹理 `pack:textures/gui/press.png` 对应资源包内 `assets/pack/textures/gui/press.png`。

```json
{
  "guiWidth": 320, "guiHeight": 213,
  "backgroundTexture": "pack:textures/gui/press.png",
  "backgroundTextureWidth": 320, "backgroundTextureHeight": 213,
  "useNineSlice": true, "backgroundCorner": 8,
  "backgroundTextureOffsetX": 0, "backgroundTextureOffsetY": 0,
  "textureLayers": [
    {"id": "lamp", "texture": "pack:textures/gui/lamp.png", "offsetX": 186, "offsetY": 36,
     "width": 16, "height": 16, "textureWidth": 16, "textureHeight": 16, "foreground": false, "priority": 5}
  ]
}
```

`guiWidth/Height` 表示显示尺寸，`backgroundTextureWidth/Height` 填源图实际像素。`coordinateWidth/Height` 用于逻辑坐标画布，配套检查缩放后的鼠标命中。普通模式下背景正偏移向左、向上扩展装饰。纯默认背景可省略贴图，`hideDefaultBackground` 控制默认底图。多面板建议显式给出界面尺寸或自定义贴图。仅走默认界面布局时会使用单个默认信息区。

`customPanels` 每项是字符串 `id,x,y,width,height[,page]`。用 `defaultPanelId` 接收普通行，ZS 写 `[panel:log]正文` 定向输出。底板画在背景图中。内置行开关有 `showBlueprintInfo`、`showStructureInfo`、`showStatusInfo`、`showParallelismInfo`、`showPerformanceInfo`。脚本追加行单独控制。

`infoSections` 能单独控制内置行。例如 `"infoSections":[{"id":"status","panel":"log"},{"id":"performance","visible":false}]`。常用 `id` 有 `blueprint`、`structure`、`status`、`parallelism`、`performance`。

`texts[]` 至少写 `x`、`y`、`value`，可加 `id`、`color`（`RRGGBB` 或 `AARRGGBB`）、`scale`、`align`（`left/center/right`）、`shadow`、`charSpacing`、`priority`、`page`、`visible`。`value` 可写整串内置键或嵌入 `{键名}`。自定义变量文本走脚本 `extraInfo`。

| 适用界面 | `value` 示例 |
| --- | --- |
| 两类控制器 | `"机器 {structure.name}　状态 {status.text}"`、`"蓝图 {blueprint.name}"`、`"耗时 {performance.avg_us} μs"` |
| 普通机器 | `"进度 {progress.percent}%"`、`"并行 {parallelism.current}/{parallelism.max}"` |
| 工厂 | `"线程 {factory.threads.current}/{factory.threads.max}"` |

## 页面、热键和子窗口

`defaultPageId` 给初始页。`page` 限定控件出现的页面，跨页共用的控件省略该字段。用 `targetPage` 跳到一组已有控件。为每页保留返回路径。

```json
{
  "defaultPageId": "main",
  "buttons": [
    {"x": 184, "y": 24, "label": "参数", "width": 60, "height": 18, "page": "main",
     "action": "page", "targetPage": "tuning", "hotkey": "T"},
    {"x": 184, "y": 24, "label": "返回", "width": 60, "height": 18, "page": "tuning",
     "action": "page", "targetPage": "main"}
  ],
  "hotkeys": [{"key": "H", "action": "subgui", "targetSubGui": "help", "openMode": "modal", "consumeHotkey": true}],
  "subGuis": [
    {"id": "help", "mode": "modal", "x": 30, "y": 36, "guiWidth": 120, "guiHeight": 80,
     "texts": [{"x": 8, "y": 8, "value": "按 T 打开参数页"}],
     "buttons": [{"x": 8, "y": 42, "width": 48, "height": 18, "label": "关闭", "action": "close_subgui"}]}
  ]
}
```

`modal` 叠加窗口，`replace` 切入替代界面。`openMode` 与目标 `mode` 对齐。窗口内部用局部坐标。独立文件放 `config/mmceguiext/subgui/*.json`，顶层写 `registryname`、`controller`（`machine` 或 `factory`）、`id` 和窗口内容，参见 [可拖动窗口](../assets/config/mmceguiext/subgui/demo_help.json)。主样式只用 `targetSubGui` 引用。输入框获得焦点时测试正常打字。顶层纯热键的 `key` 表示键盘键，写数据要另用 `dataPortKey`。

## 工厂和槽位

工厂使用 `threadQueueX/Y`、`threadVisibleRows`、`threadRowWidth/Height`、`specialThreadBackgroundColor`。`threadScrollbar` 写 `x/y/width/height`、`trackTexture/thumbTexture` 或 `trackColor/thumbColor`、`thumbMinHeight`、`visible`。`height: -1` 自动按可见行和行高计算。用超出可见行的线程数测试拖动和滚轮。

控制器已有额外容器槽时，按实际容器下标写 `slotGroups`。示例假定 0–35 为玩家槽，另有 36、38、40 三个可操作槽。

```json
{
  "playerInventory": {"x": 8, "y": 131, "hotbarX": 8, "hotbarY": 189, "mainStart": 0, "hotbarStart": 27},
  "slotGroups": [
    {"id": "feed", "slotIndices": [36, 38, 40], "x": 188, "y": 54,
     "columns": 3, "rows": 1, "spacingX": 18, "spacingY": 18, "enabled": true}
  ]
}
```

连续映射用 `firstSlot` 和 `slotCount`，可留不满的末行。`slotIndices` 优先。相同 `id` 可覆盖 Java `SlotLayoutProvider` 的几何字段并继承下标。`enabled: false` 将槽移出界面。槽组只调整已有容器槽的位置，`shiftTarget` 仅作元数据。要增加仓口库存，使用[仓口网格](hatches.md)。

1.5.0 的 `textStyle`、`threadSlots` 和模态外部点击见 [界面写法](gui-1.5.md)。
