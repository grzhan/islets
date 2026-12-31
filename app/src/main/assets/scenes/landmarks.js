// Landmarks share a silhouette and paint between the full flower island
// and the miniature on the horizon. All joints pivot in model space.
function flowerLandmark(k,base,kind,paint,far=false){
 const {group,box,cyl,turn,oval,ring,stick,arc,patch,smoothJoin,rgb,
        tau,PI,cos,sin,clamp,max,pow}=k;
 const palettes=[[0xef613e,0x933528],[0x139f8d,0x03585c],[0x3897dd,0x234782],
   [0xee543a,0x8a2a35],[0x4065cb,0x262357],[0xb577ed,0x6030a8]];
 const [color,dark]=palettes[paint]||palettes[0];
 const cream=0xffe6ad,milk=0xfff8da,gold=0xffbc37,wood=0x9f4b22,black=0x293458;
 const count=far?12:38;
 const shape=group(base,'Landmark');
 let action=-50;
 let animate=()=>{};
 function band(p,r,y,w,c=gold,g=3){
   return ring(p,0,y,0,r,w,c,g,far?12:42)
 }
 function door(r){
   const p=group(shape,'',0,.043,r);
   p.rotation.x=-.127;
   for(const [z,w,c] of [[0,.358,wood],[.012,.296,dark],[.021,.245,color]]){
     box(p,0,.177,z,w,.358,.088,c,0,.014);
     oval(p,0,.35,z,w/2,w/2,.045,c,0,14)
   }
   if(far)return;
   for(let i=-1;i<=1;i++)box(p,i*.061,.174,.069,.008,.336,.009,dark,0,0);
   oval(p,-.069,.205,.083,.026,.026,.021,gold,3,9);
   for(let i=0;i<3;i++)box(shape,0,.081-.029*i,r+.095+i*.092,.526+i*.097,.075,.134,
     i===0?0xe7995c:0xffd59a,0,.02)
 }
 function panes(radius,y,n,offset=0,rad=.093){
   if(far)return;
   for(let i=0;i<n;i++){
     const a=offset+tau*i/n;
     const window=group(shape,'',radius*sin(a),y,radius*cos(a));
     window.rotation.y=a;
     oval(window,0,0,0,rad,rad,.043,black,1,14);
     ring(window,0,0,.023,rad,.019,gold,3,21).rotation.x=0;
     for(let j=0;j<2;j++)box(window,0,0,.042,.014,rad*2,.013,cream,1,0).rotation.z=j*PI/2;
   }
 }
 function turret(y,r,h){
   const cap=group(shape,'',0,y,0);
   turn(cap,0,0,0,[[0,-.051],[r,-.051],[r,.016],[.88*r,.074],[.68*r,h*.43],
     [.29*r,h*.89],[.101*r,h],[0,h]],color,1,count);
   band(cap,r,.006,.029,dark,1);
   if(!far){
     for(let i=0;i<10;i++){
       const a=i*tau/10;
       arc(cap,[[r,.02],[r*.654,h*.49],[r*.241,h*.929],[.013,h]]
         .map(([d,z])=>[sin(a)*d,z,cos(a)*d]),.012,dark,1,9,5)
     }
     band(cap,r*.703,.411*h,.018,color,1)
   }
   oval(cap,0,h+.036,0,.064,.068,.064,gold,3,14);
   return cap
 }
 if(kind===1){
   // The four sails share a spindle just clear of the eaves.
   shape.rotation.y=.24;
   cyl(shape,0,.786,0,.357,.568,1.575,milk,0,count);
   band(shape,.559,.075,.062,wood,1);
   band(shape,.488,.593,.027,color,1);
   band(shape,.41,1.182,.026,dark,1);
   panes(.446,.854,6);panes(.382,1.388,6,.48,.068);
   door(.554);
   turret(1.595,.529,.531);
   if(!far){
     for(let i=0;i<12;i++){
       const a=(i+.5)*tau/12;
       stick(shape,[.49*sin(a),.618,.49*cos(a)],[.415*sin(a),1.172,.415*cos(a)],.013,.017,wood,0,6)
     }
     cyl(shape,0,.61,0,.606,.537,.053,wood,0,42)
   }
   const axle=group(shape,'MillAxle',0,1.579,.65);
   stick(shape,[0,1.579,.199],[0,1.579,.689],.108,.091,wood,0,12);
   for(let i=0;i<4;i++){
     const wing=group(axle);
     wing.rotation.z=i*PI/2;
     box(wing,0,.544,0,.053,1.107,.05,wood,1,.007);
     box(wing,.103,.671,.008,.194,.797,.034,milk,0,.005);
     box(wing,.108,.974,.027,.182,.113,.015,color,1,.003);
     if(!far){
       for(let j=0;j<=5;j++)box(wing,.104,.269+j*.16,.028,.21,.02,.024,j===4?gold:wood,1,.003);
       box(wing,.202,.67,.022,.024,.822,.02,wood,0,0)
     }
   }
   oval(axle,0,0,.048,.145,.145,.112,dark,1,18);
   oval(axle,0,0,.128,.104,.104,.083,gold,3,18);
   animate=(t,q,d)=>{axle.rotation.z=-.53-.638*t-d*PI*2}
 }
 else if(kind===2){
   shape.rotation.y=-.31;
   const radius=y=>.501-.124*y;
   for(let i=0;i<5;i++){
     const y=i*.329;
     cyl(shape,0,y+.164,0,radius(y+.329),radius(y),.33,i%2?milk:color,0,count)
   }
   cyl(shape,0,.07,0,.52,.585,.144,dark,0,count);
   band(shape,.444,.356,.016,cream,1);
   panes(.374,.913,5,.74,.078);
   panes(.332,1.398,4,.097,.068);
   door(.501);
   turn(shape,0,1.646,0,[[.21,-.121],[.348,-.106],[.386,-.069],[.514,-.037],[.518,.023],[0,.031]],dark,1,count);
   band(shape,.519,1.665,.023);
   const tower=group(shape,'',0,1.697,0);
   const light=group(tower,'LightPrism',0,.211,0);
   oval(light,0,0,0,.219,.219,.219,0xffeb8d,2,20);
   for(let i=0;i<10;i++){
     const a=i*tau/10;
     cyl(tower,.246*sin(a),.209,.246*cos(a),.017,.019,.445,dark,1,6);
     if(!far)cyl(tower,.469*sin(a),.088,.469*cos(a),.013,.013,.197,dark,1,6)
   }
   for(const y of [.193,.093])band(tower,.469,y,.012,dark,1);
   turret(2.157,.393,.313);
   band(shape,.365,2.119,.019);
   const rays=group(shape,'BeaconBeam',0,1.908,0);
   rays.userData.skipShadow=true;
   if(!far){
     for(const dir of [-1,1]){
       for(let i=0;i<5;i++){
         const h=.058*(i-2);
         stick(rays,[dir*.285,h*.31,0],[dir*(1.632-.146*Math.abs(i-2)),h*1.48,0],
           .015,.006,i%2?0xffcb32:0xffef83,2,6)
       }
       for(let i=0;i<6;i++){
         const c=i%2?0xfff0a4:gold;
         oval(rays,dir*(1.34+i*.145),.183*sin(4*i),0,.025,.045,.025,c,2,8)
       }
     }
   }
   animate=(t,q,d)=>{
     const burst=sin(PI*d);
     rays.visible=burst>.001;
     rays.scale.setScalar(.56+.457*burst);
     rays.rotation.y=.106+tau*d;
     light.scale.setScalar(.868+.139*cos(2.65*t)+.389*burst)
   }
 }else if(kind===3){
   const flight=group(shape,'BalloonEnvelope');
   const cloth=patch(flight,far?48:112,far?18:40,(u,v)=>{
     const a=u*tau,h=-cos(v*PI);
     const rib=.5+.5*cos(12*a);
     const w=.735*sin(v*PI)*(1+.2*h)*(1-.047*pow(rib,3));
     const line=max(0,1-Math.abs(h-.012)*15);
     const stripe=Math.floor(u*12)%2===1;
     const tint=rgb(stripe?cream:dark,stripe?milk:color,.43+.38*max(0,h)+.26*(1-rib));
     tint.lerp(k.color(gold),line);
     return [w*sin(a),1.506+h*.836,w*cos(a),tint]
   },0xffffff,1);
   smoothJoin(cloth,far?48:112,far?18:40,true,true);
   for(let i=0;i<12;i++){
     const a=tau*i/12;
     if(!far){
       const points=[];
       for(let j=2;j<16;j++){
         const b=j*PI/16,w=.703*sin(b)*(1-.2*cos(b));
         points.push([w*sin(a),1.506-.836*cos(b),w*cos(a)])
       }
       arc(flight,points,.009,gold,3,21,5)
     }
     if(i%2===0)stick(flight,[.219*sin(a),.335,.219*cos(a)],[.413*sin(a),.885,.413*cos(a)],.012,.013,wood,0,6)
   }
   cyl(flight,0,.213,0,.229,.168,.261,0xcd7531,0,12);
   for(let i=0;i<4;i++)band(flight,.176+i*.016,.121+i*.067,.019,gold,1);
   band(flight,.23,.338,.025,dark,1);
   cyl(flight,0,.676,0,.228,.174,.123,color,1,18);
   band(flight,.188,.628,.018);
   oval(flight,0,2.349,0,.116,.049,.116,gold,3);
   const flame=group(flight,'BalloonBurner',0,.569,0);
   oval(flame,0,0,0,.078,.123,.078,0xffc951,2,12);
   cyl(shape,0,.032,0,.56,.623,.064,0xbc702f,0,24);
   band(shape,.558,.081,.021);
   animate=(t,q,d)=>{
     const lift=sin(PI*d);
     flight.position.y=.081+.058*sin(1.572*t)+.271*lift;
     flight.rotation.z=.048*sin(1.21*t)+.077*lift;
     flight.rotation.y=.38*t+.58*lift;
     flame.scale.setScalar(.459+.413*lift+.118*sin(t*5))
   }
 }
else{
   turn(shape,0,0,0,[[0,.01],[.718,.01],[.719,.1],[.549,.131],[.428,.234],[.256,.279],
     [.124,.407],[.076,.45],[.062,1.418]],dark,1,count);
   for(const [r,y] of [[.689,.106],[.442,.22],[.206,.326],[.087,.576]])band(shape,r,y,.026);
   const sphere=group(shape,'SolarSystem',0,1.476,0);
   oval(sphere,0,0,0,.326,.326,.326,0xffcd42,2,count);
   for(let i=0;i<12;i++){
     const a=tau*i/12,r=i%2?.48:.558;
     stick(sphere,[.347*sin(a),.347*cos(a),0],[r*sin(a),r*cos(a),0],.047,.003,gold,3,8)
   }
   const tracks=[];
   for(let i=0;i<3;i++){
     const radius=.646+.229*i;
     const hoop=group(sphere,'Meridian'+i);
     hoop.rotation.z=[-.615,.352,-.238][i];hoop.rotation.x=[.6,.379,1.147][i];
     band(hoop,radius,0,i===2?.033:.021,gold);
     const pivot=group(hoop,'Orbit'+i);
     const p=group(pivot,'',radius,0,0);
     const r=[.098,.177,.123][i];
     oval(p,0,0,0,r,r,r,[0xff6a47,color,0x6cc9e5][i],1,far?9:22);
     if(i===1)band(p,.241,0,.028,cream,1).rotation.z=.273;
     if(i===2)oval(p,-radius*2,0,0,.088,.088,.088,milk,1,12);
     tracks.push(pivot)
   }
   animate=(t,q,d)=>{
     sphere.rotation.y=.344*sin(t*.622);
     tracks.forEach((p,i)=>p.rotation.y=t*(.63-i*.14)+i*2.41+tau*d*(i%2?-1:1))
   }
 }
 return {
   tap(){if(k.view.time-action>1.9)action=k.view.time},
   draw(t){
     const q=clamp((t-action)/1.883);
     animate(t,q,q*q*(3-2*q))
   }
 }
}

