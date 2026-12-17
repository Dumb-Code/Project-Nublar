# v7: the cage model (airlockgate_classic.bbmodel, built by make_airlockgate_classic.py from the JWE3 meshes)
# + the mesh parts that were missed (8 roof bars, 4 infill bars per door leaf, indicator lights)
# + joint fixes + a painted texture at 1 px per model unit with the sign faces.
import json,math,uuid,base64,io
from PIL import Image
import sys,os; sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','kit'))
import mod_decals as D
os.chdir(os.path.dirname(os.path.abspath(__file__)))
# The airlock is wide, high and long enough for the Ford Explorer with both door sets shut (lead, 2026-12-15: the only airlock size kept).
# python make_airlock_v7.py, then from build3: python kit/fit_fence_connectors.py <model> <model> -31.875 31.875 both 2.25
NAME='sizes/airlockgate_classic_vehicle'; os.makedirs('sizes',exist_ok=True)
m=json.load(open('airlockgate_classic.bbmodel'))
old=Image.open(io.BytesIO(base64.b64decode(m['textures'][0]['source'].split(',')[1]))).convert('RGB')
E=m['elements']; byname={e['name']:e for e in E}
sw=lambda n:old.getpixel((int((byname[n]['faces']['north']['uv'][0]+byname[n]['faces']['north']['uv'][2])/2),int((byname[n]['faces']['north']['uv'][1]+byname[n]['faces']['north']['uv'][3])/2)))
BASE=dict(concrete=sw('jamb_post_a_front'),clad=sw('roof_centre_beam'),girder=sw('side_bar_a_1'),powder=sw('door_left_bar_housing'),steel=sw('bar_rods'))
print('swatches',{k:'#%02x%02x%02x'%v for k,v in BASE.items()})
RED,PAPER,INK,LENS=(154,16,16),(210,205,189),(68,73,75),(214,205,160)
def mat_of(n):
    if n.startswith('jamb_post'): return 'concrete'
    if n.startswith(('side_bar','roof_bar')) or '_infill_' in n: return 'girder'
    if 'bar_housing' in n or '_loop_' in n: return 'powder'
    if 'sign_plate' in n or n.endswith('rods'): return 'steel'
    return 'clad'
def leafz(n): return 30.5 if ('door_back' in n or n.startswith('bar_back')) else -31.0
# ---- joint fixes ----
for e in E:
    n=e['name']; z0=leafz(n)
    if n.startswith('jamb_post'): e['from'][1]=0; e['to'][1]=48.25          # stood on the removed concrete; now reach the ground, stop under the roof beam
    if n.startswith('jamb_plate'): e['to'][1]=48.25
    if n.startswith('side_bar_a'): e['from'][0],e['to'][0]=67.625,68.125    # the centre post stands proud of the bars, as in the mesh
    if n.startswith('side_bar_b'): e['from'][0],e['to'][0]=116.625,117.125
    if 'brace' in n: e['from'][2],e['to'][2]=z0+0.1,z0+0.65                 # braces sit just inside the stiles and rails
    if '_left_rail_' in n: e['to'][0]=90.75                                 # rails stop at the meeting stile
    if n.endswith('left_sign_plate'): e['to'][2]=z0+0.1                     # plate reaches the brace it hangs on
    if n.endswith('left_sign_plate'): e['from'][0],e['to'][0],e['from'][1],e['to'][1]=75.25,91.25,27.25,35.25   # 16 x 8, the size of the mod's warning sign (mesh plate 11.5 x 5)
    if '_left_hinge_' in n: e['from'][0],e['to'][0]=68.75,69.75            # knuckles touch the hinge plate and stop at the stile
    if '_right_hinge_' in n: e['from'][0],e['to'][0]=115.0,115.75
    if n.endswith('bar_housing'): e['to'][2]=z0                             # housing sits on the leaf face, not inside the rail
    if n.endswith('rods'): e['from'][1],e['to'][1]=21.0,23.0                # rods run inside the housings (mesh 20.8..23.1)
    if '_loop_' in n: e['from'][2],e['to'][2]=z0-0.75,z0-0.25
# ---- missed parts ----
gid={g['name']:g['uuid'] for g in m['groups']}
def node(tree,u):
    for c in tree:
        if isinstance(c,dict):
            if c['uuid']==u: return c
            r=node(c.get('children',[]),u)
            if r: return r
