// Exercise the actual articulated pet, shell, camera and the transition to
// normal care, including slow starts, delayed frames and repeated playback.
'use strict';
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const read=name=>fs.readFileSync(path.join(__dirname,'../app/src/main/assets/scenes',name+'.js'),'utf8');
const T=new Function(read('three.min')+';return THREE')();
const create=new Function(['kit','hatch','buddy'].map(read).join('\n;\n')+';return studio')();
const view=new T.Matrix4(),model=new T.Matrix4();
let frames=0;
function projectedTop(node,camera){
  view.multiplyMatrices(camera.projectionMatrix,camera.matrixWorldInverse);
  let top=-Infinity;
  node.traverseVisible(m=>{
    if(!m.isMesh)return;
    const a=m.geometry.attributes.position.array;
    const b=model.multiplyMatrices(view,m.matrixWorld).elements;
    for(let j=0;j<a.length;j+=3){
      const x=a[j],y=a[j+1],z=a[j+2];
      const height=(b[1]*x+b[5]*y+b[9]*z+b[13])/(b[3]*x+b[7]*y+b[11]*z+b[15]);
      top=Math.max(top,height)
    }
  });
  return top
}
for(let species=0;species<5;species++){
  const s=create(T,82,false,{species,hatch:1,crack:false});
  const get=n=>{const p=s.root.getObjectByName(n);assert(p,n);return p};
  const shell=get('Hatching'),lid=get('ShellCap'),part=get('ShellLeft'),base=get('Pedestal'),pet=s.buddy;
  const originalScale=pet.scale.y;
  s.view.aspect=s.camera.aspect=440/180;
  function draw(t){
    s.view.time=t;
    s.draw(t,.04,t);
    s.root.updateMatrixWorld(true);s.camera.updateMatrixWorld(true);
    s.root.traverseVisible(o=>assert(o.matrixWorld.elements.every(Number.isFinite),o.name));
    frames++
  }
  for(const t of [0,4,20]){
    draw(t);
    assert(!pet.visible && !base.visible && shell.visible && lid.visible);
    assert.equal(s.hatching.age,0);
    assert.equal(s.hatching.phase,0)
  }
  s.state.crack=true;
  let phases=new Set(),top=0,peakTime=0;
  for(let n=0;n<=152;n++){
    const u=n/40;
    draw(20+u);
    assert(Math.abs(s.hatching.age-u)<1e-5);
    phases.add(s.hatching.phase);
    if(u<1.04)assert(!pet.visible && !base.visible);
    if(u>1.38 && u<1.8)assert(pet.visible && part.visible && !base.visible);
    if(u>2.15 && u<2.32)assert(pet.position.y>1 && part.position.x<-.3 && base.visible);
    if(u>2.89)assert(!lid.visible && !part.visible && base.visible && pet.visible);
    if(pet.visible){
      const y=projectedTop(pet,s.camera);
      if(y>top){top=y;peakTime=u}
    }
  }
  // The idle pose depends on scene uptime. Sample the leap with different
  // load times too, including the wider view used by the tallest companion.
  for(const start of [26.07,29.41,33.55,37.92,42.68]){
    s.state.hatch++;
    draw(start);
    for(let n=0;n<=19;n++){
      const u=2.15+n*.02;
      draw(start+u);
      const y=projectedTop(pet,s.camera);
      if(y>top){top=y;peakTime=u}
    }
  }
  console.log('species',species,'top',top.toFixed(4),'at',peakTime);
  assert(top<.95,'Keep ears and sprouts clear of the top edge');
  assert.deepEqual([...phases],[1,2,3,4,5]);
  for(const [index,age] of [0,.75,1.16,1.61,2.29,2.73,3.28,4].entries()){
    const start=48+index*5;
    s.state.hatch=index+7;
    s.state.crack=false;
    draw(start);
    assert(!pet.visible && !base.visible && shell.visible && part.visible);
    s.state.crack=true;draw(start+.2);draw(start+.2+age);
    s.state.hatch=0;s.state.crack=false;
    draw(start+.3+age);
    assert.equal(s.hatching.age,-1);
    assert(!shell.visible && pet.visible && base.visible && get('Air10').visible);
    assert.equal(pet.scale.y,originalScale);
    assert.equal(pet.position.y,.254);
    assert.equal(base.position.y,0);
    assert.equal(base.scale.y,1)
  }
  s.release();
}
const regular=create(T,82,false,{species:0});
assert(!regular.hatching && !regular.root.getObjectByName('Hatching'));
regular.release();
console.log(frames+' frames, 5 companions, 40 interruptions/replays and normal care OK');
