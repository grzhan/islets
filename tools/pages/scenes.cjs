// Build the same viewer as tools/showcase.cjs, with local, per-scene resources.
const fs = require('node:fs')
const path = require('node:path')
const assert = require('node:assert/strict')
const { template, library } = require('../showcase.cjs')

module.exports = function exportScenes(out) {
  const { code, list, moon, sky, orbits, notes, version } = library
  const resources = {}
  const write = (file, data) => fs.writeFileSync(path.join(out, file), data)
  fs.mkdirSync(path.join(out, '3d'), { recursive: true })

  // The offline loader uses ordinary <script> tags. The binary data therefore
  // also works when opening docs/index.html directly from the filesystem.
  const bundles = new Set()
  function bundle(name, payload) {
    assert(!bundles.has(name))
    bundles.add(name)
    write('3d/' + name + '.js', 'parts[' + JSON.stringify(name) + '] = ' + JSON.stringify(payload) + '\n')
  }
  const scripts = (...keys) => Object.fromEntries(keys.map(key => {
    assert(code[key], 'Missing script ' + key)
    return [key, code[key]]
  }))
  bundle('engine', { code: scripts('three.min', 'kit', 'viewer') })
  bundle('panels', { code: scripts('gpu') })
  bundle('studio', { code: scripts('backdrop') })
  for (const family of new Set(list.map(x => x.scene))) {
    const extra = family === 'plant' ? ['orchardPreview'] : family === 'isle' ? ['islandPreview'] : []
    if (code[family + '.gpu']) extra.push(family + '.gpu')
    bundle(family, { code: scripts(family, ...extra) })
  }
  const { terrain, ...phases } = moon
  bundle('lunar-relief', { moon: { terrain } })
  bundle('phases', { moon: phases })
  bundle('stars', { sky })

  const { textures, earthGrid, planetDEM } = orbits
  const shared = ['clouds.png', 'lroc_color_2k.jpg', 'orbit/day.jpg']
  const earth = ['orbit/veil.png', 'orbit/twilight.jpg', 'orbit/night.jpg']
  const planets = Object.keys(textures).filter(key => !shared.includes(key) && !earth.includes(key) && key !== 'earth.jpg')
  const maps = keys => Object.fromEntries(keys.map(key => {
    assert(textures[key], 'Missing map ' + key)
    return [key, textures[key]]
  }))
  bundle('globe', { orbits: { earthGrid }, textures: maps(shared) })
  bundle('earth', { textures: maps(earth) })
  bundle('planets', { orbits: { planetDEM }, textures: maps(planets) })
  const extras = {
    36: ['lunar-relief', 'phases'],
    37: ['stars'],
    114: ['lunar-relief', 'globe', 'earth'],
    116: ['lunar-relief', 'globe', 'planets']
  }
  const menu = list.map(({ id, scene, thumb, title }) => {
    const files = ['engine', id <= 110 ? 'panels' : 'studio', scene, ...(extras[id] || [])]
    for (const name of files) assert(bundles.has(name))
    resources[id] = files
    const file = 'cards/' + id + '.webp'
    // Preserve the 4:3 renders from posters.cjs. The app also ships a fallback
    // thumbnail for each scene, so a newly added scene can be previewed right away.
    if (!fs.existsSync(path.join(out, file))) write(file, Buffer.from(thumb.split(',')[1], 'base64'))
    return { id, scene, title, thumb: file }
  })
  const source = JSON.stringify({ list: menu, resources, notes, version }).replaceAll('<', '\\u003c')
  assert(template.includes('<!-- PAGES_LOADER -->'))
  const viewer = template
    .replace("img-src data:", "img-src 'self' data:")
    .replace("script-src 'unsafe-inline'", "script-src 'self' 'unsafe-inline'")
    .replace("style-src 'unsafe-inline'", "style-src 'self' 'unsafe-inline'")
    .replace('</head>', '<link rel="stylesheet" href="scene.css">\n</head>')
    .replace('<!-- PAGES_LOADER -->', '<script src="scene-loader.js"></script>')
    .replace('@@ISLETS_DATA@@', () => source)
  write('scene.html', viewer)
  const more = ['Lucide', 'Places', 'VantAreaData'].map(name =>
    fs.readFileSync(path.join(__dirname, '../../app/src/main/assets/licenses', name + '.txt'), 'utf8').replaceAll('\r\n', '\n'))
  write('credits.txt', [notes, ...more].join('\n\n'))
  return new Set(menu.map(item => item.id))
}
