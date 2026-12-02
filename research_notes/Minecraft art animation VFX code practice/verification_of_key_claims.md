# Verification of key claims in the seven research notes (adversarial fact-check, 2026-12-01)

Method. I fetched each primary source myself. arXiv: abstract pages and full HTML (the export API returned 403, so I used arxiv.org/abs and arxiv.org/html with curl and searched the text). Policy pages: Modrinth rules, news and support pages; the Nexus Mods announcement (nexusmods.com/news/15654, reached directly by curl); Steamworks Content Survey doc; itch.io Quality Guidelines; CurseForge Moderation Policies. Docs: NeoForge 26.1 docs and 26.1 primer, Fabric 26.1 blog post and Fabric docs, Microsoft Learn (3 pages), Blockbench style guide, Faithful f32 guidelines. Vanilla code: Minecraft 26.2 decompiled classes from the project's Minecraft lookup server (workspace resolved to 26.2 from gradle.properties). Classes only, no assets. All rows checked on 2026-12-01. Quotes are under 15 words. Verdicts: VERIFIED, CORRECTED (correct statement given), UNVERIFIABLE (what I tried), FALSE.

Main result. Every arXiv ID cited in the notes exists and matches the topic described. No ID is hallucinated. Several attributions need rewording: the AGENTS.md paper's current version (v3) says something different from the notes, the METR follow-up is reported only in part, the SWE-agent "lint" is a syntax-error guard, the ICLR listing is a workshop poster, the Steam rule covers content made "with the help of" AI (not "entirely" AI), and the Modrinth "forks must be sufficiently divergent" and curl "8x" figures are not in the cited primaries.

## 1. Do the arXiv IDs exist and say what the notes say?

