// A single set of shell profiles and joints is shared by both renderers.
// The neutral sky and the inside of the shell never hint at the chosen pet.
function hatchSky(wgsl){
 const body=`
   if(age<0. || age>=3.52){return base;}
   vec2 p=vec2((uv.x-.5)*ratio,uv.y-.46);
   float r=length(p);
   float burst=smoothstep(.67,1.13,age)*(1.-smoothstep(1.24,2.24,age));
   float leap=smoothstep(1.91,2.24,age)*(1.-smoothstep(2.26,3.13,age));
   float light=.97*burst+.71*leap;
   vec3 night=mix(vec3(.073,.175,.407),vec3(.337,.378,.72),uv.x);
   night+=vec3(.018,.47,.39)*exp(-4.6*dot(p,p))*(.71+.30*sin(3.8*age));
   vec3 wash=mix(night,vec3(.62,.836,.992),smoothstep(1.11,2.34,age)*.54);
   vec2 sector=p/max(.0001,r);
   float beam=sector.x*cos(age*.26)+sector.y*sin(age*.26);
   beam=2.*beam*beam-1.;
   beam=2.*beam*beam-1.;
   beam=2.*beam*beam-1.;
   float ray=pow(clamp(beam*.5+.5,0.,1.),5.);
   wash+=vec3(.4,.337,.154)*light*ray*exp(-1.32*r);
   wash+=vec3(.9,.582,.2)*light*exp(-5.4*dot(p,p));
   vec2 noise=vec2(p.x*23.,p.y*23.);
   vec2 cell=floor(noise);
   float seed=fract(sin(dot(cell,vec2(7.181,42.75)))*454.13);
   float spark=step(.866,seed)*(1.-smoothstep(.01,.066,length(fract(noise)-.5)));
   wash+=vec3(.86,.938,.92)*spark*(.64+.32*cos(seed*60.+age*4.8));
   float x=p.x+.023*age;
   float clouds=.047+.08*p.x*p.x+.041*cos(18.*x)+.017*cos(37.*x);
   wash=mix(wash,vec3(.531,.811,.923),.65*(1.-smoothstep(clouds,clouds+.007,uv.y)));
   float rim=.022+.054*p.x*p.x+.034*sin(20.*x)+.011*cos(31.*x);
   wash=mix(wash,vec3(.739,.927,.991),1.-smoothstep(rim,rim+.01,uv.y));
   float shadow=dot(p*vec2(1.,7.8)+vec2(0.,2.42),p*vec2(1.,7.8)+vec2(0.,2.42));
   wash*=1.-.32*exp(-10.*shadow);
   return mix(wash,base,smoothstep(2.32,3.52,age));
 `;
 if(!wgsl)return 'vec3 hatchSky(vec3 base,vec2 uv,float ratio,float age){'+body+'}';
 return 'fn hatchSky(base:vec3f,uv:vec2f,ratio:f32,age:f32)->vec3f{'+body
   .replace(/\b(float|vec2|vec3) (\w+)=/g,'var $2=').replace(/\bvec([23])\(/g,'vec$1f(')+'}';
}

function hatchRig(k,rig){
 const {root,view,state:s,group,oval,patch,stick,ring,sin,cos,PI,tau,abs,max,min,sqrt,clamp,rgb,orbit}=k;
 const {pet,body,island,bodyScale,species,star,append,ears,wings,tuft,tail,closed,smile,pupils,eyes,mouth,joy,air}=rig;
 const [sprout,bunny,kitten,owl,drake]=[0,1,2,3,4].map(i=>species===i);
 const smooth=(a,b,x)=>{const v=clamp((x-a)/(b-a));return v*v*(3-2*v)};
 const bell=(x,at,w)=>smooth(at-w,at,x)*smooth(at+w,at,x);
 const effect=group(root,'Hatching');
 effect.userData.skipShadow=true;
 const egg=group(effect,'StarEgg',0,.244,0),lid=group(egg,'ShellCap',0,1.16,0);
 const halves=[group(egg,'ShellLeft'),group(egg,'ShellRight')];
 const cream=0xfff6dc,brass=0xffbd49,mint=0x6ce3c7;
 const teeth=10;
 // Both edges follow the same broken line. Thickness is modeled so the
 // opening and the inner lining hold up as the cap rolls away.
 function edge(a){
   const q=a*teeth/tau;
   return .917+.313*abs(2*(q-Math.floor(q)) - 1)+.045*sin(3*a+.55)
 }
 function at(a,y,offset=0){
   const v=y/1.19-1,r=.948*sqrt(max(0,1-v*v))*(1-.136*v)+offset;
   return [sin(a)*r,y,cos(a)*r]
 }
 function shell(parent,upper,side){
   const steps=upper?160:80,rows=23;
   const angle=u=>upper?tau*u:PI*(u+(side<0?1:0));
   const pos=(a,y,depth=0)=>{
     const p=at(a,y,depth);
     if(upper)p[1]-=1.16;
     return p
   };
   for(const inside of [false,true]){
     patch(parent,steps,rows,(u,v)=>{
       const a=angle(u),m=edge(a),w=sin(PI*.5*v);
       const y=m+(upper?2.38-m:-m)*w;
       const shade=inside?rgb(0xffb961,0xfff3ba,.72-.49*v):
         upper?rgb(0xffcf7a,0xfff9e5,.38+.61*w):
         rgb(0x128b91,mint,.89-.65*w+.091*cos(5*a));
       const depth=inside?-.047*(1-v**6):0;
       return [...pos(a,y,depth),shade]
     },0xffffff,inside?2:1,inside===upper)
   }
   patch(parent,steps,3,(u,v)=>{
     const a=angle(u);
     return [...pos(a,edge(a),-.047*v),rgb(0xffbd4e,0xfff8b6,v)]
   },0xffffff,2);
   if(!upper){
     for(const a of [0,PI]){
       patch(parent,28,2,(u,v)=>{
         const y=(1-u*u)*edge(a);
         return [...pos(a,y,-.047*v*(1-u**12)),0xffce7e]
       },0xffffff,1)
     }
     for(let i=0;i<5;i++){
       const a=side*(i+.5)*PI/5,y=.616+.02*cos(i*3);
       const p=group(parent,'',...at(a,y,.003));
       p.rotation.set(.19,a,0,'YXZ');
       star(p,0,0,0,.119,0xffe29a,4);
       star(p,0,0,.041,.068,0xfff9c3,4)
     }
   }
 }
 shell(lid,true,0);
 halves.forEach((o,i)=>shell(o,false,i?1:-1));
 const glint=group(lid,'',...at(.24,1.737,.007));
 glint.position.y-=1.16;glint.rotation.set(-.54,.24,.109,'YXZ');
 star(glint,0,0,0,.222,0xf58b18,4);
 star(glint,0,0,.054,.152,0xffda52,4);
 star(glint,0,0,.104,.067,0xfff4ad,4);
 for(const [a,y,r] of [[-.531,1.69,.099],[-.397,1.922,.041]]){
   const p=group(lid,'',...at(a,y,.009));p.position.y-=1.16;
   p.rotation.set(-.69,a,0,'YXZ');oval(p,0,0,0,r,r*1.11,.018,0xffffee,2,16)
 }
 // Thin glowing fissures spread outwards in response to two distinct knocks.
 const cracks=[];
 function fissure(path,delay){
   for(let j=1;j<path.length;j++){
     const g=group(egg,'Crack'+cracks.length);
     const [a,y]=path[j-1],[b,z]=path[j];
     for(let i=0;i<4;i++){
       const point=t=>at(a+(b-a)*t,y+(z-y)*t,.01);
       stick(g,point(i/4),point((i+1)/4),.018,.018,0xffaa29,2,7);
       stick(g,point(i/4).map((v,n)=>n===1?v:v*1.016),point((i+1)/4).map((v,n)=>n===1?v:v*1.016),
         .012,.012,0xfffbc4,2,7)
     }
     cracks.push([g,delay+j*.033])
   }
 }
 fissure([[0,edge(0)],[-.136,1.43],[-.084,1.516],[-.275,1.747],[-.239,1.904]],.26);
 fissure([[.454,edge(.454)],[.505,1.334],[.431,1.436],[.664,1.622],[.683,1.748]],.62);
 for(const side of [-1,1]){
   const points=Array.from({length:7},(_,i)=>[i*PI/teeth*side,edge(i*PI/teeth*side)]);
   fissure(points,.659)
 }
 const radiance=group(egg,'ShellLight',0,1.027,0);
 patch(radiance,52,18,(u,v)=>{
   const r=.902*cos(v*PI*.5);
   return [sin(u*tau)*r,.379*sin(v*PI*.5),cos(u*tau)*r,rgb(0xffc64c,0xffffdb,sqrt(v))]
 },0xffffff,2);
 const sparks=Array.from({length:34},(_,i)=>{
   const p=group(effect,'HatchSpark'+i);
   const palette=[0xfff3a4,0x8ffff0,0xff9ea4,0xffc453,0xffffea];
   if(i%3===0)oval(p,0,0,0,.038,.038,.038,palette[i%5],2,8);
   else star(p,0,0,0,i%2?.112:.078,palette[i%5],4);
   return p
 });
 const dust=Array.from({length:12},(_,i)=>{
   const p=group(effect,'ShellFlake'+i);
   patch(p,5,6,(u,v)=>{
     const x=(2*u-1)*(.125-.085*v);
     return [x,.241*v-.12,.08*v*v+x*x, v<.19?brass:i%3?cream:mint]
   },0xffffff,1);
   return p
 });
 const skyStars=Array.from({length:14},(_,i)=>{
   const p=group(effect,'DawnStar'+i);
   star(p,0,0,0,i%3?.073:.151,0xffefb0,4);return p
 });
 const ripples=[0,1].map((i)=>{
   const p=group(effect,'HatchRing'+i);
   ring(p,0,0,0,1,.022,i?0xffde71:0xfff8c1,2,80);
   return p
 });
 // During the introduction the neutral shell is the only prop in view.
 // Hide the four flat WebGL contact shadows until the plinth is in place.
 const shadows=root.children.filter(o=>o.isMesh&&o.material.isShaderMaterial);
 let ticket=0,begin=null;
 const hatch={age:-1,phase:0,draw};
 function draw(t){
   if(ticket!==s.hatch){
     ticket=s.hatch;begin=null;
     view.yaw=view.pitch=0;view.zoom=1
   }
   if(!ticket){
     if(hatch.age>=0){
       pet.scale.setScalar(bodyScale);
       pet.visible=island.visible=true;
       island.position.y=0;island.scale.setScalar(1);
       for(const shadow of shadows)shadow.visible=true
       for(const [p] of air)p.visible=true
     }
     effect.visible=false;hatch.age=-1;hatch.phase=0;
     return
   }
   if(s.crack&&begin===null)begin=t;
   const u=begin===null?0:max(0,t-begin);
   hatch.age=u;
   hatch.phase=begin===null?0:u<.64?1:u<1.39?2:u<2.37?3:u<3.62?4:5;
   effect.visible=u<3.58;
   const knock=(at,span)=>{const w=clamp((u-at)/span);return sin(tau*w)*sin(PI*w)};
   const pull=bell(u,.868,.154);
   const tip=.222*knock(.013,.447)-.272*knock(.451,.391)+.052*sin(u*57)*pull;
   egg.rotation.z=tip;
   egg.position.y=.244+.044*sin(PI*clamp(u/.886))-.036*pull;
   egg.scale.set(1+.07*pull,1-.092*pull,1+.07*pull);
   for(const [p,at] of cracks)p.visible=u>=at&&u<.979;
   const pop=clamp((u-.928)/.823);
   lid.visible=pop<1;
   if(lid.visible){
     const jitter=knock(.57,.286)*.052;
     lid.position.set(3.28*pop,1.16+max(0,jitter)+4.85*pop-6.43*pop*pop,-.864*pop);
     lid.rotation.set(-1.22*pop,.25*pop,-.05*pull-4.1*pop);
     lid.scale.setScalar(1-.997*smooth(.462,.999,pop))
   }
   const flash=smooth(.821,.99,u)*smooth(1.394,1.109,u);
   radiance.visible=flash>.001;
   radiance.scale.setScalar(.26+.74*flash);
   const split=clamp((u-1.973)/.717);
   for(let i=0;i<2;i++){
     const part=halves[i],d=i?1:-1;
     part.visible=split<.997;
     part.position.set(d*1.53*split,.86*split-1.873*split*split,split*.57);
     part.rotation.set(.244*split,0,-d*1.905*split);
     part.scale.setScalar(1-.995*smooth(.38,1,split))
   }
   const peek=smooth(1.016,1.456,u),dip=bell(u,1.898,.173);
   const flight=clamp((u-1.898)/(drake?.764:owl?.705:.659));
   const jump=4*flight*(1-flight),grow=smooth(.08,.89,flight);
   const land=1.898+(drake?.764:owl?.705:.659);
   const press=bell(u,land+.054,.108),rebound=bell(u,land+.19,.114);
   const wave=smooth(land+.041,land+.276,u)*smooth(3.59,3.29,u);
   const stop=smooth(3.62,3.19,u);
   pet.visible=u>=1.045;
   pet.scale.setScalar(bodyScale*(.35+.297*peek+.353*grow));
   pet.position.y=.254+(.719*peek-.248*dip)*(1-flight)+.932*jump+.061*rebound;
   island.visible=u>1.982;
   const rise=smooth(1.982,2.49,u);
   island.position.y=-.628*(1-rise)-.062*press+.015*rebound;
   island.scale.setScalar(.308+.692*rise);
   pet.position.y+=island.position.y*grow;
   for(const shadow of shadows)shadow.visible=u>land;
   const settle=1-stop;
   body.position.y-=.115*press+.113*dip;
   body.scale.y*=1-.147*press-.164*dip+.069*jump;
   body.scale.x*=1+.114*press+.084*dip;
   body.rotation.z=body.rotation.z*settle+.18*peek*(1-grow)-.142*jump+.143*wave;
   body.rotation.x=body.rotation.x*settle-.061*peek*stop+.187*press;
   body.rotation.y=body.rotation.y*settle+.326*sin(PI*flight*2)*jump+.078*wave;
   for(const {i,fin,wrist,foot} of append){
     const spread=(owl?1.45:1.13)*jump+.62*wave+(owl?.457*sin(22*u)*jump:0);
     const hi=i===1?wave*(.89+.44*sin(14.73*(u-land))):0;
     fin.rotation.z+=i*spread+hi;
     fin.rotation.y-=i*.233*(1-grow);
     if(wrist)wrist.rotation.z-=hi*.97+i*.31*jump;
     foot.rotation.x+=.52*jump;
     foot.rotation.z-=i*.236*jump;
     foot.scale.y*=1-.147*press
   }
   for(const [i,ear] of ears){
     ear.rotation.z-=i*((bunny?.963:.416)*(1-peek)+.493*dip+.276*jump+.41*press-.145*rebound);
     ear.rotation.x-=.528*(1-peek)+.057*wave*sin(u*16+i)
   }
   for(const [i,wing] of wings)wing.rotation.y+=i*jump*.893*sin(u*23);
   if(sprout)tuft.rotation.z+=.47*(press-rebound)+.247*wave*sin(12*u);
   if(kitten)tail.rotation.z+=.36*sin(13*u)*wave;
   if(u<3.36){
     for(const eye of eyes)eye.scale.setScalar(1);
     const blink=u<1.277||(u>1.828&&u<1.987)||press>.7;
     const delighted=(jump>.4||wave>.51)&&!blink;
     closed.visible=blink;smile.visible=delighted;pupils.visible=!blink&&!delighted;
     joy.visible=delighted;mouth.visible=!delighted
   }
   for(const [p] of air)p.visible=u>3.266;
   for(const [i,p] of sparks.entries()){
     const launch=i<18?.917:1.938;
     const q=clamp((u-launch-.024*(i%7))/(i<18?1.156:1.365));
     p.visible=q>0&&q<1;
     if(!p.visible)continue;
     const dir=i%2?1:-1;
     const size=sin(PI*q);
     const r=.71+(2.6+.97*cos(i*4.213))*q;
     p.position.set(dir*r,1.39+(.587+sin(1.31*i))*r*.64-.721*q*q,.443*cos(i*3.24)+.22);
     p.rotation.z=dir*(q*3.761+i);
     p.scale.setScalar(size*(1.06+.28*sin(q*9+i)))
   }
   for(const [i,p] of dust.entries()){
     const q=clamp((u-.939-.027*(i%3))/.979);
     p.visible=q>0&&q<1;
     if(!p.visible)continue;
     p.position.set((i%2?1:-1)*(.54+q*(1.37+i%4*.527)),1.3+q*(1.439+1.236*sin(i*1.76))-3.997*q*q,.416*sin(i*3.756)+.23);
     p.rotation.set(i+7.51*q,5.82*q,1.7*i+3.11*q);
     p.scale.setScalar(.963*smooth(1,.423,q))
   }
   for(const [i,p] of skyStars.entries()){
     p.position.set((i%2?-1:1)*(1.709+((i*1.681)%2.591)),.176+i*1.618%3.013,-.746);
     p.rotation.z=.223*cos(i+u*.91);
     p.scale.setScalar((.82+.255*sin(3.51*u+i))*smooth(3.36,2.59,u))
   }
   for(const [i,p] of ripples.entries()){
     const q=clamp((u-(i?land:.931))/.568);
     p.visible=q>0&&q<1;
     if(!p.visible)continue;
     p.position.y=(i?.202:1.06)+.39*q;
     p.scale.set(1.006+1.74*q,1,1.006+1.74*q);
     p.rotation.z=i?0:.095;
     p.scale.y=1-q
   }
   const pullBack=smooth(1.651,2.12,u)*smooth(2.953,2.268,u);
   const lookIn=bell(u,1.524,.58);
   const aim=1.354+.182*pullBack-.032*lookIn-.184*smooth(2.28,2.604,u);
   // Leave room for long ears and the sprout at the apex of the leap.
   const room=sprout?.94:bunny?.79:.47;
   const distance=5.84-.44*lookIn+room*pullBack-.317*smooth(.04,.854,u);
   orbit([0,aim*stop+(bunny?1.248:1.151)*settle,0],
     (distance*stop+(bunny?5.52:5.29)*settle)/min(1,view.aspect*1.09),.043*stop+.115*settle,.078*stop+.132*settle,36)
 }
 return hatch
}
