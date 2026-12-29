// Tidebud, Moonbun, Cinder, Button and Dew. The eyelids, legs, ornaments
// and appendages are separate articulated parts, also used by the native toy.
scenes[82]=scenes[117]=function(k){
 const {T,root,scene,state:s,view,volume,rnd,PI,tau,sin,cos,abs,sqrt,max,min,clamp,vec,rgb,group,mesh,oval,box,cyl,ring,stick,arc,patch,lights,backdrop,shade,orbit}=k;
 const species=s.species||0;
 const [sprout,bunny,kitten,owl,drake]=[0,1,2,3,4].map(i=>species===i);
 const skin=s.skin??[0,3,1,2,0][species];
 const tint=drake&&skin===0?0x70c7b5:[0x4ad0b8,0xff9141,0x789bfa,0xbd8cea][skin];
 const cheek=[0xfa9186,0xff7772,0xff9ead,0xff92a5][skin];
 const light=rgb(tint,0xffffff,.27),deep=rgb(tint,0x432544,.71);
 const ink=0x2c1b36,cream=0xfff0cf,pink=0xffb2ab,gold=0xffb638;
 
 lights(1.06,0xfffaff,0xffcfce);
 const sky=[0x74cbd4,0xf0a89c,0x9aa2e6,0xe5a8cf][skin];
 const uniforms={uT:{value:0},sky:{value:new T.Color(sky).convertLinearToSRGB()},aspect:{value:1}};
 backdrop(`
 uniform vec3 sky;
 void main(){
   vec2 p=vUv-.5;
   vec3 col=mix(vec3(1.,.87,.68),sky,smoothstep(.08,.98,vUv.y));
   col+=.17*exp(-3.*dot(p+vec2(.2,-.15),p+vec2(.2,-.15)));
   float curve=vUv.y-.23+.17*p.x*p.x;
   col=mix(mix(sky*.99,vec3(1.,.94,.8),.32),col,smoothstep(-.006,0.,curve));
   gl_FragColor=vec4(col,1.);
 }`,uniforms);
 function star(parent,x,y,z,size,c,tips=5){
   const sh=new T.Shape();
   for(let i=0;i<=tips*2;i++){
     const a=PI*i/tips,b=size*(i%2?.51:1);
     if(i===0)sh.moveTo(0,size);else sh.lineTo(sin(a)*b,cos(a)*b);
   }
   sh.closePath();
   return mesh(parent,new T.ExtrudeGeometry(sh,{depth:size*.26,bevelThickness:size*.14,bevelSize:size*.09,bevelSegments:2,steps:1}),c,1,x,y,z)
 }
 function flower(p,x,y,z,a,c){
   for(let i=0;i<5;i++)oval(p,x+.61*a*sin(tau*i/5),y+.61*a*cos(tau*i/5),z,a*.42,a*.42,a*.29,c,1,9);
   oval(p,x,y,z+a*.15,a*.4,a*.4,a*.29,gold,1,10)
 }
 // The figurine and its scene share a warm satin finish. Each accent sits
 // on the body surface or on its own molded joint, even at a grazing angle.
 const {turn,sweep,smoothJoin,pow}=k,hat=s.hat||0;
 const fade=(lo,hi,x)=>{const q=clamp((x-lo)/(hi-lo));return q*q*(3-2*q)};
 const shadeSkin=[0x008e89,0xe05421,0x464fbb,0x824cbb][skin];
 const stripe=[0x167979,0xc5571b,0x384b98,0x773f99][skin];
 const island=group(root,'Pedestal');
 shade(root,0,-.02,0,4.32,3.8,.42);
 turn(island,0,0,0,[[0,0],[1.061,0],[1.11,.007],[1.16,.027],[1.191,.054],[1.193,.081],
    [1.18,.109],[1.163,.119],[0,.119]],shadeSkin,1,104);
 ring(island,0,.052,0,1.178,.011,0xffe49b,3,96);
 ring(island,0,.109,0,1.173,.024,0xffc266,3,104);
 turn(island,0,0,0,[[0,.103],[1.147,.103],[1.166,.115],[1.185,.133],[1.193,.169],
    [1.183,.195],[1.156,.214],[1.107,.221],[0,.227]],light,1,104);
 ring(island,0,.202,0,1.152,.014,0xfff0b8,1,104);
 // A shallow cushion with a short, warm shadow under the little feet.
 const padScale=[1,.89,1,.956,.91][species];
 const cushion=patch(island,102,28,(u,v)=>{
   const a=tau*u,r=1.144*v,b=v*v,x=r*sin(a),z=r*cos(a);
   const toes=((abs(x)/padScale-.38)**2+(.79*z/padScale-.176)**2);
   const under=volume?.49:.11;
   const dark=under*Math.exp(-12*toes)+.123*(1-b);
   const c=rgb(0xffebce,0x985a49,dark);
   return [x,.264-.051*b-.018*b**6,z,c]
 },0xffffff,0,true);
 smoothJoin(cushion,102,28);
 shade(root,0,.264,.047,2.84,2.33,.37,0x592d49);
 // Tiny porcelain leaves with raised veins around the back of the plinth.
 function leaf(p,x,y,z,r,w,c,angle,azimuth=0){
   const g=group(p,'',x,y,z);g.rotation.set(0,azimuth,angle,'YXZ');
   const pos=(u,v)=>{
     const t=sin(u*PI),b=w*(1.08-.27*u)*pow(max(0,t),.68);
     return [b*cos(v),r*u,w*(.44*t+.32*b/w*sin(v))-.078*r*u*u]
   };
   smoothJoin(patch(g,9,8,(u,v)=>[...pos(u,tau*v),rgb(c,0xffef9c,.22*u*u)],0xffffff,1),9,8,false,true);
   if(r>.229){
     const pts=[.02,.29,.61,.88].map(u=>pos(u,PI/2));
     sweep(g,pts,t=>w*.052*(1-.89*t),rgb(c,cream,.36),0,9,5)
   }
   return g
 }
 for(let j=0;j<19;j++){
   const a=1.11+j*.226,d=1.011+.053*rnd(),h=.176+rnd()*.26;
   leaf(island,d*sin(a),.201,d*cos(a),h,.103+rnd()*.045,[0x5cbc8d,0x92d774,0x54b79c,0xbadb64][j%4],sin(3.53*j)*.67,a+PI)
 }
 for(let side of [-1,1]){
   const g=group(island,'',.913*side,.24,.459);g.rotation.y=side*.29;
   for(let i=0;i<3;i++){
     const h=[.185,.105,.088][i],x=side*(.117-i*.123),z=.11*i;
     const stalk=group(g,'',x,0,z);
     if(i<2){
       arc(stalk,[[0,0,0],[side*.024,h*.5,0],[0,h,0]],.016,0x6eb477,0,7);
       flower(stalk,0,h,0,i?.087:.122,i?0xfff4cf:side>0?0xff80a0:0xffa296)
     }else leaf(g,x,0,z,.17,.071,0x98cb6e,side*.86,side*.52)
   }
   for(let j=0;j<3;j++){
     const a=.45+.169*j,sz=.018+.005*j;
     oval(island,side*1.078*sin(a),.232,1.078*cos(a),sz,.022,sz,j===1?0xff9b86:0xffbc56,1,10)
   }
 }
 const pet=group(root,'Buddy',0,.255,0),body=group(pet,'Body',0,.926,0);
 const bodyScale=padScale;
 pet.scale.setScalar(bodyScale);
 const width=[.932,.854,.946,.9,.936][species],h=[.802,.842,.786,.91,.807][species],depth=[.772,.77,.784,.749,.83][species];
 const lean=[.159,.074,.059,.048,.096][species];
 const w0=f=>width*(1-lean*f+.017*cos(3*f));
 const profile=f=>sqrt(max(0,1-f*f));
 const depth0=f=>depth*(1-.089*f);
 function shell(x,y){
   const f=y/h;
   return depth0(f)*sqrt(max(.000001,1-f*f-(x/w0(f))**2))
 }
 function bodyTint(a,y){
   const shadow=.58*fade(-.176,-.98,y)+.18*fade(1.6,2.95,abs(a));
   let c=rgb(tint,shadeSkin,shadow);
   if(kitten){
     const tabby=fade(1.035,2.16,abs(a))*(1-fade(.038,.082,abs(y-.074*sin(3*a)-.289*Math.round((y-.074*sin(3*a))/.289))));
     c=rgb(c,stripe,tabby*.67*(1-fade(.48,.8,abs(y))))
   }
   return rgb(c,0xffedbe,fade(.23,1,y)*.235)
 }
 const I=104,J=56;
 const suit=patch(body,I,J,(u,v)=>{
   const a=tau*(u-.5),f=-cos(v*PI),r=profile(f);
   return [w0(f)*sin(a)*r,h*f,depth0(f)*cos(a)*r,bodyTint(a,f)]
 },0xffffff,1);
 smoothJoin(suit,I,J,true,true);
 // This panel follows the actual cheek curvature, with an independently
 // rounded perimeter. It never relies on two intersecting ellipsoids.
 const front=(x,y)=>shell(x,y)+.031+.058*Math.exp(-7.4*(x*x+(y+.082)**2))+.009*fade(.63,0,abs(y));
 const fw=width*(owl?.918:.833),fh=h*(owl?.792:.708),cy=owl?-.068:-.115;
 const maskI=144,maskJ=27;
 const mask=patch(body,maskI,maskJ,(u,v)=>{
   const a=u*tau,co=cos(a),si=sin(a),q=1-(1-v)**1.45;
   const bridge=owl?-.181*Math.exp(-9*si*si):kitten?.027*Math.exp(-6*si*si):.013*cos(si*5);
   const x=fw*(1-.006*co)*si*q,y=cy+fh*co*q+max(0,co)**3*q*bridge;
   const z=front(x,y)-.052*fade(.958,1,q)**2;
   const seam=fade(.913,1,q);
   const creamTint=rgb(0xfff5df,0xffd3ad,.36*fade(.1,-.7,y)+seam*.55);
   return [x,y,z,creamTint]
 },0xffffff,0);
 smoothJoin(mask,maskI,maskJ);
 // Offset artwork along the true local normal of the head. Everything from
 // blush to the sleeping lids is curved around it, not a camera-facing card.
 function on(p,x,y,fn=front,offset=0){
   const g=group(p,'',x,y,fn(x,y)+offset),e=.001;
   const nz=vec(fn(x-e,y)-fn(x+e,y),fn(x,y-e)-fn(x,y+e),2*e).normalize();
   g.quaternion.setFromUnitVectors(vec(0,0,1),nz);
   return g
 }
 function inkLine(p,xy,r,c,fn=front,raise=.005){
   const pts=xy.map(([x,y])=>[x,y,fn(x,y)+raise]);
   sweep(p,pts,u=>r*(.75+.25*sin(PI*u)),c,0,Math.max(10,pts.length*3),9);
   for(const [x,y,z] of [pts[0],pts.at(-1)])oval(p,x,y,z,.75*r,.75*r,.75*r,c,0,8)
 }
 function applique(p,x,y,a,b,c,fn=front,slope=0,accent=0){
   const n=36,j=6,cs=cos(slope),sn=sin(slope);
   const shape=patch(p,n,j,(u,v)=>{
     const t=tau*u,l=a*v*cos(t),h=b*v*sin(t);
     const X=x+cs*l-sn*h,Y=y+cs*h+sn*l;
     const tint=accent?rgb(c,accent,fade(.36,1,v)):c;
     return [X,Y,fn(X,Y)+.004+.009*(1-v*v),tint]
   },0xffffff,0,true);
   smoothJoin(shape,n,j)
 }
 const pupils=group(body,'Eyes'),closed=group(body,'Closed');
 const joy=group(body,'Joy'),mouth=group(body,'Mouth'),smile=group(body,'Grin');
 const append=[],ears=[],wings=[];
 for(const i of [-1,1]){
   const side=i<0?'L':'R',x=i*(owl?.333:drake?.365:.323),y=owl?.141:drake?.073:.07;
   const foot=group(pet,'Foot'+side,(owl?.374:.389)*i,.139,.177);
   const pad=group(foot);pad.rotation.y=i*.22;
   const pawColor=owl?0xffb634:kitten?cream:rgb(tint,shadeSkin,.53);
   oval(pad,0,.039,0,.246,.192,.312,pawColor,1,32);
   for(let j=-1;j<=1;j++){
     const tip=owl?.095:.096;
     oval(pad,j*.11,-.019,.18-.025*abs(j),tip*1.064,tip*.997,tip*1.38,pawColor,1,14)
   }
   shade(root,.389*i,.265,.167,.952,.921,.47,0x4f2b4d);
   const fin=group(body,'Arm'+side,i*width*.904,-.081,.039);
   append.push({i,fin,foot});
   if(owl){
     const wing=group(fin,'',i*.067,-.143,.058);wing.rotation.z=i*.29;
     oval(wing,0,-.035,0,.203,.356,.241,stripe,1,26);
     for(let q=0;q<3;q++){
       const feather=oval(wing,i*(.034+.071*q),-.214+.087*q,.134,.087,.201,.108,rgb(tint,light,q*.37),1,18);
       feather.rotation.z=i*.176
     }
     for(let q=0;q<2;q++)oval(wing,i*(.041+q*.078),.042+.035*q,.227,.034,.054,.018,cream,0,12)
   }else{
     const paw=group(fin,'',.135*i,-.146,.173);
     paw.rotation.set(-.49,i*.35,i*.43,'ZYX');
     oval(paw,0,0,0,.184,.29,.183,tint,1,27);
     if(!sprout){
       const mitten=kitten?cream:rgb(tint,cream,.48);
       oval(paw,0,-.161,.009,.17,.172,.164,mitten,1,24);
       for(let q=-1;q<=1;q++)oval(paw,.073*q,-.234+.023*abs(q),.072,.066,.091,.073,mitten,0,12);
       if(kitten||bunny){
         const pawpad=group(paw,'',0,-.308,.001);pawpad.rotation.x=1.37;
         oval(pawpad,0,0,.022,.06,.046,.012,0xe68888,0,14)
       }
     }
   }
   const ear=group(body,'Ear'+side,(bunny?.333:owl?.568:.538)*i,bunny?.581:.497,-.018);
   ears.push([i,ear]);
   if(bunny||kitten||owl){
     // Outer cup and inset enamel follow the same tapered, gently folded ear.
     const len=bunny?1.207:kitten?.671:.577,W=bunny?.229:kitten?.343:.284,D=bunny?.151:.246;
     const taper=f=>bunny?1-.123*f:1-.532*f;
     const xy=(f,t)=>[taper(f)*W*profile(f)*t,len*(.315+.5*f)];
     const helix=f=>(bunny?.116:.078)*f*f+(bunny?i*.063:0)*f;
     const shellEar=patch(ear,48,27,(u,v)=>{
       const f=-cos(v*PI),a=tau*u,[X,Y]=xy(f,sin(a));
       const color=rgb(tint,light,.64*fade(-.29,.925,f));
       return [X+i*.035*f,Y,cos(a)*profile(f)*D*taper(f)+helix(f),color]
     },0xffffff,1);
     smoothJoin(shellEar,48,27,true,true);
     const inset=patch(ear,48,12,(u,v)=>{
       const a=u*tau,f=.139+v*cos(a)*(bunny?.713:.558);
       const X=v*sin(a)*W*(bunny?.557:.51)*taper(f);
       const dep=sqrt(max(0,1-f*f-(X/(W*taper(f)))**2))*D*taper(f);
       const tint=owl?stripe:rgb(0xf2838a,0xffc8b6,.127+.462*(1-v)+.25*fade(-.45,.82,f));
       return [X+i*.035*f,len*(.315+.5*f),dep+helix(f)+.009+.004*sin(v*PI),tint]
     },0xffffff,0);
     smoothJoin(inset,48,12)
   }else if(drake){
     sweep(ear,[[0,0,0],[.026*i,.177,0],[.051*i,.357,-.05],[.078*i,.542,-.139]],
        u=>.152*pow(max(0,1-u*u),.63)*(1+.05*cos(26*u)),u=>rgb(0xffac32,0xffed9e,.93*u),1,36,22);
     oval(ear,.173*i,-.072,0,.245,.103,.141,shadeSkin,1,24).rotation.z=.44*i;
     const wing=group(body,'Wing'+side,.647*i,.069,-.32);wings.push([i,wing]);
     const pts=[[0,-.134,0],[.19,.26,-.06],[.61,.537,-.013]];
     const end=[[.61,.537],[.63,.092],[.469,-.18],[.24,-.325]];
     for(let j=0;j<3;j++){
       const [a,b]=end[j],[c,d]=end[j+1];
       patch(wing,12,12,(u,v)=>{
         const e=.064*sin(v*PI),x=(a*(1-v)+c*v-e)*u;
         return [x*i,(b*(1-v)+d*v-e)*u-.134*(1-u)+sin(u*PI)*.073,
           -.014*u-.08*sin(u*PI)*sin(v*PI),rgb(light,0xffefc5,.54*u)]
       },0xffffff,0);
       sweep(wing,pts.map(([x,y,z])=>[x*i,y,z]),u=>.051-.033*u,shadeSkin,1,17,9);
       pts[1]=[c*.55,d*.5-.011,-.02];pts[2]=[c,d,-.014]
     }
     sweep(wing,pts.map(([x,y,z])=>[x*i,y,z]),u=>.033-.019*u,shadeSkin,1,17,9)
   }
   const rs=owl?.151:bunny?.099:.111;
   const eye=on(pupils,x,y,front,-.005),eh=rs*(owl?1.155:1.244),ew=rs,ed=.061;
   const irisTint=owl?0x9552cd:kitten?0xb96727:drake?0x237472:sprout?0x087e89:0x9f5685;
   const iris=patch(eye,48,24,(u,v)=>{
     const a=u*tau,f=-cos(v*PI),r=profile(f),X=r*sin(a),Z=r*cos(a);
     const sheen=.84*fade(.48,.74,-f)*fade(.992,.823,-f)*fade(.26,.663,Z);
     const shade=rgb(0x1a1028,0x4a2949,fade(.54,1,-f));
     return [ew*X,eh*f,ed*Z,rgb(shade,irisTint,sheen)]
   },0xffffff,1);
   smoothJoin(iris,48,24,true,true);
   function catchlight(a,b,w,sz,c){
     const z=ed*sqrt(max(0,1-a*a-b*b));
     const l=oval(eye,ew*a,eh*b,z+.001,w*ew,sz*eh,.008,c,2,16);
     l.quaternion.setFromUnitVectors(vec(0,0,1),vec(ed*a/ew,ed*b/eh,z/ed).normalize())
   }
   catchlight(-.293,.387,.29,.247,0xfffcec);
   catchlight(.306,-.329,.123,.101,0xf4f7ff);
   catchlight(.452,.197,.081,.067,0xffefda);
   const lidPts=Array.from({length:8},(_,j)=>{
     const q=j/7-.5;return [x+q*rs*1.99,y+rs*(1.242*q*q-.226)]
   });
   inkLine(closed,lidPts,.019,ink);
   inkLine(smile,lidPts.map(([u,v])=>[u,y-1.42*(v-y)]),.022,ink);
   if(sprout||bunny){
     inkLine(body,[[x*.89,y+.216],[x,y+.228],[x*1.12,y+.227]],.013,stripe);
   }
   const bx=width*(owl?.587:.549)*i,by=owl?-.092:-.106;
   applique(body,bx,by,.139,.076,0xfa7f89,front,-i*.063,0xffb8a8);
   for(let q=-1;q<=1;q++){
     const X=bx+.049*q;
     inkLine(body,[[X-.009,by-.016],[X+.003,by+.016]],.006,0xffdfbd,front,.017)
   }
   if(kitten){
     for(let q=0;q<2;q++){
       const y0=-.071-.093*q;
       const X=.625+.017*q;
       sweep(body,[[X*i,y0,front(X,y0)+.001],[.771*i,y0+.021-.058*q,.576],[.95*i,y0+.063-.146*q,.507]],
        u=>.014*(1-.683*u),0x80412c,0,18,8)
     }
   }
   if(!owl){
     const m=drake?-.104:-.059;
     inkLine(mouth,[[0,m],[.032*i,m-.031],[.071*i,m-.044],[.114*i,m-.027],[.147*i,m+.003]],.0149,ink);
   }
 }
 if(owl){
   const beak=on(body,0,-.011);
   oval(beak,0,-.026,.019,.094,.117,.103,0xff9028,1,25);
   oval(beak,0,-.011,.043,.096,.072,.095,0xffb433,1,22);
   for(let j=0;j<2;j++)for(let q=-1;q<=1;q++){
     const x=.172*q+.038*j,y=-.321-.155*j+.024*abs(q);
     inkLine(body,[[x-.052,y],[x,y-.035],[x+.052,y]],.017,rgb(tint,stripe,.55))
   }
   for(let i of [-1,1]){
     star(on(body,i*.244,.649,shell,.003),0,0,0,.053,0xffcf7f,4);
     for(let j=0;j<3;j++){
       const x=i*(.162+.106*j),y=.603-.042*j;
       const b=on(body,x,y,shell,-.001);
       oval(b,0,0,0,.022,.022,.01,cream,0,10)
     }
   }
 }
 if(kitten||bunny){
   const nose=on(body,0,-.037,front,.012);
   oval(nose,0,0,0,.054,.037,.027,kitten?0x6d3545:0xdf7689,1,20);
   oval(nose,-.012,.013,.022,.016,.006,.005,0xffcfcb,0,9)
 }
 const happy=on(joy,0,owl?-.158:drake?-.156:-.137);
 oval(happy,0,0,0,.106,.092,.027,0x702744,0,26);
 oval(happy,0,-.044,.02,.069,.038,.011,0xff8b83,0,18);
 if(drake)for(const i of [-1,1]){
   applique(body,.075*i,-.021,.023,.029,shadeSkin,front,-.37*i);
   for(let q=0;q<3;q++)applique(body,i*(.189+.073*q),.451-.009*q,.028,.039,cream,shell,.25*i)
 }
 if(kitten){
   for(let i=-1;i<=1;i++){
     const x=i*.159,y=.629-.051*abs(i);
     applique(body,x,y,.053,.108-.019*abs(i),stripe,shell,i*-.145)
   }
 }
 const tail=group(body,'Tail',.294,-.213,-.457);
 if(kitten){
   const path=[[0,0,0],[.337,-.064,-.16],[.739,.043,-.248],[.936,.297,-.216],[.91,.566,-.131],[.753,.695,-.105]];
   const r=u=>(.113+.033*sin(PI*u)+.024*u)*sqrt(max(0,1-(max(0,u-.899)/.101)**2));
   sweep(tail,path,r,(u,a)=>{
     const m=u+.008*sin(3*a),strip=fade(.047,.031,abs(m-.408))+fade(.049,.029,abs(m-.626));
     return rgb(rgb(tint,stripe,strip*.77),cream,fade(.77,.781,m))
   },1,85,24)
 }else if(drake){
   const path=[[0,0,0],[.317,-.177,-.286],[.682,-.117,-.345],[.854,.143,-.32],[.844,.31,-.312]];
   sweep(tail,path,u=>.2-.134*u,u=>rgb(shadeSkin,tint,u),1,39,24);
   for(let j=0;j<3;j++)oval(tail,.298+.19*j,-.044+.016*j,-.29,.068,.105,.073,gold,1,16).rotation.z=-.67;
   star(tail,.845,.31,-.31,.173,0xffc552)
 }else if(bunny){
   oval(tail,-.305,-.096,-.291,.25,.244,.249,cream,0,28);
   for(let j=0;j<7;j++){
     const a=tau*j/7;
     oval(tail,-.305+.146*sin(a),-.096+.146*cos(a),-.378,.115,.118,.118,cream,0,14)
   }
 }else if(owl){
   for(let j=-1;j<=1;j++)oval(tail,-.294+.115*j,-.329,-.151,.127,.096,.322,stripe,1,18).rotation.y=-j*.264
 }
 const tuft=group(body,'Tuft',0,h-.052,0);
 if(sprout){
   sweep(tuft,[[0,0,0],[-.037,.176,0],[.005,.285,0]],.041,0x42975b,0,17,12);
   for(const i of [-1,1]){
     const a=-i*(i===1?.946:1.178);
     const blade=leaf(tuft,0,.236,0,i===1?.525:.465,.171,i===1?0x35ad5d:0x8dd138,a,.095);
     oval(blade,.049,.305,.079,.042,.051,.038,0xa7e5a0,1,17);
     oval(blade,.035,.323,.113,.011,.012,.007,0xfaffda,2,10)
   }
 }else if(drake){
   for(let j=0;j<7;j++){
     const a=.023+.405*j;
     const p=group(body,'',0,(h-.038)*cos(a),-(depth-.044)*sin(a));
     p.rotation.x=-a;
     oval(p,0,.041,0,.104,.159,.141,gold,1,19)
   }
 }
 // Four unlockable outfits are fitted to the current body's proportions.
 if(hat===1){
   const y0=-.446;
   const scarf=group(body,'Scarf');
   function wrap(a,y){
     const f=y/h,r=profile(f);
     return [(w0(f)*r+.056)*sin(a),y,(depth0(f)*r+.054+.054*max(0,cos(a))**4)*cos(a)]
   }
   const wool=patch(scarf,104,18,(u,v)=>{
     const a=u*tau,b=v*tau,y=y0+.105*sin(b)+.032*sin(a);
     const [x,_,z]=wrap(a,y);
     return [x+.061*cos(b)*sin(a),y,z+.061*cos(b)*cos(a),rgb(0xdf2f4b,0xfe6a4b,.31+.186*sin(2*b))]
   },0xffffff,0);
   smoothJoin(wool,104,18);smoothJoin(wool,104,18,false);
   for(let i of [-1,1]){
     const p=group(scarf,'',.316,-.46,.685);p.rotation.z=i>0?.467:-.182;
     oval(p,0,-.126,.011,.096,.238,.054,i>0?0xe92f3f:0xc51c48,0,21);
     for(let j=-1;j<=1;j++)oval(p,.05*j,-.345,.014,.021,.055,.026,0xffdd98,0,11)
   }
   oval(scarf,.309,-.432,.733,.143,.124,.092,0xff5345,1,23);
   star(scarf,.304,-.42,.829,.07,0xffde6e);
 }
 if(hat===2){
   const wreath=group(body,'Wreath');
   const band=[];
   for(let j=-4;j<=4;j++){
     const x=.153*j,y=h*(.791-.017*j*j);band.push([x,y,shell(x,y)+.054]);
     if(abs(j)%2===0){
       const p=on(wreath,x,y,shell,.031);p.rotation.z+=.34*j;
       flower(p,0,0,0,.145-.007*abs(j),abs(j)===2?0xff8eab:0xfffbee)
     }else leaf(wreath,x,y,shell(x,y)+.046,.178,.084,0x7ac765,j>0?-.45:.45)
   }
   sweep(wreath,band,.036,0x7cb45f,0,34,9)
 }
 if(hat===3){
   const p=on(body,.464,.451,shell,.011);
   star(p,0,0,0,.201,0xffba31).rotation.z=-.28;
   star(p,0,0,.078,.121,0xffe881).rotation.z=-.28;
   star(on(body,.211,.564,shell,.014),0,0,0,.055,cream,4)
 }
 if(hat===4){
   const cap=group(body,'Captain',0,h-.068,.157);
   cap.rotation.x=.21;cap.rotation.z=-.106;
   cyl(cap,0,.065,0,.479,.421,.245,0x284371,1,64,.027);
   oval(cap,0,.182,0,.499,.099,.48,0xfff7dd,0,44);
   ring(cap,0,.006,0,.445,.025,gold,3,64);
   oval(cap,0,-.057,.267,.461,.042,.401,0x1e305c,1,38);
   star(cap,0,.091,.456,.081,gold)
 }
 const fx=group(root,'Delight'),hearts=[];
 if(!volume) {
   fx.userData.skipShadow=true;
   for(let i=0;i<6;i++){
     const p=group(fx,'Wish'+i);
     star(p,0,0,0,.085+(.01*i),i%2?gold:0xff86aa,4);hearts.push(p)
   }
   for(const i of [-1,1])for(let j=0;j<3;j++){
     const b=group(root,'Air'+i+j,i*(1.31+(.11*j)),1.15+.52*j,-.68);
     star(b,0,0,0,j%2?.115:.063,0xffedbd,4);
     b.userData.skipShadow=true
   }
 }
 const berry=group(root,'Snack');
 const pulp=patch(berry,34,21,(u,v)=>{
   const a=tau*u,f=-cos(v*PI),r=.177*profile(f)*(1+.148*f+.058*cos(5*a));
   return [r*sin(a),.172*f-.054*fade(.82,1,f)**2+.029*fade(-.8,-1,f),r*cos(a),rgb(0xdd2337,0xff7944,.5+.5*f)]
 },0xffffff,1);
 smoothJoin(pulp,34,21,true,true);
 sweep(berry,[[0,.13,0],[0,.19,.01],[.032,.254,0]],.014,0x833e21,0,10,9);
 leaf(berry,.01,.193,.005,.156,.061,0x60bc51,-1.19,.11);
 oval(berry,-.057,.091,.129,.026,.043,.014,0xffd097,1,14).rotation.z=-.62;
 const sleep=group(root,'Dream');
 for(let j=0;j<2;j++){
   const x=.84+j*.137,y=1.79+j*.268,z=.32;
   for(const [a,b] of [[[0,0],[.16,0]],[[.16,0],[0,-.172]],[[0,-.172],[.16,-.172]]])
     stick(sleep,[x+a[0],y+a[1],z],[x+b[0],y+b[1],z],.024,.024,0xfff2d7,0,7)
 }
 let delight=-100,bite=-100,attention=0;
 return {
   fps:25,buddy:pet,
   softShadow:{target:[0,1.13,0],span:2.02},
   sync(st,prev){
     if(st.event&&st.event!==prev.event){delight=view.time;if(st.eventKind===1)bite=delight}
   },
   tap(x=.5){if(!s.asleep){delight=view.time;attention=clamp((x-.5)*1.32,-.44,.44)}},
   draw(t) {
     uniforms.uT.value=t;
     const rest=!!s.asleep,el=t-delight,eat=t-bite,excited=!rest&&el>=0&&el<2.38;
     const feeding=!rest&&eat>=0&&eat<1.26;
     const tg=excited?1-el/2.38:0,pre=tg*fade(0,.132,el);
     const hop=feeding?0:abs(sin(max(0,el-.132)*(bunny?7.2:6.24)))*pre;
     const stretch=sin(t*(rest?1.63:2.37+.098*species));
     const squash=excited&&!feeding?.071*(1-fade(.036,.23,el)):0;
     const tilt=feeding?.16*abs(sin(eat*5.33)):0;
     pet.position.y=.254+hop*(drake?.34:bunny?.351:owl?.18:.271);
     body.position.y=.933+.023*stretch-(rest?.104:0)-squash+.039*hop;
     const narrow=1+.281*squash-.024*hop;
     body.scale.set(narrow,(rest?.866:1)+.021*stretch-squash+.052*hop,narrow);
     const look=rest?.034:.146*sin(.96*t)+.051*sin(1.83*t)+pre*(feeding?.21:attention);
     body.rotation.set(tilt+(rest?.118:.019*sin(t*2.17)),look,
       (rest?.127:sin(t*1.23)*.041)+pre*.182*sin(el*8.54));
     for(const {i,fin,foot} of append){
       const wave=pre*(1.02+.416*sin(el*9.+i*.35));
       fin.rotation.z=i*(rest?-.497:feeding?-.58:.105+sin(t*2.3+i*.37)*.112+wave+(owl?.11*sin(4.1*t):0));
       fin.rotation.y=i*(feeding?-.93:rest?-.28:0);
       foot.rotation.x=.34*hop
     }
     for(const [i,ear] of ears){
       const twitch=pow(max(0,cos(t*1.71+i*1.92)),18)*sin(t*18+i);
       ear.rotation.z=-i*((bunny?.211:owl?.349:.279)+sin(2.73*t+i*.48)*.055+hop*.329+(rest&&bunny?.461:.094*twitch));
       ear.rotation.x=rest?-.32:.035*sin(3.25*t+i*.68)
     }
     for(const [i,w] of wings){
       w.rotation.y=i*((rest?.78:.242)+(.183+.734*pre)*sin(t*4.78+el*1.56));
       w.rotation.z=i*(rest?-.7:.121*sin(t*3.18)+pre*.218)
     }
     const phase=t%4.93;
     const smileNow=excited&&((!feeding&&el>.16&&el<.765)||(el>.867&&el<1.324));
     const blink=rest||phase<.134||phase>4.906;
     pupils.visible=!blink&&!smileNow;closed.visible=blink&&!smileNow;smile.visible=smileNow;
     mouth.visible=!excited;joy.visible=excited;
     joy.scale.y=feeding?.824+.294*abs(sin(13.*eat)):1;
     tuft.rotation.z=sin(2.8*t)*.121+pre*sin(12.*el)*.426-(rest?.34:0);
     tail.rotation.z=sin((kitten?3.17:2.68)*t)*(rest?.073:.187+.389*pre);
     tail.rotation.y=.152*sin(t*2.26);
     fx.visible=excited;sleep.visible=rest;
     sleep.position.y=.043*sin(2.91*t);
     for(let i=0;i<hearts.length;i++){
       const q=(el*.75+i*.162)%1,a=.89+i*2.4,r=1.02+.49*q;
       const p=hearts[i];p.position.set(r*sin(a),1.14+q*1.49,.44+.3*cos(a));p.rotation.z=q*2;p.scale.setScalar(max(.001,tg*1.2*sin(PI*q)))
     }
     berry.visible=feeding&&eat<1.06;
     if(berry.visible){
       const v=fade(0,.91,eat),scale=bodyScale;
       berry.position.set(.929*(1-v)+look*scale*v,.347+(.73*scale-.054)*v+.206*sin(v*PI),.948-.08*v);
       berry.scale.setScalar(max(.01,1-fade(.68,1.06,eat)));berry.rotation.z=3.78*(1-v)
     }

     const distance=(bunny?5.52:5.29)+.21*abs(sin(view.yaw))+.36*abs(view.pitch)+pre*(bunny?.475:.248);
     uniforms.aspect.value=view.aspect;
     orbit([0,(bunny?1.248:1.151)+.099*pre,0],distance/min(1,view.aspect*1.09)/view.zoom,view.yaw+.115,.132+view.pitch*.78,36)
   }
 }
};
