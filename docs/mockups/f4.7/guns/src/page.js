// Input, the clock, and the start.
let last=0; const view=$('view'), stage=$('stage');
// raw mouse steps, without the acceleration of the system, where the browser has them
function lock(){ openSound(); const ask=o=>{ try{ return stage.requestPointerLock?.(o); }catch{} }; const p=ask({unadjustedMovement:true}); p?.catch?.(()=>ask()?.catch?.(()=>{})); }
const locked=()=>document.pointerLockElement===stage; let live=false;
const CODES={KeyW:'f',KeyS:'b',KeyA:'l',KeyD:'r',Space:'jump'}, held=new Set();
// The trigger does not wait for the next tick: the tick runs at once, and the clock pays it back. So the shot is in the
// same frame as the click, and the rules still count whole ticks.
function pull(on){ me.trigger=on; if(!on) return; me.clicks=1; me.clickAt=now(); soon(); }
function soon(){ if(window.manual||swap.open||left<=0) return; early=left-TICK; step(); left-=TICK; early=0; }
function mute(){ sound.on=!sound.on; $('mute').setAttribute('aria-pressed',sound.on); $('mute').textContent=sound.on?'Placeholder sound on':'Placeholder sound off'; }
function still(){ prefs.still=!prefs.still; $('still').setAttribute('aria-pressed',prefs.still); if(prefs.still) vm.trauma=0; }
function press(code,on,e){
  if(CODES[code]) input[CODES[code]]=on?1:0; if(code==='ShiftLeft'||code==='ShiftRight') me.sneak=on; if(code==='ControlLeft') me.wantSprint=on; if(on) held.add(code); else held.delete(code);
  if(code==='Enter') pull(on); if(!on||e?.repeat) return;
  if(code==='KeyR') startReload(); else if(code==='KeyV') nextMode(); else if(code==='KeyB') me.lamp=!me.lamp; else if(code==='KeyN') toggleSwap(); else if(code==='KeyU') me.shoulder*=-1; else if(code==='F5'||code==='KeyC') nextView(); else if(code==='KeyG') post(); else if(code==='KeyT') skip(10); else if(code==='KeyM') mute(); else if(code==='KeyF') refill(); else if(code==='KeyI') sendPulse(); else if(code==='Escape'&&swap.open) toggleSwap(false);
  else if(/^Digit[1-9]$/.test(code)){ const d=GUNS[(hotbar.page||0)+ +code[5]-1]; if(d) choose(d.id); } else return; drawPanels();
}
addEventListener('keydown',e=>{ if(/INPUT|TEXTAREA|SELECT/.test(e.target.tagName)&&e.target.type!=='range') return; if(e.metaKey||e.altKey) return; if(e.code==='F5'&&e.ctrlKey) return; if(['Space','F5','ArrowUp','ArrowDown','ArrowLeft','ArrowRight','Tab'].includes(e.code)&&(live||e.code==='F5')) e.preventDefault(); if(e.ctrlKey&&live) e.preventDefault(); press(e.code,true,e); });
addEventListener('keyup',e=>press(e.code,false)); addEventListener('blur',()=>{ held.forEach(k=>press(k,false)); held.clear(); me.trigger=me.aiming=false; });
stage.addEventListener('mousedown',e=>{ e.preventDefault(); const r=stage.getBoundingClientRect(), dpr=window.devicePixelRatio||1; if(swap.open){ swapClick((e.clientX-r.left)*dpr/G.s,(e.clientY-r.top)*dpr/G.s); drawPanels(); return; }
  if(!live||!locked()){ const was=live; live=true; $('start').hidden=true; lock(); if(!was) return; } if(e.button===0) pull(true); if(e.button===2) me.aiming=true; });
addEventListener('mouseup',e=>{ if(e.button===0) me.trigger=false; if(e.button===2) me.aiming=false; }); stage.addEventListener('contextmenu',e=>e.preventDefault());
const want=[0,0]; addEventListener('mousemove',e=>{ const r=stage.getBoundingClientRect(), dpr=window.devicePixelRatio||1; swap.mouse=[(e.clientX-r.left)*dpr/G.s,(e.clientY-r.top)*dpr/G.s]; if(!live||swap.open||(!locked()&&e.target!==hud&&e.target!==view)) return; const k=.0022/(cam.first?Math.tan(35*rad)/Math.tan(camera.fov/2*rad):1); want[0]-=e.movementX*k; want[1]-=e.movementY*k; });
stage.addEventListener('wheel',e=>{ e.preventDefault(); if(swap.open) return; const i=GUNS.findIndex(d=>d.id===gun.def.id); choose(GUNS[(i+(e.deltaY>0?1:-1)+GUNS.length)%GUNS.length].id); drawPanels(); },{passive:false});
function look(dt){
  const s=1.6*dt; if(held.has('ArrowLeft')) want[0]+=s; if(held.has('ArrowRight')) want[0]-=s; if(held.has('ArrowUp')) want[1]+=s*.6; if(held.has('ArrowDown')) want[1]-=s*.6;
  const max=gun.def.spin?gun.def.spin.turn[onGun()?1:0]*rad*dt:Infinity, a=clamp(want[0],-max,max), b=clamp(want[1],-max,max);
  if(cam.was&&!cam.first){ cam.yaw+=a; cam.pitch=clamp(cam.pitch+b,-1.5,1.5); } else turn(a,b,dt); want[0]=clamp(want[0]-a,-.6,.6); want[1]=clamp(want[1]-b,-.6,.6);
}
function frame(dt){
  const alpha=clamp(left/TICK,-1,1), t=clock(); if(!window.manual) runCues(t); reloadStages(); feelStep(dt,alpha); stepFx(dt); drawWorld(alpha,t,dt); drawHud(t); livePanels(); soundStep();
}
function loop(ms){ if(!window.manual){ const dt=Math.min(.1,(ms-last)/1000||0); last=ms; look(dt); if(!swap.open){ left+=dt; while(left>=TICK){ left-=TICK; early=left; step(); } early=0; } frame(dt); times.push(dt*1000); if(times.length>600) times.shift(); } requestAnimationFrame(loop); }
const times=[];
(async()=>{ await loadImages(); hud=$('hud'); ctx=hud.getContext('2d'); readFont(); makeRange(); makeView(view); for(const g of Object.values(guns)) g.fill(); goTo('dummies'); $('start').onclick=()=>{}; $('mute').onclick=()=>{ mute(); $('mute').blur(); }; $('still').onclick=()=>{ still(); $('still').blur(); }; $('refill').onclick=()=>{ refill(); $('refill').blur(); }; drawPanels(); requestAnimationFrame(loop); window.ready=true; })().catch(e=>{ document.body.prepend('Failed to start: '+e.message); throw e; });
