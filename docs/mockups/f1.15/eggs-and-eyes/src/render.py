"""From Project-Nublar run python -B docs/mockups/f1.15/eggs-and-eyes/src/render.py
Requires the project's concept-render dependencies, local 26.2 jar and sibling assets.
All output goes to this mockup. Use --check to print measures only, with no writes.
"""
import base64
import csv
import io
import itertools
import json
from pathlib import Path
import sys
from zipfile import ZipFile

import numpy as np
from PIL import Image, ImageColor, ImageDraw, ImageFont

ROOT = Path.cwd()
OUT = Path(__file__).resolve().parent.parent
SRC = OUT / "src"
SHOTS = OUT / "shots"
ART = ROOT.parent / "ProjectNublar-Assets/assets/eggs/spawn_eggs"
JAR = Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"
sys.path.insert(0, str(ROOT / "tools/concept-render"))
import eyeshine_species as original
from eyeshine_species import ADULT, ASSETS, FACE_ORDER, Face, cube_faces, vfx

T = ASSETS / "textures/entity"
NIGHT = "#1B2434"
INK = "#0C121C"
PAPER = "#E2E4E2"
WHITE = "#F4F6FA"
ACCENT = "#F3C370"


def vanilla(resource):
    with ZipFile(JAR) as archive:
        data = archive.read("assets/minecraft/textures/" + resource + ".png")
    return Image.open(io.BytesIO(data)).convert("RGBA")


def slot(sprite):
    frame = vanilla("gui/sprites/container/slot")
    assert frame.size == (18, 18) and frame.getpixel((9, 9)) == (139, 139, 139, 255)
    frame.alpha_composite(sprite, (1, 1))
    return frame


def palette():
    with (SRC / "colours.csv").open(encoding="utf-8") as f:
        rows = list(csv.reader(f))[1:]
    assert len(rows) == 11
    for name, shell, layer1, marks, layer2 in rows:
        for hexcode, layer in ((shell, layer1), (marks, layer2)):
            with Image.open(T / (layer + ".png")) as im:
                counts = im.convert("RGBA").getcolors(im.width * im.height)
            n = sum(k for k, rgba in counts if rgba[3] >= 26 and rgba[:3] == ImageColor.getrgb(hexcode))
            assert n, (name, hexcode)
            print(name, hexcode, n, "source pixels")
        yield name, shell, marks


def tint(pattern, part, colour):
    """Index by artist grey only. No spatial edits, interpolated edges or new pixels."""
    with Image.open(ART / f"{pattern}_spawn_egg_{part}.png") as file:
        grey = np.array(file.convert("RGBA"))
    assert grey.shape == (16, 16, 4) and np.isin(grey[..., 3], (0, 255)).all()
    # Ramp entries are (amount of sampled skin, amount of white). Keep one
    # exact swatch, deepen shadows and lose saturation toward the highlight.
    if part == 1:
        cuts = [85, 114, 151, 180, 197]
        steps = [(.39, 0), (.56, 0), (.78, 0), (1, 0), (.92, .16), (.76, .365)]
        if np.mean(ImageColor.getrgb(colour)) > 190:
            steps = [(.34, 0), (.47, 0), (.62, 0), (.805, 0), (1, 0), (.75, .345)]
    else:
        cuts = [80, 120]
        steps = [(.46, 0), (1, 0), (.88, .20)]
        # For bright markings, anchor the highlight instead to keep the last
        # luminance step larger without clipping the lighter channels.
        if max(ImageColor.getrgb(colour)) >= 160 and min(ImageColor.getrgb(colour)) > 20:
            cuts = [80, {"dotted":120, "brushed":92, "spiked":105}[pattern]]
            steps = [(.54, -.025), (.77, -.01), (1, 0)]
    rgb = np.array(ImageColor.getrgb(colour))
    ramp = np.array([np.rint(rgb * a + 255 * b) for a, b in steps]).clip(0, 255).astype('uint8')
    grey[..., :3] = ramp[np.digitize(grey[..., 0], cuts)]
    return Image.fromarray(grey)


def eggs():
    choices = list(palette())
    for key, title, patterns in [
        ("A", "One pattern", ["dotted"] * 11),
        ("B", "By kind", ["spiked"] * 5 + ["brushed"] * 4 + ["dotted"] * 2),
    ]:
        row = []
        for (name, shell, marks), pattern in zip(choices, patterns, strict=True):
            body, spots = tint(pattern, 1, shell), tint(pattern, 2, marks)
            sprite = Image.alpha_composite(body, spots)
            row.append((name, sprite, slot(sprite)))
        yield key, title, row


