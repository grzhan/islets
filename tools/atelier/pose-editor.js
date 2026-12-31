// The preview operates directly on the articulated Three.js hierarchy.
// A picked mesh stays attached to its pivot for the whole pointer stroke.
function poseEditor(){
 const D=Math.PI/180,T=THREE,ray=new T.Raycaster();
 const vector=(...a)=>new T.Vector3(...a);
 const clamp=(x,lo,hi)=>Math.max(lo,Math.min(x,hi));
 const defs={
   Body:['躯干',['z','侧倾',-38,38],['x','前倾',-35,55],['y','转身',-52,52]],
   Head:['头部',['y','转头',-75,75],['x','俯仰',-35,35],['z','侧倾',-38,38]],
 };
 for(const s of ['L','R']){
   const dir=s==='L'?'左':'右',left=s==='L';
   defs[s+'Arm']=[dir+'肩',['z','抬臂',left?-166:-4,left?4:166],['x','前后',-154,65],['y','转肩',-87,87]];
   defs[s+'Elbow']=[dir+'肘',['x','屈伸',-140,0],['z','侧摆',-90,90],['y','旋转',-65,65]];
   defs[s+'Hand']=[dir+'腕',['x','屈伸',-72,72],['z','侧摆',-57,57],['y','翻掌',-90,90]];
   defs[s+'Hip']=[dir+'髋',['x','前后',-105,70],['z','外展',left?-70:-8,left?8:70],['y','旋转',-65,65]];
   defs[s+'Knee']=[dir+'膝',['x','屈伸',0,135]];
   defs[s+'Foot']=[dir+'踝',['x','俯仰',-30,52],['y','脚尖朝向',-42,42],['z','侧倾',-23,23]]
 }
 const storage='islets.preview.sketch.v1';
 const nodes={},parts=[],past=[],future=[];
 let choice=8,custom=null,drag=null,hover=null,focus='Head',active=null,sliderBefore=null;
 const customOption=new Option('自定义',poses.length);
 customOption.hidden=true;
 $('pose').add(customOption);
 for(const [name,[label]] of Object.entries(defs))$('joint').add(new Option(label,name));
 const snapshot=()=>({base:choice,angles:joints.slice(1).map(name=>{
   const r=nodes[name].rotation;return [r.x,r.y,r.z]
 })});
 function presetAngles(i){
   const a=poses[i],n=joints.length;
   return {base:i,angles:joints.slice(1).map((name,j)=>[a[2+j]*D,a[2+j+2*n]*D,a[2+j+n]*D])}
 }
 const same=(a,b)=>a.base===b.base&&a.angles.every((p,i)=>p.every((v,j)=>Math.abs(v-b.angles[i][j])<1e-6));
 function valid(a){
   return a&&Number.isInteger(a.base)&&a.base>=0&&a.base<poses.length&&Array.isArray(a.angles)
    &&a.angles.length===joints.length-1&&a.angles.every(p=>Array.isArray(p)&&p.length===3&&p.every(x=>Number.isFinite(x)&&Math.abs(x)<=Math.PI))
 }
 function put(a){
   choice=a.base;
   a.angles.forEach(([x,y,z],i)=>nodes[joints[i+1]].rotation.set(x,y,z,'YXZ'));
   scene.fit();controls();request()
 }
 function controls(){
   const state=snapshot(),dirty=!same(state,presetAngles(choice));
   $('pose').value=dirty?poses.length:choice;
   customOption.hidden=!custom&&!dirty;
   $('restore').disabled=!dirty;
   $('undo').disabled=!past.length;$('redo').disabled=!future.length;
   if(!$('panel').hidden)sliders()
 }
 function save(){
   const current=snapshot();
   if(!same(current,presetAngles(choice)))custom=current;
   try{localStorage.setItem(storage,JSON.stringify({current,custom}))}catch{}
   scene.fit();controls();request()
 }
 function commit(before){
   if(before&&!same(before,snapshot())){
     past.push(before);if(past.length>60)past.shift();
     future.length=0;save()
   }else controls()
 }
 function rewind(back){
   finish(true);endSlider();
   const a=back?past:future,b=back?future:past;
   if(!a.length)return;
   b.push(snapshot());put(a.pop());save()
 }
 function preset(i){
   finish(true);endSlider();
   const before=snapshot();
   put(i===poses.length&&custom?custom:presetAngles(i));
   commit(before);show(null)
 }
 function open(){
   if(!nodes.Body){
     for(const name of joints){
       const g=nodes[name]=scene.root.getObjectByName(name);
       for(const m of g.children)if(m.isMesh){
         m.userData.driver=name;
         parts.push(m)
       }
     }
     let state;
     try{state=JSON.parse(localStorage.getItem(storage))}catch{}
     if(valid(state?.custom))custom=state.custom;
     put(valid(state?.current)?state.current:presetAngles(choice))
   }else controls();
   show(null)
 }
 function leave(){
   if(figure){finish(true);endSlider();panel(false);show(null)}
   drag=null
 }
 function show(name){
   hover=name;
   const value=hover||(!$('panel').hidden?focus:null);
   if(value===active)return;
   active=value;
   for(const m of parts){
     if(m.material.emissive)m.material.emissive.setHex(m.userData.driver===active?0x0b322a:0)
   }
   canvas.style.cursor=active?'move':'';
   request()
 }
 function project(world){
   const p=world.clone().project(scene.camera);
   return [(p.x+1)*innerWidth/2,(1-p.y)*innerHeight/2]
 }
 function overlay(){
   const tag=$('tag'),pin=$('pin');
   tag.hidden=pin.hidden=!active;
   if(!active)return;
   const [x,y]=project(nodes[active].getWorldPosition(vector()));
   pin.style.left=x+'px';pin.style.top=y+'px';
   tag.hidden=!$('panel').hidden&&!hover;
   tag.textContent=defs[active][0];
   let side=x<innerWidth/2?-1:1;
   if(x<98||x>innerWidth-98)side=-side;
   tag.style.left=clamp(x+side*78,38,innerWidth-38)+'px';
   tag.style.top=clamp(y-5,55,innerHeight-60)+'px'
 }
 function endSlider(){
   if(!sliderBefore)return;
   const before=sliderBefore;sliderBefore=null;
   commit(before)
 }
 function panel(on,name=focus){
   endSlider();focus=name;
   $('panel').hidden=!on;$('fine').setAttribute('aria-expanded',String(on));
   if(on)sliders();show(null);request()
 }
 function sliders(){
   $('joint').value=focus;
   const g=nodes[focus],slots=$('sliders');
   slots.replaceChildren();
   for(const [key,name,lo,hi] of defs[focus].slice(1)){
     const el=document.createElement('input'),label=document.createElement('label'),out=document.createElement('output');
     el.type='range';el.min=lo;el.max=hi;el.step=1;el.value=Math.round(g.rotation[key]/D);
     label.htmlFor=el.id='angle-'+key;
     label.append(name,out);out.value=el.value+'°';
     el.oninput=()=>{
       sliderBefore??=snapshot();
       g.rotation[key]=Number(el.value)*D;
       out.value=el.value+'°';request()
     };
     el.onchange=()=>{endSlider();document.getElementById(el.id)?.focus({preventScroll:true})};
     slots.append(label,el)
   }
 }
 $('undo').onclick=()=>rewind(true);
 $('redo').onclick=()=>rewind(false);
 $('restore').onclick=()=>preset(choice);
 $('single').onclick=()=>{
   const before=snapshot(),i=joints.indexOf(focus)-1;
   nodes[focus].rotation.set(...presetAngles(choice).angles[i],'YXZ');commit(before)
 };
 $('fine').onclick=()=>panel($('panel').hidden);
 $('close').onclick=()=>panel(false);
 $('joint').onchange=()=>panel(true,$('joint').value);

 // Lightly expand touch targets only when no visible triangle was hit.
 function pick(e){
   const pointer={x:2*e.clientX/innerWidth-1,y:1-2*e.clientY/innerHeight};
   ray.setFromCamera(pointer,scene.camera);
   const hit=ray.intersectObjects(parts,false)[0];
   if(hit){
     const name=hit.object.userData.driver;
     if(name==='Plinth')return hit.point.y>1.43?'Body':null;
     return name
   }
   let best=e.pointerType==='touch'?20:6,selected=null;
   for(const name of Object.keys(defs)){
     const o=nodes[name],a=project(o.getWorldPosition(vector()));
     const b=project(o.localToWorld(endpoint(name)));
     const u=b[0]-a[0],v=b[1]-a[1],x=e.clientX-a[0],y=e.clientY-a[1];
     const t=clamp((x*u+y*v)/(u*u+v*v||1),0,1);
     const dist=Math.hypot(x-u*t,y-v*t);
     if(dist<best){selected=name;best=dist}
   }
   return selected
 }
 function endpoint(name){
   if(name==='Head')return vector(0,.24,0);
   if(name==='Body')return vector(0,.49,0);
   if(name.endsWith('Foot'))return vector(0,-.08,.216);
   const length={Arm:.485,Elbow:.404,Hand:.186,Hip:.67,Knee:.58};
   return vector(0,-length[name.slice(1)],0)
 }

 // Solve in CSS pixels, with the camera fixed for the entire drag. A hand
 // or foot moves its chain, a single segment turns around its own hinge.
 // Damped least squares stays bounded when the limb faces the viewer.
 function chain(name){
   const axes=[];
   function add(label,weight){
     const o=nodes[label];
     for(const [axis,,lo,hi] of defs[label].slice(1)){
       if(axis==='y')continue;
       axes.push({o,axis,min:lo*D,max:hi*D,start:o.rotation[axis],weight})
     }
   }
   const s=name[0];
   if(name.endsWith('Hand')){add(s+'Arm',.84);add(s+'Elbow',1);add(name,.26)}
   else if(name.endsWith('Foot')){add(s+'Hip',.89);add(s+'Knee',1);add(name,.17)}
   else add(name,1);
   return axes
 }
 function poseMove(d,dx,dy){
   const {name,axes,point,anchor}=d,o=nodes[name];
   const scale=clamp(Math.min(innerHeight/630,innerWidth/455),.58,2.7)*zoom;
   const update=(key,value)=>{
     const [, ,lo,hi]=defs[name].find(a=>a[0]===key);
     o.rotation[key]=clamp(value,lo*D,hi*D)
   };
   if(name==='Head'||name==='Body'){
     const head=name==='Head',k=head?.0135:.0067;
     update(head?'y':'z',d.horizontal+(head?dx:-dx)*k/scale);
     update('x',d.pitch+dy*k/scale);
     return
   }
   for(const axis of axes)axis.o.rotation[axis.axis]=axis.start;
   if(name.endsWith('Knee')){
     const side=Math.sin(scene.view.yaw-.18);
     update('x',d.pitch+(.85*dx*side-dy)*.011/scale);
     return
   }
   const sample=()=>project(o.localToWorld(point.clone()));
   const tx=anchor[0]+dx,ty=anchor[1]+dy;
   if(dy<-3&&name.endsWith('Foot')){
     const knee=nodes[name[0]+'Knee'];
     if(knee.rotation.x<.25)knee.rotation.x+=Math.min(.18,-dy*.006/scale)
   }
   const eps=.0004,damp=(14*scale)**2;
   for(let it=0;it<18;it++){
     const [x,y]=sample(),ex=tx-x,ey=ty-y;
     if(ex*ex+ey*ey<.1)break;
     let aa=damp,ab=0,bb=damp;
     for(const a of axes){
       const rot=a.o.rotation,angle=rot[a.axis];
       rot[a.axis]=angle+eps;
       const p=sample();rot[a.axis]=angle;
       a.u=(p[0]-x)/eps*a.weight;a.v=(p[1]-y)/eps*a.weight;
       const grad=ex*a.u+ey*a.v;
       if(angle<=a.min&&grad<0||angle>=a.max&&grad>0){a.u=0;a.v=0}
       aa+=a.u*a.u;ab+=a.u*a.v;bb+=a.v*a.v
     }
     const det=aa*bb-ab*ab,u=(ex*bb-ey*ab)/det,v=(ey*aa-ex*ab)/det;
     let largest=0;
     for(const a of axes){
       a.change=(a.u*u+a.v*v)*a.weight;
       largest=Math.max(largest,Math.abs(a.change))
     }
     if(largest<.00005)break;
     const speed=Math.min(.78,.21/largest);
     for(const a of axes){
       const r=a.o.rotation;
       r[a.axis]=clamp(r[a.axis]+a.change*speed,a.min,a.max)
     }
   }
 }
 function finish(cancel=false){
   if(!drag)return;
   const d=drag;drag=null;
   if(canvas.hasPointerCapture(d.id))canvas.releasePointerCapture(d.id);
   if(!d.name){show(null);return}
   if(cancel){put(d.before);show(null);return}
   if(!d.moved){panel(true,d.name);return}
   commit(d.before);show(null)
 }
 canvas.onpointerdown=e=>{
   if(drag||!e.isPrimary||e.button!==0)return;
   const name=figure&&!e.altKey?pick(e):null;
   canvas.setPointerCapture(e.pointerId);
   drag={id:e.pointerId,x:e.clientX,y:e.clientY,yaw:scene.view.yaw,tilt:scene.view.pitch,name,moved:false};
   if(!figure)return;
   if(!name){panel(false);return}
   focus=name;if(!$('panel').hidden)sliders();
   const node=nodes[name],point=endpoint(name);
   Object.assign(drag,{before:snapshot(),axes:chain(name),point,anchor:project(node.localToWorld(point.clone())),
     horizontal:name==='Head'?node.rotation.y:node.rotation.z,pitch:node.rotation.x});
   show(name)
 };
 canvas.onpointermove=e=>{
   if(!drag){if(figure&&e.pointerType!=='touch')show(pick(e));return}
   if(e.pointerId!==drag.id)return;
   const dx=e.clientX-drag.x,dy=e.clientY-drag.y;
   if(!drag.moved&&Math.hypot(dx,dy)<(e.pointerType==='touch'?5:3))return;
   drag.moved=true;
   if(drag.name){
     poseMove(drag,dx,dy);
     if(!$('panel').hidden)sliders()
   }else{
     scene.view.yaw=drag.yaw-dx*5/innerWidth;
     scene.view.pitch=clamp(drag.tilt+dy*2.6/innerHeight,-.65,.81)
   }
   request()
 };
 canvas.onpointerup=e=>{if(e.pointerId===drag?.id)finish()};
 canvas.onpointercancel=canvas.onlostpointercapture=e=>{if(e.pointerId===drag?.id)finish(true)};
 canvas.onpointerleave=()=>{if(!drag)show(null)};
 canvas.ondblclick=e=>{if(!figure||!pick(e))reset()};
 window.addEventListener('blur',()=>finish(true));
 function key(e){
   const k=e.key.toLowerCase();
   if((e.ctrlKey||e.metaKey)&&(k==='z'||k==='y')){
     e.preventDefault();rewind(k==='z'&&!e.shiftKey);return true
   }
   if(k==='escape'&&(drag||!$('panel').hidden)){
     if(drag)finish(true);else panel(false);return true
   }
   return false
 }
 return {open,leave,overlay,key,finish,preset,next:()=>preset((choice+1)%names.length)}
}
