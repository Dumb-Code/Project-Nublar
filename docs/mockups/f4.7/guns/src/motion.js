// What the guns and the hands do: cycling after a shot, staged reloads, drawing and throwing away. A code study for the
// mockup; the artist's clips replace it in the mod. All points are on the gun, in model units, so that the same motion
// works in first and third person. Times: the reload plan of the spec (r.counts, r.ready), with the stages between them
// placed as in the TACZ timing data (cover, magazine out, magazine in, bolt) that the research notes hold.
const smooth=t=>t*t*(3-2*t), quick=t=>1-(1-t)**3, late=t=>t*t*t;
// value at time t: [[time, value or list, ease], ...]
function track(t,keys){
  if(t<=keys[0][0]) return keys[0][1]; const last=keys[keys.length-1]; if(t>=last[0]) return last[1];
  let i=1; while(keys[i][0]<t) i++; const [t0,a]=keys[i-1], [t1,b,e]=keys[i], u=(e||smooth)((t-t0)/Math.max(1e-6,t1-t0));
  return Array.isArray(a)?a.map((v,k)=>mix(v,b[k]??0,u)):mix(a,b,u);
}
const plus=(a,b)=>a.map((v,i)=>v+(b[i]||0));
const MAGHOLD={m16:[7.6,4.3,9.6],sg:[7.6,5.2,7.6],paratus:[7.5,4.9,9.4]};
// where the gun is held while the hands work: [x,y,z] of the grip from the eye in blocks, [up, left, roll] in degrees
const WORK={mag:[[.17,-.085,-.5],[17,20,-26]],pump:[[.13,-.09,-.5],[20,24,-62]],lever:[[.15,-.1,-.52],[12,16,40]],bolt:[[.17,-.125,-.5],[8,14,14]],breech:[[.17,-.12,-.52],[10,24,-12]],break:[[.09,-.11,-.52],[14,30,-6]],
  net:[[.15,-.085,-.44],[10,34,-8]],cartridge:[[.16,-.09,-.47],[10,34,-8]],belt:[[.2,-.1,-.56],[6,12,-8]],tube:[[.16,-.1,-.5],[16,24,-18]],jab:[[.3,-.2,-.45],[0,0,0]]};
const actionOf=(g,r)=>r?.gl?'tube':RIG[g.def.id].action;
// where a hand fetches the next round: out of view on the left, a little under the gun. The gun is canted, so the way there is turned back by the cant
const sideOf=(act,x=-13,y=-1.7,z=1.5)=>{ const a=-(WORK[act]||WORK.mag)[1][2]*rad; return [x*Math.cos(a)-y*Math.sin(a),x*Math.sin(a)+y*Math.cos(a),z]; };

