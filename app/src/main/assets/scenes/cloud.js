// The lighthouse keeper's weather glass. All distances are in model
// space. The PICO version runs off the active city or an offline preset.
scenes[115]=function(k){
 const {T,scene,root,state:s,view,rnd,PI,tau,sin,cos,abs,sqrt,pow,min,max,clamp,vec,color,rgb,
   group,mesh,oval,cyl,box,turn,sweep,ring,stick,arc,patch,smoothJoin,rock,lights,dir,orbit}=k;
 lights(.909,0xc8efff,0xf6a564);
 dir(0xffe3a1,1.213,-3,2,-4);
 scene.background=color(0x19344e);
 const base=group(root,'Bottle'),ice=group(root,'Snowcap');
 const brass=0xe2a03f,gilt=0xffd781,bronze=0xbf7436,blue=0x0c5563,ink=0x123144,red=0xd93f28,
   cream=0xffefd2,wood=0x77412b,dark=0x422530;
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 const pos=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const sq=x=>x*x,dist=(x,z)=>sqrt(x*x+z*z);
 const bell=(u,ex=.67)=>pow(max(0,sin(u*PI)),ex);
 const frac=x=>x-Math.floor(x),joint=x=>abs(frac(x+.5)-.5);
 const grain=(x,y)=>frac(sin(x*54.8731+y*12.061)*27371.85913);
 const glass=(opacity,glow=false)=>{
   const m=new T.MeshPhongMaterial({color:0xffffff,shininess:104,specular:0xd2f7ff,
     transparent:true,opacity,depthWrite:false,side:T.DoubleSide});
   m.userData.finish=glow?2:1;return m
 };
 function pipe(g,x,y,z,r,d,c=brass,n=72){return ring(g,x,y,z,r,d,c,3,n,8)}
 function board(g,x,y,z,w,h,d,c,r=.003){return box(g,x,y,z,w,h,d,c,0,r,1)}
 // Blue enamel over a machined bronze base, with inlaid compass points.
 turn(base,0,0,0,[[0,.016],[.936,.016],[.991,.027],[1.052,.046],[1.101,.079],[1.109,.106],
   [1.087,.132],[1.058,.146],[1.046,.178],[1.056,.249],[1.102,.277],[1.136,.302],[1.139,.347],
   [1.128,.366],[.966,.363],[.938,.346],[0,.346]],ink,1,112);
 turn(base,0,0,0,[[1.042,.132],[1.068,.146],[1.072,.198],[1.068,.255],[1.051,.266]],blue,1,106);
 for(const [r,y,t,c] of [[1.042,.046,.024,bronze],[1.098,.083,.015,brass],[1.091,.133,.009,gilt],
   [1.073,.151,.013,brass],[1.068,.241,.009,brass],[1.107,.277,.019,bronze],
   [1.141,.319,.016,brass],[1.127,.36,.011,gilt]])pipe(base,0,y,0,r,t,c,112);
 for(let j=0;j<72;j++){
   const a=j*tau/72,heavy=j%6===0;
   const tick=board(base,...pos(a,1.071,.208),heavy?.017:.009,heavy?.057:.026,.011,heavy?gilt:bronze,0);
   tick.rotation.y=a
 }
 function compass(g,r){
   const h=group(g);h.scale.setScalar(r);
   for(let i=0;i<8;i++){
     const q=group(h);q.rotation.z=tau*i/8;
     const l=i%2?.648:1;
     for(const d of [-1,1]){
       patch(q,5,2,(u,v)=>{
         const w=(1-u)*v;
         return [.152*w*d,u*l,.14*(1.-u)*(1.-v),rgb(d>0?0xffe58d:0xbd6129,0xffcb55,u)]
       },0xffffff,3,d>0)
     }
   }
   pipe(h,0,0,0,.753,.031,brass,35).rotation.x=0;
   oval(h,0,0,.137,.073,.073,.072,0xf6ffca,3,11)
 }
 for(let i=0;i<4;i++){
   const p=group(base);p.rotation.y=i*PI/2;
   cyl(p,0,.203,1.089,.142,.142,.046,brass,3,39,.012).rotation.x=PI/2;
   cyl(p,0,.203,1.11,.119,.119,.017,ink,1,39,.006).rotation.x=PI/2;
   const star=group(p,'',0,.203,1.124);
   compass(star,.124)
 }
 // Biaxially curved bottle. Pigment and transparency increase along the
 // rolled foot and the neck. A narrow second surface is visible at the lip.
 const contour=[[.967,.318],[1.098,.356],[1.176,.437],[1.225,.553],[1.256,.869],[1.268,1.284],
   [1.263,1.824],[1.217,2.194],[1.121,2.426],[.946,2.622],[.72,2.756],[.518,2.857],
   [.423,2.96],[.401,3.024],[.406,3.188]];
 const profile=new T.CatmullRomCurve3(contour.map(([r,y])=>vec(r,y,0)));
 const curve=profile.getSpacedPoints(160);
 const body=(a,t,offset=0)=>{
   const n=clamp(t)*160,i=min(159,Math.floor(n)),q=n-i;
   const r=curve[i].x*(1-q)+curve[i+1].x*q+offset;
   const y=curve[i].y*(1-q)+curve[i+1].y*q;
   return pos(a,r,y)
 };
 const glaze=patch(root,160,72,(u,v)=>{
   const a=tau*u,[x,y,z]=body(a,v);
   const bend=.69*fade(.812,.996,v)+.714*fade(.121,0,v);
   const horizon=sq(sin(a+.02));
   const f=.5+.5*sin(7*a+.331*y);
   const tone=rgb(0x209aa8,0xbaf5fe,.426+.314*f+.178*v);
   const gloss=.303*pow(horizon,5)+.139*pow(.5+.5*cos(5*a+.38*y),6);
   const fog=.049+.067*v*v+.013*f;
   return [x,y,z,tone,clamp(fog+gloss+.393*bend)]
 },glass(.463));
 smoothJoin(glaze,160,72);glaze.renderOrder=5;
 for(const [r,y,t,a] of [[1.142,.409,.018,.573],[1.201,.491,.011,.429],[1.178,.466,.013,.41],
   [1.207,.552,.019,.258],[1.207,.507,.007,.666],[.412,3.001,.012,.609]]){
   const m=glass(a);m.color.set(0x89e2ec);
   const p=ring(root,0,y,0,r,t,m,1,97,9);p.renderOrder=6
 }
 // Wide soft reflections with a sharp rim and a short secondary glint,
 // painted into the curved surface for headsets with no refraction shader.
 function gleam(a,start,end,w,alpha,bow,edge){
   const path=patch(root,37,8,(u,v)=>{
     const t=start+(end-start)*u;
     const q=a+(v-.5)*w*bell(u,.317)+bow*sin(PI*u)+.061*(u-.5);
     const strength=(edge?.944:.643)*bell(u,.488)*bell(v,edge?.29:1.926);
     const c=rgb(0x74becb,0xdfffff,.681+.236*sin(u*4.13));
     return [...body(q,t,.005),c,strength]
   },glass(alpha,true));
   path.renderOrder=8
 }
 for(const [a,b,c,d] of [[-1.11,.124,.849,.158],[1.314,.165,.819,.135],
   [2.464,.244,.884,.099],[-2.637,.077,.812,.104]]){
   const wav=a>0?.096:-.134;
   gleam(a,b,c,d,.571,wav,false);
   gleam(a+.014,b+.029,c-.037,.029,.621,wav,true);
   gleam(a-.119,c-.293,c-.019,.063,.76,wav*.494,true);
   gleam(a-.157,c-.187,c-.043,.016,.591,wav*.338,true);
   gleam(a+.096,b,b+.13,.027,.726,wav*.56,true)
 }
 for(const [a,v,w,t] of [[.84,.666,.461,.026],[-.54,.812,.737,.031],[-.16,.851,.322,.014],
   [1.319,.064,1.23,.013],[-1.061,.053,1.08,.012],[2.184,.814,.391,.029]]){
   patch(root,33,5,(u,s)=>[...body(a+w*(u-.5),v+(s-.5)*t*bell(u,.443)+.031*sq(u-.5),.009),
     0xe7fffd,bell(u,.59)*bell(s)],glass(.507,true)).renderOrder=8
 }
 // Thick glass collar below a porous, gently tapered cork plug.
 const collar=[[.39,3.026],[.421,3.072],[.473,3.113],[.486,3.156],[.486,3.218],[.476,3.259],[.446,3.281],
   [.388,3.292],[.354,3.28],[.349,3.215],[.352,3.12],[.37,3.053]];
 const neck=patch(root,88,collar.length-1,(u,v,i,j)=>{
   const [r,y]=collar[j],a=tau*u;
   const stripe=pow(.5+.5*cos(5*a+.62),7.);
   const c=rgb(0x14909b,0xe6fff7,.232+.346*v+.268*stripe+.126*cos(v*14.3));
   return [...pos(a,r,y),c,.437+.335*stripe+.193*cos(v*12.55)]
 },glass(.839));
 smoothJoin(neck,88,collar.length-1);
 for(const [y,r,t] of [[3.136,.481,.017],[3.261,.466,.014],[3.281,.415,.011]]){
   const m=glass(.48);m.color.set(0xa8eff0);ring(root,0,y,0,r,t,m,1,78,8)
 }
 const seal=patch(base,84,17,(u,v)=>{
   const a=u*tau,r=.343+v*.029+.003*rnd()-.027*fade(.921,1,v);
   const p=.36+.286*rnd()+.066*cos(7*a+v)+.099*v;
   return [...pos(a,r,3.082+.367*v),rgb(0x71401e,0xeeb264,p)]
 },0xffffff);
 smoothJoin(seal,84,17);
 k.etch(seal,6,(u,v,x,y)=>{
   const a=sin(28*tau*u+7*v)*cos(69*v+9*u)+.429*cos(29*tau*u+32*v);
   const pit=grain(Math.floor(x/4),Math.floor(y/2));
   return .987+.135*a+.164*(grain(x,y)-.5)-.503*fade(.902,1.,pit)
 });
 for(let i=0;i<83;i++){
   const a=tau*rnd(),y=3.295+.133*rnd();
   const pore=oval(base,...pos(a,.362,y),.004+.011*rnd(),.003+.004*rnd(),.009,0x794321,0,6);
   pore.rotation.y=a
 }
 cyl(base,0,3.447,0,.354,.349,.027,0xcf914f,0,56,.009);
 pipe(base,0,3.426,0,.368,.009,brass);
 cyl(base,0,3.467,0,.256,.272,.027,blue,1,42,.009);
 pipe(base,0,3.48,0,.246,.011,gilt);
 for(const [r,y,t,c] of [[.427,2.976,.035,0x804120],[.411,3.026,.026,0xa55f2b],[.431,3.068,.021,brass]]){
   ring(base,0,y,0,r,t,c,0,64,9)
 }
 // Two intertwined strands bind the neck.
 for(let j=0;j<2;j++){
   const points=Array.from({length:121},(_,i)=>{
     const a=tau*i/120;
     return pos(a,.441+.011*cos(27*a+PI*j),3.017+.012*sin(27*a+PI*j))
   });
   const twine=sweep(base,points,.013,j?0xd8a457:0xb87937,0,248,7);
   k.etch(twine,3,(u,v)=>1+.134*cos(164*tau*u+3*tau*v))
 }
 const tie=group(base,'',0,2.955,.464);
 ring(tie,0,0,0,.043,.012,brass,3,23).rotation.x=0;
 const brooch=group(tie,'',0,-.159,.13);brooch.rotation.x=-.611;
 cyl(brooch,0,0,0,.122,.122,.036,brass,3,39,.011).rotation.x=PI/2;
 cyl(brooch,0,0,.018,.103,.103,.014,blue,1,39,.004).rotation.x=PI/2;
 const badge=group(brooch,'',0,0,.028);compass(badge,.107);
 stick(tie,[0,-.032,0],[0,-.128,.111],.009,.011,gilt,3,9);
 // A fixed rose under the moving weathercock. Each glyph is made of
 // short brass strokes over enamel so the GLB can render it without fonts.
 const compassRing=group(base,'',0,3.557,0);
 turn(compassRing,0,0,0,[[.197,.011],[.197,-.014],[.209,-.019],[.296,-.019],
   [.303,-.012],[.303,.006],[.296,.012],[.201,.012],[.197,.011]],ink,1,72);
 pipe(compassRing,0,.01,0,.303,.005,gilt,72);
 pipe(compassRing,0,.011,0,.196,.005,brass,64);
 const letters=[
   [[-.018,.024],[-.018,-.024],[.018,.024],[.018,-.024]],
   [[.017,-.024],[-.017,-.024],[-.017,0],[.012,0],[-.017,0],[-.017,.024],[.017,.024]],
   [[.017,-.024],[-.011,-.024],[-.017,-.018],[-.017,-.006],[-.011,0],[.011,0],[.017,.006],[.017,.018],[.011,.024],[-.017,.024]],
   [[-.023,-.024],[-.015,.024],[0,0],[.014,.024],[.023,-.024]]
 ];
 for(let j=0;j<4;j++){
   const a=j*PI*.5,X=.249*sin(a),Z=-.249*cos(a);
   const tone=j?gilt:0x60dae8;
   stick(compassRing,[0,0,0],[X,-.001,Z],.009,.006,brass,3,8);
   const p=letters[j].map(([x,z])=>[x+X,.016,z+Z]);
   for(let q=1;q<p.length;q++)stick(compassRing,p[q-1],p[q],.0039,.0039,tone,j?3:2,6);
   if(!j)cyl(compassRing,X,.021,Z-.041,.006,.009,.008,0x6feaff,2,9)
 }
 for(let j=0;j<64;j++){
   const a=j*tau/64;
   if(Math.abs(sin(2*a))<.357)continue;
   const tick=board(compassRing,...pos(a,.277,.015),j%4?.004:.008,.004,j%4?.018:.032,j%4?bronze:gilt,.001);
   tick.rotation.y=a
 }
 // Rotating, counterweighted wind vane on a turned brass spindle.
 const vane=group(root,'WeatherVane',0,3.466,0);
 turn(vane,0,0,0,[[0,.018],[.132,.018],[.136,.033],[.109,.054],[.052,.074],[.044,.113],
   [.019,.136],[.015,.374],[.021,.407],[0,.425]],brass,3,34);
 oval(vane,0,.402,0,.042,.057,.042,gilt,3,18);
 stick(vane,[-.391,.253,0],[.274,.253,0],.016,.016,brass,3,9);
 oval(vane,0,.253,0,.056,.056,.056,blue,1,21);
 pipe(vane,0,.253,0,.056,.01,gilt,24).rotation.x=0;
 const arrow=new T.Shape();
 arrow.moveTo(.229,.354);arrow.lineTo(.436,.253);arrow.lineTo(.229,.152);arrow.lineTo(.266,.249);arrow.closePath();
 mesh(vane,new T.ExtrudeGeometry(arrow,{depth:.024,bevelSize:.006,bevelThickness:.007,bevelSegments:2}),gilt,3,0,0,-.012);
 // An intersecting horizontal dart keeps the arrowhead readable even
 // when a northerly wind turns the upright fin edge-on.
 const pointer=group(vane,'',0,.253,0);
 pointer.rotation.x=PI*.5;
 mesh(pointer,new T.ExtrudeGeometry(arrow,{depth:.016,bevelSize:.003,bevelThickness:.003,bevelSegments:2}),brass,3,0,-.253,-.008);
 oval(vane,.426,.253,0,.018,.016,.016,0x66d7dc,2,9);
 for(let j=0;j<3;j++)for(let d of [-1,1]){
   const a=-.197-.079*j;
   const feather=board(vane,a,.253+.043*d,0,.048,.122,.028,j%2?bronze:brass,.008);
   feather.rotation.z=.591*d
 }

 // The little bay. Its shoreline is the intersection of a rising headland
 // and the water surface. A narrow strip of ochre pebbles follows the cut.
 const island=group(root,'Headland');
 const seaLevel=.591;
 function shore(x,z){
   const inlet=.389+.187*sin(3.757*x+.451)-.039*sin(9.2*x+1.38);
   const divide=-z+inlet-.477*x-.241;
   const peninsula=1.-fade(.293,.846,dist(x+.469,z-.151));
   const exposure=max(divide,peninsula-.49);
   const lifted=.764+.052*sin(5.39*x+3.22*z)+.022*cos(z*12.4)+.084*fade(.417,-.938,z);
   const r=dist(x,z);
   return .452+(lifted-.452)*fade(-.266,.219,exposure)*(1.-.691*fade(.895,1.143,r))
 }
 const coast=patch(island,158,55,(u,v)=>{
   const a=u*tau,r=1.134*sqrt(v),x=sin(a)*r,z=cos(a)*r;
   const h=shore(x,z);
   const moss=rgb(0x295632,0x8ab842,.49+.158*sin(11.726*x-3.681*z)+.117*cos(29.74*x+11.412*z)+.12*rnd());
   const c=rgb(0xbba473,moss,fade(.635,.728,h));
   return [x,h,z,c]
 },0xffffff,0,true);
 smoothJoin(coast,158,55);
 k.etch(coast,3,(u,v,x,y)=>{
   const X=sqrt(v)*sin(tau*u),Z=sqrt(v)*cos(tau*u);
   return .992+.167*(grain(x,y)-.5)+.093*sin(88*X+13*Z)*cos(71*Z+2*sin(84*X))+.054*sin(31*X-72*Z)
 });
 // A closed meniscus follows the actual glass curve. Both faces use
 // the same boundary points. Waves die out at the narrow curved lip.
 function inside(y){
   let j=1;
   while(j<160&&curve[j].y<y)j++;
   const a=curve[j-1],b=curve[j];
   return a.x+(b.x-a.x)*clamp((y-a.y)/(b.y-a.y))-.019
 }
 const seaR=inside(seaLevel);
 const flow=(x,z)=>.0053*cos(33.75*z+1.244*sin(9.35*x)+.321*sin(31*x))+
   .0031*sin(13*x+47*z+.513)+.003*cos(67*z-8*x+1.114*sin(16*x+32*z));
 function water(x,z){
   return seaLevel+flow(x,z)*fade(seaR,seaR-.126,dist(x,z))
 }
 const tank=patch(island,164,13,(u,v)=>{
   const a=tau*u,y=.359+(seaLevel-.359)*v,r=inside(y);
   const streak=.055*sin(a*15+v)+.067*cos(a*21+2*v);
   const c=rgb(0x092643,0x23a9af,.087+.625*v+streak);
   c.lerp(color(0xd4fff3),.336*fade(.891,1,v));
   return [...pos(a,r,y),c]
 },0xffffff,1);
 smoothJoin(tank,164,13);
 const sea=patch(island,164,64,(u,v)=>{
   const a=tau*u,r=seaR*sqrt(v),x=r*sin(a),z=r*cos(a),b=shore(x,z);
   const wave=flow(x,z),sand=fade(.459,.593,b);
   const w=.436+.133*cos(12*x+sin(6*z))+.152*sin(21*z-7*x+cos(9*z));
   const c=rgb(0x09587d,0x0baaac,w).lerp(color(0x42d2b7),.624*sand);
   const roll=.217*fade(.0051,.011,abs(wave))+.209*fade(.0069,.011,abs(wave));
   c.lerp(color(0xd0f8df),.036+.586*fade(.535,.596,b)+roll+.324*fade(.974,1,v));
   return [x,water(x,z),z,c]
 },0xffffff,6,true);
 smoothJoin(sea,164,64);
 k.etch(sea,4,(u,v,x,y)=>{
   const X=sin(tau*u)*sqrt(v),Z=cos(tau*u)*sqrt(v);
   const a=cos(X*46+Z*113+2.17*sin(39*X+6*Z)),b=sin(Z*67+X*16+.916*cos(Z*17-X*24));
   return 1+.085*a+.054*b+.209*fade(1.719,1.973,a+b)+.041*(grain(x,y)-.5)
 });
 // Little broken foam lines against the sloping beach. Each strip follows
 // an isobath found by bracketing the headland along the local radius.
 const beach=(a,tide)=>{
   let lo=0,hi=1.151;
   for(let j=0;j<15;j++){
     const r=.5*(lo+hi);
     if(shore(r*sin(a),r*cos(a))>tide)lo=r;else hi=r
   }
   return hi
 };
 for(let j=0;j<31;j++){
   const start=.031+j*tau/31;
   for(let b=0;b<2;b++){
     patch(island,14,3,(u,v)=>{
       const a=start+.05*b+(.148+.047*grain(j,b))*u;
       const r=min(seaR-.022,beach(a,.578)+(.028+.047*b)+.014*sin(a*19+b)+.006*cos(58*a));
       const w=.0094*bell(u,.692)*(1+.761*sin(56*a+j));
       const x=sin(a)*(r+w*(2*v-1)),z=cos(a)*(r+w*(2*v-1));
       const tone=rgb(0x4cbeb9,0xd8ffed,.314+.491*bell(u)+.129*cos(15*u)+.19*bell(v));
       return [x,water(x,z)+.004+.002*bell(v),z,tone]
     },0xffffff,1,true)
   }
 }
 const chop=[];
 for(let j=0;j<3;j++){
   const g=group(root,'Crest'+j);chop.push(g);
   for(let i=0;i<95;i++){
     const a=tau*grain(i,j),r=.37+.799*sqrt(grain(133+j,i));
     const x=sin(a)*r,z=cos(a)*r;
     if(shore(x,z)>.56||dist(x-.472,z-.51)<.291||r>seaR-.08)continue;
     const l=.011+.056*grain(61+i,j);
     patch(g,8,2,(u,v)=>{
       const X=x+(2*u-1)*l,Z=z+.0047*cos(5*u)+.005*(2*v-1)*bell(u);
       return [X,water(X,Z)+.003+.002*bell(u),Z,rgb(0x278b9c,0x8ddacf,.264+.433*bell(u)+.129*cos(21*u))]
     },0xffffff,1,true)
   }
 }

 for(let i=0;i<47;i++){
   const a=i*2.399,r=.822+.201*rnd(),x=r*sin(a),z=r*cos(a),y=shore(x,z);
   if(y<.582)continue;
   const w=.036+.116*rnd();
   const col=rgb(0x4f4c47,0xa09684,.231+.631*rnd());
   const boulder=rock(island,x,y-.028,z,w,w*(1.046+.368*rnd()),w*.827,(a,b,c)=>{
     const t=sin(12*b+5.6*a+1.2*sin(3*c)+i);
     const rock=rgb(0x3a3338,col,fade(-1,.682,b)+.114*t);
     return rock.lerp(color(0x728937),.52*fade(.401,1.,b+.251*t))
   },1);
   k.etch(boulder,3,(u,v,x,y)=>{
     const grainLine=sin(11.634*v+2.61*cos(tau*u)+.087*sin(21*u+i));
     return .964+.267*(grain(x,y)-.5)+.088*grainLine-.231*fade(.018,.002,abs(grainLine))
   })
 }
 for(let i=0;i<63;i++){
   const x=rnd()*1.846-.923;
   let z=-.999;
   for(;z<1.01;z+=.024)if(shore(x,z)<.604)break;
   if(dist(x,z)>1.052)continue;
   const r=.014+.069*rnd();
   rock(island,x,.603,z,r,.59*r,.731*r,rgb(0x67564a,0xebab67,rnd()))
 }
 // A few broken whitecaps blend wave ridges into the shoreline.
 for(let i=0;i<69;i++){
   const a=tau*rnd(),r=1.128*sqrt(rnd());
   const x=r*sin(a),z=r*cos(a);
   if(shore(x,z)>.59)continue;
   const w=.003+.006*rnd(),length=.004+.014*rnd();
   if(dist(x-.472,z-.51)>.272)oval(island,x,water(x,z)+.003,z,length,.003,w,i%3?0x64c8cb:0xb9efe4,1,7)
 }

 // Snow on the ridge sits on top of the miniature terrain, with a
 // softly scalloped frozen edge around the boat.
 const snowBed=patch(ice,161,47,(u,v)=>{
   const a=tau*u,r=1.182*sqrt(v),x=sin(a)*r,z=cos(a)*r;
   const y=shore(x,z),c=rgb(0x98bfe2,0xe8eff5,.54+.23*sin(14*x+9*z)+.084*rnd());
   const cover=sq(1.-fade(.473,.904,dist(x-.527,z-.449)));
   const wave=.0059*sin(31*x+11*z)+.0042*sin(65*z+11*x);
   const rim=fade(1.163,1.069,r);
   return [x,max(y+.038+wave,.568+rim*(.056+wave)-.112*cover),z,c]
 },0xffffff,0,true);
 smoothJoin(snowBed,161,47);
 k.etch(snowBed,3,(u,v,x,y)=>.977+.116*(grain(x,y)-.5)+.093*fade(.939,1.,grain(y,x)));
 // Snow only reaches the crest of each bough. The eaves and tips keep
 // their green fringes, even on the dark side of the miniature.
 function pine(x,z,h){
   const y=max(.601,shore(x,z))-.048;
   const tree=group(island,'',x,y,z),powder=group(ice,'',x,y,z);
   tree.rotation.z=powder.rotation.z=.042*sin(x*7.21+z*13.4);
   cyl(tree,0,h*.47,0,.004,.031,h*.967,wood,0,11);
   const seed=1.47+grain(x,z)*10.3;
   const needle=rgb(0x14615a,0x789838,grain(z,x)*.697);
   const spine=patch(tree,28,21,(u,v)=>{
     const l=tau*u,r=h*(.113-.104*v)*(.92+.104*sin(8*l+.25*v)+.136*cos(13*v*PI));
     return [...pos(l,r,h*(.175+.79*v)),rgb(0x15372b,needle,.16+.263*v+.264*cos(13*v*PI))]
   },0xffffff);
   smoothJoin(spine,28,21);
   for(let i=0;i<9;i++){
     const t=i/8,a0=tau*grain(i,seed)+2.4*i;
     const count=10-Math.floor(4.56*t),base=h*(.177+.713*t);
     for(let j=0;j<count;j++){
       const az=a0+tau*j/count+.136*grain(i+j,z);
       const radius=h*(.279-.201*t)*(.871+.263*grain(i*72+j,seed));
       const drift=h*(.087*grain(27*i+j,seed)-.043);
       const start=group(tree,'',0,base+drift,0),cap=group(powder,'',0,base+drift,0);
       start.rotation.y=cap.rotation.y=az;
       const tone=rgb(needle,0xa3bf58,.274*t+.235*grain(x,i*5+j));
       function spray(u,v,frost){
         const width=(.392+.127*t)*radius*(.114*(1-u)+bell(u,.733))*
           (.889+.158*cos(u*7.6*PI+.93*i))*(frost?.827:1);
         const side=2*v-1;
         const ridge=.583*bell(u,.751)-.416*u*u+.192*u+.49*t*u;
         const y=h*(.167-.034*t)*(ridge-.511*sq(side)*bell(u,.77)+.049*cos(5.7*u+.38*j));
         const snow=.026*bell(v,.43)*(.771+.352*cos(4.31*u+j))+.0016;
         const c=frost?rgb(0x8eadce,0xe3f3ff,.375+.443*bell(v)+.177*t):
           rgb(0x0a352f,tone,.147+.562*u+.355*(1-abs(side)));
         c.multiplyScalar(.847+.079*cos(13*u+2*side)+.064*side+.163*t);
         return [side*width,y+(frost?snow:0),radius*u,c]
       }
       patch(start,9,4,(u,v)=>spray(u,v,false),0xffffff);
       patch(cap,7,4,(u,v)=>spray(.055+.863*u,v,true),0xffffff)
     }
   }
   for(const [part,snow] of [[tree,false],[powder,true]]){
     const peak=patch(part,28,8,(u,v)=>{
       const a=tau*u,r=h*(.091*pow(1-v,.953)+.001)*(.887+.177*sin(5*a));
       const y=h*(.869+.196*v+.031*cos(5*a)*(1-v))+(snow?.028:0);
       const tone=snow?rgb(0x92b6d6,0xe5f6fd,.469+.44*v):rgb(needle,0x92c958,.567*v);
       return [...pos(a,r,y),tone]
     },0xffffff);
     smoothJoin(peak,28,8)
   }
 }

 for(const [x,z,h] of [[-.855,-.035,.651],[-.79,-.436,.787],[-.697,-.617,.604],[-.38,-.722,.831],
   [-.08,-.78,.646],[.053,-.611,.511],[.678,-.504,.573],[.816,-.244,.488],[-.876,.269,.41]])pine(x,z,h);
 // The keeper's cottage. Shadow gaps between the siding and roof panels
 // remain visible at the small scale of a Shared Space ornament.
 const house=group(island,'',-.363,.802,.158),drift=group(ice,'',-.363,.802,.158);
 house.rotation.y=drift.rotation.y=.377;
 board(house,0,-.051,0,.578,.202,.414,0x794733,.017);
 for(let i=0;i<7;i++){
   board(house,0,.047+i*.044,0,.541,.042,.392,i%2?0xffcc7b:0xffdf9c,.003)
 }
 for(let j=0;j<8;j++){
   board(house,0,.35+.031*j,0,.538-.065*j,.032,.39,0xffe2a7)
 }
 function timber(m,seed){
   k.etch(m,4,(u,v,x,y)=>{
     const dx=4.2*(u-.443-.216*cos(3*seed)),dy=v-.42;
     const knot=sqrt(dx*dx+dy*dy);
     const wave=6*v+.219*sin(6*u+seed)+.079*cos(15*u+2.6*v)+.371*fade(.468,0,knot);
     return 1.018+.073*cos(wave*tau)+.046*cos(63*v+u*11.3+seed)+.057*(grain(x,y)-.5)
       -.235*fade(.039,.01,abs(knot-.077))-.117*fade(.143,0,knot)
   });
   return m
 }
 for(let b=0;b<4;b++){
   const p=group(house);p.rotation.y=PI*.5*b;
   for(let i=0;i<(b%2?7:15);i++){
     const h=i<7?.042:.032,w=b%2?.382:i<7?.53:.529-.065*(i-7);
     const y=i<7?.047+i*.044:.35+.031*(i-7);
     const z=b%2?.272:(i<7?.1975:.1965);
     const face=patch(p,23,6,(u,v)=>{
       const r=.0031*bell(v,.62);
       const c=rgb(0xbd6c34,0xffe9bf,.336+.124*(i%3)+.123*bell(v)+.033*sin(u*11));
       c.multiplyScalar(.686+.298*fade(.01,.22,v)+.119*fade(.89,1,v));
       return [(u-.5)*w,y+h*(v-.5),z+r,c]
     },0xffffff);
     timber(face,b*17+i)
   }
   for(let i=0;i<3;i++){
     const z=b%2?.291:.21,row=patch(p,37,6,(u,v)=>{
       const c=rgb(0x655454,0xc8b689,.327+.273*sin(19*u*i)+.214*v);
       return [(u-.5)*(b%2?.399:.563),-.127+i*.052+.053*v,z+.003*bell(v),c]
     },0xffffff);
     course(row,1,b%2?4:6,1.36)
   }
 }
 function window(g,x,y,z,w,h){
   board(g,x,y,z,w+.041,h+.042,.028,ink);
   board(g,x,y,z+.014,w+.022,h+.022,.015,cream);
   box(g,x,y,z+.023,w,h,.009,0xffac2d,2,.001);
   board(g,x,y,z+.028,.01,h,.008,dark);
   board(g,x,y+.014,z+.029,w,.008,.007,dark);
   board(g,x,y-.5*h-.015,z+.018,w+.056,.024,.046,wood);
   // Painted louvered shutters with black strap hinges.
   for(const d of [-1,1]){
     const xx=x+d*(w*.5+.046),width=.041;
     board(g,xx,y,z+.008,width,h+.037,.016,ink,.002);
     for(let i=0;i<6;i++){
       const yy=y+(h+.019)*(i-2.5)/6;
       board(g,xx,yy,z+.017,.034,(h+.012)/6,.009,i%2?0x1b7979:0x237e7c,.001).rotation.x=-.283
     }
     for(let j of [-1,1]){
       board(g,xx,y+j*h*.329,z+.024,.034,.006,.006,ink,.001);
       oval(g,xx+d*.01,y+j*h*.329,z+.027,.0033,.0033,.0033,gilt,3,6)
     }
   }
   board(g,x,y+.5*h+.019,z+.017,w+.057,.011,.039,0xa3542d);
   for(let i=-1;i<=1;i++){
     const pot=group(g,'',x+i*w*.338,y-.5*h-.008,z+.034);
     cyl(pot,0,.009,0,.016,.011,.021,0xa94622,0,10);
     pipe(pot,0,.018,0,.015,.0027,0xdb7e36,12);
     for(let j=0;j<3;j++){
       const a=tau*j/3;
       oval(pot,...pos(a,.009,.026),.008,.014,.008,0x398445,0,6).rotation.z=-.8*sin(a);
       oval(pot,...pos(a,.006,.037),.006,.006,.006,i?0xfa7f30:0xffce55,0,7)
     }
   }
 }
 for(const d of [-1,1]){
   const g=group(house);g.rotation.y=d*1.571;
   window(g,0,.181,.278,.167,.143);
   const roof=group(house,'',0,.612,0);roof.rotation.z=-d*.76;
   board(roof,d*.221,0,0,.485,.046,.549,dark);
   const white=group(drift,'',0,.613,0);white.rotation.z=-d*.76;
   for(let i=0;i<10;i++)for(let j=0;j<4;j++){
     const pigment=rgb(0xb12e1c,0xff6c2e,.209+.61*rnd());
     const x=d*(.069+j*.106),z=(i-4.5)*.054;
     patch(roof,3,5,(u,v)=>{
       const y=.023+.016*bell(v)+.011*u;
       return [x+d*(u-.5)*.119,y,z+(v-.5)*.057,pigment.clone().multiplyScalar(.738+.132*u+.118*bell(v))]
     },0xffffff,0,d>0)
   }
   for(let i=0;i<2;i++){
     board(roof,d*.219,.018,.276*(i?1:-1),.524,.036,.047,cream);
     board(house,.255*d,.16,.193*(i?1:-1),.041,.326,.041,wood)
   }
   board(white,.221*d,.047,0,.506,.036,.562,0xd4e9f8,.014);
   for(let j=0;j<12;j++){
     const z=(j-5.5)*.047;
     oval(drift,.374*d,.342,z,.042,.027+.036*rnd(),.043,0xfafdff,0,10)
   }
 }
 for(let i=0;i<9;i++)cyl(house,0,.631,.062*(i-4),.036,.033,.066,red,0,11).rotation.x=PI*.5;
 board(house,.125,.162,.197,.164,.297,.023,wood);
 board(house,.125,.164,.218,.134,.264,.023,0x0a515d);
 for(let j=0;j<4;j++)board(house,.077+.032*j,.165,.237,.019,.247,.012,0x137479);
 oval(house,.159,.139,.264,.012,.012,.013,gilt,3,9);
 window(house,-.102,.191,.201,.122,.116);
 const back=group(house);back.rotation.y=PI;
 window(back,0,.177,.211,.176,.114);
 ring(house,0,.441,.206,.05,.012,wood,0,19).rotation.x=0;
 oval(house,0,.441,.201,.044,.044,.014,0xffce65,2,17);
 board(house,0,.441,.218,.009,.092,.006,ink);
 board(house,0,.441,.221,.092,.008,.006,ink);
 for(let j=0;j<7;j++){
   board(house,-.167,.411+j*.042,-.136,j===6?.119:.089,.041,j===6?.134:.099,j%2?0xab452c:0xce6038)
 }
 board(drift,-.167,.712,-.136,.123,.037,.141,0xe9f6ff,.014);
 for(const d of [-1,1])board(house,.125+.077*d,.167,.233,.015,.293,.019,cream);
 board(house,.125,.316,.231,.17,.018,.029,cream);
 board(house,.125,.329,.236,.192,.013,.053,wood);
 pipe(house,.125,.227,.247,.029,.005,brass,24).rotation.x=0;
 oval(house,.125,.227,.245,.026,.026,.005,0xffab36,2,15);
 for(let j=0;j<2;j++)board(house,.125,.227,.25,.004,.053,.006,ink,0).rotation.z=PI*.5*j;
 for(const y of [.064,.167]){
   board(house,.125,y,.249,.125,.009,.006,0x115258,.001);
   for(const x of [.079,.174])oval(house,x,y,.252,.003,.003,.003,gilt,3,7)
 }
 const porchLight=group(house,'',.018,.237,.246);
 stick(porchLight,[0,.048,-.045],[0,.048,.009],.004,.004,ink,1,7);
 cyl(porchLight,0,.003,0,.016,.019,.055,0xffc045,2,12);
 for(let j=0;j<4;j++){
   const a=tau*j/4+.785;
   stick(porchLight,pos(a,.02,.033),pos(a,.02,-.024),.002,.002,ink,1,6)
 }
 cyl(porchLight,0,.036,0,.007,.026,.02,ink,1,12);
 cyl(porchLight,0,-.025,0,.023,.02,.008,ink,1,13);
 pipe(porchLight,0,-.021,0,.021,.002,brass,14);
 const localPoint=vec(.018,.239,.246).applyEuler(house.rotation).add(house.position);
 k.aura(root,...localPoint.toArray(),.118,0xff9f27,.34,.174,7,15);
 // Rounded terracotta flues and the lip of the chimney cap.
 for(const x of [-.188,-.146]){
   cyl(house,x,.721,-.136,.021,.025,.082,0x9b4527,0,12,.003);
   pipe(house,x,.759,-.136,.021,.0035,0xcc6339,15);
   cyl(house,x,.763,-.136,.014,.014,.002,0x362933,0,12)
 }
 // Mortared basalt plinth, a sloping limewashed tower and a flared
 // corbel supporting the whole gallery. All radii meet at shared heights.
 const beacon=group(island,'',.338,.806,-.418);
 function course(m,courses,blocks,contrast){
   return k.etch(m,5,(u,v,x,y)=>{
     const b=v*courses,row=Math.floor(b),s=u*blocks+.5*(row%2);
     const line=max(fade(.068,.008,joint(s)),fade(.077,.016,joint(b)));
     const wear=grain(Math.floor(s)%blocks,row);
     return 1+contrast*(.134*(wear-.5)+.108*(grain(x,y)-.51)-.381*line+.078*cos(6.283*b))
   })
 }
 const plinth=patch(beacon,84,19,(u,v)=>{
   const x=u*tau,r=.195+.048*(1-v);
   return [...pos(x,r,-.107+.269*v),rgb(0x243c49,0x6d858a,.18+.413*v+.115*sin(13*x))]
 },0xffffff);
 course(smoothJoin(plinth,84,19),5,20,1);
 cyl(beacon,0,.147,0,.204,.216,.041,ink,0,64,.008);
 pipe(beacon,0,.166,0,.188,.006,bronze,60);
 const bodyRadius=y=>.178-.065*(y-.151)/.53;
 for(let j=0;j<5;j++){
   const band=patch(beacon,72,12,(u,v)=>{
     const a=u*tau,y=.151+.106*(j+v),r=bodyRadius(y);
     const c=rgb(j%2?0xb13224:0xd5c4a1,j%2?0xe74925:0xfff9e7,.34+.143*cos(6*a)+.326*v+.08*sin(17*a+2.8*v));
     return [...pos(a,r,y),c]
   },0xffffff);
   course(smoothJoin(band,72,12),3,16,.86)
 }
 // Small brass-rimmed recessed windows climb the interior spiral.
 for(let j=0;j<7;j++){
   const y=.231+.064*j;
   const p=group(beacon);p.rotation.y=1.27+j*1.514;
   const frame=group(p,'',0,y,bodyRadius(y));frame.rotation.x=-.121;
   cyl(frame,0,0,.003,.027,.027,.01,ink,0,18).rotation.x=PI/2;
   pipe(frame,0,0,.008,.022,.0045,brass,20).rotation.x=0;
   oval(frame,0,0,.008,.018,.018,.003,j%3===0?0xffbe54:0x194252,j%3===0?2:1,12);
   for(let d=0;d<2;d++)board(frame,0,0,.012,.003,.038,.003,ink,0).rotation.z=d*PI/2
 }
 const porch=group(beacon);porch.rotation.y=-.31;
 const door=group(porch,'',0,.094,.212);door.rotation.x=-.167;
 board(door,0,0,0,.115,.159,.032,ink);
 board(door,0,-.009,.017,.087,.146,.014,0x116064);
 for(let j=-2;j<3;j++)board(door,j*.0165,-.003,.028,.014,.115,.007,j%2?0x1b7472:0x1b636b,.001);
 oval(door,.028,-.018,.035,.005,.005,.005,gilt,3,8);
 for(let d of [-1,1])board(door,d*.053,.001,.02,.013,.17,.021,cream);
 board(door,0,.089,.018,.128,.021,.049,cream);
 board(door,0,.102,.023,.142,.009,.059,ink);
 for(let j=0;j<5;j++)board(porch,0,.031-.022*j,.257+.027*j,.152-.004*j,.035,.048,j%2?0x8e9991:0xb9b8a9);
 turn(beacon,0,0,0,[[.108,.604],[.13,.611],[.134,.622],[.132,.636],[.121,.646],
   [.125,.661],[.135,.68],[.151,.695],[.186,.713],[.191,.732],[.186,.746],[0,.753]],blue,1,64);
 for(const [r,y,rim,tone] of [[.137,.627,.006,brass],[.134,.678,.004,bronze],
   [.188,.726,.006,bronze],[.185,.746,.006,gilt]])pipe(beacon,0,y,0,r,rim,tone,56);
 for(let i=0;i<12;i++){
   const g=group(beacon);g.rotation.y=tau*i/12;
   stick(g,[0,.646,.123],[0,.715,.176],.009,.006,i%3?ink:bronze,1,7);
   cyl(g,0,.797,.174,.0035,.005,.101,ink,1,8);
   oval(g,0,.85,.174,.007,.008,.007,gilt,3,7);
   if(i%2===0)cyl(g,0,.839,.097,.005,.007,.171,ink,1,8)
 }
 pipe(beacon,0,.85,0,.174,.005,brass,56);
 pipe(beacon,0,.798,0,.174,.003,bronze,56);
 cyl(beacon,0,.762,0,.104,.112,.024,ink,1,48,.004);
 for(const y of [.779,.896])pipe(beacon,0,y,0,.097,.005,gilt,48);
 // A stepped Fresnel drum around a single hot mantle. The trough
 // between two rings is slightly amber even in overcast daylight.
 const lamp=patch(beacon,44,42,(u,v)=>{
   const a=u*tau,r=.071+.009*cos(PI*(v-.5))+.006*cos(v*14*PI);
   const c=rgb(0xff8723,0xffeda4,.18+.462*bell(v)+.311*sq(cos(PI*7*v))+.043*sin(9*a));
   return [...pos(a,r,.772+.125*v),c]
 },0xffffff,2);
 smoothJoin(lamp,44,42);
 const lens=patch(root,48,32,(u,v)=>{
   const a=u*tau,s=cos(v*14*PI),r=.09+.003*s;
   return [...pos(a,r,1.578+.125*v),0xffdf72,.26+.162*s+.229*pow(abs(sin(a*3)),11)]
 },glass(.612,true));
 smoothJoin(lens,48,32);lens.position.set(.338,0,-.418);
 turn(beacon,0,0,0,[[0,.89],[.144,.896],[.157,.907],[.15,.917],[.126,.918],[0,.919]],ink,1,46);
 pipe(beacon,0,.914,0,.152,.004,gilt,56);
 const dome=patch(beacon,96,18,(u,v)=>{
   const a=tau*u,r=.153*(1-.817*v)+.002*cos(a*16);
   return [...pos(a,r,.913+.095*v-.014*sin(v*PI)),rgb(0xa1231a,0xff6436,.28+.243*cos(16*a)+.29*v)]
 },0xffffff,1);
 smoothJoin(dome,96,18);
 for(let i=0;i<16;i++){
   const a=tau*i/16;
   arc(beacon,[pos(a,.154,.915),pos(a,.092,.949),pos(a,.03,1.01)],.0023,i%4?0xd04d2a:bronze,1,8,5)
 }
 cyl(beacon,0,1.013,0,.03,.032,.029,ink,1,24,.003);
 pipe(beacon,0,1.027,0,.031,.004,gilt,26);
 oval(beacon,0,1.042,0,.018,.02,.018,gilt,3,12);
 cyl(beacon,0,1.068,0,.002,.009,.039,bronze,3,9);
 k.aura(root,.338,1.641,-.418,.236,0xffb436,.41,.342,8,20);
 const beaconLight=group(root,'Beacon',.338,1.641,-.418),nightBeam=group(beaconLight,'NightBeam');
 // Nested tapered shells soften both edges without a screen-space effect.
 for(const side of [-1,1]){
   for(let i=0;i<7;i++){
     const beam=patch(i<2?beaconLight:nightBeam,19,16,(u,v)=>{
       const a=v*tau,r=(.067+.084*u)*(.27+.125*i);
       return [side*(.083+u*(i<2?.411:.555)),r*sin(a),r*cos(a),i<2?0xffe393:0xffc761,
         (.223-.019*i)*(1-.47*u)*pow(1-u,1.16)*fade(0,.085,u+.028)]
     },glass(.612,true));
     smoothJoin(beam,19,16,false)
   }
 }

 // A low scattering path from the rotating light to the finger. Only
 // active when aimed. Group X is a unit axis from centre to the pane.
 const guide=group(root,'Guide',.338,1.641,-.418);
 const glint=group(root,'Glint',0,1.641,1.214);
 guide.visible=glint.visible=false;
 guide.rotation.y=-PI*.5;
 for(let i=0;i<6;i++){
   const cone=patch(guide,37,18,(u,v)=>{
     const x=.083+.917*u,a=tau*v;
     const r=(.031+.052*u)*(.235+.151*i)*(1-.688*fade(.83,1,u));
     const glow=(.188-.018*i)*fade(0,.114,u+.034)*fade(1,.83,u);
     return [x,r*sin(a),r*cos(a),rgb(0xffe889,0xff9d2a,.12*i),glow*(1-.612*u)]
   },glass(.728,true));
   smoothJoin(cone,37,18,false)
 }
 // Fine motes, in deterministic clusters along the light path.
 for(let i=0;i<76;i++){
   const u=.146+.796*grain(i,410),a=tau*grain(i,216),r=(.033+.036*u)*sqrt(grain(i+47,13));
   const h=.0008+.0018*grain(i+19,29);
   oval(guide,u,r*cos(a),r*sin(a),h*1.6,h,h,i%3?0xffc86c:0xfff4b4,2,6)
 }
 const haze=patch(glint,48,12,(u,v)=>{
   const a=tau*u,r=.169*v;
   return [r*cos(a),r*sin(a),-.006-.52*r*r,rgb(0xfff9c8,0xffa62a,v),pow(1-v,2)*.711]
 },glass(.91,true));
 smoothJoin(haze,48,12);
 const glimmer=(r,a,delta,w,tone)=>{
   const line=Array.from({length:24},(_,j)=>[r*sin(a+delta*j/23),r*cos(a+delta*j/23),-.005]);
   sweep(glint,line,u=>w*bell(u,.61),tone,2,31,6)
 };
 for(let i=0;i<4;i++){
   const a=i*PI*.5;
   glimmer(.119,a+.12,1.28,.0036,gilt);
   glimmer(.092,a+.42,1.07,.0017,cream);
   const g=group(glint);g.rotation.z=a;
   const tip=board(g,0,.117,0,.014,.014,.005,0xffd252,.002);tip.rotation.z=PI/4
 }
 oval(glint,0,0,0,.023,.023,.008,0xfff6c8,2,18);

 // Stone walk from the cottage to the keeper's gallery.
 for(let i=0;i<12;i++){
   const t=i/11,x=-.103+.335*t+.018*sin(t*9.74),z=.352-.456*t;
   const h=shore(x,z);
   const r=.039+.012*grain(i,78);
   const p=patch(island,27,8,(u,v)=>{
     const a=tau*u+.63;
     const dx=(r+.009*cos(5*a+i))*cos(a)*sqrt(v),dz=.751*r*sin(a)*sqrt(v);
     const X=x+dx+.441*dz,Z=z+dz+.146*dx;
     const y=.817*shore(X,Z)+.183*h+.019-.028*fade(.767,1,v);
     return [X,y,Z,rgb(0x897b71,0xf0d4a2,.381+.316*grain(i,13)+.142*cos(5*a)*(v+.1))]
   },0xffffff);
   k.etch(smoothJoin(p,27,8),2,(u,v,x,y)=>1+.209*(grain(x,y)-.5))
 }
 // Weathered boards on oak bearers, two turns of mooring rope on each
 // pile and a white-banded lifebuoy hanging at the seaward end.
 const dock=group(island,'',-.088,.703,.687);dock.rotation.y=.241;
 for(let j=0;j<10;j++){
   const z=-.224+.048*j,y=.023-.004*j;
   board(dock,0,y,z,.234,.021,.046,wood);
   const plank=patch(dock,21,6,(u,v)=>{
     const c=rgb(0x9c4f2e,0xf6a859,.326+.341*grain(j,98)+.141*bell(v));
     return [.228*(u-.5),y+.0116+.0013*bell(v),z+.041*(v-.5),c]
   },0xffffff,0,true);
   timber(plank,j+46);
   for(let d of [-1,1])oval(dock,d*.069,y+.014,z,.004,.002,.004,ink,1,7)
 }
 for(const d of [-1,1]){
   board(dock,d*.081,-.021,-.005,.018,.037,.486,wood).rotation.x=.083;
   for(let i=0;i<3;i++){
     const z=-.194+i*.198;
     cyl(dock,.101*d,-.024,z,.014,.021,.217,wood,0,12);
     cyl(dock,.101*d,.089,z,.019,.019,.021,cream,0,14,.002);
     for(let j=0;j<3;j++){
       pipe(dock,.101*d,.053+.008*j,z,.017,.0043,j===1?0xeaad62:0xae6b36,16)
     }
     pipe(dock,.101*d,-.068,z,.019,.0038,bronze,15)
   }
   const moor=[[.106*d,.06,-.196],[.115*d,.031,-.096],[.106*d,.061,0],[.106*d,.024,.089],[.109*d,.061,.204]];
   const line=sweep(dock,moor,.0056,(t,a)=>rgb(0xae6a32,0xe8b364,.41+.274*sin(104*t+a*2)),0,47,6);
   k.etch(line,3,(u,v)=>.916+.182*sin(171.31*u+12.566*v))
 }
 for(let i=0;i<5;i++){
   board(dock,-.031+.008*i,.137-.026*i,-.368+.033*i,.203,.033,.062,i%2?wood:0x9a5b31,.004)
 }
 board(dock,0,.013,-.312,.17,.217,.124,wood,.006);
 const buoy=group(dock,'',-.021,-.029,.251);buoy.rotation.z=-.193;
 pipe(buoy,0,0,0,.052,.002,0xe9c07d,34).rotation.x=0;
 for(let i=0;i<8;i++){
   const arc=patch(buoy,9,12,(u,v)=>{
     const a=(i+u)*PI/4,b=tau*v,r=.041+.011*cos(b);
     return [r*sin(a),r*cos(a),.011*sin(b)]
   },i%2?0xe34320:cream,1,true);
   smoothJoin(arc,9,12,false)
 }
 for(let d of [-1,1])stick(dock,[d*.041,0,.216],[d*.026,.002,.251],.003,.003,wood,0,6);
 const lampPost=group(dock,'',-.104,.103,.202);
 cyl(lampPost,0,.008,0,.022,.026,.014,ink,1,12,.002);
 cyl(lampPost,0,.033,0,.014,.018,.036,0xffbb53,2,13);
 cyl(lampPost,0,.058,0,.007,.026,.019,ink,1,14);
 oval(lampPost,0,.07,0,.006,.006,.006,gilt,3,7);
 for(let i=0;i<4;i++){
   const a=(i+.5)*PI*.5;
   stick(lampPost,pos(a,.019,.013),pos(a,.017,.054),.002,.002,ink,1,5)
 }
 const lanternSpot=lampPost.position.clone().applyEuler(dock.rotation).add(dock.position);
 lanternSpot.y+=.033;
 k.aura(root,...lanternSpot.toArray(),.132,0xffa139,.376,.129,7,14);

 for(let i=0;i<137;i++){
   const a=i*2.3997,r=.191+.821*sqrt(rnd()),x=sin(a)*r,z=cos(a)*r;
   const y=shore(x,z);
   if(y<.661||x<-.16&&x>-.624&&z>-.1&&z<.417||dist(x-.34,z+.41)<.213)continue;
   for(let j=0;j<4;j++){
     const az=a+j*1.574,l=.021+.046*rnd();
     patch(island,3,1,(u,v)=>{
       const t=.017*bell(u)*(2*v-1);
       return [x+l*u*sin(az)+t*cos(az),y-.006+l*u*(1.186-.298*u),z+l*u*cos(az)-t*sin(az),rgb(0x196038,0xd0d454,.872*u)]
     },0xffffff)
   }
   if(i%4===0){
     for(let j=0;j<4;j++){
       const t=a+j*1.571;
       oval(island,x+.014*sin(t),y+.054,z+.014*cos(t),.013,.008,.016,i%3?0xffad35:0xffece3,0,7)
     }
   }
 }
 // Ship in a bottle. The starboard and port strakes meet the changing
 // sheer at the gunwale, so the teak deck follows the curved bow.
 const boat=group(root,'Boat',.472,.609,.51),sloop=group(boat,'Sloop');
 boat.rotation.y=-1.148;
 function keel(u,v,d=1){
   const r=.085*bell(.092+.908*u,.658)*(1.13-.186*u);
   const sheer=.025*sq(2*u-1)+.014*sq(u);
   const w=.131+.869*pow(sin(v*PI*.5),.613);
   return [d*r*w,-.079+.129*v+sheer,-.208+.445*u+.033*(1-v)*(1-2*u)]
 }
 for(const d of [-1,1]){
   const boards=[0x903924,0x913d29,0x145362,0x086270,0x0c5863,0xffe5ad,0x803b2e];
   for(let j=0;j<boards.length;j++){
     const board=patch(sloop,36,5,(u,v)=>{
       const p=keel(u,(j+v)/7,d);
       p[0]+=d*.0022*bell(v,.731)*bell(u);
       return [...p,color(boards[j]).clone().multiplyScalar(.71+.284*bell(v,.51)+.063*cos(4*u+.441*j))]
     },0xffffff,1,d===1);
     k.etch(board,3,(u,v,x,y)=>1+.091*cos(25*v+sin(14*u+j))+.066*(grain(x,y)-.5))
   }
   for(let j=0;j<2;j++){
     const path=Array.from({length:19},(_,i)=>keel(i/18,j?.713:1,d));
     sweep(sloop,path,j?.0023:.0054,j?gilt:wood,j?3:0,31,7)
   }
 }
 patch(sloop,36,3,(u,v)=>keel(u,0,2*v-1),0x793129,0,true);
 // Stern transom and inlaid deck with caulked plank seams.
 patch(sloop,9,14,(u,v)=>[...keel(0,v,u*2-1),v>.74?wood:blue],0xffffff,0,true);
 const deck=patch(sloop,47,19,(u,v)=>{
   const p=keel(u,1,2*v-1);
   return [...p,rgb(0xb85b2a,0xffd684,.39+.221*sin(19*v+u))]
 },0xffffff);
 k.etch(deck,4,(u,v,x,y)=>1-.376*fade(.112,.017,joint((v-.5)*8*bell(.092+.908*u,.658)))+.09*cos(v*74+u*3)+.061*grain(x,y));
 board(sloop,0,.062,-.064,.095,.039,.116,0xf9dd9f,.007);
 board(sloop,0,.085,-.064,.11,.011,.13,0x984227);
 for(const d of [-1,1]){
   for(let j=0;j<3;j++){
     const eye=group(sloop,'',.049*d,.067,-.096+.032*j);
     eye.rotation.y=d*PI*.5;
     cyl(eye,0,0,0,.011,.011,.004,ink,1,12).rotation.x=PI/2;
     pipe(eye,0,0,.002,.009,.0016,gilt,14).rotation.x=0;
     oval(eye,0,0,.002,.006,.006,.002,j===0?0xffbc3a:0x166072,j===0?2:1,9)
   }
   stick(sloop,keel(.416,1,d),[0,.338,.022],.0015,.0012,0x603821,0,5);
   for(let j=0;j<5;j++){
     const p=keel(.119+j*.158,1,d);
     cyl(sloop,p[0],p[1]+.013,p[2],.0017,.0024,.029,brass,3,6)
   }
   const rail=Array.from({length:10},(_,i)=>{const p=keel(.119+i*.079,1,d);p[1]+=.026;return p});
   sweep(sloop,rail,.0016,cream,0,19,6)
 }
 // A separate tiller and blade pass through the pair of gudgeons.
 const rudder=group(boat,'Rudder',0,0,-.229);
 stick(rudder,[0,-.056,0],[0,.087,0],.0042,.0043,wood,1,11);
 stick(rudder,[0,.084,-.004],[0,.089,.056],.005,.0031,wood,1,9);
 oval(rudder,0,.09,.055,.005,.004,.006,brass,3,9);
 const blade=patch(rudder,24,19,(u,v)=>{
   const a=tau*u,b=.021*pow(bell(v),.49);
   return [.0036*sin(a),-.061+.093*v,-b*(1-cos(a))-.003, v<.39?red:blue]
 },0xffffff,1);
 smoothJoin(blade,24,19);
 for(const y of [-.025,.034]){
   pipe(sloop,0,y,-.229,.006,.0023,gilt,13);
   stick(sloop,[0,y,-.229],[0,y,-.206],.0025,.003,brass,3,8)
 }
 for(let side of [-1,1]){
   const g=group(sloop,'',side*.056,.067,-.153);g.rotation.y=PI*.5;
   pipe(g,0,0,0,.019,.0043,cream,22).rotation.x=0;
   for(let i=0;i<4;i++){
     const a=i*PI*.5;
     const line=Array.from({length:7},(_,k)=>[.019*sin(a+.069*k),.019*cos(a+.069*k),0]);
     sweep(g,line,.00465,red,1,8,8)
   }
 }
 // Cleats, a coiled mooring line, chart hatch and a two-colour boot stripe.
 for(const d of [-1,1]){
   for(const u of [.209,.796]){
     const [x,y,z]=keel(u,1,d),a=x*.82;
     stick(sloop,[a,y,z],[a,y+.009,z],.003,.0021,brass,3,7);
     stick(sloop,[a,y+.009,z-.012],[a,y+.009,z+.012],.0028,.0028,gilt,3,7)
   }
   const line=Array.from({length:26},(_,i)=>{const p=keel(i/25,.391,d);p[0]+=d*.002;return p});
   sweep(sloop,line,.0011,0xe7a83c,3,35,5);
   const chain=Array.from({length:38},(_,i)=>{
     const t=3.52*tau*i/37;
     return [d*.037+(.014+.003*sin(t*.27))*cos(t),.06+i*.00012,.082+.026*sin(t)]
   });
   sweep(sloop,chain,.0019,0xe4bb83,1,65,6)
 }
 board(sloop,0,.069,.158,.044,.012,.043,wood,.002);
 for(let i=-2;i<=2;i++)board(sloop,0,.076,.158+.007*i,.034,.003,.005,i%2?0x926148:0x774529,.001);

 stick(sloop,[0,.062,.022],[0,.396,.022],.0076,.0044,wood,0,11);
 const main=group(boat,'Main',0,0,.022),jib=group(boat,'Jib',0,0,.022);
 stick(main,[0,.103,0],[0,.113,-.185],.005,.003,wood,0,9);
 stick(sloop,[0,.075,.211],[0,.363,.022],.0016,.0015,wood,0,7);
 stick(sloop,[0,.363,.022],[0,.084,-.182],.0016,.0014,wood,0,7);
 for(let j=0;j<5;j++)pipe(sloop,0,.109+.064*j,.022,.007,.0022,brass,12);
 oval(sloop,0,.394,.022,.009,.01,.009,gilt,3,9);
 function canvas(d,u,v){
   const r=(1-u)*v,reach=d<0?.17:.164;
   const y=(d<0?.118:.104)+(d<0?.244:.226)*u+.011*r;
   const z=d*(.009+r*reach);
   const fold=.0017*sin(37*u+v*.626)+.0007*cos(v*35+5*u);
   const x=((d<0?.052:.041)+fold)*bell(v,.892)*(1-u)*(.848+.266*bell(u));
   return [x,y,z]
 }
 for(const d of [-1,1]){
   const sheet=d<0?main:jib;
   for(let j=0;j<3;j++){
     const cuts=d<0?[0,.171,.236,1]:[0,.07,.119,1];
     const sail=patch(sheet,j===2?53:15,32,(u,v)=>{
       const t=cuts[j]+(cuts[j+1]-cuts[j])*u;
       const tone=j===1?(d<0?0xe85525:0xd9a04e):j===0&&d<0?0xb93724:0xffedbd;
       return [...canvas(d,t,v),color(tone).clone().multiplyScalar(.836+.114*bell(v)+.077*cos(t*19-.921))]
     },0xffffff,0,d<0);
     k.etch(sail,4,(u,v,x,y)=>{
       const t=cuts[j]+(cuts[j+1]-cuts[j])*u;
       return 1+.055*(grain(x,y)-.5)-.203*fade(.058,.012,joint(7.16*t+v*.19))-.181*fade(.028,.011,joint(v))
     })
   }
   for(const p of [0,1,2]){
     const path=Array.from({length:12},(_,i)=>canvas(d,p===2?0:i/11,p===2?i/11:p));
     sweep(sheet,path,.0021,0xdcab65,0,23,7)
   }
   // Double-felled seams, tiny reef points and reinforcing patches.
   for(let j=1;j<=5;j++){
     const q=j*.138;
     const path=Array.from({length:20},(_,i)=>canvas(d,q,i/19));
     sweep(sheet,path,.0006,j===1&&d<0?0xcf5333:0xf5ce83,0,25,5);
     for(const f of [.019,.98]){
       const p=canvas(d,q,f);
       oval(sheet,...p,.0018,.0023,.0018,brass,3,7)
     }
   }
   // A printed compass follows the actual curvature on both sides.
   if(d<0)for(const face of [-1,1]){
     function print(a,r){
       const u=.435+r*.419*cos(a),v=.426+r*1.049*sin(a)*.565/(1-u);
       const [x,y,z]=canvas(d,u,v);
       return [x+.0013*face,y,z]
     }
     for(const r of [.204,.236]){
       const path=Array.from({length:41},(_,j)=>print(tau*j/40,r));
       sweep(sheet,path,r>.22?.00086:.00054,r>.22?blue:bronze,0,46,5)
     }
     for(let i=0;i<8;i++){
       const a=i*PI*.25,len=i%2?.118:.192;
       patch(sheet,8,12,(u,v)=>{
         const r=.023+v*(len-.023);
         const angle=a+(.5-u)*(.498+.279*(1-v))*(1-v);
         return [...print(angle,r),u>.5?blue:i%2?brass:0x26828d]
       },0xffffff,0,face>0)
     }
     const center=print(0,0);
     oval(sheet,...center,.0024,.005,.005,bronze,3,11)
   }
 }
 const pennant=group(boat,'Pennant',0,.39,.022);
 patch(pennant,14,5,(u,v)=>[.009*sin(u*8),-.038*v*(1-u)-.005*cos(u*5),-.084*u,
    rgb(0xe24e1d,0xff8e39,.33+.251*sin(u*6)+.178*v)],0xffffff,1);
 const wake=group(root,'Wake',.472,.6,.51);
 wake.rotation.y=-1.148;
 for(let j=0;j<4;j++){
   for(const d of [-1,1]){
     const trail=patch(wake,26,4,(u,v)=>{
       const t=.31+u*1.937+.119*sin(j*1.416);
       const b=.0063*bell(u,.714)*(2*v-1);
       const r=b+.096+.024*j+.005*sin(u*17+j);
       return [d*r*sin(t),.0012*j+.0017*bell(v),(.239+.021*j+b)*cos(t)-.028*j,
         rgb(0x3b9caa,0xcffce5,.198+.56*bell(u)+.217*cos(u*33.1+j*2))]
     },0xffffff,1,d<0)
   }
 }
 for(let i=0;i<34;i++){
   const v=grain(31,i),r=.11+.068*grain(64,i);
   oval(wake,(i%2?1:-1)*r,.004,.129-.333*v,.002+.004*grain(72,i),.0026,.009+.009*grain(56,i),i%3?0x81dcd0:0xc8f9f2,1,6)
 }

 // Daytime sea, snow and the keeper's windows also have a moonlit tint.
 const lightDir=vec(-1.147,1.32,.682).normalize();
 function moonlight(p,n,c,finish){
   if(finish===2)return color(0xffa52c);
   const light=clamp(n.dot(lightDir)),lift=.24*c.r+.597*c.g+.1633*c.b;
   const halo=(x,y,z,r)=>sq(1.-clamp(dist(dist(x-p.x,z-p.z),y-p.y)/r));
   const gold=.92*halo(.338,1.644,-.417,.572)+.86*halo(-.29,1.003,.452,.673)+.661*halo(-.114,.968,.077,.367)
     +.89*halo(lanternSpot.x,lanternSpot.y,lanternSpot.z,.357);
   const tint=c.clone();
   tint.r=c.r*(.068+.12*light+1.521*gold)+lift*.061;
   tint.g=c.g*(.167+.19*light+.681*gold)+lift*.093;
   tint.b=c.b*(.313+.206*light+.196*gold)+lift*.191+.033;
   return tint
 }
 Object.assign(island.userData,{night:'MoonBay',relight:moonlight});
 Object.assign(ice.userData,{night:'MoonIce',relight:moonlight});
 // A turned sun medallion. The two brass circles and twisted finials
 // share the blue enamel base's language, with space between each ray.
 const star=group(root,'Sun',-.294,2.272,-.128);
 const sun=patch(star,84,43,(u,v)=>{
   const a=tau*u,x=.292*sin(PI*v)*sin(a),y=-.292*cos(PI*v),z=.258*sin(PI*v)*cos(a);
   const f=.039*sin(37*x+9*z)*cos(35*y+3*sin(22*x))+.027*cos(72*y-37*x);
   const gold=rgb(0xf47a0c,0xffe862,.067+.823*fade(.0,.265,abs(z))+.074*fade(-.253,.198,y)+f);
   return [x,y,z,gold]
 },0xffffff,2);
 smoothJoin(sun,84,43,true,true);
 k.etch(sun,4,(u,v,x,y)=>1+.104*(grain(x,y)-.5)+.031*sin(87*v+cos(52*u))*cos(102*u));
 k.aura(star,0,0,0,.523,0xffaf29,.517,.551,14,18);
 for(const [r,w,m] of [[.307,.012,brass],[.337,.0045,gilt]])pipe(star,0,0,0,r,w,m,96).rotation.x=0;
 for(let i=0;i<16;i++){
   const a=i*tau/16,l=i%2?.099:.176;
   const ray=group(star);ray.rotation.z=a;
   const fin=patch(ray,13,12,(u,v)=>{
     const q=v*tau,swirl=.018*sin(PI*u)*sin(PI*u*1.351);
     const w=(i%2?.022:.032)*bell(u,.67)*(1.53-1.096*u);
     const c=rgb(0xd37122,0xffdf6b,.416+.382*cos(q)+.263*bell(u));
     return [swirl+w*sin(q),.337+u*l,w*.67*cos(q),c]
   },0xffffff,1,true);
   smoothJoin(fin,13,12,false,true);
   oval(ray,0,.336,0,.012,.015,.012,0xffb829,2,9);
   const jewel=group(ray);jewel.rotation.z=PI/16;
   oval(jewel,0,.388,0,.008,.018,.008,0xffc931,2,9);
   if(!(i%2))oval(ray,0,.537,0,.009,.011,.008,gilt,3,8)
 }
 const moon=group(root,'Night',-.287,2.269,-.155);
 const moonFace=group(moon);moonFace.rotation.z=.792;
 // Intersect two circular arcs, rounding the lens towards both tips.
 // Each shallow impact is displaced into each face of the keepsake.
 const shell=.363,bite=.342,offset=.203;
 const seam=(sq(shell)-sq(bite)+sq(offset))/(2*offset);
 const ao=Math.acos(seam/shell),ai=Math.acos((seam-offset)/bite);
 function lunar(u,v){
   const a=ao+u*(tau-2*ao),b=ai+u*(tau-2*ai);
   return [shell*cos(a)*(1-v)+(offset+bite*cos(b))*v,shell*sin(a)*(1-v)+bite*sin(b)*v]
 }
 const pits=[[.324,.51,.043],[.641,.36,.029],[.528,.75,.024],[.26,.62,.017],[.38,.234,.019],
   [.67,.582,.017],[.184,.423,.013],[.798,.54,.021],[.417,.54,.009],[.732,.32,.009],
   [.68,.722,.008],[.296,.78,.013],[.266,.327,.011],[.587,.199,.023],[.476,.343,.011]]
   .map(([u,v,r])=>[...lunar(u,v),r]);
 for(const d of [-1,1]){
   const disc=patch(moonFace,133,43,(u,v)=>{
     const [x,y]=lunar(u,v);
     let depth=0;
     for(const [px,py,r] of pits){
       const scaled=dist(x-px,y-py)/r;
       if(scaled>1.33)continue;
       depth+=Math.exp(-sq((scaled-.92)*5.61))*.68-fade(.92,.23,scaled)
     }
     const z=(.096+.009*depth)*bell(v,.553)*bell(u,.591);
     const shade=clamp(.293+.392*bell(v)+.151*bell(u)+.348*depth);
     return [x,y,d*z,rgb(0xb9713f,0xe9dbab,shade)]
   },0xffffff,2,d<0);
   k.etch(disc,3,(u,v,x,y)=>1+.065*(grain(x,y)-.5)+.016*sin(58*u-5*v)*cos(49*v+9*u))
 }
 k.aura(moon,-.151,-.155,0,.416,0xffda87,.221,.194,11,18);
 for(let i=0;i<15;i++){
   const a=i*2.396,r=i%2?.532:.395;
   const p=group(moon,'',r*sin(a)+.247,r*.732*cos(a)+.049,.112*cos(2*a));
   p.rotation.z=.271*sin(i*2.39);
   const h=.022+.042*grain(i,19);
   for(let j=0;j<3;j++){
     const ray=patch(p,7,10,(u,v)=>{
       const a=u*tau,w=h*(.052+.118*pow(1-abs(2*v-1),3.1))*bell(v,.564);
       return [w*sin(a),h*(2*v-1)*(j?.734:1),w*cos(a)]
     },i%3?0xffd787:0xd3f6ff,2);
     smoothJoin(ray,7,10,true,true);
     if(j===1)ray.rotation.z=PI*.5;
     if(j===2)ray.rotation.x=PI*.5
   }
   if(i%4===0)k.aura(p,0,0,0,.072,0xffdd87,.226,.011,8,17)
 }

 // Each bank grows from a wide low cushion with smaller sunlit turrets.
 // The creases use proximity to neighbouring billows, not a world shadow:
 // they stay anchored as the whole cloud moves in the bottle.
 const cloud=group(root,'Cloud',0,2.141,.119);
 const fair=group(cloud,'FairCloud'),storm=group(cloud,'RainCloud',0,-.029,0);
 const puff=group(fair,'LitPuff'),anvil=group(storm,'LitAnvil');
 function billow(g,rain){
   const base=[
     [0,-.075,0,.645,.152,.304],[-.465,-.071,.025,.22,.149,.195],
     [.444,-.053,-.005,.233,.178,.188],[-.246,.045,-.027,.286,.22,.264],
     [.061,.102,-.045,.284,.273,.28],[.334,.058,-.025,.209,.194,.223],
     [.189,-.043,.133,.208,.169,.19],[-.222,-.054,.156,.24,.147,.18],
     [-.06,-.017,-.214,.284,.191,.17],[-.412,-.002,-.168,.18,.132,.121],
     [.39,-.055,-.172,.233,.139,.146],[-.404,-.074,.174,.159,.11,.134],
     [.455,-.063,.138,.131,.126,.128],[-.058,-.091,.226,.141,.127,.144],
     [-.074,.143,.12,.159,.146,.14],[.119,.173,.087,.191,.163,.146],
     [.282,-.047,-.235,.143,.117,.132],[-.193,.107,-.187,.158,.149,.171],
     [-.385,.046,.085,.136,.125,.142],[.32,.037,.126,.118,.123,.119],
     [.226,.128,-.164,.163,.118,.147],[.062,-.052,-.318,.132,.117,.098]
   ];
   if(rain)base.push([-.427,.064,-.043,.173,.149,.174],[.403,.07,.002,.191,.146,.168],
     [.602,-.086,-.025,.117,.106,.131],[-.121,.125,-.054,.231,.208,.169],
     [-.249,-.113,-.121,.244,.148,.173],[.31,-.1,.15,.146,.139,.158]);
   const lobes=base.map(([x,y,z,a,b,c])=>[x,y,z,1/a,1/b,1/c]);
   for(const [j,[cx,cy,cz,w,h,d]] of base.entries()){
     const n=w>.22?44:w>.16?34:24,m=n/2;
     const shape=patch(g,n,m,(u,v)=>{
       const a=u*tau,b=v*PI,X=sin(a)*sin(b),Y=-cos(b),Z=cos(a)*sin(b);
       const p=X*3.73-Z*2.17,q=Y*5.82+X*1.17+j*2.79;
       const warp=.059*cos(p)*sin(q)+.031*cos(6*X-9.71*Z+.19*j)*sin(8*Y+3.7*Z);
       const r=1+warp+.012*sin(14*X+5*Y-11*Z)*cos(13*Y-8*X+.276*j);
       const x=cx+w*X*r,y=cy+h*Y*r,z=cz+d*Z*r;
       let nearest=4;
       for(let i=0;i<lobes.length;i++)if(i!==j){
         const l=lobes[i];
         nearest=min(nearest,sq((x-l[0])*l[3])+sq((y-l[1])*l[4])+sq((z-l[2])*l[5]))
       }
       const rim=fade(.89,1.27,nearest),sunward=clamp(.5+.25*Y-.327*X+.131*Z);
       const depth=fade(-.225,.292,y-x*.108+abs(z)*.079);
       const tint=clamp(.683*depth+.211*sunward+.135*rim+.116*warp);
       const paint=rain?rgb(0x273254,0xc0d5ed,pow(tint,1.61)):rgb(0x6c83a7,0xe5fbff,pow(tint,1.327));
       if(!rain)paint.lerp(color(0xffe4c3),.58*fade(-.08,.34,y-.421*x)*sunward);
       paint.multiplyScalar(.729+.271*rim);
       return [x,y,z,paint]
     },0xffffff);
     smoothJoin(shape,n,m,true,true);
     k.etch(shape,2,(u,v,x,y)=>1+.046*(grain(x+j*7,y)-.5)+.018*sin(32*u+9.23*v+j)*cos(38*v+j))
   }
 }
 billow(puff,false);billow(anvil,true);
 storm.scale.set(1.025,.907,1.014);
 function moonBank(p,n,c){
   const rim=sq(clamp(-.63*n.x+.65*n.y+.20*n.z));
   return c.clone().multiply(color(0x818dc3)).lerp(color(0xa3d5ff),rim*.254)
 }
 Object.assign(puff.userData,{night:'MoonPuff',relight:moonBank});
 Object.assign(anvil.userData,{night:'MoonAnvil',relight:moonBank});
 Object.assign(sloop.userData,{night:'MoonSloop',relight:moonlight});
 Object.assign(main.userData,{night:'MoonMain',relight:moonlight});
 Object.assign(jib.userData,{night:'MoonJib',relight:moonlight});
 const changeLight=k.previewLight([island,ice,puff,anvil,sloop,main,jib]);
 // Two discharges seek the water, never the glass. A very short local
 // halo lights the base of the cloud and the point of contact. The room
 // and the rest of the weather glass never flash.
 const bolt=group(root,'Bolt');
 const strikes=[group(bolt,'Sounding'),group(bolt,'Breakwater')];
 function discharge(g,knots,thick,seed,branch){
   let key=seed;
   const line=[];
   for(let i=1;i<knots.length;i++){
     const a=knots[i-1],b=knots[i],steps=branch?3:4;
     for(let j=0;j<steps;j++){
       const f=j/steps,amp=(branch?.023:.037)*sin(PI*f);
       line.push([a[0]+(b[0]-a[0])*f+amp*(2*grain(key++,7)-1),
         a[1]+(b[1]-a[1])*f,a[2]+(b[2]-a[2])*f+amp*(2*grain(key++,19)-1)])
     }
   }
   line.push(knots[knots.length-1]);
   const count=line.length-1;
   for(let j=0;j<(branch?3:5);j++){
     const core=j===0,tints=[0xecfcff,0x95cdff,0x5d99ff,0x5373ff,0x5746fe];
     const m=patch(g,count,7,(u,v,i)=>{
       const [x,y,z]=line[i],radius=thick*[1,2.16,3.78,6.51,9.25][j]*(branch?(1-u):1-.32*u);
       const point=[x+radius*sin(tau*v),y,z+radius*cos(tau*v)];
       return core?point:[...point,tints[j],[1,.322,.139,.063,.038][j]*(branch?1-u:1)]
     },core?tints[j]:glass(.829,true),2);
     smoothJoin(m,count,7,false)
   }
   if(!branch){
     const [x,y,z]=line[0],last=line[count];
     k.aura(g,x,y-.073,z,.386,0x85bdff,.582,.08,9,15);
     k.aura(g,last[0],last[1],last[2],.141,0x559dff,.54,.062,6,12)
   }
 }
 discharge(strikes[0],[[-.153,2.199,.187],[-.056,1.948,.237],[-.084,1.857,.28],[.106,1.662,.383],
  [.053,1.478,.428],[.099,1.404,.497],[.042,1.211,.612],[.233,.982,.703],[.141,.821,.765],[.196,.581,.856]],.0091,71,false);
 discharge(strikes[0],[[-.084,1.857,.28],[-.277,1.768,.339],[-.289,1.652,.413],[-.399,1.537,.493]],.006,43,true);
 discharge(strikes[0],[[.106,1.662,.383],[.156,1.571,.402],[.294,1.496,.445],[.318,1.354,.484],[.433,1.306,.489]],.005,6,true);
 discharge(strikes[0],[[.042,1.211,.612],[-.057,1.12,.689],[-.206,1.092,.763],[-.256,1.018,.784]],.0045,93,true);
 discharge(strikes[1],[[.384,2.203,.145],[.319,1.984,.158],[.551,1.8,.14],[.51,1.642,.178],
   [.709,1.481,.231],[.817,1.252,.247],[.753,1.189,.26],[.904,.957,.287],[.829,.834,.351],[.859,.585,.419]],.0096,23,false);
 discharge(strikes[1],[[.319,1.984,.158],[.141,1.892,.163],[.132,1.83,.187],[.031,1.739,.172]],.005,178,true);
 discharge(strikes[1],[[.709,1.481,.231],[.616,1.291,.215],[.512,1.203,.213],[.537,1.103,.252],[.482,1.026,.224]],.006,118,true);
 discharge(strikes[1],[[.817,1.252,.247],[.954,1.125,.275],[.986,1.023,.302],[1.06,.933,.305]],.0056,72,true);

 const wet=group(root,'Drops'),snow=group(root,'Flurry'),rain=[],flakes=[],foam=[];
 // The first eight paths cross open water. Every crown and capillary
 // wave belongs to one falling bead, with no second independent clock.
 const landing=[[-.532,.874],[-.365,.965],[.038,1.022],[.193,.759],
   [.415,.819],[.637,.78],[.805,.568],[.878,.266]];
 for(let i=0;i<28;i++){
   const bead=group(wet,'Rain'+i);
   const rad=.0127+.0018*(i%4),height=.119+.023*(i%3);
   const body=patch(bead,12,13,(u,v)=>{
     const a=tau*u,r=rad*bell(v,.586)*(1.39-1.047*v);
     const c=rgb(0x2879b8,0xbbf5ff,.272+.336*cos(a)+.256*cos(8*v)+.131*cos(5*a));
     return [sin(a)*r+height*.163*v,height*v,cos(a)*r,c]
   },0xffffff,2);
   smoothJoin(body,12,13,true,true);
   oval(bead,.003,height*.27,rad*.831,.0033,.013,.0028,0xd9ffff,2,6).rotation.z=-.154;
   if(i>=8){
     oval(bead,.094,.061,-.077,.0063,.052,.0063,0x72badd,2,7).rotation.z=-.154
   }
   rain.push(bead);
   if(i>=landing.length)continue;
   const p=group(wet,'Splash'+i,landing[i][0],.603,landing[i][1]);
   for(let j=0;j<2;j++)ring(p,0,.003*j,0,.086-.039*j,.0023,j?0x4da5bf:0x8ce1ef,2,27,5);
   for(let j=0;j<5;j++){
     const a=j*2.392+i;
     oval(p,...pos(a,.053+.01*cos(a),.029),.005,.009+.009*abs(sin(a)),.005,0x9fd4e5,2,6).rotation.z=sin(a)*.426
   }
   foam.push(p)
 }
 for(let i=0;i<23;i++){
   const flake=group(snow,'Snow'+i);
   const shape=i%3;
   for(let j=0;j<6;j++){
     const p=group(flake);p.rotation.z=j*PI/3;
     stick(p,[0,0,0],[0,.044,0],.0051,.0025,0xe0f5ff,2,6);
     if(shape===1)oval(p,0,.042,0,.005,.007,.005,0xc4ebff,2,6);
     for(const d of [-1,1]){
       const a=.017+.005*shape;
       stick(p,[0,a,0],[d*.013,a+.014,0],.0035,.0021,0xcae8ff,2,5);
       if(!shape)stick(p,[0,.029,0],[d*.011,.04,0],.003,.0017,0xd1edff,2,5);
       if(shape===2)stick(p,[0,.022,0],[d*.009,.0156,0],.0028,.0022,0x95cce8,2,5)
     }
   }
   ring(flake,0,0,0,.011,.003,0xaeebff,2,8,5).rotation.x=0;
   const floret=group(flake,'',.108,.086,.119);
   for(let j=0;j<3;j++){
     const frost=box(floret,0,0,0,.005,.04,.005,0xc9e9ff,2,0);
     frost.rotation.z=j*PI/3
   }
   flakes.push(flake)
 }

 return {
   fps:24,survey:{water,inside,shore},tap(){s.weather=1+((s.weather??2)%4)},
   draw(t){
     const w=s.weather||3,night=!!s.night,stormy=w>2;
     const wind=s.wind;
     vane.rotation.y=wind?(90-wind.from+min(3,.41*wind.speed)*sin(1.37*t))*PI/180:.923*sin(.79*t);
     changeLight(night);
     scene.background.set(night?0x0e1a30:0x19344e);
     star.visible=!stormy&&!night;moon.visible=!stormy&&night;
     star.rotation.z=.262*t;
     const dx=.108*sin(.88*t),dy=.038*sin(t*1.93);
     cloud.visible=w!==1;storm.visible=w===3;fair.visible=w!==3;
     cloud.position.set((stormy?0:.273)+dx,(stormy?2.301:2.22)+dy,.119);
     cloud.scale.setScalar(stormy?1.141:.854);
     wet.visible=w===3;snow.visible=ice.visible=w===4;
     bolt.visible=w===3&&!!s.thunder&&(t%6.4)>=.125&&(t%6.4)<=.324;
     strikes[0].visible=t%12.8<6.4;strikes[1].visible=!strikes[0].visible;
     beaconLight.rotation.y=t*1.18;nightBeam.visible=night;
     boat.position.y=.608+.009*sin(t*2.68);
     chop.forEach((p,i)=>{
       const a=t*(1.461+.217*i)+2.11*i;
       p.position.set(.024*sin(a),-.003+.006*cos(1.21*a),.018*sin(.867*a))
     });
     boat.rotation.set(.075*sin(t*2.19),-1.148+.188*sin(t*.91),.085*cos(2.38*t),'YXZ');
     rudder.rotation.y=sin(2.81*t)*.041;
     main.rotation.y=.058*sin(1.79*t);
     jib.rotation.y=.054*sin(2.17*t-.519);
     wake.rotation.y=boat.rotation.y;
     wake.scale.setScalar(1+.074*cos(2.16*t));
     pennant.rotation.y=.196*sin(5.61*t)+.097*sin(3.77*t);
     if(w===3)rain.forEach((m,i)=>{
       const phase=(t*(.864+.061*(i%5))+.7548777*i+.0127*i*i)%1;
       if(i<landing.length){
         const [x,z]=landing[i],u=clamp(phase/.74),f=.51*u+.49*sq(u);
         m.visible=phase<.74;
         m.position.set(x*.61+.079+(x*.39-.079)*u,2.113-1.526*f,.153+.18*z+(.82*z-.153)*u);
         m.scale.setScalar(.451+.513*fade(0,.46,u));
         const p=foam[i],a=clamp((phase-.74)/.26),r=(.119+.996*a)*(.022+.978*fade(1,.93,a));
         p.visible=phase>=.74;p.scale.set(r,.031+.977*bell(a,.973),r)
       }else{
         const a=i*2.396,r=.364+i%3*.113,u=.552*phase+.448*sq(phase);
         const x=r*sin(a),z=.139+.573*cos(a);
         const roof=x<-.012&&z>-.153&&z<.441;
         const tower=x>.16&&z<-.222;
         const h=tower?1.799:roof?1.373:.773;
         m.position.set(x+.068-.194*phase,2.113-(2.113-h)*u,z*(.658+.342*phase));
         m.scale.setScalar(.042+.843*bell(phase,.527))
       }
     });
     if(w===4)flakes.forEach((m,i)=>{
       const a=i*2.396,u=(t*(.211+.023*(i%5))+i*.61803)%1;
       const x=(.219+i%4*.159)*sin(a)+.122*sin(4*u+i+t);
       const z=.61*cos(a)+.153+.091*sin(t*.52+i+u*6.05);
       m.position.set(x,2.118-1.469*u,z);
       m.scale.setScalar(.022+(.733+.133*(i%4))*bell(u,.47));
       m.rotation.set(.31*cos(i+t),.79*sin(a+t),t*1.09+i*.647)
     });

     orbit([0,1.933,0],max(7.273,5.401/view.aspect),view.yaw+.118,.112+view.pitch*.71,36)
   }
 }
};
