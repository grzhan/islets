"""Build the offline place database from local GeoNames exports and Vant area data.
Use a dedicated working directory as explained in README.md. No network at build time.
"""

import tempfile
from pathlib import Path
import collections, csv, re, zipfile, sqlite3, gzip, tarfile, unicodedata
from functools import lru_cache
from collections import defaultdict
from zoneinfo import ZoneInfo
from opencc import OpenCC
from pypinyin import lazy_pinyin, Style
from babel import Locale
from unidecode import unidecode

if __name__ != "__main__":
    raise SystemExit("Run as a command in the directory containing the published input files.")
source = Path(__file__).resolve().parent
workspace = tempfile.TemporaryDirectory(prefix="islets-cities-")
temp = Path(workspace.name)
with tarfile.open("area-data.tgz") as area:
    vant = area.extractfile("package/dist/index.cjs").read().decode("utf-8")

# Use administrative codes as stable keys, including after the name changes.
cc = OpenCC("t2s")
adm = dict(re.findall(r"(\d{6}): '([^']+)'", vant))
provs = {k[:2]: v for k, v in adm.items() if k.endswith("0000")}
prefs = {k[:4]: v for k, v in adm.items() if k.endswith("00") and k[:2] + "0000" != k}
cnCodes = dict(
    zip(
        "22 28 10 24 20 19 05 08 23 04 02 01 07 03 25 09 12 11 30 16 31 33 32 18 29 14 26 15 06 21 13".split(),
        "11 12 13 14 15 21 22 23 31 32 33 34 35 36 37 41 42 43 44 45 46 50 51 52 53 54 61 62 63 64 65".split(),
    )
)


def zipRows(n):
    z = zipfile.ZipFile(n + ".zip")
    for r in z.open(n + ".txt"):
        yield r.decode("utf-8").strip("\n").split("\t")


def extract():
    out = open(temp / "cn.tsv", "w", encoding="utf8")
    for source in ["CN", "TW", "HK", "MO"]:
        for r in zipRows(source):
            id, n, en, alt, lat, lon, kind, ft, ccode, _, adm1, adm2, adm3, adm4, pop, altit, dem, tz, _ = r
            if not (
                ft.startswith("ADM")
                or ft.startswith("PPLA")
                or ft == "PPLC"
                or (kind == "P" and int(pop) >= 20000)
            ):
                continue
            if ft == "ADM4" or ft == "PPLA4":
                continue
            pv = cnCodes.get(adm1, "") if source == "CN" else {"TW": "71", "HK": "81", "MO": "82"}[source]
            names = [a for a in alt.split(",") if re.fullmatch("[\u3400-\u9fff]+", a)]
            names = list(dict.fromkeys(names + [cc.convert(a) for a in names]))
            print(pv, id, n, lat, lon, ft, adm2, adm3, pop, dem, "|".join(names), sep="\t", file=out)
    out.close()


extract()
cn = [r.strip("\n").split("\t") for r in open(temp / "cn.tsv", encoding="utf8")]

# Prefer city seats over prefecture-wide centroids. Filter province and parent first.
special = {"4190", "4290", "4690", "5002", "6590"}


def eligible(k, n):
    if k.endswith("0000"):
        return k[:2] in ["81", "82"]
    if k.endswith("00"):
        return k[:4] not in special and k[:2] not in ("81", "82")
    if k[:2] in ["81", "82"]:
        return True
    if k[:2] == "71":
        return False
    return n.endswith(("市", "区", "县", "旗")) and not re.search(
        "开发区|示范区|园区|高新区|保税区|其它区|管理区|试验区|度假区|^东港市辖区|投资区|^经济区|综合实验区|工业区|产业区|高新.*区",
        n,
    )


def short(n):
    if n in ["芒市", "沙市区", "井冈山市", "六安市"]:
        return n[:-1] if len(n) >= 3 else n
    return re.sub("特别行政区$|维吾尔自治区$|壮族自治区$|回族自治区$|自治区$|(?<=..)[省市区县]$", "", n)


