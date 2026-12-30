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
 // Positive land heights are stored in 25 m increments. The miniature
 // exaggerates their vertical scale so the relief survives across a desk.
 // All three lighting options reference one set of displaced vertices.
 function earthMesh(r,cols){
   const relief=s.earthHeight||Uint8Array.from(atob(window.CONFIG.earthGrid),ch=>ch.charCodeAt(0));
   if(relief.length!==720*361||720%cols)throw Error('Invalid Earth relief grid');
   const rows=cols/2,geo=new T.SphereGeometry(r,cols,rows),p=geo.attributes.position;
   const elev=(x,y)=>max(0,relief[clamp(y,0,360)*720+(x+720)%720]-1);
   const step=720/cols;
   for(let y=0;y<=rows;y++)for(let x=0;x<=cols;x++){
     const i=y*(cols+1)+x,X=x*step,Y=y*step;
     const height=elev(X,Y);
     const near=elev(X-1,Y)+elev(X+1,Y)+elev(X,Y-1)+elev(X,Y+1);
     const m=y===0||y===rows?height:.739*height+.06525*near;
     const w=1+.0000318*m;
     p.setXYZ(i,p.getX(i)*w,p.getY(i)*w,p.getZ(i)*w)
   }
   geo.computeVertexNormals();
   smoothJoin({geometry:geo},rows,cols,false,true);
   function gloss(twilight){
     const polish=k.mapTile(720,360,(u,v)=>{
       const x=Math.floor(u*720),y=Math.floor(v*360);
       const h=elev(x,y)+elev(x+1,y)+elev(x,y+1)+elev(x+1,y+1);
       const lat=(.5-v)*PI;
       const mu=cos(lat)*cos(.192)*cos((u-.5)*tau-.305)+sin(lat)*sin(.192);
       const lit=twilight?clamp(mu*4.677+.137):1;
       const water=lit*(1-clamp(h*.347+clamp((abs(v-.5)-.376)*39.)));
       const ripples=.026*sin(x*.357+cos(y*.41))*cos(y*.693);
       const roughness=.927-water*(.456+ripples);
       // WebGL specular mask in R, glTF roughness in G.
       return [23+202*water,255*roughness,0]
     });
     polish.flipY=true;polish.colorSpace=T.NoColorSpace;
     return polish
   }

   return (g,name,map,optics,sea=true)=>{
     const m=surface(g,geo,name,'orbit/'+map+'.jpg',optics);
     if(sea){
       const polish=gloss(map==='twilight');
       m.userData.polish=polish;
       m.material.specularMap=polish;m.material.specular.setHex(0x536c86);
       m.material.shininess=38
     }
     return m
   }
 }
 // The miniature uses the same LOLA grid as the larger Moon card.
 // Longitude zero (the middle of the LROC map) faces the primary even
 // as the orbit turns. Never displace another body sharing sphere().
 function luna(anchor,r,name){
   const grid=s.lunarHeight||Uint8Array.from(atob(window.CONFIG.terrain),ch=>ch.charCodeAt(0));
   if(grid.length!==320*161)throw Error('Invalid lunar mesh');
   const cols=160,rows=80;
   const geo=new T.SphereGeometry(r,cols,rows),p=geo.attributes.position;
   for(let y=0;y<=rows;y++)for(let x=0;x<=cols;x++){
     const i=y*(cols+1)+x;
     const km=(grid[2*y*320+2*x%320]/255-.5)*22.4;
     const w=1+km/1737.4;
     p.setXYZ(i,p.getX(i)*w,p.getY(i)*w,p.getZ(i)*w)
   }
   geo.computeVertexNormals();
   const m=surface(anchor,geo,name,'lroc_color_2k.jpg',[.632,.312,true],0xeee8e0);
   smoothJoin(m,rows,cols,false,true);
   m.rotation.y=PI;
   return m
 }
 function terminator(anchor,r,name){
   const yaw=group(anchor,name+'Yaw'),rise=group(yaw,name+'Rise');
   const shadow=luminous(0xffffff,.986);
   shadow.side=T.FrontSide;
   const field=patch(rise,80,40,(u,v)=>{
     const a=tau*u,b=PI*v,x=sin(a)*sin(b),y=-cos(b),z=cos(a)*sin(b);
     const lit=clamp((x+.112)/.237);
     const hue=rgb(0x0b1021,0x536687,.168*pow(max(0.,1.+min(x,0)),6));
     return [x*r,y*r,z*r,hue,.917*(1-lit*lit*(3.-2.*lit))]
   },shadow,2);
   smoothJoin(field,80,40,true,true);
   field.userData.optics=[.06,.91,true];
   field.renderOrder=5;
   return {yaw,rise}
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
   // A pocket astrolabe suspended below the globe. The two hands are
   // physical indicators of the light and lunar bearings projected onto
   // the dial. The star is cut from sixteen pairs of bevelled facets.
   const compass=group(root,'Dial',0,-1.568,0);
   const recess=0x0c1726,copper=0x915025,jade=0x326d7a,bone=0xffecbc;
   turn(compass,0,0,0,[[0,-.111],[.639,-.111],[.705,-.109],[.76,-.091],[.771,-.074],
     [.809,-.067],[.853,-.054],[.881,-.036],[.888,-.021],[.887,-.005],[.863,.012],[.855,.026],
     [.838,.039],[.82,.046],[.783,.046],[.743,.038],[.603,.038],[.559,.026],[.534,.015],[0,.015]],
     ink,1,128);
   for(const [r,y,w,c] of [[.729,-.094,.009,copper],[.792,-.067,.011,gold],[.864,-.05,.009,gold],
     [.884,-.025,.007,champagne],[.887,-.011,.005,copper],[.864,.016,.011,gold],[.819,.045,.007,champagne],
     [.773,.041,.006,gold],[.662,.04,.005,champagne],[.563,.027,.006,gold],[.532,.019,.004,champagne],
     [.18,.021,.007,copper],[.129,.026,.006,gold]]){
     bearing(compass,r,y,c,w)
   }
   for(const [r,y,w] of [[.787,.049,.0036],[.852,.021,.005],[.837,-.057,.005],[.581,.033,.0041]])
     ring(compass,0,y,0,r,w,glow,2,128,6);
   // A milled band above the seam catches a travelling highlight.
   const flutes=patch(compass,480,6,(u,v)=>{
     const a=tau*u,notch=pow(.5+.5*cos(120*a+2*v),1.38);
     const edge=sin(v*PI),r=.878+.014*notch*edge;
     const c=rgb(copper,champagne,.164+.731*notch*edge);
     return [...around(a,r,-.043+.061*v),c]
   },0xffffff,3);
   smoothJoin(flutes,480,6);
   ticks(compass,.044,.755,144,.071,12);
   for(let i=0;i<12;i++){
     const a=i*tau/12;
     const marker=group(compass,'',...around(a,.611,.04));
     marker.rotation.y=a;
     const major=i%3===0,w=major?.028:.017;
     box(marker,0,0,0,w*2.074,.008,w*2.074,gold,3,0).rotation.y=PI*.25;
     box(marker,0,.006,0,w*1.316,.007,w*1.316,major?glow:jade,major?2:1,0).rotation.y=PI*.25;
     if(major){
       const p=group(compass,'',...around(a,.829,.03));p.rotation.y=a;
       box(p,0,0,0,.122,.043,.102,copper,3,.015);
       box(p,0,.021,0,.095,.019,.082,gold,3,.007);
       cyl(p,0,.037,0,.027,.034,.02,ink,1,16,.003);
       oval(p,0,.05,0,.021,.009,.021,i===0?0xf47a47:glow,2,10)
     }
   }
   for(let i=0;i<16;i++){
     const a=tau*i/16,major=!(i%4),secondary=!(i%2);
     const length=major?.504:secondary?.368:.27;
     for(const d of [-1,1]){
       const peak=vec(...around(a,length,.027)),heel=vec(...around(a+d*PI/16,.147,.023));
       const center=vec(...around(a,.066,.024));
       patch(compass,8,4,(u,v)=>{
         const edge=center.clone().lerp(heel,v).lerp(peak,u);
         edge.y+=.026*(1-v)*sin((.211+u*.789)*PI);
         const dark=secondary?0xa3532b:slate,light=secondary?0xffd991:jade;
         return [edge.x,edge.y,edge.z,rgb(dark,light,(d<0?.237:.817)+.171*u)]
       },0xffffff,3,d<0);
       const outline=around(a+d*PI/16,.139,.026);
       stick(compass,outline,peak.toArray(),.0027,.0018,major?champagne:0x8d7446,1,5)
     }
   }
   // The crystal over the pivot is supported by a shallow turned boss.
   turn(compass,0,0,0,[[0,.017],[.135,.018],[.148,.03],[.142,.049],[.122,.064],
     [.073,.07],[.047,.098],[.049,.153],[0,.158]],recess,1,54);
   bearing(compass,.121,.061,gold,.009);
   const hand=group(compass,'SunHand',0,.101,0);
   for(const sign of [-1,1])for(const side of [-1,1]){
     const reach=sign===1?.739:.462;
     patch(hand,14,4,(u,v)=>{
       const w=(.029+.026*sin(PI*u)+.014*pow(.5+.5*cos(u*17.63),4))*(1-u**7);
       const tint=sign===1?rgb(gold,bone,side<0?.23:.89):rgb(jade,glow,side<0?.21:.66);
       return [side*w*v,.024*(1-v)*(1-u),sign*reach*u,tint]
     },0xffffff,3,sign*side<0);
   }
   cyl(hand,0,.018,0,.098,.099,.022,gold,3,40,.008);
   bearing(hand,.086,.036,champagne,.008);
   oval(hand,0,.038,0,.078,.054,.078,0x317588,1,24);
   bearing(hand,.056,.077,gold,.0046);
   oval(hand,0,.082,0,.043,.021,.043,glow,2,18);
   const rider=group(compass,'MoonHand',0,.085,0);
   const slot=group(rider,'',0,0,.801);
   cyl(slot,0,0,0,.054,.058,.019,slate,1,21,.004);
   bearing(slot,.053,.008,gold,.006);
   oval(slot,0,.036,0,.035,.035,.035,0xcfe4ef,1,20);
   for(const d of [-1,1]){
     const path=Array.from({length:24},(_,i)=>around(d*(.062+i*.028),.801,.012));
     sweep(rider,path,u=>.0087*(1-.84*u),u=>rgb(glow,slate,u),2,24,6)
   }

   const axis=group(root,'Axis');
   axis.rotation.z=-.4091;
   const globe=group(axis,'Globe'),clouds=group(axis,'Clouds');
   const globeLayer=earthMesh(1.25,360);
   const terrains=[
     globeLayer(globe,'Terra','twilight',[.682,.385,true]),
     globeLayer(globe,'FullDay','day',[.817,.266,true]),
     globeLayer(globe,'NightLights','night',[.203,.868,true],false)
   ];
   const cirrus=[
     sphere(clouds,1.263,'CloudLayer','orbit/veil.png',124,[.683,.26,true],0xffffff,.843),
     sphere(clouds,1.263,'DayVapor','clouds.png',124,[.694,.221,true],0xffffff,.797),
     sphere(clouds,1.263,'NightVapor','clouds.png',124,[.387,.371,true],0x7285a8,.276)
   ];
   for(const layer of cirrus)layer.renderOrder=3;
   // A thin blue limb around the lit planet. The clouds are free to move
   // above the surface. In the twilight view the light mask stays aligned.
   k.aura(axis,0,0,0,1.319,0x367dee,.077,.952,5,54);
   k.aura(axis,0,0,0,1.395,0x2168d9,.049,.931,6,44);
   const limb=k.aura(axis,0,0,0,1.277,0x6dbaff,.103,.982,4,72);
   limb.userData.optics=[.054,.931,false];
   // The polar curtains are not flat decals. The base traces the
   // magnetic oval just above the clouds. Individual rays open upwards
   // in two winding sheets that drift past one another.
   const aurora=group(globe,'Aurora'),extra=group(globe,'AuroraEast');
   const ramp=(a,b,x)=>{const u=clamp((x-a)/(b-a));return u*u*(3-2*u)};
   function curtain(parent,sign,j,start,arc){
     const seed=sign*2.46+3.93*j;
     const mat=luminous(0xffffff,j?.726:.932);
     mat.map=k.mapTile(392,64,(u,v,noise)=>{
       const x=u*arc;
       const broad=sin(x*6.173+seed+cos(x*11.123-v))*.41+.32*sin(x*18.872+.32*v+seed);
       const narrow=.468*sin(x*162+sin(x*61)*2.331+v*.45+seed)+.357*cos(281*x+sin(x*91.2));
       const lines=clamp(.536+.228*broad+.536*narrow+.141*(noise()-.5));
       const base=ramp(.007,.248,v)*(1-ramp(.251,.668,v));
       const rays=(1-ramp(.103,.868+.086*broad,v))*ramp(.016,.19+.092*broad,v);
       const feather=ramp(0,.127,u)*(1-ramp(.87,1,u));
       const veil=clamp(.59+.286*broad+.242*lines+.29*cos(x*5.2-.8));
       const curtain=ramp(-.563,.284,sin(3.87*x+seed)+.417*cos(9.2*x+seed+v));
       const a=feather*veil*(.291+.709*curtain)*(base*.187+rays*(.177+lines*.431));
       const cold=ramp(.13,.616,v-.121*lines),hue=.5+.5*sin(x*3.41+seed);
       return [43+105*cold+18*lines+51*base,247-132*cold+21*hue,128+106*cold+59*hue,a]
     });
     const g=patch(parent,160,10,(u,v)=>{
       const a=start+arc*u,wave=sin(9.271*a+seed)+.276*sin(26.285*a+seed);
       const lat=1.182+.069*j+.067*cos(a+1.83)+(.023+.007*j)*wave+.013*sin(19.41*a+.86*wave)+.045*v;
       const span=.096+.037*cos(8.327*a+seed)+.012*sin(14.7*a+.592*seed);
       const r=1.271+v*span;
       return [r*cos(a)*cos(lat),sign*r*sin(lat),-r*sin(a)*cos(lat)]
     },mat);
     g.userData.optics=[.043,.99,false];
     g.renderOrder=7+j
   }
   for(const sign of [-1,1]){
     for(let j=0;j<2;j++){
       curtain(aurora,sign,j,sign<0?1.476:2.147,sign<0?3.987:2.611);
       curtain(extra,sign,j,-1.826,4.192)
     }
   }
   // Incline the lunar orbital plane a little to keep the near-side arc
   // out of the centre of the continents in the initial pose.
   const incline=group(root,'Tilt');
   incline.rotation.x=.241;incline.rotation.z=-.063;
   const lunar=group(incline,'LunarOrbit'),moon=group(lunar,'MoonBall',1.746,0,0);
   luna(moon,.211,'Luna');
   const umbra=terminator(moon,.2126,'Luna');
   const path=group(incline,'MoonPath');
   // Fade the track near the Moon. A narrow geometric gap still projects
   // over the disk when viewed almost along the tangent of the orbit.
   const track=luminous(0xffffff,.987),gap=.327;
   track.side=T.FrontSide;
   const wire=patch(path,244,8,(u,v)=>{
     const d=u*(tau-2*gap),a=PI/2+gap+d;
     const r=clamp(min(u,1-u)*(tau-2*gap)/.463);
     const w=r*r*(3-2*r),b=tau*v,h=.00347*(.45+.55*w);
     return [...around(a,1.746+h*cos(b),h*sin(b)),0xa1c6e8,.296*w]
   },track);
   smoothJoin(wire,244,8,false);
   wire.userData.optics=[.14,.84,true];
   for(let i=8;i<=64;i++){
     const a=PI/2+tau*i/72;
     const r=i%9===0?.0126:i%3===0?.0071:.0047;
     oval(path,...around(a,1.746,0),r,r,r,i%9===0?champagne:0x71a3c6,i%9===0?2:1,8)
   }

   // Exact damped motion in degrees. Carry velocity across the 360°
   // seam, including another tap before the current turn has settled.
   let aim=s.angle||0,error=0,velocity=0,last=-1;
   function longitude(t){
     const requested=s.angle||0;
     if(last<0||t<last||s.frozen){
       error=velocity=0
     }else{
       const dt=t-last,damping=11.4;
       error-=(requested-aim+360)%360;
       const rate=velocity+damping*error;
       const falloff=Math.exp(-damping*dt);
       error=(error+rate*dt)*falloff;
       velocity=(velocity-rate*damping*dt)*falloff
     }
     aim=requested;last=t;
     return 150+aim+error+3.163*t
   }
   return {
     fps:24,release,
     tap(){s.angle=((s.angle||0)+45)%360},
     draw(t){
       const mode=clamp(s.light|0,0,2);
       const angle=longitude(t);
       globe.rotation.y=angle*PI/180;
       clouds.rotation.y=(angle+(mode===0?.654*sin(.183*t):1.062*t))*PI/180;
       terrains.forEach((p,i)=>p.visible=i===mode);
       cirrus.forEach((p,i)=>p.visible=i===mode);
       clouds.visible=s.clouds!==false;
       aurora.visible=mode!==1;
       extra.visible=mode===2;
       aurora.rotation.set(.018*sin(1.363*t),.092*sin(.718*t),.021*cos(.95*t));
       extra.rotation.set(.011*cos(.887*t),-.157*cos(.569*t),.026*sin(1.67*t));
       path.rotation.y=lunar.rotation.y=t*.177;
       path.visible=lunar.visible=s.moon!==false;
       // Same light vector as the baked twilight map. Transform it first
       // into the inclined orbital plane, then into the Moon's frame.
       const a=angle*rad+.305;
       const ray=vec(cos(a)*cos(.192),sin(.192),-sin(a)*cos(.192));
       ray.applyQuaternion(axis.quaternion);
       hand.rotation.y=Math.atan2(ray.x,ray.z);
       const delta=vec(cos(lunar.rotation.y),0,-sin(lunar.rotation.y)).applyQuaternion(incline.quaternion);
       rider.rotation.y=Math.atan2(delta.x,delta.z);
       rider.visible=lunar.visible;
       ray.applyQuaternion(incline.quaternion.clone().invert());
       umbra.yaw.rotation.y=Math.atan2(-ray.z,ray.x)-lunar.rotation.y;
       umbra.rise.rotation.z=Math.asin(clamp(ray.y,-1,1));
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
