# Antigravity CLI (`agy`) headless on native Windows 11: four agent seats (as of 2026-12-01)

Method: pages opened with WebFetch (a small model summarises each page, so quotes are paraphrased unless in quotation marks). I did NOT install or run `agy` on this machine, so nothing below is tested locally. Latest stable per the releases page: 1.5.21 (01 Dec 2026). Several GitHub issues are dated 1 Dec 2026 and concern 1.5.20.

## Install and sign-in on Windows 11

### Takeaway
Official install is one PowerShell line; binary goes to `%LOCALAPPDATA%\agy\bin`. Personal Google AI Ultra sign-in is "Google OAuth" in a browser once; the token then lives in Windows Credential Manager and later runs authenticate silently. That silent reuse in a non-interactive shell is documented as design but unverified on Windows by any source I found.

### Cited Findings
- PowerShell install: `irm https://antigravity.google/cli/install.ps1 | iex` (URL is confirmed on the page). CMD alternative: `curl -fsSL https://antigravity.google/cli/install.cmd -o install.cmd && install.cmd && del install.cmd`. Verify with `agy --version`. First launch asks colour scheme, render mode, workspace trust. — [Getting started](https://antigravity.google/docs/getting-started?tab=cli)
- Binary: `C:\Users\<user>\AppData\Local\agy\bin`; if `agy` is not found, add `%LOCALAPPDATA%\agy\bin` to the user PATH and restart the terminal. — [Getting started](https://antigravity.google/docs/getting-started?tab=cli), [Troubleshooting](https://antigravity.google/docs/cli/troubleshooting/)
- Auto-update can be disabled with env var `AGY_CLI_DISABLE_AUTO_UPDATE=true`; stale lock is at `~/.gemini/antigravity-cli/updater/update.lock`. `agy update` and `agy install` (configures PATH/shell) exist. — [Troubleshooting](https://antigravity.google/docs/cli/troubleshooting/), [CLI reference](https://antigravity.google/docs/cli/reference/)
- Sign-in: on launch the CLI checks the OS keyring (Windows Credential Manager supported); a valid token profile authenticates "silently without opening a browser". With no session, `agy` offers a login method; choose "Google OAuth" for a personal account (Free, Pro or Ultra) and finish in a browser. `/logout` clears it. — [Authenticate](https://antigravity.google/docs/install.md)
- Headless docs: print mode uses cached credentials, so sign in once interactively first. Without a terminal an unauthenticated run exits with an "authentication required" error rather than hanging. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- Alternatives (not for a subscription-only setup): `GEMINI_API_KEY` needs `"modelProvider": "gemini"` in settings.json; `AGY_ADC_AUTH=true` for Application Default Credentials. — [Authenticate](https://antigravity.google/docs/install.md)
- Keyring failures documented only for macOS/Linux; for Windows the page names Credential Manager but gives no fix. — [Troubleshooting](https://antigravity.google/docs/cli/troubleshooting/)
- Latest stable: 1.5.21, 01 Dec 2026 (no year shown on page; footer 2026). Prior: 1.5.20 on 29 Nov, 1.5.19 on 28 Nov. — [Releases](https://github.com/google-antigravity/antigravity-cli/releases)

### Inferences
- Pin or disable auto-update for a controller-run seat; releases land almost daily and have changed headless behaviour (below).

### Gaps
- No source confirms silent credential reuse from a non-interactive child process on Windows (Credential Manager is per-logon-session; a task started from a Claude Code session on the same desktop session should see it, untested).
- Page does not list a CLI OS requirement; "Windows 11 24H2" claim: see sandbox section.

## Headless command: flags, output, exit codes

### Takeaway
Print mode is documented and has a rich JSON/stream-json contract including `conversation_id`. Flag set confirmed from the CLI reference. Your earlier command form is accurate.

### Cited Findings
- Flags (name, default): `-p/--print/--prompt`; `--output-format text|json|stream-json` (text); `--input-format text|stream-json`; `--json-schema <string|file|string|number|integer|boolean>`; `--model <slug>` (list with `agy models`); `--effort low|medium|high|xhigh|max` (model-dependent); `--agent <name>` (`agy agents`); `-c/--continue`; `--conversation <id>`; `--mode accept-edits|auto|plan`; `--add-dir <path>` (repeatable); `--print-timeout` (default `0s` = no limit); `--sandbox` (false); `--dangerously-skip-permissions` (false); `--disable-slash-commands`; `--log-file <path>`; `--project`, `--new-project`, `--remote-control`, `--remote-agent`. — [CLI reference](https://antigravity.google/docs/cli/reference/), [Headless mode](https://antigravity.google/docs/cli/headless.md)
- Default mode in headless: since v1.5.7 `auto` when available, else `default`. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- No working-directory flag is documented; use the process cwd (workspace = cwd) plus `--add-dir`. Unconfirmed on a primary page. — [CLI reference](https://antigravity.google/docs/cli/reference/)
- Stdout carries the response; stderr carries errors, auth prompts, progress, permission notices. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- `--output-format json` envelope fields: `conversation_id`, `status`, `response`, `error` (failures), `duration_seconds`, `num_turns`, `structured_output`/`json_schema` (with `--json-schema`), `usage` (input, output, thinking, cache-read, total). `status` values: SUCCESS, ERROR, CANCELED, INTERRUPTED, INVALID, WAITING, RUNNING. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- `stream-json`: NDJSON; starts with `init`, then `step_update` events (types `user_input`, `agent_response`, `tool`, `checkpoint`; states ACTIVE/DONE), ends with `result`. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- Multi-turn in one process: `--input-format stream-json` with `--output-format stream-json`, one `user` event per line on stdin, only `text` blocks; closing stdin ends the session; exit 1 for invalid JSON/missing event/non-text block, exit 2 for control messages or slash commands such as `/model`. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- Exit codes: success 0; no response = non-zero with reason on stderr; unknown `--model` = non-zero, no fallback. Unobtainable approvals are soft-denied: run continues, exit 0, notice on stderr. — [Headless mode](https://antigravity.google/docs/cli/headless.md)
- Resume: `--conversation <id>` (id from the previous JSON `conversation_id`); since 1.5.20 an unknown id exits non-zero instead of silently starting a new conversation with exit 0. `--continue` takes the most recent. — [Headless mode](https://antigravity.google/docs/cli/headless.md), [Releases](https://github.com/google-antigravity/antigravity-cli/releases)
- 1.5.14: json/stream-json now report SUCCESS after a successful retry instead of ERROR. 1.5.19: `-p --mode auto` fallback warning gives the reason Auto cannot run. — [Releases](https://github.com/google-antigravity/antigravity-cli/releases)
- Where files go: transcripts at `brain/<id>/.system_generated/logs/transcript.jsonl` (under the agy data dir, exact root unconfirmed) and a per-conversation sqlite store; maintainer-endorsed forum answer calls `transcript.jsonl` the supported way to audit a run. — [Issue 76](https://github.com/google-antigravity/antigravity-cli/issues/76), [forum](https://discuss.ai.google.dev/t/is-external-orchestration-of-antigravity-cli-headless-mode-supported-with-account-based-usage/183051) (author not shown as staff)
- Settings: `~/.gemini/antigravity-cli/settings.json` (Windows: under `%USERPROFILE%`); keybindings in same dir. — [Settings and tips](https://antigravity.google/docs/cli/using/)

### Inferences
- Suggested Git Bash form (derived from docs, not tested): `cd <worktree> && agy -p "$(cat prompt.txt)" --output-format json --mode auto --model <slug> --effort high --print-timeout 20m < /dev/null > out.json 2> err.txt`. Parse `.response` and `.conversation_id` from `out.json`. Redirecting stdin from NUL/`/dev/null` is the workaround reporters used for hangs (below).
- Run `agy models` first; model slugs (for example `gemini-3.8-flash-high` seen in a 1.3.5 report) change.

### Gaps
- Log directory root for `--log-file` default and transcripts on Windows not given on any page I read. Exit code for timeout not documented.
- Prompt-from-file or prompt-on-stdin in text mode: not documented (the `-p` argument is the prompt; 1.1.1 notes say `agy -p` no longer reads stdin when prompt is a flag).

## Permissions and sandbox, headless on Windows

### Takeaway
Pre-approve with `permissions.allow` entries like `command(git)` and `command(regex:...)`, but on Windows command matching is exact full-line only, so `gradlew` rules are brittle. The Windows sandbox needs Windows 11 24H2 plus the August 2026 update and has an open 1.5.20 failure; `--mode auto` forces the sandbox. Safest working route is probably `--dangerously-skip-permissions` inside a disposable worktree, or sandbox off.

### Cited Findings
- Rule form `action(target)`; Deny beats Ask beats Allow; actions: `read_file`, `write_file`, `read_url`, `execute_url`, `command` (prefix, `regex:`, or `*`), `unsandboxed` (CLI: business/enterprise only), `mcp(server/tool|server/*|*)`. Settings: `{"permissions":{"allow":[...],"deny":[...],"ask":[...]}}` in `~/.gemini/antigravity-cli/settings.json`; also `agentMode` and `toolPermission`. — [Agent permissions](https://antigravity.google/docs/permissions.md)
- Windows specifics: "Windows shells always use exact full-line matching"; drive letters are stripped from paths and backslashes converted. Pipelines and `&&`/`;` chains are evaluated normally. — [Agent permissions](https://antigravity.google/docs/permissions.md)
- CLI modes: `auto` (approves workspace edits, allows reads outside the workspace from 1.5.14, runs commands in the sandbox, risky commands outside still ask); `accept-edits`; `default`. `toolPermission`: `request-review` (default), `strict`, `always-proceed` (= `--dangerously-skip-permissions`), `proceed-in-sandbox`. If no sandbox is available `proceed-in-sandbox` behaves like `request-review`. — [Agent permissions](https://antigravity.google/docs/permissions.md)
- `--mode auto` "requires the terminal sandbox" and is unavailable for business/enterprise accounts. — [CLI reference](https://antigravity.google/docs/cli/reference/)
- Sandbox on Windows requires "Windows 11 24H2 or later with the August 2026 update or later"; `enableTerminalSandbox` default false; auto mode turns it on. Project folders read-write, temp dirs and common build caches writable, on Windows folders outside the user profile are readable but not writable; `~/.ssh`, `.env`, `~/.git-credentials` blocked; sandboxed commands have no network unless `read_url(domain)` allowed. — [Terminal sandbox](https://antigravity.google/docs/sandbox?tab=cli)
- Sandbox page does not say how `git commit` or writes to `.git` behave; `command(git push)` can be allowed to run outside the sandbox, but `unsandboxed` is business/enterprise only in the CLI. — [Terminal sandbox](https://antigravity.google/docs/sandbox?tab=cli), [Agent permissions](https://antigravity.google/docs/permissions.md)
- Open Windows bugs: #2078 (1.5.20, Win 11 Pro 25H2 build 26200, PowerShell 5.1, opened 1 Dec 2026): every sandboxed `run_command` fails with "exebox: creating sandbox: CreateProcessSecurityEnvironment: The process cannot access the file because it is being used by another process"; a file lock on `WebCacheLock.dat`; writing a workspace file from the sandbox was denied; agent then retries with `BypassSandbox: true`; no replies, Backlog. — [#2078](https://github.com/google-antigravity/antigravity-cli/issues/2078)
- #2072 (1.5.20, Win 11 Home 26200, Git Bash, opened 1 Dec 2026): in headless print mode `toolPermission: "proceed-in-sandbox"` does not stop a `run_command` with `BypassSandbox: true`; it runs unprompted; reporter's workaround is a `PreToolUse` hook returning `{"decision":"deny"}`. Related #286 (print mode auto-confirms bypass; closed 6 Jun 2026 for the `--sandbox` part only), #36, #1964. — [#2072](https://github.com/google-antigravity/antigravity-cli/issues/2072), [#286](https://github.com/google-antigravity/antigravity-cli/issues/286)
- #565 (Windows PowerShell, version unknown): `command(...)` allow entries still showed the "Run command?" prompt even with `always-proceed`; closed by the author 14 Jul 2026 with no fix stated. — [#565](https://github.com/google-antigravity/antigravity-cli/issues/565)
- Earlier claim "headless auto needs Windows 11 24H2": partly right; the doc says 24H2 plus the August 2026 update, and it concerns the sandbox, which `auto` needs. This PC reports build 10.0.26300 (above 26100), so the OS gate probably passes; unverified.

### Inferences
- With Windows exact-line matching, `command(./gradlew build)` would not match `gradlew.bat build --no-daemon`; use `regex:` with the exact full line, or skip allow rules and use `--dangerously-skip-permissions` in a throwaway worktree. For the review seat, `--mode plan` (listed in the CLI reference; behaviour not described on pages I read) is the read-only candidate; unconfirmed.
- Because #2072 shows bypass is auto-confirmed in print mode, do not rely on the sandbox as a security boundary for untrusted prompts.

### Gaps
- Whether `git commit` works in a sandboxed Windows worktree: undocumented.
- Whether `plan` mode really blocks writes in headless: undocumented in what I read.

## Project instruction files, skills, MCP

### Takeaway
All three are supported and documented.

### Cited Findings
- Rules: per workspace and each parent up to repo root: `AGENTS.md` or `GEMINI.md`, `.agents/AGENTS.md`/`.agents/GEMINI.md`, `.agents/rules/*.md` (legacy `.agent/rules`); global `~/.gemini/AGENTS.md`, `~/.gemini/GEMINI.md`, `~/.gemini/config/{AGENTS,GEMINI}.md`, `~/.gemini/config/rules/*.md`. Rules are cumulative; files over 24,000 bytes truncated; `rules/*.md` need YAML frontmatter with valid `trigger` or are silently dropped. — [Rules](https://antigravity.google/docs/rules?tab=cli)
- Skills: `<workspace>/.agents/skills/<name>/SKILL.md` (and parent folders to repo root), global `~/.gemini/config/skills/`, CLI-only `~/.gemini/antigravity-cli/skills/` and `~/.gemini/skills/`; frontmatter `description` required. `--disable-slash-commands` turns off skill expansion in print mode. — [Skills](https://antigravity.google/docs/skills?tab=cli), [CLI reference](https://antigravity.google/docs/cli/reference/)
- MCP: global `~/.gemini/config/mcp_config.json`, workspace `<ws>/.agents/mcp_config.json`; format `{"mcpServers":{"name":{"command","args","env"}|{"serverUrl","headers"}}}`; per-server `enabledTools` (allowlist) and `disabledTools` (denylist); permission rules `mcp(server/tool)`; unconfigured MCP tools default to Ask (so allow them in headless). `agy mcp` subcommand has add/remove/list/enable/disable per CLI reference, though the MCP page does not mention `agy mcp add`. — [MCP](https://antigravity.google/docs/mcp?tab=cli), [CLI reference](https://antigravity.google/docs/cli/reference/)

### Inferences
- The project's `CLAUDE.md` is not read; `AGENTS.md` would be. Whether `.agents/skills` in this repo (used by Codex per project notes) loads as-is: format matches, untested.

### Gaps
- Windows-specific MCP notes: none on the page.

## Image input headless (seat c)

### Takeaway
Images are supported by the model and agent file reading, and PNG is a listed format. No headless attach flag exists. The route is to name the PNG path in the prompt and let the agent `read_file` it. Not documented for print mode; one regression history.

### Cited Findings
- Interactive attach: type `@` for files/dirs or Ctrl+V to paste media. Supported images: PNG, JPEG, GIF, WebP, BMP, TIFF, SVG. No size limits listed. — [Prompting](https://antigravity.google/docs/cli/prompting/)
- `@` mention only passes the full path to the agent, which reads it on demand; the CLI can mention only files and directories; mentioning does not grant access. — [@ mentions](https://antigravity.google/docs/at-mentions?tab=cli)
- Agent `read_file` returns images/video inline (reported by users; four PNG screenshots about 5.3 MB total in one session). — [#2094](https://github.com/google-antigravity/antigravity-cli/issues/2094)
- Regression: after an Aug 2026 auto-update the CLI stopped reading `.png` files; fixed in v1.1.11. 1.5.18 rejects truncated/corrupt images with an error; 1.5.21 caps decoded size per axis. — [forum](https://discuss.ai.google.dev/t/antigravity-cli-stopped-reading-png-files/177160), [Releases](https://github.com/google-antigravity/antigravity-cli/releases)
- Headless input docs cover text blocks only (`--input-format stream-json`: `text` is the only block type). — [Headless mode](https://antigravity.google/docs/cli/headless.md), [#1265](https://github.com/google-antigravity/antigravity-cli/issues/1265)
- Media in context is re-sent every turn and slows later steps (turn latency 11.5 s no media, 80 s with PNGs; cachedInputTokens 0). — [#2094](https://github.com/google-antigravity/antigravity-cli/issues/2094)

### Inferences
- Judge command (untested): `agy -p "Read C:/path/shot.png with your file tool, then judge it against: <expectation>. Reply as JSON." --json-schema verdict.json --output-format json --mode plan < /dev/null`. Test with a PNG containing a known colour or text to prove pixels reach the model.
- Use `--json-schema` to get a machine-readable verdict.

### Gaps
- No primary page states a PNG size limit or confirms pixel viewing in print mode; Windows read permission for paths outside the workspace needs `--add-dir` or a `read_file` allow rule (auto mode allows outside reads from 1.5.14).

## Video input headless (seat d)

### Takeaway
The CLI's agent file tool can ingest a local MP4, but only as 1 frame per second at low resolution, no audio confirmed, no control over sampling, and no documented size or duration cap. Treat as "works poorly, undocumented for headless". Full-fidelity video understanding needs the API (not in your subscription-only plan).

### Cited Findings
- Interactive attach of MP4, MOV, WebM, AVI documented. — [Prompting](https://antigravity.google/docs/cli/prompting/)
- Measured on 1.5.20: `read_file` samples video "always" at 1 fps, about 60 tokens per frame (low media resolution); no `Fps`/offset parameters; no settings or flag for sampling. Max duration or size not stated. — [#2057](https://github.com/google-antigravity/antigravity-cli/issues/2057)
- A 25 MB MP4 plus PNGs gave 246 s median turn latency, a 10-minute stream idle timeout once, and zero cache hits; the media stays inline on later turns. — [#2094](https://github.com/google-antigravity/antigravity-cli/issues/2094)
- #1265 (open, feature request): no documented headless native-video path input and no agentic video-understanding control; audio use not confirmed. #560 reports hangs on large MP4 upload; #244 covers audio attachments; #1864 video may be re-uploaded on later turns; #2039 `agy acp` silently drops video sent as embedded resource. — [#1265](https://github.com/google-antigravity/antigravity-cli/issues/1265), [#2039 etc. listing](https://github.com/google-antigravity/antigravity-cli/issues?q=is%3Aissue+video+OR+mp4)
- 1.5.16: audio and video up to 200 MB open/play/download in Remote Control view (display feature, not model input). — [Releases](https://github.com/google-antigravity/antigravity-cli/releases)

### Inferences
- For 5 to 60 s playtest clips, 1 fps cannot see short animation events. Better: extract frames or a contact sheet with ffmpeg and judge PNGs (seat c), as your video tooling already does.

### Gaps
- Gemini app / Antigravity app routes that an agent could drive inside the subscription: not researched here. Whether the Antigravity app (2.37.0 download shown) offers richer video analysis is unknown.
- No source states whether audio is passed to the model.

## Windows issues, hang bug state

### Takeaway
The silent-output/hang bug (#76) was declared fixed in 1.1.1 (12 Jul 2026), but its sibling #318 was closed 3 Sep as "obsolete" and then reproduced by three users on 1.2.0, 1.2.3 and 1.4.10 (Windows 11, including a real PowerShell TTY). Not resolved on 1.5.x as far as public evidence shows; no maintainer answer to those reports. Test on this machine before trusting.

### Cited Findings
- #76 (opened 21 May 2026, Win 11, 1.0.0; closed 12 Jul 2026): symptoms exit 0 with empty stdout when piped; hangs when stdin is an open pipe, gone with stdin as `/dev/null`; 1.0.15 fixed output going to `CONOUT$`; 1.1.1: errors to stderr with non-zero exit, `agy -p` no longer reads stdin when prompt is a flag. 1.0.14 reported under Git Bash. Silent exit-0 was partly swallowed server errors such as quota `RESOURCE_EXHAUSTED`. Reporter workarounds: stdin to NUL, read the transcript.jsonl, tell the prompt to write answer to a file, ConPTY wrapper (mixed results). — [#76](https://github.com/google-antigravity/antigravity-cli/issues/76)
- #318 (print mode hangs non-TTY; 1.0.6 Win 10/11 PowerShell, CMD, Node spawn; closed completed 3 Sep 2026 by a collaborator as obsolete). Later: 1.2.0 Linux (11 Sep), 1.2.3 Linux (15 Sep), 1.4.10 Windows 11 (29 Oct; empty output even with TTY and `stream-json`, only `init` event; also with `--mode plan`, `--sandbox`, MCP off); asked to reopen; no maintainer reply. — [#318](https://github.com/google-antigravity/antigravity-cli/issues/318)
- 1.5.15 fixed a false "terminal does not support alt screen" warning in PowerShell/CMD; 1.5.14 rejects UNC/device paths; 1.5.17/1.5.18 fix plugin paths across drive letters. No Windows headless hang fix listed for 1.5.14 to 1.5.21. — [Releases](https://github.com/google-antigravity/antigravity-cli/releases)
- Open 1 Dec 2026: #2078 and #2072 (see permissions section). I did not read the full open-issue list for long paths or Gradle; no such issue seen.

### Inferences
- A trial on this PC takes minutes: run `agy -p "say hi" --output-format json --print-timeout 2m < /dev/null` from Git Bash and PowerShell (`< NUL` is not valid PowerShell; use `Start-Process -RedirectStandardInput` or `cmd /c "agy ... < NUL"`). Always keep a hard outer timeout, since `--print-timeout` was reported not to bound hangs.

### Gaps
- Whether 1.5.21 still hangs on Windows: no data. Gradle/long-path issues not searched in the tracker.

## Limits on automation, terms and staff statements

### Takeaway
Primary sources (Terms Section 6 and the current FAQ) permit headless `agy -p` including as a tool or subagent from another harness. Community "staff" replies conflict; the FAQ is the stronger source. No concurrency limit is documented anywhere I read.

### Cited Findings
- FAQ "Can I use Antigravity CLI headless mode from another harness or share accounts?": "Yes, running the unmodified Antigravity CLI in headless mode (`agy -p`)" "—including calling it as a tool or subagent from another harness—is permitted under our Terms of Service"; repurposing the harness as a raw model proxy for an external agent loop is not allowed; you may not share, pool or resell entitlements across users. — [FAQ](https://antigravity.google/docs/faq.md)
- FAQ on third-party software (Claude Code, OpenClaw, OpenCode): running the unmodified harness through its supported interfaces is permitted, including a third-party UI via Agent Client Protocol; using entitlements or OAuth tokens inside third-party tools is not. — [FAQ](https://antigravity.google/docs/faq.md)
- Terms Section 6 lists "using the Antigravity CLI in headless mode" and "calling it as a tool or subagent from another harness" as permitted; prohibits "using entitlements or credentials (such as OAuth tokens)" in third-party software and "repurposing the Antigravity harness to act as a raw model proxy for an external agent loop or inference backend". No effective date shown on the page I got. — [Terms](https://antigravity.google/terms)
- Conflicting forum replies (author Ambati_Rajendra, whose staff status the pages do not show): 7 Sep and 28 Sep 2026 say local headless runs and plan/review-by-external-agent are compliant; 25 Sep 2026 says wrapping `agy -p` in a local MCP server for third-party agents is "not permitted" and Pro quota "cannot be used to power third-party agents". — [thread 181088](https://discuss.ai.google.dev/t/is-orchestrating-the-official-antigravity-cli-from-a-local-multi-agent-coding-application-allowed/181088.md), [thread 185494](https://discuss.ai.google.dev/t/headless-agy-runs-launched-by-a-script-from-another-ai-coding-tool-within-the-additional-terms/185494), [thread 184829](https://discuss.ai.google.dev/t/is-using-the-official-agy-cli-through-a-local-mcp-server-with-third-party-ai-agents-permitted/184829)
- A user on 27 Oct 2026 quoted an older FAQ line "wrapping `agy` in another application is unsupported on consumer plans"; the current FAQ I fetched has no such sentence. — [forum](https://discuss.ai.google.dev/t/is-external-orchestration-of-antigravity-cli-headless-mode-supported-with-account-based-usage/183051)
- Headless usage "consumes the exact same account entitlements and subscription limits" as interactive (a reply of unknown staff status, 15 Sep 2026). — same forum thread
- Quota: Ultra "highest, most generous quota, refreshed every five hours" and "highest weekly rate limits"; limits "exist to prevent abuse" and "are subject to modification"; no automation or concurrency statement. — [Plans](https://antigravity.google/docs/plans?app=cli). Forum users report Ultra weekly caps hit fast and quota burn with Claude/GPT models (anecdotal) — [forum](https://discuss.ai.google.dev/t/google-ai-ultra-max-20x-quota-issue-20-weekly-limit-gone-in-one-hour/174110)

### Inferences
- Claude Code starting `agy -p` as a child process fits the FAQ "tool or subagent from another harness" sentence. Do not wrap it as a model proxy or an MCP bridge that forwards raw prompts. The 25 Sep MCP-bridge reply shows risk if you build an MCP wrapper.
- Two parallel `agy` in two worktrees: nothing forbids it in the primary sources; quota is shared; untested for lock contention (`~/.gemini/antigravity-cli` state).

### Gaps
- No official concurrency or per-minute limit found. No Google-staff-badged statement confirmed (pages did not show badges).

## Summary table

| Seat | Verdict | Command (untested, from docs) | Main risk |
|---|---|---|---|
| (a) Build in worktree, Gradle, tests, report | Works with a workaround (unverified on this PC) | `cd <worktree>; agy -p "<task>" --output-format json --mode auto --dangerously-skip-permissions --print-timeout 30m < NUL` (or sandbox off); resume with `--conversation <id>` | Windows hang (#318 on 1.4.10), sandbox failure #2078, exact-line allow rules, `BypassSandbox` auto-approved (#2072) |
| (b) Review diff read-only | Works with a workaround | `agy -p "Review this diff ..." --mode plan --output-format json < NUL` (plan mode write-blocking undocumented headless; add `deny` rules `write_file(*)`, `command(*)`... unconfirmed syntax) | Not truly read-only unless verified; same hang risk |
| (c) Judge PNG screenshots | Undocumented (model and format support documented, no headless attach flag) | `agy -p "Read <abs path>.png with your file tool; judge vs <expectation>" --json-schema <file> --output-format json < NUL` | Pixels may not reach model in print mode; PNG read regressions seen before; no size limits stated |
| (d) Watch MP4 | Works poorly / undocumented for headless | same as (c) with an mp4 path (1 fps, low-res, no audio confirmed); prefer ffmpeg frames then seat (c) | 1 fps misses short events; slow turns and stalls on large files; API-only for real video understanding |

Overall: terms permit it; the technical blocker is whether `agy -p` returns output reliably on native Windows at 1.5.21. Run the two-minute smoke test above before committing to any seat.
