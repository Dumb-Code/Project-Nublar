# JP basic gate (JWE1 "Return to Jurassic Park" Ranger Gate). Layout base: modern_gate_v24. Sizes: the real mesh (gat_gate_classic_frame / _door).
# Colours and markings: jwe3/gates/classic_gate_clean_front.png. The back has no sign and no lettering, as in classic_gate_ingame_back.png.
# Texture: 1 px per model unit; the sign and the two lettered bands use 2 px per unit, like the DANGER tape on the mod's generator.
import json,math,uuid,base64,io,os
from PIL import Image
import sys; HERE=os.path.dirname(os.path.abspath(__file__)); os.chdir(HERE); sys.path.insert(0,os.path.join(HERE,'..','kit'))
import mod_decals as D
from sizes import Size
Z=Size(sys.argv,89.5); q=Z.q; NAME=Z.out('classic_gate')          # python make_classic_gate.py [B_low|B_high|C_low|C_high]
if Z.tag: os.makedirs('sizes',exist_ok=True)
H=lambda s:tuple(int(s[i:i+2],16) for i in (0,2,4))
BASE=dict(post=H('74716f'),web=H('55534f'),frame=H('736f65'),brace=H('736f65'),dframe=H('706a78'),sill=H('6a6354'),track=H('3b3833'),rail=H('6f686a'),
          box=H('877c6f'),button=H('55504a'),pipe=H('4c4843'),clevis=H('686056'),lamp=H('6b645f'),housing=H('e6dfd6'),lens=H('e3bd7c'),red=H('c4242c'),green=H('9ae283'))
SHEET=dict(fixed=(H('a59c8f'),H('7f776b')),door=(H('a3706a'),H('784c47')))
LETTER,SWHITE,SRED,SBLACK=H('c9c4c1'),H('d4cdc8'),H('ba2a28'),H('201d1a')
cubes=[]; CX=88.5                                              # posts run 0..177; X 0 is the middle of the post line
def cube(name,a,b,group,mat,origin=None,rot=None,faces=None,hd=()):
    sh=lambda p:[p[0]-CX,p[1],p[2]]
    cubes.append(dict(name=name,a=sh(a),b=sh(b),group=group,mat=mat,origin=sh(origin) if origin else None,rot=rot,faces=faces or {},hd=hd))
TOP=Z.H; FT,LT=q(69.5),q(67)                                     # post top, fixed panel top, door top
def post(n,x0,par):                                            # straight H-section, same width to the top
    cube(n+"_web",[x0+.5,0,-3],[x0+3.5,TOP,3],par,'web',faces=dict(up='post'))
    cube(n+"_flange_front",[x0,0,-3.5],[x0+4,TOP,-3],par,'post'); cube(n+"_flange_back",[x0,0,3],[x0+4,TOP,3.5],par,'post')
post("post_end",0,"frame"); post("post_mid",79,"frame"); post("post_guide_inner",163,"guide"); post("post_guide_outer",173,"guide")
def ring(n,x0,x1,y0,y1,w,z,par,mat):                           # four bars around a rectangle, outer size x0..x1, y0..y1
    cube(n+"_top",[x0,y1-w,-z],[x1,y1,z],par,mat); cube(n+"_bottom",[x0,y0,-z],[x1,y0+w,z],par,mat)
    cube(n+"_side_a",[x0,y0+w,-z],[x0+w,y1-w,z],par,mat); cube(n+"_side_b",[x1-w,y0+w,-z],[x1,y1-w,z],par,mat)
def rails(n,x0,x1,par):
    for k,y in enumerate(Z.cables(FT,TOP),1): cube(f"{n}_cable_{k}",[x0,y-.25,-.25],[x1,y+.25,.25],par,'rail')        # level with the fence's own cables