def context():
    """In-memory GUI scales 1 to 4 for inspection, beside actual vanilla and mod items."""
    samples = [slot(vanilla("item/egg")), slot(vanilla("item/chicken_spawn_egg"))]
    other = slot(Image.open(T.parent / "item/incubated_egg.png").convert("RGBA"))
    board = Image.new("RGB", (14 * 18 * 4 + 16, 2 * 18 * 10 + 40), "#C6C6C6")
    y = 8
    rows = list(eggs())
    for scale in range(1, 5):
        for _, _, row in rows:
            for i, item in enumerate(samples + [s for _, _, s in row] + [other]):
                board.paste(item.resize((18 * scale,) * 2, Image.Resampling.NEAREST),
                            (8 + i * 18 * scale, y))
            y += 18 * scale
        y += 8
    return board


def lab(rgb):
    """sRGB -> CIELAB, D65 white."""
    c = rgb / 255.
    c = np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
    xyz = c @ np.array([[.4124564, .3575761, .1804375],
                        [.2126729, .7151522, .0721750],
                        [.0193339, .1191920, .9503041]]).T / [.95047, 1, 1.08883]
    x, y, z = np.moveaxis(np.where(xyz > .008856, np.cbrt(xyz), 7.787 * xyz + 16/116), -1, 0)
    return np.stack([116*y-16, 500*(x-y), 200*(y-z)], -1)


def measure(row):
    masks, labs = [], []
    for name, sprite, _ in row:
        pixels = np.array(sprite)
        mask = pixels[..., 3] > 0
        shades = np.unique(pixels[mask, :3], axis=0)
        assert len(shades) <= 9 and not (shades == 0).all(axis=1).any()
        rgb = pixels[..., :3].astype(float)
        light = rgb @ [.2126, .7152, .0722]
        codes = np.sum(rgb * [65536, 256, 1], axis=-1)
        codes[~mask] = -1
        a,b,c,d = codes[:-1,:-1], codes[1:,:-1], codes[:-1,1:], codes[1:,1:]
        checks = ((a==d) & (b==c) & (a!=b) & (a>=0) & (b>=0)).sum()
        dirs = [(1,0),(-1,0),(0,1),(0,-1)]
        adj = [np.roll(codes, delta, (0,1)) for delta in dirs]
        isolated = mask & np.all([codes != p for p in adj], axis=0)
        edge = mask & np.any([p < 0 for p in adj], axis=0)
        dark = light[mask].min()
        touch = (mask & (light == dark) & np.any([
            np.roll(mask & (light == light[mask].max()), delta, (0,1)) for delta in dirs], axis=0)).sum()
        surface = lab(rgb)
        contrast = np.linalg.norm(surface[edge] - lab(np.full(3,139.)), axis=-1)
        print(name, sprite.getbbox(), mask.sum(), len(shades), "shades, checks", checks,
              "isolated", isolated.sum(), "extremes touch", touch,
              "min edge delta", round(contrast.min(),1), "darkest edge %", round(100*(light[edge]==dark).mean()))
        masks.append(mask)
        labs.append(surface)
    distances = []
    for i, j in itertools.combinations(range(len(row)), 2):
        diff = np.linalg.norm(labs[i] - labs[j], axis=-1)[masks[i] | masks[j]]
        distances.append((round(diff.mean(), 2), row[i][0], row[j][0]))
    print(len(distances), "pairs. Closest by mean CIE76 on the egg:", sorted(distances)[:4])


# Adapted from eyeshine_species.bind, audit and render. The default awake
# layers follow SpeciesLayers, including the shared files and belly ordering.
SKINS = {
    "triceratops": ("midtone darkercolor pattern head brown spots",
                    "toes mouth +eyesockets nostrils eyes horn3_grey"),
    "brachiosaurus": ("belly back blue", "eyes shared/mouth nostrils shared/toes"),
    "gallimimus": ("speckle green tail pattern body-stripes belly",
                   "shared/mouth shared/claws shared/nostrils shared/eyes"),
}
LOOKS = [original.LOOKS[i] for i in (0, 1, 3, 2, 4, 5)]


