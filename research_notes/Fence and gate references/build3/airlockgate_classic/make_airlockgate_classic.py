# Builds airlockgate_classic.bbmodel from the real JWE3 meshes gat_airlockgate_classic_frame + _doors.
# All sizes are read from the LOD0 mesh (gate_kit.table / piece_verts), in metres, game axes:
# x = depth, y = along the gate, z = up. Model: X = along, Y = up, Z = depth (front = -Z = game -x).
import sys, math
sys.path.insert(0, "../kit")
from gate_kit import BB, S

OY, OZ, OX = 8.073, 0.079, 0.1655      # lowest along end -> X 0, ground (z -0.079) -> Y 0, depth centre -> Z 0
def r(v): return round(v * 4) / 4
def P(x, y, z): return [r((y + OY) * S), r((z + OZ) * S), r((x + OX) * S)]
def Pf(x, y, z): return [(y + OY) * S, (z + OZ) * S, (x + OX) * S]   # unrounded, for rotated parts

COL = {  # one flat swatch per game material
    "posts": "767c84",       # Walls_Posts02_Mat (posts, end blocks, post tops, brackets): dark steel
    "extr": "999892",        # Walls_Extrusions02_Mat (footings, buttresses, curbs, rails, jamb posts): concrete grey
    "girder": "8c939a",      # Girders_Steel_Mat (side bars): steel grey
    "clad": "5f7080",        # Cladding_Painted_Grey_Mat (roof ring, plates, door leaves): dark painted grey
    "steel": "b3b7bb",       # Steel_Generic_Grey001 (sign plates, bolt bar): bright steel
    "powder": "7d838a",      # Powdercoat_Generic_Grey001 (bar housings, loop): powder-coat grey
}
bb = BB("airlockgate_classic", COL)

def box(name, x0, x1, y0, y1, z0, z1, g, c):
    # corner and size are rounded apart, so equal mesh parts get equal sizes
    p, q = Pf(x0, y0, z0), Pf(x1, y1, z1)
    lo = [min(p[i], q[i]) for i in range(3)]; sz = [max(0.25, r(abs(q[i] - p[i]))) for i in range(3)]
    a = [r(v) for v in lo]; b = [a[i] + sz[i] for i in range(3)]
    bb.cube(name, a, b, g, c)

def seg(name, A, B, w, t, axis, g, c, inward=None):
    """Cube along segment A->B (model units, both in the plane normal to `axis`), w = in-plane width,
    t = extent along `axis`. inward = model point; if given, the segment is the cube's outer face."""
    A, B = list(A), list(B)
    i, j = {"Z": (0, 1), "X": (2, 1), "Y": (0, 2)}[axis]
    d = [B[k] - A[k] for k in range(3)]; L = math.hypot(d[i], d[j])
    C = [(A[k] + B[k]) / 2 for k in range(3)]
    if inward is not None:
        n = [0, 0, 0]; n[i], n[j] = -d[j] / L, d[i] / L
        if sum((inward[k] - C[k]) * n[k] for k in range(3)) < 0: n = [-v for v in n]
        C = [C[k] + n[k] * w / 2 for k in range(3)]
    if axis == "Z":
        a = [C[0] - L / 2, C[1] - w / 2, C[2] - t / 2]; b = [C[0] + L / 2, C[1] + w / 2, C[2] + t / 2]
        rot = [0, 0, math.degrees(math.atan2(d[1], d[0]))]
    elif axis == "X":
        a = [C[0] - t / 2, C[1] - w / 2, C[2] - L / 2]; b = [C[0] + t / 2, C[1] + w / 2, C[2] + L / 2]
        rot = [math.degrees(math.atan2(-d[1], d[2])), 0, 0]
    else:
        a = [C[0] - L / 2, C[1] - t / 2, C[2] - w / 2]; b = [C[0] + L / 2, C[1] + t / 2, C[2] + w / 2]
        rot = [0, math.degrees(math.atan2(-d[2], d[0])), 0]
    k = [n for n in range(3) if rot[n]][0]   # the cube is symmetric: keep the angle in -90..90
    rot[k] = (rot[k] + 90) % 180 - 90
    bb.cube(name, [round(v, 3) for v in a], [round(v, 3) for v in b], g, c, origin=[round(v, 3) for v in C], rotation=[round(v, 3) for v in rot])

