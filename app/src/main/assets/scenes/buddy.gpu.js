
gpuPipelines[82]=s=>({
 shadow:768,sun:[-3.44,6,4],radius:2.18,
 update(extra){
   const hue=[0x86ced7,0xf8ab98,0x9ea8ee,0xeab2da][s.state.skin??[0,3,1,2,0][s.state.species||0]];
   extra.set(s.color(hue).convertLinearToSRGB().toArray());
 },
 material:`
    let glossDot=max(dot(N,H),0.);
    let ndl=dot(N,L);
    let hemi=sat(N.y*.5+.5);
    let fill=mix(vec3f(.294,.182,.203),vec3f(.457,.499,.576),hemi);
    let key=vec3f(.93,.864,.735)*(.18+.82*light)*sat(.77*ndl+.23);
    let edge=pow(1.-max(0.,dot(N,V)),3.);
    let rim=sat(dot(N,normalize(vec3f(2.2,2.45,-1.3))));
    let sheen=vec3f(.75,.898,1.)*(.38*sq(rim)+edge*rim*.4);
    let bounce=vec3f(.38,.243,.147)*sat(-N.y)*(.4+.6*light);
    let shine=pow(glossDot,61.)*.166+pow(glossDot,12.)*.077;
    let highlight=select(vec3f(shine*.133),vec3f(shine)*light,gloss>.5);
    let foot=length(vec2f(v.world.x,v.world.z*.93));
    let ao=1.-.37*(1.-smoothstep(.52,1.19,foot))*(1.-smoothstep(.273,.58,v.world.y));
    let c=albedo*(fill+key+sheen+bounce)*ao+highlight+vec3f(.155,.233,.334)*edge*rim;
    return vec4f(encode(select(c,albedo,gloss==2.)),1.);
 `,
 sky:`
   let p=uv-.5;
   let hue=f.extra[0].xyz;
   var col=mix(vec3f(1.,.867,.694),hue,smoothstep(.1,.96,uv.y));
   col+=.132*exp(-3.*dot(p+vec2f(.24,-.14),p+vec2f(.24,-.14)));
   let hill=smoothstep(-.001,.001,uv.y-.21+.144*p.x*p.x);
   let ground=mix(hue,vec3f(1.,.91,.73),.32);
   col=mix(ground*(1.-.53*exp(-34.*dot(vec2f(p.x*.75,uv.y),vec2f(p.x*.75,uv.y)))),col,hill);
   return vec4f(col,1.);
 `
});
