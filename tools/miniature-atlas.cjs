// Atlas for painted geometry. One regular parametric grid becomes one small
// rectangular chart. A two-texel border protects each chart when sampled
// linearly. Freeform triangles share fallback color swatches.
'use strict';
const assert=require('node:assert/strict');

function atlas(){
 const charts=[],swatches=new Map(),border=2;
 let channels=3,etched=false;
 function convert(c){
   return c.map(x=>Math.max(0,Math.min(255,Math.round(255*(x<=.0031308?12.92*x:1.055*x**(1/2.4)-.055)))))
 }
 function tile(w,h,pixels){
   if(pixels[0].length===4)channels=4;
   const id=charts.length;
   charts.push({id,w,h,pixels,x:0,y:0});
   return id
 }
 // Keep the native textile grain fixed to a chart. The enlarged map
 // preserves every original UV knot and costs no additional primitives.
 function nap(w,h,source,step){
   const width=(w-1)*step+1,height=(h-1)*step+1;
   const rgb=new Array(width*height);
   let state=1889^w^h;
   const random=()=>{state=(Math.imul(1664525,state)+1013904223)>>>0;return state/4294967296};
   for(let y=0;y<height;y++){
     let thread=0;
     const a=Math.min(h-2,Math.floor(y/step)),v=y/step-a;
     for(let x=0;x<width;x++){
       const b=Math.min(w-2,Math.floor(x/step)),u=x/step-b;
       const i=a*w+b;
       const out=[0,0,0];
       thread=.454*thread+.546*(random()+random()-1);
       const edge=Math.min(1,x/4,y/4,(width-1-x)/4,(height-1-y)/4);
       const value=1+(.067*thread+.039*(random()-.5))*edge;
       for(let channel=0;channel<3;channel++){
         const top=source[i][channel]*(1-u)+source[i+1][channel]*u;
         const bot=source[i+w][channel]*(1-u)+source[i+w+1][channel]*u;
         out[channel]=Math.min(255,Math.max(0,Math.round((top*(1-v)+bot*v)*value)))
       }
       rgb[y*width+x]=out
     }
   }
   return tile(width,height,rgb)
 }
 // Subdivide regular charts at their original sample locations. Vertex
 // shading is linearly interpolated on the same diagonal as the surface;
 // the high-resolution pigment is shared by both light states.
 function engrave(w,h,source,{step,ink}){
   const width=(w-1)*step+1,height=(h-1)*step+1;
   assert.equal(width*height,ink.length);
   etched=true;
   const colors=new Array(width*height);
   const gains=Array.from({length:256},(_,v)=>Math.pow(v/160,1/2.2));
   for(let y=0;y<height;y++)for(let x=0;x<width;x++){
     const a=Math.min(w-2,Math.floor(x/step)),b=Math.min(h-2,Math.floor(y/step));
     const u=x/step-a,v=y/step-b,i=b*w+a;
     const [j,k,l,pu,pv]=u+v<=1?[i,i+1,i+w,u,v]:[i+w+1,i+w,i+1,1-u,1-v];
     const A=source[j],B=source[k],C=source[l],out=new Array(A.length);
     const gain=gains[ink[y*width+x]];
     for(let c=0;c<A.length;c++){
       const value=A[c]+pu*(B[c]-A[c])+pv*(C[c]-A[c]);
       out[c]=Math.min(255,Math.max(0,Math.round(c===3?value:value*gain)))
     }
     colors[y*width+x]=out
   }
   return tile(width,height,colors)
 }
 function grid(info,colors,fabric=false){
   const cells=new Int32Array(colors.length).fill(-1);
   const uv=new Int32Array(colors.length);
   for(const [index,w,h,detail] of info){
     assert(Number.isInteger(w)&&Number.isInteger(h)&&w>1&&h>1&&index>=0&&index+w*h<=colors.length);
     const data=colors.slice(index,index+w*h);
     if(!detail&&data.every(c=>c.every((v,i)=>v===data[0][i])))continue;
     const step=detail?detail.step:fabric&&w*h>=970&&data[0].length===3?4:1;
     const chart=detail?engrave(w,h,data,detail):step>1?nap(w,h,data,step):tile(w,h,data);
     for(let i=0;i<w*h;i++){
       assert.equal(cells[index+i],-1);
       cells[index+i]=chart;
       uv[index+i]=step===1?i:step*((i%w)+Math.floor(i/w)*((w-1)*step+1))
     }
   }
   return face=>{
     const id=cells[face[0]];
     if(id<0||id!==cells[face[1]]||id!==cells[face[2]])return fallback(...face.map(i=>colors[i]));
     return [id,...face.map(i=>uv[i])]
   }
 }
 function fallback(a,b,c){
   const key=[a,b,c].join(',');
   const hit=swatches.get(key);
   if(hit)return hit;
   const data=[];
   let ref;
   if(a.toString()===b.toString()&&a.toString()===c.toString())ref=[tile(1,1,[a]),0,0,0];
   else{
     for(let y=0;y<=3;y++)for(let x=0;x<=3;x++){
       const u=x/3,v=y/3,d=Math.max(1,u+v);
       data.push(a.map((t,k)=>Math.round(t*(1-(u+v)/d)+(b[k]*u+c[k]*v)/d)))
     }
     ref=[tile(4,4,data),0,3,12]
   }
   swatches.set(key,ref);
   return ref
 }
 // Reserve exactly the occupied skyline, including both gutters.
 // A long cliff chart used to waste nearly a whole row above the smaller
 // charts. The two light states must use the exact same placements.
 function interlock(charts,width){
   const skyline=new Uint32Array(width),q=new Int32Array(width);
   let height=0;
   for(const t of charts){
     const tw=t.w+border*2,th=t.h+border*2;
     assert(tw<=width);
     let best=Infinity,left=-1,back=0,front=0;
     for(let j=0;j<width;j++){
       while(front<back&&skyline[q[back-1]]<=skyline[j])back--;
       q[back++]=j;
       if(q[front]<=j-tw)front++;
       if(j+1>=tw&&skyline[q[front]]<best){
         best=skyline[q[front]];left=j+1-tw;
         if(!best)break
       }
     }
     t.x=left+border;t.y=best+border;
     skyline.fill(best+th,left,left+tw);
     height=Math.max(height,best+th)
   }
   return height
 }
 function build(png,alternate=false){
   const power2=x=>2**Math.ceil(Math.log2(Math.max(1,x)));
   const sorted=charts.slice().sort((a,b)=>b.h-a.h||b.w-a.w);
   const area=charts.reduce((a,b)=>a+(b.w+2*border)*(b.h+2*border),0);
   const w=Math.min(4096,power2(Math.max(32,Math.sqrt(area),charts.reduce((a,c)=>Math.max(a,c.w+2*border),0))));
   let x=0,y=0,row=0;
   for(const t of sorted){
     const tw=t.w+2*border,th=t.h+2*border;
     if(x+tw>w){x=0;y+=row;row=0}
     t.x=x+border;t.y=y+border;
     x+=tw;row=Math.max(row,th)
   }
   const h=power2(etched?interlock(sorted,w):y+row);
   assert(h<=4096&&w<=4096,'Atlas overflow '+w+'x'+h);
   const pixels=Buffer.alloc(w*h*channels);
   for(const t of sorted){
     if(alternate&&t.pixels[0].length<7)continue;
     const side=alternate?4:0;
     for(let v=-border;v<t.h+border;v++)for(let u=-border;u<t.w+border;u++){
       const j=Math.min(t.h-1,Math.max(0,v))*t.w+Math.min(t.w-1,Math.max(0,u));
       const rgb=t.pixels[j],off=((t.y+v)*w+t.x+u)*channels;
       pixels[off]=rgb[side];pixels[off+1]=rgb[side+1];pixels[off+2]=rgb[side+2];
       if(channels===4)pixels[off+3]=rgb[3]??255
     }
   }
   function resolve(uv){
     for(let i=0;i<uv.length;i+=2){
       const t=charts[uv[i]],n=uv[i+1];
       uv[i]=(t.x+n%t.w+.5)/w;
       uv[i+1]=(t.y+Math.floor(n/t.w)+.5)/h
     }
   }
   return {bytes:png(w,h,pixels,channels),w,h,resolve}
 }
 return {build,convert,grid}
}
module.exports=atlas;
