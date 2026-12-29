// Offline coverage of all constellations. Exercise the same projection and
// geometry as the WebView; images are unnecessary for this numerical check.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const dir=path.resolve(__dirname,'../app/src/main/assets');
const read=f=>fs.readFileSync(path.join(dir,f),'utf8');
const T=new Function(read('scenes/three.min.js')+';return THREE')();
const stars=JSON.parse(read('stars.json'));
const names=new Map();
const rad=Math.PI/180, {sin,cos}=Math;
stars.forEach(([code,lines],id)=>{
 if(!names.has(code))names.set(code,{id,pts:new Map()});
 const record=names.get(code);
 for(const [ra,dec] of lines.flat())record.pts.set(ra+','+dec,new T.Vector3(cos(dec*rad)*cos(ra*rad),cos(dec*rad)*sin(ra*rad),sin(dec*rad)))
});
const host=read('../java/dev/goldpulse/TimeSky.kt');
assert.equal(names.size,88);
for(const code of names.keys())assert(host.includes('"'+code+'" to "'),code);
class DummyImage {async decode(){}}
const catalog=fs.readFileSync(path.join(dir,'scenes/hip.bin')).toString('base64');
const create=new Function('Image','window',read('scenes/kit.js')+read('scenes/sky.js')+'\nreturn studio;')(DummyImage,{CONFIG:{stars,catalog}});
const scene=create(T,37,false,{});
assert.equal(scene.catalogSize,5044);
let count=0,clipped=0,largest=0,examples=[],unique=new Set();
for(let lat of [-90,-89,-69,-54,-35,-24,-16,0,14,26,31.2,39,52,68,89,90])for(let lst=0;lst<360;lst+=5){
 const a=lst*rad,h=lat*rad;
 const mat=new T.Matrix4().set(-sin(a),cos(a),0,0,cos(h)*cos(a),cos(h)*sin(a),sin(h),0,
   sin(h)*cos(a),sin(h)*sin(a),-cos(h),0,0,0,0,1);
 for(const [code,{id,pts}] of names){
   const above=Array.from(pts.values(),p=>p.clone().applyMatrix4(mat)).filter(p=>p.y>0);
   if(above.length<2)continue;
   unique.add(code);
   scene.view.aspect=scene.camera.aspect=count%2?1:452/286;
   Object.assign(scene.state,{lat,lst,choice:id});
   scene.draw();
   scene.camera.updateMatrixWorld();
   const u=scene.uniform;
   assert(Math.abs(u.forward.value.dot(u.zenith.value)-sin(scene.view.pitch))<1e-7);
   assert(Math.abs(u.forward.value.dot(u.rightward.value))<1e-7);
   assert(Math.abs(u.upward.value.dot(u.rightward.value))<1e-7);
   let max=0;
   for(const point of above){
     point.project(scene.camera);
     const r=Math.max(Math.abs(point.x),Math.abs(point.y));
     assert(Number.isFinite(r)&&point.z>=-1&&point.z<=1,code);
     max=Math.max(r,max)
   }
   count++;
   if(max>1.001){
     clipped++;
     examples.push([code,lat,lst,max.toFixed(3)])
   }
   largest=Math.max(largest,max)
 }
}
console.log(unique.size,'figures,',count,'visible fields. Clipped',clipped,examples.slice(0,7),'max NDC',largest.toFixed(4));
assert.equal(unique.size,88);
assert.equal(clipped,0);
assert(largest<.9);
scene.release();
