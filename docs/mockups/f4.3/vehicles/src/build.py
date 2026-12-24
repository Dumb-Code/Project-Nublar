"""Run python -B build.py. Reads the local artist files and 26.2 client without extracting archives."""
from pathlib import Path
import base64, json, zipfile
from PIL import Image

src = Path(__file__).resolve().parent
out = src.parent
repo = out.parents[3]
home = Path.home()
base = home / 'Documents/Minecraft Modding/ProjectNublar-Assets/assets/vehicles'
files = sorted((base/'wrangler_jeep').glob('*With wheels*/*/*.bbmodel')) + list((base/'truck_fmtv_camoflauge_cargo').glob('*.bbmodel'))
assert len(files) == 4
three = home/'AppData/Local/blockbench-mcp-headless/render/node_modules/three'
png = {}
def embed(key, data):
    png[key] = 'data:image/png;base64,' + base64.b64encode(data).decode()

with zipfile.ZipFile(home/'.gradle/caches/fabric-loom/26.2/minecraft-client.jar') as jar:
    for name in ('block/stone block/grass_block_top block/dirt block/sand block/oak_leaves block/oak_log '
                 'entity/player/wide/steve font/ascii gui/sprites/hud/hotbar gui/sprites/hud/hotbar_selection '
                 'gui/sprites/hud/heart/full gui/sprites/hud/heart/container particle/flame particle/flash '
                 'particle/spark_0 particle/generic_0 gui/sprites/hud/crosshair').split():
        embed(name.split('/')[-1], jar.read('assets/minecraft/textures/'+name+'.png'))
for f in (repo/'common/src/main/resources/assets/projectnublar/textures/particle').glob('dust_*.png'):
    embed(f.stem, f.read_bytes())
for f in (repo/'build/art/f4.3').glob('tyre_mark_*.png'):
    embed(f.stem, f.read_bytes())

seats = [{118,119,121,123,125,126},{109,111,113,115,116,154},{101,102,103,105,107,108}]
order = ['east','west','up','down','south','north']
cream = set('b5a688 a19072 ab9b7d 978567 bfb194 bfb090 c9bca1 d3c6a9 c9bb9c'.split())
red = set('9e2523 94201e 8a1b19 a82d2b b23131 a82a28 b2302e bc3735 b2312f 761311 941d1b'.split())
camo = set('2c393e 273338 354349 212b2f 3f5056 495d64 536970 151b1e 161d21 1d2629'.split())

def paint(j,i,name,x,y,c,path):
    if j==3:
        if c not in camo or 39<=i<=55 or 'wheels' in path or 'Salone' in path or 'Glass' in path: return 0
        panel = i in {*range(13),*range(19,23),*range(27,32),56,59,62,81,82,112,120,*range(183,187),209,210,211} or ('Doors' in path and i not in {73,74,205,206})
        return 2 if panel else 1
    if j<2 and i in (81,83) and c in red: return 2
    # Only exterior sheet metal. Protect door art, plate, wheels, lamps, hood lettering and side digits.
    if not (i<42 or i in {53,54,55,56,57,*range(67,81)} or i in [range(96,100),range(87,91),range(83,87)][j]
            or i==[127,117,109][j] or i in [{107,110,111,113,114,115,116},{98,101,102,104,105,106,107},{90,93,94,96,97,98,99}][j]): return 0
    if i==28 and name=='up' and y>=5 and c in red: return 0
    if i in (0,41) and name==('west' if i==0 else 'east') and 4<=y<14 and (x<10 if i==0 else x>=4) and c in cream: return 0
    return 1 if c in cream else 2 if c in red else 0

def model(j,f):
    truck = j==3
    m = json.loads(f.read_bytes())
    tex = f.parent/'FMTVCamouflageCargoTruck.png' if truck else next(f.parent.glob('*.png'))
    embed('car'+str(j),tex.read_bytes())
    im = Image.open(tex).convert('RGBA')
    size = m['resolution']['width']
    ratio = im.width/size
    mask = bytearray(im.width*im.height)
    paths = {}
    def walk(nodes,path,transforms):
        for n in nodes:
            if isinstance(n,str):
                paths[n] = (path,transforms)
            else:
                rot = n.get('rotation',[0]*3)
                walk(n['children'],path+[n['name']],transforms+([[n['origin'],rot]] if any(rot) else []))
    walk(m['outliner'],[],[])
    cubes = []
    for i,e in enumerate(m['elements']):
        path,groups = paths[e['uuid']]
        part = 'body'
        if truck:
            if 'Salone' in path: part='seat'
            if path[-1].startswith('Wheel'): part='w'+str(int(path[-1][-1])-1)
        elif i in seats[j]: part='seat'
        elif path[-1] in ('Wheel2','Wheel3'):
            x,_,z=e['origin']
            part='w'+str(int(x>0)*2+int(z>0))
        uv=[]
        for name in order:
            a=e['faces'][name]
            assert not a.get('rotation')
            if a.get('texture') is None:
                uv.append(None)
                continue
            uv.append(a['uv'])
            x,y,X,Y=[round(v*ratio) for v in a['uv']]
            x,X=sorted((x,X))
            y,Y=sorted((y,Y))
            for v in range(y,Y):
                for u in range(x,X):
                    p=im.getpixel((u,v))
                    if p[3]:
                        mask[v*im.width+u]=paint(j,i,name,u-x,v-y,'%02x%02x%02x'%p[:3],path)
        cubes.append([part,e['from'],e['to'],uv,[[e['origin'],e.get('rotation',[0]*3)]]+groups[::-1]])
    assert len(cubes)==[215,212,197,310][j]
    for w in range(6 if truck else 4):
        assert sum(c[0]=='w'+str(w) for c in cubes)==(14 if truck else 13)
    print(f.name,len(cubes),'cubes',mask.count(1),mask.count(2),'paint pixels')
    return [size,cubes,base64.b64encode(mask).decode()]

models=[model(j,f) for j,f in enumerate(files)]
def read(p): return p.read_text(encoding='utf8')
code = ('const T={};(function(exports){\n'+read(three/'build/three.cjs')+'\n})(T);\n'
        +'const DATA='+json.dumps([png,models],separators=(',',':'))+';\n'
        +'\n'.join(read(src/(s+'.js')) for s in ('model','field','drive','effects','page','camera')))
assert '</script' not in code.lower()
html = read(src/'layout.html').replace('/*code*/',code)
assert len(html.encode())<15_000_000
(out/'index.html').write_text(html,encoding='utf8')
print(len(html.encode()),'bytes')