### Takeaway
All 16 IDs resolve to the paper described. Numbers are correct in most rows. Three rows need correction (2602.11988 version drift and venue, 2405.15793 "lint" meaning, 2408.10453 "max 15 iterations" not found) and two need scope notes (2602.07900, 2607.21656).

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| 2602.11988 (ETH, Feb 2026): LLM-generated AGENTS.md files tended to lower task success and raised inference cost by over 20%; developer-written files gave only a slight gain; authors advise "minimal requirements" only | agent_coding_quality | CORRECTED. Paper exists (Gloaguen et al., ETH Zurich + LogicStar.ai). The current v3 (29 Sep 2026) abstract says context files "does not generally improve task success rates" and raise cost "by over 20% on average", for both LLM-generated and developer-committed files; "repository overviews ... are not helpful"; context files are "useful for specifying non-standard coding practices". The "minimal requirements" and "make tasks harder" wording is from v1 (12 Feb 2026) only. "Developer files slight gain" is not in v3. Cite v3 and its wording. | https://arxiv.org/abs/2602.11988 (v1: https://arxiv.org/abs/2602.11988v1) | 2026-12-01 |
| "listed at ICLR 2026" | agent_coding_quality | CORRECTED. It is a poster at the ICLR 2026 Workshop on AI with Recursive Self-Improvement, not the main conference. | https://iclr.cc/virtual/2026/10018749 | 2026-12-01 |
| 2405.15793: SWE-agent resolved 18.0% of SWE-bench Lite with a lint guardrail on edits vs 15.0% without | agent_coding_quality | VERIFIED with a scope correction. Ablation table: "edit action 15.0 ... w/ linting 18.0". But the "lint" is a flake8 run restricted to syntax/undefined-name codes (F821, E999 ...) that rejects edits introducing syntax errors. It is not style linting. Do not cite it as evidence for style/lint gates. | https://arxiv.org/html/2405.15793v3 | 2026-12-01 |
| 2508.14419: static-analysis feedback improved LLM Python code | agent_coding_quality | VERIFIED. Bandit + Pylint loop with GPT-4o; security issues ">40% to 13%", readability ">80% to 11%" in ten iterations. Python only. | https://arxiv.org/abs/2508.14419 | 2026-12-01 |
| 2310.01798: models cannot improve reasoning by intrinsic self-correction | agent_coding_quality | VERIFIED. Title "Large Language Models Cannot Self-Correct Reasoning Yet"; LLMs "struggle to self-correct their responses without external feedback". About reasoning, not code. | https://arxiv.org/abs/2310.01798 | 2026-12-01 |
| "another paper reports hyper-correction where correct code is needlessly altered" (NeurIPS 2026 listing) | agent_coding_quality | VERIFIED. Listing is "Can Large Language Models Detect Their Own Code-Generation Errors?" (single author). Abstract: "hyper-correction, where initially correct code is needlessly altered". It also reports its trained method (CoCoS) reduces this; it is not a general negative result. | https://neurips.cc/virtual/2026/179502 | 2026-12-01 |
| 2607.21656: Claude reviewing Codex drafts raised pass rate 71.6% to 89.7%; Codex reviewing Claude lowered 91.4% to 82.8% | agent_coding_quality | VERIFIED. Add scope: 116 LiveCodeBench tasks (competitive programming), reviewer "cannot execute tests". Also: Codex self-review raised Codex to 84.5%, so same-model review also helped Codex; Claude self-review left 91.4% unchanged. | https://arxiv.org/abs/2607.21656 | 2026-12-01 |
| 2610.01471: one same-model plus one cross-model review found 56.7% of planted errors vs 42.7% for two same-model; a lightweight cross-model reviewer no better than same-model | agent_coding_quality | VERIFIED. Add caveats: single author, 30 artifacts with 150 planted errors, data "available ... on request"; the mixed pair was "not significantly more" than two reviews by the top-tier cross-model reviewer, so model difference and reviewer strength are not separated. | https://arxiv.org/abs/2610.01471 | 2026-12-01 |
| 2602.07900: across six LLMs on SWE-bench Verified, changing how many tests the agent wrote did not significantly change outcomes; one model that wrote almost no tests matched top agents | agent_coding_quality | VERIFIED with correction. Six models in the observational part; the encourage/discourage prompt test used four models: totals differed "by 0-13 out of 500 per model", not significant. The low-test model (GPT-5.2) was "close to the top-ranked model", not equal. | https://arxiv.org/abs/2602.07900 | 2026-12-01 |
| 2510.23761: TDFlow 88.8% on SWE-bench Lite with ground-truth tests, 69.8% on Verified with self-made tests | agent_coding_quality | VERIFIED. Full text: "When generating its own tests, TDFlow achieves 69.8% ... on SWE-Bench Verified"; with human-written tests 94.3% on Verified. | https://arxiv.org/html/2510.23761v2 | 2026-12-01 |
| 2507.09089 / METR 2025: 16 experienced devs, 19% slowdown, believed 20% faster | agent_coding_quality | VERIFIED. Abstract: AI "increases completion time by 19%"; devs estimated a 20% reduction afterwards. 246 tasks, Feb-Jun 2025 tools. | https://arxiv.org/abs/2507.09089 | 2026-12-01 |
| 2603.27249: qualitative study of 1,154 Reddit and HN posts; tragedy of the commons | agent_coding_quality | VERIFIED. | https://arxiv.org/abs/2603.27249 | 2026-12-01 |
| 2611.20628 PixelBench (submitted 2026-11-16): models draw pixel art through code tools; human scoring plus validated judge; abstract names a top model | ai_art_pipeline | VERIFIED. Submitted 16 Nov 2026. The named model is "GPT-6 Astra". No 16x16-specific result in the abstract. | https://arxiv.org/abs/2611.20628 | 2026-12-01 |
| 2606.07861 FineSightBench (June 2026): perception saturates near 12 px; spatial reasoning stays weak | ai_art_pipeline | VERIFIED. Abstract: "perception saturates around 12px, while reasoning remains limited even at larger scales". Paper title is "The Last Visible Pixel"; FineSightBench is the benchmark name. Scales tested 4-48 px. | https://arxiv.org/abs/2606.07861 | 2026-12-01 |
| 2505.21531: LLM high-level plans 4.5-4.7/5; body-part placement 50-75% (best 73.5%); best whole-body 3.29/5 vs 4.57 oracle | animation_clips | VERIFIED. Tables: BPPA best 73.52% (Claude 3.5 Sonnet, hierarchical); Llama-3.1-70B 52.60%; WBS 3.29 vs oracle 4.57 (human-rated). HPS top models 4.57-4.68. Scope: 2024-era models (Claude 3.5 Sonnet, GPT-4o), human avatars, 20 motions. "Timing in whole/half seconds" not checked in text. | https://arxiv.org/html/2505.21531v2 | 2026-12-01 |
| 2408.10453 Kubrick: VLM reviewer; max 15 iterations; RAG cut average iterations 20.25 to 11.90; reviewer misreads subtle 3D; human-in-loop helps | animation_clips | PARTLY CORRECTED. VERIFIED: "reduces the average iterations ... from 20.25 to 11.90"; reviewer "may generate incorrect understanding of subtle 3D visual information"; "minor human-in-the-loop involvement will increase the successful rate". NOT FOUND: the value 15 for the iteration cap (the algorithm has a "maximum review iteration" parameter, no number found in the text; an average of 20.25 is also inconsistent with a cap of 15). Drop "max 15". | https://arxiv.org/html/2408.10453v2 | 2026-12-01 |
| 2604.17807 Re2MoGen; 2406.10740 MLLM keyframe designer | animation_clips | VERIFIED as existing and on topic (Re2MoGen: MCTS keyframe planning + RL refinement; 2406.10740 is "FreeMotion", MLLM "keyframe designer and animator"). Notes correctly mark content unread. | https://arxiv.org/abs/2604.17807, https://arxiv.org/abs/2406.10740 | 2026-12-01 |

### Inferences
- No arXiv ID in the notes is fake or points to a different paper. The risk is version drift and missing scope, not hallucination.
- The AGENTS.md paper still supports "keep instruction files short and avoid repository overviews", but the safest current quote is v3's: context files do not generally improve success and cost over 20% more.

### Gaps
- I did not read full texts beyond the targeted numbers. 2505.21531 "timing in whole/half seconds" and Kubrick "no with/without-review metrics" were not confirmed.

## 2. Modrinth AI content policy: exact wording, and do textures and models need disclosure?

