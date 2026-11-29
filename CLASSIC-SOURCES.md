# 水果忍者独立包来源

本次使用 Fruit Ninja 经典版 Bada 1.6.1 数据，而非从用户手机读取。

- 原始归档：https://archive.org/download/badaappsgamescollection/FruitNinja.zip
- 归档 MD5：76844370f4c50b5f2bdc113b0664c4ce，下载内容与还原项目记录一致。
- 资源来源和版本记录：https://github.com/mariotaku/FruitNinja/blob/main/.github/actions/fetch-game-assets/action.yml
- 刀锋行为核对：https://github.com/mariotaku/FruitNinja/blob/main/src/entities/SlashEntity.cpp
- 粒子寿命、尺寸、速度核对：https://github.com/mariotaku/FruitNinja/blob/main/src/engine/particle/PSPParticleManager.cpp
- Tex1 解码工具：https://github.com/mariotaku/FruitNinja/blob/main/tools/lib/tex_decoder.py

独立包收录此前内部测试版中的 12 款经典版 Bada 1.6.1 刀光，以及 ClassicPlus 1.0.0 中的 52 款刀光。BladeFlow 1.0 APK 和源码均独立于这些素材。游戏图像与名称归 Halfbrick Studios。

## 原始默认数据

默认全宽 `18 × start_thickness`，默认拖尾寿命 `200ms × length`；来自半宽 `9 × thickness`、每秒收缩 `45 × (start_thickness-end_thickness)/length` 的几何关系。按屏幕短边对应 320 原始单位统一缩放，横竖屏相同；不使用旧版任意宽度、圆端线段或叠加白芯替代原始纹理。像素刀保留 end_thickness，钢琴刀保留 320 单位的 UV 重复长度，迪斯科按每次划动切换调色板。

每款对应的粒子通道、贴图、每秒数量、延迟、初始数量、速度范围、寿命（原始帧数除以 60）、尺寸/颜色端点、旋转、翻转周期、网格吸附和摩擦均从 XML 读取；发射速度按原代码除以 2，Y 轴转为 Android 坐标。Flame_blade 发射器匹配时忽略大小写。

## 保真边界

Android 悬浮层的输入频率、系统合成透明度及屏幕比例与旧游戏不同。刀锋在 Android Canvas 中重建连续三角网格并插值采样，并非运行原版渲染引擎。粒子摩擦位移使用连续时间解析近似，未复现全部 3D 深度和镜头投影；rotateCycle 摇摆、游戏中的命中、暴击、音效和果汁飞溅不属于系统划动特效。因此使用原始素材和默认配置不等于已完成逐像素、逐帧的一比一验证，也不代表手机中当前水果忍者版本的全部刀光。

全局数值以独立倍率保存，100% 对应各款自身默认值；附加光晕默认 0，不改变原始纹理。切换、收藏或导出不会将倍率写入预设，避免重复叠乘；导入扩展同样受这些全局倍率影响。
