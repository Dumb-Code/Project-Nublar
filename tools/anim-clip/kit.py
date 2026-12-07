"""Shared Blender-side kit for agent clips (runs inside Blender 5.2 with mcblend).

Pose values are animation-file values (Bedrock signs, degrees, pixels). They are NOT the numbers the Blockbench
keyframe panel shows: file rotation = [-x, -y, z] and file position = [-x, y, z] of the editor value. Convert once,
where editor values enter a script (see examples/triceratops_sit/build_sit.py, fk_pose).
Conversions to Blender are the ones verified on the Gallimimus drink and the 2026-12-04 drafts (mcblend XZY Euler).
"""
import json
import math
import os

import bpy
from mathutils import Euler, Matrix, Vector

S = 16.0


def pchip(keys, t):
    """Monotone cubic through (time, value) keys; held at both ends. No overshoot between keys."""
    if t <= keys[0][0]:
        return keys[0][1]
    if t >= keys[-1][0]:
        return keys[-1][1]
    n = len(keys)
    xs = [k[0] for k in keys]
    ys = [k[1] for k in keys]
    d = [(ys[i + 1] - ys[i]) / (xs[i + 1] - xs[i]) for i in range(n - 1)]
    m = [0.0] * n
    for i in range(1, n - 1):
        if d[i - 1] * d[i] > 0:
            w1 = 2 * (xs[i + 1] - xs[i]) + (xs[i] - xs[i - 1])
            w2 = (xs[i + 1] - xs[i]) + 2 * (xs[i] - xs[i - 1])
            m[i] = (w1 + w2) / (w1 / d[i - 1] + w2 / d[i])
    for i in range(n - 1):
        if xs[i] <= t <= xs[i + 1]:
            h = xs[i + 1] - xs[i]
            s = (t - xs[i]) / h
            h00 = 2 * s ** 3 - 3 * s ** 2 + 1
            h10 = s ** 3 - 2 * s ** 2 + s
            h01 = -2 * s ** 3 + 3 * s ** 2
            h11 = s ** 3 - s ** 2
            return h00 * ys[i] + h10 * h * m[i] + h01 * ys[i + 1] + h11 * h * m[i + 1]
    return ys[-1]


def track(keys, t):
    """keys: [(time, [x, y, z])] -> [x, y, z] at t."""
    return [pchip([(k[0], k[1][a]) for k in keys], t) for a in range(3)]


class Rig:
    def __init__(self, geo_path):
        geo = json.load(open(geo_path))["minecraft:geometry"][0]
        self.geo = {b["name"]: b for b in geo["bones"]}
        self.arm = next(o for o in bpy.data.objects if o.type == "ARMATURE")
        self.bones = self.arm.data.bones
        self.order = []

        def walk(b):
            self.order.append(b.name)
            for c in b.children:
                walk(c)

        for b in self.bones:
            if b.parent is None:
                walk(b)
        self.rest = {b.name: b.matrix_local.copy() for b in self.bones}
        self.rel_rest = {}
        for b in self.bones:
            p = self.rest[b.parent.name] if b.parent else Matrix.Identity(4)
            self.rel_rest[b.name] = p.inverted() @ self.rest[b.name]
        self.cube = {}
        for o in bpy.data.objects:
            if o.type == "MESH" and o.parent_bone:
                self.cube.setdefault(o.parent_bone, []).append(o)
        for pb in self.arm.pose.bones:
            pb.rotation_mode = "QUATERNION"

    def subtree(self, name):
        out = [name]
        for c in self.bones[name].children:
            out += self.subtree(c.name)
        return out

    @staticmethod
    def mc_euler_matrix(deg):
        r0, r1, r2 = (math.radians(v) for v in deg)
        return Euler((r0, r2, -r1), "XZY").to_matrix().to_4x4()

    @staticmethod
    def matrix_mc_euler(m):
        e = m.to_euler("XZY")
        return [math.degrees(e.x), -math.degrees(e.z), math.degrees(e.y)]

    def bind_check(self):
        worst = (0.0, None)
        for n in self.order:
            g = self.geo[n].get("rotation", [0, 0, 0])
            got = self.matrix_mc_euler(self.rel_rest[n])
            d = max(abs(((a - b) + 180) % 360 - 180) for a, b in zip(got, g))
            if d > worst[0]:
                worst = (d, n)
        return worst

    def desired(self, pose):
        D = {}
        for n in self.order:
            b = self.bones[n]
            g = self.geo[n].get("rotation", [0, 0, 0])
            pr = pose.get(n, {})
            r = pr.get("r", [0, 0, 0])
            p = pr.get("p")
            rot = [a + float(v) for a, v in zip(g, r)]
            t = self.rel_rest[n].to_translation()
            if p is not None:
                t = t + Vector((float(p[0]), float(p[2]), float(p[1]))) / S
            L = Matrix.Translation(t) @ self.mc_euler_matrix(rot)
            D[n] = (D[b.parent.name] if b.parent else Matrix.Identity(4)) @ L
        return D

    def set_pose(self, pose, update=True):
        D = self.desired(pose)
        for n in self.order:
            b = self.bones[n]
            pb = self.arm.pose.bones[n]
            base = D[b.parent.name] @ self.rel_rest[n] if b.parent else self.rest[n]
            loc, q, _ = (base.inverted() @ D[n]).decompose()
            pb.location = loc
            pb.rotation_quaternion = q
            pb.scale = (1, 1, 1)
        if update:
            bpy.context.view_layer.update()
        return D

    def lowest(self, names):
        """(lowest height in px, bone) over the cubes of the named bones, in the current evaluated pose."""
        best = (1e9, None)
        for n in names:
            for o in self.cube.get(n, []):
                mw = o.matrix_world
                z = min((mw @ v.co).z for v in o.data.vertices) * S
                if z < best[0]:
                    best = (z, n)
        return best

    def clip_values(self, name):
        """Animation-file values (rot, pos) of a bone from the current evaluated pose (constraints included)."""
        pb = self.arm.pose.bones[name]
        par = pb.parent.matrix if pb.parent else Matrix.Identity(4)
        rel = par.inverted() @ pb.matrix
        g = self.geo[name].get("rotation", [0, 0, 0])
        e = self.matrix_mc_euler(rel)
        rot = [((a - b) + 180) % 360 - 180 for a, b in zip(e, g)]
        d = (rel.to_translation() - self.rel_rest[name].to_translation()) * S
        return rot, [d.x, d.z, d.y]


