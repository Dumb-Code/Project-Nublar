"""From the repo root, python -B docs/mockups/f1.15/lying-egg/src/render.py
Uses Pillow and Node. Only the self-contained page and four contact sheets are written.
"""
import base64, io, json, re, subprocess
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw, ImageFont, ImageChops

out = Path(__file__).resolve().parents[1]
resources = Path("common/src/main/resources")
assets = resources / "assets/projectnublar"
ref = Path("docs/mockups/2026-12-16-egg-crack-apart.html").read_text(encoding="utf8")

def section(start, end):
    i = ref.index(start)
    return ref[i:ref.index(end, i)]

def read(path):
    return json.loads(path.read_text(encoding="utf8"))

def png(image):
    buf = io.BytesIO()
    image.save(buf, "PNG")
    return base64.b64encode(buf.getvalue()).decode()

def species(name, adult):
    meta = read(resources / f"data/projectnublar/species/{name}.json")
    look = meta["look"]
    egg = look["egg_model"].split(":")[1]
    tint = look["egg_tint"]
    images = {}
    def panels(suffix):
        model = read(assets / f"models/egg/{egg}{suffix}.json")
        result = []
        for box in model["elements"]:
            for direction, f in box["faces"].items():
                key = model["textures"][f["texture"][1:]].split(":")[1]
                tex = key.split("/")[-1] + ("_colour" if "tintindex" in f else "")
                if tex not in images:
                    im = Image.open(assets / f"textures/{key}.png").convert("RGBA")
                    if "tintindex" in f:
                        im = ImageChops.multiply(im, Image.new("RGBA", im.size, tint))
                    images[tex] = png(im)
                result.append([direction,box["from"],box["to"],f["uv"],tex])
        return result
    shell = panels("") + panels("_stamp")
    parts = [panels(f"_piece_{i}") for i in range(7)]
    intact = [shell, shell + panels("_crack_1"), shell + panels("_crack_2")]
    geo = read(assets / f"geckolib/models/entity/{name}.geo.json")["minecraft:geometry"][0]
    walk = read(assets / f"geckolib/animations/entity/{name}.animation.json")["animations"]["move.walk"]
    for bone in geo["bones"]:
        if re.search(r"quills|Sorna|horn(Left|Right).*?[134]$", bone["name"]):
            bone.pop("cubes", None)
        for k,v in walk["bones"].get(bone["name"],{}).items():
            bone[k+"Keys"] = [[0,v["vector"]]] if "vector" in v else sorted(
                [float(t), key["vector"]] for t,key in v.items())
    images["skin"] = png(Image.open(assets/f"textures/entity/{name}/female/{name}.png").convert("RGBA"))
    return dict(name=name, scale=adult*meta["growth"]["young_size_ratios"]["hatchling"],
                geo=geo, cycle=walk["animation_length"], intact=intact, parts=parts, images=images)

