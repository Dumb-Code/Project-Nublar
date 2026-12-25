"""Post a project update to the team's Discord channel through its webhook.

    python tools/discord/post.py start     --title "F1.5 Incubator: started"   --body-file goals.md
    python tools/discord/post.py done      --title "F1.5 Incubator: completed" --body-file summary.md
    python tools/discord/post.py checklist --title "Playtest checklist 0.0.31" --body-file short.md --file checklist.md
    python tools/discord/post.py pictures  --title "F1.5 agent playtest"       --body-file captions.md --file a.png b.png
    python tools/discord/post.py build     --title "Test build 0.0.31"         --body-file notes.md --file neoforge.jar
    python tools/discord/post.py progress

--url adds a link to the title. --dry-run prints the post and sends nothing.
"build" sends a jar only when tools/perf-gate says that its version holds the performance limits.
"progress" takes its numbers from tools/plan-tracker in the main checkout, also when it is run
from a worktree. It posts only when the whole percent or the count of finished packages changed
since the last progress post.

The webhook URL is a secret: anyone who has it can post. It is read from the environment variable
NUBLAR_DISCORD_WEBHOOK or from ~/.project-nublar/discord-webhook.txt, never from the repository.
Exit codes: 0 sent or nothing new, 1 not (fully) sent, 2 bad arguments.
"""
import argparse
import json
import mimetypes
import os
import re
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
import uuid
from pathlib import Path

HOME = Path.home() / ".project-nublar"
COLOURS = {"start": 0x3498DB, "done": 0x2ECC71, "checklist": 0xF1C40F, "pictures": 0x9B59B6,
           "build": 0xE67E22, "progress": 0x1ABC9C}
FILE_TYPES = {".png", ".jpg", ".jpeg", ".gif", ".webp", ".mp4", ".webm", ".html", ".md", ".txt", ".pdf", ".jar", ".zip"}
MAX_TITLE, MAX_BODY = 256, 4096      # Discord's embed limits
MAX_FILES = 10                       # Discord's limit for one message
MAX_BATCH_BYTES = 10 * 1024 * 1024   # A larger single file goes alone: a boosted server may take it


def webhook_url():
    url = os.environ.get("NUBLAR_DISCORD_WEBHOOK", "").strip()
    path = HOME / "discord-webhook.txt"
    if not url and path.exists():
        url = path.read_text(encoding="utf-8").strip()
    if not url.startswith("https://discord.com/api/webhooks/"):
        sys.exit(f"No Discord webhook: put its URL in {path}")
    return url


def batches(files):
    """Split the files into messages that keep to the count and size limits."""
    out, size = [[]], 0
    for f in files:
        n = f.stat().st_size
        if out[-1] and (len(out[-1]) == MAX_FILES or size + n > MAX_BATCH_BYTES):
            out.append([])
            size = 0
        out[-1].append(f)
        size += n
    return out


def encode(payload, files):
    boundary = uuid.uuid4().hex
    parts = [(f'--{boundary}\r\nContent-Disposition: form-data; name="payload_json"\r\n'
              f"Content-Type: application/json\r\n\r\n{json.dumps(payload)}\r\n").encode()]
    for i, f in enumerate(files):
        kind = mimetypes.guess_type(f.name)[0] or "application/octet-stream"
        name = f.name.replace('"', "_")
        parts += [(f'--{boundary}\r\nContent-Disposition: form-data; name="files[{i}]"; filename="{name}"\r\n'
                   f"Content-Type: {kind}\r\n\r\n").encode(), f.read_bytes(), b"\r\n"]
    parts.append(f"--{boundary}--\r\n".encode())
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


def send(url, payload, files):
    """Send one message. Return an error text, or None. Error texts never hold the webhook URL."""
    data, content_type = encode(payload, files)
    for _ in range(4):
        request = urllib.request.Request(url + "?wait=true", data=data, headers={
            "Content-Type": content_type, "User-Agent": "webhook-client/1.0"})
        try:
            with urllib.request.urlopen(request, timeout=120):
                return None
        except urllib.error.HTTPError as e:
            if e.code == 429:
                time.sleep(min(float(e.headers.get("Retry-After") or 2), 60))
                continue
            if e.code == 413:
                return "Discord refused the size of: " + ", ".join(f.name for f in files)
            return f"Discord answered {e.code}: {e.read().decode(errors='replace')[:300]}"
        except OSError as e:
            return f"Connection failed: {type(e).__name__}"  # no retry: the message may have arrived
    return "Discord's rate limit did not clear"