def add(name,a,b,group):
    e=dict(uuid=str(uuid.uuid4()),name=name,origin=[(a[i]+b[i])/2 for i in range(3)],color=0,type='cube',box_uv=False,rescale=False,locked=False,light_emission=0,render_order='default',allow_mirror_modeling=True,autouv=0)
    e['from'],e['to']=list(a),list(b); e['faces']={}
    E.append(e); node(m['outliner'],gid[group])['children'].append(e['uuid'])
for k,zc in enumerate((-27.25,-20.5,-13.75,-7.0,6.5,13.5,20.25,27.0),1):      # mesh: 8 bars 47.7 x 0.4 x 0.4 under the roof, 4 each side of the centre beam
    add(f'roof_bar_{k}',[68.5,48.5,zc-.25],[116,49,zc+.25],'frame')
for pre,z0 in (('door',-31.0),('door_back',30.5)):
    for side,x0,x1 in (('left',71,90.75),('right',93.75,113.75)):
        for k,y in enumerate((15,26.25,34,41),1):                            # mesh: 4 bars 19.9 x 0.3 x 0.3 in each leaf
            add(f'{pre}_{side}_infill_{k}',[x0,y,z0+.125],[x1,y+.5,z0+.625],f'{pre}_{side}')
# ---- other sizes ----
DX,DZ=-92.375,0.375          # centre the cage on the origin (roof ring ran X 66.75..118, Z -32.25..31.5)
def resize(W,H,L):
    """Make the cage W wider, H higher and L longer. Every part keeps its thickness."""
    Q=lambda v:round(v*8)/8; ky=(48.25+H)/48.25; kd=(41+H)/41; mid0,mid1=20.5,23.0; dm=Q(4.25+(21.75-4.25)*kd)-21.75      # dm: rise of the middle rail
    sx=lambda x:(W/2 if x>0 else -W/2)
    for e in E:
        n=e['name']; a,b=e['from'],e['to']
        for p in(a,b): p[0]+=DX; p[2]+=DZ
        c=[(a[i]+b[i])/2 for i in range(3)]
        def move(i,d): a[i]+=d; b[i]+=d
        # length
        if n.startswith('side_bar') or ('roof_beam_side' in n): a[2]-=L/2; b[2]+=L/2
        elif n.startswith('roof_bar'): move(2,Q(c[2]*L/59.5))
        elif not n.startswith(('side_mid','roof_centre')): move(2,L/2 if c[2]>0 else -L/2)
        # width and height of the cage
        if not n.startswith(('door','bar')):
            if n.startswith(('roof_bar','roof_centre','roof_beam_front','roof_beam_back')): a[0]-=W/2; b[0]+=W/2
            else: move(0,sx(c[0]))
            if n.startswith('roof'): move(1,H)
            elif n.startswith('side_bar'): move(1,Q(c[1]*ky)-c[1])
            else: b[1]+=H
            continue
        # door leaves: stile at the hinge moves with the cage, the meeting stiles stay in the middle
        left='left' in n; s=-1 if left else 1
        if '_rail_' in n or '_infill_' in n: a[0],b[0]=(a[0]-W/2,b[0]) if left else (a[0],b[0]+W/2)
        elif 'stile_hinge' in n or '_hinge_' in n: move(0,s*W/2)
        if 'stile' in n: b[1]+=H
        elif 'rail_top' in n: move(1,H)
        elif 'rail_bottom' in n: pass
        elif '_hinge_' in n or '_infill_' in n: move(1,Q(4.25+(c[1]-4.25)*kd)-c[1])
        elif 'rail_mid' in n or 'housing' in n or '_loop_' in n or n.endswith('rods') : move(1,dm)
        elif 'sign_plate' in n: move(1,dm+Q((c[1]-21.75)*(kd-1)) if H>0 else dm+max(Q((c[1]-21.75)*(kd-1)),-0.5)); move(0,Q(s*W/4))
        elif 'brace' in n:                                                      # brace from corner to corner of its half of the leaf
            x0,x1=sorted((s*(21.375+W/2),s*(1.625 if left else 1.375))); up='upper' in n
            y0,y1=(mid1+dm,44+H) if up else (5.5,mid0+dm); w,h=x1-x0,y1-y0; L2=math.hypot(w,h)-1.5; cx,cy=(x0+x1)/2,(y0+y1)/2
            a[0],b[0],a[1],b[1]=cx-L2/2,cx+L2/2,cy-1.25,cy+1.25; e['origin']=[cx,cy,(a[2]+b[2])/2]
            e['rotation']=[0,0,math.copysign(math.degrees(math.atan2(h,w)),e['rotation'][2])]
    for e in E:
        if not e.get('rotation'): e['origin']=[(e['from'][i]+e['to'][i])/2 for i in range(3)]
    for g in m['groups']:
        o=g['origin']
        if g['name']=='frame': g['origin']=[0,0,0]; continue
        o=[o[0]+DX,o[1],o[2]+DZ]; o[2]+=L/2 if o[2]>0 else -L/2
        if 'left' in g['name']: o[0]-=W/2
        if 'right' in g['name']: o[0]+=W/2
        if g['name'].startswith('bar'): o[1]+=dm
        else: o[1]+=H/2
        g['origin']=o
