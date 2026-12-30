"""Copies the artist's skin files that fit the game's models into the mod, byte for byte (F2.4, item 6).

Run from the repository root: python -B tools/skins/import_skins.py [path to ProjectNublar-Assets] [--only <species>]
It stops at a file that the mod has changed since, such as the Triceratops bases with the filled cheeks (D1235) and the
files of parasaurolophus_jp.py.
Then it proves the copy: the stacked layers of a set give the artist's flat picture.
A file that is the same for both sexes goes once into the folder "shared".
"""
import argparse
import hashlib
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TX = ROOT / "common/src/main/resources/assets/projectnublar/textures/entity"

# Name of the layer in the game, from the end of the artist's file name.
NAMES = {
    "gallimimus": {},
    "triceratops": {"mid-tone": "midtone", "dark-green": "darkgreen", "eye-sockets": "eyesockets", "eyeyelids": "eyelids"},
    "brachiosaurus": {},
    "parasaurolophus": {"eye-sockets": "eyesockets", "black-stripes": "black-stripe", "stripe-tan": "tan-stripe"},
}
# species, texture set, the artist's folder of each sex
SETS = [
    ("gallimimus", "jw", {"female": "JW female", "male": "JW male"}),
    ("triceratops", "sorna", {"female": "jp3_female", "male": "jp3_male"}),
    ("brachiosaurus", "sorna", {"female": "jp3_female", "male": "jp3_male"}),
    ("parasaurolophus", "", {"female": "jp/female", "male": "jp/male"}),
    ("parasaurolophus", "jp3", {"female": "jp3/female", "male": "jp3/male"}),
    ("parasaurolophus", "jw", {"female": "jw/female", "male": "jw/male"}),
    ("parasaurolophus", "tlw", {"female": "tlw/female", "male": "tlw/male"}),
]
# Name of the crest layer in the game, from the end of the artist's file name.
CRESTS = {"walk": "crest_walkeri", "walkeri": "crest_walkeri", "tubi": "crest_tubicen", "cryo": "crest_cyrtocristatus"}
# The JP3 stripe on the back comes in three colours. The showcase pictures have the tan one, and only that one.
OTHER_PICKS = {"6_dark-stripe", "6_light-stripe", "6_stripe-light"}
HORN_COLOURS = {"Brown": "", "Grey": "_grey", "Black": "_black"}


def find_assets(given):
    if given:
        return Path(given) / "assets/dinosaurs"
    for folder in ROOT.parents:
        if (folder / "ProjectNublar-Assets").is_dir():
            return folder / "ProjectNublar-Assets/assets/dinosaurs"
    raise SystemExit("ProjectNublar-Assets not found: give its path")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def layers_in_order(species, folder):
    """(layer name, file) in the order of the artist's numbers, then the crests."""
    files = [p for p in folder.glob("*.png") if "_".join(p.stem.split("_")[-2:]) not in OTHER_PICKS]
    files.sort(key=lambda p: (int(p.stem.split("_")[-2]), p.name))
    crests = [p for p in sorted(folder.glob("*/*.png")) if p.parent.name.lower() == "crests"]
    return [(NAMES[species].get(p.stem.split("_")[-1], p.stem.split("_")[-1]), p) for p in files] + [(CRESTS[p.stem.split("_")[-1]], p) for p in crests]


def copy(source, target):
    if target.exists() and digest(target) != digest(source):
        raise SystemExit(f"{target} exists with other pixels")
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(source.read_bytes())
    return target


def stacked(files):
    image = Image.new("RGBA", (1024, 1024))
    for file in files:
        image.alpha_composite(Image.open(file).convert("RGBA"))
    return np.asarray(image).astype(int)


def compare(label, files, showcase):
    ours, flat = stacked(files), np.asarray(Image.open(showcase).convert("RGBA")).astype(int)
    shown = (ours[..., 3] > 0) | (flat[..., 3] > 0)
    differing = (np.abs(ours - flat).max(2) > 0) & shown
    line = f"{label}: {differing.sum()} texels differ ({showcase.parent.name}/{showcase.name})"
    if differing.any():
        step = (flat - ours)[differing]
        line += f", middle step {np.median(step, axis=0).astype(int)}, alpha differs on {(step[:, 3] != 0).sum()}"
        close = np.abs(step - np.median(step, axis=0)).max(1) <= 12
        line += f", {100 * close.mean():.1f} % within 12 levels of that one step"
    print(line)


