// The mockup's own effects: flat quads, small boxes and lines in code, with the vanilla particle textures. Every object
// comes from a pool and is made once at the start: making and deleting materials while firing made the browser compile a
// shader again at each shot, which was the main stutter of the first version.
const SMOKE=1.45;                                             // the vanilla smoke texture is grey: lifted, so that light smoke reads as light
const fx=[], pools={}, LIMIT={hole:64,tracer:64,casing:48,bit:160,puff:220,glow:90,line:140,ring:12,scorch:6,flash:8};
const MAKE={
  puff(){ return new T.Sprite(new T.SpriteMaterial({map:tex.smoke,transparent:true,depthWrite:false,fog:false})); },
  glow(){ return new T.Sprite(new T.SpriteMaterial({map:tex.flash,transparent:true,depthWrite:false,fog:false,blending:T.AdditiveBlending})); },
  bit(){ const m=new T.Mesh(boxOf(1,1,1),lit({color:0xffffff,vertexColors:true})); return m; },
  casing(){ const g=new T.Group(); g.add(new T.Mesh(boxOf(1,1,1),lit({color:BRASS,vertexColors:true})),new T.Mesh(boxOf(1.06,1.06,.25),lit({color:BRASS,vertexColors:true}))); g.children[1].position.z=.38; return g; },
  line(){ return new T.Mesh(boxOf(1,1,1),new T.MeshBasicMaterial({transparent:true,depthWrite:false,fog:false,blending:T.AdditiveBlending})); },
  tracer(){ const g=new T.Group(); for(const [w,o] of [[1,1],[2.6,.32]]){ const m=new T.Mesh(boxOf(1,1,1),new T.MeshBasicMaterial({transparent:true,opacity:o,depthWrite:false,fog:false,blending:T.AdditiveBlending})); m.scale.set(w,w,1); g.add(m); } return g; },
  hole(){ const m=new T.Mesh(new T.PlaneGeometry(1,1),lit({map:tex.big_smoke,color:0x101114,transparent:true,depthWrite:false,polygonOffset:true,polygonOffsetFactor:-2})); return m; },
  scorch(){ return new T.Mesh(new T.PlaneGeometry(1,1).rotateX(-Math.PI/2),lit({map:tex.big_smoke,color:0x0a0908,transparent:true,depthWrite:false,polygonOffset:true,polygonOffsetFactor:-1})); },
  ring(){ return new T.Mesh(new T.RingGeometry(.93,1,96).rotateX(-Math.PI/2),new T.MeshBasicMaterial({transparent:true,depthWrite:false,side:T.DoubleSide,fog:false})); },
  flash(){ const g=new T.Group(); for(let i=0;i<2;i++) g.add(new T.Mesh(starShape(5),new T.MeshBasicMaterial({vertexColors:true,transparent:true,depthWrite:false,side:T.DoubleSide,fog:false,blending:T.AdditiveBlending}))); return g; },
};
function take(kind,life,step,parent=world){
  const pool=pools[kind]??=[]; let o=pool.pop(); const live=fx.filter(f=>f.kind===kind);
  if(!o&&live.length>=LIMIT[kind]){ drop(live[0]); o=pool.pop(); } o??=MAKE[kind](); o.userData.extra=1; o.visible=true; o.scale.setScalar(1e-4); o.traverse(q=>q.userData.extra=1);
  parent.add(o); fx.push({obj:o,life,age:0,step,kind,pooled:1}); return o;
}
function add(obj,life,step,kind=''){ world.add(obj); const f={obj,life,age:0,step,kind}; fx.push(f); step?.(0,0,obj); return f; }
function drop(f){ f.obj.removeFromParent(); const i=fx.indexOf(f); if(i>=0) fx.splice(i,1); if(f.pooled) pools[f.kind].push(f.obj); }
const rnd=(a=1)=>(Math.random()-.5)*2*a, pick=a=>a[Math.floor(Math.random()*a.length)];
function sprite(key,at,size,life,{color=0xffffff,grow=0,v,fall=0,drag=0,fade=1,add:glow,opacity=1,spin=0,parent}={}){
  const vel=v?.clone(), s=take(glow?'glow':'puff',life,(t,dt)=>{ if(vel){ s.position.addScaledVector(vel,dt); vel.y-=fall*dt; if(drag) vel.multiplyScalar(Math.max(0,1-drag*dt)); } s.scale.setScalar(size*(1+grow*(1-(1-t)*(1-t)))); s.material.opacity=opacity*(fade?1-t*t:1)*(glow?1:Math.min(1,t*12+.4)); s.material.rotation+=spin*dt; },parent);
  s.material.map=tex[key]; s.material.color.set(color); if(!glow) s.material.color.multiplyScalar((key==='big_smoke'?SMOKE:1)*(night?.25:1)); s.material.opacity=opacity; s.position.copy(at); s.scale.setScalar(size); s.material.rotation=Math.random()*tau; return s;
}
// ---- muzzle: spiky star in two crossed sheets, a new shape every time, 1 to 2 frames
const stars={}; function starShape(n){
  const list=stars[n]??=Array.from({length:6},()=>{ const pos=[0,0,0], col=[1,1,1], idx=[]; const k=n*2, turn=Math.random(); for(let i=0;i<k;i++){ const a=(i+turn+rnd(.16))/k*tau, r=i%2?.17+Math.random()*.08:.55+Math.random()*.45; pos.push(Math.cos(a)*r,Math.sin(a)*r,0); col.push(...(i%2?[.75,.42,.12]:[.18,.06,0])); idx.push(0,i+1,(i+1)%k+1); }
    const g=new T.BufferGeometry(); g.setAttribute('position',new T.Float32BufferAttribute(pos,3)); g.setAttribute('color',new T.Float32BufferAttribute(col,3)); g.setIndex(idx); return g; }); return pick(list);
}
const glare={world:0,hand:0,colour:new T.Color(1,.8,.5),at:V()};   // the short light of a shot on the gun, the hands and the ground
function muzzleFlash(model,at,[size,spikes,colour],scale=1){       // drawn on the gun, so it moves with it in every view
  const life=.034+Math.random()*.018, c=new T.Color(colour), g=take('flash',life,(t)=>{ const k=1-t*.55; g.scale.setScalar(size*k/scale); g.children.forEach(m=>m.material.opacity=1-t*.35); },model);
  g.position.copy(pt(at,1)); g.rotation.set(0,0,Math.random()*tau); g.scale.setScalar(size/scale);
  g.children[0].geometry=starShape(spikes); g.children[0].rotation.set(0,0,0); g.children[0].scale.setScalar(.62); g.children[1].geometry=starShape(3); g.children[1].rotation.set(0,Math.PI/2,0); g.children[1].scale.set(1.25,.42,1); g.children[1].position.set(0,0,-.42); g.children.forEach(m=>m.material.color.copy(c).multiplyScalar(1.5));
  sprite('flash',pt(at,1),size*1.05/scale,life,{color:colour,add:1,fade:0,opacity:.85,parent:model}); glare.world=glare.hand=clamp(size,.35,1.6); glare.colour.copy(c);
}
function flashAt(p,size,color=0xffd27a){ sprite('flash',p,size*1.5,.05,{color,fade:0,add:1}); sprite('flash',p,size*.7,.05,{color:0xffffff,fade:0,add:1}); }
function wisp(at,dir,n,{size=.1,color=0xb9bcc0,rise=.5,speed=1.4,life=.9}={}){ for(let i=0;i<n;i++) sprite('big_smoke',at.clone().addScaledVector(dir,i*.05+Math.random()*.1),size*(.7+Math.random()*.7),life*(.6+Math.random()*.8),{color,grow:2.6,drag:3.2,opacity:.55,spin:rnd(1.4),v:dir.clone().multiplyScalar(speed*(.5+Math.random())).add(V(rnd(.25),rise*Math.random(),rnd(.25)))}); }
// ---- a bright streak from the muzzle of the model to the point hit. 200 blocks a second: HL2's special tracers, 8,000 units
function tracer(a,b,{size=.02,color=0xffd58a,len=4.5,speed=200,opacity=1}={}){
  const d=b.clone().sub(a), l=d.length(); if(l<1) return; d.divideScalar(l); const long=Math.min(len,l*.7), life=Math.max(.045,l/speed);
  const m=take('tracer',life,t=>{ const head=long*.4+(l-long*.4)*Math.min(1,t*1.15), tail=Math.max(0,head-long); m.position.copy(a).addScaledVector(d,(head+tail)/2); m.scale.set(size,size,Math.max(.05,head-tail)); });
  m.children.forEach((c,i)=>{ c.material.color.set(i?color:0xffffff); c.material.opacity=(i?.4:1)*opacity; }); m.position.copy(a); m.lookAt(b); m.scale.set(size,size,.1);
}
// ---- what a hit throws up
const PALETTE={glass:[0xd8eef5,0xbfe0ea,0xffffff],planks:[0xb08b52,0x9a7746,0xc29d62,0x7e6037],wool:[0xe8e8e8,0xd6dadb,0xffffff],stone:[0x808080,0x6f6f6f,0x949494],obsidian:[0x17111f,0x2b1f3d,0x0d0a12],ground:[0x7a5a3a,0x8a6a45,0x6a9a42,0x5d8a3a],wire:[0x9aa0a8,0xc8ced6],body:[0xe8e8e8,0xc9ced2],dino:[0x7a1512,0x9a211b,0x5c0f0d],floor:[0x808080,0x6f6f6f,0x949494]};
function bits(p,colors,n,{n:out=V(0,1,0),speed=3.4,size=.06,life=.8,spread=1,bounce=.32}={}){
  for(let i=0;i<n;i++){ const v=out.clone().multiplyScalar(speed*(.35+Math.random()*.9)).add(V(rnd(speed*.55*spread),Math.random()*speed*.6,rnd(speed*.55*spread))), s=size*(.5+Math.random()), w=V(rnd(16),rnd(16),rnd(16)), far=life*(.6+Math.random()*.7);
    const m=take('bit',far,(t,dt)=>{ v.y-=20*dt; m.position.addScaledVector(v,dt); if(m.position.y<s/2&&v.y<0){ m.position.y=s/2; v.y*=-bounce; v.x*=.6; v.z*=.6; w.multiplyScalar(.5); } m.rotation.x+=w.x*dt; m.rotation.y+=w.y*dt; m.rotation.z+=w.z*dt; m.scale.setScalar(s*(t>.75?(1-t)*4:1)); });
    m.position.copy(p).addScaledVector(out,.03); m.scale.setScalar(s); m.material.color.set(pick(colors)); }
}
function sparks(p,n=3,color=0xffd070,out){ for(let i=0;i<n;i++){ const v=(out?out.clone().multiplyScalar(3+Math.random()*4):V()).add(V(rnd(3.6),Math.random()*3.4,rnd(3.6))), life=.16+Math.random()*.26; const m=take('line',life,(t,dt)=>{ v.y-=13*dt; m.position.addScaledVector(v,dt); m.lookAt(m.position.clone().add(v)); m.scale.set(.014,.014,.03+v.length()*.022); m.material.opacity=1-t*t; }); m.material.color.set(color); m.position.copy(p); } }
function dust(p,color=0x9a8f80,n=3,out=V(0,1,0),size=.22){ for(let i=0;i<n;i++) sprite('big_smoke',p.clone().addScaledVector(out,.06),size*(.6+Math.random()*.8),.4+Math.random()*.5,{color,grow:1.9,drag:4,opacity:.62,spin:rnd(2),v:out.clone().multiplyScalar(1.2+Math.random()*1.8).add(V(rnd(.7),Math.random()*.6,rnd(.7)))}); }
function normalOf(p,b){ const c=V(p.x-b.x-.5,p.y-b.y-.5,p.z-b.z-.5), a=[Math.abs(c.x),Math.abs(c.y),Math.abs(c.z)], k=a.indexOf(Math.max(...a)); return V(k===0?Math.sign(c.x):0,k===1?Math.sign(c.y):0,k===2?Math.sign(c.z):0); }
const paved=p=>Math.abs(p.z)<15&&(Math.abs(p.x)<9||Math.abs(p.x+40)<12||Math.abs(p.x+80)<12)||Math.abs(p.x+130)<7;
function impact(p,d,h,size=1){                                   // a bullet in the ground, a block or a wire
  const kind=h.kind==='ground'?(paved(p)?'floor':'ground'):h.kind==='wire'?'wire':h.obj.type, n=h.kind==='ground'?V(0,1,0):h.kind==='wire'?d.clone().negate():normalOf(p,h.obj), c=PALETTE[kind];
  bits(p,c,Math.round(5*size),{n,size:.045+.02*size,speed:2.6+size,life:.7}); dust(p,c[0],Math.max(1,Math.round(1.6*size)),n,.16+.1*size);
  if(kind==='wire'||kind==='obsidian'||kind==='stone'||kind==='floor') sparks(p,Math.round(2+2*size),0xffd070,n);
  if(kind!=='glass'&&kind!=='wire') hole(p,n,(.09+Math.random()*.05)*(1+size*.35));
  hear({glass:'glass',planks:'wood',wire:'clank',wool:'thud'}[kind]||'dust',{vol:.34,at:p,gap:.05});
}
function hole(p,n,size){ const m=take('hole',10,t=>{ m.material.opacity=.95*Math.min(1,(1-t)*3.4); }); m.position.copy(p).addScaledVector(n,.006+Math.random()*.004); m.lookAt(p.clone().add(n)); m.rotateZ(Math.random()*tau); m.scale.setScalar(size*1.7); m.material.opacity=.95; }
function hitBody(p,d,dino,size=1){ const out=d.clone().negate(); bits(p,PALETTE[dino?'dino':'body'],Math.round((dino?4:5)*size),{n:out,size:dino?.05:.045,speed:2.4+size*.7,life:.6}); dust(p,dino?0x8a4038:0xdfe3e6,Math.max(1,Math.round(size)),out,.15+.07*size); if(!dino) sparks(p,Math.round(1+size),0xfff0c0,out); }
const CASE={rifle:[.015,.052],heavy:[.02,.08],shell:[.027,.075]};
function casing(p,right,kind='rifle',power=1){                   // out of the port, an arc, two bounces and a tinkle
  const [w,l]=CASE[kind]||CASE.rifle, v=right.clone().multiplyScalar((2.3+Math.random()*1.2)*power).add(V(rnd(.3),1.25+Math.random()*.7,rnd(.3))), spin=V(rnd(9),rnd(9),16+Math.random()*16); let hits=0;
  const m=take('casing',1.5,(t,dt)=>{ v.y-=15*dt; m.position.addScaledVector(v,dt); if(m.position.y<w/2&&v.y<0){ m.position.y=w/2; v.y*=-.42; v.x*=.55; v.z*=.55; spin.multiplyScalar(.45); if(hits++<2) hear(kind==='shell'?'shellDrop':'tinkle',{vol:.3/hits,rate:kind==='heavy'?.72:1,at:m.position,gap:.03}); if(hits>3){ v.set(0,0,0); spin.set(0,0,0); m.rotation.set(0,m.rotation.y,Math.PI/2*0); } } m.rotation.x+=spin.x*dt; m.rotation.y+=spin.y*dt; m.rotation.z+=spin.z*dt; });
  m.children[0].material.color.set(kind==='shell'?0xb8322a:BRASS); m.position.copy(p); m.scale.set(w,w,l); m.rotation.set(0,me.yaw,0);
}
function scorch(p,r){ const m=take('scorch',14,t=>{ m.material.opacity=.8*Math.min(1,(1-t)*3); }); m.position.set(p.x,.012+Math.random()*.004,p.z); m.scale.setScalar(r*2.3); m.rotation.y=Math.random()*tau; m.material.opacity=.8; }
function boom(p,r){                                              // flash, fireball, smoke column, debris, scorch, shockwave
  glare.world=2.4; glare.colour.set(0xffb060); glare.at.copy(p); glare.far=1; const big=r>4.5, k=r/5;
  sprite('flash',p,r*3.4,.09,{color:0xfff0c8,fade:0,add:1}); sprite('flash',p,r*1.7,.13,{color:0xffffff,add:1});
  for(let i=0;i<(big?14:8);i++){ const v=V(rnd(1),Math.random()*1.1-.15,rnd(1)).normalize().multiplyScalar(r*(1.3+Math.random()*1.7)); sprite(pick(['boom','flash','boom']),p.clone().addScaledVector(v,.05),r*(.42+Math.random()*.35),.3+Math.random()*.3,{color:pick([0xffc060,0xff8a30,0xffe0a0,0xff6a20]),add:1,grow:1.1,drag:6,v,opacity:.95,spin:rnd(3)}); }
  for(let i=0;i<(big?20:11);i++) cueFx(.05+i*.028,()=>{ const a=Math.random()*tau, q=Math.random()*r*.34; sprite('big_smoke',p.clone().add(V(Math.cos(a)*q,.2+Math.random()*r*.3,Math.sin(a)*q)),r*(.3+Math.random()*.26),1.5+Math.random()*1.7,{color:pick([0x3a3632,0x55504a,0x6c665f,0x2a2724]),grow:1.5,drag:1.5,opacity:.8,spin:rnd(.7),v:V(rnd(1.1),1.5+Math.random()*2.6,rnd(1.1)).multiplyScalar(k)}); });
  bits(p,[0x3a332c,0x6b5a45,0x808080,0x55504a],big?38:18,{speed:big?10:7,size:.13*Math.sqrt(k),life:1.7,spread:1.6}); sparks(p,big?26:14,0xffc060,V(0,1.5,0));
  for(let i=0;i<14;i++){ const a=i/14*tau; sprite('big_smoke',V(p.x+Math.cos(a)*.5,Math.max(.25,p.y*.4),p.z+Math.sin(a)*.5),r*.24,.55+Math.random()*.25,{color:0xb3a58e,grow:1.8,drag:3.5,opacity:.55,v:V(Math.cos(a),.05,Math.sin(a)).multiplyScalar(r*3.4)}); }
  ring(p,r,0xffe0b0,.32,{wave:true,width:.3,opacity:.9}); ring(p,r,0xff9c40,1.3,{opacity:.5}); if(p.y<2.4) scorch(p,r*.55);
}
const waiting=[]; function cueFx(delay,fn){ waiting.push({at:delay,fn}); }
// A flat ring on the ground: blast size, hearing range, the pulse
function ring(p,r,color,life,{wave=false,opacity=.85,y=.05}={}){ const m=take('ring',life,t=>{ const s=wave?r*(1-(1-t)*(1-t)):r; m.scale.setScalar(Math.max(.01,s)); m.material.opacity=opacity*(1-t); }); m.material.color.set(color); m.material.opacity=opacity; m.position.set(p.x,y,p.z); m.quaternion.identity(); m.scale.setScalar(wave?.01:r); return m; }
// ---- electricity: short jagged lines, a new shape every 2 ticks
function bolt(a,b,{life=.1,width=.022,jump=.16,color=0x9fdcff}={}){ const l=a.distanceTo(b), n=Math.max(3,Math.min(8,Math.round(l*4))); let p=a.clone(); for(let i=1;i<=n;i++){ const q=a.clone().lerp(b,i/n); if(i<n) q.add(V(rnd(jump),rnd(jump),rnd(jump))); const s=p.clone(), e=q.clone(), m=take('line',life,t=>{ m.material.opacity=(1-t)*(.6+Math.random()*.4); }); m.material.color.set(i%3?color:0xffffff); m.position.copy(s).lerp(e,.5); m.scale.set(width,width,s.distanceTo(e)*1.06); m.lookAt(e); m.material.opacity=1; p=q; } }
function shockBody(m,power=1){                                   // crackling over a target while its stun runs
  const tall=m instanceof Dino?m.tall*(m.lie>.5?.4:1):1.8, wide=m instanceof Dino?m.wide*.5+.25:.34, long=m instanceof Dino?m.reach*.45:.3, c=Math.cos(m.yaw), s=Math.sin(m.yaw), at=()=>{ const x=rnd(wide), z=rnd(long); return V(m.pos.x+x*c+z*s,m.pos.y+tall*(.2+Math.random()*.8),m.pos.z-x*s+z*c); };
  const far=Math.max(1,m.pos.distanceTo(camera.position)/7); for(let i=0;i<3+power;i++){ const a=at(), b=a.clone().add(V(rnd(.6),rnd(.7),rnd(.6)).multiplyScalar(1+tall*.18)); bolt(a,b,{jump:.12+tall*.02,width:(.02+tall*.004)*far,life:.13}); if(i<2) sprite('flash',a,(.55+tall*.1)*Math.sqrt(far),.09,{color:0x8fd0ff,add:1}); }
}
// ---- the net: a mesh that spins open in flight, and one that lies over the target's own shape
function netShape(size){ const g=new T.Group(), mat=netShape.mat??=lit({color:0xe8e2c8,vertexColors:true}); const bar=(x,y,z,sx,sy,sz)=>{ const m=new T.Mesh(boxOf(1,1,1),mat); m.position.set(x,y,z); m.scale.set(sx,sy,sz); m.userData.extra=1; g.add(m); };
  for(let i=-3;i<=3;i++) for(const turn of [0,1]) bar(turn?0:i/3*size,0,turn?i/3*size:0,turn?size*2:.03,.03,turn?.03:size*2); for(const x of [-1,1]) for(const z of [-1,1]) bar(x*size,0,z*size,.13,.13,.13); return g; }
