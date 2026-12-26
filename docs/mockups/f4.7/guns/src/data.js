// Every number of the guns, from "Gun design spec for F4.7.md". The number behind each comment is its part.
// GUESS holds the values the spec does not give. Nothing else in the page may invent a value.
const GUESS={
  doubleGap:{v:10,unit:'ticks',why:'DAN-Inject double barrel: time between two single darts'},
  singleGap:{v:7,unit:'ticks',why:'M16A2 on single: time between two shots (the 0.35 s of a burst)'},
  fallTime:{v:2,unit:'s',why:'Time to fall asleep. The spec says 1 to 3 s and gives no rule'},
  nearShot:{v:32,unit:'blocks',why:'Where "shot nearby" ends and "shot far away" starts in the reaction table'},
  ongoing:{v:3,unit:'s',why:'How long the noise lasts before it counts as "shooting goes on"'},
  headTop:{v:.47,unit:'blocks',why:'Player head zone: the height of the Steve head at the top of the 1.8 box'},
  netReach:{v:1,unit:'blocks',why:'How far beside its centre the open net still catches'},
  wireThick:{v:.12,unit:'blocks',why:'Half height of a fence wire for hits'},
  backCone:{v:30,unit:'°',why:'Half angle of the AT4 back blast cone'},
  sidePattern:{v:4,unit:'shots',why:'The side recoil repeats after this many shots. The spec wants one drawn shape for each gun'},
  flareLure:{v:48,unit:'blocks',why:'How far away an animal notices a flare'},
  jeepLoop:{v:140,unit:'blocks',why:'Length of the straight road that the demo Jeep drives'},
  foeRifle:{v:12,unit:'blocks',why:'Distance of the two rifle dummies that fire back'},
  sway:{v:.4,unit:'°',why:'Sway of ×3, ×6 and ×8 scopes. The spec gives 0.4° at ×4 only'},
  shoulderHold:{v:1,unit:'',why:'Place of the gun in the hands and of the on-gun digits. The artist sets these points'},
};
const STACK={dart:16,taser:16,shell:64,rifle:99,heavy:64,flare:16,net:16,at4:1,none:0};         // 2.10
const AMMO={dart:'Dart',taser:'Taser cartridge',shell:'Shotgun shell',rifle:'Rifle round',heavy:'Heavy round',flare:'Flare',net:'Net',at4:'The tube itself',none:'Refills itself'};
// Part items. "built" is on the gun by itself and never an item. m = what it changes.  (4, 4.1, 4.2)
const P=(id,name,slot,groups,m={},text='',cost='',extra={})=>({id,name,slot,groups,m,text,cost,...extra});
const built={built:true};
const HOLO=(groups,m={})=>P('holo','Holo sight','Sight',groups,{zoom:1.25,aim:.02,moving:.75,...m},'×1.25, aimed spread while moving −25 %','Aim +0.02 s');
const LASER=(groups,m,text,slot='Side')=>P('laser','Laser',slot,groups,{laser:1,...m},text,'Others see the beam');
const GRIP=(groups,m={kick:.8},text='Recoil −20 %')=>P('grip','Vertical grip','Under the barrel',groups,{aim:.02,...m},text,'Aim +0.02 s');
const SILENCER=(groups,from)=>P('silencer','Silencer','Muzzle',groups,{heard:32,quiet:1,rangeX:.85,aim:.02},`Heard at 32 blocks, not ${from}; no flash, no tracer for others`,'Range −15 %, aim +0.02 s');
const IRON=(groups,m={aim:-.02},text='×1.1, fastest aim (−0.02 s)')=>P('iron','Iron sights','Sight',groups,{zoom:1.1,...m},text,'Little zoom',built);
const LONG=(groups,zoom)=>P('scope','Long scope','Sight',groups,{zoom,scope:1,sway:1,aim:.15},'×'+zoom,'Aim +0.15 s, sway');
const ACOG=(groups,m={},text='×3')=>P('acog','ACOG','Sight',groups,{zoom:3,scope:1,sway:1,aim:.05,...m},text,'Aim +0.05 s');
const GUNS=[
{id:'dan',name:'DAN-Inject JM',sec:'5.1',file:'daninjectjm',cls:'dart',mag:1,ammo:'dart',heard:16,dose:1,
  kick:[.8,.2],settle:.5,hip:2.5,aimed:[.2,.8],aim:.28,draw:.45,walk:.7,load:[[0,0],[2.9,4]],loadTwo:[3.9,5],
  dur:250,wear:1,jam:6,clear:1.5,air:1,gap:0,
  parts:[P('short','Short barrel','Barrel',['Single Short Barrel'],{range:20,speed:2,aim:-.04},'20 blocks, aim 0.04 s faster','Range',built),
    P('long','Long dart barrel','Barrel',['Single Long Barrel'],{range:60,speed:3,aim:.05,draw:.1},'60 blocks, faster dart','Aim +0.05 s, draw +0.1 s'),
    P('double','Double dart barrel','Barrel',['Double Barrel'],{range:40,speed:2.5,mag:2},'Two darts: one by one, or both at once (V)','40 blocks; two darts take 5 s to load'),
    P('sscope','Short dart scope','Sight',['Short Scope'],{zoom:2,scope:1,aim:.03},'×2','Aim +0.03 s, narrower view'),LONG(['Long Scope'],4)],
  proj:{kind:'dart',g:.03},enc:['sleep','sure','hands'],at:{grip:[8,6.4,14.2],fore:[8,8.3,3.5],muzzle:[8,9.5,1.6],sight:[8,11.4]},
  muzzles:{long:-8.4,double:-11.6},sights:{sscope:11.7,scope:11.8}},
{id:'lind',name:'Lindstradt air rifle',sec:'5.2',file:'lindstradt',cls:'dart',mag:1,ammo:'dart',heard:16,dose:1,fast:1,
  kick:[1,.2],settle:.5,hip:2.5,aimed:[.1,.7],aim:.28,draw:.5,walk:.7,load:[[0,0],[2.1,3]],range:60,speed:4,
  dur:250,wear:1,jam:6,clear:1.5,air:1,gap:0,
  parts:[P('lholo','Holo','Sight',['holo'],{zoom:1.25},'×1.25, clear dot. One piece with the gun','None',built)],
  proj:{kind:'dart',g:.02},enc:['sleep','sure','hands'],turn:1,at:{grip:[8,5.8,14],fore:[8,7,1],muzzle:[8,9.8,-15.8],sight:[8,13.1]}},
{id:'net',name:'CODA net gun',sec:'5.3',file:'netgun',optional:1,box:[.13,.16,.95],cls:'net',mag:1,ammo:'net',heard:32,
  kick:[2,.4],settle:.6,hip:2,aimed:[1,1.5],aim:.25,draw:.5,walk:.7,load:[[0,0],[2.8,4]],range:12,speed:1.5,
  dur:120,wear:1,jam:6,clear:1.5,air:1,gap:0,parts:[],proj:{kind:'net',g:.05,arm:2},enc:['hold','sure','hands']},
{id:'taser',name:'InGen ACU taser rifle',sec:'5.4',file:'acutaserrifle',cls:'taser',mag:4,ammo:'taser',heard:16,dmg:1,
  kick:[.5,.2],settle:.4,hip:1.5,aimed:[.3,.8],aim:.22,draw:.45,walk:.7,load:[[1.8,2.6],[1.8,2.6]],range:16,gap:20,
  dur:300,wear:1,jam:6,clear:1,air:1,
  parts:[HOLO(['Holo Sight']),GRIP(['Vertical Grip'],{follow:.7},'30 % less spread while you follow a running animal'),
    LASER(['Laser Sight'],{dot:1},'Dot turns solid when the target is within the 16 blocks the needles reach')],
  enc:['hold','hands','mag'],at:{grip:[8,6.2,11.6],fore:[8,7,3],muzzle:[8,8.5,-2.7],sight:[8,11.1]},sights:{holo:11.25},
  shift:{Cartridge:3.4,Needle:3.4}},
{id:'rod',name:'Park staff electric rod',sec:'5.5',file:'parkstaffelectricrod',cls:'taser',mag:20,ammo:'none',heard:16,dmg:1,touch:1,
  kick:[0,0],settle:.4,hip:0,aimed:[0,0],aim:.2,noAim:1,draw:.3,walk:1,range:3,gap:40,refill:3,
  dur:400,wear:1,jam:6,clear:0,parts:[],enc:['hold'],at:{grip:[8,7.4,21.3],fore:[8,9.2,15],muzzle:[8,9.5,-11.4],sight:[8,11]}},
{id:'flare',name:'25 mm flare gun',sec:'5.6',file:'flaregun',optional:1,box:[.09,.18,.36],cls:'drop',mag:1,ammo:'flare',heard:64,dmg:2,pistol:1,
  kick:[2.5,.5],settle:.6,hip:2,aimed:[1,1],aim:.18,draw:.3,walk:.8,load:[[0,0],[1.8,2.5]],range:60,speed:1.5,
  dur:120,wear:1,jam:6,clear:1.5,gap:0,parts:[],proj:{kind:'flare',g:.02},enc:['soft','sure','hands']},
{id:'spas',name:'Franchi SPAS-12',sec:'5.7',file:'spas12',cls:'shotgun',mag:6,ammo:'shell',heard:96,dmg:16,big:.7,small:1,pellets:8,kind:'pellets',
  kick:[4.5,1.2],settle:.65,hip:3.5,aimed:[2.8,2.8],pellet:1,aim:.2,draw:.4,walk:.6,tube:[.7,.65,.45,.6],range:24,full:8,low:.4,gap:14,shake:1,
  modes:[{id:'pump',name:'Pump'},{id:'semi',name:'Semi',gap:10,hip:5,aimed:[4,4],kick:[3.5,1.2]}],
  dur:500,wear:1,jam:6,clear:1.2,
  parts:[P('fold','Foldable stock','Stock',['Foldable'],{aim:-.04,draw:-.1,kick:1.2},'Aim −0.04 s, draw −0.1 s','Recoil +20 %',built),
    P('stock','Fixed stock','Stock',['NonFoldable'],{kick:.85,aimPellet:.9,aim:.04},'Recoil −15 %, aimed pellets 10 % tighter','Aim +0.04 s'),
    HOLO(['Holo Sight']),GRIP(['Vertical Grip']),LASER(['Laser Sight'],{hipPellet:.8},'Pellets from the hip 20 % tighter'),
    P('mag','Extended magazine','Magazine',['Extended Magazine'],{mag:8,aim:.03,draw:.05},'8 shells, not 6','Aim +0.03 s, draw +0.05 s, longer full reload')],
  enc:['power','game','hands','steady','mag','soft'],at:{grip:[8,7,15.6],fore:[8,8.8,3],muzzle:[8,10.2,-7.75],sight:[8,11.6]},sights:{holo:12.25}},
{id:'uts',name:'UTAS UTS-15',sec:'5.8',file:'utasuts15',cls:'shotgun',mag:7,twin:1,ammo:'shell',heard:96,dmg:16,big:.7,small:1,pellets:8,kind:'pellets',
  kick:[4,1],settle:.65,hip:4,aimed:[3.2,3.2],pellet:1,aim:.22,draw:.5,walk:.6,tube:[.6,.65,.45,.6],range:24,full:8,low:.4,gap:16,shake:1,
  modes:[{id:'left',name:'Left tube'},{id:'right',name:'Right tube'}],dur:500,wear:1,jam:6,clear:1.2,
  parts:[HOLO(['Holo Sight']),ACOG(['acog'],{aimPellet:.85},'×3; aimed pellets 15 % tighter'),LASER(['sideLaser'],{hipPellet:.8},'Hip pellets 20 % tighter'),
    P('light','Flashlight','Rail',['flashlight'],{torch:1},'A bright circle 24 blocks deep at night','Gives you away'),
    P('ext','Extended barrel','Muzzle',['extendedbarrel'],{rangeX:1.2,aimPellet:.85,hipPellet:.85,aim:.04},'Range +20 % (29 blocks), pellets 15 % tighter','Aim +0.04 s')],
  enc:['power','game','hands','steady','mag','soft'],at:{grip:[8,5,13],fore:[8,7,1],muzzle:[8,8.6,-3.8],sight:[8,11.2]},muzzles:{ext:-9},sights:{holo:11.85,acog:12.3}},
{id:'m16',name:'M16A2',sec:'5.9',file:'m16a2',cls:'rifle',mag:30,ammo:'rifle',heard:96,dmg:4.5,big:.6,small:1,kind:'bullet',
  kick:[.6,.25],settle:.6,hip:3.5,aimed:[.15,.8],aim:.25,draw:.55,walk:.5,load:[[1.35,1.9],[2.2,2.65]],range:96,full:48,low:.6,gap:7,
  modes:[{id:'burst',name:'Burst',burst:[0,1.5,3]},{id:'single',name:'Single',gap:GUESS.singleGap.v}],
  dur:1000,wear:3,jam:5,jamBurst:1,clear:1,
  parts:[IRON(['ironsight']),ACOG(['acog']),SILENCER(['silencer'],96),LASER(['sideLaser'],{hipX:.7},'Hip spread −30 %'),
    P('gl','40 mm launcher','Under the barrel',['grenadelauncher'],{gl:1,aim:.05,walk:.95},'One grenade: explosive, buckshot or stun (V)','Aim +0.05 s, walk 5 % slower, 3.0 s reload')],
  enc:['power','game','hands','steady','mag','soft'],at:{grip:[8,5.6,13.4],fore:[8,7.6,2],muzzle:[8,8.5,-7],sight:[8,10.35]},muzzles:{silencer:-12.3},sights:{acog:10.9}},
{id:'sg',name:'SIG SG 552',sec:'5.10',file:'sg552',optional:1,box:[.13,.22,.85],cls:'rifle',mag:30,ammo:'rifle',heard:96,dmg:3.9,big:.6,small:1,kind:'bullet',auto:1,
  kick:[.9,.3],settle:.6,hip:3,aimed:[.3,.9],aim:.22,draw:.5,walk:.6,load:[[1.5,2.1],[2.1,2.6]],range:64,full:32,low:.6,gap:2,
  dur:600,wear:5,jam:15,clear:1,parts:[],enc:['power','game','hands','steady','mag','soft']},
{id:'marlin',name:'Marlin 1895SBL',sec:'5.11',file:'marlin1895',cls:'rifle',mag:6,ammo:'heavy',heard:96,dmg:9,big:1.5,small:1.5,kind:'bullet',
  kick:[3.5,.6],settle:.7,hip:3,aimed:[.2,.7],aim:.22,draw:.5,walk:.6,tube:[.6,.7,.3,.55],range:96,full:48,low:.6,gap:12,
  dur:500,wear:1,jam:6,clear:1.2,
  parts:[HOLO(['Holo Sight']),LONG(['Long Scope'],4),
    P('holder','Ammo holder','Stock side',['ammoholder'],{round:.7,draw:.1},'Each round loads 30 % faster','Draw +0.1 s')],
  enc:['power','game','hands','steady','mag','soft'],at:{grip:[8,7.4,13.5],fore:[8,7.7,4.5],muzzle:[8,8.65,-3.6],sight:[8,9.75]},sights:{holo:9.95,scope:10.2}},
{id:'boar',name:'LAR Grizzly Big Boar',sec:'5.12',file:'grizzly',cls:'boar',mag:1,ammo:'heavy',heard:128,dmg:22,big:2,small:2,kind:'heavy',
  kick:[5.5,1],settle:.9,hip:6,aimed:[0,1.5],aim:.4,draw:1,walk:.3,load:[[0,0],[2.9,4]],range:128,full:128,low:1,gap:0,heavy:1,shake:1,
  dur:200,wear:1,jam:6,clear:1.5,
  parts:[LONG(['Long Scope'],8),P('gas','Gas canisters','Tanks',['canisters'],{gas:1,aim:.1,walk:.95},'Gas gun: also fires heavy darts (V)','Aim +0.1 s, walk 5 % slower')],
  enc:['game','hands','steady','soft'],at:{grip:[8,7,12.2],fore:[8,8.7,4.6],muzzle:[8,9.5,-8.25],sight:[8,11.2]},sights:{scope:11.75}},
{id:'paratus',name:'DRD Tactical Paratus',sec:'5.13',file:'drdtacticalparatus',cls:'rifle',mag:20,ammo:'rifle',heard:128,dmg:7,big:1,small:1,kind:'bullet',
  kick:[2,.3],settle:.65,hip:4.5,aimed:[.05,1.2],aim:.32,draw:.65,walk:.5,load:[[1.75,2.4],[2.25,2.9]],range:112,full:56,low:.6,gap:6,
  dur:800,wear:1,jam:10,clear:1,
  parts:[IRON(['ironSights']),HOLO(['Holo Sight']),LONG(['Long Scope'],6),GRIP(['Vertical Grip']),
    P('bipod','Bipod','Under the barrel',['bipods'],{bipod:1},'Sneak and stand still: recoil −60 %, no sway','0.4 s to set down; you cannot walk'),
    SILENCER(['silencer'],128),LASER(['Laser Sight'],{hipX:.7},'Hip spread −30 %')],
  enc:['power','game','hands','steady','mag','soft'],at:{grip:[8,6,13],fore:[8,7.8,2.4],muzzle:[8,8.75,-4.7],sight:[8,11.35]},muzzles:{silencer:-10.15},sights:{holo:11.35,scope:11.2}},
{id:'m134',name:'GE M134',sec:'5.14',file:'m134minigun',cls:'rifle',mag:500,ammo:'rifle',heard:128,dmg:1,big:.5,small:1,kind:'bullet',auto:1,perTick:2,
  kick:[.3,.25],settle:.6,hip:4,aimed:[4,4],aim:.01,noAim:1,draw:1.4,walk:.5,load:[[4.7,6],[4.7,6]],range:64,full:32,low:.6,gap:.5,shake:1,
  spin:{up:[.75,.5],down:1.2,spread:[4,2.5,1.5],heat:8,cool:20,wait:.5,lock:5,turn:[180,120]},
  dur:1000,wear:10,jam:100,clear:2.5,
  parts:[P('hand','Hand grip','Hold',['handGrip'],{},'You can carry and fire it','Half speed',built),
    P('mount','Mounting rod','Mount',['mountedRod'],{rod:1},'Set it down on a post, or put it on a car','You cannot walk while it stands'),
    P('shield','Gun shield','Shield',['shield'],{shield:1,walkTo:.4},'Stops shots from the front','Walk 40 %, not 50 %; blocks part of your view'),
    P('mholo','Holo sight','Rail',['Holo Sight','forHoloOrLaser'],{mounted:.85},'Spread −15 % on the mount','One rail: holo or laser'),
    P('mlaser','Laser','Rail',['Laser Sight','forHoloOrLaser'],{carried:.85,laser:1},'Shows where the barrels point; spread −15 % carried','Seen by others')],
  enc:['power','game','hands','steady','mag'],at:{grip:[8,11.5,22],fore:[8,11.5,14],muzzle:[8,8.07,-14.5],sight:[8,14.5]}},
{id:'at4',name:'Saab Bofors AT4',sec:'5.15',file:'at4',cls:'drop',mag:1,ammo:'at4',heard:128,dmg:60,big:1.5,small:1.5,kind:'rocket',shake:1,heavy:1,
  kick:[2.5,.4],settle:1,hip:3,aimed:[.3,1.5],aim:.45,draw:1.4,walk:.3,range:100,speed:2.5,gap:0,once:1,
  parts:[IRON(['ironSights'],{},'×1.1, one mark for each 25 blocks'),
    P('nv','Night-vision scope','Sight',['nightVisionScope'],{zoom:3,scope:1,sway:1,night:1,aim:.1},'×3, green, clear at night to 48 blocks','Aim +0.1 s; no gain by day'),
    LASER(['Laser Sight'],{finder:1},'Shows the range in blocks and where the rocket will drop')],
  proj:{kind:'rocket',g:.01,arm:10},enc:[],at:{grip:[8,6,-2.6],fore:[8,7.4,3],muzzle:[8,9.2,-8.1],sight:[5.4,11.9],shoulder:1},sights:{nv:12.1}},
];
const gunOf=id=>GUNS.find(g=>g.id===id);
// ---- Net gun, SG 552, flare gun: the parts come from the groups of the file, when the file is in this build.
const NO_EFFECT='no effect defined in the spec yet';
const PART_TYPES=[   // group name, part. The effect is the one that 4.1 and 4.2 give to this type of part.
  [/holo|red.?dot|reflex/,g=>HOLO(g)],[/acog/,g=>ACOG(g)],[/night/,g=>P('nv','Night-vision scope','Sight',g,{zoom:3,scope:1,sway:1,night:1,aim:.1},'×3, green, clear at night to 48 blocks','Aim +0.1 s')],
  [/short.?scope/,g=>P('sscope','Short scope','Sight',g,{zoom:2,scope:1,aim:.03},'×2','Aim +0.03 s')],[/scope/,g=>LONG(g,4)],[/laser/,g=>LASER(g,{hipX:.7},'Hip spread −30 %')],
  [/iron|sights?$/,g=>IRON(g)],[/flash.?light|torch/,g=>P('light','Flashlight','Rail',g,{torch:1},'A bright circle 24 blocks deep at night','Gives you away')],
  [/bipod/,g=>P('bipod','Bipod','Under the barrel',g,{bipod:1},'Sneak and stand still: recoil −60 %, no sway','0.4 s to set down; you cannot walk')],
  [/(vertical|fore|angled).?grip/,g=>GRIP(g)],[/silencer|suppressor/,(g,d)=>SILENCER(g,d.heard)],
  [/ext\w*.?barrel/,g=>P('ext','Extended barrel','Muzzle',g,{rangeX:1.2,aim:.04},'Range +20 %','Aim +0.04 s')],[/grenade|launcher/,g=>P('gl','40 mm launcher','Under the barrel',g,{gl:1,aim:.05,walk:.95},'One grenade: explosive, buckshot or stun (V)','Aim +0.05 s, walk 5 % slower, 3.0 s reload')],
  [/ammo.?holder/,g=>P('holder','Ammo holder','Stock side',g,{round:.7,draw:.1},'Each round loads 30 % faster','Draw +0.1 s')]];
