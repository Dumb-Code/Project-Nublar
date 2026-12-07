"""Move the Processor's existing geometry onto its four build-part bones."""
import json
from pathlib import Path


MODEL = (Path(__file__).resolve().parents[2] / "common/src/main/resources/assets"
         / "projectnublar/geckolib/models/block/processor.geo.json")


def format_geo(value, depth=0):
    """Keep vectors and individual UV faces on one line, as in the source model."""
    indent = "\t" * depth
    if isinstance(value, dict) and "uv_size" not in value:
        rows = [f'{json.dumps(key)}: {format_geo(child, depth + 1)}'
                for key, child in value.items()]
        opening, closing = "{", "}"
    elif isinstance(value, list) and value and isinstance(value[0], dict):
        rows = [format_geo(child, depth + 1) for child in value]
        opening, closing = "[", "]"
    else:
        return json.dumps(value)
    return opening + "\n" + ",\n".join(indent + "\t" + row for row in rows) + "\n" + indent + closing


def main():
    model = json.loads(MODEL.read_bytes())
    bones = model["minecraft:geometry"][0]["bones"]
    by_name = {bone["name"]: bone for bone in bones}
    root = by_name["FossilProcessor"]
    parts = {name: {"name": name, "parent": root["name"], "pivot": [0, 0, 0]}
             for name in ("base", "body", "lid", "tanks")}
    if parts.keys() & by_name.keys():
        raise SystemExit("Processor part bones already exist.")

    for cube in root.pop("cubes"):
        y = cube["origin"][1]
        part = "base" if y < 12 else "body" if y < 41 else "lid"
        parts[part].setdefault("cubes", []).append(cube)
    for name in ("water_port", "power_port"):
        by_name[name]["parent"] = "base"
    for name in ("base_tanks", "iron_tanks", "gold_tanks", "diamond_tanks"):
        by_name[name]["parent"] = "tanks"

    after_root = bones.index(root) + 1
    bones[after_root:after_root] = parts.values()
    MODEL.write_bytes(format_geo(model).encode("utf-8"))


if __name__ == "__main__":
    main()
