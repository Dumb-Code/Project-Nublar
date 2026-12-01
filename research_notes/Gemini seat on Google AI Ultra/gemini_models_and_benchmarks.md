# Gemini models in Google Antigravity and benchmarks vs Claude and GPT (as of 2026-12-01)

Method note: pages were opened with WebFetch (an extraction model summarised each page; numbers below are what it returned, not my own reading of raw HTML). Several "search results" are aggregator or blog pages and are marked. "Vendor" = Google's own claim. "Independent" = Artificial Analysis (AA), Vals, Zapier, Agent Arena, etc.

## 1. Exact model names, dates, roles, plan tiers, identifiers; Neon / Carbon / Argon / Hydrogen resolved

### Takeaway
All four names exist and are all real Gemini 4 models: Argon (30 Sep 2026), Carbon (10 Nov 2026 general release; restricted 28 Oct), Hydrogen (12 Nov), Neon (18 Nov). The 30 Nov researcher saw only Argon and Hydrogen because Argon is listed first and Neon/Carbon are newer or tier-gated; the Antigravity models page today lists Neon, Carbon, Hydrogen, Orchestrator, Argon. For AI Ultra (and Pro) the selectable Gemini models are Neon, Carbon, Hydrogen and the Orchestrator. Argon and the older Gemini 3.x Flash/Pro models are listed Enterprise-only on the docs page.

