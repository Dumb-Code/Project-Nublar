// The mockup's own small effects, with the times of spec 12.1. Vanilla particle textures and flat shapes only.
const fx=[], LIMIT={hole:64,tracer:64};
const spriteMats={};
function flat(key,color=0xffffff,extra={}){ return spriteMats[key+color+(extra.blending||'')]??=new T.SpriteMaterial({map:tex[key],color,transparent:true,depthWrite:false,fog:false,...extra}); }
function add(obj,life,step,kind=''){
  if(LIMIT[kind]){ const same=fx.filter(f=>f.kind===kind); if(same.length>=LIMIT[kind]) drop(same[0]); }
  world.add(obj); const f={obj,life,age:0,step,kind}; fx.push(f); step?.(0,0,obj); return f;
}
function drop(f){ f.obj.removeFromParent(); f.own?.dispose(); const i=fx.indexOf(f); if(i>=0) fx.splice(i,1); }
function sprite(key,at,size,life,{color,grow=0,v,fall=0,fade=1,add:glow}={}){
  const s=new T.Sprite(flat(key,color,glow?{blending:T.AdditiveBlending}:{}).clone()); s.position.copy(at); s.scale.setScalar(size); s.material.rotation=Math.random()*tau; s.userData.extra=1;
  const f=add(s,life,(t,dt)=>{ if(v){ s.position.addScaledVector(v,dt); v.y-=fall*dt; } s.scale.setScalar(size*(1+grow*t)); if(fade) s.material.opacity=1-t*t; }); f.own=s.material; return s;
}
function line(a,b,width,color,life,{opacity=.9,kind,fade=1}={}){
  const m=new T.Mesh(line.shape??=new T.BoxGeometry(1,1,1),new T.MeshBasicMaterial({color,transparent:true,opacity,depthWrite:false,fog:false})); m.userData.extra=1;
  const d=b.clone().sub(a); m.position.copy(a).addScaledVector(d,.5); m.scale.set(width,width,d.length()); m.lookAt(b);
  const f=add(m,life,fade?t=>{ m.material.opacity=opacity*(1-t); }:null,kind); f.own=m.material; return m;
}
function tracer(a,b,own){                                       // every 3rd round, faint for the shooter
  const d=b.clone().sub(a), l=d.length(); if(l<2) return; d.divideScalar(l); const len=Math.min(6,l*.6);
  const m=line(a,a.clone().addScaledVector(d,len),.025,0xffe08a,Math.min(.12,l/600+.05),{opacity:own?.5:.85,kind:'tracer',fade:0});
  const f=fx[fx.length-1]; f.step=t=>m.position.copy(a).addScaledVector(d,len/2+(l-len)*t);
}
function flashAt(p,size){ sprite('flash',p,size,.04,{color:0xffd27a,fade:0,add:1}); }
function sparks(p,n=3,color=0xffd070){ for(let i=0;i<n;i++) sprite('spark',p,.12,.35,{color,v:V((Math.random()-.5)*4,Math.random()*3,(Math.random()-.5)*4),fall:9}); }
function dust(p,color=0x9a8f80){ for(let i=0;i<3;i++) sprite('smoke',p,.14,.45,{color,v:V((Math.random()-.5)*1.6,Math.random()*1.6,(Math.random()-.5)*1.6),fall:3}); }
function hole(p,o,h){
  if(h.kind==='block'&&h.obj.type==='glass') return;
  const n=h.kind==='ground'?V(0,1,0):normalOf(p,h.obj), m=new T.Mesh(hole.shape??=new T.PlaneGeometry(.09,.09),hole.mat??=lit({color:0x15171a}));
  m.position.copy(p).addScaledVector(n,.008); m.lookAt(p.clone().add(n)); add(m,10,null,'hole');
}
function normalOf(p,b){ const c=V(p.x-b.x-.5,p.y-b.y-.5,p.z-b.z-.5), a=[Math.abs(c.x),Math.abs(c.y),Math.abs(c.z)], k=a.indexOf(Math.max(...a)); return V(k===0?Math.sign(c.x):0,k===1?Math.sign(c.y):0,k===2?Math.sign(c.z):0); }
function casing(p,right){
  const m=new T.Mesh(casing.shape??=new T.BoxGeometry(.025,.025,.07),casing.mat??=lit({color:0xd6a94a})); m.position.copy(p); const v=right.clone().multiplyScalar(1.6+Math.random()).add(V(0,1.8,0));
  add(m,1.5,(t,dt)=>{ v.y-=16*dt; m.position.addScaledVector(v,dt); if(m.position.y<.03){ m.position.y=.03; v.multiplyScalar(.2); v.y=0; } m.rotation.x+=dt*14; });
}
function boom(p,r){
  sprite('flash',p,r*1.6,.1,{color:0xfff0c0,fade:0,add:1});
  sprite('boom',p,r*.8,.4,{color:0xffb050,grow:1});
  for(let i=0;i<12;i++) sprite('big_smoke',p.clone().add(V((Math.random()-.5)*r*.6,Math.random()*r*.4,(Math.random()-.5)*r*.6)),1.1,1.3,{color:0x55504a,grow:1,v:V((Math.random()-.5)*2,1+Math.random(),(Math.random()-.5)*2)});
  for(let i=0;i<12;i++) sprite('smoke',p,.22,.8,{color:0x8a7a62,v:V((Math.random()-.5)*9,3+Math.random()*5,(Math.random()-.5)*9),fall:14});
  ring(p,r,0xff9c40,.8);
}
// A flat ring on the ground: blast size, hearing range
const ringShapes={};
function ring(p,r,color,life,{wave=false,width=.12}={}){
  const m=new T.Mesh(new T.RingGeometry(1-width/r,1,96).rotateX(-Math.PI/2),new T.MeshBasicMaterial({color,transparent:true,opacity:.85,depthWrite:false,side:T.DoubleSide,fog:false}));
  m.position.set(p.x,.05,p.z); const f=add(m,life,t=>{ const s=wave?r*Math.min(1,t*2.2):r; m.scale.setScalar(Math.max(.01,s)); m.material.opacity=.85*(1-t); }); f.own=m.material; return m;
}
function arc(a,b){                                              // 6 pieces, a new shape every 2 ticks, 0.3 s
  const g=new T.Group(), mat=arc.mat??=new T.MeshBasicMaterial({color:0x9fdcff,fog:false}); let last=-1;
  add(g,.3,(t)=>{ const k=Math.floor(t*3); if(k===last) return; last=k; g.clear(); let p=a.clone(); const j=Math.min(.35,a.distanceTo(b)*.05);
    for(let i=1;i<=6;i++){ const q=a.clone().lerp(b,i/6); if(i<6) q.add(V((Math.random()-.5)*j*2,(Math.random()-.5)*j*2,(Math.random()-.5)*j*2)); const m=new T.Mesh(line.shape??=new T.BoxGeometry(1,1,1),mat); m.position.copy(p).lerp(q,.5); m.scale.set(.02,.02,p.distanceTo(q)); m.lookAt(q); g.add(m); p=q; } });
}
function netShape(size){
  const g=new T.Group(), mat=netShape.mat??=lit({color:0xe8e2c8});
  for(let i=-3;i<=3;i++) for(const turn of [0,1]){ const m=new T.Mesh(line.shape??=new T.BoxGeometry(1,1,1),mat); m.scale.set(turn?size*2:.025,.025,turn?.025:size*2); m.position.set(turn?0:i/3*size,0,turn?i/3*size:0); m.userData.extra=1; g.add(m); }
  return g;
}
function stepFx(dt){ for(const f of [...fx]){ f.age+=dt; if(f.age>=f.life) drop(f); else f.step?.(f.age/f.life,dt,f.obj); } }
function clearFx(){ [...fx].forEach(drop); }
// ---- placeholder tones. Not the mod's sounds.
const sound={on:true,ctx:null};
function tone(freq,len,{type='square',vol=.12,to=freq,noise=0,when=0}={}){
  if(!sound.on||window.manual) return; const c=sound.ctx??=new (window.AudioContext||window.webkitAudioContext)(); if(c.state==='suspended') c.resume();
  const t=c.currentTime+when, g=c.createGain(); g.gain.setValueAtTime(vol,t); g.gain.exponentialRampToValueAtTime(.0004,t+len); g.connect(c.destination);
  if(noise){ const b=tone.noise??=(()=>{ const b=c.createBuffer(1,c.sampleRate*.6,c.sampleRate), d=b.getChannelData(0); for(let i=0;i<d.length;i++) d[i]=Math.random()*2-1; return b; })();
    const s=c.createBufferSource(), f=c.createBiquadFilter(); f.type='lowpass'; f.frequency.setValueAtTime(noise,t); f.frequency.exponentialRampToValueAtTime(Math.max(80,noise/8),t+len); s.buffer=b; s.connect(f).connect(g); s.start(t); s.stop(t+len); }
  else{ const o=c.createOscillator(); o.type=type; o.frequency.setValueAtTime(freq,t); o.frequency.exponentialRampToValueAtTime(Math.max(20,to),t+len); o.connect(g); o.start(t); o.stop(t+len); }
}
const play={
  shot(g){ const h=g.heardAt; if(h<=16) tone(700,.09,{type:'triangle',to:180,vol:.1}); else if(h<=32) tone(0,.08,{noise:1500,vol:.12}); else if(h<=64) tone(140,.16,{type:'triangle',to:60,vol:.2}); else tone(0,g.def.heavy?.5:.16,{noise:h>=128?1800:3200,vol:g.def.perTick?.07:.2}); },
  click(){ tone(1100,.03,{vol:.05}); }, clunk(){ tone(110,.14,{to:60,vol:.2}); }, load(){ tone(420,.04,{vol:.06}); tone(300,.05,{vol:.06,when:.07}); },
  hit(){ tone(1500,.03,{type:'sine',vol:.08}); }, head(){ tone(2300,.05,{type:'sine',vol:.1}); }, kill(){ tone(150,.18,{type:'sine',to:70,vol:.25}); }, clank(){ tone(600,.08,{to:480,vol:.08}); }, dart(){ tone(500,.09,{type:'sine',to:320,vol:.12}); },
  boom(){ tone(0,.9,{noise:700,vol:.4}); }, zap(){ tone(90,.3,{type:'sawtooth',to:140,vol:.08}); }, good(){ tone(900,.06,{vol:.1}); tone(1300,.08,{vol:.1,when:.06}); }, spin(){ tone(120,.5,{type:'sawtooth',to:260,vol:.03}); }, hiss(){ tone(0,.7,{noise:6000,vol:.07}); }, hurt(){ tone(240,.1,{type:'triangle',to:120,vol:.15}); }};
