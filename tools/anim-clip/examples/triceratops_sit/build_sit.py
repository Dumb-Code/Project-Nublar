"""Triceratops `sit`: build the action in Blender on the mcblend rig. Worked example, draft of 2026-12-04
(not approved by the lead; see tools/anim-clip/README.md for what is still open on it).

From the repo root (Blender 5.2 with mcblend; any scratch folder for <work>):

  blender -b --python tools/anim-clip/import_rig.py -- <assets>/geckolib/models/entity/triceratops.geo.json
      <assets>/textures/entity/triceratops/male/triceratops.png <work>/triceratops.blend
  blender -b <work>/triceratops.blend --python tools/anim-clip/examples/triceratops_sit/build_sit.py --
      <assets>/geckolib/models/entity/triceratops.geo.json <work>/sit.blend <work>/render

<assets> = common/src/main/resources/assets/projectnublar. It writes <work>/sit.blend, <work>/sit_mcblend.json and
side / rear / front / top frames of every fourth frame in <work>/render.

1. Body, tail and head come from the timing tracks below (the seated pose was blocked in Blockbench: seat_pose.json).
   The tracks and seat_pose.json are Blockbench EDITOR values; fk_pose converts them to file values once.
2. A tail segment is lifted when its far end would go deeper under the ground than its tolerance (measured on the mesh).
3. The hind feet are planted with Blender IK (foot target empties, one shuffle step per foot), feet kept flat.
   The forelegs use a two-bone solve with an authored elbow flex.
4. Blender bakes the constrained pose to plain keys (nla.bake, visual keying) for the mcblend export.
5. It prints a contact row per tick (with the hips and shoulder heights: the landing curve), the planted-foot slide,
   the landing recovery and the export comparison at key times.
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", ".."))      # tools/anim-clip (kit.py)
import bpy  # noqa: E402
from mathutils import Matrix, Vector  # noqa: E402

import kit  # noqa: E402

GEO, OUT, RDIR = sys.argv[sys.argv.index("--") + 1:][:3]
TS = 1.3          # time stretch: the tracks below are written on a 4 s base and play 1.3 times slower
NAME, FPS, LENGTH = "sit", 20, 4.0 * TS
N = int(LENGTH * FPS)
STEP = 2
FRAMES = list(range(1, N + 2, STEP))
SEAT = json.load(open(os.path.join(HERE, "seat_pose.json")))

for _n in ("ankleLeft", "ankleRight"):
    SEAT[_n]["r"] = [0, 0, 0]      # Blender IK holds a locked joint at its rest angle
SEAT["hips"]["p"][1] = -17.1
# exposed-face check: the rump cube is wider than the belly, and its front face showed beside the belly from the
# front once the folded left thigh no longer covered it. The seated thigh sits 1 px further out and forward.
SEAT["thighLeft"]["p"][0] += 1.0
SEAT["thighLeft"]["p"][2] -= 1.0
rig = kit.Rig(GEO)
sc = bpy.context.scene
sc.render.fps = FPS
sc.frame_start, sc.frame_end = 1, N + 1

R, P = {}, {}
# Blockbench editor values. Head leads; most of the head's counter-bend is on the head joint and the neck slides
# out so the frill clears the shoulders; the chest dips and the forelegs flex when the rump lands.
R["hips"] = [(0, [0, 0, 0]), (0.5, [1.5, 0, 0]), (1.5, [17, -2, 9]), (2.45, [30.5, -3, 7.5]), (2.8, [33.6, -3, 7.1]),
             (3.3, [34, -3, 7]), (4, [34, -3, 7])]
P["hips"] = [(0, [0, 0, 0]), (0.45, [0, -0.2, 0.2]), (0.9, [0, -1.6, 1.4]), (1.5, [1.2, -8.5, 3]),
             (2.45, [1.5, -15.0, 4]), (2.8, [1.5, -16.8, 4]), (3.3, [1.5, -17.1, 4]), (4, [1.5, -17.1, 4])]
R["body"] = [(0, [0, 0, 0]), (4, [0, 0, 0])]
R["neck1"] = [(0, [0, 0, 0]), (0.45, [-3, 0, 0]), (1.6, [-6, -1, 0]), (2.8, [-10, 0, 0]), (3.9, [-11, 2.5, 0]), (4, [-11, 2.5, 0])]
R["neck2"] = [(0, [0, 0, 0]), (0.45, [-1, 0, 0]), (1.6, [-2, 0, 0]), (2.8, [-3, 0, 0]), (3.9, [-3, 1, 0]), (4, [-3, 1, 0])]
R["head"] = [(0, [0, 0, 0]), (0.35, [-5, 0, 0]), (1.6, [-8, -1.5, 0]), (2.8, [-13, 0, 0]), (3.9, [-15, 4, -1]), (4, [-15, 4, -1])]
P["neck1"] = [(0, [0, 0, 0]), (0.9, [0, 0, 0]), (1.6, [0, 0.4, -0.9]), (2.6, [0, 0.9, -1.8]), (3.4, [0, 1, -2]),
              (4, [0, 1, -2])]
P["neck2"] = [(0, [0, 0, 0]), (4, [0, 0, 0])]
P["head"] = [(0, [0, 0, 0]), (0.3, [0, 1, -0.5]), (4, [0, 1, -0.5])]
# Tail. From the cube map: Hipsbone (the rump cube), body and tail1 are three children of hips; along the outline
# the rump cube lies between the body and the tail base. The tail leaves the rump in a slope instead of one kink:
# fk_pose tucks the rump cube, raises the tail base and slides the under-tail cube, all on one progress value.
R["tail1"] = [(0, [0, 0, 0]), (0.3, [0, 0, 0]), (0.75, [-6, 0, 0]), (1.5, [-22, 3, 0]), (2.45, [-45, 5, 0]), (2.85, [-56, 6, 0]),
              (4, [-56, 6, 0])]
R["tail2"] = [(0, [0, 0, 0]), (0.5, [0, 0, 0]), (1.0, [-5, 1, 0]), (1.75, [-9, 5, 0]), (2.65, [-15, 9, 0]), (3.1, [-19.4, 12, 0]),
              (4, [-19.4, 12, 0])]
R["tail3"] = [(0, [0, 0, 0]), (0.7, [0, 0, 0]), (1.25, [-5, 1, 0]), (1.95, [3, 5, 0]), (2.85, [16, 11, 0]), (3.3, [26, 16.5, 0]),
              (3.65, [25.1, 16, 0]), (4, [25.1, 16, 0])]
R["tail4"] = [(0, [0, 0, 0]), (0.9, [0, 0, 0]), (1.5, [-5, 1, 0]), (2.15, [3, 3, 0]), (3.05, [14, 9, 0]), (3.5, [22.5, 15, 0]),
              (3.85, [21.1, 14, 0]), (4, [21.1, 14, 0])]
FOLD = {"Left": [(0, 0), (0.55, 0), (1.5, 0.7), (2.5, 1.0), (4, 1.0)],
        "Right": [(0, 0), (1.5, 0), (2.1, 0.5), (2.7, 1.0), (4, 1.0)]}
TAIL1_END = -56.0
# the shin slides up to 1 px along its length while the leg folds (it kept a bind-hidden face covered)
CALF_Z = {"Left": [(0, 0), (1.8, 0), (2.1, 1.0), (2.3, 1.0), (2.6, 0), (4, 0)],
          "Right": [(0, 0), (2.45, 0), (2.8, 1.0), (4, 1.0)]}
IKFADE = {"Left": (2.35, 2.6), "Right": (2.55, 2.8)}
STEPWIN = {"Left": (0.65, 1.05), "Right": (1.75, 2.15)}
LEG = {s: ["thigh" + s, "calf" + s, "ankle" + s, "foot%sRear" % s] for s in ("Left", "Right")}
TAIL = ["tail1", "tail2", "tail3", "tail4"]
FRONT = {s: ["delt" + s, "bicep" + s, "forearm" + s, "foot%sFront" % s] for s in ("Left", "Right")}
# each fore foot walks back under the shoulder as the animal sits back, between the hind steps: (start, end in base time, sideways px, back px)
# extra elbow bend in degrees (base time): none while the weight shifts, a slow load as the rump goes down,
# a little more at the landing, then a slow ease to a braced leg
ELBOW = [(0, 0), (1.2, 0), (2.2, 4), (2.8, 6), (3.6, 3), (4, 3)]
FSTEP = {"Left": (1.25, 1.62, 1.0, 5.6), "Right": (2.28, 2.66, -1.4, 5.0)}


def fk_pose(t):
    t = t / TS
    pose = {}
    for b, k in R.items():
        pose.setdefault(b, {})["r"] = kit.track(k, t)
    for b, k in P.items():
        pose.setdefault(b, {})["p"] = kit.track(k, t)
    # rump tuck (22 deg), tail-base rise (4 px) and under-tail slide (2.5 px) are driven by how far the tail base
    # has lifted (one cause, one clock), so the faces between them stay covered at every frame, not only at the end
    q = max(0.0, min(1.0, pose["tail1"]["r"][0] / TAIL1_END))
    pose["Hipsbone"] = {"r": [-22.0 * q, 0, 0]}
    pose["tail1"]["p"] = [0, 4.0 * q, 0]
    # under-tail cube: no tuck; it slides 2.5 px back under the tail base and fills the V between the rump corner and
    # the tail's front corner (underside profile check: notch 10.8 -> 0.7 px2, 2.85 -> 0.55 px high)
    # It also drops 0.7 px: seated, nothing reached the ground between the hind foot and the rump corner (a slit of
    # sky 3 px long and 0.4 px high from the side). The cube ends 0.3 px under the ground. Its front and rear faces
    # show more for it (exposed-face lines 147 -> 359 and 90 -> 275 px): that is the plug in the slit.
    pose["tailUnder"] = {"r": [0, 0, 0], "p": [0, -0.7 * q, 2.5 * q]}
    # the belly chain is rigid with the body: pitched up 34 deg its rear cubes sag onto the ground ("bloated").
    # It tucks up with the pitch, so the underline runs straight from the forelegs to the haunch.
    hp = max(0.0, min(1.0, pose["hips"]["r"][0] / 34.0))
    pose["belly"] = {"r": [-10.0 * hp, 0, 0]}     # -13 read as sucked in, -6 as sagging too much (lead); -10 between
    drop = min(1.0, pose["hips"]["p"][1] / SEAT["hips"]["p"][1])
    for s, names in LEG.items():
        g = kit.pchip(FOLD[s], t)
        for n in names[:3]:
            pose[n] = {"r": [v * g for v in SEAT[n]["r"]]}
        pose[names[1]]["p"] = [0, 0, kit.pchip(CALF_Z[s], t)]
        pose[names[0]]["p"] = [v * drop for v in SEAT[names[0]]["p"]]
    # the tracks and seat_pose.json are Blockbench editor values; the file (and kit) flip rotation x, y and position x
    for v in pose.values():
        if "r" in v:
            v["r"] = [-v["r"][0], -v["r"][1], v["r"][2]]
        if "p" in v:
            v["p"] = [-v["p"][0], v["p"][1], v["p"][2]]
    return pose


def far_low(b):
    """Lowest point (px) of the far half of a tail segment: the end away from its joint. The near end can sit a
    little under the ground when the rump does; rotating the segment cannot lift that end, so it is not tested."""
    head = rig.arm.pose.bones[b].head
    pts = []
    for o in rig.cube.get(b, []):
        mw = o.matrix_world
        pts += [mw @ v.co for v in o.data.vertices]
    pts.sort(key=lambda p: (p - head).length)
    far = pts[len(pts) // 2:]
    return min(p.z for p in far) * kit.S


# how far under the ground the far end of each tail segment may sit. The tail base is solved with the rump and the
# under-tail cube (exposed-face check); lifting it out of a 2 px sink pulls it off those cubes, so it is left alone.
TAIL_TOL = {"tail1": -2.6, "tail2": -0.6, "tail3": -0.3, "tail4": -0.3}


def clamp_tail(pose):
    """Lift a tail segment (base first) only when its far end is deeper under the ground than its tolerance."""
    for b in TAIL:
        tol = TAIL_TOL[b]
        rig.set_pose(pose)
        if far_low(b) >= tol:
            continue
        x0 = pose[b]["r"][0]
        lo, hi = x0, x0
        for _ in range(8):
            hi += 2.0
            pose[b]["r"][0] = hi
            rig.set_pose(pose)
            if far_low(b) >= tol:
                break
        for _ in range(8):
            mid = (lo + hi) / 2
            pose[b]["r"][0] = mid
            rig.set_pose(pose)
            if far_low(b) >= tol:
                hi = mid
            else:
                lo = mid
        pose[b]["r"][0] = hi
    return pose


# ---- stand and seat foot transforms ------------------------------------------------------------------------------
rig.set_pose({})
M0 = {s: rig.arm.pose.bones[LEG[s][3]].matrix.copy() for s in LEG}
for s in LEG:      # seat thigh height: the FK seat pose must put the foot joint at standing height, so IK can reach it
    lo, hi = -22.0, -4.0
    for _ in range(24):
        mid = (lo + hi) / 2
        SEAT[LEG[s][0]]["p"][1] = mid
        rig.set_pose(fk_pose(LENGTH))
        z = rig.arm.pose.bones[LEG[s][3]].matrix.to_translation().z
        if z > M0[s].to_translation().z:
            hi = mid
        else:
            lo = mid
    print("SEAT thigh p y", s, round(mid, 2))
rig.set_pose(fk_pose(LENGTH))
M1 = {s: rig.arm.pose.bones[LEG[s][3]].matrix.copy() for s in LEG}


def foot_target(s, t):
    t = t / TS
    a, b = M0[s].to_translation(), M1[s].to_translation()
    b = Vector((b.x, b.y, a.z))
    t0, t1 = STEPWIN[s]
    u = min(1.0, max(0.0, (t - t0) / (t1 - t0)))
    e = u * u * (3 - 2 * u)
    p = a.lerp(b, e)
    p.z += (1.5 / kit.S) * math.sin(math.pi * u)
    return p


# ---- 1 + 2: FK poses with the tail clamp (no action assigned while measuring) ------------------------------------
POSES = [clamp_tail(fk_pose((f - 1) / FPS)) for f in FRAMES]
for b in TAIL:      # smooth the clamp so it cannot flicker, never below the clamped value
    xs = [p[b]["r"][0] for p in POSES]
    sm = xs[:]
    for i in range(1, len(xs) - 1):
        sm[i] = max(xs[i], (xs[i - 1] + 2 * xs[i] + xs[i + 1]) / 4)
    for p, v in zip(POSES, sm):
        p[b]["r"][0] = v

POSES = [clamp_tail(p) for p in POSES]
ATT = {s: rig.rest["shoulder"].inverted() @ rig.rest[FRONT[s][0]].to_translation() for s in FRONT}
rig.set_pose({})
F0 = {s: rig.arm.pose.bones[FRONT[s][3]].matrix.copy() for s in FRONT}
arm = rig.arm
arm.animation_data_create()
act = bpy.data.actions.new(NAME)
arm.animation_data.action = act
prev_q = {}
for f, pose in zip(FRAMES, POSES):
    rig.set_pose(pose, update=False)
    D = rig.desired(pose)
    t_base = (f - 1) / FPS / TS
    for s_ in FRONT:      # foreleg: shoulder carries the upper leg, the elbow flexes, the foot stays or steps (2-bone IK)
        dn, bn, fn, ftn = FRONT[s_]
        S0 = rig.rest[dn].to_translation()
        E0 = rig.rest[fn].to_translation()
        Ft0 = F0[s_].to_translation()
        la, lb = (E0 - S0).length, (Ft0 - E0).length
        t0, t1, dx, dy = FSTEP[s_]
        u = min(1.0, max(0.0, (t_base - t0) / (t1 - t0)))
        e = u * u * (3 - 2 * u)
        Ft = Ft0 + Vector((dx, dy, 0)) * (e / kit.S)
        Ft.z += (1.7 / kit.S) * math.sin(math.pi * u)
        # The leg is nearly straight at rest, so an elbow angle solved from the shoulder-to-foot distance jumps about.
        # The elbow flex is authored instead (ELBOW track, plus a lift during the step); the leg keeps that shape,
        # points from the foot to the shoulder, and the upper leg rides in the shoulder cubes for the difference.
        th0 = (E0 - S0).angle(Ft0 - E0)
        off = 0.0 if s_ == "Left" else 0.1
        phi = kit.pchip(ELBOW, t_base - off) + 7.0 * math.sin(math.pi * u)
        th = th0 + math.radians(phi)
        dist = math.sqrt(la * la + lb * lb + 2 * la * lb * math.cos(th))
        dirn = (Ft - D["shoulder"] @ ATT[s_]).normalized()
        S = Ft - dirn * dist
        bend0 = (E0 - S0) - (Ft0 - S0).normalized() * (E0 - S0).dot((Ft0 - S0).normalized())
        bend = (bend0 - dirn * bend0.dot(dirn)).normalized()
        ca = max(-1.0, min(1.0, (la * la + dist * dist - lb * lb) / (2 * la * dist)))
        E = S + dirn * (la * ca) + bend * (la * math.sqrt(max(0.0, 1 - ca * ca)))
        R1 = (E0 - S0).rotation_difference(E - S).to_matrix().to_4x4()
        R2 = (Ft0 - E0).rotation_difference(Ft - E).to_matrix().to_4x4()
        Md = Matrix.Translation(S) @ R1 @ rig.rest[dn].to_3x3().to_4x4()
        loc, q, _ = (rig.rest[dn].inverted() @ Md).decompose()
        arm.pose.bones[dn].location, arm.pose.bones[dn].rotation_quaternion = loc, q
        Mb = Md @ rig.rel_rest[bn]
        arm.pose.bones[bn].location, arm.pose.bones[bn].rotation_quaternion = (0, 0, 0), (1, 0, 0, 0)
        Mf = Matrix.Translation(E) @ R2 @ rig.rest[fn].to_3x3().to_4x4()
        loc, q, _ = ((Mb @ rig.rel_rest[fn]).inverted() @ Mf).decompose()
        arm.pose.bones[fn].location, arm.pose.bones[fn].rotation_quaternion = loc, q
    for pb in arm.pose.bones:
        q = pb.rotation_quaternion.copy()
        if pb.name in prev_q and prev_q[pb.name].dot(q) < 0:
            q.negate()
            pb.rotation_quaternion = q
        prev_q[pb.name] = q
        pb.keyframe_insert("location", frame=f)
        pb.keyframe_insert("rotation_quaternion", frame=f)
if act.slots:
    arm.animation_data.action_slot = act.slots[0]

# ---- 3: IK foot targets ---------------------------------------------------------------------------------------------
for s, names in LEG.items():
    e = bpy.data.objects.new("tgt_" + s, None)
    sc.collection.objects.link(e)
    e.rotation_mode = "QUATERNION"
    e.rotation_quaternion = M0[s].to_quaternion()
    for f in FRAMES:
        e.location = foot_target(s, (f - 1) / FPS)
        e.keyframe_insert("location", frame=f)
    foot = arm.pose.bones[names[3]]
    ik = foot.constraints.new("IK")
    ik.target, ik.use_tail, ik.chain_count, ik.iterations = e, False, 3, 500
    f0, f1 = IKFADE[s]      # hand over from IK to the seated FK pose, which reaches the target by construction
    for f in FRAMES:
        t = (f - 1) / FPS / TS
        ik.influence = 1.0 - min(1.0, max(0.0, (t - f0) / (f1 - f0)))
        ik.keyframe_insert("influence", frame=f)
    cr = foot.constraints.new("COPY_ROTATION")
    cr.target, cr.owner_space, cr.target_space = e, "WORLD", "WORLD"
    ankle, calf = arm.pose.bones[names[2]], arm.pose.bones[names[1]]
    ankle.lock_ik_x = ankle.lock_ik_y = ankle.lock_ik_z = True
    calf.lock_ik_y = calf.lock_ik_z = True

for s, names in FRONT.items():
    e = bpy.data.objects.new("fflat_" + s, None)
    sc.collection.objects.link(e)
    e.rotation_mode = "QUATERNION"
    e.rotation_quaternion = F0[s].to_quaternion()
    cr = arm.pose.bones[names[3]].constraints.new("COPY_ROTATION")
    cr.target, cr.owner_space, cr.target_space = e, "WORLD", "WORLD"
    # while the foot is in the air it tips with the forearm (a foot held flat there shows the forearm's underside)
    t0, t1 = FSTEP[s][0], FSTEP[s][1]
    for f in FRAMES:
        u = min(1.0, max(0.0, ((f - 1) / FPS / TS - t0) / (t1 - t0)))
        cr.influence = 1.0 - 0.9 * math.sin(math.pi * u)
        cr.keyframe_insert("influence", frame=f)

# the IK effector is the ankle bone's tail, not the foot joint: move each target by that offset until the joint is on it
for f in FRAMES:
    sc.frame_set(f)
    for s, names in LEG.items():
        e = bpy.data.objects["tgt_" + s]
        want = foot_target(s, (f - 1) / FPS)
        e.location = want
        for _ in range(8):
            bpy.context.view_layer.update()
            pf = arm.pose.bones[names[3]]
            e.location = e.location + (want - pf.head)
        e.keyframe_insert("location", frame=f)

# ---- 4: bake ----------------------------------------------------------------------------------------------------------
for o in bpy.context.view_layer.objects:
    o.select_set(False)
arm.select_set(True)
bpy.context.view_layer.objects.active = arm
bpy.ops.object.mode_set(mode="POSE")
bpy.ops.pose.select_all(action="SELECT")
bpy.ops.nla.bake(frame_start=1, frame_end=N + 1, step=STEP, only_selected=False, visual_keying=True,
                 clear_constraints=True, use_current_action=True, bake_types={"POSE"})
bpy.ops.object.mode_set(mode="OBJECT")
act = arm.animation_data.action
# Deep in the fold the IK answer flips between two solutions from key to key (the shin swung 30 deg back and forth).
# Smooth the baked hind-leg curves over +-2 keys (0.2 s) in that span; the feet stay planted within about half a pixel.
_legs = {n for names in LEG.values() for n in names[:3]}
_f0, _f1 = 1.7 * TS * FPS + 1, 3.3 * TS * FPS + 1
for layer in act.layers:
    for strip in layer.strips:
        for cb in strip.channelbags:
            for fc in cb.fcurves:
                if not any(('pose.bones["%s"]' % n) in fc.data_path for n in _legs):
                    continue
                kps = sorted(fc.keyframe_points, key=lambda k: k.co.x)
                vals = [k.co.y for k in kps]
                for _ in range(2):
                    new = vals[:]
                    for i in range(2, len(vals) - 2):
                        if _f0 <= kps[i].co.x <= _f1:
                            new[i] = (vals[i - 2] + 2 * vals[i - 1] + 3 * vals[i] + 2 * vals[i + 1] + vals[i + 2]) / 9
                    vals = new
                for k, v in zip(kps, vals):
                    d = v - k.co.y
                    k.co.y = v
                    k.handle_left.y += d
                    k.handle_right.y += d
                fc.update()
# ---- checks: every tick ---------------------------------------------------------------------------------------------
# These are the Blender-side audits (contact, planted feet, landing, export). Exposed faces, seams, jank and cubes
# pushed through are measured on the exported clip in the live Blockbench app (__checks, tools/anim-clip/README.md).
print("CHECK frame t  footL(low, px from target) footR(...)  forefeet low  hips_h shoulder_h  tail_low body_low")
BODY = [n for n in rig.order if not n.startswith("tail") and "Rear" not in n and "Front" not in n]
FEET = {LEG[s][3]: STEPWIN[s] for s in LEG}
FEET.update({FRONT[s][3]: FSTEP[s][:2] for s in FRONT})
last, slide, floor, rise = {}, {n: (0.0, 0.0) for n in FEET}, {}, {}
for f in range(1, N + 2):
    sc.frame_set(f)
    bpy.context.view_layer.update()
    t = (f - 1) / FPS
    row = []
    for s, names in LEG.items():
        h = arm.pose.bones[names[3]].matrix.to_translation()
        row.append("%5.2f %4.2f" % (rig.lowest([names[3]])[0], (h - foot_target(s, t)).length * kit.S))
    for s, names in FRONT.items():
        row.append("F%4.1f" % (rig.lowest([names[3]])[0]))
    for n, (t0, t1) in FEET.items():      # horizontal move of a foot in one tick, outside its step (the step window
        # is widened by one tick before and two after, where the foot is still rolling on or off)
        h = arm.pose.bones[n].matrix.to_translation()
        planted = not (t0 * TS - 0.05 <= t <= t1 * TS + 0.1)
        if n in last and planted:
            d = math.hypot(h.x - last[n].x, h.y - last[n].y) * kit.S
            if d > slide[n][0]:
                slide[n] = (d, t)
        last[n] = h.copy()
    hs = []
    for n in ("hips", "shoulder"):        # landing: once the descent is under way the height may only go down;
        z = arm.pose.bones[n].matrix.to_translation().z * kit.S      # recovery = height above the lowest point so far
        hs.append(z)
        if t > 1.5 * TS:
            floor[n] = min(floor.get(n, z), z)
            if z - floor[n] > rise.get(n, (0.0, 0.0))[0]:
                rise[n] = (z - floor[n], t)
    tl = rig.lowest(TAIL)
    bl = rig.lowest(BODY)
    print("CHECK %3d %4.2f  %s  %s  " % (f, t, row[0], row[1]) + row[2] + " " + row[3]
          + "  h %6.2f %6.2f  tail %5.2f %s  body %5.2f %s" % (hs[0], hs[1], tl[0], tl[1], bl[0], bl[1]))
for n, (d, t) in sorted(slide.items()):
    print("SLIDE %-14s worst %.2f px in one tick at %.2f s (limit 0.4)%s" % (n, d, t, "  FAIL" if d >= 0.4 else ""))
for n in ("hips", "shoulder"):
    d, t = rise.get(n, (0.0, 0.0))
    print("LANDING %-9s largest recovery above its lowest point after %.2f s: %.2f px at %.2f s (limit 0.05)%s"
          % (n, 1.5 * TS, d, t, "  FAIL" if d > 0.05 else ""))

kit.setup_look(sc)
cams = [kit.camera(sc, "side", (20, 0.6, 2.6), (0, 0.6, 1.2), 8.0),
        kit.camera(sc, "rear34", (9, 12, 4), (0, 0.3, 1.0), 6.6),
        kit.camera(sc, "front34", (9, -12, 4), (0, 0.3, 1.0), 6.6),
        kit.camera(sc, "top", (0, 0.3, 20), (0, 0.31, 0), 8.0)]
kit.render_frames(sc, cams, list(range(1, N + 2, 4)), RDIR)
OUT = os.path.abspath(OUT)
os.makedirs(os.path.dirname(OUT), exist_ok=True)
EXPORT = os.path.join(os.path.dirname(OUT), "sit_mcblend.json")
kit.mcblend_export(arm, NAME, N, FPS, EXPORT)
if not kit.check_export(rig, EXPORT, FPS)[2]:
    print("EXPORT DOES NOT MATCH THE BAKE")
bpy.ops.wm.save_as_mainfile(filepath=OUT)
print("SAVED", OUT)
