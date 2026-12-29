
// The little island has a continuous stream from the pool to its falling
// edge. Only named pivots are animated in the PICO volume.
scenes[118]=function(k){
 const {T,root,scene,state:s,view,rnd,PI,tau,cos,sin,abs,max,min,clamp,color,rgb,group,material,
   mesh,oval,box,cyl,ring,arc,stick,patch,rock,lights,dir,orbit}=k;
 scene.background=color(0x296c91);
 const land=group(root,'Island'),teal=0x15989a,wood=0x8c5236,wall=0xffe1a2,ink=0x254864,
   sun=0xffce49,cream=0xfff5d0,red=0xec5540,mint=0x9ac954;
 lights(1.076,0xbff3ff,0xcca8bb);dir(0xffc876,1.33,1,4,-4);
 // Weathered basalt and an irregular, grassy upper shelf.
 const geo=patch(land,6,32,(u,v,i,j)=>{
   const a=v*tau,h=[-1.388,-1.216,-.932,-.619,-.337,-.11,.077][i];
   const r=[.041,.421,.819,1.069,1.296,1.428,1.466][i]*(1+.08*sin(a*4.)+.059*cos(a*7.+.33*i));
   const c=rgb(0x35435a,0x968167,.73*u+.24*rnd());
   return [r*sin(a),h+.066*sin(7*a+u),r*cos(a)*.821,c]
 },0xffffff,4,true);
 cyl(land,0,.079,0,1.513,1.451,.158,0x65ad61,0,38).scale.z=.821;
 oval(land,0,.137,0,1.527,.181,1.249,0x8cc958,0,41);
 for(let j=0;j<39;j++){
   const a=tau*j/39,r=1.391+.046*sin(4*a);
   const x=r*sin(a),z=r*.816*cos(a);
   if(z>0&&x>.04&&x<.67)continue;
   const tall=.146+.337*rnd();
   rock(land,x*.959,-.116,z*.959,.232,tall,.221,rgb(0x536464,0x937c67,rnd()));
   const shrub=rock(land,x,.141,z,.184,.102+rnd()*.102,.178,j%2?0x53a557:0x79ba51);
   if(j%4===2){
     const len=.327+rnd()*.486;
     arc(land,[[x,.198,z],[x*1.11,.045,z*1.071],[x*1.1,-len,z*1.067]],.021,0x497748,0,8,5);
     for(let i=0;i<4;i++)oval(land,x*1.114+sin(3*i)*.088,.02-i*len/4,z*1.083,.065,.084,.047,i%2?0x64b352:0x87c73f,0,8).rotation.z=.76*cos(i*3)
   }
 }
 for(let i=0;i<19;i++){
    const a=i*2.4,r=.39+.71*rnd();
    const b=.096+.22*rnd();
    rock(land,r*sin(a),-1.42+r*.86,.87*r*cos(a),b,b*1.179,b*.88,i%2?0x53505c:0x766150)
 }
 const stream=group(land,'Stream');
 oval(stream,.431,.288,-.29,.496,.063,.526,0x46cde1,1,28);
 patch(stream,18,8,(u,v)=>{
   const z=-.278+u*1.482;
   const x=.394+.1*sin(u*6.07+.74)-u*.079+(v-.5)*(.331+.067*sin(7*u));
   return [x,.345-.167*u**3+.017*cos(u*17.+v*3.),z,rgb(0x20aacc,0x9df5ee,.42+.45*cos(v*PI*2.+u))]
 },0xffffff,1);
 for(let i=0;i<9;i++){
   const x=.198+i*.039,r=.036+rnd()*.042;
   arc(stream,[[x,.206,1.126],[x,.15,1.198],[x,-.071,1.247],[x+.046*cos(i*2),-.543-rnd()*.718,1.271]],
     r,i%3===0?0xceedf1:i%2?0x5fe4e1:0x2bbfdb,1,15,6)
 }
 const spray=[];
 for(let j=0;j<13;j++){
   const p=group(root,'Fall'+j);
   oval(p,0,0,0,.052,.094+.013*(j%5),.057,j%3?0x67dfef:0xf7ffff,1,8);
   spray.push(p)
 }
 // Footbridge and the path up to the mill.
 for(let i=0;i<9;i++){
   const x=-.17+i*.108;
   const h=.399+.059*sin(PI*i/8);
   box(land,x,h,.598,.103,.051,.391,i%2?0xeab367:0xba7141);
   if(i%4===0)for(const d of [-1,1]){
     cyl(land,x,h+.064,.59+.188*d,.023,.024,.239,wood,1,8);
     oval(land,x,h+.183,.59+.188*d,.03,.04,.031,cream,0,8)
   }
 }
 for(const d of [-1,1])arc(land,[[-.17,.548,.59+.188*d],[.262,.599,.59+.188*d],[.694,.548,.59+.188*d]],.014,0x73472c,0,8);
 for(let i=0;i<6;i++){
   const p=i/6;
   oval(land,-.178-.611*p,.315-.045*p,.672-.727*p,.116,.027,.061,0xf5d69a,0,12).rotation.y=p+.29
 }
 // Sail mill with a timber gearbox and four canvas sails.
 const tower=group(land,'Tower',-.681,.233,-.244);
 tower.rotation.y=.311;
 cyl(tower,0,.573,0,.296,.434,1.126,wall,0,14);
 ring(tower,0,.166,0,.41,.036,0xb96137,1,18);
 for(const [r,h] of [[.373,.609],[.325,1.055]])ring(tower,0,h,0,r,.039,wood,0,17);
 cyl(tower,0,1.314,0,.023,.466,.495,red,0,15);
 ring(tower,0,1.078,0,.45,.027,0xa0382d,0,26);
 oval(tower,0,1.58,0,.063,.077,.064,0xffc859,1,12);
 for(let i=0;i<7;i++){
   const a=tau*i/7;
   const w=group(tower);w.rotation.y=a;
   box(w,0,.741,.35,.127,.215,.017,ink);
   box(w,0,.751,.362,.082,.164,.016,0x71c5ce,1);
   box(w,0,.793,.373,.114,.012,.009,cream);
   if(!i){
     box(w,0,.229,.408,.187,.342,.054,wood);
     oval(w,0,.403,.401,.096,.101,.052,wood,0,12);
     oval(w,.048,.195,.438,.018,.018,.021,sun,3,9)
   }
 }
 const mill=group(tower,'Mill',0,1.087,.579);
 stick(tower,[0,1.087,.121],[0,1.087,.59],.08,.062,wood,1);
 for(let i=0;i<4;i++) {
   const sail=group(mill);sail.rotation.z=i*PI/2;
   box(sail,0,.479,0,.041,.94,.042,wood);
   box(sail,.093,.608,0,.168,.676,.023,cream);
   box(sail,.096,.845,.013,.172,.069,.031,red);
   for(let j=0;j<5;j++)box(sail,.089,.309+.151*j,.017,.193,.016,.019,0xc49766)
 }
 oval(mill,0,0,.021,.109,.109,.084,0xc4592e,1,19);
 oval(mill,0,0,.084,.072,.072,.041,sun,3,14);

 const lanterns=group(root,'Lanterns'),flag=group(root,'SunFlag');
 const cabin=group(land,'House',.858,.451,.083);
 cabin.rotation.y=-.371;
 for(const d of [-1,1])for(const f of [-1,1])box(cabin,d*.212,-.112,f*.191,.056,.413,.061,wood);
 box(cabin,0,-.037,0,.842,.091,.651,wood);
 box(cabin,0,.212,0,.604,.461,.475,wall);
 box(cabin,0,.432,0,.391,.391,.471,wall).rotation.z=PI/4;
 for(const d of [-1,1]) {
   box(cabin,d*.186,.583,0,.568,.082,.663,teal,1).rotation.z=-d*.774;
   box(cabin,d*.191,.594,.335,.573,.039,.042,cream).rotation.z=-d*.774;
   box(cabin,d*.301,.214,.059,.018,.201,.151,ink);
   box(cabin,d*.312,.221,.06,.023,.149,.123,0xffc643,2);
   box(cabin,d*.143,.226,.245,.144,.194,.021,ink);
   box(cabin,d*.144,.226,.263,.114,.166,.021,0xffc94a,2)
 }
 box(cabin,.191,.712,-.147,.074,.267,.109,0xb56042);
 const circular=ring(cabin,0,.521,.255,.078,.017,wood,0,19);
 circular.rotation.x=0;
 oval(cabin,0,.521,.255,.074,.074,.017,0xffec99,2,17);
 stick(flag,[.949,1.19,-.041],[.949,1.675,-.041],.012,.012,wood,0);
 patch(flag,6,2,(u,v)=>[.949+.347*u,1.629-.202*(1.-u)*v-.12*u,-.032+.042*sin(u*6.)],0xff6046);
 for(let j=0;j<21;j++){
   const a=j*2.399,r=1.203+.166*sin(j);
   oval(lanterns,r*sin(a),.318+.137*sin(j*.77),r*cos(a)*.822,.032,.042,.034,0xffdf87,2,8)
 }
 for(let i=0;i<11;i++){
   const a=i*2.397;
   const x=i===0?.09:1.198*sin(a),z=i===0?-.806:.896*cos(a);
   if(z>.12&&x>-.59||abs(x)>.829&&x>0)continue;
   const r=i===0?.54:.171+.087*rnd(),h=i===0?1.051:.34+.287*rnd();
   stick(land,[x,.181,z],[x,h+.191,z],r*.194,r*.081,wood,0,8);
   const c=group(land,i===0?'TreeTop':'',x,h+.155,z);
   for(let j=0;j<6;j++){
     const u=tau*j/6;
     rock(c,r*.366*sin(u),r*.228*cos(j*2.14),r*.408*cos(u),r*.697,r*.672,r*.705,[0x469d5d,0x79b644,0x9bc947][j%3],0)
   }
 }
 // Small banks of vapor and three circling gulls at different elevations.
 const mist=group(root,'Mist');
 for(let i=0;i<4;i++){
   const a=i*1.697,x=1.62*sin(a),z=1.414*cos(a),y=[-.758,-.348,.412,-.881][i];
   const p=group(mist,'',x,y,z);
   p.rotation.y=a;
   for(let j=0;j<4;j++)oval(p,j*.193-.278,.063*sin(j*2.),.061*cos(j*2.),.221,.163+.034*sin(j*1.711),.173,0xe4f3f7,0,12);
 }
 const birds=group(root,'Gulls');
 for(let j=0;j<3;j++){
   const a=.373+j*.438,p=group(birds,'',1.51*sin(a),1.546+.18*sin(j*2.1),1.446*cos(a));
   p.rotation.y=a-.8;
   for(const side of [-1,1]){
     arc(p,[[0,0,0],[.099*side,.058,0],[.226*side,.011,-.056]],.014,0xfafbfa,0,8,5)
   }
   oval(p,0,0,.016,.033,.029,.074,0xfaf4de,0,10)
 }
 const moon=oval(lanterns,.544,1.86,-.407,.212,.211,.211,0xffefb2,2,18);
 const dusk=new T.HemisphereLight(0x94b8fa,0x866389,.537);scene.add(dusk);
 const warm=new T.PointLight(0xff9430,1.53,3.76,1.6);warm.position.set(.642,.831,.691);scene.add(warm);
 const lightsInit=scene.children.filter(c=>c.isLight&&c!==warm&&c!==dusk).map(l=>[l,l.intensity]);
 return {
   fps:24,tap(){s.night=!s.night},
   draw(t){
     const night=!!s.night;
     for(const [l,p] of lightsInit)l.intensity=night?p*.211:p;
     warm.intensity=night?2.241:.219;dusk.intensity=night?.75:.176;
     lanterns.visible=night;flag.visible=!night;
     scene.background.set(night?0x122441:0x408ba1);
     mill.rotation.z=-t*.856;mist.rotation.y=.056*t;
     birds.rotation.y=t*.28;
     land.getObjectByName('TreeTop').rotation.z=.064*sin(2.43*t);
     spray.forEach((p,i)=>{
       const u=(t*(.51+i%3*.14)+i*.371)%1;
       p.position.set(.33+.104*sin(2.381*i),.064-1.68*u,1.183+.214*u);
       p.scale.setScalar(.043+sin(PI*u)*.917)
     });
     orbit([0,.267,0],max(6.81,7.04/view.aspect),view.yaw+.31,.189+view.pitch,36)
   }
 }
};
