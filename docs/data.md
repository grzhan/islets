# 使用条件和数据来源

## 本机数据

- 随手卷尺仅在进入测量界面、授权并开始标记后使用手部追踪。指尖坐标只在当前测量中使用，不写入存档，不上传。保留最近三次长度与显示单位，可在卡片上清空长度记录。退出全空间即停止追踪。
- 八音盒的曲谱、速度和木偶的姿势保存在本机。桌面八音盒和速写木偶按需下载模型时不会上传这些数据。八音盒音色由设备实时合成，不使用麦克风。

- [浮岛家园](home.md)在应用私有的 `workshop` 中保存伙伴档案（`w82`）、发财树（`w109`）和共享家园（`homestead`、`homestead.ledger`、`homestead.album.*`、`homestead.flowers.*`）。家园保存余额、最近 60 笔收支、邀请结果、相伴日数、最近三个相伴日的首个互动类别、玩具方向、商店物品、目标、纪念钱、挂饰和心愿灯文字。玩法按本地日历累计。家园只记录专注奖励的日期和金币，不复制番茄任务文字。名字与心愿文字只在原生界面显示，不发送给 3D 场景。清除应用数据或卸载会移除这些存档。
  - 花历按实际照料日保留日期、当天首次互动的伙伴种类和浇树时的花盆样式。没有照料的日子不写入。花历和纪念册使用独立的分段存档，保留所有历史。
  - 小岛合影跟随心愿灯存入纪念册。每张合影保留当时的名字、陪伴和浇水天数、伙伴外观、花盆、生长进度、挂饰、风铃顺序和星纹、玩具、花色、花岛远景及场景搭配。重看时由本地模型重建设定。无需相机权限，也不采集屏幕、周围环境或头显影像。
  - 花岛的页码、建造日期、建筑样式和自定岛名保存在 `homestead.isles`。家园保存当前展示的页码。花曲和风铃在本机按记录合成，应用不录音、不保存播放历史。岛名与心愿只在原生界面显示。
