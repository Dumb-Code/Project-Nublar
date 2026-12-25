'use strict';
const [images,models]=DATA, tex={}, pic={}, V=(...a)=>new T.Vector3(...a), rad=Math.PI/180, tau=Math.PI*2;
const clamp=(v,a=0,b=1)=>Math.min(b,Math.max(a,v)), mix=(a,b,t)=>a+(b-a)*t;
const group=()=>new T.Group(), basic=opts=>new T.MeshBasicMaterial(opts);
function texture(img,repeat=false){
  const t=new T.Texture(img);
  t.colorSpace=T.SRGBColorSpace;
  t.magFilter=t.minFilter=T.NearestFilter;
  t.generateMipmaps=false;
  if(repeat) t.wrapS=t.wrapT=T.RepeatWrapping;
  t.needsUpdate=true;
  return t;
}
async function loadImages(){
  await Promise.all(Object.entries(images).map(async ([key,url])=>{
    const im=pic[key]=new Image(); im.src=url; await im.decode();
    tex[key]=texture(im,true);
  }));
}
// BoxGeometry's face order is east, west, up, down, south, north.
// Bake the element first, then each ancestor, keeping wheel transforms independent.
function bake(cubes,size,pivot=V()){
  const pos=[],colors=[],uvs=[],indices=[];
  const lenses=[];
  for(const [,lo,hi,faces,transforms,lens] of cubes){
    for(let i=0;i<24;i++)lenses.push(lens||0);
    const dims=V(...hi).sub(V(...lo)),center=V(...lo).addScaledVector(dims,.5);
    const g=new T.BoxGeometry(...dims.toArray()).translate(...center.toArray());
    for(const [o,r] of transforms) if(r.some(Boolean)){
      g.translate(...o.map(a=>-a));
      g.applyMatrix4(new T.Matrix4().makeRotationFromEuler(new T.Euler(...r.map(a=>a*rad),'ZYX')));
      g.translate(...o);
    }
    g.scale(1/16,1/16,1/16).translate(-pivot.x,-pivot.y,-pivot.z);
    const start=pos.length/3;
    pos.push(...g.attributes.position.array);
    faces.forEach((face,k)=>{
      const [u,v,U,W]=(face||[0,0,0,0]).map(a=>a/size);
      uvs.push(u,1-v,U,1-v,u,1-W,U,1-W);
      const n=V().fromBufferAttribute(g.attributes.normal,k*4);
      const light=.6*n.x**2+.8*n.z**2+(n.y>0?1:.5)*n.y**2;
      for(let i=0;i<12;i++) colors.push(light);
      if(face) for(let i=0;i<6;i++)indices.push(start+g.index.array[k*6+i]);
    });
    g.dispose();
  }
  const g=new T.BufferGeometry();
  for(const [name,data,n] of [['position',pos,3],['color',colors,3],['uv',uvs,2]])
    g.setAttribute(name,new T.Float32BufferAttribute(data,n));
  g.setAttribute('lens',new T.Float32BufferAttribute(lenses,1));
  return g.setIndex(indices);
}
const paintNames='White Orange Magenta Light-Blue Yellow Lime Pink Gray Light-Gray Cyan Purple Blue Brown Green Red Black'.split(' ').map(n=>n.replace('-',' '));
const dyes=[16383998,16351261,13061821,3847130,16701501,8439583,15961002,4673362,10329495,1481884,8991416,3949738,8606770,6192150,11546150,1908001];
// Keep the artist's actual edges for contact at the crest. Four vertices
// per face in BoxGeometry, with neighbours given by toggling bit 0 or 1.
function contactShape(mesh){
  const pos=mesh.geometry.attributes.position, ids=[],unique=new Map(),edges=[],seen=new Set();
  for(let i=0;i<pos.count;i++){
    const v=V().fromBufferAttribute(pos,i),key=v.toArray().join();
    if(!unique.has(key))unique.set(key,{id:unique.size,v});
    ids.push(unique.get(key).id);
  }
  for(let i=0;i<ids.length;i++)for(const bit of [1,2]){
    const a=ids[i],b=ids[i^bit],id=a*unique.size+b;
    if(a<b&&!seen.has(id)){edges.push(a,b);seen.add(id)}
  }
  mesh.points=[...unique.values()].map(p=>p.v);
  mesh.vertices=mesh.points.map(()=>V());
  mesh.edges=edges;
}
function vehicle(j){
  const [size,cubes,mask64]=models[j], truck=j===3,root=group(),body=group(),rig=group();
  const scale=truck?1:1.4, sprung=group(),frame=group(),pivotY=truck?1.8:1;
  root.scale.setScalar(scale);
  root.add(rig);rig.add(sprung,frame);sprung.add(body);
  rig.position.y=pivotY;body.position.y=frame.position.y=-pivotY;
  const mat=basic({map:tex['car'+j],alphaTest:.5,vertexColors:true});
  const ghost=mat.clone();ghost.transparent=true;ghost.opacity=.34;ghost.alphaTest=.01;ghost.depthWrite=false;
  function part(id,pivot=V()){
    const mesh=new T.Mesh(bake(cubes.filter(c=>c[0]===id),size,pivot),mat);
    mesh.position.copy(pivot); body.add(mesh); return mesh;
  }
  // Assign a lens category only to cubes containing a lamp. The shader
  // tests the original sampled texel as well, excluding housings and paint.
  for(const i of truck?[42,49]:[22,45,48,...(j===0?[101,102,103,104]:j===1?[92,93,94,95]:[])])cubes[i][5]=1;
  for(const i of truck?[112]:[[107,111],[98,102],[90,94]][j])cubes[i][5]=2;
  if(truck)for(const i of [11,47,48])cubes[i][5]=3;
  for(const i of truck?[158,159]:[[121],[111],[103]][j])cubes[i][0]='backrest';
  const backrest=part('backrest');
  const axis=V(0,0,1).applyAxisAngle(V(1,0,0),(truck?20.5:27)*rad);
  const blades=(truck?[104,106]:[[131,132],[121,122],[113,114]][j]).map((i,index)=>{
    const cube=cubes[i];cube[0]='blade'+index;
    const [o,angles]=cube[4][0],pivot=V(...o);
    if(truck){
      // The arm hangs from the top outer corner of the pane and carries the
      // blade on its lower end. Both swing together about that corner.
      const holder=cubes[i-1],[o2,turn]=holder[4][0],along=new T.Euler(...turn.map(v=>v*rad),'ZYX');
      const end=k=>V((holder[1][0]+holder[2][0])/2,holder[k][1],(holder[1][2]+holder[2][2])/2).sub(V(...o2)).applyEuler(along).add(V(...o2)).multiplyScalar(1/16);
      const top=end(2),joint=end(1);
      holder[0]='arm'+index;cube[0]='blade'+index;
      const arm=part(holder[0],top),wiper=part(cube[0],joint);
      arm.position.addScaledVector(axis,-.24/16);
      arm.material=mat.clone();arm.material.side=T.DoubleSide;wiper.material=arm.material;
      arm.add(wiper);wiper.position.copy(joint).sub(top).addScaledVector(axis,.06/16);
      wiper.arm=arm;wiper.sweep=(index?1:-1)*64*rad;
      return wiper;
    }
    const blade=part(cube[0],pivot.multiplyScalar(1/16));
    // Clear the raised lower rail by a fraction of a model pixel.
    blade.position.addScaledVector(axis,-.12/16);
    blade.sweep=104*rad;
    return blade;
  });
  function wipe(f){
    for(const blade of blades){
      (blade.arm||blade).quaternion.setFromAxisAngle(axis,blade.sweep*f);
      // The blade tips on its joint in the middle of the stroke, where the arm hangs lowest.
      if(blade.arm)blade.quaternion.setFromAxisAngle(axis,Math.sign(blade.sweep)*34*rad*Math.sin(Math.PI*Math.max(0,f)**.8));
    }
  }
  // Keep the column fixed. Use the artist's rim and spokes as a rotating group.
  const rim=truck?cubes.slice(162,173):[cubes[[130,120,112][j]]];
  for(const cube of rim)cube[0]='rim';
  const hub=truck?V(-11,44,-56.5):V(-6.5,j===1?19.954:20.204,j?.188:-2.812);
  const wheel=part('rim',hub.multiplyScalar(1/16));
  const arms=[-1,1].map(side=>{
    const arm=player(false,0,side);body.add(arm);arm.visible=false;return arm;
  });
  function hands(show){
    arms.forEach((arm,i)=>{
      arm.visible=show;if(!show)return;
      const sign=i?1:-1;
      const shoulder=V(-.69+sign*.35,2.39,-3.11);
      if(!truck)shoulder.set(-.40625+sign*.255,j===1?.955:.97,j?.36:.17);
      // The rim slides through the hands, so both stay in sight in a curve.
      const grip=V(sign*(truck?.193:.121),truck?.111:.070,.026).applyAxisAngle(V(0,0,1),clamp(wheel.rotation.z*.2,-24*rad,24*rad)).add(hub);
      const v=grip.sub(shoulder);
      arm.position.copy(shoulder);arm.scale.set(.56/scale,v.length()/.75,.56/scale);
      arm.quaternion.setFromUnitVectors(V(0,-1,0),v.normalize());
    });
  }
  const shell=part('body');
  contactShape(shell);
  shell.geometry.computeBoundingBox();
  const base=shell.geometry.boundingBox.min.y*scale;
  const seat=part('seat'),wheels=[];
  const axles=truck?[-42.5,45.5,74.5,74.5,45.5,-42.5]:[-22.08,16.42,-22.08,16.42];
  axles.forEach((z,i)=>wheels.push(part('w'+i,V((i<axles.length/2?-1:1)*(truck?22:12.36),
    truck?10.5:j===1?6.25:6.5,z+(j&& !truck?3:0)).multiplyScalar(1/16))));
  for(const w of wheels){
    frame.add(w);
    w.rest=w.position.clone();
    w.geometry.computeBoundingBox();
    w.radius=-w.geometry.boundingBox.min.y*scale;
    contactShape(w);
    w.envelope=scale*Math.max(...w.points.map(v=>Math.hypot(v.y,v.z)));
  }
  const riders=group();body.add(riders);riders.scale.setScalar(1/scale);
  const sheet=document.createElement('canvas');sheet.width=sheet.height=512;
  const ctx=sheet.getContext('2d',{willReadFrequently:true}),map=texture(sheet),mask=atob(mask64);
  function dye(color,mode,stripe=-1){
    mat.map=tex['car'+j];
    if(truck?!mode||color<0:color<0&&stripe<0)return;
    ctx.drawImage(pic['car'+j],0,0);
    const pixels=ctx.getImageData(0,0,512,512),d=pixels.data;
    const palette=[color,truck?color:stripe].map(id=>id<0?null:[16,8,0].map(k=>dyes[id]>>k&255));
    for(let i=0;i<mask.length;i++){
      const kind=mask.charCodeAt(i);
      const rgb=palette[kind-1];if(!rgb||truck&&mode===2&&kind!==2)continue;
      const q=4*i, shade=truck?d[q+1]/72:kind===1?(d[q]+d[q+1]+d[q+2])/483:d[q]/158;
      // Reserve highlight room for the brightest pixel, even for white dye.
      const brightest=truck?105/72:kind===1?578/483:188/158;
      const room=(249-(brightest-1)*18)/(Math.max(...rgb)*brightest);
      const factor=Math.min(1,room);
      for(let k=0;k<3;k++) d[q+k]=rgb[k]*factor*shade+(shade-1)*18;
    }
    ctx.putImageData(pixels,0,0);map.needsUpdate=true;mat.map=map;
  }
  // Leave space for the full compression stroke above the swept tyres.
  const travel=truck?[.09,.223,.321]:[.065,.17,.264];
  return {root,rig,scale,shell,wheel,hands,arms,blades,backrest,wipe,get stroke(){return travel[pick[1][1]]},
    get preload(){return this.stroke+(truck?.065:-.021)},sprung,frame,base,pivotY,body,seat,wheels,riders,mat,ghost,dye,j,truck,
    spin(distance,angle=0,rearDistance=distance,lock=angle/.59){
      wheel.rotation.z=lock*200*rad;
      wheels.forEach(w=>w.rotation.set(-(w.rest.z<0?distance:rearDistance)/(scale*(truck?.66:.39)),w.position.z<0?angle:0,0,'YXZ'));
    }};
}
// 26.2 HumanoidModel and wide PlayerModel layers, reflected from model-down to world-up.
// In vanilla model space the right arm is at -5. Here the rider looks toward -Z.
function player(sitting,outside=0,arm=0){
  const parts=[];
  function layer(u,v,x,y,z,w,h,d,origin,rotation=[0,0,0],grow=0){
    const a=u+d,b=a+w,c=b+d,t=v+d;
    const faces=[[u,t,a,t+h],[b,t,c,t+h],[b,t,a,v],[b+w,v,b,t],[c,t,c+w,t+h],[a,t,b,t+h]];
    parts.push(['',[-x-w-grow,12-y-h-grow,z-grow],[-x+grow,12-y+grow,z+d+grow],faces,[[origin,rotation]]]);
  }
  for(let outer=0;outer<=1;outer++){
    const g=outer*.25;
    layer(32*outer,0,-4,-8,-4,8,8,8,[0,12,0],undefined,2*g);
    layer(16,16+16*outer,-4,0,-2,8,12,4,[0,12,0],undefined,g);
    for(let sign of [-1,1]){
      const left=sign<0;
      layer(left?32+16*outer:40,left?48:16+16*outer,left?4:-8,0,-2,4,12,4,[sign*5,10,0],[sitting?36:0,0,sign===outside?-sign*26:0],g);
      layer(left?16-16*outer:0,left?48:16+16*outer,-sign*1.9-2,12,-2,4,12,4,[sign*1.9,0,0],
        sitting?[81,-sign*(sign===outside?8:18),sign*4.5]:[0,0,0],g);
    }
  }
  if(arm){
    const i=arm<0?2:4;
    const layers=[parts[i],parts[i+6]];
    parts.length=0;
    for(const cube of layers){
      for(const p of [cube[1],cube[2]]){p[0]-=arm*6;p[1]-=12}
      parts.push(cube);
    }
  }
  const p=new T.Mesh(bake(parts,64),basic({map:tex.steve,alphaTest:.5,vertexColors:true}));
  p.scale.setScalar(.9375);return p;
}
let seated,standing;
const frontRiders={};
function passengers(car,count,deck,first){
  const {riders,truck,j}=car;riders.clear();
  let eye;
  function add(x,y,z,angle=0,stand=false){
    const side=Math.sign(x);
    const p=(!truck&&side?(frontRiders[side]??=player(true,side)):stand?standing:seated).clone();
    x*=car.scale;y*=car.scale;z*=car.scale;
    p.position.set(x,y+(stand?.703125:.1),z);p.rotation.y=angle;
    if(!eye) eye=V(x,y+1.02,z);
    if(!first||riders.children.length)p.visible=true;else p.visible=false;
    riders.add(p);
  }
  for(let i=0;i<count;i++){
    if(truck)add(i?.69:-.69,2.06,-3.16);
    else if(i===2)add(0,j===1?15.75/16:1,j?1.19:1);
    else add(i?6.5/16:-6.5/16,j===1?12.75/16:13/16,j?.31:.13);
  }
  if(truck&&deck){add(-.64,1.94,-.2,.4,true);add(.56,1.94,5.42,-.4,true)}
  return eye;
}