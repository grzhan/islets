// node tools/gallery.cjs <directory containing day/,dark/,day-empty/,dark-empty/> <out.html>
const fs = require('node:fs')
const path = require('node:path')
const assert = require('node:assert/strict')
const [dir, output] = process.argv.slice(2)
if (!dir || !output) throw Error('Pass the folder of QA exports and output HTML path.')
const read = file => fs.readFileSync(path.join(__dirname, '..', file), 'utf8')
const index = read('app/src/main/java/dev/goldpulse/WidgetIndex.kt')
const guide = read('docs/widgets.md')
const rows = [...guide.matchAll(/^\| (\d+) \| ([^|]+?) \| ([^|]+?) \| ([^|]+?) \|$/gm)]
const categories = JSON.parse('[' + index.match(/val shelves=listOf\((.*)\)/)[1] + ']')
const ids = [...index.matchAll(/WidgetSpec\((\d+),"(.*?)","(.*?)",(\d+)(?:,\s*"([^"]*)")?(?:,\s*(?:keywords=)?"([^"]*)")?\)/g)]
const all = ids.filter(([,n])=>Number(n)<=99 || Number(n)===119).map(([,n,title,desc,c,kind='离线',kw='']) => {
  const id=Number(n)
  const entry=rows.find(row=>Number(row[1])===id)
  assert.ok(entry,'Missing instructions for '+id)
  assert.equal(entry[2], title)
  assert.equal(entry[3], kind)
  const images={}
  for(const folder of ['day','dark','day-empty','dark-empty']){
    const data=fs.readFileSync(path.join(dir,folder,'card'+id+'.webp'))
    assert.equal(data.toString('ascii',8,12),'WEBP')
    images[folder]='data:image/webp;base64,'+data.toString('base64')
  }
  return {id,title,desc,kw,kind,category:categories[c],tip:entry[4],images}
})
assert.equal(all.length,97)
const icon=fs.readFileSync(path.join(__dirname,'../app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png'))
const html=read('tools/gallery.html').replaceAll('__ISLETS_ICON__','data:image/png;base64,'+icon.toString('base64'))
  .replaceAll('__ISLETS_COUNT__',String(all.length))
  .replace('__ISLETS_CATALOG__',()=>JSON.stringify(all).replace(/</g,'\\u003c'))
fs.writeFileSync(output,html)
console.log('Catalog generated for',all.length,'widgets with 4 native previews each.')
