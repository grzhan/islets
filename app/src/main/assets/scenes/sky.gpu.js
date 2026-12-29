
gpuPipelines[36]=s=>({
 async images(device){
   const entries=[];
   for(const m of s.maps) {
     const image=m.image;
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
   fn elevation(p:vec2f)->f32{return textureSampleLevel(heightField,mapSampler,p,0.).r;}
   fn colorAt(p:vec2f)->vec3f{return textureSampleLevel(surface,mapSampler,p,0.).rgb;}
 `,
 update(a){
   a.set(s.sun.toArray());a[3]=s.view.zoom;
   a.set(s.north.toArray(),4);a.set(s.pan.toArray(),8)
 },
 material:`
     let sun=f.extra[0].xyz;
     let north=f.extra[1].xyz;
     let st=v.uv;
     // One meridian texel is 3.55 km, or .15864 units of the 22.4 km
     // height range. Sample in equal surface distances towards each pole.
     let east=cross(north,N);
     let T=east/max(length(east),.000001);
     let B=cross(N,T);
     let px=vec2f(.00032552083/max(.137,length(east)),.00065104167);
     let du=vec2f(px.x,0.);
     let dv=vec2f(0.,px.y);
     let center=elevation(st);
     let gx=elevation(st+du)-elevation(st-du);
     let gy=elevation(st+dv)-elevation(st-dv);
     let rockN=normalize(N-3.151*(T*gx+B*gy));
     let d=dot(N,sun);
     let r=dot(rockN,sun);
     let projected=vec2f(dot(T,sun),dot(B,sun));
     let speed=max(length(projected),.002);
     let stepUV=px*projected/speed;
     let slope=.15864*d/speed;
     var shadow=0.;
     // Horizon test along the local solar azimuth. Include curvature over
     // longer rays. Avoid projecting relief onto the far side of the Moon.
     if(d<.658&&d>-.069){
       for(var i=0;i<11;i++){
         let j=f32(i);
         let dist=1.+.77*j+.042*j*j*j;
         let obstruction=elevation(st+stepUV*dist)-center-dist*(slope+.000162*dist);
         shadow=max(shadow,smoothstep(.002,.019+dist*.0015,obstruction));
       }
     }
     let viewCos=max(.003,rockN.z);
     let incident=max(0.,r);
     let ls=2.*incident/(incident+viewCos);
     let sunny=smoothstep(-.041,.02,d)*smoothstep(-.022,.031,r)*(1.-shadow*.983);
     let scatter=.777*ls+.223*incident;
     let grazing=pow(clamp(scatter,.0,1.42),.397);
     // A compact, rotated four-tap footprint avoids sparkling when a full
     // 4096-pixel map is projected on a small widget without mip levels.
     let ax=vec2f(.000198,.000169);
     let ay=vec2f(-.000085,.000396);
     let source=.25*(colorAt(st+ax)+colorAt(st-ax)+colorAt(st+ay)+colorAt(st-ay));
     let regolith=clamp((source-.679)*1.32+.668,vec3f(.084),vec3f(.998));
     let earth=.108+.071*(1.-sun.z);
     let pale=vec3f(.557,.726,.985)*earth*regolith*(.514+.486*max(.0,rockN.z));
     let dark=vec3f(.022,.033,.064)+pale;
     let bright=regolith*vec3f(1.045,1.016,.989)*(.028+.999*grazing);
     // Retain a small amount of diffuse fill on shadowed slopes on
     // the sun-facing hemisphere. Roll off bright ejecta before clipping.
     let indirect=regolith*smoothstep(-.002,.087,d)*(.142+.132*max(d,0.));
     let exposed=mix(dark+indirect,max(bright,dark),sunny);
     let excess=max(exposed-.854,vec3f(0.));
     let result=exposed-excess+excess/(1.+excess*5.937);
     return vec4f(result,1.);
 `,
 sky:`
     let aspect=f.clock.y;
     let sun=f.extra[0].xyz;
     let zoom=f.extra[0].w;
     let pan=f.extra[2].xy;
     let p=(uv-.5)*vec2f(aspect,1.)+pan*(.40453*zoom);
     let d=length(p);
     let r=.40453*zoom;
     let ray=normalize(p+vec2f(.00001));
     let brightLimb=max(0.,dot(ray,sun.xy)+.33*sun.z);
     let aura=.306+.23*sun.z+.736*brightLimb;
     var c=mix(vec3f(.018,.025,.069),vec3f(.063,.079,.166),1.-uv.y);
     c+=vec3f(.079,.127,.184)*exp(-5.24*abs(d-r))*aura;
     c+=vec3f(.147,.173,.201)*exp(-52.*abs(d-r))*aura;
     for(var i=0;i<2;i++){
       let q=p*(15.6+14.833*f32(i));
       let id=floor(q);
       let random=fract(sin(vec2f(dot(id,vec2f(515.13,97.53)),dot(id,vec2f(321.17,59.27))))*4356.673);
       let dist=length(fract(q)-(.13+.74*random));
       let power=pow(max(.0001,random.x),4.);
       c+=mix(vec3f(.57,.713,1.),vec3f(1.,.93,.781),random.y)*power*
         (.185*exp(-36.*dist)+.743*exp(-1972.*dist*dist))/(1.+.67*f32(i));
     }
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
