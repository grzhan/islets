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
   start:'ORBIT_START',speed:'ORBIT_SPEED',spinRate:'SPIN_RATE',lon:'LONGITUDE'})){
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
const s=create(T,116,true,{lunarHeight,earthHeight}),e=create(T,114,true,{lunarHeight,earthHeight});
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
   assert.equal(array.filter(i=>find('Mark'+i).visible).length,Number(!focus&&planet!==0));
   for(const i of array){
     const active=i+1===planet;
     assert.equal(find('Plane'+i).visible,!focus||active);
     const p=find('Planet'+i),v=p.getWorldPosition(coord);
     assert.ok(Math.abs(v.length()-(focus?0:vals.distance[i]))<1e-6);
     if(focus&&active)assert(Math.abs(p.scale.x*vals.radii[i]-vals.closeup[i])<1e-6)
   }
   if(focus){
     // Ignore only the very soft outer solar aura (alpha below one percent).
     const r=planet===0?.633*6.3:radius(s.root);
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
