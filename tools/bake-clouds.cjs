// A tileable translucent cloud field sampled on a 3D sphere. The texture is
// procedural and intentionally independent of the weather card's observations.
'use strict';
const path=require('node:path'),fs=require('node:fs'),zlib=require('node:zlib');
const {sin,cos,PI,floor,max,min,pow,abs}=Math;
const W=2048,H=1024,raw=Buffer.alloc(H*(W*4+1));
const lut=new Float32Array(64*64*64);
let seed=6177;
for(let j=0;j<lut.length;j++){
  seed=(Math.imul(seed,1664525)+1013904223)>>>0;
  lut[j]=seed/4294967296
}
const n=(x,y,z)=>lut[(x&63)+64*(y&63)+4096*(z&63)];
const mix=(a,b,v)=>a+(b-a)*v;
const f=x=>x*x*(3-2*x);
function noise(x,y,z){
  const i=floor(x),j=floor(y),k=floor(z);
  const a=f(x-i),b=f(y-j),c=f(z-k);
  return mix(mix(mix(n(i,j,k),n(i+1,j,k),a),mix(n(i,j+1,k),n(i+1,j+1,k),a),b),
    mix(mix(n(i,j,k+1),n(i+1,j,k+1),a),mix(n(i,j+1,k+1),n(i+1,j+1,k+1),a),b),c)
}
for(let y=0;y<H;y++){
  const lat=(.5-(y+.5)/H)*PI;
  for(let x=0;x<W;x++){
    const lon=(x+.5)/W*2*PI;
    let px=cos(lat)*sin(lon),py=sin(lat),pz=cos(lat)*cos(lon);
    const twist=noise(4*px,6*py,5*pz)*.489-.947*py+.037*sin(6*lon+5*lat);
    const h=lat+.191*(noise(6*px,3*py,6*pz)-.5)+.051*(noise(13*px,12*py,13*pz)-.5);
    const bank=noise(7*px,8*py,7*pz);
    px=cos(h)*sin(lon+twist);py=sin(h);pz=cos(h)*cos(lon+twist);
    let amp=.34,density=0,freq=4.8;
    for(let j=0;j<8;j++){
      density+=amp*noise(px*freq,py*freq*1.952,pz*freq);
      freq*=2.078;amp*=.746
    }
    const fall=1.-.136*min(1,abs(py)**5);
    density+=.196*(bank-.5)+.019*sin(17*py);
    const alpha=f(min(1,max(0,(density*fall-.605)*3.583)));
    const off=y*(W*4+1)+x*4+1;
    raw[off]=235+alpha*20;raw[off+1]=244+alpha*11;raw[off+2]=255;raw[off+3]=Math.round(248*pow(alpha,1.03));
  }
}
function int(x){let b=Buffer.alloc(4);b.writeUInt32BE(x>>>0);return b}
function chunk(code,data){
  let d=Buffer.concat([Buffer.from(code),data]),crc=-1;
  for(let i of d){crc^=i;for(let n=0;n<8;n++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}
  return Buffer.concat([int(data.length),d,int(~crc)])
}
fs.writeFileSync(path.resolve(__dirname,'../app/src/main/assets/scenes/clouds.png'),
  Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',Buffer.concat([int(W),int(H),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',zlib.deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))]))
