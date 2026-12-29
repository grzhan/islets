// A single-eye photographic backdrop for the *browser* only.
// The native models remain freestanding and transparent in Shared Space.
(function(){
  const original=studio;
  const colors={
    111:[0x121421,0x483034,0x261b1a,0x120f17],
    112:[0x091a2a,0x22546c,0x133845,0x071017],
    113:[0x8b9896,0xe9e6d9,0xdbd7c6,0x7e8383],
    114:[0x020718,0x112a47,0x0d1935,0x030513],
    115:[0x15405e,0x53839a,0x355b6c,0x0e2535],
    116:[0x030719,0x132441,0x0b1427,0x030414],
    117:[0xb9cce4,0xfff1e9,0xffefe5,0xd5b9c1],
    118:[0x396683,0xa4e1ea,0x86bccb,0x406f82]
  };
  const night=[0x050a1a,0x253d5e,0x1b2d4d,0x040d1b];
  studio=function(T,id,vol,initial){
    const s=original(T,id,vol,initial);
    if(!vol)return s;
    const shades=colors[id];
    if(id===113&&initial.season===3)shades.splice(0,4,0x667c92,0xd9e1e9,0xafbfd0,0x637487);
    const ink=hex=>new T.Color(hex).convertLinearToSRGB();
    const t={aspect:{value:1},dusk:{value:0},speckle:{value:id===114||id===116?1:0},warm:{value:id===111?1:0}};
    for(let i=0;i<4;i++){t['c'+i]={value:ink(shades[i])};t['n'+i]={value:ink(night[i])}}
    const vs='varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,1.,1.);}';
    const fs=`
      varying vec2 vUv;
      uniform float aspect,dusk,speckle,warm;
      uniform vec3 c0,c1,c2,c3,n0,n1,n2,n3;
      float hash(vec2 u){vec3 p=fract(u.xyx*vec3(.4173,.3169,.4071));p+=dot(p,p.yzx+17.43);return fract((p.x+p.y)*p.z);}
      void main(){
        vec2 p=(vUv-.5)*vec2(aspect,1.);
        float f=clamp(1.-length((p-vec2(-.09,.016))*vec2(.914,1.14)),0.,1.);
        vec3 col=mix(mix(c3,n3,dusk),mix(c0,n0,dusk),vUv.y);
        col=mix(col,mix(c1,n1,dusk),smoothstep(-.154,.966,f));
        float rim=smoothstep(-.49,-.174,p.y);
        col=mix(mix(mix(c3,n3,dusk),mix(c2,n2,dusk),clamp(.891-.514*p.x*p.x,0.,1.)),col,rim);
        if(warm>.5)col+=vec3(.354,.109,.018)*exp(-4.0*length(vec2(p.x,p.y+.09)));
        if(speckle+dusk>0.){
          vec2 cell=p*74.;
          float n=hash(floor(cell)),lum=smoothstep(.964,1.,n);
          float q=length(fract(cell)-.5-.32*vec2(hash(floor(cell)+9.)-.5,hash(floor(cell)+23.)-.5));
          col+=vec3(.62,.781,1.)*lum*(1.-smoothstep(.014,.101,q))*(.35+.366*vUv.y);
        }
        col+=.012*(hash(gl_FragCoord.xy)-.5);
        gl_FragColor=vec4(col,1.);
      }
    `;
    const m=s.shader(s.scene,new T.PlaneGeometry(2,2),vs,fs,t,{depthTest:false,depthWrite:false});
    m.renderOrder=-500;m.frustumCulled=false;
    const draw=s.draw;
    s.draw=function(...args){
      t.aspect.value=s.view.aspect;
      t.dusk.value=s.state.night?1:0;
      draw.apply(s,args)
    };
    return s
  }
})();
