# Claude Code 2.1.x and Superpowers 7.x: native settings that cut token use or raise quality

Researched 2026-11-30. Sources are primary pages (code.claude.com docs, GitHub raw files) unless marked. WebFetch summarised each page with a small model, so quoted wording is the summary's; exact key names and values came from the page text. Items I could not confirm are marked UNCONFIRMED.

## 1. Switching off user-level plugins, MCP servers, skills and connectors from a project

### Takeaway
Most switches work from project `.claude/settings.json`: `enabledPlugins`, `disabledMcpjsonServers`, `disableClaudeAiConnectors`, `skillOverrides`, the skill-listing limits, `allowedMcpServers`/`deniedMcpServers`. Two do not: `syncClaudeAiSkills` and `syncClaudeAiPlugins` are ignored in the shared project file (honored in `.claude/settings.local.json`). Whether a project-level plugin or MCP disable removes the item from subagents is UNCONFIRMED; the sub-agents page says subagents inherit the main session's MCP tools, so a server that is off in the session should not reach them.

### Cited Findings
- `enabledPlugins`: any file, object `"plugin@marketplace": true|false`. Project settings override user settings. A managed `false` blocks install at every scope. Example in docs: `{"experimental-features@personal": false}`. Synced claude.ai plugins use `"<name>@synced": false`. — [Settings reference](https://code.claude.com/docs/en/settings-reference)
- `disabledMcpjsonServers`: any file, array of server names from `.mcp.json`. Applies from the checked-in project file. Beats `enabledMcpjsonServers` and `enableAllProjectMcpServers`. It names `.mcp.json` servers only; plugin-bundled and user-scope servers are not covered by this key (the page describes it as "reject specific servers from a project's .mcp.json"). — [Settings reference](https://code.claude.com/docs/en/settings-reference)
- `deniedMcpServers` / `allowedMcpServers`: any file, arrays of `{serverName}`, `{serverCommand}` or `{serverUrl}`. Entries merge across files. `deniedMcpServers` blocks matching servers "wherever they're defined" (except in-process sdk servers) and beats the allow list. Works from project settings. This is the key for user-level MCP servers (Vercel, Blockbench, SpriteCook) that are not in `.mcp.json`. — [Settings reference](https://code.claude.com/docs/en/settings-reference)
- `disableClaudeAiConnectors`: boolean, any file, default `false`. `true` stops fetching/connecting claude.ai connectors (Drive, Docs, Sheets, Calendar). A `true` in any file wins; a project `false` cannot undo a user or managed `true`. `ENABLE_CLAUDEAI_MCP_SERVERS=false` does the same per session. `--mcp-config` servers are unaffected. — [Settings reference](https://code.claude.com/docs/en/settings-reference); [Env vars](https://code.claude.com/docs/en/env-vars)
- `skillOverrides`: any file, object skill name -> `"on"` | `"name-only"` | `"user-invocable-only"` | `"off"`. Does not apply to plugin skills. The `/skills` menu writes to `.claude/settings.local.json`. — [Settings reference](https://code.claude.com/docs/en/settings-reference)
- `skillListingBudgetFraction`: number >0 and <=1, default `0.01` (1% of the context window for the skill listing). Lower it to shrink the per-turn listing. `skillListingMaxDescChars`: positive integer, default `1536`, caps each skill's `description` + `when_to_use` in the listing. Both work from project settings. — [Settings reference](https://code.claude.com/docs/en/settings-reference)
- `syncClaudeAiSkills` / `syncClaudeAiPlugins`: only `false` has effect; scope user, local, managed or `--settings`; NOT honored from `.claude/settings.json`. `false` stops download and loading of the account's claude.ai skills (to `~/.claude/skills/synced/`) and plugins (v2.1.273+). — [Settings reference](https://code.claude.com/docs/en/settings-reference); [Settings page, exceptions table](https://code.claude.com/docs/en/settings)
- `claudeMdExcludes` (array of globs), `autoMemoryEnabled` (bool, default true), `includeGitInstructions` (bool, default true; false removes the built-in commit/PR instructions and the git status snapshot): all any-file, work from project settings. Env pairs: `CLAUDE_CODE_DISABLE_CLAUDE_MDS=1`, `CLAUDE_CODE_DISABLE_AUTO_MEMORY=1`, `CLAUDE_CODE_DISABLE_GIT_INSTRUCTIONS=1`. — [Settings reference](https://code.claude.com/docs/en/settings-reference); [Env vars](https://code.claude.com/docs/en/env-vars)
- `CLAUDE_CODE_DISABLE_BUNDLED_SKILLS=1` (same as setting `disableBundledSkills`) removes bundled skills and workflows; plugin skills and `.claude/skills/` stay. `CLAUDE_CODE_DISABLE_ATTACHMENTS=1` is ignored in project/local settings. — [Env vars](https://code.claude.com/docs/en/env-vars)
- MCP tool definitions are deferred by default: only tool names and server instructions enter context until a tool is used. "Run `/mcp` to see configured servers and disable any you're not actively using." — [Manage costs](https://code.claude.com/docs/en/costs)
- Subagents inherit the main conversation's MCP tools, narrowed by `tools`/`disallowedTools`; `disallowedTools: mcp__github` removes one server; `tools: mcp__github__*` allows one. Background subagents keep every MCP tool. `--strict-mcp-config`, `allowedMcpServers`, `deniedMcpServers` still apply to subagent servers. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Subagent `skills` field preloads content but does not restrict access: subagents can still call other project/user/plugin skills through the Skill tool unless `Skill` is removed from `tools` or listed in `disallowedTools`. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Plugin subagents load automatically when the plugin is enabled (scoped names such as `my-plugin:code-reviewer`). So an `enabledPlugins: false` entry also removes that plugin's agents. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Managed-only (cannot use): `strictKnownMarketplaces`, `strictPluginOnlyCustomization`. — [Settings reference](https://code.claude.com/docs/en/settings-reference)

### Inferences
- Minimal project `.claude/settings.json` for this repo: `enabledPlugins` false for vercel, spritecook, chrome-devtools-mcp, playwright, claude-video-vision, ui-ux-pro-max, agent-memory; `disableClaudeAiConnectors: true`; `deniedMcpServers` for Blockbench/computer-use/claude-in-chrome if not needed; `skillOverrides` "off" for non-plugin skills not needed (plugin skills cannot be overridden this way, so plugins must be turned off by `enabledPlugins`).
- Desktop-app connectors (the `mcp__ccd_*`, Drive, Docs entries) are claude.ai/host-provided; `disableClaudeAiConnectors` is the documented switch for claude.ai connectors. Whether it also removes host-injected `ccd_*` tools is UNCONFIRMED.

### Gaps
- No page I opened states in one sentence that a project-level `enabledPlugins: false` removes a user-level plugin's skills/MCP/agents from subagents. Test with `/context` in a subagent-launching session.
- `disabledMcpjsonServers` scope for plugin-provided MCP servers: not stated; use `deniedMcpServers` or `enabledPlugins` instead.

## 2. Custom agent frontmatter fields and known bugs

### Takeaway
Fields: name, description, tools, disallowedTools, model, permissionMode, maxTurns, autoCompactWindow, skills, mcpServers, hooks, memory, background, omitClaudeMd, effort, isolation, color, initialPrompt, experimental.cacheTtl. Unknown field names are silently ignored (exact camelCase required). The `effort` field has a cluster of open GitHub reports where it is ignored, depending on launch path; treat it as unverified and check in a log.

### Cited Findings
- Field table (verbatim names): `tools` (comma string or YAML list; inherits all if omitted), `disallowedTools` (applied first), `model` (`sonnet`|`opus`|`haiku`|`fable`|full ID|`inherit`; default parent's), `permissionMode`, `maxTurns`, `autoCompactWindow` (integer >=100000, v2.1.296+; write `200000`, not `200k`), `skills` (full content preloaded, first 32 distinct names), `mcpServers` (names share parent connection; inline definitions connect at start), `hooks`, `memory` (`user`|`project`|`local`), `background`, `omitClaudeMd` (true skips user/project/local CLAUDE.md, v2.1.271+), `effort` (`low|medium|high|xhigh|max`, model dependent), `isolation: worktree`, `color`, `initialPrompt`, `experimental: {cacheTtl: 5m|1h}`. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Plugin subagents ignore `hooks`, `mcpServers`, `permissionMode`. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- What a non-fork subagent starts with: its markdown body plus environment details (not the Claude Code system prompt), the task message, the full CLAUDE.md hierarchy unless Explore/Plan/web-fetch or `omitClaudeMd`, a git status snapshot (skipped by Explore and Plan), preloaded skills, and a sibling roster only if it has SendMessage. Not inherited: output style, auto memory, parent context. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Subagent `autoCompactWindow`: the subagent uses the lowest of the field, the model's context window and `CLAUDE_CODE_AUTO_COMPACT_WINDOW`. No effect when the whole session runs as that agent via `--agent` or the `agent` setting. Debug with `claude --debug` and search `invalid autoCompactWindow`. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Model order and effort: `CLAUDE_CODE_SUBAGENT_MODEL` is the default for subagents, agent-team teammates and workflow agents not assigned a model another way; a definition's `model` field (including `inherit`) or per-invocation model beats it; `CLAUDE_CODE_SUBAGENT_MODEL_FORCE` overrides that (see "run every subagent on one model"). Docs: "To pick a subagent's level, set `effort` in its definition"; a subagent's effort applies while it runs; `maxEffortLevel` still caps it. Default effort is `medium` for Fable 5.2, Opus 5.5, Sonnet 5.5, Haiku 5.5. — [Model config](https://code.claude.com/docs/en/model-config)
- Known bugs (issue mirrors, not the GitHub pages themselves; search snippet level, open status not verified): effort in subagent .md ignored on Agent-tool spawn, inherits global effort ([#64706 mirror](https://claudeissues.com/issue/64706-agent-tool-ignores-effort-frontmatter-in-subagent-md-files-inherits-global-effor)); ignored on the `--agent` session path in 2.1.283 ([#97829 mirror](https://claudeissues.com/issue/97829-bug-agent-frontmatter-effort-is-still-ignored-on-the-agent-session-path-2-1-283)); teammates ignore it on 2.1.220 ([#80569 mirror](https://claudeissues.com/issue/80569-bug-agent-team-teammates-ignore-effort-frontmatter-from-subagent-definitions)); a reverse report says honored on `claude -p --agent` but not on in-session spawn ([#82259 mirror](https://claudeissues.com/issue/82259-bug-claude-p-agent-ignores-the-agents-frontmatter-effort-hooks-report-session-de)); effort unobservable ([#85416 mirror](https://claudeissues.com/issue/85416-subagent-effort-level-is-unobservable-cannot-tell-whether-frontmatter-effort-app)). The official page documents the field, so the docs and the reports disagree.
- Nested subagents / forks: a fork inherits the whole conversation and shares the parent's prompt cache, so it costs less than a fresh subagent that needs the same context; fork mode is on by default from v2.1.302 (`CLAUDE_CODE_FORK_SUBAGENT=0` turns it off; `Agent(fork)` in `permissions.deny` stops forks). — [Sub-agents](https://code.claude.com/docs/en/sub-agents)

### Inferences
- The measured 19,000-31,000 start for lean agents versus 75,000 for general-purpose fits the doc: general-purpose has `tools: *`, so all tool and MCP listings enter. Adding `omitClaudeMd: true` to read-only agents (if they get the rules in the brief) drops the CLAUDE.md hierarchy; the user's global and project CLAUDE.md here are long, so this may save several thousand tokens per dispatch (not measured).
- Because `effort` may be ignored, the safest control is `CLAUDE_CODE_EFFORT_LEVEL` env or `maxEffortLevel`/`modelSettings` per model, with verification by transcript.

### Gaps
- Current open/closed state of the effort issues on github.com/anthropics/claude-code was not read (mirrors only).
- Whether the Superpowers controller's per-dispatch `effort` argument to the Agent tool exists: not found in the page; docs mention "unless its invocation overrides it".

## 3. Limiting tool output and context growth

### Takeaway
`bashOutputMaxChars` (4,000-128,000, default 30,000 inline) is the direct cap for Bash result size. Compaction is controlled by `autoCompactWindow`, `modelSettings.<model>.autoCompactWindow`, `autoCompactEnabled`, `idleCompaction`, plus env vars. Default for native-1M models (Fable, Sonnet 5+, Opus 4.7+) is about 967K, which matches the measured controller growth to 966K with no compaction.

### Cited Findings
- `bashOutputMaxChars`: any file, positive integer clamped 4000-128000, default unset = up to 30,000 chars inline, v2.1.261+. Output over the limit goes to a file; Claude gets a preview and the path. Overrides `BASH_MAX_OUTPUT_LENGTH` (default 30000, max 150000). — [Settings reference](https://code.claude.com/docs/en/settings-reference); [Env vars](https://code.claude.com/docs/en/env-vars)
- `autoCompactWindow`: any file, tokens >=100000 capped at the model window. `modelSettings.<model>.autoCompactWindow`: number >=100000 or `"auto"`, v2.1.288+; `/autocompact 200k` writes it per model. Precedence: `CLAUDE_CODE_AUTO_COMPACT_WINDOW` env beats `--autocompact` flag beats `/autocompact`/`autoCompactWindow`. Accepted forms: `200000`, `500k`, `1M`, bare 100-1000 = thousands. — [Model config](https://code.claude.com/docs/en/model-config); [Settings reference](https://code.claude.com/docs/en/settings-reference)
- Default thresholds: models with native 1M window (Fable, Sonnet 5+, Haiku 5.5, Opus 4.7+) "compact before the window fills, at about 967K tokens by default"; `CLAUDE_CODE_DISABLE_1M_CONTEXT=1` makes them compact at 200K. — [Model config](https://code.claude.com/docs/en/model-config)
- `CLAUDE_AUTOCOMPACT_PCT_OVERRIDE`: percent 1-100 of the window at which compaction triggers; can only lower the threshold. — [Env vars](https://code.claude.com/docs/en/env-vars)
- `autoCompactEnabled` (bool, default true; false also disables idle compaction), env `DISABLE_AUTO_COMPACT=1` overrides it. `idleCompaction` (bool, default true, v2.1.290+): compacts after about an hour idle when the cache TTL is one hour and context >= `CLAUDE_CODE_IDLE_COMPACT_MIN_TOKENS` (default 200,000, floor 100,000). — [Settings reference](https://code.claude.com/docs/en/settings-reference); [Env vars](https://code.claude.com/docs/en/env-vars)
- `maxEffortLevel` (v2.1.267+): `low|medium|high|xhigh|max`; `max` = no cap; lowest cap across scopes wins; caps `/effort`, `--effort`, env, skill/subagent frontmatter and the model default. Example from docs: `{"maxEffortLevel":"medium","modelSettings":{"claude-sonnet-4-6":{"maxEffortLevel":"max"}}}`. — [Settings reference](https://code.claude.com/docs/en/settings-reference)
- `modelSettings` (v2.1.251+): per-model `effortLevel`, `maxEffortLevel`, `autoCompactWindow`. Opus 5.5 and later ignore the top-level `effortLevel`; `CLAUDE_CODE_EFFORT_LEVEL` beats session pick, `--effort`, settings. — [Settings reference](https://code.claude.com/docs/en/settings-reference); [Model config](https://code.claude.com/docs/en/model-config)
- Thinking: cannot be turned off on Opus 5.5, Sonnet 5.5, Haiku 5.5 or Fable models, so effort level is the only lever on them; `MAX_THINKING_TOKENS` is ignored by adaptive models. — [Manage costs](https://code.claude.com/docs/en/costs)
- `CLAUDE_CODE_FILE_READ_MAX_OUTPUT_TOKENS`: overrides the file Read token limit; default 25,000 tokens (page frames it as a way to read larger files; lowering is not documented). — [Env vars](https://code.claude.com/docs/en/env-vars)
- `CLAUDE_CODE_DISABLE_BACKGROUND_TASKS=1` removes `run_in_background`; `CLAUDE_CODE_GOAL_CHECKIN_MINUTES=0` ends idle goal check-ins; `crossSessionInbound: "hold"` stops cross-session messages waking an idle session (each wake sends the full context). — [Env vars](https://code.claude.com/docs/en/env-vars); [Manage costs](https://code.claude.com/docs/en/costs)
- After compaction Claude Code re-reads up to five recently read/edited files (files over 5,000 tokens come back as path references) and re-injects invoked skill bodies capped at 5,000 tokens per skill and 25,000 total. — [Context window](https://code.claude.com/docs/en/context-window)
- Prompt cache: `/usage` shows a `Prompt cache (main)` line (requests, share of input from cache, misses, warm/cold, TTL) from v2.1.251; main conversation only, not subagents. `promptCacheTtl` / `subagentPromptCacheTtl` (`5m`|`1h`, v2.1.242+) and `DISABLE_PROMPT_CACHING*` exist. `subagentPromptCacheTtl: 1h` is already measured and rejected here. — [Manage costs](https://code.claude.com/docs/en/costs); [Settings reference](https://code.claude.com/docs/en/settings-reference)
- A `/compact` of a large context "is itself a large request"; `/clear` costs nothing. — [Manage costs](https://code.claude.com/docs/en/costs)

### Inferences
- For an orchestrating controller: `modelSettings.<opus id>.autoCompactWindow` of about 200000-300000 gives compaction well before 967K. Your existing 200k hand-off to a fresh session is equivalent; auto compaction is a fallback. Each compaction costs one large read at the current size, so a lower window means more but cheaper compactions.
- `bashOutputMaxChars` of about 8000-12000 in project settings cuts the Gradle-output share. It applies to subagents too if the setting is read from the same project file (subagents run in the same process and settings); not stated in docs, UNCONFIRMED. Truncated output is saved to a file with a path, so a failed Gradle run still keeps its full log.
- `maxEffortLevel: "high"` project-wide caps accidental `xhigh`/`max` in agents; effort cap applies to subagent frontmatter per the docs.

### Gaps
- `precomputeCompactionEnabled`: not found in the settings reference parts read (about 400K of 464K characters) or the model-config page. UNCONFIRMED that it exists.
- `MAX_MCP_OUTPUT_TOKENS` and `ENABLE_TOOL_SEARCH`: only the table rows were omitted by the fetch; not confirmed. `CLAUDE_CODE_SUBAGENT_MODEL_FORCE` is named in the model-config page but its page was not opened.
- Settings reference last 64K characters not read.

## 4. Hook patterns to trim tool output before the model reads it

### Takeaway
Anthropic documents two: PreToolUse `updatedInput` (rewrite the Bash command, official example appends `2>&1 | tail -n 100` for test runners) and PostToolUse `updatedToolOutput` (replace the result). The costs page gives the first as the official example for test output; the PostToolUse trim example below is an adaptation, not official.

### Cited Findings
- Official example: a PreToolUse hook with `matcher: "Bash"` runs a script that reads the JSON from stdin, and if the command matches `^(npm test|pytest|go test)( [^;&|<>`$#\\[:cntrl:]]*)?$` it returns `{"hookSpecificOutput":{"hookEventName":"PreToolUse","updatedInput":{...tool_input, "command":"<cmd> 2>&1 | tail -n 100"}}}`; otherwise `{}`. Verify with `/hooks` and `claude --debug-file ./claude-debug.txt` (look for `modified tool input keys`). Intro claim: a log-grep hook cuts "tens of thousands of tokens to hundreds". — [Manage costs](https://code.claude.com/docs/en/costs)
- `updatedInput` sits under `hookSpecificOutput`, replaces the whole input object (include unchanged fields), applies to any tool by name match, works with `allow` or `ask`, ignored with `defer`. Permission rules are evaluated against the returned input. If returned without `permissionDecision`, auto mode can deny the changed call. — [Hooks reference](https://code.claude.com/docs/en/hooks)
- `updatedToolOutput` under `hookSpecificOutput` (PostToolUse) replaces the tool result before Claude sees it; shape must match the tool's output; for built-in tools a mismatched value is ignored; for MCP tools `updatedMCPToolOutput` also exists but the page prefers `updatedToolOutput`. Only changes what Claude sees; telemetry records the original. Bash `tool_response` fields: `stdout`, `stderr`, `interrupted`, `isImage`. No version number given on the page. — [Hooks reference](https://code.claude.com/docs/en/hooks)
- PostToolUse fires on success; failed Bash calls go to PostToolUseFailure, which on the page only supports `additionalContext`, so failure output (a failing Gradle build) cannot be trimmed there. — [Hooks reference](https://code.claude.com/docs/en/hooks) (reading by the fetch summary; verify)
- `additionalContext` over 10,000 characters is written to a file; Claude gets the path and a 2,000-character preview. `PostToolBatch` can only add `additionalContext`. `SubagentStart` adds context only. — [Hooks reference](https://code.claude.com/docs/en/hooks)
- Hooks can be scoped to a subagent in its frontmatter (`hooks:` with PreToolUse matcher), e.g. the docs' read-only SQL validator. Plugin subagents ignore `hooks`. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Windows: write hook scripts in PowerShell and add `shell: powershell` to the hook entry. — [Sub-agents](https://code.claude.com/docs/en/sub-agents) (links to hooks#windows-powershell-tool)
- Monitor-run Bash commands: a `Bash` matcher ignores `allow`/`updatedInput`; use `Bash|Monitor`. — [Hooks reference](https://code.claude.com/docs/en/hooks)

### Inferences
- For Gradle: a PreToolUse hook on `Bash`/`PowerShell` matching `gradlew` can rewrite to add `--console=plain -q` and pipe to a tail/filter, saving a full log to a file first (for example `> build.log; tail -n 80`). This is the same pattern as the official example, adapted. The official regex only matches simple commands without `;&|`, so chained Gradle commands would pass through unchanged.
- The PowerShell tool is the main shell on this machine; a hook matcher must name it (tool names `Bash` and `PowerShell` are separate), UNCONFIRMED that one matcher covers both without listing both.

### Gaps
- The hooks page was read in two 100K windows (0-200K of 302K); the final 100K, including any SubagentStop and `updatedToolOutput` version note, was not read.

## 5. Anthropic's manage-costs guidance (numbers)

### Takeaway
The page's own numbers are modest; the actionable items are subagent delegation, model choice, hooks, MCP minimisation and effort levels.

### Cited Findings
- Average cost "around $13 per developer per active day and $150-250 per developer per month"; under $30 per active day for 90% of users. — [Manage costs](https://code.claude.com/docs/en/costs)
- Agent teams "use approximately 7x more tokens than standard sessions when teammates run in plan mode"; keep teams small, use Sonnet for teammates, keep spawn prompts focused, shut teammates down. Teams are off by default (`CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS=1`). — [Manage costs](https://code.claude.com/docs/en/costs)
- "Aim to keep CLAUDE.md under 200 lines"; move workflow detail into skills (loaded on demand). — [Manage costs](https://code.claude.com/docs/en/costs)
- Delegate verbose operations (tests, docs, logs) to subagents so only a summary returns; "The subagent's own requests still draw on your usage"; use a smaller model or run every subagent on one model. For simple subagent tasks `model: haiku`. — [Manage costs](https://code.claude.com/docs/en/costs)
- Long sessions: Claude Code sends the full conversation every request and re-reads it at the cached rate; each subagent and each dynamic-workflow agent sends its own requests on top; cache miss after a break longer than the cache lifetime reprocesses the full context. — [Manage costs](https://code.claude.com/docs/en/costs)
- Code intelligence (LSP) plugins "reduc[e] unnecessary file reads"; a single go-to-definition replaces a grep plus several reads. — [Manage costs](https://code.claude.com/docs/en/costs)
- `/context`: "live breakdown by category with optimization suggestions, including which CLAUDE.md and auto memory files loaded". Illustrative numbers on the context-window page: system prompt 4,200 tokens, MCP tool names 120, skill descriptions 450; subagent summary 420 tokens vs 9,890 in its own window. — [Context window](https://code.claude.com/docs/en/context-window)
- Fork subagents share the parent prompt cache. — [Sub-agents](https://code.claude.com/docs/en/sub-agents)
- Dynamic workflows have a cost section: [workflows#cost](https://code.claude.com/docs/en/workflows) (linked, not opened).

### Gaps
- Workflows cost section and `best-practices#keep-cost-and-context-down` not opened.

## 6. What /usage, /cost and /context report; non-interactive reading

### Takeaway
On a subscription, `/usage` shows plan bars plus an attribution breakdown by skills, subagents, plugins and individual MCP servers (percent of recent usage, 24 h or 7 d), and recommendations. The session block (token counts per model) is computed locally. Non-interactive access is UNCONFIRMED.

### Cited Findings
- Plan usage breakdown: "recent usage attributed to skills, subagents, plugins, and individual MCP servers, each shown as a percentage of the total"; an MCP server's share counts only requests that consumed one of its tool results (fixed in v2.1.222); `d`/`w` toggle 24 h/7 d; computed from local session history on this machine. Recommendations rows with share >=10%; `f` applies fixable ones (v2.1.305+); `/effort` rows run directly. — [Manage costs](https://code.claude.com/docs/en/costs)
- Session block prints `Usage by model` with input/output/cache read/cache write counts and `Estimated cost` at list price; resets on `/clear` (v2.1.211+). `Prompt cache (main)` line, v2.1.251+, main conversation only. Status line scripts can read the same data (`prompt_cache` object, cost fields). — [Manage costs](https://code.claude.com/docs/en/costs)
- `/insights` writes `~/.claude/usage-data/report.html` (up to 200 sessions per run). OpenTelemetry export gives per-user token and cost metrics near real time on every setup. — [Manage costs](https://code.claude.com/docs/en/costs)
- `/context` gives categories, not per skill/subagent/plugin in the text I could read. — [Context window](https://code.claude.com/docs/en/context-window)

### Inferences
- Reading it without the TUI: session JSONL transcripts under `~/.claude/projects/` already hold per-request usage (your own 2026-11-30 measurement used these); the status line JSON and OpenTelemetry are the documented machine-readable routes.

### Gaps
- `claude -p "/usage"` or SDK `get_context_usage` equivalents: not confirmed in any page opened. UNCONFIRMED.

## 7. Superpowers 7.x: cheaper dispatch

### Takeaway
Superpowers has no config file. Its levers are written into the skill: name a model on every dispatch, batch small same-shape tasks, one reviewer per task, scoped re-review, a five-round fix cap, briefs and review packages passed as files, and an opt-in nested mid-tier controller on Claude Code. Reviews are never skipped for trivial tasks in the skill text; batching is the substitute.

### Cited Findings
- README: no general config options; only telemetry opt-outs (`SUPERPOWERS_DISABLE_TELEMETRY`, `DISABLE_TELEMETRY`, `CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC`). `executing-plans` (inline, one final review) is called "cheapest"; subagent-driven-development is the most thorough. — [README](https://github.com/obra/superpowers)
- SDD skill, Model Selection: "least powerful model that can handle each role"; mechanical implementation = cheapest tier; integration/debugging = standard; design and final whole-branch review = most capable; scoped re-reviews of small fixes can use a cheap-to-mid tier; fix-loop rounds 4-5 escalate one tier; "Always name the model explicitly. An omitted model inherits the session's, which is often the most expensive"; cheapest models "often take two to three times as many turns on multi-step work"; if the plan has complete code, the cheapest tier can transcribe it. — [SDD SKILL.md](https://raw.githubusercontent.com/obra/superpowers/main/skills/subagent-driven-development/SKILL.md)
- SDD loop: task text goes in a brief file via `task-brief`; reviewer gets paths (brief, report, review package) not pasted diffs; do not re-run tests the implementer ran; implementers and reviewers must not spawn subagents; implementers are never run in parallel; fix rounds 1-3 resume the same implementer; per-plan ledger `progress.md` in a git-ignored workspace (`sdd-workspace` script) to survive compaction. — [SDD SKILL.md](https://raw.githubusercontent.com/obra/superpowers/main/skills/subagent-driven-development/SKILL.md)
- Batching reference: batch when the plan lists several small independent edits of the same kind (one-line fix, constant change, field added across files); one brief lists every file and its change; one subagent; review the diff as one unit. Do not batch tasks needing own judgment, tests or review surface. No numeric thresholds. — [batching.md](https://raw.githubusercontent.com/obra/superpowers/main/skills/subagent-driven-development/references/batching.md)
- Release notes: 6.0.0 (2026-06-16) one reviewer per task returning spec and quality verdicts plus one whole-branch review on the most capable model; every dispatch names a model; diffs/task text via files; maintainers' evals: "similar high-quality results roughly twice as fast" using almost 50% fewer tokens (their claim, harness-dependent). 6.2.0 five-round cap, scoped re-review, resume implementer. 6.3.0 small same-shape tasks batch into one dispatch ("sharply" cuts cost); Codex spawns pin model and reasoning effort. 6.4.1 (2026-09-18) controller can optionally run as a nested subagent on a mid-tier model, "about half as much" (opt-in, Claude Code); `executing-plans` as "Native" inline mode. 6.4.2 plans record decisions instead of full code ("about a quarter of the time and a third of the tokens", author's claim). 7.0.1 skills over 20,000 characters are re-attached after compaction; three long skills moved detail into `references/`. 7.0.2 (2026-11-03) helper scripts take `-C DIR`. — [RELEASE-NOTES.md](https://raw.githubusercontent.com/obra/superpowers/main/RELEASE-NOTES.md)
- Repo layout of the SDD skill: `SKILL.md`, `implementer-prompt.md`, `re-review-prompt.md`, `task-reviewer-prompt.md`, `references/`, `scripts/`. — [GitHub tree](https://github.com/obra/superpowers/tree/main/skills/subagent-driven-development)

### Inferences
- The project's custom agents (`nublar-builder`, `nublar-reviewer`) fit the "name the model and a short prompt" rule. The per-task reviewer already combines spec and quality (one reviewer), so no further merge is available.
- No Superpowers option skips review for trivial tasks; to cut review cost on trivial tasks, use batching in the plan (tag micro-tasks), or a cheaper re-review tier per the skill text.

### Gaps
- Other reference files (fix-loop, handling-reports, final-review, pre-flight) and the two prompt templates were not read. Last 20K characters of RELEASE-NOTES not read (older versions).

## 8. LSP plugins and `jdtls-lsp`

### Takeaway
Yes, official. Code intelligence plugins install from `claude-plugins-official`; the Java entry is `jdtls-lsp`, needs the `jdtls` binary on PATH and Java 17 or later (JDK).

### Cited Findings
- Table row: Java, plugin `jdtls-lsp`, binary `jdtls` from Eclipse JDT.LS. Install: `/plugin install jdtls-lsp@claude-plugins-official`; server starts the first time Claude edits a matching file; success shows `Found N new diagnostic issues in M files`; missing binary shows `Executable not found in $PATH: "<binary>"` in `/plugin` Errors tab. Works in terminal sessions, not cloud sessions. Gives diagnostics after edits and a read-only `LSP` tool for symbol lookup. — [Code intelligence plugins](https://code.claude.com/docs/en/plugins/code-intelligence)
- Plugin README: extension `.java`; "Java 17 or later (JDK, not just JRE)"; install `brew install jdtls` (macOS), AUR `yay -S jdtls` (Arch), otherwise download from Eclipse JDT.LS snapshots, extract, and create a wrapper script named `jdtls` on PATH. README names no explicit launch command (the fetch could not show `.lsp.json`). — [jdtls-lsp plugin](https://github.com/anthropics/claude-plugins-official/tree/main/plugins/jdtls-lsp)
- A language server with no plugin: write a plugin with `.lsp.json` (server command and extensions) and load it with `--plugin-dir`. Recommendation dialog can be disabled via `lspRecommendationDisabled` in `~/.claude.json`. — [Code intelligence plugins](https://code.claude.com/docs/en/plugins/code-intelligence)
- Costs page lists code-intelligence plugins as a token reducer. — [Manage costs](https://code.claude.com/docs/en/costs)

### Inferences
- Windows needs a `jdtls` launcher on PATH (a `.cmd`/`.bat` wrapper, or the Python launcher in the JDT.LS download); Windows support for the wrapper is not stated by the README, UNCONFIRMED. A Gradle multi-module Minecraft project with generated sources (NeoGradle/Loom) may give a slow or wrong JDT.LS import; the plugin troubleshooting page lists memory and false-positive diagnostics for monorepos (not opened).
- JDT.LS reports type errors after edits, which can replace some `gradlew compileJava` runs; effect on token use is not measured anywhere I found.

### Gaps
- No measured savings figure from Anthropic for LSP plugins.
- `.lsp.json` content for jdtls-lsp not retrieved.

## Quick reference: copy-ready candidates (all from the pages above)

Project `.claude/settings.json` (works at project scope per the settings reference):
```json
{
  "enabledPlugins": { "vercel@claude-plugins-official": false },
  "disableClaudeAiConnectors": true,
  "bashOutputMaxChars": 12000,
  "skillListingBudgetFraction": 0.005,
  "skillListingMaxDescChars": 300,
  "maxEffortLevel": "high",
  "includeGitInstructions": false
}
```
(Plugin ids are examples; run `/plugin` to get the real `name@marketplace` ids.) Per-model compaction: `"modelSettings": {"<opus model id>": {"autoCompactWindow": 250000}}`. User-only keys: `syncClaudeAiSkills: false`, `syncClaudeAiPlugins: false` (put in `~/.claude/settings.json` or `.claude/settings.local.json`). Agent frontmatter: `omitClaudeMd: true`, `autoCompactWindow: 200000`, `maxTurns`, `disallowedTools: Skill`, narrow `tools`.