# ---------------------------------------------------------------- frame
bb.group("frame", [0, 0, 0])
F = "frame"

# end blocks (Walls_Posts02, 1.0 x 1.1 m, chamfered top)
for n, y0, y1, yi0, yi1 in (("end_block_low", -8.073, -7.067, -8.017, -7.120), ("end_block_high", 7.066, 8.072, 7.120, 8.017)):
    box(n + "_body", -0.553, 0.558, y0, y1, -0.079, 0.847, F, "posts")
    box(n + "_top", -0.420, 0.424, yi0, yi1, 0.847, 0.949, F, "posts")
    mid = Pf(0.0, (y0 + y1) / 2, 0.6)
    L = (yi1 - yi0) * S
    for s, xo, xi in (("front", -0.553, -0.420), ("back", 0.558, 0.424)):   # chamfer faces along the gate
        A, B = Pf(xo, (y0 + y1) / 2, 0.847), Pf(xi, (y0 + y1) / 2, 0.949)
        seg(n + "_chamfer_" + s, A, B, 0.5, L, "X", F, "posts", inward=mid)
    Lx = 0.844 * S
    for s, yo, yi in (("end_a", y0, yi0), ("end_b", y1, yi1)):                # chamfer faces at the block ends
        A, B = Pf(0.002, yo, 0.847), Pf(0.002, yi, 0.949)
        seg(n + "_chamfer_" + s, A, B, 0.5, Lx, "Z", F, "posts", inward=mid)

# fence footings and rails (Walls_Extrusions02)
for n, y0, y1 in (("low", -7.471, -2.352), ("high", 2.421, 7.536)):
    box("footing_" + n, -0.397, 0.402, y0, y1, -0.079, 0.798, F, "extr")
    for k, z0 in enumerate((1.705, 2.205, 2.705, 3.205, 3.704, 4.204)):
        box("rail_%s_%d" % (n, k + 1), -0.038, 0.042, y0, y1, z0, z0 + 0.069, F, "extr")
for k, z0 in enumerate((4.704, 5.204, 5.703, 6.203, 6.703, 7.202)):
    box("rail_long_%d" % (k + 1), -0.038, 0.042, -7.471, 7.536, z0, z0 + 0.069, F, "extr")

# posts (Walls_Posts02): collar, I-section shaft (web + 2 flanges), cap, spike, tensioner bar on top, 2 side wires
for n, yc in (("post_1", -7.568), ("post_2", -2.411), ("post_3", 2.429), ("post_4", 7.571)):
    box(n + "_collar", -0.165, 0.165, yc - 0.165, yc + 0.165, 0.949, 1.140, F, "posts")
    box(n + "_web", -0.071, 0.071, yc - 0.065, yc + 0.065, 1.140, 8.112, F, "posts")
    box(n + "_flange_a", -0.125, 0.125, yc - 0.125, yc - 0.065, 1.140, 8.112, F, "posts")
    box(n + "_flange_b", -0.125, 0.125, yc + 0.065, yc + 0.125, 1.140, 8.112, F, "posts")
    box(n + "_cap", -0.165, 0.165, yc - 0.165, yc + 0.165, 8.112, 8.211, F, "posts")
    box(n + "_spike", -0.024, 0.024, yc - 0.024, yc + 0.024, 8.211, 8.338, F, "posts")
    # tensioner bar: round, along the depth; hub r 0.124 (8 facets = 2 cubes), rod r 0.088 to x +-0.40,
    # thin rod r 0.033 to x +-0.70, end knobs r 0.088 at x +-0.60..0.69
    zc = 8.461; X0, Y0 = Pf(0, yc, zc)[0], Pf(0, yc, zc)[1]
    h = r(0.124 * 0.924 * S)
    zf, zb = Pf(-0.160, 0, 0)[2], Pf(0.160, 0, 0)[2]
    bb.cube(n + "_tbar_hub", [X0 - h, Y0 - h, zf], [X0 + h, Y0 + h, zb], F, "posts")
    bb.cube(n + "_tbar_hub_45", [X0 - h, Y0 - h, zf], [X0 + h, Y0 + h, zb], F, "posts", origin=[X0, Y0, (zf + zb) / 2], rotation=[0, 0, 45])
    q = r(0.088 * 0.886 * S); box(n + "_tbar_rod", -0.400, 0.400, yc - q / S, yc + q / S, zc - q / S, zc + q / S, F, "posts")
    q = r(0.033 * 0.886 * S); q = max(q, 0.375)
    box(n + "_tbar_thin", -0.703, 0.702, yc - q / S, yc + q / S, zc - q / S, zc + q / S, F, "posts")
    q = r(0.088 * 0.886 * S)
    box(n + "_tbar_knob_front", -0.690, -0.600, yc - q / S, yc + q / S, zc - q / S, zc + q / S, F, "posts")
    box(n + "_tbar_knob_back", 0.600, 0.690, yc - q / S, yc + q / S, zc - q / S, zc + q / S, F, "posts")
    box(n + "_wire_front", -0.659, -0.599, yc - 0.011, yc + 0.011, 0.426, 8.374, F, "posts")
    box(n + "_wire_back", 0.598, 0.658, yc - 0.011, yc + 0.011, 0.426, 8.374, F, "posts")