// The changing skyline is a small real copy of the selected island. Keep
// it behind the scene and clear of the chime and the hanging lamp.
function isleHorizon(k,code){
 const {group,root,turn,oval,view,camera,sin,cos,PI,min}=k;
 const island=group(root,'FlowerHorizon');
 island.userData.skipShadow=true;
 const garden=group(island,'',0,-1.033,0);
 turn(garden,0,0,0,[[0,-.7],[.674,-.511],[1.168,-.384],[1.32,-.071],[1.246,0],[0,0]],0x488c94,0,24);
 oval(garden,0,-.009,0,1.35,.143,1.32,0x73ce7f,0,24);
 for(let i=0;i<8;i++){
   const a=i*2.402;
   oval(garden,1.016*sin(a),.123,1.017*cos(a),.188,.203+.129*cos(i*3),.188,
     [0x3d9563,0x94d45e,0x39ae83][i%3],0,8)
 }
 const building=flowerLandmark(k,garden,1+(code-1)%4,Math.floor((code-1)/4),true);
 return t=>{
   const depth=19,span=Math.tan(camera.fov*PI/360)*depth;
   const x=.758+.019*sin(t*.716);
   const y=(k.state.lantern?-.025:.372)+.03*sin(.884*t);
   island.position.set(span*x*view.aspect,span*y,-depth).applyQuaternion(camera.quaternion).add(camera.position);
   island.quaternion.copy(camera.quaternion);
   island.rotateX(.166);island.rotateY(-.221);
   island.scale.setScalar(span*min(.142*view.aspect,k.state.lantern?.144:.167));
   building.draw(t)
 }
}