def main():
    options = argparse.ArgumentParser()
    options.add_argument("assets", nargs="?")
    options.add_argument("--only")
    args = options.parse_args()
    assets = find_assets(args.assets)
    count = 0
    for species, name, folders in SETS:
        if args.only not in (None, species):
            continue
        art = assets / species / "textures/_skins"
        by_sex = {sex: layers_in_order(species, art / folder) for sex, folder in folders.items()}
        prints = {sex: {layer: digest(file) for layer, file in rows} for sex, rows in by_sex.items()}
        for sex, rows in by_sex.items():
            other = prints["male" if sex == "female" else "female"]
            placed = []
            for layer, file in rows:
                shared = other.get(layer) == prints[sex][layer]
                target = TX / species / name / ("shared" if shared else sex) / f"{layer}.png"
                placed.append((layer, copy(file, target)))
                count += 1
            open_eyes = [(layer, file) for layer, file in placed if layer != "eyelids" and layer not in CRESTS.values()]
            for showcase, on_top in showcases(assets, species, name, sex, dict(placed)):
                files = [file for _, file in open_eyes] + on_top
                if species == "parasaurolophus":  # the crest lies under the stripes of the JP skins, else the mouth
                    at = [layer for layer, _ in open_eyes].index("mouth" if name else "stripes")
                    files = files[:at] + on_top + files[at:-1]
                compare(f"{species} {name or 'base set'} {sex}", files, showcase)
    print(count, "layer files read")
    if args.only in (None, "triceratops"):
        import_horns(assets)


def import_horns(assets):
    horns = assets / "triceratops/textures/_skins/horns"
    trike = TX / "triceratops"
    for number in range(1, 5):
        for colour, suffix in HORN_COLOURS.items():
            # Brown, Grey and Black v2: also on the two cheek spikes of the frill. Nublar male only.
            copy(horns / colour / f"Trike_{colour}_Horn{number}_v2.png", trike / "male" / f"horn{number}{suffix}.png")
            # The Sorna set has its own folder, so it holds the v1 files too.
            copy(horns / colour / f"Trike_{colour}_Horn{number}_v1.png", trike / "sorna/shared" / f"horn{number}{suffix}.png")
        for folder in ("shared", "sorna/shared"):
            copy(horns / "Black/Yellow" / f"Trike_Black_Horn{number}_Yellow.png", trike / folder / f"horn{number}_yellow.png")
    compare_nublar_male_horns(assets)
    print("horns: 12 v2, 12 v1 and 2 x 4 yellow")


def showcases(assets, species, name, sex, placed):
    folder = assets / species / "textures/showcase"
    if species == "parasaurolophus":
        flats = sorted((folder / (name or "jp")).glob(f"*/parasaurolophus_adult_{sex}_*.png"))
        return [(p, [placed[CRESTS[p.parent.name]]]) for p in flats if not p.stem.endswith("biolum")]
    if species == "gallimimus":
        return [(folder / "jw" / f"gallimimus_adult_{sex}_JW.png", [])]
    if species == "brachiosaurus":
        return [(p, []) for p in sorted(folder.glob(f"**/brachiosaurus_adult_{sex}_JP3.png"))]
    horns = assets / "triceratops/textures/_skins/horns"
    return [
        (folder / f"JP3 {sex.title()}" / f"JP3_trike_{sex}_{n}.png", [horns / "Brown" / f"Trike_Brown_Horn{n}_v1.png"])
        for n in range(1, 5)
    ]


def compare_nublar_male_horns(assets):
    """The Nublar male's layers in the mod with the v2 horns; the artist's black pictures have the yellow tips."""
    order = "base midtone darkercolor pattern head brown spots toes mouth eyesockets nostrils eyes".split()
    rows = [TX / "triceratops/male" / f"{name}.png" for name in order]
    for n in range(1, 5):
        for colour, suffix in HORN_COLOURS.items():
            horn = [TX / "triceratops/male" / f"horn{n}{suffix}.png"]
            if colour == "Black":
                horn.append(TX / "triceratops/shared" / f"horn{n}_yellow.png")
            flat = assets / "triceratops/textures/showcase/JP Male" / f"JP_trike_male_{colour.lower()}_{n}.png"
            compare(f"triceratops Nublar male, {colour} {n}", rows + horn, flat)


if __name__ == "__main__":
    main()
