"""Make the Basic Generator's frame mask, placed block model and review sheet (D539).

Run python -B tools/machine-looks/make_generator_dye.py from the repository root.
The undyed item in the inventory uses the original model and texture. Neither input is written.
"""

import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor, ImageDraw, ImageFont

from dye_looks import DYES, dye_mask, dye_sheet, tint_body

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/concept-render"))
import f14b_look_candidates as blocks

ASSETS = ROOT / "common/src/main/resources/assets/projectnublar"
MODELS = ASSETS / "models/block"
TEXTURES = ASSETS / "textures/block"
SHEET = ROOT / "build/playtest/F1.7/art/task-15/sheet.png"
FRAME_PAINT = (33, 33, 33, 255)


def face_box(face, size):
    """Convert model UVs, including flipped faces, to a half-open pixel rectangle."""
    u, v, end_u, end_v = (round(c * n / 16) for c, n in zip(face["uv"], size * 2))
    return min(u, end_u), min(v, end_v), max(u, end_u), max(v, end_v)


def frame_pixels(model, texture):
    """Select the plates, raised shoulders and feet. Leave the screw heads bare."""
    pixels = set()
    for element in model["elements"]:
        name = element["name"]
        if name == "GTR Handle":
            continue
        for side, face in element["faces"].items():
            left, top, right, bottom = face_box(face, texture.size)
            if name == "GTR BASE":
                # The entire top and underside are frame. Only the last four rows of
                # the walls belong to it. The upper black seam stays with the panels.
                if side not in ("up", "down"):
                    top = bottom - 4
            elif not name.startswith(("GTR Feet", "GTR LeftSide", "GTR RightSide")):
                raise ValueError(f"Unknown generator part {name}")
            for y in range(top, bottom):
                for x in range(left, right):
                    if "Side" in name and texture.getpixel((x, y)) != FRAME_PAINT:
                        continue
                    pixels.add((x, y))
    return pixels


def dyeable_model(model, mask):
    """Append one tinted face for each UV rectangle with paint in it."""
    shoulder_offsets = {"north": ("from", -0.01), "south": ("to", 0.01)}
    alpha = mask.getchannel("A")
    overlays = []
    for element in model["elements"]:
        for side, face in element["faces"].items():
            if alpha.crop(face_box(face, mask.size)).getbbox():
                tinted = dict(face, texture="#dye", tintindex=0)
                overlay = dict(element, faces={side: tinted})
                # The sloped shoulders dip across the bare seam. Keep their dye in front.
                if (element["name"] in ("GTR LeftSide1B", "GTR RightSide1B")
                        and side in shoulder_offsets):
                    bound, offset = shoulder_offsets[side]
                    overlay[bound] = element[bound].copy()
                    overlay[bound][2] += offset
                overlays.append(overlay)
    dye = {"sprite": "projectnublar:block/basic_generator_dye_mask", "force_translucent": True}
    return dict(model, textures=dict(model["textures"], dye=dye),
                elements=model["elements"] + overlays)


class PreviewTextures:
    """Bind the two texture slots for the project's block model rasteriser."""

    def __init__(self, texture, overlay=None):
        self.slots = {"#texture": np.asarray(texture)}
        if overlay is not None:
            self.slots["#dye"] = np.asarray(overlay)

    def face_texture(self, textures, ref):
        return self.slots[ref]


def block_view(model, textures, yaw, elevation=24):
    angle, pitch = math.radians(yaw), math.radians(elevation)
    c, s = math.cos(angle), math.sin(angle)
    right = (-c, 0, -s)
    up = (-s * math.sin(pitch), math.cos(pitch), c * math.sin(pitch))
    rays = blocks.orthographic((8, 5.35, 8), right, up, 19, (384, 352))
    # At equal depth the rasteriser keeps the first hit. Draw the mask first so
    # only its transparent pixels let the underlying face through.
    faces = blocks.quads(textures, model)
    rgb, hit = blocks.raster(reversed(faces), *rays, lambda normal, side: blocks.SHADE[side])
    rgb[~hit] = (151, 159, 168)
    return blocks.to_image(rgb)


def review_sheet(original, dyeable, texture, mask):
    clear = Image.new("RGBA", texture.size)

    def painted(rgb):
        return PreviewTextures(texture, tint_body(clear, mask, rgb))

    def pair(name, rgb, unlit):
        textures = painted(rgb)
        views = Image.new("RGB", (768, 352))
        for x, yaw in ((0, 35), (384, 215)):
            views.paste(block_view(dyeable, textures, yaw), (x, 0))
        return views

    grid = dye_sheet(pair, unlit=False)
    # Trim only blank rows below the mask. Keep the full width at six pixels per texel.
    bottom = mask.getbbox()[3]
    zoom = mask.crop((0, 0, mask.width, bottom)).resize(
        (mask.width * 6, bottom * 6), Image.Resampling.NEAREST)
    sheet = Image.new("RGB", (grid.width, zoom.height + 448 + grid.height), "#1E1E23")
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=24)
    title = f"Basic Generator     /     Frame mask  6x     /     512 x 512, rows 0 to {bottom - 1}"
    draw.text((16, 10), title, fill="white", font=font)
    sheet.paste(zoom, (0, 48), zoom)

    plain = PreviewTextures(texture)
    # The GUI transform inherited from minecraft:block/block in 26.2.
    gui = {"rotation": [30, 225, 0], "scale": [0.625] * 3}
    icon = blocks.item_icon(plain, dict(original, display={"gui": gui}), gui_scale=4)
    item = blocks.to_image(icon).resize((320, 320), Image.Resampling.NEAREST)
    red = painted(ImageColor.getrgb(DYES["red"]))
    y = zoom.height + 48
    for i, (label, view) in enumerate((
        ("Inventory item", item),
        ("Original", block_view(original, plain, 35)),
        ("Front", block_view(dyeable, red, 0, 0)),
        ("Back", block_view(dyeable, red, 180, 0)),
        ("Left", block_view(dyeable, red, 90, 0)),
        ("Right", block_view(dyeable, red, 270, 0)),
        ("Top", block_view(dyeable, red, 0, 90)),
        ("Underside", block_view(dyeable, red, 0, -90)),
    )):
        draw.text((i * 384 + 16, y + 10), label, fill="white", font=font)
        x = i * 384 + (384 - view.width) // 2
        sheet.paste(view, (x, y + 48), view if view.mode == "RGBA" else None)
    sheet.paste(grid, (0, y + 400))
    return sheet


def main():
    model = json.loads((MODELS / "basic_generator.json").read_text(encoding="utf-8"))
    with Image.open(TEXTURES / "basic_generator.png") as image:
        texture = image.convert("RGBA")
    mask = dye_mask(texture, frame_pixels(model, texture))
    dyeable = dyeable_model(model, mask)
    mask.save(TEXTURES / "basic_generator_dye_mask.png")
    (MODELS / "basic_generator_dyeable.json").write_text(
        json.dumps(dyeable, indent=2) + "\n", encoding="utf-8", newline="\n")
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    review_sheet(model, dyeable, texture, mask).save(SHEET)


if __name__ == "__main__":
    main()
