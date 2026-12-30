// Windmill cay. Coordinates are Y up, the water flows towards +Z.
// The static shell has two hand-painted light states sharing a single mesh.
// Every moving part has a pivot for the native PICO animation driver.
scenes[118]=function(k){
 const {T,root,scene,state:s,view,rnd,PI,tau,cos,sin,abs,max,min,clamp,pow,sqrt,vec,color,rgb,group,material,
   mesh,oval,box,cyl,turn,sweep,ring,arc,stick,patch,smoothJoin,rock,lights,dir,orbit}=k;
 scene.background=color(0x6394a4);
 const land=group(root,'Sunlit'),lanterns=group(root,'Lanterns'),flag=group(root,'SunFlag');
 const toast=0xb95d2f,wood=0x743626,dark=0x48221d,wall=0xffe1a9,ink=0x213654,
   gold=0xffbd47,cream=0xfff4d2,red=0xda4130,teal=0x147a74,navy=0x134557;
 const around=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 const dist=(x,z)=>sqrt(x*x+z*z);
 const sq=x=>x*x;
 const bell=(u,p=.67)=>pow(max(0,sin(PI*u)),p);
 const pick=list=>list[Math.floor(rnd()*list.length)];
 const bricks=[0xd78449,0xbf4f30,0xc56935,0xa7492e,0xc55539];
 lights(.96,0xccf2ff,0xf7b999);
 dir(0xffd687,1.141,1,3,-3);
 // A cool skylight catches the upper edges. Small pools of light on the
 // path, porch, window sills and parapets keep a readable night silhouette.
 const pools=[
   [.751,.645,.436,.68,1.48],[.526,.573,.027,.431,1.164],[1.211,.617,.258,.376,1.142],
   [1.039,.739,-.306,.556,.879],[-.621,.466,.166,.423,1.174],[-.614,1.023,-.005,.473,1.38],
   [-.281,1.088,-.307,.364,1.266],[-.982,1.048,-.341,.498,1.236],[-.7,1.051,-.674,.43,1.24],
   [.397,.573,.831,.518,1.117],[-.272,.526,.468,.477,1.38],[-1.167,.427,.316,.283,1.142]
 ];
 const seams=[];
 const moonDirection=vec(.784,1.31,-.617).normalize();
 function twilight(p,n,c,finish){
   const h=clamp(n.dot(moonDirection));
   const w=clamp(1.32+p.y*.614,.603,1.068);
   const water=finish===6||finish===5;
   let sun=.0;
   if(p.y>-.13)for(const [x,y,z,r,l] of pools){
     const dx=x-p.x,dy=y-p.y,dz=z-p.z;
     const d2=dx*dx+dy*dy+dz*dz;
     if(d2>=r*r)continue;
     const nd=clamp((dx*n.x+dy*n.y+dz*n.z)/sqrt(d2+.000021));
     sun+=l*sq(1-d2/(r*r))*(.307+.693*nd)
   }
   const rim=h*h;
   const q=clamp(sun*.86,0,1.318);
   const hue=c.clone();
   if(water){
     hue.r=.006+.024*c.r+.071*rim+.143*q;
     hue.g=.036+.151*c.g+.186*rim+.07*q;
     hue.b=.121+.246*c.b+.231*rim;
   }else {
     const y=.274*c.r+.579*c.g+.147*c.b;
     hue.r=c.r*(.048+.17*rim+1.37*q)+y*.026*w+.011*w;
     hue.g=c.g*(.097+.214*rim+.574*q)+y*.067*w+.014*w;
     hue.b=c.b*(.219+.292*rim+.189*q)+y*.195*w+.037*w;
     if(finish===2){
       if(c.b>.174){
         const lamp=clamp(.167+.742*c.g+.289*c.r);
         hue.setRGB(.608+.392*lamp,.118+.477*lamp,.024+.139*lamp*lamp)
       }else hue.setRGB(1.,.324+.199*c.g,.041+.091*c.g)
     }
   }
   if(finish===9){
     hue.copy(c).multiplyScalar(1.18);
     hue.b+=.141;hue.g+=.028
   }else if(p.y<-.131)for(const [point,r,tint] of seams){
     const d2=point.distanceToSquared(p);
     if(d2>=r*r)continue;
     const s=.181*sq(1-d2/(r*r));
     hue.r+=s*tint.r;hue.g+=s*tint.g;hue.b+=s*tint.b
   }
   return hue
 }
 Object.assign(land.userData,{night:'Moonlit',relight:twilight});
 // Wind-eroded basalt. Successive strata do not share the same outline.
 function radius(a){return 1.522+.062*sin(4*a+.611)+.039*sin(9*a+1.317)+.018*cos(13*a)}
 const rz=.83;
 function shore(a,r=1){
   const rad=r*radius(a);
   return [sin(a)*rad,rz*cos(a)*rad]
 }
 function river(z){
   const v=clamp((z+.687)/1.903);
   const center=.207+.143*sin(v*5.395+.01)-.214*v*(1-v);
   const w=.141+.038*cos(v*6.579)+.156*sq(1.-fade(.01,.236,v))+.042*sin(v*11.38);
   const h=.297-.066*v-.024*fade(.839,1,v);
   return [center,w,h]
 }
 function height(x,z){
   const [c,w,h]=river(z);
   const a=Math.atan2(x,z/rz),r=dist(x,z/rz)/radius(a);
   const edge=fade(.795,1,r);
   const furrow=(1-fade(w*.748,w+.126,abs(x-c)))*fade(-1.053,-.72,z);
   const high=.291+.031*cos(5.34*x+1.34*z)+.032*sin(6.174*z+3.141*x)+.037*cos(4.8*x-9.131*z);
   const bank=max(h+.023,high)+.027*cos(7.*a)*edge-.073*edge;
   return bank+furrow*(h-.091-bank)-.016*edge
 }
 function ground(x,z){return [x,height(x,z),z]}
 const lip=patch(land,144,56,(u,v)=>{
   const a=tau*u,[x,z]=shore(a,v);
   const y=height(x,z);
   const fleck=.135*sin(18.317*x+7.369*z)+.098*cos(34.12*z-15.847*x);
   const base=rgb(0x147645,0x82bc3c,.788+.154*sin(6.148*x-4.9*z)+fleck);
   const spring=rgb(base,0xdbdd60,.467*fade(.21,.454,y)+.084*rnd());
   spring.multiplyScalar(1-.276*fade(.816,1,v)+.06*rnd());
   return [x,y,z,spring]
 },0xffffff,0,true);
 smoothJoin(lip,144,56);
 // Basalt core. Split the strata at vertical joints and chip their
 // edges. The seam closes around a whole number of folds; the bottom
 // collapses to a single tip, including the displacements.
 const fract=x=>x-Math.floor(x);
 const vein=(t,w)=>1.-fade(w*.061,w,abs(fract(t+.5)-.5));
 const strata=(a,v)=>{
   const tilt=.061*sin(3*a+v*3.87)+.019*sin(11*a+v*4.62)+.012*cos(18*a-v*1.74);
   const cell=23*a/tau+.438*cos(5*a+2.619*v)+.163*sin(14*a-2*v)+.558*v;
   const joint=vein(cell,.124)+.446*vein(cell*2+.194*cos(9*a+v),.166);
   const seam=(v+tilt)*5.67-.065*sin(7*a+v*21)+.029*sin(28*a);
   const grain=sin(a*97+v*26.313)*cos(83*a-105*v)+.477*cos(52*a-27*v);
   const crack=vein(seam,.126),rim=vein(seam-.159,.183);
   const fault=.041*joint+.042*crack;
   const shelf=.014*rim+.019*fade(.251,.843,fract(seam+.035));
   return {tilt,joint,seam,grain,crack,rim,fault,shelf}
 };
 function shell(a,v,tint=true){
   const [x,z]=shore(a),h=height(x,z);
   const {joint,seam,grain,crack,rim,fault,shelf}=strata(a,v);
   const b=bell(v,.49),crest=fade(0,.098,v)*(1-fade(.761,.978,v));
   const core=pow(max(0,1-pow(v,2.064)),.821);
   const relief=.058*sin(8*a+3*v)+.046*cos(5*a-4*v)+.024*sin(17*a+3*v);
   const r=core*(1+(relief+shelf-fault+.008*grain)*crest)+.008*b;
   const level=.028*sin(6*a+v)+.023*cos(4*a-v*2.75)-.034*v;
   const water=fade(.87,1.201,z)*(1-fade(.176,.37,abs(x-.098)));
   const notch=water*fade(.012,.137,v)*(.306+.064*sin(8*v))*crest;
   const point=[r*x+.129*v*v,h+(-1.298-h)*v+b*level,r*z-.044*v-notch];
   if(!tint)return point;
   const exposure=.743-.482*v+.122*cos(5*a+v*4.28)+.207*rim+.049*grain;
   const c=rgb(0x212038,0x99715a,exposure);
   c.lerp(color(0x363654),.289+.14*sin(5.4*seam));
   c.lerp(color(0xd49b65),.495*vein(seam+.237,.09)*(1-v));
   c.lerp(color(0x845c37),fade(.219,.036,v)*.78);
   c.lerp(color(0x30502a),fade(.132,.029,v+.042*sin(a*9)+.018*sin(a*31)));
   c.lerp(color(0x679633),fade(.098,.004,v+.033*sin(a*9)+.012*sin(a*41)));
   c.multiplyScalar(clamp(1-.449*joint-.544*crack+.051*grain,.176,1.16));
   c.lerp(color(0x122638),.638*water*crest);
   return [...point,c]
 }
 const bedrock=group(land);
 const cliff=patch(bedrock,288,81,(u,v)=>shell(tau*u,v),0xffffff,0,true);
 smoothJoin(cliff,288,81);
 // One set of mineral veins for both light states. Long hairline faults
 // cross the bedding, with small paired highlights on the cut side.
 function grainAt(u,v,x,y,seed){
   const k=fract((x*31.8921+y*7.28351+seed)*.71841);
   const dots=fract((x+13.15*y+seed*7.361)*k*3.4373);
   const h=u+.094*sin(u*2.9-v*1.91)+.028*cos(v*9.63+u*2.23)+.016*sin(u*19+v*12);
   const band=v+.138*sin(u*2.218+seed)+.164*cos(u*.856+v*1.486)+.019*sin(u*14+v*6.417);
   const crack=vein(.832*h+.234*cos(1.619*v)+seed,.05);
   const weathered=.383+.561*sq(cos(u*.411+v*1.44+seed));
   const line=vein(1.237*band+seed,.066);
   const edge=vein(1.237*band+seed-.083,.084);
   const quartz=vein(.502*band+.645*h+seed,.036)*fade(.367,.897,sin(3.541*h+band));
   const grit=.114*(dots-.5)+.078*(k-.5)+.252*fade(.93,.999,dots);
   return clamp(1+grit+.046*sin(14.99*band)+.035*cos(4.199*band+u)+
     weathered*(.298*edge-.476*line-.54*crack+.476*quartz),.283,1.58)
 }
 k.etch(cliff,4,(u,v,x,y)=>{
   const mask=fade(0,.01,min(1-u,u))*fade(.997,.91,v);
   return 1+mask*(grainAt(u*37.194,v*10.57,x,y,431)-1)
 });
 k.etch(lip,3,(u,v,x,y)=>{
   const a=tau*u,[p,z]=shore(a,v);
   const speck=fract((x*213.883+y*61.417)*fract(17.557*y+31.399*x));
   const moss=sin(43*p+27*z)*sin(z*42.22+11*p);
   const spot=fade(.76,.996,moss);
   return .977+.139*(speck-.483)+.074*spot+.064*moss+.153*fade(.924,.983,speck)
 });

 // Irregular columnar joints. Each side is cut from a crooked polygon.
 // Tightly spaced bevels keep the shoulders crisp at oblique angles.
 const splitSeed=n=>{
   let state=0x9e3779b9^n;
   return ()=>{state=(Math.imul(1664525,state)+1013904223)>>>0;return state/4294967296}
 };
 const geo=splitSeed(797);
 function pillar(g,x,y,z,angle,r,h,d,phase,light){
   const pivot=group(g,'',x,y,z);
   pivot.rotation.set(-.319-.327*light+.12*sin(phase),angle,.172*cos(3*phase),'YXZ');
   const N=5+Math.floor(geo()*3),sides=r>.091?5:3,H=r>.082?16:9;
   const nodes=Array.from({length:N},(_,j)=>{
     const a=tau*(j+.243*(geo()-.5))/N,s=.836+.29*geo();
     return [s*sin(a),s*cos(a)]
   });
   const cut=patch(pivot,N*sides,H,(u,v,i,j)=>{
     const sector=Math.floor(i/sides)%N;
     const t=(sides===5?[0,.084,.32,.68,.916]:[0,.13,.87])[i%sides];
     const A=nodes[sector],B=nodes[(sector+1)%N];
     const p=A[0]+(B[0]-A[0])*t,q=A[1]+(B[1]-A[1])*t;
     const s=.811+.134*sin(3.489*p+phase+1.746*q)+.064*cos(18*v+phase);
     const tilt=.226*p-.139*q+.09*sin(2.716*q+phase);
     const shoulder=H===16?[0,.025,.077,.177,.245,.318,.407,.492,.565,.634,.706,.765,.839,.906,.952,.981,1][j]:v;
     const stone=(.843+.171*v)*min(1,shoulder*10,13*(1-shoulder));
     const band=phase+v*2.615+.194*q+.08*sin(7*p+5*v);
     const seam=vein(band,.154)+.538*vein(band+.208,.107);
     const size=stone*(s+.103*q+.106*v-.099*seam+.034*cos(p*21.31+v*35.37));
     const high=(shoulder*2-1)*(.94+.051*q)+tilt;
     const warm=.326+.214*cos(phase*.734)+.349*light+.19*v;
     const c=rgb(0x28273e,0xb07d57,warm);
     c.lerp(color(0x3a425f),.234+.14*cos(8.06*phase));
     c.lerp(color(0xd1a578),.416*vein(band-.166,.162));
     c.lerp(color(0x6e8734),.628*fade(.65,1.,v+.164*p)*fade(.43,.831,light));
     const edge=abs(2*t-1);
     c.multiplyScalar((.576+.487*v+.146*edge+.153*cos(phase+sector*3.46))*(1-.392*seam));
     return [r*(p*size+.181*(2*shoulder-1)),h*(high*stone+(1-stone)*(2*shoulder-1)),d*q*size,c]
   },0xffffff,0);
   smoothJoin(cut,N*sides,H,true,true);
   k.etch(cut,r>.123?4:3,(u,v,x,y)=>{
     const edge=fade(0,.068,min(v,1-v))*fade(0,.033,min(u,1-u));
     const sharp=vein(N*u,.103)*.093;
     return 1+edge*(grainAt(u*N*1.47,v*5.46,x,y,phase)-1+sharp)
   });
   return pivot
 }
 for(let row=0;row<4;row++){
   const n=[29,25,19,13][row];
   for(let j=0;j<n;j++){
     const a=tau*(j+.43*row+.46*geo())/n;
     const v=.161+.189*row+.146*geo();
     const [x,y,z]=shell(a,v,false);
     if(z>.76&&abs(x-.097)<.41)continue;
     const r=.106+.142*geo(),d=.108+.098*geo(),h=.127+.196*geo();
     pillar(bedrock,x,y,z,a,r,h,d,tau*geo(),1.-v);
     if(geo()<.57){
       const [p,q,f]=shell(a+.069,v+.046,false);
       pillar(bedrock,p,q,f,a+.071,r*.497,h*.812,d*1.07,tau*geo(),1.-v-.167)
     }
   }
 }

 // Locate open joints on the actual cut surface, including outcrops.
 // A ray cast from outside prevents either floating or buried sockets.
 bedrock.updateMatrixWorld(true);
 const miner=splitSeed(4198);
 function exposed(a,level){
   const v=vec(sin(a),0,cos(a));
   const ray=new T.Raycaster(vec(v.x*2.16,level,v.z*2.16),v.clone().negate(),0,2.17);
   const hit=ray.intersectObject(bedrock,true)[0];
   if(!hit)return null;
   const n=hit.face.normal.clone().transformDirection(hit.object.matrixWorld);
   if(n.dot(v)<0)n.negate();
   n.y=clamp(n.y,-.94,.168);n.addScaledVector(v,.674);
   n.y-=.44-.29*level;
   return {point:hit.point,normal:n.normalize()}
 }
 function crystal(g,r,h,seed,ice){
   const hue=ice?0xaefff8:0xb2ccff;
   const base=ice?0x046673:0x2d328c;
   const cap=ice?0x3edcbc:0x5486d2;
   const gem=patch(g,30,9,(u,v,i,j)=>{
     const sector=Math.floor(i/5)%6,t=[0,.059,.357,.66,.942][i%5];
     const a=tau*sector/6,b=a+PI/3;
     const x=sin(a)*(1-t)+sin(b)*t,z=cos(a)*(1-t)+cos(b)*t;
     const l=[0,.139,.573,.812,.894,.878,.791,.591,.323,0][j];
     const shift=.096*sin(a+seed)*(1-t)+.096*sin(b+seed)*t;
     const y=[-.127,-.064,.013,.226,.562,.691+shift,.747+shift,.836+shift*.73,.899+shift*.42,1][j];
     const reflection=.23+.38*sq(cos(a+seed))+.129*cos(3*a);
     const edge=pow(abs(2*t-1),9);
     let c=rgb(base,cap,.028+.6*y+.49*reflection);
     c.lerp(color(hue),clamp((.289+.343*reflection)*edge+.162*sq(sin(y*7.63+seed))*(1-y)+
       (j>=6?.33*reflection+.206:0)+(j===9?.41:0)));
     c.multiplyScalar(.739+.327*y+.073*sin(seed+a+.5));
     return [r*(l*x+.126*y),y*h,r*(l*z+.164*y),c]
   },0xffffff,9);
   smoothJoin(gem,30,9,true,true);
   return gem
 }
 const grottoes=[[.668,-.57,.197,true],[-.791,-.689,.117,false],
   [1.952,-.422,.124,false],[3.368,-.891,.181,true],[4.561,-.366,.117,true]];
 for(const [a,level,h,ice] of grottoes){
   const cut=exposed(a,level);
   if(!cut)continue;
   const {point,normal}=cut;
   const p=group(land,'',...point.toArray());
   p.quaternion.setFromUnitVectors(vec(0,1,0),normal);
   const tint=ice?0x39e5cc:0x739aff;
   oval(p,0,-.019,0,h*.546,.055,h*.437,ice?0x143644:0x31264a,0,15);
   for(let j=0;j<9;j++){
     const a=j*2.399,scale=j===0?1.17:.787-.429*(j/8)+.092*miner();
     const m=crystal(p,h*(.158+miner()*.173)*scale,h*scale,miner()*tau,ice);
     const z=j===0?0:h*(.216+miner()*.219);
     m.position.set(z*sin(a),.013-h*.124*miner(),z*cos(a));
     m.rotation.set(j===0?.023:.346+.536*miner(),a,.151*sin(9.46*j),'YXZ')
   }
   const glow=point.clone().addScaledVector(normal,h*.391);
   k.aura(lanterns,...glow.toArray(),h*1.639,tint,.399,.112,9,15);
   seams.push([glow,h*1.696,color(tint)])
 }
 // Chisel protruding faces out of the strata. Their faces catch some
 // reflected sky light and their undersides disappear into cool shade.
 function boulder(g,x,y,z,w,h,d,shade){
   const warm=rnd(),phase=rnd()*tau;
   const rn=rock(g,x,y,z,w,h,d,(u,v,j,f)=>{
     const notch=.134*sin(8.1*v+phase+u*4.277)+.091*sin(15*v+j*3.67+.46*phase);
     const mineral=rgb(0x243149,0x806453,warm*.726+.174);
     const face=rgb(mineral,shade||0xbd9569,.26+.259*v+notch+.127*(u-j));
     return face.multiplyScalar(.804+.342*max(0,v))
   });
   rn.rotation.x=.331*sin(phase);rn.rotation.z=.239*cos(phase);
   if(shade)k.etch(rn,3,(u,v,x,y)=>1.+.892*fade(0,.108,min(v,1-v))*fade(0,.024,min(u,1-u))*
     (grainAt(6*u,v*3.96,x,y,phase)-1));
   return rn
 }


 // A watercourse cut directly into the grass, with foam around the banks.
 const brook=patch(land,166,37,(u,v)=>{
   const z=-1.032+2.309*u,[x,w,y]=river(z),d=v*2-1;
   const ripple=.0037*sin(z*29.12+2.6*d)+.002*sin(78*z-4*d)+.0023*sin(113*z-12*d);
   const under=1.-fade(.084,.262,abs(z-.675+.038*d));
   const caustic=abs(sin(82*u+11*d+.519*sin(136*u-7*d))+cos(72*u-12*d));
   let c=rgb(0x014363,0x20dbce,.299+.147*sin(39*u+2*d)+.369*abs(d)+.19*sin(6*u));
   c.lerp(color(0x86ffd4),.216*fade(.217,.012,caustic));
   c.multiplyScalar(1.-.596*under);
   c.lerp(color(0xd6ffed),fade(.667,1.01,abs(d))*.473+.136*pow(.5+.5*sin(94*u+6*d),7));
   return [x+d*w*1.148*(.04+.96*fade(0,.065,u)),y+ripple-.044*fade(.927,1,u)-.067*(1.-fade(0,.053,u)),z,c]
 },0xffffff,6);
 for(let i=0;i<31;i++){
   const side=i%2?1:-1,z=-.819+1.92*rnd(),[x,w,h]=river(z);
   const l=.028+.076*rnd();
   const px=x+side*(w+.056*side*sin(i*2.42));
   boulder(land,px,h+.013,z,l,.612*l,.712*l,0xb4b38d)
 }
 for(let i=0;i<47;i++){
   const z=-.726+1.909*rnd(),[x,w,h]=river(z);
   const b=(rnd()-.5)*1.67*w;
   oval(land,x+b,h+.006,z,.0025+.006*rnd(),.0019,.011+.026*rnd(),i%2?0x65dcd9:0xc5fcf0,6,6)
 }
 // A curved weir leads into free fall. The stream has a continuous top,
 // back and selvages, so it can be examined from underneath the island.
 const [pourX]=river(1.24);
 const droplets=Array.from({length:139},rnd);
 function vapor(g,c,opacity=.61,luminous=false){
   const m=new T.MeshPhongMaterial({side:T.DoubleSide,color:c,transparent:true,opacity,depthWrite:false,
     specular:0xafdae4,shininess:55});
   m.userData.finish=luminous?2:1;return m
 }
 function spout(u,v,depth=0){
   const a=2*v-1,q=clamp((u-.262)/.738);
   const wave=v+.024*sin(7.6*u+v*8.177)+.019*cos(u*5.2-v*5.413);
   const bend=sin(wave*27+1.77*u)+.376*cos(65*wave+u*4)+.29*sin(83.43*wave-7*u);
   const z=1.062+.594*u-.042*u*u;
   const h=.221-.016*u-.076*q-1.256*q*q;
   const width=.175-.045*fade(.0,.56,q)+.063*q*q*q;
   const x=pourX+a*width+.018*sin(a*2.161+u*4.2)+.023*q*q+.007*sin(24*u+3*a)*q;
   const foam=fade(.676,1,abs(a))+.321*fade(.451,1,bend);
   const normal=.0043*bend+.019*(1-a*a)+.008*cos(u*11-2.1*a)-
    depth*(.012+.068*(1-fade(.1,.64,q))+.009*bell(v)+.005*sin(v*9.68));
   const angle=Math.atan2(.016+(q>0?(.076+2.512*q)/.738:0),.594-.084*u);
   const y=h+cos(angle)*normal+.004*cos(39*u+11*v)*max(0,1-u*2);
   const w=z+sin(angle)*normal;
   return [x,y,w,foam,bend,q,wave,angle]
 }
 function curtain(u,v,depth=0){
   const [x,y,z,foam,bend,q,wave]=spout(u,v,depth);
   const a=sin(16*wave+3.1*u)*.13+.064*sin(108*wave+6.71*q);
   const reflection=pow(max(0,cos(8.6*u-.55+.538*bend)),6);
   const level=clamp(.14+.118*bend+a+.283*(1-q)+.117*reflection);
   const c=rgb(0x025488,0x1ad7c2,level);
   c.lerp(color(0x139eca),.41*fade(.2,.832,q));
   const stream=.5+.5*cos(57*wave+u*8.715+2*cos(12*wave-q*9));
   const shoal=fade(.72,1,stream)*(.41+.46*reflection);
   const veil=.009+.457*foam+.066*reflection+.19*shoal+.478*fade(.613,.943,q);
   c.lerp(color(0xafffea),clamp(veil));
   if(depth)c.multiplyScalar(.72);
   return [x,y,z,c]
 }
 patch(land,84,54,(u,v)=>curtain(u,v),0xffffff,5);
 patch(land,36,28,(u,v)=>curtain(u,v,1),0xffffff,5,true);
 for(const side of [0,1])patch(land,84,4,(u,v)=>{
   const [x,y,z,foam,,q]=spout(u,side,v);
   return [x+(side-.5)*.031*bell(v)*(1-.64*q),y,z,rgb(0x0f9fb2,0xd8ffff,.248+.321*bell(v)+.09*foam)]
 },0xffffff,5,!side);
 // Broken highlights follow shallow ridges in the water. Vary both width
 // and length to avoid regular stripes at the lip and the base of the drop.
 for(let i=0;i<96;i++){
   const x0=droplets[i],u0=.024+droplets[(i+83)%139]*.867;
   const extent=.022+.095*droplets[(i*5+3)%139]+.057*u0;
   const phase=tau*droplets[(i+65)%139],w=.0021+.011*droplets[(i+103)%139];
   const color0=rgb(0x1facc0,0xe0fff2,.328+.344*sin(phase)+.19*u0);
   patch(land,12,2,(a,b)=>{
     const u=u0+min(.993-u0,extent)*a;
     const v=clamp(x0+.015*sin(u*14+phase)+(2*b-1)*w*bell(a,.52),.006,.994);
     const [x,y,z,,,,,angle]=spout(u,v);
     const lift=.0044+.0037*bell(a)*(1-abs(2*b-1));
     return [x,y+lift*cos(angle),z+lift*sin(angle),rgb(color0,0xffffff,.303*bell(a))]
   },0xffffff,6)
 }
 // The water dissolves into a low, scalloped cloud. Exterior sprays rise
 // ballistically from the impact. Their moving silhouettes also read at night.
 const foamX=pourX+.019,foamY=-1.125,foamZ=1.626;
 const crest=group(land,'',foamX,foamY,foamZ);
 const mistPalette=(x,y,z)=>rgb(0x2387a3,0xe1f9ff,.435+2.67*y-.419*x+.105*sin(z*34+25*x));
 const basin=[[0,.0,0,.377,.139,.198],[-.162,.029,.037,.151,.144,.162],
   [.103,.073,.029,.159,.139,.132],[.277,.004,.038,.101,.075,.107],
   [.016,.015,.121,.149,.112,.115],[-.073,.084,-.045,.164,.128,.108],
   [-.263,-.006,.033,.118,.088,.105],[.201,.019,-.062,.123,.091,.102]];
 k.cluster(crest,basin,(...xyz)=>[mistPalette(...xyz)],0xffffff,68,34,.193);
 for(let i=0;i<113;i++){
   const a=2.39996*i,r=.53+.51*droplets[(i+25)%139];
   const x=.326*sin(a)*r,z=.19*cos(a)*r,y=.101+.071*cos(5*a)*r+.061*droplets[i]-.129*r*r;
   const l=.002+.013*droplets[(i+36)%139];
   oval(crest,x,y,z,l*1.2,l,l,mistPalette(x,y+.08,z),0,7)
 }
 // The first collision makes a dense crest. The downwind side fans
 // out into cooler, translucent mist with a tapering lower boundary.
 for(let j=0;j<3;j++){
   const p=group(root,'',foamX+[.292,-.249,.177][j],foamY+[.014,-.002,.096][j],foamZ+.077-.049*j);
   p.scale.set(.79-.11*j,.718-.15*j,.842-.084*j);p.rotation.z=.17-.096*j;
   k.cluster(p,basin,(x,y,z)=>[rgb(0x5cabce,0xd3faff,.414+3.*y-.39*x),
     fade(-.114,.102,y-.027*sin(18*x+z*9))*(1-fade(.066,.376,abs(x)))],
     vapor(root,0xffffff,.51),42,24,.336)
 }
 const splash=[];
 for(let i=0;i<7;i++){
   const p=group(root,'Spindrift'+i);
   const sign=i%2?1:-1;
   for(let j=0;j<7;j++){
     const d=droplets[i*7+j],r=.004+.014*d;
     oval(p,.018*j*sign,-.0031*j*j+.03*d,.048*sin(2.4*j+i),r,r*(1.16+d),r,
       j%3===0?0x90e3e4:0xf1fbff,1,7)
   }
   splash.push(p)
 }
 const spray=[];
 for(let i=0;i<19;i++){
   const p=group(root,'Fall'+i);
   const w=.006+.009*droplets[i],h=.037+.063*droplets[15+i];
   // A tapering dash, one trailing bead and two smaller edge droplets.
   const trace=patch(p,7,9,(u,v)=>{
     const f=.46+.57*(1-v),a=tau*u;
     const r=w*bell(v,.642)*f;
     return [sin(a)*r+v*v*.009*sin(7*i),h*(2*v-1),cos(a)*r,
       rgb(0x50b4ce,0xf2ffff,.811+.174*cos(a)-.428*v)]
   },0xffffff,1);
   smoothJoin(trace,7,9,true,true);
   for(let j=0;j<3;j++){
     const r=(.84+.38*cos(i*2.39+j*4.5))*w;
     oval(p,.013*cos(j*4.92+2.56*i),h*(j===2?-1.23:1.18+.528*j),.018*sin(j*7.17),
       r,r*(1.22+.73*droplets[33+i]),r,j===0?0xdffff9:0x86dee7,1,7)
   }
   spray.push(p)
 }

 // A shallow cup of scalloped petals and a raised pollen disk.
 // Contact effects rest disabled, outside the shared static lighting.
 // Two water sheets lift off the surface around a fingertip. A fine
 // spray and a fading spectral bow hang in the mist after a long touch.
 const forks=[],bows=[];
 for(const side of [-1,1]){
   const p=group(root,side<0?'VeilL':'VeilR',.098,-.047,1.482);
   p.visible=false;
   forks.push(p);
   const map=k.mapTile(142,64,(u,v)=>{
     const phase=3.371*u+.633*side;
     const a=sin(41.762*v+phase+.927*sin(17.881*v-3.916*u));
     const ridges=pow(.5+.5*a,2.251);
     const edge=fade(.319,.5,abs(v-.5));
     const tint=clamp(.271+.71*ridges+.331*edge+.169*sin(12*u+3.1*v));
     const tail=fade(.158+.397*ridges,1,u);
     return [57+195*tint,176+79*tint,211+44*tint,
       (.483+.29*ridges+.21*edge)*fade(0,.193,u)*(1-tail)*fade(0,.113,bell(v))]
   });
   const mat=new T.MeshBasicMaterial({map,transparent:true,opacity:.852,side:T.DoubleSide,depthWrite:false});
   mat.userData.finish=2;
   const w=patch(p,43,23,(u,v)=>{
     const f=bell(u),q=2*v-1;
     const width=.072+.032*f-.029*u;
     const x=side*(.059+.204*u+.043*f+q*width+.0087*sin(9.373*u+v*6.81));
     const y=.061-.166*u-.611*u*u+.054*q*f;
     const z=.142*u+.043*bell(u)+.014*cos(19*v+u*5.42)+.003;
     return [x,y,z]
   },mat);
   w.userData.optics=[.23,.761,false];
   for(let i=0;i<8;i++){
     const x=i*.1244,off=sin(3.33*i+side);
     const y=.039-.174*x-.608*x*x;
     oval(p,side*(.108+.278*x+.032*off),y,.052+.21*x+.022*off,.0103,.014+.015*x,.0092,
       i%2?0x9fe1eb:0xcaf9f6,1,8)
   }
 }
 for(const night of [false,true]){
   const p=group(root,night?'Moonbow':'Rainbow',foamX,-1.12,1.787);
   p.visible=false;bows.push(p);
   const swatch=night?
     [[121,117,255],[106,155,255],[95,231,253],[153,253,244],[217,238,255],[239,199,255],[186,149,252]]:
     [[175,99,252],[105,121,252],[77,203,254],[116,246,157],[255,230,91],[255,151,38],[255,76,51]];
   const map=k.mapTile(196,100,(u,v)=>{
     const f=cos(tau*v),i=(f+1)*2.9999,j=Math.floor(i),d=i-j;
     const c=swatch[j].map((x,k)=>x+(swatch[j+1][k]-x)*d);
     const density=(.791+.104*sin(4*PI*u+.371))*fade(.021,.633,sin(PI*u));
     const band=(1-fade(.488,1,abs(f)))*(.825+.175*sq(sin(tau*v)));
     return [...c,clamp(band*density)]
   });
   const m=new T.MeshBasicMaterial({map,transparent:true,opacity:night?.336:.437,side:T.DoubleSide,depthWrite:false});
   m.userData.finish=2;
   const arc=patch(p,68,36,(u,v)=>{
     const b=(.014+.972*u)*PI,t=tau*v,r=.527+.104*cos(t);
     return [r*cos(b),r*sin(b)*.876,.021*sin(t)+.095*sin(b)-.051*cos(2*b)]
   },m);
   smoothJoin(arc,68,36,false);
   arc.userData.optics=[.103,.927,false];
 }

 function flower(p,r,c,seed){
   const n=seed%3?5:7;
   const head=patch(p,n*5,3,(u,v)=>{
     const a=u*tau,t=cos(n*a);
     const w=v*r*(.797+.174*t+.079*sin(3*a+seed));
     const lift=r*(.141*v+.178*sq(v)*t+.178*v*sq(cos(a+seed))+.103*v*sin(a));
     const tone=rgb(0xf8aa37,c,clamp(1.16*v+.131*t));
     tone.lerp(color(0xfffadd),.206*sq(v)*(.573+.416*t));
     return [w*sin(a),lift,w*cos(a),tone]
   },0xffffff,0,true);
   smoothJoin(head,n*5,3);
   oval(p,0,r*.123,0,r*.289,r*.207,r*.289,seed%2?0xffba21:0xd88929,0,7)
 }
 // Timber, glass, hardware. Unrounded backs of trim pieces are buried
 // in the masonry. Work at the scale of the grain of the wooden model.
 function beam(g,x,y,z,w,h,d,c,r=.0019){return box(g,x,y,z,w,h,d,c,0,r,1)}
 function board(g,a,b,w,d,c){
   const axis=vec(...b).sub(vec(...a));
   const middle=vec(...a).add(vec(...b)).multiplyScalar(.5);
   const o=beam(g,...middle.toArray(),w,axis.length(),d,c);
   o.quaternion.setFromUnitVectors(vec(0,1,0),axis.normalize());
   return o
 }
 function glass(g,x,y,z,w,h){
   beam(g,x,y,z,w+.038,h+.036,.023,wood);
   beam(g,x,y,z+.013,w+.017,h+.018,.012,ink);
   const pane=patch(g,14,18,(u,v)=>{
     const c=rgb(0x215877,0x91dbdc,v*.839+.136*cos((u+v)*4.81));
     const glint=.339*fade(.73,.96,cos(9*u-11*v))+.121*v;
     c.lerp(color(0xfff5c6),glint);
     const edge=min(u,1-u);
     const drape=.102+.152*sq(2*v-.832)+.026*cos(16*v);
     const fold=rgb(0x6d3444,0xf5cf94,.439+.327*cos(41*edge-5*v));
     c.lerp(fold,.856*fade(drape+.011,drape-.043,edge));
     c.multiplyScalar(.632+.368*fade(0,.152,min(edge,v,1-v)));
     return [x+(u-.5)*w,y+(v-.5)*h,z+.021,c]
   },0xffffff,2);
   k.etch(pane,3,(u,v)=>1+.196*vein(u*.393+v*.378-.396,.018)+.113*vein(u*.393+v*.378-.451,.009));
   beam(g,x,y,z+.023,.009,h,.008,cream);
   beam(g,x,y+.018,z+.024,w,.01,.008,cream);
   beam(g,x,y-h*.5-.017,z+.004,w+.062,.023,.069,cream)
 }
 function door(g,x,y,z,w,h,paint){
   const p=group(g,'',x,y,z);
   const radius=w*.5;
   function shape(r){
     const pts=[[r,.017,.015],[r,h,.015]];
     for(let i=1;i<=12;i++){
       const a=PI*i/12;
       pts.push([r*cos(a),h+r*sin(a),.015])
     }
     pts.push([-r,.017,.015]);return pts
   }
   for(let i=0;i<7;i++){
     const x=(i-3)*w/7,t=h+sqrt(max(0,radius*radius-x*x));
     beam(p,x,t*.5,0,w/7-.001,t,.027,color(paint).clone().multiplyScalar(.716+.358*rnd()))
   }
   sweep(p,shape(radius+.008),.018,dark,0,33,8);
   sweep(p,shape(radius+.017),.007,cream,0,34,6);
   beam(p,0,.011,.026,w+.069,.031,.113,0xc88354);
   beam(p,0,-.006,.075,w+.109,.026,.114,0xbe9367);
   for(const b of [.776,.239]){
     beam(p,-w*.297,h*b,.017,w*.373,.022,.012,dark);
     oval(p,-w*.162,h*b,.025,.006,.006,.003,gold,3,7)
   }
   ring(p,0,h-.001,.019,radius*.412,.009,cream,0,18,6).rotation.x=0;
   oval(p,0,h-.001,.018,radius*.383,radius*.383,.009,0xaeded8,2,12);
   oval(p,w*.293,h*.412,.036,.014,.014,.018,gold,3,9)
 }
 function shutter(g,x,y,z,w,h,c=teal){
   beam(g,x,y,z,w,h,.026,c);
   for(let j=0;j<6;j++)beam(g,x,y-h*.371+j*h*.151,z+.014,w*.794,.008,.009,navy)
 }
 function luminaire(g,x,y,z,l=.103){
   const p=group(g,'',x,y,z);p.scale.setScalar(l/.103);
   cyl(p,0,0,0,.038,.032,.083,0xffd36b,2,10);
   cyl(p,0,-.043,0,.041,.034,.012,dark,0,12);
   cyl(p,0,.056,0,.011,.054,.039,navy,0,10);
   for(let i=0;i<4;i++){
     const a=i*PI*.5+.784;
     cyl(p,...around(a,.034,0),.004,.004,.089,wood,0,5)
   }
   oval(p,0,.082,0,.009,.013,.009,gold,3,7)
 }
 function deck(g,x,y,z,w,h,d,c,seed){
   const p=group(g,'',x,y,z);
   beam(p,0,-.0014,0,w,h-.002,d,c,.004);
   const tone=color(c);
   const woodTop=patch(p,8,17,(u,v)=>{
     const bend=.01*cos(10.6*u+v*6.14)+.029*sin(5*v+seed);
     const knot=dist(u-.373,v*3.216-1.493-.9*cos(seed));
     const hair=.121*sin(27*u+7*bend+seed*9.4)+.09*cos(13.2*u-3*v+seed*.73);
     const edge=(1.-fade(0,.103,min(1-u,u)))+(1.-fade(0,.051,min(v,1-v)));
     const tint=tone.clone().multiplyScalar(1.061+hair+.161*edge-.286*fade(.25,0,knot));
     return [(u-.5)*(w-.006),h*.5-.0021*edge+.00028*sin(26*u-3*v),(v-.5)*(d-.006),tint]
   },0xffffff,0,true);
   k.etch(woodTop,6,(u,v,x,y)=>{
     const q=u-.373,z=v*3.216-1.493-.9*cos(seed);
     const knot=dist(q,z);
     const warping=q*.941*fade(.386,.00,knot);
     const stroke=8.31*(u+warping)+.263*sin(3.76*v+seed)+.153*cos(u*4.17+5*v);
     const cut=vein(stroke+.401*sin(3.17*stroke),.133);
     return 1.021+.063*sin(5.73*stroke)+.069*sin(116*u+7*v)+.05*cos((x+y*5.)*14.27)
      -.212*cut-.314*vein(knot-.087,.036)*fade(.226,.116,knot)
   });
   return p
 }
 // Small arched footbridge, curved stringers and two brass lanterns.
 const spanX=.828,x0=-.311,bridge=.675;
 const plankY=t=>.358+.084*sin(PI*t);
 for(let i=0;i<13;i++){
   const t=i/12,x=x0+t*spanX,y=plankY(t);
   const c=rgb(0x945033,0xf4b958,.216+.663*rnd());
   const plank=deck(land,x,y,bridge,.066,.032,.337+.013*rnd(),c,i+.1);
   plank.rotation.z=.292*cos(PI*t);
   for(const side of [-1,1]){
     cyl(land,x,y+.017,bridge+.112*side,.006,.006,.009,wood,0,6);
     if(i%3===0){
       beam(land,x,y-.056,bridge+.147*side,.031,.421,.031,wood,.004);
       beam(land,x,y+.139,bridge+.147*side,.042,.021,.042,toast,.004);
       if(i%12===0&&side===(i?-1:1))luminaire(land,x,y+.201,bridge+.147*side,.096);
       else cyl(land,x,y+.151,bridge+.147*side,.008,.031,.023,0xe6b067,0,8)
     }
   }
 }
 for(const side of [-1,1]){
   for(const h of [-.047,.081,.127]){
     const rail=Array.from({length:9},(_,i)=>[x0+i*spanX/8,plankY(i/8)+h,bridge+.147*side]);
     sweep(land,rail,h<0?.032:h<.1?.007:.014,h>.1?toast:wood,0,23,7)
   }
 }
 function path(pts,n){
   const trail=new T.CatmullRomCurve3(pts.map(([x,z])=>vec(x,0,z)));
   const walk=trail.getSpacedPoints(n);
   for(let j=0;j<walk.length;j++){
     const v=walk[j],t=trail.getTangentAt(j/n),x=v.x+.013*cos(j*2),z=v.z+.019*sin(j*2.14);
     const step=rock(land,x,height(x,z)+.009,z,.109+.026*rnd(),.029,.06+.02*rnd(),
       rgb(0xa97852,0xffdd95,.342+.66*rnd()));
     step.rotation.y=Math.atan2(t.x,t.z);
     step.rotation.z=.116*sin(j*8.4)
   }
 }
 path([[-.294,.658],[-.454,.589],[-.596,.442],[-.622,.181]],5);
 path([[.491,.668],[.707,.631],[.831,.495],[.893,.326]],4);

 // The mill tapers on a stone plinth. A small timber gallery wraps the
 // upper storey below the shingles, clear of the swept path of the blades.
 const windX=-.697,windY=.267,windZ=-.368,millYaw=.217;
 const tower=group(land,'',windX,windY,windZ);
 tower.rotation.y=millYaw;
 turn(tower,0,0,0,[[0,-.128],[.433,-.128],[.458,-.072],[.451,.038],
   [.443,.122],[.414,.164],[.347,.642],[.319,.943],[.312,1.082],[0,1.082]],wall,0,52);
 ring(tower,0,.146,0,.418,.019,toast,0,57,8);
 for(let j=0;j<3;j++)for(let i=0;i<22;i++){
   const a=tau*(i+j*.5)/22;
   const rock=beam(tower,...around(a,.446-j*.007,-.064+.075*j),.128,.069,.037,rgb(0x5f4540,0xdc9563,.669*rnd()),.005);
   rock.rotation.y=a
 }
 // Individual flecks of plaster have worn through to warm brick.
 for(let i=0;i<36;i++){
   const a=tau*rnd(),h=.194+.846*rnd(),r=.433-.123*h;
   const o=beam(tower,...around(a,r,h),.042+rnd()*.066,.033,.012,pick(bricks),.004);
   o.rotation.y=a
 }
 for(let i=0;i<6;i++){
   const f=group(tower);f.rotation.y=tau*i/6;
   glass(f,0,.816,.342,.115,.183);
   for(const d of [-1,1])shutter(f,.107*d,.819,.338,.039,.197,0x3f8a81);
   if(i)glass(f,0,.367,.399,.089,.108)
 }
 door(tower,0,.076,.437,.187,.231,0x763120);
 for(const d of [-1,1]){
   const a=around(d*.758,.414,.263);
   luminaire(tower,...a,.082);
   beam(tower,a[0],a[1]-.069,a[2]-.026,.061,.021,.112,0x672b20)
 }
 cyl(tower,0,.612,0,.456,.445,.039,wood,0,52,.006);
 for(const [r,y,t,c] of [[.457,.607,.012,toast],[.443,.715,.009,wood],[.346,.946,.021,wood],[.386,1.048,.033,dark],[.42,1.073,.015,cream]]){
   ring(tower,0,y,0,r,t,c,0,61,7)
 }
 for(let i=0;i<24;i++){
   const a=i*PI/12;
   cyl(tower,...around(a,.442,.667),.008,.009,.104,toast,0,6);
   if(i%2===0)stick(tower,around(a,.356,.476),around(a,.443,.597),.014,.017,wood,0,6)
 }
 // Staggered rows of curved terracotta shingles covering a bell-shaped cap.
 const radiusRoof=u=>.449*(1-u)**1.237+.039*sq(sin(u*PI))+.021;
 for(let j=0;j<7;j++){
   const count=30-3*j;
   for(let i=0;i<count;i++){
     const a=(i+j*.5)*tau/count,cn=rgb(0x98271a,0xff6641,.186+.724*rnd());
     const scale=patch(tower,5,7,(u,v)=>{
       const h=(j+u*1.21)/7,b=a+1.041*(v-.5)*tau/count;
       const r=radiusRoof(min(1,h))+.018*(1-u)+.011*sin(PI*v)-.003*sq(u)+.004*bell(u,1.7);
       return [...around(b,r,1.092+.461*h-.016*bell(v)*(1-u)),cn.clone().multiplyScalar(.629+.308*bell(v)+.099*cos(3.58*u))]
     },0xffffff,0,true);
     k.etch(scale,3,(u,v,x,y)=>.987+.246*vein(u-.084,.064)+.07*cos(73*v-11*u)+.065*sin(182*x+13.763*y+i));
   }
 }
 turn(tower,0,1.083,0,[[0,-.017],[.477,-.017],[.482,.002],...Array.from({length:15},(_,i)=>[max(.003,radiusRoof(i/14)-.022),.46*i/14]),[0,.472]],0x973424,0,45);
 ring(tower,0,1.091,0,.479,.013,red,0,54);
 cyl(tower,0,1.554,0,.023,.061,.14,toast,0,16);
 oval(tower,0,1.657,0,.043,.061,.043,gold,3,16);
 const gear=group(root,'Gearbox',windX,windY,windZ);gear.rotation.y=millYaw;
 const mill=group(gear,'Mill',0,1.113,.586);
 Object.assign(mill.userData,{night:'NightMill',relight:twilight});
 stick(tower,[0,1.113,.121],[0,1.113,.59],.082,.046,dark,1);
 for(let i=0;i<4;i++){
   const sail=group(mill);sail.rotation.z=i*PI/2;
   const tip=.866;
   beam(sail,0,.447,0,.031,.879,.041,0x7c371e,.005);
   for(let j=0;j<8;j++){
     const a=.293+.0789*j;
     beam(sail,.066,a,0,.195,.012,.017,wood,.002);
     if(j===0||j===7)beam(sail,.07,a+.014,.011,.18,.007,.011,0xe4944b)
   }
   beam(sail,.157,.572,-.001,.013,.56,.014,wood);
   // Canvas bellies between spars and has a double stripe near the tips.
   for(let j=0;j<7;j++){
     const canvas=patch(sail,7,12,(u,v)=>{
       const puff=.018*bell(u)*bell(v)+.00088*sin(u*7.426+v*21.63)*bell(u);
       const c=rgb(j===5||j===6&&u<.34?0xbb3321:0xf5da9b,j===5||j===6&&u<.34?0xed6043:0xfff8db,.573+.391*bell(v));
       return [.013+.137*v,.299+.079*j+.069*u,.004+.021*v+puff,c]
     },0xffffff,0,true);
     k.etch(canvas,6,(u,v,x,y)=>{
       const hem=vein(v+.042,.023);
       return 1.+.042*cos(1.84*x+.261*sin(y))+.047*sin(1.77*y)-.229*hem+
         .234*vein(u*8,.268)*vein(v-.069,.017)
     })
   }
   for(const j of [0,1]){
     sweep(sail,[[0,.149,.003],[.083,.227,.002],[.155,.295+j*.017,0]],.0032,toast,0,7,5)
   }
   for(const q of [.147,.274,tip])cyl(sail,0,q,0,.023,.023,.036,gold,3,9)
 }
 for(const [r,h,z,c] of [[.128,.043,.019,wood],[.103,.037,.039,red],[.057,.051,.077,gold]]){
   cyl(mill,0,0,z,r,r,h,c,c===gold?3:0,26,.005).rotation.x=PI/2
 }
 oval(mill,0,0,.097,.032,.032,.016,0xffdd63,3,16);
 for(let i=0;i<6;i++){
   const a=tau*i/6;
   oval(mill,.076*sin(a),.076*cos(a),.061,.009,.009,.009,cream,0,7)
 }

 // The cottage is a timber-framed gable house. Eaves, battens, ridge
 // caps and curved pantiles are distinct silhouettes when seen from above.
 const cabin=group(land,'',.879,.381,.033);
 cabin.rotation.y=-.429;
 for(const d of [-1,1])for(const q of [-1,1]){
   beam(cabin,.271*d,-.08,.236*q,.081,.24,.073,dark,.005);
   beam(cabin,.334*d,.25,.245*q,.042,.468,.047,wood,.004)
 }
 beam(cabin,0,.004,0,.795,.086,.673,wood,.014);
 beam(cabin,0,.032,0,.826,.026,.691,toast,.007);
 beam(cabin,0,.249,0,.671,.431,.521,wall,.012);
 for(const d of [-1,1]){
   for(let i=0;i<11;i++){
     const w=.674-.061*i;
     beam(cabin,0,.473+i*.034,d*.25,w,.039,.045,
       i%2?0xffd195:0xffdeaa,.003)
   }
   beam(cabin,0,.474,.27*d,.734,.044,.029,wood,.006);
   beam(cabin,0,.648,.265*d,.04,.346,.036,toast,.004);
   const e=group(cabin);e.rotation.y=d*PI*.5;
   glass(e,0,.273,.344,.196,.193);
   beam(e,0,.073,.363,.571,.041,.034,toast,.004);
   for(const a of [-1,1])shutter(e,.154*a,.278,.334,.068,.218);
   beam(e,0,.434,.35,.604,.041,.056,wood,.006);
   for(let i=0;i<5;i++){
     const t=-.212+i*.106;
     board(e,[t,.376,.357],[t,.441,.413],.029,.029,0xa64c23)
   }
   const f=group(cabin);if(d<0)f.rotation.y=PI;
   const wreath=ring(f,0,.601,.286,.076,.016,cream,0,22);
   wreath.rotation.x=0;
   ring(f,0,.601,.294,.059,.009,wood,0,22).rotation.x=0;
   oval(f,0,.601,.292,.056,.056,.011,0x88dcdd,2,17);
   beam(f,0,.601,.305,.109,.009,.011,ink);
   beam(f,0,.601,.305,.009,.108,.011,ink);
   if(d>0){
     door(f,-.165,.041,.272,.161,.217,teal);
     glass(f,.133,.254,.268,.156,.164);
     for(const q of [-1,1])shutter(f,.136+.124*q,.254,.275,.042,.181,red);
     luminaire(f,-.022,.352,.304,.073)
   }else{
     for(const q of [-1,1])glass(f,q*.151,.241,.269,.159,.217)
   }
   // Window boxes full of geraniums.
   const p=group(e,'',0,.132,.394);
   beam(p,0,0,0,.296,.057,.086,0x813b23,.003);
   for(const h of [-.017,.018])beam(p,0,h,.043,.314,.021,.012,0xd18639);
   for(let i=0;i<13;i++){
     const x=-.136+i*.022,h=.047+.024*rnd();
     oval(p,x,h-.029,.01,.029,.027,.038,0x417527,0,7);
     const florets=group(p,'',x,h+.003,.015);
     florets.rotation.set(1.026+.344*sin(2.348*i),i*.212,.293*cos(4.34*i),'ZXY');
     flower(florets,.0215,i%4===0?0xffc440:i%3?0xff324b:0xff7351,i);
     leafBlade(group(p,'',x,h-.012,.028),.436*cos(i*3.),.037,.376,-.03,i%2?0x84bd38:0xadc938)
   }
 }
 for(let d of [-1,1]){
   const roof=group(cabin,'',0,.864,0);roof.rotation.z=-d*.796;
   beam(roof,d*.284,-.016,0,.596,.049,.714,navy,.003);
   for(let row=0;row<6;row++)for(let i=0;i<11;i++){
     const hue=rnd();
     const enamel=patch(roof,6,9,(u,v)=>{
       const w=.0934*(row+u*1.192)+.006*bell(v)*u;
       const h=.011+.016*u+.021*bell(v,.681)-.004*sq(2*u-1);
       const c=rgb(0x0f5b64,0x39ad9e,hue*.712+.266*u).multiplyScalar(.823+.152*bell(v)+.123*u);
       return [d*w,h,(i+v-5.5)*.065,c]
     },0xffffff,0,d>0);
     k.etch(enamel,3,(u,v,x,y)=>.937+.136*sq(sin(v*PI))+.228*vein(u-.945,.049)+
       .13*vein(v-.366,.041)+.05*cos(x*29.19+y*93.871+i));
   }
   for(const side of [-1,1]){
     beam(roof,d*.287,.009,side*.363,.638,.047,.044,cream,.005);
     beam(roof,d*.3,-.023,side*.373,.632,.026,.046,0x99401e,.005);
     oval(roof,d*.576,.007,side*.387,.013,.013,.009,gold,3,7)
   }
   beam(roof,d*.581,.01,0,.038,.063,.793,navy,.012);
   const gutter=group(roof,'',d*.606,.028,0);
   cyl(gutter,0,0,0,.023,.023,.763,0x267972,0,12).rotation.x=1.571
 }
 for(let i=0;i<10;i++){
   const ridge=cyl(cabin,0,.884,-.342+i*.076,.042,.037,.089,i%2?0x1a6063:teal,0,12);
   ridge.rotation.x=1.571
 }
 // A corbelled brick chimney and tiny iron spark cap.
 const chimney=group(cabin,'',.241,.698,-.211);
 for(let j=0;j<8;j++){
   const w=.119+(j===5||j===7?.033:0);
   const course=group(chimney,'',0,-.122+j*.048,0);course.rotation.y=j%2?PI/2:0;
   const length=w*.538,c=pick(bricks);
   beam(course,0,0,0,w*.902,.047,w*.916,0x714938,.002);
   for(const side of [-1,1]){
     const tint=color(c).clone().multiplyScalar(side===1?1.087:.862);
     beam(course,side*length*.537,0,0,length-.002,.044,w*1.061,tint,.004)
   }
   if(j===7)beam(chimney,0,-.096+j*.048,0,.093,.019,.094,dark,.003)
 }
 for(const side of [-1,1])beam(chimney,.039*side,.287,0,.011,.116,.014,ink);
 cyl(chimney,0,.361,0,.016,.102,.066,dark,0,9);
 // Porch with narrow weathered planks and a pair of railings.
 const porch=group(cabin,'',-.143,.019,.411);
 for(let i=0;i<6;i++)deck(porch,(i-2.5)*.063,0,0,.062,.044,.221,i%2?toast:0xa86a39,i+26);
 for(let i=0;i<2;i++)beam(porch,0,-.039-.044*i,.136+.042*i,.304,.053,.097,toast,.004);
 for(const side of [-1,1]){
   beam(porch,.173*side,.023,.072,.031,.237,.03,wood);
   beam(porch,.173*side,.116,0,.037,.03,.23,cream,.003);
   beam(porch,.173*side,.116,.073,.045,.037,.043,teal,.004)
 }
 // Pennant sewn with a gold border and a small sunburst.
 const mastX=.784,mastZ=.11;
 cyl(land,mastX,1.418,mastZ,.009,.014,.479,wood,0,11);
 oval(land,mastX,1.666,mastZ,.019,.03,.019,gold,3,13);
 flag.position.set(mastX,1.612,mastZ);
 patch(flag,22,11,(u,v)=>{
   const x=u*.398,y=-v*.164*(1-u)-.104*u;
   const z=.061*sin(u*6.23)*u+.018*cos(v*3.05+2*u);
   const edge=abs(2*v-1);
   const base=rgb(0xb82118,0xff5c37,.44+.47*cos(5.3*u-v));
   base.lerp(color(0xffcb50),fade(.751,1.01,edge));
   if(dist(x-.082,y+.094)<.031)base.set(0xffdc8d);
   return [x,y,z,base]
 },0xffffff,0,true);
 const chimneyTop=vec(.241,1.061,-.211).applyEuler(cabin.rotation).add(cabin.position);
 const smokePuffs=[];
 for(let i=0;i<9;i++){
   const p=group(root,'Puff'+i);
   // Nested translucent shells taper to zero coverage in all directions.
   // Wind shear elongates the veil after the smoke clears the chimney cap.
   const o=k.aura(p,0,0,0,.127,0xaab4b2,.394,.061,8,13);
   o.scale.set(.861,1.034,.796);
   p.rotation.z=-.173;
   smokePuffs.push(p)
 }

 // Moss and hanging heart-shaped leaves sit on the crest of each ledge.
 const green=splitSeed(1707);
 // A folded blade has a bright midrib, a thin rim and two independent
 // halves. Stems use the same pivot so the petiole never peels away.
 function leafBlade(g,a,size,spread,pitch,shade,twist=0,ivy=false){
   const blade=group(g);blade.rotation.set(pitch,a,twist,'YXZ');
   const bend=sin(27.717*a+3.39*size);
   patch(blade,ivy?8:5,ivy?4:2,(u,v)=>{
     const t=2*v-1;
     const profile=bell(pow(u,ivy?.682:.881),ivy?.695:.761);
     const flank=ivy?.79+.291*sq(cos((u-.209)*7.645)):.936+.064*cos(u*13.);
     const w=size*spread*profile*flank;
     const raised=w*(.28-.363*abs(t))+.09*w*t*bend;
     const c=rgb(0x10432d,shade,.219+.414*u+.283*profile);
     c.lerp(color(0xffef95),(.129+.079*u)*max(0,1-3*abs(t))*profile);
     c.multiplyScalar(.961-.138*t+.084*cos(u*10.3+abs(t)*5));
     const l=size*(u-(ivy?.086:.009)*sq(t)*bell(u)*fade(.53,0,u));
     return [t*w+.052*size*bend*sq(u),raised+size*(.135*bell(u)-.201*u*u),l,c]
   },0xffffff);
 }
 function vine(a,len,start){
   const [x,z]=shore(a,1.007),n=11+Math.round(len*8);
   const y=height(x,z);
   const p=group(land,'',x,y,z);p.rotation.y=a;
   const path=u=>[.087*sin(u*5.14+start)-.024*cos(9.71*u+start),
      .051-len*u,.043+.082*sin(u*3.51+.3)-.064*u*u];
   sweep(p,Array.from({length:12},(_,i)=>path(i/11)),u=>.0098-.0062*u,
     (u,t)=>rgb(0x224a26,0x90a934,.42+.221*cos(3*t)+.116*u),0,29,7);
   for(let j=0;j<n;j++){
     const u=j/n,h=group(p,'',...path(u)),length=(.039+.141*(1-u)*(.456+.544*green()))*min(1,len*1.21+.31);
     const c=rgb(0x48a043,0xcddd49,.687*green()+.244*u);
     leafBlade(h,(j%2?-1:1)*(.814+.569*green()),length,.41,.39+.517*green(),c,(j%2?-1:1)*.59,true);
     if(j%5===3){
       const side=(j%2?1:-1);
       const tip=[.062*side,-.067,.052];
       stick(h,[0,0,0],tip,.004,.0019,0x5e7f35,0,5);
       const g=group(h,'',...tip);
       for(let i=0;i<3;i++)leafBlade(g,i*2.399,.053-i*.005,.324,.581+.492*green(),0x86ba3d,.374*cos(3*i))
     }
   }
 }
 // Low broad-leafed cover spills over the lip of the ground, with darker
 // leaves tucked underneath the lime tips. Separate from the higher crowns.
 for(let j=0;j<76;j++){
   const a=(j+.076)*tau/76,[x,z]=shore(a,.966);
   if(z>.91&&abs(x-.097)<.273)continue;
   const y=height(x,z),l=.093+.091*green(),e=.054+.055*green();
   const leafTone=rgb(0x388831,0xa6c334,.377+.264*cos(4*a)+.201*green());
   const wisp=group(land,'',x,y-.018,z);
   const byFalls=z>1.12&&abs(x-.097)<.299;
   if(byFalls){wisp.scale.x=.563;wisp.position.x+=x>.097?.057:-.057}
   rock(wisp,0,-.029,0,l,e,l*.861,(p,q,r)=>{
     const hue=.352+.117*sin(12.3*p+q*6.606)+.307*q+.116*r+.078*cos(q*9-11*r);
     return rgb(0x14472e,leafTone,hue)
   });
   for(let i=0;i<12;i++){
     const d=a+i*2.399,t=green(),dx=l*(i<8?.506:.221),b=i<8?.383:.81;
     const f=group(wisp,'',sin(d)*dx,e*b-.026,cos(d)*dx);
     const c=rgb(leafTone,0xd1d94a,t*.617);
     leafBlade(f,d,l*(.419+.497*green()),.254+.147*green(),-.814+.944*green(),c,sin(i*4.71)*.499)
   }
   if(j%5===1||j%23===3)vine(a+(byFalls?.086:0),.381+.802*green(),j*.939);
 }

 // The back of the island has a little spring and a grove of wind-swept trees.
 for(let i=0;i<11;i++){
   const a=-1.44+2.373*i/10;
   const x=.219+.347*sin(a),z=-.737-.284*cos(a);
   const h=height(x,z);
   boulder(land,x,h+.022,z,.073+.074*rnd(),.086+.148*rnd(),.091,0x9fad8d);
   const fern=group(land,'',x-.067*cos(i),h+.034,z-.073);
   for(let j=0;j<13;j++){
     const angle=j*2.39+i;
     leafBlade(fern,angle,.131+.118*green(),.155,-.41-.77*green(),j%2?0x64a438:0xb4c843)
   }
 }
 // A field of daisies, poppies and cornflowers, only on grassy ground.
 function inPath(x,z){
   if(z>.453&&abs(x-.101)<.479&&z<.853)return true;
   if(z>-.036&&z<.756&&x<-.23&&abs(x+.679-.466*z)<.191)return true;
   if(dist(x+.693,z+.363)<.483)return true;
   if(x>.44&&x<1.302&&z>-.431&&z<.67)return true;
   const [mid,w]=river(z);
   return z>-.946&&abs(x-mid)<w+.041
 }
 function flowers(g,x,y,z,b){
   const count=3+Math.floor(3*rnd());
   for(let i=0;i<count;i++){
     const a=i*2.4+.224*sin(i*4.19),r=i===0?0:.046+.041*rnd();
     const h=.052+.066*rnd();
     const p=group(g,'',x+r*sin(a),y+h,z+r*cos(a));
     stick(p,[-.012,-h-.027,.01],[0,0,0],.003,.002,0x708232,0,4);
     const c=b||pick([0xfff4cf,0xff6245,0xffbe22,0xe73342,0x8496ff,0xff91c3]);
     p.rotation.y=a;
     const head=group(p);
     head.rotation.set(.433+.477*green(),i*2.021,.333*sin(i*3.59));
     flower(head,.029+.009*green(),c,i);
     for(let j=0;j<2;j++){
       const leaf=group(p,'',-.006,-h*(.363+.236*j),.005);
       leafBlade(leaf,j*PI+.362,.031+.013*j,.278,-.51-.341*j,0x92c348,.168*j)
     }

   }
 }
 for(let i=0;i<589;i++){
   const a=i*2.399963,r=.957*sqrt(rnd()),[x,z]=shore(a,r);
   if(inPath(x,z))continue;
   const y=height(x,z);
   const l=.024+.071*rnd();
   for(let j=0;j<4;j++){
     const b=2.39*j+a,d=.273+.636*rnd(),t=.008+.009*rnd();
     patch(land,2,1,(u,v)=>{
       const bend=l*u*u*d,w=(v-.5)*t*(1-.967*u);
       return [x+bend*sin(b)+w*cos(b),y-.011+l*u*(1.12-.341*u),z+bend*cos(b)-w*sin(b),rgb(0x39712a,0xc4d746,u)]
     },0xffffff)
   }
   if(i%13===0)flowers(land,x,y,z,i%2?0xfff7cd:null)
 }
 function tuft(g,x,y,z,r,c){
   const a=green()*tau,small=r<.115;
   const n=small?15:24,h=small?9:15;
   const bud=patch(g,n,h,(u,v)=>{
     const az=tau*u,b=PI*v,l=sin(az)*sin(b),m=-cos(b),s=cos(az)*sin(b);
     const folds=sin(7.329*l+4.16*s+a)*cos(5.841*m+2.413*l+a);
     const lobes=.106*folds+.091*sin(8.12*s+7.1*m+4*l);
     const lump=.882+lobes+.036*cos(19.15*s-13.86*l+4.13*m);
     const lit=.392+.384*m+.118*s+.236*folds+.087*sin(18.814*s-9.14*l+13.2*m);
     const hue=rgb(0x0d482f,c,lit);
     hue.lerp(color(0xc9d147),.233*fade(.389,.951,m+.091*s));
     return [x+r*(lump*l+.12*m),y+r*m*lump*.861,z+r*s*lump,hue]
   },0xffffff);
   smoothJoin(bud,n,h,true,true);
   k.etch(bud,small?2:3,(u,v,x,y)=>{
     const l=tau*u,s=PI*v,p=sin(l)*sin(s),r=cos(l)*sin(s),q=cos(s);
     const dapple=sin(16.2*p+9*q+a)*cos(12.234*r+5*q+a)+.687*cos(18*q+11*r+9*p);
     const bud=.563+.172*dapple;
     return .998+.136*dapple+.124*fade(.646,.819,bud)+.059*sin(38*p+21*r+45*q)
   });
   if(small)for(let j=0;j<10;j++){
     const angle=j*2.399+a,h=1-j*.148;
     const width=.687*r*sqrt(max(0,1-h*h));
     const sp=group(g,'',x+width*sin(angle),y+.608*h*r,z+width*cos(angle));
     leafBlade(sp,angle,.057+.027*green(),.29,-h+.221*green(),rgb(c,0xbfe457,.21*green()),.5*cos(angle))
   }
 }

 // The orchard tree grows out of the spring. Its root flares bridge the
 // stone bank, and the canopy pivots about the fork instead of its centre.
 const orchard=splitSeed(2631);
 const treetop=group(root,'TreeTop',-.041,1.195,-.823);
 Object.assign(treetop.userData,{night:'TreeNight',relight:twilight});
 function bark(r,v,seed){
   const bend=sin(v*8.7+r*tau*2);
   const line=r*13+.461*bend+.196*sin(r*tau*4+v*12.6+seed);
   return .984+.114*cos(line*tau)-.393*vein(line,.119)+.083*sin(67.414*line)
 }
 const trunk=sweep(land,[[-.03,.143,-.821],[-.009,.341,-.804],[.025,.548,-.769],
   [-.06,.748,-.794],[-.063,.902,-.829],[-.041,1.195,-.823]],
   (u,a)=>.087*(1-.557*u+.788*sq(1-fade(.079,.314,u)))*(.972+.153*sin(a*5+u*2)+.041*cos(a*9-7*u)),
   (u,a)=>rgb(0x422019,0xae6032,.479+.209*sin(6*a+2.946*u)+.087*cos(9*a-u*2.71)),0,43,28);
 k.etch(trunk,5,(u,v)=>bark(v,u,41));
 for(let j=0;j<7;j++){
   const a=j*2.3999;
   const x=sin(a),z=cos(a);
   const foot=[.221*x-.027,.207,-.826+.167*z];
   sweep(land,[[-.011,.504,-.802],[.068*x,.385,-.794+.063*z],
     [.163*x-.021,.293,-.817+.14*z],foot],(u,r)=>.052*(1-u*.716)*(.972+.118*cos(4*r+u)),
     (u,v)=>rgb(0x402116,0x9e5d2f,.483+.228*sin(3*v+u)),0,12,8)
 }
 for(let i=0;i<8;i++){
   const a=i*2.4,base=.674+.032*i,r=.182+.063*orchard();
   sweep(land,[[-.039,base,-.814],[r*.52*sin(a)-.061,base+.139,-.821+r*.48*cos(a)],
     [r*sin(a)-.074,base+.265,-.84+r*cos(a)],[(r+.08)*sin(a)-.042,1.219,-.821+(r+.08)*cos(a)]],
     (u,v)=>.038*(1.-.847*u)*(.949+.062*sin(3*v)),(u,v)=>rgb(0x562815,0x986436,.387+.278*sin(4*v)),0,12,8)
 }
 for(let i=0;i<31;i++){
   const a=i*2.4,b=1.-(i+.5)/31*1.61,r=.429*sqrt(1.-b*b);
   const x=r*sin(a)+.052*b,z=.835*r*cos(a),y=.449*b-.099*abs(x);
   if(i<26)stick(treetop,[0,-.15,.014],[x,y,z],.023,.008,wood,0,7);
   const shade=rgb(0x147353,0xc5db47,.38+.282*b+.239*orchard());
   const size=.113+.097*orchard();
   tuft(treetop,x,y,z,size,shade);
   for(let j=0;j<31;j++){
     const d=a+j*2.399,height=.968-1.839*((j+.5)/31);
     const q=size*sqrt(1.-height*height)*.814;
     const h=group(treetop,'',x+q*sin(d),y+size*height*.701,z+q*cos(d));
     const c=rgb(shade,0xcada58,.073+.231*orchard()+.089*height);
     const length=.073+.046*orchard();
     leafBlade(h,d+.731,length,.294,-.61*height+.467*orchard(),c,.821*sin(2*d));
     if(j%2===1)leafBlade(h,d-.633,length*.853,.313,-.47*height+.24,c,-.739)
   }
   if(i>=7&&i%3!==0){
     const p=group(treetop,'',x+sin(a)*size*1.033,y-size*.334,z+cos(a)*size*1.044);
     const r=.028+orchard()*.013;
     stick(p,[0,.031,0],[0,.066,-.002],.003,.002,wood,0,5);
     const fruit=patch(p,12,8,(u,v)=>{
       const a=tau*u,l=PI*v,s=r*sin(l)*(.972+.046*cos(5*a));
       const c=rgb(0xdb2c16,0xffad15,.223+.569*v+.218*cos(2*a+v));
       return [s*sin(a),-cos(l)*r*.935,s*cos(a),c]
     },0xffffff,1);
     smoothJoin(fruit,12,8,true,true);
     leafBlade(group(p,'',0,.039,0),a+.881,.053,.281,-.562,0x89bc38)
   }
 }

 // Smaller pines and fruiting shrubs are kept clear of the rotating mill.
 for(const [x,z,h] of [[-1.282,.371,.492],[-.99,.64,.477],[-1.261,-.352,.39],[1.253,-.443,.527],
   [.877,-.838,.612],[.631,-.971,.446],[-.73,-.921,.581],[-.408,-1.098,.371],[1.264,.328,.292]]){
   const y=height(x,z),phase=green()*tau;
   const tree=group(land,'',x,y,z);
   tree.rotation.z=.056*sin(6*x+11*z);
   cyl(tree,0,h*.477,0,.006,.027,h*1.024,wood,0,9);
   const pineTone=rgb(0x24885d,0x87b949,.13+.538*green());
   for(let i=0;i<7;i++){
     const b=i/6,base=h*(.212+.697*b);
     const n=10-Math.floor(i*.778),a0=phase+2.399963*i;
     for(let j=0;j<n;j++){
       const angle=a0+tau*j/n+.147*green();
       const r=h*(.322-.231*b)*(.859+.272*green());
       const tip=h*(.163+.028*green())*(1.-.31*b);
       const tone=rgb(pineTone,0xb5d957,b*.238+.219*green());
       const branch=group(tree,'',0,base,0);branch.rotation.y=angle;
       patch(branch,8,4,(u,v)=>{
         const t=2*v-1;
         const width=(.347+.172*b)*r*(.21*(1-u)+bell(u,.716))*(.911+.123*cos(u*8*PI));
         const q=.728*bell(u,.778)-.441*sq(u)+.178*u;
         const y=tip*(q+.641*b*u-.424*abs(t)*bell(u));
         const c=rgb(0x0b3a30,tone,.183+.531*u+.327*(1-abs(t)));
         c.multiplyScalar(.918+.093*cos(11*u+3*t)+.096*t+.166*b);
         return [t*width,y,r*u,c]
       },0xffffff)
     }
   }
   const tip=patch(tree,30,9,(u,v)=>{
     const a=tau*u,d=h*(.11*pow(1-v,.98)+.002)*(.8+.201*sin(a*5));
     return [d*sin(a),h*(.908+.212*v+.038*cos(a*5)*(1-v)),d*cos(a),rgb(pineTone,0xd9e864,.41*v)]
   },0xffffff);
   smoothJoin(tip,30,9)
 }

 for(const [x,z] of [[.743,.778],[-.479,.878],[.507,.871],[1.031,.576],[-1.161,.05],[-.7,.792],[-.294,-.831]]){
   const y=height(x,z);
   for(let i=0;i<6;i++){
     const a=i*2.3999,sz=.073+.041*rnd();
     tuft(land,x+.119*sin(a),y+.04+.04*cos(a+1.45),z+.089*cos(a),sz,0x93c93d)
   }
   flowers(land,x,y+.12,z)
 }

 // Pearl and opal across the cloud banks. A single soft union gives a
 // continuous contour instead of a row of intersecting white spheres.
 const mist=group(root,'Mist');
 const clouds=[
   [.491,-.951,1.464,.971],[1.429,-.486,1.771,.862],[3.414,-.71,1.486,.91],[4.597,-.469,1.724,.716]
 ];
 const bank=[
   [0,-.016,0,.308,.111,.146],[-.149,.012,0,.134,.136,.131],
   [.061,.045,-.004,.153,.179,.146],[.192,-.002,.021,.158,.109,.121],
   [-.181,-.012,.041,.146,.079,.141],[-.053,.023,.096,.124,.096,.119]
 ];
 function fog(parent,x,y,z,sz,a,opacity){
   const g=group(parent,'',x,y,z);
   g.scale.set(sz,.839*sz,sz);g.rotation.y=a;
   k.cluster(g,bank,(x,y,z)=>{
     const light=fade(-.121,.174,y-.159*x+.114*z);
     const c=rgb(0x76a1c6,0xf1fbff,.26+.74*light);
     const alpha=.318+.65*fade(-.108,.081,y+.03*sin(17*x));
     return [c,alpha]
   },vapor(g,0xffffff,opacity,false),58,26,.377)
 }
 for(const [a,y,r,l] of clouds)fog(mist,...around(a,r,y),l,a,.842);
 // A short timber landing cantilevered over the right bank. The two
 // diagonal braces meet the rock face, clear of the river and bridge.
 const jetty=group(land,'',.893,.355,1.357);
 jetty.rotation.y=.458;
 for(let i=0;i<10;i++){
   const z=-.416+.065*i;
   const w=.487-.04*fade(.741,1,i/9);
   deck(jetty,0,-.015,z,w,.03,.062,i%3===2?0xa25730:i%3===0?0xbb7138:0xce833d,i*.843);
   for(const side of [-1,1])
     oval(jetty,side*.174,.0001,z+.008*sin(i),.0064,.0026,.0064,0x604139,3,7)
 }
 for(const side of [-1,1]){
   const x=.173*side;
   beam(jetty,x,-.051,-.119,.051,.054,.628,wood,.004);
   beam(jetty,x,-.169,-.339,.056,.32,.051,dark,.006);
   board(jetty,[x,-.294,-.339],[x,-.068,.128],.04,.051,wood);
   for(const z of [-.37,-.087]){
     const b=group(jetty,'',side*.228,-.027,z);
     cyl(b,0,.042,0,.022,.026,.213,wood,0,12,.004);
     cyl(b,0,.14,0,.025,.025,.027,navy,0,12,.003);
     ring(b,0,.134,0,.025,.0036,gold,3,16,5);
     for(let i=0;i<3;i++)ring(b,0,.093+i*.009,0,.023,.0052,0xe7b974,0,15,6)
   }
   sweep(jetty,[[side*.228,.075,-.37],[side*.238,.041,-.217],[side*.228,.075,-.087]],
     .0062,0xd69b56,0,14,6)
 }
 // Red and white life ring on the front beam.
 const buoy=group(jetty,'',0,-.069,.194);
 buoy.rotation.x=PI*.5;
 beam(jetty,0,-.053,.17,.419,.051,.041,wood,.006);
 ring(buoy,0,0,0,.065,.016,0xfff1ce,0,38,11);
 ring(buoy,0,0,0,.087,.0039,0xeab463,0,38,6);
 for(let j=0;j<4;j++){
   const a=j*PI*.5+.786;
   const tape=patch(buoy,7,12,(u,v)=>{
     const t=a+.532*(u-.5),r=.065+.0171*cos(tau*v);
     return [sin(t)*r,.0171*sin(tau*v),cos(t)*r]
   },0xde4832);
   smoothJoin(tape,7,12,false);
   stick(buoy,[.077*sin(a),0,.077*cos(a)],[.088*sin(a),0,.088*cos(a)],.003,.004,cream,0,5)
 }

 // A puffin on the visitor jetty. Pivot the whole bird at the soles
 // so a settled bird stays on the player's fingertip while it breathes.
 const rider=group(root,'Puffin',.893,.355,1.357);
 rider.rotation.y=-.563;
 const jacket=group(rider,'Jacket',0,.142,0);
 const collar=group(jacket,'Crown',0,.146,.042);
 const iris=[],pins=[],palms=[],feet=[];
 const shadowInk=0x101926,milk=0xfff6d7,plume=0xf0efe3;
 const down=(m,d,phase=0)=>{
   k.etch(m,d,(u,v,i,l)=>{
     const p=tau*u,t=PI*v;
     const whorl=4.2*sin(2*p-1.9*t+phase)*sin(t);
     const shaft=sin(57*p+whorl+2.8*sin(9*t+2*p));
     const fine=sin(139*p+3.1*cos(11*t+7*p)+whorl);
     const fluff=sin(i*74.184+l*7.441+phase)*981.7;
     return .989+sin(t)*(.043*shaft+.029*fine+.065*(fluff-Math.floor(fluff)-.5))
   })
 };
 const coat=patch(jacket,54,44,(u,v)=>{
   const a=tau*u,t=PI*v,f=pow(sin(t),.879),q=-cos(t);
   const lateral=sin(a),front=cos(a);
   const r=1+.011*cos(5*a+q)*sin(t)+.007*cos(7*t+2*a)*f;
   const x=f*lateral*(.107-.018*q)*r;
   const z=f*front*(.118-.011*q)*r+.014*q-.039*sq(1-v);
   const y=.124*q+.024*f*front;
   const dark=rgb(shadowInk,0x39536b,.226+.237*q+.139*cos(2*a+.365*q));
   const chin=.11*sq(cos(4*a+3*q))-.137-.151*(1-q*q);
   const edge=front+.28-.39*q+.038*sin(6*a+3*q)-.43*fade(.43,.926,q);
   const c=rgb(dark,plume,fade(chin-.081,chin+.081,edge));
   c.multiplyScalar(.843+.15*q+.108*front+.031*sin(8*t+5*a));
   return [x,y,z,c]
 },0xffffff);
 smoothJoin(coat,54,44,true,true);
 down(coat,3);
 function dome(a,q){
   const p=sqrt(max(0,1-q*q)),f=pow(p,.938);
   const d=1+.077*fade(.74,-.38,q)+.012*cos(4*a+q)*p;
   return [.1012*sin(a)*f*d,.098*q,.1061*cos(a)*f*d+.0054*q]
 }
 const mask=patch(collar,76,56,(u,v)=>{
   const a=tau*u,t=PI*v,f=sin(t),q=-cos(t),side=abs(sin(a)),front=cos(a);
   const [x,y,z]=dome(a,q);
   const hood=rgb(0x101827,0x263e56,.283+.493*q+.153*cos(3*a+4*t));
   const sideburn=.49+.201*side-.149*cos(3*a)+.093*front;
   const line=sideburn-q-.721*fade(.08,-.72,front);
   const face=fade(-.089,.079,line)*fade(-.698,-.273,front)*
     fade(-.853,-.68,q+.16*front-.086*side);
   const c=rgb(0xa4b9c7,0xfff9e5,.632+.242*front+.264*q+.194*side);
   c.lerp(color(0xe48a56),.162*fade(.4,-.394,q)*fade(-.3,.593,front));
   const tone=rgb(hood,c,face);
   tone.multiplyScalar(.947+.073*q+.024*f*sin(5*a+11*t));
   return [x,y,z,tone]
 },0xffffff);
 smoothJoin(mask,76,56,true,true);
 down(mask,3,1.915);
 // Each eye sits on a curved facial disc. A warm orbital rim, a slate
 // triangular marking and a fine black line remain when the eyelid closes.
 for(const side of [-1,1]){
   const q=.089;
   const socket=group(collar,'',...dome(side*.748,q));
   socket.rotation.set(-.092,side*.77,-side*.086,'YXZ');
   const orbit=group(socket,'Eye'+(side<0?'L':'R'),0,0,-.002);
   orbit.scale.set(1,1,.618);
   iris.push(orbit);
   patch(orbit,14,6,(u,v)=>{
     const w=(v*2-1)*(.0136*bell(u,.721)+.0041*(1-u));
     return [side*(-.006+.012*u+w),.01-.041*u,.0037-.005*u*u+.0013*bell(v)]
   },0x405063,0,side>0);
   const brow=group(orbit,'',.001*side,.004,.00191);
   brow.rotation.z=.079*side;
   oval(brow,0,0,0,.0238,.0194,.0065,0x212c3b,0,21);
   oval(brow,0,.0003,.0035,.0207,.0188,.0081,0xe6551d,0,21);
   oval(brow,.0003*side,.0009,.007,.0179,.0175,.0088,0xffb243,1,22);
   oval(brow,-.001*side,.001,.0081,.0172,.0168,.0101,0x0b1924,1,25);
   oval(brow,-.003*side,.0017,.012,.0149,.0146,.0078,0x060c17,1,24);
   oval(brow,-.0061,.0075,.0186,.00445,.00411,.0023,0xffffff,2,12);
   oval(brow,.0036,-.0045,.0193,.00197,.00176,.00092,0x98eaff,2,9);
   const line=[];
   for(let i=-4;i<=4;i++){
     const x=i/4;
     line.push([x*.0184,.0029+.0057*(1-x*x),.0018-.001*x*x])
   }
   sweep(socket,line,u=>.0002+.00264*bell(u),shadowInk,0,17,8);
   const accent=[];
   for(let i=0;i<=5;i++){
     const v=i/5;
     accent.push([side*(.004+.029*v),.0284-.0146*v*v,-.0011-.0041*v*v])
   }
   sweep(socket,accent,u=>.00038+.0029*bell(u),0x354455,0,15,7)
 }

 // A vaulted, side-flattened upper plate. A separate lower mandible
 // opens about the cheek patches, with a narrow dark inner lip.
 const mandible=group(collar,'Bill',0,-.0235,.073);
 const tangerine=0xf75e17;
 function billPoint(a,v,upper){
   const L=upper?.111:.104;
   const l=cos(a);
   const w=(.0571-.0322*v)*bell(pow(v,.648),.387);
   const curve=.0041*sin(PI*v)-.0183*pow(v,4);
   const h=upper?(.076-.037*v)*bell(pow(v,.68),.577):(.036-.013*v)*bell(v,.562);
   const thick=l>0?h*l:.00135*l;
   const y=curve+(upper?1:-1)*(.0014+thick);
   return [sin(a)*w*(1-.563*max(0,l)**1.83),y,L*v]
 }
 for(const upper of [true,false]){
   const p=upper?group(collar,'',0,-.0235,.073):mandible;
   const bill=patch(p,36,52,(u,v)=>{
     const a=tau*u,l=cos(a),[x,y,z]=billPoint(a,v,upper);
     const b=v+.064*l-.033*sin(PI*v);
     const stripes=.462*fade(.029,0,abs(b-.633))+.512*fade(.028,0,abs(b-.758));
     const base=rgb(0x223d56,0x497681,.168+.613*l);
     const c=rgb(upper?0xc63711:0x9f2912,0xff7620,upper?.62+.416*l:.47+.448*l);
     c.lerp(color(0xffb42f),.817*stripes+.231*v);
     c.lerp(color(0xffd353),.979*fade(.544,.429,b));
     c.lerp(base,fade(.438,.376,b));
     c.lerp(color(0xffb632),fade(.23,.184,b));
     c.lerp(color(0x301a20),fade(.047,-.072,l));
     return [x,y,z,c]
   },0xffffff,1,!upper);
   smoothJoin(bill,36,52,true,true);
   for(const side of [-1,1]){
     const lip=[];
     for(let i=0;i<=11;i++){
       const [x,y,z]=billPoint(side*PI*.5,.066+.93*i/11,upper);
       lip.push([x,y,z])
     }
     sweep(p,lip,u=>.00026+.00163*bell(u),0x561f22,0,23,6);
     if(upper){
       const pore=[];
       for(let j=0;j<=6;j++){
         const [x,y,z]=billPoint(side*(.89+.049*j),.259+.0164*j,true);
         pore.push([x+.00071*side,y,z])
       }
       sweep(p,pore,u=>.00024+.00213*bell(u),0x162e3f,0,14,8);
       oval(p,.0481*side,-.003,.0098,.0138,.0117,.0128,0xe65c0f,0,16);
       oval(p,.0497*side,-.001,.011,.0127,.0103,.0126,0xffb420,0,16)
     }
   }
 }
 // Short graduated tail feathers, with a pale ridge and darker tips.
 // A short neck bridges the shifting skull and shoulder line when the
 // bird extends its bill. The pale throat turns dark towards the nape.
 const throat=patch(jacket,32,23,(u,v)=>{
   const a=u*tau,t=PI*v,w=sin(t),q=cos(a);
   const color=rgb(0x192536,0xe4e4db,fade(-.548,-.169,q));
   color.multiplyScalar(.827+.116*q-.127*cos(t));
   return [.0817*w*sin(a),.087-.072*cos(t),.024+.0818*w*q,color]
 },0xffffff);
 smoothJoin(throat,32,23,true,true);
 down(throat,2);
 // A small folded neckerchief and a brass compass pin, set just above
 // the breast. The narrow pale stripe follows the curl in the hem.
 const sailor=group(jacket,'Sailor');
 const scarf=patch(sailor,68,31,(u,v,i,j)=>{
   const a=tau*u,q=cos(a),p=sin(a);
   const t=clamp((j-5)/22);
   const rim=j<5?(5-j)/5:j>27?(j-27)/4:0;
   const back=j<5?1:-1;
   const drop=.036*pow(max(0,q),3.1)*t;
   const y=.078-.038*t+.0042*sin(a-.601)-drop+back*.0054*sin(PI*rim);
   const fold=(.0031*sin(3.98*PI*t+.73*sin(3*a))+.0021*cos(4*a-4.914*t))*bell(t);
   const start=.109-.004*cos(3*a),end=.107-.0061*sq(q)+.006*sin(3*a);
   const r=start*(1-t)+end*t+.0051*bell(t,.46)+fold-.046*rim*rim;
   const z=.017-.014*t+r*q+.0081*t*sq(max(0,q));
   const c=rgb(0x941c22,0xed4926,.484+.18*q+fold*54+.06*sin(4*a));
   c.lerp(color(milk),.906*fade(.082,.019,abs(t-.792)));
   c.lerp(color(0x842525),.756*fade(.878,1,t));
   c.multiplyScalar(1-.277*rim);
   return [p*r,y,z,c]
 },0xffffff,0,true);

 smoothJoin(scarf,68,31);
 k.etch(scarf,3,(u,v,i,j)=>.994+.063*cos(471*u)*cos(317*v)+.036*cos(121*v+4*u));
 const pin=group(sailor,'',0,.029,.1323);
 cyl(pin,0,0,-.007,.0136,.017,.012,0xb65022,0,22).rotation.x=PI*.5;
 pin.rotation.x=-.132;
 cyl(pin,0,0,0,.0213,.0202,.007,0xf9ae38,3,25,.002).rotation.x=PI*.5;
 cyl(pin,0,0,.004,.0168,.0162,.004,0x135357,1,23,.001).rotation.x=PI*.5;
 for(let i=0;i<4;i++){
   const a=tau*i/4;
   oval(pin,.0056*sin(a),.0056*cos(a),.0065,.0031,.0091,.0027,0xffde79,3,9).rotation.z=-a
 }
 oval(pin,0,0,.008,.0049,.0046,.0025,milk,1,12);
 oval(mandible,0,-.0017,.038,.0337,.0031,.041,0x61242a,0,22);
 oval(mandible,0,.0006,.047,.0181,.0044,.028,0xe25b4c,0,19);
 const rudder=group(jacket,'Fan',0,-.061,-.071);
 for(let i=-3;i<=3;i++){
   const p=group(rudder,'',.0055*i,0,0);
   p.rotation.set(.119-.018*abs(i),-.091*i,-i*.124,'YXZ');
   patch(p,15,8,(u,v)=>{
     const c=rgb(shadowInk,0x45627a,.226+.393*bell(v)+.104*cos(u*4));
     c.lerp(color(0xbcd4da),.297*fade(.88,1,u));
     return [.0218*(2*v-1)*bell(u,.426),.0061*bell(v)+.0179*sq(u)-.0019*abs(i),
       -u*(.139-.0067*abs(i)),c]
   },0xffffff,0,true)
 }

 for(const side of [-1,1]){
   const id=side<0?'L':'R';
   const shoulder=group(jacket,'Pinion'+id,.072*side,.046,.019);
   const wrist=group(shoulder,'Wrist'+id,side*.014,-.122,-.039);
   shoulder.rotation.set(.573,.245*side,side*.018,'YXZ');
   wrist.rotation.z=-.087*side;
   pins.push(shoulder);palms.push(wrist);
   const cover=patch(shoulder,22,23,(u,v)=>{
     const a=tau*u,f=bell(v,.661);
     const shade=rgb(0x13263a,0x486179,.396+.207*cos(6*a+v)+.214*(1-v));
     shade.lerp(color(0x7f9aaf),.287*fade(.4,1,cos(a))*(1-v));
     return [side*(.017*bell(v,.83)+.014*v+.0198*f*sin(a)),.023-.164*v,
       f*.059*cos(a)-.047*v*v,shade]
   },0xffffff,0,side>0);
   smoothJoin(cover,22,23,true,true);
   down(cover,3,1.42);
   // Overlapping shingled coverts on the arm and distinct, tapered
   // primaries that flex independently of the shoulder on the downstroke.
   for(let j=0;j<3;j++){
     const outer=j===2,parent=outer?wrist:shoulder;
     const n=outer?9:8;
     for(let i=0;i<n;i++){
       const b=i/(n-1),z0=.043-.09*b;
       const y0=outer?.015+.031*b:.006-.041*j-.016*sq(2*b-1);
       const len=outer?.144-.054*b:.075+.032*b;
       const reach=outer?.057+.024*b:.056;
       const feather=patch(parent,14,6,(u,v)=>{
         const a=2*v-1;
         const w=(outer?.014:.016)*bell(u,.417);
         const x=outer?.013*bell(u,.89)+.006*b:.031+.0147*bell(b,.78)+.0049*j-.009*sq(u);
         const ridge=.0031*bell(v)+.0067*bell(u);
         const c=rgb(outer?0x101622:0x192535,0x4e6681,.227+.097*bell(v)+.277*bell(u)+.093*b);
         c.lerp(color(0x182a40),.892*fade(.614,.917,u));
         c.lerp(color(0x9bb6c9),(outer?.473:.247)*fade(.827,.969,u));
         return [side*(x+ridge),y0-len*u-w*a*.29,z0-reach*u+w*a,c]
       },0xffffff,0,side>0);
       k.etch(feather,3,(u,v)=>.941+.153*bell(v)+.053*sin(82*u+13*abs(v-.5)))
     }
   }
   // The ankle folds independently so the orange webbing stays planted
   // during a lean and tucks towards the tail during a hop.
   const leg=group(rider,'Socks'+id,.044*side,.075,-.008);
   feet.push(leg);
   stick(leg,[0,.008,.006],[.003*side,-.045,-.019],.012,.008,0xe56117,0,11);
   stick(leg,[.003*side,-.044,-.019],[.003*side,-.064,.006],.008,.009,0xe45713,0,11);
   oval(leg,.003*side,-.045,-.019,.0086,.0094,.0091,0xc74810,0,11);
   const ankle=group(leg,'',.003*side,-.065,.004);
   ankle.rotation.y=.168*side;
   oval(ankle,0,0,.005,.018,.0094,.0298,tangerine,0,15);
   for(let j=-1;j<=1;j++){
     const toe=group(ankle,'',0,-.003,.01);
     toe.rotation.y=.552*j;
     const L=.067-.009*abs(j);
     sweep(toe,[[0,0,0],[0,.0024,L*.468],[0,-.001,L]],u=>.0069-.0037*u,0xff9225,0,12,7);
     oval(toe,0,-.0023,L,.0031,.0027,.0067,0x794034,0,9);
     if(j<1)patch(toe,10,9,(u,v)=>{
       const a=v*.552,l=(L-.012*bell(v))*u;
       return [sin(a)*l,.0032*sin(u*PI)-.0041*bell(v)-.0006,cos(a)*l,rgb(0xcf4010,0xff8019,u)]
     },0xffffff)
   }
 }

 // Swirling birds turn tangentially to their orbit. A primary feather tip
 // can never reach the rim of the windmill, even at maximum extension.
 const birds=group(root,'Gulls'),flock=[];
 for(let j=0;j<3;j++){
   const a=-.331+j*.354;
   const p=group(birds,'Gull'+j,...around(a,1.839,1.628+.119*sin(j*3.891)));
   p.rotation.y=a+PI*.5;
   p.scale.setScalar(j===1?1.09:.893);
   const pearl=0xfff8e7;
   const breast=patch(p,24,23,(u,v)=>{
     const az=tau*u,l=cos(az),f=bell(v,.65)*(.735+.363*v);
     const x=.031*f*sin(az),y=.029*f*l+.018*sq(v)-.006*bell(v);
     const shade=rgb(0xcad6e1,0xfffcf0,.584+.364*v+.163*l);
     shade.lerp(color(0x879eb1),.759*fade(.102,.756,l)*fade(.834,.49,v));
     return [x,y,.167*v-.089,shade]
   },0xffffff,0,true);
   smoothJoin(breast,24,23,true,true);
   const head=group(p,'Gaze'+j,0,.018,.063);
   oval(head,0,.001,.008,.0229,.0236,.027,pearl,0,20);
   for(const side of [-1,1]){
     oval(head,side*.0204,.007,.0163,.0036,.0036,.0037,0xe69a2f,0,9);
     oval(head,side*.0213,.0073,.0166,.00336,.00332,.00336,0x192430,0,10);
     oval(head,side*.0238,.00844,.0177,.00085,.00083,.00087,0xffffff,2,7)
   }
   for(const sign of [-1,1]){
     const bill=patch(head,11,9,(u,v)=>{
       const l=tau*u,t=bell(pow(v,.616),.451);
       const c=rgb(sign===1?0xe18311:0xb54c0c,0xffd345,.227+.537*cos(l)*sign+.266*v);
       if(sign===-1)c.lerp(color(0xb6240b),.87*fade(.342,.107,abs(v-.727)));
       return [.0092*t*sin(l),-.0044+sign*.0031+t*.0032*cos(l)-.0061*pow(v,4),.025+.034*v,c]
     },0xffffff,1,true);
     smoothJoin(bill,11,9,true,true)
   }
   // The tail opens in a shallow fan, with overlapping coverts.
   for(let i=-3;i<=3;i++){
     const root=group(p,'',.002*i,.002,-.043);
     root.rotation.set(.112,-i*.114,.064*i,'YXZ');
     patch(root,9,3,(u,v)=>{
       const c=rgb(0x9fb5c7,0xfffdf0,.693-.214*cos(v*tau)+.118*u);
       return [.009*bell(u,.42)*(v*2-1),.0028*bell(v)-.003*sq(u),-u*(.084-.0017*abs(i)),c]
     },0xffffff,0,true)
   }
   const wings=[],tips=[];
   for(const side of [-1,1]){
     const wing=group(p,(side<0?'Port':'Starboard')+j,.013*side,.008,.015);
     const tip=group(wing,(side<0?'PortTip':'StarTip')+j,.102*side,.029,.008);
     wings.push(wing);tips.push(tip);
     const joints=[wing,tip];
     for(let joint=0;joint<2;joint++){
       const node=joints[joint];
       patch(node,16,12,(u,v)=>{
         const w=joint?.027*(1-u)**.61:.026+.009*bell(u);
         const y=joint?-.013*u-.012*u*u:.029*u+.009*bell(u);
         const z=joint?-.036*u-.014*sq(u):.008*u+.007*bell(u);
         const shade=rgb(0x6d849d,0xfcf9ee,.536*v+.24*bell(u)+.227);
         if(joint)shade.lerp(color(0x213343),.819*fade(.36,.982,u+.058*cos(13*v)));
         return [side*(.102*u-(joint?.0043*sq(1-u):-.0031*sq(u))),y+.009*bell(v)-(joint?.0008*(1-u):0),z+(2*v-1)*w,shade]
       },0xffffff,0,side>0);
       for(let f=0;f<9;f++){
         const start=f/9,x=start*.098;
         const z=joint?-.036*start-.014*sq(start):.008*start+.007*bell(start);
         const y=joint?-.013*start-.012*sq(start):.029*start+.009*bell(start);
         const reach=joint?.028+.013*start:.054+.004*sin(f*.568);
         const extend=joint?.014+.004*cos(f):-.003+.018*start;
         patch(node,9,4,(u,v)=>{
           const t=v*2-1,w=.0099*bell(u,.435);
           const py=.0031*bell(v)-.003+.005*bell(u)-u*u*.008;
           const tint=rgb(0x89a7bd,0xfaf9ed,.329+.33*bell(v)+.32*u);
           if(joint){
             tint.lerp(color(0x172b3d),.913*fade(.066,.678,start+.361*u));
             tint.lerp(color(0xf0f5f7),.822*fade(.879,1,u))
           }
           return [side*(x+extend*u+t*w),y+py,z-reach*u+(joint?.002*abs(t):0),tint]
         },0xffffff,0,side>0)
       }
     }
   }
   flock.push({p,head,wings,tips,a})
 }

 // At night the moon hangs behind the roof. Soft layered glows around
 // the bridge lights, the moon and the fireflies are true transparent shells.
 const lunar=group(lanterns,'',.653,1.996,-.597);
 const moon=patch(lunar,54,29,(u,v)=>{
   const a=u*tau,b=v*PI,x=sin(a)*sin(b),y=-cos(b),z=cos(a)*sin(b);
   const spot=sin(8*x+.31)*cos(y*10.3)+.634*cos(7*z-.44)*sin(14*y+3*x);
   const c=rgb(0xffbc58,0xfff5bd,.868+.138*y-.256*fade(.436,1.21,spot));
   return [x*.196,y*.196,z*.196,c]
 },0xffffff,2);
 smoothJoin(moon,54,29,true,true);
 k.aura(lunar,0,0,0,.421,0xffcc6d,.434,.475,17,22);
 for(const [x,y,z] of [[-.311,.561,.822],[.517,.559,.528],[-.502,.572,-.077],[.773,.726,.315],
   [.884,.636,.451],[1.223,.734,.16],[-.623,1.07,-.019]]){
   k.aura(lanterns,x,y,z,.264,0xff9731,.293,.113,8,11)
 }
 const fireflies=[];
 for(let j=0;j<12;j++){
   const p=group(lanterns,'Firefly'+j);
   oval(p,0,0,0,.014,.014,.014,j%3?0xffed71:0xcafa88,2,8);
   k.aura(p,0,0,0,.082,0xffdc4e,.396,.147,5,8);
   fireflies.push(p)
 }
 for(let i=0;i<12;i++){
   const a=i*2.4;
   if(i===3||i===8||i===11)continue;
   const p=group(lanterns,'',1.374*sin(a),1.793+.329*sin(4.263*i),1.196*cos(a));
   const r=.021+.028*rnd();
   for(let j=0;j<3;j++){
     const b=oval(p,0,0,0,.007,j===0?r*1.32:r*.807,.007,0xffe2a5,2,9);
     if(j===1)b.rotation.z=PI*.5;
     if(j===2)b.rotation.x=PI*.5
   }
 }

 // Fixed swept envelopes keep birds, sails, mist and the impact plume
 // inside the frame. Fit both signs of the vertical frustum at the current
 // pitch and translate along camera up; the view never pumps with the clock.
 const bounds=[[1.91,-1.4],[1.29,-1.431],[1.93,-.96],[1.92,.26],[1.48,1.91],
   [1.1,2.327],[.947,2.41],[2.125,1.815],[2.04,1.943],[1.88,2.026]];
 function frame(){
   const pitch=.211+view.pitch,yaw=.269+view.yaw,cs=cos(pitch),sn=sin(pitch);
   const q=1/(Math.tan(PI*.1)*.957),horizontal=sqrt(cs*cs+sq(q/view.aspect));
   let top=0,bottom=0,span=0;
   for(const [r,h] of bounds){
     const y=h-.4;
     top=max(top,(sn+cs*q)*y+r*abs(cs-sn*q));
     bottom=max(bottom,(sn-cs*q)*y+r*abs(cs+sn*q));
     span=max(span,sn*y+r*horizontal)
   }
   const offset=(top-bottom)*.5/q;
   const target=[-offset*sin(yaw)*sn,.4+offset*cs,-offset*cos(yaw)*sn];
   orbit(target,max(span,(top+bottom)*.5),yaw,pitch,36)
 }
 const changeLight=k.previewLight([land,mill,treetop]);
 return {
   waterfall:{forks,bows},
   puffin:{rider,jacket,collar,mandible,pins,palms,feet,iris,rudder},
   fps:24,tap(){s.night=!s.night},
   draw(t){
     const night=!!s.night;
     changeLight(night);
     const beat=t*3.92;
     jacket.position.y=.142+.0024*sin(beat);
     jacket.rotation.x=.028*cos(beat*.527);
     const nod=.055*cos(t*2.18)-.021;
     collar.position.set(0,.146+.051*max(0,nod),.042+.026*max(0,nod));
     collar.rotation.set(nod,.247*sin(t*1.764),.059*sin(t*2.416),'YXZ');
     const blink=.092+.908*fade(.032,.132,abs((t+.29)%4.112-.181));
     for(let i=0;i<2;i++){
       const side=2*i-1;
       pins[i].rotation.set(.573,.245*side,side*(.021+.017*cos(beat)),'YXZ');
       iris[i].scale.y=blink
     }
     rudder.rotation.x=.084*sin(t*2.69);
     mill.rotation.z=-t*.856;
     treetop.rotation.z=.042*sin(2.43*t);
     flag.rotation.y=.283*sin(4.736*t);flag.rotation.z=.077*cos(4.26*t);
     smokePuffs.forEach((p,i)=>{
       const u=(t*.384+i/9)%1,phase=3.23*t-6.179*u;
       p.position.copy(chimneyTop).add(vec(.327*u*u+.051*u*sin(phase),.56*u,.123*u+.044*u*cos(phase)));
       const w=.012+bell(u)*(.473+1.388*u)*(night?.834:1);
       p.scale.set(w*(.769+.611*u),w*(1.326-.359*u),w);
       p.rotation.z=-.076-1.293*u+.264*sin(phase)
     });

     lanterns.visible=night;flag.visible=!night;
     scene.background.set(night?0x122441:0x6394a4);
     mist.rotation.y=.056*t;
     birds.rotation.y=.279*t;
     for(const [i,{p,wings,tips,head,a}] of flock.entries()){
       const q=t*(9.41-.286*i)+i*2.236,phase=.867*t+i*2.063;
       const pulse=fade(-.178,.48,sin(phase));
       const lift=.156+.481*pulse*sin(q)+.052*cos(phase*2.);
       const flex=-.179+pulse*(.459*sin(q-.916)-.381*sin(q));
       p.position.y=1.628+.119*sin(i*3.891)+.064*sin(t*1.516+i)+.016*pulse*cos(q);
       p.rotation.set(-.032+.058*sin(phase+.31),a+PI*.5,.083+.114*sin(t*1.395+i),'YXZ');
       head.rotation.y=.216*sin(t*2.061+i);head.rotation.x=.179+.166*cos(phase);
       for(const [j,side] of [-1,1].entries()){
         wings[j].rotation.z=side*lift;
         tips[j].rotation.z=side*flex
       }
     }

     for(const [i,p] of fireflies.entries()){
       const a=i*2.399+t*.136;
       p.position.set(1.338*sin(a)+.122*sin(i+t),.534+.183*sin(i*2.222+t*1.64),1.037*cos(a));
       p.scale.setScalar(.132+.896*sq(.5+.5*cos(2.493*t+3.187*i)))
     }
     spray.forEach((p,i)=>{
       const u=(t*(.675+i%4*.061)+i*.371)%1,side=sin(2.381*i);
       const x=pourX+side*(.181-.035*sin(PI*u)+.029*u*u)+.019*u;
       const y=.216-.095*u-1.236*u*u;
       const z=1.269+.386*u+.023*sin(3*i)+.025*bell(u);
       p.position.set(x,y,z);p.rotation.x=-Math.atan2(.386,.095+2.472*u);
       const k=.022+bell(u)*(.689+.139*(i%4));
       p.scale.set(k,k*(.592+.978*u),k)
     });
     splash.forEach((p,i)=>{
       const u=(t*(1.14+i%3*.094)+i*.3746)%1,side=i%2?1:-1;
       p.position.set(foamX+side*(.118+.233*u),foamY+.119+(.532+.134*cos(i*5.93))*u-.88*u*u,
         foamZ+.149*sin(i*2.395)+.105*u);
       p.scale.setScalar(.023+bell(u)*(.644+.237*(i%3)))
     });

     frame()
   }
 }
};
