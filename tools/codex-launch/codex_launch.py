"""Start a Codex run on a named model and effort, and prove it started on them.

    python tools/codex-launch/codex_launch.py --model gpt-6.1-terra --effort high \
        --name verify_video --prompt-file prompt.txt [--resume <session id>] [--network]
        [--audio <file> ...]

Every `codex exec` run gets web search. --search is still accepted and changes nothing.
The project's .codex/config.toml sets sandbox_mode = "danger-full-access" (lead, 2026-12-11), so
Codex has the same file and network access as the Claude agents; --network matters only if
a config sets the sandbox back to workspace-write.

The model and the effort are required, also for a resume: `codex exec resume` takes the
config default model, not the model the session began on. After the start the script
reads the `model:` and `reasoning effort:` lines that Codex prints at the top of its log.
It also checks that the whole prompt arrived (the last prompt line shows in the log).
If any of these is wrong, it kills the run, deletes its output and starts it
again once with the same flags. If the second start is wrong too, it exits with code 2.
On success it prints the session id and the log path, leaves Codex running and exits 0.

--audio (repeatable; wav, ogg and other common formats) attaches audio files. `codex exec`
takes images only, so with --audio the run goes through `codex app-server` (audio_run.py),
which prints the same log header. Only gpt-6.3-astra takes audio. That route has no web search,
and --search is refused with it.

Log: <log dir>/<name>.log   Final message: <log dir>/<name>.last.md

Brief check (lead, 2026-12-12): the prompt file must open with the request it serves, pasted
word for word, then the deliverables, before anything else:

    ## Ask (verbatim)
    <the lead's message, or the plan task text, word for word>

    ## Deliverables
    - <each thing the run hands back, and nothing more>

Otherwise the launcher starts nothing and exits 3. On a start it prints both blocks as they
stand, so the report to the lead quotes the brief instead of paraphrasing it.
"""
import argparse, os, pathlib, re, subprocess, sys, time

BRIEF_FORMAT = ("## Ask (verbatim)\n<the request, word for word>\n\n"
                "## Deliverables\n- <each deliverable>\n")

def brief_blocks(text):
    """Return (ask, deliverables) when the brief opens with both blocks, else raise ValueError."""
    lines = text.splitlines()
    i = 0
    while i < len(lines) and not lines[i].strip():
        i += 1
    if i == len(lines) or lines[i].strip() != "## Ask (verbatim)":
        raise ValueError("the brief does not open with '## Ask (verbatim)'")
    j = i + 1
    while j < len(lines) and not lines[j].startswith("## "):
        j += 1
    ask = "\n".join(lines[i + 1:j]).strip()
    if not ask:
        raise ValueError("the '## Ask (verbatim)' block is empty")
    if j == len(lines) or lines[j].strip() != "## Deliverables":
        raise ValueError("the block after the ask is not '## Deliverables'")
    k = j + 1
    while k < len(lines) and not lines[k].startswith("## "):
        k += 1
    items = [l.strip() for l in lines[j + 1:k] if l.strip().startswith("- ") and l.strip()[2:].strip()]
    if not items:
        raise ValueError("the '## Deliverables' block lists nothing")
    return ask, items

def start(a, log, last):
    if a.audio:
        return start_audio(a, log, last)
    cmd = ["codex", "--search"]                # web search on every run, as the Claude agents have it
    cmd += ["exec"]
    if a.resume:
        cmd += ["resume", a.resume]
    cmd += ["-m", a.model, "-c", f'model_reasoning_effort="{a.effort}"']
    cmd += ["-c", 'approval_policy="never"']   # CLI 0.177 made exec default to on-request, which
                                               # rejects every request in a run with no one to ask
    if a.network:
        cmd += ["-c", "sandbox_workspace_write.network_access=true"]
    cmd += ["-o", str(last), "-"]          # "-" = read the prompt from stdin: a multi-line prompt as an
                                           # argument is cut at its first line break by the Windows shell
    flags = subprocess.CREATE_NEW_PROCESS_GROUP if os.name == "nt" else 0
    return subprocess.Popen(cmd, stdout=open(log, "wb"), stderr=subprocess.STDOUT,
                            stdin=open(a.prompt_file, "rb"), env=codex_env(), shell=(os.name == "nt"), creationflags=flags)

