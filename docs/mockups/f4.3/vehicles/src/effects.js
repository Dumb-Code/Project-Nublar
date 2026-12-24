const effects=[],pool=[],marks=[];
let shake=0,paths=new WeakMap(),rubber=new WeakMap(),dustCount=0;
function clearFX(){
  if(jet)showFire(Infinity);
  while(effects.length)recycle(effects.pop());
  marks.length=0;paths=new WeakMap();rubber=new WeakMap();
  shake=0;
}
function recycle(p){if(p.kind==='dust_0')dustCount--;world.remove(p.obj);pool.push(p.obj)}
const random=(a,b)=>mix(a,b,Math.random());
function at(c,x,y,z){
  return V(x,y,z).multiplyScalar(c.scale).applyAxisAngle(V(0,1,0),c.root.rotation.y).add(c.root.position);
}
function particle(c,point,kind,color,size,life,dx,dy,dz,opacity=1,stretch=1){
  if(kind==='dust_0'){
    if(dustCount>=300)recycle(effects.splice(effects.findIndex(p=>p.kind==='dust_0'),1)[0]);
    dustCount++;
  }
  const obj=pool.pop()||new T.Sprite(new T.SpriteMaterial({transparent:true,depthWrite:false}));
  obj.renderOrder=0;obj.position.copy(point);obj.material.map=tex[kind];
  obj.material.color.set(color);obj.material.opacity=opacity;obj.material.rotation=0;
  obj.scale.set(size*stretch,size,1);
  world.add(obj);
  effects.push({obj,kind,age:0,life,size,opacity,stretch,v:V(dx,dy,dz).applyAxisAngle(V(0,1,0),c.root.rotation.y)});
}
function drawFX(dt){
  showFire(dt);
  shake=Math.max(0,shake-dt);
  for(let i=effects.length-1;i>=0;i--){
    const p=effects[i],o=p.obj,m=o.material;
    const t=(p.age+=dt)/p.life;
    if(t>=1){recycle(p);effects.splice(i,1);continue}
    o.position.addScaledVector(p.v,dt);
    let size=p.size;
    if(p.kind==='dust_0'){
      size*=p.grow?.6+t*p.grow:p.tyre?.85+t*.86:.55+t*1.3;
      if(p.tyre){
        m.rotation=p.rotation;
        m.color.copy(p.tint).multiplyScalar(scene===1&&night?.135:1);
      }
      m.map=tex['dust_'+Math.floor(t*4)];
    }else if(p.kind==='spark_0')p.v.y-=dt*5;
    else if(p.stretch>1){
      const a=o.position.clone().project(camera),b=o.position.clone().addScaledVector(p.v,.04).project(camera);
      m.rotation=Math.atan2(b.y-a.y,(b.x-a.x)*camera.aspect);
    }
    o.scale.set(size*p.stretch,size,1);m.opacity=p.opacity*(1-t*t);
  }
  drawTracks(dt);
}
// A single dynamic mesh holds the last ten seconds of tread segments.
const strips=new T.BufferGeometry(),capacity=4096;
const coords=new T.BufferAttribute(new Float32Array(capacity*12),3);
const shades=new T.BufferAttribute(new Float32Array(capacity*16),4);
const prints=new T.BufferAttribute(new Float32Array(capacity*8),2);
strips.setAttribute('position',coords);strips.setAttribute('color',shades);strips.setAttribute('uv',prints);
strips.setIndex(Array.from({length:capacity},(_,i)=>[0,1,2,2,1,3].map(n=>4*i+n)).flat());
const tread=new T.Mesh(strips,basic({transparent:true,vertexColors:true,depthWrite:false,side:T.DoubleSide}));
tread.frustumCulled=false;tread.material.forceSinglePass=true;world.add(tread);
function drawTracks(dt){
  for(const m of marks)m.age+=dt;
  while(marks.length&&(marks[0].age>10||marks.length>capacity))marks.shift();
  tread.visible=!!marks.length;
  if(!tread.visible)return;
  const map=tex[car.truck?'tyre_mark_truck':'tyre_mark_jeep'];
  if(tread.material.map!==map){map.wrapS=map.wrapT=T.RepeatWrapping;map.needsUpdate=true;tread.material.map=map;tread.material.needsUpdate=true}
  let n=0;
  for(const m of marks){
    for(const p of [m.a,m.b])for(const sign of [-1,1]){
      prints.setXY(n,(sign+1)/2,p===m.a?m.from:m.to);
      coords.setXYZ(n,p.x+sign*m.x,p.y+.013,p.z+sign*m.z);
      shades.setXYZW(n++,1,1,1,.8*(1-m.age/10));
    }
  }
  strips.setDrawRange(0,n*1.5);coords.needsUpdate=shades.needsUpdate=prints.needsUpdate=true;
}
function spark(c,pos,color){
  particle(c,pos,'spark_0',color,random(.18,.33),random(.22,.48),random(-1.7,1.7),random(1,2.2),random(1,4));
}
// Hard braking presses rubber onto the ground under every wheel. The locked
// handbrake marks the rear wheels only. A drift draws its own marks.
// One print is as wide as the tyre. Its tread repeats at the size it has on the tyre.
const printed=new WeakMap();
function mark(c,w,a,b,d){
  const px=c.scale/16,half=(c.truck?4.5:2.67)*px/d,length=(c.truck?9:10.5)*px;
  const from=printed.get(w)||0,to=from+d/length;printed.set(w,to%1);
  marks.push({a,b,x:(b.z-a.z)*half,z:(a.x-b.x)*half,from,to,age:0});
}
function brakeMarks(c,all,rear){
  for(const w of c.wheels){
    if(!(all||rear&&w.rest.z>0)||!pick[2][2]){rubber.delete(w);continue}
    const end=w.getWorldPosition(V());end.y=height(end.x,end.z);
    const start=rubber.get(w)||end,d=start.distanceTo(end);
    if(d>.001&&d<5)mark(c,w,start,end,d);
    rubber.set(w,end);
  }
}
function smoke(c,tick,turn,ground,burn=false,loose=false){
  const [type,cue,tracks]=pick[2],level=tick>=40?2:tick>=20?1:0;
  const col=loose?tints[ground]:type===0||type===2&&!ground?0xffffff:tints[ground];
  for(const w of c.wheels){
    if(w.rest.z<=0)continue;
    const end=w.getWorldPosition(V());end.y=scene===1?height(end.x,end.z):0;
    const trail=paths.get(w)||{last:end,next:0};
    const start=trail.last,d=start.distanceTo(end);
    if(d>5){paths.delete(w);continue}
    if(tracks&&!loose&&d>.001)mark(c,w,start,end,d);
    // Keep fractional distance across ticks. A stationary burnout uses the
    // tyre's rotation instead of axle displacement.
    const span=burn?1:d;
    while(trail.next<=span){
      const p=start.clone().lerp(end,span?trail.next/span:1);
      p.y+=random(.1,.23);p.x+=random(-.34,.34);p.z+=random(-.34,.34);
      const size=random(.5,1)**2*random(1.1,2)*(loose?.74:1+level*.16);
      particle(c,p,'dust_0',col,size,random(.99,1.49),
        turn*random(.3,1.7)+random(-1.5,1.5),random(.08,.85),random(.33,1.55),
        random(.34,.70)*(loose?.65:1+level*.1));
      const fx=effects.at(-1);fx.tyre=true;fx.rotation=random(-1,1);fx.tint=fx.obj.material.color.clone();
      trail.next+=random(.31,.39);
    }
    trail.next-=span;trail.last=end;paths.set(w,trail);
    if(!level||w.rest.z<(c.truck?4:0))continue;
    const p=end.clone();p.y+=.12;
    const tint=level===1?0x66faff:0xffaa29;
    if(cue===1)for(let n=0;n<2;n++)spark(c,p,tint);
    if(cue===2&&(tick===20||tick===40))particle(c,p,'flash',tint,1.35,.29,0,.4,0);
  }
}
// A running engine smokes. It puffs slowly at idle, thickly and darker under
// throttle or at the start, and thinly while cruising. The truck burns diesel.
function exhaust(c,s,gas,from){
  const idle=Math.abs(s.speed)<1&&!gas,start=s.tick<9,work=gas&&!s.air&&Math.abs(s.speed)<val[+c.truck]*.9||s.burn||start;
  const every=work?1:idle?(c.truck?2:3):4;
  if(s.tick%every)return;
  const pipe=c.truck?V(-19.5/16,60.5/16,-28/16):V(-.54,.38,c.j?2.02:1.84);
  const end=c.body.localToWorld(pipe),far=from?from.distanceTo(end):0,n=work?Math.min(3,1+Math.floor(far/.7)):1;
  const color=c.truck?(work?0x2e2c2a:0x5c5a57):(work?0xd2d2d0:0xf0f0ee);
  for(let i=0;i<n;i++){
    const p=from&&far<4?end.clone().lerp(from,i/n):end.clone();
    const size=(c.truck?random(.44,.7):random(.32,.5))*(work?1.3:1);
    particle(c,p,'dust_0',color,size,random(.8,1.3)*(work?1.15:1),random(-.18,.18),
      c.truck?random(1.1,1.9)+(work?.8:0):random(.25,.65),c.truck?random(.1,.5):random(.7,1.5)+(work?.8:0),
      idle?.72:work?.8:.4);
    const fx=effects.at(-1);fx.tyre=true;fx.rotation=random(-1,1);fx.tint=fx.obj.material.color.clone();fx.grow=2;
  }
}
// Tyres throw up a little of a soft ground, more with speed.
function kickUp(c,ground,speed){
  if(ground!==3||speed<8)return;
  for(const w of c.wheels)if(w.rest.z>0&&Math.random()<speed/45){
    const p=w.getWorldPosition(V());p.y=height(p.x,p.z)+.1;p.x+=random(-.2,.2);
    particle(c,p,'dust_0',tints[ground],random(.22,.44),random(.35,.6),random(-.9,.9),random(.7,1.7),random(.5,2),.8);
    const fx=effects.at(-1);fx.tyre=true;fx.rotation=random(-1,1);fx.tint=fx.obj.material.color.clone();
  }
}
// Crossed, cutout 16-pixel strips share the outlet's local +Z axis.
let jet=null;
const flames=[];
function fireFrame(blue,phase){
  const tile=document.createElement('canvas');tile.width=tile.height=16;
  const ctx=tile.getContext('2d'),ink=blue?['#396dfa','#59defe','#efffff']:['#ef5119','#ffad20','#fff7b6'];
  for(let x=0;x<16;x++){
    const y=8+Math.round(Math.sin(x*.68+phase*2)*x/12);
    const width=Math.round((blue?2:3.8)*(1-x/16)+Math.sin(x*2+phase)*.72);
    for(let dy=-width;dy<=width;dy++){
      const edge=Math.abs(dy);
      ctx.fillStyle=ink[edge===width?0:edge<=1&&x<11-phase?2:1];
      ctx.fillRect(x,y+dy,1,1);
    }
    if(x>7&&x<14&&(x+phase)%3===0){ctx.fillStyle=ink[0];ctx.fillRect(x,y+width+2,1,1)}
  }
  return texture(tile);
}
function burst(c,duration=1){
  if(jet)showFire(Infinity);
  const root=group(),mode=pick[3][0];
  c.body.add(root);
  root.position.copy(c.truck?V(-19.5/16,59.21/16,-28/16):V(-.54,.38,c.j?2.08:1.9));
  if(c.truck)root.rotation.x=-Math.PI/2;
  if(!flames.length)for(let n=0;n<8;n++)flames.push(fireFrame(n>=4,n%4));
  const mat=basic({map:flames[0],alphaTest:.5,side:T.DoubleSide});
  for(let n=0;n<2;n++){
    const g=new T.PlaneGeometry(1,1).translate(.5,0,0).rotateY(-Math.PI/2).rotateZ(n*Math.PI/2);
    root.add(new T.Mesh(g,mat));
  }
  jet={c,root,mode,mat,age:0,duration:mode===1?duration:.35,last:-1};
  showFire(0);
}
function showFire(delta){
  if(!jet)return;
  const {root,c,mode,mat,duration}=jet,t=jet.age+=delta;
  if(t>=duration){root.removeFromParent();root.children.forEach(o=>o.geometry.dispose());mat.dispose();jet=null;return}
  const times=[0,.082,.19,.265],i=times.findLastIndex(a=>t>=a),u=(t-times[i])/[.058,.078,.046,.073][i];
  const blue=mode===1;
  root.visible=blue||!mode&&u<1;
  const phase=blue?Math.floor(t*35)%4:clamp(Math.floor(4*u),0,3);
  mat.map=flames[phase+(blue?4:0)];
  const len=blue?(2.22+.22*Math.sin(t*121))*(1-t/duration)**.54:[.94,1.31,.78,1.08][i]*(1-.55*u);
  root.scale.set(.87,.87,len);
  if(jet.last===i)return;jet.last=i;
  if(!mode)particle(c,root.localToWorld(V(0,0,1)),'dust_0',0x383434,.26,.29,0,.45,1,.64);
  if(mode===2)for(const w of c.wheels)if(w.rest.z>0){
    const p=w.getWorldPosition(V());p.y-=w.radius-.1;
    for(let j=0;j<6;j++)particle(c,p,'dust_0',j%2?0xaaaaaa:0x947251,random(.28,.65),.64,random(-2,2),random(.6,2),random(1,5),.88);
  }
}
function wind(c,mode){
  if(mode===2)return;
  for(let i=0;i<(mode===0?2:5);i++){
    const a=random(0,Math.PI),r=c.truck?2.2:1.35;
    const p=at(c,(i%2?-1:1)*r*(mode?Math.cos(a):1),mode?.15+1.72*r*Math.sin(a):random(.38,1.5),random(-2,1));
    particle(c,p,'generic_0',0xf6fcff,random(.021,.045),random(.14,.32),0,0,random(4,10),.86,mode?46:26);
  }
}
function land(c,bad,ground,y){
  if(pick[4][0]===1)shake=.24;
  if(pick[4][0]!==2)for(const w of c.wheels){
    const p=w.getWorldPosition(V());p.y=height(p.x,p.z)+.08;
    for(let i=0;i<12;i++){
      const a=i*tau/12;
      particle(c,p,'dust_0',tints[ground],random(.38,.76),random(.52,1.05),Math.sin(a)*3,random(.3,1.1),Math.cos(a)*3,.9);
    }
  }
  if(bad&&pick[4][1])for(let i=0;i<45;i++){
    const p=at(c,random(-.9,.9),0,random(-1,1.6));p.y=y+.13;spark(c,p,0xffac37);
  }
}
// Scenes play choreographed passes. The test drive alone is input-driven.
let time=0,lastEvent=-1,trim=0,bad=false;
let bounce;
function resetBounce(){bounce={nose:0,noseV:0,lean:0,leanV:0,lift:0,liftV:0,speed:0,heading:0}}
function seek(t=0){resetBounce();time=t;lastEvent=Math.floor(t*20)-1;clearFX()}
function demoPose(t){
  const c=car,r=c.root;
  let label='';
  if(scene===2){
    const a=t*.83,phase=t%4,slide=clamp((3.05-phase)*3)*clamp(phase*6);
    r.position.set(8*Math.cos(a),0,-8*Math.sin(a));
    r.rotation.y=a+.47*slide;
    c.spin(t*6.64,.36*slide);
    label=phase<1?'Slide':phase<2?'Small charge':phase<2.85?'Full charge':'Release';
  }else if(scene===3){
    const u=t%6,d=6*u;
    r.position.z=8-d;c.spin(d);
    leader.root.visible=u>=1.5;
    leader.root.position.set(clamp((3-u)*.85)*5,0,r.position.z-(c.truck?9.4:5.35*c.scale));
    leader.spin(d);shadowFor(1,leader);
    label=u<1.5?'Boost':u<3?'Pull in behind':u<4.5?'Slipstream':'Slipstream boost';
  }else if(scene===4){
    const u=t%4.6,air=u-1.5,z=-8.35-8*Math.min(u,2.68)-Math.max(0,air-1.18)*(bad?4:8);
    r.position.set(0,0,z);c.spin(-z);
    const lift=mix(bounce.lastLift||0,bounce.lift,(t*20)%1);
    if(air<0||air>=1.5)pose(c,support(c,0,z,0),0,0,lift);
    else{
      const pitch=(.464-(bad?.99:.48)*Math.min(air,1.18)+trim*rad*20*clamp(air*2))*clamp((1.5-air)/.32);
      airborne(c,Math.max(0,1.26+8.37*air-8*air*air),pitch,0);
      c.sprung.position.y+=lift/c.scale;clearFlight(c);
    }
    shadowFor(0,c,height(0,z),air<0?c.rig.rotation.x:0);
    return air<0?'Approach':air<1.18?'In the air':bad?'Hard landing · half speed':'Clean landing';
  }else if(scene===7&&driving){r.position.z=6-(t*5)%60;c.spin(t*5)}
  shadowFor(0,c);
  return label;
}
function demo(dt){
  time+=dt;
  const end=Math.floor(time*20);
  for(let n=lastEvent+1;n<=end;n++){
    const t=n/20;demoPose(t);
    if(scene===2){
      if(n%80<57)smoke(car,n%80,1,ground,0);
      if(n%80===57){burst(car);paths=new WeakMap()}
    }
    if(scene===3){
      if(n%120===0)burst(car);
      if(n%120>=60)wind(car,pick[3][1]);
    }
    if(scene===4){
      if(n%92===0)resetBounce();
      if(n%92===54)land(car,bad,0,0);
      suspension(bounce,{...bounce},n%92===54?1:0,0);
    }
  }
  lastEvent=end;return demoPose(time);
}