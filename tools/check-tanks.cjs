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
// Evaluate the deformed mesh, including the wide caudal fan, instead of
// extrapolating from an undeformed rigid tail. Track the integrated length
// as well as the silhouette so a turn cannot visibly stretch the scales.
let lengthError=0,meshes=0;
function contour(i){
  const right=.216,left=-.645;
  let prev=f.skin(right),arc=0;
  for(let j=1;j<=32;j++){
    const x=right+(left-right)*j/32;
    const [px,z]=f.skin(x);
    arc+=Math.hypot(px-prev[0],z-prev[1]);
    prev=[px,z];
    for(const side of [-1,1])project(px,side*(x<-.588?.089:.104),z)
  }
  lengthError=Math.max(lengthError,Math.abs(arc/(right-left)-1));
  if(i%89)return;
  const world=new T.Matrix4().copy(g.matrixWorld).invert();
  const m=new T.Matrix4(),point=new T.Vector3();
  g.traverseVisible(o=>{
    if(!o.isMesh)return;
    const pos=o.geometry.attributes.position;
    m.multiplyMatrices(world,o.matrixWorld);
    for(let j=0;j<pos.count;j++){
      point.fromBufferAttribute(pos,j).applyMatrix4(m);
      if(o.userData.gpuTag===14){
        const [x,z]=f.skin(point.x,point.z);
        project(x,point.y,z)
      }else project(point.x,point.y,point.z)
    }
    meshes++
  })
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
    }
    contour(i);
    if(last){
      delta=Math.max(delta,g.position.distanceTo(last));
      jerk=Math.max(jerk,g.quaternion.angleTo(q))
    }
    q.copy(g.quaternion);last=g.position.clone();
    frames++
  }
}
console.log({frames,horiz,vert,maxJump:delta,maxTurn:jerk,lengthError,meshes,worst:problem});
assert(horiz<.961&&vert<.955,'Framing');
assert(delta<.206&&jerk<.37,'Continuity');
assert(lengthError<.006&&meshes>=1500,'Spine stability');

// A moving mouth must actually reach every grain, even at the two
// edges of a tilted panel. A stationary camera test would miss this.
let grains=0,miss=0;
for(const xpos of [.04,.5,.96]){
  const runner=studio(T,110,false,{close:true,slow:xpos===.5});
  runner.view.aspect=runner.camera.aspect=1.77;
  runner.view.yaw=(xpos-.5)*.93;
  runner.view.time=9;runner.draw(9,0,9);runner.tap(xpos,.21);
  const f=runner.water.fish[0],head=f.g;
  for(let i=0;i<9;i++){
    const t=9+2.157+2*Math.PI/9.73*Math.floor(i/3)+(i%3-1)*.046;
    while(runner.view.time<t-.04){
      const a=runner.view.time+=.04;runner.draw(a,.04,a)
    }
    const dt=t-runner.view.time;runner.view.time=t;runner.draw(t,dt,t);
    runner.root.updateMatrixWorld();
    const pellet=runner.water.crumbs[i];
    const centre=pellet.position.clone().applyMatrix4(head.matrixWorld.clone().invert());
    const upper=new T.Vector3(.496,.07,0);
    const lower=new T.Vector3(.497,.065,0).sub(f.jaw.position).applyQuaternion(f.jaw.quaternion).add(f.jaw.position);
    assert(pellet.visible&&centre.y<upper.y&&centre.y>lower.y&&f.jaw.rotation.z<-.211);
    const err=centre.distanceTo(upper.lerp(lower,.5));
    assert(err<.004);
    miss=Math.max(miss,err);grains++
  }
  runner.view.time=14;runner.draw(14,.04,14);
  assert(runner.water.crumbs.every(o=>!o.visible));
}
console.log('Swallowed',grains,'worst offset',miss);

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

// Vary the population, feeding side and camera together. Compute each
// grain's position relative to the live fish, including mid-turn poses.
const biteTimes=[3.314,2.889,2.441,4.182,3.751,2.081,2.669,3.515,4.354];
let eaten=0;
for(const [group,count] of [[mini,5],...[3,4,5,6,7,8,9].map(k=>[tank,k])]){
 group.state.count=count;
 for(const where of [.095,.47,.872]){
   const start=150+eaten;
   group.view.yaw=where-.5;
   group.view.time=start;
   group.draw(start,.04,start);
   group.tap(where,.55);
   const beats=group.water.crumbs.map((p,i)=>({p,i,time:biteTimes[i%count]+Math.floor(i/count)*.673}));
   for(const {p,i,time} of beats.sort((a,b)=>a.time-b.time)){
     const now=start+time;
     group.view.time=now;
     group.draw(now,.04,now);
     const {g,jaw,tipY}=group.water.fish[i%count];
     assert(jaw.rotation.z<-.292&&p.visible,'Missed a feeding beat');
     const mouth=new T.Vector3(.503,tipY+.026*jaw.rotation.z,0);
     const target=g.worldToLocal(p.getWorldPosition(new T.Vector3()));
     assert(target.distanceTo(mouth)<.002,[count,where,i,time,target.toArray(),mouth.toArray()].join(' '));
     eaten++
   }
 }
}
console.log(eaten,'grains reached open mouths');