# Reuse v1's handedness, face/UV conventions, rest contacts, effort pulses,
# damped landing curve and per-pixel depth test. No partial-body reveal mask.
mathjs = section("const pi=", "// Bake the unanimated") + section("function lowest(", "function move(")
uvjs = section("   const [ox,oy,oz]", "   for(const [name,r] of Object.entries(rect))")
raster = section("  const X=cx+scale", "    if(animal){") + section("    const z=D+i*E+j*F;", " const flat=p=>")
engine = mathjs + r"""
const product=(A,B)=>A.map(row=>axes.map((_,i)=>row[0]*B[0][i]+row[1]*B[1][i]+row[2]*B[2][i]));
const identity=rotation(), tipMatrix=a=>product(rotation(-a),rotation(0,pi/2)),side=tipMatrix(pi/2);
const lerp3=(a,b,t)=>a.map((v,i)=>mix(v,b[i],t));
const one=[1,1,1];
function sample(keys,t,base=zero){
 if(!keys)return base;
 const i=keys.findIndex(k=>k[0]>=t);
 if(i<0)return keys.at(-1)[1];
 if(!i)return keys[0][1];
 const [a,p]=keys[i-1],[b,q]=keys[i];
 return lerp3(p,q,(t-a)/(b-a));
}
function prepare(d){
 function build(list){
  return mesh(list.map(([n,a,b,[x,y,u,v],id])=>{
   const tex=d.images[id],sx=tex.w/16,sy=tex.h/16;
   return {...face(sub(a,[8,0,8]),sub(b,[8,0,8]),n),tex,uv:[x*sx,y*sy,(u-x)*sx,(v-y)*sy],
           decal:/stamp|crack/.test(id),light:1};
  }));
 }
 d.intact=d.intact.map(build);
 d.parts=d.parts.map(build);
 d.h=d.intact[0].hi[1]; d.r=d.intact[0].hi[0];
 const skin=d.images.skin;
 for(const bone of d.geo.bones){
  bone.faces=[];
  bone.pivot[0]*=-1;
  for(const c of bone.cubes||[]){
""" + uvjs + r"""
   if(c.mirror && Array.isArray(c.uv)){
    [rect.east,rect.west]=[rect.west,rect.east];
    for(const r of Object.values(rect)){r[0]+=r[2];r[2]*=-1}
   }
   for(const [name,r] of Object.entries(rect)){
    const f=face(low,high,name);
    if(!dot(f.u,f.u)||!dot(f.v,f.v))continue;
    bone.faces.push({...f,tex:skin,light:1,uv:r.map((v,i)=>v*(i%2?skin.h/d.geo.description.texture_height:skin.w/d.geo.description.texture_width))});
   }
  }
 }
 d.rest=pose(d,0,0);
 // Integrate the contact radius along the tip. The active corner changes
 // as each ledge rolls over its heel. Keep the lying midpoint at z=0.
 d.roll=[0];
 for(let i=1;i<=720;i++){
  const a=(i-.5)*pi/720;
  d.roll.push(d.roll[i-1]-lowest(d.intact[0],tipMatrix(a))*pi/720);
 }
 return d;
}
function pose(d,clock,weight){
 const out=[],bones=new Map();
 for(const b of d.geo.bones){
  const [x,y,z]=add(b.rotation||zero,mul(sample(b.rotationKeys,clock),weight));
  const [dx,dy,dz]=mul(sample(b.positionKeys,clock),weight);
  const stretch=lerp3(one,sample(b.scaleKeys,clock,one),weight);
  let R=rotation(-x*rad,-y*rad,z*rad).map(row=>row.map((v,i)=>v*stretch[i]));
  let P=sub(add(b.pivot,[-dx,dy,dz]),rot(R,b.pivot));
  const parent=bones.get(b.parent);
  if(parent){P=add(parent.P,rot(parent.R,P));R=product(parent.R,R)}
  bones.set(b.name,{R,P});
  for(const f of b.faces)out.push({...f,p:add(P,rot(R,f.p)),u:rot(R,f.u),v:rot(R,f.v),n:rot(R,f.n)});
 }
 return mesh(out);
}
const tipTicks=32, rollTicks=80, opening=tipTicks+rollTicks, end=opening+60, loop=end+100;
function tip(d,t){
 const a=pi/2*settle(t/20,0,.68)+rad*(8*pulse(t,13.6,15,16.6)+2*pulse(t,17.12,18,19));
 const i=a*720/pi,k=Math.floor(i),z=d.roll[360]-mix(d.roll[k],d.roll[k+1],i-k);
 const R=tipMatrix(a),m=d.intact[0];
 return [place(m,R,[0,-lowest(m,R),z])];
}
function rock(d,t){
 const stage=min(2,Math.floor(t/26)),u=t%(80>>stage);
 const a=u<10?(4+stage*3)*rad*sin(2*pi*u/5)*(1-u/10):0;
 const m=d.intact[stage],R=product(rotation(0,0,a),side);
 return [place(m,R,[-d.r*sin(a),-lowest(m,R),0])];
}
"""

