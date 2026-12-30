
// A planted tank and a solitary arowana. Every fish has a lathed body,
// paired fins, gill covers and a separate caudal joint.
scenes[74]=scenes[110]=scenes[112]=function(k){
 const {T,id,root,scene,volume,state:s,view,rnd,PI,tau,sin,cos,abs,pow,sqrt,max,min,clamp,vec,color,rgb,
   group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,dir,lights,shader,plain,backdrop,shade,orbit}=k;
 const dragon=id===110;
 const uniforms={uT:{value:0},aspect:{value:2},sky:{value:vec()},bed:{value:vec()},tint:{value:vec()}};
 const themes=dragon?
   [[0x174358,0x020e21,0x36cada],[0x55373a,0x130f1d,0xffc783],[0x445486,0x0d1635,0xafa9ff]]:
   [[0x0d93a8,0x042b4c,0x99fff2],[0x2671af,0x171747,0x77d8ff],[0x21897d,0x063337,0xffffb7]];
 const mode=s.decor||0;
 const fill=lights(dragon?.87:1.03,0xcbeaff,0x6693b0);
 dir(dragon?0x8ce4ff:0x68ffff,2.6,1,4,-3);
 function palette(){
   const [a,b,c]=themes[s.decor||0];
   for(const [n,h] of [['sky',a],['bed',b],['tint',c]])uniforms[n].value.fromArray(color(h).convertLinearToSRGB().toArray());
   fill.color.copy(rgb(c,0xffffff,.54))
 }
 palette();
 backdrop(`
 uniform vec3 sky,bed,tint;
 void main(){
   vec2 p=vUv-.5; p.x*=aspect*.5;
   float t=uT*.37, v=1.-vUv.y;
   float u=p.x-.26*v-.084*sin(t*.46)-.17;
   float edge=1.-smoothstep(.23,.87,abs(p.x));
   float n=.5+.5*sin(35.*u+t+.9*sin(u*59.-t));
   float r=.5+.5*sin(u*13.+sin(t*1.1-27.*u)+.11*sin(90.*u-t));
   float h=.5+.5*sin(88.*u+.84*t+1.2*sin(30.*u-t*.9));
   float sun=exp(-2.8*length(vec2(u+.31,v*1.36)));
   vec3 col=mix(bed,sky,.1*edge+.88*(1.-v)*(.54+.46*edge));
   col+=tint*sun*(.57+.28*r+.27*pow(h,4.));
   col+=tint*pow(1.-v*.96,1.4)*(.12*r+.048*h+.055*n+.023*sin(u*102.+t));
   vec2 a=vec2(p.x*aspect*12.,.95/(v+.035));
   vec2 b=.36*a.yx+vec2(t,-t);
   float wave=sin(a.x+.7*sin(a.y-t)+sin(b.x+b.y))+cos(a.y+sin(.8*a.x-t*.7))+sin(1.67*a.x+sin(a.y*1.1+t));
   col+=tint*exp(-9.*v)*(.24+.4*exp(-3.*abs(wave)));
   float bedEdge=.10+.028*sin(p.x*13.)+.015*sin(p.x*41.+.4)+.027*cos(22.*p.x+2.1)+.8*p.x*p.x;
   col=mix(col,bed,.46*(1.-smoothstep(bedEdge-.02,bedEdge+.023,vUv.y)));
   gl_FragColor=vec4(col,1.);
 }`,uniforms);
 const aquarium=group(root,'Reef');
 const {sweep,smoothJoin}=k;
 const smooth=a=>(a=clamp(a),a*a*(3-2*a));
 const ramp=(a,b,t)=>smooth((t-a)/(b-a));
 const span=volume?4.416:8,depth=volume?1.936:4.26;
 // The miniature has no fixed background. The pigment belongs to the
 // water and to the substrate, so their parallax survives a full walk around.
 const {mapTile}=k;
 let shimmer,shaft,pearl,upperShell,crab;
 // Two sets of refracted folds pinch into brighter pools at a crossing.
 function lace(x,z){
   const a=x+.145*sin(3.63*z+sin(x*2.43))+.082*cos(x*4.6+z*1.306);
   const b=z+.18*cos(2.826*x+cos(x*1.31))+.067*sin(1.46*x-4.92*z);
   const p=sin(a*5.31+.78*cos(b*4.216))+cos(b*5.763-1.21*sin(2.626*a));
   const q=sin(a*8.121+b*3.11+cos(b*1.81))+cos(b*8.35-a*2.932);
   const r=abs(p+.324*q+.071),l=abs(q+.251*p-.149);
   return .281*Math.exp(-4.39*r)+.19*Math.exp(-7.51*l)+.639*Math.exp(-16*min(r,l))*(.51+.42*cos(a*4.5+b))
 }
 function bedMap(u,v,noise){
   const x=span*(2*u-1),z=depth*(1-2*v);
   const wind=sin(1.93*x-.227*z)+.63*cos(2.79*z-.813*x);
   const wave=sin(z*17.3+wind*1.724+.84*sin(3.51*x+.54*z));
   const fine=noise(),grain=(noise()+noise()-1)*16;
   const glint=fine>.991?44:fine<.036?-31:0;
   const caustic=lace(x-.616,z+.481);
   const pond=ramp(4.767,.11,abs(x+.254*wind))*.54+.46;
   const base=pond*(.764+.077*wind+.158*wave*wave+.108*wave+.107*noise());
   const green=.166*sin(x*1.73+z*4.3)+ramp(1.121,-1.886,z);
   const value=grain+glint+39*caustic;
   return [101+114*base+value-25*green,118+83*base+value+41*caustic,116+57*base+value+51*caustic+7*green]
 }
 function sunMap(u,v){
   const x=(u-.5)*8.867,z=(.5-v)*3.964;
   const rib=.5+.5*cos(7.28*z+sin(4.87*x-z)+1.332*cos(z*5.63+x*1.2));
   const w=lace(1.37*x+.31,z*1.827);
   const ping=w*.911+.118*rib;
   const beam=Math.exp(-1.16*((x+1.18)**2+(z+.58)**2));
   return [25+202*ping+71*beam,151+113*ping+69*beam,185+73*ping+66*beam,.39+.37*w+.14*rib+.221*beam]
 }
 function tankLight(){
   const glow=(opacity,front=false)=>new T.MeshBasicMaterial({color:0xffffff,opacity,transparent:true,depthWrite:false,side:front?T.FrontSide:T.DoubleSide});
   const surface=glow(.635);
   surface.map=mapTile(512,256,sunMap);
   const swell=(x,z)=>.014*(sin(x*4+z*.94)+cos(4.71*z+sin(x*3.6))+.46*sin(8*x+z*11));
   const top=patch(aquarium,95,43,(u,v)=>{
     const x=(u-.5)*8.867,z=(.5-v)*3.964;
     return [x,2.034+swell(x,z),z]
   },surface);
   top.userData.optics=[.154,.876,false];
   // We only see a far wall through the water. This preserves the contrast
   // of the fish from either side, without the opacity of a blue box.
   for(const side of [-1,1])for(const along of [true,false]){
     const fog=glow(.642,true);
     const veil=patch(aquarium,along?116:52,26,(u,v)=>{
       const a=(u-.5)*(along?8.867:3.964);
       const x=along?a:side*4.433,z=along?side*1.98:a;
       const y=-1.937+v*(3.968+swell(x,z));
       const ray=a+.263*y;
       const streak=.54+.249*cos(ray*9.14+sin(3.856*ray))+.174*sin(ray*25.7)+.089*sin(52*ray);
       const light=ramp(-1.533,2.167,y);
       const shade=rgb(0x022441,0x0089ac,light);
       shade.lerp(color(0x8ffbf9),(.12+.71*streak*streak)*v**3);
       return [x,y,z,shade,.808-.196*light+.128*streak]
     },fog,0,along?side>0:side<0);
     veil.userData.optics=[.203,.796,true]
   }
   // Soft elliptical light volumes. They are narrowest at the surface.
   shaft=group(root,'Shaft');
   for(const [x,z,r,h] of [[-1.746,-.681,.743,.161],[-1.223,-.236,.265,.197],[-.314,-.823,.296,.193],[1.856,-.74,.881,.118],[2.357,-.357,.154,.141]]){
     const tube=patch(shaft,34,21,(u,v)=>{
       const a=u*tau,w=r*(.719+.97*v);
       const px=x+w*sin(a)+v*.878;
       const pz=z+w*.611*cos(a)+.121*v;
       const light=.571+.218*cos(6*a+.434*sin(3*a))+.109*cos(13*a);
       const fade=(1-v)**2*(.522+.478*ramp(0,.087,v));
       return [px,2.032-3.682*v,pz,rgb(0x76d5ff,0xe0ffff,.72*light),light*fade]
     },glow(h,true),0,true);
     smoothJoin(tube,34,21);
     tube.userData.optics=[.095,.972,true]
   }
   shimmer=group(root,'Shimmer');
   const surf=glow(.736);
   surf.map=mapTile(512,256,(u,v)=>{
     const x=u*8.13,z=v*3.55,beam=.67+.33*cos(2.17*x+.33*z);
     const v0=lace(x*1.27+5.34,z*2.741);
     const edge=ramp(0,.057,min(u,v,1-u,1-v));
     return [189,255,254,edge*beam*clamp((v0-.223)*1.31)]
   });
   const eddy=patch(shimmer,95,42,(u,v)=>{
     const x=(u-.5)*8.231,z=(.5-v)*3.561;
     return [x,2.037+swell(x+.036,z-.019),z]
   },surf);
   eddy.userData.optics=[.15,.984,false]
 }
 if(volume){
   const lacquer=0x183544,ink=0x102535,band=0xd6ac67;
   box(aquarium,0,-2.191,0,9.18,.291,4.176,lacquer,1,.091,4);
   box(aquarium,0,-2.019,0,9.132,.195,4.133,ink,1,.057,3);
   box(aquarium,0,-2.114,0,9.19,.041,4.173,band,3,.018,2);
   for(const i of [-1,1]){
     for(const j of [-1,1])cyl(aquarium,4.138*i,-2.342,j*1.664,.211,.222,.118,ink,1,22,.03);
     box(aquarium,0,-1.898,2.004*i,9.045,.263,.079,lacquer,1,.029,2);
     box(aquarium,4.48*i,-1.898,0,.088,.264,4.077,lacquer,1,.029,2);
     box(aquarium,0,-1.793,2.05*i,8.981,.027,.01,band,3);
     box(aquarium,4.532*i,-1.793,0,.012,.028,4.001,band,3);
     for(let j=0;j<2;j++){
       const a=j?.227:.281;
       const path=Array.from({length:9},(_,n)=>[(n/4-1)*a,-1.969+.028*sin(PI*n/4)+j*.074,2.075*i]);
       sweep(aquarium,path,u=>.014*sin(PI*u),band,3,14,6)
     }
   }
   const pane=new T.MeshPhongMaterial({color:0x68d2f7,transparent:true,opacity:.042,side:T.DoubleSide,depthWrite:false});
   const edge=new T.MeshPhongMaterial({color:0xa0f7ff,transparent:true,opacity:.428,side:T.DoubleSide,depthWrite:false});
   tankLight();
   box(aquarium,0,.128,0,8.931,4.21,3.991,pane,0,.044,4);
   for(const i of [-1,1]){
     for(const j of [-1,1]){
       stick(aquarium,[i*4.457,-1.836,j*1.983],[i*4.457,2.233,j*1.983],.031,.021,edge,1,12);
       const path=[[4.365*i,2.198,j*1.99],[4.427*i,2.191,j*1.982],[i*4.456,2.127,j*1.96]];
       sweep(aquarium,path,.018,0xc5ffff,1,10,7)
     }
     box(aquarium,0,2.217,1.99*i,8.962,.048,.069,edge,0,.021);
     box(aquarium,4.447*i,2.217,0,.067,.048,4.054,edge,0,.021);
     box(aquarium,0,2.225,1.989*i,8.81,.018,.019,0x83cfdb,1);
     box(aquarium,4.446*i,2.225,0,.019,.018,3.997,0x83cfdb,1)
   }


   const shine=new T.MeshPhongMaterial({color:0xc9ffff,transparent:true,opacity:.39,side:T.DoubleSide,depthWrite:false});
   for(const side of [-1,1]){
     const line=(x,z)=>[x,2.044+.013*sin(4.17*x+z)+.009*cos(4.4*z+sin(x*3.41)),z];
     sweep(aquarium,Array.from({length:22},(_,i)=>line(-4.41+i*.42,side*1.972)),.0094,shine,1,68,6);
     sweep(aquarium,Array.from({length:15},(_,i)=>line(4.419*side,(i-7)*.279)),.0094,shine,1,44,6);
     for(let j=0;j<2;j++){
       const p=(j?1:-1)*side;
       const streak=[[3.71*p,2.079,side*2.],[3.982*p,1.858,side*2.],[4.26*p,1.482,side*2.]];
       sweep(aquarium,streak,u=>.015*pow(max(.0002,sin(u*PI)),.51),shine,1,12,5)
     }
   }
   scene.background=color(0x122a3f)
 }
 const stoneTints=dragon?[0x152937,0x223b49,0x102133,0x414f51]:[0x365969,0x688385,0xa39574,0x35546b];
 const sandA=dragon?0x152633:mode===2?0x526145:mode===1?0x8a6c8b:0x9e8b6b;
 const sandB=dragon?0x385469:mode===2?0xb3a56b:mode===1?0xfed7bd:0xffedc2;
 function floor(x,z){
   const r=sin(.917*x+z*.28);
   const ridge=.063*sin(x*1.21+r*1.63-z*.74)+.04*sin(z*2.4+.483*x);
   const bank=.295*ramp(2.08,4.42,abs(x))*ramp(.476,-2.01,z)+.198*ramp(-.874,-3.05,z);
   return (volume?-1.816:-1.934)+(ridge+bank)*(volume?.493:1)+.013*cos(8.16*x+sin(z*8.14))
 }
 const sand=volume?new T.MeshPhongMaterial({map:mapTile(1024,512,bedMap),shininess:5,specular:0x080909,side:T.DoubleSide}):0xffffff;
 patch(aquarium,volume?83:156,volume?38:87,(u,v,i,j)=>{
   // Continue the regularly spaced bed in front of the camera. Only
   // the distant outer cells grow in size. They use an independent seed
   // so switching between layouts does not move the surrounding coral.
   const inside=volume||i>=19&&i<=137&&j>=33;
   const U=volume?u:(i-19)/118,V=volume?v:(j-33)/54;
   const extend=d=>d*.209+23*pow(max(0,(d-12)/20),3);
   const border=max(19-i,i-137,0);
   const x=volume||U>=0&&U<=1?(U-.5)*span*2:Math.sign(U-.5)*(span+.224*border+20*pow(border/19,5));
   const z=V>=0?(.5-V)*depth*2:depth+extend(33-j);
   const far=volume?0:ramp(3.16,12.181,max(z,.78*abs(x)));
   const grain=inside?rnd():.5+.5*sin(321*i+j*13.113);
   const fleck=inside?rnd():.5+.5*cos(9.27*j+31.578*i);
   const h=floor(x,z)+grain*.018;
   const tint=.37+.13*sin(2.66*x+cos(z*3))+.056*cos(x*6.+z*3.)+.345*fleck;
   const c=rgb(sandA,sandB,tint).multiplyScalar(.43+.41*ramp(4.19,.4,abs(x))+.076*sin(2.8*z));
   if(far>0)c.lerp(color(themes[mode][1]),.893*far);
   return [x,h,z,volume?0xffffff:c]
 },sand);

 if(volume){
   for(const d of [-1,1])for(const along of [false,true]){
     patch(aquarium,along?83:38,4,(u,v)=>{
       const x=span*(along?2*u-1:d),z=depth*(along?d:1-2*u);
       const tint=rgb(sandA,sandB,.236+.324*v+.128*sin(78*u));
       return [x,-1.996+(floor(x,z)+2.013)*v,z,tint.multiplyScalar(.411+.448*v)]
     },0xffffff,0,d<0)
   }
 }else{
   const ripple=shader(root,new T.PlaneGeometry(15.8,7.55,40,16),plain,`
   varying vec2 vUv;uniform float uT;
   void main(){
     vec2 p=vUv*vec2(53.,26.);
     float t=uT*.54;
     float s=sin(p.x+.93*cos(p.y+t))+sin(p.y-.8*sin(p.x+t))+cos(p.x*.72+p.y*.7+t);
     float edge=smoothstep(0.,.14,min(min(vUv.x,1.-vUv.x),min(vUv.y,1.-vUv.y)));
     float f=exp(-4.*abs(s-.73))*.149*edge;
     gl_FragColor=vec4(.47,.98,.98,f);
   }`,uniforms,{transparent:true,blending:T.AdditiveBlending,depthWrite:false});
   ripple.position.y=-1.701;ripple.rotation.x=-PI*.5
 }
 function basalt(x,z,r,h,c,y=floor(x,z)){
   const tone=(p,q,v,f)=>{
     const line=.5+.5*sin(p*6.14+q*17.3+v*2.173+f*4.92);
     const tint=rgb(c,dragon?0x749a94:0xb3b696,.216*ramp(.14,.82,q));
     const fleck=pow(line,7)*.117;
     if(!dragon&&mode!==2){
       const stratum=sin(3.427*p+15.9*q+1.544*sin(5.42*v+2.76*p));
       const vein=.15*pow(.5+.5*stratum,7)*ramp(-.357,.681,q);
       const patch=ramp(.67,.987,.5+.5*cos(9.03*v+3.87*p+sin(q*7.1)));
       tint.lerp(color(0x17516c),.287-.161*q);
       tint.lerp(color(0x47957c),.37*patch*ramp(.009,.971,q));
       tint.lerp(color(0xdec794),vein)
     }
     return tint.multiplyScalar(.486+.388*q+.17*line+fleck)
   };
   if(volume){
     x=clamp(x,-4.39+r*1.16,4.39-r*1.16);z=clamp(z,-1.913+r*1.14,1.913-r*1.14)
   }
   const o=rock(aquarium,x,y+.081*h,z,r,h,r*(.63+rnd()*.188),r>.127?tone:c,r>.321?1:0);
   o.rotation.z=(rnd()-.5)*.48;
   if(volume&&h>.261){
     const pos=o.geometry.attributes.position;
     for(let i=0;i<pos.count;i++)pos.setY(i,max(-.332/h,pos.getY(i)))
   }
   return o
 }
 for(let j=0;j<(volume?82:126);j++){
   const x=(rnd()-.5)*(volume?8.64:10),z=(rnd()-.5)*(volume?3.65:6.38);
   const r=.017+rnd()**4*.154*(.67+abs(x)*.146);
   basalt(x,z,r,r*(.395+.432*rnd()),stoneTints[j%4])
 }
 for(let i=0;i<2;i++){
   const side=i?1:-1;
   for(let j=0;j<9;j++){
     const z=-1.24+j*.278;
     const x=side*(2.98+.67*rnd()+sin(j*.761)*.296);
     const a=.266+.336*rnd();
     basalt(x,z,a,a*(.52+.743*rnd()),stoneTints[(i+j)%4])
   }
 }
 // Ribbon plants turn as they grow. Each blade has a central fold, uneven
 // margins and a thin backlit edge. Flexible roots follow one current.
 const weeds=[];
 function bed(h,x,z,size,style=0){
   const weed=group(root,'Kelp'+h,x,floor(x,z)-.036,z);
   weeds.push(weed);
   const tint=dragon?[0x278d8c,0x5e9377,0x378494]:mode===1?[0xe584b6,0x49abd2,0x7964c8]:
     mode===2?[0x85ca52,0xcfdd5c,0x289f77]:[0x42c19a,0x1cae95,0x93d876];
   const shade=dragon?0x092736:mode===1?0x162657:0x083c49;
   const leaves=style===2?13:style?9:11;
   for(let j=0;j<leaves;j++){
     const a=tau*(j*.38196+.12*rnd()),l=size*(.611+.467*rnd()),w=(style===1?.164:.106)*(.64+.749*rnd());
     const d=(style===1?.55:.619)*(.389+.753*rnd());
     const twist=(1.2+1.35*rnd())*(j%2?1:-1);
     const c=rgb(tint[(j+h)%3],dragon?0x356785:0x1d5868,.39*rnd());
     const wave=sin(j*1.33)*.11;
     patch(weed,style===1?18:20,6,(u,v)=>{
       const b=a+twist*u,left=v*2-1,angle=u*(5.42+1.07*j);
       const curve=pow(sin(PI*u),style===1?.64:.87);
       const r=d*u+wave*sin(u*6.7+.85*j)*u;
       const width=w*left*curve*(1+.078*sin(angle*2.48)+.038*cos(angle*3.1));
       const curl=.041*abs(left)*curve+.066*u**3;
       const X=cos(a)*r+width*cos(b)-curl*sin(b)+.235*u*u;
       const Z=sin(a)*r+width*sin(b)+curl*cos(b);
       const Y=l*u-(style===1?.283:.111)*u**4+.042*left*curve+.007*sin(angle*2.61);
       const tint=rgb(shade,c,.08+.89*pow(u,.798));
       tint.lerp(color(0xc7ffb3),.099*(1-abs(left))**3+.049*abs(left)**5);
       if(!volume)return [X,Y,Z,tint];
       // Leave space for an extra 4.88 degrees of motion from the current.
       // The upper tips curve along the glass instead of punching through.
       const reach=.146*max(0,Y)+.021;
       const inside=h<2?3.027+reach:h===2?2.678+reach:0;
       const bound=4.368-reach;
       const offset=Math.sign(x)*clamp(Math.sign(x)*(x+X),inside,bound)-x;
       return [offset,Y,clamp(Z,-1.887-z,1.887-z),tint]
     },0xffffff,5)
   }
 }
 const stands=volume?
  [[-3.728,-1.371,3.164],[3.657,-1.208,2.942],[3.014,-1.512,2.044],[-2.463,-1.46,1.85],[-3.677,.612,1.163,1],[3.522,.692,1.224,1]]:
  [[-3.78,-1.269,2.671],[3.717,-1.074,2.574],[-2.98,-1.406,2.054],[2.876,-1.572,1.997],
   [-1.472,-1.541,1.391,1],[1.436,-1.694,1.577,1],[-3.941,.585,1.431,1],[3.573,.793,1.476,1],
   [-4.638,-2.96,2.19],[4.711,-3.32,2.642],[-.428,-2.576,1.101],[2.097,-2.47,1.112],
   [-.387,-.952,.785,1],[.923,-.834,.728,1],[-2.247,-3.27,2.612],[1.927,-3.685,2.296],
   [-3.661,-2.95,3.527,2],[3.627,-3.187,3.919,2],[.437,-3.721,1.748,1],[-.966,-3.376,1.49,1]];
 for(const [h,[x,z,y,style]] of stands.entries())bed(h,x,z,y*(dragon?.793:1),style);
 function seafan(x,z,l,clr){
   const c=group(aquarium,'',x,floor(x,z)+.196,z);
   function branch(start,angle,sz,pass){
     const [a,b,d]=start,t=angle+(rnd()-.5)*.337;
     const p=[a+sin(angle)*sz*.437,b+cos(angle)*sz*.562,d+.18*sz];
     const end=[a+sin(t)*sz,b+cos(t)*sz,d+(rnd()-.5)*sz*.76];
     const r=(.018+.0101*pass)*l;
     const tint=rgb(clr,0xffda8b,.21*rnd());
     sweep(c,[start,p,end],u=>r*(1.116-u*.324)*(1+.061*cos(u*12)),
       (u,v)=>rgb(tint,pass?0xffddd3:0xffefaa,pass?.026:.756*ramp(.53,1,u)).multiplyScalar(.76+.119*cos(v*4)+.17*u),0,7,7);
     const R=r*(pass?.953:.819);
     oval(c,...end,R,R,R,pass?tint:0xffd290,1,8);
     if(pass>0){
       const k=(rnd()<.41?1:-1)*(.568+.34*rnd());
       branch(end,t*.722+k,sz*.787,pass-1);
       branch(end,t*.563-k*.431,sz*(.72+.255*rnd()),pass-1)
     }
   }
   for(let i=0;i<3;i++)branch([(i-1)*.11,0,(i-1)*.07],(i-1)*.49+(rnd()-.5)*.42,l*(.216+rnd()*.12),2);
   basalt(x,z,.294,.22,stoneTints[1])
 }
 // Fluted sponges with scalloped, rolled lips and a shadowed interior.
 function sponge(x,z,tone,size){
   for(let i=0;i<6;i++){
     const a=i*2.4,r=.19*sqrt(i/5)*size,k=.042+.06*rnd(),h=size*(.56+.19*rnd()-.066*i);
     const X=x+sin(a)*r,Z=z+cos(a)*r;
     const p=group(aquarium,'',X,floor(X,Z)+.17,Z);
     p.rotation.set(.346*cos(a),0,-.451*sin(a));
     const profile=[
       [.612,0,.11],[.699,.396,.28],[.913,.716,.45],[.958,.912,.79],[1.,.986,.973],
       [.839,1.,1.],[.752,.969,.727],[.719,.81,.19],[.638,.51,.032],[0,.486,.012]
     ];
     const m=patch(p,21,profile.length-1,(u,v,I,J)=>{
       const [d,y,b]=profile[J],l=u*tau;
       const R=d*k*size*(1+.067*sin(l*3+.31*y));
       const tint=rgb(0x3c2248,tone,b);
       if(J===4||J===5)tint.lerp(color(0xffecaa),.47);
       return [R*sin(l),y*h+.015*sin(l*3+4*y)*y*y,R*cos(l),tint]
     },0xffffff);
     smoothJoin(m,21,profile.length-1)
   }
 }
 function anemone(x,z,c,size){
   const p=group(aquarium,'',x,floor(x,z)+.049,z);
   basalt(x,z,.34*size,.213*size,0x335466);
   for(let j=0;j<23;j++){
     const a=j*2.39996,r=sqrt(j/23)*.291*size,h=size*(.389-.131*r+.114*rnd());
     const X=sin(a)*r,Z=cos(a)*r;
     const tip=[X*1.456+.096,h,Z*1.37];
     const body=rgb(0xbd426c,c,rnd());
     sweep(p,[[X*.33,.017,Z*.33],[X+.066,h*.46,Z],[X*1.401,h*.79,Z*1.292],tip],
       u=>size*(.042-.017*u),u=>rgb(0x41355e,body,.156+.836*u),0,9,6);
     const R=.037*size;
     oval(p,...tip,R,R*1.238,R,rgb(c,0xffefa4,.515),1,8)
   }
 }
 function starfish(x,z,r){
   const p=group(aquarium,'',x,floor(x,z)+.033,z);
   p.rotation.y=rnd()*tau;
   const star=patch(p,65,6,(u,v)=>{
     const a=u*tau,l=cos(5*a);
     const radius=r*v*(.367+.633*pow(.5+l*.5,2.55));
     const h=.088*(1-v*v)*(.918+.213*l);
     const offset=floor(x+radius*sin(a+p.rotation.y),z+radius*cos(a+p.rotation.y))-floor(x,z);
     return [sin(a)*radius,h+offset,cos(a)*radius,rgb(0xf15839,0xffb442,clamp(.61*l+.4*v))]
   },0xffffff,0,true);
   smoothJoin(star,65,6);
   for(let i=0;i<5;i++)for(let j=0;j<3;j++){
     const a=i*tau/5,d=.153+j*.194,s=.018-.003*j;
     const w=d*r,shift=floor(x+w*sin(a+p.rotation.y),z+w*cos(a+p.rotation.y))-floor(x,z);
     oval(p,sin(a)*w,.109*(1-d*d)+shift,cos(a)*w,s,s,s,0xffd48d,1,8)
   }
 }
 function driftwood(x,z,length,direction){
   const p=group(aquarium,'',x,floor(x,z)+.107,z);
   const dark=dragon?0x160f14:0x231117,light=dragon?0x9f6952:0xb28551;
   function bark(u,v){
     const flow=v+.287*u+.081*sin(u*7.56+2*v)+.134*sin(3*v+4*u);
     const vein=.5+.5*cos(flow*13+.431*sin(19*flow+u*3.244));
     const grain=.5+.5*sin(27*flow+u*2);
     const c=rgb(dark,light,.159+.346*vein+.171*grain+.136*u);
     return c.lerp(color(0xe8b870),.104*vein**4*grain**3)
   }
   const trunk=[[0,0,0],[.156,.092,-.114],[.364,.259,-.181],[.552,.364,-.19],
     [.674,.419,-.282],[.824,.523,-.424],[1,.538,-.55]]
     .map(([x,y,z])=>[direction*x*length,y*length,z]);
   const radius=(u,v)=>(.244-.179*u+.033*cos(3.5*u))*(.87+.127*sin(5*v+3*u)+.051*sin(8*v-u));
   sweep(p,trunk,radius,bark,0,52,32);
   const dir=vec(...trunk.at(-1)).sub(vec(...trunk.at(-2))).normalize();
   const knot=group(p,'',...trunk.at(-1));
   knot.quaternion.setFromUnitVectors(vec(0,1,0),dir);
   const end=patch(knot,35,11,(u,v)=>{
     const a=tau*u,w=v*.037*(1+.118*cos(5*a));
     const tint=.61+.21*cos(v*27.+sin(3*a)+.41*cos(7*a));
     return [w*sin(a),.005*sin(a*6)*v,w*cos(a),rgb(0x392620,0xb58358,tint)]
   },0xffffff);
   smoothJoin(end,35,11,true,true);
   function offshoot(points,size,quality=13){
     sweep(p,points,(u,v)=>size*pow(1.002-u,.773)*(.962+.079*sin(4*v+6*u)),bark,0,quality,size>.051?14:8)
   }
   for(let i=0;i<7;i++){
     const n=i%4,base=trunk[n],a=i*2.484;
     const [sx,sy,sz]=base;
     const arm=sin(a)*.564,side=cos(a)*.598;
     const elbow=[sx+.36*arm,sy+.071+.103*sin(a*2.14),sz+side*.374];
     const knee=[sx+arm*.79,sy-.141,sz+side*.798];
     const tip=[sx+arm,sy-.503,sz+side];
     offshoot([base,elbow,knee,tip],.133-.014*(i%4),24);
     if(i%2===1)offshoot([elbow,[elbow[0]+.17,knee[1],knee[2]], [knee[0]+.214,-.123,tip[2]-.165]],.046)
   }
   // Irregular forks and water-smoothed breaks on the two old trunks.
   for(let i=0;i<3;i++){
     const n=i+2,base=trunk[n],[x,y,z]=base;
     const d=(i===0?-1:1)*direction,j=i===0?.577:i===1?.38:.291;
     const a=[x+.206*d,y+.061,z+.13];
     const b=[x+.381*d,y+.22,z+.136];
     const c=[x+.536*d,y+j,z+.029];
     offshoot([base,a,b,c],i===0?.114:.075,26);
     const r=[b[0]+d*.006,b[1]+j*.378,b[2]-.098];
     offshoot([b,r,[r[0]-.156*d,r[1]+.173,r[2]-.03]],.041,13);
     offshoot([a,[x+.279*d,y+.189,z+.33],[x+.481*d,y+.241,z+.43]],.024)
   }
   for(let j=0;j<13;j++){
     const l=.313+j*.397,s=.2+.32*sin(2.716*j);
     const [x,y,z]=trunk[j%5];
     const a=[x,y+.103,z];
     const b=[x+.153*cos(l),y+.139,z+.143*sin(l)];
     const c=[x+.26*cos(l)+.068,y+.196+.21*abs(s),z+.209*sin(l)];
     sweep(p,[a,b,c],u=>.011*(1-.873*u),0x527453,0,6,5);
     for(let k=1;k<5;k++)for(const side of [-1,1]){
       const t=k*.219;
       const b0=new T.CatmullRomCurve3([vec(...a),vec(...b),vec(...c)]).getPoint(t),d=l+.176*k;
       patch(p,6,2,(u,v)=>{
         const width=(v-.5)*sin(u*PI)**.582*.067;
         const ray=u*side*(.137-.049*t);
         const X=ray*sin(d)-width*cos(d);
         return [b0.x+X,b0.y+.039*u+.017*sin(u*PI)+.01*v,b0.z+ray*cos(d)+width*sin(d),
            rgb(dragon?0x0b333f:0x174332,dragon?0x76b982:0xa6bf54,.074+.422*t+.29*u+.17*abs(v-.5))]
       },0xffffff,5)
     }
   }
 }

 if(dragon||mode===2){
   driftwood(-3.98,-.312,1.93,1);
   driftwood(3.512,-.942,1.625,-1);
   if(!dragon)driftwood(.17,-2.268,1.47,-1)
 }else{
   const purple=mode===1;
   seafan(-3.18,.159,1.43,purple?0xb85cfc:0xf97e45);
   seafan(3.375,-.053,1.437,purple?0xff99bc:0xe6515c);
   sponge(-2.657,.683,purple?0xff82d5:0xf08447,.957);
   sponge(2.037,.361,purple?0x8879ff:0xb255a4,.714);
   anemone(2.866,.956,purple?0x66cbff:0xff7e75,1.183);
   anemone(-2.109,.186,purple?0xff8671:0xd8779c,.784);
   starfish(-1.242,.839,.397);
   if(!volume){
     seafan(-4.121,1.167,1.03,purple?0x5891ff:0xc05394);
     seafan(3.714,1.181,1.27,purple?0xa656df:0xe49832);
     starfish(1.36,.79,.256)
   }
 }
 // Slender spires on a branching fan soften the transition from sand and
 // stones to the large ribbon plants. Keep a clear centre for the swimmers.
 function fanCoral(x,z,y,size,angle,red,peach){
   const p=group(aquarium,'',x,floor(x,z)+y,z);
   p.rotation.y=angle;
   const nodes=[];
   const point=(j,t)=>{
     const a=(j-4)*.202;
     const r=.972-.091*cos(4.6*j);
     return [size*(sin(a)*t**1.31*r+.041*sin(2*j+4*t)*t),
       size*(t*cos(a*.839)*r+.055*sin(2.6*j)*t),.126*size*sin(j*2.37+3*t)*t]
   };
   for(let j=0;j<9;j++){
     const mid=Array.from({length:6},(_,i)=>point(j,i/5));
     nodes.push(mid);
     sweep(p,mid,u=>size*(.032-.023*u),u=>rgb(red,peach,u*u*.917),0,16,6);
     for(let k=1;k<5;k++){
       const base=mid[k],end=mid[k+1];
       const a=base.map((x,i)=>x*.41+end[i]*.59);
       a[0]+=.078*size*(k%2?-1:1);a[2]-=.063*size;
       const b=a.slice();b[1]+=size*(.097+.064*rnd());
       sweep(p,[base,a,b],u=>size*(.0146-.007*u),u=>rgb(red,peach,.34+.61*u),0,7,5);
       if(k===4)oval(p,...b,.016,.018,.016,peach,1,8)
     }
   }
   for(let j=0;j<8;j++){
     for(let k=3;k<=4;k++){
       const a=nodes[j][k],b=nodes[j+1][k];
       const center=a.map((v,i)=>(v+b[i])*.5);center[1]-=.062*size;
       sweep(p,[a,center,b],size*.0087,rgb(red,peach,.427),0,6,5)
     }
   }
 }
 // Small paired leaves on submerged stems give the Amazon tank a different
 // silhouette from the tropical reef. The midrib is a fold in the mesh.
 function shrub(x,z,height,hue,full=4){
   const p=group(aquarium,'',x,floor(x,z)+.043,z);
   for(let j=0;j<full;j++){
     const a=j*2.41,sz=height*(.562+.459*rnd());
     const pts=Array.from({length:7},(_,i)=>{
       const t=i/6;
       return [.225*sin(a)*t+.087*t*t,sz*t,.192*cos(a)*t]
     });
     sweep(p,pts,u=>.014*(1-.91*u),0x457656,0,11,5);
     for(let l=2;l<=6;l++)for(const d of [-1,1]){
       const [X,Y,Z]=pts[l],size=.136+.151*rnd();
       const b=a+.941*l,fx=cos(b)*d,fz=sin(b)*d;
       patch(p,7,2,(u,v)=>{
         const side=(2*v-1)*.245*size*sin(u*PI)**.617;
         const ray=size*u;
         const c=rgb(0x144140,hue,.16+.074*l+.33*u+.078*abs(v-.5));
         return [X+ray*fx-side*fz,Y+ray*(.196+.683*(1-u))+.381*abs(side),Z+ray*fz+side*fx,c]
       },0xffffff,5)
     }
   }
 }
 if(!dragon&&mode!==2){
   fanCoral(-2.591,-.686,.241,volume?1.014:1.303,.381,mode===1?0x67306c:0x9d2131,mode===1?0xff84e5:0xff9a55);
   fanCoral(2.387,-.913,.172,volume?.991:1.142,-.431,0x8c235c,0xee87a6);
   basalt(-2.611,.681,.273,.24,stoneTints[1]);
   basalt(2.001,.341,.17,.191,stoneTints[3]);
   if(volume){
     shrub(-1.821,-1.429,1.438,0x5cd5a9);
     shrub(.224,-1.481,.721,0x97bf66);
     shrub(1.416,-1.333,1.212,0x57b396);
     for(let j=0;j<7;j++)basalt((rnd()-.5)*4.395,-1.17,.169+.194*rnd(),.159+.271*rnd(),stoneTints[j%4]);
   }
 }else{
   for(const d of [-1,1]){
     shrub(d*2.362,-.632,1.06,dragon?0x589d76:0x7fd658,5);
     shrub(d*3.624,-.063,1.759,dragon?0x35906e:0x5bc045);
     shrub(d*1.253,-2.212,1.461,dragon?0x3b7f72:0x6daf47,3);
     basalt(d*2.276,-.28,.347,.301,stoneTints[2])
   }
 }
 for(const d of [-1,1]){
   for(let j=0;j<6;j++){
     const x=d*(1.012+rnd()*1.427),z=-1.129+rnd()*.78,a=.072+rnd()*.147;
     basalt(x,z,a,.81*a,stoneTints[j%4])
   }
 }
 // A scallop is made of two fluted valves, hinged at the narrow end.
 // Differing interference colours on each side keep it readable from above.
 function scallop(x,z,scale){
   const violet=mode===1;
   const level=floor(x-.063*scale,z+.345*scale);
   const bed=group(aquarium,'',x,level+.158*scale,z);
   // Let the corrugations settle into the bed rather than balance on a tip.
   for(let j=0;j<9;j++){
     const a=tau*j/9,r=.158+.028*sin(7.445*j);
     const X=x-.063*scale+.185*sin(a)*scale,Z=z+(.297+.137*cos(a))*scale;
     const h=floor(X,Z);
     const tone=j%2?0x669786:0x907f75;
     rock(aquarium,X,h-.036,Z,r*scale,.106,r*.793,tone,0)
   }
   bed.scale.setScalar(scale);bed.rotation.y=-.181;
   const nacre=violet?0x62efff:0xbffaff,rose=violet?0xb477de:0xe57284;
   const lip=violet?0xeeaeff:0xffd99b;
   const mantle=violet?0x375ddf:0x16878d;
   for(const side of [-1,1]){
     const p=side<0?bed:upperShell=group(bed,'Valve');
     function valve(u,v,inner){
       const a=(u-.5)*2.675,b=sin(PI*u);
       const flutes=cos(13*tau*u);
       const growth=.692*v*(.727+.273*b)*(1+.029*flutes*pow(v,2));
       const curve=.149*sin(PI*v)**.87*pow(b,.739);
       const ridge=(.014+.014*flutes)*v**.465;
       const wave=.0032*cos(v*31.*PI+.34*flutes);
       const d=inner?-.014:.007+wave;
       return [growth*sin(a)*.864,side*(curve+ridge+d),growth*(.067+.93*cos(a))]
     }
     for(const inner of [false,true]){
       patch(p,78,18,(u,v)=>{
         const a=.5+.5*cos(u*13*tau);
         const ridge=.18+.62*a+.18*cos(v*28.+2.66*a);
         const pearlTone=.5+.5*sin(v*14.116+3.72*cos(3.*PI*u));
         const light=rgb(mantle,nacre,.691*pearlTone+.289*a);
         light.lerp(color(0xffd7fd),ramp(.42,.863,v)*.848);
         const dark=rgb(violet?0x3e1d70:0x833354,rose,ridge);
         dark.lerp(color(lip),pow(a,4.)*.53+.35*ramp(.64,.948,v));
         return [...valve(u,v,inner),inner?light:dark]
       },0xffffff,inner?6:1,(side===1)!==inner);
     }
     // A continuous rounded lip closes the thick shell, including the
     // thin scallops at the corners. It shares each of the 78 rim knots.
     patch(p,78,6,(u,v)=>{
       const a=(u-.5)*2.675;
       const [x,y,z]=valve(u,1,false),inside=valve(u,1,true);
       const round=.014*sin(v*PI);
       const tint=rgb(rose,lip,.31+.54*sin(PI*v)+.239*cos(13*tau*u));
       return [x+round*sin(a),y+v*(inside[1]-y),z+round*cos(a),tint]
     },0xffffff,1,side<0);
     for(const j of [0,1]){
       patch(p,18,4,(u,v)=>{
         const [x,y,z]=valve(j,u,false),inside=valve(j,u,true);
         return [x,y+v*(inside[1]-y),z,rgb(rose,lip,sin(PI*v))]
       },0xffffff,1,(j===1)===(side>0))
     }
     for(let j=0;j<13;j++){
       const u=(j+.5)/13,[x,y,z]=valve(u,.83,true);
       oval(p,x,y-.005*side,z,.016,.014,.016,j%2?0xffefa1:0xfffbf3,1,7)
     }
   }
   for(const j of [-1,1]){
     const wing=oval(bed,j*.053,-.046,.026,.079,.046,.078,rgb(rose,mantle,.21),1,16);
     wing.rotation.y=.33*j;
   }
   // The pearl rests in a shallow iridescent socket, even when the lid shuts.
   oval(bed,0,-.109,.37,.133,.052,.122,mantle,5,23);
   for(let j=0;j<14;j++){
     const a=tau*j/14;
     const bud=oval(bed,.117*sin(a),-.088,.37+.092*cos(a),.039,.032,.058,
       rgb(mantle,nacre,.28+.21*sin(a*3.)),1,10);
     bud.rotation.y=a
   }

   pearl=group(bed,'Pearl',0,.046,.374);
   const ball=patch(pearl,31,19,(u,v)=>{
     const a=tau*u,b=PI*v;
     const r=.115*sin(b),l=sin(a)*sin(b),h=-cos(b);
     const c=rgb(0xff9aab,0xa3c7ff,.42+.58*sin(l*3.756+h*6.18));
     c.lerp(color(0xfffbdd),.774*ramp(-.442,.912,h)+.126);
     return [r*sin(a),.115*h,r*cos(a),c]
   },0xffffff,6);
   smoothJoin(ball,31,19,true,true);
   oval(pearl,-.037,.065,.087,.023,.016,.009,0xffffff,2,9);
   oval(pearl,.016,.082,.082,.009,.008,.006,0xf9ffff,2,7)
 }
 // The hermit's shell is a logarithmic spiral with an expanding aperture.
 // Bend the outer whorl towards its head. The stalks, claws and legs belong
 // to the moving animal, not the reef, including in the exported miniature.
 function hermit(){
   const body=group(root,'Hermit');
   body.scale.setScalar(volume?.779:.733);
   const orange=0xee5329,red=0xaa2231,sand=0xffb871,cream=0xffebca;
   const shell=group(body,'',-.065,.265,-.126);
   shell.rotation.set(1.111,.641,-.019,'YXZ');
   if(volume){
     const mat=new T.MeshBasicMaterial({transparent:true,opacity:.667,depthWrite:false,side:T.DoubleSide});
     const shadow=patch(body,31,9,(u,v)=>{
       const a=u*tau;
       return [.457*v*sin(a),.026-.017*v,.442*v*cos(a)+.026,0x082742,(1-v*v)**2]
     },mat);
     shadow.userData.baked=true
   }
   function whorl(t,w){
     const d=1-t,r=.151*Math.exp(-2.249*d),a=-d*13.366+.271;
     const lip=ramp(.965,.998,t);
     const f=.945+.043*cos(129*t+.5*cos(w))+.097*lip;
     const l=r*(.812+.329*lip)*f;
     const z=.93*r*sin(a)+cos(w)*sin(a)*l;
     const y=r*cos(a)+cos(w)*cos(a)*l;
     return [-.281*d**2.72+.057*t+sin(w)*l,y,z]
   }
   const conch=patch(shell,118,24,(u,v)=>{
     const a=v*tau,s=cos(a);
     const bands=.5+.5*sin(28.*a*.24+3.4*sin(6.*u)+.346*cos(137*u));
     const ring=pow(.5+.5*cos(95*u+sin(a*1.87)),3.);
     const c=rgb(0x8f3d47,0xec9152,.218+.442*bands+.174*s+.173*ring);
     c.lerp(color(0xffe6af),.149+.63*ramp(.639,.896,bands)+.18*ring);
     c.lerp(color(cream),ramp(.98,1,u));
     return [...whorl(u,a),c]
   },0xffffff,1,true);
   smoothJoin(conch,118,24,false);
   sweep(shell,Array.from({length:34},(_,j)=>whorl(.999,j*tau/33)),.018,cream,1,41,8);
   oval(shell,-.253,.016,.002,.049,.042,.046,sand,1,13);
   const spiral=Array.from({length:58},(_,j)=>whorl(.07+.91*j/57,-1.478));
   sweep(shell,spiral,u=>.003+.008*u,u=>rgb(0x932e20,0xffdea7,.56+.382*sin(91*u)),1,86,6);
   for(let j=0;j<29;j++){
     const u=.379+.018*j,h=.004+.011*u;
     oval(shell,...whorl(u,-.576),h,h,h,cream,1,6)
   }
   oval(body,0,.182,.107,.214,.116,.173,orange,1,19);
   oval(body,0,.138,.17,.18,.083,.141,0xff9356,1,16);
   for(let j=-4;j<=4;j++){
     const a=j*.264;
     oval(body,.175*sin(a),.207+.025*cos(j*1.48),.097+.171*cos(a),.013,.009,.012,sand,1,6)
   }
   for(const d of [-1,1]){
     const p=oval(body,d*.027,.169,.299,.028,.019,.031,0x8f281d,1,11);
     p.rotation.z=d*.512
   }
   const legs=[group(body,'Stride0'),group(body,'Stride1')];
   const claws=[];
   for(const side of [-1,1]){
     const i=side<0?0:1;
     for(let j=0;j<3;j++){
       const p=legs[(i+j)%2];
       const start=[side*.143,.185,.135-j*.094];
       const knee=[side*(.258+.026*sin(1.8*j)),.216-j*.007,.184-j*.149];
       const heel=[side*(.324+.044*sin(2.4*j)),.074,.205-j*.191];
       const end=[side*(.371-.022*j),.002,.24-j*.239];
       stick(p,start,knee,.048,.041,orange,0,8);
       oval(p,...knee,.045,.047,.045,sand,1,8);
       const bend=[(knee[0]+heel[0])*.5+side*.008,(knee[1]+heel[1])*.5,(knee[2]+heel[2])*.5];
       sweep(p,[knee,bend,heel],u=>.04+.003*sin(PI*u)-.011*u,u=>rgb(orange,red,.238+.713*sin(PI*u)),0,5,8);
       oval(p,...heel,.032,.033,.032,orange,0,7);
       sweep(p,[heel,[(end[0]+heel[0])*.5,.047,end[2]],end],u=>.033*(1-u**2),u=>rgb(orange,cream,u),0,6,7)
     }
     const eye=[side*.105,.369,.249];
     const joint=[side*.081,.241,.178];
     // Independent eye-stalks let the little scavenger watch a fingertip.
     const stalk=group(body,'Stalk'+i,...joint);
     const end=eye.map((x,k)=>x-joint[k]);
     stick(stalk,[0,0,0],end,.043,.031,sand,1,13);
     oval(stalk,...end,.052,.057,.053,0x24172a,1,17);
     oval(stalk,end[0],.13,.108,.037,.041,.021,0xa45929,1,17);
     oval(stalk,end[0],.131,.115,.031,.037,.018,0x190e22,1,17);
     oval(stalk,end[0]-.014,.147,.13,.013,.014,.008,0xfffded,2,9);
     oval(stalk,end[0]+.012,.119,.134,.006,.006,.005,0xfffded,2,7);

     sweep(body,[[.054*side,.214,.215],[.104*side,.272,.318],[.231*side,.291,.329],[.286*side,.331,.305]],
       u=>.011*(1-.847*u),cream,0,11,5);
     const p=group(body,'Claw'+i,side*.166,.134,.174);
     claws.push([p,side]);
     p.scale.setScalar(i?.844:1);
     stick(p,[0,0,0],[side*.08,.031,.13],.039,.046,red,1,10);
     oval(p,side*.114,.061,.162,.097,.086,.088,orange,1,14);
     for(const j of [-1,1]){
       const a=side*.119+j*.028,sz=j===side?.063:.041;
       const tooth=j===side?p:group(p,'Pincer'+i,a,.084,.179);
       const arc=[[a,.084,.179],[a+j*.043,.129,.209],[a+j*.029,.188,.218],[a,.206,.204]];
       sweep(tooth,arc.map(pt=>pt.map((x,k)=>tooth===p?x:x-arc[0][k])),
         u=>sz*pow(1-u,.644),u=>rgb(orange,0xffedaa,u*u),1,17,11)

     }
     for(let j=-1;j<2;j++)oval(p,side*.113+j*.042,.052,.248-j*j*.017,.012,.011,.012,sand,1,6)
   }
   crab={body,legs,claws}
 }
 const coastal=!dragon&&mode!==2;
 if(coastal){
   scallop(volume?1.021:.694,volume?.977:.089,volume?.969:.858);
   hermit()
 }
 function tide(t,age){
   if(!crab)return;
   const feed=ramp(.24,1.213,age)*ramp(4.447,2.21,age);
   const gape=.552+.102*sin(t*1.083)+.055*sin(t*2.63)+.297*feed;
   upperShell.rotation.x=-gape;
   pearl.position.y=.039+.039*feed+.003*sin(t*3.02);
   const {body,legs,claws}=crab;
   const phase=t*.476,pace=t*5.18;
   const busy=ramp(.093,.564,abs(cos(phase)));
   const x=(volume?-.168:-.361)+(volume?.453:.338)*sin(phase);
   const z=volume?1.471+.087*sin(phase*2):.629+.073*sin(phase*2);
   body.position.set(x,floor(x,z)+.006+.012*abs(sin(pace))*busy,z);
   body.rotation.y=.358*cos(phase)+.196*sin(t*.758);
   for(let i=0;i<2;i++){
     const leg=legs[i],angle=i?-1:1;
     leg.position.x=.046*angle*cos(pace)*busy;
     leg.position.y=.047*max(0,angle*sin(pace))*busy;
     const [claw,side]=claws[i];
     claw.rotation.x=-.238*abs(sin(t*1.817+i))-.737*feed*(.736+.264*sin(7.3*t+i));
     claw.rotation.z=-side*(.15+.213*cos(t*1.717+i))
   }
 }
 // Colonies of ruffled plate coral are rooted on the high shoulders of
 // the reef. Consecutive cups grow around one stem, gradually changing hue.
 function lettuce(x,y,z,scale,sign,a,b,tip){
   const p=group(aquarium,'',x,y,z);
   p.rotation.y=.138*sign;
   p.scale.setScalar(scale);
   const base=rgb(a,0x302644,.49);
   sweep(p,[[0,-.499,0],[.038,-.103,0],[-.023,.144,.004],[.021,.358,.013]],
     u=>.177-.143*u,t=>rgb(base,a,t),0,13,11);
   const tiers=[[.036,-.01,.097,.49,-.124],[-.142,.089,-.03,.417,.179],[.078,.187,.072,.357,-.242],[-.014,.314,.012,.236,-.083]];
   for(const [j,[dx,dy,dz,size,roll]] of tiers.entries()){
     const layer=group(p,'',dx*sign,dy,dz);
     layer.rotation.set(.167+.081*sin(4*j),.954*j,roll*sign);
     function cup(u,v,outside){
       const a=u*tau,lobes=sin(5*a+sin(3*a)+j*1.36);
       const folds=.477*lobes+.286*cos(11*a+.839*j)+.139*sin(17*a-j*.613);
       const r=size*v*(1+folds*.237*v+.039*sin(23*a)*v);
       const waves=.023*sin(v*15.7+3*lobes)*(1-v);
       const h=size*(.293*v**1.423+v**1.53*.261*folds+waves)+.042*v*v;
       return [r*sin(a),h-(outside?.037-.023*v:0),r*cos(a)]
     }
     const ribs=64;
     const m=patch(layer,ribs,17,(u,v,i,k)=>{
       const below=k>11;
       const radial=below?(17-k)/5:(k/11)**.812;
       const n=cup(u,radial,below);
       const fleck=.5+.5*sin(478.7*i+128.4*k+83.*j);
       const crest=.5+.5*sin(19*tau*u+radial**2*4.67+.815*j);
       const c=rgb(a,b,.41*radial+.31*crest+.28*fleck+.052*j);
       c.lerp(color(tip),ramp(.799,.987,radial)*.83+.131*fleck**3);
       c.multiplyScalar(below?.361+.348*radial:.588+.441*radial);
       return [...n,c]
     },0xffffff,0);
     smoothJoin(m,ribs,17,true,true);
     for(let i=0;i<(j<2?21:13);i++){
       const d=1.5163*i+.271*j;
       const [x,y,z]=cup(d%1,.43+.46*(.5+.5*sin(5.39*i)));
       const r=.009+.002*sin(9*d);
       oval(layer,x,y+.003,z,r,.78*r,r,i%4?tip:0xffd88d,0,5)
     }
   }
 }
 if(coastal){
   const purple=mode===1;
   lettuce(volume?-3.339:-3.334,volume?-1.04:-1.274,volume?.943:.576,.99,-1,
     purple?0x6636b8:0xae1b37,purple?0xf879dd:0xff6947,purple?0xffc6ff:0xffcf85);
   lettuce(volume?3.767:3.548,volume?-1.068:-1.308,volume?-.479:.118,volume?.864:.842,1,
     purple?0x4444bf:0x094e64,purple?0x6eb9ff:0x18bd97,purple?0xbbf2ff:0xdeffb5)
 }
 // Leaf litter and runners follow the bed elevation, including the
 // rolled margins, petiole and herringbone veins of the fallen leaves.
 function almond(x,z,length,yaw,hue,roll){
   const u=sin(yaw),v=cos(yaw);
   function blade(t,s){
     const d=length*t,w=length*.242*s*max(0,sin(PI*t**1.356))**.636;
     const f=1+.034*sin(t*49+2.13*s);
     const X=x+d*u-w*v*f,Z=z+d*v+w*u*f;
     const h=floor(X,Z)+.028+length*(.16*t**4+.092*w*w*17+.035*sin(t*PI)*abs(s)+w*roll);
     return [X,h,Z]
   }
   patch(aquarium,29,12,(t,s)=>{
     const v=2*s-1;
     const c=rgb(0x451c18,hue,.412+.248*cos(11.64*t+v)+.222*sin(17.34*v+.783*t));
     c.lerp(color(0xeeb562),.132*abs(v)**5);
     return [...blade(t,v),c]
   },0xffffff,0);
   const bone=rgb(hue,0xd88c45,.568);
   sweep(aquarium,Array.from({length:16},(_,i)=>blade(i/15,0)),u=>.0081*(1-.87*u),bone,0,17,5);
   for(let j=0;j<6;j++)for(const s of [-1,1]){
     const t=.133+.126*j;
     const pt=Array.from({length:6},(_,i)=>blade(t+.132*(i/5)**1.27,s*.153*i));
     sweep(aquarium,pt,k=>.004*(1-.89*k),bone,0,7,4)
   }
 }
 if(dragon||mode===2){
   almond(-1.967,.697,.711,1.904,0xc6702c,-.07);
   almond(1.61,.884,.584,-1.966,0x9b6936,.071);
   almond(1.96,.77,.817,2.373,0xba552a,-.153);
   almond(-.411,-.11,.54,1.33,0xa95528,.093);
   for(const s of [-1,1])for(let j=0;j<5;j++){
     const x=s*(1.781+1.898*rnd()),z=-2.876+3.814*rnd();
     const p=group(aquarium,'',x,floor(x,z)-.026,z);
     for(let k=0;k<16;k++){
       const a=k*2.436+j*1.793,L=.129+rnd()*.421,r=.083+rnd()*.231;
       const c=rgb(0x77c997,0xb4da69,rnd());
       patch(p,10,2,(t,f)=>{
         const h=t*L*(1.163-.363*t*t);
         const w=.071*(f-.5)*pow(1-t,.463);
         return [r*t*sin(a)+w*cos(a),h,r*t*cos(a)-w*sin(a),rgb(0x112e31,c,.055+.714*t*t)]
       },0xffffff,5)
     }
   }
 }
 const fish=[],species=[0,1,2,3,4,1,0,3,2];

 // A C1 spline through the measured stations of a drawn side profile.
 // The fish's three axes have different distributions of mass. In particular
 // the arowana tapers to a broad peduncle and has an upturned, flat lower jaw.
 function stations(keys){
   const sample=(i,u,q)=>{
     const x0=keys[i][0],x1=keys[i+1][0],d=x1-x0;
     const before=keys[max(i-1,0)],after=keys[min(keys.length-1,i+2)];
     const s=(keys[i+1][q]-before[q])*d/(x1-before[0]),e=(after[q]-keys[i][q])*d/(after[0]-x0);
     const v=(u-x0)/d,j=1-v;
     return keys[i][q]*j*j*(1+2*v)+keys[i+1][q]*v*v*(1+2*j)+j*v*(j*s-v*e)
   };
   return t=>{
     const u=clamp(t);
     let i=0;
     while(i<keys.length-2&&keys[i+1][0]<u)i++;
     const roof=sample(i,u,1),belly=sample(i,u,2);
     return [(roof+belly)*.5,max(.0002,(roof-belly)*.5),max(.0002,sample(i,u,3))]
   }
 }
 const silver=stations([
   [0,.012,-.019,.012],[.057,.027,-.032,.022],[.184,.049,-.053,.034],[.37,.073,-.078,.052],
   [.543,.091,-.094,.068],[.674,.103,-.098,.078],[.761,.105,-.089,.081],[.849,.098,-.064,.074],
   [.904,.088,-.036,.059],[.963,.08,.016,.043],[.989,.079,.049,.031],[.996,.078,.063,.021],[1,.075,.071,.005]
 ]);
 function swimmer(n){
   const g=group(root,'Swimmer'+n),hands=[];
   const type=dragon?5:species[n],angel=type===1,butterfly=type===2,clown=type===0,neon=type===3,tang=type===4;
   const [a,b,edge]=[
     [0xff6812,0xfff6dd,0x1e1b31],[0xffcf53,0xfffecc,0x1b2040],[0xffb500,0xffea45,0x523225],
     [0x28e4ea,0xff3047,0x1743a6],[0x175bf1,0x07208c,0x11122d],[0x76adce,0xffead4,0x233e56]
   ][type];
   // Each longitudinal station is [fraction, crown, belly, half girth].
   // Different snouts, caudal peduncles and head slopes matter more for
   // identification at card size than the scale pattern alone.
   const H=[.236,.327,.287,.115,.264,.114][type],D=[.14,.095,.114,.067,.127,.08][type];
   const contours=[
     [[0,.139,-.145,.19],[.096,.206,-.227,.281],[.245,.584,-.677,.47],[.413,.88,-.91,.804],
       [.603,1,-.979,.972],[.738,.967,-.949,1],[.856,.806,-.791,.93],[.926,.572,-.617,.731],
       [.97,.342,-.4,.53],[.989,.183,-.247,.299],[1,.044,-.134,.021]],
     [[0,.128,-.139,.16],[.105,.167,-.167,.23],[.209,.357,-.339,.347],[.391,.762,-.75,.717],
       [.586,.985,-.984,.996],[.705,.994,-.939,.981],[.764,.903,-.862,.853],[.831,.664,-.73,.734],
       [.905,.282,-.492,.611],[.956,.095,-.301,.409],[.984,.037,-.148,.25],[1,.022,-.079,.03]],
     [[0,.141,-.14,.134],[.088,.189,-.218,.191],[.177,.492,-.545,.419],[.323,.817,-.871,.766],
       [.522,1,-.997,.967],[.691,.945,-.868,1],[.769,.795,-.777,.931],[.864,.512,-.473,.71],
       [.926,.166,-.268,.471],[.976,.053,-.126,.206],[1,.006,-.077,.056]],
     [[0,.151,-.137,.199],[.137,.236,-.214,.287],[.279,.377,-.482,.498],[.493,.747,-.886,.82],
       [.65,.972,-.946,.993],[.747,.967,-.887,.986],[.832,.843,-.728,.903],[.918,.557,-.486,.73],
       [.97,.313,-.228,.527],[1,.145,-.024,.093]],
     [[0,.118,-.14,.132],[.112,.226,-.255,.234],[.282,.622,-.591,.472],[.447,.897,-.854,.891],
       [.614,1,-.986,1],[.737,.957,-.942,.961],[.869,.715,-.678,.757],[.924,.442,-.471,.571],
       [.955,.211,-.326,.408],[.979,.091,-.178,.276],[1,.006,-.084,.057]]
   ];
   const slice=dragon?silver:stations(contours[type].map(([u,top,bottom,w])=>[u,H*top,H*bottom,D*w]));

   function hull(u,phi,offset=0,sign=1){
     const [y,r,d]=slice(u);
     return [u-.5,y+(r+offset)*sin(phi),sign*(d+offset)*cos(phi)]
   }
   function lateral(u,y,side=1,offset=0){
     const [c,r,d]=slice(u);
     return [u-.5,y,(d*sqrt(max(0,1-((y-c)/r)**2))+offset)*side]
   }
   // Pin columns to both sides of every dark stripe. Their curves follow
   // each flank continuously from belly to back, including during flexion.
   function pigment(v){
     const warp=1-v*v;
     if(clown||angel){
       const spans=clown?
         [[.163+.028*v,.032],[.452-.047*v-.031*warp,.058+.021*warp],[.778-.046*warp+.016*v,.044+.008*v]]:
         [[.228+.064*v,.045],[.522+.043*v+.024*warp,.063],[.817+.052*v,.044]];
       const points=[[0,a]];
       for(const [x,r] of spans){
         const skin=clown?a:rgb(b,a,clamp(.346+.44*v));
         points.push([x-r-.027,skin],[x-r-.022,edge]);
         if(clown)points.push([x-r-.004,edge],[x-r,b],[x+r,b],[x+r+.004,edge]);
         points.push([x+r+.019,edge],[x+r+.024,skin])
       }
       points.push([1,clown?a:0xffd14a]);
       return points
     }
     if(butterfly)return [[0,edge],[.093,edge],[.11,a],[.23,b],[.66,a],[.771+.078*v,b],
       [.782+.078*v,edge],[.861+.066*v,edge],[.869+.066*v,0xfff3a1],[1,a]];
     return [[0,a],[1,b]]
   }
   function bands(u,v,side,hue){
     let c=hue;
     if(dragon){

       const white=rgb(0xc4d0cf,0x547689,ramp(.11,.91,v));
       const blue=rgb(0x243f56,0x55708d,ramp(-1,.23,v));
       c=rgb(blue,white,ramp(.69,.764,u));
       c.lerp(color(0xffe0bd),ramp(-.446,-1,v)*.67);
       c.lerp(color(0x1b3749),ramp(.76,.99,v)*.72)
     }
     if(!dragon)c=rgb(c,0xffffe4,.126*ramp(-.34,-.99,v));
     return c.clone().multiplyScalar(.791+.216*abs(side)+.083*v)
   }
   // Colour boundaries that run lengthwise are sampled exactly on both
   // sides of the flank. This avoids the staircase a sampled mask would
   // produce along the tapered, curved palette and iridescent lateral line.
   function flank(u){
     if(neon){
       const band=.177-.356*(1-u)**2+.053*sin(5*u);
       const w=.132+.101*sin(PI*u),lip=ramp(.759,.251,u);
       const base=rgb(0xfdd8b9,0xe73443,lip);
       return [[-PI*.5,0xab565c,4],[-1.212,base,3],[-.689,base,2],[band-w-.044,base,1],
         [band-w,0x00b4d6,2],[band-.043,0x44ffef,1],[band+.018,0xb2fffb,1],
         [band+w*.73,0x16e9ff,1],[band+w,0x167ab8,1],[band+w+.045,0x112874,4],
         [.834,0x2c61ac,4],[1.312,0x143784,3],[PI*.5,0x17407c,0]]
     }
     const line=ramp(.071,.349,u),width=ramp(.935,.427,u);
     const rise=.287+.284*sin(u*4.14-.819);
     const top=rise+.094+.143*width;
     const low=max(-1.108,rise-.08-(.831*width+.361)*ramp(.756,.461,u));
     const core=.49*low+.51*top;
     const spread=.338*(top-low)*sqrt(max(.002,1-((u-.449)/.142)**2));
     const pool=rgb(0x0d1846,0x226fff,ramp(.014,.104,spread));
     const stripes=0x071435,body=rgb(0x057ddb,0x274bee,line);
     const tone=c=>rgb(0xffd81d,c,ramp(.102,.157,u));
     return [[-PI*.5,tone(0x12194b),3],[-1.239,tone(0x273fb9),3],
       [low-.089,tone(0x1651d1),1],[low-.03,tone(0x1256c4),1],[low,tone(stripes),2],
       [core-.696*spread,tone(stripes),1],[core-.615*spread,tone(pool),3],
       [core+.928*spread,tone(pool),1],[core+1.013*spread,tone(stripes),2],
       [top,tone(stripes),1],[top+.043,tone(body),4],
       [1.239,tone(0x0e2987),3],[1.357,tone(stripes),3],[PI*.5,tone(0x070b1f),0]]
   }
   // The fine imbricated scales are locked to rest coordinates, before
   // the tail deformation. The miniature receives a baked equivalent.
   function fishScales(body){
     const {position:p,uv}=body.geometry.attributes;
     if(!volume){
       for(let i=0;i<p.count;i++)uv.setXY(i,p.getX(i)+.5,p.getY(i));
       return
     }
     const [cols,rows]=body.geometry.userData.grid;
     body.material.map=mapTile(512,256,(u,v)=>{
       const x=u*(rows-1),y=v*(cols-1),i=Math.floor(x)*cols+Math.floor(y);
       const f=x%1,d=y%1;
       function sample(a){
         const r=(1-f)*a(i)+f*a(i+cols),s=(1-f)*a(i+1)+f*a(i+cols+1);
         return r+d*(s-r)
       }
       const a=sample(j=>p.getX(j))+.5,b=sample(j=>p.getY(j));
       const q=35.4*b+1.075*sin(4.1*a)+.21*cos(12*a+4*b);
       const row=Math.floor(q),dy=q-row-.5;
       const h=31.4*a+.5*row-1.152*dy*dy+.17*cos(row*3.69);
       const t=h-Math.floor(h);
       const shine=.051+.084*cos(t*tau-2.187)*.53+.094*Math.exp(-17*t);
       const light=ramp(.084,.264,a)*ramp(.814,.698,a);
       const tint=255-255*light*shine;
       return [tint-7*light,tint,tint+3*light]
     })
   }
   // Use one curve for the upper lip and the hinged jaw. Cutting the
   // underside of the head at this curve leaves a real opening at feeding
   // time. The tongue and the darker roof of the mouth are separate skins.
   const gills=[],barbels=[];
   let jaw,lower;
   function seam(u){
     const [c,r,d]=slice(u);
     const line=.006+.003*pow(sin((u-.898)*31),2)+.068*clamp((u-.902)/.098)**1.58;
     const h=c-r+(line-c+r)*ramp(.853,.899,u);
     const t=clamp((h-c)/r,-1,1);
     return [c+r*t,d*sqrt(max(0,1-t*t)),Math.acos(-t)]
   }
   function headSkin(u,a){
     const p=hull(u,a);
     if(u>.853)p[1]=max(p[1],seam(u)[0]+.00042);
     return p
   }
   if(dragon){
     jaw=group(g,'Mandible',.376,-.002,0);
     lower=group(jaw,'',-.376,.002,0);
     patch(lower,42,31,(t,v)=>{
       const u=.853+.147*t,[c,r,d]=slice(u),half=seam(u)[2];
       const a=(v*2-1)*half;
       const dx=.008*ramp(.67,1,t),thickness=.0028*sin(PI*t);
       const base=rgb(0x4e778e,0xb9b5ab,.21+.68*t);
       base.lerp(color(0xffedd9),.271+.23*cos(a*4.27)+.213*cos(a));
       return [u-.5+dx,c-r*cos(a)-.0021*ramp(0,.3,t),(d+thickness)*sin(a),base]
     },0xffffff,6);
     // A gently arched throat stays below the hinge throughout a bite.
     patch(g,26,23,(t,v)=>{
       const u=.833+.076*t,a=(v-.5)*2.159,[c,r,d]=slice(u);
       const lift=.009*ramp(.63,1,t);
       const tone=bands(u,-cos(a),sin(a)).lerp(color(0xf1cead),.24*ramp(.23,.821,t));
       return [u-.5,c-(r+.0024*sin(PI*t))*cos(a)+lift,d*sin(a),tone]
     },0xffffff,6);
     for(const up of [true,false]){
       patch(up?g:lower,35,12,(t,v)=>{
         const u=.882+.118*t,[h,w]=seam(u),a=2*v-1;
         const tint=rgb(0x30122b,0xcc716b,(1-.723*abs(a))*(up?.402:.842)*ramp(.13,.86,t));
         const tongue=.0031*(1-a*a)*sin(PI*t);
         const offset=(up?.0023:.0031)*ramp(0,.073,t);
         return [u-.5+(up?0:.008*ramp(.61,1,t)),h-offset+(up?-.31:1)*tongue,w*a,tint]
       },0xffffff,up?2:0,!up)
     }
   }
   // Cut a continuous slot along the midline of the snout. The lips, lower
   // half of the face and inside of the mouth turn together about one hinge.
   const hinge=clown?.938:neon?.927:tang?.927:angel?.938:.945;
   const throat=slice(hinge)[0],tipY=slice(1)[0];
   function lipLevel(u){
     const t=clamp((u-hinge)/(1-hinge));
     return throat+(tipY-throat)*t-.0027*sin(t*PI)
   }
   function upperJaw(u,theta,base){
     const p=hull(u,theta);
     const s=sin(theta);
     if(u<=hinge-.015)return [...p,base];
     const [c]=slice(u),cut=ramp(hinge-.012,hinge+.004,u);
     if(s>=0){
       p[1]+=cut*(lipLevel(u)+.0016-c)*pow(1-s,2);
       return [...p,base]
     }
     p[1]+=cut*(lipLevel(u)+.0016-.0009*s-p[1]);
     const shade=rgb(base,0x421423,ramp(hinge-.023,hinge+.014,u)*ramp(-.047,-.282,s));
     return [...p,shade]
   }
   const lipColor=clown?0xfa8343:neon?0x81a7ce:butterfly?0xf8ae49:tang?0x5871c5:0xffebaa;
   function muzzle(){
     jaw=group(g,'Bite'+n,hinge-.5,throat,0);
     const I=volume?36:14,J=volume?44:18;
     const skin=clown?0xff6812:tang?0x0e51e8:neon?0xf5ccb8:angel?0xffebaa:0xffce44;
     const chin=patch(jaw,I,J,(u,v)=>{
       const start=hinge-.034;
       const t=start+(1-start)*sin(PI*u/2),q=tau*v,s=sin(q);
       const [c,r,d]=slice(t);
       const rounded=ramp(start,hinge+.004,t);
       const zScale=.839+.16*rounded;
       const height=c+(lipLevel(t)-c)*rounded;
       const y=height-throat+min(0,s)*(c-height+r*zScale)-.00143*rounded-.0037*max(0,s);
       const jawTint=rgb(skin,0xffe5b6,.012+.136*s*s);
       jawTint.multiplyScalar(.76+.24*abs(cos(q)));
       jawTint.lerp(color(0x6b222d),ramp(-.029,.123,s));
       return [t-hinge,y,d*cos(q)*zScale,jawTint]
     },0xffffff,1);
     smoothJoin(chin,I,J,false);
     const end=slice(1)[0],scale=neon?.737:1;
     for(const side of [-1,1]){
       const p=i=>hinge+(1-hinge)*sin(PI*i*.5);
       const pts=Array.from({length:17},(_,k)=>{
         const t=p(k/16),[,,d]=slice(t);
         return [t-.5,lipLevel(t)+.0024,d*side]
       });
       const margin=pts.map(([x,y,z])=>[x-hinge+.5,y-.0045-throat,z]);
       const count=volume?27:11;
       sweep(g,pts,u=>scale*(.0011+.0042*sqrt(u)),u=>rgb(edge,lipColor,ramp(.104,.75,u)),1,count,7);
       sweep(jaw,margin,u=>scale*(.0011+.004*sqrt(u)),u=>rgb(edge,0xffbf8a,ramp(.134,.903,u)),1,count,7);
       sweep(jaw,margin.map(([x,y,z])=>[x,y+.0027,z]),u=>.0024*scale*pow(sin(u*PI),.49),0x471824,0,count,6)
     }
     const w=neon?.013:angel?.02:.018;
     oval(g,.499,end+.0038,0,.0082*scale,.0041*scale,w,lipColor,1,volume?17:9);
     oval(jaw,1-hinge,end-.0033-throat,0,.0083*scale,.0054*scale,w,rgb(lipColor,0xffefcd,.344),1,volume?17:9);
     oval(jaw,(1-hinge)*.477,lipLevel(.5*(1+hinge))-throat-.005,0,(1-hinge)*.393,.0044,slice((1+hinge)*.5)[2]*.614,0xbc5158,0,volume?15:9)
   }
   function meshBody(){

     let body;
     if(neon||tang){
       const I=volume?(neon?104:132):(neon?59:84);
       const stations=Array.from({length:I+1},(_,i)=>{
         const keys=flank(i/I),knots=[];
         for(let j=0;j<keys.length-1;j++){
           const [a,c,steps]=keys[j],[b,d]=keys[j+1];
           for(let k=0;k<steps;k++)knots.push([a+(b-a)*k/steps,rgb(c,d,k/steps)])
         }
         knots.push(keys.at(-1));
         return knots
       });
       const half=stations[0].length-1;
       body=patch(g,I,2*half,(u,v,i,j)=>{
         const [q,c]=stations[i][j<half?j:2*half-j];
         const phi=j<=half?q:PI-q;
         return upperJaw(u,phi,rgb(c,0xcaffff,.122*ramp(-.671,-1.,sin(phi))))
       },0xffffff,11);
       smoothJoin(body,I,half*2,false)
     }else{
       const J=dragon?44:volume?64:36;
       const angular=Array.from({length:J+1},(_,j)=>pigment(sin(tau*j/J)));
       const samples=[],intervals=angular[0].length-1;
       for(let i=0;i<intervals;i++){
         const span=Math.max(...angular.map(p=>p[i+1][0]-p[i][0]));
         const count=Math.ceil((dragon?82:volume?99:64)*span);
         for(let j=0;j<count;j++)samples.push([i,j/count])
       }
       samples.push([intervals-1,1]);
       const I=samples.length-1;
       body=patch(g,I,J,(t,v,i,j)=>{
         const [l,q]=samples[i],stops=angular[j];
         const [u0,c]=stops[l],[u1,d]=stops[l+1],u=u0+(u1-u0)*q;
         const angle=tau*v,side=cos(angle),y=sin(angle);
         const bodyColor=bands(u,y,side,rgb(c,d,q));
         return dragon?[...headSkin(u,angle),bodyColor]:upperJaw(u,angle,bodyColor)
       },0xffffff,dragon?6:11);
       smoothJoin(body,I,J,false)
     }
     if(!dragon)fishScales(body)
   }
   meshBody();

   const tailJoint=dragon?-.479:-.463;
   const caudal=group(g,'Tail'+n,tailJoint,0,0);
   const tailTint=tang?0xffcd12:dragon?0xe59888:angel?0xffea97:a;
   function rayTint(t,along,frequency){
     const root=dragon?rgb(0x314959,0x306684,.52+.31*cos(7*along)):rgb(tailTint,edge,clown?.254:.18);
     const reef=clown?rgb(tailTint,edge,ramp(.651,.714,t)*(1-ramp(.881,.932,t))):rgb(tailTint,b,.168*ramp(.15,.91,t));
     let c=dragon?rgb(root,0xbc736c,ramp(.21,1.02,t)*.86):reef;
     if(tang||angel||neon)c.lerp(color(edge),ramp(.81,.86,t)*ramp(.99,.94,t)*.776);
     const ray=.5+.5*cos(along*frequency*tau);
     const gloss=.21*ray**5*(.41+.59*t);
     c.lerp(color(dragon?0xffccae:0xfff8dd),gloss);
     return c.lerp(color(dragon?0xf59f87:0xffeec4),ramp(.927,1,t)*.86)
   }
   const raysAtTail=dragon?22:angel?15:neon?11:butterfly?13:14;
   function fan(u,v){
     const h=2*v-1,k=sin(v*PI);
     const bx=dragon?.075+.087*sqrt(max(0,1-h*h)):clown?.131+.108*sqrt(max(0,1-h*h)):butterfly?.179+.041*k:angel?.137+.062*(1-k):.098+.128*(1-k);
     const wide=dragon?.092:neon?.124:angel?.229:clown?.148:.16;
     const slope=wide*(dragon?1:.926+.071*cos(h*5.34));
     const tip=sin(PI*v*2)*(dragon?.003:.013);
     const rib=cos(v*tau*raysAtTail);
     const pleat=dragon?0:(.0046*pow(max(0,k),.79)*rib+.0026*cos(9*v+1.47))*u**3;
     const x=(dragon?tailJoint:0)+(.015*(1-u)-u*bx)-pleat;
     const y=h*(H*.188*(1-u)+pow(u,.779)*slope)+tip*u;
     const z=(.009*sin(PI*v*1.73)+.0031*rib)*u;
     return [x,y,z]
   }
   const edges=dragon?88:volume?raysAtTail*7:raysAtTail*3;
   const tailWeb=patch(dragon?g:caudal,dragon?21:volume?37:15,edges,(u,v)=>{
     const c=rayTint(u,v,raysAtTail);
     if(!dragon){
       const root=rgb(a,edge,neon?.072:.361);
       c.lerp(root,.62*ramp(.385,.006,u));
       c.lerp(color(0xffefbb),.39*ramp(.811,1,abs(2*v-1))*ramp(.271,.883,u))
     }
     return [...fan(u,v),c]
   },0xffffff,5);
   if(!dragon){
     // Tapered caudal peduncle. Two staggered tiers of rays spread out
     // from the muscular root, with small notches in the trailing edge.
     const [cy,ry,rz]=slice(.032);
     const tendon=patch(caudal,volume?28:14,volume?32:14,(u,v)=>{
       const a=v*tau,crease=cos(9*a+.435*sin(5.3*u));
       const round=sqrt(max(0,1-u**3));
       const x=.038-.155*u+.034*sin(a)**2*ramp(.317,1,u);
       const y=cy*(1-u)+ry*sin(a)*round*(.759+.154*u+.003*crease);
       const z=rz*cos(a)*round*(.063+.944*(1-u)**1.42);
       const shade=.861+.079*crease-.092*u;
       const pigment=rgb(tailTint,edge,(butterfly?.911:.114)*ramp(.982,.19,u));
       pigment.multiplyScalar(shade);
       return [x,y,z,pigment]
     },0xffffff,1,true);
     smoothJoin(tendon,volume?28:14,volume?32:14,false);
     if(volume){
       k.etch(tailWeb,3,(u,v)=>{
         const h=v*raysAtTail*tau;
         return .931+.17*pow(.5+.5*cos(h),3)+.064*cos(2*h)*ramp(.48,.99,u)
       });
       for(let j=0;j<=raysAtTail;j++){
         const v=j/raysAtTail;
         const spine=Array.from({length:16},(_,l)=>fan(.034+l*.063,v));
         const end=j===0||j===raysAtTail;
         sweep(caudal,spine,u=>(end?.00277:.00181)*(.123+.877*(1-u)**.67),
           u=>rgb(rayTint(u,v,raysAtTail),0xfff4d1,.151+.249*pow(1-u,4)),5,17,6);
         if(!end){
           const fork=Array.from({length:8},(_,l)=>fan(.56+.058*l,v-.038*l/raysAtTail));
           sweep(caudal,fork,u=>.00118*(1-.93*u),rgb(tailTint,0xffedde,.391),5,9,5)
         }
       }
     }
   }

   for(const side of [-1,1]){
     const start=dragon?.036:neon?(side>0?.463:.212):tang?(side>0?.171:.267):.124;
     const end=dragon?(side>0?.523:.654):neon?(side>0?.711:.54):angel?.754:tang?.816:.735;
     const finSize=dragon?(side>0?.054:.071):angel?.239:clown?(side>0?.089:.066):
       neon?(side>0?.097:.049):tang?(side>0?.101:.078):.109;
     const stripes=dragon?(side>0?34:43):neon?9:angel?21:16;
     function ridge(u,v){
       const t=start+(end-start)*u;
       const p=hull(t,side*PI*.5);
       const frill=.011*(.041+.82*finSize)*cos(tau*u*stripes);
       const membrane=(.0033*cos(u*tau*stripes)+.01*sin(PI*u*2))*v;
       if(angel){
         const q=u<.471?u/.471:(1-u)/.529;
         const rise=u<.471?pow(q,.819):pow(q,2.268);
         const length=side>0?.342:.283;
         const x=p[0]-.287*sin(u*PI)**.893*v-.035*v*(1-u);
         const y=p[1]+side*((length*rise+.014*sin(PI*u)+frill)*v-.009);
         return [x,y,membrane]
       }
       const shape=neon?pow(max(0,sin(PI*u)),.684):
         pow(max(0,sin(PI*u**(butterfly?.673:.862))),.578);
       const height=dragon?.52*pow(max(0,1-u*u),.51)+.55*pow(max(0,sin(PI*u*.93)),.48):shape;
       const base=clown&&side>0?1-.366*max(0,cos((u-.471)*9)):
         tang?.637+.451*u:neon?.56+.71*u:1;
       const reach=dragon?.091*(1-u)**1.51:clown?.069:neon?.115:tang?.095:.134;
       const fade=dragon?ramp(1,.952,u):1;
       const rib=[p[0]-v*reach*(dragon?1:height),
         p[1]+side*((finSize*height*base+frill)*v*fade-.009),membrane];
       if(dragon&&u<.251){
         const joint=fan(v,side>0?1:0),blend=ramp(0,.251,u);
         for(let j=0;j<3;j++)rib[j]=joint[j]+(rib[j]-joint[j])*blend;
       }
       return rib
     }
     patch(g,stripes*3,dragon?12:11,(u,v)=>{
       let tint=rayTint(v,u,stripes);
       if(dragon&&u<.181)tint.lerp(rayTint(v,side>0?1:0,22),.674*ramp(.181,0,u));
       const line=pow(.5+.5*cos(u*tau*stripes),3);
       if(!dragon){
         if(angel){
           const a=start+(end-start)*u;
           const band=min(abs(a-.228-.064*side-.046*v),abs(a-.523-.043*side+.017*v));
           tint=rgb(0xffedb1,0xffae3e,.162+.29*v);
           tint.lerp(color(edge),ramp(.084,.049,band)*ramp(.926,.714,v));
           tint.lerp(color(0xe6fff7),.127*line+.27*ramp(.692,.987,v))
         }else if(tang){
           tint=rgb(0x224ff1,0x0c103a,ramp(.127,.896,v));
           tint.lerp(color(0x8cbbff),.079*line+.334*ramp(.913,1,v))
         }else if(neon){
           tint=rgb(side>0?0x1782a7:0xe65355,0xc5e5e4,.37+.26*v+.16*line);
           tint.lerp(color(0xe9fffc),ramp(.81,.985,v)*.791)
         }else if(butterfly){
           tint=rgb(0xe66c16,0xffe552,.11+.712*v+.22*line);
           tint.lerp(color(0xfff8b9),ramp(.84,1,v))
         }
       }
       return [...ridge(u,v),tint]
     },0xffffff,5,side<0);
     if(neon&&side>0){
       patch(g,9,4,(u,v)=>{
         const p=hull(.189+.102*u,PI*.5);
         return [p[0]-.027*v,p[1]-.004+.037*v*sin(PI*u),.003*sin(PI*u),rgb(0x2f668b,0xffceac,.528*v)]
       },0xffffff,5)
     }

     if(dragon||angel){
       const border=Array.from({length:16},(_,i)=>ridge(i/15,.972));
       sweep(g,border,u=>(dragon?.0011:.0028)*(.23+.77*sin(PI*u)),dragon?0xffceaf:b,1,37,5);
     }
     // A curved, pigmented iris and a separate dark limbus behind the
     // cornea. Keep the small catchlight off-axis so both eyes have depth.
     const U=dragon?.883:neon?.867:angel?.829:tang?.849:.84;
     const Y=dragon?.043:clown?.034:neon?.027:angel?.042:.036;
     const er=dragon?.0189:angel?.042:neon?.032:tang?.044:.045;
     const pos=lateral(U,Y,side,dragon?.001:.00046);
     const eye=group(g,'',...pos),e=.0005;
     const dzdx=(lateral(U+e,Y)[2]-lateral(U-e,Y)[2])/(2*e);
     const dzdy=(lateral(U,Y+e)[2]-lateral(U,Y-e)[2])/(2*e);
     eye.quaternion.setFromUnitVectors(vec(0,0,1),vec(-dzdx,-dzdy,side).normalize());
     const irisColor=dragon?0xb68b5c:angel?0xff923e:clown?0xffc155:tang?0xc6aaff:neon?0x41eded:0xffe293;
     if(!dragon){
       // Keep the glint above the optical axis on either side of the head.
       const normal=vec(-dzdx,-dzdy,side).normalize();
       const right=vec().crossVectors(vec(0,1,0),normal).normalize();
       const up=vec().crossVectors(normal,right).normalize();
       eye.quaternion.setFromRotationMatrix(new T.Matrix4().makeBasis(right,up,normal));
       const nx=volume?82:29,ny=volume?31:16;
       const shadow=neon?0x0e3250:angel?0x6a2943:tang?0x39205e:0x783a18;
       const rim=tang?0x101947:neon?0x091932:0x171729;
       const lens=patch(eye,nx,ny,(u,v)=>{
         const angle=tau*u,q=v*2.243,r=sin(q),x=r*cos(angle),y=r*sin(angle);
         const grain=.119*sin(27*angle+4*r)+.053*cos(39*angle)+.096*cos(13*angle-2.5*r);
         const pigment=.524-.321*y+.118*x+grain;
         const ink=rgb(0x030919,0x223552,ramp(.52,-.914,y)*.74);
         const ref=.064*pow(max(0,1-2.46*((x+.114)**2+(y-.328)**2)),2);
         ink.lerp(color(0xc1f7ff),ref);
         const iris=rgb(shadow,irisColor,pigment);
         const band=ramp(.59,.677,r)*ramp(.973,.879,r);
         const c=rgb(ink,iris,band);
         const sparkle=ramp(.64,.722,r)*ramp(.814,.733,r);
         c.lerp(color(0xffefb2),sparkle*(.391-.239*y+grain));
         c.lerp(color(rim),ramp(.885,.947,r));
         const edge=ramp(.951,.989,r);
         c.lerp(color(irisColor),edge*.217*(1.05-.961*y));
         return [er*1.155*x,er*1.159*y,er*(.036+.564*cos(q)+.093*Math.exp(-3.27*r*r)),c]
       },0xffffff,1,true);
       smoothJoin(lens,nx,ny);
       if(volume)k.etch(lens,2,(u,v)=>{
         const q=tau*u,r=sin(v*2.243);
         return 1+.186*cos(43*q+1.763*sin(6*q)+5*r)*ramp(.612,.74,r)*ramp(.944,.811,r)
       });
       function fleck(x,y,w,h,c){
         const Z=(x,y)=>er*(.047+.564*sqrt(max(0,1-x*x-y*y))+.093*Math.exp(-3.27*(x*x+y*y)));
         const n=volume?24:11,m=volume?5:3;
         const glint=patch(eye,n,m,(u,v)=>{
           const a=tau*u,Y=y+h*v*sin(a),X=x+w*v*cos(a)+.427*(Y-y);
           return [er*1.155*X,er*1.159*Y,Z(X,Y)+er*.024*(1-v*v),c]
         },0xffffff,2,true);
         smoothJoin(glint,n,m)
       }
       fleck(-.249,.263,.131,.108,0xfffff5);
       fleck(.199,.351,.049,.057,0xe8faff);
       if(volume)fleck(.273,-.351,.032,.028,0x9ad9f2);
     }else{
       oval(eye,0,0,0,er*1.19,er*1.19,er*.341,dragon?0x594941:0x08122a,0,dragon?36:18);
       const detail=dragon?80:31;
       const iris=patch(eye,detail,6,(u,v)=>{
         const a=tau*u,r=er*(.633+.444*v);
         const brightness=(.71-.373*sin(a))*(.893+.151*sin(a*(dragon?29:13)));
         const c=rgb(dragon?0x6d5434:0x481e2e,irisColor,brightness);
         c.lerp(color(0xffffd2),.171*pow(.5+.5*cos(a*(dragon?23:12)),4)*sin(PI*v));
         return [r*cos(a),r*sin(a),er*(.528-v*v*.264),c]
       },0xffffff,dragon?6:1,true);
       smoothJoin(iris,detail,6);
       const pupil=patch(eye,dragon?40:22,9,(u,v)=>{
         const a=u*tau,b=v*PI*.539,r=er*(dragon?.739:.771)*sin(b);
         const c=rgb(0x030819,0x244768,.793*pow(max(0,-sin(a)*sin(b)),5));
         return [r*cos(a),r*sin(a),er*(.439+.319*cos(b)),c]
       },0xffffff,1,true);
       smoothJoin(pupil,dragon?40:22,9);
       oval(eye,-.227*er,.268*er,.737*er,.174*er,.147*er,.047*er,0xffffff,2,10);
       oval(eye,.223*er,.351*er,.716*er,.063*er,.076*er,.029*er,0xdeffff,2,8);
     }

     if(angel)sweep(g,[[.107,-.232,.039*side],[.007,-.431,.061*side],[-.299,-.594,.074*side]],
       t=>.0082*(1-t*.939),0xfff1c5,1,16,6);
     if(butterfly){
       const u=.339,y=.113,[x0,z0,d]=lateral(u,y,side);
       for(const [r,c,s] of [[.061,0xfff9a3,.0],[.045,0x181c2e,.011]]){
         const eyeSpot=oval(g,x0,z0,d+side*s,r,r*1.14,.014,c,0,16);
         eyeSpot.rotation.y=-.34*side
       }
     }
     const p=dragon?.746:neon?.748:.731,fy=dragon?-.03:neon?-.023:-.044;
     const hand=group(g,'Fin'+n+(side>0?'L':'R'),...lateral(p,fy,side,-.006));hands.push({side,hand});
     const spread=dragon?.076:neon?.062:clown?.158:angel?.126:.132;
     const length=dragon?.323:neon?.143:clown?.198:tang?.228:.173;
     const rays=dragon?13:clown?10:8;
     function wing(u,v){
       if(dragon){
         const t=sin(PI*u)**.762;
         const width=spread*(v-.5)*t;
         return [-u*length-(v-.5)*t*.092,.49*width-u*.026-.008*sin(PI*u),
           side*(u*.173+width*.882+.017*t+.0024*u*sin(v*tau*rays))]
       }
       const s=2*v-1,bow=pow(max(0,1-s*s),.632);
       const w=spread*(v-.5)*(.186+.814*u**.72);
       const lengthen=.732+.328*bow+.083*s;
       const ray=.0024*u*sin(v*tau*rays);
       const fall=neon?.047:angel?.087:clown?.067:tang?.111:.084;
       return [-u*length*lengthen+.033*sin(PI*u),
         w-u*fall-.016*sin(PI*u),side*(u*(neon?.054:.079)+w*.19+.037*sin(PI*u)+ray)]
     }
     patch(hand,dragon?22:13,rays*3,(u,v)=>{
       const tint=dragon?rgb(0x385d78,0xf29e79,.324+.71*u):rgb(a,tailTint,u);
       const ray=pow(.5+.5*cos(v*tau*rays),4);
       const m=rgb(tint,0xffecc3,.18*ray+.43*ramp(.86,1,v));
       if(clown)m.lerp(color(edge),ramp(.69,.765,u)*ramp(.993,.92,u));
       if(tang)m.lerp(color(0xffda28),ramp(.39,.816,u));
       if(!dragon){
         m.lerp(color(angel?0xa3bfcb:0xffe9c1),.086+.223*ray*u);
         m.multiplyScalar(.71+.29*pow(u,.374));
         m.lerp(color(0xfff1d2),.78*ramp(.947,1,u))
       }
       return [...wing(u,v),m]
     },0xffffff,5,side>0);
     if(!dragon){
       const leading=Array.from({length:9},(_,i)=>wing(i/8,.986));
       sweep(hand,leading,u=>.0031*(1-.747*u),rgb(a,0xffffdd,.47),1,12,5);
     }

     if(dragon){
       const spine=Array.from({length:9},(_,i)=>wing(i/8,.97));
       sweep(hand,spine,t=>.0029*(1-.89*t),0xc48a6b,6,23,7);
       const fin=group(g,'',...lateral(.538,-.083,side,-.006));
       patch(fin,14,19,(u,v)=>[-u*.138,-.04*u+.026*(v-.5)*sin(PI*u),
         side*(u*.082+.043*(.4-v)*sin(PI*u)),rayTint(u,v,6)],0xffffff,5)
     }
     if(dragon){
       const feeler=group(lower,'Barbel'+(side>0?'L':'R'),.498,.062,side*.011);
       barbels.push([side,feeler]);
       sweep(feeler,[[0,0,0],[.013,.012,.002*side],[.048,.019,.017*side],[.083,.011,.039*side],[.11,.014,.049*side]],
          u=>.00322*pow(max(.0004,1-u),.562),u=>rgb(0xda9364,0xfff7db,sqrt(u)),6,28,9);
       oval(feeler,.001,-.001,.001*side,.0061,.0042,.0042,0xebbb7f,6,13).rotation.z=.419;
       for(const up of [true,false]){
         const points=Array.from({length:21},(_,j)=>{
           const t=j/20,u=.882+.118*t,[h,w]=seam(u);
           return [u-.5+(up?0:.008*ramp(.67,1,t)),h+(up?.00063:-.0034),side*(w+.0017)]
         });
         sweep(up?g:lower,points,u=>.0011+(up?.00144:.00247)*sin(u*PI*.83),
           u=>up?rgb(0x302138,0x6b3841,u):rgb(0x9e7464,0xffdea2,sqrt(u)),up?0:6,38,9)
       }
       const chin=[.989,.972,.953,.922,.887,.851,.824].map((u,i)=>lateral(u,[.057,.04,.014,-.008,-.025,-.035,-.04][i],side,.0026));
       sweep(lower,chin.slice(0,5),u=>.0029*(1-.861*u),u=>rgb(0xffe5ad,0xa89a91,u),6,31,8);
       const tip=lateral(.946,.066,side,.00061);
       oval(g,...tip,.0052,.0032,.0029,0xd6cab0,6,14);
       oval(g,tip[0],tip[1]+.00033,tip[2]+.0016*side,.0037,.0021,.0023,0x39272c,0,12);
       const operculum=group(g,'Breath'+(side>0?'L':'R'),.355,.009,.055*side);
       const cover=group(operculum,'',-.355,-.009,-.055*side);
       gills.push([side,operculum]);

       // Layered operculum, two arcing ridges and the cheek below the eye.
       function gill(u,v){
         const t=1.147-2.255*v;
         const start=.749+.048*t*t-.012*sin(v*PI);
         const at=start+(.859+.016*sin(PI*v)-start)*u;
         return hull(at,t,.0012+.0037*(1-u)*sin(v*PI),side)
       }
       patch(cover,21,39,(u,v)=>{
         const rose=rgb(0x385a70,0xe9c9a2,ramp(.036,.946,v));
         const sheen=ramp(.19,.014,u)*(.726+.123*cos(v*27))+.238*(1-v);
         const [x,y,z]=gill(u,v);
         const base=bands(x+.5,sin(1.147-2.255*v),cos(1.147-2.255*v));
         return [x,y,z,rgb(rgb(rose,0xffefdb,sheen),base,ramp(.29,.992,u))]
       },0xffffff,6,side>0);
       for(const u of [.012,.116]){
         const points=Array.from({length:11},(_,i)=>gill(u,.024+.094*i));
         sweep(cover,points,t=>(u<.1?.0027:.0014)*(.12+.88*sin(PI*t)),u<.1?0xffefd9:0x829293,6,24,6)
       }
       // Interleaved, convex scales. The outer lamella has a darker groove
       // behind a bright edge, with a faint rose/gold shift near the belly.
       for(let row=-4;row<=4;row++){
         const phi=row*.313,odd=(row&1)*.5;
         const count=Math.round(17+.43*abs(row)-odd);
         for(let col=0;col<count;col++){
           const pitch=.0409,center=.052+pitch*(col+odd)+.009*phi*phi;
           const tone=rnd(),cell=rgb(0xa1b4c6,0xf2d7c4,.12+.32*tone);
           const flank=rgb(cell,0x2b617b,.812*ramp(.09,1.33,phi));
           flank.lerp(color(0xffe6cb),.627*ramp(-.23,-1.24,phi));
           patch(g,11,12,(u,v)=>{
             const lat=2*v-1,w=sqrt(max(0,1-lat*lat));
             const x=center+pitch*((u-.5)*1.103-.361*w*(1-u)+.107*lat*lat+.096*(tone-.5)*sin(PI*v));
             const at=min(.759+.018*phi*phi,x);
             const off=(.00093+.0045*(1-u)*(.27+.73*w)+.00079*sin(u*PI)*w)*(.61+.39*ramp(.018,.316,center));
             const [px,py,pz]=hull(at,phi+lat*.181+.038*(at-.46)+.021*sin(4.97*at+phi),off*(1-.983*ramp(.71,.768,at)),side);
             const tint=rgb(flank,0x2b425b,.437*(1-w)+.459*pow(u,2.57));
             tint.lerp(color(row>1?0x80f6ff:0xf6e8d9),.279*pow(1-u,1.8)+.168*w);
             if(u<.035)tint.lerp(color(0xf6f7e4),.69);
             else if(u<.147)tint.multiplyScalar(.672);
             tint.multiplyScalar(.876+.116*w+.107*tone);
             return [px,py,pz,tint]
           },0xffffff,12,side<0)
         }
         if(row===0)for(let j=0;j<13;j++){
           const p=hull(.163+.041*j,.061+.023*sin(.27*j),.006,side);
           oval(g,...p,.0023,.0013,.0012,0x5e7182,0,8)
         }
       }
     }else{
       const spot=lateral(.931,neon?.024:.031,side,.0019);
       oval(g,...spot,.006,.004,.004,rgb(a,0x201721,.743),0,7);
       // An undercut and a narrow highlight trace the trailing lip of
       // the gill plate. Terminate both underneath the pectoral hinge.
       const lip=(u,v)=>{
         const t=.842-1.907*v;
         const at=.71+.019*u+.065*t*t-.013*sin(PI*v);
         return hull(at,t,.0014+.0021*sin(PI*v),side)
       };
       for(const j of [0,1]){
         const curve=Array.from({length:13},(_,i)=>lip(.077+j*.42,i/12));
         const colour=j?rgb(b,0xfff6d8,.241):rgb(edge,a,.397);
         sweep(g,curve,t=>(j?.00197:.0039)*sin(PI*t)**.84,colour,j?1:0,18,6)
       }
       if(!angel){
         // Pelvic fins occur in pairs. Their sweep lies below the gill,
         // complementary to the stroke of the movable pectoral fin.
         const pelvic=group(g,'',...hull(.618,-1.128,-.003,side));
         const reach=neon?.089:clown?.116:.143,down=neon?.042:clown?.081:.084;
         patch(pelvic,15,9,(u,v)=>{
           const spread=pow(max(0,sin(PI*(.179+.821*u))),.666);
           const w=(v-.5)*(neon?.037:.079)*spread;
           const x=-reach*u+w*.922;
           const y=.013-(down+.014)*u-.631*w-.018*spread;
           const z=side*(.062*u+.024*v*spread+.015*sin(PI*u));
           const c=rgb(tang?0x374ec7:tailTint,edge,.16+.644*ramp(.648,.907,u));
           c.lerp(color(0xffefc7),.128*pow(.5+.5*cos(v*PI*6),3)+.427*ramp(.848,1,v));
           return [x,y,z,c]
         },0xffffff,5,side>0);

       }
     }
   }
   const tip=hull(1,0);
   const snout=dragon?0xc3a58e:tang?0x2644ab:neon?0x467caf:rgb(a,0xed8853,.411);
   if(dragon)oval(g,tip[0]-.002,tip[1],0,.0047,.0028,.011,snout,1,16);
   else muzzle();
   if(!dragon){
     const c=clown?a:butterfly?edge:tang?0xffca15:neon?0x2590d8:0xffeead;
     const root=patch(g,28,9,(u,v)=>{
       const a=u*tau;
       const b=hull(.038*v,a),r=.037*(1-v)**2;
       const cap=sqrt(max(0,1-(1-v)**3));
       return [b[0]-r,b[1]*cap,b[2]*cap,rgb(c,tailTint,.582*(1-v))]
     },0xffffff,1,true);
     smoothJoin(root,28,9);
     for(const lower of [true,false]){
       const obj=lower?jaw:g;
       patch(obj,21,5,(u,v)=>{
         const [end,r,d]=slice(1),angle=(lower?-1:1)*u*PI;
         return [(lower?1-hinge:.5)+.003*sin(v*PI/2),
           end+r*sin(angle)*(1-v)-(lower?throat:0),d*cos(angle)*(1-v)]
       },snout,1,lower)
     }
   }

   if(dragon){
     const stem=patch(g,38,13,(u,v)=>{
       const a=tau*u,p=hull(.041*v,a);
       const m=1-pow(1-v,2.3);
       const y=p[1]*(.683+.317*m);
       const tint=rgb(0x30465a,0x78a1b2,m*(.718+.2*cos(11*a)));
       return [p[0]-.033*(1-m),y,p[2]*m,tint]
     },0xffffff,6,true);
     smoothJoin(stem,38,13);
     for(const sign of [-1,1])for(let j=-2;j<=2;j++){
       const p=[[-.521,.003*j,.001*sign],[-.493,.0041*j,.013*sign],[-.453,.005*j,.023*sign]];
       sweep(g,p,u=>.0011*sin(u*PI),rgb(0x5c6f85,0xadd1ed,.26+.23*cos(j*3.28)),6,12,5)
     }
   }
   const size=dragon?4.89:[1.21,.947,.937,.828,1.162,.779,.954,.772,.812][n];
   g.scale.setScalar(size);
   const spine=dragon?new Float32Array(20):null;
   return {g,caudal,size,hands,tailJoint,tipY,motion:new T.Vector4(),type,spine,jaw,gills,barbels,skin:(u,z)=>alongSpine(spine,u,z)}
 }
 const count=dragon?1:volume?5:9;
 for(let i=0;i<count;i++)fish.push(swimmer(i));

 const crumbs=[],bubbles=[];
 for(let i=0;i<(volume?10:43);i++){
   const p=group(root,'Bubble'+i);
   if(volume){
     oval(p,0,0,0,.047,.054,.047,0xa5e7fe,3,7);
     oval(p,-.012,.023,.032,.012,.011,.011,0xf6ffff,2,6)
   }
   bubbles.push({p,x:(rnd()-.5)*(volume?7.5:8.5),y:rnd(),z:(rnd()-.5)*(volume?2:4),v:.035+.094*rnd(),r:.012+.047*rnd()**3})
 }
 let seafoam;
 if(!volume){
   const mat=new T.ShaderMaterial({vertexShader:plain,fragmentShader:`
     varying vec2 vUv;
     void main(){
       vec2 a=2.*vUv-1.;
       float rim=smoothstep(.6,.84,length(a))*(1.-smoothstep(.87,1.,length(a)));
       float glow=1.-smoothstep(.1,.32,length(a-vec2(-.37,.43)));
       gl_FragColor=vec4(.7,.98,1.,rim*.38+glow*.9);
     }`,transparent:true,depthWrite:false,blending:T.AdditiveBlending});
   mat.vertexShader='varying vec2 vUv;void main(){vUv=uv;gl_Position=projectionMatrix*modelViewMatrix*instanceMatrix*vec4(position,1.);}';
   seafoam=new T.InstancedMesh(new T.PlaneGeometry(2,2),mat,bubbles.length);seafoam.frustumCulled=false;
   scene.add(seafoam)
 }
 for(let i=0;i<(volume?5:9);i++){
   const p=group(root,'Feed'+i);
   oval(p,0,0,0,.047,.043,.041,i%2?0xffdb64:0xff8c24,2,8);crumbs.push(p)
 }
 const shoal=[
   [-1.83,.241,.544,.242], [1.65,.741,-.318,-.206],[-.41,1.139,-.819,-.279],
   [-1.268,-.812,.323,.298],[1.44,-.597,-.692,-.251],[-2.423,1.29,-.282,.222],
   [.162,.148,.366,-.231],[2.546,-.027,-.164,.319],[.231,-1.039,-.873,.285]
 ];
 let feeding=-99,feedX=0,flow=0,started=false,rigged=false;
 const angleNear=(a,b)=>a+Math.atan2(sin(b-a),cos(b-a));
 function launch(x){
   feeding=view.time;
   if(volume)return;
   const hit=vec(2*x-1,.5,.5).unproject(k.camera).sub(k.camera.position);
   const wx=k.camera.position.x-k.camera.position.z*hit.x/min(-.0001,hit.z);
   feedX=clamp(Number.isFinite(wx)?wx:0,-3.127,3.127);
   for(let i=0;i<fish.length;i++){
     const f=fish[i],p=f.g.position;
     let dir=feedX-p.x>=0?1:-1;
     if(dragon)dir=abs(feedX)<.65?(cos(f.g.rotation.y)>=0?1:-1):(feedX>0?1:-1);
     if(feedX>2.147)dir=1;
     if(feedX< -2.147)dir=-1;
     f.origin={x:p.x,y:p.y,z:p.z,yaw:f.g.rotation.y,dir}
   }
 }
 // Fin and body vertices use the same curvature in both renderers. The
 // derivative transforms the normal and aligns the caudal joint to the spine.
 function rig(){
   if(rigged||volume)return;
   rigged=true;
   for(const f of fish){
     for(const m of f.g.children){
       if(!m.isMesh||!m.userData.baked)continue;
       if(dragon){
         m.userData.gpuTag=14;
         m.material.customProgramCacheKey=()=>'dragon-skin';
         m.material.onBeforeCompile=gl=>{
           gl.uniforms.Spine={value:f.spine};
           gl.vertexShader=` uniform vec4 Spine[5];
 vec4 spine(float x){
   if(x>=.216)return vec4(x,0.,1.,0.);
   float u=clamp((.216-x)/.176,0.,5.);
   int i=min(4,int(u));
   float v=u-float(i),w=1.-v;
   vec4 a=i==0?vec4(.216,0.,1.,0.):Spine[max(0,i-1)];
   vec4 b=Spine[i];
   vec2 p=a.xy*w*w*(1.+2.*v)+b.xy*v*v*(1.+2.*w)-.176*v*w*(w*a.zw-v*b.zw);
   vec2 d=normalize((a.xy-b.xy)*(6.*v*w/.176)+w*(1.-3.*v)*a.zw+v*(1.-3.*w)*b.zw);
   return vec4(p,d);
 }\n`+gl.vertexShader
             .replace('void main() {',`
               void main() {
               vec4 centre=spine(position.x);
               mat2 turn=mat2(centre.zw,vec2(-centre.w,centre.z));
               `)
             .replace('#include <beginnormal_vertex>','#include <beginnormal_vertex>\n objectNormal.xz=turn*objectNormal.xz;')
             .replace('#include <begin_vertex>',`
               vec3 transformed=vec3(position);
               transformed.xz=centre.xy+turn*vec2(0.,position.z);`)
         };
         continue
       }
       m.userData.gpuTag=4;
       m.userData.motion=f.motion;
       if(m.material.userData.finish===11)m.material.customProgramCacheKey=()=>'silver-flank';
       m.material.onBeforeCompile=gl=>{
         gl.uniforms.BodyMotion={value:f.motion};
         gl.vertexShader='uniform vec4 BodyMotion;\n'+gl.vertexShader
           .replace('void main() {',`
             void main() {
             float along=clamp((.19-position.x)/.69,0.,1.);
             float phase=BodyMotion.x+position.x*BodyMotion.w;
             float turn=BodyMotion.y*sin(phase)-BodyMotion.z;
             float slope=along*along*BodyMotion.y*BodyMotion.w*cos(phase)-2.*along*turn/.69;
             `)
           .replace('#include <beginnormal_vertex>','#include <beginnormal_vertex>\n objectNormal.x-=slope*objectNormal.z;')
           .replace('#include <begin_vertex>',`
             vec3 transformed=vec3(position);
             transformed.z+=along*along*turn;`)
         if(m.material.userData.finish===11){
           gl.vertexShader='varying vec2 tileCoord;\n'+gl.vertexShader.replace('void main() {','void main() { tileCoord=uv;');
           gl.fragmentShader='varying vec2 tileCoord;\n'+gl.fragmentShader.replace('#include <color_fragment>',`
             #include <color_fragment>
             float along=tileCoord.x;
             float band=tileCoord.y*35.4+1.075*sin(4.1*along)+.21*cos(12.*along+4.*tileCoord.y);
             float arc=fract(band)-.5;
             float cell=31.4*along+.5*floor(band)-1.152*arc*arc+.17*cos(floor(band)*3.69);
             float lip=fract(cell);
             float fade=max(0.,1.-24.*length(fwidth(tileCoord)));
             float shimmer=fade*smoothstep(.084,.264,along)*(1.-smoothstep(.698,.814,along));
             float shade=.047+.059*sin(lip*6.283-.5)+.155*exp(-17.*lip);
             diffuseColor.rgb*=1.-shade*shimmer;
             diffuseColor.rgb+=vec3(.021,.026,.029)*pow(lip,6.)*shimmer;
           `)
         }
       }
     }
   }
 }
 // The silver body's undulation is composed from five short arcs. Integrate
 // the tangent along the centreline first, then interpolate each rigid
 // cross-section on the GPU. Its tail no longer stretches on a tight turn.
 const lead=.216,spacing=.176;
 function backbone(f,phase,bend,hunt){
   const bones=f.spine;
   const heading=u=>{
     const wave=phase-.776-u*6.72;
     const torque=clamp(bend/.167,-1,1);
     return (.796+.173*hunt)*pow(u,1.192)*cos(wave)+.612*torque*u+.106*u*sin(2.1*wave+.38)
   };
   let x=lead,z=0;
   for(let i=0;i<5;i++){
     const k=4*i;
     for(let j=0;j<8;j++){
       const a=heading((i*8+j+.5)/40);
       x-=spacing/8*cos(a);z-=spacing/8*sin(a)
     }
     const a=heading((i+1)/5);
     bones[k]=x;bones[k+1]=z;bones[k+2]=cos(a);bones[k+3]=sin(a)
   }
   const [tx,tz,dx,dz]=f.skin(f.tailJoint);
   f.caudal.position.set(tx,0,tz);f.caudal.rotation.y=-Math.atan2(dz,dx)
 }
 function alongSpine(a,x,z=0){
   if(x>=lead)return [x,z,1,0];
   const u=clamp((lead-x)/spacing,0,5),i=min(4,Math.floor(u)),k=i*4;
   const v=u-i,w=1-v;
   const point=[0,0,0,0];
   for(let j=0;j<2;j++){
     const p=i?a[k-4+j]:j?0:lead,q=a[k+j];
     const m=i?a[k-2+j]:j?0:1,n=a[k+2+j];
     point[j]=p*w*w*(1+2*v)+q*v*v*(1+2*w)-spacing*v*w*(w*m-v*n);
     point[j+2]=(p-q)*6*v*w/spacing+w*(1-3*v)*m+v*(1-3*w)*n
   }
   const scale=1/Math.hypot(point[2],point[3]);
   point[2]*=scale;point[3]*=scale;
   point[0]-=z*point[3];point[1]+=z*point[2];
   return point
 }
 function swish(f,phase,bend,hunt){
   const {g,caudal,hands,tailJoint:x,motion}=f;
   const amplitude=dragon?.066+.024*hunt:.043+.012*hunt;
   const wave=dragon?7.061:6.068;
   const u=clamp((.19-x)/.69),k=phase+x*wave,turn=amplitude*sin(k)-bend;
   const z=u*u*turn,dz=u*u*amplitude*wave*cos(k)-2*u*turn/.69;
   motion.set(phase,amplitude,bend,wave);
   if(dragon){
     backbone(f,phase,bend,hunt);
     const elapsed=view.time-feeding;
     const gulp=ramp(1.178,1.887,elapsed)*ramp(4.714,3.792,elapsed);
     const bite=gulp*pow(.5+.5*cos((elapsed-2.157)*9.73),1.886);
     const breath=.5+.5*sin(flow*4.17-.83);
     f.jaw.rotation.z=-.006-.043*breath-.291*bite;
     for(const [side,joint] of f.gills){
       joint.rotation.y=side*(.014+.099*pow(1-breath,1.4)+bite*.07)
     }
     for(const [side,barb] of f.barbels){
       barb.rotation.z=.039+.078*sin(3.151*flow+.935*side)+.13*bite;
       barb.rotation.y=side*.123*sin(2.06*flow+side*.66)
     }
   }else{
     caudal.position.z=z;
     caudal.rotation.y=-Math.atan(dz)+.184*sin(k-.577)
   }
   for(const {hand,side} of hands){
     hand.rotation.y=side*((dragon?.099:.164)+.226*sin(.731*phase+.442*side));
     hand.rotation.z=(dragon?.073:.128)*cos(phase*.74)
   }
 }
 function path(i,f,hunt,el){
   let x,y,z,yaw,tilt,rate,steer;
   const turn=dragon?.174:shoal[i][3];
   const dir=turn>0?1:-1;
   const long=dragon?1.254:2.822,short=dragon?.546:.466+.041*(i%3);
   const at=dragon?flow*turn-.36:(flow-2)*turn+Math.asin(shoal[i][0]/long);
   const sn=sin(at),cs=cos(at);
   x=long*sn;
   z=(dragon?-.293:shoal[i][2])+short*cs;
   yaw=Math.atan2(short*sn*dir,long*cs*dir);
   steer=long*short*turn/((short*sn)**2+(long*cs)**2);
   y=dragon?.188+.236*sin(flow*.647)+.059*cos(flow*1.31):
     shoal[i][1]+.154*sin(flow*.798+i*.751)+.051*sin(flow*1.761-i*.625);
   rate=dragon?flow*3.359:flow*(5.95+i*.174)+2.117*i;
   tilt=(dragon?.045:.076)*cos(.762*flow+.934*i);
   if(hunt>0&&f.origin){
     const from=f.origin,side=from.dir,approach=dragon?ramp(0,2.216,el):ramp(0,1.46+i*.059,el);
     const yawTarget=dragon?
       -Math.acos(clamp((abs(feedX)+1.087)/2.377))*side+(side>0?0:-PI):
       (side>0?0:PI)+.24*sin(i*2.38);
     const lead=dragon?cos(yawTarget)*2.266:side*f.size*(.474+.238*(i%3));
     const tx=clamp(feedX-lead,dragon?-1.24:-3.186,dragon?1.24:3.186);
     const ty=dragon?clamp(1.57-.414*el,-.519,.897):1.344-.317*el+.448*sin(2.43*i+.234*el);
     const tz=dragon?clamp(2.21*sin(yawTarget)+.44,-1.53,.316):.036+.766*cos(i*2.43);
     const mix=(a,b,t)=>a+(b-a)*t;
     x=mix(x,mix(from.x,tx,approach),hunt);
     y=mix(y,mix(from.y,ty,approach),hunt);
     z=mix(z,mix(from.z,tz,approach),hunt);
     const end=angleNear(from.yaw,yawTarget);
     const towards=mix(from.yaw,end,approach);
     yaw=mix(yaw,angleNear(yaw,towards),hunt);
     tilt+=hunt*(dragon?.079:.203)*sin(i+el*2.38);
     rate+=.462*min(el,2)*hunt
   }
   if(f.prev!=null&&f.dt>0){
     yaw=angleNear(f.prev,yaw);
     if(f.dt>0){
       const delta=clamp((yaw-f.prev)/f.dt,-2.46,2.46);
       yaw=f.prev+delta*f.dt;steer=clamp(delta,-1.53,1.53)
     }
   }
   f.prev=yaw;
   const bend=clamp(steer*(dragon?.243:.06),-.183,.183);
   f.g.position.set(x,y,z);
   f.g.rotation.set(0,yaw+(dragon?.018:.054)*sin(rate),tilt,'YXZ');
   swish(f,rate,bend,hunt)
 }
 // Solve in the camera plane as well as the tank. Fish in different lanes
 // are free to pass in depth without hiding one another for an entire lap.
 // A decaying displacement prevents a pair from snapping sides at a crossing.
 function separate(n,hunt,dt){
   const c=cos(view.yaw),s=sin(view.yaw),pitch=.108+view.pitch;
   const ph=sin(pitch),pc=cos(pitch);
   const radius=max(7.87,14.18/view.aspect),spring=Math.exp(-max(dt,.001)*4.7);
   for(let i=0;i<n;i++){
     const f=fish[i],p=f.g.position;
     if(!f.dodge){f.dodge=vec();f.base=vec()}
     f.base.copy(p);
     p.addScaledVector(f.dodge,spring);
     const pose=abs(cos(f.g.rotation.y-view.yaw));
     f.rw=f.size*(.25+.306*pose);
     f.rh=[.339,.531,.401,.236,.392][f.type]*f.size
   }
   for(let pass=0;pass<5;pass++){
     for(let i=0;i<n;i++){
       const A=fish[i],a=A.g.position;
       const z=a.x*s+a.z*c;
       const perspective=radius/max(3.,radius-z*pc-a.y*ph);
       A.X=(a.x*c-a.z*s)*perspective;
       A.Y=(a.y*pc-z*ph)*perspective;
       A.S=perspective
     }
     for(let i=0;i<n;i++)for(let j=i+1;j<n;j++){
       const A=fish[i],B=fish[j],a=A.g.position,b=B.g.position;
       const w=(A.rw*A.S+B.rw*B.S)*(.973-.297*hunt);
       const h=(A.rh*A.S+B.rh*B.S)*(1.02-.212*hunt);
       const x=(A.X-B.X)/w,y=(A.Y-B.Y)/h;
       const d=sqrt(x*x+y*y);
       if(d>=1)continue;
       const force=.321*(1-d)/(.011+d);
       const dx=clamp(x*force*w,-.148,.148),dy=clamp(y*force*h,-.129,.129);
       const dz=clamp((a.z-b.z)*.04*(1.-d),-.051,.051);
       a.x+=dx*c;a.y+=dy;a.z+=dz-.46*dx*s;
       b.x-=dx*c;b.y-=dy;b.z-=dz-.46*dx*s
     }
     for(let i=0;i<n;i++){
       const f=fish[i],a=f.g.position;
       a.x=clamp(a.x,-3.35,3.35);
       a.y=clamp(a.y,-1.183,1.401);
       a.z=clamp(a.z,-1.154,1.271)
     }
   }
   for(let i=0;i<n;i++){
     const f=fish[i],p=f.g.position;
     f.dodge.lerp(p.sub(f.base),dt===0?1:min(1,max(.034,dt)*16.8)).clampLength(0,1.28);
     p.copy(f.base).add(f.dodge);
     if(!f.last)f.last=p.clone();
     if(dt>0)p.sub(f.last).clampLength(0,(3.46+1.2*hunt)*dt).add(f.last);
     f.last.copy(p)
   }
 }

 // Match the rigid joints in MiniMotion when inspecting the miniature
 // from a browser. The fish swim in world space, independently of the eye.
 // speed, phase, vertical lane, depth, X/Z radii, feeding Y/Z and jaw offset.
 const lanes=[
   [.242,-.706,.176,.912,2.712,.29,.123,.913,.633],
   [-.206,.624,.758,-.288,2.517,.31,.622,-.673,.692],
   [-.279,-.146,1.287,.753,2.729,.321,1.044,.734,.556],
   [.298,-.466,-.743,1.112,1.934,.246,-.723,1.057,.489],
   [-.251,.536,-.391,-.074,1.81,.253,-.504,-.279,.702]
 ];
 let schoolStart=-99;
 function tankMotion(t,grains){
   // A second tap adds food at the same point without snapping the school
   // back to the idle path half-way through its current turn.
   if(feeding-schoolStart>=6.63)schoolStart=feeding;
   const age=t-schoolStart;
   tide(t,age);
   const chase=smooth(age*.567)*smooth((6.63-age)*.46);
   const x0=.816*sin(schoolStart*2.2);
   for(const [i,f] of fish.entries()){
     const [speed,start,lane,depth,long,r,yBite,zBite,lead]=lanes[i],q=t*speed+start,dir=speed>0?1:-1;
     const x=long*sin(q),y=lane+.057*sin(.788*t+.692*i),z=depth+r*cos(q);
     const side=long*sin(schoolStart*speed+start)>x0?-1:1;
     const tx=x0-side*lead,ty=max(-.029,.708-age*.199)+yBite;
     f.g.position.set(x+(tx-x)*chase,y+(ty-y)*chase,z+(zBite-z)*chase);
     const wave=t*(5.91+i*.174)+2.12*i;
     const yaw=Math.atan2(r*sin(q)*dir,long*cos(q)*dir);
     const facing=(side>0?0:PI)+.182*sin(i*1.733);
     const track=q+(dir<0?PI:0),a=angleNear(track,yaw),b=angleNear(track+(3.1-age)*speed,facing);
     const turn=a+chase*(b-a);
     f.g.rotation.set(0,turn+sin(wave)*.06458,.07051*cos(.762*t+i)+chase*.11,'YXZ');
     f.caudal.rotation.y=sin(wave-1.31)*(.48346+chase*.10472);
     for(const {hand,side} of f.hands){
       hand.rotation.y=side*(.17453+sin(wave*.731+.442*side)*.22689);
       hand.rotation.z=.10472*cos(wave*.74)
     }
     takeFood(f,i,grains,0,x0,yBite,zBite,t);

   }
   for(const [i,p] of weeds.entries())p.rotation.z=.05952*sin(t+i*.38);
   for(const [i,{p}] of bubbles.entries()){
     const h=(t*(.074+.011*(i%5))+i*.177)%1;
     p.position.set(3.43*cos(i*8.444)+.163*sin(8*h+t+i),-1.69+h*3.653,.8*sin(i*2.63));
     p.scale.setScalar((.417+.726*h)*(.736+.153*(i%3))*max(.011,smooth((1-h)*14.38)))
   }
   shimmer.position.set(.227*sin(.618*t),.008*sin(.936*t),.159*cos(.463*t));
   shaft.position.x=.226*sin(.416*t)+.098*cos(.817*t);
   orbit([0,0,0],max(11.96,16.6/view.aspect),view.yaw+.388,.215+view.pitch,38)
 }

 // Three mouth openings, with three grains entrained by each short
 // inflow. Compute the target from the live jaw, not a screen position.
 const muzzle=vec(),anchor=vec();
 function swallow(f,age){
   const centre=2.157,period=tau/9.73;
   anchor.set(.497,.065,0).sub(f.jaw.position).applyQuaternion(f.jaw.quaternion).add(f.jaw.position);
   muzzle.set(.496,.07,0).lerp(anchor,.5);
   muzzle.multiplyScalar(f.size).applyQuaternion(f.g.quaternion).add(f.g.position);
   for(let i=0;i<crumbs.length;i++){
     const grain=crumbs[i],pulse=i%3,eta=centre+period*Math.floor(i/3)+(pulse-1)*.046;
     const remain=eta-age;
     grain.visible=age>=0&&remain>-.047;
     if(!grain.visible)continue;
     const a=tau*i*.38197;
     const current=.083*sin(age*2.91+a);
     const x=feedX+(.105+.037*i)*cos(a)+current;
     const y=1.9-(.404+.036*cos(a))*age+.108*sin(a);
     const z=.418+.156*sin(2.414*i)+.078*cos(a+age);
     const inflow=ramp(.674+.058*pulse,0,remain);
     grain.position.set(x,y,z).lerp(muzzle,inflow);
     grain.scale.setScalar(max(.001,(.611+.086*pulse)*ramp(-.047,.021,remain)))
   }
 }
 // Offset the five eating beats so neighbouring fish do not snap
 // shut together. Additional panel grains return to the same live jaw.
 const deadlines=[3.314,2.889,2.441,4.182,3.751,2.081,2.669,3.515,4.354];
 function takeFood(f,i,age,repeat,x0,y0,z0,t){
   const target=deadlines[i]+repeat*.673,left=target-age;
   const pulse=smooth((.258-abs(left))/.223);
   const breath=.5+.5*sin(t*(3.611+.182*i)+1.58*i);
   const g=.017+.062*breath+(.329+.031*(i%2))*pulse;
   f.jaw.rotation.z=repeat===0?-g:min(-g,f.jaw.rotation.z);
   const rank=i+(volume?0:repeat*clamp(s.count||5,3,9));
   const p=crumbs[rank],scale=smooth((left+.094)/.286);
   p.visible=age>=0&&scale>.0001;
   if(!p.visible)return;
   const x=x0+(volume?.113:.08+.049*sqrt(rank))*cos(rank*1.72+age*.777);
   const y=1.923+(y0+.297-1.923)*age/target;
   const z=z0+.098*sin(rank*1.98);
   const pull=smooth((.673-left)/.656);
   muzzle.set(.503,f.tipY+.026*f.jaw.rotation.z,0).multiplyScalar(f.size)
     .applyQuaternion(f.g.quaternion).add(f.g.position);
   p.position.set(x,y,z).lerp(muzzle,pull);
   p.scale.setScalar(scale)
 }
 function animate(t,dt){
   if(!started){flow=t;rig()}
   flow+=dt*(s.slow?.43:1);started=true;
   uniforms.uT.value=flow;uniforms.aspect.value=view.aspect;
   const el=t-feeding;
   if(volume)return tankMotion(t,el);
   tide(flow,el);
   const hunt=ramp(0,.269,el)*ramp(6.71,4.068,el);


   const n=dragon?1:clamp(s.count||5,3,9);
   for(let i=0;i<fish.length;i++){
     const f=fish[i];f.g.visible=i<n;
     if(!f.g.visible)continue;
     f.dt=dt;path(i,f,hunt,el)
   }
   if(dragon)swallow(fish[0],el);
   else{
     separate(n,hunt,dt);
     for(let j=0;j<crumbs.length;j++){
       const i=j%n;
       takeFood(fish[i],i,el,Math.floor(j/n),feedX,.197+.397*cos(2.43*i),.036+.766*cos(i*2.43),flow)
     }
   }

   for(let j=0;j<weeds.length;j++)weeds[j].rotation.z=.075*sin(flow*1.01+j*.383);
   for(let i=0;i<bubbles.length;i++){
     const {p,x,y,z,v,r}=bubbles[i];
     const f=(y+flow*v)%1;
     p.position.set(x+.123*sin(8*f+flow*.89+i),-1.69+f*3.93,z);
     if(seafoam){
       p.scale.setScalar(r*(.68+f*.71));p.updateMatrix();seafoam.setMatrixAt(i,p.matrix)
     }
   }
   if(seafoam)seafoam.instanceMatrix.needsUpdate=true;
   if(dragon){
     const f=fish[0],g=f.g;
     const center=s.close?.47:.159,tx=g.position.x*center,ty=.028+g.position.y*center*.457;
     const a=view.yaw,b=.108+view.pitch;
     const R=max(7.87,14.18/view.aspect)/(s.close?1.148:1);
     // Compute the camera distance from the current pose, not the rest
     // bounding box. The whiskers and tail can both swing toward the viewer.
     const focal=1/Math.tan(PI*17/180),v=vec();
     let distance=R;
     function include(x,y,z){
       v.set(x,y,z).multiplyScalar(f.size).applyQuaternion(g.quaternion).add(g.position);
       const X=v.x-tx,Y=v.y-ty,Z=v.z;
       const d=X*sin(a)+Z*cos(a);
       const right=X*cos(a)-Z*sin(a);
       const up=Y*cos(b)-d*sin(b);
       const front=Y*sin(b)+d*cos(b);
       distance=max(distance,front+max(abs(right)/(.93*view.aspect),abs(up)/.87)*focal)
     }
     for(const j of [-1,1]){
       include(.623,.116,.088*j);
       include(.291,.106*j,.076*j);
       for(const x of [-.646,-.594,-.472,-.336,-.12,.143]){
         const [p,q]=f.skin(x);
         include(p,.116*j,q)
       }
     }
     orbit([tx,ty,0],distance,a,b,34)
   }else orbit([0,.024,0],max(7.87,14.18/view.aspect),view.yaw,.108+view.pitch,34)
 }
 return {
   fps:26,draw:animate,water:{uniforms,fish,bubbles,rig,weeds,crumbs,muzzle},
   softShadow:{target:[0,-.58,0],span:5.86},
   drag(x,y){
     view.yaw=volume?view.yaw+x*4:clamp(view.yaw+x*1.14,-.61,.61);
     view.pitch=clamp(view.pitch+y*.7,volume?-.63:-.134,volume?.63:.302)
   },
   tap(x){launch(x)},
   sync(st,prev){
     if(st.decor!==prev.decor)palette();
     if(st.event&&st.event!==prev.event)launch(st.x??.5)
   }
 }
};
