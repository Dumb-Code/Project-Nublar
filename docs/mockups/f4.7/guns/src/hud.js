// The HUD of spec 11, in GUI pixels, with the vanilla font and sprites. Everything marked "test" exists only in this mockup.
let hud, ctx, G={w:426,h:240,s:3};
const glyph={}, inked={};
function readFont(){
  const im=pic.font, c=document.createElement('canvas'); c.width=im.width; c.height=im.height; const x=c.getContext('2d'); x.drawImage(im,0,0); const d=x.getImageData(0,0,im.width,im.height).data;
  BAKED.glyphs.forEach((row,r)=>[...row].forEach((ch,k)=>{ if(ch==='\u0000') return; let w=0; for(let i=0;i<8;i++) for(let j=0;j<8;j++) if(d[((r*8+j)*im.width+k*8+i)*4+3]>0) w=i+1; glyph[ch]=[k*8,r*8,ch===' '?3:w]; }));
  glyph['−']=glyph['-']; glyph['×']=glyph['x']; glyph['·']=glyph['∙']; glyph['’']=glyph["'"];
}
const textWidth=t=>[...t].reduce((a,ch)=>a+(glyph[ch]||glyph['?'])[2]+1,0);
function ink(color){ return inked[color]??=(()=>{ const c=document.createElement('canvas'); c.width=pic.font.width; c.height=pic.font.height; const x=c.getContext('2d'); x.drawImage(pic.font,0,0); x.globalCompositeOperation='source-in'; x.fillStyle=color; x.fillRect(0,0,c.width,c.height); return c; })(); }
function pixelText(x,text,px,py,color='#ffffff',shadow=true){
  if(shadow) pixelText(x,text,px+1,py+1,'#262626',false); const im=ink(color); for(const ch of text){ const [u,v,w]=glyph[ch]||glyph['?']; if(ch!==' ') x.drawImage(im,u,v,w,8,px,py,w,8); px+=w+1; } return px;
}
function wrapText(t,w){ const out=['']; for(const word of t.split(' ')){ const a=out[out.length-1], b=a?a+' '+word:word; if(a&&textWidth(b)>w) out.push(word); else out[out.length-1]=b; } return out; }
const centred=(t,x,y,c,s)=>pixelText(ctx,t,Math.round(x-textWidth(t)/2),y,c,s);
const box=(x,y,w,h,c)=>{ ctx.fillStyle=c; ctx.fillRect(x,y,w,h); };
function sizeHud(){
  const dpr=window.devicePixelRatio||1, w=Math.round(view.clientWidth*dpr), h=Math.round(view.clientHeight*dpr); if(hud.width!==w||hud.height!==h){ hud.width=w; hud.height=h; renderer.setPixelRatio(dpr); renderer.setSize(view.clientWidth,view.clientHeight,false); camera.aspect=w/h; camera.updateProjectionMatrix(); }
  G.s=Math.max(1,Math.floor(Math.min(w/400,h/225))); G.w=w/G.s; G.h=h/G.s;
}
const onScreen=p=>{ const v=p.clone().project(camera); return v.z<1&&v.z>-1?[(v.x+1)/2*G.w,(1-v.y)/2*G.h]:null; };
const degPx=a=>Math.tan(a*rad)/Math.tan(camera.fov/2*rad)*G.h/2;
// how far a flying thing has dropped at a distance, as an angle below the line of sight
function dropAngle(speed,g,dist){ const n=dist/speed; return Math.atan(g*n*(n-1)/2/dist)/rad; }
function drawHud(t){
  sizeHud(); ctx.setTransform(G.s,0,0,G.s,0,0); ctx.imageSmoothingEnabled=false; ctx.clearRect(0,0,G.w,G.h);
  const cx=G.w/2, cy=G.h/2, scope=gun.scope&&cam.first&&me.aim>.92;
  if(me.blur>0) box(0,0,G.w,G.h,'rgba(120,150,190,.18)');
  if(scope) scopePicture(cx,cy);
  findFocus();
  if(!swap.open){
    if(showTest) testLabels(t);
    animalBar(t); crosshair(cx,cy,scope,t); marks(cx,cy,t); reloadBar(cx,cy,t);
    if(cam.block){ const p=onScreen(cam.block); if(p&&Math.hypot(p[0]-cx,p[1]-cy)>8){ ctx.strokeStyle='#ff8a5c'; ctx.lineWidth=1; ctx.beginPath(); ctx.arc(p[0],p[1],4,0,tau); ctx.stroke(); box(p[0]-6,p[1]-.5,12,1,'#ff8a5c'); } }
    if(showTest) map(t);
  }
  if(!swap.open){ pulseMarks(cx,cy,t); hotbar(); panel(t); }
  if(me.note&&t<me.note.until){ const lines=wrapText(me.note.text,190); lines.forEach((q,i)=>centred(q,cx,G.h-52-(lines.length-i)*10,'#ffe38a')); }
  if(t-me.hurt*TICK<.25&&me.hurt){ box(0,0,G.w,G.h,'rgba(200,30,20,.18)'); }
  if(swap.open) drawSwap(t);
}
// 4.7: brackets close round the painted target and stay with the mark; a small ring fills until the next pulse
function pulseMarks(cx,cy,t){
  if(!gun.has('pulse')||!gun.has('laser')) return; const draw=(m,k,c,text)=>{ const dino=m instanceof Dino, h=dino?m.tall*(m.lie>.5?.45:1):1.85, a=onScreen(m.pos.clone().add(V(0,h,0))), b=onScreen(m.pos.clone()); if(!a||!b) return; const H=Math.max(10,b[1]-a[1])*(1.06+.6*(1-k)), W=Math.max(8,dino?H*Math.min(1.5,m.reach/m.tall*1.1):H*.42)*(1), x=(a[0]+b[0])/2, y=(a[1]+b[1])/2, l=Math.min(7,H*.22);
    for(const sx of [-1,1]) for(const sy of [-1,1]) for(const [col,g] of [['rgba(0,0,0,.6)',.6],[c,0]]){ const px=x+sx*W/2, py=y+sy*H/2; box(px-(sx>0?l:0)-g,py-.6-g,l+2*g,1.2+2*g,col); box(px-.6-g,py-(sy>0?l:0)-g,1.2+2*g,l+2*g,col); } if(text) centred(text,x,y-H/2-10,c); };
  const p=gun.painted; if(p) draw(p.m,1,'#d59bff','Painted '+Math.max(0,p.until-t).toFixed(1)); else if(me.paint) draw(me.paint.m,clamp(me.paint.t/PULSE.paint),'rgba(255,255,255,.85)');
  const q=clamp((t-(gun.pulsedAt??-99))/PULSE.every), x=cx+20, y=cy+8; ctx.lineWidth=2; ctx.strokeStyle='rgba(0,0,0,.6)'; ctx.beginPath(); ctx.arc(x,y,3.6,0,tau); ctx.stroke(); ctx.lineWidth=1.3; ctx.strokeStyle=q>=1?'#d59bff':'#8f7aa6'; ctx.beginPath(); ctx.arc(x,y,3.6,-Math.PI/2,-Math.PI/2+tau*q); ctx.stroke(); if(p&&q>=1) pixelText(ctx,'I',x+7,y-4,'#d59bff');
}
let showTest=true, focus=null;                                    // the animal nearest to the crosshair
function findFocus(){ let score=.8; focus=null; const e=eye(), d=sightLine(); for(const a of dinos){ const s=a.pos.clone().add(V(0,Math.min(a.tall,5)*.6*(a.lie>.5?.4:1),0)).sub(e).normalize().dot(d); if(s>score){ score=s; focus=a; } } }
function scopePicture(cx,cy){
  const s=Math.min(G.w,G.h)*1.02, x=cx-s/2, y=cy-s/2; ctx.drawImage(pic.spyglass,x,y,s,s); box(0,0,x+.5,G.h,'#000'); box(x+s-.5,0,G.w-x-s+1,G.h,'#000');
  const night2=gun.scope.m.night&&night, c=night2?'#9dffb0':'#101214'; box(cx-s*.36,cy-.25,s*.3,.5,c); box(cx+s*.06,cy-.25,s*.3,.5,c); box(cx-.25,cy+s*.06,.5,s*.3,c); box(cx-.25,cy-s*.36,.5,s*.3,c); box(cx-.75,cy-.75,1.5,1.5,'#ff3b30');
  for(let i=1;i<5;i++){ box(cx-s*.06*i-.25,cy-1.5,.5,3,c); box(cx+s*.06*i-.25,cy-1.5,.5,3,c); }
  centred('×'+gun.zoom,cx-s*.24,cy+s*.27,'#dfe6ea'); centred(countText(),cx+s*.24,cy+s*.27,gun.loaded?'#dfe6ea':'#ff8a70');
}
function crossKind(){ const m=gun.now; if(m.gl==='buck') return 'shotgun'; if(m.gl) return 'drop'; if(gun.heavyDart) return 'dart'; return gun.def.cls; }
function crosshair(cx,cy,scope,t){
  if(me.view==='front'&&!cam.first) return; if(scope){ ladder(cx,cy,crossKind()); return; }
  const kind=crossKind(), sight=gun.parts.find(p=>p.slot==='Sight'), aimed=cam.first&&me.aim>.7&&sight&&!gun.def.noAim;
  if(aimed){ const holo=sight.m.zoom===1.25; if(holo){ box(cx-.75,cy-.75,1.5,1.5,'#ff4438'); ctx.strokeStyle='rgba(255,68,56,.8)'; ctx.lineWidth=.6; ctx.beginPath(); ctx.arc(cx,cy,5,0,tau); ctx.stroke(); } if(kind==='drop'||kind==='dart') ladder(cx,cy,kind); return; }
  const set=handling(), r=Math.max(2,degPx(gun.spread(set))), white='rgba(255,255,255,.92)', dark='rgba(0,0,0,.5)', hold=me.seat==='gunner'&&Math.abs(wrap(me.yaw-jeepBody.rotation.y))<.35&&me.pitch<0.02;
  const bar=(x,y,w,h)=>{ box(x-.5,y-.5,w+1,h+1,dark); box(x,y,w,h,white); }; const no=whyNot();
  if(hold||(no&&no.length>8)||(blockedBarrel()&&!me.seat)){ ctx.strokeStyle='#ff5a48'; ctx.lineWidth=1.2; ctx.beginPath(); ctx.moveTo(cx-4,cy-4); ctx.lineTo(cx+4,cy+4); ctx.moveTo(cx+4,cy-4); ctx.lineTo(cx-4,cy+4); ctx.stroke(); return; }
  const near=()=>{ const h=cast(eye(),sightLine(),gun.range); return !!h&&(h.kind==='dino'||h.kind==='dummy'); };
  if(kind==='rifle'){ bar(cx-.5,cy-.5,1,1); bar(cx-r-5,cy-.5,5,1); bar(cx+r,cy-.5,5,1); bar(cx-.5,cy-r-5,1,5); bar(cx-.5,cy+r,1,5); }
  else if(kind==='shotgun'){ bar(cx-.5,cy-.5,1,1); for(const [c,w] of [[dark,2],[white,1]]){ ctx.strokeStyle=c; ctx.lineWidth=w; ctx.beginPath(); ctx.arc(cx,cy,r,0,tau); ctx.stroke(); } }
  else if(kind==='dart'||kind==='drop'){ bar(cx-.5,cy-.5,1,1); if(r>4){ bar(cx-r-3,cy-.5,3,1); bar(cx+r,cy-.5,3,1); } ladder(cx,cy,kind); }
  else if(kind==='net'){ const on=near(); ctx.strokeStyle=on?'#ffffff':'rgba(255,255,255,.55)'; ctx.lineWidth=on?2:1; ctx.setLineDash(on?[]:[2,2]); for(const s of [-1,1]){ ctx.beginPath(); ctx.moveTo(cx+s*12,cy-10); ctx.lineTo(cx+s*17,cy-10); ctx.lineTo(cx+s*17,cy+10); ctx.lineTo(cx+s*12,cy+10); ctx.stroke(); } ctx.setLineDash([]); bar(cx-.5,cy-.5,1,1); }
  else if(kind==='taser'){ const on=near(); bar(cx-.5,cy-.5,1,1); for(const s of [-1,1]){ if(on) bar(cx+s*6-1,cy-4,2,8); else{ ctx.strokeStyle=white; ctx.lineWidth=.7; ctx.strokeRect(cx+s*6-1,cy-4,2,8); } } const y=cy+degPx(dropAngle(gun.speed,gun.def.proj?.g||.03,gun.range)); if(!gun.def.touch) bar(cx-2.5,y-.5,5,1); }
  else if(kind==='boar'){ const q=Math.max(9,r*.7); for(const x of [-1,1]) for(const y of [-1,1]){ bar(cx+x*q-(x>0?4:0),cy+y*q-.5,4,1); bar(cx+x*q-.5,cy+y*q-(y>0?4:0),1,4); } if(me.aim>.6) bar(cx-.5,cy-.5,1,1); }
  if(gun.def.id==='at4'&&gun.fitted.has('laser')&&me.laser){ const d=Math.min(me.laser,100), y=cy+degPx(dropAngle(gun.speed,.01,d)); pixelText(ctx,Math.round(me.laser)+' m',cx+12,y-4,'#ff8a80'); box(cx-7,y-.5,14,1,'#ff5a50'); }
}
function ladder(cx,cy,kind){
  if(kind!=='dart'&&kind!=='drop') return; const m=gun.now, p=m.gl&&GL[m.gl].proj, speed=p?p.speed:gun.speed, g=p?p.g:gun.heavyDart?HEAVY.g:gun.def.proj.g, range=p?p.range:gun.range;
  const steps=kind==='dart'?[range/3,range*2/3,range]:Array.from({length:Math.floor(range/25)},(_,i)=>(i+1)*25);
  steps.forEach((d,i)=>{ const y=cy+degPx(dropAngle(speed,g,d)), w=kind==='dart'?5-i:7-i; if(y-cy<1||y>G.h-40) return; box(cx-w/2-.5,y-.5,w+1,1.6,'rgba(0,0,0,.5)'); box(cx-w/2,y-.25,w,.9,'#fff'); });
}
function marks(cx,cy,t){
  if(!me.mark) return; const m=me.mark.type, age=Math.max(0,t-me.mark.time), len=['kill','dart','taser'].includes(m)?.4:.25; if(age>len) return; const q=age/len; ctx.globalAlpha=1-Math.max(0,q-.55)*2.2; const big=(m==='kill'?6+4*quick(q):4.5+2.4*(1-quick(Math.min(1,q*2.4)))), gap=m==='kill'?2.2+3*quick(q):2.2+1.6*(1-quick(Math.min(1,q*2.4)));
  if(['hit','head','kill'].includes(m)){ const c={hit:'#fff',head:'#ffd24a',kill:'#ff3b30'}[m]; ctx.lineWidth=m==='kill'?2:1.4; for(const [s,w] of [['rgba(0,0,0,.6)',ctx.lineWidth+1],[c,ctx.lineWidth]]){ ctx.strokeStyle=s; ctx.lineWidth=w; ctx.beginPath(); for(const [x,y] of [[-1,-1],[1,-1],[-1,1],[1,1]]){ ctx.moveTo(cx+x*gap,cy+y*gap); ctx.lineTo(cx+x*big*1.33,cy+y*big*1.33); } ctx.stroke(); } if(m==='head') box(cx-1,cy-1,2,2,'#ffd24a'); }
  else if(m==='none'){ ctx.strokeStyle='#fff'; ctx.lineWidth=1; ctx.beginPath(); ctx.arc(cx,cy,5,0,tau); ctx.stroke(); }
  else if(m==='dart'||m==='taser'){ ctx.strokeStyle='#4aa8ff'; ctx.lineWidth=2; ctx.beginPath(); ctx.arc(cx,cy,6+3*(1-quick(Math.min(1,q*2.4))),0,tau); ctx.stroke(); if(m==='taser') for(const s of [-1,1]) box(cx+s*3-.75,cy-9,1.5,5,'#9fdcff'); }
  else if(m==='shield'){ ctx.fillStyle='#b9c2ca'; ctx.strokeStyle='rgba(0,0,0,.7)'; ctx.lineWidth=.8; ctx.beginPath(); ctx.moveTo(cx-5,cy-5); ctx.lineTo(cx+5,cy-5); ctx.lineTo(cx+5,cy+1); ctx.lineTo(cx,cy+6); ctx.lineTo(cx-5,cy+1); ctx.closePath(); ctx.fill(); ctx.stroke(); }
  ctx.globalAlpha=1;
}
function reloadBar(cx,cy,t){
  const x=cx-30, y=cy+14;
  if(gun.jammed){ if(me.clearing){ box(x-1,y-1,62,6,'rgba(0,0,0,.6)'); box(x,y,60*clamp(me.clearing.t/me.clearing.len),4,'#e8c24a'); centred('Clearing',cx,y+7,'#e8c24a'); } else centred('Jammed  [R]',cx,y-2,'#ff7a5c'); return; }
  if(me.placing>0){ box(x-1,y-1,62,6,'rgba(0,0,0,.6)'); box(x,y,60*(1-me.placing),4,'#c8d0d8'); centred('Setting it down',cx,y+7); return; }
  const r=me.reload; if(!r){ if(me.bipod>0&&gun.has('bipod')) centred(me.bipod>=.4?'Bipod down':'Setting the bipod',cx,y,me.bipod>=.4?'#9fe6a0':'#ddd'); return; }
  const shakeX=r.pressed==='miss'?Math.sin(t*60)*.8:0; box(x-1+shakeX,y-1,62,6,'rgba(0,0,0,.6)'); box(x+shakeX,y,60*clamp(r.t/r.total),4,r.pressed==='good'?'#58d86a':r.pressed==='miss'?'#a06a62':'#b8bec4');
  if(server.timed&&!r.pressed){ const a=.55*60, w=Math.max(1.5,.25/r.total*60); box(x+a-1,y-2,w+2,8,'rgba(0,0,0,.7)'); box(x+a,y-1,w,6,'#fff'); }
  if(!r.tube){ box(x+60*r.counts/r.total-.25,y,.5,4,'#30363c'); }
}
function hotbar(){
  const x=Math.round(G.w/2-91), y=G.h-22, i=GUNS.findIndex(d=>d.id===gun.def.id), page=Math.min(GUNS.length-9,Math.max(0,i-4)); ctx.drawImage(pic.hotbar,x,y); ctx.drawImage(pic.hotbar_sel,x-1+(i-page)*20,y-1);
  for(let k=0;k<9;k++){ const d=GUNS[page+k]; if(!d) continue; const im=icon(d,guns[d.id],[96,96]); ctx.imageSmoothingEnabled=true; ctx.save(); ctx.translate(x+11+k*20,y+11); ctx.rotate(-.7); ctx.drawImage(im,-10,-10,20,20); ctx.restore(); ctx.imageSmoothingEnabled=false;
    const g=guns[d.id]; if(server.wear&&!d.once&&g.durability<1){ box(x+5+k*20,y+16,13,2,'#000'); const q=g.durability; box(x+5+k*20,y+16,Math.round(13*q),1,`hsl(${120*q},100%,45%)`); } }
  hotbar.page=page; for(let k=0;k<10;k++){ ctx.drawImage(pic.heart_empty,x+k*8,y-17); const v=me.hp-k*2; if(v>=2) ctx.drawImage(pic.heart,x+k*8,y-17); else if(v>0) ctx.drawImage(pic.heart_half,x+k*8,y-17); }
}
function wrench(x,y,bad){ ctx.save(); ctx.translate(x+4.5,y+4.5); ctx.rotate(.78); const c=bad?'#ff5a48':'#e8c24a'; box(-1,-2,2,6.5,c); box(-2.5,-4.5,1.6,3,c); box(.9,-4.5,1.6,3,c); box(-2.5,-2,5,1.4,c); ctx.restore(); if(bad){ ctx.strokeStyle='#ff5a48'; ctx.lineWidth=1.2; ctx.beginPath(); ctx.moveTo(x,y); ctx.lineTo(x+9,y+9); ctx.stroke(); } }
function panel(t){
  const g=gun, d=g.def, w=90, h=24, x=G.w-9-w, y=(me.seat?G.h-126:G.h-26)-h; box(x,y,w,h,'rgba(12,14,17,.66)');
  ctx.imageSmoothingEnabled=true; ctx.drawImage(icon(d,g,[156,84]),x+1,y+1,26,14); ctx.imageSmoothingEnabled=false;
  let a=d.twin?`${g.tubes[0]}+${g.tubes[1]}`:g.now.gl?String(g.loaded):String(g.rounds); const spare=server.infinite?'no limit':g.now.gl?g.spare40:d.ammo==='none'?'':g.spare; const text=d.ammo==='none'?a+' shocks':a+' / '+spare, low=g.loaded<=g.magazine*.25;
  const end=pixelText(ctx,text,x+29,y+4,low?'#ff9a80':'#ffffff'); if(g.jammed){ box(x+28,y+7.5,end-x-29,1,'#ff5a48'); }
  if(g.fitted.has('gas')) for(let i=0;i<4;i++){ box(end+2+i*4,y+5,3,6,'#22282e'); box(end+2+i*4,y+5+6*(1-clamp(g.gas/25-i)),3,6*clamp(g.gas/25-i),g.gas<50?'#ff9a5c':'#8fd0ff'); }
  const part=g.now.gl?'':g.has('bipod')&&me.bipod>=.4?' · bipod':g.scope?' · ×'+g.zoom:''; let line2=(g.now.gl?g.now.name:g.modes.length>1||d.auto?g.now.name:AMMO[d.ammo])+part; while(textWidth(line2)>w-(g.worn?16:6)) line2=line2.slice(0,-1); pixelText(ctx,line2.replace('·','-'),x+3,y+15,'#b9c2ca'); if(g.worn) wrench(x+w-11,y+13,g.worn===2);
  if(d.spin){ const by=y-6; box(x+w-61,by-1,62,6,'rgba(0,0,0,.55)'); box(x+w-60,by,60*g.heat/100,4,g.lock?'#ff3b30':g.heat>=75?'#ff7a3c':'#f0b64a'); if(g.spin>0) box(x+w-60,by+3,60*g.spin,1,'#ffffff'); pixelText(ctx,g.lock?'LOCKED '+g.lock.toFixed(1):'Heat',x+w-60-textWidth(g.lock?'LOCKED '+g.lock.toFixed(1):'Heat')-3,by-2,g.lock?'#ff7a5c':'#d8dee4');
    if(shieldOn()){ const s=g.shield, max=SHIELD.hold[onGun()?1:0], sy=by-5; box(x+w-61,sy-1,62,4,'rgba(0,0,0,.55)'); box(x+w-60,sy,60*clamp(s.hp/max),2,s.down>0?'#7a4038':shieldUp()?'#9fd4ff':'#6a7a88'); const st=s.down>0?'Shield down '+s.down.toFixed(1):shieldUp()?'Shield':'Shield idle'; pixelText(ctx,st,x+w-63-textWidth(st),sy-9,s.down>0?'#ff7a5c':'#bcd8ee'); } }
}
// 11.4: over the animal. Blue = sleep, notch = asleep, hatched red end = OVERDOSE, pale block = your next dart
function animalBar(t){
  const sleepTool=['dart','net','taser'].includes(gun.def.cls)||gun.heavyDart; if(!sleepTool) return; const a=focus; if(!a||a.dead||a.pos.distanceTo(me.pos)>48) return; const p=onScreen(a.pos.clone().add(V(0,Math.min(a.tall,6)*(a.asleep?.55:1)+.5,0))); if(!p) return; const x=clamp(p[0]-30,4,G.w-64), y=clamp(p[1]-14,14,G.h-70), top=Math.max(a.danger*1.35,a.danger+110), px=v=>60*clamp(v/top);
  box(x-2,y-2,64,8,'rgba(8,10,14,.82)'); box(x,y,60,4,'#2a3038'); const dx=px(a.danger); box(x+dx,y,60-dx,4,'#5a1512'); ctx.save(); ctx.beginPath(); ctx.rect(x+dx,y,60-dx,4); ctx.clip(); ctx.strokeStyle='#ff4a3c'; ctx.lineWidth=.8; for(let i=-4;i<64;i+=3){ ctx.beginPath(); ctx.moveTo(x+dx+i,y+4); ctx.lineTo(x+dx+i+4,y); ctx.stroke(); } ctx.restore();
  if(gun.def.cls==='dart'||gun.heavyDart){ const q=doseOf(gun,gun.heavyDart?2:gun.now.id==='both'?Math.max(1,gun.rounds):1); box(x+px(a.meter),y+.5,px(a.meter+q)-px(a.meter),3,a.meter+q>a.danger?'rgba(255,190,180,.75)':'rgba(190,220,255,.6)'); }
  box(x,y,px(a.meter),4,a.meter>a.danger?'#ff3b30':'#3d9bff'); box(x+px(a.need)-.5,y-2,1,8,'#ffffff');
  const left=a.meter>a.danger?'OVERDOSE':a.asleep?(()=>{ const s=Math.ceil(a.meter/(a.need/a.sleepTime)); return 'Asleep '+Math.floor(s/60)+':'+String(s%60).padStart(2,'0'); })():a.falling?'Falls':a.drowsy?'Drowsy':a.stun>0?'Stunned '+a.stun.toFixed(1):a.held>0?a.hold+' '+a.held.toFixed(1):''; if(left) centred(left,x+30,y-12,a.meter>a.danger?'#ff6a5c':'#cfe4ff');
}
// ---- test: labels over the targets, and who hears the shot
function testLabels(t){
  ctx.save(); ctx.textAlign='center'; const say2=(p,lines,up=0)=>{ const q=onScreen(p); if(!q||q[0]<-20||q[0]>G.w+20) return; const l=p.distanceTo(camera.position), s=clamp(26/Math.max(6,l),.55,1); ctx.save(); ctx.translate(q[0],q[1]-up); ctx.scale(s,s); lines.forEach(([text,c,bar],i)=>{ const y=(i-lines.length)*9.5; if(bar!==undefined){ box(-25,y+2,50,4,'rgba(0,0,0,.6)'); box(-24,y+3,48*clamp(bar),2,c); return; } ctx.font='600 7.5px system-ui,sans-serif'; const w=ctx.measureText(text).width+6; box(-w/2,y,w,9.5,'rgba(10,20,26,.72)'); ctx.fillStyle=c; ctx.fillText(text,0,y+7.3); }); ctx.restore(); };
  for(const m of dummies){ if(Math.abs(m.pos.x-me.pos.x)>40) continue; const c=gun.computed(m.armourData), r=m.result, lines=[[m.name,'#d9f2ff'],['','#ff5a5a',m.hp/20]]; if(r) lines.push([`${r.hits} hit${r.hits>1?'s':''}, ${r.seconds.toFixed(2)} s`,'#ffe38a']); else if(m.hits) lines.push([`${m.hits} hit${m.hits>1?'s':''}, ${m.hp.toFixed(1)} left`,'#fff']); if(c) lines.push([gun.def.once&&c.hits>1?`spec: lives with ${(20-c.per).toFixed(0)} health`:`spec ${c.hits} / ${c.seconds.toFixed(2)} s`,'#9fd8b0']); if(m.stun>0) lines.push(['Stunned '+m.stun.toFixed(1),'#9fdcff']); if(m.held>0) lines.push(['Held '+m.held.toFixed(1),'#9fdcff']); if(m.slow>0) lines.push(['Slowed '+m.slow.toFixed(1),'#9fdcff']); if(m.burn>0) lines.push(['Burning','#ffb060']); if(m.guard) lines.push(['Shield up','#cfd6dc']); say2(m.pos.clone().add(V(0,2.05,0)),lines); }
  for(const a of dinos){ if(a.pos.distanceTo(me.pos)>90) continue; if(a!==focus&&!a.act){ say2(a.pos.clone().add(V(0,Math.min(a.tall,5)*(a.lie>.5?.5:1)+.4,0)),[[a.s.name,'#9fb4c0']]); continue; } if(a!==focus){ say2(a.pos.clone().add(V(0,Math.min(a.tall,5)+.4,0)),[[a.s.name,'#9fb4c0'],[(a.act.type==='hunt'?'Stand-in for an Indoraptor: ':'')+a.act.text,'#ffcf70']]); continue; } const c=gun.computed(a.s), lines=[[a.s.name,'#d9f2ff'],['','#ff5a5a',a.hp/a.max],[`${a.hp.toFixed(a.hp<a.max?1:0)} / ${a.max}`+(a.hits?`, ${a.hits} hits`:'')+(a.dead?', dead':''),'#fff']]; if(c) lines.push([`needs ${c.hits} hits`,'#9fd8b0']); if(a.dartCount) lines.push([`${a.dartCount} dart${a.dartCount>1?'s':''}, ${Math.round(a.meter)} of ${Math.round(a.need)}`,'#8fc4ff']); if(a.meter>a.danger) lines.push([`Overdose: ${a.over.toFixed(1)} health lost`,'#ff8a80']); if(a.act) lines.push([(a.act.type==='hunt'?'Stand-in for an Indoraptor: ':'')+a.act.text,'#ffcf70']); if(a.stun>0) lines.push(['Stunned '+a.stun.toFixed(1),'#9fdcff']); if(a.held>0) lines.push([a.hold+' '+a.held.toFixed(1),'#9fdcff']); say2(a.pos.clone().add(V(0,Math.min(a.tall,5)*(a.lie>.5?.5:1)+.7,0)),lines,(gun.def.cls==='dart'||gun.def.cls==='net'||gun.def.cls==='taser'||gun.heavyDart)?34:0); }
  for(const m of foes) if(m.pos.distanceTo(me.pos)<30) say2(m.pos.clone().add(V(0,2.05,0)),[[m.name,'#ffd0c8'],['','#ff5a5a',m.hp/20]]);
  ctx.restore();
}
function map(t){
  if(!hearing||t-hearing.at>4) return; const r=30, x=G.w-r-9, y=r+12, k=r/Math.max(hearing.range,40)*.94; ctx.save(); ctx.globalAlpha=clamp(4-(t-hearing.at)); ctx.fillStyle='rgba(8,14,18,.72)'; ctx.beginPath(); ctx.arc(x,y,r+3,0,tau); ctx.fill(); ctx.strokeStyle=hearing.range>32?'#ff9c50':'#7fdc9c'; ctx.lineWidth=1; ctx.beginPath(); ctx.arc(x,y,hearing.range*k,0,tau); ctx.stroke();
  box(x-1,y-1,2,2,'#fff'); for(const [a,on] of hearing.who){ let dx=(a.pos.x-hearing.pos.x)*k, dy=(a.pos.z-hearing.pos.z)*k; const l=Math.hypot(dx,dy); if(l>r+1){ dx*=(r+1)/l; dy*=(r+1)/l; } box(x+dx-1,y+dy-1,2,2,on?'#ffcf70':'#6d7a84'); } ctx.textAlign='center'; ctx.font='600 7px system-ui,sans-serif'; ctx.fillStyle='#e6eef2'; ctx.fillText(`heard at ${Math.round(hearing.range)}`,x,y+r+11); ctx.fillText(`${hearing.who.filter(q=>q[1]).length} of ${hearing.who.length} animals`,x,y+r+19); ctx.restore();
}
