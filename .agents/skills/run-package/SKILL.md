---
name: run-package
description: Run or plan one Project Nublar work package. Use when the lead says "run <package>" or "plan <package>".
---

# Run a package

Use superpowers:subagent-driven-development. These rules add to it. The lead's standing rules win over this file.

## Controller session
- The controller is the session that runs the package. It runs on Opus 5.6. The controller reads its whole history again on every step.
- First step, before any other read: if this session is not on Opus 5.6, do not run or plan the package here. Start a fresh session with `start_session` (`initiation` "user_asked", `model` `claude-opus-5-6`, `effort` `high`). Its title names the package and the action. Its brief holds the lead's words, the package name and the path of this file. Then stop, with one line that links the new session.
- Before that `start_session`: read this session's own effort (`get_session` "self"). The app gives a new session an effort only at or below the starter's own. It drops a higher one with no error, and the new session then runs on medium (seen 2026-12-03 and 2026-12-04). If the own effort is below `high`, first call `set_session_effort` ("self", `high`), then start the session.
- After that `start_session`: read the new session's effort with `get_session`. If it is not `high`: call `stop_session` at once, then `set_session_effort` (`high`), then send the brief again with `send_message`. No turn of a controller runs below `high`.
- The controller works inside the package worktree, and the app must know that it does. The app refuses every write into a worktree under `.claude/worktrees/` that the session has not entered, for the controller and for its subagents (seen 2026-12-04 on F1.4). A worktree made with `git worktree add` alone does not count. Before the first dispatch: enter the package worktree with `EnterWorktree`. Subagents then start inside it. Never tell a subagent to switch worktrees: it has no tool for that.
- A session cannot change its own model. Never ask the lead to pick one.
- If no tool can start a session, run the package here and name that in the decisions list.
- One package for each controller session. The controller reads its whole history again on every step, so a long session costs more on each step.
- Before a package starts, read this session's context size (`get_usage`, `context.tokensUsed`). Over 200,000 tokens: bring the ledger and the plan status up to date, then hand the package to a fresh Opus session as above.
- A session can start another session only on a turn that the lead's own message began. On a turn woken by an agent, a Codex exit or another session, never try a hand-off: the app refuses it (seen 2026-12-01).
- During a package there is no hand-off. The session compacts by itself at 600,000 tokens (`.claude/settings.json`), and compaction drops detail. So the ledger gets, as each arrives: the lead's instructions and rejections in the lead's words, each Codex session id with its task, each subagent id that may be resumed, and every ruling. After a compaction, read the ledger before the next dispatch.
- If no tool reports the context size, skip the check.

## Keep the controller's context small
Measured on the F1.1 controller of 2026-12-01 (about 340k tokens in one day).
- Read a long file by section (`sed -n`, `grep -n` then a range), never whole: the handoff, the ledger (its tail and the lines you need), the guide, this file. Whole-file reads cost about 23k tokens there.
- Never pull a broad listing to find one thing. Search for it instead (one `list_sessions` of 60 rows cost 9k tokens to find one session; a transcript search finds it).
- Filter command output to the lines you act on (`| tail -3`, `grep`, `wc -l`). Codex log tails, `git status` and file lists returned about 49k tokens over 101 calls.

## Agent types
- `nublar-builder`: every agent that edits the repo. Task builders, fix rounds, the plan writer, suite runners.
- `nublar-reviewer`: every agent that reads and judges and does not edit. Per-task reviews, re-reviews, the final branch review, test reviews, screenshot judges, spec scans.
- `general-purpose`: only an agent that needs another tool, such as edits to the claude.ai plan pages or art renders.
- Name the type as `subagent_type` on every dispatch. The two lean types start with about 31,000 and 19,000 tokens of context. `general-purpose` starts with about 75,000, and an agent reads its start context again on every step (measured 2026-11-30).
- The definitions are in `.claude/agents/`. A session loads them when it starts. If a type is not found, use `general-purpose` and name that in the decisions list.
- When a lean agent reports that it lacks a tool, add the tool to its definition file and name that in the decisions list.

