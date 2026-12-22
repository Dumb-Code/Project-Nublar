"""Fit the selected machine bones and their descendants into one item model."""
import argparse
import json
from pathlib import Path

from tbl2blockmodel import BLOCK_PIXELS, rounded


TEXTURE = "projectnublar:block/processor"


def selected_cubes(bones, roots):
    by_name = {bone["name"]: bone for bone in bones}
    missing = roots - by_name.keys()
    if missing:
        raise ValueError(f"Unknown bones: {', '.join(sorted(missing))}")
    for bone in bones:
        name = bone["name"]
        while name is not None:
            if name in roots:
                yield from bone.get("cubes", [])
                break
            name = by_name[name].get("parent")


def element(cube, description):
    x, y, z = cube["origin"]
    width, height, depth = cube["size"]
    faces = {}
    for direction, face in cube["uv"].items():
        u, v = face["uv"]
        du, dv = face["uv_size"]
        end_u, end_v = u + du, v + dv
        # Blockbench reverses both endpoints of the top and bottom Bedrock faces.
        if direction in ("up", "down"):
            u, v, end_u, end_v = end_u, end_v, u, v
        u_scale = BLOCK_PIXELS / description["texture_width"]
        v_scale = BLOCK_PIXELS / description["texture_height"]
        faces[direction] = {"uv": [u * u_scale, v * v_scale, end_u * u_scale, end_v * v_scale],
                            "texture": "#texture"}
    result = {"from": [-(x + width), y, z], "to": [-x, y + height, z + depth], "faces": faces}
    if any(cube.get("rotation", [])):
        rx, ry, rz = cube["rotation"]
        turns = [(axis, angle) for axis, angle in zip("xyz", (-rx, -ry, rz)) if angle]
        if len(turns) != 1:
            raise ValueError(f"Expected one rotation axis at {cube['origin']}")
        axis, angle = turns[0]
        px, py, pz = cube["pivot"]
        result["rotation"] = {"origin": [-px, py, pz], "axis": axis, "angle": angle}
    return result


def fit(elements):
    low = [min(values) for values in zip(*(cube["from"] for cube in elements))]
    high = [max(values) for values in zip(*(cube["to"] for cube in elements))]
    size = [end - start for start, end in zip(low, high)]
    scale = BLOCK_PIXELS / max(size)
    margin = [(BLOCK_PIXELS - length * scale) / 2 for length in size]
    margin[1] = 0

    def fitted(point):
        return rounded([(value - start) * scale + pad
                        for value, start, pad in zip(point, low, margin)])

    for cube in elements:
        cube["from"] = fitted(cube["from"])
        cube["to"] = fitted(cube["to"])
        if "rotation" in cube:
            rotation = cube["rotation"]
            rotation["origin"] = fitted(rotation["origin"])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("geo", type=Path)
    parser.add_argument("bones", help="comma-separated bone names")
    parser.add_argument("out", type=Path)
    parser.add_argument("--texture", default=TEXTURE, help="block texture id for all faces")
    parser.add_argument("--mirror-back", nargs=3, action="append", default=[],
                        metavar=("BONE", "INDEX", "FACE"), help="mirror a painted side on its back")
    args = parser.parse_args()
    geometry = json.loads(args.geo.read_bytes())["minecraft:geometry"][0]
    if args.mirror_back:
        from geo2blockmodel import mirror_back_faces
        mirror_back_faces(geometry["bones"], args.mirror_back)
    cubes = selected_cubes(geometry["bones"], set(args.bones.split(",")))
    elements = [element(cube, geometry["description"]) for cube in cubes]
    if not elements:
        parser.error(f"No cubes in {args.bones}")
    fit(elements)
    parent = "minecraft:block/thin_block" if args.bones == "lid" else "minecraft:block/block"
    model = {"parent": parent, "ambientocclusion": False,
             "textures": {"texture": args.texture, "particle": args.texture}, "elements": elements}
    args.out.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
