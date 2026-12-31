// A memory is one scene and one camera. Both existing rigs keep their
// articulated poses, surface details and outfits, without their own stands.
scenes[8200]=function(k){
 const {T,root,view,state:s,rnd,PI,tau,sin,cos,max,abs,clamp,rgb,
   group,oval,ring,mesh,patch,smoothJoin,sweep,orbit}=k;
 const stage=group(root,'FloatingGarden');
 const mate=group(stage,'IslandMate',-1.079,-.219,.064);
 const grove=group(stage,'IslandTree',1.088,-.023,-.12);
 mate.scale.setScalar(.888);mate.rotation.y=.153;
 grove.scale.setScalar(.656);grove.rotation.y=-.105;
 k.lights(.986,0xfffbf5,0xe7bfc6);
 const uniforms={uT:{value:0},aspect:{value:2},theme:{value:s.skyStyle||0}};
 k.backdrop(homeSky(false)+islandSky(false)+`
  uniform float theme;
  void main(){gl_FragColor=vec4(islandSky(vUv,aspect,uT,theme),1.);}
 `,uniforms);
 const stand=target=>({...k,root:target,islandRoot:root,lights(){},dir(){},shade(){},orbit(){},backdrop(){}});
 const park=s.landmark?isleLandscape(k,stage):null;
 const buddy=!park && s.species>=0?scenes[82](stand(mate)):null;
 const plant=park?null:scenes[109](stand(grove));
 const air=park?null:homeAtmosphere(k,true);
 const gold=0xffc754;
 if(!buddy&&!park){
   // No preview of a species or a result before the free hatch.
   const egg=group(mate,'IslandEgg',0,1.105,0);
   const shell=patch(egg,72,52,(u,v)=>{
     const a=tau*u,b=PI*v,h=-cos(b),r=.706*sin(b)*(1-.19*h);
     const coast=-.206+.116*cos(7*a)+.03*sin(15*a);
     const blue=rgb(0x049595,0x9ff4d3,.51+.55*h);
     const ivory=rgb(0xc8efe2,0xffedbc,.54+.57*h);
     const tint=blue.lerp(ivory,clamp(23*(h-coast)));
     return [r*sin(a),.879*h,r*cos(a),tint]
   },0xffffff,1);
   smoothJoin(shell,72,52,true,true);
   for(let i=0;i<10;i++){
     const a=i*tau/10,y=-.466+.057*sin(3*a),r=.706*Math.sqrt(1-y*y)*(1-.19*y);
     const point=group(egg,'',r*sin(a),y*.879,r*cos(a));
     point.rotation.y=a;point.rotation.x=.29;
     oval(point,0,0,0,.049,.109,.035,gold,3,12).rotation.z=.23
   }
   for(let i=0;i<3;i++)ring(mate,0,.283+.04*i,0,.619-i*.085,.069,0xe1a151,0,46)
 }

 // A moss cap, a narrow gilt seam and layers of basalt. The wide flat part
 // seats both models. Trailing vines root just behind the rounded lip.
 const rim=a=>1+.013*cos(7*a)+.009*cos(11*a)+.013*sin(5*a);
 const site=(a,r,y)=>[3.046*sin(a)*r*rim(a),y,1.772*cos(a)*r*rim(a)];
 const profile=[
   [0,-.641,0x2c496d],[.41,-.599,0x305471],[.61,-.534,0x3f7280],[.81,-.428,0x508784],
   [.912,-.311,0x36666b],[.979,-.23,0x33686c],[.992,-.177,0x44817a],
   [1,-.098,0x469879],[1.003,-.065,0x5cac71],[1,-.043,0x74c36d],
   [.979,-.009,0xaed97a],[.938,0,0xaddb7e],[.818,0,0x9dd883],[.42,0,0x97d889],[0,0,0x8fd793]];
 const earth=patch(stage,126,profile.length-1,(u,v,i,j)=>{
   const a=tau*u,[r,h,tone]=profile[j];
   const w=j<6?(.052*cos(7*a)+.032*cos(15*a))*(6-j)/6:0;
   return [...site(a,r,h+w*r),rgb(tone,0xffe898,.101+.064*sin(9*a+v)*cos(a+v*3))]
 },0xffffff,0);
 smoothJoin(earth,126,profile.length-1,true,true);
 const seam=patch(stage,130,8,(u,v)=>{
   const a=tau*u,b=tau*v;
   return site(a,.998+.007*sin(b),-.157+.021*cos(b))
 },gold,3,true);
 smoothJoin(seam,130,8);
 for(let i=0;i<14;i++){
   const a=.2+i*2.4,r=.72+.16*rnd(),[x,y,z]=site(a,r,-.336);
   const rock=mesh(stage,new T.DodecahedronGeometry(.21+.113*rnd(),0),i%3===0?0x447b78:0x477187,4,x,y,z);
   rock.scale.set(1.1,.67+.53*rnd(),.81);rock.rotation.z=a
 }
 function leaflet(p,x,y,z,size,a,tint,down=false){
   const l=oval(p,x,y,z,size*.42,size,size*.211,tint,0,10);
   l.rotation.order='YXZ';l.rotation.y=a;
   l.rotation.x=down?-.43:.567+.416*rnd();l.rotation.z=down?.58:.23;
 }
 for(let i=0;i<57;i++){
   const a=tau*i/57+.026*rnd(),[x,y,z]=site(a,.91+.054*rnd(),-.024);
   const size=(.079+.132*rnd())*(cos(a)>.37?.49:1.1);
   const h=size*.632;
   for(let j=0;j<3;j++)leaflet(stage,x,y+h,z,size*(.71+.37*rnd()),a+2.09*j,
     [0x289b76,0x91c953,0x4abe73,0x479e65][(i+j)%4]);
   if(i%3!==0||cos(a)>-.09)continue;
   k.stick(stage,[x,y,z],[x,y+2.07*size,z],.013,.01,0x458e54,0,6);
   const bloom=group(stage,'',x,y+2.07*size,z);
   bloom.rotation.order='YXZ';bloom.rotation.y=.36*sin(a);bloom.rotation.x=-.536;
   const r=.029+.018*rnd(),tint=[0xffc747,0xff8c71,0xfff4c4,0xf4aff7][i%4];
   for(let j=0;j<5;j++){
     const b=tau*j/5;
     oval(bloom,sin(b)*r,cos(b)*r,0,r*.68,r*.923,r*.336,tint,1,8).rotation.z=-b
   }
   oval(bloom,0,0,r*.27,r*.61,r*.61,r*.47,0xffb427,1,9)
 }
 // The most recent care day sits at the front of the garden. Older flowers
 // spread out to either side. One flower changes colour when both cards are
 // played, and all 28 flowers stay in view across a diary page turn.
 const petals=[5,8,4,6];
 const blooms=[];
 let newest;
 for(let i=0;i<Math.min(28,s.blooms||0);i++){
   const style=s['flower'+i]-1;
   if(!(style>=0&&style<12))continue;
   const type=style%3,n=petals[Math.floor(style/3)];
   const a=Math.ceil(i/2)*.119*(i%2?-1:1);
   const [x,,z]=site(a,.939+.037*cos(.5*PI*i+.19));
   const lift=.125+.031*sin(i*1.4);
   stickBloom(x,lift,z,i);
   const b=group(stage,park?'PageBloom'+i:(i?'':'TodayFlower'),x,lift,z);
   if(park)blooms.push({b,lift});
   if(!i)newest=b;
   b.rotation.order='YXZ';b.rotation.y=.26*sin(a);b.rotation.x=-.559;
   b.rotation.z=i*2.239;
   const r=park?.081:(i?.061:.087),tint=[0xff7794,0x61c7ff,0xffba2e][type];
   for(let j=0;j<n;j++){
     const q=tau*j/n;
     const petal=oval(b,sin(q)*r,cos(q)*r,0,r*(n>6?.452:.631),r*.846,r*.316,tint,1,8);
     petal.rotation.z=-q
   }
   oval(b,0,0,r*.25,r*.579,r*.579,r*.428,type===2?0xff8736:0xffcc56,1,10);
   oval(b,0,0,r*.543,r*.32,r*.32,r*.147,0xfff9d2,2,8)
 }
 function stickBloom(x,y,z,i){
   k.stick(stage,[x,0,z],[x,y,z],.014,.012,0x339055,0,6);
   leaflet(stage,x,.043,z,.064,1.45+i*.46,0x62c664)
 }
 for(const a of [-1.31,-1.04,-.97,-.567,.267,.802,.928,1.414,2.73,4.1]){
   const depth=.261+.307*rnd(),node=q=>site(a+.034*sin(4*q),.951+.094*sin(2.19*q),.01-depth*q);
   sweep(stage,[0,.22,.47,.74,1].map(node),.009,0x408363,0,13,5);
   for(let i=0;i<6;i++){
     const [x,y,z]=node((i+1)/6);
     leaflet(stage,x,y,z,.073+.027*rnd(),a+(i%2?-.61:2.28),i%2?0x68c66f:0x8ed460,true)
   }
 }

 // Side clouds stay below the stage as the camera moves. Pieces on the far
 // bank share pivots and take their colour from the saved sky.
 const clouds=[],sky=s.skyStyle||0;
 for(let i=0;i<8;i++){
   const left=i%2===0,dir=left?-1:1;
   const bank=group(root,'Cloud'+i);
   bank.userData.skipShadow=true;
   const hue=sky===1?0x747bb1:sky===3?0x6e94bd:sky===2?0xffd2c4:0xc5ebf7;
   const h=.299+.248*rnd(),w=1.36-i*.078;
   k.cluster(bank,[[0,0,0,w,h*.44,.363],
       [-.49*w,h*.24,0,w*.34,h*.53,.386],[.43*w,h*.2,0,w*.37,h*.64,.438],
       [w*(rnd()-.5)*.45,h*.4,0,w*.39,h,.47]],
     (_,y)=>[rgb(hue,0xfff1dc,(sky%2?.147:.486)*clamp(.26+y/h))],0xffffff,40,19,.16);
   clouds.push({bank,dir})
 }

 const mail=group(stage,'GiftOfLight');
 mail.userData.skipShadow=true;
 const heart=new T.Shape();
 heart.moveTo(0,-.118);
 heart.bezierCurveTo(-.266,.054,-.078,.194,0,.067);
 heart.bezierCurveTo(.078,.194,.266,.054,0,-.118);
 mesh(mail,new T.ExtrudeGeometry(heart,{depth:.052,bevelSegments:3,bevelSize:.016,bevelThickness:.021}),0xff755f,1);
 const sparks=Array.from({length:14},(_,i)=>{
   const point=group(stage,'FireTrail'+i);
   point.userData.skipShadow=true;
   oval(point,0,0,0,.041,.041,.041,i%2?0xffeb8d:0xffac66,2,9);
   return point
 });
 let sent=-50,fromTree=false,received=false;
 function flight(q){
   const u=fromTree?1-q:q;
   return [-.717+1.438*u,1.188+.39*u+3.69*q*(1-q),.936+.211*sin(q*PI)]
 }
 const pulse=(q)=>q<=0||q>1?0:sin(PI*q)*sin(2*PI*q);
 const bob=t=>.039*sin(t*1.43)+.013*sin(t*.73);
 // Bound the oval island, the trailing vines and each half of the portrait
 // separately. Solve the two vertical frustum planes at the current angle.
 // This keeps the near side in frame without shrinking a front-on portrait.
 const bounds=[
   [0,-.764,0,3.08,1.793], [0,-.264,0,3.25,1.963], [0,.33,0,3.17,1.85],
   [-1.08,2.428,.06,.543,.51], [1.08,2.798,-.12,.649,.603],
   [1.08,2.331,-.12,1.08,1.06], [0,2.57,.918,.24,.205]
 ];
 function compose(){
   const pitch=.169+view.pitch,c=cos(pitch),h=sin(pitch),u=cos(view.yaw),v=sin(view.yaw);
   const f=1/(Math.tan(33*PI/360)*.965),w=f/view.aspect;
   let top=0,bottom=0,side=0;
   for(const [x,y,z,rx,rz] of bounds){
     const depth=v*x+u*z,reach=Math.hypot(v*rx,u*rz);
     top=max(top,y*(h+f*c)+(c-f*h)*depth+abs(c-f*h)*reach);
     bottom=max(bottom,y*(h-f*c)+(c+f*h)*(depth+reach));
     for(const a of [-w,w]){
       const m=c*v+a*u,n=c*u-a*v;
       side=max(side,h*y+m*x+n*z+Math.hypot(m*rx,n*rz))
     }
   }
   const mid=(top-bottom)/(2*f*c);
   orbit([0,mid,0],max(side,(top+bottom)/2)-h*mid,view.yaw,pitch,33)
 }
 return {
   fps:20,mate,grove,softShadow:{target:[0,.82,0],span:3.53},
   sync(current,previous){plant?.sync(current,previous)},
   prepareGL(renderer){buddy?.prepareGL(renderer);plant?.prepareGL(renderer)},
   release(){buddy?.release?.();plant?.release?.()},
   drag(x,y){
     view.yaw=clamp(view.yaw+x*3.36,-.69,.69);
     view.pitch=clamp(view.pitch+y*1.39,-.097,.18)
   },
   tap(x,y){
     if(park){park.tap();return}
     if(plant?.hitsChime(x,y))return true;
     if(view.time-sent<.618)return;
     sent=view.time;fromTree=x>.5;received=false;
     if(!fromTree)buddy?.tap(.81)
   },
   draw(t){
     uniforms.uT.value=t;uniforms.aspect.value=view.aspect;
     const q=(t-sent)/.887;
     stage.position.y=bob(t);
     if(park){
       for(const [i,{b,lift}] of blooms.entries()){
         const active=s.playing===i;
         b.scale.setScalar(active?1.73:1+.039*sin(t*2.21+i));
         b.position.y=lift+(active?.179:0)
       }
     }else if(newest)newest.scale.setScalar(1+.047*sin(t*2.21));
     if(q>=1&&!received){received=true;if(fromTree)buddy?.tap(.89)}
     grove.rotation.z=.054*pulse((q-(fromTree?0:1))*1.16);
     if(!buddy)mate.rotation.z=.107*pulse((q-(fromTree?1:0))*1.16);
     compose();
     plant?.draw(t);buddy?.draw(t);air?.(t);park?.draw(t);
     mail.visible=q>=0&&q<1;
     if(mail.visible){
       mail.position.set(...flight(q));mail.scale.setScalar(.49+.72*sin(PI*q));
       mail.quaternion.copy(k.camera.quaternion);mail.rotateY(.284*sin(t*7))
     }
     sparks.forEach((p,i)=>{
       const u=q-i*.019;
       p.visible=u>=0&&u<1;
       if(p.visible){
         p.position.set(...flight(u));p.position.x+=sin(i*2)*.06;
         p.position.y+=.09*cos(i*5.04);p.scale.setScalar(.95-.052*i)
       }
     });
     for(const [i,{bank,dir}] of clouds.entries()){
       const a=i>>1,z=8.9+a*1.31,span=z*Math.tan(k.camera.fov*PI/360);
       bank.position.set(dir*span*view.aspect*([.531,.929,.776,.98][a]+.109*sin(.17*t+5*i)),
          span*([-1.084,-.904,-.707,-.418][a]+.115*cos(.426*t+i)),-z)
         .applyQuaternion(k.camera.quaternion).add(k.camera.position);
       bank.quaternion.copy(k.camera.quaternion)
     }
   }
 }
};

// Share one sky function between the device's WebGPU and WebGL backends.
function islandSky(wgsl){
 const body=`
   vec3 base=mix(vec3(.988,.818,.621),vec3(.255,.664,.906),smoothstep(.19,1.04,uv.y));
   vec2 sun=vec2((uv.x-.239)*ratio,uv.y-.759);
   float d=length(sun);
   base+=vec3(.316,.214,.086)*exp(-4.81*d);
   base=mix(base,vec3(1.,.976,.763),1.-smoothstep(.089,.093,d));
   float dusk=.31+.061*cos(uv.x*10.+t*.15)+.03*cos(uv.x*16.-t*.21);
   base=mix(vec3(.686,.819,.926),base,smoothstep(dusk-.03,dusk+.01,uv.y));
   return homeSky(base,uv,ratio,t,style);
 `;
 if(!wgsl)return 'vec3 islandSky(vec2 uv,float ratio,float t,float style){'+body+'}';
 return 'fn islandSky(uv:vec2f,ratio:f32,t:f32,style:f32)->vec3f{'+body
   .replace(/\b(float|vec2|vec3) (\w+)=/g,'var $2=').replace(/\bvec([23])\(/g,'vec$1f(')+'}';
}