# rail clamps on the outer face of the end posts (Walls_Posts02): 2 arms + end plate + collar, at 2 heights
for n, sg in (("low", -1), ("high", 1)):
    for k, (za, zp, zc0) in enumerate(((1.568, 1.531, 1.504), (3.885, 3.848, 3.821))):
        yo, yi = sg * 8.073, sg * 7.648
        box("clamp_%s_%d_arm_a" % (n, k + 1), -0.079, 0.079, yo, yi, za, za + 0.070, F, "posts")
        box("clamp_%s_%d_arm_b" % (n, k + 1), -0.079, 0.079, yo, yi, za + 0.250, za + 0.320, F, "posts")
        box("clamp_%s_%d_plate" % (n, k + 1), -0.050, 0.050, sg * 8.037, sg * 7.951, zp, zp + 0.400, F, "posts")
        box("clamp_%s_%d_collar" % (n, k + 1), -0.088, 0.088, sg * 7.754, sg * 7.513, zc0, zc0 + 0.423, F, "posts")

# airlock side walls (one per side)
for n, sg in (("a", -1), ("b", 1)):
    # buttress block under the fence post (Walls_Extrusions02): core, sloped top, battered ends
    y0, y1 = sorted((sg * 3.871, sg * 2.231))
    yc = (y0 + y1) / 2; Ly = (y1 - y0) * S
    inside = Pf(0.1, yc, 0.4)
    box("buttress_%s_core" % n, -1.385, 1.592, y0, y1, -0.079, 0.879, F, "extr")
    seg("buttress_%s_top" % n, Pf(-1.385, yc, 1.149), Pf(1.592, yc, 0.869), 3.25, Ly, "X", F, "extr", inward=inside)
    seg("buttress_%s_end_front" % n, Pf(-1.542, yc, -0.079), Pf(-1.385, yc, 1.023), 2.0, Ly, "X", F, "extr", inward=inside)
    seg("buttress_%s_end_back" % n, Pf(1.778, yc, -0.079), Pf(1.592, yc, 0.778), 2.0, Ly, "X", F, "extr", inward=inside)
    yb0, yb1 = sorted((sg * 3.907, sg * 2.240))
    box("buttress_%s_base_plate" % n, -1.568, 1.825, yb0, yb1, -0.079, 0.091, F, "extr")
    # curb (Walls_Extrusions02): core, raised top, sloped ends
    y0, y1 = sorted((sg * 2.596, sg * 2.060))
    yc = (y0 + y1) / 2; Ly = (y1 - y0) * S; inside = Pf(0, yc, 0.1)
    box("curb_%s_core" % n, -3.157, 2.826, y0, y1, -0.079, 0.315, F, "extr")
    box("curb_%s_top" % n, -2.975, 2.554, y0, y1, 0.315, 0.508, F, "extr")
    seg("curb_%s_slope_front" % n, Pf(-3.157, yc, 0.315), Pf(-2.975, yc, 0.508), 1.5, Ly, "X", F, "extr", inward=inside)
    seg("curb_%s_slope_back" % n, Pf(2.826, yc, 0.314), Pf(2.554, yc, 0.508), 1.5, Ly, "X", F, "extr", inward=inside)
    # jamb posts (Walls_Extrusions02) and the plates on them (Cladding)
    j0, j1 = sorted((sg * 2.214, sg * 2.074))
    box("jamb_post_%s_front" % n, -2.969, -2.830, j0, j1, 0.508, 4.153, F, "extr")
    box("jamb_post_%s_back" % n, 2.418, 2.558, j0, j1, 0.454, 4.153, F, "extr")
    p0, p1 = sorted((sg * 2.196, sg * 2.090))
    box("jamb_plate_%s_front" % n, -2.832, -2.815, p0, p1, 0.508, 4.153, F, "clad")
    box("jamb_plate_%s_back" % n, 2.401, 2.418, p0, p1, 0.590, 4.153, F, "clad")
    h0, h1 = sorted((sg * 2.077, sg * 2.057))
    box("hinge_plate_%s_front" % n, -2.948, -2.842, h0, h1, -0.079, 4.067, F, "clad")
    box("hinge_plate_%s_back" % n, 2.437, 2.543, h0, h1, -0.079, 4.067, F, "clad")
    # side bars (Girders_Steel), mid post and its 3 brackets to the fence post (Cladding)
    b0, b1 = sorted((sg * 2.168, sg * 2.118))
    for k, z0 in enumerate((0.620, 1.177, 1.842, 2.507, 3.116, 3.722)):
        box("side_bar_%s_%d" % (n, k + 1), -2.839, 2.463, b0, b1, z0, z0 + 0.058, F, "girder")
    m0, m1 = sorted((sg * 2.176, sg * 2.110))
    box("side_mid_post_%s" % n, -0.037, 0.039, m0, m1, -0.079, 4.153, F, "clad")
    k0, k1 = sorted((sg * 2.337, sg * 2.149))
    for k, z0 in enumerate((1.288, 1.974, 2.673)):
        box("side_bracket_%s_%d" % (n, k + 1), -0.029, 0.030, k0, k1, z0, z0 + 0.051, F, "clad")

