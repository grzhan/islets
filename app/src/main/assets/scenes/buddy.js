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
 // The figurine and its scene share a warm satin finish. Each accent sits
 // on the body surface or on its own molded joint, even at a grazing angle.
 const {turn,sweep,smoothJoin,pow}=k,hat=s.hat||0;
 const fade=(lo,hi,x)=>{const q=clamp((x-lo)/(hi-lo));return q*q*(3-2*q)};
 const shadeSkin=[0x008e89,0xe05421,0x464fbb,0x824cbb][skin];
 const stripe=[0x167979,0xc5571b,0x384b98,0x773f99][skin];
 // Each of the five little worlds fits the same footprint. The convex
 // cushion, engraved side wall and bezel belong to the single fixed joint.
 const island=group(root,'Pedestal');
 const padScale=[1,.89,1,.956,.91][species];
 const midnight=0x2e3269,honey=0xfbbe54,champagne=0xffe4a1;
 const baseInk=[0x126558,0x77449b,0xb24921,0x22264a,0x195453][species];
 const glaze=[0x3ea285,0xbf86ca,0xfba039,0x51467d,0x349394][species];
 const linen=[0xffebad,0xffeeea,0xffecb2,0x41417d,0xa9ead6][species];
 const center=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const shape=(u,n=.68)=>pow(max(0,sin(u*PI)),n);
 const topY=v=>.264-.051*v*v-.018*pow(v,12);
 const topAt=(x,z)=>topY(min(1,Math.hypot(x,z)/1.144));
 const deck=(x,z,raise=0)=>group(island,'',x,topAt(x,z)+raise,z);
 shade(root,0,-.02,0,4.32,3.8,.42);
 turn(island,0,0,0,[[0,0],[.894,0],[1.057,.009],[1.099,.022],[1.115,.041],[1.111,.061],[1.144,.069],
   [1.175,.093],[1.182,.122],[1.177,.147],[1.151,.167],[1.08,.191],[0,.191]],baseInk,1,111);
 ring(island,0,.044,0,1.104,.014,honey,3,103);
 ring(island,0,.081,0,1.156,.011,champagne,3,108);
 const lip=patch(island,160,11,(u,v)=>{
   const a=u*tau,b=v*PI,groove=.5+.5*cos(a*(kitten?30:24));
   const wave=.006*(.5+.5*sin(a*10))+.003*groove;
   const c=rgb(glaze,linen,.173+.617*v+.093*groove);
   return [...center(a,1.128+.067*sin(b)+.009*groove,.16-.058*cos(b)+wave),c]
 },0xffffff,1);
 smoothJoin(lip,160,11);
 ring(island,0,.157,0,1.198,.012,honey,3,111);
 ring(island,0,.201,0,1.171,.01,champagne,3,106);
 ring(island,0,.213,0,1.132,.012,kitten?0xffffc5:glaze,1,108);
 // Pigment dips below the feet. The moving panel adds another contact
 // term from the GPU depth pass which fades when the animal leaps.
 const cushion=patch(island,144,42,(u,v)=>{
   const a=tau*u,r=1.144*v,x=r*sin(a),z=r*cos(a),b=v*v;
   const toes=(abs(x)/padScale-.388)**2+(.811*z/padScale-.142)**2;
   const under=volume?.651:.219;
   const dark=under*Math.exp(-14*toes)+.079*(1-b);
   const dye=.5+.5*sin(x*18+2.6*cos(z*13.4)+1.73*sin(x*24)+sin(23*z));
   let c=rgb(linen,glaze,.071*dye+.19*b);
   if(kitten)c=rgb(0xfff2c5,0xffdf80,.11+.311*dye);
   if(owl)c=rgb(0x282552,0x7379bb,.027+.334*v+.166*dye);
   if(drake)c=rgb(0xa8ead1,0x148077,.11+.317*dye+.264*v);
   if(sprout)c=rgb(0xb1d874,0x49987d,.161+.177*dye+.43*v);
   const umbra=rgb(c,baseInk,.927*dark);
   return [x,topY(v),z,umbra.multiplyScalar(1.-.378*dark)]
 },0xffffff,0,true);
 smoothJoin(cushion,144,42);
 shade(root,0,.264,.047,2.84,2.33,.37,0x592d49);
 function moon(g,x,y,z,r,c,turn=0){
   const p=group(g,'',x,y,z);
   p.rotation.z=turn;
   // Two arcs meet at the horns and close on a pillow-shaped spine.
   const shell=patch(p,21,12,(u,v)=>{
     const a=PI*(u-.5),b=tau*v,h=.807*sin(a),f=shape(u,.761);
     const mid=.464-.804*f;
     return [(mid+.496*f*cos(b))*r,h*r,sin(b)*f*r*.321,rgb(c,champagne,.23+.29*f)]
   },0xffffff,1,true);
   smoothJoin(shell,21,12,false,true)
 }
 function jewel(g,x,y,z,r,c){
   const d=group(g,'',x,y,z);
   const cut=patch(d,8,4,(u,v,i,j)=>{
     const a=u*tau+.069*j,y=[-.943,-.447,-.01,.427,.836][j];
     const w=[0,.461,.637,.327,0][j]*r;
     return [sin(a)*w,y*r,.755*w*cos(a),rgb(c,0xfbf9ec,.04+.103*j+.131*(i%2))]
   },0xffffff,4);
   return cut
 }
 // The small enamel stamp is visible in a frontal view. It gives the
 // viewer a landmark to turn the pedestal back to the original heading.
 const coin=group(island,'',0,.124,1.206);
 oval(coin,0,0,0,.121,.111,.031,baseInk,1,30);
 ring(coin,0,0,.012,.108,.013,honey,3,34).rotation.x=0;
 ring(coin,0,0,.029,.091,.004,champagne,3,31).rotation.x=0;
 if(sprout){
   for(const i of [-1,1]){
     oval(coin,i*.027,.01,.036,.022,i>0?.055:.044,.012,i>0?champagne:honey,3,15).rotation.z=-i*.81
   }
   stick(coin,[.002,-.054,.04],[0,.006,.04],.006,.005,champagne,3,8)
 }else if(bunny)moon(coin,-.005,-.001,.044,.077,honey,.41);
 else if(kitten)flower(coin,0,0,.044,.077,0xffe8a6);
 else if(owl)star(coin,0,0,.031,.078,champagne,4);
 else jewel(coin,0,0,.048,.079,0x57eff0);
 for(const d of [-1,1]){
   for(let i=0;i<4;i++){
     const a=d*(.136+i*.031);
     oval(island,...center(a,1.193,.12),.012,.012,.012,champagne,3,7)
   }
   const pts=Array.from({length:25},(_,i)=>center(d*(.266+i*.115),1.188,.123+.008*sin(i*2.29)));
   sweep(island,pts,u=>.006+.002*cos(13*u),champagne,3,63,5)
 }

 // Tiny porcelain leaves with raised veins around the back of the plinth.
 function leaf(p,x,y,z,r,w,c,angle,azimuth=0){
   const g=group(p,'',x,y,z);g.rotation.set(0,azimuth,angle,'YXZ');
   const pos=(u,v)=>{
     const t=sin(u*PI),b=w*(1.08-.27*u)*pow(max(0,t),.68);
     return [b*cos(v),r*u,w*(.44*t+.32*b/w*sin(v))-.078*r*u*u]
   };
   smoothJoin(patch(g,9,8,(u,v)=>[...pos(u,tau*v),rgb(c,0xffef9c,.22*u*u)],0xffffff,1),9,8,false,true);
   if(r>.229){
     const pts=[.02,.29,.61,.88].map(u=>pos(u,PI/2));
     sweep(g,pts,t=>w*.052*(1-.89*t),rgb(c,cream,.36),0,9,5)
   }
   return g
 }
 function meadow(){
   for(let j=0;j<16;j++){
     const a=1.024+j*.28,d=.984+.046*rnd(),h=.179+rnd()*.267;
     leaf(island,d*sin(a),.198,d*cos(a),h,.112+rnd()*.049,[0x419773,0x87b84b,0x36b59a,0xc2cb53][j%4],sin(3.53*j)*.671,a+PI)
   }
   function mushroom(x,z,scale,tilt){
     const g=deck(x,z,-.009);
     g.rotation.z=tilt;g.scale.setScalar(scale);
     sweep(g,[[0,0,0],[-.012,.088,0],[.014,.177,0]],u=>.041+.02*cos(PI*u),cream,0,12,13);
     // Gills sit under a wavy, ivory-edged cap.
     const cap=patch(g,38,12,(u,v)=>{
       const a=u*tau,b=v*PI*.54,r=.14*cos(b),h=.135*sin(b);
       const d=.069*sin(a*5)+.019*cos(a*8);
       return [.014+r*sin(a)*(1+d),.142+h+d*r,r*cos(a)*(1+d),rgb(0xffb64d,0xf04830,fade(0,.23,v))]
     },0xffffff,1,true);
     smoothJoin(cap,38,12);
     oval(g,.014,.142,0,.132,.029,.132,0xffeabb,0,14);
     for(let n=0;n<9;n++){
       const a=n*2.399,r=n%3?.114:.056,y=.14+.139*sqrt(1-r*r/.0196);
       const dot=oval(g,.014+r*sin(a),y,r*cos(a),.024,.011,.025,0xffefcb,0,9);
       dot.quaternion.setFromUnitVectors(vec(0,1,0),vec(r*sin(a),y-.144,r*cos(a)).normalize())
     }
   }
   mushroom(-.896,.498,1.207,.221);
   mushroom(-.738,.659,.791,-.086);
   mushroom(.821,-.512,.889,.243);
   for(let j=0;j<13;j++){
     const a=.824+j*.393,x=.995*sin(a),z=.981*cos(a),q=deck(x,z,-.019);
     for(let m=0;m<3;m++){
       const b=a-m*2.414;
       oval(q,.096*sin(b),.054,.096*cos(b),.126,.079,.097,rgb(0x318670,0xcadc65,rnd()*.862),0,12);
       if((j+m)%4===0)leaf(q,.05*sin(b),.035,.063*cos(b),.186,.059,0x93cf4e,.88*sin(a),b)
     }
   }
   for(const [i,x,z,r] of [[0,.823,.537,.128],[1,.711,.687,.084],[2,.989,.201,.061],[3,-.598,.793,.068],[4,.289,-.935,.119]]){
     const p=deck(x,z);
     const h=r*1.674;
     arc(p,[[0,0,0],[.024,h*.46,0],[0,h,0]],.015,0x628939,0,7);
     flower(p,0,h,0,r,i%2?0xffffd8:0xff7990);
     if(i===0||i===4)for(let j=0;j<5;j++){
       const a=tau*j/5;
       oval(p,.039*sin(a),h+.039*cos(a),r*.349,.013,.014,.01,0xffd070,1,7)
     }
   }
   // A ladybird tucked among the leaves.
   const bug=deck(.48,.837,.056);
   bug.rotation.set(-.595,-.69,.12);
   oval(bug,0,0,0,.082,.06,.091,0x412132,0,17);
   for(const i of [-1,1]){
     oval(bug,.036*i,.01,-.005,.047,.06,.088,0xd12620,1,16);
     for(let j=0;j<2;j++)oval(bug,.044*i,.065,.022-j*.061,.011,.007,.014,0x44192a,0,7)
   }
   oval(bug,0,0,.074,.053,.046,.046,0x322033,1,14)
 }
 function clouds(){
   function puff(a,r,size,index){
     const p=deck(r*sin(a),r*cos(a),.012);
     k.cluster(p,[[0,0,0,size*.89,size*.664,size*.887],
        [size*.52,-.027,.011,size*.567,size*.524,size*.66],
        [-.52*size,-.02,.01,size*.611,size*.49,size*.597],
        [.021,.013,-.316*size,size*.649,size*.738,size*.56]],
        (x,y,z)=>[rgb(index%2?0xd697df:0xb6ade7,0xfff7f0,fade(-.071,.117,y))],
        0xffffff,26,13,.264)
   }
   for(let j=0;j<14;j++){
     const a=.59+j*.395;
     puff(a,1.007,.189+.053*rnd(),j)
   }
   for(const i of [-1,1]){
     const post=deck(.973*i,.366,-.032);
     sweep(post,[[0,0,0],[.053*i,.124,0],[.08*i,.269,.029]],.012,honey,3,11,6);
     if(i===-1){
       moon(post,-.066,.291,.033,.174,honey,.357);
       star(post,-.002,.326,.089,.067,0xfff2b7,4)
     }else{
       star(post,.071,.275,.03,.157,honey).rotation.z=-.32;
       star(post,.065,.277,.084,.081,0xffea92).rotation.z=-.32
     }
     for(let n=0;n<4;n++){
       const a=i*(.486+.363*n);
       star(island,...center(a,1.081,.347+.04*sin(n*5)),.062,n%2?0xf5a2ca:honey,4).rotation.z=-.24
     }
   }
   for(let n=0;n<16;n++){
     const a=tau*n/16+.041;
     star(island,...center(a,.813,.239),.041,n%2===0?0xffcd79:0xdb8abb,4).rotation.x=-PI*.5
   }
 }
 function orchard(){
   // Pressed citrus sections on the top of the glazed plate.
   for(let n=0;n<11;n++){
     const a=tau*n/11;
     patch(island,17,11,(u,v)=>{
       const f=2*v-1,q=a+f*(.284-.031*(1-.5*u));
       const r=.079+.951*u-.049*pow(abs(f),4)*u;
       const x=r*sin(q),z=r*cos(q);
       const body=fade(.0,.167,1-abs(f))*fade(.012,.154,u)*fade(.99,.92,u);
       const gloss=.43+.292*cos(17*u+91*v+4*n)+.147*sin(136*v);
       const c=rgb(0xffe9aa,rgb(0xff8c24,0xffce5d,gloss),body);
       return [x,topY(r/1.144)+.002+.011*body,z,c]
     },0xffffff,1)
   }
   function orange(x,z,r,tilt){
     const p=deck(x,z,r*.766);
     p.rotation.y=tilt;p.rotation.z=.27*sin(tilt);
     const fruit=patch(p,27,15,(u,v)=>{
       const a=u*tau,b=(v-.5)*PI,t=r*cos(b),y=r*.9*sin(b);
       const wave=1+.026*cos(9*a)+.012*cos(5*a+3*b);
       const c=rgb(0xe6480a,0xffb732,.49+.47*sin(b)+.116*cos(3*a+cos(b*13)));
       return [t*sin(a)*wave,y-.137*r*pow(v,9),t*cos(a)*wave,c]
     },0xffffff,1);
     smoothJoin(fruit,27,15,true,true);
     const leafTip=group(p,'',0,r*.771,0);
     leaf(leafTip,0,0,0,1.117*r,.43*r,0x55a246,-1.234);
     oval(p,0,r*.832,0,.013,.033,.013,0x3a6535,0,8);
     for(let j=0;j<14;j++){
       const a=j*2.398,b=.367+.864*sin(j*7.53);
       const h=r*cos(b)*1.003;
       oval(p,h*sin(a),r*.9*sin(b),h*cos(a),.006,.006,.006,0xffdf79,1,6)
     }
   }
   for(let j=0;j<18;j++){
     const a=.763+j*.279,r=1.025;
     leaf(island,r*sin(a),.223,r*cos(a),.184+.16*rnd(),.071+.038*rnd(),j%2?0x4c9564:0x7cc250,
       sin(a*8.127)*1.226,a+PI*.736)
   }
   for(const [x,z,r,t] of [[-1.017,.176,.131,2.862],[-.751,.61,.121,.24],[.943,.356,.146,2.81],[.921,-.288,.097,.6],[-.328,-.918,.189,1.15],[.259,-.961,.124,.41]]){
     orange(x,z,r,t)
   }
   for(const [x,z] of [[.782,.624],[-.608,.761],[.996,.081],[-.71,-.679]]){
     const p=deck(x,z,.083);
     p.rotation.x=-.47;flower(p,0,0,0,.096,0xffffef)
   }
 }
 function observatory(){
   for(const [r,w] of [[.81,.007],[.946,.008],[1.037,.004]]){
     ring(island,0,topY(r/1.144)+.005,0,r,w,honey,3,89)
   }
   for(let i=0;i<48;i++){
     const a=tau*i/48,l=i%4===0?.078:.038;
     stick(island,center(a,.965,.236),center(a,.965+l,.228),.007,.007,i%4?0x95bbff:champagne,1,5)
   }
   for(let j=0;j<19;j++){
     const a=tau*j/19+.123,r=.657+.197*sin(j*7.56);
     const g=deck(r*sin(a),r*cos(a),.009);
     if(j%3)oval(g,0,0,0,.014,.009,.014,champagne,2,8);
     else star(g,0,0,0,.054,j%2?champagne:0x6de2ec,4).rotation.x=-1.571
   }
   // A pocket library with gilt spines and individually edged pages.
   function folio(x,z,y,w,tilt,c){
     const p=group(island,'',x,y,z);
     p.rotation.y=tilt;
     box(p,0,0,0,w,.074,.263,0xffdfa3,0,.019);
     for(const d of [-1,1]){
       box(p,0,.046*d,0,w+.026,.021,.282,c,0,.008);
       box(p,d*(w*.403),0,.143,.024,.09,.011,champagne,3,.005)
     }
     box(p,0,0,.126,w+.024,.105,.031,c,1,.014);
     box(p,0,0,.143,.108,.027,.007,honey,3,.003)
   }
   folio(-.851,.518,.273,.417,-.391,0x344578);
   folio(-.842,.517,.383,.383,-.097,0xbb4655);
   folio(-.868,-.472,.271,.361,-.441,0x418880);
   folio(.731,.644,.279,.367,.37,0x754786);
   // A ringed globe carried by a tiny brass armillary.
   const globe=group(island,'',.742,.499,.658);
   globe.scale.setScalar(.827);
   globe.rotation.z=-.289;
   oval(globe,0,0,0,.136,.136,.136,0xea8546,1,24);
   ring(globe,0,0,0,.209,.019,champagne,3,35);
   ring(globe,0,0,0,.236,.006,honey,3,36);
   ring(globe,0,0,0,.178,.009,honey,3,31).rotation.x=0;
   stick(globe,[0,-.19,0],[0,.189,0],.013,.011,honey,3,10);
   for(const y of [-.194,.194])oval(globe,0,y,0,.024,.024,.024,champagne,1,9);
   const bowl=group(island,'',-.713,.417,-.714);
   bowl.rotation.y=-2.34;
   for(let j=0;j<5;j++){
     const a=[.916,1.279,-.731,-2.929,-4.852][j],r=1.013,dir=j%2?-1:1;
     const obj=deck(r*sin(a+2.742),r*cos(a+2.742));
     sweep(obj,[[0,0,0],[.021*dir,.156,0],[.052*dir,.245,0]],.009,champagne,3,13,5);
     star(obj,.056*dir,.259,0,j===0?.131:.082,0xffcc68,j%2?4:5)
   }
   moon(bowl,0,.043,0,.211,honey,-.209)
 }
 function grotto(){
   // Hexagonal prisms with slanted tips, clear facets and a trapped
   // streak of colour. Cluster around the rim to leave the feet free.
   function prism(x,z,h,w,tilt,swatch){
     const g=deck(x,z,-.034);
     g.rotation.set(.12*sin(8*x),1.742*x,-tilt,'ZXY');
     const [low,high]=[[0x254e89,0x78f9ec],[0x742d8b,0xffaedf],[0x218776,0xd8ff7b],[0x3b398a,0xc6bdff]][swatch];
     const facet=patch(g,6,8,(u,v,i,j)=>{
       const a=tau*u;
       const y=[0,.142,.345,.41,.49,.637,.741,.817,1][j];
       const k=1+.031*cos(3*a),r=w*(j>6?j===8?0:.779:j===0?.711:1)*k;
       let c=rgb(low,high,.71*y+.226*cos(a+1.121)+(j===3?.213:0));
       if(j>=7)c.lerp(kColor,.39*(j-6));
       return [r*sin(a)+w*.073*y,h*y+.059*h*cos(a)*(j===6||j===7),r*cos(a),c]
     },0xffffff,4);
     if(h>.3)for(let n=-1;n<2;n++){
       const a=n*tau/6;
       sweep(g,[[.91*w*sin(a),h*.127,.91*w*cos(a)],[w*sin(a),h*.726,w*cos(a)],[w*.073,h,0]],
         u=>.004*shape(u),0xe2e3ff,1,6,4)
     }
   }
   const kColor=k.color(0xfffef1);
   for(const side of [-1,1]){
     for(const [x,z,h,w,t,c] of [[.99,.214,.482,.131,.324,0],[.945,.454,.386,.11,-.209,3],[.793,.55,.259,.105,-.45,1],
       [.83,-.42,.528,.128,.38,1],[.673,-.693,.411,.135,.663,0],[.438,-.879,.36,.119,.407,2]]){
       const height=h*(.92+.243*rnd())*(z<0&&side>0?.41:z>0?.82:1);
       prism(x*side,z,height,w,side*t,side<0?c:(c+2)%4)
     }
   }
   for(let i=0;i<24;i++){
     const a=tau*i/24,r=.919+.12*rnd(),x=r*sin(a),z=r*cos(a);
     const p=deck(x,z,.015);
     if(i%3===0){
       jewel(p,0,.025,0,.062,0xf0585b).rotation.x=PI*.373
     }else{
       const size=.071+.041*rnd();
       p.rotation.x=sin(i*2.116)*.281;p.rotation.z=sin(i*7.93)*.221;
       cyl(p,0,0,0,size,size,.036,honey,3,16,.005);
       ring(p,0,.017,0,size*.814,.008,champagne,3,17);
       box(p,0,.018,0,.047,.006,.047,0xad6322,1,.002)
     }
   }
 }
 if(sprout)meadow();else if(bunny)clouds();else if(kitten)orchard();else if(owl)observatory();else grotto();

 const pet=group(root,'Buddy',0,.255,0),body=group(pet,'Body',0,.926,0);
 const bodyScale=padScale;
 pet.scale.setScalar(bodyScale);
 const width=[.932,.854,.946,.9,.936][species],h=[.802,.842,.786,.91,.807][species],depth=[.772,.77,.784,.749,.83][species];
 const lean=[.159,.074,.059,.048,.096][species];
 const w0=f=>width*(1-lean*f+.017*cos(3*f));
 const profile=f=>sqrt(max(0,1-f*f));
 const depth0=f=>depth*(1-.089*f);
 function shell(x,y){
   const f=y/h;
   return depth0(f)*sqrt(max(.000001,1-f*f-(x/w0(f))**2))
 }
 function bodyTint(a,y){
   const shadow=.58*fade(-.176,-.98,y)+.18*fade(1.6,2.95,abs(a));
   let c=rgb(tint,shadeSkin,shadow);
   if(kitten){
     c=rgb(c,cream,.351*fade(-.261,-.874,y))
   }
   return rgb(c,0xffedbe,fade(.23,1,y)*.235)
 }
 const I=132,J=76;
 const suit=patch(body,I,J,(u,v)=>{
   const a=tau*(u-.5),f=-cos(v*PI),r=profile(f);
   return [w0(f)*sin(a)*r,h*f,depth0(f)*cos(a)*r,bodyTint(a,f)]
 },0xffffff,10);
 smoothJoin(suit,I,J,true,true);
 // Shape details follow the suit's surface so they stay attached while
 // the whole costume breathes. Angles here are in radians on the ellipsoid.
 function coatAt(a,b,rise=0){
   const f=sin(b),r=cos(b);
   return [(w0(f)+rise)*r*sin(a),(h+rise)*f,(depth0(f)+rise)*r*cos(a)]
 }
 function shingle(g,a,b,span,len,start,end,lean=0,scallop=0,bulge=.04,kind=0){
   const pos=(u,v)=>{
     const t=2*v-1;
     const w=span*shape(u,.413)*(.814+.343*u);
     const top=b-(u*len)*(1-.155*t*t*Math.pow(u,3));
     const z=bulge*shape(u,.612)*(1-.968*t*t)+.014*shape(u)-.007;
     const edge=.007*scallop*pow(u,3)*cos(9*t);
     return coatAt(a+t*w/max(.59,cos(top))+lean*u,top+edge,z)
   };
   patch(g,10,8,(u,v)=>{
     const t=2*v-1;
     const seam=fade(.83,1,abs(t))*.25+fade(.867,1,u)*.08;
     const c=rgb(start,end,.076+.821*u+.117*cos(6.27*v));
     c.multiplyScalar(1-seam+.107*pow(1-abs(t),4));
     return [...pos(u,v),c]
   },0xffffff,kind);
   return pos
 }
 if(owl){
   // Three overlapping tiers of coverts. Varied scallops divide the
   // folded wing from the back, with a cream spot near each feather tip.
   for(let j=0;j<4;j++){
     const n=[6,9,9,7][j],b=[-.263,.048,.344,.656][j];
     for(let q=0;q<n;q++){
       const p=(q-(n-1)*.5)/n;
       const a=PI+p*2.88-.039*(j%2);
       const f=q%2===0?.22:.117;
       const stroke=shingle(body,a,b-.19*abs(p),1.632/n,.512+.091*cos(5.57*p),stripe,rgb(tint,cream,f),.058*sin(p*4),.431,.047,10);
       if((q+j)%3===1&&j>0){
         const pos=stroke(.681,.5);
         const dot=oval(body,...pos,.025,.051,.031,champagne,0,11);
         dot.rotation.y=a
       }
     }
   }
 }else if(drake){
   for(let row=0;row<5;row++){
     const n=row===4?4:5;
     for(const side of [-1,1])for(let j=0;j<n;j++){
       const a=PI+side*(.236+j*.233+(row%2)*.101);
       const b=-.328+.247*row+.05*cos(3.1*j);
       const edge=rgb(tint,0xbeffd4,.125+.225*cos(a*4.-b*7));
       shingle(body,a,b,.142,.36,shadeSkin,edge,.044*side,0,.036,1)
     }
   }
 }else if(sprout){
   for(let j=-3;j<=3;j++){
     const a=PI+j*.437;
     const mid=shingle(body,a,1.512,.268,1.475+.139*cos(j*3),0x0d8756,
       rgb(tint,0xace84a,.612-.069*abs(j)),.053*sin(2*j),.418,.069,1);
     const vein=Array.from({length:11},(_,i)=>mid(.08+.076*i,.5));
     sweep(body,vein,u=>.011*(1-.94*u),0xc7ec88,0,14,6);
     for(let q=0;q<3;q++)for(const d of [-1,1]){
       const k=.203+.153*q;
       sweep(body,[mid(k,.5),mid(k+.067,.5+d*.126),mid(k+.113,.5+d*.327)],u=>.006*(1-.95*u),
         0x97d975,0,6,5)
     }
     if(j%2===0)oval(body,...mid(.592,.718),.041,.047,.041,0xabf1c1,1,15)
   }
 }else if(kitten){
   // Two sweeping rows of mackerel markings taper to points near the
   // cheeks. A broken stripe runs up the middle of the back.
   for(let j=0;j<5;j++)for(const d of [-1,1]){
     const b=-.532+.286*j;
     patch(body,29,6,(u,v)=>{
       const edge=(v-.5)*shape(u,.592)*(.187-.069*j/5);
       const a=PI+d*(.092+.051*cos(3.991*j)+u*(1.569+.371*cos(2.6*j)));
       const q=b+.11*sin(3.88*u+.637*j)+.045*sin(7.16*u+j)+.079*u;
       const c=rgb(stripe,tint,.094+.412*abs(2*v-1)+.073*j);
       return [...coatAt(a,q+edge,.004+.004*shape(u)*(1-(2*v-1)**2)),c]
     },0xffffff,10,d<0)
   }
   for(let j=0;j<5;j++){
     const b=-.593+.311*j;
     const p=oval(body,...coatAt(PI,b,.002),.082-.027*abs(b),.084,.012,rgb(tint,stripe,.73),10,17);
     p.rotation.x=b
   }
 }else{
   // A curved crescent and embroidered constellation on the back of the hood.
   const back=group(body,'',0,.18,-depth+.019);
   back.rotation.y=PI;
   back.rotation.x=.198;
   moon(back,.096,.102,.043,.198,0xffc451,.492);
   for(const [a,b,r] of [[-.389,.275,.071],[-.273,.434,.037],[.277,.18,.067],[.128,.616,.048],[.394,.419,.025]]){
     const p=group(body,'',...coatAt(PI+a,b,.011));
     p.rotation.set(-b,PI+a,.226,'YXZ');
     star(p,0,0,0,r,champagne,4)
   }
 }

 // This panel follows the actual cheek curvature, with an independently
 // rounded perimeter. It never relies on two intersecting ellipsoids.
 const front=(x,y)=>shell(x,y)+.031+.058*Math.exp(-7.4*(x*x+(y+.082)**2))+.009*fade(.63,0,abs(y));
 const fw=width*(owl?.918:.833),fh=h*(owl?.792:.708),cy=owl?-.068:-.115;
 const maskI=168,maskJ=38;
 const mask=patch(body,maskI,maskJ,(u,v)=>{
   const a=u*tau,co=cos(a),si=sin(a),q=1-(1-v)**1.45;
   const bridge=owl?-.181*Math.exp(-9*si*si):kitten?.027*Math.exp(-6*si*si):.013*cos(si*5);
   const x=fw*(1-.006*co)*si*q,y=cy+fh*co*q+max(0,co)**3*q*bridge;
   const z=front(x,y)-.052*fade(.958,1,q)**2;
   const seam=fade(.913,1,q);
   const soft=clamp(1.-((abs(x)-.493)**2*9.+(y+.104)**2*16.));
   const creamTint=rgb(0xfff5df,0xffd3ad,.36*fade(.1,-.7,y)+seam*.55);
   creamTint.lerp(k.color(cheek),.387*pow(soft,2));
   return [x,y,z,creamTint]
 },0xffffff,10);
 smoothJoin(mask,maskI,maskJ);
 // Offset artwork along the true local normal of the head. Everything from
 // blush to the sleeping lids is curved around it, not a camera-facing card.
 function on(p,x,y,fn=front,offset=0){
   const g=group(p,'',x,y,fn(x,y)+offset),e=.001;
   const nz=vec(fn(x-e,y)-fn(x+e,y),fn(x,y-e)-fn(x,y+e),2*e).normalize();
   g.quaternion.setFromUnitVectors(vec(0,0,1),nz);
   return g
 }
 function inkLine(p,xy,r,c,fn=front,raise=.005){
   const pts=xy.map(([x,y])=>[x,y,fn(x,y)+raise]);
   sweep(p,pts,u=>r*(.75+.25*sin(PI*u)),c,0,Math.max(10,pts.length*3),9);
   for(const [x,y,z] of [pts[0],pts.at(-1)])oval(p,x,y,z,.75*r,.75*r,.75*r,c,0,8)
 }
 function applique(p,x,y,a,b,c,fn=front,slope=0,accent=0){
   const n=36,j=6,cs=cos(slope),sn=sin(slope);
   const shape=patch(p,n,j,(u,v)=>{
     const t=tau*u,l=a*v*cos(t),h=b*v*sin(t);
     const X=x+cs*l-sn*h,Y=y+cs*h+sn*l;
     const tint=accent?rgb(c,accent,fade(.36,1,v)):c;
     return [X,Y,fn(X,Y)+.004+.009*(1-v*v),tint]
   },0xffffff,0,true);
   smoothJoin(shape,n,j)
 }
 const pupils=group(body,'Eyes'),closed=group(body,'Closed');
 const joy=group(body,'Joy'),mouth=group(body,'Mouth'),smile=group(body,'Grin');
 const append=[],ears=[],wings=[],eyes=[];
 for(const i of [-1,1]){
   const side=i<0?'L':'R',x=i*(owl?.333:drake?.365:.323),y=owl?.141:drake?.073:.07;
   const foot=group(pet,'Foot'+side,(owl?.374:.389)*i,.139,.177);
   const pad=group(foot);pad.rotation.y=i*.22;
   const pawColor=owl?0xffb634:kitten?cream:rgb(tint,shadeSkin,.53);
   oval(pad,0,.039,0,.246,.192,.312,pawColor,1,32);
   for(let j=-1;j<=1;j++){
     const tip=owl?.095:.096;
     oval(pad,j*.11,-.019,.18-.025*abs(j),tip*1.064,tip*.997,tip*1.38,pawColor,1,14)
   }
   shade(root,.389*i,.265,.167,.952,.921,.47,0x4f2b4d);
   const fin=group(body,'Arm'+side,i*width*.904,-.081,.039);
   append.push({i,fin,foot});
   if(owl){
     const wing=group(fin,'',i*.067,-.143,.058);wing.rotation.z=i*.29;
     oval(wing,0,-.035,0,.203,.356,.241,stripe,1,26);
     for(let q=0;q<3;q++){
       const feather=oval(wing,i*(.034+.071*q),-.214+.087*q,.134,.087,.201,.108,rgb(tint,light,q*.37),1,18);
       feather.rotation.z=i*.176
     }
     for(let q=0;q<2;q++)oval(wing,i*(.041+q*.078),.042+.035*q,.227,.034,.054,.018,cream,0,12)
   }else{
     const paw=group(fin,'',.135*i,-.146,.173);
     paw.rotation.set(-.49,i*.35,i*.43,'ZYX');
     oval(paw,0,0,0,.184,.29,.183,tint,1,27);
     if(!sprout){
       const mitten=kitten?cream:rgb(tint,cream,.48);
       oval(paw,0,-.161,.009,.17,.172,.164,mitten,1,24);
       for(let q=-1;q<=1;q++)oval(paw,.073*q,-.234+.023*abs(q),.072,.066,.091,.073,mitten,0,12);
       if(kitten||bunny){
         const pawpad=group(paw,'',0,-.308,.001);pawpad.rotation.x=1.37;
         oval(pawpad,0,0,.022,.06,.046,.012,0xe68888,0,14)
       }
     }
   }
   const ear=group(body,'Ear'+side,(bunny?.333:owl?.568:.538)*i,bunny?.581:.497,-.018);
   ears.push([i,ear]);
   if(bunny||kitten||owl){
     // Outer cup and inset enamel follow the same tapered, gently folded ear.
     const len=bunny?1.207:kitten?.671:.577,W=bunny?.229:kitten?.343:.284,D=bunny?.151:.246;
     const taper=f=>bunny?1-.123*f:1-.532*f;
     const xy=(f,t)=>[taper(f)*W*profile(f)*t,len*(.315+.5*f)];
     const helix=f=>(bunny?.116:.078)*f*f+(bunny?i*.063:0)*f;
     const shellEar=patch(ear,48,27,(u,v)=>{
       const f=-cos(v*PI),a=tau*u,[X,Y]=xy(f,sin(a));
       const color=rgb(tint,light,.64*fade(-.29,.925,f));
       return [X+i*.035*f,Y,cos(a)*profile(f)*D*taper(f)+helix(f),color]
     },0xffffff,10);
     smoothJoin(shellEar,48,27,true,true);
     const inset=patch(ear,48,12,(u,v)=>{
       const a=u*tau,f=.139+v*cos(a)*(bunny?.713:.558);
       const X=v*sin(a)*W*(bunny?.557:.51)*taper(f);
       const dep=sqrt(max(0,1-f*f-(X/(W*taper(f)))**2))*D*taper(f);
       const blush=.127+.514*(1-v*v)+.245*fade(-.45,.82,f);
       const tint=owl?rgb(stripe,shadeSkin,.326*blush):rgb(0xee6c77,0xffc9bb,blush);
       return [X+i*.035*f,len*(.315+.5*f),dep+helix(f)+.006+.014*(1.-v*v)+.012*shape(v*v,1.61),tint]
     },0xffffff,0);
     smoothJoin(inset,48,12)
   }else if(drake){
     sweep(ear,[[0,0,0],[.026*i,.177,0],[.051*i,.357,-.05],[.078*i,.542,-.139]],
        u=>.152*pow(max(0,1-u*u),.63)*(1+.05*cos(26*u)),u=>rgb(0xffac32,0xffed9e,.93*u),1,36,22);
     oval(ear,.173*i,-.072,0,.245,.103,.141,shadeSkin,1,24).rotation.z=.44*i;
     const wing=group(body,'Wing'+side,.647*i,.069,-.32);wings.push([i,wing]);
     const pts=[[0,-.134,0],[.19,.26,-.06],[.61,.537,-.013]];
     const end=[[.61,.537],[.63,.092],[.469,-.18],[.24,-.325]];
     for(let j=0;j<3;j++){
       const [a,b]=end[j],[c,d]=end[j+1];
       patch(wing,12,12,(u,v)=>{
         const e=.064*sin(v*PI),x=(a*(1-v)+c*v-e)*u;
         return [x*i,(b*(1-v)+d*v-e)*u-.134*(1-u)+sin(u*PI)*.073,
           -.014*u-.08*sin(u*PI)*sin(v*PI),rgb(light,0xffefc5,.54*u)]
       },0xffffff,0);
       sweep(wing,pts.map(([x,y,z])=>[x*i,y,z]),u=>.051-.033*u,shadeSkin,1,17,9);
       pts[1]=[c*.55,d*.5-.011,-.02];pts[2]=[c,d,-.014]
     }
     sweep(wing,pts.map(([x,y,z])=>[x*i,y,z]),u=>.033-.019*u,shadeSkin,1,17,9)
   }
   // A convex glass button seated in a shallow cup. The radial colour
   // pattern is attached to the pupil. Highlights follow the curved lens.
   const rs=owl?.152:bunny?.101:.114;
   const eye=group(on(pupils,x,y,front,-.006),'Iris'+side);
   const eh=rs*(owl?1.156:1.218),ew=rs,ed=owl?.074:.061;
   eyes.push(eye);
   const irisTint=[0x089c99,0xb1508b,0xdc7924,0x8151c4,0x119db3][species];
   const irisLight=[0x7ef6cb,0xffbbac,0xffdc69,0xdda0ff,0x5ef9ef][species];
   const lens=(u,v)=>{
     const a=u*tau,r=sin(v*2.139),X=r*cos(a),Y=r*sin(a);
     const tilt=.026*sin(7*a)+.013*cos(11*a-.53);
     const iris=fade(.489+tilt,.581+tilt,r)*fade(.921,.848,r);
     const thread=.071*sin(23.0*a+4.*r)+.096*sin(39.*a+3.61*cos(4.*a)+5.*r)+.041*cos(57.*a-9*r);
     const halo=.455*fade(.831,.679,r)*fade(.562,.74,r);
     const strength=.127+.629*fade(.491,-.723,Y)+.174*fade(.102,.891,X)+thread;
     const inner=rgb(0x130f22,0x39223d,.174+.69*fade(.72,-.547,Y));
     const limbus=rgb(irisTint,irisLight,.083+.732*halo+.319*thread);
     const c=rgb(inner,limbus,iris*strength);
     const pupil=fade(.522,.481,r);
     c.lerp(k.color(0x160e23),pupil*.777);
     c.lerp(k.color(0x21162f),.663*fade(.847,.975,r));
     const azure=pow(max(0,1-2.376*((X+.246)**2+(Y-.519)**2)),3);
     c.lerp(k.color(0xdef3ff),.079*azure);
     const rim=fade(.921,.946,r)*fade(.999,.952,r);
     c.lerp(k.color(irisLight),rim*(.054+.128*fade(.13,-.739,Y)));
     return [ew*X,eh*Y,ed*cos(2.139*v),c]
   };
   const iris=patch(eye,112,51,lens,0xffffff,11,true);
   smoothJoin(iris,112,51);
   k.etch(iris,2,(u,v)=>{
     const a=u*tau,r=sin(v*2.139);
     const stria=cos(53*a+1.47*sin(4*a+7*r))+.633*cos(74*a+1.271*cos(9*a));
     return 1+.168*stria*fade(.47,.63,r)*fade(.94,.761,r)
   });
   function catchlight(a,b,w,h,c,star=0,slant=0){
     const m=patch(eye,36,5,(u,v)=>{
       const q=u*tau,g=v*(1-star*.343*(1-cos(4*q)));
       const x=w*g*cos(q),y=h*g*sin(q);
       const X=a+x*cos(slant)-y*sin(slant),Y=b+y*cos(slant)+x*sin(slant);
       const Z=ed*sqrt(max(.003,1-X*X-Y*Y));
       return [ew*X,eh*Y,Z+.0021+.0034*(1-v*v),c]
     },0xffffff,2,true);
     smoothJoin(m,36,5)
   }
   catchlight(-.294,.389,.239,.213,0xfffcf3,0,-.486);
   catchlight(.322,-.281,.104,.096,0xffffff,0);
   catchlight(.432,.197,.072,.053,0xffefd6,.159);
   catchlight(-.534,-.227,.034,.039,irisLight);
   if(owl||sprout||bunny)catchlight(-.163,-.693,.122,.104,0xffeec9,.853,.29);
   else catchlight(-.163,-.663,.071,.046,0xfff2c8,0,-.273);
   // The thin ribbon sits on the cornea; it remains a crescent when the
   // model is rotated in depth, unlike a spot facing the camera.
   patch(eye,31,3,(u,v)=>{
     const q=3.813+1.127*u,r=.764+.043*(2*v-1)*shape(u);
     const X=cos(q)*r,Y=sin(q)*r,Z=ed*sqrt(1-r*r);
     const c=rgb(irisTint,irisLight,.171+.661*shape(u)+.177*v);
     return [ew*X,eh*Y,Z+.00146,c]
   },0xffffff,1,true);

   const lidPts=Array.from({length:8},(_,j)=>{
     const q=j/7-.5;return [x+q*rs*1.99,y+rs*(1.242*q*q-.226)]
   });
   inkLine(closed,lidPts,.019,ink);
   inkLine(smile,lidPts.map(([u,v])=>[u,y-1.42*(v-y)]),.022,ink);
   if(sprout||bunny){
     inkLine(body,[[x*.89,y+.216],[x,y+.228],[x*1.12,y+.227]],.013,stripe);
   }
   const bx=width*(owl?.587:.549)*i,by=owl?-.092:-.106;
   applique(body,bx,by,.134,.072,cheek,front,-i*.077,0xffb9a7);
   for(let q=-1;q<=1;q++){
     const X=bx+.049*q;
     inkLine(body,[[X-.009,by-.016],[X+.003,by+.016]],.0055,0xffefce,front,.013)
   }
   if(kitten){
     for(let q=0;q<2;q++){
       const y0=-.071-.093*q;
       const X=.625+.017*q;
       sweep(body,[[X*i,y0,front(X,y0)+.001],[.771*i,y0+.021-.058*q,.576],[.95*i,y0+.063-.146*q,.507]],
        u=>.014*(1-.683*u),0x80412c,0,18,8)
     }
   }
   if(!owl){
     const m=drake?-.104:-.059;
     inkLine(mouth,[[0,m],[.032*i,m-.031],[.071*i,m-.044],[.114*i,m-.027],[.147*i,m+.003]],.0149,ink);
   }
 }
 if(owl){
   const beak=on(body,0,-.011);
   oval(beak,0,-.026,.019,.094,.117,.103,0xff9028,1,25);
   oval(beak,0,-.011,.043,.096,.072,.095,0xffb433,1,22);
   for(let j=0;j<2;j++)for(let q=-1;q<=1;q++){
     const x=.172*q+.038*j,y=-.321-.155*j+.024*abs(q);
     inkLine(body,[[x-.052,y],[x,y-.035],[x+.052,y]],.017,rgb(tint,stripe,.55))
   }
   for(let i of [-1,1]){
     star(on(body,i*.244,.649,shell,.003),0,0,0,.053,0xffcf7f,4);
     for(let j=0;j<3;j++){
       const x=i*(.162+.106*j),y=.603-.042*j;
       const b=on(body,x,y,shell,-.001);
       oval(b,0,0,0,.022,.022,.01,cream,0,10)
     }
   }
 }
 if(kitten||bunny){
   const nose=on(body,0,-.037,front,.012);
   oval(nose,0,0,0,.054,.037,.027,kitten?0x6d3545:0xdf7689,1,20);
   oval(nose,-.012,.013,.022,.016,.006,.005,0xffcfcb,0,9)
 }
 const happy=on(joy,0,owl?-.158:drake?-.156:-.137);
 oval(happy,0,0,0,.106,.092,.027,0x702744,0,26);
 oval(happy,0,-.044,.02,.069,.038,.011,0xff8b83,0,18);
 if(drake)for(const i of [-1,1]){
   applique(body,.075*i,-.021,.023,.029,shadeSkin,front,-.37*i);
   for(let q=0;q<3;q++)applique(body,i*(.189+.073*q),.451-.009*q,.028,.039,cream,shell,.25*i)
 }
 if(kitten){
   for(let i=-1;i<=1;i++){
     const x=i*.159,y=.629-.051*abs(i);
     applique(body,x,y,.053,.108-.019*abs(i),stripe,shell,i*-.145)
   }
 }
 const tail=group(body,'Tail',.294,-.213,-.457);
 if(kitten){
   const path=[[0,0,0],[.337,-.064,-.16],[.739,.043,-.248],[.936,.297,-.216],[.91,.566,-.131],[.753,.695,-.105]];
   const r=u=>(.113+.033*sin(PI*u)+.024*u)*sqrt(max(0,1-(max(0,u-.899)/.101)**2));
   sweep(tail,path,r,(u,a)=>{
     const m=u+.008*sin(3*a),strip=fade(.047,.031,abs(m-.408))+fade(.049,.029,abs(m-.626));
     return rgb(rgb(tint,stripe,strip*.77),cream,fade(.77,.781,m))
   },1,85,24)
 }else if(drake){
   const path=[[0,0,0],[.317,-.177,-.286],[.682,-.117,-.345],[.854,.143,-.32],[.844,.31,-.312]];
   sweep(tail,path,u=>.2-.134*u,u=>rgb(shadeSkin,tint,u),1,39,24);
   for(let j=0;j<3;j++)oval(tail,.298+.19*j,-.044+.016*j,-.29,.068,.105,.073,gold,1,16).rotation.z=-.67;
   star(tail,.845,.31,-.31,.173,0xffc552)
 }else if(bunny){
   oval(tail,-.305,-.096,-.291,.25,.244,.249,cream,0,28);
   for(let j=0;j<7;j++){
     const a=tau*j/7;
     oval(tail,-.305+.146*sin(a),-.096+.146*cos(a),-.378,.115,.118,.118,cream,0,14)
   }
 }else if(owl){
   for(let j=-1;j<=1;j++)oval(tail,-.294+.115*j,-.329,-.151,.127,.096,.322,stripe,1,18).rotation.y=-j*.264
 }
 const tuft=group(body,'Tuft',0,h-.052,0);
 if(sprout){
   sweep(tuft,[[0,0,0],[-.037,.176,0],[.005,.285,0]],.041,0x42975b,0,17,12);
   for(const i of [-1,1]){
     const a=-i*(i===1?.946:1.178);
     const blade=leaf(tuft,0,.236,0,i===1?.525:.465,.171,i===1?0x35ad5d:0x8dd138,a,.095);
     oval(blade,.049,.305,.079,.042,.051,.038,0xa7e5a0,1,17);
     oval(blade,.035,.323,.113,.011,.012,.007,0xfaffda,2,10)
   }
 }else if(drake){
   for(let j=0;j<7;j++){
     const a=.023+.405*j;
     const p=group(body,'',0,(h-.038)*cos(a),-(depth-.044)*sin(a));
     p.rotation.x=-a;
     oval(p,0,.041,0,.104,.159,.141,gold,1,19)
   }
 }
 // Four unlockable outfits are fitted to the current body's proportions.
 if(hat===1){
   const y0=-.446;
   const scarf=group(body,'Scarf');
   function loop(a,b,lift=0){
     const y=y0+.112*sin(b)+.028*sin(a)-.019*cos(2*a);
     const f=y/h,r=profile(f),rib=.0037*cos(93*a+1.97*b);
     const w=.063+(.069+rib+lift)*cos(b);
     return [(w0(f)*r+w)*sin(a),y+lift*sin(b),(depth0(f)*r+w+.074*max(0,cos(a))**4)*cos(a)]
   }
   const wool=patch(scarf,196,26,(u,v)=>{
     const a=u*tau,b=v*tau,fold=.58+.286*sin(3*b)+.143*cos(59*a+2.6*b);
     return [...loop(a,b),rgb(0x99243c,0xff493a,fold)]
   },0xffffff,10);
   smoothJoin(wool,196,26);smoothJoin(wool,196,26,false);
   for(const y of [-.997,.892]){
     const pts=Array.from({length:84},(_,j)=>loop(tau*j/83,y,.008));
     sweep(scarf,pts,.009,0xffcab1,0,132,5);
     for(let j=0;j<36;j++){
       const a=j*tau/36;
       const ends=[loop(a-.024,y*.618,.006),loop(a+.019,y*.511,.005)];
       stick(scarf,...ends,.005,.005,0xffaf75,0,4)
     }
   }
   // The owl wears its knot to the left of the brass armillary.
   const anchor=owl?-.115:sprout?.127:.247,y=-.436;
   const knot=group(scarf,'',anchor,y,front(anchor,y)+.105);
   knot.rotation.y=.85*anchor;
   for(const i of [-1,1]){
     const p=group(knot,'',0,-.031,0);p.rotation.z=i>0?.536:-.246;
     const len=(i>0?.328:.26)*(owl?.793:sprout?.745:.812);
     const end=patch(p,19,18,(u,v)=>{
       const a=v*tau,w=.106*(.868+.177*u);
       const x=w*cos(a),d=.046*sin(a);
       const z=.021+.034*sin(5.17*u)+.011*i+.183*x*sin(PI*u);
       const stripe=fade(.717,.752,u)*fade(.856,.819,u);
       return [x,-u*len-.019*abs(x)/w,z+d,rgb(i>0?0xe72d3c:0xbc1a36,champagne,stripe)]
     },0xffffff,10);
     smoothJoin(end,19,18,false);
     for(let j=-2;j<=2;j++){
       const h=-len-.018-.008*abs(j);
       const pt=.039*j;
       sweep(p,[[pt,h+.018,-.005],[pt+.008,h-.015,-.011],[1.17*pt,h-.077,.002]],u=>.013+.004*sin(5*u),cream,0,9,6)
     }
   }
   oval(knot,0,0,.011,.146,.113,.088,0xff5345,10,24);
   ring(knot,0,0,.099,.081,.01,honey,3,21).rotation.x=0;
   star(knot,0,0,.097,.071,0xffde6e)
 }
 if(hat===2){
   const wreath=group(body,'Wreath');
   const band=[];
   for(let j=-5;j<=5;j++){
     const x=.132*j,y=h*(.806-.014*j*j),z=shell(x,y);
     band.push([x,y,z+.044]);
     if(abs(j)%2===0){
       const p=on(wreath,x,y,shell,.041);p.rotation.z+=.34*j;
       const l=.151-.006*abs(j);
       const peach=j===0?0xffcc6a:abs(j)===2?0xff7691:0xfff7d3;
       for(let n=0;n<7;n++){
         const a=n*tau/7;
         const o=group(p);o.rotation.z=a;
         const petal=oval(o,0,l*.588,.012,l*.28,l*.54,.033,rgb(peach,0xffffff,.11+.11*cos(n*3)),0,11);
         petal.rotation.set(.18,.27,.057)
       }
       for(let n=0;n<6;n++){
         const a=.41+n*tau/6;
         const o=group(p);o.rotation.z=a;
         oval(o,0,l*.372,.054,l*.186,l*.32,.024,rgb(peach,0xffffda,.337),0,10).rotation.x=.376
       }
       oval(p,0,0,.068,.041,.041,.027,0xe7821b,1,14);
       for(let n=0;n<8;n++){
         const a=n*tau/8;
         oval(p,.035*sin(a),.035*cos(a),.086,.011,.011,.009,honey,0,6)
       }
     }else{
       const p=on(wreath,x,y,shell,.043);
       for(const side of [-1,1])leaf(p,0,-.083,0,.236,.063,side>0?0x489870:0x7bad38,side*.586);
       for(let n=0;n<3;n++)oval(p,.037*(n-1),.024-.029*abs(n-1),.061,.023,.023,.02,0xfff9d5,1,11)
     }
   }
   sweep(wreath,band,.029,0x648c47,0,39,9)
 }
 if(hat===3){
   const p=on(body,.472,.448,shell,.008);
   p.rotation.z-=.426;
   oval(p,-.122,0,-.006,.187,.041,.026,0x993424,1,21);
   oval(p,-.122,0,.014,.181,.029,.014,0xff9790,1,21);
   for(let i=-1;i<2;i++)oval(p,.047*i-.216,.001,.026,.012,.012,.011,champagne,1,8);
   const cut=star(p,0,0,0,.184,0xffb52c);
   cut.rotation.z=-.238;
   star(p,0,0,.058,.131,0xffec73).rotation.z=-.238;
   oval(p,-.043,.038,.096,.025,.011,.008,0xfffcee,2,11).rotation.z=.673;
   const spark=on(body,.284,.526,shell,.017);
   star(spark,0,0,.01,.047,cream,4);
   for(let i=0;i<2;i++)oval(spark,.066+.039*i,-.011-.026*i,.025,.013,.013,.013,honey,1,7)
 }
 if(hat===4){
   // The little cap sits forward of the ears and horns. The navy visor
   // has a curved brim, gilt cord and an enamel wave-and-sun pin.
   const cap=group(body,'Captain',0,h-(bunny?.055:.083),bunny?.379:.329);
   cap.rotation.x=.392;cap.rotation.z=-.104;
   cap.scale.setScalar(bunny?.789:kitten?.854:drake?.819:sprout?.958:.899);
   turn(cap,0,0,0,[[0,-.033],[.392,-.031],[.412,-.011],[.43,.044],[.451,.128],[.458,.173],[.448,.19],[0,.18]],
     0x12234e,1,72);
   turn(cap,0,0,0,[[.419,.151],[.486,.189],[.509,.224],[.512,.251],[.505,.27],[.486,.285],[.41,.307],[.213,.332],[0,.336]],
     0xfff5dc,10,78);
   ring(cap,0,.182,0,.481,.013,0xf3ba65,3,78);
   ring(cap,0,.262,0,.51,.009,0xe4c5aa,0,77);
   ring(cap,0,.008,0,.418,.018,gold,3,78);
   for(let j=0;j<2;j++){
     const b=oval(cap,0,-.029-.009*j,.259,.443-.008*j,.039,.423-.008*j,
       j===0?0x121a42:honey,1,39);
     b.rotation.x=.14
   }
   for(const d of [-1,1]){
     for(let j=0;j<5;j++){
       const a=d*(.22+.14*j);
       const [x,_,z]=center(a,.365,0);
       const t=oval(cap,x,-.032,.261+z,.022,.007,.042,honey,3,12);
       t.rotation.set(.14,a+.445*d,.18)
     }
     oval(cap,.426*d,.097,.109,.033,.043,.033,honey,3,13)
   }
   for(const side of [-1,1]){
     const cord=Array.from({length:52},(_,i)=>{
       const a=-1.309+2.618*i/51;
       return center(a,.456+.006*side*sin(48*a),.052+.036*a*a+.006*side*cos(48*a))
     });
     sweep(cap,cord,.011,side<0?champagne:honey,3,84,6)
   }
   const pin=group(cap,'',0,.152,.458);
   pin.rotation.x=-.118;
   ring(pin,0,0,.009,.104,.012,honey,3,32).rotation.x=0;
   oval(pin,0,0,.004,.098,.098,.019,0x174976,1,19);
   oval(pin,.032,.039,.026,.024,.024,.007,honey,3,12);
   for(let j=0;j<2;j++){
     sweep(pin,[[-.073,.009-.032*j,.029],[-.024,.017-.032*j,.03],[.023,-.011-.032*j,.029],[.07,-.003-.032*j,.026]],
       u=>.004+.008*shape(u),j===0?0xffefbf:0x6debed,0,18,7)
   }
 }

 let fleece;
 function prepareGL(){
   // The fallback and the offline turntable use a mipmapped short-pile
   // sample. Lighting, shape and masks stay the same when WebGPU is lost.
   const edge=128,pixels=new Uint8Array(edge*edge*4);
   let seed=2971,thread=0;
   for(let i=0;i<edge*edge;i++){
     seed=(Math.imul(seed,1664525)+1013904223)>>>0;
     thread=thread*.407+.593*(seed/4294967296-.5);
     const d=232+Math.round(46*thread);
     pixels.set([d,d,d,255],i*4)
   }
   fleece=new T.DataTexture(pixels,edge,edge,T.RGBAFormat);
   fleece.generateMipmaps=true;fleece.anisotropy=2;
   fleece.minFilter=T.LinearMipmapLinearFilter;fleece.magFilter=T.LinearFilter;
   fleece.wrapS=fleece.wrapT=T.RepeatWrapping;fleece.repeat.set(5,3);
   fleece.needsUpdate=true;
   const seen=new Set();
   root.traverse(m=>{
     if(!m.isMesh||m.material.userData.finish!==10||seen.has(m.material))return;
     seen.add(m.material);
     m.material.map=m.material.bumpMap=fleece;
     m.material.bumpScale=.0032;m.material.color.multiplyScalar(255/232);
     m.material.needsUpdate=true
   })
 }
 const fx=group(root,'Delight'),hearts=[],air=[];
 fx.userData.skipShadow=true;
 {
   for(let i=0;i<6;i++){
     const p=group(fx,'Wish'+i);
     star(p,0,0,0,.085+(.01*i),i%2?gold:0xff86aa,4);hearts.push(p)
   }
   if(!volume)for(const i of [-1,1])for(let j=0;j<3;j++){
     const b=group(root,'Air'+i+j);
     air.push([b,i,j]);
     star(b,0,0,0,j%2?.115:.063,0xffedbd,4);
     b.userData.skipShadow=true
   }
 }
 // The five treats are single moving assemblies. Their silhouette and
 // motion still read at the smallest size in a four-up card layout.
 const berry=group(root,'Snack');
 if(sprout){
   const pulp=patch(berry,34,21,(u,v)=>{
     const a=tau*u,f=-cos(v*PI),r=.177*profile(f)*(1+.148*f+.058*cos(5*a));
     return [r*sin(a),.172*f-.054*fade(.82,1,f)**2+.029*fade(-.8,-1,f),r*cos(a),rgb(0xdd2337,0xff7944,.5+.5*f)]
   },0xffffff,1);
   smoothJoin(pulp,34,21,true,true);
   sweep(berry,[[0,.13,0],[0,.19,.01],[.032,.254,0]],.014,0x833e21,0,10,9);
   leaf(berry,.01,.193,.005,.156,.061,0x60bc51,-1.19,.11);
   oval(berry,-.057,.091,.129,.026,.043,.014,0xffd097,1,14).rotation.z=-.62
 }else if(bunny){
   const p=group(berry);p.rotation.z=-.545;
   const carrot=patch(p,26,42,(u,v)=>{
     const a=u*tau,t=pow(v,1.482),r=.146*shape(t,.451)*(1-.051*pow(.5+.5*cos(41*v+.376*sin(a*2)),4));
     const c=rgb(0xf55416,0xffba38,.441+.363*cos(2*a+v)+.098*cos(4*a+8*v));
     return [sin(a)*r,-.226+v*.383,r*cos(a),c]
   },0xffffff,0);
   smoothJoin(carrot,26,42,true,true);
   for(const i of [-1,0,1]){
     leaf(p,0,.137,0,.131+.057*(i===0),.049,i===0?0x349349:0x8fc137,i*.661,.266*i)
   }
 }else if(kitten){
   const p=group(berry);
   p.rotation.z=.159;
   const crust=new T.Shape();
   crust.moveTo(-.196,0);
   crust.bezierCurveTo(-.114,.173,.02,.169,.118,.036);
   crust.bezierCurveTo(.236,.173,.248,.087,.196,0);
   crust.bezierCurveTo(.248,-.087,.236,-.173,.118,-.036);
   crust.bezierCurveTo(.02,-.169,-.114,-.173,-.196,0);
   const geo=new T.ExtrudeGeometry(crust,{depth:.073,curveSegments:9,bevelEnabled:true,bevelSegments:3,bevelThickness:.016,bevelSize:.014});
   mesh(p,geo,0xeb8533,0,0,0,-.037);
   for(const d of [-1,1]){
     const f=group(p);f.rotation.x=d===1?0:PI;
     oval(f,-.094,.018,.057,.024,.024,.011,0x602a1c,1,11);
     for(const i of [-1,0,1]){
       const x=i*.044+.014;
       sweep(f,[[x,-.063,.055],[x+.025,0,.06],[x,.063,.055]],.009,0xffce74,0,10,6)
     }
   }
 }else if(owl){
   const p=group(berry,'',0,0,-.046);
   star(p,0,0,0,.202,0xc97229);
   star(p,0,0,.061,.177,0xffce69);
   star(p,0,0,.121,.106,0xffebaa);
   for(let j=0;j<8;j++){
     const a=j*tau/8;
     oval(p,.089*sin(a),.089*cos(a),.124,.014,.015,.013,j%2?0xe997a8:0x79b6f6,1,7)
   }
 }else{
   oval(berry,0,0,0,.159,.189,.161,0xe4346d,1,26);
   for(let j=0;j<15;j++){
     const a=tau*j*.383,y=.126*sin(1.54*j+.18),r=.146*sqrt(1-(y/.212)**2);
     const p=group(berry,'',...center(a,r,y));
     p.rotation.set(.342,a,.291*sin(j*1.379),'YXZ');
     patch(p,9,4,(u,v)=>{
       const t=(2*v-1),w=.041*shape(u,.56);
       return [w*t,.168*(u-.246),.016+.035*u*u-.46*w*abs(t),rgb(0xb31559,0xb9e742,fade(.353,1,u))]
     },0xffffff,0,true)
   }
 }

 const sleep=group(root,'Dream');
 for(let j=0;j<2;j++){
   const x=.84+j*.137,y=1.79+j*.268,z=.32;
   for(const [a,b] of [[[0,0],[.16,0]],[[.16,0],[0,-.172]],[[0,-.172],[.16,-.172]]])
     stick(sleep,[x+a[0],y+a[1],z],[x+b[0],y+b[1],z],.024,.024,0xfff2d7,0,7)
 }
 let delight=-100,bite=-100,attention=0;
 return {
   fps:25,buddy:pet,prepareGL,
   release(){fleece?.dispose()},
   softShadow:{target:[0,1.13,0],span:2.02},
   sync(st,prev){
     if(st.event&&st.event!==prev.event){delight=view.time;if(st.eventKind===1)bite=delight}
   },
   tap(x=.5){if(!s.asleep){delight=view.time;attention=clamp((x-.5)*1.32,-.44,.44)}},
   draw(t) {
     uniforms.uT.value=t;
     const rest=!!s.asleep,el=t-delight,eat=t-bite,excited=!rest&&el>=0&&el<2.38;
     const feeding=!rest&&eat>=0&&eat<1.26;
     const tg=excited?1-el/2.38:0,pre=tg*fade(0,.132,el);
     const hop=feeding?0:abs(sin(max(0,el-.132)*(bunny?7.2:6.24)))*pre;
     const stretch=sin(t*(rest?1.63:2.37+.098*species));
     const squash=excited&&!feeding?.071*(1-fade(.036,.23,el)):0;
     const tilt=feeding?.16*abs(sin(eat*5.33)):0;
     pet.position.y=.254+hop*(drake?.34:bunny?.351:owl?.18:.271);
     body.position.y=.933+.023*stretch-(rest?.104:0)-squash+.039*hop;
     const narrow=1+.281*squash-.024*hop;
     body.scale.set(narrow,(rest?.866:1)+.021*stretch-squash+.052*hop,narrow);
     const look=rest?.034:.146*sin(.96*t)+.051*sin(1.83*t)+pre*(feeding?.21:attention);
     body.rotation.set(tilt+(rest?.118:.019*sin(t*2.17)),look,
       (rest?.127:sin(t*1.23)*.041)+pre*.182*sin(el*8.54));
     for(const {i,fin,foot} of append){
       const wave=pre*(1.02+.416*sin(el*9.+i*.35));
       fin.rotation.z=i*(rest?-.497:feeding?-.58:.105+sin(t*2.3+i*.37)*.112+wave+(owl?.11*sin(4.1*t):0));
       fin.rotation.y=i*(feeding?-.93:rest?-.28:0);
       foot.rotation.x=.34*hop
     }
     for(const [i,ear] of ears){
       const twitch=pow(max(0,cos(t*1.71+i*1.92)),18)*sin(t*18+i);
       ear.rotation.z=-i*((bunny?.211:owl?.349:.279)+sin(2.73*t+i*.48)*.055+hop*.329+(rest&&bunny?.461:.094*twitch));
       ear.rotation.x=rest?-.32:.035*sin(3.25*t+i*.68)
     }
     for(const [i,w] of wings){
       w.rotation.y=i*((rest?.78:.242)+(.183+.734*pre)*sin(t*4.78+el*1.56));
       w.rotation.z=i*(rest?-.7:.121*sin(t*3.18)+pre*.218)
     }
     const phase=t%4.93;
     const shutter=.033+.967*fade(.036,.146,abs(phase-2.691));
     for(const eye of eyes)eye.scale.y=shutter;
     const smileNow=excited&&((!feeding&&el>.16&&el<.765)||(el>.867&&el<1.324));
     const blink=rest||shutter<.177;
     pupils.visible=!blink&&!smileNow;closed.visible=blink&&!smileNow;smile.visible=smileNow;
     mouth.visible=!excited;joy.visible=excited;
     joy.scale.y=feeding?.824+.294*abs(sin(13.*eat)):1;
     tuft.rotation.z=sin(2.8*t)*.121+pre*sin(12.*el)*.426-(rest?.34:0);
     tail.rotation.z=sin((kitten?3.17:2.68)*t)*(rest?.073:.187+.389*pre);
     tail.rotation.y=.152*sin(t*2.26);
     fx.visible=excited;sleep.visible=rest;
     sleep.position.y=.043*sin(2.91*t);
     for(let i=0;i<hearts.length;i++){
       const q=(el*.75+i*.162)%1,a=.89+i*2.4,r=1.02+.49*q;
       const p=hearts[i];p.position.set(r*sin(a),1.14+q*1.49,.44+.3*cos(a));p.rotation.z=q*2;p.scale.setScalar(max(.001,tg*1.2*sin(PI*q)))
     }
     berry.visible=feeding&&eat<1.06;
     if(berry.visible){
       const v=fade(0,.91,eat),scale=bodyScale;
       berry.position.set(.782*(1-v)+look*scale*v,.632+(.73*scale-.339)*v+.233*sin(v*PI),1.32-.46*v);
       berry.scale.setScalar(max(.01,1-fade(.68,1.06,eat)));berry.rotation.z=3.78*(1-v)
     }

     const distance=(bunny?5.52:5.29)+.21*abs(sin(view.yaw))+.36*abs(view.pitch)+pre*(bunny?.475:.248);
     uniforms.aspect.value=view.aspect;
     const aim=(bunny?1.248:1.151)+.099*pre;
     orbit([0,aim,0],distance/min(1,view.aspect*1.09)/view.zoom,view.yaw+.115,.132+view.pitch*.78,36);
     // Keep the decorative twinkles behind the figure through a full
     // camera orbit. They are part of the panel background only.
     for(const [spark,side,j] of air){
       const q=side*2.31+t*.819+j*2.717;
       spark.position.set(side*(1.476+.208*j)*clamp(view.aspect,.826,1.181),-.374+.527*j+.058*sin(q),-.91)
         .applyQuaternion(k.camera.quaternion);
       spark.position.y+=aim;
       spark.quaternion.copy(k.camera.quaternion);
       spark.rotateZ(.164*sin(q));
       spark.scale.setScalar(.837+.224*sin(2.13*q))
     }
   }
 }
};