# fixed bay: backing plate with the sheet painted on, outer rim, raised moulding, X brace and centre plate
FX=(9.75,73.25,4.75,FT-4.75)                                     # visible sheet
cube("fixed_plate",[4,1,-1.75],[79,FT-.5,1.75],"fixed_bay",'fixed')
ring("fixed_rim",3.5,79.5,0,FT,1.25,3,"fixed_bay",'frame')
ring("fixed_moulding",8.5,74.5,3.5,FT-3.5,1.25,2.75,"fixed_bay",'frame')
cx,cy=41.5,FT/2; L=math.hypot(FX[1]-FX[0],FX[3]-FX[2])/2+.4; A=math.degrees(math.atan2(FX[3]-FX[2],FX[1]-FX[0]))
for n,s in (("a",1),("b",-1)): cube("brace_"+n,[cx-L,cy-1,-2.25],[cx+L,cy+1,2.25],"fixed_bay",'brace',[cx,cy,0],[0,0,s*A])
cube("brace_centre_plate",[cx-2.25,cy-2.25,-2.5],[cx+2.25,cy+2.25,2.5],"fixed_bay",'brace')
rails("fixed",3.5,79.5,"fixed_bay")
# narrow end bay
cube("guide_footer",[166.5,0,-2.75],[173.5,4.5,2.75],"guide",'frame'); cube("guide_panel",[166.5,4.5,-1],[173.5,FT-4.5,1],"guide",'fixed')
cube("guide_header",[166.5,FT-4.5,-2.75],[173.5,FT,2.75],"guide",'frame'); rails("guide",166.5,173.5,"guide")
# sill and door
cube("sill",[82.5,0,-2.25],[163.5,1,2.25],"frame",'sill'); cube("sill_track",[82.75,1,-.75],[163.25,1.5,.75],"frame",'track')
DX=(86.5,159.5,7,LT-5.5)
cube("door_plate",[83,2,-.75],[163,LT-.5,.75],"leaf",'door')
ring("door_rim",82.5,163.5,1.5,LT,1.25,1.25,"leaf",'dframe')
cube("door_moulding_top",[85.5,LT-5.5,-1.125],[160.5,LT-4.25,1.125],"leaf",'dframe'); cube("door_moulding_bottom",[85.5,5.75,-1.125],[160.5,7,1.125],"leaf",'dframe')
cube("door_moulding_side_a",[85.5,7,-1.125],[86.5,LT-5.5,1.125],"leaf",'dframe'); cube("door_moulding_side_b",[159.5,7,-1.125],[160.5,LT-5.5,1.125],"leaf",'dframe')
BY=lambda c:round((7+(c-7)*(LT-12.5)/54.5-2.25)*4)/4                # bands keep their height; their centres move with the sheet
B1,B2=BY(16.75),BY(51.5); SY=round((B1+4.5+(24.25-19)*(B2-B1-4.5)/30.25)*4)/4 if Z.tier!='low' or Z.mode!='B' else round((B1+4.5+B2-9)*2)/4
for n,y in (("lower",B1),("upper",B2)): cube("door_band_"+n,[86.5,y,-1],[159.5,y+4.5,1],"leaf",'dframe',hd=('north',))
cube("door_sign",[141,SY,-1],[157.5,SY+9,-.75],"leaf",'sign',hd=('north',))
# lamp, post lights (both faces), switch boxes (front only)
LA=q(79.75)-79.75
cube("lamp_plate",[82.5,77.75+LA,-1],[83.25,81.75+LA,1],"frame",'lamp'); cube("lamp_arm",[83.25,79.75+LA,-.5],[85.5,80.5+LA,.5],"frame",'lamp')
cube("lamp_head",[85.5,79+LA,-1.5],[92.5,81.5+LA,1.5],"frame",'housing',faces=dict(down='lens'))
for f,s in (("front",-1),("back",1)):
    z=lambda d:sorted((s*3.5,s*d))
    a,b=z(5); cube("light_green_"+f,[80,q(78.25)-1,a],[82,q(78.25)+1,b],"frame",'green'); a,b=z(4.5); cube("light_red_"+f,[80.25,q(83.5)-.75,a],[81.75,q(83.5)+.75,b],"frame",'red')
SG=q(35.75)-35.75
cube("switch_guide",[163.75,30+SG,-4.25],[166.25,41.25+SG,-3.5],"guide",'box')
for k,y in (("lower",36.5+SG),("upper",39+SG)): cube("switch_guide_button_"+k,[164.5,y,-4.75],[165.5,y+1,-4.25],"guide",'button')
cube("switch_mid",[79.5,3,-4.5],[82.5,15.5,-3.5],"frame",'box'); cube("switch_mid_button",[80.5,13,-5],[81.5,14,-4.5],"frame",'button')
for k,x in (("a",80.25),("b",81.25)): cube("switch_mid_conduit_"+k,[x,0,-4],[x+.5,3,-3.5],"frame",'pipe')
def clevis(n,xf,s,y,par):
    X=lambda a,b:(min(xf+s*a,xf+s*b),max(xf+s*a,xf+s*b))
    a,b=X(-.5,.25); cube(n+"_plate",[a,y,-2],[b,y+9.5,2],par,'clevis')
    a,b=X(-.25,4.5); cube(n+"_prong_lower",[a,y+3,-1.75],[b,y+3.75,1.75],par,'clevis'); cube(n+"_prong_upper",[a,y+5.75,-1.75],[b,y+6.5,1.75],par,'clevis')
    a,b=X(3,4); cube(n+"_pin",[a,y+2.5,-.5],[b,y+7,.5],par,'clevis')