// ---- a reload at time t. Returns the pose, the places of the moving pieces, the left hand, the thing it holds
function reloadMotion(g,r,t){
  const d=g.def, rig=RIG[d.id], act=actionOf(g,r), empty=r.wasEmpty, P=r.tube?r.start+r.n*r.each:r.counts, R=r.total, out={act,w:track(t,[[0,0],[Math.min(.26,P*.2),1],[Math.max(P+.02,R-Math.min(.34,(R-P)*.75)),1],[R,0]]),pose:[0,0,0,0,0,0],pieces:{},items:[],left:null,right:null};
  const SIDE=sideOf(act,-13,{mag:1.6,bolt:.4}[act]??-1.7), fore=d.at.fore, add=(...v)=>{ out.pose=plus(out.pose,v); }, S=(name,at,rot=[0,0,0])=>out.items.push({kind:name,at,rot});
  if(act==='mag'){
    const [o,n]=empty?[.27*P,.66*P]:[.5*P,.95*P], hold=MAGHOLD[d.id], fall=t-o; let m;
    if(t<o) m=[0,0,0,0,0,0]; else if(fall<.24) m=[-fall*5,-3-170*fall*fall,fall*3,0,0,fall*160]; else m=track(t,[[Math.max(o+.24,n-.42),[-12,-1.5,2,10,0,48]],[n-.13,[-1.4,-3.6,.5,4,0,9]],[n-.05,[0,-2.4,0,0,0,0]],[n,[0,0,0,0,0,0],late]]);
    out.pieces.mag=m; out.hide=fall>.22&&t<Math.max(o+.26,n-.4)?['mag']:[];
    const come=Math.max(o+.24,n-.42), bring=plus(hold,m), away=plus(hold,SIDE);
    out.left=track(t,[[0,fore],[Math.min(.2,o*.6),plus(hold,[-.8,.6,0])],[o,hold]]); if(t>o) out.left=fall<.2?track(t,[[o,hold],[o+.2,away]]):t<come?away:bring;
    if(t>=n){
      if(empty){ const b0=n+.06, at=d.id==='m16'?[7.6,9.5,13.2]:d.id==='sg'?[8.6,11.1,4.6]:[6.3,8.9,8.6], pull=d.id==='m16'?2.6:d.id==='sg'?4.4:3, back=.88*P, go=.98*P, z=track(t,[[back-.12,0],[back,pull,quick],[go,pull],[go+.045,0,late]]);
        out.pieces[rig.charge]=[0,0,z]; if(rig.charge!=='bolt') out.pieces.bolt=[0,0,t<go?rig.bolt:track(t,[[go,rig.bolt],[go+.04,0]])]; out.left=track(t,[[n,hold],[Math.min(back-.12,b0+.18),at],[back-.12,at]]); if(t>back-.12) out.left=t<go?plus(at,[0,0,z]):track(t,[[go,plus(at,[-.8,.6,pull+.6])],[R-.08,fore]]); add(0,0,0,track(t,[[back-.12,0],[back,5],[go,5],[go+.08,-3],[R,0]]),0,track(t,[[n,0],[back,16],[go,16],[R,0]])); }
      else out.left=track(t,[[n,hold],[n+.09,plus(hold,[0,-.9,0])],[R-.1,fore]]); }
    else if(empty&&rig.pieces.bolt&&rig.charge!=='bolt') out.pieces.bolt=[0,0,rig.bolt];
    add(0,track(t,[[o-.05,0],[o+.06,.012],[o+.2,0],[n-.04,0],[n+.04,.02,quick],[n+.2,0]]),0,track(t,[[o,0],[o+.1,-4],[o+.35,2],[n,5],[n+.2,0]]),0,track(t,[[o,0],[o+.12,-7],[n,4],[n+.15,0]]));
  }else if(r.tube){                                              // shells one by one; a shot can break in
    const i=clamp(Math.floor((t-r.start)/r.each),0,r.n-1), u=t-r.start-i*r.each, load=rig.load, kind=act==='lever'?'round':'shell', lever=act==='lever', from=lever?sideOf(act,-10,.8,4):SIDE, endAt=r.start+(r.stop?r.done:r.n)*r.each;
    if(t<r.start) out.left=track(t,[[0,fore],[r.start*.75,plus(load,from)]]);
    else if(t<endAt){ const p=track(u,[[0,plus(load,from)],[r.at*.62,plus(load,lever?[2.2,-.5,1.2]:[-1.6,-1.8,1.4])],[r.at*.8,plus(load,lever?[.6,0,.7]:[-.1,-1.1,.5])],[r.at,plus(load,[0,lever?.1:.2,-1.4]),late]]), done=u>r.at, back=track(u,[[r.at,plus(load,[0,-.4,-.6])],[r.each,plus(load,from)]]); out.left=done?back:plus(p,lever?[.5,-.3,.6]:[-.2,-.7,.5]); if(!done) S(kind,p,track(u,[[0,[30,40,0]],[r.at*.7,[0,0,0]]]));
      add(0,track(u,[[r.at-.05,0],[r.at,.012,quick],[r.at+.16,0]]),track(u,[[r.at-.05,0],[r.at,-.012],[r.at+.14,0]]),track(u,[[r.at-.06,0],[r.at,3.2,quick],[r.at+.2,0]]),0,track(u,[[r.at-.06,0],[r.at,-3],[r.at+.2,0]])); if(d.id==='uts') out.pieces.gate=[0,0,0,0,0,track(u,[[r.at*.55,0],[r.at*.8,-42],[r.at,-42],[r.at+.12,0]])]; }
    else out.left=track(t,[[endAt,plus(load,from.map(v=>v*.4))],[endAt+.2,fore]]);
    if(t>endAt){ const q=t-endAt, k=R-endAt, z=track(q,[[k*.3,0],[k*.48,rig.travel||1,quick],[k*.56,rig.travel||1],[k*.74,0,late]]); if(lever){ out.pieces.lever=[0,0,0,-track(q,[[k*.25,0],[k*.45,rig.swing,quick],[k*.55,rig.swing],[k*.78,0]])]; out.pieces.bolt=[0,0,z*2.2]; out.right='lever'; } else{ out.pieces.pump=[0,0,z]; if(q>k*.28) out.left=plus(fore,[0,0,z]); } }
  }else if(act==='bolt'){                                        // the right hand works the bolt, the left one feeds
    const big=d.id==='boar', a=.1*P, b=.26*P, shut=P+.16*(R-P), turn=P+.5*(R-P), T=rig.turnBolt, ang=track(t,[[a,0],[a+.14,T],[shut+.02,T],[turn,T],[turn+.12,0,late]]), z=track(t,[[a+.16,0],[b,rig.bolt,quick],[shut,rig.bolt],[turn-.05,0]]);
    for(const n of ['bolt','handle','knob']) if(rig.pieces[n]) out.pieces[n]=[0,0,z,0,0,ang]; out.right=['bolt',z,ang]; if(t>turn+.2||t<a*.4) out.right=null;
    const load=rig.load, kind=big?'big':'dart';
    const p=track(t,[[.36*P,plus(load,SIDE)],[.7*P,plus(load,[-2.4,1.8,1.6])],[.84*P,plus(load,[-.2,.9,1.2])],[P,plus(load,[0,-.4,-1.6]),late]]); if(t>.36*P&&t<P+.05) S(kind,p,track(t,[[.36*P,[24,40,0]],[.8*P,[0,0,0]]]));
    out.left=t<P?track(t,[[.12*P,fore],[.34*P,plus(load,SIDE)]]):track(t,[[P,plus(load,[-.5,.2,.4])],[P+.25,fore]]); if(t>=.36*P&&t<P) out.left=plus(p,[-.5,.1,.9]);
    add(0,0,0,track(t,[[a,0],[a+.12,3],[b,7],[b+.2,2],[P,3],[P+.08,-1],[turn,-4],[turn+.12,2],[R,0]]),0,track(t,[[a,0],[a+.12,big?9:6],[b+.2,2],[turn,2],[turn+.12,-6],[R,0]]));
  }else if(act==='breech'){                                      // the barrel runs forward and tips, a dart goes in, it closes
    const o=.16*P, c=P+.3*(R-P), two=r.two, load=rig.load, z=track(t,[[o,0],[o+.16,-1.9,quick],[c,-1.9],[c+.13,0,late]]), tip=track(t,[[o+.12,0],[o+.34,-11],[c-.12,-11],[c,0]]); out.pieces.barrel=[0,0,z,tip]; out.pieces.bolt=[0,0,track(t,[[.04*P,0],[.11*P,1.6],[c+.2,1.6],[c+.3,0]])];
    const one=(from,to,off)=>{ const p=track(t,[[from,plus(load,SIDE)],[mix(from,to,.62),plus(load,[-2,1.6,1.8])],[mix(from,to,.8),plus(load,[0,off,1.6])],[to,plus(load,[0,off,-2.2]),late]]); if(t>from&&t<to+.02) S('dart',p,track(t,[[from,[18,36,0]],[mix(from,to,.75),[0,0,0]]])); return plus(p,[-.5,-.2,1.2]); };
    const h=two?(t<.62*P?one(.3*P,.62*P,.4):one(.66*P,P,-.6)):one(.4*P,P,0); out.left=t<.3*P?track(t,[[0,fore],[.05*P,[6.6,9,14]],[.12*P,[6.6,9,15.6]],[o+.05,plus(fore,[0,0,0])],[o+.2,plus(fore,[-1,-.6,-1.9])],[.3*P,plus(load,SIDE)]]):t<P?(!two&&t<.4*P?plus(load,SIDE):h):track(t,[[P,plus(load,[-.5,-.2,-1])],[c-.05,plus(fore,[0,0,-1.9])],[c+.13,fore],[c+.2,[6.6,9,15.6]],[c+.32,[6.6,9,14]],[R,fore]]);
    add(0,0,0,track(t,[[o,0],[o+.2,-6],[P-.1,-4],[P,0],[c+.12,5,quick],[R,0]]),track(t,[[o,0],[o+.3,6],[c,4],[R,0]]),0);
  }else if(act==='break'){                                       // one flick opens it, the shell goes in, a flick shuts it
    const o=.1*P, n=P, c=P+.4*(R-P), h=track(t,[[o,0],[o+.13,rig.hinge*1.15,quick],[o+.26,rig.hinge],[c-.02,rig.hinge],[c+.09,0,late]]), load=plus(rig.load,[0,1.6,1.2]); out.pieces.barrel=[0,0,0,-h]; out.pieces.hammer=[0,0,0,track(t,[[c+.12,0],[c+.24,38],[R,38]])];
    if(r.spent&&t>o+.1&&t<o+.6){ const q=t-o-.1; S('flare',plus(rig.load,[q*9,q*24-70*q*q,2+q*7]),[q*500,0,0]); }
    const p=track(t,[[.42*P,plus(load,SIDE)],[.74*P,plus(load,[-1.5,1.4,2.4])],[.86*P,plus(load,[0,1.1,1.6])],[n,plus(load,[0,-.6,-1.8]),late]]); if(t>.42*P&&t<n+.05) S('flare',p,track(t,[[.42*P,[10,40,0]],[.8*P,[-rig.hinge,0,0]]]));
    out.left=t<.42*P?plus(load,SIDE):t<n?plus(p,[-.6,.2,1.2]):track(t,[[n,plus(load,[-.6,-.2,-.4])],[c-.05,plus(load,[-2,-2,-4])],[c+.1,plus(load,SIDE)]]);
    add(0,track(t,[[o,0],[o+.1,.03],[o+.3,0],[c,-.01],[c+.08,.035,quick],[c+.3,0]]),0,track(t,[[o-.04,0],[o+.1,-22,quick],[o+.35,-6],[c-.05,-10],[c+.08,16,quick],[c+.35,0]]),0,track(t,[[o,0],[o+.3,8],[c+.1,-6],[R,0]]));
  }else if(act==='net'){                                         // the packed net with its weights is pushed on in front, then the rods fold shut over it
    const load=rig.load, c=P-.02, p=track(t,[[.3*P,plus(load,[-14,-4,-1])],[.62*P,plus(load,[-2,.6,-6])],[.76*P,plus(load,[0,0,-5])],[.92*P,plus(load,[0,0,0]),late]]); if(t>.3*P&&t<c) S('net',p,track(t,[[.3*P,[0,60,0]],[.66*P,[0,0,0]]])); out.netOpen=track(t,[[.9*P,1],[P+.1,0,quick]]); out.netShown=t>=c;
    out.left=t<.3*P?track(t,[[0,fore],[.24*P,plus(load,[-14,-4,-1])]]):t<P?plus(p,[-1.4,-.5,.6]):track(t,[[P,plus(load,[-1.4,1.6,2])],[P+.16,plus(load,[-.6,2.2,1])],[P+.36*(R-P),plus(load,[-1.2,-2,2])],[R-.15,fore]]);
    add(0,0,track(t,[[.76*P,0],[.92*P,.03],[P,0]]),track(t,[[.2*P,0],[.5*P,5],[.9*P,6],[P,2],[P+.1,-3],[R,0]]),0,track(t,[[P,0],[P+.12,-7],[R,0]]));
  }else if(act==='cartridge'){                                   // the empty block is pulled off, a fresh stack goes on
    const load=rig.load, o=.24*P, p=track(t,[[.46*P,plus(load,[-13,0,-1])],[.78*P,plus(load,[-1,0,-4])],[.9*P,plus(load,[0,0,-3])],[P,load,late]]); out.pieces.mag=[0,0,0]; out.hide=t<P?['mag']:[]; if(!empty&&t<o) out.hide=[];
    if(t>=o&&t<o+.3){ const q=t-o; S('cartridge',plus(load,[-q*16,-q*4-60*q*q,-1.5-q*4]),[q*200,q*120,0]); } if(t>.46*P&&t<P) S('cartridge',p);
    out.left=t<.46*P?track(t,[[0,fore],[.18*P,plus(load,[-1.2,-.4,.2])],[o,plus(load,[-1.2,-.4,-1.6])],[.44*P,plus(load,[-13,0,-1])]]):t<P?plus(p,[-1.2,-.3,.3]):track(t,[[P,plus(load,[-1.2,-.3,.3])],[P+.1,plus(load,[-1.4,-.3,-.8])],[R-.1,fore]]);
    add(0,0,track(t,[[P-.05,0],[P,.028,quick],[P+.2,0]]),track(t,[[o-.1,0],[o,6],[o+.2,0],[P,-3],[P+.2,0]]),track(t,[[o-.1,0],[o+.02,-9],[o+.25,0]]),0);
  }else if(act==='belt'){                                        // cover, belt, cover: 0.40, 1.10, 3.53 and 4.50 s of the TACZ M249, stretched to our time
    const k=P/4.7, load=rig.load, open=.4*k, off=1.1*k, inn=3.53*k, shut=4.5*k, lid=track(t,[[open,0],[open+.2,68,quick],[shut-.12,68],[shut,0,late]]); out.pieces.lid=[0,0,0,-lid]; out.belt=t<off?'old':t>inn?'new':null;
    if(t>=off&&t<off+.4){ const q=t-off; S('belt',plus(load,[-q*22,1-70*q*q,q*3]),[0,0,q*90]); }
    const p=track(t,[[2.17*k,plus(load,[-15,0,2])],[2.9*k,plus(load,[-2.5,2.6,.6])],[3.3*k,plus(load,[-.4,1.4,0])],[inn,load,late]]); if(t>2.17*k&&t<inn) S('belt',p,[0,0,track(t,[[2.17*k,30],[3.2*k,0]])]);
    const lidAt=[7.2,14.4,13]; out.left=t<2.17*k?track(t,[[0,fore],[open-.05,lidAt],[open+.2,plus(lidAt,[-.4,3,3])],[off-.1,plus(load,[-1,1,0])],[off,plus(load,[-1.4,1.4,0])],[off+.3,plus(load,[-15,0,2])]]):t<inn?plus(p,[-1.2,-.4,.6]):track(t,[[inn,plus(load,[-1.2,-.4,.6])],[shut-.3,plus(lidAt,[-.4,3,3])],[shut,lidAt],[shut+.14,plus(lidAt,[-.4,1.4,0])],[shut+.24,lidAt],[R-.2,fore]]);
    add(0,track(t,[[shut-.03,0],[shut+.03,-.022,quick],[shut+.25,0]]),0,track(t,[[open,0],[open+.2,4],[off,2],[off+.12,-3],[inn-.3,3],[inn,0],[shut,-5],[shut+.2,1],[R,0]]),0,track(t,[[off,0],[off+.15,7],[off+.6,0],[inn,-4],[R,0]]));
  }else if(act==='tube'){                                        // the 40 mm launcher: barrel forward, grenade in, barrel back
    const load=[8,6.2,4.6], o=.18*P, c=P+.42*(R-P), z=track(t,[[o,0],[o+.17,-4.6,quick],[c,-4.6],[c+.12,0,late]]); out.pieces.tube=[0,0,z];
    if(t>o+.12&&t<o+.5){ const q=t-o-.12; S('grenade',plus(load,[-q*4,-1-60*q*q,1+q*6]),[q*300,0,0]); } const p=track(t,[[.42*P,plus(load,SIDE)],[.76*P,plus(load,[-1.8,-1.2,1.8])],[.88*P,plus(load,[0,0,1.6])],[P,plus(load,[0,0,-2.4]),late]]); if(t>.42*P&&t<P+.02) S('grenade',p,track(t,[[.42*P,[0,50,0]],[.78*P,[0,0,0]]]));
    out.left=t<.42*P?track(t,[[0,fore],[o-.04,[7.2,5.6,1]],[o+.17,[7.2,5.6,-3.6]],[.4*P,plus(load,SIDE)]]):t<P?plus(p,[-.8,-.5,.6]):track(t,[[P,plus(load,[-.8,-.5,-1])],[c-.04,[7.2,5.6,-3.6]],[c+.12,[7.2,5.6,1]],[R,fore]]);
    add(0,0,0,track(t,[[o,0],[o+.16,-5],[P,3],[P+.1,0],[c+.12,5,quick],[R,0]]),0,0);
  }
  return out;
}
// ---- sounds of a reload at their own moments, and the small knocks that go with them
function reloadSounds(g,r){
  const act=actionOf(g,r), empty=r.wasEmpty, P=r.tube?0:r.counts, R=r.total, s=[], on=(t,id,fn,vol=.9)=>s.push([t,()=>{ hear(id,{vol}); fn?.(); }]); on(.02,'cloth');
  if(act==='mag'){ const [o,n]=empty?[.27*P,.66*P]:[.5*P,.95*P]; on(o,'magOut',()=>knock(-.012,0,-2)); on(n,'magIn',()=>knock(.03,0,2)); if(empty){ on(.88*P-.1,'boltBack',()=>knock(0,.012)); on(.98*P,'boltFwd',()=>knock(.006,-.02,3)); } else on(n+.1,'slap',null,.45); }
  else if(r.tube) on(.12,'latch'); else if(act==='bolt'){ const b=.26*P, e=P+.5*(R-P), big=g.def.id==='boar'; on(.1*P,'latch',()=>knock(0,0,2)); on(b-.12,'boltBack',()=>knock(0,.03),big?1.1:.7); if(big&&r.spent) s.push([b,()=>casing(gunPoint('eject'),rightOf(),'heavy',.8)]); on(P,big?'shellIn':'roundIn'); on(e-.16,'boltFwd',()=>knock(0,-.03),big?1.2:.8); on(e+.1,'clack',()=>knock(-.012,0,-3)); if(!big) on(R-.1,'gasIn',null,.5); }
  else if(act==='breech'){ const o=.16*P, c=P+.3*(R-P); on(.05*P,'hiss',null,.5); on(o,'hingeOpen',()=>knock(0,.01)); if(r.two) on(.62*P,'roundIn'); on(P,'roundIn'); on(c+.1,'hingeShut',()=>knock(.012,.012)); on(c+.24,'gasIn',null,.6); }
  else if(act==='break'){ const o=.1*P, c=P+.4*(R-P); on(o,'hingeOpen',()=>knock(.01,0,2)); if(r.spent) on(o+.5,'shellDrop',null,.5); on(P,'shellIn'); on(c+.07,'hingeShut',()=>knock(.02,.01,-3)); on(c+.2,'latch'); }
  else if(act==='net'){ on(.1*P,'latch'); on(.92*P,'magIn',()=>knock(0,.03)); on(P+.08,'clack',()=>knock(-.01,0,-3),1.1); on(P+.45*(R-P),'gasIn'); }
  else if(act==='cartridge'){ on(.22*P,'magOut',()=>knock(0,-.015)); on(P,'magIn',()=>knock(0,.03)); on(P+.3,'gasIn',null,.4); on(R-.12,'ready',null,.6); }
  else if(act==='belt'){ const k=P/4.7; on(.4*k,'lidOpen',()=>knock(.01)); on(1.1*k,'belt',()=>knock(0,0,4),.7); on(1.1*k+.4,'shellDrop',null,.4); on(3.53*k-.3,'belt'); on(3.53*k,'latch'); on(4.5*k,'lidShut',()=>knock(-.03,0,2),1.2); on(4.5*k+.24,'slap',()=>knock(-.015)); }
  else if(act==='tube'){ const c=P+.42*(R-P); on(.18*P,'pumpBack',()=>knock(0,-.015)); on(P,'shellIn'); on(c+.1,'pumpFwd',()=>knock(0,.03)); }
  return s;
}
function tubeSound(g,r,last){ hear(g.def.id==='marlin'?'roundIn':'shellIn',{vol:.95}); knock(.012,-.01,-2); if(!last) return; const lever=RIG[g.def.id].action==='lever', k=r.end, w=r.each-r.at; cue(w+k*.3,()=>{ hear(lever?'leverOut':'pumpBack'); knock(0,.02); },'reload'); cue(w+k*.64,()=>{ hear(lever?'leverIn':'pumpFwd'); knock(.012,-.02); },'reload'); }

