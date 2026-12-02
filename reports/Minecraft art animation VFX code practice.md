# Gates, not rules, keep slop out

> Superseded on 2026-12-01 by `Agent quality rules beyond Minecraft.md`. The lead rejected this report as too dense and off-scope in places; several of its conclusions were later corrected.

Research report, 2026-12-01. Research only. Nothing in this report is actioned. Every change is a proposal for the lead to accept or reject.

## Summary

The evidence does not support the idea that the "AI slop" label is decided by in-game pixels, keyframes or particles. In the threads that were read, players name the project page first (AI icon, banner, description), then code and behaviour signals (vibe-coded, closed source, buggy, an author who cannot explain the work), and in-game art only when one screen mixes pixel scales, palettes or styles. No thread was found that accuses a creature mod of AI models, AI animation or AI particles. The project is strong where the evidence says quality comes from (746 unit tests, server GameTests on both loaders in CI, golden-screenshot client tests, a read-only reviewer agent). It is weak where the evidence says quality is lost: almost every art, animation and code rule is prose that an agent reads, and no hook, formatter, linter or art script blocks anything. The 124-item Java checklist is 42 % general Java that a strong model already knows and 34 % formatting that a tool can enforce for zero tokens. Its Javadoc rule is stricter than any exemplar mod, and the project's comment density is two to ten times theirs. "Laziest input" and "maximum quality" are compatible for anything a machine can check, after a one-time setup. They are not compatible for taste, game feel and the platform test of a "primary and significant" human contribution. Two dust rules conflict with vanilla behaviour, and three earlier reports need small corrections.

Top-ranked proposals (full list in the last section):