def start_audio(a, log, last):
    cmd = [sys.executable, str(pathlib.Path(__file__).with_name("audio_run.py")),
           "--model", a.model, "--effort", a.effort, "--prompt-file", a.prompt_file, "--last", str(last)]
    for f in a.audio:
        cmd += ["--audio", f]
    if a.resume:
        cmd += ["--resume", a.resume]
    if a.network:
        cmd.append("--network")
    flags = subprocess.CREATE_NEW_PROCESS_GROUP if os.name == "nt" else 0
    return subprocess.Popen(cmd, stdout=open(log, "wb"), stderr=subprocess.STDOUT,
                            stdin=subprocess.DEVNULL, env=codex_env(), creationflags=flags)

def codex_env():
    env = dict(os.environ)
    tmp = pathlib.Path.home() / ".cache" / "codex-tmp"
    tmp.mkdir(parents=True, exist_ok=True)
    env["TEMP"] = env["TMP"] = str(tmp)
    return env

def prompt_arrived(a, log, wait_s=30):
    """True when the last line of the prompt shows in the log's echo of the user message."""
    lines = [l.strip() for l in pathlib.Path(a.prompt_file).read_text(encoding="utf-8").splitlines() if l.strip()]
    end = time.time() + wait_s
    while lines and time.time() < end:
        if lines[-1][:60] in log.read_text(encoding="utf-8", errors="replace"):
            return True
        time.sleep(1)
    return not lines

def header(log, proc, wait_s=60):
    """Return (model, effort, session id) from the log header, or Nones after wait_s or when the run exits."""
    end = time.time() + wait_s
    found, exited = {}, False
    while time.time() < end:
        text = log.read_text(encoding="utf-8", errors="replace") if log.exists() else ""
        for key, rx in (("model", r"^model:\s*(\S+)"), ("effort", r"^reasoning effort:\s*(\S+)"),
                        ("session", r"^session id:\s*(\S+)")):
            m = re.search(rx, text, re.M)
            if m:
                found[key] = m.group(1)
        if len(found) == 3 or exited:
            break
        exited = proc.poll() is not None           # one more read after the exit, then stop
        time.sleep(1)
    return found.get("model"), found.get("effort"), found.get("session")

def kill(proc):
    if os.name == "nt":
        subprocess.run(["taskkill", "/T", "/F", "/PID", str(proc.pid)], capture_output=True)
    else:
        proc.kill()

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", required=True); ap.add_argument("--effort", required=True)
    ap.add_argument("--name", required=True); ap.add_argument("--prompt-file", required=True)
    ap.add_argument("--resume"); ap.add_argument("--search", action="store_true")
    ap.add_argument("--network", action="store_true"); ap.add_argument("--log-dir", default=".cache/codex-launch")
    ap.add_argument("--audio", action="append")
    a = ap.parse_args()
    if a.audio and a.search:
        ap.error("--search does not work with --audio (the app-server route has no search switch)")
    for f in a.audio or []:
        if not pathlib.Path(f).is_file():
            ap.error(f"no audio file {f}")
    try:
        ask, items = brief_blocks(pathlib.Path(a.prompt_file).read_text(encoding="utf-8"))
    except ValueError as e:
        print(f"brief refused: {e}. Nothing started. The brief must open with:\n\n{BRIEF_FORMAT}", file=sys.stderr)
        return 3
    logs = pathlib.Path(a.log_dir); logs.mkdir(parents=True, exist_ok=True)
    log, last = logs / f"{a.name}.log", logs / f"{a.name}.last.md"
    for attempt in (1, 2):
        for f in (log, last):
            f.unlink(missing_ok=True)
        proc = start(a, log, last)
        model, effort, session = header(log, proc)
        if model == a.model and effort == a.effort and not prompt_arrived(a, log):
            kill(proc)
            print(f"attempt {attempt}: the prompt did not arrive whole; run killed", file=sys.stderr)
            continue
        if model == a.model and effort == a.effort:
            print(f"started on {model}, effort {effort}; session id {session}; log {log}")
            print("Ask (verbatim):\n" + ask + "\nDeliverables:\n" + "\n".join(items))
            return 0
        kill(proc)
        print(f"attempt {attempt}: asked {a.model}/{a.effort}, got {model}/{effort}; run killed", file=sys.stderr)
        errors = [l for l in log.read_text(encoding="utf-8", errors="replace").splitlines() if "error" in l.lower()]
        for line in errors[-3:]:
            print(f"  log: {line[:300]}", file=sys.stderr)
    for f in (log, last):
        f.unlink(missing_ok=True)
    return 2

if __name__ == "__main__":
    sys.exit(main())
