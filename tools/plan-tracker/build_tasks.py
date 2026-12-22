"""Build the rows for the plan tracker page and the art list page.

Reads docs/plan/engineering-backlog.md and the detailed task plans in
docs/superpowers/plans/, merges status.json, and writes tasks.json and
packages.json into the output folder. Reads docs/plan/art-list.md through
build_art.py and writes art.json. Both pages use the same packages.json and
art.json, so their package ids, statuses and art counts agree.

Run from the repo root:
    python tools/plan-tracker/build_tasks.py <output-folder>

Status rules, in order:
  1. status.json "tasks" names the row id.
  2. The backlog line is ticked "- [x]".
  3. status.json "packages" gives a status for the package and row kind.
  4. Otherwise "To do".
"""
import json
import re
import sys
from pathlib import Path

from build_art import parse_art

ROOT = Path(__file__).resolve().parents[2]
BACKLOG = ROOT / "docs/plan/engineering-backlog.md"
STATUS = Path(__file__).with_name("status.json")

PKG_RE = re.compile(r"^### ((?:M0\.\w+|F\d\.\d+[a-z]?|BH\.\d|R0\d)): (.+)$")
MS_RE = re.compile(r"^## (M\d|Beta hardening|Release 1)\b\.? ?(.*)$")
CHECK_RE = re.compile(r"^- \[( |x|X)\] (.+)$")
TASK_RE = re.compile(r"^### Task (\d+)([a-z]?)[^:]*: (.+)$")
PART_RE = re.compile(r"^([A-Z][\w ]*?)(?: \([^)]*\))?: (.+)$")
NOT_A_PART = {"Uses", "Note"}
WHOLE = "All"
MS_ID = {"Beta hardening": "BH", "Release 1": "R1"}
MS_NAME = {
    "M0": "M0 Port and foundation", "M1": "M1 Fossil to egg", "M2": "M2 Dinosaurs",
    "M3": "M3 Park", "M4": "M4 World and vehicles", "BH": "Beta hardening", "R1": "Release 1",
}


def clean(text):
    text = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", text)
    text = text.replace("**", "").replace("`", "")
    return re.sub(r"\s+", " ", text).strip()


def cap(text, limit=320):
    return text if len(text) <= limit else text[: limit - 1].rstrip() + "…"


def parse_parts(first, bullets):
    """Return {part name: dependency text} for one package, in plan order.

    A package with sub-bullets has one bullet for each part ("Part A: ...", "Contentment: ...").
    "All" is the whole package. "Uses" and "Note" bullets explain and add no dependency.
    """
    parts = {}
    for text in bullets:
        m = PART_RE.match(text)
        if not m:
            raise SystemExit(f"Depends on: this bullet names no part: {text}")
        if m.group(1) not in NOT_A_PART:
            parts[m.group(1)] = m.group(2)
    return parts or {WHOLE: first}


def split_refs(raw, parts_of):
    """Take the "F2.5 part A" references out of a text. Returns them and the rest of the text."""
    refs = []
    for pid, parts in parts_of.items():
        for name in sorted(parts, key=len, reverse=True):
            if name == WHOLE:
                continue
            pattern = re.compile(re.escape(f"{pid} {name}") + r"\b(?! data)", re.I)
            if pattern.search(raw):
                refs.append((pid, name))
                raw = pattern.sub("", raw)
    return refs, raw


def expand_deps(raw, pkg_ids, ms_of, me):
    """Turn a 'Depends on' line into package ids and open decision ids.

    Only the first sentence counts: later sentences describe parts of a package.
    A milestone name means all of its packages and its exit gate.
    """
    deps, blocked = [], []
    blocked += re.findall(r"(D\d+) \(open\)", raw)
    raw = re.split(r"\.\s", raw)[0]
    for a, b in re.findall(r"(F\d\.\d+) to (F\d\.\d+)", raw):
        m, lo, hi = a[1], int(a.split(".")[1]), int(b.split(".")[1])
        deps += [f"F{m}.{n}" for n in range(lo, hi + 1)]
    deps += re.findall(r"M0\.\w+|F\d\.\d+[a-z]?|BH\.\d|R0\d", raw)
    for ms in re.findall(r"\bM\d\b(?!\.\w)", raw):
        deps += [p for p in pkg_ids if ms_of[p] == ms] + [f"{ms}.GATE"]
    if "Beta released" in raw:
        deps += ["BH.2", "BH.GATE"]
    seen = []
    for d in deps:
        if (d in pkg_ids or d.endswith(".GATE")) and d != me and d not in seen:
            seen.append(d)
    return seen, blocked


