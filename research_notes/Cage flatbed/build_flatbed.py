"""Builds the three cage flatbeds (F4.4) from the trailer parts of mobile_generator_01.

Every cube is an artist cube, moved or made longer. The texture is the generator texture with the three deck tops
(deck_art.py, from the FMTV truck bed) below it. A face that is longer than its texture area is only allowed where that area has one colour
along the long side, so no pixel is stretched.
The towbar, the coupler and the tow cable keep their source coordinates; the trailer grows to the rear and sideways.
"""
import base64, copy, io, json, uuid
from pathlib import Path
from PIL import Image
from deck_art import deck

HERE = Path(__file__).parent
SRC = HERE.parents[2] / 'ProjectNublar-Assets/assets/machines/mobile_generator'
TEX = 'cage_flatbed.png'
SIZE = 256, 512
IMG = Image.new('RGBA', SIZE)
IMG.paste(Image.open(SRC / 'textures/mobile_generator_01.png').convert('RGBA'))

# name: half width, deck length, first axle z, number of axles (units, 16 = 1 block)
MODELS = {
    'cage_flatbed_short': (28, 82, 29.3, 1),
    'cage_flatbed_medium': (37, 144, 59.3, 2),
    'cage_flatbed_long': (41, 277, 139.3, 3),
}
DECK_AT = {28: (0, 80), 37: (60, 80), 41: (138, 80)}   # half width: where its deck top sits in the texture
AXLE_GAP = 20
FRONT = -26          # deck front, as in the source
SRC_REAR = 26        # cabinet rear in the source
SRC_AXLE = 9.3
DROP = ('body', 'door_', 'power_port')

# one-colour-along-the-length areas of the artist's texture
DARK = [2, 4, 26, 48]            # cabinet belly
TOP = [74, 0, 92, 48]            # chassis top
BOTTOM = [56, 0, 74, 48]         # chassis underside
TRIM = [150, 22, 198, 24]        # lower edge of the cabinet
SKIRT = [30, 68, 56, 72]
RAIL = [103, 68, 131, 72]
BUMPER_FILL = [3, 68, 7, 72]
NS = 'north', 'south'


def uniform(uv, axis):
    u0, u1 = sorted((int(uv[0]), int(uv[2])))
    v0, v1 = sorted((int(uv[1]), int(uv[3])))
    if axis == 'u':
        return all(len({IMG.getpixel((u, v)) for u in range(u0, u1)}) == 1 for v in range(v0, v1))
    return all(len({IMG.getpixel((u, v)) for v in range(v0, v1)}) == 1 for u in range(u0, u1))


def face_size(e, f):
    sx, sy, sz = (e['to'][i] - e['from'][i] for i in range(3))
    return {'n': (sx, sy), 's': (sx, sy), 'e': (sz, sy), 'w': (sz, sy), 'u': (sx, sz), 'd': (sx, sz)}[f[0]]


def check(e):
    for f, d in e['faces'].items():
        if d.get('texture') is None:
            continue
        for size, axis, span in zip(face_size(e, f), 'uv', (abs(d['uv'][2] - d['uv'][0]), abs(d['uv'][3] - d['uv'][1]))):
            assert abs(size - span) < .05 * span or uniform(d['uv'], axis), f'{e["name"]} {f} {axis}: {span} px on {size}'