def match(k, n):
    pv = k[:2]
    top = k.endswith("00")
    aa = short(n)
    scores = []
    for r in byProv[pv]:
        _, id, en, lat, lon, ft, a2, a3, pop, dem, z = r
        if top and pv < "71" and ft not in ["PPLA", "PPLC", "PPLA2", "ADM2", "PPL", "PPLA3"]:
            continue
        if not top and pv < "71" and ft not in ["ADM3", "PPLA3", "PPLA2", "PPL", "ADM2"]:
            continue
        if (
            not top
            and len(a2) == 4
            and a2 != k[:4]
            and pv not in ("50", "31", "11", "12")
            and k[:4] not in special
        ):
            continue
        names = z.split("|")
        s = 8 if n in names else (3 if aa in names else (2 if aa in [short(i) for i in names] else 0))
        if s == 0:
            continue
        if top and a2 == k[:4]:
            s += 12
        if top:
            s += {"PPLC": 20, "PPLA": 19, "PPLA2": 16, "ADM2": 8, "PPL": 13, "PPLA3": 12, "ADM1": 5}.get(
                ft, 0
            )
        else:
            s += {"PPLA3": 12, "ADM3": 10, "PPLA2": 6, "PPL": 1}.get(ft, 0)
        scores.append((s, int(pop), r))
    return max(scores)[2] if scores else None


byProv = collections.defaultdict(list)
for r in cn:
    byProv[r[0]].append(r)
matched = {k: match(k, n) for k, n in adm.items() if eligible(k, n)}

# Read multilingual labels only for the locations in the offline subset.
ids = {r[0] for r in zipRows("cities5000")}
ids.update(r.strip("\n").split("\t")[-1] for r in open("adm1.txt", encoding="utf8"))
ids = {x.encode() for x in ids}
with open(temp / "alts.tsv", "wb") as out:
    for r in zipfile.ZipFile("alternateNamesV2.zip").open("alternateNamesV2.txt"):
        a = r.split(b"\t", 4)
        if a[1] in ids and a[2] in [b"zh", b"zh-CN", b"zh-Hans", b"zh-Hant", b"zh-TW", b"en", b"iata"]:
            out.write(r)

zh = defaultdict(list)
en = defaultdict(list)
iata = defaultdict(list)
for r in csv.reader(open(temp / "alts.tsv", encoding="utf8"), delimiter="\t", quoting=csv.QUOTE_NONE):
    if len(r) < 9:
        continue
    rid, lang, name, pref, s, slang, hist = r[1:8]
    if slang or hist or len(name) > 60:
        continue
    if lang == "en":
        en[rid].append((pref, s, name))
    elif lang == "iata":
        iata[rid].append(name)
    else:
        zh[rid].append((int(lang in ["zh-CN", "zh-Hans"]), int(lang == "zh"), pref, s, cc.convert(name)))


def getzs(rid):
    return list(dict.fromkeys(r[-1] for r in sorted(zh.get(rid, []), reverse=True)))


def english(rid, fb):
    return sorted(en[rid], reverse=True)[0][-1] if en[rid] else fb


countries = {
    r[0]: r[8]
    for l in open("countryInfo.txt", encoding="utf8")
    if not l.startswith("#")
    for r in [l.split("\t")]
    if len(r) > 9
}
locale = Locale.parse("zh_CN")


def cname(iso):
    return locale.territories.get(iso, iso)


regions = {
    r[0]: (getzs(r[3]) or [r[1]])[0]
    for l in open("adm1.txt", encoding="utf8")
    for r in [l.rstrip().split("\t")]
    if len(r) == 4
}
rows = [r for r in zipRows("cities5000") if r[8] not in ("CN", "TW", "HK", "MO")]


def disp(r):
    return (getzs(r[0]) or [english(r[0], r[1])])[0]


