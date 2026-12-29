
// North-up map. Keep the illumination in the observer's frame: dragging
// examines another longitude without changing the requested illuminated area.
scenes[36]=function(k) {
 const {T,camera,state:s,view,root,PI,tau,sin,cos,abs,sqrt,min,max,clamp,vec,shader,backdrop}=k;
 const conf=window.CONFIG;
 const sun=vec();
 const maps=conf.map.map(src=>{
   const m=new T.TextureLoader().load(src,()=>window.redrawScene?.(),undefined,()=>{window.renderState.errors.push('Moon texture')});
   m.wrapS=T.RepeatWrapping;m.colorSpace=T.NoColorSpace;
   return m
 });
 const phase={sun:{value:sun},surface:{value:maps[0]},relief:{value:maps[1]}};
 const sphere=shader(root,new T.SphereGeometry(1,112,76),`
   varying vec3 n;varying vec2 st;
   void main(){
     st=uv;n=normalize(mat3(modelMatrix)*normal);
     gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);
   }
 `,`
   uniform vec3 sun;uniform sampler2D surface,relief;
   varying vec3 n;varying vec2 st;
   void main(){
     vec3 N=normalize(n);
     vec3 tangent=normalize(cross(vec3(0.,1.,0.),N));
     vec3 slope=normalize(cross(N,tangent));
     vec2 delta=vec2(.000975,.001899);
     vec2 grad=vec2(
       texture2D(relief,st+vec2(delta.x,0.)).r-texture2D(relief,st-vec2(delta.x,0.)).r,
       texture2D(relief,st+vec2(0.,delta.y)).r-texture2D(relief,st-vec2(0.,delta.y)).r);
     vec3 bump=normalize(N-(tangent*grad.x+slope*grad.y)*.78);
     float d=dot(N,sun),r=dot(bump,sun);
     float light=smoothstep(-.018,.083,d*.52+r*.48)*(.192+.78*pow(max(0.,.64*d+.36*r),.345));
     vec3 rock=texture2D(surface,st).rgb;
     vec3 albedo=clamp((rock-.56)*1.16+.603,.04,.944);
     vec3 dark=vec3(.057,.073,.11)+albedo*vec3(.059,.072,.097);
     vec3 c=mix(dark,albedo*vec3(1.03,1.019,1.),light);
     gl_FragColor=vec4(c,1.);
   }
 `,phase);
 sphere.userData.gpuDraw=true;
 const u={aspect:{value:1},uT:{value:0},zoom:{value:1}};
 backdrop(`
   uniform float zoom;
   void main(){
     vec2 p=(vUv-.5)*vec2(aspect,1.);
     float d=length(p);
     float r=.404*zoom;
     vec3 c=mix(vec3(.017,.029,.071),vec3(.058,.113,.19),1.-vUv.y);
     c+=vec3(.099,.144,.206)*exp(-11.*abs(d-r));
     vec2 q=p*16.;
     vec2 n=fract(sin(vec2(dot(floor(q),vec2(25.81,34.14)),dot(floor(q),vec2(78.52,6.17))))*5648.223);
     c+=.69*(1.-smoothstep(.011,.028,length(fract(q)-(.2+.6*n))))*pow(n.x,3.);
     gl_FragColor=vec4(c,1.);
   }
 `,u);
 const reset=()=>{view.yaw=0;view.pitch=0;view.zoom=1};
 return {
   still:true,sun,reset,maps,sphere,
   release(){maps.forEach(m=>m.dispose())},
   drag(dx,dy){view.yaw+=dx*tau*.73;view.pitch=clamp(view.pitch+dy*2.5,-1.5,1.5)},
   tap(){if(view.zoom>1.1)reset();else view.zoom=1.76},
   sync(st,prev){if(st.reset!==prev.reset)reset()},
   draw(){
     const fraction=clamp(s.fraction??.637);
     sun.set((s.waxing===false?-1:1)*2*sqrt(fraction*(1-fraction)),0,2*fraction-1);
     sphere.rotation.set(view.pitch,view.yaw-PI*.5,0,'XYZ');
     camera.position.set(0,0,4);camera.lookAt(0,0,0);
     const w=1.236/view.zoom;
     u.aspect.value=view.aspect;u.zoom.value=view.zoom;
     camera.projectionMatrix.makeOrthographic(-w*view.aspect,w*view.aspect,w,-w,.01,10);
     camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert()
   }
 }
};

