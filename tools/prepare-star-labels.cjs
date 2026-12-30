// node tools/prepare-star-labels.cjs <d3-celestial/data/stars.6.json> <data/starnames.json>
// Coordinates and magnitudes always come from the matching compact HIP file.
// The index is coupled to the quantisation and stable magnitude sort in prepare-stars.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'../app/src/main/assets');
const read=name=>JSON.parse(fs.readFileSync(name,'utf8'));
const lines=read(path.join(root,'stars.json'));
const hip=fs.readFileSync(path.join(root,'scenes/hip.bin'));
const source=fs.readFileSync(path.join(root,'../java/dev/goldpulse/TimeSky.kt'),'utf8');
const cn=new Map([...source.split('val starNames=mapOf(')[1].split(')')[0].matchAll(/"(\w+)" to "([^"]+)"/g)].map(([,n,x])=>[n,x+'座']));
const stars=read(process.argv[2]).features,names=read(process.argv[3]);
assert.equal(stars.length*6,hip.length);
assert.equal(cn.size,88);
const familiar=new Map([[11767,'北极星'],[32349,'天狼星'],[69673,'大角星'],[30438,'老人星'],[91262,'织女星'],[97649,'牛郎星']]);
const index=[],seen=new Set();
stars.sort((a,b)=>b.properties.mag-a.properties.mag);
for(const [j,o] of stars.entries()){
 const [ra,dec]=o.geometry.coordinates;
 assert(hip.readInt16LE(6*j)===Math.round(ra*32767/180));
 assert(hip.readInt16LE(6*j+2)===Math.round(dec*32767/90))
}
for(let j=stars.length-1;j>=0;j--){
 const o=stars[j],s=names[o.id];if(!s||!cn.has(s.c))continue;
 const ordinal=lines.findIndex(([code])=>code===s.c);assert(ordinal>=0);
 const bayer=s.bayer?.replace(/[0-9]/g,n=>'⁰¹²³⁴⁵⁶⁷⁸⁹'[+n]);
 const raw=s.zh?.split(' ')[0];
 // Use the catalogue designation for ambiguous or duplicate translations.
 const label=familiar.get(o.id)||(raw&&/^[\u3400-\u9fff]{1,6}$/.test(raw)&&
   !/^(天园十|卷舌增七|天津二|萁宿三|吉娜恩)$/.test(raw)&&!seen.has(raw)?raw:'');
 if(!label&&!bayer)continue;
 if(o.properties.mag>4.48&&seen.has(s.c))continue;
 const designation=cn.get(s.c)+' '+(bayer||'HIP '+o.id);
 const short=label||designation;
 if(seen.has(short))continue;
 index.push([j,ordinal,short,label?designation:'']);
 seen.add(s.c);seen.add(short)
}
assert(!/[<>]/.test(JSON.stringify(index)));
assert(new Set(index.map(x=>x[1])).size>=87);
fs.writeFileSync(path.join(root,'scenes/labels.json'),JSON.stringify(index)+'\n');
console.log(index.length,'names,',index.filter(x=>x[3]).length,'vernacular labels,',new Set(index.map(x=>x[1])).size,'constellations');
