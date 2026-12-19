"""Translate Yarn intermediary names (class_1234, method_5678, field_9012) to Yarn names.

Reads a Yarn v2 tiny file (net.fabricmc:yarn:<mc>+build.N:v2, mappings/mappings.tiny).
Usage: python yarn_lookup.py <mappings.tiny> <name> [<name> ...]
Prints one line per name: intermediary, kind, owner class, Yarn name.
"""
import sys


def load(path):
    names = {}
    owner = None
    with open(path, encoding="utf-8") as f:
        next(f)
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if parts[0] == "c":
                owner = parts[2].replace("/", ".")
                inter = parts[1].split("/")[-1]
                names[inter] = ("class", "", owner)
                # nested classes: class_6910$class_6912 -> also index class_6912
                if "$" in inter:
                    names.setdefault(inter.split("$")[-1], ("class", "", owner))
            elif len(parts) >= 5 and parts[1] in ("m", "f") and parts[0] == "":
                kind = "method" if parts[1] == "m" else "field"
                names.setdefault(parts[3], (kind, owner, parts[4]))
    return names


def main(path, *queries):
    names = load(path)
    for q in queries:
        kind, owner, named = names.get(q, ("?", "", "not found"))
        print(f"{q}\t{kind}\t{owner}\t{named}")


if __name__ == "__main__":
    main(*sys.argv[1:])
