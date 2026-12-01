# Output trimming and usage tools for Claude Code and Codex CLI on Windows 11

Research date: 2026-11-30. About 21 tool calls. Pages that returned errors are listed under Gaps. Page summaries come from a fetch tool that summarises pages, so exact figures should be rechecked on the page before the owner relies on them.

## RTK (rtk-ai/rtk): what it is, Windows, hooks, Gradle, telemetry

### Takeaway
RTK is a Rust CLI proxy with a Claude Code PreToolUse hook and a Codex hook. It installs natively on Windows through winget. Two independent benchmarks (JetBrains, Quesma) found no net cost saving. The Gradle filter had an open bug where `./gradlew` was not matched at all (so output passed through unfiltered). Verdict: trial only, and measure it yourself.

### Cited Findings
- Repo: rtk-ai/rtk. Page shows about 88.4k stars, 5.7k forks, 955 open issues. Described as a single Rust binary that cuts LLM tokens on dev commands. Maker's page, so the numbers come from the maker's own listing. — [GitHub](https://github.com/rtk-ai/rtk)
- Licence is mixed: the `rtk` CLI is Apache-2.0. `rtk-engine` and the `rtk-proxy` daemon are BUSL-1.1 (source-available). The `rtk-oss` edition is Apache-2.0 only. Production use is free; commercial resale needs a separate agreement. The org also sells a paid "RTK Pro". — [GitHub](https://github.com/rtk-ai/rtk)
- Maintainers named on the page: Patrick Szymkowiak (founder), Florian Bruniaux, Adrien Eppling, Nicolas Le Cam, Takayuki Maeda. — [GitHub](https://github.com/rtk-ai/rtk)
- Latest release shown: v1.3.0, "30 Nov" (page shows no year; the fetch summary read it as 2026). Pre-releases dev-1.3.1-rc.704, 707, 708 also dated 30 Nov. So the project moves fast (versions 0.43 in July, 0.45 in September per the benchmarks below, 1.3.0 now). — [Releases](https://github.com/rtk-ai/rtk/releases)
- v1.3.0 Windows fixes: install script no longer crashes under Git Bash; hook matching of the binary name is case-insensitive on Windows; gain output suppressed on consoles without VT support; MSYS signal exit read as 128+signal. Also fixes "passthrough output loss" and keeps the tail of `make` output. — [Releases](https://github.com/rtk-ai/rtk/releases)
- Windows install: `winget install rtk-ai.rtk`. Then run `rtk gain` to confirm it is the right package (a different crate named "rtk" exists). The README also offers a curl script for "Linux, macOS, WSL or Git Bash". — [INSTALL.md](https://github.com/rtk-ai/rtk/blob/develop/INSTALL.md), [GitHub](https://github.com/rtk-ai/rtk)
- Claude Code setup: `rtk init -g` registers an `rtk hook claude` PreToolUse hook in `~/.claude/settings.json`, backs up to `settings.json.bak`, writes `~/.claude/RTK.md`, and adds `@RTK.md` to `~/.claude/CLAUDE.md`. Uninstall: `rtk init -g --uninstall`, restart Claude Code, `winget uninstall rtk-ai.rtk`. — [INSTALL.md](https://github.com/rtk-ai/rtk/blob/develop/INSTALL.md)
- Codex setup: README lists a hook via `rtk init -g --codex`. INSTALL.md does not cover Codex, and I found no detail on how the Codex hook behaves on Windows. — [GitHub](https://github.com/rtk-ai/rtk), [INSTALL.md](https://github.com/rtk-ai/rtk/blob/develop/INSTALL.md)
- Native Windows hook history: before v0.37.2 `rtk init -g` registered no hook on native Windows and fell back to putting instructions in CLAUDE.md; later versions register the native `rtk hook claude` command with no bash or jq. A user on v0.42.0 reported it works. Issue #2115 says the README's Windows section is stale. Search-result summary only; I did not open these issues. — [search result pointers: discussion 671](https://github.com/rtk-ai/rtk/discussions/671), [issue 2115](https://goodfirstissue.org/rtk-ai/rtk/issues/2115)
- PowerShell gap: issue #1319 reports that Claude Code on Windows can route shell calls through its PowerShell tool and RTK misses several integration points in that mode. Search-result summary only; not opened. This matters here because the project uses both Git Bash and PowerShell. — [issue 1319 pointer](https://www.goodfirstissue.org/rtk-ai/rtk/issues/1319)
- Gradle filter: README lists Gradle and Maven under JVM coverage with no behaviour detail. — [GitHub](https://github.com/rtk-ai/rtk)
- Issue #1177: the `gradle.toml` matcher did not match real `rtk ./gradlew` or `rtk gradle` calls, so they passed through unfiltered. Closed 13 Sep 2026 as a duplicate of #2708 (not opened). A fix attempt, PR #966, was closed unmerged. Workaround: a project filter override with `match_command = "^(?:\\./)?gradlew?\\b"`; `RTK_TOML_DEBUG=1` shows whether a filter matched. I do not know whether #2708 is fixed in 1.3.0. — [issue 1177](https://github.com/rtk-ai/rtk/issues/1177)
- Gradle filter design (from PR titles and summaries in search results, not opened): a TEST filter that keeps failed tests, plus stack trace truncation (Faire fork PR #4); PR #782 notes a skipped-tests-counted-as-passing bug. So stack traces are truncated by design. Whether compile errors are kept in full is not confirmed by any source I opened. — [Faire/rtk PR 4](https://github.com/Faire/rtk/pull/4), [rtk PR 782](https://github.qingwei-s.workers.dev/rtk-ai/rtk/pull/782/)
- Telemetry: off by default; nothing is sent until `rtk telemetry enable`. The README says RTK collects no command or file contents. Maker's statement. — [GitHub](https://github.com/rtk-ai/rtk)
- Maker's savings claim: 60 to 90% fewer tokens on common dev commands; `rtk gain` estimates tokens as bytes divided by 4. The README itself says that cutting command output does not cut the bill by the same amount. — [GitHub](https://github.com/rtk-ai/rtk)
- Independent test 1, JetBrains (July 2026), via Tech Times summary (original post returned HTTP 403 to me): RTK with Claude Code 2.1.201 and claude-sonnet-5, 425 billed trials, SkillsBench. At low effort median cost per task +7.6% (p=0.004), turns +13.8%, cache reads +14.3%; at high effort cost +0.1% (not significant). Quality tied (5 better / 4 worse). The hook rewrote only 33 to 50% of Bash calls. A replay of 83 transcripts put the theoretical maximum saving near 3% of input tokens. Causes named: one broken rewrite (compound `find` predicates became usage errors and retries), re-reads after compression, and Read/Grep tools bypassing the hook. Benchmark ran RTK 0.43.0 per the search summary. — [Tech Times](https://www.techtimes.com/articles/321223/20260721/rtk-raises-claude-code-costs-low-effort-jetbrains-benchmark-debunks-6090-claim.htm), original: [JetBrains blog](https://blog.jetbrains.com/ai/2026/07/rtk-claude-code-token-savings/)
- Independent test 2, Quesma: RTK 0.45.0, Claude Code 2.1.220 with Fable 5.0 and OpenCode with DeepSeek V4 Pro, Terminal-Bench 2.1, 5 runs per task per arm, 1,740 attempts. Fable total cost about -5%, DeepSeek about +5%; pass rate 1 and 2 points lower with RTK. Fable's saving came almost entirely from one task; the rest was under 1%. Terminal output was about 11% of Fable input. `rtk gain` reported 349.2M tokens saved on DeepSeek runs but counts removed bytes, not billed tokens. An RTK 0.45.0 bug caused one attempt to loop through 339 consecutive errors at about 9 times baseline cost; fixed in 0.46.0. — [Quesma](https://quesma.com/blog/does-rtk-make-ai-coding-cheaper/)
- Both benchmarks say RTK only rewrites Bash commands; the built-in Read and Grep tools bypass it. — [Quesma](https://quesma.com/blog/does-rtk-make-ai-coding-cheaper/), [Tech Times](https://www.techtimes.com/articles/321223/20260721/rtk-raises-claude-code-costs-low-effort-jetbrains-benchmark-debunks-6090-claim.htm)

### Inferences
- The Nublar measurement (Bash 4.3M characters, Read 8.7M) says Read is the larger share, and RTK cannot touch Read. Its best case is the Gradle, test and git output, which is mostly the 4.3M. That is the same shape the benchmarks found to give little net saving.
- Both benchmarks used Claude and other models, not Codex; no evidence exists on RTK with Codex CLI.
- Risk of hidden output is real for stack traces (truncated by design) and for a broken rewrite causing retry loops. A trial should keep raw output recoverable (the README and mintlify docs mention tee recovery; I did not confirm it for Gradle).
- The release cadence (about 1.3.0 in under five months from 0.43) means any version tested in a benchmark is old; fixes may have landed, but no benchmark covers 1.x.
- Verdict: trial only. If tried, run on one branch, compare `rtk gain` against real session-log characters (the project already measures these), and keep a way to bypass it.

### Gaps
- I did not find an independent check of the Gradle filter keeping compile errors and failed-test names on a Gradle 9 / Java 25 build. Issue #2708 was not opened, so whether the matcher bug is fixed is unknown.
- Codex hook behaviour on Windows is undocumented in the pages I could open.
- JetBrains' original post gave HTTP 403; its numbers here come second-hand from Tech Times. Quesma's date ("September 2026") comes from a search summary only.
- The Mintlify hooks doc page returned HTTP 410. Hook matcher details (Bash only or also PowerShell) rest on the issue #1319 pointer.

## Alternatives for trimming build and test output

### Takeaway
The simplest low-risk choices are Gradle's own settings (`--console=plain`, `-q`, a `testLogging` block, `--warning-mode`) and a small wrapper script. They cut noise at the source and need no hook. I found no benchmark of any of them for agents; the evidence is the Gradle documentation only.

### Cited Findings
- Gradle log levels from least to most verbose: quiet, warn, lifecycle (default), info, debug. `-q` logs errors only. `-s` prints stack traces for user exceptions such as compile errors. — [Gradle CLI docs](https://docs.gradle.org/current/userguide/command_line_interface.html)
- `--console=plain` turns off colour and rich output; it is the default when Gradle is not attached to a terminal. `--warning-mode` defaults to `summary`; `none` suppresses all warnings including the summary. — [Gradle CLI docs](https://docs.gradle.org/current/userguide/command_line_interface.html)
- `testLogging` `events` controls which test events are logged (for example failed, passed, skipped). `exceptionFormat` defaults to FULL at info/debug and SHORT at lifecycle. `showStandardStreams` equals logging STANDARD_OUT and STANDARD_ERROR. — [Gradle TestLoggingContainer docs](https://docs.gradle.org/current/dsl/org.gradle.api.tasks.testing.logging.TestLoggingContainer.html), [search summary of these docs](https://docs.gradle.org/9.9.0/dsl/org.gradle.api.tasks.testing.logging.TestLoggingContainer.html)
- Gradle's docs do not say whether `-q` hides test failures or compiler errors; the page only says it logs errors. — [Gradle CLI docs](https://docs.gradle.org/current/userguide/command_line_interface.html)
- Third-party option: gradle-test-logger-plugin (radarsh). Its README warns of duplicate output if Gradle's native testLogging stays on. Only seen in search results; licence and Gradle 9 support not checked. — [GitHub](https://www.github.com/radarsh/gradle-test-logger-plugin)
- Other hook-based tools: the RTK search turned up forks (Faire/rtk adds more Gradle filters: health, proto, deps, multi-task batch). Not evaluated. — [Faire/rtk PR 6](https://github.com/Faire/rtk/pull/6)

### Inferences
- Lowest risk for this project: set `testLogging { events "failed"; exceptionFormat "short"; showStandardStreams false }` in the build, run Gradle with `--console=plain --warning-mode=summary`, and use a wrapper that writes full output to a file and prints only the last N lines plus lines matching `error:`, `FAILED`, `BUILD`. The full log stays on disk for re-reading. This is my suggestion, not a tested recipe.
- Use `-q` with care: it is not documented to keep test failure names, so check on a deliberate failure first.

### Gaps
- No measured before/after for Gradle-side trimming in agent sessions was found.
- Whether Gradle 9 changes any of these defaults was not checked (docs fetched are the "current" pages).

## Usage readers: ccusage, tokenusage (tu), others

### Takeaway
Both read the local Claude Code and Codex logs. ccusage is the larger and MIT-licensed; tokenusage is MIT and claims speed gains from its own benchmarks. Neither page states Windows support, and I did not find that either reports per subagent. Verdict for both: solid enough to try for read-only use, since they only read logs, but check each on Windows first.

### Cited Findings
- ccusage: about 19.7k stars, MIT, author @ryoppippi (ccusage organisation). Run with `npx ccusage@latest` (also bunx, pnpm dlx). Supports Claude Code and Codex (`ccusage codex daily`) and many other agents. Reports daily, weekly, monthly, session, a 5-hour blocks report, and `--breakdown` for per-model cost. Latest release version and date not visible on the page. — [GitHub](https://github.com/ryoppippi/ccusage), [guide](https://ccusage.com/guide/)
- ccusage data handling: logs are analysed locally and never sent. Official releases send at most one usage ping per UTC day (version, OS, CPU architecture, first command name, random installation ID). Opt out with `ccusage telemetry disable` or `DO_NOT_TRACK=1`; `--offline` uses cached pricing; otherwise pricing is fetched from LiteLLM (stated for non-Nix Cargo builds). — [GitHub](https://github.com/ryoppippi/ccusage), [guide](https://ccusage.com/guide/)
- ccusage Windows: neither page mentions Windows. Subagent reporting not mentioned either. The issues list shows an open Codex issue (#2609) and a closed Windows issue about Antigravity (#2603), both late Nov 2026, so the project is active. — [issues](https://github.com/ryoppippi/ccusage/issues?q=windows)
- tokenusage (`tu`): repo hanbu97/tokenusage (the owner page returned 404 on my first try with the bare repo URL, so star count and release date were not obtained); MIT per the docs.rs README. Install: `npm install -g tokenusage`, `cargo install tokenusage --bin tu`, `pip install tokenusage`, `cargo binstall tokenusage --no-confirm`. Reads `~/.claude/projects` and `~/.codex/sessions` (overridable with `--claude-projects-dir` and `--codex-sessions-dir`). Has `tu top` (live per-session), `tu session`, `tu live`. Version 1.5.1 is on docs.rs. Pricing from OpenRouter, cached 6 hours, `--offline` available; no telemetry mentioned. Benchmarks against ccusage are the maker's, run on macOS. Windows support not stated. — [docs.rs README](https://docs.rs/crate/tokenusage/1.5.1/source/README.md), [docs.rs](https://docs.rs/crate/tokenusage/1.5.1)
- tokenusage documents no quota or remaining-allowance feature. — [docs.rs README](https://docs.rs/crate/tokenusage/1.5.1/source/README.md)
- Other readers seen in search results (not opened, no claims beyond the listing): Tokscale (asf0/tokscale), codex_usage on crates.io. — [Tokscale](https://github.com/asf0/tokscale), [codex_usage](https://docs.rs/crate/codex_usage/0.1.1)

### Inferences
- Claude Code writes subagent transcripts to the same project folders, so these readers may count them in totals; per-subagent breakdown is not a documented feature of either. This needs a test on a real session.
- `npx ccusage@latest` needs Node on the machine; it fetches the latest version on every run, so pin a version if that matters.

### Gaps
- Release dates, star count for tokenusage, and Windows behaviour of both tools.
- Per-subagent reporting for both.

## Reading remaining plan allowance non-interactively

### Takeaway
Yes, but only through unofficial routes. Community scripts read undocumented endpoints or the Codex app-server. None is an official, supported API. Verdict: trial only, expect breakage.

### Cited Findings
- Claude: a script reads the OAuth token from `~/.claude/.credentials.json` and calls `GET https://api.anthropic.com/api/oauth/usage` with header `anthropic-beta: oauth-2025-04-20`. It returns `five_hour`, `seven_day`, `seven_day_sonnet` with `utilization` and `resets_at`. The author calls it an undocumented beta endpoint whose header may change. — [DEV Community](https://dev.to/ianlpaterson/how-i-track-claude-codex-and-gemini-quotas-from-one-script-36n5)
- Codex: the same script spawns `codex app-server`, sends JSON-RPC `initialize`, then calls `account/rateLimits/read`, which returns `primary` (5-hour) and `secondary` (weekly) `usedPercent` and `resetsAt`. No credential file or HTTP call by the script. Codex also emits `account/rateLimits/updated`. Article does not cover Windows. — [DEV Community](https://dev.to/ianlpaterson/how-i-track-claude-codex-and-gemini-quotas-from-one-script-36n5)
- Packaged versions seen in search results (not opened): `usage-cli` (PyPI, status JSON for Claude Code and Codex), `codex-cli-usage` (fetches limits from OpenAI's ChatGPT backend; my fetch of its PyPI page failed), CodexBar (menu bar app), and several Claude Code statusline scripts. The search summary says these read undocumented endpoints and local credential files. — [usage-cli](https://pypi.org/project/usage-cli/), [codex-cli-usage](https://pypi.org/project/codex-cli-usage/), [CodexBar](https://github.com/sibbl/CodexBar)

### Inferences
- The Codex app-server route needs no stored token handling by a third party, so it is the lowest-risk of these. The Claude route sends the user's OAuth token to Anthropic's own host but depends on an undocumented endpoint.
- Giving a third-party package access to `~/.claude/.credentials.json` or `~/.codex/auth.json` is a credential-exposure risk; prefer a script the owner reads.

### Gaps
- No official allowance API found. I did not check Anthropic or OpenAI documentation for one.
- Licence, stars, last release and Windows status of usage-cli, codex-cli-usage and CodexBar not verified.

## Reducing file-read tokens (code maps, outline readers, semantic search MCP servers)

### Takeaway
Credible-looking tools exist, but the only benchmarks I found are the makers' own, and I found no independent measurement for outline readers, code maps or semantic-search MCP servers. Verdict: no basis yet; treat as trial only. The project already has graphify.

### Cited Findings
- code-review-graph: maker claims 38x to 528x token reduction across 6 repos; a third-party write-up says 528x is the best case and about 82x is typical per question; the project FAQ says its token_efficiency benchmark gives ratios below 1.0 on small commits (the graph can use more tokens). — [search results: botmonster](https://botmonster.com/ai/code-review-graph-mcp-token-reduction-82x/), [FAQ](https://raw.githubusercontent.com/tirth8205/code-review-graph/main/docs/FAQ.md)
- jCodeMunch: maker's write-up claims 95% average token reduction against naive file reading, 15 tasks on 3 repos. — [DEV Community](https://dev.to/jgravelle/bringing-the-receipts-95-ai-llm-token-savings-1eni)
- Serena: no token benchmark found. — search result list only
- AGENTS.md studies (related, about instructions files, not readers): Lulla et al. found lower median runtime (about 28.6%) and 16.6% fewer output tokens with an AGENTS.md; Gloaguen et al. (per secondary summaries) found context files often lowered success and raised cost. Not peer-reviewed; I did not open the second paper. — [arXiv 2601.20404](https://arxiv.org/abs/2601.20404v1), [DEV Community summary](https://dev.to/dortort/dont-ditch-agentsmd-fix-whats-in-it-24ph)

### Inferences
- "Naive file reading" baselines overstate savings, because agents already use grep and line-ranged reads.
- Small, single-lookup tasks gain least (the code-review-graph FAQ admits ratios under 1.0 on small commits).

### Gaps
- No independent before/after study of outline-first readers or semantic-search MCP servers; the one I opened per tool was the maker's or a search summary. Install commands, licences, stars and Windows status were not verified for any of these tools.
- The user's own measurement (Read 8.7M characters) suggests this is the bigger lever than Bash, but no tool here is proven.
