// Headless sweeps of the five native fish and all moving hardscape.
// Rasterise the moving surfaces into a grid in local tank coordinates.
// Sample the detailed geometry of each fish against that swept volume and
// an inscribed ellipsoid for each neighbouring body.
'use strict';
const fs=require('node:fs'),assert=require('node:assert/strict'),path=require('node:path');
const src=n=>fs.readFileSync(path.resolve(__dirname,'../app/src/main/assets/scenes',n+'.js'),'utf8');
const T=Function(src('three.min')+';return THREE')();
const studio=Function(src('kit')+'\n'+src('water')+';return studio')();
const s=studio(T,112,true,{}),root=s.root,F=s.water.fish;
const pitch=.035,W=270,H=138,D=124;
const field=new Uint8Array(W*H*D);
const cell=(x,y,z)=>Math.round(x/pitch)+135+W*(Math.round(y/pitch)+63+H*(Math.round(z/pitch)+62));
const v=new T.Vector3();
function plot(o,n){
 o.traverse(m=>{
   if(!m.isMesh||m.material.transparent)return;
   const attr=m.geometry.attributes.position,b=m.matrixWorld;
   for(let i=0;i<attr.count;i++){
     v.fromBufferAttribute(attr,i).applyMatrix4(b);
     field[cell(v.x,v.y,v.z)]=n
   }
 })
}
function draw(t){
 s.view.time=t;s.draw(t,.04,t);root.updateMatrixWorld()
}
draw(0);
plot(root.getObjectByName('Reef'),1);
s.tap(.5,.5);
for(let t=0;t<15;t+=.17){
 draw(t);
 s.water.weeds.forEach((o,i)=>plot(o,i+2));
 plot(root.getObjectByName('Valve'),8);
 plot(root.getObjectByName('Pearl'),9);
 plot(root.getObjectByName('Hermit'),10)
}
// The hand can bend kelp beyond the idle swaying range.
if(process.argv.some(q=>q.startsWith('--poses='))){
 // Sweep the whole hand-opened pearl display.
 for(let j=0;j<=40;j++){
   const s=j/40;
   root.getObjectByName('Valve').rotation.x=-.395-.839*s;
   root.getObjectByName('Pearl').position.set(0,.041+.241*s,.374+.062*s);
   root.updateMatrixWorld();
   plot(root.getObjectByName('Valve'),8);
   plot(root.getObjectByName('Pearl'),9)
 }
 for(let j=-17;j<=17;j++){
   for(const w of s.water.weeds)w.rotation.z=.00855*j;
   root.updateMatrixWorld();
   s.water.weeds.forEach((o,i)=>plot(o,i+2))
 }
}
const probes=F.map(({g})=>{
 const out=[];
 g.traverse(m=>{
   if(!m.isMesh)return;
   const pos=m.geometry.attributes.position,cells=new Set(),a=[];
   for(let i=0;i<pos.count;i++){
     v.fromBufferAttribute(pos,i);
     const n=cell(v.x,v.y,v.z);
     if(cells.has(n))continue;
     cells.add(n);a.push(v.x,v.y,v.z)
   }
   out.push([m,new Float32Array(a)])
 });
 return out
});
let frames=0;
const hits={},pairs={},outOfBounds={};
const inverse=F.map(()=>new T.Matrix4());
const parents=['Reef',...s.water.weeds.map(o=>o.name),'Valve','Pearl','Hermit'];
const peaks={};
const file=process.argv.find(x=>x.startsWith('--poses='));
const poses=file&&fs.readFileSync(file.slice(8));
let cursor=0;
function read(){const x=poses.readFloatBE(cursor);cursor+=4;return x}
function sampleNative(){
 for(const f of F){
   f.g.position.set(read(),read(),read());
   f.g.rotation.set(0,read(),read(),'YXZ');
   f.caudal.rotation.y=read();
   const wave=read();
   f.jaw.rotation.z=-read();
   for(const {side,hand} of f.hands){
     hand.rotation.y=side*(.17453+Math.sin(wave*.731+.442*side)*.22689);
     hand.rotation.z=.10472*Math.cos(wave*.74)
   }
 }
 root.updateMatrixWorld()
}
function frame(t,action){
 if(poses)sampleNative();
 else draw(t);
 frames++;
 F.forEach(({g},i)=>inverse[i].copy(g.matrixWorld).invert());
 for(let i=0;i<F.length;i++){
  const probe={},key=i+action;
  const position=F[i].g.position;
  const near=F.flatMap(({g},j)=>j!==i&&position.distanceToSquared(g.position)<1.56?[j]:[]);
  for(const [m,a] of probes[i]){
   for(let k=0;k<a.length;k+=3){
    v.fromArray(a,k).applyMatrix4(m.matrixWorld);
    const {x,y,z}=v;
    if(Math.abs(x)>4.42||y>2.028||y< -1.83||Math.abs(z)>1.962)outOfBounds[key]=(outOfBounds[key]||0)+1;
    const obstacle=field[cell(x,y,z)];
    if(obstacle){
      const name=key+'_'+parents[obstacle-1];
      const p=probe[name]??(probe[name]={n:0,x,y,z,t});p.n++;
    }
    for(const j of near){
      v.set(x,y,z).applyMatrix4(inverse[j]);
      const dx=(v.x-.111)/.329,dy=v.y/[.208,.279,.232,.116,.228][j],dz=v.z/[.102,.079,.105,.061,.104][j];
      const energy=dx*dx+dy*dy+dz*dz;
      if(energy<1){
       const name=key+'_'+j;
       const h=pairs[name]??(pairs[name]={n:0,energy:1});
       if(energy<h.energy){h.energy=energy;h.t=t}
       h.n++;
      }
    }
   }
  }
  for(const [name,p] of Object.entries(probe)){
    if(!peaks[name]||peaks[name].n<p.n)peaks[name]=p;
    hits[name]=(hits[name]||0)+1
  }
 }
}
const thorough=process.argv.includes('--long');
if(poses){
 assert(poses.length>0&&poses.length%(4*(1+8*5))===0,'Expected five native fish per record');
 while(cursor<poses.length)frame(read(),'touch')
}else{
for(let j=0;j<(thorough?5420:1540);j++)frame(20+j*.078,'idle');
for(let j=0;j<(thorough?260:21);j++){
 const t=thorough?510+j*7.193:150+j*8.17;s.view.time=t;s.tap(.5,.5);
 for(let k=0;k<89;k++)frame(t+.076*k,'feed')
}
// Repeat a feeding gesture while turning. Releasing more food must not
// reset any swimmer to its idle pose or reverse a running turn.
let jump=0,turn=0;
const last=F.map(()=>new T.Vector3()),rot=F.map(()=>new T.Quaternion());
for(let i=0;i<=650;i++){
 const t=(thorough?2490:407)+i/25;
 s.view.time=t;
 if(i%17===0||i%23===10)s.tap(.54,.5);
 frame(t,'rapid');
 F.forEach(({g},j)=>{
   if(i){
     jump=Math.max(jump,last[j].distanceTo(g.position));
     turn=Math.max(turn,rot[j].angleTo(g.quaternion));
   }
   last[j].copy(g.position);rot[j].copy(g.quaternion)
 })
}
console.log('Most travel per frame',jump,turn);
assert(jump<.214&&turn<.249,'Feeding broke continuity');
}
const show=o=>JSON.stringify(o,(k,v)=>v?.toFixed?+v.toFixed(3):v);
console.log(frames,probes.map(a=>a.reduce((t,[_,b])=>t+b.length/3,0)));
console.log('Walls',show(outOfBounds));
console.log('Reef',show(hits));
console.log('Max contacts',show(peaks));
console.log('Bodies',show(pairs));
assert.deepEqual(outOfBounds,{},'A fish has passed a glass pane');
assert.deepEqual(hits,{},'A fish grazes the reef');
assert.deepEqual(pairs,{},'Two swimmers intersect');
