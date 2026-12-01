# Java code-intelligence tools and compile-time static checks for Project Nublar (Java 25, Gradle 9.8.2, Windows 11), as of 2026-11-30

Local facts checked on this machine today: wrapper is Gradle 9.8.2; root `build.gradle` uses `net.fabricmc.fabric-loom` 1.19.3 and `net.neoforged.moddev` 2.0.148; `gradle.properties` sets only `org.gradle.jvmargs=-Xmx3G` (no `org.gradle.parallel` line); `java -version` on PATH is 26.0.1; Gradle's JDK cache holds Temurin 21 and 25.0.4.1; Python 3.12.10 is on PATH. Method: GitHub API through `gh` (releases, file contents, issues), plus WebFetch. A search snippet is never used as a source. "Unconfirmed" marks anything I could not open.

## 1. Claude Code `jdtls-lsp` plugin and Eclipse JDT.LS: requirements, launch, timeout, Windows, Gradle, Java 25

### Takeaway
Install only as a time-boxed trial, not as a basis. The plugin is a thin config: it runs the bare command `jdtls` with a 120 s startup timeout. It needs a JDT.LS that runs on Java 25. That is satisfiable today (jdtls 1.63.0 needs Java 25 and `jdtls.bat` plus Python 3.9+ exist). But four things are open: Windows launch of `.bat` through Claude Code (untested by anyone I found), an open Windows file-URI bug (#17643), no `-data` workspace argument (#110431), and open Gradle 9 import bugs in JDT.LS (#3924, #3807). The earlier review's two "untested" items are still untested in public sources.

### Cited Findings

Plugin contents and launch
- The plugin's whole manifest is: `"command": "jdtls"`, `extensionToLanguage {".java": "java"}`, `"startupTimeout": 120000` (120 s), plugin version 1.0.0, author Anthropic. There are no `args`, no `-data`, no `initializationOptions`, and no env settings. — [plugin.json](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/jdtls-lsp/.claude-plugin/plugin.json) (read via the GitHub contents API)
- The plugin folder contains only `.claude-plugin/plugin.json`, `LICENSE`, `README.md`. — [plugin folder](https://github.com/anthropics/claude-plugins-official/tree/main/plugins/jdtls-lsp)
- The plugin README says "Java 17 or later (a JDK, not just a JRE)", gives install steps for macOS (Homebrew), Arch (AUR) and a manual path ("create a wrapper script named `jdtls` in your PATH"), and has nothing on Windows. — [README](https://github.com/anthropics/claude-plugins-official/tree/main/plugins/jdtls-lsp)
- The README's "Java 17 or later" is out of date for current JDT.LS. The JDT.LS README says: "The language server requires a runtime environment of **Java 25** (at a minimum) to run" (set `JAVA_HOME` or put it on PATH); "Supports compiling projects from Java 1.8 through 25"; the Python wrapper "requires Python 3.9". — [eclipse.jdt.ls README](https://github.com/eclipse-jdtls/eclipse.jdt.ls/blob/main/README.md)
- Claude Code spawns the server "by command name from your PATH"; failures show in the `/plugin` Errors tab as `Executable not found in $PATH: "<binary>"`, and `claude --debug` logs `LSP server <name> failed to start: <reason>`. The server starts "the first time Claude edits a file with one of the plugin's extensions" (lazy start). — [Code intelligence plugins](https://code.claude.com/docs/en/plugins/code-intelligence.md), [Troubleshoot plugins](https://code.claude.com/docs/en/plugins/troubleshooting.md)

What the model gets
- After each Claude edit or write on a handled file, Claude receives the server's errors and warnings (shown as "Found N new diagnostic issues in M files"; Ctrl+O expands). Claude also gets a read-only `LSP` tool: go to definition, find references, type info at a position, list symbols in a file, workspace symbol search. — [Code intelligence plugins](https://code.claude.com/docs/en/plugins/code-intelligence.md), [Tools reference, LSP tool behavior](https://code.claude.com/docs/en/tools-reference.md)
- Official documentation says of memory: servers "index the whole project"; its remedy is to disable the plugin. — [Troubleshoot plugins](https://code.claude.com/docs/en/plugins/troubleshooting.md)
- Claude Code docs list no LSP tool timeout other than the plugin `startupTimeout`; I did not find a documented per-request timeout (unconfirmed). An open issue says plugin LSP servers have "no idle timeout, memory limit, or documented shutdown; idle servers accumulate across sessions". — [claude-code #104477](https://github.com/anthropics/claude-code/issues/104477)

Current JDT.LS
- Latest tag and milestone: 1.63.0, build `jdt-language-server-1.63.0-202610191322.tar.gz` (the milestone folder date is 2026-10-19; the tag commit is dated 2026-10-16). Licence: Eclipse Public License 2.0 (my knowledge; I did not open the licence file, unconfirmed). Publisher: Eclipse Foundation (eclipse-jdtls). GitHub "Releases" has only a 2016 pre-release, so use the download area. — [milestones 1.63.0](https://download.eclipse.org/jdtls/milestones/1.63.0/), [tags](https://github.com/eclipse-jdtls/eclipse.jdt.ls/tags)
- The repo ships `org.eclipse.jdt.ls.product/scripts/jdtls`, `jdtls.py` and `jdtls.bat`. The whole `.bat` is `@echo off`, `python "%~dp0/jdtls" %*`, `pause`. So Windows launch needs `python` on PATH, and the `pause` line runs at exit. Whether the 1.63.0 tarball puts `jdtls.bat` in `bin/` is unconfirmed (one user reported `bin/jdtls.bat` in the 1.58.0 tarball; another on 2026-07-16 said the release has "NO Windows-native launcher"). — [jdtls.bat in repo](https://github.com/eclipse-jdtls/eclipse.jdt.ls/blob/main/org.eclipse.jdt.ls.product/scripts/jdtls.bat), [claude-code #17643 comment 2026-04-21](https://github.com/anthropics/claude-code/issues/17643), [claude-code #78188](https://github.com/anthropics/claude-code/issues/78188)

Windows problems in Claude Code
- #17643 (open, filed 2026-01-12): Claude Code sends the workspace root as `file://C:\Users\...` (backslashes, not `file:///C:/...`), so JDT.LS throws `IllegalArgumentException: Illegal character in authority` at initialisation. Reported on 2.1.5, "still reproducing" through v2.1.97 (comment 2026-04-09). Workarounds are a Python/Java/Node proxy that rewrites the URI. The latest comment is 2026-07-14; no maintainer fix is stated. Whether it is fixed in 2.1.322 is unconfirmed. — [claude-code #17643](https://github.com/anthropics/claude-code/issues/17643)
- #78188 (closed as inactive, 2026-09-04, never fixed on the merits): on Windows 11 the plugin failed with `Command 'jdtls' not found or is in an unsafe location (current directory)` even with a working `.bat` or `.cmd` wrapper on PATH. — [claude-code #78188](https://github.com/anthropics/claude-code/issues/78188)
- #73961 (closed, fixed in 2.1.213, 2026-07-17): that "unsafe location" refusal affected all bare commands on Windows. The reporter's controlled test on 2.1.231 shows bare `pwsh`, bare npm shim `pyright-langserver`, an absolute `.exe`, and a `${CLAUDE_PLUGIN_ROOT}/serve.cmd` wrapper all spawn. A `.cmd` wrapper therefore spawns. No source tests bare `jdtls.bat`. — [claude-code #73961](https://github.com/anthropics/claude-code/issues/73961)
- Earlier closed reports: `.cmd` wrappers not resolved by `uv_spawn` ([#54650](https://github.com/anthropics/claude-code/issues/54650), [#48203](https://github.com/anthropics/claude-code/issues/48203)). Both closed; fix versions not checked.
- A plugin `command` containing a space fails `claude plugin validate` ("lspServers: Invalid input") per the reporter of #73961, so use a space-free path. — [claude-code #73961](https://github.com/anthropics/claude-code/issues/73961)

Workspace, staleness and index problems (all open unless stated)
- #110431 (open, 2026-11-16, reported on Claude Code 2.1.322, Linux, JDT.LS 1.64 snapshot): the plugin passes no `-data`; the stock launcher keys the Eclipse workspace on the basename of the cwd. A server started from a git worktree uses the main checkout's cache and fails import ("a project with the same name already exists"), and `workspaceSymbol` and `findReferences` then return nothing while `documentSymbol` still works. The error appears only in `.metadata/.log`. — [claude-code #110431](https://github.com/anthropics/claude-code/issues/110431), root cause also in [#67182](https://github.com/anthropics/claude-code/issues/67182) (closed as inactive), [#110430](https://github.com/anthropics/claude-code/issues/110430) (LSP does not follow the cwd into a git worktree)
- #76870 (open): the LSP tool returns silently incomplete results. (a) Cold-index race: the first `findReferences` of a session returned 1 reference where a later identical call returned 241 across 61 files (measured with pyright/vtsls, not jdtls). (b) Files changed by Bash, `git checkout`, formatters or generators are not forwarded and stay stale for the whole session. Edits through Write/Edit are forwarded. — [claude-code #76870](https://github.com/anthropics/claude-code/issues/76870)
- #85225 (open): files created mid-session never send `workspace/didChangeWatchedFiles`. — [claude-code #85225](https://github.com/anthropics/claude-code/issues/85225)
- #100441 (open): Claude Code kills the server right after `exit`, so servers that save state on exit (jdtls named) lose it. — [claude-code #100441](https://github.com/anthropics/claude-code/issues/100441)
- #100569 (open): empty `publishDiagnostics` is dropped, so cleared diagnostics can still reach the model. — [claude-code #100569](https://github.com/anthropics/claude-code/issues/100569)
- #96262 / #101476 (open): `goToDefinition` and `findReferences` drop results in git-ignored paths (`respectGitignore: false` has no effect). Relevant here only if Minecraft source jars or generated folders sit under git-ignored dirs such as `build/` or `.gradle/` (my inference). — [claude-code #101476](https://github.com/anthropics/claude-code/issues/101476)

JDT.LS and Gradle 9 / Java 25
- Gradle 9 import bugs, both open: #3924 (filed 2026-10-11; JDT.LS 1.61.0, Gradle 9.7.1; the bundled `gradle/apt/init.gradle` annotation-processor model build aborts with `IllegalResolutionException ... without an exclusive lock`; the Java model is missing; "Workspace initialized in 200616ms"; workaround `java.import.gradle.annotationProcessing.enabled=false`, which must be sent in `initializationOptions.settings`) and #3807 (Gradle 9 plus `org.gradle.parallel=true`; generated source folders lost). This project does not set `org.gradle.parallel` in `gradle.properties`, so #3807 may not apply; #3924 may apply (Gradle 9.8.2 is newer than the 9.7.1 reported). The plugin has no way to pass `initializationOptions` (its manifest has no such field; I did not find one in the components docs: unconfirmed). — [eclipse.jdt.ls #3924](https://github.com/eclipse-jdtls/eclipse.jdt.ls/issues/3924), [#3807](https://github.com/eclipse-jdtls/eclipse.jdt.ls/issues/3807)
- JDT.LS bundles Gradle Tooling API 8.9 (Buildship 3.1.12 in 1.61.0). A Gradle 9.8.0 wrapper import completed except for Java 27 enum parsing, which was fixed in 1.62.0. This shows a Tooling API 8.9 client can talk to Gradle 9.8; Java 25 is below the problem level. — [eclipse.jdt.ls #3926](https://github.com/eclipse-jdtls/eclipse.jdt.ls/issues/3926)
- Java 25 source support: README states it. A bundled-JDK-25 regression (1.57.0, false "Flexible Constructor Bodies" errors on Lombok code, fixed by PR #3934) is Lombok-specific. — [eclipse.jdt.ls #3930](https://github.com/eclipse-jdtls/eclipse.jdt.ls/issues/3930)
- No source found on JDT.LS against Fabric Loom or NeoForge ModDevGradle projects, or against the decompiled or remapped Minecraft sources. Gap.

### Inferences
- Compile-grade diagnostics from jdtls come from the Eclipse compiler (ECJ), not javac. With Mixin, Loom/MDG-generated sources and Java 25, ECJ may disagree with javac. No source tests this; it is a risk to check in a trial. (Inference, flagged.)
- Exact Windows steps if you trial it. Do this on a scratch branch, one session:
  1. JDK: the machine already has JDK 26.0.1 on PATH (JDT.LS minimum 25 satisfied); set `JAVA_HOME` to a Temurin 25 such as the copy under `C:\Users\kgumm\.gradle\jdks\eclipse_adoptium-25-amd64-windows.2` if you prefer 25.
  2. Download `https://download.eclipse.org/jdtls/milestones/1.63.0/jdt-language-server-1.63.0-202610191322.tar.gz`, extract to a space-free folder, e.g. `C:\Tools\jdtls`.
  3. Confirm `C:\Tools\jdtls\bin\jdtls.bat` exists. If not, copy `jdtls.bat` from the repo `scripts` folder. Edit it to delete the `pause` line (the `pause` is my suggestion; whether it harms stdio use is unconfirmed).
  4. Create a wrapper that fixes the data dir, because the plugin passes none: `C:\Tools\jdtls\jdtls-nublar.cmd` containing `@echo off` and `python "C:\Tools\jdtls\bin\jdtls" -data "C:\Tools\jdtls-data\nublar" %*`. (The `-data` flag is the standard jdtls.py option; `-data` use through this wrapper is my recommendation per #110431, untested.) Add `C:\Tools\jdtls` to user PATH.
  5. `/plugin install jdtls-lsp@claude-plugins-official`. Its command is the fixed name `jdtls`, so name the wrapper `jdtls.cmd` (or edit `.lsp.json` in a copy of the plugin loaded with `--plugin-dir`; the docs say custom plugins can ship `.lsp.json`). Marketplace updates may overwrite edits to the official plugin (reported in #17643 comment 2026-04-21).
  6. Test: `claude --debug`, have Claude edit a `.java` file, read the "Found N new diagnostic issues" line, then call `findReferences` twice (the first call may be incomplete per #76870). Watch the `.metadata/.log` under the data dir, and Task Manager memory.
  7. Success gate: the file-URI error (#17643) does not appear, first Gradle import finishes inside 120 s on this multi-module build (measure it; no public number exists), `findReferences` returns more than the declaration.
- Verdict: **trial only**. Reason: three independent open Claude Code defects (URI, no `-data`, stale or cold index) plus two open Gradle 9 import defects in JDT.LS, with no public success report for a Windows plus Gradle plus Minecraft-mod setup.

### Gaps
- No public report of `jdtls-lsp` working on Windows with `jdtls.bat` (positive or negative after 2.1.213). Not tested here.
- Whether #17643 is fixed in Claude Code 2.1.322: no maintainer statement found.
- First-import duration for a Loom plus ModDevGradle multi-module project: no data.
- Whether Claude Code's `LSP` tool results are sized small enough to help (no documentation of result truncation).

## 2. Independent evidence that language servers reduce tokens or errors; reported downsides

### Takeaway
No independent measurement supports a general token saving. The one controlled preprint found LSP usually costs more tokens on localisation and does not save tokens on reference completeness except for the weakest model. The vendor and testimonial claims are not controlled. Keep expectations to "fewer type errors per edit", not "fewer tokens".

### Cited Findings
- Preprint "Does a Language Server Save Tokens for Coding Agents? A Measurement Methodology and Preliminary Study" (single author P. Xu; Claude Opus 4.8, Sonnet 4.6, Haiku 4.5; Python and TypeScript repos; five-arm ablation): localisation: LSP costs +6% to +118% more tokens, and agents use semantic retrieval in only 0 to 6% of localisation cases when grep is free; reference completeness: more precision but no token saving except for Haiku 4.5, and no higher recall ceiling; multi-file renames: grep is perfect, a location-only LSP fails about three quarters by missing a call site; conclusion "The answer is conditional and usually negative." Self-described preliminary study. Code and data: github.com/Poytr1/lsp-vs-grep-token-study. Not Java. — [arXiv 2608.13568](https://arxiv.org/abs/2608.13568). Date inconsistency: the page says submitted 29 June 2026 but the id prefix 2608 implies August 2026; I did not resolve it (unconfirmed). I did not open the full text, so sample sizes are unknown.
- Vendor claim (agent-lsp, Blackwell Systems): 5x to 34x fewer input tokens than grep/read over 13 tasks in four repos, counted with a rough 4 bytes per token, input only. Treat as marketing; not read in full by me, only the search summary. — [dev.to post](https://dev.to/daynablackwell/we-measured-it-lsp-saves-ai-agents-5-34x-tokens-vs-grep-427)
- One developer anecdote: 16 to 22% fewer tokens, 30 to 40% faster on their own codebase (details not opened). — [dev.to](https://dev.to/empiree/lsp-for-ai-coding-agents-the-protocol-your-agent-isnt-using-yet-1l33) (snippet-level; unconfirmed)
- Serena's own methodology page says benchmarks do not reflect real usage and that value depends on codebase, agent and harness; its evaluation is agent self-report plus call counts and payload sizes, with Opus 4.6 testing Python and Codex GPT-5.4 testing Java. — [Serena evaluation intro](https://github.com/oraios/serena/blob/main/docs/04-evaluation/000_evaluation-intro.md)
- A Serena with/without comparison (one run, Claude Code): 1,419,778 tokens versus 819,618 (+73%). The author later corrected the cause: the two builds used different tech stacks (Next.js and React versus Node.js and TypeScript), so the run does not isolate Serena. — [Zenn article](https://zenn.dev/iraken/articles/8f9aa646520a78)
- Downsides reported in Claude Code issues are in section 1 (cold-index partial results, stale files after Bash or git changes, wrong workspace after worktree switch, memory growth with idle servers, git-ignored paths dropped). — [#76870](https://github.com/anthropics/claude-code/issues/76870), [#110431](https://github.com/anthropics/claude-code/issues/110431), [#104477](https://github.com/anthropics/claude-code/issues/104477)
- Your own measured fact: Read results were 8.7M characters over 975 calls in one session (task brief). A language server answers "where is X" without reading files, but the preprint shows agents often do not call it when grep is free.

### Inferences
- The saving in Read volume would come from replacing "read a whole file to find a symbol" with `documentSymbol`/`workspaceSymbol`. Your graphify CLI and the Minecraft class MCP already cover part of that role. A language server adds value mainly for post-edit type errors and exact references on your own source. No source quantifies this for Java.
- A way to settle it locally: log tool-output characters for one scripted task with and without the plugin (same prompt, three runs each), since no public Java number exists.

### Gaps
- No Java-specific, independent measurement of LSP token or error effects found.
- I found no reports about wrong diagnostics on remapped or decompiled Minecraft sources (neither for jdtls nor for Serena).

## 3. Serena (oraios/serena)

### Takeaway
Plan B, and the earlier note is right about the Java 21 and Gradle 8.14.2 defaults. Serena is not a clean fit for a Java 25 project on Windows today without extra configuration, and it has open Windows and JDTLS-workspace bugs. Trial only; low priority.

### Cited Findings
- Version: v2.1.0, published 2026-10-19 (previous v2.0.0 on 2026-10-13, v1.7.0 on 2026-08-09). Main branch has later unreleased fixes (CHANGELOG "Unreleased (main)"). Repo last pushed 2026-11-27; about 31.9k stars. — [releases](https://github.com/oraios/serena/releases), [CHANGELOG](https://github.com/oraios/serena/blob/main/CHANGELOG.md)
- Licence: split. SolidLSP (`src/solidlsp`) is MIT; the Serena application is GPL-3.0-or-later; distributions combining both are as a whole under GPL. GitHub shows NOASSERTION. — [README](https://github.com/oraios/serena)
- Install (from README): install `uv`; `uv tool install -p 3.13 serena-agent`; `serena init` (language-server backend default; `serena init -b JetBrains` for the JetBrains backend). README warns "Do not install Serena via an MCP or plugin marketplace!" — [README](https://github.com/oraios/serena)
- Java support is through Eclipse JDT.LS. Default mode downloads a vscode-java VSIX (JDT.LS plus bundled JRE 21 plus Lombok) and a pinned Gradle distribution; pinned `vscode_java_version` options are "1.54.0-923" (default) and "1.42.0-561"; `gradle_version` example "8.14.2". `JDTLS_MIN_JDK_VERSION = 21`. An "upstream-jdtls" mode uses your own JDT.LS and JDK 21+ with nothing downloaded; Gradle projects then "need `./gradlew` in the project or a system-installed Gradle". Setting `runtimes` registers extra JDKs for projects whose source level exceeds the JDK JDT.LS runs on ("currently JDK 21 in default vscode-java VSIX mode"). Windows config examples are in the docstring (use single-quoted paths). — [eclipse_jdtls.py](https://github.com/oraios/serena/blob/main/src/solidlsp/language_servers/eclipse_jdtls.py)
- Source level above the bundled JRE caused a crash: with bundled JRE 21.0.7 the `jdt.core.javac` bundle requires Java 24, so projects at Java 24+ crashed the server (Serena 1.2.0; closed, cause was a corrupted workspace in the reporter's final analysis). — [serena #1469](https://github.com/oraios/serena/issues/1469)
- Gradle 9 import crash: #1510 asked to make annotation processing a configurable key (the same `init.gradle` failure as JDT.LS #3924/#3807); the title shows it as open or addressed by an escape hatch (status not confirmed from the fetched list; the JDT.LS issue says Serena "resorted to making annotation processing disableable"). — [serena #1510](https://github.com/oraios/serena/issues/1510), [eclipse.jdt.ls #3807](https://github.com/eclipse-jdtls/eclipse.jdt.ls/issues/3807)
- Windows bugs (open): #2235 (filed 2026-10-29, Serena 1.5.3 on Windows 11): Serena terminates JDTLS right after `exit` (exit code 15 on all 299 stops), so the Eclipse workspace is never saved and later starts run crash recovery; #1944: concurrent stdio instances on one project share one JDTLS `-data` workspace, causing unbounded CPU/RAM and index corruption. — [#2235](https://github.com/oraios/serena/issues/2235), [#1944](https://github.com/oraios/serena/issues/1944)
- Windows in changelog: "project activation commands could hang on Windows when Serena uses the stdio transport (#2270)" fixed on main, unreleased. — [CHANGELOG](https://github.com/oraios/serena/blob/main/CHANGELOG.md)
- Savings claims and disputes: README says symbolic tools are "much more token-efficient than typical alternatives" with no number; the evaluation is agent self-report. See section 2 for the one with/without run (+73%, confounded) and the preprint's findings. A search-snippet-level audit says no token-benchmark harness exists in the vendored source (I did not open it: unconfirmed). — [README](https://github.com/oraios/serena), [evaluation](https://github.com/oraios/serena/blob/main/docs/04-evaluation/000_evaluation-intro.md)
- Java 25 and Gradle 9.8 explicitly: not stated in the docs I read. Gradle 9 is a known crash class (above); Java 25 needs `runtimes` plus `gradle_java_home` setup (inference from the docstring).

### Inferences
- Serena's JDT.LS carries the same Gradle 9 import risk as jdtls-lsp, plus the Windows termination bug, so it does not escape the main risks of option 1. Its upside over the Claude Code plugin is symbol-level edit tools; your agents already edit with Edit.
- Codex CLI can use Serena as an MCP server; Claude Code's native LSP plugin cannot be used from Codex. (Inference; the Codex side not checked.)
- Verdict: **trial only** (after jdtls trial fails or if Codex needs it); not before.

### Gaps
- No Windows plus Gradle 9.8 plus Java 25 success report found. No controlled token measurement for Serena found.

## 4. Error Prone and NullAway on JDK 25

### Takeaway
Error Prone itself is solid on JDK 25 and cheap to try on `common` only; NullAway is a bigger step because your code has no JSpecify annotations. Install Error Prone (warnings only) on your own source sets first. Verdict: **trial only**, Error Prone alone; NullAway **no** until a package is annotated.

### Cited Findings
Versions
- Error Prone 2.53.0, 2026-11-18 (2.52.0 on 2026-11-02, 2.51.0 on 2026-10-22, 2.50.0 on 2026-06-10). Publisher Google; licence Apache-2.0 (my knowledge; not opened). — [releases](https://github.com/google/error-prone/releases)
- Gradle plugin `net.ltgt.errorprone` 5.2.0, 2026-10-30 (5.1.1 on 2026-08-25, 5.1.0 on 2026-02-28). Author Thomas Broyer; licence Apache-2.0. Requires "at least Gradle 7.1 and JDK 11", tested only against Gradle versions covered by the Gradle Security Subscription. Gradle 9.8.2 compatibility is therefore not stated; it is almost certainly tested but unconfirmed. — [releases](https://github.com/tbroyer/gradle-errorprone-plugin/releases), [README](https://github.com/tbroyer/gradle-errorprone-plugin)
- Minimum JDK per the plugin README: "Starting from 2.43" Error Prone needs JDK 21 (2.32 to 2.42 need 17). JDK 25 compiles are therefore inside the supported range; Error Prone 2.45.0 notes "Improved compatibility with latest JDK 26 EA builds". There is no explicit "JDK 25 supported" line in the release page I read. — [plugin README](https://github.com/tbroyer/gradle-errorprone-plugin), [releases](https://github.com/google/error-prone/releases)
- NullAway 0.14.4, 2026-11-16 (0.14.3 on 2026-10-22; 0.14.0 on 2026-08-21). Uber; MIT. Needs Error Prone 2.36.0 or higher and JDK 17+; "You must set exactly one of `AnnotatedPackages` or `OnlyNullMarked`"; JSpecify mode is "under-development". — [NullAway README](https://github.com/uber/NullAway), [releases](https://github.com/uber/NullAway/releases)
- Gradle plugin `net.ltgt.nullaway` 3.3.0, 2026-10-05; requires Gradle 6.8 plus the errorprone plugin. — [gradle-nullaway-plugin](https://github.com/tbroyer/gradle-nullaway-plugin)

Build lines (from the plugin READMEs; none tested against this repo)
```groovy
// root build.gradle plugins { } block (or the common/neoforge/fabric module)
id 'net.ltgt.errorprone' version '5.2.0'

repositories { mavenCentral() }
dependencies {
    errorprone 'com.google.errorprone:error_prone_core:2.53.0'   // pin; plugin README warns against 2.+ / latest.release
}
tasks.withType(JavaCompile).configureEach {
    options.errorprone.disableWarningsInGeneratedCode = true      // from plugin README
    options.errorprone.allErrorsAsWarnings = true                 // my suggestion for a first trial; option name unverified
}
// turn it off for one task:
tasks.named('compileTestJava') { options.errorprone.enabled = false }
```
For NullAway (only after annotating):
```groovy
id 'net.ltgt.nullaway' version '3.3.0'
dependencies { errorprone 'com.uber.nullaway:nullaway:0.14.4' }
nullaway { annotatedPackages.add('com.example.projectnublar.fossil') }   // or: onlyNullMarked = true
```
(The plugin README gives the Kotlin form with `annotatedPackages.add("net.ltgt")`; NullAway's own README gives `option("NullAway:AnnotatedPackages", ...)` with `check("NullAway", CheckSeverity.ERROR)`.) — [gradle-nullaway-plugin README](https://github.com/tbroyer/gradle-nullaway-plugin), [NullAway README](https://github.com/uber/NullAway)

JDK 16+ and JDK 25 mechanics
- On JDK 16+ the plugin adds `--add-opens`/`--add-exports` automatically (it forks the compiler) when it detects the toolchain or the Gradle JDK, unless the Gradle daemon already has them in `org.gradle.jvmargs`. It skips tasks with a custom `javaHome` or `executable`. — [plugin README](https://github.com/tbroyer/gradle-errorprone-plugin)
- Error Prone 2.46.0 requires `-XDaddTypeAnnotationsToSymbol=true` on JDK 21; the plugin added it in 4.4.0, so plugin 5.2.0 handles it. On JDK 25 that flag is the default (maintainer comment: "Anything that updates to JDK 25 ... without the flag"). — [plugin issue #132](https://github.com/tbroyer/gradle-errorprone-plugin/issues/132), [Error Prone releases](https://github.com/google/error-prone/releases)

Scoping to own source sets
- The plugin enables Error Prone only on `JavaCompile` tasks of Gradle source sets (`compileJava`, `compileTestJava`, ...); custom compile tasks must be wired by hand. Per-task off switch is `options.errorprone.enabled = false`; `disableWarningsInGeneratedCode` suppresses warnings in annotation-processor output. — [plugin README](https://github.com/tbroyer/gradle-errorprone-plugin)
- Minecraft tooling: Loom "configures all non-test JavaCompile tasks" for the Mixin annotation processor (so Mixin AP output exists on your compile tasks). — [Loom docs](https://docs.fabricmc.net/develop/loom/)
- No source found on mod projects using Error Prone or NullAway (GitHub issue searches in FabricMC/fabric-loom and neoforged/ModDevGradle returned nothing relevant; web search found no mod example). Gap.

Performance
- No published compile-time overhead number found. Reported problem: Error Prone 2.51.0 failed sporadically with `OutOfMemoryError: Compressed class space` on a 595-module Maven build with JDK 26/27 (2.50.0 worked); issue closed (cause or fix version not read). Your daemon has `-Xmx3G`; forked compilers need their own heap. — [error-prone #6230](https://github.com/google/error-prone/issues/6230)
- Lombok is not used here as far as I know; Error Prone's known Lombok crashes (issues #3871, #1250, #4053) are not relevant. — [error-prone issues](https://github.com/google/error-prone/issues)

### Inferences
- Mixin-annotated classes and Minecraft generics produce noisy NullAway reports without annotated Minecraft types (Minecraft APIs are unannotated; NullAway treats unannotated code as non-null by default, so nullable returns from vanilla are missed, not flagged; inference from NullAway's design, not a source).
- Suggested rollout: `common` only, plugin `5.2.0` + `error_prone_core 2.53.0`, `allErrorsAsWarnings`, no NullAway, measure `compileJava` time before and after three times, then promote a short list of checks to errors.
- NullAway is only worth it if you add `@NullMarked` (JSpecify `org.jspecify:jspecify`) to your own packages, since you want agents to stop writing null bugs; budget a few hours of annotation per package.

### Gaps
- Gradle 9.8.2 plus plugin 5.2.0 plus Loom 1.19.3 plus ModDevGradle 2.0.148 together: untested in public sources.
- Compile-time slowdown percentages: not found.
- Whether Error Prone's `-XDcompilePolicy=simple` requirement conflicts with Loom/MDG compiler arguments: not found (the plugin sets what it needs; not read in detail).

## 5. Lighter compile-time checks

### Takeaway
Best bug-catching per unit of setup risk, in order: (1) javac `-Xlint` with `-Werror` limited to a few categories, (2) ArchUnit tests for your own rules, (3) Error Prone as warnings, (4) Spotless or Checkstyle only for formatting rules that agents keep breaking. I found only version data for these tools in this run; effectiveness claims below are my judgement, not sourced.

### Cited Findings
- Spotless: gradle plugin 8.12.0, 2026-11-21 (diffplug). Checkstyle: 14.5.0, 2026-11-29. ArchUnit: 1.5.1, 2026-09-25 (TNG). — [Spotless releases](https://github.com/diffplug/spotless/releases), [Checkstyle releases](https://github.com/checkstyle/checkstyle/releases), [ArchUnit releases](https://github.com/TNG/ArchUnit/releases)
- Each tool's required Gradle version: not read (unconfirmed). ArchUnit needs Java 25 class files support in the version used; ArchUnit 1.5.x Java 25 support not verified.
- Java 25 licence/publisher: Spotless Apache-2.0, Checkstyle LGPL-2.1, ArchUnit Apache-2.0 (my knowledge, not opened: unconfirmed).

### Inferences
- `-Xlint:all` flags in javac cover unchecked casts, deprecation, fallthrough, rawtypes; add to `JavaCompile` options as `options.compilerArgs += ['-Xlint:unchecked,deprecation,fallthrough,rawtypes']`, first without `-Werror`, then count warnings. Minecraft and mixin code will raise deprecation and `processing` warnings; do not use `-Werror` on `all`.
- ArchUnit rules fit Nublar-specific mistakes (client classes referenced from common code; `net.minecraft.client` imports in `common` server paths); they run as ordinary JUnit tests and need no compiler integration, so low setup risk.
- Spotless/Checkstyle catch style, not behaviour. Spotless's `googleJavaFormat` or `eclipse` formatters change many files at once, which clashes with agent diffs; use `ratchetFrom` on the integration branch.
- Gradle `--warning-mode all` shows Gradle deprecations only; it is about build scripts, not Java code.

### Gaps
- Not researched in depth: effect sizes of each, Gradle version minimums, Fabric Loom/NeoForge interaction. Treat the ordering above as my judgement.

## 6. Evidence that static analysis feedback improves agent output

### Takeaway
There is direct evidence that a linter gate on edits helps an agent (SWE-agent ablation) and that iterative static-analysis loops reduce security and quality findings in LLM-written Python. I found no Java-specific or Error Prone-specific study.

### Cited Findings
- SWE-agent with GPT-4 Turbo on SWE-bench Lite: 18.0% resolved with the linter guardrail that rejects syntactically invalid edits, 15.0% without; on the full test set 185 of 294 trajectories (51.7%) had at least one rejected edit; an edit has 90.5% chance of eventually succeeding but 57.2% after a single failed edit. — [SWE-agent paper (arXiv 2405.15793, HTML)](https://arxiv.org/html/2405.15793)
- Iterative prompting with Bandit and Pylint results fixes code quality issues in LLM output (Blyth et al. 2025; abstract: "LLMs, when guided by static analysis feedback, can significantly enhance code quality beyond functional correctness"; an earlier 30.8% fall in Bandit-flagged security issues). Python only. — [arXiv 2508.14419](https://arxiv.org/abs/2508.14419v1)
- FeedbackEval: mixed feedback gives the highest repair success (63.6%); compiler feedback is among the weaker signals (49.2%); gains fade after two or three iterations. — [arXiv 2504.06939](https://arxiv.org/html/2504.06939v2) (search-result summary; I did not open the paper)
- LLMLOOP runs a PMD static-analysis step after compile and tests pass (Java). Effect size not read. — [arXiv 2603.23613](https://arxiv.org/pdf/2603.23613) (snippet-level)

### Inferences
- The effect comes from a cheap, fast, same-turn signal. Compiler errors arrive after edits only if the agent runs a build; the LSP route gives them at edit time, and Error Prone warnings arrive only on `compileJava`. Your agents run `compileJava` anyway, so Error Prone adds findings to a build step they already run; no extra tool call is needed.

### Gaps
- No study on Error Prone, NullAway or javac lint feeding coding agents. No evidence of "fix warnings in the same turn" rates for Java.

## Verdict table (today, 2026-11-30)

| Tool | Publisher / licence | Current version, date | Gradle needed | Verdict |
|---|---|---|---|---|
| `jdtls-lsp` plugin | Anthropic (plugin LICENSE file present; type not read) | 1.0.0 (config only) | none (JDT.LS imports via bundled Tooling API 8.9) | Trial only |
| Eclipse JDT.LS | Eclipse Foundation; EPL-2.0 (unconfirmed) | 1.63.0, 2026-10-19 (build 202610191322) | Gradle 9 import has open bugs #3924, #3807 | Trial only; needs Java 25 runtime and Python 3.9+ |
| Serena | Oraios; MIT (SolidLSP) + GPL-3.0-or-later | v2.1.0, 2026-10-19 | pins Gradle 8.14.2 by default; JDK 21 default | Trial only, after jdtls |
| Error Prone | Google; Apache-2.0 (unconfirmed) | 2.53.0, 2026-11-18 | via plugin | Trial only (warnings, `common` first) |
| `net.ltgt.errorprone` plugin | T. Broyer; Apache-2.0 | 5.2.0, 2026-10-30 | 7.1 minimum; 9.8.2 not stated | Trial only |
| NullAway + `net.ltgt.nullaway` | Uber; MIT / plugin by Broyer | 0.14.4, 2026-11-16 / 3.3.0, 2026-10-05 | 6.8 minimum | No for now (needs annotations) |
| javac `-Xlint` subsets | OpenJDK | JDK 25 | none | Solid basis (my judgement; no source opened) |
| ArchUnit | TNG; Apache-2.0 (unconfirmed) | 1.5.1, 2026-09-25 | none | Solid basis for own rules (judgement) |
| Spotless / Checkstyle | DiffPlug / Checkstyle | 8.12.0 (2026-11-21) / 14.5.0 (2026-11-29) | not read | Not needed now |

## Open items for the lead
- Run the jdtls trial gate in section 1 on a scratch branch before any permanent install; the two untested items (does Claude Code start the wrapper; does the first Gradle import fit in 120 s) are still open in all public sources.
- Decide whether to measure tool-output volume with and without the plugin (the only Java-relevant evidence will be your own).
