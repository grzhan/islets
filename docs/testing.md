# 浮岛 4.5 验证方式

## 两个独立的安装包

本分支正常构建 `dev.goldpulse.vibelab`。显式传入 `-PisletsQa=true` 时才包含 `app/src/qa` 下的测试入口、图片与静音 WAV 的临时文件提供者，应用 ID 变为 `dev.goldpulse.qa`。两者输出路径相同，部署前先核对包名。不要卸载用户版本，不要把测试包当作普通更新。

用已配置的 JDK 21、Android SDK 35、Gradle 8.13、Node.js 和 PowerShell 7，在项目根目录执行以下命令。将 `$serial` 替换为目标测试头显，指定现有的 ADB 连接即可。

```powershell
$serial = '设备序列号'
.\gradlew.bat -PisletsQa=true :app:assembleDebug
adb -s $serial install -r app/build/outputs/apk/debug/app-debug.apk
.\tools\Test-Headset.ps1 -Serial $serial -Online -PreviewDirectory .\build\preview
```

- 不加 `-Online` 可跳过公开接口检查。不加 `-PreviewDirectory` 可跳过 388 张截图与 HTML 图册导出。导出请指定一个新的目录，每次会校验 4 组各 97 张原生 960 × 720 WebP 预览。图册数据取自 WidgetIndex.kt 和 [组件用法](widgets.md)。
- 测试结束后，确认包名为 `dev.goldpulse.qa` 再移除测试应用。重新运行 `.\gradlew.bat :app:assembleDebug :app:lintDebug` 或在这台电脑上运行 `Build.cmd --offline` 生成正常安装包。调试包位于 `app/build/outputs/apk/debug/`。
- 在测试版执行 `adb -s $serial shell am instrument -w -e mode layout -e start 1 dev.goldpulse.qa/dev.goldpulse.WidgetCheck` 可重置**测试版**的模拟布局。参数 1 为便签与六爻两个独立窗口，2 为番茄、待办与宠物组成的顶栏。再启动 `dev.goldpulse.qa/dev.goldpulse.LaunchActivity`，可以在真实 Shared Space 中检查冷启动。布局命令会替换测试版偏好。

## 覆盖范围

| 测试 | 检查内容 |
| --- | --- |
| behavior | 待办、跨组件专注、四轮长休、日程、打卡、白板、便签、提词器、记忆卡、分账、二维码回读、颜色、时区、RSS、安全输入与奇趣组件等多步操作。 |
| games | 七种游戏的状态转换。逐关执行 12 组推箱解和 16 个逻辑画图案。 |
| groups | 明暗主题、布局模板、空格、拖动缩放、恢复。用三组 18 张卡交换分组、回滚并重新读取位置，检查无效快照不会部分生效。 |
| sky、gallery | 农历与节气、日期双向转换、全部 30 幅离线画作解码。 |
| media、audio | 测试文件的相框轮播、锁定、音频读取与定位，检查 PCM 生成及节拍间距。使用静音 WAV，不读取用户相册和曲库。 |
| device | 检查系统提供的电池、内存以及网络流量读数。 |
| news、newsLive | 119 号今日要闻的多源解析、缓存、时间范围、跳页、地区与频道组合筛选、搜索、摘要和稍后读。联网模式另查实际报道、配图和明暗布局，保存计数至 `files/qa/news.txt`。 |
| resets | 120 号 AI 重置福利的事件去重、重置卡筛选、预告与预测过期、原帖链接和刷新间隔。联网检查用 `internet 120 120` 单独请求 WhenReset，同一设备请至少间隔 5 分钟。 |
| tasks | 121 号 AI 任务的 Codex 与 Antigravity 完成提醒、去重、静音开关和渲染。可选参数 `-e pair IP_校验码` 从已开启监测的电脑获取真实读数，需在 20 秒内核对测试包 `files/qa/check.txt` 的配对码并允许连接，测试结束即断开。 |
| clicks | 每张新卡四种状态的绘制与触控区域边界校验。用独立数据逐个调用安全的卡面动作并重绘。跳过会进入授权、文件、网络播放、外部应用或远端操作的卡片。 |
| wxcheck、places | 检查城市数据库、时区、旧编号、收藏数据结构、夏令时重叠时刻、极昼极夜、五个跟随组件、搜索排序和卡片触控区。 |
| dials | 九款表盘与选择器、变色海湾、日界与城市切换、保存后重新加载。 |
| tapecheck | 72 个预置代码唯一性、代码匹配与无效输入、错标的或换合约后的历史隔离、收藏与周期、触控区域和首页入口。 |
| overview | 四个市场共六页批量报价，核对每页代码、数据和绘制。 |
| tapelive | 直接请求公开报价、走势及缓存读回，检查四个周期的数据量与价格。脚本在线模式各市场默认抽查一个标的。 |
| wxlive | 从头显直接请求六个地点的天气和一次联网补搜。检查当地日期、时间和五天预报。 |
| internet | 从头显请求降雨、空气、汇率、RSS、GitHub、自选、交易日、财经事件、球赛和剧集数据，检查返回结构和渲染。依赖外部接口的即时可用性。 |