engine += r"""
// The original local Y axis points down -Z after the fall. The Z fracture
// divides the top into two leaves. X-negative panels are overhead.
function hatch(d,B,t){
 const {h,r}=d,force=effort(t),gap=.57*ramp(t,0,.24)-.185*ramp(t,.29,.46);
 const pry=ramp(t,.66,1.02), slip=ramp(t,1.2,1.66);
 const a=rad*(3.4*force-1.25*pulse(t,.35,.51,.61)-.94*pulse(t,1.19,1.29,1.4))*(1-ramp(t,1,2.1));
 const base=product(rotation(0,0,a),side);
 const origin=[0,-lowest(d.intact[0],base),h/2];
 const parts=[];
 function group(ids,turn,offset,lift=0,drop=0){
  const center=mul(ids.reduce((v,i)=>add(v,d.parts[i].center),zero),1/ids.length);
  const R=product(rotation(0,0,turn),base);
  const anchor=add(add(origin,rot(base,center)),offset);
  const set=ids.map(i=>place(d.parts[i],R,add(anchor,rot(R,sub(d.parts[i].center,center)))));
  const floor=min(...set.map(p=>p.center[1]+lowest(p.m,R)));
  for(const p of set){p.center[1]+=lift-max(0,floor)*drop+max(0,-floor-.021);parts.push(p)}
 }
 const lead=gap+.46*pry;
 if(!B){
  const roll=settle(t,.98,.87),travel=ramp(t,.84,1.79);
  group([0,1,2],-pi/2*roll-a*pry,[r*2.28*travel,0,-lead-1.24*pry-.36*slip],0,1);
 }else{
  const fall=settle(t,1.26,.59);
  for(const id of [0,1]){
   const sign=id?1:-1,q=ramp(t,.85+.08*id,1.78+.08*id);
   group([id],-sign*1.57*fall,[sign*r*2.03*q,0,-lead-.44*pry],(pry*.83+.18*force)*(1-fall),fall);
  }
  const release=ramp(t,1.91,2.52);
  group([2],.13*settle(t,2.09,.57),[0,0,-lead-.44*pry-.68*release],0,1);
 }
 for(const [i,start,duration,angle] of [[3,1.42,.64,1.56],[4,1.78,.61,1.55],[5,2.09,.57,1.57],[6,2.28,.45,1.02]]){
  const sign=i<5?-1:1,upper=i%2===1;
  const strain=ramp(t,start-.38,start),fall=settle(t,start,duration);
  const give=ramp(t,1.02,1.83);
  const spread=(upper?.74:.56)*give+.16*strain+(upper?1.22:1.02)*fall;
  const lean=upper?-sign:sign;
  group([i],lean*(.15*strain*(1-fall)+angle*fall),
   [sign*r*spread,0,(upper?.74:1.05)*fall],upper?.32*give*(1-fall):0,fall);
 }
 // The complete mesh is inside from frame one. Fit it lengthways and
 // release that uniform scale as the tail follows the body out.
 const climb=ramp(t,1.59,2.78),reach=ramp(t,.7,1.12),peek=ramp(t,1.23,1.73);
 const step=ramp(t,1.16,2.96),weight=ramp(t,1.12,1.42)*(1-ramp(t,2.68,3));
 const cycle=d.name==='velociraptor'?2:1;
 const baby=weight?pose(d,d.cycle*((step*cycle)%1),weight):d.rest;
 const restLength=d.rest.hi[2]-d.rest.lo[2];
 const fraction=min(.5,(B?4.7:1.82)/restLength/d.scale);
 const scale=d.scale*mix(fraction,1,.49*ramp(t,1.12,1.81)+.51*climb);
 const press=pulse(t,.17,.34,.58);
 const back=h/2-1.39-.22*press-.91*reach-.64*peek;
 const advance=B?11.1:8.7;
 const z=back-scale*restLength*.5-advance*step;
 const y=B?.73+(r-.54)*ramp(t,1.19,1.73)-(r+.19)*ramp(t,2.25,2.85):
             .73*(1-ramp(t,1.58,1.94));
 parts.push({m:baby,R:identity,scale,center:[0,y-scale*baby.lo[1]+scale*baby.center[1],z],baby:true});
 return parts;
}
function scene(d,B,time){
 if(time<tipTicks)return tip(d,time);
 if(time<opening)return rock(d,time-tipTicks);
 return hatch(d,B,min(3,(time-opening)/20));
}
function draw(canvas,d,B,time,front,grass,sceneParts){
 const w=canvas.width,h=canvas.height,ctx=canvas.getContext('2d',{alpha:false});
 const frame=ctx.createImageData(w,h),pixels=frame.data,buffer=new Uint32Array(pixels.buffer);
 const depth=new Float32Array(w*h);depth.fill(-Infinity);
 const yaw=rad*(front?-10:-77), pitch=rad*(front?16:12);
""" + section(" const right=[-cos(yaw)", " const sceneParts=scene") + r"""
 const falling=ramp(time,2,22),unfold=ramp(time,opening+12,opening+52);
 const follow=ramp(time,opening+25,opening+60);
 const tri=d.name==='triceratops';
 const width=mix(front?20:21,front?13:14,falling)+unfold*(front?8:tri?16:12);
 const scale=min(w/width,h/(width*(front?.72:.66)));
 const focus=[unfold*(B?0:.75),mix(4.6,d.r,falling),d.roll[360]*(1-falling)*.94-follow*(B?(tri?5.95:4.96):4.65)];
 const cx=w*.5-dot(right,focus)*scale,cy=h*.51+dot(up,focus)*scale;
 const rgb=(r,g,b)=>0xff000000|(b<<16)|(g<<8)|r;
 const horizon=Math.round(h*mix(.40,.22,falling));
 for(let y=0;y<horizon;y++){
  const v=y/horizon;
  buffer.fill(rgb(136+63*v|0,196+34*v|0,234+10*v|0),y*w,(y+1)*w);
 }
 for(let y=horizon;y<h;y++){
  const z=(cy-y)/scale/sin(pitch),fade=.47*max(0,1-(y-horizon)/(.24*h));
  for(let x=0;x<w;x++){
   const u=(x-cx)/scale;
   const ix=Math.floor(-cos(yaw)*u-sin(yaw)*z)&15,iz=Math.floor(-sin(yaw)*u+cos(yaw)*z)&15;
   const v=grass[16*iz+ix];
   buffer[y*w+x]=rgb(mix(v*.59,200,fade)|0,mix(v*.81,227,fade)|0,mix(v*.39,196,fade)|0);
  }
 }
 const sun=[.42,.81,-.4];
 function raster(p,u,v,f,light,shadow){
""" + raster.split("    const z=D")[0] + r"""
    if(shadow){
     if(depth[offset]===0)continue;
     depth[offset]=0;
     const k=offset*4;
     pixels[k]*=.61;pixels[k+1]*=.68;pixels[k+2]*=.66;continue;
    }
""" + "    const z=D" + raster.split("    const z=D")[1] + r"""
 const flat=p=>[p[0]-p[1]*.32,0,p[2]+p[1]*.22];
 for(const shadow of [true,false]){
  if(!shadow)depth.fill(-Infinity);
  for(const {m,R,center,scale:size=1} of sceneParts){
   for(const f of m.faces){
    if(shadow&&f.decal)continue;
    const n=rot(R,f.n);
    if(!shadow&&dot(n,eye)<0)continue;
    const p=add(mul(rot(R,f.p),size),center),u=mul(rot(R,f.u),size),v=mul(rot(R,f.v),size);
    if(shadow)raster(flat(p),flat(u),flat(v),f,1,true);
    else raster(p,u,v,f,.78+.28*dot(sun,n),false);
   }
  }
 }
 ctx.putImageData(frame,0,0);
}
"""


