"""D812. Run python -B tools/concept-render/eyeshine_mockup.py [--strength | --patterned] from the repo root."""
import argparse
import base64
import io
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from clip_draft import ADULT, ASSETS
from dust_trail import local_matrix
from vfx_mockups import Camera, MALE_LAYERS, Perspective
from wound_decals import Face, cube_faces, raster_face


OUT = Path(__file__).resolve().parents[2] / "build/concept-render/eyeshine"
SPECIES = "tyrannosaurus_rex"
MODELS = {"male": SPECIES + "_male", "female": SPECIES}
STRENGTHS = (35, 50, 70, 100)
PUPIL_LEVELS = (35, 50, 70)
W, H = 480, 320
YAW, PITCH = 43, 5  # degrees from side toward front, and above horizontal
# Approximate lightmap multipliers from sequencer_glow.py and f14b_look_candidates.py.
NIGHT, DAY = (.28, .28, .50), (.89, .89, .89)
LOOKS = {
    "off": ("No glow  /  Base pass", None),
    "A": ("A  /  Own colour", None),
    "B": ("B  /  Red-orange", (255, 90, 30)),
    "C": ("C  /  Green-yellow", (200, 240, 60)),
}
VIEWS = {"night_close": "Night close-up", "night_16": "Night at 16 blocks", "day_close": "Day close-up"}


def textures(sex):
    """Adapt vfx_mockups.layered_skin for both default, awake T. rex skins."""
    folder = ASSETS / "textures/entity" / SPECIES / sex

    def read(name):
        with Image.open(folder / f"{name}.png") as image:
            return image.convert("RGBA")

    base = read("base")
    base.putalpha(base.getchannel("A").point(lambda a: 255 if a >= 26 else 0))
    tinted, fixed = MALE_LAYERS[SPECIES]
    for name in tinted.split() + fixed.split():
        if sex == "female" and name in ("feet", "yellow"):
            continue
        layer = read(name)
        layer.putalpha(layer.getchannel("A").point(lambda a: a if a >= 26 else 0))
        base.alpha_composite(layer)
        if name in tinted.split():
            base.alpha_composite(layer)  # default gene tint is white
    return np.array(base), np.array(read("eyes"))


def model(sex):
    """Bind each gender's own geometry. Check all eye texels before making any pictures."""
    path = ASSETS / "geckolib/models/entity" / f"{MODELS[sex]}.geo.json"
    geo = json.loads(path.read_text(encoding="utf-8"))["minecraft:geometry"][0]
    skin, eyes = textures(sex)
    scale = skin.shape[1] / geo["description"]["texture_width"]
    if eyes.shape != skin.shape or scale * geo["description"]["texture_height"] != len(skin):
        raise ValueError(f"{sex}: inconsistent texture dimensions")
    y, x = np.nonzero(eyes[..., 3])
    if not len(x) or not np.all(eyes[y, x, 3] == 255):
        raise ValueError(f"{sex}: expected a nonempty binary eye layer")
    hits = np.zeros(len(x), int)
    matrices, faces, eye_faces, head = {}, [], [], []
    for bone in geo["bones"]:
        name = bone["name"]
        pivot = np.array(bone["pivot"]) * [-1, 1, 1]
        local = local_matrix(pivot, bone.get("rotation", [0, 0, 0]), None, None, None)
        mat = matrices[name] = matrices.get(bone.get("parent"), np.eye(4)) @ local
        rot, shift = mat[:3, :3] * (ADULT[SPECIES] / 16), mat[:3, 3] * (ADULT[SPECIES] / 16)
        for cube in bone.get("cubes", []):
            quads, corners = cube_faces(cube)
            if name.startswith(("head", "snout", "jaw", "teeth", "crest", "newcube")):
                head.extend(np.array(corners) @ rot.T + shift)
            for corner, right, down, uv in quads:
                if np.linalg.norm(np.cross(right, down)) < 1e-8:
                    continue
                face = Face(name, rot @ corner + shift, rot @ right, rot @ down, uv)
                faces.append(face)
                u, v, w, h = np.array(uv) * scale
                inside = ((x >= min(u, u+w)) & (x < max(u, u+w)) &
                          (y >= min(v, v+h)) & (y < max(v, v+h)))
                if inside.any():
                    if bone.get("parent") != "head":
                        raise ValueError(f"{sex}: eye pixels on {name} outside head")
                    hits += inside
                    eye_faces.append(face)
                    print(f"{sex} {path.name} head/{name}: {inside.sum()} eye texels")
    if not np.all(hits == 1) or {f.name for f in eye_faces} != {"newcube", "newcube0"}:
        raise ValueError(f"{sex}: missing or ambiguous eye UVs")
    return faces, eye_faces, np.array(head), skin, eyes, scale


