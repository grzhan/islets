// Pose coverage for the toy at rest, mid-hop, feeding and asleep.
// Rasterize the fixed set into an overhead height map, in toy units.
// The highest static ornament must stay clear of any moving appendage.
'use strict';
const assert=require('node:assert/strict'),path=require('node:path'),fs=require('node:fs');
const get=n=>fs.readFileSync(path.resolve(__dirname,'../app/src/main/assets/scenes',n+'.js'),'utf8');
const T=new Function(get('three.min')+';return THREE')();
const make=new Function(get('kit')+'\n'+get('buddy')+'\nreturn studio')();
const extent=1.45,size=420,dots=size/(2*extent);
const axis=v=>size*.5+dots*v;
function field(g){
 const z=new Float32Array(size*size);
 let ceiling=0;
 const points=[new T.Vector3(),new T.Vector3(),new T.Vector3()];
 g.traverseVisible(m=>{
  if(!m.isMesh)return;
  const geo=m.geometry,attr=geo.attributes.position,idx=geo.index?.array,length=idx?.length??attr.count;
  for(let j=0;j<length;j+=3){
   const [a,b,c]=points;
   for(let k=0;k<3;k++){
     const p=points[k];
     p.fromBufferAttribute(attr,idx?idx[j+k]:j+k).applyMatrix4(m.matrixWorld);
     p.x=axis(p.x);p.z=axis(p.z)
   }
   if(Math.max(a.y,b.y,c.y)<.285)continue;
   const dx=b.x-a.x,dz=b.z-a.z,ex=c.x-a.x,ez=c.z-a.z,det=dx*ez-ex*dz;
   if(Math.abs(det)<1e-10)continue;
   const x0=Math.max(0,Math.ceil(Math.min(a.x,b.x,c.x))),x1=Math.min(size-1,Math.floor(Math.max(a.x,b.x,c.x)));
   const z0=Math.max(0,Math.ceil(Math.min(a.z,b.z,c.z))),z1=Math.min(size-1,Math.floor(Math.max(a.z,b.z,c.z)));
   for(let r=z0;r<=z1;r++)for(let l=x0;l<=x1;l++){
     const u=((l-a.x)*ez-(r-a.z)*ex)/det,v=((r-a.z)*dx-(l-a.x)*dz)/det;
     if(u<0||v<0||u+v>1)continue;
     const y=(1-u-v)*a.y+u*b.y+v*c.y;
     z[r*size+l]=Math.max(z[r*size+l],y);
     ceiling=Math.max(y,ceiling)
   }
  }
 });
 return (x,y,h)=>{
   if(y>ceiling+.01)return -1;
   const a=Math.round(axis(x)),b=Math.round(axis(h));
   return a<0||a>=size||b<0||b>=size?-1:z[b*size+a]-y
 }
}
const checks=[];
for(let hat=0;hat<=4;hat++)for(let species=0;species<5;species++){
 const volume=hat===0;
 const s=make(T,volume?117:82,volume,{species,hat}),g=s.root;
 g.updateMatrixWorld(true);
 const height=field(g.getObjectByName('Pedestal'));
 const locate=name=>g.getObjectByName(name);
 const snack=locate('Snack'),mouth=locate('Joy'),avatar=locate('Buddy');
 const bite=new T.Vector3(),origin=new T.Vector3();
 for(const side of ['L','R']){
   assert(locate('Arm'+side));
   if(species!==3)assert(locate('Wrist'+side),'Missing paw joint');
   if(species===4)assert(locate('Wing'+side),'Missing wing joint')
 }
 const bad={},p=new T.Vector3(),summary={};
 let frames=0,bounds=new T.Box3();
 const pose=(t,type)=>{
   s.view.time=t;s.draw(t,.017,t);g.updateMatrixWorld(true);
   frames++;
   if(type==='snack'&&t>=32.96&&t<33.06){
     assert(snack.visible&&mouth.visible);
     snack.getWorldPosition(origin);
     mouth.localToWorld(bite.set(0,0,.035));
     assert(origin.distanceTo(bite)<.006,'Treat must reach the mouth, even on a tilted head')
   }
   assert(avatar.position.y>=.254-1e-5,'Hop traveled below the floor');
   g.traverseVisible(m=>{
     if(!m.isMesh||m.parent===g||m.parent.name==='Pedestal')return;
     const pos=m.geometry.attributes.position;
     const name=m.parent.name;
     if(!m.geometry.boundingBox)m.geometry.computeBoundingBox();
     const box=m.geometry.boundingBox.clone().applyMatrix4(m.matrixWorld);
     if(box.min.y>.912&&(!volume||bounds.containsBox(box)))return;
     for(let j=0;j<pos.count;j++){
       p.fromBufferAttribute(pos,j).applyMatrix4(m.matrixWorld);
       if(volume)bounds.expandByPoint(p);
       const cross=height(p.x,p.y,p.z);
       if(cross<.002)continue;
       const k=name+'_'+type;
       const info=bad[k]||{depth:-1};
       if(info.depth<cross)bad[k]={depth:cross,x:p.x,y:p.y,z:p.z,t}
     }
   })
 };
 for(let i=0;i<141;i++)pose(i*.079,'idle');
 s.state.asleep=true;
 for(let i=0;i<56;i++)pose(12+i*.08,'sleep');
 s.state.asleep=false;
 for(let j=0;j<3;j++){
   const time=18+j*3.86;
   s.view.time=time;s.tap(j*.5);
   for(let i=0;i<66;i++)pose(time+i*.036,'play')
 }
 s.view.time=32;s.sync({event:1,eventKind:1},{event:0});
 for(let i=0;i<70;i++)pose(32+i*.032,'snack');
 for(const [name,obj] of Object.entries(bad)){
   summary[name]=Object.values(obj).map(x=>+x.toFixed(3))
 }
 if(volume){
   // Mirror the actual Shared Space bounds in Miniatures.kt.
   const scale=Math.min(.88/3.22,.727/2.8);
   const low=bounds.min.clone().add(new T.Vector3(0,-1.32,0)).multiplyScalar(scale);
   const high=bounds.max.clone().add(new T.Vector3(0,-1.32,0)).multiplyScalar(scale);
   low.y+=.046;high.y+=.046;
   assert(low.toArray().every(x=>x>-.475)&&high.toArray().every(x=>x<.475),
     'Moving parts leave the volume for pet '+species);
 }
 console.log(species,hat,frames,JSON.stringify(summary));
 checks.push(...Object.keys(bad))
}
assert.equal(checks.length,0,'An ornament may intersect a moving part');
