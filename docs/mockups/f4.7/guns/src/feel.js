// How each gun feels in the hand, modelled on guns of shipped shooters. Everything in FEEL is "feel tuning, to be
// confirmed in play"; the values panel lists it. Damage, fire times, reload times, spread and the size of the recoil come
// from the spec and stay in data.js.
//
//  ref    the reference gun, and a second one for one quality
//  real   numbers taken from the code or data files of that game (research_notes, feel_numbers_from_code.md, and the public
//         source at the commits named there). told: from the reference's described behaviour, not from data
//  kg     felt weight. It sets how slowly the body starts and stops with the gun
//  sway   [share of a turn that the gun lags behind, spring in Hz, damping]
//  pose   spring that carries the gun between places: [Hz, damping]. Low and under 1 = slow with an overshoot
//  back   how far a shot pushes the gun back, in cm. rise: muzzle rise of the gun model, degrees. roll: round the barrel
//  kick   spring of that push: [Hz, damping]
//  keep   share of the recoil that stays in the aim. The player has to pull it down
//  climb  recoil shape of a run of shots: [up, side] of each shot, a share of the spec's recoil. The last six repeat
//  shake  trauma of one shot, 0 to 1. The view turns by trauma squared. fov: short widening of the view, degrees
//  flash  [size in blocks, spikes, colour], 0 for none. smoke: puffs that stay at the muzzle
//  throw  how hard a kill throws a player-size target, blocks a second. flinch: share of the normal flinch
//  sound  see sound.js
const SOURCE={hz:1.283,damp:.558};                             // Source SDK 2013 gamemovement.cpp: view punch damping 9, spring 65
const BOB={cycle:.45,full:8,side:.012,up:.0085};               // HL2 basehlcombatweapon_shared.cpp: 0.45 s a step at 320 units (8 blocks) a second
const wander=(side,up=1)=>side.map((s,i)=>[typeof up==='number'?up:up[i%up.length],s]);
const FEEL={
dan:{who:'A light, quiet, careful tool',ref:['Metal Gear Solid 3, Mk22','theHunter air rifles: the wait for the effect'],real:[],told:['near silent, almost no kick, one slow round at a time'],
  kg:3.2,sway:[.34,2.2,.62],pose:[4.2,.72],back:2,rise:2,roll:0.8,kick:[7,.6],keep:.1,climb:wander([.3,-.2]),shake:0,fov:0,flash:0,smoke:1,throw:1,
  sound:{crack:[.1,5200,.004],body:[.34,2600,900,.05],thump:[.12,210,120,.05],air:[.3,5200,.28],mech:[[.02,.12,1900]],tail:[.02,.12,2600],drive:1}},
lind:{who:'A heavy air rifle: a deep thunk and a long, slow barrel',ref:['Half-Life 2, crossbow',''],real:['view punch 2° (weapon_crossbow.cpp): the spec has 1°, so the gun model makes up for it','bolt speed 2,500 units = 62 blocks a second; ours flies 80'],told:['heavy hand loading, one bolt'],
  kg:5.4,sway:[.55,1.25,.55],pose:[3.1,.66],back:6,rise:5,roll:1,kick:[5.2,.558],keep:.14,climb:wander([-.4,.3]),shake:.1,fov:0,flash:0,smoke:2,throw:1,
  sound:{crack:[.12,3000,.006],body:[.6,1100,300,.09],thump:[.62,150,62,.13],air:[.2,3000,.5],mech:[[.05,.16,900],[.09,.1,620]],tail:[.05,.3,1200],drive:1.3}},
net:{who:'A hollow thump that shoves you; the head springs open',ref:['Primal Carnage, net gun','Team Fortress 2 single-shot launchers'],real:['launcher shake 0.5 of a pistol (GTA V weapons.meta, grenade launcher)'],told:['hollow thump, a shove, a long wait for the next net'],
  kg:4.6,sway:[.48,1.5,.5],pose:[3.4,.62],back:10,rise:7.5,roll:-4,kick:[3.6,.42],keep:.2,climb:wander([.6,.6]),shake:.34,fov:1.4,flash:0,smoke:5,throw:2,
  sound:{crack:[.05,1500,.01],body:[.5,520,140,.16],thump:[1,118,46,.3],air:[.22,1600,.35],mech:[[.03,.3,430],[.07,.25,350],[.12,.18,520]],tail:[.1,.45,700],drive:1.6}},
taser:{who:'A sharp gas crack-thunk; the shock belongs to the hit',ref:['Half-Life 2, crossbow: a bolt that flies and sticks',''],real:['bolt speed 2,500 units = 62 blocks a second; the spec has 54 (2.7 a tick)'],told:['stick, then effect; much shorter reload than the crossbow'],
  kg:3,sway:[.3,2.5,.66],pose:[4.6,.76],back:4.2,rise:3.6,roll:2.4,kick:[9,.5],keep:.05,climb:wander([.8,-.8]),shake:.08,fov:0,flash:0,smoke:1,throw:1,
  sound:{crack:[.75,7600,.004],body:[.16,3400,1500,.03],thump:[.34,240,130,.045],air:[.34,6400,.2],buzz:[.16,150,.06],mech:[[.05,.3,2600],[.08,.16,1500]],drive:1.3}},
rod:{who:'A jab: you lunge, it crackles',ref:['Half-Life 2, stun baton of the Metrocops',''],real:['a hit throws the view 16° and rolls it 2° (weapon_stunstick.cpp): here the target gets that flinch'],told:['swing with a crackle, sparks on contact'],
  kg:2.2,sway:[.26,3,.6],pose:[5,.7],back:-3,rise:-2,roll:3,kick:[6,.5],keep:0,climb:wander([0]),shake:.12,fov:.6,flash:[.3,7,'#b7e6ff'],smoke:0,throw:1,flinch:2,
  sound:{crack:[.6,5200,.02],body:[.2,5200,1800,.1],thump:[.2,120,70,.08],buzz:[.95,118,.46],mech:[[.02,.1,1500]],tail:[.03,.2,4200],drive:2.6}},
flare:{who:'A pop, a red bloom and a lazy arc',ref:['Far Cry 2, flare pistol',''],real:['break-open order: open at once, shell in at 76 %, shut after it counts (TACZ double barrel 0.93, 1.23, 1.33 of 1.6 s)'],told:['pop, slow bright arc, light and smoke where it lands'],
  kg:1.1,sway:[.2,3.4,.52],pose:[6.2,.62],back:5,rise:20,roll:5,kick:[4.6,.5],keep:.12,climb:wander([.7,.7]),shake:.16,fov:.6,flash:[.55,6,'#ff5a3c'],smoke:4,throw:1.5,
  sound:{crack:[.3,1900,.01],body:[.7,1500,420,.11],thump:[.6,230,84,.12],air:[.24,3600,.75],mech:[[.06,.08,2400]],tail:[.12,.5,1500],drive:1.7}},
spas:{who:'Violence. A huge kick and a slow, heavy pump',ref:['Half-Life 2, shotgun','Doom, super shotgun: the blast throws things back'],real:['view roll and yaw up to ±2° a shot (weapon_shotgun.cpp)','recovery spring 1.28 Hz, damping 0.56 (view punch)','pump 0.53 s, shell counts at 0.45 of 0.65 s (TACZ SPAS-12)','shake 2.0, the largest hand gun (GTA V, pump shotgun)'],told:['Doom: hits stagger and shove'],
  kg:4.4,sway:[.42,1.5,.58],pose:[3.9,.62],back:13.5,rise:13,roll:-4.5,kick:[3.7,.558],keep:.3,climb:wander([.8,-.5,.9,.3]),shake:.52,fov:2.6,flash:[1.15,11,'#ffc870'],smoke:4,throw:6.5,flinch:1.8,
  sound:{crack:[.85,2600,.008],body:[1.1,3400,320,.2],thump:[1.1,125,42,.26],mech:[[.03,.1,1200]],tail:[.34,.95,1700],drive:3.2}},
uts:{who:'A bullpup that shoves straight back. Slow to swing',ref:['Call of Duty, KSG',''],real:['pump 0.55 s, forward after 0.33 s (TACZ M870): slowed to our 0.8 s a shot'],told:['straight push, slow pump, heavy swing'],
  kg:6,sway:[.5,1.15,.68],pose:[3,.74],back:18,rise:5.2,roll:1.6,kick:[2.9,.6],keep:.22,climb:wander([-.4,.3,-.3,.4],.8),shake:.46,fov:2,flash:[.95,8,'#ffb765'],smoke:3,throw:6,flinch:1.6,
  sound:{crack:[.5,1700,.01],body:[1.15,1700,190,.24],thump:[1.25,92,36,.32],mech:[[.05,.2,700],[.1,.16,540]],tail:[.26,.8,950],drive:2.8}},
m16:{who:'A crisp burst that climbs a little and comes back',ref:['Call of Duty 4, M16A4',''],real:['magazine in at 91 % of a reload with rounds left, at 66 % when empty, then the charge (TACZ M4A1 1.27/1.40, 1.23/1.87)','per shot 0.55° (TACZ M4) next to our 0.6°'],told:['tight burst, short forced pause, crisp return'],
  kg:3.4,sway:[.3,2.4,.74],pose:[5.2,.8],back:3.8,rise:2.5,roll:1.4,kick:[9.5,.66],keep:.18,climb:[[1,.1],[.95,.35],[.8,-.3],[1,-.1],[.95,.3],[.8,-.25]],shake:.15,fov:.5,flash:[.62,5,'#ffdc96'],smoke:1,throw:3,
  sound:{crack:[1.1,5200,.005],body:[.75,5200,900,.075],thump:[.46,190,74,.08],mech:[[.035,.24,2900],[.055,.16,2300]],tail:[.2,.5,3000],drive:2.6}},
sg:{who:'A fast chatter that climbs and wanders. Quick to swing',ref:['Counter-Strike 2, SG 553','Apex Legends, R-301: light and fast'],real:['kick direction spreads over 60°, size 28 ±2 (weapon_sg556 in weapons.vdata): the side share of the shape','settles 0.45 s after a shot, standing','tracer every 3rd round'],told:['the order of the shape: up first, then to one side, then back. CS2 keeps the drawn pattern in the engine, not in the file'],
  kg:2.9,sway:[.22,3.1,.58],pose:[6,.68],back:6,rise:4.6,roll:4,kick:[8,.5],keep:.42,climb:[[1.25,0],[1.2,.2],[1.15,.45],[1.1,.65],[1.05,.85],[1,.95],[.9,.5],[.85,-.4],[.9,-.95],[.85,-1],[.9,-.3],[.85,.75]],shake:.17,fov:.45,flash:[.5,4,'#ffca78'],smoke:1,throw:3,
  sound:{crack:[.8,3600,.005],body:[.85,3300,560,.06],thump:[.62,150,62,.07],ring:[.1,[1240,1890],.05],mech:[[.03,.34,1700],[.048,.3,1250]],tail:[.14,.34,2000],drive:3.4}},
marlin:{who:'A slow, heavy boom and a lever that you throw',ref:['Hunt: Showdown, Winfield','Red Dead Redemption 2, lever-action rifles'],real:['lever out 0.08, round out 0.12, lever in 0.28 of 0.45 s (TACZ M1866): stretched to our 0.6 s a shot'],told:['shot, then a deliberate lever throw; one round at a time through the gate'],
  kg:4,sway:[.4,1.6,.52],pose:[3.8,.6],back:10.5,rise:15.5,roll:2.6,kick:[2.7,.5],keep:.26,climb:wander([.5,.35,.6]),shake:.4,fov:1.9,flash:[.9,7,'#ffb45a'],smoke:7,throw:5,flinch:1.6,
  sound:{crack:[.7,1900,.009],body:[1,1500,210,.28],thump:[1.15,108,38,.36],mech:[],tail:[.4,1.3,1100],drive:2.4}},
boar:{who:'An event. One shot and the ground shakes',ref:['Battlefield, .50 anti-materiel rifles','Halo, sniper rifle'],real:['kick 5.5° up, 1.25° side (TACZ M95): the spec has 5.5 and 1','recovery spring 1.28 Hz, damping 0.56 (Source view punch; HL2 .357 punches 8°)','reload 2.8 counts, 4.07 ready (TACZ M95): the spec has 2.9 and 4.0'],told:['long recovery, slow bolt, heavy scope sway'],
  kg:14,sway:[.8,.85,.46],pose:[1.9,.5],back:23,rise:17,roll:-5,kick:[1.75,.558],keep:.34,climb:wander([.7,-.6]),shake:.95,fov:5.5,flash:[1.8,14,'#ffd08a'],smoke:7,dust:1,throw:12,flinch:3,
  sound:{crack:[1.5,2600,.012],body:[1.5,2600,110,.5],thump:[1.7,86,25,.75],mech:[],tail:[.62,2.6,900],drive:4.2,echo:[.34,.62,1.05]}},
paratus:{who:'A steady marksman rifle with a firm thump',ref:['Halo: Reach, DMR','Apex Legends, G7 Scout'],real:['magazine order as TACZ SVD and M4A1: in at 91 % (rounds left), 66 % (empty)'],told:['steady single thumps, clean sight picture, quick next shot when you wait for the settle'],
  kg:5.6,sway:[.46,1.5,.82],pose:[3.5,.86],back:8,rise:5.6,roll:1.2,kick:[5.4,.74],keep:.16,climb:wander([.25,-.25]),shake:.32,fov:1.3,flash:[.78,6,'#ffe2a6'],smoke:2,throw:4,flinch:1.3,
  sound:{crack:[1.1,3900,.007],body:[1,2700,360,.15],thump:[.95,132,50,.18],mech:[[.045,.2,1500],[.075,.18,1050]],tail:[.34,1.05,2200],drive:2.6}},
m134:{who:'A whine into a roar. The whole view shakes',ref:['Team Fortress 2, Minigun','Deep Rock Galactic, Lead Storm; Halo detached turret in third person'],real:['spin-up 0.75 s (TF2), spin-down 1.15 s (TF2; ours 1.2)','spread tightens over the first second (TF2)','half speed while firing (Lead Storm)','barrels turn 900° a second and coast (Quake III)','shake 0.67 of a pistol, all the time (GTA V)','belt reload: cover open 0.40, belt off 1.10, belt in 3.53, cover shut 4.50 s (TACZ M249)'],told:[],
  kg:20,sway:[.7,.95,.7],pose:[2.2,.7],back:2.6,rise:0.9,roll:1.4,kick:[13,.35],keep:.12,climb:[[1,.3],[1,-.6],[1,.9],[1,-.2],[1,-.9],[1,.5],[1,.2]],shake:.07,hold:.44,fov:.05,flash:[.85,6,'#ffc266'],smoke:0,throw:3,flinch:.5,
  sound:{crack:[.6,2900,.004],body:[.85,2100,420,.045],thump:[.75,118,56,.055],mech:[[.012,.16,820]],tail:[.1,.26,1500],drive:4}},
at4:{who:'Shoulder it, a whoosh, a distant blast',ref:['Half-Life 2, RPG: shouldered launch, smoke trail','Quake III rocket and blast; Battlefield single-use launchers: discard, back blast'],real:['kick 2.5° up, 0.4° side (TACZ RPG-7): the spec has the same','blast shake about 1 s, falls with the square (Source, UTIL_ScreenShake 25/150/1.0)'],told:['throw the tube away, shoulder the next'],
  kg:7.5,sway:[.62,1.05,.6],pose:[2.4,.6],back:8,rise:-5,roll:6,kick:[2.3,.5],keep:.1,climb:wander([.5]),shake:.62,fov:3.4,flash:[.8,10,'#ffd9a0'],smoke:3,dust:1,throw:14,flinch:2,
  sound:{crack:[.9,3200,.01],body:[1.2,4200,500,.34],thump:[1,96,34,.4],air:[1,2800,1.1],mech:[],tail:[.4,1.4,1500],drive:2.8}},
};
// The other things that a gun can fire
FEEL.gl={...FEEL.net,who:'40 mm: a hollow thoomp',ref:['Battlefield, M320','Call of Duty, M203'],real:['shell in at 1.78 of 3.04 s (TACZ M320): ours 1.8 of 3.0','shake 0.5 of a pistol (GTA V)'],told:['hollow thoomp, slow arc'],back:9,rise:9,roll:2.4,shake:.34,fov:1.2,flash:[.4,5,'#ffcf8a'],smoke:3,sound:{crack:[.1,1300,.008],body:[.55,620,190,.1],thump:[1,185,60,.2],mech:[[.05,.12,900]],tail:[.14,.5,900],drive:1.5}};
FEEL.dartgas={...FEEL.lind,who:'Heavy dart: a cough of gas',back:4,rise:2.4,smoke:4,sound:{...FEEL.lind.sound,air:[.6,2400,.7]}};
const feelOf=g=>g.now.gl?FEEL.gl:g.heavyDart?FEEL.dartgas:FEEL[g.def.id];
const prefs={still:false};                                     // "Reduce camera motion": no shake, no view bob, no FOV punch

