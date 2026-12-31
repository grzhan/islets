const fs = require('node:fs')
const assert = require('node:assert/strict')
const path = require('node:path')
const editions = require('./editions.json')

const examples = {
  26: ['封套', '黑胶', '歌词', '海报'],
  77: ['黑胶', '封套', '歌词', '海报'],
  101: ['上海', '北京', '广州'],
  102: ['海上日月', '青瓷', '深潜', '星轨', '点阵', '光环', '银辉', '表盘一览'],
  105: ['日内', '1 小时', '近一周', '近一月'],
  106: ['24 小时', '1 小时', '近一周', '近一月'],
  107: ['日内', '1 小时', '近一周', '近一月'],
  108: ['日内', '1 小时', '近一周', '近一月']
}
const tips = {
  101: '点城市名搜索或收藏地点，左右滑动切换城市。当天预报和时间都按当地时区显示。',
  102: '左右滑动切换九款表盘。点下方城市栏选时区或离线搜索城市，时钟会自动适应夏令时。',
  103: '左右翻月，点「今天」回到本月。只使用设备的本地日期，不读取日程。',
  104: '选好时长即可开始，支持暂停和继续。头显端在窗口可见时到点短鸣，网页演示静音。',
  105: '默认显示 COMEX 黄金期货。在头显中拖动曲线逐点查价，点名称切换品种。报价存在延迟。',
  106: '选择 BTC、ETH 等美元交易对。上方是最优买卖报价的中间价，下方为蜡烛图和成交量。',
  107: '点左上角切换指数、ETF 或个股，也能按代码查询。时间轴按美东时间显示，报价可能延迟。',
  108: '查看沪深港行情。点「总览」浏览多项报价，输入代码查找更多标的。红涨绿跌，报价可能延迟。'
}
// Include vocabulary that visitors use, even when it is not part of a card title.
const aliases = {
  1:'fanqie timer focus', 2:'daiban checklist reminders', 3:'日程 schedule', 4:'eisenhower', 5:'kanban',
  7:'habit tracker', 11:'sticky memo bianqian', 12:'canvas sketch 画板', 13:'teleprompter', 14:'record',
  18:'mind map', 19:'唐诗 宋词 poetry', 20:'diary', 22:'cpu 内存', 23:'network', 25:'workspace',
  26:'player record music 歌曲 唱片机', 27:'notifications', 29:'shortcuts', 30:'文件传输 share',
  31:'anniversary', 32:'countdown', 33:'world clock', 35:'sunrise sunset', 36:'moon lunar eclipse 月亮',
  37:'星图 星空 star constellation', 38:'globe earth', 40:'stopwatch', 41:'天气 rain', 42:'aqi',
  43:'water', 44:'stand', 49:'coffee', 51:'calculator', 52:'units', 56:'QR code', 57:'color',
  61:'reader', 62:'git', 63:'stock 股票', 69:'sports', 71:'photo', 72:'ambient sounds',
  73:'weather 城市窗', 74:'aquarium 鱼缸', 75:'campfire fireplace 火堆', 76:'radio', 77:'vinyl record 电唱机',
  80:'museum art', 82:'pet 猫猫 小龙', 83:'garden', 85:'muyu', 87:'wheel', 88:'dice', 91:'sudoku', 97:'24点',
  92:'minesweeper', 94:'gomoku', 96:'puzzle', 98:'sokoban', 101:'weather tianqi 气象', 102:'watch time shizhong 海上日月 青瓷 翻页',
  103:'日历 calendar', 104:'pomodoro timer focus', 105:'黄金价格 黄金行情 gold price COMEX 原油 石油',
  106:'crypto 比特币 以太坊', 107:'stock 美股 纳指', 108:'stock 港股 上证', 109:'money tree facaishu 树木 种树 盆景',
  110:'fish', 111:'campfire marshmallow 烤棉花糖', 112:'aquarium 鱼缸', 113:'bonsai 金桔 盆栽 植物',
  114:'earth globe 航线 飞机', 115:'weather bottle', 116:'solar system 行星', 117:'pet 小猫 小龙',
  118:'island islets 海鹦 彩虹', 119:'news', 120:'quota reset', 121:'tasks'
}

