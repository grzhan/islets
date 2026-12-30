// Check particle clearance and the heat controls over a full updraft.
// Bounds use the outermost vertices of every flame, including transparent tips.
'use strict';
const assert=require('node:assert/strict'),path=require('node:path'),fs=require('node:fs');
const get=n=>fs.readFileSync(path.resolve(__dirname,'../app/src/main/assets/scenes',n+'.js'),'utf8');
const T=new Function(get('three.min')+';return THREE')();
const make=new Function(get('kit')+'\n'+get('fire')+'\nreturn studio')();
const fire=make(T,111,true),root=fire.root;
const rest=new T.Box3().setFromObject(root,true);
// Match the animated envelope and tap target in Miniatures.kt.
const span=new T.Vector3(3.35,3.5,3.35),center=new T.Vector3(0,1.48,0);
assert(span.x>rest.max.x*2&&span.z>rest.max.z*2);
const factor=Math.min(.88/Math.max(span.x,span.z),.727/span.y);
const moving=[],textures=new Set();
root.traverse(o=>{
  if(o.material?.map){
    assert(o.material.map.isDataTexture);
    const tex=o.material.map;
    assert.equal(tex.colorSpace,T.SRGBColorSpace);
    if(!textures.has(tex)){
      textures.add(tex);
      tex.addEventListener('dispose',()=>textures.delete(tex))
    }
  }
  if(!o.isMesh)return;
  let node=o;
  while(node.parent!==root)node=node.parent;
  if(node.name==='Hearth'||node.name==='Skewer')return;
  assert.match(node.name,/^(Ember|Flame|FlameJet|Kindle)\d+$/);
  o.geometry.computeBoundingBox();
  moving.push(o)
});
const pulse=[],tip=new T.Vector3(),test=new T.Box3();
const {carrier,roll,states}=fire.roast;
assert(!carrier.visible);
assert.equal(states.length,2);
const corners=[];
roll.traverse(m=>{
  if(!m.isMesh)return;
  // A circumscribed 24-sided cylinder encloses the actual rod or
  // candy through a full flip. A rotated cuboid overstates the radius.
  const rel=roll.matrixWorld.clone().invert().multiply(m.matrixWorld);
  let low=Infinity,high=-Infinity,radius=0;
  const attr=m.geometry.attributes.position;
  for(let i=0;i<attr.count;i++){
    tip.fromBufferAttribute(attr,i).applyMatrix4(rel);
    low=Math.min(low,tip.x);
    high=Math.max(high,tip.x);
    radius=Math.max(radius,Math.hypot(tip.y,tip.z))
  }
  const r=radius/Math.cos(Math.PI/24);
  for(const x of [low,high])for(let i=0;i<24;i++){
    const a=i*Math.PI/12;
    corners.push(new T.Vector3(x,r*Math.sin(a),r*Math.cos(a)))
  }
});
for(const side of states){
  assert.equal(side.length,8);
  assert.deepEqual(side.map(q=>q.visible),[true,false,false,false,false,false,false,false]);
}
const box=new T.Box3();
let spins=0;
for(const x of [-.904,.5])for(const y of [1.756,1.922,2.241,2.521]){
  for(const z of [.113,.276,.489,.704,.955,1.12,1.241]){
    carrier.position.set(x,y,z);
    carrier.rotation.set(0,-.499-.168*(z-.704),.156-.078*(y-1.794),'YXZ');
    carrier.updateMatrixWorld(true);
    for(let n=0;n<40;n++){
      roll.rotation.x=n*Math.PI/20;
      roll.updateMatrixWorld();
      for(const p of corners)box.expandByPoint(tip.copy(p).applyMatrix4(roll.matrixWorld));
      spins++
    }
  }
}
for(const point of [box.min,box.max]){
  const world=point.clone().sub(center).multiplyScalar(factor).add(new T.Vector3(0,.046,0));
  assert(world.toArray().every(c=>Math.abs(c)<.47),'Skewer clearance '+world.toArray())
}
const wood=new T.Box3().setFromObject(root.getObjectByName('Hearth'),true);
assert(box.min.y>wood.max.y+.018,'Clearance from logs '+(box.min.y-wood.max.y));
console.log('Skewer poses',spins,box.min.toArray(),box.max.toArray());
for(let h=0;h<=2;h++){
  const box=rest.clone();
  fire.state.heat=h;
  let mean=0;
  const count=3200;
  const jets=Array.from({length:9},(_,i)=>root.getObjectByName('FlameJet'+i));
  const pilot=root.getObjectByName('Flame0');
  for(let i=0;i<count;i++){
    const t=i*.036471;
    fire.view.time=t;
    if(i%139===0||i%371<14)fire.tap();
    fire.draw(t);
    root.updateMatrixWorld(true);
    if(i%139>60)mean+=pilot.scale.y;
    for(const jet of jets){
      assert(jet.scale.x>0 && jet.scale.y>0 && jet.position.y>.38);
      assert(Math.hypot(jet.position.x,jet.position.z)<1.226)
    }
    for(const m of moving){
      test.copy(m.geometry.boundingBox).applyMatrix4(m.matrixWorld);
      if(box.containsBox(test))continue;
      const p=m.geometry.attributes.position;
      for(let j=0;j<p.count;j++)box.expandByPoint(tip.fromBufferAttribute(p,j).applyMatrix4(m.matrixWorld))
    }
  }
  const relative=pt=>pt.clone().sub(center).multiplyScalar(factor).add(new T.Vector3(0,.046,0)).toArray();
  const lo=relative(box.min),hi=relative(box.max);
  pulse.push(mean);
  console.log(h,count,lo.map(v=>v.toFixed(3)),hi.map(v=>v.toFixed(3)),mean.toFixed(1));
  assert(lo[1]>-.339&&lo.every(c=>c>-.47)&&hi.every(c=>c<.47),'Fire left the shared volume')
}
assert(pulse[1]>pulse[0]*1.16&&pulse[2]>pulse[1]*1.1);
assert(textures.size>30);
fire.release();
assert.equal(textures.size,0,'Leaked procedural textures');
const room=make(T,75,false);
assert.equal(room.candles.length,4);
room.prepareGL();
for(let i=0;i<140;i++){
  room.state.heat=i%3;
  room.view.time=i*.041;
  if(i%4===0)room.tap();
  room.draw(room.view.time);
  assert.equal(room.glow.heat.value,i%3);
  for(const {wick,l} of room.candles)assert(wick.scale.y>.5&&l.intensity>0)
}
room.release();
console.log('Hearth heat, rising jets, particle clearance and texture disposal OK')