def skin_for(species, eyes):
    def read(name):
        path = name if "/" in name else "male/" + name
        return Image.open(T / species / (path + ".png")).convert("RGBA")

    base = read("base")
    base.putalpha(base.getchannel("A").point(lambda a: 255 if a >= 26 else 0))
    tintable, fixed = SKINS[species]
    for part in ["+" + p for p in tintable.split()] + fixed.split():
        layer = Image.fromarray(eyes) if part.endswith("eyes") else read(part.lstrip("+"))
        layer.putalpha(layer.getchannel("A").point(lambda a: a if a >= 26 else 0))
        base.alpha_composite(layer)
        if part.startswith("+"):
            base.alpha_composite(layer)
    return np.array(base)


def bind(model):
    path = ASSETS / f"geckolib/models/entity/{model}.geo.json"
    geo = json.loads(path.read_text(encoding="utf-8"))["minecraft:geometry"][0]
    transforms, head, faces = {}, [], []
    skull = {"head1" if model.startswith("brachiosaurus") else "head"}
    species = model.removesuffix("_sorna")
    for bone in geo["bones"]:
        name, parent = bone["name"], bone.get("parent")
        if parent in skull:
            skull.add(name)
        pivot = np.asarray(bone["pivot"]) * (-1, 1, 1)
        local = vfx.rig.local_matrix(pivot, bone.get("rotation", (0, 0, 0)), None, None, None)
        transforms[name] = transforms[parent] @ local if parent else local
        world = transforms[name][:3] * (ADULT[species] / 16)
        for cube in bone.get("cubes", []):
            quads, corners = cube_faces(cube)
            if name in skull:
                head.extend(np.asarray(corners) @ world[:, :3].T + world[:, 3])
            sides = [s for s in FACE_ORDER if not isinstance(cube["uv"], dict) or s in cube["uv"]]
            by_side = dict(zip(sides, quads, strict=True))
            for side in ("west", "east", "north", "south", "up", "down"):
                if side not in by_side:
                    continue
                point, across, down, uv = by_side[side]
                if np.linalg.norm(np.cross(across, down)) > 1e-8:
                    vectors = np.array([point, across, down]) @ world[:, :3].T
                    vectors[0] += world[:, 3]
                    faces.append(Face(name, *vectors, uv))
    return faces, np.asarray(head), geo["description"]


def audit(species, path, faces, desc):
    """Keep only connected eye patches containing a glint on the correct head faces."""
    eyes = np.array(Image.open(path).convert("RGBA"))
    scale = eyes.shape[1] / desc["texture_width"]
    assert eyes.shape[0] == scale * desc["texture_height"]
    y, x = np.nonzero(eyes[..., 3])
    assert len(y)
    covered, jaw, keep = np.zeros((3, len(x)), dtype=bool)
    lit = []
    head = "head1" if species == "brachiosaurus" else "head"
    _, _, glint = original.classes(eyes[y, x, :3])
    for face in faces:
        u, v, w, h = np.array(face.uv) * scale
        hit = ((x >= min(u, u+w)) & (x < max(u, u+w)) &
               (y >= min(v, v+h)) & (y < max(v, v+h)))
        covered |= hit
        if "jaw" in face.name.lower():
            jaw |= hit
        if face.name == head and (hit & glint).any():
            lit.append(face)
            patch = hit & glint
            while True:
                adjacent = ((abs(x[:, None] - x[patch]) + abs(y[:, None] - y[patch])) <= 1).any(1)
                if np.array_equal(patch, adjacent & hit):
                    break
                patch = adjacent & hit
            assert not (patch & keep).any()
            keep |= patch
    keep &= covered & ~jaw
    assert (eyes[y[keep], x[keep], 3] == 255).all()
    print(path.relative_to(T), "eyes", keep.sum(), "off faces", (~covered).sum(),
          "jaw", jaw.sum(), "other", (covered & ~keep & ~jaw).sum())
    assert len(lit) == 2 and keep.sum() == {"triceratops":52,"brachiosaurus":42,"gallimimus":32}[species]
    clean = np.zeros_like(eyes)
    clean[y[keep], x[keep]] = eyes[y[keep], x[keep]]
    return clean, scale, lit