function netWrap(w,h,l){                                         // grid over the top and down the four sides, with weights at the hem
  const g=new T.Group(), mat=netShape.mat??=lit({color:0xe8e2c8,vertexColors:true}), rod=(a,b)=>{ const m=new T.Mesh(boxOf(1,1,1),mat); m.position.copy(a).lerp(b,.5); m.scale.set(.035,.035,a.distanceTo(b)); m.lookAt(b); m.userData.extra=1; g.add(m); };
  const nx=clamp(Math.round(w/.4),3,6), nz=clamp(Math.round(l/.45),3,9), P=(i,j)=>{ const x=(i/nx-.5)*2, z=(j/nz-.5)*2, e=Math.max(Math.abs(x),Math.abs(z)); return V(x*w/2,h*(1-.1*e*e)-Math.sin(i*2.1+j)*.03,z*l/2); };
  for(let i=0;i<=nx;i++) for(let j=0;j<=nz;j++){ if(i<nx) rod(P(i,j),P(i+1,j)); if(j<nz) rod(P(i,j),P(i,j+1)); }
  // the four sides hang down, a little wider and crooked at the hem, with weights there
  const edge=[]; for(let i=0;i<nx;i++) edge.push([i,0]); for(let j=0;j<nz;j++) edge.push([nx,j]); for(let i=nx;i>0;i--) edge.push([i,nz]); for(let j=nz;j>0;j--) edge.push([0,j]); const levels=clamp(Math.round(h/.5),3,6);
  const Q=(k,q)=>{ const [i,j]=edge[k%edge.length], a=P(i,j), out=1+.1*q+.16*q*q+.03*Math.sin(k*2.3+q*5); return V(a.x*out,mix(a.y,.05,q)+(q<1?.04*Math.sin(k*1.7+q*7):0),a.z*out); };
  for(let k=0;k<edge.length;k++){ for(let n=0;n<levels;n++){ rod(Q(k,n/levels),Q(k,(n+1)/levels)); rod(Q(k,(n+1)/levels),Q(k+1,(n+1)/levels)); } if(k%3===0){ const m=new T.Mesh(boxOf(.1,.1,.1),plainMat(0x1a1b1e)); m.position.copy(Q(k,1)); m.userData.extra=1; g.add(m); } }
  return g;
}
function stepFx(dt){
  for(let i=waiting.length-1;i>=0;i--){ waiting[i].at-=dt; if(waiting[i].at<=0){ const w=waiting.splice(i,1)[0]; w.fn(); } }
  for(const f of [...fx]){ f.age+=dt; if(f.age>=f.life) drop(f); else f.step?.(f.age/f.life,dt,f.obj); } glare.world=Math.max(0,glare.world-dt*(glare.far?9:22)); glare.hand=Math.max(0,glare.hand-dt*22); if(!glare.world) glare.far=0;
}
function clearFx(){ waiting.length=0; [...fx].forEach(drop); }
// the pulse leaves the emitter: a ring that runs forward and opens
function pulseRing(p,d,size){ const m=take('ring',.5,t=>{ m.position.copy(p).addScaledVector(d,t*7); m.scale.setScalar(.04+size*t*1.5); m.material.opacity=.95*(1-t); }); m.material.color.set(0xd59bff); m.position.copy(p); m.quaternion.setFromUnitVectors(V(0,1,0),d); m.scale.setScalar(.04); }
