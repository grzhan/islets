// node tools/prepare-luna.cjs <directory containing the two NASA TIFFs>
// Requires sharp at build time. See app/src/main/assets/licenses/SpaceMaps.txt.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const sharp=require('sharp');
const root=path.resolve(process.argv[2]||'.');
const dst=n=>path.resolve(__dirname,'../app/src/main/assets/scenes',n);
const w=3072,h=w/2,cols=320,rows=cols/2;
(async()=>{
 const input=sharp(path.join(root,'ldem_16_uint.tif'));
 const metadata=await input.metadata();
 assert.equal(metadata.width,5760);assert.equal(metadata.space,'grey16');
 const data=await input.resize(w,h).toColourspace('grey16').raw({depth:'ushort'}).toBuffer();
 // The original values are positive counts of half-metres above a sphere
 // with radius 1727.4 km. Offset by -1.2 km to keep margin at both poles.
 // Nominal lunar radius = 1737.4 km, encoded as 0.5 on a 22.4 km range.
 const elevation=Buffer.alloc(w*h);
 for(let i=0;i<w*h;i++)elevation[i]=Math.max(0,Math.min(255,Math.round((data.readUInt16LE(i*2)+2400)*255/44800)));
 const im=sharp(elevation,{raw:{width:w,height:h,channels:1}}).toColourspace('b-w');
 await im.clone().png({compressionLevel:9,adaptiveFiltering:true}).toFile(dst('lola.png'));
 // A coarser displacement mesh for silhouettes. Sample at UV vertices,
 // sharing one value across the seam, and a single vertex at each pole.
 const mesh=Buffer.alloc(cols*(rows+1));
 for(let y=0;y<=rows;y++){
   let sum=0;
   for(let x=0;x<cols;x++){
     let px=x*w/cols,py=y*h/rows,acc=0,n=0;
     for(let j=Math.round(py)-3;j<Math.round(py)+3;j++){
       const row=Math.min(Math.max(0,j),h-1);
       for(let i=Math.round(px)-3;i<Math.round(px)+3;i++){
         const dx=i+.5-px,dy=j+.5-py;
         const weight=Math.exp(-.283*(dx*dx+dy*dy));
         acc+=weight*elevation[row*w+(i+w)%w];n+=weight
       }
     }
     mesh[y*cols+x]=Math.round(acc/n);sum+=acc/n
   }
   if(y===0||y===rows)mesh.fill(Math.round(sum/cols),cols*y,cols*(y+1))
 }
 fs.writeFileSync(dst('luna.bin'),mesh);
 await sharp(path.join(root,'lroc_color_16bit_srgb_4k.tif')).toColourspace('srgb')
   .jpeg({quality:94,chromaSubsampling:'4:4:4',mozjpeg:true}).toFile(dst('lroc.jpg'));
 for(const file of ['lroc.jpg','lola.png','luna.bin'])console.log(file,fs.statSync(dst(file)).size);
})().catch(e=>{console.error(e);process.exitCode=1});
