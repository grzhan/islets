// Deterministic guards for miniature motion. No browser or network needed.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const dir=path.resolve(__dirname,'../app/src/main');
const read=f=>fs.readFileSync(path.join(dir,f),'utf8');
const js=read('assets/scenes/orbit.js'),native=read('java/dev/goldpulse/MiniMotion.kt');
const T=new Function(read('assets/scenes/three.min.js')+';return THREE')();
const create=new Function(read('assets/scenes/kit.js')+'\n'+js+'\nreturn studio;')();
const match=(str,re)=>{const m=str.match(re);assert(m,re.toString());return m[1].split(',').map(x=>Number(x.replace(/f$/,'')))};
const vals={};
for(const [name,key] of Object.entries({distance:'ORBIT_RADIUS',radii:'BALL_RADIUS',closeup:'CLOSE_UP',
   start:'ORBIT_START',speed:'ORBIT_SPEED',spinRate:'SPIN_RATE',lon:'LONGITUDE',currents:'CLOUD_DRIFT',flat:'POLAR_SCALE',obliquity:'OBLIQUITY'})){
 const left=match(js,new RegExp('const '+name+'=\\[([^\\]]+)\\]'));
 const right=match(native,new RegExp('val '+key+'=floatArrayOf\\(([^)]+)\\)'));
 assert.deepEqual(left,right,name);vals[name]=left
}
const coord=new T.Vector3(),origin=new T.Vector3();
function radius(o,pivot=origin){
 let max=0;
 o.traverseVisible(m=>{
   if(!m.isMesh)return;
   const p=m.geometry.attributes.position;
   for(let i=0;i<p.count;i++){
     coord.fromBufferAttribute(p,i).applyMatrix4(m.matrixWorld);
     max=Math.max(max,coord.distanceTo(pivot))
   }
 });
 return max
}
const lunarHeight=fs.readFileSync(path.join(dir,'assets/scenes/luna.bin'));
const earthHeight=fs.readFileSync(path.join(__dirname,'planet-maps/height.bin'));
const terrain=Object.fromEntries(['mercury','mars','ring'].map(n=>[n,fs.readFileSync(path.join(__dirname,'planet-maps',n+'.bin'))]));
const s=create(T,116,true,{lunarHeight,earthHeight,terrain}),e=create(T,114,true,{lunarHeight,earthHeight});
const get=(s,id)=>{const n=s.root.getObjectByName(id);assert(n,id);return n};
const find=id=>get(s,id);
const pose=(s,t,options)=>{Object.assign(s.state,options);s.draw(t);s.root.updateMatrixWorld(true)};
const array=Array.from({length:8},(_,i)=>i);
pose(s,0,{});
let last=.626,minimum=Infinity;
for(const i of array){
 const obj=find('Planet'+i);
 const rr=radius(obj,obj.getWorldPosition(new T.Vector3()));
 const d=vals.distance[i];
 const gap=d-rr-last;
 assert(gap>.006,'Orbit '+i+' gap '+gap);
 minimum=Math.min(gap,minimum);
 last=d+rr;
 if(i===3)assert(last<2.135,'Mars and belt');
 if(i===4)assert(d-rr>2.365,'Jupiter and belt')
}
assert(last<5.86);
let tests=0,maxFocus=0;
for(const tilt of [false,true])for(const focus of [true,false,true,false]){
 for(let planet=0;planet<=8;planet++)for(const t of [0,2.157,129.89,86400]){
   pose(s,t,{tilt,focus,planet});
   assert.equal(find('SolarCrown').visible,!focus||!planet);
   assert.equal(find('OrbitLines').visible,!focus);
   assert.equal(find('SolarDisc').visible,!focus);
   assert.equal(find('SolarFine').visible,focus&&!planet);
   assert.equal(find('Cassini').visible,!focus);
   assert.equal(find('UranusGuide').visible,!focus);
   assert.equal(find('SaturnRings').visible,focus&&planet===6);
   assert.equal(array.filter(i=>find('Mark'+i).visible).length,Number(!focus&&planet!==0));
   for(const i of array){
     const active=i+1===planet;
     assert.equal(find('Plane'+i).visible,!focus||active);
     assert.equal(find('Disc'+i).visible,!focus);
     assert.equal(find('Trail'+i).visible,!focus);
     if(i>=4)assert.equal(find('Family'+i).visible,focus&&active);
     assert.equal(find('Detail'+i).visible,focus&&active);
     const p=find('Planet'+i),v=p.getWorldPosition(coord);
     if(!focus){
       const peak=new T.Vector3(1,0,0).transformDirection(find('Shadow'+i+'Rise').matrixWorld);
       assert(peak.dot(v.clone().normalize())<-.99999,'Shadow orientation '+i)
     }
     assert.ok(Math.abs(v.length()-(focus?0:vals.distance[i]))<1e-6);
     if(focus&&active)assert(Math.abs(p.scale.x*vals.radii[i]-vals.closeup[i])<1e-6)
   }
   if(focus){
     // Fit the active photosphere and every loop. Exclude the soft halo.
     const r=planet===0?Math.max(radius(find('Photosphere')),...array.map(i=>radius(find('Prominence'+i)))):radius(s.root);
     assert(r<4.32,planet+' zoom radius '+r);
     maxFocus=Math.max(maxFocus,r)
   }
   tests++
 }
}
for(const light of [0,1,2])for(const moon of [true,false])for(const clouds of [true,false]){
 pose(e,65.17,{light,moon,clouds});
 for(const list of [['Terra','FullDay','NightLights'],['CloudLayer','DayVapor','NightVapor']]){
   list.forEach((name,i)=>assert.equal(get(e,name).visible,i===light))
 }
 assert.equal(get(e,'Clouds').visible,clouds);
 assert.equal(get(e,'MoonPath').visible,moon);
 assert.equal(get(e,'LunarOrbit').visible,moon);
 assert(radius(e.root)<1.965);
 tests++
}
console.log(tests+' poses, minimum orbital clearance '+minimum.toFixed(4)+', largest focused body system radius '+maxFocus.toFixed(4));
// The two indicators, terminator and near side use different frames.
// Exercise the 360-degree seam, burst taps and the frozen pose too.
const ePart=name=>get(e,name),unit=(x,y,z)=>new T.Vector3(x,y,z);
const direction=(part,v)=>v.transformDirection(ePart(part).matrixWorld);
const groundVec=v=>v.setY(0).normalize();
let clearance=Infinity,drift=0,lastAngle=0;
const phaseTap=new Set([17,72,73,76,79,92,95,111,120,130,133,414]);
for(let i=0;i<1200;i++){
 const t=i*.03391;
 if(phaseTap.has(i))e.tap();
 pose(e,t,{light:i%3,clouds:true,moon:true});
 const moon=ePart('MoonBall').getWorldPosition(unit(0,0,0));
 const sunlight=direction('Globe',unit(Math.cos(.305)*Math.cos(.192),Math.sin(.192),-Math.sin(.305)*Math.cos(.192)));
 const shadow=direction('LunaRise',unit(1,0,0));
 // Verify matching sunlight and that longitude zero faces the Earth.
 assert(shadow.distanceTo(sunlight)<1e-6);
 assert(direction('Luna',unit(1,0,0)).dot(moon.clone().normalize())<-.99999);
 assert(direction('SunHand',unit(0,0,1)).distanceTo(groundVec(sunlight))<1e-6);
 assert(direction('MoonHand',unit(0,0,1)).distanceTo(groundVec(moon.clone()))<1e-6);
 if(i%29===0)ePart('MoonPath').traverse(o=>{
   if(!o.isMesh)return;
   const pts=o.geometry.attributes.position;
   for(let j=0;j<pts.count;j++){
     coord.fromBufferAttribute(pts,j).applyMatrix4(o.matrixWorld);
     clearance=Math.min(clearance,coord.distanceTo(moon)-.2126)
   }
 });
 const angle=ePart('Globe').rotation.y;
 if(i){
   const move=Math.atan2(Math.sin(angle-lastAngle),Math.cos(angle-lastAngle));
   assert(move>=0 && move<.46,'Discontinuous globe bearing at '+i);
   drift=Math.max(drift,move)
 }
 lastAngle=angle;
}
assert(clearance>.33);
pose(e,54,{frozen:true,angle:315});
e.tap();pose(e,54,{moon:false});
assert(!ePart('MoonHand').visible);
assert(Math.abs(ePart('Globe').rotation.y-(150+54*3.163)*Math.PI/180)<1e-6);
const heights=ePart('FullDay').geometry.attributes.position;
let peak=0;
for(let j=0;j<heights.count;j++)peak=Math.max(peak,coord.fromBufferAttribute(heights,j).length());
assert(peak>1.257 && peak<1.262,'Relief must fit under the cloud shell');
// The plane moves in the empty shell above the clouds and inside
// the lunar orbit. Touching the transparent halo is harmless. Sweep
// altitude, heading, bank and propeller phase using the actual meshes.
{
 const {plane,bank,rotor,scarf}=e.airPost,pilot=ePart('Pilot');
 const r=Math.PI/180,moon=ePart('MoonBall');
 pose(e,57,{moon:true,light:0,clouds:true});
 const cloud=radius(ePart('CloudLayer'));
 const center=moon.getWorldPosition(new T.Vector3());
 const lunarLimit=center.length()-radius(moon,center);
 let near=Infinity,far=0;
 assert(cloud>1.262&&lunarLimit<1.54);
 for(let i=0;i<=192;i++){
   const f=i/192,wave=Math.sin(2*Math.PI*f);
   const lift=Math.pow(Math.max(0,Math.sin(Math.PI*f)),.663);
   plane.position.y=1.351+.028*lift;
   bank.rotation.x=r*4.9*lift*wave;
   rotor.rotation.x=i*3.717;
   pilot.rotation.set(.107*Math.sin(.51*i),-1.81*bank.rotation.x,.065*Math.cos(.714*i));
   scarf.rotation.set(0,.105*Math.sin(1.53*i),.14*Math.sin(2.72*i));
   for(const dir of [1,-1,0]){
     plane.rotation.set(0,dir===1?0:dir===-1?Math.PI:i*2.513,r*(9.84*(1-lift)+(dir===-1?-2:2)*wave),'YXZ');
     plane.updateWorldMatrix(true,true);
     plane.traverse(m=>{
       if(!m.isMesh)return;
       const vertex=m.geometry.attributes.position;
       for(let k=0;k<vertex.count;k++){
         const d=coord.fromBufferAttribute(vertex,k).applyMatrix4(m.matrixWorld).length();
         near=Math.min(near,d);far=Math.max(far,d)
       }
     })
   }
 }
 assert(near>cloud && far<lunarLimit,'Biplane must clear the clouds and Moon');
 console.log('579 biplane poses, cloud gap',(near-cloud).toFixed(5),'lunar gap',(lunarLimit-far).toFixed(5))
}
const materials=new Set();
e.root.traverse(o=>{
 if(!o.isMesh)return;
 for(const tile of [o.material.specularMap,o.material.map]){
   if(!tile||materials.has(tile))continue;
   materials.add(tile);
   tile.addEventListener('dispose',()=>materials.delete(tile))
 }
});
assert(materials.size>=10);
e.release();
assert.equal(materials.size,0);
console.log('1200 Earth poses, minimum lunar gap',clearance.toFixed(4),'largest turn',drift.toFixed(4),'highest land radius',peak.toFixed(4));
// Full-size shadows follow the illuminating ray, including through
// superior conjunction and the transition to several transits at once.
const part=id=>find(id);
const seen=[0,0,0,0];
let conjunctions=0,maxOffset=0;
for(let n=0;n<1680;n++){
 pose(s,n*.12891,{focus:true,planet:5,tilt:n%2===1});
 const home=part('Axis4'),pole=part('Shadow4Rise');
 const key=new T.Vector3(1,0,0).transformDirection(pole.matrixWorld);
 let count=0;
 for(let j=0;j<4;j++){
   const moon=part('Galilean'+j);
   const centre=moon.localToWorld(new T.Vector3((1.203+.206*j)*vals.radii[4],0,0));
   const local=home.worldToLocal(centre.clone()).divideScalar(vals.radii[4]);
   local.y/=vals.flat[4];
   const direction=key.clone().transformDirection(home.matrixWorld.clone().invert());
   direction.y/=vals.flat[4];direction.normalize();
   const impact=local.clone().cross(direction).lengthSq();
   const passes=impact<.986 && local.dot(direction)>0;
   assert.equal(part('Transit'+j).visible,passes);
   if(!passes)continue;
   const cap=part('TransitRoll'+j),point=cap.getWorldPosition(new T.Vector3());
   // Account for the small depth bias of the cap above the cloud tops.
   point.multiplyScalar(1/1.0037);
   const shadow=centre.sub(point);
   assert(shadow.dot(key)>0);
   const off=shadow.cross(key).length();
   maxOffset=Math.max(maxOffset,off);
   assert(off<1e-5);
   assert(cap.scale.x>0&&cap.scale.y>=cap.scale.z&&cap.scale.y<1.71);
   count++;seen[j]++
 }
 if(count>=2)conjunctions++
}
assert(seen.every(n=>n>60)&&conjunctions>0);
console.log('1680 Jupiter poses. Shadow counts',seen,'multiple transits',conjunctions,'projection residual',maxOffset.toExponential(3));