const MOVING=/^(mag(azine)?|bolt|charging|handle|hinge|shell|cartridge|needle|canister|cap|net|trigger|hammer|pump|round|dart|rocket|barrel|body|gun|frame|loose boxes)/;
function partsFromFile(def){
  const src=BAKED.guns[def.file], tops=src.parts.filter(p=>!p[3]||p[3]==='loose boxes');
  const main=[...src.parts].sort((a,b)=>b[2].length-a[2].length)[0][0], used=new Set();
  for(const [name,,,parent] of src.parts){
    const plain=name.toLowerCase().replace(/[_-]+/g,' ').trim();
    if(name===main) continue;
    let part=null;
    const type=PART_TYPES.find(([re])=>re.test(plain));
    if(type) part=type[1]([name],def);
    else if(!MOVING.test(plain)&&tops.some(t=>t[0]===name)) part=P('x-'+plain,name,'Other: '+name,[name],{},NO_EFFECT,NO_EFFECT,{open:1});
    if(!part) continue;
    if(used.has(part.id)){ def.parts.find(p=>p.id===part.id).groups.push(name); continue; }
    used.add(part.id); def.parts.push(part);
  }
  // Hand, muzzle and eye points: read from the shape. The other guns have them in this file by hand.
  const box=boundsOf(src,[main]), along=box.max.x-box.min.x>(box.max.z-box.min.z)*1.2;
  if(along) def.turn=1;
  const put=(x,y,z)=>along?[8+(z-8),y,8-(x-8)]:[x,y,z];
  const a=put(...box.min), b=put(...box.max), lo=a.map((v,i)=>Math.min(v,b[i])), hi=a.map((v,i)=>Math.max(v,b[i]));
  const len=hi[2]-lo[2], tall=hi[1]-lo[1], x=(lo[0]+hi[0])/2, short=!!def.pistol;
  def.at={grip:[x,lo[1]+tall*.3,lo[2]+len*(short?.75:.6)],fore:[x,lo[1]+tall*.55,lo[2]+len*.3],muzzle:[x,hi[1]-tall*.3,lo[2]],sight:[x,hi[1]+.4]};
  def.sights={};
  for(const p of def.parts) if(p.slot==='Sight'){ const s=boundsOf(src,p.groups); def.sights[p.id]=mix(s.min.y,s.max.y,.62); }
}
for(const d of GUNS) if(d.optional){ d.standin=!BAKED.guns[d.file]; if(!d.standin) partsFromFile(d); }
const STANDIN='model file not loaded in this build';
// The 40 mm launcher under the M16A2: three loads. (2.3, 2.4, 2.7, 2.8 has no recoil for it, 2.9, 5.9)
GUESS.glKick={v:[2.5,.5],unit:'°',why:'Recoil of the 40 mm launcher (taken from the flare gun)'};
GUESS.buckSpread={v:3.5,unit:'°',why:'Spread, range (24) and pellet count (8) of 40 mm buckshot: taken from the SPAS-12'};
const GL={load:[1.8,3],heard:64,wear:5,kick:GUESS.glKick.v,
  he:{name:'40 mm explosive',proj:{kind:'he',speed:3,g:.05,range:80,arm:8,thump:2}},
  buck:{name:'40 mm buckshot',dmg:12,big:.7,small:1,pellets:8,range:24,full:8,low:.4,spread:GUESS.buckSpread.v},
  stun:{name:'40 mm stun',proj:{kind:'stun',speed:3,g:.05,range:80,arm:4}}};
