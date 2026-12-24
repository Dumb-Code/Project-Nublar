"""D895 chipped cracks and the matching cut coordinates from the approved opening viewer."""
from math import floor
from random import Random

from PIL import Image

NAMES = {'normal': ('gallimimus', 107), 'round': ('brachiosaurus', 223),
         'tall_3': ('triceratops', 317), 'tyrannosaurus': ('tyrannosaurus_rex', 431),
         'velociraptor': ('velociraptor', 557)}
SIDES = ('north', 'east', 'south', 'west')


def profile(name, boxes, rng):
    """Three intersecting stepped cuts. Around the waist the four walls
    share an unrolled coordinate in clockwise order. Rows start at the base.
    The two longitudinal fractures cross the ledges between smaller boxes.
    Cut coordinates are edges, ink belongs to the texel just beside each edge.
    """
    width = round(4 * (boxes[1]['to'][0]-8))
    base = boxes[1]['from'][1]
    # Guide the long fracture around the high-resolution QR crop.
    rows, xz, hit = {
      'tyrannosaurus': ([9, 9, 8, 8, 8, 7, 7, 7],
        [(0, 0, -.5), (1.5, -.5, 0), (3, 0, .5), (4.5, 1, 0), (5.5, 1.5, 0),
         (8.5, 1, 0), (9.0, .5, 0), (10.5, 0, 0), (11.5, 0, 0)], 8.75),
      'velociraptor': ([7, 7, 7, 8, 8, 8, 7, 7, 6, 6],
        [(0, 0, .5), (1.8, -.5, 0), (2.8, .5, -.5), (4.3, 1, 0), (5.3, 1.5, 0),
         (5.8, 1.575, 0), (8.275, .525, 0), (8.8, 0, 0)], 7.4875),
      'normal': ([4, 4, 3, 3, 3, 5, 5, 7, 7, 7],
        [(0, -.5, 0), (1.3, 0, .5), (2.8, .5, 0), (4.3, 0, -.5), (5.8, 0, 0),
         (6.7, .525, 0), (8.275, 0, 0)], 6.9625),
      'round': ([8, 8, 9, 9, 9, 9, 9, 9, 8, 8],
        [(0, .5, 0), (1.4, 1.5, -.5), (3.9, 1.5, .5), (4.9, 1, 0),
         (5.4, .525, 0), (6.1, 0, 0)], 4.65),
      'tall_3': ([7, 7, 6, 6, 6, 7, 7, 7],
        [(0, 0, 0), (1.2, -.5, .5), (2.7, 0, 0), (4.2, 1.5, 0), (5.7, 1.5, 0),
         (7.2, .5, 0), (8.7, 0, 0)], 6.95)
    }[name]
    level = rows[-1]
    low = min(rows)-2
    high = min(round((boxes[1]['to'][1]-base)*2)-1, max(rows)+2)
    while len(rows) < 4*width:
        remain = 4*width-len(rows)
        step = rng.choice([2, 3, 3, 4])
        if remain-step <= 1:
            step = remain
        if remain <= 4:
            level = rows[0]
        elif remain <= 8:
            level = (rows[0]+level)//2
        else:
            delta = rng.choice([-2, -1, 1, 1, 2])
            if not low <= level+delta <= high:
                delta = -delta
            level += delta
        rows.extend([level]*step)
    return dict(ring = [round(base+y*.5, 4) for y in rows], split = xz, hit = hit)