module.exports = function buildCatalog(root, out, scenes) {
  const read = file => fs.readFileSync(path.join(root, file), 'utf8').replaceAll('\r\n', '\n')
  const index = read('app/src/main/java/dev/goldpulse/WidgetIndex.kt')
  const groups = JSON.parse('[' + index.match(/val shelves=listOf\((.*)\)/)[1] + ']')
  const rows = new Map()
  for (const [, id, title, kind, text] of read('docs/widgets.md').matchAll(/^\| (\d+) \| ([^|]+?) \| ([^|]+?) \| ([^|]+?) \|$/gm)) {
    rows.set(+id, { title, kind, tip: text.replace(/\[([^\]]+)\]\([^)]+\)/g, '$1') })
  }
  for (const [, id, text] of read('docs/3d.md').matchAll(/^\| (\d+) [^|]+ \| ([^|]+?) \|$/gm)) {
    if (+id >= 109 && !tips[id]) tips[id] = text
  }
  const catalog = new Map()
  const pattern = /WidgetSpec\((\d+),"(.*?)","(.*?)",(\d+)(?:,\s*"([^"]*)")?(?:,\s*(?:keywords=)?"([^"]*)")?\)/g
  for (const [, n, title, desc, category, kind = '离线', kw = ''] of index.matchAll(pattern)) {
    const id = +n
    assert(!catalog.has(id), 'Duplicate component ' + id)
    const row = rows.get(id)
    if (row) {
      assert.equal(row.title, title)
      assert.equal(row.kind, kind)
    }
    catalog.set(id, { id, title, desc, category: +category, kind, kw, tip: tips[id] || row?.tip })
  }
  assert.equal(catalog.size, index.match(/WidgetSpec\(\d+/g).length, 'Unparsed WidgetSpec')
  // Keep the same public gallery across the two 4.4.1 catalog revisions.
  for (const item of editions) {
    const source = catalog.get(item.id)
    if (source) assert.equal(source.title, item.title)
    catalog.set(item.id, { ...item, ...source, tip: source?.tip || item.tip })
  }
  // The Android release and the gallery ship separately. Only include new
  // previews once their card assets are available.
  const version = read('app/build.gradle.kts').match(/versionName\s*=\s*"([^"]+)"/)[1]
  for (const id of [122,123,124,125]) {
    if (!fs.existsSync(path.join(out, 'cards', id + '.webp'))) catalog.delete(id)
  }
  const cards = Array.from(catalog.values()).sort((a,b) => a.id-b.id)
  for (const item of cards) {
    const { id } = item
    assert(item.tip && groups[item.category], 'Missing instructions or category for ' + id)
    item.kw = [item.kw, aliases[id]].filter(Boolean).join(' ')
    if (scenes.has(id)) item.scene = id >= 111 ? '空间摆件' : '3D 卡片'
    if ([103,104,119,121].includes(id)) {
      item.demo = true
      continue
    }
    const asset = id === 77 ? 26 : id
    const initial = fs.existsSync(path.join(out, 'cards', id+'-1.webp'))
    const views = examples[id] || (initial ? ['示例', '初始状态'] : ['示例'])
    item.views = views.map((label, i) => {
      const variant = id === 77 && i < 2 ? 1-i : i
      const stem = asset + (variant ? '-' + variant : '')
      const img = !variant && id === 101 ? '../media/weather.webp' :
        !variant && id === 105 ? '../media/gold.webp' : 'cards/' + stem + '.webp'
      const dark = item.scene ? img : 'cards/' + stem + '-dark.webp'
      for (const file of [img, dark]) assert(fs.existsSync(path.join(out, file)), 'Missing ' + file)
      return [label, img, dark]
    })
  }
  assert.equal(scenes.size, 15)
  const header = '// Generated by node tools/build-pages.cjs. One entry per component.\n'
  fs.writeFileSync(path.join(out, 'catalog.js'), header + 'const islets = {version:' + JSON.stringify(version)
    + ',groups:' + JSON.stringify(groups) + ',cards:[\n' + cards.map(x => JSON.stringify(x)).join(',\n') + '\n]}\n')
  console.log(cards.length, 'previews,', scenes.size, 'interactive 3D scenes,', version)
}
