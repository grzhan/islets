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
const s=create(T,116,true,{}),e=create(T,114,true,{});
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
