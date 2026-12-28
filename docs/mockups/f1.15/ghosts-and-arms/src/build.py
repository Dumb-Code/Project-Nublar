"""From the main checkout: python -B docs/mockups/f1.15/ghosts-and-arms/src/build.py
Only Pillow, NumPy, the repository's GeckoLib corner tables and local 26.2 assets.
"""
import base64
import io
import json
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.dont_write_bytecode = True
sys.path.insert(0, 'tools/dcm2bb')
import geo2blockmodel as geo

OUT = Path(__file__).resolve().parents[1]
ART = Path('common/src/main/resources/assets/projectnublar')
SHEETS = Path('.claude/worktrees/f4.3/build/playtest/f4.3/regular/f-body')
CLIENT = Path.home()/'.gradle/caches/fabric-loom/26.2/minecraft-client.jar'
INC, GEN = 'block/incubator', 'block/advanced_generator'
JEEP, TRUCK = 'entity/vehicle/jeep_roll_bar', 'entity/vehicle/truck_fmtv'
OPEN = 'entity/vehicle/jeep_open'
BLUE, GREEN, ORANGE, RED = '#3399FF', '#55FF55', '#FF891C', '#FF5555'
LIGHT, STRONG = (.50, .34), (.78, .50)  # colour mix, composite alpha
MIRROR = np.array([-1, 1, 1])


def vanilla(name):
    with zipfile.ZipFile(CLIENT) as jar:
        data = jar.read('assets/minecraft/textures/'+name+'.png')
    return Image.open(io.BytesIO(data)).convert('RGBA')


def rgb(hexcode):
    return np.array(list(bytes.fromhex(hexcode[1:])))


def picture(data):
    return Image.fromarray(np.clip(np.rint(data), 0, 255).astype('uint8'))


def model(name):
    path = ART/('geckolib/models/'+name+'.geo.json')
    data = json.loads(path.read_bytes())['minecraft:geometry'][0]
    return {b['name']: b for b in data['bones']}, data['description']['texture_width']


def faces(name, select, offset=0, scale=1):
    bones, width = model(name)
    texname = name + ('_dark' if name in (INC, GEN) else '')
    tex = np.asarray(Image.open(ART/('textures/'+texname+'.png')).convert('RGBA'))
    for key, bone in bones.items():
        part = select(key)
        if part is None:
            continue
        chain = [bone]
        while 'parent' in chain[-1]:
            chain.append(bones[chain[-1]['parent']])
        for c in bone.get('cubes', []):
            assert not c.get('mirror')
            size = np.array(c['size'])
            low = MIRROR*c['origin'] - [size[0], 0, 0]
            pad = c.get('inflate', 0)
            for face, (uv, span, rot) in geo.face_uvs(c).items():
                bits = np.array([geo.GECKO_VERTEX[v] for v in geo.GECKO_QUAD[face]])
                pts = low-pad+bits*(size+2*pad)
                for node in [c]+chain:
                    if 'rotation' in node:
                        pole = MIRROR*node['pivot']
                        matrix = np.array(geo.zyx(np.array(node['rotation'])*[-1,-1,1]))
                        pts = pole+(pts-pole)@matrix.T
                coords = np.array(geo.gecko_uvs(*uv, *span, rot))*len(tex)/width
                yield part, (pts+offset)*scale/16, coords, tex


class Camera:
    def __init__(self, size, eye, yaw, pitch, focal, cy=None):
        self.size = w,h = size
        self.eye = eye
        a,b = np.radians([yaw, pitch])
        back = np.array([np.sin(a), 0, np.cos(a)])
        right = np.array([back[2], 0, -back[0]])
        forward = -back*np.cos(b)-[0,np.sin(b),0]
        down = np.cross(forward, right)
        self.matrix = np.array([focal*right+w/2*forward,
                                focal*down+(cy if cy is not None else h/2)*forward,
                                forward])

    def project(self, points):
        p = (points-self.eye)@self.matrix.T
        return p[:,:2]/p[:,2,None]


