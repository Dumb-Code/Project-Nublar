// Rear axle coordinates in blocks, velocities in blocks/s, angles in radians.
const settings=[
 ['Jeep speed',26,14,45,1,'blocks/s'],['Truck speed',18,10,30,1,'blocks/s'],
 ['Time to top speed',4,1,10,.1,'s'],['Braking',20,5,36,1,'blocks/s²'],
 ['Steering sharpness',100,50,180,5,'%'],['Grip',100,50,160,5,'%'],
 ['Drift slide',38,10,50,1,'°'],['Drift boost',25,5,60,1,'%']
];
const val=settings.map(a=>a[1]),keys=new Set(),dt=.05;
const starts=['Start','Ramp','Hairpin','Slope','Dirt','Sand','Follow Jeep'];
const toward=(x,y,d)=>x+clamp(y-x,-d,d),wrap=a=>Math.atan2(Math.sin(a),Math.cos(a));
let state,prev,route=0;
// Ground samples and visible axle positions share one transform, including during interpolation.
const up=V(0,1,0);
function support(c,x,z,yaw){
  const points=c.wheels.map(w=>w.rest.clone().sub(V(0,c.pivotY,0)).multiplyScalar(c.scale));
  const sin=Math.sin(yaw),cos=Math.cos(yaw);
  const front=points[0],rear=points[c.truck?2:1],end=c.truck?5:2;
  let pitch=0,bank=0,contacts,offLip=0;
  for(let n=0;n<6;n++){
    const rot=new T.Euler(pitch,0,bank,'XYZ');
    contacts=points.map((p,i)=>{
      const q=p.clone().applyEuler(rot);
      const X=x+q.x*cos+q.z*sin,Z=z+q.z*cos-q.x*sin;
      // Once an axle crosses the lip, a later tilt estimate can move it
      // back onto the ramp. Remember the crossing for the launch test.
      if(Math.abs(X+14)<=4&&Z< -22)offLip|=1<<i;
      const h=height(X,Z);
      return {x:X,z:Z,h,offset:h+c.wheels[i].radius-q.y-c.pivotY*c.scale};
    });
    if(n===5)break;
    const h=contacts.map(a=>a.h);
    const back=c.truck?2:1,right=3;
    pitch=Math.asin(clamp((h[0]+h[end]-h[back]-h[right])/(2*(rear.z-front.z)),-.65,.65));
    bank=Math.asin(clamp((h[end]+h[right]-h[0]-h[back])/(-4*front.x),-.55,.55));
  }
  // Ease the chassis up as the front tyres climb. Their leading corners
  // make contact before the axle centre reaches the lip.
  const edge=c.truck&&scene===1&&Math.abs(x+14)<=4?.15*clamp((contacts[0].h-.8)/.65):0;
  return {pitch,bank,contacts,offLip,y:Math.max(...contacts.map(a=>a.offset))+edge};
}
// Fixed 50 ms step, semi-implicit spring integration with four substeps.
// Linear acceleration and lateral acceleration are expressed in blocks/s².
function suspension(s,old,impact,rough){
  const mode=pick[1][1],heavy=car.truck;
  const omega=[17,13,9][mode]*(heavy?.69:1),damping=[.54,.44,.38][mode];
  const gain=[.38,1,1.68][mode];
  function spring(k,target,limit){
    let v=s[k+'V'],p=s[k];
    for(let i=0;i<4;i++){
      v+=((target-p)*omega**2-2*damping*omega*v)/80;
      p+=v/80;
      if(Math.abs(p)>limit){p=Math.sign(p)*limit;v=0}
    }
    s[k]=p;s[k+'V']=v;
  }
  const accel=20*(s.speed-old.speed);
  const side=20*s.speed*wrap(s.heading-old.heading)*(s.drift?1.55:1);
  const force=s.air?0:gain;
  // During recovery let the vertical spring return to neutral. Feed only
  // part of the coasting drag into pitch while the tyres reload.
  const recovery=impact||s.landing;
  const kick=clamp(accel/20,-1.5,1.5)*(recovery&&!s.braking?.22:1);
  spring('nose',force*kick*(heavy?.0775:.054),gain*(heavy?.09:.059));
  spring('lean',-force*side*(heavy?.009:.0044),gain*.073);
  s.lastLift=old.lift;
  if(impact)s.landing=true;
  s.liftV+=gain*(rough*.85-impact*(heavy?2.85:3.75));
  spring('lift',recovery?0:-force*Math.abs(kick)*.023,car.stroke);
  // Catch the second crossing at equilibrium after the first rebound.
  if(!impact&&s.landing&&old.lift>0&&s.lift<=0){s.lift=s.liftV=0;s.landing=false}
}
// The upper surface is planar between creases. The highest required lift
// occurs at a vertex or where a box edge cuts a crease or road boundary.
// Include the steep rear face of the tilted stone block in the jump lane.
function roadTop(x,z){
  if(Math.abs(x-(scene===1?-14:0))<=4&&z< -22&&z> -23)return 2*(z+23);
  return height(x,z);
}
function contactLift(mesh){
  mesh.updateWorldMatrix(true,false);
  const {points,vertices,edges,matrixWorld}=mesh;
  let lift=-Infinity,minZ=Infinity,maxZ=-Infinity,minX=Infinity,maxX=-Infinity;
  for(let i=0;i<points.length;i++){
    const p=vertices[i].copy(points[i]).applyMatrix4(matrixWorld);
    lift=Math.max(lift,roadTop(p.x,p.z)-p.y);
    minZ=Math.min(minZ,p.z);maxZ=Math.max(maxZ,p.z);
    minX=Math.min(minX,p.x);maxX=Math.max(maxX,p.x);
  }
  if(minZ>=-18||maxZ<=-42||minX>18||maxX< -18)return lift;
  function cross(axis,edge){
    for(let i=0;i<edges.length;i+=2){
      const a=vertices[edges[i]],b=vertices[edges[i+1]];
      const t=(edge-a[axis])/(b[axis]-a[axis]);
      if(t>0&&t<1){
        const x=axis==='x'?edge:mix(a.x,b.x,t),z=axis==='z'?edge:mix(a.z,b.z,t);
        lift=Math.max(lift,roadTop(x,z)-mix(a.y,b.y,t));
      }
    }
  }
  for(const z of [-22,-38])if(minZ<z&&maxZ>z)cross('z',z);
  for(const x of scene===1?[-18,-10,10,18]:[-4,4])if(minX<x&&maxX>x)cross('x',x);
  return lift;
}
function clearBody(c){
  const lift=contactLift(c.shell);
  if(lift>0)c.sprung.position.y+=lift/(c.scale*Math.cos(c.rig.rotation.x)*Math.cos(c.rig.rotation.z));
}
function clearFlight(c){
  let lift=contactLift(c.shell);
  for(const w of c.wheels)lift=Math.max(lift,contactLift(w));
  c.root.position.y+=Math.max(0,lift);
  return lift;
}
function pose(c,g,nose=0,lean=0,lift=0){
  const {root,rig,sprung,frame,wheels,scale}=c;
  root.position.y=g.y;rig.rotation.set(g.pitch,0,g.bank,'XYZ');
  sprung.rotation.set(nose,0,lean,'XYZ');
  const inverse=rig.quaternion.clone().invert();
  const normal=up.clone().applyQuaternion(sprung.quaternion);
  let bound=-Infinity;
  wheels.forEach((w,i)=>{
    const a=g.contacts[i];
    w.position.copy(w.rest);
    const delta=contactLift(w);
    w.position.addScaledVector(up.clone().applyQuaternion(inverse),delta/scale);
    const p=w.rest.clone().add(frame.position).applyQuaternion(sprung.quaternion);
    // Reserve the full swept radius, so polygon corners cannot pump the body
    // at wheel frequency. Neutral ride height leaves room for compression.
    const clearance=(c.truck?1.4375:(c.j===1?13.75:14)*scale/16);
    const seat=(w.rest.y+frame.position.y-p.y)*scale;
    const rise=(a.offset-g.y)/Math.max(.7,Math.cos(g.pitch)*Math.cos(g.bank));
    bound=Math.max(bound,seat+rise+2*w.envelope-clearance+.006);
    // Check the actual angled arch as well, including the outside corners
    // of a steered tyre and the extra lift needed on an incline.
    const axis=normal.clone().applyQuaternion(w.quaternion.clone().invert());
    let top=-Infinity;
    for(const v of w.points)top=Math.max(top,v.dot(axis));
    const high=(w.position.clone().add(frame.position).dot(normal)+top+c.pivotY)*scale;
    bound=Math.max(bound,(high-clearance+.002)/normal.y);
  });
  sprung.position.y=Math.max(lift+c.preload,bound)/scale;
  clearBody(c);
}
function rest(c){
  c.wheels.forEach(w=>w.position.copy(w.rest));
  c.sprung.position.y=0;c.sprung.rotation.set(0,0,0);
}
function shadowFor(index,c,y=0,pitch=0,bank=0){
  shadow(index,c,y,pitch,bank);
  const s=shadows[index];
  s.scale.x*=c.scale;s.scale.y*=c.scale;
  if(c.truck)s.position.add(V(0,0,1).applyAxisAngle(up,c.root.rotation.y));
}

