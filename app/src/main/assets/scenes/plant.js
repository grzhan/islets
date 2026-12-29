
// A plaited Pachira in a ceramic pot and a separate windswept bonsai.
// Stems and compound leaves grow from the same branch tips in both renderers.
scenes[109]=scenes[113]=function(k){
 const {T,root,scene,volume,state:s,view,rnd,PI,tau,cos,sin,abs,max,min,clamp,pow,vec,color,rgb,
   group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,lights,dir,backdrop,shade,orbit}=k;
 const pot=s.pot||0,season=s.season||0;
 const jade=[0x1f8779,0xedded1,0xae3633,0x244b78][pot],rim=0xe0af58,rose=0xcf2826;
 const clay=volume?0x465867:jade;
 const soil=0x493323,wood=0x714736;
 const leaves=volume?[[0x28523a,0x84bd53,0xc6d970],[0x6f2122,0xe65e29,0xffae2f],[0xa75466,0xe8839b,0xffdac7]][season]:[0x125e44,0x42a44b,0xbcd74e];
 const base=group(root,'Planter'),foliage=[],coins=[],drops=[],shoots=[];
 const u={uT:{value:0},aspect:{value:2}};
 lights(.95,0xfff7d4,0xf6b8a0);
 dir(0xffebad,1.56,-3,2,-1);
 scene.background=color(0xf0d4a6);
 backdrop(`
   void main(){
     vec2 p=vUv-.5;
     float t=uT*.39;
     vec3 wall=mix(vec3(.973,.826,.61),vec3(.475,.67,.625),smoothstep(.16,1.,vUv.y));
     float sun=length(vec2((p.x+.312)*aspect,p.y-.108));
     wall+=vec3(.36,.212,.065)*exp(-1.82*sun);
     wall=mix(wall,vec3(1.,.967,.787),1.-smoothstep(.151,.155,sun));
     for(int i=0;i<3;i++){
       float j=float(i),h=.287-.087*j+.074*sin(11.*p.x+j)+.069*cos(p.x*15.+j*3.)+.021*sin(p.x*37.+j);
       wall=mix(wall,vec3(.173,.425,.381)+(.162-.034*j),.29*(1.-smoothstep(h-.017,h+.016,vUv.y)));
     }
     float frame=abs(p.x);
     wall*=.96-.24*smoothstep(.454,.49,frame);
     float flare=sin(vUv.x*84.+sin(vUv.y*3.+t*.2));
     wall+=.018*max(0.,flare)*vUv.y;
     gl_FragColor=vec4(wall,1.);
   }
 `,u);
 if(!volume){
   // A wooden sill, a row of slats, and a small out-of-focus bamboo screen.
   const table=group(root,'Stand');
   cyl(table,0,-.095,0,1.525,1.494,.139,0x82482e,1,46);
   ring(table,0,-.054,0,1.505,.026,0xf3c076,3,48);
   cyl(table,0,-.021,0,1.346,1.41,.062,0xb7763f,0,42);
   box(table,0,-.267,0,22,.22,7.8,0xd3a161);
   for(let i=-4;i<=4;i++){
     box(table,0,-.156,.88*i,21,.053,.87,i%2?0xb87b40:0xbf8756);
     for(let j=0;j<8;j++)box(table,(rnd()-.5)*9,-.128,.88*i+rnd()*.71-.355,1.36+rnd()*4,.003,.009,0xa16b41)
   }
   for(const d of [-1,1])for(let j=0;j<4;j++){
     const x=d*(4.87+j*.317);
     box(table,x,2.74,-3.31,.101,6.13,.142,0x623a2d);
     if(j===0)box(table,x,2.74,-3.345,.282,6.13,.135,0x77472e)
   }
   for(let i=0;i<5;i++){
     const p=rock(table,3.67-.023*i,.011+i*.191,.38,.522-i*.073,.134-i*.005,.341-i*.023,[0x897263,0xb39b70,0x706966][i%3],1);
     p.rotation.y=i*.997
   }
   shade(root,0,.015,.01,2.69,2.37,.52);
   shade(root,0,-.122,.12,5.1,3.62,.42)
 }
 function vase(points,c){
   const geom=new T.LatheGeometry(points.map(([x,y])=>new T.Vector2(x,y)),48);
   return mesh(base,geom,c,1)
 }
 if(volume){
   vase([[.03,.083],[1.032,.083],[1.18,.129],[1.322,.292],[1.377,.481],[1.362,.532],[1.264,.528],[1.2,.414]],clay);
   for(const y of [.138,.483])ring(base,0,y,0,y<.2?1.146:1.36,.029,rim,3,40);
   cyl(base,0,.463,0,1.27,1.18,.063,soil,0,38);
   for(let i=0;i<3;i++){
     const a=tau*i/3;oval(base,.833*sin(a),.085,.833*cos(a),.191,.091,.184,clay,1,12)
   }
 }else{
   vase([[.016,.041],[.596,.042],[.626,.141],[.768,.213],[.857,.417],[.864,.567],[.806,.762],[.893,.843],[.902,.934],[.774,.944],[.744,.797]],jade);
   for(const [y,r,w] of [[.085,.607,.041],[.231,.769,.017],[.753,.8,.023],[.814,.858,.024],[.925,.896,.026]]){
     ring(base,0,y,0,r,w,rim,3,56)
   }
   cyl(base,0,.838,0,.779,.731,.041,soil,0,40);
   // Inlay of gilded cloud scrolls on the belly of the pot.
   for(let n=0;n<8;n++){
     const p=group(base);p.rotation.y=n*PI/4;
     for(let j=0;j<3;j++){
       const b=ring(p,(j-1)*.127,.441+(j===1?.094:.01),.843,j===1?.116:.076,.012,rim,3,16,4);
       b.rotation.x=0
     }
     arc(p,[[-.258,.374,.815],[-.13,.349,.834],[.111,.367,.834],[.256,.419,.806]],.012,rim,3,9,4)
   }
 }
 const y0=volume?.491:.861;
 for(let i=0;i<57;i++){
   const a=i*2.399,r=Math.sqrt(rnd())*(volume?1.111:.695);
   const d=.046+rnd()*(volume?.204:.085);
   const c=i%6===0?0x988572:i%3?0x6f993f:0x91b04d;
   rock(base,sin(a)*r,y0,cos(a)*r,d,d*(volume?.67:.57),d,c)
 }
 function path(parent,pts,r,c){
   const curve=new T.CatmullRomCurve3(pts.map(p=>vec(...p)));
   const geo=new T.TubeGeometry(curve,22,1,10,false);
   const pos=geo.attributes.position;
   for(let j=0;j<pos.count;j++){
     const t=Math.floor(j/11)/22,center=curve.getPointAt(t);
     const q=vec().fromBufferAttribute(pos,j).sub(center);
     q.multiplyScalar((r[0]+(r[1]-r[0])*t)*(1+.037*sin(t*21.3+q.x*4.3))).add(center);
     pos.setXYZ(j,q.x,q.y,q.z)
   }
   geo.computeVertexNormals();mesh(parent,geo,c,0)
 }
 function leaflet(parent,a,l,w,hue,tip){
   const blade=group(parent);
   blade.rotation.set(.14+rnd()*.36,a,(rnd()-.5)*.49,'YXZ');
   const c=rgb(leaves[0],leaves[1],hue);
   patch(blade,volume?5:8,volume?2:4,(u,v)=>{
     const margin=sin(PI*u**1.21)**.779*w;
     const bend=sin(PI*u)*.177*l-u*u*tip;
     const tone=rgb(c,leaves[2],.167*u+.28*hue*hue+.12*(1-abs(2*v-1)));
     return [(2*v-1)*margin,bend+margin*.29*cos(PI*2*(v-.5)),u*l,tone]
   },0xffffff,0);
   if(!volume){
     const mid=u=>[0,sin(PI*u)*.177*l-u*u*tip+sin(PI*u**1.21)**.779*w*.29+.0023,u*l];
     arc(blade,[mid(0),mid(.22),mid(.47),mid(.69),mid(.92)],.0045,rgb(c,0xf7e887,.47),0,8,3)
   }
 }
 function crown(x,y,z,span,i,small=false){
   const p=group(root,(small?'Sprig':'Crown')+i,x,y,z);
   if(small)shoots.push(p);else foliage.push(p);
   if(volume){
     const count=19;
     for(let j=0;j<count;j++){
       const a=j*2.39,r=Math.sqrt((j+.15)/count),h=span*(.284-.246*r*r);
       const l=group(p,'',r*sin(a)*span,h+.07*rnd(),r*cos(a)*span*.84);
       const tint=rgb(leaves[0],leaves[1],.32+rnd()*.59);
       rock(l,0,0,0,.193,.104,.182,tint);
       for(let q=0;q<3;q++)leaflet(l,2.1*q+j,.191+.146*rnd(),.083,.61+.368*rnd(),.05)
     }
   }else{
     const hue=.242+rnd()*.611;
     for(let j=0;j<5;j++)leaflet(p,i*1.67+j*tau/5,span*(.734+.336*rnd()),span*(.154+.041*rnd()),clamp(hue+.191*rnd()),span*(.04+rnd()*.29))
   }
 }

 function pendant(x,y,z,i,len){
   const p=group(root,'Charm'+i,x,y,z);coins.push(p);
   cyl(p,0,-len*.5,0,.011,.011,len,rose,0,7);
   oval(p,0,-len+.058,0,.041,.039,.041,rose,1,10);
   const m=group(p,'',0,-len-.087,0);m.rotation.y=.53*sin(i);
   const sh=new T.Shape();sh.absarc(0,0,.119,0,tau);
   const hole=new T.Path();hole.moveTo(-.037,-.037);hole.lineTo(-.037,.037);hole.lineTo(.037,.037);hole.lineTo(.037,-.037);hole.closePath();
   sh.holes.push(hole);
   mesh(m,new T.ExtrudeGeometry(sh,{depth:.013,bevelSize:.003,bevelThickness:.004,bevelSegments:1,curveSegments:11}),0xfabc49,3);
   ring(m,0,0,.017,.11,.007,0xffdd79,3,20,4).rotation.x=0;
   oval(p,0,-len-.231,0,.039,.037,.041,0xad1623,1,8);
   for(let n=0;n<5;n++)stick(p,[0,-len-.221,0],[(n-2)*.022,-len-.383+rnd()*.037,sin(n)*.019],.009,.016,rose,0,5)
 }
 if(volume){
   // A gnarled trunk, exposed roots, and long, asymmetrical side boughs.
   const stem=[[0,.478,0],[.191,.737,.051],[.347,.98,.008],[.123,1.236,.024],[-.294,1.492,.074],[-.411,1.764,.023],[-.249,2.063,.011],[.143,2.292,0],[.206,2.567,-.092]];
   path(base,stem,[.244,.069],wood);
   const branches=[
     [2,[.876,1.257,.049],[1.379,1.37,.065],.551],
     [4,[-.826,1.617,-.045],[-1.296,1.698,-.043],.622],
     [5,[-.712,1.854,.472],[-.898,1.948,.847],.442],
     [5,[.287,1.848,-.479],[.938,2.07,-.631],.639],
     [6,[.147,2.113,.432],[.58,2.235,.634],.472],
     [7,[-.281,2.351,-.471],[-.635,2.436,-.52],.521],
     [7,[-.346,2.441,.263],[-.522,2.401,.397],.371],
     [7,[.28,2.543,.034],[.181,2.786,.046],.613]
   ];
   branches.forEach(([i,mid,p,span],n)=>{path(base,[stem[i],mid,p],[.102,.036],wood);crown(...p,span,n)});
   for(let i=0;i<8;i++){
     const a=i*tau/8;
     path(base,[[.14,.72,.01],[.317*sin(a),.577,.317*cos(a)],[.801*sin(a),.482,.801*cos(a)]],[.113,.029],wood)
   }
   for(let i=0;i<5;i++)rock(base,-.76+.31*sin(i*2),.539,.47+.289*cos(i*2),.24,.151+.284*rnd(),.223,0x687073,1);
   foliage.forEach((c,i)=>{
     for(let j=0;j<4;j++)oval(c,.29*sin(j*2.31),.149+rnd()*.087,.293*cos(j*2.31),.049,.053,.05,season===0?0xf69542:0xffedd3,0,9)
   })
 }else{
   // Interleaving stems taper into a fan of palmate leaves.
   for(let n=0;n<4;n++){
     const pts=[];
     for(let i=0;i<=16;i++){
       const t=i/16,a=n*PI*.5+t*5.98,r=.145+.134*pow(1-t,5)+.324*pow(t,6);
       pts.push([r*sin(a),.858+t*1.817,r*cos(a)])
     }
     path(base,pts,[.134,.061],[0x865535,0x996541,0x694930,0xb3814c][n]);
     oval(base,...pts[0],.152,.203,.163,0x795032,0,14)
   }
   for(let i=0;i<3;i++)ring(base,0,1.79+i*.052,0,.248,.034,i===1?0xffb335:rose,1,23);
   for(const d of [-1,1]){
     arc(base,[[0,1.84,.262],[.22*d,1.98,.251],[.36*d,1.866,.281],[.163*d,1.799,.278],[0,1.84,.262]],.031,rose,1,18);
     arc(base,[[0,1.83,.271],[.122*d,1.673,.268],[.213*d,1.445,.226]],.038,rose,0,10)
   }
   oval(base,0,1.84,.29,.087,.099,.064,0xffb03c,3,14);
   for(let i=0;i<24;i++){
     const a=i*2.4;
     const tier=i<10?0:i<18?1:2;
     const d=[1.123,.889,.438][tier]*(.73+.31*rnd());
     const point=[d*sin(a),2.601+.489*tier+.144*cos(a*3.96)+.17*rnd(),d*cos(a)];
     const stem=[.186*sin(a),1.953+tier*.149+.28*rnd(),.186*cos(a)];
     path(base,[stem,[point[0]*.667,point[1]-.236,point[2]*.707],point],[.036+.016*rnd(),.012],tier===0?0x6a6436:0x688541);
     crown(...point,.667+.237*rnd(),i);
     if([0,1,2,4,6].includes(i))pendant(...point,i,.442+rnd()*.177)
   }
   for(let i=0;i<6;i++){
     const a=i*2.39;
     const point=[.324*sin(a),3.69+.132*sin(i),.355*cos(a)];
     crown(...point,.585,i,true)
   }
 }
 const pour=group(root,'Rain');
 for(let i=0;i<(volume?17:33);i++){
   const p=group(pour,'Drop'+i);
   oval(p,0,0,0,.032,.083,.032,i%3?0x76e0ff:0xf2ffff,1,9);
   oval(p,.009,.039,.029,.01,.023,.009,0xffffff,2,6);
   drops.push(p)
 }
 const ripple=group(root,'Moisture',0,y0+.083,0);
 ring(ripple,0,0,0,.541,.017,0xccf9ff,2,32,5);
 let last=-30;
 return {
   fps:20,
   sync(st,old){if(st.event&&st.event!==old.event)last=view.time},
   tap(){last=view.time},
   draw(t){
     u.uT.value=t;u.aspect.value=view.aspect;
     const age=t-last,burst=clamp(1.-age/3.14);
     const thirst=clamp((47-(s.water??68))/47);
     for(const [i,p] of foliage.entries()){
       p.rotation.x=.043*sin(.92*t+i)+.123*burst*sin(5.33*t+i);
       p.rotation.z=.044*cos(t*1.21+i*2.91)+.17*thirst*sin(i)+.068*burst;
       const scale=1-.181*thirst+.076*burst*sin(age*5.86+i*.31);
       p.scale.setScalar(scale)
     }
     for(const [i,p] of shoots.entries()){
       const amount=clamp((s.growth||0)-i,0,1);
       p.visible=amount>.01;p.scale.setScalar(.668*amount*(1+burst*.21));
       p.rotation.z=.074*sin(t*2.39+i)
     }
     for(const [i,c] of coins.entries()){
       c.rotation.z=(.124+.261*burst)*sin(2.1*t+i);
       c.rotation.y=.43*sin(.814*t+i)
     }
     pour.visible=age>=0&&age<2.8;
     for(let i=0;i<drops.length;i++){
       const p=drops[i],q=(age-i*.049)*1.26;
       p.visible=q>=0&&q<1;
       if(!p.visible)continue;
       const a=i*2.374,r=.573+.141*sin(2.19*i);
       p.position.set(.48*(1.-q)+r*sin(a),y0+.2+(volume?3.03:3.25)*(1.-q*q),r*cos(a)+.66);
       p.scale.setScalar(.42+.92*sin(q*PI)**.56)
     }
     ripple.visible=age>.65&&age<2.99;
     ripple.scale.setScalar(.56+((age+.22)*1.72)%1.01);
     if(volume)orbit([0,1.378,0],max(5.87,6.81/view.aspect),view.yaw+.19,.214+view.pitch*.71,38);
     else orbit([0,1.91,0],max(7.71,7.796/view.aspect),view.yaw+.06,.142+view.pitch*.47,32)
   }
 }
};
