// Pointer equivalent of the summer harvest in the offline preview.
// Project into a camera-facing plane at the selected fruit's true depth.
function orchardPreview(s){
 const {T,root,camera,clamp}=s;
 const canvas=document.querySelector('canvas');
 const find=name=>root.getObjectByName(name),v=(...a)=>new T.Vector3(...a);
 const garden=find('Garden'),basket=find('Basket'),butterfly=find('Butterfly');
 const fruit=Array.from({length:32},(_,i)=>find('Citrus'+i));
 const slots=Array.from({length:6},(_,i)=>{
   const mesh=find('Harvest'+i);
   return {mesh,goal:mesh.position.clone(),theta:mesh.rotation.y}
 });
 const ray=new T.Raycaster(),plane=new T.Plane(),matrix=new T.Matrix4();
 const sphere=new T.Sphere(v(),.122);
 const tray=new T.Box3(v(-.231,-.01,-.23),v(.231,.341,.23));
 const soft=x=>{const u=clamp(x);return u*u*(3-2*u)};
 let held=null,used=0,empty=false,reset=-1,visit=0;
 function contact(e){
   ray.setFromCamera(new T.Vector2(2*e.clientX/innerWidth-1,1-2*e.clientY/innerHeight),camera);
   return ray.ray
 }
 function detect(e){
   const line=contact(e);
   let near=Infinity,target=null;
   function test(mesh,hit){
     mesh.updateWorldMatrix(true,false);
     const r=line.clone().applyMatrix4(matrix.copy(mesh.matrixWorld).invert());
     const p=hit(r);
     if(!p)return;
     const dist=mesh.localToWorld(p).distanceToSquared(line.origin);
     if(dist<near){near=dist;target=mesh}
   }
   if(used<6)for(const f of fruit)if(f.visible)test(f,r=>r.intersectSphere(sphere,v()));
   test(basket,r=>r.intersectBox(tray,v()));
   return target
 }
 function handle(e){
   if(e.type==='pointerdown'){
     if(held||e.button!==0||empty||reset>=0)return;
     const source=detect(e);
     if(!source)return;
     held={id:e.pointerId,x:e.clientX,y:e.clientY,source,long:false};
     canvas.setPointerCapture(held.id);
     if(source!==basket){
       const start=source.getWorldPosition(v());
       plane.setFromNormalAndCoplanarPoint(camera.getWorldDirection(v()),start);
       const cursor=contact(e).intersectPlane(plane,v())||start.clone();
       const q=held.item=slots[used++];
       q.source=source;q.time=0;q.air=false;
       held.offset=start.clone().sub(cursor);
       q.mesh.position.copy(garden.worldToLocal(start));
       q.mesh.rotation.set(0,0,0);q.mesh.scale.setScalar(1);
       source.visible=false;q.mesh.visible=true
     }
   }
   if(held?.id!==e.pointerId)return;
   e.stopImmediatePropagation();
   const f=held.item;
   if(e.type==='pointermove'){
     if(Math.hypot(e.clientX-held.x,e.clientY-held.y)>4)held.long=true;
     if(!held.long||!f)return;
     const pt=contact(e).intersectPlane(plane,v());
     if(!pt)return;
     const p=garden.worldToLocal(pt.add(held.offset));
     f.mesh.position.set(clamp(p.x,-2,2),clamp(p.y,.704,3.178),clamp(p.z,-2,2))
   }else if(e.type!=='pointerdown'){
     if(f){
       if(e.type==='pointerup'){
         f.start=f.mesh.position.clone();
         f.duration=.309+.121*f.start.distanceTo(f.goal);
         f.time=0;f.air=true;
         f.weight=f.mesh.scale.x
       }else{
         f.source.visible=true;f.mesh.visible=false;used--
       }
     }else if(e.type==='pointerup'&&!held.long&&used>0)empty=true;
     held=null
   }
 }
 const events=['pointerdown','pointermove','pointerup','pointercancel','lostpointercapture'];
 for(const k of events)canvas.addEventListener(k,handle,true);
 const draw=s.draw,release=s.release;
 s.release=()=>{
   for(const k of events)canvas.removeEventListener(k,handle,true);
   release?.()
 };
 const wings=[find('WingL'),find('WingR')],flower=find('Nectar');
 const perch=v(-.102,.841,.956);
 s.draw=(t,dt,...rest)=>{
   draw(t,dt,...rest);
   let ripe=0,rock=0;
   for(let i=0;i<used;i++){
     const f=slots[i],o=f.mesh;
     f.time+=dt;
     if(reset>=0){
       const a=reset-i*.061,u=soft(a/.216);
       o.scale.setScalar(1-u);o.visible=u<.993;o.position.y=f.goal.y+.094*u;
       const w=clamp((a-.146)/.461);
       f.source.visible=w>.042;
       f.source.scale.setScalar(soft(w)+.339*Math.sin(Math.PI*w)*soft(w/.546))
     }else if(f.air){
       const u=clamp(f.time/f.duration),q=soft(u/.904);
       const sign=f.start.x<-.13?-1:1;
       const swell=Math.sin(Math.PI*u);
       const out=clamp(f.start.distanceTo(f.goal)) * Math.sin(Math.PI*clamp(u/.66));
       const a=Math.max(0,f.time-f.duration),decay=Math.exp(-a*9.47);
       o.position.lerpVectors(f.start,f.goal,q);
       o.position.x+=sign*out*(.09+.535*soft((.49-f.start.z)/.802));
       o.position.y=f.start.y+(f.goal.y-f.start.y)*u*u+Math.min(.493,3.22-f.start.y)*swell+
         .092*decay*Math.abs(Math.sin(25*a));
       o.position.z=f.start.z+(f.goal.z-f.start.z)*soft(u/.713)+.329*out;
       o.rotation.set(.663*swell,Math.atan2(Math.sin(f.theta),Math.cos(f.theta))*q+sign*1.449*swell,
         sign*(-.576*swell+.274*decay*Math.sin(18.3*a)),'YXZ');
       o.scale.setScalar(1+(1-soft(u/.871))*(f.weight-1)+.214*swell);
       if(u>=1)ripe++;
       rock+=Math.cos(i*1.257+.66)*decay*Math.sin(18*a)
     }else o.scale.setScalar(1+.518*soft(f.time/.181))
   }
   basket.rotation.z=.045*rock;
   if(empty&&ripe===used){reset=0;empty=false}
   if(reset>=0){
     reset+=dt;
     if(reset>.641+.061*(used-1)){
       for(let i=0;i<used;i++){
         const f=slots[i];f.mesh.visible=false;f.source.visible=true;f.source.scale.setScalar(1)
       }
       reset=-1;used=0
     }
   }
   visit=clamp(visit+(ripe===6?1.13:-3.91)*dt);
   if(visit){
     const q=soft(visit);
     butterfly.position.lerp(perch,q);butterfly.position.y+=.776*q*(1-q);
     butterfly.rotation.x*=1-q;butterfly.rotation.z*=1-q;
     butterfly.rotation.y+=(.396-butterfly.rotation.y)*q;
     wings.forEach((w,i)=>w.rotation.z+=((i?1:-1)*(.826+.306*Math.sin(t*4.22))-w.rotation.z)*soft((q-.754)/.246));
     flower.scale.y+=q*(.186-flower.scale.y)
   }
 }
}
