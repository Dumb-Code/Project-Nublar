"""Build the Egg Printer textures and models from the port-equipped geometry and texture.

Run with --sheet build/playtest/F1.7/art/task-9/ to render and check the previews.
The idle files contain only the plain shell and its powered glow. The renderer owns the
ghost item, dye, glass and shades. Use idle_models() to rebuild just the two block models.
"""
import argparse
import json
import math
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageColor, ImageDraw, ImageFont

from dye_looks import DYES, _oklab, dye_mask, dye_sheet, shade_overlay, tint_body
from make_processor_looks import BLOCK, BODY_FACTOR, LIGHT_OFF_FACTOR, ROOT

TOOLS = ROOT / "tools/dcm2bb"
sys.path.insert(0, str(TOOLS))
import geo2blockmodel as block

ASSETS = BLOCK.parents[1]
GEO = ASSETS / "geckolib/models/block/egg_printer.geo.json"
ID = "projectnublar:block/egg_printer"
PARTS = {"base": "base", "needle": "rail,needle", "platform": "Panel",
         "body": "Body,power_port,Door"}
MIRROR_BACKS = (("Body", 2, "west"), ("Body", 3, "east"), ("needle", 0, "north"))

# Inclusive UV bounds. A meter's track includes the dark cells, its glow does not.
LIGHTS = {
    "red screen": ("red", (61, 55, 63, 58)),
    "blue screen": ("blue", (60, 35, 64, 37)),
    "blue outer edge": ("blue", (32, 39, 32, 41)),
    "blue inner edge": ("blue", (49, 29, 49, 31)),
    "left track": ("green", (61, 60, 61, 63)),
    "right track": ("green", (63, 60, 63, 63)),
    "left foot": ("green", (81, 9, 81, 9)),
    "right foot": ("green", (83, 9, 83, 9)),
    "upper left lamp": ("blue", (61, 39, 61, 39)),
    "middle left lamp": ("green", (61, 41, 61, 41)),
    "lower left lamp": ("red", (61, 43, 61, 43)),
    "upper right lamp": ("red", (63, 39, 63, 39)),
    "middle right lamp": ("yellow", (63, 41, 63, 41)),
    "lower right lamp": ("yellow", (63, 43, 63, 43)),
}
FIRST_LIT = {"left track": 63, "right track": 62}
# Match the renderer's light groups.
SHADES = {
    "red": ("light_orange", "#FF9357", {"red"}),
    "yellow": ("dark_amber", "#B34B09", {"yellow"}),
    "green": ("bright_green", "#40FF6A", {"green"}),
    "blue": ("royal_blue", "#10449E", {"light_blue", "cyan"}),
}
# The pale steel ramp of the two housing bones. The vents and hardware use darker greys.
STEEL = {ImageColor.getrgb("#" + colour) for colour in
         "808795 9098a5 949ca8 a3acb9 afbac5 c0cdd5 d0dee4 dee8ed ecf4f8".split()}
PANES = {4: ("north", "south"), 6: ("up", "down"), 8: ("up", "down")}
MIN_LIT_DISTANCE = 0.10


def light_groups():
    groups = {group: set() for group in SHADES}
    for name, (group, (left, top, right, bottom)) in LIGHTS.items():
        groups[group].update((x, y) for x in range(left, right + 1)
                             for y in range(FIRST_LIT.get(name, top), bottom + 1))
    return groups


def pixels(face):
    """Include each texel touched by a strip, even where the strip is half a pixel wide."""
    (x, y), (w, h), _ = face
    return {(u, v) for u in range(math.floor(min(x, x+w)), math.ceil(max(x, x+w)))
            for v in range(math.floor(min(y, y+h)), math.ceil(max(y, y+h)))}


def coverage(cubes):
    return set().union(*(pixels(face) for cube in cubes for face in block.face_uvs(cube).values()))


def glass_mask(texture, door):
    mask = Image.new("RGBA", texture.size)
    for index, sides in PANES.items():
        faces = block.face_uvs(door[index])
        for side in sides:
            for point in pixels(faces[side]):
                if not texture.getpixel(point)[3]:
                    mask.putpixel(point, (255, 255, 255, 255))
    return mask


def unlit(pixel):
    grey = int(max(pixel[:3]) * LIGHT_OFF_FACTOR + 0.5)
    return (grey, grey, grey, pixel[3])


