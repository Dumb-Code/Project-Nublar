// Sound. Gunshots, blasts, shocks and the pump are CC0 recordings (src/sounds/SOURCES.md); the rest is made in code. Not the mod's sounds. Each shot is mixed once from layers into one buffer, as spec
// 12.3 wants: a sharp crack, a body, a low thump, gas, the mechanism, and a tail of generated echo.
//  crack [level, high-pass Hz, decay s]   body [level, start Hz, end Hz, decay]   thump [level, start Hz, end Hz, decay]
//  air [level, Hz, decay]   buzz [level, Hz, decay]   ring [level, [Hz...], decay]   mech [[at, level, Hz], ...]
//  tail [level, decay, Hz]   echo [s, ...]   drive: how hard the mix is pushed
const RATE=44100;
const seeded=s=>()=>{ s=(s*1664525+1013904223)>>>0; return s/2147483648-1; };
function synth(r,seed=1){
  const rnd=seeded(seed*7919+13), n=(d)=>d||0, len=Math.min(4,.08+Math.max(n(r.crack?.[2])*6,n(r.body?.[3])*5,n(r.thump?.[3])*4.5,n(r.air?.[2])*3,n(r.buzz?.[2])*2.5,...(r.mech||[]).map(m=>m[0]+.12),n(r.tail?.[1])*2.6)), N=Math.ceil(len*RATE), out=new Float32Array(N);
  const env=(t,d)=>Math.exp(-t/d);
  if(r.crack){ const [g,hz,d]=r.crack; let lp=0; const a=1-Math.exp(-tau*hz/RATE); for(let i=0;i<Math.min(N,d*8*RATE);i++){ const w=rnd(); lp+=a*(w-lp); out[i]+=(w-lp*.8)*g*env(i/RATE,d)*Math.min(1,i/12); } }
  if(r.body){ const [g,f0,f1,d]=r.body; let l1=0,l2=0; for(let i=0;i<Math.min(N,d*6*RATE);i++){ const t=i/RATE, f=f1+(f0-f1)*Math.exp(-t/(d*.35)), a=1-Math.exp(-tau*f/RATE); l1+=a*(rnd()-l1); l2+=a*(l1-l2); out[i]+=l2*2.6*g*env(t,d)*Math.min(1,i/30); } }
  if(r.thump){ const [g,f0,f1,d]=r.thump; let ph=0; for(let i=0;i<Math.min(N,d*6*RATE);i++){ const t=i/RATE; ph+=tau*(f1+(f0-f1)*Math.exp(-t/(d*.3)))/RATE; out[i]+=Math.sin(ph)*g*env(t,d)*Math.min(1,i/60); } }
  if(r.air){ const [g,hz,d]=r.air; let l=0,h=0; const a=1-Math.exp(-tau*hz/RATE), b=1-Math.exp(-tau*hz*.35/RATE); for(let i=0;i<N;i++){ const t=i/RATE, w=rnd(); l+=a*(w-l); h+=b*(l-h); out[i]+=(l-h)*1.7*g*env(t,d)*Math.min(1,t/.012); } }
  if(r.buzz){ const [g,hz,d]=r.buzz; let on=1, next=0; for(let i=0;i<Math.min(N,d*3*RATE);i++){ const t=i/RATE; if(i>=next){ on=rnd()>-.25?1:.15; next=i+(.004+.012*(rnd()+1))*RATE; } const s=((t*hz)%1)*2-1; out[i]+=(s*.5+rnd()*.7*(Math.abs(s)>.72?1:.1))*g*on*env(t,d); } }
  if(r.ring){ const [g,fs,d]=r.ring; for(const f of fs) for(let i=0;i<Math.min(N,d*6*RATE);i++) out[i]+=Math.sin(tau*f*i/RATE)*g*env(i/RATE,d); }
  for(const [at,g,hz,d=.012] of r.mech||[]){ const s=Math.floor(at*RATE); let l=0,b=0; const q=tau*hz/RATE; for(let i=0;i<d*9*RATE&&s+i<N;i++){ const t=i/RATE, w=rnd(); l+=q*b; const hp=w-l-b*.32; b+=q*hp; out[s+i]+=(b*1.5+Math.sin(tau*hz*1.51*t)*.4+Math.sin(tau*hz*2.27*t)*.22)*g*env(t,d)*Math.min(1,i/8); } }
  const k=r.drive||1; for(let i=0;i<N;i++) out[i]=Math.tanh(out[i]*k)/Math.tanh(Math.max(1,k*.8));
  if(r.tail){ const [g,d,hz]=r.tail; let l=0; const a=1-Math.exp(-tau*hz/RATE), pre=Math.floor(.018*RATE), taps=[.031,.047,.071,.103,.149,...(r.echo||[])]; const dry=out.slice(0,Math.floor(.12*RATE));
    for(const [q,t] of taps.entries()){ const s=Math.floor(t*RATE), e=g*(q<5?.34:.8)*Math.exp(-t/d); let lp=0; for(let i=0;i<dry.length&&s+i<N;i++){ lp+=a*.7*(dry[i]-lp); out[s+i]+=lp*e; } }
    for(let i=pre;i<N;i++){ const t=(i-pre)/RATE; l+=a*(rnd()-l); out[i]+=l*g*Math.exp(-t/d*2.2)*Math.min(1,t/.03)*1.3; } }
  const top=out.reduce((a,v)=>Math.max(a,Math.abs(v)),0); if(top>1) for(let i=0;i<N;i++) out[i]/=top;
  const cut=Math.floor(.01*RATE); for(let i=0;i<cut;i++) out[N-1-i]*=i/cut; return out;
}
// ---- everything that is not a shot
const RECIPES={
  dry:{mech:[[0,.5,2100],[.018,.25,1300]]}, magOut:{mech:[[0,.5,900],[.035,.4,560,.02]],air:[.06,1600,.05]}, magIn:{mech:[[0,.35,700,.02],[.03,.95,430,.03],[.034,.5,1700]],thump:[.35,160,90,.05]},
  boltBack:{mech:[[0,.4,1500],[.03,.3,1150,.02],[.07,.5,820]]}, boltFwd:{mech:[[0,.85,980,.022],[.012,.7,2300],[.03,.25,1500]],thump:[.3,190,110,.04]}, slap:{mech:[[0,.8,600,.02],[.02,.7,1900]],thump:[.3,170,100,.04]},
  pumpBack:{mech:[[0,.75,640,.03],[.05,.6,900,.02],[.06,.3,1700]],thump:[.45,150,85,.05],air:[.1,1400,.06]}, pumpFwd:{mech:[[0,.5,800,.02],[.045,1,520,.035],[.05,.6,1500]],thump:[.6,170,80,.06]},
  leverOut:{mech:[[0,.6,1250,.018],[.05,.5,780,.025],[.085,.35,2100]],thump:[.2,180,110,.04]}, leverIn:{mech:[[0,.45,900,.02],[.05,.95,640,.03],[.06,.6,1850]],thump:[.45,170,85,.05]},
  shellIn:{mech:[[0,.35,520,.02],[.045,.7,1250,.015],[.055,.35,2300]],thump:[.18,200,120,.03]}, roundIn:{mech:[[0,.3,1500,.02],[.04,.65,2200,.012]],ring:[.05,[3100,4270],.05]},
  tinkle:{ring:[.24,[4180,5630,7120],.07],mech:[[0,.12,4300,.008]]}, shellDrop:{mech:[[0,.3,900,.02],[.09,.18,1100,.016]]}, tubeDrop:{mech:[[0,.7,260,.05],[.16,.5,310,.04],[.27,.3,350,.03]],thump:[.4,120,80,.08]},
  hingeOpen:{mech:[[0,.6,1150,.02],[.06,.4,640,.03]]}, hingeShut:{mech:[[0,1,760,.03],[.008,.7,2000]],thump:[.35,190,100,.05]}, latch:{mech:[[0,.6,1700],[.03,.4,1200]]}, clack:{mech:[[0,.8,1350,.016],[.05,.55,980,.02]]},
  gasIn:{air:[.5,4200,.32],mech:[[0,.3,1500]]}, lidOpen:{mech:[[0,.7,480,.035],[.07,.5,900,.03]]}, lidShut:{mech:[[0,1.1,380,.045],[.01,.8,1200,.02]],thump:[.6,140,70,.08]}, belt:{mech:Array.from({length:9},(_,i)=>[i*.045,.4,2300+(i%3)*260,.012])},
  cloth:{air:[.16,900,.09]}, shoulder:{mech:[[.02,.6,300,.04],[.1,.35,900]],air:[.18,700,.14]},
  hit:{crack:[.5,3000,.006],mech:[[0,.7,1750,.018]]}, head:{mech:[[0,.7,2500,.02]],ring:[.3,[2640,3960],.07]}, kill:{thump:[.7,210,74,.13],mech:[[0,.8,1300,.02],[.055,.8,1950,.03]],ring:[.16,[1310,1965],.12]},
  thud:{thump:[.7,120,60,.09],body:[.5,900,200,.05]}, dust:{body:[.7,1500,300,.05],crack:[.3,2600,.006]}, clank:{ring:[.3,[1370,2210,3350],.09],mech:[[0,.8,1500,.02]]}, wood:{mech:[[0,.8,540,.03]],body:[.6,1300,350,.05]}, glass:{ring:[.16,[3900,5200,6700,8100],.12],crack:[.7,5200,.03]},
  stick:{mech:[[0,.7,820,.02]],thump:[.4,170,95,.04]}, pain:{thump:[.6,210,110,.09],body:[.4,900,260,.07]}, good:{ring:[.3,[880,1320],.07],mech:[[.07,.4,1800]]},
  jam:{mech:[[0,.9,420,.03],[.05,.7,560,.03],[.11,.5,380,.04]]}, hiss:{air:[.55,5200,.5]}, ready:{ring:[.12,[1760],.05],mech:[[0,.3,2600]]},
  shock:{crack:[1.1,5200,.02],buzz:[1.1,104,.6],body:[.35,6400,2200,.2],tail:[.06,.3,3800],drive:2.4}, crackle:{buzz:[.6,128,.16],crack:[.4,5200,.01],drive:1.6},
  netOpen:{air:[.4,1100,.22],mech:[[.03,.2,1800,.04]]}, netWrap:{air:[.3,800,.12],thump:[.5,140,80,.07],mech:[[.02,.4,700,.04]]}, burn:{air:[.5,3000,.9]},
  boom:{crack:[1,1500,.02],body:[1.6,1500,70,.55],thump:[1.8,78,22,.8],tail:[.8,2.4,700],echo:[.42,.8],drive:3.4}, boomSmall:{crack:[1,2200,.014],body:[1.3,2200,110,.3],thump:[1.3,110,34,.42],tail:[.5,1.3,1100],drive:3},
  pulse:{mech:[[0,1,1500,.014],[.17,1,2100,.014],[.34,1,2900,.014]],drive:1.5}, fizzle:{air:[.3,4600,.25],buzz:[.3,150,.12]},
};
const sound={on:true,ctx:null,bank:{},voices:[]};
const recipeOf=id=>RECIPES[id]||(id.endsWith(':quiet')?hush(FEEL[id.slice(0,-6)].sound):FEEL[id]?.sound);
// with a silencer: no crack, a soft puff, the mechanism stays
const hush=s=>({crack:[.12,2400,.004],body:[.4,1500,500,.05],thump:[(s.thump?.[0]||.5)*.35,140,80,.06],air:[.2,2600,.09],mech:(s.mech||[]).map(([t,g,f])=>[t,g*1.5,f]),tail:[.03,.2,1200],drive:1.2});
for(const [id,r] of Object.entries(RECIPES)) if(id!=='glass') delete r.ring;   // pure tones read as chimes: casings, hit markers and loading are plain clicks
function buffer(id){ return sound.bank[id]??=(()=>{ const r=recipeOf(id), d=synth(r,id.length+id.charCodeAt(0)), b=sound.ctx.createBuffer(1,d.length,RATE); b.copyToChannel(d,0); return b; })(); }
const silent=c=>c.createBuffer(1,64,RATE);
function openSound(){
  if(sound.ctx) return sound.ctx; const c=sound.ctx=new (window.AudioContext||window.webkitAudioContext)({latencyHint:'interactive'}); const squeeze=c.createDynamicsCompressor(); squeeze.threshold.value=-5; squeeze.ratio.value=3; squeeze.attack.value=.002; squeeze.release.value=.16; sound.out=c.createGain(); sound.out.gain.value=1; sound.out.connect(squeeze).connect(c.destination);
  for(const id of soundIds()){ const k=srcOf(id); if(k) loadSound(k,id); }
  setTimeout(()=>{ for(const gid of Object.keys(BAKED.gunWeapon||{})) warmWeapon(gid); },200);   // decode the picked recordings now, the rest when first played
  const loop=(make)=>{ const g=c.createGain(); g.gain.value=0; g.connect(sound.out); make(g); return g; };
  sound.motor=c.createOscillator(); sound.motor.type='sawtooth'; sound.motor2=c.createOscillator(); sound.motor2.type='square'; const f=c.createBiquadFilter(); f.type='lowpass'; f.frequency.value=1500; sound.motorGain=c.createGain(); sound.motorGain.gain.value=0; sound.motor.connect(f); sound.motor2.connect(f); f.connect(sound.motorGain).connect(sound.out); sound.motor.start(); sound.motor2.start();
  sound.hum=loop(g=>{ const o=c.createOscillator(); o.type='sawtooth'; o.frequency.value=100; const q=c.createBiquadFilter(); q.type='bandpass'; q.frequency.value=420; o.connect(q).connect(g); o.start(); });
  sound.fizz=loop(g=>{ const n=c.createBufferSource(), b=c.createBuffer(1,RATE,RATE), d=b.getChannelData(0); for(let i=0;i<d.length;i++) d[i]=Math.random()*2-1; n.buffer=b; n.loop=true; const q=c.createBiquadFilter(); q.type='bandpass'; q.frequency.value=3200; n.connect(q).connect(g); n.start(); });
  return c;
}
// Recordings only. Each sound id can come from several sources; the Sounds tab picks one per id and keeps the picks in the browser.
const SETS=BAKED.soundSets||{}, FIRST=['cod_mw2022','cod_mw2','tacz'], SOURCES=[...FIRST.filter(k=>k in SETS),...Object.keys(SETS).filter(k=>!FIRST.includes(k)&&k!=='cc0').sort(),...Object.keys(SETS).filter(k=>k==='cc0')];
const ALIAS={dan:['lind',1.15],flare:['gl',1.3]};   // used only when no source has the sound itself
let picks={}; try{ picks=JSON.parse(localStorage.getItem('nublarSoundPicks')||'{}'); }catch(e){}
// a pick of the form clip:<gun>/<kind>/<hash> is one clip from the clip bank, assigned by hand in the Sounds tab
const useClip=(id,key)=>{ (SETS['clip:'+key]??={})[id]=BAKED.bankData[key]; };
for(const [id,k] of Object.entries(picks)) if(typeof k==='string'&&k.startsWith('clip:')&&BAKED.bankData?.[k.slice(5)]) useClip(id,k.slice(5));
const soundIds=()=>[...new Set(SOURCES.flatMap(k=>Object.keys(SETS[k])))];
const sourcesOf=id=>SOURCES.filter(k=>id in SETS[k]);
const srcOf=id=>picks[id]&&SETS[picks[id]]&&id in SETS[picks[id]]?picks[id]:sourcesOf(id)[0];
function pickSound(id,k){ picks[id]=k; try{ localStorage.setItem('nublarSoundPicks',JSON.stringify(picks)); }catch(e){} if(id==='whine'&&sound.whine){ sound.whine.stop(); sound.whine=null; } }
const decoded={};
function loadSound(k,id){ const key=k+'/'+id; if(decoded[key]) return decoded[key]; const bin=atob(SETS[k][id]), u=new Uint8Array(bin.length); for(let i=0;i<bin.length;i++) u[i]=bin.charCodeAt(i);
  return decoded[key]=openSound().decodeAudioData(u.buffer).then(b=>decoded[key].buffer=b).catch(()=>null); }