function chassis(s){
  return {x:s.x-s.rear*Math.sin(s.yaw),z:s.z-s.rear*Math.cos(s.yaw)};
}
function resetDrive(lane=0){
  route=lane;acc=0;throttle=false;keys.clear();
  const c=cars[truck?3:look],rear=c.scale*(truck?(c.wheels[1].rest.z+c.wheels[2].rest.z)/2:c.wheels[1].rest.z);
  const start=[0,25,112,25,93,337,5][lane],p=roadPoint(start);
  if(lane===1||lane===3)p.x=lane===1?-14:14;
  state={...p,rear,base:rear-c.scale*c.wheels[0].rest.z,heading:p.yaw,chase:p.yaw,
    speed:0,forward:0,side:0,steer:0,lock:0,slip:0,hold:0,drift:0,burn:0,charge:0,
    y:0,ground:0,pitch:0,bank:0,vy:0,air:0,dist:0,rearDist:0,climb:0,
    nose:0,noseV:0,lean:0,leanV:0,lift:0,liftV:0,boost:0,timer:0,fov:0,
    auto:0,wind:0,leader:start+(lane===6?(truck?13:10):195),tick:0,msg:'',ttl:0};
  prev={...state};
}
function input(k,on){
  if(on){keys.add(k);if(k!=='KeyC'){state.auto=0;state.showBrake=false}}
  else keys.delete(k);
}
function brakeTest(){
  resetDrive();seek();first=false;resetView();state.x=-50;state.z=Math.max(78,val[+truck]*val[2]*(truck?1.625:1)-230);prev={...state};
  state.auto=1;state.showBrake=true;orbit=-1.34;elev=.17;
}
function boost(s,percent,ticks){
  if(percent>=s.boost){s.boost=percent;s.timer=ticks;s.fire=true}
}
function engine(v,top,seconds){
  // Integrate a falling torque curve exactly up to the last five percent.
  const rate=Math.atanh(.95)*(truck?1.00001:1.012)/seconds;
  if(v>=top*.95)return Math.min(top,v+top*.0975*rate*dt);
  return top*Math.tanh(Math.atanh(v/top)+rate*dt);
}
function controls(s,old,ground){
  const w=throttle||keys.has('KeyW')||s.auto===1,b=keys.has('KeyS')||s.auto===2;
  const hand=keys.has('Space'),dir=+keys.has('KeyA')-keys.has('KeyD');
  const top=val[+truck],limit=top*[1,.95,.7,.9][ground];
  const grip=(truck?11:20)*[1,.8,.65,.85][ground]*val[5]/100;
  const brake=val[3]*(truck?.65:1),pace=val[2]*(truck?6.5/4:1);
  const v=s.speed;
  s.braking=false;
  s.lock=toward(s.lock,dir,val[4]/100/(dir?4:3));
  const grounded=!s.air||s.touch;
  if(grounded){
    s.burn=w&&b&&v===0?s.burn+1:0;
    if(old.burn&&w&&!b)boost(s,val[7],20);
    if(!b||v>0)s.hold=0;
    if(hand&&v>top*.4&&dir&&!s.drift&&!s.catch)s.drift=dir;
    if(!hand||v<=top*.4||dir===-s.drift&&dir){
      s.catch=hand&&!!s.drift&&dir===-s.drift;
      s.drift=0;
    }
    if(!hand){
      if(s.charge>=20)boost(s,val[7],s.charge>=40?40:20);
      s.charge=0;s.catch=false;
    }else if(s.drift)s.charge++;
    s.locked=hand&&!s.drift&&!dir;
    if(s.burn)s.speed=0;
    else if(b&&v>0||w&&v<0||s.locked){
      s.speed=toward(v,0,(s.locked?brake*.68:brake)*dt);s.braking=true;
    }else if(b){
      if(++s.hold>5)s.speed=toward(v,-limit/3,brake*.45*dt);
    }else if(w){
      const max=limit*(1+s.boost/100);
      s.speed=v>max?toward(v,max,dt*8):engine(v,max,pace);
      if(s.drift)s.speed*=1-(truck?.055:.045)*dt;
    }else s.speed=toward(v,0,dt*3);
    const target=s.drift*val[6]*rad*(dir?1:.6);
    s.slip=toward(s.slip,target,val[6]*rad/(s.drift?(truck?13:9):6));
  }
  const cap=Math.min(34*rad,Math.atan2(grip*s.base,s.speed*s.speed));
  s.steer=s.lock*cap;
  // From half of top speed on, the brake makes the tyres skid until the car stands.
  s.skids=s.braking&&!s.locked&&(old.skids||Math.abs(old.speed)>top*.5);
  if(grounded){
    // The rolling direction follows the front wheels. Rear slip adds yaw
    // relative to that path, and falls away over six ticks on release.
    const wheel=s.drift?s.drift*(dir?1:.14)*cap:s.steer;
    s.heading+=s.speed*Math.tan(wheel)/s.base*dt;
    s.yaw=s.speed?s.heading+s.slip:old.yaw;
    if(!s.speed){s.heading=s.yaw;s.slip=0}
  }
  // Retain the tangential velocity after a glancing hit. Grip straightens
  // the motion gradually instead of driving back into the wall next tick.
  s.skid=toward(old.skid||0,0,.063);
  s.forward=s.speed*Math.cos(s.slip+s.skid);s.side=s.speed*Math.sin(s.slip+s.skid);
  s.dist+=s.speed*dt;
  s.rearDist+=s.burn?1:s.locked?0:s.speed*dt;
}
function move(s,old){
  const a=Math.sin(s.yaw),b=Math.cos(s.yaw);
  const step=s.braking?(s.speed+old.speed)/2:s.speed;
  const forward=s.forward+(step-s.speed)*Math.cos(s.slip+s.skid),side=s.side+(step-s.speed)*Math.sin(s.slip+s.skid);
  let dx=(side*b-forward*a)*dt,dz=(-forward*b-side*a)*dt;
  const front=truck?8.54:4.48,back=truck?3.13:1.58,width=truck?1.8:1.4;
  function slide(nx,nz){
    const into=dx*nx+dz*nz;
    if(into>=0)return;
    dx-=into*nx;dz-=into*nz;
    s.speed=Math.sign(step)*Math.hypot(dx,dz)/dt;
    if(Math.abs(s.speed)<.05)s.speed=dx=dz=0;
    s.skid=s.speed?wrap(s.heading-Math.atan2(-dx/s.speed,-dz/s.speed)):0;
    s.msg=s.speed?'Sliding':'Stopped';s.ttl=10;
    if(!s.speed){s.yaw=old.yaw;s.heading=old.yaw;s.forward=s.side=s.slip=s.charge=s.drift=0;s.auto=0}
  }
  function obstacle(x,z,r){
    const X=x-s.x-dx,Z=z-s.z-dz,u=X*b-Z*a,v=X*a+Z*b;
    if(Math.abs(u)>=width+r||v<=-front-r||v>=back+r)return;
    // Resolve from the incoming side, even if a fast wheel step overshoots
    // the centre of a small trunk. Moving away always frees the car.
    const U0=u+dx*b-dz*a,V0=v+dx*a+dz*b;
    if(V0<=-front&&step<0||V0>=back&&step>0)return;
    const U=clamp(u,-width,width)-u,Zn=clamp(v,-front,back)-v;
    const len=Math.hypot(U,Zn);
    if(r<1&&Math.abs(V0)>front&&Math.abs(U0)<width&&Math.abs(a*b)>.02){
      if(Math.abs(dx)>Math.abs(dz))slide(-Math.sign(dx),0);else slide(0,-Math.sign(dz));
    }else if(len>.001)slide((U*b+Zn*a)/len,(Zn*b-U*a)/len);
    else if(Math.abs(U0)>width)slide(-Math.sign(U0)*b,Math.sign(U0)*a);
    else slide(Math.sign(step)*a,Math.sign(step)*b);
  }
  if(Math.abs(dx)+Math.abs(dz)>0){
    for(const [x,z] of treeTrunks)obstacle(x,z,.55);
    const jeep=roadPoint(s.leader);obstacle(jeep.x,jeep.z,2.85);
    if(!s.air){
      for(let z=-front;z<=back+.24;z+=.24)for(let x=-width;x<=width+.24;x+=.24){
        if(x>-.99*width&&x<width-.24&&z> -front&&z<back-.24)continue;
        const X=s.x+x*b+z*a,Z=s.z+z*b-x*a;
        if(height(X+dx,Z+dz)-height(X,Z)>1){
          if(height(X+dx,Z)>height(X,Z)+1)slide(-Math.sign(dx),0);
          else slide(0,-Math.sign(dz));
        }
      }
    }
  }
  if(s.msg==='Sliding'){
    s.forward=(-dx*a-dz*b)/dt;s.side=(dx*b-dz*a)/dt;
  }
  s.x+=dx;s.z+=dz;
}
function airborne(c,y,pitch,bank){
  rest(c);c.root.position.y=y;c.rig.rotation.set(pitch,0,bank);
  c.sprung.position.y=c.preload/c.scale;
  return clearFlight(c);
}
function terrain(s,old){
  const {x,z}=chassis(s),g=support(car,x,z,s.yaw),rise=g.y-old.ground;
  const drop=old.contacts?.some((p,i)=>p.h-g.contacts[i].h>1||p.h>1&&(g.offLip&(1<<i)));
  s.ground=g.y;s.contacts=g.contacts;s.climb=rise;
  let impact=0;
  if(!s.air&&drop){
    s.air=1;s.vy=Math.max(0,old.climb);s.launch=s.pitch;s.trim=0;s.touch=false;s.rub=0;
  }
  if(s.air){
    // On contact the car settles back onto its wheels about both axes.
    // In flight a sideways tilt from a ramp edge slowly levels out.
    if(s.touch){s.pitch=toward(s.pitch,g.pitch,.085);s.bank=toward(s.bank,g.bank,.085)}
    else{
      s.bank=toward(s.bank,0,.02);
      const key=+keys.has('KeyS')-(throttle||keys.has('KeyW'));
      s.trim=toward(s.trim,key*20*rad,.038);
      s.pitch=clamp(s.launch-.022*(s.air-1)+s.trim,-.76,.82);
    }
    s.y+=s.vy;s.vy-=.04;s.air++;
    car.root.position.set(x,s.y,z);car.root.rotation.y=s.yaw;car.spin(s.dist,s.steer,s.rearDist);
    const hit=airborne(car,s.y,s.pitch,s.bank);
    s.y=car.root.position.y;
    if(hit>=0&&s.vy<=0){
      if(z+(truck?7:3.3)>-23&&z<-14&&Math.abs(x+14)<9&&++s.rub<12)s.vy=0;
      else if(!s.touch){s.touch=true;s.hard=Math.max(Math.abs(s.pitch-g.pitch),Math.abs(s.bank-g.bank))>30*rad;s.settle=0;s.impact=Math.abs(s.vy)}
    }
    // Contact always ends the flight, even when an edge still holds the body up.
    if(s.touch&&(Math.abs(s.pitch-g.pitch)<.09&&Math.abs(s.bank-g.bank)<.09&&s.y<=g.y+.14||++s.settle>20)){
      impact=Math.max(s.impact,.36)*2;
      if(s.hard)s.speed*=.5;
      s.msg=s.hard?'Hard landing · half speed':'Clean landing';s.ttl=24;
      s.air=s.vy=0;
    }
  }
  if(!s.air){s.y=g.y;s.pitch=g.pitch;s.bank=g.bank}
  const bump=surface(s.x,s.z)!==surface(old.x,old.z);
  suspension(s,old,impact,s.air||impact?0:clamp(rise-old.climb,-.22,.22)+(bump?.23:0));
  return impact;
}
function driveTick(){
  const s=state;prev={...s};s.tick++;
  if(s.timer&&!--s.timer)s.boost=0;
  if(s.ttl&&!--s.ttl)s.msg='';
  const ground=surface(s.x,s.z);
  controls(s,prev,ground);move(s,prev);
  const impact=terrain(s,prev);
  if(s.auto===1&&s.speed>=val[+truck])s.auto=2;
  if(s.auto===2&&!s.speed)s.auto=0;
  if(s.speed)s.chase+=wrap(s.heading-s.chase)*.16;
  if(s.speed||s.started){
    s.started=true;
    s.leader+=dt*(route===6?Math.max(2,Math.min(val[+truck]*.95,s.speed)):15);
  }
  const jeep=roadPoint(s.leader),dx=jeep.x-s.x,dz=jeep.z-s.z;
  const gap=-dx*Math.sin(s.heading)-dz*Math.cos(s.heading)-(truck?11.5:7.45);
  s.wind=s.speed>1&&gap>=0&&gap<=6&&Math.abs(dx*Math.cos(s.heading)-dz*Math.sin(s.heading))<2?s.wind+1:0;
  if(s.wind>=30&&s.boost<=15){s.boost=15;s.timer=41}
  s.fov=mix(s.fov,11*clamp(s.boost/25),.22);
  drivePose(1);
  if(impact)land(car,s.hard,ground,s.y);
  if(s.fire){burst(car,s.timer*dt);s.fire=false}
  const loose=(ground===1||ground===2)&&Math.abs(s.speed)>1;
  if(!s.air&&(s.drift||s.burn||loose))smoke(car,s.charge,s.drift,ground,!!s.burn,loose&&!s.drift&&!s.burn);
  else for(const w of car.wheels)paths.delete(w);
  const marking=!s.air&&!s.drift&&!s.burn&&ground!==2;
  brakeMarks(car,marking&&s.skids,marking&&s.locked&&s.speed);
  if(s.wind)wind(car,pick[3][1]);
  const outlet=car.body.localToWorld(car.truck?V(-19.5/16,60.5/16,-28/16):V(-.54,.38,car.j?2.02:1.84));
  exhaust(car,s,throttle||keys.has('KeyW')||s.auto===1,s.outlet);s.outlet=outlet;
  if(!s.air&&!s.drift&&!s.burn)kickUp(car,ground,Math.abs(s.speed));
}
// The engine shakes the body on its springs. The shake is largest at idle and
// under a burnout, and the road adds its own rumble with speed.
function engineShake(c,t){
  const s=state,time=(s.tick+t)*dt,heavy=c.truck,speed=clamp(Math.abs(s.speed)/val[+heavy]);
  const rev=s.burn?1.5:1-.75*clamp(speed*4),hz=heavy?6.5:9;
  const soft=[.35,1,.7,1][surface(s.x,s.z)],road=s.air?0:speed*soft;
  const lean=(rev*(heavy?.08:.1375)*Math.sin(tau*hz*time)+road*.1125*Math.sin(23*time)*Math.sin(37.7*time+1))*rad;
  const hop=rev*(heavy?.003:.00225)*(1+Math.sin(tau*hz*2*time))+road*.0075*(1+Math.sin(41*time)*Math.sin(29.3*time+2));
  c.sprung.rotation.z+=lean;
  c.sprung.position.y+=(hop+Math.abs(lean)*(heavy?1.8:1.4))/c.scale;
}
function drivePose(t){
  const a=k=>mix(prev[k],state[k],t),c=car;
  const yaw=a('yaw'),x=a('x')-state.rear*Math.sin(yaw),z=a('z')-state.rear*Math.cos(yaw);
  c.root.position.set(x,0,z);c.root.rotation.y=yaw;
  c.spin(a('dist'),a('steer'),a('rearDist'),a('lock'));
  if(state.air||prev.air&&t<1)airborne(c,a('y'),a('pitch'),a('bank'));
  else pose(c,support(c,x,z,yaw),a('nose'),a('lean'),a('lift'));
  if(!window.still)engineShake(c,t);
  return a;
}
function driveFrame(t){
  const s=state,a=drivePose(t),p=car.root.position;
  stages[1].children[0].position.set(200*Math.round(p.x/200),0,200*Math.round(p.z/200));
  shadowFor(0,car,height(p.x,p.z),s.air?0:a('pitch'),s.air?0:a('bank'));
  const j=roadPoint(a('leader'));
  leader.root.position.set(j.x,0,j.z);leader.root.rotation.y=j.yaw;
  leader.spin(a('leader'));shadowFor(1,leader);
  const speed=Math.abs(a('speed'));
  $('speed').textContent=speed.toFixed(1)+' blocks/s'+(s.speed<0?' reverse':'');
  $('needle').style.width=clamp(speed/50)*100+'%';
  return [s.air?'Air':s.burn?'Burnout':s.msg||(s.drift?(s.charge>=40?'Full charge':s.charge>=20?'Small charge':'Sliding'):s.braking?'Braking':''),
    s.wind?'In the slipstream':'',s.boost?'Boost +'+s.boost+'%':''].filter(Boolean).join(' · ')||'Ready';
}