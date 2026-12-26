// Which boxes of each model move, and how. The files have no moving groups except the M134 barrels, the net gun head, the
// SG 552 bolt and magazine, and the taser cartridge, so the boxes are named here by group and number: the number is the
// place of the box in its group in the .bbmodel, counted from 0. Points are in model units (16 to a block), X across,
// Y up, -Z to the muzzle. The model files are not changed. This is a code study for the mockup, not an animation clip.
//
//  what    the real part that the boxes stand for
//  from    group in the file, boxes: numbers in that group. groups: whole groups instead
//  pivot   the point a turning piece turns about
//  add     a plain box that is not in the file: [from, to, colour]. Only where the model has nothing that could move
//  eject   where cases leave. load: where a round goes in. bolt: how far the bolt runs back
const STEEL=0x5a5f66, BRASS=0xd6a94a, DARK=0x17191c;
const RIG={
dan:{action:'breech',load:[8,9.6,5.6],pieces:{
  barrel:{what:'the fitted barrel: runs forward and tips',groups:['Single Short Barrel','Single Long Barrel','Double Barrel'],pivot:[8,9,6.6]},
  bolt:{what:'pressure knob on the left side',from:'Base',boxes:[26,27]},
  trigger:{what:'trigger',from:'Base',boxes:[14,15,16],pivot:[8,7.6,12.7]}}},
lind:{action:'bolt',load:[8,10.6,8],bolt:4.6,turnBolt:62,pieces:{                         // this file lies along X: X is the barrel there
  bolt:{what:'bolt handle on the right and the bolt end behind the receiver',from:'lindstradt',boxes:[24,25,26,31,32],pivot:[3.3,9.8,8]},
  trigger:{what:'trigger',from:'lindstradt',boxes:[19],pivot:[3.4,7.6,8]}}},
net:{action:'net',load:[-1,9.8,-9],pieces:{
  armA:{what:'launcher arm, group bone: upper left',groups:['bone'],pivot:[-1.99,10.81,-3.81]},armB:{what:'launcher arm, group bone3: lower left',groups:['bone3'],pivot:[-2.03,8.77,-3.92]},
  armC:{what:'launcher arm, group bone2: upper right',groups:['bone2'],pivot:[-.01,10.81,-3.81]},armD:{what:'launcher arm, group bone4: lower right',groups:['bone4'],pivot:[-.01,8.85,-3.81]},
  pack:{what:'the packed net, top and bottom sheet',from:'loose boxes',boxes:[23,24],hides:1},packB:{what:'net side on bone3',from:'bone3',boxes:[1],hides:1},packD:{what:'net side on bone4',from:'bone4',boxes:[1],hides:1},
  trigger:{what:'trigger',from:'loose boxes',boxes:[4,5,6],pivot:[-1,7.9,2.7]}}},
taser:{action:'cartridge',load:[8,8.55,-3.4],pieces:{
  mag:{what:'the taser round in the muzzle: Cartridge and the two Needle groups. It flies away with the shot',groups:['Cartridge','Needle'],hides:1},
  trigger:{what:'trigger',from:'ACU Taser Rifle',boxes:[16,17,18],pivot:[8,8.8,8.5]}}},
rod:{action:'jab',pieces:{
  prongs:{what:'the copper prongs and their block: pushed in on contact',from:'loose boxes',boxes:[15,16,17,18,19]},
  trigger:{what:'switch under the grip',from:'loose boxes',boxes:[2]}}},
flare:{action:'break',load:[8,10.87,7.2],hinge:46,pieces:{
  barrel:{what:'the barrel: tips down in front',from:'loose boxes',boxes:[4],pivot:[8,9.7,3.5]},
  hammer:{what:'hammer',from:'loose boxes',boxes:[21,22,23,24],pivot:[8,10.4,8.7]},
  trigger:{what:'trigger',from:'loose boxes',boxes:[7,8,9],pivot:[8,7.5,7.9]}}},
spas:{action:'pump',eject:[8.7,10.2,8],load:[8,8.7,8.2],travel:2.9,bolt:2.4,pieces:{
  pump:{what:'the pump forend',from:'SPAS12',boxes:[11,12,13,14,15,16,17]},
  bolt:{what:'bolt handle (semi mode)',add:[[6.62,9.95,7.2],[7.42,10.25,7.7],STEEL]},
  stock:{what:'the folding stock: swings out as the gun comes up',groups:['Foldable'],pivot:[8,10.6,15.4]},
  trigger:{what:'trigger',from:'SPAS12',boxes:[22,23,24,25],pivot:[8,8.9,12.9]}}},
uts:{action:'pump',eject:[8.8,8.6,9],load:[7.1,9.8,10.6],travel:2.6,pieces:{
  pump:{what:'the pump forend',from:'uts15',boxes:[20,21,22]},
  selector:{what:'tube selector lever',add:[[7.7,10,14.4],[8.3,10.4,15.9],STEEL],pivot:[8,10.1,15.7]},
  gate:{what:'loading gate of the left tube',add:[[7.05,9.35,9],[7.22,9.95,12.4],STEEL],pivot:[7.1,9.95,10.6]},
  trigger:{what:'trigger',from:'uts15',boxes:[11,12,13],pivot:[8,6.7,12]}}},
m16:{action:'mag',eject:[8.7,8.6,9],bolt:2.1,charge:'handle',latch:[7.3,7.6,9.6],pieces:{
  mag:{what:'magazine',from:'m16a2',boxes:[17,18]},
  handle:{what:'charging handle: pulled on an empty reload, jumps a little with each shot',from:'m16a2',boxes:[46,47,54]},
  bolt:{what:'bolt behind the ejection port',add:[[8.52,8.05,8.2],[8.72,8.65,9.8],STEEL]},
  tube:{what:'the 40 mm launcher barrel: runs forward to load',from:'grenadelauncher',boxes:[2,3,4,5,6,7,8,9]},
  trigger:{what:'trigger',from:'m16a2',boxes:[2,3,4],pivot:[8,6.8,11]}}},
sg:{action:'mag',eject:[8.7,10.4,7],pulse:[7.9,7.95,-3.8],bolt:4.4,charge:'bolt',pieces:{
  mag:{what:'magazine, groups mag or extendedMag',groups:['mag','extendedMag']},
  bolt:{what:'cocking handle, group bolt: runs with every shot as on the real gun',groups:['bolt']},
  trigger:{what:'trigger',from:'base',boxes:[6,7],pivot:[8,8,9.3]}}},
marlin:{action:'lever',eject:[8.4,9.2,10.4],load:[8.5,8.1,10.3],swing:58,pieces:{
  lever:{what:'lever and trigger guard',from:'1895',boxes:[17,18,19,20,21,22,23,24,25,26,27,28],pivot:[8,7.5,10.7]},
  hammer:{what:'hammer spur',from:'1895',boxes:[13],pivot:[8,8.6,12.4]},
  bolt:{what:'bolt: slides out of the receiver',add:[[7.72,8.72,9.2],[8.28,9.19,11.9],0x9aa0a8]},
  trigger:{what:'trigger',from:'1895',boxes:[30,31,32],pivot:[8,7.4,12.2]}}},
boar:{action:'bolt',eject:[8.8,10.4,13],load:[8,10.6,13.6],bolt:5.2,turnBolt:58,pieces:{
  bolt:{what:'bolt body at the rear',from:'grizzly',boxes:[28],pivot:[8,9.5,17]},
  handle:{what:'bolt handle: turns and slides with the bolt',add:[[8.5,9.7,15.9],[10.3,10.1,16.5],0x9aa0a8],pivot:[8,9.5,17]},
  knob:{what:'knob of the handle',add:[[10.2,9.45,15.7],[10.95,10.35,16.7],DARK],pivot:[8,9.5,17]},
  legs:{what:'bipod legs: fold up while you carry it',from:'grizzly',boxes:[19,25,29,30],pivot:[8,8.7,4.9]},
  trigger:{what:'trigger',from:'grizzly',boxes:[20,21],pivot:[8,7.7,10.8]}}},
paratus:{action:'mag',eject:[8.8,8.9,9.5],bolt:3,charge:'bolt',pieces:{
  mag:{what:'magazine',from:'drd',boxes:[9,10]},
  bolt:{what:'cocking handle in the slot on the left side',add:[[6.5,8.66,8.3],[7.42,9.02,8.8],STEEL]},
  legs:{what:'bipod legs, group bipods: fold down when set',from:'bipods',boxes:[2,3,4,5,6,7],pivot:[8,7.1,-.31]},
  trigger:{what:'trigger',from:'drd',boxes:[16,17,18],pivot:[8,7,11.6]}}},
m134:{action:'belt',eject:[9.6,6.6,13.4],load:[7.6,12,14],pieces:{
  lid:{what:'feeder cover behind the barrels',from:'body',boxes:[17],pivot:[8,12.4,15.7]},
  trigger:{what:'thumb switch bar',from:'body',boxes:[18,19]}}},
at4:{action:'tube',pieces:{
front:{what:'front sight blades: stand up on the shoulder',from:'ironSights',boxes:[7,8,9],pivot:[5.5,12.08,-5.4]},
  rear:{what:'rear sight leaf',from:'ironSights',boxes:[6],pivot:[5.5,12.08,4.56]}}},
};
// Things that a hand holds or that fall. Plain boxes in model units: [w,h,l,colour,x,y,z]
const ITEMS={
  dart:[[.5,.5,2.6,0xd8dde2,0,0,0],[.85,.85,1,0xe04a7a,0,0,1.5],[.14,.14,1.2,0xeef2f5,0,0,-1.7]],
  shell:[[.95,.95,1.9,0xc2362c,0,0,-.35],[1,1,.6,BRASS,0,0,.85]],
  round:[[.5,.5,1.6,BRASS,0,0,.3],[.4,.4,.9,0xb87333,0,0,-.85]],
  big:[[.62,.62,2.5,BRASS,0,0,.6],[.44,.44,1.3,0xb87333,0,0,-1.25]],
  flare:[[1.5,1.5,2.4,0xc9352b,0,0,-.4],[1.6,1.6,.7,BRASS,0,0,1.1]],
  grenade:[[1.4,1.4,1.7,0x5b6b3a,0,0,-.9],[1.45,1.45,1.2,0xc9a94a,0,0,.6]],
  net:[[2.2,2.2,3.2,0xcfc7a4,0,0,0],[2.5,.35,3.3,0x5c5646,0,.6,0],[2.5,.35,3.3,0x5c5646,0,-.6,0]],
  cartridge:[[1.5,3,1.1,0x1d1f22,0,0,0],[.3,.3,1.6,0x2a6fd0,0,1,-1.2],[.3,.3,1.6,0x2a6fd0,0,-1,-1.2]],
  belt:Array.from({length:9},(_,i)=>[.4,.42,2.1,i%2?BRASS:0xc2963d,-i*.62,-.012*i*i*3,0]),
};
const boxShapes={}, boxOf=(w,h,l)=>boxShapes[[w,h,l]]??=cubeShape(w,h,l).translate(0,-h/2,0);
const itemMats={}, plainMat=c=>itemMats[c]??=lit({color:c,vertexColors:true});
function itemMesh(kind){ const g=new T.Group(); for(const [w,h,l,c,x,y,z] of ITEMS[kind]){ const m=new T.Mesh(boxOf(w/16,h/16,l/16),plainMat(c)); m.position.set(x/16,y/16,z/16); g.add(m); } return g; }
function rigPivots(id){ const out={}; for(const p of Object.values(RIG[id]?.pieces||{})) if(p.groups&&p.pivot) for(const n of p.groups) out[n]=V(...p.pivot); return out; }
const takenBoxes=(id,group)=>{ const out=new Set(); for(const p of Object.values(RIG[id]?.pieces||{})) if(p.from===group) p.boxes.forEach(i=>out.add(i)); return out; };
// Split the named boxes off the built model, so that they can move on their own
function rigModel(root,src,def,body){
  root.pieces={}; root.held={}; const rig=RIG[def.id]; if(!rig) return;
  for(const [name,p] of Object.entries(rig.pieces)){
    const nodes=[], pivot=V(...(p.pivot||[0,0,0]));
    if(p.groups){ for(const n of p.groups) if(root.parts[n]) nodes.push(root.parts[n]); }
    else if(p.add){ const [a,b,c]=p.add, m=new T.Mesh(boxOf((b[0]-a[0])/16,(b[1]-a[1])/16,(b[2]-a[2])/16),plainMat(c)), n=new T.Group(); m.position.set((a[0]+b[0])/2,(a[1]+b[1])/2,(a[2]+b[2])/2).sub(pivot).multiplyScalar(1/16); n.add(m); n.position.copy(pivot).multiplyScalar(1/16); body.add(n); nodes.push(n); }
    else if(root.parts[p.from]){
      const own=src.parts.find(q=>q[0]===p.from)[2], cubes=p.boxes.map(i=>own[i]), n=new T.Group(), host=root.parts[p.from], off=host.position.clone().multiplyScalar(16);
      for(const which of new Set(cubes.flatMap(c=>c[2].filter(Boolean).map(f=>f[0])))) n.add(new T.Mesh(shape(cubes,which,1/16,pivot),material(src.tex[which])));
      n.position.copy(pivot).sub(off).multiplyScalar(1/16); host.add(n); nodes.push(n); }
    root.pieces[name]={nodes,home:nodes.map(n=>n.position.clone()),def:p};
  }
}
// Move a piece: units of the model, degrees. Back is +Z for every gun, also for a file that lies along X.
function movePiece(root,name,to,turned){
  const p=root.pieces?.[name]; if(!p) return; const [x=0,y=0,z=0,rx=0,ry=0,rz=0]=to||[];
  p.nodes.forEach((n,i)=>{ const h=p.home[i]; if(turned){ n.position.set(h.x-z/16,h.y+y/16,h.z+x/16); n.rotation.set(-rz*rad,ry*rad,rx*rad); } else{ n.position.set(h.x+x/16,h.y+y/16,h.z+z/16); n.rotation.set(rx*rad,ry*rad,rz*rad); } });
}