def parse_backlog():
    lines = BACKLOG.read_text(encoding="utf-8").splitlines()
    packages, rows = [], []
    ms = pkg = None
    section = ""
    in_gate = False
    counters = {}
    scope = []
    i = 0

    def add(owner, kind, text, line_no, ticked=False):
        key = (owner, kind)
        counters[key] = counters.get(key, 0) + 1
        letter = {"Step": "S", "Acceptance": "A", "Gate": "G"}[kind]
        rows.append({
            "id": f"{owner}-{letter}{counters[key]:02d}",
            "milestone": MS_NAME[ms], "package": owner, "kind": kind,
            "section": section, "task": cap(clean(text)), "ticked": ticked,
            "source": f"docs/plan/engineering-backlog.md:{line_no}",
        })

    while i < len(lines):
        line = lines[i]
        n = i + 1
        m = MS_RE.match(line)
        if line.startswith("## "):
            pkg, in_gate, section = None, False, ""
            ms = (MS_ID.get(m.group(1), m.group(1))) if m else None
        elif ms and line.startswith("### "):
            in_gate = line.startswith("### Exit gate")
            section = "Exit gate" if in_gate else ""
            p = PKG_RE.match(line)
            pkg = None
            if p:
                pkg = {"id": p.group(1), "title": clean(p.group(2)), "milestone": MS_NAME[ms],
                       "ms": ms, "size": "", "depends_raw": "", "parts": {WHOLE: ""}, "line": n}
                packages.append(pkg)
        elif ms and line.startswith("#### "):
            section = clean(line[5:])
            in_gate = False
        elif ms and line.startswith("**Exit gate"):
            in_gate, section = True, "Exit gate"
            rest = clean(line.split(":**", 1)[1]) if ":**" in line else ""
            if rest and not rest.endswith(":"):
                add(f"{ms}.GATE", "Gate", rest[0].upper() + rest[1:], n)
        elif ms and in_gate and line.startswith(("**", "Work packages")):
            in_gate = False
        elif ms and in_gate and re.match(r"^\d+\. ", line):
            add(f"{ms}.GATE", "Gate", line.split(". ", 1)[1], n)
        elif ms and pkg and re.match(r"^- \*\*Acceptance[^*]*:\*\* ", line):
            add(pkg["id"], "Acceptance", line.split(":** ", 1)[1], n)
        elif ms and pkg and line.startswith("- **Size:**"):
            pkg["size"] = clean(line.split(":**", 1)[1]).rstrip(".")
        elif ms and pkg and line.startswith("- **Depends on:**"):
            raw = clean(line.split(":**", 1)[1])
            j = i + 1
            first, bullets = raw, []
            while j < len(lines) and lines[j].startswith("  - "):
                bullets.append(clean(lines[j][4:]))
                j += 1
            pkg["depends_raw"] = " ".join([raw, *bullets]).strip()
            pkg["parts"] = parse_parts(first, bullets)
        elif ms and line.startswith("- "):
            c = CHECK_RE.match(line)
            text = c.group(2) if c else line[2:]
            if clean(text).endswith(":"):
                kids, j = [], i + 1
                while j < len(lines) and lines[j].startswith("  "):
                    if lines[j].strip().startswith("- "):
                        kids.append(clean(lines[j].strip()[2:]))
                    j += 1
                text = clean(text) + " " + " · ".join(kids)
            if in_gate:
                add(f"{ms}.GATE", "Gate", text, n)
            elif pkg and section.startswith("Acceptance"):
                add(pkg["id"], "Acceptance", text, n, bool(c and c.group(1) != " "))
            elif pkg and c:
                add(pkg["id"], "Step", text, n, c.group(1) != " ")
            elif pkg and section == "Scope":
                scope.append((pkg["id"], text, n))
        i += 1
    # A package with no checkbox steps takes its Scope bullets as steps.
    with_steps = {r["package"] for r in rows if r["kind"] == "Step"}
    by_id = {p["id"]: p for p in packages}
    for owner, text, n in scope:
        if owner not in with_steps:
            counters[(owner, "Step")] = counters.get((owner, "Step"), 0) + 1
            rows.append({"id": f'{owner}-S{counters[(owner, "Step")]:02d}', "milestone": by_id[owner]["milestone"],
                         "package": owner, "kind": "Step", "section": "Scope", "task": cap(clean(text)),
                         "ticked": False, "source": f"docs/plan/engineering-backlog.md:{n}"})
    have = {r["package"] for r in rows}
    for p in packages:
        if p["id"] not in have:
            rows.append({"id": f'{p["id"]}-S01', "milestone": p["milestone"], "package": p["id"], "kind": "Step",
                         "section": "", "task": "Write this package's scope and task plan. The plan has none yet.",
                         "ticked": False, "source": f'docs/plan/engineering-backlog.md:{p["line"]}'})
    return packages, rows


