// Coordinates are right handed, Y up. Named pivots survive both the WebGL
// draw-call merge and the offline glTF bake for the native spatial containers.
const scenes = Object.create(null);
function studio(T,id,volume,initial={}) {
  let seed=id*4591+523;
  const rnd=()=>{ seed=(Math.imul(seed,1664525)+1013904223)>>>0;return seed/4294967296 };
  const {PI,sin,cos,abs,pow,sqrt,max,min}=Math, tau=2*PI;
  const clamp=(x,lo=0,hi=1)=>max(lo,min(hi,x));
  const vec=(...a)=>new T.Vector3(...a), color=c=>c?.isColor?c:new T.Color(c);
  const rgb=(a,b,n)=>color(a).clone().lerp(color(b),clamp(n));
  const scene=new T.Scene(), root=new T.Group();
  scene.add(root);
  const camera=new T.PerspectiveCamera(36,2,.025,130);
  const state={...initial}, view={yaw:0,pitch:0,zoom:1,aspect:2,drag:0,time:0};
  function group(parent=root,name='',x=0,y=0,z=0){
    const g=new T.Group();g.name=name;parent.add(g);g.position.set(x,y,z);return g
  }
  const sourceMaterials=new Map();
  function material(c,k=0) {
    if(c?.isMaterial)return c;
    const key=typeof c=='number'||typeof c=='string'?c+'_'+k:null;
    if(key && sourceMaterials.has(key))return sourceMaterials.get(key);
    const m=k===2?new T.MeshBasicMaterial({color:c,side:T.DoubleSide}):
      new T.MeshPhongMaterial({color:c,shininess:[9,48,0,72,24][k],specular:[0x101010,0x3b3b3b,0,0x999592,0x627887][k],side:T.DoubleSide,flatShading:k===4});
    m.userData.finish=k;
    if(key)sourceMaterials.set(key,m);
    return m
  }
  function mesh(parent,geo,c,k=0,x=0,y=0,z=0){
    const m=new T.Mesh(geo,material(c,k));parent.add(m);m.position.set(x,y,z);return m
  }
  function oval(parent,x,y,z,a,b,d,c,k=0,n=16){
    const m=mesh(parent,new T.SphereGeometry(1,n,max(5,n*2/3|0)),c,k,x,y,z);
    m.scale.set(a,b,d);return m
  }
  function box(parent,x,y,z,w,h,d,c,k=0){
    return mesh(parent,new T.BoxGeometry(w,h,d),c,k,x,y,z)
  }
  function cyl(parent,x,y,z,top,bot,h,c,k=0,n=20){
    return mesh(parent,new T.CylinderGeometry(top,bot,h,n),c,k,x,y,z)
  }
  function ring(parent,x,y,z,r,t,c,k=1,n=32,q=7){
    const b=mesh(parent,new T.TorusGeometry(r,t,q,n),c,k,x,y,z);
    b.rotation.x=PI/2;return b
  }
  function stick(parent,a,b,r1,r2,c,k=0,sides=10){
    const dir=vec(...b).sub(vec(...a)),mid=vec(...a).add(vec(...b)).multiplyScalar(.5);
    const m=cyl(parent,mid.x,mid.y,mid.z,r2,r1,dir.length(),c,k,sides);
    m.quaternion.setFromUnitVectors(vec(0,1,0),dir.normalize());return m
  }
  function arc(parent,pts,r,c,k=0,n=12,q=6){
    const curve=new T.CatmullRomCurve3(pts.map(v=>vec(...v)));
    return mesh(parent,new T.TubeGeometry(curve,n,r,q,false),c,k)
  }
  function patch(parent,I,J,fn,c,k=0,back=false) {
    const xyz=[],uv=[],colors=[],idx=[];
    for(let i=0;i<=I;i++)for(let j=0;j<=J;j++){
      const p=fn(i/I,j/J,i,j);
      xyz.push(p[0],p[1],p[2]);uv.push(i/I,j/J);
      if(p[3]!=null)colors.push(...color(p[3]).toArray());
      if(i<I && j<J){
        const a=i*(J+1)+j,b=a+J+1;
        if(back)idx.push(a,a+1,b,a+1,b+1,b);
        else idx.push(a,b,a+1,a+1,b,b+1)
      }
    }
    const g=new T.BufferGeometry();
    g.setIndex(idx);g.setAttribute('position',new T.Float32BufferAttribute(xyz,3));
    g.setAttribute('uv',new T.Float32BufferAttribute(uv,2));
    g.computeVertexNormals();
    const m=mesh(parent,g,c,k);
    if(colors.length){
      g.setAttribute('color',new T.Float32BufferAttribute(colors,3));
      m.material=m.material.clone();m.material.vertexColors=true
    }
    return m
  }
  function rock(parent,x,y,z,a,b,d,c,detail=0) {
    const geo=new T.DodecahedronGeometry(1,detail);
    const m=mesh(parent,geo,c,0,x,y,z);m.rotation.y=rnd()*tau;
    m.scale.set(a,b,d);return m
  }
  function dir(col,intensity,x,y,z){
    const l=new T.DirectionalLight(col,intensity);l.position.set(x,y,z);scene.add(l);return l
  }
  function lights(power=1,sky=0xfff9ef,ground=0xad91a4) {
    const fill=new T.HemisphereLight(sky,ground,1.54*power);
    scene.add(fill);
    dir(0xfff2d4,2.16*power,-3,5,4);
    dir(0xe6f6ff,1.27*power,3,3,-4);
    return fill
  }
  function shader(parent,geo,vs,fs,uniforms,extra={}){
    const mat=new T.ShaderMaterial({vertexShader:vs,fragmentShader:fs,uniforms,...extra});
    mat.userData.live=true;return mesh(parent,geo,mat)
  }
  const plain='varying vec2 vUv;void main(){vUv=uv;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}';
  function backdrop(fragment,uniforms={}){
    if(volume)return;
    const bg=shader(scene,new T.PlaneGeometry(2,2),
      'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,1.,1.);}',
      'varying vec2 vUv;uniform float uT;uniform float aspect;'+fragment,uniforms,{depthTest:false,depthWrite:false});
    bg.frustumCulled=false;bg.renderOrder=-500;return bg
  }
  function shade(parent,x,y,z,w,d,opacity=.28,tint=0x281936) {
    if(volume)return;
    const m=shader(parent,new T.PlaneGeometry(w,d),plain,
      'varying vec2 vUv;uniform vec3 tint;uniform float o;void main(){float q=1.-smoothstep(.08,1.,length(2.*vUv-1.));gl_FragColor=vec4(tint,o*q*q);}',
      {tint:{value:color(tint)},o:{value:opacity}},{transparent:true,depthWrite:false});
    m.position.set(x,y,z);m.rotation.x=-PI/2;m.renderOrder=-2
  }
  function orbit(target,r,yaw,pitch,fov=36) {
    camera.fov=fov;camera.position.set(target[0]+r*sin(yaw)*cos(pitch),target[1]+r*sin(pitch),target[2]+r*cos(yaw)*cos(pitch));
    camera.lookAt(...target);camera.updateProjectionMatrix()
  }
  // Flatten static siblings into a few indexed, vertex-colored surfaces per joint.
  function batch(node) {
    const sets=new Map(),discard=[];
    function collect(o) {
      for(const m of o.children.slice()){
        if(m.name){batch(m);continue}
        if(m.isGroup){collect(m);continue}
        if(!m.isMesh||m.material.userData.live||m.material.map||m.material.transparent||m.material.userData.finish==null)continue;
        const k=m.material.userData.finish;
        let b=sets.get(k);
        if(!b){b={p:[],n:[],c:[],i:[]};sets.set(k,b)}
        const base=b.p.length/3,geo=m.geometry,{position,normal,color:colors}=geo.attributes,
          mat=new T.Matrix4().copy(node.matrixWorld).invert().multiply(m.matrixWorld),
          norm=new T.Matrix3().getNormalMatrix(mat),vec3=vec(),col=m.material.color;
        for(let i=0;i<position.count;i++){
          vec3.fromBufferAttribute(position,i).applyMatrix4(mat);b.p.push(vec3.x,vec3.y,vec3.z);
          vec3.fromBufferAttribute(normal,i).applyNormalMatrix(norm);b.n.push(vec3.x,vec3.y,vec3.z);
          if(colors)b.c.push(col.r*colors.getX(i),col.g*colors.getY(i),col.b*colors.getZ(i));
          else b.c.push(col.r,col.g,col.b)
        }
        const idx=geo.index,sz=idx?idx.count:position.count;
        for(let j=0;j<sz;j++)b.i.push(base+(idx?idx.getX(j):j));
        discard.push(m)
      }
    }
    collect(node);
    for(const m of discard){m.parent.remove(m);m.geometry.dispose()}
    for(const [k,b] of sets) {
      const geo=new T.BufferGeometry();
      for(const [key,data] of [['position',b.p],['normal',b.n],['color',b.c]])
        geo.setAttribute(key,new T.Float32BufferAttribute(data,3));
      geo.setIndex(b.i);
      const mat=material(0xffffff,k).clone();mat.vertexColors=true;
      const merged=mesh(node,geo,mat);merged.userData.baked=true
    }
    for(const child of node.children.slice())if(child.isGroup && !child.name && !child.children.length)node.remove(child)
  }
  const kit={T,scene,root,camera,volume,state,view,id,rnd,PI,tau,sin,cos,abs,pow,sqrt,max,min,clamp,vec,color,rgb,group,material,mesh,oval,box,cyl,ring,stick,arc,patch,rock,dir,lights,shader,plain,backdrop,shade,orbit};
  const controller=scenes[id](kit)||{};
  scene.updateMatrixWorld(true);
  batch(root);
  sourceMaterials.clear();
  return {...kit,...controller}
}