node = r"""
const {data,grass}=JSON.parse(require('fs').readFileSync(0,'utf8'));
for(const d of data){
 for(const tex of Object.values(d.images))tex.px=Buffer.from(tex.px,'base64');
 prepare(d);
}
// Clip each posed animal quad to the physical plane of each nearby shell
// rectangle, then test the cut segment against the four edges of the panel.
function polygons(part){
 const {m,center,R,scale=1}=part;
 return m.faces.filter(f=>!f.decal).map(f=>{
  const p=add(center,mul(rot(R,f.p),scale)),u=mul(rot(R,f.u),scale),v=mul(rot(R,f.v),scale);
  const pts=[p,add(p,u),add(add(p,u),v),add(p,v)];
  return {p,u,v,n:rot(R,f.n),pts,lo:axes.map((_,i)=>min(...pts.map(q=>q[i]))),hi:axes.map((_,i)=>max(...pts.map(q=>q[i])))};
 });
}
function hits(s,b){
 for(let i=0;i<3;i++)if(s.lo[i]>=b.hi[i]||s.hi[i]<=b.lo[i])return false;
 const dst=b.pts.map(p=>dot(sub(p,s.p),s.n));
 if(min(...dst)>=0||max(...dst)<=0)return false;
 const cuts=[];
 for(let i=0;i<4;i++){
  const j=(i+1)%4;
  if((dst[i]>0)!=(dst[j]>0))
    cuts.push(sub(lerp3(b.pts[i],b.pts[j],dst[i]/(dst[i]-dst[j])),s.p));
 }
 let lo=0,hi=1;
 for(const v of [s.u,s.v]){
  const x=dot(cuts[0],v),delta=dot(cuts[1],v)-x,end=dot(v,v);
  if(abs(delta)<1e-10){if(x<=0||x>=end)return false;continue}
  const a=-x/delta,c=(end-x)/delta;
  lo=max(lo,min(a,c));hi=min(hi,max(a,c));
 }
 return lo<hi;
}
function verify(d,B){
 const bad={};
 for(let k=0;k<=1200;k++){
  const parts=hatch(d,B,k/400),baby=polygons(parts.pop());
  for(const piece of parts){
   const id=d.parts.indexOf(piece.m);
   const panel=polygons(piece).find(f=>baby.some(b=>hits(f,b)));
   if(panel){
    if(!bad[id])bad[id]=[k/20,panel.p.map(x=>+x.toFixed(2))];
    bad[id][2]=k/20;
   }
  }
 }
 console.error(d.name,B,'contact',JSON.stringify(bad));
 return Object.keys(bad).length;
}
const w=460,h=296,ctx={createImageData:()=>({data:new Uint8ClampedArray(w*h*4)}),
 putImageData:f=>require('fs').writeSync(1,Buffer.from(f.data.buffer))};
const canvas={width:w,height:h,getContext:()=>ctx};
let count=0;
for(const d of data){
 console.error(d.name,d.rest.lo,d.rest.hi,d.scale);
 for(const B of [0,1]){
  count+=verify(d,B);
  for(const k of frames){
   const parts=scene(d,B,k);
   for(const front of [0,1])draw(canvas,d,B,k,front,grass,parts);
  }
 }
}
if(count)process.exitCode=2;
"""
frames = [8,32,73,102,129,141,151,172]