# roof ring (Cladding): four I-beams (2 flanges + web) and the centre beam
def ibeam(n, x0, x1, y0, y1, web_axis):
    box(n + "_flange_top", x0, x1, y0, y1, 4.330, 4.354, F, "clad")
    box(n + "_flange_bottom", x0, x1, y0, y1, 4.134, 4.158, F, "clad")
    if web_axis == "x":
        xc = (x0 + x1) / 2; box(n + "_web", xc - 0.022, xc + 0.022, y0, y1, 4.158, 4.330, F, "clad")
    else:
        yc = (y0 + y1) / 2; box(n + "_web", x0, x1, yc - 0.022, yc + 0.022, 4.158, 4.330, F, "clad")
ibeam("roof_beam_front", -2.997, -2.815, -2.244, 2.238, "x")
ibeam("roof_beam_back", 2.418, 2.599, -2.244, 2.238, "x")
ibeam("roof_beam_side_a", -2.815, 2.418, -2.244, -2.068, "y")
ibeam("roof_beam_side_b", -2.815, 2.418, 2.060, 2.238, "y")
box("roof_centre_beam", -0.037, 0.039, -2.081, 2.083, 4.168, 4.233, F, "clad")

# ---------------------------------------------------------------- door sets
# One door set (gat_airlockgate_classic_doors), placed at the front and at the back door line.
# Door file: leaf plane at local x 0.002..0.066, hinge joints def_l/r_gateDoor_joint at (x -0.018, y -+2.007).
# Placement: hinge axis on the hinge plates of the side walls (front plate centre x -2.895, back 2.490),
# root height 0.229 from the frame joints def_*_gate_joint. Same orientation at both lines (pure translation).
HZ = 0.229
def door_set(sfx, dx):
    gl, gr, gb = "door_left" + sfx, "door_right" + sfx, "bar" + sfx
    if sfx:
        gl, gr, gb = "door_back_left", "door_back_right", "bar_back"
    bb.group(gl, P(dx - 0.018, -2.007, 2.009 + HZ))
    bb.group(gr, P(dx - 0.018, 2.007, 2.009 + HZ))
    bb.group(gb, P(dx - 0.070, -0.037, 1.603 + HZ))
    def B(n, x0, x1, y0, y1, z0, z1, g, c): box(n, x0 + dx, x1 + dx, y0, y1, z0 + HZ, z1 + HZ, g, c)
    x0, x1 = 0.002, 0.066
    for g, sg in ((gl, -1), (gr, 1)):
        def Y(a, b): return sorted((sg * a, sg * b))
        # leaf frame (Cladding): stiles, rails, mid rail, two diagonal braces
        B(g + "_stile_hinge", x0, x1, *Y(1.979, 1.869), 0.071, 3.656, g, "clad")
        B(g + "_stile_meeting", x0, x1, *Y(0.126, 0.017), 0.071, 3.656, g, "clad")
        B(g + "_rail_top", x0, x1, *Y(1.869, 0.126), 3.549, 3.656, g, "clad")
        B(g + "_rail_bottom", x0, x1, *Y(1.869, 0.126), 0.071, 0.178, g, "clad")
        B(g + "_rail_mid", x0, x1, *Y(1.869, 0.126), 1.485, 1.693, g, "clad")
        xm = (x0 + x1) / 2 + dx; t = 0.75
        for nm, (ya, za), (yb, zb) in (("upper", (1.810, 3.458), (0.189, 1.788)), ("lower", (1.7565, 0.2265), (0.2425, 1.432))):
            A, Bp = Pf(xm, sg * ya, za + HZ), Pf(xm, sg * yb, zb + HZ)
            ext = 0.03 * S; d = [Bp[k] - A[k] for k in range(3)]; L = math.hypot(d[0], d[1])
            A = [A[k] - d[k] / L * ext for k in range(3)]; Bp = [Bp[k] + d[k] / L * ext for k in range(3)]
            seg(g + "_brace_" + nm, A, Bp, 2.5, t, "Z", g, "clad")
        # hinges (Cladding), 4 on the hinge stile
        for k, z0 in enumerate((0.550, 1.479, 2.337, 3.257)):
            B(g + "_hinge_%d" % (k + 1), -0.010, 0.045, *Y(2.032, 1.969), z0, z0 + 0.253, g, "clad")
    # bar housings (Powdercoat) on the front face, one per leaf; hanging loop under the right housing
    B(gl + "_bar_housing", -0.126, 0.017, -0.735, -0.132, 1.492, 1.734, gl, "powder")
    B(gr + "_bar_housing", -0.141, 0.000, 0.271, 1.116, 1.492, 1.734, gr, "powder")
    B(gr + "_loop_side_a", -0.059, -0.022, 0.732, 0.776, 1.284, 1.498, gr, "powder")
    B(gr + "_loop_side_b", -0.059, -0.022, 0.923, 0.967, 1.284, 1.498, gr, "powder")
    B(gr + "_loop_bottom", -0.059, -0.022, 0.732, 0.967, 1.240, 1.284, gr, "powder")
    # sign plates (Steel); the warning decal on them is not modelled
    B(gl + "_sign_plate", -0.020, 0.002, -1.284, -0.288, 2.214, 2.656, gl, "steel")
    B(gr + "_sign_plate", 0.003, 0.025, 0.987, 1.435, 1.867, 2.167, gr, "steel")
    # bolt bar (Steel): the two stacked rods across the leaf joint, one cube
    B(gb + "_rods", -0.105, -0.035, -0.435, 0.417, 1.521, 1.716, gb, "steel")

