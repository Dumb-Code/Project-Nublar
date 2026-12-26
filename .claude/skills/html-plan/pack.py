#!/usr/bin/env python3
"""Pack an htmlplan source page into one self-contained HTML file.

Re-implementation (2026-12-25) of the original pack.mjs, which is not in the repo.
It was rebuilt from the difference between the surviving source and packed pages.

  python3 pack.py page.html [-o page.packed.html] [--root REPO_ROOT]

* htmlplan.css / htmlplan.js (the copies next to this script) are inlined.
* <doc-code src= lines=> gets the excerpt inlined, plus file=, start=, sha=.
* <doc-calls> rows with "@ file:line" get a data-excerpt script (line +/- 6).
* Local images in <doc-shot src=> and <img src=> become data: URIs.
"""
import argparse
import base64
import html
import mimetypes
import re
import subprocess
import sys
from html.parser import HTMLParser
from pathlib import Path

HERE = Path(__file__).resolve().parent
CONTEXT = 6  # lines on each side of a call row's target line


class Tags(HTMLParser):
    """Records the offsets of the tags to rewrite. Skips comments and script text."""

    def __init__(self, text):
        super().__init__(convert_charrefs=False)
        self.starts_of_lines = [0]
        for m in re.finditer("\n", text):
            self.starts_of_lines.append(m.end())
        self.tags = []        # (tag, attrs, start, end)
        self.calls = []       # [start-tag info, source text, end offset, existing excerpt ids]
        self._calls_open = None
        self._in_calls_src = False
        self._last_script = None
        self._has_inline = set()  # start offsets of doc-code tags that already hold a source
        self._codes = []
        self.feed(text)
        self.close()

    def _off(self):
        line, col = self.getpos()
        return self.starts_of_lines[line - 1] + col

    def handle_starttag(self, tag, attrs):
        start = self._off()
        attrs = {k: (v if v is not None else "") for k, v in attrs}
        info = (tag, attrs, start, start + len(self.get_starttag_text()))
        self.tags.append(info)
        if tag == "doc-code":
            self._codes.append(start)
        elif tag == "doc-calls":
            self._calls_open = [info, "", None, set()]
        elif tag == "script":
            plain = attrs.get("type") in ("text/plain", "text/source")
            if self._calls_open and plain:
                if "data-excerpt" in attrs:
                    self._calls_open[3].add(attrs["data-excerpt"])
                else:
                    self._in_calls_src = True
            if self._codes and plain:
                self._has_inline.add(self._codes[-1])
        elif tag == "textarea" and self._codes and "src" in attrs.get("class", "").split():
            self._has_inline.add(self._codes[-1])

    def handle_startendtag(self, tag, attrs):
        self.handle_starttag(tag, attrs)
        self.handle_endtag(tag)

    def handle_data(self, data):
        if self._in_calls_src:
            self._calls_open[1] += data

    def handle_endtag(self, tag):
        if tag == "script":
            self._in_calls_src = False
        elif tag == "doc-code" and self._codes:
            self._codes.pop()
        elif tag == "doc-calls" and self._calls_open:
            self._calls_open[2] = self._off()
            self.calls.append(self._calls_open)
            self._calls_open = None


