"""Build the open-clip inventory from the Art list.

Reads docs/plan/art-list.md, keeps every dinosaur animation row that is not Done,
maps it to a clip type and writes tools/anim-refs/inventory.json plus a readable
table. Run again after the Art list changes:  python tools/anim-refs/inventory.py
"""
import json, re, collections, pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
SPECIES = ["Tyrannosaurus", "Velociraptor", "Dilophosaurus", "Triceratops", "Brachiosaurus", "Gallimimus"]
# first match wins
TYPES = [
    ("crouch_leap", r"crouch|pounce"), ("rear_feed", r"hind legs"), ("ground_peck", r"peck"),
    ("guard_nest", r"guard nest"), ("hatch", r"hatch"), ("yawn", r"yawn"), ("sneeze", r"sneeze"),
    ("startled", r"startled"), ("limp", r"limp"), ("threat_display", r"threat display|snarl"),
    ("frill", r"frill"), ("rest_idle", r"rest idle"), ("get_up", r"get up"), ("sleep", r"sleep"),
    ("sit", r"^sit"), ("rest_down", r"^rest"), ("turn", r"turn"), ("swim", r"swim"), ("jump", r"jump"),
    ("stalk", r"stalk"), ("sentry", r"sentry"), ("curious", r"curious"), ("death", r"death"),
    ("injured_flinch", r"injured|flinch"), ("shake_body", r"shake body"), ("shake_head", r"head shake|shake head"),
    ("scratch", r"scratch"), ("sniff_ground", r"sniff ground"), ("sniff_air", r"sniff air"), ("look", r"look"),
    ("attack", r"attack"), ("roar", r"roar"), ("call", r"call"), ("speak", r"speak"), ("drink", r"drink"),
    ("eat", r"eat"), ("idle", r"idle"), ("run", r"^run"), ("walk", r"^walk"), ("tranquilised", r"tranq"),
    ("clip_set", r"clip set"),
]

def clip_type(asset):
    a = asset.lower()
    for t, rx in TYPES:
        if re.search(rx, a):
            return t
    return "other"

def main():
    thing = sec = None
    rows = []
    for line in (ROOT / "docs/plan/art-list.md").read_text(encoding="utf-8").split("\n"):
        if line.startswith("## "):
            thing, sec = line[3:].strip(), None
        elif line.startswith("### "):
            sec = line[4:].strip()
        elif (line.startswith("|") and thing in SPECIES and sec and sec.lower().startswith("animations")
              and not line.startswith(("| ---", "| Asset"))):
            c = [x.strip() for x in line.strip("|").split("|")]
            if len(c) >= 5 and not c[2].startswith(("Done", "No art", "Not in Beta")):
                rows.append(dict(species=thing, table=sec, asset=c[0], clip_type=clip_type(c[0]),
                                 used_for=c[1], status=c[2], feature=c[3], where=c[4]))
    out = pathlib.Path(__file__).parent
    (out / "inventory.json").write_text(json.dumps(rows, indent=1), encoding="utf-8")
    grid = collections.defaultdict(dict)
    for r in rows:
        short = {"Missing": "M", "Placeholder": "P", "To check in game": "C", "Needs export": "E",
                 "Needs conversion": "V", "Blocked": "B"}.get(re.split(r"[,(]", r["status"])[0].strip(), "?")
        grid[r["clip_type"]][r["species"]] = grid[r["clip_type"]].get(r["species"], "") + short
    md = ["# Open animation clips by type", "",
          "Made by `tools/anim-refs/inventory.py` from `docs/plan/art-list.md`. Do not edit by hand.", "",
          "M = Missing, P = Placeholder, V = Needs conversion, E = Needs export, C = To check in game, B = Blocked. "
          "Two letters = two rows (for example the Velociraptor Nublar and Sorna models).", "",
          "| Clip type | " + " | ".join(SPECIES) + " |", "| --- |" + " --- |" * len(SPECIES)]
    order = sorted(grid, key=lambda t: -sum("M" in v or "P" in v for v in grid[t].values()))
    for t in order:
        md.append(f"| `{t}` | " + " | ".join(grid[t].get(s, "") for s in SPECIES) + " |")
    md += ["", "## Rows", "", "| Species | Asset | Type | Status | Used for | Where / reference |", "| --- | --- | --- | --- | --- | --- |"]
    md += [f"| {r['species']} | {r['asset']} | `{r['clip_type']}` | {r['status']} | {r['used_for']} | {r['where']} |" for r in rows]
    (ROOT / "research_notes/Animation clip references/00_inventory.md").write_text("\n".join(md) + "\n", encoding="utf-8")
    print(len(rows), "open rows,", len(grid), "clip types")

if __name__ == "__main__":
    import sys as _sys
    _sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    main()