这些检查使用真实 Android 绘图、数据模型与动作回调，不等同于用户戴上头显逐项点按。麦克风、实际通知与播放器会话、系统文件选择器、用户提供的电台和电脑真实快捷键应由使用者按需启用。静态分析不会替代设备测试。

## 天气窗口与城市选择

在已安装测试包的头显中，以下可选检查会打开浮岛测试窗口，并覆盖测试包自身的布局、城市和收藏。仅在隔离的测试包中运行。每次测试前清除该测试包的临时状态，确保从相同的初始收藏顺序开始。

```powershell
$qa = 'dev.goldpulse.qa'
$runner = "$qa/dev.goldpulse.WidgetCheck"
foreach ($layout in 3,4) {
    adb -s $serial shell pm clear $qa
    adb -s $serial shell am instrument -w -e mode layout -e start $layout $runner
    adb -s $serial shell am instrument -w -e mode wxwindow $runner
    adb -s $serial shell run-as $qa cat files/qa/window.txt
}
```

`3` 打开独立天气窗口，`4` 打开包含天气的顶栏分组。两种模式都会向各自窗口派发点按、滑动和输入，检查选择上海、收藏东京、搜索纽约、在美国加州找到洛杉矶及选择杭州区县。分组模式额外检查组件位置和联动。每次应输出 `status=PASS`。测试使用 Android 窗口输入事件，不操作系统的其他窗口。

`weather` 模式按 [WeatherChecks.kt](../app/src/qa/java/dev/goldpulse/WeatherChecks.kt) 的顺序绘制 88 个示例地点。通过 `-e start 1 -e end 10` 等参数分批选择范围，`-e dark true` 切换到深色和当地夜雨样例。图片位于测试包的 `files/qa/wx编号.png` 中。昼夜版本共用文件名，需要分别导出。

## 其他工具

- 在项目根目录运行 `node tools/check-levels.cjs` 或 `node tools/make-sudoku.cjs` 会重新生成关卡或数独资源，分别做可解性和唯一性检查。无需在每次构建时执行。
- 在配套工具目录运行 `go test -count=1 ./...` 和 `go vet ./...`。测试使用模拟快捷键处理器，不向桌面发送真实按键。

## 行情与表盘专项检查

在隔离的测试包中执行，以下命令会打开短暂的测试窗口，调整测试包自身的标的、城市和布局。每个命令应返回 `status=PASS`。窗口测试使用自身的 Android 触摸事件和文本编辑连接。重启读取的窗口选择、图表周期、收藏、城市及组内位置应与操作后的值相同。

```powershell
$qa = 'dev.goldpulse.qa'
$runner = "$qa/dev.goldpulse.WidgetCheck"
foreach ($layout in 1,2) {
    adb -s $serial shell am instrument -w -e mode tapelayout -e start $layout $runner
    adb -s $serial shell am instrument -w -e mode tapewindow -e start 1 $runner
    adb -s $serial shell am instrument -w -e mode tapewindow -e start 2 $runner
    adb -s $serial shell run-as $qa cat files/qa/windows.txt
}
foreach ($first in 1,13,25,37,49,61,73) {
    $last = [Math]::Min($first + 11, 77)
    adb -s $serial shell am instrument -w -e mode tapelive -e start $first -e end $last $runner
    adb -s $serial shell run-as $qa cat files/qa/markets-$first.txt
}
adb -s $serial shell am instrument -w -e mode marketbackup $runner
```

