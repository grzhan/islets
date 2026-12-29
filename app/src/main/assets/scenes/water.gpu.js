
// The water and fish share the same animation clock. The entire bubble
// column is a single draw. Light caustics are projected onto the actual mesh.
gpuPipelines[74]=gpuPipelines[110]=s=>{
 const {T,scene,water}=s;
 const dragon=s.id===110;
 const xyz=[],uv=[],idx=[],attributes=[];
 for(const {x,y,z,v,r} of water.bubbles){
   const base=xyz.length/3;
   for(const corner of [[0,0],[0,1],[1,1],[1,0]]){
     xyz.push(x,y,z);uv.push(...corner);attributes.push(v,r,0)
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
 if(dragon)for(const m of water.fish[0].g.children)if(m.userData.baked)m.userData.gpuTag=4;
 return {
   shadow:768,focus:[0,-.17,0],sun:[-2.8,7.39,2.39],radius:5.98,bias:'0.018',
   update(a) {
     const {uT,bed,tint,sky}=water.uniforms;
     a.set([uT.value,dragon?1:0,0,0]);
     for(const [i,c] of [sky,bed,tint].entries())a.set(c.value.toArray(),4+i*4)
   },
   deform:`
     let t=f.extra[0].x;
     if(ob.params.y==6.){
       let z=fract(p.y+t*v.color.x);
       let rad=v.color.y*(.68+z*.71);
       p.x+=.123*sin(8.*z+t*.89+p.x*3.8);
       p.y=-1.69+z*3.93;
       p+=vec3f(rad*(v.uv*2.-1.),0.);
     }else if(ob.params.y==4.){
       p.z+=sin(t*3.19+p.x*7.8)*smoothstep(0.,.48,-p.x)*.082;
     }
   `,
   material:`
     let t=f.extra[0].x*.56;
     let p=v.world;
     let z=vec2f(p.x+p.y*.65,p.z+p.y*.34)*4.2;
     let pattern=sin(z.x+.93*cos(z.y+t))+sin(z.y-.8*sin(z.x+t))+cos(z.x*.72+z.y*.7+t);
     let fleck=exp(-4.*abs(pattern-.73));
     let shine=pow(sat(dot(N,H)),select(34.,54.,gloss==3.));
     let rim=pow(1.-sat(dot(V,N)),3.);
     let lightT=f.extra[3].xyz;
     let intensity=sat(N.y*.36+.51);
     let hemi=mix(vec3f(.196,.251,.37),vec3f(.54,.65,.69),intensity);
     let sun=vec3f(.98,1.13,1.16)*sat(dot(L,N)*.87+.182)*(.29+.71*light);
     let ripple=lightT*(.45+.37*light)*fleck*sat(N.y+.244);
     let edge=(.056+.48*sat(N.y))*rim*lightT;
     let pearl=lightT*shine*select(.16,.665,gloss==3.)*(.3+.7*light);
     let ambientShadow=mix(.72,1.,smoothstep(-1.874,-1.41,p.y))*(.77+.23*light);
     let scatter=(1.-smoothstep(-3.,.03,p.z))*.29;
     let surface=albedo*(sun+hemi+ripple)*ambientShadow+edge+pearl;
     let c=mix(encode(surface),mix(f.extra[2].xyz,f.extra[1].xyz,.47),scatter);
     return vec4f(select(c,encode(albedo),gloss==2.),1.);
   `,
   fx:`
     @fragment fn fx(v:Surface)->@location(0) vec4f{
       let q=2.*v.uv-1.;
       let d=length(q);
       let rim=smoothstep(.59,.845,d)*(1.-smoothstep(.87,1.,d));
       let hit=1.-smoothstep(.091,.33,length(q-vec2f(-.391,.435)));
       let alpha=sat(.46*rim+hit);
       return vec4f(vec3f(.78,.956,1.)*alpha,alpha);
     }
   `,
   sky:`
     let top=f.extra[1].xyz;let bed=f.extra[2].xyz;let tint=f.extra[3].xyz;
     let t=f.extra[0].x*.37;
     let p=(uv-.5)*vec2f(f.clock.y*.5,1.);
     let v=1.-uv.y;
     let u=p.x-.26*v-.084*sin(t*.46)-.17;
     let edge=1.-smoothstep(.23,.87,abs(p.x));
     let n=.5+.5*sin(35.*u+t+.9*sin(u*59.-t));
     let r=.5+.5*sin(u*13.+sin(t*1.1-27.*u)+.11*sin(90.*u-t));
     let h=.5+.5*sin(88.*u+.84*t+1.2*sin(30.*u-t*.9));
     let sun=exp(-2.8*length(vec2f(u+.31,v*1.36)));
     var col=mix(bed,top,.1*edge+.88*(1.-v)*(.54+.46*edge));
     col+=tint*sun*(.57+.28*r+.27*pow(h,4.));
     col+=tint*pow(1.-v*.96,1.4)*(.12*r+.048*h+.055*n+.023*sin(u*102.+t));
     let a=vec2f(p.x*f.clock.y*12.,.95/(v+.035));
     let b=.36*a.yx+vec2f(t,-t);
     let wave=sin(a.x+.7*sin(a.y-t)+sin(b.x+b.y))+cos(a.y+sin(.8*a.x-t*.7))+sin(1.67*a.x+sin(a.y*1.1+t));
     col+=tint*exp(-9.*v)*(.24+.4*exp(-3.*abs(wave)));
     let ridge=.10+.028*sin(p.x*13.)+.015*sin(p.x*41.+.4)+.027*cos(22.*p.x+2.1)+.8*p.x*p.x;
     col=mix(col,bed,.46*(1.-smoothstep(ridge-.02,ridge+.023,uv.y)));
     return vec4f(col,1.);
   `
 }
};
