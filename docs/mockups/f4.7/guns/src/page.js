// Input, the clock, and the start.
let last=0, left=0; const view=$('view'), stage=$('stage');
const locked=()=>document.pointerLockElement===stage; let live=false;
const CODES={KeyW:'f',KeyS:'b',KeyA:'l',KeyD:'r',Space:'jump'}, held=new Set();
function press(code,on,e){
  if(CODES[code]) input[CODES[code]]=on?1:0; if(code==='ShiftLeft'||code==='ShiftRight') me.sneak=on; if(code==='ControlLeft') me.wantSprint=on; if(on) held.add(code); else held.delete(code);
  if(code==='Enter'){ me.trigger=on; if(on) me.clicks=1; } if(!on||e?.repeat) return;
  if(code==='KeyR') startReload(); else if(code==='KeyV') nextMode(); else if(code==='KeyB') me.lamp=!me.lamp; else if(code==='KeyN') toggleSwap(); else if(code==='KeyU') me.shoulder*=-1; else if(code==='F5'||code==='KeyC') nextView(); else if(code==='KeyG') post(); else if(code==='KeyT') skip(10); else if(code==='KeyM') sound.on=!sound.on; else if(code==='Escape'&&swap.open) toggleSwap(false);
  else if(/^Digit[1-9]$/.test(code)){ const d=GUNS[(hotbar.page||0)+ +code[5]-1]; if(d) choose(d.id); } else return; drawPanels();
}
addEventListener('keydown',e=>{ if(/INPUT|TEXTAREA|SELECT/.test(e.target.tagName)&&e.target.type!=='range') return; if(e.metaKey||e.altKey) return; if(e.code==='F5'&&e.ctrlKey) return; if(['Space','F5','ArrowUp','ArrowDown','ArrowLeft','ArrowRight','Tab'].includes(e.code)&&(live||e.code==='F5')) e.preventDefault(); if(e.ctrlKey&&live) e.preventDefault(); press(e.code,true,e); });
addEventListener('keyup',e=>press(e.code,false)); addEventListener('blur',()=>{ held.forEach(k=>press(k,false)); held.clear(); me.trigger=me.aiming=false; });
stage.addEventListener('mousedown',e=>{ e.preventDefault(); const r=stage.getBoundingClientRect(), dpr=window.devicePixelRatio||1; if(swap.open){ swapClick((e.clientX-r.left)*dpr/G.s,(e.clientY-r.top)*dpr/G.s); drawPanels(); return; }
  if(!live||!locked()){ const was=live; live=true; $('start').hidden=true; try{ const p=stage.requestPointerLock?.(); p?.catch?.(()=>{}); }catch{} if(!was) return; } if(e.button===0){ me.trigger=true; me.clicks=1; } if(e.button===2) me.aiming=true; });
addEventListener('mouseup',e=>{ if(e.button===0) me.trigger=false; if(e.button===2) me.aiming=false; }); stage.addEventListener('contextmenu',e=>e.preventDefault());
const want=[0,0]; addEventListener('mousemove',e=>{ const r=stage.getBoundingClientRect(), dpr=window.devicePixelRatio||1; swap.mouse=[(e.clientX-r.left)*dpr/G.s,(e.clientY-r.top)*dpr/G.s]; if(!live||swap.open||(!locked()&&e.target!==hud&&e.target!==view)) return; const k=.0022/(cam.first?mix(1,gun.zoom,me.aim):1); want[0]-=e.movementX*k; want[1]-=e.movementY*k; });
stage.addEventListener('wheel',e=>{ e.preventDefault(); if(swap.open) return; const i=GUNS.findIndex(d=>d.id===gun.def.id); choose(GUNS[(i+(e.deltaY>0?1:-1)+GUNS.length)%GUNS.length].id); drawPanels(); },{passive:false});
function look(dt){
  const s=1.6*dt; if(held.has('ArrowLeft')) want[0]+=s; if(held.has('ArrowRight')) want[0]-=s; if(held.has('ArrowUp')) want[1]+=s*.6; if(held.has('ArrowDown')) want[1]-=s*.6;
  const max=gun.def.spin?gun.def.spin.turn[onGun()?1:0]*rad*dt:Infinity, a=clamp(want[0],-max,max), b=clamp(want[1],-max,max);
  if(cam.was&&!cam.first){ cam.yaw+=a; cam.pitch=clamp(cam.pitch+b,-1.5,1.5); } else turn(a,b,dt); want[0]=clamp(want[0]-a,-.6,.6); want[1]=clamp(want[1]-b,-.6,.6);
}
function frame(dt){ stepFx(dt); const alpha=clamp(left/TICK), t=now()-TICK*(1-alpha); drawWorld(alpha,t,dt); drawHud(now()); livePanels(); }
function loop(ms){ if(!window.manual){ const dt=Math.min(.1,(ms-last)/1000||0); last=ms; look(dt); if(!swap.open){ left+=dt; while(left>=TICK){ step(); left-=TICK; } } frame(dt); } requestAnimationFrame(loop); }
(async()=>{ await loadImages(); hud=$('hud'); ctx=hud.getContext('2d'); readFont(); makeRange(); makeView(view); for(const g of Object.values(guns)) g.fill(); goTo('dummies'); $('start').onclick=()=>{}; $('mute').onclick=()=>{ sound.on=!sound.on; $('mute').setAttribute('aria-pressed',sound.on); $('mute').textContent=sound.on?'Placeholder tones on':'Placeholder tones off'; }; drawPanels(); requestAnimationFrame(loop); window.ready=true; })().catch(e=>{ document.body.prepend('Failed to start: '+e.message); throw e; });
