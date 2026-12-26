// The swap screen, key N (4.4). Vanilla font and button sprites, in GUI pixels.
const swap={open:false,slot:null,hot:null,zones:[],mouse:[-1,-1]};
const swapBlock=()=>me.trigger?'You are firing':me.reload?'You are reloading':me.post||me.seat==='gunner'?'You are manning the gun':me.placing>0?'You are setting it down':gun.jammed?'The gun is jammed':'';
function toggleSwap(on=!swap.open){
  if(on){ const no=swapBlock(); if(no){ say('No parts now: '+no); return; } cancel(); swap.slot=gun.def.parts[0]?.slot||null; document.exitPointerLock?.(); }
  else if(swap.open) me.draw=gun.drawTime;                       // the gun needs its draw time after the screen closes
  swap.open=on;
}
function nine(key,x,y,w,h){                                      // vanilla button.png, border 3
  const im=pic[key], W=im.width, H=im.height, s=W/200, b=3; ctx.imageSmoothingEnabled=false;
  const xs=[[0,b],[b,200-2*b],[200-b,b]], ys=[[0,b],[b,20-2*b],[20-b,b]], X=[[x,b],[x+b,w-2*b],[x+w-b,b]], Y=[[y,b],[y+b,h-2*b],[y+h-b,b]];
  for(let i=0;i<3;i++) for(let j=0;j<3;j++){ if(i===1) for(let q=0;q<X[1][1];q+=194){ const n=Math.min(194,X[1][1]-q); ctx.drawImage(im,xs[1][0]*s,ys[j][0]*s,n*s,ys[j][1]*s,X[1][0]+q,Y[j][0],n,Y[j][1]); } else ctx.drawImage(im,xs[i][0]*s,ys[j][0]*s,xs[i][1]*s,ys[j][1]*s,X[i][0],Y[j][0],X[i][1],Y[j][1]); }
}
function key(x,y,w,h,text,fn,{on=true,sel=false,part=null,colour,pic:im,name}={}){
  const [mx,my]=swap.mouse, over=on&&mx>=x&&mx<x+w&&my>=y&&my<y+h; nine(!on?'button_off':over||sel?'button_hi':'button',x,y,w,h); if(over) swap.hot=part; let tx=x+w/2, max=w-6;
  if(im){ ctx.imageSmoothingEnabled=true; ctx.drawImage(im,x+3,y+h/2-7,28,14); ctx.imageSmoothingEnabled=false; tx+=14; max-=30; } const c=colour||(on?'#ffffff':'#a0a0a0'), words=text.split(' '); if(textWidth(text)>max&&words.length>1&&!im){ const cut=Math.ceil(words.length/2); centred(words.slice(0,cut).join(' '),tx,y+1,c); centred(words.slice(cut).join(' '),tx,y+10,c); } else{ let s=text; while(textWidth(s)>max&&s.length>2) s=s.slice(0,-1); centred(s,tx,y+h/2-4,c); } if(on&&fn) swap.zones.push({x,y,w,h,fn,name:name||text});
}
function numbers(g){                                             // the values the screen compares
  const still={aim:1}, hip={}; return [['Aim time',g.def.noAim?null:g.aimTime,'s',-1],['Draw time',g.drawTime,'s',-1],['Recoil',g.kick({})[0],'°',-1],['Hip spread',g.spread(hip),'°',-1],['Aimed, still',g.def.spin?null:g.spread(still),'°',-1],['Aimed, moving',g.def.spin?null:g.spread({aim:1,moving:true}),'°',-1],
    ['Range',g.range,'',1],['Magazine',g.magazine,'',1],['Heard at',g.heardAt,'',-1],['Zoom',g.def.noAim?null:g.zoom,'×',1],['Aimed walk',g.walk*100,'%',1]].filter(r=>r[1]!==null&&r[1]!==undefined&&!Number.isNaN(r[1]));
}
const short=v=>String(Math.round(v*100)/100);
function drawSwap(){
  const W=G.w, H=G.h, d=gun.def, right=176, wide=W-right-16; swap.zones=[]; swap.hot=null; box(0,0,W,H,'rgba(10,12,15,.88)');
  pixelText(ctx,'Parts: '+d.name,10,7); pixelText(ctx,d.standin?STANDIN:'Click a place, then a part',10,18,d.standin?'#ffe38a':'#9aa6b0',false);
  const gw=Math.min(230,wide-10), gh=62, gx=10+(wide-10-gw)/2, gy=56, k=4; ctx.imageSmoothingEnabled=false; box(10,gy-2,wide-10,gh+4,'rgba(140,153,165,.55)'); ctx.drawImage(picture(d,gun,Math.round(gw*k),Math.round(gh*k)),gx,gy,gw,gh); const at=picture.map;
  const slots=[...new Set(d.parts.map(p=>p.slot))]; if(!slots.length) pixelText(ctx,d.id==='rod'?'No parts are modelled for the rod':'The parts come from the groups of the model file',10,gy+gh+10,'#ffe38a');
  const top=slots.filter(s=>/Sight|Rail|Side|Muzzle|Tanks|Shield/.test(s)), low=slots.filter(s=>!top.includes(s)), rowOf=(list,y)=>{ const w=Math.min(104,(wide-10)/Math.max(1,list.length)-3), x0=10; list.forEach((s,i)=>{
    const fitted=gun.parts.find(p=>p.slot===s), bx=x0+i*(w+3), g=fitted&&!d.standin&&boundsCache(d,fitted.groups); if(g){ const [px,py]=at([g.x,g.y,g.z]); ctx.strokeStyle=swap.slot===s?'#ffe38a':'rgba(255,255,255,.55)'; ctx.lineWidth=.7; ctx.beginPath(); ctx.moveTo(bx+w/2,y+(y<gy?20:0)); ctx.lineTo(gx+px/k,gy+py/k); ctx.stroke(); }
    key(bx,y,w,20,fitted?fitted.name:s+': -',()=>{ swap.slot=s; },{sel:swap.slot===s,colour:fitted?.built?'#a8a8a8':fitted?'#ffffff':'#c8d4dc',name:'slot:'+s}); }); };
  rowOf(top,31); rowOf(low,gy+gh+5);
  const y=gy+gh+31, left=10, lw=Math.min(200,wide-10); if(swap.slot){ pixelText(ctx,swap.slot,left,y); const list=d.parts.filter(p=>p.slot===swap.slot);
    list.forEach((p,i)=>{ const on=gun.fitted.has(p.id), used=gun.parts.includes(p); key(left,y+10+i*20,lw,20,p.built?p.name+': built in':on?p.name+': take off':p.name,p.built?null:()=>{ on?gun.remove(p.id):gun.fit(p.id); play.click(); },{on:!p.built,sel:used,part:p,pic:d.standin?null:icon(d,gun,[112,56],{only:p.groups,pad:1.3}),name:'part:'+p.id}); });
    if(d.id==='paratus'&&swap.slot==='Side') ['tan','black'].forEach((c,i)=>key(left+i*(lw/2+1),y+10+list.length*20,lw/2-1,20,c==='tan'?'Brown dye: tan':'Black dye: black',()=>{ gun.paint=c; },{sel:gun.paint===c,name:'paint:'+c})); }
  // what changes: the part under the mouse against the gun as it is
  const x=W-right, hot=swap.hot&&!swap.hot.built?swap.hot:null, now2=numbers(gun); let next=now2; if(hot){ const t=new Gun(d); t.enchant=gun.enchant; t.durability=gun.durability; t.fitted=new Set(gun.fitted); t.mode=gun.mode; t.gas=gun.gas; t.fitted.has(hot.id)?t.remove(hot.id):t.fit(hot.id); next=numbers(t); }
  pixelText(ctx,hot?(gun.fitted.has(hot.id)?'Take off: ':'With: ')+hot.name:'Values now',x,7,'#ffe38a'); now2.forEach((r,i)=>{ const yy=20+i*10, b=next[i]; pixelText(ctx,r[0],x,yy,'#b9c2ca'); const same=Math.abs(b[1]-r[1])<.004, good=(b[1]-r[1])*r[3]>0, u=v=>r[2]==='×'?'×'+short(v):short(v)+(r[2]?' '+r[2]:''); pixelText(ctx,u(r[1]),x+76,yy); if(!same) pixelText(ctx,(b[1]>r[1]?'up ':'down ')+u(b[1]),x+112,yy,good?'#7dff9a':'#ff8a78'); });
  const p=swap.hot||gun.parts.find(q=>q.slot===swap.slot)||d.parts.find(q=>q.slot===swap.slot); if(p){ let yy=26+now2.length*10; for(const [text,c] of [[p.text,p.open?'#ffe38a':'#cfe8d4'],[p.cost&&p.cost!=='-'&&p.cost!==p.text?'Cost: '+p.cost:'','#ffb0a0']]) if(text) for(const q of wrapText(text,right-10)){ pixelText(ctx,q,x,yy,c); yy+=10; } }
  key(W-right,H-26,right-10,20,'Done [N]',()=>toggleSwap(false),{name:'done'});
}
const boundsMemo={}; function boundsCache(d,groups){ const id=d.id+groups; return boundsMemo[id]??=(()=>{ const b=boundsOf(BAKED.guns[d.file],groups).getCenter(V()); return d.turn?V(8+(b.z-8),b.y,8-(b.x-8)):b; })(); }
function swapClick(x,y){ const z=swap.zones.find(z=>x>=z.x&&x<z.x+z.w&&y>=z.y&&y<z.y+z.h); if(z){ z.fn(); return true; } return false; }
