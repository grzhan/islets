// Regenerate library artwork with node tools/check-atelier.cjs --art
const {chromium}=require("playwright"),fs=require('fs'),path=require("path"),assert=require('assert/strict');
const dir=path.resolve(__dirname,'../app/src/main/assets/scenes');
const src=f=>fs.readFileSync(path.join(dir,f+'.js'),'utf8');
(async()=>{
 const browser=await chromium.launch({channel:process.env.ISLETS_BROWSER||'msedge',args:['--enable-unsafe-swiftshader','--use-angle=swiftshader']});
 try{
  for(const id of [123,124,125]){
   const art=process.argv.includes('--art');
   const page=await browser.newPage({deviceScaleFactor:art?2:1,viewport:{width:id===123?880:760,height:id===123?422:588}});
   page.on('pageerror',e=>console.error(e));
   await page.setContent('<style>body{margin:0}canvas{display:block}</style><canvas></canvas>');
   await page.addScriptTag({content:'window.CONFIG='+JSON.stringify({id,gpu:false,demo:art,initial:{frozen:true}})+';\n'+['three.min','kit','atelier',id===125?'mannequin':'musicbox','viewer'].map(src).join('\n;\n')});
   await page.waitForFunction(()=>window.renderState.ok,null,{timeout:8000});
   const frame=await page.evaluate(()=>window.renderState);
   console.log(id,frame.triangles,frame.calls);
   assert(frame.calls<=68 && frame.triangles<180000);
   if(art){
     const data=await page.evaluate(()=>{
       const c=document.querySelector('canvas');
       // Force rendering and capture inside the same frame.
       return new Promise(resolve=>{
         window.redrawScene();
         requestAnimationFrame(()=>{
           const out=document.createElement('canvas');
           out.width=innerWidth;out.height=innerHeight;
           const ctx=out.getContext('2d');
           ctx.imageSmoothingQuality='high';ctx.drawImage(c,0,0,out.width,out.height);
           resolve(out.toDataURL('image/webp',.966).split(',')[1])
         })
       })
     });
     const bytes=Buffer.from(data,'base64');
     assert(bytes.length>4000);
     fs.writeFileSync(path.join(dir,'art','p'+id+'_0.webp'),bytes);
   }
   const maxEdge=await page.evaluate(()=>{
     const s=window.currentScene,p=new THREE.Vector3();
     let edge=0;
     // Sweep the fully wound and edge-on views at the drag limits.
     for(const pitch of [-.65,0,.65])for(let i=0;i<16;i++){
       s.view.pitch=pitch;s.view.yaw=i*Math.PI/8;
       s.sync?.({...s.state,beat:i*2});
       s.draw(0,0);s.camera.updateMatrixWorld(true);s.root.updateMatrixWorld(true);
       s.root.traverse(m=>{
         if(!m.isMesh||m.material.transparent)return;
         const pos=m.geometry.attributes.position;
         const transform=new THREE.Matrix4().multiplyMatrices(s.camera.projectionMatrix,s.camera.matrixWorldInverse).multiply(m.matrixWorld);
         for(let j=0;j<pos.count;j++){
           p.fromBufferAttribute(pos,j).applyMatrix4(transform);
           edge=Math.max(edge,Math.abs(p.x),Math.abs(p.y))
         }
       })
     }
     s.view.pitch=s.view.yaw=0;
     return edge
   });
   console.log('Edge',id,maxEdge.toFixed(4));
   assert(maxEdge<.99,'Model clipped while orbiting '+id);
   await page.evaluate(()=>{
     window.interact(1,.25,.16);
     window.updateState({playing:true,frozen:false,step:320,beat:1,notes:[-1,7,6,5,4,3,2,1,0,1,2,3,4,5,6,7]})
   });
   await page.waitForFunction(()=>window.renderState.frames>=5,null,{timeout:8000});
   assert.deepEqual(await page.evaluate(()=>window.renderState.errors),[]);
   if(id!==125)assert(await page.evaluate(()=>{
     const part=n=>window.currentScene.root.getObjectByName(n);
     return !part('Pin0').visible && Math.abs(part('Pin1').position.x-.4025)<.0001 &&
       part('Drum').rotation.x>2.19 && part('GearPinion').rotation.x<0 &&
       part('GearCrown').rotation.x<0 && part('GearSmall').rotation.x>0
   }));
   await page.close()
  }
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
