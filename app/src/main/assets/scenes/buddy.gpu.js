gpuPipelines[82]=s=>({
 shadow:896,sun:[-3.25,6.3,4.17],radius:1.97,bias:'0.0052',softShadow:68,
 ao:{radius:.321,power:2.28,size:768},
 update(extra){
   const hue=[0x8fd2da,0xffb7a1,0x9caaec,0xeab8ed][s.state.skin??[0,3,1,2,0][s.state.species||0]];
   extra.set(s.color(hue).convertLinearToSRGB().toArray());
   extra[3]=s.buddy.position.y-.254;
   extra[4]=s.state.skyStyle||0;
   extra[5]=s.hatching?.age??-1;
 },
 geometry:homeSky(true)+(s.hatching?hatchSky(true):'')+`
   fn seed2(st:vec2f)->f32{
     var p=fract(st.xyx*vec3f(.1031,.1030,.0973));
     p+=dot(p,p.yzx+33.33);
     return fract((p.x+p.y)*p.z);
   }
   fn nap(st:vec2f)->f32{
     let cell=floor(st);
     let q=fract(st);
     let a=q*q*(3.-2.*q);
     return mix(mix(seed2(cell),seed2(cell+vec2f(1.,0.)),a.x),
                mix(seed2(cell+vec2f(0.,1.)),seed2(cell+vec2f(1.)),a.x),a.y);
   }
 `,
 material:`
    let nh=sat(dot(N,H));
    let ndl=dot(N,L);
    let facing=sat(dot(N,V));
    let hemi=sat(N.y*.5+.5);
    let plush=gloss==10.;
    let fill=mix(vec3f(.227,.154,.218),vec3f(.398,.458,.591),hemi);
    // A broad bounce at the cheeks and more directional highlights
    // on polished shell, glossy eyes and metal than on the short pile.
    let diffuse=mix(sat(.742*ndl+.258),sat(.63*ndl+.37),select(0.,1.,plush));
    let direct=mix(select(.32,.486,plush),1.,light);
    let key=vec3f(.941,.813,.671)*direct*diffuse;
    let edge=pow(1.-facing,3.);
    let rim=sat(dot(N,normalize(vec3f(2.2,2.45,-1.3))));
    let sheen=vec3f(.74,.858,1.)*(.51*sq(rim)+edge*rim*.4);
    let bounce=vec3f(.45,.236,.137)*sat(-N.y)*(.39+.61*light);
    let R=reflect(-V,N);
    let reflected=pow(sat(dot(R,normalize(vec3f(.21,1.37,.16)))),11.);
    let accent=pow(sat(dot(R,normalize(vec3f(-.78,.83,.417)))),26.);
    let spec=pow(nh,65.)*.141+pow(nh,12.)*.057+.095*reflected+.1*accent;
    let glint=vec3f(1.,.933,.812)*spec*select(.16,.792*light+.208,gloss>.5&&!plush);
    let hop=sat(1.-f.extra[0].w*2.57);
    let toes=(abs(v.world.xz)-vec2f(.393,.181))*vec2f(1.21,1.);
    let contactShade=hop*exp(-18.*dot(toes,toes))*(1.-smoothstep(.262,.296,v.world.y));
    let foot=length(vec2f(v.world.x,v.world.z*.93));
    let base=1.-.35*(1.-smoothstep(.52,1.19,foot))*(1.-smoothstep(.273,.58,v.world.y));
    let indirect=vec3f(.141,.198,.316)*edge*rim+vec3f(.106,.041,.027)*edge;
    let bounceColor=mix(vec3f(.354,.161,.184),vec3f(1.),ambient);
    var lit=albedo*(fill+key+sheen+bounce)*base+glint+indirect;
    // Keep the fibre directions on the surface. Reduce their contrast
    // across a subpixel footprint to avoid shimmer on mobile displays.
    let uv=v.uv*vec2f(776.,343.);
    let span=max(length(dpdx(uv)),length(dpdy(uv)));
    if(plush){
      let texel=uv+vec2f(.27*uv.y,0.);
      let flock=nap(texel)-.5;
      let weave=nap(vec2f(texel.x*.531,texel.y*.754))-.5;
      let threads=flock*.187*(1.-smoothstep(.85,2.61,span))+weave*.082*(1.-smoothstep(1.43,4.36,span));
      let velvet=pow(1.-facing,2.41)*(.33+.62*rim+.25*diffuse);
      lit+=lit*threads+mix(albedo,vec3f(.94,.806,.784),.427)*(.36*velvet+.026*light);
    }
    if(gloss==11.){
      // A soft window on the cornea moves with the viewer. The catch
      // lights are modeled on the eye so they also survive grazing angles.
      let reflection=reflect(-V,N);
      let edgeFresnel=.034+.68*pow(1.-facing,4.);
      let pane=pow(sat(dot(reflection,normalize(vec3f(-.48,.85,.463)))),16.);
      let horizon=pow(sat(1.-abs(reflection.y-.41)*1.19),17.);
      let lensLight=vec3f(.52,.77,1.)*(.7*pane+.23*horizon+.136*hemi);
      lit=albedo*(fill+.77*key+vec3f(.176,.102,.146))+glint*.626+edgeFresnel*lensLight;
    }
    if(gloss==3.){
      let line=pow(sat(1.-abs(R.y-.441)*1.33),7.);
      lit=mix(lit,albedo*(.34+.66*hemi+1.45*line+accent*1.7)+glint*1.51,.46);
    }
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
   col=homeSky(col,uv,f.clock.y,f.clock.x,f.extra[1].x);
   ${s.hatching?'col=hatchSky(col,uv,f.clock.y,f.extra[1].y);':''}
   return vec4f(col,1.);
 `
});
