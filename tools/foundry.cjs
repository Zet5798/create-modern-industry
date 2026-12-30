// Foundry 2027 source art. Run with Node 22+ from the project root after editing.
// This updates the texture sheets and Java model definitions. Run Gradle runData
// afterwards. Building or playing the mod does not need Node.
/* Model sketches. Coordinates in sixteenths. NORTH faces the operator. */
const fs=require('node:fs'), z=require('node:zlib');
const dirs=['north','south','west','east','up','down'];
const colors={
  iron:'161820 272a34 3a3f4b 555d68 707a81 959d9e c2c7ba',
  black:'0f1119 161922 232730 2f3540 454851 636975 909799',
  pewter:'262533 424450 636975 858d90 aab4ae cecec0 e8e6d3',
  steel:'202634 363e4e 626f7d 889aa0 b8c7c4 e3ebe1 fffaea',
  red:'421d1c 672f24 97422b c45532 e0824f f0ac6d ffda96',
  copper:'391f23 6c3427 9b5235 be6e46 dc8f5e f5b576 ffd99a',
  brass:'3c241e 674020 95602b c28e40 e0b55c f6d680 fff1b6',
  teal:'10252b 183840 205458 2b7371 4c9389 79b29d b0d4b8',
  enamel:'132128 203337 2a4548 375858 547472 779488 a5b6a0',
  white:'433637 786352 a78f72 cfb998 e9d6ad f7eac5 fffbe1',
  jade:'0b2f36 115254 167f78 2eb797 66dcad a3f5c2 e8ffe1',
  sky:'172738 1f4562 32769a 64adc5 94d4e4 c5ede8 fffdea',
  wood:'25181b 442826 64412f 855236 a36943 d3975d ecb67b',
  fire:'450f17 852320 c53d1e f27726 ffad3b ffda67 fff6b5',
  blue:'161a3d 143b69 206895 339fce 6cddf9 a2f5ff f4ffff',
  violet:'201831 453054 71477f 9766ac b68bcd ecd2f8 fff2ff',
  dim:'211719 37221f 53372d 72402d a05b2c c18745 dcb359'
};
for(const [m,c] of Object.entries(colors)) colors[m]=c.split(' ').map(v=>parseInt(v,16));
const boards={}, tiles={}; let model, wide=false;
function begin(id, allowWide=false){wide=allowWide;model=boards[id]=[]}
function box(mat,x,y,z,X,Y,Z,faces={},rot=null){
  const lo=wide?-16:0, hi=wide?32:16;
  if (Math.min(x,y,z)<lo || Math.max(X,Y,Z)>hi) throw Error(mat+" extends outside the block");
  const dims=[X-x,Y-y,Z-z]; if(Math.min(...dims)<=0||Math.max(...dims)>(wide?32:16))throw Error(mat+' '+dims);
  const el={from:[x,y,z],to:[X,Y,Z],faces:{}};if(rot)el.rotation=rot;
  for(let i=0;i<6;i++) {
    const dir=dirs[i], key=faces[dir]||mat;
    const w=Math.min(16,Math.max(1,Math.round(dims[i===2||i===3?2:0])));
    const h=Math.min(16,Math.max(1,Math.round(dims[i<4?1:2])));
    const id=key+'_'+w+'_'+h;
    tiles[id]??={w,h,key,id};el.faces[dir]=id;
  }
  model.push(el)
}
// Reuse exact packed atlas tiles (e.g. for [-16..32] Mega Turbine shroud/rotor parts) without altering mill_*.png layout.
function ensureTile(key,w,h){
  const id=key+'_'+w+'_'+h;
  tiles[id]??={w,h,key,id};
  return id;
}
function rawBox(x,y,z,X,Y,Z,rot,north,south,west,east,up,down){
  const lo=wide?-16:0, hi=wide?32:16;
  if (Math.min(x,y,z)<lo || Math.max(X,Y,Z)>hi) throw Error('rawBox extends outside bounds');
  const dims=[X-x,Y-y,Z-z]; if(Math.min(...dims)<=0||Math.max(...dims)>(wide?32:16))throw Error('rawBox '+dims);
  const names=[north,south,west,east,up,down], faces={};
  for(let i=0;i<6;i++){
    if(!tiles[names[i]])throw Error('Unknown existing tile '+names[i]);
    faces[dirs[i]]=names[i];
  }
  const el={from:[x,y,z],to:[X,Y,Z],faces}; if(rot)el.rotation=rot;
  model.push(el);
}
const rot=(axis,angle,...origin)=>({axis,angle,origin});
function bearing(x) {
  const pos=x?16:0,dir=x?'east':'west',sign=x?-1:1;
  const sleeve=(m,d,t,w,face)=>box(m,...[Math.min(pos+sign*d,pos+sign*(d+t)),8-w/2,8-w/2,Math.max(pos+sign*d,pos+sign*(d+t)),8+w/2,8+w/2],{[dir]:face});
  sleeve('iron',1.25,2.25,8,'iron.bolts');sleeve('brass',.5,.75,6,'brass.port');sleeve('black',.15,.35,5,'black.port');
}
function bearings(){bearing(0);bearing(1)}
function stud(x,y,z,m='brass'){box(m,x,y,z,x+1,y+1,z+1)}
function rims(axis,mid,r,thick,a,b,m){
  // Eight segments of an octagonal hoop, assembled around a clear centre.
  let half=r*Math.tan(Math.PI/8);
  for(let i of [-1,1])for(let tilt of [0,45])for(let side of [0,1]){
    let A=i*r,B=i*(r-thick);
    let lo=Math.min(A,B),hi=Math.max(A,B);
    let u=side?[lo,hi]:[-half,half],v=side?[-half,half]:[lo,hi];
    let x=mid[0],y=mid[1],z=mid[2];
    let pts=axis==='z'?[x+u[0],y+v[0],a,x+u[1],y+v[1],b]:[x+u[0],a,z+v[0],x+u[1],b,z+v[1]];
    if(tilt){pts[axis==='z'?2:1]+=.02;pts[axis==='z'?5:4]-=.02}
    box(m,...pts,{},tilt?rot(axis,45,x,y,z):null);
  }
}
function gauge(x,y,z,w=5) {
  box('black',x-w/2-.4,y-w/2-.4,z+.55,x+w/2+.4,y+w/2+.4,z+1.5);
  box('brass',x-w/2,y-w/2,z,x+w/2,y+w/2,z+.55,{north:'white.dial'});
}
function flank(x,mat,y=8){
  const left=x===0;
  const block=(m,p,w,d,cap)=>box(m,left?p:16-p-d,y-w/2,8-w/2,left?p+d:16-p,y+w/2,8+w/2,{[left?'west':'east']:cap||m});
  block('black',1.35,7,2);block(mat,.65,6,.7,mat+'.bolts');block('brass',0,4,.65,'brass.port');
}
begin('industrial_turbine');
for(let x of [1,11]){box('iron',x+.15,0,2,x+3.85,2,15,{north:'pewter.bolts',west:'iron.beam',east:'iron.beam'});box('black',x+.6,2,4,x+3.4,3.8,13)}
box('enamel',2,2.4,4.2,14,13.4,13.5,{east:'enamel.vent',west:'enamel.vent',up:'enamel.bolts'});
box('black',2.2,2.2,2.9,13.8,13.8,4.3,{north:'black.hub'});
box('copper',4.5,4.5,13.5,11.5,11.5,15);
box('brass',5,5,15,11,11,16,{south:'brass.port'});
rims('z',[8,8,8],6.9,1.35,1.45,5,'teal');
rims('z',[8,8,8],6.54,.9,.72,1.45,'brass');
rims('z',[8,8,8],6.45,1.1,10.3,11.75,'copper');
flank(0,'copper');flank(1,'copper');
box('black',5,5,.5,11,11,2.89,{north:'brass.port'});
box('brass',5.5,5.5,.2,10.5,10.5,.51,{north:'iron.port'});
for(let x of [2,13])for(let y of [2,13]){box('iron',x-1,y-1,2.5,x+2,y+2,5.5,{north:'iron.bolts'});stud(x,y,1.5)}
box('iron',5,13.4,5,11,13.5,11);
begin('turbine_rotor');
for(let tilt of [0,45]){
  const R=tilt?rot('z',45,8,8,8):null;
  box('copper',2.6,7.15,13.5,13.4,8.85,15, {south:'copper.flute'},R);
  box('brass',7.15,2.6,13.44,8.85,13.4,14.95,{},R)
}
begin('hydraulic_press');
box('iron',2,6.1,3,14,11.98,13,{north:'iron.vent',south:'iron.vent'});
box('black',3,5.4,3.8,13,6.1,12.2);
box('pewter',1.2,12,2,14.8,14,14,{up:'pewter.bolts'});
box('teal',2,14,3,14,16,13,{up:'teal.vent'});
for(let x of [1,12]){
  box('teal',x,5.2,1.2,x+3,14.5,4.2,{north:'teal.bolts'});
  box('iron',x-.5,4.5,1,x+3.5,6.5,4.5,{north:'pewter'});
  box('brass',x+.5,14.5,1.7,x+2.5,15.5,3.7);
  box('copper',x+.5,5.5,12,x+2.5,13,14.3,{south:'copper.flute'});
}
box('black',4,7,1.75,12,12,3);
box('red',4.08,6.1,1.2,11.92,7.35,2.95,{north:'brass.hazard'});
gauge(8,10.5,.25,6);
box('copper',5,6,12.9,11,7.2,16);
box('sky.glass',5.6,7.2,14.5,10.4,14,16);
box('brass',5,14,13,11,15.5,16);
bearings();
begin('hydraulic_press_head');
box('iron',3,2.6,3,13,5,13,{north:'iron.bolts',south:'iron.bolts'});
box('brass.hazard',2.8,1,2.8,13.2,2.6,13.2);
box('steel',3.3,.55,3.3,12.7,1,12.7,{down:'steel.vent'});
begin('vertical_piston_shaft');
box('steel.flute',6.3,0,6.3,9.7,16,9.7,{up:'iron',down:'iron'});
begin('electrolyzer');
box('iron',2,5.8,3,14,8,13,{north:'iron.bolts'});
box('enamel',2,8,4.1,14,12.95,11.9,{up:'teal'});
box('copper',2,12.95,3,14,14,13,{up:'copper.bolts'});
for(let x of [1,11]){
 const gas=x===1?'sky':'jade';
 for(let z of [1,11]){
   box('black',x,7.5,z,x+4,9,z+4);
   box('copper',x+.5,9,z+.5,x+3.5,13,z+3.5,{north:gas+'.tube',south:gas+'.tube',east:gas+'.tube',west:gas+'.tube'});
   box('brass',x,13,z,x+4,15,z+4,{up:'copper.bolts'});
 }
 box('copper',x+1,14,6,x+3,15,10)
}
box('teal',5,14,5,11,15,11);
box('brass',6,15,6,10,16,10,{up:'brass.port'});
box('copper',5,8,1,11,13,4,{north:'copper.bolts'});
box('red',6,6,0,10,10,1,{north:'red.port'});
box('brass',5,8,12,11,13,15,{south:'brass.bolts'});
box('brass',6,6,15,10,10,16,{south:'brass.port'});
box('white',5.5,11,.8,10.5,12,1.5,{north:'white.pair'});
box('white',5.5,11,14.5,10.5,12,15.2,{south:'white.single'});
for(let x of [4,9])box(x===4?'pewter':'copper',x,4,6.5,x+3,5.8,9.5);
bearings();
begin('electrolyzer_electrodes');
for(let x of [4.25,9.75])box(x<5?'steel.flute':'copper.flute',x,0,7,x+2,16,9);
begin('electrorefining_cell');
box('enamel',1,12.5,3,15,15,13,{up:'teal.bolts',north:'teal'});
for(let x of [0,13]){
 box('copper',x,6.5,2,x+3,15.5,14,{up:'copper.bolts',north:'copper.bolts'});
 box('brass',x+.5,15.5,4,x+2.5,16,12)
}
box('black',3,7,5,13,12.5,11,{north:'iron.spool',south:'iron.spool'});
for(let x of [3.1,11.9])box('brass',x,6.4,4.5,x+1,13,11.5);
box('teal',5,12,1.5,11,15.2,3.5,{north:'teal.arrows'});
box('brass',4,15,7,12,16,9);
bearings();
begin('hoist_chain');
for(let y of [0,4,8,12]){
 box('pewter',7.35,y,7,8.65,y+2,9);
 box('iron',6.9,y+2,7.3,9.1,y+4,8.7)
}
begin('electrorefining_cell_electrodes');
box('iron',4,.3,4,12,1.7,12,{up:'iron.vent'});
for(let x of [4,10.5])for(let zz of [4,10.5])box('copper',x,1.7,zz,x+1.5,6.2,zz+1.5);
box('brass',4,6.2,4,12,7.6,12);
for(let zz of [3.8,11.4])box('teal',3.85,1.3,zz,12.15,2.4,zz+.8);
begin('centrifuge');
box('iron',3,7,3,13,13,13,{north:'black.vent',east:'black.vent',west:'black.vent',south:'black.vent'});
rims('y',[8,8,8],6.9,1.9,8,13,'enamel.vent');
rims('y',[8,8,8],7,1.9,12.8,14.4,'teal');
rims('y',[8,8,8],6.5,1.8,6.4,8,'pewter');
box('iron',3,13,3,13,14.7,13,{up:'iron.bolts'});
box('brass',5,14.7,5,11,15.5,11,{up:'brass.hub'});
box('copper',4.5,5,4.5,11.5,7,11.5);
box('black',5,4,5,11,5,11);
bearings();
begin('centrifuge_drum');
box('brass',6.6,0,6.6,9.4,9,9.4);
for(let tilt of [0,45]){
 const R=tilt?rot('y',45,8,8,8):null;
 box('pewter.vent',3,.8,7.45,13,6,8.55,{},R);
 box('iron.vent',7.45,.9,3,8.55,5.9,13,{},R)
}
rims('y',[8,8,8],5.1,.9,.2,1.3,'copper');
// Keep the first edition's packing order. Other machines share these tiles,
// so removing or reordering them would move hundreds of existing face UVs.
for (const id of `
 wood_14_4 wood.flute_14_4 wood_10_4 wood.bolts_14_10 wood_14_10 teal.bolts_3_8
 teal_3_8 teal_7_8 teal_3_7 brass_3_1 brass_10_1 brass.bolts_3_10 brass_3_10
 black_16_2 black_1_2 black_16_1 brass.scale_16_1 brass_16_1 steel_14_1 steel_1_1
 teal_8_2 teal.bolts_8_8 teal_8_8 sky.glass_3_5 sky.glass_3_3 copper_4_4 iron_4_5
 iron.vent_4_5 teal.bolts_4_4 teal_4_4 brass_3_4 steel.flute_2_4 black_2_2
`.trim().split(/\s+/)) {
 const [key,w,h]=id.split('_');
 tiles[id]={id,key,w:Number(w),h:Number(h)};
}

