---
name: run-package
description: Run or plan one Project Nublar work package. Use when the lead says "run <package>" or "plan <package>".
---

# Run a package

Use superpowers:subagent-driven-development. These rules add to it. The lead's standing rules win over this file.

## Models and efforts
- Name the model and the effort on every dispatch. Never leave either to the session default, and never ask the lead to set one.
- Opus: effort xhigh. Fable and Sonnet: effort high.
- Codex takes its model and effort from .codex/config.toml.
- On the first package, read /tasks once and confirm each subagent shows the effort named here.
- Use only the Claude and ChatGPT subscriptions. Never use an API key or paid credits.

## Start
- Read only this package's section of docs/plan/engineering-backlog.md and of the feature specs.
- Sonnet runs the full suite on the starting commit and files what already fails.

## Plan
- Fable writes the task plan. Stop once for the lead's go. For "plan <package>", stop here.

## Build each task
- Lane 1 package: an Opus subagent builds it.
- Lane 2 package: run `codex exec "<implementer prompt>"` as a background command and wait for it to exit. Its last message is the implementer's report.
- Before every `codex` command, set `TEMP` and `TMP` to a small folder outside `AppData\Local\Temp` (on the lead's PC: `%USERPROFILE%\.cache\codex-tmp`), and set `JAVA_HOME` to the JDK 25 root. With a large Temp folder the Codex sandbox setup stalls and no command starts.
- Codex compiles in its sandbox only with `[windows] sandbox = "unelevated"` and `~/.gradle` as a writable root. Both are in the lead's user Codex config, not in this repository.
- Routine tasks (recipes, language lines, generated data): Sonnet in lane 1, `codex exec -m gpt-6.2-sol` in lane 2.
- Before writing against a game or loader class, look it up through the minecraft-modding MCP server. Its answers are hints: compile after every task.
- A fresh Opus subagent reviews every task.
- Fixes go back to the builder. For Codex: `codex exec resume --last "<findings>"`.
- Five fix rounds at most. Then record a ruling in the ledger and go on.

## Art and side work
- Art: for an agent-made art row, put what there is to look at in one folder: client screenshots once D401 is agreed, and still frames of the clip previews, cut with ffmpeg once the lead has agreed to it. A fresh Opus subagent looks at them. Its notes join the one fix pass. With nothing to look at, send the row to the lead's check in game. Motion and sound are the lead's to check.
- Side work: while waiting for the lead, give Sonnet the next item of the side list on its own branch. A fresh Opus reviews it. Add it to the next decisions list.
- Milestone: before a milestone gate, an Opus subagent scans the specs, the backlog and the Art list for lines that disagree, and adds them to the decisions list.

## Verify
- Sonnet: both loaders, unit tests, GameTests, the dedicated server, and the client screenshots once D401 is agreed.

## Final reviews
- Run `codex review --base <base branch>` as a background command.
- Fable reviews the whole branch.
- Put both lists into one fix pass. A finding counts only if it names an unmet acceptance line or real breakage.

## Hand back
- One decisions list for the lead, one decision per line. Never push or merge.

## When a call fails or a model hits its limit
- Fable: use Opus on max. Opus: use `codex exec`. Astra: use Opus.
- If both subscriptions are out, stop and say so in the decisions list. Never switch to an API key or paid credits.
- Name the fallback in the decisions list.

## Lanes
- Lane 1, built by Opus: M0.B00, F1.10, F1.11, F1.4, F1.5, F1.6, F1.8, F1.12, F2.1A, F2.5, F2.0, F2.4, F3.2, F3.1, F4.2, BH.1
- Lane 2, built by Astra: F1.1, F1.3, F1.2, F1.9, F1.7, F2.2, F2.1B, F2.1C, F2.3, F2.7, F2.6, F3.3, F3.4, F4.1, BH.2
