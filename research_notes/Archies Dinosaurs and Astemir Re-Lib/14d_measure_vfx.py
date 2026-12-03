"""Read resource data only. Run from the review directory with python -I."""
from pathlib import Path
import ast
import csv
import json
import math
import operator
import re
import struct
from collections import Counter
from itertools import groupby
from functools import lru_cache
from PIL import Image

OUT = Path(__file__).resolve().parent
ASSETS = Path("archies_jar/assets/ec_ad")
PARTICLES = ASSETS / "particles"
LIB = Path("astemir_jar/assets/astemirlib_re")

def compact(value):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":")) if isinstance(value, (list,dict,bool)) else str(value)

def write_csv(name, rows):
    columns = dict.fromkeys(k for row in rows for k in row)
    with (OUT / name).open("w", encoding="utf-8-sig", newline="") as out:
        writer = csv.DictWriter(out, fieldnames=columns)
        writer.writeheader()
        for row in rows:
            writer.writerow({k:compact(v) for k,v in row.items()})

def f32(x):
    return struct.unpack("f",struct.pack("f", x))[0]

@lru_cache(None)
def ticks(seconds, age=0):
    n = 0
    while age < f32(seconds):
        age = f32(age + f32(.05))
        n += 1
    return n

def count(rate, active, cap, life):
    # Source order: expire particles, test capacity, accumulate, fill free slots.
    live = []
    accumulator = 0
    total = 0
    for tick in range(ticks(active)):
        live = [t for t in live if t > tick]
        if len(live) < cap:
            due = f32(f32(rate * f32(.05)) + accumulator)
            accumulator = f32(due - int(due))
            births = min(cap-len(live), int(due))
            total += births
            for i in range(births):
                offset = f32(i / int(due))
                initial_age = f32(f32(1 - offset) / 20)
                live.append(tick + ticks(life, initial_age))
    return total

def simple(expr):
    # Interpret only literal arithmetic for display. Asset strings are never executed.
    ops = {ast.Mult:operator.mul,ast.Add:operator.add,ast.Sub:operator.sub,ast.Pow:operator.pow}
    def num(node):
        if isinstance(node, ast.Constant) and type(node.value) in (int,float):
            return node.value
        if isinstance(node, ast.BinOp) and type(node.op) in ops:
            return ops[type(node.op)](num(node.left), num(node.right))
        if isinstance(node,ast.UnaryOp) and isinstance(node.op,ast.USub):
            return -num(node.operand)
        raise ValueError
    expr = re.sub(r'math\.pow\(\(([^()]+)\), 2\)',r'((\1)**2)',expr)
    try:
        return f"{num(ast.parse(expr.strip(),mode='eval').body):.8g}"
    except (ValueError,SyntaxError):
        if re.search(r'(?:^|\*)0(?:\.0)?(?:\*|$)',expr.strip()) and '+' not in expr:
            return '0'
        return expr

def endpoint(size, curves, end, life):
    result=[]
    for axis in size:
        s=str(axis)
        for key,v in sorted(curves.items(),key=lambda kv:-len(kv[0])):
            if v["input"] == "v.particle_age":
                i = ( -2 if end else 1 ) if v["type"] == "catmull_rom" else ( -1 if end else 0 )
                s=re.sub(re.escape(key)+r'\b',str(v['nodes'][i]),s)
        s=s.replace("v.particle_age", str(life) if end else "0")
        result.append(simple(s))
    return result

def extent_range(expressions, curves):
    # In these size expressions each varying axis has at most one random input.
    # Linear random curves have extrema at knots; explicit random_n ranges are [0,1].
    results=[]
    for expression in expressions:
        s = expression
        knots = {0., 1.}
        names = set(re.findall(r'variable\.[a-zA-Z_0-9]+', s))
        inputs = set()
        for name in names:
            if name in curves:
                curve = curves[name]
                if not curve['input'].startswith('variable.particle_random_') or curve['type']!='linear':
                    break
                inputs.add(curve['input'])
                n = len(curve['nodes'])
                knots.update(i/(n-1) for i in range(n))
            else:
                inputs.add(name)
        else:
            if len(inputs)<=1 and all('particle_random_' in t for t in inputs):
                values=[]
                for k in knots:
                    e=s
                    for name in names:
                        v=k
                        if name in curves:
                            nodes=curves[name]['nodes']
                            t=k*(len(nodes)-1)
                            j=int(t)
                            v=nodes[j]+(t-j)*(nodes[min(j+1,len(nodes)-1)]-nodes[j])
                        e=re.sub(re.escape(name)+r'\b',str(v),e)
                    values.append(float(simple(e))*2)
                results.append([round(min(values),8),round(max(values),8)])
                continue
        results.append("2*("+s+")")
    return results

