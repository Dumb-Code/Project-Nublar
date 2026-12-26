// What the eye sees: the gun in both views, the poses, the cameras. Code-driven motion only, no clips.
const camera=new T.PerspectiveCamera(70,1,.05,420), hands=new T.Scene(), handCam=new T.PerspectiveCamera(70,1,.01,20);
let renderer, meBody, armFp={}, digits;
let lastMotion=null;
const cam={yaw:0,pitch:0,in:0,back:4,pos:V(),block:null,first:true};
// ---- a gun as a thing: all its groups, shown or hidden by what is fitted
function makeGun(def){
  const root=new T.Group(), core=new T.Group(); root.add(core); root.def=def; root.parts={};
  if(def.standin||!def.file||!BAKED.guns[def.file]){
    const [w,h,l]=def.box, m=new T.Mesh(cubeShape(w,h,l),lit({color:0x8b9096,vertexColors:true})); m.position.set(.5,.5-h/2,.5); core.add(m);
    const tag=label(def.name+': '+STANDIN,{size:40,w:640}), plate=(x,y,z,ry,rx,width)=>{ const p=new T.Mesh(new T.PlaneGeometry(width,width*96/640),new T.MeshBasicMaterial({map:tag,fog:false})); p.position.set(x,y,z); p.rotation.set(rx,ry,0,'YXZ'); core.add(p); };
    const long=Math.min(l*.96,h*6.2); plate(.5-w/2-.002,.5,.5,-Math.PI/2,0,long); plate(.5+w/2+.002,.5,.5,Math.PI/2,0,long); plate(.5,.5+h/2+.002,.5,-Math.PI/2,-Math.PI/2,Math.min(l*.96,w*6.2));
    const H=h*16, L=l*16; def.at??={grip:[8,8-H*.3,8+L*.2],fore:[8,8-H*.3,8-L*.25],muzzle:[8,8,8-L/2],sight:[8,8+H/2+.5]}; root.standin=true; return root;
  }
  const src=BAKED.guns[def.file], pivots=rigPivots(def.id);
  if(def.id==='m134') pivots.barrels=V(8,8.07,-3);
  const body=build(src,{pivots,taken:name=>takenBoxes(def.id,name)}); if(def.turn){ core.position.set(.5,0,.5); core.rotation.y=Math.PI/2; body.position.set(-.5,0,-.5); }
  core.add(body); root.parts=body.parts;
  for(const [n,z] of Object.entries(def.shift||{})) if(root.parts[n]) root.parts[n].position.z+=z/16;      // drawn apart in the file, put on the gun here
  if(def.id==='m134') for(const m of [...root.parts.barrels.children]){ const h=new T.Mesh(m.geometry,makeGun.hot??=new T.MeshBasicMaterial({color:0xff3c08,transparent:true,opacity:0,depthWrite:false,fog:false,blending:T.AdditiveBlending})); h.userData.extra=1; m.parent.add(h); }
  rigModel(root,src,def,body); return root;
}
// Built-in and fitted groups on, all other part groups off. Everything that is not a part stays.
function dress(model,g,{down=false,fired=false}={}){
  if(model.standin) return; const def=g.def;
  model.def=def; const on=new Set(g.parts.flatMap(p=>p.groups)), all=new Set(def.parts.flatMap(p=>p.groups));
  for(const [n,p] of Object.entries(model.parts)){ p.userData.fitted=!all.has(n)||on.has(n); p.visible=p.userData.fitted&&!p.userData.off; }
  const P=model.parts;
  if(def.id==='m134'){ P.mountedRod.visible=on.has('mountedRod')&&down; P.handGrip.visible=!P.mountedRod.visible; P.barrels.rotation.z=(g.turnAngle||0); }   // 4: rod while it stands, grip while carried
  if(def.id==='at4') P.rocket.visible=false;                                        // it sits inside the tube
  if(def.id==='paratus') P.drd.traverse(m=>{ if(m.isMesh){ if(m.material===mats['drdtacticalparatus:0']||m.material===mats['drdtacticalparatus:2']) m.material=material('drdtacticalparatus:'+(g.paint==='black'?2:0)); } });
}
const models={}, modelOf=def=>models[def.id]??=makeGun(def);
const muzzleOf=g=>{ const a=g.def.at||{muzzle:[8,8,0]}, m=[...a.muzzle]; for(const p of g.parts) if(g.def.muzzles?.[p.id]!==undefined) m[2]=g.def.muzzles[p.id]; return m; };
const sightOf=g=>{ const s=g.parts.find(p=>p.slot==='Sight'); return [g.def.at.sight[0],s&&g.def.sights?.[s.id]||g.def.at.sight[1]]; };
const pt=(m,s)=>V(m[0]/16*s,m[1]/16*s,m[2]/16*s);
// ---- first person
const FP=.62;
function makeView(canvas){
  renderer=new T.WebGLRenderer({canvas,antialias:true,preserveDrawingBuffer:true}); renderer.autoClear=false;
  meBody=steve(); world.add(meBody); meBody.hold=new T.Group(); meBody.add(meBody.hold);
  const s=steve(); for(const [k,n] of [['r','armR'],['l','armL']]){ const a=s.limbs[n]; a.position.set(0,0,0); const g=new T.Group(); a.children.forEach(m=>m.position.x=(k==='r'?-1:1)); g.add(a); a.scale.setScalar(1/16); hands.add(g); armFp[k]=g; g.frustumCulled=false; }
  const c=document.createElement('canvas'); c.width=192; c.height=96; digits=new T.Mesh(new T.PlaneGeometry(1,.5),new T.MeshBasicMaterial({map:new T.CanvasTexture(c),fog:false})); digits.canvas=c; digits.material.map.anisotropy=8; digits.material.map.colorSpace=T.SRGBColorSpace; digits.last='';
  for(const f of foes){ const m=makeGun(gunOf('sg')); holdGun(f.body,m,gunOf('sg')); f.gunModel=m; }
  poseAll(1); warmUp();
}
function reachArm(arm,from,to,thick=.5){ const v=to.clone().sub(from); arm.position.copy(from); arm.scale.set(thick,v.length()/.625,thick); arm.quaternion.setFromUnitVectors(V(0,-1,0),v.normalize()); }
const onlyThis=(m,also)=>{ for(const o of Object.values(models)) if(o!==m&&o!==also&&o.parent) o.removeFromParent(); };
const ease=t=>t*t*(3-2*t), modelScale=m=>m.scale.x||1;
// Everything is built, uploaded and compiled once before the first shot, so that no shot has to wait for it
function warmUp(){
  const seenAll=[], show3=o=>{ o.traverse(q=>{ if(q.frustumCulled!==false){ q.frustumCulled=false; seenAll.push(q); } }); }; hands.add(handCam); camera.position.set(0,1.6,0); camera.updateMatrixWorld(true);
  for(const d of GUNS){ const m=modelOf(d); m.scale.setScalar(.6); m.position.set(0,0,-2); hands.add(m); for(const k of Object.keys(ITEMS)){ const i=itemMesh(k); i.position.set(0,0,-2); m.add(i); (m.warm??=[]).push(i); } } show3(hands);
  const made=Object.keys(MAKE).flatMap(k=>Array.from({length:k==='bit'||k==='puff'||k==='line'?24:4},()=>{ const o=take(k,9,null); o.position.set(0,1.6,-3); if(o.material&&!o.material.map&&o.isSprite) o.material.map=tex.smoke; return o; })); for(const k of ['taser','rocket','dart','he','flare','net']){ const f=flyShape(k); f.position.set(0,1.6,-4); world.add(f); made.push(f); f.userData.drop=1; } show3(world);
  renderer.setSize(64,64,false); renderer.render(world,camera); renderer.render(hands,handCam); for(const m of made) if(m.userData.drop) m.removeFromParent(); clearFx(); for(const q of seenAll) q.frustumCulled=true; for(const d of GUNS){ const m=modelOf(d); m.warm.forEach(i=>i.removeFromParent()); m.removeFromParent(); icon(d,guns[d.id],[96,96]); icon(d,guns[d.id],[156,84]); icon(d,guns[d.id],[112,48]); }
  for(const o of Object.values(kinds)) o.frustumCulled=false; for(const a of Object.values(armFp)) a.traverse(q=>q.frustumCulled=false);
}
// Where the gun hangs at the hip: [x,y,z] of the grip from the eye. A big gun sits lower, closer and turned in a little.
const HIP={dan:[.23,-.225,-.48],lind:[.24,-.25,-.42],net:[.25,-.235,-.44],taser:[.24,-.23,-.47],rod:[.3,-.3,-.45],flare:[.2,-.2,-.5],spas:[.235,-.225,-.42],uts:[.225,-.25,-.4],m16:[.24,-.235,-.47],sg:[.235,-.225,-.46],marlin:[.235,-.24,-.45],boar:[.255,-.3,-.36],paratus:[.245,-.25,-.44],m134:[.21,-.25,-.5],at4:[.34,-.17,-.62]};
const HAND={r:[V(.40,-.58,-.02),V(.86,-.085,-.36)],l:[V(-.27,-.6,-.1),V(-.95,-.15,-.5)]};    // elbows: holding, and working on the gun at eye height
const strength={x:0,y:0,z:0};
function drawFirst(t,dt,alpha,g,M,put=null){
  const d=g.def, f=FEEL[d.id], m=modelOf(d), at=d.at, mounted=onGun(), scopeUp=g.scope&&me.aim>.92&&put===null; onlyThis(m);
  m.visible=!scopeUp; if(m.parent!==hands) hands.add(m); if(d.id==='m134') tilt(m,0); dress(m,g,{down:!!mounted}); applyMotion(m,g,M);
  const s=mounted?1:d.id==='m134'?.66:FP, aim=aimNow(alpha), a=1-(1-aim)**2.2*(1+aim*.6), grip=pt(at.grip,s), sight=sightOf(g), W=WORK[M.act]||WORK.mag, w=M.w, free=(1-a*.86)*(mounted?0:1), calm2=prefs.still?.25:1;
  const hip=V(...HIP[d.id]), aimPos=V(grip.x-sight[0]/16*s,grip.y-sight[1]/16*s,d.pistol?-.5:at.shoulder?-.62:d.id==='taser'?-.46:-.52);
  handCam.near=mounted?.05:mix(.01,.2,a); const p=hip.lerp(aimPos,a); if(mounted) p.set(0,(at.grip[1]-18.6)/16,-.5);
  let rx=0, ry=d.pistol||mounted?0:(1-a)*2.5, rz=0; const add3=(x,y,z,a1=0,b1=0,c1=0,k=1)=>{ p.x+=x*k; p.y+=y*k; p.z+=z*k; rx+=a1*k; ry+=b1*k; rz+=c1*k; };
  // the hands at work on the gun: up at the height of the eyes
  p.lerp(V(...W[0]),w); add3(0,0,0,...W[1],w); add3(...M.pose);
  // weight: the gun comes after the view, the step, the landing, the strafe, the breath
  const kg=f.kg, slow=Math.min(1.7,.7+kg*.055), bob=vm.walk.x*free*(1-w*.7)*calm2, ph=vm.step; add3(Math.sin(ph)*BOB.side*slow*bob,-Math.abs(Math.cos(ph))*BOB.up*1.7*slow*bob,0,Math.cos(ph*2)*.5*slow*bob,Math.sin(ph)*-.9*slow*bob,Math.sin(ph)*1.3*slow*bob);
  add3(vm.lagY.x*-.34,vm.lagP.x*.26,0,vm.lagP.x/rad,vm.lagY.x/rad,vm.lagY.x*32,mounted?0:1);
  add3(vm.lean.x*-.012,0,0,0,0,-vm.lean.x*(2.2+Math.min(3.5,kg*.35)),free); add3(0,vm.land.x*.055,0,vm.land.x*-5,0,vm.land.x*2,free);
  const br=t*(1.5-Math.min(.6,kg*.03)); add3(Math.cos(br*.5)*.0014,Math.sin(br)*.0028,0,Math.sin(br-.6)*.28,0,Math.cos(br*.5)*.22,slow*(1-a*.65)*(1-w*.5)*(mounted?0:1));
  const run=vm.run.x*(1-w); add3(-.05,-.045-Math.min(.05,kg*.004),.05,-13,d.pistol?8:30,14,run);
  const wall=mounted?0:0; add3(0,-wall,0); add3(0,vm.nudgeY.x,vm.nudgeZ.x,0,0,vm.nudgeR.x/rad);
  // the shot: back into the shoulder, muzzle up, round the barrel
  add3(vm.side.x,vm.lift.x,vm.back.x,vm.rise.x/rad,vm.yaw.x/rad,vm.roll.x/rad,mounted?.25:1);
  if(M.throw>0){ const q=M.throw; add3(.75*q*q+.1*q,.16*Math.sin(q*2.6)-.5*q*q,.05*q,28*q,-50*q,-75*q); }
  if(put) add3(.05*put,-.36*put,.05*put,-(30+kg)*put,16*put,10*put);
  if(d.perTick&&vm.trauma>.2&&me.trigger) add3(wave(t,4)*.0035,wave(t,5)*.004,Math.abs(wave(t*1.7,6))*.012,wave(t,7)*.35,wave(t,8)*.3,0,calm2);
  m.rotation.set(rx*rad,ry*rad,rz*rad,'YXZ'); m.scale.setScalar(s); m.position.copy(p).sub(grip.clone().applyEuler(m.rotation)); m.updateMatrixWorld(true);
  // the hands: on the grip, on the fore end, or on the piece they work
  const R=rightHand(g,M), L=M.left||at.fore, elbow=(k,q)=>HAND[k][0].clone().lerp(HAND[k][1],q);
  reachArm(armFp.r,elbow('r',w),m.localToWorld(pt(R,1)),.36-.05*w); reachArm(armFp.l,elbow('l',M.busy?w:0),m.localToWorld(pt(L,1)),.36-.07*w);
  const two=!d.pistol&&d.id!=='rod'; armFp.r.visible=!scopeUp&&!(mounted&&d.id==='m134')&&M.throw<.55; armFp.l.visible=!!(armFp.r.visible&&(two||(M.busy&&w>.12))); if(d.pistol&&M.busy&&w<1) armFp.l.position.x-=(1-w)*.5;
  onGunCounter(g,m,scopeUp,mounted,t); if(put!==null) digits.visible=false; strength.tip=m.localToWorld(pt(muzzleOf(g),1));
}
// The right hand stays at the grip, or works the lever or the bolt handle
function rightHand(g,M){
  const d=g.def, rig=RIG[d.id], grip=d.at.grip; if(!M.right) return grip;
  if(M.right==='lever'){ const a=(M.pieces.lever?.[3]||0)*rad, P=rig.pieces.lever.pivot, y=6-P[1], z=13.2-P[2]; return [8.2,P[1]+y*Math.cos(a)-z*Math.sin(a),P[2]+y*Math.sin(a)+z*Math.cos(a)]; }
  const [,z,ang]=M.right, boar=d.id==='boar', c=boar?[8,9.5,16.2]:[8,9.8,12.9], len=boar?2.7:1.9, q=ang*rad; return [c[0]+Math.cos(q)*len,c[1]+Math.sin(q)*len,c[2]+z];
}
function onGunCounter(g,m,scopeUp,mounted,t){                    // 11.2: two bright digits, first person only
  const d=g.def, at=d.at, sight=sightOf(g), text=countText(), blink=g.jammed?Math.sin(t*50)>0:g.loaded>0&&g.loaded<g.magazine*.25?Math.sin(t*8)>-.3:true;
  if(digits.parent!==m) m.add(digits); digits.visible=!scopeUp&&d.ammo!=='none'&&!d.once; const place=d.id==='m134'?[8+3.4,14.8,19]:[sight[0]-(d.pistol?1.9:2.4),at.sight[1]-(d.pistol?1.7:1.3),at.grip[2]-(d.pistol?1:4)];
  const wide=text.length>2?.18:.12; digits.scale.set(wide*(mounted?.6:1),mounted?.072:.12,1); digits.position.copy(pt(place,1)); digits.rotation.set(-.12,0,0);
  if(digits.last!==text+blink){ digits.last=text+blink; const q=digits.canvas, x=q.getContext('2d'); x.fillStyle='#0b0e11'; x.fillRect(0,0,192,96); x.imageSmoothingEnabled=false; if(blink){ const w=textWidth(text)-1, k=text.length>2?9:11; x.save(); x.translate(Math.round(96-w*k/2),Math.round(48-3.5*k)); x.scale(k,k); pixelText(x,text,0,0,g.loaded<g.magazine*.25?'#ff6a4d':'#7dffa8',false); x.restore(); } digits.material.map.needsUpdate=true; }
}
const countText=()=>gun.loaded<1?'--':String(gun.loaded);
// ---- third person: vanilla poses. Arms turn, they never move (3.4)
function holdGun(body,model,def,scale){
  const hold=body.hold??=(()=>{ const h=new T.Group(); body.add(h); return h; })(); if(model.parent!==hold) hold.add(model);
  const s=scale??tpScale(def), at=def.at, grip=pt(at.grip,s); model.scale.setScalar(s); model.rotation.set(0,0,0);
  let p=V(.15,1.27,-.48); if(def.pistol) p.set(.12,1.33,-.62); if(def.id==='rod') p.set(.3,1.22,-.5); if(at.shoulder) p.set(.3,1.36,-.55);
  if(def.id==='m134'){ model.position.set(-.5*s,.06+1-8.07/16*s,-.15-27/16*s); return; }
  model.position.copy(p).sub(grip); hold.position.set(0,0,0);
}
const tpScale=def=>def.standin?1:def.id==='m134'?1:TP*(BAKED.guns[def.file]?.thirdPersonScale||1)/(def.id==='lind'?.8:1);
const TP=.72;
function pose(body,{pitch=0,walk=0,speed=0,kind='none',load=0,sit=false,sneak=false,lead=0,kick=0}={}){
  const L=body.limbs, set=(l,x,y=0,z=0)=>l.rotation.set(x,y,z); set(L.head,pitch,lead); set(L.body,0,0); const swing=Math.sin(walk)*.7*speed;
  set(L.legR,swing); set(L.legL,-swing); if(sit){ set(L.legR,81*rad,-.18,.05); set(L.legL,81*rad,.18,-.05); }
  if(sneak){ set(L.body,-.5); }                                                      // vanilla crouch bend
  if(kind==='none'){ set(L.armR,-swing*.6); set(L.armL,swing*.6); }
  else if(kind==='long'){ set(L.armR,Math.PI/2-.1+pitch+kick,.3); set(L.armL,1.5+pitch+kick,-.6); }      // AnimationUtils.animateCrossbowHold
  else if(kind==='load'){ set(L.armR,.97,.8); set(L.armL,mix(.97,Math.PI/2,load),-mix(.4,.85,load)); }    // animateCrossbowCharge
  else if(kind==='one'){ set(L.armR,.62); set(L.armL,swing*.5); }
  else if(kind==='bow'){ set(L.armR,Math.PI/2+pitch,.1); set(L.armL,Math.PI/2+pitch,-.5); }
  else if(kind==='hip'){ set(L.armR,.95+pitch*.5,.35); set(L.armL,1.05+pitch*.5,-.45); set(L.body,0,-.12); }
  else if(kind==='tube'){ set(L.armR,2.0+pitch,.12); set(L.armL,1.75+pitch,-.35); }
  else if(kind==='grips'){ set(L.armR,1.35+pitch,.12); set(L.armL,1.35+pitch,-.12); }
  else if(kind==='rod'){ set(L.armR,1.45+pitch+kick,0); set(L.armL,swing*.4); }
}
// one arm straight at a point of the gun: the arm turns at the shoulder, it does not move (3.4)
function armTo(body,name,to){ const L=body.limbs[name], from=V(name==='armR'?5:-5,22,0).multiplyScalar(.9375/16), v=body.worldToLocal(to.clone()).sub(from).normalize(); L.quaternion.setFromUnitVectors(V(0,-1,0),v); }
function drawThird(alpha,t,dt,M){
  onlyThis(modelOf(gun.def)); const g=gun, d=g.def, f=FEEL[d.id], m=modelOf(d), mounted=onGun(), p=me.old.clone().lerp(me.pos,alpha); let foot=p; if(me.seat){ const s=SEATS[me.seat]; foot=jeepPoint(s.x,s.y+(me.seat==='gunner'?0:-.62+.02),s.z); }
  meBody.position.copy(foot); meBody.rotation.y=me.yaw; const w=M.w, k=vm.rise.x*.8+kickNow(t)[0]*rad*.4, back=vm.back.x, up=d.pistol&&(me.aiming||t-me.shotAt<.4||M.busy);
  const kind=mounted?'grips':d.id==='m134'?'hip':d.id==='at4'?'tube':d.id==='rod'?'rod':d.pistol?(up?'bow':'one'):'long';
  pose(meBody,{pitch:me.pitch*(1-w*.5),walk:vm.step,speed:Math.min(1.2,vm.walk.x*.8),kind,sit:me.seat&&me.seat!=='gunner',sneak:me.sneak&&!me.seat,kick:k});
  if(back||vm.land.x) meBody.limbs.body.rotation.x+=back*1.4;                      // the body gives way to a heavy shot
  holdGun(meBody,m,d); dress(m,g,{down:!!mounted}); applyMotion(m,g,M); m.visible=true; if(digits.parent===m) digits.visible=false;
  const hold=meBody.hold; hold.rotation.set(0,0,0); hold.position.set(0,0,0);
  if(mounted){ m.position.y=9.38/16; m.position.z=-.15-27/16; }
  // the gun follows the look up and down, about the shoulders. At a reload it stays there, muzzle up a little and canted
  const c=V(0,d.id==='m134'?1:1.29,d.id==='m134'?-.5:0), carry=d.id==='m134'?0:vm.run.x*(1-w), low=kind==='one'?-.9:0, W=(WORK[M.act]||WORK.mag)[1];
  hold.rotation.order='YXZ'; hold.rotation.set((low||me.pitch*(1-w))+k-carry*.5+w*(d.id==='m134'?0:.16)+M.pose[3]*rad*.6,carry*.7+w*.12+M.pose[4]*rad*.5,0); hold.position.copy(c).sub(c.clone().applyEuler(hold.rotation));
  const roll=(W[2]*.6*w+M.pose[5]*.7)*rad+vm.roll.x*.6, g0=m.position.clone().add(pt(d.at.grip,m.scale.x)); m.rotation.set(0,0,roll); m.position.copy(g0).sub(pt(d.at.grip,m.scale.x).applyEuler(m.rotation)).add(V(M.pose[0]*.8,M.pose[1]*.8+w*.02,M.pose[2]*.9+back*1.5+(['net','cartridge'].includes(M.act)?w*.2:0)));   // a gun that loads at the muzzle is pulled in
  if(M.throw>0){ const q=M.throw; m.position.add(V(.7*q*q,.25*Math.sin(q*2.6)-.6*q*q,0)); m.rotation.z-=q*1.4; if(q>=1) m.visible=false; }
  if(mounted){ hold.rotation.x=0; hold.position.set(0,0,0); m.rotation.z=0; tilt(m,me.pitch+k); } else if(d.id==='m134') tilt(m,0);
  meBody.updateMatrixWorld(true); if((w>.02||M.left||M.right||kind==='long'||kind==='hip'||kind==='tube')&&!mounted&&M.throw<.3){ armTo(meBody,'armR',m.localToWorld(pt(rightHand(g,M),1))); if(!d.pistol||M.busy) { armTo(meBody,'armL',m.localToWorld(pt(M.left||d.at.fore,1))); if(M.left) inHand(m,g,M); } }
}
// In third person an arm turns but does not grow: what the hand carries stays at the end of the arm, and meets the gun at the loading point
function inHand(m,g,M){
  meBody.updateMatrixWorld(true); const to=m.localToWorld(pt(M.left,1)), end=meBody.limbs.armL.localToWorld(V(0,-11,0)), load=RIG[g.def.id].load; if(end.distanceTo(to)<.05) return; const away=m.worldToLocal(end).sub(m.worldToLocal(to));
  for(const q of Object.values(m.held)) if(q.visible){ const at=q.position.toArray().map(v=>v*16); if(Math.hypot(...at.map((v,i)=>v-M.left[i]))>6) continue; const near=load?clamp(Math.hypot(...at.map((v,i)=>v-load[i]))/2.2):1; q.position.addScaledVector(away,near); }
}
// On the post the gun and its plate tip, the rod stays upright
function tilt(m,angle){
  const P=V(8,6.5,9.5).multiplyScalar(1/16), r=new T.Euler(angle,0,0);
  for(const [n,p] of Object.entries(m.parts)){ if(n==='mountedRod') continue; p.base??=p.position.clone(); p.rotation.x=angle; p.position.copy(p.base).sub(P).applyEuler(r).add(P); }
}
// The muzzle in the world, for tracers and flashes. The hit itself never uses it.
function muzzleWorld(){ return gunPoint(null); }
function gunPoint(place){                                        // null: the muzzle. Or a point of rig.js: eject, load, pulse
  const g=gun, m=modelOf(g.def), local=pt((place&&RIG[g.def.id]?.[place])||muzzleOf(g),1);
  if(cam.first){ if(m.parent!==hands) return eye().addScaledVector(sightLine(),.8); m.updateMatrixWorld(true); const v=m.localToWorld(local); if(g.scope&&me.aim>.9){ v.set(place?.1:0,-.12,place?-.4:-1); } const wide=Math.tan(camera.fov/2*rad)/Math.tan(35*rad); v.x*=wide; v.y*=wide; return v.applyMatrix4(camera.matrixWorld); }
  m.updateWorldMatrix(true,false); return m.localToWorld(local);
}
// ---- animals and dummies between two ticks
// A push along the shot tips the whole body and springs back. Picture only: the hit test never uses it.
const tipBy=(x,z)=>{ const l=Math.hypot(x,z); return new T.Quaternion().setFromAxisAngle(l<1e-5?V(1,0,0):V(z/l,0,-x/l),Math.min(l,1.62)); }, spin3=new T.Quaternion(), UP=V(0,1,0);
function poseDino(a,alpha,t=clock(),dt=0){
  const old=a.old||a.pos, b=a.body, lie=ease(a.lie); if(dt){ follow(a.jx,0,3.1,.42,dt); follow(a.jz,0,3.1,.42,dt); } b.position.lerpVectors(old,a.pos,alpha); let yaw=(a.oldYaw??a.yaw); yaw+=wrap(a.yaw-yaw)*alpha;
  const sway=a.drowsy&&!a.asleep&&!a.dead?Math.sin(t*2.4)*.07:0, twitch=a.stun>0&&!a.dead, shiver=twitch?(Math.sin(t*70)*.016+Math.sin(t*113)*.012)*(Math.sin(t*9)>-.3?1:.25):0, bob=a.speed>.1?Math.abs(Math.sin(t*a.speed*1.6))*.05*Math.min(2,a.tall/3):0;
  b.rotation.set(twitch?Math.sin(t*61)*.012:0,yaw+shiver,lie*82*rad+sway); if(dt||a.jx.x||a.jz.x) b.quaternion.premultiply(tipBy(a.jx.x,a.jz.x)); b.position.y=bob+lie*a.wide*.55; b.position.x+=a.jx.x*.8; b.position.z+=a.jz.x*.8; a.head.rotation.set(a.drowsy||a.act?.event==='dart'?-.3:twitch?Math.sin(t*47)*.12:0,a.look*.7,twitch?Math.sin(t*39)*.1:0,'YXZ');
  if(a.net) tighten(a);
}
const tighten=m=>{ const q=clamp((clock()-(m.netAt??0))/.45); m.net.scale.set(1+.5*(1-quick(q)),1+.3*(1-q)+Math.sin(q*9)*.05*(1-q),1+.5*(1-quick(q))); };
function poseBody(m,alpha,t,dt){                                 // a dummy: flinches, is thrown by the shot that kills it, pops up again
  const f=m.gunModel, b=m.body, dead=!!m.dead; if(dt){ follow(m.jx,0,3.1,.42,dt); follow(m.jz,0,3.1,.42,dt); follow(m.down,dead?1:0,dead?1.25:2.6,dead?.95:.5,dt); if(m.down.x>1){ m.down.x=1; m.down.v*=-.25; } } else m.down.x=dead?clamp((clock()-m.dead*TICK)/.35):0;
  if(m.off&&dead){ if(dt){ m.at.addScaledVector(m.off,dt); m.off.y-=16*dt; if(m.at.y<=0){ m.at.y=0; m.off.y=m.off.y<-3?m.off.y*-.25:0; m.off.x*=Math.max(0,1-6*dt); m.off.z*=Math.max(0,1-6*dt); } } } else if(!dead) m.at.multiplyScalar(dt?Math.max(0,1-14*dt):0);
  const lie=m.down.x*88*rad, d=m.fall||V(0,0,-1); if(!dead&&Math.abs(m.down.x)<.01) m.fall=null; b.position.copy(m.pos).add(m.at); b.position.y+=clamp(m.down.x)*.13; const twitch=m.stun>0&&!dead; b.rotation.set(twitch?Math.sin(t*61)*.03:0,m.yaw+(twitch?Math.sin(t*70)*.05:0),twitch?Math.sin(t*83)*.03:0,'YXZ'); b.quaternion.premultiply(tipBy(m.jx.x+d.x*lie,m.jz.x+d.z*lie));
  pose(b,{kind:f?'long':'none'}); const loose=clamp(m.down.x)*(dead?1:0), jolt=Math.min(1.1,Math.hypot(m.jx.x,m.jz.x)*3.4); if(!f){ b.limbs.armR.rotation.set(loose*2.4+jolt,0,loose*.7+jolt*.6); b.limbs.armL.rotation.set(loose*1.7+jolt*.8,0,-loose*.9-jolt*.6); b.limbs.head.rotation.x=jolt*.5; } if(twitch&&!f){ b.limbs.armR.rotation.x+=Math.sin(t*57)*.25; b.limbs.armL.rotation.x+=Math.sin(t*66)*.25; } if(m.net) tighten(m); guardOf(m);
}
function guardOf(m){ if(!m.guard){ if(m.plate) m.plate.visible=false; return; } const q=m.plate??=(()=>{ const g=new T.Group(); const w=new T.Mesh(boxOf(.75,1.35,.07),lit({map:tex.planks,vertexColors:true})), e=new T.Mesh(boxOf(.82,1.42,.05),plainMat(0x8a8f95)); e.position.z=.02; g.add(w,e); g.position.set(-.1,1.05,-.42); m.body.add(g); g.traverse(o=>o.userData.extra=1); return g; })(); q.visible=true; m.body.limbs.armL.rotation.set(1.3,-.5,0); }
function poseAll(alpha,t=clock(),dt=0){
  dinos.forEach(a=>poseDino(a,alpha,t,dt)); for(const m of [...dummies,...foes]) poseBody(m,alpha,t,dt);
  if(jeepBody){ jeepBody.position.x=mix(jeep.old??jeep.x,jeep.x,alpha); for(const [n,p] of Object.entries(jeepBody.parts)) if(n.startsWith('wheel')) p.rotation.x=jeep.spin; }
  for(const f of flying){ const m=f.mesh; if(f.kind==='burning'){ m.position.copy(f.pos); const q=1+.25*Math.sin(t*31)+.15*Math.sin(t*53); m.children.forEach(c=>c.isSprite&&c.scale.setScalar(c.userData.big||(c.big*q*1.5))); continue; }
    m.position.lerpVectors(f.old||f.pos,f.pos,alpha); if(f.shift) m.position.addScaledVector(f.shift,Math.max(0,1-(f.far-(1-alpha)*f.vel.length())/7)*.9); m.lookAt(m.position.clone().sub(f.vel)); if(f.kind==='taser'||f.kind==='dart') m.rotateZ(t*(f.kind==='dart'?9:5)); if(m.net){ m.net.scale.setScalar(mix(.15,1,quick(clamp((f.age-1+alpha)*TICK/.2)))); m.net.rotation.y=t*3; } if(m.bright){ const q=(1+.2*Math.sin(t*40))*clamp(f.far/5,.14,1); m.children.forEach(c=>c.isSprite&&c.scale.setScalar(c.big*q)); } }
}
// ---- beams
let beam, dot;
function drawBeam(){
  if(!beam){ beam=new T.Mesh(new T.BoxGeometry(1,1,1),new T.MeshBasicMaterial({color:0xff3b30,transparent:true,opacity:.55,depthWrite:false,fog:false})); dot=new T.Sprite(new T.SpriteMaterial({map:tex.flash,color:0xff3b30,transparent:true,depthWrite:false,fog:false,blending:T.AdditiveBlending})); world.add(beam,dot); }
  const on=gun.has('laser')&&me.lamp&&!me.reload&&me.draw<=0&&!(gun.scope&&me.aim>.92&&cam.first); beam.visible=dot.visible=on; me.laser=null; if(!on) return;
  const e=eye(), d=sightLine(clock()), h=cast(e,d,128), end=h?h.point:e.clone().addScaledVector(d,128), a=muzzleWorld(), len=Math.min(8,a.distanceTo(end)), v=end.clone().sub(a).normalize();
  beam.position.copy(a).addScaledVector(v,len/2); beam.scale.set(.012,.012,len); beam.lookAt(end); dot.position.copy(end).addScaledVector(d,-.05); const l=e.distanceTo(end); me.laser=h?h.t:null;
  const near=!gun.has('dot')||l<=gun.range; dot.scale.setScalar((near?.14:.07)*Math.max(1,l/9)); dot.material.opacity=near?1:.45; dot.visible=!!h;
}
// ---- cameras (3.2, 3.5)
function wantsFirst(){
  if(server.viewRule==='first_person_only') return true; if(me.view==='first') return true;
  return me.aiming&&(gun.scope||server.viewRule==='first_person_aim')&&!me.reload;
}
function lookCamera(alpha,t,dt){
  cam.first=wantsFirst(); const at=me.seat?eye():me.post?eye():eye(me.old.clone().lerp(me.pos,alpha)); if(!me.seat&&!me.post) at.y+=(me.sneak?.35:0)-.35*vm.eye.x+(prefs.still?0:vm.land.x*.05-Math.abs(Math.cos(vm.step))*.022*vm.walk.x*(1-aimNow(alpha)*.7)); if(me.seat==='gunner'||me.post) at.y+=.12;
  const k=kickNow(t), s=swayNow(t), sh=shoulderIn()&&!cam.first&&server.viewRule!=='no_shoulder'; cam.in=clamp(cam.in+(sh?dt:-dt)/.15);
  const [sx,sy,sz]=shakeNow(t), roll=sz+(prefs.still?0:vm.viewRoll.x+(cam.first?-vm.lean.x*.5*rad:0));
  if(sh){ if(!cam.was){ cam.yaw=me.yaw; cam.pitch=me.pitch; } } cam.was=sh;
  if(!sh){ cam.yaw=me.yaw; cam.pitch=me.pitch; }
  const yaw=cam.yaw+(s[1]-k[1]*(sh?.7:1))*rad+sy, pitch=clamp(cam.pitch+(k[0]*(sh?.7:1)+s[0])*rad+sx,-1.55,1.55), d=dirOf(yaw,pitch), c=V();
  camera.rotation.order='YXZ'; cam.block=null;
  if(cam.first){ c.copy(at); camera.rotation.set(pitch,yaw,roll); }
  else if(me.view==='front'){ const back=freeWay(at,d,me.seat?6:4); c.copy(at).addScaledVector(d,back); camera.rotation.set(-pitch,yaw+Math.PI,roll); }
  else{
    const q=ease(cam.in), side=V(Math.cos(yaw),0,-Math.sin(yaw)), far=me.seat?6:4, off=d.clone().multiplyScalar(-mix(far,me.seat?4:2.5,q)).addScaledVector(side,.75*me.side*q).add(V(0,.15*q+(me.seat==='gunner'?.8:0),0)), l=off.length();
    const free=freeWay(at,off.clone().normalize(),l); c.copy(at).addScaledVector(off,free/l); camera.rotation.set(pitch,yaw,roll);
    if(sh){ // a ray along the camera, from level with the head; then the player turns to that point
      const t0=Math.max(0,at.clone().sub(c).dot(d)), start=c.clone().addScaledVector(d,t0), h=cast(start,d,128); let point=h?h.point:start.clone().addScaledVector(d,128); if(point.distanceTo(at)<3) point=start.clone().addScaledVector(d,3);
      const real=anglesTo(at,point); me.yaw=real[0]; me.pitch=clamp(real[1],-1.5,1.5); const line=point.clone().sub(at), reach=line.length(), b=castBlocks(at,line.divideScalar(reach),reach-.35); cam.block=b&&b.kind!=='ground'?at.clone().addScaledVector(line,b.t):null;
    }
  }
  me.side=mix(me.side??1,me.shoulder,clamp(dt*10)); camera.position.copy(c);
  let zoom=1; if(cam.first) zoom=mix(1,gun.zoom,ease(aimNow(alpha))); else{ zoom=mix(1,1.1,aimNow(alpha)); zoom*=mix(1,1/.9,cam.in); }
  if(gun.scope&&cam.first) zoom=me.aim>.92?gun.zoom:mix(1,1.15,aimNow(alpha)); const fov=2*Math.atan(Math.tan(35*rad)/zoom)/rad+(prefs.still?0:(vm.fov.x+(cam.first?vm.run.x*3:0))/Math.sqrt(zoom)); if(Math.abs(camera.fov-fov)>.01){ camera.fov=fov; camera.updateProjectionMatrix(); } camera.updateMatrixWorld(true);
}
me.side=1;
// 8 short rays from the head to the camera point: in at once, out slowly
function freeWay(from,d,l){
  let best=l; const side=V(-d.z,0,d.x).normalize(), up=side.clone().cross(d);
  for(let i=0;i<8;i++){ const o=from.clone().addScaledVector(side,(i&1?.1:-.1)).addScaledVector(up,(i&2?.1:-.1)).addScaledVector(d,(i&4?.1:0)); const h=castBlocks(o,d,l); if(h) best=Math.min(best,Math.max(.2,h.t-.15)); }
  cam.free=best<(cam.free??l)?best:mix(cam.free??l,best,.15); return Math.min(l,cam.free);
}
function drawWorld(alpha,t,dt){
  world.updateMatrixWorld(); lookCamera(alpha,t,dt); poseAll(alpha,t,dt); flyTrails(dt);
  if(gun.def.spin){ gun.turnAngle=(gun.turnAngle||0)+Math.min(1,gun.spin*1.15)*dt*15.7; if(makeGun.hot) makeGun.hot.opacity=clamp((gun.heat-18)/70)**1.5*.8; }        // Quake III: 900 degrees a second
  const M=motionNow(gun,t,alpha); lastMotion=M;
  meBody.visible=!cam.first; if(!cam.first) drawThird(alpha,t,dt,M); else{ const total=gun.drawTime, q=1-Math.max(0,mix(me.drawWas??me.draw,me.draw,alpha))/Math.max(.05,total), away=Math.min(.11,total*.22)/total, g0=me.prevGun;   // the old gun goes down first
    if(g0&&g0!==gun&&q>=0&&q<away&&me.draw>0){ const N=cycleMotion(g0,99); N.w=0; N.items=[]; N.act=RIG[g0.def.id].action; N.hide=g0.def.id==='net'&&!g0.rounds?['pack','packB','packD','armA','armB','armC','armD']:[]; N.throw=0; drawFirst(t,dt,0,g0,N,quick(q/away)); } else drawFirst(t,dt,alpha,gun,M); } drawBeam();
  const F=light.uFlash, tip=muzzleWorld(); F.value=glare.world*(night?1.1:.62); light.uFlashCol.value.copy(glare.colour); light.uFlashPos.value.copy(glare.far?glare.at:tip).applyMatrix4(camera.matrixWorldInverse);
  const dark=night?1:0; light.uDark.value=dark; const nv=gun.scope?.m.night&&cam.first&&me.aim>.92; light.uNight.value=nv&&night?1:0;
  world.background.set(nv&&night?0x03170a:night?0x070b16:0x9cc6ef); world.fog.color.set(nv&&night?0x03170a:night?0x070b16:0xb8d3ee);
  light.uTorch.value=gun.has('torch')&&me.lamp&&!me.reload?1:0; light.uTorchPos.value.copy(eye()).applyMatrix4(camera.matrixWorldInverse); light.uTorchDir.value.copy(sightLine(t)).transformDirection(camera.matrixWorldInverse);
  renderer.clear(); renderer.render(world,camera);
  if(cam.first){ const keep=light.uTorch.value; light.uTorch.value=0; light.uNight.value=0; light.uDark.value=dark*.6; F.value=glare.hand*(night?1.5:1.05); if(!glare.far&&strength.tip) light.uFlashPos.value.copy(strength.tip); renderer.clearDepth(); handCam.aspect=camera.aspect; handCam.updateProjectionMatrix(); renderer.render(hands,handCam); light.uTorch.value=keep; }
}
// ---- pictures of guns and parts for the hotbar and the swap screen, drawn from the same models
const iconCanvas=document.createElement('canvas'); let iconRender; const iconModels={}, iconCache={};
function picture(def,g,w,h,{only,angle=0,pad=1.08}={}){
  iconRender??=new T.WebGLRenderer({canvas:iconCanvas,alpha:true,antialias:false,preserveDrawingBuffer:true}); iconRender.setSize(w,h,false); iconRender.setClearColor(0,0);
  const m=iconModels[def.id]??=makeGun(def), s=new T.Scene(); m.rotation.set(0,0,0); s.add(m); const hold=light.uDark.value; light.uDark.value=0; light.uNight.value=0; light.uTorch.value=0;
  for(const p of Object.values(m.pieces||{})) p.nodes.forEach(n=>{ n.userData.off=false; n.visible=true; }); dress(m,g,{down:false}); light.uFlash.value=0; if(def.id==='m134'){ m.parts.mountedRod.visible=g.fitted.has('mount'); }
  if(only&&!m.standin) for(const [n,p] of Object.entries(m.parts)) p.visible=only.includes(n);
  m.updateMatrixWorld(true); const box=new T.Box3(); m.traverseVisible(o=>{ if(o.isMesh&&o.visible) box.expandByObject(o); }); const c=box.getCenter(V()), z=box.getSize(V());
  const q=Math.max(z.z/w,z.y/h)*pad, cm=new T.OrthographicCamera(-w*q/2,w*q/2,h*q/2,-h*q/2,.01,50); cm.position.copy(c).add(V(10,0,0)); cm.up.set(0,1,0); cm.lookAt(c); iconRender.render(s,cm); light.uDark.value=hold;
  picture.map=(p)=>{ const v=pt(p,1).project(cm); return [(v.x+1)/2*w,(1-v.y)/2*h]; };
  return iconCanvas;
}
function icon(def,g,size,opts){ const key=def.id+size+(opts?.only||'')+(opts?.only?'':[...g.fitted].sort()+g.paint); return iconCache[key]??=(()=>{ const src=picture(def,g,size[0],size[1],opts), c=document.createElement('canvas'); c.width=size[0]; c.height=size[1]; c.getContext('2d').drawImage(src,0,0); return c; })(); }
