const pointers=new Map();
let tap,dragged=false;
function hitWheel(e){
  const rect=view.getBoundingClientRect();
  const ray=new T.Raycaster();
  ray.setFromCamera({x:2*(e.clientX-rect.left)/rect.width-1,y:1-2*(e.clientY-rect.top)/rect.height},camera);
  let best=Infinity,index=-1;
  car.wheels.forEach((w,i)=>{
    const p=w.getWorldPosition(V()),d=ray.ray.distanceToPoint(p),dist=p.distanceTo(camera.position);
    if(d<(truck?.82:.72)&&dist<best){best=dist;index=i}
  });
  return installed.includes(index)?-1:index;
}
view.onpointerdown=e=>{
  view.setPointerCapture(e.pointerId);pointers.set(e.pointerId,e);tap=e;dragged=pointers.size>1;
};
function gap(){const [a,b]=pointers.values();return Math.max(1,Math.hypot(a.clientX-b.clientX,a.clientY-b.clientY))}
view.onpointermove=e=>{
  const prev=pointers.get(e.pointerId);
  if(!prev){
    if(scene===0&&!pick[0][1]){
      hover=hitWheel(e);view.style.cursor=hover>=0?'pointer':'grab';
    }
    return;
  }
  if(pointers.size===2){
    const d=gap();pointers.set(e.pointerId,e);zoom=clamp(zoom*d/gap(),.35,3);return;
  }
  pointers.set(e.pointerId,e);
  if(Math.hypot(e.clientX-tap.clientX,e.clientY-tap.clientY)>4)dragged=true;
  if(dragged){
    orbit-=(e.clientX-prev.clientX)*.009;
    elev=clamp(elev+(e.clientY-prev.clientY)*.007,first||scene===7?-1.3:.025,1.45);
  }
};
view.onpointerup=e=>{
  pointers.delete(e.pointerId);returnDelay=.8;
  if(!dragged&&scene===0){
    const i=hitWheel(e);if(i>=0)addPart(i);
  }
};
view.onpointercancel=e=>pointers.delete(e.pointerId);
view.onwheel=e=>{e.preventDefault();zoom=clamp(zoom*Math.exp(e.deltaY*.001),.35,3)};
let returnDelay=0,throttle=false;
const accelerator=$('touch').querySelector('[data-key=KeyW]');
for(const b of $('touch').children){
  b.onpointerdown=e=>{e.preventDefault();b.setPointerCapture(e.pointerId);if(b===accelerator){throttle=!throttle;state.auto=0;return}input(b.dataset.key,true);b.classList.add('down')};
  b.onlostpointercapture=()=>{input(b.dataset.key,false);b.classList.remove('down')};
  b.oncontextmenu=e=>e.preventDefault();
}
window.onkeydown=window.onkeyup=e=>{
  if(scene!==1||!['KeyW','KeyA','KeyS','KeyD','Space','KeyV','KeyC','KeyL'].includes(e.code))return;
  e.preventDefault();
  if(e.code==='KeyL'){if(!e.repeat&&e.type==='keydown'){lights=!lights;refresh()}return}
  if(e.code==='KeyV'){if(!e.repeat&&e.type==='keydown'){toggleView();refresh()}return}
  input(e.code,e.type==='keydown');
};
window.onblur=()=>{throttle=false;keys.clear();pointers.clear()};
function positionCamera(){
  const r=car.root,p=r.position.clone(),inside=first||scene===7;
  const aspect=camera.aspect;
  const drive=scene===1,back=drive&&keys.has('KeyC');
  const a=k=>drive?mix(prev[k],state[k],acc/.05):0,speed=clamp(Math.abs(a('speed'))/val[+truck]);
  car.hands(inside&&!back&&!pick[1][0]);
  car.backrest.visible=!(inside&&!back)&&car.seat.visible;car.backrest.material=car.seat.material;
  if(back){
    camera.fov=77;
    camera.position.copy(V(0,truck?2.35:2.2,truck?7.1:3.16).applyAxisAngle(up,r.rotation.y).add(p));
    camera.rotation.set(-.145,r.rotation.y+Math.PI,0,'YXZ');
    camera.updateProjectionMatrix();camera.updateMatrixWorld();return;
  }
  if(inside){
    camera.fov=clamp((80+a('fov'))*zoom,35,115);
    const point=eye.clone();
    point.z+=truck?.5:.6;point.y+=truck?.305:.187;
    // Attenuate the rendered body and attach the eye to it. The physics
    // and the outside camera continue to use the full spring displacement.
    car.sprung.rotation.x/=3;
    car.sprung.rotation.z=clamp(car.sprung.rotation.z/3,-2*rad,2*rad);
    camera.fov=2*Math.atan(Math.tan(camera.fov*rad/2)/Math.min(1.65,aspect))/rad;
    camera.position.copy(car.body.localToWorld(point.divideScalar(car.scale)));
    car.body.getWorldQuaternion(camera.quaternion);
    camera.rotateY(orbit);camera.rotateX(elev-(truck?.072:.024));
  }else{
    let yaw=orbit,dist;
    if(drive){
      yaw+=a('chase');
      camera.fov=59+speed*6+a('fov');
      dist=(truck?11.67:5.89)*(1.15+.1*speed);
      p.y+=truck?2.35:1.57;
      if(truck)p.add(V(0,0,1).applyAxisAngle(up,r.rotation.y));
      if(state.showBrake){
        camera.fov=39;dist=truck?11.5:6.85;
        p.y=r.position.y+(truck?1.9:1.45);
      }
      dist*=Math.max(1,1.13/aspect);
    }else{
      camera.fov=43;
      p.y+=truck?1.76:car.scale;
      if(truck)p.z+=.65;
      dist=truck?14:5.94;
      if(scene===2){yaw+=r.rotation.y;dist=7.9;p.z+=.1}
      if(scene===3){dist=truck?19:10.2;p.z-=truck?2.25:1.1}
      if(scene===4){dist=9.6;p.y+=.24}
      dist*=car.scale*Math.max(1,1.55/aspect);
    }
    // Fit the corners in both axes for default zoom, even on narrow displays.
    const dir=V(Math.sin(yaw)*Math.cos(elev),Math.sin(elev),Math.cos(yaw)*Math.cos(elev));
    const right=V(Math.cos(yaw),0,-Math.sin(yaw)),vertical=V().crossVectors(dir,right);
    const tan=Math.tan(camera.fov*rad/2)*.93;
    for(const vehicle of scene===3&&leader.root.visible?[car,leader]:[car]){
      const t=vehicle.truck,k=vehicle.scale;
      for(const x of [-1,1])for(const y of [0,1])for(const z of [-1,1]){
        const d=V(x*(t?2:1.06),y*(t?3.82:2.06)-vehicle.pivotY,t?1.04+z*5.84:z*2.14);
        d.applyQuaternion(vehicle.rig.quaternion).add(vehicle.rig.position).multiplyScalar(k)
          .applyAxisAngle(up,vehicle.root.rotation.y).add(vehicle.root.position).sub(p);
        dist=Math.max(dist,d.dot(dir)+Math.max(Math.abs(d.dot(right))/aspect,Math.abs(d.dot(vertical)))/tan);
      }
    }
    camera.position.set(Math.sin(yaw)*Math.cos(elev),Math.sin(elev),Math.cos(yaw)*Math.cos(elev)).multiplyScalar(dist*zoom).add(p);
    if(shake)camera.position.y+=.1*shake/.24*Math.sin(shake*135);
    camera.lookAt(p);
  }
  camera.updateProjectionMatrix();camera.updateMatrixWorld();
}
let hudKey='',fontShadow,widths;
function drawHUD(){
  const w=view.clientWidth,h=view.clientHeight;
  if(!scene){
    hud.hidden=false;hudKey='';
    hud.width=w;hud.height=h;
    const ctx=hud.getContext('2d');
    for(const wheel of car.wheels)if(wheel.marked){
      const pt=wheel.getWorldPosition(V()).project(camera);
      const x=(pt.x+1)*w/2,y=(1-pt.y)*h/2;
      for(const outline of [true,false]){
        ctx.strokeStyle=outline?'#151719':'#fff';
        ctx.lineWidth=outline?4:2;ctx.beginPath();ctx.arc(x,y,8,0,tau);ctx.stroke();
      }
    }
    return;
  }
  if(scene===1){
    const n=Math.round(Math.abs(mix(prev.speed,state.speed,acc/.05)));
    if(hudKey===n+'-'+w+'-'+h)return;
    hudKey=n+'-'+w+'-'+h;
    hud.hidden=false;hud.width=Math.floor(w/2);hud.height=Math.floor(h/2);
    const ctx=hud.getContext('2d'),x=hud.width-26,y=hud.height-26;
    ctx.imageSmoothingEnabled=false;
    for(let j=-20;j<=20;j++){
      const r=Math.round(Math.sqrt(420-j*j));ctx.fillStyle='#13161bd9';ctx.fillRect(x-r,y+j,r*2,1);
      ctx.fillStyle='#b7bdc2';ctx.fillRect(x-r,y+j,1,1);ctx.fillRect(x+r,y+j,1,1);
    }
    const str=String(n);
    for(let i=0;i<str.length;i++)ctx.drawImage(pic.ascii,8*(+str[i]),24,6,8,x-str.length*6+i*12,y-7,12,16);
    return;
  }
  const key=[scene===7,w,h,driving].join();
  if(key===hudKey)return;
  hudKey=key;hud.hidden=scene!==7;
  if(hud.hidden)return;
  const scale=Math.max(1,Math.floor(Math.min(w/340,h/176)));
  hud.width=Math.round(w/scale);hud.height=Math.round(h/scale);
  const ctx=hud.getContext('2d'),W=hud.width,H=hud.height,center=Math.floor(W/2);
  ctx.imageSmoothingEnabled=false;
  ctx.drawImage(pic.hotbar,center-91,H-22);
  ctx.drawImage(pic.hotbar_selection,center-92,H-23);
  for(let i=0;i<10;i++)for(const k of ['container','full'])ctx.drawImage(pic[k],center-91+8*i,H-39);
  ctx.drawImage(pic.crosshair,center-7,Math.floor(H/2)-7);
  if(driving)return;
  if(!fontShadow){
    fontShadow=document.createElement('canvas');fontShadow.width=fontShadow.height=128;
    const g=fontShadow.getContext('2d');g.drawImage(pic.ascii,0,0);
    const img=g.getImageData(0,0,128,128);widths=Array(256).fill(0);
    for(let i=0;i<img.data.length;i+=4){
      const n=i/4,x=n%128,y=Math.floor(n/128),c=(y>>3)*16+(x>>3);
      if(img.data[i+3])widths[c]=Math.max(widths[c],x%8+2);
      img.data[i]=img.data[i+1]=img.data[i+2]=63;
    }
    widths[32]=4;g.putImageData(img,0,0);
  }
  const lines=['Handbrake [Space]','Horn [H]','Change seat [G]','Look back [C]','Get out [Left Shift]'];
  const left=W-9-Math.max(...lines.map(line=>[...line].reduce((a,c)=>a+widths[c.charCodeAt()],0)));
  lines.forEach((line,i)=>{
    let x=left,y=H-99+i*10;
    for(const c of line){
      const n=c.charCodeAt();
      for(const d of [1,0])ctx.drawImage(d?fontShadow:pic.ascii,8*(n%16),8*(n>>4),8,8,x+d,y+d,8,8);
      x+=widths[n];
    }
  });
}
function frame(dt){
  const w=view.clientWidth,h=view.clientHeight,ratio=Math.min(devicePixelRatio,1.6,1440/w);
  if(view.width!==Math.floor(w*ratio)||view.height!==Math.floor(h*ratio))renderer.setSize(Math.floor(w*ratio),Math.floor(h*ratio),false);
  camera.aspect=w/h;
  let msg;
  if(paused)dt=0;
  if(scene===1){
    if(!pointers.size&&!state.showBrake&&(returnDelay-=dt)<0){
      orbit*=Math.exp(-dt*6);
      elev=mix(elev,first?-.075:.265,1-Math.exp(-dt*6));
    }
    accelerator.classList.toggle('down',throttle||keys.has('KeyW'));
    acc+=dt;
    while(acc>=.05){driveTick();acc-=.05}
    msg=driveFrame(acc/.05);
  }else{
    msg=demo(dt);
    if(!scene)msg=applyBuild();
    if(scene===5)msg=truck?paintNames[paint[2]]||'Original':paint.slice(0,2).map(n=>paintNames[n]||'Original').join(' · ');
    if(scene===6)msg=first?'Driver’s view':truck?'Two in cab':(2+pick[6][0])+' riders';
    if(scene===7)msg=driving?'Driving':'Parked';
  }
  if($('status').textContent!==msg)$('status').textContent=msg;
  positionCamera();environment(dt);drawFX(dt);drawHUD();renderer.render(world,camera);
}
let before=0;
function animate(now){
  if(!window.manual)frame(Math.min(.15,(now-before)/1000));
  before=now;requestAnimationFrame(animate);
}
loadImages().then(()=>{
  field();seated=player(true);standing=player(false);
  cars=models.map((_,i)=>vehicle(i));leader=vehicle(0);passengers(leader,1,-1,false);
  for(const c of [...cars,leader])world.add(c.root);
  installEnvironment();go(0);window.ready=true;requestAnimationFrame(animate);
}).catch(e=>{$('intro').textContent=e.message;console.error(e)});