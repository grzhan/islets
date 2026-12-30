// Offline glTF pieces for near-hand gestures. Every repeated mote references
// the same mesh. A rig only loads its own pieces. Node names are the contract
// with MiniEffects.kt. No images, network access or extra npm packages.
'use strict';
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const assets=path.resolve(__dirname,'../app/src/main/assets');
const T=new Function(fs.readFileSync(path.join(assets,'scenes/three.min.js'),'utf8')+';return THREE')();
const dest=process.env.ISLETS_TOUCH_DEST || path.join(assets,'touch');
fs.mkdirSync(dest,{recursive:true});
const {PI,sin,cos,pow,sqrt}=Math,tau=2*PI;
const vec=(...a)=>new T.Vector3(...a);

function bundle(id,season=0){
 const nodes=[{name:'TouchLight',children:[]}];
 const g={asset:{version:'2.0',generator:'Islets touch studio'},scene:0,scenes:[{nodes:[0]}],
    nodes,materials:[],meshes:[],bufferViews:[],accessors:[],buffers:[{}]};
 const parts=[],cache=new Map();
 let total=0;
 function write(data,width,index=false){
    const raw=index?new Uint16Array(data):new Float32Array(data);
    const bytes=Buffer.from(raw.buffer);
    parts.push(bytes);
    const pad=(4-bytes.length%4)%4;
    if(pad)parts.push(Buffer.alloc(pad));
    const view=g.bufferViews.push({buffer:0,byteOffset:total,byteLength:bytes.length,target:index?34963:34962})-1;
    total+=bytes.length+pad;
    const min=Array(width).fill(Infinity),max=min.map(()=>-Infinity);
    for(let i=0;i<data.length;i++){
      assert(Number.isFinite(data[i])&&(!index||raw[i]===data[i]));
      min[i%width]=Math.min(min[i%width],raw[i]);
      max[i%width]=Math.max(max[i%width],raw[i])
    }
    return g.accessors.push({bufferView:view,componentType:index?5123:5126,count:raw.length/width,
       type:index?'SCALAR':'VEC3',min,max})-1
 }
 function shader(color,emission=.24,alpha=1,metal=0){
    const key=[color,emission,alpha,metal].join(':');
    if(cache.has(key))return cache.get(key);
    const tint=new T.Color(color).toArray();
    const i=g.materials.push({name:'Glow'+g.materials.length,
        pbrMetallicRoughness:{baseColorFactor:[...tint,alpha],metallicFactor:metal,roughnessFactor:.265},
        doubleSided:true,emissiveFactor:tint.map(c=>c*emission),alphaMode:alpha<1?'BLEND':'OPAQUE'})-1;
    cache.set(key,i);return i
 }
 function mesh(name,items){
    // Join the segments of each ring and the needles of a snowflake by
    // material. The artist's strokes should not be separate draw calls.
    const groups=new Map();
    for(const [geom,...args] of items){
        const index=shader(...args);
        if(!groups.has(index))groups.set(index,{p:[],n:[],idx:[]});
        const a=groups.get(index),offset=a.p.length/3;
        a.p.push(...geom.attributes.position.array);a.n.push(...geom.attributes.normal.array);
        const count=geom.index?.count??geom.attributes.position.count;
        for(let i=0;i<count;i++)a.idx.push(offset+(geom.index?geom.index.getX(i):i))
    }
    const primitives=[];
    for(const [material,{p,n,idx}] of groups){
        const geom=new T.BufferGeometry();
        geom.setAttribute('position',new T.Float32BufferAttribute(p,3));
        geom.setAttribute('normal',new T.Float32BufferAttribute(n,3));
        geom.setIndex(idx);
        const src=geom.index?.array||Array.from({length:geom.attributes.position.count},(_,i)=>i);
        const indices=[],points=geom.attributes.position;
        const a=vec(),b=vec(),c=vec();
        for(let i=0;i<src.length;i+=3){
            a.fromBufferAttribute(points,src[i]);
            b.fromBufferAttribute(points,src[i+1]).sub(a);
            c.fromBufferAttribute(points,src[i+2]).sub(a);
            if(b.cross(c).lengthSq()>1e-18)indices.push(src[i],src[i+1],src[i+2])
        }
        const attributes={POSITION:write(points.array,3),NORMAL:write(geom.attributes.normal.array,3)};
        primitives.push({attributes,indices:write(indices,1,true),material})
    }
    return g.meshes.push({name,primitives})-1
 }
 function joint(name,mesh){
    nodes[0].children.push(nodes.push({mesh,name})-1)
 }
 function oval(x,y,z,a,b,c,n=16){
    return new T.SphereGeometry(1,n,Math.ceil(n*.67)).scale(a,b,c).translate(x,y,z)
 }
 function arc(r,start,length,width,z=0){
    const points=Array.from({length:33},(_,i)=>{
      const a=start+i*length/32;return vec(r*cos(a),r*sin(a),z)
    });
    return new T.TubeGeometry(new T.CatmullRomCurve3(points),Math.ceil(23*length),width,8,false)
 }
 function skin(loops,steps,fn){
    const p=[],faces=[];
    for(let j=0;j<=steps;j++)for(let i=0;i<loops;i++){
       p.push(...fn(tau*i/loops,j/steps));
       if(j===steps)continue;
       const a=j*loops+i,b=j*loops+(i+1)%loops;
       faces.push(a,b,b+loops,a,b+loops,a+loops)
    }
    const geo=new T.BufferGeometry();
    geo.setAttribute('position',new T.Float32BufferAttribute(p,3));
    geo.setIndex(faces);geo.computeVertexNormals();
    const normals=geo.attributes.normal;
    for(let i=0;i<normals.count;i++){
      if(vec().fromBufferAttribute(normals,i).lengthSq()<.4)normals.setXYZ(i,0,0,i<loops?-1:1)
    }
    return geo
 }
 function water(){
    const ring=mesh('Caustic',[
       [new T.TorusGeometry(1,.026,8,112),0x83ebff,.57,.64],
       [arc(1.002,.165,1.083,.036,.011),0xe5fcff,.76],
       [arc(.885,3.8,1.379,.019,.011),0xccffff,.52,.86],
       [oval(-.916,.42,.009,.066,.041,.043),0xffffff,.67]
    ]);
    joint('TouchWave0',ring);joint('TouchWave1',ring)
 }
 function gems(primary,alternate=primary,count=10){
    for(let i=0;i<count;i++)joint('TouchDot'+i,i%3===1?alternate:primary)
 }
 function star(c){
    const gp=skin(40,12,(a,v)=>{
       const r=(.676+.309*cos(4*a))*sin(v*PI);
       return [r*cos(a),1.16*r*sin(a),-.24*cos(PI*v)]
    });
    return mesh('Spark',[[gp,c,.68,1,.08],[oval(0,.014,.21,.103,.14,.05),0xfffee5,.73]])
 }
 function frost(){
   const rods=[];
   function twig(x,y,l,r,a){
      rods.push([new T.CylinderGeometry(r,r,l,8).translate(0,l/2,0)
          .rotateZ(a).translate(x,y,0),0xc5f4ff,.52])
   }
   for(let i=0;i<6;i++){
      const a=i*PI/3;
      twig(0,0,1,.043,a);
      for(const j of [-1,1])twig(-.521*sin(a),.521*cos(a),.358,.04,a+j*.767)
   }
   return mesh('Ice',rods.concat([[oval(0,0,0,.178,.178,.15),0xffffff,.88]]));
 }
 function droplet(c=0x75e3fa){
    const d=skin(20,18,(a,v)=>{
        const r=.724*sin(v*PI)*(1.53-v);
        return [r*cos(a),-1.18*cos(v*PI),-r*sin(a)]
    });
    return mesh('Dew',[[d,c,.45,.83],[oval(-.247,.237,.612,.151,.277,.063),0xf6ffff,.71]])
 }
 switch(id){
    case 111:{
      const spark=skin(16,13,(a,v)=>{
        const r=.337*sin(PI*v)*(1.56-v);
        return [r*cos(a)+.128*sin(PI*v),2.18*v-1.09,-r*sin(a)]
      });
      gems(mesh('Cinder',[[spark,0xff8520,.949],[oval(.066,-.087,.274,.116,.487,.136),0xffef80,.94]]),
        mesh('Flint',[[spark,0xffd54c,.913]]));
      break
    }
    case 112:{
      water();
      const bubble=mesh('Bubble',[
        [oval(0,0,0,1,1,1,26),0x66dcff,.15,.24],
        [arc(.946,1.8,.913,.071,.27),0xf6ffff,.59],
        [arc(.933,4.32,1.505,.04,.26),0x76e8fa,.57],
        [oval(-.215,.61,.741,.087,.087,.083),0xffffff,.91]
      ]);
      gems(bubble,droplet(),8);break
    }
    case 113:{
      water();
      if(season===3){
          const crystal=frost();
          gems(crystal,star(0xfffcf5),7)
      }else{
          const spring=season===2;
          function leaf(c,vein){
             const petal=skin(24,22,(a,v)=>{
                const b=pow(Math.max(0,sin(PI*v)),spring?.566:.769);
                const r=b*(spring?.433+.41*v:.524+.081*sin(62*v));
                const x=r*cos(a);
                return [x,2*v-1-(spring?.16*pow(v,5)*Math.exp(-14*x*x):0),
                    -.111*b*sin(a)+.179*x*x-.16*sin(PI*v)]
             });
             const mid=new T.TubeGeometry(new T.CatmullRomCurve3(Array.from({length:13},(_,i)=>{
                const v=.878*i/12;return vec(0,1.982*v-1.011,.008+.11*pow(sin(PI*v),spring?.566:.769)-.16*sin(PI*v))
             })),22,.018,6,false);
             return mesh('Leaf',[[petal,c,.139],[mid,vein,.33]])
          }
          const palette=[[0x8ac636,0xffef81,0x4cb77c],[0xf35a19,0xffc462,0xf49619],[0xff9fae,0xffebcd,0xffccda]][season];
          gems(leaf(palette[0],palette[1]),leaf(palette[2],palette[1]),7)
      }
      break
    }
    case 114: case 116:{
      const gold=0xffce6e,ivory=0xffffd8;
      const ticks=[];
      for(let i=0;i<4;i++){
          const a=i*PI/2;
          ticks.push([arc(.98,a+.11,PI/2-.22,.026),i%2?ivory:gold,.785]);
          ticks.push([new T.OctahedronGeometry(.075,1).scale(1,2.41,1)
             .translate(0,.997,0).rotateZ(a),gold,.589])
      }
      const calipers=mesh('Locator',ticks);
      const inner=mesh('Fix',[[new T.TorusGeometry(.531,.018,7,64),0xffefa3,.778],
          [oval(0,0,0,.11,.11,.097),ivory,.734]]);
      joint('TouchWave0',calipers);joint('TouchWave1',inner);
      break
    }
    case 115: case 118:{
      water();
      gems(droplet(),star(id===118?0xffefa3:0xc6fbff),8);
      if(id===115){
         const snow=frost();
         for(let i=0;i<7;i++)joint('Crystal'+i,snow);
         const trail=skin(8,41,(a,v)=>{
            const t=1.439*v;
            const w=pow(sin(PI*v),.576);
            const r=1+.012*w*cos(a);
            return [r*cos(t),.077*sin(t)-.016*w*sin(a),r*sin(t)]
         });
         const stream=mesh('Gust',[[trail,0xffdd85,.686,.883],
            [oval(.135,.076,.991,.011,.011,.011),0xfff7c4,.864]]);
         for(let i=0;i<3;i++)joint('Breeze'+i,stream)
      }
      break
    }
    case 117:{
      const sweet=skin(56,28,(a,v)=>{
         const r=sin(PI*v),c=cos(a);
         const x=-r*pow(sin(a),3);
         const y=r*(.128+(13*c-5*cos(2*a)-2*cos(3*a)-cos(4*a))/16);
         return [x,y,-.493*cos(PI*v)]
      });
      const heart=mesh('Fondness',[
        [sweet,0xff4477,.239],
        [oval(-.532,.522,.277,.166,.116,.089,18).rotateZ(.062),0xffefea,.548],
        [oval(-.31,.408,.406,.061,.068,.048),0xffc4dc,.618]
      ]);
      gems(heart,star(0xffce41),6);break
    }
    default:throw Error('Unsupported gesture '+id)
 }
 g.buffers[0].byteLength=total;
 const json=Buffer.from(JSON.stringify(g)),aligned=(json.length+3)&~3;
 const start=Buffer.alloc(20),bin=Buffer.alloc(8);
 start.write('glTF');start.writeUInt32LE(2,4);start.writeUInt32LE(total+aligned+28,8);
 start.writeUInt32LE(aligned,12);start.write('JSON',16);
 bin.writeUInt32LE(total,0);bin.write('BIN\0',4);
 const file=id+'_'+season+'.glb';
 fs.writeFileSync(path.join(dest,file),Buffer.concat([start,json,Buffer.alloc(aligned-json.length,32),bin,...parts]));
 console.log(file,total>>10,'KiB',nodes.length,'nodes')
}
for(let i=111;i<=118;i++)for(let j=0;j<(i===113?4:1);j++)bundle(i,j)
