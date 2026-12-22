"""Give the Incubator's arm its true joints and 10 px links, and the leaf strips their own bone.

Run once, before import_incubator_port.py. It refuses a file that it has already changed.
"""
import json
from pathlib import Path

from split_processor_bones import format_geo


MODEL = (Path(__file__).resolve().parents[2] / "common/src/main/resources/assets"
         / "projectnublar/geckolib/models/block/incubator.geo.json")
X, Y, Z = range(3)

# The export turned the cubes by 180 degrees, but not these pivots.
OLD_PIVOTS = {
    "RoboticHand1": [1.5, 19.03566, -0.03757],
    "RoboticHand2": [1.5, 21.5, 2],
    "RoboticHand3": [1.5, 28, 2.0125],
    "RoboticHand4": [1.5, 28, 8.525],
    "RoboticHand5": [2.9875, 28, 10.5],
    "RoboticHand6": [0.0125, 28, 10.5],
}
LINK = 10
SHOULDER_Y = 21.5
ELBOW_Y = 28
ELBOW_Z = -2.0125
WRIST_Z = -8.525
HAND_Z = -8.5
ELBOW_LIFT = LINK - (ELBOW_Y - SHOULDER_Y)
WRIST_SHIFT = (ELBOW_Z - LINK) - WRIST_Z
# The forearm must still touch the back of the hand, which lies 0.025 px before the wrist joint.
FOREARM_STRETCH = (HAND_Z + WRIST_SHIFT - ELBOW_Z) / (HAND_Z - ELBOW_Z)
# A pivot of the artist lies up to half a pixel from the end of its shaft.
JOINT_TOLERANCE = 0.5
STRIPS = (1, 2, 3, 4, 5, 6, 7, 10)
STRIP_THICKNESS = 0.025


def tidy(value):
    """Keep the five places of the source file, and write a whole number without a point."""
    value = round(value, 5)
    return int(value) if value == int(value) else value


def middle(cube, axis):
    return cube["origin"][axis] + cube["size"][axis] / 2


def end(cube, axis):
    return cube["origin"][axis] + cube["size"][axis]


def turn_pivots(bones):
    for name, old in OLD_PIVOTS.items():
        if bones[name]["pivot"] != old:
            raise SystemExit(f"{name} has the pivot {bones[name]['pivot']}, expected {old}.")
        bones[name]["pivot"] = [tidy(-old[X]), old[Y], tidy(-old[Z])]


def check_joints(bones):
    mount = bones["RoboticHand1"]["cubes"][4]
    upper = bones["RoboticHand2"]["cubes"][0]
    forearm = bones["RoboticHand3"]["cubes"][3]
    # Bone, then the point of its link where the joint must be.
    joints = [
        ("RoboticHand1", [middle(mount, X), mount["origin"][Y], middle(mount, Z)]),
        ("RoboticHand2", [middle(upper, X), upper["origin"][Y], middle(upper, Z)]),
        ("RoboticHand3", [middle(upper, X), end(upper, Y), middle(upper, Z)]),
        ("RoboticHand3", [middle(forearm, X), middle(forearm, Y), end(forearm, Z)]),
        ("RoboticHand4", [middle(forearm, X), middle(forearm, Y), forearm["origin"][Z]]),
    ]
    for name in ("RoboticHand5", "RoboticHand6"):
        finger = bones[name]["cubes"][0]
        joints.append((name, [middle(finger, X), middle(finger, Y), end(finger, Z)]))
    for name, point in joints:
        pivot = bones[name]["pivot"]
        # The finger joints lie on the outer edge of the finger, 0.5 px from its middle.
        if any(abs(a - b) > JOINT_TOLERANCE + 1e-9 for a, b in zip(pivot, point)):
            raise SystemExit(f"The pivot {pivot} of {name} is not at its joint {point}.")


def stretch(cube, axis, start, factor):
    cube["origin"][axis] = tidy(start + (cube["origin"][axis] - start) * factor)
    cube["size"][axis] = tidy(cube["size"][axis] * factor)


def move(point, y, z):
    point[Y] = tidy(point[Y] + y)
    point[Z] = tidy(point[Z] + z)


def move_cubes(bone, y, z):
    for cube in bone["cubes"]:
        move(cube["origin"], y, z)
        if "pivot" in cube:
            move(cube["pivot"], y, z)


def lengthen(bones):
    stretch(bones["RoboticHand2"]["cubes"][0], Y, SHOULDER_Y, LINK / (ELBOW_Y - SHOULDER_Y))
    for index in (2, 3):
        stretch(bones["RoboticHand3"]["cubes"][index], Z, ELBOW_Z, FOREARM_STRETCH)
    move_cubes(bones["RoboticHand3"], ELBOW_LIFT, 0)
    move(bones["RoboticHand3"]["pivot"], ELBOW_LIFT, 0)
    for name in ("RoboticHand4", "RoboticHand5", "RoboticHand6"):
        move_cubes(bones[name], ELBOW_LIFT, WRIST_SHIFT)
        move(bones[name]["pivot"], ELBOW_LIFT, WRIST_SHIFT)


def split_bedding(bones, nest):
    strips = [i for i, cube in enumerate(nest["cubes"]) if STRIP_THICKNESS in cube["size"]]
    if tuple(strips) != STRIPS:
        raise SystemExit(f"Expected the leaf strips at {STRIPS} of nest, found {strips}.")
    bedding = {"name": "bedding", "parent": "nest", "pivot": list(nest["pivot"]),
               "cubes": [nest["cubes"][i] for i in STRIPS]}
    nest["cubes"] = [cube for i, cube in enumerate(nest["cubes"]) if i not in STRIPS]
    bones.insert(bones.index(nest) + 1, bedding)


def main():
    model = json.loads(MODEL.read_bytes())
    bones = model["minecraft:geometry"][0]["bones"]
    by_name = {bone["name"]: bone for bone in bones}
    turn_pivots(by_name)
    check_joints(by_name)
    lengthen(by_name)
    split_bedding(bones, by_name["nest"])
    MODEL.write_bytes(format_geo(model).encode("utf-8"))
    print("Turned six pivots, made both links 10 px and moved eight leaf strips to bedding.")


if __name__ == "__main__":
    main()
