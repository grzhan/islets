
gpuPipelines[36]=s=>({
 async images(device){
   const entries=[];
   for(const src of window.CONFIG.map) {
     const image=new Image();
     image.src=src;
     await image.decode();
     const size=[image.naturalWidth,image.naturalHeight];
     const texture=device.createTexture({size,format:'rgba8unorm',usage:GPUTextureUsage.COPY_DST|GPUTextureUsage.TEXTURE_BINDING|GPUTextureUsage.RENDER_ATTACHMENT});
     device.queue.copyExternalImageToTexture({source:image,flipY:true},{texture},size);
     entries.push({resource:texture.createView(),texture:{}})
   }
   entries.push({resource:device.createSampler({minFilter:'linear',magFilter:'linear',addressModeU:'repeat'}),sampler:{}});
   return entries
 },
 bindings:`
   @group(1) @binding(0) var surface:texture_2d<f32>;
   @group(1) @binding(1) var heightField:texture_2d<f32>;
   @group(1) @binding(2) var mapSampler:sampler;
   fn relief(uv:vec2f)->f32{return textureSampleLevel(heightField,mapSampler,uv,0.).r;}
 `,
 update(a){
   a.set(s.sun.toArray());a[3]=s.view.zoom;
   a.set(s.vec(0,1,0).applyQuaternion(s.sphere.quaternion).toArray(),4)
 },
 material:`
    let sun=f.extra[0].xyz;
    let st=v.uv;
    let tangent=normalize(cross(f.extra[1].xyz,N));
    let slope=normalize(cross(N,tangent));
    let delta=vec2f(.000975,.001899);
    let grad=vec2f(relief(st+vec2f(delta.x,0.))-relief(st-vec2f(delta.x,0.)),
       relief(st+vec2f(0.,delta.y))-relief(st-vec2f(0.,delta.y)));
    let bump=normalize(N-(tangent*grad.x+slope*grad.y)*.746);
    let d=dot(N,sun);
    let r=dot(bump,sun);
    let projected=normalize(vec2f(dot(tangent,sun),dot(slope,sun))+vec2f(.00001));
    let center=relief(st);
    var occ=0.;
    for(var i=1;i<=5;i++){
      let gap=relief(st+projected*delta*1.2*f32(i))-center;
      occ=max(occ,sat((gap-.497*f32(i)*max(d,0.))*2.3));
    }
    let scale=smoothstep(-.018,.083,d*.52+r*.48)*(.192+.78*pow(max(0.,.64*d+.36*r),.345));
    let rock=textureSampleLevel(surface,mapSampler,st,0.).rgb;
    let moon=clamp((rock-.56)*1.16+.603,vec3f(.04),vec3f(.944));
    let dark=vec3f(.057,.073,.11)+moon*vec3f(.059,.072,.097);
    let result=mix(dark,moon*vec3f(1.03,1.019,1.),scale*(1.-occ*.89));
    return vec4f(result,1.);
 `,
 sky:`
   let p=(uv-.5)*vec2f(f.clock.y,1.);
   let d=length(p);let r=.404*f.extra[0].w;
   var c=mix(vec3f(.017,.029,.071),vec3f(.058,.113,.19),1.-uv.y);
   c+=vec3f(.099,.144,.206)*exp(-11.*abs(d-r));
   let q=p*16.;
   let n=fract(sin(vec2f(dot(floor(q),vec2f(25.81,34.14)),dot(floor(q),vec2f(78.52,6.17))))*5648.223);
   c+=.69*(1.-smoothstep(.011,.028,length(fract(q)-(.2+.6*n))))*pow(n.x,3.);
   return vec4f(c,1.);
 `
});
gpuPipelines[37]=s=>({
 ordered:true,
 update(a){a.set([s.uniform.choice.value,s.view.pitch])},
 material:`
    let selected=abs(f.extra[0].x-v.albedo.r)<.4&&v.albedo.r>.3;
    let category=v.albedo.y;
    let st=v.uv;
    if(v.world.y<-.002&&category<2.5){discard;}
    var c=select(vec3f(.276,.463,.684),vec3f(1.,.765,.294),selected);
    if(category<.5){
      if(!selected&&abs(st.y)>.54){discard;}
    }else if(category<1.5){
      let r=length(st);
      if(r>select(.464,1.,selected)){discard;}
      let a=select(vec3f(.73,.886,1.),vec3f(1.,.81,.427),selected);
      c=mix(a,vec3f(1.),1.-smoothstep(.146,.46,r));
      c=mix(c,c*.344,smoothstep(.29,select(.496,.971,selected),r));
    }else{
      c=select(vec3f(.56,.816,.862),vec3f(.134,.251,.351),category<2.5);
    }
    return vec4f(c,1.);
 `,
 sky:`
    let p=(uv-.5)*vec2f(f.clock.y,1.);
    let elev=f.extra[0].y;
    let b=sin(elev)+p.y*1.79*cos(elev);
    var c=mix(vec3f(.057,.226,.281),vec3f(.011,.021,.091),smoothstep(-.04,1.02,b));
    c+=vec3f(.112,.069,.148)*exp(-3.68*abs(p.x*.71-p.y-.11));
    c=mix(vec3f(.038,.068,.101),c,smoothstep(-.004,.002,b));
    return vec4f(c,1.);
 `
});
