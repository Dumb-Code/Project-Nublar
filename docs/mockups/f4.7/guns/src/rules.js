// The arithmetic of the spec, free of any drawing. The live range and the "computed" values both use it.
const server={preset:'standard',enchants:'all',wear:true,jams:true,lethal:true,overdose:true,reactions:true,timed:false,
  blocks:'all',fences:true,shoulder:false,viewRule:'any',infinite:false};
const clean=()=>!!PRESETS[server.preset].clean;
// 2.1: vanilla CombatRules, then our two shares.
function shares(kind){
  const own=HIT[kind], p=PRESETS[server.preset];
  if(server.preset==='vanilla') return {...own,armour:0,prot:0};
  if(server.preset==='flat') return {...own,armour:1,prot:1};
  if(own.blast) return own;                                   // explosions keep their row
  return {armour:kind==='pellets'?0:Math.max(own.armour,p.a),prot:Math.max(own.prot,p.p)};
}
function afterArmour(damage,armour,kind){
  const s=shares(kind), a=armour.a, f=2+(armour.t||0)/4;
  const kept=clamp(a-damage/f,a*.2,20)/25*(1-s.armour);
  const points=Math.min(20,(armour.prot||0)+(s.blast?0:armour.projectile||0))/25*(1-s.prot);
  return damage*(1-kept)*(1-points);
}
const gunHas=(g,id)=>id==='unbreaking'?!g.def.once:g.def.enc.includes(id);
const level=(g,id)=>clean()||server.enchants==='off'||(server.enchants==='no_damage'&&(id==='power'||id==='game'))||!gunHas(g,id)?0:g.enchant[id]||0;
function boost(g,victim){                                     // 2.13, with the server cap
  const up=Math.max(ENCHANTS.power.v[level(g,'power')],victim==='dino'?ENCHANTS.game.v[level(g,'game')]:0);
  return 1+Math.min(up,CAP[victim]);
}
const presetX=()=>PRESETS[server.preset].x||1;
const dinoArmour=s=>({a:s.defense,t:0});
const factor=(def,s)=>s.giant?def.big:def.small;
const shotKind=kind=>kind==='rocket'?'direct':kind;
// Damage of one full hit on a victim, before distance.
function playerHit(g,armour,{dmg=g.def.dmg*(g.def.perTick||1),kind=g.def.kind,plain=false}={}){
  return afterArmour(dmg*(plain?1:boost(g,'player'))*presetX(),armour,shotKind(kind));
}
function dinoHit(g,s,{dmg=g.def.dmg*(g.def.perTick||1),kind=g.def.kind,by=factor(g.def,s),plain=false}={}){
  return afterArmour(dmg*by*(plain?1:boost(g,'dino'))*presetX(),dinoArmour(s),shotKind(kind));
}
function fallOff(def,range,d){                                // 2.3
  const full=def.pellets?def.full:range*(def.full/def.range), t=clamp((d-full)/Math.max(.01,range-full));
  return mix(1,def.low,t);
}
const hitsToKill=(hp,perHit)=>Math.ceil((hp-1e-4)/perHit);
// The tick of shot n (from 0), for the computed table.
function shotTick(def,mode,n,again=0){
  if(def.perTick) return n;
  if(mode?.burst) return Math.floor(n/3)*def.gap+Math.ceil(mode.burst[n%3]);
  return Math.ceil(n*(mode?.gap||def.gap||again*20));
}
// 6.1
const needOf=s=>SLEEP.factor*Math.sqrt(s.mass);
const dangerOf=s=>Math.max((Math.ceil(needOf(s)/SLEEP.dart)+1)*SLEEP.dart,needOf(s)*1.3);
const doseOf=(g,darts)=>SLEEP.dart*darts*(g.heavyDart?1:ENCHANTS.sleep.v[level(g,'sleep')]);
// 2.13: the magazine sizes in the spec's own list
const deeper=(size,l)=>l?size+Math.max(l,Math.round(size*ENCHANTS.mag.v[l])):size;
// ---- one gun in the hand -------------------------------------------------------------------------
class Gun{
  constructor(def){
    this.def=def; this.fitted=new Set(); this.enchant={}; this.mode=0; this.durability=1; this.wearCount=0;
    this.heat=0; this.gas=100; this.spin=0; this.glLoad=null; this.shield={hp:SHIELD.hold[0],since:99,down:0}; this.untilJam=0; this.paint='tan';
    this.rounds=0; this.tubes=[0,0]; this.lock=0; this.jammed=false; this.fill();
  }
  // Fitted parts, and the built-in option where the place is free (4).
  get parts(){
    const on=this.def.parts.filter(p=>this.fitted.has(p.id)), taken=new Set(on.map(p=>p.slot));
    return on.concat(this.def.parts.filter(p=>p.built&&!taken.has(p.slot)));
  }
  has(key){ return this.parts.some(p=>p.m[key]); }
  sum(key){ return this.parts.reduce((a,p)=>a+(p.m[key]||0),0); }
  mul(key){ return this.parts.reduce((a,p)=>a*(p.m[key]??1),1); }
  pick(key,base){ return this.parts.reduce((a,p)=>p.m[key]||a,base); }
  // One part for each place. Returns the old part, which goes back to the inventory (4.4).
  fit(id){
    const p=this.def.parts.find(q=>q.id===id); if(!p||p.built) return null;
    const old=this.def.parts.find(q=>q.slot===p.slot&&this.fitted.has(q.id));
    if(old) this.fitted.delete(old.id); this.fitted.add(id); this.settle(); return old;
  }
  remove(id){ this.fitted.delete(id); this.settle(); }
  settle(){
    if(this.mode>=this.modes.length) this.mode=0;
    if(!this.fitted.has('gl')) this.glLoad=null;
    const cut=n=>{ const over=Math.max(0,n-this.magazine); this.spare+=over; return n-over; };   // 4.4: extra rounds come back
    this.rounds=cut(this.rounds); this.tubes=this.tubes.map(cut);
  }
  get modes(){
    const d=this.def, m=[...(d.modes||[{id:'one',name:d.auto?'Auto':'Single'}])];
    if(this.fitted.has('double')) m.push({id:'both',name:'Both barrels'});
    if(this.fitted.has('gl')) m.push({id:'he',name:GL.he.name,gl:'he'},{id:'buck',name:GL.buck.name,gl:'buck'},{id:'stun',name:GL.stun.name,gl:'stun'});
    if(this.fitted.has('gas')) m.push({id:'dart',name:'Heavy dart',dart:1});
    return m;
  }
  get now(){ return this.modes[this.mode]||this.modes[0]; }
  get heavyDart(){ return !!this.now.dart; }
  get magazine(){ return deeper(this.pick('mag',this.def.mag),level(this,'mag')); }
  get capacity(){ return this.def.twin?2*this.magazine:this.magazine; }
  get loaded(){ return this.now.gl?(this.glLoad===this.now.gl?1:0):this.def.twin?this.tubes[this.mode?1:0]:this.rounds; }
  use(n=1){ if(this.now.gl) this.glLoad=null; else if(this.def.twin) this.tubes[this.mode?1:0]-=n; else this.rounds-=n; }
  get total(){ return this.def.twin?this.tubes[0]+this.tubes[1]:this.rounds; }
  fill(){
    this.rounds=this.magazine; this.tubes=[this.magazine,this.magazine]; this.gas=100; this.heat=0; this.lock=0; this.jammed=false;
    if(this.fitted.has('gl')) this.glLoad=this.now.gl||'he';
    this.spare=this.def.ammo==='none'?0:this.def.once?2:Math.max(STACK[this.def.ammo]*2,this.capacity*4); this.spare40=STACK.shell;
    this.shield={hp:SHIELD.hold[0],since:99,down:0};
  }
  // -- wear, 2.12: 0 like new, 1 worn under 10 %, 2 at zero
  get worn(){ return server.wear&&!clean()&&!this.def.once?(this.durability<=0?2:this.durability<.1?1:0):0; }
  drawJam(){ this.untilJam=2+Math.floor(Math.random()*(2*this.def.jam-3)); }
  // -- numbers in use
  get range(){
    const d=this.def, weak=this.worn===2&&(d.cls==='dart'||this.heavyDart)?.75:1;
    if(this.heavyDart) return HEAVY.range*(this.gas<HEAVY.weakUnder?HEAVY.weakRange:1)*weak;
    return this.pick('range',d.range)*this.mul('rangeX')*(d.proj?ENCHANTS.sure.v[level(this,'sure')]:1)*weak;
  }
  get speed(){ return this.heavyDart?HEAVY.speed:this.pick('speed',this.def.speed)*ENCHANTS.sure.v[level(this,'sure')]; }
  get aimTime(){ return Math.max(.05,this.def.aim+this.sum('aim')); }
  get drawTime(){ return Math.max(.1,this.def.draw+this.sum('draw')); }
  get zoom(){ return this.def.noAim?1:this.pick('zoom',1.1); }                                   // bare guns ×1.1, 2.8
  get scope(){ return this.parts.find(p=>p.m.scope); }
  get walk(){ return this.pick('walkTo',0)||this.def.walk*this.mul('walk'); }
  kick(set={}){                                               // 2.8, 2.12, 2.13, 4.2
    const base=this.now.gl?GL.kick:this.now.kick||this.def.kick;
    let x=Math.max(.3,this.mul('kick')*ENCHANTS.steady.v[level(this,'steady')]*(set.bipod?.4:1));
    if(this.worn===2) x*=1.25; if(set.mounted) x*=.5; if(set.riding) x*=1.1; if(set.sights) x*=.8; if(set.shoulder) x*=.7;
    return base.map(k=>k*x);
  }
  spread(set={}){                                             // half angle in degrees
    const d=this.def, m=this.now; if(d.touch) return 0;
    let hip=m.hip??d.hip, [still,moving]=m.aimed||d.aimed;
    if(m.gl==='buck'){ hip=GL.buck.spread; still=moving=hip*.8; }
    if(d.spin) hip=still=moving=set.mounted?d.spin.spread[2]*this.mul('mounted'):mix(d.spin.spread[0],d.spin.spread[1],clamp(set.firing||0))*this.mul('carried');
    else if(d.pellet){ hip*=this.mul('hipPellet'); still*=this.mul('aimPellet'); moving*=this.mul('aimPellet'); }
    else{ const f=set.following?this.mul('follow'):1; hip*=this.mul('hipX')*f; still*=f; moving*=this.mul('moving')*f; }
    if(!(d.spin&&set.mounted)) hip*=(set.moving?1.3:1)*(set.sneak?.75:1)*(set.air?2:1);
    let s=mix(hip,set.moving?moving:still,d.spin?0:set.aim||0);
    if(this.worn===1) s*=1.25;
    if(this.worn===2){ s*=2; if(set.aim>.9) s=Math.max(1,s); }
    s*=set.seat||1; return this.worn===2?Math.min(12,s):s;
  }
  get heardAt(){
    const d=this.def, own=this.now.gl?GL.heard:this.heavyDart?HEAVY.heard:this.pick('heard',d.heard);
    const soft=ENCHANTS.soft.v[level(this,'soft')]; if(soft===1) return own;
    return Math.max(own*soft,d.id==='flare'?0:Math.min(own,24));
  }
  get reloadX(){ return Math.max(.5,ENCHANTS.hands.v[level(this,'hands')])*(this.worn===2?1.25:1); }
  // {counts, ready} for a magazine, {start,each,at,end,n} for a tube; null when there is nothing to do
  reloadPlan(){
    const d=this.def, x=this.reloadX;
    if(this.now.gl) return this.loaded||this.spare40<1?null:{counts:GL.load[0]*x,ready:GL.load[1]*x,gl:this.now.gl};
    if(!d.load&&!d.tube) return null;
    const room=this.capacity-this.total, spare=server.infinite?Infinity:this.spare; if(room<=0||spare<1) return null;
    if(d.tube){
      const [start,each,at,end]=d.tube, r=Math.max(.5,this.mul('round')*ENCHANTS.hands.v[level(this,'hands')])*(this.worn===2?1.25:1);
      return {tube:1,start:start*x,each:each*r,at:at*r,end:end*x,n:Math.min(room,spare)};
    }
    let t=d.load[this.rounds>0&&d.load[0][1]?0:1];
    if(this.fitted.has('double')&&this.rounds===0&&spare>1) t=d.loadTwo;
    const more=this.sum('load'); return {counts:(t[0]+more)*x,ready:(t[1]+more)*x};
  }
  // what a kill should take, by the same rules (no reload in the count)
  computed(victim){
    const d=this.def, m=this.now; if(!d.dmg||d.cls==='taser'||d.id==='flare'||this.heavyDart||m.gl==='stun') return null;
    const dino=victim.giant!==undefined;
    const alt=m.gl==='he'?{dmg:BLAST.he.direct,kind:'direct',by:1.5,plain:true}:m.gl==='buck'?{dmg:GL.buck.dmg,kind:'pellets',by:victim.giant?GL.buck.big:GL.buck.small,plain:true}:{};
    const per=dino?dinoHit(this,victim,alt):playerHit(this,victim,alt);
    const n=hitsToKill(victim.health||20,per), ticks=m.gl?(n-1)*GL.load[1]*20:shotTick(d,m,n-1,d.load?d.load[1][1]:0);
    return {hits:n,seconds:Math.round(ticks*5)/100,per};
  }
}
