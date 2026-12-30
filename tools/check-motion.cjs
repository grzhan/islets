// Replay only transforms produced by the QA app. Reject clipping of moving
// meshes, including the optional interaction GLB. No screenshots required.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const replay=require('./check-replay.cjs');
const assets=path.join(__dirname,'../app/src/main/assets');
const T=new Function(fs.readFileSync(path.join(assets,'scenes/three.min.js'),'utf8')+';return THREE')();
// Span and vertical origin in the miniature's own coordinate system.
// For the aquarium and bottle the SDK derives these from rest geometry.
const fit={
 111:[3.35,3.5,3.35,1.48],112:[9.19,4.642,4.178,-.08],
 113:[4.52,3.61,4.52,1.731],114:[3.93,3.05,3.93,-.121],
 115:[2.5403624,3.974,2.5403624,1.938],116:[11.72,8.64,11.72,0],
 117:[3.22,2.8,3.16,1.32],118:[4.32,4.04,4.32,.48]
};
function load(asset,indexByName){
 const b=fs.readFileSync(path.join(assets,asset+'.glb'));
 const split=20+b.readUInt32LE(12);
 const g=JSON.parse(b.toString('utf8',20,split));
 function unpack(p){
   const a=g.accessors[p.attributes.POSITION];
   const v=g.bufferViews[a.bufferView];
   assert(a.componentType===5126&&a.type==='VEC3'&&(!v.byteStride||v.byteStride===12));
   const data=new Float32Array(b.buffer,b.byteOffset+split+8+(v.byteOffset||0)+(a.byteOffset||0),3*a.count);
   const box=new T.Box3().setFromArray(data);
   return {data,box}
 }
 const meshes=g.meshes.map(m=>m.primitives.map(unpack));
 function build(i){
   const n=g.nodes[i];
   const local=new T.Matrix4();
   if(n.matrix)local.fromArray(n.matrix);
   else local.compose(new T.Vector3(...(n.translation||[])),new T.Quaternion(...(n.rotation||[])),new T.Vector3(...(n.scale||[1,1,1])));
   return {name:n.name,offset:indexByName.get(n.name),local,world:new T.Matrix4(),
     parts:meshes[n.mesh]||[],children:(n.children||[]).map(build)}
 }
 return g.scenes[g.scene||0].nodes.map(build)
}
function check(file){
 const tape=replay(file);
 const {id,index,items}=tape;
 const records=new Map(items.map((n,i)=>[n,4+i*11]));
 const roots=[...load('models/'+id+'_'+index,records),...load('touch/'+id+'_'+(id===113?index:0),records)];
 const [w,h,d,y]=fit[id],s=Math.min(.88/Math.max(w,d),.727/h);
 // Normalize by the shortest side of the requested PICO volume.
 const base=new T.Matrix4().makeScale(s,s,s);
 base.setPosition(0,.046-y*s,0);
 const p=new T.Vector3(),q=new T.Quaternion(),k=new T.Vector3();
 const bounds=new T.Box3(),test=new T.Box3();
 const limit=[.496/.88,.4672/.88,.5];
 let visible=0,worst=Infinity,at='';
 function visit(n,parent,row,frame){
   const i=n.offset;
   if(i!==undefined){
     if(!row[i+10])return;
     n.local.compose(p.fromArray(row,i),q.fromArray(row,i+3),k.fromArray(row,i+7))
   }
   n.world.multiplyMatrices(parent,n.local);
   for(const part of n.parts){
     visible++;
     test.copy(part.box).applyMatrix4(n.world);
     // Most vertices are interior. Transform exact vertices only when
     // the joint's oriented box might extend a known extreme.
     if(bounds.containsBox(test))continue;
     const v=part.data;
     for(let i=0;i<v.length;i+=3)bounds.expandByPoint(p.fromArray(v,i).applyMatrix4(n.world));
     const m=bounds.min,M=bounds.max;
     const margin=Math.min(limit[0]+m.x,limit[0]-M.x,limit[1]+m.y,limit[1]-M.y,limit[2]+m.z,limit[2]-M.z);
     if(margin<worst){
       worst=margin;
       at=n.name+' @ '+frame
     }
   }
   for(const c of n.children)visit(c,n.world,row,frame)
 }
 for(const [i,row] of tape.data.entries())for(const r of roots)visit(r,base,row,i);
 const f=v=>v.toArray().map(x=>x.toFixed(3)).join(' ');
 console.log(id,index,tape.frames,'frames',visible,'parts',f(bounds.min),'to',f(bounds.max),'margin',worst.toFixed(4),at);
 assert(visible>tape.frames&&Number.isFinite(worst)&&worst>0,'Geometry left the PICO window at '+at)
}
if(require.main===module){
 assert(process.argv.length>2,'node tools/check-motion.cjs <replay.bin> [...]');
 for(const file of process.argv.slice(2))check(file)
}
module.exports=check;
