// Offline diffuse contact bake for the native glTF assets. Render the
// static parts into a Fibonacci sphere of orthographic depth buffers, then
// estimate short-range cosine-weighted obscurance at every sample. The
// runtime needs only an ordinary base-color texture. No lightmaps are
// projected onto roaming animals, broken glass silhouettes or particles.
'use strict';
const assert=require('node:assert/strict');
const settings={
 111:{radius:.46,skip:/^(Flame|Ember|Glow|Skewer|Kindle)/},
 112:{radius:1.04,skip:/^(Bubble|Swimmer|Feed|Silt|Shine|Ray|Valve|Pearl|Hermit)/},
 113:{radius:.51,skip:/^(Rain|Moisture|Drop|Harvest|Citrus|Butterfly|Drift|WinterLid|PoolWave)/},
 114:{radius:.086,skip:/^(Axis|Tilt|SunHand|MoonHand)/},
 115:{radius:.436,skip:/^(Flurry|Drops|Bolt|Night|Snowcap|Sun|Cloud)/},
 117:{radius:.359,skip:/^(Eyes|Closed|Grin|Joy|Snack|Dream|Mouth|Delight)/},
 118:{radius:.537,skip:/^(Veil|Rainbow|Moonbow|Puffin|Fall|Gulls|Mist|Mill|Lanterns|Drops|Bubble|Spindrift)/},
 // Only bake stationary occlusion. The rolling barrel, ship and figure
 // need their shading to travel with them, independent of the idle pose.
 124:{radius:.23,skip:/^(Drum|Turntable|Winder|Gear|Tine)/},
 125:{radius:.127,skip:/^(Body|LHip|RHip)/}
};