// 5.12: the Big Boar with gas canisters
const HEAVY={dose:2,uses:2,range:80,speed:4,g:.02,heard:16,gasShot:25,gasFill:5,weakUnder:50,weakRange:.6};
const BLAST={rocket:{direct:60,centre:16,radius:5,early:6,stone:2,wire:3,back:[6,3]},            // 2.7, 5.15
  he:{direct:14,centre:12,radius:4,early:2,wood:1.5,wire:2},stun:{radius:3}};
const HIT={bullet:{armour:.5,prot:.5},heavy:{armour:.75,prot:.5},pellets:{armour:0,prot:.5},      // 2.1
  direct:{armour:.5,prot:0,blast:1},blast:{armour:0,prot:0,blast:1}};
const HEADSHOT=1.5;
const PRESETS={standard:{name:'Standard',a:.5,p:.5},level:{name:'Level',a:.75,p:.75},match:{name:'Match',a:.75,p:.75,clean:1},
  flat:{name:'Flat',a:1,p:1},fast:{name:'Fast',a:.5,p:.5,x:1.6},vanilla:{name:'Vanilla armour',a:0,p:0}};
const ARMOURS={ // vanilla 26.2 points and toughness; protection points of four pieces, before the cap of 20
  none:{name:'No armour',a:0,t:0,col:'None'},iron:{name:'Iron',a:15,t:0,col:'Iron',skin:'iron'},diamond:{name:'Diamond',a:20,t:8,col:'Diamond',skin:'diamond'},
  netherite:{name:'Netherite',a:20,t:12,col:'Netherite',skin:'netherite'},prot4:{name:'Netherite, Prot IV',a:20,t:12,prot:16,col:'Netherite, Prot IV',skin:'netherite'},
  leather:{a:7,t:0,col:'Leather'},copper:{a:10,t:0,col:'Copper'},gold:{a:11,t:0,col:'Gold'},chain:{a:12,t:0,col:'Chain'},proj4:{a:20,t:12,projectile:32,col:'Netherite, Projectile Prot IV'}};