// ---- springs. Same result at every frame rate: fixed small steps inside
const spr=(x=0)=>({x,v:0});
function follow(s,goal,hz,damp,dt){ const w=tau*hz; for(let rest=Math.min(dt,.1);rest>1e-6;){ const h=Math.min(rest,.004); s.v+=(w*w*(goal-s.x)-2*damp*w*s.v)*h; s.x+=s.v*h; rest-=h; } return s.x; }
// a push that makes a spring at rest swing out to about this size
const push=(s,size,hz,damp)=>{ s.v+=size*tau*hz*Math.exp(damp*1.1); };
const vm=Object.fromEntries('back side lift rise yaw roll lagY lagP lean land run walk fov nudgeY nudgeZ nudgeR px py pz rx ry rz eye viewRoll reach'.split(' ').map(k=>[k,spr()]));
Object.assign(vm,{step:0,trauma:0,wasYaw:0,wasPitch:0,air:false,fall:0});
// a small knock: a magazine that seats, a bolt that closes
function knock(up=0,back=0,roll=0){ vm.nudgeY.v+=up*tau*5; vm.nudgeZ.v+=back*tau*5; vm.nudgeR.v+=roll*rad*tau*5; }
const addTrauma=x=>{ vm.trauma=Math.min(1,vm.trauma+x); };     // Eiserloh, GDC 2016: shake = trauma squared, turns only, smooth noise
const wave=(t,k)=>Math.sin(t*31.7+k*5.1)*.5+Math.sin(t*47.3+k*2.3)*.32+Math.sin(t*73.9+k*9.7)*.18;
function shakeNow(t){ if(prefs.still) return [0,0,0]; const s=vm.trauma*vm.trauma*2.8*rad; return [wave(t,1)*s,wave(t,2)*s,wave(t,3)*s*1.3]; }
// run of shots: which step of the recoil shape comes next
function climbOf(f,n){ const c=f.climb; return n<c.length?c[n]:c[Math.max(0,c.length-6)+(n-c.length)%Math.min(6,c.length)]; }

