// The "server": 20 ticks a second. Everything that decides a hit, a timer or a value happens here.
const TICK=.05, EPS=1e-6;
let tick=0;
const guns=Object.fromEntries(GUNS.map(d=>[d.id,new Gun(d)]));
let gun=guns.m16;
const me={pos:V(0,0,0),old:V(),vel:V(),yaw:0,pitch:0,ground:true,sneak:false,sprint:false,moving:false,hp:20,hurt:0,
  aim:0,aiming:false,trigger:false,clicks:0,cool:0,draw:0,ready:0,reload:null,clearing:null,burst:null,still:0,bipod:0,firing:0,lastShot:-1e9,shotAt:-1e9,shots:0,run:0,clickAt:-1e9,paint:null,
  lamp:true,post:null,seat:null,view:'first',shoulder:1,noise:-1e9,noiseSince:-1e9,mark:null,note:null,blur:0,placing:0,sprintEnd:-1e9,point:null};
const rec={peak:[0,0],from:[0,0],at:-1e9,settle:.6,};
const input={f:0,b:0,l:0,r:0,jump:0};
const flying=[], log=[];
const now=()=>tick*TICK;
const say=(text,len=2.4)=>{ me.note={text,until:now()+len}; };
const mark=type=>{ const rank={none:0,shield:1,hit:2,dart:3,taser:3,head:4,kill:5}; if(me.mark&&me.mark.at===tick&&rank[me.mark.type]>rank[type]) return; me.mark={type,at:tick,time:stampNow()}; ({hit:play.hit,head:play.head,kill:play.kill,shield:play.clank,dart:play.dart})[type]?.(); };
const dirOf=(yaw,pitch)=>V(-Math.sin(yaw)*Math.cos(pitch),Math.sin(pitch),-Math.cos(yaw)*Math.cos(pitch));
const anglesTo=(a,b)=>{ const d=b.clone().sub(a); return [Math.atan2(-d.x,-d.z),Math.atan2(d.y,Math.hypot(d.x,d.z))]; };
const wrap=a=>Math.atan2(Math.sin(a),Math.cos(a));
// ---- where the player is
const SEATS={driver:{x:-.57,y:1.14,z:.18,name:'Driver'},passenger:{x:.57,y:1.14,z:.18,name:'Front passenger'},gunner:{x:0,y:1.53,z:1.55,name:'Gunner on the roll bar'}};
const jeepPoint=(x,y,z)=>V(x,y,z).applyAxisAngle(V(0,1,0),jeepBody.rotation.y).add(V(jeep.x,0,jeep.z));
const onGun=()=>gun.def.id==='m134'&&(me.post||me.seat==='gunner');
function eye(at=me.pos){
  if(me.seat){ const s=SEATS[me.seat]; return jeepPoint(s.x,s.y+(me.seat==='gunner'?1.62:1.02),s.z); }
  return V(at.x,at.y+(me.sneak&&!me.post?1.27:1.62),at.z);
}
// Recoil: up in 0.04 s, half back after 0.2 s, still after "settles" (2.8). A share of it stays in the aim (feel.js)
// and the player pulls it down: that is what makes a long burst climb.
function kickNow(t=stampNow()){
  const age=t-rec.at; if(age<0) return rec.from; if(age>rec.settle) return [0,0];
  const p=Math.log(.5)/Math.log(1-.2/rec.settle), down=Math.pow(1-age/rec.settle,p), up=clamp(age/.04);
  return rec.peak.map((v,i)=>mix(rec.from[i],v,up)*down);
}
function addKick(set){
  const k=gun.kick(set), f=feelOf(gun), [up,side]=climbOf(f,me.run), r=()=>1+(Math.random()-.5)*.3, have=kickNow(), full=[k[0]*up*r(),k[1]*side*r()], keep=me.seat?0:f.keep;
  const p0=me.pitch; me.pitch=clamp(me.pitch+full[0]*keep*rad,-1.5,1.5); me.yaw-=full[1]*keep*rad; if(cam.was&&!cam.first){ cam.pitch+=me.pitch-p0; cam.yaw-=full[1]*keep*rad; } vm.wasPitch+=me.pitch-p0; vm.wasYaw-=full[1]*keep*rad;
  rec.from=full.map((v,i)=>have[i]-v*keep); rec.peak=full.map((v,i)=>have[i]+v*(1-keep)); rec.at=stampNow(); rec.settle=gun.def.settle;
}
function swayNow(t){
  const s=gun.scope; if(!s?.m.sway||me.aim<.5||me.bipod>=.4||(me.sneak&&me.still>=1)) return [0,0];
  let a=GUESS.sway.v*(me.sneak?.5:1); if(me.seat==='passenger'&&gun.def.id==='dan') a*=.8;             // 5.1
  return [Math.sin(t*1.3)*a*.6+Math.sin(t*2.9)*a*.4,Math.sin(t*.9+1)*a];
}
// the line from the eye that decides the hit
function sightLine(t=stampNow()){ const k=kickNow(t), s=swayNow(t); return dirOf(me.yaw+(s[1]-k[1])*rad,clamp(me.pitch+(k[0]+s[0])*rad,-1.55,1.55)); }
function handling(){
  const third=me.view!=='first'&&!(gun.scope&&me.aiming), speed=Math.abs(jeep.speed)/1.4;
  const seat=me.seat==='driver'?(jeep.speed?2:1):me.seat==='passenger'?1+.5*speed:1;                  // 8.2
  return {aim:me.aim,moving:me.moving&&!me.seat,sneak:me.sneak,air:!me.ground&&!me.seat,firing:me.firing,mounted:!!onGun(),seat,riding:!!me.seat,bipod:me.bipod>=.4,
    sights:!third&&me.aim>.9&&gun.parts.some(p=>p.slot==='Sight'),shoulder:me.view==='shoulder'&&shoulderIn(),following:!!me.follow};
}
const shoulderIn=()=>me.view==='shoulder'&&(me.aiming||now()-me.lastShot<2);                           // 3.5
// ---- hurt
function hurt(m,amount,{head=false,how='hit',quiet=false}={}){
  if(m.dead||amount<=0) return; if(!m.first&&!m.hits) m.first=tick;
  m.hp-=amount; m.hits+=how==='hit'?1:0; m.hurtAt=tick;
  if(m.hp<=1e-4){
    m.hp=0; m.dead=tick; m.result={hits:m.hits,seconds:(tick-m.first)*TICK,by:gun.def.name,mode:gun.now.name,how};
    if(!m.fall) m.fall=(m.blow||V(0,0,-1)).clone().setY(0).normalize(); m.off=(m.blow||V()).clone().multiplyScalar(how==='hit'?m.blowBy||1:.2).setY(how==='hit'?(m.blowBy||1)*.3:0);
    log.unshift({who:m.name||m.s.name,...m.result}); log.length=Math.min(log.length,8); if(!quiet) mark('kill');
  }else if(!quiet) mark(head?'head':'hit');
}
function hurtMe(amount,why){ me.hp-=amount; addTrauma(clamp(amount/26,.12,.6)); me.hurt=tick; play.hurt(); if(me.hp<=0){ me.hp=20; say('You would be dead: '+why+'. Health is full again (mockup only)',3); } }
// the push that a hit gives the picture of a body: a flinch along the shot, and the way it falls
function flinch(m,d,power,by=1){ m.blow=d.clone(); m.blowBy=by; const size=(m instanceof Dino?.05/Math.max(1,m.tall*.45):.17)*power; push(m.jx,clamp(d.x*size,-.6,.6),3.1,.42); push(m.jz,clamp(d.z*size,-.6,.6),3.1,.42); }
const guarded=(m,d)=>!!m.guard&&dirOf(m.yaw,0).dot(d)<0;         // a raised vanilla shield, from the front
const oneHit=(m,dmg,kind,opt={})=>m instanceof Dino?dinoHit(gun,m.s,{dmg,kind,...opt}):playerHit(gun,m.armourData,{dmg,kind,...opt});
// ---- blocks (2.6)
const brokenThisTick={at:-1,n:0};
function hurtBlock(b,amount){
  const info=BLOCKS[b.type], wire=b.type==='wire';
  if(info.need===Infinity||(wire?!server.fences:server.blocks==='off'||(server.blocks==='fragile'&&info.cls!=='fragile'))) return;
  if(now()-b.last>20) b.hurt=0; b.hurt+=amount; b.last=now(); if(b.hurt>=info.need) breakBlock(b); else wire?drawWire(b):drawBlocks();
}
function breakBlock(b){
  if(brokenThisTick.at!==tick){ brokenThisTick.at=tick; brokenThisTick.n=0; } if(brokenThisTick.n++>=8) return;
  if(b.type==='wire'){ b.broken=true; drawWire(b); sparks(V(b.x+.5,b.y+.6,b.z),6,0x9fdcff); say('Fence wire cut: broken-wire state. A spool repairs it'); play.zap(); return; }
  blocks.delete(key3(b.x,b.y,b.z)); drawBlocks(); const mid=V(b.x+.5,b.y+.5,b.z+.5), c=PALETTE[b.type]; for(let i=0;i<3;i++) bits(mid.clone().add(V(rnd(.35),rnd(.35),rnd(.35))),c,7,{speed:2.4,size:.11,life:1.1}); dust(mid,c[0],4,V(0,1,0),.4); hear({glass:'glass',planks:'wood'}[b.type]||'dust',{at:mid,vol:.9});
}
// ---- one shot
function reachOf(){ return gun.def.at?Math.max(.4,(gun.def.at.grip[2]-gun.def.at.muzzle[2])/16*.6):gun.def.box?gun.def.box[2]*.7:.6; }
const lethal=g=>!!g.def.kind&&!g.heavyDart&&g.now.gl!=='stun';
function blockedBarrel(){ const e=eye(), d=sightLine(); return !!solidBetween(e,e.clone().addScaledVector(d,onGun()?1:reachOf()))&&!me.seat; }
function shotWay(set){                                          // even over the disc of the cone
  const d=sightLine(), half=gun.spread(set)*rad, a=Math.random()*tau, r=Math.tan(half)*Math.sqrt(Math.random());
  const side=V(-d.z,0,d.x).normalize(), up=side.clone().cross(d); return d.addScaledVector(side,Math.cos(a)*r).addScaledVector(up,Math.sin(a)*r).normalize();
}
function rays(n,set,{dmg,range,kind,def=gun.def,by}){
  const e=eye(), sum=new Map(), from=muzzleWorld(), ends=[], f=feelOf(gun), big=kind==='heavy'?3:kind==='pellets'?.8:def.big>=1.5?1.8:def.dmg>=7?1.4:1;
  for(let i=0;i<n;i++){
    const d=shotWay(set); let o=e.clone(), left=range, share=1, skip=null, gone=0;
    for(let pass=0;pass<2;pass++){
      const h=cast(o,d,left,{skip}); if(pass===0) ends.push(h?h.point:e.clone().addScaledVector(d,range));
      if(!h) break; const dist=gone+h.t, amount=dmg/n*fallOff(def,range,dist)*share;
      if(h.kind==='dummy'||h.kind==='dino'){
        if(guarded(h.obj,d)){ sparks(h.point,3,0xffd070,d.clone().negate()); mark('shield'); flinch(h.obj,d,.3); break; }
        const s=sum.get(h.obj)||{amount:0,head:0,n:0,d}; const head=h.head&&kind!=='pellets';
        s.amount+=amount*(head?HEADSHOT:1); s.head+=head?1:0; s.n++; sum.set(h.obj,s); if(i<5) hitBody(h.point,d,h.kind==='dino',big);
        // 2.3: the Big Boar passes through the first small target and hits what is behind it for half
        if(kind==='heavy'&&!(h.obj.s?.giant)&&pass===0){ o=h.point.clone().addScaledVector(d,1.2); left=range-dist-1.2; gone=dist+1.2; share=.5; skip=h.obj; continue; }
      }else if(h.kind==='ground'||h.obj){ if(i<6) impact(h.point,d,h,big); if(h.obj) hurtBlock(h.obj,amount*presetX()); landNoise(h.point); }
      break;
    }
  }
  for(const [m,s] of sum){
    const alt=by?{by:m.s?.giant?by.big:by.small,plain:true}:{}; flinch(m,s.d,(f.flinch||1)*(kind==='pellets'?s.n/n*1.4:1),f.throw);
    hurt(m,oneHit(m,s.amount,kind,alt),{head:s.head>0}); if(m instanceof Dino) react(m,m.hp<m.max*.3?'hard':seen(m)?'hit':'unseen',me.pos);
    if(kind==='pellets'||kind==='heavy') shove(m,kind==='pellets');
  }
  return {from,ends};
}
// the streaks of light: every 3rd round, each shot of the Big Boar, each pellet, two of three rounds of the M134
function trails({from,ends},kind){
  const d=gun.def; if(kind==='pellets'){ ends.forEach(p=>tracer(from,p,{size:.014,len:1.5,speed:190,opacity:.62,color:0xffc890})); return; }
  if(d.heavy) tracer(from,ends[0],{size:.05,len:12,speed:260,color:0xfff0c8}); else if(d.perTick?me.shots%3!==0:me.shots%3===0) tracer(from,ends[0],{size:d.perTick?.028:.022,len:d.perTick?6:4.5});
}
function shove(m,shot){ if(m.s?.giant) return; const far=m instanceof Dino?.6:.4, d=m.pos.clone().sub(me.pos).setY(0).normalize(); m.push.addScaledVector(d,shot?far:far); }   // 5.7
const seen=m=>m.pos.distanceTo(me.pos)<GUESS.flareLure.v;
let landAt=-1e9;
function landNoise(p){ if(now()-landAt<1) return; landAt=now(); for(const a of dinos) if(!a.dead&&!a.asleep&&a.pos.distanceTo(p)<=HEAR.land*(a.speed>0?HEAR.run:1)) react(a,'quiet',p); }
function noise(range){                                          // one noise for each shooter each second (6.4)
  if(now()-me.noise<1-EPS) return; if(now()-me.noise>GUESS.ongoing.v) me.noiseSince=now(); me.noise=now();
  const loud=range>32; if(showTest) ring(me.pos,range,loud?0xff8c42:0x6fd08c,2.2,{wave:true,width:Math.max(.25,range*.006)}); hearing={range,at:now(),pos:eye().clone(),who:[]};
  for(const a of dinos){ if(a.dead) continue; const d=a.pos.distanceTo(me.pos), r=range*(a.asleep?HEAR.asleep:a.speed>a.s.walk*1.2?HEAR.run:1); const hears=d<=r; hearing.who.push([a,hears]); if(!hears||a.asleep) continue;
    react(a,!loud?'quiet':now()-me.noiseSince>=GUESS.ongoing.v?'ongoing':d<=GUESS.nearShot.v?'near':'far',me.pos); }
}
let hearing=null;
function wear(rounds){
  if(!server.wear||clean()||gun.def.once) return; gun.wearCount+=rounds;
  while(gun.wearCount>=gun.def.wear){ gun.wearCount-=gun.def.wear; const l=level(gun,'unbreaking'); if(l&&Math.random()<l/(l+1)) continue; if(gun.durability>0){ gun.durability=Math.max(0,gun.durability-1/gun.def.dur); if(gun.durability<1/gun.def.dur/2) gun.durability=0; if(!gun.durability) gun.drawJam(); } }
}
// 2.12: at zero the server knows the shot that will jam
function jams(units=1){
  if(gun.worn!==2||!server.jams||gun.def.once||gun.now.gl) return false; if(gun.untilJam<=0) gun.drawJam();
  gun.untilJam-=units; if(gun.untilJam>0) return false;
  if(gun.def.touch){ gun.drawJam(); say('Fizzle: no shock. Jab again'); me.cool=gun.def.gap; return true; }
  gun.jammed=true; gun.spin=0; me.burst=null; gun.def.air?play.hiss():play.clunk(); me.jerk=stampNow(); knock(-.01,.03,-4); return true;
}
function fire(){
  const g=gun, d=g.def, set=handling(), m=g.now;
  if(m.gl) return launch();
  if(d.touch) return jab();
  if(jams(d.perTick||1)) return false;
  let n=1;
  if(d.perTick){ n=Math.min(d.perTick,g.rounds); g.use(n); }
  else if(g.heavyDart){ g.use(1); }
  else if(m.id==='both'){ n=g.rounds; g.use(n); }
  else g.use(1);
  me.run=now()-me.lastShot<Math.max(.4,(m.gap||d.gap)*TICK*1.35)?me.run+1:d.gap?0:me.run+1; me.shots++; me.lastShot=now(); wear(d.perTick?n:m.id==='both'?n:1); g.spent=1;
  const proj=g.heavyDart?{kind:'dart',g:HEAVY.g,dose:HEAVY.dose}:d.proj;
  let way=null; if(proj){ for(let i=0;i<n;i++) throwIt(proj,set,i); if(g.heavyDart) g.gas=Math.max(0,g.gas-HEAVY.gasShot); }
  else way=rays(d.pellets||n,set,{dmg:d.dmg*(d.perTick?n:1),range:g.range,kind:d.kind});
  if(!m.burst||!me.burst||me.burst.first) shotLook(g,set); if(way) trails(way,d.kind); addKick(set); noise(g.heardAt); if(d.id==='at4') afterRocket();
  return true;
}
// Everything that you see and hear of one shot, at its own time. A burst and the M134 fire between two ticks (2.11).
function shotLook(g,set){
  const d=g.def, burst=g.now.burst, times=d.perTick?[0,.025]:burst?burst.slice(0,Math.min(burst.length,g.loaded+1)).map(t=>t*TICK):[0], size=clamp(g.kick(set)[0]/Math.max(.1,(g.now.kick||d.kick)[0]),.35,1.15);
  times.forEach((t,i)=>t?cue(t,()=>{ if(gun===g) oneLook(g,size,i); },'shot'):oneLook(g,size,i));
}
function oneLook(g,size=1,i=0){
  const d=g.def, f=feelOf(g), quiet=g.has('quiet'), model=modelOf(d), way=sightLine(), scoped=cam.first&&g.scope&&me.aim>.92; if(!d.perTick||i===0) play.shot(g); me.shotAt=stampNow(); kickView(f,me.aim,size,g.now.burst?i:0);
  if(f.flash&&!quiet&&!g.heavyDart&&!g.now.gl&&d.id!=='rod'){ if(scoped) flashAt(eye().addScaledVector(way,1.6).add(V(0,-.42,0)),f.flash[0]*.5); else if(model.parent) muzzleFlash(model,muzzleOf(g),f.flash,modelScale(model)); }
  if(g.now.gl) flashAt(muzzleWorld(),.3);
  const at=scoped?eye().addScaledVector(way,1.8).add(V(0,-.4,0)):muzzleWorld(), n=quiet?2:f.smoke; if(n) wisp(at,way,n,{size:quiet?.07:d.air?.09:.08+f.shake*.22,color:d.air?0xf4faff:0xe2e0dc,speed:d.air?2.6:1.2+f.shake*2.4,life:d.air?.45:.6+f.shake*1.3,rise:.3+f.shake*.8});
  if(d.air&&!g.heavyDart&&i===0) wisp(gunPoint('load'),rightOf(),1,{size:.05,color:0xe4ecef,speed:.7,life:.35});
  if(f.dust) for(let k=0;k<18;k++){ const a=k/18*tau; sprite('big_smoke',V(me.pos.x+Math.cos(a)*.8,.12,me.pos.z+Math.sin(a)*.8),.32,.7+Math.random()*.5,{color:0xb3a58e,grow:2,drag:3,opacity:.5,v:V(Math.cos(a),.12,Math.sin(a)).multiplyScalar(3.4)}); }
  const c=CYCLE[d.id], semi=g.now.id==='semi', eject=(kind,power)=>casing(gunPoint('eject'),rightOf(),kind,power);
  if(['m16','sg','paratus'].includes(d.id)&&!g.now.gl) cue(.026,()=>eject('rifle'),'shot'); else if(d.id==='m134') eject('rifle',.8); else if(semi) cue(.03,()=>eject('shell',1.2),'shot');
  else if(c){ const lever=d.id==='marlin'; cue(c.out[0],()=>{ hear(lever?'leverOut':'pumpBack',{vol:d.id==='uts'?1.1:1}); knock(0,.02); },'cycle'); cue(c.out[1]-.03,()=>eject(lever?'heavy':'shell'),'cycle'); cue(c.in[0]+.02,()=>{ hear(lever?'leverIn':'pumpFwd',{vol:1.1}); },'cycle'); cue(c.in[1],()=>knock(.012,-.03,3),'cycle'); }
}
const rightOf=()=>{ const d=sightLine(); return V(-d.z,0,d.x).normalize(); };
// ---- taser and rod (5.4, 5.5, 6.2, 6.3)
function stunFor(m,table){
  const list=m.repeat=m.repeat.filter(t=>now()-t<60), animal=m instanceof Dino;
  if(!animal&&m.immune>now()) return 0;
  const size=animal?m.size:'player'; let t=table[size]*(animal?ENCHANTS.hold.v[level(gun,'hold')]:1)*(gun.worn===2&&!gun.now.gl?.5:1);
  if(animal){ t=Math.max(1,t*REPEAT[Math.min(3,list.length)]); list.push(now()); }
  return t;
}
function stun(m){
  const was=m.stun>0, t=stunFor(m,STUN); if(!t){ mark('none'); say('No stun: a player is safe for 5 s after one'); return; }
  m.stun=Math.max(m.stun,t); m.immune=now()+t+5; m.shocked=1; if(!was) hurt(m,1*presetX(),{how:'stun'}); mark('taser'); play.zap(m.pos); if(m instanceof Dino) m.act=null; else m.stunText=t;
  say(`Stunned for ${t.toFixed(1)} s`);
}
function jab(){
  if(jams()) return true; const e=eye(), d=sightLine(), h=cast(e,d,gun.def.range,{grow:.1}); me.jab=now(); me.run++; gun.use(1); gun.rest=0; me.lastShot=now(); me.shotAt=stampNow(); noise(gun.heardAt); play.shot(gun); kickView(FEEL.rod,0);
  const touch=h&&(h.kind==='dummy'||h.kind==='dino'); if(touch&&guarded(h.obj,d)){ mark('shield'); sparks(h.point,6,0x9fdcff,d.clone().negate()); return true; }
  cue(.09,()=>{ const tip=muzzleWorld(), end=h?h.point:tip.clone().addScaledVector(d,.35); if(modelOf(gun.def).parent&&gun.def.id==='rod') muzzleFlash(modelOf(gun.def),muzzleOf(gun),FEEL.rod.flash,modelScale(modelOf(gun.def))); for(let i=0;i<(h?5:2);i++) bolt(tip,end.clone().add(V(rnd(.12),rnd(.12),rnd(.12))),{jump:.07,width:.014,life:.12}); sparks(end,h?16:5,0xbfe8ff,h?d.clone().negate():undefined); if(h) addTrauma(.18); },'shot');
  if(touch){ flinch(h.obj,d,FEEL.rod.flinch); stun(h.obj); h.obj.crack=.1; wear(1); } else mark('none'); return true;
}
// ---- things that fly (2.4)
function throwIt(p,set,i=0){
  const g=gun, d=shotWay(set); if(i) d.applyAxisAngle(V(0,1,0),.012);
  const o={kind:p.kind,pos:eye(),old:null,vel:d.multiplyScalar(p.speed??g.speed),g:p.g,range:p.range??g.range,arm:p.arm||0,thump:p.thump,far:0,age:0,gun:g,dose:p.kind==='dart'?doseOf(g,p.dose||1):0,fast:g.def.fast,weak:g.worn===2,start:muzzleWorld()}; o.shift=o.start.clone().sub(o.pos);
  o.old=o.pos.clone(); o.mesh=flyShape(p.kind); o.mesh.userData.extra=1; world.add(o.mesh); flying.push(o);
  const own=flying.filter(f=>f.kind!=='burning'); if(own.length>4) endFly(own[0]);                        // at most 4 for each player
}
// The taser round is the model's own Cartridge with its two Needle groups, turning about its middle
function taserRound(){ const src=BAKED.guns.acutaserrifle, own={...src,parts:src.parts.filter(p=>p[0]==='Cartridge'||p[0]==='Needle')}, mid=(taserRound.mid??=boundsOf(own).getCenter(V())).multiplyScalar(1), g=new T.Group(), b=build(own); b.position.copy(mid).multiplyScalar(-1/16); g.add(b); g.traverse(q=>q.userData.extra=1); return g; }
function flyShape(kind){
  if(kind==='rocket'){ const m=build({...BAKED.guns.at4,parts:BAKED.guns.at4.parts.filter(p=>p[0]==='rocket')},{pivots:{rocket:V(8,9.25,-11.5)}}); m.parts.rocket.position.set(0,0,0); m.add(flyGlow(0xffb060,1.1,.45)); return m; }
  if(kind==='taser'){ const m=taserRound(); m.add(flyGlow(0x8fd0ff,.42)); return m; }
  const g=new T.Group(), part=(w,h,l,c,z=0)=>{ const m=new T.Mesh(boxOf(1,1,1),plainMat(c)); m.scale.set(w,h,l); m.position.z=z; m.userData.extra=1; g.add(m); };
  if(kind==='dart'){ part(.045,.045,.26,0xd8dde2); part(.1,.1,.11,0xe04a7a,.16); part(.016,.016,.12,0xeef2f5,-.18); }
  else if(kind==='he'||kind==='stun'){ part(.15,.15,.22,kind==='he'?0x5b6b3a:0x4a78b0); part(.12,.12,.09,0xc9a94a,.14); }
  else if(kind==='flare'){ part(.12,.12,.12,0xff5a4a); g.add(flyGlow(0xff5038,2.1),flyGlow(0xffe0d0,.7)); g.bright=1; }
  else if(kind==='net'){ const n=netShape(1); n.rotation.x=Math.PI/2; n.scale.setScalar(.15); g.add(n); g.net=n; }
  return g;
}
function flyGlow(color,size,z=0){ const key=color+'g', m=flyGlow[key]??=new T.SpriteMaterial({map:tex.flash,color,transparent:true,depthWrite:false,fog:false,blending:T.AdditiveBlending}), s=new T.Sprite(m); s.scale.setScalar(size); s.position.z=z; s.userData.extra=1; s.big=size; return s; }
function endFly(f){ f.mesh.removeFromParent(); const i=flying.indexOf(f); if(i>=0) flying.splice(i,1); }
function tickFlying(){
  for(const f of [...flying]){
    f.age++; f.old.copy(f.pos);
    if(f.kind==='burning'){ if(f.age%2===0) sprite('big_smoke',f.pos.clone().add(V(rnd(.1),.25,rnd(.1))),.42,2.2,{color:pick([0xe0a8a0,0xc8c0c0,0xb08a86]),grow:2.2,drag:.6,opacity:.7,spin:rnd(.8),v:V(rnd(.3),1.6+Math.random(),rnd(.3))}); if(f.age%3===0) sparks(f.pos,2,0xff9a80,V(0,.5,0)); if(f.age>f.life*20){ hear('fizzle',{at:f.pos}); endFly(f); } else if(f.age%10===0) flareTalk(f); continue; }
    let len=f.vel.length(); const d=f.vel.clone().divideScalar(len), left=f.range-f.far; const over=len>=left; len=Math.min(len,Math.max(.01,left));
    if(f.foe){ const plate=plateHit(f.pos,d,len), body=boxHit(f.pos,d,...playerBox(me.seat?eye().setY(eye().y-1.62):me.pos),len); if(plate!==null&&plate<=(body??99)){ const p=f.pos.clone().addScaledVector(d,plate); endFly(f); foeTest.stopped++; me.clang=now(); play.clank(); sparks(p,12,0x9fdcff); taserFalls(p,d); continue; } if(body!==null){ endFly(f); foeTest.through++; me.blur=Math.max(me.blur,STUN.player); addTrauma(.7); play.zap(); say('A taser round: stunned for 1.5 s'); continue; } }
    const h=cast(f.pos,d,len,{grow:f.kind==='net'&&f.far>=f.arm?GUESS.netReach.v*.5:.05,skip:f.foe});
    if(h){ f.far+=h.t; f.pos.copy(h.point); land(f,h,d); continue; }
    f.pos.addScaledVector(d,len); f.far+=len; f.vel.y-=f.g;
    if(f.kind==='taser') sprite('flash',f.pos,.16,.12,{color:0x8fd0ff,add:1});
    if(over&&f.kind==='taser'){ f.spent=1; f.range=Infinity; f.vel.multiplyScalar(.28); f.g=.05; mark('none'); if(!f.foe) say('Taser round: spent after 16 blocks'); continue; }
    if(over&&f.kind!=='flare'){ endFly(f); say(({dart:'The dart',net:'The net',rocket:'The rocket',he:'The grenade',stun:'The grenade'})[f.kind]+` reached its range of ${Math.round(f.range)} blocks`); }
  }
}
// drawn once a frame: trails do not wait for a tick
function flyTrails(dt){
  for(const f of flying){ if(f.kind==='burning') continue; const p=f.mesh.position; f.dust=(f.dust||0)+dt; const each=f.kind==='rocket'?.012:f.kind==='flare'?.02:f.kind==='he'||f.kind==='stun'?.03:9; for(let n=0;f.dust>each&&n<4;n++){ f.dust-=each;
      if(f.kind==='rocket'){ const b=f.vel.clone().normalize().multiplyScalar(-.7-Math.random()*1.6); const near=clamp(p.distanceTo(camera.position)/9); if(near>.3) sprite('big_smoke',p.clone().add(b),.16+near*.26,.5+near*1.4,{color:pick([0xf4f0e8,0xe0dbd2,0xc8c4bc]),grow:1.2+near*1.4,drag:1.2,opacity:.25+near*.5,spin:rnd(1),v:V(rnd(.5),.25+rnd(.3),rnd(.5))}); if(n<2) sprite('flash',p.clone().add(b.multiplyScalar(.5)),.5,.07,{color:0xffb060,add:1}); }
      else if(f.kind==='flare'){ sprite('big_smoke',p,.2,1.1,{color:0xd8b0a8,grow:2,drag:1,opacity:.6,v:V(rnd(.2),.3,rnd(.2))}); sparks(p,1,0xff8a70); } else sprite('smoke',p,.16,.5,{color:0xc8c8c4,grow:1.6,opacity:.6}); } }
  for(const m of [...dummies,...dinos]){ if(m.stun>0&&m.shocked&&!m.dead){ m.crack=(m.crack||0)-dt; if(m.crack<=0){ m.crack=.1; shockBody(m,m instanceof Dino&&m.tall>3?4:2); hear('crackle',{vol:.5,at:m.pos,gap:.13}); } } else m.crack=0; }
}
// A round that hit a shield, a plate or the end of its charge: falls and sparks out
function taserFalls(p,d){ const m=taserRound(); m.position.copy(p).addScaledVector(d,-.12); m.lookAt(m.position.clone().sub(d)); let v=-1.5, n=0; add(m,1.6,(t,dt)=>{ v+=18*dt; m.position.y=Math.max(.06,m.position.y-v*dt*.5); m.rotation.z+=dt*5*(m.position.y>.07?1:0); n+=dt; if(t<TASER.spentSparks/1.6&&n>.09){ n=0; sparks(m.position,2,0x9fdcff); } }); }
function land(f,h,d){
  const m=h.obj, living=h.kind==='dummy'||h.kind==='dino', armed=f.far>=f.arm;
  if(living&&guarded(m,d)&&['dart','net','taser'].includes(f.kind)){ endFly(f); mark('shield'); flinch(m,d,.4); if(f.kind==='taser'){ sparks(h.point,10,0x9fdcff,d.clone().negate()); taserFalls(h.point,d); } return; }
  if(f.kind==='taser'){ endFly(f); if(f.spent){ taserFalls(h.point,d); return; } const round=taserRound(); round.position.copy(h.point); round.lookAt(h.point.clone().sub(d));
    if(living){ round.position.addScaledVector(d,-.06); world.add(round); m.body.updateMatrixWorld(true); m.body.attach(round); m.rounds=m.rounds||[]; hear('stick',{at:h.point}); flinch(m,d,1.5); sprite('flash',h.point,2.2,.1,{color:0x9fdcff,add:1}); sparks(h.point,16,0xcfeeff,d.clone().negate()); bits(h.point,[0x9fdcff,0xffffff],4,{n:d.clone().negate(),size:.03}); stun(m); if(m.stun>0) m.rounds.push(round); else{ round.removeFromParent(); taserFalls(h.point,d); } }
    else{ mark('none'); hear('stick',{at:h.point,vol:.6}); let n=0; const o=add(round,TASER.missSparks,(t,dt)=>{ n+=dt; if(n>.09){ n=0; sparks(h.point,2,0x9fdcff,d.clone().negate().multiplyScalar(.3)); bolt(h.point,h.point.clone().add(V(rnd(.3),Math.random()*.25,rnd(.3))),{jump:.05,width:.012}); if(Math.random()<.4) hear('crackle',{vol:.35,at:h.point,gap:.1}); } }); o.kind='taserMiss'; cueFx(TASER.missSparks,()=>hear('fizzle',{at:h.point,vol:.7})); landNoise(h.point); }
    return; }
  if(f.kind==='dart'){ endFly(f); if(living) dose(m,f,h,d); else{ mark('none'); stickDart(f.mesh,h.point,d); dust(h.point); hear('stick',{at:h.point,vol:.6}); landNoise(h.point); } return; }
  if(f.kind==='net'){ endFly(f); if(!armed){ mark('none'); say('The net had not opened yet: it needs 2 blocks'); return; } netOn(m,living,f,h); return; }
  if(f.kind==='flare'){ sparks(h.point,14,0xff9070,V(0,1.4,0)); sprite('flash',h.point,3,.14,{color:0xff5a40,add:1}); if(living){ flinch(m,d,1.2,2); hurt(m,oneHit(m,2,'bullet',{plain:true,by:1}),{how:'hit'}); m.burn=3; if(m instanceof Dino) react(m,'hit',me.pos); } f.kind='burning'; f.life=f.weak?5:10; f.age=0; f.pos.y=Math.max(.1,h.point.y+.08); if(living) f.pos.y=.1; f.vel.set(0,0,0); flareTalk(f); hear('burn',{at:f.pos}); return; }
  endFly(f);
  if(f.kind==='rocket'){ if(!armed){ play.clank(); sparks(h.point,8); dust(h.point); if(living) hurt(m,BLAST.rocket.early); else if(m) hurtBlock(m,BLAST.rocket.early); say(`Not armed: ${f.far.toFixed(1)} of 10 blocks. It only hits for 6`); return; } return explode(h.point,'rocket',living?m:null); }
  if(f.kind==='he'){ if(!armed){ if(living) hurt(m,BLAST.he.early); say(`Not armed: ${f.far.toFixed(1)} of 8 blocks. It only thumps for 2`); play.clunk(); return; } return explode(h.point,'he',living?m:null); }
  if(f.kind==='stun'){ if(!armed){ say(`Not armed: ${f.far.toFixed(1)} of 4 blocks`); play.clunk(); return; } ring(h.point,3,0x7fd0ff,.8); ring(h.point,3,0xcfeeff,.25,{wave:true}); sprite('flash',h.point,4,.1,{color:0x9fdcff,add:1}); sparks(h.point,26,0x9fdcff,V(0,1,0)); for(let i=0;i<9;i++) bolt(h.point.clone().add(V(0,.2,0)),h.point.clone().add(V(rnd(2.4),.2+Math.random()*1.4,rnd(2.4))),{life:.22,jump:.3,width:.03}); play.zap(h.point); noiseAt(h.point,64); for(const t of [...dummies,...dinos]) if(!t.dead&&gapTo(t,h.point)<=BLAST.stun.radius) stun(t); }
}
const gapTo=(m,p)=>{ if(m instanceof Dino){ const w=m.wide,q=p.clone().sub(m.pos).applyAxisAngle(V(0,1,0),-m.yaw); return Math.hypot(Math.max(0,Math.abs(q.x)-w),Math.max(0,q.y-m.tall),Math.max(0,Math.abs(q.z)-m.reach*.6)); } const [lo,hi]=playerBox(m.pos); return p.clone().clamp(lo,hi).distanceTo(p); };
function noiseAt(p,range){ for(const a of dinos) if(!a.dead&&!a.asleep&&a.pos.distanceTo(p)<=range) react(a,a.pos.distanceTo(p)<=32?'blast':'far',p); }
function explode(p,kind,direct){                                // 2.7: one hit for each target
  const b=BLAST[kind], near=p.distanceTo(eye()); boom(p,b.radius); play.boom(p,b.radius>4.5); addTrauma(clamp(1.15-near/(b.radius>4.5?46:34))); push(vm.fov,-2.5*clamp(1-near/24),5,.75); noiseAt(p,128);
  for(const m of [...dummies,...foes,...dinos]){
    if(m.dead) continue; const by=m instanceof Dino?1.5:1, out=m.pos.clone().sub(p).setY(0).normalize(), hard=clamp(1-gapTo(m,p)/b.radius); if(hard>0) flinch(m,out,1+hard*3,4+hard*11);
    if(m===direct){ hurt(m,oneHit(m,b.direct,'direct',{plain:true,by})); if(m instanceof Dino) react(m,'hit',me.pos); continue; }
    const d=gapTo(m,p); if(d>=b.radius) continue; const mid=m.pos.clone().add(V(0,m instanceof Dino?m.tall/2:.9,0)), back=p.clone().addScaledVector(mid.clone().sub(p).normalize(),.15);
    if(solidBetween(back,mid)) continue; hurt(m,oneHit(m,b.centre*(1-d/b.radius),'blast',{plain:true,by}));
  }
  const own=p.clone().clamp(...playerBox(me.pos)).distanceTo(p);
  if(own<b.radius&&!me.seat){ let x=b.centre*(1-own/b.radius); if(shieldUp()&&inFront(p)) x*=1-SHIELD.blast[onGun()?1:0]; hurtMe(x,'your own blast'); }
  if(server.blocks!=='off') for(const q of [...blocks.values()]){ const c=V(q.x+.5,q.y+.5,q.z+.5), d=c.distanceTo(p), cls=BLOCKS[q.type].cls; const r=cls==='never'?0:cls==='stone'?b.stone||0:b.wood||b.stone; if(d<=r) breakBlock(q); }
  if(server.fences) for(const w of wires) if(!w.broken&&V(w.x+.5,w.y+.6,w.z).distanceTo(p)<=b.wire) breakBlock(w);
}
function launch(){                                              // the 40 mm launcher, 5.9
  const kind=gun.now.gl; if(gun.glLoad!==kind) return false; gun.glLoad=null; me.shots++; me.run++; me.lastShot=now(); gun.spentGl=1; wear(GL.wear*gun.def.wear); const set=handling(); let way;
  if(kind==='buck') way=rays(GL.buck.pellets,{...set},{dmg:GL.buck.dmg,range:GL.buck.range,kind:'pellets',def:GL.buck,by:GL.buck}); else throwIt(GL[kind].proj,{...set});
  shotLook(gun,set); if(way) trails(way,'pellets'); addKick(set); noise(GL.heard); return true;
}
// The launcher is used up: it goes over the shoulder and away, and the next one comes up. There is always a next one here.
function afterRocket(){
  const d=sightLine().setY(0).normalize(), e=eye(), [dmg,len]=BLAST.rocket.back, behind=e.clone().addScaledVector(d,-1);
  flashAt(behind,1.6); const thin=cam.first?1:.45; for(let i=0;i<20*thin;i++){ const v=d.clone().multiplyScalar(-4-Math.random()*8).add(V(rnd(1.6),rnd(1),rnd(1.6))); sprite('big_smoke',behind,.4+Math.random()*.4,(.8+Math.random()*.9)*thin,{color:pick([0xe8e2d6,0xcfc8ba,0xb3a58e]),grow:2.2*thin,drag:3,opacity:.65*thin,spin:rnd(1.4),v}); }
  for(const m of [...dummies,...foes,...dinos]){ const to=m.pos.clone().sub(me.pos).setY(0), l=to.length(); if(!m.dead&&l<=len+.3&&to.normalize().dot(d)<-Math.cos(GUESS.backCone.v*rad)){ flinch(m,d.clone().negate(),2,7); hurt(m,oneHit(m,dmg,'blast',{plain:true,by:1})); } }
  cue(.5,()=>{ const s=rightOf(), f=dirOf(me.yaw,0), tube=build({...BAKED.guns.at4,parts:BAKED.guns.at4.parts.filter(p=>p[0]==='at4')}), hold=new T.Group(); tube.position.set(-.5,-.55,-.15); hold.add(tube); hold.scale.setScalar(.62); hold.position.copy(eye()).addScaledVector(s,.75).addScaledVector(f,.35).add(V(0,-.25,0)); hold.rotation.set(.1,me.yaw,-.4,'YXZ'); const v=s.clone().multiplyScalar(2.1).addScaledVector(f,.8).add(V(0,1.4,0)); let hits=0;
    add(hold,6,(t,dt)=>{ v.y-=14*dt; hold.position.addScaledVector(v,dt); if(hold.position.y<.12&&v.y<0){ hold.position.y=.12; v.y*=-.3; v.x*=.45; v.z*=.45; if(hits++<2) hear('tubeDrop',{at:hold.position,vol:1/hits}); hold.rotation.x*=.3; } if(hits<3){ hold.rotation.z-=dt*2.4; hold.rotation.x+=dt*.9; } }); },'tube');
  nextTube();
}
// the next tube comes to the shoulder: after a shot, and with R or a click if the slot is ever empty
function nextTube(){
  const back=[...gun.fitted]; gun.fitted.clear(); if(gun.spare>0||server.infinite){ if(!server.infinite) gun.spare--; if(back.length) say('The empty tube is thrown away. Its scope and laser are back in your inventory',3.5); } else{ gun.spare=2; say('That was the last tube. Three new ones (mockup only)',3); } gun.rounds=1; me.draw=me.drawWas=gun.drawTime+THROW; drawSounds(gun,THROW);
}
function stickDart(q,p,d,life=6){ q.position.copy(p).addScaledVector(d,-.1); q.lookAt(p.clone().sub(d)); add(q,life,null); }
function dose(m,f,h,d){                                         // 6.1
  mark('dart');
  flinch(m,d,.5); sprite('smoke',h.point,.14,.3,{color:0xf0d0dc,grow:1.5}); if(!(m instanceof Dino)){ stickDart(f.mesh,h.point,d,4); m.body.updateMatrixWorld(true); m.body.attach(f.mesh); m.slow=4; say('A player: slowed, blurred edges for 4 s. No damage'); return; }
  const dart=f.mesh; dart.position.copy(h.point).addScaledVector(d,-.1); dart.lookAt(h.point.clone().sub(d)); world.add(dart); m.body.attach(dart); m.darts.push(dart); dart.traverse(q=>q.userData.extra=1);
  m.meter+=f.dose; m.since=0; m.dartCount++; m.fast=!!f.fast; if(!m.asleep) react(m,seen(m)?'dart':'quiet',me.pos);
}
function netOn(m,living,f,h){
  hear('netWrap',{at:h.point}); if(!living){ mark('none'); const n=netShape(1); n.position.copy(h.point).add(V(0,.05,0)); add(n,3,null); return; }
  let t=stunFor(m,NET); if(!t){ say('No hold: a player is safe for 5 s after one'); return; } mark('hit'); m.held=t; m.hold=!(m instanceof Dino)||m.size==='small'?'Held':'Slowed';
  m.net?.removeFromParent(); const dino=m instanceof Dino, n=dino?netWrap(m.wide*2+.35,m.tall*1.03,Math.min(m.reach*1.5,7)):netWrap(.95,1.95,.85); m.body.add(n); n.traverse(q=>q.userData.extra=1); m.net=n; m.netAt=clock(); m.immune=now()+t+5; flinch(m,f.vel.clone().normalize(),1.6);
  say(`${m.hold} for ${t.toFixed(1)} s`); if(dino) m.act=null;
}
function flareTalk(f){ for(const a of dinos) if(!a.dead&&!a.asleep&&a.pos.distanceTo(f.pos)<=GUESS.flareLure.v) react(a,'flare',f.pos); }
// ---- animals: what they do (6.5). Sliding models, code only: the walk clips are not used here.
const RANK={quiet:1,far:1,dart:1,near:2,ongoing:2,flare:2,light:2,blast:2,unseen:3,hit:3,hard:4,after:4,pulse:5};
let calm=false;
function react(a,event,from){
  if(!server.reactions||calm||a.dead||a.asleep||a.falling||a.stun>0||(a.held>0&&a.size==='small')) return;
  if(a.act&&RANK[a.act.event]>RANK[event]&&a.act.age<3) return; const [type,text]=REACT[a.id][event]; if(type==='none') return;
  a.act={type,text,event,from:from.clone(),age:0,len:{look:3,face:4,warn:4,back:2,flee:5,leave:6,charge:7,come:7,run:2,flinch:1,lure:10,avoid12:4,avoid16:4}[type]};
}
function moveDino(a,to,speed,back=false){
  const d=to.clone().sub(a.pos).setY(0), l=d.length(); if(l<.2) return true; const yaw=Math.atan2(-d.x,-d.z)+(back?Math.PI:0);
  a.yaw+=clamp(wrap(yaw-a.yaw),-10*rad,10*rad); let s=speed*TICK; if(a.drowsy) s*=.6; if(a.held>0) s*=a.size==='mid'?.5:a.size==='huge'?.7:0;
  a.pos.addScaledVector(d.divideScalar(l),Math.min(l,s)); a.speed=speed; return false;
}
function tickDino(a){
  a.old=a.old||a.pos.clone(); a.old.copy(a.pos); a.oldYaw=a.yaw; a.speed=0;
  if(a.push.lengthSq()>1e-5){ a.pos.add(a.push.clone().multiplyScalar(.5)); a.push.multiplyScalar(.5); }
  if(a.dead){ a.lie=Math.min(1,a.lie+TICK/.6); if(tick-a.dead>5*20&&!window.manual) a.reset(); return; }
  if(a.burn>0){ const b=a.burn; a.burn-=TICK; if(Math.ceil(b)!==Math.ceil(a.burn)) hurt(a,1,{how:'fire',quiet:true}); }
  a.since+=TICK;
  const full=a.meter>=a.need, danger=a.meter>a.danger;
  if(danger||(!a.asleep&&a.since>=SLEEP.wait)) a.meter-=a.need*SLEEP.drain*TICK; else if(a.asleep) a.meter-=a.need/a.sleepTime*TICK;
  if(danger&&server.overdose){ a.over+=a.max*SLEEP.loss*TICK; hurt(a,a.max*SLEEP.loss*TICK,{how:'overdose',quiet:true}); if(a.dead) return; }
  a.meter=Math.max(0,a.meter);
  if(!a.asleep&&full){ a.falling+=TICK; if(a.falling>=(a.fast?SLEEP.fallFast:GUESS.fallTime.v)-EPS){ a.asleep=true; a.sleepAt=tick; a.falling=0; a.act=null; } }
  else if(!full&&!a.asleep) a.falling=0;
  if(a.asleep&&a.meter<=0){ a.asleep=false; a.darts.forEach(d=>d.removeFromParent()); a.darts=[]; a.dartCount=0; }
  a.lie=clamp(a.lie+(a.asleep?1:-1)*TICK/.7);
  const was=a.stun>0||a.held>0; a.stun=Math.max(0,a.stun-TICK); a.held=Math.max(0,a.held-TICK);
  if(!a.stun) dropRounds(a); if(was&&!a.stun&&!a.held){ a.net?.removeFromParent(); a.net=null; react(a,'after',me.pos); }
  if(a.asleep||a.stun>0||(a.held>0&&a.size==='small')) return;
  const act=a.act, away=(p,l)=>a.pos.clone().add(a.pos.clone().sub(p).setY(0).normalize().multiplyScalar(l)); a.look=0;
  if(act){
    act.age+=TICK; const from=act.from, to=from.clone().sub(a.pos), aimYaw=Math.atan2(-to.x,-to.z), turn=()=>{ a.yaw+=clamp(wrap(aimYaw-a.yaw),-5*rad,5*rad); };
    if(act.type==='look') a.look=clamp(wrap(aimYaw-a.yaw),-1,1);
    else if(act.type==='face'||act.type==='warn') turn();
    else if(act.type==='back') moveDino(a,away(from,3),a.s.walk,true);
    else if(act.type==='flee'||act.type==='run') moveDino(a,away(from,10),a.s.run);
    else if(act.type==='leave') moveDino(a,away(from,10),a.s.walk);
    else if(act.type==='come'){ if(to.length()>14) moveDino(a,from,a.s.walk); else turn(); }
    else if(act.type==='hunt') hunt(a,act);
    else if(act.type==='lure'){ if(to.length()>3) moveDino(a,from,a.s.run); }
    else if(act.type==='charge'){ if(a.held>0||to.length()<a.reach*.6+1.2){ if(!act.bite&&!a.held){ act.bite=1; act.text='Would bite here'; let x=BAKED.species[a.id].bite; if(x){ if(shieldUp()&&inFront(a.pos)) x*=SHIELD.bite; hurtMe(x,a.s.name+' bite'); } } turn(); } else moveDino(a,me.seat?V(jeep.x,0,jeep.z):me.pos,a.s.run); }
    else if(act.type.startsWith('avoid')){ const keep=+act.type.slice(5); if(to.length()<keep) moveDino(a,away(from,4),a.s.run); else turn(); }
    if(act.age>=act.len) a.act=null;
  }else if(a.pos.distanceTo(a.home)>.3) moveDino(a,a.home,a.s.walk); else a.yaw+=clamp(wrap(a.homeYaw-a.yaw),-3*rad,3*rad);
}
// The stand-in for the Indoraptor of 4.7: goes for the painted target, and for nothing else, for 10 s
function hunt(a,act){
  const m=act.target; if(m.dead||m===a){ a.act=null; return; } const to=m.pos.clone().sub(a.pos).setY(0), near=a.reach*.75+(m instanceof Dino?m.wide:.4);
  if(to.length()>near) moveDino(a,m.pos,a.s.run*1.15); else{ a.yaw+=clamp(wrap(Math.atan2(-to.x,-to.z)-a.yaw),-12*rad,12*rad); act.bite=(act.bite||0)-TICK; if(act.bite<=0){ act.bite=.8; const d=to.normalize(); push(a.jx,d.x*.16,3,.5); push(a.jz,d.z*.16,3,.5); flinch(m,d,1.8,3); hear('thud',{at:m.pos}); hitBody(m.pos.clone().add(V(0,m instanceof Dino?m.tall*.6:1.1,0)),d,m instanceof Dino,1.4); hurt(m,m instanceof Dino?dinoHit(gun,m.s,{dmg:BAKED.species[a.id].bite,kind:'direct',by:1,plain:true}):playerHit(gun,m.armourData,{dmg:BAKED.species[a.id].bite,kind:'direct',plain:true}),{how:'bite',quiet:true}); } }
}
function dropRounds(m){ if(!m.rounds?.length) return; for(const q of m.rounds){ const p=q.getWorldPosition(V()); q.removeFromParent(); const n=taserRound(); n.position.copy(p); n.rotation.y=Math.random()*tau; let v=0; add(n,2,(t,dt)=>{ v+=16*dt; n.position.y=Math.max(.05,n.position.y-v*dt); }); } m.rounds=[]; m.shocked=0; }
// ---- the pulse emitter (4.7): paint for 1 s, mark for 8 s, pulse once each 5 s
function tickPaint(){
  const g=gun; for(const o of Object.values(guns)) if(o.painted&&(o.painted.m.dead||now()>o.painted.until||now()-o.painted.seen>PULSE.lost)) o.painted=null;
  if(!g.has('pulse')||!g.has('laser')||!me.lamp||me.draw>0||me.reload){ me.paint=null; return; }
  const h=cast(eye(),sightLine(),PULSE.range), m=h&&(h.kind==='dino'||h.kind==='dummy')?h.obj:null, p=g.painted; if(p){ const mid=p.m.pos.clone().add(V(0,p.m instanceof Dino?p.m.tall*.6:1,0)); if(!solidBetween(eye(),mid)) p.seen=now(); }
  if(!m){ me.paint=null; return; } if(me.paint?.m!==m) me.paint={m,t:0}; me.paint.t+=TICK; if(me.paint.t>=PULSE.paint-EPS){ if(g.painted?.m!==m) hear('ready'); g.painted={m,until:now()+PULSE.mark,seen:now()}; }
}
function sendPulse(){
  const g=gun; if(!g.has('pulse')){ if(g.def.id==='sg') say('No pulse emitter on this gun: press N'); return; } if(!g.has('laser')){ play.click(); say('The pulse emitter needs the side laser: without it there is no painted target',2.6); return; }
  if(now()-(g.pulsed??-99)<PULSE.every){ play.click(); return; } if(!g.painted){ play.click(); say('Nothing is painted. Hold the laser on one creature for 1 s',2.4); return; }
  g.pulsed=now(); g.pulsedAt=stampNow(); hear('pulse'); const m=g.painted.m; for(let i=0;i<3;i++) cue(i*.17,()=>{ const p=gunPoint('pulse'); pulseRing(p,sightLine(),.5+i*.35); ring(me.pos,6+i*5,0xc98cff,.55,{wave:true,opacity:.8}); },'pulse'); noise(PULSE.quiet);
  let n=0; for(const a of dinos) if(a.id==='velociraptor'&&a!==m&&!a.dead&&!a.asleep&&a.stun<=0&&a.pos.distanceTo(me.pos)<=PULSE.heard){ a.act={type:'hunt',text:'Attacks the painted target',event:'pulse',from:m.pos.clone(),target:m,age:0,len:PULSE.attack}; n++; }
  say(n?'Stand-in: the plan has no Indoraptor yet. The raptor answers':'Pulse sent. No Indoraptor hears it: the plan has none yet. The stand-in raptor is at the dinosaurs',3);
}
function tickDummy(m){
  if(m.dead){ if(tick-m.dead>50&&!window.manual) m.reset(); return; }
  if(m.burn>0){ const b=m.burn; m.burn-=TICK; if(Math.ceil(b)!==Math.ceil(m.burn)) hurt(m,1,{how:'fire',quiet:true}); }
  const was=m.held>0; m.stun=Math.max(0,m.stun-TICK); m.held=Math.max(0,m.held-TICK); m.slow=Math.max(0,m.slow-TICK); if(!m.stun) dropRounds(m); if(was&&!m.held){ m.net?.removeFromParent(); m.net=null; }
  m.pos.add(m.push.clone().multiplyScalar(.5)); m.push.multiplyScalar(.5); if(m.push.length()<.01) m.pos.lerp(m.home,.06);
  if(!window.manual&&m.hits&&tick-m.hurtAt>200){ const keep=m.result; m.hp=20; m.hits=0; m.first=0; m.result=keep; }
}
// ---- the M134 plate and the two dummies that fire back (4.3)
const PLATE={z:1.46,y:()=>onGun()?1.15:1.06};                  // centre of the plate from the player, measured on the model as view.js holds it
const shieldOn=()=>gun.def.id==='m134'&&gun.fitted.has('shield');
const shieldUp=()=>shieldOn()&&gun.shield.down<=0&&(onGun()||gun.spin>0);
const inFront=p=>{ const f=dirOf(me.yaw,0); return p.clone().sub(me.pos).setY(0).normalize().dot(f)>0; };
function plateHit(o,d,max){
  if(!shieldUp()) return null; const f=dirOf(me.yaw,0), side=V(-f.z,0,f.x), base=me.seat?eye().setY(eye().y-1.62):me.pos, c=base.clone().addScaledVector(f,PLATE.z).add(V(0,PLATE.y(),0));
  const k=d.dot(f); if(Math.abs(k)<1e-6) return null; const t=c.clone().sub(o).dot(f)/k; if(t<0||t>max) return null; const p=o.clone().addScaledVector(d,t).sub(c);
  return Math.abs(p.dot(side))<=SHIELD.size[0]/2&&Math.abs(p.y)<=SHIELD.size[1]/2?t:null;
}
const foeTest={front:false,side:false,at:'chest',heavy:false,cool:0,stopped:0,through:0};
function foeShot(m){
  const o=m.pos.clone().add(V(0,1.55,0)), goal=(me.seat?eye().add(V(0,-.6,0)):me.pos.clone().add(V(0,{chest:1.05,legs:.3,head:1.62}[foeTest.at],0))), d=goal.sub(o).normalize();
  if(foeTest.taser){ m.yaw=Math.atan2(-d.x,-d.z); const at=o.clone().addScaledVector(d,.8), q={kind:'taser',pos:at,old:at.clone(),vel:d.clone().multiplyScalar(2.7),g:0,range:16,arm:0,far:0,age:0,gun:guns.taser,foe:m,start:at,mesh:flyShape('taser')}; world.add(q.mesh); flying.push(q); play.shot(guns.taser,false,at); return; }
  d.x+=(Math.random()-.5)*.006; d.y+=(Math.random()-.5)*.006; d.normalize(); m.yaw=Math.atan2(-d.x,-d.z);
  const [lo,hi]=playerBox(me.seat?eye().setY(eye().y-1.62):me.pos), body=boxHit(o,d,lo,hi,64), plate=plateHit(o,d,64), wall=castBlocks(o,d,64); let dmg=foeTest.heavy?22:3.9, end=o.clone().addScaledVector(d,body??30);
  const from=o.clone().addScaledVector(d,.8); play.shot(foeTest.heavy?guns.boar:guns.sg,false,from); flashAt(from,.35);
  if(wall?.kind==='block'&&wall.t<(plate??body??99)){ tracer(from,wall.point); impact(wall.point,d,wall); return; }
  if(plate!==null&&plate<(body??Infinity)){
    end=o.clone().addScaledVector(d,plate); sparks(end,8,0xffd070,d.clone().negate()); addTrauma(.12); foeTest.stopped++; const s=gun.shield; s.hp-=dmg*(foeTest.heavy?SHIELD.boar[1]:1); s.since=0; me.clang=now(); play.clank();
    if(s.hp<=0){ s.hp=0; s.down=SHIELD.down; say('The shield breaks: down for 5 s',2.5); play.clunk(); }
    if(foeTest.heavy&&body!==null){ hurtMe(dmg*SHIELD.boar[0],'Big Boar through the shield'); foeTest.through++; }
  }else if(body!==null){ hurtMe(dmg,foeTest.heavy?'a Big Boar':'a rifle'); foeTest.through++; }
  tracer(from,end);
}
function tickShield(){
  const s=gun.shield, max=SHIELD.hold[onGun()?1:0]; if(!shieldOn()) return; if(s.max!==max){ s.hp=s.max?s.hp/s.max*max:max; s.max=max; }
  s.since+=TICK; if(s.down>0){ s.down-=TICK; if(s.down<=0){ s.down=0; s.hp=Math.max(s.hp,SHIELD.back); } } else if(s.since>=SHIELD.wait) s.hp=Math.min(max,s.hp+SHIELD.back*TICK);
}
// ---- the gun in the hand
function startReload(){
  if(gun.jammed){ if(!me.clearing){ me.clearing={t:0,len:gun.def.clear}; } return; }
  if(me.reload){ if(server.timed&&!me.reload.pressed) timedPress(); return; }
  if(me.draw>0||me.placing>0) return; if(gun.def.once&&gun.rounds<1){ nextTube(); return; } const p=gun.reloadPlan(); if(!p){ if(!gun.def.once&&gun.def.ammo!=='none'&&gun.total<gun.capacity) say('No spare ammo'); return; }
  p.total=p.tube?p.start+p.n*p.each+p.end:p.ready; const r=me.reload={...p,t:0,rate:1,done:0,gun,wasEmpty:gun.loaded<1,spent:gun.now.gl?gun.spentGl:gun.spent,two:gun.fitted.has('double')&&gun.rounds<1&&(server.infinite||gun.spare>1)}; me.burst=null; dropCues('cycle'); r.sounds=reloadSounds(gun,r).sort((a,b)=>a[0]-b[0]); if(gun.worn) play.clunk();
}
// the stages of a reload are heard at their own time, not at the next tick
function reloadStages(){ const r=me.reload; if(!r?.sounds) return; const t=r.t+(window.manual?0:left)*r.rate; while(r.sounds.length&&r.sounds[0][0]<=t) r.sounds.shift()[1](); }
function refill(){ gun.fill(); if(gun.def.once){ gun.rounds=1; gun.spare=2; } me.reload=null; me.clearing=null; dropCues('reload'); say(gun.def.name+': full (mockup only)',1.6); hear('slap'); }
function timedPress(){                                          // 2.9: zone from 55 % of the bar, 0.25 s wide
  const r=me.reload, from=.55*r.total; r.pressed=r.t>=from-EPS&&r.t<=from+.25+EPS?'good':'miss'; const total=r.total*(r.pressed==='good'?.75:1.2);
  r.rate=(r.total-r.t)/Math.max(TICK,total-r.t); r.pressed==='good'?play.good():play.clunk();
}
function giveAmmo(n,gl){ if(gl){ gun.glLoad=gl; if(!server.infinite) gun.spare40--; return; } if(gun.def.twin){ for(let i=0;i<n;i++){ const k=me.fillTube??0, a=gun.tubes[k]<gun.magazine?k:1-k; gun.tubes[a]++; } } else gun.rounds+=n; if(!server.infinite) gun.spare-=n; }
function tickReload(){
  const r=me.reload; if(!r) return; const was=r.t; r.t+=TICK*r.rate; const at=x=>was<x-EPS&&r.t>=x-EPS;
  if(r.tube){ me.fillTube=gun.mode?1:0; for(let i=r.done;i<r.n;i++) if(at(r.start+i*r.each+r.at)){ giveAmmo(1); r.done=i+1; tubeSound(gun,r,i+1===r.n); break; }
    if(r.stop&&r.done>0&&r.t>=r.start+(r.done)*r.each-EPS){ me.reload=null; return; } }
  else if(at(r.counts)){ const n=r.gl?1:Math.min(gun.capacity-gun.total,server.infinite?999:gun.spare); if(r.gl||n>0) giveAmmo(n,r.gl); r.counted=true; r.gl?gun.spentGl=0:gun.spent=0; }
  if(r.t>=r.total-EPS){ me.clicks=0; me.reload=null; }
}
function whyNot(){
  if(gun.jammed) return 'jam'; if(!server.lethal&&lethal(gun)) return 'Lethal guns are off on this server'; if(me.draw>EPS) return 'draw'; if(me.reload) return 'reload';
  if(me.placing>0) return 'placing'; if(me.seat&&!onGun()&&(gun.def.id==='m134'||gun.def.id==='at4')) return 'Not from a seat'; if(me.seat&&gun.def.id==='boar'&&jeep.speed) return 'Only when the car stands still';
  if(now()-me.sprintEnd<.2-EPS||me.sprint) return 'sprint'; if(me.ready>0) return 'seat'; return '';
}
function tickGun(){
  const g=gun, d=g.def, want=d.auto?me.trigger||me.clicks>0:me.clicks>0; if(me.clicks&&!window.manual&&now()-me.clickAt>.25+EPS) me.clicks=0; me.draw=Math.max(0,me.draw-TICK); me.ready=Math.max(0,me.ready-TICK);
  if(me.clearing){ me.clearing.t+=TICK; if(me.clearing.t>=me.clearing.len-EPS){ me.clearing=null; g.jammed=false; g.drawJam(); hear('boltFwd'); knock(.01,-.02,3); } }
  tickReload(); tickShield();
  for(const o of Object.values(guns)) if(o.def.id==='boar') o.gas=Math.min(100,o.gas+HEAVY.gasFill*TICK);
  if(d.touch){ g.rest=(g.rest||0)+TICK; if(g.rounds<g.magazine&&g.rest>=d.refill-EPS){ g.rounds++; g.rest=0; } }
  const mounted=!!onGun();
  if(d.spin){                                                    // 5.14
    const s=d.spin, no=whyNot(), hold=(me.trigger||me.aiming)&&!g.lock&&!g.jammed&&(!no||no==='sprint'); 
    g.spin=hold?Math.min(1,g.spin+TICK/s.up[mounted?1:0]):Math.max(0,g.spin-TICK/s.down); if(g.spin>1-EPS) g.spin=1;
    if(g.lock>0){ g.lock=Math.max(0,g.lock-TICK); } g.cool=(g.cool||0)+TICK; if(g.cool>s.wait+EPS) g.heat=Math.max(0,g.heat-s.cool*TICK);
  }
  if(me.cool>0) me.cool-=1;
  if(me.burst){ const b=me.burst; b.t++; while(b.i<b.times.length&&b.times[b.i]<=b.t+EPS){ if(g.loaded<1||g.jammed){ me.burst=null; break; } fire(); b.i++; } if(me.burst&&b.i>=b.times.length) me.burst=null; }
  if(!want){ if(me.cool<0) me.cool=0; if(!me.trigger) me.firing=Math.max(0,me.firing-TICK*2); return; }
  if(me.reload?.tube&&!me.reload.stop){ me.reload.stop=true; if(g.loaded>0||me.reload.done>0){ if(me.reload.done===0&&me.reload.t<me.reload.start) me.reload=null; } }
  const no=whyNot(); if(no){ if(no==='draw'||no==='reload'||no==='seat'||no==='sprint') return; me.clicks=0; if(no.length>8) say(no); return; }
  if(me.cool>EPS) return;
  if(g.loaded<1){ me.clicks=0; if(d.once){ nextTube(); return; } if(!me.dry||now()-me.dry>.4){ me.dry=now(); play.click(); if(!d.touch) say(g.now.gl?'Load a grenade: R':'Empty. Press R to reload',1.2); } return; }
  if(blockedBarrel()){ me.clicks=0; say('The barrel is in a wall',1); return; }
  if(d.spin){ if(g.spin<1) return; me.firing+=TICK; fire(); me.clicks=0; g.cool=0; g.heat+=100/s_heat(d)*TICK; if(g.heat>=100-EPS){ g.heat=100; g.lock=d.spin.lock; me.firing=0; hear('hiss',{vol:1.2}); wisp(muzzleWorld(),V(0,1,0),14,{size:.2,life:1.8,speed:.8}); say('Overheated: locked for 5 s'); } return; }
  for(let i=0;i<2&&me.cool<=EPS&&g.loaded>0&&!g.jammed;i++){
    if(g.now.burst){ if(jams()) break; me.clicks=0; me.burst={t:0,i:1,times:g.now.burst,first:1}; fire(); if(me.burst) me.burst.first=0; me.cool+=d.gap; break; }
    const ok=fire(); if(!ok) break; me.cool+=g.now.gl?0:g.now.gap||d.gap||(g.fitted.has('double')?GUESS.doubleGap.v:0); me.clicks=0; if(!d.auto) break;
  }
}
const s_heat=d=>d.spin.heat;
// bursts draw one jam for a whole burst, so the rounds inside it do not count again
{ const plain=jams; jams=function(n){ if(gun.now.burst&&me.burst) return false; return plain(n); }; }
// ---- the body
function tickMe(){
  me.old.copy(me.pos); const g=gun, d=g.def;
  if(d.spin){ me.sprint=false; }
  const wish=V((input.r?1:0)-(input.l?1:0),0,(input.b?1:0)-(input.f?1:0)); me.moving=wish.lengthSq()>0&&!me.post&&!me.seat;
  if(me.wantSprint&&input.f&&!me.aiming&&!me.sneak&&!d.spin&&!me.reload&&!me.trigger&&!me.seat) me.sprint=true; else{ if(me.sprint) me.sprintEnd=now(); me.sprint=false; }
  me.still=me.moving||me.seat?0:me.still+TICK; me.bipod=g.has('bipod')&&me.sneak&&!me.moving&&me.ground?me.bipod+TICK:g.has('bipod')&&me.seat&&!jeep.speed?1:0;
  const aimed=me.aim>=1, step=TICK/g.aimTime, can=me.aiming&&!me.sprint&&!d.noAim&&me.draw<=0&&!me.reload&&!g.jammed; me.aim=clamp(me.aim+(can?step:-step)); if(!aimed&&me.aim>=1) knock(-.005,.006*FEEL[d.id].kg/5,.6);
  if(me.placing>0){ me.placing-=TICK; if(me.placing<=EPS){ me.placing=0; plantPost(); } return; }
  if(me.seat||me.post){ me.vel.set(0,0,0); return; }
  let speed=me.sprint?SPRINT:me.sneak?SNEAK:WALK; if(d.spin) speed=WALK*g.walk; else if(me.aiming) speed=(me.sneak?SNEAK:WALK)*g.walk; if(me.blur>0) speed*=.6; me.blur=Math.max(0,me.blur-TICK);
  if(wish.lengthSq()) wish.normalize().multiplyScalar(speed).applyAxisAngle(V(0,1,0),me.yaw);
  const grip=me.ground?clamp(.64-FEEL[d.id].kg*.017,.3,.62):.12; me.vel.x=mix(me.vel.x,wish.x,grip); me.vel.z=mix(me.vel.z,wish.z,grip);
  if(input.jump&&me.ground&&!d.spin){ me.vel.y=8.4; me.ground=false; }
  if(!me.ground){ me.vel.y=(me.vel.y-1.6)*.98; }
  for(const k of ['x','z','y']){ const p=me.pos.clone(); p[k]+=me.vel[k]*TICK; const [lo,hi]=playerBox(p); let hit=false;
    for(let x=Math.floor(lo.x);x<=Math.floor(hi.x);x++) for(let y=Math.floor(lo.y+.001);y<=Math.floor(hi.y);y++) for(let z=Math.floor(lo.z);z<=Math.floor(hi.z);z++) if(blocks.has(key3(x,y,z))) hit=true;
    if(k==='y'&&p.y<=0){ me.pos.y=0; me.vel.y=0; me.ground=true; } else if(hit){ if(k==='y'){ if(me.vel.y<0) me.ground=true; me.vel.y=0; } else me.vel[k]=0; } else me.pos[k]=p[k]; }
}
function tickJeep(){
  const goal=me.seat?jeep.want*1.4:0; jeep.old=jeep.x; if(goal&&jeep.speed===0) jeep.speed=.001*jeep.dir; const end=GUESS.jeepLoop.v/2, left=end+(jeep.x-80)*jeep.dir, now3=Math.abs(jeep.speed);  // VehicleHandling: 28 blocks a second, 95 % of it after 4 s, brakes with 20
  const v=left<now3*now3/.1?Math.max(0,now3-.05):mix(now3,goal,.037); jeep.speed=v<.004&&!goal?0:v*jeep.dir;
  jeep.x-=jeep.speed; if(left<=.2||left<8&&v<=.05){ jeep.dir*=-1; jeep.speed=0; }
  jeep.spin-=jeep.speed/(.39*1.4);
}
// ---- actions
function drawSounds(g,after=0){ dropCues('draw'); hear('cloth',{vol:.8}); for(const [q,id] of DRAWSOUND[g.def.id]||[]) cue(after+q*g.drawTime,()=>{ if(gun===g) hear(id); },'draw'); }
function choose(id){ if(gun.def.id===id) return; cancel(); stand(); me.prevGun=gun; gun=guns[id]; me.draw=me.drawWas=gun.drawTime; me.aim=0; me.cool=0; me.shots=0; me.run=0; me.firing=0; me.shotAt=-1e9; for(const k of ['shot','cycle','tube','reload']) dropCues(k); drawSounds(gun); if(gun.worn===2&&gun.untilJam<=0) gun.drawJam(); }
function cancel(){ me.reload=null; dropCues('reload'); me.clearing=null; me.burst=null; me.clicks=0; me.trigger=false; me.aiming=false; gun.spin=0; }
function nextMode(){ if(me.reload||me.burst) return; const m=gun.modes; if(m.length<2) return; const was=gun.now; gun.mode=(gun.mode+1)%m.length;
  if(gun.def.id==='boar'&&!!was.dart!==!!gun.now.dart&&gun.rounds){ gun.rounds=0; gun.spare++; say('The loaded round is back in your inventory. Load the other kind: R',2.5); } hear(gun.def.twin?'clack':'latch'); knock(.004,0,gun.def.twin?-4:2); }