class Packer:
    def __init__(self, page, root):
        self.page = page
        self.root = root
        self.errors = []
        self.sha = self._git_sha()
        self._cache = {}

    def _git_sha(self):
        try:
            out = subprocess.run(
                ["git", "-C", str(self.root), "rev-parse", "--short=7", "HEAD"],
                capture_output=True, text=True, check=True)
            return out.stdout.strip()
        except (OSError, subprocess.CalledProcessError):
            return ""

    def inside_root(self, path, what):
        full = (self.root / path).resolve()
        if not full.is_relative_to(self.root):
            self.errors.append(f"{what}: '{path}' is outside the root {self.root}")
            return None
        if not full.is_file():
            self.errors.append(f"{what}: source file '{path}' does not exist under {self.root}")
            return None
        return full

    def lines_of(self, path, what):
        full = self.inside_root(path, what)
        if full is None:
            return None
        if full not in self._cache:
            try:
                text = full.read_text(encoding="utf-8-sig")
            except UnicodeDecodeError:
                self.errors.append(f"{what}: '{path}' is not UTF-8 text")
                return None
            lines = text.replace("\r\n", "\n").split("\n")
            if lines and lines[-1] == "":
                lines.pop()
            self._cache[full] = lines
        return self._cache[full]

    def code_edit(self, attrs, start, end, text):
        """Return (offset, offset, replacement) for one <doc-code src=>."""
        src = attrs["src"]
        line_no = text.count("\n", 0, start) + 1
        what = f"{self.page.name}:{line_no}: <doc-code src=\"{src}\">"
        lines = self.lines_of(src, what)
        if lines is None:
            return None
        spec = attrs.get("lines", "").strip()
        first, last = 1, len(lines)
        if spec:
            m = re.fullmatch(r"(\d+)(?:-(\d+))?", spec)
            if not m:
                self.errors.append(f"{what}: bad lines=\"{spec}\" (use N or A-B)")
                return None
            first, last = int(m[1]), int(m[2] or m[1])
            if not 1 <= first <= last <= len(lines):
                self.errors.append(f"{what}: lines {spec} do not exist; '{src}' has {len(lines)} lines")
                return None
        body = "\n".join(lines[first - 1:last])

        tag_text = text[start:end]
        slash = tag_text.endswith("/>")
        tag_text = tag_text[:-2 if slash else -1].rstrip()
        extra = {"file": src, "start": str(first), "sha": self.sha}
        for name, value in extra.items():
            if value and name not in attrs:
                tag_text += f' {name}="{html.escape(value)}"'
        if re.search(r"</script|<!--", body, re.I):
            # A script element cannot hold this text. The runtime also reads textarea.src.
            inline = f'<textarea class="src" hidden>\n{html.escape(body, quote=False)}</textarea>'
        else:
            inline = f'<script type="text/plain">{body}</script>'
        return start, end, tag_text + ">" + inline + ("</doc-code>" if slash else "")

    def calls_edit(self, block, text):
        """Return the data-excerpt scripts to insert before </doc-calls>."""
        (_, _, start, _), source, end, done = block
        line_no = text.count("\n", 0, start) + 1
        out = []
        for row in source.split("\n"):
            if not row.strip() or re.match(r"\s*//", row):
                continue
            added = bool(re.match(r"\+[ \t]", row))
            body = row.strip()
            note = re.search(r"\s(--|—|//)\s", body)
            if note:
                body = body[:note.start()].strip()
            loc = re.search(r"\s@\s*(\S+)$", body) or re.search(
                r"\s((?:[\w.-]+/)*[\w.-]+\.\w+:\d+(?:-\d+)?)$", body)
            if not loc:
                continue
            loc = loc[1]
            m = re.fullmatch(r"(.+?):(\d+)(?:-(\d+))?", loc)
            if loc in done:
                continue
            path = m[1] if m else loc
            if added and not (self.root / path).exists():
                print(f"pack.py: note: no excerpt for proposed row '{loc}' (file does not exist yet)",
                      file=sys.stderr)
                continue
            what = f"{self.page.name}:{line_no}: <doc-calls> row '@ {loc}'"
            lines = self.lines_of(path, what)
            if lines is None or not m:
                continue
            first, last = int(m[2]), int(m[3] or m[2])
            if not 1 <= first <= last <= len(lines):
                self.errors.append(f"{what}: line does not exist; '{path}' has {len(lines)} lines")
                continue
            low = max(1, first - CONTEXT)
            chunk = "\n".join(lines[low - 1:last + CONTEXT])
            if re.search(r"</script|<!--", chunk, re.I):
                self.errors.append(f"{what}: the excerpt holds '</script' or '<!--' and cannot be inlined")
                continue
            done.add(loc)
            sha = f' data-sha="{self.sha}"' if self.sha else ""
            out.append(f'\n<script type="text/plain" data-excerpt="{html.escape(loc)}" '
                       f'data-start="{low}"{sha}>\n{chunk}\n</script>')
        return (end, end, "".join(out)) if out else None

    def image_edit(self, tag, attrs, start, end, text):
        src = attrs.get("src", "")
        if not src or re.match(r"[a-z][a-z0-9+.-]*:|//", src, re.I):
            return None
        # Image paths are relative to the page, as the browser reads them.
        full = (self.page.parent / src).resolve()
        if not full.is_file():
            self.errors.append(f"{self.page.name}: <{tag} src=\"{src}\">: file does not exist")
            return None
        if not (full.is_relative_to(self.root) or full.is_relative_to(self.page.parent)):
            self.errors.append(f"{self.page.name}: <{tag} src=\"{src}\"> is outside the root and the page folder")
            return None
        mime = mimetypes.guess_type(full.name)[0] or "application/octet-stream"
        data = base64.b64encode(full.read_bytes()).decode("ascii")
        new = re.sub(r"""(\ssrc\s*=\s*)("[^"]*"|'[^']*'|[^\s>]+)""",
                     lambda m: f'{m[1]}"data:{mime};base64,{data}"', text[start:end], count=1)
        return start, end, new

    def pack(self):
        text = self.page.read_text(encoding="utf-8-sig").replace("\r\n", "\n")
        parsed = Tags(text)
        css = (HERE / "htmlplan.css").read_text(encoding="utf-8")
        js = (HERE / "htmlplan.js").read_text(encoding="utf-8")
        edits = []
        seen = {"html": False, "css": False, "js": False}
        for tag, attrs, start, end in parsed.tags:
            if tag == "html" and not seen["html"]:
                seen["html"] = True
                if "data-htmlplan-packed" in attrs:
                    self.errors.append(f"{self.page.name} is already packed")
                else:
                    edits.append((start + 5, start + 5, " data-htmlplan-packed"))
            elif tag == "link" and Path(attrs.get("href", "")).name == "htmlplan.css":
                seen["css"] = True
                edits.append((start, end, f"<style data-htmlplan>\n{css}\n</style>"))
            elif tag == "script" and Path(attrs.get("src", "")).name == "htmlplan.js":
                close = re.compile(r"\s*</script\s*>", re.I).match(text, end)
                if not close:
                    self.errors.append(f"{self.page.name}: the htmlplan.js script tag is not closed")
                    continue
                seen["js"] = True
                edits.append((start, close.end(), f"<script data-htmlplan>\n{js}\n</script>"))
            elif tag == "doc-code" and "src" in attrs and start not in parsed._has_inline:
                edits.append(self.code_edit(attrs, start, end, text))
            elif tag in ("doc-shot", "img"):
                edits.append(self.image_edit(tag, attrs, start, end, text))
        edits += [self.calls_edit(block, text) for block in parsed.calls]
        for key, what in (("html", "an <html> tag"),
                          ("css", '<link rel="stylesheet" href="htmlplan.css">'),
                          ("js", '<script src="htmlplan.js" defer></script>')):
            if not seen[key]:
                self.errors.append(f"{self.page.name}: the page needs {what}")
        if self.errors:
            return None
        for start, end, new in sorted((e for e in edits if e), key=lambda e: e[0], reverse=True):
            text = text[:start] + new + text[end:]
        return text


