"""Recolour the D590 syringe fills with Pillow.

Run python tools/item-sprites/make_syringe_fills.py from the repository root.
Add --sheet to also write the Task 2 comparison sheet.
Use --dino-embryo to write only the dinosaur-embryo syringe and its species icons (D916, D917).
"""

import argparse
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw


ITEM = Path("common/src/main/resources/assets/projectnublar/textures/item")
MOCKUPS = Path("docs/mockups")
SHEET = Path("build/playtest/f1.4c/art/task-2/sheet.png")
SIZE = 16
FILL_COUNT = 12

# Red source to blue, Glow Squid blue and pale yellow in the approved mock-ups.
SHADES = {
    "#962C1C": ("#4A90B8", "#6EC8F0", "#DECE78"),
    "#75140B": ("#39708F", "#559CBB", "#ADA05D"),
    "#530001": ("#284F65", "#3C6E84", "#7A7142"),
    "#3E0812": ("#1E3B4C", "#2D5263", "#5B5531"),
}

APPROVED_DINO_EMBRYO = MOCKUPS / "2026-12-17-dino-embryo-syringe-sprite.png"

# Embryo Syringe fill to the pale yellow of the approved dinosaur-embryo syringe.
DINO_EMBRYO_SHADES = {
    (150, 52, 85, 255): (236, 210, 76, 255),
    (201, 93, 121, 255): (248, 234, 128, 255),
    (76, 28, 61, 255): (208, 172, 44, 255),
    (239, 160, 160, 255): (255, 251, 214, 255),
}

# The first opaque column of each test tube icon, which is how far it moves left.
ICON_SHIFTS = {
    "tyrannosaurus_rex": 7,
    "triceratops": 8,
    "brachiosaurus": 9,
    "dilophosaurus": 6,
}


def make_dino_embryo(embryo, approved):
    """Return the recoloured Embryo Syringe; stop when it differs from the approved sprite."""
    sprite = embryo.copy()
    changed = 0
    for y in range(SIZE):
        for x in range(SIZE):
            colour = DINO_EMBRYO_SHADES.get(embryo.getpixel((x, y)))
            if colour is not None:
                sprite.putpixel((x, y), colour)
                changed += 1
    if changed != FILL_COUNT:
        raise ValueError(f"Expected {FILL_COUNT} fill pixels, changed {changed}")
    if sprite.size != approved.size or sprite.tobytes() != approved.tobytes():
        raise ValueError(f"The sprite differs from {APPROVED_DINO_EMBRYO}")
    return sprite


def move_icon(species, icon):
    """Return the icon moved left until its first opaque column is x 0."""
    first = icon.getchannel("A").getbbox()[0]
    if first != ICON_SHIFTS[species]:
        raise ValueError(f"Expected {species} to start at {ICON_SHIFTS[species]}, found {first}")
    moved = Image.new("RGBA", icon.size)
    moved.paste(icon.crop((first, 0, SIZE, SIZE)), (0, 0))
    return moved


def write_dino_embryo():
    embryo = Image.open(ITEM / "syringe_embryo.png").convert("RGBA")
    approved = Image.open(APPROVED_DINO_EMBRYO).convert("RGBA")
    sprites = {"syringe_dino_embryo.png": make_dino_embryo(embryo, approved)}
    for species in ICON_SHIFTS:
        icon = Image.open(ITEM / "dino_overlay" / f"{species}.png").convert("RGBA")
        sprites[f"syringe_dino_overlay/{species}.png"] = move_icon(species, icon)
    (ITEM / "syringe_dino_overlay").mkdir(exist_ok=True)
    for name, sprite in sprites.items():
        sprite.save(ITEM / name)
        print(name)


