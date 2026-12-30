"""Make one listening page from lists of candidate sounds, so that the lead can pick by ear.

Each folder holds the sound files and a candidates.md. That file has one part for each row of the page:

    ## The arm swings out
    - Group: Incubator arm and lid
    - Event: block.incubator.arm_swing
    - Today: common/src/main/resources/.../arm_move.ogg     (from the repository root, or "none")
    - Room: 1.75                                            (longest length in seconds; leave out if none)
    - Loop: no
    - Note: Plain words under the title.                    (leave out if none)

    | File | Sounds like | Length | Source |
    | --- | --- | --- | --- |
    | incubator_swing_1.ogg | Electric motor | 1.68 s | ... |

The page is one file with every sound inside, and it asks for nothing from the network. A row with a missing file,
a length that is not the file's, or a sound longer than its room stops the build.

Run: python tools/sound-page/make_page.py <index.html> <folder> [<folder> ...]
Needs ffprobe on PATH. Tests: python -m unittest, in this folder.
"""
import argparse
import base64
import html
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
COLUMNS = ["File", "Sounds like", "Length", "Source"]
KEYS = {"Group", "Event", "Today", "Room", "Loop", "Note"}
LENGTH_SLACK = 0.01  # seconds: the list rounds to two places


def seconds(path):
    """Returns the length of a sound file."""
    return float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0",
                                 str(path)], capture_output=True, text=True, check=True).stdout)


def read(folder, root=ROOT, length=seconds):
    """Reads the candidates.md of a folder and checks each file that it names."""
    folder = Path(folder)
    rows = []
    for part in re.split(r"^## ", (folder / "candidates.md").read_text(encoding="utf-8"), flags=re.M)[1:]:
        title, *lines = part.strip().splitlines()
        rows.append(read_row(title.strip(), lines, folder, Path(root), length))
    if not rows:
        raise ValueError(f"{folder}: candidates.md has no rows")
    return rows


def read_row(title, lines, folder, root, length):
    values = dict(re.fullmatch(r"- (\w+):\s*(.*)", line).groups() for line in lines if re.match(r"- \w+:", line))
    wrong = set(values) - KEYS or {"Group", "Event", "Today", "Loop"} - set(values)
    if wrong or values["Loop"] not in ("yes", "no"):
        raise ValueError(f"{title}: check these lines: {', '.join(sorted(wrong)) or 'Loop'}")
    table = [[cell.strip() for cell in line.strip().strip("|").split("|")] for line in lines if line.startswith("|")]
    if len(table) < 3 or table[0] != COLUMNS or any(len(cells) != len(COLUMNS) for cells in table):
        raise ValueError(f"{title}: the table needs the columns {', '.join(COLUMNS)} and one candidate or more")
    room = float(values["Room"]) if "Room" in values else None
    today = None
    if values["Today"] != "none":
        path = existing(root / values["Today"], title)
        today = {"path": path, "seconds": length(path)}
    candidates = []
    for name, words, listed, source in table[2:]:
        path = existing(folder / name, title)
        real = length(path)
        if abs(real - float(listed.removesuffix("s"))) > LENGTH_SLACK:
            raise ValueError(f"{title}: {name} is {real:.2f} s long, the list says {listed}")
        if room and real > room + LENGTH_SLACK:
            raise ValueError(f"{title}: {name} is {real:.2f} s long, the room is {room} s")
        candidates.append({"path": path, "seconds": real, "words": words, "source": source})
    return {"title": title, "group": values["Group"], "loop": values["Loop"] == "yes", "room": room,
            "note": values.get("Note", ""), "today": today, "candidates": candidates}


def existing(path, title):
    if not path.is_file():
        raise FileNotFoundError(f"{title}: no file {path}")
    return path


def page(rows):
    """Returns the whole page as text."""
    sounds, parts, group = {}, [], None
    for number, row in enumerate(rows, 1):
        if row["group"] != group:
            group = row["group"]
            parts.append(f"<h2>{html.escape(group)}</h2>")
        parts.append(row_html(number, row, sounds))
    return PAGE.replace("%ROWS%", "".join(parts)).replace("%COUNT%", str(len(rows))).replace("%SOUNDS%",
                                                                                              json.dumps(sounds))


