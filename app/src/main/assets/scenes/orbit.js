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
 function terminator(anchor,r,name,depth=.917,tint=0x0b1021,n=80){
   const yaw=group(anchor,name+'Yaw'),rise=group(yaw,name+'Rise');
   const shadow=luminous(0xffffff,.986);
   shadow.side=T.FrontSide;
   const field=patch(rise,n,n/2,(u,v)=>{
     const a=tau*u,b=PI*v,x=sin(a)*sin(b),y=-cos(b),z=cos(a)*sin(b);
     const lit=clamp((x+.112)/.237);
     const hue=rgb(tint,0x536687,.168*pow(max(0.,1.+min(x,0)),6));
     return [x*r,y*r,z*r,hue,depth*(1-lit*lit*(3.-2.*lit))]
   },shadow,2);
   smoothJoin(field,n,n/2,true,true);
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
   // Air post. The craft flies along local +X with the planet beneath
   // its wheels. The route joint maps this frame to a great circle.
   function airPost(){
     const route=group(globe,'AirRoute'),track=group(route,'AirTrack');
     const gate=group(route,'AirEnd'),arc=group(route,'AirArc');
     const plane=group(arc,'Airframe',0,1.359,0),bank=group(plane,'Bank');
     const ivory=0xffefc2,brass=0xffb950,red=0xd33625,orange=0xff711b,blue=0x087b82;
     const pine=0x0a3949,metal=0x26323e,grey=0x6c7582,black=0x1b1b22;
     const fade=(a,b,x)=>{const u=clamp((x-a)/(b-a));return u*u*(3-2*u)};
     const bump=(u,p=1)=>pow(sin(PI*clamp(u)),p);
     const torus=(g,x,y,z,r,t,c,m=1,n=40)=>mesh(g,new T.TorusGeometry(r,t,8,n),c,m,x,y,z);
     function barrel(g,x,profile,c,m=1,n=44){
       const o=turn(g,x,0,0,profile,c,m,n);
       o.rotation.z=-PI/2;
       return o
     }
     // Oval monocoque, split paint at the chine, hand-laid pinstripes.
     function hull(u){
       const x=-.205+.343*u;
       const w=pow(u,.446)*(.013+.043*fade(.04,.663,u))*(1-.166*fade(.756,1,u));
       const h=w+.0031*bump(u,.46);
       return [x,.011*(1-u),w,h]
     }
     const body=patch(bank,63,56,(u,v)=>{
       const [x,y,w,h]=hull(u),a=tau*v,z=cos(a),b=sin(a);
       const line=b+.19-.126*sin(u*6);
       const upper=rgb(0x005761,0x0ac2b2,.57+.226*cos(6*u)+.103*b);
       const c=rgb(0x0b354a,upper,fade(-.13,.26,line));
       c.lerp(color(ivory),fade(.091,.01,abs(line))*.95);
       c.lerp(color(orange),.872*fade(.091,.022,abs(line+.194)));
       return [x,y+b*h,w*z,c]
     },0xffffff,1);smoothJoin(body,63,56,false);
     k.etch(body,3,(u,v,x,y)=>1+.024*cos(207*v)+.027*cos(117*u)-.061*pow(.5+.5*cos(tau*u*9),19));
     // Polished radial cowl, valve heads and short brass exhausts.
     barrel(bank,.124,[[.046,-.014],[.050,-.012],[.052,-.009],[.053,.008],[.052,.028],[.049,.035],[.044,.038],[.039,.038],[.039,.032],[.040,-.014]],red,1,64);
     barrel(bank,.124,[[.039,.029],[.039,.037],[.041,.039],[.044,.039],[.046,.038],[.049,.035]],brass,3);
     barrel(bank,.115,[[.05,-.004],[.052,-.002],[.052,.001],[.05,.004]],ivory);
     barrel(bank,.135,[[0,0],[.046,0],[.045,.006],[0,.006]],metal);
     for(let i=0;i<9;i++){
       const g=group(bank,'',.146,0,0);g.rotation.x=tau*i/9;
       cyl(g,.003,.025,0,.0094,.006,.027,grey,4,9);
       for(let j=0;j<4;j++)cyl(g,.003,.022+.004*j,0,.009,.009,.0017,black,1,9);
       stick(g,[.011,.012,-.006],[.011,.034,.002],.0014,.0014,champagne,3,6);
       oval(g,.011,.034,.002,.003,.003,.003,metal,1,7)
     }
     for(const d of [-1,1]){
       for(let j=0;j<3;j++){
         const x=.098-.0091*j;
         sweep(bank,[[x,-.022,.027*d],[x-.004,-.025,.044*d],[x-.013,-.031,.049*d]],
           u=>.004+.0017*u,0x91462a,1,10,9);
         oval(bank,x-.013,-.031,.049*d,.002,.004,.003,black,0,7)
       }
     }
     const rotor=group(bank,'Propeller',.174,0,0);
     barrel(rotor,0,[[0,-.026],[.017,-.025],[.019,-.016],[.017,.012],[.014,.019],[.007,.024],[0,.025]],brass,3,36);
     for(let i=0;i<2;i++){
       const blade=group(rotor);blade.rotation.x=PI*i;
       const m=patch(blade,37,14,(u,v)=>{
         const a=tau*v,w=.0117*bump(u,.384)+.0036*(1-u),twist=-.636+.708*u;
         const thick=cos(a)*.0037*bump(u,.48),z=sin(a)*w;
         let c=rgb(0x30191b,0x98532c,.42+.28*cos(3.997*a+u*4));
         c.lerp(color(ivory),fade(.789,.807,u));c.lerp(color(red),fade(.893,.902,u));
         return [thick*cos(twist)+z*sin(twist),.012+.073*u,z*cos(twist)-thick*sin(twist)+.003*sin(u*5),c]
       },0xffffff,1);smoothJoin(m,37,14,false)
     }
     // Rounded, cambered biplane wings. A raised rib every second bay,
     // a visible hinge gap, staggered tips and a narrow leading-edge cuff.
     function foil(parent,length,chord,paint,tail=false){
       const g=group(parent);
       for(const d of [-1,1]){
         const n=tail?28:76;
         const wing=patch(g,n,32,(u,v)=>{
           const a=tau*v,p=.5*(1-cos(a));
           const tip=fade(tail?.46:.844,1,u);
           const span=1-.116*u*u-.176*tip;
           const shrink=sqrt(max(0,1-tip*tip));
           const w=chord*span*shrink;
           const x=w*(.5-p)-u*u*chord*(tail?.183:.089);
           const z=d*u*length;
           const rib=.979+.038*pow(.5+.5*cos(tau*9.5*u),6);
           const y=w*(.014*sin(PI*p)+.069*sin(a)*(1.248-.79*p))*rib+(tail?0:.0093*u*u);
           const shade=.823+.167*sin(a)-.145*pow(.5+.5*cos(tau*9.5*u),6);
           const c=rgb(0x963718,paint,shade);
           c.lerp(color(ivory),fade(.766,.782,u));
           c.lerp(color(blue),fade(.812,.813,u)*(1-fade(.855,.859,u)));
           c.lerp(color(red),fade(.879,.889,u));
           c.lerp(color(champagne),.78*fade(.032,.006,p));
           c.lerp(color(0x593320),.496*fade(.054,.009,abs(p-.778))*fade(.31,.411,u));
           return [x,y,z,c]
         },0xffffff,1,d<0);
         smoothJoin(wing,n,32,false);
         k.etch(wing,3,(u,v,x,y)=>1+.016*cos(y*.927)+.024*sin(19*tau*u))
       }
       return g
     }
     const lower=foil(bank,.217,.107,0xf5a325);
     lower.position.set(.042,-.024,0);
     const upper=foil(bank,.243,.113,0xffb228);
     upper.position.set(.061,.068,0);
     const stabilizer=foil(bank,.098,.071,0xf99116,true);
     stabilizer.position.set(-.167,.016,0);
     // The vertical stabiliser and movable rudder share a swept outline.
     const fin=patch(bank,27,32,(u,v)=>{
       const a=tau*v;
       const r=.032*(1-.37*u)*sqrt(1-pow(u,4));
       const x=-.161-.015*u+r*cos(a);
       const c=rgb(red,orange,.43+.5*cos(a));c.lerp(color(ivory),fade(.643,.686,u));
       c.lerp(color(blue),fade(.826,.867,u));
       c.lerp(color(pine),.52*fade(.156,.023,abs(cos(a)+.411)));
       return [x,.011+.067*u,r*.219*sin(a),c]
     },0xffffff);smoothJoin(fin,27,32,false);
     for(const d of [-1,1]){
       const low=(x,z)=>[x,-.019,d*z],high=(x,z)=>[x,.073,d*z];
       for(const x of [.018,.093]){
         stick(bank,low(x,.141),high(x+.017,.158),.0032,.003,pine,1,9);
         stick(bank,[x,.027,d*.033],high(x+.014,.062),.002,.002,metal,1,8);
         for(const p of [low(x,.141),high(x+.017,.158)])oval(bank,...p,.006,.004,.005,brass,3,8)
       }
       stick(bank,low(.018,.141),high(.11,.158),.0008,.0008,ivory,1,5);
       stick(bank,low(.093,.141),high(.035,.158),.0008,.0008,ivory,1,5);
       stick(bank,low(.033,.036),high(.035,.158),.0007,.0007,champagne,1,5);
       stick(bank,high(.035,.041),low(.033,.141),.0007,.0007,champagne,1,5);
       const lamp=d<0?0xff3428:0x46ffc3;
       oval(bank,.065,.078,d*.241,.011,.0043,.005,metal,1,10);
       oval(bank,.068,.079,d*.244,.006,.0046,.004,lamp,2,10);
       // Small roundel in the yellow fabric echoes the turquoise app mark.
       const badge=group(upper,'',.001,.0136,d*.155);
       badge.rotation.x=d<0?-.034:.034;
       cyl(badge,0,0,0,.019,.019,.0015,ivory,1,28);
       cyl(badge,0,.0011,0,.0147,.0147,.001,blue,1,26);
       oval(badge,.005,.0018,-.004,.0056,.001,.0056,0xffcf35,2,11);
       sweep(badge,[[-.011,.002,.005],[-.007,.002,.001],[.002,.002,.005],[.01,.002,.004]],
         .0017,ivory,0,11,6);
       const wheel=[.071,-.069,d*.056];
       for(const a of [[.101,-.02,.026*d],[.004,-.023,.021*d]])stick(bank,a,wheel,.0029,.0025,grey,3,9);
       torus(bank,...wheel,.018,.0064,black,0,32);
       const hub=cyl(bank,...wheel,.014,.014,.009,orange,1,21);hub.rotation.x=PI/2;
       torus(bank,.071,-.069,d*.061,.011,.0016,brass,3,16);
       oval(bank,.071,-.069,d*.061,.005,.005,.003,ivory,3,10)
     }
     stick(bank,[.071,-.069,-.058],[.071,-.069,.058],.0024,.0024,metal,3,7);
     stick(bank,[-.174,0,0],[-.194,-.029,0],.0027,.0024,0x77431f,0,8);
     torus(bank,-.194,-.029,0,.0065,.0026,black,0,14);
     // Open cockpit, goggles and a trailing silk scarf.
     const pilot=group(bank,'',-.047,.039,0);
     const rim=torus(pilot,0,0,0,.023,.003,0x913d1d);
     rim.rotation.x=PI/2;rim.rotation.y=.238;rim.scale.x=1.414;
     oval(pilot,0,-.003,0,.03,.009,.022,0x3a1f15,0,19);
     oval(pilot,-.003,.01,0,.021,.018,.018,red,5,19);
     const cap=group(pilot,'Pilot',0,.026,0);
     oval(cap,-.002,0,0,.022,.021,.021,0x7b351a,5,26);
     oval(cap,.008,-.004,0,.015,.017,.018,0xf4b57a,0,22);
     oval(cap,.021,-.006,0,.005,.004,.008,0xffcc92,0,13);
     oval(cap,.025,-.004,0,.003,.003,.004,black,0,10);
     for(const d of [-1,1]){
       oval(cap,-.006,.017,.013*d,.009,.008,.008,0x8e3e18,0,16);
       oval(cap,-.002,-.002,.02*d,.011,.012,.004,0x3c281e,1,14);
       oval(cap,-.002,0,.022*d,.008,.008,.003,brass,3,15);
       const glass=group(cap,'',.018,.004,.009*d);
       glass.rotation.y=-.477*d;
       oval(glass,0,0,0,.005,.011,.011,brass,3,18);
       oval(glass,.003,0,0,.005,.009,.009,0x0a3547,3,17);
       oval(glass,.007,.003,.001*d,.0012,.0027,.0034,0x8adaff,2,9)
     }
     const scarf=group(pilot,'Silk',-.016,.014,.004);
     for(const d of [-1,1]){
       patch(scarf,32,6,(u,v)=>{
         const x=-.084*u*(d<0?1:.731);
         const y=.0047*sin(8*u+1.21*d)+.009*u+.0085*(v-.5)+.0046*d;
         const z=.014*u*d+.004*cos(5.1*u+.397*v+d);
         return [x,y,z,rgb(red,0xffb48d,.061+.238*v+.474*fade(.042,.018,abs(.843-u)))]
       },0xffffff)
     }
     const glass=new T.MeshPhongMaterial({color:0x89e2fa,shininess:61,side:T.DoubleSide,transparent:true,opacity:.449,depthWrite:false});
     glass.userData.finish=3;
     function screen(u,v){
       const a=(u-.5)*PI,x=.022*cos(a)*(1-.312*v);
       return [.027+x-.005*v,.007+.021*v*(.641+.359*cos(a)),.027*sin(a)]
     }
     patch(pilot,24,8,screen,glass);
     sweep(pilot,Array.from({length:13},(_,i)=>screen(i/12,1)),.0011,brass,3,24,7);
     // Route markings touch the globe. A dot is never stretched through
     // the planet, including on a polar or nearly antipodal itinerary.
     function landing(parent,name,tint){
       const flag=group(parent,name,0,1.284,0);
       ring(flag,0,0,0,.048,.005,ivory,2,32);
       ring(flag,0,.002,0,.032,.008,tint,2,26);
       oval(flag,0,.006,0,.015,.012,.015,champagne,2,12);
       const echo=group(flag,name+'Ripple');
       ring(echo,0,.004,0,.065,.0028,tint,2,36);
       return {flag,echo}
     }
     const start=landing(route,'AirFrom',0x45ffe3),end=landing(gate,'AirTo',0xff9f2b);
     const dots=[];
     for(let i=0;i<32;i++){
       const pin=group(track,'Leg'+i,0,1.282,0);
       oval(pin,0,0,0,.0131,.008,.0095,i%4===0?0xffdd84:0xaafde9,2,10);
       dots.push(pin)
     }
     const contrails=[];
     for(let i=0;i<11;i++){
       const trail=group(route,'Wake'+i,0,1.365,0);
       for(const d of [-1,1])oval(trail,0,0,.159*d,.017,.0081,.0074,0xf6fcff,2,9);
       contrails.push(trail)
     }
     route.visible=false;
     return {route,track,gate,arc,plane,bank,rotor,scarf,start,end,dots,contrails,compass}
   }
   k.airPost=airPost();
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
 const fields=[[-2.271,.486,.91,.29],[-1.421,-.293,.63,-.41],[-.249,.297,1.16,-.33],
   [.586,-.503,.66,.216],[1.218,.196,.88,.527],[1.946,-.379,1.08,.23],
   [2.593,.424,.517,-.876],[3.068,-.197,1.03,-.736]];
 const sun=group(ecliptic,'SolarCrown'),sol=group(sun,'Sol');
 const disc=group(sol,'SolarDisc'),fine=group(sol,'SolarFine');
 sphere(disc,.52,'SolarAtlas','orbit/photosphere.jpg',52,[.247,.946,true]);
 k.aura(disc,0,0,0,.658,0xff9c29,.52,.783,6,26);
 k.aura(disc,0,0,0,.824,0xff5223,.117,.771,4,20);
 sphere(fine,.52,'Photosphere','orbit/photosphere.jpg',172,[.338,.707,true]);
 const flares=[];
 // Attach each moving loop to its pair of magnetic footpoints. Rotation
 // about local X aligns it with the long axis of its sunspot group.
 fields.forEach(([lon,lat,size,tilt],i)=>{
   const disk=group(fine);
   disk.rotation.set(tilt,lon,lat,'YZX');
   const arch=group(disk,'Prominence'+i,.516,0,0);
   flares.push(arch);
   const angle=i*2.39996,lean=.017*sin(angle+1);
   function flow(t,j){
     const b=PI*t,l=sin(b),q=cos(b),drift=sin(11*t+2*j+angle);
     const d=l*(.094-.031*j+.006*drift+.002*sin(31*t+3*j))-.006;
     const a=.048*q*(1+.58*l-.094*j)+.011*l*sin(4*t+j*.673+angle);
     const f=lean*l+.018*sin(2*b+1.12*j+angle)*l+.022*l*(j-.41);
     return [d*size,a*size,f*size]
   }
   const veil=luminous(0xffffff,.89);
   const chart=patch(arch,46,19,(u,v)=>{
     const strand=v*1.64-.242;
     const beam=.385+.251*cos(4*u+54*v)+.175*sin(6*v-19*u+angle)+.068*sin(83*u+v);
     const alpha=pow(max(0,sin(PI*v)),.482)*beam;
     const hot=clamp(v*.513+.405*beam+.213*cos(5*u));
     return [...flow(u,strand),rgb(0xe6380a,0xffb21c,hot),alpha]
   },veil,2);
   chart.userData.optics=[.092,.911,false];
   for(let j=0;j<7;j++){
     const rail=Array.from({length:27},(_,n)=>flow(n/26,j*.194-.091));
     sweep(arch,rail,u=>(.00052+.00127*abs(cos(PI*u)))*(.767+.313*cos(j+16*u+angle))*size,
       u=>rgb(0xf85311,0xffe897,.34+.307*cos(4*j+u*12+angle)+.256*abs(cos(PI*u))),2,33,5)
   }
   for(let j=0;j<8;j++){
     const a=(j%2===0?.041:-.043)*size,b=(j-3.5)*.006*size;
     const h=(.011+.044*(.5+.5*sin(angle+j*17.79)))*size;
     const path=[[-.004,a,b],[h*.72,a*.86,b+.007],[h,a*.756,b+.011],[h*.93,a*.461,b+.017]];
     sweep(arch,path,t=>.00139*(1.01-t),t=>rgb(0xffdd63,0xe94e12,t),2,8,4)
   }
 });
 // Tangled, fine spicules over the quiet surface. Batch them into one
 // opaque draw. Slightly curve each bundle away from the local normal.
 for(let i=0;i<587;i++){
   const a=2.399963*i,h=Math.asin((2*i+1)/587-1);
   const g=group(fine);g.rotation.set(0,a,h);
   const d=.006+.021*rnd()**2,tilt=rnd()-.5;
   for(let j=-1;j<=1;j++){
     const y=.0041*j;
     const w=d*(1-.211*abs(j));
     const path=[[.518,y,0],[.52+w*.619,y+w*.15,w*tilt*.52],[.52+w,y+w*.352,w*tilt]];
     sweep(g,path,q=>.00155*(1.04-q),u=>rgb(0xffc656,0xf14f0c,u*.57+.227*abs(j)),2,3,3)
   }
 }
 k.aura(fine,0,0,0,.591,0xff731e,.219,.883,9,52);
 k.aura(fine,0,0,0,.747,0xf85318,.146,.746,9,44);
 k.aura(fine,0,0,0,.903,0xec3d18,.046,.74,6,32);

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
 const closeup=[3.541,3.541,2.34,3.541,2.134,1.532,2.004,2.28];
 const obliquity=[.034,177.36,-23.44,-25.19,3.13,-26.73,97.77,-28.32];
 const flat=[1,1,.997,.994,.935,.902,.977,.983];
 const tracks=[],moons=[];
 // Keep the close-up terrain out of the full dial. The fine grid is
 // registered to the VTAD color projection offline, including the seam.
 function landscape(p,r,i){
   if(i===2)return earthMesh(r,240)(p,'Home','day',[.698,.303,true]);
   const name=files[i],wind=i===1||i>=6?'-weather':'';
   const file='orbit/'+name+wind+'.jpg';
   if(i!==0&&i!==3){
     const shade=i===1?[.651,.298,true]:i===5?[.614,.219,true]:[.771,.246,true];
     return sphere(p,r,names[i],file,i<6?154:144,shade)
   }
   const field=s.terrain?.[name]||Uint8Array.from(atob(window.CONFIG.planetDEM[name]),q=>q.charCodeAt(0));
   if(field.length!==720*361)throw Error('Invalid relief for '+name);
   const cols=240,rows=120,geo=new T.SphereGeometry(r,cols,rows);
   const pos=geo.attributes.position;
   const height=(x,y)=>{
     const a=field[clamp(y,0,360)*720+(x+720)%720];
     return i===0?(a*45-6000)*3.72/2439700:(a*125-9000)*1.52/3389500
   };
   for(let y=0;y<=rows;y++)for(let x=0;x<=cols;x++){
     const j=y*(cols+1)+x;
     const k=1+height(3*x,3*y);
     pos.setXYZ(j,pos.getX(j)*k,pos.getY(j)*k,pos.getZ(j)*k)
   }
   geo.computeVertexNormals();
   const n=geo.attributes.normal,tangent=vec(),up=vec(),unit=vec();
   // The surface normals preserve ridges between vertices by sampling
   // the 0.5 degree slope, with a smooth pole transition.
   for(let y=1;y<rows;y++)for(let x=0;x<=cols;x++){
     const j=y*(cols+1)+x,lat=PI*(.5-y/rows),lon=tau*(x/cols-.5);
     const east=(height(3*x+1,3*y)-height(3*x-1,3*y))/(rad*max(.146,cos(lat)));
     const north=(height(3*x,3*y-1)-height(3*x,3*y+1))/rad;
     tangent.set(-sin(lon),0,-cos(lon));
     up.set(-sin(lat)*cos(lon),cos(lat),sin(lat)*sin(lon));
     unit.fromBufferAttribute(n,j).addScaledVector(tangent,-.781*east).addScaledVector(up,-.781*north).normalize();
     n.setXYZ(j,unit.x,unit.y,unit.z)
   }
   const body=surface(p,geo,names[i],file,[.759,.181,true]);
   return smoothJoin(body,rows,cols,false,true)
 }
 const ease=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 // Periodic value noise in longitude. Place the shear before the last
 // octaves so that the ribbons carry small-scale hooks along their edges.
 const currents=[0,3.687,.917,.612,1.292,1.036,-.694,2.163];
 const fieldSeed=new Float32Array(256*256);
 for(let n=0,x=33613;n<fieldSeed.length;n++){
   x=(Math.imul(x,1664525)+1013904223)>>>0;
   fieldSeed[n]=x/2147483648-1
 }
 function curl(u,v,bands,layers){
   const x=u*bands,y=v*layers,i=Math.floor(x),j=Math.floor(y);
   const p=(i%bands+bands)%bands,q=(p+1)%bands;
   const a=(j&255)*256,b=((j+1)&255)*256;
   const f=x-i,g=y-j,w=f*f*(3-2*f),d=g*g*(3-2*g);
   return (1-d)*((1-w)*fieldSeed[a+p]+w*fieldSeed[a+q])+
     d*((1-w)*fieldSeed[b+p]+w*fieldSeed[b+q])
 }
 let vaporGrid;
 function winds(g,r,i){
   const dye=luminous(0xffffff,.968);dye.side=T.FrontSide;
   // The bright deep atmosphere is part of the colour map. Only the
   // translucent high-altitude haze turns at a second angular velocity.
   dye.map=k.mapTile(448,224,(u,v)=>{
     const lat=(v-.5)*PI,belt=cos(lat),polar=abs(sin(lat)),lon=tau*u;
     const join=ease(.001,.19,belt);
     const offset=cos(3*lon+3*sin(3*lat))+sin(2*lon-7*lat);
     const x=u+.167*sin(5*lat+1.63*i+.17*offset)+.461*i;
     let y=v+.0061*belt*offset;
     const drift=curl(x,y+.23*i,9,26);
     y+=.0091*drift;
     const plume=curl(x+.017*drift,y,26,71);
     y+=.0049*plume;
     const eddy=curl(x,y,57,156);
     const stripe=sin(81*y+1.313*drift+1.49*sin(21*lat));
     const cloud=clamp(.51+.573*drift+.364*plume+.199*eddy+.126*stripe);
     if(i===3){
       const ice=ease(.862,.996,polar+.028*eddy)*(.387+.124*plume*join);
       return [237,187+53*polar,149+94*polar,ice+.111*cloud*cloud*join]
     }
     const depth=cloud*cloud*join;
     if(i===1)return [102,49,26,.255*depth];
     if(i===6)return [21,85,101,.218*depth];
     if(i===7)return [19,29,94,.244*depth];
     return [116+32*cloud,76+39*cloud,58+28*cloud,(i===5?.183:.13)*depth]
   });
   let layer;
   if(vaporGrid)layer=mesh(g,vaporGrid,dye);
   else{
     layer=patch(g,136,68,(u,v)=>{
       const a=tau*u,h=v*PI;
       return [sin(a)*sin(h),-cos(h),cos(a)*sin(h)]
     },dye);
     smoothJoin(layer,136,68,true,true);
     vaporGrid=layer.geometry
   }
   const R=r*(i===3?1.0079:1.00187);
   layer.scale.set(R,R*flat[i],R);
   layer.userData.optics=[.244,.684,true];
   layer.renderOrder=3;layer.name='Strata'+i
 }
 // Narrow annuli fall well below a pixel at oblique viewing angles.
 // Preserve their integrated optical density during minification.
 function annulus(paint){
   const map=k.mapTile(1024,256,paint);
   map.minFilter=T.LinearMipmapLinearFilter;map.generateMipmaps=true;
   map.anisotropy=4;map.needsUpdate=true;
   return map
 }
 function ringLight(i){
   const a=obliquity[i]*rad,px=i===5?-.653:-.733,py=i===5?.634:.424;
   return vec(px*cos(a)+py*sin(a),py*cos(a)-px*sin(a),i===5?.431:.531).normalize()
 }
 // One radial scattering profile drives both the visible rings and the
 // shadows on the planet. Evaluate the ray in the ring plane, accounting
 // for Saturn's oblateness in the planet-on-ring direction.
 function cassini(g,r){
   const tab=s.terrain?.ring||Uint8Array.from(atob(window.CONFIG.planetDEM.ring),q=>q.charCodeAt(0));
   if(tab.length!==4096)throw Error('Incomplete ring profile');
   const light=ringLight(5);
   const projected=vec(light.x,light.y/flat[5],light.z).normalize();
   const inner=1.232,outer=2.331;
   const dust=(t,k)=>{
     const i=clamp(Math.floor(t*1024),0,1023);
     return tab[i*4+k]
   };
   const split=t=>1-.706*Math.exp(-576*abs(t-.834))-.497*Math.exp(-447*abs(t-.953))-
     .263*Math.exp(-218*abs(t-.328));
   function ringTint(u,v){
     const d=inner+(outer-inner)*u,a=v*tau;
     const reach=-d*(sin(a)*projected.x+cos(a)*projected.z);
     const shadow=reach>0?1-ease(.89,1.056,d*d-reach*reach):0;
     const pale=.852+.094*sin(193*u+.371*cos(u*116))+.047*sin(842*u)+.031*sin(51*u);
     const hue=(1-.784*shadow)*pale;
     const ice=sqrt(clamp(dust(u,3)/255));
     return [dust(u,0)*hue+3*shadow,dust(u,1)*hue*.954+7*shadow,
       dust(u,2)*hue*(.986-.107*ice)+16*shadow,clamp(dust(u,3)/255*split(u))]
   }
   const satin=luminous(0xffffff,.989);
   satin.map=annulus(ringTint);
   const disc=patch(g,6,234,(u,v)=>around(v*tau,r*(inner+(outer-inner)*u),0),satin);
   smoothJoin(disc,6,234,false);
   disc.renderOrder=7;
   disc.userData.optics=[.464,.644,false];
   disc.name='RingDust';

   const coat=luminous(0xffffff,.984);
   coat.side=T.FrontSide;
   coat.map=k.mapTile(724,326,(u,v)=>{
     const a=u*tau,h=v*PI,x=sin(a)*sin(h),z=cos(a)*sin(h),y=-cos(h)*flat[5];
     const depth=-y/light.y;
     if(depth<=0)return [29,26,42,0];
     const b=x+depth*light.x,c=z+depth*light.z;
     const t=(sqrt(b*b+c*c)-inner)/(outer-inner);
     const reaches=sqrt(1+(1/(flat[5]*flat[5])-1)*light.y*light.y);
     const visible=ease(-.021,.116,(x*light.x+y*light.y/flat[5]**2+z*light.z)/reaches);
     const cover=dust(t,3)/255*split(t)*ease(0,.022,t)*(1-ease(.966,1,t));
     return [45,30,44,.814*visible*cover]
   });
   const R=1.0027*r;
   const band=patch(g,132,66,(u,v)=>{
     const a=u*tau,b=v*PI;
     return [R*sin(a)*sin(b),-R*flat[5]*cos(b),R*cos(a)*sin(b)]
   },coat);
   smoothJoin(band,132,66,true,true);
   band.userData.optics=[.051,.908,true];
   band.renderOrder=6;
   band.name='RingShadow'
 }
 // The ice giants have narrow, separated rings and diffuse dust sheets.
 // Positions are from the PDS Ring-Moon Systems Node. The ribbons are
 // wider in this miniature. Neptune's rings share a radial compression.
 function iceRings(g,r,i){
   const ice=i===6;
   const low=ice?31100:40100,high=ice?52400:63700;
   const scale=ice?1/25559:.622/24764;
   const lanes=ice?[
     // Centre, apparent Gaussian half width, optical weight, eccentricity.
     [36639,1437,.022,0],[39600,1291,.057,0],
     [41838,66,.293,.00102],[42234,82,.328,.0019],[42571,72,.27,.00106],
     [44718,119,.462,.00076],[45661,94,.381,.000442],
     [47176,78,.287,0],[47627,89,.359,.001092],[48300,102,.506,0],
     [50024,71,.161,0],[51149,141,.695,.00794]
   ]:[
     [42000,1087,.081,0],[53200,197,.266,0],[55200,1822,.059,0],
     [57200,399,.088,0],[61953,147,.075,0],[62933,186,.38,0]
   ];
   const light=ringLight(i);
   const sunDir=vec(light.x,light.y/flat[i],light.z).normalize();
   const mat=luminous(0xffffff,.97);
   mat.map=annulus((u,v,rand)=>{
     const km=low+u*(high-low),a=v*tau,d=km*scale;
     const ray=-d*(sin(a)*sunDir.x+cos(a)*sunDir.z);
     const dark=ray>0?1-ease(.932,1.086,d*d-ray*ray):0;
     const dust=(ice?.021:.013)*ease(0,.15,u)*ease(1,.059,u);
     let w=dust,p=0;
     for(const [R,width,weight,e] of lanes){
       const warp=R===62933?74*sin(7*a):R===48300?31*sin(2*a):0;
       const off=km-R+e*R*cos(a+.917*p)+warp;
       const q=off/width;
       if(abs(q)<3.7)w+=weight*Math.exp(-q*q*.831);
       p++
     }
     const haze=.89+.068*sin(.00281*km)+.116*rand();
     const I=(1-.676*dark)*haze;
     return [I*(ice?157:189),I*(ice?197:188),I*221,clamp(1.23*w*(.872+.234*rand()))]
   });
   const plane=patch(g,5,304,(u,v)=>around(v*tau,r*scale*(low+u*(high-low)),0),mat);
   smoothJoin(plane,5,304,false);
   plane.name=ice?'Epsilon':'Adams';
   plane.userData.optics=[.194,.776,false];plane.renderOrder=7;
   if(!ice){
     const arcs=group(g,'NeptuneArcs');
     const bright=luminous(0xffffff,.936);
     // Embed the five concentrated arcs in a single rotating chart.
     const beam=patch(arcs,6,134,(u,v)=>{
       const deg=44*v-6;
       let light=0;
       for(const [a,size,power] of [[0,3.2,.79],[10.7,1.31,.618],[14.39,.98,.536],[26.39,1.4,.475],[33.69,.99,.323]])
         light+=power*Math.exp(-(((deg-a)/size)**2));
       const h=sin(u*PI);
       const point=around(deg*rad,(62933+586*(u-.5))*scale*r,0);
       return [...point,rgb(0x719ec7,0xbdd8ec,h),light*h]
     },bright,2);
     beam.userData.optics=[.342,.668,false];beam.renderOrder=8;
     return arcs
   }
 }
 // A slim, double-sided scale belongs to the plane of the outer
 // orbit. Even at conjunction its inner lip clears Neptune's atmosphere.
 function graduatedRim(g){
   turn(g,0,0,0,[[5.769,-.019],[5.781,-.034],[5.826,-.034],[5.842,-.018],
     [5.842,.018],[5.826,.034],[5.781,.034],[5.769,.019],[5.769,-.019]],ink,1,352);
   for(const y of [-.026,.026]){
     ring(g,0,y,0,5.775,.0096,0xc49c64,3,352,6);
     ring(g,0,y,0,5.832,.011,0xe6b46e,3,352,6)
   }
   for(let t=0;t<180;t++){
     const a=tau*t/180,heavy=t%15===0,middle=t%5===0;
     const w=heavy?.167:middle?.083:.036;
     const tooth=box(g,...around(a,5.801,0),w,heavy?.079:.063,heavy?.048:.018,
       heavy?champagne:middle?0x8197aa:0x415169,heavy?2:1,0);
     tooth.rotation.y=a;
     if(!heavy)continue;
     const gem=group(g,'',...around(a,5.801,0));
     gem.rotation.y=a;
     box(gem,0,0,0,.068,.084,.068,gold,3,0).rotation.y=PI*.25;
     oval(gem,0,0,0,.028,.057,.028,t%45?0xffd596:glow,2,12)
   }
 }
 const trails=[];
 function spaceAround(i,r){
   return r*(i===5?2.37:i===6?1.756:i===2?1.771:1.103)+.022
 }
 function guideArc(p,i,R,r,active=false){
   const gap=2*Math.asin(spaceAround(i,r)/(2*R));
   const path=new T.TorusGeometry(R,active?.01243:.00664,7,166+i*9,tau-2*gap);
   const line=mesh(p,path,active?0xffbd64:i<4?0x677f91:0x557590,active?2:1);
   line.rotation.set(.5*PI,-gap,0,'YXZ')
 }
 function trail(p,i,R,r){
   const path=group(p,'Trail'+i);
   const hue=[0xe8d2b4,0xffb76e,0x67cef9,0xff8551,0xffba77,0xffdfa8,0x5fe7ef,0x759dff][i];
   guideArc(path,i,R,r);
   const start=2*Math.asin((spaceAround(i,r)+.025)/(2*R));
   const length=.614+.055*i;
   const glow=luminous(0xffffff,.949);
   const brush=patch(path,56,8,(u,v)=>{
     const a=.5*PI-start-length*u;
     const w=(v-.5)*(.086+.0037*i)*(1-u*.953);
     const alpha=(1-u)*pow(max(0,sin(PI*v)),1.381)*(.704+.148*cos(tau*u));
     return [...around(a,R+w,.0031),rgb(0xeffcf6,hue,clamp(3.11*u+.391)),alpha]
   },glow,2);
   brush.userData.optics=[.063,.926,false];
   for(let j=0;j<3;j++){
     const d=.0161-.00321*j;
     const angle=.5*PI-start-length*(.121+.091*j);
     oval(path,...around(angle,R,.003),d,d,d,hue,2,8)
   }
   trails.push(path)
 }
 // Fit perspective exactly rather than guessing from pitch. For each
 // frustum side, project its normal onto the plane of each orbit. The
 // farthest point of a circle is radius times the projected length.
 function distanceToFit(yaw,pitch,tilt){
   const q=1/(.936*Math.tan(18.5*rad)),h=q/view.aspect;
   const sy=sin(yaw),cy=cos(yaw),sp=sin(pitch),cp=cos(pitch);
   const st=sin(tilt),ct=cos(tilt);
   let fit=0;
   function extent(a,R,r){
     const x=-sin(a),y=cos(a)*ct,z=cos(a)*st;
     const forward=abs(x*sy*cp+y*sp+z*cy*cp);
     const right=abs(x*cy-z*sy),up=abs(-x*sy*sp+y*cp-z*cy*sp);
     const vertical=R*sqrt(max(0,1+q*q-(forward-q*up)**2))+r*sqrt(1+q*q);
     const horizontal=R*sqrt(max(0,1+h*h-(forward-h*right)**2))+r*sqrt(1+h*h);
     fit=max(fit,vertical,horizontal)
   }
   extent(tracks[7].plane.rotation.z,5.807,.063);
   for(let i=0;i<8;i++){
     const width=i===5?2.331:i===6?1.748:i===2?1.736:1.078;
     extent(tracks[i].plane.rotation.z,distance[i],radii[i]*width)
   }
   return fit
 }
 // Cast the moons' shadows onto the oblate cloud tops. Work in the
 // unit sphere obtained by undoing the polar compression. Rotate a
 // feathered cap to the near ray intersection and stretch it towards
 // the projected light as the ray approaches the limb.
 const transits=[];
 function eclipse(family,j,r,d,rm,moon){
   const light=ringLight(4);
   light.y/=flat[4];light.normalize();
   const cap=group(family);
   cap.scale.set(r,r*flat[4],r);
   const yaw=group(cap,'Transit'+j);
   const rise=group(yaw,'TransitRise'+j);
   const roll=group(rise,'TransitRoll'+j,1.0037,0,0);
   const ink=luminous(0xffffff,.971);
   const disc=patch(roll,13,42,(u,v)=>{
     const w=1.19*u*rm/r,a=tau*v;
     const alpha=(1-ease(.481,1,u))*(.96-.132*u);
     return [-w*w*.5,w*cos(a),w*sin(a),rgb(0x160f1c,0x4d3441,u*u),alpha]
   },ink,2);
   smoothJoin(disc,13,42,false);
   disc.userData.optics=[.041,.889,false];disc.renderOrder=4;
   const step=()=>{
     const a=moon.rotation.y,mx=d*cos(a),mz=-d*sin(a);
     const dot=mx*light.x+mz*light.z;
     const disc=1-d*d+dot*dot;
     const show=dot>0&&disc>.014;
     yaw.visible=show;
     if(!show)return;
     const mu=sqrt(disc),reach=dot-mu;
     const x=mx-reach*light.x,y=-reach*light.y,z=mz-reach*light.z;
     const h=Math.hypot(x,z);
     yaw.rotation.y=Math.atan2(-z,x);
     rise.rotation.z=Math.atan2(y,h);
     const a0=light.z*x-light.x*z;
     const a1=light.y*h*h-y*(light.x*x+light.z*z);
     roll.rotation.x=Math.atan2(a0,a1);
     const fade=ease(.117,.391,mu);
     roll.scale.set(fade*fade,fade/max(.588,mu),fade)
   };
   transits.push(step)
 }
 let companion;
 function satellite(p,name,r,d,theta,velocity,shade,map){
   const pivot=group(p,name);
   const satellite=group(pivot,'',d,0,0);
   if(map){
     luna(satellite,r,'Satellite');
     companion={pivot,...terminator(satellite,r*1.017,'Companion',.806,0x151425,42)}
   }else{
     const rough=name==='Cordelia'||name==='Ophelia';
     const n=rough?26:48,m=n/2;
     const ion=name==='Galilean0',ice=name==='Galilean1',mist=name==='Titan';
     const rng=rnd()*tau;
     const rocky=patch(satellite,n,m,(u,v)=>{
       const a=tau*u,h=(v-.5)*PI,l=sin(a)*cos(h),b=sin(h),f=cos(a)*cos(h);
       const q=.49*sin(l*7+b*4+f*3+rng)+.351*cos(12*b-f*6)+.203*sin(21*l+b*11);
       const db=1+(rough?.137:mist?.001:.008)*q;
       return [r*l*db,b*r*db*(rough?.831:1),f*r*db*(rough?.902:1)]
     },new T.MeshPhongMaterial({color:0xffffff,shininess:12,specular:0x13161b}));
     smoothJoin(rocky,n,m,true,true);
     const tint=color(shade[0]),high=color(shade[1]);
     const pale=mist?0xffdda3:ice?0xfff9dd:0xf2efe6;
     const painted=k.mapTile(192,96,(u,v,rand)=>{
       const a=tau*u,h=PI*(v-.5),b=sin(h),z=cos(a)*cos(h);
       const warp=curl(u+cos(h*4+rng)*.061,v+rng,11,12);
       const trace=curl(u,v+.012*warp,29,28);
       const crater=clamp(.831*cos(a*5+sin(h*17))+.32*trace);
       const f=(.517*warp+.257*trace+.141*(rand()-.5))*cos(h);
       let r=tint.clone().lerp(high,clamp(.517+f));
       if(ice){
         const gap=abs(sin(7*b+9*z+1.63*warp)*cos(21*z+13*b+trace));
         r.lerp(color(pale),.373).lerp(color(0x784737),.814*(1-ease(0,.14,gap))*cos(h))
       }else if(ion){
         const plume=ease(.33,.756,trace+.513*crater);
         r.lerp(color(0xffed99),.346).lerp(color(0x683315),.831*plume*cos(h))
       }else if(mist){
         r.lerp(color(pale),clamp(.374+.322*b+.191*sin(18*b+warp*.6)))
       }else r.lerp(color(pale),clamp((abs(b)-.746)*1.45+f*.416));
       r.convertLinearToSRGB();
       return [255*r.r,255*r.g,255*r.b]
     });
     rocky.material.map=rocky.material.emissiveMap=painted;
     rocky.material.emissive.setHex(0x636363);
     rocky.userData.optics=[.758,.187,true];
     rocky.name='Skin'+name;
     if(mist)k.aura(satellite,0,0,0,r*1.097,0xffaf54,.237,.866,4,22)
   }

   moons.push({pivot,theta,velocity});
   return pivot
 }
 for(let i=0;i<8;i++){
   const R=distance[i],r=radii[i];
   const angle=[7,3.39,0,1.85,1.3,2.49,.77,1.77][i]*rad;
   const guide=group(dial);
   guide.rotation.z=angle;
   if(i===7)graduatedRim(guide);
   else if(i<5)for(let j=0;j<8;j++){
     const a=tau*j/8,w=j%2?.0098:.014;
     oval(guide,...around(a,R,0),w,w,w,j%2?0x89a5bd:gold,1,8)
   }

   const plane=group(ecliptic,'Plane'+i);
   plane.rotation.z=angle;
   const pivot=group(plane,'Orbit'+i);
   trail(pivot,i,R,r);
   const planet=group(pivot,'Planet'+i,R,0,0);
   // Highlight the entire selected orbit. An extra ring around a
   // planet would eventually cut through the rings of its neighbour.
   const mark=group(pivot,'Mark'+i);
   guideArc(mark,i,R,r,true);
   for(let j=0;j<8;j++){
     const a=tau*(j+.5)/8;
     const bead=box(mark,...around(a,R,0),.036,.028,.036,0xffffc8,2,0);
     bead.rotation.y=a+.785398
   }
   // A fixed obliquity relative to the orbital plane, independent of
   // translation around the sun. Bodies turn about their own polar axes.
   const axis=group(planet,'Axis'+i);
   axis.rotation.z=obliquity[i]*rad;
   const spin=group(axis,'Spin'+i);
   const atlas=group(spin,'Disc'+i),hero=group(spin,'Detail'+i);
   const low=sphere(atlas,r,names[i]+'Disc','orbit/'+files[i]+'.jpg',i>=4?64:44,[.761,.292,true]);
   const ball=landscape(hero,r,i);
   low.scale.y=ball.scale.y=flat[i];
   const weather=i?group(i===2?spin:hero,'Weather'+i):null;
   if(i===2){
     sphere(weather,r*1.014,'WaterClouds','clouds.png',100,[.686,.26,true],0xffffff,.78);
     satellite(planet,'Selene',.024,.231,-39,21,null,'lroc_color_2k.jpg')
   }
   if(i&&i!==2)winds(weather,r,i);
   // Keep the shadow stationary in the lighting frame while the rock
   // or cloud bands rotate underneath. Compensate for axial flattening
   // in the incident light, not by spinning a non-spherical body.
   const tint=[0x1b1c25,0x40212a,0x061633,0x391922,0x241628,0x352728,0x073241,0x081437][i];
   const layer=group(axis);
   const shellRadius=r*(i===2?1.021:i===0||i===3?1.012:1.0051);
   layer.scale.set(shellRadius,shellRadius*flat[i],shellRadius);
   const dark=terminator(layer,1,'Shadow'+i,.885,tint,60);

   let thinRing,ringSystem;
   if(i===5){
     const first=r*1.232,last=r*2.331;
     const rings=new T.RingGeometry(first,last,192,5);
     const a=rings.attributes.position,uv=rings.attributes.uv;
     for(let n=0;n<a.count;n++){
       const dist=Math.hypot(a.getX(n),a.getY(n));
       uv.setXY(n,clamp((dist-first)/(last-first)),.5)
     }
     const gap=surface(axis,rings,'Cassini','orbit/rings.png',[.871,.187,false],0xfff0cd,.981);
     gap.rotation.x=PI*.5;thinRing=gap;
     ringSystem=group(axis,'SaturnRings');
     cassini(ringSystem,r)
   }
   if(i===6){
     thinRing=group(axis,'UranusGuide');
     for(const [m,w] of [[1.49,.0024],[1.573,.0012],[1.716,.0023]])
       ring(thinRing,0,0,0,r*m,w,luminous(0x86b3c3,.369),0,104)
   }
   if(i!==0){
     const shade=[0,0xffb751,0x43a3fa,0xff8955,0xffcaab,0xf8db84,0x56f6e7,0x4796ff][i];
     const edge=k.aura(axis,0,0,0,r*1.063,shade,i===2||i>=6?.168:.072,.937,5,34);
     edge.scale.y=flat[i]
   }
   // Small satellite families are brought into view only on the close-up
   // to avoid intersections in the compressed orbit spacing of the dial.
   let family,arcs;
   if(i>=4){
     family=group(axis,'Family'+i);
     if(i===4){
       const tones=[[0x996439,0xf6d561],[0x81695a,0xfcf4d0],[0x332b2b,0xddccb9],[0x221f23,0xa28e80]];
       for(let j=0;j<4;j++){
         const radius=[.019,.017,.027,.024][j],dist=1.203+.206*j;
         const moon=satellite(family,'Galilean'+j,radius,r*dist,j*124+15,39.7-j*9.34,tones[j]);
         eclipse(family,j,r,dist,radius,moon)
       }
     }else if(i===5)satellite(family,'Titan',.029,r*2.627,14,17.66,[0xd5852b,0xffda83]);
     else if(i===6){
       iceRings(family,r,i);
       satellite(family,'Cordelia',r*.0083,r*49752/25559,59,25.61,[0x706b62,0xe7ded5]);
       satellite(family,'Ophelia',r*.0196,r*53763/25559,261,22.47,[0x696560,0xe4cdb8])
     }else{
       arcs=iceRings(family,r,i);
       const track=group(family);
       track.rotation.z=.397;
       satellite(track,'Triton',.0184,r*1.788,218,-14.89,[0xa99da7,0xffdfbf])
     }
   }
   const speed=[39.48,26.53,20.37,16.47,10.27,7.34,4.74,3.23][i];
   const start=[-30,201,85,331,220,18,152,304][i];
   const spinRate=[6.84,4.82,10.16,9.69,16.34,15.72,12.43,11.11][i];
   const lon=[30,56,150,212,148,66,22,264][i];
   tracks.push({plane,pivot,planet,spin,mark,family,speed,start,spinRate,lon,dark,hero,atlas,ringSystem,thinRing,weather,arcs})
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
     disc.visible=!focus;fine.visible=focus&&chosen===0;
     if(fine.visible)flares.forEach((arm,i)=>{
       const v=t*(.687+.052*i)+i*4.73;
       arm.scale.x=.843+.257*sin(v)+.079*sin(2.49*v);
       arm.rotation.x=.137*sin(.813*v)
     });
     belt.rotation.y=.163*t;
     for(const {pivot,theta,velocity} of moons)pivot.rotation.y=(theta+t*velocity)*rad;
     if(focus&&chosen===5)for(const step of transits)step();
     tracks.forEach(({plane,pivot,planet,spin,mark,family,speed,start,spinRate,lon,dark,hero,atlas,ringSystem,thinRing,weather,arcs},i)=>{
       const active=chosen===i+1;
       plane.visible=!focus||active;
       mark.visible=active&&!focus;
       trails[i].visible=!focus;
       if(family)family.visible=focus&&active;
       const yaw=focus?0:(start+t*speed)*rad;
       pivot.rotation.y=yaw;
       planet.rotation.y=-yaw;
       planet.position.x=focus?0:distance[i];
       planet.scale.setScalar(focus?closeup[i]/radii[i]:1);
       spin.rotation.y=(lon+t*spinRate)*rad;
       if(weather)weather.rotation.y=t*currents[i]*rad;
       atlas.visible=!focus;hero.visible=focus&&active;
       // Overview illuminates each planet from the centre of the dial.
       // A fixed studio key is used when the Sun leaves the window.
       if(thinRing)thinRing.visible=!focus;
       if(ringSystem)ringSystem.visible=active&&focus;
       if(arcs)arcs.rotation.y=(279+t*23.57)*rad;
       const lx=focus?(i===5?-.653:-.733):-cos(yaw);
       const ly=focus?(i===5?.634:.424):0;
       const lz=focus?(i===5?.431:.531):sin(yaw);
       const ob=obliquity[i]*rad;
       const x=lx*cos(ob)+ly*sin(ob);
       const y=(ly*cos(ob)-lx*sin(ob))/flat[i];
       dark.yaw.rotation.y=Math.atan2(-lz,x);
       dark.rise.rotation.z=Math.atan2(y,Math.hypot(x,lz));
       if(i===2){
         companion.yaw.rotation.y=Math.atan2(-lz,lx)-companion.pivot.rotation.y;
         companion.rise.rotation.z=Math.atan2(ly,Math.hypot(lx,lz))
       }
     });
     const yaw=view.yaw+.041,pitch=(focus?.211:.631)+view.pitch;
     const span=chosen===7||chosen===0?14.91:chosen===6||chosen===8?14.44:13.62;
     const radius=focus?max(span,15.43/view.aspect):distanceToFit(yaw,pitch,ecliptic.rotation.x);
     orbit([0,0,0],radius,yaw,pitch,37)
   }
 }
};