def sheets(data,grass):
    for d in data:
        for k,b in d["images"].items():
            im=Image.open(io.BytesIO(base64.b64decode(b))).convert("RGBA")
            d["images"][k] = dict(w=im.width,h=im.height,px=base64.b64encode(im.tobytes()).decode())
    script=engine+"\nconst frames="+json.dumps(frames)+";\n"+node
    result=subprocess.run(["node","-e",script],input=json.dumps(dict(data=data,grass=grass)).encode(),stdout=subprocess.PIPE)
    if result.returncode not in (0,2):
        raise RuntimeError(result.returncode)
    content=io.BytesIO(result.stdout)
    def font(size,bold=False):
        return ImageFont.truetype("segoeuib.ttf" if bold else "segoeui.ttf",size)
    w,h=460,296
    ink="#143c34"
    for d in data:
        for version,title in [("A","Through the end"),("B","Over the rim")]:
            page=Image.new("RGB",(1940,1450),"#f7f6ef")
            draw=ImageDraw.Draw(page)
            draw.text((32,16),d["name"].capitalize()+"    /    "+version+"    "+title,font=font(38,True),fill=ink)
            draw.text((1904,32),"PROJECT NUBLAR    /    20 TICKS PER SECOND",anchor="ra",font=font(19,True),fill=ink)
            for i,t in enumerate(frames):
                x,y=32+i%4*472,88+i//4*674
                draw.text((x,y),["Tip","At rest","First crack","Second crack","Push","Break","Exit","Standing"][i],font=font(23,True),fill=ink)
                draw.text((x+w,y+4),f"Tick {t}",anchor="ra",font=font(19),fill=ink)
                for v in range(2):
                    im=Image.frombytes("RGBA",(w,h),content.read(w*h*4))
                    page.paste(im,(x,y+41+v*(h+4)))
            page.save(out/"shots"/(d["name"]+"-"+version+".png"))
    if result.returncode:
        raise SystemExit("Shell contact detected")


def inputs():
    with ZipFile(Path.home()/".gradle/caches/fabric-loom/26.2/minecraft-client.jar") as jar:
        grass=Image.open(io.BytesIO(jar.read("assets/minecraft/textures/block/grass_block_top.png"))).convert("L")
        values=list(grass.crop((0,0,16,16)).getdata())
    return [species("velociraptor",.6),species("triceratops",1.32)],values