function bakeContact({T,root,id},input={}){
 const cfg=settings[id];
 if(!cfg)return new Map();
 root.updateMatrixWorld(true);
 const baked=sampleCluster(T,root,cfg,input);
 if(id===124||id===125){
   // Give each rigid part its own depth field. A shadow between two
   // fingers travels with the hand, but the mast never stains the lid.
   root.traverse(o=>{
     if(!o.isGroup||!o.name||o===root||o.name==='Plinth'||o.name==='Lid'||/^(Pin|Tine)/.test(o.name))return;
     const local=sampleCluster(T,o,{radius:id===125?.085:.157,skip:/.+/},
       {size:input.size||320,samples:input.samples||72});
     for(const [m,ao] of local)baked.set(m,ao)
   })
 }
 return baked
}
function sampleCluster(T,root,cfg,input){
 const baked=new Map();
 const side=input.size||768,count=input.samples||144;
 const groups=[];
 const v=new T.Vector3(),n=new T.Vector3(),matrix=new T.Matrix3(),bounds=new T.Box3();
 let N=0,K=0;
 function collect(o){
   if(o!==root&&cfg.skip.test(o.name))return;
   if(o.isMesh&&o.material.opacity>.98&&o.material.userData.finish!==2&&!o.userData.texture){
     const g=o.geometry;
     groups.push([o,N]);
     N+=g.attributes.position.count;K+=g.index?.count||g.attributes.position.count
   }
   for(const child of o.children)collect(child)
 }
 collect(root);
 if(!N)return baked;
 const field=()=>new Float32Array(N);
 const x=field(),y=field(),z=field(),nx=field(),ny=field(),nz=field();
 const sx=field(),sy=field(),sz=field(),weight=field(),sum=field();
 const ids=new Uint32Array(K),depth=new Float32Array(side*side);
 let q=0;
 for(const [o,base] of groups){
   const g=o.geometry,{position,normal}=g.attributes;
   matrix.getNormalMatrix(o.matrixWorld);
   for(let j=0;j<position.count;j++){
     v.fromBufferAttribute(position,j).applyMatrix4(o.matrixWorld);
     n.fromBufferAttribute(normal,j).applyNormalMatrix(matrix);
     bounds.expandByPoint(v);
     const i=base+j;
     x[i]=v.x;y[i]=v.y;z[i]=v.z;
     nx[i]=n.x;ny[i]=n.y;nz[i]=n.z
   }
   const indices=g.index?.array;
   for(let i=0;i<(indices?.length??position.count);i++)ids[q++]=base+(indices?indices[i]:i)
 }
 assert.equal(q,K);
 const origin=bounds.getCenter(v);
 const span=bounds.getSize(new T.Vector3()).length();
 const px=(side-6)/span;
 for(let i=0;i<N;i++){
   x[i]-=origin.x;y[i]-=origin.y;z[i]-=origin.z
 }
 function raster(){
   // Ortho z can be linearly interpolated. All points are inside the
   // same bounding sphere with three spare pixels on every side.
   for(let j=0;j<K;j+=3){
     const a=ids[j],b=ids[j+1],c=ids[j+2];
     const xa=sx[a],ya=sy[a],xb=sx[b],yb=sy[b],xc=sx[c],yc=sy[c];
     const i0=Math.ceil(Math.min(xa,xb,xc)),i1=Math.floor(Math.max(xa,xb,xc));
     const j0=Math.ceil(Math.min(ya,yb,yc)),j1=Math.floor(Math.max(ya,yb,yc));
     if(i0>i1||j0>j1)continue;
     const det=(xb-xa)*(yc-ya)-(xc-xa)*(yb-ya);
     if(Math.abs(det)<1.e-8)continue;
     const ux=(yc-ya)/det,uy=(xa-xc)/det,vx=(ya-yb)/det,vy=(xb-xa)/det;
     const za=sz[a],db=sz[b]-za,dc=sz[c]-za;
     for(let row=j0;row<=j1;row++){
       let u=ux*(i0-xa)+uy*(row-ya),v=vx*(i0-xa)+vy*(row-ya);
       let index=row*side+i0;
       for(let col=i0;col<=i1;col++,index++,u+=ux,v+=vx){
         if(u>=0&&v>=0&&u+v<=1){
           const h=za+u*db+v*dc;
           if(h>depth[index])depth[index]=h
         }
       }
     }
   }
 }
 const inv=1/cfg.radius;
 for(let j=0;j<count;j++){
   const a=j*2.399963229728653,ey=1-(2*j+1)/count,w=Math.sqrt(1-ey*ey);
   const c=Math.cos(a),s=Math.sin(a),ex=s*w,ez=c*w;
   const ax=px*c,az=-px*s,bx=-px*s*ey,by=px*w,bz=-px*ey*c;
   for(let i=0;i<N;i++){
     sx[i]=x[i]*ax+z[i]*az+side*.5;
     sy[i]=x[i]*bx+y[i]*by+z[i]*bz+side*.5;
     sz[i]=x[i]*ex+y[i]*ey+z[i]*ez
   }
   depth.fill(-1.e7);
   raster();
   for(let i=0;i<N;i++){
     const d=nx[i]*ex+ny[i]*ey+nz[i]*ez;
     if(d<=.053)continue;
     weight[i]+=d;
     const k=Math.round(sy[i])*side+Math.round(sx[i]);
     const h=depth[k]-sz[i];
     if(h<(.74/d+.126)/px)continue;
     const v=Math.max(0,1-h*inv);
     sum[i]+=d*(.17+.83*v*v*(3-2*v))
   }
 }
 for(let i=0;i<N;i++)sum[i]=Math.min(1,sum[i]/(weight[i]||1));
 // Suppress isolated raster outliers while respecting hard normal seams.
 const delta=field();weight.fill(0);
 for(let i=0;i<K;i++){
   const a=ids[i],b=ids[i%3===2?i-2:i+1];
   const dot=nx[a]*nx[b]+ny[a]*ny[b]+nz[a]*nz[b];
   if(dot<.48)continue;
   const u=(sum[b]-sum[a])*dot;
   delta[a]+=u;delta[b]-=u;weight[a]+=dot;weight[b]+=dot
 }
 for(let i=0;i<N;i++)sum[i]=Math.min(1,Math.max(0,sum[i]+.27*delta[i]/(weight[i]||1)));
 for(const [g,b] of groups)baked.set(g,sum.subarray(b,b+g.geometry.attributes.position.count));
 return baked
}
module.exports=bakeContact;
