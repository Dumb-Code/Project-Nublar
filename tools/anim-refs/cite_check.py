"""Check that record ids cited in Markdown files exist in tools/anim-refs/refs/*.jsonl.

    python tools/anim-refs/cite_check.py <file.md> [<file.md> ...]

Prints each cited id that is unknown, and each cited record that is tier C.
An id is a back-ticked word that ends in -NN (two digits) or holds a * wildcard and starts with a known prefix. Exit code 1 on an unknown id.
"""
import glob, json, pathlib, re, sys

HERE = pathlib.Path(__file__).parent

def load():
    recs = {}
    for f in glob.glob(str(HERE / "refs" / "*.jsonl")):
        for line in open(f, encoding="utf-8"):
            try:
                r = json.loads(line)
                recs[r["id"]] = r
            except (ValueError, KeyError):
                pass
    return recs

def main():
    recs = load()
    prefixes = {i.split("-")[0] for i in recs}
    bad = 0
    for path in sys.argv[1:]:
        text = pathlib.Path(path).read_text(encoding="utf-8")
        for cid in sorted(set(re.findall(r"`([a-z0-9]+(?:-[a-z0-9_*]+)+)`", text))):
            if not (re.search(r"-\d\d$", cid) or ("*" in cid and cid.split("-")[0] in prefixes)):
                continue
            if "*" in cid:
                rx = re.compile("^" + re.escape(cid).replace(r"\*", ".*") + "$")
                if not any(rx.match(i) for i in recs):
                    print(f"{path}: no record matches {cid}"); bad += 1
            elif cid not in recs:
                near = [i for i in recs if i.rsplit("-", 1)[0] == cid.rsplit("-", 1)[0]][:3]
                print(f"{path}: unknown id {cid}" + (f" (near: {', '.join(near)})" if near else "")); bad += 1
            elif recs[cid]["tier"] == "C":
                print(f"{path}: {cid} is tier C (idea only)")
    print("unknown ids:", bad)
    sys.exit(1 if bad else 0)

if __name__ == "__main__":
    import sys as _sys
    _sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    main()