## Models and efforts
- Name the model and the effort on every dispatch. Never leave either to the session default, and never ask the lead to set one.
- "Opus" in this file is Opus 5.6 and "Sonnet" is Sonnet 5.6 (lanes updated 2026-12-21). Both start on medium when no effort is named, so name it every time.
- Fable and Sonnet: effort high.
- Builder effort follows the kind of work. The task plan tags each task with one of these:
  - xhigh: a task that touches game or loader classes, save data, networking or threading.
  - high: every other feature task.
  - medium: a routine task (recipes, language lines, generated data, docs).
- A Codex builder runs at the tag. An Opus builder runs a task tagged xhigh on xhigh, and a task tagged high or medium on medium: Opus 5.6 scores 56% on FrontierCode 2.0 at medium and 57.6% at xhigh (Anthropic, 2026-12-21). Check this on the first package: if its Opus tasks tagged high need more than one fix round on average, build them on high again and name that in the decisions list.
- A task with no tag runs on xhigh. A Codex builder gets the tag as its `--effort`, also on a resume (the ledgers of 2026-12-11 showed Astra on high for xhigh tasks).
- First review of a task, by either vendor: the task's tag, and never below high.
- Re-review of a fix round: medium. High when the task is tagged xhigh.
- Docs and plan-page sync: medium. Every other Opus dispatch: high, unless a line here names another effort.
- Codex: every run starts through the launcher, never through a bare `codex exec`: `python tools/codex-launch/codex_launch.py --model <model> --effort <effort> --name <name> --prompt-file <file>` (add `--resume <session id>` for a fix round). Every run has web search, and the repository's `.codex/config.toml` runs Codex with `sandbox_mode = "danger-full-access"`: the same file and network access as the Claude agents (lead, 2026-12-11). Wherever this file says `codex exec` or `codex exec resume`, it means this launcher with that line's model and effort. Where a line names none: `gpt-6.3-astra`, effort high.
  - The launcher refuses a start with no model or no effort. It reads the `model:` and `reasoning effort:` lines of the Codex log, and it kills and restarts a run that began on another model or effort. A resume needs both flags too: `codex exec resume` takes the config default, not the model the session began on (seen 2026-12-04, a Terra check resumed on Astra).
  - It prints the session id and the log path, and exits while Codex runs. The final message is `<log dir>/<name>.last.md`.
  - `--audio <file>` (repeatable; wav or ogg) attaches sound files. Only `gpt-6.3-astra` takes audio, and the launcher refuses other models. The run goes through `codex app-server`, so it has no web search. Astra says what it hears: the kind of sound, its parts and their order. In the 2026-12-11 test it heard a tone an octave high and parts up to 0.75 s off, so lengths, pitch and loudness come from ffmpeg measurements. Choosing a sound stays the lead's, by ear.
- A run or subagent found on the wrong model or effort is stopped and started again at once, in the same turn. Never let it finish and report it.
- Agent playtest roles are picked by published strengths (research of 2026-11-30), not by vendor. See "Agent playtest".
- On the first package, read /tasks once and confirm each subagent shows the effort named here.
- Use only the Claude and ChatGPT subscriptions. Never use an API key or paid credits.

## Start
- Read only this package's section of docs/plan/engineering-backlog.md and of the feature specs.
- Sonnet runs the full suite on the starting commit and files what already fails.

## Plan
- Fable writes the task plan, effort high (lead, 2026-12-21). It tags every task with its builder effort (xhigh, high or medium) by the rule in "Models and efforts". A task that ports old code (from the 1.12 repo, or to a new Minecraft version) is marked as a port task.
- `codex exec` (GPT-6.3 Astra, effort high) reviews the plan before the lead sees it. Its brief says: read and report, edit nothing. Fixes go back to Fable.
- Every task plan has a "Performance and size" part: what the package adds to a frame, to a server tick and to the jars, the limit of each, and the test that measures it. The review sends back a plan without it.
- Stop once for the lead's go. For "plan <package>", stop here.

