"""From the repo root run python -B tools/concept-render/f24_looks.py."""
from pathlib import Path
from unittest.mock import patch

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import vfx_mockups as vfx
from clip_draft import ADULT, ASSETS
from eyeshine_species import bind
from wound_decals import raster_face


OUT = Path("build/concept/f2.4")
JPTG = Path("C:/Users/kgumm/Documents/Minecraft Modding/ProjectNublar-Assets"
            "/assets/dinosaurs/dilophosaurus/textures/showcase/jptg")
DILO = "dilophosaurus"
TRIKE = "triceratops"
SHARES = (100, 85, 70, 55, 40)
BACKGROUND = (239, 242, 241)
INK = "#183132"
ACCENT = "#226c63"

# Linear sRGB -> LMS, then cube-root LMS -> OKLab.
LMS = np.array([[.4122214708, .5363325363, .0514459929],
                [.2119034982, .6806995451, .1073969566],
                [.0883024619, .2817188376, .6299787005]])
LAB = np.array([[.2104542553, .7936177850, -.0040720468],
                [1.9779984951, -2.4285922050, .4505937099],
                [.0259040371, .7827717662, -.8086757660]])


def jptg_skins(open_frill):
    suffix = "_frillopen" if open_frill else ""
    with Image.open(JPTG / f"dilophosaurus_adult_JPTG{suffix}.png") as image:
        skin = np.array(image.convert("RGBA"))
    painted = skin[..., 3] > 0
    if painted.sum() != (300938 if open_frill else 216602):
        raise ValueError("Unexpected JPTG skin coverage")
    # JP supplies only the protected UVs. Keep JPTG's own RGBA there.
    fixed = np.zeros_like(painted)
    for layer in ("mouth", "teeth", "eyes", "claws", "nostrils"):
        with Image.open(ASSETS / f"textures/entity/{DILO}/male/{layer}.png") as image:
            fixed |= np.asarray(image.convert("RGBA"))[..., 3] > 0
    colour = painted & ~fixed
    rgb = skin[colour, :3] / 255.
    linear = np.where(rgb <= .04045, rgb / 12.92, ((rgb + .055) / 1.055) ** 2.4)
    lab = np.cbrt(linear @ LMS.T) @ LAB.T
    skins = {100: skin}
    for share in SHARES[1:]:
        muted = lab * (1., share / 100, share / 100)
        linear = ((muted @ np.linalg.inv(LAB).T) ** 3) @ np.linalg.inv(LMS).T
        linear = linear.clip(0, 1)
        rgb = np.where(linear <= .0031308, 12.92 * linear, 1.055 * linear ** (1/2.4) - .055)
        # Round only once, after daylight shading. Early 8-bit rounding shifts chroma.
        skins[share] = skin.astype(np.float32)
        skins[share][colour, :3] = 255 * rgb
    return skins


def painted_faces(faces, texture, scale):
    """Exclude empty UVs from the camera fit and from the draw."""
    for face in faces:
        u, v, w, h = np.asarray(face.uv) * scale
        x0, x1 = sorted((u, u+w))
        y0, y1 = sorted((v, v+h))
        if texture[int(y0):int(np.ceil(y1)), int(x0):int(np.ceil(x1)), 3].any():
            yield face


def corners(faces):
    return np.array([face.point(u, v) for face in faces for u in (0, 1) for v in (0, 1)])


def camera(size, points, yaw, pitch=0, margin=18):
    cam = vfx.Camera(yaw, pitch, points)
    xy = points @ cam.axes.T
    cam.scale = min((np.array(size) - 2*margin) / np.ptp(xy, axis=0))
    cam.origin = np.array(size)/2 - cam.scale * (xy.min(0) + xy.max(0))/2
    return cam


