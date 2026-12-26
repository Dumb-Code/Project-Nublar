// The flat test range: ground, blocks, fence, dummies, animals, the Jeep. 1 unit = 1 block = 1 m.
const world=new T.Scene();
const STATIONS={
  dummies:{name:'Player dummies',at:[0,0],yaw:0,text:'Five armour tiers, 7.5 blocks away'},
  dinos:{name:'Dinosaurs',at:[80,0],yaw:0,text:'One of each species'},
  blocks:{name:'Blocks and fence',at:[-40,0],yaw:0,text:'Glass, planks, wool, stone, obsidian, electric fence'},
  mount:{name:'M134 post and shield',at:[-80,0],yaw:0,text:'Two dummies that fire back'},
  lane:{name:'Long lane: AT4, 40 mm',at:[-130,0],yaw:0,text:'Boards each 25 blocks, walls, a crowd'},
  jeep:{name:'Jeep',at:[80,6],yaw:0,text:'Shoot from a seat, past the animals'},
};
const cubeShape=(w,h,d,rep=1)=>shape([[[-w/2,0,-d/2],[w/2,h,d/2],[[0,0,0,d*rep,h*rep,0],[0,0,0,d*rep,h*rep,0],[0,0,0,w*rep,d*rep,0],[0,0,0,w*rep,d*rep,0],[0,0,0,w*rep,h*rep,0],[0,0,0,w*rep,h*rep,0]],[]]],0,1);
function slab(key,x,z,w,d,y=0,tint){
  const m=new T.Mesh(cubeShape(w,1,d),lit({map:tex[key],vertexColors:true,color:tint||0xffffff}));
  m.position.set(x,y-1,z); world.add(m); return m;
}
function sign(text,x,y,z,w=2.6,opts){
  const m=new T.Mesh(new T.PlaneGeometry(w,w*96/512),new T.MeshBasicMaterial({map:label(text,opts),transparent:true,fog:false,side:T.DoubleSide}));
  m.position.set(x,y,z); world.add(m); return m;
}
// ---- blocks
const blocks=new Map(), kinds={}, key3=(x,y,z)=>x+','+y+','+z;
let blockStart=[], cracks;
function setBlock(x,y,z,type){ blocks.set(key3(x,y,z),{x,y,z,type,hurt:0,last:-1e9}); }
function drawBlocks(){
  for(const [type,mesh] of Object.entries(kinds)){
    let n=0; for(const b of blocks.values()) if(b.type===type) mesh.setMatrixAt(n++,new T.Matrix4().makeTranslation(b.x+.5,b.y,b.z+.5));
    mesh.count=n; mesh.instanceMatrix.needsUpdate=true; mesh.computeBoundingSphere();
  }
  cracks.clear();
  for(const b of blocks.values()) if(b.hurt>0){
    const stage=Math.min(9,Math.floor(b.hurt/BLOCKS[b.type].need*10));
    const m=new T.Mesh(cracks.shape,cracks.mats[stage]); m.position.set(b.x+.5,b.y-.003,b.z+.5); cracks.add(m);
  }
}
// ---- the electric fence: the mod's real low-security post, wires at the height of its rings
const wires=[];
function fence(x0,z,spans,step=6){
  for(let i=0;i<=spans;i++){ const p=build(BAKED.mods.low_security_electric_fence_post); p.position.set(x0+i*step,0,z); world.add(p); }
  for(let i=0;i<spans*step;i++) for(let y=0;y<3;y++){
    const g=new T.Group(); g.position.set(x0+i,0,z); world.add(g);
    wires.push({type:'wire',x:x0+i,y,z,hurt:0,last:-1e9,broken:false,g,heights:[5.5/16+y,13.5/16+y]});
  }
  wires.forEach(drawWire);
}
const wireMat=()=>drawWire.mat??=lit({color:0xd4d8dc}), wireHot=()=>drawWire.hot??=lit({color:0xffd23c});
function drawWire(w){
  w.g.clear(); const r=.0234;
  for(const h of w.heights){
    const piece=(len,x,y,tilt)=>{ const m=new T.Mesh(drawWire.shape??=new T.BoxGeometry(1,1,1),w.hurt>0&&!w.broken?wireHot():wireMat()); m.scale.set(len,r*2,r*2); m.position.set(x,y,0); m.rotation.z=tilt; w.g.add(m); };
    if(w.broken){ piece(.4,.17,h-.11,-.7); piece(.4,.83,h-.11,.7); } else piece(1,.5,h,0);   // the two bent ends of a broken wire
  }
}
// ---- things that can be hit
const dummies=[], dinos=[], foes=[];
class Dummy{
  constructor(armour,x,z,yaw=0,name){
    this.armour=armour; this.home=V(x,0,z); this.pos=V(x,0,z); this.yaw=yaw; this.name=name||ARMOURS[armour].name; this.max=20;
    this.body=steve(ARMOURS[armour].skin); this.body.rotation.y=yaw; this.body.position.copy(this.pos); world.add(this.body); this.jx=spr(); this.jz=spr(); this.down=spr(); this.at=V(); this.reset();
  }
  reset(){ this.hp=20; this.hits=0; this.first=0; this.dead=0; this.result=null; this.stun=0; this.held=0; this.immune=0; this.burn=0; this.push=V(); this.repeat=[]; this.slow=0; this.net?.removeFromParent(); this.net=null; this.rounds?.forEach(q=>q.removeFromParent()); this.rounds=[]; this.shocked=0; this.fall=null; this.off=null; this.blow=null; this.popAt=stampNow(); }
  get armourData(){ return ARMOURS[this.armour]; }
}
class Dino{
  constructor(id,x,z,yaw){
    const src=BAKED.mods[id], head=src.head; let [p,turns]=src.pivots[head];
    const q=V(...p); for(const [o,r] of turns){ q.sub(V(...o)).applyEuler(new T.Euler(r[0]*rad,r[1]*rad,r[2]*rad,'ZYX')).add(V(...o)); }
    this.s=SPECIES[id]; this.id=id; this.body=build(src,{pivots:{[head]:q}}); this.head=this.body.parts[head]; this.home=V(x,0,z); this.homeYaw=yaw;
    this.body.rotation.order='YXZ'; world.add(this.body);
    this.body.updateMatrixWorld(true); const b=new T.Box3().setFromObject(this.body); this.tall=b.max.y; this.reach=Math.max(b.max.z,-b.min.z); this.wide=Math.min(b.max.x,1.6);
    // the middle of the largest box of the trunk: what the steady hand of the test aims at
    const vol=c=>(c[1][0]-c[0][0])*(c[1][1]-c[0][1])*(c[1][2]-c[0][2]), trunk=src.parts.find(p=>p[0]==='body')[2].reduce((a,c)=>vol(c)>vol(a)?c:a);
    this.mark=V(...trunk[0]).add(V(...trunk[1])).multiplyScalar(.5); for(const [o,r] of trunk[3]) this.mark.sub(V(...o)).applyEuler(new T.Euler(r[0]*rad,r[1]*rad,r[2]*rad,'ZYX')).add(V(...o)); this.mark.multiplyScalar(1/16);
    this.max=this.s.health; this.size=sizeOf(this.s); this.need=needOf(this.s); this.danger=dangerOf(this.s); this.darts=[]; this.jx=spr(); this.jz=spr(); this.reset();
  }
  reset(){
    this.rounds?.forEach(q=>q.removeFromParent()); this.rounds=[]; this.shocked=0; this.fall=null; this.off=null; this.blow=null;
    this.darts.forEach(d=>d.removeFromParent()); this.darts=[]; this.net?.removeFromParent(); this.net=null;
    Object.assign(this,{hp:this.max,hits:0,first:0,dead:0,result:null,pos:this.home.clone(),yaw:this.homeYaw,meter:0,since:99,asleep:false,falling:0,lie:0,
      stun:0,held:0,hold:'',repeat:[],burn:0,push:V(),act:null,dartCount:0,over:0,fast:false,look:0,speed:0,hurtLast:0});
  }
  get drowsy(){ return this.meter>=this.need/2; }
  get sleepTime(){ return this.s.giant?SLEEP.giant:SLEEP.small; }
}
// ---- rays
const caster=new T.Raycaster();
function boxHit(o,d,lo,hi,max){
  let a=0,b=max;
  for(const k of ['x','y','z']){
    if(Math.abs(d[k])<1e-9){ if(o[k]<lo[k]||o[k]>hi[k]) return null; continue; }
    let t=(lo[k]-o[k])/d[k], u=(hi[k]-o[k])/d[k]; if(t>u) [t,u]=[u,t]; a=Math.max(a,t); b=Math.min(b,u); if(a>b) return null;
  }
  return a;
}
const playerBox=(p,h=1.8)=>[V(p.x-.3,p.y,p.z-.3),V(p.x+.3,p.y+h,p.z+.3)];
function castBlocks(o,d,max){
  // grid walk, one block at a time
  let best=null;
  if(d.y<0){ const t=-o.y/d.y; if(t<=max) best={t,kind:'ground'}; }
  let x=Math.floor(o.x),y=Math.floor(o.y),z=Math.floor(o.z), t=0; const st=['x','y','z'].map(k=>Math.sign(d[k])), del=['x','y','z'].map(k=>Math.abs(1/d[k]));
  const nx=(p,c,s)=>s>0?c+1-p:p-c, side=[nx(o.x,x,st[0])*del[0],nx(o.y,y,st[1])*del[1],nx(o.z,z,st[2])*del[2]].map(v=>isNaN(v)?Infinity:v), limit=best?best.t:max;
  for(let i=0;i<400&&t<=limit;i++){
    if(y>=0&&y<8){ const b=blocks.get(key3(x,y,z)); if(b){ best={t,kind:'block',obj:b}; break; } }
    const k=side[0]<side[1]?(side[0]<side[2]?0:2):(side[1]<side[2]?1:2); t=side[k]; side[k]+=del[k]; if(k===0)x+=st[0]; else if(k===1)y+=st[1]; else z+=st[2];
  }
  for(const w of wires) if(!w.broken) for(const h of w.heights){
    const a=boxHit(o,d,V(w.x,h-GUESS.wireThick.v,w.z-.05),V(w.x+1,h+GUESS.wireThick.v,w.z+.05),best?best.t:max); if(a!==null) best={t:a,kind:'wire',obj:w};
  }
  return best;
}
// Nearest thing along a ray. Vehicles are not in the list: bullets pass them (2.3).
function cast(o,d,max,{skip,grow=0}={}){
  let best=castBlocks(o,d,max);
  for(const m of [...dummies,...foes]) if(!m.dead&&m!==skip){
    const [lo,hi]=playerBox(m.pos), t=boxHit(o,d,lo.subScalar(grow),hi.addScalar(grow),best?best.t:max);
    if(t!==null) best={t,kind:'dummy',obj:m,head:o.y+d.y*t>m.pos.y+1.8-GUESS.headTop.v};
  }
  for(const a of dinos) if(!a.dead&&a!==skip){
    const c=V(a.pos.x,a.tall/2,a.pos.z), to=c.sub(o), along=to.dot(d), off=to.lengthSq()-along*along, r=Math.max(a.reach,a.tall)+1;
    if(off>r*r||along<-r) continue;
    caster.set(o,d); caster.far=best?best.t:max; const h=caster.intersectObject(a.body,true).find(q=>!q.object.userData.extra);
    if(h) best={t:h.distance,kind:'dino',obj:a,head:h.object.parent===a.head};
  }
  if(best) best.point=o.clone().addScaledVector(d,best.t);
  return best;
}
const solidBetween=(a,b)=>{ const d=b.clone().sub(a), l=d.length(); if(l<.01) return null; const h=castBlocks(a,d.divideScalar(l),l); return h&&(h.kind==='block')?h:null; };
// ---- the Jeep: the mod's own model, 1.4 times its file (VehicleSpec)
const jeep={x:80,z:7,speed:0,want:0,dir:1,spin:0};
let jeepBody, postGun;
function makeRange(){
  world.background=new T.Color(0x9cc6ef); world.fog=new T.Fog(0xb8d3ee,70,230);
  const ground=new T.Mesh(cubeShape(520,1,420),lit({map:tex.grass,vertexColors:true,color:0x91bd59})); ground.position.set(-20,-1,-60); world.add(ground);
  slab('stone',0,-3,14,16,.012); slab('stone',80,-1,12,6,.012); slab('stone',-40,-5,22,16,.012); slab('stone',-80,-3,12,18,.012); slab('stone',-130,-48,9,110,.012);
  slab('dirt',80,7,GUESS.jeepLoop.v+12,4.4,.014);
  for(const type of ['glass','planks','wool','stone','obsidian']){
    const m=kinds[type]=new T.InstancedMesh(cubeShape(1,1,1),lit({map:tex[BLOCKS[type].tex],vertexColors:true,alphaTest:.1}),260); world.add(m); m.frustumCulled=false;
  }
  cracks=new T.Group(); cracks.shape=cubeShape(1.006,1.006,1.006); cracks.mats=Array.from({length:10},(_,i)=>lit({map:tex['crack'+i],transparent:true,depthWrite:false,opacity:.75})); world.add(cracks);
  const panel=(type,x,z,w=3,h=3)=>{ for(let i=0;i<w;i++) for(let y=0;y<h;y++) blockStart.push([x+i,y,z,type]); };
  ['glass','planks','wool','stone','obsidian'].forEach((t,i)=>{ panel(t,-50+i*4,-10); sign(BLOCKS[t].name+(BLOCKS[t].need===Infinity?', never':BLOCKS[t].need?', '+BLOCKS[t].need+' damage':', any hit'),-48.5+i*4,3.5,-9.4,3); });
  fence(-46,-17,2); sign('Electric fence wire, 40 damage. Posts never break',-40,4.1,-17,5);
  panel('stone',-133,-31,7,3); panel('planks',-133,-46,7,3); fence(-133,-60,1);
  for(const d of [10,25,50,75,100]) sign(d+' blocks',-124.6,1.2,-d,2.4);
  panel('stone',6,-3,1,3);                                     // cover beside the first station, for the blocked-shot mark
  ['none','iron','diamond','netherite','prot4'].forEach((a,i)=>dummies.push(new Dummy(a,-5+i*2.5,-7.5,Math.PI)));
  [-133,-130,-127.5].forEach((x,i)=>dummies.push(new Dummy(['none','iron','prot4'][i],x,-26,Math.PI)));
  const zoo=[['velociraptor',68,-13,2.2],['dilophosaurus',74.5,-15,1.2],['gallimimus',81.5,-14,-1.9],['triceratops',91,-19,1.35],['tyrannosaurus_rex',78,-25,-1.35],['brachiosaurus',60,-40,-1.2]];
  zoo.forEach(a=>dinos.push(new Dino(...a)));
  dummies.push(new Dummy('none',72,-7,Math.PI,'Target to paint'));
  const f=GUESS.foeRifle.v; foes.push(new Dummy('none',-80,-f,Math.PI,'Front rifle dummy'),new Dummy('none',-80+f,0,Math.PI/2,'Side rifle dummy'));
  jeepBody=build(BAKED.mods.jeep_roll_bar,{pivots:Object.fromEntries(BAKED.mods.jeep_roll_bar.parts.filter(p=>p[0].startsWith('wheel')).map(p=>[p[0],V(...BAKED.mods.jeep_roll_bar.pivots[p[0]][0])]))});
  jeepBody.scale.setScalar(1.4); jeepBody.position.set(jeep.x,0,jeep.z); jeepBody.rotation.y=Math.PI/2; world.add(jeepBody);
  jeepBody.updateMatrixWorld(true); jeepBody.position.y=jeep.y=-new T.Box3().setFromObject(jeepBody).min.y;
  const solid=blockStart; for(const b of solid) setBlock(...b); drawBlocks();
}
function resetRange(){
  dummies.forEach(d=>d.reset()); foes.forEach(d=>d.reset()); dinos.forEach(d=>d.reset());
  blocks.clear(); for(const b of blockStart) setBlock(...b); drawBlocks(); wires.forEach(w=>{ w.broken=false; w.hurt=0; drawWire(w); });
}
