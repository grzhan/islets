// The artist's model is carved as a set of cross-sections, in the rest
// frame of each hinge. All distances below are in model space, +Z forward.
scenes[125]=function mannequin(k){
 const {root,group,oval,turn,ring,cyl,stick,box,orbit,view,PI,tau,sin,cos,patch,
        rgb,clamp,smoothJoin,etch,abs,arc,volume}=k;
 const {timber,screw,prepareGL,frame}=atelier(k,true);
 const maple=0xeaba81,heart=0xc58250,beech=0xf1c891,red=0x995735,ink=0x452621;
 const gold=0xd49b51,light=0xf8d695,patina=0x81502b,walnut=0x593025,blue=0x173e45;
 const base=group(root,'Plinth');
 const segments=volume?48:40;

 // Cardinal loft through variable, offset ellipses. Knots specify height,
 // half breadth, half depth and the fore/aft and lateral centre offsets.
 function carve(parent,sections,seed,sculpt,options={}){
   const {n=segments,sub=3,step=4,pale=maple,dark=heart,grain=1}=options;
   const J=(sections.length-1)*sub;
   function section(v){
     const t=v*(sections.length-1),i=Math.min(sections.length-2,Math.floor(t)),u=t-i;
     const a=sections[Math.max(i-1,0)],b=sections[i],c=sections[i+1],d=sections[Math.min(i+2,sections.length-1)];
     const values=[];
     for(let j=0;j<5;j++){
       const p=b[j]||0,q=c[j]||0;
       const ma=.5*(q-(a[j]||0)),mb=.5*((d[j]||0)-p);
       values.push(p+(q-p)*u*u*(3-2*u)+u*(1-u)*((1-u)*ma-u*mb))
     }
     return values
   }
   const profile=Array.from({length:J*step+1},(_,j)=>section(j/(J*step)));
   function surface(u,v){
     const [y,w,d,z,x]=profile[Math.round(v*J*step)];
     const a=tau*u,s=sin(a),c=cos(a);
     const p=[x+w*s,y,z+d*c];
     if(sculpt)sculpt(p,s,c,y,v);
     return p
   }
   const m=patch(parent,n,J,(u,v)=>{
     const p=surface(u,v);
     const edge=clamp(6.2*Math.min(v,1-v));
     const t=.085+.875*edge+.065*sin(u*tau*2+seed+2*v);
     return [...p,rgb(dark,pale,t)]
   },0xffffff,5);
   smoothJoin(m,n,J,true,true);
   etch(m,step,(u,v)=>timber(...surface(u,v),seed,grain));
   return m
 }
 function bell(t,r){return Math.exp(-((t/r)**2))}
 function pivot(g,r,seed,side,small=false){
   const n=small?20:28;
   const m=patch(g,n,16,(u,v)=>{
     const a=tau*u,b=PI*v;
     const h=-cos(b),f=sin(b);
     const t=.36+.51*f+.085*sin(4*a+seed)*f;
     return [r*sin(a)*f,r*h,r*cos(a)*f,rgb(ink,red,t)]
   },0xffffff,5);
   smoothJoin(m,n,16,true,true);
   // The axle passes through the articulation and stays visible at full flexion.
   if(!side)return;
   const band=ring(g,0,0,0,r*.989,r*.039,ink,5,n);band.rotation.set(0,PI/2,0);
   for(const j of [-1,1]){
     const pin=screw(g,j*r*.965,0,0,r*(small?.32:.355),gold,ink,seed);
     pin.rotation.z=-j*PI/2
   }
 }
 function collar(g,y,r,d,brass=true){
   const band=ring(g,0,y,0,r,r*.032,brass?patina:red,brass?3:5,28);
   band.scale.y=d/r
 }

 // Turned walnut plinth with a satin brass scale, long cardinal indices
 // and a thin green leather inset. The support rises behind the figure.
 turn(base,0,0,0,[[0,0],[.544,0],[.577,.006],[.613,.02],[.639,.034],[.642,.048],
    [.638,.053],[.623,.062],[.611,.07],[.61,.078],[.615,.103],[.62,.111],[.617,.119],
    [.602,.132],[.592,.136],[.571,.14],[.54,.141],[0,.141]],walnut,5,88);
 ring(base,0,.069,0,.615,.0075,gold,3,80);
 ring(base,0,.113,0,.617,.005,light,3,80);
 ring(base,0,.02,0,.612,.006,ink,1,80);
 cyl(base,0,.143,0,.568,.574,.012,blue,1,88);
 ring(base,0,.147,0,.562,.007,gold,3,80);
 ring(base,0,.15,0,.457,.004,gold,3,72);
 const top=patch(base,72,12,(u,v)=>{
   const r=.455*(1-v),x=sin(tau*u)*r,z=cos(tau*u)*r;
   return [x,.15+.003*v,z,rgb(0x583023,0x94513a,clamp(8*v)*.84)]
 },0xffffff,5);
 smoothJoin(top,72,12);
 etch(top,7,(u,v)=>timber(.455*(1-v)*sin(tau*u),.455*(1-v)*cos(tau*u),.12,13,1.25));
 for(let i=0;i<72;i++){
   const a=tau*i/72,long=i%6===0;
   const l=long?.066:i%3===0?.042:.022;
   const r=.55-l/2;
   box(base,r*sin(a),.15,r*cos(a),long?.012:.006,.004,l,long?light:gold,3,0).rotation.y=a;
   if(i%18===0)box(base,.48*sin(a),.152,.48*cos(a),.023,.006,.023,light,3,0).rotation.y=PI/4
 }
 const post=group(base,'',0,0,-.263);
 turn(post,0,0,0,[[.091,.15],[.103,.157],[.103,.17],[.078,.182],[.061,.208],[.049,.233],[.049,.286],[0,.29]],gold,3,32);
 cyl(post,0,.627,0,.031,.031,.722,patina,3,24);
 cyl(post,0,.658,0,.032,.032,.577,gold,3,24);
 for(const h of [.273,.976]){
   cyl(post,0,h,0,.045,.045,.055,patina,3,20,.006);
   ring(post,0,h,0,.045,.006,gold,3,24)
 }
 screw(post,.048,.967,0,.03,light,ink,.4).rotation.z=-PI/2;
 arc(post,[[0,.99,0],[0,1.38,0],[0,1.55,0],[0,1.61,.028],[0,1.619,.129]],.021,light,3,28,12);
 stick(post,[0,1.62,.066],[0,1.62,.147],.038,.059,gold,3,20);

 // Pelvis, lumbar swivel and a rib cage with a hollow along the spine,
 // two shallow shoulder blades and a continuous collarbone at the front.
 carve(base,[[1.458,0,0],[1.474,.113,.098],[1.512,.184,.147,-.012],
   [1.57,.222,.17,-.011],[1.652,.239,.175],[1.71,.221,.15,.006],
   [1.754,.181,.123,.004],[1.763,.151,.108],[1.765,0,0]],8,
   (p,s,c,y)=>{p[1]+=.048*s*s*bell(y-1.53,.092);p[2]+=.016*bell(s,.23)*Math.max(0,-c)*bell(y-1.56,.11)});
 const body=group(base,'Body',0,1.791,0);
 pivot(body,.129,2,0);
 collar(body,.002,.131,.131);
 carve(body,[[.032,0,0],[.044,.125,.102],[.055,.144,.121],[.087,.152,.127],
    [.15,.158,.121],[.23,.185,.138],[.324,.236,.155],[.438,.262,.173],
    [.515,.26,.172],[.571,.24,.15],[.615,.211,.126],[.672,.109,.09],
    [.675,.083,.073],[.677,0,0]],1,(p,s,c,y)=>{
   const front=Math.max(c,0),back=Math.max(-c,0);
   p[2]+=.036*front*bell(y-.455,.092)*bell(abs(s)-.53,.391)
         -.015*front*bell(s,.126)*bell(y-.47,.13)-.012*front*bell(y-.354+.024*s*s,.025)
         +.018*front*bell(y-.569-.03*s*s,.025)
         +.017*back*bell(s,.16)*bell(y-.435,.23)-.023*back*bell(abs(s)-.58,.32)*bell(y-.48,.142)
         +.014*bell(y-.146,.095);
   p[0]*=1-.108*bell(y-.519,.084)*s*s;
   p[1]-=.018*s*s*bell(y-.602,.08)
 },{n:56,sub:4,pale:beech});

 const head=group(body,'Head',0,.737,.008);
 turn(head,0,0,0,[[0,-.113],[.075,-.091],[.087,-.071],[.082,-.066],[.071,-.035],[.071,.008],[.081,.036],[.083,.059],[.084,.114],[0,.136]],0xc3854b,5,32);
 collar(head,-.045,.075,.075,false);
 collar(head,.026,.079,.079);
 // One continuous faceless head: cut jaw, flat cheeks and a fuller
 // occipital curve. The face axis is visible even in strict profile.
 carve(head,[[.031,0,0,.068],[.046,.046,.072,.069],[.077,.082,.11,.042],
    [.093,.098,.119,.036],[.135,.118,.146,.014],[.18,.131,.168,-.002],
    [.252,.138,.173,-.004],[.31,.136,.163,-.009],[.352,.12,.144,-.012],
    [.39,.08,.098,-.014],[.404,.048,.057,-.012],[.411,0,0,-.01]],4,
    (p,s,c,y)=>{
      const front=Math.max(c,0);
      p[2]+=.045*front*s*s*bell(y-.179,.134)+.009*front*bell(y-.236,.032);
      p[1]+=.017*s*s*bell(y-.075,.067);
      p[0]*=1+.043*bell(y-.159,.045)
    },{n:56,sub:4,pale:beech,grain:1.19});

 for(const s of [-1,1]){
   const tag=s<0?'L':'R';
   const upper=group(body,tag+'Arm',s*.291,.537,0);
   pivot(upper,.1,s*1.2,s);
   // The shoulder cap wraps around the hinge, thinning at the biceps.
   carve(upper,[[-.45,0,0],[-.439,.056,.055],[-.419,.067,.065],
      [-.365,.061,.069],[-.267,.073,.088,.006],[-.207,.078,.089],
      [-.157,.09,.093,-.008,.009*s],[-.102,.098,.096,0,.011*s],
      [-.076,.091,.085,0,.008*s],[-.068,0,0]],3+s,(p,a,c,y)=>{
     p[1]+=.086*Math.max(a*s,0)**2*bell(y+.087,.062);
     p[2]-=.01*bell(y+.361,.062)
   },{n:32});
   collar(upper,-.426,.063,.062,false);
   const fore=group(upper,tag+'Elbow',0,-.485,0);
   pivot(fore,.072,.9*s,s);
   carve(fore,[[-.372,0,0],[-.365,.047,.044],[-.352,.05,.046],[-.31,.047,.045],
       [-.242,.052,.057,.003],[-.148,.067,.08,-.005,.006*s],
       [-.095,.073,.078,-.006,.006*s],[-.063,.066,.066],[-.054,.054,.052],[-.05,0,0]],
       5+s,null,{n:32,pale:beech});
   collar(fore,-.352,.05,.046);
   const palm=group(fore,tag+'Hand',0,-.404,0);
   pivot(palm,.047,-.78*s,s,true);
   // A slightly cupped palm and four individually tapered, curling
   // fingers. The opposing thumb grows from the forward thenar pad.
   carve(palm,[[-.159,0,0],[-.148,.019,.051],[-.126,.026,.071],
     [-.094,.032,.066,.004],[-.058,.034,.052,.006],[-.032,.031,.042],
     [-.026,0,0]],12+s,(p,a,c,y)=>{p[0]+=s*(.006-.009*c*c)},
     {n:24,sub:2,step:3,pale:beech});
   for(let j=0;j<4;j++){
     const z=(j-1.5)*.034,L=[.093,.122,.135,.122][j],r=[.014,.016,.017,.016][j];
     const dx=-s*(.026+.006*(3-j));
     const finger=group(palm,'',0,-.123,z);
     carve(finger,[[-L,0,0,0,dx],[-L+.008,.76*r,.7*r,0,dx*.935],
       [-L*.64,.92*r,.91*r,0,dx*.47],[-L*.38,1.1*r,r,0,dx*.19],
       [-.002,r*1.21,1.09*r,0,0],[.014,0,0]],j+2,null,
       {n:12,sub:2,step:2,pale:maple,dark:heart});
   }
   const thumb=group(palm,'',-.018*s,-.062,.045);
   thumb.rotation.x=-.525;
   carve(thumb,[[-.112,0,0,0,-.024*s],[-.105,.013,.015,0,-.023*s],
     [-.067,.018,.018,0,-.014*s],[-.03,.022,.024,0,-.006*s],[.001,.022,.018],[.018,0,0]],8,null,
     {n:14,sub:2,step:2});

   const hip=group(base,tag+'Hip',.143*s,1.536,0);
   pivot(hip,.115,1.2*s,s);
   carve(hip,[[-.618,0,0],[-.61,.076,.078],[-.581,.084,.089,0,-.004*s],[-.535,.083,.097],
     [-.415,.092,.104,.014],[-.292,.111,.124,.014,.005*s],[-.172,.123,.133,.002,.008*s],
     [-.117,.122,.124,0,.005*s],[-.083,.109,.106],[-.069,.09,.09],[-.067,0,0]],6+s,
     (p,a,c,y)=>{p[0]-=.012*s*bell(y+.47,.154);p[1]+=.028*Math.max(a*s,0)*bell(y+.105,.039)},
     {n:38,sub:4,pale:beech});
   const knee=group(hip,tag+'Knee',0,-.67,0);
   pivot(knee,.092,.44*s,s);
   carve(knee,[[-.55,0,0],[-.54,.061,.053],[-.52,.063,.058],[-.467,.05,.059],
       [-.369,.052,.066,-.005],[-.287,.067,.081,-.018,.005*s],
       [-.197,.085,.099,-.027,.008*s],[-.141,.087,.099,-.023,.005*s],
       [-.084,.081,.079,-.006],[-.059,.068,.067],[-.056,0,0]],2+s,
       (p,a,c,y)=>{p[2]+=.011*bell(a+.14*s,.26)*Math.max(c,0)*bell(y+.243,.166)},
       {n:34,sub:3});
   collar(knee,-.524,.062,.057);
   const ankle=group(knee,tag+'Foot',0,-.58,0);
   pivot(ankle,.065,.35*s,s,true);
   // Loft the shoe last along Z. The arch rises in the middle of the
   // sole and disappears towards the outer edge and the ball of the foot.
   const shoe=carve(ankle,[[-.096,0,0,.081],[-.087,.043,.036,.082],
     [-.053,.064,.053,.079],[-.008,.069,.057,.076],
     [.047,.066,.055,.072],[.106,.064,.041,.083],[.175,.083,.04,.091],
     [.222,.086,.038,.095],[.267,.077,.033,.095,-.004*s],[.296,.045,.025,.093,-.022*s],
     [.307,0,0,.09,-.028*s]],7+s,(p,a,c,z)=>{
       if(c>0){
         p[2]=Math.min(.133,p[2]+.019*c*(1-c*c));
         p[2]-=.027*bell(z-.087,.056)*c*(1-s*a)*.5
       }
     },{n:32,sub:3,pale:beech});
   shoe.rotation.x=PI/2;
 }
 function angle(name,x,y,z){
   root.getObjectByName(name).rotation.set(x*PI/180,y*PI/180,z*PI/180,'YXZ')
 }
 // The catalog uses the same gesture as the initial spatial preset.
 if(!volume){
   angle('Body',-5,9,-8);angle('Head',-17,35,-9);
   angle('LArm',34,-8,-61);angle('LElbow',-17,0,23);angle('LHand',-12,0,12);
   angle('RArm',16,3,119);angle('RElbow',-12,12,32);angle('RHand',-20,-30,-17);
   angle('LHip',17,0,-24);angle('LKnee',24,0,0);angle('LFoot',21,0,0)
 }
 // Cache the posed extremities, rather than assuming a standing figure.
 const outline=[];
 function fit(){
   outline.length=0;
   root.updateMatrixWorld(true);
   root.traverse(o=>{
     if(!o.isMesh||o.material.transparent)return;
     const g=o.geometry;
     if(!g.boundingBox)g.computeBoundingBox();
     const {min:a,max:b}=g.boundingBox;
     for(const x of [a.x,b.x])for(const y of [a.y,b.y])for(const z of [a.z,b.z])
       outline.push(k.vec(x,y,z).applyMatrix4(o.matrixWorld).toArray())
   })
 }
 if(!volume)fit();
 return {prepareGL,fit,softShadow:{target:[0,1.44,0],span:2.1},
   draw(){
     if(!outline.length)fit();
     frame(outline,-.18+view.yaw,.136+view.pitch,.884)
   }}
};
scenes[125].engraved=true;
