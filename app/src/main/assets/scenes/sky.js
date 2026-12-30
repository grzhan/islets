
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
 const image=new Image(),galaxy=new T.Texture(image);
 galaxy.wrapS=T.RepeatWrapping;galaxy.minFilter=T.LinearFilter;galaxy.generateMipmaps=false;
 image.src=conf.galaxy;
 const ready=image.decode().then(()=>{galaxy.needsUpdate=true});
 const uniform={
   choice:{value:0},guide:{value:0},aspect:{value:1},uT:{value:0},width:{value:1},
   forward:{value:vec()},rightward:{value:vec()},upward:{value:vec()},zenith:{value:vec()},east:{value:vec()},south:{value:vec()},milkyWay:{value:galaxy}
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
       float edge=min(.74,.583*fwidth(st.y));
       float r=length(st);
       float dist=abs(st.y);
       if(dir.y<-.0015&&category<4.5){discard;}
       if(category<1.5){
         // Approximate the catalogue B-V colour with a cool, white and
         // amber sequence. The flux curve is compressed for small panels.
         float k=clamp((6.36-kind.x)/6.36,0.,1.);
         vec3 tint=mix(vec3(.51,.694,1.),vec3(1.,.935,.81),smoothstep(-.23,.61,kind.z));
         vec3 rgb=mix(tint,vec3(1.,.477,.204),smoothstep(.61,1.68,kind.z));
         float core=(.327+1.283*k)*exp(-78.*r*r);
         float halo=(.124+.489*k*k)*exp(-5.86*r);
         float beam=(exp(-33.*abs(st.x))+exp(-33.*abs(st.y)))*max(0.,1.-r);
         float glint=beam*.496*smoothstep(.59,.992,k);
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
         float wire=(1.-smoothstep(.18-edge,.18+edge,dist))*.436;
         return vec4(vec3(.419,.689,.916)*wire,wire*.593);
       }
       if(category<4.5){
         if(guide>.5)return vec4(0.);
         float chart=(1.-smoothstep(.246-edge,.246+edge,dist))*.204;
         return vec4(vec3(.418,.679,.801)*chart,chart*.69);
       }
       if(category<5.5)return vec4(.393,.646,.726,.71);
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
   line(local(a,.003),local(a,i%5?.013:.031),0,i%5?.0015:.00294,5)
 }
 const directions=[[[0,0],[0,1],[.66,0],[.66,1]],[[.66,1],[0,1],[0,.5],[.55,.5],[0,.5],[0,0],[.66,0]],
    [[.66,1],[0,1],[0,.5],[.66,.5],[.66,0],[0,0]],[[0,1],[.14,0],[.33,.57],[.53,0],[.68,1]]];
 directions.forEach((ch,i)=>{
   let prev=null;
   for(const [x,y] of ch){
     const p=local(i*PI/2+(x-.33)*.064,-.095+.064*y);
     if(prev)line(prev,p,i,.0045,6);prev=p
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
   uniform sampler2D milkyWay;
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
     vec3 dust=mix(vec3(.367,.419,.714),vec3(.763,.509,.366),smoothstep(.18,.57,band));
     vec3 stars=field*dust+vec3(.068,.127,.209)*band;
     float clarity=.416+.584*smoothstep(.0,.322,h);
     vec3 celestial=dusk+stars*clarity*(.98+guide*.149);
     vec3 air=vec3(.128,.227,.287)*exp(-11.8*abs(h))+vec3(.244,.104,.082)*exp(-35.*abs(h));
     // A continuous landscape below the geometric horizon. Its azimuth
     // belongs to the observer, and never drifts with the star field.
     float az=atan(dot(ray,east),dot(ray,south));
     float crag=.026*sin(4.*az)+.013*sin(13.*az+.63)+.007*cos(38.*az)
       +.004*sin(87.*az+1.37)+.0022*cos(193.*az);
     float sierra=-.069+crag-.008*sin(7.*az+.41);
     float heights=-.17+.045*sin(2.*az-.61)+.016*sin(11.*az)+.013*cos(33.*az+1.)-crag*.34;
     float trees=-.241+.057*sin(6.*az+.86)+.015*cos(16.*az)-.006*sin(44.*az)+.007*cos(160.*az)*sin(312.*az);
     vec3 mist=mix(vec3(.13,.206,.378),vec3(.417,.457,.601),exp(11.*min(0.,h)));
     vec3 farBlue=mix(vec3(.113,.152,.257),vec3(.19,.285,.427),smoothstep(0.,.13,sierra-h));
     vec3 midBlue=mix(vec3(.047,.084,.167),vec3(.123,.181,.236),smoothstep(0.,.12,heights-h));
     vec3 ground=mix(vec3(.013,.021,.052),vec3(.046,.073,.113),exp(-9.*max(0.,trees-h)));
     vec3 land=mix(ground,midBlue,smoothstep(trees-.003,trees+.003,h));
     vec3 below=mix(mix(land,farBlue,smoothstep(heights-.003,heights+.003,h)),mist,smoothstep(sierra-.003,sierra+.002,h));
     vec3 c=mix(below,celestial+air,smoothstep(-.014,.0001,h));
     gl_FragColor=vec4(c,1.);
   }
 `,uniform);
 const inverse=new T.Matrix4();
 let follow=true,prev=-2;
 return {
   still:true,uniform,ready,earth,catalogSize:bytes.length/6,
   saveCamera:()=>({follow,prev}),
   restoreCamera:p=>{follow=p.follow;prev=p.prev},
   release(){galaxy.dispose()},
   drag(x,y){follow=false;view.yaw-=x*view.aspect*uniform.width.value*2.18;view.pitch=clamp(view.pitch+y*uniform.width.value*2.21,.056,1.568)},
   tap(){follow=true},
   reset(){follow=true},
   sync(state,last){if(state.reset!==last.reset)follow=true},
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
     camera.lookAt(forward);camera.updateProjectionMatrix()
   }
 }
};