- 新组件的偏好、清单、日记、练习记录和游戏进度保存在应用的私有存储。语音文件在应用私有文件夹内，照片和音乐保留系统选择器返回的访问授权。原文件移走或授权撤回后，需要重新选择。卸载或清除应用数据会丢失本地记录。没有云同步。应用声明关闭备份，并为新版 Android 配置了[数据提取规则](https://developer.android.com/identity/data/autobackup)。
- 组件库为新卡片建立单独的示例记录。预览不会启动麦克风、获取通知或发送指令。常用组件使用专用预览。四张行情卡的详情页展示可选标的，不为预览获取报价。浏览器离线图册中的联网内容和设备读数均为示例。
- 计时器按时间戳保存状态。浮岛在卡片可见时运行刷新和提示，后台、休眠或进程退出时不保证准点响铃。完成一轮专注会记入历史，休息结束后等待你手动开始下一轮。
- 设备电量来自 Android 系统报告，可能只反映计算主机或系统合并值。网络速度按两次系统字节计数的差值估算，包含其他应用。启动坞通过系统列举有启动入口的应用。
- 工作区只记录浮岛内可控的内容。独立模式保存打开项，分组模式保存三个组的成员、行列、坐标、大小、层叠顺序与展开状态。PICO 负责系统窗口的空间位置。快照不会关闭、移动或启动投屏。
- [空间摆件](3d.md)另存当前打开的摆件编号。天气模式、季节和伙伴等偏好保存在应用私有数据。按需下载版在摆放、恢复或换款时读取对应模型。只有缓存缺失或校验失败，应用才向 `static.willow-ai.cc` 请求该模型的固定文件地址。CDN 可见访问时间、IP 和请求的文件，下载请求不附带用户标识、宠物名字、相册、存档或房间数据。
- 已校验的模型保存在应用私有的 `cache/mini-models-v1/` 下。系统回收缓存或手动清除缓存后，下次使用时需要重新下载。模型缓存和家园存档分开保存。清除应用数据或卸载会删除两者。详见[模型发布与缓存](model-delivery.md)。
- 平面组件的 WebView 禁止网络加载、读取本地文件和弹出新窗口。没有从外部网址导入脚本的入口。
- 时间胶囊按本机日历日期解封。便签、日记与胶囊均未设计成密码保管工具。六爻和故事牌用于娱乐和写作。

## 授权与互联

| 编号 | 访问范围 | 如何启用 |
| --- | --- | --- |
| 14 | 麦克风 | 点录音后确认。单段最长 10 分钟，窗口停止时停止录制。 |
| 26、27 | Android 通知访问 | 从卡片打开系统设置，由你决定是否开放。系统授予的是通知访问能力，来源筛选在浮岛内进行。消息托盘只暂存选定应用的当前通知，默认隐藏标题和正文。「正在播放」优先使用当前媒体会话，按同一个会话令牌匹配音乐通知的封面和明确的歌词字段，不把通知正文用作歌词或搜索词。 |
| 26、71、77 | 通过系统文件选择器读取选定文件 | 选择歌词、照片或音频。手动导入的歌词另存于应用私有目录，可以单独移除。浮岛没有请求遍历相册或全部文件的权限。 |
| 28 至 30 | 配对的 Windows 电脑 | 见[浮岛互联](../companion/README.md)。快捷键需另外启用，文件由双方主动选择发送及接收。 |
| 121 | 配对的 Windows 电脑 | 在电脑端开启监测后才读取本地会话状态。传输各工具的计数、可用状态和提醒序号，不传对话、标题、路径或会话 ID。断开即关闭监测。 |
| 外部 Android 组件 | 原应用提供的 RemoteViews | 按 [Android 组件宿主文档](https://developer.android.com/develop/ui/views/appwidgets/host)声明绑定能力，经过系统授权或已有的绑定许可后添加。 |

## 联网来源

联网组件从头显直连服务，独立于电脑端工具。下表的间隔是卡片可见时的正常缓存周期，网络错误、设备休眠和第三方接口调整都可能影响更新。搜索、订阅和查询内容会发往相应的服务。请勿将登录信息、私有令牌放进订阅网址。

| 编号 | 来源与用途 | 刷新与限制 |
| --- | --- | --- |
| 26、77 | [LRCLIB](https://lrclib.net/docs) 和网易云音乐提供歌词。26 号还可读取会话给出的 HTTPS 封面链接。 | 自动补全默认开启，两张卡片共用「…」中的开关。缺词时用歌名和歌手搜索，取词时可使用服务返回的歌曲编号。专辑和时长仅用于本机匹配。关闭后不再发起歌词查询，清空内存歌词缓存。详见[优先级、存储与限制](player.md)。 |
| 41、42、73、101、115 | [Open-Meteo 天气](https://open-meteo.com/en/docs)与 [CAMS / Open-Meteo 空气质量](https://open-meteo.com/en/docs/air-quality-api)，按 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 署名 | 降雨约 30 分钟，空气约 45 分钟，风景窗与天气约 15 分钟。使用所选地点坐标和模型数据，不申请定位。城市搜索默认使用本机索引，仅主动点击[联网搜索](https://open-meteo.com/en/docs/geocoding-api)时向该服务提交搜索内容。免费端点按[非商业条款](https://open-meteo.com/en/terms)使用。 |
| 53 | [欧洲央行参考汇率](https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml)，备用 [Frankfurter](https://frankfurter.dev/) | 按来源标明参考日期。 |
| 61 | 默认 [IT 之家 RSS](https://www.ithome.com/rss/)，可自订 HTTPS RSS 或 Atom | 约 30 分钟，最多设 6 个订阅源，跳转到来源阅读。 |
| 62 | [GitHub 官方接口](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api) | 公开仓库，约 30 分钟，匿名请求有服务端频率限制。 |
| 63 | [东方财富](https://quote.eastmoney.com/)自选 | 约 3 分钟检查一次，报价本身可能延迟。 |
| 105、107 | [CNBC](https://www.cnbc.com/quotes/@GC.1) 的行情与走势图。美股另尝试[腾讯证券](https://stock.qq.com/)，部分标的也会尝试 Yahoo Finance，黄金另有东方财富备用接口。 | 活跃期约 15 秒查询一次。期货显示合约和延迟信息，美股采用美东时间。 |
| 106 | [Alpaca](https://docs.alpaca.markets/us/docs/crypto-pricing-data) 的美元现货买卖报价与 K 线 | 约每 3 秒查询报价，以买卖中间价显示。超过 20 秒会标注时效。 |
| 108 | [腾讯证券](https://stock.qq.com/) 的分时、报价及不复权日线，部分代码可尝试 Yahoo Finance | 活跃期约 30 秒查询一次。报价时间可能是收盘后更新时间。 |
| 64 | [上交所](https://www.sse.com.cn/disclosure/dealinstruc/closed/)和[纽交所](https://www.nyse.com/markets/hours-calendars) | 约每日刷新。常规时段和已知节假日，断网时使用缓存或内置表，注意年份覆盖和临时休市。 |
| 65 | [国家统计局](https://www.stats.gov.cn/sj/fbrc/bnxxfb/)、[BEA](https://www.bea.gov/news/schedule)、[FOMC](https://www.federalreserve.gov/monetarypolicy/fomccalendars.htm) 和 [ECB](https://www.ecb.europa.eu/press/calendars/mgcgc/html/index.en.html) | 约 12 小时。部分会议由日历日期估算时间，留意预计标志与读取来源数。 |
| 69 | [OpenFootball](https://github.com/openfootball/football.json) 赛程与 [Football-Data](https://www.football-data.co.uk/data.php) 赛果 | 约 2 小时，覆盖五个欧洲足球联赛。可能缺少开球时间、近期赛果或改期记录。 |
| 70 | [TVmaze](https://www.tvmaze.com/api) 剧集信息，来源按其 CC BY-SA 条款署名 | 约 6 小时。搜索首个匹配项，未来排期与剧名匹配依赖来源。 |
| 76 | 用户自行输入 HTTPS 网络音频流 | 由 Android MediaPlayer 处理，依赖直链、服务器、网络和编码格式。 |
| 119 | [央视网新闻](https://news.cctv.com/news/)、[中国新闻网 RSS](https://www.chinanews.com.cn/rss/) 和 [IT 之家 RSS](https://www.ithome.com/rss/) 的标题、摘要、链接及焦点配图 | 可见时约每 10 分钟刷新，按北京时间切日。本地保留最近一次更新时 24 小时内的至多 240 条报道，稍后读另存至多 40 条摘要及原文链接。地区、频道偏好与搜索在本机处理，无需定位。分类依据来源栏目和标题关键词，可能存在遗漏或误判。 |
| 120 | [WhenReset 免费 API](https://whenreset.dev/api?lang=zh-cn) 汇总的公开福利事件，点「查看原帖」可跳转至 X | 可见时约每 10 分钟更新，手动刷新至少间隔 5 分钟。失败时保留历史并延后重试。下次预测合并额度重置和重置卡发放，过期后隐藏。无需登录或 API 密钥，个人到账情况以服务商账户为准。 |

行情标的、周期、收藏和最近列表留在头显本地。搜索先在本地匹配，选择或收藏清单外的代码会联网核对。查看报价总览时会批量查询当前页可见的代码。数据服务可见请求代码和正常网络连接信息。报价与历史记录按标的缓存，可由系统回收。公开接口有地区、延时和可用性限制，所有价格仅供参考。详见[行情与世界时钟](markets.md)。

## 离线素材和开源代码

- [天气城市库](weather.md) 由 [GeoNames](https://www.geonames.org/export/) 数据与 [Vant 地区表](https://www.npmjs.com/package/@vant/area-data) 整理，补充简繁体、拼音、别名、部分城区坐标和索引。详见[来源](../app/src/main/assets/licenses/Places.txt)与[复现过程](../tools/places/README.md)。

- 图标路径来自 [Lucide](https://lucide.dev/license)，使用版本 0.468.0。QR 编码使用 [ZXing](https://github.com/zxing/zxing) 3.5.3。正则匹配使用 [RE2/J](https://github.com/google/re2j) 1.8。
- 天体位置计算包含 [Astronomy Engine](https://github.com/cosinekitty/astronomy) 的 Kotlin 实现。星图使用 [d3-celestial](https://github.com/ofrohn/d3-celestial) 的精简数据，地图使用 [Natural Earth](https://www.naturalearthdata.com/) 的简化轮廓。图示适合日常参考。
- 每日画廊的 30 张图片来自 [The Metropolitan Museum of Art 开放获取计划](https://www.metmuseum.org/about-the-met/policies-and-documents/open-access)，使用 CC0 作品。每件作品的馆藏链接和图片地址保留在 [gallery.json](../app/src/main/assets/gallery.json)，卡片可直接打开馆藏页。中文导览为应用撰写。
- [空间摆件音频和素材来源](miniature-audio.md)列出随包提供的曲目和采样。播放使用本地资源，不采集麦克风或环境音。
- 三维场景使用 [Three.js](../app/src/main/assets/licenses/Three.txt)。月面地形、日夜地球及行星表面的来源见 [SpaceMaps.txt](../app/src/main/assets/licenses/SpaceMaps.txt)。仰望星空使用 XHIP 亮星与银河背景，详见 [StarMap.txt](../app/src/main/assets/licenses/StarMap.txt)。这些纹理、几何体和星表均随包提供。
- 许可文本见 [assets/licenses](../app/src/main/assets/licenses)。网络服务和第三方内容各自适用其原有许可，公开或商业发布前需另行核对使用范围。
