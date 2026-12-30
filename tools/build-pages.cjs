// Run from any directory with Node.js 18+. No npm dependencies or network access.
const fs = require('node:fs')
const path = require('node:path')
const assert = require('node:assert/strict')
const root = path.join(__dirname, '..')
const out = path.join(root, 'docs/site')
const read = name => fs.readFileSync(path.join(root, name), 'utf8').replaceAll('\r\n', '\n')
const write = (name, s) => fs.writeFileSync(path.join(out, name), s)
const scenes = require('./pages/scenes.cjs')(out)
require('./pages/catalog.cjs')(root, out, scenes)

// Keep the banner artwork in sync with the README. The site's wordmark is live
// HTML, so it can reflow without cropping the text on narrow screens.
const art = read('design/banner.svg').split('<!-- Wordmark and sunrise mark')[0]
assert(art.includes('<!-- Floating island -->') && art.includes('translate(1007 134) rotate(28)'))
const motion = `<style>
  @media (prefers-reduced-motion: no-preference) {
    #blades { animation: wind 22s linear infinite }
    #boat { animation: sail 22s ease-in-out alternate infinite }
    #spray { animation: flow 1.5s linear infinite }
    @keyframes wind { from { transform: rotate(28deg) } to { transform: rotate(388deg) } }
    @keyframes sail { to { transform: translate(80px, 1px) } }
    @keyframes flow { to { stroke-dashoffset:-60 } }
  }
</style>`
const sky = art
  .replace('width="1440" height="440"', 'width="1440" height="440" preserveAspectRatio="none"')
  .replace('<g clip-path="url(#frame)">', motion + '\n  <g>')
  .replace('<g transform="translate(534 375)">', '<g transform="translate(534 375)"><g id="boat">')
  .replace('<g fill="#267aa1">', '</g><g fill="#267aa1">')
  .replace(/(<g transform="translate\(1007 134\)) rotate\(28\)">([\s\S]*?)<\/g>/, '$1"><g id="blades" transform="rotate(28)">$2</g></g>')
  .replace('<g fill="#e5ffff">', '<path id="spray" d="M953 279Q952 337 946 366M978 294Q974 351 980 377" fill="none" stroke="#fff" stroke-opacity=".72" stroke-width="3" stroke-linecap="round" stroke-dasharray="8 52"/><g fill="#e5ffff">')
write('coast.svg', sky.trimEnd() + '\n  </g>\n</svg>\n')
write('icon.svg', read('design/islets.svg').replace('<rect width="1024" height="1024"', '<circle cx="512" cy="512" r="512"'))