def particle(path):
    raw=json.loads(path.read_text())
    row={"file":path.as_posix()}
    if "particle_effect" not in raw:
        row.update(source_keys="textures; DustPillarParticle.java:14-37",rate="one per accepted provider call",emitter_lifetime="n/a",shape="point (provider xyz)",particle_life_s="20-39 ticks (1-1.95 s)",speed="(gaussian/30, supplied y + gaussian/2, gaussian/30)",texture=raw['textures'],notes="TerrainParticle(blockstate); other motion, tint, size, UV, lighting and material inherited from Minecraft; no local implementation.")
        return row
    data=raw["particle_effect"]
    c={k.split(":")[1]:v for k,v in data["components"].items()}
    render=data["description"]["basic_render_parameters"]
    def entry(prefix):
        k=next(k for k in c if k.startswith(prefix))
        return k[len(prefix):], c[k]
    rate_kind,rate=entry("emitter_rate_")
    life_kind,etime=entry("emitter_lifetime_") if "emitter_lifetime_once" not in c else ("once",c["emitter_lifetime_once"])
    shape,sh=entry("emitter_shape_")
    life=c["particle_lifetime_expression"]["max_lifetime"]
    dynamic=c.get("particle_motion_dynamic",{})
    coll=c.get("particle_motion_collision",{})
    b=c["particle_appearance_billboard"]
    uv=b.get("uv",{"texture_width":16,"texture_height":16,"uv":[0,0],"uv_size":[16,16]})
    flip=uv.get("flipbook",{})
    curves=data.get("curves",{})
    cap=rate.get("max_particles", rate.get("num_particles",20))
    active=etime.get("active_time",etime.get("activation_expression",1))
    lo,hi=(float(life),)*2 if isinstance(life,(int,float)) else sorted(map(float,re.findall(r'\d+(?:\.\d+)?',life)))
    if rate_kind=="steady":
        bounds=[count(rate['spawn_rate'],active,cap,t) for t in (hi,lo)]
    elif rate_kind=="instant":
        bounds=[cap,cap]
    else:
        bounds="manual in file; see ComponentType.java:25-46; ClientParticleEmitter.java:397-398"
    tex=render["texture"]
    path_hint=(ASSETS if tex.startswith('ec_ad:') else LIB) / (tex.split(':')[-1]+'.png')
    birth=endpoint(b['size'],curves,False,life)
    death=endpoint(b['size'],curves,True,life)
    row.update(source_keys="particle_effect.description.basic_render_parameters; particle_effect.components (minecraft: keys); particle_effect.curves; particle_effect.events",
               identifier=data["description"]["identifier"],rate_mode=rate_kind, rate=rate.get('spawn_rate',rate.get('num_particles','manual')),
               emitter_lifetime={life_kind:etime}, max_live=cap, full_window_births_no_early_expiry=bounds,
               shape=shape, shape_parameters=sh, direction=sh.get("direction","outwards"), offset=sh.get("offset",[0,0,0]),
               local_space=c.get("emitter_local_space",{}),particle_life_s=life,speed=c["particle_initial_speed"],
               acceleration=dynamic.get("linear_acceleration",[0,0,0]),drag=dynamic.get("linear_drag_coefficient",0),
               motion_dynamic=dynamic,motion_parametric=c.get("particle_motion_parametric",{}),spin=c.get("particle_initial_spin",{"rotation":0,"rotation_rate":0}),
               collision=c.get("particle_motion_collision","off"),bounce=coll.get("coefficient_of_restitution",0),collision_drag=coll.get("collision_drag",0),collision_radius=coll.get("collision_radius",0),expire_on_contact=coll.get("expire_on_contact",False),
               expire_in=c.get("particle_expire_if_in_blocks",[]),expire_outside=c.get("particle_expire_if_not_in_blocks",[]),
               billboard_half_size=b['size'],half_size_birth=birth,half_size_end=death,
               full_size_birth_xy_minmax=extent_range(birth,curves),full_size_end_xy_minmax=extent_range(death,curves),curves=curves,
               facing=b.get("facing_camera_mode","rotate_xyz"),billboard_direction=b.get("direction",{}),
               texture=tex,texture_file=path_hint.as_posix() if path_hint.is_file() else ("block-state sprite" if tex=="atlas.terrain" else "external or unresolved: "+tex),
               uv=uv,frame_size_uv=flip.get("size_UV",uv.get("uv_size")),frame_count=flip.get("max_frame",1),frame_timing=("stretched over particle life" if flip.get("stretch_to_lifetime") else str(flip.get("frames_per_second",1))+" fps") if flip else "fixed or random crop",
               tint=c.get("particle_appearance_tinting",{}).get("color",[1,1,1,1]),lighting="world" if "particle_appearance_lighting" in c else "fullbright",material=render["material"],
               lifetime_events={k:v for k,v in c.items() if k.endswith("_events")},events=data.get("events",{}))
    return row

def runs(values):
    out=[]
    for _,g in groupby(enumerate(sorted(values)),lambda p:p[1]-p[0]):
        vals=[v for _,v in g]
        out.append(str(vals[0]) if len(vals)==1 else f"{vals[0]}-{vals[-1]}")
    return ",".join(out)

