"""One labelled sheet of small sprites for a model judge, with measured facts for each sprite.

Usage:
    python tools/art-check/sprite_sheet.py <out.png> <sprite.png>[=<reference.png>] ...

Each sprite is drawn enlarged with nearest-neighbour scaling, so every pixel stays a square, on a
checker background that shows transparency. A reference (the source art, or the approved look)
is drawn beside its sprite. Under each sprite the sheet prints what was measured: size, colour
count, share of half-transparent pixels and, with a reference, the share of pixels that differ.
The same facts go to standard output as JSON.

The facts are measurements, not verdicts. A vision model reads a 16 x 16 image badly, and a
judge that sees numbers and a reference finds more real faults than one that sees a bare sprite.
"""

import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

MIN_SIDE = 200   # a sprite is enlarged until its short side is at least this many pixels
PAD = 12
TEXT_H = 44
CHECKER = ((92, 92, 92, 255), (124, 124, 124, 255))


def facts(sprite, reference):
    """Measured properties of one sprite, and its difference from the reference if there is one."""
    pixels = list(sprite.getdata())
    total = len(pixels) or 1
    opaque = [p for p in pixels if p[3] > 0]
    out = {
        "size": "%dx%d" % sprite.size,
        "colours": len({p[:3] for p in opaque}),
        "half_transparent_percent": round(100 * sum(1 for p in pixels if 0 < p[3] < 255) / total, 1),
        "empty_percent": round(100 * (total - len(opaque)) / total, 1),
    }
    if reference is not None:
        if reference.size == sprite.size:
            changed = sum(1 for a, b in zip(pixels, reference.getdata()) if a != b)
            out["differs_from_reference_percent"] = round(100 * changed / total, 1)
        else:
            out["reference_size"] = "%dx%d" % reference.size
    return out


def enlarge(image, scale):
    """The image on a checker background, enlarged with square pixels."""
    width, height = image.size
    back = Image.new("RGBA", image.size)
    back.putdata([CHECKER[(x // 2 + y // 2) % 2] for y in range(height) for x in range(width)])
    back.alpha_composite(image)
    return back.resize((width * scale, height * scale), Image.NEAREST)


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    out_path = sys.argv[1]
    font = ImageFont.load_default()
    cells, report = [], {}
    for index, arg in enumerate(sys.argv[2:], start=1):
        sprite_path, _, reference_path = arg.partition("=")
        sprite = Image.open(sprite_path).convert("RGBA")
        reference = Image.open(reference_path).convert("RGBA") if reference_path else None
        measured = facts(sprite, reference)
        report[sprite_path] = measured
        scale = max(1, math.ceil(MIN_SIDE / min(sprite.size)))
        pictures = [enlarge(sprite, scale)]
        if reference is not None:
            ref_scale = max(1, math.ceil(MIN_SIDE / min(reference.size)))
            pictures.append(enlarge(reference, ref_scale))
        label = "Image %d: %s" % (index, os.path.basename(sprite_path))
        if reference is not None:
            label += "   (right: reference %s)" % os.path.basename(reference_path)
        line = ", ".join("%s %s" % (key.replace("_", " "), value) for key, value in measured.items())
        cells.append((pictures, label, line))

    width = max(sum(p.width for p in pictures) + PAD * (len(pictures) + 1)
                for pictures, _, _ in cells)
    width = max(width, 640)
    height = sum(max(p.height for p in pictures) + TEXT_H + PAD for pictures, _, _ in cells) + PAD
    sheet = Image.new("RGBA", (width, height), (32, 32, 32, 255))
    draw = ImageDraw.Draw(sheet)
    y = PAD
    for pictures, label, line in cells:
        x = PAD
        for picture in pictures:
            sheet.paste(picture, (x, y))
            x += picture.width + PAD
        y += max(p.height for p in pictures) + 4
        draw.text((PAD, y), label, fill=(255, 255, 255, 255), font=font)
        draw.text((PAD, y + 16), line, fill=(200, 200, 200, 255), font=font)
        y += TEXT_H - 4 + PAD
    sheet.save(out_path)
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
