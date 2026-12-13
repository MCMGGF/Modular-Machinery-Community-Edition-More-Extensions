# 自定义 ME 总线与容量卡

适用经典 `appeng.*` 实现。确认同时有 `appliedenergistics2` 和 `mekeng`（Mekanism Energistics），打开 `general.customcontent` 中 `B:enableCustomAEBuses=true`，两端放好定义后完整重启。仅安装 AE2S（`ae2`）时该注册条件不成立。

## 先选目录

每个 JSON 一个总线，根写 `id` 和 `displayName`。相对 `config/mmceguiext/` 的路径如下。

| 需求与模板 | 子目录 | 有效布局 |
| --- | --- | --- |
| [纯物品 ME 输入](../assets/config/mmceguiext/custom_ae_item_input_buses/demo_me_items.json) | `custom_ae_item_input_buses/` | 顶层 `configSlots`、`storageSlots` 两个坐标数组，按下标配对。玩家位置用 `playerInventoryX/Y`、`playerHotbarY` |
| [混合输入](../assets/config/mmceguiext/custom_ae_mixed_input_buses/demo_me_in.json) | `custom_ae_mixed_input_buses/` | 用 `gui.width/height/components`，支持存储、配置、背包、容量卡 |
| [混合输出](../assets/config/mmceguiext/custom_ae_mixed_output_buses/demo_me_out.json) | `custom_ae_mixed_output_buses/` | 用 `gui.components`，物品、流体、气体存储，1.4.2 起可放容量卡 |
| [自定义卡物品](../assets/config/mmceguiext/capacity_cards/demo_card.json) | `capacity_cards/` | 单对象或数组。示例用绿宝石，改为整合包指定的实际物品 |

混合输出模板兼容旧版。目标为 **1.4.2 及以上** 时，把模板的 `gui.width` 调到 212，在 `gui.components` 里追加以下对象。索引从 0 开始，允许稀疏下标。`1.4.1` 和 `1.4.2-beta.1` 的输出端会因 `capacityCardSlots` 不可变抛出 `UnsupportedOperationException` 跳过定义，混合输入可用。

```json
{"type": "slot", "role": "capacity_card", "index": 0, "x": 187, "y": 8}
```

## 库存与升级

1.4.2 的混合总线用 long 保存流体和气体数量。读取旧存档时会导入 `#槽号` 下 `stored` 的气体，后续用 `longGasTanks` 保存。下游 Java 取总量用 `getLongGasTanks().getAmount(index)`，旧 `getGasTanks()` 为 Mekanism 的 int 兼容视图。流体容量用 `getFluidCapacityLong()`。

拆卡降容时核对仓内余量与 ME 端回收量之和。断网时保留超量，恢复网络后核对重试、实际收发量和重开世界后的余额。持续同类网络故障只记录一次，恢复后再次故障会重新报告。

## 接入 MMCE 机器

三类总线以 `mmceguiext:<id 的路径部分>` 注册，和自定义仓口共用名称空间。把定义中的 `id` 换成项目唯一短名，结构也使用相应注册名。以下是 `parts` 数组中的两个元素，示例假定控制器左右各有一个可替换位置。已有位置修改 `elements` 或其候选列表，避免同一坐标重复定义。

```json
[
  {"x": -1, "y": 0, "z": 0, "elements": "mmceguiext:demo_me_in"},
  {"x": 1, "y": 0, "z": 0, "elements": "mmceguiext:demo_me_out"}
]
```

纯物品输入模板注册为 `mmceguiext:demo_me_items`。同一机器可以使用不同类型的总线，先列出配方所需的输入与输出通道，再确认每个通道都有可用的槽位或储罐。

## 混合总线组件

| `type` | `role` | 用途 |
| --- | --- | --- |
| `slot` | `item_config` / `fluid_config` / `gas_config` | 输入端指定 ME 要拉取的资源 |
| `slot` | `item_storage` | 存放物品，别名 `item_output` |
| `tank` | `fluid_storage` / `gas_storage` | 存液、存气，另写 `width` 和 `height` |
| `slot` | `capacity_card` | 输入端容量卡，1.4.2 起也适用于混合输出 |
| `player_inventory` | 省略 | 混合输入和输出的玩家背包。经典 AE2 的 `bindPlayerInventory` 将首格放到 `(x + 8, y)`，快捷栏纵坐标为 `y + 58` |

同种资源的配置与存储使用相同 `index`。不同资源可以重用下标。同逻辑角色内下标唯一，范围 0–4095，GUI 最多 2048 项。需要稀疏布局时显式写每个 `index`，保留空洞。`slotIndices` 属于控制器槽组。示例给混合输入增加第二对流体槽，在 `gui.components[]` 追加两个对象。

```json
[
  {"type": "slot", "role": "fluid_config", "index": 1, "x": 98, "y": 35},
  {"type": "tank", "role": "fluid_storage", "index": 1, "x": 98, "y": 53, "width": 16, "height": 68}
]
```

旧混合输入还接受 `configSlots/storageSlots`、`fluidConfigTanks/fluidStorageTanks`、`gasConfigTanks/gasStorageTanks` 等扁平字段。保留已有布局时按同种格式补充，新定义优先采用组件数组。总线背景可指定根字段 `guiBackgroundTexture` 和 `backgroundTextureWidth/Height`，方块外观可用 `blockModel/blockTexture`。

模板使用 MMCE 2.3.2 自带的 256×256 纹理。`gui.width/height` 裁出实际界面，右侧卡位需要把宽度扩展到 212。`mefluidinputbus.png` 的 `player_inventory` 写 `(0,149)`，`mefluidoutputbus.png` 写 `(0,112)`，首格实际横坐标都是 8。纯物品输入使用独立的 `playerInventoryX/Y` 和 `playerHotbarY`，直接写实际坐标。底图上的格子只起定位作用，实际可用的槽位和储罐由组件定义。替换资源包后重新核对坐标。

## 注册自定义容量卡

JSON 条目写 `item`、`meta`、`multiplier`、`flatFluid`、`flatGas`，可附 `id`、字符串形式的 `nbt` 和 `matchNbt`。例如 `{"item":"minecraft:emerald","meta":0,"multiplier":1.5,"flatFluid":1000,"flatGas":1000}`。卡增加流体和气体容量，物品槽数由布局定义。官方卡优先匹配，其次 JSON，再到脚本。避免重复登记同一物品。

也可在 `scripts/*.zs` 中选择下列一种调用。

```zenscript
import mods.mmceguiext.MMCEGEEvents;

MMCEGEEvents.registerCapacityCardWithFlat("minecraft:emerald", 1.5, 1000 as long, 1000 as long);
```

仅倍率用 `registerCapacityCard(itemId, multiplier)`。精确指定元数据时用 `registerCapacityCardAdvanced(itemId, meta, nbt, multiplier, flatFluid, flatGas, matchNbt)`，`nbt` 为字符串或 `null`。简版固定匹配 `meta=0`。

运行验收先看注册日志，再接通 ME 电力、频道和对应存储。逐项验证配置槽拉取、配方消费、产物回网、拔卡和断网重连后的库存数，包含区块重载及存档重开。

1.5.0 三类 ME 总线的 `styleFile` 及输出卡位示例见 [仓口与 ME 总线](gui-1.5.md)。