resize(14,4,43)
# ---- painting ----
TINT=dict(up=1.06,north=1.0,south=0.97,east=0.92,west=0.94,down=0.78)
def mul(c,f): return tuple(max(0,min(255,int(round(v*f)))) for v in c)+(255,)
def grain(x,y,seed): return 1+(((x*73856093)^(y*19349663)^(seed*83492791))%7-3)*0.008
def paint(e,face,w,h,seed):
    n=e['name']; mat=mat_of(n); t=TINT[face]; im=Image.new('RGBA',(w,h)); px=im.load(); base=BASE[mat]
    vertical=(e['to'][1]-e['from'][1])>=12 and not e.get('rotation')
    for x in range(w):
        for y in range(h):
            f=grain(x,y,seed)
            if h>=3: f*=1.12 if y==0 else 0.85 if y==h-1 else 1
            elif h==2 and w>=6: f*=1.06 if y==0 else 0.92
            if w>=3: f*=1.06 if x==0 else 0.9 if x==w-1 else 1
            elif w==2 and h>=6: f*=1.05 if x==0 else 0.92
            if w>=12: f*=0.9 if x in (0,w-1) else 0.96 if x in (1,w-2) else 1      # shadow where a long member meets its joint
            if vertical and face not in('up','down'): f*=0.82 if h-y<=2 else 0.92 if h-y<=4 else 1   # grime at the foot
            px[x,y]=mul(base,f*t)
    out='south' if 'door_back' in n else 'north'
    out='north'                                                   # both door sets face front (-Z), as placed by the first build
    if n.endswith('left_sign_plate') and face==out: im.paste(D.WARNING_SIGN,(0,0))      # real pixels from the mod's generator sheet
    if n.endswith('right_sign_plate') and face==out:               # small sign: red frame, white field, in the colours of the mod's warning sign
        for x in range(w):
            for y in range(h): px[x,y]=(D.SIGN_RED if x in (0,w-1) or y in (0,h-1) else D.SIGN_WHITE)+(255,)
    if n.endswith('left_bar_housing') and face==out and w>=6:     # mesh: two small lights; colours from the generator's control panel
        px[w-2,1]=D.RED_LIGHT+(255,); px[w-4,1]=D.GREEN_LIGHT+(255,)
    return im
faces=[]
for e in E:
    d=[e['to'][i]-e['from'][i] for i in range(3)]
    for f,(w,h) in dict(north=(d[0],d[1]),south=(d[0],d[1]),east=(d[2],d[1]),west=(d[2],d[1]),up=(d[0],d[2]),down=(d[0],d[2])).items():
        faces.append((e,f,max(1,math.ceil(w-1e-6)),max(1,math.ceil(h-1e-6))))
SIZE,TH=512,2048
x=y=rowh=0; pos={}
for i,(e,f,w,h) in sorted(enumerate(faces),key=lambda t:(-t[1][3],-t[1][2])):
    if x+w>SIZE: x=0; y+=rowh; rowh=0
    assert y+h<=TH,'texture too small'
    pos[i]=(x,y); x+=w; rowh=max(rowh,h)
TH=next(t for t in(128,256,512,1024,2048) if y+rowh<=t-8)
tex=Image.new('RGBA',(SIZE,TH),(0,0,0,0))
for i,(e,f,w,h) in enumerate(faces):
    px_,py_=pos[i]; tex.paste(paint(e,f,w,h,i),(px_,py_)); e['faces'][f]={'uv':[px_,py_,px_+w,py_+h],'texture':0}
tex.save(NAME+'.png'); buf=io.BytesIO(); tex.save(buf,'PNG')
t0=m['textures'][0]; t0.update(name=os.path.basename(NAME),source='data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode(),width=SIZE,height=TH,uv_width=SIZE,uv_height=TH)
m['resolution']=dict(width=SIZE,height=TH); m['name']=os.path.basename(NAME)
json.dump(m,open(NAME+'.bbmodel','w')); print(len(E),'cubes')
