# 空间摆件的模型发布与缓存

Release 默认从 Willow 的生产 CDN 按需获取 111 至 118 号、124 号和 125 号的 17 份主模型。应用本身携带固定清单、组件库预览、11 份小型触碰特效、声音和脚本。桌面八音盒和速写木偶的首次下载量分别约为 2.31 MB 和 1.63 MB。随手卷尺、八音盒卡片、电子宠物、发财树、家园和破壳动画使用内置资源。

## 选择构建方式

从仓库根目录执行。Windows 使用 `.\gradlew.bat`，其他系统使用 `./gradlew`。

| 用途 | Gradle 参数与任务 | APK 内的主模型 |
| --- | --- | --- |
| 发布 | `:app:assembleRelease` | 无，使用已验证的生产清单 |
| 本机开发 | `:app:assembleDebug` | 全部 17 份 |
| 在调试版使用生产 CDN | `-PisletsModels=cdn :app:assembleDebug` | 无 |
| 独立测试包 | `-PisletsQa=true -PisletsModels=cdn :app:assembleDebug` | 无，包名为 `dev.goldpulse.qa` |
| 无网络环境部署 | `-PisletsModels=bundled :app:assembleRelease` | 全部 17 份 |

构建不需要 OSS 账号。Gradle 从本地读取 [mini-models-v1.tsv](../app/model-cdn/mini-models-v1.tsv) 和 [GLB 源文件](../app/src/main/assets/models)，检查文件名、长度、原始 SHA-256 和生产地址。缺失清单或改动 GLB 后忘记更新清单都会阻止按需版打包。构建过程不上传文件。常规 Release 产物为 `app/build/outputs/apk/release/app-release-unsigned.apk`，需用应用的发行密钥签名。

## 更新模型

仅在模型变动时需要上传。准备 Node.js 22、Willow 项目和已登录的阿里云 CLI。生产地址、地域和桶名取自 Willow 的 `deploy/aliyun/environments.json`。工具仅向 `releases/islets/models/v1/` 写入内容寻址的静态文件。

1. 将新 GLB 放进 `app/src/main/assets/models`。从场景生成时，按需运行 `node tools/bake-volumes.cjs 113 117` 等命令。更新桌面八音盒和速写木偶用 `node tools/bake-volumes.cjs 124 125`。
2. 在 PowerShell 中压缩、校验。前两条 Node 命令只在本机读写。

```powershell
$willow = (Resolve-Path '../willow-ai').Path
node tools/mini-models.mjs pack --willow $willow
node tools/mini-models.mjs check --willow $willow
```

3. 使用有对应前缀读写权限的本地配置。以下示例用独立的 `islets-oss` 配置。首次配置或登录过期时参照[阿里云 CLI 浏览器登录说明](https://help.aliyun.com/zh/cli/oauth-credentials)。不要把云凭证写入项目或 Gradle 配置。

```powershell
$cli = 'aliyun'
$config = Join-Path $env:LOCALAPPDATA 'Islets\aliyun-upload\islets-oss.json'
# 需要登录时执行，已有有效授权可跳过
& $cli configure --profile islets-oss --mode OAuth --config-path $config
# 这条命令将模型上传至生产环境
node tools/mini-models.mjs publish --willow $willow --cli $cli --profile islets-oss --config $config
```

若 CLI 未加入 PATH，把 `$cli` 设为可执行文件的完整路径。使用默认配置目录时可去掉 `--config` 和 `--config-path` 参数。上传工具检查已存在的对象，禁止覆盖。网络中断后可以重新运行同一条命令。

4. 发布工具从公网读回全部文件，校验压缩前后的长度和 SHA-256，全部成功后才替换生产清单。将新清单和变更的 GLB 一起纳入版本控制。再次构建并按[测试指南](testing.md#按需下载测试)验收。

如需预演，给 `pack`、`check`、`publish` 都添加 `--canary`，再用 `-PisletsQa=true -PisletsModels=staged :app:assembleDebug` 读取 `build/model-cdn/catalog/` 的测试清单。预演不会替换生产清单。准备正式发布时去掉 `--canary`，从 `pack` 重新执行。

## 检查现有发布

```powershell
node tools/mini-models.mjs verify
```

这条命令直接按仓库里的生产清单读回 17 个对象，不需要 CLI 或本地 Willow 项目。当前清单的一次完整核验约传输 193 MB。核验记录保存至 `build/model-cdn/verified-prod.json`。程序不改动生产清单或远端对象。

## 缓存和旧版本

- 每一行依次为文件名、GLB 长度、GLB SHA-256、gzip 长度、gzip SHA-256。首行为限定的 HTTPS 目录。远端对象名为压缩数据的 SHA-256 加 `.bin`，响应类型为 `application/octet-stream`。保留文件原始字节，不对对象设置 `Content-Encoding: gzip`，不在 CDN 上转码。
- [MiniModelStore](../app/src/main/java/dev/goldpulse/MiniModelStore.kt) 在首次摆放、恢复已打开的摆件或换款时按文件读取。模型请求不跟随重定向。同一内容只下载一次，最多两个文件并发传输，已缓存的模型可以独立解码。
- 下载前按解压后的大小检查可用空间，同时扣除其他下载尚未写入的部分。空间不足会在发送请求前提示，已缓存的模型仍可打开。
- 下载流边解压边校验，原始 GLB 写入同目录的临时文件。两组长度及摘要全部匹配后，原子重命名为 `cache/mini-models-v1/<GLB SHA-256>.glb`，供 PICO 的文件加载接口读取。首次使用时清理上次中断的临时文件及当前清单已不用的旧模型。
- 每次使用都会重新核对缓存。系统回收、内容损坏或 GLB 版本改变时，仅补下当次要用的一份。当前版本单次流量约 1.6 至 21.2 MB，集齐所有款式的原始 GLB 占用约 290 MB。清除缓存后仍保留家园存档。
- 已安装的旧 APK 继续按其内置清单读取旧对象。请保留仍被这些版本引用的文件。回退版本时还原匹配的清单和 GLB，再构建、签名和发布。