def light_shade(texture, points, target):
    # At the edge of sRGB some positive offsets clip. Increase the common translation
    # only on that channel until the stored mean is within two bytes of the table.
    goal = np.array(ImageColor.getrgb(target))
    centre = goal.copy()
    while True:
        overlay = shade_overlay(texture, points, centre)
        mean = np.mean([overlay.getpixel(p)[:3] for p in points], axis=0)
        if np.max(np.abs(mean - goal)) <= 2:
            return overlay
        clipped = (goal == 255) & (mean < 253)
        if not clipped.any() or np.max(centre) >= 510:
            raise ValueError(f"Cannot reach {target} by a common shift: {mean}")
        centre += clipped


def looks(texture, bones, skin, groups):
    shell = coverage(bones["base"] + bones["Body"])
    paint = {p for p in shell if texture.getpixel(p)[:3] in STEEL}
    lights = set.union(*groups.values())
    if len(lights) != 44 or lights & paint or not lights <= shell:
        raise ValueError("Check the light map against the housing UVs")
    glow = Image.new("RGBA", texture.size)
    off = texture.copy()
    dark = texture.copy()
    for y in range(texture.height):
        for x in range(texture.width):
            point = x, y
            colour = texture.getpixel(point)
            if point in lights:
                glow.putpixel(point, colour)
                off.putpixel(point, unlit(colour))
                dark.putpixel(point, unlit(colour))
            else:
                rgb = tuple(int(c * BODY_FACTOR + 0.5) for c in colour[:3])
                dark.putpixel(point, (*rgb, colour[3]))
    ghost = Image.new("RGBA", texture.size)
    for point in coverage(skin):
        ghost.putpixel(point, (*texture.getpixel(point)[:3], 89))
    images = {"glow": glow, "dark": dark, "lights_off": off, "ghost": ghost,
              "dye_mask": dye_mask(texture, paint), "glass_mask": glass_mask(texture, bones["Door"])}
    for group, (name, target, _) in SHADES.items():
        lit = light_shade(texture, groups[group], target)
        dim = lit.copy()
        for point in groups[group]:
            dim.putpixel(point, unlit(lit.getpixel(point)))
        images["shade_" + name] = lit
        images["shade_" + name + "_dark"] = dim
        images["glow_" + name] = Image.alpha_composite(glow, lit)
    return images


def write_json(path, data):
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def mask(name):
    return BLOCK / f"egg_printer_{name}.png", f"{ID}_{name}"


def rear_handles(parts):
    # The terrain sampler blends the outer texels with their neighbours. These
    # rectangles have the original handle pixels and one grey texel on every side.
    # Pixel coordinates on the 128 x 128 sheet, before the right handle mirrors X.
    samples = {"north": (36, 10, 34, 7), "south": (34, 10, 36, 7),
               "east": (37, 5, 38, 2), "west": (37, 10, 38, 7),
               "up": (34, 10, 36, 9), "down": (34, 5, 36, 6)}
    for side, (u, v, end_u, end_v) in samples.items():
        other = {"west": "east", "east": "west"}.get(side, side)
        parts["Body 16"]["faces"][side]["uv"] = [u / 8, v / 8, end_u / 8, end_v / 8]
        parts["Body 17"]["faces"][other]["uv"] = [end_u / 8, v / 8, u / 8, end_v / 8]


def idle_models():
    # The atlas can mix a clear strip with its neighbours at a lower mip level. Keep only
    # the painted faces of the three windows, the rail and the two thin side handles.
    painted = {"Door 4": ("north",), "Door 6": ("up",), "Door 8": ("up",),
               "rail 0": ("up",), "Body 2": ("west", "east"), "Body 3": ("west", "east")}
    for suffix, dark in (("", ""), ("_unlit", "_dark")):
        model, count, _, _ = block.convert(
            GEO, ID + dark, None if dark else mask("glow"), None, "minecraft:block/block",
            skip_bones={"Egg"}, mirror_backs=MIRROR_BACKS)
        if count != 48:
            raise ValueError(f"Expected 48 base elements, got {count}")
        parts = {element["name"]: element for element in model["elements"]}
        for name, sides in painted.items():
            part = parts[name]
            part["faces"] = {side: part["faces"][side] for side in sides}

        # The thin side handles share their painted strip.
        for side in ("west", "east"):
            parts["Body 3"]["faces"][side]["uv"] = parts["Body 2"]["faces"][side]["uv"]
        rear_handles(parts)
        write_json(ASSETS / f"models/block/egg_printer_idle{suffix}.json", model)