### Takeaway
The rules and announcement are as the notes say on the core points (announced 2026-08-13, 45-day grace ended 2026-09-27, AI images banned from project pages, primarily/entirely AI projects not publishable). Textures and models are not named in any Modrinth page. The support article's rule of thumb is stricter than section 6.1: if AI "has generated assets", disclose.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| (a) Disclosure when "a large share of code is AI output" | agent_coding_quality | CORRECTED. Rule 6.1: "a substantial portion of the project's code is a product of AI output". Also required when the project includes "any assets that are primarily or entirely a product of AI output", when design/functionality relies on generative AI, and when any page element relies on it. | https://modrinth.com/legal/rules | 2026-12-01 |
| (b) Projects primarily or entirely AI output may not be published; AI-assisted allowed if human contributed in a primary and significant way | all four policy notes | VERIFIED. Rule 6.2: "may not be published publicly if the contents are primarily or entirely a product of AI output." Announcement: AI-assisted projects "where the human creator contributed in a primary and significant way, are allowed." Support article adds such projects can usually stay unlisted. | https://modrinth.com/legal/rules ; https://modrinth.com/news/article/ai-policy-and-disclosures/ ; https://support.modrinth.com/en/articles/16551575 | 2026-12-01 |
| (c) Textures/models: news article does not name them; support page says AI "textures, models, or logos" must be disclosed | bedrock_models_marketplace | FALSE for the support-page part. I searched the raw support article text: no "texture", no "logo"; "model" appears only as "TTI models". Neither rules, announcement nor support article names textures or models. They fall under "assets". The support article says: if generative AI "has generated assets, entire classes, translations ... you must disclose". | https://support.modrinth.com/en/articles/16551575 | 2026-12-01 |
| (d) AI images banned from icon, banner, gallery, description | agent_coding_quality, pixel_art_textures, bedrock_models_marketplace, ai_art_pipeline | VERIFIED with additions. Rule 6.2: "No images uploaded to a gallery, icon, description, or any other part of a project page" may be AI-created or AI-derived. Banners are named in the announcement summary and in the support article ("icons, banners, and other branding assets"). Support article also covers changelogs and says AI images must never replace in-game screenshots. | https://modrinth.com/legal/rules ; https://support.modrinth.com/en/articles/16551575 | 2026-12-01 |
| (e) Announced 2026-08-13; grace period to 2026-09-27 (45 days) | all | VERIFIED. "Posted on August 13, 2026"; "The 45-day grace period ends on September 27, 2026." Rules page "Last modified: August 13, 2026". Support article written 24 Aug 2026. | https://modrinth.com/news/article/ai-policy-and-disclosures/ | 2026-12-01 |
| Weekly uploads rose from about 2,500 to over 5,000 | agent_coding_quality | VERIFIED. Submissions went from "about 2,500 per week" at the start of the year to "over 5,000 per week". | https://modrinth.com/news/article/ai-policy-and-disclosures/ | 2026-12-01 |
| Forks must be sufficiently divergent | agent_coding_quality | CORRECTED. Not in the AI announcement. Rules section 4 (re-uploads) defines forks as copies that "have diverged substantially from the original project". It is a general re-upload rule, not part of the AI policy. Support article adds: forks of primarily AI content may not be published. | https://modrinth.com/legal/rules | 2026-12-01 |
| "section 6.1 requires disclosure for projects with assets primarily or entirely AI; the disclosure list says 'substantially'" | ai_art_pipeline | VERIFIED in substance; "substantial" applies to code, "primarily or entirely" to assets. | https://modrinth.com/legal/rules | 2026-12-01 |

### Inferences
- Resolution of the note disagreement: no Modrinth page names textures or models. Under rule 6.1, an asset triggers disclosure when it is "primarily or entirely" AI output; under the support article's rule of thumb, any AI-generated asset triggers disclosure. An AI draft that code then snaps to grid is "derived from" AI output. The safe practice: disclose any shipped asset that passed through an image model; code-composited recolours of existing art do not trigger it.
- The code rule ("substantial portion of the project's code") almost certainly applies to Nublar, since agents write most code.

### Gaps
- Modrinth does not say how it measures "substantial" or "primary and significant".

## 3. Nexus Mods, CurseForge, Steam, itch.io

### Takeaway
Nexus and CurseForge are as described, with small date and label fixes. Steam's primary wording is broader than the ai_art_pipeline note says: it covers player-facing content made "with the help of AI tools". itch.io's current guideline now asks all projects to tag generative AI use.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| Nexus: mandatory disclosure for new uploads from 2026-11-03; no outright ban; 60-day grace to 2027-01-02; user filters | agent_coding_quality | VERIFIED. Post dated "03 November 2026": "We won't introduce an outright ban"; disclosure "mandatory when uploading a new mod"; grace period "ends on 2nd January 2027"; filter controls on game pages and homepage. | https://www.nexusmods.com/news/15654 | 2026-12-01 |
| Nexus announced 2026-11-04 | ai_art_pipeline | CORRECTED. Announcement is 3 Nov 2026; 4 Nov is the GamingOnLinux article date. | https://www.nexusmods.com/news/15654 | 2026-12-01 |
| Three labels: AI-Generated Content, AI Media, AI Assisted | agent_coding_quality | CORRECTED (reword). The post names existing "tags for AI-generated and AI-assisted mods"; "AI Media" appears only inside a quoted user comment. Say "AI tags (AI-generated, AI-assisted and related)". | https://www.nexusmods.com/news/15654 | 2026-12-01 |
| AI-assisted mods must explain how and where AI was used; misleading AI images banned; AI-tagged mods got 2.13% of donation points | ai_art_pipeline | VERIFIED. "public explanation of how and where AI was used"; AI images passed off as in-game shots are against guidelines; "AI-Generated Content" tag got "2.13% of all Donation Points" this year. | https://www.nexusmods.com/news/15654 | 2026-12-01 |
| CurseForge: only a disclaimer rule for AI-modified showcase images | ai_art_pipeline, pixel_art_textures, bedrock_models_marketplace | VERIFIED. Moderation Policies, "AI Misleading Content Disclosure": AI-modified showcase images that may misrepresent the mod need "a clear and visible disclaimer". No rule on AI textures, models or code found on that page. | https://support.curseforge.com/support/solutions/articles/9000197279 | 2026-12-01 |
| Steam: disclosure covers player-facing AI content; efficiency tools (coding assistants) exempt; rules rewritten 2026-01-17 | agent_coding_quality | VERIFIED for the rule; date partly. Steamworks: "Efficiency gains through the use of these tools is not the focus"; covers content "that ships with your game, and is consumed by players". The 17 Jan 2026 date is the VGC article date; Valve's page shows no date. | https://partner.steamgames.com/doc/gettingstarted/contentsurvey | 2026-12-01 |
| Steam: disclosure required for assets made "entirely" by generative AI | ai_art_pipeline | CORRECTED. Primary wording: Pre-Generated content is content "created with the help of AI tools during development". "Entirely" is not the test. | https://partner.steamgames.com/doc/gettingstarted/contentsurvey | 2026-12-01 |
| itch.io: asset creators must tag generative AI; edited AI output still counts; untagged lose indexing (late 2024) | agent_coding_quality, ai_art_pipeline | CORRECTED/UPDATED. Current Quality Guidelines ask any project to "accurately tag your project if it contains materials produced by generative AI"; strict enforcement for "game asset, soundtrack, physical game, comic, and book pages"; untagged may be delisted. "Edited output still counts" is from press coverage, not this page. | https://itch.io/docs/creators/quality-guidelines | 2026-12-01 |