def setup_look(scene, bg=(0.56, 0.70, 0.85)):
    """Workbench render with the texture, flat studio light and a ground plane."""
    scene.render.engine = "BLENDER_WORKBENCH"
    sh = scene.display.shading
    sh.light = "STUDIO"
    sh.color_type = "TEXTURE"
    sh.show_cavity = False
    sh.show_shadows = False
    sh.show_object_outline = False
    scene.view_settings.view_transform = "Standard"
    scene.render.film_transparent = False
    if scene.world is None:
        scene.world = bpy.data.worlds.new("w")
    scene.world.color = bg
    sh.background_type = "WORLD"
    if "ground" not in bpy.data.objects:
        bpy.ops.mesh.primitive_plane_add(size=40, location=(0, 0, -0.001))
        g = bpy.context.active_object
        g.name = "ground"
        m = bpy.data.materials.new("groundmat")
        m.diffuse_color = (0.78, 0.72, 0.55, 1)
        g.data.materials.append(m)
        g.color = (0.78, 0.72, 0.55, 1)


def camera(scene, name, loc, target, ortho_scale):
    cam = bpy.data.objects.get(name)
    if cam is None:
        cd = bpy.data.cameras.new(name)
        cam = bpy.data.objects.new(name, cd)
        scene.collection.objects.link(cam)
    cam.data.type = "ORTHO"
    cam.data.ortho_scale = ortho_scale
    cam.data.clip_end = 1000
    cam.location = loc
    d = Vector(target) - Vector(loc)
    cam.rotation_euler = d.to_track_quat("-Z", "Y").to_euler()
    return cam


def render_frames(scene, cams, frames, out_dir, w=480, h=300):
    """Render each frame from each camera; returns {(frame, cam): path}."""
    os.makedirs(out_dir, exist_ok=True)
    scene.render.resolution_x, scene.render.resolution_y = w, h
    scene.render.resolution_percentage = 100
    scene.render.image_settings.file_format = "PNG"
    out = {}
    for f in frames:
        scene.frame_set(f)
        for c in cams:
            scene.camera = c
            p = os.path.join(out_dir, "%s_%04d.png" % (c.name, f))
            scene.render.filepath = p
            bpy.ops.render.render(write_still=True)
            out[(f, c.name)] = p
    return out


def bind_frame0(arm):
    """Key the bind pose at frame 0, held: mcblend writes every key as an offset from frame 0."""
    for pb in arm.pose.bones:
        pb.location = (0, 0, 0)
        pb.rotation_quaternion = (1, 0, 0, 0)
        pb.scale = (1, 1, 1)
        pb.keyframe_insert("location", frame=0)
        pb.keyframe_insert("rotation_quaternion", frame=0)
        pb.keyframe_insert("scale", frame=0)
    for layer in arm.animation_data.action.layers:
        for strip in layer.strips:
            for cb in strip.channelbags:
                for fc in cb.fcurves:
                    for kp in fc.keyframe_points:
                        if kp.co.x < 0.5:
                            kp.interpolation = "CONSTANT"


