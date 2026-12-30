// A single-eye photographic backdrop for the *browser* only.
// The native models remain freestanding and transparent in Shared Space.
(function(){
  const original=studio;
  // Browser-only equivalent of the native spit. A pointer drags in a
  // camera-facing plane. PICO uses three-dimensional hand displacement.
  function campPreview(s){
    const {carrier,roll,states}=s.roast;
    const {T,camera,clamp}=s;
    const canvas=document.querySelector('canvas'),ray=new T.Raycaster();
    const v=(...a)=>new T.Vector3(...a);
    const target=[new T.Box3(v(-.476,-.239,-.235),v(.476,.239,.235)),
      new T.Box3(v(.441,-.131,-.136),v(1.596,.131,.136))];
    const screen=new T.Plane(),toLocal=new T.Matrix4();
    let dose,pressed=null,side,rotation,flip,ready,lift,lastStage=-1;
    const ease=t=>t*t*(3-2*t);
    function locate(x,y,z){
      carrier.position.set(clamp(x,-.904,.50),clamp(y,1.756,2.521),clamp(z,.113,1.241));
    }
    function restart(){
      pressed=null;side=0;rotation=0;flip=0;ready=false;lift=0;
      dose=[0,0];
      locate(.154,1.794,.704)
    }
    function turn(){
      if(ready)return restart();
      if(flip>0&&!s.state.frozen)return;
      if(!flip)side=1-side;
      flip=s.state.frozen?0:.427;
      rotation=side*Math.PI
    }
    const sync=s.sync,draw=s.draw,release=s.release;
    restart();
    s.sync=function(st,old){
      sync?.(st,old);
      if(st.spit!==old.spit){restart();lastStage=-1}
      if(st.spit && st.turn!==old.turn)turn()
    };
    s.draw=function(t,dt,...rest){
      draw(t,dt,...rest);
      carrier.visible=!!s.state.spit;
      if(!carrier.visible)return;
      const p=carrier.position;
      const a=clamp(dt||0,0,.117);
      if(flip>0)flip=Math.max(0,flip-a);
      if(ready && !pressed && lift<1){
        lift=Math.min(1,lift+1.66*a);
        const k=ease(lift);
        p.y=Math.max(p.y,1.756+.586*k);
        p.z=Math.max(p.z,.653+.392*k)
      }
      carrier.rotation.set(0,-.499-.168*(p.z-.704),.156-.078*(p.y-1.794),'YXZ');
      roll.rotation.x=flip>0?Math.PI*(1-side+ease(1-flip/.427)):rotation;
      const h=(1-ease(clamp((p.y-1.802)/.562)))*(1-ease(clamp((Math.hypot(p.x,p.z)-.65)/.554)))*[.599,1,1.461][s.state.heat??1];
      const c=Math.cos(roll.rotation.x),i=c<0?1:0;
      if(!ready&&h>.019)dose[i]=Math.min(1,dose[i]+a*h*Math.abs(c)/4.384);
      for(let k=0;k<2;k++){
        const j=Math.min(7,Math.floor(dose[k]*7+.0001));
        states[k].forEach((n,level)=>n.visible=j===level)
      }
      ready=dose.every(x=>x>=.99999);
      const stage=ready?4:h<.019?0:dose[side]>=.99999?3:dose[side]>.4285?2:1;
      if(stage!==lastStage){
        lastStage=stage;
        parent.postMessage({event:'roast',id:111,stage},'*')
      }
    };
    function project(e){
      ray.setFromCamera(new T.Vector2(e.clientX/innerWidth*2-1,1-e.clientY/innerHeight*2),camera);
      return ray.ray
    }
    function handle(e){
      if(!s.state.spit||!carrier.visible)return;
      const id=e.pointerId;
      if(e.type==='pointerdown'){
        if(pressed || e.button!==0)return;
        const r=project(e);
        carrier.updateWorldMatrix(true,false);
        toLocal.copy(carrier.matrixWorld).invert();
        const local=r.clone().applyMatrix4(toLocal);
        if(!target.some(box=>local.intersectsBox(box)))return;
        screen.setFromNormalAndCoplanarPoint(camera.getWorldDirection(v()),carrier.getWorldPosition(v()));
        const hit=r.intersectPlane(screen,v());
        if(!hit)return;
        pressed={id,x:e.clientX,y:e.clientY,start:carrier.position.clone(),hit,t:e.timeStamp};
        canvas.setPointerCapture(id)
      }
      if(!pressed || pressed.id!==id)return;
      e.stopImmediatePropagation();
      if(e.type==='pointermove'){
        const p=project(e).intersectPlane(screen,v());
        if(!p)return;
        if(Math.hypot(e.clientX-pressed.x,e.clientY-pressed.y)>4)pressed.moved=true;
        if(!pressed.moved)return;
        p.sub(pressed.hit).add(pressed.start);
        locate(p.x,p.y,p.z);
        if(ready)lift=1
      }else if(e.type!=='pointerdown'){
        if(e.type==='pointerup'&&!pressed.moved&&e.timeStamp-pressed.t<476)turn();
        pressed=null
      }
      if(s.state.frozen)window.updateState({})
    }
    const events=['pointerdown','pointermove','pointerup','pointercancel','lostpointercapture'];
    for(const k of events)canvas.addEventListener(k,handle,true);
    s.release=()=>{
      for(const k of events)canvas.removeEventListener(k,handle,true);
      release?.()
    }
  }
  const colors={
    111:[0x121421,0x483034,0x261b1a,0x120f17],
    112:[0x091a2a,0x22546c,0x133845,0x071017],
    113:[0x8b9896,0xe9e6d9,0xdbd7c6,0x7e8383],
    114:[0x020718,0x112a47,0x0d1935,0x030513],
    115:[0x15405e,0x53839a,0x355b6c,0x0e2535],
    116:[0x030719,0x132441,0x0b1427,0x030414],
    117:[0xb9cce4,0xfff1e9,0xffefe5,0xd5b9c1],
    118:[0x396683,0xa4e1ea,0x86bccb,0x406f82]
  };
  const night=[0x050a1a,0x253d5e,0x1b2d4d,0x040d1b];
  studio=function(T,id,vol,initial){
    const s=original(T,id,vol,initial);
    if(!vol)return s;
    if(id===111&&s.roast)campPreview(s);
    if(id===118&&s.puffin)islandPreview(s);
    if(id===113&&initial.season===0)orchardPreview(s);
    const shades=colors[id];
    if(id===113&&initial.season===3)shades.splice(0,4,0x667c92,0xd9e1e9,0xafbfd0,0x637487);
    const ink=hex=>new T.Color(hex).convertLinearToSRGB();
    const t={aspect:{value:1},dusk:{value:0},speckle:{value:id===114||id===116?1:0},warm:{value:id===111?1:0}};
    for(let i=0;i<4;i++){t['c'+i]={value:ink(shades[i])};t['n'+i]={value:ink(night[i])}}
    const vs='varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,1.,1.);}';
    const fs=`
      varying vec2 vUv;
      uniform float aspect,dusk,speckle,warm;
      uniform vec3 c0,c1,c2,c3,n0,n1,n2,n3;
      float hash(vec2 u){vec3 p=fract(u.xyx*vec3(.4173,.3169,.4071));p+=dot(p,p.yzx+17.43);return fract((p.x+p.y)*p.z);}
      void main(){
        vec2 p=(vUv-.5)*vec2(aspect,1.);
        float f=clamp(1.-length((p-vec2(-.09,.016))*vec2(.914,1.14)),0.,1.);
        vec3 col=mix(mix(c3,n3,dusk),mix(c0,n0,dusk),vUv.y);
        col=mix(col,mix(c1,n1,dusk),smoothstep(-.154,.966,f));
        float rim=smoothstep(-.49,-.174,p.y);
        col=mix(mix(mix(c3,n3,dusk),mix(c2,n2,dusk),clamp(.891-.514*p.x*p.x,0.,1.)),col,rim);
        if(warm>.5)col+=vec3(.354,.109,.018)*exp(-4.0*length(vec2(p.x,p.y+.09)));
        if(speckle+dusk>0.){
          vec2 cell=p*74.;
          float n=hash(floor(cell)),lum=smoothstep(.964,1.,n);
          float q=length(fract(cell)-.5-.32*vec2(hash(floor(cell)+9.)-.5,hash(floor(cell)+23.)-.5));
          col+=vec3(.62,.781,1.)*lum*(1.-smoothstep(.014,.101,q))*(.35+.366*vUv.y);
        }
        col+=.012*(hash(gl_FragCoord.xy)-.5);
        gl_FragColor=vec4(col,1.);
      }
    `;
    const m=s.shader(s.scene,new T.PlaneGeometry(2,2),vs,fs,t,{depthTest:false,depthWrite:false});
    m.renderOrder=-500;m.frustumCulled=false;
    const draw=s.draw;
    s.draw=function(...args){
      t.aspect.value=s.view.aspect;
      t.dusk.value=s.state.night?1:0;
      draw.apply(s,args)
    };
    return s
  }
})();