def sprite(path, rows):
    im=Image.open(path).convert("RGBA")
    w,h=im.size
    freq=Counter(im.getdata())
    visible={p[:3] for p in freq if p[3]}
    alpha={p[3] for p in freq}
    levels=[(min(c)+max(c))/2 for c in visible]
    refs=[r for r in rows if r.get("texture_file")==path.as_posix()]
    flips=[r for r in refs if "flipbook" in r["uv"]]
    if flips:
        uv=flips[0]["uv"]
        cw,ch=uv["flipbook"]["size_UV"]
        cell=(int(w*cw/uv["texture_width"]),int(h*ch/uv["texture_height"]))
    elif path.stem=="leaves":
        cell=(8,8)
    elif path.stem=="trophy":
        cell=(64,64) # square-cell inspection, no emitter reference
    else:
        cell=(w,h)
    cw,ch=cell
    def coverage(box):
        return sum(im.crop(box).getchannel("A").histogram()[1:])
    cover=[coverage((x,y,x+cw,y+ch)) for y in range(0,h,ch) for x in range(0,w,cw)]
    samples={}
    for r in flips:
        uv=r["uv"]
        f=uv['flipbook']
        x,y=f['base_UV']
        starts=[x] if isinstance(x,int) else [i*18 for i in range(int(re.search(r'\*(\d+)\)',x)[1]))]
        for start in starts:
            label=f"base {start},{y}; step {f['step_UV']}; count {f['max_frame']}"
            values=[]
            for i in range(f['max_frame']):
                px=int((start+i*f['step_UV'][0])*w/uv['texture_width'])
                py=int((y+i*f['step_UV'][1])*h/uv['texture_height'])
                values.append(coverage((px,py,px+cw,py+ch)) if 0<=px<=w-cw and 0<=py<=h-ch else "crosses PNG boundary")
            samples[label]=values
    transparent=sum(n for p,n in freq.items() if p[3]==0)
    return dict(file=path.as_posix(),width=w,height=h,physical_grid=f"{w//cw}x{h//ch}",cell=f"{cw}x{ch}",distinct_visible_RGB=len(visible),distinct_RGBA=len(freq),
                transparent_pixels=transparent,transparent_percent=round(100*transparent/(w*h),3),alpha_count=len(alpha),alpha_levels=runs(alpha),
                edge="binary/opaque" if alpha<={0,255} else "graded",palette="grey" if all(r==g==b for r,g,b in visible) else "colour",
                lightness_0_255=[min(levels),max(levels)],coverage_pixels_row_major=cover,coverage_percent=[round(100*n/(cw*ch),2) for n in cover],
                configured_frames_covered_pixels=samples,emitter_uv_sources=[r["file"]+"#particle_effect.components.minecraft:particle_appearance_billboard.uv" for r in refs])

rows=[particle(p) for p in sorted(PARTICLES.rglob("*.json"))]
by_name={Path(r['file']).name.split('.')[0]:r for r in rows}
for line in (OUT/'bindings.txt').read_text().splitlines():
    if line and not line.startswith('#'):
        group,names,source,trigger=line.split('|')
        for name in names.split():
            r=by_name[name]
            assert 'effect_group' not in r,name
            r.update(effect_group=group,event_evidence=source,event_and_locator=trigger)
assert all('effect_group' in r for r in rows)
write_csv("all_particles.csv",rows)
paths=sorted(set((ASSETS/"textures/emitter").glob("*.png")) | {Path(r["texture_file"]) for r in rows if "texture_file" in r and Path(r["texture_file"]).suffix==".png" and Path(r["texture_file"]).is_file()})
sprites=[sprite(p,rows) for p in paths]
write_csv("sprite_measurements.csv",sprites)
locators=[]
names={"chorusoatl","coralosaur","lushsaur","obsidiceratops","sculkraptor","sculksaur","therimoss","sculkraptor_projectile","therimoss_projectile"}
for p in sorted((ASSETS/"models/entity").glob("*.astemirmodel")):
    if p.stem.removesuffix("_baby") not in names:
        continue
    with p.open('rb') as f:
        def length():
            return struct.unpack('<I',f.read(4))[0]
        assert f.read(15)==b'ASTEMIR-MODEL-1'
        for _ in range(length()):
            f.seek(length(),1)
            f.seek(length(),1)
        data=json.loads(f.read(length()))
    for i,loc in enumerate(data.get('locators',[])):
        if loc['name'].startswith(('passenger','storage','harness')):
            continue
        locators.append(dict(file=p.as_posix(),key=f"locators[{i}]",locator=loc["name"],parent_bone=loc.get('parent',''),authored_position=loc.get('position'),rotation=loc.get('rotation',[0,0,0])))
write_csv("effect_locators.csv",locators)
print(f"{len(rows)} definitions, {len(sprites)} PNGs")
