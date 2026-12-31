// Night crossing. A chased enamel case, a moving ship in a small relief
// sea and a real pinned barrel. The card and the GLB use the same pivots.
scenes[123]=scenes[124]=function musicBox(k){
 const {root,group,view,state,box,oval,cyl,ring,turn,stick,patch,orbit,arc,sweep,
        PI,tau,sin,cos,rgb,abs,max,min,sqrt,pow,clamp,smoothJoin,etch,volume}=k;
 const {prepareGL,timber,screw,frame}=atelier(k);
 const gold=0xe0a24c,glint=0xffdc91,honey=0xb46b29,brass=0x804219;
 const ink=0x081829,night=0x122f46,blue=0x155266,sea=0x17888a,foam=0x92dccc;
 const walnut=0x62301e,edge=0x331c19,coral=0xc73e26,pearl=0xffedb9;
 const sides=[-1,1];
 const metal=(g,x,y,z,r,h,c=gold,n=32)=>{
   const m=cyl(g,x,y,z,r,r,h,c,3,n,min(.006,h*.16));m.rotation.z=PI/2;return m
 };
 function hoop(g,x,y,z,r,w,c,n=48){
   const m=ring(g,x,y,z,r,w,c,3,n);m.rotation.set(0,0,0);return m
 }
 // A continuous milled band. Each ring has matching vertices at tangency
 // points, so the radius stays circular as the bead steps in and out.
 function mould(g,w,d,r,profile,c,finish=3,wood=false){
   const N=volume?10:7,M=wood?30:g.userData.arch?34:4,I=4*(N+M),J=profile.length-1;
   const path=[];
   for(let j=0;j<4;j++){
     const a=j*PI/2,ox=(w/2-r)*(j<2?1:-1),oz=(d/2-r)*(j===0||j===3?1:-1);
     for(let i=0;i<N+M;i++){
       const b=a+min(i,N)/N*PI/2,t=max(0,i-N)/M;
       path.push([ox*(j%2?1-2*t:1),oz*(j%2?1:1-2*t),sin(b),cos(b)])
     }
   }
   path.push(path[0]);
   const m=patch(g,I,J,(u,v,i,j)=>{
     const [x,z,s,b]=path[i],[inset,h,gain=1]=profile[j];
     return [x+(r-inset)*s,h,z+(r-inset)*b-(g.userData.arch?arch(x+(r-inset)*s,z+(r-inset)*b):0),k.color(c).clone().multiplyScalar(gain)]
   },0xffffff,finish);
   smoothJoin(m,I,J);
   if(wood)etch(m,4,(u,v)=>timber(v*.114,u*8,.015,14,1.68));
   return m
 }
 function lip(g,w,d,r,y,h,c){
   const a=min(h*.37,.009);
   mould(g,w,d,r,[[a,y-h*.5,.58],[0,y-h*.5+a,1.15],[0,y+h*.5-a],[a,y+h*.5,1.23]],c)
 }
 // Four folded, two-tone facets per ray. Large compasses and the points
 // of starlight share this silhouette at several different scales.
 function star(g,x,y,z,r,n=4,c=glint,f=3,ratio=1,phase=0){
   return patch(g,n*2,1,(u,v,i)=>{
     const a=u*tau+phase,rad=v*r*(i%2?.23:i%4===2&&n===8?.59:1);
     return [x+sin(a)*rad,y+cos(a)*rad*ratio,z+(1-v)*r*.16,
       rgb(c,pearl,i%2?.035:.72)]
   },0xffffff,f)
 }
 function compass(g,x,y,z,r){
   const p=group(g,'',x,y,z);
   const rim=cyl(p,0,0,0,r,r,.065,brass,3,56,.009);rim.rotation.x=PI/2;
   cyl(p,0,0,.038,r*.916,r*.916,.028,night,1,56).rotation.x=PI/2;
   hoop(p,0,0,.048,r*.967,r*.065,gold,52);
   hoop(p,0,0,.054,r*.781,r*.022,glint,48);
   for(let i=0;i<24;i++){
     const a=i*tau/24;
     box(p,r*.855*sin(a),r*.855*cos(a),.054,r*.021,r*(i%3?.061:.091),.004,glint,3,0).rotation.z=-a
   }
   star(p,0,0,.059,r*.802,8,gold,3);
   hoop(p,0,0,.075,r*.218,r*.044,gold,24);
   oval(p,0,0,.077,r*.197,r*.197,r*.117,0x31a699,1,14);
   return p
 }
 // Ball feet hide below the stepped ogee moulding.
 for(const x of [-1.268,1.268])for(const z of [-.754,.754]){
   turn(root,x,0,z,[[0,.002],[.088,.002],[.108,.015],[.114,.032],[.099,.053],[.085,.061],
      [.092,.078],[.128,.099],[.143,.114],[.144,.143]],honey,3,24);
   ring(root,x,.039,z,.11,.009,gold,3,22);
   ring(root,x,.101,z,.129,.01,gold,3,24)
 }
 box(root,0,.377,0,2.962,.554,1.9,edge,5,.117);
 // The underside is visible when an ornament is placed above eye level.
 box(root,0,.104,0,2.979,.024,1.916,walnut,5,.011);
 box(root,0,.091,0,2.178,.013,1.293,edge,5,.006);
 for(const x of [-1.027,1.027])for(const z of [-.575,.575]){
   const fastener=screw(root,x,.084,z,.035,honey,edge,x+z);
   fastener.rotation.x=PI
 }
 mould(root,3.102,2.033,.207,[[.067,.094,.4],[.032,.097,.72],[.011,.111],
   [0,.133],[0,.157,1.44],[.013,.172],[.024,.186,.62],[.047,.213,.51],[.073,.241]],walnut,1,true);
 lip(root,3.104,2.035,.208,.15,.016,gold);
 lip(root,3.037,1.968,.176,.211,.029,gold);
 mould(root,3,1.931,.155,[[.052,.214,.37],[.01,.23,.69],[0,.254,.92],[0,.348,1.33],
   [0,.46,1.14],[0,.55,.86],[.013,.584,.57],[.043,.63,.47]],0x10374a,1);
 lip(root,3.01,1.941,.16,.263,.012,glint);
 lip(root,3.01,1.941,.16,.554,.012,glint);
 lip(root,3.054,1.985,.182,.608,.049,honey);
 box(root,0,.65,0,2.974,.104,1.912,walnut,1,.045);
 mould(root,3.126,2.057,.218,[[.051,.61,.45],[.02,.623,.82],[.002,.647,1.27],
    [0,.68,1.36],[.008,.707],[.025,.722,.8],[.046,.728,.64]],walnut,1,true);
 lip(root,3.13,2.061,.22,.667,.019,gold);
 box(root,0,.701,0,2.949,.056,1.886,ink,1,.026);
 lip(root,3.044,1.975,.177,.726,.019,gold);
 box(root,0,.726,0,2.917,.022,1.844,ink,1,.008);
 // A shaded soundboard anchors both mechanisms on the same plane.
 patch(root,48,26,(u,v)=>{
   const x=(u-.5)*2.92,z=(.5-v)*1.84;
   const d=clamp((Math.hypot(x+.72,z-.045)-.631)*11);
   const e=clamp(max(abs(z+.013)-.802,abs(x-.674)-.706)*17);
   return [x,.738,z,rgb(0x030f19,night,min(d,e))]
 },0xffffff,5);
 for(const x of [-1.28,-.17])for(const z of [-.62,.72])
   screw(root,x,.744,z,.031,honey,edge,x-3*z);
 const plaque=group(root,'',-.721,.744,.793);
 box(plaque,0,0,0,.588,.009,.101,honey,3,.004);
 box(plaque,0,.004,0,.55,.008,.079,night,1,.004);
 const mark=group(plaque,'',0,.011,0);mark.rotation.x=-PI/2;
 for(let i=-2;i<=2;i++)star(mark,i*.099,0,0,i===0?.036:.017,4,glint);
 // Fine gold wire is inlaid into the enamel on every side of the box.
 function fret(g,w,center){
   for(const side of sides){
     const end=w-.12;
     for(let j=0;j<3;j++){
       patch(g,36,1,(u,v)=>{
         const a=u*PI,x=center+(end-center)*u;
         return [side*x,.408+(.041+.062*sin(a)) * sin(2*a+2.095*j)+v*.008,.003+j*.001]
       },j===1?0x76b8a8:gold,3)
     }
     star(g,side*(w-.062),.408,.01,.054,4,glint,3,1.82);
     for(const j of [-1,1])box(g,side*(w-.062),.41+j*.115,.008,.023,.023,.009,gold,3,0).rotation.z=PI/4
   }
 }
 for(const s of sides){
   const fascia=group(root,'',0,0,s*.966);
   if(s<0)fascia.rotation.y=PI;
   fret(fascia,1.342,.143);
   if(s>0)compass(fascia,0,.407,.028,.185);
   else star(fascia,0,.411,.008,.142,8,glint);
   const flank=group(root,'',s*1.501,0,0);flank.rotation.y=s*PI/2;
   fret(flank,.803,.133);
   if(s<0)compass(flank,0,.416,.013,.155);
   // A curved rib protects each corner of the case.
   for(const t of sides){
     const corner=group(root,'',s*1.345,0,t*.81);
     corner.rotation.y=Math.atan2(s,t);
     patch(corner,14,8,(u,v)=>{
       const a=(u-.5)*1.46,r=.159+.003*cos(8*PI*u);
       return [sin(a)*r,.222+.376*v,cos(a)*r,rgb(brass,gold,.8+.18*cos(8*PI*u))]
     },0xffffff,3);
     for(const y of [.284,.522])oval(corner,0,y,.163,.023,.023,.012,glint,3,9)
   }
 }


 // A low arched crown is cut right through the lid, from the outside
 // marquetry to the sky inset. Hinge knuckles run on a common axle.
 function arch(x,z=-.785){return .156*pow(clamp(1-(x/1.53)**2),2)*clamp(.5-z/1.57)}
 const lid=group(root,'Lid',0,.742,-.93);lid.rotation.x=-.197;
 const rim=group(lid,'',0,.787,0);rim.rotation.x=PI/2;rim.userData.arch=true;
 const border=(d,depth,h,c)=>lip(rim,3.085-2*d,1.57-2*d,.231-d*.78,depth,h,c);
 mould(rim,3.085,1.57,.231,[[.058,-.116,.62],[.019,-.103,.93],[.003,-.082,1.44],[0,-.028],
   [.002,.051,1.29],[.013,.089],[.037,.111,.76],[.086,.126,1.42],[.131,.107,.42],[.156,.085,.62]],walnut,1,true);
 border(-.006,-.046,.017,gold);border(.011,.093,.022,gold);
 border(.086,.123,.014,glint);border(.135,.102,.031,gold);
 // A thin horizontal flange seals the space between the raised mouldings
 // and their panels, including the quarter-circle corner cutouts.
 function flange(d,depth,end,c){
   mould(rim,3.085-2*d,1.57-2*d,.231-d*.78,
     [[0,depth,.98],[end,depth-.004,.76],[end,depth-.033,.46]],c,3)
 }
 flange(.14,.113,.052,honey);
 const art=group(lid,'',0,.787,.091);
 function panel(g,w,h,r,fn,c,f,back=false){
   const m=patch(g,76,34,(u,v)=>{
     const x=(2*u-1)*w;
     const dy=r-sqrt(max(0,r*r-max(0,abs(x)-w+r)**2));
     const p=(2*v-1)*(h-dy),y=p+arch(x,-p);
     return [x,y,0,fn(x,y,u,v)]
   },c,f,back);
   return m
 }
 const back=group(lid,'',0,.787,-.113);back.rotation.y=PI;
 const veneer=panel(back,1.505,.75,.194,(x,y,u,v)=>rgb(edge,0x80412c,.34+.46*sin(v*PI)),0xffffff,1);
 etch(veneer,5,(u,v)=>timber(v*.723,u*2.55,.37,4,1.28));
 border(.049,-.117,.014,gold);
 border(.117,-.118,.008,honey);
 for(const s of sides){
   for(const j of [-1,1]){
     const x=s*1.227,y=j*.498;
     star(back,x,y,.008,.073,4,gold,3,1.48);
     arc(back,[[x-s*.284,y+j*.082,.01],[x-s*.151,y+j*.06,.01],[x-s*.113,y-j*.096,.01],
       [x+s*.065,y-j*.103,.01],[x+s*.073,y-j*.258,.01]],.008,gold,3,18)
   }
   const x=1.01*s;
   for(let j=-2;j<=2;j++)metal(root,x+j*.105,.763,-.83,.057,.103,j%2?gold:honey,16);
   for(const j of [-1,1]){
     box(lid,x+j*.14,.132,.115,.084,.217,.016,honey,3,.007);
     screw(lid,x+j*.14,.195,.128,.022,glint,brass,j).rotation.x=PI/2
   }
 }
 compass(back,0,.079,.024,.309);
 hoop(back,0,.079,.008,.405,.008,gold,60);
 for(let j=0;j<24;j++){
   const a=j*PI/12,r=j%3?.447:.501;
   stick(back,[.361*sin(a),.079+.361*cos(a),.009],[r*sin(a),.079+r*cos(a),.009],.005,.002,glint,3,6)
 }
 for(const s of sides)for(const t of sides)
   arc(back,[[s*.493,.079,.01],[s*.658,.079+t*.073,.01],[s*.823,.079+t*.044,.01],
     [s*1.13,.079,.01]],.006,gold,3,18);
 // Enamel sky. The cool halo and several relief layers are actual model
 // surfaces, so the edge of each wave has parallax in the spatial window.
 const mx=.437,my=.338;
 const sky=panel(art,1.397,.638,.125,(x,y)=>{
   const glow=Math.exp(-3.2*Math.hypot(x-mx,y-my));
   return rgb(0x071429,0x1e6585,clamp(.46-.71*y)).lerp(k.color(0x60c4bf),glow*.69)
 },0xffffff,5);
 etch(sky,4,(u,v)=>.984+.024*sin(175*u+317*v)*cos(111*u-851*v));
 const moon=group(art,'',mx,my,.029);moon.rotation.z=.52;
 for(const r of [.322,.348])hoop(moon,0,0,-.013,r,.0036,gold,60);
 // The terminator is bowed off centre, leaving two delicate tips.
 patch(moon,60,9,(u,v)=>{
   const radius=.277,hollow=.243,dx=.115;
   const end=(radius**2-hollow**2+dx**2)/(2*dx);
   const a=PI+(2*u-1)*(PI-Math.acos(end/radius));
   const b=PI+(2*u-1)*(PI-Math.acos((end-dx)/hollow));
   return [(1-v)*radius*cos(a)+v*(dx+hollow*cos(b)),(1-v)*radius*sin(a)+v*hollow*sin(b),
     .015+.018*sin(v*PI)*sin(u*PI),rgb(0xf8ad43,0xfff3bd,.28+.72*v)]
 },0xffffff,2);
 star(moon,.092,.016,.037,.083,4,pearl,2,1.48);
 star(moon,.199,-.087,.034,.034,4,glint,2,1.23);
 for(let i=0;i<16;i++){
   const a=tau*i/16;
   if(i%4)oval(moon,.322*sin(a),.322*cos(a),-.006,.009,.009,.008,glint,2,7)
   else star(moon,.322*sin(a),.322*cos(a),.005,.029,4,glint)
 }
 // Local deterministic star positions match the card and the volume.
 let seed=47;
 const rand=()=>((seed=(Math.imul(seed,1664525)+1013904223)>>>0)/4294967296);
 for(let i=0;i<125;i++){
   const x=rand()*2.67-1.335,y=rand()*.882-.321+arch(x);
   if(Math.hypot(x-mx,y-my)<.409||abs(x)>1.28&&y>.52)continue;
   const r=i%17===0?.048:i%7===0?.022:.005+rand()*.007;
   star(art,x,y,.012,r,4,i%3?glint:foam,2,1.39)
 }
 const chart=[[-1.265,.328],[-1.099,.443],[-.914,.401],[-.737,.524],[-.526,.445],[-.345,.539],[-.155,.434],[-.322,.274],[-.526,.445]];
 for(let i=0;i<chart.length;i++){
   const [x,y]=chart[i];
   if(i>0)stick(art,[...chart[i-1],.021],[x,y,.021],.003,.003,0xe7c083,2,5);
   if(i%3===0)star(art,x,y,.027,.037,4,pearl,2,1.37);
   else oval(art,x,y,.029,.019,.019,.01,glint,2,9)
 }
 function cloud(x,y,width,flip){
   const g=group(art,'',x,y,.073);
   const line=([a,b])=>[a*width*flip,b*width,0];
   const pts=[[-.57,0],[-.28,.016],[-.163,.106],[-.037,.092],[.086,.218],[.219,.195],[.231,.091],[.174,.076],[.155,.128]];
   arc(g,pts.map(line),.008,glint,3,34);
   arc(g,[[.022,.044],[.137,.01],[.339,.054],[.518,.043]].map(line),.008,gold,3,15);
   arc(g,[[-.193,-.03],[.066,-.043],[.394,-.018]].map(line),.005,gold,3,14)
 }
 cloud(1.012,.263,.494,1);cloud(-.195,.14,.5,-1);cloud(-1.044,.084,.491,-1);
 // Scalloped ocean and gilded crests on the lid.
 for(let j=0;j<5;j++){
   const col=[0x18456c,0x1d6a81,0x147e8b,0x115270,0x073254][j];
   const ridge=x=>.007-.089*j+.073*sin(5.86*x+j*.86)+.061*sin(4*x-1.82*j)+.027*cos(10*x+j);
   const z=.036+.017*j;
   patch(art,78,6,(u,v)=>{
     const x=(2*u-1)*1.365;
     const low=-.578+.061*clamp((abs(x)-1.245)/.12)**2;
     const y=low+(ridge(x)-low)*v;
     return [x,y,z+.007*sin(v*PI),rgb(ink,col,.23+.77*v)]
   },0xffffff,1);
   for(let m=0;m<2;m++)patch(art,78,1,(u,v)=>{
     const x=(2*u-1)*1.366;
     return [x,ridge(x)-m*.031+v*(m?.005:.012),z+.006,m===1?foam:j%2?glint:0x66dbcc]
   },0xffffff,3)
 }

 // Rolled brass cylinder. Pins are attached to local radii rather than
 // painted on the surface, so editing a note changes both visible models.
 const drum=group(root,'Drum',.65,1.112,.042),pins=[],teeth=[];
 const bronze=0xcd813a,steel=0xb3c6cd,gunmetal=0x304559;
 box(root,.674,.757,-.013,1.42,.046,1.641,brass,3,.022);
 box(root,.674,.782,-.012,1.39,.031,1.614,0x0a222e,1,.014);
 box(root,.656,.799,.242,1.31,.012,1.053,gunmetal,3,.006);
 for(const x of [.038,1.307])for(const z of [-.753,.715])
   screw(root,x,.799,z,.034,glint,edge,x-z);
 // Lathed cheeks are separated from the moving cylinder by an annular
 // black reveal. The sapphire bearing is set in the outer cheek.
 for(const s of sides){
   const x=.65+.533*s;
   const bracket=group(root,'',x,1.112,.042);
   box(bracket,0,-.265,0,.133,.082,.505,gold,3,.023);
   box(bracket,0,-.158,0,.086,.219,.328,brass,3,.033);
   metal(bracket,0,0,0,.158,.087,honey,32);
   metal(bracket,s*.041,0,0,.116,.028,gold,32);
   for(const t of sides){
     stick(bracket,[s*.036,-.221,t*.173],[s*.036,-.052,t*.107],.028,.017,gold,3,10);
     screw(bracket,0,-.226,t*.199,.025,glint,edge,t+.8)
   }
   metal(drum,s*.483,0,0,.259,.046,gold);
   metal(drum,s*.454,0,0,.25,.016,brass);
   metal(drum,s*.442,0,0,.25,.013,glint);
   metal(drum,s*.554,0,0,.057,.158,brass,20);
   metal(drum,s*.63,0,0,.083,.04,gold,20);
   metal(drum,s*.654,0,0,.061,.015,brass,22);
   oval(drum,s*.658,0,0,.018,.047,.047,sea,1,14)
 }
 const barrel=patch(drum,58,32,(u,v)=>{
   const a=tau*u,x=(v-.5)*.906,t=clamp(12*min(v,1-v));
   return [x,.244*cos(a),.244*sin(a),rgb(0x6e341c,bronze,.53+t*(.39+.055*cos(16*a)))]
 },0xffffff,3);
 smoothJoin(barrel,58,32);
 etch(barrel,5,(u,v)=>.99+.04*cos(v*452)+.017*sin(v*326+6.28*u));
 for(let i=0;i<7;i++){
   const x=(i-3)*.115;
   const m=ring(drum,x,0,0,.243,.0045,glint,3,36);m.rotation.set(0,PI/2,0)
 }
 for(let i=0;i<16;i++){
   const a=-i*PI/8;
   const pin=group(drum,'Pin'+i,0,.259*cos(a),.259*sin(a));
   pin.rotation.x=a;
   cyl(pin,0,-.004,0,.012,.021,.038,glint,3,10);
   cyl(pin,0,-.014,0,.024,.025,.008,honey,3,12);
   pins.push(pin)
 }

 // The eight reeds share a clamping block but spring independently.
 for(let i=0;i<8;i++){
   const x=.2475+i*.115;
   const tooth=group(root,'Tine'+i,x,.923,.701);
   const shoulder=.14+.016*i;
   box(tooth,0,.014,-.2,.085,.026,.416,steel,3,.006).rotation.x=.063;
   box(tooth,0,.029,-.416,.052,.021,.061,glint,3,.004);
   box(tooth,0,-.01,-shoulder*.5,.08,.037,shoulder,gunmetal,3,.006);
   teeth.push(tooth)
 }
 box(root,.65,.877,.701,1.105,.146,.129,brass,3,.023);
 box(root,.65,.946,.701,1.16,.06,.145,gold,3,.018);
 box(root,.65,.977,.701,.927,.008,.079,gunmetal,3,.004);
 for(const x of [.135,.65,1.165])screw(root,x,.985,.701,.039,glint,edge,1.1+3*x);
 for(let i=0;i<8;i++)
   box(root,.2475+i*.115,.983,.701,.019,.006,.037,glint,3,0);

 // Cut a continuous toothed rim, with open space between the spokes.
 // The gear plane is YZ. Polished end faces catch the moving highlights.
 function wheel(g,r,count,w,spokes){
   const R=r+.0088,groove=r-.0116,inner=r*.729;
   const ringPoints=[[inner,-w],[inner+.008,-w],[groove,-w],[0,-w*.79],[0,w*.79],
      [groove,w],[inner+.008,w],[inner,w*.9],[inner,-w]];
   const m=patch(g,count*6,ringPoints.length-1,(u,v,i,j)=>{
     const phase=i%6,tip=phase===2||phase===3;
     const a=(Math.floor(i/6)+[0,.17,.285,.601,.72,.913][phase])*tau/count;
     const [rad,x]=ringPoints[j],size=rad||(tip?R:groove);
     return [x,size*cos(a),size*sin(a),rgb(honey,glint,j===3||j===4?.47:.84)]
   },0xffffff,3,true);
   smoothJoin(m,count*6,ringPoints.length-1);
   for(let i=0;i<spokes;i++){
     const a=i*tau/spokes;
     box(g,0,r*.437*cos(a),r*.437*sin(a),w*1.47,r*.637,r*.145,gold,3,.005,1).rotation.x=a
   }
   const rim=ring(g,0,0,0,r*.741,w*.99,honey,3,36);rim.rotation.set(0,PI/2,0);
   metal(g,0,0,0,.312*r,w*2.18,gold,20);
   metal(g,0,0,0,.173*r,w*2.65,brass,16)
 }
 const drive=group(drum,'',.607,0,0);wheel(drive,.23,24,.02,6);
 const pinion=group(root,'GearPinion',1.257,.996,-.303);
 wheel(pinion,.134,14,.02,5);
 metal(root,1.16,.996,-.303,.047,.21,honey,16);
 box(root,1.101,.885,-.303,.102,.226,.134,gold,3,.022);
 const shaft=group(root,'',.615,.842,-.492);shaft.rotation.z=PI/2;
 const crown=group(shaft,'GearCrown');
 wheel(crown,.263,24,.024,6);
 const smallShaft=group(root,'',1.031,.842,-.492);
 // A small mating wheel in the same plane, offset by the pitch diameters.
 smallShaft.rotation.z=PI/2;
 const small=group(smallShaft,'GearSmall');
 wheel(small,.153,14,.024,5);
 for(const x of [.615,1.031]){
   cyl(root,x,.836,-.492,.045,.056,.086,brass,3,18);
   screw(root,x,.881,-.492,.039,glint,edge,2.36)
 }

 // Bow key: two tapered lobes meet on a turned stem. The recesses go
 // all the way through, including the narrow slot below the finial.
 const key=group(root,'Winder',1.484,.423,0);
 metal(root,1.51,.423,0,.148,.069,brass,36);
 metal(root,1.547,.423,0,.12,.037,gold,32);
 metal(root,1.568,.423,0,.082,.024,ink,28);
 metal(key,.214,0,0,.046,.367,honey,20);
 metal(key,.231,0,0,.054,.246,gold,24);
 for(const x of [.139,.173,.306,.352])metal(key,x,0,0,.067,.024,glint,24);
 for(const s of sides){
   const points=[[.34,0,0],[.348,.123*s,0],[.429,.219*s,0],[.531,.205*s,0],[.581,.124*s,0],[.552,.038*s,0],[.499,0,0]];
   sweep(key,points,t=>.031+.01*cos(t*tau),gold,3,32,12);
   const ridge=points.map(([x,y])=>[x,y,.026]);arc(key,ridge,.005,glint,3,23,6)
 }
 metal(key,.45,0,0,.042,.219,gold,20);
 oval(key,.579,0,0,.048,.049,.049,honey,3,12);
 oval(key,.608,0,0,.026,.036,.036,sea,1,12);
 const score=[0,2,4,7,4,7,4,2,0,2,4,2,1,0,7,0];
 function tune(){
   pins.forEach((p,i)=>{const n=(state.notes||score)[i];p.visible=n>=0;p.position.x=(max(0,n)-3.5)*.115})
 }
 tune();

 // The rotating sea sits below a fixed compass scale. Spiral crests have
 // separate troughs, jade shoulders and broken foam caps, even from above.
 const bowl=group(root,'',-.72,.738,.045);
 turn(bowl,0,0,0,[[.573,0],[.625,.005],[.65,.023],[.65,.061],[.64,.083],[.573,.084],
   [.561,.077],[.551,.036],[0,.034]],honey,3,72);
 cyl(bowl,0,.085,0,.635,.635,.014,blue,1,72);
 for(const r of [.638,.567])ring(bowl,0,.092,0,r,.009,glint,3,64);
 for(let i=0;i<48;i++){
   const t=tau*i/48;
   box(bowl,.604*sin(t),.094,.604*cos(t),i%6?.008:.024,.005,i%3?.022:.046,glint,3,0).rotation.y=t
 }
 const deck=group(root,'Turntable',-.72,.827,.045);
 cyl(deck,0,.016,0,.551,.549,.04,blue,1,64);
 ring(deck,0,.04,0,.549,.006,glint,3,72);
 const tide=patch(deck,88,16,(u,v)=>{
   const a=u*tau,r=.549*(1-v);
   const f=.5+.23*cos(7*a-5*v)+.19*sin(5*a+8*v)+.08*cos(a*12-15*v);
   const y=.04+.049*v+.102*f*sin(v*PI);
   return [r*sin(a),y,r*cos(a),rgb(0x094768,0x27bdb6,clamp(f*1.04))]
 },0xffffff,1);
 smoothJoin(tide,88,16,true,true);
 for(let j=0;j<15;j++){
   const inner=j>=9;
   const start=inner?(j-9)*tau/6+.22:j*tau/9;
   function surf(u,v){
     const a=start+u*(inner?.903:.654)+.19*v+.135*v**3;
     const r=(inner?.229:.409)+.111*(1-v)+.03*sin(5*u)-.022*sin(v*PI);
     const f=pow(max(0,sin(PI*u)),1.52);
     const y=.047+v*.048+.027*sin(v*PI)*f+f*v*(.061+.021*cos(16*start));
     return [sin(a)*r,y,cos(a)*r]
   }
   patch(deck,16,7,(u,v)=>[...surf(u,v),rgb(0x085879,0x57d7c0,v*v)],0xffffff,1);
   sweep(deck,Array.from({length:9},(_,i)=>surf(i/8,1)),u=>.001+.012*sin(PI*u),0xc2fcdf,1,13,7)
 }
 const boat=group(deck,'Sailboat',0,.083,0);
 // A deep keel swept to a high bow and a stepped transom. The two sides
 // share the centreline but have independent gunwales and porthole rims.
 const planks=[[-.343,.305,.01,.01,.024],[-.403,.361,.009,.029,.061],
   [-.424,.404,.074,.092,.109],[-.45,.451,.093,.137,.155],
   [-.47,.482,.114,.161,.205],[-.47,.487,.127,.17,.231]];
 function hull(u,j,side){
   const [stern,bow,beam,belly,y]=planks[j];
   return [stern+(bow-stern)*u,y+(.081*(1-u)**4+.039*u**5)*(j/5),
     side*(beam*pow(1-u,1.5)+belly*pow(max(0,sin(PI*u)),.81))]
 }
 for(const s of sides){
   const rows=[ink,edge,0x733c26,0x94361c,0xb83318,night];
   patch(boat,34,5,(u,v,i,j)=>[...hull(u,j,s),rows[j]],0xffffff,1,s<0);
   for(const j of [3,5]){
     const points=Array.from({length:14},(_,i)=>hull(i/13,j,s));
     arc(boat,points,j===5?.012:.009,j===5?glint:gold,3,33,7)
   }
   for(let i=0;i<6;i++){
     const u=.119+i*.126,[x,y,z]=hull(u,4,s);
     const win=group(boat,'',x,y-.016,z);
     win.rotation.y=Math.atan2(-s*(hull(u+.005,4,1)[2]-hull(u-.005,4,1)[2]),.01);
     hoop(win,0,0,0,.021,.005,gold,14);
     oval(win,0,0,0,.018,.018,.009,0xffca74,2,10)
   }
   // Raised stern rails.
   const rail=[];
   for(let i=0;i<6;i++){
     const [x,y,z]=hull(i*.052,5,s);
     stick(boat,[x,y,z],[x,y+.056,z],.006,.006,glint,3,7);
     rail.push([x,y+.056,z])
   }
   arc(boat,rail,.006,gold,3,16,7)
 }
 patch(boat,32,5,(u,v)=>{
   const [x,y,z]=hull(u,5,1);return [x,y,(1-2*v)*z,rgb(walnut,honey,v*.84)]
 },0xffffff,5);
 patch(boat,2,5,(u,v,i,j)=>{const [x,y,z]=hull(0,j,1);return [x,y,(2*u-1)*z]},walnut,5);
 for(let i=-1;i<=1;i++)
   box(boat,-.463,.246,.064*i,.017,.054,.039,0xffd894,2,.004).rotation.z=.21;
 stick(boat,[.31,.201,0],[.62,.359,0],.014,.009,gold,3,10);
 stick(boat,[.43,.125,0],[.604,.348,0],.005,.003,glint,3,6);

 // Raised quarterdeck, deck seams and a low companionway.
 box(boat,-.362,.276,0,.166,.058,.246,walnut,5,.012);
 box(boat,-.355,.305,0,.174,.012,.252,honey,3,.004);
 for(let i=-2;i<=2;i++){
   const z=i*.046;
   stick(boat,[-.336,.247,z],[.331,.239,z],.003,.002,brass,5,6)
 }
 box(boat,.047,.247,0,.118,.062,.169,walnut,5,.009);
 box(boat,.047,.277,0,.135,.011,.174,gold,3,.004);
 for(let i=0;i<4;i++)box(boat,.008+.026*i,.283,0,.014,.005,.128,edge,5,0);
 // The cloth is cambered between spars. Seams, reef bands and the
 // compass device follow the fabric instead of sitting on a flat plane.
 function sail(x,bottom,top,width,angle,symbol=false){
   const cloth=group(boat,'',x,0,0);cloth.rotation.y=angle;
   const w=width*.5;
   function panelPoint(u,v){
     const a=2*u-1;
     const bulge=sin(v*PI);
     const b=w*(1.08-.184*v+.065*bulge);
     return [a*b+.038*bulge,bottom+(top-bottom)*v+.058*(1-v)*(1-a*a),
       .026+.077*bulge*(1-.43*a*a)+.023*(1-a*a)*(1-v)]
   }
   const m=patch(cloth,26,16,(u,v)=>{
     const light=.43+.39*sin(PI*v)+.15*sin(u*PI)+.046*cos(u*tau*6);
     return [...panelPoint(u,v),rgb(0xdba75d,0xfff7db,light)]
   },0xffffff,5);
   etch(m,3,(u,v)=>.983+.021*cos(u*tau*39)+.024*sin(v*tau*23));
   stick(cloth,[-w*1.18,top,0],[w*1.18,top,0],.012,.012,brass,3,10);
   for(const s of sides)oval(cloth,w*1.18*s,top,0,.017,.017,.017,gold,3,9);
   function inkOnSail(u,v,d=.003){
     const [a,b,c]=panelPoint(u,v);
     return [a,b,c+d]
   }
   for(const q of [.036,.949])
     patch(cloth,22,1,(u,v)=>inkOnSail(u,q+.021*v),honey,3);
   for(let i=0;i<=6;i++)patch(cloth,1,14,(u,v)=>inkOnSail(i/6+(u-.5)*.007,v,.002),0xdea361,5);
   if(symbol){
     patch(cloth,16,5,(u,v,i)=>{
       const t=u*tau,r=v*(i%2?.054:i%4===2?.133:.213);
       return inkOnSail(.5+sin(t)*r,.536+.94*cos(t)*r,.006)
     },0xbc4425,5);
     patch(cloth,38,1,(u,v)=>{
       const t=u*tau,r=.147+.012*v;
       return inkOnSail(.5+sin(t)*r,.536+.94*cos(t)*r,.006)
     },gold,3)
   }
 }
 for(const [x,h,w] of [[-.139,1.111,.449],[.198,.887,.284]]){
   stick(boat,[x,.205,0],[x,h,0],.017,.009,brass,3,12);
   oval(boat,x,h,0,.022,.022,.022,gold,3,11);
   for(const y of [h-.102,h-.328]){
     cyl(boat,x,y,0,.02,.026,.035,gold,3,12);
     cyl(boat,x,y+.017,0,.029,.029,.007,glint,3,12)
   }
   for(const s of sides){
     const a=[x-.14,.245,.15*s],b=[x,h-.084,0];
     stick(boat,a,b,.004,.003,brass,3,6);
     stick(boat,[x+.088,.25,.137*s],b,.004,.003,honey,3,6)
   }
   patch(boat,20,4,(u,v)=>{
     const l=w*.565;
     return [x-u*l,h-.014-.082*(1-v)*(1-u*.54)+.017*sin(u*6)-.017*u,
       .049*sin(6.55*u),rgb(0xb01c16,0xff7041,.32+.24*cos(5.8*u)+.36*v)]
   },0xffffff,1);
 }
 sail(-.146,.334,.708,.446,.41,true);
 sail(-.139,.746,.957,.327,.41);
 sail(.223,.304,.586,.273,.34);
 sail(.207,.621,.767,.203,.34);
 // The jib, stays and a forked aft sail fill the space between masts.
 stick(boat,[.198,.82,0],[.608,.345,0],.004,.003,honey,3,6);
 stick(boat,[-.139,1.033,0],[.198,.797,0],.004,.003,brass,3,6);
 stick(boat,[-.447,.298,0],[-.139,1.02,0],.003,.003,brass,3,6);
 patch(boat,12,14,(u,v)=>[.321+.25*u*(1-v)-.115*v,.314+.472*v+.039*u*(1-v),
    -.02+.069*sin(PI*u)*(1-v),rgb(0xe59e54,pearl,.57+.4*sin(v*PI))],0xffffff,5);
 patch(boat,12,12,(u,v)=>[-.479+.168*u*(1-v)+.318*v,.347+.532*v+.021*u*(1-v),
    -.049-.079*sin(PI*u)*(1-v),rgb(0x992919,0xf06835,.42+.34*sin(v*PI))],0xffffff,1);

 const outline=[];
 for(const s of sides){
   for(const t of sides){
     outline.push([1.47*s,.108,.967*t],[1.512*s,.721,.974*t],[1.373*s,.002,.848*t]);
     outline.push([1.986,.423+.253*s,t*.245])
   }
   outline.push([1.55*s,.82,-1.039],[1.52*s,2.157,-1.326],[1.332*s,2.315,-1.297],
     [1.37*s,2.285,-1.119],[.67*s,2.406,-1.121],[.64*s,2.4,-1.36],
     [-.72+s*.51,1.476,.427],[-.72+s*.41,2.058,.333])
 }
 outline.push([2.117,.423,0],[0,2.44,-1.37],[0,2.433,-1.147]);
 let beat=state.beat||0;
 return {prepareGL,softShadow:{target:[0,1,0],span:2.41},fps:28,
   sync(s){tune();beat=s.beat||0},
   draw(t,dt){
     if(state.playing)beat+=dt*1000/(state.step||320);
     const a=beat*tau/16;
     drum.rotation.x=a+2.19;
     pinion.rotation.x=-a*12/7-.09553;
     crown.rotation.x=-a*.5;small.rotation.x=a*6/7-.17324;
     deck.rotation.y=.26+a*.5;
     boat.rotation.z=.049*sin(a*3);boat.position.y=.083+.013*sin(a*2);
     key.rotation.x=a*2;
     const hit=beat%1;
     teeth.forEach((m,i)=>m.rotation.x=state.playing&&(state.notes||score)[Math.floor(beat)%16]===i?-.109*cos(15*hit)*Math.exp(-7*hit):0);
     frame(outline,.372+view.yaw,.319+view.pitch,.91)
   }}
};
scenes[123].engraved=true;