| Rank | Proposal | Value | Effort | Runs with zero ongoing lead effort |
|---|---|---|---|---|
| 1 | Make the existing checks automatic: a Stop hook or pre-commit step that runs compile and unit tests when Java changed | High | Low, one time | Yes |
| 2 | Disclosure and provenance: one provenance record per agent art batch, the Modrinth AI flag, human-made page images only, one plain "what changed and why" note per package | High | Low | Record: yes. Reading the note: about 2 minutes per package |
| 3 | A pass/fail script for agent-made sprites (scoped by the provenance record, never run on artists' files) | High | Medium, one time | Yes, after the lead sets thresholds once |
| 4 | Cut the Java checklist to the project-specific third, move formatting to a formatter, relax the Javadoc rule, add the missing platform rules | High | Medium, one time | Yes |
| 5 | Move the clip checks into the repo with an exit code, for agent-authored clips only, plus an iteration cap | Medium to high | Medium, one time | Yes |
| 6 | One table of seven numbers per particle effect, and a budget test | Medium | Low | Yes, after the lead picks the dust style |
| 7 | Measure the three review layers for five packages, then drop any layer that finds nothing unique | Medium | Low | Yes |

## How to read this report

Each substantive statement has a kind and a confidence.

- **Published rule**: a source states it.
- **Public measurement**: a count made from public files. The sample size is given. Measurements from Mojang's Bedrock samples are Bedrock values. Java parity is unverified unless the text says a Java 26.2 class confirmed it.
- **Project inference**: this research derived it. It is not a published rule.
- Confidence: HIGH (primary source read, or measured on the full sample), MEDIUM (one primary source, small sample, or secondary write-up), LOW (opinion, snippet, or inference).

Scope limit. This report makes no finding about artwork that the mod's artists made. That work is the reference. Every check, gate and rule here applies only to agent-made placeholders, lead-approved agent art tasks, agent-authored clips and agent-written code.

A plain note on one method. Some vanilla particle numbers in this report came from reading decompiled Minecraft 26.2 classes through the project's modding lookup server. The classes read were `CampfireSmokeParticle`, `SingleQuadParticle`, `ExplodeParticle`, `TerrainParticle`, `BaseAshSmokeParticle`, `ParticleStatus`, part of `ParticleEngine`, and `ClientLevel.doAddParticle`. Classes only. No texture, model or other asset file was opened. The lead can decide if this method stays in use.

## What players and platforms punish is the page, the bugs and the author

### Players name page art and low effort before in-game art

**Public measurement, LOW to MEDIUM** (8 threads read in full, about 40 top-level comments, through a public Reddit archive). The tally by named tell: AI-looking page art about 10 comments, code or behaviour about 8, in-game texture or GUI about 6, "I do not care, only effort matters" 4 plus the top comment of the largest thread.

- The top comment (251 points) in the largest thread says most people do not care and calls AI thumbnails "pinnacle laziness" ([r/feedthebeast](https://reddit.com/r/feedthebeast/comments/1qznsle/use_of_ai_on_curseforge_and_modrinth/)).
- Players define slop by effort and understanding. One comment: "if the developer does not know how the code works, it's slop" ([r/feedthebeast](https://reddit.com/r/feedthebeast/comments/1uekjiy/its_time_to_do_something_about_the_ai_slop_on/)).
- In-game art tells that players named: textures at a resolution that does not match vanilla ([thread](https://reddit.com/r/feedthebeast/comments/1tsf4ap/someone_already_made_a_dappled_forest_mod_hours/)), and one GUI set with mixed pixel scale, mixed palettes, mixels, a font a few pixels off, and a mistyped title ([thread](https://reddit.com/r/feedthebeast/comments/1vc3umf/restaurant_manager_mod_update/)). In that second case the author said the GUI was hand-made. Inconsistency inside one set of art reads as AI even when it is not.
- No thread was found that names AI tells in mob models, mob animation or particles. Searches for "particle spam" found particle-limiting mods, not complaints about creature mods.
- Reception of dinosaur mods is thin. One reviewer gave Prehistoric Nature 5.0 for looks and noted it has its own style, not the vanilla "Jappa" style ([Moddex](https://moddex.gg/mod/prehistoric-nature/reviews/260)). LOW. No evidence shows that players demand a vanilla-exact style from a dinosaur mod.

**Project inference, MEDIUM.** The strongest protection against the label is: human-made page images and text, public and explainable code, few bugs, and one consistent style per screen and per asset set. Per-asset pixel rules help only with the last item.

### Platform rules cover the code, not only the art

| Platform | What the rule says | Kind and confidence | Exposure for Nublar (project inference) |
|---|---|---|---|
| Modrinth | Disclosure when "a substantial portion of the project's code" is AI output, or when it includes assets "primarily or entirely" AI output. Projects "primarily or entirely a product of AI output" cannot be published publicly. AI-assisted projects are allowed when the human "contributed in a primary and significant way". No AI images in icon, gallery, description or any other part of the page. Announced 13 Aug 2026, grace ended 27 Sep 2026. No Modrinth page names textures or models. They fall under "assets". The support article is stricter: if AI "has generated assets", disclose. ([rules](https://modrinth.com/legal/rules), [announcement](https://modrinth.com/news/article/ai-policy-and-disclosures/), [support article](https://support.modrinth.com/en/articles/16551575)) | Published rule, HIGH | The code rule almost certainly applies, because agents write most code. The "primary and significant" test is the risk line, and Modrinth does not say how it measures it. Art that code composites from the artists' files does not trigger the asset rule. Any shipped asset that passed through an image model does, under the support article. |
| CurseForge | One rule found: AI-modified showcase images that can misrepresent the mod need a clear disclaimer ([policy](https://support.curseforge.com/support/solutions/articles/9000197279)) | Published rule, HIGH for that page | Low. Keep page images as real in-game screenshots. |
| Nexus Mods | No ban. Disclosure is mandatory for new uploads from 3 Nov 2026. AI-assisted mods must explain "how and where" AI was used. Existing mods have until 2 Jan 2027. AI tags exist (AI-generated, AI-assisted). AI images passed off as in-game shots are against the rules ([announcement](https://www.nexusmods.com/news/15654)) | Published rule, HIGH | Applies only if the mod is uploaded there. The "how and where" wording is a good model for any disclosure text. |
| Steam | The disclosure covers content that ships and that players consume, when it is "created with the help of AI tools". Efficiency tools such as coding assistants are not the focus ([Steamworks](https://partner.steamgames.com/doc/gettingstarted/contentsurvey)) | Published rule, HIGH | Not a mod host. The coding-tool exemption does not transfer to Modrinth, where code is covered. |
| itch.io | All projects are asked to tag generative-AI material. Enforcement is strict for asset pages ([guidelines](https://itch.io/docs/creators/quality-guidelines)) | Published rule, HIGH | Context only. |

Cost of the label. One vendor's controlled observational analysis of 9,879 paid Steam games found about 53 % fewer reviews for games that disclose AI ([PC Gamer](https://www.pcgamer.com/software/ai/data-analyst-finds-ai-stigma-on-steam-can-reduce-the-number-of-reviews-a-game-gets-by-around-53-percent-and-the-reviews-it-does-get-are-more-negative/)). **Public measurement, LOW for this project**: it is not peer reviewed and does not transfer to free mods. On Nexus, AI-tagged mods received 2.13 % of donation points this year. Disclosure has a cost. An undisclosed discovery costs more.

Exemplar mods state the same distrust. Twilight Forest's contributing file has a "No AI Slop" rule and closes a PR when "the LLM is doing all the work" ([file](https://github.com/TeamTwilight/twilightforest/blob/latest/CONTRIBUTING.md)). Botania rejects logic that needs a comment "brain-dump" to make sense ([file](https://github.com/VazkiiMods/Botania/blob/1.20.x/CONTRIBUTING.md)). As a fact about two projects' contribution policies: the Mekanism repository's agent-instruction file says the project does not accept unverified agent-written code, and the Create repository's file states a strict no-LLM-contributions policy. These policies govern contributions to those repositories. They do not govern Nublar, which is the lead's own project. They show what experienced mod developers distrust: unexplained changes, large changes, and comment-heavy code.

## Where the evidence disagrees with the lead's premises and the current rules

### 1. "Laziest input" and "maximum quality" are compatible only for machine-checkable work

- **Published guidance, MEDIUM (vendor guide, not a study).** The main lever is to give the agent a check to run. Rules with no exceptions belong in hooks, because an instruction-file line is a guideline that the model can decide not to apply ([Claude Code best practices](https://code.claude.com/docs/en/best-practices)).
- **Public measurement, MEDIUM.** With human-written tests, one agent system reached 94.3 % on SWE-bench Verified. With its own tests it reached 69.8 % ([TDFlow](https://arxiv.org/html/2510.23761v2)). Changing how many tests agents wrote changed outcomes by 0 to 13 tasks out of 500 per model, not significant (six models observed, four in the prompt test) ([arXiv 2602.07900](https://arxiv.org/abs/2602.07900)). The valuable check is the one a human approved.
- **Public measurement, HIGH for the 2025 result.** Sixteen experienced developers were 19 % slower with early-2025 AI tools and believed they were 20 % faster ([METR](https://arxiv.org/abs/2507.09089)). The 2026 follow-up reports -18 % time for returning developers (interval -38 % to +9 %) and -4 % for new recruits (interval -15 % to +9 %). Negative means faster. Both intervals include zero, and METR calls the data "very weak evidence" ([METR update](https://metr.org/blog/2026-02-24-uplift-update/)). The safe reading: the effect is uncertain, and a feeling of speed proves nothing.
- **Project inference, MEDIUM.** Lead effort can move from per-task prompting to a one-time gate setup, and quality will hold for what gates can check. No source found an automatic substitute for taste, architecture choice or game feel. The lazy-input model also puts the "human who understands the work" property at risk. Players, Ghostty's policy ("If you can't explain what your changes do ... do not contribute", [policy](https://raw.githubusercontent.com/ghostty-org/ghostty/main/AI_POLICY.md)) and Modrinth's wording all turn on that property.

### 2. "AI slop" accusations turn mostly on things outside the game

See the section above. The premise "avoid the label through better in-game art and code tells" is half right. Consistency inside an asset set matters. Page images, disclosure, bugs, source visibility and an author who can explain the work matter more in the evidence that exists. No Bedrock Marketplace evidence was found at all.

### 3. The long Java checklist and the Javadoc and comment rules cost more than they return

- **Public measurement, HIGH (count over `docs/java-best-practices.md`; a second reader could move about 10 items).** 124 rule items in 331 lines: 30 items (24 %) are specific to Minecraft, the loaders, GeckoLib, SmartBrainLib or the project. 52 (42 %) are general Java. 42 (34 %) are formatting, naming or structure that a formatter or linter can enforce.
- **Public measurement, MEDIUM.** The current version of the context-file study says such files do "not generally improve task success rates" and raise cost "by over 20% on average". This holds for LLM-generated and for developer-written files. Repository overviews are not helpful. Context files are useful for non-standard practices ([arXiv 2602.11988 v3](https://arxiv.org/abs/2602.11988)). It is a preprint and a workshop poster, not a main-conference paper, and it tested benchmark tasks, not a 330-line style guide.
- **Public measurement, HIGH (regex heuristic, about ±3 points, pinned commits of ten repositories).** Public non-override methods with a doc comment: Mekanism internal packages 4 to 14 %, AE2 internal 8 to 14 %, Twilight Forest 3 to 9 %. Published API packages only: Mekanism 92 %, AE2 43 %. Nublar `common/` 45.7 %. A second, smaller sample in this research (45 methods in 20 random files) gave 27 %. Both show that the code does not meet the "every public method" rule and still documents far more than exemplar internals. `@implSpec` appears in one exemplar of ten. `package-info.java` in exemplars carries `@NullMarked` or mixin options, never prose.
- **Public measurement, HIGH.** Comment-only lines as a share of non-blank lines: Create 1.9 %, Twilight Forest 4.7 %, Mekanism 9.3 %, Lithium 9.9 %, AE2 20.7 % (about 11 points are licence headers). Nublar `common/` 19.3 %, `neoforge/` 31.9 %.
- **Project inference, MEDIUM.** The checklist has no confirmed wrong rule. Its weight is wrong. It spends most of its length on what the model knows or a tool can enforce, and it is silent on platform rules that exemplars and official docs treat as central (see the Java rules in the table below). The Javadoc and comment rules push agent code toward the comment-heavy style that mod maintainers name as a tell.
- What the code already does well, by measurement: method length matches the exemplars (median 4 lines, 90th percentile 18), zero empty catch blocks, and all 63 TODOs follow the `TODO(TAG)` convention.

### 4. Three review layers are not supported; two are

- **Public measurement, MEDIUM (single author, 30 artifacts, 150 planted errors, data on request).** One same-model review plus one cross-model review found 56.7 % of planted errors. Two same-model reviews found 42.7 %. The mixed pair was not significantly better than two reviews by the strongest cross-model reviewer ([arXiv 2610.01471](https://arxiv.org/abs/2610.01471)).
- **Public measurement, MEDIUM (116 competitive-programming tasks, reviewer cannot run tests).** Claude reviewing Codex drafts raised the pass rate from 71.6 % to 89.7 %. Codex reviewing Claude drafts lowered it from 91.4 % to 82.8 %. Codex self-review raised Codex to 84.5 % ([arXiv 2607.21656](https://arxiv.org/abs/2607.21656)).
- **Project inference, LOW to MEDIUM.** The package flow has a fresh Opus review per task, a `codex review` pass and a final Fable review. No source measures a third layer. The one study on direction suggests that a Codex review of Claude-written code is the weaker direction, in a setting unlike mod code. This is a candidate to measure and trim. It is not a proven waste.

### 5. A vision-model judge cannot gate small pixel art or subtle animation

- **Public measurement, MEDIUM.** Vision-model perception saturates near 12 px per object, and "reasoning remains limited even at larger scales" ([arXiv 2606.07861](https://arxiv.org/abs/2606.07861)). No benchmark of a model judging 16×16 pixel art was found.
- **Public measurement, MEDIUM.** In an agent animation pipeline, the model reviewer "may generate incorrect understanding of subtle 3D visual information", and a small amount of human review raises the success rate ([Kubrick](https://arxiv.org/html/2408.10453v2)).
- **Project inference, MEDIUM.** The art rule that names a fresh Opus judge as the second gate, and the screenshot judges in the package flow, should answer only located yes or no questions ("is pixel row 3 of the handle darker than row 2?"). Measurable properties need code. A judge should not approve or veto alone. The project's own clip history agrees: every single-frame check passed and still missed a jerk across frames, until a numeric check found it.

### 6. Realistic ceilings

Agent-authored clips. **Public measurement, MEDIUM (2024-era models, human avatars, 20 motions).** High-level motion plans scored 4.57 to 4.68 of 5. Body-part placement accuracy was 50 to 75 % (best 73.5 %). The best whole-body result scored 3.29 against 4.57 for an oracle ([arXiv 2505.21531](https://arxiv.org/html/2505.21531v2)). No paper tests model-authored keyframes on blocky rigs. **Project inference, MEDIUM:** an agent can deliver a checked, reference-based first draft of a functional clip on an existing rig. Secondary-motion polish and "feel" need the lead's look in game. Expect many rounds unless numeric checks replace eyes for seams, pokes and jerks.

Agent art by asset type. No source measures pass rates by asset type. **Project inference, LOW**, from published fault lists and one project trial:

| Within reach after grid and palette checks | Needs a human artist |
|---|---|
| Recolours, crops and composites made by code from existing files | Skins for large creatures |
| Small particle sprites | Hero items and anything where the silhouette is the identity |
| GUI chrome that follows an approved mock-up | Anything animated as a drawn sequence |
| Simple items that start from the nearest vanilla sprite | A whole set that must look like one hand made it |
| Small overlays | |

General image models do not draw on a real grid. Every serious workflow snaps to the grid and palette afterwards ([jenissimo](https://dev.to/jenissimo/how-to-tame-your-ai-pixel-art-3pk5), [handsupmin](https://dev.to/handsupmin/why-ai-pixel-art-looks-fake-and-how-i-turned-it-into-real-pixel-art-5b1b)). **Published rule from tool authors, HIGH on the fault list, LOW on any 16×16 claim.** The project's rule (generator drafts only, own code snaps, existing art is drawn from files by code) matches every source.

### 7. Two dust rules conflict with vanilla behaviour

- "Campfire-smoke style, played by age." **Verified in Minecraft 26.2 code, HIGH.** Campfire smoke picks one random sprite per particle (`sprites.get(random)`) and never changes it by age. It draws on the translucent layer, at 3× scale, lives 80 to 129 ticks, and fades alpha in its last 60 ticks. The families that play frames by age (explode, ash smoke) draw on the opaque layer. Mojang's Bedrock file agrees: `campfire_smoke.png` holds 12 variants of 16×16 chosen at random, not animated (**public measurement, HIGH, Bedrock**). So the label mixes two vanilla styles. The combination itself is not wrong: in Alex's Caves, 23 of 68 particle classes play frames by age and 26 use the translucent layer (**public measurement, HIGH**), and exemplar mods use by-age frames for one-shot effects. The lead should choose which look the dust copies, then the rule text should say that, not "campfire smoke".
- "30 % paler than the ground." **Verified in Minecraft 26.2 code, HIGH.** Vanilla block-break dust is the block's own sprite, tinted to 0.6 of the block colour, at half size, with a random quarter-size crop. Vanilla goes darker. The project rule goes paler. This is not an error. It is a look to judge in game on several ground types, pale sand included. **Project inference, LOW to MEDIUM.**
- "All effect sprites are 16×16" is too narrow. **Public measurement, HIGH.** In ten effect and creature mods, 8×8 and 16×16 together cover about 85 to 90 % of particle sprites, and 5×5 to 9×9 is normal for sparks and bubbles. Smoke-type effects are 16×16.
- "Sprites are grey and tinted in code" is right where colour varies at run time. Exemplars paint fixed-colour effects in colour. It should not be forced on every particle. **Public measurement, MEDIUM.**

### 8. Other premises that the evidence corrects

- "Vanilla walks are distance-driven cosines" is true only of older mobs. **Public measurement, HIGH, Bedrock.** Cow, pig, wolf, horse, ravager and others use Molang cosines tied to distance moved. Sniffer, camel, armadillo, frog, creaking and copper golem use keyed loops, and playback speed follows movement speed ([Mojang bedrock-samples](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3)).
- "No vanilla per-mob numbers can be reached" is wrong for Bedrock. Mojang publishes the Bedrock resource pack. The reference ranges below come from it.
- Mojang and Microsoft publish no numeric art-quality standard for models, textures or animation. Marketplace review is described only as "quality and suitability". The usable rule sets are community ones: the Blockbench Minecraft Style Guide and the Faithful guideline.
- The art guide's hard limit of "about 10 colours" cites Faithful. Faithful's wording is "more or less than 10 colours", a tip for 32× redraws ([Faithful](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines)). The number is the project's own. It should be labelled so.
- "Easing everywhere" is not an observed convention. Exemplar creature mods use default linear or Catmull-Rom on most keys. Named easings appear mainly in a boss-fight mod and in emotes. **Public measurement, MEDIUM.**

## What the sources say, by area

### Textures and sprites

The Minecraft-specific rule sets agree on a short list and give almost no numbers ([Blockbench guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide), [Faithful](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines)). Start from the midtone, add one shadow and one highlight. Light comes from the top left. Item outlines are "significantly darker" and not pure black. Faults: pillow shading, banding, pancake shading, brush noise, jaggies, overused dithering. Check tiling on a 3×3 wall. One texture pixel equals one model unit.

Outside sources add ramp craft. Hue moves toward yellow as a ramp gets lighter and toward blue or purple as it gets darker, at most about 20 degrees per step on a 9-swatch ramp ([Slynyrd](https://www.slynyrd.com/blog/2018/1/10/pixelblog-1-color-palettes)). Sources disagree on saturation at the dark end. They agree that a step must not raise saturation and brightness together at the light end. Orphan pixels add noise, and outer edges get no anti-aliasing ([Derek Yu](https://www.derekyu.com/makegames/pixelart.html)). Mojang's own artist statement, read through a secondary snippet, is that consistency matters most. **LOW.**

No source gives a palette count, hue number or lone-pixel limit for 16×16 Minecraft textures. Any such threshold is a project number.

### Cuboid models

**Public measurement, HIGH, Bedrock (41 adult vanilla mobs).** Vanilla mobs are small in cube terms: median 11 cubes and 9 bones. The large ones are no exception (sniffer 15 cubes, warden 10, ravager 12, camel 23). A big animal gets a larger texture sheet, not more cubes. All mob cubes use box UV. Cube sizes are whole numbers in 39 of 41 mobs. Half-unit origins are common. Flat planes serve for ears, fins and sails.

**Public measurement, HIGH (exemplar mods).** Dinosaur mods use more: Fossils and Archeology Revival has a median of 24.5 cubes (66 models), Unusual Prehistory 19 (43 models). Naturalist's large animals use 13 to 22 cubes. Models of 80 cubes or more are rare outliers.

**Published rule, HIGH.** Keep the element count "as low as possible while still accurately depicting the object". Rotation "needs to be justified". No stair-stepped slants. No mixels, with the exception of slightly inflated elements. Thin parts are one plane with transparent pixels ([Blockbench guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide)). Bone names are snake_case and unique, with one root bone ([Microsoft Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/entitymodelingandanimation)). Whole-number cube sizes are an engine limit only under Bedrock box UV. For GeckoLib on Java they are a style choice that prevents mixels.

### Animation clips

**Public measurement, HIGH, Bedrock (74 modern keyed clips).** Modern vanilla clips are sparse: median 2.0 s long, median 6 bones animated (never more than 11), about 3 keys per channel per second, 34 % of keys on Catmull-Rom. 82 % of looping channels close exactly. Each mob's keys sit on one time grid (1/24 s for ten mobs, the 0.05 s tick for camel and armadillo). Controller blends are 0.2 s in 56 % of cases.

**Public measurement, HIGH for file counts (exemplar mods).** A large dinosaur in Fossils and Archeology Revival has about 20 clips: walk 2 to 3 s, run 1 to 1.5 s, idle, sit and sleep 12 s with only 25 to 50 keys, actions 1 to 3 s. Idle clips are long and sparse in every mod. Locomotion clips are short and dense (100 to 480 keys, often baked). That mod also stores a `blocks_per_second` value per walk and run clip, so stride is tied to speed by data.

**Published rules from talks, HIGH for the quotes.** Advance the cycle by distance, so that the character "never floats" ([Rosen, GDC 2014](https://www.youtube.com/watch?v=LNidsMesxSE)). Scale play rate with speed only within about 20 % of the authored speed, then change clip. Foot sliding shows most at low speed. Clips that blend need footfalls at the same fractions of the cycle ([Frey, GDC talk on The Flame in the Flood](https://www.youtube.com/watch?v=Bs046-TWMhA)). A walking quadruped places feet about a quarter-cycle apart: hind, same-side fore, opposite hind, opposite fore ([gait review](https://pmc.ncbi.nlm.nih.gov/articles/PMC7805771), MEDIUM). A walk has a duty factor above 0.5 ([Hancock et al. 2007](https://people.ohio.edu/stevensn/documents/Hancock%20et%20al%202007%20Tinamous%20early%20view.pdf)).

**Published rules, HIGH (GeckoLib 5 docs).** The controller state handler runs "every render frame" and is "a snapshot of animating", not a start or stop condition. Render data must be "pre-computed and final" before it is submitted. The pre-built controllers are "strongly recommended". Manual bone manipulation is discouraged ([GeckoLib wiki source](https://github.com/Tslat/Geckolib-Wiki)). The Java checklist has none of these.

One figure must not be used as a rule: "body follows head 6 frames later, tail 12 frames later". No reachable source contains it.

### Particles and VFX

**Verified in Minecraft 26.2 code, HIGH.** Vanilla's look comes from motion code, not only from the sprite. Generic quads are 0.1 to 0.2 block. Explosion puffs use a skewed size (`0.1*(rand*rand*6+1)`), a long-tailed lifetime (`16/(rand*0.8+0.2)+2` ticks), slight upward drift and friction 0.9. Any particle spawned through `level.addParticle` is skipped beyond 32 blocks and is thinned or dropped by the player's Particles setting (All, Decreased, Minimal). No exemplar mod that was read checks that setting itself. They rely on this vanilla filter (**public measurement, MEDIUM**).

**Public measurement, HIGH as ranges (exemplar mods).** Small effects: 8×8 or 16×16 sprites, 4 to 12 frames, translucent layer, life 10 to 40 ticks (steam and ambient 60 to 130), quad size 0.1 to 0.6, friction about 0.96, alpha fade in the second half. Creature events spawn 1 to 10 particles. Bursts of 30 to 45 occur only on boss-like events. Alex's Mobs uses vanilla particle types for 61 of 97 spawn calls.

**Published rules, HIGH.** The effect shown must match the real gameplay area. Every effect has anticipation and dissipation. Keep linger short. Avoid 0 % and 100 % values ([Riot VFX guide, archive copy](https://web.archive.org/web/2018id_/https://nexus.leagueoflegends.com/wp-content/uploads/2017/10/VFX_Styleguide_final_public_hidpjqwx7lqyx0pjj3ss.pdf)). The "peak within the first quarter of life" figure is from a secondary blog, not from Riot. Camera shake: "Avoid the use of camera shake ... or provide an option to turn off these behaviours" ([Xbox Accessibility Guideline 117](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117)). Flashes: at most about 3 per second when they cover about 20 % of the screen ([Guideline 118](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118)).

State of the mod (measured in the repo): no custom particle type, no particle JSON, no code that reads the Particles setting. Four dust sprite files exist and no code uses them. Per-effect numbers exist only in plan documents, and only for the dust trail.

### Java code

**Public measurement, HIGH (ten exemplar repositories, three on Minecraft 26.x and Java 25).** Exemplars share: short methods (median 3 to 4 lines), `DeferredRegister`, payload records with `StreamCodec`, committed datagen output that CI verifies, and GameTests in CI. They split on tabs, `var`, `this.` and headers, so "surrounding code wins" is the right tie-breaker. None runs Error Prone, NullAway or Checkstyle. Two (AE2, Botania) enforce a formatter in the build. Two (Mekanism, Twilight Forest) mark packages `@NullMarked`.

**Published rules, HIGH (official docs for 26.1; the project is on 26.2, so re-check names at each port).** Client-only classes cause `NoClassDefFoundError` on a dedicated server. Payload handlers run on the main thread by default, and exceptions inside `enqueueWork` are dropped silently. Payload size is at most 1 MiB to the client and under 32 KiB to the server ([NeoForge payloads](https://docs.neoforged.net/docs/networking/payload/), [sides](https://docs.neoforged.net/docs/concepts/sides/)). A synced attachment resends its whole value on each sync ([attachments](https://docs.neoforged.net/docs/datastorage/attachments/)).

**Published in source, HIGH (SmartBrainLib).** The checklist's brain rules are confirmed. Three facts are missing from it: a behaviour times out after 60 ticks unless `runFor` or `noTimeout` is set, sensors scan every 20 ticks by default and offer `onlyScanIf`, and memory lists should be cached ([ExtendedBehaviour](https://github.com/Tslat/SmartBrainLib/blob/Main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/base/ExtendedBehaviour.java), [ExtendedSensor](https://github.com/Tslat/SmartBrainLib/blob/Main/common/src/main/java/net/tslat/smartbrainlib/api/core/sensor/ExtendedSensor.java)). Lithium's patch notes show that the checklist's tick-path rules are the ones optimisers fix in vanilla: streams in sensors, `Enum#values()` copies, lambda allocation ([Lithium](https://github.com/CaffeineMC/lithium/tree/develop/common/src/main/java/net/caffeinemc/mods/lithium/mixin)).

Measured in the Nublar code (463 files, 68,484 lines; regex heuristics):

- 22 files in `common/` exceed 500 lines (5.6 %, against 1.6 to 2.0 % in the three 26.x exemplars). `Dinosaur.java` has 2,029 lines, above the checklist's own limit.
- One file in common code outside a client package imports client-only classes: `block/api/geometry/RenderUtils.java`. This is the dedicated-server crash class that the official docs warn about. Runtime use was not checked.
- 94 non-final static fields in main code, some mutable and shared.
- Exact-text duplicate blocks concentrate in the `nublar-gui` widgets (51 shared windows between two files, 17 between two others).

### Agent workflow

Measured in the repo:

- No hook runs a build, test, lint or format step. The only repo hook is a reminder to query the code graph. No git hook exists.
- CI runs compile, 746 unit tests, Fabric and NeoForge server GameTests. It does not run client GameTests, any Python tool, any art check or any lint.
- No Spotless, Checkstyle, Error Prone, NullAway, PMD, ArchUnit, JaCoCo, `-Xlint` or `-Werror` in any build file.
- The art checker `sprite_sheet.py` prints measurements and has no thresholds. "No art with a failed check goes into a commit" is prose. Nothing blocks a commit.
- The one real tool-level limit is the reviewer agent's read-only tool list.
- Ten rule files hold 765 lines and 10,294 words. Agent definitions tell each dispatch to read the project instructions and the Java checklist.

This is the main gap. The project already has the test assets that the evidence values most. It does not make any of them unavoidable.

## Consolidated rules that can be checked

Scope: agent-made placeholders, lead-approved agent art tasks, agent-authored clips on existing rigs, agent-written code. "Kind" is published rule (PR), public measurement (PM), or project inference (PI).

### Textures and sprites (agent-made only)

| Rule | Number or pass/fail test | Kind | Confidence |
|---|---|---|---|
| Hard alpha on item, block and opaque-layer particle sprites | Alpha values are only 0 or 255 | PI from vanilla opaque-layer behaviour; already a project rule | MEDIUM |
| True grid | Upscale by N, re-detect pixel size, must equal N. No near-duplicate colours | PR (snap-first workflow, tool authors) | HIGH on the fault, test is PI |
| Small palette | Count of opaque colours within a band the lead sets from approved references | PI. No published number for 16×16 | LOW for any number |
| Ramp order | Sort a material's colours by luminance. Steps change in one direction. Darkest never touches lightest | PR (Faithful tip, pixel-art course) | MEDIUM |
| No step raises saturation and brightness together at the light end | Scripted on the ramp | PR (two sources agree) | MEDIUM |
| Hue shift per step | At most about 20 degrees | PR for 9-swatch ramps. Use on 3 to 5 colour ramps is PI | MEDIUM |
| Lone pixels | Count inside a tolerance band, not zero | PR is "avoid" (a tip). Band is PI | LOW for the band |
| No anti-aliasing on outer edges | Edge pixels are full alpha, no in-between colour outside the silhouette | PR (Derek Yu) | HIGH |
| Item outline darker than fill, not pure black | Edge pixel luminance below inner neighbour, not (0,0,0) | PR (Blockbench) | HIGH |
| Mixel test | Downscale by 2, upscale by 2. If equal to the original, the sprite is stretched | PI from the published mixel rule | MEDIUM |
| Same resolution as the nearest vanilla neighbour | Pixel size on screen equals the reference sprite's | PI from player complaints | MEDIUM |
| Set consistency | Across one screen or asset set: one pixel scale, shared ramps, one outline weight, game font only | PI from a false-accusation case | MEDIUM |
| Block tiling | 3×3 wall, seam difference no larger than inside difference | PR (Blockbench), test is PI | HIGH for the rule |

### Cuboid models (agent-made only)

| Rule | Number or pass/fail test | Kind | Confidence |
|---|---|---|---|
| Cube sizes are whole numbers. A size of 0 on one axis is allowed for planes. Origins can be on .5 | Flag any other fraction | PM, Bedrock, n=41 (39 of 41 mobs comply). Style choice on Java | HIGH for Bedrock |
| One texture pixel per model unit | Face texture pixels divided by face units equals 1 | PR (Blockbench) | HIGH |
| Box UV for living-creature cubes | Flag per-face UV except flat or oversize parts | PM, Bedrock, 100 % of mob cubes | HIGH for Bedrock |
| Cube rotation is rare and on standard angles | Flag angles that are not multiples of 22.5. Flag a model with more than 10 % rotated cubes | PM, Bedrock (4.9 % of cubes). Thresholds are PI | MEDIUM |
| Inflate only on known values | 0.25, 0.5, or ±0.01 for z-fight | PM, Bedrock. Threshold is PI | MEDIUM |
| No z-fight | No two same-facing coplanar overlapping faces without an offset | PR (Bedrock Wiki) | HIGH |
| Bone names snake_case, unique, one root | Regex and uniqueness test | PR (Microsoft Learn) | HIGH |
| Cube count in the range of comparable models | Compare with the reference ranges below. No published cap exists | PI | MEDIUM |
| Thin parts as one plane, not many small cubes | Flag clusters of cubes under 1 unit | PR (Blockbench) | HIGH |

### Animation clips (agent-authored, existing rigs only)

| Rule | Number or pass/fail test | Kind | Confidence |
|---|---|---|---|
| Loop closes | First key equals last key on each channel, last key at clip length, no key after the end | PM, Bedrock, 82 % of 328 channels comply. Hard rule is PI | HIGH |
| One key-time grid per clip | All key times are multiples of 0.05 s (or all of 1/24 s) | PM, Bedrock, 16 mobs | HIGH |
| Key density fits the clip type | Idle and ground clips about 1 to 8 keys per channel per second. Flag dense keys on an idle | PM, Bedrock median 2.85. Band is PI | MEDIUM |
| No Euler flip | Flag consecutive keys more than 180 degrees apart on one axis. Existing cap: no value over 720 | PI. The 720 cap exists as a repo test | MEDIUM |
| No jerk or flicker | Per-bone direction reversals and peak angular speed against the clip's own median | PI from the project's clip history | MEDIUM |
| Feet do not slide in stance | While a foot is in contact, its speed over the ground is about 0. Threshold scaled to hip height | PR for the metric ([Kimodo](https://research.nvidia.com/labs/sil/projects/kimodo/docs/benchmark/metrics.html)). Scaling is PI | MEDIUM |
| Stride matches speed | Stride = speed × cycle time. A speed link exists in code | PR (Rosen), PM (a `blocks_per_second` table in one exemplar) | HIGH for the rule |
| Play-rate band | Clip speed scaled within about 0.8 to 1.2 of authored speed | PR (Frey) | HIGH for the quote |
| Quadruped walk order | Leg contacts about 25 % of the cycle apart, hind then same-side fore | PR (gait review, saint11) | MEDIUM |
| Walk has no aerial phase | Duty factor above 0.5 | PR (biomechanics) | HIGH |
| Body bob shrinks with step time | Bob amplitude scales with step time squared | PR (Rosen's physics argument) | HIGH for the quote |
| Start from a reference table | Key pose times and angles written down before keys exist | PI from the placement-accuracy study | MEDIUM |
| Attack telegraph is readable | Wind-up plus strike at least 7 ticks | PI. Converted from one designer's analysis of one game (340 ms) | LOW |
| State handler is pure and cheap. No animatable access at render time | Code review item | PR (GeckoLib 5 docs) | HIGH |

### Particles and VFX

| Rule | Number or pass/fail test | Kind | Confidence |
|---|---|---|---|
| Spawn through `level.addParticle` | Vanilla then applies the 32-block cut and the Particles setting | Verified in 26.2 code. PM: exemplars rely on it | HIGH |
| Each effect declares seven numbers | Count per event, lifetime range, size range, start speed, drag or friction, gravity, colour source and frame mode | PI from the Bedrock particle model | MEDIUM |
| Count per creature event | 1 to 10. Above 20 needs a stated reason | PM (exemplar mods; Bedrock: 87 of 110 numeric bursts are 1 particle). Threshold is PI | MEDIUM |
| Lifetime | 10 to 40 ticks for small effects. Longer only for smoke or ambient effects with a cap | PM (exemplar mods) | HIGH as a range |
| Frame mode | By age for one-shot effects. Random frame for loops | PM (Alex's Caves: 23 by age, 15 random, of 68) | MEDIUM |
| All frames of one effect have the same size. Size is 8×8, 16×16 or 32×32 | PNG header test | PM (mods, and Bedrock cells) | HIGH |
| One layer per effect, stated | Opaque sprites use hard alpha. Translucent effects fade alpha in code | PI from 26.2 classes | MEDIUM |
| Effect area equals gameplay area | Compare spawn radius with the hit radius constant | PR (Riot, Diablo VFX talk) | HIGH |
| No pure black or pure white body pixels | Pixel scan, a 1-pixel core excepted | PR (Riot "avoid 100% or 0%"). The exception is PI | MEDIUM |
| Herd budget | A test with 20 running animals asserts a total particle ceiling | PI. The ceiling is a project number | LOW for any number |
| Flash limit | At most about 3 flashes per second over about 20 % of the screen | PR (Xbox guideline 118) | HIGH |
| Shake can be set to 0 | The shake call reads a player-visible scale | PR (Xbox guideline 117) | HIGH |

### Java code

| Rule | Number or pass/fail test | Kind | Confidence |
|---|---|---|---|
| Formatting is enforced by a formatter, not by prose | Build fails or auto-formats on changed files | PM (2 of 10 exemplars enforce one). Vendor guidance on hooks | MEDIUM |
| Common code references no client-only class | Compile-time split or a dependency test | PR (NeoForge sides). PM: AE2 uses a client source set | HIGH |
| Javadoc on published API and non-obvious contracts only | Review item | PM (exemplar norm 4 to 14 % internal) | HIGH |
| Comments say why, never restate the code or narrate the change | Review item | PR (Botania, Lithium contributing files) | HIGH |
| Payload size bounds | At most 1 MiB to client, under 32 KiB to server | PR (NeoForge 26.1) | HIGH |
| `enqueueWork` has an exception path | Code review item | PR (NeoForge 26.1) | HIGH |
| No per-tick write to a synced attachment | Code review item | PR (NeoForge 26.1) | HIGH |
| Behaviours that run longer than 60 ticks set `runFor` or `noTimeout` | Code review item or grep | Published in SmartBrainLib source | HIGH |
| Sensors state a scan rate and use `onlyScanIf` where they can | Code review item | Published in SmartBrainLib source | HIGH |
| No streams, boxing or allocation in tick paths without a measurement | Review item | PM (Lithium fixes exactly these in vanilla) | HIGH |
| Datagen output is committed and verified | CI runs datagen and fails on a diff | PM (AE2, Botania) | HIGH |
| Small, scoped changes | Review item | PR (four exemplar contributing files) | HIGH |

### Agent workflow

| Rule | Number or pass/fail test | Kind | Confidence |
|---|---|---|---|
| A rule with no exceptions is a hook or a build step, not prose | Each such rule names its enforcing script | Published vendor guidance | MEDIUM |
| Instruction files hold only what the agent cannot find in the code | Word count per file. Remove general knowledge and repository overviews | PM (context-file study v3) | MEDIUM |
| The builder does not review its own work, and tests that matter are approved by a human | Already in the flow | PM (self-correction and test studies) | MEDIUM |
| One strong fresh review, plus at most one cross-model review | Layers beyond two need a measured unique-finding rate | PM (two studies) | LOW to MEDIUM |
| Model judges answer located yes or no questions only | Judge prompt format | PM (12 px result) | MEDIUM |
| Every agent art batch has a provenance record | Source files, tool, model, prompt, snap settings, date | PI from Modrinth and Nexus rules | HIGH for the need |
| Agent clip work has an iteration cap, then the limit is stated to the lead | Cap of 8 rounds | PI. The number is this report's suggestion | LOW for the number |

## Reference ranges for comparison

An agent-made model, clip or effect can be compared with these. They are not targets for the artists' work.

### From Mojang's Bedrock samples (Bedrock values; Java parity unverified)

Source: [Mojang/bedrock-samples](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3), measured by script.

| Item | Range | Sample | Confidence |
|---|---|---|---|
| Cubes per mob | 2 to 33, median 11, middle half 8 to 12 | 41 adult mobs | HIGH |
| Large mobs, cubes | Sniffer 15, warden 10, ravager 12, camel 23, iron golem 8, ender dragon 33 | 6 | HIGH |
| Bones per mob | 3 to 22, median 9 | 41 | HIGH |
| Bone depth | 1 to 5, median 3 | 41 | HIGH |
| Texture sheet | 32×32 to 256×256. Ordinary 64×64 or 128×128. Sniffer 192×192 | 41 | HIGH |
| Rotated cubes | 4.9 % of cubes, in 9 of 41 mobs. 90, 45 and 22.5 degrees dominate | 41 | HIGH |
| Inflate | 7 % of cubes. 0.5 and 0.25 most common. -0.01 and -0.002 for z-fight | 41 and 225 geometries | HIGH |
| Keyed clip length | Median 2.0 s, middle half 1.12 to 3.0 s, maximum 8 s | 74 modern clips | HIGH |
| Walk cycle length | 0.83 to 2.0 s (sniffer 2.0, camel 1.5, armadillo 1.46, frog 1.25) | 6 | MEDIUM |
| Bones animated per clip | Median 6, maximum 11 | 136 | HIGH |
| Keys per channel per second | Median 2.85, middle half 1.62 to 5.25. Up to 12 in cinematic one-shots | 74 | HIGH |
| Catmull-Rom share | 34 % of keys. 48 of 74 clips use it somewhere | 4,453 keys | HIGH |
| Loop closure | 82 % of looping channels close exactly | 328 channels | HIGH |
| Walk leg swing, keyed | Sniffer ±35, camel ±22.5, armadillo ±50, frog ±45 degrees. The old cosine template uses 80 | 6 | MEDIUM |
| Foot lift | 1 to 4 units | 4 | MEDIUM |
| Body bob and roll | Bob 0.2 to 1 unit. Roll 1.75 to 2.5 degrees | 4 | MEDIUM |
| Blend time | 0.2 s in 46 of 82. 0.1 to 0.5 s covers 91 % | 82 | HIGH |
| Particle burst size | 87 of 110 numeric bursts are 1 particle. 2 to 20 for puffs. 100 to 500 only for terrain debris | 110 | HIGH |
| Particle lifetime, upper bound | Median 2.0 s. Hit effects 0.2 to 0.5 s. Smoke 0.4 to 1.4 s. Campfire smoke 5 to 9 s | 110 | HIGH |
| Particle half-size | Median 0.125 block (a 0.25 block quad) | 63 | HIGH |
| Tinted white base | 70 % of effects | 192 | HIGH |
| Sprite cells | Base atlas 8×8. Newer sheets 16×16 (campfire smoke, sculk soul) and 32×32 (gust, sonic boom) | 192 | HIGH |
| Flipbook | 8 frames typical, 12 or 16 for large effects. Stretched to lifetime in 82 of 85 | 85 | HIGH |

Microsoft's own tutorial mobs are not a quality bar. Seven of nine tutorial walks are the 80-degree cosine template (**public measurement, HIGH, n=9**, [minecraft-samples](https://github.com/microsoft/minecraft-samples/tree/5e04b6f719c316b0611f569af0cab7d6e9a2fb26)).

### From exemplar Java mods

| Item | Range | Sample | Confidence |
|---|---|---|---|
| Cubes per dinosaur, [Fossils and Archeology Revival](https://github.com/TeamFossilsArcheology/FossilsArcheologyRevival) | Median 24.5, middle half 17 to 31, maximum 87. Tyrannosaurus 22, triceratops 29, velociraptor 34, brachiosaurus 26 | 66 models | HIGH |
| Cubes, [Unusual Prehistory](https://github.com/Peeko32213/Unusual-Prehistory) | Median 19, middle half 12 to 26, maximum 62 | 43 models | HIGH |
| Cubes, Naturalist large animals | Elephant 22, bear 21, giraffe 19, rhino 13 | 6 | HIGH |
| Texture sheets | 128 wide is most common. 64 and 256 also common | 109 models | HIGH |
| Clips per large dinosaur | About 18 to 21 | 2 files read in full | MEDIUM |
| Clip lengths | Walk 2 to 3 s, run 1 to 1.5 s, idle, sit and sleep 12 s, actions 1 to 3 s | Same | MEDIUM |
| Keys | Idle 25 to 52 keys over 8 to 12 s. Locomotion 100 to 480 keys | 3 mods | MEDIUM |
| Particle sprite size | 8×8 and 16×16 are about 85 to 90 % | 10 mods | HIGH |
| Particle lifetime | 10 to 40 ticks typical. Steam 80 to 130 | 4 mods | HIGH |
| Particle quad size | 0.1 to 0.6 | 2 mods | HIGH |
| Friction | 0.96 most common | Alex's Caves, 68 classes | HIGH |
| Particles per creature event | 1 to 10. 30 to 45 on rare bursts | 2 mods | MEDIUM |

### From outside Minecraft (reference ratios, not target speeds)

Relative stride length (stride divided by hip height) against Froude number (speed squared divided by gravity times hip height). The tinamou fit is a public measurement (81 trials, [Hancock et al. 2007](https://people.ohio.edu/stevensn/documents/Hancock%20et%20al%202007%20Tinamous%20early%20view.pdf)). The Alexander curve is a project derivation from Alexander's formula. Both are for a tolerance of about ±27 % on stride. Game speeds stay calibrated in game.

| Froude number | Alexander curve | Tinamou fit | Tinamou duty factor |
|---|---|---|---|
| 0.25 | 1.52 | 1.49 | 0.68 |
| 0.5 | 1.87 | 1.79 | 0.62 |
| 1 | 2.30 | 2.14 | 0.56 |
| 2 | 2.83 | 2.56 | 0.51 |

## Scriptable checks, and what exists today

Every new check here is scoped to agent output. The proposed mechanism: the check reads the provenance record and runs only on files listed there. It never runs on artists' files.

### Exists in the repo

| Check | Where | Automatic |
|---|---|---|
| Unit tests with a zero-test guard (746 tests) | `common/build.gradle`, CI | Yes, in `build` and CI |
| Server GameTests, Fabric and NeoForge (83 test instances) | CI | Yes |
| Fabric client GameTests with golden-screenshot compare (4 tests, 34 templates) | `fabric/.../clientgametest/` | No. Not in CI. Run by a hidden-desktop script on instruction |
| Every texture file decodes | `TextureFilesTest` | Yes |
| Specific sprite tests: pouch (16×16, hard alpha, colour cap), amber layer pixel counts, ore opacity and seam files | `FossilArtFilesTest`, `OreLookFilesTest` and others | Yes |
| Every animation file loads in GeckoLib 5, no rotation over 720 degrees | `DinosaurAnimationFilesTest` | Yes |
| Sprite facts sheet: size, colour count, share of half-transparent pixels, difference from a reference | `tools/art-check/sprite_sheet.py` | No. It has no thresholds and no exit code |
| Model and UV audits: z-fight, UV overlap, floating cubes, lost paint | `tools/dcm2bb/` | No. Manual, report only. Built for the conversion pipeline |
| Read-only reviewer agent | `.claude/agents/nublar-reviewer.md` | Yes (tool list) |
| PR template with an acceptance table | `.github/` | A form, not a gate |

### Exists outside git

| Check | Where | Note |
|---|---|---|
| Loop-end mismatch, foot slide in stance, implied stance speed, legs-into-torso overlap | A Bun script in the lead's `Animation Work\clip_check_proof` folder | Rig-agnostic for a `.bbmodel` plus animation JSON. Prints numbers, no pass or fail |
| Poke-through, flap gap, cracks and holes, flicker (direction reversals), jitter | About 70 Blender-Python scripts in `Animation Work\gallimimus_drink\scripts` | Written for one agent-authored clip and one rig |
| `bbmodel_validate`, `bbmodel_validate_animations` | Blockbench headless tool, available to agents | Not wired to anything in the repo |

### Absent

| Check | Area |
|---|---|
| Any hook or git hook that runs build, test, lint or format | Workflow |
| Formatter, linter, static analysis, duplication check, dependency (side-safety) test | Java |
| Datagen-diff step in CI. Client GameTests in CI | Java, CI |
| Sprite pass/fail: true grid, palette band, lone pixels, outline, ramp order, mixel test, set consistency | Agent sprites |
| Model pass/fail on agent-made models: whole sizes, texel density, rotation angles, inflate values, bone names | Agent models |
| Clip pass/fail in the repo: loop closure, key grid, key after end, Euler jump, reversal and velocity, foot slide, stride against speed | Agent clips |
| Particle checks: frame sizes equal, JSON textures exist, per-effect budget test, herd ceiling | Particles |
| Provenance record and disclosure check (no AI image on the project page) | Workflow |
| Tests for the 5,125 lines of Python tooling | Tooling |

## How to get maximum code quality from the least human input

Ordered by strength of evidence. All are project inferences from the sources above.

1. **Make failure automatic.** The agent cannot end a turn or commit while compile or unit tests fail. This uses checks that exist. It needs no lead time after setup. MEDIUM (vendor guidance, plus the measured value of real execution feedback).
2. **Give acceptance checks, not instructions.** One lead-approved acceptance line or golden screenshot per behaviour is worth more than a paragraph of prompt. The project already works this way for client GameTests. MEDIUM.
3. **Move formatting to a formatter.** 42 checklist items leave every prompt. A ratchet mode formats only changed files, so adoption does not rewrite the repository. MEDIUM.
4. **Keep the instruction file to what the model cannot find.** The 30 project-specific items, the missing platform rules, and nothing else. MEDIUM.
5. **Point the agent at a real file as the pattern.** A named exemplar file per pattern (a payload, a behaviour, a block entity) replaces prose. No study was found for this. LOW.
6. **One fresh strong review that must name an unmet acceptance line or real breakage.** Already in the flow. MEDIUM.
7. **Read one plain summary per package.** This is the lead's only recurring cost in this list. It is what keeps "a human who understands the work" true.

What the least input cannot buy: architecture choices, game feel, the look of anything, and the decision that a model-side limit has been reached.

## Corrections and confirmations for earlier project reports

- "Animation resources and tools for Beta": the quadruped talk is by Gwen Frey. Game Developer dates it GDC 2017. The "body 6 frames, tail 12 frames" figure attributed to the Horizon talk has no reachable source and should not stand as a rule. Its clip-checker proof is confirmed as the right base for an in-repo check.
- "Agent tooling for token savings": the SWE-agent result (18.0 % against 15.0 %) is a guard that rejects edits with syntax errors, not a style linter ([arXiv 2405.15793](https://arxiv.org/html/2405.15793v3)). It does not support style gates. The report's "skip Spotless" verdict was made on fit, not on evidence, and looks different once 42 formatting rules in prompts are counted. Error Prone and NullAway are used by none of ten exemplars. They stay low priority.
- "Agent art tooling for Nublar": the "skip paid sprite generators" verdict was made on cost only. No independent 16×16 comparison of generators exists, so the verdict is neither confirmed nor refuted. Its position that model judges miss small defects is confirmed.
- "GeckoLib creature animation survey": a distance or speed link for walk cycles is confirmed by Mojang's Bedrock files and by Rosen's talk. Modern vanilla mobs use keyed loops with a speed link, not cosines.
- "Recrafted visual and sound overhaul for Beta": its small sprites (5×5, 2×2) fit the exemplar finding that sprites under 16×16 are normal for small effects.

## Ranked proposals

Value against effort. "Zero ongoing" means no recurring lead effort after setup.

| # | Proposal | Evidence | Value | Effort | Zero ongoing |
|---|---|---|---|---|---|
| 1 | Stop hook or pre-commit step: compile plus `:common:test` when Java files changed. Decide which checks block | Vendor guidance, execution-feedback studies | High | Low | Yes |
| 2 | Provenance record per agent art batch (source files, tool, model, prompt, snap settings). Count code composites of existing files as non-AI | Modrinth and Nexus rules | High | Low | Yes |
| 3 | Release-page rules: Modrinth AI flag for code, a short "how and where" statement of the lead's role, page images are real screenshots or human-made | Modrinth rule 6, player threads | High | Low | Yes, once written |
| 4 | One plain "what changed and why" note per package for the lead | Ghostty policy, Modrinth wording, player comments | High | Low | No. About 2 minutes per package |
| 5 | Turn `sprite_sheet.py` into a pass/fail gate for agent sprites, with thresholds the lead approves once. Add a set-consistency check | Snap-first sources, false-accusation case | High | Medium | Yes |
| 6 | Cut the Java checklist: keep the 30 specific items, move 42 to a formatter with ratchet mode, drop or park the 52 general items, relax Javadoc to published API and non-obvious contracts, choose one doc-comment form | Checklist count, exemplar measurements, context-file study | High | Medium | Yes |
| 7 | Add about 15 lines of platform rules: sides and client handlers, payload thread and size, attachments, SmartBrainLib defaults (60-tick runtime, 20-tick scan), GeckoLib 5 render-state rules, the Minecraft version each rule is for | Official docs, library source | High | Low | Yes |
| 8 | Bring the clip check into the repo with an exit code, for agent-authored clips only: loop closure, key after end, key grid, Euler jump, reversal and velocity, foot slide. Add a round cap and a fresh reviewer that sees only a contact sheet and the reference | Bedrock measurements, clip history, LLM motion study | Medium to high | Medium | Yes |
| 9 | Particle spec table (seven numbers per effect) and a budget test. Spawn through `level.addParticle`. Reuse vanilla particle types for generic beats | 26.2 code, exemplar mods | Medium | Low | Yes, after the style decision |
| 10 | Measure review layers on five packages: record which layer found each accepted finding. Drop a layer with no unique findings | Two review studies | Medium | Low | Yes |
| 11 | Demote model judges to located yes or no questions. Calibrate each judge once with planted defects | 12 px study, Kubrick | Medium | Low | Yes |
| 12 | Enforce side safety at build time (a client source set, or a dev-time dependency test). Look at `RenderUtils.java` first | NeoForge docs, AE2 | Medium | Medium | Yes |
| 13 | CI additions: datagen-diff step. Consider client GameTests on a schedule | AE2, Botania | Medium | Low to medium | Yes |
| 14 | Mark packages `@NullMarked` with a compile-only annotation, IDE-checked. No build gate | Mekanism, Twilight Forest | Low to medium | Medium | Yes |
| 15 | Java parity spot check: read a few vanilla 26.2 model and particle classes to confirm the Bedrock ranges before any becomes a hard rule | Gap in this research | Low to medium | Low | Yes. Needs the lead's yes on the method |
| 16 | A five-row generator bake-off on lead-approved agent art tasks, scored by the gate script | No public 16×16 data | Low | Medium | No |
| 17 | Duplication sweep on agent-written code, scheduled | One vendor's trend data | Low | Low | Yes |

Not proposed: Error Prone, NullAway or Checkstyle as gates (no exemplar uses them, and the evidence for static-analysis loops is Python only), mutation testing or complexity gates (no evidence gathered), any new runtime dependency, any rule for a clip or rig that does not exist.

## Open decisions for the lead

Game-facing only.

1. **Texel density for the largest dinosaurs** when an agent makes or extends a skin: the artists' existing density is the reference. No outside source gives a number.
2. **Which dust look to copy**: large soft translucent puffs with one random frame (campfire smoke), or small frames played by age (vanilla explosion and ash style, or the mod convention of by-age on the translucent layer).
3. **Dust tint**: paler than the ground (current rule) or darker (vanilla block dust at 0.6). Judge in game on pale and dark ground.
4. **Footstep screen shake**: a toggle, an intensity slider, or neither. The accessibility guideline asks for an option.
5. **Particle counts for herds**: the ceiling for 20 running animals on player hardware.
6. **Placeholder labelling**: whether players see a "placeholder" note in game, in the changelog, or not at all.
7. **How the release page describes the lead's role and the agents' role.**

## What could not be verified

- Java parity for every Bedrock range. No Java model, animation or texture file was read. Java particle sprite pixel sizes are unknown.
- That the opaque particle layer means a hard cutout. The render pipeline definition was not read.
- That `ServerLevel#sendParticles` filters by the Particles setting. The 26.2 `ParticleLimit` details.
- How Modrinth measures "substantial" and "primary and significant".
- Any Marketplace policy on AI content, and Marketplace technical requirements (behind a partner login).
- Any player thread that names AI tells in models, animation or particles. Reddit was read through an archive with rate limits. No Discord, YouTube or CurseForge comments were read.
- Frame offsets in the Horizon machines talk. The year of Frey's talk (2016 or 2017; sources differ).
- A jerk or smoothness threshold for "acceptable" game animation. The formulas behind published foot-skate and jitter scores.
- Any hue, saturation or palette number for ramps of 3 to 5 colours, and any measured readability test at 16×16.
- That a vision model can judge 16×16 art. That starting from an existing sprite beats text-to-image at 16×16.
- GeckoLib 5's exact Molang support and loop-seam behaviour. NeoForge 26.2 and 26.3 changes against the 26.1 docs.
- Any official NeoForge guidance on versioning mod save data.
- Whether Nublar's code breaks the platform rules at run time. Only size, comment, import and duplication counts were made.
- Figures that were cited in early notes and not re-checked: a Linux Foundation estimate of low-quality AI PRs, a CodeRabbit issue ratio, and Mojang's statement on generative AI in its own development. They are not used above.
- Dropped as unsupported: a "8×" multiplier for AI reports to curl, a "max 15 iterations" figure for Kubrick, and a claim that Modrinth's support page names textures, models or logos.

## Conclusion

The project has spent its effort on rules that agents read and on review layers that agents run. The evidence points the other way on both. Rules that matter should be few, specific to this platform, and enforced by a script that fails. Review beyond two layers has no measured return. The asset the evidence values most, a human-approved executable check, already exists here in quantity, and none of it is yet unavoidable for an agent.

The second shift is about where the "slop" label comes from. For a dinosaur mod with artist-made creatures, the realistic exposure is not a 16×16 sprite. It is a project page, a disclosure line, a bug, a mixed-style screen, and the question "can the author explain this?". The cheapest protections are therefore a provenance record, honest disclosure, human-made page art, one style per screen, and a lead who reads one short note per package. Those cost minutes. The vanilla ranges and exemplar numbers in this report then give agents something to compare their own output with, so that the lead's time goes to the decisions only the lead can make.
