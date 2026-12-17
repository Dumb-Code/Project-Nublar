# v24: geometry from the real JWE3 mesh (gat_gate_frame / gat_gate_door) + the parts that only the lead's refs show
# (conduits, junction box, latch boxes) + a painted texture at 1 px per model unit. Leaf decals follow the lead's front ref.
import json,math,uuid,base64,io
from PIL import Image
import sys,os; os.chdir(os.path.dirname(os.path.abspath(__file__))); sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','kit'))
import mod_decals as D
from sizes import Size
Z=Size(sys.argv,89.5); q=Z.q; NAME=Z.out('modern_gate_v24')          # python make_v24.py [B_low|B_high|C_low|C_high]
if Z.tag: os.makedirs('sizes',exist_ok=True)
H=lambda s:tuple(int(s[i:i+2],16) for i in (0,2,4))
BASE=dict(web=H('3f4547'),webflat=H('3f4547'),rim=H('7d8486'),tip=H('697072'),frame=H('666d6f'),footer=H('565d5f'),rail=H('303436'),
          lamp=H('424749'),lens=D.LAMP_ORANGE,pipe=H('4a5153'),box=H('676e70'),latch=H('383d3f'),track=H('2b2f31'))
PANEL=dict(fixed=(H('8d9396'),H('6f7678')),leaf=(H('46607f'),H('071f3a')))
WHITE,RED,PAPER,INK=H('eef1f2'),H('9a1010'),H('d2cdbd'),H('44494b')
cubes=[]
CX=88.5      # posts run 0..177 in build coordinates
def cube(name,a,b,group,mat,origin=None,rot=None,faces=None):
    sh=lambda p:[p[0]-CX,p[1],p[2]]                          # centre the gate on the origin: X 0 is the middle of the post line
    cubes.append(dict(name=name,a=sh(a),b=sh(b),group=group,mat=mat,origin=sh(origin) if origin else None,rot=rot,faces=faces or {}))
SH,TIP=q(76.5),Z.H; HT,LT=q(69.5),q(65.5);      # post shoulder and top, header top, leaf top
ZP,ZT=3.5,1.75
ang=math.degrees(math.atan2(ZP-ZT,TIP-SH)); ln=math.hypot(ZP-ZT,TIP-SH)
def post(n,x0,par):
    x1=x0+4; xc=x0+2
    cube(n+"_web",[x0+.5,0,-3],[x1-.5,SH,3],par,'web')
    cube(n+"_flange_front",[x0,0,-ZP],[x1,SH,-3],par,'rim'); cube(n+"_flange_back",[x0,0,3],[x1,SH,ZP],par,'rim')
    cube(n+"_tip_flange_front",[x0,TIP-ln,-ZT],[x1,TIP,-ZT+.5],par,'tip',[xc,TIP,-ZT],[ang,0,0])
    cube(n+"_tip_flange_back",[x0,TIP-ln,ZT-.5],[x1,TIP,ZT],par,'tip',[xc,TIP,ZT],[-ang,0,0])
    cube(n+"_tip_web_front",[x0+.5,TIP-ln,-ZT+.5],[x1-.5,TIP,ZT-.5],par,'webflat',[xc,TIP,-ZT],[ang,0,0])
    cube(n+"_tip_web_back",[x0+.5,TIP-ln,-ZT+.5],[x1-.5,TIP,ZT-.5],par,'webflat',[xc,TIP,ZT],[-ang,0,0])
    cube(n+"_tip_web_core",[x0+.5,SH,-ZT+.5],[x1-.5,TIP-.5,ZT-.5],par,'webflat')
    cube(n+"_top_rim",[x0,TIP-.5,-ZT+.5],[x1,TIP,ZT-.5],par,'tip')
post("post_end",0,"frame"); post("post_mid",79,"frame"); post("post_guide_inner",163,"guide"); post("post_guide_outer",173,"guide")
def bay(n,x0,x1,par):
    cube(n+"_footer",[x0,0,-3],[x1,4.5,3],par,'footer'); cube(n+"_panel",[x0,4.5,-2.25],[x1,HT-4.5,2.25],par,'fixed')
    cube(n+"_header",[x0,HT-4.5,-3],[x1,HT,3],par,'frame')
    for k,y in enumerate(Z.cables(HT,TIP),1): cube(f"{n}_cable_{k}",[x0,y-.25,-.25],[x1,y+.25,.25],par,'rail')        # level with the fence's own cables
