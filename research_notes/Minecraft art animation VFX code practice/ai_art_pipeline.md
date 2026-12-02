# AI-assisted pixel art and game-asset pipeline: state of the art, platform reality, and audit of the Nublar pipeline (research date 2026-12-01)

Method note: about 15 web calls. Many sources are vendor blogs; the field has almost no independent 16x16 measurements. Items older than mid-2025 are flagged. Read-only audit of: docs/minecraft-art-style-guide.md, .claude/rules/art-assets.md, gui.md, reports/Agent art tooling for Nublar.md (not repeated here), tools/ (art-check/sprite_sheet.py, concept-render, dcm2bb, client-gametest). No licensing questions raised.

## 1. Which AI methods give true-grid, palette-disciplined, style-consistent pixel art at 16x16 to 64x64?

### Takeaway
General image models (GPT-image, Nano Banana, Flux, SDXL, Midjourney) do not draw on a real grid. They draw a smooth picture that looks pixelated, so every serious workflow snaps to the grid and palette afterwards. Dedicated pixel models (Retro Diffusion, and tools built on it) are the only generators claimed to be grid-native, but no independent 16x16 head-to-head exists. At 16x16, code-drawn or edit-from-existing art is the only route where grid and palette hold by construction. Confidence: MEDIUM (consistent across sources, but sources are mostly vendors or practitioners).

