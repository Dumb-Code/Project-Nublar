"""Checks the files of cut_layers.py against the artist's flat skin and draws one picture sheet per set.

Run:  python -B tools/skins/cut_sheets.py [set ...] [--assets <ProjectNublar-Assets folder>]
Writes docs/mockups/skins/<set>-layers.png and stops with an error if a check fails.
"""
import argparse
import re
from pathlib import Path

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFont

from cuboid_render import VIEWS, draw, project
from cut_layers import HEAD, MOCKUPS, SETS, block, cells, find_assets, layer_file, load, mirrored, model_faces

WIDTH, GAP = 1600, 12
GREY, PAPER = 135, (236, 236, 232)
VIEWS["head"] = ((1, .3, -.75), (-.75, 0, -1))
VIEWS["headleft"] = ((-1, .3, -.75), (-.75, 0, 1))
WHAT = {"base": "whole animal", "belly": "pale underside", "stripes": "dark marks", "pattern": "dark marks",
        "eyesockets": "ring round the eye", "blue": "pale blue line", "back": "dark shade", "quills": "head quills",
        "frills": "front, rim and dark marks of the open frill", "frillsgreen": "back of the open frill",
        "whiteoutline": "pale line round the pattern",
        "frillsred": "red marks of the open frill"}
LIMBS = {"feet", "claws"}  # drawn as a close-up of the right leg and arm
SMALL = {"mouth", "nostrils", "teeth", "eyes", "eyesockets", "quills"}  # drawn as a head close-up only
FRILL = {"frills", "frillsgreen", "frillsred"}


def font(size, bold=False):
    return ImageFont.truetype(f"C:/Windows/Fonts/arial{'bd' if bold else ''}.ttf", size)


def used_texels(faces):
    used = np.zeros((1024, 1024), bool)
    for f in faces:
        for line in cells(f):
            for c in line:
                used[block(c)] = True
    return used


def stack(layers):
    """The layers drawn over each other; every texel of the cut is opaque."""
    out = np.zeros_like(layers[0])
    for layer in layers:
        m = layer[..., 3] > 0
        out[m] = layer[m]
    return out


def check(name, spec, assets, files, faces):
    used, own = used_texels(faces), {"quills"} | FRILL
    base, layers = files["base"], {n: f for n, f in files.items() if n != "base"}
    for n, f in files.items():
        assert f.shape == (1024, 1024, 4) and set(np.unique(f[..., 3])) <= {0, 255}, f"{n}: size or alpha"
        assert (f[..., 3] > 0).any(), f"{n}: empty"
        assert not (f[..., 3] > 0)[~used].any(), f"{n}: a stray texel"
    there = {p.stem for folder in {layer_file(spec, n).parent for n in files} for p in folder.glob("*.png")}
    assert there - {"eyelids"} == set(files), "a file that is not in the list"
    assert sum((f[..., 3] > 0).astype(int) for f in layers.values()).max() == 1, "a texel is in two layers"
    closed = [base] + [f for n, f in layers.items() if n not in FRILL]
    pictures = [("closed" if "open" in spec else "flat", spec["flat"], closed)]
    if "open" in spec:
        pictures.append(("open", spec["open"], closed + [f for n, f in layers.items() if n in FRILL]))
    for label, path, parts in pictures:
        want, have = load(assets / path), stack(parts)
        seen = (want[..., 3] > 0) & used
        differ = int((((want != have).any(-1) & seen) | (used & ((have[..., 3] > 0) != (want[..., 3] > 0)))).sum())
        print(f"{name}: {label}: {differ} of {int(used.sum())} texels on the faces differ;"
              f" {int(((want[..., 3] > 0) & ~used).sum())} texels off the faces left out")
        assert differ == 0
    index = np.zeros((1024, 1024), int)
    for i, f in enumerate(layers.values(), 1):
        index[f[..., 3] > 0] = i
    full, by, two = stack(list(files.values())), {(f["bone"], f["face"]): cells(f) for f in faces}, 0
    for (bone, side), grid in by.items():
        for twin in mirrored(bone):
            other = by.get((twin, {"east": "west", "west": "east"}.get(side, side)))
            if other is None or len(other) != len(grid) or len(other[0]) != len(grid[0]) or bone.startswith("quill"):
                continue
            for line, twin_line in zip(grid, other):
                for c, d in zip(line, twin_line[::-1]):
                    a, b = full[block(c)], full[block(d)]
                    flat = (a == a[0, 0]).all() and (b == b[0, 0]).all()
                    if flat and abs(a[0, 0].astype(int) - b[0, 0]).max() <= 8:
                        two += index[block(c)][0, 0] != index[block(d)][0, 0]
    print(f"{name}: {two} mirrored blocks of the same paint in two layers; no stray texel; no texel in two layers;"
          f" own-part layers outside the base: {', '.join(n for n in layers if n in own) or 'none'}")
    assert two == 0
    for n, f in files.items():
        print(f"  {n:13}{int((f[..., 3] > 0).sum()):7} texels")


def on_grey(layer, painted):
    """The layer on the grey animal"""
    out = np.full((1024, 1024, 4), float(GREY))
    m = layer[..., 3] > 0
    out[m] = layer[m]
    out[..., 3] = np.where(painted, 255, 0)
    return out


def shot(tex, faces, view, scale):
    size = .87 if any(f["bone"].startswith("neckFlap") for f in faces) else 1  # the Dilophosaurus is the longer model
    picture = draw(tex.astype(float), project(faces, view, tex[..., 3] > 25, scale * size))
    return picture.crop(ImageChops.difference(picture, Image.new("RGB", picture.size, PAPER)).getbbox())