bay("fixed",3.5,79.5,"fixed_bay"); bay("guide",166.5,173.5,"guide")
cube("sill",[82.5,0,-2.25],[163.5,1,2.25],"frame",'footer')
cube("sill_track",[82.75,1,-.75],[163.25,1.5,.75],"frame",'track')          # mesh: 81.8 x 0.5 x 1.6 rail on the sill; shows when the leaf is open
cube("leaf_rail_bottom",[82.5,1,-1.25],[163.5,3.25,1.25],"leaf",'frame')
cube("leaf_panel",[82.5,3.25,-.75],[163.5,LT-2.25,.75],"leaf",'leaf')
cube("leaf_rail_top",[82.5,LT-2.25,-1.25],[163.5,LT,1.25],"leaf",'frame')
LA=q(80.5)-80.5
cube("lamp_plate",[82.5,78+LA,-1.25],[83.75,83+LA,1.25],"frame",'lamp'); cube("lamp_arm",[83.75,79.5+LA,-.5],[86,80.75+LA,.5],"frame",'lamp')
cube("lamp_head",[86,79+LA,-1.5],[93,81.5+LA,1.5],"frame",'lamp',faces={'down':'lens'})
# from the lead's front ref (not in the JWE3 mesh): conduits, junction box, latch boxes on the two posts beside the leaf
cube("conduit_riser",[76.75,13,-3],[77.5,HT-5,-2.25],"fixed_bay",'pipe'); cube("conduit_run",[8.5,13,-3],[76.75,13.75,-2.25],"fixed_bay",'pipe')
cube("conduit_drop",[8.5,9.5,-3],[9.25,13,-2.25],"fixed_bay",'pipe'); cube("junction_box",[7.5,6,-3.25],[10.25,9.5,-2.25],"fixed_bay",'box')
cube("guide_conduit",[168.5,4.5,-3],[169.25,q(38),-2.25],"guide",'pipe')
for n,x in (("mid",80.25),("guide",164.25)):
    for k,y in (("upper",q(49.5)),("lower",13.25)): cube(f"latch_{n}_{k}",[x,y,-4],[x+1.5,y+2.5,-3.5],"frame" if n=="mid" else "guide",'latch')
def clevis(n,xf,s,y,par):
    X=lambda a,b:(min(xf+s*a,xf+s*b),max(xf+s*a,xf+s*b))
    a,b=X(-.5,.25); cube(n+"_plate",[a,y,-1.75],[b,y+9.5,1.75],par,'rail')
    a,b=X(-.25,4.5); cube(n+"_prong_lower",[a,y+3,-1.75],[b,y+3.75,1.75],par,'rail'); cube(n+"_prong_upper",[a,y+5.75,-1.75],[b,y+6.5,1.75],par,'rail')
    a,b=X(3,4); cube(n+"_pin",[a,y+2.5,-.5],[b,y+7,.5],par,'rail')
