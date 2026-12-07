"""Find motion references for a species and clip, or show inventory coverage."""
import argparse
from collections import Counter, defaultdict
import html
import json
import re

from records import CLIPS, HERE, SPECIES, VERIFIED, load_records, source_link, valid_clip

ALIASES = {"Tyrannosaurus": r"tyrannosaurus|t\.?[ -]?rex",
           "Velociraptor": r"velociraptor", "Dilophosaurus": r"dilophosaurus",
           "Triceratops": r"triceratops", "Brachiosaurus": r"brachiosaurus",
           "Gallimimus": r"gallimimus"}


def fits(record, species):
    return species in record["species"] or "all" in record["species"]


def ranked(records, species, clip, tier=None):
    def order(record):
        exact = species in record["species"] and re.search(
            rf"\b(?:{ALIASES[species]})\b", record["subject"], re.I)
        # a time that a second reader checked ranks first inside its tier
        # beat times re-read from frames rank first, then a source check by a second model
        trust = 0 if record.get("timing_checked") else 1 if record.get("checked_by") else 2
        return record["tier"], trust, VERIFIED.index(record["verified"]), not exact, record["id"]

    return sorted((r for r in records if clip in r["clip_types"] and fits(r, species)
                   and (tier is None or r["tier"] == tier)), key=order)


def clip_ids(records, inventory):
    return sorted(set(CLIPS) | {c for r in records for c in r["clip_types"]}
                  | {row["clip_type"] for row in inventory})


def inventory_rows():
    return json.loads((HERE / "inventory.json").read_text(encoding="utf-8"))


def md_text(value):
    text = html.escape(str(value), quote=False).replace("\n", " ").replace("\r", " ")
    return re.sub(r"([\\|`*_\[\]])", r"\\\1", text)


def table(headers, rows, markdown):
    if markdown:
        lines = [headers, ["---"] * len(headers), *rows]
        return ["| " + " | ".join(md_text(v) for v in row) + " |" for row in lines]
    widths = [max(len(str(v)) for v in col) for col in zip(headers, *rows)]
    return ["  ".join(str(v).ljust(w) for v, w in zip(row, widths)).rstrip()
            for row in [headers, *rows]]


def coverage(records, inventory, markdown=False):
    counts = Counter()
    a_pairs = set()
    for r in records:
        if r["tier"] in ("A", "B"):
            for species in SPECIES:
                if fits(r, species):
                    for clip in set(r["clip_types"]):
                        counts[clip, species] += 1
                        if r["tier"] == "A":
                            a_pairs.add((clip, species))
    rows = [[clip, *(counts[clip, s] for s in SPECIES)] for clip in clip_ids(records, inventory)]
    lines = ["Tier A/B records", "", *table(["Clip type", *SPECIES], rows, markdown)]
    missing = defaultdict(list)
    for row in inventory:
        if (row["clip_type"], row["species"]) not in a_pairs:
            missing[row["species"], row["table"]].append(row["asset"])
    total = sum(map(len, missing.values()))
    lines.extend(["", f"Open inventory rows without tier A ({total})", ""])
    for (species, section), assets in missing.items():
        label = species if section == "Animations" else f"{species} ({section})"
        line = label + " — " + ", ".join(assets)
        lines.append("- " + md_text(line) if markdown else line)
    return "\n".join(lines)


def time_range(record):
    start, end = record["start"], record["end"]
    if start is None and end is None:
        return record["where_in_source"] or "Time unspecified"
    return f"{start if start is not None else '?'} – {end if end is not None else '?'}"


def record_lines(r, markdown):
    marks = [r["tier"], r["verified"]]
    if r.get("timing_checked"):
        marks.append(f"beat times re-read by {r['timing_checked']}")
    elif r.get("checked_by"):
        marks.append(f"source checked by {r['checked_by']}, beat times first-pass" if r["verified"] != "file"
                     else f"file checked by {r['checked_by']}")
    elif r["verified"] in ("frames", "transcript") and r["beats"]:
        marks.append("beat times first-pass")
    title = f"{r['id']} ({', '.join(marks)})"
    detail = f"{', '.join(r['species'])} — {r['subject']}"
    label = f"{r['source']} — {r['title']} ({time_range(r)})"
    link = source_link(r)
    if markdown:
        # Angle-bracket destinations preserve parentheses in source URLs.
        link = link.replace("<", "%3C").replace(">", "%3E")
        lines = ["### " + md_text(title), "", md_text(detail), "",
                 f"[{md_text(label)}](<{link}>)"]
    else:
        lines = [title, detail, label, link]
    if r["beats"]:
        rows = [[b["t"], b["what"]] for b in r["beats"]]
        zero = (f"Beat 0 is at {r['action_start']} s in the source video." if r.get("action_start") is not None
                else "Beats are sampled values of the clip file, not hand-set keys, unless the record says so."
                if r["verified"] == "file" else "")
        lines += ["", *([zero] if zero else []), *table(["Beat (s)", "Motion"], rows, markdown)]
    for key in ("take", "avoid", "notes"):
        if key == "notes" and not r[key]:
            continue
        value = r[key] or "—"
        lines += ["", f"**{key.title()}** {md_text(value)}" if markdown else f"{key.title()}: {value}"]
    return lines


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("species", nargs="?", type=str.capitalize, choices=SPECIES)
    parser.add_argument("clip_type", nargs="?")
    parser.add_argument("--tier", choices=["A", "B", "C"])
    parser.add_argument("--md", action="store_true")
    parser.add_argument("--coverage", action="store_true")
    args = parser.parse_args()
    if args.coverage and (args.species or args.clip_type or args.tier):
        parser.error("--coverage takes only --md")
    records = load_records()
    if args.coverage:
        print(coverage(records, inventory_rows(), args.md))
    else:
        if not args.species or not valid_clip(args.clip_type):
            parser.error("supply a species and a clip type from the brief or proposal:<name>")
        matches = ranked(records, args.species, args.clip_type, args.tier)
        print("\n\n".join("\n".join(record_lines(r, args.md)) for r in matches)
              or "No matching records.")


if __name__ == "__main__":
    import sys as _sys
    _sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    main()