def make(name, boxes, stamp, shell, qr, tint):
    """Return both style B layers and the same profile used to draw them."""
    rng = Random(NAMES[name][1])
    plan = profile(name, boxes, rng)
    ring, split = plan['ring'], plan['split']

    def cut(y):
        return next(row[1:] for row in reversed(split) if row[0] <= y+.00001)

    def pixel(i, face, s, t):
        # s,t are local model coordinates looking at the face, before UV flips.
        a, b, c, d = boxes[i]['faces'][face]['uv']
        return floor(4*(a+(c-a)*s)), floor(4*(b+(d-b)*t))

    def size(i, face):
        a, b, c, d = boxes[i]['faces'][face]['uv']
        return round(4*abs(c-a)), round(4*abs(d-b))

    def cell(i, side, col, row):
        # Columns follow one perimeter, including jumps from wall to wall.
        w, h = size(i, 'north')
        face = SIDES[(side+col//w)%4]
        return pixel(i, face, 1-(col%w+.5)/w, 1-(row+.5)/h)

    # The stamp covers one full face. Keep ink and chips off the entire white
    # border too, even where a crack texel covers only part of a square.
    layer, = stamp
    face, = layer['faces']
    if layer['faces'][face]['uv'] != [0, 0, 16, 16]:
        raise ValueError("Expected full-face stamp UVs")
    i = max(range(len(boxes)), key=lambda j: boxes[j]['to'][0] - boxes[j]['from'][0])
    w, h = size(i, face)
    left, top, right, bottom = qr.getchannel('A').getbbox()
    protected = {
        pixel(i, face, (u+.5)/w, (v+.5)/h)
        for u in range(w) if u*qr.width < right*w and (u+1)*qr.width > left*w
        for v in range(h) if v*qr.height < bottom*h and (v+1)*qr.height > top*h
    }

    ink, first, rim, chips = {}, set(), set(), []

    def mark(p, dark=.36, early=False):
        if p in protected:
            return
        ink[p] = min(ink.get(p, 1), dark)
        if early:
            first.add(p)

    # Longitudinal cuts. Ink the adjacent texels, including horizontal
    # treads on the top and underside of each projecting box.
    spine = []
    for i, box in enumerate(boxes):
        y0, y1 = box['from'][1], box['to'][1]
        r = box['to'][0]-8
        w, h = size(i, 'north')
        bottom = max(y0, boxes[i-1]['to'][1]) if i >= 2 else y0
        top = boxes[1]['from'][1] if i == 0 else y1
        for j in range(h):
            lo = max(bottom, y0+j*(y1-y0)/h)
            hi = min(top, y0+(j+1)*(y1-y0)/h)
            if hi <= lo+.00001:
                continue
            y = (lo+hi)/2
            x, z = cut(y)
            for side, value in enumerate((x, z, -x, -z)):
                c = min(w-1, max(0, round((value+r)*w/(2*r))))
                span = len(ring)//4
                if side%2 and y > ring[side*span+int(value*2+span/2)]:
                    continue
                p = cell(i, side, c, j)
                shade = .41 if side == 0 else .52
                if y < 1.8:
                    shade += .18
                mark(p, shade)
                if side == 0:
                    spine.append((y, i, c, j, p))
                if rng.random() < .38:
                    rim.add(cell(i, side, c-1, j))
                if j and lo > bottom+.0001:
                    prev = cut(lo-.001)[side%2]*(1 if side < 2 else -1)
                    old = min(w-1, max(0, round((prev+r)*w/(2*r))))
                    for k in range(min(old, c)+1, max(old, c)):
                        mark(cell(i, side, k, j), shade)
        for face, y in [('up', y1), ('down', y0)]:
            if (face == 'down' and i > 1) or (face == 'up' and i == 0):
                continue
            inner = 0 if (i == 3 or i == 0) else boxes[i+(1 if face == 'up' else -1)]['to'][0]-8
            x, z = cut(y-.001 if face == 'up' else y)
            for axis, val in enumerate((x, z)):
                if axis and face == 'up':
                    continue
                for k in range(w):
                    if min(k, w-1-k)*2*r/w >= r-inner-.00001:
                        continue
                    a, b = (min(w-1, max(0, round((val+r)*w/(2*r))))+.5)/w, (k+.5)/w
                    if axis:
                        a, b = b, a
                    mark(pixel(i, face, a, b if face == 'up' else 1-b), .5)

    # A single girdling path with lit lips along selected upper edges.
    w, h = size(1, 'north')
    base = boxes[1]['from'][1]
    for k, y in enumerate(ring):
        row = round((y-base)*2)
        mark(cell(1, 0, k, row), .44+.22*abs(k/(4*w)-.5))
        prev = round((ring[k-1]-base)*2)
        for j in range(min(prev, row)+1, max(prev, row)):
            mark(cell(1, 0, k, j), .45)
        if rng.random() < .47 and row+1 < h:
            rim.add(cell(1, 0, k, row+1))
        if k in (w+1, w*2+3, w*3+1, 2, w+round(w*.7), w-2):
            chips.append(cell(1, 0, k, row-1))
        if k in (w+2, 3*w+3, w*2+1):
            direction = 1 if row+3 < h else -1
            for length in range(1, 4):
                mark(cell(1, 0, k+length//2, row+length*direction), .4+.11*length)

    # The snout strikes high on the front. Each short branch is a prefix
    # of the same final break, never repainted when the second stage starts.
    n = min(range(len(spine)), key=lambda k: abs(spine[k][0]-plan['hit']))
    _, i, c, j, impact = spine[n]
    for k in range(max(0, n-2), min(n+3, len(spine))):
        mark(spine[k][-1], .23+.17*abs(k-n), True)
    w, h = size(i, 'north')
    slope = -1 if j >= h-2 else 1
    for length in range(1, 6):
        row = max(0, min(h-1, j+slope*((length+1)//3)))
        mark(cell(i, 0, c+length, row), .28+.075*length, length <= 2)
        if length == 3 and 0 <= row-slope < h:
            mark(cell(i, 0, c+length+1, row-slope), .68)
    for length in range(1, 4):
        row = j-length
        if row >= 0:
            mark(cell(i, 0, c+1+length, row), .32+.13*length, length == 1)
    if j+1 >= h:
        # Carry the first fracture over the horizontal shoulder.
        mark(pixel(i, 'up', (c+.5)/w, .5/w), .42, True)
    mark(impact, .19, True)
    neighbors = (cell(i, 0, c-1, j), cell(i, 0, c+1, j-1),
                 cell(i, 0, c+2, j), cell(i, 0, c+1, min(h-1, j+1)))
    origin = next((p for p in neighbors if p not in protected | ink.keys()), impact)
    chips.extend([cell(i, 0, c+2, j), cell(i, 0, c+3, max(0, j-1))])

    # Style B loses neighbouring flecks without widening the main dark line.
    def colour(p, factor):
        rgb = shell.getpixel(p)
        assert rgb[3] == 255
        return tuple(min(255, max(5, round(rgb[k] * tint[k] / 255 * factor)))
                     for k in range(3)) + (255, )

    early = Image.new("RGBA", shell.size)
    for p in first:
        early.putpixel(p, colour(p, ink[p]))
    highlights = rim - protected - ink.keys()
    for p in highlights:
        if any(abs(p[0] - u) + abs(p[1] - v) == 1 for u, v in first):
            early.putpixel(p, colour(p, 1.12))
    if origin not in protected | first:
        early.putpixel(origin, colour(origin, .19))

    final = early.copy()
    for p, factor in ink.items():
        if not early.getpixel(p)[3]:
            final.putpixel(p, colour(p, factor))
    for p in highlights:
        if not early.getpixel(p)[3]:
            final.putpixel(p, colour(p, 1.13))
    for p in [origin] + chips:
        if p not in protected | ink.keys() and not early.getpixel(p)[3]:
            final.putpixel(p, colour(p, .18))

    for layer in (early, final):
        assert set(layer.getchannel("A").getdata()) == {0, 255}
        assert not any(layer.getpixel(p)[3] for p in protected)
    assert all(not a[3] or a == b for a, b in zip(early.getdata(), final.getdata()))
    return early, final, plan
