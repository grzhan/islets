// Atlas for painted geometry. One regular parametric grid becomes one small
// rectangular chart. A two-texel border protects each chart when sampled
// linearly. Freeform triangles share fallback color swatches.
'use strict';
const assert=require('node:assert/strict');

function atlas(){
 const charts=[],swatches=new Map(),border=2;
 let channels=3;
 function convert(c){
   return c.map(x=>Math.max(0,Math.min(255,Math.round(255*(x<=.0031308?12.92*x:1.055*x**(1/2.4)-.055)))))
 }
 function tile(w,h,pixels){
   if(pixels[0].length===4)channels=4;
   const id=charts.length;
   charts.push({id,w,h,pixels,x:0,y:0});
   return id
 }
 function grid(info,colors){
   const cells=new Int32Array(colors.length).fill(-1);
   const uv=new Int32Array(colors.length);
   for(const [index,w,h] of info){
     assert(Number.isInteger(w)&&Number.isInteger(h)&&w>1&&h>1&&index>=0&&index+w*h<=colors.length);
     const data=colors.slice(index,index+w*h);
     if(data.every(c=>c.every((v,i)=>v===data[0][i])))continue;
     const chart=tile(w,h,data);
     for(let i=0;i<w*h;i++){
       assert.equal(cells[index+i],-1);
       cells[index+i]=chart;
       uv[index+i]=i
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
   const h=power2(y+row);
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
