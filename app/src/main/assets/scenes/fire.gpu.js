
// Volume integration uses a small tileable 3D noise field. Extra lighting
// follows the embers and four votives, including at the lowest heat setting.
gpuPipelines[75]=s=>({
 update(a){
   a.set([s.glow.heat.value,s.glow.kick.value,0,0]);
   const vp=new s.T.Matrix4().multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse);
   for(const [i,[x,y,z]] of [[-2.848,.71,1.49],[2.848,.916,1.49],[-3.261,1.006,1.41],[3.261,.623,1.41]].entries()){
     const p=s.vec(x,y,z).applyMatrix4(vp);
     a.set([.5+p.x*.5,.5+p.y*.5,0,0],4+4*i)
   }
   const p=s.vec(0,1.08,.53).applyMatrix4(vp);
   a.set([.5+p.x*.5,.5+p.y*.5,0,0],20)
 },
 images(device){
   const tex=device.createTexture({size:[32,32,32],dimension:'3d',format:'rgba8unorm',usage:GPUTextureUsage.COPY_DST|GPUTextureUsage.TEXTURE_BINDING});
   device.queue.writeTexture({texture:tex},s.grain,{bytesPerRow:128,rowsPerImage:32},[32,32,32]);
   const sampler=device.createSampler({minFilter:'linear',magFilter:'linear',addressModeU:'repeat',addressModeV:'repeat',addressModeW:'repeat'});
   return [{resource:tex.createView(),texture:{viewDimension:'3d'}},{resource:sampler,sampler:{}}]
 },
 bindings:`
   @group(1) @binding(0) var field:texture_3d<f32>;
   @group(1) @binding(1) var repeatTex:sampler;
   fn noise(p:vec3f)->vec3f {return textureSampleLevel(field,repeatTex,p/32.,0.).xyz;}
   fn firelight(t:f32)->f32 {return .881+.088*sin(6.11*t)+.092*sin(13.34*t)+.032*cos(21.4*t);}
 `,
 material:`
   let p=v.world;
   let t=f.clock.x;
   let delta=vec3f(.16*sin(t*3.2),1.16,.37)-p;
   let heat=f.extra[0].x;
   let flick=firelight(t)*(.721+.338*heat+.28*f.extra[0].y);
   let direct=max(.0,dot(N,normalize(delta)));
   let lamp=(vec3f(3.05,.54,1.63)-vec3f(abs(p.x),p.yz));
   let candle=vec3f(1.,.356,.11)*(.61+.34*sin(t*7.9)*sin(t*3.4))*(.416+.51*sat(dot(N,normalize(lamp))))/(.122+dot(lamp,lamp)*1.91);
   let brickMask=smoothstep(1.45,2.11,abs(p.x))+smoothstep(.56,1.47,-p.z);
   let grain=noise(p*42.).x+noise(p*8.).y*.72;
   let shade=mix(1.,.68+.338*grain,sat(brickMask));
   let key=vec3f(1.,.278,.048)*flick*6.15*(.138+.862*direct)/(.442+dot(delta,delta));
   let ambient=vec3f(.104,.087,.106)+vec3f(.172,.126,.124)*sat(dot(L,N));
   let metal=select(1.,.52+.2*grain,gloss==3.);
   let col=albedo*(ambient+key+candle)*shade*metal;
   let twinkle=select(.018,.38,gloss>1.)*pow(sat(dot(N,normalize(V+normalize(delta)))),36.);
   let c=col+(key+candle)*twinkle;
   return vec4f(encode(select(c,albedo,gloss==2.)),1.);
 `,
 fx:`
   @fragment fn fx(v:Surface)->@location(0) vec4f {
     let ray=normalize(v.world-f.eye.xyz);
     let x=v.world.x;let y=v.world.y;
     let heat=f.extra[0].x;
     let t=f.clock.x;
     let intensity=.77+.255*heat+.23*f.extra[0].y;
     let d=length(vec2f(x*.77,(y-.81)*1.1));
     let halo=exp(-1.63*d)*(1.-smoothstep(1.31,1.63,d));
     var sum=vec3f(0.);
     var trans=1.;
     let jitter=fract(52.982*.5*fract(dot(v.clip.xy,vec2f(.06711056,.00583715))));
     if(abs(x)<1.72&&y<3.48&&y>.14){
       for(var j=0;j<26;j++){
         let p=v.world+ray*(-.745+.0574*(f32(j)+jitter));
         let h=(p.y-.296)/intensity;
         if(h<0.||h>2.76||trans<.018){break;}
         let u=vec3f(p.x*1.29,p.y*.81-t*1.12,p.z*1.46);
         let b=noise(u*1.69+vec3f(3.,2.,14.))-.5;
         let w=noise(u*3.39+b*.96)-.5;
         let fine=noise(u*9.+b*2.).r-.5;
         var q=vec2f(p.x,p.z-.21)+(.12+h*.21)*b.xz+.073*w.xy;
         q.x+=.046*h*sin(t*3.53-h*2.39);
         var hot=.61-length(q*vec2f(.69,1.29))-.199*h-.026*h*h;
         hot=max(hot,.395-length((q-vec2f(.71,.05))*vec2f(.861,1.42))-.26*h);
         hot=max(hot,.376-length((q+vec2f(.72,.11))*vec2f(.879,1.37))-.21*h);
         hot+=.421*b.y+.419*w.x+.124*fine+.104*sin(9.7*q.x+1.7*h+2.7*b.z);
         let a=.371*smoothstep(-.038,.23,hot)*smoothstep(0.,.21,h)*(1.-smoothstep(1.96,2.61,h));
         var c=mix(vec3f(1.31,.104,.006),vec3f(1.64,.681,.043),smoothstep(.034,.31,hot));
         c=mix(c,vec3f(1.95,1.72,.979),smoothstep(.28,.69,hot-.08*h));
         sum+=c*a*trans;
         trans*=1.-a;
       }
     }
     let rim=(1.-smoothstep(1.69,2.09,abs(x)))*smoothstep(.081,.339,y)*(1.-smoothstep(3.13,3.65,y));
     sum+=vec3f(1.,.348,.03)*halo*(.64+.23*heat+.14*sin(t*5.62));
     return vec4f(sum*rim,(1.-trans)*rim);
   }
 `,
 post:`
   @fragment fn post(v:Sky)->@location(0) vec4f{
     var power=0.;
     let size=vec2f(f.clock.y,1.);
     for(var j=1;j<5;j++){
       let q=(v.uv-f.extra[j].xy)*size;
       power+=exp(-34.*length(q));
     }
     let d=length((v.uv-f.extra[5].xy)*vec2f(.81,1.)*size);
     let fire=firelight(f.clock.x);
     return vec4f(1.,.321,.076,sat(power*.96+(.419+f.extra[0].x*.12)*fire*exp(-4.23*d)));
   }
 `
});
