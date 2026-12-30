
// The relief grid and both texture layers use the same 0-degree meridian.
// Keep illumination in the observer's frame while inspecting the globe.
scenes[36]=function(k) {
 const {T,camera,state:s,view,root,PI,tau,sin,cos,abs,sqrt,min,max,clamp,vec,shader,backdrop}=k;
 const conf=window.CONFIG;
 const sun=vec(),north=vec(),pan=new T.Vector2();
 const attitude=new T.Euler(),inspect=new T.Quaternion();
 // Keep the celestial view and the independent inspection gesture in two
 // different frames. Reset always restores the selected day's orientation.
 const diameter=()=>clamp(s.apparent??1,.875,1.124);
 const scale=()=>view.zoom*diameter();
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
 const cone=new T.Vector4(0,0,0,0);
 const darkness={value:0};
 const phase={cone:{value:cone},sun:{value:sun},north:{value:north},surface:{value:maps[0]},relief:{value:maps[1]}};
 const sphere=shader(root,geo,`
   varying vec3 n;
   varying vec2 st;
   void main(){
     st=uv;n=normalize(mat3(modelMatrix)*normal);
     gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);
   }
 `,`
   uniform vec3 sun,north;
   uniform vec4 cone;
   // Project each visible surface point into Earth's shadow cone.
   // Radii use lunar units. Calculate the uncovered fraction of a finite
   // solar disc, then tint the atmospheric contribution artistically.
   float sunlight(float d,float r){
     if(d<=1.-r)return 0.;
     if(d>=1.+r)return 1.;
     float a=clamp((d*d+1.-r*r)/(2.*d),-1.,1.);
     float b=clamp((d*d+r*r-1.)/(2.*d*r),-1.,1.);
     float area=acos(a)+r*r*acos(b)-d*sqrt(max(0.,1.-a*a));
     return clamp(1.-area/(3.14159265*r*r),0.,1.);
   }
   vec3 eclipseColor(vec3 original,vec3 base,vec3 normal,vec4 cone){
     if(cone.w<=0.)return original;
     vec3 ray=vec3(cone.xy,sqrt(max(0.,1.-dot(cone.xy,cone.xy))));
     vec3 samplePos=normal-vec3(0.,0.,cone.z);
     float reach=-dot(samplePos,ray);
     float q=reach*cone.w;
     float R=3.717624*(1.+q);
     float r=400.425924*q/R;
     float d=length(samplePos+ray*reach)/R;
     if(d>=1.+r)return original;
     float direct=sunlight(d,r);
     float u=clamp(d/(1.-r),0.,1.);
     float edge=smoothstep(.16,1.,u);
     float limb=exp(-133.*(d-1.+r)*(d-1.+r));
     vec3 copper=mix(vec3(.344,.086,.073),vec3(1.114,.482,.235),pow(u,1.182));
     vec3 refracted=mix(copper,vec3(.572,.545,.618),.614*limb);
     vec3 eclipse=base*refracted*(.793+.121*edge+.112*max(0.,normal.z));
     // The simulated exposure rises only as the last bright limb shrinks.
     float center=length(cone.xy)*cone.z/R;
     float gain=1.-smoothstep(.447,.846,center);
     float lit=pow(max(0.,direct),.491);
     return mix(eclipse*(.146+.854*gain),original,lit);
   }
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
     gl_FragColor=vec4(eclipseColor(result,regolith,N,cone),1.);
   }
 `,phase);
 sphere.userData.gpuDraw=true;
 const u={darkness,pan:{value:pan},aspect:{value:1},uT:{value:0},zoom:{value:1},sun:{value:sun}};
 backdrop(`
   uniform float zoom,darkness;uniform vec3 sun;uniform vec2 pan;
   void main(){
     vec2 uv=vUv;
     vec2 p=(uv-.5)*vec2(aspect,1.)+pan*(.40453*zoom);
     float d=length(p);
     float r=.40453*zoom;
     vec2 ray=normalize(p+vec2(.00001));
     float brightLimb=max(0.,dot(ray,sun.xy)+.33*sun.z);
     float aura=(.306+.23*sun.z+.736*brightLimb)*(1.-.896*darkness);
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
   still:true,sun,north,pan,reset,maps,sphere,ready,scale,cone,darkness,
   saveCamera:()=>pan.toArray(),
   restoreCamera:p=>pan.fromArray(p),
   release(){maps.forEach(m=>m.dispose())},
   drag(dx,dy){view.yaw+=dx*tau*.693/view.zoom;view.pitch=clamp(view.pitch+dy*2.687/view.zoom,-1.569,1.569)},
   tap(x=.5,y=.5){
     if(view.zoom>1.1){view.zoom=1;pan.set(0,0);return}
     // Pan the projection, so a tapped crater keeps the exact lighting
     // and apparent orientation it had in the full view.
     const span=2.472/diameter();
     pan.set((x-.5)*view.aspect*span,(.5-y)*span);
     if(pan.lengthSq()>1.)pan.set(0,0);
     view.zoom=2.17
   },
   sync(st,prev){if(st.reset!==prev.reset)reset()},
   draw(){
     const fraction=clamp(s.fraction??.637);
     cone.set(s.eclipseEast||0,s.eclipseUp||0,(s.distance||0)/1737.4,s.solarParallax||0);
     const offset=Math.hypot(cone.x,cone.y)*cone.z;
     darkness.value=cone.w>0?clamp((4.978-offset)/2.326):0;
     if(Number.isFinite(s.sunZ)){
       sun.set(s.sunX,s.sunY,s.sunZ).normalize()
     }else sun.set((s.waxing===false?-1:1)*2*sqrt(fraction*(1-fraction)),0,2*fraction-1);
     // The meridian at u=.5 points along +X in Three's SphereGeometry.
     // Put the sub-Earth point on +Z, then apply the axis position angle.
     sphere.rotation.set(s.libLat||0,-PI*.5-(s.libLon||0),s.axis||0,'ZXY');
     inspect.setFromEuler(attitude.set(view.pitch,view.yaw,0,'XYZ'));
     sphere.quaternion.premultiply(inspect);
     north.set(0,1,0).applyQuaternion(sphere.quaternion);
     camera.position.set(0,0,4);camera.lookAt(0,0,0);
     const w=1.236/scale();
     u.aspect.value=view.aspect;u.zoom.value=scale();
     camera.projectionMatrix.makeOrthographic(pan.x-w*view.aspect,pan.x+w*view.aspect,pan.y+w,pan.y-w,.01,10);
     camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert()
   }
 }
};

// J2000 equatorial coordinates. X points to the vernal equinox, Y to 6h
// right ascension, and Z to the north celestial pole. The Android host gives
// both the overhead chart and this inside view the same horizon rotation.
scenes[37]=function(k) {
 const {T,root,camera,state:s,view,PI,tau,sin,cos,abs,sqrt,max,min,clamp,vec,shader,group,backdrop}=k;
 const conf=window.CONFIG,data=conf.stars,rad=PI/180,points=[],idx=[],aux=[],uv=[];
 const starVector=(ra,dec)=>vec(cos(dec*rad)*cos(ra*rad),cos(dec*rad)*sin(ra*rad),sin(dec*rad));
 const earth=group(root,'SkySphere');
 earth.matrixAutoUpdate=false;
 const galaxy=new T.Texture(new Image()),hills=new T.Texture(new Image());
 const ready=Promise.all([galaxy,hills].map(async (t,i)=>{
   t.wrapS=T.RepeatWrapping;t.minFilter=T.LinearFilter;t.generateMipmaps=false;
   t.image.src=i?conf.hills:conf.galaxy;
   await t.image.decode();t.needsUpdate=true
 }));
 const uniform={
   choice:{value:0},guide:{value:0},aspect:{value:1},uT:{value:0},width:{value:1},
   forward:{value:vec()},rightward:{value:vec()},upward:{value:vec()},zenith:{value:vec()},east:{value:vec()},south:{value:vec()},milkyWay:{value:galaxy},ridge:{value:hills}
 };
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
 // Each layer is a single indexed draw. Tag 1 is a catalogue star, 2 a
 // constellation endpoint, 3 a segment, and 4..6 the local navigation grid.
 function quad(a,b,c,d,num,type,extra=0){
   const j=points.length/3;
   for(const p of [a,b,c,d]){points.push(p.x,p.y,p.z);aux.push(num,type,extra)}
   uv.push(-1,-1,1,-1,1,1,-1,1);
   idx.push(j,j+1,j+2,j,j+2,j+3)
 }
 function line(a,b,n,thick,type=3){
   const w=vec().crossVectors(a,b);
   if(w.lengthSq()<1e-14)return;
   w.normalize().multiplyScalar(thick);
   quad(a.clone().sub(w),b.clone().sub(w),b.clone().add(w),a.clone().add(w),n,type)
 }
 function star(a,n,r,t,extra=0) {
   const x=vec().crossVectors(a,vec(0,0,1)).normalize().multiplyScalar(r);
   const y=vec().crossVectors(a,x);
   quad(a.clone().sub(x).sub(y),a.clone().add(x).sub(y),a.clone().add(x).add(y),a.clone().sub(x).add(y),n,t,extra)
 }
 function layer(parent,order){
   const m=shader(parent,stream(),`
     attribute vec3 color;
     varying vec3 dir;varying vec3 kind;varying vec2 st;
     void main(){
       vec4 p=modelMatrix*vec4(position,1.);
       kind=color;st=uv;dir=p.xyz;
       gl_Position=projectionMatrix*viewMatrix*p;
     }
   `,`
     varying vec3 dir;varying vec3 kind;varying vec2 st;
     uniform float choice,guide;
     vec4 skyMark(vec3 kind,vec3 dir,vec2 st){
       float category=kind.y;
       vec2 pixel=fwidth(st);
       float edge=min(.74,.583*pixel.y);
       float blur=1.+min(4.1,4.42*dot(pixel,pixel));
       float r=length(st);
       float dist=abs(st.y);
       if(dir.y<-.0015&&category<4.5){discard;}
       if(category<1.5){
         // Approximate the catalogue B-V colour with a cool, white and
         // amber sequence. The flux curve is compressed for small panels.
         float k=clamp((6.36-kind.x)/6.36,0.,1.);
         vec3 tint=mix(vec3(.51,.694,1.),vec3(1.,.935,.81),smoothstep(-.23,.61,kind.z));
         vec3 rgb=mix(tint,vec3(1.,.477,.204),smoothstep(.61,1.68,kind.z));
         // Integrate a nearly subpixel star over the pixel footprint.
         float core=(.427+1.27*k)*exp(-80.*r*r/blur)/pow(blur,.69);
         float halo=(.126+.523*k*k)*exp(-5.34*r);
         float beam=(exp(-33.*abs(st.x))+exp(-33.*abs(st.y)))*max(0.,1.-r);
         float glint=beam*.434*smoothstep(.59,.992,k);
         float brightness=core+halo+glint;
         float air=.42+.58*smoothstep(-.001,.189,dir.y);
         return vec4((rgb*brightness+vec3(.321)*core*core)*air,0.);
       }
       bool chosen=abs(choice-kind.x)<.34;
       if(guide>1.5)return vec4(0.);
       if(category<2.5){
         if(!chosen){
           float spark=exp(-346.*r*r);
           return vec4(vec3(.405,.579,.694)*spark*.63*(1.-guide),0.);
         }
         float glow=exp(-6.06*r);
         float ring=exp(-1463.*(r-.298)*(r-.298));
         vec3 accent=vec3(1.,.633,.226);
         return vec4(accent*(1.18*glow+.434*ring),0.);
       }
       if(category<3.5){
         if(!chosen&&guide>.5)return vec4(0.);
         if(chosen){
           float coverage=1.-smoothstep(.38-edge,.38+edge,dist);
           float light=.724*coverage+.188*exp(-2.83*dist);
           return vec4(vec3(1.,.716,.343)*light,light*.83);
         }
         float wire=(1.-smoothstep(.18-edge,.18+edge,dist))*.324;
         return vec4(vec3(.419,.689,.916)*wire,wire*.593);
       }
       if(category<4.5){
         if(guide>.5)return vec4(0.);
         float chart=(1.-smoothstep(.246-edge,.246+edge,dist))*.204;
         return vec4(vec3(.418,.679,.801)*chart,chart*.69);
       }
       if(category<5.5){
         float etched=(1.-smoothstep(.32-edge,.32+edge,dist))*.51;
         return vec4(vec3(.576,.829,1.)*etched,etched*.88);
       }
       if(kind.x<.5)return vec4(1.,.72,.382,.926);
       return vec4(.701,.898,1.,.89);
     }
     void main(){gl_FragColor=skyMark(kind,dir,st);}
   `,uniform,{side:T.DoubleSide,depthTest:false,depthWrite:false,transparent:true,
      forceSinglePass:true,blending:T.CustomBlending,blendSrc:T.OneFactor,blendDst:T.OneMinusSrcAlphaFactor});
   m.userData.gpuDraw=true;m.frustumCulled=false;m.renderOrder=order;
   return m
 }
 const local=(a,h)=>vec(sin(a)*cos(h),sin(h),-cos(a)*cos(h));
 for(let i=0;i<12;i++)for(let j=0;j<13;j++)
   line(local(i*tau/12,j*PI/27),local(i*tau/12,(j+1)*PI/27),0,.0036,4);
 for(let i=0;i<3;i++)for(let j=0;j<144;j++)
   line(local(j*tau/144,i*PI/6),local((j+1)*tau/144,i*PI/6),0,i?.0036:.0047,i?4:5);
 for(let i=0;i<120;i++){
   const a=i*tau/120;
   line(local(a,.002),local(a,i%5?.012:.024),0,i%5?.0019:.00284,5)
 }
 const directions=[[[0,0],[0,1],[.66,0],[.66,1]],[[.66,1],[0,1],[0,.5],[.55,.5],[0,.5],[0,0],[.66,0]],
    [[.66,1],[0,1],[0,.5],[.66,.5],[.66,0],[0,0]],[[0,1],[.14,0],[.33,.57],[.53,0],[.68,1]]];
 directions.forEach((ch,i)=>{
   let prev=null;
   for(const [x,y] of ch){
     const p=local(i*PI/2+(x-.33)*.042,-.073+.042*y);
     if(prev)line(prev,p,i,.00283,6);prev=p
   }
 });
 layer(root,1);
 const records=[],merged=new Map(),indices=[];
 for(let i=0;i<data.length;i++){
   const [key,paths]=data[i];
   // The catalogue represents Serpens in two non-contiguous pieces.
   if(!merged.has(key))merged.set(key,i);
   const id=merged.get(key);
   indices.push(id);
   if(!records[id])records[id]=new Map();
   for(const chain of paths){
     let last;
     for(const [ra,dec] of chain){
       const v=starVector(ra,dec);
       if(last)line(last,v,id+1,.00763);
       records[id].set(Math.round(ra*32767/180)+','+Math.round(dec*32767/90),v);
       last=v
     }
   }
 }
 layer(earth,2);
 const bytes=Uint8Array.from(atob(conf.catalog),a=>a.charCodeAt(0));
 const catalog=new DataView(bytes.buffer),ids=new Set();
 for(let i=0;i<bytes.length;i+=6){
   const lon=catalog.getInt16(i,true),lat=catalog.getInt16(i+2,true);
   const mag=bytes[i+4]/31.75-2,bv=bytes[i+5]/96-.4;
   const strength=clamp((6.36-mag)/6.36);
   star(starVector(lon*180/32767,lat*90/32767),mag,.0111+.0398*strength,1,bv);
   ids.add(lon+','+lat)
 }
 for(const record of records)if(record)for(const [id,point] of record)if(!ids.has(id)){
   star(point,6.04,.0121,1,.52);ids.add(id)
 }
 layer(earth,3);
 for(const [i,record] of records.entries())if(record)for(const v of record.values())star(v,i+1,.0442,2);
 layer(earth,4);
 backdrop(`
   uniform float width,guide;
   uniform vec3 forward,rightward,upward,zenith,east,south;
   uniform sampler2D milkyWay,ridge;
   vec3 terrainAt(vec2 p){return texture2D(ridge,p).rgb;}
   vec3 skyColor(vec2 p){return texture2D(milkyWay,p).rgb;}
   void main(){
     vec2 uv=vUv;
     vec2 p=(uv-.5)*vec2(aspect,1.)*2.*width;
     vec3 ray=normalize(forward+p.x*rightward+p.y*upward);
     float h=dot(ray,zenith);
     // ICRS -> Galactic, J2000. The NASA SVS texture is centred on
     // the Galactic Centre with positive longitude to the left.
     float gx=dot(ray,vec3(-.05487556,-.87343709,-.48383502));
     float gy=dot(ray,vec3(.49410943,-.44482963,.74698224));
     float gz=dot(ray,vec3(-.86766615,-.19807637,.45598378));
     float lon=atan(gy,gx);
     float lat=asin(clamp(gz,-1.,1.));
     vec2 mapUV=vec2(.5-lon*.159154943,.5+lat*.318309886);
     vec2 da=vec2(.000114,.000105);
     vec3 field=skyColor(mapUV)*.56+.22*(skyColor(mapUV+da)+skyColor(mapUV-da));
     float band=dot(field,vec3(.31,.56,.13));
     vec3 dusk=mix(vec3(.022,.034,.097),vec3(.025,.103,.191),pow(1.-clamp(h,0.,1.),1.72));
     vec3 dust=mix(vec3(.389,.457,.788),vec3(.867,.61,.416),smoothstep(.18,.57,band));
     vec3 stars=field*dust+vec3(.068,.127,.209)*band;
     float clarity=.416+.584*smoothstep(.0,.322,h);
     vec3 celestial=dusk+stars*clarity*(1.12+guide*.153);
     vec3 air=vec3(.137,.197,.285)*exp(-10.1*abs(h))+vec3(.199,.071,.048)*exp(-28.*abs(h));
     // Fixed to the observer. The cylindrical panorama has horizontal
     // coordinates in turns and vertical coordinates in tangent altitude.
     float az=atan(dot(ray,east),dot(ray,south));
     float depth=max(0.,-h)/sqrt(max(.0001,1.-h*h))/.756;
     vec2 coord=vec2(.5+az*.159154943,1.-min(depth,.999));
     // Filter the narrow forest silhouettes and harbour lights on small panels.
     vec2 tap=vec2(.000164,.00087);
     vec3 ground=.58*terrainAt(coord)+.21*(terrainAt(coord+tap)+terrainAt(coord-tap));
     vec3 land=mix(ground,vec3(.009,.016,.039),smoothstep(.724,1.016,depth));
     vec3 c=mix(land,celestial+air,smoothstep(-.009,.003,h));

     gl_FragColor=vec4(c,1.);
   }
 `,uniform);
 const inverse=new T.Matrix4();
 // Project on demand. The label plane owns no pointer events, so the
 // same normalised gestures work on Android and the desktop preview.
 const beacons=(conf.labels||[]).map(([j,constellation,name,other])=>{
   const lon=catalog.getInt16(6*j,true),lat=catalog.getInt16(6*j+2,true);
   return {key:j,name,other,constellation,mag:bytes[6*j+4]/31.75-2,
     eq:starVector(lon*180/32767,lat*90/32767)}
 });
 const moving=['太阳','月球','水星','金星','火星','木星','土星','天王星','海王星'];
 const colors=['#ffca62','#eff5ff','#d1c1ac','#ffebbd','#ff8d69','#ffd6ac','#f4df9c','#7ce3ed','#7ea5ff'];
 const atlas={w:0,h:0,pin:null,targets:[],texts:[]};
 let plane=null,pen=null;
 function pickStar(x,y){
   if(!s.labels||!Number.isFinite(x)||!Number.isFinite(y))return false;
   const u=x*atlas.w,v=y*atlas.h;
   let id=null,best=15;
   for(const {x,y,w,h,key} of atlas.texts){
     if(u>=x-3&&u<=x+w+3&&v>=y-4&&v<=y+h+4){id=key;break}
   }
   if(id==null)for(const p of atlas.targets){
     const d=Math.hypot(u-p.x,v-p.y)+max(0,p.mag-1)*1.36;
     if(d<best){best=d;id=p.key}
   }
   if(id==null)return false;
   atlas.pin=id===atlas.pin?null:id;
   return true
 }
 function plot(pick,right,up,forward){
   if(!s.labels||s.guide===2){
     if(plane)plane.style.display='none';
     atlas.targets=[];atlas.texts=[];atlas.pin=null;
     return
   }
   if(typeof document==='undefined')return;
   if(!plane){
     plane=document.createElement('canvas');plane.setAttribute('aria-hidden','true');
     plane.style.cssText='position:fixed;inset:0;width:100%;height:100%;pointer-events:none;background:transparent';
     document.body.appendChild(plane);pen=plane.getContext('2d')
   }
   // Full-resolution text remains readable when the scene budget scales.
   plane.hidden=false;plane.style.display='block';
   const w0=innerWidth,h0=innerHeight;
   const d=min(devicePixelRatio||1,1590/max(w0,h0));
   const pixelW=max(2,Math.round(w0*d)),pixelH=max(2,Math.round(h0*d));
   if(plane.width!==pixelW||plane.height!==pixelH){plane.width=pixelW;plane.height=pixelH}
   const small=view.aspect<1.24&&(!conf.demo||w0<354);
   const H=conf.demo?clamp(h0*.78,230,436):small?218:286;
   const W=H*view.aspect,scale=pixelH/H;
   atlas.w=W;atlas.h=H;
   const c=pen;c.setTransform(pixelW/W,0,0,pixelH/H,0,0);c.clearRect(0,0,W,H);
   c.lineJoin='round';c.lineCap='round';c.textBaseline='middle';
   const targets=atlas.targets=[],texts=atlas.texts=[];
   let sun;
   function add(b){
     const hor=b.eq.clone().applyMatrix4(earth.matrix);
     if(b.key===-1)sun=hor;
     if(hor.y<=0||hor.dot(forward)<.01)return;
     const q=hor.clone().project(camera);
     const x=(q.x+1)*W/2,y=(1-q.y)*H/2;
     if(x<4||x>W-4||y<4||y>H-4)return;
     const dist=Math.hypot(q.x,q.y);
     const chosen=pick===b.constellation;
     const priority=b.mag+dist*1.82-(chosen?1.73:0)-(b.other?1.04:0);
     targets.push({...b,x,y,hor,priority,chosen})
   }
   for(let j=0;j<(s.bodies||[]).length;j+=2){
     const i=j/2;
     add({key:-i-1,name:moving[i],mag:[-4,-4,.2,-2.7,-.67,-1.9,-.09,3,3][i],
       tint:colors[i],eq:starVector(s.bodies[j],s.bodies[j+1])})
   }
   for(const b of beacons)add(b);
   targets.sort((a,b)=>a.priority-b.priority);
   const selected=targets.find(p=>p.key===atlas.pin);
   if(!selected)atlas.pin=null;
   function disk(x,y,r,fill){
     c.fillStyle=fill;c.beginPath();c.arc(x,y,r,0,tau);c.fill()
   }
   function box(x,y,w,h,r,fill){
     c.beginPath();c.moveTo(x+r,y);c.arcTo(x+w,y,x+w,y+h,r);c.arcTo(x+w,y+h,x,y+h,r);
     c.arcTo(x,y+h,x,y,r);c.arcTo(x,y,x+w,y,r);c.closePath();c.fillStyle=fill;c.fill()
   }
   function glow(x,y,r,tint){
     const g=c.createRadialGradient(x,y,0,x,y,r);g.addColorStop(0,tint+'92');g.addColorStop(.38,tint+'35');g.addColorStop(1,tint+'00');
     disk(x,y,r,g)
   }
   // The Moon's sunlit limb follows the tangent towards the Sun. The
   // projected terminator is a half-ellipse, even across the quarter phases.
   for(const p of targets)if(p.tint){
     const {x,y,key,tint}=p;
     const r=key===-1?6.2:key===-2?6:key<-7?1.53:2.37;
     glow(x,y,r*3.4,tint);disk(x,y,r,tint);
     if(key===-2&&sun){
       const m=p.hor,q=clamp(sun.dot(m),-1,1),z=m.dot(forward),t=sun.dot(forward);
       const dx=sun.dot(right)*z-m.dot(right)*t,dy=m.dot(up)*t-sun.dot(up)*z;
       disk(x,y,r-.32,'#293856');
       c.save();c.translate(x,y);c.rotate(Math.atan2(dy,dx));
       c.beginPath();c.arc(0,0,r,-PI/2,PI/2);
       c.ellipse(0,0,r*abs(q),r,0,PI/2,-PI/2,q>=0);
       c.closePath();c.fillStyle=tint;c.fill();c.restore()
     }else if(key===-7){
       c.beginPath();c.ellipse(x,y,r*2,r*.6,-.37,0,tau);c.strokeStyle=tint;c.lineWidth=.74;c.stroke()
     }
   }
   const font=small?12.4:conf.demo?14.8:13.7;
   function type(size,weight=500){c.font=weight+' '+size+'px system-ui,sans-serif'}
   function haloText(label,x,y,fill){
     c.shadowColor='#010613';c.shadowBlur=3.6*scale;c.lineWidth=2.33;
     c.strokeStyle='#06132b85';c.strokeText(label,x,y);c.fillStyle=fill;c.fillText(label,x,y);
     c.shadowBlur=0
   }
   if(selected){
     const {x,y,hor,key,name,other,mag}=selected;
     const alt=(Math.asin(clamp(hor.y,-1,1))/rad).toFixed(1);
     const az=(Math.atan2(hor.x,-hor.z)/rad+360)%360;
     const dir=['北','东北','东','东南','南','西南','西','西北'][Math.round(az/45)%8];
     const info=dir+' '+(Number(az.toFixed(1))%360)+'°   高度 '+alt+'°';
     const suffix=key>=0?'   '+mag.toFixed(1)+' 等':'';
     const title=name+(other?'   '+other:'');
     const color=selected.tint||'#ffe3a3',r=key<0?10:8.4;
     c.lineWidth=1.18;c.strokeStyle=color;c.beginPath();c.arc(x,y,r,0,tau);c.stroke();
     for(let i=0;i<4;i++){
       const a=PI*i/2;c.beginPath();c.moveTo(x+(r+2)*cos(a),y+(r+2)*sin(a));
       c.lineTo(x+(r+5)*cos(a),y+(r+5)*sin(a));c.stroke()
     }
     type(font,600);const line=title+suffix;const head=c.measureText(line).width;
     type(font-.73);const w=min(W-18,max(head,c.measureText(info).width)+23);
     const h=font*2+18,bx=clamp(x-w/2,9,W-9-w),by=y<H*.5?H-h-9:9;
     box(bx,by,w,h,11,'#07132cf0');c.strokeStyle='#9acbfa67';c.lineWidth=.73;c.stroke();
     c.textAlign='center';c.fillStyle=color;type(font,600);c.fillText(line,bx+w/2,by+font*.5+7,w-17);
     c.fillStyle='#d2e3f6';type(font-.73);c.fillText(info,bx+w/2,by+h-font*.5-6,w-17);
     c.textAlign='left';texts.push({x:bx,y:by,w,h,key})
   }
   const limit=small?3:min(10,Math.round(W*H/20900));
   type(font,530);
   // Assess all four quadrants. Preserve the legibility of nearby bright
   // points and reserve both the label and the interactive halo of a pin.
   const bright=targets.filter(p=>p===selected||p.mag<2.72||p.tint);
   let total=0;
   for(const p of targets){
     if(total>=limit)break;
     if(p===selected||p.mag>3.6&&total>=2&&!p.chosen)continue;
     const w=c.measureText(p.name).width+2,h=font+3,r=p.key<0?13:10;
     let found=null;
     for(const [side,level] of [[1,-1],[-1,-1],[1,1],[-1,1]]){
       const x=side>0?p.x+r:p.x-r-w,y=level>0?p.y+6:p.y-h-6;
       if(x<8||x+w>W-8||y<7||y+h>H-7)continue;
       if(texts.some(b=>x<b.x+b.w+12&&y<b.y+b.h+11&&x+w+12>b.x&&y+h+11>b.y))continue;
       if(bright.some(q=>q!==p&&q.x>x-8&&q.x<x+w+8&&q.y>y-6&&q.y<y+h+6))continue;
       if(texts.some(b=>Math.hypot((b.px??-100)-p.x,(b.py??-100)-p.y)<(small?29:34)))continue;
       found={x,y,w,h,key:p.key,px:p.x,py:p.y,side,level};break
     }
     if(!found)continue;
     const {x,y,side,level}=found;
     const color=p.tint|| (p.chosen?'#ffdda1':'#d8ecff');
     c.globalAlpha=.53;c.lineWidth=.96;c.strokeStyle=color;c.beginPath();
     c.moveTo(p.x+side*(r-7),p.y+level*(r-7));
     c.lineTo(p.x+side*r,p.y+level*7);c.lineTo(p.x+side*(r+6),p.y+level*7);c.stroke();
     c.globalAlpha=1;
     haloText(p.name,x+1,y+h/2+.1,color);
     total++;texts.push(found)
   }
 }
 let follow=true,prev=-2;
 return {
   still:true,uniform,ready,earth,atlas,catalogSize:bytes.length/6,
   saveCamera:()=>({follow,prev,pin:atlas.pin}),
   restoreCamera:p=>{follow=p.follow;prev=p.prev;atlas.pin=p.pin},
   release(){plane?.remove();galaxy.dispose();hills.dispose()},
   drag(x,y){follow=false;view.yaw-=x*view.aspect*uniform.width.value*2.18;view.pitch=clamp(view.pitch+y*uniform.width.value*2.21,.056,1.568)},
   tap(x,y){if(pickStar(x,y))return;atlas.pin=null;follow=true},
   reset(){atlas.pin=null;follow=true},
   sync(state,last){if(state.reset!==last.reset||state.choice!==last.choice){atlas.pin=null;follow=true}},
   draw(){
     const a=(s.lst??98)*rad,h=(s.lat??31.2)*rad;
     const m=s.horizon||[-sin(a),cos(a),0,cos(h)*cos(a),cos(h)*sin(a),sin(h),sin(h)*cos(a),sin(h)*sin(a),-cos(h)];
     earth.matrix.set(m[0],m[1],m[2],0,m[3],m[4],m[5],0,m[6],m[7],m[8],0,0,0,0,1);
     earth.matrixWorldNeedsUpdate=true;
     inverse.copy(earth.matrix).transpose();
     const pick=indices[clamp(s.choice??data.findIndex(([code])=>code==='Ori'),0,data.length-1)];
     if(prev!==pick){follow=true;prev=pick}
     let size=.783;
     if(follow){
       const best=vec(),visible=[];
       for(const pt of records[pick].values()){
         const v=pt.clone().applyMatrix4(earth.matrix);
         if(v.y>0){best.add(v);visible.push(v)}
       }
       if(best.length()<.02)best.set(0,.86,-.21);
       best.normalize();
       // The mean of the endpoints can sit near one end of a long
       // asymmetric figure. Try its widest pair as an alternate centre.
       let lo=1,left,right;
       for(let i=0;i<visible.length;i++)for(let j=i+1;j<visible.length;j++){
         const d=visible[i].dot(visible[j]);
         if(d<lo){lo=d;left=visible[i];right=visible[j]}
       }
       if(left&&lo<.819){
         const mid=left.clone().add(right).normalize();
         const score=p=>visible.reduce((a,b)=>min(a,p.dot(b)),1);
         if(score(mid)>score(best)+.001)best.copy(mid)
       }
       view.yaw=Math.atan2(best.x,-best.z);view.pitch=clamp(Math.asin(clamp(best.y,-1,1)),.169,1.562);
       const center=local(view.yaw,view.pitch);
       let maxAngle=0;
       for(const v of visible)maxAngle=max(maxAngle,Math.acos(clamp(v.dot(center),-1,1)));
       size=clamp(maxAngle*1.078+.132,.526,1.199);
       view.framing=size
     }else size=view.framing||size;
     const forward=local(view.yaw,view.pitch);
     const right=vec(cos(view.yaw),0,sin(view.yaw));
     const up=vec().crossVectors(right,forward);
     const width=Math.tan(size)/min(view.aspect,1);
     uniform.choice.value=pick+1;uniform.guide.value=s.guide||0;
     uniform.width.value=width;uniform.aspect.value=view.aspect;
     uniform.forward.value.copy(forward).applyMatrix4(inverse);
     uniform.rightward.value.copy(right).applyMatrix4(inverse);
     uniform.upward.value.copy(up).applyMatrix4(inverse);
     uniform.zenith.value.set(m[3],m[4],m[5]);
     uniform.east.value.set(m[0],m[1],m[2]);uniform.south.value.set(m[6],m[7],m[8]);
     camera.position.set(0,0,0);camera.fov=2*Math.atan(width)/rad;
     camera.lookAt(forward);camera.updateProjectionMatrix();camera.updateMatrixWorld(true);
     plot(pick,right,up,forward)
   }
 }
};
