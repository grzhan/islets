gpuPipelines[82]=s=>({
 shadow:896,sun:[-3.25,6.3,4.17],radius:1.97,bias:'0.0052',softShadow:68,
 ao:{radius:.321,power:2.28,size:768},
 update(extra){
   const hue=[0x8fd2da,0xffb7a1,0x9caaec,0xeab8ed][s.state.skin??[0,3,1,2,0][s.state.species||0]];
   extra.set(s.color(hue).convertLinearToSRGB().toArray());
   extra[3]=s.buddy.position.y-.254;
 },
 material:`
    let nh=sat(dot(N,H));
    let ndl=dot(N,L);
    let hemi=sat(N.y*.5+.5);
    let fill=mix(vec3f(.222,.132,.20),vec3f(.386,.442,.584),hemi);
    let key=vec3f(.893,.791,.634)*(.28+.72*light)*sat(.742*ndl+.258);
    let edge=pow(1.-sat(dot(N,V)),3.);
    let rim=sat(dot(N,normalize(vec3f(2.2,2.45,-1.3))));
    let sheen=vec3f(.74,.858,1.)*(.51*sq(rim)+edge*rim*.4);
    let bounce=vec3f(.47,.262,.129)*sat(-N.y)*(.39+.61*light);
    let R=reflect(-V,N);
    let reflected=pow(sat(dot(R,normalize(vec3f(.21,1.37,.16)))),11.);
    let accent=pow(sat(dot(R,normalize(vec3f(-.78,.83,.417)))),26.);
    let spec=pow(nh,65.)*.162+pow(nh,12.)*.064+.115*reflected+.12*accent;
    let glint=vec3f(1.,.933,.812)*spec*select(.19,.792*light+.208,gloss>.5);
    let hop=sat(1.-f.extra[0].w*2.57);
    let toes=(abs(v.world.xz)-vec2f(.393,.181))*vec2f(1.21,1.);
    let contactShade=hop*exp(-18.*dot(toes,toes))*(1.-smoothstep(.262,.296,v.world.y));
    let foot=length(vec2f(v.world.x,v.world.z*.93));
    let base=1.-.35*(1.-smoothstep(.52,1.19,foot))*(1.-smoothstep(.273,.58,v.world.y));
    let indirect=vec3f(.141,.198,.316)*edge*rim+vec3f(.106,.041,.027)*edge;
    let bounceColor=mix(vec3f(.3,.121,.126),vec3f(1.),ambient);
    let lit=albedo*(fill+key+sheen+bounce)*base+glint+indirect;
    let c=lit*bounceColor*(1.-contactShade*.51);
    return vec4f(encode(select(c,albedo,gloss==2.)),1.);
 `,
 sky:`
   let p=uv-.5;
   let hue=f.extra[0].xyz;
   var col=mix(vec3f(1.,.867,.694),hue,smoothstep(.1,.96,uv.y));
   col+=.117*exp(-3.*dot(p+vec2f(.24,-.14),p+vec2f(.24,-.14)));
   let hill=smoothstep(-.046,.046,uv.y-.197+.144*p.x*p.x);
   let ground=mix(hue,vec3f(1.,.91,.73),.32);
   let shadows=vec2f(p.x*f.clock.y*.814,uv.y-.089);
   col=mix(ground*(1.-.58*exp(-34.*dot(shadows,shadows))),col,hill);
   col-=.066*dot(p,p);
   return vec4f(col,1.);
 `
});
