// Four seasonal rigs, one footprint. Exercise the actual scene graph
// used by the glTF baker including occluded joints and watering paths.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const dir=path.resolve(__dirname,'../app/src/main/assets');
const read=n=>fs.readFileSync(path.join(dir,'scenes',n+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const make=new Function(read('kit')+'\n'+read('plant')+'\nreturn studio;')();
const slices=new Float32Array(440);
const pt=new T.Vector3();
let samples=0,images=0,maxExtent=0;
function verify(season){
 const name='113_'+season+'.glb';
 const binary=fs.readFileSync(path.join(process.env.ISLETS_DEST||path.join(dir,'models'),name));
 const data=JSON.parse(binary.toString('utf8',20,20+binary.readUInt32LE(12)));
 const scene=make(T,113,true,{season});
 const find=id=>{const o=scene.root.getObjectByName(id);assert(o,id);return o};
 const names=new Set(data.nodes.map(n=>n.name));
 for(const o of data.nodes)if(!o.name.startsWith('Part_')&&o.name!=='Miniature')find(o.name);
 scene.root.traverse(o=>{
   if(o.name&&o.getObjectByProperty('isMesh',true))assert(names.has(o.name),o.name)
 });
 const dims=data.images.map(o=>data.bufferViews[o.bufferView]).map(v=>{
   const start=20+binary.readUInt32LE(12)+8+(v.byteOffset||0);
   return [binary.readUInt32BE(start+16),binary.readUInt32BE(start+20)]
 });
 for(const pair of dims)assert(Math.max(...pair)<=2048,name+' texture '+pair);
 const nodes=new Map(data.nodes.map(n=>[n.name,n]));
 let minY=99,maxY=-99,radius=0;
 function pose(t){scene.view.time=t;scene.draw(t);scene.root.updateMatrixWorld(true)}
 pose(0);scene.tap();
 for(let i=0;i<17;i++){
   const anchor=find('Line'+i),drop=find('Drop'+i),hit=find('Impact'+i);
   const expected=nodes.get('Line'+i).translation;
   assert(expected&&expected.every((x,k)=>Math.abs(x-anchor.position.toArray()[k])<1e-6));
   const time=i*.078+1.082;
   pose(time-.0001);assert(drop.visible&&!hit.visible);
   const v=drop.getWorldPosition(new T.Vector3());
   pose(time+.124);assert(!drop.visible&&hit.visible&&hit.scale.y>.68);
   assert(v.distanceTo(hit.position)<.003);
   pose(time+.326);assert(!hit.visible)
 }
 pose(3.121);
 assert(!find('Rain').visible&&!find('Moisture').visible);
 if(season!==3){
   for(let i=0;i<2;i++)assert(Math.abs(find('PoolWave'+i).position.y-.503)<.016)
 }
 if(!season){
   const basket=find('Basket');
   assert.deepEqual(basket.position.toArray(),[-.102,.506,.932]);
   assert.equal(data.nodes.filter(n=>/^Citrus\d+$/.test(n.name)).length,32);
   for(let i=0;i<32;i++){
     const orange=find('Citrus'+i);
     assert(/^Crown[0-7]$/.test(orange.parent.name));
     assert.equal(find('Rind'+i).parent,orange);
     assert(nodes.get('Citrus'+i).children.some(k=>data.nodes[k].name==='Rind'+i))
   }
   const spots=[];
   for(let i=0;i<6;i++){
     const o=find('Harvest'+i);
     assert(!o.visible&&o.parent===basket.parent);
     const a=i*Math.PI*.4,b=basket.position;
     const offset=o.position.clone().sub(b);
     const center=i===5?[0,.221,0]:[.136*Math.sin(a),.127,.136*Math.cos(a)];
     assert(offset.distanceTo(new T.Vector3(...center))<1e-5);
     for(const p of spots)assert(p.distanceTo(offset)>.156);
     spots.push(offset)
   }
   for(let i=0;i<17;i++){
     const x=find('Line'+i).position.clone().sub(basket.position);
     assert(Math.hypot(x.x,x.z)>.32,'rain crosses basket '+i)
   }
   pose(9.49);const body=find('Butterfly');
   const landed=body.position.clone();
   pose(9.996);assert(landed.distanceTo(body.position)<.00001);
   assert(find('Nectar').scale.y>.941);
   scene.tap();
   pose(9.996);assert(body.position.distanceTo(landed)<.0001);
   let p=landed;
   for(let j=1;j<31;j++){
     pose(9.996+j/60);
     assert(body.position.distanceTo(p)<.129);
     p=body.position.clone()
   }
   assert(body.position.y>1&&find('Nectar').scale.y<.221)
 }else if(season===3){
   pose(3.305);assert(find('WinterLid0').visible&&find('WinterLid1').visible);
   pose(3.61);assert(!find('WinterLid0').visible&&!find('WinterLid1').visible);
   for(let i=0;i<30;i++){
     pose(3.67+i*.226);
     assert(Math.abs(find('WinterWing0').rotation.x+find('WinterWing1').rotation.x)<1e-6)
   }
 }
 // Include one full mesh per season, then reposition all wind, flower,
 // watering and animal joints. Force several unsynchronised rain events.
 for(let i=0;i<=229;i++){
   const t=14.63+i*.167723;
   if(i%43===3){scene.view.time=t;scene.tap()}
   pose(t);
   scene.root.traverseVisible(m=>{
     if(!m.isMesh)return;
     if(i>0&&m.parent.name==='Planter')return;
     const p=m.geometry.attributes.position;
     const stride=(!i||i===9||p.count<800)?1:p.count<8000?5:29;
     for(let j=i%stride;j<p.count;j+=stride){
       pt.fromBufferAttribute(p,j).applyMatrix4(m.matrixWorld);
       const {x,y,z}=pt,r=Math.hypot(x,z),k=Math.floor((y+.42)*100);
       assert(Number.isFinite(r+y)&&k>=0&&k<slices.length);
       radius=Math.max(radius,r);maxY=Math.max(maxY,y);minY=Math.min(minY,y);
       slices[k]=Math.max(slices[k],r);samples++
     }
   })
 }
 console.log(name,dims[0].join('x'),'vertical',minY.toFixed(3),maxY.toFixed(3),'horizontal radius',radius.toFixed(4));
 if(season===3){
   // For a full yaw orbit the horizontal projection reaches its maximum
   // at the tangent. The vertical extrema occur at near and far edges.
   for(const aspect of [.62,.748,1,1.16,1.5,2.21,3])for(let j=0;j<65;j++){
     const camera=scene.camera;
     camera.aspect=scene.view.aspect=aspect;scene.view.yaw=-.19;
     scene.view.pitch=-.91+(1.76*j)/64;scene.draw(j*.15);
     const a=.214+scene.view.pitch*.71,cs=Math.cos(a),sn=Math.sin(a);
     const D=camera.position.z*cs+camera.position.y*sn,H=camera.position.y*cs-camera.position.z*sn;
     const f=1/Math.tan(camera.fov*Math.PI/360);
     for(let i=0;i<slices.length;i++){
       const r=slices[i];if(!r)continue;
       for(const y of [i*.01-.42,i*.01-.41]){
         const d=D-y*sn,dy=y*cs-H;
         maxExtent=Math.max(maxExtent,f*r/(aspect*Math.sqrt(d*d-r*r*cs*cs)),
          f*Math.abs(dy-r*sn)/(d-r*cs),f*Math.abs(dy+r*sn)/(d+r*cs))
       }
     }
     images++
   }
 }
 return {maxY,minY,radius}
}
const envelopes=[0,1,2,3].map(verify);
if(process.env.ISLETS_PROFILE)console.log(Array.from({length:18},(_,j)=>Math.max(...slices.slice(42+j*20,62+j*20)).toFixed(3)))
console.log(samples,'vertex samples,',images,'camera orbits, projected extent',maxExtent.toFixed(4));
for(const e of envelopes)assert(e.radius<2.26&&e.maxY<3.536&&e.minY>-.074);
assert(maxExtent<.988);
console.log('PASS 4 rigs, 68 falls onto matched surfaces, blink, perch and escape');