def build(name, W, length, axle0, n_axles):
    src = json.loads((SRC / 'models/mobile_generator_01.bbmodel').read_text(encoding='utf8'))
    els = {e['uuid']: e for e in src['elements']}
    by_name = {e['name']: e for e in src['elements']}
    groups = {g['uuid']: g for g in src['groups']}
    dx, dz = W - 14, FRONT + length - SRC_REAR
    rear = FRONT + length
    axles = [axle0 + AXLE_GAP * i for i in range(n_axles)]
    out_el, out_gr = [], []

    def uid(key):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, f'nublar/{name}/{key}'))

    def add(e):
        assert e['name'] not in {x['name'] for x in out_el}, e['name']
        e['uuid'] = uid('e/' + e['name'])
        out_el.append(e)
        return e['uuid']

    def moved(e, x=0., z=0., suffix=''):
        e = copy.deepcopy(e)
        e['name'] += suffix
        for k in ('from', 'to', 'origin', 'position'):
            if k in e:
                e[k] = [e[k][0] + x, e[k][1], e[k][2] + z]
        return add(e)

    def cube(source, new, a, b, **uv):
        """A copy of an artist cube with a new size. uv: n e s w u d; a face that is not named is empty."""
        e = copy.deepcopy(by_name[source])
        e.update(name=new, origin=[(a[i] + b[i]) / 2 for i in range(3)], rotation=[0, 0, 0], **{'from': a, 'to': b})
        for f, d in e['faces'].items():
            d.pop('rotation', None)
            d.update(uv=uv.get(f[0], [0, 0, 0, 0]), texture=0 if f[0] in uv else None)
        check(e)
        return add(e)

    def side(e):
        return -1 if e['from'][0] + e['to'][0] < 0 else 1

    def rail_run(z0, z1, first, last):
        """Cuts a side rail into pieces so the artist's bolts repeat every 10 units. Yields z0, z1, u0, u1."""
        n = round(z1 - z0)
        cuts, p = [], 0
        end = n - 2 if last else n
        while p < end:
            if p == 0:
                u0 = 0 if first else 4
                step = min(end, 23 - u0) if first else min(end, 9)
            else:
                u0, step = 3, min(end - p, 20)
            cuts.append((p, p + step, u0))
            p += step
        if last:
            cuts.append((end, n, 26))
        k = (z1 - z0) / n
        for a, b, u0 in cuts:
            yield z0 + a * k, z0 + b * k, u0, u0 + b - a

    chassis = []
    # deck: the lowest two units of the cabinet, as wide and long as the cage
    chassis.append(cube('enclosure', 'deck', [-W, 11.94, FRONT], [W, 14, rear],
                        n=TRIM, s=TRIM, e=TRIM, w=TRIM, d=DARK,
                        u=[DECK_AT[W][0], DECK_AT[W][1], DECK_AT[W][0] + 2 * W, DECK_AT[W][1] + length]))
    chassis.append(cube('main_crossmember', 'main_crossmember', [-W + 5.1, 4.12, -23.9], [W - 5.1, 11.8, rear - 2],
                        n=[0, 60, 18, 68], s=[0, 60, 18, 68], e=[0, 52, 48, 60], w=[0, 52, 48, 60], u=TOP, d=BOTTOM))

    # side rails, in runs between the wheel wells
    wells = [(z - 7.42, z + 7.69) for z in axles]
    runs = list(zip([FRONT] + [b for _, b in wells], [a for a, _ in wells] + [rear - 1]))
    for i, (z0, z1) in enumerate(runs):
        first, last = i == 0, i == len(runs) - 1
        pieces = list(rail_run(z0, z1, first, last))
        for j, (a, b, u0, u1) in enumerate(pieces):
            label = 'rail_' + ('forward' if first else 'aft' if last else f'mid_{i}') + (f'_{j}' if j else '')
            strip = [166 + u0, 68, 166 + u1, 72]
            faces = dict(e=strip, w=strip, u=[120, 0, 148, 28], d=[92, 0, 120, 28])
            # the e face runs rear to front: mirror it so both sides carry the same bolts
            faces['e'] = [strip[2], 68, strip[0], 72]
            if j == len(pieces) - 1 and not last:
                faces['s'] = RAIL
            if j == 0 and not first:
                faces['n'] = RAIL
            if j == 0 and first:
                h = 14
                for part, x0, x1, n, drop in (('_left', -W, -W + h, [89, 68, 103, 72], 'e'),
                                              ('', -W + h, W - h, RAIL, 'ew'),
                                              ('_right', W - h, W, [75, 68, 89, 72], 'w')):
                    f = {k: v for k, v in faces.items() if k not in drop}
                    chassis.append(cube('rail_forward', label + part, [x0, 4, a], [x1, 8, b], n=n, **f))
            else:
                chassis.append(cube('rail_forward' if not last else 'rail_aft', label, [-W, 4, a], [W, 8, b], **faces))

    # skirts above the rails
    chassis.append(cube('skirt_forward', 'skirt_forward', [-W + 2, 8, -24], [W - 2, 12, axles[0] - 7.65],
                        e=SKIRT, w=SKIRT, s=[220, 68, 244, 72]))
    chassis.append(cube('skirt_front_plate', 'skirt_front_plate', [-W + 1, 8, -25], [W - 1, 12, -24],
                        n=SKIRT, e=[74, 69, 75, 73], w=[74, 69, 75, 73]))
    for s in ('west', 'east'):
        chassis.append(moved(by_name['skirt_return_' + s], dx * (-1 if s == 'west' else 1)))
    for i in range(1, n_axles):
        chassis.append(cube('skirt_aft', f'skirt_mid_{i}', [-W + 1, 8, axles[i - 1] + 7.76], [W - 1, 12, axles[i] - 7.65],
                            n=SKIRT, e=SKIRT, w=SKIRT, s=SKIRT))
    z = axles[-1] + 7.76
    if rear - 9 - z > .1:
        chassis.append(cube('skirt_aft', 'skirt_aft_extension', [-W + 1, 8, z], [W - 1, 12, rear - 9],
                            n=SKIRT, e=SKIRT, w=SKIRT))
        z = rear - 9
    w = W - 1
    for part, x0, x1, s in (('_left', -w, -w + 8, [194, 68, 202, 72]), ('_fill_left', -w + 8, -5, SKIRT),
                            ('', -5, 5, [202, 68, 212, 72]), ('_fill_right', 5, w - 8, SKIRT),
                            ('_right', w - 8, w, [212, 68, 220, 72])):
        f = {'_left': dict(w=[244, 67, 252, 71]), '_right': dict(e=[242, 40, 250, 44])}.get(part, {})
        chassis.append(cube('skirt_aft', 'skirt_aft' + part, [x0, 8, z], [x1, 12, rear - 1], s=s, **f))
    w = W + 1
    for part, x0, x1, u0 in (('_left', -w, -w + 9, 0), ('_fill_left', -w + 9, -6, None), ('', -6, 6, 9),
                             ('_fill_right', 6, w - 9, None), ('_right', w - 9, w, 21)):
        f = {'_left': dict(w=[252, 71, 255, 75]), '_right': dict(e=[252, 71, 255, 75])}.get(part, {})
        s = BUMPER_FILL if u0 is None else [u0, 68, u0 + x1 - x0, 72]
        chassis.append(cube('rear_bumper', 'rear_bumper' + part, [x0, 4, rear - 1], [x1, 8, rear + 2],
                            s=s, u=[75, 72, 105, 75], d=[24, 72, 54, 75], **f))
    for s in ('left', 'right'):
        chassis.append(moved(by_name['bumper_return_' + s], dx * (-1 if s == 'left' else 1), dz))

    # drawbar mounts stay; mudguards and the plates behind the wheels follow each wheel
    for e in src['elements']:
        if e['name'].startswith('drawbar_mount'):
            chassis.append(moved(e))
    for i, z in enumerate(axles):
        suffix = f'_{i + 1}' if i else ''
        for e in src['elements']:
            if 'mudguard' in e['name']:
                chassis.append(moved(e, dx * side(e), z - SRC_AXLE, suffix))
            elif e['name'].startswith('skirt_behind_guard'):
                inner = side(e) if i and e['name'].endswith('front') else 0   # after axle 1 the skirt is 1 wider
                chassis.append(moved(e, dx * side(e) + inner, z - SRC_AXLE, suffix))

    def group(g, x=0., z=0., suffix='', children=()):
        g = {**groups[g['uuid']]}
        g['name'] += suffix
        g['origin'] = [g['origin'][0] + x, g['origin'][1], g['origin'][2] + z]
        g['uuid'] = uid('g/' + g['name'])
        g.pop('children', None)
        out_gr.append(g)
        return {'uuid': g['uuid'], 'isOpen': False, 'children': list(children)}

    def copy_node(n, x=0., z=0., suffix=''):
        if isinstance(n, str):
            return moved(els[n], x, z, suffix)
        return group(n, x, z, suffix, [copy_node(c, x, z, suffix) for c in n['children']])

    def node(target, nodes):
        for n in nodes:
            if not isinstance(n, str):
                if groups[n['uuid']]['name'] == target:
                    return n
                if (r := node(target, n['children'])):
                    return r

    src_nodes = src['outliner']
    for i, z in enumerate(axles):
        suffix, shift = (f'_{i + 1}' if i else ''), z - SRC_AXLE
        ax = node('axle', src_nodes)
        kids = [cube('axle_tube', 'axle_tube' + suffix, [-11 - dx, 5, z - 1], [11 + dx, 7, z + 1],
                     n=[188, 74, 210, 76], s=[188, 74, 210, 76], u=[210, 72, 232, 74], d=[188, 72, 210, 74])]
        kids += [moved(els[c], 0, shift, suffix) for c in ax['children']
                 if isinstance(c, str) and els[c].get('type') == 'locator']
        kids += [copy_node(node('wheel_' + s, src_nodes), dx * (-1 if s == 'left' else 1), shift, suffix)
                 for s in ('left', 'right')]
        chassis.append(group(ax, 0, shift, suffix, kids))
    chassis.append(copy_node(node('towbar', src_nodes)))
    for s, k in (('left', -1), ('right', 1)):
        chassis.append(copy_node(node('light_marker_' + s, src_nodes), k * dx, dz))
        chassis.append(copy_node(node('light_head_' + s, src_nodes), k * dx))
        # one tail lens per side, on the rear bumper at the height of the head lights
        t = node(f'light_tail_{s}_bottom', src_nodes)
        lens = copy.deepcopy(els[t['children'][0]])
        move = [k * (W - 2) - k * 11.5, -10, dz + 1]
        for key in ('from', 'to', 'origin'):
            lens[key] = [lens[key][a] + move[a] for a in range(3)]
        g = group(t, 0, 0, '', [add(lens)])
        out_gr[-1]['origin'] = [out_gr[-1]['origin'][a] + move[a] for a in range(3)]
        chassis.append(g)
    chassis.append(copy_node(node('tow_cable', src_nodes)))

    top = node('chassis', src_nodes)
    root = src_nodes[0]
    outliner = [group(root, children=[group(top, children=chassis)])]
    outliner[0]['isOpen'] = outliner[0]['children'][0]['isOpen'] = True

    tex = copy.deepcopy(src['textures'][0])
    buf = io.BytesIO()
    IMG.save(buf, 'PNG')
    tex.update(name=TEX, width=SIZE[0], height=SIZE[1], uv_width=SIZE[0], uv_height=SIZE[1], uuid=uid('texture'),
               source='data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode())
    for k in ('path', 'relative_path'):                               # Blockbench shows a remembered old copy for a path
        tex.pop(k, None)
    out = {k: v for k, v in src.items() if k not in ('animations', 'animation_controllers', 'elements', 'groups',
                                                     'outliner', 'textures', 'animation_variable_placeholders')}
    out.update(name=name, elements=out_el, groups=out_gr, outliner=outliner, textures=[tex],
               resolution={'width': SIZE[0], 'height': SIZE[1]})
    out['visible_box'] = [2 * round(length / 16 + 3), 4, 1.25]
    for k in ('model_identifier', 'geometry_name'):
        if k in out:
            out[k] = name
    for e in out_el:
        if e.get('type', 'cube') == 'cube':
            e['from'], e['to'] = [round(v, 6) for v in e['from']], [round(v, 6) for v in e['to']]
    (HERE / f'{name}.bbmodel').write_text(json.dumps(out), encoding='utf8')
    print(name, len(out_el), 'elements;', f'deck {2 * W / 16:.2f} x {length / 16:.2f}, over the guards {(2 * W + 4) / 16:.2f},',
          f'over all {(rear + 2 + 46.66) / 16:.2f} long, axles at {axles}')


for half, deck_length, *_ in MODELS.values():
    IMG.paste(Image.fromarray(deck(SRC.parents[1], 2 * half, deck_length)), DECK_AT[half])
IMG.save(HERE / TEX)
for model, spec in MODELS.items():
    build(model, *spec)
