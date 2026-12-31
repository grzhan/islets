// One set of surface charts for card, catalog and spatial models. Only the
// WebGL product view needs a studio. The native objects use the room's light.
function atelier(k,figure=false){
 const {root,scene,dir,shade,backdrop,T,PI,tau,cos,sin,clamp,cyl,box,group}=k;
 if(!k.volume){
   scene.add(new T.HemisphereLight(0xfff6e7,figure?0x9e7560:0x827994,figure?1.36:1.24));
   dir(0xfff3e0,figure?2.48:2.19,-3.8,5.3,3.2);
   dir(0xd9f4ff,figure?1.8:1.37,3,3,-3.7);
   dir(figure?0xffce8b:0xffbc73,.92,-3,.65,-3.6);
   backdrop(`void main(){
     vec2 p=vUv-vec2(.43,.52);
     float g=smoothstep(.03,.82,length(p*vec2(1.,.84)));
     vec3 c=mix(`+(figure?'vec3(.96,.90,.79),vec3(.47,.56,.55)':'vec3(.225,.353,.424),vec3(.031,.058,.119)')+`,g);
     c+=.016*(fract(sin(dot(gl_FragCoord.xy,vec2(9.15,43.73)))*719.36)-.5);
     gl_FragColor=vec4(c,1.);
   }`);
   shade(root,0,-.006,0,figure?3.7:6,figure?2.9:4,.68,0x101425);
   shade(root,0,-.004,0,figure?2.1:4.7,figure?1.95:3.2,.63,0x19101b)
 }
 // Two long studio windows in reflected view space. A highlight tracks the
 // actual polished surface, including the moving gear rims and curved key.
 function prepareGL(){
   root.traverse(o=>{
     const m=o.material;
     if(!m?.isMeshPhongMaterial)return;
     const finish=m.userData.finish;
     const metal=finish===3;
     if(metal){m.shininess=66;m.specular.setHex(0x787064)}
     if(finish===1){m.shininess=49;m.specular.setHex(0x2a2623)}
     if(finish===5){m.shininess=21;m.specular.setHex(0x28231d)}
     m.customProgramCacheKey=()=>metal?'milled':'satin';
     m.onBeforeCompile=shader=>{
       const lighting=`
         vec3 eye=normalize(vViewPosition);
         vec3 ref=reflect(-eye,normal);
         float rim=pow(1.-clamp(dot(normal,eye),0.,1.),3.);
         float panel=smoothstep(.785,.935,dot(ref,normalize(vec3(-.67,.27,.65))));
         float strip=1.-smoothstep(.037,.16,abs(ref.y+.17*ref.x-.47));
         float bounce=1.-smoothstep(.04,.34,abs(ref.y+.63));
       `+(metal?`
         vec3 foil=diffuseColor.rgb;
         float exposure=.362+.252*smoothstep(-.17,.16,ref.y)+.18*bounce+.26*rim;
         outgoingLight=outgoingLight*.554+foil*(exposure-.275+1.02*panel+.93*strip)
            +vec3(.84,.81,.78)*(.13*panel+.14*strip+.094*bounce+.056*rim);
       `:`
         outgoingLight+=rim*vec3(.081,.076,.064)*(.53+.47*normal.y);
       `);
       shader.fragmentShader=shader.fragmentShader.replace('#include <opaque_fragment>',lighting+'\n#include <opaque_fragment>')
     }
   })
 }
 // A cut across growth rings, modulated by the direction of the cut. The
 // same function is sampled on both sides of each wrapped UV seam.
 function timber(x,y,z,seed,s=1){
   const a=seed*2.628;
   const p=(x*cos(a)+z*sin(a))*s+.42,q=(z*cos(a)-x*sin(a))*s;
   const h=y*s;
   const bow=.016*sin(10*h+3*q+a)+.008*sin(27*q-6*h)+.004*cos(25*p+15*h);
   const cut=Math.hypot(p+bow,q*.83+.073*cos(2*h+a));
   const ring=(cut+.0023*sin(83*cut+6*h)+.0017*sin(53*cut-8*q))*292;
   const fibre=.5+.5*sin(ring+.55*cos(ring*.43));
   const pore=.5+.5*cos(534*p+161*q+4*h+2.5*sin(9*h+48*q));
   return .99+.059*sin(64*cut)+.036*cos(143*cut)+.059*fibre-.153*fibre**8+.038*sin(2*ring)-.075*pore**7
 }
 // Parent +Y is the screw axis. A real slotted head has a rim, a shadow
 // well and a narrow dark groove, so it still reads when viewed edge-on.
 function screw(parent,x,y,z,r,gold,slot,angle=0,n=14){
   const g=group(parent,'',x,y,z);
   cyl(g,0,0,0,r*1.23,r*1.23,r*.145,slot,1,n);
   cyl(g,0,r*.12,0,r*.88,r,r*.27,gold,3,n);
   box(g,0,r*.26,0,r*1.29,r*.018,r*.18,slot,0,0).rotation.y=angle;
   return g
 }
 // Fit an envelope in the four perspective half-spaces. The offsets
 // centre the silhouette, including the key and the tilted lid. This is
 // independent of the boat's phase, so the camera never pumps on playback.
 function frame(points,yaw,pitch,margin=.906,fov=34){
   const h=Math.tan(fov*PI/360)*margin,w=h*k.view.aspect;
   const sy=sin(yaw),cy=cos(yaw),sp=sin(pitch),cp=cos(pitch);
   let l=-Infinity,r=l,t=l,b=l;
   for(const [x,y,z] of points){
     const depth=x*sy+z*cy;
     const u=(x*cy-z*sy)/w,v=(y*cp-depth*sp)/h,d=depth*cp+y*sp;
     l=Math.max(l,d-u);r=Math.max(r,d+u);
     t=Math.max(t,d+v);b=Math.max(b,d-v)
   }
   const u=w*(r-l)*.5,v=h*(t-b)*.5;
   k.orbit([u*cy-v*sp*sy,v*cp,-u*sy-v*sp*cy],Math.max(r+l,t+b)*.5,yaw,pitch,fov)
 }
 return {prepareGL,timber,screw,frame}
}

scenes[122]=({root,group,oval,cyl})=>{
 for(const [name,c] of [['Fixed',0xffb548],['Probe',0x5affe2]])
   oval(group(root,name),0,0,0,.008,.008,.008,c,2);
 cyl(group(root,'Length'),0,.5,0,.0018,.0018,1,0x53eed2,2,10)
};
