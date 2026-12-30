// A local script rather than fetch() keeps the same preview working over file://.
const query = new URLSearchParams(location.search)
const id = Number(query.get('id'))
const parts = Object.create(null)

function notifyCatalog(action) {
  if (parent !== window) parent.postMessage({ channel: 'islets-scene', id, action }, '*')
}

function loadPart(name) {
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = '3d/' + name + '.js'
    script.onload = () => parts[name] ? resolve(parts[name]) : reject(Error('Missing ' + name))
    script.onerror = () => reject(Error('Cannot load ' + name))
    document.head.appendChild(script)
  })
}

async function loadSceneFiles({ list, resources, version, notes }) {
  const scene = list.find(item => item.id === id)
  if (!scene) throw Error('Unknown scene')
  const library = { list: [scene], code: {}, sky: { stars: [] }, moon: {}, orbits: { textures: {} }, version, notes }
  document.getElementById('poster').src = scene.thumb
  const groups = await Promise.all(resources[scene.id].map(loadPart))
  for (const group of groups) {
    Object.assign(library.code, group.code)
    if (group.sky) library.sky = group.sky
    Object.assign(library.orbits, group.orbits)
    Object.assign(library.orbits.textures, group.textures)
    Object.assign(library.moon, group.moon)
  }
  return library
}
