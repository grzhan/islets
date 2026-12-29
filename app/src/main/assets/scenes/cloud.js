
// A small observatory under glass. Preset weather can be shown without a
// connection. The native volume also follows the user's active weather card.
scenes[115]=function(k){
 const {T,scene,root,state:s,view,rnd,PI,tau,sin,cos,abs,sqrt,min,max,clamp,vec,color,rgb,
   group,mesh,oval,cyl,box,ring,stick,arc,patch,rock,lights,dir,orbit}=k;
 lights(1.044,0xd8f1ff,0xdeb48e);
 scene.background=color(0x16324a);
 const bottle=group(root,'Bottle'),brass=0xe1b069,ink=0x134962;
 const glass=(tint,opacity)=>new T.MeshPhongMaterial({color:tint,shininess:92,specular:0xd2f7ff,transparent:true,opacity,depthWrite:false,side:T.DoubleSide});
 function vessel(points,c) {
   const geom=new T.LatheGeometry(points.map(([x,y])=>new T.Vector2(x,y)),48);
   return mesh(bottle,geom,c,1)
 }
 // Pedestal, rounded shoulders, thick neck, twine and a little brass vane.
 cyl(bottle,0,.107,0,1.065,1.001,.162,ink,1,44);
 ring(bottle,0,.063,0,1.019,.027,brass,3,56);
 cyl(bottle,0,.187,0,1.,1.041,.108,brass,3,42);
 cyl(bottle,0,.237,0,.94,1.014,.077,0x2e677e,1,46);
 const silhouette=[[.73,.23],[.894,.246],[.994,.317],[1.066,.439],[1.095,.557],[1.101,.795],[1.101,2.177],[1.078,2.403],[1.02,2.572],[.944,2.67],[.813,2.773],[.508,2.957],[.412,3.061],[.385,3.164],[.385,3.26]];
 vessel(silhouette,glass(0x6acfef,.105));
 vessel([[.372,3.12],[.451,3.205],[.451,3.328],[.369,3.383],[.348,3.332],[.348,3.14]],glass(0x92edfb,.351));
 ring(bottle,0,3.312,0,.424,.032,0x94dce4,3);
 ring(bottle,0,.371,0,1.007,.022,0x96c9c9,3,52);
 ring(bottle,0,.428,0,1.049,.012,0xe1fff1,3,52);
 for(const a of [-1.27,1.21,2.37,-2.97]){
   const line=glass(0xc2fcff,.493);
   const points=silhouette.slice(4,11).map(([r,y])=>[(r+.013)*sin(a),y,(r+.013)*cos(a)]);
   points.splice(2,0,[1.107*sin(a),1.66,1.107*cos(a)]);
   arc(bottle,points,.014,line,1,27,5);
   const j=a+.09;
   arc(bottle,silhouette.slice(6,10).map(([r,y])=>[(r+.015)*sin(j),y,(r+.015)*cos(j)]),.024,line,1,11,5)
 }
 cyl(bottle,0,3.421,0,.359,.317,.298,0xab673e,0,32);
 ring(bottle,0,3.516,0,.342,.018,0xd49d62,1);
 for(let i=0;i<3;i++)ring(bottle,0,3.114-.034*i,0,.388+.012*i,.023,i===1?0x6c3723:brass,1);
 const vane=group(root,'WeatherVane',0,3.563,0);
 stick(vane,[0,0,0],[0,.38,0],.014,.014,brass,3);
 oval(vane,0,.353,0,.044,.052,.044,brass,3,12);
 stick(vane,[-.262,.205,0],[.26,.205,0],.019,.019,brass,3);
 stick(vane,[.197,.205,0],[.333,.205,0],.091,0,brass,3,4);
 for(const d of [-1,1])stick(vane,[-.138,.205,0],[-.277,.205+.079*d,0],.03,.038,0xf4bd68,3,5);
 // Landscape inside the bottle.
 cyl(bottle,0,.399,0,.997,.881,.307,0x397f81,1,48);
 oval(bottle,0,.514,0,1.015,.113,1.015,0x55b7a4,1,42);
 oval(bottle,.33,.578,.21,.637,.073,.597,0x40abdd,1,27);
 oval(bottle,-.39,.602,.104,.563,.238,.733,0x86bb62,0,25);
 for(let i=0;i<29;i++){
   const a=i*2.399,r=.745+rnd()*.152;
   const x=sin(a)*r,z=cos(a)*r;
   if(x>-.13&&z>0)continue;
   rock(bottle,x,.587,z,.113,.054+rnd()*.124,.12,i%2?0x86846f:0xd9cda2)
 }
 const ice=group(root,'Snowcap');
 const pine=(x,z,h)=>{
   cyl(bottle,x,.674,z,.027,.036,.32,0x895f41,0,8);
   for(let j=0;j<3;j++){
     const y=.741+h*(.177+j*.192);
     const a=h*(.247-j*.044);
     cyl(bottle,x,y,z,.001,a,h*.485,[0x166458,0x28845d,0x5eaa70][j],0,10);
     cyl(ice,x,y+h*.067,z,.001,a*.821,h*.396,0xe4fbff,0,10)
   }
 };
 for(let i=0;i<7;i++){
   const a=1.82+i*.525;
   pine(.804*sin(a),.806*cos(a),.519+.384*rnd())
 }
 // Keeper's cottage
 const hut=group(bottle,'Cabin',-.288,.781,.223);
 hut.rotation.y=.22;
 box(hut,0,.146,0,.452,.331,.356,0xffe3a8);
 for(const i of [-1,1])box(hut,i*.135,.354,0,.371,.063,.495,0xc44e33).rotation.z=-i*.693;
 box(hut,0,.364,0,.194,.194,.348,0xffe8ad).rotation.z=.785;
 box(hut,.111,.139,.184,.113,.264,.021,0x865338);
 for(const d of [-1,1]){
   box(hut,-.103,.163,.186,.126,.113,.019,0xffb945,2);
   box(hut,.23*d,.165,0,.015,.122,.126,0xffdd7b,2);
   box(hut,-.103,.163,.197,.013,.13,.008,0x8e543a)
 }
 box(hut,-.154,.435,-.085,.064,.182,.063,0x9e5141);
 for(let j=0;j<6;j++){
   const a=j*1.441,d=.056+j*.007;
   oval(bottle,.454+.274*sin(a),.646,.315+.191*cos(a),d,.009,d*.7,0xbaf3fc,1,10)
 }
 const sun=group(root,'Sun',.161,2.11,-.192);
 oval(sun,0,0,0,.362,.362,.318,0xffc633,2,27);
 for(let i=0;i<12;i++){
   const a=i*tau/12;
   stick(sun,[.443*sin(a),.443*cos(a),0],[.553*sin(a),.553*cos(a),0],.034,.028,0xffbc3d,2,8)
 }
 const night=group(root,'Night',.22,2.146,-.197);
 const crescent=new T.Shape();
 crescent.moveTo(-.103,.377);crescent.bezierCurveTo(-.269,.132,-.057,-.28,.346,-.148);
 crescent.bezierCurveTo(.028,-.625,-.583,-.255,-.38,.17);
 crescent.bezierCurveTo(-.292,.337,-.16,.369,-.103,.377);
 mesh(night,new T.ExtrudeGeometry(crescent,{depth:.059,bevelSegments:2,bevelSize:.013,bevelThickness:.033}),0xffedb8,2);
 for(let i=0;i<7;i++){
   const a=tau*i/7;
   oval(night,.49*sin(a),.446*cos(a),.062,.027,.028,.026,0xffefbb,2,8)
 }
 const cloud=group(root,'Cloud',0,2.16,.036);
 for(const [x,y,z,a,b] of [[-.428,-.058,.158,.317,.211],[.406,-.021,.134,.324,.207],[-.17,.077,.147,.316,.316],[.14,.134,.095,.278,.227],[.089,-.101,.156,.371,.193],[.03,.03,-.148,.479,.267]]){
   oval(cloud,x,y,z,a,b,b*.904,0xcde4f2,0,16)
 }
 const bolt=group(root,'Bolt',.126,1.824,.028);
 arc(bolt,[[0,0,0],[-.147,-.28,0],[.083,-.26,0],[-.093,-.551,0]],.033,0xffec63,2,8,5);
 const wet=group(root,'Drops'),snow=group(root,'Flurry'),flakes=[];
 for(let i=0;i<20;i++){
   const flake=group(snow,'Snow'+i),rain=group(wet,'Rain'+i);
   oval(rain,0,0,0,.016,.079,.017,0x67d9ff,2,8).rotation.z=-.112;
   for(let j=0;j<3;j++)box(flake,0,0,0,.014,.099,.014,0xf5ffff,2).rotation.z=j*PI/3;
   flakes.push({rain,flake})
 }
 return {
   fps:24,tap(){s.weather=1+((s.weather??2)%4)},
   draw(t){
     const w=s.weather||3;
     vane.rotation.y=.919*sin(.79*t);
     sun.visible=w<=2&&!s.night;night.visible=w<=2&&!!s.night;
     sun.rotation.z=.262*t;cloud.visible=w!==1;cloud.position.set(.136*sin(.88*t),2.16+.061*sin(t*1.93),.036);
     wet.visible=w===3;snow.visible=ice.visible=w===4;bolt.visible=false;
     for(const [i,{rain,flake}] of flakes.entries()){
       const a=i*2.396,u=(t*(w===4?.312:1.422)+i*.519)%1;
       const x=(.364+i%3*.156)*sin(a)+(w===4?.127*sin(4*u+i+t):-.124*u);
       (w===4?flake:rain).position.set(x,2.096-1.57*u,.65*cos(a));
       flake.rotation.z=t*1.09+i*.647
     }
     orbit([0,1.96,0],max(6.95,5.23/view.aspect),view.yaw+.13,.114+view.pitch*.72,36)
   }
 }
};