def parse_plan(pkg, ms, rel_path, label):
    out = []
    for n, line in enumerate((ROOT / rel_path).read_text(encoding="utf-8").splitlines(), 1):
        t = TASK_RE.match(line)
        if t:
            out.append({
                # A letter task keeps its own id and its own range number: 8b = 8.2, 8c = 8.3.
                "id": f"{pkg}-{label}{int(t.group(1)):02d}{t.group(2)}", "milestone": MS_NAME[ms], "package": pkg,
                "kind": "Plan task", "section": f"Task {t.group(1)}{t.group(2)}", "task": cap(clean(t.group(3))),
                "ticked": False, "source": f"{rel_path}:{n}",
                "num": int(t.group(1)) + ((ord(t.group(2)) - ord("a") + 1) / 10 if t.group(2) else 0),
            })
    return out


def part_of(row, parts):
    """The part that a row belongs to, from its section title or its task plan. None = no part named."""
    text = row.get("part") or row["section"]
    for name in sorted(parts, key=len, reverse=True):
        if re.search(rf"\b{re.escape(name)}\b", text, re.I):
            return name
    return None


def label(pid, name):
    if name == WHOLE:
        return pid.replace(".GATE", " exit gate")
    return f"{pid} {name.replace('Part ', 'part ')}"


def find_cycle(graph):
    """Return one circular wait as a list of (package, part), or an empty list."""
    state, path = {}, []

    def visit(node):
        state[node] = "open"
        path.append(node)
        for nxt in graph[node]:
            if state.get(nxt) == "open":
                return path[path.index(nxt):] + [nxt]
            if nxt not in state:
                found = visit(nxt)
                if found:
                    return found
        path.pop()
        state[node] = "closed"
        return []

    for node in graph:
        if node not in state:
            found = visit(node)
            if found:
                return found
    return []


def resolve_parts(packages, ms_of):
    """Turn each part's text into a list of (package, part). Stops the build on a circular wait."""
    ids = [p["id"] for p in packages]
    parts_of = {p["id"]: list(p["parts"]) for p in packages}
    for p in packages:
        p["blocked_by"] = []
        for name, text in p["parts"].items():
            refs, rest = split_refs(re.split(r"\.\s", text)[0], parts_of)
            whole, blocked = expand_deps(rest, ids, ms_of, p["id"])
            p["parts"][name] = refs + [(d, WHOLE) for d in whole]
            p["blocked_by"] += blocked
        p["blocked_by"] = ", ".join(p["blocked_by"])

    graph = {}
    for p in packages:
        for name, deps in p["parts"].items():
            nodes = []
            for pid, part in deps:
                if pid in parts_of:
                    nodes += [(pid, n) for n in ([part] if part != WHOLE else parts_of[pid])]
            graph[(p["id"], name)] = nodes
    cycle = find_cycle(graph)
    if cycle:
        raise SystemExit("Circular wait: " + " -> ".join(label(*node) for node in cycle))


def add_package_status(packages, rows, art):
    """Give each package its task counts, its status, what it waits on and its art counts.

    The status rule is the same as the plan tracker page's "pkg_progress" calc:
    Done, Blocked, In progress (a task is in progress, or some are done and no dependency is
    open), Ready (every dependency done) or Waiting. A package with parts takes the
    dependencies of its first part that is not done, and "waits_on" lists every open part.
    """
    counts, part_counts = {}, {}
    parts_of = {p["id"]: p["parts"] for p in packages}
    ms_name_of = {p["id"]: p["milestone"] for p in packages}
    for r in rows:
        c = counts.setdefault(r["package"], {"total": 0, "Done": 0, "In progress": 0, "Blocked": 0})
        c["total"] += 1
        if r["status"] in c:
            c[r["status"]] += 1
        r["part"] = part_of(r, parts_of[r["package"]]) or ""
        pc = part_counts.setdefault((r["package"], r["part"]), [0, 0])
        pc[0] += r["status"] == "Done"
        pc[1] += 1

    def finished(pid, name=WHOLE):
        c = counts.get(pid)
        if c and c["Done"] == c["total"]:
            return True
        done, total = part_counts.get((pid, name), (0, 0))
        return name != WHOLE and total > 0 and done == total

    for p in packages:
        c = counts.get(p["id"], {"total": 0, "Done": 0, "In progress": 0, "Blocked": 0})
        open_parts = {n: deps for n, deps in p["parts"].items() if not finished(p["id"], n)}
        waits = {n: [d for d in deps if not finished(*d)] for n, deps in open_parts.items()}
        # A finished package keeps the dependencies of all its parts.
        first = next(iter(open_parts.values()), None) or [d for deps in p["parts"].values() for d in deps]
        waiting = next(iter(waits.values()), [])
        p["depends_on"] = ", ".join(dict.fromkeys(d[0] for d in first if d[0] != p["id"]))
        lines = []
        for n, deps in waits.items():
            # An exit gate waits for its whole milestone, so it stands for those packages.
            gates = {ms_name_of[d[0]] for d in deps if d[0].endswith(".GATE")}
            text = ", ".join(label(*d) for d in deps if d[0].endswith(".GATE") or ms_name_of[d[0]] not in gates)
            if n == WHOLE:
                lines += [text] if text else []
            else:
                started = part_counts.get((p["id"], n), (0, 0))[0]
                lines.append(f"{n}: {text or ('in work' if started else 'ready')}")
        p["waits_on"] = "; ".join(lines)
        if c["total"] and c["Done"] == c["total"]:
            status = "Done"
        elif p["blocked_by"] or c["Blocked"]:
            status = "Blocked"
        elif c["In progress"] or (c["Done"] and not waiting):
            status = "In progress"
        else:
            status = "Waiting" if waiting else "Ready"
        mine = [a for a in art if a["package"] == p["id"] and a["counted"]]
        p.update({"status": status, "tasks_done": c["Done"], "tasks_total": c["total"],
                  "art_done": sum(a["status"] == "Done" for a in mine), "art_total": len(mine)})
        p.pop("parts")


