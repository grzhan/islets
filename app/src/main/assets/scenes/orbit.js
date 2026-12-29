// An illuminated terrestrial globe and an eight-planet orrery. The
// planets use equirectangular reprojections of the NASA VTAD surface
// materials. Sizes and orbital rates are scaled for a tabletop display.
scenes[114]=scenes[116]=function(k){
 const {T,scene,root,id,rnd,view,state:s,PI,tau,sin,cos,abs,pow,sqrt,max,min,clamp,color,rgb,vec,material,
   group,mesh,oval,box,turn,cyl,ring,stick,arc,patch,sweep,smoothJoin,rock,dir,lights,orbit}=k;
 scene.background=color(0x090f21);
 const gold=0xc48a4a,champagne=0xf6d18c,ink=0x101e31,slate=0x25415b,glow=0x78daf8;
 const around=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const rad=PI/180;
 const scales=new Map(),maps=new Map();
 lights(.784,0xc5daff,0x75577e);dir(0xfffdf6,1.36,-1,1,3);
 function surface(p,geo,name,file,optics=[.773,.252,true],tint=0xffffff,alpha=1){
   const mat=new T.MeshPhongMaterial({color:tint,shininess:11,specular:0x090909,transparent:alpha<1,
     opacity:alpha,depthWrite:alpha>=1,side:optics[2]?T.FrontSide:T.DoubleSide});
   mat.userData.finish=0;
   if(typeof window!=='undefined'){
     const src=window.CONFIG?.textures?.[file];
     if(src){
       if(!maps.has(file)){
         const map=new T.TextureLoader().load(src,()=>window.redrawScene?.());
         map.colorSpace=T.SRGBColorSpace;map.anisotropy=4;
         maps.set(file,map)
       }
       mat.map=maps.get(file);mat.emissiveMap=mat.map;
       mat.emissive.copy(mat.color).multiplyScalar(optics[1]);mat.color.multiplyScalar(optics[0])
     }
   }
   const m=mesh(p,geo,mat);m.name=name;m.userData.texture=file;m.userData.optics=optics;
   return m
 }
 function sphere(p,r,name,file,n,optics,tint=0xffffff,alpha=1){
   const key=r+'/'+n;
   if(!scales.has(key))scales.set(key,new T.SphereGeometry(r,n,n/2));
   return surface(p,scales.get(key),name,file,optics,tint,alpha)
 }
 function release(){for(const t of maps.values())t.dispose();maps.clear()}
 function luminous(c,alpha){
   const m=new T.MeshBasicMaterial({color:c,side:T.DoubleSide,transparent:true,depthWrite:false,opacity:alpha});
   m.userData.finish=2;return m
 }
 function bearing(g,r,y,c,w){
   ring(g,0,y,0,r,w,c,3,128,8)
 }
 function ticks(g,y,r,count,depth,major){
   for(let i=0;i<count;i++){
     const a=tau*i/count,heavy=i%major===0;
     const w=depth*(heavy?1:.51);
     const tick=box(g,...around(a,r-w*.5,y),heavy?.015:.006,.006,w,heavy?champagne:0x738995,heavy?2:1,0);
     tick.rotation.y=a
   }
 }
 if(id===114){
   // A dark suspended astrolabe with a fine graduated bronze dial.
   const compass=group(root,'Dial',0,-1.579,0);
   turn(compass,0,0,0,[[.461,-.053],[.723,-.053],[.771,-.043],[.802,-.025],[.814,-.004],[.805,.019],
     [.775,.036],[.751,.044],[.461,.044],[.434,.033],[.418,.011],[.423,-.017],[.442,-.042],[.461,-.053]],
     ink,1,107);
   for(const [r,y,w,c] of [[.801,-.023,.012,gold],[.813,.006,.008,champagne],[.763,.039,.012,gold],
     [.645,.045,.005,champagne],[.552,.044,.009,gold],[.456,.043,.009,champagne]]){
     bearing(compass,r,y,c,w)
   }
   for(const [r,y,w] of [[.439,.027,.006],[.781,.033,.004],[.813,-.01,.004]])
     ring(compass,0,y,0,r,w,glow,2,126,6);
   ticks(compass,.046,.741,120,.081,10);
   for(let i=0;i<12;i++){
     const a=i*tau/12;
     const m=box(compass,...around(a,.599,.048),.044,.006,.044,i%3===0?glow:gold,2,0);
     m.rotation.y=a+.7854
   }
   const axis=group(root,'Axis');
   axis.rotation.z=-.4091;
   const globe=group(axis,'Globe'),clouds=group(axis,'Clouds');
   const terrains=[
     sphere(globe,1.25,'Terra','orbit/twilight.jpg',144,[.682,.385,true]),
     sphere(globe,1.25,'FullDay','orbit/day.jpg',144,[.817,.266,true]),
     sphere(globe,1.25,'NightLights','orbit/night.jpg',144,[.314,.812,true])
   ];
   const cirrus=[
     sphere(clouds,1.263,'CloudLayer','orbit/veil.png',124,[.683,.26,true],0xffffff,.843),
     sphere(clouds,1.263,'DayVapor','clouds.png',124,[.694,.221,true],0xffffff,.797),
     sphere(clouds,1.263,'NightVapor','clouds.png',124,[.387,.371,true],0x7285a8,.276)
   ];
   for(const layer of cirrus)layer.renderOrder=3;
   // A thin blue limb around the lit planet. The clouds are free to move
   // above the surface. In the twilight view the light mask stays aligned.
   k.aura(axis,0,0,0,1.319,0x3e91fa,.146,.951,9,64);
   k.aura(axis,0,0,0,1.395,0x2168d9,.052,.931,7,44);
   // Incline the lunar orbital plane a little to keep the near-side arc
   // out of the centre of the continents in the initial pose.
   const incline=group(root,'Tilt');
   incline.rotation.x=.241;incline.rotation.z=-.063;
   const lunar=group(incline,'LunarOrbit'),moon=group(lunar,'MoonBall',1.746,0,0);
   sphere(moon,.211,'Luna','lroc_color_2k.jpg',74,[.874,.164,true]);
   const path=group(incline,'MoonPath');
   const track=luminous(0x9cbbcc,.302);
   ring(path,0,0,0,1.746,.0033,track,0,168,5);
   for(let i=0;i<36;i++){
     const a=tau*i/36;
     const r=i%9===0?.017:.009;
     oval(path,...around(a,1.746,0),r,r,r,i%9===0?champagne:0x7091b8,i%9===0?3:1,8)
   }
   return {
     fps:24,release,
     tap(){s.angle=((s.angle||0)+45)%360},
     draw(t){
       const mode=clamp(s.light|0,0,2);
       const angle=150+(s.angle||0)+3.163*t;
       globe.rotation.y=angle*PI/180;
       clouds.rotation.y=(angle+(mode===0?.654*sin(.183*t):1.062*t))*PI/180;
       terrains.forEach((p,i)=>p.visible=i===mode);
       cirrus.forEach((p,i)=>p.visible=i===mode);
       clouds.visible=s.clouds!==false;
       lunar.rotation.y=t*.177;
       path.visible=lunar.visible=s.moon!==false;
       orbit([0,-.074,0],max(5.92,6.631/view.aspect),view.yaw,.213+view.pitch,36)
     }
   }
 }
 const ecliptic=group(root,'Ecliptic'),dial=group(ecliptic,'OrbitLines');
 const sun=group(ecliptic,'SolarCrown'),sol=group(sun,'Sol');
 sphere(sol,.52,'Photosphere','orbit/sun.jpg',116,[.146,.936,true]);
 // Prominences. A ragged, feathered veil joins each pair of bright
 // footpoints. Neighboring loops fan out and reconnect below the limb.
 for(let i=0;i<17;i++){
   const p=group(sol);
   p.rotation.set(-.8+1.7*rnd(),i*2.39996,(rnd()-.5)*2.33);
   const h=.021+.066*rnd()**1.4,w=.022+.041*rnd(),a=.044*(rnd()-.5);
   function flow(t,j){
     const g=PI*t,l=sin(g);
     const r=.513+h*l*(1.01-.37*j)+.004*l*sin(16*t+j);
     return [r,w*(.86+.33*l-.123*j)*cos(g)+a*l*l,.012*sin(2*g+j)*l+a*l+.021*l*(j-.5)]
   }
   const veil=luminous(0xffffff,.766);
   patch(p,24,12,(u,v)=>{
     const t=v*1.7-.2;
     const alpha=pow(sin(PI*v),.482)*(.527+.354*cos(4*u+17*v));
     return [...flow(u,t),rgb(0xff4a0b,0xffba25,v),alpha]
   },veil,2);
   for(let j=0;j<3;j++){
     const rail=Array.from({length:13},(_,n)=>flow(n/12,j*.421));
     sweep(p,rail,u=>(.00064+.0016*abs(cos(PI*u)))*(.81+.357*cos(j+16*u)),
       u=>rgb(0xff721a,0xffe672,.32+.292*cos(j+u*12)+.26*abs(cos(PI*u))),2,21,5)
   }
 }
 // Fine chromospheric spicules, several hundred short clusters at
 // nearly equal solid angle instead of spikes concentrated at the poles.
 for(let j=0;j<621;j++){
   const a=2.4*j,h=Math.asin(2*j/621-1);
   const g=group(sol);
   g.rotation.set(0,a,h);
   const d=.006+.014*rnd()**2;
   for(let i=-1;i<=1;i++){
     stick(g,[.517,i*.003,0],[.52+d*(1-.232*abs(i)),i*.003+.29*d,.003],.0019,.00011,
       i===0?0xffc645:0xff8510,2,4)
   }
 }
 k.aura(sol,0,0,0,.584,0xff9525,.328,.89,9,52);
 k.aura(sol,0,0,0,.746,0xff5b18,.184,.74,10,48);
 k.aura(sol,0,0,0,.937,0xf94e1f,.062,.71,7,32);
 const belt=group(dial,'Belt');
 for(let i=0;i<318;i++){
   const a=i*2.39969,r=2.167+.165*rnd(),w=.006+.019*rnd()**3;
   const tint=rgb(0x6f6058,0xd8d2bc,rnd());
   rock(belt,...around(a,r,(rnd()-.5)*(.071+.144*rnd())),w,w*.624,w*(.65+.517*rnd()),tint)
     .rotation.set(2*rnd(),5*rnd(),rnd())
 }
 const files=['mercury','venus','day','mars','jupiter','saturn','uranus','neptune'];
 const names=['Mercury','Venus','Home','Mars','Jupiter','Saturn','Uranus','Neptune'];
 const distance=[.821,1.138,1.564,1.968,2.741,3.876,4.937,5.55];
 const radii=[.096,.138,.148,.114,.337,.291,.207,.198];
 const closeup=[3.541,3.541,2.34,3.541,2.134,1.532,2.156,2.414];
 const tracks=[],moons=[];
 function satellite(p,name,r,d,theta,velocity,shade,map){
   const pivot=group(p,name);
   const satellite=group(pivot,'',d,0,0);
   if(map)sphere(satellite,r,'Satellite',map,56,[.86,.226,true]);
   else{
     const rocky=patch(satellite,32,16,(u,v)=>{
       const a=tau*u,h=(v-.5)*PI,l=sin(a)*cos(h),b=sin(h),f=cos(a)*cos(h);
       const g=.46+.19*sin(l*7+b*4+3*f)+.16*cos(b*27-f*6)+.21*rnd();
       return [r*l,b*r,f*r,rgb(shade[0],shade[1],g)]
     },0xffffff,0);
     smoothJoin(rocky,32,16,true,true)
   }
   moons.push({pivot,theta,velocity})
 }
 for(let i=0;i<8;i++){
   const R=distance[i],r=radii[i];
   const angle=[7,3.39,0,1.85,1.3,2.49,.77,1.77][i]*rad;
   const guide=group(dial);
   guide.rotation.z=angle;
   ring(guide,0,0,0,R,.00664,i<4?0x677f91:0x557590,1,128+i*9,5);
   const major=i===7?120:8;
   for(let j=0;j<major;j++){
     const a=tau*j/major;
     if(i===7){
       const radial=j%10===0;
       const w=radial?.109:.036;
       const tooth=box(guide,...around(a,R+.047+w*.5,0),radial?.018:.008,.014,w,radial?champagne:slate,radial?2:1,0);
       tooth.rotation.y=a
     }else{
       const w=j%2?.0098:.014;
       oval(guide,...around(a,R,0),w,w,w,j%2?0x89a5bd:gold,1,8)
     }
   }
   const plane=group(ecliptic,'Plane'+i);
   plane.rotation.z=angle;
   const pivot=group(plane,'Orbit'+i);
   const planet=group(pivot,'Planet'+i,R,0,0);
   // Highlight the entire selected orbit. An extra ring around a
   // planet would eventually cut through the rings of its neighbour.
   const mark=group(plane,'Mark'+i);
   ring(mark,0,0,0,R,.01243,0xffbd64,2,128+i*9,7);
   for(let j=0;j<8;j++){
     const a=tau*j/8;
     const bead=box(mark,...around(a,R,0),.036,.028,.036,0xffffc8,2,0);
     bead.rotation.y=a+.785398
   }
   // A fixed obliquity relative to the orbital plane, independent of
   // translation around the sun. Bodies turn about their own polar axes.
   const axis=group(planet,'Axis'+i);
   axis.rotation.z=[.034,177.36,-23.44,-25.19,3.13,-26.73,97.77,-28.32][i]*rad;
   const spin=group(axis,'Spin'+i);
   const ball=sphere(spin,r,names[i],'orbit/'+files[i]+'.jpg',112,[.843,.246,true]);
   const flat=[1,1,.997,.994,.935,.902,.977,.983][i];
   ball.scale.y=flat;
   if(i===2){
     sphere(spin,r*1.014,'WaterClouds','clouds.png',88,[.686,.26,true],0xffffff,.78);
     satellite(planet,'Selene',.024,.231,-39,21,null,'lroc_color_2k.jpg')
   }
   // A soft terminator on an independent spheroid. Hold the light
   // direction steady as the high-resolution skin rotates under it.
   const tint=[0x241c26,0x622517,0x071338,0x3a1224,0x231626,0x493626,0x063753,0x04103a][i];
   const shell=luminous(0xffffff,.971);
   shell.side=T.FrontSide;
   const tilt=axis.rotation.z,dx=-.632*cos(tilt)+.395*sin(tilt),dy=.632*sin(tilt)+.395*cos(tilt);
   const shadow=patch(axis,80,40,(u,v)=>{
     const a=tau*u,h=(v-.5)*PI,x=sin(a)*cos(h),y=sin(h),z=cos(a)*cos(h);
     const l=x*dx+y*dy+z*.665;
     const w=clamp((.363-l)/.76);
     const d=i===2?1.023:1.005;
     return [x*d*r,y*r*d*flat,z*d*r,tint,.857*w*w*(3.-2.*w)]
   },shell,2);
   shadow.renderOrder=5;
   smoothJoin(shadow,80,40,true,true);
   if(i===5){
     const first=r*1.232,last=r*2.331;
     const rings=new T.RingGeometry(first,last,192,5);
     const a=rings.attributes.position,uv=rings.attributes.uv;
     for(let n=0;n<a.count;n++){
       const dist=Math.hypot(a.getX(n),a.getY(n));
       uv.setXY(n,clamp((dist-first)/(last-first)),.5)
     }
     const gap=surface(axis,rings,'Cassini','orbit/rings.png',[.871,.187,false],0xfff0cd,.981);
     gap.rotation.x=PI*.5
   }
   if(i===6){
     for(const [m,w] of [[1.49,.0041],[1.573,.0014],[1.716,.0023]])
       ring(axis,0,0,0,r*m,w,luminous(0xb6dce9,.423),0,136)
   }
   if(i!==0){
     const shade=[0,0xffb751,0x43a3fa,0xff8955,0xffcaab,0xf8db84,0x56f6e7,0x4796ff][i];
     const edge=k.aura(axis,0,0,0,r*1.063,shade,i===2||i>=6?.168:.072,.937,5,34);
     edge.scale.y=flat
   }
   // Small satellite families are brought into view only on the close-up
   // to avoid intersections in the compressed orbit spacing of the dial.
   let family;
   if(i>=4&&i!==6){
     family=group(axis,'Family'+i);
     if(i===4){
       const tones=[[0x996439,0xf6d561],[0x81695a,0xfcf4d0],[0x332b2b,0xddccb9],[0x221f23,0xa28e80]];
       for(let j=0;j<4;j++)satellite(family,'Galilean'+j,[.019,.017,.027,.024][j],r*(1.203+.206*j),j*124+15,39.7-j*9.34,tones[j])
     }else if(i===5)satellite(family,'Titan',.029,r*2.627,14,17.66,[0xd5852b,0xffda83]);
     else satellite(family,'Triton',.0184,r*1.547,218,-14.89,[0xa99da7,0xffdfbf])
   }
   const speed=[39.48,26.53,20.37,16.47,10.27,7.34,4.74,3.23][i];
   const start=[-30,201,85,331,220,18,152,304][i];
   const spinRate=[6.84,4.82,10.16,9.69,16.34,15.72,12.43,11.11][i];
   const lon=[30,56,150,212,148,66,22,264][i];
   tracks.push({plane,pivot,planet,spin,mark,family,speed,start,spinRate,lon})
 }
 return {
   fps:24,release,
   tap(){s.planet=((s.planet||0)+1)%9},
   draw(t){
     const focus=!!s.focus,chosen=clamp(s.planet|0,0,8);
     ecliptic.rotation.x=s.tilt?.43633:0;
     dial.visible=!focus;
     sun.visible=!focus||chosen===0;
     sun.scale.setScalar(focus?6.3:1);
     sol.rotation.y=.081*t;
     belt.rotation.y=.163*t;
     for(const {pivot,theta,velocity} of moons)pivot.rotation.y=(theta+t*velocity)*rad;
     tracks.forEach(({plane,pivot,planet,spin,mark,family,speed,start,spinRate,lon},i)=>{
       const active=chosen===i+1;
       plane.visible=!focus||active;
       mark.visible=active&&!focus;
       if(family)family.visible=focus&&active;
       const yaw=focus?0:(start+t*speed)*rad;
       pivot.rotation.y=yaw;
       planet.rotation.y=-yaw;
       planet.position.x=focus?0:distance[i];
       planet.scale.setScalar(focus?closeup[i]/radii[i]:1);
       spin.rotation.y=(lon+t*spinRate)*rad
     });
     const span=chosen===7||chosen===0?14.91:13.62;
     const radius=focus?max(span,15.43/view.aspect):max(19.12/Math.min(view.aspect,1.412),19.21*abs(sin(.631+view.pitch+(s.tilt?.43633:0)))+1.44);
     orbit([0,0,0],radius,view.yaw+.041,(focus?.211:.631)+view.pitch,37)
   }
 }
};