def make_fills(empty, red):
    if empty.size != (SIZE, SIZE) or red.size != (SIZE, SIZE):
        raise ValueError(f"Expected 16x16 syringes, got {empty.size} and {red.size}")

    fill = [
        (x, y)
        for y in range(SIZE)
        for x in range(SIZE)
        if red.getpixel((x, y))[3] == 255 and empty.getpixel((x, y))[3] == 0
    ]
    if len(fill) != FILL_COUNT:
        raise ValueError(f"Expected {FILL_COUNT} fill pixels, found {len(fill)}")

    blue, glow, yellow = red.copy(), red.copy(), red.copy()
    layer = Image.new("RGBA", red.size)
    for position in fill:
        source = "#%02X%02X%02X" % red.getpixel(position)[:3]
        if source not in SHADES:
            raise ValueError(f"Unexpected fill colour {source} at {position}")
        for sprite, colour in zip((blue, glow, yellow), SHADES[source], strict=True):
            sprite.putpixel(position, ImageColor.getcolor(colour, "RGBA"))
        layer.putpixel(position, glow.getpixel(position))

    return {
        "syringe_blood_blue.png": blue,
        "syringe_blood_glow.png": glow,
        "syringe_blood_yellow.png": yellow,
        "syringe_fill_glow.png": layer,
    }


def write_sheet(sprites, red):
    # Keep the originals at native size and match their 12x previews on slot grey.
    blood = Image.open(MOCKUPS / "2026-12-12-syringe-blood-colours.png")
    insect = Image.open(MOCKUPS / "2026-12-12-syringe-insect-fill.png")
    side = SIZE * 12
    margin = 20
    column = side + 2 * margin
    sheet = Image.new(
        "RGB", (blood.width + 2 * column, blood.height + insect.height), blood.getpixel((0, 0))[:3]
    )
    sheet.paste(blood, (0, 0))
    sheet.paste(insect, (0, blood.height))
    draw = ImageDraw.Draw(sheet)
    draw.text((blood.width + margin, margin), "Generated sprites at 12x", fill="white", font_size=16)
    for index, (name, sprite) in enumerate(sprites.items()):
        x = blood.width + margin + (index % 2) * column
        y = 60 if index < 2 else blood.height + 50
        preview = sprite.resize((side, side), Image.Resampling.NEAREST)
        sheet.paste("#8B8B8B", (x, y, x + side, y + side))
        sheet.paste(preview, (x, y), preview)
        draw.text((x, y + side + 12), name, fill="white", font_size=14)

    # Inventory context at GUI scales 1 to 4 (style guide sections 2 and 11.6).
    items = [red, sprites["syringe_blood_blue.png"], sprites["syringe_blood_glow.png"],
             sprites["syringe_blood_yellow.png"]]
    row = Image.new("RGB", (18 * len(items), 18), "white")
    for index, item in enumerate(items):
        x = index * 18
        row.paste("#373737", (x, 0, x + 17, 17))
        row.paste("#8B8B8B", (x + 1, 1, x + 17, 17))
        row.paste(item, (x + 1, 1), item)
    x, y = insect.width + margin, blood.height + 50
    draw.text((x, blood.height + margin), "Inventory scales 1 to 4", fill="white", font_size=16)
    for scale in range(1, 5):
        sheet.paste(row.resize((row.width * scale, row.height * scale), Image.Resampling.NEAREST),
                    (x, y))
        y += row.height * scale + 12
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(SHEET)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    output = parser.add_mutually_exclusive_group()
    output.add_argument("--sheet", action="store_true", help=f"also write {SHEET}")
    output.add_argument("--dino-embryo", action="store_true",
                        help="write only the dinosaur-embryo syringe and its icons")
    args = parser.parse_args()
    if args.dino_embryo:
        write_dino_embryo()
        return
    empty = Image.open(ITEM / "syringe.png").convert("RGBA")
    red = Image.open(ITEM / "syringe_blood.png").convert("RGBA")
    sprites = make_fills(empty, red)
    for name, sprite in sprites.items():
        sprite.save(ITEM / name)
    if args.sheet:
        write_sheet(sprites, red)


if __name__ == "__main__":
    main()
