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
// Clip every stationary triangle to the slab swept by the mill. A vertex
// test misses long branches and railings which cross the slab in mid-span.
const inverse=mill.matrixWorld.clone().invert();
function localVertices(m){
 const mat=inverse.clone().multiply(m.matrixWorld),p=m.geometry.attributes.position;
 return Array.from({length:p.count},(_,i)=>new T.Vector3().fromBufferAttribute(p,i).applyMatrix4(mat))
}
let front=-Infinity,rear=Infinity,rim=0;
const radial=p=>Math.hypot(p.x,p.y);
mill.traverse(m=>{
 if(!m.isMesh)return;
 for(const p of localVertices(m))if(radial(p)>.154){
   front=Math.max(front,p.z);rear=Math.min(rear,p.z);rim=Math.max(rim,radial(p))
 }
});
function cut(points,z,side){
 const out=[];
 let a=points.at(-1);
 for(const b of points){
   const inside=side*(b.z-z)>=0;
   if(inside!==(side*(a.z-z)>=0))out.push(a.clone().lerp(b,(z-a.z)/(b.z-a.z)));
   if(inside)out.push(b);
   a=b
 }
 return out
}
function distanceToHub(poly){
 let closest=Infinity,lo=Infinity,hi=-Infinity,a=poly.at(-1);
 for(const b of poly){
   const dx=b.x-a.x,dy=b.y-a.y;
   const u=Math.max(0,Math.min(1,-(dx*a.x+dy*a.y)/(dx*dx+dy*dy||1)));
   closest=Math.min(closest,Math.hypot(a.x+dx*u,a.y+dy*u));
   const d=a.x*b.y-b.x*a.y;
   lo=Math.min(lo,d);hi=Math.max(hi,d);a=b
 }
 return lo>0||hi<0?0:closest
}
let faces=0,nearest=Infinity;
for(const [name,gap] of [['Sunlit',.016],['TreeTop',.059],['SunFlag',.161]])find(name).traverse(m=>{
 if(!m.isMesh)return;
 const pts=localVertices(m),ix=m.geometry.index.array;
 const low=rear-gap,high=front+gap;
 for(let i=0;i<ix.length;i+=3){
   const a=pts[ix[i]],b=pts[ix[i+1]],c=pts[ix[i+2]];faces++;
   if(Math.min(a.z,b.z,c.z)>high||Math.max(a.z,b.z,c.z)<low)continue;
   const poly=cut(cut([a,b,c],low,1),high,-1);
   if(!poly.length||poly.every(p=>radial(p)<.157))continue; // central axle
   const r=distanceToHub(poly)-rim;
   nearest=Math.min(nearest,r);
   assert(r>gap,name+' rotating clearance '+r+' local '+a.toArray())
 }
});
console.log(faces,'static faces checked against swept blades, nearest radial margin in slab',nearest.toFixed(4));
const bytes=fs.readFileSync(path.join(process.env.ISLETS_DEST||path.join(dir,'models'),'118_0.glb'));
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
// Reduce every vertex to its radial and height support. A support test
// over both signs of yaw covers a full turn without missing edge frames.
const slices=new Float32Array(480);
let samples=0,widest=0,upper=-10,lower=10;
const v=new T.Vector3(),parts=['Gaze1','PortTip2','StarTip0','Spindrift6','Fall18','Puff8'];
for(const n of parts)assert(gltf.nodes.some(x=>x.name===n),n);
function record(m,step=1){
 const p=m.geometry.attributes.position;
 for(let j=0;j<p.count;j+=step){
   v.fromBufferAttribute(p,j).applyMatrix4(m.matrixWorld);
   const r=Math.hypot(v.x,v.z);
   widest=Math.max(widest,r);lower=Math.min(lower,v.y);upper=Math.max(upper,v.y);
   const i=Math.floor((v.y+1.8)*100);
   slices[i]=Math.max(slices[i],r);samples++
 }
}
for(let i=0;i<110;i++){
 const t=i*.9463;
 scene.state.night=i%2===1;scene.draw(t);scene.root.updateMatrixWorld(true);
 scene.root.traverseVisible(m=>{
   if(!m.isMesh)return;
   if(i<2){record(m);return}
   if(m.parent.name==='Sunlit'||m.parent.name==='Lanterns')return;
   if(m.parent.name==='TreeTop'&&i%14!==0)return;
   record(m,i%8?9:3)
 });
 const fall=find('Fall0'),u=t*.675%1;
 assert(Math.abs(fall.position.y-(.216-.095*u-1.236*u*u))<1e-6);
 const wrist=find('PortTip1').rotation.z;
 assert(Math.abs(wrist+find('StarTip1').rotation.z)<1e-6)
}
assert(widest<2.16&&upper<.48+2.02&&lower>.48-2.02,'PICO volume limits');
let worst=0,views=0;
for(const aspect of [.746,1,1.277,1.6,2.421])for(let j=0;j<=52;j++){
 scene.view.aspect=scene.camera.aspect=aspect;
 scene.view.pitch=-.65+1.3*j/52;
 scene.view.yaw=-.269;
 scene.draw(j*.17);
 scene.camera.updateMatrixWorld();
 const cam=scene.camera,coef=1/Math.tan(cam.fov*Math.PI/360);
 const cs=Math.cos(scene.view.pitch+.211),sn=Math.sin(scene.view.pitch+.211);
 const distance=cam.position.y*sn+cam.position.z*cs;
 const center=cam.position.y*cs-cam.position.z*sn;
 for(let i=0;i<slices.length;i++)if(slices[i]>0){
   const r=slices[i];
   for(const y of [i*.01-1.8,(i+1)*.01-1.8]){
     const d=distance-y*sn;
     const x=coef*r/(aspect*Math.sqrt(d*d-r*r*cs*cs));
     const a=coef*Math.abs(y*cs-r*sn-center)/(d-r*cs);
     const b=coef*Math.abs(y*cs+r*sn-center)/(d+r*cs);
     worst=Math.max(worst,x,a,b)
   }
 }
 views++
}
console.log(samples,'points, bounds',widest.toFixed(3),lower.toFixed(3),upper.toFixed(3),
  views,'full yaw projection sweeps, largest extent',worst.toFixed(4));
assert(worst<.991);
