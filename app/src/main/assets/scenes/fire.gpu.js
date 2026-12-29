// Radiative transfer through a bounded column of rising gas. The shared
// camera depth prepass terminates each ray at the first log, poker or grate.
gpuPipelines[75]=s=>{
 const vp=new s.T.Matrix4(),point=s.vec();
 s.proxy.position.z=1.117;s.proxy.scale.x=1.237;
 return {
 readDepth:true,ao:{size:896,radius:.419,power:2.26},
 update(a){
   a.set([s.glow.heat.value,s.glow.kick.value,0,0]);
   vp.multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse);
   for(const [i,{wick,l}] of s.candles.entries()){
     point.copy(l.position).applyMatrix4(vp);
     a.set([.5+point.x*.5,.5+point.y*.5,l.position.y,wick.scale.y],4+4*i)
   }
   point.set(0,1.08,.53).applyMatrix4(vp);
   a.set([.5+point.x*.5,.5+point.y*.5,0,0],20)
 },
 images(device){
   const tex=device.createTexture({size:[32,32,32],dimension:'3d',format:'rgba8unorm',usage:GPUTextureUsage.COPY_DST|GPUTextureUsage.TEXTURE_BINDING});
   device.queue.writeTexture({texture:tex},s.grain,{bytesPerRow:128,rowsPerImage:32},[32,32,32]);
   const sampler=device.createSampler({minFilter:'linear',magFilter:'linear',addressModeU:'repeat',addressModeV:'repeat',addressModeW:'repeat'});
   return [{resource:tex.createView(),texture:{viewDimension:'3d'}},{resource:sampler,sampler:{}}]
 },
 bindings:`
   @group(1) @binding(1) var field:texture_3d<f32>;
   @group(1) @binding(2) var repeatTex:sampler;
   fn noise(p:vec3f)->vec3f{return textureSampleLevel(field,repeatTex,p/32.,0.).xyz;}
   fn flicker(t:f32)->f32{return .87+.073*sin(6.11*t)+.081*sin(13.34*t)+.044*cos(21.4*t)+.067*sin(2.6*t);}
   fn glowLamp(v:vec3f,n:vec3f,r:vec3f,i:i32)->vec2f{
      let c=f.extra[1+i];
      let x=array<f32,4>(-2.848,-3.261,2.848,3.261)[i];
      let z=select(1.488,1.411,i%2==1);
      let d=vec3f(x,c.z,z)-v;
      let l=normalize(d);
      let power=(.613+.42*c.w)/(.091+dot(d,d)*2.76);
      return vec2f(power*(.235+.765*sat(dot(l,n))),power*pow(sat(dot(r,l)),28.));
   }
   fn softTorch(d:vec3f,n:vec3f)->f32{
     return (.178+.822*sat(dot(n,normalize(d))))/(.452+dot(d,d));
   }
 `,
 material:`
   let p=v.world;
   let t=f.clock.x;
   let heat=f.extra[0].x;
   let fire=flicker(t)*(.73+.366*heat+.29*f.extra[0].y);
   let lamp=vec3f(1.,.382,.096);
   let bronze=gloss==3.;
   let wall=gloss==8.;
   let log=gloss==7.;
   let plate=gloss==9.;
   let grain=noise(p*52.);
   let mottle=noise(p*9.74);
   let noiseMix=.46*grain.x+.37*mottle.y+.17*mottle.z;
   let pits=pow(sat(.79-noiseMix),3.);
   var normal=N;
   if(wall||plate){
     normal=normalize(N+.088*(grain-.5)+.046*(mottle-.5));
   }
   let R=reflect(-V,normal);
   let front=vec3f(.161*sin(t*3.14),.915+.088*sin(t*6.94),.165)-p;
   let low=vec3f(-.573,.46,.493)-p;
   let right=vec3f(.691,.551,.284)-p;
   let key=.621*softTorch(front,normal)+.149*softTorch(low,normal)+.23*softTorch(right,normal);
   let direct=vec3f(1.,.284,.056)*key*fire*6.741;
   let dots=(glowLamp(p,normal,R,0)+glowLamp(p,normal,R,1)+glowLamp(p,normal,R,2)+glowLamp(p,normal,R,3));
   let wax=lamp*dots.x;
   var color=albedo;
   if(wall||plate){
     color*=clamp(.772+noiseMix*.446-1.342*pits,.36,1.26);
     let soot=smoothstep(1.74,3.79,p.y)*(1.-smoothstep(1.313,2.326,abs(p.x)))*(1.-step(.737,p.z));
     color*=1.-.813*soot;
   }
   var coal=vec3f(0.);
   if(log){
     let q=v.uv;
     let strip=noise(vec3f(q.x*6.1,q.y*109.,p.z*5.)+.663*mottle);
     let bark=noise(vec3f(q.x*17.,q.y*38.,3.17)+.315*grain);
     let c=strip.x*.58+bark.g*.42;
     let crack=1.-smoothstep(.024,.071,abs(c-.491));
     let fuel=sat(.926-.307*abs(p.x)-.676*abs(p.z-.36));
     let hot=crack*pow(sat((mottle.b+.31*strip.z-.494)*1.94),2.)*fuel;
     coal=vec3f(.95,.063,.0029)*hot*fire;
     color*=max(.247,.231+.689*strip.z+.526*noiseMix-.349*crack);
   }
   // Narrow window light picks out the raised arch against the warm wall.
   // Its falloff, the mantle shadow and the shadows below the tools stay
   // attached to the room while the fire and candles move.
   let side=smoothstep(1.49,3.328,abs(p.x));
   let uprights=smoothstep(.612,1.46,p.z);
   let blue=vec3f(.426,.676,1.);
   let window=normalize(vec3f(-3.6,6.37,3.21));
   let wash=smoothstep(.32,3.217,p.y-.176*p.x+.137*mottle.x)*uprights;
   let streak=.453+.547*smoothstep(-.686,.671,sin(.83*p.x-.554*p.y+.714));
   let raking=wash*(.561+.439*streak)*(.319+.772*sat(dot(window,normal)));
   let ambientLight=vec3f(.054,.049,.074)+vec3f(.073,.09,.124)*sat(dot(L,normal));
   let ao=mix(vec3f(.193,.116,.083),vec3f(1.),ambient);
   let ambientCool=blue*(.331*raking+side*.031);
   var lit=color*(ambientLight+direct+ambientCool+wax)*ao+coal;
   if(gloss==11.||bronze){
      let edge=sq(1.-sat(dot(N,V)));
      let glossTint=select(vec3f(.6,.78,.721),vec3f(.947,.69,.38),bronze);
      lit+=glossTint*ao*(.103*pow(sat(dot(R,window)),6.)+.151*edge)*raking;
      if(gloss==11.){
        let crack=abs(mottle.y-.573+.192*grain.x);
        lit*=.864+.231*noiseMix-.213*(1.-smoothstep(.004,.046,crack));
        lit+=blue*(.088*pow(sat(dot(R,normalize(vec3f(-1.,3.,2.)))),27.)+.041*edge)*wash;
      }
   }
   if(p.z<1.727&&p.y>3.784){
     lit*=1.-.808*smoothstep(3.784,4.251,p.y)*(1.-smoothstep(2.827,3.313,abs(p.x)));
   }
   if(p.z<1.352&&p.y<.415&&abs(p.x)>2.33){
     lit*=.447+.553*smoothstep(-.045,.384,p.y);
   }

   if(plate&&p.z>.684){
     let reflected=normalize(vec3f(-p.x,1.332-p.y,.251-p.z));
     let glaze=pow(sat(dot(reflected,R)),5.);
     let glow=exp(-1.362*abs(p.x))*smoothstep(.82,1.266,p.z);
     lit+=vec3f(1.,.242,.041)*(.17*glaze+.169*glow)*fire*(.391+.42*noiseMix)*ao;
     lit+=.179*dots.y*lamp;
   }
   if(bronze||gloss==1.){
     let w=sat(dot(R,normalize(front)));
     let metallicReflection=.468*pow(w,5.)+1.76*pow(w,43.);
     let edge=pow(1.-sat(dot(N,V)),2.721);
     lit+=ao*(.361*metallicReflection*fire+.46*edge+dots.y*.45)*mix(lamp,albedo,.571);
     lit+=vec3f(.573,.341,.123)*pow(sat(dot(R,normalize(vec3f(-1.31,2.1,1.)))),19.)*ambient;
   }
   if(plate&&p.y<.091){
     let rack=length((p.xz-vec2f(-3.946,1.781))*vec2f(1.317,1.233));
     let tools=length(p.xz-vec2f(3.948,1.672));
     let candles=length((vec2f(abs(p.x),p.z)-vec2f(3.031,1.473))*vec2f(1.614,2.613));
     let base=length((vec2f(abs(p.x),p.z)-vec2f(2.33,1.19))*vec2f(1.633,1.676));
     let ash=length((p.xz-vec2f(0.,.164))*vec2f(.523,.797));
     let illum=(.137+.863*smoothstep(.498,1.246,rack))*(.081+.919*smoothstep(.368,.769,tools));
     let small=(.206+.794*smoothstep(.495,1.05,candles))*(.145+.855*smoothstep(.382,.954,base));
     lit*=illum*small*(.34+.66*smoothstep(.551,1.273,ash));
     let reflection=exp(-1.091*abs(p.y-.041)-.972*abs(abs(p.x)-3.058))*smoothstep(1.714,2.33,p.z);
     lit+=lamp*.035*reflection*fire*(.218+noiseMix);
   }
   if(gloss==2.){lit=albedo*(1.182+.261*fire);}
   let shaped=lit/(vec3f(1.)+.263*lit);
   let uv=(v.clip.xy/f.clock.zw-.5)*2.;
   let vignette=1.-.127*dot(uv,uv);
   return vec4f(encode(shaped)*vignette,1.);
 `,
 fx:`
   // Height-dependent advection thins and pulls apart the luminous sheets.
   // Several burners follow the gaps between crossed split logs.
   @fragment fn fx(v:Surface)->@location(0) vec4f {
     let length0=length(v.world-f.eye.xyz);
     let ray=(v.world-f.eye.xyz)/length0;
     let t=f.clock.x;
     let heat=f.extra[0].x;
     let strength=.819+.251*heat+.141*f.extra[0].y;
     let px=vec2i(v.clip.xy*vec2f(textureDimensions(frontMap))/f.clock.zw);
     let z=textureLoad(frontMap,px,0);
     let n=f.axisX.w;let far=f.axisY.w;
     let depth=n*far/(far-z*(far-n));
     let end=min(2.131,max(0.,length0*(depth*v.clip.w-1.)));
     if(end<.013){return vec4f(0.);}
     let jitter=.374+.252*fract(52.982*fract(dot(v.clip.xy,vec2f(.06711056,.00583715))));
     let spacing=.04438;
     var sum=vec3f(0.);
     var trans=1.;
     let sway=.116*sin(t*2.31)+.04*sin(t*7.39);
     let energy=flicker(t);
     for(var i=0;i<48;i++){
       let d=spacing*(f32(i)+jitter);
       if(d>end||trans<.017){break;}
       let p=v.world+ray*d;
       let h=(p.y-.244)/strength;
       if(h<0.||h>2.856||abs(p.x)>1.851||p.z< -.863){continue;}
       let coord=vec3f(p.x*1.96,p.y*.897-t*1.281,p.z*1.893);
       let first=noise(coord*1.641+vec3f(.079*t,.0,11.))*2.-1.;
       let detail=noise(coord*3.711+first*.665+vec3f(0.,-t*.271,0.))*2.-1.;
       let thread=noise(coord*7.533+first*1.714+detail*.226)*2.-1.;
       let bend=(.049+.179*h)*first.xz+(.089+.031*h)*detail.xy+.053*thread.xz;
       var q=vec2f(p.x,p.z-.171)+bend;
       q.x+=h*(.102*sin(2.486*t-2.271*h)+sway*.496);
       let left=length((q+vec2f(.754-.061*h,.086))*vec2f(.916,1.406));
       let middle=length(q*vec2f(.832,1.286));
       let right=length((q-vec2f(.683-.113*h,.031))*vec2f(.961,1.492));
       let logs=length((q-vec2f(-.128,.482))*vec2f(.473,1.961));
       var plume=max(.598-middle-.171*h-.04*h*h,.429-left-.214*h);
       plume=max(plume,.477-right-.241*h);
       plume=max(plume,.367-logs-.391*h);
       let seam=sin(10.772*q.x+3.138*first.z+q.y*3.431+2.9*h-t*2.646);
       let curl=abs(sin(6.439*q.y+5.37*h+detail.z*1.423-t*5.31));
       let curtain=(.584+.159*first.x-.213*h)-abs(.434*q.x)-abs(2.79*q.y+.417*sin(4.62*q.x+1.22*h));
       let fine=max(plume,curtain+.13*curl-.124);
       let hot=fine+.208*first.y+.146*detail.x+.099*thread.y+.119*seam-.081*curl;
       let lip=smoothstep(-.025,.168,hot);
       let base=smoothstep(.016,.283,h);
       let tip=(1.-smoothstep(2.188,2.81,h))*(1.-smoothstep(3.148,3.502,p.y));
       let fuel=lip*base*tip;
       let peak=exp(-19.45*abs(hot-.201));
       let opacity=clamp((.076+.089*peak+.129*smoothstep(.13,.338,hot))*fuel,0.,.53);
       var temp=mix(vec3f(.997,.051,.0),vec3f(1.363,.585,.018),smoothstep(.002,.207,hot));
       temp=mix(temp,vec3f(1.533,1.181,.661),smoothstep(.132,.394,hot-.059*h));
       temp+=vec3f(.192,.154,.067)*peak;
       let cold=(1.-smoothstep(.05,.321,h))*(1.16-.694*lip);
       temp=mix(temp,vec3f(.37,.43,.826),cold*.697);
       sum+=temp*(opacity*trans);
       trans*=1.-opacity;
     }
     return vec4f(sum*(.942+.077*energy),1.-trans);
   }
 `,
 post:`
   @fragment fn post(v:Sky)->@location(0) vec4f{
     let size=vec2f(f.clock.y,1.);
     var power=0.;
     for(var j=1;j<5;j++){
       let q=(v.uv-f.extra[j].xy)*size;
       power+=exp(-37.*length(q))*f.extra[j].w;
     }
     let d=length((v.uv-f.extra[5].xy)*vec2f(.84,1.)*size);
     let fire=flicker(f.clock.x);
     return vec4f(1.,.327,.043,sat(power*.75+(.276+f.extra[0].x*.119)*fire*exp(-4.397*d)));
   }
 `
 }
};