def main(out_dir):
    cfg = json.loads(STATUS.read_text(encoding="utf-8"))
    packages, rows = parse_backlog()
    ms_of = {p["id"]: p["ms"] for p in packages}
    for plan in cfg["plans"]:
        tasks = parse_plan(plan["package"], ms_of[plan["package"]], plan["path"], plan["label"])
        for t in tasks:
            t["part"] = plan.get("part", "")
        rows += tasks

    pk = cfg["packages"]
    for r in rows:
        st = cfg["tasks"].get(r["id"])
        note = ""
        if isinstance(st, dict):
            st, note = st["status"], st.get("note", "")
        if not st and r["ticked"]:
            st = "Done"
        if not st and r["kind"] == "Plan task":
            for plan in cfg["plans"]:
                if r["id"].startswith(f'{plan["package"]}-{plan["label"]}'):
                    num = r["num"]
                    st = plan["default"]
                    for rule in plan.get("ranges", []):
                        if rule["from"] <= num <= rule["to"]:
                            st = rule["status"]
        if not st:
            rule = pk.get(r["package"], {})
            st = rule.get(r["kind"], rule.get("all", "To do"))
        r["status"], r["note"] = st, note
        r.pop("ticked", None)
        r.pop("num", None)

    resolve_parts(packages, ms_of)
    for p in packages:
        p["note"] = pk.get(p["id"], {}).get("note", "")
        p["source"] = f'docs/plan/engineering-backlog.md:{p.pop("line")}'
        p.pop("ms")
    gates = sorted({r["package"] for r in rows if r["kind"] == "Gate"})
    order = {name: k for k, name in enumerate(MS_NAME.values())}
    for g in gates:
        ms = g.split(".")[0]
        members = [p["id"] for p in packages if p["milestone"] == MS_NAME[ms]]
        packages.append({"id": g, "title": "Exit gate (playtest)", "milestone": MS_NAME[ms], "size": "",
                         "depends_raw": "Every package of the milestone", "parts": {WHOLE: [(m, WHOLE) for m in members]},
                         "blocked_by": "", "note": "", "source": ""})
    packages.sort(key=lambda p: order[p["milestone"]])

    # Art rows take their milestone from their package. Each package gets its art counts.
    art = parse_art()
    ms_name = {p["id"]: p["milestone"] for p in packages}
    for a in art:
        a["milestone"] = ms_name.get(a["package"], "")
    add_package_status(packages, rows, art)

    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    (out / "art.json").write_text(json.dumps(art, ensure_ascii=False), encoding="utf-8")
    (out / "tasks.json").write_text(json.dumps(rows, ensure_ascii=False), encoding="utf-8")
    (out / "packages.json").write_text(json.dumps(packages, ensure_ascii=False), encoding="utf-8")
    by = {}
    for r in rows:
        by[r["status"]] = by.get(r["status"], 0) + 1
    print(len(packages), "packages,", len(rows), "tasks", by)
    for p in packages:
        mine = [r for r in rows if r["package"] == p["id"]]
        print(f'{p["id"]:9} {len(mine):4}  waits on: {p["waits_on"]}  {("blocked: " + p["blocked_by"]) if p["blocked_by"] else ""}')


if __name__ == "__main__":
    main(sys.argv[1])
