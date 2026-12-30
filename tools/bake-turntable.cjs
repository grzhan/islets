// Orthographic studio lighting for the moving parts of the tabletop record player.
// Offline only. Regenerate with node tools/bake-turntable.cjs [output directory].
// All parts are original. Render in local coordinates, with the arm pivot at (0,0)
// and the diamond at (0,119). Android composes these at gameplay time.
'use strict';
const fs=require('node:fs'),path=require('node:path'),zlib=require('node:zlib');
const dir=process.argv[2]||path.join(__dirname,'../app/src/main/res/raw');
fs.mkdirSync(dir,{recursive:true});
const {PI,abs,sin,cos,sqrt,pow,max,min,atan2,exp,hypot,round,floor}=Math;
const clamp=(x,l=0,h=1)=>max(l,min(h,x)),tau=2*PI,rad=PI/180;
function checksum(data){
 let value=-1;
 for(let i=0;i<data.length;i++){
   value^=data[i];
   for(let k=0;k<8;k++)value=(value>>>1)^((value&1)?0xedb88320:0)
 }
 return (~value)>>>0
}
function int(n){const buf=Buffer.allocUnsafe(4);buf.writeUInt32BE(n,0);return buf}
function chunk(type,data){
 const all=Buffer.concat([Buffer.from(type),data]);
 return Buffer.concat([int(data.length),all,int(checksum(all))])
}
function image(name,w,h,scale,left,top,surface,samples=2){
 const width=w*scale,height=h*scale;
 const bytes=Buffer.alloc(height*(width*4+1));
 for(let y=0;y<height;y++)for(let x=0;x<width;x++){
   let R=0,G=0,B=0,n=0;
   for(let i=0;i<samples;i++)for(let j=0;j<samples;j++){
     const rgb=surface((x+(i+.5)/samples)/scale+left,(y+(j+.5)/samples)/scale+top);
     if(rgb){R+=rgb[0];G+=rgb[1];B+=rgb[2];n++}
   }
   if(!n)continue;
   const offset=(width*4+1)*y+1+x*4;
   bytes[offset]=clamp(round(R/n),0,255);bytes[offset+1]=clamp(round(G/n),0,255);
   bytes[offset+2]=clamp(round(B/n),0,255);bytes[offset+3]=round(255*n/(samples*samples))
 }
 const png=Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
  chunk('IHDR',Buffer.concat([int(width),int(height),Buffer.from([8,6,0,0,0])])),
  chunk('IDAT',zlib.deflateSync(bytes,{level:9})),chunk('IEND',Buffer.alloc(0))]);
 fs.writeFileSync(path.join(dir,name+'.png'),png);
 console.log(name,width,height,png.length)
}
const bump=(x,m,w)=>exp(-(((x-m)/w)**2));
const steel=[.94,.972,1.02],dark=[.16,.181,.201],graphite=[.38,.412,.45],
    brass=[1.16,.835,.43],copper=[1.19,.575,.263],ember=[1,.204,.068];
