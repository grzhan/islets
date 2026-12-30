// Optional source preparation. Install sharp outside the app and set
// NODE_PATH to its node_modules. Run node tools/prepare-planets.cjs DIR.
// DIR contains the NASA VTAD glTF downloads as <name>.glb, and the 2016
// NASA Earth Observatory 0.1-degree Black Marble map as night.jpg.
// See assets/licenses/SpaceMaps.txt. Only the projected maps ship.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict'),sharp=require('sharp');
const inDir=path.resolve(process.argv[2]),outDir=path.resolve(__dirname,'planet-maps/orbit');
fs.mkdirSync(outDir,{recursive:true});
const {max,min,abs,PI,pow,sin,cos,sqrt,exp,floor}=Math;
const input=f=>path.join(inDir,f),dest=f=>path.join(outDir,f);
const sat=q=>min(1,max(0,q)),byte=q=>min(255,max(0,Math.round(q)));
const fade=(a,b,x)=>{const q=sat((x-a)/(b-a));return q*q*(3-2*q)};
const dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2];
const cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
const unit=a=>{const d=Math.hypot(...a);return a.map(x=>x/d)};
const add=(a,b)=>a.map((v,i)=>v+b[i]);
function unpack(name){
 const data=fs.readFileSync(input(name+'.glb'));
 assert.equal(data.toString('utf8',0,4),'glTF');
 const n=data.readUInt32LE(12),g=JSON.parse(data.toString('utf8',20,20+n)),offset=28+n;
 const view=i=>{
   const h=g.bufferViews[i],at=offset+(h.byteOffset||0);
   return data.subarray(at,at+h.byteLength)
 };
 function accessor(id){
   const a=g.accessors[id],src=view(a.bufferView);
   const Type=({5123:Uint16Array,5125:Uint32Array,5126:Float32Array})[a.componentType];
   const size=({VEC3:3,VEC2:2,SCALAR:1})[a.type];
   assert(!g.bufferViews[a.bufferView].byteStride||g.bufferViews[a.bufferView].byteStride===size*Type.BYTES_PER_ELEMENT);
   const seq=new Type(src.buffer,src.byteOffset+(a.byteOffset||0),size*a.count);
   if(size===1)return seq;
   return Array.from({length:a.count},(_,i)=>Array.from(seq.subarray(size*i,size*(i+1))))
 }
 const p=g.meshes[0].primitives[0];
 const image=i=>view(g.images[i].bufferView);
 return {vertices:accessor(p.attributes.POSITION),uv:accessor(p.attributes.TEXCOORD_0),idx:accessor(p.indices),image}
}
// Rasterize rays to the published mesh to read its original UV coordinates.
// This also respects the separate polar charts in NASA's cube projections.
function reproject(source,name){
 const {vertices,uv,idx}=source;
 const tilt=name==='sun'||name==='uranus'||name==='neptune';
 const half=[0,1,2].map(i=>max(...vertices.map(v=>abs(v[i]))));
 const points=vertices.map(v=>{
   const [x,y,z]=v.map((a,j)=>a/half[j]);
   return unit(tilt?[x,-z,y]:[x,y,z])
 });
 const divisions=32,grid=Array.from({length:divisions**3},()=>[]);
 const cell=x=>max(0,min(divisions-1,floor((x+1)*.5*divisions)));
 for(let j=0;j<idx.length;j+=3){
   const [a,b,c]=[idx[j],idx[j+1],idx[j+2]];
   const A=points[a],B=points[b],C=points[c];
   const p=cross(B,C),q=cross(C,A),r=cross(A,B);
   const det=dot(A,p);
   if(abs(det)<1e-10)continue;
   const sign=det>0?1:-1;
   const side=[...p,...q,...r].map(x=>x*sign);
   const plane=unit(add(add(p,q),r)),pad=1.00006-abs(dot(A,plane));
   const lo=A.map((x,i)=>cell(min(x,B[i],C[i])-pad)),hi=A.map((x,i)=>cell(max(x,B[i],C[i])+pad));
   const item=[...side,...uv[a],...uv[b],...uv[c]];
   for(let i=lo[0];i<=hi[0];i++)for(let j=lo[1];j<=hi[1];j++)for(let k=lo[2];k<=hi[2];k++)
     grid[(i*divisions+j)*divisions+k].push(item)
 }
 return (x,y,z)=>{
   const list=grid[(cell(x)*divisions+cell(y))*divisions+cell(z)];
   for(const a of list){
     const u=x*a[0]+y*a[1]+z*a[2];
     if(u< -1e-8)continue;
     const v=x*a[3]+y*a[4]+z*a[5];
     if(v< -1e-8)continue;
     const w=x*a[6]+y*a[7]+z*a[8];
     if(w< -1e-8)continue;
     const scale=1/(u+v+w);
     return [(u*a[9]+v*a[11]+w*a[13])*scale,(u*a[10]+v*a[12]+w*a[14])*scale]
   }
   throw Error('Missing UV triangle for '+name+' at '+[x,y,z])
 }
}
async function planet(name,width,index=0){
 const source=unpack(name);
 const {info,data}=await sharp(source.image(index)).removeAlpha().toColourspace('srgb').raw().toBuffer({resolveWithObject:true});
 const toUV=reproject(source,name),height=width/2;
 const pixels=Buffer.alloc(width*height*3);
 const W=info.width,H=info.height;
 assert.equal(info.channels,3);
 const rates={mars:[1.15,1.12,1.09],jupiter:[1.212,1.111,1.063],mercury:[1.57,1.5,1.49],saturn:[1.144,1.087,1.008],
   sun:[1.1,.77,.56],uranus:[.874,1.212,1.224],neptune:[.748,.867,1.149],venus:[1.06,.913,.736]}[name];
 const read=(k,p)=>data[k*3+p];
 for(let j=0;j<height;j++)for(let i=0;i<width;i++){
   const rgb=[0,0,0];
   for(let m=0;m<4;m++){
     const lon=((i+(m%2)*.5+.25)/width-.5)*2*PI,lat=(.5-(j+(m>>1)*.5+.25)/height)*PI;
     const [u,v]=toUV(sin(lon)*cos(lat),sin(lat),cos(lon)*cos(lat));
     const x=min(W-1.001,max(0,u*W-.5)),y=min(H-1.001,max(0,v*H-.5));
     const off=floor(y)*W+floor(x),dx=x%1,dy=y%1;
     for(let c=0;c<3;c++){
       const top=read(off,c)*(1-dx)+read(off+1,c)*dx;
       const b=read(off+W,c)*(1-dx)+read(off+W+1,c)*dx;
       rgb[c]+=(top*(1-dy)+b*dy)*.25
     }
   }
   const contrast=name==='jupiter'?1.31:name==='neptune'||name==='venus'?1.179:name==='sun'?1.35:1.119;
   const pivot=name==='mercury'?52:name==='venus'?194:135;
   for(let c=0;c<3;c++)pixels[3*(j*width+i)+c]=byte((pivot+(rgb[c]-pivot)*contrast)*rates[c])
 }
 const file=dest(name+'.jpg');
 const infoOut=await sharp(pixels,{raw:{width,height,channels:3}}).jpeg({quality:94,chromaSubsampling:'4:4:4'}).toFile(file);
 console.log(name,infoOut.width,infoOut.height,infoOut.size);
 if(name==='saturn'){
   await sharp(source.image(1)).resize(1024,16,{fit:'fill'}).png().toFile(dest('rings.png'));
   const profile=await sharp(dest('rings.png')).ensureAlpha().raw().toBuffer();
   fs.writeFileSync(dest('../ring.bin'),profile.subarray(0,4096))
 }
}
// These are views of the same earth at three illustrative lighting states.
// City luminance is sampled from the Black Marble night map. A small
// energy-preserving blur lets thin chains of lights read at arm's length.
async function earth(){
 const width=2048,height=width/2,channels=3;
 const base=await sharp(dest('../earth.jpg')).resize(width,height).removeAlpha().raw().toBuffer();
 const cloud=await sharp(dest('../clouds.png')).ensureAlpha().resize(width,height).raw().toBuffer();
 const noct=await sharp(input('night.jpg')).resize(width,height).removeAlpha().raw().toBuffer();
 const day=Buffer.alloc(width*height*3),twilight=Buffer.alloc(day.length),night=Buffer.alloc(day.length);
 const duskCloud=Buffer.from(cloud);
 const points=Buffer.alloc(width*height);
 for(let i=0;i<points.length;i++){
   const k=i*3;
   points[i]=byte(max(0,noct[k]-33)*1.093*fade(-17,6,noct[k]-noct[k+2])+max(0,noct[k]-127)*.176)
 }
 async function bloom(r){
   const src=sharp(points,{raw:{width,height,channels:1}}).toColourspace('b-w');
   return await src.blur(r).raw().toBuffer()
 }
 const [small,broad]=await Promise.all([bloom(.861),bloom(3.17)]);
 for(let i=0;i<points.length;i++){
   const y=floor(i/width),x=i-y*width,j=i*3;
   const lon=((x+.5)/width-.5)*2*PI,lat=(.5-(y+.5)/height)*PI;
   const mu=cos(lat)*cos(.192)*cos(lon-.305)+sin(lat)*sin(.192);
   const sun=fade(-.193,.227,mu),facing=sqrt(max(0,mu));
   const air=exp(-8.7*abs(mu)),warm=exp(-95*(mu-.049)**2);
   const light=sat((points[i]*1.217+small[i]*1.187+broad[i]*1.447)/255);
   const glow=pow(light,.713);
   const r=base[j],g=base[j+1],b=base[j+2];
   const ocean=fade(5,15,b-.677*r-.32*g)*(1-fade(7,41,r));
   const waterShade=1-.144*cos(3.061*lat)+.137*sin(2.24*lon+sin(4*lat));
   const dr=.933*r+8.119+ocean*1.56;
   const dg=1.117*g+9.67+ocean*(43.7*waterShade+.69*b);
   const db=1.119*b+12.3+ocean*(95.1*waterShade);
   const landLight=.197*noct[j+1];
   const nr=3.9+.068*r+203*glow+34*glow*glow;
   const ng=9.91+.079*g+landLight+127*glow+81*glow*glow;
   const nb=25.46+.114*b+landLight+37.2*glow+97*glow*glow;
   day[j]=byte(dr);day[j+1]=byte(dg);day[j+2]=byte(db);
   night[j]=byte(nr);night[j+1]=byte(ng);night[j+2]=byte(nb);
   const shadows=.726+.437*facing;
   const tint=1.-fade(.038,.191,mu);
   twilight[j]=byte(shadows*dr*sun+nr*(1.-sun)+27*warm);
   twilight[j+1]=byte(shadows*dg*sun+ng*(1.-sun)+7.51*air);
   twilight[j+2]=byte((.78+.353*facing)*db*sun+nb*(1.-sun)+33*air);
   duskCloud[i*4]=byte(28+(cloud[i*4]-28)*sun+67.412*warm);
   duskCloud[i*4+1]=byte(51+(cloud[i*4+1]-51)*sun+14*air);
   duskCloud[i*4+2]=byte(82+(cloud[i*4+2]-82)*sun);
   duskCloud[i*4+3]=byte(cloud[i*4+3]*(1.-.65*tint))
 }
 for(const [name,raw] of Object.entries({day,twilight,night})){
   const info=await sharp(raw,{raw:{width,height,channels}}).jpeg({quality:95,chromaSubsampling:'4:4:4'}).toFile(dest(name+'.jpg'));
   console.log(name,info.size)
 }
 await sharp(duskCloud,{raw:{width,height,channels:4}}).png({compressionLevel:9}).toFile(dest('veil.png'))
}
async function run(){
 const options=new Set(process.argv.slice(3));
 if(!options.size||options.has('earth'))await earth();

 const planets={mercury:1536,venus:1024,mars:1536,jupiter:2048,saturn:1536,uranus:1024,neptune:1024,sun:2048};
 for(const [name,w] of Object.entries(planets)){
   if(!options.size||options.has(name))await planet(name,w,name==='mars'?1:0)
 }
}
run().catch(e=>{console.error(e);process.exitCode=1});
