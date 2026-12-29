
// A stone hearth lit by a small volume of animated, turbulent gas. The
// freestanding campfire uses sculpted flame meshes instead for the native SDK.
scenes[75]=scenes[111]=function(k) {
 const {T,scene,root,volume,state:s,view,rnd,PI,tau,cos,sin,abs,sqrt,max,min,clamp,color,rgb,vec,
   group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,lights,dir,shader,plain,backdrop,orbit}=k;
 const gold=0xb98852,iron=0x22212a;
 const {turn,sweep,smoothJoin,pow}=k;
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 const candles=[];
 const base=group(root,'Hearth'),sparks=[],tongues=[];
 const fireLight=new T.PointLight(0xff8226,11,7.4,1.66);
 fireLight.position.set(.07,1.18,.26);
 scene.add(fireLight);
 scene.background=color(0x16141a);
 if(volume)lights(.61);
 else {
   scene.add(new T.HemisphereLight(0xba8f89,0x675762,.626));
   dir(0xedc698,.59,-3,4,5)
 }
 let proxy=null;
 const glow={uT:{value:0},heat:{value:1},kick:{value:0}};
 function bloom(x,y,z,size,intensity){
   if(volume)return;
   const o=shader(root,new T.PlaneGeometry(size,size),plain,`
     varying vec2 vUv;uniform float power,uT;
     void main(){
       float d=2.*length(vUv-.5);
       gl_FragColor=vec4(1.,.416,.092,power*pow(1.-min(d,1.),2.6)*(.96+.04*sin(7.3*uT)));
     }
   `,{uT:glow.uT,power:{value:intensity}},{transparent:true,blending:T.AdditiveBlending,depthWrite:false});
   o.position.set(x,y,z);o.renderOrder=7
 }
 // Chipped stone with a small bevel along all twelve edges.
 function brick(p,x,y,z,w,h,d,col,b=.034){
   const geo=new T.BoxGeometry(w,h,d,4,4,3);
   const pos=geo.attributes.position,delta=vec(),recess=vec(),colors=[];
   for(let i=0;i<pos.count;i++){
     delta.fromBufferAttribute(pos,i);
     for(const key of ['x','y','z']){
       const half=(key==='x'?w:key==='y'?h:d)/2;
       if(abs(abs(delta[key])-half)<1e-4)continue;
       if(abs(delta[key])>.005)delta[key]=Math.sign(delta[key])*(half-b)
     }
     recess.copy(delta).clamp(vec(-w*.5+b,-h*.5+b,-d*.5+b),vec(w*.5-b,h*.5-b,d*.5-b));
     delta.sub(recess).normalize().multiplyScalar(b).add(recess);
     pos.setXYZ(i,...delta.toArray());colors.push(...color(col).clone().multiplyScalar(.7+.4*rnd()).toArray())
   }
   geo.computeVertexNormals();geo.setAttribute('color',new T.Float32BufferAttribute(colors,3));
   const o=mesh(p,geo,0xffffff,y<.012?9:8,x,y,z);o.material=o.material.clone();o.material.vertexColors=true;
   return o
 }
 function candle(x,z,y,h){
   const g=group(base,'',x,y,z);
   const bronze=0xc68b42;
   turn(g,0,0,0,[[0,0],[.173,0],[.199,.008],[.204,.018],[.198,.031],[.176,.045],[.183,.067],
     [.213,.084],[.216,.101],[.204,.113],[.156,.088],[0,.074]],bronze,3,36);
   ring(g,0,.049,0,.179,.008,0xffca75,3,35);
   const wax=0xffda9f,offset=rnd()*tau;
   const profile=[[.134,.068],[.139,.099],[.136,h*.606],[.134,h+.011],[.133,h+.057],[.129,h+.071],
     [.117,h+.074],[.113,h+.038],[.097,h+.025],[.014,h+.019],[0,h+.019]];
   const body=patch(g,44,profile.length-1,(u,v,i,j)=>{
     const [r,y]=profile[j],a=tau*u;
     const dip=sin(3*a+offset)*.019+.008*sin(a*7-offset);
     const c=rgb(0xdfb476,wax,.118+.758*v+.103*sin(a));
     return [r*sin(a),y+dip*fade(2,4,j)*(1-fade(6,8,j)),r*cos(a),c]
   },0xffffff,0);
   smoothJoin(body,44,profile.length-1);
   for(let i=0;i<7;i++){
     const a=tau*i/7+offset,H=h*(.136+.393*rnd()),R=.013+.009*rnd(),y=h+.041-H;
     const pts=[[.118*sin(a),h+.031,.118*cos(a)],[.134*sin(a),h+.037,.134*cos(a)],
       [.132*sin(a+.039),h+.017-.287*H,.132*cos(a+.039)],[.132*sin(a),y,.132*cos(a)]];
     sweep(g,pts,u=>R*(1-.34*sin(u*PI)),wax,0,10,6);
     oval(g,.132*sin(a),y,.132*cos(a),R,R*1.35,R,wax,0,10)
   }
   arc(g,[[0,h+.021,0],[.008,h+.079,0],[-.003,h+.11,0]],.009,0x271315,0,8,6);
   const wick=group(g,'Wick'+candles.length,0,h+.081,0);
   const fire=patch(wick,18,15,(u,v)=>{
     const a=tau*u,r=.047*pow(max(0,sin(v*PI)),.659)*(1.323-1.13*v);
     const hot=rgb(0xffecaf,0xffad31,fade(.14,1,v));
     const c=rgb(0x6b81d5,hot,fade(0,.164,v));
     return [.014*v*v+r*sin(a),v*.249,r*cos(a),c]
   },0xffffff,2);
   smoothJoin(fire,18,15,true,true);
   const l=new T.PointLight(0xff9941,.125,.96,1.18);l.position.set(x,y+h+.196,z+.074);
   candles.push({l,wick});scene.add(l);bloom(x,y+h+.186,z+.092,.86,.84)
 }
 function ornament(g,x,y,z,size){
   const p=group(g,'',x,y,z);p.scale.setScalar(size);
   for(let i=0;i<8;i++){
     const q=tau*i/8;
     oval(p,.084*sin(q),.084*cos(q),0,.027,.077,.024,i%2?0xe4ab59:0xc88541,3,13).rotation.z=-q
   }
   ring(p,0,0,-.007,.146,.008,0xb47c48,3,32).rotation.x=0;
   oval(p,0,0,.015,.045,.045,.031,0xffcf73,3,16)
 }
 // A turned finial and a single cast scroll on each side of the grate.
 function ironwork(side){
   const p=group(base,'',side*1.531,.046,1.083);
   turn(p,0,0,0,[[0,0],[.156,0],[.163,.024],[.143,.061],[.111,.081],
     [.097,.133],[.067,.161],[.056,.223],[.043,.528],[.051,.729],[.073,.762],[.069,.82],[.082,.858],[.068,.911],[0,.919]],iron,3,32);
   turn(p,0,.903,0,[[0,0],[.046,0],[.08,.046],[.107,.103],[.109,.158],[.086,.205],[.025,.254],[0,.302]],0xa5723a,3,28);
   for(const [r,y] of [[.13,.068],[.081,.151],[.064,.748],[.071,.81],[.082,.865],[.105,1.036]])
      ring(p,0,y,0,r,.012,gold,3,24);
   const path=[[0,.583,0],[.146,.366,0],[.295,.372,0],[.343,.488,0],[.303,.551,0],[.225,.516,0]];
   sweep(p,path.map(([a,b,c])=>[side*a,b,c]),u=>.033-.016*u,iron,3,23,9);
   oval(p,.225*side,.516,0,.032,.034,.033,gold,3,15);
   for(let i=0;i<2;i++){
     const arm=[[0,.266,0],[.279,.229,0],[.382,.114,0],[.323,.036,0],[.256,.097,0]];
     sweep(p,arm.map(([x,y,z])=>[side*x*(i?-1:1),y,z]),u=>.029-.016*u,i?iron:gold,3,18,8)
   }
 }
 // Lines of carved stone catch grazing light at the edge of each pilaster.
 function trim(d){
   for(const q of [-1,1]){
     box(base,d*2.31+q*.157,.857,1.421,.044,.937,.054,0xae8862,8,.021);
     cyl(base,d*2.31+q*.159,.85,1.438,.013,.015,.861,0xb59165,8,10)
   }
   ornament(base,d*2.314,1.037,1.454,.729);
   for(const i of [-1,1]){
     const pts=[[0,.963],[.087,.881],[.087,.759],[0,.603],[0,.518]];
     sweep(base,pts.map(([x,y])=>[d*2.315+x*i,y,1.446]),u=>.015*sin(.117+u*2.88),0xbd9157,3,13,6)
   }
   for(const a of [.47,.98,1.25])box(base,d*2.315,a,1.437,.037,.037,.024,gold,3,.008).rotation.z=.785
 }

 if(!volume){
   // Soot-darkened running bond and side walls, laid behind a segmented arch.
   const clay=[0x7e3e2d,0x66362c,0x624134,0x8c4d38,0x71402e,0x8b503b];
   for(let j=0;j<13;j++)for(let i=-4;i<=4;i++){
     const x=.787*(i+j%2*.5),y=.17+.353*j;
     const c=color(clay[Math.floor(rnd()*6)]).multiplyScalar(.527-.379*clamp(y/3.12)+.12*rnd());
     brick(base,x,y,-1.8+rnd()*.03,.764,.334,.21,c,.039)
   }
   box(base,0,2,-2.,7,4.6,.121,0x231a1c);
   for(const d of [-1,1])for(let i=0;i<4;i++)for(let j=0;j<12;j++){
     brick(base,d*2.486,.158+j*.354,-1.57+i*.7-.24*(j%2),.319,.331,.691,clay[(i+j*3)%6],.03)
   }
   box(base,0,4.59,.9,17,2.21,.533,0x49302a);
   box(base,0,5.911,.477,17,2.316,1.18,0x3a2722);
   for(const d of [-1,1]){
     box(base,d*5.37,1.9,.881,6.,3.8,.44,0x594136);
     for(let j=0;j<10;j++)for(let i=0;i<3;i++){
       const start=i===0?2.602:(j%2?3.651:4.131)+(i-1)*1.61;
       const w=i===0?(j%2?1.028:1.508):1.593;
       brick(base,d*(start+w*.5),.24+j*.492,1.069,w,.485,.309,
         rgb(0x6b5549,0x927166,.743*rnd()),.021)
     }
     for(let n=0;n<4;n++)brick(base,d*2.318,.18+n*.351,1.076,.481,.346,.643,0xa07d63);
     for(const [y,a,b] of [[.13,.66,.24],[.31,.586,.094],[1.392,.629,.131],[1.47,.69,.064]]){
       brick(base,d*2.313,y,1.146,a,b,.715,0xbf9372,.024)
     }
     for(let y of [.355,1.447])box(base,d*2.318,y,1.512,.642,.029,.045,gold,3);
     // Bronze andirons and a small votive on either side.
     candle(d*2.848,1.488,.054,d>0?.673:.467);
     candle(d*3.261,1.411,.058,d>0?.379:.76);
     ironwork(d);trim(d)
   }

   const count=21;
   for(let n=0;n<count;n++) {
     const a=(n+.5)*PI/count,t=PI/count-.008;
     const key=n===10,R=key?2.649:2.569,r=key?1.99:2.091;
     const sh=new T.Shape();
     const vert=(angle,radius)=>[radius*cos(angle),1.476+radius*sin(angle)];
     sh.moveTo(...vert(a-t*.5,r));sh.lineTo(...vert(a-t*.5,R));
     sh.lineTo(...vert(a+t*.5,R));sh.lineTo(...vert(a+t*.5,r));sh.closePath();
     mesh(base,new T.ExtrudeGeometry(sh,{depth:key?.584:.533,bevelSegments:2,bevelThickness:.021,bevelSize:.006,steps:1}),
       key?0xc09970:rgb(0x8f6a53,0xc8a080,rnd()),8,0,0,.883)
   }
   for(const r of [2.067,2.58]){
     const pts=Array.from({length:28},(_,i)=>[r*cos(i*PI/27),1.481+r*sin(i*PI/27),1.441]);
     arc(base,pts,.022,gold,3,51,7)
   }
   // Fill the two spandrels behind the moulding all the way to the outer
   // masonry. An oblique view should never see through the outside of the arch.
   patch(base,74,4,(u,v)=>{
     const x=-2.51*cos(PI*u),bottom=1.449+2.467*sin(PI*u);
     return [x,bottom+(5.04-bottom)*v,1.221,rgb(0x61483b,0x7c5c4e,.343+.237*sin(u*18))]
   },0xffffff,8);
   for(const d of [-1,1]){
     box(base,d*2.54,2.608,1.057,.152,4.676,.34,0x674739,8,.013);
     box(base,d*2.677,2.76,1.249,.057,4.94,.144,0x89614c,8,.018);
     box(base,d*2.723,2.76,1.227,.033,4.94,.159,0xc18e60,8,.014)
   }
   for(const [y,z,w,h,d] of [[4.272,1.191,6.059,.137,.358],[4.376,1.273,6.346,.087,.51],[4.543,1.342,6.566,.246,.649]])
     box(base,0,y,z,w,h,d,0x765243,8,.036);
   // A carved keystone, narrow stepped moulding and a few brass studs.
   ornament(base,0,3.775,1.517,1.29);
   for(const [r,bead] of [[2.13,.037],[2.476,.029],[2.534,.043]]){
     const pts=Array.from({length:31},(_,j)=>[r*cos(j*PI/30),1.475+r*sin(j*PI/30),1.413]);
     arc(base,pts,bead,0xb3835c,8,96,8)
   }
   for(let i=0;i<count;i++){
     if(i===10)continue;
     const a=(i+.5)*PI/count;
     oval(base,2.323*cos(a),1.476+2.323*sin(a),1.431,.033,.033,.015,gold,3,10)
   }
   // Hearth slabs and a forged iron spark guard.
   box(base,0,-.25,0,11,.41,5.8,0x312527);
   for(let i=-5;i<=5;i++)for(let j=0;j<4;j++){
     brick(base,i*1.15,-.063,-1.018+1.542*j,1.135,.192,1.536,0x674a43,.026)
   }
   for(let i=-6;i<=6;i++){
     stick(base,[.232*i,.208,-.8],[.232*i,.187,.899],.036,.037,iron,3);
     stick(base,[.232*i,.18,.821],[.232*i,.362,1.022],.036,.033,iron,3)
   }
   for(let y of [.149,.293])box(base,0,y,1.013,2.971,.068,.106,iron,3);
   for(let d of [-1,1])for(let j=0;j<3;j++){
     const x=d*(.53+j*.244);
     arc(base,[[x,.264,1.024],[x,.221,1.082],[x-.069,.137,1.044]],.015,gold,3,8)
   }
 }else {
   // Fluted cast-iron fire bowl on three brass feet. Ash, slate and small
   // cinders follow the inside curve instead of a perfectly regular ring.
   turn(base,0,0,0,[[0,-.052],[1.224,-.052],[1.388,-.037],[1.493,.004],[1.562,.066],[1.614,.137],
     [1.608,.19],[1.58,.22],[1.542,.241],[1.497,.239],[1.452,.206],[1.381,.169],[1.216,.149],[0,.129]],iron,3,96);
   ring(base,0,.086,0,1.596,.021,0xc98c4f,3,108);
   ring(base,0,.023,0,1.527,.014,0xb4753e,3,96);
   for(let j=0;j<3;j++){
     const a=tau*j/3;
     cyl(base,sin(a)*1.196,-.066,cos(a)*1.196,.139,.127,.107,iron,3,24,.029)
   }
   for(let i=0;i<18;i++){
     const a=tau*(i+.097*rnd())/18,r=1.359+.051*rnd();
     const grey=rgb(0x232532,0x635447,rnd()*.862),h=.119+rnd()*.171;
     const o=rock(base,r*sin(a),.298,r*cos(a),.223+rnd()*.082,h,.179+.082*rnd(),
       (x,y,z,f)=>{
         const grain=pow(.5+.5*cos(x*6.63+y*13+3*z+f+1.273*sin(f*3.4+y*4)),5.4);
         const fleck=.5+.5*sin(39*x+13.4*z+3.1*sin(y*7));
         const slate=rgb(grey,0xe1d6bd,.071*grain+.037*fleck);
         return slate.multiplyScalar(.61+.315*y+.161*grain).lerp(color(0xcf4a13),.581*fade(.27,-1,z)*fade(-.51,.131,y))
       },1);
     o.rotation.set(-.108+.236*rnd(),a,.237*(rnd()-.5));
     const p=o.geometry.attributes.position;
     for(let j=0;j<p.count;j++){
       const y=p.getY(j),z=p.getZ(j),x=p.getX(j);
       const shard=.804-.149*x+.177*z+.15*cos(a*5.);
       const top=min(shard+.044*y,y,.776+.281*x-.193*z);
       p.setXYZ(j,clamp(x+.068*sin(4.35*y+a),-.782-.06*z,.861-.123*z),max(top,-.117/h),
         clamp(z+.118*sin(3.32*x+a),-.743+.19*x,.918-.194*x))
     }
     o.geometry.computeVertexNormals();
     const [rows,cols]=o.geometry.userData.grid;
     smoothJoin(o,cols-1,rows-1,true,true)
   }
   for(let i=0;i<51;i++){
     const a=tau*i/51,r=.954+rnd()*.314,b=.036+rnd()*.076;
     rock(base,r*sin(a),.219,r*cos(a),b,b*.84,b*.897,rgb(0x44231e,0x71645c,rnd()))
   }
   for(let i=0;i<24;i++){
     const a=tau*i/24;
     oval(base,1.562*sin(a),.054,1.562*cos(a),.015,.016,.015,gold,3,10)
   }
 }

 // Each log is profiled along its own axis. The bark, split grain and
 // smouldering underlayer share the same radial function at both cut ends.
 function log(x,y,z,length,r,pitch,angle,burnt=.52){
   const p=group(base,'',x,y,z);
   p.rotation.set(0,angle,pitch,'YXZ');
   const seed=rnd()*tau,I=volume?31:37,J=volume?42:52;
   function wave(u,a){
     return .037*sin(a*3+seed+u*1.34)+.022*cos(a*6-u*3.)+.027*sin(a*9+u)+
       .024*cos(a*15-2*u+seed)+.026*cos(a*17-3*u)
   }
   function spine(u){
     return [(u-.5)*length,.017*sin(u*4.34+seed),.014*sin(u*6.12+seed)]
   }
   function radius(u,a){
     const groove=abs(sin(a*7.5+2.*u+.343*cos(14.*u+a*2)+seed));
     return r*(1.042-u*.109+wave(u,a)-.108*pow(1-groove,3))
   }
   function cylinder(u,a,e=0){
     const [x,y,z]=spine(u),q=radius(u,a)+e;
     return [x,y+cos(a)*q,z+sin(a)*q]
   }
   const char=volume?0x25161b:0x21151a;
   const oak=volume?0x906044:0x844120;
   const tube=patch(p,I,J,(u,v)=>{
     const a=tau*v;
     const scale=radius(u,a)/r;
     const bark=rgb(char,oak,clamp(.53+.12*sin(a*5.+4*u)+.259*sin(seed+18.*a+u*4.6)-burnt*.37));
     bark.multiplyScalar(.48+.5*rnd()+.21*sin(a*14+u*7.8));
     if(scale<.937)bark.lerp(color(0x230f11),.61);
     const ash=pow(.5+.5*sin(14*u+2*cos(7*a+seed)),7);
     bark.lerp(color(0x957763),ash*.19*burnt);
     if(volume)bark.lerp(color(0xbc4516),burnt*.231*pow(sin(PI*u),3));
     return [...cylinder(u,a),bark]
   },0xffffff,7,true);
   smoothJoin(tube,I,J,false);
   for(const dir of [-1,1]){
     const t=dir<0?0:1,[x0,y0,z0]=spine(t),q=rnd()*tau;
     const rings=volume?16:21;
     const disk=patch(p,J,rings,(u,v,i,j)=>{
       const a=u*tau,b=radius(t,a);
       const yp=.123*r*cos(seed)*(1-v)+cos(a)*b*v;
       const zp=.087*r*sin(seed)*(1-v)+sin(a)*b*v;
       const chip=(1-v)*r*.037*sin(a*6.)*v;
       const c=rgb(0x4e2117,0xc78244,.41+.11*cos(7*v+q)+.22*(j%3===0)+.164*rnd());
       c.lerp(color(char),.846*fade(.76,1,v)+.127*burnt);
       return [x0+dir*(chip+.0023),y0+yp,z0+zp,c]
     },0xffffff,0,dir>0);
     smoothJoin(disk,J,rings);
     for(let j=0;j<5;j++){
       const a=seed+j*2.39+.423*rnd(),minR=j===1?.146:.43+.34*rnd();
       const len=.014+.017*rnd();
       const end=radius(t,a)*.98;
       patch(p,5,1,(u,v)=>{
         const b=end*(minR+(1-minR)*u);
         const q=a+.04*sin(u*13.2+2*j)+len*(v-.5)*2*u;
         return [x0+.0054*dir,y0+b*cos(q),z0+b*sin(q)]
       },0x20161a)
     }
   }
   // Lifted bark scales and hairline splits expose the hot wood beneath.
   for(let j=0;j<(volume?31:43);j++){
     const u0=rnd()*.833,u1=min(.996,u0+.068+rnd()*.265),phase=rnd()*tau;
     const a=j*2.39996+phase*.11,w=.046+.072*rnd(),ember=rnd()<burnt*.674;
     const cols=j%3===0?8:6;
     const vein=(u,side)=>{
       const v=u0+(u1-u0)*u;
       const kink=.057*sin(15.36*u+phase)+.049*sin(7.3*u)-.176*u;
       const extent=pow(max(.0001,sin(PI*u)),.55);
       return cylinder(v,a+kink+side*w*extent,.0028+extent*.0031)
     };
     patch(p,cols,2,(u,v)=>{
       const tone=ember?rgb(0xc42408,0xffca45,.68*pow(sin(PI*u),3)*(v===.5?1:.147)):
         rgb(0x0d0a0d,0x674433,.6*(1-v));
       return [...vein(u,2*v-1),tone]
     },0xffffff,ember?2:7,true);
     if(j%3===0){
       patch(p,8,3,(u,v)=>{
         const q=a+.137+v*.223-.17*u+.023*cos(12.*u+phase);
         const delta=(.002+.016*v*v)*sin(u*PI);
         const c=rgb(char,0x976144,.186+.257*cos(q*13)+.362*v);
         return [...cylinder(u0+u*(u1-u0),q,delta),c]
       },0xffffff,7,true)
     }
   }
 }
 // A bed of charcoal peeking through grey ash. The light part is confined
 // to fissures, so black embers and the wood still read in a bright fire.
 function bedHeight(x,z){
   return .214+.031*sin(x*8+sin(7*z))+.019*cos(z*19+2*x)+.052*fade(1.232,.14,sqrt(x*x+z*z))
 }
 if(volume){
   const ash=patch(base,102,27,(u,v)=>{
     const a=tau*u,x=1.299*v*sin(a),z=1.299*v*cos(a);
     const sh=.42+.327*sin(32*x+sin(24*z)*1.69)+.226*cos(45*z+.467*x)+.121*rnd();
     const c=rgb(0x211316,0x731407,.122+.678*sh);
     c.lerp(color(0xfe6104),fade(.794,.96,sh)*(1-fade(.786,1,v)));
     return [x,bedHeight(x,z)+.027*(.81-sh),z,c]
   },0xffffff,2,true);
   smoothJoin(ash,102,27)
 }
 for(let i=0;i<(volume?128:115);i++){
   const a=rnd()*tau,d=sqrt(rnd()),b=.033+rnd()**2*.128;
   const x=d*sin(a)*(volume?1.191:1.391),z=d*cos(a)*(volume?1.165:.864);
   const bright=rnd()<.59,heat=rnd(),e=volume?bedHeight(x,z):.119;
   const c=rgb(0xd22d08,0xffb421,.84*heat);
   const o=rock(base,x,e+b*.274*rnd(),z,b,b*.764,b*1.14,(p,q,v,f)=>{
     const dark=rgb(0x1a0f14,0x917568,.613*max(0,q)**3);
     const stripe=.5+.5*sin(6.26*p-4.83*q+3.81*v+heat*4);
     return bright?rgb(dark,c,.091+.907*fade(.317,.94,stripe)*(.831-.216*q)):dark
   });
   if(bright){
     o.material=material(0xffffff,2).clone();o.material.vertexColors=true
   }
 }
 if(volume){
   for(let i=0;i<6;i++){
     const a=i*PI/3+.094*sin(4.21*i);
     log(.538*cos(a),.833+.027*cos(a),.538*sin(a),1.544+.128*rnd(),.166+.047*rnd(),.466+.107*rnd(),PI-a,.791)
   }
 }else{
   log(-.358,.423,-.49,2.111,.245,.071,.163,.636);
   log(.487,.421,-.148,1.831,.193,-.193,-.672,.893);
   log(-.367,.564,.264,1.963,.209,.285,.551,.761);
   log(.434,.673,.254,1.751,.193,-.357,-.622,.663);
   log(-.127,.392,.677,2.428,.188,-.081,.083,.494)
 }

 const grain=volume?null:new Uint8Array(32*32*32*4);
 if(!volume){
   for(let i=0;i<grain.length;i++)grain[i]=rnd()*256;
   const smoke=new T.Data3DTexture(grain,32,32,32);
   smoke.format=T.RGBAFormat;smoke.minFilter=smoke.magFilter=T.LinearFilter;
   smoke.wrapS=smoke.wrapT=smoke.wrapR=T.RepeatWrapping;smoke.needsUpdate=true;
   glow.noiseTex={value:smoke};
   const plane=shader(root,new T.PlaneGeometry(4.32,3.84),`
     varying vec3 world;
     void main(){
       vec4 p=modelMatrix*vec4(position,1.);
       world=p.xyz;
       gl_Position=projectionMatrix*viewMatrix*p;
     }
   `,`
     precision highp sampler3D;
     varying vec3 world;
     uniform float uT,heat,kick;
     uniform sampler3D noiseTex;
     vec3 cloud(vec3 p){return texture(noiseTex,p/32.).xyz;}
     void main(){
       vec3 ray=normalize(world-cameraPosition);
       float x=world.x,y=world.y;
       float d=length(vec2(x*.77,(y-.81)*1.1));
       float halo=exp(-1.63*d)*(1.-smoothstep(1.31,1.63,d));
       float intensity=.744+.236*heat+.184*kick;
       vec3 sum=vec3(0.);
       float trans=1.;
       float jitter=.269+.462*fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));
       float sway=.116*sin(uT*2.31)+.04*sin(uT*7.39);
       if(abs(x)<1.83&&y<3.58&&y>.14){
         for(int j=0;j<28;j++){
           vec3 p=world+ray*(-.793+.059*(float(j)+jitter));
           float h=(p.y-.244)/intensity;
           if(h<0.||h>2.815||trans<.017)continue;
           vec3 u=vec3(p.x*1.61,p.y*.956-uT*1.518,p.z*1.893);
           vec3 v=cloud(u*1.641+vec3(.079*uT,0.,11.))*2.-1.;
           vec3 w=cloud(u*3.711+v*.665+vec3(0.,-uT*.271,0.))*2.-1.;
           vec3 thread=cloud(u*7.533+v*1.714+w*.226)*2.-1.;
           vec2 q=vec2(p.x,p.z-.171)+(.049+.179*h)*v.xz+(.089+.031*h)*w.xy+.053*thread.xz;
           q.x+=h*(.102*sin(2.486*uT-2.271*h)+sway*.496);
           float hot=.583-length(q*vec2(.832,1.286))-.176*h-.04*h*h;
           hot=max(hot,.439-length((q-vec2(.683-.113*h,.031))*vec2(.961,1.492))-.26*h);
           hot=max(hot,.376-length((q+vec2(.754-.061*h,.086))*vec2(.916,1.406))-.228*h);
           hot+=.23*v.y+.126*w.x+.078*thread.y+.128*sin(10.772*q.x+3.138*v.z+q.y*3.431+2.9*h-uT*2.646);
           float f=smoothstep(-.025,.168,hot)*smoothstep(.016,.283,h)*(1.-smoothstep(2.188,2.81,h));
           float peak=exp(-19.45*abs(hot-.201));
           float a=clamp((.129+.092*peak+.196*smoothstep(.13,.338,hot))*f,0.,.53);
           vec3 c=mix(vec3(1.046,.073,.002),vec3(1.493,.811,.042),smoothstep(.002,.207,hot));
           c=mix(c,vec3(1.632,1.47,.862),smoothstep(.132,.394,hot-.059*h));
           sum+=(c+vec3(.192,.154,.067)*peak)*a*trans;
           trans*=1.-a;
         }
       }

       float rim=(1.-smoothstep(1.69,2.09,abs(x)))*smoothstep(.081,.339,y)*(1.-smoothstep(3.13,3.65,y));
       sum+=vec3(1.,.348,.03)*halo*(.62+.23*heat+.14*sin(uT*5.62));
       gl_FragColor=vec4(sum*rim,(1.-trans)*rim);
     }
   `,glow,{transparent:true,depthWrite:false,premultipliedAlpha:true});
   plane.position.set(0,1.921,.214);plane.renderOrder=4;
   plane.userData.gpuSurface=true;
   proxy=plane;
   bloom(.06,1.09,.998,4.42,.469)
 }else {
   // A real three-dimensional set of twisting, partially transparent gas
   // envelopes. Their roots stay on the wood as individual tips flutter.
   function emissive(opacity){
     const m=new T.MeshBasicMaterial({color:0xffffff,side:T.DoubleSide,transparent:true,opacity,depthWrite:false});
     m.userData.finish=2;
     return m
   }
   function plume(p,h,r,angle,d,layer){
     const shell=layer===1,core=layer===0;
     const I=core?24:29,J=core?11:14;
     const glass=emissive(core?.964:shell?.816:.527);
     const ling=patch(p,I,J,(u,v)=>{
       const a=tau*v,phase=angle+u*(shell?6.673:5.23),t=core?u*.729:shell?u:u*.891;
       const climb=h*t;
       const wobble=(.93+.162*sin(2.216*phase+.52)+.077*cos(7.612*t+angle));
       const swell=.64+.61*sin(PI*u+.146)+.11*cos(PI*3.74*u+angle);
       const flame=r*(core?.637:shell?1:1.238)*swell*(1-u)**.759*wobble;
       const edge=(1.+.201*sin(a*3.+phase)+.123*cos(a*2.-.74*phase));
       const bend=r*(.212+.527*t)*sin(phase+1.046)*sin(1.617*PI*t+angle);
       const radial=(layer===2?.091:0)+.112*sin(phase+angle*.515)*t-d*(.283*t+.41*t*t);
       const x=sin(angle)*radial+cos(angle)*bend+flame*edge*cos(a);
       const z=cos(angle)*radial-sin(angle)*bend+flame*(.667+.22*sin(phase))*edge*sin(a);
       const y=climb+(.025+.069*u)*sin(2*a+phase)*sin(PI*u);
       const hot=fade(.0,.238,u)*(1-fade(.227,.842,u));
       const light=clamp(hot*(.871+.129*cos(a*2-3*u))+(.047+.141*cos(a+phase))*(1-u));
       const warm=core?rgb(0xff800e,0xfff7ae,light):shell?rgb(0xff4b05,0xffbf35,light):rgb(0xd02704,0xff8712,light);
       const c=warm.lerp(color(core?0xff6810:0xff3201),fade(.622,.93,u)*.766);
       const alpha=fade(.0,.139,u)*(1-fade(core?.548:shell?.588:.274,.999,u))*(.662+.338*pow(.5+.5*cos(a*3.+phase),2.));
       return [x,y,z,c,alpha]
     },glass,0,false);
     smoothJoin(ling,I,J,false);
     ling.renderOrder=core?2:shell?3:4
   }
   for(let j=0;j<12;j++){
     const a=j*2.399,d=.078+.779*(j/12)**.789;
     const p=group(root,'Flame'+j,sin(a)*d,.412,cos(a)*d);
     const h=2.418-1.373*d+.273*sin(3.18*a+.79),r=.426-.194*d;
     plume(p,h,r,a,d,0);
     plume(p,h,r,a,d,1);
     if(j%2===0)plume(p,h*1.11,r,a+.19,d,2);
     if(j<7)plume(p,h*.84,r*.643,a+1.766,d*.72,1);
     tongues.push(p)
   }
 }

 for(let i=0;i<(volume?24:52);i++){
   const p=group(root,'Ember'+i);
   oval(p,0,0,0,.008+.004*(i%2),.013+.011*(i%4),.009,i%3?0xff9b2c:0xffedaa,2,6);
   if(volume&&i%3===2){
     const halo=new T.MeshBasicMaterial({color:0xff5811,side:T.DoubleSide,transparent:true,opacity:.071,depthWrite:false});
     halo.userData.finish=2;
     oval(p,0,0,0,.031,.069,.031,halo,2,10)
   }
   sparks.push(p)
 }
 let moment=-10;
 return {
   fps:25,grain,glow,candles,proxy,
   prepareGL(){
     if(volume)return;
     // Keep the moving grain in object space when dragging the camera.
     base.traverse(m=>{
       const mat=m.material,finish=mat?.userData.finish;
       if(finish!==7&&finish!==8&&finish!==9)return;
       mat.customProgramCacheKey=()=>'stone'+finish;
       mat.onBeforeCompile=shader=>{
         shader.uniforms.smokeField=glow.noiseTex;
         shader.uniforms.elapsed=glow.uT;
         shader.vertexShader='varying vec3 wallP;\n'+shader.vertexShader.replace('#include <begin_vertex>',
           '#include <begin_vertex>\nwallP=(modelMatrix*vec4(position,1.)).xyz;');
         shader.fragmentShader='varying vec3 wallP; uniform highp sampler3D smokeField; uniform float elapsed;\n'+
           shader.fragmentShader.replace('#include <color_fragment>',`
             #include <color_fragment>
             vec3 grit=texture(smokeField,wallP*1.625).rgb;
             vec3 mottle=texture(smokeField,wallP*.3044).rgb;
             float patina=.46*grit.x+.37*mottle.y+.17*mottle.z;
             float pits=pow(max(0.,.79-patina),3.);
             diffuseColor.rgb*=clamp(.654+.681*patina-1.54*pits,.27,1.32);
             if(wallP.z<.737&&wallP.y>1.74)diffuseColor.rgb*=1.-.782*smoothstep(1.74,3.79,wallP.y);
           `).replace('#include <normal_fragment_maps>',`
             #include <normal_fragment_maps>
             normal=normalize(normal+.079*(grit-.5)+.043*(mottle-.5));
           `).replace('#include <opaque_fragment>',`
             #include <opaque_fragment>
             if(FINISH_ID==9){
               float shine=exp(-1.53*abs(wallP.x))*smoothstep(.36,1.35,wallP.z);
               gl_FragColor.rgb+=vec3(.11,.022,.004)*shine*(.39+.72*patina)*(.92+.08*sin(elapsed*8.));
             }
           `.replace('FINISH_ID',finish))
       }
     })
   },
   release(){glow.noiseTex?.value.dispose()},

   drag(x,y){
     view.yaw=volume?view.yaw+x*4:clamp(view.yaw+x*.83,-.315,.315);
     view.pitch=clamp(view.pitch+y*.51,volume?-.52:-.084,volume?.68:.176)
   },
   tap(){moment=view.time},
   sync(st,prev){if(st.heat!==prev.heat||st.event!==prev.event)moment=view.time},
   draw(t){
     const heat=s.heat??1,kick=clamp(1-(t-moment)/1.42);
     const f=.887+.088*sin(6.11*t)+.092*sin(13.34*t)+.032*cos(t*21.4);
     glow.uT.value=t;glow.heat.value=heat;glow.kick.value=kick;
     fireLight.position.x=.177*sin(t*3.32);
     fireLight.intensity=(volume?3.1:7.71)*f*(.671+heat*.457+.34*kick);
     for(let i=0;i<candles.length;i++){
       const {wick,l}=candles[i];
       const a=t*5.47+2.49*i;
       wick.scale.y=.866+.127*sin(a)+.095*cos(2.216*a);
       wick.rotation.z=.162*sin(a*1.12)+.089*cos(2.49*a);
       l.intensity=.224*wick.scale.y
     }
     for(let i=0;i<tongues.length;i++){
       const p=tongues[i],a=t*4.76+i*2.13;
       const surge=(.694+heat*.219+.162*kick)*(.927+.122*cos(1.513*a)+.091*sin(a));
       const height=min(surge,1+.316*(surge-1));
       p.scale.set(1+.088*sin(a*.944),height,1+.105*cos(a*.81));
       p.rotation.set(sin(a)*.136,.71*sin(t*1.61+i),cos(a*.74)*.139)
     }
     for(let i=0;i<sparks.length;i++){
       const p=sparks[i],u=(t*(.244+i%5*.027)+i*.17331)%1,a=.73*i;
       const r=(.312+i%6*.129)*(volume?.892:1);
       p.position.set(cos(a)*r+.216*sin(a+u*7.)+.119*cos(a+u*5.2),.43+u*(1.23+heat*.336+i%3*.283),volume?sin(a)*r:.32+.572*sin(a));
       p.rotation.z=.261*cos(u*9.32+i);p.scale.setScalar(.057+sin(PI*u)*(.529+i%4*.192))
     }
     if(volume)orbit([0,1.302,0],max(6.318,6.19/view.aspect),view.yaw+.25,.267+view.pitch,38);
     else orbit([0,1.835,.522],max(8.746,13.78/view.aspect),view.yaw,.112+view.pitch,34);
   }
 }
};