const ENCHANTS={ // 2.13
  power:{name:'Stopping Power',v:[0,.07,.13,.2],text:l=>`Damage +${[0,7,13,20][l]} %`},
  game:{name:'Big Game',v:[0,.15,.3,.45],text:l=>`Damage +${[0,15,30,45][l]} %, dinosaurs only`},
  hands:{name:'Fast Hands',v:[1,.9,.82,.75],text:l=>`Reload −${[0,10,18,25][l]} %`},
  steady:{name:'Steady',v:[1,.9,.8,.7],text:l=>`Recoil −${l*10} %`},
  mag:{name:'Deep Magazine',v:[0,.1,.2],text:l=>`+${l*10} % rounds, at least ${l}`},
  soft:{name:'Soft Shot',v:[1,.85,.7],text:l=>`Heard ${l*15} % less far`},
  sleep:{name:'Deep Sleep',v:[1,1.15,1.3,1.4],text:l=>`Dose +${[0,15,30,40][l]} %`},
  hold:{name:'Long Hold',v:[1,1.15,1.3,1.45],text:l=>`Stun or net time on animals +${l*15} %`},
  sure:{name:'Sure Shot',v:[1,1.1,1.2,1.3],text:l=>`Flies ${l*10} % faster and farther`},
  unbreaking:{name:'Unbreaking (vanilla)',v:[0,1,2,3],text:l=>`${[0,50,67,75][l]} % of the wear is skipped`}};
