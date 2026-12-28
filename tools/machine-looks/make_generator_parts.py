"""Cut the five unpowered Advanced Generator items and their dye overlays.

Run python -B tools/machine-looks/make_generator_parts.py from the repository root.
"""

import json
import sys
from pathlib import Path

from make_item_dye import ASSETS, MODELS, overlay, texture

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "dcm2bb"))
from geo2itemmodel import element, fit

GEO = ASSETS / "geckolib/models/block/advanced_generator.geo.json"
PARTS = {
    "chassis": ("chassis",),
    "housing": ("body", "housing_skirt", "power_port_left", "power_port_right",
                "light_marker_left", "light_marker_right"),
    "power_rack": ("door_left_front", "door_right_front"),
    "breaker_unit": ("door_left_rear", "door_right_rear"),
    "control_console": ("door_rear",),
}


def item_part(name, bones, owners):
    """Omit the same lit branches as the assembled item, including the two marker lamps."""
    while name is not None:
        if name.startswith(("light_", "sector_")) or name in (
                "screen_content", "flag_charged", "flag_closed"):
            return None
        if name in owners:
            return owners[name]
        name = bones[name].get("parent")
    return "chassis"


def cut_parts(geometry):
    """A named fitting takes precedence over the part that holds it."""
    bones = {bone["name"]: bone for bone in geometry["bones"]}
    owners = {name: part for part, names in PARTS.items() for name in names}
    missing = owners.keys() - bones.keys()
    if missing:
        raise ValueError(f"Missing generator bones: {sorted(missing)}")
    parts = {part: [] for part in PARTS}
    for name, bone in bones.items():
        part = item_part(name, bones, owners)
        if part is not None:
            parts[part].extend(element(cube, geometry["description"])
                               for cube in bone.get("cubes", []))
    return parts


def main():
    geometry = json.loads(GEO.read_bytes())["minecraft:geometry"][0]
    assembled = json.loads((MODELS / "advanced_generator.json").read_bytes())
    for part, elements in cut_parts(geometry).items():
        fit(elements)
        if part == "control_console":
            # The displays face the rear. Show them with the assembled item's GUI transform.
            for cube in elements:
                if "rotation" in cube:
                    raise ValueError("Expected an axis-aligned console")
                cube["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 180}
        model = dict(assembled, elements=elements)
        target = MODELS / f"advanced_generator_{part}.json"
        target.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n")
        print(target.name, len(elements), "elements")

    mask = "advanced_generator_dye_mask"
    for part in PARTS:
        overlay(f"advanced_generator_{part}", "dye", mask, texture("block/" + mask))


if __name__ == "__main__":
    main()