// ---- after a shot: what cycles by itself or by hand. age: seconds since the shot
const CYCLE={spas:{out:[.17,.3],in:[.36,.5]},uts:{out:[.23,.39],in:[.46,.64]},marlin:{out:[.14,.27],in:[.34,.48]}};
function cycleMotion(g,age){
  const d=g.def, rig=RIG[d.id], out={pose:[0,0,0,0,0,0],pieces:{},left:null,right:null}, c=CYCLE[d.id], semi=g.now.id==='semi', pull=track(age,[[0,1],[.07,1],[.16,0]]);
  out.pieces.trigger=d.id==='m134'||d.id==='rod'?[0,-pull*.12,0]:d.id==='taser'||d.id==='uts'?[0,0,pull*.3]:[0,0,0,-16*pull]; if(g.now.gl) return out;
  if(c&&!semi&&age<c.in[1]+.25){
    const z=track(age,[[c.out[0],0],[c.out[1],1,quick],[c.in[0],1],[c.in[1],0,late]]);
    if(rig.action==='pump'){ const heavy=d.id==='uts'?1.25:1; out.pieces.pump=[0,0,z*rig.travel]; out.left=[0,0,z*rig.travel]; out.pose=[-.012*z,-.012*z*heavy,.02*z,track(age,[[c.out[0]-.03,0],[c.out[1],7*heavy],[c.in[0],6*heavy],[c.in[1],-2.5],[c.in[1]+.2,0]]),4*z,track(age,[[c.out[0],0],[c.out[1],-9],[c.in[0],-8],[c.in[1],3],[c.in[1]+.2,0]])]; }
    else{ out.pieces.lever=[0,0,0,-rig.swing*z]; out.pieces.bolt=[0,0,2.7*z]; out.pieces.hammer=[0,0,0,z>0||age>c.out[1]?26:track(age,[[0,0],[.02,-30]])]; out.right='lever'; out.pose=[-.03*z,.012*z,-.01*z,track(age,[[c.out[0]-.03,0],[c.out[1],13],[c.in[0],12],[c.in[1],-5,quick],[c.in[1]+.2,0]]),6*z,track(age,[[c.out[0],0],[c.out[1],15],[c.in[0],13],[c.in[1],-4],[c.in[1]+.2,0]])]; }
  }else if(rig.bolt&&['m16','sg','paratus'].includes(d.id)||semi){ const z=track(age,[[0,0],[.026,1,quick],[.036,1],[.082,0]]); out.pieces.bolt=[0,0,z*rig.bolt]; if(rig.charge==='handle') out.pieces.handle=[0,0,z*.55]; if(g.loaded<1&&d.id!=='spas'&&age>.026) out.pieces.bolt=[0,0,rig.bolt]; }
  if(rig.action==='break') out.pieces.hammer=[0,0,0,g.rounds?38:track(age,[[0,38],[.03,0,late]])];
  if(rig.action==='cartridge'){ const gap=d.gap*TICK; out.pieces.mag=[0,0,track(age,[[gap-.24,2.6],[gap-.04,0,quick]])]; out.hide=age<gap-.24||g.rounds<1?['mag']:[]; }
  if(rig.action==='jab'){ out.pieces.prongs=[0,0,track(age,[[.05,0],[.09,1.2],[.3,1.2],[.5,0]])]; const reach=track(age,[[0,0],[.045,-.25],[.13,1,quick],[.34,.86],[.62,0]]); out.pose=[-.13*reach,.07*reach,-.5*reach,-5*reach,7*reach,-14*reach]; }
  if(rig.action==='net'){ out.netOpen=g.rounds?0:1-Math.exp(-age*16)*Math.cos(age*40); out.netShown=g.rounds>0||age<.09; }
  return out;
}
// ---- drawing: q from 0 (just picked) to 1 (ready). The gun comes from its own place
function drawMotion(g,q){
  const d=g.def, out={pose:[0,0,0,0,0,0],pieces:{}}, k=1-quick(clamp(q*1.12)), kg=FEEL[d.id].kg, once=(a,b)=>Math.sin(Math.PI*clamp((q-a)/b));
  if(d.id==='at4') out.pose=[.32*k,.05*k,.16*k,44*k,-24*k,-58*k]; else if(d.pistol) out.pose=[.06*k,-.34*k,.05*k,-64*k,0,12*k]; else if(d.id==='m134') out.pose=[.05*k,-.4*k,.06*k,-26*k,10*k,10*k]; else if(d.id==='rod') out.pose=[.12*k,-.36*k,0,52*k,0,-20*k]; else out.pose=[.05*k,-(.26+Math.min(.12,kg*.01))*k,.06*k,-(32+kg*1.4)*k,(20+kg)*k,14*k];
  if(d.id==='spas') out.pieces.stock=[0,0,0,-172*(1-track(q,[[.28,0],[.74,1.05,quick],[.85,1]]))]; if(d.id==='at4'){ const up=f=>[0,0,0,-88*(1-track(q,[[f,0],[f+.12,1.06,quick],[f+.18,1]]))]; out.pieces.front=up(.6); out.pieces.rear=up(.72); }
  if(d.id==='marlin') out.pieces.lever=[0,0,0,-34*once(.35,.5)]; if(d.id==='paratus') out.pieces.bolt=[0,0,1.4*once(.55,.35)]; if(d.id==='uts') out.pieces.pump=[0,0,.9*once(.5,.4)]; if(d.id==='sg') out.pieces.bolt=[0,0,2.4*once(.5,.38)]; return out;
}
const DRAWSOUND={spas:[[.7,'clack']],at4:[[.2,'cloth'],[.62,'shoulder'],[.78,'clack']],marlin:[[.45,'latch']],paratus:[[.62,'latch']],sg:[[.6,'latch']],boar:[[.12,'cloth'],[.8,'shoulder']],m134:[[.1,'cloth'],[.72,'shoulder']],uts:[[.6,'latch']],taser:[[.6,'ready']],rod:[[.7,'crackle']]};
const THROW=.7;                                                  // seconds until the empty tube has left the hands

