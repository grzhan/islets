![浮岛 Islets · 为 PICO Space Pro 打造的空间组件](docs/media/banner.png)

**浮岛**让你在 PICO 共享空间里布置自己的工作区。把待办贴在投屏左侧，把播放器放在手边，休息时伸手逗逗桌上的小猫。头显端有 **121 个组件**，其中 117 个可以在网页上预览。在头显上，还可以添加已安装应用提供的 Android 小组件。

[在线组件库](https://grzhan.github.io/islets/)　·　[下载](https://github.com/grzhan/islets/releases/latest)　·　[安装](#安装)　·　[使用指南](docs/guide.md)　·　[定制开发](#定制开发)　·　[Apache 2.0](LICENSE)

**4.5.0 新增** [随手卷尺](docs/widgets.md#空间工具) `#122`、[八音盒卡片与桌面摆件](docs/3d.md) `#123` 和 `#124`、[速写木偶](docs/3d.md#立体窗口) `#125`。在头显的组件库里按编号查找。空间摆件首次摆放时按需下载模型，缓存后可以离线重开。

## 亮点组件

| [黄金价格](docs/markets.md#切换收藏与查价) · `#105` | [天气](docs/weather.md) · `#101` |
| :---: | :---: |
| [![COMEX 黄金期货日内走势、涨跌幅与报价延迟示例](docs/media/gold.webp)](https://grzhan.github.io/islets/#widget-105) | [![上海天际线、体感温度和五天预报示例](docs/media/weather.webp)](https://grzhan.github.io/islets/#widget-101) |
| 「大宗商品」默认显示 COMEX 黄金期货。拖动曲线查价，在 1 小时、日内、近一周和近一月之间切换。报价有延迟。 | 左右滑动切换收藏的城市，查看当地时间、体感温度和五天预报。窗外的城市天际线也会随昼夜和晴雨变化。 |

| [发财树](docs/3d.md#平面组件) · `#109` | [世界时钟](docs/markets.md#102--世界时钟) · `#102` |
| :---: | :---: |
| [![发财树的金莲、青花、金鱼和山月四款花盆轮播](docs/media/money-tree.webp)](https://grzhan.github.io/islets/#widget-109) | [![世界时钟的海上日月、青瓷、星轨和点阵表盘轮播](docs/media/world-clock.webp)](https://grzhan.github.io/islets/#widget-102) |
| 转动花盆，轻点小树浇水。每天第一次浇水会长出一颗新芽，最多六颗。点「换花盆」试试四种釉色和纹样。 | 左右滑动切换九款表盘。「海上日月」里的海湾会随当地时间变色。点城市栏可离线搜索，时钟自动适应夏令时。 |

| [分组工作区](docs/guide.md#分组模式) | [正在播放与黑胶唱机](docs/player.md) |
| :---: | :---: |
| ![在四张卡片中移出番茄钟，再撤销恢复布局](docs/media/group.webp) | ![从专辑封套切换到黑胶唱机，拖动进度并查看双语歌词](docs/media/player.webp) |
| 一起移动整组卡片，单独调整每张卡的大小和位置。误移出后，9 秒内可以撤销。 | 让 `#26` 跟随头显音乐应用，或用 `#77` 播放本地音乐。点唱片换视图，点歌词跳到那一句。 |

### 空间摆件

在组件库搜索 `3D`，可以找到 [8 张实时三维卡片和 10 个独立空间摆件](docs/3d.md)。卡片能嵌进工作区，摆件则可以单独摆在桌上，绕到背后看，伸手和它互动。

[![桌面宠物、悬浮小岛和瓶中天气的模拟触碰回放](docs/media/hero.webp)](https://grzhan.github.io/islets/#3d)

*点击动图进入 [3D 体验](https://grzhan.github.io/islets/#3d)，也可以直接打开[桌面宠物](https://grzhan.github.io/islets/#widget-117)、[悬浮小岛](https://grzhan.github.io/islets/#widget-118)或[瓶中天气](https://grzhan.github.io/islets/#widget-115)。*

摸摸柑橘猫的头，等它眯起眼睛。按住小岛的瀑布，看水雾里浮出彩虹。轻拂瓶子里的云层，给灯塔下的海湾带来一场雨。

### 试试这几组搭配

- **让伙伴和发财树住进[浮岛家园](docs/home.md)。** 点「电子宠物」`#82` 的蛋，随机遇见第一只伙伴。和它玩一会儿，再去「发财树」`#109` 浇水，收一颗金果。金币能换玩具，纪念钱能挂成风铃。每个照料日开一朵花，听它们连成曲子，满 28 朵还可以建一座花岛。
- **把一次专注变成一株植物。** 在「待办清单」`#2` 点任务名，选「设为专注任务」，再去「番茄钟」`#1` 开始计时。完成一轮后，「专注复盘」`#10` 会记下这段时间，「专注花园」`#83` 会长出一株植物。
- **把星空从卡片带到桌面。** 在「星空盘」`#37` 选城市、拖动时间找行星，再摆出「太阳系」`#116`，拨动轨道，点土星看特写。
- **在投屏边留一栏晨间资讯。** 把「天气」`#101` 和[沪深港股、美股、商品或加密货币行情](docs/markets.md)放在一起，开工前扫一眼。公开报价可能延迟。

4.5.0 也加入了三项此前在网页上预览的组件。用[今日要闻](https://grzhan.github.io/islets/#widget-119)筛选频道、地区和关键词，或打开 [AI 任务](https://grzhan.github.io/islets/#widget-121)和 [AI 重置福利](https://grzhan.github.io/islets/#widget-120)，查看任务提醒和额度重置记录。

[浏览组件清单](docs/widgets.md) · [摆件手势与声音](docs/miniature-audio.md) · [天气与城市](docs/weather.md) · [Windows 浮岛互联](companion/README.md)

## 安装

目标设备为 **PICO Space Pro**，应用要求 Android API 35 及以上、`arm64-v8a` 和 PICO 空间运行环境。GitHub 版的应用 ID 是 `dev.goldpulse`。本分支供 Vibe Lab 云端打包，使用独立的 `dev.goldpulse.vibelab`，两个版本分别保存数据。

### 在 Vibe Lab 中更新

已经从 Vibe Lab 安装的用户，请在头显的 Vibe Lab 中更新「浮岛 Islets」，保留原来的工作区和设置。GitHub 版和本地调试包无法直接覆盖平台签名的应用。

### 单独安装 GitHub 版

从 [GitHub Releases](https://github.com/grzhan/islets/releases/latest) 下载头显端 **APK**。需要电脑互联时，再下载 **Windows x64 ZIP**。发布页提供 SHA-256 校验值和签名说明。

**从 4.4.1 升级**　10 个空间摆件改为按需下载，升级后首次摆放或恢复窗口时请保持联网。阅读书架、灯塔点灯、二十四点和节奏回声已从组件库下架，如需查阅书架记录，请先在旧版中查看。

在头显上开启开发者模式和 USB 调试。电脑安装 Android SDK Platform-Tools，把 `adb` 加入 PATH。用 USB 连接并在头显里确认调试授权，在 APK 所在目录运行以下命令，把文件名换成你的安装包名称。

```sh
adb devices
# 确认目标设备的状态为 device 后再安装
adb install -r Islets-4.5.0-arm64-v8a.apk
```

看到 `Success` 后，从头显应用列表打开「浮岛」。首次启动默认显示黄金和 BTC 两张行情卡，可按需关闭。若更新时提示签名不匹配，请使用与旧版签名相同的安装包。**卸载或清除数据会丢失本机记录，浮岛没有云同步。**

### 从源码构建

用 Android Studio 打开仓库根目录，或配置好 JDK 21 和 Android SDK 35 后使用仓库自带的 Gradle 8.13 Wrapper。SDK 路径可通过 `ANDROID_HOME` 或根目录 `local.properties` 的 `sdk.dir` 指定。首次构建需要联网下载依赖，包括 PICO Spatial SDK 6.3.4。

```powershell
# Windows PowerShell，在仓库根目录执行
.\gradlew.bat :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

macOS 和 Linux 将构建命令换为 `./gradlew :app:assembleDebug`。Windows 也可直接运行 [Build.cmd](Build.cmd)，它会调用 Gradle Wrapper 构建调试包。

Debug 默认内置全部摆件。用 `./gradlew :app:assembleRelease` 构建时，111 至 118 号以及 124、125 号空间摆件改为按需下载。只有摆放、恢复已打开的摆件或切换到新款式时才会请求对应的模型。缓存可用时无需重新下载。随手卷尺与 123 号八音盒卡片的资源均已内置。电子宠物、发财树和破壳动画仍可离线使用。

调试按需下载可加 `-PisletsModels=cdn`，需要完整离线包可加 `-PisletsModels=bundled`。Release 输出需要签名后才能安装。替换 GLB 前请阅读[模型发布与缓存](docs/model-delivery.md)。

### 第一次打开

1. 进入「组件库」，按名称、编号或关键词搜索。点卡面预览，点星标收藏。独立模式选「打开」，空间摆件选「摆放」。
2. 想围着投屏排布卡片，切到「分组模式」，选左侧栏、右侧栏或顶部栏。每组最多 6 张，合计 18 张。摆件独立放置，不占格子。已安装应用提供的日历等组件可从[「Android 组件」](docs/guide.md#android-组件)授权添加。
3. 用「工作区切换器」`#25` 保存当前组合。独立和分组模式分别保存。浮岛记住组内排版，房间里整扇窗口的位置和角度由 PICO 系统管理。

**电脑互联**　PC 性能仪表、快捷键面板、局域网投递箱（`#28` 至 `#30`）和 AI 任务（`#121`）需要 [Windows 浮岛互联](companion/README.md)。电脑与头显接入同一可信局域网，解压后运行 `Islets-Link.exe`，在头显点「配对电脑」，核对两端的六位数字后在电脑端确认。预设快捷键需要单独开启。

## 定制开发

内置组件随 APK 打包。只想换配色、调整精选顺序或试做一个组件，可以从 [Kotlin 源码目录](app/src/main/java/dev/goldpulse) 开始。

| 想改什么 | 从哪里入手 |
| --- | --- |
| 主题与图标 | [Appearance.kt](app/src/main/java/dev/goldpulse/Appearance.kt) 管理深浅主题和配色。[图标源文件](design/islets.svg)保留了三个可编辑图层，见[导出方法](docs/guide.md#应用图标)。 |
| 组件库 | [WidgetIndex.kt](app/src/main/java/dev/goldpulse/WidgetIndex.kt) 的 `featuredIds` 决定精选顺序，`WidgetSpec` 定义名称、分类和搜索词。[Library.kt](app/src/main/java/dev/goldpulse/Library.kt) 绘制卡片和示例。 |
| 窗口与分组 | [App.kt](app/src/main/java/dev/goldpulse/App.kt) 管理窗口，[Groups.kt](app/src/main/java/dev/goldpulse/Groups.kt) 保存布局，[Board.kt](app/src/main/java/dev/goldpulse/Board.kt) 处理拖动与缩放。 |
| 三维场景 | [ScenePanel.kt](app/src/main/java/dev/goldpulse/ScenePanel.kt) 加载卡片内的离线场景。[Miniatures.kt](app/src/main/java/dev/goldpulse/Miniatures.kt) 创建立体窗口，[MiniMotion.kt](app/src/main/java/dev/goldpulse/MiniMotion.kt) 驱动模型。见[模型烘焙与手势处理](docs/3d.md#开发与复现)。 |

**没有头显也能预览 3D。** 安装 Node.js，在根目录执行 `node tools/showcase.cjs Islets-3D.html`，用启用硬件加速的 Chrome 或 Edge 打开生成的文件。拖动切换视角，左右键切换场景，按 `R` 复位。桌面图鉴使用示例数据，近距离手势需要在头显上验证。

### 添加一张离线计数卡

用 [v4.4.1 源码](https://github.com/grzhan/islets/tree/v4.4.1) 做一次本地练习。这个版本的组件按编号连续排列，最后一项为 `118`，示例接着用 `119`。4.5.0 已将这个编号用于「今日要闻」，请用下方的独立测试包练习。合入其他版本前，按目标版本的清单分配新编号，避免与已有窗口和本机记录冲突。

**1. 注册组件。** 在 `WidgetIndex.kt` 的 `widgets` 列表末尾追加一项。

```kotlin
WidgetSpec(119,"计数器","点按累计次数，随时归零",5,"离线","counter 计次"),
```

**2. 添加图标。** [Glyphs.kt](app/src/main/java/dev/goldpulse/Glyphs.kt) 按 `id - 1` 取图标，在 `glyphs` 的路径列表末尾追加这一行，保留旧编号的占位。

```kotlin
"M4 12H20 M12 4V20",
```

**3. 画出数字和按钮。** 在 [Face.kt](app/src/main/java/dev/goldpulse/Face.kt) 的 `Face.render()` 中，紧接 `110->fishTank()` 添加分支。这里的 `d` 是按组件编号保存的本机记录，`v` 用于临时界面状态。

```kotlin
119 -> {
    middle(d.n("count").toString(), 190, size = 64)
    buttons(
        "归零" to { d.set("count" to 0) },
        "加一" to { d.add("count") }
    )
}
```

**4. 验证预览和保存。** 在 `Library.kt` 的 `Pad.example()` 中为 `when(id)` 增加 `119 -> d.set("count" to 7)`。在 [WidgetCheck.kt](app/src/qa/java/dev/goldpulse/WidgetCheck.kt) 中将 `widgets.size` 和 `widgetsByKey.size` 的预期值都改为 `119`，保留连续编号检查。

```powershell
.\gradlew.bat -PisletsQa=true :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

[真机测试与图册生成](docs/testing.md)使用独立的 `dev.goldpulse.qa` 包。它与普通调试包共用 APK 输出路径，安装前注意核对包名。安装后搜索 `counter`。预览应显示 7，首次打开应为 0。点「加一」后关闭再打开，确认数字保留，再试试分组和深色模式。

如果组件需要定时刷新或拖动手势，参考 [WidgetHooks.kt](app/src/main/java/dev/goldpulse/WidgetHooks.kt) 的 `Pad.advance()` 和 `InteractiveLayer()`。

网页组件库可以离线运行。[下载离线版](https://github.com/grzhan/islets/archive/refs/heads/gh-pages.zip)，完整解压后打开 `index.html`。已有源码可以直接打开 [docs/index.html](docs/index.html)。更新组件后，运行 `node tools/build-pages.cjs` 重新生成清单和 3D 资源，详见[网页组件库维护指南](tools/pages/README.md)。

## 数据与许可

清单、日记、布局和偏好保存在头显本机。录音、通知访问和文件读取按功能授权。「正在播放」和「黑胶唱机」默认开启联网歌词补全，可在「…」里关闭。详见[数据来源与权限](docs/data.md)和[音乐与歌词](docs/player.md)。

项目采用 [Apache License 2.0](LICENSE)，原有版权声明见 [NOTICE](NOTICE)。第三方库、素材和在线服务遵循各自的许可与使用条款，详见[第三方声明](app/src/main/assets/licenses)和[数据来源](docs/data.md)。天气由 [Open-Meteo](https://open-meteo.com/) 提供，按 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 署名。当前使用非商业免费接口，商业分发前请核对服务条款。
