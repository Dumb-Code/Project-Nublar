"""Build the item masks and item overlays of the painted parts of the lab machines, and the item
masks of the vehicle parts. Check the lead's 51 pictures.

Run python -B tools/machine-looks/make_item_dye.py from the repository root. The overlays of the
Advanced Generator's parts are made by make_generator_parts.py.

The lead approved the pictures of ROWS. The masks of CUTS, VEHICLES and FRONTS and the overlays of the parts
other than the bases are placeholders for the artist's check.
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
GEOMETRY = ASSETS / "geckolib/models/block"
SHELL = "51484a 43383c 5b5556 2b2126 181016"  # the paint of the Incubator in its item pictures

# Sprite, mask, selected colours, approved sheet and top left of its first 80 px cell.
ROWS = (
    ("sequencer", "sequencer_base_dye_mask", "41bbd7", "item-pictures", 3, 68),
    ("incubator", "incubator_base_dye_mask", SHELL, "item-pictures", 3, 410),
    ("incubator_lid", "incubator_lid_glass_mask", "c2dce1 ffffff a3a2b6 bbbbc4 828196",
     "incubator-lid", 8, 182),
)
# Sprite, mask, selected colours and the sprite's rows with paint. The machine's own dye mask says
# which: the lamp cap of the lid without the rim, the arm base without the black joint on its top.
CUTS = (
    ("incubator_lid", "incubator_lid_dye_mask", SHELL, range(1, 6)),
    ("incubator_arm_base", "incubator_arm_base_dye_mask", SHELL, range(7, 16)),
)
# Sprite of a vehicle part, mask, and the colours of its paint as on the vehicle's own dye masks: the
# sand panels of the Jeep, the blue-grey steel of the truck without its outline, the whole cushions,
# the red rim and hub of the wheel. A door has the paint of its vehicle, the Jeep's also in the shade;
# the red of its mirror belongs to the stripes.
VEHICLES = (
    ("jeep_body", "jeep_body_dye_mask", "b5a688 d3c6a9"),
    ("truck_chassis", "truck_chassis_dye_mask", "536970 3f5056 2c393e"),
    ("vehicle_seats", "vehicle_seats_dye_mask", "1e635c 1a5952 154f48 103f3a"),
    ("vehicle_wheel", "vehicle_wheel_dye_mask", "bc3735 9e2523 761311"),
    ("jeep_door", "jeep_door_dye_mask", "d3c6a9 b5a688 978567"),
    ("truck_door", "truck_door_dye_mask", "536970 3f5056 2c393e"),
)
# Sprites that show no paint, the machine and the bone whose front has it.
FRONTS = (
    ("sequencer_door", "sequencer_door_dye_mask", "sequencer", "Door"),
    ("sequencer_computer", "sequencer_computer_dye_mask", "sequencer", "computer"),
)
# Item model, its dye mask.
OVERLAYS = (
    ("egg_printer_base", "egg_printer_dye_mask"),
    ("egg_printer_body", "egg_printer_dye_mask"),
    ("processor_base", "processor_dye_mask"),
    ("processor_body", "processor_dye_mask"),
    ("processor_lid", "processor_dye_mask"),
)


def texture(path):
    with Image.open(TEXTURES / (path + ".png")) as image:
        return image.convert("RGBA")


def save(path, image):
    """Leave a file with the same pixels as it is: Pillow versions pack the same picture apart."""
    if not (TEXTURES / (path + ".png")).exists() or texture(path).tobytes() != image.tobytes():
        image.save(TEXTURES / (path + ".png"), optimize=True)
        print(path, "written")


def flat_mask(sprite, colours, rows=range(16)):
    selected = {ImageColor.getrgb("#" + colour) + (255,) for colour in colours.split()}
    pixels = [(x, y) for y in rows for x in range(16) if sprite.getpixel((x, y)) in selected]
    return dye_mask(sprite, pixels)


def front(machine, bone):
    """The dye mask on the north face of the one cube of a bone that has paint there."""
    geometry = json.loads((GEOMETRY / f"{machine}.geo.json").read_text(encoding="utf-8"))
    mask = texture(f"block/{machine}_dye_mask")
    faces = []
    for entry in geometry["minecraft:geometry"][0]["bones"]:
        for cube in entry.get("cubes", []) if entry["name"] == bone else []:
            u, v = cube["uv"]["north"]["uv"]
            width, height = cube["uv"]["north"]["uv_size"]
            face = mask.crop((u, v, u + width, v + height))
            if face.getbbox():
                faces.append(face)
    if len(faces) != 1:
        raise ValueError(f"{len(faces)} painted fronts on the {bone} of the {machine}")
    return faces[0]


def front_mask(sprite, paint):
    """Lay the painted pixels of a front onto the solid pixels of the smaller sprite."""
    left, top, right, bottom = sprite.getchannel("A").getbbox()
    greys = {}
    for y in range(paint.height):
        for x in range(paint.width):
            grey, _, _, alpha = paint.getpixel((x, y))
            column = left + int((x + 0.5) * (right - left) / paint.width)
            row = top + int((y + 0.5) * (bottom - top) / paint.height)
            # The sprite's upper edge is not straight: the paint follows it.
            while row < bottom and not sprite.getpixel((column, row))[3]:
                row += 1
            if alpha and row < bottom:
                greys.setdefault((column, row), []).append(grey)
    result = Image.new("RGBA", sprite.size)
    for place, values in greys.items():
        grey = round(sum(values) / len(values))
        result.putpixel(place, (grey, grey, grey, 255))
    return result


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
    review(rows, masks)
    for name, target, colours, painted in CUTS:
        masks["item/" + target] = flat_mask(texture("item/" + name), colours, painted)
    for name, target, colours in VEHICLES:
        masks["item/" + target] = flat_mask(texture("item/" + name), colours)
    for name, target, machine, bone in FRONTS:
        masks["item/" + target] = front_mask(texture("item/" + name), front(machine, bone))
    for path, mask in masks.items():
        save(path, mask)
    for item, mask in OVERLAYS:
        overlay(item, "dye", mask, texture("block/" + mask))
    overlay("egg_printer_body", "glass", GLASS, glass)
    if differences:
        sys.exit(f"NEEDS_CONTEXT: {differences} pixels differ from the approved pictures")


if __name__ == "__main__":
    main()
