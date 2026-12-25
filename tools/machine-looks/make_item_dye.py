"""Build the four item masks and four item overlays. Check the lead's 51 pictures.

Run python -B tools/machine-looks/make_item_dye.py from the repository root.
"""

import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor, ImageDraw

from dye_looks import DYES, dye_mask, tint_body
from make_generator_dye import face_box

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/art-check"))
import sprite_sheet

ASSETS = ROOT / "common/src/main/resources/assets/projectnublar"
TEXTURES = ASSETS / "textures"
MODELS = ASSETS / "models/item"
SHEET = ROOT / "build/art/f1.14/item-dye.png"
ROUNDING = 2
GLASS_ALPHA = 77  # MachineDye.GLASS_ALPHA
GLASS = "egg_printer_glass_item_mask"

# Sprite, mask, selected colours, approved sheet and top left of its first 80 px cell.
ROWS = (
    ("sequencer", "sequencer_base_dye_mask", "41bbd7", "item-pictures", 3, 68),
    ("incubator", "incubator_base_dye_mask", "51484a 43383c 5b5556 2b2126 181016",
     "item-pictures", 3, 410),
    ("incubator_lid", "incubator_lid_glass_mask", "c2dce1 ffffff a3a2b6 bbbbc4 828196",
     "incubator-lid", 8, 182),
)


def texture(path):
    with Image.open(TEXTURES / (path + ".png")) as image:
        return image.convert("RGBA")


def flat_mask(sprite, colours):
    selected = {ImageColor.getrgb("#" + colour) + (255,) for colour in colours.split()}
    pixels = [(x, y) for y in range(16) for x in range(16) if sprite.getpixel((x, y)) in selected]
    return dye_mask(sprite, pixels)


def overlay(item, suffix, mask_name, mask):
    """Keep the original transforms and each face that covers part of the mask."""
    model = json.loads((MODELS / f"{item}.json").read_text(encoding="utf-8"))
    alpha = mask.getchannel("A")
    elements = []
    for element in model["elements"]:
        faces = {side: dict(face, tintindex=0) for side, face in element["faces"].items()
                 if alpha.crop(face_box(face, mask.size)).getbbox()}
        if faces:
            elements.append(dict(element, faces=faces))
    if not elements:
        raise ValueError(f"No faces of {item} use {mask_name}")
    # The translucent draw comes after the solid faces on the same planes.
    material = {"sprite": "projectnublar:block/" + mask_name, "force_translucent": True}
    model["textures"] = {"texture": material, "particle": "#texture"}
    model["elements"] = elements
    target = MODELS / f"{item}_{suffix}.json"
    target.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n")
    print(target.name, len(elements), "elements,", sum(len(e["faces"]) for e in elements), "faces")


def compare(pictures, reference, left, top):
    """Compare the 17 complete cells, including their slot-grey margins."""
    rendered = Image.new("RGB", (86 * len(pictures) - 6, 80), "#8b8b8b")
    for column, picture in enumerate(pictures):
        scaled = picture.resize((80, 80), Image.Resampling.NEAREST)
        rendered.paste(scaled, (86 * column, 0), scaled.getchannel("A"))
    with Image.open(ROOT / f"docs/mockups/2026-12-23-dyed-{reference}.png") as approved:
        expected = approved.crop((left, top, left + rendered.width, top + 80)).convert("RGB")
    # The approved lid was drawn with another grey rounding: up to 2 of 255 on a channel.
    gap = np.abs(np.asarray(rendered, dtype=int) - np.asarray(expected, dtype=int))
    changed = np.count_nonzero(np.any(gap > ROUNDING, axis=2))
    return rendered, expected, changed


def review(rows, masks):
    """Show the actual pictures at GUI scales 1 to 4 and the four masks on checks."""
    sheet = Image.new("RGB", (1480, 1640), "#202020")
    draw = ImageDraw.Draw(sheet)
    for row, (name, pictures, rendered, expected, changed) in enumerate(rows):
        top = row * 432
        status = f"NEEDS_CONTEXT - {changed} different pixels" if changed else "match"
        draw.text((12, top + 6), f"{name}   {status}   /   preview above, approved below", fill="white")
        for column, label in enumerate(["plain", *DYES]):
            draw.text((12 + column * 86, top + 24), label, fill="white")
        sheet.paste(rendered, (12, top + 42))
        sheet.paste(expected, (12, top + 126))
        top += 218
        for scale in range(1, 5):
            slot = Image.new("RGB", (18, 18), "#373737")
            slot.paste("#ffffff", (1, 1, 18, 18))
            for column, picture in enumerate(pictures):
                slot.paste("#8b8b8b", (1, 1, 17, 17))
                slot.paste(picture, (1, 1), picture)
                size = 18 * scale
                sheet.paste(slot.resize((size, size), Image.Resampling.NEAREST),
                            (12 + column * 86 + (80 - size) // 2, top))
            top += 18 * scale
    for index, (path, mask) in enumerate(masks.items()):
        x = 64 + index * 365
        facts = sprite_sheet.facts(mask, None)
        draw.text((x, 1310), path, fill="white")
        draw.text((x, 1328), f"{facts['size']}   shades: {facts['colours']}", fill="white")
        sheet.paste(sprite_sheet.enlarge(mask, 256 // mask.width), (x, 1352))
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(SHEET)


def main():
    masks = {}
    rows = []
    differences = 0
    for name, target, colours, reference, left, top in ROWS:
        sprite = texture("item/" + name)
        mask = flat_mask(sprite, colours)
        masks["item/" + target] = mask
        pictures = [sprite] + [tint_body(sprite, mask, ImageColor.getrgb(c)) for c in DYES.values()]
        rendered, expected, changed = compare(pictures, reference, left, top)
        print(name, "17 pictures,", changed, "different pixels")
        differences += changed
        rows.append((name, pictures, rendered, expected, changed))

    glass = texture("block/egg_printer_glass_mask")
    glass.putalpha(glass.getchannel("A").point(lambda a: GLASS_ALPHA if a == 255 else a))
    masks["block/" + GLASS] = glass
    for path, mask in masks.items():
        mask.save(TEXTURES / (path + ".png"))
    for item, mask in (("egg_printer_base", "egg_printer_dye_mask"),
                       ("processor_base", "processor_dye_mask"),
                       ("advanced_generator", "advanced_generator_dye_mask")):
        overlay(item, "dye", mask, texture("block/" + mask))
    overlay("egg_printer_body", "glass", GLASS, glass)
    review(rows, masks)
    if differences:
        sys.exit(f"NEEDS_CONTEXT: {differences} pixels differ from the approved pictures")


if __name__ == "__main__":
    main()