- 布局 1 为美股行情和中国股市两个独立窗口。布局 2 为四个行情组件和世界时钟组成的顶栏。点按、选择、切换周期、滑动、图表查价及输入股票代码都通过窗口派发。
- 全量行情编号 1 至 12 为期货，13 至 24 为加密货币，25 至 48 为美股，49 至 72 为中国股市，73 至 77 额外验证 PLTR、SH601857、F、SH510300、HK80700。完整检查依赖市场开市进度和网络，刚开盘时可能还没有足够的分时样本。
- `marketbackup` 检查部分美股的腾讯备用接口，同时记录黄金的 Yahoo 和东方财富接口实际可用性。后两项是可选探测，需单独查看 `WidgetCheck` 日志。
- `dials`、`tapecheck`、`overview` 和 `tapelive` 可加 `-e dark true` 检查深色渲染。

## 4.3 三维场景

用前文的独立测试包。确认测试设备可用且头显已唤醒。以下 PowerShell 命令只向测试包派发动作。每项应返回 `status=PASS`，请串行运行。

```powershell
function Invoke-IsletsSceneCheck {
    param([string]$Mode,[int]$Start,[int]$End,[bool]$Dark=$false)
    $theme=$Dark.ToString().ToLowerInvariant()
    $runner='dev.goldpulse.qa/dev.goldpulse.WidgetCheck'
    $result=adb -s $serial shell am instrument -w -e mode $Mode -e start $Start -e end $End -e dark $theme -e example true $runner
    $result
    if ($LASTEXITCODE -or !($result -match 'status=PASS')) { throw "Failed $Mode $Start-$End" }
}

foreach ($dark in @($false,$true)) {
    foreach ($test in @(1,2,3)) {
        Invoke-IsletsSceneCheck scenes $test $test $dark
    }
}
foreach ($span in @(@(111,113),@(114,116),@(117,118))) {
    Invoke-IsletsSceneCheck miniPrepare $span[0] $span[1] $true
    Invoke-IsletsSceneCheck mini $span[0] $span[1] $true
}
```

