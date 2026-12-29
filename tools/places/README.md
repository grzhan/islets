# 浮岛城市索引

日常编译直接打包 `app/src/main/assets/cities-v1.db.bin`。它是 gzip 压缩的 SQLite 数据库。文件扩展名为 .bin，避免 Android 资源工具在打包时自动解开 .gz。首次访问城市列表时，应用在 IO 线程中把索引写到私有的 noBackup 目录，后续只读。

## 数据与复现

使用 Python 3.11。以下操作在独立工作目录中运行。这个脚本会生成或覆盖该目录内的 `locations.db.gz`。原始下载不必进仓库。

1. 从 [GeoNames 导出目录](https://download.geonames.org/export/dump/) 获取 cities5000.zip、alternateNamesV2.zip、CN.zip、HK.zip、MO.zip、TW.zip、countryInfo.txt 和 admin1CodesASCII.txt。最后一份重命名为 adm1.txt。GeoNames 数据按 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 授权，原始文件定期更新。
2. 将 [@vant/area-data 2.2.0](https://registry.npmjs.org/@vant/area-data/-/area-data-2.2.0.tgz) 存成 area-data.tgz。脚本仅读取其中的区划名称和代码。应用附带 [MIT 许可](../../app/src/main/assets/licenses/VantAreaData.txt)。
3. 对照 [hashes.txt](hashes.txt) 检查这一版的源文件 SHA-256。上游更新时，需复查匹配结果和总数。安装构建工具后运行脚本。

```powershell
python -m pip install pypinyin==0.56.0 opencc-python-reimplemented==0.1.7 Babel==2.19.0 Unidecode==1.4.0 tzdata==2026.6
python -X utf8 D:/Workspace/Islets/tools/places/rebuild.py
```

## 维护

- 根据省份、地市、别名和地理要素类别匹配坐标，优先选城区而非大范围的几何中心。[centers.tsv](centers.tsv) 记录人工补齐与调整的预报取点。坐标用于天气模型，不能用于测绘或导航。
- 前 12 个旧城市保留 0 至 11 的编号。国内其他地点使用区划码，国外地点使用 GeoNames ID 的相反数。anchor 是绘制风景时参考的城市。区县默认沿用地级市地标。
- 展示名称与简繁体、拼音、英文、别名分开保存。原始入库顺序决定同等匹配条件下的优先级。搜索与地区浏览使用参数化 SQL。
- 此版本索引共 70,254 条，含 3,241 个国内地点。数据库文件在 PICO 上验证了 370 个时区。数据更新时同步更新 Places.kt 的资源版本、校验用例、来源说明和许可。升级包使用新的索引文件名，以便已经打开过天气卡的设备能加载新数据。
