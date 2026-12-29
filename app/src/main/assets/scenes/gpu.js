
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
   const shadowEdge=spec.shadow||0,samples=conf.aa===false?1:4;
   const format=gpu.getPreferredCanvasFormat();
   const colorTarget={format},depthFormat='depth24plus';
   const errors=e=>{if(!closed)fail(Error('GPU '+(e?.message||e?.reason||e)))};
   device.lost.then(errors);
   device.addEventListener('uncapturederror',e=>errors(e.error));
   device.pushErrorScope('validation');
   const frame=new Float32Array(80);
   const globals=`
     struct Frame {
       vp:mat4x4f, sun:mat4x4f, eye:vec4f, light:vec4f, clock:vec4f, extra:array<vec4f,9>
     }
     struct ObjectData { model:mat4x4f, normal:mat4x4f, params:vec4f }
     struct VertexIn {
       @location(0) pos:vec3f, @location(1) normal:vec3f,
       @location(2) color:vec3f, @location(3) uv:vec2f, @builtin(instance_index) n:u32
     }
     struct Surface {
       @builtin(position) clip:vec4f, @location(0) world:vec3f, @location(1) n:vec3f,
       @location(2) albedo:vec3f, @location(3) params:vec4f, @location(4) uv:vec2f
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
     fn posOf(v:VertexIn)->vec3f{
        let ob=objects[v.n];
        var p=v.pos;
        ${spec.deform||''}
        return (ob.model*vec4f(p,1.)).xyz;
     }
     @vertex fn mainV(v:VertexIn)->Surface{
        var a:Surface;
        a.world=posOf(v);
        a.n=(objects[v.n].normal*vec4f(v.normal,0.)).xyz;
        a.albedo=v.color;a.params=objects[v.n].params;a.uv=v.uv;
        a.clip=project(f.vp,a.world);
        return a;
     }
     @vertex fn depthV(v:VertexIn)->@builtin(position) vec4f{
        return project(f.sun,posOf(v));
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
        var sum=0.;
        for(var i=-1;i<=1;i++){
          for(var j=-1;j<=1;j++){
            let offset=vec2f(f32(i),f32(j))*texel*1.39;
            sum+=textureSampleCompareLevel(shadeMap,shadeSampler,uv+offset,cmpDepth);
          }
        }
        return sum/9.;
     }
   `:'fn shade(p:vec3f,n:vec3f)->f32{return 1.;}';
   const source=globals+shadow+(spec.bindings||'')+`
     @fragment fn lit(v:Surface,@builtin(front_facing) face:bool)->@location(0) vec4f {
        let albedo=v.albedo;
        let N=normalize(v.n)*select(-1.,1.,face);
        let V=normalize(f.eye.xyz-v.world);
        let L=normalize(f.light.xyz);
        let H=normalize(L+V);
        let light=shade(v.world,N);
        let gloss=v.params.x;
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
     make({vertex,fragment:{module,entryPoint:'lit',targets:[colorTarget]},depthStencil:depthState}),
     make({vertex:{module,entryPoint:'skyV'},fragment:{module,entryPoint:'sky',targets:[colorTarget]},depthStencil:{...depthState,depthWriteEnabled:false}}),
     shadowEdge&&make({layout:device.createPipelineLayout({bindGroupLayouts:[dataLayout]}),vertex:{...vertex,entryPoint:'depthV'},multisample:{count:1},depthStencil:{...depthState,format:'depth32float',depthBias:1,depthBiasSlopeScale:1.25}}),
     spec.post&&make({vertex:{module,entryPoint:'skyV'},fragment:{module,entryPoint:'post',targets:[{format,blend:spec.blend||{
       color:{srcFactor:'src-alpha',dstFactor:'one',operation:'add'},alpha:{srcFactor:'one',dstFactor:'one',operation:'max'}
     }}]},depthStencil:{...depthState,depthWriteEnabled:false,depthCompare:'always'}})
   ]);
   const meshes=[],vs=[],indices=[];
   scene.traverse(m=>{
     if(!m.isMesh||(m.material.isShaderMaterial&&!m.userData.gpuSurface&&!m.userData.gpuDraw)||m.isInstancedMesh||m.userData.gpuSkip)return;
     const {position:p,normal:n,color:c,uv}=m.geometry.attributes;
     const idx=m.geometry.index,base=vs.length/11,first=indices.length,mc=m.material.color||{r:1,g:1,b:1};
     if(!p||!n)return;
     for(let i=0;i<p.count;i++){
       vs.push(p.getX(i),p.getY(i),p.getZ(i),n.getX(i),n.getY(i),n.getZ(i),
         (c?c.getX(i):1)*mc.r,(c?c.getY(i):1)*mc.g,(c?c.getZ(i):1)*mc.b,uv?uv.getX(i):0,uv?uv.getY(i):0)
     }
     const len=idx?idx.count:p.count;
     for(let i=0;i<len;i++)indices.push(base+(idx?idx.getX(i):i));
     meshes.push({m,first,len,i:meshes.length})
   });
   function bufferOf(arr,usage){
     const b=device.createBuffer({size:Math.max(arr.byteLength,4),usage:usage|GPUBufferUsage.COPY_DST});
     device.queue.writeBuffer(b,0,arr);return b
   }
   if(spec.ordered)meshes.sort((a,b)=>a.m.renderOrder-b.m.renderOrder);
   const matData=new Float32Array(36*Math.max(1,meshes.length));
   const vb=bufferOf(new Float32Array(vs),GPUBufferUsage.VERTEX),ib=bufferOf(new Uint32Array(indices),GPUBufferUsage.INDEX);
   const uniforms=bufferOf(frame,GPUBufferUsage.UNIFORM),transforms=bufferOf(matData,GPUBufferUsage.STORAGE);
   const data=device.createBindGroup({layout:dataLayout,entries:[{binding:0,resource:{buffer:uniforms}},{binding:1,resource:{buffer:transforms}}]});
   const [effect,surface,sky,depth,post]=await isReady;
   const error=await device.popErrorScope();
   if(error)throw Error(error.message);
   const context=canvas.getContext('webgpu');
   context.configure({device,format,alphaMode:'opaque'});
   let target,z;
   const info={render:{calls:0,triangles:0}};
   const temp=new T.Matrix4(),extra=frame.subarray(44);
   const light=new T.OrthographicCamera(-1,1,1,-1,.01,26);
   const normal=new T.Matrix4();
   function setSize(w,h){
     if(target||z){target?.destroy();z?.destroy()}
     canvas.width=w;canvas.height=h;
     const opt={size:[w,h],sampleCount:samples,usage:GPUTextureUsage.RENDER_ATTACHMENT};
     if(samples>1)target=device.createTexture({...opt,format});
     z=device.createTexture({...opt,format:depthFormat})
   }

   const visible=[],effects=[];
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
     spec.update?.(extra);
     visible.length=0;effects.length=0;
     let triangles=0;
     for(const item of meshes){
       const {i,m,len}=item;let node=m;
       while(node&&node.visible)node=node.parent;
       if(node)continue;
       const off=36*i;
       m.matrixWorld.toArray(matData,off);normal.copy(m.matrixWorld).invert().transpose().toArray(matData,off+16);
       matData[off+32]=m.material.userData.finish||0;
       matData[off+33]=m.userData.gpuTag||0;
       matData[off+34]=m.material.opacity;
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
       draw(p,depth);p.end()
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
     info.render.calls=visible.length*(shadowEdge?2:1)+1+(post?1:0)+effects.length;info.render.triangles=triangles
   }
   return {gpu:true,info,setSize,render,ready:()=>device.queue.onSubmittedWorkDone(),dispose(){
     if(closed)return;
     closed=true;context.unconfigure();target?.destroy();z?.destroy();shadowTexture?.destroy();device.destroy()
   }}
 }catch(e){closed=true;device.destroy();throw e}
}
