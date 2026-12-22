"""Build the 17 look textures of the Incubator from its block texture and its geometry.

Run from the repository root:
    python tools/machine-looks/make_incubator_looks.py
    python tools/machine-looks/make_incubator_looks.py --sheet build/concept/f1.8/looks/

The first form writes the textures next to incubator.png. The second form also draws the check
sheets and prints how far the screen's colour is from the dyed arm base (OKLab).
"""
import argparse
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor

from dye_looks import DYES, dye_mask, dye_sheet, shade_overlay, tint_body
from make_printer_looks import (ASSETS, MIN_LIT_DISTANCE, block, coverage, grid, mean_oklab,
                                pixels, project, unlit)
from make_processor_looks import BLOCK, BODY_FACTOR, ROOT

GEO = ASSETS / "geckolib/models/block/incubator.geo.json"
MOCKUPS = ROOT / "docs/mockups"

# The light map, as inclusive UV bounds. Nothing else of the texture is a light.
SCREEN = (5, 81, 9, 86)
LAMP = (70, 71, 79, 80)
# Placeholder colours of the four bulb tiers (D280).
LAMPS = {"base": "#FFF4D6", "warm": "#FFD84A", "warmer": "#FF9A2E", "hot": "#FF5A1F"}
SHADE, SHADE_COLOUR, SHADE_DYE = "royal_blue", "#10449E", "light_blue"

LOWER_DOME, UPPER_DOME, CAP = 0, 1, 2  # cubes of the bone "cover"
VENT_SLOTS = {(0x18, 0x1A, 0x1C), (0x26, 0x2A, 0x2C)}  # the black slots of the arm base
# The tint alpha of the Incubator's dyed glass: one layer at 115 comes closest to the approved
# picture over all 16 dyes. The other machines use MachineDye.GLASS_ALPHA (77).
GLASS_ALPHA = 115
# The glints of dyed glass draw over the tint, in the dye's colour mixed with this share of white.
# A smaller share makes a glint darker than the tint in front of a white egg.
GLINT_WHITE = 0.94
GLINT_ALPHA = 105


def area(bounds):
    left, top, right, bottom = bounds
    return {(x, y) for x in range(left, right + 1) for y in range(top, bottom + 1)}


def keep(texture, points):
    """The texture on the points, clear elsewhere."""
    image = Image.new("RGBA", texture.size)
    for point in points:
        image.putpixel(point, texture.getpixel(point))
    return image


def glass_pixels(texture, cover):
    """The see-through pixels of the dome that a line of sight passes once."""
    see_through = {(x, y) for x in range(texture.width) for y in range(texture.height)
                   if 0 < texture.getpixel((x, y))[3] < 255}
    lower, upper = (block.face_uvs(cover[index]) for index in (LOWER_DOME, UPPER_DOME))
    left, top, right, bottom = bounds(pixels(lower["up"]))
    under_upper = area((left + 1, top + 1, right - 1, bottom - 1))
    left_out = pixels(lower["down"]) | pixels(upper["down"]) | under_upper
    return (see_through & coverage(cover[:CAP])) - left_out


def bounds(points):
    xs, ys = zip(*points)
    return min(xs), min(ys), max(xs), max(ys)


def glint_pixels(texture, points):
    """The painted glints: the glass pixels that are more solid than the plain glass."""
    plain = min(texture.getpixel(point)[3] for point in points)
    return {point for point in points if texture.getpixel(point)[3] > plain}


def white(texture, points, alpha=None):
    """White on the points, so a dye shows at its full brightness. Keeps the painted alpha,
    unless one alpha is given."""
    image = Image.new("RGBA", texture.size)
    for point in points:
        image.putpixel(point, (255, 255, 255, alpha or texture.getpixel(point)[3]))
    return image


def glint_colour(dye):
    """The dye's colour mixed with white, rounded per channel."""
    return tuple(int(c + (255 - c) * GLINT_WHITE + 0.5) for c in dye)


