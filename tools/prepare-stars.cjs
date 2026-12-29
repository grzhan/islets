// node tools/prepare-stars.cjs <d3-celestial/data/stars.6.json>
// Credit and redistribution terms in assets/licenses/StarMap.txt.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'../app/src/main/assets');
const read=name=>JSON.parse(fs.readFileSync(name,'utf8'));
const list=read(process.argv[2]).features,lines=read(path.join(root,'stars.json'));
const ends=new Set(lines.flatMap(([,paths])=>paths.flat().map(p=>p.join(','))));
const n=ends.size;
const data=Buffer.alloc(list.length*6);
const clamp=x=>Math.round(Math.max(0,Math.min(255,x)));
list.sort((a,b)=>b.properties.mag-a.properties.mag);
for(const [i,obj] of list.entries()){
 const {mag,bv}=obj.properties,[ra,dec]=obj.geometry.coordinates;
 assert(Math.abs(ra)<=180&&Math.abs(dec)<=90&&mag>=-2&&mag<=6);
 ends.delete([ra,dec].join(','));
 // 0.0055 degree longitude steps and 0.00275 degree latitude steps.
 data.writeInt16LE(Math.round(ra*32767/180),6*i);
 data.writeInt16LE(Math.round(dec*32767/90),6*i+2);
 data[6*i+4]=clamp((mag+2)*31.75);
 data[6*i+5]=clamp((Number(bv||.52)+.4)*96)
}
assert(ends.size<=3);
fs.writeFileSync(path.join(root,'scenes/hip.bin'),data);
console.log('Stars',list.length,'bytes',data.length,'matched',n-ends.size,'of',n,'remaining endpoints',Array.from(ends));
