# Cuboid model quality: Bedrock/Marketplace, vanilla conventions, outside blocky-art practice, and audit of the project art guide

Research date 2026-12-01. About 13 tool calls. Public sources only. Several searches returned thin results; gaps are named. Confidence: HIGH = primary source read in full or two sources agree. MEDIUM = one primary source or search summary. LOW = weak or indirect. UNVERIFIED = not found.

## 1. What Microsoft/Mojang publish on art quality for add-on creators and Marketplace partners

### Takeaway
Microsoft publishes NO numeric art-quality spec for models (no cube cap, no texel-density number, no rejection list) in anything I could reach. The public pages are tutorials plus a general statement that every submission is "reviewed for quality and suitability". The real numeric rules are in the community Blockbench Minecraft Style Guide and the Bedrock Wiki. The project guide's claim "Mojang has no public art style document" holds, with MEDIUM confidence (absence of evidence from searches, not a full crawl of the partner portal, which is login-gated).

### Cited Findings
- Partner Program page: submissions are reviewed for quality and suitability before players see them; no model or texture criteria listed. MEDIUM (search summary of the page) — [minecraft.net/partner](https://www.minecraft.net/en-us/partner)
- Microsoft Learn "Entity Modeling and Animation" (page dated 2025-08): "Remember that Minecraft doesn't like high-resolution images." "16x is the default resolution of Minecraft, but you can go higher if you want." HIGH (read in full) — [Learn: entity modeling](https://learn.microsoft.com/en-us/minecraft/creator/documents/entitymodelingandanimation)
- Same page, bones: use a root bone per model and put everything inside it; bone and geometry names are snake_case (lowercase, digits, underscores); each bone name must be unique. HIGH — same URL
- Same page, cube sizes: Bedrock Box UV "will only use full numbers and will round down"; "To avoid stretched or invisible faces, make sure the size of cubes sticks to full numbers." Positions may use half or quarter increments "depending on the modeling style". HIGH — same URL
- Same page, pivots: "always think about which point the part should rotate around"; set pivots with the Pivot tool. HIGH — same URL
- Same page: symmetric limbs: build right side, mirror to left. Template UV: Blockbench's template gives every cube face its own space. HIGH — same URL
- Same page warns Blockbench is third-party, "not a Mojang/Microsoft offering". HIGH — same URL
- Bedrock Wiki modeling page: every cube should be at least 1 unit long in each direction; smaller gives "a 0 pixel wide UV map". For smaller cubes use Inflate; the enlarge-by-1 then inflate -1 trick gives smaller pixels that can be textured wrongly (mixels). Z-fighting (two elements share a face position) is fixed by inflating one by 0.01 or -0.01. HIGH (read page; consistent with Learn's whole-number rule) — [Bedrock Wiki: modeling](https://wiki.bedrock.dev/visuals/bedrock-modeling)
- Bedrock Wiki page does NOT cover rotation limits, mirroring, UV overlap, bone hierarchy or cube-count limits. HIGH (page read) — same URL
- Third-party guide claims submissions flagged for IP violations are auto-rejected; not checked against an official source. LOW/UNVERIFIED — [generalistprogrammer guide](https://generalistprogrammer.com/tutorials/how-to-become-minecraft-marketplace-partner-guide)

### Inferences
- "Quality" at Marketplace review is judged by people against a bar that is not published; the usable checkable rules come from Blockbench and Bedrock Wiki, not Microsoft.
- Whole-number cube sizes are a Bedrock Box UV rule. Nublar uses GeckoLib (Java, per-face UV is possible), so the rule is a style choice there, not an engine limit. Still the right choice, because fractional sizes produce mixels (see section 2).

### Gaps
- Marketplace partner portal documentation (technical requirements, rejection reasons) is behind partner login; not found publicly. UNVERIFIED.
- No Microsoft-published cube count or polygon budget found.

## 2. Vanilla conventions and the Blockbench Minecraft Style Guide

### Takeaway
The Blockbench guide is the only public rule set that is specific to model shape. It gives no numbers: "as few elements as possible", rotation needs justification, no stair-stepped curves, 1 texture pixel = 1 model unit, no mixels. I could not obtain vanilla cube counts for sniffer, armadillo, camel etc. from a public documented source (the only routes found were extracting game files, which this project forbids).

### Cited Findings
- "It should always be a goal to keep the element count as low as possible while still accurately depicting the object." No numeric cap. HIGH — [Blockbench Minecraft Style Guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- "depicting slants and curves as stairs needs to be avoided"; rotated elements are preferred for slants but "Rotated elements can be found in many Minecraft models, but their use needs to be justified"; adjacent rotated elements forming a curve are discouraged. HIGH — same URL
- "A spherical or cylindrical object would be translated into a single element." Thin or small parts: one plane with transparent pixels is "preferable to using many small elements". HIGH — same URL
- "a pixel on the texture corresponds to a pixel on the model (1 unit of scale in Blockbench)"; ratio must be preserved, no squashing or stretching. HIGH — same URL
- Mixels: elements smaller than 1 px or overly inflated elements. "Minecraft does not allow mixels (with the notable exception of slightly inflated elements on some models)." Conflicting resolutions look "off-balance". HIGH — same URL
- Proportions: a block is 16 px = 1 m (6.25 cm/px) but "Small objects being recognizable takes priority over being to scale." HIGH — same URL
- Shading: light from top left; top and front of entities brighter than bottom and back; banding, pillow shading, pancake shading, noise, over-dithering are faults. HIGH — same URL
- Blockbench format table: formats without unlimited cube size are limited to integer cube sizes; the table does not say this applies to Bedrock. LOW (search snippet) — [Blockbench Format Features](https://www.blockbench.net/wiki/blockbench/formats)
- Vanilla cube counts / bone trees / texture sizes for sniffer, armadillo, camel, creaking, breeze, happy ghast: NOT found. One route (extract the jar and measure texture regions) is described by a modding wiki but is forbidden here. UNVERIFIED — [MCreator entity sizes](https://mcreator.net/wiki/entity-model-sizes)

### Inferences
- The project guide's section 9 repeats these rules correctly but is missing the mixel definition, the plane-for-thin-parts rule, the justified-rotation rule, the inflate and z-fight rules.
- A defensible "measured rules" step the lead could approve is reading vanilla model classes through the decompiled-source MCP the project already uses (class `*Model` layer definitions list cube sizes in code). This is source code lookup, not asset extraction, but the memory rule on game files should be checked by the lead before any such reading. Not done here.

### Gaps
- No per-mob vanilla numbers. No evidence on "inflate" extremes beyond Bedrock Wiki's 0.01 value.
- Which rules Mojang follows internally for new mobs (e.g. rotation on static parts, mirrored UVs) was not found in a public document.

## 3. How high-quality creature mods handle large detailed animals

### Takeaway
I found no sourced community criticism of "high-poly", mixed texel density or z-fighting in named mods. Searches returned mod pages and roundups only. Perception claims below are weak.

### Cited Findings
- AlternaCraft is described as using highly detailed models and textures closer to cinematic designs than vanilla cubes; other mods (Raxiores, Jurassic Additions) are marketed as vanilla-friendly. LOW (roundup/mod page descriptions, marketing language) — [CurseForge blog: dinosaur mods](https://blog.curseforge.com/best-minecraft-dinosaur-mods/), [allthings.how roundup](https://allthings.how/minecrafts-best-dinosaur-mods-for-building-your-own-jurassic-world/)
- Several dinosaur mods ship with Entity Model Features and Entity Texture Features as required or recommended companions. LOW — [Prehistoria](https://modrinth.com/mod/prehistoria)

### Inferences
- Positioning in the ecosystem is a spectrum from "vanilla-friendly" to "cinematic"; Nublar picks a side by decision (cuboid, vanilla-adjacent). That is a product decision, not an evidence-backed quality rule.

### Gaps
- Praise/criticism of Alex's Mobs, Naturalist, Unusual Prehistory, Fossils & Archeology Revival, Prehistoric Nature, JurassiCraft models: not found. UNVERIFIED. A direct Reddit/forum search or reading each mod's issue tracker is needed.

## 4. Datapack and resource-pack-only projects

### Takeaway
Not covered; no sources gathered in the call budget. UNVERIFIED.

### Gaps
- Item display models, custom_model_data, Animated Java, shader tricks: no source read. Animated Java (Blockbench plugin) is the likeliest source of transferable bone and pivot conventions.

## 5. Automatic checks on .bbmodel / .geo.json

### Takeaway
Scriptable checks follow directly from the rules above. Existing tooling is limited to what the Blockbench validator and the project's headless MCP already do (see the earlier report).

### Cited Findings
- Search found no documentation of a Blockbench validator for fractional sizes, UV overlap or texel density. The Blockbench guide notes a "UV Overlay" toggle: a visual aid, not an automated check. LOW (search summaries) — [Blockbench Overview & Tips](https://www.blockbench.net/wiki/guides/blockbench-overview-tips)
- The earlier report records that Blockbench's own validator ships only a handful of checks and the headless MCP `bbmodel_validate` checks slivers, floating parts, interpenetration and symmetry. HIGH (earlier report, own sources) — `reports/Agent art tooling for Nublar.md`

### Inferences (checks derivable from sourced rules; own design, untested)
- Fractional cube size (any size not a whole number): from Learn and Bedrock Wiki rules. Allow inflate values only 0 or small named exceptions.
- Texel density per face = face texture pixels / face model units; must be 1.0 (Blockbench "1 pixel = 1 unit"). Flag any face not 1.0, and any texture on a model that has more than one texture resolution.
- Coplanar face overlap between two cubes (z-fighting): flag shared face position with no inflate offset (Bedrock Wiki).
- Cube count per model: no published cap; the project should set its own budget from its approved models, labelled a project number.
- Bone naming: snake_case, unique, one root bone (Learn).
- Rotation on static (non-animated) cubes: flag, require a justification note (Blockbench guide).
- UV overlap between faces that should be distinct: flag, except mirrored limbs.

### Gaps
- No existing open tool found that performs the texel-density or coplanar-face checks. UNVERIFIED that none exists.

## 6. Community perception; platform policies on AI-generated assets

### Takeaway
Platform policy is clearer than perception evidence. Modrinth has an explicit AI policy with disclosure. CurseForge's rule found is narrower. The "tells" of AI-made models are not documented in a source I reached.

### Cited Findings
- Modrinth announced an AI policy 2026-08-13: projects must apply a "Contains AI-generated content" disclosure when they include assets "primarily or entirely a product of AI output"; AI images in project galleries, icons and descriptions are banned; projects whose contents are "primarily or entirely a product of AI output" may not be published publicly; AI-assisted projects are allowed if the creator contributed "in a primary and significant way" and discloses. Grace period of 45 days ended 2026-09-27, so the policy applies now. HIGH — [Modrinth AI policy](https://modrinth.com/news/article/ai-policy-and-disclosures/)
- Source disagreement: the news article does not name textures or models in its ban; a search summary of Modrinth's support page says any AI-generated or AI-assisted assets "such as textures, models, or logos" must be disclosed. Treat as: disclose AI-assisted textures and models. MEDIUM — compare [news article](https://modrinth.com/news/article/ai-policy-and-disclosures/) with [Modrinth support](https://support.modrinth.com/en/articles/16551575)
- CurseForge: only found a rule that AI-modified showcase images that may misrepresent the mod need a visible disclaimer; no published rule on AI textures/models found; a feature request asks for clearer policy. LOW-MEDIUM (search summary) — [CurseForge support](https://support.curseforge.com/support/solutions/articles/9000197279), [CF idea](https://curseforge-ideas.overwolf.com/ideas/CF-I-7917)
- Nexus Mods: mandatory AI disclosure, no ban (not a Minecraft host; context only). MEDIUM — [PC Gamer](https://pcgamer.com/games/nexus-mods-takes-the-valve-approach-to-ai-generated-content-no-outright-bans-but-mandatory-disclosures)
- Marketplace AI policy: NOT found. UNVERIFIED.

### Inferences
- Because agents make placeholder and some approved art, the project should plan a Modrinth AI disclosure for the mod page and keep a list of which assets were agent-made. Project policy (lead) not mine to set; this is a flagged consequence, not a licence issue.
- Specific "tells" of AI-made models: not sourced. The earlier report's tells for sprites (soft edges, off-grid pixels, bloated palettes) are about raster art; no source found for cuboid models.

### Gaps
- Reddit/forum perception threads: not found.

## 7. Outside-Minecraft sources (lead's scope addition)

### Takeaway
Little hard guidance reached. Hytale uses only cuboids and planes; silhouette-first design is common teaching. Numbers for Hytale texel density were not verifiable, and Vintage Story, Crossy Road, Trove, Cube World had no usable source in the calls made.

### Cited Findings
- Hytale's engine uses exclusively cuboids and flat planes for models; Blockbench is the editing tool; no official art-and-modeling best-practice guide yet. MEDIUM (search summary; tooling status disputed between two pages) — [Hytale Modding art assets](https://hytalemodding.dev/en/docs/established-information/server/content-categories/art-assets), [allthings.how Hytale art style](https://allthings.how/hytale-texture-packs-and-art-style-explained)
- Hytale texel density: community discussion says characters/creatures are about 64x64 textures and blocks about 32x32; Hytale's 3D-modeling guide URL returned 404. UNVERIFIED/LOW — same pages
- Silhouette and proportion teaching: keep the silhouette readable from the side view; design for fast readability; keep limbs, torso and head proportions believable. LOW (general creature-design articles) — [Creative Bloq: 15 tips](https://www.creativebloq.com/features/15-tips-for-better-creature-design), [Game Developer: Fugl voxel creatures](https://www.gamedeveloper.com/art/art-design-deep-dive-the-gorgeous-voxel-creatures-of-i-fugl-i-) (article found, not opened)
- Blocky art fits a voxel world better with simple forms (Terasology forum); human-like proportions on a voxel creature read badly (gamedev.net thread). LOW (forum opinion) — [Terasology forum](https://forum.terasology.org/threads/unified-graphic-style.343/), [gamedev.net](https://gamedev.net/forums/topic/715354-i-could-need-some-feedback-on-a-voxel-character/5460790/)

### Mapping to cuboid Minecraft models
- Silhouette-first: transfers directly. Check each dinosaur at distance, side view, flat colour, before texturing. Does NOT transfer: the guide's "recognisable beats to scale" rule means real dinosaur proportions may be bent to read in blocks.
- Hytale cuboids+planes: confirms cuboid-only is an accepted pipeline in a shipped game. Does NOT transfer: Hytale's own texel density and node budget are unverified and differ by engine; do not copy numbers.

### Gaps
- Vintage Story, Trove, Cube World, Crossy Road, published studio art bibles: no source reached. UNVERIFIED.

## 8. Three-way audit of docs/minecraft-art-style-guide.md and .claude/rules/art-assets.md (model-related parts only)

### CONFIRMED (guide matches a source)
- "One texture pixel covers one model unit; do not stretch or mix resolutions" (guide s9) — Blockbench guide. HIGH.
- "Use as few cubes as possible; do not build a slope from steps" (s9) — Blockbench guide. HIGH.
- "Top and front lighter, bottom and back darker" and "light from top left" (s5, s9) — Blockbench guide. HIGH.
- "Mojang has no public art style document" — consistent with Microsoft Learn being tutorials and the Partner page being general. MEDIUM.
- "All models stay cuboid" — consistent with Hytale's cuboid-plus-plane pipeline as a precedent only. LOW.

### CONTRADICTED (evidence disagrees or the guide is imprecise)
- None found that is a hard contradiction. Two precision problems: (1) s9 says "As few cubes as possible" but the Blockbench guide qualifies it with "while still accurately depicting the object"; an agent could over-merge. (2) The guide treats "do not mix resolutions" as absolute; Blockbench allows "slightly inflated elements" as an exception.

### MISSING (sourced rules the guide lacks)
- Whole-number cube sizes; minimum size of 1 unit per axis (Learn; Bedrock Wiki). Applies to Bedrock Box UV; style rule for GeckoLib.
- Mixel definition (elements under 1 px or over-inflated) (Blockbench guide).
- Rotation on static parts needs justification (Blockbench guide).
- Thin or small parts as a single plane with transparent pixels instead of many small cubes (Blockbench guide).
- Spheres and cylinders become a single element (Blockbench guide).
- Inflate usage and the 0.01 z-fight offset (Bedrock Wiki).
- Bone naming (snake_case, unique), one root bone, deliberate pivots, mirror limbs (Learn).
- Recognisability beats real-world scale; silhouette check from the side view (Blockbench guide; creature-design articles, LOW).
- Platform rule: Modrinth AI disclosure for agent-made assets (Modrinth policy, 2026-08-13).
- A project-set cube budget per model (no published number exists; the project must pick one from approved models).

### Disagreement with the lead's premise
- The premise that Marketplace/Mojang publishes art-quality standards to measure against is not supported by public sources. The standards the project can cite are community ones (Blockbench guide) plus the Learn and Bedrock Wiki tutorials.

## Overall gaps for the report writer
- Sections 3, 4 and most of 7 were not researched to a usable depth; they need a second pass with direct forum/Reddit and developer-blog fetches.
- No vanilla per-mob model numbers; getting them needs a decision from the lead about reading decompiled model classes.