clevis("clevis_end_lower",0.5,-1,q(15),"frame"); clevis("clevis_end_upper",0.5,-1,q(41.5),"frame")
clevis("clevis_guide_lower",176.5,1,q(15),"guide"); clevis("clevis_guide_upper",176.5,1,q(41.5),"guide")
# ---------------- painting ----------------
FONT=dict(D.FONT,D=["##.","#.#","#.#","#.#","##."],N=["#..#","##.#","#.##","#..#","#..#"],G=[".##","#..","#.#","#.#",".##"])   # D, N, G: the mod's DANGER tape
def text(px,x,y,s,col):
    for c in s:
        for r,row in enumerate(FONT[c]):
            for i,b in enumerate(row):
                if b=='#': px[x+i,y+r]=col
        x+=len(FONT[c][0])+1
FINE=lambda c,f:Z.tag=='C_low' and c['name'] in('fixed_plate','door_plate') and f in('north','south')
TINT=dict(up=1.06,north=1.0,south=0.97,east=0.92,west=0.94,down=0.78)
def mul(c,f): return tuple(max(0,min(255,int(round(v*f)))) for v in c)+(255,)
def hsh(x,y,s): return ((x*73856093)^(y*19349663)^(s*83492791))
def grain(x,y,s): return 1+(hsh(x,y,s)%7-3)*0.008
def streak(x,s): return (hsh(x//2,5,s)>>3)%9                    # which columns carry a rust run
def sheet(px,x0,x1,y0,y1,mat,t,seed):
    """Corrugated sheet in px columns x0..x1, rows y0..y1 of a face."""
    hi,lo=SHEET[mat]; n=y1-y0
    for y in range(y0,y1):
        r=y-y0; col,f=((hi,1.03),(hi,0.95),(lo,1.0))[r%3]
        f*=(0.78,0.9)[r] if r<2 else 1                         # shadow under the moulding
        for x in range(x0,x1):
            g=f*(0.93 if (x-x0)%20==19 else 1)*grain(x,y,seed); k=streak(x,seed)
            if k==0 and r<9: g*=0.88+0.012*r                   # rust runs from the top edge and grime at the foot
            if k in(1,4) and n-r<=8: g*=0.86+0.016*(n-r)
            if x-x0<1 or x1-x<=1: g*=0.86
            px[x,y]=mul(col,g*t)
def paint(c,face,w,h,seed):
    mat=c['faces'].get(face,c['mat']); t=TINT[face]; side=face in('north','south'); im=Image.new('RGBA',(w,h)); px=im.load()
    if mat=='sign' and face=='north':
        W,R,K=SWHITE+(255,),SRED+(255,),SBLACK+(255,)
        for x in range(w):
            for y in range(h): px[x,y]=W
        for y in range(1,10):
            for x in range(1,w-1): px[x,y]=K
        for y in range(2,9):
            i={2:4,8:4,3:2,7:2}.get(y,1)
            for x in range(1+i,w-1-i): px[x,y]=R
        text(px,(w-24)//2,3,"DANGER",W)
        for y,words in ((11,("AUTHORISED",)),(14,("VEHICLES","ONLY"))):      # too small for letters: one stroke per letter
            x=(w-(sum(2*len(s)-1 for s in words)+3*(len(words)-1)))//2
            for s in words:
                for _ in s: px[x,y]=px[x,y+1]=K; x+=2
                x+=2
        return im
    if mat in SHEET and side:
        if c['name']=='guide_panel': sheet(px,0,w,0,h,mat,t,seed); return im
        x0,x1,y0,y1=FX if mat=='fixed' else DX; x0,x1,y0,y1=(x0-CX)*Z.c,(x1-CX)*Z.c,y0*Z.c,y1*Z.c; rc=BASE['frame' if mat=='fixed' else 'dframe']
        for x in range(w):
            for y in range(h): px[x,y]=mul(rc,0.8*grain(x,y,seed)*t)         # sunk band between rim and moulding
        ax,bx=x0-c['a'][0],x1-c['a'][0]
        if face=='north': ax,bx=w-bx,w-ax
        ay,by=c['b'][1]-y1,c['b'][1]-y0
        if not FINE(c,face): sheet(px,math.floor(ax),math.ceil(bx),math.floor(ay),math.ceil(by),mat,t,seed); return im
        ring=im.copy(); sheet(px,max(0,math.floor(ax)),min(w,math.ceil(bx)),max(0,math.floor(ay)),min(h,math.ceil(by)),mat,t,seed)      # small gate: the edge of the sheet is cut in half pixels, so it ends under the thin moulding
        out=ring.resize((w*2,h*2),Image.NEAREST); box=(math.floor(ax*2),math.floor(ay*2),math.ceil(bx*2),math.ceil(by*2)); out.paste(im.resize((w*2,h*2),Image.NEAREST).crop(box),box[:2]); return out
    if face in c['hd']:                                                      # lettered band, 2 px per unit; shading stays in 2 px blocks
        for x in range(w):
            for y in range(h):
                f=1.12 if y<1 else 0.84 if y>=h-1 else 0.97
                px[x,y]=mul(BASE[mat],f*grain(x//2,y//2,seed)*t)
        col=LETTER+(255,); x=42
        for k in range(3):
            for r in range(5): px[x+k*3+abs(2-r),2+r]=col
        text(px,x+12,2,"KEEP CLEAR",col); return im
    base=SHEET[mat][1] if mat in SHEET else BASE.get(mat,SWHITE); noisy=mat in('post','frame','brace','dframe','sill')
    for x in range(w):
        for y in range(h):
            f=1.0
            if mat not in('lens','web','track','sign'):
                if h>=3: f*=1.12 if y==0 else 0.85 if y==h-1 else 1
                if w>=3: f*=1.06 if x==0 else 0.9 if x==w-1 else 1
            if mat=='post' and side and h>20: f*=0.84 if h-y<=3 else 0.92 if h-y<=6 else 1
            if mat=='web' and h>20: f*=0.9+0.1*y/h
            if noisy: f*=grain(x,y,seed)
            if mat=='dframe' and side and max(w,h)>40 and min(w,h)<=2 and hsh(x,y,seed)%53==0: f*=1.22     # chipped paint
            px[x,y]=mul(BASE['lamp'] if mat=='housing' and face not in('up','down') and y==h-1 else base,f*t)     # dark trim under the lamp housing
    return im
G0=dict(frame=[0,0,0],leaf=[123-CX,0,0],fixed_bay=[41.5-CX,0,0],guide=[170-CX,0,0])
for c in cubes: c['art']=(round((c['b'][0]-c['a'][0])*2),round((c['b'][1]-c['a'][1])*2))        # sign and lettering keep their own pixels when scaled
Z.scale(cubes,G0)
faces_px=[]
for c in cubes:
    d=[c['b'][i]-c['a'][i] for i in range(3)]
    for f,(w,h) in dict(north=(d[0],d[1]),south=(d[0],d[1]),east=(d[2],d[1]),west=(d[2],d[1]),up=(d[0],d[2]),down=(d[0],d[2])).items():
        faces_px.append((c,f)+(c['art'] if f in c['hd'] else (max(1,math.ceil(w-1e-6)),max(1,math.ceil(h-1e-6)))))
SIZE,TH=512,256
if Z.tag: TH=1024
x=y=rowh=0; pos={}
DN=[2 if FINE(c,f) else 1 for c,f,w,h in faces_px]
for i,(c,f,w,h) in sorted(enumerate(faces_px),key=lambda t:(-t[1][3]*DN[t[0]],-t[1][2])):
    w,h=w*DN[i],h*DN[i]
    if x+w>SIZE: x=0; y+=rowh; rowh=0
    assert y+h<=TH-8,'texture too small'
    pos[i]=(x,y); x+=w; rowh=max(rowh,h)
print('texture rows used',y+rowh)
if Z.tag: TH=next(t for t in(128,256,512,1024) if y+rowh<=t-8)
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
 textures=[dict(uuid=str(uuid.uuid4()),name=os.path.basename(NAME),source="data:image/png;base64,"+base64.b64encode(buf.getvalue()).decode(),path="",width=SIZE,height=TH,uv_width=SIZE,uv_height=TH,folder="",namespace="",id="0",particle=False,use_as_default=True,layers_enabled=False,sync_to_project="",render_mode="default",render_sides="auto",frame_time=1,frame_order_type="loop",frame_order="",frame_interpolate=False,visible=True,internal=True,saved=False,relative_path="")],
 variable_placeholders="",variable_placeholder_buttons=[],timeline_setups=[],unhandled_root_fields={})
json.dump(m,open(NAME+'.bbmodel','w')); print(len(els),'cubes')
