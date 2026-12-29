// Tidebud, Moonbun, Cinder, Button and Dew. The eyelids, legs, ornaments
// and appendages are separate articulated parts, also used by the native toy.
scenes[82]=scenes[117]=function(k){
 const {T,root,scene,state:s,view,volume,rnd,PI,tau,sin,cos,abs,sqrt,max,min,clamp,vec,rgb,group,mesh,oval,box,cyl,ring,stick,arc,patch,lights,backdrop,shade,orbit}=k;
 const species=s.species||0;
 const [sprout,bunny,kitten,owl,drake]=[0,1,2,3,4].map(i=>species===i);
 const skin=s.skin??[0,3,1,2,0][species];
 const tint=drake&&skin===0?0x70c7b5:[0x4ad0b8,0xff9141,0x789bfa,0xbd8cea][skin];
 const cheek=[0xfa9186,0xff7772,0xff9ead,0xff92a5][skin];
 const light=rgb(tint,0xffffff,.27),deep=rgb(tint,0x432544,.71);
 const ink=0x2c1b36,cream=0xfff0cf,pink=0xffb2ab,gold=0xffb638;
 
 lights(1.06,0xfffaff,0xffcfce);
 const sky=[0x74cbd4,0xf0a89c,0x9aa2e6,0xe5a8cf][skin];
 const uniforms={uT:{value:0},sky:{value:new T.Color(sky).convertLinearToSRGB()},aspect:{value:1}};
 backdrop(`
 uniform vec3 sky;
 void main(){
   vec2 p=vUv-.5;
   vec3 col=mix(vec3(1.,.87,.68),sky,smoothstep(.08,.98,vUv.y));
   col+=.17*exp(-3.*dot(p+vec2(.2,-.15),p+vec2(.2,-.15)));
   float curve=vUv.y-.23+.17*p.x*p.x;
   col=mix(mix(sky*.99,vec3(1.,.94,.8),.32),col,smoothstep(-.006,0.,curve));
   gl_FragColor=vec4(col,1.);
 }`,uniforms);
 function star(parent,x,y,z,size,c,tips=5){
   const sh=new T.Shape();
   for(let i=0;i<=tips*2;i++){
     const a=PI*i/tips,b=size*(i%2?.51:1);
     if(i===0)sh.moveTo(0,size);else sh.lineTo(sin(a)*b,cos(a)*b);
   }
   sh.closePath();
   return mesh(parent,new T.ExtrudeGeometry(sh,{depth:size*.26,bevelThickness:size*.14,bevelSize:size*.09,bevelSegments:2,steps:1}),c,1,x,y,z)
 }
 function flower(p,x,y,z,a,c){
   for(let i=0;i<5;i++)oval(p,x+.61*a*sin(tau*i/5),y+.61*a*cos(tau*i/5),z,a*.42,a*.42,a*.29,c,1,9);
   oval(p,x,y,z+a*.15,a*.4,a*.4,a*.29,gold,1,10)
 }
 const island=group(root,'Pedestal');
 shade(root,0,-.034,0,4.5,3.7,.45);
 cyl(island,0,.069,0,1.22,1.18,.12,deep,1,48);
 ring(island,0,.101,0,1.194,.032,0xffd98a,3,48);
 cyl(island,0,.155,0,1.16,1.2,.098,light,1,48);
 oval(island,0,.193,0,1.145,.076,1.145,0xfff2d7,0,36);
 shade(root,0,.273,.04,2.85,2.18,.48,0x5c3459);
 for(let i=0;i<17;i++){
   const a=1.37+i*.216;
   const rr=1.03+rnd()*.075,h=.075+rnd()*.18;
   const o=oval(island,sin(a)*rr,.237,cos(a)*rr,.11,h,.128,i%2?0x72c9a4:0x97da83,1,10);
   o.rotation.z=-.57*sin(a)
 }
 for(let side of [-1,1]) {
   flower(island,side*.993,.347,.42,.111,side>0?0xffb1c7:0xfff9e7);
   for(let j=0;j<3;j++)oval(island,side*(.75+.069*j),.212,.664-j*.12,.08,.041,.068,j%2?0xfab777:0xffc9da,0,9)
 }
 // Soft toy silhouette, with a cream-colored inset below the eyes.
 const pet=group(root,'Buddy',0,.254,0),body=group(pet,'Body',0,.961,0);
 const bodyScale=species===1?.855:species===4?.93:1;
 pet.scale.setScalar(bodyScale);
 const width=owl?.886:bunny?.81:.93, h=owl?.953:bunny?.881:.804;
 oval(body,0,0,0,width,h,.76,tint,1,36);
 oval(body,0,-.105,.248,width*.859,h*.79,.604,cream,0,32);
 if(owl){
   for(const d of [-1,1])oval(body,d*.299,.102,.45,.448,.434,.331,0xfff3db,0,22);
   for(let t=0;t<2;t++)for(let j=-1;j<=1;j++){
     const x=.174*j+.04*t, h=sqrt(1-(x/.761)**2-((.29+.125*t)/.752)**2)*.604+.26;
     arc(body,[[x-.044,-.408-.131*t,h+x*.036],[x,-.435-.131*t,h-.012],[x+.044,-.408-.131*t,h-x*.036]],.017,deep,0,7)
   }
 }
 const pupils=group(body,'Eyes'),closed=group(body,'Closed');
 const joy=group(body,'Joy'),mouth=group(body,'Mouth');
 const append=[],ears=[];
 for(let i of [-1,1]){
   const side=i<0?'L':'R',x=i*(owl?.333:.31),y=owl?.159:.085;
   const foot=group(pet,'Foot'+side,.42*i,.122,.183);
   const ft=oval(foot,0,0,0,.238,.137,.281,owl?gold:deep,1,16);
   ft.rotation.y=i*.22;
   const fin=group(body,'Arm'+side,i*width*.87,-.135,0);
   append.push({i,fin,foot});
   const arm=oval(fin,i*.144,-.096,.139,owl?.221:.203,owl?.365:.296,.216,owl?deep:tint,1,18);
   arm.rotation.z=i*(owl?.23:.47);
   if(owl)for(let q=0;q<2;q++)oval(fin,i*(.156+q*.074),-.225+.075*q,.32,.054,.125,.04,light,0,9);
   const ear=group(body,'Ear'+side,(bunny?.316:owl?.57:.55)*i,bunny?.66:.531,-.037);
   ears.push([i,ear]);
   if(bunny) {
     oval(ear,0,.456,0,.246,.63,.193,tint,1,24);
     oval(ear,0,.501,.071,.148,.49,.145,pink,0,20)
   }else if(kitten||owl) {
     const tip=oval(ear,0,.181,0,.297,.355,.234,tint,1,20);
     const geo=tip.geometry,px=geo.attributes.position;
     for(let j=0;j<px.count;j++){
       const k=.987-.52*px.getY(j);
       px.setXYZ(j,px.getX(j)*k,px.getY(j),px.getZ(j)*k)
     }
     geo.computeVertexNormals();
     oval(ear,0,.223,.121,.163,.207,.107,owl?deep:pink,0,16)
   }else if(drake){
     oval(ear,.046*i,.219,0,.142,.35,.153,0xffca72,1,16).rotation.z=-i*.23;
     oval(ear,.245*i,-.078,0,.246,.135,.154,deep,1,16).rotation.z=.44*i;
     const wing=group(body,'Wing'+side,.64*i,.03,-.29);
     for(let j=0;j<3;j++)oval(wing,(.3-j*.023)*i,.18-j*.15,-.08,.177,.412,.099,light,1,16).rotation.z=-i*(.58+j*.39)
   }
   if(kitten) {
     for(let j=0;j<2;j++)arc(body,[[.54*i,-.12-j*.05,.62],[.703*i,-.1-j*.11,.54],[.834*i,-.065-j*.18,.44]],.013,deep,0,8)
   }
   const rs=owl?.125:.081;
   const a0=width*.859,a1=h*.79;
   const shell=sqrt(1-(x/a0)**2-((y+.105)/a1)**2);
   const depth=owl?.778:.248+.604*shell;
   const iris=group(pupils,'',x,y,depth-.004);
   const normal=owl?vec(.08*i,.083,1):vec(.604*x/(a0*a0*shell),.604*(y+.105)/(a1*a1*shell),1);
   iris.quaternion.setFromUnitVectors(vec(0,0,1),normal.normalize());
   oval(iris,0,0,0,rs*1.061,rs*1.41,.042,ink,1,20);
   oval(iris,-rs*.249,rs*.48,.036,rs*.362,rs*.366,.009,0xfffdec,2,12);
   oval(iris,rs*.315,-rs*.434,.037,rs*.168,rs*.168,.008,0xddfcff,2,10);
   const eyelid=u=>[x+i*u,y-(u===0?.044:0),max(owl?.777:.69,.248+.604*sqrt(1-((x+i*u)/(width*.859))**2-((y+.105-(u===0?.044:0))/(h*.79))**2))+.005];
   arc(closed,[eyelid(-.096),eyelid(0),eyelid(.096)],.019,ink,0,14);
   const bx=width*.53;
   const bz=.248+.604*sqrt(1-(bx/(width*.859))**2);
   const blush=oval(body,bx*i,-.094,bz+.004,.135,.058,.018,cheek,0,20);
   blush.rotation.y=i*(bunny?.59:.541);blush.rotation.x=-.025;
   if(!owl)arc(mouth,[[0,-.061,.852],[i*.068,-.111,.851],[i*.137,-.069,.843]],.016,ink,0,10);
 }
 if(owl)oval(body,0,-.024,.828,.097,.097,.093,0xea9132,1,14);
 if(kitten||bunny)oval(body,0,-.043,.85,.052,.039,.025,kitten?0x733a4b:0xe28085,0,12);
 oval(joy,0,-.123,.845,.093,.088,.031,0x8b4045,0,15);
 oval(joy,0,-.154,.873,.059,.036,.011,0xfd8a80,0,12);
 if(drake)for(let i of [-1,1])oval(body,.073*i,-.008,.846,.028,.021,.012,deep,0,12);
 if(kitten)for(let i=-1;i<=1;i++)oval(body,i*.128,.592,.484,.052,.149,.035,deep,1,12).rotation.x=-.68;
 const tail=group(body,'Tail',.32,-.257,-.488);
 if(kitten){
   arc(tail,[[0,0,0],[.362,0,-.13],[.751,.082,-.23],[.919,.395,-.21],[.836,.587,-.2]],.128,tint,0,20,11);
   oval(tail,.842,.599,-.2,.136,.167,.139,cream,0,15)
 }else if(drake){
   arc(tail,[[0,0,0],[.329,-.16,-.26],[.673,-.131,-.302],[.862,.099,-.28]],.144,tint,1,18);
   star(tail,.878,.137,-.26,.151,0xffcc49)
 }else if(bunny)oval(tail,-.305,-.124,-.215,.25,.236,.227,cream,0,16);
 const tuft=group(body,'Tuft',0,h-.052,0);
 if(sprout){
   arc(tuft,[[0,0,0],[-.019,.167,0],[0,.284,0]],.039,0x43966c);
   for(const i of [-1,1])oval(tuft,.182*i,.347,0,.25,.108,.111,i>0?0x50b966:0x96db5b,1,20).rotation.z=i*.43
 }else if(drake){
   for(let i=0;i<4;i++)oval(body,0,h-.033*i*i,-i*.238,.131,.139,.142,gold,1,15)
 }
 const hat=s.hat||0;
 if(hat===1) {
   const scarf=ring(body,0,-.409,0,.771,.097,0xe34243,0,36);scarf.scale.set(1.088,1.052,1);
   oval(body,.371,-.604,.697,.105,.279,.055,0xf15c47,0,17).rotation.z=.37;
   oval(body,.265,-.398,.805,.137,.13,.068,0xf7714f,1,16)
 }
 if(hat===2)for(let i=-2;i<=2;i++)flower(body,.228*i,.668-.033*i*i,.498-.03*i*i,.143,i%2?0xffcdee:0xfffcef);
 if(hat===3)star(body,.465,.509,.529,.225,0xffbf29).rotation.z=-.31;
 if(hat===4) {
   const cap=group(body,'Captain',0,.737,.12);
   cap.rotation.x=.16;cap.rotation.z=-.105;
   cyl(cap,0,.065,0,.498,.437,.249,0x2e467a,1,28);
   oval(cap,0,.194,0,.51,.081,.503,0xfff7dd,0,24);
   ring(cap,0,.008,0,.461,.03,gold,3);
   oval(cap,0,-.071,.28,.477,.055,.418,0x253765,1,20);
   star(cap,0,.092,.49,.087,gold)
 }
 const fx=group(root,'Delight'),hearts=[];
 if(!volume) {
   for(let i=0;i<6;i++){
     const p=group(fx,'Wish'+i);
     star(p,0,0,0,.085+(.01*i),i%2?gold:0xff86aa,4);hearts.push(p)
   }
   for(const i of [-1,1])for(let j=0;j<3;j++){
     const b=group(root,'Air'+i+j,i*(1.31+(.11*j)),1.15+.52*j,-.68);
     star(b,0,0,0,j%2?.115:.063,0xffedbd,4)
   }
 }
 const berry=group(root,'Snack');
 oval(berry,0,0,0,.163,.161,.156,0xf2524c,1,18);
 oval(berry,.082,.169,.01,.094,.05,.05,0x51af65,1,14).rotation.z=.41;
 const sleep=group(root,'Dream');
 for(let j=0;j<2;j++){
   const x=.84+j*.137,y=1.79+j*.268,z=.32;
   for(const [a,b] of [[[0,0],[.16,0]],[[.16,0],[0,-.172]],[[0,-.172],[.16,-.172]]])
     stick(sleep,[x+a[0],y+a[1],z],[x+b[0],y+b[1],z],.024,.024,0xfff2d7,0,7)
 }
 let delight=-100,bite=-100;
 return {
   fps:25,
   sync(st,prev){
     if(st.event&&st.event!==prev.event){delight=view.time;if(st.eventKind===1)bite=delight}
   },
   tap(){if(!s.asleep)delight=view.time},
   draw(t) {
     uniforms.uT.value=t;
     const rest=!!s.asleep,el=t-delight,excited=!rest&&el<2.3;
     const tg=excited?1-el/2.3:0,hop=abs(sin(el*6.4))*tg;
     const stretch=sin(t*(rest?1.61:2.5));
     pet.position.y=.254+.295*hop;
     body.position.y=.951+.029*stretch-.11*(rest?1:0)+.02*hop;
     body.scale.y=(rest?.87:1)+.024*stretch;
     body.rotation.z=(rest?.118:sin(t*1.23)*.046)+tg*.18*sin(el*8.5);
     body.rotation.y=.14*sin(.95*t);
     for(const {i,fin,foot} of append){
       fin.rotation.z=i*(rest?-.58:.121+sin(t*2.3)*.113+tg*(1.1+.45*sin(el*9.)));
       foot.rotation.x=.28*hop
     }
     for(const [i,ear] of ears)ear.rotation.z=-i*((bunny?.265:.31)+sin(2.73*t+i*.48)*.07+hop*.25);
     const blink=rest||t%4.93<.157||t%4.93>4.89;
     pupils.visible=!blink;closed.visible=blink;
     mouth.visible=!excited;joy.visible=excited;
     tuft.rotation.z=sin(2.8*t)*.13;
     tail.rotation.z=sin(3*t)*.21;
     fx.visible=excited;sleep.visible=rest;
     for(let i=0;i<hearts.length;i++){
       const q=(el*.75+i*.162)%1,a=.89+i*2.4,r=1.02+.49*q;
       const p=hearts[i];p.position.set(r*sin(a),1.14+q*1.49,.44+.3*cos(a));p.rotation.z=q*2;p.scale.setScalar(max(.001,tg*1.2*sin(PI*q)))
     }
     const eat=t-bite;
     berry.visible=eat>=0&&eat<1.04&&!rest;
     if(berry.visible){
       const v=clamp(eat/.87);berry.position.set(.84*(1-v),.31+.71*v+.45*sin(v*PI),.92);
       berry.scale.setScalar(clamp((1.04-eat)*5));berry.rotation.z=4.*v
     }
     const wide=view.aspect>1.22;
     uniforms.aspect.value=view.aspect;
     orbit([0,bunny?1.36:1.287,0],(wide?5.11:4.95)/view.zoom,view.yaw+.115,.17+view.pitch*.78,36)
   }
 }
};
