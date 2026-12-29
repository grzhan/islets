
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
   const pane=new T.MeshPhongMaterial({color:0x4bbfdf,transparent:true,opacity:.105,side:T.DoubleSide,depthWrite:false});
   const edge=new T.MeshPhongMaterial({color:0xa0f7ff,transparent:true,opacity:.428,side:T.DoubleSide,depthWrite:false});
   const surface=new T.MeshPhongMaterial({color:0x65bfd4,transparent:true,opacity:.183,side:T.DoubleSide,depthWrite:false});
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
   patch(aquarium,62,22,(u,v)=>{
     const x=(u-.5)*8.867,z=(.5-v)*3.964;
     const q=sin(x*4.+z*.94)+cos(4.71*z+sin(x*3.6))+.46*sin(8*x+z*11.);
     return [x,2.034+.014*q,z,rgb(0x7cbac2,0xebffff,smooth(.63*q))]
   },surface);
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
 patch(aquarium,volume?83:118,volume?38:54,(u,v)=>{
   const x=(u-.5)*span*2,z=(.5-v)*depth*2,h=floor(x,z)+rnd()*.018;
   const tint=.37+.13*sin(2.66*x+cos(z*3))+.056*cos(x*6.+z*3.)+.345*rnd();
   const c=rgb(sandA,sandB,tint).multiplyScalar(.43+.41*ramp(4.19,.4,abs(x))+.076*sin(2.8*z));
   return [x,h,z,c]
 },0xffffff);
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
     float f=exp(-4.*abs(s-.73))*.149;
     gl_FragColor=vec4(.47,.98,.98,f);
   }`,uniforms,{transparent:true,blending:T.AdditiveBlending,depthWrite:false});
   ripple.position.y=-1.701;ripple.rotation.x=-PI*.5
 }
 function basalt(x,z,r,h,c,y=floor(x,z)){
   const tone=(p,q,v,f)=>{
     const line=.5+.5*sin(p*6.14+q*17.3+v*2.173+f*4.92);
     const tint=rgb(c,dragon?0x749a94:0xb3b696,.216*ramp(.14,.82,q));
     const fleck=pow(line,7)*.117;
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
     patch(weed,style===1?15:12,4,(u,v)=>{
       const b=a+twist*u,left=v*2-1,angle=u*(5.42+1.07*j);
       const curve=pow(sin(PI*u),style===1?.64:.87);
       const r=d*u+wave*sin(u*6.7+.85*j)*u;
       const width=w*left*curve*(1+.069*sin(angle*2.48));
       const curl=.041*abs(left)*curve+.066*u**3;
       const X=cos(a)*r+width*cos(b)-curl*sin(b)+.235*u*u;
       const Z=sin(a)*r+width*sin(b)+curl*cos(b);
       const Y=l*u-(style===1?.283:.111)*u**4+.042*left*curve+.007*sin(angle*2.61);
       const tint=rgb(shade,c,.08+.89*pow(u,.798));
       tint.lerp(color(0xc7ffb3),.083*(1-abs(left))**6+.032*abs(left)**5);
       return [volume?clamp(X,-4.146-x,4.146-x):X,Y,volume?clamp(Z,-1.887-z,1.887-z):Z,tint]
     },0xffffff,5)
   }
 }
 const stands=volume?
  [[-3.693,-1.038,3.216],[3.657,-.808,2.942],[2.798,-1.218,2.135],[-2.323,-1.17,1.85],[-3.677,.612,1.163,1],[3.522,.692,1.224,1]]:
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
     const m=patch(p,15,profile.length-1,(u,v,I,J)=>{
       const [d,y,b]=profile[J],l=u*tau;
       const R=d*k*size*(1+.067*sin(l*3+.31*y));
       const tint=rgb(0x3c2248,tone,b);
       if(J===4||J===5)tint.lerp(color(0xffecaa),.47);
       return [R*sin(l),y*h+.015*sin(l*3+4*y)*y*y,R*cos(l),tint]
     },0xffffff);
     smoothJoin(m,15,profile.length-1)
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
   const p=group(aquarium,'',x,floor(x,z)+.167,z);
   const profile=[[0,0,0],[.217,.034,-.168],[.547,.344,-.218],[.783,.476,-.34],[1,.44,-.53]];
   const wood=profile.map(([x,y,z])=>[direction*x*length,y*length,z]);
   function bark(u,v){
     const vein=.5+.5*cos(v*11+sin(u*12)+sin(v*5+.36));
     return rgb(dragon?0x100f15:0x231515,dragon?0x664731:0xa37a44,.236+.293*vein+.144*u)
   }
   sweep(p,wood,(u,v)=>.231*pow(1-u,.758)*(.914+.092*sin(v*5+u*3)),bark,0,32,17);
   for(let i=0;i<6;i++){
     const base=wood[i%3],a=i*1.947,side=cos(a)*.35;
     const tip=[base[0]+direction*(.1+sin(a)*.75),base[1]+(i%2?.4:-.377),base[2]+cos(a)*.56];
     sweep(p,[base,[base[0]+side,base[1]+(i%2?.33:-.048),base[2]+.211],tip],
       u=>.074*pow(1-u,.714),bark,0,19,9)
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
   [.904,.088,-.036,.058],[.963,.08,.016,.039],[.988,.079,.051,.022],[1,.075,.073,.001]
 ]);
 function swimmer(n){
   const g=group(root,'Swimmer'+n),hands=[];
   const type=dragon?5:species[n],angel=type===1,butterfly=type===2,clown=type===0,neon=type===3,tang=type===4;
   const [a,b,edge]=[
     [0xff6812,0xfff6dd,0x1e1b31],[0xffcf53,0xfffecc,0x1b2040],[0xffb500,0xffea45,0x523225],
     [0x28e4ea,0xff3047,0x1743a6],[0x175bf1,0x07208c,0x11122d],[0x76adce,0xffead4,0x233e56]
   ][type];
   const H=[.231,.328,.274,.136,.255,.114][type],D=dragon?.08:neon?.079:angel?.099:.128;
   const slice=dragon?silver:stations([
     [0,H*.146,-H*.173,D*.173],[.092,H*.204,-H*.214,D*.229],[.183,H*.386,-H*.408,D*.341],
     [.35,H*.727,-H*.769,D*.681],[.57,H,-H*.972,D*.956],[.71,H*.98,-H*.946,D],
     [.82,H*.816,-H*.765,D*.913],[.937,H*.251,-H*.327,D*.539],
     [.978,H*.069,-H*.166,D*.341],[1,-.006,-.009,D*.026]
   ]);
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
     if(tang){
       const sweep=.23+.112*sin(8.47*u)-.19*(1-ramp(.21,.62,u));
       const w=.113+.037*pow(sin(PI*u),2)+.254*ramp(.68,.58,u);
       const contrast=ramp(w+.118,w-.009,abs(v-sweep))*ramp(.902,.756,u);
       const stripe=ramp(.71,.831,v)*ramp(.9,.76,u);
       c=rgb(rgb(a,0x056ce7,.62*abs(v)),edge,max(stripe,contrast));
       c.lerp(color(0x2878ef),ramp(1.,.41,((u-.478)/.147)**2+((v-.137)/.345)**2));
       c.lerp(color(0xffcc16),ramp(.18,.089,u))
     }else if(neon){
       const pin=.211-.537*(1-u)**2;
       const base=rgb(u<.59?b:0xffd6b7,edge,ramp(pin-.17,pin+.046,v));
       c=rgb(base,a,ramp(pin-.21,pin-.13,v)*ramp(pin+.201,pin+.135,v))
     }else if(dragon){
       const white=rgb(0xc4d0cf,0x547689,ramp(.11,.91,v));
       const blue=rgb(0x243f56,0x55708d,ramp(-1,.23,v));
       c=rgb(blue,white,ramp(.69,.764,u));
       c.lerp(color(0xffe0bd),ramp(-.446,-1,v)*.67);
       c.lerp(color(0x1b3749),ramp(.76,.99,v)*.72)
     }
     if(!dragon)c=rgb(c,0xffffe4,.126*ramp(-.34,-.99,v));
     return c.clone().multiplyScalar(.791+.216*abs(side)+.083*v)
   }
   const J=dragon?44:neon?24:32;
   // Resolve large unpatterned intervals so round fins and sharp stripes
   // do not come at the cost of a faceted silhouette.
   const angular=Array.from({length:J+1},(_,j)=>pigment(sin(tau*j/J)));
   const samples=[],intervals=angular[0].length-1;
   for(let i=0;i<intervals;i++){
     const span=Math.max(...angular.map(p=>p[i+1][0]-p[i][0]));
     const count=Math.ceil((dragon?82:neon?37:46)*span);
     for(let j=0;j<count;j++)samples.push([i,j/count])
   }
   samples.push([intervals-1,1]);
   const I=samples.length-1;
   const body=patch(g,I,J,(t,v,i,j)=>{
     const [l,q]=samples[i],stops=angular[j];
     const [u0,c]=stops[l],[u1,d]=stops[l+1],u=u0+(u1-u0)*q;
     const angle=tau*v,side=cos(angle),y=sin(angle);
     return [...hull(u,angle),bands(u,y,side,rgb(c,d,q))]
   },0xffffff,dragon?6:1);
   smoothJoin(body,I,J,false);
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
   function fan(u,v){
     const h=2*v-1,k=sin(v*PI);
     const bx=dragon?.075+.087*sqrt(max(0,1-h*h)):clown?.181+.034*k:butterfly?.188+.027*k:.117+.111*(1-k);
     const wide=dragon?.092:neon?.134:angel?.257:.16;
     const slope=wide*(dragon?1:.926+.071*cos(h*5.34));
     const tip=sin(PI*v*2)*(dragon?.003:.013);
     return [(.015*(1-u)-u*bx),h*(H*.188*(1-u)+pow(u,.779)*slope)+tip*u,
       (.009*sin(PI*v*1.73)+.0031*cos(v*tau*(dragon?22:12)))*u]
   }
   const edges=dragon?88:42;
   patch(caudal,dragon?16:10,edges,(u,v)=>[...fan(u,v),rayTint(u,v,dragon?22:10)],0xffffff,5);
   for(const side of [-1,1]){
     const start=dragon?.006:.124,end=dragon?(side>0?.523:.654):angel?.737:.735;
     const finSize=dragon?(side>0?.054:.071):angel?.235:clown?.092:neon?.065:.128;
     const stripes=dragon?(side>0?34:43):13;
     const bumps=type===0&&side>0;
     function ridge(u,v){
       const t=start+(end-start)*u;
       const p=hull(t,side*PI*.5);
       const height=dragon?.52*pow(max(0,1-u*u),.51)+.55*pow(max(0,sin(PI*u*.93)),.48):
         pow(max(0,sin(PI*u**(angel?.753:.794))),.578);
       const base=bumps?1-.344*max(0,cos((u-.327)*9)):1;
       const reach=dragon?.097*(1-u)**1.51:angel?.276:clown?.105:.149;
       const fade=dragon?ramp(1,.952,u):1;
       const frill=.013*(.062+.89*finSize)*cos(tau*u*stripes);
       return [p[0]-v*reach*(dragon?1:height),
         p[1]+side*((finSize*height*base+frill)*v*fade-.011),
         (.0053*cos(u*tau*stripes)+.011*sin(PI*u*2))*v]
     }
     patch(g,stripes*3,dragon?12:8,(u,v)=>{
       let tint=rayTint(v,u,stripes);
       if(!dragon){
         if(angel){
           const band=min(abs(u-.209),abs(u-.659));
           tint.lerp(color(edge),ramp(.126,.051,band)*ramp(.881,.547,v))
         }else if(tang)tint=rgb(0x2147b8,0x13172e,ramp(.22,.89,v));
         else if(neon)tint=rgb(0x69abc5,0xebcce1,v*.72)
       }
       return [...ridge(u,v),tint]
     },0xffffff,5,side<0);
     if(dragon||angel){
       const border=Array.from({length:16},(_,i)=>ridge(i/15,.972));
       sweep(g,border,u=>(dragon?.0011:.0028)*(.23+.77*sin(PI*u)),dragon?0xffceaf:b,1,37,5);
     }
     // Eyes sit flush on the domed cheek. The iris has a dark limbal ring,
     // a metallic rim, a blue-black pupil and two reflections in the cornea.
     const U=dragon?.883:neon?.862:.84,Y=dragon?.043:clown?.036:.038;
     const er=dragon?.0189:angel?.039:neon?.034:.046;
     const pos=lateral(U,Y,side,dragon?.001:.0015);
     const eye=group(g,'',...pos),e=.0005;
     const dzdx=(lateral(U+e,Y)[2]-lateral(U-e,Y)[2])/(2*e);
     const dzdy=(lateral(U,Y+e)[2]-lateral(U,Y-e)[2])/(2*e);
     eye.quaternion.setFromUnitVectors(vec(0,0,1),vec(-dzdx,-dzdy,side).normalize());
     const irisColor=dragon?0xb68b5c:angel?0xff9648:clown?0xffbe55:0xffefbd;
     oval(eye,0,0,0,er*1.238,er*1.238,er*.362,dragon?0x594941:edge,0,dragon?36:17);
     oval(eye,0,0,er*.21,er*1.091,er*1.091,er*.291,irisColor,dragon?3:1,dragon?38:16);
     if(dragon){
       const iris=patch(eye,80,5,(u,v)=>{
         const a=tau*u,r=er*(.618+.443*v);
         const c=rgb(0x7b643c,0xffe0a2,(.72-.51*sin(a))*(.851+.193*sin(a*29)));
         return [r*cos(a),r*sin(a),er*(.559-v*.197),c]
       },0xffffff,6,true);
       smoothJoin(iris,80,5)
     }
     oval(eye,0,0,er*.434,er*(dragon?.723:.792),er*(dragon?.723:.792),er*.339,0x060d1e,1,dragon?36:15);
     oval(eye,-.214*er,.284*er,.749*er,.184*er,.159*er,.039*er,0xf7ffff,2,11);
     if(dragon)oval(eye,.28*er,.167*er,.737*er,.071*er,.061*er,.029*er,0xcceaff,2,9);
     if(angel)sweep(g,[[.107,-.232,.039*side],[.007,-.431,.061*side],[-.299,-.594,.074*side]],
       t=>.0082*(1-t*.939),0xfff1c5,1,16,6);
     if(butterfly){
       const u=.339,y=.113,[x0,z0,d]=lateral(u,y,side);
       for(const [r,c,s] of [[.061,0xfff9a3,.0],[.045,0x181c2e,.011]]){
         const eyeSpot=oval(g,x0,z0,d+side*s,r,r*1.14,.014,c,0,16);
         eyeSpot.rotation.y=-.34*side
       }
     }
     const p=dragon?.746:.726,fy=dragon?-.03:-.041;
     const hand=group(g,'Fin'+n+(side>0?'L':'R'),...lateral(p,fy,side,-.006));hands.push({side,hand});
     const spread=dragon?.076:.199,length=dragon?.323:.196,rays=dragon?13:7;
     function wing(u,v){
       const t=sin(PI*u)**.762;
       const width=spread*(v-.5)*t;
       return [-u*length-(v-.5)*t*(dragon?.092:.055),
         (dragon?.49:1)*width-u*(dragon?.026:.083)-.008*sin(PI*u),
         side*(u*(dragon?.173:.086)+width*(dragon?.882:.14)+.017*t+.0024*u*sin(v*tau*rays))]
     }
     patch(hand,dragon?22:9,rays*3,(u,v)=>{
       const tint=dragon?rgb(0x385d78,0xf29e79,.324+.71*u):rgb(a,tailTint,u);
       const ray=pow(.5+.5*cos(v*tau*rays),4);
       const m=rgb(tint,0xffecc3,.18*ray+.43*ramp(.86,1,v));
       if(clown)m.lerp(color(edge),ramp(.66,.79,u)*ramp(1,.952,u));
       if(tang)m.lerp(color(0xffda28),ramp(.39,.816,u));
       return [...wing(u,v),m]
     },0xffffff,5,side>0);
     if(dragon){
       const spine=Array.from({length:9},(_,i)=>wing(i/8,.97));
       sweep(hand,spine,t=>.0029*(1-.89*t),0xc48a6b,6,23,7);
       const fin=group(g,'',...lateral(.538,-.083,side,-.006));
       patch(fin,14,19,(u,v)=>[-u*.138,-.04*u+.026*(v-.5)*sin(PI*u),
         side*(u*.082+.043*(.4-v)*sin(PI*u)),rayTint(u,v,6)],0xffffff,5)
     }
     if(dragon){
       sweep(g,[[.494,.069,side*.011],[.53,.086,side*.018],[.575,.089,side*.039],[.603,.092,side*.063]],
          u=>.0035*pow(max(.0004,1-u),.512),u=>rgb(0xe8bb89,0xffffe2,u),6,22,9);
       const lip=[.997,.983,.961,.931,.906,.893].map((t,i)=>lateral(t,[.074,.06,.032,.013,.009,.012][i],side,.0015));
       sweep(g,lip,u=>.00225*(1-.759*u),0x482837,0,24,8);
       const jaw=[.99,.972,.953,.922,.887,.851,.824].map((u,i)=>lateral(u,[.057,.04,.014,-.008,-.025,-.035,-.04][i],side,.0026));
       sweep(g,jaw,u=>.0039*(1-.861*u),u=>rgb(0xf9d5a0,0xccac8d,u),6,29,9);
       oval(g,...lateral(.947,.066,side,.00061),.00419,.00219,.00192,0x50342b,0,11);
       // Layered operculum, two arcing ridges and the cheek below the eye.
       function gill(u,v){
         const t=1.147-2.255*v;
         const start=.749+.048*t*t-.012*sin(v*PI);
         const at=start+(.859+.016*sin(PI*v)-start)*u;
         return hull(at,t,.0012+.0037*(1-u)*sin(v*PI),side)
       }
       patch(g,17,32,(u,v)=>{
         const rose=rgb(0x385a70,0xe9c9a2,ramp(.036,.946,v));
         const sheen=ramp(.19,.014,u)*(.726+.123*cos(v*27))+.238*(1-v);
         const [x,y,z]=gill(u,v);
         const base=bands(x+.5,sin(1.147-2.255*v),cos(1.147-2.255*v));
         return [x,y,z,rgb(rgb(rose,0xffefdb,sheen),base,ramp(.29,.992,u))]
       },0xffffff,6,side>0);
       for(const u of [.012,.116]){
         const points=Array.from({length:11},(_,i)=>gill(u,.024+.094*i));
         sweep(g,points,t=>(u<.1?.0027:.0014)*(.12+.88*sin(PI*t)),u<.1?0xffefd9:0x829293,6,24,6)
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
           patch(g,10,10,(u,v)=>{
             const lat=2*v-1,w=sqrt(max(0,1-lat*lat));
             const x=center+pitch*((u-.5)*1.151-.304*w*(1-u)+.137*lat*lat);
             const at=min(.759+.018*phi*phi,x);
             const off=(.00093+.0045*(1-u)*(.27+.73*w)+.00079*sin(u*PI)*w)*(.61+.39*ramp(.018,.316,center));
             const [px,py,pz]=hull(at,phi+lat*.178+.031*(at-.46),off*(1-.983*ramp(.71,.768,at)),side);
             const tint=rgb(flank,0x2b425b,.437*(1-w)+.459*pow(u,2.57));
             tint.lerp(color(row>1?0x80f6ff:0xf6e8d9),.279*pow(1-u,1.8)+.168*w);
             if(u<.035)tint.lerp(color(0xf6f7e4),.69);
             else if(u<.147)tint.multiplyScalar(.672);
             tint.multiplyScalar(.876+.116*w+.107*tone);
             return [px,py,pz,tint]
           },0xffffff,6,side<0)
         }
         if(row===0)for(let j=0;j<13;j++){
           const p=hull(.163+.041*j,.084,.006,side);
           oval(g,...p,.0023,.0013,.0012,0x5e7182,0,8)
         }
       }
     }else{
       const y=-.009;
       const lips=[lateral(.996,y,side,.001),lateral(.977,y-.009,side,.001),lateral(.954,y-.004,side,.001)];
       sweep(g,lips,t=>.0047*(1-.674*t),edge,0,9,6);
       const heel=[.766,.715,.703,.704,.731,.759].map((u,i)=>hull(u,.822-.353*i,.002,side));
       sweep(g,heel,t=>.0047*sin(PI*t),rgb(edge,a,.54),0,12,5);
     }
   }
   const tip=hull(1,0);
   oval(g,tip[0]-.008,tip[1]-.004,0,dragon?.012:.023,dragon?.006:.013,dragon?.016:.027,dragon?0xd4ad81:a,1,13);
   const size=dragon?4.89:[1.21,.947,.937,.828,1.162,.779,.954,.772,.812][n];
   g.scale.setScalar(size);
   return {g,caudal,size,hands,tailJoint,motion:new T.Vector4(),type}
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
       m.userData.gpuTag=4;
       m.userData.motion=f.motion;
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
       }
     }
   }
 }
 function swish(f,phase,bend,hunt){
   const {g,caudal,hands,tailJoint:x,motion}=f;
   const amplitude=dragon?.066+.024*hunt:.043+.012*hunt;
   const wave=dragon?7.061:6.068;
   const u=clamp((.19-x)/.69),k=phase+x*wave,turn=amplitude*sin(k)-bend;
   const z=u*u*turn,dz=u*u*amplitude*wave*cos(k)-2*u*turn/.69;
   motion.set(phase,amplitude,bend,wave);
   caudal.position.z=volume?0:z;
   caudal.rotation.y=volume?.472*sin(phase-1.34):-Math.atan(dz)+.184*sin(k-.577);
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
   const bend=volume?0:clamp(steer*(dragon?.243:.06),-.183,.183);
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

 function animate(t,dt){
   if(!started){flow=t;rig()}
   flow+=dt*(s.slow?.43:1);started=true;
   uniforms.uT.value=flow;uniforms.aspect.value=view.aspect;
   const el=t-feeding;
   const hunt=ramp(0,.269,el)*ramp(6.71,4.068,el);
   for(let i=0;i<crumbs.length;i++){
     const p=crumbs[i];p.visible=el>=0&&el<3.29+i*.143;
     if(!p.visible)continue;
     p.position.set(feedX+.097*cos(i*1.77+el*.86)*sqrt(i),1.96-el*(.421+.017*i)+.049*i,.36+.174*sin(i*1.98));
     p.scale.setScalar(clamp((3.29+i*.143-el)*6))
   }
   const n=dragon?1:volume?5:clamp(s.count||5,3,9);
   for(let i=0;i<fish.length;i++){
     const f=fish[i];f.g.visible=i<n;
     if(!f.g.visible)continue;
     f.dt=dt;path(i,f,hunt,el)
   }
   if(!dragon)separate(n,hunt,dt);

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
   if(volume)orbit([0,0,0],max(11.96,16.6/view.aspect),view.yaw+.388,.215+view.pitch,38);
   else if(dragon){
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
     const tip=f.caudal.rotation.y,z0=f.caudal.position.z;
     for(const j of [-1,1]){
       include(.606,.092,.066*j);
       include(.291,.106*j,.076*j);
       include(f.tailJoint-.169*cos(tip),.099*j,z0+.169*sin(tip));
       include(-.384,.107*j,z0*.78)
     }
     orbit([tx,ty,0],distance,a,b,34)
   }else orbit([0,.024,0],max(7.87,14.18/view.aspect),view.yaw,.108+view.pitch,34)
 }
 return {
   fps:26,draw:animate,water:{uniforms,fish,bubbles,rig,weeds},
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
