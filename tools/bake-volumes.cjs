// Rebuild with node tools/bake-volumes.cjs [111 112 ...]. The runtime has
// no dependency on Node or this build pipeline.
'use strict';
const fs=require('node:fs'),path=require('node:path'),zlib=require('node:zlib');
const assert=require('node:assert/strict');
const assets=path.resolve(__dirname,'../app/src/main/assets');
const dest=process.env.ISLETS_DEST||path.join(assets,'models');
const read=n=>fs.readFileSync(path.join(assets,'scenes',n+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const scenes={111:'fire',112:'water',113:'plant',114:'orbit',115:'cloud',116:'orbit',117:'buddy',118:'isle',124:'musicbox',125:'mannequin'};
const args=process.argv.slice(2).map(Number);
const tasks=args.length?args:Object.keys(scenes).map(Number);
// The ruler is local in every build. Only bake it when requested explicitly.
scenes[122]='atelier';
const write32=n=>{const b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b};
const crcTable=Array.from({length:256},(_,j)=>{
 for(let i=0;i<8;i++)j=(j&1)?0xedb88320^(j>>>1):j>>>1;
 return j
});
function chunk(code,bytes){
 const all=Buffer.concat([Buffer.from(code),bytes]);
 let crc=0xffffffff;
 for(const byte of all)crc=(crc>>>8)^crcTable[(crc^byte)&255];
 return Buffer.concat([write32(bytes.length),all,write32(~crc)])
}
function png(w,h,pixels,channels=3){
 const header=Buffer.concat([write32(w),write32(h),Buffer.from([8,channels===4?6:2,0,0,0])]);
 const stride=w*channels;
 const src=Buffer.alloc((1+stride)*h);
 for(let j=0;j<h;j++)pixels.copy(src,1+(stride+1)*j,j*stride,(j+1)*stride);
 return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',header),
  chunk('IDAT',zlib.deflateSync(src,{level:9})),chunk('IEND',Buffer.alloc(0))])
}

