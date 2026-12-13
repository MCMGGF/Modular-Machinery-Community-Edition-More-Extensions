# 动态显示与动画

以下 JSON 片段位于 `machineController` 或 `factoryController` 内。先找数据来源，再定数值范围，最后指定绘制方式。布局与颜色见[控制器](controller.md)。

## 真实配方进度

`progressBars[]` 的 `source` 是字符串，进度从 0 到 1。普通控制器用 `machine_progress`。工厂按需要选 `factory_first`、`factory_average`、`factory_max`、`factory_thread`（加 `threadIndex`，从 0 起）、`factory_core`（加 `coreThreadId`）。方向用 `left_to_right`、`right_to_left`、`bottom_to_top`、`top_to_bottom`。

```json
{
  "progressBars": [
    {"id": "progress", "x": 186, "y": 26, "width": 96, "height": 12,
     "source": "machine_progress", "direction": "left_to_right",
     "backgroundColor": "FF263238", "fillColor": "FF55CC66", "showText": true, "textColor": "FFFFFFFF"}
  ]
}
```

材质进度条同时指定 `backgroundTexture`、`fillTexture` 和 `textureWidth/Height`。展示温度、库存等脚本变量时用 `dynamicVisuals`。

## 自定义数据和机器指标

`dynamicVisuals[]` 提供稳定的 `id`、矩形 `x/y/width/height` 及 `renderer`。数值型组件还需要对象形式的 `source`。以下例子假定脚本或滑块写入了 `heat`。默认上界为 100，若控制器有 `heat_limit` 则用实际值。达到上限 80% 时切换红色。

```json
{
  "dynamicVisuals": [
    {
      "id": "heat", "x": 188, "y": 50, "width": 96, "height": 12,
      "source": {
        "type": "customData", "key": "heat", "default": 0, "min": 0, "max": 100,
        "maxSource": {"type": "customData", "key": "heat_limit", "default": 100},
        "clamp": true
      },
      "renderer": {"type": "fill", "direction": "right", "fillColor": "FF43C49C", "backgroundColor": "FF263238"},
      "rendererSwitchByValue": [
        {"min": 0.8, "renderer": {"type": "fill", "direction": "right", "fillColor": "FFE85040", "backgroundColor": "FF263238"}}
      ]
    }
  ]
}
```

| 数据来源 | 写法和单位 |
| --- | --- |
| 控制器 NBT | `{"type":"customData","key":"heat","default":0,"min":0,"max":100}`。要有同名数据的写入方 |
| 机器内置值 | `{"type":"machine","metric":"recipeProgress","min":0,"max":1}`。`recipeMaxProgress` 是总 tick，`parallelism` 是并行数 |
| 线程 | `threadCount`、`activeThreadCount`、`idleThreadCount`。见[工厂环形图和曲线](../assets/config/mmceguiext/styles/demo_factory.json) |
| 能量 | `energyStored`、`energyCapacity`、`energyRatio` 依赖控制器可读方法。始终显示默认值时检查目标控制器是否暴露对应指标 |
| 合成信号 | `{"type":"combined","combine":"weightedSum","sources":[{"type":"customData","key":"heat","weight":0.006},{"type":"customData","key":"load","weight":0.4}],"min":0,"max":1}`，假定热量 0–100，负载 0–1 |

`combine` 可选 `sum/average/weightedSum/weightedAverage/min/max/multiply/subtract/divide/first/last`。各子源按原始值参与组合，再由父级执行 `min/max/clamp/invert`。`minSource/maxSource` 可同样组合，边界读原始值，最终上限须大于下限。展示 Long 数量的比例建议由服务端提前缩放，GUI 走浮点计算。

## 选择渲染器

- `fill` 的 `direction` 用 `right/left/up/down`。`pie` 加 `mode: "ring"` 和 `innerRadius` 得圆环，配 `startAngle`、`segments`、`color`。`lineChart` 在组件层写 `history: {"enabled":true,"samples":60,"intervalTicks":5}`，渲染器写 `lineColor/fillColor/gridColor/showGrid`。
- `visibleByValue`、`rendererSwitchByValue[]` 的阈值使用归一化值，支持 `min/max/equals` 和独立 `source`。切换按顺序取首个命中，提供完整的备用 `renderer`。`rendererByValue` 做渐变，例如 `{"fillColor":{"fromColor":"FF44CC77","toColor":"FFFF3333"}}`。
- `transform` 设固定 `rotation/scale/alpha/origin`，`transformByValue` 做插值，例如 `{"rotation":{"min":-90,"max":90}}`。也支持 `offsetX/Y`、`scaleX/Y`、`pivotX/Y`。这些字段与 `renderer` 同级。`foreground` 和 `priority` 控制绘制层次。

## 按数值切图和按时间播帧

下列两个条目使用不同资源。替换 `pack` 和全部 PNG 路径。`textureSwitch.frames` 按原始值顺序匹配，末项可兜底。`animatedTexture` 可以省略 `source`。

```json
{
  "dynamicVisuals": [
    {
      "id": "warning", "x": 188, "y": 82, "width": 16, "height": 16,
      "source": {"type": "customData", "key": "heat", "min": 0, "max": 100},
      "renderer": {
        "type": "textureSwitch",
        "frames": [
          {"min": 80, "texture": "pack:textures/gui/hot.png"},
          {"texture": "pack:textures/gui/normal.png"}
        ]
      }
    },
    {
      "id": "fan", "x": 210, "y": 82, "width": 16, "height": 16,
      "renderer": {
        "type": "animatedTexture", "texture": "pack:textures/gui/fan_sheet.png",
        "frameWidth": 16, "frameHeight": 16, "columns": 4, "frameCount": 8,
        "textureWidth": 64, "textureHeight": 32, "ticksPerFrame": 2, "loop": true
      }
    }
  ]
}
```

单独帧图方式用 `{"type":"animatedTexture","ticksPerFrame":3,"frames":["pack:textures/gui/f0.png","pack:textures/gui/f1.png"]}`。可选 `reverse`、`pingPong`、`startFrame`。使用 PNG 序列或图集，1.4.x 没有 GIF 解码。测试空值、上下界、阈值前后、切页后历史和重新打开界面。