### Inferences
- Across Modrinth, Nexus, Steam and itch.io, the common line is: disclose shipped AI content and do not use AI images that misrepresent the product. Coding-assistant use is exempt only on Steam; on Modrinth, code itself is covered.

### Gaps
- No official CurseForge rule on AI code or assets beyond the image disclaimer. Planet Minecraft and Marketplace not checked (not in scope).

## 4. METR, DORA, curl, Ghostty, Godot

### Takeaway
METR 2025 and Ghostty are exact. The METR follow-up is misreported by omission. DORA's wording on instability and "amplifies" is not on Google's page. curl's end date is right, the "8x" figure is not in the cited sources. Godot quotes are partly from a non-maintainer.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| METR 2025: 19% slowdown; devs believed 20% faster | agent_coding_quality | VERIFIED (see arXiv row 2507.09089). | https://metr.org/blog/2025-07-10-early-2025-ai-experienced-os-dev-study/ | 2026-12-01 |
| METR follow-up (Feb 2026, from Aug 2025): about -4% time (CI -15% to +9%); selection effects obscure the true figure | agent_coding_quality | CORRECTED. Two figures: returning original developers "-18% with a confidence interval between -38% and +9%"; new recruits "-4%, with a confidence interval between -15% and +9%". Negative means less time (faster), on the same scale as the 2025 "+19%". 57 developers, 800+ tasks. METR: "the true speedup could be much higher" because of selection; calls its data "very weak evidence". Both intervals include zero. | https://metr.org/blog/2026-02-24-uplift-update/ | 2026-12-01 |
| DORA 2025: about 90% use AI; linked to higher throughput; instability remains; AI "amplifies" strengths and dysfunctions | agent_coding_quality | PARTLY VERIFIED. Google's post (23 Sep 2025): adoption "surged to 90%"; AI "now linked to higher software delivery throughput". The page does not say "instability" (it says the challenge of software working "as intended" remains) and uses "mirror and a multiplier", not "amplifier". The notes already flag instability as secondary. | https://blog.google/technology/developers/dora-report-2025/ | 2026-12-01 |
| curl ended its bug bounty on 2026-01-31 | agent_coding_quality | VERIFIED. Stenberg (26 Jan 2026): program "officially stops on January 31, 2026"; reasons include "AI slop". He also says the confirmed-report rate fell below 5% in 2025. | https://daniel.haxx.se/blog/2026/01/26/the-end-of-the-curl-bug-bounty/ | 2026-12-01 |
| volume about 8x normal by July 2025 | agent_coding_quality | UNVERIFIABLE. Not in Stenberg's post (it gives no multiplier) nor in The Register article. Tried both cited pages. | https://www.theregister.com/2026/01/21/curl_ends_bug_bounty/ | 2026-12-01 |
| Ghostty AI_POLICY: disclose all AI use and the tool; human must explain the change; AI issue text edited for verbosity; no AI media; denounce list; maintainers exempt; reasons | agent_coding_quality | VERIFIED. "All AI usage in any form must be disclosed"; "If you can't explain what your changes do ... do not contribute"; "No AI-generated media is allowed"; "Bad AI drivers will be denounced"; "Maintainers are exempt"; burden of validation on the maintainer. The file also says Ghostty "is written with plenty of AI assistance". | https://raw.githubusercontent.com/ghostty-org/ghostty/main/AI_POLICY.md | 2026-12-01 |
| Godot maintainers call AI PRs "draining and demoralizing"; objections: changes don't hold together, wordy descriptions, submitters can't explain; no Godot policy named | agent_coding_quality | CORRECTED (attribution). Only Rémi Verschelde is quoted as a Godot maintainer ("draining and demoralizing"). "changes often make no sense" and "extremely verbose" are from Adriaan de Jongh (Hidden Folks director), not a maintainer. No Godot policy named: VERIFIED. | https://www.theregister.com/2026/02/18/godot_maintainers_struggle_with_draining/ | 2026-12-01 |
| Coolify "Anti Slop" Action could have closed 98% of slop PRs (maker claim) | agent_coding_quality | VERIFIED as the developer's own claim. | same URL | 2026-12-01 |

### Inferences
- The METR follow-up does not support "AI makes experienced devs slower" any more; it supports "the effect is uncertain and self-reports are unreliable".

### Gaps
- Stenberg's chart image was not read, so a volume multiplier may exist there in graphic form only.