def render(size, cam, faces, texture, scale):
    width, height = size
    depth = np.full((height, width), -np.inf)
    rgb = np.full((height, width, 3), BACKGROUND, dtype=float)
    for face in faces:
        raster_face(rgb, depth, cam, face, texture, scale, layered=True)
    return Image.fromarray(np.rint(rgb).astype(np.uint8))


def label(page, x, y, text, size=25, anchor="mm", fill=INK):
    ImageDraw.Draw(page).text((x, y), text, font=ImageFont.load_default(size),
                              anchor=anchor, fill=fill)


def page_header(size, title, note):
    page = Image.new("RGB", size, "white")
    label(page, 30, 42, title, 36, "lm")
    label(page, size[0]-30, 42, note, 24, "rm", ACCENT)
    ImageDraw.Draw(page).line((30, 84, size[0]-30, 84), ACCENT, 3)
    return page


def grid(filename, title, note, columns, rows):
    gap, left, top = 10, 158, 148
    width = rows[0][1][0].width
    size = (left + len(columns)*(width+gap) + 20,
            top + sum(pics[0].height+gap for _, pics in rows) + 20)
    page = page_header(size, title, note)
    for i, title in enumerate(columns):
        label(page, left + i*(width+gap) + width//2, 117, title, 26)
    for name, pics in rows:
        label(page, 30, top + pics[0].height//2, name, 23, "lm", ACCENT)
        for i, pic in enumerate(pics):
            page.paste(pic, (left + i*(width+gap), top))
        top += pics[0].height + gap
    page.save(OUT / filename)


def tint_sheet(faces, head, scale, closed):
    body_size, head_size, front_size = (470, 222), (470, 325), (470, 420)
    side = camera(body_size, corners(faces), 180)
    close = camera(head_size, head, 164, 6, 24)
    # Use the spread frill from the actual spit clip, with its head and jaw pose.
    rig = vfx.SceneRig(DILO, "spit", ADULT[DILO])
    time = .375
    frill = np.concatenate([pts for name, pts in rig.bounds(time).items()
                            if name.startswith("frill")])
    front = camera(front_size, frill, 90)
    bodies, heads, displays = [], [], []
    for share, skin in jptg_skins(True).items():
        bodies.append(render(body_size, side, faces, closed[share], scale))
        heads.append(render(head_size, close, faces, closed[share], scale))
        rig.texture = skin
        w, h = front_size
        rgb = np.full((h, w, 3), BACKGROUND, dtype=float)
        rig.draw(rgb, np.full((h, w), -np.inf), front, time)
        displays.append(Image.fromarray(np.rint(rgb).astype(np.uint8)))
    grid("jptg-male-tint.png", "Dilophosaurus   /   JPTG male tint",
         "Share of painted OKLab chroma      |      Same lightness and fixed details",
         ["Female   /   As painted"] + [f"Male   /   {p}%" for p in SHARES[1:]],
         [("Side", bodies), ("Closed", heads), ("Open", displays)])


def size_sheet(faces, scale, closed):
    points = corners(faces)
    floor = points[:, 1].min()
    height = points[:, 1].max() - floor
    ppm, ground = 80, 460
    # Use the same pixels per block for every subject, including the player.
    entries = []
    for bonus in (0, 5, 10, 15, 20):
        blocks = 3.01 * (1 + bonus/100)
        zoom = ppm * blocks / height
        size = (int(np.ceil(np.ptp(points[:, 2])*zoom))+40, 4*ppm)
        cam = camera(size, points, 180)
        cam.scale = zoom
        cam.origin = np.array([20 - zoom*points[:, 2].min(), size[1] + zoom*floor])
        for foot in ("footLeft", "footRight"):
            sole = corners([f for f in faces if f.name == foot])[:, 1].min()
            if (sole - floor)*zoom >= .5:
                raise ValueError(f"{foot} misses the ground")
        pic = render(size, cam, faces, closed[100 if bonus else 70], scale)
        if not (np.asarray(pic)[-1] != BACKGROUND).any():
            raise ValueError("No contact with ground line")
        entries.append((pic, f"Female   +{bonus}%" if bonus else "Male   100%", blocks))

    width = 380 + sum(pic.width for pic, _, _ in entries)
    page = page_header((width, ground+110), "Dilophosaurus   /   Adult height",
                       "JPTG      |      Male shown at 70% chroma      |      Female increase relative to male")
    draw = ImageDraw.Draw(page)
    draw.rectangle((30, 114, width-30, ground-1), BACKGROUND)
    draw.rectangle((92, ground, width-92, ground+2), INK)
    for x in (92, width-92):
        draw.line((x, ground-4*ppm, x, ground), ACCENT, 2)
    for i in range(9):
        y = ground - i*ppm//2
        for x, sign in [(92, 1), (width-92, -1)]:
            draw.line((x, y, x+sign*(10 if i%2 else 22), y), ACCENT, 2)
            if i%2 == 0:
                label(page, x-20*sign, y, str(i//2), 23)
    # Side profile in player units. Show the arms slightly swung, both feet planted.
    player = round(1.8*ppm)
    unit = player/32
    grey = "#777777"
    for half, top, bottom in ((4, 0, 8), (2, 8, 20)):
        draw.rectangle((190-round(half*unit), ground-player+round(top*unit),
                        189+round(half*unit), ground-player+round(bottom*unit)-1), grey)
    for direction in (-1, 1):
        for limb in (((-2, 20), (2, 20), (6, 32), (2, 32)),
                     ((-1, 10), (2, 8), (9, 17), (6, 19))):
            draw.polygon([(round(190 + direction*x*unit), ground-player+round(y*unit)-1)
                          for x, y in limb], grey)
    label(page, 190, ground+32, "Player", 26)
    label(page, 190, ground+72, "1.80 blocks", 24, fill=ACCENT)
    x = 240
    for pic, name, blocks in entries:
        page.paste(pic, (x, ground-pic.height))
        label(page, x+pic.width//2, ground+32, name, 27)
        label(page, x+pic.width//2, ground+72, f"{blocks:.2f} blocks", 25, fill=ACCENT)
        x += pic.width
    page.save(OUT / "dilophosaurus-size.png")


def horn_sheet():
    faces, head, _, _, scale = bind(TRIKE, "male")
    size = (530, 445)
    cam = camera(size, head, 130, -4)
    rows = []
    tinted, details = vfx.MALE_LAYERS[TRIKE]
    # Replace vfx's example horn pass. HornLook numbers the textures, not the bones.
    for colour, suffix in (("Brown", ""), ("Grey", "_grey"), ("Black", "_black")):
        pics = []
        for number, bone in enumerate((2, 3, 1, 4), 1):
            layers = tinted, details.replace("horn3_grey", f"horn{number}{suffix}")
            with patch.dict(vfx.MALE_LAYERS, {TRIKE: layers}):
                skin = vfx.layered_skin(TRIKE)
            visible = list(painted_faces(faces, skin, scale))
            horns = {f.name for f in visible if f.name.startswith(("hornLeft", "hornRight"))
                     and f.name[-1].isdigit()}
            expected = {f"horn{side}{part}{bone}" for side in ("Left", "Right")
                        for part in ("Bottom", "Middle", "Top")}
            if horns != expected:
                raise ValueError(f"{colour} {number} painted unexpected bones: {horns ^ expected}")
            pics.append(render(size, cam, visible, skin, scale))
        rows.append((colour, pics))
    grid("triceratops-horns.png", "Triceratops   /   Horns", "Adult male      |      Unedited clone",
         [f"Horn set {i}" for i in range(1, 5)], rows)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    closed = jptg_skins(False)
    faces, head, _, _, scale = bind(DILO, "male")
    faces = list(painted_faces(faces, closed[100], scale))
    tint_sheet(faces, head, scale, closed)
    size_sheet(faces, scale, closed)
    horn_sheet()


if __name__ == "__main__":
    main()
