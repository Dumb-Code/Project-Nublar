"""Draws the Nublar widget sprites of F1.10 Task 13 (agent-made art, D310) on the pixel grid.

Usage, from the repo root (needs Pillow):
    python tools/gui-sprites/make_widget_sprites.py <ProjectNublar-Assets folder>
    python tools/gui-sprites/make_widget_sprites.py <ProjectNublar-Assets folder> --sheet build/playtest/F1.10/art/task-13/sheet.png

The script reads the two style references, takes every colour from them and draws each sprite pixel
by pixel. It writes the PNG files, and a .png.mcmeta with gui.scaling nine_slice for each sprite that
the game stretches, into common/src/main/resources/assets/projectnublar/textures/gui/sprites/ and
nowhere else (widget/ and machine/). With --sheet it also writes a 4x contact sheet: every sprite
beside the style references, the sprites at their real sizes on the Sequencer screen colours, and
the same row in grey so a judge can check that no state differs by colour only (D354).

Style references:
  - <assets>/assets/guis/sequencer/buttons_loading_bars.png: the slanted cyan and dark-blue bars.
  - common/src/main/resources/assets/projectnublar/textures/gui/sequencer.png: the screen frame and
    the 45 degree tab trapezoids.

Shape rules (brief): 45 degree cut corners or the tab trapezoid, no round ends. Highlighted and
focused frames get a second, inner border line (a shape cue); a highlighted slider handle gets a
groove and a highlighted scroll thumb gets ribs; a disabled button gets a dotted border. The slot
dialog frame is cut from the real pixels of the Sequencer frame. Source sizes, borders and cut sizes
are start values (the plan gives only the 11 x 7 dropdown arrows); they are listed in SPRITES.

Task 14's make_status_sprites.py reuses load_palette, cut_mask, ring and the PNG writer from here.
"""
import argparse
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont, ImageOps

REPO = Path(__file__).resolve().parents[2]
SPRITES_ROOT = REPO / "common/src/main/resources/assets/projectnublar/textures/gui/sprites"
SEQUENCER = REPO / "common/src/main/resources/assets/projectnublar/textures/gui/sequencer.png"
BARS = Path("assets/guis/sequencer/buttons_loading_bars.png")
CLEAR = (0, 0, 0, 0)

# Where each palette colour is read: (file, x, y). "bars" = buttons_loading_bars.png.
PALETTE_SOURCES = {
    "cyan_edge": ("bars", 3, 0),        # outline of the cyan bar and of the trapezoid
    "tab_blue": ("bars", 10, 1),        # fill of the trapezoid
    "dark_edge": ("bars", 4, 12),       # outline of the dark bar
    "cyan": ("bars", 5, 1),             # fill of the cyan bar
    "navy": ("bars", 5, 13),            # fill of the dark bar
    "navy_deep": ("bars", 122, 3),      # fill of the thin dark bar
    "frame_outline": ("sequencer", 2, 0),
    "frame_light": ("sequencer", 2, 1),
    "screen_top": ("sequencer", 10, 6),
    "screen_bottom": ("sequencer", 10, 194),
    "tab_fill": ("sequencer", 100, 206),
}


def load_palette(assets_repo):
    """Every colour the sprites use, read from the two style references."""
    files = {
        "bars": Image.open(Path(assets_repo) / BARS).convert("RGBA"),
        "sequencer": Image.open(SEQUENCER).convert("RGBA"),
    }
    palette = {}
    for name, (file_key, x, y) in PALETTE_SOURCES.items():
        colour = files[file_key].getpixel((x, y))
        if colour[3] != 255:
            sys.exit("Palette pixel %s at %s (%d, %d) is not opaque: the reference changed"
                     % (name, file_key, x, y))
        palette[name] = colour
    return palette


def cut_mask(width, height, top_left=0, top_right=0, bottom_right=0, bottom_left=0):
    """The pixels of a box whose corners are cut at 45 degrees by the given number of pixels."""
    mask = set()
    for y in range(height):
        for x in range(width):
            right = width - 1 - x
            bottom = height - 1 - y
            if x + y < top_left or right + y < top_right:
                continue
            if right + bottom < bottom_right or x + bottom < bottom_left:
                continue
            mask.add((x, y))
    return mask


def ring(mask):
    """The pixels of the mask that touch its outside (4 neighbours): a 1 px outline."""
    return {(x, y) for (x, y) in mask
            if any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))}


def paint(width, height, layers):
    """An image with each (pixels, colour) layer painted in order."""
    image = Image.new("RGBA", (width, height), CLEAR)
    for pixels, colour in layers:
        for pixel in pixels:
            image.putpixel(pixel, colour)
    return image