const CAP={player:.2,dino:.45};
const SPECIES={velociraptor:{name:'Velociraptor'},dilophosaurus:{name:'Dilophosaurus'},gallimimus:{name:'Gallimimus'},
  triceratops:{name:'Triceratops'},tyrannosaurus_rex:{name:'T. rex'},brachiosaurus:{name:'Brachiosaurus'}};
for(const [k,s] of Object.entries(SPECIES)) Object.assign(s,BAKED.species[k],{id:k,giant:['heavy','titanic'].includes(BAKED.species[k].weight)});
const STUN={small:4,mid:2,huge:1.5,player:1.5}, NET={small:12,mid:5,huge:3,player:3};          // 6.2
const sizeOf=s=>s.weight==='titanic'?'huge':s.giant?'mid':'small';
const REPEAT=[1,.7,.45,.25];                                                                  // 6.3
const SLEEP={dart:100,factor:4.5,drain:.02,wait:6,small:180,giant:300,loss:.01,fallFast:1,slowFast:.5}; // 6.1, 5.2
const HEAR={run:.4,asleep:1/3,land:18};                                                        // 6.4 (51/128, 42/128)
const SHIELD={size:[.875,1.0625],hold:[40,100],back:8,wait:3,down:5,boar:[.5,3],blast:[.34,.66],bite:.5};    // 4.3
const BLOCKS={glass:{tex:'glass',need:0,cls:'fragile',name:'Glass'},planks:{tex:'planks',need:30,cls:'wood',name:'Planks'},
  wool:{tex:'wool',need:30,cls:'wood',name:'Wool'},stone:{tex:'stone',need:200,cls:'stone',name:'Stone'},
  obsidian:{tex:'obsidian',need:Infinity,cls:'never',name:'Obsidian'},wire:{need:40,cls:'wire',name:'Fence wire'}};  // 2.6
