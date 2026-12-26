'use strict';
// Real cubes, real textures. The cube baker follows docs/mockups/f4.3/vehicles/src/model.js.
const V=(...a)=>new T.Vector3(...a), rad=Math.PI/180, tau=Math.PI*2, clamp=(v,a=0,b=1)=>Math.min(b,Math.max(a,v)), mix=(a,b,t)=>a+(b-a)*t;
const pic={}, tex={}, glassy={};
async function loadImages(){
  await Promise.all(Object.entries(BAKED.images).map(async([key,url])=>{
    const im=pic[key]=new Image(); im.src=url; await im.decode();
    const t=tex[key]=new T.Texture(im);
    t.colorSpace=T.SRGBColorSpace; t.magFilter=t.minFilter=T.NearestFilter; t.generateMipmaps=false;
    t.wrapS=t.wrapT=T.RepeatWrapping; t.needsUpdate=true;
    if(/:/.test(key)){
      const c=document.createElement('canvas'); c.width=im.width; c.height=im.height;
      const g=c.getContext('2d'); g.drawImage(im,0,0);
      glassy[key]=g.getImageData(0,0,im.width,im.height).data.some((a,i)=>i%4===3&&a>8&&a<247);
    }
  }));
  for(const k of ['grass','dirt','stone']){ tex[k].generateMipmaps=true; tex[k].minFilter=T.NearestMipmapLinearFilter; }
}
// One light rule for everything in the world: day, night, the flashlight cone and the night-vision scope.
const light={uDark:{value:0},uTorch:{value:0},uTorchPos:{value:V()},uTorchDir:{value:V(0,0,-1)},uNight:{value:0},uFlash:{value:0},uFlashPos:{value:V()},uFlashCol:{value:new T.Color(1,.8,.5)}};
function lit(opts){
  const m=new T.MeshBasicMaterial(opts);
  m.onBeforeCompile=s=>{
    Object.assign(s.uniforms,light);
    s.vertexShader=s.vertexShader.replace('#include <common>','#include <common>\nvarying vec3 vSeen;')
      .replace('#include <fog_vertex>','#include <fog_vertex>\nvSeen=mvPosition.xyz;');
    s.fragmentShader=s.fragmentShader.replace('#include <common>',`#include <common>
      varying vec3 vSeen; uniform float uDark,uTorch,uNight,uFlash; uniform vec3 uTorchPos,uTorchDir,uFlashPos,uFlashCol;`)
      .replace('#include <opaque_fragment>',`
        float lamp=1.-.86*uDark; vec3 ray=vSeen-uTorchPos; float far=length(ray);
        float cone=smoothstep(.955,.975,dot(ray/max(far,.001),uTorchDir))*(1.-smoothstep(18.,24.,far));
        lamp=max(lamp,cone*uTorch);
        if(uNight>.5){ float d=length(vSeen); lamp=1.-smoothstep(44.,56.,d);
          outgoingLight=vec3(.25,1.,.38)*(.12+dot(outgoingLight,vec3(.3,.6,.1))*1.15); }
        vec3 shot=outgoingLight*uFlashCol*uFlash/(1.+pow(length(vSeen-uFlashPos),2.)*.22);   // the short light of a shot
        outgoingLight=outgoingLight*lamp+shot;
        #include <opaque_fragment>`);
  };
  m.customProgramCacheKey=()=>'nublar-lit';
  return m;
}
function shape(cubes,which,unit=1/16,pivot=V()){
  const pos=[],shade=[],uvs=[],index=[];
  for(const [lo,hi,faces,turns] of cubes){
    if(!faces.some(f=>f&&f[0]===which)) continue;
    const g=new T.BoxGeometry(hi[0]-lo[0],hi[1]-lo[1],hi[2]-lo[2]).translate((lo[0]+hi[0])/2,(lo[1]+hi[1])/2,(lo[2]+hi[2])/2);
    turnBy(g,turns);
    g.translate(-pivot.x,-pivot.y,-pivot.z).scale(unit,unit,unit);
    const p=g.attributes.position, n=g.attributes.normal, start=pos.length/3;
    pos.push(...p.array);
    faces.forEach((f,k)=>{
      const [,u,v,U,W,turn]=f||[0,0,0,0,0,0];
      // corners of BoxGeometry: top left, top right, bottom left, bottom right
      const corner=[[u,v],[U,v],[U,W],[u,W]], at=[0,1,3,2];
      for(const i of at){ const [a,b]=corner[(i+4-(turn||0))%4]; uvs.push(a,1-b); }
      const N=V().fromBufferAttribute(n,k*4), l=.6*N.x**2+.8*N.z**2+(N.y>0?1:.5)*N.y**2;
      for(let i=0;i<12;i++) shade.push(l);
      if(f&&f[0]===which) for(let i=0;i<6;i++) index.push(start+g.index.array[k*6+i]);
    });
    g.dispose();
  }
  const g=new T.BufferGeometry();
  g.setAttribute('position',new T.Float32BufferAttribute(pos,3));
  g.setAttribute('color',new T.Float32BufferAttribute(shade,3));
  g.setAttribute('uv',new T.Float32BufferAttribute(uvs,2));
  g.setIndex(index); g.computeBoundingSphere(); g.computeBoundingBox();
  return g;
}
function turnBy(g,turns){
  for(const [o,r] of turns){
    g.translate(-o[0],-o[1],-o[2]);
    g.applyMatrix4(new T.Matrix4().makeRotationFromEuler(new T.Euler(r[0]*rad,r[1]*rad,r[2]*rad,'ZYX')));
    g.translate(...o);
  }
}
const mats={};
function material(key){
  return mats[key]??=lit({map:tex[key],vertexColors:true,alphaTest:glassy[key]?.02:.5,transparent:!!glassy[key],side:T.DoubleSide});
}
// Returns a group with one child group for each named group of the source file.
function build(src,{pivots={},unit=1/16,taken}={}){
  const root=new T.Group(); root.parts={};
  for(const [name,shown,all] of src.parts){
    const out=taken?.(name), cubes=out?.size?all.filter((_,i)=>!out.has(i)):all;
    const part=new T.Group(), pivot=pivots[name]||V(); part.name=name; part.inFile=shown;
    part.position.copy(pivot).multiplyScalar(unit);
    for(const which of new Set(cubes.flatMap(c=>c[2].filter(Boolean).map(f=>f[0]))))
      part.add(new T.Mesh(shape(cubes,which,unit,pivot),material(src.tex[which])));
    root.add(part); root.parts[name]=part;
  }
  return root;
}
function boundsOf(src,names){
  const box=new T.Box3();
  for(const [name,,cubes] of src.parts) if(!names||names.includes(name)) for(const which of new Set(cubes.flatMap(c=>c[2].filter(Boolean).map(f=>f[0])))){
    const g=shape(cubes,which,1); box.union(g.boundingBox); g.dispose();
  }
  return box;
}
// ---- Steve: 26.2 HumanoidModel with the wide PlayerModel layers, model-down turned to world-up. Faces -Z.
function skinCube(u,v,x,y,z,w,h,d,grow,W,H,mirror){
  const a=u+d,b=a+w,c=b+d,t=v+d;
  let f=[[u,t,a,t+h],[b,t,c,t+h],[b,t,a,v],[b+w,v,b,t],[c,t,c+w,t+h],[a,t,b,t+h]];
  if(mirror){ f=f.map(q=>[q[2],q[1],q[0],q[3]]); [f[0],f[1]]=[f[1],f[0]]; }
  return [[-x-w-grow,-y-h-grow,z-grow],[-x+grow,-y+grow,z+d+grow],f.map(q=>[0,q[0]/W,q[1]/H,q[2]/W,q[3]/H,0]),[]];
}
const LIMBS={ // pivot (blocks/16, world up, feet at 0), boxes [u,v,x,y,z,w,h,d,outer-u,outer-v]
  head:[[0,24,0],[0,0,-4,-8,-4,8,8,8],[32,0]], body:[[0,24,0],[16,16,-4,0,-2,8,12,4],[16,32]],
  armR:[[5,22,0],[40,16,-3,-2,-2,4,12,4],[40,32]], armL:[[-5,22,0],[32,48,-1,-2,-2,4,12,4],[48,48]],
  legR:[[1.9,12,0],[0,16,-2,0,-2,4,12,4],[0,32]], legL:[[-1.9,12,0],[16,48,-2,0,-2,4,12,4],[0,48]] };