## Build each task
- Lane 1 package: an Opus subagent builds it.
- Lane 2 package: run `codex exec "<implementer prompt>"` as a background command and wait for it to exit. Its last message is the implementer's report.
- Port tasks, in both lanes: `codex exec` (GPT-6.3 Astra) builds them, at the task's tag (it led Opus 5.5 89.6% to 80.5% on code migration, research of 2026-12-11; no figure for Opus 5.6 is published yet).
- A Codex brief holds only three blocks: `## Ask (verbatim)` (the task text from the plan, the lead's message or the review findings, word for word), `## Deliverables` (`- ` items) and an optional `## Files` (bare paths, each `- \`<path>\``). No other line or sentence: the launcher refuses anything else (exit 3), prints the blocks on start, and appends this fixed line itself (lead, 2026-12-12): "Do only what this task names. Read any file and run read-only commands freely. Before any edit, new file, command with side effects or download that the task does not name, stop and report NEEDS_CONTEXT." (The older line also stopped reads: on 2026-12-11 Astra stopped before reading AGENTS.md.) OpenAI reports that GPT-6.3 Astra goes past what was asked more often than 6.2.
- Before every `codex` command, set `TEMP` and `TMP` to a small folder outside `AppData\Local\Temp` (on the lead's PC: `%USERPROFILE%\.cache\codex-tmp`), and set `JAVA_HOME` to the JDK 25 root. With a large Temp folder the Codex sandbox setup stalls and no command starts.
- Codex runs with no sandbox (`danger-full-access`), so it compiles with Gradle as the Claude agents do. If a config sets `workspace-write` again, Codex compiles only with `[windows] sandbox = "unelevated"` and `~/.gradle` as a writable root.
- Routine tasks, tagged medium (recipes, language lines, generated data, docs): `codex exec -m gpt-6.2-sol`, effort medium, in both lanes. Opus on medium builds one only as the fallback. Sonnet never writes a task: it researches and runs suites.
- Before writing against a game or loader class, look it up through the minecraft-modding MCP server. Its answers are hints: compile after every task.
- Agent gate, both lanes: after every builder report and every `codex exec` or `codex exec resume` exit, run `python tools/agent-gate/hook.py check --dir <the builder's folder>`. It first runs the formatter (`spotlessApply`), because the Codex sandbox cannot, then compiles and runs the unit tests when Java changed. The formatted files go into the task's commit. A failure goes back to the builder like a review finding, and does not count as a review. A Claude builder also meets this gate when it reports.
- The other vendor reviews every task tagged high or xhigh: a task Opus built goes to `codex exec` (GPT-6.3 Astra), whose brief says read and report, edit nothing; a task Codex built (Astra or Sol) goes to a fresh Opus subagent. Every task review also checks for edits outside the task's file list.
- A routine task (tagged medium) gets no task review. The agent gate and the final reviews cover it. The orchestrator compares `git diff --name-only` with the task's file list and sends any file outside it back to the builder.
- Fixes go back to the builder. For Codex: `codex exec resume <session id> "<findings>"`. The id is the `session id:` line at the top of that task's Codex log. Never use `--last` while two Codex tasks run: it resumes the newest session of any worktree.
- Small tasks of the same shape (the same edit across several files) go to one builder in one dispatch and get one review, as Superpowers' `references/batching.md` says. A task that needs its own judgment, tests or review keeps its own dispatch.
- Five fix rounds at most. If real breakage is still open, one Fable run (effort high) diagnoses it, because it is another model than the ones that failed. Then record a ruling in the ledger and go on.

## Art and side work
- Art briefs follow `.claude/rules/art-assets.md`: first find the lead's earlier picks for the row (ledger, trial folders, transcripts) and build a pick instead of redrawing; brief Codex with the nearest real sprites as the design base, to build from their design language; the style guide is the pass/fail check list for the maker and a fresh Opus judge. No art with a failed check goes to the lead or into a commit.
- Art: for an agent-made art row, put what there is to look at in one folder: client GameTest screenshots (see "Agent playtest"), and still frames of the clip previews, cut with ffmpeg once the lead has agreed to it. A fresh Opus subagent looks at them. Its notes join the one fix pass. With nothing to look at, send the row to the lead's check in game. Motion and sound are the lead's to check.
- Before a model looks at a sprite: `python tools/art-check/sprite_sheet.py <out.png> <sprite.png>=<reference.png> ...` draws each sprite enlarged beside its source or its approved look, with measured facts under it. The model looks at the sheet, never at a bare 16 x 16 file.
- Every art look and every judge answers the written checks with pass or fail and names the place in the picture. It gives no opinion on style. A look that meets its written checks but seems weak is a note for the lead's in-game list, never a fix round.
- Mock-ups and concept pictures for a decision: `codex exec` (Astra) draws them by code from the mod's real art files, by the "Concept renders" rules in `CLAUDE.md`, and delivers one HTML file with the pictures embedded. A fresh Opus on high looks at the result before the lead sees it. Opus draws one only as the fallback.
- Side work: while waiting for the lead, give an Opus subagent the next item of the side list on its own branch. A fresh Opus reviews it. Add it to the next decisions list.
- Milestone: before a milestone gate, an Opus subagent scans the specs, the backlog and the Art list for lines that disagree, and adds them to the decisions list.
- Milestone: then run "Agent playtest" on the exit gate's lines before the tester plays the gate.

## Verify
- Sonnet: both loaders, unit tests, GameTests, the dedicated server, and every client GameTest (on a hidden desktop, see "Agent playtest" → Run).

## Performance and size
The lead's standing order (2026-12-25): optimization is a key part of every package, and the lead never has to ask for a performance test or find a bloated jar. Tools hold these limits, not memory. Never go round one of them.
- The limits: 100 fps or more at 2560 x 1440, 20 server ticks in a second and next to no lag, in a flat and in a regular world.
- The jars: the build writes them small and stops above `max_jar_mb_<loader>` in `gradle.properties`. Each jar build logs the size of code, skins, sounds, animations and the rest. At hand back, name both sizes and what grew since the last build. When the limit stops a build, take out waste first. Never cut quality, content or a feature for it. Raise the limit only with the reason in the commit message, and tell the lead.
- The round: after the merge of the packages of a test build, on the exact commit of the jars, one client round of `CrowdFlatWorldClientGameTest`, `CrowdRegularWorldClientGameTest`, `HerdTravelCostClientGameTest` and `VehiclePerformanceClientGameTest`, with `NUBLAR_REGULAR` set. These tests are opt-in: a round that does not name them measures nothing. Numbers of the single packages do not count for the merged build. A package that adds something heavy to draw or to tick adds its own scene to the round and to `TESTS` in the gate.
- The gate: `python tools/perf-gate/perf_gate.py record <version> <client log>`, then commit `docs/performance/<version>.json`. `tools/discord/post.py build` sends no jar without a record that passes, and a shipped file that changes after the round makes the record void. The same check holds for a jar that goes to the lead in chat.
- A miss is a fault to fix before the build goes out. Only the lead can take one: ask with the number, the cause and what is possible, and write their words into the record.

## Final reviews
- Run `codex review --base <base branch>` as a background command.
- A fresh Opus that built nothing in the package reviews the whole branch, effort xhigh.
- Put both lists into one fix pass. A finding counts only if it names an unmet acceptance line or real breakage.

## Agent playtest
Agents play first, so the lead's time in game goes to what only a person can judge. Run it once for each shared test build and once before each milestone gate, not for each package or task.
- Keep it small (lead, 2026-12-17: "you don't need to run an in-game test for every single task. Like genuinely be sensible"):
  - No client run during a build, for a task, for a fix or to confirm a tool. Compile, unit tests and server GameTests prove those.
  - A package hands its in-game lines to the shared round. The round joins the lines of all its packages in one client run.
  - A line gets a client GameTest only when a fault would show on the screen and no unit test or server GameTest can catch it. Join lines that one scene can show. Aim for 5 scenes or fewer for a package.
  - After fixes, run only the scenes that failed, once. What is still open goes to the lead's in-game list.
- Lines: every acceptance line or gate line that says "in game", "the lead checks" or "a tester", plus every agent-made art row.
- Write: one Fabric client GameTest per scene, in `fabric/src/main/java/net/dumbcode/projectnublar/clientgametest/`, named for the scene, listed under `fabric-client-gametest` in `fabric.mod.json`. `VelociraptorClientGameTest` is the pattern.
  - Each test checks the game state in code (counts, values, block states) and saves screenshots. Its Javadoc says, per screenshot, what a correct picture shows.
  - The writer is the model that did not build the package, so the test does not share the builder's blind spots. Lane 1 (Opus built): `codex exec` (GPT-6.3 Astra), effort high. Lane 2 (Astra built): Opus, effort high.
  - The tests stay in the repo as a regression suite. Never delete one to make a run pass.
- Review the tests: a fresh Opus that did not write them, effort high. It checks that each test fails when its feature is broken, and that no test passes on nothing (a spawn that never happened, a screenshot of an empty sky). Fixes go back to the writer.
- Who: Codex runs the shared round (lead, 2026-12-18: "Let Codex run it"). One `codex exec` run (GPT-6.3 Astra, effort high) starts the scenes, collects the screenshots and sorts the failures. The session that started the packages starts this Codex run and gives the result to the lead. Codex never uses computer use and never starts a client another way than under Run.
- Run: Codex runs the client GameTests on a hidden Windows desktop in a window station of its own (a desktop in the lead's station locked their real cursor, 2026-12-17; never start a client another way). The launcher stops the run when the lead's real cursor gets limited (exit 92): never start it again after that, tell the lead. It also stops a run over 90 minutes (exit 93). Run it as a background command, one run at a time, so the game window never shows or takes focus: set `NUBLAR_DIR` to the repo or worktree folder, then `python tools/client-gametest/run_on_hidden_desktop.py <any folder> <log file> <absolute path of tools/client-gametest/run_client_gametest.cmd>`. The script runs `gradlew :fabric:runClientGameTest --offline --no-daemon`; `--no-daemon` matters, because a running Gradle daemon lives on the visible desktop. Never run `:fabric:runClientGameTest` directly on the lead's desktop. Copy `fabric/build/run/clientGameTest/screenshots/` to `build/playtest/<package>/round-<n>/`, because the next run deletes the run folder.
- Judge: two separate Terra runs look at every screenshot against its expectation, one call per round each: `codex exec -m gpt-6.1-terra -c model_reasoning_effort="high" -i <each png>`. Start each run fresh with the same prompt; neither run sees the other's verdicts. No Fable judge: it costs far more and found fewer faults (F1.4b round 3, 7 known faults: Fable 2, Terra 5 and 7; lead, 2026-12-11).
  - Each run names the part of the picture that it judged. A picture passes only when both runs pass it. A split goes to the lead's list as "judges disagree".
  - The writer never judges its own tests.
- Golden pictures: a picture of a GUI screen or of a still block scene that both judges passed becomes a template in the test's resources. From then on the test compares by code with `assertScreenshotEquals` (`TestScreenshotComparisonOptions`, one `withRegion` for each screen part), and a picture that matches its template goes to no judge. A scene with a moving animal or particles keeps the judges. A failed comparison goes to the judges with the template beside it.
- Fix: Codex sorts each failed test and failed picture, and the orchestrator checks the sorting. A game fault goes to the builder, as in "Build each task". A test fault (wrong setup, wrong framing, a check that tests nothing) goes back to the writer. When all fixes are in, Codex reruns only the failed scenes, once. What still fails goes to the lead's list.
- Hand to the lead: the in-game list holds only
  - what agents cannot judge: motion, sound, feel and balance, the NeoForge client. Never a multiplayer check or a two-player check, also when a task plan lists one (lead, 2026-12-01);
  - judge splits, and lines that still fail after the one rerun (say "agent test not ready" when the test is at fault).
  - Each line names the agent result and the screenshot folder.
- Limits: client GameTests run on Fabric only. The game window never shows on the lead's screen and never takes focus (hidden desktop, see Run), and the test never uses the lead's mouse, keyboard or screen. Never start the lead's own playtest client (`runClient`) without the lead's go, and never use computer use for a playtest.

## Hand back
- One decisions list for the lead, one decision per line. Never push or merge.
- In the ledger, write for each task: its effort tag, its builder and reviewer models, the result of its first agent gate (pass or fail), its fix rounds, its count of accepted findings and which review found each (task review, `codex review`, final review, agent playtest), and the commit of the rules it ran under. These numbers show whether a lower effort costs more fix rounds and which review layer finds what.
- Run `python tools/agent-usage/session_usage.py` and put its output at the end of the decisions list. It shows where the session's tokens went and how much of the Codex allowance is used.

## Discord updates
The lead's standing order (2026-12-07): the team follows the work in a Discord channel. The controller posts there with `python tools/discord/post.py <kind>`, without asking. Run the script from the main checkout, because a package branch can lack it. `--help` shows the calls.
- `start`: when the build begins, after the lead's go. The package's goals as in-game effects, 3 to 6 bullets.
- `pictures`: agent playtest screenshots that both judges passed, and mock-ups or renders (animation, VFX, GUI) when they go to the lead. One caption line for each picture. Pick the 10 or fewer that show the most. For an HTML page, attach the file or give its link with `--url`. A claude.ai page is private until the lead shares it, so attach the file or a picture of the page as well.
- `done`: at hand back. What a player can now do, the tasks in short groups, the test results, and what still waits for the lead's check in game. Say "built, waits for the in-game check" until the lead accepts the package.
- `checklist`: the playtest checklist in the post, one line for each check. Attach the full file if it is longer.
- `build`: the jars, after the gate of "Performance and size", with the version, what is new, and which loader testers may use. If Discord refuses a jar for its size, tell the lead. Never upload it to another host.
- `progress`: after each plan status update that reaches the main checkout. The script counts the numbers and stays silent when they did not change.
- Write for testers: short, in-game effect first, no session ids, local paths, model names or token counts. Post each event once. Only the controller posts, never a subagent or Codex, so that nothing arrives twice.
- Exit code 1 means that the post or a file did not arrive. Name it in the decisions list and go on: a failed post never stops a package.
- The webhook URL is a secret in `~/.project-nublar/discord-webhook.txt`. Never print it, commit it or put it in a brief.

## When a call fails or a model hits its limit
- Fable: use Opus on max. Opus: Fable (effort high) does the final review, and `codex exec` does the rest. Astra: use Opus. Sol: use Opus. Terra: two GPT-6.3 Astra runs judge; if Codex is out, Opus judges alone, and every picture line also goes to the lead.
- If both subscriptions are out, stop and say so in the decisions list. Never switch to an API key or paid credits.
- Name the fallback in the decisions list.

## Claude 2, the second Claude account
- The lead has two Claude Ultra accounts (2026-12-21). Claude 1 is the desktop app. Claude 2 is the CLI, started with `claude2`. A session is Claude 2 when the environment variable `CLAUDE_CONFIG_DIR` ends in `.claude-2`. Every other session is Claude 1, and only the bullets that name Claude 1 are for it.
- Priority, not a fixed split (lead, 2026-12-17). Claude 2 takes the XL packages of lane 1 first. Claude 1 takes lane 2, the S, M and L packages and the playtest-fix packages first. F2.4 is for Claude 2 (lead, 2026-12-23). When one account is busy, the other may take the next package that is ready.
- The lead starts each Claude 2 session by hand. No session starts, messages or steers a session of the other account. Only files in the repository pass between them: the task plan, the hand-back and the findings file.
- Claude 2 never runs Codex: no launcher, no `codex exec`, no `codex review`. Where this file gives a step to Codex, Claude 2 does this:
  - Plan: Claude 1 has the task plan written and reviewed, and gets the lead's go. Claude 2 starts at "Build each task". With no approved task plan in `docs/superpowers/plans/`, stop and tell the lead.
  - Port tasks and tasks tagged medium: Opus builds them, by the Opus rule in "Models and efforts".
  - Task reviews: a fresh Opus `nublar-reviewer` that did not build the task.
  - Verify: both loaders, unit tests, server GameTests and the dedicated server.
  - Final reviews: only the fresh Opus review of the whole branch.
  - Client GameTests: Claude 2 writes and runs the scenes of its own package (lead, 2026-12-23; first done on F2.1A). It runs them on its Linux machine through `tools/client-gametest/run_on_xvfb.sh <TestName,...>`, with `ALSOFT_DRIVERS=null` when there is no sound device. An Opus that did not build the task writes the scenes, and fresh Opus agents judge the pictures. On the lead's Windows PC the rule under "Agent playtest" stays: only Codex starts a client, only through `run_on_hidden_desktop.py`.
  - Mock-ups, art renders, agent-made sprites and the look at agent-made art: not on Claude 2. Name each open one in the hand-back, and Claude 1 does it.
  - Opus out: Fable, effort high. Both out: stop and tell the lead.
- Claude 2 has none of Claude 1's memories. The lead's rules reach it through `CLAUDE.md`, `AGENTS.md`, `.claude/rules/`, this file and the task plan. When Claude 1 plans a package for Claude 2, it puts every standing rule that the package needs into the plan's Global constraints.
- After the hand-back of a Claude 2 package, the lead tells Claude 1. Claude 1 runs `codex review --base <base branch>` and one second review by Astra (effort high) of the tasks tagged xhigh, whose first review Opus did at their tag. Client GameTest scenes that Claude 2 left open, Claude 1 writes through Codex. It puts the accepted findings into `docs/superpowers/handoffs/<date>-<package>-codex-findings.md` on the package branch. The lead then tells Claude 2, which fixes them in one pass. A fresh Opus on Claude 2 re-reviews that pass, effort high. The package merges after that, on the lead's go.
- Game faults of the shared in-game round: when the package is not merged yet, they go into the same findings file. When it is merged, an Opus builder on Claude 1 fixes them.
- First session on Claude 2: check that `superpowers:subagent-driven-development` is in the skill list. If it is not, stop and tell the lead to run `/plugin install superpowers@claude-plugins-official`.
- Both accounts share one PC. Each package has its own worktree. Before a full build or a GameTest run, look for a Java process whose command line holds `runGameTest` or `runClientGameTest`, and wait for it to end (60 minutes at most, then tell the lead).
- Plan status: Claude 2 commits the same plan files as Claude 1. A claude.ai plan page that it cannot edit goes into the hand-back by name, and Claude 1 updates it.

## Lanes
- Lane 1, built by Opus: M0.B00, F1.10, F1.11, F1.4, F1.4b, F1.5, F1.6, F1.8, F1.12, F2.1, F2.2, F2.3, F2.4, F2.5, F2.6, F2.9, F2.10, F2.14 to F2.16, F2.19, F3.1 to F3.4, F4.3 to F4.6, BH.1
- Lane 2, built by Astra: F1.1, F1.3, F1.2, F1.9, F1.7, F1.14, F2.7, F2.8 and F2.11 to F2.13, F2.17, F2.18, F2.20, F2.21, F3.5 to F3.7, F4.1, F4.2, BH.3
