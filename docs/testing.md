# 浮岛 4.0 验证方式

## 两个独立的安装包

正常构建 `dev.goldpulse`。显式传入 `-PisletsQa=true` 时才包含 `app/src/qa` 下的测试入口、图片与静音 WAV 的临时文件提供者，应用 ID 变为 `dev.goldpulse.qa`。两者输出路径相同，部署前先核对包名。不要卸载用户版本，不要把测试包当作普通更新。

用已配置的 JDK 21、Android SDK 35、Gradle 8.10.2、Node.js 和 PowerShell 7，在项目根目录执行以下命令。将 `$serial` 替换为目标测试头显，指定现有的 ADB 连接即可。

```powershell
$serial = '设备序列号'
.\gradlew.bat -PisletsQa=true :app:assembleDebug
adb -s $serial install -r app/build/outputs/apk/debug/app-debug.apk
.\tools\Test-Headset.ps1 -Serial $serial -Online -PreviewDirectory .\build\preview
```

- 不加 `-Online` 可跳过公开接口检查。不加 `-PreviewDirectory` 可跳过 400 张截图与 HTML 图册导出。导出请指定一个新的目录，每次会校验 4 组各 100 张原生 960 × 720 WebP 预览。图册数据取自 WidgetIndex.kt 和 [组件用法](widgets.md)。
- 测试结束后，确认包名为 `dev.goldpulse.qa` 再移除测试应用。重新运行 `.\gradlew.bat :app:assembleDebug :app:lintDebug` 或在这台电脑上运行 `Build.cmd --offline` 生成正常安装包。原电脑的本地构建脚本会把正常安装包复制到项目上级目录。
- 在测试版执行 `adb -s $serial shell am instrument -w -e mode layout -e start 1 dev.goldpulse.qa/dev.goldpulse.WidgetCheck` 可重置**测试版**的模拟布局。参数 1 为便签与六爻两个独立窗口，2 为番茄、待办与宠物组成的顶栏。再启动 `dev.goldpulse.qa/dev.goldpulse.LaunchActivity`，可以在真实 Shared Space 中检查冷启动。布局命令会替换测试版偏好。

## 覆盖范围

| 测试 | 检查内容 |
| --- | --- |
| behavior | 待办、跨组件专注、四轮长休、日程、打卡、白板、便签、提词器、记忆卡、分账、二维码回读、颜色、时区、RSS、安全输入与奇趣组件等多步操作。 |
| games | 十种游戏的状态转换。逐关执行 12 组推箱解和 16 个逻辑画图案。 |
| groups | 明暗主题、布局模板、空格、拖动缩放、恢复。用三组 18 张卡交换分组、回滚并重新读取位置，检查无效快照不会部分生效。 |
| sky、gallery | 农历与节气、日期双向转换、全部 30 幅离线画作解码。 |
| media、audio | 测试文件的相框轮播、锁定、音频读取与定位，检查 PCM 生成及节拍间距。使用静音 WAV，不读取用户相册和曲库。 |
| device | 检查系统提供的电池、内存以及网络流量读数。 |
| clicks | 每张新卡四种状态的绘制与触控区域边界校验。用独立数据逐个调用安全的卡面动作并重绘。跳过会进入授权、文件、网络播放、外部应用或远端操作的卡片。 |
| internet | 从头显请求降雨、空气、汇率、RSS、GitHub、自选、交易日、财经事件、球赛和剧集数据，检查返回结构和渲染。依赖外部接口的即时可用性。 |

这些检查使用真实 Android 绘图、数据模型与动作回调，不等同于用户戴上头显逐项点按。麦克风、实际通知与播放器会话、系统文件选择器、用户提供的电台和电脑真实快捷键应由使用者按需启用。静态分析不会替代设备测试。

## 其他工具

- 在项目根目录运行 `node tools/check-levels.cjs` 或 `node tools/make-sudoku.cjs` 会重新生成关卡或数独资源，分别做可解性和唯一性检查。无需在每次构建时执行。
- 在配套工具目录运行 `go test -count=1 ./...` 和 `go vet ./...`。测试使用模拟快捷键处理器，不向桌面发送真实按键。
