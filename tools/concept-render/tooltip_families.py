"""Mock-up: a coloured tooltip per item family (F1.4b, lead feedback 2026-12-12).

Draws each tooltip the way vanilla 26.2 does (TooltipRenderUtil: the background and the frame sprite,
nine-slice, 3 px padding and 9 px margin around the text), with the vanilla font from the client jar
and the mod's real item sprites. Only the frame and background colours and the name colour are new.

Usage: python tooltip_families.py <assets root of the mod> <out.png>
        [--jar ~/.gradle/caches/fabric-loom/26.2/minecraft-client.jar]
"""
import argparse
import io
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

SCALE = 4

# family: (colour, sample sprite under textures/, name line, grey lines, items covered)
FAMILIES = [
    ("Fossils", (0xE6, 0xDC, 0xC3), "item/fossil_pouch.png", "Fossil Pouch", [],
     "fossils, fossil ores, Fossil Pouch"),
    ("Amber", (0xFF, 0xA6, 0x2B), "item/amber.png", "Amber", [],
     "Amber, Amber Ores"),
    ("DNA", (0x3F, 0xD9, 0xC9), "item/test_tube_full.png", "Velociraptor Test Tube", ["68% DNA"],
     "test tubes"),
    ("Syringes", (0xE0, 0x47, 0x3C), "item/syringe_blood.png", "Syringe", ["100% Cow DNA"],
     "syringes (empty, DNA, embryo)"),
    ("Eggs", (0x9B, 0xD6, 0x6A), "item/cracked_artificial_egg.png", "Cracked Artificial Egg", [],
     "artificial, cracked, unincubated, incubated eggs"),
    ("Machines", (0x8E, 0xA4, 0xBC), "item/processor_tanks.png", "Fossil Processor Tanks", [],
     "machines, machine parts, Incubator parts, feeder"),
    ("Upgrades", (0xEF, 0x7F, 0xC0), "item/diamond_filter.png", "Diamond Filter", [],
     "filters, tanks, chips, drives, containers, bulbs"),
    ("Power and fences", (0xF5, 0xD7, 0x42), "item/wire_spool.png", "Wire Spool", [],
     "generators, Power Conduit, fence posts, Wire Spool"),
]


# Set B (2026-12-12): name colours kept away from vanilla's rarity name colours (Rarity: COMMON white,
# UNCOMMON yellow, RARE aqua, EPIC light purple) and from the vanilla frame's violet. Same families and
# samples as FAMILIES; the colour is the name colour, and the frame takes the same hue.
SET_B_COLOURS = {
    "Fossils": (0xBF, 0xA2, 0x7A),        # dusty sand, low saturation
    "Amber": (0xFF, 0x96, 0x3A),          # orange
    "DNA": (0x4C, 0xD9, 0x8E),            # mint green
    "Syringes": (0xF0, 0x5A, 0x3C),       # red
    "Eggs": (0xA9, 0xD3, 0x8A),           # pale green, low saturation
    "Machines": (0x8C, 0x9D, 0xB5),       # slate, low saturation
    "Upgrades": (0xE0, 0x50, 0x7C),       # raspberry
    "Power and fences": (0x4F, 0x86, 0xFF),  # electric blue
}

RARITY = [("Common", (0xFF, 0xFF, 0xFF)), ("Uncommon", (0xFF, 0xFF, 0x55)),
          ("Rare", (0x55, 0xFF, 0xFF)), ("Epic", (0xFF, 0x55, 0xFF))]


def hue_sat(rgb):
    import colorsys
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in rgb))
    return h * 360, s


def nearest_rarity(rgb):
    """The rarity name colour nearest to rgb: (name, hue distance in degrees, or None for white)."""
    h, sat = hue_sat(rgb)
    best = None
    for name, col in RARITY[1:]:
        rh, _ = hue_sat(col)
        dist = min(abs(h - rh), 360 - abs(h - rh))
        if best is None or dist < best[1]:
            best = (name, dist)
    return best, sat