def shell_pixels(texture, bones):
    """The pale paint of the pedestal, the arm base and the lamp cap, without the black vent
    slots of the arm base and without lights."""
    cap = [face for side, face in block.face_uvs(bones["cover"][CAP]).items() if side != "down"]
    shell = coverage(bones["body"] + bones["arm_base"]).union(*map(pixels, cap))
    paint = {p for p in shell - area(SCREEN)
             if texture.getpixel(p)[3] == 255 and texture.getpixel(p)[:3] not in VENT_SLOTS}
    others = [cube for name, cubes in bones.items() if name not in ("body", "arm_base", "cover")
              for cube in cubes] + bones["cover"][:CAP] + bones["cover"][CAP+1:]
    if paint & (coverage(others) | area(LAMP)):
        raise ValueError("A dyed pixel is also on a part that takes no dye")
    return paint


def recoloured(texture, points, target):
    """Move the points to the mean colour with one common shift, so each keeps its offset. Where
    offsets clip at the edge of sRGB, shift further until the mean is within 2 per channel."""
    goal = np.array(ImageColor.getrgb(target))
    centre = goal.copy()
    while centre.max() < 300:
        image = shade_overlay(texture, points, centre)
        low = goal - np.mean([image.getpixel(p)[:3] for p in points], axis=0) > 2
        if not low.any():
            return image
        centre += low
    raise ValueError(f"Cannot reach {target} by a common shift")


def looks(texture, bones):
    screen, lamp = area(SCREEN), area(LAMP)
    lights = screen | lamp
    opaque = keep(texture, {(x, y) for x in range(texture.width) for y in range(texture.height)
                            if texture.getpixel((x, y))[3] == 255})
    off, dark = opaque.copy(), Image.new("RGBA", texture.size)
    for x in range(texture.width):
        for y in range(texture.height):
            colour = opaque.getpixel((x, y))
            if (x, y) in lights:
                off.putpixel((x, y), unlit(colour))
                dark.putpixel((x, y), unlit(colour))
            else:
                rgb = (int(c * BODY_FACTOR + 0.5) for c in colour[:3])
                dark.putpixel((x, y), (*rgb, colour[3]))

    glass = glass_pixels(texture, bones["cover"])
    lit = recoloured(texture, screen, SHADE_COLOUR)
    dim = Image.new("RGBA", texture.size)
    for point in screen:
        dim.putpixel(point, unlit(lit.getpixel(point)))
    images = {"opaque": opaque, "glass": keep(texture, glass),
              "glass_glint": white(texture, glint_pixels(texture, glass)),
              "dark": dark, "lights_off": off,
              "dye_mask": dye_mask(texture, shell_pixels(texture, bones)),
              "glass_mask": white(texture, glass, 255),
              f"shade_{SHADE}": lit, f"shade_{SHADE}_dark": dim}
    for name, colour in LAMPS.items():
        glow = Image.alpha_composite(keep(texture, screen), recoloured(texture, lamp, colour))
        images[f"glow_{name}"] = glow
        images[f"glow_{name}_{SHADE}"] = Image.alpha_composite(glow, lit)
    return images


# The check sheets. The eggs sit beside the machine's texture on one wide canvas, so one call of
# project() draws both.
EGG_TEXTURE = 64
EGGS = {"normal": ((128, 0), (13, -4), 8), "round": ((128, 64), (16.5, 2.5), -6),
        "tyrannosaurus": ((192, 0), (20, -3.5), -10)}  # texture place, nest x and z, lean
EGG_SCALE = 0.5
TRAY_TOP = 19


def egg_cubes(canvas):
    cubes = []
    for kind, (place, (x, z), lean) in EGGS.items():
        model = json.loads((ASSETS / f"models/egg/{kind}.json").read_bytes())
        shell = model["textures"]["texture"].split(":")[1]
        canvas.paste(Image.open(ASSETS / f"textures/{shell}.png").convert("RGBA"), place)
        for part in model["elements"]:
            low, high = np.array(part["from"]), np.array(part["to"])
            faces = {}
            for side, face in part["faces"].items():
                uv = np.array(face["uv"]) * EGG_TEXTURE / 16
                faces[side] = {"uv": (uv[:2] + place).tolist(),
                               "uv_size": (uv[2:] - uv[:2]).tolist()}
            cubes.append({"origin": ((low - [8, 0, 8]) * EGG_SCALE + [x, TRAY_TOP, z]).tolist(),
                          "size": ((high - low) * EGG_SCALE).tolist(),
                          "pivot": [x, TRAY_TOP, z], "rotation": [0, 0, lean], "uv": faces})
    return cubes


