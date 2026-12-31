// The figurine and tree share two finish numbers (fur/bark, eyes/glaze).
// Tag only the figure in this shot so each surface keeps its own material.
gpuPipelines[8200]=s=>{
 s.mate.traverse(m=>{if(m.isMesh)m.userData.gpuTag=1});
 return {
   shadow:896,sun:[-3.32,6.18,4.12],radius:3.64,focus:[0,.84,0],bias:'0.0083',softShadow:55,
   ao:{radius:.224,power:2.24,size:716},
   update(extra){extra[0]=s.state.skyStyle||0},
   bindings:plantPigments(true)+homeSky(true)+islandSky(true),
   material:`
     let pet=v.params.y==1.;
     let plush=pet&&gloss==10.;
     let leaf=gloss==7.;
     let metal=gloss==3.;
     let eye=pet&&gloss==11.;
     let edge=pow(1.-sat(dot(N,V)),2.83);
     let hemi=sat(N.y*.5+.5);
     let sun=sat(.71*dot(N,L)+.29);
     let side=sat(dot(N,normalize(vec3f(1.24,1.73,-1.53))));
     let glint=pow(sat(dot(N,H)),52.);
     let ray=reflect(-V,N);
     let reflection=pow(sat(dot(ray,normalize(vec3f(-.57,1.14,.618)))),12.);
     let horizon=pow(sat(1.-abs(ray.y-.36)*1.12),17.);
     let dUV=fwidth(v.uv);
     var base=albedo;
     var shine=vec3f(0.);
     if(leaf){
       base=leafPigment(v.uv,base,.924,dUV);
       let through=sat(-dot(L,N));
       shine+=base*vec3f(1.32,1.1,.49)*(.11+through*.65)*(.34+.66*light);
       shine+=vec3f(.96,.99,.75)*(.087*edge+.17*glint+.11*reflection);
     }else if(gloss==10.&&!pet){
       base=barkPigment(v.uv,base,dUV);
     }else if(plush){
       shine+=mix(base,vec3f(.97,.806,.743),.516)*(.36*edge+.024);
     }else if(metal){
       shine+=vec3f(.97,.717,.335)*(.17*edge+.59*horizon+.82*reflection+.67*glint);
       base*=.73+.47*hemi+.31*sin(11.2*ray.y);
     }else if(eye){
       shine+=vec3f(.67,.78,1.)*(.064+edge*.78)*(.17+.66*reflection+.47*horizon);
     }else if(gloss==11.||gloss==1.){
       if(gloss==11.){base=glazePigment(v.uv,base);}
       shine+=vec3f(.896,.94,1.)*(.126*reflection+.117*horizon+.24*glint+.067*edge);
     }
     let fill=mix(vec3f(.206,.143,.186),vec3f(.374,.477,.582),hemi);
     let key=vec3f(1.12,.91,.717)*sun*(.314+.686*light);
     let rim=vec3f(.756,.881,1.)*(.39*side*side+.25*side*edge);
     let ao=mix(vec3f(.231,.121,.166),vec3f(1.),ambient);
     let lit=(base*(fill+key+rim)+shine)*ao;
     return vec4f(encode(select(lit,albedo,gloss==2.)),1.);
   `,
   sky:`return vec4f(islandSky(uv,f.clock.y,f.clock.x,f.extra[0].x),1.);`
 }
};
