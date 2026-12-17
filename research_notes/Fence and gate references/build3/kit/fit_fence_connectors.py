"""Add the mod's fence-post cable connectors to a gate's end posts, at the fence code's wire heights.
Wire heights (EnumConnectionType): low = 0.25+0.5k blocks (6 wires, 3 blocks), high = 0.5+k blocks (8 wires, 8 blocks).
Connector parts copy the artist's holder on the mod's fence posts: kept subtle (lead, 2026-12-14): a 1.5-long 1x1 stub and a 0.5-thick 1.5x1.5 collar, in dark steel greys.
Usage: python fit_fence_connectors.py <in.bbmodel> <out.bbmodel> [faceX_low_end faceX_high_end [low|high|both [Z]]]
Z is needed for a gate without fence brackets (the airlock): the depth of the post that carries the wires."""
import json,re,sys,uuid,base64,io
from PIL import Image
src,dst=sys.argv[1],sys.argv[2]
m=json.load(open(src)); E=m['elements']
X0=min(e['from'][0] for e in E); X1=max(e['to'][0] for e in E); mid=(X0+X1)/2
fit=[e for e in E if re.search(r'clevis|side_fitting',e['name'],re.I) and min(abs((e['from'][0]+e['to'][0])/2-X0),abs((e['from'][0]+e['to'][0])/2-X1))<20]
tiers={'low':['low'],'high':['high']}.get(sys.argv[5] if len(sys.argv)>5 else 'both',['low','high']); Zpost=float(sys.argv[6]) if len(sys.argv)>6 else None
if not fit and Zpost is None: sys.exit('no fence fittings found in '+src)
# texture: three new swatches
t=m['textures'][0]; im=Image.open(io.BytesIO(base64.b64decode(t['source'].split(',')[1]))).convert('RGBA'); W=im.width
cols={'stem':(0x50,0x59,0x5c,255),'disc':(0x67,0x6e,0x70,255)}; uv={}
slots=[(x,y) for y in range(im.height-4,-1,-4) for x in range(W-4,-1,-4)]
for k,c in cols.items():
    for (x,y) in slots:
        if all(im.getpixel((x+i,y+j))[3]==0 for i in range(4) for j in range(4)):
            for i in range(4):
                for j in range(4): im.putpixel((x+i,y+j),c)
            uv[k]=[x+1,y+1,x+3,y+3]; slots.remove((x,y)); break
buf=io.BytesIO(); im.save(buf,'PNG'); t['source']='data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode()
def cube(name,a,b,k,rot=None):
    e={"uuid":str(uuid.uuid4()),"name":name,"origin":[(a[i]+b[i])/2 for i in range(3)],"color":0,"type":"cube","from":[min(a[i],b[i]) for i in range(3)],"to":[max(a[i],b[i]) for i in range(3)],"box_uv":False,
       "faces":{f:{"uv":uv[k],"texture":0} for f in ("north","east","south","west","up","down")},"rescale":False,"locked":False,"light_emission":0,"render_order":"default","allow_mirror_modeling":True,"autouv":0}
    if rot: e["rotation"]=rot
    E.append(e); return e["uuid"]
def group(name,vis=True):
    g=dict(uuid=str(uuid.uuid4()),name=name,origin=[0,0,0],rotation=[0,0,0],export=vis,visibility=vis,mirror_uv=False,reset=False,color=0,autouv=0,shade=True,locked=False)
    m['groups'].append(g); return g
report={}
kids={'low':[],'high':[]}
for end,d in (('a',-1),('b',1)):
    L=[e for e in fit if ((e['from'][0]+e['to'][0])/2<mid)==(d<0)]
    if len(sys.argv)<=4: F=max(e['to'][0] for e in L) if d<0 else min(e['from'][0] for e in L)
    else: F=float(sys.argv[3 if d<0 else 4])   # explicit post face X at each end
    zc=Zpost if Zpost is not None else round((min(e['from'][2] for e in L)+max(e['to'][2] for e in L))/2*4)/4
    inner=F-d*0.5   # just inside the post
    top=max([e['to'][1] for e in E if e not in fit and e['from'][0]<=inner<=e['to'][0] and e['from'][2]-0.01<=zc<=e['to'][2]+0.01 and not e.get('rotation')] or [0])
    report[end]=dict(face=F,z=zc,post_top=top)
    for tier,hs in (('low',[4+8*k for k in range(6)]),('high',[8+16*k for k in range(8)])):
        if tier not in tiers: continue
        used=[]
        for i,y in enumerate(hs):
            if y+1>top: continue
            n=f'connector_{tier}_{end}_{i+1}'; used.append(y)
            kids[tier].append(cube(n+'_stub',[F-d*(1.0 if Zpost is None else 0.1),y-.5,zc-.5],[F+d*1.5,y+.5,zc+.5],'stem'))  # starts 1 unit inside the post so it never floats off a recessed face; only just inside the thin airlock post
            kids[tier].append(cube(n+'_collar',[F+d*0.5,y-.75,zc-.75],[F+d*1.0,y+.75,zc+.75],'disc'))
        report[end][tier]=used
# outliner: connector groups under the first root group; JWE fittings into a hidden group
root=m['outliner'][0]
gl=group('connectors_low') if 'low' in tiers else None; gh=group('connectors_high','low' not in tiers) if 'high' in tiers else None; gj=group('jwe_fence_fittings',False) if fit else None
ids={e['uuid'] for e in fit}
def strip(n):
    n['children']=[c for c in n['children'] if not (isinstance(c,str) and c in ids)]
    for c in n['children']:
        if not isinstance(c,str): strip(c)
strip(root)
root['children']+=[dict(uuid=g['uuid'],isOpen=False,children=c) for g,c in ((gl,kids['low']),(gh,kids['high']),(gj,[e['uuid'] for e in fit])) if g]
for e in fit: e['visibility']=False
hi=set(kids['high']) if 'low' in tiers else set()
for e in E:
    if e['uuid'] in hi: e['visibility']=False
D=(report['b']['face']-2)-(report['a']['face']+2); N=round(D/16)
report['end_post_centre_distance_units']=D; report['block_span']=N; report['post_offset_from_block_centre_units']=round((16*N-D)/2,2); report['cubes']=len(E)
m['name']=m['name']+'_fit'
json.dump(m,open(dst,'w')); print(json.dumps(report))
