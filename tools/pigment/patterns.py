"""The six patch patterns of piebald and vitiligo: the reference of PatchMask (F2.4, Task 8).

Everything is plain arithmetic on doubles (+ - * / and square root) and 64-bit integer hashing, so another
language gives the same blocks. A strength is 0 to 255 per block of 4 x 4 texels. README.md has the rules.
"""
import numpy as np

KINDS = ("extremities", "splashes", "rounded_spots", "mottled", "frosting", "face_first")
# Seeds and coverage that an animal can roll (the approved pictures of 2026-12-21).
RANGES = {
    "extremities": ((3, 7), (0.50, 0.75)),
    "splashes": ((12, 30), (0.12, 0.30)),
    "rounded_spots": ((10, 25), (0.60, 0.80)),
    "mottled": ((40, 100), (0.45, 0.70)),
    "frosting": ((100, 255), (0.20, 0.45)),
    "face_first": ((5, 12), (0.08, 0.25)),
}
# (share of the touched blocks, strength), weakest first; the shares and steps of the approved pictures
SPLASH_STEPS = ((0.44, 64), (0.22, 102), (0.20, 128), (0.14, 255))
FROST_STEPS = ((0.16, 51), (0.17, 77), (0.20, 102), (0.34, 128), (0.10, 191), (0.03, 255))
FROST_MEAN = sum(share * strength for share, strength in FROST_STEPS) / 255
FULL = ((1.0, 255),)

REGIONS = (
    ("head", ("head", "snout", "jaw", "lowerjaw", "forehead", "eye", "crest", "cheek", "teeth", "horn", "frill", "beak")),
    ("neck", ("neck", "throat", "dewalp", "quills")),
    ("tail", ("tail", "undertail")),
    ("foot", ("foot", "toe", "claw", "leftindex", "leftmiddle", "leftring", "rightindex", "rightmiddle", "rightring", "rightarm")),
    ("lower", ("calf", "ankle", "forearm", "legmiddle", "leglower", "armright2", "armleft2")),
    ("upper", ("thigh", "bicep", "delt", "legupper", "armright", "armleft")),
    ("torso", ("hips", "chest", "belly", "shoulder", "body", "pubis", "lowerbody")),
)
MASK = (1 << 64) - 1


def region_of(bone, parents):
    """By the start of the bone's name; a bone with another name has the region of its parent."""
    while bone is not None:
        name = bone.lower()
        for region, starts in REGIONS:
            if name.startswith(starts):
                return region
        bone = parents.get(bone)
    return "torso"


def mix(value):
    """splitmix64 on unsigned 64-bit integers."""
    with np.errstate(over="ignore"):
        z = np.asarray(value, np.uint64) + np.uint64(0x9E3779B97F4A7C15)
        z = (z ^ (z >> np.uint64(30))) * np.uint64(0xBF58476D1CE4E5B9)
        z = (z ^ (z >> np.uint64(27))) * np.uint64(0x94D049BB133111EB)
        return z ^ (z >> np.uint64(31))


def hashed(seed, salt, x=0, y=0, z=0):
    """0 to 1 (never 1), from the seed, a salt and three integers."""
    h = mix(np.uint64(seed & MASK))
    for part in (salt, x, y, z):
        h = mix(h ^ np.asarray(part, np.int64).astype(np.uint64))
    return (h >> np.uint64(11)).astype(np.float64) / 9007199254740992.0


def noise(points, cell, seed, salt):
    """Smooth value noise of -1 to 1 on a lattice of this cell size."""
    q = points / cell
    low = np.floor(q)
    f = q - low
    f = f * f * (3 - 2 * f)
    n = low.astype(np.int64)
    total = np.zeros(len(points))
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1):
                weight = (f[:, 0] if i else 1 - f[:, 0]) * (f[:, 1] if j else 1 - f[:, 1]) * (f[:, 2] if k else 1 - f[:, 2])
                total = total + weight * hashed(seed, salt, n[:, 0] + i, n[:, 1] + j, n[:, 2] + k)
    return 2 * total - 1