def framed(width, height, cut, outline, fill, inner=None, dotted=False):
    """A cut-corner box: outline, fill, and an optional second border line inside the outline."""
    mask = cut_mask(width, height, cut, cut, cut, cut)
    edge = ring(mask)
    layers = [(mask, fill)]
    if dotted:
        layers.append(({(x, y) for (x, y) in edge if (x + y) % 2 == 0}, outline))
    else:
        layers.append((edge, outline))
    if inner is not None:
        layers.append((ring(mask - edge), inner))
    return paint(width, height, layers)


def slider_handle(p, highlighted):
    """The 8 x 20 cyan handle; highlighted adds a 2 px groove down its middle."""
    image = framed(8, 20, 2, p["cyan_edge"], p["cyan"])
    if highlighted:
        for y in range(5, 15):
            image.putpixel((3, y), p["tab_blue"])
            image.putpixel((4, y), p["tab_blue"])
    return image


def scroll_bar(p, outline, fill, ribbed):
    """A 4 x 16 bar with the reference's 45 degree ends (cut at the top and bottom right)."""
    mask = cut_mask(4, 16, top_right=3, bottom_right=3)
    edge = ring(mask)
    image = paint(4, 16, [(mask, fill), (edge, outline)])
    if ribbed:
        for y in range(4, 13, 2):
            for x in (1, 2):
                if (x, y) in mask and (x, y) not in edge:
                    image.putpixel((x, y), p["tab_blue"])
    return image


# The 11 x 7 arrows: the 45 degree triangle of vanilla's transferable_list arrows, recoloured.
# o outline, l lit edge, f face, s shaded edge.
ARROW_UP = [
    ".....o.....",
    "....olo....",
    "...olfso...",
    "..olfffso..",
    ".olfffffso.",
    "olsssssssso",
    "ooooooooooo",
]
ARROW_DOWN = [
    "ooooooooooo",
    "ollllllllso",
    ".offfffffo.",
    "..offffso..",
    "...offso...",
    "....oso....",
    ".....o.....",
]


def arrow(p, rows):
    colours = {"o": p["frame_outline"], "l": p["cyan"], "f": p["cyan_edge"], "s": p["tab_blue"]}
    image = Image.new("RGBA", (len(rows[0]), len(rows)), CLEAR)
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), colours[key])
    return image


def warning_tab(p):
    """A 16 x 20 tab for the right outside edge: open on the left, 45 degree cuts on the right."""
    mask = cut_mask(16, 20, top_right=3, bottom_right=3)
    edge = {(x, y) for (x, y) in ring(mask) if x > 0}
    inner = {(x, y) for (x, y) in ring(mask - ring(mask)) if x > 1}
    return paint(16, 20, [(mask, p["tab_blue"]), (inner, p["cyan"]), (edge, p["cyan_edge"])])


def slot_dialog(p):
    """A 16 x 16 frame cut from the real Sequencer frame pixels: corners, edges, plain centre."""
    sequencer = Image.open(SEQUENCER).convert("RGBA")
    image = Image.new("RGBA", (16, 16), p["tab_fill"])
    image.paste(sequencer.crop((0, 0, 4, 4)), (0, 0))
    image.paste(sequencer.crop((347, 0, 351, 4)), (12, 0))
    image.paste(sequencer.crop((0, 195, 4, 199)), (0, 12))
    image.paste(sequencer.crop((347, 195, 351, 199)), (12, 12))
    for i in range(4, 12):
        image.paste(sequencer.crop((20, 0, 21, 4)), (i, 0))
        image.paste(sequencer.crop((20, 195, 21, 199)), (i, 12))
        image.paste(sequencer.crop((0, 20, 4, 21)), (0, i))
        image.paste(sequencer.crop((347, 20, 351, 21)), (12, i))
    return image


def nine(border):
    if isinstance(border, int):
        return {"type": "nine_slice", "border": border}
    left, top, right, bottom = border
    return {"type": "nine_slice", "border": {"left": left, "top": top, "right": right, "bottom": bottom}}