page=r"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src data:; style-src 'unsafe-inline'; script-src 'unsafe-inline'">
<title>Hatching on grass · Project Nublar</title>
<style>
*{box-sizing:border-box}
:root{font:16px "Segoe UI",Arial,sans-serif;color:#173d34;background:#f6f6ef;--green:#135746;--line:#bccdc2}
body,figure,h1{margin:0}
main{width:min(94%,1480px,184vh);margin:auto;padding:clamp(16px,3vh,38px) 0}
header,.tools,.transport,.picker,.title{display:flex;align-items:center}
header{gap:16px;justify-content:space-between;flex-wrap:wrap;margin-bottom:clamp(16px,2.6vh,28px)}
h1{font-size:clamp(28px,2.9vw,44px);letter-spacing:-.045em;line-height:1.15;font-weight:650}
.overline,figcaption,.number,time,.rate{font:600 12px Consolas,monospace;letter-spacing:.1em;text-transform:uppercase}
.overline{color:#287562;margin-bottom:6px}
.tools{gap:14px;flex-wrap:wrap}
button{font:600 15px "Segoe UI",Arial,sans-serif;color:inherit;cursor:pointer;background:transparent;border:0;padding:11px 16px}
.picker{border:1px solid #adc3b7;border-radius:7px;padding:3px}
.picker button{border-radius:4px;padding:9px 14px}
button:hover{background:#e3ebdf}
button[aria-pressed=true],#play{background:var(--green);color:white}
button:focus-visible,input:focus-visible{outline:3px solid #d58919;outline-offset:3px}
.views,.parts{display:grid;gap:clamp(10px,1.3vw,20px)}
.views{grid-template-columns:1fr 1fr}
figure{position:relative;overflow:hidden;border-radius:9px}
canvas{display:block;width:100%;height:auto;aspect-ratio:460/296;background:#a6d5ec}
figcaption{position:absolute;top:12px;left:12px;color:white;background:#12342dec;padding:6px 10px;border-radius:4px;pointer-events:none}
.parts{grid-template-columns:repeat(3,1fr);margin:18px 0 12px}
.parts button{border-top:3px solid var(--line);text-align:left;padding:12px 4px 10px}
.parts [aria-current=step]{border-color:var(--green)}
.title{gap:10px;font-size:clamp(17px,1.4vw,22px);letter-spacing:-.02em}
.number{padding:4px 6px;background:#dee6dc;border-radius:4px}
[aria-current=step] .number{background:var(--green);color:white}
small{display:block;font-weight:400;color:#466056;font-size:clamp(14px,1.09vw,17px);margin-top:5px}
.transport{border-top:1px solid var(--line);gap:16px;padding:16px 0}
#play{border-radius:6px;display:flex;align-items:center;justify-content:center;gap:10px;min-width:110px}
#play:hover{background:#0b4438}
svg{width:15px;height:15px;fill:currentColor}
input{margin:0;accent-color:var(--green);flex:1;min-width:48px;cursor:pointer}
time,.rate{font-size:14px;letter-spacing:0;white-space:nowrap}
.rate{color:#547568;border-left:1px solid var(--line);padding-left:16px}
@media(max-width:1050px){main{width:94%}.picker button{font-size:14px;padding:8px 10px}.tools{gap:8px}.parts{margin-top:12px}}
@media(max-width:720px){
 main{padding:12px 0}header{gap:10px;margin-bottom:12px}.overline,.rate{display:none}
 .parts{grid-template-columns:1fr;gap:0;margin:7px 0}
 .parts button{border:0;border-left:3px solid var(--line);padding:5px 8px}
 small{margin:2px 0 0}.title{font-size:16px}.number{padding:2px 4px}
 .transport{padding:10px 0;gap:8px}#play{min-width:82px;padding:9px 8px;gap:4px}
 time{font-size:12px}figcaption{font-size:10px;top:4px;left:4px;padding:3px 4px}
 .views{gap:5px}.picker{padding:2px}.picker button{font-size:13px;padding:6px 9px}
}
@media(max-width:510px){.views{grid-template-columns:1fr}canvas{aspect-ratio:2.1}.parts button{padding:4px 7px}}
</style>
</head>
<body>
<main>
<header>
<div><div class="overline">Project Nublar &nbsp; / &nbsp; F1.15</div><h1>Hatching on grass</h1></div>
<div class="tools">
<div class="picker" role="group" aria-label="Species" id="species">
<button aria-pressed="true">Velociraptor</button><button aria-pressed="false">Triceratops</button></div>
<div class="picker" role="group" aria-label="Opening" id="version">
<button aria-pressed="true">A &nbsp; Through the end</button><button aria-pressed="false">B &nbsp; Over the rim</button></div>
</div>
</header>
<div class="views">
<figure><canvas aria-label="Side view"></canvas><figcaption>Side</figcaption></figure>
<figure><canvas aria-label="Front view"></canvas><figcaption>Front</figcaption></figure>
</div>
<nav class="parts" aria-label="Jump to a part">
<button aria-current="step"><span class="title"><span class="number">01</span>Placement</span><small>The egg tips, rocks and settles on its side.</small></button>
<button><span class="title"><span class="number">02</span>First cracks</span><small>The egg rolls back and forth as the cracks spread.</small></button>
<button><span class="title"><span class="number">03</span>Hatching</span><small id="description">The cap rolls away and the baby crawls out.</small></button>
</nav>
<div class="transport">
<button id="play"><svg viewBox="0 0 16 16" aria-hidden="true"><path d="M3 2h4v12H3zM10 2h4v12h-4z"/></svg><span>Pause</span></button>
<input type="range" min="0" max="272" step=".05" value="0" aria-label="Time in ticks">
<time>0 / 272 ticks</time><span class="rate">20 ticks/s</span>
</div>
</main>
<script>
"use strict";
const data=__DATA__,grass=__GRASS__;
__ENGINE__
const $=s=>document.querySelector(s),all=s=>[...document.querySelectorAll(s)];
const views=all('canvas'),chapters=all('.parts button'),bar=$('input');
let chosen=0,version=0,tick=0,playing=true,ready=false,previous=0,last=-1;
function display(force=false){
 if(!ready)return;
 const frame=min(tick,end);
 if(force||last!==frame){
  const model=data[chosen],parts=scene(model,version,frame);
  views.forEach((c,i)=>draw(c,model,version,frame,i,grass,parts));
  last=frame;
 }
 bar.value=tick;
 $('time').textContent=Math.floor(tick)+' / '+loop+' ticks';
 const active=tick<tipTicks?0:tick<opening?1:2;
 chapters.forEach((b,i)=>{if(i===active)b.setAttribute('aria-current','step');else b.removeAttribute('aria-current')});
}
function resize(){
 for(const c of views){
  c.width=min(830,Math.round(c.clientWidth*max(1,devicePixelRatio)));
  c.height=Math.round(c.width*c.clientHeight/c.clientWidth);
 }
 display(true);
}
function play(on){
 playing=on;previous=performance.now();
 $('#play span').textContent=on?'Pause':'Play';
 $('#play path').setAttribute('d',on?'M3 2h4v12H3zM10 2h4v12h-4z':'M3 2L14 8L3 14Z');
}
$('#play').onclick=()=>play(!playing);
bar.oninput=()=>{play(false);tick=Number(bar.value);display()};
chapters.forEach((b,i)=>b.onclick=()=>{tick=[0,tipTicks,opening][i];previous=performance.now();display()});
for(const id of ['species','version']){
 const buttons=all('#'+id+' button');
 buttons.forEach((b,i)=>b.onclick=()=>{
  buttons.forEach(x=>x.setAttribute('aria-pressed',String(x===b)));
  if(id==='species')chosen=i;else version=i;
  $('#description').textContent=version?'The top splits and the baby steps over the rim.':'The cap rolls away and the baby crawls out.';
  if(playing&&tick>=opening)tick=opening;
  display(true);
 });
}
function advance(now){
 if(playing&&!document.hidden){tick=(tick+max(0,now-previous)/50)%loop;display()}
 previous=now;requestAnimationFrame(advance);
}
document.onvisibilitychange=()=>{previous=performance.now()};
(async()=>{
 await Promise.all(data.map(async d=>{
  await Promise.all(Object.entries(d.images).map(async ([k,v])=>d.images[k]=await texture(v)));
  prepare(d);
 }));
 ready=true;resize();window.addEventListener('resize',resize);
 previous=performance.now();requestAnimationFrame(advance);
})();
</script>
</body>
</html>
"""
if __name__ == "__main__":
    data, grass=inputs()
    html=page.replace("__DATA__",json.dumps(data,separators=(",",":"))).replace("__GRASS__",json.dumps(grass)).replace("__ENGINE__",engine)
    sheets(data,grass)
    (out/"index.html").write_text(html,encoding="utf8")

