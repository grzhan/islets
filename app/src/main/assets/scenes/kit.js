// Coordinates are right handed, Y up. Named pivots survive both the WebGL
// draw-call merge and the offline glTF bake for the native spatial containers.
const scenes = Object.create(null);
// Matching sky shaders for the two home cards. Preserve the original terrain
// and floor in the lower part of the frame, even with a theme equipped.
function homeSky(wgsl){
 const body=`
   if(style<.5){return base;}
   vec2 st=vec2((uv.x-.5)*ratio,uv.y);
   float y=uv.y;
   vec3 night=mix(vec3(.19,.26,.52),vec3(.035,.052,.186),smoothstep(.24,1.,y));
   vec2 field=st*29.;
   vec2 cell=floor(field);
   float noise=fract(sin(dot(cell,vec2(35.71,93.567)))*315.43);
   float shine=.5+.5*cos(1.23*t+79.*noise);
   float radius=length(fract(field)-vec2(.5));
   float stars=step(.886,noise)*(.37+.63*shine)*(1.-smoothstep(.0,.09+.053*noise,radius));
   night+=stars*vec3(.99,.91,.73);
   if(style<1.5){
     vec2 offset=vec2((uv.x-.232)*ratio,y-.789);
     float r=length(offset);
     float crescent=smoothstep(.071,.076,length(offset-vec2(.032,.017)))*(1.-smoothstep(.069,.074,r));
     vec3 sky=night+vec3(.23,.15,.08)*exp(-14.*r)+vec3(.98,.83,.56)*crescent;
     return mix(base*vec3(.54,.64,.84),sky,smoothstep(.18,.51,y));
   }
   if(style<2.5){
     vec3 pink=mix(vec3(1.,.899,.789),vec3(.987,.64,.747),smoothstep(.34,.96,y));
     float light=exp(-8.*length(st-vec2(-.284,.766)));
     return mix(base*vec3(1.,.97,.924),pink+vec3(.11,.34,.28)*light,smoothstep(.27,.81,y));
   }
   float x=st.x;
   float arc=y-.647-.093*sin(6.*x+.38*t)-.045*sin(11.3*x-.227*t);
   float ray=.626+.197*sin(119.*x+1.55*t)+.13*sin(211.*x+.95*t);
   float glow=exp(-abs(arc)*7.4)*(.23+.77*smoothstep(-.051,.01,arc));
   float wave=.5+.5*sin(5.63*x+.88*t+2.36*y);
   vec3 aurora=mix(vec3(.483,.23,.994),vec3(.059,.977,.756),wave);
   vec3 polar=night*vec3(.571,.72,.881)+aurora*glow*ray;
   return mix(base*vec3(.52,.63,.777),polar,smoothstep(.13,.493,y));
 `;
 if(!wgsl)return 'vec3 homeSky(vec3 base,vec2 uv,float ratio,float t,float style){'+body+'}';
 return 'fn homeSky(base:vec3f,uv:vec2f,ratio:f32,t:f32,style:f32)->vec3f{'+body
   .replace(/\b(float|vec2|vec3) (\w+)=/g,'var $2=').replace(/\bvec([23])\(/g,'vec$1f(')+'}';
}

// This small lantern stays beside the main model as the player turns it.
// The written wish never leaves native storage or enters the scene page.
function homeAtmosphere(k,tree){
 const {camera,root,state,view,group,oval,ring,turn,stick,sin,cos,PI,tau,rgb,patch,smoothJoin,pow,max}=k;
 const lamp=group(root,'WishLantern');
 lamp.userData.skipShadow=true;
 const silk=0xf14622,brass=0xffbc45;
 stick(lamp,[0,.18,0],[0,.947,0],.009,.009,brass,3);
 // A single fluted silk shell. Its ribs and gilded trim follow the profile
 // exactly, so swaying never exposes gaps or intersections.
 const radius=q=>.091+.107*pow(max(0,1-q*q),.727);
 const paper=patch(lamp,80,28,(u,v)=>{
   const a=u*tau,q=2*v-1,rib=.5+.5*cos(10*a);
   const r=radius(q)-.009*pow(rib,3)*(1-q*q);
   const w=pow(1-q*q,1.48)*(.175+.49*(1-rib)+.31*max(0,cos(a+.426)));
   const col=rgb(0x991021,0xff5c20,.16+.82*(1-q*q));
   col.lerp(k.color(0xffdd6a),w*w*.85);
   return [r*sin(a),q*.153,r*cos(a),col]
 },0xffffff,2);
 smoothJoin(paper,80,28);
 for(const j of [-1,1]){
   const cap=turn(lamp,0,.153*j,0,[[.107,-.005],[.114,.002],[.11,.014],[.083,.019],[.072,.034],[0,.038]],brass,3,28);
   if(j<0)cap.rotation.x=PI;
   ring(lamp,0,.099*j,0,radius(.099/.153),.006,0xffdb74,3,48);
   ring(lamp,0,.117*j,0,radius(.117/.153),.004,brass,3,48)
 }
 oval(lamp,0,-.213,0,.036,.035,.036,brass,3,14);
 for(let i=0;i<8;i++){
   const a=i*PI/4;
   stick(lamp,[.014*sin(a),-.228,.014*cos(a)],[.036*sin(a),-.365+.012*cos(3*a),.036*cos(a)],.012,.009,i%2?silk:0xd9232c,1,7)
 }
 ring(lamp,0,-.253,0,.025,.007,brass,3,14);
 const petals=Array.from({length:17},(_,i)=>{
   const p=group(root,'Blossom'+i);
   p.userData.skipShadow=true;
   for(const j of [-1,1]){
     oval(p,.013*j,0,0,.024,.047,.009,i%3?0xff95ac:0xffd1de,1,9).rotation.z=-.371*j
   }
   return p
 });
 const scale=tree?1.37:1;
 const horizon=state.horizon?isleHorizon(k,state.horizon):null;
 function place(p,x,y,depth){
   const span=Math.tan(camera.fov*PI/360)*depth;
   p.position.set(x*span*view.aspect,y*span,-depth).applyQuaternion(camera.quaternion).add(camera.position);
   p.quaternion.copy(camera.quaternion)
 }
 return t=>{
   horizon?.(t);
   lamp.visible=!!state.lantern;
   if(lamp.visible){
     place(lamp,.768+.027*sin(t*1.3),.644+.026*cos(t*1.63),tree?6.47:3.99);
     lamp.scale.setScalar(scale);
     lamp.rotateZ(.095*sin(t*1.27))
   }
   for(const [i,p] of petals.entries()){
     p.visible=state.skyStyle===2;
     if(!p.visible)continue;
     const drift=(t*(.087+.011*(i%4))+i*.618034)%1;
     const x=-.97+1.94*(i*.381966%1)+.12*sin(i+t*.916)+.21*drift;
     place(p,x,1.1-2.2*drift,tree?7+i%5:4+i%4);
     p.scale.setScalar(scale*(.67+.151*(i%5)));
     p.rotateZ(t*1.84+i);p.rotateX(t*3.281+i*.98)
   }
 }
}

function studio(T,id,volume,initial={}) {
  let seed=id*4591+523;
  const rnd=()=>{ seed=(Math.imul(seed,1664525)+1013904223)>>>0;return seed/4294967296 };
  const {PI,sin,cos,abs,pow,sqrt,max,min}=Math, tau=2*PI;
  const clamp=(x,lo=0,hi=1)=>max(lo,min(hi,x));
  const vec=(...a)=>new T.Vector3(...a), color=c=>c?.isColor?c:new T.Color(c);
  const rgb=(a,b,n)=>color(a).clone().lerp(color(b),clamp(n));
  const scene=new T.Scene(), root=new T.Group();
  scene.add(root);
  const camera=new T.PerspectiveCamera(36,2,.025,130);
  // Some interactive scenes use the same engraved surface charts as the native bake.
  const useCharts=volume||scenes[id].engraved;
  const state={...initial}, view={yaw:0,pitch:0,zoom:1,aspect:2,drag:0,time:0};
  function group(parent=root,name='',x=0,y=0,z=0){
    const g=new T.Group();g.name=name;parent.add(g);g.position.set(x,y,z);return g
  }
  const sourceMaterials=new Map();
  function material(c,k=0) {
    if(c?.isMaterial)return c;
    const key=typeof c=='number'||typeof c=='string'?c+'_'+k:null;
    if(key && sourceMaterials.has(key))return sourceMaterials.get(key);
    const m=k===2?new T.MeshBasicMaterial({color:c,side:T.DoubleSide}):
      new T.MeshPhongMaterial({color:c,shininess:[9,48,0,72,24,17,64,6,11,19,15,58,74][k],specular:[0x101010,0x3b3b3b,0,0x999592,0x627887,0x352e27,0x646c80,0x080808,0x141414,0x211b15,0x16151a,0x485363,0x6f8391][k],side:T.DoubleSide,flatShading:k===4});
    m.userData.finish=k;
    if(key)sourceMaterials.set(key,m);
    return m
  }
  function mesh(parent,geo,c,k=0,x=0,y=0,z=0){
    const m=new T.Mesh(geo,material(c,k));parent.add(m);m.position.set(x,y,z);return m
  }
  // Keep tiny details cheap, reserve dense silhouettes for objects near the eye.
  function segments(n,r){
    const budget=r>=.74?80:r>=.42?60:r>=.25?40:r>=.14?28:r>=.075?20:r>=.04?14:10;
    return n>=budget?n:max(n,min(budget,Math.ceil(.78*n+budget*.53)))
  }
  function oval(parent,x,y,z,a,b,d,c,k=0,n=16){
    const detail=segments(n,max(a,b,d));
    const m=mesh(parent,new T.SphereGeometry(1,detail,max(5,Math.round(.56*detail))),c,k,x,y,z);
    m.scale.set(a,b,d);return m
  }
  // A face grid with its internal rows concentrated at the edges. The normals
  // from the rounded core agree even where Three splits vertices at UV seams.
  function box(parent,x,y,z,w,h,d,c,k=0,r=min(.036,min(w,h,d)*.15),q=r>.013?2:1){
    r=min(w*.499,h*.499,d*.499,r);
    if(r<.002)return mesh(parent,new T.BoxGeometry(w,h,d),c,k,x,y,z);
    const count=2*q+1,unit=1/count;
    const g=new T.BoxGeometry(2,2,2,count,count,count);
    const {position:p,normal:n}=g.attributes;
    const core=vec(w/2-r,h/2-r,d/2-r),pos=vec(),dir=vec(),off=vec();
    function offset(v){
      return Math.sign(v)*Math.tan(PI/4*max(0,(abs(v)-unit)/(1-unit)))
    }
    for(let i=0;i<p.count;i++){
      pos.fromBufferAttribute(p,i);
      dir.set(offset(pos.x),offset(pos.y),offset(pos.z)).normalize();
      off.set(Math.sign(pos.x)*core.x,Math.sign(pos.y)*core.y,Math.sign(pos.z)*core.z);
      off.addScaledVector(dir,r);
      p.setXYZ(i,off.x,off.y,off.z);n.setXYZ(i,dir.x,dir.y,dir.z)
    }
    return mesh(parent,g,c,k,x,y,z)
  }
  function turn(parent,x,y,z,profile,c,k=0,n=64){
    const pts=profile.map(([r,b])=>new T.Vector2(r,b));
    return mesh(parent,new T.LatheGeometry(pts,n),c,k,x,y,z)
  }
  function cyl(parent,x,y,z,top,bot,h,c,k=0,n=20,r=0){
    const detail=segments(n,max(top,bot));
    r=min(.49*h,.75*min(top,bot),r);
    if(r<=.0001)return mesh(parent,new T.CylinderGeometry(top,bot,h,detail),c,k,x,y,z);
    const profile=[[0,-h/2]];
    for(let j=0;j<=4;j++){
      const a=PI*.125*j;
      profile.push([bot-r+sin(a)*r,-h/2+r*(1-cos(a))])
    }
    for(let j=0;j<=4;j++){
      const a=PI*.125*j;
      profile.push([top-r+cos(a)*r,h/2-r*(1-sin(a))])
    }
    profile.push([0,h/2]);
    return turn(parent,x,y,z,profile,c,k,detail)
  }
  function ring(parent,x,y,z,r,t,c,k=1,n=32,q=7){
    const b=mesh(parent,new T.TorusGeometry(r,t,max(q,t>.055?14:t>.018?10:7),segments(n,r)),c,k,x,y,z);
    b.rotation.x=PI/2;return b
  }
  function stick(parent,a,b,r1,r2,c,k=0,sides=10){
    const dir=vec(...b).sub(vec(...a)),mid=vec(...a).add(vec(...b)).multiplyScalar(.5);
    const m=cyl(parent,mid.x,mid.y,mid.z,r2,r1,dir.length(),c,k,sides);
    m.quaternion.setFromUnitVectors(vec(0,1,0),dir.normalize());return m
  }
  function arc(parent,pts,r,c,k=0,n=12,q=6){
    const curve=new T.CatmullRomCurve3(pts.map(v=>vec(...v)));
    return mesh(parent,new T.TubeGeometry(curve,max(n,pts.length*3-1),r,max(q,r>.054?18:r>.021?11:7),false),c,k)
  }
  // Reconcile normals on a periodic patch without welding away texture seams.
  function smoothJoin(m,I,J,rows=true,poles=false){
    const g=m.geometry,n=g.attributes.normal,v=vec(),w=vec();
    function join(offset,step,count){
      v.set(0,0,0);
      for(let t=0;t<count;t++)v.add(w.fromBufferAttribute(n,offset+step*t));
      v.normalize();
      for(let t=0;t<count;t++)n.setXYZ(offset+step*t,v.x,v.y,v.z)
    }
    if(rows){
      for(let j=0;j<=J;j++)join(j,I*(J+1),2);
      if(poles){join(0,J+1,I+1);join(J,J+1,I+1)}
    }else{
      for(let i=0;i<=I;i++)join(i*(J+1),J,2);
      if(poles){join(0,1,J+1);join(I*(J+1),1,J+1)}
    }
    return m
  }
  // Parallel transported rings follow the centreline, including tight curls
  // and inflection points. Vary the radius, color or cross-section along it.
  function sweep(parent,pts,r,c,k=0,n=24,q=12,shape){
    const curve=new T.CatmullRomCurve3(pts.map(v=>vec(...v)));
    const frames=curve.computeFrenetFrames(n,false),line=curve.getSpacedPoints(n),p=vec();
    const varying=typeof c==='function';
    const m=patch(parent,n,q,(u,v,i)=>{
      const a=v*tau,rad=typeof r==='function'?r(u,a):r;
      const [x,y]=shape?shape(u,a,rad):[cos(a)*rad,sin(a)*rad];
      p.copy(line[i]).addScaledVector(frames.normals[i],x).addScaledVector(frames.binormals[i],y);
      return [p.x,p.y,p.z,varying?c(u,a):null]
    },varying?0xffffff:c,k,true);
    return smoothJoin(m,n,q,false)
  }

  function patch(parent,I,J,fn,c,k=0,back=false) {
    const count=(I+1)*(J+1);
    const xyz=new Float32Array(3*count),uv=new Float32Array(2*count);
    const idx=count>65535?new Uint32Array(6*I*J):new Uint16Array(6*I*J);
    let colors,channels=-1,offset=0;
    for(let i=0;i<=I;i++)for(let j=0;j<=J;j++){
      const u=i/I,v=j/J,a=i*(J+1)+j;
      const p=fn(u,v,i,j),size=p[3]==null?0:p[4]==null?3:4;
      xyz[3*a]=p[0];xyz[3*a+1]=p[1];xyz[3*a+2]=p[2];
      uv[2*a]=u;uv[2*a+1]=v;
      if(channels===-1){
        channels=size;
        if(channels)colors=new Float32Array(channels*count)
      }
      if(size!==channels||(!size&&p[4]!=null))throw Error('Incomplete vertex pigment');
      if(size){
        const h=color(p[3]),o=a*size;
        colors[o]=h.r;colors[o+1]=h.g;colors[o+2]=h.b;
        if(size===4)colors[o+3]=clamp(p[4])
      }
      if(i<I&&j<J){
        const b=a+J+1;
        idx[offset++]=a;idx[offset++]=back?a+1:b;idx[offset++]=back?b:a+1;
        idx[offset++]=a+1;idx[offset++]=back?b+1:b;idx[offset++]=back?b:b+1
      }
    }
    const g=new T.BufferGeometry();
    g.setIndex(new T.BufferAttribute(idx,1));
    g.setAttribute('position',new T.BufferAttribute(xyz,3));
    if(useCharts)g.userData.grid=[J+1,I+1];
    g.setAttribute('uv',new T.BufferAttribute(uv,2));
    g.computeVertexNormals();
    const m=mesh(parent,g,c,k);
    if(colors){
      g.setAttribute('color',new T.BufferAttribute(colors,channels));
      m.material=m.material.clone();m.material.vertexColors=true
    }
    return m
  }

  function rock(parent,x,y,z,a,b,d,c,detail=0) {
    const size=max(a,b,d),phase=rnd()*tau;
    const I=(size<.027?7:size<.07?9:size<.132?12:size<.23?15:22)+detail*6,J=Math.ceil(I*.55);
    const round=x=>Math.sign(x)*pow(abs(x),.873);
    const varying=typeof c==='function';
    const o=patch(parent,I,J,(u,v)=>{
      const l=tau*u,t=PI*v,p=sin(l)*sin(t),q=-cos(t),r=cos(l)*sin(t);
      const deform=1+.077*sin(3.7*p+2.1*q+phase)*cos(4.1*r+phase)+.042*sin(5.3*r-4.8*q+phase);
      const y=round(q)*deform+.05*p-.09*r;
      return [(round(p)*deform+.19*q-.12*r),y,round(r)*deform+.073*q,varying?c(p,q,r,deform):null]
    },varying?0xffffff:c);
    smoothJoin(o,I,J,true,true);
    o.position.set(x,y,z);o.rotation.y=phase;o.scale.set(a,b,d);return o
  }

  // Smooth union of ellipsoids around a common core. All lobes overlap
  // the core, so a radial bisection gives one continuous, weldable shell.
  // Use for cumulus, vapor and soft little puffs without internal surfaces.
  function cluster(parent,lobes,tint,mat=0xffffff,n=48,h=24,soft=.26){
    const prepared=lobes.map(([x,y,z,w,b,d])=>[x,y,z,1/(w*w),1/(b*b),1/(d*d)]);
    const bound=max(...lobes.map(([x,y,z,w,b,d])=>Math.hypot(x,y,z)+max(w,b,d)))+soft;
    function field(x,y,z){
      let best=8;
      for(let i=0;i<prepared.length;i++){
        const a=prepared[i],dx=x-a[0],dy=y-a[1],dz=z-a[2];
        const f=dx*dx*a[3]+dy*dy*a[4]+dz*dz*a[5]-1;
        const blend=max(0,soft-abs(best-f));
        best=min(best,f)-blend*blend/(4*soft)
      }
      return best
    }
    const body=patch(parent,n,h,(u,v)=>{
      const a=u*tau,b=v*PI,l=sin(a)*sin(b),m=-cos(b),r=cos(a)*sin(b);
      let lo=0,hi=bound;
      for(let j=0;j<13;j++){
        const d=(lo+hi)*.5;
        if(field(l*d,m*d,r*d)>0)hi=d;else lo=d
      }
      const x=l*lo,y=m*lo,z=r*lo;
      return [x,y,z,...tint(x,y,z)]
    },mat);
    return smoothJoin(body,n,h,true,true)
  }

  // A softly fading emissive halo viewed from any angle. Concentric
  // layers share one transparent mesh and one draw call. Adjacent bands
  // meet at a pole, so the thin links between shells have zero area.
  function aura(parent,x,y,z,r,c,intensity,inner=0,layers=7,segments=12){
    const mat=new T.MeshBasicMaterial({side:T.DoubleSide,transparent:true,
      depthWrite:false,color:0xffffff,opacity:.966});
    mat.userData.finish=2;
    const n=segments,h=max(4,Math.round(segments*.52)),width=(h+1)*layers-1;
    const hue=color(c);
    const m=patch(parent,n,width,(u,v,i,j)=>{
      const layer=Math.floor(j/(h+1)),t=(layer+.288)/layers;
      const a=tau*u,b=PI*(j%(h+1))/h,rad=r*(inner+(1-inner)*t);
      const alpha=(1-t)**1.16*intensity/layers;
      return [rad*sin(b)*sin(a),rad*(layer%2===0?1:-1)*cos(b),rad*sin(b)*cos(a),hue,alpha]
    },mat,2);
    smoothJoin(m,n,width);
    m.position.set(x,y,z);m.renderOrder=10;
    return m
  }

  function previewLight(parts){
    // Cache only the alternate color stream in the browser preview. Native
    // glTF has two atlases and a matching alternate node prepared by the baker.
    let previous=false,pairs;
    function changeLight(night){
      if(night===previous)return;
      if(!pairs){
        root.updateMatrixWorld(true);
        const p=vec(),n=vec(),c=color(0xffffff);
        pairs=[];
        for(const part of parts)part.traverse(m=>{
          if(!m.isMesh)return;
          const g=m.geometry,src=g.attributes;
          const day=src.color,dusk=day.clone();
          const normal=new T.Matrix3().getNormalMatrix(m.matrixWorld);
          for(let i=0;i<day.count;i++){
            p.fromBufferAttribute(src.position,i).applyMatrix4(m.matrixWorld);
            n.fromBufferAttribute(src.normal,i).applyNormalMatrix(normal);
            const col=part.userData.relight(p,n,c.fromBufferAttribute(day,i),m.material.userData.finish);
            dusk.setXYZ(i,col.r,col.g,col.b)
          }
          pairs.push({g,day,dusk})
        })
      }
      for(const {g,day,dusk} of pairs)g.setAttribute('color',night?dusk:day);
      previous=night
    }
    return changeLight
  }

  // Procedural RGBA swatches use deterministic noise independent of scene
  // geometry. glTF embeds these exact pixels after baking self-occlusion.
  const tiles=[];
  function mapTile(w,h,paint){
    const data=new Uint8ClampedArray(w*h*4);
    let state=24179;
    const noise=()=>(state=(Math.imul(state,1664525)+1013904223)>>>0)/4294967296;
    for(let j=0;j<h;j++)for(let i=0;i<w;i++){
      const p=paint((i+.5)/w,(j+.5)/h,noise);
      const n=4*(j*w+i);
      data[n]=p[0];data[n+1]=p[1];data[n+2]=p[2];data[n+3]=255*(p[3]??1)
    }
    const t=new T.DataTexture(new Uint8Array(data.buffer),w,h,T.RGBAFormat);
    t.colorSpace=T.SRGBColorSpace;t.minFilter=t.magFilter=T.LinearFilter;t.needsUpdate=true;
    tiles.push(t);
    return t
  }

  // A monochrome layer sampled more finely than the mesh. The volume
  // baker multiplies it into both colour atlases. Browser previews pack it
  // once per batch so the material can still switch day and night colours.
  function etch(m,step,sample){
    const grid=m.geometry.userData.grid;
    if(!grid||step<2)return m;
    const w=(grid[0]-1)*step+1,h=(grid[1]-1)*step+1;
    const ink=new Uint8ClampedArray(w*h);
    for(let y=0;y<h;y++)for(let x=0;x<w;x++){
      ink[y*w+x]=160*sample(y/(h-1),x/(w-1),x,y)
    }
    grid.push({step,ink});
    return m
  }
  function emboss(geo,mat,charts){
    const tilesToPack=[];
    for(const [base,n,m,detail] of charts)if(detail){
      const {step,ink}=detail;
      tilesToPack.push({base,n,m,step,ink,w:(n-1)*step+1,h:(m-1)*step+1})
    }
    if(!tilesToPack.length)return;
    const area=tilesToPack.reduce((a,t)=>a+(t.w+4)*(t.h+4),0);
    const width=2**Math.ceil(Math.log2(max(128,sqrt(area),...tilesToPack.map(t=>t.w+4))));
    let x=0,y=6,row=0;
    tilesToPack.sort((a,b)=>b.h-a.h||b.w-a.w);
    for(const t of tilesToPack){
      if(x+t.w+4>width){x=0;y+=row;row=0}
      t.x=x+2;t.y=y+2;x+=t.w+4;row=max(row,t.h+4)
    }
    const height=2**Math.ceil(Math.log2(y+row));
    const data=new Uint8Array(width*height*4).fill(160);
    const uv=new Float32Array(geo.attributes.position.count*2);
    for(const t of tilesToPack){
      for(let v=-2;v<t.h+2;v++)for(let u=-2;u<t.w+2;u++){
        const value=t.ink[clamp(v,0,t.h-1)*t.w+clamp(u,0,t.w-1)];
        const j=4*((t.y+v)*width+t.x+u);
        data[j]=data[j+1]=data[j+2]=value;data[j+3]=255
      }
      for(let j=0;j<t.m;j++)for(let i=0;i<t.n;i++){
        const off=2*(t.base+j*t.n+i);
        uv[off]=(t.x+.5+i*t.step)/width;uv[off+1]=(t.y+.5+j*t.step)/height
      }
    }
    for(let i=3;i<data.length;i+=4)data[i]=255;
    const texture=new T.DataTexture(data,width,height,T.RGBAFormat);
    texture.minFilter=texture.magFilter=T.LinearFilter;
    texture.needsUpdate=true;tiles.push(texture);
    geo.setAttribute('uv',new T.Float32BufferAttribute(uv,2));
    mat.map=texture;mat.color.multiplyScalar(255/160)
  }
  function dir(col,intensity,x,y,z){
    const l=new T.DirectionalLight(col,intensity);l.position.set(x,y,z);scene.add(l);return l
  }

  function lights(power=1,sky=0xfff9ef,ground=0xad91a4) {
    const fill=new T.HemisphereLight(sky,ground,1.54*power);
    scene.add(fill);
    dir(0xfff2d4,2.16*power,-3,5,4);
    dir(0xe6f6ff,1.27*power,3,3,-4);
    return fill
  }
  function shader(parent,geo,vs,fs,uniforms,extra={}){
    const mat=new T.ShaderMaterial({vertexShader:vs,fragmentShader:fs,uniforms,...extra});
    mat.userData.live=true;return mesh(parent,geo,mat)
  }
  const plain='varying vec2 vUv;void main(){vUv=uv;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}';
  function backdrop(fragment,uniforms={}){
    if(volume)return;
    const bg=shader(scene,new T.PlaneGeometry(2,2),
      'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,1.,1.);}',
      'varying vec2 vUv;uniform float uT;uniform float aspect;'+fragment,uniforms,{depthTest:false,depthWrite:false});
    bg.frustumCulled=false;bg.renderOrder=-500;return bg
  }
  function shade(parent,x,y,z,w,d,opacity=.28,tint=0x281936) {
    if(volume)return;
    const m=shader(parent,new T.PlaneGeometry(w,d),plain,
      'varying vec2 vUv;uniform vec3 tint;uniform float o;void main(){float q=1.-smoothstep(.08,1.,length(2.*vUv-1.));gl_FragColor=vec4(tint,o*q*q);}',
      {tint:{value:color(tint)},o:{value:opacity}},{transparent:true,depthWrite:false});
    m.position.set(x,y,z);m.rotation.x=-PI/2;m.renderOrder=-2
  }
  function orbit(target,r,yaw,pitch,fov=36) {
    camera.fov=fov;camera.position.set(target[0]+r*sin(yaw)*cos(pitch),target[1]+r*sin(pitch),target[2]+r*cos(yaw)*cos(pitch));
    camera.lookAt(...target);camera.updateProjectionMatrix()
  }
  // The volume exporter can keep shared vertices on these regular grids
  // and bake local color and occlusion into one texel per sample.
  function charts(g,base,out){
    const grid=g.userData.grid,p=g.parameters;
    if(grid){out.push([base,...grid]);return}
    if(!p)return;
    switch(g.type){
      case 'SphereGeometry':out.push([base,p.widthSegments+1,p.heightSegments+1]);break;
      case 'TorusGeometry':out.push([base,p.tubularSegments+1,p.radialSegments+1]);break;
      case 'TubeGeometry':out.push([base,p.radialSegments+1,p.tubularSegments+1]);break;
      case 'LatheGeometry':out.push([base,p.points.length,p.segments+1]);break;
      case 'CylinderGeometry':out.push([base,p.radialSegments+1,p.heightSegments+1]);break;
      case 'BoxGeometry':{
        let start=base;
        const w=p.widthSegments+1,h=p.heightSegments+1,d=p.depthSegments+1;
        for(const [a,b] of [[d,h],[d,h],[w,d],[w,d],[w,h],[w,h]]){
          out.push([start,a,b]);start+=a*b
        }
      }
    }
  }
  // Count first, then fill final buffers in place. Each joint has one
  // fixed inverse transform. Do not retain a second set of growing JS
  // arrays or repeatedly copy the same matrix for every vertex.
  function batch(node) {
    const sets=new Map();
    function collect(o) {
      for(const m of o.children){
        if(m.name){batch(m);continue}
        if(m.isGroup){collect(m);continue}
        if(!m.isMesh||m.material.userData.live||m.material.map||m.material.transparent||m.material.userData.finish==null||m.geometry.attributes.color?.itemSize===4)continue;
        const k=m.material.userData.finish;
        let b=sets.get(k);
        if(!b){
          b={meshes:[],vertices:0,indices:0};
          sets.set(k,b)
        }
        const g=m.geometry,n=g.attributes.position.count;
        b.vertices+=n;b.indices+=g.index?g.index.count:n;
        b.meshes.push(m)
      }
    }
    collect(node);

    const inv=new T.Matrix4().copy(node.matrixWorld).invert();
    const mat=new T.Matrix4(),norm=new T.Matrix3(),v=vec();
    for(const [k,b] of sets){
      const xyz=new Float32Array(b.vertices*3),normal=new Float32Array(xyz.length);
      const paint=new Float32Array(xyz.length),indices=b.vertices>65535?new Uint32Array(b.indices):new Uint16Array(b.indices);
      const uv=k===7||k===10||k===11||k===12?new Float32Array(b.vertices*2):null;
      const geo=new T.BufferGeometry();
      if(useCharts)geo.userData.charts=[];
      let base=0,offset=0;
      for(const m of b.meshes){
        const g=m.geometry,attr=g.attributes,{position,color:colors}=attr;
        const col=m.material.color,idx=g.index;
        mat.multiplyMatrices(inv,m.matrixWorld);norm.getNormalMatrix(mat);
        if(useCharts)charts(g,base,geo.userData.charts);
        for(let i=0;i<position.count;i++){
          const j=(base+i)*3;
          if(uv&&attr.uv){
            uv[2*(base+i)]=attr.uv.getX(i);
            uv[2*(base+i)+1]=attr.uv.getY(i)
          }
          v.fromBufferAttribute(position,i).applyMatrix4(mat);
          xyz[j]=v.x;xyz[j+1]=v.y;xyz[j+2]=v.z;
          v.fromBufferAttribute(attr.normal,i).applyNormalMatrix(norm);
          normal[j]=v.x;normal[j+1]=v.y;normal[j+2]=v.z;
          if(colors){
            paint[j]=col.r*colors.getX(i);
            paint[j+1]=col.g*colors.getY(i);
            paint[j+2]=col.b*colors.getZ(i)
          }else{
            paint[j]=col.r;paint[j+1]=col.g;paint[j+2]=col.b
          }
        }
        const count=idx?idx.count:position.count;
        for(let j=0;j<count;j++)indices[offset++]=base+(idx?idx.getX(j):j);
        base+=position.count;
        m.parent.remove(m);g.dispose()
      }
      geo.setAttribute('position',new T.BufferAttribute(xyz,3));
      geo.setAttribute('normal',new T.BufferAttribute(normal,3));
      geo.setAttribute('color',new T.BufferAttribute(paint,3));
      geo.setIndex(new T.BufferAttribute(indices,1));
      if(uv)geo.setAttribute('uv',new T.BufferAttribute(uv,2));
      const materialCopy=material(0xffffff,k).clone();
      materialCopy.vertexColors=true;
      if(useCharts&&typeof window!=='undefined')emboss(geo,materialCopy,geo.userData.charts);
      const merged=mesh(node,geo,materialCopy);
      merged.userData.baked=true
    }
    for(const child of node.children.slice())if(child.isGroup&&!child.name&&!child.children.length)node.remove(child)
  }

  const kit={T,scene,root,camera,volume,state,view,id,mapTile,etch,rnd,PI,tau,sin,cos,abs,pow,sqrt,max,min,clamp,vec,color,rgb,group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,turn,smoothJoin,sweep,cluster,aura,previewLight,dir,lights,shader,plain,backdrop,shade,orbit};
  const controller=scenes[id](kit)||{};
  scene.updateMatrixWorld(true);
  batch(root);
  sourceMaterials.clear();
  if(tiles.length){
    const cleanup=controller.release;
    controller.release=function(){
      for(const tile of tiles)tile.dispose();
      tiles.length=0;cleanup?.call(this)
    }
  }
  return {...kit,...controller}
}