function playBuffer(b,{vol=1,rate=1,at}={}){ const c=sound.ctx, t=c.currentTime; sound.voices=sound.voices.filter(v=>v.end>t); if(sound.voices.length>=40) sound.voices.shift().s.stop();
  const s=c.createBufferSource(), g=c.createGain(); s.buffer=b; s.playbackRate.value=rate; const far=at?at.distanceTo(camera.position):0; g.gain.value=vol/(1+far*far/900);
  if(far>24){ const f=c.createBiquadFilter(); f.type='lowpass'; f.frequency.value=Math.max(500,9000-far*110); s.connect(f).connect(g); } else s.connect(g); g.connect(sound.out); s.start(); const v={s,g,end:t+b.duration}; sound.voices.push(v); return v; }
function audition(id,k){ const c=openSound(); if(c.state==='suspended') c.resume(); sound.voices.forEach(v=>{ try{ v.s.stop(); }catch(e){} }); sound.voices=[]; Promise.resolve(loadSound(k,id)).then(b=>b&&playBuffer(b)); }
// ---- layered shots. A weapon of the bank is a set of layers (crack, body, thump, mechanism, tail), each with a few variations.
// One shot plays one variation of every layer that is switched on, all at the same pitch; the tail of the last shot is cut when the next one fires.
const BANK=BAKED.bank||{}; let bankPicks={}; try{ bankPicks=JSON.parse(localStorage.getItem('nublarBankPicks')||'{}'); }catch(e){}
const saveBank=()=>{ try{ localStorage.setItem('nublarBankPicks',JSON.stringify(bankPicks)); }catch(e){} };
const weaponOf=gid=>gid in bankPicks?(bankPicks[gid].w in BANK?bankPicks[gid].w:null):BAKED.gunWeapon?.[gid];
function layerOn(gid,kind,i){ const w=BANK[weaponOf(gid)], l=w[kind][i], set=bankPicks[gid]?.on?.[kind]; if(set) return set.includes(i);
  if(l.role==='mech') return false;                                                                   // the mockup plays its own pump, bolt and lever
  if(l.role==='tail') return i===w[kind].findIndex(x=>x.role==='tail'&&x.db===Math.max(...w[kind].filter(y=>y.role==='tail').map(y=>y.db))); return true; }
