// Offline, single-eye island preview. Project the mouse or touchscreen
// onto the bird's plane, or into the windmill's rotating local frame.
// The native application uses PICO collision entities and 3D hand input.
function islandPreview(s){
 const {T,camera,root,puffin,waterfall,clamp}=s;
 const {rider,jacket,collar,mandible,pins,palms,feet,iris}=puffin;
 const mill=root.getObjectByName('Mill');
 const v=(...xyz)=>new T.Vector3(...xyz);
 const home=rider.position.clone(),start=home.clone(),target=home.clone();
 const focus=new T.Plane(),ray=new T.Raycaster(),matrix=new T.Matrix4();
 const canvas=document.querySelector('canvas');
 const pool=new T.Box3(v(-.168,-1.077,1.291),v(.361,.228,1.691));
 const gull=new T.Sphere(v(0,.203,.035),.198);
 const hub=new T.Sphere(v(0,0,.029),.187);
 const horizontal=new T.Box3(v(-.894,-.186,-.051),v(.894,.186,.109));
 const vertical=new T.Box3(v(-.186,-.894,-.051),v(.186,.894,.109));
 const axis=v(0,0,1);
 let held=null,touch='',age=0,release=99,dragged=false;
 let yaw=-.563,way=0,rate=0,turn=0,duration=.84;
 const smooth=x=>{const k=clamp(x);return k*k*(3-2*k)};
 function contact(e){
   ray.setFromCamera(new T.Vector2(2*e.clientX/innerWidth-1,1-2*e.clientY/innerHeight),camera);
   return ray.ray
 }
 function detect(r){
   rider.updateWorldMatrix(true,false);mill.updateWorldMatrix(true,false);
   const local=o=>r.clone().applyMatrix4(matrix.copy(o.matrixWorld).invert());
   const m=local(mill);
   const hits=[];
   function pick(a,key,owner){
     if(a)hits.push([key,owner?owner.localToWorld(a):a])
   }
   pick(local(rider).intersectSphere(gull,v()),'bird',rider);
   pick(r.intersectBox(pool,v()),'water');
   pick(m.intersectSphere(hub,v()),'wind',mill);
   pick(m.intersectBox(horizontal,v()),'wind',mill);
   pick(m.intersectBox(vertical,v()),'wind',mill);
   return hits.sort((a,b)=>r.origin.distanceToSquared(a[1])-r.origin.distanceToSquared(b[1]))[0]
 }
 const radial=p=>{
   const q=mill.parent.worldToLocal(p.clone()).sub(mill.position);
   return Math.atan2(q.y,q.x)
 };
 function handle(e){
   const id=e.pointerId;
   if(e.type==='pointerdown'){
     if(held||e.button!==0)return;
     const set=detect(contact(e));
     if(!set)return;
     const [key,p]=set;
     if(touch==='bird'&&key!=='bird')settle();
     if(touch==='water'&&key!=='water')hide();
     const normal=key==='wind'?axis.clone().applyQuaternion(mill.parent.getWorldQuaternion(new T.Quaternion())):camera.getWorldDirection(v());
     focus.setFromNormalAndCoplanarPoint(normal,p);
     held={id,t:e.timeStamp,x:e.clientX,y:e.clientY,last:radial(p)};
     if(key==='wind')rate=0;
     touch=key;target.copy(p);start.copy(rider.position);yaw=rider.rotation.y;
     age=release=0;dragged=false;
     canvas.setPointerCapture(id)
   }
   if(held?.id!==id)return;
   e.stopImmediatePropagation();
   if(e.type==='pointermove'){
     if(Math.hypot(e.clientX-held.x,e.clientY-held.y)>4)dragged=true;
     if(!dragged)return;
     const p=contact(e).intersectPlane(focus,v());
     if(!p)return;
     target.copy(p);
     if(touch==='wind'){
       const a=radial(p);
       const delta=Math.atan2(Math.sin(a-held.last),Math.cos(a-held.last));
       const dt=clamp((e.timeStamp-held.t)*.001,.006,.117);
       turn+=delta;
       rate=clamp(.461*rate+.539*delta/dt,-10.89,10.89);
       held.last=a;held.t=e.timeStamp
     }
   }else if(e.type!=='pointerdown'){
     if(e.type==='pointerup'&&touch==='wind'&&!dragged)rate=-8.936;
     if(touch==='bird'){
       start.copy(rider.position);yaw=rider.rotation.y;
       const x=home.x-start.x,z=home.z-start.z;
       way=Math.atan2(x,z);
       duration=clamp(.491+.217*Math.hypot(x,z)+.084*Math.abs(start.y-home.y),.483,1.271)
     }
     held=null;
     if(s.state.frozen){if(touch==='bird')settle();if(touch==='water')hide();touch=''}
   }
   window.updateState({})
 }
 const draw=s.draw,releaseScene=s.release;
 function settle(){
   rider.position.copy(home);rider.rotation.y=-.563;
   jacket.rotation.z=0;mandible.rotation.x=0;
   for(let j=0;j<2;j++){
     palms[j].rotation.set(0,0,(j?1:-1)*-.087);
     feet[j].rotation.x=0
   }
 }
 function hide(){
   for(const g of [...waterfall.forks,...waterfall.bows])g.visible=false
 }
 function wave(){
   const force=(s.state.frozen?1:1-.79*Math.exp(-age*21))*Math.exp(-3.58*Math.max(0,release-.058));
   const py=clamp(target.y,-.967,.149);
   const u=(Math.sqrt(.095**2+4*1.236*(.216-py))-.095)/(2*1.236);
   const arc=age-release>.326?smooth((age-.326)/.458)*(1-smooth((release-.872)/.836)):0;
   for(let j=0;j<2;j++){
     const p=waterfall.forks[j],q=waterfall.bows[j],side=2*j-1;
     const beat=age*8.429+4.117*j;
     p.visible=force>.012;
     p.position.set(clamp(target.x,-.079,.271),py,1.264+.386*u);
     p.scale.set(force*(.883+.124*Math.cos(beat)),force*clamp((py+1.096)/.74,.15,1.137),force);
     p.rotation.set(-.082+.063*Math.sin(beat),-side*(.152+.109*Math.cos(.816*beat)),.046*side*Math.sin(age*7.89));
     q.visible=(j===1)===!!s.state.night&&arc>.035;
     q.scale.set(arc*(.993+.034*Math.sin(age*3.28)),arc*(.879+.121*arc),.79*arc)
   }
   if(release>1.962){hide();touch=''}
 }
 const turnTo=(a,b,u)=>a+Math.atan2(Math.sin(b-a),Math.cos(b-a))*u;
 function hop(){
   const f=dragged||age-release>.174;
   const u=clamp(((s.state.frozen?1:age)-(dragged?0:.174))/.338),a=smooth(u);
   const k=held?0:clamp(release/(f?duration:.512)),b=smooth(k),arc=Math.sin(k*Math.PI);
   let lift;
   if(held){
     const y=clamp(target.y+.027,.428,1.633),x=clamp(target.x,-1.909,1.976);
     const z=clamp(target.z,1.367+.166*smooth((.819-x)/.34)*(1-smooth((y-.475)/.329)),2.228);
     rider.position.lerpVectors(start,v(x,y,z),a);
     rider.position.y+=.133*Math.sin(Math.PI*u);
     rider.rotation.y=turnTo(yaw,-.282*x,a);
     lift=Math.sin(Math.PI*u)
   }else{
     rider.position.lerpVectors(start,home,b);
     rider.position.y+=(f?.236:.071)*arc;
     rider.position.z+=(f?.231:.031)*arc;
     const w=f?smooth((Math.hypot(start.x-home.x,start.z-home.z)-.166)/.427):0;
     rider.rotation.y=turnTo(turnTo(yaw,turnTo(yaw,way,w),smooth(k/.384)),-.563,smooth((k-.574)/.426));
     lift=(f?1:.536)*smooth(k/.201)*(1-smooth((k-.736)/.264))
   }
   const flap=Math.sin(age*21.725+.814);
   const reach=smooth(age/.173)*(1-smooth((k-.796)/.22));
   jacket.rotation.x+=.252*lift;
   collar.rotation.x+=.261*reach-.17*lift;
   const nod=Math.max(0,collar.rotation.x);
   collar.position.set(0,.146+.051*nod,.042+.026*nod);
   mandible.rotation.x=.339*Math.max(0,Math.sin((held?age:release)*10.48))*reach;
   for(let i=0;i<2;i++){
     const side=i*2-1;
     pins[i].rotation.set(.573-.31*lift,.245*side*(1-lift),side*(.021+(1.542+.589*flap)*lift),'YXZ');
     palms[i].rotation.set(-.083*lift,.06*side*lift,side*(-.087*(1-lift)+.146*lift),'YXZ');
     feet[i].rotation.x=.839*lift
   }
   const height=.876*smooth((rider.position.y-.696)/.771);
   for(let i=0;i<3;i++)root.getObjectByName('Gull'+i).position.y+=height;
   if(!held&&k>=1){settle();touch=''}
 }
 s.draw=(t,dt,...rest)=>{
   draw(t,dt,...rest);
   age+=dt;
   if(!held)release+=dt;
   if(touch==='water')wave();
   if(touch==='bird')hop();
   if(!held||touch!=='wind'){
     const next=rate*Math.exp(-dt*1.174);
     turn+=(rate-next)/1.174;
     rate=next
   }
   mill.rotation.z+=turn
 };
 const events=['pointerdown','pointermove','pointerup','pointercancel','lostpointercapture'];
 for(const k of events)canvas.addEventListener(k,handle,true);
 s.release=()=>{
   for(const k of events)canvas.removeEventListener(k,handle,true);
   releaseScene?.()
 }
}