// The J2000 line endpoints in stars.json are rotated into the observer's
// horizontal coordinates by the same sidereal time as the overhead chart.
scenes[37]=function(k) {
 const {T,root,camera,state:s,view,PI,tau,sin,cos,abs,sqrt,max,min,clamp,vec,shader,group,backdrop}=k;
 const data=window.CONFIG.stars,rad=PI/180,points=[],idx=[],aux=[],uv=[];
 const starVector=(ra,dec)=>vec(cos(dec*rad)*cos(ra*rad),sin(dec*rad),cos(dec*rad)*sin(ra*rad));
 const earth=group(root,'SkySphere');
 const uniform={choice:{value:0},aspect:{value:1},uT:{value:0},elev:{value:0}};
 function stream(){
   const g=new T.BufferGeometry();
   g.setIndex(idx.slice());
   g.setAttribute('position',new T.Float32BufferAttribute(points,3));
   g.setAttribute('uv',new T.Float32BufferAttribute(uv,2));
   g.setAttribute('color',new T.Float32BufferAttribute(aux,3));
   g.computeVertexNormals();
   points.length=aux.length=uv.length=idx.length=0;
   return g
 }
 function quad(a,b,c,d,num,type){
   const j=points.length/3;
   for(const p of [a,b,c,d]){points.push(p.x,p.y,p.z);aux.push(num,type,0)}
   uv.push(-1,-1,1,-1,1,1,-1,1);
   idx.push(j,j+1,j+2,j,j+2,j+3)
 }
 function line(a,b,n,thick,type=0){
   const w=vec().crossVectors(a,b).normalize().multiplyScalar(thick);
   quad(a.clone().sub(w),b.clone().sub(w),b.clone().add(w),a.clone().add(w),n,type)
 }
 function star(a,n) {
   const x=vec().crossVectors(a,vec(0,1,0)).normalize().multiplyScalar(.023);
   const y=vec().crossVectors(a,x);
   quad(a.clone().sub(x).sub(y),a.clone().add(x).sub(y),a.clone().add(x).add(y),a.clone().sub(x).add(y),n,1)
 }
 function layer(parent){
   const m=shader(parent,stream(),`
     attribute vec3 color;
     varying vec3 dir;varying vec2 ref;varying vec2 st;
     void main(){
       vec4 p=modelMatrix*vec4(position,1.);
       ref=color.xy;st=uv;dir=p.xyz;
       gl_Position=projectionMatrix*viewMatrix*p;
     }
   `,`
     varying vec3 dir;varying vec2 ref;varying vec2 st;
     uniform float choice;
     void main(){
       bool selected=abs(choice-ref.x)<.4&&ref.x>0.;
       if(dir.y<-.002&&ref.y<2.5)discard;
       vec3 c=selected?vec3(1.,.765,.294):vec3(.265,.461,.68);
       if(ref.y<.5){
         if(!selected&&abs(st.y)>.47)discard;
       }else if(ref.y<1.5){
         float r=length(st);
         if(r>(selected?.784:.381))discard;
         c=mix(selected?vec3(1.,.81,.427):vec3(.73,.886,1.),vec3(1.),1.-smoothstep(.1,.4,r));
       }else c=ref.y<2.5?vec3(.134,.251,.351):vec3(.56,.816,.862);
       gl_FragColor=vec4(c,1.);
     }
   `,uniform,{side:T.DoubleSide,depthTest:false,depthWrite:false});
   m.userData.gpuDraw=true;m.frustumCulled=false;
   return m
 }
 const local=(a,h)=>vec(sin(a)*cos(h),sin(h),-cos(a)*cos(h));
 for(let i=0;i<12;i++)for(let j=0;j<9;j++)line(local(i*tau/12,j*PI/18),local(i*tau/12,(j+1)*PI/18),0,.00151,2);
 for(let i=0;i<3;i++)for(let j=0;j<80;j++)line(local(j*tau/80,i*PI/6),local((j+1)*tau/80,i*PI/6),0,i?.00161:.0049,i?2:3);
 // Cardinal letters lie on the rim of the horizon.
 const directions=[[[0,0],[0,1],[.66,0],[.66,1]],[[.66,1],[0,1],[0,.5],[.55,.5],[0,.5],[0,0],[.66,0]],
    [[.66,1],[0,1],[0,.5],[.66,.5],[.66,0],[0,0]],[[0,1],[.14,0],[.33,.57],[.53,0],[.68,1]]];
 directions.forEach((ch,i)=>{
   let prev=null;for(const [x,y] of ch){
     const p=local(i*PI/2+(x-.33)*.147,.067+.142*y);
     if(prev)line(prev,p,0,.008,3);prev=p
   }
 });
 layer(root).renderOrder=1;
 const records=[];
 for(let i=0;i<data.length;i++){
   const lines=data[i][1],p=[];
   for(const linePoints of lines){
     let last;
     for(const [ra,dec] of linePoints){
       const v=starVector(ra,dec);
       if(last)line(last,v,i+1,.00448);
       p.push(v);last=v
     }
   }
   records.push(p)
 }
 const link=layer(earth);link.renderOrder=2;
 for(const [i,pts] of records.entries())for(const v of pts)star(v,i+1);
 layer(earth).renderOrder=3;
 backdrop(`
   uniform float elev;
   void main(){
     vec2 p=(vUv-.5)*vec2(aspect,1.);
     float b=sin(elev)+p.y*1.79*cos(elev);
     vec3 c=mix(vec3(.057,.226,.281),vec3(.011,.021,.091),smoothstep(-.04,1.02,b));
     c+=vec3(.112,.069,.148)*exp(-3.68*abs(p.x*.71-p.y-.11));
     c=mix(vec3(.038,.068,.101),c,smoothstep(-.004,.002,b));
     gl_FragColor=vec4(c,1.);
   }
 `,uniform);
 let follow=true,prev=-2;
 return {
   still:true,uniform,
   drag(x,y){follow=false;view.yaw-=x*1.69;view.pitch=clamp(view.pitch+y*1.65,.061,1.568)},
   tap(){follow=true},
   reset(){follow=true},
   draw(){
     const a=(s.lst??98)*rad,h=(s.lat??31.2)*rad;
     earth.matrixAutoUpdate=false;
     earth.matrix.set(-sin(a),0,cos(a),0,cos(h)*cos(a),sin(h),cos(h)*sin(a),0,sin(h)*cos(a),-cos(h),sin(h)*sin(a),0,0,0,0,1);
     earth.matrixWorldNeedsUpdate=true;
     const pick=clamp(s.choice??data.findIndex(([code])=>code==='Ori'),0,data.length-1);
     if(prev!==pick){follow=true;prev=pick}
     if(follow){
       const best=vec();
       for(const pt of records[pick]){
         const v=pt.clone().applyMatrix4(earth.matrix);
         if(v.y>0)best.add(v)
       }
       if(best.length()<.02)best.set(0,.86,-.21);
       best.normalize();view.yaw=Math.atan2(best.x,-best.z);view.pitch=clamp(Math.asin(best.y),.246,1.561);
     }
     uniform.choice.value=pick+1;uniform.elev.value=view.pitch;uniform.aspect.value=view.aspect;
     camera.position.set(0,0,0);camera.fov=83.66;camera.lookAt(local(view.yaw,view.pitch));camera.updateProjectionMatrix()
   }
 }
};