## 5. Blockbench Minecraft Style Guide, Faithful guideline

### Takeaway
Every Blockbench rule quoted in the notes is on the page. Faithful's colour wording is exactly "more or less than 10 colours", which supports the notes' point that the project guide over-reads it.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| Mixels: elements under 1 px or overly inflated; "notable exception of slightly inflated elements" | bedrock_models_marketplace, pixel_art_textures | VERIFIED. "Minecraft art, generally speaking, does not allow mixels". | https://www.blockbench.net/wiki/guides/minecraft-style-guide | 2026-12-01 |
| Element count as low as possible while still accurately depicting; no numeric cap | bedrock_models_marketplace | VERIFIED. No number on the page. | same | 2026-12-01 |
| Stairs for slants avoided; rotation "needs to be justified"; adjacent rotated elements forming a curve discouraged | bedrock_models_marketplace | VERIFIED. | same | 2026-12-01 |
| Sphere/cylinder becomes a single element; thin parts as one plane with transparent pixels | bedrock_models_marketplace | VERIFIED. "a single large element with certain pixels strategically being fully transparent". | same | 2026-12-01 |
| Light from top left; top/front brighter than bottom/back; top "noticeably brighter" | pixel_art_textures, bedrock_models_marketplace | VERIFIED. "the top face will be noticeably brighter than the bottom face". | same | 2026-12-01 |
| Item outline "significantly darker" | pixel_art_textures | VERIFIED. | same | 2026-12-01 |
| 1 texture pixel = 1 unit, no squash/stretch; recognisable beats scale; block 16 px, pixel 6.25 cm | both | VERIFIED. | same | 2026-12-01 |
| Midtone, then one shadow and one highlight; faults: pillow, banding, pancake, noise, jaggies, dithering; 3x3 wall tiling check | pixel_art_textures | VERIFIED. "creating a wall of 3x3 blocks". | same | 2026-12-01 |
| Faithful: palette "limited to more or less than 10 colours" (ambiguous; 32x redraws) | pixel_art_textures | VERIFIED. Exact: "keep the palette limited to more or less than 10 colours." Page notes that the Art Director Council can approve exceptions. Applies to the 32x pack. | https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines | 2026-12-01 |
| Faithful: avoid lone pixels (no same-colour neighbour); darkest/lightest not touching; bands 1-2 px; no large single-colour areas; animated textures exempt; 2 px lines become 1 px; per-material dithering; mixel-faces | pixel_art_textures | VERIFIED. "try to avoid lone pixels, as in the ones that do not border other ones of the same colour". It is a "Tips" item, not a hard rule. | same | 2026-12-01 |

### Inferences
- The project guide's "more than about 10 colours" hard limit is not backed by Faithful's wording. Faithful's lone-pixel line is a tip, so the project's measured tolerance band is consistent with it.

### Gaps
- None for these rows.

## 6. Microsoft Learn claims

### Takeaway
All four Learn claims are on the pages, with one scope note: the distance-driven cosine walk is from the Bedrock vanilla resource pack (`quadruped.animation.json`), not Java Edition.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| Bedrock Box UV "will only use full numbers and will round down"; keep cube sizes whole; half/quarter position increments | bedrock_models_marketplace | VERIFIED. "make sure the size of cubes sticks to full numbers." Page ms.date 2025-04-16, updated 2025-08-19 (note says "dated 2025-08"; fine). | https://learn.microsoft.com/en-us/minecraft/creator/documents/entitymodelingandanimation | 2026-12-01 |
| Bones: root bone, snake_case, unique; pivots; mirror limbs; Blockbench third-party; "Minecraft doesn't like high-resolution images"; 16x default | bedrock_models_marketplace | VERIFIED. "Each bone name has to be unique". | same | 2026-12-01 |
| Vanilla quadruped walk is a distance-driven Molang cosine (`cos(anim_time*38.17)*80`, opposite signs on diagonal pairs) | animation_clips | VERIFIED, scope Bedrock. Example has `"anim_time_update": "query.modified_distance_moved"` and `Math.cos(query.anim_time * 38.17) * 80.0` with leg0/leg3 positive, leg1/leg2 negative. "Feet cannot slide" is the note's own inference. | https://learn.microsoft.com/en-us/minecraft/creator/documents/animations/animationsoverview | 2026-12-01 |
| Channels added per axis then converted; pre/post values; degrees X-then-Y-then-Z; names start with a letter, alphanumerics, underscores, periods; missing bones ignored | animation_clips | VERIFIED. | same | 2026-12-01 |
| Particles: "The base texture is white, which is a great starting point for tinting particles"; gradient with random interpolant; steady 30/s max 100; size is radius; randomise lifetime for slow fade; 128x128 atlas with 8x8 cells; client-side only; Snowstorm shows FPS and count | vfx_particles | VERIFIED, all eight points, exact wording present. Bedrock only. | https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects | 2026-12-01 |

### Inferences
- Learn pages are Bedrock tutorials. Whole-number cube sizes are an engine limit only under Bedrock Box UV; for GeckoLib Java it is a style choice (the notes already say so).

### Gaps
- None for these rows.

## 7. NeoForge and Fabric 26.x claims

