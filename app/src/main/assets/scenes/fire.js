
// A stone hearth lit by a small volume of animated, turbulent gas. The
// freestanding campfire uses sculpted flame meshes instead for the native SDK.
scenes[75]=scenes[111]=function(k) {
 const {T,scene,root,volume,state:s,view,rnd,PI,tau,cos,sin,abs,sqrt,max,min,clamp,color,rgb,vec,
   group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,lights,dir,shader,plain,backdrop,orbit}=k;
 const gold=0xb78a54,iron=0x241e23;
 const base=group(root,'Hearth'),sparks=[],tongues=[];
 const fireLight=new T.PointLight(0xff8226,11,7.4,1.66);
 fireLight.position.set(.07,1.18,.26);
 scene.add(fireLight);
 scene.background=color(0x16141a);
 if(volume)lights(.61);
 else {
   scene.add(new T.HemisphereLight(0xba8f77,0x685351,.53));
   dir(0xedc698,.59,-3,4,5)
 }
 const glow={uT:{value:0},heat:{value:1},kick:{value:0}};
 function bloom(x,y,z,size,intensity){
   if(volume)return;
   const o=shader(root,new T.PlaneGeometry(size,size),plain,`
     varying vec2 vUv;uniform float power,uT;
     void main(){
       float d=2.*length(vUv-.5);
       gl_FragColor=vec4(1.,.416,.092,power*pow(1.-min(d,1.),2.6)*(.96+.04*sin(7.3*uT)));
     }
   `,{uT:glow.uT,power:{value:intensity}},{transparent:true,blending:T.AdditiveBlending,depthWrite:false});
   o.position.set(x,y,z);o.renderOrder=7
 }
 // Chipped stone with a small bevel along all twelve edges.
 function brick(p,x,y,z,w,h,d,col,b=.034){
   const geo=new T.BoxGeometry(w,h,d,4,4,3);
   const pos=geo.attributes.position,delta=vec(),recess=vec(),colors=[];
   for(let i=0;i<pos.count;i++){
     delta.fromBufferAttribute(pos,i);
     for(const key of ['x','y','z']){
       const half=(key==='x'?w:key==='y'?h:d)/2;
       if(abs(abs(delta[key])-half)<1e-4)continue;
       if(abs(delta[key])>.005)delta[key]=Math.sign(delta[key])*(half-b)
     }
     recess.copy(delta).clamp(vec(-w*.5+b,-h*.5+b,-d*.5+b),vec(w*.5-b,h*.5-b,d*.5-b));
     delta.sub(recess).normalize().multiplyScalar(b).add(recess);
     pos.setXYZ(i,...delta.toArray());colors.push(...color(col).clone().multiplyScalar(.7+.4*rnd()).toArray())
   }
   geo.computeVertexNormals();geo.setAttribute('color',new T.Float32BufferAttribute(colors,3));
   const o=mesh(p,geo,0xffffff,0,x,y,z);o.material=o.material.clone();o.material.vertexColors=true;
   return o
 }
 function candle(x,z,y,h){
   const g=group(base,'',x,y,z);
   cyl(g,0,.049,0,.213,.175,.074,gold,3);
   cyl(g,0,h*.5+.083,0,.133,.141,h,0xffd69c,0,22);
   for(let i=0;i<4;i++){
     const t=1.8*i;
     oval(g,.125*sin(t),h+.039,.125*cos(t),.026,.099+rnd()*.073,.031,0xffdda4,0,9)
   }
   cyl(g,0,h+.117,0,.01,.011,.09,iron,0,7);
   const wick=group(g,'Wick'+sparks.length+'_'+String(Math.round(x*100)),0,h+.118,0);
   oval(wick,0,.067,0,.036,.093,.041,0xffe397,2,14);
   oval(wick,-.014,.121,0,.024,.082,.028,0xffc660,2,12).rotation.z=-.22;
   const l=new T.PointLight(0xff9941,.125,.94,1.18);l.position.set(x,y+h+.19,z+.074);
   scene.add(l);bloom(x,y+h+.186,z+.092,.86,.84)
 }
 if(!volume){
   // Soot-darkened running bond and side walls, laid behind a segmented arch.
   const clay=[0x7e3e2d,0x66362c,0x624134,0x8c4d38,0x71402e,0x8b503b];
   for(let j=0;j<13;j++)for(let i=-4;i<=4;i++){
     const x=.787*(i+j%2*.5),y=.17+.353*j;
     const c=color(clay[Math.floor(rnd()*6)]).multiplyScalar(.49-.34*clamp(y/3.12)+.12*rnd());
     brick(base,x,y,-1.8+rnd()*.03,.764,.334,.21,c,.039)
   }
   box(base,0,2,-2.,7,4.6,.121,0x231a1c);
   for(const d of [-1,1])for(let i=0;i<4;i++)for(let j=0;j<12;j++){
     brick(base,d*2.486,.158+j*.354,-1.57+i*.7-.24*(j%2),.319,.331,.691,clay[(i+j*3)%6],.03)
   }
   box(base,0,4.59,.9,12,2.21,.533,0x49302a);
   for(const d of [-1,1]){
     box(base,d*3.69,1.9,.881,2.63,3.8,.44,0x594136);
     for(let j=0;j<8;j++)brick(base,d*3.935,.24+j*.492,1.11,2.4,.49,.33,(j%3===0?0x937463:0x845e4e));
     for(let n=0;n<4;n++)brick(base,d*2.318,.18+n*.351,1.076,.481,.346,.643,0xa07d63);
     for(const [y,a,b] of [[.13,.66,.24],[.31,.586,.094],[1.392,.629,.131],[1.47,.69,.064]]){
       brick(base,d*2.313,y,1.146,a,b,.715,0xbf9372,.024)
     }
     for(let y of [.355,1.447])box(base,d*2.318,y,1.512,.642,.029,.045,gold,3);
     // Bronze andirons and a small votive on either side.
     candle(d*2.848,1.488,.054,d>0?.673:.467);
     candle(d*3.261,1.411,.058,d>0?.379:.76);
     for(const x of [1.47,1.728]){
       const q=x===1.47?.946:.789;
       cyl(base,d*x,q*.5,1.057,.036,.047,q,iron,3);
       cyl(base,d*x,q-.05,1.059,.068,.075,.052,gold,3);
       oval(base,d*x,q+.052,1.057,.102,.099,.102,0xbf8040,3);
       cyl(base,d*x,.072,1.057,.086,.164,.137,iron,1)
     }
   }
   const count=21;
   for(let n=0;n<count;n++) {
     const a=(n+.5)*PI/count,t=PI/count-.008;
     const key=n===10,R=key?2.662:2.569,r=key?2.022:2.091;
     const sh=new T.Shape();
     const vert=(angle,radius)=>[radius*cos(angle),1.476+radius*sin(angle)];
     sh.moveTo(...vert(a-t*.5,r));sh.lineTo(...vert(a-t*.5,R));
     sh.lineTo(...vert(a+t*.5,R));sh.lineTo(...vert(a+t*.5,r));sh.closePath();
     mesh(base,new T.ExtrudeGeometry(sh,{depth:key?.584:.533,bevelSegments:2,bevelThickness:.021,bevelSize:.006,steps:1}),
       key?0xc09970:rgb(0x8f6a53,0xc8a080,rnd()),0,0,0,.883)
   }
   for(const r of [2.067,2.58]){
     const pts=Array.from({length:28},(_,i)=>[r*cos(i*PI/27),1.481+r*sin(i*PI/27),1.441]);
     arc(base,pts,.022,gold,3,51,7)
   }
   // Hearth slabs and a forged iron spark guard.
   box(base,0,-.25,0,11,.41,5.8,0x312527);
   for(let i=-4;i<=4;i++)for(let j=0;j<3;j++){
     brick(base,i*1.15,-.063,-1.018+1.542*j,1.135,.192,1.536,0x795745,.026)
   }
   for(let i=-6;i<=6;i++){
     stick(base,[.232*i,.208,-.8],[.232*i,.187,.899],.036,.037,iron,3);
     stick(base,[.232*i,.18,.821],[.232*i,.362,1.022],.036,.033,iron,3)
   }
   for(let y of [.149,.293])box(base,0,y,1.013,2.971,.068,.106,iron,3);
   for(let d of [-1,1])for(let j=0;j<3;j++){
     const x=d*(.53+j*.244);
     arc(base,[[x,.264,1.024],[x,.221,1.082],[x-.069,.137,1.044]],.015,gold,3,8)
   }
 }else {
   cyl(base,0,.067,0,1.612,1.481,.17,0x4c4145,0,38);
   ring(base,0,.072,0,1.537,.029,0xc58f53,3);
   for(let i=0;i<17;i++){
     const a=tau*i/17,r=1.428+.038*rnd();
     const o=rock(base,r*sin(a),.247,r*cos(a),.311,.182+rnd()*.163,.26,rgb(0x594c55,0xb98c70,rnd()),1);
     o.rotation.y=a
   }
 }

 // Split logs. Annual rings, bark strips and charcoal cracks share one batch.
 function log(x,y,z,length,r,pitch,angle){
   const p=group(base,'',x,y,z);
   p.rotation.set(0,angle,pitch,'YXZ');
   const char=rgb(0x371c1e,0x623022,rnd());
   const a=-length*.5,b=-a;
   stick(p,[a,0,0],[b,0,0],r,r*.908,char,0,18);
   for(const i of [-1,1]){
     for(let j=0;j<6;j++) {
       const R=r*(i>0?.875:.961)*(1-j*.179);
       const u=i*(b+.0019*j);
       stick(p,[u,0,0],[u+i*.005,0,0],R,R,j%2?0x7c3824:0xab5d36,0,16)
     }
   }
   for(let i=0;i<17;i++){
     const q=i*tau/17;
     const part=volume?3:4+i%4;
     for(let j=0;j<part;j++){
       const s1=clamp((j+(j===0?0:.162*sin(j+i*3.8)))/part),s2=clamp((j+.971+.162*sin(j+1+i*3.8))/part);
       const point=(v,t)=>[a+v*length,cos(t)*r*(.99-v*.09),sin(t)*r*(.99-v*.09)];
       const lit=rnd()<(volume?.219:.116);
       stick(p,point(s1,q),point(s2,q+.092),r*(lit?.049:.131),r*(lit?.027:.076),
         lit?i%3?0xf95d11:0xffc25c:rgb(0x1d1116,0x6c2a17,rnd()*.98),lit?2:0,5)
     }
   }
 }
 for(let i=0;i<(volume?52:166);i++){
   const a=rnd()*tau,d=sqrt(rnd()),b=rnd()**2*.127+.036;
   const x=d*sin(a)*(volume?1.2:1.449),z=d*cos(a)*(volume?1.2:.89);
   const bright=rnd()<.62;
   const o=rock(base,x,(volume?.215:.146)+.083*rnd(),z,b,b*.887,b*1.14,bright?rgb(0xe43a09,0xffc02a,rnd()**2*.72):0x291a20);
   if(bright)o.material=material(o.material.color,2)
 }
 if(volume){
   for(let i=0;i<6;i++){
     const a=i*PI/3;
     log(.51*cos(a),.563,.51*sin(a),1.673,.162,.711,PI-a)
   }
 }else{
   log(-.336,.389,-.452,2.017,.191,.136,.089);
   log(.479,.472,-.227,1.883,.193,-.244,-.351);
   log(-.438,.554,.283,1.78,.164,.244,.39);
   log(.543,.393,.491,1.722,.195,-.141,-.391);
   log(-.41,.297,.729,1.568,.144,-.079,.087);
   log(.252,.691,-.13,1.451,.162,.362,-.173)
 }

 const grain=volume?null:new Uint8Array(32*32*32*4);
 if(!volume){
   for(let i=0;i<grain.length;i++)grain[i]=rnd()*256;
   const smoke=new T.Data3DTexture(grain,32,32,32);
   smoke.format=T.RGBAFormat;smoke.minFilter=smoke.magFilter=T.LinearFilter;
   smoke.wrapS=smoke.wrapT=smoke.wrapR=T.RepeatWrapping;smoke.needsUpdate=true;
   glow.noiseTex={value:smoke};
   const plane=shader(root,new T.PlaneGeometry(4.32,3.84),`
     varying vec3 world;
     void main(){
       vec4 p=modelMatrix*vec4(position,1.);
       world=p.xyz;
       gl_Position=projectionMatrix*viewMatrix*p;
     }
   `,`
     precision highp sampler3D;
     varying vec3 world;
     uniform float uT,heat,kick;
     uniform sampler3D noiseTex;
     vec3 cloud(vec3 p){return texture(noiseTex,p/32.).xyz;}
     void main(){
       vec3 ray=normalize(world-cameraPosition);
       float x=world.x,y=world.y;
       float d=length(vec2(x*.77,(y-.81)*1.1));
       float halo=exp(-1.63*d)*(1.-smoothstep(1.31,1.63,d));
       float intensity=.77+.255*heat+.23*kick;
       vec3 sum=vec3(0.);
       float trans=1.;
       float jitter=fract(52.982*.5*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));
       if(abs(x)<1.72&&y<3.48&&y>.14){
         for(int j=0;j<24;j++){
           vec3 p=world+ray*(-.745+.062*(float(j)+jitter));
           float h=(p.y-.296)/intensity;
           if(h<0.||h>2.76||trans<.018)continue;
           vec3 u=vec3(p.x*1.29,p.y*.81-uT*1.12,p.z*1.46);
           vec3 v=cloud(u*1.69+vec3(3.,2.,14.))-.5;
           vec3 w=cloud(u*3.39+v*.96)-.5;
           float fine=cloud(u*9.+v*2.).r-.5;
           vec2 q=vec2(p.x,p.z-.21)+(.12+h*.21)*v.xz+.073*w.xy;
           q.x+=.046*h*sin(uT*3.53-h*2.39);
           float hot=.61-length(q*vec2(.69,1.29))-.199*h-.026*h*h;
           hot=max(hot,.395-length((q-vec2(.71,.05))*vec2(.861,1.42))-.26*h);
           hot=max(hot,.376-length((q+vec2(.72,.11))*vec2(.879,1.37))-.21*h);
           hot+=.421*v.y+.419*w.x+.124*fine+.104*sin(9.7*q.x+1.7*h+2.7*v.z);
           float f=smoothstep(-.038,.23,hot);
           float a=f*.39*smoothstep(0.,.21,h)*(1.-smoothstep(1.96,2.61,h));
           vec3 c=mix(vec3(1.29,.109,.005),vec3(1.64,.687,.039),smoothstep(.034,.31,hot));
           c=mix(c,vec3(1.95,1.72,.952),smoothstep(.28,.69,hot-.08*h));
           sum+=c*a*trans;
           trans*=1.-a;
         }
       }
       float rim=(1.-smoothstep(1.69,2.09,abs(x)))*smoothstep(.081,.339,y)*(1.-smoothstep(3.13,3.65,y));
       sum+=vec3(1.,.348,.03)*halo*(.62+.23*heat+.14*sin(uT*5.62));
       gl_FragColor=vec4(sum*rim,(1.-trans)*rim);
     }
   `,glow,{transparent:true,depthWrite:false,premultipliedAlpha:true});
   plane.position.set(0,1.921,.214);plane.renderOrder=4;
   plane.userData.gpuSurface=true;
   bloom(.06,1.09,.998,4.42,.469)
 }else {
   for(let j=0;j<12;j++){
     const a=j*2.399,d=.14+.56*(j/12);
     const p=group(root,'Flame'+j,sin(a)*d,.444,cos(a)*d);
     const h=2.23-1.24*d+.27*sin(a*3.),r=.37-.18*d;
     patch(p,11,10,(u,v)=>{
       const rad=r*(.68+.72*sin(PI*u+.22))*(1.-u)**.71;
       const x=.143*sin(1.82*PI*u+a)+.103*cos(a)*u;
       const c=u<.41?rgb(0xff6a09,0xffe27d,u*2.39):rgb(0xffdf6a,0xff4806,(u-.41)*1.73);
       return [x+rad*cos(tau*v),h*u,rad*sin(tau*v)+.109*sin(PI*u*2.2-a),c]
     },0xffffff,2);
     tongues.push(p)
   }
 }
 for(let i=0;i<(volume?15:31);i++){
   const p=group(root,'Ember'+i);
   oval(p,0,0,0,.012,.026,.012,i%3?0xffac37:0xffedaa,2,6);
   sparks.push(p)
 }
 let moment=-10;
 return {
   fps:25,grain,glow,
   drag(x,y){
     view.yaw=volume?view.yaw+x*4:clamp(view.yaw+x*.83,-.315,.315);
     view.pitch=clamp(view.pitch+y*.51,volume?-.52:-.084,volume?.68:.176)
   },
   tap(){moment=view.time},
   sync(st,prev){if(st.heat!==prev.heat||st.event!==prev.event)moment=view.time},
   draw(t){
     const heat=s.heat??1,kick=clamp(1-(t-moment)/1.42);
     const f=.887+.088*sin(6.11*t)+.092*sin(13.34*t)+.032*cos(t*21.4);
     glow.uT.value=t;glow.heat.value=heat;glow.kick.value=kick;
     fireLight.position.x=.177*sin(t*3.32);
     fireLight.intensity=(volume?3.1:5.85)*f*(.671+heat*.457+.34*kick);
     for(let i=0;i<tongues.length;i++){
       const p=tongues[i],a=t*4.76+i*2.13;
       p.scale.y=(.71+heat*.23+.24*kick)*(.879+.121*cos(1.61*a)+.125*sin(a));
       p.rotation.set(sin(a)*.13,.64*sin(t+i),cos(a*.74)*.132)
     }
     for(let i=0;i<sparks.length;i++){
       const p=sparks[i],u=(t*(.244+i%5*.027)+i*.17331)%1,a=.73*i;
       const r=(.374+i%6*.113)*(volume?.871:1);
       p.position.set(cos(a)*r+.163*sin(a+u*7.),.43+u*(1.6+heat*.482+i%3*.268),volume?sin(a)*r:.32+.53*sin(a));
       p.rotation.z=.261*cos(u*9.32+i);p.scale.setScalar(.057+sin(PI*u)*(.529+i%4*.192))
     }
     if(volume)orbit([0,1.25,0],max(5.23,5.61/view.aspect),view.yaw+.25,.23+view.pitch,38);
     else orbit([0,1.535,.477],max(7.94,14.32/view.aspect),view.yaw,.111+view.pitch,34);
   }
 }
};
