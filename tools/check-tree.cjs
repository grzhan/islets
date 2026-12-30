// Check the real panel rig, including all nine outlets and a moving tray.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const read=n=>fs.readFileSync(path.join(__dirname,'../app/src/main/assets/scenes',n+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const make=new Function(read('kit')+'\n'+read('plant')+'\nreturn studio')();
const point=new T.Vector3(),matrix=new T.Matrix4(),eye=new T.Matrix4();
const ray=new T.Raycaster(),down=new T.Vector3(0,-1,0),Z=new T.Vector3(0,0,1);
let droplets=0,frames=0,verts=0,maxHeight=0,largest=0,cameras=0;
function run(pot){
 const s=make(T,109,false,{pot,water:62,growth:0});
 const get=id=>{const m=s.root.getObjectByName(id);assert(m,id);return m};
 const garden=get('Garden'),can=get('WateringCan'),tray=get('Planter');
 const view=s.view;
 function pose(t){
   view.time=t;s.draw(t);
   s.root.updateMatrixWorld(true);s.camera.updateMatrixWorld(true);frames++
 }
 function set(state){
   const old={...s.state};Object.assign(s.state,state);s.sync(s.state,old)
 }
 function aim(aspect,yaw,pitch){
   s.camera.aspect=view.aspect=aspect;view.yaw=yaw;view.pitch=pitch
 }
 function sample(t){
   pose(t);
   eye.multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse);
   let e=0,n=0;
   const check=m=>{
     if(!m.isMesh)return;
     const p=m.geometry.attributes.position;
     matrix.multiplyMatrices(eye,m.matrixWorld);
     const a=matrix.elements;
     for(let i=0;i<p.count;i++){
       const x=p.getX(i),y=p.getY(i),z=p.getZ(i);
       const u=Math.abs(a[0]*x+a[4]*y+a[8]*z+a[12]);
       const v=Math.abs(a[1]*x+a[5]*y+a[9]*z+a[13]);
       const w=a[3]*x+a[7]*y+a[11]*z+a[15];
       e=Math.max(e,u/w,v/w)
     }
     n+=m.geometry.index.count/3;verts+=p.count
   };
   garden.traverseVisible(check);
   s.root.traverseVisible(m=>{
     if(m.parent?.name!=='Stand'||!m.isMesh||m.material.userData.finish!==1)return;
     check(m)
   });
   assert(e<.978,JSON.stringify({e,pot,t,yaw:view.yaw,pitch:view.pitch,aspect:view.aspect}));
   maxHeight=Math.max(maxHeight,e);largest=Math.max(largest,n);cameras++
 }
 aim(232/218,pot*1.476,pot*.27-.209);pose(0);
 assert(!can.visible&&!get('Dew0').visible);
 for(let day=0;day<6;day++){
   const t=day*14;
   pose(t);
   s.tap();
   set({growth:day+1,event:t+1,water:93});pose(t+.5);
   const bud=get('Sprig'+day);
   assert(!bud.visible&&can.visible);
   pose(t+1.525);assert(bud.visible&&bud.scale.x>.002&&bud.scale.x<.422);
   pose(t+3.3);
   assert(!can.visible&&get('Dew0').visible);
   assert(bud.scale.x>.75&&bud.scale.y>.75);
   for(let i=0;i<6;i++)assert.equal(get('Sprig'+i).visible,i<=day);
   pose(t+13.8);assert(!get('Dew0').visible)
 }
 const begin=110;
 pose(begin);s.tap();
 for(let j=0;j<5;j++){
   aim([.6,.899,1.064,1.581,2.17][j],j*1.486+pot*.731,[.376,-.29,0,.711,.089][j]);
   if(j===1)set({water:0});
   if(j===2)set({water:100});
   for(let i=0;i<6;i++){
     view.yaw+=.811;
     sample(begin+.216*i+.37*j)
   }
 }
 // If the user rotates the bowl mid-pour, the spray still hits the actual
 // planted surface. Recover the contact time from the launch height.
 const canAxis=new T.Vector3(.025,.023,0);
 const y0=pot*1.718-2.41;
 aim([.621,1.064,1.573,1.99][pot],y0,pot*.291-.287);
 pose(150);s.tap();pose(150);
 for(let i=0;i<52;i++){
   const axis=get('Line'+i),p=get('Drop'+i),splash=get('Impact'+i);
   const t=.423+i*.031+.006*Math.sin(3.41*i);
   const spin=(t)=>{view.yaw=y0+.707*Math.sin(1.728*t);pose(150+t)};
   spin(t+.000002);
   const j=i%9,a=Math.PI*2*j*3/8,r=j===8?0:.069;
   const outlet=new T.Vector3(r*Math.sin(a),-.052,r*Math.cos(a))
     .applyAxisAngle(Z,-.823).add(canAxis).applyMatrix4(can.matrixWorld);
   assert(can.visible&&p.visible&&p.getWorldPosition(point).distanceTo(outlet)<.0001);
   const fall=(Math.sqrt(.51**2+12.96*(outlet.y-axis.position.y))-.51)/6.48;
   spin(t+fall-.00007);
   assert(p.visible&&!splash.visible);
   assert(p.getWorldPosition(point).distanceTo(splash.position)<.003);
   const {x,y,z}=axis.position;
   ray.set(new T.Vector3(x,1.276,z),down);
   const hit=ray.intersectObject(tray,true)[0];
   assert(hit&&Math.abs(hit.point.y-y)<.0012,JSON.stringify({pot,i,y,surface:hit?.point.y}));
   spin(t+fall+.156);
   assert(!p.visible&&splash.visible&&splash.scale.y>.896);
   spin(t+fall+.33);assert(!splash.visible);
   droplets++
 }
 const glazes=[0,1,2,3].map(i=>get('Glaze'+i));
 const yaw=view.yaw;
 for(let i=0;i<16;i++){
   const next=(i+pot+1)%4;
   set({pot:next});pose(152.92+i*.011);
   assert.equal(view.yaw,yaw);
   assert.deepStrictEqual(glazes.map(m=>m.visible),glazes.map((m,j)=>j===next));
   assert.equal(s.state.growth,6);assert(get('Sprig5').visible)
 }
 pose(153.3);
 assert(!get('Rain').visible&&!get('Moisture').visible&&!can.visible);
 console.log('Pachira pot',pot,'six shoots, nine ports, 52 drops, hydrated and dry: OK')
}
for(let pot=0;pot<4;pot++)run(pot);
console.log(JSON.stringify({frames,droplets,verts,cameras,maxHeight,largest}))