class Layer:
    """Rasterize textured parallelograms with perspective-correct sampling and a z buffer."""
    def __init__(self, cam):
        self.cam = cam
        w,h = cam.size
        self.depth = np.full((h,w), np.inf)
        self.colour = np.zeros((h,w,3))

    def draw(self, pts, uv, tex, light=None):
        p,q,_,r = pts
        a,b = q-p,r-p
        n = np.cross(a,b)
        if np.linalg.norm(n)<1e-10:
            return
        if light is None:
            x,y,z = n/np.linalg.norm(n)
            light = .6*x*x+.8*z*z+1.*y*y
        xy = self.cam.project(pts)
        l,t = np.maximum(np.floor(xy.min(0)).astype(int),0)
        w,h = np.minimum(np.ceil(xy.max(0)).astype(int),self.cam.size)
        if w<=l or h<=t:
            return
        # Columns map unit face coordinates into homogeneous screen coordinates.
        m = self.cam.matrix@np.stack([a,b,p-self.cam.eye],1)
        if abs(np.linalg.det(m))<1e-9:
            return
        x,y = np.arange(l,w)[None,:]+.5, np.arange(t,h)[:,None]+.5
        u,v,d = [i*x+j*y+k for i,j,k in np.linalg.inv(m)]
        valid = (d>0)&(u>=-1e-9)&(u<=d+1e-9)&(v>=-1e-9)&(v<=d+1e-9)
        iy,ix = np.where(valid)
        z = 1/d[iy,ix]
        st = uv[0]+(u[iy,ix,None]*(uv[1]-uv[0])+v[iy,ix,None]*(uv[3]-uv[0]))*z[:,None]
        tx,ty = np.floor(st).astype(int).T
        px = tex[ty%len(tex), tx%tex.shape[1]]
        iy,ix = iy+t,ix+l
        keep = (px[:,3]>0)&(z<self.depth[iy,ix])
        loc = iy[keep],ix[keep]
        self.depth[loc] = z[keep]
        self.colour[loc] = px[keep,:3]*light


