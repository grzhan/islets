// Run after compileDebugKotlin. Pass the compiled classes and Kotlin stdlib
// on the classpath so the nine poses come directly from the app's PoseRig.
'use strict';
const fs=require('node:fs'),path=require('node:path'),{execFileSync}=require('node:child_process');
const read=f=>fs.readFileSync(f,'utf8');
const root=path.resolve(__dirname,'../..'),main=path.join(root,'app/src/main');
const cp=process.argv[2]||process.env.CLASSPATH;
if(!cp)throw Error('Usage: node tools/atelier/build.cjs "<classes><path separator><kotlin-stdlib.jar>"');
const java=process.env.JAVA_HOME?path.join(process.env.JAVA_HOME,'bin','java'):'java';
const dump=execFileSync(java,['-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','-cp',cp,path.join(__dirname,'Angles.java')],{encoding:'utf8'});
const [keys,names,...angles]=dump.trim().split(/\r?\n/);
const split=v=>v.slice(1,-1).split(', ');
const notes=read(path.join(main,'java/dev/goldpulse/DeskMechanics.kt')).match(/val tunes=listOf\((.*)\)/)[1];
const scripts=['three.min','kit','atelier','musicbox','mannequin'].map(s=>read(path.join(main,'assets/scenes',s+'.js'))).join('\n;\n').replace(/<\/script/gi,'<\\/script');
const out=read(path.join(__dirname,'preview.html'))
  .replace('__LICENSE__',()=>read(path.join(main,'assets/licenses/Three.txt')))
  .replace('__JOINTS__',JSON.stringify(split(keys)))
  .replace('__NAMES__',JSON.stringify(split(names)))
  .replace('__POSES__',JSON.stringify(angles.map(v=>v.split(',').map(Number))))
  .replace('__SCORES__',JSON.stringify(JSON.parse('['+notes+']').map(v=>v.split('').map(Number))))
  .replace('__EDITOR__',()=>read(path.join(__dirname,'pose-editor.js')))
  .replace('__SCRIPTS__',()=>scripts);
const dest=path.join(root,'build/deliverables');
fs.mkdirSync(dest,{recursive:true});
for(const file of ['Islets-Atelier','Islets-Pose'])fs.writeFileSync(path.join(dest,file+'.html'),out);