def models(skin):
    idle_models()
    for part, bones in PARTS.items():
        output = ASSETS / f"models/item/egg_printer_{part}.json"
        options = []
        for bone, index, side in MIRROR_BACKS:
            if bone in bones.split(","):
                options.extend(["--mirror-back", bone, str(index), side])
        subprocess.run([sys.executable, "-B", TOOLS / "geo2itemmodel.py", GEO, bones, output,
                        "--texture", ID, *options], check=True)

    elements = []
    for i, cube in enumerate(skin):
        element, _ = block.cube_element(cube, f"Egg ghost {i}", 128, 128, "ghost")
        for corner in ("from", "to"):
            element[corner][0] += 8
            element[corner][1] -= 3.5
        elements.append(element)
    write_json(ASSETS / "models/item/egg_printer_ghost_egg.json",
               {"ambientocclusion": False,
                "textures": {"ghost": ID + "_ghost", "particle": ID + "_ghost"},
                "elements": elements})
    write_json(ASSETS / "items/egg_printer_ghost_egg.json",
               {"model": {"type": "minecraft:model",
                          "model": "projectnublar:item/egg_printer_ghost_egg"}})


def project(cubes, size, yaw, pitch):
    """Yield the covered screen pixels, depths and UVs of front-facing quads.

    Use the same half-open edge convention for all strips to avoid shared-edge hits.
    """
    angle, tilt = np.radians([yaw, pitch])
    right = np.array([-np.cos(angle), 0, np.sin(angle)])
    eye = np.array([-np.sin(angle)*np.cos(tilt), np.sin(tilt), -np.cos(angle)*np.cos(tilt)])
    camera = np.stack([right, -np.cross(eye, right), eye]).T
    quads = []
    for index, cube in enumerate(cubes):
        for side, corners in block.gecko_bake(cube, 128, 128).items():
            points, uv = zip(*corners)
            quads.append((index, side, np.array(points), np.array(uv) * 8))
    bounds = (np.vstack([q[2] for q in quads]) @ camera)[:, :2]
    scale = 0.92 * min(size / np.ptp(bounds, axis=0))
    origin = (size - scale * (bounds.min(0) + bounds.max(0))) / 2
    for index, side, points, uv in quads:
        normal = np.cross(points[1] - points[0], points[3] - points[0])
        if normal @ eye <= 1e-9:
            continue
        xyz = points @ camera
        xy = xyz[:, :2] * scale + origin
        left, top = np.floor(xy.min(0)).astype(int)
        end, bottom = np.ceil(xy.max(0)).astype(int)
        y, x = np.mgrid[top:bottom, left:end]
        basis = np.stack((xy[1] - xy[0], xy[3] - xy[0]))
        ab = (np.stack((x, y), axis=-1) + 0.5 - xy[0]) @ np.linalg.inv(basis)
        inside = ((ab >= -1e-9) & (ab < 1 - 1e-9)).all(axis=2)
        a, b = ab[inside].T
        depth = xyz[0, 2] + a*(xyz[1, 2]-xyz[0, 2]) + b*(xyz[3, 2]-xyz[0, 2])
        u, v = np.floor(uv[0] + ab[inside] @ (uv[[1, 3]] - uv[0])).astype(int).T
        shade = (0.6, 1.0 if normal[1] > 0 else 0.5, 0.8)[np.argmax(abs(normal))]
        yield index, side, (y[inside], x[inside]), depth, (v, u), shade


def machine_view(bones, texture, glass, yaw, pitch, size=(248, 212)):
    """Cache one view. Draw the solid printer first and the visible glass over it."""
    width, height = size
    shape = height, width
    depth = np.full(shape, -np.inf)
    coords = np.zeros((*shape, 2), dtype=int)
    shading = np.ones(shape)
    windows = []
    cubes = [cube for parts in bones.values() for cube in parts]
    for _, _, pos, z, uv, shade in project(cubes, size, yaw, pitch):
        solid = (np.asarray(texture)[uv][:, 3] > 0) & (z > depth[pos])
        dest = tuple(axis[solid] for axis in pos)
        depth[dest] = z[solid]
        coords[dest] = np.stack(uv, axis=1)[solid]
        shading[dest] = shade
        pane = np.asarray(glass)[uv]
        clear = pane[:, 3] > 0
        if clear.any():
            windows.append((tuple(axis[clear] for axis in pos), z[clear], pane[clear, 0] * shade))
    visible = np.isfinite(depth)
    samples = tuple(coords[visible].T)

    def render(body, glow=None, tint=None, daylight=1.0):
        result = np.full((*shape, 3), (150, 158, 166), dtype=float) * daylight
        colour = np.asarray(body)[samples][:, :3] * shading[visible, None] * daylight
        if glow is not None:
            lights = np.asarray(glow)[samples]
            colour = np.where(lights[:, 3:] > 0, lights[:, :3], colour)
        result[visible] = colour
        if tint is not None:
            for pos, z, grey in windows:
                front = z > depth[pos]
                dest = tuple(axis[front] for axis in pos)
                dyed = grey[front, None] * tint / 255
                result[dest] += (dyed - result[dest]) * (77 / 255)
        return Image.fromarray(np.rint(result).astype(np.uint8))
    return render


