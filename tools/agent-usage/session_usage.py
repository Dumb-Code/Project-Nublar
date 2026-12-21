"""Where one Claude Code session spent its tokens, and how much of the Codex allowance is used.

Usage:
    python tools/agent-usage/session_usage.py              the newest session of this project
    python tools/agent-usage/session_usage.py <id prefix>  the session whose id starts with the prefix

It reads the local session logs only (~/.claude/projects and ~/.codex/sessions). It sends nothing.
With CLAUDE_CONFIG_DIR set (the second Claude account), it reads that folder's projects instead of ~/.claude.
Spend is in cost-weighted tokens: input 1, cache write 1.25, cache read 0.1, output 5.
The weights are the public price ratios between token kinds, so the totals compare parts of a
session with each other. They are not plan percentages.
"""

import collections
import datetime
import glob
import json
import os
import re
import sys

WEIGHTS = {"input_tokens": 1.0, "cache_creation_input_tokens": 1.25,
           "cache_read_input_tokens": 0.1, "output_tokens": 5.0}
ROLES = (("re-review", re.compile(r"re-review", re.I)),
         ("review", re.compile(r"^You are reviewing|final whole-branch review", re.I)),
         ("build", re.compile(r"^You are implementing", re.I)),
         ("plan", re.compile(r"plan writer", re.I)),
         ("suites", re.compile(r"^Run the (full verification|test suites)", re.I)))


def project_log_dir():
    """The folder that holds this project's session logs."""
    slug = re.sub(r"[^A-Za-z0-9]", "-", os.path.abspath(os.getcwd()))
    config = os.environ.get("CLAUDE_CONFIG_DIR") or os.path.join(os.path.expanduser("~"), ".claude")
    return os.path.join(config, "projects", slug)


def scan(path):
    """Totals of one log file: model, steps, weighted spend, first prompt, start context."""
    out = {"model": "?", "steps": 0, "units": 0.0, "prompt": "", "start": 0, "end": 0}
    seen = set()
    with open(path, encoding="utf-8", errors="ignore") as handle:
        for line in handle:
            try:
                entry = json.loads(line)
            except ValueError:
                continue
            message = entry.get("message") or {}
            content = message.get("content")
            if entry.get("type") == "user" and not out["prompt"]:
                if isinstance(content, str):
                    out["prompt"] = content
                elif isinstance(content, list):
                    texts = [b.get("text", "") for b in content
                             if isinstance(b, dict) and b.get("type") == "text"]
                    out["prompt"] = texts[0] if texts else ""
            usage = message.get("usage")
            if not usage or message.get("id") in seen:
                continue
            seen.add(message.get("id"))
            out["model"] = message.get("model", "?")
            out["steps"] += 1
            out["units"] += sum(usage.get(key, 0) * weight for key, weight in WEIGHTS.items())
            context = sum(usage.get(key, 0) for key in WEIGHTS if key != "output_tokens")
            if out["steps"] == 1:
                out["start"] = context
            out["end"] = context
    return out


def role_of(prompt):
    head = re.sub(r"\s+", " ", prompt[:300])
    for name, pattern in ROLES:
        if pattern.search(head):
            return name
    return "other"


def codex_allowance():
    """The newest rate-limit record that Codex wrote, or None."""
    files = glob.glob(os.path.join(os.path.expanduser("~"), ".codex", "sessions", "*", "*", "*",
                                   "rollout-*.jsonl"))
    for path in sorted(files, key=os.path.getmtime, reverse=True)[:5]:
        found = None
        with open(path, encoding="utf-8", errors="ignore") as handle:
            for line in handle:
                if '"rate_limits"' not in line:
                    continue
                match = re.search(r'"primary":\{"used_percent":([0-9.]+),"window_minutes":(\d+),'
                                  r'"resets_at":(\d+)', line)
                if match:
                    found = match
        if found:
            reset = datetime.datetime.fromtimestamp(int(found.group(3)))
            return float(found.group(1)), int(found.group(2)) // 1440, reset
    return None


def main():
    root = project_log_dir()
    logs = sorted(glob.glob(os.path.join(root, "*.jsonl")), key=os.path.getmtime, reverse=True)
    if len(sys.argv) > 1:
        logs = [p for p in logs if os.path.basename(p).startswith(sys.argv[1])]
    if not logs:
        sys.exit("No session log found in " + root)
    main_log = logs[0]
    session = os.path.basename(main_log)[:-6]
    controller = scan(main_log)
    agents = [scan(p) for p in glob.glob(os.path.join(root, session, "subagents", "*.jsonl"))]
    total = controller["units"] + sum(a["units"] for a in agents) or 1.0

    print("Session " + session)
    print("Controller: %s, %d steps, context %s -> %s tokens, %.1fM weighted (%d%%)" % (
        controller["model"], controller["steps"], f"{controller['start']:,}",
        f"{controller['end']:,}", controller["units"] / 1e6, 100 * controller["units"] / total))

    by_model = collections.defaultdict(lambda: [0, 0.0, 0])
    by_role = collections.defaultdict(lambda: [0, 0.0])
    for agent in agents:
        row = by_model[agent["model"]]
        row[0] += 1
        row[1] += agent["units"]
        row[2] += agent["start"]
        role = by_role[role_of(agent["prompt"])]
        role[0] += 1
        role[1] += agent["units"]
    print("Subagents by model:")
    for model, (count, units, start) in sorted(by_model.items(), key=lambda kv: -kv[1][1]):
        print("  %-22s %3d agents, %6.1fM weighted (%d%%), start context about %s tokens" % (
            model, count, units / 1e6, 100 * units / total, f"{start // max(count, 1):,}"))
    print("Subagents by role:")
    for role, (count, units) in sorted(by_role.items(), key=lambda kv: -kv[1][1]):
        print("  %-10s %3d agents, %6.1fM weighted (%d%%)" % (
            role, count, units / 1e6, 100 * units / total))

    allowance = codex_allowance()
    if allowance:
        print("Codex allowance: %.0f%% of the %d-day window used, resets %s" % (
            allowance[0], allowance[1], allowance[2].strftime("%Y-%m-%d %H:%M")))
    else:
        print("Codex allowance: no rate-limit record found in ~/.codex/sessions")


if __name__ == "__main__":
    main()