### Takeaway
All checked platform claims are correct. Two wording fixes: "JDK 21 to 25" means the JDK was upgraded from 21 to 25 (floor 25), and Fabric says Yarn is "no longer officially supported", not "discontinued".

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| 26.1: vanilla deobfuscated, official Mojang names; "JDK 21 to 25"; JEP 447 statements before super | mod_java_practice | VERIFIED with wording fix. Primer: "the Java Development Kit has been upgraded from 21 to 25"; vanilla "returned to being deobfuscated". Floor is 25. | https://docs.neoforged.net/primer/docs/26.1/ | 2026-12-01 |
| Fabric 26.1: first unobfuscated; Yarn no longer officially supported; Loom 1.15, Gradle 9.4.0; plugin `net.fabricmc.fabric-loom`; implementation/compileOnly; remapJar becomes jar; IntelliJ 2025.3+ for mixins; Fabric API renames/removals; `fabric` mod id gone | mod_java_practice | VERIFIED. "Yarn is no longer officially supported by Fabric"; "Minecraft 26.1 requires Java 25 minimum for the Gradle JVM". | https://fabricmc.net/2026/03/14/261.html | 2026-12-01 |
| Class tweakers: successor name of access wideners; Loader 0.18.0 and Loom 1.12; vanilla classes only | mod_java_practice | VERIFIED. "Class tweakers, formerly known as access wideners". Note: the Gradle key is still `accessWidenerPath`. | https://docs.fabricmc.net/develop/class-tweakers/ | 2026-12-01 |
| `RegisterClientPayloadHandlersEvent` (physical client only); handlers on main thread by default; `HandlerThread.NETWORK`; `enqueueWork` exceptions swallowed; 1 MiB to client, under 32 KiB to server | mod_java_practice | VERIFIED. "at most 1 MiB"; "less than 32 KiB". Docs version 26.1. | https://docs.neoforged.net/docs/networking/payload/ | 2026-12-01 |
| Each particle group holds up to 16,384 particles and evicts the oldest; `RegisterParticleGroupsEvent`; `registerSpriteSet`/`registerSpecial`; "Failed to load description"; `PARTICLE_SNIPPET` | vfx_particles | VERIFIED. "Each group can queue up to 16,384 particles, evicting the oldest once full." Docs version 26.1. | https://docs.neoforged.net/docs/rendering/particles | 2026-12-01 |
| GameTest: `data/<ns>/test_instance/*.json` or `RegisterGameTestsEvent`; `runGameTestServer` exit code = failed required tests; `TimeOfDay` became `ClockTime` | mod_java_practice | VERIFIED. "returns an exit code of the number of required, failed Game Tests". Primer lists `$TimeOfDay -> $ClockTime, not one-to-one`. | https://docs.neoforged.net/docs/misc/gametest/ | 2026-12-01 |
| Fabric: server game tests in `build`; client tests via `runClientGameTest`; `runProductionClientGameTest` with `useXVFB`; network synchronizer flag | mod_java_practice | VERIFIED. | https://docs.fabricmc.net/develop/automatic-testing | 2026-12-01 |

### Inferences
- NeoForge docs pages read are the 26.1 versions; the project is on 26.2. Re-check event names at each port.

### Gaps
- vfx_particles' 26.2 `ParticleEngine`/`ParticleLimit` claims and Fabric particle docs were not in the requested list and were not re-checked.

## 8. Vanilla particle code (Minecraft 26.2, decompiled, lookup server)

### Takeaway
All campfire, terrain and Particles-setting claims match the 26.2 classes. One precision fix: the terrain sub-square offset is a continuous random value, not a snapped quarter.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Source | Checked |
|---|---|---|---|---|
| Campfire smoke picks a random sprite (`sprites.get(random)`), not by age | vfx_particles | VERIFIED. Both `CosyProvider` and `SignalProvider` pass `this.sprites.get(random)`; no `setSpriteFromAge` in the class. | `net.minecraft.client.particle.CampfireSmokeParticle`, MC 26.2 | 2026-12-01 |
| Translucent layer; scale x3; setSize 0.25; lifetime `rand(50)+80` (cosy) or `+280` (signal); gravity 3.0E-6; alpha 0.9/0.95; fades last 60 ticks by 0.015/tick; jitter rand/5000 | vfx_particles | VERIFIED. Exact lifetime range is 80-129 ticks (cosy) and 280-329 (signal); "80-130" is a rounding. `getLayer()` returns `Layer.TRANSLUCENT`. | same | 2026-12-01 |
| Terrain/block-break: 0.6 grey times block tint; `quadSize /= 2`; gravity 1.0; random 1/4 x 1/4 crop with `uo`,`vo` random 0-3 divided by 4; layer by sprite | vfx_particles | CORRECTED (precision). All values match, but `uo = random.nextFloat() * 3.0F` is a continuous float in [0,3), so the quarter-size crop sits at any offset, not on a 4x4 grid. Layer from `Layer.bySprite(sprite)`. | `net.minecraft.client.particle.TerrainParticle`, MC 26.2 | 2026-12-01 |
| Three Particles settings ALL / DECREASED / MINIMAL in `net.minecraft.server.level` | vfx_particles | VERIFIED. Enum `ParticleStatus` with those three values in that package. "Part of ClientInformation" was not re-checked. | `net.minecraft.server.level.ParticleStatus`, MC 26.2 | 2026-12-01 |
| Explode family: grey `0.7+rand*0.3`; `quadSize = 0.1*(rand*rand*6+1)`; lifetime `16/(rand*0.8+0.2)+2`; gravity -0.1; friction 0.9; jitter 0.05; OPAQUE; frame by age | vfx_particles | VERIFIED. | `net.minecraft.client.particle.ExplodeParticle`, MC 26.2 | 2026-12-01 |
| `SingleQuadParticle` default quadSize 0.1-0.2 blocks, white, alpha 1 | vfx_particles | VERIFIED. `0.1F * (rand*0.5F+0.5F) * 2.0F`. | `net.minecraft.client.particle.SingleQuadParticle`, MC 26.2 | 2026-12-01 |

