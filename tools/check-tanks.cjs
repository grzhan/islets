// Sweep a full swimming circuit at both panel aspect ratios, tilted views
// and all three feeding positions. Checks the rig and projection without a GPU.
'use strict';
const fs=require('node:fs'),assert=require('node:assert/strict'),path=require('node:path');
const src=n=>fs.readFileSync(path.resolve(__dirname,'../app/src/main/assets/scenes',n+'.js'),'utf8');
const T=Function(src('three.min')+';return THREE')();
const studio=Function(src('kit')+'\n'+src('water')+';return studio')();
const s=studio(T,110,false,{close:true}),f=s.water.fish[0],g=f.g;
const p=new T.Vector3(),q=new T.Quaternion(),camera=new T.Matrix4();
let horiz=0,vert=0,jerk=0,delta=0,frames=0,last=null;
let problem='';
function project(x,y,z){
  p.set(x,y,z).applyMatrix4(camera);
  if(Math.abs(p.x)>horiz){horiz=Math.abs(p.x);problem=[frames,x,y,z,p.x,p.y].join(' ')}
  vert=Math.max(vert,Math.abs(p.y));
}
for(const aspect of [2,452/286])for(const close of [true,false])for(const angle of [-.61,0,.61]){
  s.view.aspect=s.camera.aspect=aspect;
  s.state.close=close;s.view.yaw=angle;s.view.pitch=angle*.3;
  last=null;
  for(let i=0;i<1600;i++){
    const t=frames/25;
    s.view.time=t;
    if(i===1010||i===1200||i===1412)s.tap(i===1010?.03:i===1200?.5:.97,.1);
    s.draw(t,.04,t);
    s.camera.updateMatrixWorld();s.root.updateMatrixWorld();
    camera.multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse).multiply(g.matrixWorld);
    for(const j of [-1,1]){
      const y=j*.092;
      project(.603,.092,j*.063);project(.49,.069,j*.013);
      project(.124,.103*j,.078);project(-.236,.12*j,.051);
      project(.298,y,.081*j);
      const r=f.caudal.rotation.y;
      project(f.tailJoint-.168*Math.cos(r),y,f.caudal.position.z+.168*Math.sin(r))
    }
    if(last){
      delta=Math.max(delta,g.position.distanceTo(last));
      jerk=Math.max(jerk,g.quaternion.angleTo(q))
    }
    q.copy(g.quaternion);last=g.position.clone();
    frames++
  }
}
console.log({frames,horiz,vert,maxJump:delta,maxTurn:jerk,worst:problem});
assert(horiz<.961&&vert<.955,'Framing');
assert(delta<.206&&jerk<.37,'Continuity');

const tank=studio(T,74,false,{count:9});
tank.camera.aspect=tank.view.aspect=2;
let occluded=0,furthest=0,total=0,tooClose=0,normal=0;
const track=tank.water.fish.map(()=>new T.Vector3());
for(let i=0;i<2600;i++){
 const t=i/25;
 tank.view.time=t;
 if(i===400||i===1111||i===2240)tank.tap(i===400?.11:i===1111?.5:.86,.5);
 const feeding=[400,1111,2240].some(j=>i>=j&&i-j<190);
 tank.draw(t,.04,t);
 tank.camera.updateMatrixWorld();
 const fish=tank.water.fish;
 for(const [n,f] of fish.entries()){
   if(i>0)furthest=Math.max(furthest,track[n].distanceTo(f.g.position));
   track[n].copy(f.g.position)
 }
 const coords=track.map(p=>p.clone().project(tank.camera));
 for(let a=0;a<coords.length;a++){
   if(feeding)continue;
   normal++;
   const c=coords[a];
   if(Math.abs(c.x)>.95||Math.abs(c.y)>.95)tooClose++;
   for(let b=0;b<a;b++){
     const d=coords[b];
     const r=Math.hypot(2*(d.x-c.x),d.y-c.y);
     if(r<.14)occluded++;total++;
   }
 }
}
console.log({occluded,total,furthest,tooClose,normal});
assert(occluded<.002*total,'Prolonged overlap');
assert(furthest<.36&&tooClose<normal*.004,'School motion');

const mini=studio(T,112,true,{});
mini.view.aspect=1.56;
const box=new T.Box3(),local=new T.Box3(),waterBox=new T.Box3();
for(let i=0;i<700;i++){
  const t=i/25;
  mini.view.time=t;
  if(i===201)mini.tap(.5,.6);
  mini.draw(t,.04,t);
  mini.root.updateMatrixWorld(true);
  for(const p of [...mini.water.weeds,...mini.water.fish.map(f=>f.g)]){
    box.makeEmpty();
    p.traverse(m=>{
      if(!m.isMesh)return;
      if(!m.geometry.boundingBox)m.geometry.computeBoundingBox();
      local.copy(m.geometry.boundingBox).applyMatrix4(m.matrixWorld);
      box.union(local)
    });
    waterBox.union(box)
  }
}
console.log('Inside the miniature',waterBox.min.toArray(),waterBox.max.toArray());
assert(waterBox.min.x> -4.45&&waterBox.max.x<4.45&&waterBox.min.z> -1.975&&waterBox.max.z<1.975&&waterBox.max.y<2.034);
