---
name: bladeflow-bladepack
description: Design, build, and validate importable BladeFlow v1 blade effect packs. Use when asked to create or revise Android BladeFlow 刀光包 or .bladepack files, including trails, particle effects, transparent PNG textures, or ready-to-import packs.
---

# BladeFlow 刀光包制作

为 BladeFlow Android 软件生成可导入的 `.bladepack`。交付 ZIP 格式的刀光包，其中包含 UTF-8 的 `manifest.json` 和效果引用的全部 PNG。

1. 从需求确定主色、轨迹轮廓、刀光长度、拖尾时长和粒子运动。每款先定主轮廓，再加光晕和粒子。用户说「扩散」时，明确落实到粒子的速度范围、分散程度和寿命。
2. 阅读 [刀光包格式](references/format.md)。从其中的最小示例开始。新增刀光用你的命名空间和稳定 ID，例如 `studio.jade-sparks`。更新现有刀光时沿用它的 ID。
3. 简单效果优先使用 `ribbon`、`layers` 和内置粒子形状。需要自定义轮廓时使用透明的横向 `trailTexture`，粒子图片用透明背景并裁到可见区域。需要不同粒子运动时，为 BladeFlow 1.0 配置独立的 `emitters`。素材使用原创或用户有权使用的文件。
4. 用打包器检查清单、图片和引用。它只加入实际被引用的 PNG，保留 JSON 数据和 PNG 字节。

   ```bash
   python3 /path/to/skill/scripts/pack.py build ./pack/manifest.json ./output.bladepack
   python3 /path/to/skill/scripts/pack.py check ./output.bladepack
   ```

5. 给用户可下载的 `.bladepack`，说明在 BladeFlow 里点「导入刀光包」后从「选择刀光」应用。扩展名下载受限时，再提供一个内含该文件的普通 ZIP。

缩略图由应用根据效果数据生成。在全局倍率 100%、附加光晕 0% 下评估预设外观。打包器验证文件结构，实际画面和动画应在应用预览中核对。原创效果用 `category: "经典"` 或主题名称。BladeFlow 1.0 将原创效果归在「经典」视图，已有水果忍者来源的刀光由兼容规则归到「水果忍者」。
