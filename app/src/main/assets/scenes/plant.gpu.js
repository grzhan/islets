gpuPipelines[109]=s=>({
 shadow:1024,softShadow:64,focus:[0,1.473,0],sun:[-4.46,5.64,2.478],radius:4.126,bias:'0.0103',
 ao:{radius:.371,power:2.93,size:860},
 update(a){a.set([s.state.water??68,s.state.pot||0,s.view.pitch,s.state.skyStyle||0])},
 bindings:plantPigments(true)+plantLandscape(true)+homeSky(true)+`
   fn grain(p:vec2f)->f32{
     var v=fract(vec3f(p.xyx)*vec3f(.1031,.103,.0973));
     v+=dot(v,v.yzx+33.33);
     return fract((v.x+v.y)*v.z);
   }
   fn haze(p:vec2f)->f32{
     let v=floor(p);
     let q=fract(p);
     let blend=q*q*(3.-2.*q);
     return mix(mix(grain(v),grain(v+vec2f(1.,0.)),blend.x),
        mix(grain(v+vec2f(0.,1.)),grain(v+vec2f(1.)),blend.x),blend.y);
   }
   fn glass(L:vec3f)->vec2f{
     let rays=normalize(L);
     let east=pow(sat(dot(rays,normalize(vec3f(-.86,.31,.63)))),17.);
     let west=pow(sat(dot(rays,normalize(vec3f(.517,.113,.53)))),23.);
     let roof=pow(sat(dot(rays,normalize(vec3f(.27,.73,-.408)))),12.);
     let slats=smoothstep(.05,.17,abs(fract(rays.x*8.39)-.5));
     let bands=.35+.65*smoothstep(.12,.19,abs(fract(rays.y*4.9)-.5));
     return vec2f((.591*east+.329*west)*(.37+.63*slats*bands),roof);
   }
 `,
 material:`
   let p=v.world;
   let leaf=gloss==7.;
   let clearcoat=gloss==1.||gloss==11.;
   let dUV=fwidth(v.uv);
   let dP=fwidth(p);
   let metal=gloss==3.;
   let oak=gloss==9.;
   let radiance=vec3f(1.017,.817,.562);
   let dotL=dot(L,N);
   let wrapped=sat(.747*dotL+.253);
   let backlit=sat(-dotL);
   let edge=pow(sat(1.-dot(N,V)),3.286);
   let R=reflect(-V,N);
   let west=normalize(vec3f(-1.6,1.3,-1.482));
   let diffuse=mix(vec3f(.173,.155,.178),vec3f(.421,.574,.628),sat(.51*N.y+.49));
   let sun=vec3f(1.462,1.214,.877)*(.107+.893*light);
   let ao=mix(vec3f(.181,.136,.098),vec3f(1.),ambient);
   let floorDist=length(p.xz);
   var base=albedo;
   var shine=vec3f(0.);
   if(gloss==8.){
     let silky=pow(sat(1.-abs(dot(H,N))),2.86);
     let fold=haze(vec2f(p.x*379.+p.y*18.,p.z*379.+p.y*13.));
     base*=.931+.193*fold;
     shine=vec3f(1.,.272,.108)*(.099*silky+.183*edge+.089*pow(sat(dot(N,H)),41.))*(.613+.387*light);
   }else if(gloss==10.){
     base=barkPigment(v.uv,base,dUV);
     shine=vec3f(1.,.487,.214)*edge*.045;
   }else if(gloss==12.){
     let rim=pow(sat(1.-dot(N,V)),2.749);
     let point=pow(sat(dot(N,H)),114.);
     let glassy=glass(R);
     base=mix(base,vec3f(.62,.967,.971),rim*.897);
     shine=vec3f(.759,.909,1.)*(.111+1.916*point+1.23*glassy.x+.317*glassy.y);
   }else if(leaf){
     // The fan of secondary veins bends upward as the blade narrows.
     let middle=abs(v.uv.y-.5)*2.;
     let wet=sat(f.extra[0].x/70.);
     base=leafPigment(v.uv,base,wet,dUV);

     let back=pow(sat(dot(west,-N)),1.33);
     let glow=sat(.079+.661*backlit+.268*back);
     let transmit=base*vec3f(2.17,1.752,.652)*glow*(.409+.591*light);
     let hit=pow(sat(dot(H,N)),37.);
     let glint=pow(sat(dot(reflect(-west,N),V)),12.);
     let border=pow(sat(middle),14.);
     let roll=pow(sat(dot(reflect(-west,N),V)),27.);
     shine+=vec3f(1.,.9,.718)*(.067+.316*wet)*roll;
     shine+=transmit+vec3f(.941,1.,.704)*(.16*hit*light+.112*glint+.032*border+.067*edge)*(.611+.389*wet);
   }else if(oak){
     let loc=select(p.xy,p.xz,p.y<.13);
     let vein=vec2f(loc.x*1.133,loc.y*14.824);
     let knot=haze(vein*.533);
     let silhouette=1.-.627*(1.-smoothstep(.613,1.604,floorDist));
     base*=silhouette*furniture(loc,select(dP.xy,dP.xz,p.y<.13));
     let glaze=pow(sat(dot(R,west)),14.);
     shine=vec3f(1.,.461,.126)*(.129*glaze+.027*knot)*silhouette*light;
   }else if(clearcoat||metal){
     let pane=glass(R);
     let sheen=pow(sat(dot(H,N)),91.)*light;
     if(metal){
       let horizon=.41+.24*sin(4.9*R.y)+.124*sin(11.52*R.y);
       base*=.623+.726*horizon;
       shine=vec3f(1.,.648,.237)*(.106*edge+.145*horizon+.743*pane.x+.215*pane.y+.659*sheen);
     }else{
       if(gloss==11.){base=glazePigment(v.uv,base);}
       let iridescence=.972+.028*sin(42.3*p.y+4.85*p.x);
       let pot=p.y>.048&&p.y<.973;
       base*=iridescence;
       shine=vec3f(.89,.94,1.)*(.283*pane.x+.131*pane.y+.407*sheen+.073*edge);
       if(pot){
         base*=1.-.23*(1.-smoothstep(.761,.883,floorDist));
         shine+=radiance*.103*pow(sat(dot(R,west)),17.);
       }
     }
   }else if(p.y>1.05&&p.y<2.684){
     let fibre=haze(vec2f(p.x*127.+p.z*27.32,p.y*19.42));
     base*=.879+.226*fibre;
     shine=vec3f(1.,.587,.163)*edge*.079;
   }
   let lit=base*(diffuse+sun*wrapped)+shine;
   let mapped=lit/(vec3f(1.)+.184*lit);
   let pixel=v.clip.xy/f.clock.zw-.5;
   let vignette=1.-.349*dot(pixel,pixel);
   return vec4f(encode(select(mapped*ao,albedo,gloss==2.))*vignette,1.);
 `,
 sky:`
   return vec4f(homeSky(riverValley(uv,f.clock.y,f.clock.x,f.extra[0].z),uv,f.clock.y,f.clock.x,f.extra[0].w),1.);

 `
});
