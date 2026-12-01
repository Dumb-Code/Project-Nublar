# Plugins, skills, MCP servers and patterns for AI-agent work on a Minecraft 26.2 mod (research date 2026-11-30)

Method note: GitHub numbers (stars, pushed date, licence, folder lists) were read through the GitHub API (`gh api`) on 2026-11-30. Doc pages were fetched. A fetch tool summarised some pages; those are marked "summarised". Not covered for lack of budget: reading the SKILL.md or agent file of each Anthropic plugin to measure its context cost. Context-cost figures are therefore mostly "unconfirmed".

## 1. Official Anthropic marketplace and skills repository (Java, Gradle, review, testing, security, commits, plans)

### Takeaway
The official marketplace holds one Java item (`jdtls-lsp`), three review items (`code-review`, `pr-review-toolkit`, `code-simplifier`), one commit item (`commit-commands`), two security items (`security-guidance`, `claude-security`) and a usage tool (`session-report`). Most of it overlaps Superpowers or `feature-dev`. Only `jdtls-lsp` (real Java symbol checks) and `session-report` (token measurement) add something new at low context cost. `security-guidance` adds hooks and extra model calls on every Stop, so it is trial only.

### Cited Findings
- Repo `anthropics/claude-plugins-official`: 48,816 stars, last push 2026-12-01, Apache-2.0 at repo level; `/plugins` = Anthropic-maintained, `/external_plugins` = third-party and channel plugins — [repo](https://github.com/anthropics/claude-plugins-official)
- `/plugins` folders today (API listing): agent-sdk-dev, champion-kit, clangd-lsp, claude-code-setup, claude-for-manufacturing, claude-md-management, claude-security, code-modernization, code-review, code-simplifier, commit-commands, csharp-lsp, cwc-makers, example-plugin, explanatory-output-style, feature-dev, frontend-design, gopls-lsp, hookify, jdtls-lsp, kotlin-lsp, learning-output-style, lua-lsp, math-olympiad, math-proof, mcp-server-dev, mcp-tunnels, php-lsp, playground, plugin-dev, pr-review-toolkit, project-artifact, pyright-lsp, ralph-loop, receipts, ruby-lsp, rust-analyzer-lsp, security-guidance, session-report, skill-creator, swift-lsp, theme-examples, typescript-lsp — [plugins folder](https://github.com/anthropics/claude-plugins-official/tree/main/plugins)
- `/external_plugins`: asana, context7, discord, fakechat, firebase, github, gitlab, imessage, laravel-boost, linear, playwright, serena, telegram, terraform — [external_plugins](https://github.com/anthropics/claude-plugins-official/tree/main/external_plugins)
- **jdtls-lsp** v1.0.0, author Anthropic. Manifest declares one LSP server: command `jdtls`, `.java` files, startup timeout 120 s. Folder holds only manifest, LICENSE, README: no skills, agents, hooks or MCP. You must install Eclipse JDT.LS yourself (the manifest only calls `jdtls`). Adds no text to starting context beyond LSP tool use — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/jdtls-lsp/.claude-plugin/plugin.json)
- **code-review** v1.0.1: one command `/code-review [--comment]`; launches 4 parallel agents (2 for CLAUDE.md compliance, 1 bug scan, 1 git-blame history), scores issues 0-100, keeps those at 80 or more. Meant for a PR; no hooks, no MCP. Overlaps Superpowers' reviewer and the built-in `/code-review` skill already in this session — [README](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/code-review/README.md)
- **pr-review-toolkit** v1.0.1: agents (comments, tests, error handling, type design, code quality, simplification) plus commands. Folder has `agents/` and `commands/` only — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/pr-review-toolkit/.claude-plugin/plugin.json). Agent descriptions load into the session's agent list (unconfirmed size).
- **code-simplifier** v1.0.0: one agent, simplify while keeping behaviour. `/simplify` already exists as a built-in skill here — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/code-simplifier/.claude-plugin/plugin.json)
- **commit-commands** v1.0.1: commit, push and PR commands only. The project forbids push per commit and needs plan-status edits with each commit, so these commands do not fit — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/commit-commands/.claude-plugin/plugin.json)
- **security-guidance** v2.0.21 (author David Dworken, Anthropic): hooks on SessionStart (runs `ensure_agent_sdk.py`, timeout 180 s), UserPromptSubmit and PostToolUse (pattern warnings), plus an LLM diff review on Stop and an agentic commit reviewer. Python hooks run on each edit; the Stop review makes extra model calls (cost unconfirmed). Pattern list targets web classes (XSS, SSRF, injection), so Java mod code gains little — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/security-guidance/.claude-plugin/plugin.json), [hooks.json](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/security-guidance/hooks/hooks.json)
- **claude-security** v0.13.1: agent team that maps code, hunts and challenges findings, hooks, scripts, GitHub Action, TUI. Large folder (agents, hooks, skills, workflows) — heavy and aimed at attack surface; poor fit for a single-player-style mod — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/claude-security/.claude-plugin/plugin.json)
- **session-report**: one skill; builds an HTML report of tokens, cache efficiency, subagents, skills and "most expensive prompts" from local `~/.claude/projects` transcripts. No hooks, no MCP. Directly useful to measure where tokens go — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/session-report/.claude-plugin/plugin.json)
- **hookify** v0.1.1: creates hooks from conversation patterns; has agents, commands, skills, hooks. Version 0.1.x signals early maturity — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/hookify/.claude-plugin/plugin.json)
- **code-modernization** v1.1.0: `/modernize` flow with assessment, business-rule mining, hooks, scripts, agents. For legacy rewrites, not this project — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/code-modernization/.claude-plugin/plugin.json)
- **ralph-loop** v1.0.1: stop-hook loop re-running one prompt until done; conflicts with a per-task reviewer design — [manifest](https://github.com/anthropics/claude-plugins-official/blob/main/plugins/ralph-loop/.claude-plugin/plugin.json)
- **claude-md-management** and **feature-dev** are already installed (listed in this session's skills).
- **serena** (external): `.mcp.json` runs `uvx --from git+https://github.com/oraios/serena serena start-mcp-server`, i.e. it pulls code from a git head at run time with no pin — breaks the "no untrusted code" rule as installed — [mcp.json](https://github.com/anthropics/claude-plugins-official/blob/main/external_plugins/serena/.mcp.json)
- **context7** (external): `.mcp.json` points to the hosted HTTP server `https://mcp.context7.com/mcp`. Library docs, not Minecraft-specific; sends queries to a third party — [mcp.json](https://github.com/anthropics/claude-plugins-official/blob/main/external_plugins/context7/.mcp.json)
- `anthropics/skills`: 202,886 stars, last push 2026-11-16, no licence field at repo level (per-skill LICENSE.txt). Skills folder: academy-guide, algorithmic-art, brand-guidelines, canvas-design, claude-api, discernment-nudge, doc-coauthoring, docx, frontend-design, internal-comms, mcp-builder, pdf, pptx, skill-creator, slack-gif-creator, theme-factory, web-artifacts-builder, webapp-testing, xlsx. Nothing for Java, Gradle, review or commits — [repo](https://github.com/anthropics/skills)
- `discernment-nudge` skill appends 2-3 follow-up questions after substantive answers; adds user-facing text and tokens; no value for agent-driven builds — [SKILL.md](https://github.com/anthropics/skills/blob/main/skills/discernment-nudge/SKILL.md)

### Inferences
- Install today: `jdtls-lsp` (if JDT.LS runs on Java 25 code: unconfirmed) and `session-report`. Skip the rest.
- Anthropic ships no Gradle, JUnit or plan-writing plugin; plan writing stays with Superpowers `writing-plans`.

### Gaps
- Per-plugin context cost (skill description sizes, agent description sizes) not measured.
- Whether JDT.LS handles Java 25 source and the Gradle multi-loader layout: not tested.
- Install command for official plugins: standard form is `/plugin install <name>@claude-plugins-official` (form not re-verified on a docs page this session).

## 2. What NeoForge, Fabric and GeckoLib publish for agents and porting

### Takeaway
None of the three publish `llms.txt`, an MCP server or an agent file. What they publish is human-readable porting primers (NeoForge) and versioned docs (Fabric), plus a sitemap. The porting primers are the real machine-usable asset, and the already-installed class-lookup server plus `embeddedt/mcdev-mcp` (primer search) are the routes to them.

### Cited Findings
- `https://docs.neoforged.net/llms.txt` and `/llms-full.txt`: HTTP 404 (checked by curl 2026-11-30). `https://docs.fabricmc.net/llms.txt` and `/llms-full.txt`: HTTP 404. `https://geckolib.com/llms.txt`: 404. Both docs sites serve `sitemap.xml` (HTTP 200): https://docs.neoforged.net/sitemap.xml, https://docs.fabricmc.net/sitemap.xml
- NeoForge primer index: https://docs.neoforged.net/primer/docs/ lists primers including "26.1.x -> 26.2" and "26.2 -> 26.3" (index text read; the 26.1.x->26.2 page path is not confirmed exactly) — [primer index](https://docs.neoforged.net/primer/docs/)
- NeoForge 26.1 release post: a porting primer by ChampionAsh5357 covers vanilla changes; Parchment can be dropped because Mojang names are available now that obfuscation is gone — [post](https://neoforged.net/news/26.1release/) (summarised via search)
- Community 1.21.1 -> 26.1 combined guide with class/method index: https://leclowndu93150.github.io/Porting-Primers/ — third party, derived from the official primers; trust as secondary.
- Fabric porting page for 26.1.x: https://docs.fabricmc.net/26.1.2/develop/porting/ ; it points to the NeoForge primer for vanilla code changes (summarised search result). `https://docs.fabricmc.net/develop/porting/next` returns 404 today, so no published 26.2 porting page was found.
- Fabric automated testing for 26.2: https://docs.fabricmc.net/26.2/develop/automatic-testing — `fabricApi { configureTests { createSourceSet = true; modId = ...; eula = true } }`, tests in `src/gametest/java`, entrypoints `fabric-gametest` and `fabric-client-gametest`, local task `runClientGameTest`, CI task `runProductionClientGameTest` needing a `ClientProductionRunTask` with `-Dfabric.client.gametest`, XVFB default only on Linux with `CI` set, a known GitHub Actions network synchroniser failure with workaround `-Dfabric.client.gametest.disableNetworkSynchronizer=true`. The page has no AI guidance (summarised).
- Repos: `neoforged/Documentation` 92 stars, MIT, push 2026-12-01 ([repo](https://github.com/neoforged/Documentation)); `FabricMC/fabric-docs` 237 stars, licence field NOASSERTION, push 2026-11-30 ([repo](https://github.com/FabricMC/fabric-docs)); `bernie-g/geckolib` 852 stars, MIT, push 2026-11-30 ([repo](https://github.com/bernie-g/geckolib)). GeckoLib repo tree shows only README.md and changelog.md as markdown; no AGENTS.md, llms or MCP file found; the wiki is at https://github.com/bernie-g/geckolib/wiki (HTTP 200, content not read).

### Inferences
- A cheap local step: clone `neoforged/Documentation` (MIT) and point agents at the `primer` docs by path, instead of web fetches.

### Gaps
- Exact GitHub path of the 26.1.x -> 26.2 primer source: not found (search for the Documentation repo tree under `primer/` returned 404 paths).
- GeckoLib wiki content and any 26.x migration notes: not read.
- NeoForge migration scripts for 26.x: none found.

## 3. MCP servers and skills for modding beyond those already reviewed

### Takeaway
One candidate is worth a trial: `embeddedt/mcdev-mcp` (Java, small, auditable, NeoForm-based, has a primer search tool). The others are weaker: in-game control servers (not modding quality aids), Node servers with databases or auto-downloads, or non-commercial licences. The `@adhisang` server already covers most of this set.

### Cited Findings
- **embeddedt/mcdev-mcp** — publisher embeddedt (a known NeoForge-ecosystem modder; identity not verified here), 6 stars, last push 2026-11-30, licence OSL-3.0. Local Java server built with `./gradlew shadowJar`; run as `java -Xms16M -Xmx512M -jar mcdev-mcp.jar`. Source tree shows tools for: Minecraft sources (`GetMinecraftSourcesTool`, via an external JVM tool/decompiler subprocess), mappings search, mod index query (NeoForged WAIFU index; anonymous rate about 1 request per minute), mod search/files (ModDex), Mojira issues, and primers (`SearchPrimersTool`, `ReadPrimerTool`). Runs a decompiler subprocess and downloads data; the FAQ states it is built on NeoFormRuntime. No release tags found (build from source). Requires `java` on PATH — [repo](https://github.com/embeddedt/mcdev-mcp), [FAQ](https://github.com/embeddedt/mcdev-mcp/blob/main/FAQ.md). Verdict: trial only (build from source, read the code first; the primer tools are the new piece).
- **Mattabase/modlens-mcp** — 4 stars, push 2026-05-29, no licence shown. Node 22 plus Docker PostgreSQL; auto-downloads Vineflower and `mcsrc-indexer.jar` on first use. Mod-jar analysis, not needed (this mod's own code is the subject) — [repo](https://github.com/Mattabase/modlens-mcp). Verdict: no (downloads executables, database, stale).
- **pickaid/mc-developing-mcp** (npm `minecraft-developing-mcp`) — 2 stars, push 2026-05-13, PolyForm Noncommercial 1.0.0. One tool `mc_develop`; covers Gradle workspaces, crash logs, JarJar, mappings. Run by `npx -y ...@latest` (unpinned). Licence is noncommercial; the project's own licence stance is not mine to judge, but unpinned `@latest` fetches code at each start — [repo](https://github.com/pickaid/mc-developing-mcp). Verdict: no.
- **InventivetalentDev/minecraft-mcp** — 15 stars, MIT, push 2026-11-09. Paper plugin plus Fabric client mod (MC 26.1.2, Java 25) with WebSocket link; reads logs, runs commands, screenshots, control the player, reflection calls. Requires adding a mod to your game and Node/tsx; exposes runtime reflection — [repo](https://github.com/InventivetalentDev/minecraft-mcp). Verdict: no (adds a mod and reflection-call surface; conflicts with the "no mod dependency" rule if used in the shipped build; client GameTests already cover the loop).
- **langyo/minecraft-mod-mcp** — 43 stars, push 2026-12-01, licence shown as MIT/Apache-2.0/CC0 mix; "connect your AI to Minecraft" by pasting a link to the agent, npm package `minecraft-mod-mcp`. Page tells the agent to fetch instructions from a link — prompt-injection style onboarding — [repo](https://github.com/langyo/minecraft-mod-mcp). Verdict: no.
- Most "minecraft mcp" repos by stars (yuniko-software/minecraft-mcp-server 840 stars, Mineflayer bot control) are bots that play the game, not modding aids — [search of GitHub, API](https://github.com/search?q=minecraft+mcp&type=repositories). Verdict: no.
- `ratph6/mc-mod-mcp` (found in a search snippet) returns 404 on the GitHub API: unconfirmed, possibly deleted.
- `klikli-dev/minecraft-dev-mcp`: named in the mcdev-mcp FAQ as the model for several servers. The user already reviewed "minecraft-dev-mcp"; I did not check whether this is the same project — treat as already reviewed ([FAQ](https://github.com/embeddedt/mcdev-mcp/blob/main/FAQ.md)).
- mcdev-mcp's own FAQ argues for MCP over CLI+skill because the agent must choose to load a skill, and cites the Mario Zechner critique of MCP context cost — [FAQ](https://github.com/embeddedt/mcdev-mcp/blob/main/FAQ.md)

### Inferences
- The only gaps the installed server may not fill: NeoForge primer search and Mojira lookup; mcdev-mcp fills these. A cheaper alternative to the MCP: clone the MIT primer docs and let agents `grep` them.
- No GameTest-helper, data-generation helper or crash-log analyser MCP of credible quality was found; the search results were bots and servers for playing the game.

### Gaps
- Crash/log analysers: only mc-developing-mcp surfaced; no standalone credible tool found.
- Tool lists and exact token cost of mcdev-mcp tool definitions not measured.

## 4. Gradle and JUnit failure summarising

### Takeaway
Gradle publishes official skills (`gradle/gradle-skills`) and Develocity has an MCP server with failure grouping; neither summarises plain local test failures. The community `rnett/gradle-mcp` is the closest tool for local runs and is Apache-2.0 and active.

### Cited Findings
- **gradle/gradle-skills** — publisher Gradle, Inc., Apache-2.0, 84 stars, push 2026-11-05, plugin v1.1.0. Skills: `gradle-best-practices` (audit build against official best practices; includes benchmark results across models) and `gradle-wrapper-upgrade` (pins checksum, rolls back if the build does not configure). Install per the plugin hint: `/plugin marketplace add gradle/gradle-skills` — [repo](https://github.com/gradle/gradle-skills), [README](https://raw.githubusercontent.com/gradle/gradle-skills/HEAD/README.md). Adds two skill descriptions to starting context (small). Verdict: trial only; the best-practices audit is useful once for the multi-loader build, and the wrapper skill suits a Gradle upgrade.
- **Develocity MCP server** — official Gradle product; needs a Develocity server and access key (`claude mcp add --transport http develocity <url>/mcp --header "Authorization: Bearer ..."`); failure grouping to find root causes — [docs](https://docs.gradle.com/develocity/2025.4/integrations/mcp), [dogfooding blog](https://blog.gradle.org/dogfooding-failure-summaries). Needs a paid/hosted server; this project has none. Verdict: no.
- **rnett/gradle-mcp** — 70 stars, Apache-2.0, push 2026-12-01. Tools: project mapping, background task runs with captured task output, filtered test runs with logs and stack traces, dependency and source search, Gradle docs index, Kotlin REPL, Develocity scan publishing; README says "Token Optimized" compact output. It runs your Gradle build (your own code) and a Kotlin REPL; it downloads dependency sources — [repo](https://github.com/rnett/gradle-mcp). Verdict: trial only (check the distribution method; Maven Central badge indicates a published artifact). No Windows/Java 25 test seen.
- No JUnit-specific failure-summarising plugin was found in the search. A community "gradle-tests" plugin (xtdb) and others appear on aggregator pages (skillselion, openskillindex), not read — unconfirmed.

### Inferences
- A project-owned approach (a small script that prints only failed tests from `build/test-results/**/*.xml`) is cheaper and fits the "own code" rule, if the agents currently read whole Gradle logs.

### Gaps
- Content and quality of community Gradle skills: not read.

## 5. Multi-agent and cross-vendor patterns with measurements

### Takeaway
Measured evidence supports a strong, fresh-session reviewer and a different-vendor second review. It does not support a cheap first-pass reviewer ahead of an expensive one: the one controlled study finds lightweight cross-model reviewers no better than same-model review. Agent systems also cost far more tokens, and token use explains most variance in results.

### Cited Findings
- Controlled study, 30 artifacts, 150 planted errors, 10 conditions, 900 sessions, three reviewer models from two developers: a top-tier cross-model reviewer is not significantly different in F1 from a fresh same-model session; the two find partly different errors (Jaccard 41.2%); with two review calls, one same-model plus one cross-model review found 56.7% of planted errors against 42.7% for two same-model reviews (Holm-adjusted p=.006), but not significantly more than two top-tier cross-model reviews; a lightweight cross-model reviewer scored no higher than same-model review; withholding requirements from the reviewer raised F1 for the two lower tiers but not the top tier. Single author, data on request, preprint — [arXiv 2610.01471](https://arxiv.org/abs/2610.01471)
- Controlled experiment, 116 hard and medium LiveCodeBench tasks, Claude and Codex, reviewer cannot run tests: Claude review lifted Codex drafts from 71.6% to 89.7% (p_BH=.001); Codex self-review 84.5%; Codex reviewing Claude drafts dropped pass rate from 91.4% to 82.8% (p_BH=.046); Claude self-review left 91.4% unchanged. Authors conclude the pairing is asymmetric — [arXiv 2607.21656](https://arxiv.org/abs/2607.21656). Competitive-programming tasks, not mod code.
- Single-organisation case study, 18 artifacts and 154 confirmed issues: no model above about 64% recall; 56.5% of defects found by one model only; largest gain from adding a different-provider model; author says directional — [Zenodo 20519585](https://zenodo.org/records/20519585) (summarised via search)
- Vendor benchmark (Factory.ai): cheaper models scored 46-52% F1 at about 10-30x lower cost than frontier models — vendor data, no cross-pairing — [Factory](https://factory.ai/news/code-review-benchmark) (summarised via search; not opened)
- Anthropic multi-agent research system: lead Opus 4 with Sonnet 4 subagents beat single-agent Opus 4 by 90.2% on an internal research eval; agents use about 4x and multi-agent about 15x the tokens of chat; token usage alone explained 80% of BrowseComp variance (tool calls and model choice the other factors); briefs need objective, output format, tool/source guidance and boundaries; effort budgets (1 agent with 3-10 calls for simple tasks; 2-4 subagents with 10-15 calls each for comparisons) — [Anthropic engineering](https://www.anthropic.com/engineering/multi-agent-research-system). Research tasks, not code review.
- Superpowers v6.4.1 states Native (inline) execution is "the cheapest way to run a plan" and ends with one whole-branch review on the most capable model; v6.4.2 reports leaner plans at about a third of the tokens in its own tests (vendor-of-the-tool data, summarised) — [release v6.4.1](https://github.com/obra/superpowers/releases/tag/v6.4.1), [releases page](https://github.com/obra/superpowers/releases)

### Inferences
- Matches the user's standing rule (reviewers never weaker than the builder). A cheap Sonnet first pass would not be supported by the 2610.01471 result.
- Best-supported cheap gain: one fresh review by a different vendor (Codex CLI is already installed) at the final-branch stage, plus a stronger model as reviewer; per-task reviews by the same model gain less.
- "Merge spec-compliance and code-quality reviews into one" and "verifier agents" and "test-first briefs": no measured study found in this search.

### Gaps
- No measurement found for merged spec/quality reviews, verifier agents, or test-first briefs.
- The Codex-reviews-Claude direction at Claude Opus level in this setup is untested; the 2607.21656 result suggests Claude reviewing Codex is the helpful direction.

## 6. Superpowers 7.x: new features since 7.0.2 and unused options

### Takeaway
There is no release after 7.0.2 (3 Nov 2026). The repository was last pushed 2026-11-28, so unreleased work exists on branches. Options this project may not use: Native execution mode, `diagnosing-superpowers`, and the Review Focus section in plans.

### Cited Findings
- Releases listed: v7.0.2 (2026-11-03), v7.0.1 (2026-10-21), v7.0.0 (2026-10-10), v6.4.2 (2026-09-25), v6.4.1 (2026-09-19) — [API release list](https://github.com/obra/superpowers/releases); repo 330,971 stars, last push 2026-11-28 — [repo](https://github.com/obra/superpowers)
- v7.0.2: brainstorming asks fewer questions (blind-graded filler questions 41 to 23), fixes bootstrap on six harnesses, hardens SDD and executing-plans helper scripts against wrong repo or task — [v7.0.2 notes](https://github.com/obra/superpowers/releases/tag/v7.0.2)
- v6.4.1: new `diagnosing-superpowers` skill (reads session transcripts and reports repeated work, ignored plans, skills that did not fire, surprising bills, with `path:line` evidence); `executing-plans` rebuilt as Native execution (session implements all tasks itself, then one fresh whole-branch review on the most capable model; "runs well on a mid-tier session model"); the plan handoff offers Subagent-driven or Native with cost notes; plans carry a "Review Focus" section of up to five inputs or failure modes no task test covers; users review the saved plan before anything runs — [v6.4.1 notes](https://github.com/obra/superpowers/releases/tag/v6.4.1)
- v6.1.0 trimmed the `using-superpowers` bootstrap that loads every session; v6.4.2 made `writing-plans` leaner; v6.3.0 pins model and reasoning effort on Codex subagent spawns (summarised from the releases page: [releases](https://github.com/obra/superpowers/releases)). The v6.4.1 release says the controller can optionally run one layer down on a mid-tier model for about half the cost (summarised; unit of "cost" not defined).
- The unreleased `proving-it-works-with-a-movie` skill was held back from v6.4.1 and "will return in a later release" — [v6.4.1 notes](https://github.com/obra/superpowers/releases/tag/v6.4.1)
- No per-role model setting and no "lighter review mode" other than Native execution appear in the notes read. A release body for v7.0.0, v6.4.2 and v6.3.0 was not opened in full.

### Inferences
- If the project always uses subagent-driven mode, plan-by-plan choice of Native mode for small mechanical tasks is the documented cheaper route. This project's builder/reviewer agents (`nublar-builder`, `nublar-reviewer`) already add lean roles, so overlap with Superpowers' own controls should be checked by the owner.
- `diagnosing-superpowers` is already in this session's skill list, so it is installed; it can audit a costly session.

### Gaps
- Contents of unreleased branches (for example `agentic-end-to-end-testing`, seen in the branch list) not read.
- Full v7.0.0, v6.4.2 and v6.3.0 release bodies not read.

## 7. Guidance on briefs and CLAUDE.md so agents read fewer files

### Takeaway
Claude Code's own memory documentation gives concrete mechanisms: path-scoped rules with `paths:` frontmatter, on-demand nested CLAUDE.md, a 200-line target, and per-file size limits on lazily loaded files. I found no independent measurement of how much these cut file reads.

### Cited Findings
- Target under 200 lines per CLAUDE.md; longer files "consume more context and reduce adherence"; move part-codebase instructions into path-scoped rules that load only when Claude works with matching files; `@path` imports do not reduce context cost — [Claude Code memory docs](https://code.claude.com/docs/en/memory) (fetched; lines on size and imports)
- Path-scoped rule syntax: a file in `.claude/rules/` starting with YAML `paths:` followed by a list of globs, e.g. `- "src/api/**/*.ts"` — [memory docs](https://code.claude.com/docs/en/memory)
- Subdirectory CLAUDE.md files load on demand, once Claude reads, writes or edits a file in that subdirectory (reading includes single-file `cat` or `head` through Bash) — [memory docs](https://code.claude.com/docs/en/memory)
- On-demand files (subdirectory CLAUDE.md, rules in subdirectories, path-scoped rules) have a per-file limit; over the limit, Claude gets only the start plus a note to read the rest. Limit: 40,000 characters on a 200K window; 200,000 characters on Opus 4.6 and Sonnet 4.6 and 150,000 characters on later models with a 1M window; this limit applies since v2.1.309 (the session runs 2.1.322) — [memory docs](https://code.claude.com/docs/en/memory)
- `InstructionsLoaded` hook logs which CLAUDE.md and rules files load, when and why — useful to verify scoping — [memory docs](https://code.claude.com/docs/en/memory)
- Project-root CLAUDE.md survives `/compact` (re-read from disk); nested and path-scoped files reload on demand — [memory docs](https://code.claude.com/docs/en/memory)
- Auto memory loads the first 200 lines or 25 KB of MEMORY.md each session — [memory docs](https://code.claude.com/docs/en/memory). The MEMORY.md in this project's session context lists about 70 entries; if it nears the cap the later lines drop silently (inference, line count not measured).
- Brief content: objective, output format, tool and source guidance, clear boundaries; effort budgets by task size — [Anthropic multi-agent post](https://www.anthropic.com/engineering/multi-agent-research-system)
- mcdev-mcp FAQ argues a skill must be chosen by the agent to be loaded, so context is not guaranteed; MCP tools are always visible — [FAQ](https://github.com/embeddedt/mcdev-mcp/blob/main/FAQ.md) (opinion of a tool author)

### Inferences
- Project CLAUDE.md here (graphify, Java, Animations, Art, Concept renders, GUI design, Packages, Plans) is already long; sections that apply to a single area (GUI design for `nublar-gui`, Animations, Art) could move to `.claude/rules/*.md` with `paths:` globs. Gain is unmeasured.
- Skills with `paths:` frontmatter: the memory page I read documents `paths:` only for rules, not for skills; a skills page was not opened — unconfirmed.

### Gaps
- No independent measurement of file-read or token reductions from path-scoped rules.
- Skill `paths:` frontmatter: not verified.

## Candidate shortlist (install decision aid)

| Candidate | Publisher / licence | Signal | Last activity | Install | Verdict |
|---|---|---|---|---|---|
| jdtls-lsp | Anthropic / Apache-2.0 (repo) | official | repo pushed 2026-12-01 | `/plugin install jdtls-lsp@claude-plugins-official` (form unverified); needs `jdtls` binary | Trial only (Java 25 support unconfirmed) |
| session-report | Anthropic | official | same | `/plugin install session-report@claude-plugins-official` (unverified form) | Solid basis (reads local transcripts only; no hooks/MCP) |
| gradle/gradle-skills | Gradle, Inc. / Apache-2.0 | 84 stars | 2026-11-05 | `/plugin marketplace add gradle/gradle-skills` | Trial only |
| rnett/gradle-mcp | rnett / Apache-2.0 | 70 stars | 2026-12-01 | see repo README (Maven Central artifact) | Trial only |
| embeddedt/mcdev-mcp | embeddedt / OSL-3.0 | 6 stars | 2026-11-30 | build `./gradlew shadowJar`, run as local MCP | Trial only (read code first) |
| code-review, pr-review-toolkit, code-simplifier, commit-commands | Anthropic | official | - | marketplace | No (overlap Superpowers, built-in skills, project commit rules) |
| security-guidance, claude-security | Anthropic | official | - | marketplace | No for now (hooks, extra model calls, web-oriented) |
| serena, mc-developing-mcp, modlens-mcp, minecraft-mcp (Inventivetalent), minecraft-mod-mcp (langyo) | various | low | - | - | No (see section 3) |