class Body:
    """What a pattern asks of a model: the region of each block, how far it lies from the white ends, the eyes."""

    def __init__(self, surface, parents, eyes):
        """eyes: True for each block that holds a texel of the eyes layer."""
        self.points = p = surface.points
        self.count = len(p)
        self.scale = np.sqrt(self.count / 28149.0)  # 1 on the Tyrannosaurus, on which the pictures were approved
        names = {b: region_of(b, parents) for b in dict.fromkeys(surface.bones)}
        region = np.array([names[b] for b in surface.bones])
        self.head = region == "head"
        down = np.array([f_normal(f)[1] for f in surface.faces])[surface.owner] < -0.5
        front = np.array([f_normal(f)[2] for f in surface.faces])[surface.owner] < -0.5
        self.muzzle = p[self.head][:, 2].min()
        self.back_of_head = p[self.head][:, 2].max()
        self.eye_points = [p[eyes & (p[:, 0] > 0)].mean(0), p[eyes & (p[:, 0] <= 0)].mean(0)]
        # core: 0 at the feet, the belly, the face and the tail tip, 1 along the back
        core = np.zeros(self.count)
        trunk = np.isin(region, ("torso", "tail"))
        slice_ = np.floor(p[:, 2] / 4).astype(int)
        height = np.zeros(self.count)
        for s in np.unique(slice_[trunk]):
            at = trunk & (slice_ == s)
            low, high = p[at][:, 1].min(), p[at][:, 1].max()
            height[at] = (p[at][:, 1] - low) / (high - low + 1.0)
        self.height = height
        core[trunk] = np.where(down, 0.0, 0.25 + 0.75 * height)[trunk]
        tail = region == "tail"
        start, end = p[tail][:, 2].min(), p[tail][:, 2].max()
        along = np.clip((p[:, 2] - start) / (end - start), 0, 1)
        core[tail] = (core * (1 - along))[tail]
        neck, upper = region == "neck", region == "upper"
        head_length = self.back_of_head - self.muzzle
        d = p - p[self.head].mean(0)
        behind = np.clip(np.sqrt((d * d).sum(1)) / head_length - 0.6, 0, 1)  # 0 at the head, 1 a head length on
        core[neck] = (np.where(down | front, 0.35, 0.85) * (0.5 + 0.5 * behind))[neck]
        low, high = p[upper][:, 1].min(), p[upper][:, 1].max()
        core[upper] = (0.15 + 0.6 * (p[:, 1] - low) / (high - low))[upper]
        core[region == "lower"] = 0.12
        core[self.head] = 0.45 * ((p[:, 2] - self.muzzle) / (self.back_of_head - self.muzzle))[self.head]
        self.core = core
        self.feet = np.where(region == "foot", 1.4, np.where(region == "lower", 1.0, 0.0))
        self.limb = np.isin(region, ("foot", "lower", "upper"))
        self.top = np.where(trunk | (region == "neck"), np.where(down | front, 0, np.where(trunk, height, 0.6)), 0)
        # 0 at the muzzle, 1 when a sixth of the skin lies nearer to it: a small head and a long neck count by area
        d = p - p[self.head & (p[:, 2] < self.muzzle + 0.28 * head_length)].mean(0)
        away = np.empty(self.count)
        away[np.argsort((d * d).sum(1), kind="stable")] = np.arange(self.count) / (0.174 * self.count)
        self.away = away
        self.chest = (region == "torso") & (p[:, 2] < np.median(p[region == "torso"][:, 2])) | (region == "neck") & front


def f_normal(face):
    n = np.cross(face["d"], face["r"])
    return n / np.sqrt(n @ n)


def spread(body, count, seed, salt, weight):
    """Seed points on the skin: of 12 candidates each time the one that is farthest from the earlier ones."""
    chosen = []
    for i in range(count):
        c = np.minimum((hashed(seed, salt, i, np.arange(12)) * body.count).astype(np.int64), body.count - 1)
        far = np.full(12, 1.0)
        if chosen:
            gap = body.points[c][:, None] - body.points[chosen][None]
            far = np.sqrt((gap * gap).sum(2)).min(1)
        chosen.append(int(c[np.argmax(far * weight[c])]))
    return chosen


def fields(body, chosen, seed, salt, small, large, stretch=1.0):
    """The strongest of the seeds at each block: 1 at a seed's centre, 0 at its edge, below 0 outside.

    small, large: the range of the radii. stretch: a seed's longest axis against its other two."""
    best = np.full(body.count, -1e9)
    for i, at in enumerate(chosen):
        radius = small + (large - small) * hashed(seed, salt, i, 1)
        v = np.array([2 * hashed(seed, salt, i, a) - 1 for a in (2, 3, 4)]) * [0.5, 0.6, 1.0] + [0, 0, 1e-6]
        v = v / np.sqrt(v @ v)
        d = body.points - body.points[at]
        along = d @ v
        square = (d * d).sum(1)
        far = np.sqrt(np.maximum(square - along * along, 0) + (along / stretch) * (along / stretch))
        best = np.maximum(best, 1 - far / radius)
    return best


def share_of(score, share, steps):
    """The blocks with the highest score, `share` of all: the strongest step goes to the highest."""
    order = np.argsort(-score, kind="stable")
    out = np.zeros(len(score), np.uint8)
    touched = int(np.floor(share * len(score) + 0.5))
    start = 0
    done = 0.0
    for part, strength in reversed(steps):
        done += part
        end = min(touched, int(np.floor(done * touched + 0.5)))
        out[order[start:end]] = strength
        start = end
    out[order[start:touched]] = steps[0][1]
    return out


