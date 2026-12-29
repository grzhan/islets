
// A planted tank and a solitary arowana. Every fish has a lathed body,
// paired fins, gill covers and a separate caudal joint.
scenes[74]=scenes[110]=scenes[112]=function(k){
 const {T,id,root,scene,volume,state:s,view,rnd,PI,tau,sin,cos,abs,pow,sqrt,max,min,clamp,vec,color,rgb,
   group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,dir,lights,shader,plain,backdrop,shade,orbit}=k;
 const dragon=id===110;
 const uniforms={uT:{value:0},aspect:{value:2},sky:{value:vec()},bed:{value:vec()},tint:{value:vec()}};
 const themes=dragon?
   [[0x174358,0x020e21,0x36cada],[0x55373a,0x130f1d,0xffc783],[0x445486,0x0d1635,0xafa9ff]]:
   [[0x0d93a8,0x042b4c,0x99fff2],[0x2671af,0x171747,0x77d8ff],[0x21897d,0x063337,0xffffb7]];
 const mode=s.decor||0;
 const fill=lights(dragon?.87:1.03,0xcbeaff,0x6693b0);
 dir(dragon?0x8ce4ff:0x68ffff,2.6,1,4,-3);
 function palette(){
   const [a,b,c]=themes[s.decor||0];
   for(const [n,h] of [['sky',a],['bed',b],['tint',c]])uniforms[n].value.fromArray(color(h).convertLinearToSRGB().toArray());
   fill.color.copy(rgb(c,0xffffff,.54))
 }
 palette();
 backdrop(`
 uniform vec3 sky,bed,tint;
 void main(){
   vec2 p=vUv-.5; p.x*=aspect*.5;
   float t=uT*.37, v=1.-vUv.y;
   float u=p.x-.26*v-.084*sin(t*.46)-.17;
   float edge=1.-smoothstep(.23,.87,abs(p.x));
   float n=.5+.5*sin(35.*u+t+.9*sin(u*59.-t));
   float r=.5+.5*sin(u*13.+sin(t*1.1-27.*u)+.11*sin(90.*u-t));
   float h=.5+.5*sin(88.*u+.84*t+1.2*sin(30.*u-t*.9));
   float sun=exp(-2.8*length(vec2(u+.31,v*1.36)));
   vec3 col=mix(bed,sky,.1*edge+.88*(1.-v)*(.54+.46*edge));
   col+=tint*sun*(.57+.28*r+.27*pow(h,4.));
   col+=tint*pow(1.-v*.96,1.4)*(.12*r+.048*h+.055*n+.023*sin(u*102.+t));
   vec2 a=vec2(p.x*aspect*12.,.95/(v+.035));
   vec2 b=.36*a.yx+vec2(t,-t);
   float wave=sin(a.x+.7*sin(a.y-t)+sin(b.x+b.y))+cos(a.y+sin(.8*a.x-t*.7))+sin(1.67*a.x+sin(a.y*1.1+t));
   col+=tint*exp(-9.*v)*(.24+.4*exp(-3.*abs(wave)));
   float bedEdge=.10+.028*sin(p.x*13.)+.015*sin(p.x*41.+.4)+.027*cos(22.*p.x+2.1)+.8*p.x*p.x;
   col=mix(col,bed,.46*(1.-smoothstep(bedEdge-.02,bedEdge+.023,vUv.y)));
   gl_FragColor=vec4(col,1.);
 }`,uniforms);
 const aquarium=group(root,'Reef');
 if(volume){
   const lacquer=0x162d42,band=0xcdb680;
   box(aquarium,0,-2.147,0,9.1,.32,4.08,lacquer,1);
   box(aquarium,0,-2.14,0,9.13,.049,4.11,band,3);
   for(const side of [-1,1]){
     box(aquarium,0,-1.934,2.*side,9.039,.302,.113,lacquer,1);
     box(aquarium,4.47*side,-1.934,0,.114,.302,4.04,lacquer,1);
   }
   const pane=new T.MeshPhongMaterial({color:0x48b9db,transparent:true,opacity:.135,side:T.DoubleSide,depthWrite:false});
   box(aquarium,0,.135,0,8.91,4.18,3.96,pane);
   for(const i of [-1,1]){
     for(const j of [-1,1])stick(aquarium,[i*4.451,-1.94,j*1.982],[i*4.451,2.28,j*1.982],.034,.034,0x95e8ec,3);
     box(aquarium,0,2.275,1.98*i,9.05,.106,.066,0x67afbe,1);
     box(aquarium,4.465*i,2.275,0,.125,.106,4.03,0x67afbe,1)
   }
   box(aquarium,0,2.09,0,8.91,.025,3.942,pane);
   scene.background=color(0x103052)
 }
 const span=volume?4.456:8,depth=volume?1.98:3.8;
 // Rolling bed and small flecks of mica.
 patch(aquarium,volume?22:60,volume?9:32,(u,v)=>{
   const x=(u-.5)*span*2,z=(.5-v)*depth*2,h=-1.89+.058*sin(x*1.74+z)+.033*sin(x-z*3.6)+.021*rnd();
   const c=dragon?rgb(0x172539,0x406076,rnd()):rgb(mode===2?0x537562:0xb1bba6,0xffebbe,.67*rnd());
   return [x,h,z,c.multiplyScalar(.52+.23*cos(x*.82+z*.56)+.04*sin(z*4.))];
 },0xffffff);
 if(!volume) {
   const ripple=shader(root,new T.PlaneGeometry(15.8,7.55,40,16),plain,`
   varying vec2 vUv;uniform float uT;
   void main(){
      vec2 p=vUv*vec2(53.,26.);
      float t=uT*.54;
      float s=sin(p.x+.93*cos(p.y+t))+sin(p.y-.8*sin(p.x+t))+cos(p.x*.72+p.y*.7+t);
      float f=exp(-4.*abs(s-.73))*.24;
      gl_FragColor=vec4(.47,.98,.98,f);
   }`,uniforms,{transparent:true,blending:T.AdditiveBlending,depthWrite:false});
   ripple.position.y=-1.73;ripple.rotation.x=-PI*.5
 }
 const stoneTints=dragon?[0x172e45,0x294866,0x23374d,0x314f62]:[0x517b88,0x73928c,0xbbaa91,0x557789];
 for(let i=0;i<(volume?57:139);i++){
   const x=(rnd()-.5)*(volume?8.36:11),z=(rnd()-.5)*(volume?3.42:5.6);
   const a=.037+rnd()**3*.193*(1+abs(x)*.126);
   rock(aquarium,x,-1.821,z,a,a*(.36+.66*rnd()),a*(.6+rnd()*.4),stoneTints[i%4])
 }
 const weeds=[];
 for(let h=0;h<(volume?6:13);h++){
   const dir=h%2?1:-1;
   const x=dir*(h<4?3.32+.66*rnd():.89+2.81*rnd()),z=h<4?-.42+rnd()*.81:-1.45-.03*rnd();
   const height=(h<4?2.31:1.37)*(.66+rnd()*.59)*(dragon?.45:1);
   const weed=group(root,'Kelp'+h,x,-1.82,z);
   weeds.push(weed);
   rock(aquarium,x,-1.74,z,.39,.29,.36,stoneTints[h%4]);
   for(let i=0;i<(volume?5:10);i++){
     const a=i*2.399,l=height*(.43+.58*rnd()),w=.054+.089*rnd(),d=.15+rnd()*.59;
     const hue=dragon?0x4795a2:mode===1?[0xdd537d,0x57b9cb,0x9964c9][h%3]:mode===2?0x9cce4d:[0x59d894,0x1cc39c,0x4ee3c7][h%3];
     patch(weed,volume?6:12,2,(u,v)=>{
        const r=(d*u+.084*sin(u*6.5+i)),side=w*(2*v-1)*pow(sin(PI*u),.71);
        return [cos(a)*r+side,u*l+.052*sin(PI*v),sin(a)*r+.058*cos(a+u*8.)+.18*side,rgb(0x072f40,hue,u**.73*(v===.5?.91:.7))]
     },0xffffff,1)
   }
 }
 function coral(x,z,h,clr){
   const c=group(aquarium,'',x,-1.81,z);
   function fork(a,q,sz,pass){
     const e=[a[0]+sin(q)*sz,a[1]+cos(q)*sz,a[2]+(rnd()-.5)*sz*.91];
     const r=.032+.017*pass;
     stick(c,a,e,r,r*.77,clr,0,6);oval(c,...e,r*.8,r*.93,r*.76,clr,0,6);
     if(pass)for(const j of [-1,1])fork(e,q*.66+j*(.31+.64*rnd()),sz*.78,pass-1)
   }
   fork([0,0,0],.5-rnd(),h,volume?2:3)
 }
 if(!dragon&&mode!==2)for(let i=0;i<(volume?3:6);i++)coral((i%2?-1:1)*(2.33+.65*rnd()),.3+rnd()*1.13,.26+.23*rnd(),[0xff745e,0xd94586,0xf99b49][i%3]);

 const fish=[],species=[0,1,2,3,4,1,0,3,2];
 function swimmer(n) {
   const g=group(root,'Swimmer'+n);
   const type=dragon?5:species[n],angel=type===1,butterfly=type===2,clown=type===0,neon=type===3,tang=type===4;
   const [a,b,edge]=[
     [0xff7719,0xffefdd,0x241f43],[0xfcdc58,0xfff3bc,0x2d334b],[0xffc820,0xffeb42,0xff8523],
     [0x18cce4,0xff4561,0x255294],[0x2375fa,0x0846cb,0x121735],[0x74bcdb,0xffebd0,0x264d77]
   ][type];
   const H=[.261,.37,.34,.177,.286,.112][type],D=dragon?.079:neon?.103:angel?.11:.142;
   const form=(u)=>{
     if(dragon)return .14+.87*pow(max(0,sin(u**1.41*PI)),.48)*(.8+.21*u)-.137*u**25;
     return .173+.89*pow(max(0,sin(PI*u**1.43)),.61)-.164*u**17
   };
   function hull(u,phi,offset=0){
     const radius=form(u),up=sin(phi),side=cos(phi);
     const jaw=dragon?.074*u**13+.016*sin(u*PI):-.047*u**8;
     return [u-.5,jaw+(radius*H+offset)*up,(radius*D+offset)*side]
   }
   function bands(u,v,side){
     let val=rgb(b,a,.46+v*.76);
     if(clown){
       const gap=min(abs(u-.735+.04*(1.-v*v)),abs(u-.426+.038*v),abs(u-.163-.034*v));
       val=color(gap<.047?b:gap<.074?edge:a)
     }else if(angel) {
       const gap=min(abs(u-.27-.071*v),abs(u-.504-.056*v),abs(u-.802-.063*v));
       val=gap<.061?color(edge):rgb(b,a,.4+v*.36)
     }else if(tang){
       val=color(abs(v-.304+.145*sin(u*8.))<.24&&u<.843||u<.49&&v>-.24&&v<.6?edge:u<.13?0xffe03e:a)
     }else if(butterfly){
       val=color(u<.19?edge:u>.752&&u<.851?0x3e361e:a)
     }else if(neon){
       val=color(v>.264?edge:v>-.167?a:u<.57?b:0xe9d5be)
     }else if(dragon){
       val=rgb(b,0x88b6d4,v*.54+.5);
       val.lerp(color(0x244867),clamp((v-.54)*2.4))
     }
     return val.multiplyScalar(.8+.19*abs(side)+.13*v)
   }
   const I=dragon?62:volume?19:41,J=dragon?36:volume?12:18;
   patch(g,I,J,(u,v)=>[...hull(u,tau*v),bands(u,sin(tau*v),cos(tau*v))],0xffffff,dragon?3:1);
   const tip=hull(1,0);
   oval(g,tip[0]-.018,tip[1],0,dragon?.024:.029,dragon?.009:.022,dragon?.023:.032,dragon?0xc5976d:a,1,9);
   const caudal=group(g,'Tail'+n,-.456,0,0);
   const tailWidth=dragon?.156:neon?.193:.224;
   function fan(u,v) {
     const h=2*v-1;
     const bx=dragon?1.-.33*h*h:.77+.31*h*h;
     const slope=(dragon?.119:H*(angel?.74:.87))*(dragon?1:.89+.11*cos(h*4.));
     return [-u*tailWidth*bx,h*(H*.155*(1-u)+pow(u,.68)*slope),.009*sin(22.*v)*u]
   }
   const tailTint=tang?0xffd526:dragon?0xe59e84:angel?0xffd858:a;
   patch(caudal,7,dragon?44:14,(u,v,i,j)=>{
      const c=dragon?rgb(0x688bb8,tailTint,u**.78).multiplyScalar(j%2?.82:1.1):rgb(tailTint,clown?edge:b,clamp((u-.74)*4));
      return [...fan(u,v),c]
   },0xffffff,1);
   for(const side of [-1,1]){
     const start=dragon?.028:.186,end=dragon?(side>0?.507:.621):.756;
     patch(g,dragon?60:14,4,(u,v,i)=>{
       const t=start+(end-start)*u;
       const a0=hull(t,side*PI*.5);
       const fin=(dragon?.063:angel?.318:H*.46)*pow(max(0,sin(PI*pow(u,dragon?.63:.84))),.61);
       const c=dragon?rgb(i%2?0x456282:0x7396b4,0xffb999,v**2*.81):rgb(clown?a:bands(t,.94,0),angel||clown?edge:tailTint,pow(v,3));
       return [a0[0]-v*(dragon?.063:angel?.29:.126)*(1-u),a0[1]+side*(fin*v-.025*H),v*.014*sin(PI*u*2),c]
     },0xffffff,1);
     // The gill cover and large tracking eye sit just above the cheek.
     const ex=dragon?.378:.313,ey=dragon?.048:.028;
     const ez=D*form(ex+.5)*.94,er=dragon?.021:angel?.043:neon?.034:.049;
     oval(g,ex,ey,side*ez,er*1.21,er*1.21,er*.51,dragon?0xffd781:0xfff5da,1,14);
     oval(g,ex+.003,ey,side*(ez+er*.28),er*.95,er*.95,er*.4,0x10182e,1,12);
     oval(g,ex+.34*er,ey+.31*er,side*(ez+.67*er),er*.253,er*.253,er*.11,0xffffff,2,8);
     if(angel)arc(g,[[.086,-.276,.032*side],[.025,-.443,.041*side],[-.23,-.58,.044*side]],.009,0xffe296,0,8,4);
     const hand=group(g,'Fin'+n+(side>0?'L':'R'),dragon?.242:.132,dragon?-.026:-.088,side*D*.91);
     patch(hand,6,dragon?15:6,(u,v,i,j)=>{
       const h=sin(u*PI)**.53*(dragon?.047:.131)*(v-.5);
       const tint=dragon?rgb(j%2?0xb39686:0xe8c4ac,0xffc292,u):rgb(b,tailTint,u);
       return [-u*(dragon?.214:.197),h-u*(dragon?.047:.096),side*u*(dragon?.088:.117),tint]
     },0xffffff,1);
     if(dragon){
       arc(g,[[.473,.067,side*.019],[.529,.082,side*.023],[.59,.095,side*.042]],.0026,0xeed7b1,1,9);
       arc(g,[[.5,.077,.009*side],[.469,.049,.032*side],[.438,.022,.05*side],[.401,.01,.064*side]],.0029,0x56404c,0,8);
       const pts=[.86,.75,.747,.765,.8].map((u,i)=>{
         const p=hull(u,[1.06,.59,.07,-.48,-.88][i],.0035);
         return [p[0],p[1],p[2]*side]
       });
       arc(g,pts,.0043,0xffefd2,1,16);
       // Overlapping scallops follow the body surface, narrowing toward the tail.
       for(let row=-4;row<=4;row++){
         const mid=.295*row;
         for(let col=0;col<16;col++){
           const at=.049+.0435*(col+.44*(row&1));
           const hue=rgb(0xdceff6,0x9dbadb,.211+.61*rnd());
           hue.lerp(color(row<0?0xffdfc2:0x315582),.61*abs(row/4)**2);
           patch(g,4,5,(u,v)=>{
             const y=2*v-1,w=sqrt(max(0,1.-y*y));
             const x=at+(.023*(2*u-1)-.013*w*(1.-u))*(.59+.41*w);
             const [px,py,pz]=hull(x,mid+y*.147,.0011+(.0017+.0026*w)*(1.-u));
             const val=rgb(hue,0xfff3d1,(1-u)**6*.53);
             val.multiplyScalar(.78+.21*w+.24*(1-u)-.23*pow(u,5));
             return [px,py,pz*side,val]
           },0xffffff,3,side<0)
         }
       }
     }
   }
   const size=dragon?4.56:[1.12,.91,.82,.81,1.04,.75,.86,.68,.741][n];
   g.scale.setScalar(size);
   // The bend is evaluated on the merged body, in fish space, so the physical
   // thickness of the fish is retained as it turns away from the camera.
   if(!volume&&dragon) {
     const wave={value:0};
     g.userData.wave=wave
   }
   return {g,caudal,size}
 }
 const count=dragon?1:volume?5:9;
 for(let i=0;i<count;i++)fish.push(swimmer(i));

 const crumbs=[],bubbles=[];
 for(let i=0;i<(volume?10:43);i++){
   const p=group(root,'Bubble'+i);
   if(volume){
     oval(p,0,0,0,.047,.054,.047,0xa5e7fe,3,7);
     oval(p,-.012,.023,.032,.012,.011,.011,0xf6ffff,2,6)
   }
   bubbles.push({p,x:(rnd()-.5)*(volume?7.5:8.5),y:rnd(),z:(rnd()-.5)*(volume?2:4),v:.035+.094*rnd(),r:.012+.047*rnd()**3})
 }
 let seafoam;
 if(!volume){
   const mat=new T.ShaderMaterial({vertexShader:plain,fragmentShader:`
     varying vec2 vUv;
     void main(){
       vec2 a=2.*vUv-1.;
       float rim=smoothstep(.6,.84,length(a))*(1.-smoothstep(.87,1.,length(a)));
       float glow=1.-smoothstep(.1,.32,length(a-vec2(-.37,.43)));
       gl_FragColor=vec4(.7,.98,1.,rim*.38+glow*.9);
     }`,transparent:true,depthWrite:false,blending:T.AdditiveBlending});
   mat.vertexShader='varying vec2 vUv;void main(){vUv=uv;gl_Position=projectionMatrix*modelViewMatrix*instanceMatrix*vec4(position,1.);}';
   seafoam=new T.InstancedMesh(new T.PlaneGeometry(2,2),mat,bubbles.length);seafoam.frustumCulled=false;
   scene.add(seafoam)
 }
 for(let i=0;i<(volume?5:9);i++){
   const p=group(root,'Feed'+i);
   oval(p,0,0,0,.047,.043,.041,i%2?0xffdb64:0xff8c24,2,8);crumbs.push(p)
 }
 const shoal=[
   [-1.73,.26,1.07,.255], [1.62,.63,.09,-.273],[-.41,1.17,-.79,-.291],
   [-1.37,-.75,-.25,.31],[1.36,-.52,.73,-.286],[-2.21,1.3,.32,.232],
   [.23,.19,-.47,-.262],[1.94,1.15,-.1,.37],[.08,-.9,.91,.26]
 ];
 let feeding=-99,feedX=0,flow=0,started=false;
 const smooth=a=>(a=clamp(a),a*a*(3-2*a));
 function launch(x){
   feeding=view.time;feedX=clamp((x-.5)*7.9,-3.11,3.11)
 }
 function animate(t,dt){
   if(!started&&dragon&&!volume){
     const {g}=fish[0];
     for(const m of g.children)if(m.isMesh&&m.userData.baked){
       m.material.onBeforeCompile=gl=>{
         gl.uniforms.BodyTime=g.userData.wave;
         gl.vertexShader='uniform float BodyTime;\n'+gl.vertexShader.replace('#include <begin_vertex>',`
           vec3 transformed=vec3(position);
           float drift=smoothstep(0.0,.48,-position.x);
           transformed.z+=sin(BodyTime+position.x*7.8)*drift*.082;
         `);
       }
     }
   }
   if(!started)flow=t;
   flow+=dt*(s.slow?.43:1);started=true;
   uniforms.uT.value=flow;uniforms.aspect.value=view.aspect;
   const el=t-feeding;
   const hunt=smooth(el*.69)*smooth((6.4-el)*.51);
   for(let i=0;i<crumbs.length;i++){
     const p=crumbs[i];p.visible=el>=0&&el<3.91+i*.15;
     if(!p.visible)continue;
     p.position.set(feedX+.12*cos(i*1.77+el*.86)*sqrt(i),1.96-el*(.421+.017*i)+.064*i,.36+.26*sin(i*1.98));
     p.scale.setScalar(clamp((3.91+i*.15-el)*6))
   }
   for(let i=0;i<fish.length;i++){
     const {g,caudal,size}=fish[i];
     g.visible=dragon||i<(volume?5:s.count||5);if(!g.visible)continue;
     let x,y,z,yaw,tilt,rate;
     if(dragon){
       const a=flow*.361-.62;
       const turn=.19+.075*sin(a*.633);
       rate=flow*3.19;
       x=-.058+.82*sin(a)+.058*sin(flow*.96);
       y=.15+.24*sin(flow*.64)+.066*cos(flow*1.3);
       z=.021+.21*cos(a);
       yaw=.08+turn*sin(a*1.067);
       tilt=.038*cos(flow*.709);
       if(hunt){
         x+=hunt*(clamp(feedX-1.89,-1.265,1.265)-x);
         y+=hunt*(clamp(1.48-.376*el,-.46,.88)-y);
         yaw-=hunt*clamp(-feedX*.34,0,.94);
         tilt+=.121*hunt
       }
       if(g.userData.wave)g.userData.wave.value=rate;
       caudal.position.z=sin(rate-3.557)*.082;
       caudal.rotation.y=-.54*cos(rate-3.557)+.19*sin(rate-3.557)
     }else{
       const [cx,cy,cz,speed]=shoal[i],angle=(flow-2)*speed+Math.asin(cx/2.935),dir=speed>0?1:-1;
       const depth=.441+.03*i;
       x=2.935*sin(angle);
       y=cy+.219*sin(flow*.796+i*.762)+.067*sin(flow*1.83-i*.63);
       z=cz+depth*cos(angle);
       yaw=Math.atan2(depth*sin(angle)*dir,2.935*cos(angle)*dir);
       rate=flow*(5.9+i*.133)+2.117*i;
       tilt=.084*cos(.73*flow+.97*i);
       if(hunt){
         const side=cos(yaw)>0?1:-1;
         const goal=clamp(feedX-side*size*(.423+.203*(i%3)),-3.22,3.22);
         x+=(goal-x)*hunt;y+=(.96-.28*el+.62*sin(2.43*i+.4*el)-y)*hunt;
         z+=(.25+.84*cos(i*2.43)-z)*hunt;
         tilt+=hunt*.331*sin(i+el*2.3)
       }
       yaw+=.067*sin(rate);
       caudal.rotation.y=.57*sin(rate-1.37)
     }
     g.position.set(x,y,z);g.rotation.set(0,yaw,tilt,'YXZ');
     for(const j of [-1,1]){
       const hand=g.getObjectByName('Fin'+i+(j>0?'L':'R'));
       if(hand)hand.rotation.y=j*(.124+.252*sin(.73*rate+.44*j))
     }
   }
   for(let j=0;j<weeds.length;j++)weeds[j].rotation.z=.075*sin(flow*1.01+j*.383);
   for(let i=0;i<bubbles.length;i++){
     const {p,x,y,z,v,r}=bubbles[i];
     const f=(y+flow*v)%1;
     p.position.set(x+.123*sin(8*f+flow*.89+i),-1.69+f*3.93,z);
     if(seafoam){
       p.scale.setScalar(r*(.68+f*.71));p.updateMatrix();seafoam.setMatrixAt(i,p.matrix)
     }
   }
   if(seafoam)seafoam.instanceMatrix.needsUpdate=true;
   if(volume)orbit([0,0,0],max(11.96,16.6/view.aspect),view.yaw+.388,.215+view.pitch,38);
   else orbit([0,.024,0],max(7.87,14.18/view.aspect)/(s.close?1.139:1),view.yaw,.108+view.pitch,34)
 }
 return {
   fps:26,draw:animate,water:{uniforms,fish,bubbles},
   drag(x,y){
     view.yaw=volume?view.yaw+x*4:clamp(view.yaw+x*1.14,-.61,.61);
     view.pitch=clamp(view.pitch+y*.7,volume?-.63:-.134,volume?.63:.302)
   },
   tap(x){launch(x)},
   sync(st,prev){
     if(st.decor!==prev.decor)palette();
     if(st.event&&st.event!==prev.event)launch(st.x??.5)
   }
 }
};
