"""F2.4 / D812. From the repo root run python -B tools/concept-render/eyeshine_species.py."""
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import eyeshine_mockup as mock
import vfx_mockups as vfx
from clip_draft import ADULT, ASSETS
from wound_decals import FACE_ORDER, Face, cube_faces, raster_face


OUT = Path("build/concept/f2.4")
SPECIES = (mock.SPECIES, "velociraptor", "dilophosaurus")
LOOKS = [
    ("", "No glow", None),
    ("A", "Green-yellow", (200, 240, 60)),
    ("B", "Red-orange", (255, 90, 30)),
    ("C", "Amber gold", (255, 185, 60)),
    ("D", "Pale green", (150, 255, 170)),
    ("E", "Ice blue", (150, 215, 255)),
]
W, H = mock.W, mock.H


def bind(species, sex):
    """Adult bind pose, including the folded frill. Use the current floored box UVs."""
    if species == mock.SPECIES:
        faces, _, head, skin, eyes, scale = mock.model(sex)
        return faces, head, skin, eyes, scale

    path = ASSETS / f"geckolib/models/entity/{species}.geo.json"
    geo = json.loads(path.read_text(encoding="utf-8"))["minecraft:geometry"][0]
    with Image.open(ASSETS / f"textures/entity/{species}/{sex}/eyes.png") as image:
        eyes = np.array(image.convert("RGBA"))
    skin = vfx.layered_skin(species) if sex == "male" else None
    scale = eyes.shape[1] / geo["description"]["texture_width"]
    if eyes.shape[0] != scale * geo["description"]["texture_height"] or (
            skin is not None and eyes.shape != skin.shape):
        raise ValueError(f"{species} {sex} texture size mismatch")

    transforms = {}
    skull = {"head"}
    head, faces = [], []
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
            # Match the game's face order on coincident cards, as in SceneRig.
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
    return faces, np.asarray(head), skin, eyes, scale


def classes(rgb):
    pupil = rgb.max(axis=-1) <= 24
    highlight = rgb.min(axis=-1) >= 220
    return ~(pupil | highlight), pupil, highlight


def audit(species, sex, faces, eyes, scale):
    """Count and light only the two eye patches, even where other faces share their UVs."""
    y, x = np.nonzero(eyes[..., 3])
    if not len(x) or np.any(eyes[y, x, 3] != 255):
        raise ValueError(f"{species} {sex} needs a nonempty binary eye layer")
    covered = np.zeros(len(x), bool)
    on_eye = covered.copy()
    lit_faces = []
    print(species, sex, "iris / pupil / highlight")
    for face in faces:
        u, v, w, h = np.asarray(face.uv) * scale
        left, right = sorted((u, u + w))
        top, bottom = sorted((v, v + h))
        hit = (x >= left) & (x < right) & (y >= top) & (y < bottom)
        if not hit.any():
            continue
        covered |= hit
        if face.name in ("eye_Left", "eye_Right", "newcube", "newcube0"):
            if np.ptp(x[hit]) != 4 or np.ptp(y[hit]) != 4 or (on_eye & hit).any():
                raise ValueError(f"{species} {sex} {face.name} expected a distinct 5 x 5 eye patch")
            lit_faces.append(face)
            on_eye |= hit
            print(" ", face.name, np.ptp(x[hit])+1, "x", np.ptp(y[hit])+1,
                  [int(c.sum()) for c in classes(eyes[y[hit], x[hit], :3])])
    if len(lit_faces) != 2:
        raise ValueError(f"{species} {sex} expected two eye patches")
    print("  both eyes", [int(c.sum()) for c in classes(eyes[y[on_eye], x[on_eye], :3])])
    print("  outside UVs", list(zip(x[~covered].tolist(), y[~covered].tolist())))
    extra = covered & ~on_eye
    if extra.any():
        print("  excluded", extra.sum(), "texels, x", x[extra].min(), x[extra].max(),
              "y", y[extra].min(), y[extra].max())
    return lit_faces


