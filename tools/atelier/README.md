# 八音盒和木偶的离线预览

用浏览器打开 `build/deliverables/Islets-Pose.html` 直接试摆木偶，或打开 `Islets-Atelier.html` 先看八音盒。两份文件都内置了两套模型，无需联网。预览使用应用的模型生成代码和预设角度，交互针对鼠标和触屏做了调整。

- 拖动手掌或脚掌，肘膝会一起弯曲。拖动上臂、大腿或前臂可局部调整。拖空白处或底座转动视角，滚轮或加减按钮缩放。
- 点一下木偶的某个部位，或点「关节微调」后从列表选择关节。用滑块精调，可单独复位该关节。
- 用撤销和重做按钮回退或恢复操作。快捷键为 Ctrl+Z、Ctrl+Shift+Z。拖动中按 Esc 可取消这次操作。
- 「还原姿势」恢复到开始编辑的预设，「重置视角」保持当前姿势。切换预设后可在列表里选择「自定义」回到最近一次手动调整。
- 预览会尝试将当前状态和最后一次自定义姿势保存在该页面的浏览器本地存储中。关闭存储、改换文件路径或浏览器，可能无法恢复。预览与头显没有数据同步。

## 重新生成

用项目的 JDK 21 和 Gradle 编译 `:app:compileDebugKotlin`。在仓库根目录执行以下命令，将两个示例路径替换为实际的 Kotlin 类目录和标准库文件。脚本通过 `Angles.java` 直接读取应用中的 `PoseRig`。

```powershell
node tools/atelier/build.cjs "app/build/tmp/kotlin-classes/debug;../libs/kotlin-stdlib.jar"
node tools/atelier/check.cjs
```

macOS 和 Linux 的类路径分隔符为 `:`。验证脚本需要 Playwright 和 Edge，使用其他 Chromium 浏览器时可指定环境变量 `ISLETS_BROWSER`。附加 `--shots` 可在 `build/atelier-test` 中保存交互截图。