### Cited Findings
- Failure modes of AI pixel art: misaligned grid, blurred pixel boundaries, too many colours, muddy downscale, stray noise. Root cause given: diffusion works in a continuous latent space with no concept of hard edges or fixed palettes. The author also wrote the unfake tool, so he is not neutral. Dated 2025-07-30 (edited 2025-08-09) - [jenissimo, DEV](https://dev.to/jenissimo/how-to-tame-your-ai-pixel-art-3pk5). Already cited in the project style guide as AI-PIXEL.
- Same fault list from a second, independent source (blurry borders, anti-aliased edges, uneven grid spacing) - [handsupmin, DEV](https://dev.to/handsupmin/why-ai-pixel-art-looks-fake-and-how-i-turned-it-into-real-pixel-art-5b1b). Confidence HIGH on the failure list.
- Nano Banana 2 raw output is usually 1024x1024, "almost" on a grid, pixel widths vary (about 6 and 7 px in the one sample), subtle colour variations appear, and a "32x32" prompt "sometimes works, sometimes gets ignored". The article never mentions 16x16, shows one sample, and is from a vendor that sells a fix. Dated 2026-03-19 - [SpriteCook blog](https://www.spritecook.ai/blog/nanobanana-pixel-art-for-games). Confidence MEDIUM-LOW.
- A third-party search summary reports one test of six generators where four held a square grid (Flare, Sunburst, GPT Image 2, Nano Banana Pro) and Nano Banana 2 drew a smooth illustration with grid lines over it. This is one anecdotal test; I did not open the primary page. UNVERIFIED as a benchmark. Lead: [depuschm pixel-forge](https://depuschm.github.io/pixel-forge) (search result only).
- Retro Diffusion (Scenario hosts it): RD Plus is trained at 256x256 or below, takes a palette image to limit colours, and takes an optional reference image with a strength setting. RD Tile and RD Animation support only fixed sizes per style (for example 32x32 tiles, 48x48 or 32x32 animation). The page states no 16x16 minimum and says enlarging past 256 can cause duplication or colour bleed. Undated ("updated 21 days ago") - [Scenario help](https://help.scenario.com/en/articles/retro-diffusion-models-the-essentials/). Vendor documentation, HIGH for what it says, silent on quality.
- Roundups say Retro Diffusion is "grid-native" down to 16x16 and PixelLab is a posing and animation workflow tool; a search summary found no head-to-head test of off-grid rate or palette adherence at 16x16. The roundups are affiliate-style. Confidence LOW. Lead: [Cinevva comparison](https://app.cinevva.com/guides/ai-pixel-art-generators), [Replicate on Retro Diffusion](https://replicate.com/blog/retro-diffusions-pixel-art-models-are-now-on-replicate).
- LLM-writes-pixels-as-code: PixelBench (arXiv, submitted 2026-11-16) has models draw pixel art through code-driven drawing tools, scored by humans and a judge validated against human preference. The abstract names one top model (a name I cannot verify) and no 16x16 result. I could not open the full text (file too large) - [arXiv abs 2611.20628](https://arxiv.org/abs/2611.20628). Confidence LOW for any conclusion beyond "the method is being benchmarked now". The earlier report found Asset Forge (32 to 64 px, fixed palette, calibrated judge) in a snippet only.
- Which approach pixel artists find closest to hand-made at 16x16: no source found. Community voices say AI output reads as 2D art made to look pixelated and that AI pixel art shows artefacts "that cannot happen" in a normal pixel workflow (forum comments, not data) - [HN discussion](https://news.ycombinator.com/item?id=50488244), [itch.io thread](https://itch.io/post/16047603). UNVERIFIED as a ranking.

### Inferences
- At 16x16 an image model draws roughly 60 to 64 image pixels per sprite pixel, so grid detection has little room to fail only if the model already drew coarse blocks. The failure is the invented detail, not the grid. (Inference; no 16x16 measurement exists.)
- The project's rule "generated draft, then own code puts it on the grid" matches every source. The weak spot is that nothing in the rules says which generator or which settings.

### Gaps
- No independent 16x16 benchmark of any generator. No evidence on which method artists rate closest to hand-made.

## 2. Post-processing and verification steps that matter most

### Takeaway
Order that sources agree on: detect true pixel size and offset, downscale to the grid first (not after palette work), then quantise to a fixed palette, then clean orphans and edges. Fixed-palette snap plus hard alpha fixes most tells; thin outlines and one-pixel highlights are what snapping loses. Confidence: MEDIUM-HIGH for the order; LOW for 16x16 behaviour.

### Cited Findings
- jenissimo algorithm: Sobel edge profiles on high-variance tiles to vote on pixel scale; test every offset to align the grid; Wu quantisation to merge colours; block downscale by dominant colour (leader must beat runner-up by more than 5%, else mean); optional morphological cleanup and a second quantise pass - [DEV, 2025-07-30](https://dev.to/jenissimo/how-to-tame-your-ai-pixel-art-3pk5).
- "Downscale to the true grid first, with nearest-neighbour, before touching palette or layout" appears in vendor guides - [SpriteCook](https://www.spritecook.ai/blog/nanobanana-pixel-art-for-games) (vendor), [Rangy](https://rangy.ai/blog/ai-pixel-art) (vendor; also says thin outlines and single-pixel highlights get lost). Medium.
- Open tools already in the earlier report: proper-pixel-art, Sprite Fusion Pixel Snapper (accepts `--palette`, `--pixel-size`; Scenario hosts a version - [Scenario Pixel Snapper](https://help.scenario.com/articles/1753861053-pixel-snapper-the-essentials)), unfake.js. Not repeated.
- Checks for verification (vision models are weak at small sizes): FineSightBench (June 2026) says perception saturates near 12 px per object and spatial reasoning stays weak at larger sizes - [arXiv 2606.07861](https://arxiv.org/abs/2606.07861). The earlier report already covers DiffSpot and interaction-scaling results. No benchmark of VLM judgement of 16x16 pixel art exists in my searches (search summary: none surfaced). UNVERIFIED that a VLM can judge 16x16 art.
- Style linter thresholds: the project has measured vanilla values (3 to 9 colours, hard alpha, 1 px outline). Verified in the style guide, not by me.

### Inferences
- The strongest checks are deterministic: palette count, distance to vanilla ramps, alpha 0/255, orphan pixels, an exact-grid test (upscale a sprite 16x and re-detect scale: must equal 16). A VLM only sees the 8x nearest-neighbour sheet beside real vanilla neighbours.
- Blind A/B against vanilla at in-game scale (human, 5 to 10 people) is the only test whose validity is not in doubt; no published protocol found.

### Gaps
- No open "vanilla-palette distance" or Minecraft-style linter found (consistent with the earlier report). Hue-shift enforcement tools: none found.

## 3. Does starting from an existing vanilla sprite beat text-to-image?

### Takeaway
Plausible and consistent with the vendor docs, but I found no measured comparison. Retro Diffusion and SpriteCook both offer reference and edit inputs; the project's "brief from nearest vanilla sprites" is in line with them. Confidence: LOW-MEDIUM.

### Cited Findings
- Retro Diffusion accepts a reference image with a strength setting - [Scenario help](https://help.scenario.com/en/articles/retro-diffusion-models-the-essentials/).
- SpriteCook separates style-guide images, one reference image and one edit target - SpriteCook MCP server instructions installed in this session (tool docs, not an evaluation).
- The one local-diffusion test in the earlier report (Z-Image img2img failing to give pixel art) is a counter-signal that img2img is not automatically a win. Already in the earlier report.
- Project evidence is local: "job H, 2026-11-30" worked when Codex was briefed from vanilla bundle sprites (art-assets.md). That is one trial.

### Inferences
- The strongest reference route is not a model at all: recolour, crop and composite from real files by code (already a project rule). Use the generator only for shape ideas.

### Gaps
- No A/B evidence that reference-conditioned generation beats text-to-image at 16x16.

## 4. Texturing cuboid models

### Takeaway
Nothing new found that beats the earlier report's recommendation (own code, masks computed from 3D position, recolours of existing skins). No published AI per-face texturing workflow for Blockbench cuboids at 16-32 px resolution that I could verify. Confidence: LOW (absence of evidence).

### Cited Findings
- The earlier report already covers mask design, noise and the Blockbench AO plugin.
- I ran no dedicated Blockbench-plugin search in this pass beyond the installed skills. UNVERIFIED that no AI texturing plugin exists.

### Gaps
- Per-face generation on a UV layout: no evidence either way. Large-creature skins at higher texture resolution: no source.

## 5. Community and platform reality (Minecraft and outside)

### Takeaway
Rules now converge on mandatory disclosure of shipped AI assets, bans on AI-made store-page images, and removal of "primarily or entirely AI" projects. Placeholder-only use is not named in any policy I read. Player reaction is a larger risk than the rules: disclosure measurably costs attention and false accusations occur.

### Cited Findings (Minecraft and modding)
- Modrinth content rules (announced 2026-08-13): section 6.1 requires "Contains AI-generated content" for projects with assets "primarily or entirely a product of AI output"; the disclosure list says "substantially". Section 6.2 bans AI-created images on project pages (icons, gallery, description). AI-assisted projects are allowed if the human contributed in a primary and significant way and disclosed. Entirely or primarily AI projects may not be published publicly. Grace period ended 2026-09-27 - [Modrinth news](https://modrinth.com/news/article/ai-policy-and-disclosures/). Primary source, HIGH. The article does not name textures; textures fall under "assets" presumably.
- CurseForge: only requires a visible disclaimer for AI-modified showcase images that may mislead; a user idea requests stricter filtering and I found no sign it was adopted - [CurseForge ideas CF-I-7917](https://curseforge-ideas.overwolf.com/ideas/CF-I-7917). MEDIUM (secondary summary of the support page; I did not open it).
- Mojang said it does not intend to use generative AI in developing Minecraft (reported 2025, exact date not shown) - [TechRadar](https://www.techradar.com/gaming/gaming-industry/minecraft-developer-rejects-generative-ai-its-important-that-it-makes-us-feel-happy-to-create-as-humans). It concerns Mojang's own development, not mods. I found no published Marketplace AI rule. UNVERIFIED.
- A Chinese-language post (March 2026) from a mod author claims an AI pixel-art training project scraped about 3,700 mod texture files without consent. Secondhand, UNVERIFIED - [bilibili post](https://www.bilibili.com/read/cv47120418). Maps to a risk of the community already being hostile to AI pixel-art data.

### Cited Findings (outside Minecraft) and how they map
- Steam (2026-01-17): disclosure now required for assets made entirely by generative AI, runtime-generated assets and AI marketing assets; "AI-assisted tools that speed up development" are exempt. Placeholder assets are not named - [OpenCritic](https://opencritic.com/news/25847/steam-quietly-changed-its-generative-ai-disclosure-requirements-for-developers). MEDIUM (secondary, based on a LinkedIn post).
  - Maps: a mod that ships only edited or recoloured real pixels with a few snapped drafts is on the "assisted" side by this logic. Does not transfer: Steam is a sales store with Valve's own rule text; mods have none.
- Steam player reaction: a game that discloses AI may get about 53% fewer reviews and more negative ones (one analyst; I could not read the method), and false AI accusations review-bomb human-made games - [PC Gamer headline](https://www.pcgamer.com/software/ai/data-analyst-finds-ai-stigma-on-steam-can-reduce-the-number-of-reviews-a-game-gets-by-around-53-percent-and-the-reviews-it-does-get-are-more-negative/), [PC Gamer, Shrine's Legacy](https://www.pcgamer.com/games/rpg/rpg-dev-pushes-back-against-steam-review-ai-accusations-we-poured-years-of-our-lives-into-this-game-and-only-worked-with-real-human-artists-on-everything). Confidence LOW-MEDIUM (headline only for the 53% figure).
  - Maps: label cost is real and an unlabelled discovery is worse. Does not transfer: mods are free, with no purchase decision, so the sales effect is weaker; the reputational effect on a Discord community is unmeasured.
- itch.io (late 2024, so older than mid-2025: possibly outdated): asset creators must fill a generative-AI disclosure field; edited AI output still counts; untagged assets lose browse indexing; a "No AI" tag exists - [PC Gamer](https://www.pcgamer.com/software/platforms/indie-distribution-platform-itch-io-now-requires-asset-creators-to-disclose-the-use-of-generative-ai-in-their-work), [Creative Bloq](https://www.creativebloq.com/3d/video-game-design/itch-ios-no-ai-tag-is-a-positive-step-in-the-battle-against-ai-slop).
  - Maps: "hand-edited AI output still counts" means a snapped draft is AI content for labelling. Does not transfer: the rule is for asset packs sold to other developers.
- Nexus Mods (announced 2026-11-04): no ban; all new uploads must disclose AI use and explain how and where; AI tags; existing mods by 2027-01-02; misleading AI images banned; AI-tagged mods got 2.13% of donation points - [GamingOnLinux](https://www.gamingonlinux.com/2026/11/nexus-mods-gets-stricter-on-ai-for-mods-but-no-outright-ban/page=1/). HIGH for the rules (reported by one outlet; PC Gamer also covers it, headline only).
  - Maps: closest peer to Modrinth; "explain how and where" is the disclosure norm to copy. Does not transfer: Nexus mods for single games are not a Minecraft-ecosystem platform.
- "AI slop" is also used as an insult without evidence, and creators are falsely accused - [Creative Bloq](https://creativebloq.com/ai/ai-slop-has-become-a-harmful-insult-hurled-around-with-no-evidence-game-developers-claim), [Plagiarism Today 2026-04-07](https://www.plagiarismtoday.com/2026/04/07/game-developer-falsely-accused-of-using-ai/). Search-summary level.
- Pixel-art community: gatekeeping on the term "pixel art" and objections mostly about training data, not output - [HN](https://news.ycombinator.com/item?id=50488244). Forum comments, LOW.
- What separates tolerated from "slop": no study found. Policy text (Modrinth, Nexus) points to: human primary contribution, disclosure, no AI page art, no misleading imagery. Inference only.

### Inferences
- Placeholder AI art shipped in a beta is covered by the Modrinth "assets" disclosure if substantial, and Modrinth explicitly allows AI-assisted work with disclosure. The risk is an unlabelled placeholder that reads as final. A visible per-asset "placeholder" label and a changelog line is cheap and consistent with Nexus's "explain how and where". No source documents how projects label placeholders. UNVERIFIED practice.
- Sprites made by recolouring and compositing real files by code are not "AI" at all; only drafts that pass through an image model are. A provenance column in the Art list (code-from-real / AI-draft-snapped / human) would make any disclosure statement exact.

### Gaps
- No Minecraft Marketplace AI policy; no CurseForge support-page text read; no Planet Minecraft policy checked; no Minecraft-specific controversy about AI-textured mods beyond one unverified post.

## 6. Honest quality ceiling

### Takeaway
No independent evidence ranks asset types by agent success. Sources agree on one split: simple, small, low-detail, single-material sprites are feasible after snapping; animated or high-detail art is where consistency fails. Confidence LOW (inferred from fault lists and one trial).

### Cited Findings
- Fault list (inconsistent grid, extra colours, soft edges) is worst on detailed images; "AI-generated content lacks consistency" - [80.lv, 2025-07-24](https://80.lv/articles/indie-devs-respond-to-ai-generated-pixel-art-fantasy-game-concept) (the article's own claim, no data). Possibly outdated.
- Retro Diffusion animation styles are fixed at set sizes and short loops only - [Scenario help](https://help.scenario.com/en/articles/retro-diffusion-models-the-essentials/).
- Project trial 2026-11-30: lead rejected black-outline flat pouches; a vanilla-based brief worked (job H). The style guide's "[trial]" tags say so.

### Inferences
- Reachable with agents: recolours, crops, particle sprites, GUI chrome from approved mock-ups, simple items from vanilla bases, small overlays. Needs a human: large-creature entity skins, hero items, anything animated, anything where silhouette identity is the point. This matches the project's existing "agents make only" list; the evidence supports it only weakly.

### Gaps
- No measured pass rate at vanilla quality for any asset type.

## 7. Audit of the Nublar agent-art pipeline

Legend: CONFIRMED = the evidence supports it. CONTRADICTED = the evidence argues against it or shows a flaw. MISSING = evidence suggests a step the pipeline lacks.

### CONFIRMED
- Existing art drawn from real files by code, never regenerated. Supported by every source: generators redraw each pixel and break the grid.
- Generator only drafts; own code snaps to grid, palette and hard alpha. Matches the whole snap-first literature (jenissimo, SpriteCook, Rangy).
- Hard alpha 0/255 for items and blocks, small opaque palettes, 1 px outline in the item's own ramp (style guide, measured locally).
- Text never in a sprite; game font only.
- Deterministic checks before model judging; a VLM sees upscaled sheets beside references (FineSightBench, earlier report).
- Disclosure is not yet needed by any policy for code-composited art; Modrinth/Nexus allow AI-assisted work with disclosure.

### CONTRADICTED or weakened
- "Image generation is permitted only for a draft ... typical faults are too many colours..." (style guide section 2) is correct, but the guide sources this to two practitioner blogs by tool authors. The claim is HIGH on fault types, but the rule treats all generators alike; sources and the one test summary suggest they differ (Nano Banana 2 reportedly worst on grid). The guide never says which model to use. [SpriteCook blog](https://www.spritecook.ai/blog/nanobanana-pixel-art-for-games), UNVERIFIED test.
- The earlier report's verdict "SpriteCook, PixelLab and similar: Skip, paid credits" conflicts with the fact that a SpriteCook MCP is installed in this session and exposes grid-aware tools (alpha cutoff, background removal, palette-count presets, style-asset conditioning). The skip was made on cost only. The evidence for these tools being better at true grid than Codex imagegen is vendor-only (LOW). Decision belongs to the lead; it needs one measured bake-off on 5 real Art list rows, not a policy by default.
- "A fresh Opus judge answers the style guide checks pass or fail" (art-assets.md). The evidence (DiffSpot, interaction scaling) says model judges miss most small defects and can rate broken art as perfect. A judge should only handle located questions; measurable checks must be code. Partly consistent with the earlier report, but art-assets.md still names the judge as the second gate.
- Guide's section 5 claim that "much shading for an item" is sourced to a single forum post marked weak; keep it unenforced.

### MISSING
- Exact-grid test on the final PNG: no check that the file has exactly one pixel size and no near-duplicate colours before the palette step (tools/art-check/sprite_sheet.py is a sheet builder, per its name; I did not open it, so UNVERIFIED whether it checks anything).
- Orphan-pixel and hue-shift ramp checks; both were measured in the guide but I found no script enforcing them.
- Blind human A/B against vanilla neighbours at GUI scale 1 to 3 (the only valid style test). Existing step "show in context" is a human look, not a blind test.
- Provenance record per asset (code-from-real, AI-draft-snapped, human) to support Modrinth/Nexus-style "explain how and where" disclosure and a visible placeholder label.
- Injected-defect calibration of any judge (earlier report proposes it; not done per the notes).
- Generator choice and seed record. If drafts are kept, store prompt, model, reference files and date next to the PNG.
- A policy line on whether a placeholder is labelled in-game or in the changelog.

## 8. Lowest-effort, highest-yield changes, ranked
1. Write one provenance file per asset batch (source files, model, prompt, snap tool and settings). Costs minutes; makes any disclosure exact. Evidence: Modrinth and Nexus rules.
2. Add an exact-grid and palette gate script (upscale-by-16 detection, colour count, distance to the target ramp, orphans, alpha) and run it before any judge or lead sees a draft. Evidence: all snap literature; earlier report.
3. Change art-assets.md so the model judge gets located PASS/FAIL questions only and cannot veto or approve on its own. Evidence: DiffSpot and interaction-scaling (earlier report), FineSightBench.
4. Run one 5-row bake-off: Codex imagegen vs SpriteCook vs a Retro Diffusion model, each snapped by the same script, scored by the gate script and by a 5-person blind A/B against vanilla. No one has published this at 16x16, so this is the missing data.
5. Label beta placeholders in the changelog and Art list, with a replace-by date; do not label them as final art.
6. Keep recolour/composite as the default route and count it as non-AI in the provenance file.

## Source quality summary
- HIGH-quality, primary: Modrinth policy page, Scenario help (vendor docs), arXiv abstracts.
- Secondary or vendor: SpriteCook, Rangy, Cinevva, jenissimo (tool author), OpenCritic, PC Gamer headlines.
- UNVERIFIED: six-generator test, the 53% figure's method, the bilibili scraping claim, the Marketplace policy, PixelBench's full results, and anything about 16x16 quality.