clevis("clevis_end_lower",0.5,-1,q(15),"frame"); clevis("clevis_end_upper",0.5,-1,q(41.5),"frame")
clevis("clevis_guide_lower",176.5,1,q(15),"guide"); clevis("clevis_guide_upper",176.5,1,q(41.5),"guide")
# ---------------- painting ----------------
TINT=dict(up=1.06,north=1.0,south=0.97,east=0.92,west=0.94,down=0.78)
def mul(c,f): return tuple(max(0,min(255,int(round(v*f)))) for v in c)+(255,)
def grain(x,y,seed): return 1+(((x*73856093)^(y*19349663)^(seed*83492791))%7-3)*0.008      # +-2.4 %, fixed pattern
def leaf_marks(im,flip,t):
    """Stripes, sign, wording and chevrons from the lead's JWE ref, lettered like the mod's own signs (kit/mod_decals.py)."""
    g,e=1,1.0                                                # pixels per letter pixel; pixels per unit of the 81 x 60 layout
    if Z.mode=='C': im=im.resize((im.width*2,im.height*2),Image.NEAREST); g,e=(1 if Z.tier=='low' else 3),2*Z.c
    px=im.load(); w,h=im.size; P=lambda v:int(round(v*e))
    top,mid,sign,xc=12,47,27,w//2                            # rows: upper stripe, lower stripe, sign; x of the wording
    if Z.mode=='B':
        if Z.tier=='low': top,mid,sign,xc=3,17,8,31 if flip else 50      # wording moves beside the sign
        else: top,mid,sign=[int(round(v*h/60)) for v in(top,mid,sign)]
    def box(x,y,bw,bh,col):
        for i in range(bw):
            for j in range(bh): px[x+i,y+j]=col
    def band(y,a,b):
        a,b=(w-b,w-a) if flip else (a,b); box(a,y,b-a,g,mul(WHITE,t)); box(a,y+g,b-a,g,mul(WHITE,0.86*t))
    def text(y,s):
        W=mul(WHITE,t); x=xc-D.text_width(s)*g//2 if Z.tag else (w-D.text_width(s))//2
        for c in s:
            for r,row in enumerate(D.FONT[c]):
                for i,b in enumerate(row):
                    if b=='#': box(x+i*g,y+r*g,g,g,W)
            x+=(len(D.FONT[c][0])+1)*g
    band(P(top),0,w); gap=(xc if not flip else w-xc)
    if Z.tag: band(P(mid),0,gap-11*g); band(P(mid),gap+12*g,w)
    else: band(47,0,29); band(47,52,w)
    m=P(mid); text(m-9*g+(1 if Z.tag=='B_low' else 0),"VEHICLE ACCESS"); text(m+(4 if Z.tag=='B_low' else 5)*g,"KEEP CLEAR")
    for k in range(3):                                       # chevrons point to the fixed bay, the way the leaf slides
        for r in range(5):
            off=r if r<3 else 4-r
            box(xc-7*g+k*5*g+(2-off if flip else off)*g,m-2*g+r*g,2*g,g,mul(WHITE,t))
    S=D.WARNING_SIGN.resize((16*g,8*g),Image.NEAREST); im.paste(S,(w-19*g if flip else 3*g,P(sign)))      # the mod's warning sign, where the ref has its sign
    return im
def paint(c,face,w,h,seed):
    mat=c['faces'].get(face,c['mat']); t=TINT[face]; side=face in('north','south'); flip=face=='south'
    im=Image.new('RGBA',(w,h)); px=im.load()
    if mat in PANEL and side:
        hi,lo=PANEL[mat]
        for y in range(h):
            col,f=((hi,1.06),(hi,0.95),(lo,1.0))[y%3]
            f*=(0.84,0.93)[y] if y<2 else 1                      # shadow under the header
            if h-y<=7: f*=0.97-0.03*(7-(h-y))                    # grime toward the ground
            for x in range(w):
                g=f*(0.84 if x%20==0 else 1.05 if x%20==1 else 1)*grain(x,y,seed)
                px[x,y]=mul(col,g*t)
        if mat=='leaf':
            im=leaf_marks(im,flip,t)
        return im
    base=PANEL[mat][1] if mat in PANEL else BASE[mat]
    noisy=mat in('rim','tip','frame','footer')
    for x in range(w):
        for y in range(h):
            f=1.0
            if mat not in('lens','webflat','track'):
                if h>=3: f*=1.12 if y==0 else 0.85 if y==h-1 else 1
                if w>=3: f*=1.06 if x==0 else 0.9 if x==w-1 else 1
            if mat=='rim' and side and h>20:                     # darker foot with a lip
                f*=0.8 if h-y<=5 else 1.08 if h-y==6 else 1
            if mat=='web' and h>20: f*=0.9+0.1*y/h                # recess is darkest under the tip
            if noisy: f*=grain(x,y,seed)
            px[x,y]=mul(base,f*t)
    return im
