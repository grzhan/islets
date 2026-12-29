gpuPipelines[109]=s=>({
 shadow:1024,softShadow:64,focus:[0,1.473,0],sun:[-4.46,5.64,2.478],radius:4.126,bias:'0.0103',
 ao:{radius:.371,power:2.93,size:860},
 update(a){a.set([s.state.water??68,s.state.pot||0,0,0])},
 bindings:`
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
   let clearcoat=gloss==1.;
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
   if(leaf){
     // The fan of secondary veins bends upward as the blade narrows.
     let middle=abs(v.uv.y-.5)*2.;
     let u=v.uv.x;
     let q=fract((u-middle*.137-.052*middle*middle)*9.61+.124*sin(5.*u));
     let line=1.-smoothstep(.003,.082,abs(q-.5));
     let vein=line*sat(1.-middle*.981)*smoothstep(.027,.217,u);
     let grain=haze(v.uv*vec2f(96.,24.))-.5;
     base*=vec3f(1.)+vec3f(.459,.337,.121)*vein+.147*grain;
     let back=pow(sat(dot(west,-N)),1.33);
     let glow=sat(.079+.661*backlit+.268*back);
     let transmit=base*vec3f(2.17,1.752,.652)*glow*(.409+.591*light);
     let hit=pow(sat(dot(H,N)),37.);
     let glint=pow(sat(dot(reflect(-west,N),V)),12.);
     let border=pow(sat(middle),14.);
     let wet=sat(f.extra[0].x/70.);
     base=mix(base*vec3f(1.41,.924,.469),base,wet);
     shine=transmit+vec3f(.941,1.,.704)*(.16*hit*light+.112*glint+.032*border+.067*edge)*(.611+.389*wet);
   }else if(oak){
     let loc=select(p.xy,p.xz,p.y<.13);
     let vein=vec2f(loc.x*1.133,loc.y*14.824);
     let knot=haze(vein*.533);
     let short=haze(vein*vec2f(1.642,8.97)+knot*1.425);
     let wave=sin(37.92*vein.y+6.852*knot+7.176*short);
     let silhouette=1.-.623*(1.-smoothstep(.617,1.624,floorDist));
     base*=silhouette*(.493+.342*knot+.236*short+.073*wave);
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
       let iridescence=.92+.08*sin(42.3*p.y+4.85*p.x);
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
   // A warm ink wash in the distance. Defocus keeps the leaves sharp.
   let p=(uv-.5)*vec2f(f.clock.y,1.);
   let t=f.clock.x*.079;
   var wall=mix(vec3f(1.,.919,.73),vec3f(.294,.591,.641),smoothstep(-.209,.562,p.y));
   let star=length(p+vec2f(min(.616,f.clock.y*.348),-.214));
   wall+=vec3f(.511,.317,.131)*exp(-4.1*star);
   wall=mix(wall,vec3f(1.,.987,.852),1.-smoothstep(.074,.082,star));
   for(var j=0;j<5;j++){
     let i=f32(j);
     let x=p.x*1.769+2.123*i;
     let wash=haze(vec2f(6.*x,2.15*i));
     let h=-.014-.061*i+.097*sin(4.7*x+i)+.063*cos(x*7.66+i*3.)+.017*sin(x*19.+i)+.063*(wash-.38);
     let ink=mix(vec3f(.111,.396,.428),vec3f(.776,.763,.604),.7-.14*i+.107*wash);
     wall=mix(wall,ink,(.517+.077*i)*(1.-smoothstep(h-.021,h+.017,p.y)));
     wall+=vec3f(.093,.072,.041)*exp(-12.7*abs(h-p.y))*(1.-sin(6.*x+t)*.5);
   }
   let mist=haze(p*vec2f(2.6,15.1)+vec2f(t*.29,0.));
   wall+=vec3f(.045,.043,.041)*mist;
   let sunray=max(0.,sin(21.*p.x+5.71*p.y+2.13*mist+t*.41));
   wall+=.012*sunray;
   let v=uv-.5;
   wall*=1.-.227*dot(v,v);
   return vec4f(wall,1.);
 `
});
