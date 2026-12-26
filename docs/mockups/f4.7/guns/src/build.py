"""Bakes the gun mechanics mockup into one self-contained ../index.html.

Run: python3 -I build.py [--jar CLIENT_JAR] [--three THREE_CJS]
  --jar    the vanilla 26.2 client jar (read in place, nothing is unpacked)
  --models another folder of .bbmodel files, --out another output file (used by the tests)
  --three  node_modules/three/build/three.cjs (npm install three@0.170.0 outside the repo; newer versions have no single file)
Both also come from the environment: MC_CLIENT_JAR, THREE_CJS.

Real art, never redrawn: the .bbmodel files in models/ with their own textures, the mod's
dinosaurs, Jeep and fence post, and the vanilla textures. The .bbmodel files are parsed as JSON only.
"""
import argparse, base64, json, os, re, struct, zipfile
from pathlib import Path

src = Path(__file__).resolve().parent
out = src.parent
repo = out.parents[3]
scratch = Path('/tmp/claude-0/s/914825678195/scratchpad')
args = argparse.ArgumentParser()
args.add_argument('--jar', default=os.environ.get('MC_CLIENT_JAR', scratch/'jar/client.jar'))
args.add_argument('--three', default=os.environ.get('THREE_CJS', scratch/'gunmock/npm/node_modules/three/build/three.cjs'))
args.add_argument('--models', default=src/'models', help='folder with the .bbmodel files')
args.add_argument('--out', default=out/'index.html')
args.add_argument('--no-ref', action='store_true', help='leave out src/sounds_ref (third-party reference audio, local only): the build that goes into git')
args = args.parse_args()
assets = repo/'common/src/main/resources/assets/projectnublar'
species_dir = repo/'common/src/main/resources/data/projectnublar/species'
spec_file = repo/'reports/Gun design spec for F4.7.md'
FACES = ['east', 'west', 'up', 'down', 'south', 'north']   # three.js BoxGeometry order
images = {}


def embed(key, data):
    assert data[:8] == b'\x89PNG\r\n\x1a\n', key
    images[key] = 'data:image/png;base64,' + base64.b64encode(data).decode()
    return struct.unpack('>II', data[16:24])


# --- vanilla -------------------------------------------------------------------------------------
VANILLA = {
    'grass': 'block/grass_block_top', 'dirt': 'block/dirt', 'stone': 'block/stone', 'glass': 'block/glass',
    'planks': 'block/oak_planks', 'wool': 'block/white_wool', 'obsidian': 'block/obsidian', 'iron': 'block/iron_block',
    'steve': 'entity/player/wide/steve', 'font': 'font/ascii',
    'hotbar': 'gui/sprites/hud/hotbar', 'hotbar_sel': 'gui/sprites/hud/hotbar_selection',
    'heart': 'gui/sprites/hud/heart/full', 'heart_half': 'gui/sprites/hud/heart/half', 'heart_empty': 'gui/sprites/hud/heart/container',
    'crosshair': 'gui/sprites/hud/crosshair', 'button': 'gui/sprites/widget/button',
    'button_hi': 'gui/sprites/widget/button_highlighted', 'button_off': 'gui/sprites/widget/button_disabled',
    'spyglass': 'misc/spyglass_scope', 'flash': 'particle/flash', 'spark': 'particle/spark_0', 'flame': 'particle/flame',
    'smoke': 'particle/generic_5', 'big_smoke': 'particle/big_smoke_4', 'boom': 'particle/explosion_6',
    'armour_iron_1': 'entity/equipment/humanoid/iron', 'armour_iron_2': 'entity/equipment/humanoid_leggings/iron',
    'armour_diamond_1': 'entity/equipment/humanoid/diamond', 'armour_diamond_2': 'entity/equipment/humanoid_leggings/diamond',
    'armour_netherite_1': 'entity/equipment/humanoid/netherite', 'armour_netherite_2': 'entity/equipment/humanoid_leggings/netherite',
}
VANILLA |= {f'crack{i}': f'block/destroy_stage_{i}' for i in range(10)}
with zipfile.ZipFile(args.jar) as jar:
    assert json.loads(jar.read('version.json'))['id'] == '26.2'
    font = json.loads(jar.read('assets/minecraft/font/include/default.json'))
    glyphs = next(p['chars'] for p in font['providers'] if p.get('file', '').endswith('ascii.png'))
    for key, name in VANILLA.items():
        embed(key, jar.read(f'assets/minecraft/textures/{name}.png'))