# name -> (drawing, nine-slice border or None). All sizes, borders and cuts are start values.
def build_sprites(p):
    return {
        "widget/slider": (framed(32, 20, 2, p["dark_edge"], p["navy"]), nine(3)),
        "widget/slider_highlighted":
            (framed(32, 20, 2, p["cyan_edge"], p["navy"], inner=p["cyan"]), nine(3)),
        "widget/slider_handle": (slider_handle(p, False), nine(3)),
        "widget/slider_handle_highlighted": (slider_handle(p, True), nine(3)),
        "widget/dropdown_up": (arrow(p, ARROW_UP), None),
        "widget/dropdown_down": (arrow(p, ARROW_DOWN), None),
        "widget/button": (framed(24, 20, 2, p["dark_edge"], p["tab_fill"]), nine(3)),
        "widget/button_highlighted":
            (framed(24, 20, 2, p["cyan_edge"], p["screen_top"], inner=p["cyan"]), nine(3)),
        "widget/button_disabled":
            (framed(24, 20, 2, p["dark_edge"], p["screen_bottom"], dotted=True), nine(3)),
        "widget/scroll_track": (scroll_bar(p, p["dark_edge"], p["navy_deep"], False), nine((1, 3, 1, 3))),
        "widget/scroll_thumb": (scroll_bar(p, p["cyan_edge"], p["cyan"], False), nine((1, 3, 1, 3))),
        "widget/scroll_thumb_highlighted":
            (scroll_bar(p, p["cyan_edge"], p["cyan"], True), nine((1, 3, 1, 3))),
        "widget/text_box": (framed(12, 12, 1, p["dark_edge"], p["navy"]), nine(2)),
        "widget/text_box_focused":
            (framed(12, 12, 1, p["cyan_edge"], p["navy"], inner=p["cyan"]), nine(2)),
        "machine/warning_tab": (warning_tab(p), nine(4)),
        "machine/slot_dialog": (slot_dialog(p), nine(4)),
    }


def write_sprites(sprites):
    root = SPRITES_ROOT.resolve()
    for name, (image, scaling) in sprites.items():
        path = (root / (name + ".png")).resolve()
        if root not in path.parents:
            sys.exit("Refusing to write outside %s: %s" % (root, path))
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
        meta = path.with_name(path.name + ".mcmeta")
        if scaling is not None:
            ordered = {"type": scaling["type"], "width": image.width, "height": image.height,
                       "border": scaling["border"]}
            meta.write_text(json.dumps({"gui": {"scaling": ordered}}, indent=2) + "\n", newline="\n")
        elif meta.exists():
            meta.unlink()
        print("wrote", path.relative_to(REPO))


# ---- contact sheet ----

def nine_slice(image, border, width, height):
    """The sprite drawn at width x height as the game does: corners fixed, edges and centre tiled."""
    if border is None:
        return image.resize((width, height), Image.NEAREST)
    b = border["border"]
    left, top, right, bottom = (b, b, b, b) if isinstance(b, int) else (
        b["left"], b["top"], b["right"], b["bottom"])
    sw, sh = image.size
    out = Image.new("RGBA", (width, height), CLEAR)
    xs = [(0, left, 0, left), (left, sw - right, left, width - right), (sw - right, sw, width - right, width)]
    ys = [(0, top, 0, top), (top, sh - bottom, top, height - bottom), (sh - bottom, sh, height - bottom, height)]
    for sx0, sx1, dx0, dx1 in xs:
        for sy0, sy1, dy0, dy1 in ys:
            piece = image.crop((sx0, sy0, sx1, sy1))
            if piece.width == 0 or piece.height == 0:
                continue
            for ty in range(dy0, dy1, piece.height):
                for tx in range(dx0, dx1, piece.width):
                    part = piece.crop((0, 0, min(piece.width, dx1 - tx), min(piece.height, dy1 - ty)))
                    out.alpha_composite(part, (tx, ty))
    return out


def context_scene(sprites):
    """The sprites at their real GUI sizes on the Sequencer screen (1 GUI px = 1 px). The warning
    tab stands on the screen's right outside edge, over a plain grey world."""
    sequencer = Image.open(SEQUENCER).convert("RGBA")
    scene = Image.new("RGBA", (351 + 60, 199), (70, 74, 70, 255))
    scene.alpha_composite(sequencer.crop((0, 0, 351, 199)), (0, 0))

    def put(name, x, y, w, h):
        image, scaling = sprites[name]
        scene.alpha_composite(nine_slice(image, scaling, w, h), (x, y))

    for i, name in enumerate(("widget/button", "widget/button_highlighted", "widget/button_disabled")):
        put(name, 10 + i * 66, 10, 60, 20)
    for i, (track, handle) in enumerate((("widget/slider", "widget/slider_handle"),
                                         ("widget/slider_highlighted", "widget/slider_handle_highlighted"))):
        put(track, 10 + i * 130, 40, 120, 20)
        put(handle, 10 + i * 130 + 34, 40, 8, 20)
    for i, name in enumerate(("widget/text_box", "widget/text_box_focused")):
        put(name, 10 + i * 50, 70, 42, 12)
    put("widget/text_box", 120, 68, 80, 18)
    put("widget/dropdown_down", 120 + 80 - 14, 69, 11, 7)
    put("widget/text_box", 210, 68, 80, 18)
    put("widget/dropdown_up", 210 + 80 - 14, 69, 11, 7)
    for i, thumb in enumerate(("widget/scroll_thumb", "widget/scroll_thumb_highlighted")):
        put("widget/scroll_track", 20 + i * 20, 100, 4, 70)
        put(thumb, 20 + i * 20, 110, 4, 24)
    put("machine/warning_tab", 351, 20, 56, 20)
    put("machine/slot_dialog", 80, 100, 110, 50)
    put("widget/slider", 200, 130, 90, 20)
    put("widget/slider_handle", 230, 130, 8, 20)
    return scene