- `scenes` 的第 1 组运行七个平面组件的交互与放大检查。第 2 组四开宠物、壁炉、水族箱与发财树。第 3 组四开银龙鱼、月相、星空与宠物。月相和星空在没有操作时按需绘制，空闲帧数可以为零。
- 结果在测试包的 `files/qa/scenes1.txt` 至 `scenes3.txt`。图片从测试应用自己的虚拟显示器获取，包含实际 WebView 图层。浅色与深色会使用相同文件名，保存图片时请按轮次分别导出。
- `mini 112 112` 检查缸底贝壳和寄居蟹的独立响应、边缘追手、同一帧改变投喂位置和五条鱼各自的吞咽时刻。`node tools/check-tanks.cjs` 对照七十四号组件的 3、5、7、9 条鱼和图鉴中的五条鱼，检查饲料是否落入张开的嘴。
- 在本机用 `kotlinc app/src/main/java/dev/goldpulse/ReefSchool.kt tools/ReefSamples.kt -include-runtime -d reef.jar` 编译与摆件相同的鱼群运动代码。执行 `java -jar reef.jar school.bin 238` 模拟正反面追手、连续点喂、左右急转和松手。用 `node tools/check-reef.cjs --poses=school.bin` 逐帧检查采样位置，包含手势弯曲的水草和贝壳张开的范围。生成的 jar 和 bin 是临时文件，可输出到系统临时目录。
- `node tools/check-pets.cjs` 遍历 5 只伙伴和 5 种装扮组合，分别采样 465 帧。检查地面、装饰物遮挡、手腕和翼根关节、零食与嘴部的距离。`mini 117 118` 另用 PICO 碰撞查询从前后方测试左右掌心、头顶、尾巴和龙翼，核对击掌与喂食动作。
- `miniPrepare` 重设测试包的已开窗口和演示数据。该命令的 `dark` 参数沿用测试入口，表示是否在分组模式中打开摆件。`mini` 在 Shared Space 创建立体窗口，检查模型载入、动作节点、暂停和资源释放，不抓取房间画面。若窗口位于后台，测试会直接推进动画时钟。单独指定 `113 113` 会在独立模式跑七轮换季，在分组模式跑两轮。`117 117` 连续跑两轮换伙伴。检查每次切换后的旧实体、盆托位置与比例，记录每轮进程内存。
- `mini` 还会从不同方向对当前摆件执行原生碰撞查询。先查全部碰撞，再单独核对最近命中，日志中 `ray-check` 的两列应当一致。物理场景在后台可能会暂停，测试会等待窗口回到前台。若出现 `No active collision`，请核对头显是否在佩戴中，并检查日志的 `active` 状态。持续处于前台时仍未命中应视为碰撞回归。
- [MiniTouchChecks.kt](../app/src/qa/java/dev/goldpulse/MiniTouchChecks.kt) 将模型触点转换到窗口坐标，再通过应用的输入处理路径转回模型坐标。检查位置误差、手势独占、空闲与按住时的动作、旧特效资源释放，以及天气设置等副作用。测试只回放人工生成的轨迹，不验证真人手势的系统识别率。单次模拟姿态写到测试包的 `files/qa/contact`，只含模型局部变换和可见性。
- 不连接头显也可以运行 `./gradlew :app:testDebugUnitTest`。覆盖按压深度、轻点位移和时间阈值、双手冲突、输入丢失、旋转惯性以及跨过角度接缝的情况。另测四种帧率下两面上色、三档火势、暂停与移出火焰、手离开后的气流衰减。海鹦用 5 组帧率和 36 个目标点检查接触、跟随、转身、返回和避让高度，另测中途再次接触、转碰风车及接触事件丢失。
- `scenes 109 109` 单测发财树的浇水、长芽和四次换盆。检查每次换盆后是否仍为同一个 WebView，并核对湿度与旋转角度。`node tools/check-tree.cjs` 检查水壶出水口、转动中的 208 次水滴落点、六次发芽和 120 组取景。
- `node tools/check-bonsai.cjs` 检查四季盆景的关节、盆托范围、洒水和凤蝶起落。`node tools/check-bottle.cjs` 检查瓶壁间距、船身吃水、降水落点、闪电时序和灯塔光束。将 `app/src/main/java/dev/goldpulse/` 下的 `MiniTouch.kt`、`HarborMotion.kt` 与 `tools/HarborSamples.kt` 一起用 `kotlinc` 编译为带运行库的 jar。运行 `java -jar harbor.jar bay.bin 64`，再运行 `node tools/check-bottle.cjs --poses=bay.bin`，检查不同频率下推船与松手时，船、泡沫和岸边建筑是否相交。
- 在项目根目录运行 `node tools/check-sky.cjs`、`node tools/check-island.cjs`、`node tools/check-orbits.cjs`、`node tools/check-tanks.cjs`，检查星图取景、岛上结构、行星空间与鱼群路径。`node tools/check-atlas.cjs` 检查纹理边界与昼夜贴图颜色。小岛的检查还包括风车扫过的范围、海鸥与飞沫的运动范围和完整一圈取景。离线模型预览的生成方式见[三维场景](3d.md)。
- `node tools/check-lunar.cjs` 检查月食、放大和拖动。`node tools/check-sky.cjs` 也检查两种窗口的标注位置与点选。完成一次调试编译后，可用 JDK 17 或更新版本执行 `java -cp CLASSPATH tools/SkyDirections.java`，类路径含 `app/build/tmp/kotlin-classes/debug` 和 Kotlin 标准库。它对照当日赤道坐标与 J2000 投影。`tools/LunarSeries.java` 使用同一类路径，文件开头列出了全年抽样和图鉴食相数据的生成命令。
- 运行 `node tools/check-hearth.cjs` 检查三档火势与反复拨火的 9,600 帧，覆盖 2,240 个烤串姿势，检查棉花糖与木柴、火尖与窗口、余烬与控制条的间距，以及场景退出时的纹理释放。运行 `node tools/check-pets.cjs` 检查五只宠物在摆件和卡片中的动作与底座装饰是否相交。运行 `node tools/check-reef.cjs --long` 检查鱼群在常态与连续投喂时是否穿过玻璃、礁石与邻近鱼身。
- 在 PICO Space Pro 和 TTWebView 138 上实际运行时，七个平面场景均选用了 WebGPU。桌面另行检查 WebGL 2 回退、图形上下文恢复和拖动后保持视角。头显设备的固件、同时打开的窗口数量和是否佩戴都会影响结果。建议佩戴时确认立体窗口的相对大小、遮挡、可点击范围和长期舒适度。

