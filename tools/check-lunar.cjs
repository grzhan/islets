// Run with no arguments for the offline regression. For year-long checks
// pass an hourly LunarSeries.java output and NASA's corresponding JSON, e.g.
// node tools/check-lunar.cjs hourly.jsonl mooninfo_2026.json
// https://science.nasa.gov/specials/apps/dial-a-moon/jsons/years/mooninfo_2026.json
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const here=path.join(__dirname,'../app/src/main/assets/scenes');
const read=f=>fs.readFileSync(path.join(here,f),'utf8');
const T=new Function(read('three.min.js')+';return THREE')();
const config={map:['surface','slopes'],terrain:fs.readFileSync(path.join(here,'luna.bin')).toString('base64')};
class Placeholder{async decode(){}}
const create=new Function('Image','window',read('kit.js')+'\n'+read('sky.js')+'\nreturn studio;')(Placeholder,{CONFIG:config});
const s=create(T,36,false,{});
const {cos,sin,atan2,asin,PI,hypot,abs,max}=Math;
const deg=180/PI;
const vec=(...args)=>new T.Vector3(...args);
const delta=(a,b)=>abs(((a-b+900)%360)-180);

function pose(row){
 const [libLon,libLat,axis,sunX,sunY,sunZ,distance,apparent,eclipseEast,eclipseUp,solarParallax]=row;
 Object.assign(s.state,{libLon,libLat,axis,sunX,sunY,sunZ,distance,apparent,eclipseEast,eclipseUp,solarParallax});
 s.draw();
 const q=s.sphere.quaternion;
 const b=vec(cos(libLon)*cos(libLat),sin(libLat),-sin(libLon)*cos(libLat)).applyQuaternion(q);
 assert(b.distanceTo(vec(0,0,1))<1e-8);
 assert(abs(s.north.length()-1)<1e-8);
 assert(abs(s.sun.length()-1)<1e-8);
 assert(abs(s.scale()-apparent)<1e-9);
 const light=s.sun.clone().applyQuaternion(q.clone().invert());
 return [libLon*deg,libLat*deg,deg*atan2(-s.north.x,s.north.y),
     deg*atan2(-light.z,light.x),deg*asin(light.y),50*(1+s.sun.z),distance,apparent*.518*3600]
}

const pathOfShadow=JSON.parse(fs.readFileSync(path.join(__dirname,'showcase/eclipse.json'),'utf8'));
const {frames,peak,minutes,total,partial}=pathOfShadow;
assert(abs(peak-Date.parse('2026-03-03T11:34Z'))<120000);
assert(total>28&&total<31&&partial>102&&partial<106);
assert(frames.length===65&&minutes>166);
for(const [i,row] of frames.entries()){
 pose(row);
 const rate=abs(i-32)/32*minutes;
 const {x,y,z,w}=s.cone;
 assert(w>0);
 // Project the Earth onto the plane through the lunar centre. Contact
 // times should match the passage of the limbs through the umbra.
 const axis=z*hypot(x,y);
 const k=z*w*Math.sqrt(1-x*x-y*y);
 const radius=3.717624*(1+k)-400.425924*k;
 if(abs(rate-total)>2)assert.equal(axis<radius-1,rate<total);
 if(abs(rate-partial)>2)assert.equal(axis<radius+1,rate<partial);
 if(i===0||i===64)assert.equal(s.darkness.value,0);
 if(i===32)assert.equal(s.darkness.value,1);
 for(const aspect of [1,218/216,452/286]){
   s.view.aspect=s.camera.aspect=aspect;
   s.draw();s.camera.updateMatrixWorld(true);
   const point=vec(.256,-.317,.83);
   const ndc=point.clone().project(s.camera);
   s.tap((ndc.x+1)/2,(1-ndc.y)/2);s.draw();
   const centred=point.clone().project(s.camera);
   assert(hypot(centred.x,centred.y)<1e-7);
   const original=s.sphere.quaternion.clone();
   s.drag(.711,-.475);s.draw();
   assert(original.angleTo(s.sphere.quaternion)>.41);
   s.reset();s.draw();
   assert(original.angleTo(s.sphere.quaternion)<1e-6&&s.pan.lengthSq()===0&&s.view.zoom===1)
 }
}
console.log('65 eclipse frames, 195 lunar tap, drag and reset checks');
if(process.argv.length>2){
 const rows=fs.readFileSync(process.argv[2],'utf8').trim().split(/\r?\n/).map(n=>JSON.parse(n));
 const ref=JSON.parse(fs.readFileSync(process.argv[3],'utf8'));
 assert.equal(rows.length,ref.length);
 assert(rows.length>=8760);
 const worst=new Array(8).fill(0);
 for(const [i,row] of rows.entries()){
   const est=pose(row),r=ref[i];
   const truth=[r.subearth.lon,r.subearth.lat,r.posangle,r.subsolar.lon,r.subsolar.lat,r.phase,r.distance,r.diameter];
   for(let j=0;j<8;j++)worst[j]=max(worst[j],j<5?delta(est[j],truth[j]):abs(est[j]-truth[j]))
 }
 console.log(rows.length,'hourly poses. Max angular errors (deg), phase (pp), range (km), diameter (arcsec)',worst.map(v=>+v.toFixed(6)));
 for(const [j,limit] of [.012,.012,.012,.014,.014,.021,91,.66].entries())assert(worst[j]<limit)
}
s.release();
