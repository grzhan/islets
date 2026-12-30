// node tools/showcase.cjs PATH/Islets-3D.html
// Offline exhibit. The iframe loads a single scene at a time, with no server,
// native bridge, remote JavaScript or build-time dependency on a running APK.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const target=process.argv[2];
if(require.main===module)assert(target&&target.toLowerCase().endsWith('.html'),'Choose an output .html path');
const bin=name=>fs.readFileSync(path.join(__dirname,'..',name));
const utf=name=>bin(name).toString('utf8').replaceAll('\r\n','\n');
const assets='app/src/main/assets/',scenes=assets+'scenes/',maps='tools/planet-maps/';
const raw=file=>bin(file).toString('base64');
const uri=file=>'data:image/'+({jpg:'jpeg',png:'png',svg:'svg+xml',webp:'webp'}[file.split('.').at(-1)])+';base64,'+raw(file);
const index=utf('app/src/main/java/dev/goldpulse/WidgetIndex.kt');
const titles=new Map([...index.matchAll(/WidgetSpec\((\d+),"([^"]+)"/g)].map(([,id,title])=>[+id,title]));
const icon=uri('design/islets.svg');
const order=[
  [75,'fire',1],[82,'buddy',2],[74,'water'],[110,'water'],[109,'plant'],[36,'sky'],[37,'sky'],
  [113,'plant',3],[118,'isle'],[114,'orbit'],[115,'cloud'],[116,'orbit'],[112,'water'],[117,'buddy',4],[111,'fire']
];
const list=order.map(([id,scene,art=0])=>{
  const title=titles.get(id);assert(title);
  const thumb=uri((id<40?'tools/showcase/':scenes+'art/')+'p'+id+'_'+art+'.webp');
  return {id,title,scene,thumb}
});
const scripts=new Set(['three.min','kit','gpu','viewer']);
for(const [id,scene] of order){
  scripts.add(scene);
  if(id<111)scripts.add(scene+'.gpu')
}
const code=Object.fromEntries([...scripts].map(key=>[key,utf(scenes+key+'.js')]));
code.backdrop=utf('tools/showcase/backdrop.js');
code.islandPreview=utf('tools/showcase/island.js');
code.orchardPreview=utf('tools/showcase/orchard.js');
const stars=JSON.parse(utf(assets+'stars.json'));
const nameSource=utf('app/src/main/java/dev/goldpulse/TimeSky.kt').split('val starNames=mapOf(')[1].split(')')[0];
const names=Object.fromEntries([...nameSource.matchAll(/"(\w+)" to "([^"]+)"/g)].map(([,n,x])=>[n,x+'座']));
assert.equal(Object.keys(names).length,88);
const moon={replay:JSON.parse(utf('tools/showcase/eclipse.json')),map:[uri(scenes+'lroc.jpg'),uri(scenes+'lola.png')],terrain:raw(scenes+'luna.bin')};
const sky={stars,names,labels:JSON.parse(utf(scenes+'labels.json')),catalog:raw(scenes+'hip.bin'),galaxy:uri(scenes+'milkyway.jpg'),hills:uri(scenes+'ridge.webp')};
const files=['clouds.png','earth.jpg','lroc_color_2k.jpg',...fs.readdirSync(path.join(__dirname,'planet-maps','orbit')).filter(n=>n!=='sun.jpg'&&/\.(png|jpg)$/.test(n)).sort().map(n=>'orbit/'+n)];
const planetDEM=Object.fromEntries(['mercury','mars','ring'].map(n=>[n,raw(maps+n+'.bin')]));
const orbits={earthGrid:raw(maps+'height.bin'),planetDEM,textures:Object.fromEntries(files.map(k=>[k,uri(maps+k)]))};
const notes=['Three','SpaceMaps','StarMap'].map(n=>utf(assets+'licenses/'+n+'.txt')).join('\n\n');
const version=utf('app/build.gradle.kts').match(/versionName\s*=\s*"([^"]+)"/)[1];
// The Pages build uses the same models, controls and credits, but loads only
// the resources for the selected scene instead of sending the entire exhibit.
const library={code,list,moon,sky,orbits,notes,version};
const template=utf('tools/showcase/index.html').replaceAll('@@ISLETS_ICON@@',icon);
module.exports={library,template};
if(require.main===module){
  const data=JSON.stringify(library).replaceAll('<','\\u003c');
  fs.writeFileSync(target,template.replace('@@ISLETS_DATA@@',()=>data));
  console.log(list.length,'scenes,',Math.round(fs.statSync(target).size/104857.6)/10,'MiB,',version)
}