door_set("", -2.877)       # front line (hinge x -2.895)
door_set("_back", 2.508)   # back line (hinge x 2.490)

import os
if not os.path.exists("airlockgate_classic_full.bbmodel"):   # the full model (cage + fence + concrete), kept as is
    bb.write("airlockgate_classic_full.bbmodel")

# Lead, 2026-12-14: no concrete supports and no fence; the player places the security fence. Only the steel cage
# and the two door sets stay. Nothing kept is moved or resized.
import re
REMOVED = re.compile(r"^(end_block_|footing_|buttress_|curb_"          # concrete: end blocks, footings, buttresses + base plates, curbs
                     r"|rail_|post_\d|clamp_"                          # fence: rails, posts (shaft, cap, tensioner bar, wires), rail clamps
                     r"|side_bracket_)")                               # ties from the cage mid post to the fence post
gone = [e for e in bb.els if REMOVED.match(e["name"])]
ids = {e["uuid"] for e in gone}
bb.els = [e for e in bb.els if e["uuid"] not in ids]
for g in bb.kids: bb.kids[g] = [u for u in bb.kids[g] if u not in ids]
print("removed", len(gone), "cubes")
with open("removed_cubes.txt", "w") as f: f.write("\n".join(e["name"] for e in gone) + "\n")
bb.write("airlockgate_classic.bbmodel")
