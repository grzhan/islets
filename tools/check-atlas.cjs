// Unit coverage for enlarged day/night grids next to very narrow bevels.
// No rasterizer dependency: keep the raw atlas and sample its UV knots.
'use strict';
const assert=require('node:assert/strict'),palette=require('./miniature-atlas.cjs')();
const keep=(w,h,pixels,channels)=>({w,h,pixels,channels});
const charts=[];
// Include a transparent swatch so both variants encode the alpha channel.
palette.grid([[0,2,2]],[[0,180,220,0],[0,180,220,147],[0,180,220,93],[0,180,220,249]]);
for(let i=0;i<904;i++){
 const w=2+((i*41)%11),h=2+((i*17)%9+(i*i+7*i)%29);
 const step=2+(i%3),tw=(w-1)*step+1,th=(h-1)*step+1;
 const ink=new Uint8ClampedArray(tw*th).fill(160);
 for(let x=1;x<tw;x+=step)for(let y=1;y<th;y+=step)ink[y*tw+x]=93;
 const colors=Array.from({length:w*h},(_,j)=>[i%211,j%247,(i+j)%239,255,(j+15)%212,i%251,133]);
 const cell=palette.grid([[0,w,h,{step,ink}]],colors);
 const uv=[];
 for(let j=0;j<colors.length;j++){
   const [chart,index]=cell([j,j,j]);uv.push(chart,index)
 }
 charts.push({uv,colors,tw,th})
}
const day=palette.build(keep),night=palette.build(keep,true);
assert.equal(day.w,night.w);assert.equal(day.h,night.h);
const occupied=new Uint8Array(day.w*day.h);
let total=0;
for(const {uv,colors,tw,th} of charts){
 day.resolve(uv);
 function xy(i){return [Math.floor(uv[i*2]*day.w),Math.floor(uv[i*2+1]*day.h)]}
 const [x,y]=xy(0);
 for(let q=-2;q<th+2;q++)for(let p=-2;p<tw+2;p++){
   assert(x+p>=0&&x+p<day.w&&y+q>=0&&y+q<day.h);
   const j=(y+q)*day.w+(x+p);
   assert.equal(occupied[j]++,0)
 }
 for(let k=0;k<colors.length;k++){
   const [p,q]=xy(k);
   const start=4*(q*day.w+p);
   for(let i=0;i<3;i++){
     assert.equal(day.bytes.pixels[start+i],colors[k][i]);
     assert.equal(night.bytes.pixels[start+i],colors[k][i+4])
   }
   total++
 }
}
console.log(charts.length,'charts with disjoint borders,',total,'day and night colour pairs');
