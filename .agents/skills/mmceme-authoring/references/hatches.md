# 自定义仓口与外观

打开 `general.customcontent` 的 `B:enableCustomHatches=true`。一个定义放在 `config/mmceguiext/custom_hatches/<id>.json`，完整重启后查方块注册和对应机器结构。示例见 [3×9 物品网格和流体复合输入](../assets/config/mmceguiext/custom_hatches/demo_supply.json) 与 [气体输出](../assets/config/mmceguiext/custom_hatches/demo_gas_output.json)。

## 先定接口，再布置 GUI

单种接口用根字段 `componentType` 和 `ioType`。复合接口用根数组 `components`，每项写 `type` 和 `io`。数组非空时按数组创建机器组件，`gui.components` 单独负责显示和物品槽布局。

| 需求 | 关键字段 |
| --- | --- |
| 单种物品、流体、气体、能量 | `componentType` 为 `item/fluid/gas/energy`，`ioType` 为 `input/output`，方向以机器为参照 |
| 分别向机器提供多个组件 | `"components":[{"type":"fluid","io":"input"},{"type":"energy","io":"input"}]` |
| 一个组合组件 | `{"type":"item_fluid_gas","io":"input"}` 放入根 `components[]`。按配方要求选择分立或组合形式 |
| 容量 | `capacity` 为默认值，`fluidCapacity`、`gasCapacity`、`energyCapacity` 可分别覆盖，`energyTransfer` 设能量传输上限。用正整数，最大为有符号 long |
| 物品槽 | `gui.components` 中 `slot` 或 `slot_grid`，`role` 为 `input/output`，根 `outputSlotLock` 默认 true |

以下为单个能量输入仓完整 JSON。

```json
{
  "id": "demo_power_in", "displayName": "能量输入仓",
  "componentType": "energy", "ioType": "input",
  "energyCapacity": 20000000, "energyTransfer": 200000,
  "gui": {
    "width": 176, "height": 166, "coordinateWidth": 176, "coordinateHeight": 166,
    "components": [
      {"type": "tank", "content": "energy", "x": 12, "y": 12, "width": 18, "height": 58,
       "color": "FF3DDC84", "tips": ["{energy.amount_capacity} FE"]},
      {"type": "text", "content": "energy", "x": 42, "y": 30, "value": "energy.amount_capacity_formatted", "color": "404040"},
      {"type": "player_inventory", "x": 8, "y": 84, "hotbarY": 142}
    ]
  }
}
```

新方块 ID 用唯一小写短名，优先 `[a-z0-9_]+`，与 AE 总线共用注册路径。自带域前缀会被规范化为路径。机器结构中的一个 `parts` 元素可写 `{"x":1,"y":0,"z":0,"elements":"mmceguiext:demo_power_in"}`。按实际空位调整坐标或候选方块。存档引用的 ID 保持稳定，改布局时保留旧 `index` 对应的实际库存含义。

## `gui.components[]` 常用写法

- 单槽 `{"type":"slot","role":"input","index":0,"x":8,"y":18}`。网格 `index` 是起始槽号，按行展开。`rows`、`columns` 各最多 256，乘积最多 4096。下个网格避开前一组全部下标。多个 `tank` 显示同一资源时仍共用该仓的对应储罐。
- 横滚用 `scrollAxis: "horizontal"`、`visibleColumns`，纵滚用 `scrollAxis: "vertical"`、`visibleRows`。`scrollMode: "page"` 按页滚动。开启 `scrollbar` 后显式给坐标、长度和滑块宽高。16 像素槽加 2 像素间距，显示 5 列占 `5×16+4×2=88` 像素。扩展滚动条可写 `scrollbarTexture`、`scrollbarHoverTexture`、`scrollbarPressedTexture`、`scrollbarDisabledTexture` 与对应 UV。
- 储罐 `type: "tank"`，`content` 选 `fluid/gas/fluid_gas/energy`，设 `x/y/width/height`，可调整 `overlay`、`alpha`、`tips`。`player_inventory` 用 `x/y/hotbarY` 排玩家背包和快捷栏。
- `text.value` 可直接写 `tank.amount`、`tank.capacity`、`tank.amount_capacity_formatted`、`fluid.name`、`gas.name`、`gas.amount_capacity`、`energy.amount`、`energy.transfer`。`tips` 才使用内嵌的 `{name}`、`{amount}`、`{capacity}`、`{amount_capacity_formatted}`、`{unit}` 等。文本可用 `scale/align/charSpacing/color`。

## 方块级外观

根 `block` 支持 `model`、`texture`、`material`、`hardness`、`resistance`、`harvestTool`、`harvestLevel`、`soundType`、`lightLevel`、`lightOpacity`、`slipperiness` 和 `unbreakable`。`textureLevels[]` 依据 `content` 与 `minFillRatio` 切换纹理或模型，示例用 0.5 和 1.0。用实际资源核对空仓、半满和满仓。

验证时分别检查 GUI 槽位可见、机器识别输入输出、外部管线收发和存档重开。对 Long 大容量还要检查真实库存变化。`1.4.2-beta.1` 加入仓自身数据随爆炸掉落物保存的实现，游戏内爆炸流程需单独验证。

1.5.0 外链 `texts[]` 和文字继承规则见 [仓口与 ME 总线](gui-1.5.md)。
