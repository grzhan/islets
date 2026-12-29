
gpuPipelines[109]=s=>({
 shadow:1024,focus:[0,1.24,0],sun:[-4.1,5.4,2.36],radius:4.43,bias:'0.0126',
 material:`
   let clearcoat=gloss==1.;
   let gold=gloss==3.;
   let backlit=sat(-dot(N,L));
   let foliage=step(v.world.y,5.)*smoothstep(1.63,2.33,v.world.y)*smoothstep(.018,.161,albedo.g-albedo.r);
   let wrapped=sat(.698*dot(N,L)+.302);
   let hemi=mix(vec3f(.261,.173,.124),vec3f(.347,.481,.527),sat(N.y*.5+.5));
   let scatter=vec3f(1.12,1.006,.28)*(backlit*.45+.22)*foliage;
   let power=select(19.,74.,clearcoat||gold);
   let highlight=pow(sat(dot(N,H)),power)*select(.036,.418,clearcoat||gold);
   let rim=pow(1.-sat(dot(N,V)),3.)*sat(dot(N,normalize(vec3f(-2.,2.,-1.))));
   let goldEdge=select(vec3f(.081,.147,.104),vec3f(1.16,.822,.192),gold);
   let up=sat(N.y);
   let window=pow(sat(dot(reflect(-V,N),normalize(vec3f(.51,.46,1.)))),148.);
   let key=vec3f(1.39,1.07,.781)*(.172+.828*light)*wrapped;
   let dist=length(v.world.xz);
   let shadow=1.-.46*(1.-smoothstep(.51,1.03,dist))*(1.-smoothstep(.012,.21,v.world.y));
   let coat=select(0.,.32,clearcoat||gold);
   let col=albedo*(hemi+key+scatter)*shadow+goldEdge*rim+(highlight*light+window*coat)*vec3f(1.,.92,.81);
   return vec4f(encode(select(col,albedo,gloss==2.)),1.);
 `,
 sky:`
   let p=uv-.5;
   let t=f.clock.x*.39;
   var wall=mix(vec3f(.973,.826,.61),vec3f(.475,.67,.625),smoothstep(.16,1.,uv.y));
   let sun=length(vec2f((p.x+.312)*f.clock.y,p.y-.108));
   wall+=vec3f(.36,.212,.065)*exp(-1.82*sun);
   wall=mix(wall,vec3f(1.,.967,.787),1.-smoothstep(.151,.155,sun));
   for(var i=0;i<3;i++){
     let j=f32(i);
     let h=.287-.087*j+.074*sin(11.*p.x+j)+.069*cos(p.x*15.+j*3.)+.021*sin(p.x*37.+j);
     wall=mix(wall,vec3f(.173,.425,.381)+(.162-.034*j),.29*(1.-smoothstep(h-.017,h+.016,uv.y)));
   }
   let side=abs(p.x);
   wall*=.96-.24*smoothstep(.454,.49,side);
   let flare=sin(uv.x*84.+sin(uv.y*3.+t*.2));
   wall+=.018*max(0.,flare)*uv.y;
   return vec4f(wall,1.);
 `
});