### Inferences
- "OPAQUE layer means hard-edged cutout with no partial alpha" is an inference about the render pipeline; I did not read the pipeline definition.

### Gaps
- `BaseAshSmokeParticle` and `ParticleEngine` were not re-read.

## 9. Attributions the notes themselves flagged as doubtful

### Takeaway
Frey/GDC 2017 is right. The Horizon "6 and 12 frames" figure has no source. The Steam "53%" figure now has a traceable method but is observational. GitClear numbers are real but are "changes", with mixed baseline years.

### Cited Findings

| Claim as written in the notes | Note | Verdict | Primary URL | Checked |
|---|---|---|---|---|
| Quadruped talk is Gwen Frey, The Flame in the Flood, GDC 2017 (not 2016); boar rigid spine, wolf procedural spine, no transition clips | animation_clips | VERIFIED. Article (24 Jul 2017) on Frey's GDC 2017 talk; "without the need for transition animations". | https://gamedeveloper.com/art/video-animating-pups-boars-other-quadrupeds-in-i-the-flame-in-the-flood-i- | 2026-12-01 |
| Horizon (Richard Oud, GDC 2018): body follows head 6 frames later, tail 12 frames later | animation_clips (from earlier repo report) | UNVERIFIABLE. Speaker and year VERIFIED (Richard Oud, GDC 2018). The Game Developer article has no frame offsets; the talk itself is behind GDC Vault. Treat the numbers as unsourced. | https://gamedeveloper.com/art/video-breathing-life-into-the-machines-of-i-horizon-zero-dawn-i- | 2026-12-01 |
| FineSightBench ~12 px | ai_art_pipeline | VERIFIED (section 1). | https://arxiv.org/abs/2606.07861 | 2026-12-01 |
| PixelBench | ai_art_pipeline | VERIFIED (section 1). | https://arxiv.org/abs/2611.20628 | 2026-12-01 |
| Steam: AI-disclosing games get about 53% fewer reviews (method unread) | ai_art_pipeline | CORRECTED (now sourced, reword). PC Gamer (21 Jun 2026) reports a Game Oracle blog by analyst Ross Burton: 9,879 games released Jan-Oct 2025, 17.9% disclosed AI. "After controlling for publisher, developer experience, and game type" disclosers saw "a ~53% reduction in reviews". Uncontrolled gap was small (median rating ~4% higher for non-AI games with 100+ reviews). Observational, one market-data vendor, not peer reviewed; paid games only. | https://www.pcgamer.com/software/ai/data-analyst-finds-ai-stigma-on-steam-can-reduce-the-number-of-reviews-a-game-gets-by-around-53-percent-and-the-reviews-it-does-get-are-more-negative/ | 2026-12-01 |
| GitClear 2026: 623M changed lines; duplication +81%; refactoring -70% (2025 report); two-week churn +15%; error-masking +47% | agent_coding_quality | CORRECTED (precision). The 2026 page says "623 million analyzed changes from 2023-2026" (changes, not lines). Refactoring line moves "down 70%" is in this 2026 page, against 2022 levels; duplication +81% is against a 2023 index. Churn +15% and error-masking +47% VERIFIED. GitClear sells code-analytics products (pricing page on the same site). | https://www.gitclear.com/the_ai_code_quality_maintainability_gap | 2026-12-01 |

### Inferences
- The 53% figure is usable only as "one vendor's observational analysis of paid Steam games"; it does not transfer to free mods.

### Gaps
- GDC Vault talks (Oud, Rosen) not reachable without login.

## 10. What must the report drop, reword, or may state plainly?

### Takeaway
No paper must be dropped for not existing. Drop three unsourced numbers. Reword about a dozen rows for version, scope or attribution. The platform rules, docs claims and vanilla-code numbers are safe.

### Cited Findings