// A path, trees and a pool leave a clear central stage for the landmark.
// The trees repeat a few silhouette families with page-specific colours.
function isleLandscape(k,stage){
 const {group,oval,ring,cyl,box,turn,arc,stick,rnd,sin,cos,tau,PI,state:s}=k;
 const kind=s.landmark;
 const plaza=group(stage,'FlowerSquare',-.28,.012,-.173);
 const building=flowerLandmark(k,plaza,kind,s.paint);
 const stone=0xffe2aa,oak=0xa25833;
 for(const [i,x,y,z] of [[0,-1.76,.16,-.183],[1,1.628,.17,-.291],[2,-.791,.119,-1.017]]){
   oval(stage,x,0,z,.764,y,.594,[0x9dd765,0x69c46b,0x98d352][i],0,28)
 }
 for(const [x,z,size,hue] of [[-2.156,-.295,.947,1],[-1.669,-.774,1.347,0],
    [-1.369,-.469,.911,1],[1.848,-.741,1.166,2],[2.241,-.257,.876,0],[1.283,-.971,.757,2]]){
   const p=group(stage,'',x,.04,z);
   p.scale.setScalar(size);
   cyl(p,0,.241,0,.05,.092,.484,oak,0,10);
   if(hue===1){
     for(let j=0;j<3;j++){
       turn(p,0,.232+j*.193,0,[[0,.002],[.32-.052*j,.002],[.331-.05*j,.036],
         [.215-.039*j,.194],[.076,.357],[.015,.46]],j===1?0x289d74:0x39b480,0,20)
     }
   }else{
     const c=hue===2?0x92ca42:(s.paint===5?0xd096eb:0xff9968);
     oval(p,0,.65,0,.381,.416,.358,c,0,22);
     for(let j=0;j<7;j++){
       const a=j*2.412;
       oval(p,.248*sin(a),.571+.159*cos(2*a),.238*cos(a),.184,.21,.172,c,0,12)
     }
     for(let j=0;j<9;j++){
       const a=j*2.4;
       oval(p,.368*sin(a),.564+.146*cos(2*a),.369*cos(a),.042,.051,.043,j%2?0xffc646:0xff6049,1,9)
     }
   }
 }
 const pond=group(stage,'',1.458,.036,.508);
 oval(pond,0,.004,0,.789,.042,.458,0x26b4c8,1,36);
 oval(pond,0,.023,0,.743,.036,.417,0x60e0d9,1,36);
 for(let j=0;j<23;j++){
   const a=j*tau/23;
   oval(pond,.766*sin(a),.021,.45*cos(a),.104,.057+.036*rnd(),.086,
     j%2?0xe3bc84:0xffdea1,0,10)
 }
 for(let i=0;i<4;i++){
   const x=i%2?.433:-.422,z=.226*sin(i*4.6);
   oval(pond,x,.067,z,.114,.014,.087,0x3ea863,0,14);
   if(i%2)continue;
   for(let j=0;j<6;j++){
     const b=j*PI/3;
     oval(pond,x+.044*sin(b),.116,z+.044*cos(b),.028,.052,.024,
         j%2?0xff7999:0xffbaca,1,8).rotation.z=-sin(b)*.62
   }
 }
 for(let j=0;j<5;j++){
   oval(stage,-.33+.144*sin(1.37*j),.016,.599+j*.196,.229,.043,.123,stone,0,15).rotation.y=.32*cos(j)
 }
 for(let j=0;j<9;j++){
   const x=-2.494+j*.223,z=.548+.083*cos(j*.81);
   cyl(stage,x,.18,z,.034,.04,.32,oak,0,8);
   oval(stage,x,.338,z,.047,.044,.047,stone,0,9);
   if(j)stick(stage,[x-.223,.241,.548+.083*cos((j-1)*.81)],[x,.241,z],.026,.026,stone,0,7)
 }
 for(const side of [-1,1])for(let j=0;j<11;j++){
   const x=side*(.919+1.381*rnd()),z=(.278+.575*rnd())*(side===1?-1:1);
   const h=.111+.154*rnd();
   oval(stage,x,h*.44,z,h*.746,h,h*.92,[0x38ac6f,0x83c746,0x399f67][j%3],0,13)
 }
 const glints=Array.from({length:18},(_,i)=>{
   const star=group(stage,'Spore'+i);
   star.userData.skipShadow=true;
   const c=i%2?0xfff4ac:0xffd068;
   oval(star,0,0,0,.043,.083,.01,c,2,8);
   oval(star,0,0,0,.082,.026,.01,c,2,8);
   return star
 });
 let last=-40;
 return {
   tap(){last=k.view.time;building.tap()},
   draw(t){
     building.draw(t);
     for(const [i,p] of glints.entries()){
       const u=(t-last-.029*i)/1.679;
       p.visible=u>0&&u<1;
       if(!p.visible)continue;
       const a=2.4*i+u;
       p.position.set(2.39*sin(a)*(.643+.34*u),.232+1.948*u,.748*cos(a)+.428);
       p.quaternion.copy(k.camera.quaternion);p.rotateZ(2.1*u+.37*i);
       p.scale.setScalar(sin(u*PI)*(.788+.336*sin(3*i)))
     }
   }
 }
}
