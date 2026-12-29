
// WebGPU backend for the same rig, geometry and controls as the GL path.
// No remote resources or JS bridge. Creation, validation, device loss or a
// failure to submit the first frame all hand control back to the GL renderer.
const gpuPipelines=Object.create(null);
async function gpuStudio(canvas,s,conf,fail) {
 const gpu=navigator.gpu;
 const adapter=await gpu.requestAdapter();
 if(!adapter||adapter.info?.isFallbackAdapter)throw Error('no hardware adapter');
 const device=await adapter.requestDevice({label:'Islets '+conf.id});
 let closed=false;
 try {
   const {T,scene,camera,view}=s;
   const spec=gpuPipelines[conf.id](s);
   const ao=(conf.ao!==false||spec.readDepth)&&spec.ao;
   const shadowEdge=spec.shadow||0,samples=conf.aa===false?1:4;
   const format=gpu.getPreferredCanvasFormat();
   const colorTarget={format},depthFormat='depth24plus';
   const errors=e=>{if(!closed)fail(Error('GPU '+(e?.message||e?.reason||e)))};
   device.lost.then(errors);
   device.addEventListener('uncapturederror',e=>errors(e.error));
   device.pushErrorScope('validation');
   const frame=new Float32Array(88);
   const globals=`
     struct Frame {
       vp:mat4x4f, sun:mat4x4f, eye:vec4f, light:vec4f, clock:vec4f, extra:array<vec4f,9>, axisX:vec4f, axisY:vec4f
     }
     struct ObjectData { model:mat4x4f, normal:mat4x4f, params:vec4f, motion:vec4f }
     struct VertexIn {
       @location(0) pos:vec3f, @location(1) normal:vec3f,
       @location(2) color:vec3f, @location(3) uv:vec2f, @builtin(instance_index) n:u32
     }
     struct Surface {
       @builtin(position) clip:vec4f, @location(0) world:vec3f, @location(1) n:vec3f,
       @location(2) albedo:vec3f, @location(3) @interpolate(flat) params:vec4f, @location(4) uv:vec2f
     }
     @group(0) @binding(0) var<uniform> f:Frame;
     @group(0) @binding(1) var<storage,read> objects:array<ObjectData>;
     fn project(m:mat4x4f,world:vec3f)->vec4f{
        let p=m*vec4f(world,1.0);
        return vec4f(p.xy,(p.z+p.w)*.5,p.w);
     }
     fn encode(v:vec3f)->vec3f{
        let c=max(v,vec3f(0.));
        return select(1.055*pow(c,vec3f(1./2.4))-.055,12.92*c,c<vec3f(.0031308));
     }
     fn sat(v:f32)->f32{return clamp(v,0.,1.);}
     fn sq(x:f32)->f32{return x*x;}
     ${spec.geometry||''}
     fn posOf(v:VertexIn)->vec3f{
        let ob=objects[v.n];
        var p=v.pos;
        ${spec.deform||''}
        return (ob.model*vec4f(p,1.)).xyz;
     }
     @vertex fn mainV(v:VertexIn)->Surface{
        var a:Surface;
        a.world=posOf(v);
        let ob=objects[v.n];
        var objectNormal=v.normal;
        ${spec.deformNormal||''}
        a.n=(ob.normal*vec4f(objectNormal,0.)).xyz;
        a.albedo=v.color;a.params=objects[v.n].params;a.uv=v.uv;
        a.clip=project(f.vp,a.world);
        return a;
     }
     @vertex fn depthV(v:VertexIn)->@builtin(position) vec4f{
        return project(f.sun,posOf(v));
     }
     @vertex fn cameraV(v:VertexIn)->@builtin(position) vec4f{
        return project(f.vp,posOf(v));
     }
     struct Sky { @builtin(position) clip:vec4f, @location(0) uv:vec2f }
     @vertex fn skyV(@builtin(vertex_index) i:u32)->Sky{
       let uv=vec2f(f32((i<<1u)&2u),f32(i&2u));
       return Sky(vec4f(uv*2.-1.,1.,1.),uv);
     }
   `;
   const shadow=shadowEdge?`
     @group(1) @binding(0) var shadeMap:texture_depth_2d;
     @group(1) @binding(1) var shadeSampler:sampler_comparison;
     fn shade(p:vec3f,n:vec3f)->f32 {
        let proj=project(f.sun,p+n*${spec.bias||'0.008'});
        let uv=proj.xy*vec2f(.5,-.5)+.5;
        let cmpDepth=proj.z-.00047;
        let texel=1./${shadowEdge}.;
        ${spec.softShadow?`
        let size=vec2i(textureDimensions(shadeMap));
        let origin=vec2i(uv*vec2f(size));
        var penumbra=0.;
        let plane=cmpDepth-0.0018;
        for(var i=0;i<5;i++){
          let offset=array<vec2i,5>(vec2i(0,0),vec2i(-3,1),vec2i(3,-2),vec2i(-1,-4),vec2i(1,4))[i];
          let z=textureLoad(shadeMap,clamp(origin+offset,vec2i(0),size-1),0);
          penumbra+=clamp(plane-z,0.,.071);
        }
        let radius=texel*clamp(1.34+penumbra*${spec.softShadow},1.34,13.);
        let phi=fract(dot(floor(p.xy*64.)+p.z,vec2f(.754878,.56984)))*1.4;
        var rot=vec2f(cos(phi),sin(phi));
        var total=0.;
        for(var i=0;i<16;i++){
          rot=mat2x2f(-.737369,.67549,-.67549,-.737369)*rot;
          let r=radius*sqrt((f32(i)+.5)/16.);
          total+=textureSampleCompareLevel(shadeMap,shadeSampler,uv+rot*r,cmpDepth-.11*r);
        }
        return total/16.;
        `:`
        var sum=0.;
        for(var i=-1;i<=1;i++){
          for(var j=-1;j<=1;j++){
            let offset=vec2f(f32(i),f32(j))*texel*1.39;
            sum+=textureSampleCompareLevel(shadeMap,shadeSampler,uv+offset,cmpDepth);
          }
        }
        return sum/9.;`}
     }
   `:'fn shade(p:vec3f,n:vec3f)->f32{return 1.;}';
   const obscurance=ao?`
     @group(1) @binding(${shadowEdge?2:0}) var frontMap:texture_depth_2d;
     fn contact(p:vec3f,n:vec3f,screen:vec4f)->f32 {
       let cameraRay=p-f.eye.xyz;
       let eyeZ=1./screen.w;
       let size=vec2f(textureDimensions(frontMap));
       let uv=screen.xy/f.clock.zw;
       let pixel=f.axisX.xyz*eyeZ;
       let radius=min(${ao.radius}*screen.w/length(f.axisX.xyz),.15*f.clock.w);
       let plane=vec2f(f.axisX.w,f.axisY.w);
       var occlusion=0.;
       // Fermat spiral with logarithmic weighting near the contact point.
       let phi=fract(dot(floor(screen.xy),vec2f(.754878,.56984)))*1.35;
       var dir=vec2f(cos(phi),sin(phi));
       for(var i=0;i<16;i++){
         dir=mat2x2f(-.737369,.67549,-.67549,-.737369)*dir;
         let len=(f32(i)+1.)/16.;
         let t=vec2i((uv+dir*(1.2+radius*len*len)/f.clock.zw)*size);
         let z=textureLoad(frontMap,t,0);
         let worldZ=plane.x*plane.y/(plane.y-z*(plane.y-plane.x));
         let d=((vec2f(t)+.5)/size-uv)*f.clock.zw;
         let a=cameraRay*(worldZ*screen.w-1.)+(d.x*f.axisX.xyz+d.y*f.axisY.xyz)*worldZ;
         let dist2=dot(a,a)+.0000001;
         let weight=sat(1.-dist2/sq(${ao.radius}));
         occlusion+=sat((dot(a,n)-length(pixel)*.7)*inverseSqrt(dist2)-.026)*weight;
       }
       return max(.28,1.-occlusion*${ao.power}/16.);
     }
   `:'fn contact(p:vec3f,n:vec3f,screen:vec4f)->f32{return 1.;}';
   const source=globals+obscurance+shadow+(spec.bindings||'')+`
     @fragment fn lit(v:Surface,@builtin(front_facing) face:bool)->@location(0) vec4f {
        let albedo=v.albedo;
        let N=normalize(v.n)*select(-1.,1.,face);
        let V=normalize(f.eye.xyz-v.world);
        let L=normalize(f.light.xyz);
        let H=normalize(L+V);
        let light=shade(v.world,N);
        let gloss=v.params.x;
        let ambient=contact(v.world,N,v.clip);
        ${spec.material}
     }
     @fragment fn sky(screen:Sky)->@location(0) vec4f {
        let uv=screen.uv;
        ${spec.sky||'return vec4f(.082,.122,.19,1.);'}
     }
     ${spec.post||''}
     ${spec.fx||''}
   `;
   const module=device.createShaderModule({label:'Islets material',code:source});
   if(module.getCompilationInfo){
     const diagnostics=(await module.getCompilationInfo()).messages.filter(m=>m.type==='error');
     if(diagnostics.length)throw Error(diagnostics.map(m=>m.lineNum+' '+m.message).join('; '));
   }
   const geometry=[{arrayStride:44,attributes:[
     {shaderLocation:0,offset:0,format:'float32x3'},{shaderLocation:1,offset:12,format:'float32x3'},
     {shaderLocation:2,offset:24,format:'float32x3'},{shaderLocation:3,offset:36,format:'float32x2'}]}];
   const vf=GPUShaderStage.VERTEX|GPUShaderStage.FRAGMENT;
   const dataLayout=device.createBindGroupLayout({entries:[
     {binding:0,visibility:vf,buffer:{type:'uniform'}},
     {binding:1,visibility:GPUShaderStage.VERTEX,buffer:{type:'read-only-storage'}}
   ]});
   const imageEntries=[];
   let shadowView=null,shadowTexture=null;
   if(shadowEdge){
     shadowTexture=device.createTexture({size:[shadowEdge,shadowEdge],format:'depth32float',usage:GPUTextureUsage.RENDER_ATTACHMENT|GPUTextureUsage.TEXTURE_BINDING});
     shadowView=shadowTexture.createView();
     imageEntries.push({resource:shadowView,texture:{sampleType:'depth'}},
       {resource:device.createSampler({compare:'less-equal',minFilter:'linear',magFilter:'linear'}),sampler:{type:'comparison'}})
   }
   let frontTexture=null,frontView=null;
   if(ao){
     frontTexture=device.createTexture({size:[ao.size||640,ao.size||640],format:'depth24plus',usage:GPUTextureUsage.RENDER_ATTACHMENT|GPUTextureUsage.TEXTURE_BINDING});
     frontView=frontTexture.createView();
     imageEntries.push({resource:frontView,texture:{sampleType:'depth'}})
   }
   const images=await spec.images?.(device);
   if(images)imageEntries.push(...images);
   const texLayout=device.createBindGroupLayout({entries:imageEntries.map(({resource,...item},binding)=>({binding,visibility:GPUShaderStage.FRAGMENT,...item}))});
   const imageGroup=device.createBindGroup({layout:texLayout,entries:imageEntries.map(({resource},binding)=>({binding,resource}))});
   const layout=device.createPipelineLayout({bindGroupLayouts:[dataLayout,texLayout]});
   const vertex={module,entryPoint:'mainV',buffers:geometry};
   const depthState={format:depthFormat,depthWriteEnabled:!spec.ordered,depthCompare:spec.ordered?'always':'less-equal'};
   const primitive={topology:'triangle-list',cullMode:'none'};
   const multisample={count:samples};
   function make(options){
     return device.createRenderPipelineAsync({layout,primitive,multisample,...options})
   }
   const alphaBlend={
     color:{operation:'add',srcFactor:'one',dstFactor:'one-minus-src-alpha'},
     alpha:{operation:'add',srcFactor:'one',dstFactor:'one-minus-src-alpha'}
   };
   const isReady=Promise.all([
     spec.fx&&make({vertex,fragment:{module,entryPoint:'fx',targets:[{format,blend:alphaBlend}]},depthStencil:{...depthState,depthWriteEnabled:false}}),
     make({vertex,fragment:{module,entryPoint:'lit',targets:[spec.composite?{format,blend:alphaBlend}:colorTarget]},depthStencil:depthState}),
     make({vertex:{module,entryPoint:'skyV'},fragment:{module,entryPoint:'sky',targets:[colorTarget]},depthStencil:{...depthState,depthWriteEnabled:false}}),
     shadowEdge&&make({layout:device.createPipelineLayout({bindGroupLayouts:[dataLayout]}),vertex:{...vertex,entryPoint:'depthV'},multisample:{count:1},depthStencil:{...depthState,format:'depth32float',depthBias:1,depthBiasSlopeScale:1.25}}),
     ao&&make({layout:device.createPipelineLayout({bindGroupLayouts:[dataLayout]}),vertex:{...vertex,entryPoint:'cameraV'},multisample:{count:1},depthStencil:depthState}),
     spec.post&&make({vertex:{module,entryPoint:'skyV'},fragment:{module,entryPoint:'post',targets:[{format,blend:spec.blend||{
       color:{srcFactor:'src-alpha',dstFactor:'one',operation:'add'},alpha:{srcFactor:'one',dstFactor:'one',operation:'max'}
     }}]},depthStencil:{...depthState,depthWriteEnabled:false,depthCompare:'always'}})
   ]);
   // Count first, then fill exact-size staging buffers. A growing JS array
   // and the typed copy otherwise coexist at the peak of a multi-card load.
   const meshes=[];
   let vertexCount=0,indexCount=0;
   scene.traverse(m=>{
     if(!m.isMesh||(m.material.isShaderMaterial&&!m.userData.gpuSurface&&!m.userData.gpuDraw)||m.isInstancedMesh||m.userData.gpuSkip)return;
     const {position,normal}=m.geometry.attributes;
     if(!position||!normal)return;
     const len=m.geometry.index?.count??position.count;
     meshes.push({m,base:vertexCount,first:indexCount,len,i:meshes.length});
     vertexCount+=position.count;
     indexCount+=len
   });
   const vs=new Float32Array(vertexCount*11),indices=new Uint32Array(indexCount);
   for(const {m,base,first,len} of meshes){
     const {position:p,normal:n,color:c,uv}=m.geometry.attributes;
     const idx=m.geometry.index,mc=m.material.color||{r:1,g:1,b:1};
     let j=base*11;
     for(let i=0;i<p.count;i++){
       vs[j++]=p.getX(i);vs[j++]=p.getY(i);vs[j++]=p.getZ(i);
       vs[j++]=n.getX(i);vs[j++]=n.getY(i);vs[j++]=n.getZ(i);
       vs[j++]=(c?c.getX(i):1)*mc.r;
       vs[j++]=(c?c.getY(i):1)*mc.g;
       vs[j++]=(c?c.getZ(i):1)*mc.b;
       vs[j++]=uv?uv.getX(i):0;vs[j++]=uv?uv.getY(i):0
     }
     for(let i=0;i<len;i++)indices[first+i]=base+(idx?idx.getX(i):i)
   }

   function bufferOf(arr,usage){
     const b=device.createBuffer({size:Math.max(arr.byteLength,4),usage:usage|GPUBufferUsage.COPY_DST});
     device.queue.writeBuffer(b,0,arr);return b
   }
   if(spec.ordered)meshes.sort((a,b)=>a.m.renderOrder-b.m.renderOrder);
   const matData=new Float32Array(40*Math.max(1,meshes.length));
   const vb=bufferOf(vs,GPUBufferUsage.VERTEX),ib=bufferOf(indices,GPUBufferUsage.INDEX);
   const uniforms=bufferOf(frame,GPUBufferUsage.UNIFORM),transforms=bufferOf(matData,GPUBufferUsage.STORAGE);
   const data=device.createBindGroup({layout:dataLayout,entries:[{binding:0,resource:{buffer:uniforms}},{binding:1,resource:{buffer:transforms}}]});
   const [effect,surface,sky,depth,front,post]=await isReady;
   const error=await device.popErrorScope();
   if(error)throw Error(error.message);
   const context=canvas.getContext('webgpu');
   context.configure({device,format,alphaMode:'opaque'});
   let target,z;
   const info={render:{calls:0,triangles:0}};
   const temp=new T.Matrix4(),extra=frame.subarray(44,80);
   const light=new T.OrthographicCamera(-1,1,1,-1,.01,26);
   const normal=new T.Matrix4();
   function setSize(w,h){
     if(target||z){target?.destroy();z?.destroy()}
     canvas.width=w;canvas.height=h;
     const opt={size:[w,h],sampleCount:samples,usage:GPUTextureUsage.RENDER_ATTACHMENT};
     if(samples>1)target=device.createTexture({...opt,format});
     z=device.createTexture({...opt,format:depthFormat})
   }

   const visible=[],casters=[],effects=[];
   function render(){
     if(closed)return;
     scene.updateMatrixWorld();camera.updateMatrixWorld();
     temp.multiplyMatrices(camera.projectionMatrix,camera.matrixWorldInverse).toArray(frame,0);
     const focus=spec.focus||[0,1.24,0],r=spec.radius||2.23;
     const key=spec.sun||[-3,6,4];
     light.left=-r;light.right=r;light.top=r;light.bottom=-r;
     light.position.set(...key).normalize().multiplyScalar(11);
     frame.set(light.position.toArray(),36);
     light.position.x+=focus[0];light.position.y+=focus[1];light.position.z+=focus[2];
     light.lookAt(...focus);light.updateMatrixWorld();light.updateProjectionMatrix();
     temp.multiplyMatrices(light.projectionMatrix,light.matrixWorldInverse).toArray(frame,16);
     frame.set(camera.position.toArray(),32);
     frame.set([view.time,view.aspect,canvas.width,canvas.height],40);
     if(ao){
       const m=camera.matrixWorld.elements,factor=2/(camera.projectionMatrix.elements[5]*canvas.height);
       frame.set([m[0]*factor,m[1]*factor,m[2]*factor,camera.near,-m[4]*factor,-m[5]*factor,-m[6]*factor,camera.far],80)
     }
     spec.update?.(extra);
     visible.length=0;casters.length=0;effects.length=0;
     let triangles=0;
     for(const item of meshes){
       const {i,m,len}=item;let node=m;
       let throwsShadow=!!shadowView;
       while(node&&node.visible){
         if(node.userData.skipShadow)throwsShadow=false;
         node=node.parent
       }
       if(node)continue;
       const off=40*i;
       m.matrixWorld.toArray(matData,off);normal.copy(m.matrixWorld).invert().transpose().toArray(matData,off+16);
       matData[off+32]=m.material.userData.finish||0;
       matData[off+33]=m.userData.gpuTag||0;
       matData[off+34]=m.material.opacity;
       if(m.userData.motion)m.userData.motion.toArray(matData,off+36);
       if(throwsShadow&&!m.userData.gpuSurface)casters.push(item);
       (m.userData.gpuSurface?effects:visible).push(item);triangles+=len/3
     }
     device.queue.writeBuffer(uniforms,0,frame);
     device.queue.writeBuffer(transforms,0,matData);
     const commands=device.createCommandEncoder();
     function draw(pass,pipeline,list=visible){
       pass.setPipeline(pipeline);pass.setBindGroup(0,data);
       pass.setVertexBuffer(0,vb);pass.setIndexBuffer(ib,'uint32');
       for(const {first,len,i} of list)pass.drawIndexed(len,1,first,0,i)
     }
     if(shadowView){
       const p=commands.beginRenderPass({colorAttachments:[],depthStencilAttachment:{
         view:shadowView,depthLoadOp:'clear',depthClearValue:1,depthStoreOp:'store'
       }});
       draw(p,depth,casters);p.end()
     }
     if(frontView){
       const p=commands.beginRenderPass({colorAttachments:[],depthStencilAttachment:{
         view:frontView,depthLoadOp:'clear',depthClearValue:1,depthStoreOp:'store'
       }});
       draw(p,front);p.end()
     }
     const out=context.getCurrentTexture().createView();
     const pass=commands.beginRenderPass({colorAttachments:[{
       view:target?target.createView():out,resolveTarget:target?out:undefined,
       loadOp:'clear',clearValue:[.08,.13,.16,1],storeOp:target?'discard':'store'
     }],depthStencilAttachment:{view:z.createView(),depthLoadOp:'clear',depthClearValue:1,depthStoreOp:'discard'}});
     pass.setBindGroup(0,data);pass.setBindGroup(1,imageGroup);
     pass.setPipeline(sky);pass.draw(3);
     draw(pass,surface);
     if(effect)draw(pass,effect,effects);
     if(post){pass.setPipeline(post);pass.draw(3)}
     pass.end();device.queue.submit([commands.finish()]);
     info.render.calls=visible.length*(ao?2:1)+casters.length+1+(post?1:0)+effects.length;info.render.triangles=triangles
   }
   return {gpu:true,info,setSize,render,ready:()=>device.queue.onSubmittedWorkDone(),dispose(){
     if(closed)return;
     closed=true;context.unconfigure();target?.destroy();z?.destroy();shadowTexture?.destroy();frontTexture?.destroy();device.destroy()
   }}
 }catch(e){closed=true;device.destroy();throw e}
}