// Lock the classic sheets before adding the new gantry. Its rail runs
// east-west and the cross slide travels from the front lip back to the jig.
function assembler(){
 begin('precision_assembler');
 box('wood',1.25,12,3,15.25,15.5,13,{up:'wood.bolts',south:'wood.flute'});
 box('enamel',3.5,10,3.8,12.5,12,11.8,{north:'iron.vent'});
 box('teal',4,15.5,4,12,16,12,{up:'teal.vent'});
 box('black',1,10.6,1.3,15,12.7,3.8);
 box('brass',1,10.85,.75,15,12.55,1.3,{north:'brass.ruler'});
 box('iron',1,8.35,3.55,15,9.3,4.35);
 // Hydrogen level is visible through a pair of windows above the rail.
 box('iron',3,12.7,.93,13,15.7,3);
 box('sky.glass',3.75,13.05,.55,12.25,15.35,.93);
 for(let x of [3.1,7.65,12.2])box('copper',x,12.75,.28,x+.7,15.65,.93);
 for(let x of [0,13]){
   box('teal',x+.08,6,.45,x+2.92,15.35,3.75,{north:'teal.flute'});
   box('brass',x,14.95,.15,x+3,16,12,{up:'brass.bolts'});
   box('iron',x+.25,5.25,.25,x+2.75,7.05,4.5);
   box('brass',x+.32,7.2,.12,x+2.68,9.58,2.1,{north:'brass.port'});
   box('teal',x+.18,11.9,3.75,x+2.82,14.95,12);
   box('teal',x+.4,5,12,x+3,14.5,15.35,{south:'teal.bolts'});
 }
 box('copper',3,10.7,12.02,13,12.55,14.4,{south:'copper.flute'});
 box('black',5.75,4,11.95,10.25,13,15.22,{south:'iron.vent'});
 box('brass',6,11.8,14.25,10,15.8,16,{south:'brass.port'});
 bearings();

 // Left and right bearings support a driven lead screw. This partial is
 // centered on the axis so it turns in both the world and JEI.
 begin('precision_assembler_screw');
 box('steel.thread',1.8,7.28,7.28,14.2,8.72,8.72);
 for(let x of [2.4,12.8])box('copper',x,7,7,x+.8,9,9);

 begin('precision_assembler_arm');
 box('enamel',6.25,6.1,.1,9.75,10.55,3.52,{north:'teal.bolts'});
 box('brass',6.65,6.9,0,9.35,9.6,.6,{north:'brass.index'});
 box('red',7.46,10.2,.18,8.54,11.55,.65);
 box('steel',7.1,5.5,1.4,8.9,6.7,11.6,{west:'steel.scale',east:'steel.scale'});
 box('copper',6.72,5.1,10.75,9.28,6.9,11.83);

 // Traveling collet with a copper welding tip tucked between the fingers.
 begin('precision_assembler_spindle');
 box('black',5.88,2.15,6.4,10.12,3.1,9.6,{north:'iron.beam'});
 box('teal',6.5,3.1,6.5,9.5,4.3,9.5);
 box('brass',6.75,4.3,6.75,9.25,5,9.25);
 box('copper',7.5,1.1,7.5,8.5,2.15,8.5);
 box('fire',7.65,.58,7.65,8.35,1.1,8.35);
 begin('precision_assembler_jaw');
 box('steel',8.48,2.21,7.39,9.43,2.65,8.61);
 box('brass',9.4,.4,7.1,10.22,2.5,8.9);
 box('iron',9.04,0,7.12,10.22,.65,8.88);

 // Stage rides on the rear post. Its top is the seating plane, y = 2.
 begin('precision_assembler_jig');
 box('iron',5,0,7.1,11,1.25,13.75);
 box('copper',4.35,.58,6.6,11.65,1.64,12.65,{north:'brass.scale'});
 box('black',4.6,1.64,6.88,11.4,2,12.4,{up:'teal.crosshair'});
 box('brass',6.55,.25,12.45,9.45,2,15);
 for(let x of [4.1,10.9])box('brass',x,.33,6.5,x+1,2.34,8.15);
}
begin('fuel_engine');
box('black',1,0,1,15,2,15,{north:'iron.bolts',west:'iron.beam',east:'iron.beam'});
box('copper',2,2,2,14,3.3,14);
box('sky.glass',2.6,3.4,2.6,13.4,11.05,13.4);
for(let x of [1.8,12.7])for(let z0 of [1.8,12.7]){
 box('brass.flute',x,3.3,z0,x+1.5,9,z0+1.5);
 box('iron',x-.25,9,z0-.25,x+1.75,11.1,z0+1.75);
}
box('teal',1,11,1,15,13,15,{up:'teal.bolts',north:'teal.bolts'});
box('black',3,13,3,13,13.5,13,{up:'iron.vent'});
box('copper',5,4,1,11,11,3.35);
box('brass',5,5,.25,11,11,1,{north:'brass.port'});
box('iron',4,4,12.8,12,12,13.5,{south:'iron.hub'});
begin('fuel_engine_flywheel');
rims('z',[8,8,8],5.3,1.3,.3,1.85,'copper');
box('brass',3.3,7,.55,12.7,9,1.6);
box('brass',7,3.3,.6,9,12.7,1.5);
box('iron',6,6,.1,10,10,2.5,{north:'brass.port'});
for(let [s,m] of Object.entries({green:'jade',off:'black',blue:'blue',amber:'fire'})){
 begin('status_bezel_'+s);
 box('brass',5.5,0,5.5,10.5,1,10.5);
 box(m,6,1,6,10,1.85,10,{up:m+'.lamp'});
}
for(let [state,m] of Object.entries({seething:'blue',passive:'dim',kindled:'fire',none:'black'})){
 begin('fuel_burner_'+state);
 box('black',1,0,1,15,2,15,{north:'iron.beam',south:'iron.beam'});
 box('iron',2,2,2,14,11,14,{east:'iron.vent',west:'iron.vent'});
 for(let zz of [1.2,14]){
   box('black',3,3,zz,13,10,zz+.8,{north:m+'.grate',south:m+'.grate'});
   for(let x of [1,13])box('copper',x,2.04,zz-.1,x+2,10.8,zz+.9);
 }
 flank(0,'teal',6);flank(1,'copper',6);
 box('enamel',.7,10.8,.7,15.3,12.8,15.3,{north:'teal.bolts',south:'teal.bolts'});
 box('brass',1,12.8,1,15,14,15,{up:m+'.grate'});
 for(let x of [1,13])for(let zz of [1,13])box('iron',x,14,zz,x+2,16,zz+2);
}
begin('reaction_vat_floor');
box('black',0,0,0,16,2,16,{up:'iron.grate'});
begin('reaction_vat_wall_north');
box('enamel',0,2,0,16,14,2,{north:'teal.vat',south:'enamel.bolts'});
box('copper',0,14,0,16,16,2,{up:'brass.beam'});
begin('reaction_vat_item');
box('black',0,0,0,16,2,16,{up:'iron.grate'});
for(let p of [0,14]){
 box('enamel',0,2,p,16,14,p+2,{north:'teal.vat',south:'teal.vat'});
 box('copper',0,14,p,16,16,p+2,{up:'brass.beam'});
 box('enamel',p,2,2,p+2,14,14,{east:'teal.vat',west:'teal.vat'});
 box('copper',p,14,2,p+2,16,14,{up:'brass.beam'});
}
// Hand-painted details inside UV islands. Every face gets an explicit rectangle.
function pixel({w,h,key},x,y){
 const [metal,pattern]=key.split('.'),p=colors[metal],q=colors.iron;
 const L=Math.min(x,w-1-x),T=Math.min(y,h-1-y),D=Math.min(L,T);
 const a=x===0,b=y===0,c=x===w-1,d=y===h-1;
 const r=(x*67+y*41+(x>>1)*89+(y>>1)*27+13*w+31*h)%103;
 const tint=r<9?1:r>94?-1:0;
 const shine=metal==='brass'||metal==='copper'||metal==='steel';
 let v=(a||b)?(b?5:4):(c||d)?(d?1:2):3+tint;
 if(Math.min(w,h)<=2)v=h>=w?(a?4:2):(b?4:2);
 if(w===1&&h===1)v=4;
 if(shine&&w>=5&&h>=4&&D>0&&x===2)v=4;
 if(h>4&&w>4&&L===0&&T===0)v=1;
 if(pattern==='ruler')return b?(x%3===0?q[0]:p[5]):(x%3===0?p[1]:x%3===1?p[4]:p[3]);
 if(pattern==='index')return (x===1&&y===1)?colors.jade[6]:p[y===0?5:3];
 if(pattern==='thread')return p[(x+2*y)%3===0?1:x%3===1?5:3];
 if(pattern==='crosshair')return (x===3||y===2)?colors.brass[5]:p[D===0?1:2];
 if(pattern==='glass')return (x===1&&y===1||x===2&&y===1||x===1&&y===2||x===w-2&&y===h-2)?p[6]:-1;
 if(pattern==='flute')v=w>3?[1,5,3,2,4,1][x%6]:[3,5,2][x%3];
 if(pattern==='hazard')return ((x+y)%4<2?q[b?2:1]:colors.brass[b?5:3]);
 if(pattern==='scale')return x%3===0?(b?q[0]:p[2]):p[b?5:3];
 if(pattern==='single'||pattern==='pair')return (x===2&&pattern==='single'||(x===1||x===3)&&pattern==='pair')?p[5]:q[1];
 if(pattern==='tube')return p[L===0?(a?4:1):y===1?6:y===2?3:4];
 if(pattern==='lamp')return p[D===0?(a||b?3:1):(x===1&&y===1?6:4)];
 if(pattern==='bolts'||pattern==='beam'||pattern==='vat'){
   if(pattern==='beam' && w===16 && h===2 && L<2)return colors.brass[3];
   if(w>3&&h>3&&L===1&&T===1)return q[1];
   if(w>4&&h>4&&L===1&&T===2)return p[5];
   if(w>4&&h>4&&D>=2&&y===h-2)return p[2];
   if(pattern==='beam'&&(x===1||x===w-2))return q[b?5:1];
   if(pattern==='vat'){
     if(L===2||L===3)return colors.copper[L===2?2:4];
     if(D>3&&T===4)return q[1];
     if(D>3&&T>4)return colors.steel[y%2?3:5];
   }
 }
 if(pattern==='arrows'&&x>=1&&x<w-1)return y===(x===2||x===3?2:1)?colors.white[5]:p[1];
 if(pattern==='vent'&&D>0) return (w>5&&h>5&&D===1)?p[1]:((y%2)?q[0]:p[4+tint]);
 if(pattern==='spool')return (x%2===0?q[4]:q[2]);
 if(pattern==='grate'){
   if(D===0)return q[b?4:1];
   if(x%3===0||y%4===0)return q[y%4===0?1:2];
   return p[Math.max(1,Math.min(6,Math.floor(1.7+4*y/h)+tint))];
 }
 if(pattern==='port'||pattern==='hub'){
   if(L===0&&T===0)return q[2];
   if(!D)return p[b||a?5:2];
   if(D===1&&w>5)return colors.brass[b||x===1||y===1?4:2];
   return q[D>1&&pattern==='hub'?3:0];
 }
 if(pattern==='dial'){
   const lines=w===6?['.gggg.','gwwwwg','gwwrwg','gwrrwg','gkkkkg','.gggg.']:['.ggg.','gwwrg','gwrwg','gwkwg','.ggg.'];
   return ({'.':q[1],g:colors.brass[y<2?5:3],w:p[5],r:colors.red[3],k:q[0]})[lines[y][x]];
 }
 return p[v]
}
function png(w,h,arr){
 const n=i=>{const b=Buffer.alloc(4);b.writeUInt32BE(i>>>0);return b};
 const chunk=(s,data)=>{const a=Buffer.concat([Buffer.from(s),data]);return Buffer.concat([n(data.length),a,n(z.crc32(a))])};
 const scan=Buffer.alloc((4*w+1)*h);
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){
   let c=arr[y*w+x];if(c===undefined)throw Error('Missing pixel');
   scan.writeUInt32BE(c<0?0:((c*256+255)>>>0),y*(4*w+1)+1+x*4)
 }
 return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([n(w),n(h),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(scan)),chunk('IEND',Buffer.alloc(0))])
}
const atlas=[];
function place(tile,first){
 const {w,h}=tile;
 for(let a=first;;a++){
   if(!atlas[a])atlas[a]={pix:new Array(256).fill(-2),id:'mill_'+String(a).padStart(2,'0')};
   const {pix,id}=atlas[a];
   for(let y=0;y<=16-h;y++)trial:for(let x=0;x<=16-w;x++){
     for(let v=0;v<h;v++)for(let u=0;u<w;u++)if(pix[(y+v)*16+x+u]!==-2)continue trial;
     for(let v=0;v<h;v++)for(let u=0;u<w;u++)pix[(y+v)*16+x+u]=pixel(tile,u,v);
     tile.atlas=id;tile.uv=[x,y,x+w,y+h];return
   }
 }
}
function packNewTiles(){
 const first=atlas.length;
 Object.values(tiles).filter(t=>!t.atlas).sort((a,b)=>b.w*b.h-a.w*a.h).forEach(t=>place(t,first));
}
packNewTiles();
assembler();
require('./cylinder.cjs')({begin,box,rims,stud,gauge,rot});
packNewTiles();
require('./pacer.cjs')({begin,box,rawBox,ensureTile,rims,stud,gauge,rot,bearings,flank});
packNewTiles();
const textures='src/main/resources/assets/modernindustry/textures/block/foundry/';
fs.mkdirSync(textures,{recursive:true});
for(let a of atlas)fs.writeFileSync(textures+a.id+'.png',png(16,16,a.pix.map(v=>v===-2?0x2d3138:v)));
console.log(Object.keys(boards).length,'models',atlas.length,'textures',Object.keys(tiles).length,'UV islands');

