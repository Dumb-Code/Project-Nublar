"""The deck top: the artist's own flatbed top, the cargo bed of the FMTV truck, in the generator's steel colours.

The bed is 52 x 132 pixels. It is never scaled: the plain rows and columns between its details are repeated or left out.
"""
import base64, io, json
import numpy as np
from PIL import Image

# the generator texture's steel ramp, dark to light, one step for each of the bed's five colours
RAMP = np.array([(79, 106, 113), (98, 126, 127), (117, 145, 145), (138, 163, 162), (163, 180, 182)], np.uint8)
# the plain row in the middle of each of the three tone zones (row 0 = front)
ZONES = 18, 57, 108


def fmtv_bed(assets):
    model = json.loads((assets / 'vehicles/truck_fmtv_camoflauge_cargo/FMTV_Camouflage_Cargo_Truck.bbmodel').read_text(encoding='utf8'))
    bed = next(e for e in model['elements'] if e.get('from') == [-26, 29, -22])
    u0, v0, u1, v1 = bed['faces']['up']['uv']                          # both reversed in the source: turn it round
    sheet = Image.open(io.BytesIO(base64.b64decode(model['textures'][0]['source'].split(',')[1]))).convert('RGB')
    px = np.asarray(sheet.crop((u1, v1, u0, v0)))[::-1, ::-1]
    colours = sorted({tuple(c) for c in px.reshape(-1, 3).tolist()}, key=sum)
    return np.array([[colours.index(tuple(c)) for c in row] for row in px.tolist()])


def resize(px, at, change):
    """Repeats (or leaves out) `change` plain rows around row `at`."""
    if change >= 0:
        return np.concatenate([px[:at], np.repeat(px[at:at + 1], change, 0), px[at:]])
    a = at + change // 2
    cut = px[a:a - change]
    assert (cut == cut[0]).all(), 'would cut a detail'
    return np.concatenate([px[:a], px[a - change:]])


def deck(assets, w, h):
    bed = fmtv_bed(assets)
    px = resize(bed.T, 36, w - bed.shape[1]).T                        # column 36 has no detail
    extra = h - bed.shape[0]
    total = sum((25, 51, 45))
    parts = [round(extra * n / total) for n in (25, 51)]
    parts.append(extra - sum(parts))
    for at, n in reversed(list(zip(ZONES, parts))):
        px = resize(px, at, n)
    return RAMP[px]
