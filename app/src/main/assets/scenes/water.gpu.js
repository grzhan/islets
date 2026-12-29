
// The water and fish share the same animation clock. The entire bubble
// column is a single draw. Light caustics are projected onto the actual mesh.
gpuPipelines[74]=gpuPipelines[110]=s=>{
 const {T,scene,water}=s;
 const dragon=s.id===110;
 const xyz=[],uv=[],idx=[],attributes=[];
 const motes=Array.from({length:123},()=>({x:(s.rnd()-.5)*9.85,y:s.rnd(),z:(s.rnd()-.5)*5.26,
   r:.0061+.0113*s.rnd()**2,v:.0164+.0132*s.rnd(),dust:.25+.71*s.rnd()}));
 for(const {x,y,z,v,r,dust=0} of [...water.bubbles,...motes]){
   const base=xyz.length/3;
   for(const corner of [[0,0],[0,1],[1,1],[1,0]]){
     xyz.push(x,y,z);uv.push(...corner);attributes.push(v,r,dust)
   }
   idx.push(base,base+1,base+2,base,base+2,base+3)
 }
 const geo=new T.BufferGeometry();
 geo.setIndex(idx);
 geo.setAttribute('position',new T.Float32BufferAttribute(xyz,3));
 geo.setAttribute('color',new T.Float32BufferAttribute(attributes,3));
 geo.setAttribute('normal',new T.Float32BufferAttribute(new Float32Array(xyz.length),3));
 geo.setAttribute('uv',new T.Float32BufferAttribute(uv,2));
 const gas=s.mesh(scene,geo,0xffffff,2);gas.userData.gpuSurface=true;gas.userData.gpuTag=6;
 water.rig();
 for(const plant of water.weeds)for(const m of plant.children)if(m.userData.baked)m.userData.gpuTag=8;
 return {
   shadow:896,focus:[0,-.67,0],sun:[-2.8,7.39,2.39],radius:5.98,bias:'0.014',softShadow:47,ao:{size:768,radius:.436,power:1.843},
   update(a) {
     const {uT,bed,tint,sky}=water.uniforms;
     a.set([uT.value,dragon?1:0,s.view.yaw,s.view.pitch]);
     for(const [i,c] of [sky,bed,tint].entries())a.set(c.value.toArray(),4+i*4);
     if(dragon)a.set(water.fish[0].spine,16)
   },
   geometry:`
     fn spine(x:f32)->vec4f{
       if(x>=.216){return vec4f(x,0.,1.,0.);}
       let u=clamp((.216-x)/.176,0.,5.);
       let i=min(4u,u32(u));
       let v=u-f32(i);
       let w=1.-v;
       let a=select(f.extra[3u+i],vec4f(.216,0.,1.,0.),i==0u);
       let b=f.extra[4u+i];
       let p=a.xy*w*w*(1.+2.*v)+b.xy*v*v*(1.+2.*w)-.176*v*w*(w*a.zw-v*b.zw);
       let d=normalize((a.xy-b.xy)*(6.*v*w/.176)+w*(1.-3.*v)*a.zw+v*(1.-3.*w)*b.zw);
       return vec4f(p,d);
     }
     fn flex(x:f32,m:vec4f)->vec2f{
       let u=sat((.19-x)/.69);
       let k=m.x+x*m.w;
       let a=m.y*sin(k)-m.z;
       return vec2f(u*u*a,u*u*m.y*m.w*cos(k)-2.*u*a/.69);
     }
   `,
   deformNormal:`
     if(ob.params.y==4.){
       objectNormal.x-=flex(v.pos.x,ob.motion).y*objectNormal.z;
     }else if(ob.params.y==14.){
       let c=spine(v.pos.x);
       let n=c.zw*objectNormal.x+vec2f(-c.w,c.z)*objectNormal.z;
       objectNormal=vec3f(n.x,objectNormal.y,n.y);
     }
   `,
   deform:`
     let t=f.extra[0].x;
     if(ob.params.y==6.){
       let z=fract(p.y+t*v.color.x);
       let rad=v.color.y*(.68+z*.71);
       p.x+=.123*sin(8.*z+t*.89+p.x*3.8);
       p.y=-1.69+z*3.93;
       p+=vec3f(rad*(v.uv*2.-1.),0.);
     }else if(ob.params.y==8.){
       p.x+=sin(p.y*3.85-t*1.73+ob.model[3].z*.851)*p.y*.046;
       p.z+=cos(p.y*2.14-t*1.21+ob.model[3].x*.72)*p.y*.051;
     }else if(ob.params.y==4.){
       p.z+=flex(p.x,ob.motion).x;
     }else if(ob.params.y==14.){
       let c=spine(p.x);
       p=vec3f(c.x-c.w*p.z,p.y,c.y+c.z*p.z);
     }
   `,
   bindings:`
     fn hash(p:vec2f)->f32{
        var a=fract(p.xyx*vec3f(.1031,.103,.0973));
        a+=dot(a,a.yzx+33.33);
        return fract((a.x+a.y)*a.z);
     }
     fn noise(p:vec2f)->f32{
        let s=floor(p);var q=fract(p);q=q*q*(3.-2.*q);
        return mix(mix(hash(s),hash(s+vec2f(1.,0.)),q.x),mix(hash(s+vec2f(0.,1.)),hash(s+1.),q.x),q.y);
     }
     fn caustic(point:vec2f,t:f32)->f32{
        var p=point*2.65;
        p+=vec2f(sin(p.x*.87+t)+cos(p.y*.91-t*.84),cos(p.y*.76+t*.74)+sin(p.x*1.216-t))*.192;
        let a=sin(p.x*1.51+1.76*cos(p.y*1.31+t)+t*.1)+cos(1.75*p.y-1.51*sin(1.24*p.x-t));
        let b=sin(p.x*2.11-t*.67+sin(.97*p.y+t*.61))+cos(p.y*2.58+t*.91);
        let x=abs(a+.417*b+.071);
        let y=abs(b+.251*a-.179);
        return .477*exp(-4.35*x)+.31*exp(-7.98*y)+.87*exp(-15.*min(x,y))*(.47+.319*cos(p.x+p.y));
     }
     fn skyCol(uv:vec2f)->vec3f{
       let water=f.extra[1].xyz;let bed=f.extra[2].xyz;let tint=f.extra[3].xyz;
       let t=f.extra[0].x*.413;
       let p=(uv-.5)*vec2f(f.clock.y*.5,1.);
       let d=sat(1.-uv.y-.126*f.extra[0].w);
       let x0=p.x-.138*f.extra[0].z;
       let x=x0-.209*d-.019*sin(t*.72);
       let beam1=noise(vec2f(12.*x+.729*sin(10.*x+t),t*.39));
       let beam2=noise(vec2f(39.*x-.84*sin(13.*x-t),t*.316));
       let beam3=noise(vec2f(125.*x+.86*cos(17.*x+t),t*.126));
       let peak=exp(-2.782*length(vec2f(x+.172,d*1.299)));
       let ray=(beam1*.593+beam2*.31+beam3*.14);
       var col=mix(bed,water,sat(.821-.916*d-.233*sq(x0)));
       col+=tint*(.541*peak+.596*ray*ray*(.46+.81*peak)*sq(1.-d));
       let wav=vec2f(x0*2.31,.147/(d+.023));
       let surf=.37*caustic(wav,t)*exp(-12.1*d);
       col+=tint*(surf+.248*exp(-24.*d));
       let bottomRidge=.273+.463*sq(p.x)+.074*noise(vec2f(8.*x0,3.1))+.027*noise(vec2f(22.*x0,6.354));
       col=mix(col,bed,.62*(1.-smoothstep(bottomRidge-.062,bottomRidge+.027,uv.y)));
       let haze=.193*peak*exp(-2.*abs(p.x+.14));
       return col+vec3f(.77,.87,1.)*haze;
     }
   `,
   material:`
     let t=f.extra[0].x*.578;
     let p=v.world;
     let uv=vec2f(v.clip.x/f.clock.z,1.-v.clip.y/f.clock.w);
     let sunSpot=caustic(vec2f(p.x+.393*p.y,p.z-.287*p.y),t);
     let line=sat(dot(N,L));
     let hemi=mix(vec3f(.116,.155,.232),vec3f(.391,.557,.673),sat(.5+.5*N.y));
     let tint=f.extra[3].xyz;
     let lit=.209+.791*light;
     let sun=mix(vec3f(.939,1.031,1.153),tint,.113)*sat(dot(L,N)*.83+.184)*lit;
     let ripple=mix(tint,vec3f(1.),.51)*(.15+.86*light)*sunSpot*sat(N.y+.318);
     let rim=pow(1.-sat(dot(V,N)),3.);
     let edge=(.043+.414*sat(N.y))*rim*tint;
     let low=1.-smoothstep(-1.872,-1.31,p.y);
     var c=albedo*(hemi+sun+ripple)*(.983-.137*low)*(.811+.189*light);
     let h=sat(dot(N,H));
     let r=reflect(-V,N);
     // Keep the edge of each scale stable when the fish is smaller than a
     // pixel per scale. The glint rolls across it with the view direction.
     let texel=length(fwidth(v.uv));
     let detail=sat(1.-24.*texel);
     if(gloss==11.){
       let x=v.uv.x;
       let q=v.uv.y*35.4+1.075*sin(4.1*x)+.21*cos(12.*x+4.*v.uv.y);
       let arc=fract(q)-.5;
       let u=x*31.4+.5*floor(q)-1.152*arc*arc+.17*cos(floor(q)*3.69);
       let lip=fract(u);
       let glint=pow(sat(.68+.27*cos(u*6.283-2.41)+.13*dot(r,H)),8.);
       let ridge=.5+.5*sin(6.283*lip-.49);
       let reflectance=.5+.5*sin(floor(u)*8.14+floor(q)*3.18);
       let pool=smoothstep(.084,.264,x)*(1.-smoothstep(.698,.814,x))*detail;
       let high=glint*(.019+.054*reflectance)*(.62+.38*N.y);
       c*=1.-(.084*ridge+exp(-17.*lip)*.138)*pool;
       c+=pool*(high+.013*pow(lip,6.))*mix(tint,vec3f(1.,.872,.521),reflectance)*lit;
       c+=edge+pow(h,72.)*.137*light+albedo*vec3f(.047,.08,.097)*rim;
     }else if(gloss==6.||gloss==12.){
       // Layered silver: dark reflected bottom, cool broad ceiling panel and
       // a narrow warm reflection that travels over each convex lamella.
       let ceiling=smoothstep(.047,.95,r.y);
       let flank=pow(1.-sat(dot(N,V)),2.);
       let band=pow(sat(1.-abs(r.y-.248+.167*r.x)),9.);
       let stripe=pow(sat(.998-abs(r.y-.73+.041*sin(2.*p.x+t))),24.);
       let warm=vec3f(1.,.584,.377)*pow(sat(dot(r,normalize(vec3f(.714,-.564,.387)))),7.);
       let sky=tint*(.29*ceiling+.391*stripe)+vec3f(.542,.684,.731)*band;
       let iridescence=.5+.5*cos(vec3f(.63,2.03,4.64)+.78*p.x+19.5*p.y+r.z*3.86);
       c*=.694+.28*iridescence;
       c+=albedo*(sky+.415*warm+.137*iridescence*flank)*lit;
       c+=vec3f(1.,.973,.885)*pow(h,119.)*.784*light;
       c+=.156*rim*tint+edge*.44;
       if(gloss==12.){
         // The rings are evaluated in each plate's local coordinates so
         // they travel with it. Suppress sub-pixel grooves at card size.
         let cell=v.uv;
         let size=sat(1.-2.82*texel);
         let x=cell.x;
         let y=cell.y*2.-1.;
         let curve=x+.217*sq(y)+.028*sin(y*5.061);
         let rimLight=sq(1.-smoothstep(.006,.15,x));
         let crescent=smoothstep(.088,.56,x)*(1.-smoothstep(.358,.879,x));
         let highlight=pow(sat(1.-abs(curve-.41+.247*r.x-.217*r.y)),8.);
         let growth=.5+.5*cos((curve+.004*cos(10.*y))*52.);
         let fibre=.5+.5*cos(77.*y+13.*curve+sin(11.*curve));
         let wash=vec3f(.773,.834,.907)+vec3f(.216,.19,.122)*cos(5.926*curve+3.522*r.z+vec3f(1.3,2.91,4.73));
         c*=mix(vec3f(1.),wash,.21+.36*crescent);
         c+=vec3f(.416,.687,.709)*albedo*(.126*highlight+.142*rimLight)*lit;
         c+=size*(growth*.057+fibre*.021-.039)*lit*(.42+.42*albedo);
         c+=vec3f(.813,.923,.994)*pow(sat(dot(H,N)+.021*(growth-.5)),104.)*.271*light*size;
       }
     }else if(gloss==5.){
       let behind=sat(dot(-N,L));
       c+=albedo*(.42*behind+.172*light)+.078*tint*rim;
       c+=.144*pow(h,38.)*tint*light;
     }else{
       let shine=pow(h,select(45.,87.,gloss==3.));
       c+=edge+shine*tint*select(.136,.72,gloss==3.)*lit;
     }
     if(gloss==0.&&p.y< -1.43){
       let sand=hash(floor(p.xz*121.+p.y*12.));
       let quartz=pow(sand,28.);
       c*=.773+.368*sand;
       c+=vec3f(.243,.275,.279)*quartz*sunSpot*light;
     }
     let depth=sat((1./v.clip.w-6.343)*.172);
     let fog=.562*depth*depth;
     let causticTint=vec3f(.13,.56,.73);
     c*=mix(vec3f(.118,.272,.381),vec3f(1.),ambient);
     let fade=1.-smoothstep(-3.949,-2.19,p.z);
     let waterHaze=mix(f.extra[2].xyz,f.extra[1].xyz,.127+.267*uv.y);
     var outColor=mix(encode(c),waterHaze,sat(fog*.697+.316*fade));
     outColor+=causticTint*sq(depth)*.036;
     if(p.z< -2.91){
       let far=skyCol(uv);
       outColor=mix(outColor,far,.94*(1.-smoothstep(-4.23,-2.916,p.z)));
     }
     return vec4f(select(outColor,encode(albedo),gloss==2.),1.);
   `,

   fx:`
     @fragment fn fx(v:Surface)->@location(0) vec4f{
       let q=2.*v.uv-1.;
       let d=length(q);
       if(v.albedo.z>0.){
         let alpha=(1.-smoothstep(.07,1.,d))*.351*v.albedo.z;
         return vec4f(vec3f(.762,.922,1.)*alpha,alpha);
       }
       let rim=smoothstep(.59,.845,d)*(1.-smoothstep(.87,1.,d));
       let hit=1.-smoothstep(.091,.33,length(q-vec2f(-.391,.435)));
       let alpha=sat((.27+.165*q.y)*rim+hit);
       return vec4f(vec3f(.78,.956,1.)*alpha,alpha);
     }
   `,
   sky:`
     return vec4f(skyCol(uv),1.);
   `

 }
};
