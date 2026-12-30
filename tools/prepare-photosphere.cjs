// Optional offline solar surface preparation after prepare-planets.cjs.
// Install sharp outside the application. The magnetic loops in orbit.js
// and this artistic photosphere use the same list of active latitudes.
'use strict';
const path=require('node:path'),fs=require('node:fs'),sharp=require('sharp');
const asset=f=>path.join(__dirname,'planet-maps','orbit',f+'.jpg');
const src=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/scenes/orbit.js'),'utf8');
const sw=src.match(/const fields=(\[\[[\d,.\-\[\]\s]+\]\]);/)[1];
const fields=JSON.parse(sw.replace(/(^|[\[,\s])(-?)\./g,(m,p,s)=>p+s+'0.'));
const {PI,sin,cos,exp,sqrt,min,max,floor,abs,atan2}=Math;
const tau=2*PI;
const sat=x=>max(0,min(1,x));
const ease=(lo,hi,x)=>{const w=sat((x-lo)/(hi-lo));return w*w*(3-2*w)};
let seed=16613;
const rnd=()=>(seed=(Math.imul(seed,1664525)+1013904223)>>>0)/4294967296;
const sites=Float32Array.from({length:32768*3},()=>.08+.84*rnd());
// A three-dimensional cellular field. Sampling on the unit sphere avoids
// a seam at the back and pinching in the convection cells over the poles.
function cells(x,y,z){
 const i=floor(x),j=floor(y),k=floor(z);
 let d=4,a=4;
 for(let p=i-1;p<=i+1;p++)for(let q=j-1;q<=j+1;q++)for(let r=k-1;r<=k+1;r++){
   const idx=3*((Math.imul(p,73856093)^Math.imul(q,19349663)^Math.imul(r,83492791))&32767);
   const E=x-p-sites[idx],F=y-q-sites[idx+1],G=z-r-sites[idx+2];
   const w=E*E+F*F+G*G;
   if(w<d){a=d;d=w}else if(w<a)a=w
 }
 return .78*ease(.008,.219,a-d)+.22*(1-sat(d))
}
const groups=fields.map(([lon,lat,size,turn])=>{
 const lead=rnd()<.5?-1:1;
 const cores=[[.089*lead,0,.024+.023*rnd()],[-.097*lead,.007,.013+.019*rnd()]];
 if(rnd()<.64)cores.push([.057*lead,.004,.024]);
 if(rnd()<.413)cores.push([-.079*lead,.028,.017]);
 const count=5+17*rnd();
 for(let n=0;n<count;n++){
   const a=rnd()*tau,u=rnd()-.5;
   cores.push([.253*u,.047*sin(a)+.033*u,.004+.009*rnd()])
 }
 return {lon,lat,size,st:sin(turn),ct:cos(turn),cores}
});
async function bake(){
 const width=2048,height=1024;
 const rgb=await sharp(asset('sun')).resize(width,height).removeAlpha().raw().toBuffer();
 for(let y=0;y<height;y++){
   const lat=PI*(.5-(y+.5)/height),cl=cos(lat),sl=sin(lat);
   for(let x=0;x<width;x++){
     const lon=tau*((x+.5)/width-.5),p=(y*width+x)*3;
     const X=cl*cos(lon),Y=sl,Z=-cl*sin(lon);
     const granule=cells(101*X,101*Y,101*Z);
     const bright=rgb[p+2]/191;
     const band=(rgb[p+1]-166)/83;
     const flame=sin(15.6*X+4*sin(12*Y))*sin(8*Y+2*sin(7*Z));
     let grain=.681*band+.63*(granule-.641)+.19*(rnd()-.5)+.123*flame;
     let umbra=0,penumbra=0,plage=0;
     for(const {lon:L,lat:B,size,ct,st,cores} of groups){
       if(abs(lat-B)>.287*size)continue;
       let q=lon-L;
       if(q>PI)q-=tau;
       if(q<-PI)q+=tau;
       const east=q*cl/size,north=(lat-B)/size;
       if(abs(east)>.41)continue;
       const u=north*ct-east*st,v=east*ct+north*st;
       const envelope=exp(-22*u*u-72*v*v);
       if(envelope<.001)continue;
       plage+=envelope*(.342+.844*granule);
       for(const [cx,cy,r] of cores){
         const du=(u-cx)/r,dv=(v-cy)/r;
         const d=du*du+dv*dv;
         if(d>6.2)continue;
         const a=atan2(dv,du);
         const rr=sqrt(d)+.101*sin(5*a+cy*337)+.088*sin(8*a+cx*144)+.255*(granule-.541);
         const lane=sin(21*a+3.21*rr)*sin(14*a-1.321*rr);
         umbra=max(umbra,1-ease(.425,.819,rr));
         penumbra=max(penumbra,(.58-.227*lane)*(1-ease(.91,1.964,rr)))
       }
     }
     const dark=1-(1-.871*umbra)*(1-.87*penumbra);
     const spots=plage*(1-.891*penumbra);
     const glow=sat(bright+.582*spots+.173*max(0,grain));
     const R=(246+30*grain+24*spots)*(1-dark)+dark*54;
     const G=(134+96*grain+93*glow+17*spots)*(1-dark)+dark*18;
     const B=(17+29*grain+142*glow)*(1-dark)+dark*19;
     rgb[p]=max(0,min(255,Math.round(R)));
     rgb[p+1]=max(0,min(255,Math.round(G)));
     rgb[p+2]=max(0,min(255,Math.round(B)))
   }
 }
 const o=await sharp(rgb,{raw:{width,height,channels:3}}).jpeg({quality:93,chromaSubsampling:'4:2:0'}).toFile(asset('photosphere'));
 console.log('photosphere',o.width,o.height,o.size)
}
bake().catch(e=>{console.error(e);process.exitCode=1});