def ghost_view(skin, texture, pitch, failures):
    size = (384, 416)
    y, x = np.indices(size[::-1])
    ground = np.where(((x // 24 + y // 24) % 2)[..., None], [92, 99, 109], [180, 188, 197])
    hits = np.zeros(y.shape, dtype=int)
    shoulder = np.zeros(y.shape, dtype=bool)
    upper = np.zeros(y.shape, dtype=bool)
    middle_front = np.zeros(y.shape, dtype=bool)
    lower_front = np.zeros(y.shape, dtype=bool)
    layers = []
    for index, side, pos, depth, uv, shade in project(skin, size, 0, pitch):
        if depth.size == 0:
            continue
        hits[pos] += 1
        low, high = block.block_box(skin[index])
        if side == "up" and high[1] == 10.5:
            shoulder[pos] = True
        if low[1] == 10.5:
            upper[pos] = True
        if side == "north" and index == 5:
            middle_front[pos] = True
        if side == "north" and index == 17:
            lower_front[pos] = True
        layers.append((depth.mean(), index, side, pos, np.asarray(texture)[uv], shade))
    rgb = ground.astype(float)
    alpha = np.zeros(y.shape)
    for _, _, _, pos, pixels_rgba, shade in sorted(layers):
        opacity = pixels_rgba[:, 3] / 255
        alpha[pos] += (1 - alpha[pos]) * opacity
        rgb[pos] += (pixels_rgba[:, :3] * shade - rgb[pos]) * opacity[:, None]

    for _, index, side, pos, _, _ in layers:
        single = hits[pos] == 1
        if not single.any():
            continue
        rows, cols = (axis[single] for axis in pos)
        sample = np.argmin((rows - rows.mean())**2 + (cols - cols.mean())**2)
        row, col = rows[sample], cols[sample]
        print(f"{pitch} deg face {index} {side} ({col},{row}): {alpha[row, col]:.2%}")
        if np.any(abs(alpha[rows, cols] - 0.35) > 0.02):
            failures.append(f"{pitch} deg face {index}: outside 35 +/- 2 percent")
    double = hits == 2
    ring = double & shoulder & upper
    foot = double & middle_front & lower_front
    extra = double & ~(ring | foot)
    if hits.max() > 2 or np.any(abs(alpha[double] - 0.58) > 0.02):
        failures.append(f"{pitch} deg: wrong layer count or double-hit solidity")
    if bool(ring.any()) != bool(pitch):
        failures.append(f"{pitch} deg: unexpected shoulder visibility")
    if bool(foot.any()) != bool(pitch):
        failures.append(f"{pitch} deg: unexpected foot visibility")
    if extra.any():
        faces = [f"{index} {side}" for _, index, side, pos, _, _ in layers if extra[pos].any()]
        failures.append(f"{pitch} deg: {extra.sum()} double hits outside the shoulder and foot "
                        f"on faces {', '.join(faces)}")
    solidity = f", solidity {alpha[double].min():.2%} to {alpha[double].max():.2%}" if double.any() else ""
    print(f"{pitch} deg: {ring.sum()} shoulder, {foot.sum()} foot (faces 5 and 17), "
          f"{extra.sum()} other double hits, maximum layers {hits.max()}{solidity}")
    return Image.fromarray(np.rint(rgb).astype(np.uint8))


def mean_oklab(image, points):
    """Convert each texel before averaging so differences in hue count too."""
    return _oklab([image.getpixel(p)[:3] for p in points]).mean(axis=0)


def surrounds(bones, mask_image, groups):
    # Do not sample a neighbouring island of the atlas. Look on each light's own face.
    faces = [pixels(face) for cube in bones["base"] + bones["Body"]
             for face in block.face_uvs(cube).values()]
    result = {}
    for group, points in groups.items():
        nearby = set()
        for face in faces:
            for x, y in points & face:
                nearby.update((u, v) for u in range(x-1, x+2) for v in range(y-1, y+2)
                              if (u, v) in face and mask_image.getpixel((u, v))[3])
        result[group] = nearby
    return result


def grid(tiles, columns):
    width, height = tiles[0][1].size
    height += 32
    sheet = Image.new("RGB", (columns * width, math.ceil(len(tiles)/columns) * height), "#1E1E23")
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=18)
    for i, (label, tile) in enumerate(tiles):
        x, y = (i % columns) * width, (i // columns) * height
        draw.text((x+8, y+5), label, font=font, fill="white")
        sheet.paste(tile, (x, y+32), tile if tile.mode == "RGBA" else None)
    return sheet


def sheets(folder, texture, bones, skin, groups, images):
    folder.mkdir(parents=True, exist_ok=True)
    marked = texture.convert("L").point(lambda v: int(v * 0.48)).convert("RGBA")
    marked.putalpha(texture.getchannel("A"))
    for group, points in groups.items():
        for point in points:
            marked.putpixel(point, ImageColor.getrgb(SHADES[group][1]) + (255,))
    tiles = [("source", texture), ("light map", marked), *images.items()]
    enlarged = [(label, tile.resize((768, 768), Image.Resampling.NEAREST)) for label, tile in tiles]
    for i in range(0, len(enlarged), 4):
        grid(enlarged[i:i+4], 2).save(folder / f"pixels-{i//4 + 1}.png")

    front = machine_view(bones, texture, images["glass_mask"], 19, 25)
    back = machine_view(bones, texture, images["glass_mask"], 199, 25)
    dyed, failed = body_colours(texture, images, groups, bones)
    for name, view in (("front", front), ("back", back)):
        dye_sheet(lambda dye, _, dark: view(*dyed[dye, dark])).save(folder / f"{name}.png")

    dye_sheet(lambda _, rgb, dark: front(texture, images["glow"], rgb),
              unlit=False).save(folder / "glass.png")
    grid([(f"{time} / {state}", front(base, glow, daylight=factor))
          for time, factor in (("Day", 1.0), ("Night", 0.26))
          for state, base, glow in (("power", texture, None), ("glow", texture, images["glow"]),
                                    ("no power", images["dark"], None))], 3).save(folder / "power.png")
    failures = []
    if failed:
        failures.append(f"Lit OKLab distance below {MIN_LIT_DISTANCE:.2f}: " + ", ".join(failed))
    grid([(f"{angle} degrees", ghost_view(skin, images["ghost"], angle, failures))
          for angle in (0, 45, 78)], 3).save(folder / "ghost.png")
    if failures:
        raise SystemExit("\n".join(failures))


def body_colours(texture, images, groups, bones):
    nearby = surrounds(bones, images["dye_mask"], groups)
    print(f"OKLab distances (lit minimum {MIN_LIT_DISTANCE:.2f}, unlit for review)")
    dyed = {}
    failed = []
    for dye, colour in DYES.items():
        for dark in (False, True):
            base = images["dark"] if dark else texture
            painted = tint_body(base, images["dye_mask"], ImageColor.getrgb(colour),
                                BODY_FACTOR if dark else 1.0)
            glow = None if dark else images["glow"]
            for shade, _, dyes in SHADES.values():
                if dye in dyes:
                    suffix = "_dark" if dark else ""
                    painted = Image.alpha_composite(painted, images["shade_" + shade + suffix])
                    if not dark:
                        glow = images["glow_" + shade]
            dyed[dye, dark] = painted, glow
            readings = []
            for group, points in groups.items():
                light = mean_oklab(painted, points)
                body = mean_oklab(painted, nearby[group])
                distance = np.linalg.norm(light - body)
                readings.append(f"{group} {distance:.4f}")
                if not dark and distance < MIN_LIT_DISTANCE:
                    failed.append(f"{dye}/{group}")
            print(dye, "unlit" if dark else "lit", *readings)
    return dyed, failed


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--sheet", type=Path)
    args = parser.parse_args()
    texture = Image.open(BLOCK / "egg_printer.png").convert("RGBA")
    geo = json.loads(GEO.read_bytes())["minecraft:geometry"][0]
    bones = {bone["name"]: bone.get("cubes", []) for bone in geo["bones"]}
    skin = block.outer_faces(bones["Egg"])
    if len(skin) != 21:
        raise ValueError(f"Expected 21 ghost faces, got {len(skin)}")
    groups = light_groups()
    images = looks(texture, bones, skin, groups)
    for name, image in images.items():
        image.save(mask(name)[0])
    models(skin)
    if args.sheet:
        # The preview culls back faces like the idle model. Keep mask selection on the original UVs.
        block.mirror_back_faces(geo["bones"], MIRROR_BACKS)
        sheets(args.sheet, texture, bones, skin, groups, images)


if __name__ == "__main__":
    main()