// One shared atlas region per distinct material, pattern and face size.
const f=n=>Number(n.toFixed(5))+'f';
const format=nums=>nums.map(f).join(', ');
const tileId=k=>k.toUpperCase().replaceAll('.','_');
const method=id=>id.replace(/_([a-z])/g,(_,c)=>c.toUpperCase());
const code=[`package com.zet.modernindustry.datagen;

// Generated by tools/foundry.cjs. Edit geometry and material definitions there.
import com.zet.modernindustry.ModernIndustry;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;

final class FoundryModels {
    private FoundryModels() {}

    private record Tile(String sheet, int u, int v, int width, int height) {}
    private record Rotation(Direction.Axis axis, float angle, float x, float y, float z) {}

    private static void box(ModelBuilder<?> model, float x, float y, float z, float x2, float y2, float z2,
            Rotation tilt, Tile north, Tile south, Tile west, Tile east, Tile up, Tile down) {
        var part = model.element().from(x, y, z).to(x2, y2, z2);
        if (tilt != null)
            part.rotation().axis(tilt.axis).angle(tilt.angle).origin(tilt.x, tilt.y, tilt.z).end();
        for (Direction side : Direction.values()) {
            Tile tile = switch (side) {
                case NORTH -> north;
                case SOUTH -> south;
                case WEST -> west;
                case EAST -> east;
                case UP -> up;
                case DOWN -> down;
            };
            model.texture(tile.sheet, ModernIndustry.asResource("block/foundry/" + tile.sheet));
            part.face(side).texture("#" + tile.sheet)
                    .uvs(tile.u, tile.v, tile.u + tile.width, tile.v + tile.height).end();
        }
        part.end();
    }

    static void build(String name, ModelBuilder<?> model) {
        switch (name) {`];
for(const id of Object.keys(boards))
    code.push('            case "'+id+'" -> '+method(id)+'(model);');
code.push('            default -> throw new IllegalArgumentException("Unknown Foundry model " + name);','        }','    }','');
for (const [k,t] of Object.entries(tiles))
    code.push('    private static final Tile '+tileId(k)+' = new Tile("'+t.atlas+'", '+[t.uv[0],t.uv[1],t.w,t.h].join(', ')+');');
for(const [id,els] of Object.entries(boards)){
    code.push('','    private static void '+method(id)+'(ModelBuilder<?> b) {');
    for (const el of els){
        const r=el.rotation;
        const tilt=r?'new Rotation(Direction.Axis.'+r.axis.toUpperCase()+', '+f(r.angle)+', '+format(r.origin)+')':'null';
        code.push('        box(b, '+format([...el.from,...el.to])+', '+tilt+',');
        code.push('                '+dirs.map(d=>tileId(el.faces[d])).join(', ')+');');
    }
    code.push('    }');
}
code.push('}','');
fs.writeFileSync('src/main/java/com/zet/modernindustry/datagen/FoundryModels.java',code.join('\n'));
