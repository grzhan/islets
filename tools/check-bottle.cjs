// Geometric checks for the weather glass and the glTF node topology used
// by the PICO controllers. Run with node tools/check-bottle.cjs.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const dir=path.resolve(__dirname,'../app/src/main/assets');
const read=n=>fs.readFileSync(path.join(dir,'scenes',n+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const make=new Function(read('kit')+'\n'+read('cloud')+'\nreturn studio;')();
const scene=make(T,115,true,{weather:3,night:false,thunder:true});
const find=name=>{const o=scene.root.getObjectByName(name);assert(o,name);return o};
const {inside,water,shore}=scene.survey;
const model=fs.readFileSync(path.join(process.env.ISLETS_DEST||path.join(dir,'models'),'115_0.glb'));
const gltf=JSON.parse(model.toString('utf8',20,20+model.readUInt32LE(12)));
function node(name){const o=gltf.nodes.find(n=>n.name===name);assert(o,name);return o}
function mesh(name){return gltf.meshes[node(name).mesh].primitives}
for(const [day,night] of [['Headland','MoonBay'],['Snowcap','MoonIce'],['LitPuff','MoonPuff'],
 ['LitAnvil','MoonAnvil'],['Sloop','MoonSloop'],['Main','MoonMain'],['Jib','MoonJib']]){
 const p=mesh(day),q=mesh(night);
 assert.equal(p.length,q.length);
 const parent=name=>gltf.nodes.find(n=>n.children?.includes(gltf.nodes.indexOf(node(name))));
 assert(parent(day)&&parent(day)===parent(night));
 for(let i=0;i<p.length;i++){
   assert.deepEqual(p[i].attributes,q[i].attributes);
   assert.equal(p[i].indices,q[i].indices);
   const tex=a=>gltf.materials[a.material].pbrMetallicRoughness.baseColorTexture.index;
   assert.notEqual(tex(p[i]),tex(q[i]))
 }
}
scene.root.traverse(m=>{if(m.name)node(m.name)});
const pt=new T.Vector3(),worst={},samples={},clearance=[];
function pose(t){
 scene.draw(t);scene.root.updateMatrixWorld(true)
}
function record(name,p,r=Math.hypot(p.x,p.z)){
 const gap=inside(p.y)+.019-r;
 assert(Number.isFinite(gap));
 samples[name]=(samples[name]||0)+1;
 if(!worst[name]||gap<worst[name].gap)worst[name]={gap,p:p.clone()}
}
function vertices(root,visit,step=1){
 root.updateWorldMatrix(true,true);
 root.traverse(m=>{
   if(!m.isMesh)return;
   const p=m.geometry.attributes.position;
   for(let i=0;i<p.count;i+=step)visit(pt.fromBufferAttribute(p,i).applyMatrix4(m.matrixWorld))
 })
}
for(let from=0;from<=360;from+=15){
 scene.state.wind={from,speed:12};
 pose(0);
 const axis=new T.Vector3(1,0,0).applyQuaternion(find('WeatherVane').quaternion);
 assert(Math.abs(axis.x-Math.sin(from*Math.PI/180))<1e-6);
 assert(Math.abs(axis.z+Math.cos(from*Math.PI/180))<1e-6)
}
delete scene.state.wind;
pose(.21);
for(const id of ['Headland','Snowcap','Night','Bolt'])vertices(find(id),p=>record(id,p));
const beam=find('Beacon');
vertices(beam,p=>record('Swept Beacon',p,Math.hypot(beam.position.x,beam.position.z)+
 Math.hypot(p.x-beam.position.x,p.z-beam.position.z)));
const sun=find('Sun');
sun.rotation.z=0;
const star=new T.Vector3();
vertices(sun,p=>{
 const r=Math.hypot(p.x-sun.position.x,p.y-sun.position.y);
 for(let i=0;i<=56;i++){
   const a=i*Math.PI/56;
   star.set(sun.position.x-r*Math.sin(a),sun.position.y+r*Math.cos(a),p.z);
   record('Swept Sun',star)
 }
});
// The upper shoulders have the smallest clearance. Include the full
// rectangular motion envelope, even though both extremes rarely coincide.
for(const w of [2,3,4]){
 scene.state.weather=w;pose(0);
 const cloud=find('Cloud');
 for(const d of [-1,1]){
   cloud.position.set((w===2?.273:0)+d*(w===2?.108:.257),(w===2?2.22:2.301)+.038,.119);
   vertices(find(w===3?'RainCloud':'FairCloud'),p=>record(w===3?'Thunderhead':'Puff',p))
 }
}
let low=10,high=-10;
for(let j=0;j<170;j++){
 scene.state.weather=j%2?4:3;
 pose(j*.27821);
 for(const name of ['Drops','Flurry','Wake','Crest0','Crest1','Crest2']){
   vertices(find(name),p=>record(name,p),j%11?7:1)
 }
 let bottom=10;
 vertices(find('Sloop'),p=>{
   record('sailing',p);
   bottom=Math.min(bottom,p.y-water(p.x,p.z))
 },j%11?4:1);
 low=Math.min(low,bottom);high=Math.max(high,bottom)
}
for(const [n,{gap,p}] of Object.entries(worst)){
 console.log(n,samples[n],gap.toFixed(5),p.toArray().map(x=>x.toFixed(3)).join(','));
 clearance.push(gap)
}
console.log('Submerged keel depth',(-high).toFixed(4),(-low).toFixed(4));
assert(high<-.018&&low>-.107);
assert(Math.min(...clearance)>.0005,'Water glass clearance');
scene.state.weather=3;
for(let i=0;i<8;i++){
 const rain=find('Rain'+i),splash=find('Splash'+i);
 const t=(7.74-.7548777*i-.0127*i*i)/(.864+.061*(i%5));
 pose(t-.0001);
 assert(rain.visible&&!splash.visible);
 assert(Math.abs(rain.position.x-splash.position.x)<.001&&Math.abs(rain.position.z-splash.position.z)<.001);
 assert(Math.abs(rain.position.y-water(rain.position.x,rain.position.z))<.017);
 assert(shore(splash.position.x,splash.position.z)<.57);
 pose(t+.034);
 assert(!rain.visible&&splash.visible&&splash.scale.x>.2)
}
for(let j=0;j<28;j++)for(const auto of [false,true]){
 scene.state.thunder=auto;
 pose(j*6.4+.224);
 assert.equal(find('Bolt').visible,auto);
 assert.equal(find('Sounding').visible,j%2===0);
 assert.equal(find('Breakwater').visible,j%2!==0);
 pose(j*6.4+.424);
 assert(!find('Bolt').visible)
}
console.log('PASS',Object.values(samples).reduce((a,b)=>a+b,0),'glass samples, 8 impact cycles and 56 lightning gates');

const guide=find('Guide'),glint=find('Glint');
let margin=2;
for(let step=0;step<120;step++)for(const h of [-.244,0,.239]){
 const bearing=step*Math.PI/60;
 const x=1.214*Math.sin(bearing),z=1.214*Math.cos(bearing);
 glint.position.set(x,1.641+h,z);glint.rotation.set(0,bearing,bearing*4,'YXZ');glint.scale.setScalar(1.066);
 const dx=x-.338,dz=z+.418,length=Math.hypot(dx,dz);
 guide.scale.x=Math.hypot(length,h);
 guide.rotation.set(0,Math.atan2(-dz,dx),Math.atan2(h,length),'YXZ');
 for(const group of [guide,glint]){
   vertices(group,p=>{margin=Math.min(margin,inside(p.y)-Math.hypot(p.x,p.z))},step%5?6:1)
 }
 assert(guide.localToWorld(pt.set(1,0,0)).distanceTo(glint.position)<1e-5)
}
console.log('Closest glass clearance along lighthouse beam',margin);
assert(margin>.0001,'Lighthouse beam crosses glass');

const file=process.argv.find(k=>k.startsWith('--poses='));
if(file){
 const data=fs.readFileSync(file.slice(8));
 let off=0,frames=0;
 const f=()=>{const v=data.readFloatBE(off);off+=4;assert(Number.isFinite(v));return v};
 const hull=find('Boat'),tiller=find('Rudder'),main=find('Main'),jib=find('Jib'),flag=find('Pennant'),wake=find('Wake');
 const meters={};
 function bound(name,value,p){
   if(!(name in meters)||meters[name].min>value)meters[name]={min:value,frames,x:p.x,y:p.y,z:p.z}
 }
 const q=new T.Matrix4();
 const probes=['Sloop','Rudder','Main','Jib','Pennant','Wake'].map(name=>{
   const g=find(name),pts=[],unique=new Set();
   g.updateWorldMatrix(true,true);q.copy(g.matrixWorld).invert();
   vertices(g,p=>{
     p.applyMatrix4(q);
     const k=[p.x,p.y,p.z].map(n=>Math.round(n*61)).join(',');
     if(unique.has(k))return;
     unique.add(k);pts.push(p.x,p.y,p.z)
   });
   return {g,pts:new Float32Array(pts)}
 });
 assert(data.length>0&&data.length%48===0);
 const center=new T.Vector3();
 while(off<data.length){
   const t=f();
   hull.position.set(f(),f(),f());
   hull.rotation.set(f(),f(),f(),'YXZ');
   tiller.rotation.y=f();main.rotation.y=f();jib.rotation.y=f();flag.rotation.y=f();
   wake.position.set(hull.position.x,.6,hull.position.z);
   wake.rotation.y=hull.rotation.y;
   wake.scale.setScalar(1+.074*Math.cos(2.16*t)+f()*.098);
   hull.updateWorldMatrix(true,true);wake.updateWorldMatrix(true,true);
   let deepest=1;
   for(const {g,pts} of probes){
     for(let i=0;i<pts.length;i+=3){
       pt.fromArray(pts,i).applyMatrix4(g.matrixWorld);
       const {x,y,z}=pt;
       if(x*x+z*z>.96)bound(g===wake?'foam':'glass',inside(y)-Math.sqrt(x*x+z*z),pt);
       if(g===wake)continue;
       if(y<.738){
         if(z<.481||x<.143)bound('shore',y-shore(x,z),pt);
         if(x<.141&&z>.31){
           const a=x+.088,b=z-.687;
           bound('pier',Math.max(Math.abs(.9711*a-.2387*b)-.13,Math.abs(.2387*a+.9711*b)-.259),pt)
         }
       }
       if(g.name==='Sloop' && y<deepest){deepest=y;center.copy(pt)}
     }
   }
   const draft=water(center.x,center.z)-deepest;
   bound('lightDraft',draft,center);
   bound('deepDraft',-draft,center);
   frames++
 }
 console.log('Production hull poses',frames,'points',probes.map(q=>q.pts.length/3));
 for(const [name,r] of Object.entries(meters))console.log(name,r.min.toFixed(5),r.frames,[r.x,r.y,r.z].map(k=>k.toFixed(4)).join(' '));
 for(const [name,r] of Object.entries(meters)){
   const minimum=name==='deepDraft'?-.123:name==='lightDraft'?.011:0;
   assert(r.min>minimum,name+' out of range')
 }
}