let near=Infinity,edge=0,edgeCase,steps=0;
for(let k=0;k<96;k++){
 const tilt=k%2===0;
 const aspect=[.47,.667,1,1.32,1.708,2.5,3.18][k%7];
 const yaw=Math.PI*2*k/17,pitch=-1.04+1.69*((k*37%89)/88);
 s.camera.aspect=s.view.aspect=aspect;
 s.view.yaw=yaw;s.view.pitch=pitch;
 pose(s,k*2.1637,{focus:false,planet:k%9,tilt});
 s.camera.updateMatrixWorld(true);
 const pv=new T.Matrix4().multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse);
 const prod=new T.Matrix4(),v=new T.Vector3();
 s.root.traverseVisible(o=>{
   if(!o.isMesh)return;
   const pts=o.geometry.attributes.position;
   prod.multiplyMatrices(pv,o.matrixWorld);
   for(let i=0;i<pts.count;i+=5){
     v.fromBufferAttribute(pts,i).applyMatrix4(prod);
     const m=Math.max(Math.abs(v.x),Math.abs(v.y));
     if(m>edge){edge=m;edgeCase={tilt,aspect,yaw,pitch}}
     assert(Number.isFinite(m));steps++
   }
 });
 for(const i of array){
   const anchor=part('Planet'+i).getWorldPosition(v);
   if(i===2){
     const light=new T.Vector3(1,0,0).transformDirection(part('CompanionRise').matrixWorld);
     assert(light.dot(anchor.clone().normalize())<-.99999)
   }
   if(k>=2)continue;
   const r=radius(part('Planet'+i),anchor);
   for(const family of ['Trail','Mark']){
     part(family+i).traverse(o=>{
       if(!o.isMesh)return;
       const pts=o.geometry.attributes.position;
       for(let j=0;j<pts.count;j++){
         coord.fromBufferAttribute(pts,j).applyMatrix4(o.matrixWorld);
         near=Math.min(near,coord.distanceTo(anchor)-r)
       }
     })
   }
 }
}
assert(near>.004,'Orbit guide clearance '+near);
assert(edge<.946,JSON.stringify({edge,edgeCase}));
console.log('96 camera poses. Samples',steps,'largest screen extent',edge.toFixed(5),'guide clearance',near.toFixed(5));