def render(species, data, lit_faces, distant, looks):
    faces, head, skin, eyes, scale = data
    camera = mock.camera(head, distant)
    if not distant and species == mock.SPECIES:
        camera.origin[1] += 12  # Leave room above the raised neck behind the skull.
    depth = np.full((H, W), -np.inf)
    colour = np.zeros((H, W, 3))
    for face in faces:
        raster_face(colour, depth, camera, face, skin, scale, layered=True)
    body = np.isfinite(depth)
    if distant and (body[[0, -1]].any() or body[:, [0, -1]].any()):
        raise ValueError("Clipped distance view")
    night = np.rint(colour * mock.NIGHT).astype(np.uint8)
    night[~body] = (27, 36, 52)

    # Sample once with the skin's depth test, then recolour only visible samples.
    colour.fill(-1)
    for face in lit_faces:
        raster_face(colour, depth, camera, face, eyes, scale, layered=True,
                    unlit=True, write_depth=False)
    visible = colour[..., 0] >= 0
    iris, pupil, highlight = classes(np.rint(colour[visible]))
    print("16 blocks" if distant else "close", "visible pixels", iris.sum(), pupil.sum(), highlight.sum())
    if not iris.any() or not body[visible].all():
        raise ValueError("Eye hidden or off the skin")
    if not distant and not (pupil.any() and highlight.any()):
        raise ValueError(f"{species} missing pupil or highlight in close-up")
    for letter, name, rgb in looks:
        pixels = night.copy()
        if rgb:
            glow = np.tile(rgb, (visible.sum(), 1))
            glow[pupil] = (np.array(rgb) * 55 + 50) // 100
            glow[highlight] = 255
            pixels[visible] = glow
        yield Image.fromarray(pixels), letter, name, rgb


def sheet(key, cards):
    distant = key == "distance"
    gap, header, caption = 14, 66, 58
    width = 3 * W + 4 * gap
    height = header + len(cards) // 3 * (H + caption + gap)
    page = Image.new("RGB", (width, height), "#0c121c")
    draw = ImageDraw.Draw(page)
    title = "Eyeshine at 16 blocks" if distant else key.replace("_", " ").capitalize()
    detail = ("Adult males   /   Night   /   70° vertical FOV   /   1920 x 1080 crops at 1:1" if distant else
              "Adult male   /   Night   /   Full opacity")
    detail += "   /   Pupil at 55%"
    draw.text((gap, 28), title, font=ImageFont.load_default(28), fill="#f6f7fb", anchor="lm")
    draw.text((width-gap, 30), detail, font=ImageFont.load_default(18), fill="#b9c9db", anchor="rm")
    for i, (picture, letter, name, rgb) in enumerate(cards):
        x = gap + i % 3 * (W + gap)
        y = header + i // 3 * (H + caption + gap)
        page.paste(picture, (x, y))
        top = y + H
        draw.rectangle((x, top, x+W-1, top+caption-1), fill="#152030")
        label = f"{letter}    {name}" if letter else name
        if distant:
            label = SPECIES[i % 3].replace("_", " ").capitalize() + "    /    " + label
        draw.text((x+16, top+29), label, font=ImageFont.load_default(19 if distant else 22),
                  fill="#f6f7fb", anchor="lm")
        if rgb:
            if not distant:
                draw.text((x+W-52, top+29), "RGB " + ", ".join(map(str, rgb)),
                          font=ImageFont.load_default(18), fill="#c4d2e2", anchor="rm")
            draw.rectangle((x+W-36, top+19, x+W-17, top+38), fill=rgb)
    page.save(OUT / f"eyeshine-{key}.png")


def main():
    # SpeciesLayers own set, awake male. The other two lists already live in vfx_mockups.
    vfx.MALE_LAYERS["velociraptor"] = ("base belly yellow stripes head feet",
                                      "claws mouth nostrils eyes")
    OUT.mkdir(parents=True, exist_ok=True)
    distance_looks = LOOKS[1:4]
    rows = [[] for _ in distance_looks]
    for species in SPECIES:
        for sex in ("female", "male"):
            data = bind(species, sex)
            faces, _, _, eyes, scale = data
            lit_faces = audit(species, sex, faces, eyes, scale)
            if sex == "male":
                sheet(species, list(render(species, data, lit_faces, False, LOOKS)))
                views = render(species, data, lit_faces, True, distance_looks)
                for row, card in zip(rows, views, strict=True):
                    row.append(card)
    sheet("distance", [card for row in rows for card in row])


if __name__ == "__main__":
    main()
