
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
   // Project each visible surface point into Earth's shadow cone.
   // Radii use lunar units. Calculate the uncovered fraction of a finite
   // solar disc, then tint the atmospheric contribution artistically.
   fn sunlight(d:f32,r:f32)->f32{
     if(d<=1.-r){return 0.;}
     if(d>=1.+r){return 1.;}
     let a=clamp((d*d+1.-r*r)/(2.*d),-1.,1.);
     let b=clamp((d*d+r*r-1.)/(2.*d*r),-1.,1.);
     let area=acos(a)+r*r*acos(b)-d*sqrt(max(0.,1.-a*a));
     return clamp(1.-area/(3.14159265*r*r),0.,1.);
   }
   fn eclipseColor(original:vec3f,base:vec3f,normal:vec3f,cone:vec4f)->vec3f{
     if(cone.w<=0.){return original;}
     let ray=vec3f(cone.xy,sqrt(max(0.,1.-dot(cone.xy,cone.xy))));
     let samplePos=normal-vec3f(0.,0.,cone.z);
     let reach=-dot(samplePos,ray);
     let q=reach*cone.w;
     let R=3.717624*(1.+q);
     let r=400.425924*q/R;
     let d=length(samplePos+ray*reach)/R;
     if(d>=1.+r){return original;}
     let direct=sunlight(d,r);
     let u=clamp(d/(1.-r),0.,1.);
     let edge=smoothstep(.16,1.,u);
     let limb=exp(-133.*(d-1.+r)*(d-1.+r));
     let copper=mix(vec3f(.344,.086,.073),vec3f(1.114,.482,.235),pow(u,1.182));
     let refracted=mix(copper,vec3f(.572,.545,.618),.614*limb);
     let eclipse=base*refracted*(.793+.121*edge+.112*max(0.,normal.z));
     // The simulated exposure rises only as the last bright limb shrinks.
     let center=length(cone.xy)*cone.z/R;
     let gain=1.-smoothstep(.447,.846,center);
     let lit=pow(max(0.,direct),.491);
     return mix(eclipse*(.146+.854*gain),original,lit);
   }
 `,
 update(a){
   a.set(s.sun.toArray());a[3]=s.scale();
   a.set(s.north.toArray(),4);a.set(s.pan.toArray(),8);
   a[10]=s.darkness.value;a.set(s.cone.toArray(),12)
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
     return vec4f(eclipseColor(result,regolith,N,f.extra[3]),1.);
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
     let aura=(.306+.23*sun.z+.736*brightLimb)*(1.-.896*f.extra[2].z);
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
 ordered:true,composite:true,
 async images(device){
   const source=s.uniform.milkyWay.value.image;
   const size=[source.naturalWidth,source.naturalHeight];
   const texture=device.createTexture({size,format:'rgba8unorm',usage:GPUTextureUsage.COPY_DST|GPUTextureUsage.TEXTURE_BINDING|GPUTextureUsage.RENDER_ATTACHMENT});
   device.queue.copyExternalImageToTexture({source,flipY:true},{texture},size);
   const sampler=device.createSampler({minFilter:'linear',magFilter:'linear',addressModeU:'repeat'});
   return [{resource:texture.createView(),texture:{}},{resource:sampler,sampler:{}}]
 },
 bindings:`
   @group(1) @binding(0) var milkyWay:texture_2d<f32>;
   @group(1) @binding(1) var mapSampler:sampler;
   fn skyColor(p:vec2f)->vec3f{return textureSampleLevel(milkyWay,mapSampler,p,0.).rgb;}
 `,
 update(a){
   const u=s.uniform;
   a.set([u.choice.value,u.guide.value,u.width.value,0]);
   a.set(u.forward.value.toArray(),4);a.set(u.rightward.value.toArray(),8);
   a.set(u.upward.value.toArray(),12);a.set(u.zenith.value.toArray(),16);
   a.set(u.east.value.toArray(),20);a.set(u.south.value.toArray(),24)
 },
 material:`
       let choice=f.extra[0].x;
       let guide=f.extra[0].y;
       let kind=v.albedo;
       let st=v.uv;
       let dir=v.world;
       let category=kind.y;
       let edge=min(.74,.583*fwidth(st.y));
       let r=length(st);
       let dist=abs(st.y);
       if(dir.y<-.0015&&category<4.5){discard;}
       if(category<1.5){
         // Approximate the catalogue B-V colour with a cool, white and
         // amber sequence. The flux curve is compressed for small panels.
         let k=clamp((6.36-kind.x)/6.36,0.,1.);
         let tint=mix(vec3f(.51,.694,1.),vec3f(1.,.935,.81),smoothstep(-.23,.61,kind.z));
         let rgb=mix(tint,vec3f(1.,.477,.204),smoothstep(.61,1.68,kind.z));
         let core=(.327+1.283*k)*exp(-78.*r*r);
         let halo=(.124+.489*k*k)*exp(-5.86*r);
         let beam=(exp(-33.*abs(st.x))+exp(-33.*abs(st.y)))*max(0.,1.-r);
         let glint=beam*.496*smoothstep(.59,.992,k);
         let brightness=core+halo+glint;
         let air=.42+.58*smoothstep(-.001,.189,dir.y);
         return vec4f((rgb*brightness+vec3f(.321)*core*core)*air,0.);
       }
       let chosen=abs(choice-kind.x)<.34;
       if(guide>1.5){return vec4f(0.);}
       if(category<2.5){
         if(!chosen){
           let spark=exp(-346.*r*r);
           return vec4f(vec3f(.405,.579,.694)*spark*.63*(1.-guide),0.);
         }
         let glow=exp(-6.06*r);
         let ring=exp(-1463.*(r-.298)*(r-.298));
         let accent=vec3f(1.,.633,.226);
         return vec4f(accent*(1.18*glow+.434*ring),0.);
       }
       if(category<3.5){
         if(!chosen&&guide>.5){return vec4f(0.);}
         if(chosen){
           let coverage=1.-smoothstep(.38-edge,.38+edge,dist);
           let beamStrength=.724*coverage+.188*exp(-2.83*dist);
           return vec4f(vec3f(1.,.716,.343)*beamStrength,beamStrength*.83);
         }
         let wire=(1.-smoothstep(.18-edge,.18+edge,dist))*.436;
         return vec4f(vec3f(.419,.689,.916)*wire,wire*.593);
       }
       if(category<4.5){
         if(guide>.5){return vec4f(0.);}
         let chart=(1.-smoothstep(.246-edge,.246+edge,dist))*.204;
         return vec4f(vec3f(.418,.679,.801)*chart,chart*.69);
       }
       if(category<5.5){return vec4f(.393,.646,.726,.71);}
       if(kind.x<.5){return vec4f(1.,.72,.382,.926);}
       return vec4f(.701,.898,1.,.89);
 `,
 sky:`
     let aspect=f.clock.y;
     let guide=f.extra[0].y;
     let width=f.extra[0].z;
     let forward=f.extra[1].xyz;
     let rightward=f.extra[2].xyz;
     let upward=f.extra[3].xyz;
     let zenith=f.extra[4].xyz;
     let east=f.extra[5].xyz;
     let south=f.extra[6].xyz;
     let p=(uv-.5)*vec2f(aspect,1.)*2.*width;
     let ray=normalize(forward+p.x*rightward+p.y*upward);
     let h=dot(ray,zenith);
     // ICRS -> Galactic, J2000. The NASA SVS texture is centred on
     // the Galactic Centre with positive longitude to the left.
     let gx=dot(ray,vec3f(-.05487556,-.87343709,-.48383502));
     let gy=dot(ray,vec3f(.49410943,-.44482963,.74698224));
     let gz=dot(ray,vec3f(-.86766615,-.19807637,.45598378));
     let lon=atan2(gy,gx);
     let lat=asin(clamp(gz,-1.,1.));
     let mapUV=vec2f(.5-lon*.159154943,.5+lat*.318309886);
     let da=vec2f(.000114,.000105);
     let field=skyColor(mapUV)*.56+.22*(skyColor(mapUV+da)+skyColor(mapUV-da));
     let band=dot(field,vec3f(.31,.56,.13));
     let dusk=mix(vec3f(.022,.034,.097),vec3f(.025,.103,.191),pow(1.-clamp(h,0.,1.),1.72));
     let dust=mix(vec3f(.367,.419,.714),vec3f(.763,.509,.366),smoothstep(.18,.57,band));
     let stars=field*dust+vec3f(.068,.127,.209)*band;
     let clarity=.416+.584*smoothstep(.0,.322,h);
     let celestial=dusk+stars*clarity*(.98+guide*.149);
     let air=vec3f(.128,.227,.287)*exp(-11.8*abs(h))+vec3f(.244,.104,.082)*exp(-35.*abs(h));
     // A continuous landscape below the geometric horizon. Its azimuth
     // belongs to the observer, and never drifts with the star field.
     let az=atan2(dot(ray,east),dot(ray,south));
     let crag=.026*sin(4.*az)+.013*sin(13.*az+.63)+.007*cos(38.*az)
       +.004*sin(87.*az+1.37)+.0022*cos(193.*az);
     let sierra=-.069+crag-.008*sin(7.*az+.41);
     let heights=-.17+.045*sin(2.*az-.61)+.016*sin(11.*az)+.013*cos(33.*az+1.)-crag*.34;
     let trees=-.241+.057*sin(6.*az+.86)+.015*cos(16.*az)-.006*sin(44.*az)+.007*cos(160.*az)*sin(312.*az);
     let mist=mix(vec3f(.13,.206,.378),vec3f(.417,.457,.601),exp(11.*min(0.,h)));
     let farBlue=mix(vec3f(.113,.152,.257),vec3f(.19,.285,.427),smoothstep(0.,.13,sierra-h));
     let midBlue=mix(vec3f(.047,.084,.167),vec3f(.123,.181,.236),smoothstep(0.,.12,heights-h));
     let ground=mix(vec3f(.013,.021,.052),vec3f(.046,.073,.113),exp(-9.*max(0.,trees-h)));
     let land=mix(ground,midBlue,smoothstep(trees-.003,trees+.003,h));
     let below=mix(mix(land,farBlue,smoothstep(heights-.003,heights+.003,h)),mist,smoothstep(sierra-.003,sierra+.002,h));
     let c=mix(below,celestial+air,smoothstep(-.014,.0001,h));
     return vec4f(c,1.);
 `
});