### 按需下载测试

按[模型发布与缓存](model-delivery.md)检查生产清单。执行 `.\gradlew.bat :app:testDebugUnitTest`，其中 `MiniModelStoreTest` 覆盖并发去重、并发下载的空间检查、缓存重用、损坏恢复、取消、重定向、下载长度及两组摘要。头显测试使用上面的 `Invoke-IsletsSceneCheck` 函数和独立测试包。首次完整下载约 193 MB。

```powershell
.\gradlew.bat -PisletsQa=true -PisletsModels=cdn :app:assembleDebug
adb -s $serial install -r app/build/outputs/apk/debug/app-debug.apk
Invoke-IsletsSceneCheck library 117 117
Invoke-IsletsSceneCheck library 124 124
Invoke-IsletsSceneCheck library 125 125
foreach ($span in @(@(111,113),@(114,116),@(117,118),@(124,124),@(125,125),@(124,125))) {
    Invoke-IsletsSceneCheck miniPrepare $span[0] $span[1] $true
    Invoke-IsletsSceneCheck mini $span[0] $span[1] $true
}
Invoke-IsletsSceneCheck miniCache 1 1
foreach ($start in @(113,117)) {
    Invoke-IsletsSceneCheck miniPrepare $start ($start+1) $true
    Invoke-IsletsSceneCheck miniRecovery $start ($start+1) $true
}
```

- 在全新测试包中查看 117、124 和 125 的详情页，确认 `cache/mini-models-v1` 尚无模型。初次摆放及切换的日志应为 `source=cdn`。分别摆放 124、125 时应各下载一份，最后一次一起打开应都显示 `source=cache`。其余摆件同样可以重复运行 `miniPrepare` 和 `mini` 验证缓存。离线包则显示 `source=asset`。
- `miniCache` 禁止测试下载器访问网络，确认 17 份缓存均可读取，并在独立临时目录检查离线缺失、下载取消和重新下载。报告位于测试包 `files/qa/miniCache.txt`。
- `miniRecovery` 在测试包中暂时阻止写入下一款缓存，核对换款失败时保存的选择、返回上一款和重试。结束后恢复测试文件。先跑完整的 `mini` 再测恢复。

### 浮岛家园

普通构建下执行 `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug`。`HomesteadTest` 覆盖随机相遇、重复确认、单养与双养、跨日与漏天、多个伙伴、本领、延期摇钱、风铃、专注奖励、商店和攒币目标。`HomeMusicTest` 检查风铃、星纹、花曲的音符与节拍。`FlowerIsleTest` 检查满页建岛、跨页展示、免费装修以及三种 365 天预算。再执行 `node tools/check-home.cjs`、`node tools/check-pets.cjs`、`node tools/check-tree.cjs`，检查关节、投影点按、星纹、摇钱落点、四种花盆以及装扮与玩具的组合。

用 `node tools/check-hatch.cjs` 检查五种伙伴在不同加载时长下的破壳动画。测试会检查探头前的可见性、跳跃时耳朵和芽的留白、跳过及重放后的模型复位。

在独立 QA 包中使用上面的 `Invoke-IsletsSceneCheck`，按顺序运行下列检查。测试通过模拟存档推进日期，无需修改头显时钟。

```powershell
Invoke-IsletsSceneCheck home 1 1
Invoke-IsletsSceneCheck home 1 1 $true
Invoke-IsletsSceneCheck homeReopen 1 1
Invoke-IsletsSceneCheck homeLife 1 1
Invoke-IsletsSceneCheck audio 1 1
Invoke-IsletsSceneCheck scenes 820 820
Invoke-IsletsSceneCheck scenes 821 821 $true
Invoke-IsletsSceneCheck scenes 822 822 $true
Invoke-IsletsSceneCheck scenes 823 823 $true
Invoke-IsletsSceneCheck scenes 824 824
Invoke-IsletsSceneCheck scenes 82 82 $true
Invoke-IsletsSceneCheck scenes 109 109 $true
Invoke-IsletsSceneCheck scenes 2 2 $true
```