const swatches=require('./miniature-atlas.cjs');
const bakeContact=require('./bake-contact.cjs');
function bake(id,variant){
 const layers=id===124||id===125?['kit','atelier',scenes[id]]:['kit',scenes[id]];
 const make=new Function(layers.map(read).join('\n')+'\nreturn studio;')();
 const lunarHeight=id===114||id===116?fs.readFileSync(path.join(assets,'scenes/luna.bin')):null;
 const earthHeight=lunarHeight?fs.readFileSync(path.join(__dirname,'planet-maps/height.bin')):null;
 const worlds=id===116?['mercury','mars','ring']:[];
 const terrain=Object.fromEntries(worlds.map(n=>[n,fs.readFileSync(path.join(__dirname,'planet-maps',n+'.bin'))]));
 const s=make(T,id,true,{season:variant,species:variant,lunarHeight,earthHeight,terrain});
 const g={asset:{version:'2.0',generator:'Islets miniature studio'},scene:0,scenes:[{nodes:[0]}],
   nodes:[],meshes:[],accessors:[],bufferViews:[],buffers:[{}],images:[],textures:[],
   samplers:[{magFilter:9729,minFilter:9729,wrapS:33071,wrapT:33071}],materials:[]};
 const pieces=[],bounds=new T.Box3(),names=new Set(),materials=new Map();
 let total=0,tris=0;
 function block(buf,target){
   const bytes=Buffer.isBuffer(buf)?buf:Buffer.from(buf.buffer,buf.byteOffset,buf.byteLength);
   g.bufferViews.push({buffer:0,byteOffset:total,byteLength:bytes.length,target});
   const pad=Buffer.alloc((4-bytes.length%4)%4);
   pieces.push(bytes,pad);total+=bytes.length+pad.length;
   return g.bufferViews.length-1
 }
 function attribute(data,type,width,index=false){
   const count=data.length/width;
   assert(Number.isInteger(count)&&count>0);
   const array=index?(Math.max(...data.slice(0,512))>65535||data.some(i=>i>65535)?new Uint32Array(data):new Uint16Array(data)):new Float32Array(data);
   const lo=Array(width).fill(Infinity),hi=Array(width).fill(-Infinity);
   for(let i=0;i<data.length;i++){
     const j=i%width,v=array[i];assert(Number.isFinite(v));
     lo[j]=Math.min(lo[j],v);hi[j]=Math.max(hi[j],v)
   }
   g.accessors.push({bufferView:block(array,index?34963:34962),componentType:index?(array.BYTES_PER_ELEMENT===4?5125:5123):5126,count,type,min:lo,max:hi});
   return g.accessors.length-1
 }
 function image(bytes,mimeType='image/png'){
   g.images.push({bufferView:block(bytes),mimeType});
   g.textures.push({sampler:0,source:g.images.length-1});
   return g.textures.length-1
 }
 const palette=swatches();
 const contact=bakeContact(s);
 // A procedural texture on a regular patch uses the same UVs in the
 // preview and the asset. Multiply in the light baked at the grid knots
 // without increasing vertex count or relying on COLOR_0 support.
 function micrograph(map,grid,colors){
   const {data,width,height}=map.image;
   assert(grid&&data.length===width*height*4&&!map.flipY);
   const [cols,rows]=grid;
   assert(cols*rows===colors.length);
   const pix=Buffer.from(data);
   for(let y=0;y<height;y++)for(let x=0;x<width;x++){
     const p=(x+.5)/width*(rows-1),q=(y+.5)/height*(cols-1);
     const i=Math.floor(p)*cols+Math.floor(q),u=p%1,v=q%1;
     const off=(y*width+x)*4;
     for(let k=0;k<3;k++){
       const a=colors[i][k]*(1-u)+colors[i+cols][k]*u;
       const b=colors[i+1][k]*(1-u)+colors[i+1+cols][k]*u;
       pix[off+k]=Math.round(pix[off+k]*(a*(1-v)+b*v)/255)
     }
   }
   return png(width,height,pix,4)
 }
 const detailed=new Map();
 const rawMeshes=new Map();
 function prepare(m) {
   const geo=m.geometry,src=geo.attributes;
   assert(m.isMesh && src.normal && !m.material.isShaderMaterial,'Mesh expected');
   const base=m.material.color,detail=m.material.map?.isDataTexture?m.material.map:null;
   const tag=detail||m.userData.texture;
   const p=[],uv=[],n=[],idx=[],map=new Map();
   const size=geo.index?.count||src.position.count;
   const pos=new T.Vector3(),normal=new T.Vector3(),point=new T.Vector3();
   const ao=contact.get(m),relight=m.parent?.userData.relight;
   const colors=Array.from({length:src.position.count},(_,i)=>{
     const c=src.color?new T.Color().fromBufferAttribute(src.color,i).multiply(base):base;
     const d=ao?1-Math.pow(1-ao[i],1.94):0;
     const pixel=palette.convert([c.r*(1-.841*d),c.g*(1-.91*d),c.b*(1-.863*d)]);
     if(src.color?.itemSize===4)pixel.push(Math.round(255*src.color.getW(i)));
     if(relight){
       assert(!tag&&pixel.length===3,'Alternative lighting needs a solid atlas material');
       pos.fromBufferAttribute(src.position,i).applyMatrix4(m.matrixWorld);
       normal.fromBufferAttribute(src.normal,i).transformDirection(m.matrixWorld);
       const shade=relight(pos,normal,c,m.material.userData.finish||0);
       pixel.push(255,...palette.convert(shade.toArray().map(v=>v*(1-.71*d))))
     }
     return pixel
   });
   if(detail)detailed.set(m,micrograph(detail,geo.userData.grid,colors));
   const getCell=palette.grid(geo.userData.charts||(geo.userData.grid?[[0,...geo.userData.grid]]:[]),colors,m.material.userData.finish===10);
   for(let j=0;j<size;j+=3){
     const face=[0,1,2].map(i=>geo.index?geo.index.getX(j+i):j+i);
     const [a,b,c]=face.map(i=>new T.Vector3().fromBufferAttribute(src.position,i));
     const fn=new T.Vector3().subVectors(b,a).cross(new T.Vector3().subVectors(c,a));
     if(fn.lengthSq()<1e-21)continue;
     fn.normalize();
     const grid=tag?null:getCell(face);
     for(let k=0;k<3;k++){
       const i=face[k],key=tag?i:i+'_'+grid[0];
       if(!map.has(key)){
         map.set(key,p.length/3);
         pos.fromBufferAttribute(src.position,i);normal.fromBufferAttribute(src.normal,i);
         if(normal.lengthSq()<1e-6)normal.copy(fn);
         normal.normalize();
         bounds.expandByPoint(point.copy(pos).applyMatrix4(m.matrixWorld));
         p.push(pos.x,pos.y,pos.z);n.push(normal.x,normal.y,normal.z);
         if(tag)uv.push(src.uv.getX(i),detail?src.uv.getY(i):1-src.uv.getY(i));else uv.push(grid[0],grid[k+1])
       }
       idx.push(map.get(key))
     }
   }
   assert(idx.length%3===0&&idx.length>0);
   rawMeshes.set(m,{p,n,uv,idx,tag});tris+=idx.length/3
 }
 s.root.updateMatrixWorld(true);
 s.root.traverse(m=>{if(m.isMesh)prepare(m)});
 const atlas=palette.build(png);
 image(atlas.bytes);
 const textures=new Map(),sharedGeometry=new Map();
 function part(m){
   const {p,n,uv,idx,tag}=rawMeshes.get(m);
   let tex=0;
   if(detailed.has(m)){
     tex=image(detailed.get(m));
     // Opt in only on individual charts such as the orrery rings. Ordinary
     // packed colour charts deliberately use linear, non-mipmapped samples.
     if(m.material.map.minFilter===T.LinearMipmapLinearFilter){
       if(g.samplers.length===1)g.samplers.push({...g.samplers[0],minFilter:9987});
       g.textures[tex].sampler=1
     }
   }
   else if(tag){
     if(!textures.has(tag))textures.set(tag,image(fs.readFileSync(path.join(__dirname,'planet-maps',tag)),tag.endsWith('.png')?'image/png':'image/jpeg'));
     tex=textures.get(tag)
   }else atlas.resolve(uv);
   const k=m.material.userData.finish||0,a=m.material.opacity,transparent=a<1;
   const optical=m.userData.optics;
   const key=[k,a,tex,...(optical||[]),...(optical?m.material.color.toArray():[])].join('_');
   if(!materials.has(key)){
     const power=k===2?.94:transparent?.041:k===1?.212:.187;
     const mat={name:'Finish_'+key,doubleSided:true,alphaMode:transparent?'BLEND':'OPAQUE',
       pbrMetallicRoughness:{baseColorFactor:[1,1,1,a],baseColorTexture:{index:tex},
         metallicFactor:k===3?.59:k===6?.19:k===11?.071:0,roughnessFactor:transparent?.224:[.82,.394,.91,.266,.742,.64,.328,.917,.842,.448,.737,.38][k]},
       emissiveTexture:{index:tex},emissiveFactor:[power,power,power]};
     // Leave diffuse headroom for the pale maple and sailcloth in a
     // bright room. Specular metal and luminous inlays keep their range.
     if((id===124||id===125)&&k===5){
       const albedo=id===125?.765:.846;
       mat.pbrMetallicRoughness.baseColorFactor=[albedo,albedo,albedo,a];
       mat.emissiveFactor=[.118,.118,.118]
     }
     if(optical){
       const [diffuse,emission,oneSide]=optical;
       const tint=m.material.color.toArray(),brdf=mat.pbrMetallicRoughness;
       brdf.baseColorFactor=[...tint.map(c=>c*diffuse),a];
       brdf.metallicFactor=0;brdf.roughnessFactor=.901;
       mat.emissiveFactor=tint.map(c=>c*emission);
       mat.doubleSided=!oneSide
     }
     // Preserve view-dependent highlights only in sunlit ocean areas.
     const mask=m.userData.polish;
     if(mask){
       const {data,width,height}=mask.image;
       if(!textures.has(mask))textures.set(mask,image(png(width,height,Buffer.from(data),4)));
       const brdf=mat.pbrMetallicRoughness;
       brdf.metallicRoughnessTexture={index:textures.get(mask)};
       brdf.metallicFactor=0;brdf.roughnessFactor=1
     }
     materials.set(key,g.materials.length);g.materials.push(mat)
   }
   // Day, twilight and night skins reuse the same vertex buffers.
   let buffers=tag&&sharedGeometry.get(m.geometry);
   if(!buffers){
     const attributes={POSITION:attribute(p,'VEC3',3),NORMAL:attribute(n,'VEC3',3),TEXCOORD_0:attribute(uv,'VEC2',2)};
     buffers={attributes,indices:attribute(idx,'SCALAR',1,true)};
     if(tag)sharedGeometry.set(m.geometry,buffers)
   }
   return {...buffers,material:materials.get(key),mode:4}
 }
 let serial=0;
 function visit(o){
   const name=o===s.root?'Miniature':o.name||'Part_'+(++serial);
   assert(!names.has(name),name);names.add(name);
   const node={name};
   const index=g.nodes.push(node)-1;
   if(o.position.lengthSq()>0)node.translation=o.position.toArray();
   if(o.quaternion.w!==1)node.rotation=o.quaternion.clone().normalize().toArray();
   if(o.scale.toArray().some(x=>x!==1))node.scale=o.scale.toArray();
   const parts=o.isMesh?[part(o)]:[],children=[];
   for(const child of o.children){
     if(child.isMesh&&child.userData.baked&&!child.name)parts.push(part(child));
     else if(child.isMesh||child.getObjectByProperty('isMesh',true))children.push(visit(child))
   }
   if(parts.length){node.mesh=g.meshes.length;g.meshes.push({name:name+'_mesh',primitives:parts})}
   if(children.length)node.children=children;
   return index
 }
 visit(s.root);
 // The two light states share their geometry. Toggling a named node in
 // Shared Space never needs to reload the asset or replace the window.
 const relit=[];
 s.root.traverse(o=>{if(o.userData.relight)relit.push(o)});
 if(relit.length){
   const second=image(palette.build(png,true).bytes),alternate=new Map();
   for(const o of relit){
     const day=g.nodes.find(n=>n.name===o.name),name=o.userData.night;
     assert(day&&!day.children&&name&&!names.has(name)&&day.mesh!=null);
     const source=g.meshes[day.mesh],primitives=source.primitives.map(p=>{
       if(!alternate.has(p.material)){
         const mat=JSON.parse(JSON.stringify(g.materials[p.material]));
         mat.name+='_night';
         mat.pbrMetallicRoughness.baseColorTexture.index=mat.emissiveTexture.index=second;
         alternate.set(p.material,g.materials.push(mat)-1)
       }
       return {...p,material:alternate.get(p.material)}
     });
     const mesh=g.meshes.push({name:name+'_mesh',primitives})-1;
     const owner=g.nodes.find(parent=>parent.children?.includes(g.nodes.indexOf(day)));
     assert(owner,'Named alternate parent');
     owner.children.push(g.nodes.push({...day,name,mesh})-1);
     names.add(name)
   }
 }
 g.buffers[0].byteLength=total;
 const metadata=Buffer.from(JSON.stringify(g));
 const text=Buffer.concat([metadata,Buffer.alloc((4-metadata.length%4)%4,32)]);
 const header=Buffer.alloc(20),bin=Buffer.alloc(8);
 header.write('glTF');header.writeUInt32LE(2,4);header.writeUInt32LE(total+text.length+28,8);
 header.writeUInt32LE(text.length,12);header.write('JSON',16);bin.writeUInt32LE(total,0);bin.write('BIN\0',4);
 const name=id===122?'ruler.glb':id+'_'+variant+'.glb';
 const out=id===122&&!process.env.ISLETS_DEST?path.join(assets,'desk'):dest;
 fs.mkdirSync(out,{recursive:true});
 fs.writeFileSync(path.join(out,name),Buffer.concat([header,text,bin,...pieces]));
 const show=v=>v.toArray().map(n=>n.toFixed(2)).join(',');
 console.log(name,total>>10,'KiB',atlas.w+'x'+atlas.h,tris,'triangles',names.size,'nodes',show(bounds.min),'→',show(bounds.max))
}
fs.mkdirSync(dest,{recursive:true});
for(const id of tasks){
 assert(scenes[id],'Unsupported miniature');
 for(let i=0;i<(id===117?5:id===113?4:1);i++)bake(id,i)
}