function goTo(id){ me.note=null; stand(); leaveSeat(); const s=STATIONS[id]; me.pos.set(s.at[0],0,s.at[1]); me.old.copy(me.pos); me.yaw=s.yaw; me.pitch=0; me.vel.set(0,0,0); me.station=id; cancel(); if(id==='jeep') sit('passenger'); }
function sit(seat){ if(seat==='gunner'){ if(gun.def.id!=='m134') choose('m134'); if(!gun.fitted.has('mount')){ say('The M134 needs the mounting rod for the roll bar: press N',3); return; } } stand(); if(me.seat!==seat) me.ready=.5; if(!me.seat) me.yaw=0; me.seat=seat; me.vel.set(0,0,0); me.sneak=false; }
function leaveSeat(){ if(!me.seat) return; me.pos.set(jeep.x,0,jeep.z-3); me.old.copy(me.pos); me.seat=null; me.ready=.5; jeep.want=0; }
function post(){                                                 // setting it down takes 1 s
  if(gun.def.id!=='m134') return say('Only the M134 goes on a post'); if(me.post) return stand();
  if(!gun.fitted.has('mount')) return say('It needs the mounting rod: press N and fit it',2.5); if(me.seat||!me.ground) return; cancel(); me.placing=1; }
function plantPost(){ me.post={yaw:me.yaw}; gun.shield.max=0; say('On the post: 60° to each side, 20° down to 45° up. Sneak to let go',3); }
function stand(){ if(!me.post) return; me.post=null; gun.shield.max=0; gun.spin=0; }
function turn(dyaw,dpitch,dt){
  const d=gun.def, max=d.spin?d.spin.turn[onGun()?1:0]*rad*dt:Infinity; dyaw=clamp(dyaw,-max,max); dpitch=clamp(dpitch,-max,max); me.yaw+=dyaw; me.pitch=clamp(me.pitch+dpitch,-1.5,1.5);
  if(onGun()) me.pitch=clamp(me.pitch,-20*rad,45*rad); if(me.post) me.yaw=me.post.yaw+clamp(wrap(me.yaw-me.post.yaw),-60*rad,60*rad);
}
function step(){
  me.aimWas=me.aim; me.drawWas=me.draw; tick++; if(window.manual){ runCues(now()); reloadStages(); } tickJeep(); tickMe(); if(me.sneak&&me.post) stand();
  for(const a of dinos) if(a.speed>.5){ const to=a.pos.clone().add(V(0,a.tall/2,0)).sub(eye()).normalize(); if(to.dot(sightLine())>.97) me.follow=tick; } if(me.follow&&tick-me.follow>3) me.follow=0;
  tickGun(); tickPaint(); tickFlying(); dinos.forEach(tickDino); dummies.forEach(tickDummy); foes.forEach(tickDummy); tickTorch();
  foeTest.cool-=1; if((foeTest.front||foeTest.side)&&foeTest.cool<=0){ foeTest.cool=foeTest.heavy?80:2; if(foeTest.front&&!foes[0].dead) foeShot(foes[0]); if(foeTest.side&&!foes[1].dead) foeShot(foes[1]); }
  if(me.hp<20&&tick-me.hurt>60&&tick%10===0) me.hp=Math.min(20,me.hp+1);
  if(brokenHeal()) drawBlocks();
}
function brokenHeal(){ if(tick%20) return false; let any=false; for(const b of blocks.values()) if(b.hurt&&now()-b.last>20){ b.hurt=0; any=true; } for(const w of wires) if(w.hurt&&!w.broken&&now()-w.last>20){ w.hurt=0; drawWire(w); } return any; }
function tickTorch(){ if(!(gun.has('torch')&&me.lamp&&night)) return; const e=eye(), d=sightLine(); for(const a of dinos){ if(a.dead||a.asleep) continue; const to=a.pos.clone().add(V(0,a.tall*.8,0)).sub(e), l=to.length(); if(l<24&&to.divideScalar(l).dot(d)>.965&&(!a.act||a.act.event!=='light')) react(a,'light',me.pos); } }
let night=false;
// ---- a steady hand for the measured table: aims at the body, pulls back the recoil, reloads at once
const bot={
  aimAt(p){ [me.yaw,me.pitch]=anglesTo(eye(),p); rec.at=-1e9; rec.from=[0,0]; },
  middle(m){ if(!(m instanceof Dino)) return m.pos.clone().add(V(0,.9,0)); m.body.updateMatrixWorld(true); return m.mark.clone().applyMatrix4(m.body.matrixWorld); },
  kill(id,modeId,m,{far=3,max=2400,parts=[]}={}){
    cancel(); stand(); me.seat=null; const g=guns[id]; gun=g; g.fitted=new Set(parts); g.mode=Math.max(0,g.modes.findIndex(q=>q.id===modeId)); g.fill(); if(g.now.gl) g.glLoad=g.now.gl; m.reset(); if(m instanceof Dino) poseDino(m,1);
    const wide=m instanceof Dino?m.wide:.3; me.pos.set(m.pos.x,0,m.pos.z); const side=m instanceof Dino?V(Math.cos(m.yaw),0,-Math.sin(m.yaw)):V(0,0,1); me.pos.addScaledVector(side,far+wide); me.old.copy(me.pos); me.sneak=false; me.ground=true; me.aim=1; me.aiming=!g.def.noAim; me.draw=0; me.cool=0; me.sprintEnd=-1e9; me.ready=0; me.vel.set(0,0,0); me.firing=0; me.shots=0; g.spin=g.def.spin?1:0; const start=tick;
    let aim=this.middle(m); if(g.def.spin){ g.cool=0; }
    while(!m.dead&&tick-start<max){ this.aimAt(aim); me.trigger=true; me.clicks=g.def.once&&flying.some(f=>f.kind==='rocket')?0:1; me.aim=1; if(g.def.spin&&this.cold) g.heat=0; step(); if(g.def.spin||g.def.once) { if(g.def.once) me.draw=0; }
      if(g.loaded<1&&!me.reload&&!g.def.spin&&!me.burst) startReload(); }
    me.trigger=false; me.clicks=0; return m.dead?{hits:m.result.hits,seconds:Math.round(m.result.seconds*100)/100}:{hits:m.hits,left:m.hp};
  }};