const ARMOUR={head:[[0,0],1,0],body:[[16,16],1,.5],armR:[[40,16],1,0],armL:[[40,16],1,0,1],legR:[[0,16],1,.5],legL:[[0,16],1,.5,1]};
function steve(armour){
  const root=new T.Group(), skin=new T.Group(); root.add(skin); skin.scale.setScalar(.9375/16); root.limbs={};
  for(const [name,[pivot,b,outer]] of Object.entries(LIMBS)){
    const limb=new T.Group(); limb.position.set(...pivot); limb.rotation.order='ZYX';
    const [u,v,...box]=b;
    limb.add(new T.Mesh(shape([skinCube(u,v,...box,0,64,64),skinCube(...outer,...box,name==='head'?.5:.25,64,64)],0,1),material('steve')));
    if(armour){
      const [[au,av],,inner,mirror]=ARMOUR[name];
      const plate=(k,grow)=>limb.add(new T.Mesh(shape([skinCube(au,av,...box,grow,64,32,mirror)],0,1),material('armour_'+armour+'_'+k)));
      plate(1,name.startsWith('leg')?1:1); if(inner&&name!=='armR') plate(2,.5);
    }
    skin.add(limb); root.limbs[name]=limb;
  }
  return root;
}
// Guns seen by an agent as "no file": a plain grey box with a label, clearly not art.
function label(text,{color='#ffffff',back='rgba(20,22,25,.82)',size=48,w=512}={}){
  const c=document.createElement('canvas'), g=c.getContext('2d'); c.width=w; c.height=96;
  g.font=`600 ${size}px system-ui,sans-serif`; let s=size;
  while(g.measureText(text).width>w-28&&s>10) g.font=`600 ${--s}px system-ui,sans-serif`;
  g.fillStyle=back; g.fillRect(0,0,w,96); g.fillStyle=color; g.textAlign='center'; g.textBaseline='middle'; g.fillText(text,w/2,50);
  const t=new T.CanvasTexture(c); t.colorSpace=T.SRGBColorSpace; return t;
}
