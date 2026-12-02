# Agent coding quality, AI-slop tells, and an audit of the Project Nublar agent workflow

Research date 2026-12-01. About 22 tool calls. Search snippets were summarised by the search tool. Where I fetched a primary page I say so. Confidence marks: HIGH = primary source plus a second source; MEDIUM = one primary or several secondary; LOW = single secondary or vendor claim. Items I did not research are listed under Gaps, not filled from memory.

## What measurably improves agent code quality per unit of human effort

### Takeaway
The best-supported levers are deterministic, harness-enforced checks that return real feedback (build, tests, lint, hooks) and a short instruction file that holds only what the agent cannot discover from the code. Evidence for long rule files, agent-written tests and same-model self-review is weak or negative. "Laziest input" and "maximum quality" are compatible only if the human effort moves from per-task prompting to one-time gate setup. Taste, architecture and game feel have no automated substitute in any source I found.

### Cited Findings
- Anthropic's own guide says the core lever is to "give Claude a check to run", because most failed sessions are "Claude said it was done and it wasn't". It recommends a Stop hook that blocks the end of the turn until the typecheck passes (block cap of 8 consecutive stops). Vendor guide, not a controlled study. Confidence MEDIUM — [Claude Code best practices](https://code.claude.com/docs/en/best-practices) (fetched 2026-12-01)
- Same guide: CLAUDE.md should hold only what Claude cannot work out from code; "If Claude keeps ignoring a line... [it] belongs in a hook"; hooks are deterministic, CLAUDE.md lines are guidelines Claude may decide not to apply; "Describe your architecture and file layout" is listed as an anti-pattern because Claude reads the repo itself; skills load lazily and weigh less than CLAUDE.md. Vendor opinion. — [Claude Code best practices](https://code.claude.com/docs/en/best-practices)
- Measured, on repository context files: across several agents and models, LLM-generated AGENTS.md-style files tended to lower task success and raised inference cost by over 20%; developer-written files gave only a slight gain; the authors advise "minimal requirements" only. One preprint (ETH group, Feb 2026, ICLR 2026 listing), no independent replication found. Confidence MEDIUM — [arXiv 2602.11988](https://arxiv.org/abs/2602.11988); listed at [ICLR 2026](https://iclr.cc/virtual/2026/10018749)
- Measured, on lint feedback: SWE-agent resolved 18.0% of SWE-bench Lite with a lint guardrail on edits against 15.0% without (taken from the earlier project report). Static-analysis feedback improved LLM Python code in a second study. No Java study. Confidence MEDIUM — [arXiv 2405.15793](https://arxiv.org/html/2405.15793), [arXiv 2508.14419](https://arxiv.org/abs/2508.14419v1) (both as cited in the project's `reports/Agent tooling for token savings.md`; I did not re-fetch them)
- Measured, on self-review: models cannot improve reasoning by intrinsic self-correction without external feedback, but code improves when execution results are fed back; another paper reports "hyper-correction" where correct code is needlessly altered. Confidence MEDIUM — [arXiv 2310.01798](https://arxiv.org/pdf/2310.01798), [NeurIPS 2026 listing](https://neurips.cc/virtual/2026/179502)
- Measured, on reviewers: Claude reviewing Codex drafts raised pass rate 71.6% to 89.7%; Codex reviewing Claude drafts lowered it 91.4% to 82.8%; one same-model plus one cross-model review found 56.7% of planted errors against 42.7% for two same-model reviews; a lightweight cross-model reviewer was no better than same-model. Two single studies on non-mod tasks. Confidence MEDIUM — [arXiv 2607.21656](https://arxiv.org/abs/2607.21656), [arXiv 2610.01471](https://arxiv.org/abs/2610.01471) (as cited in the project report; not re-fetched)
- Measured, on agent-written tests: across six LLMs on SWE-bench Verified, changing how many tests the agent wrote did not significantly change outcomes; one model that wrote almost no tests matched top agents. Human-supplied ground-truth tests are what lift results (TDFlow 88.8% on SWE-bench Lite with ground-truth tests, 69.8% on Verified with self-made tests). No study found comparing test-first and test-after for agents. Confidence MEDIUM — [arXiv 2602.07900](https://arxiv.org/html/2602.07900v1), [arXiv 2510.23761](https://arxiv.org/html/2510.23761v2)
- Measured, on productivity: METR's randomised trial (16 experienced developers, own repos, early-2025 tools) found a 19% slowdown while developers believed they were 20% faster. A follow-up (Feb 2026, larger study from Aug 2025) estimated about -4% time (CI -15% to +9%) and says selection effects obscure the true figure. Perception of speed is unreliable. Confidence HIGH — [METR 2025-07-10](https://metr.org/blog/2025-07-10-early-2025-ai-experienced-os-dev-study/), [arXiv 2507.09089](https://arxiv.org/pdf/2507.09089), [METR 2026-02-24](https://metr.org/blog/2026-02-24-uplift-update/)
- DORA 2025: about 90% of respondents use AI; AI use is now linked to higher delivery throughput, but instability remains; AI "amplifies" existing strengths and dysfunctions; teams with loosely coupled architecture and fast feedback gain, others gain little. Instability metrics came from secondary coverage only. Confidence MEDIUM — [Google blog on DORA 2025](https://blog.google/technology/developers/dora-report-2025/), [Splunk review](https://www.splunk.com/en-us/blog/learn/state-of-devops.html); DORA 2024 reported +3.4% code quality but less delivery stability, per [The New Stack](https://thenewstack.io/ai-coding-duplication-rose/)
- Multi-agent cost: about 15x the tokens of chat, token use explained 80% of variance on BrowseComp; agent teams about 7x. Cost data, not quality data. — [Anthropic multi-agent research](https://www.anthropic.com/engineering/multi-agent-research-system) (as cited in project report)

### Inferences
- The strongest zero-human-effort levers are the ones the harness enforces: a Stop hook that runs the build plus a fast lint/duplication step, and PreToolUse blocks for rules with no exceptions. This is the one place where the "lazy lead" premise holds.
- Agent-written tests are a weak oracle. The valuable tests are the lead-approved acceptance checks and golden files, which the project already has for client GameTests (screenshot templates).
- Because the self-review and agent-test evidence is negative, a builder that also writes its own tests and then reviews them is the configuration to avoid. The project avoids it (fresh reviewer, different-model test writer).

### Gaps
- No study found on spec/plan-first versus direct prompting for agents, on "golden reference file per pattern", or on periodic slop sweeps. These stay opinion.
- I did not search for Java gate thresholds (PMD CPD, PIT mutation score, ArchUnit, cognitive complexity). Any numbers would come from memory, so I give none. Treat as UNVERIFIED and research next.
- I did not find an agent-specific study of mock-heavy tests or drifting plan documents.

## What backfires or wastes effort

### Takeaway
Evidence says: long or generated instruction files, same-model self-review, agent-authored tests and cheap first-pass reviewers add cost without measured quality. Heavy orchestration spends tokens (up to 15x) and the benefit is mostly tied to token volume, not structure.

### Cited Findings
- LLM-generated context files hurt; extra requirements "make tasks harder" — [arXiv 2602.11988](https://arxiv.org/abs/2602.11988)
- Rule lines the agent ignores signal a file that is too long, or a rule that belongs in a hook; adding IMPORTANT does not help — [Claude Code best practices](https://code.claude.com/docs/en/best-practices)
- Agent-written test volume does not change outcomes — [arXiv 2602.07900](https://arxiv.org/html/2602.07900v1)
- Cheap cross-model first-pass reviewer no better than same-model review — [arXiv 2610.01471](https://arxiv.org/abs/2610.01471)
- Developers misjudge their own AI speedup (believed +20%, measured -19%) so self-reported "it feels faster" proves nothing — [METR](https://metr.org/blog/2025-07-10-early-2025-ai-experienced-os-dev-study/)
- GitClear (vendor, sells review analytics): 2026 report over 623M changed lines reports duplication up 81%, refactoring down 70% (2025 report), two-week churn up 15%, error-masking constructs up 47%. Directional only, commercial interest, and DORA 2024 disagrees on quality. Confidence LOW to MEDIUM — [GitClear 2026](https://gitclear.com/the_ai_code_quality_maintainability_gap), [The New Stack](https://thenewstack.io/ai-coding-duplication-rose/)

### Inferences
- Review passes beyond one fresh strong reviewer have no support in the evidence I found. The project's per-task review plus final Codex review plus final Fable review is three layers; the middle evidence base covers at most two.

### Gaps
- No quantitative curve for diminishing returns of repeated review passes.

## Catalogue of AI-slop tells and what maintainers object to

### Takeaway
The best-documented maintainer objection is not a code smell but a cost shift: unverified output pushes validation onto the human reviewer. Code-level tells are mostly practitioner opinion and GitClear signals; maintainers' written policies stress understanding, disclosure and verbosity.

### Cited Findings
- Ghostty (primary AI_POLICY.md, fetched): disclose all AI use and name the tool; the human must be able to explain the change without AI help; AI-written issue text must be edited for verbosity; no AI-generated media; repeat slop submitters go on a public denounce list; maintainers are exempt. Stated reasons: validation burden shifts to maintainers, AI output is "overly verbose" with distracting noise, quality depends on the driver. Confidence HIGH — [Ghostty AI_POLICY.md](https://raw.githubusercontent.com/ghostty-org/ghostty/main/AI_POLICY.md)
- curl ended its bug bounty on 2026-01-31 after a flood of AI-generated reports (volume about 8x normal by July 2025; figures for payouts differ by source). Confidence HIGH — [Daniel Stenberg](https://daniel.haxx.se/blog/2026/01/26/the-end-of-the-curl-bug-bounty/), [The Register](https://www.theregister.com/2026/01/21/curl_ends_bug_bounty/)
- Godot maintainers call AI PRs "draining and demoralizing"; objections: changes that do not logically hold together, wordy descriptions, submitters who cannot explain their changes. The article names no Godot policy. Confidence MEDIUM — [The Register 2026-02-18](https://www.theregister.com/2026/02/18/godot_maintainers_struggle_with_draining/)
- Linux Foundation study: about 25% of incoming PRs estimated low-quality AI slop (a third for projects with over 50 contributors). CodeRabbit analysis of 470 open-source PRs: about 1.7x more issues in AI co-authored PRs. Both via secondary summary. Confidence LOW to MEDIUM — [Slashdot summary](https://tech.slashdot.org/story/26/10/26/0131241/), [Telerik](https://www.telerik.com/blogs/is-ai-overwhelming-open-source)
- Qualitative study of 1,154 Reddit and Hacker News posts: slop causes review friction, quality degradation and erosion of craftsmanship; framed as a tragedy of the commons. Confidence MEDIUM — [arXiv 2603.27249](https://arxiv.org/abs/2603.27249)
- Gentoo (April 2024) and NetBSD ban or presume AI code "tainted", on copyright, quality and ethics; QEMU banned it on DCO/legal grounds in 2025 and a May 2026 patch proposes relaxing it (merge not confirmed). These bans are legal-risk driven, not quality driven. Confidence MEDIUM — [Tom's Hardware](https://www.tomshardware.com/software/linux/linux-distros-ban-tainted-ai-generated-code), [The Register on QEMU](https://www.theregister.com/a/5248638)
- Coolify built an "Anti Slop" GitHub Action; developer says it could have closed 98% of slop PRs (maker claim) — [The Register Godot article](https://www.theregister.com/2026/02/18/godot_maintainers_struggle_with_draining/)

Tell list requested by the lead (needless layers, blanket null checks and try/catch, comments restating code or narrating changes, dead code, near-duplicate functions, inconsistent naming, invented APIs, TODO stubs, verbose logs, compat shims, giant PRs, emoji READMEs, tests of implementation details): I found no primary maintainer or empirical source for most of these individually. Only duplication and error-masking constructs have measurement (GitClear, above). The rest are UNVERIFIED as a documented list; they match my own knowledge and the project's existing checklist, which already forbids several (YAGNI, no swallowed exceptions, comments explain why).

### Inferences
- Of the tells, duplication, error-masking and dead code are the ones that can be gated by tools (CPD, Error Prone checks, unused-code inspection). Comments that narrate changes, invented APIs and over-abstraction need a reviewer rubric or compile checks; invented APIs already fail the compile.
- Maintainer rules converge on three checkable properties: disclosed, understood by the human, small. The project's owner is one person, so "understood" is the property the lead's lazy-input model puts at greatest risk.

### Gaps
- No sources fetched for curl's, LLVM's, Zig's policy text. Search found nothing on LLVM or Zig; I did not fetch them.
- No empirical list of Java-specific AI tells.

## Game and modding communities: policies and reactions

### Takeaway
Platforms split in two: a disclosure regime (Steam, Nexus Mods, itch.io, Modrinth for assisted work) and a restriction regime (Modrinth bans mostly or fully AI projects and AI images). The common line is that human-led, disclosed, assisted code is allowed; fully generated output and AI art are what get banned or filtered.

### Cited Findings
- Modrinth (announced 2026-08-13, primary page fetched): turn on "Contains AI-generated content" when a large share of code is AI output; projects primarily or entirely AI output may not be published; AI-assisted projects are allowed if a human contributed in a primary and significant way; AI-generated images banned from icon, banner, gallery and description; grace period to 2026-09-27; weekly uploads rose from about 2,500 to over 5,000; forks must be sufficiently divergent. Confidence HIGH — [Modrinth announcement](https://modrinth.com/news/article/ai-policy-and-disclosures/), corroborated by [Modrinth content rules](https://modrinth.com:443/legal/rules)
- Nexus Mods: mandatory AI disclosure for new uploads from 2026-11-03, no outright ban, three labels (AI-Generated Content, AI Media, AI Assisted), 60-day grace to 2027-01-02, user filters to hide AI content. Primary page returned 403; details from secondary coverage. Confidence MEDIUM — [GamesRadar](https://www.gamesradar.com/games/nexus-mods-introduces-mandatory-ai-disclosures-and-lets-users-filter-out-machine-generated-mods-we-are-pro-human-creativity/), [God is a Geek](https://godisageek.com/2026/11/nexus-mods-ai-disclosure-mandatory/), [PC Gamer](https://pcgamer.com/games/nexus-mods-takes-the-valve-approach-to-ai-generated-content-no-outright-bans-but-mandatory-disclosures)
- Steam: disclosure covers player-facing AI-generated content (pre-release content survey); behind-the-scenes efficiency tools such as coding assistants are exempt; rules rewritten 2026-01-17. Confidence MEDIUM — [PC Gamer](https://www.pcgamer.com/software/ai/steam-updates-ai-disclosure-form-to-specify-that-its-focused-on-ai-generated-content-that-is-consumed-by-players-not-efficiency-tools-used-behind-the-scenes/), [VGC](https://www.videogameschronicle.com/news/valve-has-significantly-rewritten-steams-rules-for-how-developers-much-disclose-ai-use)
- itch.io: asset creators must tag generative AI use; enforcement by user reports after a grace period. Confidence MEDIUM — [PC Gamer](https://pcgamer.com/software/platforms/indie-distribution-platform-itch-io-now-requires-asset-creators-to-disclose-the-use-of-generative-ai-in-their-work)
- Factorio: no official Wube AI policy found; forum threads ask for disclosure and a mandatory AI tag (July 2026); a prominent modder discloses in the description. Opinion only. Confidence LOW — [Factorio forum](https://forums.factorio.com/131622), [Mandatory AI tag thread](https://forums.factorio.com/viewtopic.php?p=698123)
- Minecraft community: MCreator forum users say vibe-coders cannot steer the AI because they do not understand the code; Vintage Story forum debates "slop" versus AI-assisted code by someone who understands it; a CurseForge Ideas post asks for AI-thumbnail labelling; no official CurseForge AI-mod statement found; a Modrinth modpack openly mocks its all-vibe-coded content. The 2023 AI-named malware mods were taken down by CurseForge within hours of a report. Forum-level evidence. Confidence LOW — [MCreator thread](https://mcreator.net/node/124713), [Vintage Story thread](https://www.vintagestory.at/forums/topic/21000-acceptable-use-of-ai-in-modding/), [CurseForge Ideas](https://curseforge-ideas.overwolf.com/ideas/CF-I-7917), [Max Leiter, vibe-coding Minecraft mods](https://maxleiter.com/blog/vibecoding-minecraft-mods)
- Notch-adjacent item: a headline reports the Minecraft creator calling AI-written code "an incredibly bad idea" (AOL repost; I did not read it). UNVERIFIED — [AOL](https://www.aol.com/articles/minecraft-creator-calls-using-ai-030041507.html)
- World of Warcraft addons: AI clones of long-time developers' addons draw copyright complaints on CurseForge with mixed takedown results — [404 Media](https://404media.co/world-of-warcraft-forever-is-already-overrun-with-ai-slop)
- RimWorld, Skyrim beyond Nexus, Godot and Unity asset stores: I found nothing. UNVERIFIED.

### Inferences
- Transfers to a Nublar release: disclose AI-assisted code on Modrinth if a large share is AI output (likely true here, since agents write most of it), and ship no AI-generated images on the project page. Modrinth's "primary and significant human contribution" test is the risk line: a lead who gives short instructions and reviews by agent is the weak case. The Modrinth rule does not say how it measures this.
- Steam's coding-tool exemption does not transfer to a mod platform, where code is the product.
- What does not transfer: Ghostty/Godot/curl rules govern unsolicited contributions to someone else's repo. Nublar is the lead's own repo, so the denounce and vouch mechanisms do not apply. The Gentoo/NetBSD/QEMU copyright ground applies to clean-room practice, which the project already follows for restricted repos.
- Accepted-versus-slop line, from the policies and forum threads: disclosure, a human who understands the code, originality (not a clone), and no AI art. Bug rate and polish are implied but I found no data.

### Gaps
- Nothing on Factorio official policy, RimWorld/Ludeon, Skyrim outside Nexus, Godot or Unity asset stores, CurseForge official rules, or NeoForge/Fabric community policies.
- No data on how many AI Minecraft mods exist or their bug rates.

## Audit of the Project Nublar workflow

### Takeaway
The project's design matches the evidence on enforcement, fresh reviewers and cross-model direction. The weak points are instruction-file volume, review-layer count, and the lack of enforced automatic slop gates.

### CONFIRMED by evidence
- Fresh, stronger reviewer, builder not the reviewer, and Claude reviewing Codex code. Backed by arXiv 2607.21656 and 2610.01471 (MEDIUM).
- Test writer is a different model from the builder; screenshot judging by two vendors. Consistent with agent-written-test weakness (arXiv 2602.07900, MEDIUM).
- Scripted client GameTests with golden screenshots before human playtest: external executable acceptance checks, the type of feedback that works (Anthropic guide, arXiv 2210-style evidence above).
- Per-task reviews with a rule that a finding must name an unmet acceptance line or real breakage: limits review noise; consistent with Ghostty's cost-shifting concern.
- Lean agents, small CLAUDE.md-scoped rules in `.claude/rules/`, graphify instead of whole-file reads: aligned with the "short, non-discoverable rules" guidance.
- Disclosure thinking is needed and the project has no tag yet (see MISSING).

### CONTRADICTED or likely wasteful
- `docs/java-best-practices.md` is about 330 lines of rules that agents must read and obey, merging seven sources, plus CLAUDE.md rules. arXiv 2602.11988 and Anthropic's guide both argue against long rule sets; most of the file restates Effective Java and Google style that models already know (formatting, naming, `equals`/`hashCode`). Only the non-obvious parts (Minecraft-specific rules, SmartBrainLib behaviour rules, tick-path rules, repo deviations) fit the "only what the agent cannot know" test. Most formatting and naming rules are enforceable by a formatter or Checkstyle at zero token cost. Confidence MEDIUM (the study is on SWE-bench-style tasks and not on a 300-line style guide; no direct test of this file).
- Review stack per package: per-task fresh Opus review, re-reviews, `codex review`, final Fable review, then a fix pass. The evidence covers one same-model plus one cross-model review (56.7% planted-error detection against 42.7% for two same-model). I found nothing supporting more layers. Possible overlap: Codex final review and Fable final review find the same things. Confidence LOW to MEDIUM; no measured curve exists, so treat this as a candidate to trim and measure, not a proven waste.
- Reviewer prompts and agent definitions tell the reviewer to read CLAUDE.md and the 330-line checklist in every dispatch, which re-adds the cost the project report already flagged (`omitClaudeMd`).
- Plan files, a ledger, handoffs, six plan surfaces updated per task commit, and claude.ai plan pages: heavy ceremony with drift risk. I found no study measuring plan-document drift; the evidence I have is only the METR finding that self-perceived speed is unreliable and DORA's "amplifier" framing. UNVERIFIED as harmful, but each surface is a place for plans to disagree, and the lead is the single maintainer.
- The premise "short lazy instructions, maximum quality" is only half supported. METR and DORA say quality tracks feedback loops and tight review, not prompt brevity. Ghostty's policy says the human must understand the code. A lead who cannot read every diff carries the risk that code is accepted without understanding, which Modrinth's "primary and significant human contribution" wording makes a policy issue as well as a quality one.

### MISSING
- A harness-enforced gate. The run-package skill is prose; the Anthropic guide says rules with no exceptions belong in hooks, not in prompts. A Stop hook that runs `./gradlew build` plus a fast static step before the turn can end is the single highest-value zero-effort addition I found support for. Note the earlier report already proposed Error Prone warnings only; the evidence says warnings the agent can ignore carry less force than gates that block (Anthropic guide), so decide which checks are errors.
- Automatic duplication and dead-code sweep (CPD, unused-code checks) run by CI or a scheduled task, since duplication is the one slop signal with measured drift (GitClear, LOW to MEDIUM). Not researched further.
- Formatter enforcement (for example Spotless) to replace the formatting half of the Java checklist. The earlier report put Spotless in "Skip" because of weak fit, not evidence; that reasoning should be revisited with the cost of 100+ formatting rules in prompts in mind.
- AI disclosure for the release page: a Modrinth "Contains AI-generated content" flag, a statement of the lead's role, and a check that no AI-generated image is on the project page (AI art rules apply to icon, gallery, description). Nexus Mods labels are also needed if the mod is uploaded there (grace period to 2027-01-02).
- A human-understanding check on the lead's side: a short "what changed and why" summary per package in plain words, since the policies of Ghostty and Modrinth turn on human understanding. This is a design suggestion drawn from the policies, not from a measurement.
- Mutation testing, ArchUnit, complexity gates: no evidence gathered. UNVERIFIED value; research before adding.
- Honest limit on human role: no source quantifies how much expert time architecture and taste require. The nearest evidence is DORA's amplifier thesis and the METR slowdown, both implying that human skill still determines outcome. I cannot give a number.

### Gaps
- I did not evaluate the repo's actual code for slop tells. A real audit needs a sample sweep (CPD, unused code, comment ratio); not done, since this task was research only.
- Did not fetch `.claude/settings.json` hooks to check whether a Stop hook already exists; the git status shows it as untracked and I did not read it.
