// Helpers for the live Blockbench app (project open in Animate mode), sent through the blockbench MCP tool risky_eval.
// Load: send this file's text once per Blockbench session (strip these comment lines: risky_eval refuses comments).
// What each helper does, its settings and its limits: tools/anim-clip/README.md.
window.__camSave = function(p) {
  const snap = c => ({
    pos: c.position.clone(), quat: c.quaternion.clone(), up: c.up.clone(), zoom: c.zoom, left: c.left, right: c.right, top: c.top, bottom: c.bottom, fov: c.fov, aspect: c.aspect
  });
  return {
    p: p, tgt: p.controls.target.clone(), ortho: snap(p.camOrtho), pers: snap(p.camPers), time: Timeline.time
  };
};
window.__camRestore = function(s) {
  const put = (c, v) => {
    c.position.copy(v.pos);
    c.quaternion.copy(v.quat);
    c.up.copy(v.up);
    c.zoom = v.zoom;
    if (c.isOrthographicCamera) {
      c.left = v.left;
      c.right = v.right;
      c.top = v.top;
      c.bottom = v.bottom;
    }
    else {
      c.fov = v.fov;
      c.aspect = v.aspect;
    }
    c.updateProjectionMatrix();
    c.updateMatrixWorld(true);
  };
  put(s.p.camOrtho, s.ortho);
  put(s.p.camPers, s.pers);
  s.p.controls.target.copy(s.tgt);
  s.p.resize && s.p.resize();
  Timeline.setTime(s.time);
  Animator.preview();
  s.p.render && s.p.render();
};
window.__look = function(outPath, views, opts) {
  opts = opts || {
  };
  const p = Preview.selected || main_preview;
  const W = opts.w || 640, H = opts.h || 420;
  const saved = window.__camSave(p);
  const fs = require('fs');
  const cols = opts.cols || 2;
  const rows = Math.ceil(views.length / cols);
  const out = document.createElement('canvas');
  out.width = W*cols;
  out.height = H*rows;
  const ctx = out.getContext('2d');
  ctx.fillStyle = '#8fb3d9';
  ctx.fillRect(0,0,out.width,out.height);
  const r = p.renderer;
  const oldSize = new THREE.Vector2();
  r.getSize(oldSize);
  const oldPR = r.getPixelRatio();
  r.setPixelRatio(1);
  r.setSize(W, H, false);
  try {
  views.forEach((v, i) => { const cam = v.persp ? p.camPers : p.camOrtho; if (v.persp) { cam.aspect = W/H; cam.fov = v.fov || 40; } else { const z = v.zoom || 1; const hh = (v.span || 60); cam.left = -hh*W/H; cam.right = hh*W/H; cam.top = hh; cam.bottom = -hh; cam.zoom = z; } cam.position.set(v.pos[0], v.pos[1], v.pos[2]); cam.up.set(0,1,0); cam.lookAt(new THREE.Vector3(v.tgt[0], v.tgt[1], v.tgt[2])); cam.updateProjectionMatrix(); cam.updateMatrixWorld(true); r.setClearColor(0x8fb3d9, 1); r.render(scene, cam); ctx.drawImage(r.domElement, 0, 0, r.domElement.width, r.domElement.height, (i%cols)*W, Math.floor(i/cols)*H, W, H); ctx.fillStyle = '#000'; ctx.font = '16px sans-serif'; ctx.fillText(v.name || '', (i%cols)*W + 8, Math.floor(i/cols)*H + 20); });
  }
  finally {
    r.setPixelRatio(oldPR);
    r.setSize(oldSize.x, oldSize.y, false);
    window.__camRestore(saved);
  }
  const data = out.toDataURL('image/png').replace(/^data:image\/png;base64,/, '');
  fs.writeFileSync(outPath, Buffer.from(data, 'base64'));
  return outPath;
};
window.__key = function(animName, t, pose, interp) {
  const a = Animation.all.find(x => x.name === animName);
  const res = [];
  for (const bone in pose) {
    const g = Group.all.find(x => x.name === bone);
    if (!g) {
      res.push('NO BONE ' + bone);
      continue;
    }
    const ba = a.getBoneAnimator(g);
    for (const ch of ['rotation','position']) {
      const v = ch === 'rotation' ? pose[bone].r : pose[bone].p;
      if (!v) continue;
      let kf = ba[ch].find(k => Math.abs(k.time - t) < 1e-4);
      if (!kf) {
        kf = ba.createKeyframe({x: v[0], y: v[1], z: v[2]}, t, ch, false, false);
      }
      else {
        kf.set('x', v[0]);
        kf.set('y', v[1]);
        kf.set('z', v[2]);
      }
      kf.interpolation = interp || 'catmullrom';
    }
  }
  return res;
};
window.__show = function(animName, t, outPath, viewNames, opts) {
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const saved = window.__camSave(Preview.selected || main_preview);
  try {
    Timeline.setTime(t);
    Animator.preview();
    const V = window.__V;
    return window.__look(outPath, viewNames.map(n => Object.assign({}, V[n], {name: n + ' t=' + t})), opts);
  }
  finally {
    window.__camRestore(saved);
  }
};
window.__shots = function(animName, pairs, outPath, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const p = Preview.selected || main_preview;
  const saved = window.__camSave(p);
  const W = opts.w || 640, H = opts.h || 420, cols = opts.cols || 2;
  const rows = Math.ceil(pairs.length / cols);
  const out = document.createElement('canvas');
  out.width = W*cols;
  out.height = H*rows;
  const ctx = out.getContext('2d');
  const r = p.renderer;
  const oldSize = new THREE.Vector2();
  r.getSize(oldSize);
  const oldPR = r.getPixelRatio();
  r.setPixelRatio(1);
  r.setSize(W, H, false);
  try {
  pairs.forEach((pr, i) => { const t = pr[0], v = window.__V[pr[1]]; Timeline.setTime(t); Animator.preview(); scene.updateMatrixWorld(true); const cam = p.camOrtho; const hh = v.span || 40; cam.left = -hh*W/H; cam.right = hh*W/H; cam.top = hh; cam.bottom = -hh; cam.zoom = 1; cam.position.set(v.pos[0], v.pos[1], v.pos[2]); cam.up.set(0,1,0); cam.lookAt(new THREE.Vector3(v.tgt[0], v.tgt[1], v.tgt[2])); cam.updateProjectionMatrix(); cam.updateMatrixWorld(true); r.setClearColor(0x8fb3d9, 1); r.render(scene, cam); ctx.drawImage(r.domElement, 0, 0, r.domElement.width, r.domElement.height, (i%cols)*W, Math.floor(i/cols)*H, W, H); ctx.fillStyle = '#000'; ctx.font = '15px sans-serif'; ctx.fillText(pr[1] + '  t=' + t, (i%cols)*W + 8, Math.floor(i/cols)*H + 18); });
  }
  finally {
    r.setPixelRatio(oldPR);
    r.setSize(oldSize.x, oldSize.y, false);
    window.__camRestore(saved);
  }
  require('fs').writeFileSync(outPath, Buffer.from(out.toDataURL('image/png').replace(/^data:image\/png;base64,/, ''), 'base64'));
  return outPath;
};
window.__colorShots = function(anim, pairs, out, opts) {
  const saved = [];
  Cube.all.forEach(c => { const m = c.mesh; saved.push([m, m.material]); const col = window.__pal[c.parent && c.parent.name]; m.material = new THREE.MeshBasicMaterial({color: col !== undefined ? col : 0x777777}); });
  try {
    window.__shots(anim, pairs, out, opts);
  }
  finally {
    saved.forEach(([m, mat]) => { m.material = mat; });
  }
  return out;
};
window.__reload = function(path, rename) {
  rename = rename || {
  };
  const fs = require('fs');
  const content = fs.readFileSync(path, 'utf8');
  const json = JSON.parse(content);
  const names = Object.keys(json.animations);
  const want = names.map(n => rename[n] || n);
  const before = Animation.all.slice();
  const old = before.filter(a => names.includes(a.name) || want.includes(a.name));
  let fresh = [];
  try {
    Animator.loadFile({path, json, content});
    fresh = Animation.all.filter(a => !before.includes(a));
    if (new Set(want).size !== want.length) throw new Error('reload: two clips of the file would get the same name: ' + want.join(', '));
    if (fresh.length !== names.length || fresh.some(a => !names.includes(a.name))) throw new Error('reload: the file has clips ' + names.join(', ') + ', the import made ' + fresh.map(a => a.name).join(', '));
  }
  catch (e) {
    Animation.all.filter(a => !before.includes(a)).forEach(a => a.remove(false));
    throw e;
  }
  old.forEach(a => a.remove(false));
  fresh.forEach(a => { const k = names.indexOf(a.name); if (k >= 0) a.name = want[k]; });
  return fresh.map(a => ({name: a.name, length: a.length, loop: a.loop, bones: Object.keys(a.animators).length, clips_of_this_name: Animation.all.filter(x => x.name === a.name).length}));
};
window.__low = function(thresh) {
  const out = {
  };
  scene.updateMatrixWorld(true);
  Cube.all.forEach(c => { const m = c.mesh; if (!m) return; const pos = m.geometry.attributes.position; let lo = 1e9; const v = new THREE.Vector3(); for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); m.localToWorld(v); if (v.y < lo) lo = v.y; } const n = c.parent && c.parent.name; if (lo < (thresh === undefined ? 0.2 : thresh) && (out[n] === undefined || lo < out[n])) out[n] = Math.round(lo*10)/10; });
  return out;
};
window.__lowOf = function(boneName) {
  scene.updateMatrixWorld(true);
  let lo = 1e9;
  const v = new THREE.Vector3();
  Cube.all.forEach(c => { if (!c.parent || c.parent.name !== boneName || !c.mesh) return; const pos = c.mesh.geometry.attributes.position; for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); c.mesh.localToWorld(v); if (v.y < lo) lo = v.y; } });
  return lo > 1e8 ? null : lo;
};
window.__cubeMap = function(outDir, views, opts) {
  opts = opts || {
  };
  const fs = require('fs');
  if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, {recursive:true});
  const cubes = Cube.all.slice();
  const saved = [];
  const cols = {
  };
  cubes.forEach((c, i) => { const h = (i * 137.508) % 360, s = 0.55 + 0.4 * ((i * 7) % 3) / 2, l = 0.38 + 0.3 * ((i * 5) % 4) / 3; const col = new THREE.Color().setHSL(h/360, s, l); cols[c.uuid] = col; saved.push([c.mesh, c.mesh.material]); c.mesh.material = new THREE.MeshBasicMaterial({color: col}); });
  scene.updateMatrixWorld(true);
  const info = cubes.map((c, i) => { const box = new THREE.Box3().setFromObject(c.mesh); const r = v => Math.round(v*10)/10; return {n: i+1, bone: c.parent && c.parent.name, parent: c.parent && c.parent.parent && c.parent.parent.name, size: [r(c.to[0]-c.from[0]), r(c.to[1]-c.from[1]), r(c.to[2]-c.from[2])], world_min: [r(box.min.x), r(box.min.y), r(box.min.z)], world_max: [r(box.max.x), r(box.max.y), r(box.max.z)], color: '#' + cols[c.uuid].getHexString(), center: box.getCenter(new THREE.Vector3())}; });
  const p = Preview.selected || main_preview;
  const camSaved = window.__camSave(p);
  const r = p.renderer;
  const W = opts.w || 1500, H = opts.h || 900;
  const oldSize = new THREE.Vector2();
  r.getSize(oldSize);
  const oldPR = r.getPixelRatio();
  r.setPixelRatio(1);
  r.setSize(W, H, false);
  try {
    views.forEach(v => { const cam = p.camOrtho; const hh = v.span; cam.left = -hh*W/H; cam.right = hh*W/H; cam.top = hh; cam.bottom = -hh; cam.zoom = 1; cam.position.set(v.pos[0], v.pos[1], v.pos[2]); cam.up.set(v.up ? v.up[0] : 0, v.up ? v.up[1] : 1, v.up ? v.up[2] : 0); cam.lookAt(new THREE.Vector3(v.tgt[0], v.tgt[1], v.tgt[2])); cam.updateProjectionMatrix(); cam.updateMatrixWorld(true); r.setClearColor(0xf2f2f2, 1); r.render(scene, cam); const out = document.createElement('canvas'); out.width = W; out.height = H; const ctx = out.getContext('2d'); ctx.drawImage(r.domElement, 0, 0, r.domElement.width, r.domElement.height, 0, 0, W, H); ctx.font = 'bold 13px sans-serif'; ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; const ray = new THREE.Raycaster(); const dir = new THREE.Vector3(); cam.getWorldDirection(dir); info.forEach((ci, idx) => { const cube = cubes[idx]; const pr = ci.center.clone().project(cam); if (Math.abs(pr.x) > 1 || Math.abs(pr.y) > 1) return; const origin = ci.center.clone().sub(dir.clone().multiplyScalar(500)); ray.set(origin, dir); const hits = ray.intersectObjects(cubes.map(c => c.mesh), false); if (!hits.length || hits[0].object !== cube.mesh) return; const x = (pr.x + 1) / 2 * W, y = (1 - pr.y) / 2 * H; const t = String(ci.n); ctx.lineWidth = 3; ctx.strokeStyle = '#000'; ctx.strokeText(t, x, y); ctx.fillStyle = '#fff'; ctx.fillText(t, x, y); }); ctx.fillStyle = '#000'; ctx.textAlign = 'left'; ctx.font = '16px sans-serif'; ctx.fillText(v.name, 10, 16); fs.writeFileSync(outDir + '/' + v.file + '.png', Buffer.from(out.toDataURL('image/png').replace(/^data:image\/png;base64,/, ''), 'base64')); });
  }
  finally {
    saved.forEach(([m, mat]) => { m.material = mat; });
    r.setPixelRatio(oldPR);
    r.setSize(oldSize.x, oldSize.y, false);
    window.__camRestore(camSaved);
  }
  info.forEach(ci => { delete ci.center; });
  fs.writeFileSync(outDir + '/cubes.json', JSON.stringify(info, null, 1));
  return info.length;
};
window.__mapViews = function(cx) {
  return [ {
    file:'01_left', name:'left side (whole)', pos:[400,22,cx], tgt:[0,22,cx], span:34
  }, {
    file:'02_right', name:'right side (whole)', pos:[-400,22,cx], tgt:[0,22,cx], span:34
  }, {
    file:'03_top', name:'top (head to the left)', pos:[0,400,cx], tgt:[0,0,cx], span:34, up:[1,0,0]
  }, {
    file:'04_under', name:'underside', pos:[0,-400,cx], tgt:[0,0,cx], span:34, up:[1,0,0]
  }, {
    file:'05_front', name:'front', pos:[0,22,-400], tgt:[0,22,0], span:26
  }, {
    file:'06_rear', name:'rear', pos:[0,22,400], tgt:[0,22,0], span:26
  }, {
    file:'07_head_left', name:'head, left', pos:[400,30,-36], tgt:[0,30,-36], span:16
  }, {
    file:'08_head_front34', name:'head, front 3/4', pos:[200,80,-300], tgt:[0,30,-36], span:18
  }, {
    file:'09_trunk_left', name:'trunk and legs, left', pos:[400,16,0], tgt:[0,16,0], span:20
  }, {
    file:'10_hind_rear34', name:'hindquarters, rear 3/4', pos:[220,90,260], tgt:[0,16,16], span:22
  }, {
    file:'11_fore_front34', name:'forequarters, front 3/4 low', pos:[220,30,-260], tgt:[0,16,-16], span:20
  }
  ];
};
window.__landmarks = function(animName, t, outPath, title, view, groups, joints, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const p = Preview.selected || main_preview, r = p.renderer;
  const camSaved = window.__camSave(p);
  try {
  Timeline.setTime(t);
  Animator.preview();
  scene.updateMatrixWorld(true);
  const W = opts.w || 1500, H = opts.h || 860, TH = 150 + 20 * Math.ceil(joints.length / 2);
  const oldSize = new THREE.Vector2();
  r.getSize(oldSize);
  const oldPR = r.getPixelRatio();
  r.setPixelRatio(1);
  r.setSize(W, H, false);
  const cam = p.camOrtho;
  const hh = view.span;
  cam.left = -hh*W/H;
  cam.right = hh*W/H;
  cam.top = hh;
  cam.bottom = -hh;
  cam.zoom = 1;
  cam.position.set(view.pos[0], view.pos[1], view.pos[2]);
  cam.up.set(0,1,0);
  cam.lookAt(new THREE.Vector3(view.tgt[0], view.tgt[1], view.tgt[2]));
  cam.updateProjectionMatrix();
  cam.updateMatrixWorld(true);
  r.setClearColor(0xdde4e2, 1);
  r.render(scene, cam);
  const out = document.createElement('canvas');
  out.width = W;
  out.height = H + TH;
  const ctx = out.getContext('2d');
  ctx.fillStyle = '#f6f7f2';
  ctx.fillRect(0,0,W,H+TH);
  ctx.drawImage(r.domElement, 0, 0, r.domElement.width, r.domElement.height, 0, 0, W, H);
  r.setPixelRatio(oldPR);
  r.setSize(oldSize.x, oldSize.y, false);
  const camShot = cam.clone();
  const P2 = v => {
    const q = v.clone().project(camShot);
    return [(q.x+1)/2*W, (1-q.y)/2*H];
  };
  const E = [[0,1],[2,3],[4,5],[6,7],[0,2],[1,3],[4,6],[5,7],[0,4],[1,5],[2,6],[3,7]];
  let lx = 12;
  ctx.font = '15px sans-serif';
  for (const g of groups) {
    ctx.strokeStyle = g.color;
    ctx.lineWidth = 1.3;
    Cube.all.forEach(c => { if (!c.parent || !g.bones.includes(c.parent.name)) return; const pos = c.mesh.geometry.attributes.position; const b = new THREE.Box3(); const v = new THREE.Vector3(); for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); b.expandByPoint(v); } const cs = []; for (const x of [b.min.x, b.max.x]) for (const y of [b.min.y, b.max.y]) for (const z of [b.min.z, b.max.z]) cs.push(P2(c.mesh.localToWorld(new THREE.Vector3(x,y,z)))); ctx.beginPath(); E.forEach(([i,j]) => { ctx.moveTo(cs[i][0], cs[i][1]); ctx.lineTo(cs[j][0], cs[j][1]); }); ctx.stroke(); });
    ctx.fillStyle = g.color;
    ctx.fillText(g.name, lx, 44);
    lx += ctx.measureText(g.name).width + 26;
  }
  const rows = [];
  const world = {
  };
  joints.forEach(j => { const g = Group.all.find(x => x.name === j.bone); const wp = new THREE.Vector3(); g.mesh.getWorldPosition(wp); world[j.label] = wp; const s = P2(wp); ctx.strokeStyle = '#fff'; ctx.lineWidth = 3; ctx.beginPath(); ctx.moveTo(s[0]-7, s[1]); ctx.lineTo(s[0]+7, s[1]); ctx.moveTo(s[0], s[1]-7); ctx.lineTo(s[0], s[1]+7); ctx.stroke(); ctx.strokeStyle = '#000'; ctx.lineWidth = 1.2; ctx.stroke(); const dx = j.dx === undefined ? 14 : j.dx, dy = j.dy === undefined ? -14 : j.dy; ctx.font = '13px sans-serif'; const tw = ctx.measureText(j.label).width + 8; ctx.fillStyle = '#ffffffee'; ctx.fillRect(s[0]+dx, s[1]+dy-9, tw, 18); ctx.strokeStyle = '#333'; ctx.lineWidth = 0.8; ctx.strokeRect(s[0]+dx, s[1]+dy-9, tw, 18); ctx.beginPath(); ctx.moveTo(s[0], s[1]); ctx.lineTo(s[0]+dx, s[1]+dy); ctx.stroke(); ctx.fillStyle = '#111'; ctx.fillText(j.label, s[0]+dx+4, s[1]+dy+4); rows.push(j.label + ' (' + j.bone + ')   x ' + wp.x.toFixed(1) + '  height ' + wp.y.toFixed(1) + '  z ' + wp.z.toFixed(1)); });
  const g0 = P2(new THREE.Vector3(0,0,view.tgt[2]));
  ctx.strokeStyle = '#c0392b';
  ctx.setLineDash([8,6]);
  ctx.beginPath();
  ctx.moveTo(0, g0[1]);
  ctx.lineTo(W, g0[1]);
  ctx.stroke();
  ctx.setLineDash([]);
  ctx.fillStyle = '#17323a';
  ctx.font = '24px sans-serif';
  ctx.fillText(title, 12, 26);
  ctx.font = '14px sans-serif';
  ctx.fillStyle = '#111';
  ctx.fillText('Joint pivots in model pixels (16 per block), ground = height 0 (red dashes). Outlines are the real cubes, drawn through the skin.', 12, H + 22);
  rows.forEach((s, i) => ctx.fillText(s, 12 + (i % 2) * (W/2), H + 46 + Math.floor(i/2) * 20));
  let y2 = H + 52 + Math.ceil(rows.length/2) * 20;
  (opts.segments || []).forEach((sg, i) => { const d = world[sg[0]].distanceTo(world[sg[1]]); ctx.fillText(sg[0] + ' to ' + sg[1] + ': ' + d.toFixed(1) + ' px', 12 + (i % 3) * (W/3), y2 + Math.floor(i/3) * 20); });
  require('fs').writeFileSync(outPath, Buffer.from(out.toDataURL('image/png').replace(/^data:image\/png;base64,/, ''), 'base64'));
  const res = {
  };
  for (const k in world) res[k] = [+world[k].x.toFixed(2), +world[k].y.toFixed(2), +world[k].z.toFixed(2)];
  return res;
  }
  finally {
    window.__camRestore(camSaved);
  }
};
window.__pairGap = function(a, b) {
  scene.updateMatrixWorld(true);
  const of = n => Cube.all.filter(c => c.mesh && c.parent && c.parent.name === n);
  const A = of(a), B = of(b);
  if (!A.length || !B.length) return null;
  const box = c => {
    const pos = c.mesh.geometry.attributes.position;
    const bx = new THREE.Box3();
    const v = new THREE.Vector3();
    for (let i = 0; i < pos.count; i++) {
      v.fromBufferAttribute(pos, i);
      bx.expandByPoint(v);
    }
    return bx;
  };
  const N = 6;
  const one = (x, y) => {
    const bx = box(x), by = box(y);
    const inv = y.mesh.matrixWorld.clone().invert();
    const p = new THREE.Vector3();
    let best = 1e9;
    for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) for (let k = 0; k <= N; k++) {
      if (i > 0 && i < N && j > 0 && j < N && k > 0 && k < N) continue;
      p.set(bx.min.x + (bx.max.x - bx.min.x) * i / N, bx.min.y + (bx.max.y - bx.min.y) * j / N, bx.min.z + (bx.max.z - bx.min.z) * k / N).applyMatrix4(x.mesh.matrixWorld).applyMatrix4(inv);
      const dx = Math.max(by.min.x - p.x, 0, p.x - by.max.x), dy = Math.max(by.min.y - p.y, 0, p.y - by.max.y), dz = Math.max(by.min.z - p.z, 0, p.z - by.max.z);
      const d = Math.sqrt(dx*dx + dy*dy + dz*dz);
      if (d < best) best = d;
    }
    return best;
  };
  let best = 1e9;
  for (const x of A) for (const y of B) best = Math.min(best, one(x, y), one(y, x));
  return Math.round(best * 100) / 100;
};
window.__connCheck = function(animName, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const cubes = Cube.all.filter(c => c.mesh && c.parent);
  const lb = cubes.map(c => { const pos = c.mesh.geometry.attributes.position; const b = new THREE.Box3(); const v = new THREE.Vector3(); for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); b.expandByPoint(v); } return b; });
  const N = opts.n || 4;
  const samples = lb.map(b => { const pts = []; const mn = b.min, mx = b.max; for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) { const u = i/N, w = j/N; const x = mn.x + (mx.x-mn.x)*u, y = mn.y + (mx.y-mn.y)*w, z = mn.z + (mx.z-mn.z)*u, z2 = mn.z + (mx.z-mn.z)*w; pts.push(new THREE.Vector3(x, y, mn.z), new THREE.Vector3(x, y, mx.z), new THREE.Vector3(mn.x, y, z), new THREE.Vector3(mx.x, y, z), new THREE.Vector3(x, mn.y, z2), new THREE.Vector3(x, mx.y, z2)); } return pts; });
  const gap = (i, j, W, Winv) => {
    let best = 1e9;
    const p = new THREE.Vector3();
    const b = lb[j];
    for (const s of samples[i]) {
      p.copy(s).applyMatrix4(W[i]).applyMatrix4(Winv[j]);
      const dx = Math.max(b.min.x - p.x, 0, p.x - b.max.x), dy = Math.max(b.min.y - p.y, 0, p.y - b.max.y), dz = Math.max(b.min.z - p.z, 0, p.z - b.max.z);
      const d = Math.sqrt(dx*dx + dy*dy + dz*dz);
      if (d < best) best = d;
      if (best === 0) break;
    }
    return best;
  };
  const mats = () => {
    scene.updateMatrixWorld(true);
    const W = cubes.map(c => c.mesh.matrixWorld.clone());
    return [W, W.map(m => m.clone().invert())];
  };
  if (opts.bind !== false) {
    Animator.showDefaultPose();
  }
  else {
    Timeline.setTime(0);
    Animator.preview();
  }
  let [W0, W0i] = mats();
  const pairs = [];
  for (let i = 0; i < cubes.length; i++) for (let j = i+1; j < cubes.length; j++) {
    if (cubes[i].parent === cubes[j].parent) continue;
    const g = Math.min(gap(i, j, W0, W0i), gap(j, i, W0, W0i));
    if (g <= 0.3) pairs.push([i, j, g]);
  }
  const worst = {
  };
  const dt = opts.dt || 0.05, tol = opts.tol || 0.4;
  const tA = Math.round((opts.t0 || 0) / dt) * dt, tB = opts.t1 === undefined ? a.length : opts.t1;
  for (let t = tA; t <= tB + 1e-6; t += dt) {
    Timeline.setTime(t);
    Animator.preview();
    const [W, Wi] = mats();
    for (const [i, j, g0] of pairs) {
      const g = Math.min(gap(i, j, W, Wi), gap(j, i, W, Wi)) - g0;
      const num = '#' + (Cube.all.indexOf(cubes[i]) + 1) + '/#' + (Cube.all.indexOf(cubes[j]) + 1);
      const k = cubes[i].parent.name + ' / ' + cubes[j].parent.name + (opts.cubes ? ' ' + num : '');
      const T = Math.round(t*100)/100;
      if (g > tol) {
        if (!worst[k]) worst[k] = [0, T, T, T, num];
        if (g > worst[k][0]) {
          worst[k][0] = g;
          worst[k][1] = T;
          worst[k][4] = num;
        }
        worst[k][3] = T;
      }
    }
  }
  const bad = Object.entries(worst).sort((x, y) => y[1][0] - x[1][0]);
  return {
    pairs: pairs.length, open: bad.map(e => e[0] + ': ' + e[1][0].toFixed(2) + ' px at ' + e[1][1] + ' s (listed ' + e[1][2] + ' to ' + e[1][3] + ' s; worst cubes ' + e[1][4] + ')')
  };
};
window.__exposure = function(animName, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const cubes = Cube.all.filter(c => c.mesh && c.parent);
  const FN = ['east','west','up','down','south','north'];
  const p = Preview.selected, r = p.renderer;
  const SZ = opts.size || 700;
  const rt = new THREE.WebGLRenderTarget(SZ, SZ, {depthBuffer: true});
  const cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 1, 4000);
  const tmp = new THREE.Scene();
  const mat = new THREE.MeshBasicMaterial({vertexColors: true, side: THREE.DoubleSide});
  const meshes = cubes.map((c, ci) => { const g = c.mesh.geometry.clone(); const n = g.attributes.position.count; const col = new Float32Array(n * 3); for (let i = 0; i < n; i++) { const id = ci * 6 + Math.floor(i / 4) + 1; col[i*3] = (id & 255) / 255; col[i*3+1] = ((id >> 8) & 255) / 255; col[i*3+2] = 0; } g.setAttribute('color', new THREE.BufferAttribute(col, 3)); const m = new THREE.Mesh(g, mat); m.matrixAutoUpdate = false; tmp.add(m); return m; });
  const ground = new THREE.Mesh(new THREE.PlaneGeometry(4000, 4000), new THREE.MeshBasicMaterial({color: 0x0000ff, side: THREE.DoubleSide}));
  ground.rotation.x = -Math.PI / 2;
  ground.position.y = -0.05;
  ground.updateMatrixWorld(true);
  const span = opts.span || 70, ctr = new THREE.Vector3(0, opts.cy || 20, opts.cz || 5);
  const count = (dirs, withGround) => {
    scene.updateMatrixWorld(true);
    meshes.forEach((m, i) => { m.matrix.copy(cubes[i].mesh.matrixWorld); m.matrixWorld.copy(cubes[i].mesh.matrixWorld); });
    if (withGround) tmp.add(ground);
    else tmp.remove(ground);
    const tot = new Uint32Array(cubes.length * 6 + 1);
    const buf = new Uint8Array(SZ * SZ * 4);
    const oldRT = r.getRenderTarget();
    const oldCol = r.getClearColor(new THREE.Color()).clone();
    const oldA = r.getClearAlpha();
    r.setClearColor(0x000000, 1);
    for (const d of dirs) {
      const az = d[0] * Math.PI / 180, el = d[1] * Math.PI / 180;
      const dir = new THREE.Vector3(Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el));
      cam.position.copy(ctr).add(dir.multiplyScalar(1500));
      cam.up.set(0, Math.abs(d[1]) > 80 ? 0 : 1, Math.abs(d[1]) > 80 ? 1 : 0);
      cam.lookAt(ctr);
      cam.left = -span;
      cam.right = span;
      cam.top = span;
      cam.bottom = -span;
      cam.updateProjectionMatrix();
      cam.updateMatrixWorld(true);
      r.setRenderTarget(rt);
      r.clear();
      r.render(tmp, cam);
      r.readRenderTargetPixels(rt, 0, 0, SZ, SZ, buf);
      for (let i = 0; i < buf.length; i += 4) {
        if (buf[i+2] > 128) continue;
        const id = buf[i] + (buf[i+1] << 8);
        if (id) tot[id]++;
      }
    }
    r.setRenderTarget(oldRT);
    r.setClearColor(oldCol, oldA);
    return tot;
  };
  const all = [];
  for (let az = 0; az < 360; az += 30) for (const el of [-60, -25, 0, 25, 60]) all.push([az, el]);
  all.push([0, 89], [0, -89]);
  const above = all.filter(d => d[1] >= 0);
  if (opts.bind !== false) {
    Animator.showDefaultPose();
  }
  else {
    Timeline.setTime(0);
    Animator.preview();
  }
  const rest = count(all, false);
  const hidden = [];
  for (let id = 1; id < rest.length; id++) if (rest[id] === 0) hidden.push(id);
  const worst = {
  };
  const dt = opts.dt || 0.05;
  const tA = Math.round((opts.t0 || 0) / dt) * dt, tB = opts.t1 === undefined ? a.length : opts.t1;
  const TL = opts.times || (() => { const o = []; for (let t = tA; t <= tB + 1e-6; t += dt) o.push(t); return o; })();
  for (const t of TL) {
    Timeline.setTime(t);
    Animator.preview();
    const now = count(above, true);
    for (const id of hidden) {
      if (now[id] > (opts.minpx || 6)) {
        const ci = Math.floor((id - 1) / 6), f = (id - 1) % 6;
        const k = cubes[ci].parent.name + ':' + FN[f];
        const T = Math.round(t * 100) / 100;
        if (!worst[k]) worst[k] = [0, T, T, T];
        if (now[id] > worst[k][0]) {
          worst[k][0] = now[id];
          worst[k][1] = T;
        }
        worst[k][3] = T;
      }
    }
  }
  rt.dispose();
  const pxPerUnit = SZ / (2 * span);
  return {
    hidden_faces_at_rest: hidden.length, px_per_model_px: Math.round(pxPerUnit * 10) / 10, exposed: Object.entries(worst).sort((x, y) => y[1][0] - x[1][0]).map(e => e[0] + ' ' + e[1][0] + ' px (sum of ' + above.length + ' views) at ' + e[1][1] + ' s (listed ' + e[1][2] + ' to ' + e[1][3] + ' s)')
  };
};
window.__jank = function(animName, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  const out = [];
  Group.all.forEach(g => { const ba = a.animators[g.uuid]; if (!ba) return; ['rotation','position'].forEach(ch => { if (!ba[ch].length) return; let prev = null, pd = null, rev = 0, worst = 0, wt = 0; for (let t = Math.round((opts.t0 || 0) / 0.05) * 0.05; t <= (opts.t1 === undefined ? a.length : opts.t1) + 1e-6; t += 0.05) { Timeline.setTime(t); const v = ba.interpolate(ch); if (prev) { const d = v.map((x, i) => x - prev[i]); const mag = Math.max(...d.map(Math.abs)); if (mag > worst) { worst = mag; wt = t; } if (pd) { for (let i = 0; i < 3; i++) { const lim = ch === 'rotation' ? 1.2 : 0.25; if (d[i] * pd[i] < 0 && Math.abs(d[i]) > lim && Math.abs(pd[i]) > lim) rev++; } } pd = d; } prev = v.slice(); } const lim = ch === 'rotation' ? (opts.maxRot || 9) : (opts.maxPos || 1.6); if (rev >= 2 || worst > lim) out.push(g.name + ' ' + ch + ': ' + rev + ' sharp reversals, max ' + worst.toFixed(1) + (ch === 'rotation' ? ' deg' : ' px') + ' per tick at ' + wt.toFixed(2) + ' s'); }); });
  return out;
};
window.__pokeCheck = function(animName, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const cubes = Cube.all.filter(c => c.mesh && c.parent);
  const lb = cubes.map(c => { const pos = c.mesh.geometry.attributes.position; const b = new THREE.Box3(); const v = new THREE.Vector3(); for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); b.expandByPoint(v); } return b; });
  const N = 3;
  const samples = lb.map(b => { const pts = []; for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) for (let k = 0; k <= N; k++) pts.push(new THREE.Vector3(b.min.x + (b.max.x-b.min.x)*i/N, b.min.y + (b.max.y-b.min.y)*j/N, b.min.z + (b.max.z-b.min.z)*k/N)); return pts; });
  const scl = cubes.map(() => 1);
  const depth = (i, j, W, Wi) => {
    let best = 0;
    const p = new THREE.Vector3();
    const b = lb[j];
    for (const s of samples[i]) {
      p.copy(s).applyMatrix4(W[i]).applyMatrix4(Wi[j]);
      const d = Math.min(p.x - b.min.x, b.max.x - p.x, p.y - b.min.y, b.max.y - p.y, p.z - b.min.z, b.max.z - p.z);
      if (d > best) best = d;
    }
    return best;
  };
  const mats = () => {
    scene.updateMatrixWorld(true);
    const W = cubes.map(c => c.mesh.matrixWorld.clone());
    return [W, W.map(m => m.clone().invert())];
  };
  const related = (x, y) => {
    let g = x.parent;
    for (let n = 0; n < 2 && g; n++) {
      if (g === y.parent) return true;
      g = g.parent;
    }
    g = y.parent;
    for (let n = 0; n < 2 && g; n++) {
      if (g === x.parent) return true;
      g = g.parent;
    }
    return false;
  };
  Animator.showDefaultPose();
  const [W0, W0i] = mats();
  const pairs = [];
  const bindDepth = {
  };
  for (let i = 0; i < cubes.length; i++) for (let j = 0; j < cubes.length; j++) {
    if (i === j || cubes[i].parent === cubes[j].parent) continue;
    if (related(cubes[i], cubes[j]) !== (opts.family === true)) continue;
    const ctr = (k, W) => lb[k].getCenter(new THREE.Vector3()).applyMatrix4(W[k]);
    pairs.push([i, j]);
    bindDepth[i + '_' + j] = depth(i, j, W0, W0i);
  }
  const worst = {
  };
  const dt = opts.dt || 0.05;
  const rad = lb.map(b => b.getSize(new THREE.Vector3()).length() / 2);
  for (let t = Math.round((opts.t0 || 0) / dt) * dt; t <= (opts.t1 === undefined ? a.length : opts.t1) + 1e-6; t += dt) {
    Timeline.setTime(t);
    Animator.preview();
    const [W, Wi] = mats();
    const ctrs = lb.map((b, k) => b.getCenter(new THREE.Vector3()).applyMatrix4(W[k]));
    for (const [i, j] of pairs) {
      if (ctrs[i].distanceTo(ctrs[j]) > rad[i] + rad[j]) continue;
      const d = depth(i, j, W, Wi) - bindDepth[i + '_' + j];
      if (d > (opts.tol || 2)) {
        const num = '#' + (Cube.all.indexOf(cubes[i]) + 1) + ' into #' + (Cube.all.indexOf(cubes[j]) + 1);
        const k = cubes[i].parent.name + ' into ' + cubes[j].parent.name + (opts.cubes ? ' ' + num : '');
        const T = Math.round(t*100)/100;
        if (!worst[k]) worst[k] = [0, T, T, T, num];
        if (d > worst[k][0]) {
          worst[k][0] = d;
          worst[k][1] = T;
          worst[k][4] = num;
        }
        worst[k][3] = T;
      }
    }
  }
  return Object.entries(worst).sort((x, y) => y[1][0] - x[1][0]).map(e => e[0] + ': ' + e[1][0].toFixed(1) + ' px deeper than at rest, at ' + e[1][1] + ' s (listed ' + e[1][2] + ' to ' + e[1][3] + ' s; worst cubes ' + e[1][4] + ')');
};
window.__underline = function(zc, half) {
  const p = Preview.selected, r = p.renderer;
  const SZ = 600;
  const rt = new THREE.WebGLRenderTarget(SZ, SZ, {depthBuffer: true});
  const cam = new THREE.OrthographicCamera(-15, 15, 15, -15, 1, 4000);
  const mat = new THREE.MeshBasicMaterial({color: 0xffffff, side: THREE.DoubleSide});
  scene.updateMatrixWorld(true);
  const tmp = new THREE.Scene();
  Cube.all.forEach(c => { if (!c.mesh) return; const m = new THREE.Mesh(c.mesh.geometry, mat); m.matrixAutoUpdate = false; m.matrix.copy(c.mesh.matrixWorld); m.matrixWorld.copy(c.mesh.matrixWorld); tmp.add(m); });
  const res = {
  };
  for (const sx of [1, -1]) {
    cam.position.set(sx * 1500, 10, zc);
    cam.up.set(0, 1, 0);
    cam.lookAt(new THREE.Vector3(0, 10, zc));
    cam.updateProjectionMatrix();
    cam.updateMatrixWorld(true);
    const buf = new Uint8Array(SZ * SZ * 4);
    const old = r.getRenderTarget();
    r.setRenderTarget(rt);
    r.setClearColor(0x000000, 1);
    r.clear();
    r.render(tmp, cam);
    r.readRenderTargetPixels(rt, 0, 0, SZ, SZ, buf);
    r.setRenderTarget(old);
    const ppu = SZ / 30;
    let worstH = -99, worstZ = 0, area = 0;
    for (let x = Math.round(SZ/2 - half*ppu); x < Math.round(SZ/2 + half*ppu); x++) {
      let lowRow = -1;
      for (let y = 0; y < SZ; y++) {
        if (buf[(y * SZ + x) * 4] > 128) {
          lowRow = y;
          break;
        }
      }
      const h = lowRow < 0 ? 30 : (lowRow - SZ/2) / ppu + 10;
      const gap = Math.max(0, h - 0.3);
      area += gap / ppu;
      if (h > worstH) {
        worstH = h;
        worstZ = (x - SZ/2) / ppu * (sx > 0 ? -1 : 1) + zc;
      }
    }
    res[sx > 0 ? 'L' : 'R'] = {
      maxUndersideHeight: +worstH.toFixed(2), atZ: +worstZ.toFixed(1), notchArea: +area.toFixed(2)
    };
  }
  return res;
};
window.__V = {
  "side": {
    "name": "side (left of animal)",
    "pos": [
    300,
    20,
    0
    ],
    "tgt": [
    0,
    20,
    0
    ],
    "span": 36
  },
  "sideR": {
    "name": "right side",
    "pos": [
    -300,
    20,
    0
    ],
    "tgt": [
    0,
    20,
    0
    ],
    "span": 36
  },
  "front34": {
    "name": "front 3/4",
    "pos": [
    160,
    70,
    -200
    ],
    "tgt": [
    0,
    20,
    0
    ],
    "span": 40
  },
  "rear34": {
    "name": "rear 3/4 low",
    "pos": [
    -170,
    40,
    220
    ],
    "tgt": [
    0,
    18,
    0
    ],
    "span": 40
  },
  "top": {
    "name": "top",
    "pos": [
    0,
    300,
    0.01
    ],
    "tgt": [
    0,
    0,
    0
    ],
    "span": 60
  },
  "front": {
    "name": "front",
    "pos": [
    0,
    22,
    -300
    ],
    "tgt": [
    0,
    22,
    0
    ],
    "span": 48
  },
  "rear": {
    "name": "rear",
    "pos": [
    0,
    20,
    300
    ],
    "tgt": [
    0,
    20,
    0
    ],
    "span": 36
  },
  "hindL": {
    "name": "hind close L",
    "pos": [
    220,
    30,
    120
    ],
    "tgt": [
    0,
    10,
    18
    ],
    "span": 22
  },
  "hindR": {
    "name": "hind close R",
    "pos": [
    -220,
    30,
    120
    ],
    "tgt": [
    0,
    10,
    18
    ],
    "span": 22
  },
  "rearLow": {
    "name": "rear low",
    "pos": [
    40,
    14,
    300
    ],
    "tgt": [
    0,
    12,
    0
    ],
    "span": 26
  },
  "neckL": {
    "name": "neck close",
    "pos": [
    260,
    40,
    -60
    ],
    "tgt": [
    0,
    26,
    -22
    ],
    "span": 20
  },
  "neckTop": {
    "name": "neck top",
    "pos": [
    40,
    300,
    -20
    ],
    "tgt": [
    0,
    0,
    -20
    ],
    "span": 24
  },
  "wide": {
    "name": "wide",
    "pos": [
    300,
    20,
    6
    ],
    "tgt": [
    0,
    20,
    6
    ],
    "span": 34
  },
  "tailC": {
    "name": "tail close",
    "pos": [
    260,
    50,
    160
    ],
    "tgt": [
    0,
    10,
    34
    ],
    "span": 20
  },
  "tailS": {
    "name": "tail side",
    "pos": [
    300,
    12,
    34
    ],
    "tgt": [
    0,
    12,
    34
    ],
    "span": 20
  },
  "wideR": {
    "name": "wideR",
    "pos": [
    -300,
    20,
    6
    ],
    "tgt": [
    0,
    20,
    6
    ],
    "span": 34
  },
  "q34": {
    "name": "q34",
    "pos": [
    230,
    90,
    -200
    ],
    "tgt": [
    0,
    16,
    6
    ],
    "span": 34
  },
  "foreL": {
    "name": "fore",
    "pos": [
    260,
    30,
    -120
    ],
    "tgt": [
    0,
    16,
    -14
    ],
    "span": 22
  },
  "hindSideL": {
    "name": "hind side L",
    "pos": [
    300,
    10,
    14
    ],
    "tgt": [
    0,
    10,
    14
    ],
    "span": 16
  },
  "hindSideR": {
    "name": "hind side R",
    "pos": [
    -300,
    10,
    14
    ],
    "tgt": [
    0,
    10,
    14
    ],
    "span": 16
  },
  "foreSide": {
    "name": "fore side",
    "pos": [
    300,
    10,
    -16
    ],
    "tgt": [
    0,
    10,
    -16
    ],
    "span": 14
  },
  "hindWide": {
    "name": "hind",
    "pos": [
    300,
    14,
    10
    ],
    "tgt": [
    0,
    14,
    10
    ],
    "span": 24
  },
  "hindRear": {
    "name": "hind rear34",
    "pos": [
    200,
    60,
    220
    ],
    "tgt": [
    0,
    12,
    14
    ],
    "span": 26
  },
  "under": {
    "name": "under",
    "pos": [
    60,
    -300,
    10
    ],
    "tgt": [
    0,
    0,
    10
    ],
    "span": 30
  },
  "hindWideR": {
    "name": "hindR",
    "pos": [
    -300,
    14,
    10
    ],
    "tgt": [
    0,
    14,
    10
    ],
    "span": 24
  },
  "rSide": {
    "name": "side",
    "pos": [
    600,
    30,
    15
    ],
    "tgt": [
    0,
    30,
    15
    ],
    "span": 58
  },
  "rQ": {
    "name": "front34",
    "pos": [
    420,
    220,
    -420
    ],
    "tgt": [
    0,
    20,
    10
    ],
    "span": 62
  },
  "rTop": {
    "name": "top",
    "pos": [
    0.01,
    600,
    15
    ],
    "tgt": [
    0,
    0,
    15
    ],
    "span": 70
  },
  "rHead": {
    "name": "head side",
    "pos": [
    600,
    22,
    -45
    ],
    "tgt": [
    0,
    22,
    -45
    ],
    "span": 28
  },
  "rHeadQ": {
    "name": "head 3/4",
    "pos": [
    330,
    150,
    -420
    ],
    "tgt": [
    0,
    18,
    -45
    ],
    "span": 30
  },
  "rHeadTop": {
    "name": "head top",
    "pos": [
    0.01,
    600,
    -40
    ],
    "tgt": [
    0,
    0,
    -40
    ],
    "span": 34
  },
  "foreWide": {
    "name": "fore",
    "pos": [
    300,
    18,
    -12
    ],
    "tgt": [
    0,
    18,
    -12
    ],
    "span": 22
  },
  "foreQ": {
    "name": "fore 3/4",
    "pos": [
    220,
    60,
    -260
    ],
    "tgt": [
    0,
    14,
    -12
    ],
    "span": 22
  },
  "gapL": {
    "name": "gap L",
    "pos": [
    300,
    8,
    20
    ],
    "tgt": [
    0,
    8,
    20
    ],
    "span": 13
  },
  "gapR": {
    "name": "gap R",
    "pos": [
    -300,
    8,
    20
    ],
    "tgt": [
    0,
    8,
    20
    ],
    "span": 13
  },
  "neckFore": {
    "name": "neck/fore",
    "pos": [
    300,
    22,
    -18
    ],
    "tgt": [
    0,
    22,
    -18
    ],
    "span": 15
  },
  "neckForeR": {
    "name": "neck/fore R",
    "pos": [
    -300,
    22,
    -18
    ],
    "tgt": [
    0,
    22,
    -18
    ],
    "span": 15
  },
  "legL": {
    "name": "leg L",
    "pos": [
    300,
    8,
    12
    ],
    "tgt": [
    0,
    8,
    12
    ],
    "span": 11
  },
  "legR": {
    "name": "leg R",
    "pos": [
    -300,
    8,
    12
    ],
    "tgt": [
    0,
    8,
    12
    ],
    "span": 11
  },
  "rTailB": {
    "name": "tail base",
    "pos": [
    600,
    22,
    25
    ],
    "tgt": [
    0,
    22,
    25
    ],
    "span": 30
  },
  "rTailBQ": {
    "name": "tail base 3/4",
    "pos": [
    380,
    160,
    420
    ],
    "tgt": [
    0,
    18,
    22
    ],
    "span": 34
  },
  "rBelly": {
    "name": "belly",
    "pos": [
    600,
    22,
    -5
    ],
    "tgt": [
    0,
    22,
    -5
    ],
    "span": 30
  },
  "rHeadR": {
    "name": "head other side",
    "pos": [
    -600,
    22,
    -45
    ],
    "tgt": [
    0,
    22,
    -45
    ],
    "span": 28
  },
  "rHeadClose": {
    "name": "head close 3/4",
    "pos": [
    300,
    220,
    -380
    ],
    "tgt": [
    0,
    14,
    -48
    ],
    "span": 22
  },
  "rLegs": {
    "name": "legs",
    "pos": [
    600,
    26,
    6
    ],
    "tgt": [
    0,
    26,
    6
    ],
    "span": 34
  },
  "bellyS": {
    "name": "belly side",
    "pos": [
    300,
    16,
    2
    ],
    "tgt": [
    0,
    16,
    2
    ],
    "span": 20
  },
  "bellyQ": {
    "name": "belly 3/4 low",
    "pos": [
    240,
    10,
    -200
    ],
    "tgt": [
    0,
    14,
    2
    ],
    "span": 22
  },
  "bellyF": {
    "name": "front low",
    "pos": [
    30,
    8,
    -300
    ],
    "tgt": [
    0,
    14,
    0
    ],
    "span": 20
  },
  "jx": {
    "name": "junction top",
    "pos": [
    160,
    200,
    200
    ],
    "tgt": [
    0,
    12,
    20
    ],
    "span": 14
  },
  "jxL": {
    "name": "junction side",
    "pos": [
    300,
    14,
    20
    ],
    "tgt": [
    0,
    14,
    20
    ],
    "span": 12
  },
  "jxR": {
    "name": "junction other side",
    "pos": [
    -300,
    14,
    20
    ],
    "tgt": [
    0,
    14,
    20
    ],
    "span": 12
  },
  "hbL": {
    "name": "rump front L",
    "pos": [
    300,
    60,
    -40
    ],
    "tgt": [
    0,
    20,
    12
    ],
    "span": 12
  },
  "hbR": {
    "name": "rump front R",
    "pos": [
    -300,
    60,
    -40
    ],
    "tgt": [
    0,
    20,
    12
    ],
    "span": 12
  },
  "hbT": {
    "name": "rump top",
    "pos": [
    20,
    300,
    -30
    ],
    "tgt": [
    0,
    0,
    12
    ],
    "span": 14
  },
  "spotA": {
    "name": "front low, +x",
    "pos": [
    3.8,
    5,
    -300
    ],
    "tgt": [
    3.8,
    5,
    0
    ],
    "span": 5
  },
  "spotB": {
    "name": "front low, -x",
    "pos": [
    -3.8,
    5,
    -300
    ],
    "tgt": [
    -3.8,
    5,
    0
    ],
    "span": 5
  },
  "spotW": {
    "name": "front low wide",
    "pos": [
    0,
    8,
    -300
    ],
    "tgt": [
    0,
    8,
    0
    ],
    "span": 12
  },
  "rLegQ": {
    "name": "legs 3/4",
    "pos": [
    400,
    200,
    -300
    ],
    "tgt": [
    0,
    26,
    6
    ],
    "span": 36
  },
  "rLegQ2": {
    "name": "legs 3/4 other",
    "pos": [
    -400,
    200,
    -300
    ],
    "tgt": [
    0,
    26,
    6
    ],
    "span": 36
  },
  "rLegT": {
    "name": "legs top",
    "pos": [
    0.01,
    600,
    6
    ],
    "tgt": [
    0,
    0,
    6
    ],
    "span": 40
  },
  "rLegB": {
    "name": "legs rear",
    "pos": [
    -120,
    120,
    600
    ],
    "tgt": [
    0,
    26,
    6
    ],
    "span": 36
  },
  "haunchL": {
    "name": "haunch L",
    "pos": [
    300,
    10,
    10
    ],
    "tgt": [
    0,
    10,
    10
    ],
    "span": 15
  },
  "haunchR": {
    "name": "haunch R",
    "pos": [
    -300,
    10,
    10
    ],
    "tgt": [
    0,
    10,
    10
    ],
    "span": 15
  },
  "haunchQ": {
    "name": "haunch 3/4",
    "pos": [
    240,
    60,
    160
    ],
    "tgt": [
    0,
    10,
    12
    ],
    "span": 17
  }
};
window.__LM_triceratops = {
  "groups": [
  {
    "name": "Trunk (hips > body > shoulder)",
    "color": "#1f77b4",
    "bones": [
    "body",
    "shoulder",
    "shoulder2"
    ]
  },
  {
    "name": "Rump cube (Hipsbone)",
    "color": "#d62728",
    "bones": [
    "Hipsbone"
    ]
  },
  {
    "name": "Belly chain",
    "color": "#ff7f0e",
    "bones": [
    "chest",
    "belly",
    "belly2",
    "tailUnder"
    ]
  },
  {
    "name": "Tail",
    "color": "#9467bd",
    "bones": [
    "tail1",
    "tail2",
    "tail3",
    "tail4"
    ]
  },
  {
    "name": "Hind leg",
    "color": "#111111",
    "bones": [
    "thighRight",
    "calfRight",
    "ankleRight",
    "footRightRear"
    ]
  },
  {
    "name": "Fore leg",
    "color": "#2ca02c",
    "bones": [
    "deltRight",
    "bicepRight",
    "forearmRight",
    "footRightFront"
    ]
  }
  ],
  "joints": [
  {
    "bone": "hips",
    "label": "hips pivot",
    "dx": -90,
    "dy": -70
  },
  {
    "bone": "Hipsbone",
    "label": "rump cube pivot",
    "dx": -40,
    "dy": -90
  },
  {
    "bone": "body",
    "label": "body pivot",
    "dx": 30,
    "dy": -80
  },
  {
    "bone": "shoulder",
    "label": "shoulder pivot",
    "dx": 20,
    "dy": -60
  },
  {
    "bone": "tail1",
    "label": "tail1",
    "dx": -60,
    "dy": -50
  },
  {
    "bone": "tail2",
    "label": "tail2",
    "dx": -50,
    "dy": -40
  },
  {
    "bone": "tail3",
    "label": "tail3",
    "dx": -40,
    "dy": -36
  },
  {
    "bone": "tail4",
    "label": "tail4",
    "dx": -30,
    "dy": -30
  },
  {
    "bone": "thighRight",
    "label": "hip joint",
    "dx": 30,
    "dy": 30
  },
  {
    "bone": "calfRight",
    "label": "knee",
    "dx": 40,
    "dy": 10
  },
  {
    "bone": "ankleRight",
    "label": "hock",
    "dx": -70,
    "dy": 20
  },
  {
    "bone": "footRightRear",
    "label": "hind foot",
    "dx": -90,
    "dy": 10
  },
  {
    "bone": "deltRight",
    "label": "shoulder joint",
    "dx": 40,
    "dy": -30
  },
  {
    "bone": "bicepRight",
    "label": "upper arm",
    "dx": 50,
    "dy": 0
  },
  {
    "bone": "forearmRight",
    "label": "elbow",
    "dx": 50,
    "dy": 10
  },
  {
    "bone": "footRightFront",
    "label": "fore foot",
    "dx": 40,
    "dy": 10
  },
  {
    "bone": "neck1",
    "label": "neck base",
    "dx": 20,
    "dy": -70
  },
  {
    "bone": "head",
    "label": "head pivot",
    "dx": 10,
    "dy": -90
  }
  ],
  "segs": [
  [
  "hip joint",
  "knee"
  ],
  [
  "knee",
  "hock"
  ],
  [
  "hock",
  "hind foot"
  ],
  [
  "shoulder joint",
  "elbow"
  ],
  [
  "elbow",
  "fore foot"
  ],
  [
  "tail1",
  "tail2"
  ],
  [
  "tail2",
  "tail3"
  ],
  [
  "tail3",
  "tail4"
  ],
  [
  "hips pivot",
  "shoulder pivot"
  ]
  ],
  "view": {
    "pos": [
    400,
    20,
    2
    ],
    "tgt": [
    0,
    20,
    2
    ],
    "span": 32
  }
};
window.__LM_tyrannosaurus = {
  "groups": [
  {
    "name": "Trunk (hips > shoulders > chest)",
    "color": "#1f77b4",
    "bones": [
    "hips",
    "shoulders",
    "shoulderUnder",
    "chest"
    ]
  },
  {
    "name": "Belly",
    "color": "#ff7f0e",
    "bones": [
    "belly1",
    "belly2",
    "tailLower"
    ]
  },
  {
    "name": "Tail",
    "color": "#9467bd",
    "bones": [
    "tail1",
    "tail2",
    "tail3",
    "tail4"
    ]
  },
  {
    "name": "Leg (hangs from root)",
    "color": "#111111",
    "bones": [
    "thighRight",
    "calfRight",
    "ankleRight",
    "footRight"
    ]
  },
  {
    "name": "Arm",
    "color": "#2ca02c",
    "bones": [
    "bicepRight",
    "forearmRight",
    "rightMiddleFinger",
    "rightIndexFinger"
    ]
  },
  {
    "name": "Neck and throat",
    "color": "#d62728",
    "bones": [
    "neck1",
    "neck2",
    "neck3_cube",
    "bone",
    "throat1",
    "throat2",
    "throat3",
    "throat4"
    ]
  },
  {
    "name": "Head and jaw",
    "color": "#17becf",
    "bones": [
    "head",
    "head2",
    "jawLower1",
    "jawLower2",
    "jawLower3",
    "jawUpper1",
    "jawUpper2",
    "snout1",
    "snout2",
    "snout3"
    ]
  }
  ],
  "joints": [
  {
    "bone": "hips",
    "label": "hips pivot",
    "dx": -30,
    "dy": -90
  },
  {
    "bone": "shoulders",
    "label": "shoulders pivot",
    "dx": 10,
    "dy": -90
  },
  {
    "bone": "chest",
    "label": "chest",
    "dx": -40,
    "dy": 70
  },
  {
    "bone": "belly2",
    "label": "belly2",
    "dx": -20,
    "dy": 80
  },
  {
    "bone": "tail1",
    "label": "tail1",
    "dx": -20,
    "dy": -70
  },
  {
    "bone": "tail2",
    "label": "tail2",
    "dx": -20,
    "dy": -60
  },
  {
    "bone": "tail3",
    "label": "tail3",
    "dx": -20,
    "dy": -50
  },
  {
    "bone": "tail4",
    "label": "tail4",
    "dx": -20,
    "dy": -40
  },
  {
    "bone": "thighRight",
    "label": "hip joint",
    "dx": -110,
    "dy": 20
  },
  {
    "bone": "calfRight",
    "label": "knee",
    "dx": 50,
    "dy": 30
  },
  {
    "bone": "ankleRight",
    "label": "ankle",
    "dx": -80,
    "dy": 20
  },
  {
    "bone": "footRight",
    "label": "foot",
    "dx": -70,
    "dy": 20
  },
  {
    "bone": "bicepRight",
    "label": "arm joint",
    "dx": -90,
    "dy": 50
  },
  {
    "bone": "neck1",
    "label": "neck1",
    "dx": -10,
    "dy": -80
  },
  {
    "bone": "neck2",
    "label": "neck2",
    "dx": 30,
    "dy": 60
  },
  {
    "bone": "neck3",
    "label": "neck3",
    "dx": 0,
    "dy": -70
  },
  {
    "bone": "head",
    "label": "head pivot",
    "dx": 10,
    "dy": -90
  },
  {
    "bone": "jawLower1",
    "label": "jaw hinge",
    "dx": 20,
    "dy": 70
  }
  ],
  "segs": [
  [
  "hip joint",
  "knee"
  ],
  [
  "knee",
  "ankle"
  ],
  [
  "ankle",
  "foot"
  ],
  [
  "tail1",
  "tail2"
  ],
  [
  "tail2",
  "tail3"
  ],
  [
  "tail3",
  "tail4"
  ],
  [
  "hips pivot",
  "shoulders pivot"
  ],
  [
  "neck1",
  "head pivot"
  ]
  ],
  "view": {
    "pos": [
    600,
    34,
    15
    ],
    "tgt": [
    0,
    34,
    15
    ],
    "span": 60
  }
};
window.__pal = {
  "Hipsbone": 16726832,
  "body": 3458905,
  "shoulder": 51134,
  "shoulder2": 3190983,
  "chest": 16763904,
  "belly": 16749824,
  "belly2": 11490014,
  "tailUnder": 16723285,
  "tail1": 31487,
  "tail2": 5949690,
  "tail3": 5789398,
  "tail4": 10650718,
  "thighLeft": 16777215,
  "thighRight": 16777215,
  "calfLeft": 9342611,
  "calfRight": 9342611,
  "ankleLeft": 3815996,
  "ankleRight": 3815996,
  "footLeftRear": 0,
  "footRightRear": 0
};
window.__checks = function(animName, opts) {
  opts = opts || {
  };
  const p = Preview.selected || main_preview;
  const saved = window.__camSave(p);
  const win = {
  };
  if (opts.t0 !== undefined) win.t0 = opts.t0;
  if (opts.t1 !== undefined) win.t1 = opts.t1;
  const len = Animation.all.find(x => x.name === animName).length;
  const w0 = opts.t0 || 0, w1 = opts.t1 === undefined ? len : opts.t1;
  if (!(w0 >= 0 && w0 < w1 && w0 <= len)) throw new Error('checks: the window ' + w0 + ' to ' + w1 + ' s is not inside the clip (0 to ' + len + ' s)');
  if (opts.cubes) win.cubes = true;
  const out = {
    clip: animName, settings: 'bind pose as baseline for exposure, seams, poke and poke_joint (a bone and its direct parent); every 0.05 s; window ' + w0 + ' to ' + w1 + ' s of ' + len + ' s (jank: its own curves in that window)'
  };
  try {
    out.exposure = window.__exposure(animName, win);
    out.seams = window.__connCheck(animName, win);
    out.jank = window.__jank(animName, win);
    out.poke = window.__pokeCheck(animName, win);
    out.poke_joint = window.__pokeCheck(animName, Object.assign({family: true}, win));
  }
  finally {
    window.__camRestore(saved);
  }
  return out;
};
window.__roleOf = function(name) {
  const n = String(name || '');
  const side = /Left/.test(n) ? 'left ' : /Right/.test(n) ? 'right ' : /[a-z]L\d*$/.test(n) ? 'left ' : /[a-z]R\d*$/.test(n) ? 'right ' : '';
  const rules = [[/teeth|tooth/i, 'teeth'], [/claw/i, 'claw'], [/finger/i, 'finger'], [/forearm/i, 'forearm'], [/bicep/i, 'upper arm'], [/thigh/i, 'thigh (upper hind leg; upper foreleg on a quadruped front limb)'], [/calf/i, 'shin'], [/ankle/i, 'metatarsus (hock to toes)'], [/foot/i, 'foot (toes on the ground)'], [/jawlower|jawLower/i, 'lower jaw'], [/jawupper|jawUpper|snout|nose|muzzle/i, 'upper jaw / snout'], [/throat/i, 'throat (underside of the neck)'], [/neck/i, 'neck'], [/head/i, 'skull'], [/frill/i, 'frill'], [/horn/i, 'horn'], [/crest/i, 'crest (ridge over the eye)'], [/beak/i, 'beak'], [/eye/i, 'eye'], [/tailunder|tailLower/i, 'underside of the tail base'], [/tail/i, 'tail'], [/hipsbone/i, 'rump'], [/hips/i, 'hips / pelvis'], [/belly/i, 'belly'], [/chest/i, 'chest'], [/shoulderunder/i, 'underside of the shoulders'], [/shoulder/i, 'shoulders'], [/body/i, 'trunk'], [/root/i, 'root']];
  for (const [rx, label] of rules) if (rx.test(n)) return side + label;
  return '';
};
window.__modelMap = function(outDir, opts) {
  opts = opts || {
  };
  const fs = require('fs');
  if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, {recursive: true});
  const r2 = v => Math.round(v * 100) / 100;
  const r1 = v => Math.round(v * 10) / 10;
  const saved = window.__camSave(Preview.selected || main_preview);
  let out;
  try {
    Animator.showDefaultPose();
    scene.updateMatrixWorld(true);
    const cubes = Cube.all.filter(c => c.mesh && c.parent);
    const num = c => Cube.all.indexOf(c) + 1;
    const lb = cubes.map(c => { const pos = c.mesh.geometry.attributes.position; const b = new THREE.Box3(); const v = new THREE.Vector3(); for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); b.expandByPoint(v); } return b; });
    const W = cubes.map(c => c.mesh.matrixWorld.clone());
    const Wi = W.map(m => m.clone().invert());
    const ctr = lb.map((b, k) => b.getCenter(new THREE.Vector3()).applyMatrix4(W[k]));
    const rad = lb.map(b => b.getSize(new THREE.Vector3()).length() / 2);
    const boneOf = c => c.parent;
    const chainUp = g => { const a = []; let x = g; while (x && x.name) { a.push(x); x = x.parent; } return a; };
    const hasCubes = g => cubes.some(c => c.parent === g);
    const nearAnc = g => { let x = g.parent; while (x && x.name) { if (hasCubes(x)) return x; x = x.parent; } return null; };
    const rel = (ci, cj) => { const a = boneOf(ci), b = boneOf(cj); if (a === b) return 'same bone'; if (nearAnc(a) === b || nearAnc(b) === a) return 'joint'; if (chainUp(a).includes(b) || chainUp(b).includes(a)) return 'same chain'; return 'neighbour'; };
    const dirs = [];
    const ND = opts.dirs || 62;
    for (let k = 0; k < ND; k++) { const y = 1 - 2 * (k + 0.5) / ND; const rr = Math.sqrt(1 - y * y); const ph = k * 2.399963229728653; dirs.push(new THREE.Vector3(Math.cos(ph) * rr, y, Math.sin(ph) * rr)); }
    const hitT = (j, o, d) => { const b = lb[j]; let t0 = 1e-4, t1 = 1e9; const oo = [o.x, o.y, o.z], dd = [d.x, d.y, d.z], mn = [b.min.x, b.min.y, b.min.z], mx = [b.max.x, b.max.y, b.max.z]; for (let a = 0; a < 3; a++) { if (Math.abs(dd[a]) < 1e-9) { if (oo[a] < mn[a] || oo[a] > mx[a]) return -1; } else { let ta = (mn[a] - oo[a]) / dd[a], tb = (mx[a] - oo[a]) / dd[a]; if (ta > tb) { const s = ta; ta = tb; tb = s; } if (ta > t0) t0 = ta; if (tb < t1) t1 = tb; if (t0 > t1) return -1; } } return t0; };
    const lo = new THREE.Vector3(), ld = new THREE.Vector3();
    const firstHit = (i, P, d, near) => { let best = -1, bt = 1e9; for (const j of near) { lo.copy(P).applyMatrix4(Wi[j]); ld.copy(d).transformDirection(Wi[j]); const t = hitT(j, lo, ld); if (t >= 0 && t < bt) { bt = t; best = j; } } return best; };
    const FACES = [['north', 2, -1, 0, 1], ['south', 2, 1, 0, 1], ['east', 0, 1, 2, 1], ['west', 0, -1, 2, 1], ['up', 1, 1, 0, 2], ['down', 1, -1, 0, 2]];
    const AX = [['west', 'east'], ['down', 'up'], ['north', 'south']];
    const G = opts.grid || 6;
    const cubeOut = cubes.map((c, i) => {
      const near = []; for (let j = 0; j < cubes.length; j++) if (j !== i) near.push(j);
      const b = lb[i]; const mn = [b.min.x, b.min.y, b.min.z], mx = [b.max.x, b.max.y, b.max.z];
      const faces = {
      };
      FACES.forEach(([fname, ax, sgn, ua, va]) => {
        const nL = new THREE.Vector3(); nL.setComponent(ax, sgn); const nW = nL.clone().transformDirection(W[i]);
        const use = dirs.filter(d => d.dot(nW) > 0.1);
        const rows = []; let vis = 0; const cover = {
        }; const half = {u0: [0, 0], u1: [0, 0], v0: [0, 0], v1: [0, 0]};
        for (let v = 0; v < G; v++) {
          let row = '';
          for (let u = 0; u < G; u++) {
            const p = [0, 0, 0]; p[ax] = sgn > 0 ? mx[ax] : mn[ax]; p[ua] = mn[ua] + (mx[ua] - mn[ua]) * (u + 0.5) / G; p[va] = mn[va] + (mx[va] - mn[va]) * (v + 0.5) / G;
            const P = new THREE.Vector3(p[0], p[1], p[2]).applyMatrix4(W[i]).addScaledVector(nW, 0.02);
            let seen = false;
            for (const d of use) { if (firstHit(i, P, d, near) < 0) { seen = true; break; } }
            if (!seen) { const j = firstHit(i, P, nW, near); if (j >= 0) cover[num(cubes[j])] = (cover[num(cubes[j])] || 0) + 1; }
            row += seen ? '#' : '.'; if (seen) vis++;
            const hu = u < G / 2 ? 'u0' : 'u1', hv = v < G / 2 ? 'v0' : 'v1'; half[hu][1]++; half[hv][1]++; if (seen) { half[hu][0]++; half[hv][0]++; }
          }
          rows.push(row);
        }
        const frac = vis / (G * G);
        const state = frac === 0 ? 'hidden' : frac >= 0.97 ? 'open' : 'partly';
        const where = [];
        if (state === 'partly') { [['u0', AX[ua][0]], ['u1', AX[ua][1]], ['v0', AX[va][0]], ['v1', AX[va][1]]].forEach(([h, nm]) => { const f = half[h][0] / half[h][1]; if (f <= 0.25) where.push('hidden toward ' + nm); else if (f >= 0.9) where.push('open toward ' + nm); }); }
        const cov = Object.entries(cover).sort((x, y) => y[1] - x[1]).map(e => Number(e[0]));
        const sz = [mx[ua] - mn[ua], mx[va] - mn[va]];
        faces[fname] = {state, visible: r2(frac), size: [r1(sz[0]), r1(sz[1])], where, covered_by: cov, mask: rows.join('/'), mask_axes: AX[ua][0] + '>' + AX[ua][1] + ' across, ' + AX[va][0] + '>' + AX[va][1] + ' per row'};
      });
      const box = new THREE.Box3().setFromObject(c.mesh);
      const role = (opts.roles && opts.roles[num(c)]) || window.__roleOf(c.parent.name) || (c.parent.parent && window.__roleOf(c.parent.parent.name) ? 'part of the ' + window.__roleOf(c.parent.parent.name) : '');
      const pv = c.parent.origin || [0, 0, 0];
      const rot = (c.rotation || [0, 0, 0]).map(r1);
      const wc = box.getCenter(new THREE.Vector3());
      return {n: num(c), name: c.name, bone: c.parent.name, role, size: [r1(mx[0] - mn[0]), r1(mx[1] - mn[1]), r1(mx[2] - mn[2])], from: c.from.map(r2), to: c.to.map(r2), inflate: r2(c.inflate || 0), rotation: rot, rotation_origin: (c.origin || [0, 0, 0]).map(r2), bone_pivot: pv.map(r2), from_pivot_min: [0, 1, 2].map(a => r1(c.from[a] - (c.inflate || 0) - pv[a])), from_pivot_max: [0, 1, 2].map(a => r1(c.to[a] + (c.inflate || 0) - pv[a])), world_centre: [r1(wc.x), r1(wc.y), r1(wc.z)], world_min: [r1(box.min.x), r1(box.min.y), r1(box.min.z)], world_max: [r1(box.max.x), r1(box.max.y), r1(box.max.z)], faces};
    });
    const N = 4;
    const vol = lb.map(b => { const pts = []; for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) for (let k = 0; k <= N; k++) pts.push(new THREE.Vector3(b.min.x + (b.max.x - b.min.x) * i / N, b.min.y + (b.max.y - b.min.y) * j / N, b.min.z + (b.max.z - b.min.z) * k / N)); return pts; });
    const p = new THREE.Vector3();
    const depth = (i, j) => { let best = 0; const b = lb[j]; for (const s of vol[i]) { p.copy(s).applyMatrix4(W[i]).applyMatrix4(Wi[j]); const d = Math.min(p.x - b.min.x, b.max.x - p.x, p.y - b.min.y, b.max.y - p.y, p.z - b.min.z, b.max.z - p.z); if (d > best) best = d; } return best; };
    const gap = (i, j) => { let best = 1e9; const b = lb[j]; for (const s of vol[i]) { p.copy(s).applyMatrix4(W[i]).applyMatrix4(Wi[j]); const dx = Math.max(b.min.x - p.x, 0, p.x - b.max.x), dy = Math.max(b.min.y - p.y, 0, p.y - b.max.y), dz = Math.max(b.min.z - p.z, 0, p.z - b.max.z); const d = Math.sqrt(dx * dx + dy * dy + dz * dz); if (d < best) best = d; } return best; };
    const contacts = [];
    const reach = opts.reach === undefined ? 1.0 : opts.reach;
    for (let i = 0; i < cubes.length; i++) for (let j = i + 1; j < cubes.length; j++) {
      if (cubes[i].parent === cubes[j].parent) continue;
      if (ctr[i].distanceTo(ctr[j]) > rad[i] + rad[j] + reach) continue;
      const g = Math.min(gap(i, j), gap(j, i));
      if (g > reach) continue;
      const dp = Math.max(depth(i, j), depth(j, i));
      contacts.push({a: num(cubes[i]), b: num(cubes[j]), bones: [cubes[i].parent.name, cubes[j].parent.name], relation: rel(cubes[i], cubes[j]), overlap_px: r2(dp), gap_px: r2(g), kind: g > 0.05 ? (rel(cubes[i], cubes[j]) === 'neighbour' ? 'near, not touching' : 'open seam at rest') : dp < 0.3 ? 'touching' : 'overlapping'});
    }
    const groups = Group.all.filter(g => g.name);
    const wp = g => { const v = new THREE.Vector3(); g.mesh.getWorldPosition(v); return v; };
    const bones = groups.map(g => { const v = wp(g); const mine = cubes.filter(c => c.parent === g).map(num); return {name: g.name, parent: g.parent && g.parent.name ? g.parent.name : null, nearest_parent_with_cubes: nearAnc(g) ? nearAnc(g).name : null, depth: chainUp(g).length - 1, pivot: [r1(v.x), r1(v.y), r1(v.z)], role: window.__roleOf(g.name), cubes: mine, children: groups.filter(x => x.parent === g).map(x => x.name)}; });
    const inside = (v, k) => { p.copy(v).applyMatrix4(Wi[k]); const b = lb[k]; return Math.min(p.x - b.min.x, b.max.x - p.x, p.y - b.min.y, b.max.y - p.y, p.z - b.min.z, b.max.z - p.z); };
    const joints = [];
    groups.forEach(g => {
      const par = nearAnc(g);
      if (!par || !hasCubes(g)) return;
      const v = wp(g);
      const mineIdx = cubes.map((c, k) => c.parent === g ? k : -1).filter(k => k >= 0);
      const parIdx = cubes.map((c, k) => c.parent === par ? k : -1).filter(k => k >= 0);
      const cs = contacts.filter(c => (c.bones[0] === g.name && c.bones[1] === par.name) || (c.bones[1] === g.name && c.bones[0] === par.name));
      const buried = [];
      cubeOut.forEach(co => { if (co.bone !== g.name) return; Object.entries(co.faces).forEach(([fn, f]) => { if (f.state !== 'open' && f.covered_by.some(nn => cubeOut.find(x => x.n === nn && x.bone === par.name))) buried.push('#' + co.n + ' ' + fn + ' ' + (f.state === 'hidden' ? 'hidden' : Math.round((1 - f.visible) * 100) + '% hidden')); }); });
      const parentBuried = [];
      cubeOut.forEach(co => { if (co.bone !== par.name) return; Object.entries(co.faces).forEach(([fn, f]) => { if (f.state !== 'open' && f.covered_by.some(nn => cubeOut.find(x => x.n === nn && x.bone === g.name))) parentBuried.push('#' + co.n + ' ' + fn + ' ' + (f.state === 'hidden' ? 'hidden' : Math.round((1 - f.visible) * 100) + '% hidden')); }); });
      joints.push({bone: g.name, parent: par.name, role: window.__roleOf(g.name), pivot: [r1(v.x), r1(v.y), r1(v.z)], pivot_depth_in_own_cubes: r1(Math.max.apply(null, mineIdx.map(k => inside(v, k)))), pivot_depth_in_parent_cubes: r1(Math.max.apply(null, parIdx.map(k => inside(v, k)))), touching_pairs: cs.length, overlap_px: cs.length ? Math.max.apply(null, cs.map(c => c.overlap_px)) : 0, gap_px: cs.length ? Math.min.apply(null, cs.map(c => c.gap_px)) : null, faces_of_this_bone_buried_in_parent: buried, faces_of_parent_buried_in_this_bone: parentBuried});
    });
    const cnt = {open: 0, partly: 0, hidden: 0};
    cubeOut.forEach(c => Object.values(c.faces).forEach(f => { cnt[f.state]++; }));
    out = {model: Project.name, made: 'bind pose; faces from ' + ND + ' directions on a ' + G + ' x ' + G + ' grid per face (no ground); contacts within ' + reach + ' model px', counts: {bones: bones.length, cubes: cubeOut.length, faces: cnt, joints: joints.length, contacts: contacts.length, open_seams_at_rest: contacts.filter(c => c.kind === 'open seam at rest').length}, bones, cubes: cubeOut, joints, contacts};
  }
  finally {
    window.__camRestore(saved);
  }
  fs.writeFileSync(outDir + '/model_map.json', JSON.stringify(out, null, 1));
  const L = [];
  L.push('# Model map: ' + out.model, '', out.made + '.', '', 'Counts: ' + out.counts.bones + ' bones, ' + out.counts.cubes + ' cubes, ' + out.counts.joints + ' joints; faces ' + out.counts.faces.open + ' open, ' + out.counts.faces.partly + ' partly hidden, ' + out.counts.faces.hidden + ' hidden; ' + out.counts.contacts + ' cube pairs within reach, ' + out.counts.open_seams_at_rest + ' of them an open seam at rest.', '', 'Cube numbers are the numbers on the cube-map pictures. Face names are Blockbench names in the cube\'s own axes: north = -z, south = +z, east = +x, west = -x. A mask row reads `#` seen, `.` never seen. Sizes include the inflate. From, To, the rotation and the bone pivot are the values of the model file (Blockbench editor axes); "reach from the bone pivot" is how far the cube extends from the joint it turns on, before its own rotation; the world box is measured in the scene at rest.', '', '## Bones', '');
  const kids = {
  };
  out.bones.forEach(b => { (kids[b.parent || ''] = kids[b.parent || ''] || []).push(b); });
  const walk = (b, d) => { L.push('  '.repeat(d) + '- `' + b.name + '`' + (b.role ? ' (' + b.role + ')' : '') + ' pivot [' + b.pivot.join(', ') + ']' + (b.cubes.length ? ' cubes ' + b.cubes.map(n => '#' + n).join(' ') : ' no cubes')); (kids[b.name] || []).forEach(k => walk(k, d + 1)); };
  (kids[''] || []).forEach(b => walk(b, 0));
  L.push('', '## Joints', '', '| Bone | Turns on | Pivot | Pivot inside own / parent cubes (px, negative = outside) | Overlap at rest | Gap at rest | Faces of this bone the parent hides | Faces of the parent this bone hides |', '| --- | --- | --- | --- | --- | --- | --- | --- |');
  out.joints.forEach(j => L.push('| `' + j.bone + '`' + (j.role ? ' ' + j.role : '') + ' | `' + j.parent + '` | ' + j.pivot.join(', ') + ' | ' + j.pivot_depth_in_own_cubes + ' / ' + j.pivot_depth_in_parent_cubes + ' | ' + (j.touching_pairs ? j.overlap_px + ' px' : 'no contact') + ' | ' + (j.gap_px === null ? '' : j.gap_px + ' px') + ' | ' + (j.faces_of_this_bone_buried_in_parent.join('; ') || 'none') + ' | ' + (j.faces_of_parent_buried_in_this_bone.join('; ') || 'none') + ' |'));
  L.push('', '## Cubes', '', '| # | Bone | What it is | Size x y z | From | To | Reach from the bone pivot, x y z (min to max) | Own rotation | Inflate | World box at rest (min; max) | Faces |', '| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |');
  const ft = (fn, f) => fn + ' ' + (f.state === 'open' ? 'open' : f.state === 'hidden' ? 'HIDDEN' + (f.covered_by.length ? ' by ' + f.covered_by.slice(0, 3).map(n => '#' + n).join(' ') : '') : 'partly ' + Math.round(f.visible * 100) + '% seen' + (f.where.length ? ' (' + f.where.join(', ') + ')' : '') + (f.covered_by.length ? ' by ' + f.covered_by.slice(0, 3).map(n => '#' + n).join(' ') : ''));
  out.cubes.forEach(c => L.push('| ' + c.n + ' | `' + c.bone + '` | ' + (c.role || '?') + ' | ' + c.size.join(' x ') + ' | ' + c.from.join(', ') + ' | ' + c.to.join(', ') + ' | ' + [0, 1, 2].map(a => c.from_pivot_min[a] + ' to ' + c.from_pivot_max[a]).join('; ') + ' | ' + (c.rotation.some(v => v) ? c.rotation.join(', ') : 'none') + ' | ' + (c.inflate || 'none') + ' | ' + c.world_min.join(', ') + '; ' + c.world_max.join(', ') + ' | ' + Object.entries(c.faces).map(e => ft(e[0], e[1])).join('; ') + ' |'));
  L.push('', '## Seams and contacts at rest', '', 'Every pair of cubes on different bones that is within ' + (opts.reach === undefined ? 1 : opts.reach) + ' model px. "Open seam at rest" is a gap between cubes of one chain that the default model already has: a clip may show a seam of that size there. "Near, not touching" is two parts of different chains that pass close (a thigh beside the belly, teeth under the upper jaw).', '', '| Cubes | Bones | Relation | Kind | Overlap px | Gap px |', '| --- | --- | --- | --- | --- | --- |');
  const order = {'open seam at rest': 0, 'near, not touching': 1, touching: 2, overlapping: 3};
  out.contacts.slice().sort((x, y) => order[x.kind] - order[y.kind] || y.gap_px - x.gap_px || x.overlap_px - y.overlap_px).forEach(c => L.push('| #' + c.a + ' / #' + c.b + ' | `' + c.bones[0] + '` / `' + c.bones[1] + '` | ' + c.relation + ' | ' + c.kind + ' | ' + c.overlap_px + ' | ' + c.gap_px + ' |'));
  L.push('');
  fs.writeFileSync(outDir + '/model_map.md', L.join('\n'));
  return out.counts;
};
window.__limbCheck = function(animName, opts) {
  opts = opts || {
  };
  const a = Animation.all.find(x => x.name === animName);
  a.select();
  const saved = window.__camSave(Preview.selected || main_preview);
  const r1 = v => Math.round(v * 10) / 10;
  const out = {inside: [], sockets: [], channels: []};
  try {
    const cubes = Cube.all.filter(c => c.mesh && c.parent);
    const lb = cubes.map(c => { const pos = c.mesh.geometry.attributes.position; const b = new THREE.Box3(); const v = new THREE.Vector3(); for (let i = 0; i < pos.count; i++) { v.fromBufferAttribute(pos, i); b.expandByPoint(v); } return b; });
    const N = 5;
    const pts = lb.map(b => { const r = []; for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) for (let k = 0; k <= N; k++) r.push(new THREE.Vector3(b.min.x + (b.max.x - b.min.x) * i / N, b.min.y + (b.max.y - b.min.y) * j / N, b.min.z + (b.max.z - b.min.z) * k / N)); return r; });
    const up = g => { const r = []; let x = g.parent; while (x && x.name) { r.push(x); x = x.parent; } return r; };
    const pairs = [];
    for (let i = 0; i < cubes.length; i++) for (let j = 0; j < cubes.length; j++) if (i !== j && up(cubes[i].parent).includes(cubes[j].parent)) pairs.push([i, j]);
    const p = new THREE.Vector3();
    const share = (i, j, W, Wi) => { const b = lb[j]; let cnt = 0; for (const s of pts[i]) { p.copy(s).applyMatrix4(W[i]).applyMatrix4(Wi[j]); if (p.x > b.min.x && p.x < b.max.x && p.y > b.min.y && p.y < b.max.y && p.z > b.min.z && p.z < b.max.z) cnt++; } return cnt / pts[i].length; };
    const mats = () => { scene.updateMatrixWorld(true); const W = cubes.map(c => c.mesh.matrixWorld.clone()); return [W, W.map(m => m.clone().invert())]; };
    Animator.showDefaultPose();
    const [W0, W0i] = mats();
    const bind = pairs.map(([i, j]) => share(i, j, W0, W0i));
    const sockets = opts.sockets || [];
    const loc = (n, body) => { const v = new THREE.Vector3(); Group.all.find(x => x.name === n).mesh.getWorldPosition(v); return Group.all.find(x => x.name === body).mesh.worldToLocal(v); };
    const sb = sockets.map(([n, body]) => loc(n, body));
    const ss = sockets.map(() => ({max: 0, at: 0, path: 0, turns: 0, last: null, lastD: null, start: null}));
    const worst = pairs.map(() => [0, 0, 0]);
    const bones = opts.bones || [];
    const ch = {
    };
    const dt = 0.05;
    const tA = Math.round((opts.t0 || 0) / dt) * dt, tB = opts.t1 === undefined ? a.length : opts.t1;
    for (let t = tA; t <= tB + 1e-6; t += dt) {
      Timeline.setTime(t);
      Animator.preview();
      const [W, Wi] = mats();
      pairs.forEach(([i, j], k) => { const s = share(i, j, W, Wi); if (s > worst[k][0]) { worst[k][0] = s; worst[k][1] = t; } if (s > bind[k] + 0.15) worst[k][2]++; });
      sockets.forEach(([n, body], k) => { const d = loc(n, body).sub(sb[k]); const s = ss[k]; if (!s.start) s.start = d.clone(); const m = d.length(); if (m > s.max) { s.max = m; s.at = t; } if (s.last) { const dd = d.clone().sub(s.last); s.path += dd.length(); if (dd.length() > 0.3) { if (s.lastD && dd.dot(s.lastD) < 0) s.turns++; s.lastD = dd; } } s.last = d.clone(); });
      bones.forEach(n => { const g = Group.all.find(x => x.name === n); if (!g) return; const ba = a.getBoneAnimator(g); ['position', 'rotation'].forEach(c => { const v = ba.interpolate(c) || [0, 0, 0]; const vv = [0, 1, 2].map(i => Number(v[i]) || 0); const key = n + ' ' + c; const o = ch[key] || (ch[key] = {min: vv.slice(), max: vv.slice(), path: 0, turns: 0, last: null, lastD: [0, 0, 0]}); for (let i = 0; i < 3; i++) { if (vv[i] < o.min[i]) o.min[i] = vv[i]; if (vv[i] > o.max[i]) o.max[i] = vv[i]; } if (o.last) { const d = vv.map((q, i) => q - o.last[i]); o.path += Math.hypot(d[0], d[1], d[2]); const th = c === 'position' ? 0.15 : 0.6; for (let i = 0; i < 3; i++) if (Math.abs(d[i]) > th) { if (o.lastD[i] && Math.sign(d[i]) !== Math.sign(o.lastD[i])) o.turns++; o.lastD[i] = d[i]; } } o.last = vv; }); });
    }
    const num = k => '#' + (Cube.all.indexOf(cubes[k]) + 1);
    pairs.forEach(([i, j], k) => { if (worst[k][0] > bind[k] + 0.15) out.inside.push([worst[k][0] - bind[k], cubes[i].parent.name + ' ' + num(i) + ' inside ' + cubes[j].parent.name + ' ' + num(j) + ': ' + Math.round(worst[k][0] * 100) + '% of its volume at ' + r1(worst[k][1]) + ' s (default pose ' + Math.round(bind[k] * 100) + '%; ' + worst[k][2] + ' ticks more than 15 points over)']); });
    out.inside = out.inside.sort((x, y) => y[0] - x[0]).map(e => e[1]);
    out.sockets = sockets.map(([n, body], k) => n + ' against ' + body + ': up to ' + r1(ss[k].max) + ' px from its default place at ' + r1(ss[k].at) + ' s (' + r1(ss[k].start.length()) + ' px at the window start), travels ' + r1(ss[k].path) + ' px, ' + ss[k].turns + ' changes of direction');
    out.channels = Object.entries(ch).map(([k, o]) => k + ': range ' + [0, 1, 2].map(i => r1(o.max[i] - o.min[i])).join(' / ') + ', path ' + r1(o.path) + ', turns ' + o.turns);
  }
  finally {
    window.__camRestore(saved);
  }
  return out;
};
