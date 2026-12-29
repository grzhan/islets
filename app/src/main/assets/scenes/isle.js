// Windmill cay. Coordinates are Y up, the water flows towards +Z.
// The static shell has two hand-painted light states sharing a single mesh.
// Every moving part has a pivot for the native PICO animation driver.
scenes[118]=function(k){
 const {T,root,scene,state:s,view,rnd,PI,tau,cos,sin,abs,max,min,clamp,pow,sqrt,vec,color,rgb,group,material,
   mesh,oval,box,cyl,turn,sweep,ring,arc,stick,patch,smoothJoin,rock,lights,dir,orbit}=k;
 scene.background=color(0x6394a4);
 const land=group(root,'Sunlit'),lanterns=group(root,'Lanterns'),flag=group(root,'SunFlag');
 const toast=0xb95d2f,wood=0x743626,dark=0x48221d,wall=0xffe1a9,ink=0x213654,
   gold=0xffbd47,cream=0xfff4d2,red=0xda4130,teal=0x147a74,navy=0x134557;
 const around=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 const dist=(x,z)=>sqrt(x*x+z*z);
 const sq=x=>x*x;
 const bell=(u,p=.67)=>pow(max(0,sin(PI*u)),p);
 const pick=list=>list[Math.floor(rnd()*list.length)];
 const bricks=[0xd78449,0xbf4f30,0xc56935,0xa7492e,0xc55539];
 lights(.96,0xccf2ff,0xf7b999);
 dir(0xffd687,1.141,1,3,-3);
 // A cool skylight catches the upper edges. Small pools of light on the
 // path, porch, window sills and parapets keep a readable night silhouette.
 const pools=[
   [.751,.645,.436,.68,1.48],[.526,.573,.027,.431,1.164],[1.211,.617,.258,.376,1.142],
   [1.039,.739,-.306,.556,.879],[-.621,.466,.166,.423,1.174],[-.614,1.023,-.005,.473,1.38],
   [-.281,1.088,-.307,.364,1.266],[-.982,1.048,-.341,.498,1.236],[-.7,1.051,-.674,.43,1.24],
   [.397,.573,.831,.518,1.117],[-.272,.526,.468,.477,1.38],[-1.167,.427,.316,.283,1.142]
 ];
 const moonDirection=vec(.784,1.31,-.617).normalize();
 function twilight(p,n,c,finish){
   const h=clamp(n.dot(moonDirection));
   const w=clamp(1.32+p.y*.614,.603,1.068);
   const water=finish===6;
   let sun=.0;
   if(p.y>-.13)for(const [x,y,z,r,l] of pools){
     const dx=x-p.x,dy=y-p.y,dz=z-p.z;
     const d2=dx*dx+dy*dy+dz*dz;
     if(d2>=r*r)continue;
     const nd=clamp((dx*n.x+dy*n.y+dz*n.z)/sqrt(d2+.000021));
     sun+=l*sq(1-d2/(r*r))*(.307+.693*nd)
   }
   const rim=h*h;
   const q=clamp(sun*.86,0,1.318);
   const hue=c.clone();
   if(water){
     hue.r=.006+.024*c.r+.071*rim+.143*q;
     hue.g=.036+.151*c.g+.186*rim+.07*q;
     hue.b=.121+.246*c.b+.231*rim;
   }else {
     const y=.274*c.r+.579*c.g+.147*c.b;
     hue.r=c.r*(.048+.17*rim+1.37*q)+y*.026*w+.011*w;
     hue.g=c.g*(.097+.214*rim+.574*q)+y*.067*w+.014*w;
     hue.b=c.b*(.219+.292*rim+.189*q)+y*.195*w+.037*w;
     if(finish===2){hue.setRGB(1.,.324+.199*c.g,.041+.091*c.g)}
   }
   return hue
 }
 Object.assign(land.userData,{night:'Moonlit',relight:twilight});
 // Cache only the alternate color stream in the browser preview. Native
 // glTF has two atlases and a matching Moonlit node prepared by the baker.
 let previous=false,pairs;
 function changeLight(night){
   if(night===previous)return;
   if(!pairs){
     root.updateMatrixWorld(true);
     const p=vec(),n=vec(),c=color(0xffffff);
     pairs=[];
     for(const part of [land,mill,treetop])part.traverse(m=>{
       if(!m.isMesh)return;
       const g=m.geometry,src=g.attributes;
       const day=src.color,dusk=day.clone();
       const normal=new T.Matrix3().getNormalMatrix(m.matrixWorld);
       for(let i=0;i<day.count;i++){
         p.fromBufferAttribute(src.position,i).applyMatrix4(m.matrixWorld);
         n.fromBufferAttribute(src.normal,i).applyNormalMatrix(normal);
         const col=twilight(p,n,c.fromBufferAttribute(day,i),m.material.userData.finish);
         dusk.setXYZ(i,col.r,col.g,col.b)
       }
       pairs.push({g,day,dusk})
     })
   }
   for(const {g,day,dusk} of pairs)g.setAttribute('color',night?dusk:day);
   previous=night
 }
 // Wind-eroded basalt. Successive strata do not share the same outline.
 function radius(a){return 1.522+.062*sin(4*a+.611)+.039*sin(9*a+1.317)+.018*cos(13*a)}
 const rz=.83;
 function shore(a,r=1){
   const rad=r*radius(a);
   return [sin(a)*rad,rz*cos(a)*rad]
 }
 function river(z){
   const v=clamp((z+.687)/1.903);
   const center=.207+.143*sin(v*5.395+.01)-.214*v*(1-v);
   const w=.141+.038*cos(v*6.579)+.156*sq(1.-fade(.01,.236,v))+.042*sin(v*11.38);
   const h=.297-.066*v-.024*fade(.839,1,v);
   return [center,w,h]
 }
 function height(x,z){
   const [c,w,h]=river(z);
   const a=Math.atan2(x,z/rz),r=dist(x,z/rz)/radius(a);
   const edge=fade(.795,1,r);
   const furrow=(1-fade(w*.748,w+.126,abs(x-c)))*fade(-1.053,-.72,z);
   const high=.291+.031*cos(5.34*x+1.34*z)+.032*sin(6.174*z+3.141*x)+.037*cos(4.8*x-9.131*z);
   const bank=max(h+.023,high)+.027*cos(7.*a)*edge-.073*edge;
   return bank+furrow*(h-.091-bank)-.016*edge
 }
 function ground(x,z){return [x,height(x,z),z]}
 const lip=patch(land,144,56,(u,v)=>{
   const a=tau*u,[x,z]=shore(a,v);
   const y=height(x,z);
   const fleck=.135*sin(18.317*x+7.369*z)+.098*cos(34.12*z-15.847*x);
   const base=rgb(0x147645,0x82bc3c,.788+.154*sin(6.148*x-4.9*z)+fleck);
   const spring=rgb(base,0xdbdd60,.467*fade(.21,.454,y)+.084*rnd());
   spring.multiplyScalar(1-.276*fade(.816,1,v)+.06*rnd());
   return [x,y,z,spring]
 },0xffffff,0,true);
 smoothJoin(lip,144,56);
 const cliff=patch(land,144,39,(u,v)=>{
   const a=u*tau,[x,z]=shore(a);
   const y=height(x,z),b=fade(.889,1,v),bump=cos(4*a+5*v)+.71*sin(11*a+v*5.785);
   const cut=.037*sin(7.*a)+.053*sin(19*a+1.79*v)+.011*cos(35*a+3.1*v);
   const outer=1-.957*pow(v,2.47)-.043*b;
   const block=.057*bump+.054*pow(abs(sin(7*a+1.16)),.294)+cut+.016*sin(38*v+6*a);
   const r=outer*(1+.739*block*fade(0,.19,v)*(1-b));
   const bottom=-1.273;
   const vertical=(bottom-y)*v+.061*sin(a*4.281+5*v)*bell(v)+.094*cos(a*7.+2)*bell(v);
   const seam=v+.064*sin(4*a)+.019*sin(16*a+1.71)+.041*cos(3*a+3*v);
   const line=.119*cos(41.21*seam)-.086*sin(18*seam);
   let stone=rgb(0x30344b,0x917053,.576+.238*bump+.059*rnd()+line-.314*v);
   stone.lerp(color(0xb39066),.741*fade(.791,1.,cos(seam*26.6))*(1-v*.873));
   stone.lerp(color(0x5b3529),.689*fade(.253,.064,v));
   const moss=rgb(0x276441,0x8bc343,.816-.374*v+.166*sin(7*a));
   stone.lerp(moss,fade(.122,.007,v+.043*cos(a*8)+.02*sin(a*18)));
   const notch=fade(1.03,1.208,z)*(1-fade(.201,.317,abs(r*x-.096)))*fade(0,.197,v);
   return [r*x+.132*v*v,y+vertical,r*z-.031*v-.319*notch,stone]
 },0xffffff,0);
 smoothJoin(cliff,144,39);
 // Chisel protruding faces out of the strata. Their faces catch some
 // reflected sky light and their undersides disappear into cool shade.
 function boulder(g,x,y,z,w,h,d,shade){
   const warm=rnd(),phase=rnd()*tau;
   const rn=rock(g,x,y,z,w,h,d,(u,v,j,f)=>{
     const notch=.134*sin(8.1*v+phase+u*4.277)+.091*sin(15*v+j*3.67+.46*phase);
     const mineral=rgb(0x243149,0x806453,warm*.726+.174);
     const face=rgb(mineral,shade||0xbd9569,.26+.259*v+notch+.127*(u-j));
     return face.multiplyScalar(.804+.342*max(0,v))
   });
   rn.rotation.x=.331*sin(phase);rn.rotation.z=.239*cos(phase);
   return rn
 }
 for(let i=0;i<61;i++){
   const a=i*2.399963,v=(i*.593+.019)%1;
   const wet=abs(a%tau-.079)<.23||a%tau>6.11;
   const r=(1-pow(.147+v*.847,2.41))*(.906+.176*rnd());
   const [x,z]=shore(a,r);
   const h=.123+.263*rnd(),y=-.071-1.021*v;
   if(wet&&z>.829)continue;
   boulder(land,x,y,z,.138+.122*rnd(),h,.122+.087*rnd())
 }
 // A watercourse cut directly into the grass, with foam around the banks.
 const brook=patch(land,69,18,(u,v)=>{
   const z=-1.032+2.309*u,[x,w,y]=river(z),d=v*2-1;
   const ripple=.006*sin(z*29.12+2.6*d)+.003*sin(78*z-4*d);
   let c=rgb(0x146a91,0x40d3d1,.401+.152*sin(43*u+2*d)+.317*abs(d));
   c.lerp(color(0xd6ffed),fade(.667,1.01,abs(d))*.629+.147*pow(.5+.5*sin(94*u+6*d),7));
   return [x+d*w*1.148*(.04+.96*fade(0,.065,u)),y+ripple-.044*fade(.927,1,u)-.067*(1.-fade(0,.053,u)),z,c]
 },0xffffff,6);
 for(let i=0;i<31;i++){
   const side=i%2?1:-1,z=-.819+1.92*rnd(),[x,w,h]=river(z);
   const l=.028+.076*rnd();
   const px=x+side*(w+.056*side*sin(i*2.42));
   boulder(land,px,h+.013,z,l,.612*l,.712*l,0xb4b38d)
 }
 for(let i=0;i<47;i++){
   const z=-.726+1.909*rnd(),[x,w,h]=river(z);
   const b=(rnd()-.5)*1.67*w;
   oval(land,x+b,h+.006,z,.005+.017*rnd(),.004,.024+.04*rnd(),i%2?0x65dcd9:0xc5fcf0,6,6)
 }
 // The cataract starts in the stream. A curved cross-section and several
 // layers of spray break up the edge into separate falling threads.
 const [pourX]=river(1.24);
 function sheet(u,v){
   const a=v*2-1;
   const z=1.138+.243*fade(0,.296,u)+.127*u+.025*sin(a*8.1+4*u)*u;
   const y=.222-.084*fade(.089,.32,u)-1.507*u*u;
   const x=pourX+.176*a*(1.-.169*u-.189*pow(u,4))+.018*sin(2.643*u+1.2*a);
   return [x,y,z+.036*(1.-a*a)]
 }
 const silk=patch(land,41,34,(u,v)=>{
   const [x,y,z]=sheet(u,v);
   const branch=.074*cos(u*3.941+v*34)+.262*cos(25.2*v+u*7.19);
   const c=rgb(0x1589b1,0x75eddb,.537+branch);
   c.lerp(color(0xb7f7ee),.937*fade(.431,1,abs(v*2-1))+.495*fade(.16,.312,u)*(1.-fade(.313,.462,u)));
   return [x,y+(.654+.139*cos(v*37)+.116*cos(v*19))*pow(u,5),z+.021*cos(v*8.92+u),c]
 },0xffffff,6);
 function vapor(g,c,opacity=.61,luminous=false){
   const m=new T.MeshPhongMaterial({side:T.DoubleSide,color:c,transparent:true,opacity,depthWrite:false,
     specular:0xafdae4,shininess:55});
   m.userData.finish=luminous?2:1;return m
 }
 for(let i=0;i<11;i++){
   const x0=(i+.5)/11,w=.076+rnd()*.089,end=.648+rnd()*.307;
   const mat=vapor(root,0xffffff,.793);
   patch(root,28,4,(u,v)=>{
     const a=x0+(v-.5)*w,q=u*end;
     const [x,y,z]=sheet(q,a);
     const cp=rgb(0x1a91b9,0xe7fff1,.287+.586*sq(2*v-1)+.164*cos(i*4.91));
     cp.lerp(color(0xe9f8ff),.552*fade(.51,1,u));
     return [x+.007*sin(12*u+i),y+.009,z+.028*bell(v)+.021*sin(i*4.6),cp,fade(0,.137,u)*(1.-fade(.582,1,u))*(.614+.386*bell(v))]
   },mat)
 }
 const spray=[];
 for(let i=0;i<13;i++){
   const p=group(root,'Fall'+i);
   oval(p,0,0,0,.016,.079+.019*(i%4),.017,i%3===1?0x76dce9:0xdbfbff,1,9);
   oval(p,.013,.184,0,.014,.029,.014,0x8ef0f8,1,8);
   if(i%3===0)oval(p,.031,-.088,.019,.019,.025,.019,0xdffffe,2,7);
   spray.push(p)
 }
 for(let i=0;i<39;i++){
   const q=rnd()*.312,[x,y,z]=sheet(q,rnd()),l=.011+.028*rnd();
   oval(land,x,y+.014,z,l,l*.87,l,0xcaf8eb,6,7)
 }

 // Timber, glass, hardware. Unrounded backs of trim pieces are buried
 // in the masonry. Work at the scale of the grain of the wooden model.
 function beam(g,x,y,z,w,h,d,c,r=.0019){return box(g,x,y,z,w,h,d,c,0,r,1)}
 function board(g,a,b,w,d,c){
   const axis=vec(...b).sub(vec(...a));
   const middle=vec(...a).add(vec(...b)).multiplyScalar(.5);
   const o=beam(g,...middle.toArray(),w,axis.length(),d,c);
   o.quaternion.setFromUnitVectors(vec(0,1,0),axis.normalize());
   return o
 }
 function glass(g,x,y,z,w,h){
   beam(g,x,y,z,w+.038,h+.036,.023,wood);
   beam(g,x,y,z+.013,w+.017,h+.018,.012,ink);
   patch(g,5,7,(u,v)=>{
     const c=rgb(0x215877,0x91dbdc,v*.839+.136*cos((u+v)*4.81));
     const glint=.339*fade(.73,.96,cos(9*u-11*v))+.121*v;
     c.lerp(color(0xfff5c6),glint);
     return [x+(u-.5)*w,y+(v-.5)*h,z+.021,c]
   },0xffffff,2);
   beam(g,x,y,z+.023,.009,h,.008,cream);
   beam(g,x,y+.018,z+.024,w,.01,.008,cream);
   beam(g,x,y-h*.5-.017,z+.004,w+.062,.023,.069,cream)
 }
 function door(g,x,y,z,w,h,paint){
   const p=group(g,'',x,y,z);
   const radius=w*.5;
   function shape(r){
     const pts=[[r,.017,.015],[r,h,.015]];
     for(let i=1;i<=12;i++){
       const a=PI*i/12;
       pts.push([r*cos(a),h+r*sin(a),.015])
     }
     pts.push([-r,.017,.015]);return pts
   }
   for(let i=0;i<7;i++){
     const x=(i-3)*w/7,t=h+sqrt(max(0,radius*radius-x*x));
     beam(p,x,t*.5,0,w/7-.001,t,.027,color(paint).clone().multiplyScalar(.716+.358*rnd()))
   }
   sweep(p,shape(radius+.008),.018,dark,0,33,8);
   sweep(p,shape(radius+.017),.007,cream,0,34,6);
   beam(p,0,.011,.026,w+.069,.031,.113,0xc88354);
   beam(p,0,-.006,.075,w+.109,.026,.114,0xbe9367);
   for(const b of [.776,.239]){
     beam(p,-w*.297,h*b,.017,w*.373,.022,.012,dark);
     oval(p,-w*.162,h*b,.025,.006,.006,.003,gold,3,7)
   }
   ring(p,0,h-.001,.019,radius*.412,.009,cream,0,18,6).rotation.x=0;
   oval(p,0,h-.001,.018,radius*.383,radius*.383,.009,0xaeded8,2,12);
   oval(p,w*.293,h*.412,.036,.014,.014,.018,gold,3,9)
 }
 function shutter(g,x,y,z,w,h,c=teal){
   beam(g,x,y,z,w,h,.026,c);
   for(let j=0;j<6;j++)beam(g,x,y-h*.371+j*h*.151,z+.014,w*.794,.008,.009,navy)
 }
 function luminaire(g,x,y,z,l=.103){
   const p=group(g,'',x,y,z);p.scale.setScalar(l/.103);
   cyl(p,0,0,0,.038,.032,.083,0xffd36b,2,10);
   cyl(p,0,-.043,0,.041,.034,.012,dark,0,12);
   cyl(p,0,.056,0,.011,.054,.039,navy,0,10);
   for(let i=0;i<4;i++){
     const a=i*PI*.5+.784;
     cyl(p,...around(a,.034,0),.004,.004,.089,wood,0,5)
   }
   oval(p,0,.082,0,.009,.013,.009,gold,3,7)
 }
 // Small arched footbridge, curved stringers and two brass lanterns.
 const spanX=.828,x0=-.311,bridge=.675;
 const plankY=t=>.358+.084*sin(PI*t);
 for(let i=0;i<13;i++){
   const t=i/12,x=x0+t*spanX,y=plankY(t);
   const c=rgb(0x945033,0xf4b958,.216+.663*rnd());
   const plank=beam(land,x,y,bridge,.066,.032,.337+.013*rnd(),c,.005);
   plank.rotation.z=.292*cos(PI*t);
   for(const side of [-1,1]){
     cyl(land,x,y+.017,bridge+.112*side,.006,.006,.009,wood,0,6);
     if(i%3===0){
       beam(land,x,y-.056,bridge+.147*side,.031,.421,.031,wood,.004);
       beam(land,x,y+.139,bridge+.147*side,.042,.021,.042,toast,.004);
       if(i%12===0&&side===(i?-1:1))luminaire(land,x,y+.201,bridge+.147*side,.096);
       else cyl(land,x,y+.151,bridge+.147*side,.008,.031,.023,0xe6b067,0,8)
     }
   }
 }
 for(const side of [-1,1]){
   for(const h of [-.047,.081,.127]){
     const rail=Array.from({length:9},(_,i)=>[x0+i*spanX/8,plankY(i/8)+h,bridge+.147*side]);
     sweep(land,rail,h<0?.032:h<.1?.007:.014,h>.1?toast:wood,0,23,7)
   }
 }
 function path(pts,n){
   const trail=new T.CatmullRomCurve3(pts.map(([x,z])=>vec(x,0,z)));
   const walk=trail.getSpacedPoints(n);
   for(let j=0;j<walk.length;j++){
     const v=walk[j],t=trail.getTangentAt(j/n),x=v.x+.013*cos(j*2),z=v.z+.019*sin(j*2.14);
     const step=rock(land,x,height(x,z)+.009,z,.109+.026*rnd(),.029,.06+.02*rnd(),
       rgb(0xa97852,0xffdd95,.342+.66*rnd()));
     step.rotation.y=Math.atan2(t.x,t.z);
     step.rotation.z=.116*sin(j*8.4)
   }
 }
 path([[-.294,.658],[-.454,.589],[-.596,.442],[-.622,.181]],5);
 path([[.491,.668],[.707,.631],[.831,.495],[.893,.326]],4);

 // The mill tapers on a stone plinth. A small timber gallery wraps the
 // upper storey below the shingles, clear of the swept path of the blades.
 const windX=-.697,windY=.267,windZ=-.368,millYaw=.217;
 const tower=group(land,'',windX,windY,windZ);
 tower.rotation.y=millYaw;
 turn(tower,0,0,0,[[0,-.128],[.433,-.128],[.458,-.072],[.451,.038],
   [.443,.122],[.414,.164],[.347,.642],[.319,.943],[.312,1.082],[0,1.082]],wall,0,52);
 ring(tower,0,.146,0,.418,.019,toast,0,57,8);
 for(let j=0;j<3;j++)for(let i=0;i<22;i++){
   const a=tau*(i+j*.5)/22;
   const rock=beam(tower,...around(a,.446-j*.007,-.064+.075*j),.128,.069,.037,rgb(0x5f4540,0xdc9563,.669*rnd()),.005);
   rock.rotation.y=a
 }
 // Individual flecks of plaster have worn through to warm brick.
 for(let i=0;i<36;i++){
   const a=tau*rnd(),h=.194+.846*rnd(),r=.433-.123*h;
   const o=beam(tower,...around(a,r,h),.042+rnd()*.066,.033,.012,pick(bricks),.004);
   o.rotation.y=a
 }
 for(let i=0;i<6;i++){
   const f=group(tower);f.rotation.y=tau*i/6;
   glass(f,0,.816,.342,.115,.183);
   for(const d of [-1,1])shutter(f,.107*d,.819,.338,.039,.197,0x3f8a81);
   if(i)glass(f,0,.367,.399,.089,.108)
 }
 door(tower,0,.076,.437,.187,.231,0x763120);
 for(const d of [-1,1]){
   const a=around(d*.758,.414,.263);
   luminaire(tower,...a,.082);
   beam(tower,a[0],a[1]-.069,a[2]-.026,.061,.021,.112,0x672b20)
 }
 cyl(tower,0,.612,0,.456,.445,.039,wood,0,52,.006);
 for(const [r,y,t,c] of [[.457,.607,.012,toast],[.443,.715,.009,wood],[.346,.946,.021,wood],[.386,1.048,.033,dark],[.42,1.073,.015,cream]]){
   ring(tower,0,y,0,r,t,c,0,61,7)
 }
 for(let i=0;i<24;i++){
   const a=i*PI/12;
   cyl(tower,...around(a,.442,.667),.008,.009,.104,toast,0,6);
   if(i%2===0)stick(tower,around(a,.356,.476),around(a,.443,.597),.014,.017,wood,0,6)
 }
 // Staggered rows of curved terracotta shingles covering a bell-shaped cap.
 const radiusRoof=u=>.449*(1-u)**1.237+.039*sq(sin(u*PI))+.021;
 for(let j=0;j<7;j++){
   const count=30-3*j;
   for(let i=0;i<count;i++){
     const a=(i+j*.5)*tau/count,cn=rgb(0x98271a,0xff6641,.186+.724*rnd());
     patch(tower,3,4,(u,v)=>{
       const h=(j+u*1.21)/7,b=a+1.041*(v-.5)*tau/count;
       const r=radiusRoof(min(1,h))+.018*(1-u)+.011*sin(PI*v)-.003*sq(u);
       return [...around(b,r,1.092+.461*h-.013*bell(v)*(1-u)),cn.clone().multiplyScalar(.651+.311*bell(v)+.079*cos(3.58*u))]
     },0xffffff,0,true)
   }
 }
 turn(tower,0,1.083,0,[[0,-.017],[.477,-.017],[.482,.002],...Array.from({length:15},(_,i)=>[max(.003,radiusRoof(i/14)-.022),.46*i/14]),[0,.472]],0x973424,0,45);
 ring(tower,0,1.091,0,.479,.013,red,0,54);
 cyl(tower,0,1.554,0,.023,.061,.14,toast,0,16);
 oval(tower,0,1.657,0,.043,.061,.043,gold,3,16);
 const gear=group(root,'Gearbox',windX,windY,windZ);gear.rotation.y=millYaw;
 const mill=group(gear,'Mill',0,1.113,.586);
 Object.assign(mill.userData,{night:'NightMill',relight:twilight});
 stick(tower,[0,1.113,.121],[0,1.113,.59],.082,.046,dark,1);
 for(let i=0;i<4;i++){
   const sail=group(mill);sail.rotation.z=i*PI/2;
   const tip=.866;
   beam(sail,0,.447,0,.031,.879,.041,0x7c371e,.005);
   for(let j=0;j<8;j++){
     const a=.293+.0789*j;
     beam(sail,.066,a,0,.195,.012,.017,wood,.002);
     if(j===0||j===7)beam(sail,.07,a+.014,.011,.18,.007,.011,0xe4944b)
   }
   beam(sail,.157,.572,-.001,.013,.56,.014,wood);
   // Canvas bellies between spars and has a double stripe near the tips.
   for(let j=0;j<7;j++){
     patch(sail,4,6,(u,v)=>{
       const puff=.018*bell(u)*bell(v);
       const c=rgb(j===5||j===6&&u<.34?0xbb3321:0xf5da9b,j===5||j===6&&u<.34?0xed6043:0xfff8db,.573+.391*bell(v));
       return [.013+.137*v,.299+.079*j+.069*u,.004+.021*v+puff,c]
     },0xffffff,0,true)
   }
   for(const j of [0,1]){
     sweep(sail,[[0,.149,.003],[.083,.227,.002],[.155,.295+j*.017,0]],.0032,toast,0,7,5)
   }
   for(const q of [.147,.274,tip])cyl(sail,0,q,0,.023,.023,.036,gold,3,9)
 }
 for(const [r,h,z,c] of [[.128,.043,.019,wood],[.103,.037,.039,red],[.057,.051,.077,gold]]){
   cyl(mill,0,0,z,r,r,h,c,c===gold?3:0,26,.005).rotation.x=PI/2
 }
 oval(mill,0,0,.097,.032,.032,.016,0xffdd63,3,16);
 for(let i=0;i<6;i++){
   const a=tau*i/6;
   oval(mill,.076*sin(a),.076*cos(a),.061,.009,.009,.009,cream,0,7)
 }

 // The cottage is a timber-framed gable house. Eaves, battens, ridge
 // caps and curved pantiles are distinct silhouettes when seen from above.
 const cabin=group(land,'',.879,.381,.033);
 cabin.rotation.y=-.429;
 for(const d of [-1,1])for(const q of [-1,1]){
   beam(cabin,.271*d,-.08,.236*q,.081,.24,.073,dark,.005);
   beam(cabin,.334*d,.25,.245*q,.042,.468,.047,wood,.004)
 }
 beam(cabin,0,.004,0,.795,.086,.673,wood,.014);
 beam(cabin,0,.032,0,.826,.026,.691,toast,.007);
 beam(cabin,0,.249,0,.671,.431,.521,wall,.012);
 for(const d of [-1,1]){
   for(let i=0;i<11;i++){
     const w=.674-.061*i;
     beam(cabin,0,.473+i*.034,d*.25,w,.039,.045,
       i%2?0xffd195:0xffdeaa,.003)
   }
   beam(cabin,0,.474,.27*d,.734,.044,.029,wood,.006);
   beam(cabin,0,.648,.265*d,.04,.346,.036,toast,.004);
   const e=group(cabin);e.rotation.y=d*PI*.5;
   glass(e,0,.273,.344,.196,.193);
   beam(e,0,.073,.363,.571,.041,.034,toast,.004);
   for(const a of [-1,1])shutter(e,.154*a,.278,.334,.068,.218);
   beam(e,0,.434,.35,.604,.041,.056,wood,.006);
   for(let i=0;i<5;i++){
     const t=-.212+i*.106;
     board(e,[t,.376,.357],[t,.441,.413],.029,.029,0xa64c23)
   }
   const f=group(cabin);if(d<0)f.rotation.y=PI;
   const wreath=ring(f,0,.601,.286,.076,.016,cream,0,22);
   wreath.rotation.x=0;
   ring(f,0,.601,.294,.059,.009,wood,0,22).rotation.x=0;
   oval(f,0,.601,.292,.056,.056,.011,0x88dcdd,2,17);
   beam(f,0,.601,.305,.109,.009,.011,ink);
   beam(f,0,.601,.305,.009,.108,.011,ink);
   if(d>0){
     door(f,-.165,.041,.272,.161,.217,teal);
     glass(f,.133,.254,.268,.156,.164);
     for(const q of [-1,1])shutter(f,.136+.124*q,.254,.275,.042,.181,red);
     luminaire(f,-.022,.352,.304,.073)
   }else{
     for(const q of [-1,1])glass(f,q*.151,.241,.269,.159,.217)
   }
   // Window boxes full of geraniums.
   const p=group(e,'',0,.132,.394);
   beam(p,0,0,0,.296,.057,.086,0x813b23,.003);
   for(const h of [-.017,.018])beam(p,0,h,.043,.314,.021,.012,0xd18639);
   for(let i=0;i<13;i++){
     const x=-.136+i*.022,h=.047+.024*rnd();
     oval(p,x,h-.029,.01,.029,.027,.038,0x417527,0,7);
     oval(p,x,h,.014,.018,.023,.018,i%3?0xe13730:0xffb446,0,8)
   }
 }
 for(let d of [-1,1]){
   const roof=group(cabin,'',0,.864,0);roof.rotation.z=-d*.796;
   beam(roof,d*.284,-.016,0,.596,.049,.714,navy,.003);
   for(let row=0;row<6;row++)for(let i=0;i<11;i++){
     const hue=rnd();
     patch(roof,4,5,(u,v)=>{
       const w=.0934*(row+u*1.192);
       const h=.011+.016*u+.021*bell(v,.681)-.004*sq(2*u-1);
       const c=rgb(0x0f5b64,0x39ad9e,hue*.712+.266*u).multiplyScalar(.823+.152*bell(v)+.123*u);
       return [d*w,h,(i+v-5.5)*.065,c]
     },0xffffff,0,d>0)
   }
   for(const side of [-1,1]){
     beam(roof,d*.287,.009,side*.363,.638,.047,.044,cream,.005);
     beam(roof,d*.3,-.023,side*.373,.632,.026,.046,0x99401e,.005);
     oval(roof,d*.576,.007,side*.387,.013,.013,.009,gold,3,7)
   }
   beam(roof,d*.581,.01,0,.038,.063,.793,navy,.012);
   const gutter=group(roof,'',d*.606,.028,0);
   cyl(gutter,0,0,0,.023,.023,.763,0x267972,0,12).rotation.x=1.571
 }
 for(let i=0;i<10;i++){
   const ridge=cyl(cabin,0,.884,-.342+i*.076,.042,.037,.089,i%2?0x1a6063:teal,0,12);
   ridge.rotation.x=1.571
 }
 // A corbelled brick chimney and tiny iron spark cap.
 const chimney=group(cabin,'',.241,.698,-.211);
 for(let j=0;j<8;j++){
   const w=.119+(j===5||j===7?.033:0);
   beam(chimney,0,-.122+j*.048,0,w,.046,w*1.093,pick(bricks),.004);
   if(j===7)beam(chimney,0,-.096+j*.048,0,.093,.019,.094,dark,.003)
 }
 for(const side of [-1,1])beam(chimney,.039*side,.287,0,.011,.116,.014,ink);
 cyl(chimney,0,.361,0,.016,.102,.066,dark,0,9);
 // Porch with narrow weathered planks and a pair of railings.
 const porch=group(cabin,'',-.143,.019,.411);
 for(let i=0;i<6;i++)beam(porch,(i-2.5)*.063,0,0,.062,.044,.221,i%2?toast:0xa86a39,.004);
 for(let i=0;i<2;i++)beam(porch,0,-.039-.044*i,.136+.042*i,.304,.053,.097,toast,.004);
 for(const side of [-1,1]){
   beam(porch,.173*side,.023,.072,.031,.237,.03,wood);
   beam(porch,.173*side,.116,0,.037,.03,.23,cream,.003);
   beam(porch,.173*side,.116,.073,.045,.037,.043,teal,.004)
 }
 // Pennant sewn with a gold border and a small sunburst.
 const mastX=.784,mastZ=.11;
 cyl(land,mastX,1.418,mastZ,.009,.014,.479,wood,0,11);
 oval(land,mastX,1.666,mastZ,.019,.03,.019,gold,3,13);
 flag.position.set(mastX,1.612,mastZ);
 patch(flag,22,11,(u,v)=>{
   const x=u*.398,y=-v*.164*(1-u)-.104*u;
   const z=.061*sin(u*6.23)*u+.018*cos(v*3.05+2*u);
   const edge=abs(2*v-1);
   const base=rgb(0xb82118,0xff5c37,.44+.47*cos(5.3*u-v));
   base.lerp(color(0xffcb50),fade(.751,1.01,edge));
   if(dist(x-.082,y+.094)<.031)base.set(0xffdc8d);
   return [x,y,z,base]
 },0xffffff,0,true);
 const chimneyTop=vec(.241,1.061,-.211).applyEuler(cabin.rotation).add(cabin.position);
 const smokePuffs=[];
 for(let i=0;i<6;i++){
   const p=group(root,'Puff'+i);
   const mat=vapor(root,0xffffff,.324,true);
   k.cluster(p,[[0,0,0,.071,.071,.077],[.044,.018,0,.062,.073,.066],[-.021,.058,0,.064,.063,.053]],
     (x,y,z)=>[rgb(0xb2ccd7,0xfff7e3,.5+y*3.9),.68+.18*cos(38*x)+.137*sin(84*y)],mat,24,14);
   smokePuffs.push(p)
 }

 // Folded slate ribs push out of the rounder stone base. A few pieces
 // broke loose and hover under the lip of the island.
 for(let j=0;j<29;j++){
   const a=2.399963*j;
   const r=.741+.274*rnd(),[x,z]=shore(a,r);
   if(z>.86&&abs(x-.083)<.321)continue;
   const slab=group(land,'',x,-.177-(1.-r)*1.784,z);slab.rotation.y=a;
   const w=.118+.166*rnd(),h=.249+.369*rnd(),d=.15+.129*rnd();
   const phase=tau*rnd();
   const face=patch(slab,19,12,(u,v)=>{
     const az=u*tau;
     const square=q=>Math.sign(q)*pow(abs(q),.473);
     const shoulder=.8+.123*cos(4*az+phase);
     const body=.189+.713*fade(0,.28,v)+.187*fade(.16,.87,v)-.789*fade(.796,1,v);
     const scale=body*(.911+.123*sin(3*az+2*v+phase)+.059*cos(5*az+2.9*v));
     const y=h*(2*v-1)+.091*cos(az+phase)*bell(v);
     const t=.35+.138*sin(az*2+phase)+.359*v+.139*rnd();
     const c=rgb(0x2c2840,0x998170,t);
     c.lerp(color(0xcd9768),.431*fade(.934,1.,cos(v*15.47+.637*sin(az+phase))));
     const width=square(sin(az))*w*scale;
     return [width+.09*sin(phase)*v,y,d*square(cos(az))*scale-(1.-v)*h*.839+.011*shoulder,c]
   },0xffffff);
   smoothJoin(face,19,12)
 }
 // Moss and hanging heart-shaped leaves sit on the crest of each ledge.
 function leafBlade(g,a,size,spread,pitch,shade,twist=.0){
   const blade=group(g);blade.rotation.set(pitch,a,twist,'YXZ');
   patch(blade,5,2,(u,v)=>{
     const t=2*v-1,w=size*spread*bell(pow(u,.817));
     const raised=w*(.296-.486*abs(t));
     return [t*w,raised+size*(.126*bell(u)-.179*u*u),u*size,
       rgb(0x11442c,shade,.352+.431*u+.181*(1-abs(t)))]
   },0xffffff)
 }
 function vine(a,len,start){
   const [x,z]=shore(a,1.009),n=10+Math.round(len*8);
   const y=height(x,z);
   const p=group(land,'',x,y,z);p.rotation.y=a;
   const path=u=>[.091*sin(u*5.139+start)-.041*cos(8.71*u+start),
      .056-len*u,.059+.088*sin(u*4.51+.3)-.136*u*u];
   sweep(p,Array.from({length:9},(_,i)=>path(i/8)),u=>.017-.011*u,0x386332,0,18,6);
   for(let j=0;j<n;j++){
     const u=j/n,h=group(p,'',...path(u)),len=.067+.096*(1-u)*(.456+.544*rnd());
     const c=rgb(0x389440,0xc1d344,rnd());
     leafBlade(h,(j%2?-1:1)*(.943+.172*rnd()),len,.379,.44+.431*rnd(),c,(j%2?-1:1)*.73)
   }
 }
 for(let j=0;j<63;j++){
   const a=(j+.076)*tau/63,[x,z]=shore(a,.966);
   if(z>.91&&abs(x-.097)<.281)continue;
   const y=height(x,z),l=.081+.107*rnd();
   rock(land,x,y-.036,z,l,.041+.077*rnd(),l*.916,(p,q,r)=>{
     const hue=.378+.168*sin(9.3*p+q*4.606)+.328*q+.134*r;
     return rgb(0x195f36,0xaac942,hue)
   });
   if(j%4===1||j%13===2)vine(a,.348+.836*rnd(),j*.939);
   if(j%3===0){
     const tuft=group(land,'',x,y+.046,z);
     for(let i=0;i<6;i++)leafBlade(tuft,i*2.399,l*(.673+.47*rnd()),.244,-.93*rnd(),0xaad340)
   }
 }
 // The back of the island has a little spring and a grove of wind-swept trees.
 for(let i=0;i<11;i++){
   const a=-1.44+2.373*i/10;
   const x=.219+.347*sin(a),z=-.737-.284*cos(a);
   boulder(land,x,height(x,z)+.022,z,.073+.074*rnd(),.086+.148*rnd(),.091,0x9fad8d)
 }
 // A field of daisies, poppies and cornflowers, only on grassy ground.
 function inPath(x,z){
   if(z>.453&&abs(x-.101)<.479&&z<.853)return true;
   if(z>-.036&&z<.756&&x<-.23&&abs(x+.679-.466*z)<.191)return true;
   if(dist(x+.693,z+.363)<.483)return true;
   if(x>.44&&x<1.302&&z>-.431&&z<.67)return true;
   const [mid,w]=river(z);
   return z>-.946&&abs(x-mid)<w+.041
 }
 function flowers(g,x,y,z,b){
   const count=3+Math.floor(3*rnd());
   for(let i=0;i<count;i++){
     const a=i*2.4+.224*sin(i*4.19),r=i===0?0:.046+.041*rnd();
     const h=.052+.066*rnd();
     const p=group(g,'',x+r*sin(a),y+h,z+r*cos(a));
     stick(p,[-.012,-h-.027,.01],[0,0,0],.003,.002,0x708232,0,4);
     const c=b||pick([0xfff2bf,0xff7137,0xffbf23,0xe34e2f,0xfff0dc,0xff9a89]);
     p.rotation.y=a;
     const petals=patch(p,15,2,(u,v)=>{
       const l=tau*u,r=v*.025*(.867+.23*cos(l*5.));
       return [r*sin(l),.013*v+.008*sq(v)*cos(l*5.)+.009*v*sin(l),r*cos(l),rgb(0xfb9615,c,1.68*v)]
     },0xffffff,0,true);
     smoothJoin(petals,15,2)
   }
 }
 for(let i=0;i<589;i++){
   const a=i*2.399963,r=.957*sqrt(rnd()),[x,z]=shore(a,r);
   if(inPath(x,z))continue;
   const y=height(x,z);
   const l=.024+.071*rnd();
   for(let j=0;j<4;j++){
     const b=2.39*j+a,d=.273+.636*rnd(),t=.008+.009*rnd();
     patch(land,2,1,(u,v)=>{
       const bend=l*u*u*d,w=(v-.5)*t*(1-.967*u);
       return [x+bend*sin(b)+w*cos(b),y-.011+l*u*(1.12-.341*u),z+bend*cos(b)-w*sin(b),rgb(0x39712a,0xc4d746,u)]
     },0xffffff)
   }
   if(i%13===0)flowers(land,x,y,z,i%2?0xfff7cd:null)
 }
 function tuft(g,x,y,z,r,c){
   const bud=rock(g,x,y,z,r*.963,r*.868,r,(p,q,r)=>{
     const sparkle=.128*sin(8.2*p-5.6*q)+.103*cos(5.96*r+2.3*q);
     return rgb(0x10492b,c,.496+.376*q+.129*r+sparkle)
   });
   bud.rotation.z=.211*sin(x*24+y)
 }
 const treetop=group(root,'TreeTop',-.041,1.195,-.823);
 Object.assign(treetop.userData,{night:'TreeNight',relight:twilight});
 sweep(land,[[-.03,.18,-.821],[.017,.536,-.762],[-.079,.917,-.829],[-.041,1.195,-.823]],
   (u,a)=>.089*(1-.621*u)*(.936+.19*sin(a*5)),(u,a)=>rgb(0x40211c,0x9a562b,.5+.29*sin(6*a+2.946*u)),0,19,13);
 for(let i=0;i<27;i++){
   const a=i*2.4,b=1.-(i+.5)/27*1.61,r=.442*sqrt(1.-b*b),x=r*sin(a),z=.842*r*cos(a),y=.419*b-.118*abs(x);
   if(i<22)stick(treetop,[0,-.169,.016],[x,y,z],.032,.009,wood,0,6);
   const shade=rgb(0x449c47,0xc4dc49,.187+.26*b+.391*rnd());
   const size=.109+.114*rnd();
   tuft(treetop,x,y,z,size,shade);
   for(let j=0;j<12;j++){
     const d=a+j*2.399,h=group(treetop,'',x+size*.698*sin(d),y+size*(j<6?.623:.183),z+size*.697*cos(d));
     leafBlade(h,d,.097+.073*rnd(),.341,-.417+.993*rnd(),rgb(shade,0xbdd742,.226),.729*sin(d))
   }
 }
 // Smaller pines and fruiting shrubs are kept clear of the rotating mill.
 for(const [x,z,h] of [[-1.252,.316,.552],[-.99,.64,.477],[-1.261,-.352,.39],[1.253,-.443,.527],
   [.877,-.838,.612],[.631,-.971,.446],[-.73,-.921,.581],[-.408,-1.098,.371],[1.264,.328,.292]]){
   const y=height(x,z);
   cyl(land,x,y+h*.421,z,.011,.03,h,wood,0,7);
   for(let i=0;i<3;i++){
     const base=y+h*(.163+i*.201);
     const pine=patch(land,15,6,(u,v)=>{
       const a=u*tau;
       const r=h*(.311-.052*i)*(.026+.974*pow(1-v,.977))*(.94+.118*cos(5*a+i));
       const c=rgb(0x11523c,0x91c545,.239+.32*v+.115*i+.15*cos(5*a+i));
       return [x+r*sin(a),base+.509*h*v+.022*sin(5*a)*(1.-v),z+r*cos(a),c]
     },0xffffff);
     smoothJoin(pine,15,6)
   }
 }
 for(const [x,z] of [[.743,.778],[-.479,.878],[.507,.871],[1.031,.576],[-1.161,.05],[-.7,.792],[-.294,-.831]]){
   const y=height(x,z);
   for(let i=0;i<6;i++){
     const a=i*2.3999,sz=.073+.041*rnd();
     tuft(land,x+.119*sin(a),y+.04+.04*cos(a+1.45),z+.089*cos(a),sz,0x93c93d)
   }
   flowers(land,x,y+.12,z)
 }

 // Pearl and opal across the cloud banks. A single soft union gives a
 // continuous contour instead of a row of intersecting white spheres.
 const mist=group(root,'Mist');
 const clouds=[
   [.491,-.951,1.464,.971],[1.429,-.486,1.771,.862],[3.414,-.71,1.486,.91],[4.597,-.469,1.724,.716]
 ];
 const bank=[
   [0,-.016,0,.308,.111,.146],[-.149,.012,0,.134,.136,.131],
   [.061,.045,-.004,.153,.179,.146],[.192,-.002,.021,.158,.109,.121],
   [-.181,-.012,.041,.146,.079,.141],[-.053,.023,.096,.124,.096,.119]
 ];
 function fog(parent,x,y,z,sz,a,opacity){
   const g=group(parent,'',x,y,z);
   g.scale.set(sz,.839*sz,sz);g.rotation.y=a;
   k.cluster(g,bank,(x,y,z)=>{
     const light=fade(-.121,.174,y-.159*x+.114*z);
     const c=rgb(0x76a1c6,0xf1fbff,.26+.74*light);
     const alpha=.318+.65*fade(-.108,.081,y+.03*sin(17*x));
     return [c,alpha]
   },vapor(g,0xffffff,opacity,false),58,26,.377)
 }
 for(const [a,y,r,l] of clouds)fog(mist,...around(a,r,y),l,a,.842);
 // Swirling birds turn tangentially to their orbit. A primary feather tip
 // can never reach the rim of the windmill, even at maximum extension.
 const birds=group(root,'Gulls'),flock=[];
 for(let j=0;j<3;j++){
   const a=-.331+j*.354;
   const p=group(birds,'Gull'+j,...around(a,1.761,1.619+.141*sin(j*3.891)));
   p.rotation.y=a+PI*.5;
   p.scale.setScalar(j===1?1.09:.861);
   const pearl=0xfff8e7;
   oval(p,0,0,.006,.026,.028,.084,pearl,0,15);
   oval(p,0,.019,.071,.023,.024,.026,pearl,0,14);
   for(const side of [-1,1]){
     oval(p,side*.019,.024,.079,.004,.004,.004,0x132034,0,8);
     const tail=oval(p,.013*side,.006,-.078,.021,.007,.051,0xc4d6dc,0,12);
     tail.rotation.y=side*-.282;tail.rotation.x=.11
   }
   stick(p,[0,.014,.083],[0,.009,.124],.012,.003,gold,0,8);
   const wings=[];
   for(const side of [-1,1]){
     const wing=group(p,(side<0?'Port':'Starboard')+j,.014*side,.008,.012);
     wings.push(wing);
     patch(wing,19,5,(u,v)=>{
       const a=v*2-1,w=.034*bell(u,.491)+.01*(1-u);
       const c=rgb(0xd1e4ea,0xfffef9,.49+.422*v);
       c.lerp(color(0x304453),fade(.588,.931,u+.063*cos(14.*v)));
       const y=.057*bell(u,.82)-.012*u+.011*(1-a*a)*bell(u);
       return [side*.207*u,y,-.065*u*u+w*a,c]
     },0xffffff,0,side>0);
     for(let f=0;f<4;f++){
       const x=.157+.011*f;
       const o=oval(wing,side*x,.015+.011*(3-f),-.072+.009*f,.007,.003,.028,0x465867,0,8);
       o.rotation.y=-side*.906;o.rotation.z=-side*.54
     }
   }
   flock.push({p,wings,a})
 }
 // At night the moon hangs behind the roof. Soft layered glows around
 // the bridge lights, the moon and the fireflies are true transparent shells.
 const lunar=group(lanterns,'',.653,1.996,-.597);
 const moon=patch(lunar,54,29,(u,v)=>{
   const a=u*tau,b=v*PI,x=sin(a)*sin(b),y=-cos(b),z=cos(a)*sin(b);
   const spot=sin(8*x+.31)*cos(y*10.3)+.634*cos(7*z-.44)*sin(14*y+3*x);
   const c=rgb(0xffbc58,0xfff5bd,.868+.138*y-.256*fade(.436,1.21,spot));
   return [x*.196,y*.196,z*.196,c]
 },0xffffff,2);
 smoothJoin(moon,54,29,true,true);
 k.aura(lunar,0,0,0,.421,0xffcc6d,.434,.475,17,22);
 for(const [x,y,z] of [[-.311,.561,.822],[.517,.559,.528],[-.502,.572,-.077],[.773,.726,.315],
   [.884,.636,.451],[1.223,.734,.16],[-.623,1.07,-.019]]){
   k.aura(lanterns,x,y,z,.264,0xff9731,.293,.113,8,11)
 }
 const fireflies=[];
 for(let j=0;j<12;j++){
   const p=group(lanterns,'Firefly'+j);
   oval(p,0,0,0,.014,.014,.014,j%3?0xffed71:0xcafa88,2,8);
   k.aura(p,0,0,0,.082,0xffdc4e,.396,.147,5,8);
   fireflies.push(p)
 }
 for(let i=0;i<12;i++){
   const a=i*2.4;
   if(i===3||i===8||i===11)continue;
   const p=group(lanterns,'',1.374*sin(a),1.793+.329*sin(4.263*i),1.196*cos(a));
   const r=.021+.028*rnd();
   for(let j=0;j<3;j++){
     const b=oval(p,0,0,0,.007,j===0?r*1.32:r*.807,.007,0xffe2a5,2,9);
     if(j===1)b.rotation.z=PI*.5;
     if(j===2)b.rotation.x=PI*.5
   }
 }

 return {
   fps:24,tap(){s.night=!s.night},
   draw(t){
     const night=!!s.night;
     changeLight(night);
     mill.rotation.z=-t*.856;
     treetop.rotation.z=.042*sin(2.43*t);
     flag.rotation.y=.283*sin(4.736*t);flag.rotation.z=.077*cos(4.26*t);
     smokePuffs.forEach((p,i)=>{
       const u=(t*.426+i/6)%1;
       p.position.copy(chimneyTop).add(vec(.357*u*u,.519*u,.088*u+.032*u*sin(t*3.1+i)));
       p.scale.setScalar(.013+bell(u)*(.429+1.273*u))
     });
     lanterns.visible=night;flag.visible=!night;
     scene.background.set(night?0x122441:0x6394a4);
     mist.rotation.y=.056*t;
     birds.rotation.y=.279*t;
     for(const [i,{p,wings,a}] of flock.entries()){
       const q=7.638*t+i*2.236;
       p.position.y=1.619+.141*sin(i*3.891)+.061*sin(t*1.768+i)+.016*cos(q);
       p.rotation.set(.079*sin(q*.473),a+PI*.5,.123*sin(t*2.11+i),'YXZ');
       wings[0].rotation.z=-.346*sin(q);
       wings[1].rotation.z=.346*sin(q)
     }
     for(const [i,p] of fireflies.entries()){
       const a=i*2.399+t*.136;
       p.position.set(1.338*sin(a)+.122*sin(i+t),.534+.183*sin(i*2.222+t*1.64),1.037*cos(a));
       p.scale.setScalar(.132+.896*sq(.5+.5*cos(2.493*t+3.187*i)))
     }
     spray.forEach((p,i)=>{
       const u=(t*(.638+i%3*.101)+i*.371)%1;
       p.position.set(.097+.168*sin(2.381*i),.145-1.591*u*u,1.353+.173*u+.017*sin(3*i));
       p.scale.setScalar(.02+bell(u)*(.654+.141*(i%4)))
     });
     orbit([0,.315,0],max(7.131,7.273/view.aspect),view.yaw+.269,.211+view.pitch,36)
   }
 }
};
