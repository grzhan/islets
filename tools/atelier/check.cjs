'use strict';
const {chromium}=require("playwright"),{pathToFileURL}=require('url'),path=require('path');
const assert=require('node:assert/strict');
(async()=>{
 const browser=await chromium.launch({channel:process.env.ISLETS_BROWSER||'msedge',args:['--enable-unsafe-swiftshader','--use-angle=swiftshader']});
 try{
 const errors=[];
 if(process.argv.includes('--shots'))require('node:fs').mkdirSync('build/atelier-test',{recursive:true});
 const p=await browser.newPage({viewport:{width:1120,height:800},hasTouch:true});
 p.on('pageerror',e=>{errors.push(e.message);console.error(e.stack)});p.on('console',m=>{if(m.type()==='error')errors.push(m.text())});
 const url=pathToFileURL(path.resolve('build/deliverables/Islets-Pose.html')).href;
 await p.goto(url);
 const next=async()=>p.evaluate(()=>new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(()=>r(true)))));
 const capture=async f=>{await next();if(process.argv.includes('--shots'))await p.screenshot({path:'build/atelier-test/'+f+'.png'})};
 const angles=()=>p.evaluate(()=>joints.map(n=>scene.root.getObjectByName(n).rotation.toArray().slice(0,3)));
 const screen=async(name,y,z=0)=>p.evaluate(([name,y,z])=>{
   const v=scene.root.getObjectByName(name).localToWorld(new THREE.Vector3(0,y,z)).project(scene.camera);
   return [(v.x+1)*innerWidth/2,(1-v.y)*innerHeight/2]
 },[name,y,z]);
 const drag=async(name,dy,dx,delta,z=0)=>{
  const start=await screen(name,dy,z);
  await p.mouse.move(...start);
  await p.mouse.down();await p.mouse.move(start[0]+dx,start[1]+delta,{steps:4});
  await next();console.log(name,'picked',await p.textContent('#tag'));
  await p.mouse.up();await next();
  return (await screen(name,dy,z)).map((v,i)=>Math.round(v-start[i]))
 };
 await next();
 assert(await p.evaluate(()=>figure));
 const first=await angles();
 let change=await drag('LHand',-.17,53,-76);
 console.log('Left hand delta',change);await capture('editorhand');
 assert(change[0]>13&&change[1]<-18);
 const a=await angles();assert.notDeepEqual(first[3],a[3]);assert.notDeepEqual(first[4],a[4]);
 assert.equal(await p.inputValue('#pose'),'9');
 await p.click('#undo');assert.deepEqual(await angles(),first);
 await p.click('#redo');assert.deepEqual(await angles(),a);
 await p.click('#box');await p.click('#man');assert.deepEqual(await angles(),a);
 await p.reload();await next();assert.deepEqual(await angles(),a);
 await p.click('#restore');await next();assert.deepEqual(await angles(),first);
 change=await drag('LFoot',-.081,-30,-67,.162);
 console.log('Left foot delta',change);assert(change[1]<-12);
 await capture('editorfoot');
 const before=await angles();
 await p.mouse.click(...await screen('Head',.24));await next();
 assert(await p.isVisible('#panel'));assert.equal(await p.inputValue('#joint'),'Head');
 await p.focus('#angle-y');await p.keyboard.press('ArrowLeft');await capture('editorhead');
 assert.notDeepEqual((await angles())[2],before[2]);
 await p.click('#single');assert.deepEqual((await angles())[2],first[2]);
 await p.click('#close');
 const b=await angles();
 const start=await screen('Body',.4);
 await p.mouse.move(...start);await p.mouse.down();await p.mouse.move(start[0]+40,start[1]+30,{steps:3});
 await p.keyboard.press('Escape');await p.mouse.up();await next();assert.deepEqual(await angles(),b);
 await p.selectOption('#pose','0');await next();
 const standing=await angles();
 change=await drag('RFoot',-.079,34,-60,.16);
 console.log('Standing foot delta',change);assert(change[1]<-17);await capture('standingfoot');
 await p.click('#restore');await next();assert.deepEqual(await angles(),standing);
 await p.mouse.move(117,202);await p.mouse.down();await p.mouse.move(315,207,{steps:3});await p.mouse.up();
 assert.deepEqual(await angles(),standing);
 assert(await p.evaluate(()=>Math.abs(scene.view.yaw)>.3));
 await p.click('#reset');await p.selectOption('#pose','8');
 await p.setViewportSize({width:376,height:738});await next();
 const finger=await screen('LHand',-.13);
 const cdp=await p.context().newCDPSession(p);
 const touch=(type,x,y)=>cdp.send('Input.dispatchTouchEvent',{type,touchPoints:x==null?[]:[{x,y,id:42}]});
 await touch('touchStart',...finger);
 for(let i=1;i<=4;i++)await touch('touchMove',finger[0]+i*8,finger[1]-i*12);
 await touch('touchEnd');await next();
 assert.notDeepEqual((await angles())[3],first[3]);
 await p.touchscreen.tap(...await screen('Head',.25));await capture('editortouch');
 assert.equal(await p.inputValue('#joint'),'Head');
 assert(await p.isVisible('#panel'));
 // Exercise all controls, including isolated wrist and ankle rotation.
 const inspected=await p.evaluate(()=>{
   const parts=Array.from($('joint').options,o=>o.value);
   const result={parts:parts.length,axes:0,presets:0};
   for(const key of parts){
     $('joint').value=key;$('joint').dispatchEvent(new Event('change'));
     const node=scene.root.getObjectByName(key);
     for(const id of Array.from($('sliders').querySelectorAll('input'),i=>i.id)){
       const input=$(id),axis=id.slice(-1),before=node.rotation[axis];
       input.value=+input.value>(+input.min+ +input.max)/2?input.min:input.max;
       input.dispatchEvent(new Event('input'));input.dispatchEvent(new Event('change'));
       if(!Number.isFinite(node.rotation[axis])||Math.abs(node.rotation[axis]-before)<.001)
         throw Error('Failed to rotate '+key+' '+axis);
       $('undo').click();
       if(node.rotation[axis]!==before)throw Error('Failed to undo '+key+' '+axis);
       result.axes++
     }
   }
   $('close').click();
   for(let i=0;i<poses.length;i++){
     $('pose').value=i;$('pose').dispatchEvent(new Event('change'));
     if(+$('pose').value!==i)throw Error('Missing preset '+i);
     result.presets++
   }
   $('pose').value=poses.length;$('pose').dispatchEvent(new Event('change'));
   if(+$('pose').value!==poses.length)throw Error('Lost custom pose');
   return result
 });
 assert.deepEqual(inspected,{parts:14,axes:38,presets:9});
 await next();
 assert.deepEqual(errors,[]);
 console.log('All checks passed',inspected)
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
