// This page receives numbers and booleans for a single widget. It has no native JS bridge.
(function(){
 let canvas=document.querySelector('canvas');
 const conf=window.CONFIG;
 let retired=false,epoch=0,hasDrawn=false,lost=false,restoreTimer=0,firstFrameTimer=0;
 const status=window.renderState={ok:false,frames:0,errors:[],lost:0};
 let studioNow=null,renderer=null,raf=0,visible=true,paused=false,last=0,next=0,dirty=true,until=0;
 let time=conf.start??1.7,level=1;
 function failure(e){
   if(retired)return;
   status.ok=false;status.errors.push(String(e?.message||e).slice(0,160));
   if(raf)cancelAnimationFrame(raf);raf=0
 }
 function resize() {
   const w=Math.max(2,innerWidth),h=Math.max(2,innerHeight);
   document.body.style.height=h+'px';canvas.style.height=h+'px';canvas.style.width=w+'px';
   const cap=conf.demo?1.82:1;
   const d=Math.min(devicePixelRatio||1,(conf.limit||970)*cap*level/w,780*cap*level/h,Math.sqrt(550000*cap*cap*level*level/w/h));
   renderer.setSize(Math.max(4,Math.round(w*d)),Math.max(4,Math.round(h*d)),false);
   const s=studioNow;
   s.view.aspect=s.camera.aspect=w/h;
   s.camera.updateProjectionMatrix();s.resize?.(w,h,d);
   status.size=[canvas.width,canvas.height];invalidate()
 }
 function invalidate(ms=0){
   if(retired)return;
   dirty=true;
   if(!paused&&visible&&!studioNow?.still)until=Math.max(until,performance.now()+ms);
   if(lost)return;
   if(renderer&&visible&&!raf&&!document.hidden&&!status.errors.length)raf=requestAnimationFrame(step)
 }
 function step(ms) {
   raf=0;
   try {
     if(retired||lost||!visible||document.hidden||status.errors.length)return;
     const s=studioNow;
     const anim=!paused&&!s.still;
     if(!dirty&&!anim&&ms>=until)return;
     const period=1000/(s.fps||26);
     if(!last||dirty||ms>=next-.8){
       next=!next||dirty||ms-next>period*1.3?ms+period:next+period;
       const dt=last?Math.min(.08,(ms-last)/1000):0;
       last=ms;dirty=false;
       if(anim)time+=dt;
       s.view.time=time;
       s.draw?.(time,anim?dt:0,ms/1000);
       renderer.render(s.scene,s.camera);
       const info=renderer.info.render;
       if(!status.frames || status.frames%90===0) {
         if(!renderer.gpu){const gl=renderer.getContext(),err=gl.getError();if(err!==gl.NO_ERROR)throw Error('GL '+err)}
         status.triangles=info.triangles;status.calls=info.calls
       }
       if(!hasDrawn){
         hasDrawn=true;
         if(renderer.gpu){
           const active=epoch;
           firstFrameTimer=setTimeout(()=>fallback(Error('GPU first frame timeout'),active),4400);
           renderer.ready().then(()=>{
             if(active!==epoch||retired)return;
             clearTimeout(firstFrameTimer);status.ok=true
           },e=>fallback(e,active))
         }else status.ok=!status.errors.length
       }
       if(status.frames===0)status.first=Math.round(performance.now());
       status.frames++;status.ms=Math.round(ms);
     }
     if(anim||ms<until||dirty)raf=requestAnimationFrame(step)
   }catch(e){if(renderer?.gpu)fallback(e,epoch);else failure(e)}
 }
 function sync(p){
   if(!studioNow||!renderer)return;
   const s=studioNow;
   const old={...s.state};
   Object.assign(s.state,p);
   visible=s.state.active!==false;paused=!!s.state.frozen;
   if(paused||!visible)until=0;
   if(p.level!=null&&p.level!==level){level=p.level;resize()}
   s.sync?.(s.state,old);
   invalidate(paused?0:480)
 }
 function interact(op,x,y) {
   if(!studioNow||!renderer)return;
   const s=studioNow,v=s.view;
   let picked=false;
   if(op===1) {
     if(s.drag)s.drag(x,y);
     else {v.yaw+=x*4;v.pitch=s.clamp(v.pitch+y*1.75,-.65,.65)}
     v.drag++;
   }else if(op===2){v.yaw=0;v.pitch=0;v.zoom=1;s.reset?.()}
   else picked=s.tap?.(x,y)===true;
   status.touches=(status.touches||0)+1;
   invalidate(220);
   return picked
 }
 let queued={...conf.initial};
 window.updateState=p=>{if(!retired){queued={...queued,...p};sync(p)}};window.interact=interact;
 function dispose(){
   clearTimeout(restoreTimer);clearTimeout(firstFrameTimer);
   if(raf)cancelAnimationFrame(raf);raf=0;
   studioNow?.release?.();
   if(renderer&&!renderer.gpu){
     studioNow?.scene?.traverse(m=>{
       m.geometry?.dispose();
       if(Array.isArray(m.material))for(const mat of m.material)mat.dispose();
       else m.material?.dispose()
     })
   }
   renderer?.dispose();renderer=null;
   window.currentScene=studioNow=null
 }
 window.releaseScene=()=>{
   if(retired)return;
   retired=true;epoch++;visible=false;dispose()
 };
 function fallback(e,when){
   if(retired||epoch!==when)return;
   status.fallback=String(e?.message||e).slice(0,320);
   status.ok=false;hasDrawn=false;last=next=0;
   const resume={view:{...studioNow.view},camera:studioNow.saveCamera?.()};
   queued={...queued,...studioNow.state};
   dispose();
   const fresh=document.createElement('canvas');canvas.replaceWith(fresh);canvas=fresh;
   open(false,resume).catch(failure)
 }
 window.redrawScene=invalidate;
 window.addEventListener('resize',()=>{if(renderer)resize()});
 document.addEventListener('visibilitychange',()=>{last=0;invalidate()});
 async function open(gpu,resume){
   const now=++epoch;
   studioNow=studio(THREE,conf.id,!!conf.volume,queued);
   if(resume){
     Object.assign(studioNow.view,resume.view);
     studioNow.restoreCamera?.(resume.camera)
   }
   window.currentScene=studioNow;
   if(studioNow.ready)await studioNow.ready;
   if(retired || epoch!==now)return;
   if(gpu&&navigator.gpu&&typeof gpuPipelines!=='undefined'&&gpuPipelines[conf.id]){
     const timer=setTimeout(()=>fallback(Error('GPU initialization timeout'),now),4500);
     try{
       const out=await gpuStudio(canvas,studioNow,conf,e=>fallback(e,now));
       if(epoch!==now||retired){out.dispose();return}
       renderer=out
     }catch(e){fallback(e,now);return}
     finally{clearTimeout(timer)}
   }else{
     renderer=new THREE.WebGLRenderer({canvas,antialias:conf.aa!==false,alpha:false,stencil:false,powerPreference:'low-power'});
     if(studioNow.softShadow&&conf.aa!==false){
       const {target,span}=studioNow.softShadow,l=studioNow.scene.children.find(o=>o.isDirectionalLight);
       if(l){
         l.castShadow=true;
         l.shadow.mapSize.set(768,768);
         Object.assign(l.shadow.camera,{left:-span,right:span,bottom:-span,top:span,near:.08,far:24});
         l.shadow.camera.updateProjectionMatrix();
         l.shadow.normalBias=.007;l.shadow.bias=-.00024;l.shadow.radius=3;
         l.target.position.set(...target);l.position.add(l.target.position);
         studioNow.scene.add(l.target);
         studioNow.root.traverse(m=>{
           if(!m.isMesh||m.material.transparent||!m.material.isMeshPhongMaterial)return;
           m.receiveShadow=true;m.castShadow=true;
           for(let o=m;o;o=o.parent)if(o.userData.skipShadow)m.castShadow=false
         });
         renderer.shadowMap.enabled=true;renderer.shadowMap.type=THREE.PCFShadowMap;
       }
     }
     studioNow.prepareGL?.(renderer);
     renderer.debug.onShaderError=(gl,p,v,f)=>failure(Error(gl.getProgramInfoLog(p)+' '+gl.getShaderInfoLog(v)+' '+gl.getShaderInfoLog(f)));
   }
   status.backend=renderer.gpu?'webgpu':'webgl2';
   resize();sync(queued);
   canvas.addEventListener('webglcontextlost',e=>{
     e.preventDefault();
     if(retired||now!==epoch)return;
     lost=true;status.lost++;status.ok=false;cancelAnimationFrame(raf);raf=0;
     clearTimeout(restoreTimer);
     restoreTimer=setTimeout(()=>{if(lost&&now===epoch)failure(Error('WebGL restore timeout'))},4600)
   });
   canvas.addEventListener('webglcontextrestored',()=>{
     if(retired||now!==epoch)return;
     clearTimeout(restoreTimer);lost=false;hasDrawn=false;last=next=0;invalidate()
   });
   if(conf.demo){
     let press=null;
     canvas.addEventListener('pointerdown',e=>{canvas.setPointerCapture(e.pointerId);press=[e.clientX,e.clientY,0]});
     canvas.addEventListener('pointermove',e=>{
       if(!press)return;
       const x=e.clientX-press[0],y=e.clientY-press[1];
       if(press[2]||Math.abs(x)+Math.abs(y)>4){
         press=[e.clientX,e.clientY,1];interact(1,x/innerWidth,y/innerHeight)
       }
     });
     canvas.addEventListener('pointerup',e=>{
       if(press&&!press[2]){
         const x=e.clientX/innerWidth,y=e.clientY/innerHeight;
         const picked=interact(0,x,y);
         if(parent!==window)parent.postMessage({event:'preview',id:conf.id,x,y,picked},'*')
       }
       press=null
     });
     canvas.addEventListener('pointercancel',()=>press=null);
   }
 }
 // Attach once to the window. Renderer recovery replaces only the canvas.
 if(conf.demo)window.addEventListener('message',e=>{
   if(retired||e.source!==parent||e.data?.tag!=='islets-preview')return;
   if(e.data.state)window.updateState(e.data.state);
   if(e.data.op!=null)interact(e.data.op,e.data.x,e.data.y)
 });
 open(conf.gpu!==false).catch(failure);
})();