def post(kind, title, body, link, files, dry_run):
    embed = {"title": title, "description": body, "color": COLOURS[kind]}
    if link:
        embed["url"] = link
    errors = []
    for i, batch in enumerate(batches(files)):
        payload = {"username": "Project Nublar", "allowed_mentions": {"parse": []}}
        if i == 0:
            payload["embeds"] = [embed]
        else:
            payload["content"] = f"{title} (files, part {i + 1})"
        if dry_run:
            print(json.dumps(payload, indent=2, ensure_ascii=False), [f.name for f in batch])
            continue
        error = send(webhook_url(), payload, batch)
        if error and i == 0 and batch:
            # The text must still arrive when its files do not.
            errors.append(error)
            error = send(webhook_url(), payload, []) if error.startswith("Discord refused") else None
        if error:
            errors.append(error)
    return errors


def main_checkout():
    here = Path(__file__).resolve().parent
    common = subprocess.run(["git", "rev-parse", "--path-format=absolute", "--git-common-dir"],
                            cwd=here, capture_output=True, text=True, check=True).stdout.strip()
    return Path(common).parent


def bar(done, total):
    filled = 10 * done // total
    return "▰" * filled + "▱" * (10 - filled)


def progress_text(tasks, packages):
    """Return the body and the key that says whether the numbers changed."""
    done = sum(t["status"] == "Done" for t in tasks)
    finished = sum(p["status"] == "Done" for p in packages)
    lines = [f"**Overall: {100 * done // len(tasks)}%** ({done} of {len(tasks)} plan items, "
             f"{finished} of {len(packages)} packages and gates)", ""]
    for name in dict.fromkeys(p["milestone"] for p in packages):
        mine = [t for t in tasks if t["milestone"] == name]
        n = sum(t["status"] == "Done" for t in mine)
        lines.append(f"{bar(n, len(mine))} **{100 * n // len(mine)}%** {name} ({n}/{len(mine)})")
    active = [p for p in packages if p["status"] == "In progress"]
    if active:
        lines += ["", "**In progress**"]
        lines += [f"- {p['id']} {p['title']}: {p['tasks_done']}/{p['tasks_total']} plan items" for p in active]
    return "\n".join(lines), f"{100 * done // len(tasks)}% {finished}"


def may_go_out(files):
    """Whether each mod jar has a performance round that passed. The gate prints why not."""
    versions = {found[1] for f in files if (found := re.search(r"projectnublar-.*-(\d+\.\d+\.\d+)\.jar$", f.name))}
    gate = Path(__file__).resolve().parents[1] / "perf-gate" / "perf_gate.py"
    return all(subprocess.run([sys.executable, str(gate), "check", version]).returncode == 0 for version in sorted(versions))


def read_progress():
    root = main_checkout()
    with tempfile.TemporaryDirectory() as out:
        subprocess.run([sys.executable, str(root / "tools/plan-tracker/build_tasks.py"), out],
                       check=True, stdout=subprocess.DEVNULL, env={**os.environ, "PYTHONUTF8": "1"})
        tasks, packages = (json.loads((Path(out) / n).read_text(encoding="utf-8"))
                           for n in ("tasks.json", "packages.json"))
    return progress_text(tasks, packages)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("kind", choices=COLOURS)
    ap.add_argument("--title")
    ap.add_argument("--body-file", type=Path)
    ap.add_argument("--url")
    ap.add_argument("--file", type=Path, nargs="+", default=[])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()

    state, key = HOME / "last-progress.txt", None
    if a.kind == "progress":
        body, key = read_progress()
        if state.exists() and state.read_text(encoding="utf-8") == key and not a.dry_run:
            print("No change since the last progress post. Nothing sent.")
            return 0
        title = a.title or "Plan progress"
    else:
        if not a.title or not a.body_file:
            ap.error("--title and --body-file are required")
        title, body = a.title, a.body_file.read_text(encoding="utf-8-sig").strip()

    if len(title) > MAX_TITLE or not 0 < len(body) <= MAX_BODY:
        ap.error(f"title {len(title)}/{MAX_TITLE}, body {len(body)}/{MAX_BODY} characters: "
                 "shorten it, and attach the long version with --file")
    if "/api/webhooks/" in title + body:
        ap.error("the text holds a webhook URL")
    for f in a.file:
        if not f.is_file() or f.suffix.lower() not in FILE_TYPES:
            ap.error(f"missing file or file type not allowed: {f}")

    if a.kind == "build" and not may_go_out(a.file):
        print("NOT SENT: the performance gate stops this build.")
        return 1

    errors = post(a.kind, title, body, a.url, a.file, a.dry_run)
    if errors:
        print("NOT FULLY SENT:", *errors, sep="\n  ")
        return 1
    if not a.dry_run:
        if key:
            HOME.mkdir(exist_ok=True)
            state.write_text(key, encoding="utf-8")
        print("Sent.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