# Natural row order controls priority in the browser and in tied search results.
legacy = "310100 110100 440100 440300 330100 510100 320100 320500 420100 810000 500100 610100".split()
hotCN = (
    legacy
    + "120100 350200 370200 210200 370100 410100 430100 350100 340100 230100 460200 460100 530100 530700 532901 540100 650100 450300 220100 210100 140100 130100 320200 320400 330200 330300 441900 440600 440400 360100 450100 520100 620100 630100 640100 150100 710100 820000".split()
)
hotWorld = "1850147 5128581 2643743 2988507 1880252 2147714 1835848 1609350 5368361 5391959 1853909 1857910 292223 5809844 6173331 6167865 2950159 2759794 3169070 3128760 524901 2158177 1735161 498817 2618425 2759794 2147714 2193733 1856057 1848354 1838524 1275339 1261481 1566083 1581130 1153671 1151254 1701668 1642911 2673730 3413829 3133895 2657896 658225 2643123 2867714 2925533 3117735 3173435 2761369 2267057 3067696 3143244 2800866 4930956 4887398 4140963 5506956 5856195 4164138 6077243 2179537 745044 360630 3451190 3448439 3530597 3435910 3369157 360995 1283240 1846266".split()
worldNames = {
    "1850147": "东京 东京市 东京都 tokyo dongjing",
    "5128581": "纽约 纽约市 NYC NewYork BigApple",
    "5391959": "旧金山 三藩市 旧金山市 SF SFO SanFran",
    "5368361": "洛杉矶 洛城 LA LAX",
    "5809844": "西雅图 SEA",
    "1853909": "大阪 大阪市 osaka",
    "1857910": "京都 京都市 kyoto",
    "1835848": "首尔 汉城 Seoul",
    "1838524": "釜山 Busan",
    "1846266": "济州 济州市 济州岛 Jeju",
    "2193733": "奥克兰 奥克兰市 Auckland",
    "1581130": "河内 Hanoi",
    "4140963": "华盛顿 华盛顿特区 DC WashingtonDC",
    "5856195": "檀香山 夏威夷 火奴鲁鲁 Honolulu Hawaii",
    "1151254": "普吉 普吉岛 Phuket",
    "1855612": "奈良 nara",
    "1645528": "登巴萨 巴厘岛 Bali Denpasar",
    "1880252": "新加坡 狮城 SG SIN",
    "3413829": "雷克雅未克 雷克雅维克 Reykjavik",
    "3117735": "马德里 Madrid",
    "1526273": "阿斯塔纳 Astana",
    "292223": "迪拜 杜拜 Dubai",
    "360995": "吉萨 Giza",
    "5133273": "皇后区 Queens",
    "5110266": "布朗克斯区 Bronx",
    "2314302": "金沙萨 金夏沙 Kinshasa",
    "2332459": "拉各斯 拉哥斯 Lagos",
    "1174872": "卡拉奇 Karachi",
    "2925533": "法兰克福 Frankfurt",
    "498817": "圣彼得堡 StPetersburg",
    "1735161": "吉隆坡 KL KualaLumpur",
    "1609350": "曼谷 Bangkok BKK",
    "2950159": "柏林 Berlin",
    "2988507": "巴黎 Paris",
    "2643743": "伦敦 London",
    "1642911": "雅加达 Jakarta",
    "2158177": "墨尔本 Melbourne",
    "2147714": "悉尼 雪梨 Sydney",
    "6173331": "温哥华 Vancouver",
    "6077243": "蒙特利尔 蒙特利尔市 满地可 Montreal",
    "1261481": "新德里 NewDelhi",
    "3169070": "罗马 Rome roma",
    "3448439": "圣保罗 SaoPaulo",
    "3451190": "里约热内卢 里约 Rio RioDeJaneiro",
    "3530597": "墨西哥城 MexicoCity",
    "2673730": "斯德哥尔摩 Stockholm",
}
cnAlias = {
    "110100": "帝都 bj pek Beijing",
    "310100": "魔都 沪 申城 sh sha pvg Shanghai",
    "810000": "HK HongKong 香江 香港特别行政区 HKG",
    "820000": "Macau Macao MO 澳门特别行政区",
    "440100": "羊城 Canton CAN",
    "440300": "鹏城 SZX shenzhen sz",
    "330100": "杭城 HGH",
    "420100": "江城 wh",
    "320100": "金陵 南京市 NKG",
    "500100": "山城 Chongqing CQ CKG",
    "510100": "蓉城 成都天府 CTU",
    "610100": "长安 xian XIY",
    "350200": "厦门 xiamen xmn",
    "230100": "哈尔滨 harbin haerbin",
    "650100": "乌鲁木齐 urumqi wulumuqi",
    "540100": "拉萨 Lhasa",
    "350100": "榕城 FOC",
    "460200": "三亚 sanya SYX",
    "320500": "姑苏 Suzhou",
    "370200": "青岛 tsingtao qingdao",
    "341500": "六安 luan liuan",
    "710100": "台北 台北市 臺北 Taipei",
    "710200": "高雄 Kaohsiung",
    "710400": "台中 Taichung",
    "711100": "新北 NewTaipei",
    "710300": "台南 Tainan",
    "220100": "长春 changchun",
    "430100": "长沙 changsha",
    "320400": "常州 changzhou",
    "350500": "泉州 quanzhou",
}
tw = OpenCC("s2t")