// once a frame, before anything is drawn
function feelStep(dt,alpha){
  const g=gun, f=FEEL[g.def.id], w=f.sway, on=!!onGun();
  const dy=wrap(me.yaw-vm.wasYaw), dp=me.pitch-vm.wasPitch; vm.wasYaw=me.yaw; vm.wasPitch=me.pitch; const tight=1-aimNow(alpha)*.82, jump=Math.abs(dy)>1.2;
  if(!on&&!jump){ vm.lagY.x=clamp(vm.lagY.x-dy*w[0]*tight,-.24,.24); vm.lagP.x=clamp(vm.lagP.x-dp*w[0]*tight,-.2,.2); }
  follow(vm.lagY,0,w[1],w[2],dt); follow(vm.lagP,0,w[1],w[2],dt);
  const v=Math.hypot(me.vel.x,me.vel.z), going=me.ground&&!me.seat&&!me.post?clamp(v/WALK,0,1.4):0; follow(vm.walk,going,4,1,dt); if(going>.05) vm.step+=dt/BOB.cycle*(v/BOB.full)*Math.PI;
  follow(vm.lean,!me.seat&&!me.post?clamp((me.vel.x*Math.cos(me.yaw)-me.vel.z*Math.sin(me.yaw))/WALK,-1,1):0,3.2,.8,dt);
  if(!me.ground) vm.fall=Math.min(vm.fall,me.vel.y); if(vm.air&&me.ground){ const hit=clamp(-vm.fall/9); vm.land.v-=hit*(1.1+f.kg*.07)*tau*.5; vm.fall=0; } vm.air=!me.ground; follow(vm.land,0,2.6,.5,dt);
  follow(vm.run,me.sprint?1:0,3.4,.8,dt);
  const k=f.kick; for(const s of [vm.back,vm.side,vm.lift,vm.rise,vm.yaw,vm.roll]) follow(s,0,k[0],k[1],dt); follow(vm.fov,0,5,.75,dt); follow(vm.viewRoll,0,SOURCE.hz*1.6,SOURCE.damp,dt);
  follow(vm.nudgeY,0,5,.5,dt); follow(vm.nudgeZ,0,5,.5,dt); follow(vm.nudgeR,0,5,.5,dt);
  follow(vm.eye,me.sneak&&!me.post&&!me.seat?1:0,5,1,dt);
  vm.trauma=Math.max(f.hold&&g.spin>=1&&me.trigger&&g.loaded>0&&!g.lock&&!whyNot()?f.hold:0,vm.trauma-dt*1.3);
}
// the look of one shot on the gun and the view
function kickView(f,aim,size=1,later=0){
  const [up,side]=climbOf(f,(me.run||0)+later), hip=1-aim*.45, r=()=>.9+Math.random()*.2, k=f.kick;
  push(vm.back,f.back/100*r()*size*(1-aim*.25),k[0],k[1]); push(vm.rise,f.rise*rad*up*hip*r()*size,k[0],k[1]); push(vm.yaw,f.rise*rad*side*.3*hip*size,k[0],k[1]); push(vm.roll,f.roll*rad*r()*size*(side<0?-1:1),k[0],k[1]);
  push(vm.lift,f.rise*.0009*size,k[0],k[1]); if(!prefs.still){ if(f.fov) push(vm.fov,f.fov*size,5,.75); push(vm.viewRoll,Math.min(2,f.shake*3)*rad*(side<0?1:-1)*size,SOURCE.hz*1.6,SOURCE.damp); } addTrauma(f.shake*size);
}
// ---- time on the player's own clock. The rules run on ticks; pictures and sounds do not wait for one
let left=0, early=0; const clock=()=>now()+left, stampNow=()=>now()+early;
const cues=[]; function cue(delay,fn,key=''){ cues.push({at:stampNow()+delay,fn,key}); }
function runCues(t){ for(let i=0;i<cues.length;) if(cues[i].at<=t+1e-6){ const c=cues.splice(i,1)[0]; c.fn(); } else i++; }
function dropCues(key){ for(let i=cues.length-1;i>=0;i--) if(cues[i].key===key) cues.splice(i,1); }
const aimNow=alpha=>clamp(mix(me.aimWas??me.aim,me.aim,alpha));
