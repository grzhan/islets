// Check invariant geometry rather than depending on a particular animation
// time. A radial bound covers all rotations and the full flap of each wing.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const dir=path.resolve(__dirname,'../app/src/main/assets');
const read=name=>fs.readFileSync(path.join(dir,'scenes',name+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const make=new Function(read('kit')+'\n'+read('isle')+'\nreturn studio;')();
const scene=make(T,118,true,{});
scene.draw(0);scene.root.updateMatrixWorld(true);
const find=id=>assertNotNull(scene.root.getObjectByName(id),id);
function assertNotNull(x,id){assert(x,id);return x}
const center=o=>o.getWorldPosition(new T.Vector3());
const vec=new T.Vector3();
function radius(o,pivot){
 let r=0;
 o.traverse(m=>{
   if(!m.isMesh)return;
   const pos=m.geometry.attributes.position;
   for(let j=0;j<pos.count;j++){
     vec.fromBufferAttribute(pos,j).applyMatrix4(m.matrixWorld);
     r=Math.max(r,vec.distanceTo(pivot))
   }
 });
 return r
}
const mill=find('Mill'),pivot=center(mill),maxSail=Math.hypot(pivot.x,pivot.z)+radius(mill,pivot);
let minBird=Infinity;
for(let i=0;i<3;i++){
 const bird=find('Gull'+i),p=center(bird);
 for(const branch of bird.children){
   const b=branch.isGroup?center(branch):p;
   minBird=Math.min(minBird,Math.hypot(p.x,p.z)-radius(branch,b)-b.distanceTo(p))
 }
}
assert(minBird>maxSail,'Wing and canvas envelopes overlap');
const bytes=fs.readFileSync(path.join(dir,'models/118_0.glb'));
const gltf=JSON.parse(bytes.toString('utf8',20,20+bytes.readUInt32LE(12)));
const mesh=name=>gltf.meshes[assertNotNull(gltf.nodes.find(v=>v.name===name),name).mesh].primitives;
for(const [day,night] of [['Sunlit','Moonlit'],['Mill','NightMill'],['TreeTop','TreeNight']]){
 const a=mesh(day),b=mesh(night);
 assert.equal(a.length,b.length);
 for(let i=0;i<a.length;i++){
   assert.deepEqual(a[i].attributes,b[i].attributes);
   assert.equal(a[i].indices,b[i].indices);
   const atlas=p=>gltf.materials[p.material].pbrMetallicRoughness.baseColorTexture.index;
   assert.notEqual(atlas(a[i]),atlas(b[i]))
 }
}
console.log('Gulls inside edge',minBird.toFixed(4),'sails outside edge',maxSail.toFixed(4),'day/night share geometry');
