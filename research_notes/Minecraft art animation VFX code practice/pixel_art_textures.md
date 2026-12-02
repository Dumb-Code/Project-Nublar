# Minecraft pixel-art texture guidelines and audit of the Nublar art guide

Researched 2026-12-01. Public sources only. Budget note: about 23 tool calls; several sources were read through a fetch summariser or a search snippet, and each such finding is labelled. Confidence: HIGH = primary page read, or two independent sources agree. MEDIUM = one primary page read, or the sources are secondary. LOW = snippet or single non-authoritative source. UNVERIFIED = not confirmed.

Reading of project docs: `docs/minecraft-art-style-guide.md` (sections 1-14), `.claude/rules/art-assets.md`, `.claude/rules/gui.md`. The two earlier `reports/` files were NOT read for this pass (not opened); the earlier-research overlap is therefore unchecked. Mojang has no public art style document; every "rule" below comes from Blockbench, Faithful, Compliance, Wanderers of the Rift or general pixel-art teaching.

## 1. What are the actual rules of the modern vanilla style (palette, shading, outline, banding, dithering, AA, tiling)?

### Takeaway
The only published, Minecraft-specific rule sets (Blockbench wiki, Faithful, Compliance, Wanderers of the Rift) agree on: top-left light, a darker 1 px item outline that is not pure black, few shades built from midtone + one shadow + one highlight, hand-placed pixels only, and no pillow shading, banding, brush noise or over-dithering. They give almost no numbers. Palette counts, hue-shift behaviour and checkerboard rates in the project guide are the project's own measurements, not published rules.

