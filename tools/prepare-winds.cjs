// Offline stylisation over the VTAD albedos. Use the same optional sharp
// dependency as prepare-planets.cjs. No pixel processing runs on the headset.
// The deep cloud deck is opaque so the nightside stays dark in renderers
// without a guaranteed order for concentric, translucent glTF primitives.
'use strict';
const path=require('node:path'),sharp=require('sharp');
const {PI,sin,cos,abs,sqrt,pow,max,min}=Math,tau=2*PI;
const clamp=(x,l=0,h=1)=>min(h,max(l,x));
const ease=(l,h,x)=>{const a=clamp((x-l)/(h-l));return a*a*(3-2*a)};
const dest=name=>path.join(__dirname,'planet-maps','orbit',name+'.jpg');
const fieldSeed=new Float32Array(256*256);
for(let n=0,x=33613;n<fieldSeed.length;n++){
  x=(Math.imul(x,1664525)+1013904223)>>>0;
  fieldSeed[n]=x/2147483648-1
}
function curl(u,v,bands,layers){
  const x=u*bands,y=v*layers,i=Math.floor(x),j=Math.floor(y);
  const p=(i%bands+bands)%bands,q=(p+1)%bands;
  const a=(j&255)*256,b=((j+1)&255)*256;
  const f=x-i,g=y-j,w=f*f*(3-2*f),d=g*g*(3-2*g);
  return (1-d)*((1-w)*fieldSeed[a+p]+w*fieldSeed[a+q])+
    d*((1-w)*fieldSeed[b+p]+w*fieldSeed[b+q])
}

function paint(i,u,v){
  const lat=(v-.5)*PI,polar=abs(sin(lat)),belt=cos(lat),lon=tau*u;
  const offset=cos(3*lon+3*sin(3*lat))+sin(2*lon-7*lat);
  const shear=sin(4*lat+1.61*i+.259*offset);
  let x=u+.183*shear+.016*sin(6*lon+11*lat)+i*.117;
  let y=v+.038*belt*offset*(i===1?1:.228);
  let cyclone=0;
  if(i===1){
    // The broad Y-shaped wave and swept bow at each temperate latitude
    // are most visible on the dawn side of this stylised Venus.
    x+=.71*polar+.077*sin(lon-4*polar);
    y+=.049*belt*cos(lon-8*polar)
  }else if(i===6||i===7){
    // Tighten the streamlines into a vortex and a short streak on
    // the trailing side, with periodic distance at the wrap meridian.
    const dx=(u+(i===6?.87:.23))%1-.5;
    const dy=v-(i===6?.684:.407)-.012*sin(6*lon);
    const d=sqrt(1.38*dx*dx+dy*dy),a=4.814*Math.exp(-d*d*224);
    x+=dx*(cos(a)-1)-dy*sin(a);
    y+=dy*(cos(a)-1)+dx*sin(a);
    cyclone=Math.exp(-884*d*d)
  }
  const f=curl(x,y+.23*i,9,26);
  y+=.0121*f;
  x+=.0224*f;
  const twist=curl(x,y,26,71);
  y+=.0049*twist;
  const plume=curl(x,y,49,134);
  const trace=.31*f+.282*twist+.211*plume+.132*curl(x,y,92,207)+.065*curl(x,y,177,366);
  const bands=sin(81*y+1.631*f+1.49*sin(21*lat))+.376*sin(137*y+.773*twist);
  const edge=ease(.074,.81,trace*1.65+.342*bands);
  const cap=ease(.658,.976,polar);
  const join=ease(.001,.172,belt);
  switch(i){
    case 1:{
      const cloud=.5+.5*clamp((1.221*trace+.221*bands+.127*cos(7*lon-42*polar))*join,-1,1);
      const glow=ease(.042,.94,cloud);
      return [123+137*glow,67+172*glow,29+156*glow,.67-.17*cap]
    }

    case 6:{
      const stratus=.46+.235*bands*join+.472*trace*join;
      const pole=ease(.625,.954,sin(lat));
      return [45+133*stratus+65*pole,133+104*stratus+26*pole,156+100*stratus+22*pole,
        .317+.194*edge*join+.473*cyclone]
    }
    default:{
      const cirrus=pow(edge,2.48)*join;
      const stripe=cos(23*lat+f*.42*join);
      return [24+193*cirrus,67+154*cirrus+15*stripe,151+107*cirrus+51*stripe,
        clamp(.206+.094*stripe+.457*cirrus+.582*cyclone)]
    }
  }

}
async function generate(name,i){
 const width=2048,height=1024,channels=3;
 const rgb=await sharp(dest(name)).resize(width,height).removeAlpha().raw().toBuffer();
 for(let y=0;y<height;y++)for(let x=0;x<width;x++){
   const u=((x+.5)/width+.75)%1,v=1-(y+.5)/height;
   const value=paint(i,u,v);
   const a=clamp(value[3]);
   for(let c=0;c<channels;c++){
     const k=(y*width+x)*channels+c;
     rgb[k]=clamp(Math.round(rgb[k]*(1-a)+value[c]*a),0,255)
   }
 }
 const result=await sharp(rgb,{raw:{width,height,channels}}).jpeg({quality:94,chromaSubsampling:'4:4:4'})
   .toFile(dest(name+'-weather'));
 console.log(name,result.size);
}
(async()=>{
 for(const [name,i] of [['venus',1],['uranus',6],['neptune',7]])await generate(name,i);
})().catch(e=>{console.error(e);process.exitCode=1});
