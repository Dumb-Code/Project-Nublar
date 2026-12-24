"""Puts the names of the game on the two Sorna models that Blockbench exported (F2.4, item 10).

1. Open the .bbmodel ("source" in sorna_names.json) in Blockbench with the GeckoLib plugin and export the model and all
   animations to one folder as <model>.geo.json and <model>.animation.json. Do not save the artist's file.
2. python -B tools/skins/export_sorna.py <that folder>
It renames clips and bones, leaves out keys on bones that the model does not have (they move nothing), and writes the
files into the mod. No key changes. It prints the rest height and the bounds of each model in blocks.
"""
import json
import re
import sys
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/pigment"))
from surface import load_faces  # noqa: E402

GECKO = ROOT / "common/src/main/resources/assets/projectnublar/geckolib"
FLAT = 0.05  # a cube of no depth flickers: both of its faces lie in one place


def dump(data):
    """Tabs, with each list of numbers on one line, as Blockbench writes it."""
    text = json.dumps(data, indent="\t", ensure_ascii=False)
    return re.sub(r"\[\s*([^\[\]{}]*?)\s*\]", lambda m: "[" + re.sub(r"\s*\n\s*", " ", m.group(1)) + "]", text) + "\n"


def main():
    exports = Path(sys.argv[1])
    names = json.loads(Path(__file__).with_name("sorna_names.json").read_text())
    for model, table in names.items():
        geo = json.loads((exports / f"{model}.geo.json").read_text(encoding="utf8"))
        shape = geo["minecraft:geometry"][0]
        shape["description"]["identifier"] = f"geometry.{model}"
        thick = 0
        for bone in shape["bones"]:
            bone["name"] = table["bones"].get(bone["name"], bone["name"])
            if "parent" in bone:
                bone["parent"] = table["bones"].get(bone["parent"], bone["parent"])
            for cube in bone.get("cubes", []):
                for axis in range(3):
                    if cube["size"][axis] == 0 and not cube.get("inflate"):
                        cube["size"][axis] = FLAT
                        cube["origin"][axis] = round(cube["origin"][axis] - FLAT / 2, 5)
                        thick += 1
        bones = {b["name"] for b in shape["bones"]}
        assert len(bones) == len(shape["bones"]), "two bones with one name"

        file = json.loads((exports / f"{model}.animation.json").read_text(encoding="utf8"))
        clips, dropped = {}, 0
        order = [(name, table["clips"].get(name, name)) for name in file["animations"]]
        order += [(source, name) for name, source in table.get("also", {}).items()]
        for source, name in order:
            clip = dict(file["animations"][source])
            keys = {table["bones"].get(b, b): v for b, v in clip.get("bones", {}).items()}
            dropped += len(keys) - len(keys.keys() & bones)
            clip["bones"] = {b: v for b, v in keys.items() if b in bones}
            assert name not in clips, f"two clips named {name}"
            clips[name] = clip
        file["animations"] = clips
        (GECKO / f"models/entity/{model}.geo.json").write_text(dump(geo), encoding="utf8", newline="\n")
        (GECKO / f"animations/entity/{model}.animation.json").write_text(dump(file), encoding="utf8", newline="\n")

        corners = np.array([f["p"] + i * f["r"] + j * f["d"] for f in load_faces(GECKO / f"models/entity/{model}.geo.json") for i in (0, 1) for j in (0, 1)])
        low, high = corners.min(0) / 16, corners.max(0) / 16
        reach = 2 * np.abs(np.array([low, high])[:, [0, 2]]).max()
        print(f"{model}: {len(bones)} bones, {len(clips)} clips, {dropped} key groups on missing bones left out, {thick} flat sides given {FLAT} depth")
        print(f"  height {high[1]:.3f} blocks (lowest point {low[1]:.3f}), length {high[2] - low[2]:.3f}, width {high[0] - low[0]:.3f}, bounds width {reach:.3f}")
        print("  clips:", ", ".join(clips))


if __name__ == "__main__":
    main()