### Cited Findings
- Antigravity docs model table (fetched 2026-12-01): Gemini 4 Neon = Pro yes, Ultra yes, Enterprise yes, Free/Plus no. Gemini 4 Carbon = same. Gemini 4 Hydrogen = Free, Plus, Pro, Ultra, Enterprise all yes. Orchestrator = Pro/Ultra/Enterprise (Enterprise only Carbon High planner + Hydrogen High executor). Gemini 4 Argon, 3.8 Flash, 3.7 Flash, 3.6 Flash, 3.1 Pro = Enterprise only. Claude Sonnet 5.5 (Thinking) and Opus 5.5 (Thinking) = Pro (non-trial paid) / Ultra / Enterprise. Nano Banana 2 is used for images, not selectable. — [Antigravity models docs](https://antigravity.google/docs/models)
- Antigravity docs: Neon and Hydrogen offer an "Extra thinking" level that maps to `xhigh` in the Antigravity CLI; most other Gemini models offer Low/Medium/High. Example CLI id `gemini-4-neon-xhigh` (page says base is inferred). Orchestrator appears as `Orchestrator (Neon)` or `Orchestrator (Carbon)` in the CLI; Enterprise id `gemini-pro-orchestrator`. `agy models` lists every identifier available to an account. — [Antigravity models docs](https://antigravity.google/docs/models)
- Gemini API model IDs: `gemini-4-carbon` (strongest reasoning: complex software engineering, multimodal knowledge work, science, cyber defence), `gemini-4-neon` (frontier intelligence, fast end-to-end completion), `gemini-4-hydrogen` (everyday coding and agentic workflows), `gemini-4-argon` (efficient frontier reasoning). All four: 1M context, 64K default / 1M background-decode output, input text/image/audio/video/PDF. Also `gemini-3.8-flash`, `gemini-3.6-flash`, `gemini-3.1-pro-preview`, `antigravity-preview-09-2026` (agent model), etc. — [AI Studio models page](https://aistudio.google.com/docs/models)
- Argon: introduced 30 Sep 2026 (AA FAQ); Antigravity rollout 13 Oct 2026 to Pro and Ultra in desktop app and CLI per Google's blog. — [AA Argon](https://artificialanalysis.ai/models/gemini-4-argon); [Antigravity Argon post](https://antigravity.google/blog/gemini-4-argon-in-google-antigravity)
- Carbon: model card published 10 Nov 2026, "based on Gemini 4 Argon", role "frontier performance in long-horizon agentic workflows". AA lists release as 28 Oct 2026. A tracker says it was first limited to cyber defenders, then opened ~10 Nov. — [Carbon model card](https://deepmind.google/models/model-cards/gemini-4-carbon/); [AA Carbon](https://artificialanalysis.ai/models/gemini-4-carbon); [Let's Data Science (secondary)](https://letsdatascience.com/news/google-rolls-out-gemini-4-carbon-to-general-public-9b41bcb4)
- Hydrogen: published 12 Nov 2026, "speed and efficiency for everyday coding and agentic workflows", adapted from Carbon, four thinking levels. — [Hydrogen model card](https://deepmind.google/models/model-cards/gemini-4-hydrogen/); [AA Hydrogen](https://artificialanalysis.ai/models/gemini-4-hydrogen)
- Neon: published 18 Nov 2026, adapted from Carbon, "balancing depth and efficiency", knowledge cutoff March 2026, text/image/audio/video in. Four thinking levels Low/Medium/High/Extra High. $3/$15 per M tokens. In the Gemini app Neon replaces Argon as "Deeper analysis"; paid Pro/Ultra in Antigravity. — [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/); [9to5Google](https://9to5google.com/2026/11/18/gemini-4-neon/)
- Orchestrator: pairs a planner and executor (Neon or Carbon with Hydrogen), added 12 Nov per secondary report; rolling to Ultra. — [Let's Data Science (secondary)](https://letsdatascience.com/news/google-antigravity-adds-orchestrator-model-option-and-gemini-4f318e65). Google's own post "Gemini 4 Neon and Orchestrator now in Google Antigravity" URL guessed by me returned 404; not read.
- Pricing (API): Neon $3/$15; Hydrogen $1.50/$7.50; Carbon and Argon $2/$10 intro until 30 Nov then $4/$20 (AA now shows $4/$20). — [9to5Google](https://9to5google.com/2026/11/18/gemini-4-neon/); [AA Carbon](https://artificialanalysis.ai/models/gemini-4-carbon)

### Inferences
- The 30 Nov researcher likely saw an older or tier-limited page. The docs today list Neon/Carbon/Hydrogen. Neon and Carbon are Pro and Ultra; so "Carbon on AI Pro since 23 Nov" is consistent with the docs table (Pro yes) but I could not confirm the 23 Nov date.
- Argon's Oct 13 post says Pro/Ultra, but the docs table today says Enterprise-only: Argon appears to have been withdrawn from consumer tiers (unconfirmed reason).
- Seat-wise for Ultra: Neon (xhigh) is the main builder candidate; Carbon the hard-problem option; Hydrogen the cheap routine option.

### Gaps
- Plan quota/usage limits per model on Ultra not found.
- Exact CLI IDs for Carbon/Hydrogen not stated (use `agy models`).
- Whether Claude Opus 5.5 inside Antigravity counts against Google quota not checked.

## 2. Coding benchmarks per model, with Claude and GPT numbers

### Takeaway
Neon (xhigh) is roughly level with Fable 5.2/Astra on AA overall index (62 vs 62 at top effort) and, in the Antigravity CLI harness, tops AA's Coding Agent Index. On merge-ready code (FrontierCode 2.0) it trails Opus 5.5 and Fable and slightly beats Sol. No Java-specific or Aider-polyglot result was found for any Gemini 4 model.

### Cited Findings
**AA Intelligence Index (effort in brackets; AA pages fetched 2026-12-01, v5.0.2 where stated)**
- Neon: xhigh 62, high 60, medium 55, low 44. Time per task 22.9/15.5/8.4/3.8 min. Output tokens 283M/123M/62.9M/28.3M. Xhigh cost per index task $6.44. Verbosity rank #93/95. Model card cites 61 (v5.0.1). — [AA Neon](https://artificialanalysis.ai/models/gemini-4-neon); [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/)
- Carbon: high 60, medium 58, low 54 (no xhigh shown). $7.76 per task at high. Output 205M tokens at high. 35 min per task at high. — [AA Carbon](https://artificialanalysis.ai/models/gemini-4-carbon)
- Hydrogen: xhigh 54, high 51, medium 41, low 27. $3.16 per task at xhigh. Fast: 154-170 tok/s. — [AA Hydrogen](https://artificialanalysis.ai/models/gemini-4-hydrogen)
- Argon: high 51, medium 48; $7.06 per task at high. — [AA Argon](https://artificialanalysis.ai/models/gemini-4-argon)
- On file for others (given in brief, not re-verified by me): Fable 5.2 54/56/62/62/65, Opus 5.5 35/48/52/58/59, Astra 46/57/60/62/62, Sol 41/53/55/56/57.
- The brief's "44/55/60/61" for Neon matches AA low/medium/high and the model-card xhigh (61, v5.0.1); AA page now shows xhigh 62.
- AA Coding Index (model-level, separate from agent index): not shown on any Gemini 4 AA page fetched. Unconfirmed.

**Merge-ready code / agentic coding (Google's model card, Nov 2026; effort mostly xhigh, FrontierCode at high; competitor figures are mix of leaderboard and self-report)**
- Neon vs Opus 5.5 vs Sol: FrontierCode 2.0 46.2 / 47.3 / 43.8. Terminal-Bench 4.1 (cheating-adjusted) 65.2 / 65.8 / 61.5. CursorBench 4.1 65.4 / 58.1 / —. SWE-sweep provider harness 39.0 / 10.1 / 8.3; mini-SWE harness 12.8 / 3.6 / 11.6. — [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/)
- Brief's FrontierCode: Fable 50.2, Opus 47.3, Astra 44.2; so Neon 46.2 sits below Fable and Opus and above Astra and Sol (note Astra 44.2 vs Sol 43.8 across sources).
- Carbon card: SWE-sweep 9.6 (Astra 9.5, Opus 3.6, Fable 5.1 2.9); FrontierSWE 2 61.2 (Astra 65.5, Opus 62.3, Fable 5.1 56.3); Terminal-Bench 4.0 (AA) 65.2 (Astra 59.1, Opus 59.6, Fable 5.1 52.0). Fable 5.2 and Astra 6.2 not on this card. — [Carbon model card](https://deepmind.google/models/model-cards/gemini-4-carbon/)
- Hydrogen card: SWE-sweep 13.5 (Sonnet 5.5 3.1, Terra 5.8); Terminal-Bench 4.1 57.0 vs Sonnet 5.5 63.9 (brief: Sonnet 5.5 70.6 on Terminal-Bench 4.0; different version). — [Hydrogen model card](https://deepmind.google/models/model-cards/gemini-4-hydrogen/)
- SWE-sweep depends heavily on harness: 12.8% (mini-SWE) vs 39.0% (Antigravity sub-agent fan-out). — [Apidog summary](https://apidog.com/blog/gemini-4-neon-benchmarks/) (secondary)
- Other independent rows for Neon: Vals Index 70.9% (Opus 70.1, Sol 66.1); Agent Arena Index 1336 (#2). — [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/); [Apidog](https://apidog.com/blog/gemini-4-neon-benchmarks/)
- AutomationBench (Zapier, independent, API mode, 657 tasks): Neon 56.3% xhigh, 54.3 high, 53.3 medium, 49.6 low; Carbon 53.9 (high); Astra 52.4 (max); Fable 5.2 51.4 (max); Argon 51.3; Hydrogen 51.1; Sol 41.2. — [Zapier report](https://zapier.com/benchmarks/gemini-neon-4-report)

### Inferences
- For "merge-ready" code, Neon is a tier below Opus/Fable, near Astra/Sol. Opus 5.5 leads Neon on both FrontierCode and Terminal-Bench 4.1 by under a point on Terminal-Bench and 1.1 on FrontierCode, i.e. close.
- Medium effort gives most of the value: AA 55 vs 62 at xhigh, 2.7x less time.

### Gaps
- No SWE-bench Verified successor, Aider polyglot, LiveBench, or Java-specific results found for any Gemini 4 model.
- No FrontierCode numbers found for Carbon, Hydrogen or Argon from independent sources (not opened AA FrontierCode page).
- Large-codebase results: only Google's GraphWalks (long context) below.

## 3. Code review ability

### Takeaway
No benchmark found that scores any Gemini 4 model as a code reviewer. Qodo's page does not list Gemini 4, Opus 5.5 or Sonnet 5.5 in text; the brief's Qodo figures (Opus 56.8 F1, Sonnet 54.9) were not reproduced on the page I opened.

### Cited Findings
- Qodo benchmark: 100 merged PRs, 580 injected issues, 8 repos, 7 languages; vendor-run; page text has no per-model F1 (charts are images). — [Qodo benchmark](https://qodo.ai/ai-code-review-benchmark/); search snippet [same]
- Greptile's benchmark is vendor-run and was contradicted by an Augment re-run (45% vs 82%). Neither covers Gemini 4. — [DeepSource analysis](https://deepsource.com/blog/ai-code-review-benchmarks) (search snippet only, not opened)
- Neon on SWE-sweep and bug-fix tasks is not review evidence. One user log: 3 test suites 19/35 -> 35/35 after fixes. — [OrcaRouter](https://www.orcarouter.ai/blog/gemini-4-neon-antigravity-tool-calls) (single user, unaudited)

### Inferences
- Reviewer seats cannot be assigned to Gemini on evidence. Keep Opus/Fable reviewing; if Gemini is trialled as a second reviewer, run an own bake-off.

### Gaps
- No cross-vendor review study with Gemini 4. Qodo/Greptile Gemini 4 figures not found.

## 4. Vision and screen understanding

### Takeaway
Google's own cards show Gemini 4 ahead of Opus 5.5 on charts and slightly ahead of GPT-6.2 Sol on some tests. No ScreenSpot, Roboflow or Design2Code numbers and no Fable 5.2 vision numbers were found.

### Cited Findings (all vendor-reported on Google model cards)
- Neon vs Opus 5.5 vs Sol: Chartography 73.5 / 66.3 / 75.1 (Sol wins); MKA Climb WSR 56.5 / 53.0 / 52.7; LVBench (long video) 89.0 / 83.7 / 87.6. — [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/)
- Carbon vs Astra vs Opus 5.5 vs Fable 5.1: Chartography 72.5 / 71.0 / 66.3 / 46.2; Blueprint-Bench 2 58.6 / 49.7 / 51.2 / 41.9. — [Carbon model card](https://deepmind.google/models/model-cards/gemini-4-carbon/)
- Hydrogen vs Sonnet 5.5 vs GPT-6.1 Terra: Chartography 66.6 / 61.6 / 63.2; MKA 53.4 / 52.0 / 43.8. — [Hydrogen model card](https://deepmind.google/models/model-cards/gemini-4-hydrogen/)
- Brief claim "within 0.17 points of Fable on a vision test" for Neon: not found on any page opened. Unconfirmed.

### Gaps
- Fable 5.2 vision scores; any independent vision benchmark (Roboflow playground has Fable pages, not opened); UI/screenshot benchmarks.

## 5. Video and audio

### Takeaway
All four Gemini 4 models accept video and audio input (output text only). Fable 5.2 appears to be text+image only; GPT-6 Astra reported as no video. Neon has an LVBench score of 89.0.

### Cited Findings
- Gemini 4 input: text, image, audio, video, PDF; 1M context. — [AI Studio models](https://aistudio.google.com/docs/models); AA pages for Neon/Carbon/Hydrogen list "text, image, speech, video" input; AA lists Argon as text and image input only (conflicts with AI Studio page). — [AA Argon](https://artificialanalysis.ai/models/gemini-4-argon)
- Video length limits, frame sampling rate: not stated on Carbon model card ("Video limits: Not specified"); not found elsewhere.
- LVBench: Neon 89.0, Opus 5.5 83.7, Sol 87.6 (vendor). Hydrogen and Carbon cards list no video benchmark. — [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/)
- Claude Fable 5.2: text+image input, no video found in listings (secondary). — [Search results incl. youmind/techjacksolutions](https://youmind.com/models/claude-fable-5-2) (snippet only). GPT-6 Astra: Tom's Guide says OpenAI docs list video/audio input unsupported. — [Tom's Guide](https://www.tomsguide.com/ai/gemini-3-8-flash-has-one-major-advantage-over-gpt-6-astra-and-claude-fable-5-1) (snippet only). Sources conflict for earlier versions.

### Gaps
- Frame sampling, max duration, tokens-per-second for video: not found. Anthropic/OpenAI official modality pages not opened.

## 6. Agent-harness results

### Takeaway
On AA's Coding Agent Index v2.1, Antigravity CLI with Neon xhigh scores 59 (Google blog quotes 58.6, #1). I could not extract Claude Code/Codex rows from the chart-only leaderboard, so a head-to-head with Fable/Opus/Astra is unconfirmed.

### Cited Findings
- Antigravity CLI: Coding Agent Index 59 (median 40), best result with Gemini 4 Neon xhigh; $6.86 per task (median $1.12); 30.5 min per task (median 49). Index v2.1 = FrontierCode-AA 2.0 + Terminal-Bench 4.1 + SWE-Atlas-QnA-AA, equal weight. — [AA Antigravity CLI](https://artificialanalysis.ai/agents/coding-agents/antigravity-cli)
- Google blog (via 9to5Google): Coding Agent Index 58.6, #1. — [9to5Google](https://9to5google.com/2026/11/18/gemini-4-neon/)
- AA leaderboard page lists harnesses Codex, Claude Code, OpenCode, Pi, GitHub Copilot, etc., 67 models; values only in charts. — [AA coding agents](https://artificialanalysis.ai/agents/coding)
- Caveat: Terminal-Bench 4.1 for Neon was run by AA in the Antigravity CLI harness (version 1.5.9) so it is not a neutral model-only setup. — [Apidog](https://apidog.com/blog/gemini-4-neon-benchmarks/)
- Older index versions (v1.3) show Antigravity SDK with Gemini 3.7 Flash at 56 vs Codex GPT-5.6 Sol 67; not comparable to v2.1. — [AA SDK vs Codex](https://artificialanalysis.ai/agents/coding-agents/comparisons/antigravity-sdk-vs-codex) (snippet only)

### Gaps
- Claude Code + Fable 5.2 / Opus 5.5 and Codex + Astra rows on v2.1. Fetch the AA page in a real browser to read the chart.
- Agent Arena page (404 on my URL).

## 7. Known weaknesses in agent use

### Takeaway
I found no measured reports of tool-call errors, premature stopping, over-editing, ignored instruction files or hallucinated APIs for Gemini 4 models. Documented concerns are verbosity, latency and cost, plus older-Gemini tool-calling bugs that may not carry over.

### Cited Findings
- Verbosity: Neon rank #93/95 (283M output tokens vs 65.8M median); speed rank #79/95; Carbon rank #93/95 on performance. Time to first answer token at xhigh 66 s. — [AA Neon](https://artificialanalysis.ai/models/gemini-4-neon); [AA Carbon](https://artificialanalysis.ai/models/gemini-4-carbon)
- Single-user Antigravity log (762 tool calls, 13 sessions, xhigh, unaudited): an unrequested autopilot feature added; outdated facts in one app; one server-side failure; no over-editing or early-stop measurement. — [OrcaRouter](https://www.orcarouter.ai/blog/gemini-4-neon-antigravity-tool-calls)
- Neon in AutomationBench: tool calls per task 57.6 (low) to 106.3 (xhigh); one high-effort task hit the 50-step cap. — [Zapier report](https://zapier.com/benchmarks/gemini-neon-4-report)
- Older Gemini models: MALFORMED_FUNCTION_CALL on tool args over ~1000 chars; stream ending silently after a tool call (Gemini 2.5 Pro, 3 Flash). Not Gemini 4. — [Google AI forum threads (search snippets)](https://discuss.ai.google.dev/t/gemini-2-5-pro-ending-the-turn-when-it-tries-calling-a-tool/78876)
- Groundy advises measuring on your own tasks before routing agent traffic. — [Groundy](https://groundy.com/articles/routing-agent-traffic-to-gemini-4-neon-what-to-measure-first/) (snippet only)

### Gaps
- Instruction-file adherence (e.g. AGENTS.md/GEMINI.md), hallucinated API rate, long-context degradation in real agent use: none found. Google's GraphWalks 256k-1M BFS F1: Neon 95.2 vs Opus 66.8, Sol 80.1; Carbon 96.2 (vendor, synthetic). — [Neon model card](https://deepmind.google/models/model-cards/gemini-4-neon/)

## 8. Cost per task

### Takeaway
Neon is cheaper per task than Carbon but not cheap: $6.44 per AA index task at xhigh, vs Hydrogen xhigh $3.16.

### Cited Findings
- AA index cost per task: Neon xhigh $6.44; Carbon high $7.76; Argon high $7.06; Hydrogen xhigh $3.16. Other efforts not listed. — AA pages above.
- AutomationBench cost per task (list-price estimates): Neon $0.40 / $0.58 / $0.88 / $1.69 (low/medium/high/xhigh); Carbon high $1.94; Argon high $1.63; Sol high $0.21. Cost per pass at xhigh $3.01. — [Zapier report](https://zapier.com/benchmarks/gemini-neon-4-report)
- Antigravity CLI Coding Agent Index: $6.86 per task. — [AA Antigravity CLI](https://artificialanalysis.ai/agents/coding-agents/antigravity-cli)
- Google claim: Neon 32% cheaper than Carbon at high; 36%+ cheaper than competitors at top effort (vendor). — [Apidog](https://apidog.com/blog/gemini-4-neon-benchmarks/)
- For Ultra (flat subscription) API prices matter only for relative effort; quotas not found.

### Gaps
- Cost per task for Fable 5.2, Opus 5.5, Astra in the same AA harness not retrieved.

## Final table

| Model | Role | Coding (AA agent idx / AA intel idx) | Merge-ready / SWE | Vision | Video in | Nearest equivalent |
|---|---|---|---|---|---|---|
| Gemini 4 Neon (Ultra, Pro) | Fast frontier all-rounder, main builder candidate | Agent idx 58.6-59 (Antigravity CLI, xhigh); intel 62/60/55/44 (xhigh/high/med/low) | FrontierCode 2.0 46.2; TB 4.1 65.2; SWE-sweep 39.0 (Antigravity) / 12.8 (mini-SWE) | Chartography 73.5; MKA 56.5 (vendor) | Yes (LVBench 89.0) | Opus 5.5 / GPT-6.2 Astra (below Fable 5.2 on FrontierCode) |
| Gemini 4 Carbon (Ultra, Pro) | Hardest long-horizon work | Intel 60/58/54 (high/med/low) | FrontierSWE 2 61.2; TB 4.0 65.2; SWE-sweep 9.6 | Chartography 72.5; Blueprint 58.6 | Yes (no benchmark) | Fable 5.2 / Astra (unconfirmed) |
| Gemini 4 Hydrogen (all tiers) | Cheap fast everyday coding | Intel 54/51/41/27 | TB 4.1 57.0; SWE-sweep 13.5 | Chartography 66.6; MKA 53.4 | Yes | Sonnet 5.5 / GPT-6.1 Terra / Sol |
| Gemini 4 Argon (Enterprise only now) | Efficient frontier reasoning (superseded) | Intel 51/48 (high/med) | none found | none found | AI Studio says yes, AA says no | Sonnet 5.5-level |
| Orchestrator (Neon or Carbon planner + Hydrogen executor) | Planner/executor pairing | not benchmarked | none | n/a | n/a | Fable plan + Opus/Sol build split |
| Gemini 3.x Flash/Pro (Enterprise only) | Older | not retrieved | none | none | n/a | n/a |

Evidence confidence: model names, tiers, dates, AA index numbers = high (primary pages). Benchmarks vs Claude/GPT = mostly vendor card numbers. Code review, vision for Fable 5.2, Claude Code/Codex rows on the agent index, reliability issues = not found.
