// What the eye sees: the gun in both views, the poses, the cameras. Code-driven motion only, no clips.
const camera=new T.PerspectiveCamera(70,1,.05,420), hands=new T.Scene(), handCam=new T.PerspectiveCamera(70,1,.01,20);
let renderer, meBody, armFp={}, digits;
const cam={yaw:0,pitch:0,in:0,back:4,pos:V(),block:null,first:true};
const WALKS={n:0};
// ---- a gun as a thing: all its groups, shown or hidden by what is fitted
function makeGun(def){
  const root=new T.Group(), core=new T.Group(); root.add(core); root.def=def; root.parts={};
  if(def.standin||!def.file||!BAKED.guns[def.file]){
    const [w,h,l]=def.box, m=new T.Mesh(cubeShape(w,h,l),lit({color:0x8b9096,vertexColors:true})); m.position.set(.5,.5-h/2,.5); core.add(m);
    const tag=label(def.name+': '+STANDIN,{size:40,w:640}), plate=(x,y,z,ry,rx,width)=>{ const p=new T.Mesh(new T.PlaneGeometry(width,width*96/640),new T.MeshBasicMaterial({map:tag,fog:false})); p.position.set(x,y,z); p.rotation.set(rx,ry,0,'YXZ'); core.add(p); };
    const long=Math.min(l*.96,h*6.2); plate(.5-w/2-.002,.5,.5,-Math.PI/2,0,long); plate(.5+w/2+.002,.5,.5,Math.PI/2,0,long); plate(.5,.5+h/2+.002,.5,-Math.PI/2,-Math.PI/2,Math.min(l*.96,w*6.2));
    const H=h*16, L=l*16; def.at??={grip:[8,8-H*.3,8+L*.2],fore:[8,8-H*.3,8-L*.25],muzzle:[8,8,8-L/2],sight:[8,8+H/2+.5]}; root.standin=true; return root;
  }
  const src=BAKED.guns[def.file], pivots={};
  if(def.id==='m134') pivots.barrels=V(8,8.07,-3);
  const body=build(src,{pivots}); if(def.turn){ core.position.set(.5,0,.5); core.rotation.y=Math.PI/2; body.position.set(-.5,0,-.5); }
  core.add(body); root.parts=body.parts;
  for(const [n,z] of Object.entries(def.shift||{})) if(root.parts[n]) root.parts[n].position.z+=z/16;      // drawn apart in the file, put on the gun here
  return root;
}
// Built-in and fitted groups on, all other part groups off. Everything that is not a part stays.
function dress(model,g,{down=false,fired=false}={}){
  if(model.standin) return; const def=g.def, on=new Set(g.parts.flatMap(p=>p.groups)), all=new Set(def.parts.flatMap(p=>p.groups));
  for(const [n,p] of Object.entries(model.parts)) p.visible=!all.has(n)||on.has(n);
  const P=model.parts;
  if(def.id==='m134'){ P.mountedRod.visible=on.has('mountedRod')&&down; P.handGrip.visible=!P.mountedRod.visible; P.barrels.rotation.z=(g.turnAngle||0); }   // 4: rod while it stands, grip while carried
  if(def.id==='at4') P.rocket.visible=false;                                        // it sits inside the tube
  if(def.id==='taser'){ P.Cartridge.visible=!g.empty; P.Needle.visible=g.rounds>0&&now()-me.lastShot>.3; }
  if(def.id==='paratus') P.drd.traverse(m=>{ if(m.isMesh){ if(m.material===mats['drdtacticalparatus:0']||m.material===mats['drdtacticalparatus:2']) m.material=material('drdtacticalparatus:'+(g.paint==='black'?2:0)); } });
}
const models={}, modelOf=def=>models[def.id]??=makeGun(def);
const muzzleOf=g=>{ const a=g.def.at||{muzzle:[8,8,0]}, m=[...a.muzzle]; for(const p of g.parts) if(g.def.muzzles?.[p.id]!==undefined) m[2]=g.def.muzzles[p.id]; return m; };
const sightOf=g=>{ const s=g.parts.find(p=>p.slot==='Sight'); return [g.def.at.sight[0],s&&g.def.sights?.[s.id]||g.def.at.sight[1]]; };
const pt=(m,s)=>V(m[0]/16*s,m[1]/16*s,m[2]/16*s);
// ---- first person
const FP=.62;
const motion={back:0,dip:0,tilt:0,bob:0,shot:0,jab:0};
function makeView(canvas){
  renderer=new T.WebGLRenderer({canvas,antialias:true,preserveDrawingBuffer:true}); renderer.autoClear=false;
  meBody=steve(); world.add(meBody); meBody.hold=new T.Group(); meBody.add(meBody.hold);
  const s=steve(); for(const [k,n] of [['r','armR'],['l','armL']]){ const a=s.limbs[n]; a.position.set(0,0,0); const g=new T.Group(); a.children.forEach(m=>m.position.x=(k==='r'?-1:1)); g.add(a); a.scale.setScalar(1/16); hands.add(g); armFp[k]=g; }
  const c=document.createElement('canvas'); c.width=192; c.height=96; digits=new T.Mesh(new T.PlaneGeometry(1,.5),new T.MeshBasicMaterial({map:new T.CanvasTexture(c),fog:false})); digits.canvas=c; digits.material.map.anisotropy=8; digits.material.map.colorSpace=T.SRGBColorSpace; digits.last='';
  for(const f of foes){ const m=makeGun(gunOf('sg')); holdGun(f.body,m,gunOf('sg')); f.gunModel=m; }
  poseAll(1);
}
function reachArm(arm,from,to,thick=.5){ const v=to.clone().sub(from); arm.position.copy(from); arm.scale.set(thick,v.length()/.625,thick); arm.quaternion.setFromUnitVectors(V(0,-1,0),v.normalize()); }
const onlyThis=m=>{ for(const o of Object.values(models)) if(o!==m&&o.parent) o.removeFromParent(); };
const ease=t=>t*t*(3-2*t);
function drawFirst(t,dt){
  const g=gun, d=g.def, m=modelOf(d), at=d.at, mounted=onGun(); onlyThis(m); const scopeUp=g.scope&&me.aim>.92;
  m.visible=!scopeUp; armFp.r.visible=armFp.l.visible=!scopeUp; if(m.parent!==hands){ hands.add(m); } m.rotation.set(0,0,0); if(d.id==='m134') tilt(m,0); dress(m,g,{down:!!mounted});
  const s=mounted?1:d.id==='m134'?.66:FP, a=ease(clamp(me.aim)), grip=pt(at.grip,s), sight=sightOf(g);
  // hip and eye places of the grip, in blocks from the camera
  let hip=V(.24,-.235,-.47), aimPos=V(grip.x-sight[0]/16*s,grip.y-sight[1]/16*s,-.52);
  if(d.pistol){ hip.set(.2,-.2,-.5); aimPos.z=-.5; } if(d.id==='rod') hip.set(.3,-.3,-.45); if(d.shoulderFp||at.shoulder){ hip.set(.34,-.17-.0,-.62); aimPos.z=-.62; }
  if(d.id==='m134') hip.set(.21,-.25,-.5); handCam.near=mounted?.05:mix(.01,.2,a); if(d.id==='taser') aimPos.z=-.46; if(d.box&&g.def.standin) aimPos.z=-.5;
  const p=hip.lerp(aimPos,a); if(mounted) p.set(0,(at.grip[1]-18.6)/16,-.5);
  // sway and bob of the hands, push back, dip while drawing and loading: all code
  const run=me.moving&&me.ground?1:0; motion.bob+=dt*(me.sprint?13:9)*run; const b=(1-a*.85)*run*(mounted?0:1); p.x+=Math.sin(motion.bob)*.012*b; p.y+=-Math.abs(Math.cos(motion.bob))*.014*b;
  const age=t-me.lastShot, push=age<.1?Math.sin(age/.1*Math.PI)*(d.heavy||d.pellets?.06:.025):0; p.z+=push;
  const dip=Math.max(clamp(me.draw/Math.max(.05,g.drawTime)),me.reload?reloadDip():0,me.placing>0?.6:0,me.sprint?.35:0); motion.dip=mix(motion.dip,dip,clamp(dt*12)); p.y-=motion.dip*.24; let rx=motion.dip*-.55, rz=motion.dip*.25;
  if(g.jammed){ const j=clamp((t-(me.jerk||0))/.12); rz+=-10*rad*j; p.y-=.01*Math.sin(clamp((t-(me.jerk||0))/.2)*Math.PI)*3; }
  if(d.id==='rod'){ const q=t-(me.jab??-9); if(q<.35) p.z-=Math.sin(q/.35*Math.PI)*.35; rx+=.05; }
  const k=kickNow(t); rx+=k[0]*rad*.8*(1-a*.6);
  if(!d.pistol&&!mounted&&a<1) m.rotation.y=(1-a)*2.5*rad;
  m.rotation.x=rx; m.rotation.z=rz; m.scale.setScalar(s); m.position.copy(p).sub(grip.clone().applyEuler(m.rotation)); m.updateMatrixWorld(true);
  const gripAt=m.localToWorld(pt(at.grip,1)), foreAt=m.localToWorld(pt(at.fore,1)); reachArm(armFp.r,V(.40,-.58,-.02),gripAt,.36); reachArm(armFp.l,V(-.16,-.62,-.12),foreAt,.36); armFp.l.visible=!scopeUp&&!d.pistol&&!(d.id==='rod');
  if(d.id==='m134'&&mounted){ armFp.r.visible=armFp.l.visible=false; }
  // the on-gun counter (11.2): two bright digits, first person only
  const text=countText(), blink=g.jammed?Math.sin(t*50)>0:g.loaded>0&&g.loaded<g.magazine*.25?Math.sin(t*8)>-.3:true;
  if(digits.parent!==m) m.add(digits); digits.visible=!scopeUp&&d.ammo!=='none'&&!d.once; const place=d.id==='m134'?[8+3.4,14.8,19]:[sight[0]-(d.pistol?0:2.4),at.sight[1]-(d.pistol?0:1.3),at.grip[2]-(d.pistol?1:4)];
  const wide=text.length>2?.18:.12; digits.scale.set(wide*(mounted?.6:1),mounted?.072:.12,1); digits.position.copy(pt(place,1)); digits.rotation.set(-.12,0,0);
  if(digits.last!==text+blink){ digits.last=text+blink; const q=digits.canvas, x=q.getContext('2d'); x.fillStyle='#0b0e11'; x.fillRect(0,0,192,96); x.imageSmoothingEnabled=false; if(blink){ const w=textWidth(text)-1, k=text.length>2?9:11; x.save(); x.translate(Math.round(96-w*k/2),Math.round(48-3.5*k)); x.scale(k,k); pixelText(x,text,0,0,g.loaded<g.magazine*.25?'#ff6a4d':'#7dffa8',false); x.restore(); } digits.material.map.needsUpdate=true; }
}
const countText=()=>gun.loaded<1?'--':String(gun.loaded);
function reloadDip(){ const r=me.reload; if(!r) return 0; const q=r.t/r.total; return clamp(Math.min(q*7,(1-q)*7))*(.75+.2*Math.sin(r.t*9)); }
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
function drawThird(alpha,t){
  onlyThis(modelOf(gun.def)); const g=gun, d=g.def, m=modelOf(d), mounted=onGun(), p=me.old.clone().lerp(me.pos,alpha); let foot=p; if(me.seat){ const s=SEATS[me.seat]; foot=jeepPoint(s.x,s.y+(me.seat==='gunner'?0:-.62+.02),s.z); }
  meBody.position.copy(foot); meBody.rotation.y=me.yaw; const loading=!!me.reload&&!d.once, k=kickNow(t)[0]*rad;
  const kind=mounted?'grips':d.id==='m134'?'hip':d.id==='at4'?'tube':d.id==='rod'?'rod':loading?'load':d.pistol?(me.aiming||t-me.lastShot<.4?'bow':'one'):'long';
  const spd=me.moving?(me.sprint?1.2:.8):0; WALKS.n+=spd*.16; pose(meBody,{pitch:me.pitch,walk:WALKS.n,speed:spd,kind,load:me.reload?(Math.sin(me.reload.t*5)+1)/2:0,sit:me.seat&&me.seat!=='gunner',sneak:me.sneak&&!me.seat,kick:Math.min(.12,k)+(d.id==='rod'&&t-(me.jab??-9)<.3?.25:0)});
  holdGun(meBody,m,d); dress(m,g,{down:!!mounted}); m.visible=!(me.draw>g.drawTime*.6); if(digits.parent===m) digits.visible=false;
  const hold=meBody.hold; hold.rotation.set(0,0,0); hold.position.set(0,0,0);
  if(mounted){ m.position.y=9.38/16; m.position.z=-.15-27/16; }
  // the gun follows the look up and down, about the shoulders
  const c=V(0,d.id==='m134'?1:1.29,d.id==='m134'?-.5:0), pitch=kind==='one'?-.9:loading?-.35:me.pitch+k; hold.rotation.x=pitch; hold.position.copy(c).sub(c.clone().applyEuler(hold.rotation)); if(g.jammed) m.rotation.z=-10*rad;
  if(mounted){ hold.rotation.x=0; hold.position.set(0,0,0); tilt(m,me.pitch+k); } else if(d.id==='m134') tilt(m,0);
}
// On the post the gun and its plate tip, the rod stays upright
function tilt(m,angle){
  const P=V(8,6.5,9.5).multiplyScalar(1/16), r=new T.Euler(angle,0,0);
  for(const [n,p] of Object.entries(m.parts)){ if(n==='mountedRod') continue; p.base??=p.position.clone(); p.rotation.x=angle; p.position.copy(p.base).sub(P).applyEuler(r).add(P); }
}
// The muzzle in the world, for tracers and flashes. The hit itself never uses it.
function muzzleWorld(){ return gunPoint(null); }
function gunPoint(back){
  const g=gun, m=modelOf(g.def), z=muzzleOf(g), local=pt(back===null||back===undefined?z:[g.def.at.grip[0],g.def.at.grip[1]+2.5,g.def.at.grip[2]-3],1);
  if(cam.first){ if(m.parent!==hands) return eye().addScaledVector(sightLine(),.8); m.updateMatrixWorld(true); const v=m.localToWorld(local); if(g.scope&&me.aim>.9){ v.set(0,-.12,-1); } return v.applyMatrix4(camera.matrixWorld); }
  m.updateWorldMatrix(true,false); return m.localToWorld(local);
}
// ---- animals and dummies between two ticks
function poseDino(a,alpha,t=now()){
  const old=a.old||a.pos, b=a.body, lie=ease(a.lie); b.position.lerpVectors(old,a.pos,alpha); let yaw=(a.oldYaw??a.yaw); yaw+=wrap(a.yaw-yaw)*alpha;
  const sway=a.drowsy&&!a.asleep&&!a.dead?Math.sin(t*2.4)*.07:0, shiver=a.stun>0?Math.sin(t*70)*.012:0, bob=a.speed>.1?Math.abs(Math.sin(t*a.speed*1.6))*.05*Math.min(2,a.tall/3):0;
  b.rotation.set(0,yaw+shiver,lie*82*rad+sway); b.position.y=bob+lie*a.wide*.55; a.head.rotation.set(a.drowsy||a.act?.event==='dart'?-.3:0,a.look*.7,0,'YXZ');
}
function poseAll(alpha,t=now()){
  dinos.forEach(a=>poseDino(a,alpha,t));
  for(const m of [...dummies,...foes]){ const lie=m.dead?clamp((tick+alpha-m.dead)*TICK/.35):0, f=m.gunModel; m.body.position.copy(m.pos); m.body.rotation.set(0,m.yaw,0); m.body.rotation.order='YXZ'; m.body.rotation.x=lie*88*rad; m.body.position.y=lie*.12; if(m.stun>0) m.body.rotation.y+=Math.sin(t*70)*.03; pose(m.body,{kind:f?'long':'none'}); }
  if(jeepBody){ jeepBody.position.x=mix(jeep.old??jeep.x,jeep.x,alpha); for(const [n,p] of Object.entries(jeepBody.parts)) if(n.startsWith('wheel')) p.rotation.x=jeep.spin; }
  for(const f of flying){ if(f.kind==='burning'){ f.mesh.position.copy(f.pos); f.mesh.scale.setScalar(1+.25*Math.sin(t*31)); f.mesh.children[1]?.scale.setScalar(2.6); continue; } f.mesh.position.lerpVectors(f.old||f.pos,f.pos,alpha); f.mesh.lookAt(f.mesh.position.clone().sub(f.vel)); if(f.kind==='rocket') f.mesh.lookAt(f.mesh.position.clone().sub(f.vel)); }
}
// ---- beams
let beam, dot;
function drawBeam(){
  if(!beam){ beam=new T.Mesh(new T.BoxGeometry(1,1,1),new T.MeshBasicMaterial({color:0xff3b30,transparent:true,opacity:.55,depthWrite:false,fog:false})); dot=new T.Sprite(new T.SpriteMaterial({map:tex.flash,color:0xff3b30,transparent:true,depthWrite:false,fog:false,blending:T.AdditiveBlending})); world.add(beam,dot); }
  const on=gun.has('laser')&&me.lamp&&!me.reload&&me.draw<=0&&!(gun.scope&&me.aim>.92&&cam.first); beam.visible=dot.visible=on; me.laser=null; if(!on) return;
  const e=eye(), d=sightLine(), h=cast(e,d,128), end=h?h.point:e.clone().addScaledVector(d,128), a=muzzleWorld(), len=Math.min(8,a.distanceTo(end)), v=end.clone().sub(a).normalize();
  beam.position.copy(a).addScaledVector(v,len/2); beam.scale.set(.012,.012,len); beam.lookAt(end); dot.position.copy(end).addScaledVector(d,-.05); const l=e.distanceTo(end); me.laser=h?h.t:null;
  const near=!gun.has('dot')||l<=gun.range; dot.scale.setScalar((near?.14:.07)*Math.max(1,l/9)); dot.material.opacity=near?1:.45; dot.visible=!!h;
}
// ---- cameras (3.2, 3.5)
function wantsFirst(){
  if(server.viewRule==='first_person_only') return true; if(me.view==='first') return true;
  return me.aiming&&(gun.scope||server.viewRule==='first_person_aim')&&!me.reload;
}
function lookCamera(alpha,t,dt){
  cam.first=wantsFirst(); const at=me.seat?eye():me.post?eye():eye(me.old.clone().lerp(me.pos,alpha)); if(me.seat==='gunner'||me.post) at.y+=.12;
  const k=kickNow(t), s=swayNow(t), sh=shoulderIn()&&!cam.first&&server.viewRule!=='no_shoulder'; cam.in=clamp(cam.in+(sh?dt:-dt)/.15);
  const roll=t-rec.shakeAt<rec.shakeLen?rec.shake*(1-(t-rec.shakeAt)/rec.shakeLen)**2*Math.sin(t*60)*.6*rad:0;
  if(sh){ if(!cam.was){ cam.yaw=me.yaw; cam.pitch=me.pitch; } } cam.was=sh;
  if(!sh){ cam.yaw=me.yaw; cam.pitch=me.pitch; }
  const yaw=cam.yaw+(s[1]-k[1]*(sh?.7:1))*rad, pitch=clamp(cam.pitch+(k[0]*(sh?.7:1)+s[0])*rad,-1.55,1.55), d=dirOf(yaw,pitch), c=V();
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
  let zoom=1; if(cam.first) zoom=mix(1,gun.zoom,ease(me.aim)); else{ zoom=mix(1,1.1,me.aim); zoom*=mix(1,1/.9,cam.in); }
  if(gun.scope&&cam.first) zoom=me.aim>.92?gun.zoom:1; const fov=2*Math.atan(Math.tan(35*rad)/zoom)/rad; if(Math.abs(camera.fov-fov)>.01){ camera.fov=fov; camera.updateProjectionMatrix(); } camera.updateMatrixWorld(true);
}
me.side=1;
// 8 short rays from the head to the camera point: in at once, out slowly
function freeWay(from,d,l){
  let best=l; const side=V(-d.z,0,d.x).normalize(), up=side.clone().cross(d);
  for(let i=0;i<8;i++){ const o=from.clone().addScaledVector(side,(i&1?.1:-.1)).addScaledVector(up,(i&2?.1:-.1)).addScaledVector(d,(i&4?.1:0)); const h=castBlocks(o,d,l); if(h) best=Math.min(best,Math.max(.2,h.t-.15)); }
  cam.free=best<(cam.free??l)?best:mix(cam.free??l,best,.15); return Math.min(l,cam.free);
}
function drawWorld(alpha,t,dt){
  world.updateMatrixWorld(); lookCamera(alpha,t,dt); poseAll(alpha,t);
  if(gun.def.spin){ gun.turnAngle=(gun.turnAngle||0)+gun.spin*dt*28; }
  meBody.visible=!cam.first; if(me.view==='front'||!cam.first) drawThird(alpha,t); else drawFirst(t,dt); drawBeam();
  const dark=night?1:0; light.uDark.value=dark; const nv=gun.scope?.m.night&&cam.first&&me.aim>.92; light.uNight.value=nv&&night?1:0;
  world.background.set(nv&&night?0x03170a:night?0x070b16:0x9cc6ef); world.fog.color.set(nv&&night?0x03170a:night?0x070b16:0xb8d3ee);
  light.uTorch.value=gun.has('torch')&&me.lamp&&!me.reload?1:0; light.uTorchPos.value.copy(eye()).applyMatrix4(camera.matrixWorldInverse); light.uTorchDir.value.copy(sightLine()).transformDirection(camera.matrixWorldInverse);
  renderer.clear(); renderer.render(world,camera);
  if(cam.first){ const keep=light.uTorch.value; light.uTorch.value=0; light.uNight.value=0; light.uDark.value=dark*.6; renderer.clearDepth(); handCam.aspect=camera.aspect; handCam.updateProjectionMatrix(); renderer.render(hands,handCam); light.uTorch.value=keep; }
}
// ---- pictures of guns and parts for the hotbar and the swap screen, drawn from the same models
const iconCanvas=document.createElement('canvas'); let iconRender; const iconModels={}, iconCache={};
function picture(def,g,w,h,{only,angle=0,pad=1.08}={}){
  iconRender??=new T.WebGLRenderer({canvas:iconCanvas,alpha:true,antialias:false,preserveDrawingBuffer:true}); iconRender.setSize(w,h,false); iconRender.setClearColor(0,0);
  const m=iconModels[def.id]??=makeGun(def), s=new T.Scene(); m.rotation.set(0,0,0); s.add(m); const hold=light.uDark.value; light.uDark.value=0; light.uNight.value=0; light.uTorch.value=0;
  dress(m,g,{down:false}); if(def.id==='m134'){ m.parts.mountedRod.visible=g.fitted.has('mount'); }
  if(only&&!m.standin) for(const [n,p] of Object.entries(m.parts)) p.visible=only.includes(n);
  m.updateMatrixWorld(true); const box=new T.Box3(); m.traverseVisible(o=>{ if(o.isMesh&&o.visible) box.expandByObject(o); }); const c=box.getCenter(V()), z=box.getSize(V());
  const q=Math.max(z.z/w,z.y/h)*pad, cm=new T.OrthographicCamera(-w*q/2,w*q/2,h*q/2,-h*q/2,.01,50); cm.position.copy(c).add(V(10,0,0)); cm.up.set(0,1,0); cm.lookAt(c); iconRender.render(s,cm); light.uDark.value=hold;
  picture.map=(p)=>{ const v=pt(p,1).project(cm); return [(v.x+1)/2*w,(1-v.y)/2*h]; };
  return iconCanvas;
}
function icon(def,g,size,opts){ const key=def.id+size+(opts?.only||'')+(opts?.only?'':[...g.fitted].sort()+g.paint); return iconCache[key]??=(()=>{ const src=picture(def,g,size[0],size[1],opts), c=document.createElement('canvas'); c.width=size[0]; c.height=size[1]; c.getContext('2d').drawImage(src,0,0); return c; })(); }