def mcblend_export(arm, name, n_frames, fps, out_json, loop="hold_on_last_frame", interpolation="SMOOTH"):
    """Export the armature's baked action with mcblend. The clip is frames 1..n_frames+1; this function keys the
    bind pose at frame 0 first. interpolation: "SMOOTH" (catmullrom in the file) or "LINEAR". Smooth tangents can
    move a bone between two equal keys; use LINEAR for a clip with held contacts if a render of the export shows it
    (check_export compares key times only and cannot)."""
    import importlib
    import addon_utils
    addon_utils.enable("mcblend", default_set=False)
    mcb = importlib.import_module("mcblend.operator_func")
    from mcblend.operator_func.typed_bpy_access import get_mcblend
    bind_frame0(arm)
    for o in bpy.context.view_layer.objects:
        o.select_set(False)
    arm.select_set(True)
    bpy.context.view_layer.objects.active = arm
    sc = bpy.context.scene
    sc.render.fps = fps
    sc.frame_start, sc.frame_end = 1, n_frames + 1
    props = get_mcblend(arm)
    if len(props.animations) == 0:
        bpy.ops.mcblend.add_animation()
    a = props.animations[props.active_animation]
    a.name = name
    a.loop = loop
    a.interpolation_mode = interpolation
    a.optimize_animation = False
    a.skip_rest_poses = True
    a.frame_start, a.frame_end = 1, n_frames + 1
    with bpy.context.temp_override(object=arm, active_object=arm, selected_objects=[arm]):
        data, warnings = mcb.export_animation(bpy.context, None)
    for w in warnings:
        print("WARN", w)
    os.makedirs(os.path.dirname(os.path.abspath(out_json)), exist_ok=True)
    json.dump(data, open(out_json, "w"), indent=1)
    for k, v in data.get("animations", {}).items():
        print("EXPORT", k, "length", v.get("animation_length"), "loop", v.get("loop"), "bones", len(v.get("bones", {})),
              sorted(v.get("bones", {}))[:40])


def check_export(rig, out_json, fps, max_deg=0.1, max_px=0.05):
    """Compare every exported key with the baked pose at that key's frame (frame 1 = 0 s), rotation and position
    each on its own. A bone or channel that the export leaves out must be at rest (it is compared with zero and
    counted as "absent"). Motion between keys is not compared: judge that on a render. Prints the worst differences
    and FAIL over the limits; returns (worst degrees, worst pixels, ok)."""
    anim = next(iter(json.load(open(out_json))["animations"].values()))
    sc = bpy.context.scene
    bones = anim.get("bones", {})

    def keys(ch):
        return {} if ch is None else ({"0": ch} if isinstance(ch, list) else ch)

    def value(v):
        return v.get("post", v.get("pre")) if isinstance(v, dict) else v

    times = sorted({round(float(t) * fps) for b in bones.values() for c in ("rotation", "position") for t in keys(b.get(c))})
    worst_r, worst_p, n, absent = (0.0, None, 0), (0.0, None, 0), [0, 0], [0, 0]
    for tick in times:
        sc.frame_set(tick + 1)
        bpy.context.view_layer.update()
        t = tick / fps
        for name in rig.order:
            b = bones.get(name, {})
            cr, cp = rig.clip_values(name)
            for c, ch in enumerate(("rotation", "position")):
                ks = keys(b.get(ch))
                if isinstance(b.get(ch), list):
                    ev = b[ch]                        # one constant value for the whole clip
                elif not ks:
                    ev, absent[c] = [0.0, 0.0, 0.0], absent[c] + 1
                else:
                    hit = [k for k in ks if round(float(k) * fps) == tick]
                    if not hit:
                        continue                      # this channel has no key at this tick
                    ev = value(ks[hit[0]])
                n[c] += 1
                if c == 0:
                    g = rig.geo[name].get("rotation", [0, 0, 0])
                    ma = rig.mc_euler_matrix([a + float(v) for a, v in zip(g, ev)])
                    mb = rig.mc_euler_matrix([a + v for a, v in zip(g, cr)])
                    d = math.degrees((ma.inverted() @ mb).to_quaternion().angle)
                    if d > worst_r[0]:
                        worst_r = (d, name, t)
                else:
                    d = max(abs(float(a) - v) for a, v in zip(ev, cp))
                    if d > worst_p[0]:
                        worst_p = (d, name, t)
    ok = worst_r[0] <= max_deg and worst_p[0] <= max_px
    print("EXPORT CHECK (all %d key times; not between keys) rotation: %d compared (%d of them absent = rest), worst "
          "%.3f deg (%s at %.2f s); position: %d compared (%d absent), worst %.3f px (%s at %.2f s)%s"
          % (len(times), n[0], absent[0], worst_r[0], worst_r[1], worst_r[2], n[1], absent[1], worst_p[0], worst_p[1],
             worst_p[2], "" if ok else "  FAIL"))
    return worst_r[0], worst_p[0], ok