const tint=(metal,v)=>[metal[0]*v,metal[1]*v,metal[2]*v];
// Facing viewer is +Z. Reflect parallel rays in a broad dark studio with
// overhead softboxes and two narrow windows. The high-frequency radial
// marks are turned into the lathed surfaces, not a highlight texture.
function studio(nx,ny,nz){
 const x=2*nz*nx,y=2*nz*ny,z=2*nz*nz-1;
 return 37+71*max(0,z)+49*max(0,-x)+22*max(0,-y)
     +145*bump(x,-.49,.21)*bump(y,-.2,.98)+87*bump(y,-.65,.2)
     +130*bump(x,.53,.11)*bump(y,-.04,.84)+55*bump(y,.72,.17)
     +71*bump(z,-.3,.12)-44*bump(x,.12,.191)-31*bump(y,.285,.061)
}
function cone(a,b){
 return 48*sin(2*a-.25+b)+27*cos(3*a-1.11)+37*sin(5*a+1.41-b)
     +56*bump(cos(a-.601),-.07,.194)+24*bump(cos(a-1.023),0,.117)
}
function turned(x,y,steps,off=0){
 const r=hypot(x,y),a=atan2(y,x);
 for(const [outer,tone,kind,depth=0] of steps){
   if(r>outer)continue;
   const k=clamp(abs(depth),0,.96)*Math.sign(depth),l=r||.01;
   const brush=4*sin(37*r)+3.28*cos(49.7*r)+1.76*sin(8.97*r);
   const shine=kind===0?tone:
    kind===1?153+cone(a+off,.04)+brush:
    kind===2?studio(k*x/l,k*y/l,sqrt(1-k*k))+brush:
    kind===3?studio(.917*x/outer,.917*y/outer,sqrt(1-(.917*r/outer)**2)):
    kind===4?96+cone(a,.073)*.711+77*max(0,sin(102*a))+28*cos(102*a):
    137+cone(a+off,.04)*.47+brush;
   return kind===0?shine:tint(tone,shine)
 }
}
const grooves=[42.6,47.2,51.7,58.4,65.1,72.97,77.3,84.3,91.6,94.5];
function record(x,y){
 const r=hypot(x,y),a=atan2(y,x);
 if(r>96)return;
 if(r>94.5)return turned(x,y,[[95.1,graphite,2,-.56],[95.4,graphite,1],[95.7,steel,2,.66],[96,dark,2,.93]]);
 const beam=cos(a+.706);
 const flare=bump(beam,.045,.245)*.56+bump(beam,.033,.109)*.546+
    .268*bump(cos(a-1.072),-.036,.258)+.153*bump(cos(a-1.344),.02,.09);
 const grain=sin(r*19.1+.08*a)+.41*cos(r*9.4)+.31*cos(r*4.4);
 let v=13.7+3.3*sin(2*a+.96)+3.7*cos(a-.41)+flare*(64.1+5*cos(4*a))+
     3.01*grain+1.83*cos(r*2.361)+1.62*sin(r*7.4712)+.827*cos(r*76.3);
 if(r<40.44)v*=.65;
 if(r>=40&&r<=42)v+=31.2*bump(r,41.13,.28);
 for(let gap of grooves)if(abs(r-gap)<.97)v=v*(1-.5*bump(r,gap,.38))+14*bump(r,gap-.36,.22);
 if(r>92.3)v*=.75;
 const iridescence=flare*.15;
 return [v*(.884+iridescence*sin(.072*r))+.83,v*(.952+iridescence*cos(.072*r))+.91,v*1.014+2.58]
}
image('deck_record',192,192,4,-96,-96,record,3);
const platter=[
 [79.3,dark,0],[96.2,graphite,2,-.6],[96.85,dark,2,.02],
 [97.4,steel,2,-.43],[98.3,steel,1],[99.33,steel,4],[100.04,graphite,1],
 [100.75,steel,2,.341],[101.5,dark,2,.71],[102,graphite,2,.97]
];
image('deck_platter',204,204,3,-102,-102,(x,y)=>turned(x,y,platter),2);
const pivot=[
 [4.5,steel,1],[4.88,steel,2,.51],[5.52,dark,1],[7.67,steel,5],[7.96,steel,2,.49],
 [8.42,dark,2,-.76],[9.14,brass,1],[9.5,brass,2,.61],[10.74,dark,1],
 [11.67,graphite,2,-.23],[13.89,steel,1],[14.41,steel,2,.4],[15.71,steel,4],
 [16.57,graphite,2,-.27],[17.59,dark,2,.56],[18.1,graphite,2,.819]
];
image('deck_bearing',38,38,5,-19,-19,(x,y)=>turned(x,y,pivot),3);
const spindle=[[3.27,steel,3],[3.72,steel,2,.91],[4.41,dark,1],[5.91,brass,1],[6.58,dark,2,.7]];
image('deck_pin',14,14,6,-7,-7,(x,y)=>turned(x,y,spindle),3);
// Cylindrical aluminium S-arm, stepped ferrules, a red stylus and a
// finger lift. Sample true cylinder and fillet normals in orthographic view.
function tube(x,y,x1,y1,x2,y2,r,material){
 const vx=x2-x1,vy=y2-y1;
 const t=clamp(((x-x1)*vx+(y-y1)*vy)/(vx*vx+vy*vy));
 const dx=(x-x1-t*vx)/r,dy=(y-y1-t*vy)/r;
 const zz=1-dx*dx-dy*dy;
 if(zz<0)return;
 const nx=abs(vx)<abs(vy)*.16?dx:dx*.79+dy*.431;
 const value=studio(dx,dy,sqrt(zz))*.69+43+87*bump(nx,-.16,.159)-65*bump(nx,.25,.16);
 return tint(material,value)
}
function chamfer(x,y,cx,cy,w,h,edge,metal,rounding=.52){
 const dx=abs(x-cx)-(w*.5-rounding),dy=abs(y-cy)-(h*.5-rounding);
 const d=hypot(max(dx,0),max(dy,0))+min(max(dx,dy),0)-rounding;
 if(d>0)return;
 const e=clamp((d+edge)/edge);
 const nx=dx>dy?Math.sign(x-cx)*e:0,ny=dx>dy?0:Math.sign(y-cy)*e;
 const front=141+33*cos((x-cx)*.39)+42*bump(x,cx-w*.29,w*.19)+11*sin(.33*y)+2.31*sin(53*x);
 return tint(metal,front*(1-min(1,e*4))+(34+studio(nx,ny,sqrt(max(0,1-e*e))))*min(1,e*4))
}
function arm(x,y){
 if(y<0){
   const v=chamfer(x,y,0,-15,12.8,17,1.24,graphite,4.2);
   if(!v)return;
   return abs(y+16)<3?chamfer(x,y,0,-16,12.8,6.3,1.2,steel,1)||v:v
 }
 const headX=(x+.29)*.982-(y-118)*.189;
 const headY=(x+.29)*.189+(y-118)*.982;
 if(y>90){
    const u=headX,v=headY;
    const screw=[[.75,steel,3],[1,graphite,2,-.49],[1.26,steel,2,.57]];
    const slot=(abs(u)<.72&&abs(v+6)<4.51);
    const pin=turned(u-3.11,v+7.14,screw)||turned(u+3.11,v+7.14,screw);
    if(pin)return pin;
    if(abs(u)<4.13&&abs(v-1)<.85)return tint(ember,221);
    const head=chamfer(u,v,0,-5.76,11.39,16.6,1.07,graphite,2);
    if(head&&!slot)return head;
    const lift=tube(u,v,4.5,-5,12.44,-7.5,1.13,steel)||chamfer(u,v,13.1,-7.74,4.77,3.76,.81,steel,1.41);
    if(lift)return lift;
    const tip=chamfer(u,v,0,-2.17,9.1,15,.96,ember,1.71);
    if(tip)return tip;
    if(v>=-17&&v<=-12&&abs(u)<4.25){
       return tube(u,v,0,-18,0,-9,4.25,v< -14?brass:dark)
    }
 }
 if(y<26&&abs(x)<5.6){
    if(y>=22.7)return tube(x,y,0,8,0,29,4.8,y>24.6?graphite:brass);
    return tube(x,y,0,7,0,28,5.5,abs(y-20)<.756?dark:steel)
 }
 return tube(x,y,0,0,0,64,3.37,steel)||tube(x,y,0,64,3.3,80,3.37,steel)||
   tube(x,y,3.3,80,1.31,105,3.37,steel)
}
image('deck_arm',40,156,5,-20,-26,arm,4);
const key=[
 [28.15,steel,5],[28.71,steel,2,.281],[29.18,steel,2,.529],[29.82,steel,2,.867],
 [30.18,graphite,2,.918],[31,steel,2,-.381],[32.21,graphite,2,-.14],[33.23,dark,1],
 [33.9,steel,2,-.561],[34.31,steel,1],[35,steel,2,.431]
];
image('deck_wheel',70,70,5,-35,-35,(x,y)=>turned(x,y,key),3);
