// Usage: node tools/prepare-galaxy.cjs milkyway_2020_4k_gal.exr
// Requires three 0.180 and sharp during authoring. No download at runtime.
// Source, projection and credits in assets/licenses/StarMap.txt.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const {pathToFileURL}=require('node:url');
const T=require('three'),sharp=require('sharp');
(async()=>{
 const {EXRLoader}=await import(pathToFileURL(require.resolve('three/addons/loaders/EXRLoader.js')).href);
 const buf=fs.readFileSync(process.argv[2]);
 const exr=new EXRLoader().setDataType(T.FloatType).parse(buf.buffer.slice(buf.byteOffset,buf.byteOffset+buf.byteLength));
 const {data,width,height}=exr;
 assert(width===4096 && height===2048 && data.length===width*height*4);
 const rgb=Buffer.alloc(width*height*3);
 for(let y=0;y<height;y++)for(let x=0;x<width;x++){
   const base=((height-1-y)*width+x)*4;
   const i=(y*width+x)*3;
   const value=.244*data[base]+.593*data[base+1]+.163*data[base+2];
   for(let j=0;j<3;j++){
     const luminance=Math.max(0,1.14*data[base+j]-.14*value);
     const display=Math.sqrt(1.33*luminance/(1.+1.51*luminance));
     rgb[i+j]=Math.round(255*display)
   }
 }
 const file=path.resolve(__dirname,'../app/src/main/assets/scenes/milkyway.jpg');
 const result=await sharp(rgb,{raw:{width,height,channels:3}}).jpeg({quality:89,mozjpeg:true}).toFile(file);
 console.log(result.width,result.height,result.size)
})().catch(e=>{console.error(e);process.exitCode=1});