function setLayer(gid,kind,i,on){ const w=BANK[weaponOf(gid)], p=bankPicks[gid]??={w:weaponOf(gid)}; p.on??={}; p.on[kind]??=w[kind].map((_,k)=>k).filter(k=>layerOn(gid,kind,k)); p.on[kind]=p.on[kind].filter(k=>k!==i); if(on) p.on[kind].push(i); saveBank(); }
function setWeapon(gid,w){ bankPicks[gid]={w}; saveBank(); warmWeapon(gid); }
const bankKey=(w,c)=>w+'/'+c;
function loadClip(key){ if(decoded[key]) return decoded[key]; const bin=atob(BAKED.bankData[key]), u=new Uint8Array(bin.length); for(let i=0;i<bin.length;i++) u[i]=bin.charCodeAt(i); return decoded[key]=openSound().decodeAudioData(u.buffer).then(b=>decoded[key].buffer=b).catch(()=>null); }
function warmWeapon(gid){ const k=weaponOf(gid), w=BANK[k]; if(w) for(const l of [...w.fire,...w.quiet]) for(const c of l.clips) loadClip(bankKey(k,c)); }
const lastClip={}; let tails=[];
function bankShot(gid,quiet,{vol=1,at,solo}={}){ const k=weaponOf(gid), w=BANK[k]; if(!w) return false; const kind=quiet&&w.quiet.length?'quiet':'fire'; if(quiet&&!w.quiet.length) return false;
  const c=openSound(); if(c.state==='suspended') c.resume(); const t=c.currentTime, rate=.97+Math.random()*.06; let any=false;
  for(const v of tails){ v.g.gain.setTargetAtTime(0,t,.035); try{ v.s.stop(t+.25); }catch(e){} } tails=[];
  w[kind].forEach((l,i)=>{ if(solo!==undefined?solo!==i:!layerOn(gid,kind,i)) return; let pick=l.clips[Math.floor(Math.random()*l.clips.length)]; if(l.clips.length>1&&pick===lastClip[k+kind+i]) pick=l.clips[(l.clips.indexOf(pick)+1)%l.clips.length]; lastClip[k+kind+i]=pick;
    const b=loadClip(bankKey(k,pick)).buffer; if(!b) return; const v=playBuffer(b,{vol:vol*(l.role==='tail'?.7:.85),rate,at}); if(l.role==='tail'&&v) tails.push(v); any=true; });
  return any||true; }
