
// The relief grid and both texture layers use the same 0-degree meridian.
// Keep illumination in the observer's frame while inspecting the globe.
scenes[36]=function(k) {
 const {T,camera,state:s,view,root,PI,tau,sin,cos,abs,sqrt,min,max,clamp,vec,shader,backdrop}=k;
 const conf=window.CONFIG;
 const sun=vec(),north=vec(),pan=new T.Vector2();
 const maps=conf.map.map(src=>{
   const data=new Image(),texture=new T.Texture(data);
   data.src=src;
   texture.wrapS=T.RepeatWrapping;texture.colorSpace=T.NoColorSpace;
   texture.minFilter=T.LinearFilter;texture.generateMipmaps=false;
   return texture
 });
 const ready=Promise.all(maps.map(async m=>{
   await m.image.decode();
   m.needsUpdate=true
 }));
 const cols=320,rows=160;
 const geo=new T.SphereGeometry(1,cols,rows);
 const height=atob(conf.terrain);
 if(height.length!==cols*(rows+1))throw Error('Incomplete LOLA grid');
 const pos=geo.attributes.position;
 for(let y=0;y<=rows;y++)for(let x=0;x<=cols;x++){
   const i=y*(cols+1)+x;
   const km=22.4*(height.charCodeAt(y*cols+x%cols)/255-.5);
   const r=1+km/1737.4;
   pos.setXYZ(i,pos.getX(i)*r,pos.getY(i)*r,pos.getZ(i)*r)
 }
 const phase={sun:{value:sun},north:{value:north},surface:{value:maps[0]},relief:{value:maps[1]}};
 const sphere=shader(root,geo,`
   varying vec3 n;
   varying vec2 st;
   void main(){
     st=uv;n=normalize(mat3(modelMatrix)*normal);
     gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);
   }
 `,`
   uniform vec3 sun,north;
   uniform sampler2D surface,relief;
   varying vec3 n;varying vec2 st;
   float elevation(vec2 p){return texture2D(relief,p).r;}
   vec3 colorAt(vec2 p){return texture2D(surface,p).rgb;}
   void main(){
     vec3 N=normalize(n);
     // One meridian texel is 3.55 km, or .15864 units of the 22.4 km
     // height range. Sample in equal surface distances towards each pole.
     vec3 east=cross(north,N);
     vec3 T=east/max(length(east),.000001);
     vec3 B=cross(N,T);
     vec2 px=vec2(.00032552083/max(.137,length(east)),.00065104167);
     vec2 du=vec2(px.x,0.);
     vec2 dv=vec2(0.,px.y);
     float center=elevation(st);
     float gx=elevation(st+du)-elevation(st-du);
     float gy=elevation(st+dv)-elevation(st-dv);
     vec3 rockN=normalize(N-3.151*(T*gx+B*gy));
     float d=dot(N,sun);
     float r=dot(rockN,sun);
     vec2 projected=vec2(dot(T,sun),dot(B,sun));
     float speed=max(length(projected),.002);
     vec2 stepUV=px*projected/speed;
     float slope=.15864*d/speed;
     float shadow=0.;
     // Horizon test along the local solar azimuth. Include curvature over
     // longer rays. Avoid projecting relief onto the far side of the Moon.
     if(d<.658&&d>-.069){
       for(int i=0;i<11;i++){
         float j=float(i);
         float dist=1.+.77*j+.042*j*j*j;
         float obstruction=elevation(st+stepUV*dist)-center-dist*(slope+.000162*dist);
         shadow=max(shadow,smoothstep(.002,.019+dist*.0015,obstruction));
       }
     }
     float viewCos=max(.003,rockN.z);
     float incident=max(0.,r);
     float ls=2.*incident/(incident+viewCos);
     float sunny=smoothstep(-.041,.02,d)*smoothstep(-.022,.031,r)*(1.-shadow*.983);
     float scatter=.777*ls+.223*incident;
     float grazing=pow(clamp(scatter,.0,1.42),.397);
     // A compact, rotated four-tap footprint avoids sparkling when a full
     // 4096-pixel map is projected on a small widget without mip levels.
     vec2 ax=vec2(.000198,.000169);
     vec2 ay=vec2(-.000085,.000396);
     vec3 source=.25*(colorAt(st+ax)+colorAt(st-ax)+colorAt(st+ay)+colorAt(st-ay));
     vec3 regolith=clamp((source-.679)*1.32+.668,vec3(.084),vec3(.998));
     float earth=.108+.071*(1.-sun.z);
     vec3 pale=vec3(.557,.726,.985)*earth*regolith*(.514+.486*max(.0,rockN.z));
     vec3 dark=vec3(.022,.033,.064)+pale;
     vec3 bright=regolith*vec3(1.045,1.016,.989)*(.028+.999*grazing);
     // Retain a small amount of diffuse fill on shadowed slopes on
     // the sun-facing hemisphere. Roll off bright ejecta before clipping.
     vec3 indirect=regolith*smoothstep(-.002,.087,d)*(.142+.132*max(d,0.));
     vec3 exposed=mix(dark+indirect,max(bright,dark),sunny);
     vec3 excess=max(exposed-.854,vec3(0.));
     vec3 result=exposed-excess+excess/(1.+excess*5.937);
     gl_FragColor=vec4(result,1.);
   }
 `,phase);
 sphere.userData.gpuDraw=true;
 const u={pan:{value:pan},aspect:{value:1},uT:{value:0},zoom:{value:1},sun:{value:sun}};
 backdrop(`
   uniform float zoom;uniform vec3 sun;uniform vec2 pan;
   void main(){
     vec2 uv=vUv;
     vec2 p=(uv-.5)*vec2(aspect,1.)+pan*(.40453*zoom);
     float d=length(p);
     float r=.40453*zoom;
     vec2 ray=normalize(p+vec2(.00001));
     float brightLimb=max(0.,dot(ray,sun.xy)+.33*sun.z);
     float aura=.306+.23*sun.z+.736*brightLimb;
     vec3 c=mix(vec3(.018,.025,.069),vec3(.063,.079,.166),1.-uv.y);
     c+=vec3(.079,.127,.184)*exp(-5.24*abs(d-r))*aura;
     c+=vec3(.147,.173,.201)*exp(-52.*abs(d-r))*aura;
     for(int i=0;i<2;i++){
       vec2 q=p*(15.6+14.833*float(i));
       vec2 id=floor(q);
       vec2 random=fract(sin(vec2(dot(id,vec2(515.13,97.53)),dot(id,vec2(321.17,59.27))))*4356.673);
       float dist=length(fract(q)-(.13+.74*random));
       float power=pow(max(.0001,random.x),4.);
       c+=mix(vec3(.57,.713,1.),vec3(1.,.93,.781),random.y)*power*
         (.185*exp(-36.*dist)+.743*exp(-1972.*dist*dist))/(1.+.67*float(i));
     }
     gl_FragColor=vec4(c,1.);
   }
 `,u);
 const reset=()=>{view.yaw=0;view.pitch=0;view.zoom=1;pan.set(0,0)};
 return {
   still:true,sun,north,pan,reset,maps,sphere,ready,
   release(){maps.forEach(m=>m.dispose())},
   drag(dx,dy){view.yaw+=dx*tau*.693/view.zoom;view.pitch=clamp(view.pitch+dy*2.687/view.zoom,-1.569,1.569)},
   tap(x=.5,y=.5){
     if(view.zoom>1.1){view.zoom=1;pan.set(0,0);return}
     // Pan the projection, so a tapped crater keeps the exact lighting
     // and apparent orientation it had in the full view.
     pan.set((x-.5)*view.aspect*2.472,(.5-y)*2.472);
     if(pan.lengthSq()>1.)pan.set(0,0);
     view.zoom=2.17
   },
   sync(st,prev){if(st.reset!==prev.reset)reset()},
   draw(){
     const fraction=clamp(s.fraction??.637);
     sun.set((s.waxing===false?-1:1)*2*sqrt(fraction*(1-fraction)),0,2*fraction-1);
     sphere.rotation.set(view.pitch,view.yaw-PI*.5,0,'XYZ');
     north.set(0,1,0).applyQuaternion(sphere.quaternion);
     camera.position.set(0,0,4);camera.lookAt(0,0,0);
     const w=1.236/view.zoom;
     u.aspect.value=view.aspect;u.zoom.value=view.zoom;
     camera.projectionMatrix.makeOrthographic(pan.x-w*view.aspect,pan.x+w*view.aspect,pan.y+w,pan.y-w,.01,10);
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
