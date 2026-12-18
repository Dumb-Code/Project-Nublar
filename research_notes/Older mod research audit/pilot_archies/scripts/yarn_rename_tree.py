"""Copy a decompiled source tree with Yarn names in place of intermediary ids.

class_1234 becomes the simple Yarn class name, method_/field_ ids become their
Yarn names. Line numbers are kept (one-for-one text replacement on each line).
Usage: python yarn_rename_tree.py <mappings.tiny> <src dir> <out dir>
"""
import re
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from yarn_lookup import load  # noqa: E402

ID = re.compile(r"\b(?:class|method|field)_\d+\b")


def main(tiny, src, out):
    names = load(tiny)

    def sub(m):
        kind, owner, named = names.get(m.group(0), (None, None, None))
        if kind is None:
            return m.group(0)
        return named.rsplit(".", 1)[-1].split("$")[-1] if kind == "class" else named

    src, out = Path(src), Path(out)
    count = 0
    for f in src.rglob("*"):
        dst = out / f.relative_to(src)
        if f.is_dir():
            continue
        dst.parent.mkdir(parents=True, exist_ok=True)
        if f.suffix == ".java":
            text = f.read_text(encoding="utf-8")
            new = ID.sub(sub, text)
            count += len(ID.findall(text))
            dst.write_text(new, encoding="utf-8")
        else:
            shutil.copy2(f, dst)
    print(f"renamed {count} ids")


if __name__ == "__main__":
    main(*sys.argv[1:])
