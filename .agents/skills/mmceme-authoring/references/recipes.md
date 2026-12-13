# Long V2 配方与额外并行等级

两项功能均默认关闭，按用户需求分别开启。编辑生成的 `config/mmceguiext/client.cfg`，合并进已有 `general` 和 `experimental`。以下示例同时展示两项开关、两个静态等级和各自的初始并行数。只做大数配方时只需其中 `enableLongFluidGasRequirements` 一行。

```ini
general {
    experimental {
        B:enableLongFluidGasRequirements=true
        B:enableCustomParallelControllerTiers=true
        I:customParallelControllerTierCount=2
        I:customParallelControllerDefaultMaxParallelism=32
        S:customParallelControllerMaxParallelisms <
            32
            128
         >
    }
}
```

## 大数量配方

完整 [demo_long.json](../assets/config/modularmachinery/recipes/demo_long.json) 放在 `config/modularmachinery/recipes/`。先确认目标机器存在、配方注册名唯一和实际流体/气体名有效。模板以 `demo_press` 演示 200 tick 的单次转换。只修改已有配方时替换目标 `requirements[]` 项即可。

```json
[
  {"type": "mmceguiext:fluid_long", "io-type": "input", "fluid": "water", "amount": "5000000000"},
  {"type": "mmceguiext:gas_long", "io-type": "output", "gas": "hydrogen", "amount": "8000000000", "chance": 1.0}
]
```

- 这是配方开始消耗、完成产出的需求。`io-type` 写 `input` 或 `output`，名称取 Forge FluidRegistry 或 Mekanism GasRegistry。原生 `fluid` / `gas` 超过 `2147483647` 时必须切换类型，仅给数字加引号无法扩展原生配方。这些版本的按 tick 需求仍按现有机制处理。
- `amount` 接受 0 到 `9223372036854775807` 的 JSON 整数或纯十进制数字字符串。优先写字符串，避免经过浮点编辑器。`"5e9"`、`"5,000"`、`"1.0"`、`"-1"` 都无效。`chance` 可省，填写时须为 0–1 的 JSON 数值。流体还可写对象 `nbt`，附带显示对象 `nbt-display`。气体解析器只处理气体名、数量和概率。
- 机器要有足量的实际输入库存和输出余量。模板可搭配 [流体输入](../assets/config/mmceguiext/custom_hatches/demo_supply.json) 和 [气体输出](../assets/config/mmceguiext/custom_hatches/demo_gas_output.json)，需要在机器结构加入两个已注册仓口且开启自定义仓口。已有足量且兼容的仓口时直接复用。
- 1.4.2 在无有效数量修正时保留 long 精度。实际应用 `RecipeModifier` 改数量时，原值和结果应在 `0` 至 `9007199254740991` 内，超界或非有限值会被拒绝。1.4.1 和 Beta 经 double 转换可能丢精度。分别核对 GUI 显示、外部单次 int 传输和 long 库存。部分收发按失败处理，排查时同时核对已移动的资源。

验证时先单并行、确定性产出。输入差 1 或输出空间差 1 时核查能否正确阻止开机。刚好足量时记录前后库存差，再测并行、修正器和重启后的余量。

## 静态并行等级

扩展在早期加载阶段注册。完整重启后示例增加 `mmceme_0`、`mmceme_1`，等级数 1–16，可到 `mmceme_15`。列表按等级顺序，未给出的等级回退 `customParallelControllerDefaultMaxParallelism`，正整数上限为 `2147483647`。若 MMCE 已经生成相应配置，检查 `modularmachinery.cfg` 中 `parallel-controller.mmceme_*` 的实际值。

这些名称是并行控制器枚举等级。具体方块注册名与元数据查目标实例，勿直接拼为 `mmceguiext:mmceme_0`。运行时并行仍遵循 MMCE 机器、配方和资源约束。若 WhimCraft 已占用同一扩展点，检查早期加载日志和实际枚举，避免预期两套等级叠加。
