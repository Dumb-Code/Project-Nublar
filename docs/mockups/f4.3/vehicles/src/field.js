const $=id=>document.getElementById(id),view=$('view'),hud=$('hud');
const world=new T.Scene(),camera=new T.PerspectiveCamera(50,1,.095,240);
const renderer=new T.WebGLRenderer({canvas:view,antialias:false,alpha:false});
world.background=new T.Color(0xaccff5);
world.fog=new T.Fog(0xcee3fb,22,92);
const color={grass_block_top:0x91bd59,oak_leaves:0x66963e};
const groundTypes=['stone','dirt','sand','grass_block_top'];
const tints=[],stages=[],shadows=[];
// Centreline sampled at one block of arc length. The surface map drives
// both tyre grip and the visible rows of blocks.
const path=[],tiles=new Map(),treeTrunks=[];
let lengthRoad=0;
function circuit(){
  const points=[];
  for(let i=0;i<162;i++)points.push([0,80-i]);
  for(let i=0;i<80;i++){const a=Math.PI*i/80;points.push([18-18*Math.cos(a),-82-18*Math.sin(a)])}
  for(let i=0;i<162;i++){
    const t=clamp((i-25)/94);
    points.push([36+40*(1-Math.cos(Math.PI*t))/2,-82+i]);
  }
  for(let i=0;i<=160;i++){const a=Math.PI*i/160;points.push([38+38*Math.cos(a),80+38*Math.sin(a)])}
  for(let i=1;i<points.length;i++){
    const [x,z]=points[i-1],[X,Z]=points[i],d=Math.hypot(X-x,Z-z);
    while(path.length<lengthRoad+d){
      const t=(path.length-lengthRoad)/d;path.push({x:mix(x,X,t),z:mix(z,Z,t)});
    }
    lengthRoad+=d;
  }
  for(let i=0;i<path.length;i++){
    const p=path[i],q=path[(i+2)%path.length];
    p.yaw=Math.atan2(p.x-q.x,p.z-q.z);
    for(let x=Math.floor(p.x)-10;x<=p.x+10;x++)for(let z=Math.floor(p.z)-10;z<=p.z+10;z++)
      if((x+.5-p.x)**2+(z+.5-p.z)**2<=100)
        tiles.set(x*1000+z,z>=-55&&z< -30&&x<12?1:z>=45&&z<72&&x>50?2:0);
  }
  for(let x=-20;x<20;x++)for(let z=-75;z<75;z++){
    const side=Math.abs(x+.5);
    if(side>=10&&(side>11||z>42||z< -57))tiles.set(x*1000+z,0);
  }
  for(let i=0;i<path.length;i+=6){
    const p=path[i];
    for(const sign of [-1,1]){
      const r=sign*(18+i%9),x=Math.round(p.x+r*Math.cos(p.yaw)),z=Math.round(p.z-r*Math.sin(p.yaw));
      if(!path.some(q=>Math.hypot(x-q.x,z-q.z)<16)&&!(Math.abs(x)<26&&z<86&&z>-72))treeTrunks.push([x,z]);
    }
  }
}
circuit();
function roadPoint(s){
  const a=(s%path.length+path.length)%path.length,i=Math.floor(a),p=path[i],q=path[(i+1)%path.length];
  return {x:mix(p.x,q.x,a-i),z:mix(p.z,q.z,a-i),yaw:p.yaw};
}
function surface(x,z){if(Math.abs(x+50)<7&&Math.abs(z)<380)return 0;if(Math.abs(z)>131)return 3;return tiles.get(Math.floor(x)*1000+Math.floor(z))??3}
function height(x,z){
  if(Math.abs(x-(scene===1?-14:0))<=4&&z>=-22&&z<=-18)return (-z-18)*.5;
  if(scene===1&&Math.abs(x-14)<=4&&z<=-18&&z>=-42)return Math.min((-z-18)*.5,(z+42)*.5,2);
  return 0;
}
function field(){
  // Keep nearest texels at every distance and use smaller levels for distant terrain.
  for(const name of [...groundTypes,'oak_leaves','oak_log']){
    tex[name].generateMipmaps=true;
    tex[name].minFilter=T.NearestMipmapNearestFilter;
  }
  tex.generic_0.repeat.set(.125,.125);tex.generic_0.offset.set(.5,.375);
  for(const name of groundTypes){
    const tile=document.createElement('canvas'),ctx=tile.getContext('2d');
    ctx.drawImage(pic[name],0,0);
    const px=ctx.getImageData(0,0,16,16).data;
    const c=new T.Color(0);
    for(let i=0;i<1024;i+=4)c.add(new T.Color().setRGB(px[i]/255,px[i+1]/255,px[i+2]/255,T.SRGBColorSpace));
    tints.push(c.multiplyScalar(1/256).multiply(new T.Color(color[name]||0xffffff)).lerp(new T.Color('white'),.3));
  }
  // Tile each face in block units. Batch like materials, including all the leaf blocks.
  function make(stage){
    const root=group(),batches={};world.add(root);stages.push(root);
    function box(name,x,y,z,w,h,l,tilt=0){
      const g=new T.BoxGeometry(w,h,l);
      const uv=g.attributes.uv,shade=[];
      for(let i=0;i<24;i++){
        const side=i<8,cap=i>=8&&i<16;
        uv.setXY(i,uv.getX(i)*(side?l:w),uv.getY(i)*(cap?l:h));
        const f=side?.6:cap?1:.8;shade.push(f,f,f);
      }
      g.rotateX(tilt).translate(x,y,z);
      const b=batches[name]??={pos:[],uv:[],shade:[],idx:[]};
      const start=b.pos.length/3;
      for(const a of g.index.array)b.idx.push(a+start);
      b.pos.push(...g.attributes.position.array);b.uv.push(...uv.array);b.shade.push(...shade);g.dispose();
    }
    const grass='grass_block_top';
    if(stage==='drive'){
      for(let x=-5;x<=5;x++)for(let z=-5;z<=5;z++)box(grass,x*200,-.54,z*200,200,1,200);
    }else box(grass,0,-.51,0,260,1,260);
    if(stage==='drive'){
      // Uninterrupted braking lane for the longest acceleration and stop settings.
      box('stone',-50,-.5,0,14,1,760);
      for(let z=-114;z<=130;z++)for(let x=-26;x<=88;){
        const type=surface(x,z);let end=x+1;
        while(end<=89&&surface(end,z)===type)end++;
        if(type!==3)box(groundTypes[type],(end+x)/2,-.5,z+.5,end-x,1,1);
        x=end;
      }
      treeTrunks.forEach(([x,z],i)=>tree(x,z,i));
    }else box('stone',0,-.5,0,stage==='drift'?56:stage==='jump'?12:stage==='boost'?10:16,1,stage==='drift'?56:stage==='park'?20:224);
    function slope(x,z,len,angle){
      // Top surface from ground to two blocks, centred at z.
      box('stone',x,1-Math.cos(angle)*1.5,z-Math.sin(angle)*1.5,8,3,Math.hypot(len,2),angle);
    }
    if(stage==='drive'||stage==='jump')slope(stage==='drive'?-14:0,-20,4,Math.atan(.5));
    if(stage==='drive'){
      slope(14,-20,4,Math.atan(.5));box('stone',14,.99,-30,8,2,16);slope(14,-40,4,-Math.atan(.5));
    }
    function tree(x,z,i){
      const y=4+i%3;
      box('oak_log',x,y/2-.02,z,1,y,1);
      box('oak_leaves',x,y,z,5,2,5);box('oak_leaves',x,y+1.5,z,3,1,3);
    }
    if(stage!=='drive')for(let i=0;i<60;i++){
      const a=i*2.4,r=(stage==='drift'?36:22)+i%13;
      if(stage==='park'||stage==='drift')tree(Math.round(r*Math.sin(a)),Math.round(r*Math.cos(a)),i);
      else tree((i%2?-1:1)*(16+i%8),i*3-95,i);
    }
    for(const [name,b] of Object.entries(batches)){
      const g=new T.BufferGeometry();
      for(const [k,a,n] of [['position',b.pos,3],['uv',b.uv,2],['color',b.shade,3]])
        g.setAttribute(k,new T.Float32BufferAttribute(a,n));
      g.setIndex(b.idx);
      const mesh=new T.Mesh(g,basic({map:tex[name],color:color[name]||0xffffff,alphaTest:.5,vertexColors:true}));
      root.add(mesh);if(name==='stone')root.road=mesh;
    }
  }
  ['park','drive','drift','boost','jump'].forEach(make);
  for(let i=0;i<2;i++){
    const s=new T.Mesh(new T.PlaneGeometry(),basic({color:0x171913,opacity:.38,transparent:true,depthWrite:false}));
    world.add(s);shadows.push(s);
  }
}
function shadow(index,c,floor=0,pitch=0,roll=0){
  const s=shadows[index],p=c.root.position;
  s.visible=c.root.visible;
  s.position.set(p.x,floor+.025,p.z);
  s.rotation.set(pitch-Math.PI/2,c.root.rotation.y,0,'YXZ');
  s.rotateY(-roll);
  s.scale.set(c.truck?3.35:1.87,c.truck?10.65:3.88,1);
  s.material.opacity=.37/(1+Math.max(0,p.y-floor));
}
// Original environment textures, embedded verbatim from the 26.2 client jar.
images.rain='data:image/png;base64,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';
images.snow='data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAEAAAAEACAMAAAA0mIA0AAAABlBMVEUAAAD///+l2Z/dAAAAAXRSTlMAQObYZgAAAKhJREFUeNrt2kFuxCAQRcH/7n/prLLPCFkymaqtkSxB0w1t7wPtTGtnGnCoF27N1h7W4ZBq2w6GJMVtmypgzeD98ed4zE1hWmKIC7wqQ7a/yv6QPyylA43p4iOtZ6qU2sVFkksBVIB398VSD67p9jgx4yqPcBNu+CyA89WTEuRKIWJTbN6sL/xRq71Rti6gHN2uo8dbdVg6k4t/pXWhdeHSdfDOTPH/9QNqBACC+0wm/gAAAABJRU5ErkJggg==';
let night=false,lights=false,weather=0,stroke=0,period=0,skyTime=0;
const lighting={
  daylight:{value:new T.Vector3(1,1,1)},lampFlags:{value:0},
  driverLamp:{value:new T.Vector4()},otherLamp:{value:new T.Vector4()},
  trackWidth:{value:1},heights:{value:new T.Vector2()},signals:{value:new T.Vector2()}
};
// Evaluate both widening lobes at the centre of the receiver's block.
// The same light reaches every material, including vehicles and leaves.
function illuminate(material,owner=0){
  material.customProgramCacheKey=()=>'lamps'+owner;
  material.onBeforeCompile=shader=>{
    Object.assign(shader.uniforms,lighting);
    const shared='varying vec3 blockPos;\n'+(owner?'varying float lampType;\n':'');
    shader.vertexShader=shared+(owner?'attribute float lens;\n':'')+shader.vertexShader.replace('#include <begin_vertex>',
      '#include <begin_vertex>\nblockPos=(modelMatrix*vec4(position,1.)).xyz;'+(owner?'lampType=lens;':''));
    const code=`
      uniform vec3 daylight;
      uniform vec4 driverLamp,otherLamp;
      uniform vec2 heights,signals;
      uniform float lampFlags,trackWidth;
      float headlight(vec3 b,vec4 lamp,float level,float spacing){
        vec2 delta=b.xz-lamp.xy;
        float d=-dot(delta,lamp.zw);
        float x=abs(dot(delta,vec2(lamp.w,-lamp.z)))-spacing;
        float spread=1.5+.19*max(d,0.);
        float edge=abs(x)/spread;
        float vertical=abs(b.y-level);
        float power=16.-max(d-12.,0.)*.72-max(2.-d,0.)*1.3-max(-d,0.)*7.-max(0.,vertical-1.)*2.;
        power-=edge*edge*10.;
        return floor(clamp(power,0.,15.))/15.;
      }
    `;
    const mask=owner?`
      bool on=${owner===1?'mod(lampFlags,2.)>.5':'lampFlags>1.5'};
      vec3 bulb=vec3(0.);
      if(abs(lampType-1.)<.25 && on){
        if(diffuseColor.b>.48 && diffuseColor.g>.45)bulb=vec3(1.,.94,.72);
        else if(diffuseColor.r>.34 && diffuseColor.g<.45 && diffuseColor.b<.05)bulb=vec3(1.,.39,.04);
      }
      if(abs(lampType-3.)<.25 && on && diffuseColor.r>.34)bulb=vec3(1.,.46,.05);
      if(abs(lampType-2.)<.25){
        if(diffuseColor.r>.24 && diffuseColor.b<.035 && diffuseColor.g<.035)
          bulb=vec3(1.,.018,.009)*${owner===1?'(signals.x>.5?1.:(on?.52:0.))':'(on?.52:0.)'};
        if(diffuseColor.b>.60 && ${owner===1?'signals.y>.5':'false'})bulb=vec3(1.);
      }
    `:'';
    shader.fragmentShader=shared+code+shader.fragmentShader.replace('#include <color_fragment>',mask+`
      #include <color_fragment>
      vec3 b=floor(blockPos)+.5;
      float level=0.;
      if(mod(lampFlags,2.)>.5){
        level=headlight(b,driverLamp,heights.x,trackWidth);
        ${owner===1?'if(dot(blockPos.xz-driverLamp.xy,driverLamp.zw)>.63)level=0.;':''}
      }
      if(lampFlags>1.5)level=max(level,headlight(b,otherLamp,heights.y,1.));
      diffuseColor.rgb*=max(daylight,vec3(1.32,1.06,.69)*level);
      ${owner?'diffuseColor.rgb=max(diffuseColor.rgb,bulb);':''}
    `);
  };
}
let rainMesh,beams;
function installEnvironment(){
  stages[1].children.forEach(o=>illuminate(o.material));
  for(const c of [...cars,leader]){
    illuminate(c.mat,c===leader?2:1);
    if(c.truck)for(const blade of c.blades)illuminate(blade.material,1);
    c.arms.forEach(o=>illuminate(o.material));
  }
  for(const m of [seated,standing,...Object.values(frontRiders)])illuminate(m.material);
  const geo=new T.BufferGeometry(),index=[],pos=[],uv=[],colors=[];
  // One camera-facing quad per block column with stable per-column UV phase.
  for(let i=0;i<17*17;i++){
    const k=i*4;
    index.push(k,k+1,k+2,k+2,k+1,k+3);
    for(let j=0;j<4;j++){pos.push(0,0,0);uv.push(0,0);colors.push(1,1,1,1)}
  }
  for(const [key,data,n] of [['position',pos,3],['uv',uv,2],['color',colors,4]])
    geo.setAttribute(key,new T.Float32BufferAttribute(data,n).setUsage(T.DynamicDrawUsage));
  geo.setIndex(index);
  rainMesh=new T.Mesh(geo,basic({map:tex.rain,transparent:true,side:T.DoubleSide,depthWrite:false,vertexColors:true,fog:false}));
  rainMesh.material.forceSinglePass=true;rainMesh.frustumCulled=false;rainMesh.renderOrder=4;world.add(rainMesh);
  beams=[-1,1].map(sign=>{
    const material=new T.ShaderMaterial({
      transparent:true,depthWrite:false,blending:T.AdditiveBlending,side:T.DoubleSide,
      uniforms:{strength:{value:.05}},
      vertexShader:'varying vec2 v;void main(){v=uv;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}',
      fragmentShader:'varying vec2 v;uniform float strength;void main(){float k=max(0.,1.-abs(v.x-.5)*2.);gl_FragColor=vec4(1.,.85,.56,strength*k*k*pow(1.-v.y,1.6));}'
    });
    material.forceSinglePass=true;
    const g=new T.PlaneGeometry(1,1),a=g.attributes.position;
    for(let i=0;i<4;i++){
      const d=g.attributes.uv.getY(i);
      a.setXYZ(i,a.getX(i)*(.6+8*d),-.66*d,-22*d);
    }
    const groupBeam=group();
    for(const angle of [0,Math.PI/2]){
      const strip=new T.Mesh(g,material);strip.rotation.z=angle;groupBeam.add(strip);
    }
    world.add(groupBeam);return {groupBeam,material,sign};
  });
}
function precipitation(){
  const snow=weather===2,storm=weather===3,p=camera.position;
  const {position,uv,color}=rainMesh.geometry.attributes;
  const f=camera.getWorldDirection(V()),protect=truck||car.j===1;
  const inv=car.body.matrixWorld.clone().invert(),local=V();
  let count=0;
  for(let i=-8;i<=8;i++)for(let j=-8;j<=8;j++){
    const X=Math.floor(p.x)+i+.5,Z=Math.floor(p.z)+j+.5;
    const dx=X-p.x,dz=Z-p.z,r=Math.hypot(dx,dz);
    if(r>8.4||r<.85||dx*f.x+dz*f.z<-.55)continue;
    let low=height(X,Z);
    if(protect){
      local.set(X,p.y,Z).applyMatrix4(inv);
      if(Math.abs(local.x)<(truck?2.25:1.34)&&local.z>(truck?-5:-.85)&&local.z<(truck?-1.6:2.3))
        low=car.body.localToWorld(V(local.x,truck?3.85:2,local.z)).y;
    }
    const seed=Math.sin(X*341+Z*173)*1975,shift=seed%1;
    const scroll=shift+skyTime*(snow?.48:(storm?6.4:4.2)+shift*.6);
    const alpha=(1-r*r/72)*(storm?.9:snow?.68:.59);
    const light=night?(snow?.56:.72):1;
    for(let k=0;k<4;k++){
      const y=k<2?low:p.y+8,t=(k%2-.5)/r;
      position.setXYZ(count,X-dz*t,y,Z+dx*t);
      uv.setXY(count,k%2+(snow?Math.sin(shift*8+skyTime)*.3:0),y*.25+scroll);
      color.setXYZW(count,light,light,light,alpha);count++;
    }
  }
  rainMesh.geometry.setDrawRange(0,count*1.5);
  position.needsUpdate=uv.needsUpdate=color.needsUpdate=true;
  rainMesh.material.map=snow?tex.snow:tex.rain;
}
function environment(delta){
  const drive=scene===1,dark=drive&&night,wet=drive&&weather,on=drive&&lights;
  const sky=dark?(wet?0x0b101e:0x101932):wet?[0,0x737f90,0x969fad,0x434e60][weather]:0xaccff5;
  world.background.setHex(sky);world.fog.color.setHex(dark?0x101832:wet?sky:0xcee3fb);
  world.fog.far=wet?60:92;
  lighting.daylight.value.setScalar(wet?[1,.56,.72,.32][weather]:1);
  if(dark)lighting.daylight.value.set(.047,.061,.129);
  lighting.trackWidth.value=truck?1.24:.95;
  lighting.lampFlags.value=+on+2*dark;
  lighting.signals.value.set(drive&&state.braking?1:0,drive&&state.speed<0?1:0);
  rainMesh.visible=!!wet;
  if(!drive)stroke=period=0;
  if(wet||period){
    const duration=[0,1.1,1.8,.7][weather];
    if(wet)period=duration;
    stroke+=delta/period;
    if(stroke>=1-1e-8){stroke=wet?Math.max(0,stroke-1):0;if(!wet)period=0}
  }
  car.wipe(.5-.5*Math.cos(tau*stroke));leader.wipe(.5-.5*Math.cos(tau*stroke));
  for(const beam of beams)beam.groupBeam.visible=on&&!!pick[1][2];
  if(!drive)return;
  skyTime+=delta;
  const front=(c,u)=>{
    const p=c.body.localToWorld(c.truck?V(0,1.36,-4.53):V(0,1.02,c.j?-1.7:-1.88));
    u.value.set(p.x,p.z,Math.sin(c.root.rotation.y),Math.cos(c.root.rotation.y));
    return p;
  };
  const p=front(car,lighting.driverLamp),q=front(leader,lighting.otherLamp);
  lighting.heights.value.set(p.y,q.y);
  if(wet)precipitation();
  for(const {groupBeam,material,sign} of beams)if(groupBeam.visible){
    groupBeam.rotation.set(car.rig.rotation.x,car.root.rotation.y,0,'YXZ');
    groupBeam.position.copy(p).add(V(sign*(truck?1.18:.91),0,0).applyQuaternion(groupBeam.quaternion));
    material.uniforms.strength.value=weather||state.drift||surface(p.x,p.z)===1?.115:.064;
  }
}