const WALK=4.317, SPRINT=5.612, SNEAK=1.295;                                                    // vanilla, blocks a second
// What each kind does (6.5): behaviour, words
const REACT={
  velociraptor:{far:['look','Looks'],near:['back','Steps back'],ongoing:['leave','Pack leaves'],quiet:['look','Looks'],hit:['charge','Attacks'],hard:['flee','Retreats'],unseen:['flee','Runs away from the shot'],dart:['flinch','Flinches'],after:['flee','Flees'],flare:['avoid12','Stays 12 blocks away'],light:['warn','Warns at once'],blast:['flee','Retreats']},
  tyrannosaurus_rex:{far:['look','Looks, sniffs'],near:['warn','Faces you, warns'],ongoing:['come','Comes to look, then warns'],quiet:['look','Looks'],hit:['charge','Turns on the shooter'],hard:['leave','Limps away'],unseen:['come','Searches that way'],dart:['flinch','Flinches'],after:['charge','Warns, then attacks'],flare:['lure','Goes to the flare'],light:['come','Comes to look'],blast:['face','Faces it']},
  gallimimus:{far:['look','Stops, looks'],near:['flee','Whole herd runs'],ongoing:['flee','Keeps running'],quiet:['look','Looks'],hit:['flee','Runs, herd too'],hard:['flee','Runs'],unseen:['flee','Runs'],dart:['run','Runs a little'],after:['flee','Flees'],flare:['avoid16','Stays 16 blocks away'],light:['flee','Freezes, then flees'],blast:['flee','Runs']},
  triceratops:{far:['look','Looks'],near:['face','Bunches up, faces you'],ongoing:['warn','Warns'],quiet:['look','Looks'],hit:['charge','Charges'],hard:['leave','Retreats'],unseen:['face','Faces that way'],dart:['flinch','Flinches'],after:['charge','Charges'],flare:['face','Faces it'],light:['warn','Warns'],blast:['face','Faces it']},
  brachiosaurus:{far:['look','Lifts its head'],near:['look','Looks'],ongoing:['leave','Walks away'],quiet:['none',''],hit:['face','Turns to you'],hard:['leave','Walks off'],unseen:['face','Bunches up'],dart:['flinch','Flinches'],after:['leave','Moves off'],flare:['none',''],light:['look','Looks away'],blast:['leave','Walks off']}};
REACT.dilophosaurus=REACT.velociraptor;