def row(page, y, pictures, titles=()):
    """Pictures side by side in the middle of the page; returns the y below them"""
    d, high = ImageDraw.Draw(page), max(p.height for p in pictures)
    space = (WIDTH - sum(p.width for p in pictures)) // (len(pictures) + 1)
    assert space >= 0, "too wide"
    x = space
    for i, p in enumerate(pictures):
        page.paste(p, (x, y + 26 * bool(titles) + (high - p.height) // 2))
        if titles:
            d.text((x + 4, y), titles[i], (60, 60, 60), font=font(17))
        x += p.width + space
    return y + high + 26 * bool(titles) + GAP


def labelled(name, shots):
    """The pictures of one layer side by side, with its name above them"""
    cell = Image.new("RGB", (sum(s.width for s in shots) + 14 * (len(shots) - 1), max(s.height for s in shots) + 32),
                     PAPER)
    d, x = ImageDraw.Draw(cell), 0
    d.text((4, 2), name, (0, 0, 0), font=font(22, True))
    d.text((12 + d.textlength(name, font(22, True)), 6), WHAT.get(name, ""), (60, 60, 60), font=font(17))
    for s in shots:
        cell.paste(s, (x, 32))
        x += s.width + 14
    return cell


def sheet(name, spec, files, faces):
    full = stack(list(files.values()))
    painted = full[..., 3] > 0
    frill = [f for f in faces if f["bone"].startswith("frill")]
    body = [f for f in faces if not f["bone"].startswith("frill")]
    head = [f for f in body if HEAD.search(f["bone"]) or f["bone"].startswith(("teeth", "neck5", "quills"))]
    arm = [f for f in body if re.search("^right.*Finger|^forearmRight|^claw.*R$", f["bone"])]
    leg = [f for f in body if re.search("^(foot|toe|ankle|toeClaw)Right", f["bone"])]
    upper_leg = leg + [f for f in body if re.search("^(calf|thigh|legUpper)Right", f["bone"])]
    opened = [f for f in faces if HEAD.search(f["bone"]) or f["bone"].startswith(("teeth", "neck", "throat", "frill"))]
    inner = [f for f in frill if "Right" in f["bone"]]
    page = Image.new("RGB", (WIDTH, 9000), PAPER)
    d = ImageDraw.Draw(page)
    d.text((16, 12), spec["title"] + ": the layers cut out of the artist's skin", (0, 0, 0),
           font=font(32, True))
    y = 62
    y = row(page, y, [shot(full, body, v, 6) for v in ("side", "left")], ("Whole animal, right side", "Left side"))
    y = row(page, y, [shot(full, body, v, 6) for v in ("top", "belly")], ("From above", "From below"))
    close = [shot(full, head, v, 24) for v in ("side", "head", "headleft")]
    y = row(page, y, close, ("Head", "Head, right front", "Head, left front"))
    if frill:
        y = row(page, y, [shot(full, opened, "side", 13), shot(full, inner, "left", 13)],
                ("Frill open: front side", "Frill open: back side of one half"))
    d.line([(16, y), (WIDTH - 16, y)], (120, 120, 120), 2)
    y += 10
    items = []
    for n, f in files.items():
        grey = f.astype(float) if n == "base" else on_grey(f, painted)
        if n in FRILL:
            shots = [shot(grey, opened, "side", 9), shot(grey, inner, "left", 9)]
        elif n in SMALL:
            shots = [shot(grey, head, v, 15) for v in ("side", "head")]
            if n == "mouth":  # the inside: the upper half from below, the lower half from above
                lower = [q for q in head if q["bone"].startswith(("jawLower", "teethLower"))]
                upper = [q for q in head if q["bone"].startswith(("jawUpper", "teethUpper", "head", "forehead"))]
                shots = [shot(grey, upper, "belly", 15), shot(grey, lower, "top", 15)]
        elif n in LIMBS:
            shots = [shot(grey, part, v, 13) for part in (arm, leg) for v in ("side", "head")]
        else:
            if n == "back":
                shots = [shot(grey, body, "side", 6.2), shot(grey, upper_leg, "head", 9), shot(grey, head, "head", 14)]
                items.append(labelled(n, shots))
                continue
            pair = [shot(grey, body, v, 6.2) for v in ("side", "belly" if n == "belly" else "top")]
            shots = [Image.new("RGB", (max(i.width for i in pair), sum(i.height for i in pair) + 10), PAPER)]
            shots[0].paste(pair[0], (0, 0))
            shots[0].paste(pair[1], (0, pair[0].height + 10))
        items.append(labelled(n, shots))
    items.sort(key=lambda i: -i.height // 60)
    while items:  # fill each row with as many cells as fit
        line = [items.pop(0)]
        for i in list(items):
            if sum(p.width + 14 for p in line) + i.width <= WIDTH - 20 and abs(i.height - line[0].height) < 170:
                line.append(i)
                items.remove(i)
        y = row(page, y, line)
    MOCKUPS.mkdir(parents=True, exist_ok=True)
    page.crop((0, 0, WIDTH, y)).save(MOCKUPS / f"{name}-layers.png", optimize=True)
    print(MOCKUPS / f"{name}-layers.png", (WIDTH, y))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("sets", nargs="*", metavar="set", help=", ".join(SETS))
    parser.add_argument("--assets", type=Path, default=find_assets())
    args = parser.parse_args()
    for name in args.sets or SETS:
        spec = SETS[name]
        faces = model_faces(spec, args.assets)
        files = {n: load(layer_file(spec, n)) for n in ["base", *spec["layers"]]}
        check(name, spec, args.assets, files, faces)
        sheet(name, spec, files, faces)


if __name__ == "__main__":
    main()
