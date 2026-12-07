"""Measure authored transform keys and list their rig bones."""
from collections import defaultdict
import json
import re

from records import HERE, NOTES, ROOT, SPECIES

ASSETS = ROOT / "common/src/main/resources/assets/projectnublar/geckolib"
DEPTH = 99  # whole tree: an animator needs the jaw, head and tail-tip bones
CHAINS = {
    "body/hips": r"body|hips",
    "neck": r"neck\d*",
    "head": r"head(?:\d+|lower|a)?",
    "jaw": r"(?:jaw(?:lower|upper)?|(?:lower|upper)jaw)\d*[a-d]?",
    "tail": r"tail\d*",
}


def rig(bones, depth_limit=DEPTH):
    children = defaultdict(list)
    for bone in bones:
        children[bone.get("parent")].append(bone["name"])
    tree, groups = [], {}

    def visit(name, depth, ancestors):
        # Follow the actual skeleton. This excludes accessories such as neck flaps
        # and tail sheets that share a prefix with a chain.
        for chain, pattern in CHAINS.items():
            if re.fullmatch(pattern, name, re.I):
                parent_chains = {"head": ("neck", "head", "body/hips"), "jaw": ("head", "jaw"),
                                 "neck": ("neck", "body/hips"), "tail": ("tail", "body/hips")}
                if chain == "body/hips" or not ancestors or ancestors[-1] in parent_chains[chain]:
                    groups[name] = chain
                    ancestors = (*ancestors, chain)
                break
        if depth <= depth_limit:
            tree.append("  " * depth + name)
        for child in children[name]:
            visit(child, depth + 1, ancestors)

    for root in children[None]:
        visit(root, 0, ())
    return tree, groups


def components(value):
    """Yield numeric components and MoLang strings, ignoring interpolation metadata."""
    if isinstance(value, dict):
        for key in ("vector", "pre", "post"):
            if key in value:
                yield from components(value[key])
    elif isinstance(value, list):
        for item in value:
            yield from components(item)
    elif isinstance(value, str) or type(value) in (float, int):
        yield value


def keyframes(channel):
    if not isinstance(channel, dict) or any(k in channel for k in ("vector", "pre", "post")):
        yield 0.0, channel
        return
    for key, value in channel.items():
        try:
            time = float(key)
        except ValueError:
            continue
        yield time, value


def measure(clip, groups):
    peaks = dict.fromkeys(CHAINS)
    times, keyed = [], []
    strings = 0
    for bone, channels in clip.get("bones", {}).items():
        before = len(times)
        for channel in ("position", "rotation", "scale"):
            if channel not in channels:
                continue
            for time, value in keyframes(channels[channel]):
                times.append(time)
                for component in components(value):
                    if isinstance(component, str):
                        strings += 1
                    elif channel == "rotation" and bone in groups:
                        chain = groups[bone]
                        peaks[chain] = max(peaks[chain] or 0, abs(component))
        if len(times) > before:
            keyed.append(bone)
    last = max(times, default=None)
    length = clip.get("animation_length")
    inferred = length is None and last is not None and last > 0
    if inferred:
        length = last
    return {"length_s": length, "length_from_last_key": inferred, "loop": clip.get("loop", False),
            "bones_keyed": keyed, "keys": len(times),
            "keys_per_second": round(len(times) / length, 3) if length else None,
            "first_key_s": min(times, default=None), "last_key_s": last,
            "peak_rotation_deg": peaks, "skipped_strings": strings}


def collect():
    results = {}
    for species in SPECIES:
        stem = "tyrannosaurus_rex" if species == "Tyrannosaurus" else species.lower()
        geo = ASSETS / f"models/entity/{stem}.geo.json"
        animation = ASSETS / f"animations/entity/{stem}.animation.json"
        bones = json.loads(geo.read_text(encoding="utf-8"))["minecraft:geometry"][0]["bones"]
        clips = json.loads(animation.read_text(encoding="utf-8"))["animations"]
        tree, groups = rig(bones)
        results[species] = {
            "tree_depth_limit": DEPTH, "bone_tree": tree,
            "chains": {c: [b for b in groups if groups[b] == c] for c in CHAINS},
            "clips": {name: measure(clip, groups) for name, clip in clips.items()}}
    return results


def markdown(results):
    lines = ["# Animation house numbers", "",
             "Each transform channel counts once per timestamp. A constant counts at 0 s. "
             "Peaks are absolute local rotation components in degrees. String components are counted and skipped. "
             "A dash means there was no measurable value. An asterisk marks a length taken from the last key.",
             "", "Rig trees show every bone under its parent."]
    for species, result in results.items():
        lines += ["", f"## {species}", "", "```text", *result["bone_tree"], "```", ""]
        for chain, bones in result["chains"].items():
            lines.append(f"- {chain} — " + ", ".join(bones))
        lines += ["", "| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | "
                  "Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |",
                  "|" + " --- |" * 14]
        for name, c in result["clips"].items():
            length = c["length_s"]
            if c["length_from_last_key"]:
                length = f"{length}\\*"
            values = [f"`{name}`", length, json.dumps(c["loop"]).strip('"'), len(c["bones_keyed"]),
                      c["keys"], c["keys_per_second"], c["first_key_s"], c["last_key_s"],
                      *c["peak_rotation_deg"].values(), c["skipped_strings"]]
            lines.append("| " + " | ".join("—" if v is None else str(v) for v in values) + " |")
    return "\n".join(lines) + "\n"


def main():
    results = collect()
    (HERE / "house_numbers.json").write_text(json.dumps(results, indent=2) + "\n", encoding="utf-8")
    (NOTES / "01_house_numbers.md").write_text(markdown(results), encoding="utf-8")
    print(f"{len(results)} rigs, {sum(len(r['clips']) for r in results.values())} clips")


if __name__ == "__main__":
    main()