const playedAt={};
function hear(id,{vol=1,rate=1,at,gap=0}={}){
  const k=srcOf(id); if(!sound.on||window.manual||!k) return;
  const c=openSound(); if(c.state==='suspended') c.resume(); const t=c.currentTime; if(gap&&t-(playedAt[id]||-9)<gap) return; playedAt[id]=t;
  const b=loadSound(k,id).buffer; if(b) playBuffer(b,{vol,rate:rate*(.965+Math.random()*.07),at});
}
// once a frame: motors and hums follow what the gun does
function soundStep(){
  if(!sound.ctx||window.manual) return; const c=sound.ctx, t=c.currentTime, set=(p,v)=>p.setTargetAtTime(sound.on?v:0,t,.03), s=gun.def.spin?gun.spin:0;
  sound.motor.frequency.setTargetAtTime(60+s*330,t,.03); sound.motor2.frequency.setTargetAtTime(31+s*166,t,.03); const wb=srcOf('whine')&&loadSound(srcOf('whine'),'whine').buffer; if(!sound.whine&&wb){ const w=sound.whine=c.createBufferSource(); w.buffer=wb; w.loop=true; sound.whineGain=c.createGain(); sound.whineGain.gain.value=0; w.connect(sound.whineGain).connect(sound.out); w.start(); }
  // M134: the gun's roar is one loop while rounds leave, then a cool-down tail (research: never per-round rifle shots)
  const lb=srcOf('mgLoop')&&loadSound(srcOf('mgLoop'),'mgLoop').buffer; if(lb&&!sound.mg){ const n=sound.mg=c.createBufferSource(); n.buffer=lb; n.loop=true; sound.mgGain=c.createGain(); sound.mgGain.gain.value=0; n.connect(sound.mgGain).connect(sound.out); n.start(); }
  if(sound.mg){ const firing=performance.now()<(sound.mgUntil||0); sound.mgGain.gain.setTargetAtTime(sound.on&&firing?.9:0,t,.02); if(sound.mgWas&&!firing) hear('mgTail',{vol:.8}); sound.mgWas=firing; }
  if(sound.whine){ sound.whine.playbackRate.setTargetAtTime(.55+.45*s,t,.05); set(sound.whineGain.gain,s>0?.25+.45*s:0); } set(sound.motorGain.gain,0);
  set(sound.hum.gain,0); const f=flying.find(q=>q.kind==='burning'||q.kind==='flare'||q.kind==='rocket'); set(sound.fizz.gain,f?(f.kind==='rocket'?.5:.16)/(1+f.pos.distanceTo(camera.position)**2/160):0);
}
const play={
  shot(g,own=true,at){ if(!sound.on||window.manual) return; if(g.def.id==='m134'&&srcOf('mgLoop')){ sound.mgUntil=performance.now()+140; return; }
    if(!g.heavyDart&&bankShot(g.now.gl?'gl':g.def.id,!g.now.gl&&g.has('quiet'),{vol:own?1:.5,at})) return;
    const id=g.now.gl?'gl':g.heavyDart?'dartgas':g.has('quiet')?g.def.id+':quiet':g.def.id; hear(id,{vol:own?(g.def.perTick?.5:1):.5,at}); },
  click(){ hear('dry'); }, load(){ hear('latch',{vol:.6}); }, clunk(){ hear('jam'); }, boom(at,big){ hear(big?'boom':'boomSmall',{vol:1.3,at}); }, zap(at){ hear('shock',{at,gap:.05}); }, good(){ hear('good'); }, hiss(){ hear('hiss'); }, hurt(){ hear('pain',{gap:.08}); },
  hit(){ hear('hit',{vol:.55,gap:.045}); }, head(){ hear('head',{vol:.6,gap:.045}); }, kill(){ hear('kill',{vol:.8}); }, clank(){ hear('clank',{vol:.6,gap:.04}); }, dart(){ hear('stick',{vol:.8}); }};
