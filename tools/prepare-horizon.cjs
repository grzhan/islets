// Rebuild the 360-degree horizon for the star chart. Optional dependency:
// sharp, used only for the final downsample and encoding. Everything visible
// here is generated from a radial height field, never from a photo.
'use strict';
const path=require('node:path'),sharp=require('sharp');
const {sin,cos,abs,max,min,floor,sqrt,PI,exp,pow,round}=Math;
const sat=t=>max(0,min(t,1));
const step=(a,b,t)=>{const v=sat((t-a)/(b-a));return v*v*(3-2*v)};
const mix=(a,b,u)=>a+(b-a)*u;
const tau=2*PI;
let state=997532;
const noise=()=>(state=(Math.imul(state,1664525)+1013904223)>>>0)/4294967296;
const table=Float32Array.from({length:512*512},()=>noise()*2-1);
function field(x,y){
 const i=floor(x),j=floor(y);
 x-=i;y-=j;x=x*x*(3-2*x);y=y*y*(3-2*y);
 const a=(i&511)*512,b=((i+1)&511)*512,s=j&511,t=(j+1)&511;
 return mix(mix(table[a+s],table[b+s],x),mix(table[a+t],table[b+t],x),y)
}
function ridge(x,y){
 let v=0,w=.53;
 for(let i=0;i<6;i++){
   const z=field(x,y);
   v+=w*(1.-abs(z));
   const u=1.79*x+1.24*y+7.432;
   y=1.79*y-1.24*x-13.323;
   x=u;w*=.497
 }
 return v
}
const W=8192,H=1024,L=1144,scale=H/.756,water=4.46;
const far=49,near=3.9;
// Uniform pixel spacing in inverse range, denser near the eye.
const range=Float64Array.from({length:L},(_,i)=>far/(1+(far/near-1)*pow(i/(L-1),1.88)));
const raw=new Uint8ClampedArray(W*H*3),waves=new Uint16Array(W*H);
const mirror=new Uint8ClampedArray(W*H*3);
const mount=new Float32Array(W*L);
const shore=new Float32Array(W);
function build(){
 for(let i=0;i<W;i++){
   const a=tau*(i/W-.5),S=sin(a),C=cos(a);
   const distant=42+1.4*sin(7*a)+1.8*sin(3*a+.321);
   const middle=28+3.3*cos(4*a)+1.116*cos(11*a-.18);
   const front=18+.851*sin(5*a)+1.27*sin(3*a+1.);
   const coast=12.6+1.99*sin(4*a+.4)+1.241*cos(8*a+1.7)+.43*field(S*9,C*9);
   shore[i]=coast;
   const timber=6.81+.45*sin(9*a+1.)+.5*cos(3*a);
   const shoreHill=-3.11+.867*cos(4*a+.821)+.741*sin(3*a-.311);
   for(let j=0;j<L;j++){
     const r=range[j],x=r*S,z=r*C;
     const mass=field(.19*x+37,.19*z+7);
     const h=field(.411*x+.29*mass,.411*z+1.69*mass);
     let y;
     if(r>21.2){
       const y0=-2.62+.541*mass+.681*cos(a*5)-.722*abs(distant-r-.712*h);
       const y1=-2.748+1.62*mass+.597*sin(7*a+.29)-.452*abs(middle-r-1.33*h);
       const rough=ridge(.493*x+1.67*mass,.493*z+.761*h);
       y=max(y0,y1)+1.78*(rough-.591)+h*.533;
       y=max(y,-4.289+.191*mass+.048*h)
     }else if(r>9.22){
       const d=field(x*1.622,z*1.622),e=field(x*5.77,z*5.77);
       const h0=-3.885+.134*d+.079*e+.247*h+.254*mass;
       const hill=max(.034,.901+.658*mass+.571*sin(a*6+.62)-.213*abs(r-front-1.32*h));
       y=h0+hill-.118*max(0,r-19.45);
       const beach=-water+.45*(r-coast)+.036*d+.017*e;
       y=min(y,beach)
     }else{
       const needles=.11*field(3.61*x,z*3.61)+.054*field(9*x,z*9);
       y=shoreHill+.441*h+.237*mass+needles-.672*abs(timber-r-.78*mass)-1.03*max(0,r-8.12)
     }
     if(r>coast+1.64)y=max(y,-4.137+.202*mass+.062*h);
     mount[i*L+j]=min(-.489,y)
   }
 }
}
function fill(buffer,x,y,q0,q1,r,g,b){
 const lo=max(0,round(q0*scale)),hi=min(H,round(q1*scale));
 for(let p=lo;p<hi;p++){
   const k=(p*W+x)*3;
   buffer[k]=r;buffer[k+1]=g;buffer[k+2]=b;
   if(buffer===raw)waves[k/3]=y
 }
}
function landscape(){
 for(let x=0;x<W;x++){
   const a=tau*(x/W-.5),cosL=cos(a-.86),sinL=sin(a-.86);
   const fog=15*pow(.5+.5*cos(a*5+1.83),2);
   const alt=x*L,prev=((x+W-1)%W)*L,next=((x+1)%W)*L;
   let q0=0,p0=0;
   for(let j=0;j<L;j++){
     const r=range[j],y=mount[alt+j],isLake=y<=-water;
     const q=min(water,-y)/r,p=(2*water+max(y,-water))/r;
     if(j===0){q0=q;p0=p;continue}
     if(!isLake && (q>q0||p>p0)){
       const r0=range[j-1];
       const hr=(mount[alt+j-1]-y)/(r0-r);
       const ht=(mount[next+j]-mount[prev+j])/(2*tau*r/W);
       const norm=1/sqrt(1+hr*hr+ht*ht);
       const light=sat((.26-cosL*hr*.914+sinL*ht*.914)*norm);
       let R,G,B;
       if(r>21.2){
         const stratum=step(22,41,r);
         const cover=step(-3.4,-1.83,y+.401*norm-.422*abs(hr));
         const cap=.531*pow(light,.817)+.469*norm;
         const frost=cover*(.158+.842*cap)*step(.214,.514,norm);
         const air=step(.135,.02,q)*.4+stratum*.516;
         const haze=18*step(-2.77,-4.53,y);
         R=26+19*light+63*frost+29*air+haze+.67*fog;
         G=39+21*light+66*frost+28*air+haze+.38*fog;
         B=65+28*light+69*frost+34*air+haze+.117*fog
       }else if(r>9.22){
         const layer=step(10.34,21.3,r),perch=step(-3.48,-4.277,y);
         R=8+11*layer+11*light+13*perch+fog*.225;
         G=17+18*layer+12*light+17*perch;
         B=31+25*layer+19*light+23*perch
       }else{
         const near=step(4.4,8.42,r);
         R=3+6.1*near+2.1*light;
         G=6+7.1*near+4.3*light;
         B=14+12.6*near+6.7*light
       }
       if(q>q0)fill(raw,x,j+2,q0,q,R,G,B);
       if(p>p0&&r>9.22)fill(mirror,x,0,p0,p,R,G,B)
     }else if(isLake&&q>q0)fill(raw,x,1,q0,q,0,0,0);
     p0=p;q0=q
   }
 }
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){
   const j=y*W+x,k=j*3;
   if(!waves[j]){
     const h=step(.158,0,y/scale);
     const az=tau*x/W;
     const pink=.5+.5*cos(az*5+.518);
     raw[k]=60+24*pink+25*h;raw[k+1]=78+17*pink+15*h;raw[k+2]=123+15*h;
   }else if(waves[j]===1){
     const r=field(.033*x,1.472*y),amp=(.4+.52*y/H);
     const at=min(H-1,max(0,round(y+amp*(59*r+26*field(.072*x,1.187*y)))));
     const id=(at*W+x)*3;
     const grain=2.11*field(.336*x,1.33*y);
     const glint=5*pow(.5+.5*field(.023*x,.854*y),4);
     const silver=((4.66*r)+grain+glint)*amp;
     const diffuse=pow(sat((y/scale-.255)*1.274),1.4)*(.55+.45*cos(tau*6*x/W));
     raw[k]=7+mirror[id]*.461+silver+diffuse*23;
     raw[k+1]=14+mirror[id+1]*.673+silver+diffuse*27;
     raw[k+2]=29+mirror[id+2]*.743+silver+diffuse*49
   }
 }
}
// Trees are projected from the terrain onto the same bearing grid. A
// depth test lets a nearby knoll interrupt a distant fir or chimney.
const wrap=x=>(x+W)%W;
function plant(x,y,depth,h){
 const hill=range[depth],far=hill>9.22;
 const hue=(!far?1:3.116)*(.778+.655*noise());
 const lean=noise()-.5;
 const width=.116+.112*noise();
 let t=0;
 for(let i=0;i<h;i++){
   if(noise()>.673)t=.45+noise()*.58;
   const at=y-h+i;
   if(at<1||at>=H)continue;
   const a=sat(i/h),cx=x+lean*(h-i)*.13;
   const branch=sat(a*11.8-.06);
   const base=pow(max(0,sin(PI*a*.993)),.32)*width*h*pow(a,.744);
   const w=base*(.436+.529*t+.226*noise())+.32;
   for(let u=round(cx-w);u<=round(cx+w);u++){
     const k=at*W+wrap(u);
     if(depth+2<waves[k])continue;
     const side=(u-cx)/w,rag=abs(side);
     if(noise()+(1-rag)*.83<.198+.266*a && rag>.63)continue;
     const light=(.637+.271*noise()+.416*rag*(.75+.25*sin(x*.0027)))*hue;
     const tint=(1-.371*a)*branch;
     raw[k*3]=2+light*(1.14+1.92*tint);
     raw[k*3+1]=4+light*(2.33+2.13*tint);
     raw[k*3+2]=8+light*(4.61+3.25*tint);
     waves[k]=depth+2
   }
   t*=1.081
 }
}
function trees(){
 for(let j=L-1;j>=1;j--){
   const r=range[j];
   if(r>19.34||r<4.32)continue;
   const distant=r>9.21;
   if(j%(distant?4:7))continue;
   const n=distant?1968:581;
   for(let k=0;k<n;k++){
     const x=floor(noise()*W),y=mount[x*L+j];
     if(y< -water+.037)continue;
     const at=round(-y/r*scale);
     const w=field(x/W*41.277,j*.042);
     const h=round((distant?.118:.287)*(.445+noise())*(.73+.28*w)/r*scale);
     if(at<h+10||at>=H||h<3||w<-.375)continue;
     if(waves[max(1,at-round(h*.828))*W+x]>j+2)continue;
     plant(x,at,j,h)
   }
 }
}
const lights=[];
function glow(x,y,r,power,depth,reflection){
 const sign=noise(),spread=round(9*r);
 const c=[255,138+72*sign,58+92*sign];
 for(let k=-spread;k<=spread;k++)for(let n=-spread;n<=spread;n++){
   if(y+k<=0||y+k>=H)continue;
   const at=(y+k)*W+wrap(x+n);
   if(waves[at]>depth+21)continue;
   const d=sqrt((k/r)**2+(n/r)**2);
   const I=(.817*exp(-1.223*d*d)+.314*exp(-.427*d))*power;
   for(let l=0;l<3;l++)raw[at*3+l]+=I*c[l]
 }
 if(!reflection)return;
 const length=round(73.5*power+54*noise());
 for(let k=0;k<length;k++){
   const channel=round(x+(1+4*k/length)*(noise()-.5));
   const amp=power*.465*noise()**2*(1-k/length)**1.88;
   const w=round(2+7*noise());
   for(let j=-w;j<=w;j++){
     const at=(k+reflection)*W+wrap(channel+j);
     if(waves[at]!==1)continue;
     const brightness=amp*(1-abs(j)/(w+1));
     for(let l=0;l<3;l++)raw[at*3+l]+=brightness*c[l]
   }
 }
}
function village(){
 for(const [center,w,count] of [[.021,.017,72],[.097,.031,107],[.169,.009,32],
   [.324,.013,45],[.425,.042,148],[.517,.009,21],[.623,.016,89],
   [.701,.013,36],[.743,.008,14],[.798,.012,32],[.861,.024,148],[.959,.008,24]]){
   for(let n=0;n<count;n++){
     const x=wrap(floor(W*(center+w*(noise()+noise()+noise()-1.5))));
     const r=shore[x]+.094+2.812*noise()**2;
     const j=range.findIndex(v=>v<r);
     if(j<0||r<9.52||r>16.21)continue;
     const Y=mount[x*L+j];
     if(Y< -water+.007)continue;
     const at=round(-Y/r*scale)-3;
     if(at<17||at>=H-8||waves[at*W+x]>j+9)continue;
     const intensity=.537+noise()**1.8;
     const s=.714+.73*noise();
     const reflection=round((water*2+Y)/r*scale)+4;
     if(n%4===0)for(let v=-8;v<2;v++)for(let k=-5;k<=5;k++){
       const index=(at+v)*W+wrap(x+k);
       if(waves[index]>j+2||v<-8+abs(k)*.592)continue;
       const c=v<-6+abs(k)*.652?29:16;
       raw[index*3]=c;raw[index*3+1]=c+6;raw[index*3+2]=c+24;
       waves[index]=j+2
     }
     lights.push([x,at-1,s,intensity,j,reflection]);
     if(n%4===0)lights.push([x+3,at-2,.936,intensity*.78,j,reflection])
   }
 }
 for(const lamp of lights)glow(...lamp)
}
async function exportPanorama(){
 const name=process.argv[2]||path.join(__dirname,'../app/src/main/assets/scenes/ridge.webp');
 const pixels=Buffer.from(raw.buffer);
 const o=await sharp(pixels,{raw:{width:W,height:H,channels:3}}).resize(W/2,H/2).webp({quality:96,effort:6}).toFile(name);
 console.log('Cylindrical terrain',o.width,o.height,o.size)
}
build();landscape();trees();village();
exportPanorama().catch(e=>{console.error(e);process.exitCode=1});