(a) Claims the report must DROP
- curl "AI report volume about 8x normal by July 2025": not in either cited source — [Stenberg](https://daniel.haxx.se/blog/2026/01/26/the-end-of-the-curl-bug-bounty/), [The Register](https://www.theregister.com/2026/01/21/curl_ends_bug_bounty/).
- Horizon "body follows head 6 frames, tail 12 frames": no reachable source — [Game Developer](https://gamedeveloper.com/art/video-breathing-life-into-the-machines-of-i-horizon-zero-dawn-i-).
- Kubrick "max 15 iterations": number not in the paper — [arXiv 2408.10453](https://arxiv.org/html/2408.10453v2).
- "Modrinth support page says AI textures, models, or logos must be disclosed": the page contains no such words — [Modrinth support](https://support.modrinth.com/en/articles/16551575).
- "Modrinth: forks must be sufficiently divergent" as part of the AI policy (it is a general re-upload rule; keep only if stated as such) — [Modrinth rules](https://modrinth.com/legal/rules).

(b) Claims the report must REWORD
- AGENTS.md study: cite v3 wording ("does not generally improve task success", cost "over 20% on average", repository overviews not helpful; useful for non-standard practices); venue is an ICLR 2026 workshop poster — [arXiv 2602.11988](https://arxiv.org/abs/2602.11988), [ICLR](https://iclr.cc/virtual/2026/10018749).
- SWE-agent 18.0% vs 15.0%: a syntax-error edit guard, not a style linter — [arXiv 2405.15793](https://arxiv.org/html/2405.15793v3).
- METR follow-up: give both figures (-18% returning, -4% new; negative = faster; both CIs cross zero) and METR's "very weak evidence" caveat — [METR](https://metr.org/blog/2026-02-24-uplift-update/).
- DORA 2025: "90% adoption; linked to higher throughput; 'mirror and multiplier'"; do not attribute "instability" to Google's page — [Google](https://blog.google/technology/developers/dora-report-2025/).
- Cross-model review studies: add scope (LiveCodeBench, reviewer cannot run tests; single-author planted-error study, data on request; Codex self-review also helped) — [2607.21656](https://arxiv.org/abs/2607.21656), [2610.01471](https://arxiv.org/abs/2610.01471).
- Agent-written tests: six models observed, four in the intervention — [2602.07900](https://arxiv.org/abs/2602.07900).
- LLM motion paper: state 2024-era models and human avatars — [2505.21531](https://arxiv.org/html/2505.21531v2).
- Modrinth code threshold: "substantial portion", not "large share"; textures and models not named, fall under "assets"; support article: if AI "has generated assets", disclose — [rules](https://modrinth.com/legal/rules), [support](https://support.modrinth.com/en/articles/16551575).
- Nexus: announced 3 Nov 2026; tags named are AI-generated and AI-assisted — [Nexus](https://www.nexusmods.com/news/15654).
- Steam: covers player-facing content "created with the help of AI tools", not only "entirely" AI — [Steamworks](https://partner.steamgames.com/doc/gettingstarted/contentsurvey).
- itch.io: current guideline asks all projects to tag; strict for assets — [itch.io](https://itch.io/docs/creators/quality-guidelines).
- Godot: only Rémi Verschelde is the maintainer quoted; other quotes are from a game studio director — [The Register](https://www.theregister.com/2026/02/18/godot_maintainers_struggle_with_draining/).
- Steam 53%: say "one vendor's controlled observational analysis of 9,879 paid games" — [PC Gamer](https://www.pcgamer.com/software/ai/data-analyst-finds-ai-stigma-on-steam-can-reduce-the-number-of-reviews-a-game-gets-by-around-53-percent-and-the-reviews-it-does-get-are-more-negative/).
- GitClear: "623 million analyzed changes"; refactoring -70% vs 2022 — [GitClear](https://www.gitclear.com/the_ai_code_quality_maintainability_gap).
- NeoForge JDK: "upgraded from 21 to 25" (floor 25); Fabric Yarn "no longer officially supported" — [primer](https://docs.neoforged.net/primer/docs/26.1/), [Fabric](https://fabricmc.net/2026/03/14/261.html).
- Terrain particle crop offset is continuous, not a 4x4 grid; campfire lifetime 80-129 ticks — MC 26.2 `TerrainParticle`, `CampfireSmokeParticle` (lookup server).
- Vanilla distance-driven cosine walk: say Bedrock vanilla resource pack — [Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/animations/animationsoverview).

(c) Claims SAFE to state plainly
- All 16 arXiv IDs exist and match their described topics; TDFlow 88.8%/69.8%/94.3%; Claude-reviews-Codex 71.6% to 89.7%; 56.7% vs 42.7%; FineSightBench 12 px; METR 2025 19% slowdown; SWE-agent 18.0 vs 15.0 (with the scope above); static-analysis loop gains; self-correction paper.
- Modrinth: announced 13 Aug 2026; grace ended 27 Sep 2026; AI images banned on all project-page images incl. icon, gallery, description, banners/branding; primarily or entirely AI projects not publishable; AI-assisted allowed with primary and significant human contribution plus disclosure; asset disclosure at "primarily or entirely"; uploads 2,500 to 5,000+ per week.
- Nexus: no ban; mandatory disclosure for new uploads; 60-day grace to 2 Jan 2027; "how and where" explanation for AI-assisted; misleading AI images against rules; 2.13% of donation points.
- CurseForge: only an AI-showcase-image disclaimer rule.
- Steam: coding/efficiency tools are not the focus of disclosure.
- curl bounty ended 31 Jan 2026; Ghostty policy content as quoted; Godot "draining and demoralizing" (Verschelde); Coolify 98% as maker claim.
- Blockbench guide rules (mixels, element count, justified rotation, single element for spheres/cylinders, transparent planes for thin parts, top-left light, top noticeably brighter, item outline significantly darker, 1 px = 1 unit, recognisable beats scale, 3x3 wall); Faithful "more or less than 10 colours" and the lone-pixel tip.
- Learn: Box UV whole numbers; bone naming; Bedrock particle white base for tinting.
- NeoForge/Fabric: 26.1 unobfuscated, Java 25, Loom 1.15 / Gradle 9.4.0, plugin and configuration renames, class tweakers (Loader 0.18.0, Loom 1.12), `RegisterClientPayloadHandlersEvent`, 1 MiB / 32 KiB, 16,384-per-group cap, `test_instance` JSON, `runGameTestServer` exit code, `runClientGameTest`.
- Vanilla 26.2: campfire smoke random sprite, translucent, 60-tick fade; terrain 0.6 times tint, half size; ParticleStatus ALL/DECREASED/MINIMAL; explode/poof numbers.
- Gwen Frey, GDC 2017.

### Inferences
- The highest-cost errors for rule changes would have been: treating Steam's rule as "entirely AI" only, treating the AGENTS.md study's "developer files give a slight gain" as current, and using the METR follow-up as a -4% "slowdown". All three are corrected above.

### Gaps
- Claims not in the requested list (for example vfx_particles' 26.2 `ParticleLimit`, Fabric particle docs, Lithium CONTRIBUTING, Linux Foundation 25% and CodeRabbit 1.7x figures, Mojang no-gen-AI statement) were not re-verified.