def make_sheet(sprites, assets_repo, out_path):
    scale = 4
    font = ImageFont.load_default()
    bars = Image.open(Path(assets_repo) / BARS).convert("RGBA")
    frame = Image.open(SEQUENCER).convert("RGBA").crop((0, 0, 40, 30))
    tabs = Image.open(SEQUENCER).convert("RGBA").crop((88, 200, 178, 216))
    scene = context_scene(sprites)
    grey = ImageOps.grayscale(scene.convert("RGB")).convert("RGBA")

    cells = []
    for name, (image, scaling) in sprites.items():
        cells.append((name.split("/")[1], image.resize((image.width * scale, image.height * scale), Image.NEAREST)))
    references = [("ref: buttons_loading_bars.png", bars), ("ref: sequencer.png frame corner", frame),
                  ("ref: sequencer.png tab trapezoids", tabs)]

    pad, label_h = 12, 16
    row_w = 1500
    # sprite grid
    x = y = pad
    row_h = 0
    placements = []
    for label, image in cells:
        if x + image.width + pad > row_w:
            x = pad
            y += row_h + label_h + pad
            row_h = 0
        placements.append((label, image, x, y))
        x += max(image.width, 130) + pad
        row_h = max(row_h, image.height)
    y += row_h + label_h + pad * 2
    ref_y = y
    ref_images = [(label, image.resize((image.width * scale, image.height * scale), Image.NEAREST))
                  for label, image in references]
    ref_h = max(image.height for _, image in ref_images)
    scene_y = ref_y + ref_h + label_h + pad * 2
    big_scene = scene.resize((scene.width * scale, scene.height * scale), Image.NEAREST)
    big_grey = grey.resize((grey.width * scale, grey.height * scale), Image.NEAREST)
    total_w = max(row_w, big_scene.width + pad * 2, sum(i.width + pad for _, i in ref_images) + pad)
    total_h = scene_y + label_h + big_scene.height + pad + label_h + big_grey.height + pad

    sheet = Image.new("RGBA", (total_w, total_h), (40, 40, 44, 255))
    draw = ImageDraw.Draw(sheet)
    for label, image, px, py in placements:
        back = Image.new("RGBA", image.size, (92, 92, 92, 255))
        for cy in range(0, image.height, scale * 2):
            for cx in range(0, image.width, scale * 2):
                if (cx // (scale * 2) + cy // (scale * 2)) % 2:
                    back.paste((124, 124, 124, 255), (cx, cy, cx + scale * 2, cy + scale * 2))
        back.alpha_composite(image)
        sheet.alpha_composite(back, (px, py + label_h))
        draw.text((px, py), "%s %dx%d" % (label, image.width // scale, image.height // scale),
                  fill=(230, 230, 230, 255), font=font)
    rx = pad
    for label, image in ref_images:
        draw.text((rx, ref_y), label, fill=(230, 230, 230, 255), font=font)
        sheet.alpha_composite(image, (rx, ref_y + label_h))
        rx += image.width + pad
    draw.text((pad, scene_y), "In context, 4x: real use sizes on sequencer.png (buttons 60x20, sliders 120x20, "
              "text boxes, dropdown boxes, scroll bars, warning tab, slot dialog)",
              fill=(230, 230, 230, 255), font=font)
    sheet.alpha_composite(big_scene, (pad, scene_y + label_h))
    grey_y = scene_y + label_h + big_scene.height + pad
    draw.text((pad, grey_y), "Same scene in grey: each state must still read without colour (D354)",
              fill=(230, 230, 230, 255), font=font)
    sheet.alpha_composite(big_grey, (pad, grey_y + label_h))
    out_path = Path(out_path)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path)
    print("wrote", out_path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("assets_repo", help="the ProjectNublar-Assets checkout")
    parser.add_argument("--sheet", help="also write a 4x contact sheet to this path")
    args = parser.parse_args()
    palette = load_palette(args.assets_repo)
    sprites = build_sprites(palette)
    write_sprites(sprites)
    if args.sheet:
        make_sheet(sprites, args.assets_repo, args.sheet)


if __name__ == "__main__":
    main()
