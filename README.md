# BladeFlow 1.0

BladeFlow 是一款 Android 全局刀光拖尾工具，面向 Android 15，最低支持 Android 8。通过 Shizuku 获取触摸位置，可在应用内预览刀光，也可导入离线刀光包。

## 下载

在 [v1.0 Release](https://github.com/2674825843/BladeFlow/releases/tag/v1.0) 下载 `BladeFlow-1.0-Android15.apk`。想用「水果忍者」刀光时，另外下载 `BladeFlow-FruitNinja-1.0.0.bladepack` 并在应用内导入。浏览器限制下载该扩展名时，可以下载 ZIP 版并解压后导入。

要请其他 AI 制作刀光包，可提供 [BladeFlow 刀光包制作 Skill](skills/bladeflow-bladepack/SKILL.md) 所在的整个目录。Skill 包含可直接运行的打包校验脚本。

## 刀光分类

- 「经典」包含软件内置的 60 款 BladeFlow 刀光。后续导入的原创刀光也会显示在这里。
- 「水果忍者」使用独立的 `BladeFlow-FruitNinja-1.0.0.bladepack`。导入后出现分类，包中含此前的 12 款旧版内置刀光和 52 款 ClassicPlus 刀光。
- 同一 ID 再导入会更新对应刀光。此前导入的 ClassicPlus 刀光保留在收藏里，可直接显示在「水果忍者」分类。

## 安装和启动

覆盖安装可沿用已有的自定义刀光与设置。如果升级前选用了内部测试版内置的水果忍者刀光，应用会使用对应的已导入刀光，找不到时会切换为第一款内置刀光。

点击“一键开启刀光”。首次缺少权限时按引导完成授权，返回后自动继续启动；手机重启或 Shizuku 被结束后，仍需要重新激活 Shizuku。通知栏可以暂停或停止。

ColorOS 如触摸权限受限：开发者选项中若开关叫“禁止权限监控”，应开启；若叫“权限监控”，应关闭。名称和位置因系统版本而异。

## 选择和调节

首页点“选择刀光”，进入全屏图片卡片库，点击图片立即应用，长按可查看说明、另存或删除导入刀光。竖屏两列、宽屏三列。图片由实际渲染器自动生成，不是通用图标；静态轨迹仅表示外观，动画可在首页划动预览。

“全局调节”保存的是相对倍率，不会改写原始预设。比如宽度 150% 时，原始刀刃、火焰、钢琴、导入刀光都在自己的默认宽度上乘 1.5；切换不会重置，重复应用不会叠乘。恢复默认后，每款回到自己的初始参数。

收藏、导出与备份保存基础刀光数据，避免将全局倍率重复写入各款。新导入刀光同样使用当前全局倍率。

## 在聊天里继续增加刀光

1. 描述想要的纹理、颜色、刀锋、粒子和拖尾效果。
2. 下载给你的 `.bladepack` 文件。
3. 软件内点“导入刀光包”，选择并导入，新刀光加入收藏，不需要重装。

不需要配置 AI API。包只包含图片和参数，不执行程序代码；能新增的效果以当前数据格式支持的渲染能力为限，见 `BLADEPACK-FORMAT.md`。同一 id 再次导入会更新相应刀光，其余收藏保留。

附带 `examples/sample.bladepack`，含星空流萤、玫瑰花雨、青焰双锋，用于验证旧包兼容性。

## 范围和隐私

支持所有应用 / 仅指定应用 / 排除指定应用，以及按百分比设置屏幕区域。横竖屏自动映射，可手动旋转和镜像校准。指定应用切换检测约有 1 秒延迟；锁屏不绘制，系统安全页面可能隐藏悬浮窗。

悬浮层不接管、注入或重放触摸。瞬时坐标只用于绘制，不录屏、不记录轨迹、不读取文字。本软件不联网，不扫描手机里的游戏，不读取游戏私有目录。

刀光包最大 12MB，每包最多 256 款、每张 PNG 最大 512KB / 1024×1024。最多收藏 256 款自定义刀光。卸载会清除收藏，请先导出备份。

## 构建和验证

JDK 17+、Android SDK Platform 35、Build Tools 35.0.0。在 `local.properties` 填本机 SDK 路径。

Linux/macOS：`./gradlew :app:assembleRelease :app:testDebugUnitTest :app:lintRelease`

Windows PowerShell：`.\gradlew.bat :app:assembleRelease :app:testDebugUnitTest :app:lintRelease`

本地测试可运行 `./gradlew :app:assembleDebug`。签名发布构建使用本地 `signing.properties` 和自己的签名密钥。

原生绘图测试使用 Android 15 / Robolectric，覆盖纹理、多组粒子、图库、全局设置持久化、导入导出以及旧包兼容性。

## 依赖与素材

Shizuku API / Provider 13.1.5：MIT，许可见 `SHIZUKU-LICENSE.txt`。AndroidX Annotation：Apache-2.0。JUnit / org.json / Robolectric 仅用于测试。

独立的水果忍者刀光包使用此前已经整理的刀光资源，相关来源见 `CLASSIC-SOURCES.md`。
