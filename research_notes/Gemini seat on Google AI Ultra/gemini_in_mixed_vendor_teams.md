# Gemini in a mixed-vendor AI coding team (as of 2026-12-01)

Scope notes. "Opened" = I fetched the page. "Search-only" = I saw only a search summary; treat as unconfirmed. I found NO Gemini 4. The newest Gemini models I found are Gemini 3.1 Pro (Feb 2026, newest Pro found) and Gemini 3.8 Flash (released 2026-09-02; no 3.8 Pro found, [search-only](https://gcn.com/google-ships-gemini-flash-stronger-agentic/21390/)). Most measurements below are for 3 Pro, 3.1 Pro or 3.8 Flash, not for a Pro newer than 3.1. Model names such as Opus 5.5, Fable 5.1, GPT-6 Astra appear in the Qodo page I opened; I could not cross-check them elsewhere. No study I found tests Gemini against Claude Opus 5.5 / GPT-6.2 Astra on this project's stack.

## 1. Cross-vendor review with Gemini; value of a third vendor

### Takeaway
No controlled study of Gemini reviewing Claude/GPT code (or the reverse) in a 2-vs-3 vendor design exists in what I found. Single-model review benchmarks place Gemini mid-to-low on recall but high on precision. One preprint says the second vendor gives the big gain and later ones give less, with no third-model figure.

### Cited Findings
- Preprint "A Single LLM Is an Incomplete Code Reviewer" (Zenodo, 2026-06-03, opened): 8 model versions from 5 providers, 18 artifacts, 154 confirmed issues. No single model above about 64% recall on code. Adding a second, different-provider model raised coverage from 33.6% to 57.1% (+23.5 points). 87 of 154 issues (56.5%) were found by exactly one model. Median cross-family Jaccard overlap about 0.37. Page says returns diminish after the second model but gives no third-model number. Gemini version not named. Preprint, one team's corpus. — [Zenodo](https://zenodo.org/records/20519585)
- Qodo 3.0 benchmark (vendor, 2026-10-12, opened): 125 PRs, 703 known bugs, judge Claude Sonnet 4.6. F1/precision/recall: Claude Opus 5.5 high 56.8/60.2/53.7; Sonnet 5.5 54.9/54.7/55.1; Claude Fable 5.1 53.5/54.3/52.7; GPT-6 Sol medium 48.7/59.1/41.4; **Gemini 3.8 Flash high 47.0/71.0/35.1, $3.63 per PR, P50 834 s**; GPT-6 Astra high 46.6/57.0/39.4. Page itself says Gemini has the highest precision of the table but catches only 35.1% of bugs. Table and text disagree on Sonnet (54.9 vs 54.0). The judge is a Claude model (possible bias toward Claude). Only a Flash variant, no Gemini Pro. — [Qodo](https://www.qodo.ai/?p=22396)
- Factory review benchmark (vendor, updated April 2026, opened): 50 PRs, 167 bugs, Java among languages, LLM judge. Mean F1 / cost per PR: GPT-5.2 60.5%/$1.25; Claude Opus 4.6 59.8%/$3.11; Sonnet 4.6 57.9%; Opus 4.7 56.4%; **Gemini 3.1 Pro 52.6%/$2.04**; Gemini 3 Flash 50.0%/$0.34; GPT-5.5 47.9%. — [Factory](https://docs.factory.com/benchmarks/review-benchmark)
- CodeRabbit (vendor, tested 2026-02-24, published 2026-03-12, opened): 25 hard PRs with seeded errors. Gemini 3.1 Pro found 60.9% vs 65.2% for CodeRabbit's production Claude/OpenAI blend; concurrency bugs 5 of 9 vs 7 of 9; precision 33.3% vs 29.8%; signal-to-noise 3.5 vs 2.6; 24% fewer actionable comments. — [CodeRabbit](https://www.coderabbit.ai/blog/gemini-3-1-pro-for-code-related-tasks-more-focus-higher-signal-to-noise)
- Kilo (vendor, 2026-01-13, opened): 1 PR, 18 planted issues. GPT-5.2 found 13 issues total, Claude Opus 4.5 44% of planted, Gemini 3 Pro 39% and 9 issues total. Gemini missed an admin authorization check and a pagination bug that others caught. Tiny sample. — [Kilo](https://blog.kilo.ai/p/code-reviews-sota)
- Practitioner pipeline (opened, 2026-04-07): Codex reviewed simonw/llm in 11 min, 307K tokens, 8 issues; Gemini in 8 min confirmed 5 and added 3 unique; Claude adjudicated 8 confirmed, 2 disputed, 1 uncertain. Versions and cost not given. One repo. — [DEV](https://dev.to/verivusossreleases/3-ais-reviewed-the-same-codebase-they-disagreed-on-2-findings-that-is-the-point-63a)
- Practitioner (opened, April, year not shown, versions not named): three-model review disagrees on about 15% of diffs. In 4 hand-picked cases Gemini caught a webhook race and a SQL injection that Claude missed; Gemini and Claude both gave one false positive (a "memory leak") that Codex rejected. Anecdote. — [DEV](https://dev.to/brianmello/when-claude-codex-and-gemini-disagree-on-the-same-code-4cnd)
- Search-only: Qodo reported Gemini 2.5 Pro (older) often stops after the first issue it finds — [Qodo blog](https://www.qodo.ai/blog/qodos-default-reviewers-why-we-picked-gpt-5-2-gemini-2-5-pro-and-claude-haiku-4-5). Mozilla.ai "Star Chamber" multi-LLM consensus write-up exists — [Mozilla.ai](https://blog.mozilla.ai/the-star-chamber-multi-llm-consensus-for-code-quality/) (not opened).
- Not found: arXiv 2610.01471 and 2607.21656 were not re-checked here (already on file); neither includes Gemini per the brief.

### Inferences
- Gemini's profile (high precision, lower recall, slower and costly at high reasoning in the one Qodo run) fits a "different blind spots, few false alarms" second-opinion role more than a primary bug finder. Ranking among vendors varies by benchmark (Factory: below GPT-5.2/Claude; Qodo: below Claude, near GPT-6).
- The Zenodo curve suggests the 2-vendor team captures most of the cross-family gain; a third vendor probably adds less, but this is not measured.

### Gaps
- No measured marginal gain of a 3rd vendor; no 3-family panel numbers; no Gemini 3.1 Pro or Pro-class result on Qodo's benchmark; no result with Gemini reviewing Opus 5.5 or GPT-6.x Astra output.

## 2. Gemini as a builder in agent harnesses

### Takeaway
Independent evidence is thin and mostly forum anecdotes. Reports repeat the same failure pattern: over-editing, ignored constraints, and instability in Antigravity. No Java/Gradle/modding data found.

### Cited Findings
- Google AI developer forum posts (search-only; not opened): users report Gemini 3/3.1 Pro making unrequested edits, ignoring "never refactor unrelated code" and GEMINI.md rules, and instruction-following dropping on complex system prompts vs Claude Opus. Threads: [aggressive rewriting](https://discuss.ai.google.dev/t/how-to-stop-gemini-3-pro-from-aggressively-rewriting-code-without-permission/137631), [instruction following vs Opus](https://discuss.ai.google.dev/t/gemini-3-1-pro-vs-claude-opus-instruction-following-drops-on-complex-system-prompts-is-this-being-worked-on/138313), [ignores constraint](https://discuss.ai.google.dev/t/agent-not-follow-hard-constraint/176888). Quota exhaustion stops runs and can leave files broken (same search summary).
- Forum post (opened, 2026-03-26): Ultra subscriber (about 2 months on Ultra, pays EUR 275) calls quotas "so random", Antigravity buggy, plans to switch to Claude Code or Codex. No numbers. — [Google forum](https://discuss.ai.google.dev/t/google-ai-ultra-for-2-months-claudes-quota-reduction-observed/135895/8)
- Augment Code comparison (vendor with a competing product; search-only): Claude Code about 6 points above Gemini 3 Pro on SWE-bench Full. Old model generation. — [Augment](https://www.augmentcode.com/tools/google-antigravity-vs-claude-code)
- Gemini 3.8 Flash: Terminal-Bench 2.1 reported as 89.4% in one source and 90.8% in another; they conflict (search-only). — [GCN](https://gcn.com/google-ships-gemini-flash-stronger-agentic/21390/)

### Inferences
- Over-editing is a real collision risk for a project where two vendors already touch shared files; a Gemini builder would need a hard file-ownership rule.

### Gaps
- No fix-round counts, no large-codebase success rates, nothing on Java/Gradle/Minecraft mods, no side-by-side of Antigravity vs Claude Code vs Codex with numbers.

## 3. Gemini as a visual judge

### Takeaway
No benchmark found for UI screenshots, sprites or pixel art with current Gemini vs Claude/GPT. Game-QA benchmarks show Gemini 2.5 Pro near the top on video glitch detection, but all models are weak on subtle changes.

### Cited Findings
- VideoGameQA-Bench (arXiv 2505.15952v2, opened; models are 2025 vintage): Gemini-2.5-Pro video glitch detection 78.1% (best), visual unit testing 53.0% (best), visual regression 30.8% (o4-mini best at 45.2%, o3 39.6%). Claude models tested were only Sonnet 3.5/3.7. Models "often miss both subtle changes and pronounced ones", misread posture, UI layout, charts; false positives hallucinate clipping. — [arXiv](https://arxiv.org/html/2505.15952v2)
- Roboflow vision evals (search-only): Gemini 3.1 Pro 83.3% vs GPT-6.1 Sol 85.5% (average over five tasks); no Claude run. Not UI or pixel art. — [Roboflow](https://playground.roboflow.com/models/compare/gemini-3-1-pro-vs-gpt-6-1-sol)
- Video-MME-v2 (opened, 2026-04): Gemini-3-Pro avg accuracy 66.1% (with audio/subtitles) vs GPT-5 55.6%; no Claude tested. — [arXiv 2604.05015](https://arxiv.org/html/2604.05015v1)

### Inferences
- Whether a Gemini judge helps agreement with human judgment is untested; a different-vendor third judge is plausible but unmeasured.

### Gaps
- No screenshot/pixel-art judging data; no evidence on 3rd judge vs replacing a judge.

## 4. Gemini for video

### Takeaway
Gemini is the strongest measured model on video benchmarks I found and takes video natively; absolute accuracy on hard temporal questions is still low, and clipping and onset-frame localization are weak.

### Cited Findings
- Video-MME-v2 (arXiv 2604.05015, opened): Gemini-3-Pro 1 fps; Non-Lin 49.4 with audio, 38.2 without; avg acc 66.1 / 56.8. Level scores 64.0 / 50.0 (temporal dynamics) / 40.6 (reasoning). Gemini-3-Flash 42.5 Non-Lin. Human experts about 90.7 (benchmark aggregator, [search-only](https://benchmarklist.com/benchmarks/video_mme_v2/)). — [arXiv](https://arxiv.org/html/2604.05015v1)
- VideoGameQA-Bench: Gemini takes video natively; GPT/Claude got 1 fps frames; authors found glitches visible at 1 fps in 95% of glitch videos. Models find glitches but miss the onset frame (GPT-4.1: 72% detected, 26.5% of those located). Best frame-localization 34-36% (Gemini 2.0/2.5). Clipping borderline cases missed. — [arXiv](https://arxiv.org/html/2505.15952v2)
- Sony clipping-detection paper (IEEE CoG 2026, abstract only opened): six VLMs, Gemini-3.1-Flash best accuracy and most prompt-robust; all models give many false positives on near-contact geometry and occlusion. No numbers read. — [alphaXiv](https://www.alphaxiv.org/abs/2607.25921)
- Google blog claims Gemini 3 Pro sets highs on video benchmarks (vendor, search-only). — [Google](https://blog.google/technology/developers/gemini-3-pro-vision/)

### Inferences
- 1 fps is enough for gross glitches but a 1 fps sampler will under-sample foot sliding and one-frame flicker; this is my inference, not a measured result. Expect to need time-stamp checks on any flagged frame.

### Gaps
- No report of Gemini reviewing animation loops, foot sliding or software screen recordings; no recommended clip length; no Gemini 3.1 Pro video number found.

## 5. Long context

### Takeaway
Vendor results are old (1.5); independent evidence is mixed and anecdotal for 3.x.

### Cited Findings
- Chroma "Context Rot" (search-only): 18 LLMs including Gemini 2.5; performance falls as input grows. — [Chroma](https://research.trychroma.com/context-rot)
- Forum posts (search-only, anecdotal): "Gemini 3 significantly worse than 2.5 Pro at long context" and "3.1 Pro context window not realistic", errors rising past about 200k tokens. — [thread 1](https://discuss.ai.google.dev/t/gemini-3-significantly-worse-thant-2-5-pro-at-long-context-temperature-likely-to-blame/110888), [thread 2](https://discuss.ai.google.dev/t/gemini-3-1-pro-context-window-not-realistic/139635)
- Gemini 1.5 and Michelangelo (Google, old): no serious degradation to 1M on MRCR. — [Gemini 1.5 report](https://arxiv.org/pdf/2403.05530)

### Gaps
- No independent MRCR or similar number for Gemini 3.1 Pro or 3.8 Flash found; claim of Gemini 7.5x cheaper large-codebase analysis comes from an unverified guide.

## 6. Cost and quota reports

### Takeaway
No credible report of someone adding Ultra to Claude + ChatGPT and measuring displacement.

### Cited Findings
- Review sites (search-only, affiliate-style): Ultra tiers about $99.99 (5x) and $199.99 (20x) per month; worth it mainly for heavy Antigravity/Jules, Veo or Deep Think use. — [Aitoolpick](https://aitoolpick.org/blog/gemini-ultra-review-2026/), [andrew.ooo](https://andrew.ooo/answers/google-ai-ultra-vs-chatgpt-pro-vs-claude-max-may-2026/). Prices conflict across sources.
- The one Ultra user report I opened (March 2026) was negative on quota stability and planned to leave (see section 2).
- Review cost per PR (Qodo, Gemini 3.8 Flash high): $3.63 vs $1.00 for Opus 5.5 — high-reasoning Gemini was not cheaper there. CodeRabbit vendor blog claims $0.036 per review for 3.1 Pro (search-only, unverified).

### Gaps
- No displacement figures, no retention reports.

## 7. Coordination cost of a third family

### Takeaway
Nothing measured found.

### Cited Findings
- Verivus Labs requires approval from Claude, Codex and Gemini before merge, coordinated through an MCP gateway (search-only summary of its DEV post); cross-examination rounds add tokens, no figures. — [DEV](https://dev.to/brianmello/when-claude-codex-and-gemini-disagree-on-the-same-code-4cnd)
- Over-editing and ignored rule files (section 2) are the only reported coordination issue.

### Gaps
- No data on style drift, duplicate helpers, merge conflicts, or three-dialect rule files.

## Seat table

| Seat | Evidence Gemini helps | Best figure found | Main risk |
|---|---|---|---|
| Builder | Weak (forum anecdotes, no Java/Gradle data) | Gemini 3.8 Flash Terminal-Bench 2.1 about 89-91% (vendor-era, sources conflict) | Over-editing, ignored rules, quota stops leave broken files; more shared-file collisions |
| Per-task reviewer | Weak to moderate | Factory: 3.1 Pro F1 52.6% vs 59.8-60.5% for Opus 4.6/GPT-5.2; Qodo: 3.8 Flash precision 71.0%, recall 35.1% | Low recall; cost/time at high reasoning (834 s, $3.63 per PR) |
| Final (whole-branch) reviewer | Weak | Zenodo: second different-provider reviewer +23.5 points; no 3rd-vendor number | Diminishing returns past two vendors; your Fable seat already holds this |
| Screenshot judge | Very weak (no direct data) | VideoGameQA: Gemini-2.5-Pro visual unit testing 53.0% (best, old model) | Misses subtle changes; no pixel-art data |
| Video watcher | Moderate | Video-MME-v2: Gemini-3-Pro Non-Lin 49.4, avg 66.1 (vs GPT-5 55.6); native video input | Clipping and onset-frame misses, false positives; no animation-loop data |
| Test writer | None found | none | Untested; over-editing could touch production code |
| Long-context reader | Weak, conflicting | none current; forum reports errors past about 200k on 3.1 Pro | Quality drop reports unverified either way |
