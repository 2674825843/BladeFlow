# BladeFlow 刀光包 v1

此格式供外部生成器或聊天中的助手为已安装的 BladeFlow 1.0 创建新刀光。生成数据文件，不修改 APK，不需要 AI API，也不执行代码。

## 容器

推荐使用 ZIP 容器，扩展名 `.bladepack`。根目录放 `manifest.json`，PNG 可以放在 `textures/`。同样接受不含图片的纯 JSON 包、JSON 数组或旧版单款效果 JSON。

```json
{
  "format": "bladeflow-pack",
  "version": 1,
  "name": "我的新刀光包",
  "effects": [
    {
      "id": "chat.jade-moon",
      "name": "翡翠月光",
      "category": "聊天定制",
      "description": "双层翡翠剑气与缓缓飘落的月牙。",
      "style": "ribbon",
      "color": "#75E3BB",
      "secondary": "#FFF2AD",
      "width": 12,
      "life": 600,
      "core": 0.1,
      "particles": 0.8,
      "shape": "crescent",
      "particleSize": 7,
      "particleLife": 1200,
      "speed": 22,
      "gravity": 16,
      "spin": 30,
      "layers": [
        {"color":"primary","width":2.5,"opacity":0.08},
        {"color":"primary","width":0.6,"opacity":0.9,"offset":-3,"wave":2,"frequency":1},
        {"color":"secondary","width":0.4,"opacity":0.8,"offset":3,"wave":-2,"frequency":1}
      ]
    }
  ]
}
```

重复使用稳定的 `id`（字母、数字、点、下划线、连字符，最长 90 字符）可在以后重新导入时更新同一款刀光。新款使用新 id。不要给自定义包使用 `builtin.` 前缀；内置刀光导出后导入会被放到独立的 imported 命名空间。

## 效果字段

| 字段 | 含义 / 限制 |
|---|---|
| name / category / description | 名称 32 字符、分类 24 字符、说明 180 字符 |
| style | blade, fire, snow, star, lightning, rainbow, pixel, ink, bubble, neon, comet, dashed, ribbon |
| color / secondary | `#RRGGBB`，主光轨颜色与粒子颜色 |
| width / life | 2–40 dp；光轨 80–1500 毫秒 |
| glow / core / taper | 0–1；光晕强度、白色内芯宽度比例、尾端收尖比例 |
| particles | 0–4，按移动距离产生粒子；0 为无粒子 |
| shape | circle, star, snow, heart, butterfly, leaf, petal, square, note, flower, diamond, spark, bubble, clover, feather, smoke, crescent, image, polygon, text |
| particleSize / particleLife | 1–48 dp；80–2500 毫秒 |
| speed / gravity / spin / spread | 0–400 dp/s；-500–500 dp/s² 系数；-720–720 度/s；0–2 |
| palette | 最多 12 个 `#RRGGBB` 颜色，供彩虹轨迹 / 粒子选色 |
| additive | 布尔值，加色混合，可用于发光效果 |
| texture | 包内 PNG 路径，作为粒子图片；保持原色 |
| trailTexture | 包内 PNG 路径，作为刀光横向带状纹理；细长竖图会自动旋转 |
| tintTexture | 默认为 false；true 时粒子 PNG 会用 secondary 进行着色 |
| polygon | shape 为 polygon 时，3–64 个顶点的 x,y 平铺数组，归一化坐标 -2–2 |
| particleText | shape 为 text 时显示的短文字 / emoji，最长 8 个 UTF-16 字符 |

`layers` 最多 8 层，替代默认彩色光轨；额外白芯由 `core` 控制。pixel 模式固定用方块轨迹；需要分层时使用 ribbon 或 blade。

每层字段：`color` 可以为 `primary`、`secondary`、`white`、`rainbow` 或 `#RRGGBB`；`width` 为主宽度的 0.02–6 倍；`opacity` 为 0–1；`offset` 为法线方向 -48–48 dp；`wave` 为 -40–40 dp；`frequency` 为 0–12；`dash` 为 0–60 dp，0 表示实线。虚线效果通常应设 `core:0`。

## PNG 与限制

PNG 最大 1024×1024、512KB，可带透明度。粒子图片的尺寸按最长边缩放。用于光轨的图片宜为横向平滑透明带状纹理，避免复杂图集；游戏图集需要先按元数据裁切。引用路径为包内相对路径，不能含网址、绝对路径或 `..`。

所有图片引用都必须随包提供。导入时图片按内容哈希保存在应用私有目录，不依赖临时下载路径。导出时会重新带上图片，适合跨设备备份。

每包最大 12MB，最多 256 款刀光，清单最多 1MB；ZIP 解压后也受 12MB 限制。整个包先解析和验证，再合并收藏。相同 id 更新、新 id 追加；坏包不会提交一半的收藏数据。

## 完整示例

`examples/sample.bladepack` 是可直接导入的 ZIP，含三款新效果与 PNG 粒子，`examples/manifest.json` 和 `examples/star.png` 对应其内容。外部生成新包可以以此为起点，但应给新增效果更换 id。

## 缩略图

无需在刀光包中指定单独的封面。软件会使用每款效果的层、粒子和 PNG 资源自动生成静态缩略图；修改参数或更新图片哈希后会使用新的缓存项。包格式继续为 v1，现有刀光包无需转换。


## 连续刀锋与多组粒子

以下字段适用于 v1 刀光包，导出时会一并保留：

| 字段 | 含义 |
|---|---|
| reference | 0 为 dp 单位；大于 0 时所有刀锋和 emitter 距离以屏幕短边 / reference 缩放，经典组为 320 |
| endWidth | 衰减至寿命终点前的宽度相对比例，0–1；默认 0 |
| uvLength | 大于 0 时，纹理以该参考长度沿整条轨迹重复；0 表示整条轨迹映射一次 |
| opacity | 整体透明度 0–1 |
| flipTexture | 划动方向翻转时调整纹理上下方向 |
| perStroke | 调色板按每次划动切换 |
| emitters | 最多八组独立粒子通道；可与原有 particles 粒子并存 |

每组 emitter 的数据结构见 `ParticleSpec.java`。texture 为包内 PNG，rate 为每秒粒子数，life 为秒。velocity = [minX,minY,maxX,maxY]，以原始 Y 向上坐标表示，发射时除以 2；gravity 同结构，朝下为负值；size = [startMin,startMax,midMin,midMax,endMin,endMax]，表示粒子半高；colors 为相同顺序的六个 #AARRGGBB；angle 二元度数范围；spin、cycleX、cycleY 为 startMin/startMax/endMin/endMax 四元数组，单位为每秒圈数；friction 为 [startX,startY,endX,endY]，每个数 0–1；另可选 initial、delay（秒）、grid、directional、additive。

所有 emitter 图片也必须随包携带，导入时按内容哈希保存，导出时完整包含。BladeFlow 的全局倍率独立保存，导出的是刀光的基础数据，不会把当前倍率固化到刀光里。新增特效在导入后沿用当前全局倍率。早期内部测试版可能忽略 emitter 字段。

## 分类

选择页按「经典」和「水果忍者」显示。「经典」包含内置预设及后续导入的原创刀光。已有水果忍者来源的刀光和独立水果忍者包显示在「水果忍者」。清单中的 `category` 仍会随导出保留，并可用于搜索。