def key(s):
    return "".join(c for c in unicodedata.normalize("NFD", s.lower().replace("ü", "v")) if c.isalnum())


@lru_cache(None)
def py(s):
    return "".join(lazy_pinyin(s))


def aliases(name, names, extra):
    ks = [key(n) for n in [name] + names + list(extra)]
    return "|".join(dict.fromkeys(k for k in ks if k))


coords = {
    p[0]: (float(p[1]), float(p[2]))
    for s in open(source / "centers.tsv", encoding="utf8")
    if not s.startswith("#") and (p := s.split())
}
priorityCountries = "JP KR SG TH MY ID VN PH AE IN LK TR MV KH IL NP SA QA MN GB FR DE IT ES NL CH RU SE AT IS NO FI DK BE PT GR IE CZ PL UA HU US CA MX BR AR PE CO AU NZ FJ EG ZA KE MA".split()


def quality(k, pool):
    return pool.index(k) if k in pool else 999


def build():
    divisions = []
    cities = []
    children = collections.Counter()
    for p, n in provs.items():
        divisions.append(("CN", p, short(n)))
    areas = {
        "AS": "亚洲",
        "EU": "欧洲",
        "NA": "美洲",
        "SA": "美洲",
        "OC": "大洋洲",
        "AF": "非洲",
        "AN": "南极洲",
    }
    for iso in sorted(set(r[8] for r in rows), key=lambda c: (quality(c, priorityCountries), c)):
        divisions.append((areas.get(countries.get(iso, ""), "其他"), iso, cname(iso)))
    for k, r in matched.items():
        if not r and k not in coords:
            continue
        pref = k[:4]
        pv = k[:2]
        isMunicipal = pv in ["11", "12", "31", "50", "81", "82"]
        upper = k.endswith("00") or pref in special - {"5002"}
        parent = pv if upper or isMunicipal else pref + "00"
        anchor = int({"81": "810000", "82": "820000", "50": "500100"}.get(pv, k if upper else pref + "00"))
        children[parent] += 1
        uid = legacy.index(k) if k in legacy else int(k)
        name = adm[k]
        title = short(name) if k.endswith("00") and not name.endswith("县") else name
        region = provs[pv]
        detail = (
            "中国"
            if upper and isMunicipal
            else region
            if upper or isMunicipal
            else region + " · " + prefs[pref]
        )
        lat, lon = coords[k] if k in coords else (float(r[3]), float(r[4]))
        elevation = max(-500, int(r[9])) if r and r[9] != "-9999" else 0
        zone = {"71": "Asia/Taipei", "81": "Asia/Hong_Kong", "82": "Asia/Macau"}.get(pv, "Asia/Shanghai")
        words = [
            name,
            tw.convert(title),
            tw.convert(name),
            short(name),
            py(short(name)),
            py(name),
            " ".join(lazy_pinyin(short(name), style=Style.FIRST_LETTER)),
        ]
        if name.endswith("新区"):
            words.extend([name[:-2], py(name[:-2])])
        if len(name) > 2 and name.endswith(("区", "县", "市")):
            words.append(py(name)[: -len(py(name[-1]))])
        if r and r[2] and k not in coords:
            words.append(r[2])
        base = aliases(title, words, cnAlias.get(k, "").split())
        local = short(prefs[pref]) if not upper and not isMunicipal else short(region)
        path = aliases(
            title,
            [local + name, py(local) + py(short(name)), region + name, short(region) + name, detail + name],
            [],
        )
        priority = (0 if k in hotCN else 2 if upper else 4, quality(k, hotCN), -int(r[8]) if r else 0)
        cities.append(
            (priority, (uid, title, detail, "CN", lat, lon, zone, anchor, elevation, parent, base, path))
        )
    for r in rows:
        gid, n, ascii, aka, lat, lon, kind, ft, iso, _, a1, a2, a3, a4, pop, ele, dem, tz, date = r
        if ft in ("PPLH", "PPLQ", "PPLW", "PPLCH"):
            continue
        uid = -int(gid)
        main = disp(r)
        if main.endswith("市") and len(main) > 2:
            main = main[:-1]
        if iso == "KR":
            main = re.sub("广域$|特别$", "", main)
        words = worldNames.get(gid, "").split()
        main = words[0] if words else main
        if not main or not (-90 < float(lat) < 90 and -180 <= float(lon) <= 180):
            continue
        assert ZoneInfo(tz)
        nation = cname(iso)
        admin = regions.get(iso + "." + a1, "")
        detail = nation if not admin or admin in (nation, main, main + "市") else nation + " · " + admin
        names = [n, ascii, english(gid, ascii), unidecode(n)] + getzs(gid)[:4] + iata[gid][:2]
        if re.search("[\u3400-\u9fff]", main):
            names.extend([py(main), tw.convert(main)])
        base = aliases(main, names, words)
        path = aliases(nation, [iso + ascii], [])
        tier = (
            1
            if gid in hotWorld
            else 3
            if ft == "PPLC" or int(pop) >= 500000
            else 5
            if ft in ("PPLA", "PPLA2") or int(pop) >= 100000
            else 6
        )
        cities.append(
            (
                (tier, quality(gid, hotWorld), -int(pop)),
                (
                    uid,
                    main,
                    detail,
                    iso,
                    float(lat),
                    float(lon),
                    tz,
                    uid,
                    int(dem) if dem != "-9999" else 0,
                    iso,
                    base,
                    path,
                ),
            )
        )
    cities.sort(key=lambda z: z[0])
    f = temp / "locations.db"
    db = sqlite3.connect(f)
    db.executescript("""
 CREATE TABLE region(segment TEXT,code TEXT,name TEXT);
 CREATE TABLE city(id INTEGER,name TEXT,detail TEXT,iso TEXT,lat REAL,lon REAL,tz TEXT,anchor INTEGER,alt INTEGER,parent TEXT,keys TEXT,breadcrumb TEXT,children INTEGER);
 """)
    db.executemany("INSERT INTO region VALUES(?,?,?)", divisions)
    db.executemany(
        "INSERT INTO city VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
        [
            (
                uid,
                title,
                detail,
                iso,
                lat,
                lon,
                tz,
                anchor,
                alt,
                parent,
                "|" + base + "|",
                path,
                children[str(uid)] if uid > 11 else children[legacy[uid]] if uid >= 0 else 0,
            )
            for _, (uid, title, detail, iso, lat, lon, tz, anchor, alt, parent, base, path) in cities
        ],
    )
    db.executescript("""
 CREATE INDEX by_parent ON city(parent);
 CREATE UNIQUE INDEX by_id ON city(id);
 PRAGMA user_version=1;
 """)
    db.commit()
    print(
        "locations",
        len(cities),
        "domestic",
        sum(1 for _, s in cities if s[3] == "CN"),
        "regions",
        len(divisions),
    )
    unreachable = db.execute(
        "select parent,count(1) from city where parent not in (select code from region) and parent not in (select anchor from city where children>0) group by parent"
    ).fetchall()
    assert not unreachable, unreachable
    print(
        "Names containing Chinese characters",
        db.execute("select count(1) from city where name GLOB '*[一-龥]*' and iso!='CN'").fetchone(),
    )
    db.close()
    with gzip.GzipFile("locations.db.gz", "wb", mtime=0) as out:
        out.write(f.read_bytes())
    print("Uncompressed and compressed bytes:", f.stat().st_size, Path("locations.db.gz").stat().st_size)


build()
workspace.cleanup()
