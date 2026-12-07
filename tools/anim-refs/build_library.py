"""Publish the reference snapshot as Markdown pages and one offline HTML index."""
from html import escape

from lookup import clip_ids, coverage, inventory_rows, md_text, record_lines, time_range
from records import FAMILIES, NOTES, SPECIES, VERIFIED, load_records, source_link


def filename(clip):
    # Windows reserves colons. The directory still has one page per proposal.
    return clip.replace("proposal:", "proposal-") + ".md"


def markdown_page(clip, records):
    lines = [f"# {md_text(clip)}", "", "[Library index](index.md)"]
    for tier in "ABC":
        group = [r for r in records if r["tier"] == tier and clip in r["clip_types"]]
        if group:
            lines.extend(["", f"## Tier {tier}"])
            for record in group:
                lines += ["", *record_lines(record, True)]
    if len(lines) == 3:
        lines.extend(["", "No records yet."])
    return "\n".join(lines) + "\n"


def select(label, key, values):
    options = "".join(f"<option>{escape(v)}</option>" for v in values)
    return f'<label>{label} <select id="{key}"><option value="">All</option>{options}</select></label>'


def card(r):
    def field(key):
        return escape(r[key])

    data = {"species": " ".join(r["species"]), "clip": " ".join(r["clip_types"]),
            "tier": r["tier"], "family": r["family"]}
    attrs = " ".join(f'data-{k}="{escape(v)}"' for k, v in data.items())
    lines = [f"<article {attrs}><h2>{field('id')}</h2>",
             f"<p>{escape(', '.join(r['species']))} — {field('subject')}</p>",
             f"<p>{escape(', '.join(r['clip_types']))} · Tier {field('tier')} · "
             f"{field('family')} · {field('verified')}</p>",
             f'<p><a href="{escape(source_link(r))}">{field("source")} — {field("title")} '
             f'({escape(time_range(r))})</a></p>']
    if r["beats"]:
        lines.append("<table><thead><tr><th>Beat (s)</th><th>Motion</th></tr></thead><tbody>")
        for beat in r["beats"]:
            lines.append(f"<tr><td>{beat['t']}</td><td>{escape(beat['what'])}</td></tr>")
        lines.append("</tbody></table>")
    lines += [f"<p><b>Take</b> {field('take')}</p>", f"<p><b>Avoid</b> {field('avoid') or '—'}</p>",
              "</article>"]
    return "\n".join(lines)


HEAD = """<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Animation clip reference library</title>
<style>
:root {color-scheme:light; --line:#b7c0bc; --link:#075947; background:#fafbf9; color:#202a26}
@media (prefers-color-scheme:dark) {
  :root {color-scheme:dark; --line:#52635a; --link:#9be7c1; background:#19221e; color:#eaf0eb}
}
body {font:1rem/1.5 system-ui,sans-serif; max-width:58rem; margin:auto; padding:1.5rem}
form {display:flex; gap:1rem; flex-wrap:wrap} select {font:inherit; max-width:100%}
article {border-top:1px solid var(--line); padding:.5rem 0; overflow-wrap:anywhere}
th,td {text-align:left; vertical-align:top; padding:.3rem .6rem; border-bottom:1px solid var(--line)}
a {color:var(--link)} h2 {font-size:1.2rem}
</style><main><h1>Animation clip reference library</h1>"""

SCRIPT = """</main><script>
const filters = [...document.querySelectorAll('select')];
const records = [...document.querySelectorAll('article')];
function update() {
  let shown = 0;
  for (const record of records) {
    record.hidden = !filters.every(({id, value}) => {
      const tags = record.dataset[id].split(' ');
      return !value || tags.includes(value) || (id === 'species' && tags.includes('all'));
    });
    if (!record.hidden) shown++;
  }
  document.querySelector('output').textContent = shown + (shown === 1 ? ' record' : ' records');
}
document.querySelector('form').addEventListener('change', update);
update();
</script></html>"""


def build(records, inventory, directory):
    directory.mkdir(parents=True, exist_ok=True)
    records = sorted(records, key=lambda r: (r["tier"], VERIFIED.index(r["verified"]), r["id"]))
    clips = clip_ids(records, inventory)
    index = ["# Animation clip reference library", "", coverage(records, inventory, True),
             "", "## Clip pages", ""]
    for clip in clips:
        name = filename(clip)
        (directory / name).write_text(markdown_page(clip, records), encoding="utf-8")
        index.append(f"- [{md_text(clip)}]({name})")
    (directory / "index.md").write_text("\n".join(index) + "\n", encoding="utf-8")
    page = [HEAD, "<form>", select("Species", "species", SPECIES),
            select("Clip type", "clip", clips), select("Tier", "tier", "ABC"),
            select("Family", "family", FAMILIES), "</form>",
            f"<p><output>{len(records)} records</output></p>",
            *(card(r) for r in records), SCRIPT]
    (directory / "index.html").write_text("\n".join(page) + "\n", encoding="utf-8")
    print(f"{len(records)} records, {len(clips)} clip pages and two indexes in {directory}")


if __name__ == "__main__":
    import sys as _sys
    _sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    build(load_records(), inventory_rows(), NOTES / "library")
