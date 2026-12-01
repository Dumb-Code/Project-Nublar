# Codex CLI headless tuning and Antigravity CLI (agy) headless on Windows 11 (as of 2026-11-30)

Method note: OpenAI docs moved from developers.openai.com to learn.chatgpt.com (308 redirects). Pages were read through a fetch tool that summarizes, so exact wording is reliable for key names and flags but not for prose. Pages truncated at 100k chars: some config-reference entries were read from a second chunk. Latest Codex release seen on GitHub: 0.174.0-alpha.12 (stable list not shown; the release page gave no notes). I did not open per-release notes, so "what changed after 0.172" is unconfirmed.

## 1. Codex CLI: exec flags, resume by id, profiles, structured output

### Takeaway
`codex exec` has every flag you asked about. Resume by id is supported (`codex exec resume <SESSION_ID>`), which fixes the `--last` race with parallel worktrees. `profiles` is no longer an inline table: profiles are files in `$CODEX_HOME`, which explains the 0.172 rejection of `[profiles.routine]`.

### Cited Findings
- `codex exec` flags: `--json` (also `--experimental-json`, JSONL events), `--output-last-message`/`-o <path>`, `--skip-git-repo-check`, `--cd`/`-C <path>`, `-c key=value` (repeatable), `--ephemeral` (no rollout files saved), `--image`/`-i path[,path]`, `--output-schema <path>` (JSON Schema the final answer must match). `--add-dir` is a global flag, not in the exec table. — [CLI reference](https://learn.chatgpt.com/docs/developer-commands?surface=cli)
- Resume: `codex exec resume [SESSION_ID] [PROMPT]`; SESSION_ID is a UUID or session name; `--last` = most recent session in current directory; `--all` with `--last` includes other directories; `-i` attaches images. Fork: `codex exec fork <SESSION_ID> [PROMPT]`. — [CLI reference](https://learn.chatgpt.com/docs/developer-commands?surface=cli)
- A resumed session reuses its working directory, workspace roots and sandbox. To change them, pass `-C`, `--sandbox` or `--add-dir` BEFORE `resume`. — [Non-interactive mode](https://learn.chatgpt.com/docs/non-interactive-mode.md)
- `--json` event types: `thread.started`, `turn.started`, `turn.completed`, `turn.failed`, `item.*`, `error`. `turn.completed` has `usage` (input, cached input, output, reasoning output tokens). The thread id for resume comes from `thread.started` (the thread-id field name is not on the page; unconfirmed). — [Non-interactive mode](https://learn.chatgpt.com/docs/non-interactive-mode.md)
- Prompt via stdin: `codex exec -` (or no prompt) uses stdin as the whole prompt; prompt argument plus piped stdin treats stdin as extra context. — [Non-interactive mode](https://learn.chatgpt.com/docs/non-interactive-mode.md)
- Default exec sandbox is read-only; `--full-auto` is no longer supported; use `--sandbox workspace-write` or `--approve-for-me`. Project config and project MCP servers load only for trusted projects (`--trust` saves trust). `--ignore-user-config`, `--ignore-rules` exist. An enabled MCP server with `required = true` that fails to start aborts the run. — [Non-interactive mode](https://learn.chatgpt.com/docs/non-interactive-mode.md)
- Profiles: files at `$CODEX_HOME/<profile-name>.config.toml`, selected with `--profile <name>`; the `profile` and `profiles` keys are ignored in project-local config. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)
- Sandbox/approval flags: `--sandbox/-s` read-only|workspace-write|danger-full-access; `--ask-for-approval/-a` on-request|never; `--approve-for-me` (alias `--not-so-yolo`); `--yolo`. — [CLI reference](https://learn.chatgpt.com/docs/developer-commands?surface=cli)

### Inferences
- Replace `[profiles.routine]` with a file `~/.codex/routine.config.toml` (holding `model = "gpt-6.2-sol"`, reasoning effort) and call `codex exec --profile routine ...`. Whether `--profile` works in 0.172 specifically is unconfirmed; `-m gpt-6.2-sol` already works and needs no change. Per-task `-c model_reasoning_effort="medium"` is the safe route.
- For parallel worktrees: read the id from the first `thread.started` event of a `--json` run (or from `-o`-adjacent logging), store it per task, and call `codex exec resume <ID> "<findings>"` with `-C <worktree>` before `resume`.
- Use `-o <file>` plus `--output-schema` to get a verdict JSON (for example `{status, files_changed, commit}`) without parsing the stream.

### Gaps
- Release notes after 0.172.0 (profile syntax change date, exact stable version): release page showed only alpha 0.174.0-alpha.12, no notes.
- Exact JSON field name of the thread id.

## 2. Letting Codex commit inside a git worktree on Windows

### Takeaway
The sandbox deliberately keeps `.git` and `gitdir:` pointer targets read-only even in workspace-write. No documented Codex setting for worktree gitdirs was found. Practical fix: add the worktree's gitdir and the main repo's `.git` as writable roots, or let the controller commit. Both are trial only.

### Cited Findings
- Codex's Windows sandbox design: a sandbox SID gets write on cwd and `writable_roots`, and is explicitly denied write on `<cwd>/.git`, `<cwd>/.codex`, `<cwd>/.agents`. — [OpenAI, building the Windows sandbox](https://openai.com/index/building-codex-windows-sandbox/) (via search snippet; page itself not opened)
- Docs state workspace-write keeps `.git/` and `gitdir:` pointers (worktree references) read-only. — [mintlify mirror of sandboxing docs](https://www.mintlify.com/openai/codex/concepts/sandboxing) (secondary; search snippet only)
- A worktree's `.git` is a file with `gitdir: <path>`; commit needs write to that gitdir and the common dir. — [Claude Code issue describing the same mechanism](https://claudeissues.com/issue/33615-sandbox-doesnt-allowlist-git-worktree-gitdir-blocking-all-git-writes) (different tool, same mechanism)
- Key for extra roots: `sandbox_workspace_write.writable_roots` (array of strings); also `exclude_slash_tmp`, `exclude_tmpdir_env_var`, `network_access`. `--add-dir <path>` is the CLI flag. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference), [CLI reference](https://learn.chatgpt.com/docs/developer-commands?surface=cli)
- A user on elevated sandbox reported worktree edits outside the project failing until ACLs were repaired from an Administrator shell. — [OpenAI community thread](https://community.openai.com/t/apply-patch-file-editing-constraints-prevent-codex-from-editing-files/1392483)

### Inferences
- Because `.git` deny rules are applied inside writable roots, adding the gitdir via `--add-dir` may still be denied if the path ends in `.git`. Test: `git rev-parse --git-dir --git-common-dir` in the worktree, pass those with `--add-dir`, then `git commit`. If still denied, the controller commits (one `git add -A; git commit` per task is cheap) and Codex is told "do not commit".

### Gaps
- No primary page confirming that `--add-dir` on a gitdir lifts the `.git` deny on Windows. Unconfirmed.

## 3. Project instructions, skills, MCP, context size

### Takeaway
`AGENTS.md` is concatenated root to cwd, capped at 32 KiB by default. MCP has per-server allow/deny lists and timeouts. Skills locations were not confirmed on a primary page.

### Cited Findings
- Global: `~/.codex/AGENTS.override.md` if non-empty, else `~/.codex/AGENTS.md`. Project: walk from project root (usually Git root) to cwd; per directory check `AGENTS.override.md`, `AGENTS.md`, then `project_doc_fallback_filenames`; at most one file per directory; concatenate root-down; stop at size limit. `project_doc_max_bytes` default 32 KiB (32768). — [AGENTS.md guide](https://learn.chatgpt.com/docs/agent-configuration/agents-md.md)
- `project_root_markers` (array) sets root detection. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)
- MCP per server: `enabled_tools` (allow list), `disabled_tools` (applied after), `tool_timeout_sec` (default 60), `startup_timeout_sec` (default 10), `required`, per-tool `output_token_limit`. `features.mcp_lazy_stdio_startup` defaults true. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)
- Skills: `skills.config` (array of objects enabling/disabling skills by name), `skills.bundled.enabled` default true. The AGENTS.md page does not name `.agents/skills` or `~/.codex/skills`. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)

### Inferences
- With `@adhisang/minecraft-modding-mcp`, set `enabled_tools = [...]` to only the lookups agents use (find-class, get-class-source, etc.). Each exposed tool schema costs context on every turn. How much is not measured; unconfirmed.
- Keep project AGENTS.md well under 32 KiB; anything past the cap is silently dropped (stated as "stop at limit").

### Gaps
- Skills directories (`.agents/skills`, `~/.codex/skills`) not confirmed on a primary page I opened.
- Real context cost of MCP tool schemas: not found.

## 4. Reading plan usage and limits non-interactively

### Takeaway
No official non-interactive command or documented flag was found. Rate-limit samples are written to local session files by the client, and third-party tools read them; the schema is undocumented.

### Cited Findings
- Local rollout JSONL under `~/.codex/sessions` contains `token_count` events with `rate_limits` payload: `primary.used_percent`, `secondary.used_percent`, `plan_type`, `resets_at`. — [openai/codex issue 28879](https://github.com/openai/codex/issues/28879) (search snippet), [codexusage source](https://docs.rs/crate/codexusage/0.4.0/source/src/app/codex_limits.rs)
- primary = rolling 5-hour window, secondary = rolling 7-day window (from a third-party monitor). A tool notes `/status` needs at least one message first. — [codex-cli-usage](https://pypi.org/project/codex-cli-usage/), [codex-ratelimit](https://github.com/xiangz19/codex-ratelimit)
- `--json` `turn.completed` only carries token counts, not plan limits. — [Non-interactive mode](https://learn.chatgpt.com/docs/non-interactive-mode.md)
- `[features.rollout_budget]` (`enabled`, `limit_tokens`, `prefill_token_weight` 1.0, `sampling_token_weight` 1.0, `reminder_at_remaining_tokens`) is a self-imposed token cap, off by default, not plan data. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)

### Inferences
- A controller can read the newest `rate_limits` sample from the newest `~/.codex/sessions/**/rollout-*.jsonl` after each task (tail the file, find the last `token_count`). Do not pass `--ephemeral` if you want this (it stops rollout files being saved). Trial only, because the schema is unofficial and may change.

### Gaps
- No official command; pages not opened for the issue 28879 body.

## 5. Context, compaction and token economy keys

### Takeaway
Exact keys exist; most have no stated default. Only `project_doc_max_bytes` (32768) and `model_auto_compact_token_limit_scope` (`total`) have documented defaults.

### Cited Findings
- `model_auto_compact_token_limit` (number): threshold for auto compaction; unset uses model defaults. `model_auto_compact_token_limit_scope`: `total` | `body_after_prefix`, default `total`. `model_context_window` (number), no default stated. `tool_output_token_limit` (number): budget for storing each tool output in history, no default stated. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)
- `model_reasoning_summary`: auto|concise|detailed|none (no default stated). `model_verbosity`: low|medium|high (unset = model default). `model_reasoning_effort` is the key you already use. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)
- `web_search`: disabled|cached|indexed|live, default `cached` (`live` with full-access sandbox). `features.view_image` default true. `history.persistence` save-all|none. — [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)

### Inferences
- Candidate trial for exec tasks: `-c tool_output_token_limit=8000` (Gradle logs are the big output), `-c model_reasoning_summary="none"`, `-c model_verbosity="low"`, `-c web_search="disabled"`. Values are my guesses; no OpenAI guidance giving numbers was found.

### Gaps
- OpenAI's long-running-task recommendations page was not found or opened. Defaults for `tool_output_token_limit` and `model_auto_compact_token_limit` unknown.

## 6. `codex review`

### Takeaway
Supports base branch, one commit, or uncommitted changes, and also custom instructions, but these four are mutually exclusive.

### Cited Findings
- Options: `--base <branch>`, `--commit <SHA>` (with `--title`), `--uncommitted`, `PROMPT` (custom instructions; `-` reads stdin), `--trust`, `--strict-config`. `--uncommitted`, `--base`, `--commit` and PROMPT are mutually exclusive. — [CLI reference](https://learn.chatgpt.com/docs/developer-commands?surface=cli)

### Inferences
- `codex review --base integration/1.20.1` cannot also carry a prompt. To give focused instructions, use `codex exec "review <range> for X"` instead (loses the built-in review format). A commit range is not supported; use one `--commit` per commit or `--base`.

### Gaps
- Output format of `review` not found.

## 7. Windows specifics

### Takeaway
Docs now call `elevated` the preferred legacy fallback after MXC, and `unelevated` the secondary fallback with weaker network isolation. Temp-folder stall is not documented.

### Cited Findings
- `[windows] sandbox = "mxc" | "elevated" | "unelevated"`; `features.prefer_mxc` is off by default in the standalone CLI. Unelevated: restricted token, ACL boundaries, no denied-read paths. Elevated needs admin-approved setup. Error 1385 = logon type denied; use `unelevated`. Log at `CODEX_HOME/.sandbox/sandbox.log`. — [Windows sandbox](https://learn.chatgpt.com/docs/windows/windows-sandbox.md), [Config reference](https://learn.chatgpt.com/docs/config-file/config-reference)
- Native is the default recommendation; WSL when Linux tooling is needed. Folders writable by `Everyone` trigger a warning. — [Windows sandbox](https://learn.chatgpt.com/docs/windows/windows-sandbox.md)
- Page does not cover Temp folder, Git Bash vs PowerShell, long paths, Gradle daemons.

### Inferences
- Keep `unelevated` (already works for you). To cure the Temp stall, clear or move Temp (`TMP`/`TEMP` env var for the Codex process) or set `sandbox_workspace_write.exclude_tmpdir_env_var`; the latter is only a guess about cause. Read `~/.codex/.sandbox/sandbox.log` during a stall. Trial only.
- `shell_environment_policy.set` could pin `GRADLE_USER_HOME`, `JAVA_HOME` for the sandboxed shell. Trial only.
- Test `mxc` on this machine (`codex exec -c windows.sandbox="mxc" ...`); no data found on it. Child processes die when the command exits, which hurts Gradle daemons (use `--no-daemon`).

### Gaps
- No primary source for Temp stalls, long paths, Git Bash.

## 8. Antigravity CLI (`agy`) on native Windows 11

### Takeaway
YES for headless on native Windows 11, as of agy 1.5.x, with conditions: close stdin, use a recent version, check exit codes. Terms Section 6 permits it.

### Cited Findings
- Terms, Section 6 permits "running the unmodified Antigravity harness through its supported interfaces", including "calling it as a tool or subagent from another harness" and "using the Antigravity CLI in headless mode". Prohibited: using OAuth tokens outside the runtime, "modifying or bypassing the Antigravity runtime", acting as a "raw model proxy for an external agent loop". Violations may suspend access. The tool truncates verbatim quotes to 125 characters, so the full sentence is not reproduced. — [Antigravity terms](https://antigravity.google/terms)
- Install (Windows): `irm https://antigravity.google/cli/install.ps1 | iex` (installs to `C:\Users\<user>\AppData\Local\agy\bin`); check `agy --version`; first run signs in with a Google account. Chocolatey package `antigravity-cli` also exists. The official install doc redirects to `/docs/install?tab=cli`, which I did not read, so the URL is from a search summary. — [search result for official docs](https://antigravity.google/docs/cli/install), [Chocolatey](https://community.chocolatey.org/packages/antigravity-cli)
- Headless: `agy -p "prompt"` (`--print`, `--prompt`). `--output-format text|json|stream-json`; json envelope has `conversation_id`, `status`, `response`, `error`, `duration_seconds`, `num_turns`, `usage`; `--json-schema <schema|file|type>` gives `structured_output`. Continue: `--continue`/`-c` or `--conversation <id>`. `agy models`, `--model <slug>` (unknown slug exits 1, no fallback), `--effort low|medium|high|xhigh|max`, `agy agents`, `--agent <name>`, `--print-timeout 15m` (default no limit), `--sandbox`. — [Headless docs](https://antigravity.google/docs/cli/headless.md)
- Permissions headless: since v1.5.7, with no `agentMode` set, `-p` uses `auto` if available else `default`. In auto, workspace edits, outside-workspace reads and safe/sandboxed commands run; outside-workspace writes and risky actions need approval, and un-obtainable approvals are soft-denied (run continues, exit 0, notice on stderr). Pre-approve in `~/.gemini/antigravity-cli/settings.json` under `permissions.allow`, e.g. `"command(git)"`. `--dangerously-skip-permissions` approves everything. `--mode` pins a mode. — [Headless docs](https://antigravity.google/docs/cli/headless.md)
- Auth headless uses cached credentials; run `agy` interactively once; unauthenticated run exits "authentication required". — [Headless docs](https://antigravity.google/docs/cli/headless.md)
- Windows hang history: issue 76 (agy 1.0.0 on Windows 11): `-p` with piped stdout gave empty output or hung. Maintainer: 1.0.15 fixed output going to `CONOUT$`; 1.1.1 made errors go to stderr with non-zero exit and stopped reading stdin when the prompt comes by flag; closed 2026-07-12. Reporters on 1.0.15-1.0.16 had hangs while stdin was an open pipe; closing stdin / `stdin=DEVNULL` fixed it. Post-closure reports not visible. — [Issue 76](https://github.com/google-antigravity/antigravity-cli/issues/76)
- Newer open issues (all opened 2026-12-01 per tracker, version 1.5.20): 2078 Windows sandbox creation fails "being used by another process"; 2072 `toolPermission: "proceed-in-sandbox"` does not stop a `BypassSandbox` command in print mode; 2076 headless mode runs untrusted workspace hooks and MCP servers. Search also showed an open report of exit code 0 about 2s after start on Windows 11 25H2 (title only; unconfirmed). — [issue tracker](https://github.com/google-antigravity/antigravity-cli/issues), [search listing](https://github.com/google-antigravity/antigravity-cli/issues/318)
- Forum staff replies on whether wrapping `agy -p` is allowed conflict (one says suspension for wrapping `agy -p`); these predate or contradict the terms text above. Terms page is primary. — [forum thread](https://discuss.ai.google.dev/t/consumer-plan-does-my-own-deterministic-ci-remain-permitted-if-its-test-input-is-prepared-by-another-ai/194998/2)
- Quota: forum and press show weekly + 5-hour quotas, Gemini 4 model names seen are Argon and Hydrogen (plans page lists Gemini 4 Hydrogen and Gemini 3.8 Flash as core models), no "Neon" or "Carbon" found; Pro quota reports are mixed (5-hour refresh vs multi-day lockouts). — [plans page](https://antigravity.google/docs/plans.md), [Argon quota thread](https://discuss.ai.google.dev/t/bug-gemini-4-argon-shows-0-weekly-quota-on-a-separate-paid-google-ai-pro-account-with-virtually-no-antigravity-usage/196609.md)

### Inferences
- Command for the controller (PowerShell, background): `agy -p "<prompt>" --output-format json --mode auto --print-timeout 20m < NUL > out.json 2> err.txt`, then read `.response` and check exit code and `status`. Redirecting stdin from `NUL` is the documented-by-users workaround and is harmless on 1.1.1+.
- Add `permissions.allow` entries for git and gradle so auto mode does not soft-deny and silently finish with nothing done.
- Use `--conversation <id>` for fix rounds (like Codex resume by id); do not rely on `--continue`, because print mode can continue the workspace's previous conversation (noted in issue 76).
- Untrusted-hooks issue 2076: run only in this trusted repo.

### Gaps
- Image/video input in headless mode: headless doc says nothing; unconfirmed. A text file reference in the prompt is the only safe route.
- Model slugs for "Neon" and "Carbon": not found; run `agy models` after install.
- Exact Pro quota numbers: not on any page I read.
- Whether 1.5.20 has any unresolved Windows headless hang: not confirmed; test locally.

## Recommended changes

| # | Change | Rating |
|---|---|---|
| 1 | Replace inline `[profiles.routine]` with `~/.codex/routine.config.toml` and `--profile routine`; keep `-m gpt-6.2-sol` as fallback | Solid basis for the file layout; trial for 0.172 support |
| 2 | Run parallel tasks with `-C <worktree> --json -o <file>`, store the id from `thread.started`, resume with `codex exec -C <wt> resume <id> "<findings>"` | Solid basis (flags documented); thread-id field name needs a check |
| 3 | Use `--output-schema` plus `-o` for a status JSON from each task | Solid basis |
| 4 | Add `--add-dir <gitdir>` and `<common-gitdir>` so Codex can commit in a worktree | Trial only; `.git` deny may still apply. Fallback: controller commits |
| 5 | In the task brief, list callers of any renamed class (the controller can compute with graphify) | Trial only (my inference from your stall) |
| 6 | Restrict MCP with `mcp_servers.<id>.enabled_tools`; set `tool_timeout_sec` | Solid basis for keys; saving unmeasured |
| 7 | Set `tool_output_token_limit`, `model_reasoning_summary="none"`, `model_verbosity="low"`, `web_search="disabled"` for exec | Trial only (values guessed) |
| 8 | Keep AGENTS.md under 32 KiB (`project_doc_max_bytes` default 32768) | Solid basis |
| 9 | Read plan usage from the newest rollout `token_count.rate_limits` in `~/.codex/sessions` | Trial only (unofficial schema) |
| 10 | `codex review --base <branch>` for the final review; for focused criteria use `codex exec` with a prompt, because PROMPT and `--base` are mutually exclusive | Solid basis |
| 11 | Temp stall: set TEMP/TMP to a small folder for the Codex process, read `~/.codex/.sandbox/sandbox.log` | Trial only |
| 12 | Try `windows.sandbox = "mxc"` on this machine | Trial only |
| 13 | Install agy (`irm https://antigravity.google/cli/install.ps1 | iex`), sign in once interactively, run `agy models`, then use `agy -p ... --output-format json < NUL` | Solid basis for terms and command; trial for stability on 1.5.20 |
| 14 | Pass images or video to agy | No (no documented headless route) |
| 15 | Use `agy-headless-bridge` or other third-party PTY wrapper | No (not needed on 1.1.1+; unreviewed third-party code) |
| 16 | `--dangerously-skip-permissions` for agy | No; use `permissions.allow` rules |