class Font:
    """The vanilla bitmap font (ascii.png: 16 x 16 glyphs of 8 x 8)."""

    def __init__(self, sheet):
        self.sheet = sheet.convert("RGBA")
        self.widths = {}
        for code in range(256):
            gx, gy = (code % 16) * 8, (code // 16) * 8
            width = 0
            for x in range(8):
                if any(self.sheet.getpixel((gx + x, gy + y))[3] for y in range(8)):
                    width = x + 1
            self.widths[code] = width

    def advance(self, ch):
        return 4 if ch == " " else self.widths.get(ord(ch), 5) + 1

    def width(self, text):
        return sum(self.advance(c) for c in text) - 1 if text else 0

    def draw(self, img, x, y, text, rgb):
        shadow = tuple(c // 4 for c in rgb)
        for colour, off in ((shadow, 1), (rgb, 0)):
            cx = x
            for ch in text:
                code = ord(ch)
                if ch != " ":
                    glyph = self.sheet.crop(((code % 16) * 8, (code // 16) * 8,
                                             (code % 16) * 8 + 8, (code // 16) * 8 + 8))
                    tinted = Image.new("RGBA", glyph.size, colour + (255,))
                    img.alpha_composite(Image.composite(tinted, Image.new("RGBA", glyph.size), glyph),
                                        (cx + off, y + off))
                cx += self.advance(ch)


def nine_slice(sprite, w, h, border, stretch):
    out = Image.new("RGBA", (w, h))
    sw, sh = sprite.size
    xs = [(0, border, 0, border), (border, sw - border, border, w - border),
          (sw - border, sw, w - border, w)]
    ys = [(0, border, 0, border), (border, sh - border, border, h - border),
          (sh - border, sh, h - border, h)]
    for sx0, sx1, dx0, dx1 in xs:
        for sy0, sy1, dy0, dy1 in ys:
            if dx1 <= dx0 or dy1 <= dy0:
                continue
            piece = sprite.crop((sx0, sy0, sx1, sy1))
            if stretch or (sx1 - sx0, sy1 - sy0) == (dx1 - dx0, dy1 - dy0):
                out.alpha_composite(piece.resize((dx1 - dx0, dy1 - dy0), Image.NEAREST), (dx0, dy0))
            else:  # tile
                for ty in range(dy0, dy1, sy1 - sy0):
                    for tx in range(dx0, dx1, sx1 - sx0):
                        part = piece.crop((0, 0, min(sx1 - sx0, dx1 - tx), min(sy1 - sy0, dy1 - ty)))
                        out.alpha_composite(part, (tx, ty))
    return out


def recolour_frame(frame, rgb):
    """The vanilla frame keeps its shape and its top-to-bottom shading; only the hue changes."""
    out = frame.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a:
                light = max(r, g, b) / 255  # vanilla: bright violet at the top, dark at the bottom
                px[x, y] = tuple(int(c * light) for c in rgb) + (a,)
    return out


def recolour_background(bg, rgb, share=0.11):
    """Vanilla keeps its alpha; the near-black violet becomes a near-black shade of the family colour."""
    out = bg.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a:
                base = min(r, g, b)
                px[x, y] = tuple(int(base + c * share) for c in rgb) + (a,)
    return out


def lighter(rgb, k=0.35):
    return tuple(int(c + (255 - c) * k) for c in rgb)


def tooltip(font, bg, frame, name, name_rgb, lines):
    """One tooltip at GUI scale 1, as TooltipRenderUtil lays it out."""
    texts = [name] + lines
    w = max(font.width(t) for t in texts)
    h = 8 + (len(lines) * 10 + 2 if lines else 0)
    pw, ph = w + 3 + 3 + 18, h + 3 + 3 + 18
    img = Image.new("RGBA", (pw, ph))
    img.alpha_composite(nine_slice(bg, pw, ph, 9, False))
    img.alpha_composite(nine_slice(frame, pw, ph, 10, True))
    font.draw(img, 12, 12, name, name_rgb)
    for i, line in enumerate(lines):
        font.draw(img, 12, 12 + 10 + 2 + i * 10, line, (0xAA, 0xAA, 0xAA))
    return img


def slot_with_item(item):
    slot = Image.new("RGBA", (18, 18), (0x8B, 0x8B, 0x8B, 255))
    d = ImageDraw.Draw(slot)
    d.line([(0, 0), (17, 0)], fill=(0x37, 0x37, 0x37, 255))
    d.line([(0, 0), (0, 17)], fill=(0x37, 0x37, 0x37, 255))
    d.line([(1, 17), (17, 17)], fill=(255, 255, 255, 255))
    d.line([(17, 1), (17, 17)], fill=(255, 255, 255, 255))
    slot.alpha_composite(item.convert("RGBA").crop((0, 0, 16, 16)), (1, 1))
    return slot


def label_font(size):
    try:
        return ImageFont.truetype("segoeui.ttf", size)
    except OSError:
        return ImageFont.load_default()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("assets")
    ap.add_argument("out")
    ap.add_argument("--set", choices=["a", "b"], default="a")
    ap.add_argument("--jar", default=str(Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"))
    args = ap.parse_args()
    jar = zipfile.ZipFile(args.jar)

    def vanilla(path):
        return Image.open(io.BytesIO(jar.read("assets/minecraft/textures/" + path))).convert("RGBA")

    font = Font(vanilla("font/ascii.png"))
    bg, frame = vanilla("gui/sprites/tooltip/background.png"), vanilla("gui/sprites/tooltip/frame.png")
    textures = Path(args.assets) / "textures"

    cells = []
    sample = FAMILIES[3]
    if args.set == "a":
        cells.append(("Today (vanilla frame, every item)", "same look for every mod item",
                      Image.open(textures / sample[2]),
                      tooltip(font, bg, frame, sample[3], (255, 255, 255), sample[4])))
    else:
        tips = [tooltip(font, bg, frame, name, col, []) for name, col in RARITY]
        stack = Image.new("RGBA", (max(t.width for t in tips), sum(t.height - 14 for t in tips) + 14))
        y = 0
        for t in tips:
            stack.alpha_composite(t, (0, y))
            y += t.height - 14
        cells.append(("Vanilla rarity names (to avoid)", "the name colours vanilla gives by rarity",
                      None, stack))
    for fam, rgb, sprite, name, lines, covers in FAMILIES:
        if args.set == "b":
            rgb = SET_B_COLOURS[fam]
            (rname, dist), sat = nearest_rarity(rgb)
            covers = f"{covers}  |  name #{rgb[0]:02X}{rgb[1]:02X}{rgb[2]:02X}, {dist:.0f}\u00b0 from {rname}"
            name_rgb = rgb
        else:
            name_rgb = lighter(rgb)
        cells.append((fam, covers, Image.open(textures / sprite),
                      tooltip(font, recolour_background(bg, rgb), recolour_frame(frame, rgb),
                              name, name_rgb, lines)))

    cols, cell_w, cell_h = 3, 760, 500
    sheet = Image.new("RGBA", (cols * cell_w + 40, ((len(cells) + cols - 1) // cols) * cell_h + 90),
                      (0x2B, 0x2F, 0x36, 255))
    d = ImageDraw.Draw(sheet)
    head = ("Coloured tooltips per item family (mock-up, GUI scale 4; below: scales 1, 2, 3). Frame, background and name "
            "take the family colour; drawn from the vanilla 26.2 sprites and font and the mod's item sprites.")
    if args.set == "b":
        head = ("Set B: name colours away from vanilla's rarity colours (white, yellow, aqua, light purple) and the "
                "vanilla violet frame. GUI scale 4; below: scales 1, 2, 3. Vanilla 26.2 sprites and font, the mod's item sprites.")
    d.text((20, 18), head, font=label_font(20), fill=(223, 231, 238))
    for i, (title, covers, item, tip) in enumerate(cells):
        x0, y0 = 20 + (i % cols) * cell_w, 70 + (i // cols) * cell_h
        d.text((x0, y0), title, font=label_font(22), fill=(240, 240, 240))
        d.text((x0, y0 + 28), covers, font=label_font(16), fill=(170, 180, 190))
        if item is None:
            scene = tip
        else:
            scene = Image.new("RGBA", (18 + 4 + tip.width, max(18, tip.height)))
            scene.alpha_composite(slot_with_item(item), (0, 6))
            scene.alpha_composite(tip, (22, 0))
        big = scene.resize((scene.width * SCALE, scene.height * SCALE), Image.NEAREST)
        if big.width > cell_w - 20:
            k = (cell_w - 20) / big.width
            big = big.resize((int(big.width * k), int(big.height * k)), Image.NEAREST)
        sheet.alpha_composite(big, (x0, y0 + 56))
        sx, sy, row_h = x0, y0 + 56 + big.height + 12, 0
        for k in ((1, 2, 3) if item is not None else ()):
            small = scene.resize((scene.width * k, scene.height * k), Image.NEAREST)
            if sx > x0 and sx + small.width > x0 + cell_w - 20:  # wrap, never into the next column
                sx, sy, row_h = x0, sy + row_h + 8, 0
            sheet.alpha_composite(small, (sx, sy))
            sx, row_h = sx + small.width + 16, max(row_h, small.height)
    sheet.convert("RGB").save(args.out)
    print(args.out)


if __name__ == "__main__":
    main()
