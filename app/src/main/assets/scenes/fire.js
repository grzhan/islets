
// A stone hearth lit by a small volume of animated, turbulent gas. The
// freestanding campfire uses sculpted flame meshes instead for the native SDK.
scenes[75]=scenes[111]=function(k) {
 const {T,scene,root,volume,state:s,view,rnd,PI,tau,cos,sin,abs,sqrt,max,min,clamp,color,rgb,vec,
   group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,lights,dir,shader,plain,backdrop,orbit}=k;
 const gold=0xb98852,iron=0x22212a;
 const {turn,sweep,smoothJoin,pow}=k;
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 const candles=[];
 const base=group(root,'Hearth'),sparks=[],tongues=[],jets=[],roots=[];
 const fireLight=new T.PointLight(0xff8226,11,7.4,1.66);
 fireLight.position.set(.07,1.18,.26);
 scene.add(fireLight);
 scene.background=color(0x16141a);
 if(volume)lights(.61);
 else {
   scene.add(new T.HemisphereLight(0xba8f89,0x675762,.626));
   dir(0xcddfff,.829,-3,4,5)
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
   const l=new T.PointLight(0xff9941,.146,1.49,1.29);l.position.set(x,y+h+.196,z+.074);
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
 // Spare birch billets in a curved, strap-iron rack. The pale split
 // ends and growth rings are separate relief, visible from either side.
 function cradle(){
   const p=group(base,'',-3.947,.037,1.738);
   p.rotation.y=.051;p.scale.set(.75,.881,.788);
   const strap=0x322b2e;
   for(const z of [-.392,.327]){
     const pts=[[-.632,.996,z],[-.61,.54,z],[-.523,.22,z],[-.319,.116,z],[0,.096,z],
       [.32,.116,z],[.526,.228,z],[.612,.53,z],[.639,.996,z]];
     sweep(p,pts,.057,strap,3,35,8,(u,a,r)=>[.437*r*cos(a),r*sin(a)]);
     for(const d of [-1,1]){
       box(p,d*.404,.046,z,.138,.092,.128,strap,3,.024);
       ring(p,.633*d,.946,z,.051,.011,gold,3,13);
       oval(p,.633*d,1.008,z,.051,.053,.051,gold,3,13);
       oval(p,.506*d,.202,z+.055,.032,.032,.017,gold,3,11)
     }
   }
   for(const d of [-1,1]){
     stick(p,[.633*d,.978,-.39],[.633*d,.978,.324],.027,.027,strap,3);
     stick(p,[.633*d,.978,-.198],[.633*d,.978,.142],.046,.046,0x85522a,3,16);
     for(const z of [-.19,.125])ring(p,.633*d,.978,z,.045,.009,gold,3,14).rotation.x=0
   }
   const pile=[[-.341,.312,.168],[.005,.278,.174],[.348,.333,.166],
     [-.168,.599,.193],[.174,.591,.157],[-.418,.699,.09],[.011,.897,.169],[.396,.717,.103]];
   for(const [i,[x,y,r]] of pile.entries()){
     const g=group(p,'',x,y,.078*sin(i*1.96));
     g.rotation.set(.052*sin(i),-.079*sin(i*2),i*.813);
     const depth=.566+.053*cos(4.673*i);
     const radial=a=>r*(1+.057*sin(3*a+i)+.041*cos(8*a-2*i)+.035*sin(11*a));
     const stock=patch(g,28,8,(u,v)=>{
       const a=u*tau,b=radial(a)*(1+.054*sin(3.283*v+i));
       const c=rgb(0x432721,0xb98153,.46+.276*sin(12*a+2.1*v)+.213*sin(7*a-i));
       return [b*sin(a),b*cos(a),(2*v-1)*depth,c]
     },0xffffff,8,true);
     smoothJoin(stock,28,8);
     for(const side of [-1,1]){
       const cap=patch(g,29,10,(u,v)=>{
         const a=u*tau,b=radial(a)*v*(1+.054*sin((side>0?3.283:0)+i));
         const c=rgb(0x8e582d,0xf0b775,.69+.311*cos(v*24.11+sin(a)*.597)-.33*v);
         c.lerp(color(0x352029),.789*fade(.817,1,v));
         return [b*sin(a)+r*.083*(1-v),b*cos(a),side*depth,c]
       },0xffffff,8,side<0);
       smoothJoin(cap,29,10);
       for(let j=0;j<3;j++){
         const a=1.21*i+j*2.391;
         patch(g,4,1,(u,v)=>{
           const b=r*(.361+.28*j*.33+.441*u),q=a+.065*sin(7.231*u)+.049*u*v;
           return [b*sin(q),b*cos(q),side*(depth+.0018)]
         },0x5e3724)
       }
     }
   }
 }
 // Brush, poker and shovel hang from a turned brass crosspiece. Their
 // silhouettes stay readable down at a small two-column widget size.
 function tools(){
   const p=group(base,'',3.947,.035,1.688);
   p.rotation.y=-.193;
   turn(p,0,0,0,[[0,0],[.433,0],[.464,.033],[.453,.063],[.391,.089],[.237,.113],
     [.165,.132],[.127,.181],[.081,.217],[0,.217]],iron,3,44);
   ring(p,0,.072,0,.418,.017,gold,3,54);
   turn(p,0,.184,0,[[.102,0],[.074,.106],[.038,.192],[.031,1.198],
     [.052,1.248],[.068,1.31],[.059,1.398],[.036,1.46],[.068,1.477],[0,1.487]],gold,3,25);
   for(const y of [.251,.302,1.431,1.518])ring(p,0,y,0,y<1?.093:.067,.016,iron,3,18);
   oval(p,0,1.709,0,.085,.131,.085,0xa86736,3,20);
   ring(p,0,1.69,0,.087,.012,gold,3,20);
   stick(p,[-.394,1.456,.026],[.394,1.456,.026],.029,.029,iron,3,14);
   for(const d of [-1,1])oval(p,d*.397,1.456,.026,.048,.046,.048,gold,3,12);
   for(let j=0;j<3;j++){
     const x=(j-1)*.273,z=j===1?.183:.093;
     const g=group(p,'',x,1.456,z);
     g.rotation.z=(j-1)*.053;
     stick(g,[0,0,-z],[0,0,.038],.017,.019,gold,3);
     ring(g,0,-.051,0,.072,.013,0xc39665,3,20).rotation.x=0;
     turn(g,0,-.443,0,[[0,.008],[.051,.008],[.055,.041],[.035,.092],[.036,.208],
       [.054,.257],[.051,.294],[0,.317]],0x673920,1,18);
     for(const y of [-.424,-.38,-.19,-.146])ring(g,0,y,0,.053,.009,gold,3,16);
     stick(g,[0,-.402,0],[0,-1.037,0],.021,.018,iron,3,11);
     if(j===0){
       const pan=patch(g,12,8,(u,v)=>{
         const x=2*u-1;
         return [(.049+.099*fade(0,.345,v))*x,-.95-.317*v,.05*v+.079*x**6]
       },iron,3);
       pan.rotation.y=.26;
       stick(g,[0,-.92,0],[0,-1.051,0],.032,.03,gold,3)
     }else if(j===1){
       sweep(g,[[0,-1.018,0],[0,-1.188,0],[.013,-1.274,0],[.064,-1.239,0],[.095,-1.183,0]],
         t=>.021*(1-.817*t**4),iron,3,16,7)
     }else{
       turn(g,0,-1.116,0,[[.097,0],[.112,.038],[.098,.09],[.041,.143],[.036,.178],[0,.178]],gold,3,20);
       for(let i=0;i<16;i++){
         const a=tau*i/16,b=.119+.024*cos(i*2.44);
         stick(g,[.068*sin(a),-1.077,.062*cos(a)],[b*sin(a),-1.289+.014*cos(a*3),b*cos(a)],
           .026,.032,i%2?0x5b3730:0x9a6d4b,0,6)
       }
     }
   }
 }
 // Repoussé oak leaves curl up from the metalwork. Model the ridged
 // midrib and cupped edges so they catch the light as the camera moves.
 function leaf(p,x,y,z,size,angle,tint){
   const g=group(p,'',x,y,z);
   g.rotation.z=angle;
   g.scale.setScalar(size);
   patch(g,10,4,(u,v)=>{
     const side=v*2-1,w=.304*pow(sin(PI*u),.84)*(.873+.181*cos(u*20.4));
     const c=rgb(tint,0xffd384,(v===.5?.26:.063)+.165*u);
     return [side*w+.112*u*u,u,.145*sin(u*PI)-.179*w*abs(side)+.017*sin(u*19),c]
   },0xffffff,3,true)
 }
 function relief(d){
   const g=group(base,'',2.529*d,4.128,1.254);
   const rim=0xbe8b49,moss=0x6e7c4a;
   // The two scrolls wind into the spandrel between arch and lintel.
   const path=[[-1.451,0],[-.51,0],[-.206,-.038],[-.049,-.236],[-.044,-.661],
     [-.05,-1.38],[-.11,-1.544]];
   const spiral=[[-.089,-.954],[-.224,-.513],[-.544,-.23],[-.741,-.189],
     [-.814,-.297],[-.7,-.361],[-.646,-.296]];
   const vein=[[-.472,-.019],[-.364,-.083],[-.276,-.161],[-.235,-.292],
     [-.138,-.377],[-.113,-.297],[-.174,-.274]];
   for(const [j,pts] of [path,spiral,vein].entries()){
     sweep(g,pts.map(([x,y])=>[x*d,y,.024]),u=>.014+.006*cos(u*PI),j?rim:gold,3,26,7)
   }
   ornament(g,-.336*d,-.291,.063,.496);
   for(const [x,y,h,a] of [[-.425,-.264,.216,1.055],[-.192,-.551,.181,.711],
     [-.115,-.539,.127,2.671],[-.064,-.738,.231,2.844],[-.741,-.184,.182,1.277],
     [-1.046,-.022,.201,1.859]])leaf(g,x*d,y,.063,h,a*d,moss);
   for(const [x,y] of [[-.919,-.115],[-1.226,-.052],[-.161,-.801],[-.059,-1.155],[-.547,-.333]]){
     oval(g,d*x,y,.034,.023,.023,.019,0xe3af6f,3,10)
   }
 }
 function glaze(count){
   for(const d of [-1,1])relief(d);
   for(let i=0;i<count;i++){
     if(i===10)continue;
     const a=(i+.5)*PI/count;
     const tile=group(base,'',2.314*cos(a),1.476+2.314*sin(a),1.449);
     tile.rotation.z=a-PI*.5;
     const t=0xd09247;
     for(const d of [-1,1]){
       const p=[[0,.129],[.119,.038],[.085,-.065],[0,-.134]];
       arc(tile,p.map(([x,y])=>[d*x,y,0]),.007,t,3,11,5);
       if(i%2===0)leaf(tile,d*.034,-.038,.009,.092,-d*.178,0x86936d)
     }
     box(tile,0,0,.006,.057,.057,.024,0xffc778,3,.009).rotation.z=PI*.25;
     if(i%2){
       for(const y of [-.071,.071])oval(tile,0,y,.003,.012,.021,.011,gold,3,9)
     }
   }
   // Narrow brass and dark marble threshold tiles.
   for(const z of [2.352,2.628]){
     box(base,0,.036,z,17.218,.009,.019,gold,3,.003)
   }
   for(let i=-23;i<=23;i++){
     const p=group(base,'',i*.365,.036,2.487);
     box(p,0,0,0,.359,.007,.247,i%2?0x314444:0x383237,9,.001);
     const m=box(p,0,.006,0,.127,.006,.127,0x917357,3,0);
     m.rotation.y=PI/4;
     box(p,0,.011,0,.094,.005,.094,0x374141,9,0).rotation.y=PI/4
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
   box(base,0,4.59,.9,17,2.21,.533,0x363239);
   box(base,0,7.269,.477,32,5.211,1.18,0x3a2722);
   for(const d of [-1,1]){
     box(base,d*9.37,1.9,.881,14.,3.8,.44,0x383139);
     box(base,d*12.894,2.22,1.061,7.524,4.75,.309,0x44393c,8);
     for(let j=0;j<10;j++)for(let i=0;i<5;i++){
       const start=i===0?2.602:(j%2?3.651:4.131)+(i-1)*1.61;
       const w=i===0?(j%2?1.028:1.508):1.593;
       brick(base,d*(start+w*.5),.24+j*.492,1.069,w,.485,.309,
         rgb(0x4c454b,0x837068,.763*rnd()),.021)
     }
     for(let n=0;n<4;n++)brick(base,d*2.318,.18+n*.351,1.076,.481,.346,.643,0x467672);
     for(const [y,a,b] of [[.13,.66,.24],[.31,.586,.094],[1.392,.629,.131],[1.47,.69,.064]]){
       brick(base,d*2.313,y,1.146,a,b,.715,0xbf9372,.024)
     }
     for(let y of [.355,1.447])box(base,d*2.318,y,1.512,.642,.029,.045,gold,3);
     // Bronze andirons and a small votive on either side.
     candle(d*2.848,1.488,.054,d>0?.673:.467);
     candle(d*3.261,1.411,.058,d>0?.379:.76);
     ironwork(d);trim(d)
   }

   cradle();tools();
   const count=21;
   for(let n=0;n<count;n++) {
     const a=(n+.5)*PI/count,t=PI/count-.008;
     const key=n===10,R=key?2.649:2.569,r=key?1.99:2.091;
     const sh=new T.Shape();
     const vert=(angle,radius)=>[radius*cos(angle),1.476+radius*sin(angle)];
     sh.moveTo(...vert(a-t*.5,r));sh.lineTo(...vert(a-t*.5,R));
     sh.lineTo(...vert(a+t*.5,R));sh.lineTo(...vert(a+t*.5,r));sh.closePath();
     mesh(base,new T.ExtrudeGeometry(sh,{depth:key?.584:.533,bevelSegments:2,bevelThickness:.021,bevelSize:.006,steps:1}),
       key?0xb99164:rgb(0x245152,0x749a84,rnd()*.77),11,0,0,.883)
   }
   for(const r of [2.067,2.58]){
     const pts=Array.from({length:28},(_,i)=>[r*cos(i*PI/27),1.481+r*sin(i*PI/27),1.441]);
     arc(base,pts,.022,gold,3,51,7)
   }
   // Fill the two spandrels behind the moulding all the way to the outer
   // masonry. An oblique view should never see through the outside of the arch.
   patch(base,74,4,(u,v)=>{
     const x=-2.51*cos(PI*u),bottom=1.449+2.467*sin(PI*u);
     return [x,bottom+(4.371-bottom)*v,1.221,rgb(0x162d31,0x3b6058,.416+.264*sin(u*18))]
   },0xffffff,8);
   for(const d of [-1,1]){
     box(base,d*2.54,2.203,1.057,.152,4.376,.34,0x674739,8,.013);
     box(base,d*2.677,2.331,1.249,.057,4.531,.144,0x89614c,8,.018);
     box(base,d*2.723,2.331,1.227,.033,4.531,.159,0xc18e60,8,.014)
   }
   for(const [y,z,w,h,d] of [[4.272,1.191,6.059,.137,.358],[4.376,1.273,6.346,.087,.51],[4.543,1.342,6.566,.246,.649]])
     box(base,0,y,z,w,h,d,0x765243,8,.036);
   // A carved keystone, narrow stepped moulding and a few brass studs.
   ornament(base,0,3.775,1.517,1.29);
   for(const [r,bead] of [[2.13,.037],[2.476,.029],[2.534,.043]]){
     const pts=Array.from({length:31},(_,j)=>[r*cos(j*PI/30),1.475+r*sin(j*PI/30),1.413]);
     arc(base,pts,bead,0x936849,8,96,8)
   }
   for(let i=0;i<count;i++){
     if(i===10)continue;
     const a=(i+.5)*PI/count;
     oval(base,2.323*cos(a),1.476+2.323*sin(a),1.431,.033,.033,.015,gold,3,10)
   }
   glaze(count);
   // Hearth slabs and a forged iron spark guard.
   box(base,0,-.215,3.852,32,.45,18.8,0x312527,9);
   for(let i=-7;i<=7;i++)for(let j=0;j<5;j++){
     brick(base,i*1.15,-.063,-1.018+1.542*j,1.135,.192,1.536,0x54444a,.026)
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
   // Rolled bronze lip, a hammered iron shroud, and an inset copper fret
   // over the vents. The sunrise emblem repeats above three splayed feet.
   const brass=0xc68a46,aged=0x805033,rim=0xe4b267,body=0x2b2631;
   const profile=[[0,-.148],[1.042,-.148],[1.174,-.144],[1.266,-.127],[1.385,-.091],
     [1.466,-.04],[1.498,-.009],[1.54,.024],[1.561,.062],[1.575,.098],[1.58,.123],
     [1.593,.129],[1.611,.135],[1.626,.15],[1.63,.182],[1.623,.199],[1.601,.211],[1.583,.215],
     [1.56,.216],[1.536,.21],[1.504,.188],[1.43,.158],[1.303,.147],[1.229,.142],[0,.13]];
   const plate=patch(base,192,profile.length-1,(u,v,i,j)=>{
     const a=tau*u,[r,y]=profile[j];
     const groove=pow(.5+.5*cos(72*a+1.3*v),2)*fade(2,6,j)*(1-fade(9,11,j));
     const rad=r+.008*groove;
     const sheen=.274+.31*sin(a*8+cos(4*a+3*v))+.19*cos(63*a+11.9*v);
     const c=rgb(0x1f1c27,0x694e42,sheen*(.62+.38*groove));
     c.lerp(color(0x121320),.59*fade(20,23,j));
     return [rad*sin(a),y,rad*cos(a),c]
   },0xffffff,3);
   smoothJoin(plate,192,profile.length-1);
   for(const [y,d,g,c] of [[-.093,1.387,.016,aged],[-.051,1.455,.019,brass],[-.022,1.49,.008,rim],
     [.127,1.593,.009,rim],[.166,1.619,.018,aged],[.193,1.621,.011,brass],[.217,1.565,.008,rim]]){
     ring(base,0,y,0,d,g,c,3,128)
   }
   for(let i=0;i<12;i++){
     const a=tau*i/12+.16;
     const p=group(base,'',sin(a)*1.52,.041,cos(a)*1.52);
     p.rotation.y=a;
     const emblem=group(p,'',0,.001,.021);
     emblem.rotation.x=.559;
     cyl(emblem,0,0,0,.095,.091,.032,brass,3,20,.01).rotation.x=PI*.5;
     cyl(emblem,0,0,.019,.081,.083,.017,body,3,18,.006).rotation.x=PI*.5;
     ring(emblem,0,0,.023,.069,.005,aged,3,19).rotation.x=PI*.5;
     for(let j=0;j<8;j++){
       const t=j*PI/4;
       const q=j%2?.037:.05;
       oval(emblem,sin(t)*q*.65,cos(t)*q*.65,.026,.008,q*.611,.008,brass,3,7).rotation.z=-t
     }
     oval(emblem,0,0,.029,.021,.021,.017,rim,3,10);
     for(const sign of [-1,1]){
       for(let j=0;j<4;j++){
         const s=group(p,'');
         s.position.x=sign*(.142+.071*j);
         s.position.z=.02-s.position.x**2*.318;
         s.rotation.set(.576,sign*(.104+.051*j),-.379*sign,'YXZ');
         const h=j===0?.053:.061;
         oval(s,0,0,0,.032,h,.009,0x160d15,3,10);
         oval(s,0,.006,.003,.018,.681*h,.008,0x932713,2,9);
         oval(s,0,.017,.008,.01,h*.348,.005,0xe76921,2,7)
       }
     }
     if(i%4===0){
       const stand=group(p,'',0,-.347,-.205);
       turn(stand,0,0,0,[[0,.001],[.147,.001],[.167,.006],[.177,.017],[.171,.03],[.136,.042],
         [.122,.049],[.114,.067],[.105,.073],[.103,.085],[.12,.14],[.155,.18],[.165,.244],[0,.244]],body,3,32);
       ring(stand,0,.033,0,.153,.012,brass,3,32);
       ring(stand,0,.075,0,.108,.008,aged,3,29);
       for(const s of [-1,1]){
         sweep(stand,[[s*.065,.07,.04],[s*.082,.108,.087],[s*.061,.177,.113],[0,.261,.153]],
           u=>.025-.013*cos(u*PI),aged,3,14,7);
         oval(stand,s*.072,.18,.115,.019,.034,.023,brass,3,9).rotation.z=s*.332
       }
     }
   }

   // Break up the circumference with tilted, individually sized gneiss
   // and slate fragments. Veins continue over the corners of each chip.
   const widths=[.37,.53,.31,.411,.66,.255,.462,.334,.597,.382,.472,.32,.426,.592,.311];
   const normal=tau/widths.reduce((n,v)=>n+v,0);
   let angle=-.287;
   for(const [i,w] of widths.entries()){
     const step=w*normal,a=angle+step*.5;
     angle+=step;
     const r=1.326+.047*rnd();
     const grey=[0x555262,0x745c51,0x474452,0x59473a,0x716760,0x4a4d50,0x534e50][i%7];
     const h=.07+.149*rnd()+(i%4===2?.032:0),z0=.145+rnd()*.091;
     const b=r*Math.tan(step*.5)*(.868+.097*rnd());
     const phase=.14+i*2.39,lean=.29*sin(phase+.34);
     function slab(u,v){
       const t=PI*v,f=sin(t),p=sin(tau*u)*f,q=-cos(t),z=cos(tau*u)*f;
       const soft=x=>Math.sign(x)*pow(abs(x),.731);
       const warp=.988+.079*sin(3.8*p+2.3*q+phase)*cos(4*z-phase)+.035*sin(8.3*z-3.6*q+2.5*p+phase);
       const x=soft(p)*warp-.077*z+.085*q*sin(phase);
       const y=soft(q)*warp;
       const depth=soft(z)*warp+.087*q+.084*p;
       const cap=.801-.171*z+lean*x+.139*sin(phase*1.17);
       return [clamp(x,-.913-.092*depth,.927+.108*depth),
         max(-.764,min(y,cap+.023*y,.927-lean*x+.305*z)),clamp(depth,-.847+.108*x,.861-.115*x)]
     }
     const slabRock=patch(base,32,19,(u,v)=>{
       const [x,y,z]=slab(u,v);
       const c=rgb(grey,0xdac5ab,.04+.06*cos(x*7.87+y*11.423+phase+z*5.137));
       c.multiplyScalar(.627+.258*y+.111*sin(phase+1.14*z));
       c.lerp(color(0xf25315),.57*fade(.44,-.812,z)*fade(-.664,.68,y));
       return [b*x,h*y,z0*z,c]
     },0xffffff,8);
     smoothJoin(slabRock,32,19,true,true);
     slabRock.position.set(r*sin(a),.184+.666*h,r*cos(a));
     slabRock.rotation.set(.126*sin(phase),a+.122*sin(phase*1.587),.103*cos(phase));
     slabRock.material.map=k.mapTile(160,80,(u,v,noise)=>{
       const [x,y,z]=slab(u,v);
       const g=x+lean*y+.43*z+.046*sin(y*7.39+z*6.7+phase)+.017*sin(11*z-18*y+3*x);
       const vein=sin(5.3*g+phase+.055*cos(g*69+3*y)+.081*sin(9.41*y+19*z+phase));
       const mica=Math.exp(-27*abs(vein))+.184*Math.exp(-16*abs(vein-.24));
       const grit=noise();
       const c=185+14*sin(42*g+12*z)+7*sin(117*g+27*y)+48*(grit-.32)+78*mica;
       return [c+9*mica,c-2*mica,c-18*mica]
     })
   }
   for(let i=0;i<74;i++){
     const a=tau*i/74,r=1.131+rnd()*.318,b=.023+rnd()*.056;
     rock(base,r*sin(a),.192+b*.352,r*cos(a),b,b*.777,b*.897,rgb(0x39212b,0x7d6960,rnd()))
   }
 }

 // Each log is profiled along its own axis. The bark, split grain and
 // smouldering underlayer share the same radial function at both cut ends.
 function log(x,y,z,length,r,pitch,angle,burnt=.52){
   const p=group(base,'',x,y,z);
   p.rotation.set(0,angle,pitch,'YXZ');
   const seed=rnd()*tau,I=volume?49:37,J=volume?68:52;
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
     if(volume){
       bark.lerp(color(0xfb6619),.073+.425*fade(.213,.984,u)+.104*pow(1-fade(.842,1.038,scale),3));
       bark.lerp(color(0x524d50),ash*.137*fade(.22,.678,u))
     }
     return [...cylinder(u,a),bark]
   },0xffffff,7,true);
   smoothJoin(tube,I,J,false);
   if(volume){
     // Longitudinal fibres split at short cross-fractures as the bark
     // carbonises. Each island has an ash rim on its windward edge.
     tube.material.map=k.mapTile(384,256,(u,v,noise)=>{
       const a=v*tau;
       const sag=.007*sin(u*34+seed+a*3)+.014*sin(u*10.41+seed+2*a)+.0028*cos(4*a-u*115);
       const q=a+u*.236+sag*2+.016*cos(31.*u+4*a);
       const plate=abs(sin(12.*q+.681*cos(9.*u-a*3.)));
       const cross=abs(sin(39*u+.671*sin(5*a+seed)+.557*sin(q*12+seed)+.09*cos(21.*a+81.*u)));
       const cell=min(plate,cross);
       const heat=fade(.14,.847,u)*(.382+.64*fade(-.617,1,cos(4.*a+seed-u*11)))+.158;
       const fissure=Math.exp(-cell*14.33);
       const fibre=sin(a*54+sag*24+u*2.1+1.4*sin(16*q+seed))+.63*sin(123*q-4*u+seed);
       const ash=pow(.5+.5*cos(22*u+3.076*sin(7*a+seed)),5.3)*fade(.22,.61,u);
       const dust=pow(.5+.5*sin(39*a+.98*cos(9*q+seed+u*23)),5);
       const bright=171+27*fibre+26*dust+53*ash+58*(noise()-.5);
       const c=bright*(.352+.648*fade(.041,.274,cell))*(.482+.518*plate);
       return [c+fissure*heat*471,c+fissure*heat*252+ash*17,c+fissure*heat*57+ash*36]
     });
     tube.userData.optics=[.39,.823,false]
   }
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
     if(volume){
       disk.material.map=k.mapTile(208,92,(u,v,noise)=>{
         const a=tau*u;
         const b=v*(1+.042*sin(3*a+q)+.017*cos(9*a-2*v)+.009*sin(a*17+v*21));
         const line=.5+.5*sin(84*b+q+sin(b*29+q));
         const knots=pow(line,3.177);
         const cut=pow(abs(cos(a*44+q+.415*b)),14);
         const powder=36*(noise()-.5);
         const grain=204+powder+43*line-73*knots-36*cut*v;
         return [grain+9,grain,grain-18]
       });
       disk.userData.optics=[.81,.368,false]
     }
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
 // Map warped charcoal seams in the local coordinates of each coal.
 // The same seams cut the crust, darken the ash and expose hot material.
 function fissure(p,q,r,phase){
   const twist=.72*sin(2.21*p+3.613*q+4.82*r+phase);
   const a=4.17*p+1.62*r+.92*q+twist+.211*sin(8.33*r+4.83*p+phase)+phase;
   const b=4.17*r-1.929*p+2.975*q-.543*twist+.215*cos(9.88*p+5.64*q+phase)+.623*phase;
   const x=abs(sin(a+.183*sin(1.083*a+3.53*b)));
   const y=abs(sin(b+.123*cos(1.91*a-3.43*b)));
   return min(x,y+.038)
 }
 function charcoal(p,q,r,i,heat,bright){
   const a=2.381*i+.127,split=fissure(p,q,r,a);
   const spot=.49+.316*cos(2*p+3.65*r-2.32*q+a)+.206*sin(5.734*p+4.395*q+r*4.29-a);
   const layer=.5+.5*cos(6.1*p+3.13*q+2.71*r+1.78*sin(5*q+i));
   const burn=clamp(1.14-1.17*split+.526*spot-.91*fade(-.52,.97,q));
   const ash=fade(.16,.911,q+.384*layer+.131*cos(17*p+3*r))*(.79-.52*spot);
   const chip=rgb(0x24171b,0x6a524b,.14+.362*layer);
   chip.lerp(color(0xb7a498),ash*fade(.086,.633,split));
   if(!bright)return chip;
   const flame=rgb(0xd42d09,0xff6e0e,fade(.24,.86,heat*.36+.71*spot));
   flame.lerp(color(0xffdb6a),fade(.38,.94,.52*heat+.19*spot+.38*burn)*(1-fade(.018,.39,split)));
   return rgb(chip,flame,burn*(.674+.31*heat))
 }
 function bedHeight(x,z){
   return .214+.031*sin(x*8+sin(7*z))+.019*cos(z*19+2*x)+.052*fade(1.232,.14,sqrt(x*x+z*z))
 }
 if(volume){
   // The charcoal shelf is one continuous field. Cracks live between
   // warped cells, with white-hot pinholes at their intersections.
   const ash=patch(base,147,41,(u,v)=>{
     const a=tau*u,x=1.289*v*sin(a),z=1.289*v*cos(a);
     const sh=.42+.327*sin(32*x+sin(24*z)*1.69)+.226*cos(45*z+.467*x)+.121*rnd();
     const c=rgb(0x736163,0xfffbed,.43+.557*sh);
     return [x,bedHeight(x,z)+.027*(.81-sh),z,c]
   },0xffffff,2,true);
   smoothJoin(ash,147,41);
   ash.material.map=k.mapTile(736,162,(u,v,noise)=>{
     const x=1.289*v*sin(tau*u),z=1.289*v*cos(tau*u);
     const p=x*41+1.172*sin(27*z+1.6*sin(20*x-3*z)),q=z*31+1.116*cos(19*x+z*16);
     const a=sin(p+.116*cos(q*3)+.066*sin(p*7));
     const b=sin(q+.483*a+.128*sin(p*4));
     const dust=cos(1.917*p+3.712*q)+.61*sin(p*5.16+q*2.01);
     const crack=Math.exp(-4.08*min(abs(a),abs(b)));
     const hot=clamp((.713+.382*sin(x*13.2+6*z)+.329*cos(z*11.2)+.076*dust+noise()*.159)*(1-fade(.72,1,v)));
     const edge=hot*(.369+.941*crack);
     const c=21+noise()*21+11*dust;
     return [c+341*edge,c*.62+159*edge**1.61,c*.74+54*pow(edge,2.58)]
   });
   ash.userData.optics=[.163,.931,false]

 }
 for(let i=0;i<(volume?161:115);i++){
   const a=rnd()*tau,d=sqrt(rnd()),b=(volume?.023:.033)+rnd()**2*(volume?.116:.128);
   const x=d*sin(a)*(volume?1.191:1.391),z=d*cos(a)*(volume?1.165:.864);
   const bright=rnd()<(volume?.79:.59),heat=rnd(),e=volume?bedHeight(x,z):.119;
   const c=rgb(0xd22d08,0xffb421,.84*heat);
   const o=rock(base,x,e+b*.274*rnd(),z,b,b*.764,b*1.14,(p,q,v,f)=>{
     if(volume)return charcoal(p,q,v,i,heat,bright);
     const dark=rgb(0x1a0f14,0x917568,.613*max(0,q)**3);

     const stripe=.5+.5*sin(6.26*p-4.83*q+3.81*v+heat*4);
     return bright?rgb(dark,c,.091+.907*fade(.317,.94,stripe)*(.831-.216*q)):dark
   },volume&&b>.093?1:0);
   if(volume){
     const g=o.geometry,pts=g.attributes.position,phase=a+.178*i;
     for(let j=0;j<pts.count;j++){
       const x=pts.getX(j),y=pts.getY(j),z=pts.getZ(j);
       const cap=.714+.216*sin(phase)+.226*z-.151*x;
       pts.setXYZ(j,min(.852+.059*z,max(-.865+.177*y,x)),max(-.773,min(y,cap,.813-.326*z)),
         min(.861-.181*x,max(-.807-.18*y,z)))
     }
     g.computeVertexNormals();
     const [rows,cols]=g.userData.grid;
     smoothJoin(o,cols-1,rows-1,true,true);
     k.etch(o,b>.093?4:3,(u,v,j,l)=>{
       const t=PI*v,p=sin(tau*u)*sin(t),q=-cos(t),r=cos(tau*u)*sin(t);
       const ash=sin(21.274*p-11.217*r+i+1.435*sin(19.77*q+7.683*p));
       const vein=fissure(p,q,r,2.381*i+.127);
       const grain=sin(5.672*l+14.981*j+11.493*i)*777.11;
       const mote=grain-Math.floor(grain);
       const light=1-fade(.036,.377,vein+.045*ash);
       const spark=1-fade(.037,.092,vein);
       const fleck=pow(mote,9)*(1-.83*light);
       return (bright?.596:.811)+.191*mote+.067*ash-.259*fleck+
         (bright?.648:-.315)*light+(bright?.151:-.089)*spark
     })
   }
   if(bright){
     o.material=material(0xffffff,2).clone();o.material.vertexColors=true
   }
 }
 if(volume){
   // A twisted five-log lay. Each butt sits on the coal bed and the
   // free ends meet their neighbours round a hollow chimney.
   for(let i=0;i<5;i++){
     const a=i*tau/5+.083*sin(4.219*i)+.435,b=a+1.164;
     const radius=.174+.039*cos(i*4.37+.453);
     const lo=1.043+.053*cos(a*2.311),hi=.234+.028*sin(3.83*a);
     const x=lo*cos(a),z=lo*sin(a),X=hi*cos(b),Z=hi*sin(b);
     const y=bedHeight(x,z)-.007+radius*.781,Y=1.116+.169*sin(a*1.49+.051);
     const length=Math.hypot(x-X,z-Z,Y-y);
     log(.5*(x+X),.5*(y+Y),.5*(z+Z),length,radius,
       Math.asin((Y-y)/length),Math.atan2(z-Z,X-x),.867)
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
       float intensity=.819+.251*heat+.141*kick;
       vec3 sum=vec3(0.);
       float trans=1.;
       float jitter=.358+.284*fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));
       float sway=.116*sin(uT*2.31)+.04*sin(uT*7.39);
       if(abs(x)<1.83&&y<3.58&&y>.14){
         for(int j=0;j<35;j++){
           vec3 p=world+ray*(-.814+.049*(float(j)+jitter));
           float h=(p.y-.244)/intensity;
           if(h<0.||h>2.815||trans<.017)continue;
           vec3 u=vec3(p.x*1.96,p.y*.897-uT*1.281,p.z*1.893);
           vec3 v=cloud(u*1.641+vec3(.079*uT,0.,11.))*2.-1.;
           vec3 w=cloud(u*3.711+v*.665+vec3(0.,-uT*.271,0.))*2.-1.;
           vec3 thread=cloud(u*7.533+v*1.714+w*.226)*2.-1.;
           vec2 q=vec2(p.x,p.z-.171)+(.049+.179*h)*v.xz+(.089+.031*h)*w.xy+.053*thread.xz;
           q.x+=h*(.102*sin(2.486*uT-2.271*h)+sway*.496);
           float hot=.598-length(q*vec2(.832,1.286))-.171*h-.04*h*h;
           hot=max(hot,.477-length((q-vec2(.683-.113*h,.031))*vec2(.961,1.492))-.241*h);
           hot=max(hot,.429-length((q+vec2(.754-.061*h,.086))*vec2(.916,1.406))-.214*h);
           float curl=abs(sin(6.439*q.y+5.37*h+w.z*1.423-uT*5.31));
           float sheet=(.584+.159*v.x-.213*h)-abs(.434*q.x)-abs(2.79*q.y+.417*sin(4.62*q.x+1.22*h));
           hot=max(hot,sheet+.13*curl-.124);
           hot+=.208*v.y+.146*w.x+.099*thread.y+.119*sin(10.772*q.x+3.138*v.z+q.y*3.431+2.9*h-uT*2.646)-.081*curl;
           float f=smoothstep(-.025,.168,hot)*smoothstep(.016,.283,h)*(1.-smoothstep(2.188,2.81,h));
           float peak=exp(-19.45*abs(hot-.201));
           float a=clamp((.083+.101*peak+.142*smoothstep(.13,.338,hot))*f,0.,.53);
           vec3 c=mix(vec3(.997,.051,.0),vec3(1.363,.585,.018),smoothstep(.002,.207,hot));
           c=mix(c,vec3(1.533,1.181,.661),smoothstep(.132,.394,hot-.059*h));
           sum+=(c+vec3(.192,.154,.067)*peak)*a*trans;
           trans*=1.-a;
         }
       }

       float rim=(1.-smoothstep(1.69,2.09,abs(x)))*smoothstep(.081,.339,y)*(1.-smoothstep(3.13,3.65,y));
       sum+=vec3(1.,.348,.03)*halo*(.46+.196*heat+.116*sin(uT*5.62));
       gl_FragColor=vec4(sum*rim,(1.-trans)*rim);
     }
   `,glow,{transparent:true,depthWrite:false,premultipliedAlpha:true});
   plane.position.set(0,1.921,.214);plane.renderOrder=4;
   plane.userData.gpuSurface=true;
   proxy=plane;
   bloom(.06,1.09,.998,4.42,.469)
 }else {
   // The curves are closed in azimuth, so neither the folds nor the
   // glow have a fixed viewing direction. Hot gas collects in veins
   // following the rising flow. Cooler edges thin and detach near the tip.
   function flareMap(seed,layer){
     const wick=layer===0,glow=layer===2;
     const warm=wick?[255,255,223]:glow?[255,107,14]:[255,221,99];
     const rust=wick?[255,103,6]:glow?[219,27,3]:[255,46,3];
     return k.mapTile(184,112,(u,v)=>{
       const a=tau*v+seed,p=u*7.8+seed;
       const eddy=.37*sin(p*1.93+3*a)+.22*cos(2*a-4.15*p+1.201*sin(3*a+p))+.057*sin(7*a+8.4*p);
       const line=a+.473*sin(1.4*p)+.2*cos(3.311*p+a)+.33*eddy;
       const streak=cos(4*line-1.51*p+1.073*sin(2*line+p));
       const shape=.33*sin(2*line+p)+.28*cos(3*line-1.6*p)+.12*streak+.9*eddy;
       const tail=u+.19*shape+.052*cos(3*a+1.38*p);
       const rise=fade(.011,.173,u-.07*shape);
       const smoulder=fade(.14,.339,u)-fade(.304,1.04,tail);
       const veins=fade(.49,1,streak)*fade(.11,.41,u);
       const hot=clamp(.17+smoulder*(wick?.79:.732)+.22*shape+.35*veins-.415*fade(.53,.901,u));
       const edge=fade(.091,.663,u);
       const taper=(1-fade(.69,.995,u))*(1-fade(glow?.19:.47,.99,tail));
       const fold=fade(-.616,.213,shape-.36*(u-.6)+.283*streak);
       const alpha=rise*taper*((wick?.71:.45)+fold*(wick?.29:.55))*
         (1-edge*(1-fade(-.658,-.288,shape)))*(1-.51*fade(.57,.94,-streak));
       const blue=wick||glow?0:.73*(1-fade(.026,.212,u))*fade(.15,.64,shape);
       const tint=(i,x)=>((1-hot)*rust[i]+warm[i]*hot)*(1-blue)+blue*x;
       return [tint(0,101),tint(1,125),tint(2,247),alpha]
     })
   }
   function plume(p,h,r,angle,d,layer,seed,free=false){
     const wick=layer===0,halo=layer===2;
     const I=free?32:49,J=free?18:28;
     const m=new T.MeshBasicMaterial({map:flareMap(seed,layer),side:T.DoubleSide,
       transparent:true,opacity:halo?.173:wick?.716:free?.537:.462,depthWrite:false});
     m.userData.finish=2;
     const ling=patch(p,I,J,(u,v)=>{
       const a=tau*v,t=u*(wick?.831:halo?1.026:1);
       const phase=seed+t*(7.621+1.683*sin(2*seed));
       const swell=(.62+.553*sin(PI*u+.086)+.17*cos(7.912*u+seed));
       const wood=.119*sin(2.275*phase+angle)+.091*cos(2.81*phase-1.98*seed);
       const flame=r*(wick?.671:halo?1.311:1)*swell*pow(1-u,.693)*(1+wood);
       const edge=1+.204*sin(a*3+phase)+.11*cos(a*2-.94*phase)+
         .088*sin(a*5-1.792*phase)+.076*sin(4*a+2.3*phase+sin(a*3+phase));
       const bend=r*(.141+.455*t)*sin(phase+.762)*sin(4.17*t+seed)+.158*r*t*sin(2.21*phase);
       const radial=(halo?.009:0)+r*(.128+.392*t)*sin(phase+angle*.515)*t-d*(.15*t+.451*t*t);
       const dx=flame*edge*cos(a),dz=flame*(.595+.177*sin(phase))*edge*sin(a);
       const twist=angle+t*(1.482+.621*sin(seed*2));
       const x=sin(angle)*radial+cos(angle)*bend+cos(twist)*dx+sin(twist)*dz;
       const z=cos(angle)*radial-sin(angle)*bend+cos(twist)*dz-sin(twist)*dx;
       const y=h*(t+(.017+.028*u)*sin(2*a+phase)*sin(PI*u));
       return [x,y,z]
     },m);
     smoothJoin(ling,I,J,false);
     ling.userData.optics=[.048,.982,false]
   }
   for(let j=0;j<12;j++){
     const a=j*2.399,d=.08+.788*(j/12)**.795;
     const p=group(root,'Flame'+j,sin(a)*d,.315+.061*sin(a*2.82),cos(a)*d);
     const h=2.467-1.477*d+.218*sin(3.18*a+.79),r=.409-.177*d;
     const seed=1.97*j+.377;
     plume(p,h,r,a,d,0,seed);
     plume(p,h,r,a,d,1,seed);
     if(j%2===0)plume(p,h*1.06,r,a,d,2,seed);
     tongues.push(p)
   }
   // Thin blue roots follow the exposed coals in each of the five gaps.
   // Fade at the foot and along the shredded crest so the light is viewed
   // as gas even from behind or directly over the bowl.
   for(let i=0;i<5;i++){
     const a=i*tau/5+1.116,span=.263+.034*sin(2.24*i);
     const p=group(root,'Kindle'+i,.911*cos(a),.282,.911*sin(a));
     const map=k.mapTile(160,94,(u,v)=>{
       const x=u*9.71+2.352*i;
       const lane=x+.233*sin(2.81*x+v*2.46)+.325*sin(1.42*x-3.71*v);
       const f=.502+.38*sin(2.973*lane-2.83*v)+.136*sin(6.31*lane+.97*v)+.098*cos(3.37*lane+4.62*v);
       const g=.21+.507*f+.147*cos(1.19*lane+4.174*v);
       const z=sin(u*PI),height=v+.112*sin(2.45*lane-5.52*v)-.164*z;
       const edge=.72*fade(g-.027,g+.107,height)*(1-fade(g+.055,g+.173,height));
       const hot=fade(.218,.594,v-.134*f)*(1-.222*edge);
       const glass=fade(-.011,.142,v)*fade(0,.34,z)*(1-fade(.735,1,v));
       const opacity=(.349*(1-fade(g-.28,g+.12,height))+.479*edge+.172*f)*glass;
       return [99+177*hot+33*edge,112+116*hot+113*edge,255-208*hot+36*edge,clamp(opacity)]
     });
     const m=new T.MeshBasicMaterial({map,side:T.DoubleSide,transparent:true,opacity:.647,depthWrite:false});
     m.userData.finish=2;
     const r=patch(p,46,19,(u,v)=>{
       const b=span*(2*u-1)+.129*v*sin(5.67*v+i+.7*u);
       const f=.89+.131*sin(14.239*u+2.37*i+1.846*v)+.073*sin(26.87*u+4.21*v);
       const h=.479*v*f*(.529+.471*pow(sin(u*PI),.61));
       const radial=.943-.132*v+.063*sin(7.41*u+v*4.11+i)+.03*cos(16.9*u-2.14*v);
       return [radial*cos(b)-.911,h,radial*sin(b)]
     },m);
     r.userData.optics=[.021,.979,false];
     p.rotation.y=-a;
     roots.push(p)
   }
   // Separately advected jets peel away from the attached flame sheet.
   // The displaced origin of each jet travels with its own updraft.
   for(let i=0;i<9;i++){
     const jet=group(root,'FlameJet'+i);
     const a=2.39267*i;
     plume(jet,.836+.136*cos(2*a),.189+.066*cos(a),a,.126,1,5.*a+.63,true);
     jets.push(jet)
   }
 }

 for(let i=0;i<(volume?24:52);i++){
   const p=group(root,'Ember'+i);
   oval(p,0,0,0,.008+.004*(i%2),.013+.011*(i%4),.009,i%3?0xff9b2c:0xffedaa,2,6);
   if(volume){
     const h=.053+.021*(i%4);
     sweep(p,[[0,0,0],[.003,-h*.47,.003],[.018*cos(i),-h,.004]],u=>.0064*(1-.944*u),
       (u,a)=>rgb(0xffe589,0xc92802,u),2,7,6)
   }
   if(volume&&i%3===2){
     const halo=new T.MeshBasicMaterial({color:0xff5811,side:T.DoubleSide,transparent:true,opacity:.071,depthWrite:false});
     halo.userData.finish=2;
     oval(p,0,0,0,.031,.069,.031,halo,2,10)
   }
   sparks.push(p)
 }
 // The handle and toast rotate together about the rod's X axis. The
 // pivot stays still when the player turns it to expose the other side.
 let roast;
 if(volume){
   const carrier=group(root,'Skewer',0,1.82,0);
   const roll=group(carrier,'Roll');
   carrier.visible=false;
   const copper=0xc67643,gilt=0xffd181,navy=0x1b5359,edge=0x603527;
   const steel=0xb6a694;
   const grain=(x,z)=>{const q=sin(x*43.97+z*72.34)*12574.92;return q-Math.floor(q)};
   function lathe(p,points,tint,material=1,n=48){
     const o=turn(p,0,0,0,points,tint,material,n);
     o.rotation.z=-PI*.5;return o
   }
   function band(x,r,d,c,material=3){
     const o=ring(roll,x,0,0,r,d,c,material,48,9);
     o.rotation.set(0,PI*.5,0);return o
   }
   lathe(roll,[[.001,-.557],[.018,-.504],[.018,.814],[.029,.893],[.036,.955],[.001,.96]],steel,3,22);
   lathe(roll,[[.021,.728],[.047,.741],[.049,.765],[.042,.777],[.07,.811],[.074,.876],
     [.081,.898],[.089,.941],[.092,.992],[.083,1.02],[.04,1.03]],copper,3);
   for(const x of [.751,.828,.859,.937])band(x,x>.9?.09:x>.79?.075:.047,.0053,gilt);
   const grip=patch(roll,49,64,(u,v)=>{
     const a=u*tau,r=.078+.021*sin(PI*v)+.007*cos(tau*v)+.011*pow(sin(3*PI*v),2);
     const line=sin(19*a+8.2*v+1.36*sin(7*a-9*v)+1.334*cos(13*v));
     const dark=rgb(0x561d14,0xa5552c,.37+.17*cos(8*a-7*v)+.167*line);
     dark.lerp(color(0xe0994c),.104+.092*pow(cos(15*a+.336*line),8));
     return [.963+.453*v,r*cos(a),r*sin(a),dark]
   },0xffffff,1);
   smoothJoin(grip,49,64);
   k.etch(grip,4,(u,v,i,j)=>.927+.098*grain(i,j)+.14*sin(197*u+6.11*v+1.16*cos(12*v-39*u)));
   for(let j=0;j<8;j++){
     const t=j*PI/4;
     const line=Array.from({length:23},(_,i)=>{
       const v=.047+.861*i/22,a=t-.471*v;
       const r=.077+.021*sin(PI*v)+.007*cos(tau*v)+.011*pow(sin(3*PI*v),2);
       return [.963+.453*v,r*cos(a),r*sin(a)]
     });
     sweep(roll,line,.0028,edge,0,24,6)
   }
   lathe(roll,[[.084,1.389],[.101,1.401],[.099,1.419],[.092,1.435],[.096,1.508],
       [.082,1.534],[.041,1.552],[0,1.553]],navy,1);
   for(const [x,r] of [[.963,.093],[.982,.09],[1.405,.098],[1.423,.096],[1.51,.094],[1.536,.079]]){
     band(x,r,.0048,x<1?gilt:copper)
   }
   for(let i=0;i<14;i++){
     const a=i*tau/14;
     const q=group(roll);q.rotation.x=a;
     const face=box(q,1.464,.095,0,.026,.003,.024,i%2?copper:gilt,3,.003,1);
     face.rotation.y=.785;
     if(i%2===0)oval(q,1.464,.098,0,.006,.004,.006,0xffedaa,1,7)
   }
   oval(roll,1.552,0,0,.019,.046,.046,gilt,3,16);
   // Split at the equator into two fully rounded halves. Cooked skins
   // share rim positions, with slight expansion toward the hot pole.
   // Coarse uneven patches of syrup with a fine blistered crust.
   // Reuse the same distribution throughout the eight exposure levels.
   const malt=(x,y)=>{
     const i=Math.floor(x),j=Math.floor(y);
     const u=fade(0,1,x-i),v=fade(0,1,y-j);
     const p=grain(i,j)*(1-u)+grain(i+1,j)*u;
     const q=grain(i,j+1)*(1-u)+grain(i+1,j+1)*u;
     return p*(1-v)+q*v
   };
   const states=[];
   for(let side=0;side<2;side++){
     const steps=[];
     for(let j=0;j<8;j++){
       const groupName='Sugar'+side+'Step'+j;
       const part=group(roll,groupName);
       const heat=j/7;
       for(const d of [-1,1]){
         const pink=d===1;
         const cold=pink?0xffb6b1:0xfff1d6;
         const shell=patch(part,34,52,(u,v,i,l)=>{
           const a=(u+side+.5)*PI,b=v*PI;
           // Allocate samples by distance along the cut, rolled edge and
           // middle of the cylinder. Avoid a wide stretched strip at v=.5.
           const t=abs(2*v-1),d1=22/52,d2=34/52,corner=(t-d1)/(d2-d1)*PI*.5;
           let radial,length;
           if(t<d1){
             radial=.212+.005*cos(.5*PI*t/d1);
             length=.146*t/d1
           }else if(t<=d2){
             length=.146+.056*sin(corner);
             radial=.156+.056*cos(corner)
           }else{
             const e=(t-d2)/(1-d2);
             length=.202+.0019*pow(sin(PI*e),2)-.006*pow(e,5);
             radial=.156-.138*e
           }
           const rim=radial/.218;
           const pole=pow(max(0,sin(u*PI)),.63);
           const hot=heat*pole;
           const bump=.5+.5*cos(6*a+.972*d+sin(b*1.39));
           const x=d*.224+Math.sign(v-.5)*length+.0037*rim*sin(a*3+1.73*d);
           const squash=1+.011*cos(4*a+.382*(t-.5))+.006*cos(a*7+3*b+.248*d);
           const r=radial*(squash+.023*bump+.057*hot);

           const s=5.49*u+17*d+2.36*side+.53*sin(3*b+a),h=7.7*v+.27*sin(4*a-b);
           const variation=.52*malt(s,h)+.277*malt(s*2.57+51,h*2.16)
             +.14*malt(s*5.91,h*4.37)+.063*grain(i,l);
           const low=clamp(hot*(.974+1.16*(variation-.5))*(.706+.303*rim));
           const c=rgb(cold,0xffc268,fade(.024,.526,low));
           c.lerp(color(0xe4822b),fade(.338,.766,low));
           c.lerp(color(0xa24219),.841*fade(.667,1.039,low));
           c.lerp(color(0x5f240d),.81*fade(.865,1,low)*fade(.493,.693,variation));
           c.multiplyScalar(.891+.074*rim+.049*bump+.041*pole*(variation-.5));
           return [x,r*cos(a),r*sin(a),c]
         },0xffffff,0);
         k.etch(shell,3,(u,v,i,l)=>{
           const a=PI*(u+.5+side),b=PI*v;
           const q=.5*(1+cos(29*a-21*b+1.155*cos(17*b+2*a)));
           const pore=grain(i,l);
           const craters=malt(i*.18+19*d,l*.23+side*30);
           return .977+.132*(pore-.43)+.035*q-heat*sin(PI*u)*
             (.422*pow(pore,10)*q+.111*fade(.55,.9,craters)+.217*fade(.77,.97,craters))
         })
       }
       part.visible=j===0;
       steps.push(part)
     }
     states.push(steps)
   }
   // Every possible pair of heat levels shares both equator normals.
   for(let d=0;d<2;d++)for(let end=0;end<2;end++)for(let l=0;l<=52;l++){
     const normal=(side,j)=>states[side][j].children[d].geometry.attributes.normal;
     const idx=side=>l+(end===side?0:34*53);
     const n=vec().fromBufferAttribute(normal(0,0),idx(0));
     n.add(vec().fromBufferAttribute(normal(1,0),idx(1))).normalize();
     for(let side=0;side<2;side++)for(let j=0;j<8;j++)normal(side,j).setXYZ(idx(side),n.x,n.y,n.z)
   }
   // Two enamel faces on the handle cap indicate which side is heating.
   for(const d of [-1,1]){
     const cap=group(roll);cap.rotation.x=d<0?0:PI;
     oval(cap,.905,.086,0,.025,.007,.03,d<0?0x53bbb7:0xff8456,1,13)
   }
   roast={carrier,roll,states}
 }
 let moment=-10;
 return {
   fps:25,grain,glow,candles,proxy,roast,
   prepareGL(){
     if(volume)return;
     // Keep the moving grain in object space when dragging the camera.
     base.traverse(m=>{
       const mat=m.material,finish=mat?.userData.finish;
       if(finish!==7&&finish!==8&&finish!==9&&finish!==11)return;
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
             if(wallP.y<.091){
               float rack=length((wallP.xz-vec2(-3.946,1.781))*vec2(1.317,1.233));
               float tools=length(wallP.xz-vec2(3.948,1.672));
               float candles=length((vec2(abs(wallP.x),wallP.z)-vec2(3.031,1.473))*vec2(1.614,2.613));
               float plinth=length((vec2(abs(wallP.x),wallP.z)-vec2(2.33,1.19))*vec2(1.633,1.676));
               diffuseColor.rgb*=(.137+.863*smoothstep(.498,1.246,rack))*(.081+.919*smoothstep(.368,.769,tools));
               diffuseColor.rgb*=(.206+.794*smoothstep(.495,1.05,candles))*(.145+.855*smoothstep(.382,.954,plinth));
             }
             if(wallP.z<1.727&&wallP.y>3.784)diffuseColor.rgb*=1.-.739*smoothstep(3.784,4.251,wallP.y)*(1.-smoothstep(2.827,3.313,abs(wallP.x)));
             if(wallP.z<.737&&wallP.y>1.74)diffuseColor.rgb*=1.-.782*smoothstep(1.74,3.79,wallP.y);
           `).replace('#include <normal_fragment_maps>',`
             #include <normal_fragment_maps>
             normal=normalize(normal+.079*(grit-.5)+.043*(mottle-.5));
           `).replace('#include <opaque_fragment>',`
             #include <opaque_fragment>
             if(FINISH_ID==9){
               float glint=exp(-4.41*abs(3.03-abs(wallP.x)))*smoothstep(1.29,1.75,wallP.z);
               gl_FragColor.rgb+=vec3(.068,.019,.001)*glint*(.638+.372*patina);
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
       l.intensity=.358*wick.scale.y
     }
     for(let i=0;i<tongues.length;i++){
       const p=tongues[i],a=t*4.76+i*2.13;
       const surge=(.694+heat*.219+.162*kick)*(.927+.122*cos(1.513*a)+.091*sin(a));
       const height=min(surge,1+.316*(surge-1));
       p.scale.set(1+.088*sin(a*.944),height,1+.105*cos(a*.81));
       p.rotation.set(sin(a)*.136,.71*sin(t*1.61+i),cos(a*.74)*.139)
     }
     for(let i=0;i<roots.length;i++){
       const p=roots[i],a=i*tau/5+1.116,b=t*8.37+i*4.41;
       const w=.693+.111*heat+.179*kick;
       p.scale.set(1,w*(1+.237*cos(b)+.114*sin(2.366*b)),1);
       p.rotation.set(.126*sin(b),-a+.134*sin(b*.422),.19*cos(b*.61),'YXZ')
     }
     for(let i=0;i<jets.length;i++){
       const p=jets[i],u=(t*(.73+i%5*.089)+i*.28473)%1;
       const a=2.39267*i+.128*sin(t*2.73+i);
       const pulse=sin(PI*u);
       const expand=.005+pulse*pulse*(.791+.214*sin(4*i+t))*(.75+.142*heat+.22*kick);
       const r=(.641+.081*(i%5))*(1-.522*u)+.12*sin(i+u*8.72);
       const y=.445+u*(.886+.274*heat+.157*cos(5*i)+.17*kick);
       p.position.set(sin(a)*r+.141*sin(6.32*u+a),y,cos(a)*r);
       p.scale.set(expand,expand*(.79+.599*u),expand);
       p.rotation.set(-.176*cos(a)+.151*sin(8.07*u+i),a+.63*sin(6*u),.282*sin(a))
     }
     for(let i=0;i<sparks.length;i++){
       const p=sparks[i],u=(t*(.244+i%5*.027)+i*.17331)%1,a=.73*i;
       const r=(.312+i%6*.129)*(volume?.892:1);
       p.position.set(cos(a)*r+.216*sin(a+u*7.)+.119*cos(a+u*5.2),.43+u*(1.23+heat*.336+i%3*.283),volume?sin(a)*r:.32+.572*sin(a));
       p.rotation.z=.261*cos(u*9.32+i);p.scale.setScalar(.057+sin(PI*u)*(.529+i%4*.192))
     }
     if(volume)orbit([0,1.047,0],max(6.648,6.44/view.aspect),view.yaw+.25,.267+view.pitch,38);
     else orbit([0,1.835,.522],9.202+clamp((1.6-view.aspect)*.963,0,.688),view.yaw,.112+view.pitch,34);
   }
 }
};