def row_html(number, row, sounds):
    note = f"<p>{html.escape(row['note'])}</p>" if row["note"] else ""
    lines = [line_html(number, "today", "Today", "The sound in the game now", row["today"], row, sounds)]
    lines += [line_html(number, str(i), str(i), c["words"], c, row, sounds)
              for i, c in enumerate(row["candidates"], 1)]
    title = html.escape(row["title"], quote=True)
    return f'<section data-title="{title}"><h3>{title}</h3>{note}{"".join(lines)}</section>'


def line_html(number, pick, label, words, sound, row, sounds):
    if sound:
        key = f"{number}-{pick}"
        sounds[key] = base64.b64encode(sound["path"].read_bytes()).decode()
        modes = [("once", "Play")] + ([("three", "3 times"), ("minute", "60 s")] if row["loop"] else [])
        buttons = "".join(f'<button type="button" data-sound="{key}" data-mode="{mode}" aria-label="{text}: '
                          f'{html.escape(row["title"], quote=True)}, {label}">{text}</button>' for mode, text in modes)
        room = f" (the move: {row['room']:g} s)" if row["room"] else ""
        length = f"{sound['seconds']:.2f} s{room}"
    else:
        words, buttons, length = "This move has no sound of its own now", "", "silent"
    keep = "Keep today's" if pick == "today" else f"Pick {label}"
    file = html.escape(sound["path"].name, quote=True) if sound and pick != "today" else ""
    source = f'<small>{html.escape(sound["source"])}</small>' if sound and "source" in sound else ""
    return (f'<div class="line"><b class="n">{label}</b><div class="play">{buttons}</div>'
            f'<div class="words"><span>{html.escape(words)}</span> <i>{length}</i>{source}</div>'
            f'<label><input type="radio" name="row{number}" value="{pick}" data-file="{file}">{keep}</label></div>')