# --- the artist's guns ---------------------------------------------------------------------------
def bb_gun(path):
    """One entry per named group: [name, shown in the file, [cube], name of the parent group].
    A cube is [from, to, faces, turns]."""
    m = json.loads(path.read_text(encoding='utf8'))
    tex, units = [], []
    for i, t in enumerate(m['textures']):
        key = f'{path.stem}:{i}'
        if ',' not in t.get('source', ''):
            raise SystemExit(f'{path.name}: texture "{t.get("name")}" is not embedded in the file')
        embed(key, base64.b64decode(t['source'].split(',', 1)[1]))
        tex.append(key)
        units.append((t.get('uv_width') or m['resolution']['width'], t.get('uv_height') or m['resolution']['height']))
    ids = {str(t.get(k)): i for i, t in enumerate(m['textures']) for k in ('uuid',) if t.get(k)}
    elements = {e['uuid']: e for e in m['elements']}
    detail = {g['uuid']: g for g in m.get('groups', [])}   # Blockbench 5 keeps names and turns here
    parts, order = {}, []

    def part(name, shown, parent):
        # The AT4 names six groups "tail" and the taser two "Needle": same name, same part.
        if name not in parts:
            parts[name] = [name, bool(shown), [], parent]
            order.append(name)
        return parts[name][2]

    def cube(e, turns):
        faces = []
        for f in FACES:
            a = e['faces'].get(f)
            if not a or a.get('texture') is None:
                faces.append(0)
                continue
            i = a['texture'] if isinstance(a['texture'], int) else ids[a['texture']]
            u, (w, h) = a['uv'], units[i]
            faces.append([i, round(u[0]/w, 5), round(u[1]/h, 5), round(u[2]/w, 5), round(u[3]/h, 5), a.get('rotation', 0)//90])
        rot, grow = e.get('rotation') or [0, 0, 0], e.get('inflate') or 0
        own = [[e.get('origin', [0, 0, 0]), rot]] if any(rot) else []
        return [[round(v-grow, 4) for v in e['from']], [round(v+grow, 4) for v in e['to']], faces, own+turns]

    def walk(nodes, name, shown, turns, parent):
        for n in nodes:
            if isinstance(n, str):
                if elements.get(n, {}).get('type', 'cube') == 'cube':
                    part(name, shown, parent).append(cube(elements[n], turns))
                continue
            n = {**detail.get(n['uuid'], {}), **n}
            rot = n.get('rotation') or [0, 0, 0]
            nested = [[n['origin'], rot]]+turns if any(rot) else turns
            own = 'rocket' if n['name'] == 'tail' else n['name']
            part(own, n.get('visibility', True), name)
            walk(n['children'], own, n.get('visibility', True), nested, name)

    walk(m['outliner'], 'loose boxes', True, [], None)
    display = (m.get('display') or {}).get('thirdperson_righthand')
    return {'tex': tex, 'parts': [parts[n] for n in order if parts[n][2]], 'boxes': len(elements),
            'thirdPersonScale': (display or {}).get('scale', [1])[0]}


ALWAYS = {'acutaserrifle', 'at4', 'daninjectjm', 'drdtacticalparatus', 'grizzly', 'lindstradt', 'm134minigun', 'm16a2',
          'marlin1895', 'parkstaffelectricrod', 'spas12', 'utasuts15'}
# Used as soon as the file is in the folder. Until then the page draws a labelled grey box. See models/README.md.
WHEN_PRESENT = {'netgun', 'sg552', 'flaregun'}
files = {p.stem: p for p in sorted(Path(args.models).glob('*.bbmodel'))}
assert ALWAYS <= set(files), ALWAYS-set(files)
assert set(files) <= ALWAYS | WHEN_PRESENT, f'unknown model names: {set(files)-ALWAYS-WHEN_PRESENT}'
guns = {name: bb_gun(p) for name, p in files.items()}


# --- the mod's own GeckoLib models ----------------------------------------------------------------
def geo(path, texture, split=()):
    """Bedrock geometry to the same cube form. X is mirrored, as GeckoLib and Blockbench do on load."""
    g = json.loads(path.read_text(encoding='utf8'))['minecraft:geometry'][0]
    tw, th = g['description']['texture_width'], g['description']['texture_height']
    key = path.name.split('.')[0]
    embed(key, texture.read_bytes())
    bones = {b['name']: b for b in g['bones']}

    def turn(b):
        p, r = b.get('pivot', [0, 0, 0]), b.get('rotation') or [0, 0, 0]
        return [[[-p[0], p[1], p[2]], [-r[0], -r[1], r[2]]]] if any(r) else []

    def chain(b, stop=None):
        turns = []
        while b:
            if b['name'] == stop:
                break
            turns += turn(b)
            b = bones.get(b.get('parent'))
        return turns

    def home(b):
        while b:
            if b['name'] in split:
                return b['name']
            b = bones.get(b.get('parent'))
        return 'body'

    parts = {}
    for b in g['bones']:
        for c in b.get('cubes', []):
            (x, y, z), (w, h, d) = c['origin'], c['size']
            grow = c.get('inflate', b.get('inflate', 0)) or 0
            lo, hi = [-(x+w)-grow, y-grow, z-grow], [-x+grow, y+h+grow, z+d+grow]
            uv, faces = c.get('uv', [0, 0]), []
            if isinstance(uv, dict):
                for f in FACES:
                    a = uv.get(f)
                    if not a:
                        faces.append(0)
                        continue
                    (u, v), (sw, sh) = a['uv'], a.get('uv_size', [0, 0])
                    q = [u+sw, v+sh, u, v] if f in ('up', 'down') else [u, v, u+sw, v+sh]
                    faces.append([0, q[0]/tw, q[1]/th, q[2]/tw, q[3]/th, a.get('uv_rotation', 0)//90])
            else:
                u, v = uv
                W, H, D = int(w), int(h), int(d)
                box = {'east': [u, v+D, D, H], 'west': [u+D+W, v+D, D, H], 'up': [u+D+W, v+D, -W, -D],
                       'down': [u+D+2*W, v, -W, D], 'south': [u+2*D+W, v+D, W, H], 'north': [u+D, v+D, W, H]}
                if c.get('mirror', b.get('mirror')):
                    box = {f: [q[0]+q[2], q[1], -q[2], q[3]] for f, q in box.items()}
                    box['east'], box['west'] = box['west'], box['east']
                for f in FACES:
                    q = box[f]
                    faces.append([0, q[0]/tw, q[1]/th, (q[0]+q[2])/tw, (q[1]+q[3])/th, 0])
            faces = [f and [f[0]]+[round(n, 5) for n in f[1:5]]+[f[5]] for f in faces]
            r, own = c.get('rotation') or [0, 0, 0], []
            if any(r):
                p = c.get('pivot', [0, 0, 0])
                own = [[[-p[0], p[1], p[2]], [-r[0], -r[1], r[2]]]]
            parts.setdefault(home(b), []).append([[round(n, 4) for n in lo], [round(n, 4) for n in hi], faces, own+chain(b)])
    pivots = {}
    for name in split:
        p = bones[name].get('pivot', [0, 0, 0])
        pivots[name] = [[-p[0], p[1], p[2]], chain(bones.get(bones[name].get('parent')))]
    return {'tex': [key], 'parts': [[n, True, c] for n, c in parts.items()], 'pivots': pivots}


HEAD = {'velociraptor': 'head', 'dilophosaurus': 'head', 'gallimimus': 'head', 'triceratops': 'head',
        'tyrannosaurus_rex': 'head', 'brachiosaurus': 'head1'}
mods, species = {}, {}
for s, head in HEAD.items():
    mods[s] = geo(assets/f'geckolib/models/entity/{s}.geo.json', assets/f'textures/entity/{s}/female/{s}.png', (head,))
    mods[s]['head'] = head
    d = json.loads((species_dir/f'{s}.json').read_text(encoding='utf8'))
    species[s] = {'health': d['stats']['max_health'], 'defense': d['stats']['defense'], 'mass': d['body']['adult_mass_kg'],
                  'weight': d['body']['weight_class'], 'height': d['growth']['base_height_blocks'], 'walk': d['movement']['walk_speed'],
                  'run': d['movement']['run_speed'], 'temper': d['behaviour']['flee_or_stand'], 'bite': d['stats']['attack_damage']}
WHEELS = ('wheel_rear_left', 'wheel_front_left', 'wheel_rear_right', 'wheel_front_right')
mods['jeep_roll_bar'] = geo(assets/'geckolib/models/entity/vehicle/jeep_roll_bar.geo.json', assets/'textures/entity/vehicle/jeep_roll_bar.png', WHEELS)
mods['low_security_electric_fence_post'] = geo(assets/'geckolib/models/block/low_security_electric_fence_post.geo.json',
                                               assets/'textures/fence/low_security_electric_fence_post.png')


# --- the spec's own kill tables, so that the page compares itself with the text and not with a copy ------
def tables():
    text = spec_file.read_text(encoding='utf8')
    text = re.sub(r'\[([^\]]+)\]\[[^\]]+\]', r'\1', text)

    def table(start, first=0):
        rows, lines = [], text[text.index(start, first):].split('\n')[1:]
        while not lines[0].startswith('|'):
            lines.pop(0)
        for line in lines:
            if not line.startswith('|'):
                break
            rows.append([c.strip().replace('*', '') for c in line.strip().strip('|').split('|')])
        return rows
    return {'players': table('**Players: hits / seconds to kill** ('), 'dinosaurs': table('**Dinosaurs: hits / seconds to kill a healthy adult**'),
            'presets': table('**Server presets (PROPOSED).**'), 'stopping': table('**Players: hits / seconds to kill with Stopping Power**'),
            'dinoStopping': table('**Dinosaurs: hits to kill with Stopping Power, none'), 'dinoBigGame': table('**Dinosaurs: hits to kill with Big Game, none')}


def read(p):
    return Path(p).read_text(encoding='utf8')


import base64
ref, sets = (src/'sounds_ref' if not args.no_ref else src/'_no_reference_audio'), {}   # sounds_ref is local only (not in git): one folder per source, loose files count as tacz
def add_sound(key, p):
    sets.setdefault(key, {})[p.stem.replace('_quiet', ':quiet')] = base64.b64encode(p.read_bytes()).decode()
for p in sorted(ref.glob('*.ogg')):
    add_sound('tacz', p)
for d in sorted(q for q in ref.glob('*') if q.is_dir() and q.name != 'synth' and not q.name.startswith('_')):
    for p in sorted(d.glob('*.ogg')):
        add_sound(d.name, p)
if 'cc0' not in sets:
    for p in sorted((src/'sounds').glob('*.mp3')):
        add_sound('cc0', p)
# The weapon bank: every weapon of the uploaded packs, as layers (crack, body, thump, mechanism, tail) with variations.
ROLE = lambda g: 'tail' if g['dur'] >= 3 else 'mech' if g['onset'] > .015 and g['db'] < -6 else 'thump' if g['low'] > .7 else 'crack' if g['cen'] > 2500 else 'body'
SKIP_CLASS = ('Pistols', 'Submachine Guns', 'Energy-Based')
DEFAULT_WEAPON = {'m16': 'M4', 'sg': 'M13B', 'spas': 'Bryson_800', 'uts': 'Expedite_12', 'marlin': 'Lockwood_Mk2', 'boar': 'Victus_XMR', 'paratus': 'SO_14', 'at4': 'RPG_7', 'gl': 'SPW_40MM', 'dan': 'Stim_Pistol', 'lind': 'Crossbow'}
def layers(groups, kind, keep):
    out = []
    for g in sorted((g for g in groups if g['kind'] == kind and g['db'] > -24), key=lambda g: -g['n']):
        if any(abs(o['dur']-g['dur']) < .12*max(o['dur'], g['dur']) and abs(o['cen']-g['cen']) < .3*max(o['cen'], g['cen']) for o in out):
            continue                                   # the same layer again, kept by the pack for another slot of the bank
        out.append({'role': ROLE(g), 'n': g['n'], 'dur': g['dur'], 'db': g['db'], 'cen': g['cen'], 'clips': g['clips'][:keep]})
    return sorted(out, key=lambda l: ['crack', 'body', 'thump', 'mech', 'tail'].index(l['role']))
raw_bank = json.loads((ref/'_bank/index.json').read_text()) if (ref/'_bank/index.json').exists() else {}
bank, bank_data = {}, {}
for key, w in raw_bank.items():
    special = key in ('Stim_Pistol',)
    if (w['cls'] in SKIP_CLASS and not special) or not any(g['kind'] == 'fire' for g in w['groups']):
        continue
    mine = key in DEFAULT_WEAPON.values()
    bank[key] = {'name': w['name'], 'cls': w['cls'], 'fire': layers(w['groups'], 'fire', 3), 'quiet': layers(w['groups'], 'quiet', 2),
                 'reload': [{'dur': g['dur'], 'clips': g['clips'][:1]} for g in sorted((g for g in w['groups'] if g['kind'] == 'reload'), key=lambda g: g['dur'])] if mine else []}
    for l in bank[key]['fire']+bank[key]['quiet']+bank[key]['reload']:
        for c in l['clips']:
            bank_data[f'{key}/{c}'] = base64.b64encode((ref/'_bank'/key/(c+'.ogg')).read_bytes()).decode()
sound_info = json.loads((ref/'sources.json').read_text(encoding='utf8')) if (ref/'sources.json').exists() else {}
data = {'bank': bank, 'bankData': bank_data, 'gunWeapon': DEFAULT_WEAPON, 'soundSets': sets, 'soundInfo': sound_info, 'glyphs': glyphs, 'images': images, 'guns': guns, 'mods': mods, 'species': species, 'spec': tables()}
scripts = ('model', 'data', 'feel', 'rig', 'rules', 'range', 'effects', 'sound', 'sim', 'motion', 'view', 'hud', 'swap', 'panels', 'page')
if __name__ == '__main__':
    code = ('const T={};(function(exports){\n'+read(args.three)+'\n})(T);\n'
            + 'const BAKED='+json.dumps(data, separators=(',', ':'))+';\n'
            + '\n'.join(f'// ---- {s}.js\n'+read(src/f'{s}.js') for s in scripts if (src/f'{s}.js').exists()))
    assert '</script' not in code.lower()
    html = read(src/'layout.html').replace('/*code*/', code)
    Path(args.out).write_text(html, encoding='utf8')
    for name, g in guns.items():
        print(f"{name:24}{g['boxes']:4} boxes, groups: "+', '.join(p[0]+('' if p[1] else ' (off in file)') for p in g['parts']))
    for name in sorted(WHEN_PRESENT-set(guns)):
        print(f'{name:24}model file not loaded in this build: grey stand-in')
    print(len(html.encode()), 'bytes')