def find_root(page):
    for folder in page.parents:
        if (folder / ".git").exists():
            return folder
    return page.parent


def main():
    ap = argparse.ArgumentParser(description="Pack an htmlplan page into one HTML file.")
    ap.add_argument("page", type=Path)
    ap.add_argument("-o", "--output", type=Path, help="default: <page>.packed.html")
    ap.add_argument("--root", type=Path,
                    help="folder that src= and @ paths start from (default: the page's git root)")
    args = ap.parse_args()
    page = args.page.resolve()
    if not page.is_file():
        sys.exit(f"pack.py: page '{args.page}' does not exist")
    root = args.root.resolve() if args.root else find_root(page)
    if not root.is_dir():
        sys.exit(f"pack.py: root '{root}' is not a folder")
    out = (args.output or page.with_name(page.stem + ".packed.html")).resolve()
    if out == page:
        sys.exit("pack.py: the output must not overwrite the source page")
    packer = Packer(page, root)
    text = packer.pack()
    if text is None:
        sys.exit("pack.py: not packed:\n  " + "\n  ".join(packer.errors))
    out.write_text(text, encoding="utf-8", newline="\n")
    print(f"packed {out} ({len(text.encode('utf-8')) // 1024} KB)")


if __name__ == "__main__":
    main()