def wide(image, canvas=None):
    result = canvas.copy() if canvas else Image.new("RGBA", (256, 128))
    result.paste(image, (0, 0))
    return np.asarray(result)


def machine_view(bones, images, yaw, pitch, eggs=False, size=(330, 310)):
    """Cache one view: the solid model first, then each front face of the glass over it."""
    canvas = Image.new("RGBA", (256, 128))
    cubes = [cube for parts in bones.values() for cube in parts]
    if eggs:
        cubes += egg_cubes(canvas)
    shape = size[1], size[0]
    depth, shading = np.full(shape, -np.inf), np.ones(shape)
    coords = np.zeros((*shape, 2), dtype=int)
    solid, clear = wide(images["opaque"], canvas), wide(images["glass"])
    mask, glint = wide(images["glass_mask"]), wide(images["glass_glint"])
    panes = []
    for _, _, pos, z, uv, shade in project(cubes, size, yaw, pitch):
        front = (solid[uv][:, 3] > 0) & (z > depth[pos])
        dest = tuple(axis[front] for axis in pos)
        depth[dest], shading[dest] = z[front], shade
        coords[dest] = np.stack(uv, axis=1)[front]
        glass = clear[uv][:, 3] > 0
        if glass.any():
            panes.append((z.mean(), tuple(a[glass] for a in pos), z[glass],
                          tuple(a[glass] for a in uv), shade))
    panes.sort(key=lambda pane: pane[0])
    visible = np.isfinite(depth)
    samples = tuple(coords[visible].T)

    def render(body, glow=None, tint=None):
        result = np.full((*shape, 3), (150, 158, 166), dtype=float)
        colour = wide(body, canvas)[samples][:, :3] * shading[visible, None]
        if glow is not None:
            lights = wide(glow)[samples]
            colour = np.where(lights[:, 3:] > 0, lights[:, :3], colour)
        result[visible] = colour
        # The glass passes of the game: the machine's own glass, or the tint and then the glints.
        passes = [(clear, (255, 255, 255), 1)] if tint is None else [
            (mask, tint, GLASS_ALPHA / 255), (glint, glint_colour(tint), GLINT_ALPHA / 255)]
        for picture, colour, opacity in passes:
            for _, pos, z, uv, shade in panes:
                front = z > depth[pos]
                dest = tuple(axis[front] for axis in pos)
                source = picture[tuple(axis[front] for axis in uv)]
                paint = source[:, :3] * shade * np.array(colour) / 255
                result[dest] += (paint - result[dest]) * (source[:, 3:] / 255 * opacity)
        return Image.fromarray(np.rint(result).astype(np.uint8))
    return render


def dyed_bodies(images, bones):
    """The housing texture and the glow of each body dye, lit and unlit, with the readings."""
    mask = images["dye_mask"]
    arm_base = {p for p in coverage(bones["arm_base"]) if mask.getpixel(p)[3]}
    dyed, close = {}, []
    print(f"OKLab distance of the screen to the dyed arm base (lit minimum {MIN_LIT_DISTANCE:.2f})")
    for dye, colour in DYES.items():
        shaded = dye == SHADE_DYE
        for dark in (False, True):
            body = tint_body(images["dark" if dark else "opaque"], mask, ImageColor.getrgb(colour),
                             BODY_FACTOR if dark else 1.0)
            if shaded:
                body = Image.alpha_composite(body, images[f"shade_{SHADE}" + "_dark" * dark])
            glow = None if dark else images["glow_base" + f"_{SHADE}" * shaded]
            dyed[dye, dark] = body, glow
            distance = np.linalg.norm(mean_oklab(body, area(SCREEN)) - mean_oklab(body, arm_base))
            print(f"{dye:11} {'unlit' if dark else 'lit  '} {distance:.4f}")
            if not dark and distance < MIN_LIT_DISTANCE:
                close.append(dye)
    print("Lit dyes under the minimum, for the lead:", ", ".join(close) or "none")
    return dyed