### Cited Findings
- Ramps: start from the midtone, add one shadow and one highlight before more shades; keep steps balanced; use a restricted palette and non-smooth tools (pencil, shape, fill, eraser). HIGH (primary page) — [Blockbench Minecraft Style Guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- Straight (value-only) ramps look dull and suit only some materials. MEDIUM — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- Light comes from the top left for items; the outline is shaded to match; item outline is "significantly darker" than the midtone; item grid is 16x16. HIGH — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide); [Compliance guideline](https://gist.github.com/Pomi108/2257f47eb42350ba39fc6ec32548448c) (top-left, "usually"); [Wanderers of the Rift](https://wanderers-of-the-rift.github.io/wotr-docs/docs/art/style-guide/Art%20Guidelines) (border follows lighting, bottom darker, avoid pure black). Also a Mojang bug-report remark that highlights go top-left, shadows bottom-right (seen as a search snippet only, LOW) — [MC bug search result](https://bugs.mojang.com/browse/MC-107612)
- Faults to avoid: brush noise ("adds no information"), banding (fat staircase bands), pillow shading (concentric rings), pancake shading (light and shadow on opposite sides ignoring form), jaggies (lines need a consistent step), inconsistent or overused dithering. HIGH — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- Anti-aliasing: place different-coloured border pixels by hand; avoid it where it makes banding. MEDIUM — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide). Generic pixel-art teaching: AA value should match the fill fraction of the neighbouring cell; AA on very small sprites reads as noise; AA on outer edges can look wrong on other backgrounds. MEDIUM — [Pixel Parmesan](https://pixelparmesan.com/anti-aliasing-fundamentals-for-pixel-artists)
- Banding is parallel same-length segments; "parallel tangents should generally be avoided", and contour-following banding produces pillow shading. MEDIUM — [Pixel Parmesan](https://pixelparmesan.com/anti-aliasing-fundamentals-for-pixel-artists)
- Faithful 32x (these are rules for 2x-resolution redraws, not vanilla 16x): keep the palette "limited to more or less than 10 colours" (the wording is ambiguous, the page itself says to confirm with the art director council); never change existing vanilla colours; add one or two colours only in hard cases; avoid lone pixels (pixel with no same-colour neighbour); darkest and lightest must not touch, use a transition colour; reduce colour bands to 1-2 px; avoid large single-colour areas; animated procedural textures (water, lava, portal, fire) are exempt from palette rules. HIGH for the quotes — [Faithful f32 guidelines](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines)
- Faithful per-material dithering: smooth metal none or mild linear; rough metal regular; contiguous stone "as much dithering as possible"; wood a lot of linear; sand heavy; honey and slime none; glass small, frame only; fur linear strands; leaves never. HIGH — [Faithful f32](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines)
- Faithful: lines that would be 2 px at double resolution "should almost always be 1 pixel wide" (also in Compliance). MEDIUM — [Faithful f32](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines); [Compliance](https://gist.github.com/Pomi108/2257f47eb42350ba39fc6ec32548448c)
- Compliance: shiny materials get strong highlights/shadows and no dithering; matte materials get lower contrast and dithering; "super-noisy textures usually look bad". MEDIUM — [Compliance](https://gist.github.com/Pomi108/2257f47eb42350ba39fc6ec32548448c)
- Wanderers of the Rift (a Minecraft-style mod): 1 px padding between item and 16x16 edge where possible; plants exempt from outline and padding; test against inventory grey `#8b8b8b`; "low-opacity pixels render at full opacity in game unless the developer codes an effect, do not rely on partial opacity"; blocks tile seamlessly in most cases. MEDIUM — [WOTR Art Guidelines](https://wanderers-of-the-rift.github.io/wotr-docs/docs/art/style-guide/Art%20Guidelines). The partial-alpha claim conflicts with the project guide's measurement (some GUI files use partial alpha) and with my background knowledge that vanilla renders translucent item pixels; treat the WOTR claim as UNVERIFIED for vanilla.
- Hue shifting: Mojang/Blockbench/Faithful/Compliance say nothing on hue shift. Pixel-art teaching says shadows toward blue/purple and highlights toward yellow/orange, and that "straight ramps" are the beginner fault ([Slynyrd Pixelblog 1](https://www.slynyrd.com/blog/2018/1/10/pixelblog-1-color-palettes); [Planet Minecraft palette post, as quoted in a search result](https://www.planetminecraft.com/blog/colour-depth/)). One tutorial snippet says keep saturation low at high brightness and increase it down the ramp ([gamedev.net colour palettes](https://www.gamedev.net/articles/visual-arts/color-palettes-r4964/), search snippet, LOW). Slynyrd also desaturates the ends of ramps. Sources disagree on whether highlights desaturate; none is Minecraft-specific. LOW to MEDIUM.
- Mojang artist (Jasper Boerstra, "Jappa") statement: you can make any style, "but the most important thing is to keep it consistent". Goals of 1.14 per a Sportskeeda explainer: more contrast, larger patterns, less fine detail. MEDIUM (quote via search snippet of the Minecraft.net interview; I did not open the article) — [Minecraft.net "Try new Minecraft textures"](https://minecraft.net/en-us/article/try-new-minecraft-textures); [Sportskeeda explainer](https://widgets.sportskeeda.com/minecraft/what-minecraft-texture-update)

### Inferences
- A per-texture "3-9 colours / median 7" or "5-6 step ramp" rule has no published source; it is only the project's own 25-file measurement. Keep it labelled [measured] and enlarge the sample.
- The 1.14 direction (larger patterns, less fine detail, more contrast) is itself a rule an agent can check: fewer, bigger clusters.

### Gaps
- No Mojang document with palette, hue-shift or noise numbers found. Jappa talks (video) not found or watched.
- Did not read Blockbench-linked Masteriano guides, Vanilla Tweaks or Stay True contributor guidelines.

## 2. How do respected mods keep a vanilla-consistent look? Published guidelines?

### Takeaway
Only one mod team with a published guide was found (Wanderers of the Rift). I found no CONTRIBUTING or art guide for Create, Farmer's Delight, Alex's Mobs, Quark, BoP, Aether, Twilight Forest, Naturalist, Friends & Foes, Unusual Prehistory, Fossils & Archeology or Prehistoric Nature. That is a search failure to report, not evidence they have none.

### Cited Findings
- WOTR guide (see section 1): Minecraft-inspired style, 16x16 ratio, larger files such as 64x64 allowed if they keep the 16-pixel look, cubes only (avoid cylinders, polygons), render small details such as teeth as flat texture not voxels, avoid sub-0.5 voxels. MEDIUM — [WOTR](https://wanderers-of-the-rift.github.io/wotr-docs/docs/art/style-guide/Art%20Guidelines)
- Vintage Story community HD pack states "1:1 with vanilla shapes and pixel structure" as its rule. LOW (search snippet) — [VS TrueScale 128 HD](https://mods.vintagestory.at/show/mod/37980)

### Inferences
- The common practice across consistent mods is "match the nearest vanilla sprite, reuse its palette", which is what the project guide section 2 already says.

### Gaps
- Named mods' guidelines: not searched at repo level (budget). Recommend a follow-up targeted search of each GitHub wiki.

## 3. Entity skins on cuboid models: texel density, UV layout, large creatures

### Takeaway
The one published entity rule is "one texture pixel per model unit, never stretched or mixed" (Blockbench). Vanilla entity sheets differ in size per mob. I found no published numbers for large-creature textures; Nublar's dinosaurs have no external benchmark.

### Cited Findings
- 1 texture pixel = 1 unit in Blockbench; do not squash or stretch; avoid elements smaller than 1 px (mixels) except slight inflation; top and front must be brighter than bottom and back, top "noticeably brighter" than bottom. HIGH — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- Only add higher-resolution detail if the texture is deliberately scaled up; otherwise stay at the base resolution. HIGH — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- One block is 16 px; a pixel is 6.25 cm. HIGH — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide)
- Vanilla mobs each have their own sheet size (creeper 64x32 is one example); 64x64 is not universal. LOW (search snippet of an MCreator page and a skin tool) — [MCreator entity model sizes](https://mcreator.net/wiki/entity-model-sizes)
- Faithful: vanilla mob faces ("mixel-faces") may stay as vanilla when upscaling looks bad, which shows vanilla itself has mixed-resolution details on mob faces. MEDIUM — [Faithful f32](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines)
- Hytale (cuboids plus planes, same constraint as Nublar): art director describes the style as low-definition pixel art meeting hand-painted 3D, no PBR; community docs give 32 px per block for standard cubes; all textures at one consistent pixel resolution. 32 px is community-reported, not official; the official best-practice guide is "to be released". LOW to MEDIUM — [allthings.how Hytale art style](https://allthings.how/hytale-texture-packs-and-art-style-explained); [Hytale modding docs](https://nevesb.github.io/hytale-modding-docs/reference/models-and-visuals/block-textures)

### Inferences
- The project's "one pixel = one unit" rule (guide section 9) is sound. For large dinosaurs it means texture sheet size grows with body size, or the pixel gets bigger on screen than vanilla mobs'. That trade-off (huge animals with 1-unit pixels look blocky next to vanilla; 0.5-unit pixels look mixed) has no published answer here; the lead needs to choose and then hold one density for all species.

### Gaps
- No source on texel density across vanilla mobs (pixels per block of body). Measuring needs vanilla files; see the policy note in section 8.
- No source on UV layout practice beyond "full box UV".

## 4. GUI and screen art conventions

### Takeaway
Nine-slice mechanics are documented on Minecraft.wiki and the project guide matches them, apart from one point I could not settle.

### Cited Findings
- Sprites in the `gui` atlas take a `.png.mcmeta` with `scaling.type` of `stretch` (default), `tile` or `nine_slice`; `width`/`height` are on-screen pixel sizes, required for tile and nine_slice; `border` is an integer or `left/top/right/bottom`, each the on-screen size of that slice. HIGH — [Minecraft.wiki Resource pack](https://minecraft.wiki/w/Resource_pack)
- The fetch summary said `stretch_inner` is "required if" nine_slice. I believe it is optional (default false). UNVERIFIED; recheck the live page before the project guide quotes it. (Only the first 100,000 of 166,133 characters of that page were read.)
- WOTR: GUI and sprite sheets align top-left with even grid spacing; nine-slice sections equal-sized; icons simplified but not flat; test on `#8b8b8b`. MEDIUM — [WOTR](https://wanderers-of-the-rift.github.io/wotr-docs/docs/art/style-guide/Art%20Guidelines)

### Inferences
- The guide's "nine-slice border smaller than half of the sprite" is plausible geometry but I found no source (UNVERIFIED).

### Gaps
- Vanilla button/hover/disabled states, bevel palette and font rules: not found in public text.

## 5. Visual tells that make players say "AI slop"

### Takeaway
The lead's premise is only partly supported. The tells that people publish are about image-model pixel art: blurry or anti-aliased borders, inconsistent grid, several colours inside one logical pixel. I found no real r/feedthebeast, r/Minecraft, Modrinth or CurseForge thread that lists tells for Minecraft mod textures. The list in the project guide section 13 is therefore reasoned, not community-sourced.

### Cited Findings
- AI pixel art tells: blurry borders, anti-aliased edges, inconsistent grid spacing, multiple colours inside what should be one pixel cell; repair means colour quantisation, grid snapping and per-cell majority vote with alpha preserved. MEDIUM (one developer article, no thresholds) — [dev.to: why AI pixel art looks fake](https://dev.to/handsupmin/why-ai-pixel-art-looks-fake-and-how-i-turned-it-into-real-pixel-art-5b1b)
- Steam comments on an AI-upscaled Terraria texture mod: "This aint HD, Pixels are just blurry now." LOW (a snippet, a single comment) — [Steam Workshop comments](https://steamcommunity.com/sharedfiles/filedetails/comments/1910486880)
- Community sentiment: itch.io has a "No AI" tag; sportskeeda coverage of backlash against an AI Minecraft building tool (not textures). LOW — [itch.io no-ai tag](https://itch.io/game-mods/tag-no-ai/tag-textures); [Sportskeeda](https://www.sportskeeda.com/minecraft/you-f-ing-idiots-ai-minecraft-app-faces-backlash-creators-community)
- Craft faults that read as "unconsidered" in any pixel art: pillow shading, banding, brush noise, inconsistent light, lone pixels. MEDIUM — [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide); [Pixel Parmesan](https://pixelparmesan.com/anti-aliasing-fundamentals-for-pixel-artists)

### Inferences
- A texture can be on-grid, hard-alpha and low-colour and still be called slop for incoherent detail or style drift from vanilla. Script checks catch the technical tells only; the "does it look like it belongs" check stays a human or reviewer check.

### Gaps
- No Reddit/Discord/YouTube evidence found; the extended search returned none. A direct Reddit search was not possible with the tools used.

## 6. Platform policy on AI assets

### Takeaway
This is MISSING from the project guide and matters for shipping. Modrinth now bans primarily AI-generated images on the project page and requires disclosure for assets that are primarily or entirely AI output. CurseForge has no rule on textures that I could find.

### Cited Findings
- Modrinth (announced 2026-08-13, 45-day grace ended 2026-09-27): AI-generated images may not be used as icon, banner, gallery or description images; projects "cannot be entirely or primarily comprised of" AI output; a "Contains AI-generated content" disclosure is required for substantial AI code, for assets "primarily or entirely a product of AI output", and for AI-reliant page elements; AI-assisted work with a primary and significant human contribution is allowed but disclosed. Textures and models are not named, so they fall under "assets". HIGH (primary page read) — [Modrinth AI policy and disclosures](https://modrinth.com/news/article/ai-policy-and-disclosures/); rules text: [Modrinth Content Rules](https://modrinth.com:443/legal/rules)
- CurseForge: no AI rule for textures found; showcase images that are AI-modified and could misrepresent the mod need a disclaimer; the Minecraft ModJam 2026 contest bans AI avatars and gallery images. MEDIUM (search results only, not full policy) — [CurseForge support article](https://support.curseforge.com/support/solutions/articles/9000197279); [ModJam terms](https://mod.curseforge.com/minecraft/modjam2026/terms-and-conditions/)
- Nexus Mods: AI content allowed, with mandatory disclosure and removal on credible complaint. LOW (search snippet) — [PC Gamer on Nexus](https://pcgamer.com/games/nexus-mods-takes-the-valve-approach-to-ai-generated-content-no-outright-bans-but-mandatory-disclosures)

### Inferences
- Because the guide sends agent drafts through hand code (grid snap, palette, hard alpha) and only the lead's approved art ships, the "human primary contribution" line is the safe one. Record in each art task who drew what, so a disclosure decision is possible later.
- Never use AI-made sprites as the Modrinth icon or gallery images.

### Gaps
- Planet Minecraft and Minecraft Marketplace AI policies not searched. Modrinth page read through a summariser; check the live rules text before relying on section numbers.

## 7. Outside-Minecraft sources (Stardew, Terraria, Celeste, Vintage Story, Hytale, Core Keeper, teaching sources)

### Takeaway
Searches for studio art bibles (Stardew, Terraria, Celeste, Core Keeper) returned no primary document with texture rules; Pedro Medeiros's Celeste-era tutorials exist at blog.studiominiboss.com/pixelart but I did not read them. What I could read is general pixel-art craft, which mostly agrees with the Minecraft sources.

### Cited Findings
- Slynyrd: hue-shifted ramps beat straight ramps; build a big palette of ramps, then pull small palettes from it. MEDIUM — [Slynyrd Pixelblog 1](https://www.slynyrd.com/blog/2018/1/10/pixelblog-1-color-palettes)
  - Maps to Minecraft: supports the guide's "one ramp per material, reuse across sprites".
  - Does NOT transfer: Slynyrd's saturated, strongly hue-shifted palettes (40+ colours for a scene) are wrong for vanilla, whose stone is grey and leather hue-constant by the guide's own measurement.
- Banding and AA (Pixel Parmesan, section 1). Maps: same faults as Blockbench lists. Does NOT transfer: AA on outer edges is advised against in Minecraft because items use hard alpha and need a clean silhouette on the `#8B8B8B` slot; free-form AA fits scaled or rotated sprites in other games, not 16x16 items.
- Hytale (cuboid plus plane models, hand-painted gradients inside textures): — [allthings.how](https://allthings.how/hytale-texture-packs-and-art-style-explained). Maps: confirms cuboid models can carry painted shading. Does NOT transfer: Hytale's painted gradients and 32 px density break the vanilla 16x flat-cluster look.
- Pedro Medeiros (Celeste) as a source: existence of tutorials confirmed, content not read. UNVERIFIED for any rule — [80.lv collection](https://80.lv/articles/an-ultimate-collection-of-pixel-art-guides)

### Inferences
- Outside sources help with process (ramps, banding, silhouette) but add no number the Minecraft sources lack.

### Gaps
- Stardew Valley, Terraria, Core Keeper, Vintage Story official art guidance: not found. Vintage Story's wiki has no resolution standard.
- The caioraphael pixel-art fundamentals page returned 404.

## 8. Which rules are scriptable, and what tools exist

### Takeaway
Most technical rules are easy to check in a short script; no ready open-source linter covers them. Only a palette linter exists.

### Cited Findings
- `pixel-art-lint`: palette and colour-mode rules from a TOML file, can seed from a Lospec palette, exit code 1 for CI. Closed or unclear licence; no source repo found. LOW — [DEV: enforce a consistent pixel-art palette](https://dev.to/vicero/how-to-enforce-a-consistent-pixel-art-palette-4alo)
- Grid-snap and colour-quantise repair (MonoPix) exists as a fix tool, with no pass/fail thresholds. LOW — [dev.to](https://dev.to/handsupmin/why-ai-pixel-art-looks-fake-and-how-i-turned-it-into-real-pixel-art-5b1b)
- No tool found for orphan-pixel count, pillow-shading or ramp-hue checks.

### Inferences
Checks a project script can run (names are my proposal; thresholds must come from vanilla measurement, not from me):
- alpha set is {0,255} for items, blocks, entities (guide already states this).
- opaque colour count within a band.
- mixel test: downscale by 2 and upscale by 2; if the result equals the original, the texture is a stretched mixel texture; also detect uniform NxN blocks.
- lone-pixel count using the Faithful definition (no same-colour 4-neighbour); the guide measured about 25 percent in vanilla, so the threshold is a tolerance band, not zero.
- ramp check: sort a material's colours by luminance, check monotonic steps and that the darkest never touches the lightest (Faithful rule).
- silhouette/outline check: edge pixels darker than their inside neighbours.
- 3x3 tile seam check for blocks: mean colour difference across the seam vs inside.
- Policy note: palette distance to vanilla needs vanilla pixels. The project memory says commercial game files from local installs are not to be studied; the guide's [measured] tags were taken from local vanilla files. The lead should decide whether that counts, or whether to use a public source (Minecraft.wiki sprite images, Mojang's published assets) instead. I make no call on it.

### Gaps
- Open-source linters on GitHub not exhaustively searched.

## 9. Three-way audit of the project guide

Legend: CONFIRMED (a source agrees), CONTRADICTED (a source disagrees or the cited source does not say it), MISSING (a rule found that the guide lacks).

### CONFIRMED
- Sec 2.3 midtone, then one shadow and one highlight; Sec 2.4 draw with pencil, line, fill, no filter or smoothing. Blockbench. HIGH.
- Sec 3 "darkest not beside lightest; add a middle shade". Faithful f32. HIGH.
- Sec 4 1 px dark outline, not pure black, bottom/right darker. Blockbench, WOTR, Compliance, Faithful. HIGH.
- Sec 5 top-left light, and the faults list (pillow, banding, pancake, noise, jaggies). Blockbench. HIGH.
- Sec 5 "no large single-colour area". Faithful, Compliance. HIGH.
- Sec 6 hard alpha for item/block textures (guide's own measurement; WOTR also says do not rely on partial alpha). MEDIUM.
- Sec 8 check a 3x3 wall early. Blockbench. HIGH.
- Sec 9 one pixel per model unit; no stretching or mixed resolution; top and front lighter than bottom and back. Blockbench. HIGH.
- Sec 11 nine-slice meta fields (type, width, height, border). Minecraft.wiki. HIGH.
- Sec 11 and sec 6 slot grey `#8B8B8B` as the test background. WOTR. MEDIUM.
- Sec 13 first-bullet on soft edges and off-grid pixels as AI faults. dev.to. MEDIUM.

### CONTRADICTED or overstated
- Sec 3 and 13 "more than about 10 colours in an item [source F32]": Faithful's actual wording is "more or less than 10 colours" and it applies to 32x redraws. Source cannot back a hard 10. Keep as [measured] only. MEDIUM.
- Sec 5 lone pixels: Faithful says avoid them; the guide's measurement says about 25 percent of vanilla 16x pixels are lone. The guide already notes this, but should state that the published rule is stricter than vanilla at 16x. Sources disagree. MEDIUM.
- Sec 3 "saturation decreases from shadow to highlight in every coloured ramp [measured]": pixel-art teaching sources split (Slynyrd desaturates the ends, others raise saturation toward the shadow); the claim rests on 6 items. Present as one measured trend, not a rule. LOW.
- Sec 3 "hue shift toward blue/purple shadows is correct for some materials only [source PMC]": the PMC post as quoted says shadows go toward blue/purple and highlights toward red/yellow without exceptions; the "some materials only" part is the project's measurement, not the source's. LOW.
- Sec 11 "keep a nine-slice border smaller than half the sprite [MCW-RP, weak]": the wiki page read does not state it. UNVERIFIED.
- Sec 6 "partial alpha only in some GUI files": WOTR says partial alpha renders as full opacity in-game. Sources disagree; test in game. UNVERIFIED.
- Source table PMC-FORUM is a search summary only; no URL. Drop it or find the post.

### MISSING from the guide
- Platform policy (Modrinth disclosure and image ban; CurseForge disclaimer). HIGH. See section 6.
- A single texel density rule for large creatures across species, and a statement of how the mod sits against vanilla mob density. No source; project must set it. Add as an explicit project decision.
- Mixel rule as a checkable test (the downscale-upscale test) and the rule "avoid elements under 1 px". Blockbench. HIGH.
- Entity light order: top "noticeably brighter" than bottom. Present partly in sec 9; add "noticeably".
- AA rule: hand-placed AA only; no AA on outer item edges because of hard alpha. MEDIUM.
- Parallel-tangent / banding along contours as a reason for pillow shading. MEDIUM.
- 1 px padding for item sprites (WOTR) versus the guide's measured 2 px sides / 1 px top and bottom: not a conflict, but state both.
- Per-material dithering table from Faithful (stone heavy, wood linear, leaves never, honey none). The guide's table lacks stone-polished, sand, fur/hair, leaves. Caution that these are 32x values.
- A scripted-check list (section 8) so reviewers answer pass/fail from numbers, not eyes alone.
- Cuboid-model craft: small details such as teeth as flat texture, not sub-voxel cubes (WOTR, Blockbench "planes with transparent pixels"). MEDIUM. Relevant to Nublar teeth, claws, feathers.
- Animated textures: all frames same size, `.mcmeta` required (WOTR; Minecraft.wiki). Relevant to particles. MEDIUM.

## Open questions for the lead (design, not technical)
- Texel density for the largest dinosaurs (1 px = 1 unit as in vanilla, or finer). No outside source settles it.
- Whether vanilla-derived measurements from local files are allowed under the "no reverse engineering" memory rule, or whether the measured numbers must be replaced by public-source measurements.