def heads():
    for species in SKINS:
        cards = None
        models = {}
        for path in sorted((T / species).rglob("eyes.png")):
            model = species + ("_sorna" if species == "brachiosaurus" and "sorna" in path.parts else "")
            if model not in models:
                models[model] = bind(model)
            faces, head, desc = models[model]
            clean, scale, lit = audit(species, path, faces, desc)
            folder = "shared" if species == "gallimimus" else "male"
            if path == T / species / folder / "eyes.png":
                skin = skin_for(species, clean)
                assert skin.shape == clean.shape
                visible = [f for f in faces if not f.name.startswith("crestFemale")]
                data = visible, head, skin, clean, scale
                cards = list(original.render(species, data, lit, False, LOOKS))
        assert cards is not None
        base = np.array(cards[0][0])
        for picture, _, _, rgb in cards[1:]:
            pixels = np.array(picture)
            changed = (base != pixels).any(axis=-1)
            assert set(map(tuple, pixels[changed])) == {
                rgb, tuple((np.array(rgb)*55+50)//100), (255,255,255)}
            if rgb == LOOKS[1][-1]:
                footprint = changed
            assert np.array_equal(changed, footprint)
        yield species.capitalize(), cards

def uri(im):
    buf = io.BytesIO()
    im.save(buf, format="PNG", optimize=True)
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def label(canvas, xy, text, size, colour=WHITE, bold=False, anchor="lm"):
    face = ImageFont.truetype("segoeuib.ttf" if bold else "segoeui.ttf", size)
    ImageDraw.Draw(canvas).text(xy, text, fill=colour, font=face, anchor=anchor)


def egg_row(key, title, row):
    step = 176
    sheet = Image.new("RGB", (step * len(row) + 32, 232), INK)
    label(sheet, (20, 26), key, 20, ACCENT, True)
    label(sheet, (52, 26), title, 20, WHITE, True)
    html = [f'<div class="tag"><b>{key}</b>{title}</div><div class="eggs">']
    for i, (name, sprite, small) in enumerate(row):
        x = 16 + step * i
        card = Image.new("RGB", (step - 2, 166), PAPER)
        large = sprite.resize((128, 128), Image.Resampling.NEAREST)
        card.paste(large, (31, -6), large)
        card.paste(small, (9, 64))
        label(card, (86, 144), name, 14, INK, True, "mm")
        sheet.paste(card, (x, 50))
        html.append(f'<figure><div class="pair"><img class="slot" src="{uri(small)}" '
                    f'alt="{name} in inventory"><img class="big" src="{uri(large)}" '
                    f'alt="{name} at 8×"></div><figcaption>{name}</figcaption></figure>')
    sheet.save(SHOTS / f"eggs-{key.lower()}.png")
    return "".join(html) + "</div>"


def eye_row(name, cards):
    w, h = original.W, original.H
    gap, bar = 12, 50
    sheet = Image.new("RGB", (3*w + 4*gap, 2*(h+bar+gap)+56), INK)
    label(sheet, (gap+4, 28), name, 24, WHITE, True)
    html = ['<div class="eyes">']
    for i, (picture, _, colour, rgb) in enumerate(cards):
        x, y = gap + (i%3)*(w+gap), 56 + (i//3)*(h+bar+gap)
        sheet.paste(picture, (x,y))
        draw = ImageDraw.Draw(sheet)
        draw.rectangle((x, y+h, x+w-1, y+h+bar-1), fill="#152030")
        code = "#%02X%02X%02X" % rgb if rgb else ""
        dot = f'<i style="background:{code}"></i>' if rgb else '<i></i>'
        if rgb:
            draw.rectangle((x+16, y+h+18, x+29, y+h+31), fill=rgb)
            label(sheet, (x+w-16, y+h+24), code, 16, "#BCCADA", anchor="rm")
        else:
            draw.rectangle((x+16, y+h+18, x+29, y+h+31), outline="#8898AC", width=2)
        label(sheet, (x+44,y+h+24), colour, 18, WHITE, True)
        html.append(f'<figure><img src="{uri(picture)}" alt="{name}, {colour}">'
                    f'<figcaption>{dot}{colour}<span>{code}</span></figcaption></figure>')
    sheet.save(SHOTS / f"{name.lower()}.png")
    return (f'<section><div class="tag">{name}</div><button aria-label="Enlarge {name} comparison" '
            f'data-sheet="{uri(sheet)}">' + "".join(html) + "</div></button></section>")


PAGE = """<!doctype html>
<html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src data:; style-src 'unsafe-inline'; script-src 'unsafe-inline'">
<title>Spawn eggs &amp; eyeshine</title>
<style>
*{box-sizing:border-box}
body{margin:0;background:#0c121c;color:#f4f6fa;font:15px/1.3 'Segoe UI',sans-serif}
main{width:min(96%,1968px);margin:auto;padding:30px 0 60px}
header,.tag,figcaption,.key{display:flex;align-items:center}
header{justify-content:space-between;gap:12px;flex-wrap:wrap}
h1,h2{font-size:clamp(26px,2.2vw,40px);font-weight:650;letter-spacing:-.035em;margin:0}
.key{gap:9px;color:#b9c7d7;font-size:14px}
.key strong{font-weight:600;color:#fff;margin-right:12px}
h2{border-top:1px solid #334253;padding-top:24px;margin-top:36px}
.tag{gap:12px;font-size:17px;font-weight:600;margin:20px 0 10px}
.tag b{color:#f3c370;border-right:1px solid #47505e;padding-right:12px}
.scroll{overflow-x:auto;scrollbar-color:#637388 #152030}
.scroll .tag{position:sticky;left:0;width:max-content}
.eggs,.eyes{display:grid}
.eggs{grid-template-columns:repeat(11,minmax(120px,1fr));gap:2px;min-width:1340px}
figure{margin:0}
.eggs figure{background:#e2e4e2;color:#0c121c;text-align:center}
.pair{position:relative;height:134px;overflow:hidden}
.pair img{position:absolute;image-rendering:pixelated}
.slot{left:calc(50% - 60px);top:63px}
.big{left:calc(50% - 54px);top:-5px;pointer-events:none}
.eggs figcaption{font-size:clamp(11px,.78vw,14px);font-weight:600;justify-content:center;padding:0 0 15px;white-space:nowrap}
.eyes{grid-template-columns:repeat(6,1fr);gap:clamp(4px,.6vw,12px)}
button{font:inherit;color:inherit;text-align:left;display:block;padding:0;width:100%;border:0;background:none;cursor:zoom-in}
.eyes figure{background:#152030}
.eyes img{width:100%;height:auto;display:block;image-rendering:pixelated}
.eyes figcaption{font-size:clamp(13px,1vw,17px);font-weight:600;padding:12px;gap:9px}
i{width:11px;height:11px;flex:none;border-radius:50%}
i:empty:not([style]){border:1px solid #8796a7}
span{margin-left:auto;font:12px Consolas,monospace;color:#b9c7d7}
dialog{background:#0c121c;border:0;padding:0;max-width:98vw;max-height:98vh}
dialog::backdrop{background:#03070be6}
dialog img{display:block;max-width:98vw;max-height:98vh;cursor:zoom-out;image-rendering:pixelated}
@media(min-width:1350px) and (max-width:1400px){main{width:99%}}
@media(max-width:1280px){.eyes{grid-template-columns:repeat(3,1fr)}}
@media(max-width:680px){.eyes{grid-template-columns:repeat(2,1fr)}span{display:none}.key{font-size:12px}.eyes figcaption{padding:9px}}
</style>
<main><header><h1>Spawn eggs</h1><div class="key">Left click <strong>Female</strong>
Shift + click <strong>Male</strong></div></header>
<div class="scroll" tabindex="0">EGG_ROWS</div>
<h2>Eyeshine at night</h2>EYE_ROWS</main>
<dialog aria-label="Enlarged eyeshine comparison"><img alt=""></dialog>
<script>
const box = document.querySelector('dialog');
for(const button of document.querySelectorAll('button')){
 button.onclick=()=>{
  box.firstChild.src=button.dataset.sheet;
  box.firstChild.alt=button.getAttribute('aria-label');
  box.showModal();
 };
}
box.onclick=()=>box.close();
</script></html>
"""


def main():
    check = "--check" in sys.argv
    if not check:
        SHOTS.mkdir(exist_ok=True)
    egg_html, eye_html = [], []
    for key, title, row in eggs():
        measure(row)
        if not check:
            egg_html.append(egg_row(key, title, row))
    for species, cards in heads():
        if not check:
            eye_html.append(eye_row(species, cards))
    if not check:
        page = PAGE.replace("EGG_ROWS", "\n".join(egg_html)).replace("EYE_ROWS", "\n".join(eye_html))
        (OUT / "index.html").write_text(page, encoding="utf-8")


if __name__ == "__main__":
    main()