- `home` 走真实卡片的按钮和对话框，检查热区、未起名重开、旧档继承、跨窗口互访、领取与扣款、收支、重复点击及偏好重读。持久化用测试包的 `home-test` 偏好。
- `homeReopen` 紧跟 `home` 单独启动，在新进程读取上一轮未起名的相遇记录，核对伙伴、零余额与空账本，并确认不能重复领取。
- `homeLife` 构造 260 周、1,820 朵花和 780 件收藏，检查旧格式迁移、玩具位置、收支和重读。再玩一天，检查先留影再浇水时当天的花变成金色，旧合影仍保留粉花和原来的风铃。测试包的 `files/qa/homeLife.txt` 记录提交耗时，单位为微秒。计时包含主线程的存档序列化和异步提交，不包含后台磁盘写入。
- `audio` 让游戏的合成器向缓冲区输出单声道 PCM，检查峰值、播放结束与尾部静音。可从测试包 `files/qa/` 导出 `home-chimes.wav`、`home-flowers-1.wav`、`home-flowers-7.wav`、`home-flowers.wav` 以及五种伙伴各自的 `hatch-0.wav` 至 `hatch-4.wav`。花曲使用固定的云团兔和星点鸮组合，不经过头显扬声器。
- `820` 验证 WebGPU，`821` 强制 WebGL2。检查两个组件的真实渲染、投影命中、模拟触摸和商店试用。截图保存在 QA 包 `files/qa/`，可看 `findDew.png`、`bigKoi.png`、`highFive.png` 和 `shooting.png`。测试存档有额外余额，音频输出在沙盒中关闭。
- `822` 从零余额随机孵化，走 34 个模拟日的实际卡片交互。只改变该次测试的时间输入，不预发金币。预期第一周余 128，第 8 天邀请后余 4，第 28 天合计收入 560、消费 368、结余 192。检查花曲随换页或暂停停止、合影里的风铃和攒币目标。第 34 天从目标回到第一页，建一座风车花岛，合计收入 656、消费 648、结余 8。两张卡片都要显示新岛，旧灯要保留建岛前的景色。日志与截图在测试包的 `files/qa/scenes822.txt`、`files/qa/m01egg.png` 至 `files/qa/m34pet.png`。伙伴种类会随运行变化。
- `823` 和 `824` 分别走 WebGPU 和 WebGL2。检查随机领取、破壳前隐藏伙伴、落地后在同一场景起名、跳过、暂停、重看和第二次付费邀请。第一只起名后才有 12 金币。邀请前把隔离测试存档余额设为 140，确认邀请后归零，第二只种类不得重复。
- 如需录制一段独立测试卡片，执行 `Invoke-IsletsSceneCheck renderBench 823 823 $true`。从测试包的 `files/qa/` 导出 `birth823.mp4`、`birth823.wav` 和 `scenes823.txt`。视频仅包含应用自己的虚拟显示屏，声音按记录的动画节拍由合成器生成，不录制麦克风或系统声音。替换为 `824` 可检查 WebGL2。
- 其余三组分别检查宠物、发财树和四组件同屏。结束后按文首说明重新构建普通包。

### 手势回放

[MiniMotionTape.kt](../app/src/qa/java/dev/goldpulse/MiniMotionTape.kt) 只在独立测试包中编译。默认关闭。它在测试模型上执行固定脚本，保存每秒 30 帧的模型变换、模拟指尖位置和同时合成的触碰音效。文件不含头显视野、房间画面、真实手部数据或窗口的世界坐标。

以瓶中天气为例，在前面定义的测试环境中运行以下命令。用 PowerShell 7.4 或更新版本执行二进制重定向。