PAGE = """<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width">
<title>F1.15: pick the sounds</title><style>
:root{color-scheme:light dark;--back:#f6f6f4;--card:#fff;--text:#1c1d1f;--soft:#5a5d63;--edge:#d3d4d0;--on:#1f5f3f;--ontext:#fff}
@media(prefers-color-scheme:dark){:root{--back:#17191a;--card:#212425;--text:#ecedea;--soft:#a9adac;--edge:#3f4443;--on:#8fd3ae;--ontext:#10201a}}
*{box-sizing:border-box}
body{font:16px/1.45 system-ui,sans-serif;max-width:900px;margin:0 auto;padding:24px 16px 96px;color:var(--text);background:var(--back)}
h1{font-size:26px;margin:0 0 8px}h2{font-size:21px;margin:36px 0 8px}h3{font-size:17px;margin:0}p{margin:4px 0 0}
section{background:var(--card);border:1px solid var(--edge);border-radius:8px;padding:14px 16px 6px;margin:12px 0}
section p{color:var(--soft)}
.line{display:grid;grid-template-columns:52px auto 1fr auto;gap:4px 12px;align-items:center;padding:8px 0;border-top:1px solid var(--edge)}
h3+.line,p+.line{margin-top:10px}
.play{display:flex;gap:6px}.words i{font-style:normal;color:var(--soft);white-space:nowrap;font-variant-numeric:tabular-nums}
small{display:block;color:var(--soft);font-size:13px;overflow-wrap:anywhere}
button{font:inherit;min-height:36px;padding:4px 12px;border:1px solid var(--edge);border-radius:6px;background:var(--back);color:var(--text);cursor:pointer;font-variant-numeric:tabular-nums}
button.on,#copy{background:var(--on);color:var(--ontext);border-color:var(--on)}
button:focus-visible,input:focus-visible{outline:2px solid var(--on);outline-offset:2px}
label{display:flex;gap:6px;align-items:center;min-height:36px;cursor:pointer;white-space:nowrap}input{accent-color:var(--on)}
footer{position:fixed;inset:auto 0 0;background:var(--card);border-top:1px solid var(--edge);padding:10px 16px}
footer div{max-width:868px;margin:auto;display:flex;gap:14px;align-items:center}
#text{width:100%;height:220px;margin-top:20px;font:14px/1.4 ui-monospace,monospace;color:var(--text);background:var(--card);border:1px solid var(--edge)}
@media(max-width:640px){.line{grid-template-columns:44px 1fr}.words,.line label{grid-column:2}}
</style></head><body>
<h1>Pick the sounds of F1.15</h1>
<p>Play the sounds of a row, mark one, and go on. At the end, press "Copy my picks" and paste the text into the chat.</p>
<p>"3 times" plays a loop three times in a row, so you can hear if it clicks. "60 s" plays it for a minute, as in the game. Every sound plays as loud as its file is.</p>
%ROWS%
<textarea id="text" aria-label="Your picks as text" readonly hidden></textarea>
<footer><div><button type="button" id="copy">Copy my picks</button><span id="state" role="status">0 of %COUNT% rows picked</span></div></footer>
<script>
const SOUNDS=%SOUNDS%,KEEP="f1.15-sound-picks",decoded={};
let context,source,active,turn=0,timer;
const rows=[...document.querySelectorAll("section")],state=document.getElementById("state"),text=document.getElementById("text");
function stop(){turn++;clearInterval(timer);if(source){source.onended=null;source.stop();source=null}
 if(active){active.classList.remove("on");active.textContent=active.dataset.text;active=null}}
async function load(key){if(!decoded[key])decoded[key]=await context.decodeAudioData(Uint8Array.from(atob(SOUNDS[key]),c=>c.charCodeAt(0)).buffer);return decoded[key]}
async function play(button){const again=button===active;stop();if(again)return;
 const mine=turn;button.dataset.text=button.textContent;active=button;button.classList.add("on");button.textContent="Stop";
 context=context||new AudioContext({sampleRate:48000});await context.resume();
 const buffer=await load(button.dataset.sound);if(mine!==turn)return;
 const mode=button.dataset.mode,length=mode==="minute"?60:buffer.duration*(mode==="three"?3:1),begin=context.currentTime+.05;
 source=context.createBufferSource();source.buffer=buffer;source.loop=mode!=="once";source.connect(context.destination);
 source.onended=stop;source.start(begin);if(source.loop)source.stop(begin+length);
 if(length>3)timer=setInterval(()=>button.textContent="Stop "+Math.max(0,Math.ceil(begin+length-context.currentTime)),200)}
document.querySelectorAll("button[data-sound]").forEach(b=>b.onclick=()=>play(b));
const picked=row=>row.querySelector("input:checked");
function lines(){return rows.map(row=>{const p=picked(row);return row.dataset.title+": "+(!p?"no pick yet":p.value==="today"?"keep today's":p.value+" ("+p.dataset.file+")")}).join("\\n")}
function count(){state.textContent=rows.filter(picked).length+" of "+rows.length+" rows picked"}
document.querySelectorAll("input").forEach(i=>i.onchange=()=>{count();text.hidden=true;
 try{localStorage.setItem(KEEP,JSON.stringify(Object.fromEntries(rows.filter(picked).map(r=>[r.dataset.title,picked(r).value+"|"+picked(r).dataset.file]))))}catch(e){}});
try{const old=JSON.parse(localStorage.getItem(KEEP)||"{}");rows.forEach(r=>r.querySelectorAll("input").forEach(i=>{if(old[r.dataset.title]===i.value+"|"+i.dataset.file)i.checked=true}))}catch(e){}
count();
document.getElementById("copy").onclick=async()=>{text.value=lines();text.hidden=false;let done=false;
 try{await navigator.clipboard.writeText(text.value);done=true}catch(e){text.select();done=document.execCommand("copy")}
 state.textContent=done?"Copied. Paste it into the chat.":"Copy the text above the button by hand."};
</script></body></html>
"""


def main():
    parser = argparse.ArgumentParser(description="Make a listening page from folders with a candidates.md.")
    parser.add_argument("page", type=Path)
    parser.add_argument("folders", type=Path, nargs="+")
    options = parser.parse_args()
    rows = [row for folder in options.folders for row in read(folder)]
    text = page(rows)
    options.page.write_text(text, encoding="utf-8")
    print(f"{options.page}: {len(rows)} rows, {sum(len(r['candidates']) for r in rows)} candidates, "
          f"{len(text) // 1024} KB")


if __name__ == "__main__":
    main()
