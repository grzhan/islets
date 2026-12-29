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
   sweep(base,points,.013,j?0xd8a457:0xb87937,0,248,7)
 }
 const tie=group(base,'',0,2.955,.464);
 ring(tie,0,0,0,.043,.012,brass,3,23).rotation.x=0;
 const brooch=group(tie,'',0,-.159,.13);brooch.rotation.x=-.611;
 cyl(brooch,0,0,0,.122,.122,.036,brass,3,39,.011).rotation.x=PI/2;
 cyl(brooch,0,0,.018,.103,.103,.014,blue,1,39,.004).rotation.x=PI/2;
 const badge=group(brooch,'',0,0,.028);compass(badge,.107);
 stick(tie,[0,-.032,0],[0,-.128,.111],.009,.011,gilt,3,9);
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
 const coast=patch(island,122,35,(u,v)=>{
   const a=u*tau,r=1.134*sqrt(v),x=sin(a)*r,z=cos(a)*r;
   const h=shore(x,z);
   const moss=rgb(0x295632,0x8ab842,.49+.158*sin(11.726*x-3.681*z)+.117*cos(29.74*x+11.412*z)+.12*rnd());
   const c=rgb(0xbba473,moss,fade(.635,.728,h));
   return [x,h,z,c]
 },0xffffff,0,true);
 smoothJoin(coast,122,35);
 // The lower part of the cylinder shows the underwater blue through the foot.
 const tank=patch(island,96,9,(u,v)=>{
   const r=1.053+.104*fade(0,.649,v),a=tau*u;
   const streak=.071*sin(a*15+v)+.069*cos(a*21+2*v);
   const c=rgb(0x092643,0x2ec0bd,.068+.774*v+streak);
   return [...pos(a,r,.32+(seaLevel-.32)*v),c]
 },0xffffff,1);
 smoothJoin(tank,96,9);
 const sea=patch(island,119,41,(u,v)=>{
   const a=tau*u,r=1.156*sqrt(v),x=r*sin(a),z=r*cos(a),b=shore(x,z);
   const ripple=.008*cos(34*z+1.269*sin(8.33*x))+.004*sin(11.*x+45*z+.552);
   const c=rgb(0x154978,0x1baeb2,.552+.183*cos(14*x+sin(5*z))+.23*fade(.22,.766,b));
   c.lerp(color(0xc9f6e7),.096+.206*fade(.42,.595,b)+.711*fade(.009,.014,ripple));
   return [x,seaLevel+ripple*bell(.5*v+.051),z,c]
 },0xffffff,6,true);
 smoothJoin(sea,119,41);
 for(let i=0;i<47;i++){
   const a=i*2.399,r=.822+.201*rnd(),x=r*sin(a),z=r*cos(a),y=shore(x,z);
   if(y<.582)continue;
   const w=.036+.116*rnd();
   const col=rgb(0x524535,0xada087,.223+.637*rnd());
   rock(island,x,y-.027,z,w,w*(1.118+.419*rnd()),w*.828,col)
 }
 for(let i=0;i<63;i++){
   const x=rnd()*1.846-.923;
   let z=-.999;
   for(;z<1.01;z+=.024)if(shore(x,z)<.604)break;
   if(dist(x,z)>1.052)continue;
   const r=.014+.069*rnd();
   rock(island,x,.603,z,r,.59*r,.731*r,rgb(0x67564a,0xebab67,rnd()))
 }
 for(let i=0;i<69;i++){
   const a=tau*rnd(),r=1.128*sqrt(rnd());
   const x=r*sin(a),z=r*cos(a);
   if(shore(x,z)>.59)continue;
   oval(island,x,.596+.004*rnd(),z,.011+.072*rnd(),.004,.008,i%3?0x71d5d5:0xd0f9ed,1,6)
 }
 // Snow on the ridge sits on top of the miniature terrain, with a
 // softly scalloped frozen edge around the boat.
 const snowBed=patch(ice,94,28,(u,v)=>{
   const a=tau*u,r=1.14*sqrt(v),x=sin(a)*r,z=cos(a)*r;
   const y=shore(x,z),c=rgb(0x98bfe2,0xe8eff5,.54+.23*sin(14*x+9*z)+.084*rnd());
   const cover=sq(1.-fade(.47,.912,dist(x-.527,z-.449)));
   return [x,max(y+.042,.621-.222*cover),z,c]
 },0xffffff,0,true);
 smoothJoin(snowBed,94,28);
 function pine(x,z,h){
   const y=max(.601,shore(x,z))-.046;
   cyl(island,x,y+h*.346,z,.024,.038,h*.787,wood,0,8,.005);
   for(let i=0;i<4;i++){
     const bottom=y+h*(.213+.153*i),radius=h*(.286-.039*i),dh=h*(.372-.017*i);
     const open=tau*rnd();
     function branch(u,v,snow){
       const a=u*tau;
       const lobe=.718+.222*cos(7*a+open)+.096*cos(13*a-2*open);
       const rim=1.-.467*fade(.084,.842,v);
       const spray=radius*(1.+.081*cos(7*a+open))*pow(1.-v,.982);
       const r=spray*rim*(snow?1.038:1);
       const height=bottom+dh*(v-.23*(1-v)*lobe)+(snow?.043:0);
       const c=snow?rgb(0x90b6d7,0xe7f2fc,.447+.218*lobe+.219*v):
         rgb(0x0e4945,0x85bb76,.23+.103*i+.29*lobe-.169*v);
       return [x+sin(a)*r,height,z+cos(a)*r,c]
     }
     const limb=patch(island,25,7,(u,v)=>branch(u,v,false),0xffffff);
     smoothJoin(limb,25,7);
     const snow=patch(ice,24,5,(u,v)=>branch(u,v*.926+.074,true),0xffffff);
     smoothJoin(snow,24,5)
   }
 }
 for(const [x,z,h] of [[-.855,-.035,.651],[-.79,-.436,.787],[-.697,-.617,.604],[-.38,-.722,.894],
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
 function window(g,x,y,z,w,h){
   board(g,x,y,z,w+.041,h+.042,.028,ink);
   board(g,x,y,z+.014,w+.022,h+.022,.015,cream);
   box(g,x,y,z+.023,w,h,.009,0xffac2d,2,.001);
   board(g,x,y,z+.028,.01,h,.008,dark);
   board(g,x,y+.014,z+.029,w,.008,.007,dark);
   board(g,x,y-.5*h-.015,z+.018,w+.056,.024,.046,wood)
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
 // A white and vermilion coastal tower with spiral access gallery.
 const beacon=group(island,'',.338,.754,-.418);
 cyl(beacon,0,.029,0,.196,.247,.269,ink,0,31,.017);
 for(let j=0;j<5;j++){
   cyl(beacon,0,.151+.106*j,0,.178-.013*(j+1),.178-.013*j,.107,j%2?red:cream,0,37,.004)
 }
 cyl(beacon,0,.718,0,.186,.136,.076,blue,1,46,.016);
 pipe(beacon,0,.756,0,.186,.009,gilt,41);
 cyl(beacon,0,.841,0,.087,.087,.174,0xffcc49,2,23);
 pipe(beacon,0,.841,0,.167,.007,bronze,41);
 for(let i=0;i<10;i++){
   const a=tau*i/10;
   cyl(beacon,...pos(a,.167,.794),.005,.005,.088,ink,0,6);
   if(i%2===0)cyl(beacon,...pos(a,.091,.835),.007,.007,.183,ink,0,6)
 }
 for(let j=0;j<4;j++){
   const a=j*1.7,r=.167-.013*j;
   const plank=board(beacon,...pos(a,r,.204+j*.107),.049,.063,.017,ink);
   plank.rotation.y=a
 }
 turn(beacon,0,.903,0,[[0,-.007],[.148,-.007],[.151,.014],[.129,.033],[.069,.076],[.021,.112],[0,.114]],red,0,39);
 oval(beacon,0,1.024,0,.026,.037,.026,gilt,3,14);
 k.aura(root,.338,1.589,-.418,.238,0xffc556,.256,.376);
 const beaconLight=group(root,'Beacon',.338,1.589,-.418);
 // Twin patches of warm light revolving about the Fresnel lens.
 for(const side of [-1,1]){
   const beam=patch(beaconLight,14,13,(u,v)=>{
     const a=v*tau,r=.042+u*.069;
     return [side*(.088+u*.447),r*sin(a),r*cos(a),0xffd787,.392*sq(1-u)]
   },glass(.481,true));
   smoothJoin(beam,14,13,false)
 }
 // A pier with small pilings, mooring ropes, and a bobbing sailboat.
 const dock=group(island,'',-.088,.703,.687);dock.rotation.y=.241;
 for(let j=0;j<10;j++){
   const z=-.224+.048*j;
   board(dock,0,.023-.004*j,z,.234,.021,.046,j%2?0xc57a36:0x9a552e)
 }
 for(const d of [-1,1]){
   for(let i=0;i<3;i++){
     const z=-.194+i*.198;
     cyl(dock,.101*d,-.024,z,.014,.021,.217,wood,0,9);
     cyl(dock,.101*d,.089,z,.019,.019,.021,cream,0,9)
   }
   sweep(dock,[[.106*d,.055,-.196],[.115*d,.031,-.096],[.106*d,.061,0],[.106*d,.017,.089],[.113*d,.071,.204]],
     .0056,brass,0,17,5)
 }
 for(let i=0;i<5;i++){
   board(dock,-.031+.008*i,.137-.026*i,-.368+.033*i,.203,.033,.062,i%2?wood:0x9a5b31,.004)
 }
 board(dock,0,.013,-.312,.17,.217,.124,wood,.006);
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
 const boat=group(root,'Boat',.472,.618,.51);
 const hull=patch(boat,31,15,(u,v)=>{
   const a=v*PI*2,r=bell(u,.66);
   const c=cos(a)>.31?rgb(0x67442c,0xf8d69c,r):rgb(0x0e6875,0x54baae,sin(a));
   return [r*sin(a)*.093,.057*cos(a)+.026*sq(2*u-1),(u-.5)*.43,c]
 },0xffffff);
 smoothJoin(hull,31,15,false);
 cyl(boat,0,.203,.001,.006,.008,.334,wood,0,7);
 for(const d of [-1,1]){
   const sail=patch(boat,8,9,(u,v)=>{
     const y=.079+u*(d>0?.271:.213);
     const z=d*(.011+.143*v*(1-u));
     const c=d<0&&u<.35?0xe6491b:0xfff3cd;
     return [.045*bell(v)*bell(u)*(.861-.172*u),y,z,c]
   },0xffffff)
 }
 patch(boat,6,2,(u,v)=>[.006*sin(u*7),.374-.038*v*(1-u),-.073*u],0xff7b37,2);
 const wake=group(root,'Wake',.473,.61,.519);
 for(let j=0;j<3;j++){
   const m=ring(wake,0,j*.002,0,.147+.046*j,.004,0xafeee4,2,37,5);
   m.scale.y=1.314
 }

 // Daytime sea, snow and the keeper's windows also have a moonlit tint.
 const lightDir=vec(-1.147,1.32,.682).normalize();
 function moonlight(p,n,c,finish){
   if(finish===2)return color(0xffa52c);
   const light=clamp(n.dot(lightDir)),lift=.24*c.r+.597*c.g+.1633*c.b;
   const halo=(x,y,z,r)=>sq(1.-clamp(dist(dist(x-p.x,z-p.z),y-p.y)/r));
   const gold=.92*halo(.338,1.592,-.417,.572)+.86*halo(-.29,1.003,.452,.673)+.661*halo(-.114,.968,.077,.367);
   const tint=c.clone();
   tint.r=c.r*(.068+.12*light+1.521*gold)+lift*.061;
   tint.g=c.g*(.167+.19*light+.681*gold)+lift*.093;
   tint.b=c.b*(.313+.206*light+.196*gold)+lift*.191+.033;
   return tint
 }
 Object.assign(island.userData,{night:'MoonBay',relight:moonlight});
 Object.assign(ice.userData,{night:'MoonIce',relight:moonlight});
 const changeLight=k.previewLight([island,ice]);
 const star=group(root,'Sun',-.294,2.272,-.128);
 const sun=patch(star,46,26,(u,v)=>{
   const a=tau*u,x=.31*sin(PI*v)*sin(a),y=-.31*cos(PI*v),z=.31*sin(PI*v)*cos(a);
   const gold=rgb(0xf89213,0xffe442,.613+.437*y+.514*z+.042*sin(11*a));
   return [x,y,z,gold]
 },0xffffff,2);
 smoothJoin(sun,46,26,true,true);
 k.aura(star,0,0,0,.637,0xffaf29,.611,.493,11,21);
 for(let i=0;i<14;i++){
   const a=i*tau/14,r=i%2?.421:.464,l=i%2?.053:.09;
   const ray=oval(star,r*cos(a),r*sin(a),0,l,.021,.023,0xffbf34,2,12);
   ray.rotation.z=a
 }
 const moon=group(root,'Night',-.287,2.269,-.155);
 const crescent=new T.Shape();
 crescent.moveTo(-.103,.371);crescent.bezierCurveTo(-.256,.13,-.067,-.284,.332,-.138);
 crescent.bezierCurveTo(.035,-.613,-.571,-.26,-.376,.17);
 crescent.bezierCurveTo(-.289,.332,-.16,.369,-.103,.371);
 mesh(moon,new T.ExtrudeGeometry(crescent,{depth:.083,curveSegments:28,bevelSegments:4,bevelSize:.019,bevelThickness:.031}),0xffe6a7,2,0,0,-.047);
 k.aura(moon,-.166,-.149,0,.461,0xffcf7e,.194,.124,11,18);
 for(let i=0;i<11;i++){
   const a=i*2.396,r=i%2?.54:.433;
   const p=group(moon,'',r*sin(a)+.263,r*.757*cos(a)+.066,.11*cos(2*a));
   p.rotation.z=.183*sin(i*2.39);
   const h=.028+.037*rnd();
   for(let j=0;j<3;j++){
     const star=oval(p,0,0,0,.007,j?h*.686:h,.007,0xfff0bf,2,9);
     if(j===1)star.rotation.z=PI*.5;
     if(j===2)star.rotation.x=PI*.5
   }
 }
 // A sculpted cumulus with a broad, shaded underside. The darker rain
 // cloud has its own color gradients from charcoal to pale silver.
 const cloud=group(root,'Cloud',0,2.141,.119);
 const lobes=[[0,-.019,.01,.636,.196,.338],[-.422,-.037,.016,.281,.194,.22],
   [-.243,.063,.02,.261,.214,.26],[.038,.118,-.043,.317,.28,.318],[.331,.038,.021,.232,.258,.243],
   [.506,-.073,0,.192,.162,.182],[.08,-.056,.167,.274,.176,.259],[-.29,-.068,.173,.211,.177,.196],
   [.293,-.041,-.127,.324,.176,.223]];
 const fair=group(cloud,'FairCloud');
 k.cluster(fair,lobes,(x,y,z)=>{
   const density=fade(-.243,.274,y-.129*x+.176*z);
   const c=rgb(0x628aad,0xeafaff,.169+.729*density);
   c.lerp(color(0xffcf9e),.116*fade(-.089,.306,y)*fade(.317,-.571,x));
   return [c]
 },0xffffff,88,45,.396);
 const storm=group(cloud,'RainCloud',0,-.029,0);
 k.cluster(storm,lobes,(x,y,z)=>{
   const light=fade(-.268,.179,y-.178*x+.143*z);
   return [rgb(0x284663,0xb3cbe0,.084+.814*light)]
 },0xffffff,72,36,.413);
 storm.scale.set(1.03,.912,1.036);
 const bolt=group(root,'Bolt',.081,1.978,.163);
 const flash=new T.Shape();
 flash.moveTo(.032,.035);flash.lineTo(-.178,-.262);flash.lineTo(-.054,-.242);
 flash.lineTo(-.152,-.479);flash.lineTo(.104,-.155);flash.lineTo(-.022,-.177);flash.lineTo(.098,.018);flash.closePath();
 mesh(bolt,new T.ExtrudeGeometry(flash,{depth:.038,bevelSize:.006,bevelThickness:.007,bevelSegments:2}),0xffe645,2,0,0,.293);
 k.aura(bolt,-.011,-.079,.294,.274,0xd2d9ff,.221,.037);
 const wet=group(root,'Drops'),snow=group(root,'Flurry'),flakes=[];
 for(let i=0;i<20;i++){
   const flake=group(snow,'Snow'+i),rain=group(wet,'Rain'+i);
   const body=patch(rain,9,9,(u,v)=>{
     const a=tau*u,r=.021*bell(v,.586)*(1.289-.826*v);
     const c=rgb(0x54b2ef,0xefffff,.393+.414*cos(a)+.168*cos(8*v));
     return [sin(a)*r+.029*v,(v-.5)*.174,cos(a)*r,c]
   },0xffffff,2);
   smoothJoin(body,9,9,true,true);
   oval(rain,.11,.161,.061,.009,.044,.009,0x8de4ff,2,6).rotation.z=-.146;
   const flurry=group(flake);
   for(let j=0;j<6;j++){
     const p=group(flurry);p.rotation.z=j*PI/3;
     board(p,0,.023,0,.006,.048,.007,0xe7fdff,0);
     for(const side of [-1,1]){
       const branch=board(p,side*.009,.032,0,.005,.028,.006,0xd4f5ff,0);
       branch.rotation.z=-side*.732
     }
   }
   oval(flake,0,0,0,.01,.01,.012,0xffffff,2,7);
   const floret=group(flake,'',.108,.236,.138);
   floret.scale.setScalar(.61);
   for(let j=0;j<3;j++){
     const frost=box(floret,0,0,0,.009,.087,.009,0xf4fbff,2,0);
     frost.rotation.z=j*PI/3
   }
   flakes.push({rain,flake})
 }
 const foam=[];
 for(let i=0;i<6;i++){
   const p=group(wet,'Splash'+i);
   ring(p,0,0,0,.069,.005,0xabe9fb,2,16,5);
   for(let j=0;j<3;j++){
     const a=j*2.09;
     oval(p,...pos(a,.062,.021),.006,.017,.006,0xb2e2f9,2,6)
   }
   foam.push(p)
 }
 return {
   fps:24,tap(){s.weather=1+((s.weather??2)%4)},
   draw(t){
     const w=s.weather||3,night=!!s.night,stormy=w>2;
     vane.rotation.y=.923*sin(.79*t);
     changeLight(night);
     scene.background.set(night?0x0e1a30:0x19344e);
     star.visible=!stormy&&!night;moon.visible=!stormy&&night;
     star.rotation.z=.262*t;
     const dx=.108*sin(.88*t),dy=.038*sin(t*1.93);
     cloud.visible=w!==1;storm.visible=w===3;fair.visible=w!==3;
     cloud.position.set((stormy?0:.273)+dx,(stormy?2.301:2.22)+dy,.119);
     cloud.scale.setScalar(stormy?1.141:.854);
     wet.visible=w===3;snow.visible=ice.visible=w===4;
     bolt.visible=w===3&&!!s.thunder&&(t%6.4)>.125&&(t%6.4)<.324;
     beaconLight.rotation.y=t*1.18;
     boat.position.y=.615+.012*sin(t*2.68);
     boat.rotation.set(.075*sin(t*2.19),-1.148+.188*sin(t*.91),.085*cos(2.38*t),'YXZ');
     wake.scale.setScalar(.907+.161*cos(2.16*t));
     for(const [i,{rain,flake}] of flakes.entries()){
       const a=i*2.396,u=(t*(w===4?.287:1.038)+i*.4937)%1;
       const x=(.361+i%3*.146)*sin(a)+(w===4?.107*sin(4*u+i+t):-.129*u);
       const h=.664+.043*cos(a+.321),z=.613*cos(a)+.141;
       const m=w===4?flake:rain;
       m.position.set(x,2.113-(2.113-h)*u,z);
       m.scale.setScalar(.36+(w===4?.933:.732)*bell(u,.481));
       if(w===4)flake.rotation.set(.31*cos(i+t),.61*sin(a+t),t*1.09+i*.647)
     }
     if(w===3)foam.forEach((p,i)=>{
       const u=(t*1.336+i*.612)%1;
       p.position.set(-.294+i*.207,.612,.781-.116*sin(i*1.723)-.021*i);
       p.scale.set(.124+.961*u,.027+bell(u),.124+.961*u)
     });
     orbit([0,1.933,0],max(7.273,5.401/view.aspect),view.yaw+.118,.112+view.pitch*.71,36)
   }
 }
};