// ---- all of it together, once a frame
function motionNow(g,t,alpha){
  const d=g.def, rig=RIG[d.id], M=cycleMotion(g,t-(me.shotAt??-99)); M.w=0; M.items=[]; M.act=rig.action; M.hide??=[]; M.throw=0;
  const r=me.reload; if(r&&r.gun===g){ const m=reloadMotion(g,r,r.t+left*r.rate); Object.assign(M.pieces,m.pieces); M.pose=plus(M.pose,m.pose); M.w=m.w; M.act=m.act; M.items=m.items; M.left=m.left; M.right=m.right; M.hide=m.hide||M.hide; M.belt=m.belt; M.busy=true; if(m.netOpen!==undefined){ M.netOpen=m.netOpen; M.netShown=m.netShown; } }
  else if(M.left) M.left=plus(d.at.fore,M.left);
  const dl=Math.max(0,mix(me.drawWas??me.draw,me.draw,alpha));
  if(dl>0){ if(d.once&&dl>g.drawTime) M.throw=clamp(1-(dl-g.drawTime)/THROW); else{ const m=drawMotion(g,1-dl/Math.max(.05,g.drawTime)); Object.assign(M.pieces,m.pieces); M.pose=plus(M.pose,m.pose); M.drawing=true; } }
  else if(d.once&&g.rounds<1) M.throw=1;
  if(d.id==='paratus'){ vm.legs=mix(vm.legs??0,clamp((me.bipod||0)/.4),.2); M.pieces.legs=[0,0,0,-86*(1-vm.legs)]; }
  if(d.id==='boar') M.pieces.legs=[0,0,0,-86];
  if(d.id==='uts') M.pieces.selector=[0,0,0,0,vm.sel=mix(vm.sel??0,g.mode?24:-24,.25),0];
  if(g.jammed){ const j=t-(me.jerk||0), z0=rig.bolt||2; M.pose=plus(M.pose,[0,-.014*Math.sin(clamp(j/.2)*Math.PI),.02*Math.sin(clamp(j/.12)*Math.PI),0,0,-10*clamp(j/.12)]); if(rig.pieces.bolt) M.pieces.bolt=[0,0,z0*.5];
    const c=me.clearing; if(c){ const u=(c.t+left)/c.len, z=track(u,[[.3,.5],[.45,1.1],[.55,1.1],[.66,0],[1,0]]), at=rig.eject?plus(rig.eject,[-1.6,.6,1]):d.at.fore; M.w=track(u,[[0,0],[.2,.7],[.8,.7],[1,0]]); if(rig.pieces.bolt) M.pieces.bolt=[0,0,z*z0]; if(rig.pieces.pump) M.pieces.pump=[0,0,z*rig.travel]; if(rig.pieces.lever) M.pieces.lever=[0,0,0,-z*rig.swing]; M.left=track(u,[[0,d.at.fore],[.25,at],[.7,at],[.9,d.at.fore]]); } }
  if(d.id==='net'){ const o=(M.netOpen??0)*27; M.pieces.armA=[0,0,0,o,o,0]; M.pieces.armC=[0,0,0,o,-o,0]; M.pieces.armB=[0,0,0,-o,o,0]; M.pieces.armD=[0,0,0,-o,-o,0]; if(!M.netShown) M.hide=['pack','packB','packD','armA','armB','armC','armD']; }
  return M;
}
function applyMotion(root,g,M){
  if(!root.pieces) return; const turned=!!g.def.turn; for(const name of Object.keys(root.pieces)) movePiece(root,name,M.pieces[name],turned);
  for(const [name,p] of Object.entries(root.pieces)) p.nodes.forEach(n=>{ n.userData.off=M.hide.includes(name); n.visible=!n.userData.off&&n.userData.fitted!==false; });
  const items=[...M.items]; if(g.def.id==='m134'&&g.rounds>0&&M.belt!==null) items.push({kind:'belt',at:plus(RIG.m134.load,[-.3-((g.spin>=1&&me.trigger)?(clock()*20%1)*.5:0),0,0]),rot:[0,0,0]});
  for(const m of Object.values(root.held)) m.visible=false; const used={};
  for(const it of items){ const i=used[it.kind]=(used[it.kind]||0)+1, key=it.kind+i; let m=root.held[key]; if(!m){ m=root.held[key]=itemMesh(it.kind); root.add(m); } m.visible=true; m.position.copy(pt(it.at,1)); m.rotation.set(...it.rot.map(v=>v*rad)); }
}