def score_of(body, kind, seed, seeds):
    """Higher turns white earlier. The score does not depend on the coverage, so a mask only grows with it."""
    p, k = body.points, body.scale
    ragged = lambda size, salt: noise(p, size * k, seed, salt)
    flat = np.ones(body.count)
    if kind == "extremities":
        islands = fields(body, spread(body, seeds, seed, 1, 0.05 + body.core * body.core), seed, 2, 9 * k, 17 * k, 1.6)
        return -(1.05 * body.core + 0.55 * np.maximum(islands, -0.6) + 0.26 * ragged(9, 3) + 0.14 * ragged(3.2, 4))
    if kind == "splashes":
        weight = 0.3 + 0.7 * np.maximum(body.core, 0.6 * body.head)
        marks = fields(body, spread(body, seeds, seed, 1, weight), seed, 2, 4 * k, 7 * k, 2.4)
        return np.maximum(marks, -1.5) + 0.28 * ragged(6, 3) + 0.14 * ragged(3, 4) + 0.7 * tip(body)
    if kind == "rounded_spots":
        spots = fields(body, spread(body, seeds, seed, 1, flat - 0.4 * body.feet), seed, 2, 4.5 * k, 8.5 * k, 1.15)
        return -(np.maximum(spots, -3) + 0.14 * ragged(3.4, 4) + 1.6 * body.feet)
    if kind == "mottled":
        spots = fields(body, spread(body, seeds, seed, 1, 0.5 + 0.5 * body.top), seed, 2, 4 * k, 8.5 * k, 1.35)
        return -(np.maximum(spots, -2) + 0.55 * ragged(6.5, 3) + 0.15 * ragged(3.2, 4) + 0.75 * body.top + 0.35 * body.chest)
    if kind == "frosting":
        marks = fields(body, spread(body, seeds, seed, 1, 0.6 + 0.4 * near_head(body)), seed, 2, 2.6 * k, 6 * k, 1.5)
        return 0.45 * np.maximum(marks, -1.5) + 0.42 * ragged(10, 3) + 0.30 * ragged(5, 4) + 0.75 * near_head(body)
    if kind == "face_first":
        back = body.away
        patches = fields(body, spread(body, seeds, seed, 1, np.where(back < 1.8, 1 / (0.4 + back), 1e-4)), seed, 2, 4 * k, 8 * k, 1.3)
        out = patches - 0.55 * back + 0.30 * ragged(6, 3) + 0.22 * ragged(3, 4)
        freckles = fields(body, spread(body, 6 + seeds, seed, 5, np.where(back < 1.3, 1, 1e-4)), seed, 6, 1.2 * k, 2.2 * k)
        out = np.where(freckles > 0, out - 2.5, out)
        out = np.where(body.limb, out - 5, out)
        out = np.where(tip(body) > 0, np.maximum(out, 3 * (tip(body) > 0.35) + 2 * tip(body) - 1), out)
        for eye in body.eye_points:
            d = p - eye
            ring = 1 - np.sqrt((d * d).sum(1)) / (4.8 * k)
            out = np.where(ring > 0.12 + 0.3 * ragged(3, 7), 6 + ring, out)
        return out
    raise ValueError(kind)


def tip(body):
    """1 at the tip of the muzzle, 0 from a quarter of the head on."""
    reach = 0.28 * (body.back_of_head - body.muzzle)
    return np.where(body.head, np.clip(1 - (body.points[:, 2] - body.muzzle) / reach, 0, 1), 0)


def near_head(body):
    """1 on the head, falling to 0 over 1.6 head lengths behind it (in 3D, so a long neck counts by its length)."""
    middle = body.points[body.head].mean(0)
    d = body.points - middle
    far = np.sqrt((d * d).sum(1)) / (body.back_of_head - body.muzzle)
    return np.clip(1.6 - 0.8 * far, 0, 1)


def patch_mask(body, kind, seed, seeds, coverage):
    """The strength of each block, 0 to 255. Coverage: the share of blocks that is touched; for frosting the mean strength."""
    score = score_of(body, kind, seed, seeds)
    if kind == "frosting":
        return share_of(score, min(1.0, coverage / FROST_MEAN), FROST_STEPS)
    return share_of(score, coverage, SPLASH_STEPS if kind == "splashes" else FULL)


def at_step(body, kind, seed, seeds, coverage, step, steps=16):
    """Vitiligo at a spread step. A later step holds every block of an earlier one, at least as strong."""
    return patch_mask(body, kind, seed, seeds, coverage * step / steps)
