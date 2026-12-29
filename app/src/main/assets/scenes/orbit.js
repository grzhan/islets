
// Miniatures: sizes, periods, axial tilts and gaps are stylized for readability.
scenes[114]=scenes[116]=function(k){
 const {T,scene,root,id,rnd,view,state:s,PI,tau,sin,cos,abs,pow,sqrt,max,min,clamp,color,rgb,vec,material,
   group,mesh,oval,box,cyl,ring,stick,arc,patch,rock,dir,lights,orbit}=k;
 scene.background=color(0x0c152c);
 const gold=0xc49a65;
 lights(.84,0xdceaff,0x829cb8);
 dir(0xfff9e9,1.64,-1,2,4);
 function planetSphere(p,r,name,file,horiz=56,tint=0xffffff){
   const mat=material(tint,0).clone();
   if(typeof window!=='undefined'){
     const src=window.CONFIG.textures?.[file]||window.CONFIG.map?.[0];
     if(src){
       mat.map=new T.TextureLoader().load(src,()=>window.redrawScene?.());
       mat.map.colorSpace=T.SRGBColorSpace;mat.map.anisotropy=4
     }
   }
   const m=mesh(p,new T.SphereGeometry(r,horiz,horiz/2),mat);
   m.name=name;m.userData.texture=file;return m
 }
 function clearCoat(p,r,hue,alpha){
   const m=new T.MeshBasicMaterial({color:hue,opacity:alpha,transparent:true,side:T.BackSide,depthWrite:false});
   mesh(p,new T.SphereGeometry(r,44,28),m)
 }
 if(id===114){
   const slant=group(root,'Axis');slant.rotation.z=-.275;
   const globe=group(slant,'Globe'),clouds=group(slant,'Clouds');
   planetSphere(globe,1.28,'Terra','earth.jpg',88);
   clearCoat(slant,1.316,0x7ed8ff,.115);
   clearCoat(slant,1.337,0x58a5ff,.046);
   for(const d of [-1,1]){
     stick(slant,[0,d*1.261,0],[0,d*1.534,0],.018,.01,gold,3);
     oval(slant,0,d*1.49,0,.051,.049,.052,gold,3)
   }
   const sky=planetSphere(clouds,1.312,'CloudLayer','clouds.png',72);
   sky.material.transparent=true;sky.material.opacity=.94;sky.material.depthWrite=false;
   sky.material.side=T.FrontSide;
   const water=new T.MeshBasicMaterial({color:0x2360b7,transparent:true,opacity:.207,depthWrite:false});
   mesh(slant,new T.SphereGeometry(1.294,66,38),water).renderOrder=1;
   sky.renderOrder=2;
   const lunar=group(root,'LunarOrbit'),moon=group(lunar,'MoonBall',1.788,.181,0);
   planetSphere(moon,.21,'Luna','lroc_color_2k.jpg',34);
   const ringMat=new T.MeshBasicMaterial({color:0xabceff,transparent:true,opacity:.34,depthWrite:false});
   ring(lunar,0,.18,0,1.788,.005,ringMat,0,96,4);
   ring(root,0,-1.564,0,.638,.018,gold,3,58);
   ring(root,0,-1.572,0,.419,.009,0x83d4ef,2,52,5);
   ring(root,0,-1.574,0,.791,.006,0x59c1cb,1,64,5);
   return {
     fps:24,
     tap(){s.angle=((s.angle||0)+45)%360},
     draw(t){
       globe.rotation.y=(150+(s.angle||0)+5.15*t)*PI/180;
       clouds.rotation.y=(6.28*t+(s.angle||0))*PI/180;
       clouds.visible=s.clouds!==false;
       lunar.rotation.y=t*.22;lunar.visible=s.moon!==false;
       orbit([0,0,0],max(5.86,6.18/view.aspect),view.yaw,.146+view.pitch,36)
     }
   }
 }
 const ecliptic=group(root,'Ecliptic'),sol=group(ecliptic,'Sol');
 function marbled(p,r,palette,kind){
   const n=kind===0?48:kind===5?42:30;
   patch(p,n,n/2,(u,v)=>{
     const x=tau*u,h=(v-.5)*PI,y=sin(h);
     let band=.5+.5*sin(y*(kind===5?36:22)+.86*sin(x*2.+y*7.)+.312*sin(x*6.-2*y));
     if(kind===0)band=.366+.377*rnd()+.166*sin(13*x+17*y)*cos(9*y-4*x);
     if(kind<5&&kind>0)band=band*.51+.44*rnd();
     let c=band<.5?rgb(palette[0],palette[1],2*band):rgb(palette[1],palette[2],2*band-1);
     return [sin(x)*cos(h)*r,y*r,cos(x)*cos(h)*r,c]
   },0xffffff,kind===0?2:0)
 }
 marbled(sol,.499,[0xf57710,0xffb72a,0xfff6a9],0);
 clearCoat(sol,.526,0xffb410,.19);clearCoat(sol,.572,0xff8b25,.092);
 for(let i=0;i<15;i++){
   const p=group(sol,'',0,0,0);p.rotation.y=2.399*i;p.rotation.x=(rnd()-.5)*2.431;
   arc(p,[[.46,0,0],[.529,.056,.01],[.535,.11,.02],[.452,.143,0]],.012,0xffc94d,2,7,4)
 }
 const tracks=[],colors=[
   [0x61514b,0xbaafa0,0xe4d4b8],[0xbb5a25,0xffbb64,0xffeca1],[],
   [0x8c3d29,0xe56135,0xffba84],[0x9e5738,0xe7b687,0xfff4d7],[0xad7d54,0xf3d09c,0xfff1ca],
   [0x34a8ba,0x84d9e0,0xb4f8ff],[0x15348c,0x326bda,0x8ac9ff]
 ];
 for(let i=0;i<8;i++){
   const R=[.749,1.041,1.39,1.736,2.317,3.153,3.842,4.323][i];
   const radius=[.082,.128,.142,.11,.326,.271,.211,.186][i];
   const path=ring(ecliptic,0,0,0,R,.0073,0x51667c,1,112,4);
   const pivot=group(ecliptic,'Orbit'+i);
   const planet=group(pivot,'Planet'+i,R,0,0);
   const spin=group(planet,'Spin'+i);
   const mark=group(planet,'Mark'+i);
   const selected=ring(mark,0,0,0,radius*1.55,.014,0xffce63,2,42);
   selected.rotation.x=1.18;
   if(i===2){
     planetSphere(spin,radius,'Home','earth.jpg',28).rotation.y=2.72;
     oval(spin,.22,.039,.019,.03,.03,.03,0xddd8cb,0,10)
   }else marbled(spin,radius,colors[i],i+1);
   if(i===5){
     const plane=group(spin);plane.rotation.set(.35,.12,.32);
     for(let j=0;j<8;j++)ring(plane,0,0,0,.347+j*.023,.0115,j%3?0xf9d898:0x947055,1,54,5)
   }
   if(i===4)oval(spin,.114,-.06,.301,.058,.039,.012,0xa34b32,0,14).rotation.y=.37;
   const speed=[39.48,26.53,20.37,16.47,10.27,7.34,4.74,3.23][i]*PI/180;
   tracks.push({pivot,speed,spin,mark})
 }
 for(let i=0;i<97;i++){
   const a=i*2.4,r=1.927+.094*rnd(),r0=.009+.011*rnd();
   rock(ecliptic,r*sin(a),.052*(rnd()-.5),r*cos(a),r0,r0*.65,r0,0xb7aa96)
 }
 return {
   fps:24,
   tap(){s.planet=((s.planet||0)+1)%9},
   draw(t){
     sol.rotation.y=.08*t;ecliptic.rotation.x=s.tilt?.436:0;
     tracks.forEach(({pivot,spin,speed,mark},i)=>{
       const chosen=s.planet===i+1;
       pivot.rotation.y=2.3998*i+speed*t;spin.rotation.y=t*(.218+i%3*.16);
       spin.scale.setScalar(chosen?1.32:1);mark.visible=chosen
     });
     orbit([0,0,0],max(10.63,14.21/view.aspect),view.yaw+.16,.642+view.pitch,37)
   }
 }
};
