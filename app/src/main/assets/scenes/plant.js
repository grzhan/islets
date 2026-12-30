// A hand-plaited money tree for the panel, and a windswept flowering
// bonsai in the volumetric window. Both grow from the same moss garden.
scenes[109]=scenes[113]=function(k){
 const {T,root,scene,volume,state:s,view,rnd,PI,tau,cos,sin,abs,max,min,clamp,pow,sqrt,vec,color,rgb,
   group,material,mesh,oval,box,cyl,turn,sweep,ring,stick,arc,patch,smoothJoin,rock,lights,dir,backdrop,shade,orbit}=k;
 const pot=s.pot||0,season=s.season||0;
 const jade=[0x067263,0xf7e5c5,0xb02425,0x143e76][pot],gold=0xe8ac46,silk=0xc51622;
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 // Local samples leave the layout deterministic when the tessellation
 // of bark, soil or an individual leaf changes.
 const sq=x=>x*x,fract=t=>t-Math.floor(t),gap=t=>abs(fract(t+.5)-.5);
 const speck=(x,y)=>fract(73461.436*sin(71.713*x-83.6*y));
 function field(x,y,period){
   const X=Math.floor(x),Y=Math.floor(y);
   const m=period?(X%period+period)%period:X,n=period?(m+1)%period:X+1;
   const a=fade(0,1,x-X),b=fade(0,1,y-Y);
   return (speck(m,Y)*(1-a)+speck(n,Y)*a)*(1-b)+(speck(m,Y+1)*(1-a)+speck(n,Y+1)*a)*b
 }
 function crack(u,a,phase,stripes){
   const x=a*stripes/tau+.326*sin(a*5.0+6*u+phase)+.184*cos(a*7-18*u);
   const z=22*u+phase;
   const bend=.31*field(x,z,stripes)+.149*field(2*x,3.1*z,stripes*2);
   const d=x+bend;
   const trench=fade(.127,.017,gap(d));
   const scale=field(d,z*.403,stripes);
   const notch=fade(.042,.007,gap(z*.363+.165*sin(a*13+3*u)+.413*scale));
   const shear=gap(2*d+.547*field(d*2,z*1.567,stripes*2));
   return {ridge:cos(tau*(d+.227)),trench,scale,notch,shear}
 }
 const y0=volume?.474:.852,rim=volume?1.296:.765;
 const drift=[],wings=[],winter=volume&&season===3;
 let bird,head,tail,beak,nectar;
 const lids=[],mantle=[];
 const garden=group(root,'Garden'),base=group(garden,'Planter'),foliage=[],coins=[],drops=[],shoots=[],stemsOfBuds=[];
 const u={uT:{value:0},aspect:{value:2}};
 const point=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const dip=(v,p=.7)=>pow(max(0,sin(PI*clamp(v))),p);
 lights(volume?.932:.821,0xfff9e9,0xae8c95);
 dir(0xffe299,1.39,-3,2,-2);
 scene.background=color(volume?0xc6cebf:0xffedc8);
 if(!volume){
   backdrop(`
     void main(){
       vec2 p=(vUv-.5)*vec2(aspect,1.);
       float t=uT*.083;
       vec3 wall=mix(vec3(1.,.903,.692),vec3(.263,.616,.648),smoothstep(-.22,.59,p.y));
       float star=length(p+vec2(min(.616,aspect*.348),-.214));
       wall+=vec3(.471,.214,.091)*exp(-3.74*star);
       wall=mix(wall,vec3(1.,.987,.817),1.-smoothstep(.074,.079,star));
       for(int i=0;i<5;i++){
         float j=float(i),x=p.x*1.7+2.123*j;
         float h=.036-.066*j+.105*sin(4.7*x+j)+.067*cos(x*7.66+j*3.)+.018*sin(x*19.+j)+.009*cos(39.*x);
         vec3 ink=mix(vec3(.226,.486,.494),vec3(.743,.738,.589),.79-.142*j);
         wall=mix(wall,ink,(.629+.066*j)*(1.-smoothstep(h-.018,h+.014,p.y)));
         wall+=vec3(.084,.068,.037)*exp(-12.7*abs(h-p.y))*(1.-sin(6.*x+t)*.5);
       }
       gl_FragColor=vec4(wall*(1.-.16*smoothstep(.56,1.16,length(p))),1.);
     }
   `,u);
   const table=group(root,'Stand');
   // Carved rosewood saucer, bronze wire and dark polished elm boards.
   turn(table,0,0,0,[[0,-.15],[1.114,-.15],[1.176,-.118],[1.17,-.064],[1.23,-.059],[1.304,-.03],
     [1.309,.012],[1.293,.037],[1.261,.041],[1.236,.031],[1.208,.018],[0,.017]],0x6d3924,1,112);
   for(const [r,h] of [[1.274,-.032],[1.286,.036],[1.109,.019],[.935,.018]])
     ring(table,0,h,0,r,.008,0xd79544,3,102,5);
   cyl(table,0,.018,0,1.099,1.091,.009,0x914d29,9,87);
   box(table,0,-.318,0,21,.23,11,0x3b1713);
   for(let i=-5;i<6;i++){
     box(table,0,-.193,.893*i,21,.085,.89,i%2?0x99572f:0x91532b,9,.013)
   }
   const frame=group(root,'Screen');
   frame.userData.skipShadow=true;
   for(const side of [-1,1]){
     const p=group(frame,'',0,0,-3.37);
     const poles=[4.091,4.222,4.573,4.924,5.28,5.369,5.782,6.214,6.652,6.86];
     for(const [i,l] of poles.entries()){
       box(p,side*l,2.77,0,i===0||i===5?.139:.053,7.11,.141,i%5?0x673624:0x472222,9,.01)
     }
     for(let i=0;i<6;i++){
       const y=.213+.914*i;
       for(let j=0;j<3;j++){
         const g=group(p,'',side*(4.753+1.124*j),y+.18,-.025);
         box(g,0,0,0,1.164,.063,.156,0x723924,9,.008);
         for(const d of [-1,1]){
           box(g,.175*d,.525,0,.454,.036,.095,0x7c452b,9,.004).rotation.z=d*.7854;
           box(g,.175*d,.218,0,.454,.036,.095,0x7c452b,9,.004).rotation.z=-d*.7854
         }
       }
     }
     // Incense-stone piles on either side of the sill.
     if(side===1)for(let i=0;i<5;i++){
       const o=rock(table,3.18-.029*i,-.051+i*.169,.262,.506-i*.073,.129-i*.007,.341-i*.023,
         (x,y,z,f)=>rgb(0x53433d,0xefd7a4,.214+.063*sin(8*x+3*z)+.317*(i%2)+.16*y),1);
       o.rotation.y=i*.997
     }
   }
   k.shade(root,0,.027,.01,2.69,2.37,.52);
   k.shade(root,0,-.142,.12,5.1,3.62,.42)
 }
 // Curved porcelain with a dark foot and a pool of glaze along the lip.
 const clay=volume?[0x224453,0x424056,0x2b5961,0x23365e][season]:jade;
 function ceramic(profile){
   const n=volume?157:104;
   const bowl=patch(base,n,profile.length-1,(u,v,i,j)=>{
     const [r,y,tone]=profile[j],a=tau*u;
     const t=.047*cos(24*a+.36*sin(4*a))+.021*sin(9*a+1.46*y);
     const c=color(clay).clone().multiplyScalar(tone+t);
     if(j>profile.length-5)c.lerp(color(0xe1d6b8),.102);
     return [...point(a,r,y),c]
   },0xffffff,1);
   smoothJoin(bowl,n,profile.length-1);
   if(volume){
     k.etch(bowl,6,(u,v,x,y)=>{
       const a=field(u*82,v*23,82),b=field(u*43,v*16,43);
       const spots=speck(x,y);
       const clay=.088*(a-.5)+.179*(b-.5)+.097*(spots-.5);
       const fleck=.381*fade(.972,1,spots);
       return 1+clay+fleck-.198*fade(.692,.842,a)
     });
     // Three layers of slip-painted hills and a fine line of gilt follow
     // the profile rather than a cylindrical decal. Four medallions frame
     // the repeating views, each with a different ridge and moon.
     const shell=y=>{
       let i=6;
       while(i<11&&profile[i][1]<y)i++;
       const [r,b]=profile[i-1],[R,h]=profile[i];
       return r+(R-r)*(y-b)/(h-b)
     };
     for(let panel=0;panel<4;panel++){
       const start=panel*PI*.5+.093,w=PI*.5-.186;
       const coast=(a,y,d=0)=>point(a,shell(y)+d,y);
       const settle=(t,h)=>.228+h*dip(t,.691);
       for(let row=0;row<3;row++){
         const ridge=u=>{
           const q=u*14+row*4.61+panel*1.367;
           const h=.111-row*.034+.032*sin(q)+.013*cos(3.83*q)+.008*sin(6.91*q)+.014*cos(q*1.67+.391*panel);
           return settle(u,max(.007,h))
         };
         const tint=rgb(clay,[0x75989a,0xba7564,0x69a6a5,0x7b96bf][season],[.746,.471,.136][row]);
         const face=patch(base,94,6,(u,v)=>{
           const y=.222+(ridge(u)-.222)*v;
           const c=tint.clone().multiplyScalar(.78+.217*v+.117*cos(32*u+panel));
           return [...coast(start+w*u,y,.006+.006*row),c]
         },0xffffff,1);
         k.etch(face,2,(u,v,x,y)=>.986+.166*(speck(x,y)-.5)+.136*cos(71*u)*v);
         patch(base,94,2,(u,v)=>{
           const y=ridge(u)+.0042*dip(u,.401)*(2*v-1);
           const c=rgb(0xb97533,0xfcd881,.493+.284*cos(12*u+row));
           return [...coast(start+w*u,y,.009+.006*row),c]
         },0xffffff,3)
       }
       const a=start+w*(panel%2?.674:.279);
       const sky=group(base,'',...coast(a,.376,.012));
       sky.rotation.y=a;
       const disk=group(sky);disk.rotation.x=.437;
       cyl(disk,0,0,0,.036,.036,.005,0xffcd75,3,27).rotation.x=PI*.5;
       ring(disk,0,0,.003,.043,.002,0xffd882,3,32).rotation.x=0;
       for(let j=0;j<4;j++){
         const u=(panel%2?.279:.583)+j*.062;
         const a=start+w*u,y=.379+.019*sin(3*j+1.2*panel);
         for(const d of [-1,1])patch(base,8,2,(u,v)=>{
           const t=a+d*.019*u,h=y+.009*sin(u*2.18)+.004*dip(u)*(v-.5);
           return coast(t,h,.008)
         },gold,3,d<0)
       }
     }
   }
 }
 if(volume){
   ceramic([[0,.109,.5],[1.036,.109,.45],[1.083,.114,.54],[1.12,.129,.578],[1.135,.16,.81],[1.135,.187,.76],
     [1.17,.203,.81],[1.223,.235,.886],[1.278,.284,.916],[1.331,.348,.939],[1.363,.418,1.11],
     [1.368,.456,1.24],[1.392,.471,1.1],[1.401,.498,1.1],[1.389,.519,1.25],[1.363,.528,1.21],
     [1.324,.529,1.04],[1.296,.517,.77],[1.284,.497,.616],[1.257,.366,.49]]);
   for(const [y,r,w] of [[.171,1.131,.012],[.214,1.188,.011],[.433,1.367,.009],[.462,1.384,.008],[.505,1.398,.015]])
      ring(base,0,y,0,r,w,gold,3,91);
   for(let i=0;i<4;i++){
     const a=tau*i/4+.717;
     const foot=group(base,'',...point(a,.881,0));
     turn(foot,0,0,0,[[0,0],[.143,0],[.178,.011],[.178,.044],[.141,.081],[.197,.119],[0,.156]],clay,1,26);
     ring(foot,0,.033,0,.176,.009,gold,3,22);
     const medallion=group(base);medallion.rotation.y=i*PI*.5;
     const med=group(medallion,'',0,.325,1.315);med.rotation.x=.703;
     ring(med,0,0,.004,.089,.009,gold,3,28).rotation.x=0;
     oval(med,0,0,0,.081,.081,.019,0x593120,1,16);
     for(let p=0;p<5;p++){
       const a=tau*p/5;
       oval(med,.033*sin(a),.033*cos(a),.013,.017,.033,.011,0xd69640,3,10).rotation.z=-a
     }
   }
 }else{
   ceramic([[0,.038,.412],[.488,.038,.51],[.592,.041,.731],[.622,.058,.796],[.629,.096,.971],
     [.614,.137,.823],[.657,.157,.701],[.718,.184,.754],[.773,.224,.811],[.826,.298,.931],
     [.857,.39,1.018],[.87,.482,1.091],[.858,.567,1.085],[.832,.669,.939],[.803,.732,.832],
     [.802,.768,.98],[.904,.826,1.032],[.927,.868,1.22],[.931,.904,1.16],[.928,.921,.965],
     [.91,.95,1.098],[.891,.96,1.329],[.84,.961,1.264],[.801,.952,1.203],[.785,.931,.994],
     [.781,.895,.754],[.776,.836,.591],[.739,.712,.506]]);
   for(const [y,r,w] of [[.075,.626,.013],[.128,.62,.012],[.204,.751,.023],[.263,.803,.009],[.681,.827,.008],
     [.764,.813,.018],[.815,.887,.016],[.914,.929,.012],[.95,.91,.014],[.955,.81,.012]]){
     ring(base,0,y,0,r,w,gold,3,91)
   }
   // Embossed gold lotus flowers follow the pot profile, even at the seams.
   const line=(x,y,d=0)=>point(x,.87-1.064*(y-.48)**2+d,y);
   for(let j=0;j<8;j++){
     const a=j*PI/4;
     for(let i=-2;i<=2;i++){
       const tilt=i*.54,l=i===0?.282:abs(i)===1?.269:.222;
       patch(base,14,6,(u,v)=>{
         const w=.055*dip(u,.756),b=tilt+.21*sin(PI*u)*i;
         const off=w*(2*v-1),x=l*u*sin(tilt)+off*cos(b);
         const y=.331+l*u*cos(tilt)-off*sin(b);
         const edge=abs(2*v-1);
         const c=rgb(i===0?0xe99727:0xb9651d,0xffeda4,.144+.746*u-.211*edge);
         return [...line(a+x/.865,y,.004+.023*dip(u)*(1-edge*edge)),c]
       },0xffffff,3)
     }
     const vine=[];
     for(let i=-8;i<=8;i++)vine.push(line(a+i*.043,.322+.012*cos(.417*i)+.058*(i/8)**4,.013));
     sweep(base,vine,u=>.008+.004*dip(u),gold,3,24,6);
     const b=group(base);b.rotation.y=a+PI/8;
     oval(b,0,.461,.87,.027,.052,.014,0xffce68,3,11);
     oval(b,0,.576,.866,.014,.016,.013,0xffdd8a,3,10)
   }
 }
 // Moss, river stones and miniature ferns. The same displacement field
 // seats every root, rock and shoot at the local height of the soil.
 // A shallow oval pool follows a map in planter coordinates, so it
 // stays completely in the tray even at its two irregular coves.
 function inlet(a){
   return .984+.066*cos(3*a+.914)+.036*sin(5*a)+.022*cos(7*a)
 }
 function basin(x,z){
   const X=x-.549,Z=z-.701;
   const u=(X*.810-Z*.58643)/.472,v=(X*.58643+Z*.810)/.263;
   return Math.hypot(u,v)/inlet(Math.atan2(v,u))
 }
 function shore(a,r){
   const x=.472*r*cos(a)*inlet(a),z=.263*r*sin(a)*inlet(a);
   return [.549+.810*x+.58643*z,.701-.58643*x+.810*z]
 }
 const level=.503;
 function ground(x,z){
   const r=sqrt(x*x+z*z)/rim;
   const hill=volume?.111*pow(.5+.5*sin(4.7*x-1.39*z),1.77)*(.75+.25*cos(6.2*z)):.047;
   const mound=y0+(1-fade(.58,1,r))*(hill+.03+.021*sin(11.9*x+1.6*z)+.014*cos(15.76*z-7.4*x))-.024*fade(.921,1.04,r);
   if(!volume)return mound;
   const pool=basin(x,z);
   const soil=mound+(.037*(field(x*16,z*16)-.5)+.019*(field(x*36,z*36)-.5))*fade(1,.862,r);
   const rimHeight=max(soil,level+.038+.012*sin(27*x-14*z));
   const lip=soil+(rimHeight-soil)*fade(1.43,1.071,pool)*fade(1.,.979,r);
   return level-.068+fade(.856,1.082,pool)*(lip-level+.068)
 }
 const nu=volume?181:96,nv=volume?64:32;
 const top=patch(base,nu,nv,(u,v)=>{
   const a=tau*u,r=rim*v*1.039,x=r*sin(a),z=r*cos(a);
   const y=ground(x,z),q=sin(7.3*x+1.43*cos(9.*z))*.42+.281*cos(4.*x-7.4*z)+.298*(volume?field(12*x,12*z):rnd());
   const moss=rgb(volume?0x254125:0x254924,volume?0x95ab3a:0x9eac43,.33+1.8*(y-y0)+.373*q);
   const c=rgb(0x3b211a,moss,(1-fade(.897,1.02,v))*fade(-.61,.003,q));
   if(!volume){
     c.multiplyScalar(.729+.53*rnd());
     return [x,y+.006*rnd(),z,c]
   }
   const mottle=field(x*55,z*55);
   c.multiplyScalar(.762+.411*mottle);
   const pool=basin(x,z);
   if(pool<1.267)c.lerp(color(0x3f3928),.74*fade(1.239,1.029,pool));
   if(winter){
     const cover=fade(-.79,-.02,q+.14)*(1-.43*fade(.82,1,v))*fade(.93,1.11,pool);
     c.lerp(rgb(0x9dbfdd,0xeaf5ff,.564+.27*q+.09*mottle),cover);
     return [x,y+cover*(.037+.008*q),z,c]
   }
   const heat=season===1?.118:season===2?.057:0;
   c.lerp(color(0xba7037),heat*fade(-.5,.62,q));
   return [x,y+.005*mottle,z,c]
 },0xffffff,0,true);
 smoothJoin(top,nu,nv);
 if(volume)k.etch(top,4,(u,v)=>{
   const x=sin(tau*u)*v,z=cos(tau*u)*v;
   const f=field(143*x,143*z),g=field(92*x,92*z);
   return 1+(.428*(f-.5)+.387*(g-.5)+.412*(field(184*x,184*z)-.5))*(winter?.279:1)
 });

 cyl(base,0,y0-.066,0,rim*1.014,rim*.86,.071,0x372318,0,48);
 const wavelets=[];
 if(volume){
   // Surface normals are curved around the shallow edge. A cold blue
   // center picks up the warm reflected foliage along the bank.
   const pool=patch(base,104,29,(u,v)=>{
     const a=u*tau,[x,z]=shore(a,1.053*v);
     const h=sin(77*z+2*sin(13*x))*.0027+.0018*sin(66*x+54*z);
     const shoreTone=season===1?0xcc9f55:season===2?0xe3b49d:0x76bf85;
     const c=winter?rgb(0x4b89a3,0xe3f8ff,.34+.596*fade(.26,1,v)+.041*cos(9*a)*v):
       rgb(0x0b4155,0x148c92,.3+.53*v+.077*sin(17*x+14*z)).lerp(color(shoreTone),.597*fade(.659,1,v));
     c.lerp(color(0xcffbe5),.299*fade(.0028,.0045,h));
     return [x,level+h*(winter?.12:1),z,c]
   },0xffffff,6);
   smoothJoin(pool,104,29);
   k.etch(pool,3,(u,v)=>{
     const [x,z]=shore(tau*u,v*1.053);
     const ripples=cos(54*z+16*x+.716*cos(79*x))+.632*sin(72*z-13*x+1.177*sin(19*x));
     return 1+.061*ripples+.26*fade(1.329,1.624,ripples)
   });
   for(let i=0;i<67;i++){
     const a=i*2.3997,r=1.021+.114*speck(i,129),[x,z]=shore(a,r);
     const w=.018+.033*sq(speck(498,i));
     const p=rock(base,x,level+.014+(.014+.011*speck(i,63))*(r-1),z,w,w*.718,w*.791,
      (X,Y,Z)=>rgb(0x293235,winter?0xedfffa:0xc1b48d,clamp(.284+.163*sin(i*.731)+.426*Y+(winter?.26:0))));
     p.rotation.y=-a
   }
   if(winter){
     for(let i=0;i<6;i++){
       const a=i*2.392,[x,z]=shore(a,.961),[tx,tz]=shore(a-.115,.32+.43*speck(72,i));
       sweep(base,[[x,level+.002,z],[(x+tx)*.5+.021,level+.002,(z+tz)*.5],[tx,level+.002,tz]],
         u=>.0023-.002*u,0xd3ecff,1,7,4)
     }
     for(let i=0;i<46;i++){
       const a=i*2.3997,[x,z]=shore(a,.164+.628*speck(i,31));
       const w=.003+.007*speck(i,64);
       oval(base,x,level+.001,z,w,.0016,w*.843,0xc1e5f1,1,6)
     }
   }else{
     for(let i=0;i<2;i++){
       const p=group(garden,'PoolWave'+i,.538,level+.006,.761);
       for(let j=0;j<3;j++){
         const q=patch(p,17,2,(u,v)=>{
           const a=2.094*j+u*1.854,r=.141+.004*dip(u)*(v*2-1);
           return [r*sin(a),.0009*dip(u),r*cos(a),rgb(0x338b85,0xb6e4bd,dip(u,.86))]
         },0xffffff,1,true)
       }
       wavelets.push(p)
     }
   }
   if(!season){
     for(const [x,z,w,phase] of [[.764,.517,.124,.926],[.854,.67,.078,2.113],[.65,.47,.068,-.46],[.333,.911,.069,2.137]]){
       const pad=patch(base,35,10,(u,v)=>{
         const a=u*5.982+phase,r=w*v*(1+.041*cos(7*a));
         const line=pow(.5+.5*cos(tau*10*u),7);
         return [x+sin(a)*r,level+.009+.003*cos(5*a)*v+.013*v**4,z+cos(a)*r*.915,
           rgb(0x0c563f,0x93be56,.304+.29*v+.145*line+.072*sin(2*a))]
       },0xffffff,5,true)
     }
     const lily=group(base,'',.712,level+.033,.647);
     cyl(lily,0,-.018,0,.006,.005,.047,0x5d7f31,0,7);
     for(let i=0;i<18;i++){
       const a=i*2.39996,t=i/17;
       const petal=group(lily);petal.rotation.y=a;
       patch(petal,9,6,(u,v)=>{
         const x=(v*2-1)*(.033-.012*t)*dip(u,.711);
         const y=(.034+.049*t)*u+.073*u*x+.308*abs(x)+.013*sq(u);
         const z=(.097-.062*t)*u+.013*dip(u);
         return [x,y,z,rgb(0xfaba5b,0xfffbdf,.194+.684*u+.117*dip(v))]
       },0xffffff)
     }
     oval(lily,0,.037,0,.024,.031,.024,0xfb9b17,1,13)
   }
 }
 function reserved(x,z,size){
   return basin(x,z)<1.069+size*2.813||Math.hypot(x+.523,z-.815)<.127+size||
     Math.hypot(x+.872,z-.136)<.215+size
 }
 function pebble(x,z,r,b=1,t=.5){
   const brown=rnd()<.497,q=rnd()*tau;
   const c=brown?0x533128:0x34343a;
   return rock(base,x,ground(x,z)+.09*r,z,r,r*b,r*.777,(p,y,z,f)=>{
     const vein=.5+.5*sin(14*y+5.6*p+1.67*cos(q+z*4.2)+q);
     const salt=pow(vein,9.)*.16;
     const bright=.176+.154*sin(q+y*6.2)+salt+.251*t+.151*y;
     const stone=rgb(c,brown?0xb99265:0xaca690,bright);
     return winter?stone.lerp(rgb(0x9ab9d9,0xe4f3ff,y),fade(.53,.68,y+.044*cos(q+5*z))):stone
   },b>1.23?1:0)
 }
 for(let i=0;i<(volume?53:37);i++){
   const a=i*2.39+.191*rnd(),r=rim*(.521+.382*rnd());
   const x=r*sin(a),z=r*cos(a),l=.024+rnd()**2*(volume?.096:.047);
   if(volume&&reserved(x,z,l))continue;
   if(i%3===1)pebble(x,z,l,.422+.432*rnd(),rnd());
   else rock(base,x,ground(x,z)+l*.117,z,l*1.33,l*.51,l,(x,y,z,f)=>{
     const v=.47+.273*y+.19*sin(7.*x+3.1*y)+.126*sin(4.16*z);
     const grass=rgb(0x1c461c,0xacca4f,v);
     return winter?grass.lerp(rgb(0xb6d7ee,0xfffefa,.274+.754*y),fade(-.36,.322,y)):grass
   })
 }
 for(let i=0;i<(winter?21:volume?95:58);i++){
   const a=i*2.399,r=rim*(.53+.387*rnd());
   const x=r*sin(a),z=r*cos(a),h=ground(x,z)-.003;
   if(volume&&reserved(x,z,.048))continue;
   const l=(volume?.049:.033)+.067*rnd();
   for(let j=0;j<5;j++){
     const b=j*2.513+a,rise=.348+.9*rnd(),w=.007+.013*rnd();
     patch(base,4,2,(u,v)=>{
       const d=l*u*.668,off=w*dip(u)*(2*v-1);
       return [x+d*sin(b)+off*cos(b),h+u*l*(1.32-.467*u)*rise-.273*abs(off),z+d*cos(b)-off*sin(b),rgb(0x325420,0xdae268,u*.815)]
     },0xffffff)
   }
 }
 // A weathered limestone outcrop. The opening is carved all the way
 // through the crag, with matching fluting on the front and rear faces.
 function rockShade(x,y,z,n){
   const bed=18.6*y+4.2*x+2.61*z+.411*sin(29*x+3*z)+.217*cos(21*y-7*z);
   const strata=.05*cos(5.81*bed)+.18*fade(.157,.017,gap(bed))+.076*sin(x*53+y*36);
   const dapple=field(x*17+6*z,y*11-z*13);
   const stone=rgb(0x252130,0x9b978d,clamp(.254+.18*n+.167*dapple+strata));
   if(winter)stone.lerp(color(0xebf8ff),fade(.46,.765,n+.05*cos(19*z)+.072*sin(41*x+37*y)));
   else stone.lerp(color(0x869738),fade(.701,1.003,n*.661+.722*dapple)*.788);
   return stone
 }
 function flint(m,seed,step=3){
   return k.etch(m,step,(u,v,x,y)=>{
     const line=6.41*v+1.414*cos(tau*u+.57*seed)+.103*sin(6*tau*u+4*v)+.108*cos(41*v+u*6.28);
     const crack=.493*fade(.074,.016,gap(line));
     return 1.057+.117*cos(14.49*line+23*v)-crack+.297*(speck(x+seed,y)-.5)
   })
 }
 if(volume){
   const crag=group(base,'',-.872,ground(-.872,.136)-.059,.136);
   crag.rotation.y=-.239;
   const opening=patch(crag,86,33,(u,v)=>{
     const a=tau*u,b=tau*v;
     const bulge=.811+.125*cos(a*5+.737)+.083*sin(a*8+.723*cos(b))+.039*cos(a*12+3*b);
     const jag=.036*cos(7*a-3.71)+.019*cos(9*a+2.18*sin(b))+.027*sin(4*a-2*b);
     const r=.109+(1+cos(b))*.106*bulge;
     const X=r*cos(a)*.796+.049*sin(a*2+.178)+jag*.329;
     let y=.272+sin(a)*(r*1.143+jag*.931)+.044*cos(a*3);
     const z=sin(b)*(.117+.084*bulge)+.038*sin(3*a+4*b)+.022*cos(5*b+13*a);
     const x=X+.19*(y-.276);
     const up=sin(a)*cos(b);
     const c=rockShade(x,y,z,up);
     if(winter)y+=.031*fade(.362,.794,up);
     return [x,y,z,c]
   },0xffffff);
   smoothJoin(smoothJoin(opening,86,33),86,33,false);
   flint(opening,3,4);
   for(const [i,[x,y,z,w,h,d]] of [[-.038,.087,-.061,.227,.171,.145],
     [.161,.116,-.072,.093,.273,.119],[-.146,.131,-.037,.097,.232,.116],
     [.107,.47,-.041,.103,.174,.118],[-.004,.49,.027,.114,.093,.073],
     [-.122,.093,.134,.118,.164,.117],[.141,.079,.111,.121,.132,.134]].entries()){
     const m=rock(crag,x,y,z,w,h,d,(a,b,c)=>rockShade(x+w*a,y+h*b,z+d*c,b),2);
     flint(m,6+i)
   }
   for(const [i,[x,z,w,h]] of [[.871,-.463,.176,.224],[.671,-.629,.13,.351],[.721,-.217,.156,.113],
     [.963,.092,.102,.078],[-.973,.549,.102,.097],[-.525,-.819,.182,.093]].entries()){
     const y=ground(x,z);
     const stone=rock(base,x,y,z,w,h,.746*w,(a,b,c)=>rockShade(a*w+x,b*h+y,.798*w*c+z,b),1);
     flint(stone,12+i)
   }

   // Granite tōrō. The pierced lantern is open on all six sides and a
   // low six-ridge roof casts an eave over the paper screens.
   const x=-.523,z=.815,y=ground(x,z)-.026;
   const lamp=group(base,'',x,y,z);lamp.rotation.y=.246;lamp.scale.setScalar(.849);
   const granite=0x625956,rimStone=0x949282,coal=0x3e3a38;
   turn(lamp,0,0,0,[[0,0],[.131,0],[.141,.017],[.138,.063],[.11,.079],[.09,.096],[.078,.115],
     [.066,.174],[.071,.186],[.107,.212],[.117,.22],[.115,.234],[0,.239]],granite,0,12);
   for(const [r,high] of [[.141,.056],[.093,.097],[.076,.176],[.118,.229]])
     ring(lamp,0,high,0,r,.006,rimStone,0,28,6);
   cyl(lamp,0,.251,0,.142,.136,.031,rimStone,0,6,.003);
   cyl(lamp,0,.329,0,.089,.093,.132,0xffac3c,2,6);
   for(let i=0;i<6;i++){
     const a=tau*i/6;
     const p=group(lamp);p.rotation.y=a;
     cyl(p,0,.328,.109,.015,.017,.141,coal,0,7);
     const rail=group(p);rail.rotation.y=PI/6;
     box(rail,0,.326,.091,.095,.007,.009,coal,0,.002);
     box(rail,0,.331,.091,.007,.114,.008,coal,0,.002);
     for(const d of [-1,1])box(rail,0,.33+.047*d,.091,.096,.011,.012,granite,0,.002)
   }
   cyl(lamp,0,.404,0,.136,.138,.024,coal,0,6);
   for(let i=0;i<6;i++){
     const p=group(lamp);p.rotation.y=tau*i/6+PI/6;
     for(const snow of (winter?[false,true]:[false])){
       patch(p,15,10,(u,v)=>{
         const d=2*v-1,w=.107-.093*u;
         const x=w*d,z=1.732*w;
         const y=.407+.116*pow(u,1.79)+(.027-.023*u)*sq(d)+(snow?.022*sq(1-.73*u):0);
         const c=rgb(snow?0xa2c7dc:0x343638,snow?0xf8fbff:0x86877b,.423+.29*u+.198*abs(d));
         return [x,y,z,c]
       },0xffffff)
     }
     stick(p,[0,.403,.186],[0,.395,.151],.006,.008,rimStone,0,5);
     const edge=group(p);edge.rotation.y=PI/6;
     sweep(edge,[[0,.431,.211],[0,.436,.127],[0,.477,.072],[0,.529,.019]],.008,winter?0xddeefa:rimStone,0,11,6)
   }
   turn(lamp,0,0,0,[[0,.502],[.041,.506],[.041,.53],[.031,.542],[.034,.562],[.012,.596],[0,.613]],granite,0,16);
   if(winter)oval(lamp,0,.587,0,.032,.021,.033,0xf1fcff,0,14);
   k.aura(garden,x,y+.273,z,.18,0xffb43e,.262,.293,8,16);
   // Fern fronds and tiny fruiting moss catch light along the banks.
   // Keep the base of the lamp and the water open.
   for(let i=0;i<(winter?82:243);i++){
     const a=2.399963*i,r=.389+.827*sqrt(speck(i,221));
     const x=r*sin(a),z=r*cos(a),h=ground(x,z);
     if(reserved(x,z,.016))continue;
     const w=.013+.029*speck(183,i),n=4+i%5;
     const surface=group(base,'',x,h+(winter?.028:-.011),z);
     for(let j=0;j<n;j++){
       const az=a+2.36*j,h=w*(.597+.91*speck(j+21,44+i));
       const tip=rgb(0x357736,season===1?0xf9b734:0xb9d34b,.184+.737*speck(j,i));
       patch(surface,4,2,(u,v)=>{
         const q=.267*w*(v*2-1)*dip(u,.576),d=u*w*.727;
         const l=h*(sin(u*1.539)*1.123-.193*u)+.011*dip(v)*u;
         return [sin(az)*d+cos(az)*q,l,cos(az)*d-sin(az)*q,rgb(0x22371c,tip,.238+.712*u+.091*dip(v))]
       },0xffffff)
     }
     if(!winter&&i%19===0){
       for(let j=0;j<4;j++){
         const a=j*1.708,h=.041+.064*speck(i+3,j),tip=point(a,w*.91,h);
         stick(surface,point(a,w*.329,.002),tip,.0021,.0015,0x4f6b24,0,4);
         oval(surface,...tip,.005,.009,.005,0xe7bd64,0,6)
       }
     }
   }
   if(!winter){
     for(const [x,z,h,az] of [[-.846,.572,.197,-.734],[-.874,.474,.171,.401],
       [-.331,-.816,.161,2.873],[.696,-.182,.178,1.221],[.981,.201,.221,2.153],
       [.147,.792,.119,.173],[-.346,.766,.117,-.727]]){
       const p=group(base,'',x,ground(x,z)-.012,z);p.rotation.y=az;
       const tip=t=>[0,h*(1.64*t-.881*t*t),h*t];
       sweep(p,[tip(0),tip(.341),tip(.632),tip(1)],u=>.0037-.0026*u,0x92ab3e,0,11,5);
       for(let j=0;j<8;j++)for(const d of [-1,1]){
         const u=.054+.109*j+(d<0?.057:0),origin=tip(u),l=h*(.466-.287*u);
         patch(p,6,2,(s,v)=>{
           const w=.114*l*dip(s,.681)*(2*v-1);
           const lift=l*(.383*s+.139*dip(s))+.746*abs(w);
           const tone=rgb(0x34732f,0xc6cd48,.066+.46*u+.39*s);
           return [d*(l*s-w),origin[1]+lift,origin[2]+l*s*.466+w,tone]
         },0xffffff,0,d>0)
       }
     }
   }
   if(season===1){
     // Three copper caps under the root, each with a separate gill disk.
     for(const [x,z,r] of [[.312,.261,.054],[.213,.383,.076],[.348,.389,.047]]){
       const p=group(base,'',x,ground(x,z)-.016,z);
       p.rotation.z=.24*cos(x*42);
       const h=1.56*r;
       sweep(p,[[0,-.01,0],[r*.118,h*.59,0],[0,h,0]],u=>r*(.328-.167*u),0xe0c799,0,10,8);
       const dome=patch(p,28,11,(u,v)=>{
         const a=tau*u,w=r*sin(v*1.68)*(1+.021*cos(9*a));
         const tint=rgb(0xb34312,0xffb342,.132+.777*v+.043*cos(a*7+v*3));
         return [...point(a,w,h+.91*r*cos(v*1.68)),tint]
       },0xffffff,5,true);
       smoothJoin(dome,28,11);
       cyl(p,0,h-r*.101,0,r,r*.817,.221*r,0xedcb8e,0,25);
       for(let j=0;j<8;j++){
         const a=j*2.39;
         oval(p,...point(a,r*.651,h+.673*r),r*.069,r*.081,r*.068,0xffebbc,0,7)
       }
     }
   }
   // Small wildflowers growing in cracks in the moss.
   if(!winter)for(const [x,z] of [[-.372,1.001],[-.302,.978],[-.274,1.057],[.79,-.74],[.711,.138]]){
     const y=ground(x,z);
     const h=.073+.057*rnd();
     stick(base,[x,y,z],[x+.025,y+h,z],.005,.002,0x548931,0,5);
     for(let j=0;j<5;j++){
       const a=j*tau/5;
       oval(base,x+.025+.021*sin(a),y+h,z+.021*cos(a),.013,.008,.022,0xfff5cb,0,7).rotation.y=a
     }
     oval(base,x+.025,y+h+.006,z,.011,.009,.011,0xffcc32,1,7)
   }
 }

 // A fluted woody trunk. Long furrows follow the parallel-transport frame
 // around a bend instead of sliding across the bark in world coordinates.
 function wood(g,pts,start,end,grade=1,rootlet=false){
   const bole=volume&&start>.185,thick=start>.105,mid=start>.047;
   const q=bole?104:thick?(volume?54:32):mid?(volume?25:19):9;
   const n=bole?213:thick?(volume?72:48):mid?(volume?32:23):13;
   const seed=rnd()*tau;
   const groove=(u,a)=>.454*sin(7*a+3.1*u+seed+.748*sin(20*u+5*a))+
     .296*cos(13*a-8.8*u+seed)+.144*cos(21*a+6.14*u+seed)+.12*sin(3*a+7*u);
   const flake=(u,a)=>sin(22*a+3.71*sin(13*a+15*u)+.94*cos(106*u+4*a)+2.11*cos(6*a+19.3*u));
   const radius=(u,a)=>{
     const wobble=groove(u,a)+(bole?.122*flake(u,a):0);
     const r=start+(end-start)*pow(u,rootlet?.753:1.11);
     const knee=.113*sin(3*PI*u+seed)+.05*sin(8*PI*u+seed*2);
     const eroded=volume&&mid?crack(u,a,seed,bole?19:thick?13:9):null;
     const scars=eroded?.028*eroded.ridge-.056*eroded.trench+.075*(eroded.scale-.5):0;
     return r*(1+(volume?.143:.112)*wobble+.039*sin(a*4+seed)+.69*knee+.131*pow(1-u,4)+scars)
   };
   const trunk=sweep(g,pts,radius,(u,a)=>{
     const f=groove(u,a);
     const sun=.39+.41*f+.148*sin(4*a+seed+u*2.716)+.093*cos(57*u+6*a)+.094*u;
     const c=volume?rgb(0x2b1e1a,0x92634b,.122+sun*.76):rgb(0x41261a,0xba8851,sun*.941);
     if(volume){
       const furrow=flake(u,a);
       const weather=sin(53*u+3*a+1.173*cos(7*a-26*u));
       const lichen=.68*weather+.32*cos(9*a-.74*seed)+.149*cos(35*a-282*u);
       c.lerp(color(0x291715),(.139+.194*weather)*fade(.22,.774,furrow));
       c.lerp(color(0xaf8967),clamp(.113+.113*weather-.128*furrow));
       c.lerp(color(0x5a6934),fade(.752,1.,lichen)*(.47-.268*u));
       c.multiplyScalar(.912+.089*furrow+.067*sin(14*a+151*u))
     }
     if(volume&&rootlet)c.lerp(color(0x2c521e),clamp(.47*pow(.5+.5*sin(5*a+u*4),4)));
     return c.multiplyScalar(grade)
   },0,n,q,(u,a,r)=>{
     const oval=rootlet?.76:1;
     return [cos(a)*r*oval,sin(a)*r/oval]
   });
   if(volume&&mid){
     const stripes=bole?19:thick?13:9;
     const normals=trunk.geometry.attributes.normal;
     k.etch(trunk,bole?4:thick?4:3,(u,v,x,y)=>{
       const X=u*n,Y=v*q,a=tau*v;
       const f=crack(u,a,seed,stripes);
       const veil=field(v*55,u*71+seed,55),flake=field(v*139,u*174+seed,139);
       const edge=fade(.093,.013,f.shear);
       const lift=.161*f.ridge-.613*f.trench-.269*edge+.341*(f.scale-.5);
       const broken=-.293*f.notch*fade(.75,.13,f.scale)*fade(.06,.317,f.shear);
       const d=.316*(veil-.5)+.303*(flake-.5)+.291*(speck(x,y)-.5);
       const frost=winter?fade(.414,.801,normals.getY(Math.round(X)*(q+1)+Math.round(Y))):0;
       return .994+(1-.913*frost)*(lift+broken+d)
     })
   }
   if(winter){
     // Accumulate only on upward-facing bark. Let the snow round
     // over its edges in the same transported frame as the wood.
     const {position:p,normal:d,color:c}=trunk.geometry.attributes;
     const white=color(0xedf7ff),blue=color(0x93aecc),f=new T.Color();
     for(let i=0;i<p.count;i++){
       const x=p.getX(i),y=p.getY(i),z=p.getZ(i);
       const crust=d.getY(i)+.081*cos(15*x+19*z+7*y)+.059*sin(36*z+21*x);
       const cover=fade(.516,.749,crust);
       if(cover===0)continue;
       const t=Math.floor(i/(q+1))/n;
       const h=.05*pow(cover,.821)*(.8+.21*sin(y*18+3.7*x))*min(1,(start*(1-t)+end*t)/.049);
       p.setXYZ(i,x+d.getX(i)*h*.344,y+h,z+d.getZ(i)*h*.344);
       f.fromBufferAttribute(c,i).lerp(rgb(blue,white,.071+.965*cover),fade(.015,.43,cover));
       c.setXYZ(i,f.r,f.g,f.b)
     }
     trunk.geometry.computeVertexNormals();
     smoothJoin(trunk,n,q,false)
   }
   if(thick){
     const pos=trunk.geometry.attributes.position;
     for(let j=0;j<(bole?163:volume?38:23);j++){
       const begin=Math.floor(rnd()*(n-8)),len=min(n-begin,5+Math.floor(rnd()*n*(bole?.192:.446)));
       const phase=Math.floor(rnd()*q),w=.134+.365*rnd(),p=vec(),b=vec(),d=vec();
       patch(g,len,2,(u,v,i)=>{
         const a=phase+(.36+.35*sin(7*u+j*.74))*u+(2*v-1)*dip(u)*w+(bole?.13*cos(27*u+j):0)+q;
         const offset=(i+begin)*(q+1),idx=Math.floor(a)%q;
         const h=a-Math.floor(a);
         p.fromBufferAttribute(pos,offset+idx).lerp(b.fromBufferAttribute(pos,offset+idx+1),h);
         d.fromBufferAttribute(trunk.geometry.attributes.normal,offset+idx);
         p.addScaledVector(d,(bole?.0014:.0006)+.0013*dip(u));
         const c=rgb(volume?0x281c1a:0x452215,volume?0xb49a6b:0xba8047,.16+.52*v*v);
         if(winter)c.lerp(color(0xcde4f6),fade(.339,.624,d.y));
         return [p.x,p.y,p.z,c]
       },0xffffff,0,true)
     }
   }
   return trunk
 }
 // Seven leaflets fan out at the very end of a shared petiole. A pressed
 // midrib, two angled halves and curled tips give them a glossy broken edge.
 function whorl(x,y,z,span,angle,i,newBud=false){
   const p=group(garden,(newBud?'Sprig':'Crown')+i,x,y,z);
   if(newBud)shoots.push(p);else foliage.push(p);
   const count=newBud?5:i%4===1?7:5;
   const gradient=clamp(.181+(y-2.401)*.391+.128*rnd());
   const hue=newBud?.833:gradient;
   for(let j=0;j<count;j++){
     const t=j-(count-1)*.5,a=angle+t*(count===7?.728:1.008)+.137*(rnd()-.5);
     const l=span*(.731+.198*rnd())*(1.103-.136*abs(t));
     const w=l*(.154+.053*rnd()),turn=(rnd()-.5)*.898;
     const tip=(newBud?-.21:.12)+.292*rnd()+.083*cos(a);
     const blade=group(p);
     blade.rotation.set(-.257+.469*rnd()+(newBud?-.386:0),a,(rnd()-.5)*.78,'YXZ');
     const tint=clamp(hue+.33*(rnd()-.441));
     const lo=rgb(0x073e24,0x38741d,tint),hi=rgb(0x127348,newBud?0xd8ec65:0x77bc45,tint);
     // Points run along the leaf, u base to tip. Leave a narrow petiolule.
     const surface=(u,v)=>{
       const t=2*v-1;
       const width=(.017+.983*dip(pow(clamp((u-.032)/.968),1.154),.934))*(1+.019*sin(u*16+.124*i))*w;
       const curve=sin(PI*u)*.216*l-u*u*l*tip-.112*l*pow(u,6);
       const fold=.419*(1-abs(t))+.093*(1-t*t);
       const edge=t*t*(.126*sin(6.7*u+i)-.123)+t*turn*sin(u*4.6+j);
       const x=width*t+.086*l*u*u*sin(a+1.);
       return [x,curve+(fold+edge)*width,u*l]
     };
     patch(blade,19,8,(u,v)=>{
       const edge=abs(v*2-1),gloss=.043*sin(21*u+2*v+j);
       const sun=.19+.622*u+.261*(1-edge)+gloss+.048*cos(v*6.2);
       const c=rgb(lo,hi,sun).multiplyScalar(.844+.174*sin(PI*u)+.069*cos(8*v+u+angle));
       return [...surface(u,v),c]
     },0xffffff,7);
     patch(blade,17,2,(u,v)=>{
       const b=.5+.024*(2*v-1)*(1-.751*u),[x,y,z]=surface(u*.966,b);
       return [x,y+.0027,z,rgb(hi,0xffefa2,.21+.227*(1-u))]
     },0xffffff,0)
   }
 }
 // Cash with an actual square opening, beaded rim and four stamped marks.
 function cash(p,y,r){
   const coin=group(p,'',0,y,0);coin.scale.setScalar(r);
   const outer=(a,r)=>[r*cos(a),r*sin(a)],inner=a=>.304/max(abs(cos(a)),abs(sin(a)));
   for(const side of [-1,1]){
     patch(coin,40,2,(u,v)=>{
       const a=u*tau,r=inner(a)+(1-inner(a))*v;
       const c=rgb(0xab5f13,0xf3bb48,.462+.246*cos(2*a+v)+.171*sin(3.15*v));
       return [...outer(a,r),.092*side,c]
     },0xffffff,3,side>0);
     ring(coin,0,0,.086*side,.93,.072,0xffdc78,3,34,6).rotation.x=0;
     for(let i=0;i<4;i++){
       const g=group(coin);g.rotation.z=i*PI*.5;
       box(g,0,.334,.079*side,.71,.049,.089,0xffd168,3,0);
       box(g,0,.627,.095*side,.211,.192,.059,0xb26716,3,0).rotation.z=.786;
       box(g,0,.627,.117*side,.101,.099,.046,0xffda79,3,0).rotation.z=.786
     }
   }
   for(const i of [0,1]){
     const rim=patch(coin,40,1,(u,v)=>{
       const a=u*tau;return [...outer(a,i?inner(a):1),.185*(v-.5)]
     },0xcf801b,3,!!i);
     smoothJoin(rim,40,1)
   }
 }
 function pendant(point,i,length){
   const p=group(garden,'Charm'+i,...point);coins.push(p);
   const r=.083+.036*rnd();
   const q=length+r;
   const cord=0xcc141c;
   sweep(p,[[0,0,0],[-.013,-length*.526,0],[0,-length,.003]],.009,cord,0,13,7);
   for(const [i,d] of [.024,.041,.022].entries())
     oval(p,0,-length+.099-i*.044,0,d,d,d,i===1?0xe33520:gold,i===1?1:3,13);
   cash(p,-q,r);
   oval(p,0,-q-r-.034,0,.037,.049,.037,0x96102a,1,13);
   cyl(p,0,-q-r-.076,0,.035,.038,.035,0xffb42d,3,16);
   const strand=.122+.059*rnd();
   for(let j=0;j<9;j++){
     const a=j*tau/9,dx=.03*sin(a),dz=.03*cos(a),y=-q-r-.077;
     sweep(p,[[dx*.6,y,dz*.6],[dx,y-.034,dz],[dx*2+.024,y-strand+.026*rnd(),dz*1.517]],
       u=>.014*(1-.24*u),j%3?0xdb1721:0x93101a,0,5,5)
   }
 }
 function tie(){
   const y=1.789,band=group(base,'',0,y,0);
   for(let i=0;i<5;i++){
     const b=ring(band,0,(i-2)*.031,0,.267,.023,i===2?0xf19618:silk,i===2?3:1,42,8);
     b.scale.x=1.09;b.scale.y=.902;b.rotation.z=i*.013-.026
   }
   // Folded red silk ribbon with two fine metallic threads in each selvedge.
   function ribbon(points,w,turns,tail){
     const path=new T.CatmullRomCurve3(points.map(x=>vec(...x)));
     const normal=vec(),p=vec(),axis=vec(),an=vec(0,0,1);
     const wrap=(u,v)=>{
       p.copy(path.getPointAt(u));axis.copy(path.getTangentAt(u));
       normal.crossVectors(axis,an).normalize();
       const twist=turns*sin(u*PI);
       normal.applyAxisAngle(axis,twist);
       const fold=w*(.56+.56*dip(u,.579))*(2*v-1);
       p.addScaledVector(normal,fold);
       p.z+=.009*cos(v*PI*2);
       if(tail)p.y+=.059*pow(u,9)*(1-abs(2*v-1));
       return p.toArray()
     };
     patch(band,24,8,(u,v)=>[...wrap(u,v),rgb(0x8e0815,0xf42124,.423+.179*cos(v*5.3)+.342*sin(7*u))],0xffffff,1);
     for(const b of [.073,.927]){
       patch(band,24,1,(u,v)=>{
         const q=wrap(u,b+.046*(v-.5));q[2]+=.003;return q
       },gold,3)
     }
   }
   for(const d of [-1,1]){
     ribbon([[0,0,.291],[.212*d,.151,.24],[.389*d,.166,.207],[.422*d,.058,.216],
       [.328*d,-.048,.239],[.146*d,-.011,.321],[0,0,.321]],.062,.919*d,false);
     ribbon([[0,0,.262],[.132*d,-.128,.303],[.23*d,-.316,.195],[.311*d,-.474,.266],
       [.369*d,-.494+.061*d,.329]],.079,1.159*d,true)
   }
   oval(band,0,0,.337,.108,.101,.056,silk,1,22);
   const g=group(band,'',0,0,.413);g.rotation.z=.78;
   box(g,0,0,0,.127,.127,.044,gold,3,.021,3);
   box(g,0,0,.012,.087,.087,.036,0xd72d15,1,.013,2);
   oval(g,0,0,.034,.032,.032,.018,0xffdb70,3,16)
 }
 function pachira(){
   // A three-strand plait, woven over and under rather than three helices.
   const plait=(n,t)=>{
     const a=n*tau/3+t*5.78-.19,b=.21*t;
     const flare=1+.589*pow(1-t,6)+.621*pow(t,6);
     const x=.202*sin(a),z=.143*sin(2*a);
     return [(x*cos(b)-z*sin(b))*flare,.83+t*1.692,(x*sin(b)+z*cos(b))*flare]
   };
   const stems=[];
   for(let n=0;n<3;n++){
     const pts=Array.from({length:25},(_,i)=>plait(n,i/24));
     stems.push(pts);
     wood(base,pts,.152,.067,.854+.138*n);
     const [x,y,z]=pts[1];
     const a=Math.atan2(x,z);
     for(let j=-1;j<2;j++){
       const q=a+j*.491,r=.49+.213*rnd();
       const end=point(q,r,0);
       end[1]=ground(end[0],end[2])-.031;
       wood(base,[pts[3],[x+.069*sin(q),1.041,z+.069*cos(q)],point(q,r*.797,.957),end],.089,.017,.858,true)
     }
   }
   tie();
   const ornaments=[];
   for(let i=0;i<28;i++){
     const tier=i<10?0:i<19?1:i<25?2:3;
     const a=i*2.399963+.374+tier*1.617+.14*rnd();
     const d=[1.064,.992,.692,.299][tier]*(.742+.281*rnd()),h=2.571+tier*.399+.11*sin(3.61*a)+.144*rnd();
     const point=[d*sin(a),h,d*cos(a)];
     const y=.179*cos(a*3.59);
     let dist=Infinity,stem;
     for(const ps of stems){
       const p=ps[17+Math.floor(1.71*tier+y*6)];
       const separation=(p[0]-point[0])**2+(p[2]-point[2])**2;
       if(separation<dist){stem=p;dist=separation}
     }
     const branch=[[...stem],[.506*point[0]+.351*stem[0],h*.453+.542*stem[1],.481*point[2]+.389*stem[2]],
       [.831*point[0],h-.118,.848*point[2]],point];
     sweep(base,branch,u=>(.044-.033*u)*(1+.19*cos(5*u)),(u,v)=>rgb(0x6d421e,0x689639,.271+.7*u+.071*sin(4*v)),0,15,10);
     whorl(...point,(.747+.156*rnd())*(tier===3?.777:1),a,i);
     if(!tier&&abs(point[0])>.346&&i!==8)ornaments.push(point)
   }
   ornaments.forEach((p,i)=>pendant(p,i,[.366,.645,.592,.433,.346,.339][i]||.437));
   for(let i=0;i<4;i++){
     const a=i*1.571+.71,p=point(a,.572,3.475+.074*cos(i*2.44));
     sweep(base,[stems[(i+1)%3][22],point(a,.418,3.127),p],u=>.032-.02*u,0x417225,0,13,7);
     whorl(...p,.645,a,28+i)
   }
   for(let i=0;i<6;i++){
     const a=i*2.39,d=.314+.221*rnd();
     const point=[d*sin(a),3.627+.079*sin(i),d*cos(a)];
     const sprout=group(garden,'Petiole'+i);
     stemsOfBuds.push(sprout);
     sweep(sprout,[stems[i%3][23],[point[0]*.687,3.221,point[2]*.686],point],u=>.026-.019*u,0x477836,0,13,6);
     whorl(...point,.68,a,i,true)
   }
 }
 // The bonsai has a permanent skeleton and eight moving branch pads.
 // Warm-spring buds, summer citrus and deeply lobed autumn leaves use
 // different geometry, with an open silhouette between each canopy tier.
 function bonsai(){
   const maple=season===1,sakura=season===2;
   const trace=[
     [-.197,.446,-.069],[-.074,.702,.046],[.121,.827,.084],[.244,1.037,.01],
     [.148,1.231,-.032],[-.212,1.438,-.111],[-.341,1.63,-.042],[-.316,1.823,.048],
     [-.142,2.033,.023],[.181,2.198,-.11],[.268,2.409,-.141],[.119,2.581,-.043],
     [.078,2.684,.097],[.11,2.805,.111]
   ];
   wood(base,trace,.246,.029,.929);
   for(let j=0;j<10;j++){
     const a=j*2.399,r=.547+.323*rnd();
     const root=point(a,r,0);root[0]-=.073;
     root[1]=ground(root[0],root[2])-.027;
     const b=point(a-.209,.219,.707+.06*rnd());
     b[0]-=.104;b[2]+=.022;
     const c=point(a+.149,.492,.58+.014*sin(a*5));
     c[0]-=.041;c[1]=ground(c[0],c[2])+.043;
     wood(base,[j%3?trace[1]:trace[2],b,c,root],.094+.008*rnd(),.013,.93+.13*rnd(),true);
     if(j%3!==0){
       const other=point(a+.521,r*.816,0);other[0]-=.047;
       other[1]=ground(other[0],other[2])-.017;
       wood(base,[b,c,other],.037,.009,.831,true)
     }
   }
   // A weathered natural scar winding up the outside of the bend.
   const scar=sweep(base,[[-.274,.629,.118],[-.144,.791,.221],[.075,.889,.272],
     [.182,1.059,.231],[.092,1.248,.143],[-.117,1.357,.093],[-.308,1.452,.022]],
     (u,a)=>.001+.049*dip(u,.78)*(.776+.175*cos(3*a+7*u)+.126*sin(8*a-24*u)),(u,a)=>{
       const line=.401+.181*cos(3*a+10*u)+.126*cos(7*a+11*u)+.139*cos(27*u);
       return rgb(0x422318,0xc9a471,line)
     },0,81,27,(u,a,r)=>[cos(a)*r,sin(a)*r*.493]);
   k.etch(scar,4,(u,v,x,y)=>{
     const line=9*v+.263*cos(9*u+v*12.56)+.137*sin(28*u+v*6.28);
     return .881+.163*cos(6.283*line)-.333*fade(.113,.01,gap(line))+.183*speck(x,y)
   });
   // Pruned ends and the rolled bark around the old cuts.
   function cut(start,end,r){
     const d=vec(...end).sub(vec(...start)),l=d.length();
     const p=group(base,'',...start);
     p.quaternion.setFromUnitVectors(vec(0,1,0),d.normalize());
     cyl(p,0,(l-.119*r)*.5,0,r,r*1.416,l-.119*r,0x4e2e21,0,29,.008);
     const collar=patch(p,32,9,(u,v)=>{
       const a=tau*u,b=tau*v;
       const k=.88+.108*cos(a*4)+.032*sin(a*9),outer=.867+.237*cos(b)*k;
       return [...point(a,r*outer,l+.214*r*k*sin(b)),rgb(0x352121,0x926047,.38+.137*cos(7*a)+.23*sin(b))]
     },0xffffff);
     smoothJoin(smoothJoin(collar,32,9),32,9,false);
     const disc=patch(p,32,10,(u,v)=>{
       const a=tau*u;
       return [...point(a,r*v*.778,l+r*(.068*v+.023)),rgb(0x85573d,0xe5b470,.324+.326*v+.184*cos(31*v+.361*cos(a)))]
     },0xffffff,0,true);
     smoothJoin(disc,32,10);
     k.etch(disc,5,(u,v)=>{
       const split=gap(u*3+.106*cos(v*6.4));
       return 1.096-.358*fade(.159,.041,gap(5.1*v+.144*cos(2*tau*u)+.106*cos(3*tau*u+7*v)))-
         .456*fade(.028,.011,split)*fade(.29,.89,v)
     })

   }
   cut(trace[3],[.426,1.119,.157],.061);
   cut(trace[6],[-.409,1.69,.157],.054);
   cut(trace[9],[.26,2.238,.079],.041);
   cut(trace[1],[-.27,.871,-.196],.057);

   const spread=[
     [3,[.571,1.199,.049],[.896,1.175,.217],[1.238,1.361,.32],.531],
     [5,[-.523,1.399,-.123],[-.866,1.58,-.056],[-1.249,1.741,.016],.617],
     [6,[-.298,1.792,-.462],[-.118,1.759,-.856],[.078,1.906,-1.083],.62],
     [7,[.156,1.986,.221],[.668,1.976,.286],[.961,2.168,.134],.661],
     [7,[-.449,1.889,.395],[-.439,1.898,.637],[-.583,2.022,.892],.461],
     [10,[.388,2.489,-.438],[.636,2.427,-.548],[.757,2.571,-.74],.396],
     [10,[-.172,2.438,-.174],[-.533,2.393,-.122],[-.839,2.539,.003],.477],
     [11,trace[12],trace[13],[.093,2.891,.135],.612]
   ];
   function blossom(g,x,y,z,a,size,tilt,full){
     const p=group(g,'',x,y,z);
     p.rotation.set(tilt,a,rnd()*tau,'YXZ');
     p.scale.setScalar(size);
     const pink=rgb(0xff9fb5,0xffede6,.153+.838*rnd());
     const open=.496+.417*full;
     const tone=rgb(0xa91548,pink,.118);
     // The split outer rim and a faint fan of veins distinguish spring
     // blossom from the rounded, nested corollas of midwinter.
     for(let i=0;i<5;i++){
       const petal=group(p);petal.rotation.z=i*tau/5+.032*sin(3*a+i);
       const tilt=.107+.277*rnd(),offset=.037*i;
       const pet=patch(petal,9,8,(u,v)=>{
         const t=v*2-1;
         const w=(.029+.457*dip(pow(u*.937,1.318),.596))*(.815+.274*u);
         const notch=.148*pow(u,7)*sq(1-abs(t));
         const x=w*t*open,y=u*(1.047-notch-.076*t*t)*open;
         const crease=.142*cos(5*t+u*.812)*.14*u;
         const z=(.262-.141*full)*u+(.091+.411*tilt)*u*u+.119*t*t*u+.128*x+crease+.231*offset;
         const c=rgb(tone,pink,fade(.076,.767,u)+.046*cos(11*v));
         c.lerp(color(0xfff4e8),.123*abs(t)*u+.187*pow(u,7));
         return [x,y,z,c]
       },0xffffff,0,true);
       k.etch(pet,2,(u,v)=>{
         const vein=gap(5*v+.234*Math.cos(4*u+3*v));
         return 1+.045*cos(9*u+v)-.243*fade(.154,.041,vein)*dip(u,.7)
       })
     }
     // The stamens have a little pointed anther rather than a painted
     // yellow centre. Keep all tiny filaments in one double-sided batch.
     for(let i=0;i<11;i++){
       const a=i*2.399,reach=.21+.041*sin(i*2+tilt),h=.217+.113*cos(5*i+full);
       patch(p,4,1,(u,v)=>{
         const r=(.264+.736*u*u)*reach,w=(v-.5)*([.039,.034,.032,.078,.017][Math.round(u*4)]);
         const z=.061+u*h+.064*u*u;
         return [r*sin(a)+w*cos(a),r*cos(a)-w*sin(a),z,u>.61?0xf6aa1e:0xffe9a6]
       },0xffffff,2)
     }
     const core=mesh(p,new T.SphereGeometry(1,7,4),0xd73861,0,0,0,.077);
     core.scale.set(.123,.123,.086)
   }

   function citrus(g,x,y,z,r){
     const p=group(g,'',x,y,z);
     p.rotation.z=.136*sin(19*x+3*z);
     const body=patch(p,36,21,(u,v)=>{
       const a=tau*u,cap=cos(PI*v),cheek=dip(v,.873);
       const l=cheek*r*(.994+.013*cos(9*a+v*4.51));
       const t=.091+.716*v+.071*sin(9*a+v)+.083*sin(5*a-6.81*v);
       const h=-.531-.92*cap+Math.sign(cap)*.146*pow(abs(cap),11);
       const c=rgb(0xb33808,0xffac10,t);
       c.lerp(color(0xffce33),.187*cheek);
       return [l*sin(a),r*h,l*cos(a),c]
     },0xffffff,5);
     smoothJoin(body,36,21,true,true);
     k.etch(body,3,(u,v,x,y)=>{
       const spot=speck(x,y);
       return 1+.173*(spot-.493)-.276*fade(.893,1.,spot)+.095*fade(.831,1.,speck(x+1,y))
     });
     const cap=group(p,'',0,r*.265,0);
     for(let j=0;j<6;j++){
       const leaf=group(cap);leaf.rotation.y=tau*j/6;
       patch(leaf,5,3,(u,v)=>[r*.094*(2*v-1)*dip(u),r*(.121*dip(u)+.011*v-.027*u),r*.352*u,
         rgb(0x293e10,0x669528,.134+.477*u+.362*dip(v))],0xffffff)
     }
     stick(p,[0,0,0],[0,.391*r,0],.005,.004,0x4e6d1f,0,6);
     const leaf=oval(p,.012,r*.362,.003,.022,.006,.052,0x316219,0,11);
     leaf.rotation.y=1.38;leaf.rotation.x=.217
   }

   function leaf(g,a,l,w,light,pitch,twist){
     const p=group(g);p.rotation.set(pitch,a,twist,'YXZ');
     const mult=.796+.302*rnd(),salt=speck(19*l+sin(3*a),twist+pitch);
     if(maple){
       // Seven radial lobes share a raised palm. The first radial row
       // is free of cuts so all sinuses terminate at a real vein fork.
       const hue=clamp(.269*light+.764*rnd());
       const tint=rgb(0x8e071b,0xee3007,hue);
       tint.lerp(color(0xffbc22),fade(.687,.937,hue));
       const lobes=7;
       const blade=patch(p,lobes*8,4,(u,v,i,j)=>{
         const id=min(lobes-1,Math.floor(i/8)),step=i-id*8,b=abs(3-id);
         const angle=(u-.5)*4.664+.027*sin(9*u+salt*tau);
         const wav=.972+.042*sin(11.2*id+salt*7);
         const reach=[.127,.338,.542,.629,1,.637,.533,.345,.127][step]*(1-.147*b);
         const radius=l*(.114*v+.847*v*reach)*wav;
         const X=.926*radius*sin(angle),Z=radius*cos(angle);
         const ridge=fade(.175,.0,abs(step-4)/8);
         const tilt=(salt-.5)*.253*X*v+.069*X*sin(3*angle);
         const y=radius*(.206*(1-v)+.021*ridge+.037*sin(u*17+salt))-.087*radius*v*v+tilt*.726;
         const c=rgb(0x710f1d,tint,.391+.527*v+.12*ridge).multiplyScalar(mult);
         c.lerp(color(0xffbc4c),.053*ridge+.204*(step===4&&j===4));
         return [X,y,Z+l*(.107*v+.103),c]
       },0xffffff,0,true);
       k.etch(blade,2,(u,v)=>{
         const arc=gap(u*7+.5),branch=gap(v*3.011+arc*1.373-.056*sin(9*u));
         return .934+.394*fade(.083,.0,arc)+.201*fade(.122,.014,branch)-.201*fade(.237,.474,arc)
       });
       stick(p,[0,0,.001],[0,0,l*.116],l*.017,l*.011,0x9d2816,0,4)
     }else{
       const hue=clamp(.592*light+.451*rnd());
       const tint=sakura?rgb(0x4e351d,0x8a823c,hue):rgb(0x074338,0x68ad34,hue);
       const m=patch(p,10,6,(u,v)=>{
         const d=2*v-1,spine=1-abs(d);
         const stem=u<.101;
         const bent=clamp((u-.1)/.9);
         const q=stem?l*.013:max(.0001,w*dip(pow(bent,.877),.834)*(.894+.103*cos(6.41*u)));
         const blade=dip(u,.781);
         const c=rgb(tint,sakura?0xc98952:0xaed450,.249*u+.219*spine**4).multiplyScalar(mult);
         if(stem)c.lerp(color(0x97ad47),.423);
         const x=d*q+.043*l*sin(PI*bent)*(salt-.5);
         const Y=l*(.151*blade-.183*u*u+.098*(salt-.5)*u)+q*(.234-.378*abs(d));
         return [x,Y+d*q*sin(4.62*bent)*.253,l*u,c]
       },0xffffff,5);
       k.etch(m,sakura?2:3,(u,v,x,y)=>{
         const d=abs(2*v-1),vessel=gap(5.37*u-.664*d+.034*sin(11*d+u));
         const edge=.156*fade(.806,1,d),vein=.291*fade(.214,.036,vessel)+.402*fade(.109,0,d);
         return .936+vein+.063*speck(3*x,y)+edge
       })
     }
   }

   // Double plum blossoms sit close to bare, angular branchlets. The
   // two corollas cup the stamens at different depths. Buds face up.
   function mei(parent,at,az,angle,r,open){
     const p=group(parent,'',...at);
     p.rotation.set(-angle,az,2.33*rnd(),'YXZ');
     p.scale.setScalar(r);
     // Radii here are expressed in units of a single blossom.
     // Tessellate the pinhead stamens at their final physical size.
     function bud(z,a,h,shade,finish,segments){
       const geometry=new T.SphereGeometry(1,segments,Math.ceil(.61*segments));
       mesh(p,geometry,shade,finish,0,0,z).scale.set(a,a,h)
     }
     const blush=rgb(0xc80d24,0xff526b,.05+rnd()*.878);
     for(let j=0;j<5;j++){
       const hull=group(p);hull.rotation.z=j*tau/5;
       patch(hull,5,3,(u,v)=>{
         const w=.23*dip(u)*(2*v-1);
         return [w,u*(open?.518:.411),-.128+(open?.19:.418)*u*u,
           rgb(0x4c2620,0x982839,.316+.56*u)]
       },0xffffff,0,true)
     }
     if(!open){
       bud(.15,.309,.283,0x67212a,0,10);
       const capsule=patch(p,17,12,(u,v)=>{
         const a=u*tau,w=.386*dip(v,.767)*(1.051+.056*sin(5*a+v*2.193));
         const c=rgb(0x7b1124,blush,.138+.914*v+.091*sin(a*5+1.373*v));
         return [w*sin(a),w*cos(a),.406-.426*cos(v*PI),c]
       },0xffffff,5,true);
       smoothJoin(capsule,17,12,true,true);
       return
     }
     bud(.04,.333,.131,0x941323,0,10);
     const full=.84+.41*rnd();
     for(let i=0;i<9;i++){
       const inner=i>=5;
       const petal=group(p);
       petal.rotation.z=(inner?.618+(i-5)*PI*.5:i*tau/5)+.1*rnd();
       const curl=(inner?.411:.219)*full+.143*rnd();
       const size=(inner?.729:1.)*(.93+.14*rnd());
       const petalSkin=patch(petal,10,9,(u,v)=>{
         const t=v*2-1,theta=u*PI;
         const x=t*(.078+.511*pow(max(0,sin(theta*.824)),.776))*(.751+.249*u);
         const y=u*(1.031-.198*t*t*u+.023*cos(t*7.83));
         const z=.139*(inner?1:0)+u*(curl+.287*x*x)+.093*cos(theta*1.83)*u+.049*t*u;
         const vein=pow(.5+.5*cos(t*13+u*.913),5);
         const c=rgb(0x740725,blush,.238+.694*u+.091*vein);
         c.lerp(color(0xff9d96),(.211+.241*inner)*pow(u,.87)*(.53+.47*abs(t)));
         return [x*size,y*size,z,c]
       },0xffffff,0,true);
       k.etch(petalSkin,2,(u,v)=>1.048-.196*fade(.121,.012,gap(5.17*v+.186*cos(5*u+v*7.91)))*dip(u))
     }
     for(let i=0;i<9;i++){
       const a=i*2.398,h=.41+.205*rnd(),q=.16+.147*rnd();
       patch(p,5,2,(u,v)=>{
         const b=.083+.41*u+.49*u*u,w=(v-.5)*(.036+.059*(u===.8));
         return [sin(a)*b*q+w*cos(a),cos(a)*b*q-w*sin(a),.077+h*u,rgb(0xf99e2f,0xffeb87,u)]
       },0xffffff,2)
     }
     bud(.254,.121,.154,0xffc54e,2,9)
   }
   function winterPad(g,span,i){
     // Sweep the extremities away from the trunk and leave a clear
     // sightline to the little white-eye perched in the lower fork.
     const az=[1.328,-1.42,3.13,1.34,-.746,2.449,-1.641,.464][i];
     const top=i===7,n=top?5:i===0?3:4;
     for(let j=0;j<n;j++){
       const a=az+(j/(n-1)-.5)*(top?4.121:i===0?1.469:2.913)+.158*(rnd()-.5);
       const len=span*(.79+.494*rnd())*(top?.785:1);
       const h=len*(.123+.355*rnd())+(top?.047:0);
       const from=[0,-.009,0];
       const knee=point(a-.244,len*.338,h*.27);
       const crook=point(a+.087,len*.609,h*.409-.041);
       const bend=point(a,len*.81,h*.61);
       const tip=point(a+.133,len,h);
       const bare=point(a+.123,len*1.093,h+.041+.113*rnd());
       const rail=[from,knee,crook,bend,tip,bare];
       wood(g,rail,.024+.008*rnd(),.002,.852);
       const alt=a-(j%2?.672:-.536);
       const kink=point(alt,len*.413,h*.39+.087);
       const end=point(alt-.108,len*.596,h+.078);
       wood(g,[knee,kink,end],.016,.002,.876);
       const branch=point(a-.371,len*.836,h*.917+.014);
       wood(g,[crook,branch,point(a-.39,len*.949,h+.097)],.012,.002,.886);
       const r=.072+.045*rnd();
       for(const [idx,v] of [kink,tip,bend,branch,end,bare,crook].entries()){
         const facing=idx===0?alt:idx===1?a+.426:idx===2?a-.581:a+1.98*idx+.63*rnd();
         const pitch=idx===0?.423:idx===3?.266:.118+.855*rnd();
         const open=idx<2||idx===2&&j%2===1||idx===3&&j%2===0;
         const d=point(facing,.019*cos(pitch),.012+.021*sin(pitch));
         const pt=v.map((x,l)=>x+d[l]);
         stick(g,v,pt,.006,.004,0x741f1e,0,5);
         mei(g,pt,facing,pitch,r*(idx<2?1:.8),open)
       }
     }
   }
   // A winter white-eye balances on the elbow. Keep the feet on the
   // branch as the body rises and the two long tail feathers swivel.
   function perch(){
     const branch=group(base,'',.768,1.252,.159);
     branch.rotation.y=.446;
     bird=group(branch,'WinterBody');
     head=group(bird,'WinterHead',-.116,.293,.012);
     tail=group(bird,'WinterTail',.112,.177,0);
     for(const side of [-1,1]){
       const z=side*.059;
       sweep(branch,[[.031,.127,z],[-.016,.087,z],[-.03,-.008,z]],.009,0x514045,0,11,7);
       for(let j=-1;j<=1;j++){
         sweep(branch,[[-.03,0,z],[-.067,.007,z+j*.014],[-.108,-.023,z+j*.024],[-.111,-.051,z+j*.026]],u=>.008-.006*u,0x41292a,0,11,6)
       }
       for(let k=0;k<4;k++){
         const fan=group(tail,'',-.033,.006-k*.006,side*.013);
         fan.rotation.x=side*1.284;
         feather(fan,side,0,0,0,.341-.026*k,.027-.002*k,-.082-.089*k,side*-.329,0x727823+0x070302*k,3+k)
       }
     }
     const down=(o,head=false)=>{
       const n=head?56:65,m=head?33:39;
       const skin=patch(o,n,m,(u,v)=>{
         const q=tau*u,y=-cos(PI*v),p=sin(PI*v),x=p*sin(q),z=p*cos(q);
         const grain=sin(q*14.13+4.3*y+1.283*sin(y*14.2+3*q))*.037;
         const chest=fade(-.37,.29,y+.462*x+grain);
         const back=rgb(0x7b8531,0xcac945,.339+.47*y-.211*x+grain);
         const cream=rgb(0xffefbf,0xfead27,fade(-.61,-.96,x-.161*y));
         const tint=head?rgb(0xffbd24,back,fade(-.81,-.18,y-.178*x+grain)):rgb(cream,back,chest);
         const a=head?.123:.211,b=head?.122:.154,d=head?.12:.135;
         return [x*a-(head?0:.053*y),y*b+(head?0:.181),z*d*(1-.077*x),tint.multiplyScalar(1+grain)]
       },0xffffff);
       smoothJoin(skin,n,m,true,true);
       k.etch(skin,4,(u,v,x,y)=>{
         const line=71*v+3.71*sin(u*tau+.54)+.45*cos(5*tau*u+v*6.18);
         const soft=field(21*u,line,21)-.5,hard=field(46*u,1.718*line,46)-.5;
         const down=.293*soft+.214*hard+.135*(speck(x,y)-.5);
         return 1.017+down*dip(v,.571)
       })
     };
     down(bird);down(head,true);
     // A vane narrows towards the base and rolls away from the rachis.
     // Lay the coverts across the long primary feathers, dark tips last.
     function feather(parent,side,x,y,z,length,width,angle,sweepAngle,tone,phase){
       const p=group(parent,'',x,y,z);
       p.rotation.set(0,sweepAngle,angle,'YZX');
       const sheet=patch(p,17,8,(u,v)=>{
         const t=2*v-1;
         const broad=width*dip(u,.618)*(.754+.419*u);
         const lift=t*broad+width*.284*dip(u)-width*.141*u*u;
         const camber=width*(.472-.397*t*t+.084*dip(v))*dip(u,.581);
         const c=rgb(0x1e3124,tone,.508+.45*dip(u,.73)+.087*t);
         c.lerp(color(0xbdb662),.159*fade(.005,.0,abs(t))+.158*fade(.711,1,u));
         return [length*u,lift,side*camber,c]
       },0xffffff,0,side<0);
       k.etch(sheet,3,(u,v)=>{
         const d=abs(2*v-1);
         const t=18*u-3.671*d+.208*sin(4.22*u+5.3*d)+.213*phase;
         return 1.047+.097*cos(tau*t)-.201*fade(.129,.014,gap(t))+.239*fade(.081,0,d)-.117*d
       })
     }
     function cheek(g,side){
       const v=group(g,'',-.051,.019,.106*side);
       v.rotation.y=side===1?-.421:PI+.421;
       const eye=group(v);
       const lid=group(v,'WinterLid'+lids.length,0,0,.013);
       lids.push(lid);
       // The lid rolls over the cornea without changing the white orbital feathers.
       patch(lid,21,16,(u,v)=>{
         const a=(u-.5)*PI,b=v*PI;
         const shade=rgb(0x686a29,0xc0bb44,.384+.323*cos(b));
         return [.0299*sin(a),.0291*cos(a)*cos(b),.0249*cos(a)*sin(b),shade]
       },0xffffff,0,true);
       const line=Array.from({length:14},(_,i)=>{
         const a=(i/13-.5)*PI;
         return [.0293*sin(a),-.004*cos(a),.0254*cos(a)]
       });
       sweep(lid,line,.0014,0x3b341a,0,17,6);
       oval(eye,0,0,.003,.039,.034,.014,0x2b291a,0,24);
       const ringEye=ring(eye,.001,0,.012,.032,.0058,0xfffeeb,0,36,10);
       ringEye.rotation.x=0;ringEye.scale.y=.934;
       for(let j=0;j<29;j++){
         const a=tau*j/29,l=.005+.003*cos(5.87*j);
         const tuft=oval(eye,.034*cos(a),.032*sin(a),.011,l,.0018,.003,0xf6f6de,0,6);
         tuft.rotation.z=a
       }
       const iris=patch(eye,36,11,(u,v)=>{
         const a=u*tau;
         return [v*.027*sin(a),v*.026*cos(a),.027-.014*v*v,rgb(0x130d0b,0x7b5424,
           fade(.321,.715,v)*fade(.986,.701,v)*(.547+.166*cos(21*a)+.185*sin(42*a)))]
       },0xffffff,1);
       smoothJoin(iris,36,11);
       oval(eye,0,0,.023,.017,.017,.006,0x0b0908,1,22);
       oval(eye,-.007*side,.01,.029,.005,.0063,.003,0xffffff,2,11);
       oval(eye,.008*side,-.007,.029,.0028,.0028,.0017,0xfff4cd,2,8)
     }
     for(const side of [-1,1]){
       cheek(head,side);
       const wing=group(bird,'WinterWing'+mantle.length,.017,.203,side*.099);
       wing.rotation.z=-.338;mantle.push(wing);
       oval(wing,.027,.012,0,.143,.085,.043,0x5b7126,0,26);
       for(let j=0;j<8;j++){
         const a=j/7,x=.027-.009*j,y=.063-j*.016;
         const pigment=rgb(0x364525,0x94a640,.251+.441*a);
         feather(wing,side,x,y,side*(.021+.015*dip(a)),.204-.048*a,.0147+.008*a,
           -.231-.084*a,side*.169,pigment,j)
       }
       for(let layer=0;layer<3;layer++){
         for(let j=0;j<7;j++){
           const u=j/6,b=.5*layer;
           const x=.035-.056*layer+.031*cos(j*.648+layer*.771);
           const y=.069-.0177*j+.008*sin(u*3.14);
           const z=side*(.041+.009*dip(u)-.0028*sq(layer-1));
           const hue=rgb(0x3f6524,0xb1b63e,.17+.47*b+.131*sin(j*2.4));
           feather(wing,side,x,y,z,.128-.028*b-.014*u,.021+.006*b,-.247+.157*u,
             side*(.081+.084*b),hue,j-8*layer)
         }
       }
     }
     // A hinged lower mandible opens during a call above the water.
     beak=group(head,'WinterBeak',-.104,-.006,0);
     for(const d of [-1,1]){
       const target=d<0?beak:head;
       const offset=d<0?vec(.104,.006,0):vec();
       const path=[[-.087,-.007+.009*d,0],[-.122,-.006+.011*d,0],[-.176,-.012+.006*d,0],[-.204,-.018,0]];
       const jaw=sweep(target,path.map(a=>vec(...a).add(offset).toArray()),u=>.025*(1-pow(u,1.386)),d<0?0x705335:0x292721,0,17,14,
         (u,a,r)=>[r*cos(a)*.68,r*sin(a)]);
       if(d>0)for(const side of [-1,1])oval(head,-.14,.01,.016*side,.01,.0025,.0025,0x0e0b09,1,9)
     }
   }

   if(winter)perch();
   function pad(x,y,z,span,i){
     const g=group(garden,'Crown'+i,x,y,z);foliage.push(g);
     if(winter){winterPad(g,span,i);return}
     const spokes=i===7?10:i===5?6:8;
     const tilt=.264*sin(2.348*i);

     for(let j=0;j<spokes;j++){
       const a=tau*j/spokes+.226*rnd()+2.41*i;
       const len=span*(.83+.169*rnd());
       const pivot=point(a-.186,len*.413,.052+.031*rnd());
       const endpoint=point(a,len,.039+tilt*len*sin(a));
       endpoint[2]*=.91;
       const near=point(a-.317,len*.281,.018);
       sweep(g,[[0,-.013,0],near,pivot,endpoint],u=>.027-.022*u,0x503226,0,7,5);
       for(let n=0;n<4;n++){
         const stage=n===0?.221:n===1?.618:n===2?.81:1.064;
         const b=a+(n%2?-1:1)*.51*(1.-.826*stage),r=len*stage;
         const h=.014+.274*span*(1-stage*stage)+.104*rnd()+tilt*r*sin(b);
         const origin=point(b,r,h);origin[2]*=.899;
         const start=n===0?near:n<3?pivot:endpoint;
         const fork=group(g,'',...origin);
         const l=span*(.223+.139*rnd())+.039;
         stick(g,start,origin,.013,.004,sakura?0x773027:0x533625,0,5);
         const cluster=sakura?2:maple?4:6;
         for(let m=0;m<cluster;m++){
           const q=b+m*2.398+.519*rnd();
           const light=clamp(.217+.6*(1.-r/len)+.316*cos(q)+.26*rnd());
           const length=l*(.737+.553*rnd())*(sakura?.771:1.);
           const pitch=-.573+1.036*rnd()+.327*(stage-.42);
           leaf(fork,q,length,length*(.258+.061*rnd()),light,pitch,(rnd()-.5)*1.39)
         }
         if(sakura){
           const flowers=n===0?1:2;
           for(let b=0;b<flowers;b++){
             const q=a+(b===0?-.741:.754)+.617*(rnd()-.5);
             const d=b===0?.042:.094;
             const flower=point(q,d,.04+.067*rnd());
             stick(fork,[0,0,0],flower,.004,.003,0xb64346,0,5);
             blossom(fork,...flower,q,.064+.057*rnd(),-.259-.933*rnd(),.636+.427*rnd())
           }
           if(j%2){
             const bud=oval(fork,0,.034,0,.024,.041,.024,0xf77299,0,8);
             bud.rotation.z=a
           }
         }else if(!maple&&n===3&&(j+i)%2===0){
           const off=point(a,.11,-.044);
           stick(fork,[0,0,0],off,.007,.004,0x4b691e,0,6);
           citrus(fork,...off,.061+.026*rnd())
         }
       }
     }
   }
   spread.forEach(([n,joint,elbow,tip,r],i)=>{
     const baseRadius=[.112,.121,.086,.098,.076,.064,.071,.045][i];
     wood(base,[trace[n],joint,elbow,tip],baseRadius,.026,.967);
     // A pair of smaller rising twigs reaches the underside of each pad.
     if(!winter)for(let j=0;j<2;j++){
       const side=j?-.27:.271;
       const end=[tip[0]+side*r,tip[1]+.054,tip[2]+side*1.176];
       const knee=elbow.map((e,k)=>e*.79+.21*end[k]);
       knee[1]-=.076;
       wood(base,[elbow,knee,end],.032,.008,.931)
     }
     pad(...tip,r,i)
   });
   function petal(p,scale=1){
     const a=rnd()*tau;
     const m=patch(p,7,5,(u,v)=>{
       const w=dip(u)*.032*(v*2-1),h=.014*abs(2*v-1)**2+.019*u*u;
       return [w*scale,h*scale,(u-.5)*.097*scale,rgb(0xfb6883,0xffefec,.164+.846*u)]
     },0xffffff);
     m.rotation.y=a
   }
   if(sakura){
     for(let j=0;j<34;j++){
       const a=j*2.397,d=.475+.64*rnd(),x=sin(a)*d,z=cos(a)*d;
       petal(group(base,'',x,ground(x,z)+.009,z),.654+.458*rnd())
     }
   }else if(maple){
     for(let j=0;j<9;j++){
       const a=j*2.397,d=.652+.411*rnd(),x=sin(a)*d,z=cos(a)*d;
       leaf(group(base,'',x,ground(x,z)+.034,z),a,.129,.05,.8,.09,.086)
     }
   }
   if(winter){
     for(let j=0;j<23;j++){
       const a=j*2.397,d=.352+.81*rnd(),x=sin(a)*d,z=cos(a)*d;
       const b=group(base,'',x,ground(x,z)+.048,z);
       const m=patch(b,7,6,(u,v)=>{
         const w=dip(u)*.034*(v*2-1),h=.017*abs(2*v-1)**2+.021*u*u;
         return [w,h,(u-.5)*.093,rgb(0xb51631,0xff5268,u)]
       },0xffffff);
       m.rotation.y=a
     }
   }
   if(sakura||maple||winter){
     for(let i=0;i<6;i++){
       const loose=group(garden,'Drift'+i);
       if(winter){
         loose.userData.skipShadow=true;
         // Six-fold branched crystals and two trailing flecks per joint.
         const ball=.009+.009*rnd();
         for(let j=0;j<6;j++){
           const flake=group(loose);
           flake.rotation.z=tau*j/6;
           stick(flake,[0,0,0],[0,.04,0],.005,.002,0xe8f6ff,2,4);
           for(const d of [-1,1])stick(flake,[0,.019,0],[.011*d,.031,0],.0035,.001,0xa3d0f4,2,4)
         }
         oval(loose,0,0,0,.013,.013,.013,0xffffff,2,6);
         oval(loose,.193,.064,.105,ball,ball,ball,0xd6efff,2,6);
         oval(loose,-.103,.141,-.269,ball,ball,ball,0xffffff,2,6)
       }
       else if(sakura)petal(loose,1.06);
       else leaf(loose,i, .102+.054*rnd(),.053,.688,0,.04);
       drift.push(loose)
     }
   }else{
     // Lime swallowtail with individual fore and hind wings. There are
     // no flat billboards: even the clubbed antennae and tarsi are swept.
     const body=group(garden,'Butterfly');
     drift.push(body);
     const velvet=0x231c21;
     const thorax=sweep(body,[[0,.004,-.103],[0,0,-.032],[0,.002,.013],[0,.001,.059]],
       u=>.002+.011*dip(u,.607)+.008*fade(.51,.93,u),(u,a)=>{
         const bars=fade(.046,.004,gap(10*u));
         return rgb(velvet,0xdba459,.062+.28*bars+.382*fade(.76,1,cos(2*a)))
       },0,37,13);
     oval(body,0,.008,.059,.019,.017,.017,velvet,0,15);
     for(const side of [-1,1]){
       oval(body,.012*side,.011,.064,.009,.01,.01,0x36231c,1,10);
       oval(body,.018*side,.015,.071,.002,.002,.002,0xffe7ae,2,6);
       const antenna=[[.009*side,.014,.065],[.014*side,.026,.084],[.034*side,.042,.106],[.048*side,.051,.115]];
       sweep(body,antenna,u=>.0017-.0008*dip(u),velvet,0,13,6);
       oval(body,...antenna[3],.0033,.0048,.0048,0x763b19,0,7);
       for(let j=0;j<3;j++){
         const leg=[[side*.007,-.004,.029-.017*j],[side*(.016+j*.006),-.016,.048-.023*j],
           [side*(.022+.008*j),-.034,.044-.031*j],[side*(.033+.012*j),-.042,.052-.042*j]];
         sweep(body,leg,u=>.002-.001*u,0x35241e,0,8,5)
       }
       const wing=group(body,side<0?'WingL':'WingR');wings.push(wing);
       for(let n=0;n<2;n++){
         const fore=n===0;
         const skin=patch(wing,61,39,(u,v)=>{
           const t=2*v-1;
           const end=fore?.181:.146,reach=end*u;
           const spread=dip(u,fore?.623:.657)*(fore?.087:.072);
           const lobes=8*u+2.37*v-.636*u*v;
           const edge=dip(u,.569)*.0047*(1+.783*cos(lobes*tau));
           const streamer=fore?0:.054*fade(.258,.002,v)*Math.exp(-sq((u-.72)*23));
           const X=.005+reach+(.11*t+.035)*spread;
           const Z=(fore?.019:-.009)+(fore?.086:-.044)*u+t*(spread+edge)-streamer;
           const shade=.288+.395*u+.172*sin(7*u+2*t);
           const yellow=rgb(0xff9622,0xffe376,shade);
           const border=clamp(max(fade(.728,.873,u),fade(.703,.902,abs(t)),fade(.169,.026,u)));
           const cell=gap(v*5.51+.117*u+.081*cos(3.27*u+v*5)+.357);
           const stripe=fade(.132,.023,cell)*(.961-.159*u);
           const c=rgb(yellow,velvet,max(border,stripe));
           const spot=pow(.5+.5*cos(lobes*tau),2);
             const band=fade(.158,.032,abs(.836+.049*sin(5.1*v)-u));
             const coupe=fade(.281,.069,abs(cell-.5));
             c.lerp(color(fore?0xffdb72:0x62dbdf),band*coupe*.955);
             if(fore){
               const apex=fade(.892,.965,u);
               c.lerp(color(0xffefc5),apex*fade(.111,.022,gap(v*4+.22))*.938)
             }
           const trim=fade(.172,.009,abs(abs(t)-.882))*spot*fade(.217,.619,u);
           c.lerp(color(fore?0xffe399:0x62bfd1),trim);
           if(!fore){
             const eye=Math.hypot(u-.749,.916*(v-.214));
             c.lerp(color(velvet),fade(.149,.105,eye));
             c.lerp(color(0xff4518),fade(.111,.061,eye));
             c.lerp(color(0x5472c7),fade(.054,.019,eye))
           }
           return [side*X,.033*u*u-.011*t*t-.013*abs(t)*u+(fore?.003:0),Z,c]
         },0xffffff,5,side>0);
         k.etch(skin,3,(u,v,x,y)=>{
           const v1=gap(5.51*v+.117*u+.081*cos(3.27*u+v*5)+.357);
           return .981+.186*(speck(x,y)-.5)-.39*fade(.05,.008,v1)
         })
       }
     }
     nectar=group(body,'Nectar',0,-.001,.071);
     sweep(nectar,[[0,0,0],[0,-.017,.014],[.004,-.038,.01],[.011,-.064,.006]],
       u=>.0019-.0012*u,0x553124,0,11,6)
   }
 }

 function seasons(t,age){
   const surge=clamp(1-age/3.23);
   if(winter){
     const look=pow(.5+.5*cos(1.758*t),6);
     const peck=pow(.5+.5*sin(2.76*t),9);
     head.rotation.set(.131*sin(t*2.986),-.23+look*.841+.044*cos(t*7.12),-.136+.481*peck+.18*surge);
     tail.rotation.z=.083*cos(1.379*t)-.32*peck+.16*surge*sin(t*7);
     bird.rotation.z=.033*sin(t*3.04)+.149*peck;
     bird.scale.y=1+.031*sin(t*4.32);
     const blink=fade(.961,.998,cos(1.752*t+.492));
     lids.forEach(lid=>{lid.visible=blink>.003;lid.rotation.x=PI*(blink-1)});
     const trill=pow(.5+.5*cos(1.631*t-1.124),7)*(.53+.446*cos(17*t));
     beak.rotation.z=.229*trill+.172*surge*sq(sin(7*t));
     mantle.forEach((p,i)=>p.rotation.x=(i?1:-1)*(.048*sin(t*3.3)+.381*surge*sq(sin(8.1*t))))
   }
   if(!season){
     const p=drift[0],phase=t%15,a=tau*phase/15;
     const alarm=fade(0,.324,age)*fade(3.37,2.366,age);
     const rest=fade(7.31,9.087,phase)*fade(12.917,11.113,phase)*(1-alarm);
     const free=1-rest;
     const x=.886*sin(2*a+.084)+.134*sin(5*a);
     const y=1.171+.238*cos(3*a+.39)+.071*sin(7*a)+.039*sin(8.42*t)+.263*alarm;
     const z=1.143+.139*sin(3*a+.164);
     p.position.set(.727*rest+x*free,.643*rest+y*free,.702*rest+z*free);
     p.rotation.set((-.151+.096*sin(t*2.8))*free,1.411*cos(2*a)*free+3.426*rest,.238*sin(2*a+.167)*free);
     const flap=(.433+.721*sin(24.33*t+.151*sin(5.227*t)))*free+rest*(.928+.166*sin(3.621*t));
     wings.forEach((w,i)=>w.rotation.z=(i?1:-1)*flap);
     nectar.scale.y=.186+.779*sq(rest)

   }else for(const [i,p] of drift.entries()){
     const v=(t*(winter?.083+.006*i:.147+.01*(i%3))+i*.3247)%1;
     const a=i*2.395+(winter?.26:.56)*sin(t*1.31+i);
     const r=1.08+.196*sin(i+v*7.48);
     p.position.set(sin(a)*r,.621+((winter?2.547:2.046)+.27*sin(i*6.74))*(1-v)+.089*sin(i+v*12.63),cos(a)*r);
     p.rotation.set(1.96*sin(t*2.65+i),a+t*.878,.926*t+i);
     p.scale.setScalar(sqrt(dip(v,1)))
   }
 }

 if(volume)bonsai();else pachira();

 const can=group(root,'WateringCan');
 if(!volume){
   const brass=0xc47c2d,blue=0x167267;
   const body=group(can,'',.493,.118,0);
   body.rotation.z=-.44;
   turn(body,0,0,0,[[0,-.24],[.153,-.24],[.202,-.216],[.222,-.164],[.216,.036],[.193,.147],[.141,.167],
     [.13,.184],[.13,.202],[.115,.202],[.109,.135],[.187,.111],[.208,-.172],[.163,-.215],[0,-.216]],blue,1,56);
   cyl(body,0,.151,0,.116,.114,.013,0x103f37,0,34);
   for(const [r,y,d] of [[.195,-.221,.014],[.224,-.155,.009],[.205,.103,.012],[.132,.195,.012]]){
     ring(body,0,y,0,r,d,brass,3,47,9)
   }
   const handle=[[.154,.106,0],[.301,.123,0],[.368,.004,0],[.316,-.119,0],[.185,-.146,0]];
   sweep(body,handle,.026,brass,3,32,10);
   const top=[[0,.141,-.166],[0,.312,-.121],[0,.341,0],[0,.312,.121],[0,.141,.166]];
   sweep(body,top,.019,brass,3,25,8);
   for(let i=0;i<6;i++){
     const a=i*PI/3;
     oval(body,.056*sin(a),-.026+.056*cos(a),.216,.025,.049,.009,gold,3,14).rotation.z=-a
   }
   oval(body,0,-.026,.219,.028,.028,.012,0xe68121,3,14);
   sweep(can,[[.297,.121,0],[.196,.128,0],[.117,.116,0],[.043,.04,0]],u=>.067-.036*u,brass,3,24,12);
   const nozzle=group(can,'',.025,.023,0);
   nozzle.rotation.z=-.823;
   turn(nozzle,0,0,0,[[0,-.05],[.099,-.05],[.113,-.033],[.107,-.007],[.071,.016],[.044,.051],[0,.052]],brass,3,29);
   ring(nozzle,0,-.047,0,.101,.008,gold,3,29);
   for(let j=0;j<8;j++){
     const a=tau*j/8;
     oval(nozzle,.067*sin(a),-.051,.067*cos(a),.009,.005,.009,0x36190e,0,7)
   }
 }
 const pour=group(root,'Rain'),ripple=group(root,'Moisture');
 const impacts=[],sources=[];
 pour.userData.skipShadow=ripple.userData.skipShadow=true;
 const sprayer=new T.Raycaster();
 // Pick the first solid planting surface below the foliage once, while
 // the pieces are still separate. No per-frame raycasts or device readback.
 base.updateWorldMatrix(true,true);
 for(let i=0;i<(volume?17:39);i++){
   const a=i*2.393,r=.427+.143*sin(2.19*i);
   let x=volume?.964*sin(a):r*sin(a),z=volume?.841*cos(a):.41+.39*r*cos(a);
   if(volume&&i===8){x=.539;z=.761}
   if(volume&&i===5){x=.394;z=.808}
   if(volume&&i===0){x=.051;z=1.017}
   if(volume&&i===13){x=-.153;z=1.038}
   if(volume&&i===10){x=-.779;z=.753}
   sprayer.set(vec(x,volume?1.05:1.276,z),vec(0,-1,0));
   const hit=sprayer.intersectObject(base,true)[0];
   const y=hit?hit.point.y:ground(x,z);
   const source=group(pour,'Line'+i,x,y,z);
   sources.push(source);
   const p=group(source,'Drop'+i);
   const drop=patch(p,13,11,(u,v)=>{
     const a=tau*u,r=.041*dip(v,.651)*(1.291-.806*v);
     const c=rgb(0x126da1,0xcdfbff,clamp(.349+.218*cos(a*2)+.164*sin(a)+.293*cos(v*6.28)));
     return [...point(a,r,v*.159),c]
   },0xffffff,1);
   smoothJoin(drop,13,11,true,true);
   oval(p,.013,.079,.032,.008,.021,.008,0xe0ffff,2,7);
   drops.push(p);
   const impact=group(ripple,'Impact'+i,x,y+.002,z);
   const pool=volume&&!winter&&basin(x,z)<.927;
   // A wave belongs to water. On soil only the individual rebound beads
   // are visible and their horizontal spread follows their time of flight.
   if(pool)ring(impact,0,.003,0,.108,.0026,0x93d5d7,1,24,5);
   for(let j=0;j<5;j++){
     const b=j*2.399+i*.951,d=.046+.052*speck(7+i,13+j);
     const h=.027+.046*speck(j,i+11),size=.005+.006*speck(i+29,3*j);
     oval(impact,...point(b,d,h),size,size*1.591,size,0xa6e4f1,1,7).rotation.z=.521*cos(b)
   }
   impacts.push(impact)
 }

 // Bound the seasonal garden with a shared profile, including the tips
 // of bent shoots and loose drifting petals. Solve for the camera centre
 // and distance at the two vertical tangents and the horizontal tangent.
 const horizon=[[0,1.212],[.211,1.444],[.837,1.492],[1.407,2.219],[1.856,2.247],
   [2.422,1.945],[2.793,1.699],[3.277,1.449],[3.508,1.37]];
 function frameGarden(){
   const pitch=.214+view.pitch*.71,c=cos(pitch),s=sin(pitch);
   const f=1/(Math.tan(19*PI/180)*.957),x=sqrt(sq(c)+sq(f/view.aspect));
   let top=-9,bottom=-9,side=0;
   for(const [y,r] of horizon){
     top=max(top,y*(s+f*c)+r*abs(c-f*s));
     bottom=max(bottom,y*(s-f*c)+r*abs(c+f*s));
     side=max(side,y*s+r*x)
   }
   const mid=(top-bottom)/(2*f*c);
   orbit([0,mid,0],max((top+bottom)*.5,side)-mid*s,view.yaw+.19,pitch,38)
 }
 let last=-30;
 return {
   fps:20,softShadow:{target:[0,1.24,0],span:4.31},
   sync(st,old){if(st.event&&st.event!==old.event)last=view.time},
   tap(){last=view.time},
   drag(x,y){
     view.yaw+=x*4.1;
     view.pitch=clamp(view.pitch+y*1.57,volume?-.91:-.29,volume?.85:.711)
   },
   draw(t){
     u.uT.value=t;u.aspect.value=view.aspect;
     const age=t-last,burst=clamp(1.-age/3.14)*fade(0,.154,age);
     const thirst=clamp((47-(s.water??68))/47);
     for(const [i,p] of foliage.entries()){
       if(volume){
         const splash=clamp(1-age/3.25)*fade(0,.14,age);
         const z=3.32*sin(t+1.57*i)+6.25*splash*sin(4.88*t);
         p.rotation.x=cos(.68*t+.89*i)*2.24*PI/180;
         p.rotation.z=z*PI/180;
         p.scale.setScalar(1+.021*sin(.72*t)+.041*splash);
         continue
       }
       p.rotation.x=.033*sin(.92*t+i)+.113*burst*sin(5.33*t+i)+.186*thirst;
       p.rotation.z=.038*cos(t*1.21+i*2.91)+.17*thirst*sin(i)+.068*burst;
       const scale=1-.149*thirst+.067*burst*sin(age*5.86+i*.31);
       p.scale.setScalar(scale)
     }
     for(const [i,p] of shoots.entries()){
       const amount=clamp((s.growth||0)-i,0,1);
       stemsOfBuds[i].visible=p.visible=amount>.01;p.scale.setScalar(.776*amount*(1+burst*.21));
       p.rotation.z=.074*sin(t*2.39+i)
     }
     for(const [i,c] of coins.entries()){
       c.rotation.z=(.079+.261*burst)*sin(1.92*t+i);
       c.rotation.y=.47*sin(.814*t+i)+.216*sin(i*1.843)
     }
     const reveal=fade(.0,.416,age)*(1-fade(1.994,2.493,age));
     can.visible=!volume&&reveal>.001;
     if(can.visible){
       const scale=clamp(view.aspect*1.269,.58,1);
       can.position.set(.73*scale+1.83*(1.-reveal),3.084+.071*sin(4.617*age)+.55*(1.-reveal),1.469);
       can.rotation.z=.16+.179*sin(age*4.81)-.682*(1.-reveal);
       can.scale.setScalar(scale*(.3+.7*reveal));
     }
     pour.visible=age>=0&&age<2.974;
     ripple.visible=age>=.925&&age<2.983;
     for(let i=0;i<drops.length;i++){
       const p=drops[i],source=sources[i].position;
       const launch=i*(volume?.078:.043)+(volume?0:.368);
       const fall=volume?1.082:.788;
       const q=(age-launch)/fall;
       const splash=impacts[i],f=clamp((age-launch-fall)/.308);
       splash.visible=f>0&&f<1;
       if(splash.visible){
         const b=(.238+.896*f)*fade(1,.919,f);
         splash.scale.set(max(.004,b),.008+3.891*f*(1-f),max(.004,b))
       }
       p.visible=q>=0&&q<=1;
       if(!p.visible)continue;
       if(volume){
         const dropHeight=2.193+.064*(i%3);
         p.position.set(.076*(1-q)*sin(i*.743),dropHeight*(1-q*q),.062*(1-q)*cos(i*.617));
         p.scale.setScalar(.312+1.02*dip(q,.683))
       }else{
         const x=.706*clamp(view.aspect*1.269,.58,1);
         const y=3.062+.071*sin(4.617*launch);
         const dx=x-source.x;
         p.position.set((dx+.021*sin(6.*i))*(1-q),(y-source.y)*(1-(.077+.923*q)*q),
           (1.469-source.z+.029*cos(7.1*i))*(1-q*q));
         p.rotation.z=-Math.atan2(dx,.446+4.29*q);
         p.rotation.x=.327*fade(.29,1.,q);
         const b=.586+.131*(i%4);
         p.scale.set(b,b*(.617+1.07*q),b)
       }
     }

     for(const [i,p] of wavelets.entries()){
       const u=(.367*t+.5*i)%1;
       p.scale.setScalar(.041+1.097*u);
       p.position.y=level-.004+.011*dip(u,.46)
     }
     if(volume){seasons(t,age);frameGarden()}
     else {
       garden.rotation.y=-view.yaw;
       orbit([0,1.981,0],max(8.356,7.46/view.aspect),.021,.121+view.pitch*.573,32)
     }
   }
 }
};
