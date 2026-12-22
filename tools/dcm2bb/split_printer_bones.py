"""Move the Egg Printer's existing base, cross-rail and needle onto separate bones."""
import json

from import_printer_port import MODEL, box
from split_processor_bones import format_geo


RAIL = ([0, 15.5, -0.5], [16, 0.025, 1])
NEEDLE = ([7.5, 13.5, -0.025], [1, 2, 0.025])


def main():
    model = json.loads(MODEL.read_bytes())
    bones = model["minecraft:geometry"][0]["bones"]
    if [bone["name"] for bone in bones] != ["Printer", "Panel", "Body", "power_port", "Egg", "Door"]:
        raise SystemExit("Run after the port import and before the bone split.")

    body = bones[2]
    base, rail, needle, kept = [], [], [], []
    for cube in body["cubes"]:
        if cube["origin"][1] + cube["size"][1] <= 4:
            base.append(cube)
        elif box(cube) == RAIL:
            rail.append(cube)
        elif box(cube) == NEEDLE:
            needle.append(cube)
        else:
            kept.append(cube)
    if (len(base), len(rail), len(needle), len(kept)) != (8, 1, 1, 18):
        raise SystemExit("Expected eight base cubes, one rail, one needle and 18 body cubes.")

    body["cubes"] = kept
    bones[4:4] = [
        {"name": "rail", "parent": "Printer", "pivot": [8, 15.5, 0], "cubes": rail},
        {"name": "needle", "parent": "rail", "pivot": [8, 15.5, 0], "cubes": needle},
    ]
    bones.insert(1, {"name": "base", "parent": "Printer", "pivot": [8, 0, 0], "cubes": base})
    MODEL.write_bytes(format_geo(model).encode("utf-8"))


if __name__ == "__main__":
    main()