```powershell
$qa='dev.goldpulse.qa'
adb -s $serial shell run-as $qa mkdir -p files/qa/replay
adb -s $serial shell run-as $qa touch files/qa/replay/115_0.request
Invoke-IsletsSceneCheck miniPrepare 115 115 $true
Invoke-IsletsSceneCheck mini 115 115 $true
$trace=Join-Path $env:TEMP '115_0.bin'
adb -s $serial exec-out run-as $qa cat files/qa/replay/115_0.bin > $trace
$sound=Join-Path $env:TEMP '115_0.s16'
adb -s $serial exec-out run-as $qa cat files/qa/replay/115_0.s16 > $sound
node tools/check-replay.cjs --sound $trace
adb -s $serial shell run-as $qa rm -f files/qa/replay/115_0.request
```

相邻的 `.s16` 是 24 kHz 双声道、有符号 16 位小端交错 PCM，每帧动画对应 800 对样本。只含合成的互动音效，不录制系统输出。传入 `--sound` 会检查长度、峰值，以及每个按下事件后的 120 毫秒内是否有响应。另可执行 `Invoke-IsletsSceneCheck sound 1 1 $false` 检查音乐与音效输出，测试结果在 `files/qa/sound.txt`，详见[摆件声音](miniature-audio.md)。

用 `node tools/check-motion.cjs 111_0.bin` 检查模型与触碰特效的运动范围。可一次传入多个同版回放文件。脚本读取安装包所用的 GLB，按每帧的位置、旋转和缩放检查实际顶点与立体窗口六个面的间距。输出值以窗口最短边为单位。若修改摆件的适配尺寸，同步更新脚本中的 `fit`。

文件名中第二个数字是季节或宠物序号。八段示例依次为 `117_2`、`112_0`、`114_0`、`113_0`、`115_0`、`116_0`、`111_0` 和 `118_0`。脚本按编号选择，其他季节和宠物也可按相同方式导出。存在请求文件时，测试再次经过相同模型会覆盖对应的回放。

`tools/check-replay.cjs` 可以直接作为 CommonJS 模块读取。返回的 `data` 每行前四个数字表示按下状态和模拟触点的 XYZ，之后按 `items` 中的关节顺序，每组 11 个数分别是 XYZ 位置、XYZW 四元数、XYZ 缩放和自身可见性。将主模型和触碰效果模型的同名节点设为相应的局部变换即可重放。检查时使用生成这段文件的同一版资源。

## 4.4 播放器

`gradle --offline :app:testDebugUnitTest :app:lintDebug` 覆盖时间戳、版本和歌手匹配、翻译、播放位置、坏文件及 MP3、M4A、FLAC 标签等。执行下列命令前，按文首步骤安装独立测试包。使用已连接的测试设备。

```powershell
$runner = 'dev.goldpulse.qa/dev.goldpulse.WidgetCheck'
foreach ($case in 'players','bookChecks','songRaces','media','playerWindow') {
    adb -s $serial shell am instrument -w -e mode $case -e start 26 -e end 26 $runner
}
adb -s $serial shell am instrument -w -e mode playerWindow -e start 1 -e end 1 $runner
```

- `players` 只使用原创示例，生成深浅主题下的封套、唱机、大图、歌词、版本和设置。额外检查无图、纯黑、纯白、高亮色、双语和长行。截图在测试包内 `files/qa/player*.png`。可选的 `playerFilm` 输出 528 个每秒 24 帧的合成演示画面，不录制系统界面或声音。
- `bookChecks` 验证两张卡片联动、文件导入和移除、自动补全关闭、时间校准、按会话匹配通知封面和排除私密卡片。只使用测试包生成的文件。
- `songRaces` 用离线模拟服务刻意调换返回先后顺序，检查旧请求、版本恢复、断网重试和快速关停。`media` 使用生成的静音 WAV 文件验证本地播放、定位和暂停。
- `playerWindow` 在独立虚拟显示器里向 Compose 注入触摸序列，使用从未设为活动的测试会话，检查控制、拖动取消、唱臂、点句、滑动、版本外观和来源切换。传 `-e start 1` 用 317 dp 模拟小窗，否则使用 480 dp。以上测试不控制用户的实际播放器。
- `sessionFields` 是可选的真机只读检查。仅在用户允许访问当前播放信息及联网查词时运行。测试通过临时 shell 身份列出会话并立即释放身份，使用测试包默认的歌词补全设置。只记录来源应用、封面尺寸、能力标志和歌词行数等统计量。不要归档用户会话、音乐通知或真实曲目的画面。正常包没有测试入口或临时身份功能。
