// A hand-plaited money tree for the panel, and a windswept flowering
// bonsai in the volumetric window. Both grow from the same moss garden.
scenes[109]=scenes[113]=function(k){
 const {T,root,scene,volume,state:s,view,rnd,PI,tau,cos,sin,abs,max,min,clamp,pow,sqrt,vec,color,rgb,
   group,material,mesh,oval,box,cyl,turn,sweep,ring,stick,arc,patch,smoothJoin,rock,lights,dir,backdrop,shade,orbit}=k;
 const pot=s.pot||0,season=s.season||0;
 const jade=[0x067263,0xf7e5c5,0xb02425,0x143e76][pot],gold=0xe8ac46,silk=0xc51622;
 const fade=(a,b,x)=>{const t=clamp((x-a)/(b-a));return t*t*(3-2*t)};
 const y0=volume?.474:.852,rim=volume?1.296:.765;
 const drift=[],wings=[],winter=volume&&season===3;
 let bird,head,tail;
 const garden=group(root,'Garden'),base=group(garden,'Planter'),foliage=[],coins=[],drops=[],shoots=[],stemsOfBuds=[];
 const u={uT:{value:0},aspect:{value:2}};
 const point=(a,r,y)=>[r*sin(a),y,r*cos(a)];
 const dip=(v,p=.7)=>pow(max(0,sin(PI*clamp(v))),p);
 lights(volume?.932:.821,0xfff9e9,0xae8c95);
 dir(0xffe299,1.39,-3,2,-2);
 scene.background=color(volume?0xc6cebf:0xffedc8);
 if(!volume){
   backdrop(`
     void main(){
       vec2 p=(vUv-.5)*vec2(aspect,1.);
       float t=uT*.083;
       vec3 wall=mix(vec3(1.,.903,.692),vec3(.263,.616,.648),smoothstep(-.22,.59,p.y));
       float star=length(p+vec2(min(.616,aspect*.348),-.214));
       wall+=vec3(.471,.214,.091)*exp(-3.74*star);
       wall=mix(wall,vec3(1.,.987,.817),1.-smoothstep(.074,.079,star));
       for(int i=0;i<5;i++){
         float j=float(i),x=p.x*1.7+2.123*j;
         float h=.036-.066*j+.105*sin(4.7*x+j)+.067*cos(x*7.66+j*3.)+.018*sin(x*19.+j)+.009*cos(39.*x);
         vec3 ink=mix(vec3(.226,.486,.494),vec3(.743,.738,.589),.79-.142*j);
         wall=mix(wall,ink,(.629+.066*j)*(1.-smoothstep(h-.018,h+.014,p.y)));
         wall+=vec3(.084,.068,.037)*exp(-12.7*abs(h-p.y))*(1.-sin(6.*x+t)*.5);
       }
       gl_FragColor=vec4(wall*(1.-.16*smoothstep(.56,1.16,length(p))),1.);
     }
   `,u);
   const table=group(root,'Stand');
   // Carved rosewood saucer, bronze wire and dark polished elm boards.
   turn(table,0,0,0,[[0,-.15],[1.114,-.15],[1.176,-.118],[1.17,-.064],[1.23,-.059],[1.304,-.03],
     [1.309,.012],[1.293,.037],[1.261,.041],[1.236,.031],[1.208,.018],[0,.017]],0x6d3924,1,112);
   for(const [r,h] of [[1.274,-.032],[1.286,.036],[1.109,.019],[.935,.018]])
     ring(table,0,h,0,r,.008,0xd79544,3,102,5);
   cyl(table,0,.018,0,1.099,1.091,.009,0x914d29,9,87);
   box(table,0,-.318,0,21,.23,11,0x3b1713);
   for(let i=-5;i<6;i++){
     box(table,0,-.193,.893*i,21,.085,.89,i%2?0x99572f:0x91532b,9,.013)
   }
   const frame=group(root,'Screen');
   frame.userData.skipShadow=true;
   for(const side of [-1,1]){
     const p=group(frame,'',0,0,-3.37);
     const poles=[4.091,4.222,4.573,4.924,5.28,5.369,5.782,6.214,6.652,6.86];
     for(const [i,l] of poles.entries()){
       box(p,side*l,2.77,0,i===0||i===5?.139:.053,7.11,.141,i%5?0x673624:0x472222,9,.01)
     }
     for(let i=0;i<6;i++){
       const y=.213+.914*i;
       for(let j=0;j<3;j++){
         const g=group(p,'',side*(4.753+1.124*j),y+.18,-.025);
         box(g,0,0,0,1.164,.063,.156,0x723924,9,.008);
         for(const d of [-1,1]){
           box(g,.175*d,.525,0,.454,.036,.095,0x7c452b,9,.004).rotation.z=d*.7854;
           box(g,.175*d,.218,0,.454,.036,.095,0x7c452b,9,.004).rotation.z=-d*.7854
         }
       }
     }
     // Incense-stone piles on either side of the sill.
     if(side===1)for(let i=0;i<5;i++){
       const o=rock(table,3.18-.029*i,-.051+i*.169,.262,.506-i*.073,.129-i*.007,.341-i*.023,
         (x,y,z,f)=>rgb(0x53433d,0xefd7a4,.214+.063*sin(8*x+3*z)+.317*(i%2)+.16*y),1);
       o.rotation.y=i*.997
     }
   }
   k.shade(root,0,.027,.01,2.69,2.37,.52);
   k.shade(root,0,-.142,.12,5.1,3.62,.42)
 }
 // Curved porcelain with a dark foot and a pool of glaze along the lip.
 const clay=volume?[0x224453,0x424056,0x2b5961,0x23365e][season]:jade;
 function ceramic(profile){
   const n=104;
   const bowl=patch(base,n,profile.length-1,(u,v,i,j)=>{
     const [r,y,tone]=profile[j],a=tau*u;
     const t=.047*cos(24*a+.36*sin(4*a))+.021*sin(9*a+1.46*y);
     const c=color(clay).clone().multiplyScalar(tone+t);
     if(j>profile.length-5)c.lerp(color(0xe1d6b8),.102);
     return [...point(a,r,y),c]
   },0xffffff,1);
   smoothJoin(bowl,n,profile.length-1)
 }
 if(volume){
   ceramic([[0,.109,.5],[1.036,.109,.45],[1.083,.114,.54],[1.12,.129,.578],[1.135,.16,.81],[1.135,.187,.76],
     [1.17,.203,.81],[1.223,.235,.886],[1.278,.284,.916],[1.331,.348,.939],[1.363,.418,1.11],
     [1.368,.456,1.24],[1.392,.471,1.1],[1.401,.498,1.1],[1.389,.519,1.25],[1.363,.528,1.21],
     [1.324,.529,1.04],[1.296,.517,.77],[1.284,.497,.616],[1.257,.366,.49]]);
   for(const [y,r,w] of [[.171,1.131,.012],[.214,1.188,.011],[.433,1.367,.009],[.462,1.384,.008],[.505,1.398,.015]])
      ring(base,0,y,0,r,w,gold,3,91);
   for(let i=0;i<4;i++){
     const a=tau*i/4+.717;
     const foot=group(base,'',...point(a,.881,0));
     turn(foot,0,0,0,[[0,0],[.143,0],[.178,.011],[.178,.044],[.141,.081],[.197,.119],[0,.156]],clay,1,26);
     ring(foot,0,.033,0,.176,.009,gold,3,22);
     const medallion=group(base);medallion.rotation.y=i*PI*.5;
     const med=group(medallion,'',0,.325,1.315);med.rotation.x=.703;
     ring(med,0,0,.004,.089,.009,gold,3,28).rotation.x=0;
     oval(med,0,0,0,.081,.081,.019,0x593120,1,16);
     for(let p=0;p<5;p++){
       const a=tau*p/5;
       oval(med,.033*sin(a),.033*cos(a),.013,.017,.033,.011,0xd69640,3,10).rotation.z=-a
     }
   }
 }else{
   ceramic([[0,.038,.412],[.488,.038,.51],[.592,.041,.731],[.622,.058,.796],[.629,.096,.971],
     [.614,.137,.823],[.657,.157,.701],[.718,.184,.754],[.773,.224,.811],[.826,.298,.931],
     [.857,.39,1.018],[.87,.482,1.091],[.858,.567,1.085],[.832,.669,.939],[.803,.732,.832],
     [.802,.768,.98],[.904,.826,1.032],[.927,.868,1.22],[.931,.904,1.16],[.928,.921,.965],
     [.91,.95,1.098],[.891,.96,1.329],[.84,.961,1.264],[.801,.952,1.203],[.785,.931,.994],
     [.781,.895,.754],[.776,.836,.591],[.739,.712,.506]]);
   for(const [y,r,w] of [[.075,.626,.013],[.128,.62,.012],[.204,.751,.023],[.263,.803,.009],[.681,.827,.008],
     [.764,.813,.018],[.815,.887,.016],[.914,.929,.012],[.95,.91,.014],[.955,.81,.012]]){
     ring(base,0,y,0,r,w,gold,3,91)
   }
   // Embossed gold lotus flowers follow the pot profile, even at the seams.
   const line=(x,y,d=0)=>point(x,.87-1.064*(y-.48)**2+d,y);
   for(let j=0;j<8;j++){
     const a=j*PI/4;
     for(let i=-2;i<=2;i++){
       const tilt=i*.54,l=i===0?.282:abs(i)===1?.269:.222;
       patch(base,14,6,(u,v)=>{
         const w=.055*dip(u,.756),b=tilt+.21*sin(PI*u)*i;
         const off=w*(2*v-1),x=l*u*sin(tilt)+off*cos(b);
         const y=.331+l*u*cos(tilt)-off*sin(b);
         const edge=abs(2*v-1);
         const c=rgb(i===0?0xe99727:0xb9651d,0xffeda4,.144+.746*u-.211*edge);
         return [...line(a+x/.865,y,.004+.023*dip(u)*(1-edge*edge)),c]
       },0xffffff,3)
     }
     const vine=[];
     for(let i=-8;i<=8;i++)vine.push(line(a+i*.043,.322+.012*cos(.417*i)+.058*(i/8)**4,.013));
     sweep(base,vine,u=>.008+.004*dip(u),gold,3,24,6);
     const b=group(base);b.rotation.y=a+PI/8;
     oval(b,0,.461,.87,.027,.052,.014,0xffce68,3,11);
     oval(b,0,.576,.866,.014,.016,.013,0xffdd8a,3,10)
   }
 }
 // Moss, river stones and miniature ferns. The same displacement field
 // seats every root, rock and shoot at the local height of the soil.
 function ground(x,z){
   const r=sqrt(x*x+z*z)/rim;
   const hill=volume?.111*pow(.5+.5*sin(4.7*x-1.39*z),1.77)*(.75+.25*cos(6.2*z)):.047;
   return y0+(1-fade(.58,1,r))*(hill+.03+.021*sin(11.9*x+1.6*z)+.014*cos(15.76*z-7.4*x))-.024*fade(.921,1.04,r)
 }
 const top=patch(base,96,32,(u,v)=>{
   const a=tau*u,r=rim*v*1.039,x=r*sin(a),z=r*cos(a);
   const y=ground(x,z),q=sin(7.3*x+1.43*cos(9.*z))*.42+.281*cos(4.*x-7.4*z)+.298*rnd();
   const moss=rgb(0x254924,0x9eac43,.33+1.8*(y-y0)+.373*q);
   const c=rgb(0x3b211a,moss,(1-fade(.897,1.02,v))*fade(-.61,.003,q));
   c.multiplyScalar(.729+.53*rnd());
   if(winter){
     const cover=fade(-.79,-.02,q+.14)*(1-.43*fade(.82,1,v));
     c.lerp(rgb(0xa7c7df,0xf8faff,.584+.22*q),cover);
     return [x,y+cover*(.037+.008*q),z,c]
   }
   return [x,y+.006*rnd(),z,c]
 },0xffffff,0,true);
 smoothJoin(top,96,32);
 cyl(base,0,y0-.066,0,rim*1.014,rim*.86,.071,0x372318,0,48);
 function pebble(x,z,r,b=1,t=.5){
   const brown=rnd()<.497,q=rnd()*tau;
   const c=brown?0x533128:0x34343a;
   return rock(base,x,ground(x,z)+.09*r,z,r,r*b,r*.777,(p,y,z,f)=>{
     const vein=.5+.5*sin(14*y+5.6*p+1.67*cos(q+z*4.2)+q);
     const salt=pow(vein,9.)*.16;
     const bright=.176+.154*sin(q+y*6.2)+salt+.251*t+.151*y;
     const stone=rgb(c,brown?0xb99265:0xaca690,bright);
     return winter?stone.lerp(rgb(0x9ab9d9,0xe4f3ff,y),fade(.53,.68,y+.044*cos(q+5*z))):stone
   },b>1.23?1:0)
 }
 for(let i=0;i<(volume?53:37);i++){
   const a=i*2.39+.191*rnd(),r=rim*(.521+.382*rnd());
   const x=r*sin(a),z=r*cos(a),l=.024+rnd()**2*(volume?.096:.047);
   if(i%3===1)pebble(x,z,l,.422+.432*rnd(),rnd());
   else rock(base,x,ground(x,z)+l*.117,z,l*1.33,l*.51,l,(x,y,z,f)=>{
     const v=.47+.273*y+.19*sin(7.*x+3.1*y)+.126*sin(4.16*z);
     const grass=rgb(0x1c461c,0xacca4f,v);
     return winter?grass.lerp(rgb(0xb6d7ee,0xfffefa,.274+.754*y),fade(-.36,.322,y)):grass
   })
 }
 for(let i=0;i<(winter?21:volume?95:58);i++){
   const a=i*2.399,r=rim*(.53+.387*rnd());
   const x=r*sin(a),z=r*cos(a),h=ground(x,z)-.003;
   const l=(volume?.049:.033)+.067*rnd();
   for(let j=0;j<5;j++){
     const b=j*2.513+a,rise=.348+.9*rnd(),w=.007+.013*rnd();
     patch(base,4,2,(u,v)=>{
       const d=l*u*.668,off=w*dip(u)*(2*v-1);
       return [x+d*sin(b)+off*cos(b),h+u*l*(1.32-.467*u)*rise-.273*abs(off),z+d*cos(b)-off*sin(b),rgb(0x325420,0xdae268,u*.815)]
     },0xffffff)
   }
 }
 if(volume){
   for(const [x,z,r,h] of [[-.9,.319,.247,1.252],[-.704,.247,.162,2.47],[-.743,.562,.144,1.044],
     [-1.067,.09,.129,1.26],[.86,-.43,.179,1.332],[.619,-.609,.164,1.804],[.84,.247,.144,.527]])pebble(x,z,r,h);
   // Small white wildflowers growing against the stones.
   if(!winter)for(const [x,z] of [[-.639,.781],[-.567,.762],[-.538,.811],[.79,-.62],[.703,.18]]){
     const y=ground(x,z);
     const h=.073+.057*rnd();
     stick(base,[x,y,z],[x+.025,y+h,z],.005,.002,0x548931,0,5);
     for(let j=0;j<5;j++){
       const a=j*tau/5;
       oval(base,x+.025+.021*sin(a),y+h,z+.021*cos(a),.013,.008,.022,0xfff5cb,0,7).rotation.y=a
     }
     oval(base,x+.025,y+h+.006,z,.011,.009,.011,0xffcc32,1,7)
   }
 }
 // A fluted woody trunk. Long furrows follow the parallel-transport frame
 // around a bend instead of sliding across the bark in world coordinates.
 function wood(g,pts,start,end,grade=1,rootlet=false){
   const bole=volume&&start>.185,thick=start>.105,mid=start>.047;
   const q=bole?79:thick?(volume?45:32):mid?19:9,n=bole?159:thick?(volume?57:48):mid?23:13;
   const seed=rnd()*tau;
   const groove=(u,a)=>.454*sin(7*a+3.1*u+seed+.748*sin(20*u+5*a))+
     .296*cos(13*a-8.8*u+seed)+.144*cos(21*a+6.14*u+seed)+.12*sin(3*a+7*u);
   const flake=(u,a)=>sin(22*a+3.71*sin(13*a+15*u)+.94*cos(106*u+4*a)+2.11*cos(6*a+19.3*u));
   const radius=(u,a)=>{
     const wobble=groove(u,a)+(bole?.122*flake(u,a):0);
     const r=start+(end-start)*pow(u,rootlet?.753:1.11);
     const knee=.113*sin(3*PI*u+seed)+.05*sin(8*PI*u+seed*2);
     return r*(1+(volume?.187:.112)*wobble+.039*sin(a*4+seed)+.69*knee+.131*pow(1-u,4))
   };
   const trunk=sweep(g,pts,radius,(u,a)=>{
     const f=groove(u,a);
     const sun=.39+.41*f+.148*sin(4*a+seed+u*2.716)+.093*cos(57*u+6*a)+.094*u;
     const c=volume?rgb(0x271719,0x976346,sun*.881):rgb(0x41261a,0xba8851,sun*.941);
     if(volume){
       const furrow=flake(u,a);
       const weather=sin(53*u+3*a+1.173*cos(7*a-26*u));
       const lichen=.68*weather+.32*cos(9*a-.74*seed)+.149*cos(35*a-282*u);
       c.lerp(color(0x291715),(.139+.194*weather)*fade(.22,.774,furrow));
       c.lerp(color(0xaf8967),clamp(.113+.113*weather-.128*furrow));
       c.lerp(color(0x5a6934),fade(.752,1.,lichen)*(.47-.268*u));
       c.multiplyScalar(.912+.089*furrow+.067*sin(14*a+151*u))
     }
     if(volume&&rootlet)c.lerp(color(0x2c521e),clamp(.47*pow(.5+.5*sin(5*a+u*4),4)));
     return c.multiplyScalar(grade)
   },0,n,q,(u,a,r)=>{
     const oval=rootlet?.76:1;
     return [cos(a)*r*oval,sin(a)*r/oval]
   });
   if(winter){
     // Accumulate only on upward-facing bark. Let the snow round
     // over its edges in the same transported frame as the wood.
     const {position:p,normal:d,color:c}=trunk.geometry.attributes;
     const white=color(0xedf7ff),blue=color(0x93aecc),f=new T.Color();
     for(let i=0;i<p.count;i++){
       const x=p.getX(i),y=p.getY(i),z=p.getZ(i);
       const crust=d.getY(i)+.081*cos(15*x+19*z+7*y)+.059*sin(36*z+21*x);
       const cover=fade(.516,.749,crust);
       if(cover===0)continue;
       const t=Math.floor(i/(q+1))/n;
       const h=.05*pow(cover,.821)*(.8+.21*sin(y*18+3.7*x))*min(1,(start*(1-t)+end*t)/.049);
       p.setXYZ(i,x+d.getX(i)*h*.344,y+h,z+d.getZ(i)*h*.344);
       f.fromBufferAttribute(c,i).lerp(rgb(blue,white,.071+.965*cover),fade(.015,.43,cover));
       c.setXYZ(i,f.r,f.g,f.b)
     }
     trunk.geometry.computeVertexNormals();
     smoothJoin(trunk,n,q,false)
   }
   if(thick){
     const pos=trunk.geometry.attributes.position;
     for(let j=0;j<(bole?163:volume?38:23);j++){
       const begin=Math.floor(rnd()*(n-8)),len=min(n-begin,5+Math.floor(rnd()*n*(bole?.192:.446)));
       const phase=Math.floor(rnd()*q),w=.134+.365*rnd(),p=vec(),b=vec(),d=vec();
       patch(g,len,2,(u,v,i)=>{
         const a=phase+(.36+.35*sin(7*u+j*.74))*u+(2*v-1)*dip(u)*w+(bole?.13*cos(27*u+j):0)+q;
         const offset=(i+begin)*(q+1),idx=Math.floor(a)%q;
         const h=a-Math.floor(a);
         p.fromBufferAttribute(pos,offset+idx).lerp(b.fromBufferAttribute(pos,offset+idx+1),h);
         d.fromBufferAttribute(trunk.geometry.attributes.normal,offset+idx);
         p.addScaledVector(d,(bole?.0025:.0006)+.002*dip(u));
         return [p.x,p.y,p.z,rgb(volume?0x211617:0x452215,volume?0x917058:0xba8047,.11+.62*v*v)]
       },0xffffff,0,true)
     }
   }
   return trunk
 }
 // Seven leaflets fan out at the very end of a shared petiole. A pressed
 // midrib, two angled halves and curled tips give them a glossy broken edge.
 function whorl(x,y,z,span,angle,i,newBud=false){
   const p=group(garden,(newBud?'Sprig':'Crown')+i,x,y,z);
   if(newBud)shoots.push(p);else foliage.push(p);
   const count=newBud?5:i%4===1?7:5;
   const gradient=clamp(.181+(y-2.401)*.391+.128*rnd());
   const hue=newBud?.833:gradient;
   for(let j=0;j<count;j++){
     const t=j-(count-1)*.5,a=angle+t*(count===7?.728:1.008)+.137*(rnd()-.5);
     const l=span*(.731+.198*rnd())*(1.103-.136*abs(t));
     const w=l*(.154+.053*rnd()),turn=(rnd()-.5)*.898;
     const tip=(newBud?-.21:.12)+.292*rnd()+.083*cos(a);
     const blade=group(p);
     blade.rotation.set(-.257+.469*rnd()+(newBud?-.386:0),a,(rnd()-.5)*.78,'YXZ');
     const tint=clamp(hue+.33*(rnd()-.441));
     const lo=rgb(0x073e24,0x38741d,tint),hi=rgb(0x127348,newBud?0xd8ec65:0x77bc45,tint);
     // Points run along the leaf, u base to tip. Leave a narrow petiolule.
     const surface=(u,v)=>{
       const t=2*v-1;
       const width=(.017+.983*dip(pow(clamp((u-.032)/.968),1.154),.934))*(1+.019*sin(u*16+.124*i))*w;
       const curve=sin(PI*u)*.216*l-u*u*l*tip-.112*l*pow(u,6);
       const fold=.419*(1-abs(t))+.093*(1-t*t);
       const edge=t*t*(.126*sin(6.7*u+i)-.123)+t*turn*sin(u*4.6+j);
       const x=width*t+.086*l*u*u*sin(a+1.);
       return [x,curve+(fold+edge)*width,u*l]
     };
     patch(blade,19,8,(u,v)=>{
       const edge=abs(v*2-1),gloss=.043*sin(21*u+2*v+j);
       const sun=.19+.622*u+.261*(1-edge)+gloss+.048*cos(v*6.2);
       const c=rgb(lo,hi,sun).multiplyScalar(.844+.174*sin(PI*u)+.069*cos(8*v+u+angle));
       return [...surface(u,v),c]
     },0xffffff,7);
     patch(blade,17,2,(u,v)=>{
       const b=.5+.024*(2*v-1)*(1-.751*u),[x,y,z]=surface(u*.966,b);
       return [x,y+.0027,z,rgb(hi,0xffefa2,.21+.227*(1-u))]
     },0xffffff,0)
   }
 }
 // Cash with an actual square opening, beaded rim and four stamped marks.
 function cash(p,y,r){
   const coin=group(p,'',0,y,0);coin.scale.setScalar(r);
   const outer=(a,r)=>[r*cos(a),r*sin(a)],inner=a=>.304/max(abs(cos(a)),abs(sin(a)));
   for(const side of [-1,1]){
     patch(coin,40,2,(u,v)=>{
       const a=u*tau,r=inner(a)+(1-inner(a))*v;
       const c=rgb(0xab5f13,0xf3bb48,.462+.246*cos(2*a+v)+.171*sin(3.15*v));
       return [...outer(a,r),.092*side,c]
     },0xffffff,3,side>0);
     ring(coin,0,0,.086*side,.93,.072,0xffdc78,3,34,6).rotation.x=0;
     for(let i=0;i<4;i++){
       const g=group(coin);g.rotation.z=i*PI*.5;
       box(g,0,.334,.079*side,.71,.049,.089,0xffd168,3,0);
       box(g,0,.627,.095*side,.211,.192,.059,0xb26716,3,0).rotation.z=.786;
       box(g,0,.627,.117*side,.101,.099,.046,0xffda79,3,0).rotation.z=.786
     }
   }
   for(const i of [0,1]){
     const rim=patch(coin,40,1,(u,v)=>{
       const a=u*tau;return [...outer(a,i?inner(a):1),.185*(v-.5)]
     },0xcf801b,3,!!i);
     smoothJoin(rim,40,1)
   }
 }
 function pendant(point,i,length){
   const p=group(garden,'Charm'+i,...point);coins.push(p);
   const r=.083+.036*rnd();
   const q=length+r;
   const cord=0xcc141c;
   sweep(p,[[0,0,0],[-.013,-length*.526,0],[0,-length,.003]],.009,cord,0,13,7);
   for(const [i,d] of [.024,.041,.022].entries())
     oval(p,0,-length+.099-i*.044,0,d,d,d,i===1?0xe33520:gold,i===1?1:3,13);
   cash(p,-q,r);
   oval(p,0,-q-r-.034,0,.037,.049,.037,0x96102a,1,13);
   cyl(p,0,-q-r-.076,0,.035,.038,.035,0xffb42d,3,16);
   const strand=.122+.059*rnd();
   for(let j=0;j<9;j++){
     const a=j*tau/9,dx=.03*sin(a),dz=.03*cos(a),y=-q-r-.077;
     sweep(p,[[dx*.6,y,dz*.6],[dx,y-.034,dz],[dx*2+.024,y-strand+.026*rnd(),dz*1.517]],
       u=>.014*(1-.24*u),j%3?0xdb1721:0x93101a,0,5,5)
   }
 }
 function tie(){
   const y=1.789,band=group(base,'',0,y,0);
   for(let i=0;i<5;i++){
     const b=ring(band,0,(i-2)*.031,0,.267,.023,i===2?0xf19618:silk,i===2?3:1,42,8);
     b.scale.x=1.09;b.scale.y=.902;b.rotation.z=i*.013-.026
   }
   // Folded red silk ribbon with two fine metallic threads in each selvedge.
   function ribbon(points,w,turns,tail){
     const path=new T.CatmullRomCurve3(points.map(x=>vec(...x)));
     const normal=vec(),p=vec(),axis=vec(),an=vec(0,0,1);
     const wrap=(u,v)=>{
       p.copy(path.getPointAt(u));axis.copy(path.getTangentAt(u));
       normal.crossVectors(axis,an).normalize();
       const twist=turns*sin(u*PI);
       normal.applyAxisAngle(axis,twist);
       const fold=w*(.56+.56*dip(u,.579))*(2*v-1);
       p.addScaledVector(normal,fold);
       p.z+=.009*cos(v*PI*2);
       if(tail)p.y+=.059*pow(u,9)*(1-abs(2*v-1));
       return p.toArray()
     };
     patch(band,24,8,(u,v)=>[...wrap(u,v),rgb(0x8e0815,0xf42124,.423+.179*cos(v*5.3)+.342*sin(7*u))],0xffffff,1);
     for(const b of [.073,.927]){
       patch(band,24,1,(u,v)=>{
         const q=wrap(u,b+.046*(v-.5));q[2]+=.003;return q
       },gold,3)
     }
   }
   for(const d of [-1,1]){
     ribbon([[0,0,.291],[.212*d,.151,.24],[.389*d,.166,.207],[.422*d,.058,.216],
       [.328*d,-.048,.239],[.146*d,-.011,.321],[0,0,.321]],.062,.919*d,false);
     ribbon([[0,0,.262],[.132*d,-.128,.303],[.23*d,-.316,.195],[.311*d,-.474,.266],
       [.369*d,-.494+.061*d,.329]],.079,1.159*d,true)
   }
   oval(band,0,0,.337,.108,.101,.056,silk,1,22);
   const g=group(band,'',0,0,.413);g.rotation.z=.78;
   box(g,0,0,0,.127,.127,.044,gold,3,.021,3);
   box(g,0,0,.012,.087,.087,.036,0xd72d15,1,.013,2);
   oval(g,0,0,.034,.032,.032,.018,0xffdb70,3,16)
 }
 function pachira(){
   // A three-strand plait, woven over and under rather than three helices.
   const plait=(n,t)=>{
     const a=n*tau/3+t*5.78-.19,b=.21*t;
     const flare=1+.589*pow(1-t,6)+.621*pow(t,6);
     const x=.202*sin(a),z=.143*sin(2*a);
     return [(x*cos(b)-z*sin(b))*flare,.83+t*1.692,(x*sin(b)+z*cos(b))*flare]
   };
   const stems=[];
   for(let n=0;n<3;n++){
     const pts=Array.from({length:25},(_,i)=>plait(n,i/24));
     stems.push(pts);
     wood(base,pts,.152,.067,.854+.138*n);
     const [x,y,z]=pts[1];
     const a=Math.atan2(x,z);
     for(let j=-1;j<2;j++){
       const q=a+j*.491,r=.49+.213*rnd();
       const end=point(q,r,0);
       end[1]=ground(end[0],end[2])-.031;
       wood(base,[pts[3],[x+.069*sin(q),1.041,z+.069*cos(q)],point(q,r*.797,.957),end],.089,.017,.858,true)
     }
   }
   tie();
   const ornaments=[];
   for(let i=0;i<28;i++){
     const tier=i<10?0:i<19?1:i<25?2:3;
     const a=i*2.399963+.374+tier*1.617+.14*rnd();
     const d=[1.064,.992,.692,.299][tier]*(.742+.281*rnd()),h=2.571+tier*.399+.11*sin(3.61*a)+.144*rnd();
     const point=[d*sin(a),h,d*cos(a)];
     const y=.179*cos(a*3.59);
     let dist=Infinity,stem;
     for(const ps of stems){
       const p=ps[17+Math.floor(1.71*tier+y*6)];
       const separation=(p[0]-point[0])**2+(p[2]-point[2])**2;
       if(separation<dist){stem=p;dist=separation}
     }
     const branch=[[...stem],[.506*point[0]+.351*stem[0],h*.453+.542*stem[1],.481*point[2]+.389*stem[2]],
       [.831*point[0],h-.118,.848*point[2]],point];
     sweep(base,branch,u=>(.044-.033*u)*(1+.19*cos(5*u)),(u,v)=>rgb(0x6d421e,0x689639,.271+.7*u+.071*sin(4*v)),0,15,10);
     whorl(...point,(.747+.156*rnd())*(tier===3?.777:1),a,i);
     if(!tier&&abs(point[0])>.346&&i!==8)ornaments.push(point)
   }
   ornaments.forEach((p,i)=>pendant(p,i,[.366,.645,.592,.433,.346,.339][i]||.437));
   for(let i=0;i<4;i++){
     const a=i*1.571+.71,p=point(a,.572,3.475+.074*cos(i*2.44));
     sweep(base,[stems[(i+1)%3][22],point(a,.418,3.127),p],u=>.032-.02*u,0x417225,0,13,7);
     whorl(...p,.645,a,28+i)
   }
   for(let i=0;i<6;i++){
     const a=i*2.39,d=.314+.221*rnd();
     const point=[d*sin(a),3.627+.079*sin(i),d*cos(a)];
     const sprout=group(garden,'Petiole'+i);
     stemsOfBuds.push(sprout);
     sweep(sprout,[stems[i%3][23],[point[0]*.687,3.221,point[2]*.686],point],u=>.026-.019*u,0x477836,0,13,6);
     whorl(...point,.68,a,i,true)
   }
 }
 // The bonsai has a permanent skeleton and eight moving branch pads.
 // Warm-spring buds, summer citrus and deeply lobed autumn leaves use
 // different geometry, with an open silhouette between each canopy tier.
 function bonsai(){
   const maple=season===1,sakura=season===2;
   const trace=[
     [-.197,.446,-.069],[-.074,.702,.046],[.121,.827,.084],[.244,1.037,.01],
     [.148,1.231,-.032],[-.212,1.438,-.111],[-.341,1.63,-.042],[-.316,1.823,.048],
     [-.142,2.033,.023],[.181,2.198,-.11],[.268,2.409,-.141],[.119,2.581,-.043],
     [.078,2.684,.097],[.11,2.805,.111]
   ];
   wood(base,trace,.246,.029,.929);
   for(let j=0;j<10;j++){
     const a=j*2.399,r=.547+.323*rnd();
     const root=point(a,r,0);root[0]-=.073;
     root[1]=ground(root[0],root[2])-.027;
     const b=point(a-.209,.219,.707+.06*rnd());
     b[0]-=.104;b[2]+=.022;
     const c=point(a+.149,.492,.58+.014*sin(a*5));
     c[0]-=.041;c[1]=ground(c[0],c[2])+.043;
     wood(base,[j%3?trace[1]:trace[2],b,c,root],.094+.008*rnd(),.013,.93+.13*rnd(),true);
     if(j%3!==0){
       const other=point(a+.521,r*.816,0);other[0]-=.047;
       other[1]=ground(other[0],other[2])-.017;
       wood(base,[b,c,other],.037,.009,.831,true)
     }
   }
   // A weathered natural scar winding up the outside of the bend.
   sweep(base,[[-.274,.629,.118],[-.144,.791,.221],[.075,.889,.272],
     [.182,1.059,.231],[.092,1.248,.143],[-.117,1.357,.093],[-.308,1.452,.022]],
     u=>.008+.046*dip(u),(u,a)=>rgb(0x311d1b,0xbd9765,.427+.217*cos(3*a+10*u)+.104*cos(6*a+4*u)),
     0,41,17,(u,a,r)=>[cos(a)*r,sin(a)*r*.549]);
   // Pruned ends and the rolled bark around the old cuts.
   function cut(start,end,r){
     const d=vec(...end).sub(vec(...start)),l=d.length();
     const p=group(base,'',...start);
     p.quaternion.setFromUnitVectors(vec(0,1,0),d.normalize());
     cyl(p,0,l*.5,0,r,r*1.416,l,0x4e2e21,0,17,.012);
     ring(p,0,l-.007,0,r*.827,r*.185,0x5f3323,0,16);
     cyl(p,0,l,0,r*.807,r*.786,.009,0xac8058,0,16);
     ring(p,0,l+.004,0,r*.427,r*.043,0x724027,0,13)
   }
   cut(trace[3],[.426,1.119,.157],.061);
   cut(trace[6],[-.409,1.69,.157],.054);
   cut(trace[9],[.26,2.238,.079],.041);
   cut(trace[1],[-.27,.871,-.196],.057);

   const spread=[
     [3,[.571,1.199,.049],[.896,1.175,.217],[1.238,1.361,.32],.531],
     [5,[-.523,1.399,-.123],[-.866,1.58,-.056],[-1.249,1.741,.016],.617],
     [6,[-.298,1.792,-.462],[-.118,1.759,-.856],[.078,1.906,-1.083],.62],
     [7,[.156,1.986,.221],[.668,1.976,.286],[.961,2.168,.134],.661],
     [7,[-.449,1.889,.395],[-.439,1.898,.637],[-.583,2.022,.892],.461],
     [10,[.388,2.489,-.438],[.636,2.427,-.548],[.757,2.571,-.74],.396],
     [10,[-.172,2.438,-.174],[-.533,2.393,-.122],[-.839,2.539,.003],.477],
     [11,trace[12],trace[13],[.093,2.891,.135],.612]
   ];
   function blossom(g,x,y,z,a,size,tilt,full){
     const p=group(g,'',x,y,z);
     p.rotation.set(tilt,a,rnd()*tau,'YXZ');
     p.scale.setScalar(size);
     const pink=rgb(0xff9fb9,0xfff7ee,.079+.921*rnd());
     const open=.58+.379*full;
     for(let i=0;i<5;i++){
       const petal=group(p);
       petal.rotation.z=i*tau/5;
       const tilt=.276+.306*rnd();
       patch(petal,5,4,(u,v)=>{
         const t=v*2-1;
         const w=(.033+.571*dip(u,.626))*(.617+.664*u);
         const curve=(.212*pow(u,.766)+.069*sin(6.317*u+1.2*t))*open;
         const notch=.069*pow(u,6)*(1-abs(t));
         const x=w*t*open;
         const y=u*(.991-notch-.128*t*t)*open;
         const z=tilt*curve+.127*t*t*u+.127*u+.109*x-.043*cos(3*t)*u;
         const c=rgb(0xc3215a,pink,fade(.027,.719,u)+.045*cos(4*v)).multiplyScalar(1.106);
         return [x,y,z,c]
       },0xffffff,0,true)
     }
     for(let i=0;i<5;i++){
       const a=i*tau/5;
       patch(p,1,1,(u,v)=>[(.074+.14*u)*sin(a)+(v-.5)*.098*cos(a),(.074+.14*u)*cos(a)-(v-.5)*.098*sin(a),.067+u*.198,rgb(0xf78536,0xffef88,u)],0xffffff,2)
     }
   }
   function citrus(g,x,y,z,r){
     const p=group(g,'',x,y,z);
     const body=patch(p,16,10,(u,v)=>{
       const a=tau*u,l=dip(v,.978)*r;
       const t=.16+.726*v+.083*sin(8*a+v);
       return [l*sin(a),-.514*r-.933*r*cos(v*PI),l*cos(a),rgb(0xbe4403,0xffb120,t)]
     },0xffffff,1);
     smoothJoin(body,16,10,true,true);
     const leaf=oval(p,.012,r*.374,.003,.022,.009,.052,0x316219,0,8);
     leaf.rotation.y=1.38;leaf.rotation.x=.217
   }
   function leaf(g,a,l,w,light,pitch,twist){
     const p=group(g);p.rotation.set(pitch,a,twist,'YXZ');
     const mult=.793+.351*rnd();
     if(maple){
       // Deep cut-outs run down to a shared palm. Vertices alternate
       // between lobe tips, shoulder teeth and the deep sinuses.
       const hue=clamp(.274*light+.78*rnd());
       const tint=rgb(0xa51016,0xf2490e,hue);
       tint.lerp(color(0xffb121),fade(.524,.981,hue));
       const lobes=5;
       patch(p,lobes*6,2,(u,v,i,j)=>{
         const id=Math.min(lobes-1,Math.floor(i/6)),k=i-id*6;
         const theta=(u-.5)*3.92699,b=abs(2-id);
         const scale=[.378,.604,.628,1,.642,.593,.378][k]*(1-.137*b);
         const r=l*v*scale,off=r*sin(theta)*.842;
         const c=rgb(0x722124,tint,.335+.665*v+.119*(k===3)).multiplyScalar(mult);
         if(v===1&&k===3)c.lerp(color(0xffba3e),.237);
         return [off,.264*r*(1-.825*v)+.063*dip(u)*l*v-.051*v*abs(off)+.046*r*(k===3),
           r*cos(theta)+l*.133*v,c]
       },0xffffff,0,true)
     }else{
       const hue=clamp(.688*light+.402*rnd());
       const tint=sakura?rgb(0x4e351d,0x8a823c,hue):rgb(0x0b4e41,0x6cbb38,hue);
       patch(p,6,2,(u,v)=>{
         const d=2*v-1;
         const c=rgb(tint,sakura?0xc78857:0xc8dc46,.212*u+.122*(v===.5)).multiplyScalar(mult);
         const q=w*dip(pow(u,1.121),.868);
         return [d*q+.021*l*sin(PI*u),l*(.119*dip(u)-.085*u*u)+q*(.218-.399*abs(d)),l*u,c]
       },0xffffff)
     }
   }
   // Double plum blossoms sit close to bare, angular branchlets. The
   // two corollas cup the stamens at different depths. Buds face up.
   function mei(parent,at,az,angle,r,open){
     const p=group(parent,'',...at);
     p.rotation.set(-angle,az,2.33*rnd(),'YXZ');
     p.scale.setScalar(r);
     // Radii here are expressed in units of a single blossom.
     // Tessellate the pinhead stamens at their final physical size.
     function bud(z,a,h,shade,finish,segments){
       const geometry=new T.SphereGeometry(1,segments,Math.ceil(.61*segments));
       mesh(p,geometry,shade,finish,0,0,z).scale.set(a,a,h)
     }
     const blush=rgb(0xc3072b,0xff5365,rnd()*.835);
     if(!open){
       bud(.15,.309,.283,0x67212a,0,10);
       bud(.398,.401,.47,blush,1,16);
       return
     }
     bud(.04,.333,.131,0x941323,0,10);
     const full=.84+.41*rnd();
     for(let i=0;i<9;i++){
       const inner=i>=5;
       const petal=group(p);
       petal.rotation.z=(inner?.618+(i-5)*PI*.5:i*tau/5)+.1*rnd();
       const curl=(inner?.411:.219)*full+.143*rnd();
       const size=(inner?.729:1.)*(.93+.14*rnd());
       patch(petal,8,7,(u,v)=>{
         const t=v*2-1,theta=u*PI;
         const x=t*(.078+.511*pow(max(0,sin(theta*.824)),.776))*(.751+.249*u);
         const y=u*(.966-.122*t*t*u+.015*cos(t*7.83));
         const z=.139*(inner?1:0)+u*(curl+.287*x*x)+.093*cos(theta*1.83)*u+.049*t*u;
         const vein=pow(.5+.5*cos(t*13+u*.913),5);
         const c=rgb(0x740725,blush,.238+.694*u+.091*vein);
         c.lerp(color(0xff9d96),(.211+.241*inner)*pow(u,.87)*(.53+.47*abs(t)));
         return [x*size,y*size,z,c]
       },0xffffff,0,true)
     }
     for(let i=0;i<9;i++){
       const a=i*2.398,h=.41+.205*rnd(),q=.16+.147*rnd();
       patch(p,3,1,(u,v)=>{
         const b=.083+.41*u+.49*u*u,w=(v-.5)*(.039+.035*(u===1));
         return [sin(a)*b*q+w*cos(a),cos(a)*b*q-w*sin(a),.077+h*u,rgb(0xf99e2f,0xffeb87,u)]
       },0xffffff,2)
     }
     bud(.254,.121,.154,0xffc54e,2,9)
   }
   function winterPad(g,span,i){
     // Sweep the extremities away from the trunk and leave a clear
     // sightline to the little white-eye perched in the lower fork.
     const az=[1.328,-1.42,3.13,1.34,-.746,2.449,-1.641,.464][i];
     const top=i===7,n=top?5:i===0?3:4;
     for(let j=0;j<n;j++){
       const a=az+(j/(n-1)-.5)*(top?4.121:i===0?1.469:2.913)+.158*(rnd()-.5);
       const len=span*(.79+.494*rnd())*(top?.785:1);
       const h=len*(.123+.355*rnd())+(top?.047:0);
       const from=[0,-.009,0];
       const knee=point(a-.244,len*.338,h*.27);
       const crook=point(a+.087,len*.609,h*.409-.041);
       const bend=point(a,len*.81,h*.61);
       const tip=point(a+.133,len,h);
       const bare=point(a+.123,len*1.093,h+.041+.113*rnd());
       const rail=[from,knee,crook,bend,tip,bare];
       wood(g,rail,.024+.008*rnd(),.002,.852);
       const alt=a-(j%2?.672:-.536);
       const kink=point(alt,len*.413,h*.39+.087);
       const end=point(alt-.108,len*.596,h+.078);
       wood(g,[knee,kink,end],.016,.002,.876);
       const branch=point(a-.371,len*.836,h*.917+.014);
       wood(g,[crook,branch,point(a-.39,len*.949,h+.097)],.012,.002,.886);
       const r=.072+.045*rnd();
       for(const [idx,v] of [kink,tip,bend,branch,end,bare,crook].entries()){
         const facing=idx===0?alt:idx===1?a+.426:idx===2?a-.581:a+1.98*idx+.63*rnd();
         const pitch=idx===0?.423:idx===3?.266:.118+.855*rnd();
         const open=idx<2||idx===2&&j%2===1||idx===3&&j%2===0;
         const d=point(facing,.019*cos(pitch),.012+.021*sin(pitch));
         const pt=v.map((x,l)=>x+d[l]);
         stick(g,v,pt,.006,.004,0x741f1e,0,5);
         mei(g,pt,facing,pitch,r*(idx<2?1:.8),open)
       }
     }
   }
   // A winter white-eye balances on the elbow. Keep the feet on the
   // branch as the body rises and the two long tail feathers swivel.
   function perch(){
     const branch=group(base,'',.768,1.252,.159);
     branch.rotation.y=.446;
     bird=group(branch,'WinterBody');
     head=group(bird,'WinterHead',-.116,.293,.012);
     tail=group(bird,'WinterTail',.112,.177,0);
     for(const side of [-1,1]){
       const z=side*.059;
       sweep(branch,[[.031,.127,z],[-.016,.087,z],[-.03,-.008,z]],.009,0x514045,0,11,7);
       for(let j=-1;j<=1;j++){
         sweep(branch,[[-.03,0,z],[-.067,.007,z+j*.014],[-.108,-.023,z+j*.024],[-.111,-.051,z+j*.026]],u=>.008-.006*u,0x41292a,0,11,6)
       }
       for(let k=0;k<3;k++){
         const f=oval(tail,.117-.027*k,-.043-.014*k,side*(.021+.011*k),.159-.02*k,.015,.029,0x515526+0x100501*k,0,13);
         f.rotation.set(0,side*(-.142-.087*k),-.347-.126*k,'YZX')
       }
     }
     const down=(o,head=false)=>{
       const n=head?39:47,m=head?23:31;
       const skin=patch(o,n,m,(u,v)=>{
         const q=tau*u,y=-cos(PI*v),p=sin(PI*v),x=p*sin(q),z=p*cos(q);
         const grain=sin(q*14.13+4.3*y+1.283*sin(y*14.2+3*q))*.037;
         const chest=fade(-.37,.29,y+.462*x+grain);
         const back=rgb(0x7b8531,0xcac945,.339+.47*y-.211*x+grain);
         const cream=rgb(0xffefbf,0xfead27,fade(-.61,-.96,x-.161*y));
         const tint=head?rgb(0xffbd24,back,fade(-.81,-.18,y-.178*x+grain)):rgb(cream,back,chest);
         const a=head?.123:.211,b=head?.122:.154,d=head?.12:.135;
         return [x*a-(head?0:.053*y),y*b+(head?0:.181),z*d*(1-.077*x),tint.multiplyScalar(1+grain)]
       },0xffffff);
       smoothJoin(skin,n,m,true,true)
     };
     down(bird);down(head,true);
     for(const side of [-1,1]){
       const g=group(head,'',-.051,.019,.106*side);
       g.rotation.y=side===1?-.421:PI+.421;
       oval(g,0,0,.003,.038,.035,.015,0x242717,0,16);
       ring(g,.002,0,.011,.032,.006,0xfffeeb,0,25).rotation.x=0;
       oval(g,0,0,.014,.023,.024,.012,0x0d0a0a,1,18);
       oval(g,-.007,.01,.024,.006,.007,.003,0xffffff,2,9);
       const wing=group(bird,'',.052,.19,side*.097);
       wing.rotation.z=-.338;
       oval(wing,.004,.013,0,.144,.089,.048,0x6a7426,0,21);
       for(let j=0;j<9;j++){
         const f=oval(wing,.101-.01*j,.034-.014*j,side*(.022+.015*dip(j/9)),.119-.008*j,.021,.013,
           rgb(0x334125,0xa8a741,j*.112),0,13);
         f.rotation.z=-.18+.049*j
       }
       for(let r=0;r<2;r++)for(let j=0;j<5;j++){
         const feather=oval(wing,-.061+.058*r+.02*sin(j*.814),.044-.024*j,side*(.043+.006*sin(j*.858)),
           .049,.022,.01,rgb(0x647024,0x9fab32,.41+.237*sin(j+2*r)),0,11);
         feather.rotation.z=.376-.111*j
       }
     }
     for(const s of [-1,1])sweep(head,[[-.093,-.005+.008*s,0],[-.136,-.006+.011*s,0],[-.204,-.013,0]],
       u=>.025*(1-pow(u,1.65)),s<0?0x564728:0x20221a,0,13,12,(u,a,r)=>[r*cos(a)*.7,r*sin(a)]);
   }
   if(winter)perch();
   function pad(x,y,z,span,i){
     const g=group(garden,'Crown'+i,x,y,z);foliage.push(g);
     if(winter){winterPad(g,span,i);return}
     const spokes=i===7?10:i===5?6:8;
     const tilt=.264*sin(2.348*i);

     for(let j=0;j<spokes;j++){
       const a=tau*j/spokes+.226*rnd()+2.41*i;
       const len=span*(.83+.169*rnd());
       const pivot=point(a-.186,len*.413,.052+.031*rnd());
       const endpoint=point(a,len,.039+tilt*len*sin(a));
       endpoint[2]*=.91;
       const near=point(a-.317,len*.281,.018);
       sweep(g,[[0,-.013,0],near,pivot,endpoint],u=>.027-.022*u,0x503226,0,7,5);
       for(let n=0;n<4;n++){
         const stage=n===0?.221:n===1?.618:n===2?.81:1.064;
         const b=a+(n%2?-1:1)*.51*(1.-.826*stage),r=len*stage;
         const h=.014+.274*span*(1-stage*stage)+.104*rnd()+tilt*r*sin(b);
         const origin=point(b,r,h);origin[2]*=.899;
         const start=n===0?near:n<3?pivot:endpoint;
         const fork=group(g,'',...origin);
         const l=span*(.223+.139*rnd())+.039;
         stick(g,start,origin,.013,.004,sakura?0x773027:0x533625,0,5);
         const cluster=sakura?2:maple?4:6;
         for(let m=0;m<cluster;m++){
           const q=b+m*2.398+.519*rnd();
           const light=clamp(.217+.6*(1.-r/len)+.316*cos(q)+.26*rnd());
           const length=l*(.737+.553*rnd())*(sakura?.771:1.);
           const pitch=-.573+1.036*rnd()+.327*(stage-.42);
           leaf(fork,q,length,length*(.258+.061*rnd()),light,pitch,(rnd()-.5)*1.39)
         }
         if(sakura){
           const flowers=n===0?1:2;
           for(let b=0;b<flowers;b++){
             const q=a+(b===0?-.741:.754)+.617*(rnd()-.5);
             const d=b===0?.042:.094;
             const flower=point(q,d,.04+.067*rnd());
             stick(fork,[0,0,0],flower,.004,.003,0xb64346,0,5);
             blossom(fork,...flower,q,.064+.057*rnd(),-.259-.933*rnd(),.636+.427*rnd())
           }
           if(j%2){
             const bud=oval(fork,0,.034,0,.024,.041,.024,0xf77299,0,8);
             bud.rotation.z=a
           }
         }else if(!maple&&n===3&&(j+i)%2===0){
           const off=point(a,.11,-.044);
           stick(fork,[0,0,0],off,.007,.004,0x4b691e,0,6);
           citrus(fork,...off,.061+.026*rnd())
         }
       }
     }
   }
   spread.forEach(([n,joint,elbow,tip,r],i)=>{
     const baseRadius=[.112,.121,.086,.098,.076,.064,.071,.045][i];
     wood(base,[trace[n],joint,elbow,tip],baseRadius,.026,.967);
     // A pair of smaller rising twigs reaches the underside of each pad.
     if(!winter)for(let j=0;j<2;j++){
       const side=j?-.27:.271;
       const end=[tip[0]+side*r,tip[1]+.054,tip[2]+side*1.176];
       const knee=elbow.map((e,k)=>e*.79+.21*end[k]);
       knee[1]-=.076;
       wood(base,[elbow,knee,end],.032,.008,.931)
     }
     pad(...tip,r,i)
   });
   function petal(p,scale=1){
     const a=rnd()*tau;
     const m=patch(p,7,5,(u,v)=>{
       const w=dip(u)*.032*(v*2-1),h=.014*abs(2*v-1)**2+.019*u*u;
       return [w*scale,h*scale,(u-.5)*.097*scale,rgb(0xfb6883,0xffefec,.164+.846*u)]
     },0xffffff);
     m.rotation.y=a
   }
   if(sakura){
     for(let j=0;j<34;j++){
       const a=j*2.397,d=.475+.64*rnd(),x=sin(a)*d,z=cos(a)*d;
       petal(group(base,'',x,ground(x,z)+.009,z),.654+.458*rnd())
     }
   }else if(maple){
     for(let j=0;j<9;j++){
       const a=j*2.397,d=.652+.411*rnd(),x=sin(a)*d,z=cos(a)*d;
       leaf(group(base,'',x,ground(x,z)+.034,z),a,.129,.05,.8,.09,.086)
     }
   }
   if(winter){
     for(let j=0;j<23;j++){
       const a=j*2.397,d=.352+.81*rnd(),x=sin(a)*d,z=cos(a)*d;
       const b=group(base,'',x,ground(x,z)+.048,z);
       const m=patch(b,7,6,(u,v)=>{
         const w=dip(u)*.034*(v*2-1),h=.017*abs(2*v-1)**2+.021*u*u;
         return [w,h,(u-.5)*.093,rgb(0xb51631,0xff5268,u)]
       },0xffffff);
       m.rotation.y=a
     }
   }
   if(sakura||maple||winter){
     for(let i=0;i<6;i++){
       const loose=group(garden,'Drift'+i);
       if(winter){
         loose.userData.skipShadow=true;
         // Six-fold branched crystals and two trailing flecks per joint.
         const ball=.009+.009*rnd();
         for(let j=0;j<6;j++){
           const flake=group(loose);
           flake.rotation.z=tau*j/6;
           stick(flake,[0,0,0],[0,.04,0],.005,.002,0xe8f6ff,2,4);
           for(const d of [-1,1])stick(flake,[0,.019,0],[.011*d,.031,0],.0035,.001,0xa3d0f4,2,4)
         }
         oval(loose,0,0,0,.013,.013,.013,0xffffff,2,6);
         oval(loose,.193,.064,.105,ball,ball,ball,0xd6efff,2,6);
         oval(loose,-.103,.141,-.269,ball,ball,ball,0xffffff,2,6)
       }
       else if(sakura)petal(loose,1.06);
       else leaf(loose,i, .102+.054*rnd(),.053,.688,0,.04);
       drift.push(loose)
     }
   }else{
     const body=group(garden,'Butterfly');
     drift.push(body);
     oval(body,0,0,0,.013,.013,.072,0x32221f,0,14);
     oval(body,0,0,.052,.017,.018,.023,0x472915,0,11);
     for(const side of [-1,1]){
       sweep(body,[[.009*side,.003,.059],[.016*side,.021,.079],[.033*side,.031,.091]],.002,0x31212f,0,6,5);
       const wing=group(body,side<0?'WingL':'WingR');wings.push(wing);
       for(let n=0;n<2;n++){
         patch(wing,14,12,(u,v)=>{
           const a=2*v-1;
           const l=n?.117:.157;
           const w=dip(u,n?.58:.543)*(n?.059:.073);
           const radius=(.007+l*u)*(1+.037*cos(a*8.1)*u);
           const z=(n?-.026:.016)+(n?-.049:.058)*u+w*a;
           const black=max(abs(a),abs(u-.437)*1.81);
           const vein=pow(.5+.5*cos(a*17+1.41*u),8.);
           const yellow=rgb(0xff6a15,0xffdf4f,u-.38*vein);
           let c=rgb(yellow,0x422017,fade(.602,1.03,black));
           c.lerp(color(0xffebbe),fade(.796,.976,black)*pow(.5+.5*cos(17*a),4.));
           return [side*radius,.025*u*u-.014*abs(a)*u,z,c]
         },0xffffff,0,side>0)
       }
     }
   }
 }
 function seasons(t,age){
   const surge=clamp(1-age/3.23);
   if(winter){
     const look=pow(.5+.5*cos(1.758*t),6);
     const peck=pow(.5+.5*sin(2.76*t),9);
     head.rotation.set(.131*sin(t*2.986),-.23+look*.841+.044*cos(t*7.12),-.136+.481*peck+.18*surge);
     tail.rotation.z=.083*cos(1.379*t)-.32*peck+.16*surge*sin(t*7);
     bird.rotation.z=.033*sin(t*3.04)+.149*peck;
     bird.scale.y=1+.031*sin(t*4.32)
   }
   if(!season){
     const p=drift[0],a=t*.69;
     p.position.set(.894*sin(a)+.117*sin(3.27*a),1.246+.362*cos(1.76*a)+.069*sin(7.31*t)+.152*surge,
       1.144+.143*sin(2.12*a));
     p.rotation.set(.4014*sin(t*2.8)-.227,1.431*cos(a),.314*sin(2.63*a));
     wings.forEach((w,i)=>w.rotation.z=(i?1:-1)*(.458+.704*sin(31.231*t)))
   }else for(const [i,p] of drift.entries()){
     const v=(t*(winter?.083+.006*i:.147+.01*(i%3))+i*.3247)%1;
     const a=i*2.395+(winter?.26:.56)*sin(t*1.31+i);
     const r=1.08+.196*sin(i+v*7.48);
     p.position.set(sin(a)*r,.621+((winter?2.547:2.046)+.27*sin(i*6.74))*(1-v)+.089*sin(i+v*12.63),cos(a)*r);
     p.rotation.set(1.96*sin(t*2.65+i),a+t*.878,.926*t+i);
     p.scale.setScalar(sqrt(dip(v,1)))
   }
 }

 if(volume)bonsai();else pachira();

 const can=group(root,'WateringCan');
 if(!volume){
   const brass=0xc47c2d,blue=0x167267;
   const body=group(can,'',.493,.118,0);
   body.rotation.z=-.44;
   turn(body,0,0,0,[[0,-.24],[.153,-.24],[.202,-.216],[.222,-.164],[.216,.036],[.193,.147],[.141,.167],
     [.13,.184],[.13,.202],[.115,.202],[.109,.135],[.187,.111],[.208,-.172],[.163,-.215],[0,-.216]],blue,1,56);
   cyl(body,0,.151,0,.116,.114,.013,0x103f37,0,34);
   for(const [r,y,d] of [[.195,-.221,.014],[.224,-.155,.009],[.205,.103,.012],[.132,.195,.012]]){
     ring(body,0,y,0,r,d,brass,3,47,9)
   }
   const handle=[[.154,.106,0],[.301,.123,0],[.368,.004,0],[.316,-.119,0],[.185,-.146,0]];
   sweep(body,handle,.026,brass,3,32,10);
   const top=[[0,.141,-.166],[0,.312,-.121],[0,.341,0],[0,.312,.121],[0,.141,.166]];
   sweep(body,top,.019,brass,3,25,8);
   for(let i=0;i<6;i++){
     const a=i*PI/3;
     oval(body,.056*sin(a),-.026+.056*cos(a),.216,.025,.049,.009,gold,3,14).rotation.z=-a
   }
   oval(body,0,-.026,.219,.028,.028,.012,0xe68121,3,14);
   sweep(can,[[.297,.121,0],[.196,.128,0],[.117,.116,0],[.043,.04,0]],u=>.067-.036*u,brass,3,24,12);
   const nozzle=group(can,'',.025,.023,0);
   nozzle.rotation.z=-.823;
   turn(nozzle,0,0,0,[[0,-.05],[.099,-.05],[.113,-.033],[.107,-.007],[.071,.016],[.044,.051],[0,.052]],brass,3,29);
   ring(nozzle,0,-.047,0,.101,.008,gold,3,29);
   for(let j=0;j<8;j++){
     const a=tau*j/8;
     oval(nozzle,.067*sin(a),-.051,.067*cos(a),.009,.005,.009,0x36190e,0,7)
   }
 }
 const pour=group(root,'Rain');

 pour.userData.skipShadow=true;
 for(let i=0;i<(volume?17:39);i++){
   const p=group(pour,'Drop'+i);
   const drop=patch(p,12,9,(u,v)=>{
     const a=tau*u,r=.043*dip(v,.651)*(1.291-.806*v);
     const c=rgb(0x136ea5,0xc4fcff,clamp(.391+.277*cos(a*1.4)+.31*cos(v*6.28)));
     return [...point(a,r,(v-.5)*.169),c]
   },0xffffff,1);
   smoothJoin(drop,12,9,true,true);
   oval(p,.013,.009,.032,.01,.023,.009,0xffffff,2,7);
   drops.push(p)
 }
 const ripple=group(root,'Moisture',0,volume?.654:.974,0);
 ripple.userData.skipShadow=true;
 for(let j=0;j<4;j++){
   const start=j*PI/2;
   const points=Array.from({length:10},(_,i)=>point(start+.123*i,.548,.009*cos(i*.314)));
   sweep(ripple,points,u=>.001+.01*dip(u),0xc8f6ff,2,13,5)
 }
 let last=-30;
 return {
   fps:20,softShadow:{target:[0,1.24,0],span:4.31},
   sync(st,old){if(st.event&&st.event!==old.event)last=view.time},
   tap(){last=view.time},
   drag(x,y){
     view.yaw+=x*4.1;
     view.pitch=clamp(view.pitch+y*1.57,volume?-.91:-.29,volume?.85:.711)
   },
   draw(t){
     u.uT.value=t;u.aspect.value=view.aspect;
     const age=t-last,burst=clamp(1.-age/3.14)*fade(0,.154,age);
     const thirst=clamp((47-(s.water??68))/47);
     for(const [i,p] of foliage.entries()){
       p.rotation.x=.033*sin(.92*t+i)+.113*burst*sin(5.33*t+i)+.186*thirst;
       p.rotation.z=.038*cos(t*1.21+i*2.91)+.17*thirst*sin(i)+.068*burst;
       const scale=1-.149*thirst+.067*burst*sin(age*5.86+i*.31);
       p.scale.setScalar(scale)
     }
     for(const [i,p] of shoots.entries()){
       const amount=clamp((s.growth||0)-i,0,1);
       stemsOfBuds[i].visible=p.visible=amount>.01;p.scale.setScalar(.776*amount*(1+burst*.21));
       p.rotation.z=.074*sin(t*2.39+i)
     }
     for(const [i,c] of coins.entries()){
       c.rotation.z=(.079+.261*burst)*sin(1.92*t+i);
       c.rotation.y=.47*sin(.814*t+i)+.216*sin(i*1.843)
     }
     const reveal=fade(.0,.416,age)*(1-fade(1.994,2.493,age));
     can.visible=!volume&&reveal>.001;
     if(can.visible){
       const scale=clamp(view.aspect*1.269,.58,1);
       can.position.set(.73*scale+1.83*(1.-reveal),3.084+.071*sin(4.617*age)+.55*(1.-reveal),1.469);
       can.rotation.z=.16+.179*sin(age*4.81)-.682*(1.-reveal);
       can.scale.setScalar(scale*(.3+.7*reveal));
     }
     pour.visible=age>=0&&age<2.97;
     for(let i=0;i<drops.length;i++){
       const p=drops[i],launch=i*(volume?.078:.043)+(volume?0:.368);
       const q=(age-launch)*(volume?.847:1.268);
       p.visible=q>=0&&q<=1;
       if(!p.visible)continue;
       const a=i*2.393,r=.427+.143*sin(2.19*i);
       if(volume){
         p.position.set(1.097*sin(a),.636+2.48*(1.-q*q),.754*cos(a));
         p.scale.setScalar(.362+.92*dip(q,.561))
       }else{
         const d=1-q;
         const x=.706*clamp(view.aspect*1.269,.58,1);
         const y=3.062+.071*sin(4.617*launch);
         const dx=x-r*sin(a),dz=1.469-.41-.39*r*cos(a);
         p.position.set(x-dx*q+.047*sin(6.*i),y-(y-.961)*(.077+.923*q)*q,
           .41+.39*r*cos(a)+dz*(1.-q*q)+.059*cos(7.1*i));
         p.rotation.z=-Math.atan2(dx,.446+4.29*q);
         p.rotation.x=.327*fade(.29,1.,q);
         const b=.586+.131*(i%4);
         p.scale.set(b,b*(.617+1.07*q),b)
       }
     }
     const contact=volume?.76:1.116;
     ripple.visible=age>contact&&age<contact+2.119;
     const cycle=((age-contact)*2.341)%1;
     ripple.scale.setScalar(.541+.693*cycle);

     if(volume){seasons(t,age);orbit([0,1.593,0],max(6.32,7.14/view.aspect),view.yaw+.19,.214+view.pitch*.71,38)}
     else {
       garden.rotation.y=-view.yaw;
       orbit([0,1.981,0],max(8.356,7.46/view.aspect),.021,.121+view.pitch*.573,32)
     }
   }
 }
};
