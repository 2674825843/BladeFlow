# BladeFlow v1 刀光包格式

## 最小清单

```json
{
  "format": "bladeflow-pack",
  "version": 1,
  "name": "翡翠刀光包",
  "effects": [
    {
      "id": "studio.jade-sparks",
      "name": "翡翠飞星",
      "category": "经典",
      "description": "窄翡翠光轨，点缀向外散开的金色星芒。",
      "style": "ribbon",
      "color": "#54E2AC",
      "secondary": "#FFDA83",
      "width": 11,
      "life": 360,
      "glow": 0,
      "core": 0.12,
      "taper": 0.86,
      "particles": 0.75,
      "shape": "star",
      "particleSize": 4,
      "particleLife": 620,
      "speed": 65,
      "gravity": 45,
      "spread": 0.8,
      "layers": [
        {"color": "primary", "width": 2.1, "opacity": 0.12},
        {"color": "primary", "width": 1, "opacity": 0.9}
      ]
    }
  ]
}
```

## 刀光参数

| 字段 | 类型、单位或范围 |
| --- | --- |
| `id` | 1–90 个 ASCII 字母、数字、点、下划线或连字符。同一 ID 更新同一款。原创作品使用独立命名空间，避开 `builtin.`、`imported.` 和已有作品的前缀。 |
| `name`、`category`、`description` | 最多 32、24、180 个 UTF-16 代码单元。包名最多 60 个。 |
| `style` | `blade, fire, snow, star, lightning, rainbow, pixel, ink, bubble, neon, comet, dashed, ribbon`。 |
| `color`、`secondary`、`palette` | 颜色用 `#RRGGBB`，调色板最多 12 色。 |
| `width`、`life` | 宽度 2–40 dp，拖尾 80–1500 毫秒。开启 `reference` 后宽度按参考坐标缩放。 |
| `core`、`glow`、`taper`、`opacity` | 0–1，分别控制内芯、光晕、收尖和总体透明度。 |
| `particles` | 0–4，基于运动距离的简易粒子密度。0 仅关闭简易粒子。 |
| `shape` | `circle, star, snow, heart, butterfly, leaf, petal, square, note, flower, diamond, spark, bubble, clover, feather, smoke, crescent, image, polygon, text`。 |
| `particleSize`、`particleLife` | 1–48 dp，80–2500 毫秒。 |
| `speed`、`gravity`、`spin`、`spread` | 0–400 dp/s，-500 至 500 dp/s²（正值向屏幕下方），-720 至 720 度/s，0–2。 |
| `texture`、`trailTexture` | 分别为简易粒子和光轨的包内 PNG 路径。简易粒子用图片时设 `shape: "image"`。 |
| `additive`、`tintTexture` | 可选布尔值，控制加色与粒子着色。 |
| `polygon`、`particleText` | 平铺的 xy 数组含 3–64 对坐标，坐标值 -2 至 2。文字最长 8 个 UTF-16 代码单元。 |
| `reference`、`endWidth`、`uvLength` | BladeFlow 1.0。参考尺寸 0–1000，0 表示 dp，正值以屏幕短边除以参考尺寸缩放。尾端宽度比例 0–1。纹理沿弧长的重复长度 0–2048，0 表示整条轨迹仅映射一次。 |
| `flipTexture`、`perStroke` | BladeFlow 1.0 布尔值，方向性纹理翻转和按每次划动切换调色板颜色。 |

`layers` 最多八层。每层 `color` 用 `primary`、`secondary`、`white`、`rainbow` 或 `#RRGGBB`，`width` 为基础宽度的 0.02–6 倍，`opacity` 0–1，法线偏移 `offset` 为 -48 至 48，波动幅度 `wave` 为 -40 至 40，`frequency` 为 0–12，`dash` 为 0–60。虚线可设 `core: 0`，避免连续白芯盖过虚线。使用 `trailTexture` 时先在应用里核对纹理方向与尾部收窄。

## 独立粒子组（BladeFlow 1.0）

每款允许 0–8 个 `emitters`。每组设置 `texture` 指向包内 PNG。数值均在刀光的参考坐标系中解释。

| 字段 | 类型、单位或范围 |
| --- | --- |
| `rate`、`initial` | 0–300 个/s，首次触发发射 0–30 个。 |
| `life`、`delay` | 使用秒。寿命 0.05–5，延迟 0–5。 |
| `velocity`、`gravity` | `[minX,minY,maxX,maxY]`，数值界分别 ±3000 和 ±2000。Y 轴向上，向下用负数。速度采样后应用内部乘 0.5。 |
| `size`、`colors` | 各六项，顺序为起、中、末三个阶段各自的最小和最大。尺寸为半高（0–128）。颜色用 `#AARRGGBB`，其中 AA 是透明度。 |
| `angle` | 起始旋转角的两个端点，±360 度。 |
| `spin`、`cycleX`、`cycleY` | 各四项，起始最小与最大、结束最小与最大，每秒 ±20 圈。 |
| `friction` | `[startX,startY,endX,endY]`，各项 0–1。 |
| `grid` | 0–64；0 不启用粒子网格。 |
| `directional`、`additive` | 可选布尔值，按轨迹定向和加色混合。 |

## 包的限制

- 1–256 款，ID 唯一。清单不超过 1 MiB，单个效果最好控制在 64 KiB 内。
- 打包前和解压后的总大小各不超过 12 MiB，ZIP 不超过 600 个条目。
- PNG 最大 1024×1024、512 KiB。推荐带 Alpha 通道，图中有可见像素。路径必须是 ZIP 内的相对路径，使用 `/`，每条图片路径最长 160 字符。
- 清单位于 ZIP 根目录。外层下载用 ZIP 时，解压一次取得 `.bladepack` 再导入。