def beside_approved(folder, front, images, dyed):
    """Each look at the camera of the approved pictures, with the approved tile at its left."""
    body, glass = (Image.open(MOCKUPS / f"2026-12-08-dyes-incubator{part}.png").convert("RGB")
                   for part in ("", "-glass"))
    opaque, glow = images["opaque"], images["glow_base"]
    tiles = []
    for index, name in enumerate(["undyed", *DYES]):
        left, top = index % 6 * 330, index // 6 * 338 + 68
        rgb = None if name == "undyed" else ImageColor.getrgb(DYES[name])
        look = (opaque, glow) if rgb is None else dyed[name, False]
        for label, picture, view in (("body", body, front(*look)),
                                     ("glass", glass, front(opaque, glow, rgb))):
            tiles += [(f"approved {label}: {name}", picture.crop((left, top, left+330, top+310))),
                      (f"files: {name}", view)]
    grid(tiles, 8).save(folder / "beside-approved.png")
    power = [("undyed, power", front(opaque, glow)), ("undyed, no power", front(images["dark"])),
             ("undyed, lights off", front(images["lights_off"])),
             ("light blue, no power", front(*dyed[SHADE_DYE, True]))]
    grid(power, 4).save(folder / "power.png")


def sheets(folder, texture, bones, images):
    folder.mkdir(parents=True, exist_ok=True)
    marked = texture.convert("L").point(lambda v: v // 2).convert("RGBA")
    for points, colour in ((area(SCREEN), "#46B8DA"), (area(LAMP), LAMPS["warm"])):
        for point in points:
            marked.putpixel(point, (*ImageColor.getrgb(colour), 255))
    tiles = [(name, tile.resize((768, 768), Image.Resampling.NEAREST)) for name, tile in
             (("incubator.png", texture), ("light map", marked), *images.items())]
    for i in range(0, len(tiles), 6):
        grid(tiles[i:i+6], 3).save(folder / f"pixels-{i//6 + 1}.png")

    front = machine_view(bones, images, -35, 24)
    back = machine_view(bones, images, 145, 24)
    dyed = dyed_bodies(images, bones)
    for name, view in (("front", front), ("back", back)):
        dye_sheet(lambda dye, _, dark: view(*dyed[dye, dark])).save(folder / f"{name}.png")
    beside_approved(folder, front, images, dyed)

    with_eggs = machine_view(bones, images, -35, 24, eggs=True, size=(495, 465))
    opaque, glow = images["opaque"], images["glow_base"]
    grid([("no glass dye", with_eggs(opaque, glow)),
          *((dye, with_eggs(opaque, glow, ImageColor.getrgb(colour)))
            for dye, colour in DYES.items())], 6).save(folder / "glass.png")
    # The lamp faces down, so only a view from below the lid shows it.
    below = machine_view(bones, images, -35, -22, size=(495, 465))
    grid([*((name, below(opaque, images[f"glow_{name}"])) for name in LAMPS),
          ("no power", below(images["dark"]))], 5).save(folder / "lamps.png")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--sheet", type=Path)
    args = parser.parse_args()
    texture = Image.open(BLOCK / "incubator.png").convert("RGBA")
    geo = json.loads(GEO.read_bytes())["minecraft:geometry"][0]
    bones = {bone["name"]: bone.get("cubes", []) for bone in geo["bones"]}
    images = looks(texture, bones)
    for name, image in images.items():
        image.save(BLOCK / f"incubator_{name}.png")
    if args.sheet:
        sheets(args.sheet, texture, bones, images)


if __name__ == "__main__":
    main()
