// Exercise the same rig, events and camera states as the two WebViews.
'use strict';
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const read=n=>fs.readFileSync(path.resolve(__dirname,'../app/src/main/assets/scenes',n+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const make=new Function(['kit','landmarks','buddy','plant','island'].map(read).join('\n;\n')+';return studio')();
let frames=0;
function setup(id,state){
 const s=make(T,id,false,state);
 const get=name=>{
   const obj=s.root.getObjectByName(name);assert(obj,name);return obj
 };
 const sync=next=>{
   const prev={...s.state};
   Object.assign(s.state,next);s.sync(s.state,prev)
 };
 const draw=t=>{
   s.view.time=t;s.draw(t,.04,t);
   s.root.updateMatrixWorld(true);s.camera.updateMatrixWorld(true);
   s.root.traverseVisible(o=>assert(o.matrixWorld.elements.every(Number.isFinite),o.name));
   frames++
 };
 return {s,get,sync,draw}
}
for(let species=0;species<5;species++)for(let hat=0;hat<=4;hat++){
 const {s,get,sync,draw}=setup(82,{species,hat,side:-1,toy:1,pendant:1});
 const ball=get('YarnBall'),butterfly=get('PlayButterfly'),fruit=get('GoldenFruit');
 s.camera.aspect=s.view.aspect=213/180;
 draw(1);
 assert(ball.visible&&!butterfly.visible&&ball.position.x<0);
 sync({side:1,event:1,eventKind:4,skyStyle:2,lantern:true,stars:3});
 draw(1);
 assert(get('DewStar2').visible&&!get('DewStar3').visible);
 for(let i=0;i<64;i++){
   draw(1+i*.022);
   assert(Math.hypot(ball.position.x,ball.position.z)>1.41);
   assert(ball.position.y>.2);
   assert(get('WishLantern').visible&&get('Blossom0').visible)
 }
 assert(ball.position.x>0);
 for(let i=0;i<4;i++){
   sync({pendant:i+1});draw(3+i*.1);
   assert(get('TreePendant').visible&&get('Enamel'+i).visible);
   const center=get('Medallion').getWorldPosition(new T.Vector3());
   const mouth=get('Joy').getWorldPosition(new T.Vector3());
   assert(mouth.y>center.y+.16,JSON.stringify({species,hat,center,mouth}))
 }
 sync({event:2,eventKind:3,toy:2,skyStyle:3,lantern:false});
 draw(4.3);
 assert(!ball.visible&&butterfly.visible&&!get('Blossom0').visible&&!get('WishLantern').visible);
 assert(fruit.visible&&!get('Snack').visible);
 assert(fruit.position.distanceTo(get('Joy').localToWorld(new T.Vector3(0,0,.035)))<.006);
 sync({asleep:true,pendant:0});
 draw(6);assert(!fruit.visible&&!butterfly.visible&&!get('TreePendant').visible);
 sync({asleep:false,bond:28,toy:2});
 const hand=get('ArmR'),flash=get('HighFive'),heart=get('HeartGift'),shower=get('StarShower');
 for(let move=5;move<=8;move++){
   const t=7+(move-5)*3;
   if(move===6){
     sync({palm:true});draw(t-.2);
     assert(flash.visible&&!butterfly.visible&&hand.rotation.z>1);
     const p=flash.getWorldPosition(new T.Vector3()).project(s.camera);
     assert(Math.abs(p.x)<.9&&Math.abs(p.y)<.9,JSON.stringify({p,species,hat}));
     s.tap(.85,.45)
   }
   draw(t);sync({event:move,eventKind:move,palm:false});
   let high=-9,low=9;
   for(let j=0;j<60;j++){
     draw(t+j*.04);
     if(j<44&&j>7){
       high=Math.max(high,hand.rotation.z);low=Math.min(low,hand.rotation.z)
     }
     if(j===10){
       assert.equal(flash.visible,move===6);
       assert.equal(heart.visible,move===7);
       assert.equal(shower.visible,move===8);
       assert(!fruit.visible&&!butterfly.visible)
     }
   }
   if(move===5)assert(high-low>.7&&high>1.6);
   draw(t+2.61);
   assert(!shower.visible&&!flash.visible&&!heart.visible&&butterfly.visible)
 }
 for(let welcome=1;welcome<=5;welcome++){
   const t=22+welcome*4;
   sync({welcome});draw(t);draw(t+.98);
   if(welcome===1)assert(get('Body').rotation.z>.1);
   if(welcome===2)assert(get('Body').rotation.x>.025);
   if(welcome===3)assert(Math.abs(get('Body').rotation.z)>.03);
   if(welcome>=4)assert(hand.rotation.z>.77);
   draw(t+2.82);
   assert(hand.rotation.z<.45)
 }
}
for(let pot=0;pot<4;pot++){
 const {s,get,sync,draw}=setup(109,{pot,growth:6,charm:1,step:4});
 s.camera.aspect=s.view.aspect=232/218;
 draw(1);
 assert(!get('WindChime').visible);
 sync({bell0:1,bell1:4,bell2:3,bell3:2,chime:1,lantern:true});
 assert(s.tap(.11,.36)===true&&!s.hitsChime(.11,.77)&&!s.hitsChime(.4,.3));
 for(const aspect of [232/218,452/286]){
   s.camera.aspect=s.view.aspect=aspect;
   for(let step=0;step<40;step++){
     s.view.pitch=-.29+step/39;draw(1+step*.025);
     assert(get('WindChime').visible&&get('BellFringe3').visible&&!get('BellFringe2').visible);
     assert(get('ChimePattern0_0').visible&&get('ChimePattern3_1').visible);
     for(const name of ['ChimeCoin0','ChimeCoin3','BellFringe3','WishLantern']){
       const p=get(name).getWorldPosition(new T.Vector3()).project(s.camera);
       assert(Math.abs(p.x)<.95&&Math.abs(p.y)<.95,JSON.stringify({name,p,aspect}))
     }
   }
 }
 s.camera.aspect=s.view.aspect=232/218;s.view.pitch=0;
 sync({bell1:0,bell2:0,bell3:0});draw(2);
 assert(!get('ChimeLink1').visible&&get('BellFringe0').visible);
 for(let i=0;i<6;i++)assert.equal(get('GoldBud'+i).visible,i<4);
 for(let i=0;i<5;i++){
   sync({charm:i+1,ripe:true,together:true,gardenStyle:1});draw(2+i);
   assert(get('Gift'+i).visible&&get('Firefly0').visible&&get('PartnerDew').visible);
   assert(!get('KoiPond').visible&&get('GoldBud5').visible)
 }
 for(let index=0;index<6;index++){
   const t=7+4*index;
   s.view.yaw=index*Math.PI/3;draw(t);
   sync({charm:0,ripe:false,step:0,gardenStyle:2,shake:index+1});
   for(let i=0;i<=108;i++){
     draw(t+.027*i);
     assert(!get('VisitorGift').visible&&!get('Firefly0').visible&&get('KoiPond').visible);
     assert(!get('GoldBud0').visible);
     const token=get('HarvestCoin');
     if(i<100){
       assert(get('GoldHarvest').visible);
       assert(token.position.y>=.078);
       if(i>39)assert(Math.hypot(token.position.x,token.position.z)>.8)
     }
   }
   assert(!get('GoldHarvest').visible)
 }
 for(const aspect of [232/218,452/286])for(let day=1;day<=6;day++){
   s.camera.aspect=s.view.aspect=aspect;
   const t=40+day*3+(aspect>1.2?20:0);
   draw(t);sync({seek:day});sync({hint:t});draw(t+.92);
   const drop=get('HiddenDew');assert(drop.visible&&!get('WindChime').visible);
   const p=drop.getWorldPosition(new T.Vector3()).project(s.camera);
   assert(Math.abs(p.x)<.91&&Math.abs(p.y)<.91);
   const x=.5+p.x/2,y=.5-p.y/2;
   assert(s.tap(x,y)&&!s.tap(.05,.06));
   s.drag(Math.PI/4.1,0);draw(t+1);
   assert(!s.tap(x,y)&&!drop.visible);
   sync({seek:0})
 }
}
// Both aspect ratios are used in the app. Include an unopened egg, the
// highest hat and the edge of the camera range in the portrait checks.
for(let species=-1;species<5;species++){
 const blooms=species<0?0:28;
 const styles=Object.fromEntries(Array.from({length:blooms},(_,i)=>['flower'+i,i%12+1]));
 const {s,get,draw,sync}=setup(8200,{species,blooms,...styles,hat:4,skyStyle:Math.max(0,species%4),side:-1,
   toy:1,pendant:4,gardenStyle:2,lantern:true,growth:6,charm:4,bell0:1,bell1:3,bell2:4,bell3:2});
 const vp=new T.Matrix4(),mvp=new T.Matrix4(),p=new T.Vector3();
 for(const ratio of [440/210,203/162]){
   s.camera.aspect=s.view.aspect=ratio;
   for(const x of [-.69,0,.69])for(const y of [-.097,0,.18])for(const t of [1.75,3.1]){
     s.view.yaw=x;s.view.pitch=y;
     draw(t);
     assert(get(species<0?'IslandEgg':'Buddy').visible);
     assert.equal(!!s.root.getObjectByName('Buddy'),species>=0);
     assert.equal(!!s.root.getObjectByName('TodayFlower'),blooms>0);
     assert(get('Garden').visible&&get('WindChime').visible&&get('WishLantern').visible);
     assert(!get('FireTrail0').visible);
     if(species>=0)assert(get('YarnBall').position.y>.44);
     vp.multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse);
     get('FloatingGarden').traverseVisible(m=>{
       if(!m.isMesh||m.material.isShaderMaterial)return;
       const v=m.geometry.attributes.position;
       mvp.multiplyMatrices(vp,m.matrixWorld);
       for(let q=0;q<v.count;q+=7){
         p.fromBufferAttribute(v,q).applyMatrix4(mvp);
         assert(Math.max(Math.abs(p.x),Math.abs(p.y),Math.abs(p.z))<1)
       }
     })
   }
 }
 s.drag(20,20);assert(s.view.yaw<=.69&&s.view.pitch<=.18);
 s.drag(-20,-20);assert(s.view.yaw>=-.69&&s.view.pitch>=-.097);
 assert(s.tap(.11,.33)===true);
 sync({chime:1});draw(3.24);
 assert(Math.abs(get('ChimeLink0').rotation.z)>.25&&!get('GiftOfLight').visible);
 const state=JSON.stringify(s.state);
 for(const [x,at] of [[.2,5],[.8,7]]){
   draw(at);s.tap(x,.4);draw(at+.24);
   const heart=get('GiftOfLight');
   assert(heart.visible&&get('FireTrail3').visible);
   assert(Math.sign(heart.position.x)===Math.sign(x-.5));
   draw(at+.68);assert(Math.sign(heart.position.x)!==Math.sign(x-.5));
   draw(at+1.36);assert(!heart.visible&&!get('FireTrail3').visible);
 }
 assert.equal(JSON.stringify(s.state),state);
 s.release()
}
// A full page has one composited garden, with independent joints for the
// landmark and each flower. Playing an old page cannot change the model.
for(let landmark=1;landmark<=4;landmark++){
 const flowers=Object.fromEntries(Array.from({length:28},(_,i)=>['flower'+i,(landmark-1)*3+i%3+1]));
 const {s,get,sync,draw}=setup(8200,{landmark,paint:landmark,skyStyle:landmark-1,blooms:28,...flowers,playing:-1});
 s.view.aspect=s.camera.aspect=440/164;
 draw(1);assert(get('Landmark').visible&&!s.root.getObjectByName('IslandEgg'));
 s.tap(.4,.31);draw(1.316);
 assert(get('Spore0').visible);
 for(let i=0;i<28;i++){
   sync({playing:i});draw(1.339+.37*i);
   assert(get('PageBloom'+i).scale.x>1.5);
   assert(get('PageBloom'+((i+27)%28)).scale.x<1.1)
 }
 sync({playing:-1});
 const vp=new T.Matrix4(),mvp=new T.Matrix4(),p=new T.Vector3();
 for(const x of [-.69,0,.69])for(const y of [-.097,0,.18]){
   s.view.yaw=x;s.view.pitch=y;
   draw(12);s.tap(.29,.35);
   for(let j=0;j<10;j++){
     draw(12.19+j*.2);
     vp.multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse);
     get('Landmark').traverseVisible(m=>{
       if(!m.isMesh)return;
       const v=m.geometry.attributes.position;
       mvp.multiplyMatrices(vp,m.matrixWorld);
       for(let q=0;q<v.count;q+=11){
         p.fromBufferAttribute(v,q).applyMatrix4(mvp);
         assert(Math.max(Math.abs(p.x),Math.abs(p.y),Math.abs(p.z))<1,
           'building '+landmark+' yaw '+x+' tilt '+y+' bounds '+p.toArray())
       }
     })
   }
 }
 draw(15);assert(!get('Spore0').visible);
 s.release()
}
for(const id of [82,109,8200]){
 const {s,get,draw}=setup(id,{species:3,horizon:21,lantern:true,hat:3,bell0:1,skyStyle:1});
 s.view.aspect=s.camera.aspect=id===82?213/180:id===109?232/218:440/210;
 for(let i=0;i<60;i++){
   draw(2+i*.08);assert(get('FlowerHorizon').visible);
   const p=get('FlowerHorizon').getWorldPosition(new T.Vector3()).project(s.camera);
   assert(p.x>.68&&p.x<.81&&p.y<.08&&p.y>-.08)
 }
 s.release?.()
}
console.log('Home scenes OK: 25 pet/outfit pairs, 100 tricks, 4 pots, 24 harvests, 6 portraits, 4 landmarks, '+frames+' frames');