def ground(layer, scale, pad, shadow):
    cam = layer.cam
    y,x = np.indices(layer.depth.shape)+.5
    inv = np.linalg.inv(cam.matrix)
    dx,dy,dz = [i*x+j*y+k for i,j,k in inv]
    assert dy.max()<0
    layer.depth = -cam.eye[1]/dy
    x = cam.eye[0]+dx*layer.depth
    z = cam.eye[2]+dz*layer.depth
    gx,gz = np.floor(x*16+8).astype(int),np.floor(z*16+8).astype(int)
    stone = np.asarray(vanilla('block/stone'))[:,:,:3]
    grass = np.asarray(vanilla('block/grass_block_top'))[:,:,:3]*rgb('#91BD59')/255
    # Four fixed quarter turns, as on the randomly rotated vanilla floor tiles.
    rot = (gx//16*7+gz//16*13+gx//16*(gz//16))%4
    for _ in range(3):
        gx,gz = np.where(rot>0,15-gz,gx),np.where(rot>0,gx,gz)
        rot -= 1
    paving = (abs(x-pad[0])<pad[1])&(abs(z)<pad[2])
    layer.colour = np.where(paving[:,:,None],stone[gz%16,gx%16],grass[gz%16,gx%16])
    if shadow:
        shade = np.clip(2-((x/scale[0])**2+(z/scale[1])**2),0,1)
        layer.colour *= 1-.31*shade[:,:,None]


def obstacle(layer):
    # IncubatorMachine reserves two adjacent columns. Occupy the arm column.
    tex = np.asarray(vanilla('block/stone'))
    for corners in geo.FACE_CORNERS.values():
        layer.draw(np.array(corners)+[.5,0,-.5], np.array([[0,0],[0,16],[16,16],[16,0]]),tex)


def outline(image, cam):
    # PlacementBoxes.blockedBox draws all twelve edges over the scene.
    draw = ImageDraw.Draw(image)
    for side in geo.FACE_CORNERS.values():
        corners = (np.array(side)-.5)*(1+2/64)+[1,.5,0]
        pts = list(map(tuple,cam.project(corners)))
        draw.line(pts+[pts[0]], RED, width=3)


def scene(name, base=False, blocked=False):
    # Target, distance, azimuth, elevation, focal length in pixels, stone pad, shadow radii.
    size = (640,480) if base else (800,460)
    target,dist,az,el,f,pad,shadow = {
        INC: ((.48,.41,0),4,205,29,855,(.5,1,1.5),(.7,.76)) if base else
             ((0,.60,0),4,211,34,810,(0,1.5,1.5),(.72,.78)),
        GEN: ((0,.80,0),8,233,23,970,(0,3.5,3.5),(1.15,1.98)),
        OPEN: ((0,1.18,.24),11,251,46,975,(0,2.5,3.5),(1.7,3.12)),
    }[name]
    a,b = np.radians([az,el])
    cam = Camera(size, target+dist*np.array([np.sin(a)*np.cos(b),np.sin(b),np.cos(a)*np.cos(b)]),az,el,f)
    # One visible front and one visible reverse surface. This keeps nested
    # cubes from making a translucent assembly look solid.
    solid,ghost,back = Layer(cam),Layer(cam),Layer(cam)
    ground(solid,shadow,pad,not base)
    if blocked:
        obstacle(solid)

    def select(key):
        if name==INC:
            if key in ('body','power_port'):
                return ghost if base else solid
            if key=='nest' and not base:
                return ghost
        elif name==GEN:
            if key in ('chassis','light_head_left','light_head_right'):
                return solid
            if (key in ('body','housing_skirt','power_port_left','power_port_right',
                        'light_marker_left','light_marker_right','roof_hatch','logo_roof') or
                    key.startswith(('light_port_', 'light_tail_', 'light_status_'))):
                return ghost
        else:
            return ghost if key in ('seats','backrest_driver') else solid

    for layer,pts,uv,tex in faces(name,select,[16,0,0] if name==INC else 0,1.4 if name==OPEN else 1):
        if layer is ghost:
            normal = np.cross(pts[1]-pts[0],pts[2]-pts[0])
            if normal@(cam.eye-pts[0]) < 0:
                layer = back
        layer.draw(pts,uv,tex)
    mask = ghost.depth<solid.depth
    assert mask.any()
    print(name, 'visible ghost pixels',mask.sum())
    def tint(colour, strength, mark=False):
        mix,alpha = strength
        pixels = solid.colour.copy()
        for layer in (back,ghost):
            visible = layer.depth+1e-6<solid.depth
            source = layer.colour[visible]
            value = source@[.2126,.7152,.0722]/255
            dyed = source*(1-mix)+rgb(colour)*mix*(.72+.52*value[:,None])
            pixels[visible] = pixels[visible]*(1-alpha)+np.minimum(255,dyed)*alpha
        im = picture(pixels)
        if mark:
            outline(im,cam)
        return im
    return tint


def driver(name):
    truck = name==TRUCK
    # VehicleSpec, VehicleBones.inFile and DriverHandsLayer. Work in blocks
    # after vehicle scale, before the common body transform, at zero lock.
    if truck:
        scale = 1
        seat = np.array([-.69,2.06,-3.16])
        aside,up,grip,high,behind = .35,.33,.193,.111,.026
        pitch,eye_height = 8.25,1.007
    else:
        scale = 1.4
        seat = np.array([-.57,1.14,.43])
        aside,up,grip,high,behind = .36,.22,.169,.098,.036
        pitch,eye_height = 5.8,1.008
    pivot = model(name)[0]['steering_wheel']['pivot']
    wheel = MIRROR*pivot*scale/16
    # VehicleView. Effective pitch and eye rise fitted to the top-speed cell
    # after suspension motion. JudgeSheet crops the lower middle of 1280x720.
    eye = seat+[0,eye_height+(.31 if truck else .19),.5 if truck else .6]
    cam = Camera((640,420),eye,0,pitch,360/np.tan(np.radians(35)),60)
    sheet = SHEETS/('f43_seat_truck.png' if truck else 'f43_seat_jeep.png')
    frame = Image.open(sheet).convert('RGB').crop((1304,0,1944,420))

    # Preserve the original rim wherever it is closer to the camera.
    rim = Layer(cam)
    for _,pts,uv,tex in faces(name,lambda k: True if k=='steering_wheel' else None,scale=scale):
        rim.draw(pts,uv,tex)
    hud = Image.new('RGBA',frame.size)
    for key,xy in [('hotbar',(47,354)),('hotbar_selection',(44,351))]:
        sprite = vanilla('gui/sprites/hud/'+key)
        hud.alpha_composite(sprite.resize((sprite.width*3,sprite.height*3),Image.Resampling.NEAREST),xy)

    def pose(sign):
        start = seat+[sign*aside,up,.05]
        end = wheel+[sign*grip,high,behind]
        delta = end-start
        length = np.linalg.norm(delta)
        # Columns X and Z of the shortest rotation taking -Y to the reach.
        x,y,z = delta/length
        X = np.array([1-x*x/(1-y),x,-x*z/(1-y)])
        Z = np.array([-z*x/(1-y),z,1-z*z/(1-y)])
        return start,end,length,X,Z

    def render(progress,slim=False):
        arm = Layer(cam)
        tex = np.array(vanilla('entity/player/'+('slim' if slim else 'wide')+'/efe'))
        width = 3 if slim else 4
        factors = []
        for sign in (-1,1):
            start,end,length,X,Z = pose(sign)
            factor = .56+progress*(length/.75-.56)
            factors.append(factor)
            # Local X points inward on either arm. The eye sees the two
            # adjacent long faces. The cuff is a separate inflated skin layer.
            for sleeve in (False,True):
                extra = .25 if sleeve else 0
                across = -sign*X*(width/2+extra)*factor/16
                deep = Z*(2+extra)*factor/16
                along = (end-start)*extra/12
                if sign<0:
                    u = 48 if sleeve else 32
                    v = 52
                    bands = [(u+4+width,u+4),(u+4,u)]
                    light = [(.996 if truck else 1),(.834 if truck else .84)]
                else:
                    v = 36 if sleeve else 20
                    bands = [(44,44+width),(44+width,48+width)]
                    light = [1,(.716 if truck else .722)]
                span = [-across-deep,across-deep,across+deep]
                for i,(l,r) in enumerate(bands):
                    p,q = span[i:i+2]
                    points = np.array([start-along+p,start-along+q,end+along+q,end+along+p])
                    uv = np.array([(l,v),(r,v),(r,v+12),(l,v+12)])
                    arm.draw(points,uv,tex,light[i])
        mask = arm.depth<rim.depth
        out = frame.copy()
        painted = picture(arm.colour).convert('RGBA')
        painted.alpha_composite(hud)
        out.paste(painted.convert('RGB'), mask=Image.fromarray(mask))
        return out,mask,factors

    # The source skin is slim. Register before substituting the requested
    # four-pixel model in *all* columns, including the current thickness.
    check,original,_ = render(0,True)
    reference = np.asarray(frame).astype(int)
    check_area = original.copy()
    check_area[351:] = False
    diff = np.max(abs(reference-np.asarray(check)),axis=2)
    match = np.mean(diff[check_area]<=2)
    print(name,'slim skin match within two levels',match)
    assert match>.98
    previous = original
    results = []
    for step in (0,.5,1):
        im,mask,values = render(step)
        print(name,values,'area',mask.sum(),'uncovered',np.sum(previous&~mask))
        assert not (previous&~mask).any()
        assert mask.sum()>previous.sum()
        results.append((im,values))
        previous = mask
    return results


BG, INK, MUTED, GOLD = '#101416','#F2F1EA','#B9C4C7','#F3C36A'
FONT = vanilla('font/ascii').getchannel('A')


def label(main,detail='',accent=GOLD):
    # Vanilla glyphs at native resolution. Keep the short line separate
    # from its picture for a legible size at different viewport widths.
    canvas = Image.new('RGB',(400,10),BG)
    x = 0
    if detail:
        ImageDraw.Draw(canvas).rectangle((0,1,5,6),accent)
        x = 10
    for words,colour in [(main,INK),(detail,MUTED)]:
        for letter in words:
            u,v = ord(letter)%16*8,ord(letter)//16*8
            glyph = FONT.crop((u,v,u+8,v+8))
            if not glyph.getbbox():
                x += 4
                continue
            canvas.paste(colour,(x,0,x+8,8),glyph)
            x += glyph.getbbox()[2]+1
        x += 7
    return canvas.crop((0,0,x-(8 if detail else 15),10))


def embed(im,alt='',scale=1):
    data = io.BytesIO()
    im.save(data,'PNG')
    encoded = base64.b64encode(data.getvalue()).decode()
    return (f'<img width="{im.width*scale}" height="{im.height*scale}" alt="{alt}" '
            f'src="data:image/png;base64,{encoded}">')


STYLE = """
*{box-sizing:border-box}
body{margin:0;background:#101416;color:#f2f1ea}
main{max-width:1496px;margin:auto;padding:clamp(14px,3.4vw,50px)}
h1,h2{display:flex;align-items:center;gap:24px;margin:0 0 22px}
h2{margin-top:56px}
h1:after,h2:after{content:"";background:#374145;flex:1;height:2px}
h1 img,h2 img{max-width:100%}
.row{display:grid;gap:clamp(10px,1.3vw,22px);grid-template-columns:repeat(var(--count),minmax(0,1fr))}
.row+.row{margin-top:28px}
figure{margin:0;min-width:0;break-inside:avoid}
img{display:block;max-width:100%;height:auto}
figure>img{width:100%}
figcaption{margin-top:12px}
figcaption img,h1 img,h2 img{image-rendering:pixelated}
@media(max-width:760px){.trio{grid-template-columns:1fr;gap:22px}.trio figure{width:min(100%,640px);margin:auto}}
@media(max-width:700px){.row{grid-template-columns:1fr;gap:22px}main{max-width:680px}h2{margin-top:38px}}
@media print{.row{break-inside:avoid}h2{break-before:page}body{print-color-adjust:exact}}
"""


def heading(level,title):
    return f'<h{level}>'+embed(label(title),title,3)+f'</h{level}>'


def row(filename,cells):
    width,height = cells[0][0].size
    count = len(cells)
    gap = 24
    shot = Image.new('RGB',(count*(width+gap)-gap,height+58),BG)
    cls = 'row trio' if count==3 else 'row'
    html = [f'<div class="{cls}" style="--count:{count}">']
    for index,(im,main,detail,colour,description) in enumerate(cells):
        assert im.size==(width,height)
        text = label(main,detail,colour)
        x = index*(width+gap)
        shot.paste(im,(x,0))
        line = text.resize((text.width*3,30),Image.Resampling.NEAREST)
        assert line.width<=width
        shot.paste(line,(x,height+16))
        html.append('<figure>'+embed(im,description)+'<figcaption>'+
                    embed(text,main+'  '+detail,2)+'</figcaption></figure>')
    shot.save(OUT/'shots'/(filename+'.png'))
    return ''.join(html)+'</div>'


def build():
    (OUT/'shots').mkdir(exist_ok=True)
    html = ['''<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src data:; style-src 'unsafe-inline'">
<title>Placement ghosts and arms at the wheel</title>
<style>''', STYLE,'</style></head><body><main>', heading(1,'Placement ghosts')]
    for name,title,colour,hue,context in [
        (INC,'Incubator Nest',BLUE,'blue','on the placed Base'),
        (GEN,'Advanced Generator Housing',GREEN,'green','over the Chassis'),
        (OPEN,'Jeep seats',ORANGE,'orange','in the open Jeep with its wheels fitted')
    ]:
        draw = scene(name)
        html.append(row(name.split('/')[-1],[
            (draw(colour,strength),title,word+' '+hue,colour,
             word+' '+hue+' preview '+context) for word,strength in [('Light',LIGHT),('Strong',STRONG)]
        ]))
    empty = scene(INC,True)
    blocked = scene(INC,True,True)
    html.append(row('incubator-base',[
        (empty(BLUE,STRONG),'Incubator Base','Clear',BLUE,'Blue Base over empty stone'),
        (blocked(RED,STRONG),'Blocked','Red ghost',RED,'Red Base beside the blocking stone'),
        (blocked(BLUE,STRONG,True),'Blocked','Red outline',RED,'Blue Base with the blocking stone outlined in red')
    ]))
    html.append(heading(2,'Arms at the wheel'))
    for name,title in [(JEEP,'Roll bar Jeep'),(TRUCK,'Truck')]:
        cells = []
        for (im,values),word in zip(driver(name),['Today','Halfway','Proportional']):
            percent = f'{np.mean(values):.0%}'
            cells.append((im,title,word+' '+percent,GOLD,
                          title+' from the driver seat with wide arms at '+percent+' thickness'))
        html.append(row(name.split('/')[-1]+'-arms',cells))
    html.append('</main></body></html>')
    (OUT/'index.html').write_text('\n'.join(html),encoding='utf8')


if __name__=='__main__':
    build()