def camera(head, distant):
    if distant:
        # Use just the centre crop of a 1920 x 1080 projection. Preserve pixel centres.
        cam = Perspective((0, 2, 0), YAW, 0, 16, 70, 1920, 1080)
        cam.origin -= [(1920-W)//2, (1080-H)//2]
    else:
        cam = Camera(YAW, PITCH, head)
        xy = head @ cam.axes.T
        cam.scale = .84 * min(np.array([W, H]) / np.ptp(xy, axis=0))
        cam.origin = np.array([W/2, H/2+11]) - cam.scale * (xy.max(0) + xy.min(0)) / 2
    return cam


def variants(key, strengths, patterned):
    """Pairs of opacity and optional pupil brightness, both in percent."""
    if key == "off":
        yield 0, None
    elif patterned and key in "BC":
        for level in PUPIL_LEVELS:
            yield 100, level
        yield 50, None
    else:
        for percent in strengths or (100,):
            yield percent, None


def render(sex, data, distant, strengths=None, *, patterned=False):
    faces, eye_faces, head, skin, eyes, scale = data
    cam = camera(head, distant)
    depth = np.full((H, W), -np.inf)
    shaded = np.zeros((H, W, 3), float)
    for face in faces:
        raster_face(shaded, depth, cam, face, skin, scale, layered=True)
    body = np.isfinite(depth)
    if distant and (body[[0, -1]].any() or body[:, [0, -1]].any()):
        raise ValueError(f"{sex}: whole animal does not fit the crop")

    # For binary alpha, the unlit pass can be sampled once and reused for every look.
    # A sentinel distinguishes opaque black pupils from uncovered samples.
    emission = np.full_like(shaded, -1.)
    for face in eye_faces:
        raster_face(emission, depth, cam, face, eyes, scale, layered=True, unlit=True,
                    write_depth=False)
    mask = emission[..., 0] >= 0
    if not mask.any() or not body[mask].all():
        raise ValueError(f"{sex}: no visible eye on the head or eye outside skin")
    original = np.rint(emission[mask]).astype(np.uint8)
    white = np.all(original == 255, axis=1)
    pupil = np.all(original == 0, axis=1)
    if not distant and not (white.any() and pupil.any()):
        raise ValueError(f"{sex}: highlight or pupil missing in close-up")
    if patterned:
        print(f"Eye samples: {(~(white | pupil)).sum()} iris, {pupil.sum()} pupil, {white.sum()} white")
    print(sex, "16 blocks" if distant else "close", mask.sum(), "eye pixels,", white.sum(), "white")
    for view in (["night_16"] if distant else ["night_close", "day_close"]):
        day = view == "day_close"
        base = np.rint(shaded * (DAY if day else NIGHT)).clip(0, 255).astype(np.uint8)
        base[~body] = (191, 207, 213) if day else (27, 36, 52)
        for key, (look, colour) in LOOKS.items():
            if key == "off" and view != "night_close":
                continue
            glow = original if colour is None else np.where(white[:, None], 255, colour)
            for percent, level in variants(key, strengths, patterned):
                frame = base.copy()
                if level is not None:
                    # The pass is opaque. Only the black texels get the lower RGB value.
                    pattern = glow.copy()
                    pattern[pupil] = (np.array(colour) * level + 50) // 100
                    frame[mask] = pattern
                elif percent:
                    # Blend over the lit framebuffer, including the pupil and white glint.
                    # Widen before multiplying and round once to the nearest RGB byte.
                    lit = base[mask].astype(np.int32)
                    frame[mask] = np.rint((percent * glow.astype(np.int32) +
                                           (100 - percent) * lit) / 100)
                label = percent if strengths or patterned else None
                variant = f"p{level}" if level is not None else label
                yield view, key, variant, caption(frame, sex, view, look, colour, int(mask.sum()),
                                                 label, patterned=patterned, level=level)


def caption(frame, sex, view, look, colour, count, percent=None, *, patterned=False, level=None):
    """Keep all labels outside the rendered pixels, including in standalone PNGs."""
    image = Image.new("RGB", (W, H+72), "#162029")
    image.paste(Image.fromarray(frame))
    draw = ImageDraw.Draw(image)
    title = f"T. rex  /  {sex}     {look}"
    if colour:
        title += f"   RGB {colour}  (guess)"
    detail = VIEWS[view]
    if patterned:
        setting = f"Pupil {level}%" if level is not None else f"{percent}% opacity"
        detail = f"{setting}  /  {detail}"
    elif percent is not None:
        detail = f"{percent}% strength  /  {detail}"
        if percent == 0:
            title += "  /  Own colour"
    if view == "night_16":
        detail += f"  /  1:1 crop  /  {count} eye pixels"
    light = "Daylight" if view == "day_close" else "Night sky, block light 0"
    lines = (title, detail, f"{light}  /  Approximation of the game's lightmap")
    for i, line in enumerate(lines):
        font = ImageFont.load_default(size=15 if i == 0 else 14)
        if draw.textlength(line, font=font) > W-24:
            raise ValueError(f"Caption too wide: {line}")
        draw.text((12, H+7+i*20), line, font=font, fill="#f3f6f9" if i == 0 else "#bccbd8")
    return image


PAGE = """<!doctype html>
<html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>T. rex eyeshine | D812</title>
<style>
*{box-sizing:border-box}html{background:#0b1016;color:#eef3f7;font:16px/1.5 system-ui}
body{margin:0 auto;padding:24px 16px 40px;max-width:1496px}
nav,header{display:flex;align-items:baseline;flex-wrap:wrap;gap:22px}
nav{justify-content:space-between;border-bottom:1px solid #35404d;padding-bottom:12px}
nav strong,h3{font-size:14px;letter-spacing:.09em;text-transform:uppercase}
nav strong,a{color:#edc375}a{text-underline-offset:4px}
h1,h2,h3,p{margin:0}h1{font-size:clamp(30px,4vw,50px);letter-spacing:-.035em;margin-top:12px}
h2{font-size:27px}h3{margin:20px 0 8px;color:#cad6e1}
p{color:#bac7d3;max-width:84ch}header{margin-top:34px;border-top:1px solid #35404d;padding-top:12px}
header a{margin-left:auto}img{display:block;width:100%;height:auto;image-rendering:pixelated}
.row{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}
.native{grid-template-columns:repeat(3,480px);overflow-x:auto}
.notes{grid-column:span 2;align-self:center;padding:18px 5%}
.notes p{margin:10px 0}b{color:#f3f6f9}footer{border-top:1px solid #35404d;margin-top:32px;padding-top:16px}
@media(max-width:980px){.row{grid-template-columns:minmax(0,480px)}.native{grid-template-columns:480px}
.notes{grid-column:auto;padding:0}body{max-width:512px}}
</style>
<nav id="top"><strong>Project Nublar &nbsp; / &nbsp; D812</strong>
<span><a href="#male">Male</a> &nbsp; &nbsp; <a href="#female">Female</a></span></nav>
<h1>T. rex eyeshine</h1>
<p>Compare the same adult in three looks. A keeps the original eye colours.
B and C replace every opaque eye pixel, including the pupil, except pure white.
Only the eyes are full-bright. The pass stays on in daylight.</p>
<main>
"""


def section(sex, pictures):
    def picture(view, key):
        raw = pictures[sex, view, key, None]
        data = base64.b64encode(raw).decode("ascii")
        alt = f"T. rex {sex}, {LOOKS[key][0]}, {VIEWS[view]}"
        return f'<img alt="{alt}" src="data:image/png;base64,{data}">'

    def row(view):
        cls = "row native" if view == "night_16" else "row"
        cards = "".join(picture(view, key) for key in "ABC")
        return f'<h3>{VIEWS[view]}</h3><div class="{cls}">{cards}</div>'

    return f"""
<section id="{sex}"><header><h2>{sex.capitalize()}</h2><a href="#top">Back to top</a></header>
{row("night_close")}
<h3>Night reference</h3>
<div class="row">{picture("night_close", "off")}
<div class="notes">
<p><b>No glow.</b> The original eyes receive the same shading and night light as the skin.
The camera and pose match the three close-ups above.</p>
<p><b>Distance below.</b> Each image shows a 480 × 320 centre crop of a 1920 × 1080
frame at 70° vertical field of view. Use 100% browser zoom and display scaling
for one screen pixel per image pixel. Scroll sideways if needed.</p>
<p>The count includes every visible eye pixel, including the highlight and pupil.</p>
</div></div>
{row("night_16")}
{row("day_close")}
</section>"""


FOOTER = """
</main><footer><h3>Render settings</h3>
<p>Adult bind poses, default skin colours and a white eye pass multiplier.
The two-light shading and lightmap are approximations. Night uses RGB multipliers
(0.28, 0.28, 0.50) with block light 0. Day uses 0.89 on all channels.
Flat backgrounds stand in for the environment. No bloom, halo or light spill.</p>
<p>Both cameras face 43° from the side toward the snout. Close-ups use an
orthographic camera 5° above horizontal. The level distance camera sits 16 blocks
from the model axis, 2 blocks up. Pixel counts depend on pose and viewing angle.</p>
</footer></html>"""


def comparison_page(pictures, patterned):
    def picture(view, key, variant):
        data = base64.b64encode(pictures["male", view, key, variant]).decode("ascii")
        look, colour = LOOKS[key]
        if colour:
            look += f" RGB {colour} (guess)"
        if isinstance(variant, str):
            setting = f"Pupil {variant[1:]}%, 100% opacity"
        else:
            setting = f"{variant}% opacity" if patterned else f"{variant}% strength"
        alt = f"T. rex male, {look}, {setting}, {VIEWS[view]}"
        return f'<img alt="{alt}" src="data:image/png;base64,{data}">'

    def grid(view):
        headings = [f"{p}%{' · Reference' if p == 100 else ''}" for p in STRENGTHS]
        if patterned:
            headings = [f"P {p}%" for p in PUPIL_LEVELS] + ["A · 100% opacity", "B / C · 50% opacity"]
        columns = "".join(f'<th scope="col">{heading}</th>' for heading in headings)
        rows = []
        for key in ("BC" if patterned else "ABC"):
            if patterned:
                samples = [(key, f"p{p}") for p in PUPIL_LEVELS] + [("A", 100), (key, 50)]
            else:
                samples = [(key, p) for p in STRENGTHS]
            cells = "".join(f"<td>{picture(view, look, variant)}</td>" for look, variant in samples)
            rows.append(f'<tr aria-label="{LOOKS[key][0]}">{cells}</tr>')
        note = ""
        if view == "night_16":
            count = "five" if patterned else "four"
            note = f"""<p>Each 480 × 320 crop comes from a 1920 × 1080 frame at 70° vertical field of view.
Use 100% browser zoom and display scaling for one screen pixel per image pixel.
Scroll sideways to see all {count} columns.</p>
<input type="checkbox" id="fit"><label for="fit"> Fit all {count} columns to the window</label>"""
        if view == "night_close":
            note = "<p>Compare each row with the 0% reference below the grid.</p>"
        return f"""
<section id="{view}"><header><h2>{VIEWS[view]}</h2><a href="#top">Back to top</a></header>
{note}
<div class="scroll"><table aria-label="{VIEWS[view]}">
<thead><tr>{columns}</tr></thead><tbody>{"".join(rows)}</tbody></table></div></section>"""

    if patterned:
        title = "T. rex patterned eyeshine"
        intro = """<p>Adult male · P sets pupil brightness. The iris stays at full colour and the
highlight stays white. Compare the three pupil levels with A at full brightness and
the same row’s colour at 50% opacity.</p>
<p>In game, the glow mask texture holds the pattern and the vanilla eyes render type draws it at full opacity.</p>"""
    else:
        title = "T. rex eyeshine strength"
        intro = """<p>Adult male · Read across each row from 35% to the original 100% glow.
At 50%, the lit eye and the full-bright layer contribute equally.
A keeps the original eye colours. B and C tint the entire eye except the white highlight.</p>"""
    native_width = (5 if patterned else 4) * (W + 8)
    return f"""<!doctype html>
<html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title} | D812</title>
<style>""" + """
*{box-sizing:border-box}html{background:#0b1016;color:#eef3f7;font:16px/1.5 system-ui}
body{max-width:1984px;margin:auto;padding:24px 16px 40px}
nav,header{display:flex;align-items:baseline;gap:20px;flex-wrap:wrap}
nav{border-bottom:1px solid #35404d;padding-bottom:12px}
strong,a,label{color:#edc375}nav strong{margin-right:auto}a{text-underline-offset:4px}
h1{font-size:clamp(30px,4vw,48px);margin:18px 0 4px;letter-spacing:-.035em}
h2,h3{margin:0}p{color:#bac7d3;max-width:88ch;margin:6px 0 12px}
header,footer{border-top:1px solid #35404d;padding-top:16px;margin-top:32px}
header a{margin-left:auto}.scroll{overflow-x:auto;margin:10px -4px 0}
table{width:100%;table-layout:fixed;min-width:1184px;border-collapse:collapse}
th{padding:9px 4px;color:#edc375;font-size:18px}td{padding:4px}
img{display:block;width:100%;image-rendering:pixelated}
#fit:not(:checked)~.scroll table{width:""" + str(native_width) + """px}
#fit:checked~.scroll table{min-width:0}
label,input{cursor:pointer}input{accent-color:#edc375}
aside{margin-top:18px;display:flex;align-items:center;gap:22px;flex-wrap:wrap}
aside img{max-width:480px}aside p{max-width:55ch}
</style>
<nav id="top"><strong>PROJECT NUBLAR &nbsp; / &nbsp; D812</strong>
<a href="#night_close">Night close-up</a><a href="#night_16">16 blocks</a>
<a href="#day_close">Day close-up</a></nav>
""" + f"""<h1>{title}</h1>
{intro}
<main>""" + grid("night_close") + f"""
<aside>{picture("night_close", "off", 0)}
<div><h2>Night reference · 0%</h2><p>The skin and eye receive the same night lighting.
Compare the pupil and iris here with the same features in each row above.</p></div></aside>
""" + grid("night_16") + grid("day_close") + FOOTER


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--strength", action="store_true", help="write only the male strength comparison")
    modes.add_argument("--patterned", action="store_true", help="write only the male pupil comparison")
    args = parser.parse_args()
    compare = args.strength or args.patterned
    out = OUT / ("patterned" if args.patterned else "strength") if compare else OUT
    models = {sex: model(sex) for sex in (("male",) if compare else MODELS)}
    pictures = {}
    for sex, data in models.items():
        for distant in (False, True):
            frames = render(sex, data, distant, STRENGTHS if args.strength else None,
                            patterned=args.patterned)
            for view, key, variant, image in frames:
                stream = io.BytesIO()
                image.save(stream, format="PNG")
                pictures[sex, view, key, variant] = stream.getvalue()
    if compare:
        page = comparison_page(pictures, args.patterned)
        path = out / f"eyeshine_{out.name}.html"
    else:
        page = PAGE + "".join(section(sex, pictures) for sex in MODELS) + FOOTER
        path = out / "eyeshine_mockup.html"
    out.mkdir(parents=True, exist_ok=True)
    for (sex, view, key, variant), raw in pictures.items():
        suffix = "" if variant is None else f"_{variant}"
        (out / f"{SPECIES}_{sex}_{key}_{view}{suffix}.png").write_bytes(raw)
    path.write_text(page, encoding="utf-8")
    print(f"{path} and {len(pictures)} PNGs")


if __name__ == "__main__":
    main()