G0=dict(frame=[0,0,0],leaf=[123-CX,0,0],fixed_bay=[41.5-CX,0,0],guide=[170-CX,0,0]); Z.scale(cubes,G0)
faces_px=[]
for c in cubes:
    d=[c['b'][i]-c['a'][i] for i in range(3)]
    dims=dict(north=(d[0],d[1]),south=(d[0],d[1]),east=(d[2],d[1]),west=(d[2],d[1]),up=(d[0],d[2]),down=(d[0],d[2]))
    for f,(w,h) in dims.items(): faces_px.append((c,f,max(1,math.ceil(w-1e-6)),max(1,math.ceil(h-1e-6))))
SIZE,TH=512,128
if Z.tag: TH=1024 if Z.tier=='high' else 256
DENSE=lambda i:2 if Z.mode=='C' and faces_px[i][0]['name']=='leaf_panel' and faces_px[i][1] in('north','south') else 1      # the marked leaf faces hold 2 px per unit
def pack():
    x=y=rowh=0; pos={}
    for i,(c,f,w,h) in sorted(enumerate(faces_px),key=lambda t:(-t[1][3]*DENSE(t[0]),-t[1][2])):
        w,h=w*DENSE(i),h*DENSE(i)
        if x+w>SIZE: x=0; y+=rowh; rowh=0
        assert y+h<=TH-8, 'texture too small'              # bottom rows stay free for the connector swatches
        pos[i]=(x,y); x+=w; rowh=max(rowh,h)
    return pos
pos=pack(); used=max(pos[i][1]+faces_px[i][3]*DENSE(i) for i in pos)
if Z.tag:
    TH=next(t for t in(128,256,512,1024) if used<=t-8)
tex=Image.new('RGBA',(SIZE,TH),(0,0,0,0)); uv={}
for i,(c,f,w,h) in enumerate(faces_px):
    x,y=pos[i]; im=paint(c,f,w,h,i); tex.paste(im,(x,y)); uv[(id(c),f)]=[x,y,x+im.width,y+im.height]
tex.save(NAME+'.png'); buf=io.BytesIO(); tex.save(buf,'PNG')
G={n:str(uuid.uuid4()) for n in ('frame','leaf','fixed_bay','guide')}; org=G0
els=[]; kids={k:[] for k in G}
for c in cubes:
    e={"uuid":str(uuid.uuid4()),"name":c['name'],"origin":c['origin'] or [(c['a'][i]+c['b'][i])/2 for i in range(3)],"color":0,"type":"cube","from":c['a'],"to":c['b'],"box_uv":False,
       "faces":{f:{"uv":uv[(id(c),f)],"texture":0} for f in TINT},"rescale":False,"locked":False,"light_emission":0,"render_order":"default","allow_mirror_modeling":True,"autouv":0}
    if c['rot']: e["rotation"]=c['rot']
    els.append(e); kids[c['group']].append(e["uuid"])
grp=lambda n:dict(uuid=G[n],name=n,origin=org[n],rotation=[0,0,0],export=True,visibility=True,mirror_uv=False,reset=False,color=0,autouv=0,shade=True,locked=False)
m=dict(meta=dict(format_version="5.0",model_format="geckolib_model",box_uv=False),name=os.path.basename(NAME),model_identifier="",visible_box=[1,1,0],resolution=dict(width=SIZE,height=TH),elements=els,groups=[grp(n) for n in G],
 outliner=[dict(uuid=G['frame'],isOpen=False,children=[dict(uuid=G[n],isOpen=False,children=kids[n]) for n in ('leaf','fixed_bay','guide')]+kids['frame'])],
 textures=[dict(uuid=str(uuid.uuid4()),name=os.path.basename(NAME),source="data:image/png;base64,"+base64.b64encode(buf.getvalue()).decode(),path="",width=SIZE,height=TH,uv_width=SIZE,uv_height=TH,folder="",namespace="",id="0",particle=False,use_as_default=False,layers_enabled=False,sync_to_project="",render_mode="default",render_sides="auto",frame_time=1,frame_order_type="loop",frame_order="",frame_interpolate=False,visible=True,internal=True,saved=False,relative_path="")],
 variable_placeholders="",variable_placeholder_buttons=[],timeline_setups=[],unhandled_root_fields={})
json.dump(m,open(NAME+'.bbmodel','w')); print(len(els),'cubes')
