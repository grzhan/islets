# 浮岛网页组件库

直接打开 [docs/index.html](../../docs/index.html) 即可浏览。首页、搜索、组件图片、视频和 3D 资源均可离线运行。完整复制时保留同级的 `site/` 和 `media/`。站点按相对路径加载文件，也可以放在 GitHub Pages 的项目子目录里。

- `#library` 打开组件库，`#3d` 只看实时场景，`#widget-118` 直接打开悬浮小岛。
- 按 `/` 搜索，支持中文名、关键词、英文别名、编号和多词组合。预览中按左右键切换组件，按 Esc 关闭。手机上可以左右滑动同一组件的不同示例。
- 4.4.1 的当前清单有 117 项，包含 119 至 121 号开发预览。另收录 17、95、97、100 号旧版组件。搜索能查到旧版，默认列表只显示当前组件。两份清单之间的差异保存在 [editions.json](editions.json)。
- 普通卡片使用测试环境的浅色和深色界面图。月历、专注计时、今日要闻、AI 任务使用 [demos.js](../../docs/site/demos.js) 在浏览器里演示。新闻、行情和设备信息仅为示例。页面只把外观偏好保存在浏览器本地。
- 7 张 3D 卡片和 8 个空间摆件复用应用的场景脚本。进入详情时才加载该场景所需的资源，退出时释放。悬停动画、视频回退和静态封面来自同一套场景。

## 更新清单和素材

在仓库根目录使用 Node.js 18 或更新版本运行以下命令。普通构建没有 npm 依赖。

```sh
node tools/build-pages.cjs
```

[生成器](../build-pages.cjs) 从应用的 `WidgetIndex.kt` 提取组件名、简介、分类和条件，从 [组件用法](../../docs/widgets.md) 与 [3D 指南](../../docs/3d.md) 读取说明。补充搜索词、特殊卡片提示和视图名称在 [catalog.cjs](catalog.cjs) 中维护。新增卡片时将测试数据导出的 WebP 放到 `docs/site/cards/`，例如 `2.webp` 和 `2-dark.webp`，其他状态使用 `2-1.webp` 和 `2-1-dark.webp`。生成器会检查缺失的预览图、说明和重复编号。

3D 资源和交互控制来自 [showcase.cjs](../showcase.cjs) 及其 [HTML 模板](../showcase/index.html)。[scenes.cjs](scenes.cjs) 将引擎、场景、星表和纹理按需拆分，生成 `docs/site/3d/` 和 `scene.html`。修改应用模型后应更新封面和短片。静态素材已随仓库提交，日常修改文案无需重录。

## 浏览器测试和可选录制

在可使用 Playwright 的环境中运行。以下 PowerShell 命令把测试依赖放在已忽略的构建目录下，使用系统的 Microsoft Edge。

```powershell
npm.cmd install --prefix build/pages-dev --no-audit --no-fund playwright
$env:NODE_PATH = (Resolve-Path build/pages-dev/node_modules).Path
$env:BROWSER_CHANNEL = "msedge"
node tools/pages/check.cjs
```

也可以安装 Playwright 的 Chromium，省略 `BROWSER_CHANNEL`。检查脚本逐项搜索名称和编号，解码图片，检查界面切换与短片，再逐个测试 3D 渲染和拖动。要验证部署结果，可在命令后加以斜线结尾的站点地址。

```sh
node tools/pages/posters.cjs 109 118
node tools/pages/clips.cjs 109 118
```

省略编号时重录全部 3D 组件。录制使用 WebGL 2 和固定时间步长，视频为 480 × 360、24 帧每秒、4 秒、无声 H.264。请安装带 libx264 的 FFmpeg，或用环境变量 `FFMPEG` 指定其路径。

## 发布到 GitHub Pages

提交站点修改后，在对应的源码提交上运行以下命令。

```powershell
git fetch origin
$pages = node tools/pages/site-commit.cjs
if ($LASTEXITCODE -eq 0) { git push origin "${pages}:refs/heads/gh-pages" }
```

[site-commit.cjs](site-commit.cjs) 只从当前 `HEAD` 取网页、所用媒体、许可和声明，以上一次 `origin/gh-pages` 为父提交。它输出提交号，不切换分支，不读取工作区未提交的文件。内容没有变化时沿用上一次提交。发布源为 `gh-pages` 分支的根目录。
