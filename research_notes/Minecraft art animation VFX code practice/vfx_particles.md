# Minecraft VFX and particles: best practice and audit of Project Nublar rules (2026-12-01)

Scope note. The research budget was about 15 calls. Several asked-for areas returned no usable primary source (Terraria, Hytale, Vintage Story, Dead Cells VFX, Create/Alex's Caves/Mowzie/Ars/Farmer's Delight/Particular/Effective code, Snowstorm component docs beyond one tutorial, camera shake accessibility in Minecraft). They are listed under Gaps in each section. Nothing was invented to fill them.

Method note on vanilla code. Items marked [code 26.2] come from the decompiled Minecraft 26.2 classes that the project's own Minecraft lookup server returns for this workspace (Mojang mappings). I read only these classes: CampfireSmokeParticle, SingleQuadParticle, ExplodeParticle, TerrainParticle, BaseAshSmokeParticle, ParticleStatus, ParticleEngine (first 120 lines). No game asset (texture) was opened. Decompiled names can differ from the compiled jar, so confirm with the lookup server's get-class-members before copying a signature.

Confidence key: HIGH = primary source or two independent sources agree. MEDIUM = one good source. LOW = secondary or inference. UNVERIFIED = could not confirm.

---

## 1. Vanilla particle conventions (sprites, frames, colour, alpha, lifetime, size)

### Takeaway
Vanilla particles are small, mostly grey or white sprites tinted in code, with hard-coded per-class lifetimes, sizes and motion. Frame choice is either by age (`setSpriteFromAge`) or random per particle (campfire smoke). The project's "by age" rule matches the ash/explode family but NOT campfire smoke, which the rule names as its model. The project's 16x16 size is not confirmed against any vanilla particle file.

### Cited Findings
- `SingleQuadParticle` default `quadSize` is `0.1 * (rand*0.5+0.5) * 2`, i.e. 0.1 to 0.2 blocks; colour defaults to white (1,1,1) and alpha 1. Subclasses scale it. [code 26.2] HIGH (direct code, version stated). Source: lookup server, class `net.minecraft.client.particle.SingleQuadParticle`.
- `setSpriteFromAge(SpriteSet)` calls `sprites.get(age, lifetime)`: the frame follows age as a fraction of lifetime. Used by `ExplodeParticle` and `BaseAshSmokeParticle`. [code 26.2] HIGH. NeoForge docs describe the same pattern ("start with `spriteSet.first()`, call `setSpriteFromAge` in tick; call it again if you change age or lifetime in the constructor") for 26.1: [NeoForge particles](https://docs.neoforged.net/docs/rendering/particles).
- Campfire smoke (the project's named style model) does NOT use age-based frames. Its provider calls `sprites.get(random)`, so each puff keeps one random frame of the 12. [code 26.2] HIGH. Consequence: the "campfire-smoke style, by age" rule mixes two things. Campfire smoke gets its look from one large soft puff frame per particle, scaled x3, alpha 0.9, fading out over the last 60 ticks (alpha -0.015 per tick), translucent layer.
- Campfire smoke numbers: `scale(3.0)`, `setSize(0.25, 0.25)`, lifetime `rand(50)+80` (cosy) or `+280` (signal fire), gravity `3.0E-6` (almost none), start alpha 0.9 (cosy) or 0.95 (signal), horizontal jitter `rand/5000` per tick, layer TRANSLUCENT. [code 26.2] HIGH.
- Wiki frame counts: campfire smoke 12 (textures 0-11), soul 11, gust 12, cherry leaves 12, small gust 7, bubble pop 5, water wake 4, sonic boom 16. [Minecraft Wiki, Particles](https://minecraft.wiki/w/Particles_(Java_Edition)) MEDIUM (counts are texture files linked on the page; the page does not say they are the animation lengths). The project style guide already holds splash 4, bubble pop 5, sweep 8, soul 11, campfire smoke 12, sonic boom 16 (item 10), so only the extra counts are new.
- Terrain/block-break particles are the block's own sprite: tint 0.6 grey times the block's tint colour, `quadSize /= 2`, gravity 1.0, and each particle draws a random 1/4 by 1/4 sub-square of the block texture (`uo`, `vo` random 0-3 divided by 4). Layer chosen from the sprite (opaque or translucent). [code 26.2] HIGH. This is the vanilla pattern for "dust of the ground under the foot": take the block's sprite, darken to 0.6, tile from a small crop.
- Explode/poof family: grey tint `0.7 + rand*0.3`, `quadSize = 0.1*(rand*rand*6+1)` (many small, few large), lifetime `16/(rand*0.8+0.2)+2` (long tail of short lives), gravity -0.1, friction 0.9, motion jitter +/-0.05, OPAQUE layer, frame by age. [code 26.2] HIGH.
- Ash/smoke base: friction 0.96, `quadSize *= 0.75*scale`, size ramps from 0 to full over the first 1/32 of life (`clamp(age/lifetime*32,0,1)`), lifetime `maxLifetime/(rand*0.8+0.2)*scale`, OPAQUE layer, frame by age, random grey `rand*colorRandom`. [code 26.2] HIGH.
- Vanilla uses two layer kinds for single quads, OPAQUE (cutout, hard alpha) and TRANSLUCENT (campfire smoke, block bits with translucent sprites). Dust-like grey puffs in vanilla (explode, ash) are OPAQUE, i.e. hard-edged cutout sprites with no partial alpha. [code 26.2] HIGH. This supports the project rule "hard alpha for items and blocks" extending to puffs; it contradicts a soft translucent dust.
- Sprite size in files: UNVERIFIED for Java 26.x. Bedrock's old `particles.png` is 128x128 with most cells 8x8 (doc example uses `uv_size` 8x8 and an "animated" smoke walk from the largest to smaller cells). [Microsoft Learn, Particle Effects](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects) HIGH for Bedrock, says nothing about Java 26.x files. A pack guide says a 64x64 atlas gives 8x8 cells ([search result](https://modrinth.com/resourcepack/particles-remastered!)), LOW. I found no public page giving the pixel size of the Java `campfire_smoke_*` files. The mod's current `dust_0..3` at 16x16 therefore cannot be called "the campfire-smoke size" from evidence.
- Particle definition JSON: a `textures` array; listing several textures makes an animation that cycles in order. Path of the file must match the particle id. [Fabric docs, custom particles](https://docs.fabricmc.net/develop/rendering/particles/creating-particles) HIGH (page shown for 26.3 to 1.20.4, no version split). NeoForge: a particle on the `LOCATION_PARTICLES` atlas needs a description file, or its textures are not added and a `registerSpriteSet` type throws "Failed to load description" ([NeoForge 26.1](https://docs.neoforged.net/docs/rendering/particles)). HIGH.
- Wiki dust particle: lifetime is a random 8 to 40 ticks times scale, scale clamped 0.01 to 4. [Minecraft Wiki, Particle format](https://minecraft.wiki/w/Particle_format) MEDIUM (one source; it is the dust option, not the generic puff).

### Inferences
- A "per-age" dust is valid vanilla practice (explode, ash). Calling it "campfire-smoke style" is loose: copy campfire smoke's look (large, soft, translucent, slow, fades last 60 ticks) or copy ash/poof (opaque, hard alpha, shrinking frames by age), not both. Pick one per effect.
- Vanilla's own ground dust is the block's own texture crop at 0.6 brightness with halved size. A Nublar "ground-tinted" puff could reuse that mechanism for footstep chips and keep custom grey sprites for the cloud only.
- Sizes that vanilla uses (0.1 to 0.2 blocks for generic; campfire 0.75 after x3 with 0.25 hitbox) give a scale for creature mass: a puff of 0.1 block next to a 3-block-tall dinosaur reads as a speck.

### Gaps
- Pixel size of the Java `particle/*` files (8x8 vs 16x16): no public source. Needs a minecraft.wiki file page or a one-time lookup by the lead; the style guide already says no vanilla particle was measured.
- Lifetimes/counts per event for crit, splash, sculk, cherry, trial spawner: not retrieved.

---

## 2. Java modding technical practice (1.21.x to 26.x)

### Takeaway
Register a `ParticleType`, a client `ParticleProvider` (via `registerSpriteSet`), and a `particles/<id>.json`; the pipeline changed in 26.x (render state, `SingleQuadParticle.Layer`, `ParticleGroup`). Use the pooled group/limit machinery rather than your own caps, and treat "Decreased/Minimal" as something your code must honour.

### Cited Findings
- NeoForge 26.1: providers register in `RegisterParticleProvidersEvent` (client mod bus) with `registerSpriteSet` (sprites from JSON) or `registerSpecial`; a custom `ParticleRenderType` is a stringified `Identifier` linked to a `ParticleGroup` in `RegisterParticleGroupsEvent`; **each group holds up to 16,384 particles and evicts the oldest when full**; custom `SingleQuadParticle.Layer` pipelines should be based on `RenderPipelines#PARTICLE_SNIPPET`. [NeoForge docs, 26.1](https://docs.neoforged.net/docs/rendering/particles) HIGH for 26.1; not checked for 26.2 changes.
- Fabric: `FabricParticleTypes.simple()` registered with `BuiltInRegistries.PARTICLE_TYPE`; client factory registered through `ParticleProviderRegistry` (page lists `EndRodParticle.Provider::new` as a borrow-the-behaviour shortcut); JSON `textures` array animates. [Fabric docs](https://docs.fabricmc.net/develop/rendering/particles/creating-particles) MEDIUM: page gives no version-specific note, and the project's cross-loader plan means one common provider class and two registration shims.
- 26.2 `ParticleEngine`: `add()` consults `Particle#getParticleLimit()` (a `ParticleLimit`) and drops the particle when the limit for that kind is full; counts tracked with `trackedParticleCounts`; render order is SINGLE_QUADS, ITEM_PICKUP, ELDER_GUARDIANS; `createTrackingEmitter(entity, options, lifetime)` exists for an entity-following emitter. [code 26.2] HIGH. A per-kind cap is therefore a built-in hook, not something to write.
- `ParticleStatus` has ALL, DECREASED, MINIMAL (`net.minecraft.server.level`) and is part of `ClientInformation`, i.e. the SERVER knows each player's setting. [code 26.2] HIGH. Whether `ServerLevel#sendParticles` filters by it: UNVERIFIED (not read).
- Vanilla is inconsistent about the setting: a Mojang bug report proposes about 50% of particles on Decreased and 10 to 20% on Minimal as a request, not as documented behaviour; mace smash and gust emitter particles ignore it. [Mojang bug MC-270216 (search summary)](https://bugs.mojang.com/browse/MC-270216), [Wiki Particles](https://minecraft.wiki/w/Particles_(Java_Edition)) LOW to MEDIUM (bug tracker summaries only).
- Performance mods exist because of count problems: Smart Particles caps active particles (default 5,000, nearest/in-view first); PartiCull scales spawn rate with FPS; Particle Culling skips out-of-view particles. Authors' own benchmarks only. [CurseForge Smart Particles](https://www.curseforge.com/minecraft/mc-mods/smart-particles) LOW (self-reported numbers).
- Subtle Effects (open design reference for vanilla-consistent extras: dust clouds when running or landing, smoke textures like campfire smoke) ships a particle render distance, built-in culling, and a toggle for every feature; its FAQ treats a feature that cannot be disabled as a bug. [Modrinth Subtle Effects](https://modrinth.com/mod/subtle-effects) MEDIUM. It is the nearest living precedent to Nublar's dust/footstep set.

### Inferences
- Each Nublar particle should declare a `ParticleLimit` (26.2 API, confirm) or sit in a group that has the 16,384 default, and read the particle setting for any effect it spawns on the server. Both are codeable and testable.
- Server to client: either `sendParticles` (vanilla payload, setting handled by vanilla if it filters) or a custom payload when the effect needs per-species data. Custom payloads are your own job to cull by distance. The choice is a technical default, not a lead decision.

### Gaps
- No source on `sendParticles` filtering, packet batching, or distance rules in 1.21.x to 26.2.
- Fabric port notes for 26.2 particles ("Porting to 26.2" exists on the Fabric sidebar) were not read.
- Create, Alex's Caves, Mowzie's, Ars Nouveau, Farmer's Delight, Visuality, Particular, Effective, Particle Rain, Wakes: no source retrieved; praise/complaint pattern unverified. Do not cite them as evidence.

---

## 3. Bedrock particle system and Snowstorm: ideas that transfer

### Takeaway
The Bedrock model gives a clean vocabulary: emitter (rate: steady or burst, active time, shape), particle (lifetime, size, motion, acceleration, drag), appearance (animated UV, colour gradient, tint a white base). It transfers well to a design spec, less so as code.

### Cited Findings
- Emitter has Steady mode (rate per second plus a maximum alive count; the tutorial uses 30 per s, max 100) or burst; Active Time limits emitter life; Shape defaults to a point. [Microsoft Learn, Particle Effects](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects) HIGH.
- Size is a radius (0.25 gives a 0.5-block quad); speed random 2-4 m/s; acceleration (0,3,0) for rising smoke, drag 2 plus a random 0-1 per particle; lifetime random 1-3 s; "to get a slow fade-out, randomize" lifetime. Same page. HIGH.
- Frame animation: UV mode Animated, UV step, max frame, stretch to lifetime (frames spread equally over life), loop off. The largest-to-smallest vanilla smoke atlas run is the recommended base. Same page. HIGH.
- "The base texture is white, which is a great starting point for tinting particles"; random colour is picked from a gradient with a per-particle random 0-1. Same page. HIGH. This supports white/grey sprites tinted in code, against coloured sprites.
- Units are blocks and seconds (m/s, m/s^2); effects are client-side only, so the server never knows a particle failed. Same page. HIGH.
- Snowstorm shows FPS and live particle count in the preview. Same page. HIGH.

### Inferences
- Port as a spec: for each Nublar effect write rate or burst count, lifetime range, size range, initial speed, drag, gravity, colour source, frame mode. Seven numbers, checkable.
- Bedrock gradients (colour over life, size over life) are not in Java but `getQuadSize(partialTick)` and `alpha` in `tick` give them (vanilla's ash ramps size in the first 1/32 and campfire fades alpha in the last 60 ticks).

### Gaps
- wiki.bedrock.dev page returned 404; Microsoft's particle reference pages (curves, Molang variables, limits) not read. No Microsoft guidance on particle quality or performance found.

---

## 4. Game-VFX craft (from outside Minecraft) and how each maps

### Takeaway
Three-stage timing, size scaled to importance, restrained value range, short lifetimes and clarity-over-spectacle all transfer. High saturation, glow, motion blur and alpha layering mostly do not, because Minecraft quads are tiny hard-edged cutouts with no bloom.

### Cited Findings
- Riot LoL VFX Style Guide (2017) rests on gameplay, value, colour, shape and timing; goals are clarity, less clutter, theme support, delight. [Riot Nexus](https://nexus.leagueoflegends.com/en-us/2017/10/dev-leagues-vfx-style-guide/) (outline) and [VFX Apprentice summary](https://www.vfxapprentice.com/blog/10-league-of-legends-vfx-design-tips) MEDIUM (I read the secondary summary; the PDF link redirected and was not read).
  - Scale effect size to the attack's weight; a basic hit must not look like an ultimate. Maps: scale dust and impact to creature mass (Compsognathus puff, Brachiosaurus stomp). Transfers.
  - Avoid pure black and pure white; paint the body in mid values and reserve the brightest spike for the first flash. Maps: dust sprites in mid greys, one lighter pixel group at impact. Transfers; vanilla smoke uses 0.7-1.0 grey for the same reason.
  - Timing as three stages: short anticipation, impact reaching peak "within the first quarter of the lifespan", smooth dissipation. Maps: footstep dust should be largest/brightest in the first third of life then fade. Transfers; vanilla ash grows in the first 1/32, campfire smoke fades in the last 60 ticks.
  - Keep effects short; lingering particles cost overdraw. Transfers, strongly (translucent sorting).
  - Do not stack or layer many alpha shapes (silhouette illegible). Transfers. Does not transfer: "hand-paint soft and hard edges" and "secondary elements with decreased opacity and blurred shapes", because vanilla sprites have hard alpha and no blur.
  - Highest saturation range for VFX versus muted environment. Does NOT transfer: Nublar dust and blood are earthy and low-saturation by design; use saturation only for rare telegraph effects.
- Riot "Clarity in League": attention should match importance; gameplay readability prevails over theme; effects should be intentional; "visual noise adds up quickly"; telegraph with audio before impact; do not imply more reach than the real hitbox. [Riot, Clarity in League](https://www.leagueoflegends.com/en-us/news/dev/clarity-in-league/) HIGH for the quoted ideas. Maps: footstep dust must not hide the animal's feet or the player's view of a herd; pair with sound.
- Hit flash 1-2 frames, smear frames cheap in pixel art, 3-8 debris pixels for light hits and bigger bursts for kills, cut particle count in half when many effects are on screen; screen shake 4-8 frames melee and 10-16 for explosions; if testers feel dizzy cut horizontal shake first. [Gamineai combat FX guide, 2026](https://gamineai.com/blog/pixel-art-combat-fx-hitstop-smear-frames-impact-timing-2026) LOW (single blog, game-feel rules for 320x180 side-scrollers). Maps loosely: ideas of restraint and halving counts transfer; frame counts do not (Minecraft runs 20 ticks per second, so 2 frames = 100 ms; a "1-2 frame flash" is 1-2 ticks).
- Noita designers: realism can hurt play; test features for gameplay, not simulation accuracy. [Game Developer, Road to the IGF: Noita](https://www.gamedeveloper.com/game-platforms/road-to-the-igf-nolla-games-i-noita-i-) MEDIUM. Does NOT transfer: per-pixel simulation; Minecraft particles are billboard quads.
- Dead Cells: hand-keyed poses first, interpolated frames added only when the motion reads with as few frames as possible; VFX give attack poses their force. [Habr post by a Motion Twin dev (search summary)](https://habr.com/post/416589) LOW (summary of a Russian-language post, not read in full). Maps: choose the fewest dust frames that read (4 is fine).
- "Anticipation carries much of an effect's punch" and "less is more" appear on skill-listing pages that cite no primary source; the "80% before contact" figure is UNVERIFIED and must not be used. [search result](https://skillselion.com/skills/omer-metin/skills-for-antigravity/vfx-realtime)

### Inferences
- A particle's life should follow Riot's three-stage shape even with 4 sprite frames: frame 0 densest and brightest, last frame breaks into specks (the project's D340 sprite description already does this), size grows then alpha fades.
- Hit flash and hitstop concepts do not map without a decision about freezing animation; Minecraft has no hitstop for mobs and adding one would be a gameplay change. Out of scope for particles.

### Gaps
- Terraria, Hytale, Vintage Story and Dead Cells VFX production sources: nothing usable found. RealTimeVFX threads: a pixel-art thread returned only Noita speculation; no GDC VFX talk retrieved. Riot's PDF text not read, so rules with numbers (saturation ranges) are unconfirmed.

---

## 5. How respected mods do VFX; datapack and resource-pack VFX; camera shake

### Takeaway
Little hard evidence retrieved. The reliable precedent is the pattern shared by Subtle Effects and Recrafted: small, vanilla-like sprites, a toggle for each effect, culling, and a render distance.

### Cited Findings
- Subtle Effects (dust clouds, falling sparks, smoke with campfire-like textures) is configurable per feature, culls, and has a particle render distance. [Modrinth](https://modrinth.com/mod/subtle-effects) MEDIUM.
- Existing project research (Recrafted): grey sprites tinted at spawn, spawn chance that follows speed, a limit of 1 on emitter particles, slow updates when resting, skip when out of view, an effects-quality preset. (Already in `reports/Recrafted visual and sound overhaul for Beta.md`, backlog rows 8, 10, 11; not repeated.)
- The Particles setting alone is not enough for complaints: mods such as Particle Filter exist because "Minimal removes almost all of them everywhere"; players want per-effect hiding. [CurseForge Particle Filter](https://curseforge.com/minecraft/mc-mods/particle-filter) LOW.
- Camera shake in Minecraft mods: the only guidance found is general (cut horizontal shake first when testers feel dizzy; [Gamineai](https://gamineai.com/blog/pixel-art-combat-fx-hitstop-smear-frames-impact-timing-2026) LOW). The project already plans a shake toggle; see audit.

### Gaps
- No usable source for: Create, Alex's Caves, Mowzie's Mobs, Ars Nouveau, Farmer's Delight, Visuality, Particular, Effective, Particle Rain, Wakes; display entities / core shader VFX conventions; Minecraft-specific accessibility conventions for camera shake (e.g. Vanilla's own "Screen Effects" and "Distortion Effects" sliders exist but I did not source them here).

---

## 6. Scriptable rules (checkable in CI)

All are derived from the cited findings above; checks themselves are inference.

- Sprite checks (PNG): hard alpha only (0 or 255) for OPAQUE-layer particles; uniform size per particle id (all frames identical dimensions); frame count in the set {4,5,7,8,11,12,16} or documented exception; at most 9 opaque colours per sprite and a shared ramp per material; no pure black (0,0,0) and no pure white (255,255,255) body pixels (Riot value rule); sprites grey/white if code tints them (saturation below a threshold), so a coloured sprite that is also tinted is flagged.
- JSON checks: every `particles/<id>.json` has a `textures` list whose files exist; id equals file name; every particle type has a provider registration (NeoForge fails at load otherwise).
- Code/test budgets (GameTest or unit test on the provider/emitter, not on art): each effect declares `count` per event, `lifetime` range, `quadSize` range, `ParticleLimit`; test asserts events spawn at most N particles and lifetime at most M ticks; a herd test (20 animals running) asserts a total particle ceiling (set by the lead or by measurement on player hardware); particle count is 0 when the Particles setting is MINIMAL for non-essential effects; effects skip beyond a render distance.
- Judgement stays manual: silhouette readability at distance, "feels like vanilla", timing feel.

---

## AUDIT: project rules and plan values

Tags: CONFIRMED / CONTRADICTED / MISSING.

| # | Project rule or value | Verdict | Evidence and note |
|---|---|---|---|
| 1 | Effect sprites are grey/white, tinted in code (D340 "30% paler than the ground", own size and opacity) | CONFIRMED | Bedrock doc says white base is best for tinting; vanilla explode/ash tint greys in code; terrain particles use 0.6 x block tint ([Microsoft Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects), [code 26.2]). Note vanilla darkens (0.6) for block dust; "paler than the ground" goes the other way. Check by eye in game: pale dust on pale sand reads weak. LOW-MEDIUM. |
| 2 | "Campfire-smoke style, 16x16, played by age" | CONTRADICTED (in part) | Campfire smoke picks a random frame (`sprites.get(random)`), it is not played by age; age-played families (explode, ash) use OPAQUE hard-alpha layers, campfire is TRANSLUCENT. The two styles differ. HIGH [code 26.2]. Decide which one the dust copies. |
| 3 | 16x16 as the sprite size | UNVERIFIED | No public source gives Java 26.x particle file sizes; Bedrock's atlas used 8x8 cells. The project style guide itself says no vanilla particle was measured. Needs one lookup. (Also: Recrafted's sprites are smaller, 5x5 / 2x2, per the earlier report.) |
| 4 | Hard alpha (0 or 255) on item/block textures; no partial alpha | CONFIRMED for opaque-layer particles (explode, ash); NOT stated for particles | Style guide section 10 gives no alpha rule for particles. Add: choose OPAQUE or TRANSLUCENT per effect; opaque puffs use hard alpha, translucent smoke may use the code alpha fade. MISSING rule. |
| 5 | Dust: spawn chance by speed with a cap and 1-2 puffs when no footstep key (backlog row 10, from Recrafted) | CONFIRMED | Same pattern in Subtle Effects' running/landing dust (configurable, culled). MEDIUM. |
| 6 | Footprints and rest-particles update every 5th tick beyond 2 blocks (backlog row 11) | CONFIRMED (sound practice) | Consistent with culling mods and Recrafted's own practice; no vanilla source. MEDIUM. |
| 7 | One effects-quality preset over low-effect switches (row 8) | CONFIRMED, but MISSING a hook | Vanilla already exposes `ParticleStatus` ALL/DECREASED/MINIMAL and the server receives it; the plan never says Nublar effects must read it. Add: every effect reads the vanilla Particles setting first; the Nublar preset sits on top. [code 26.2] HIGH. |
| 8 | Particles in plan: roar breath rings 3 faint 16x16 air sprites; foggy breath; spit; blood; plant bits; Zzz | CONFIRMED as scope; MISSING numbers | Plan states art but no count per event, lifetime, size or gravity for any effect except the Basic Generator smoke ("vanilla `large_smoke`", D463). Vanilla gives a template of 7 numbers per effect (section 3). Add the table. |
| 9 | Dust effect scales with creature mass (D404 body impacts reuse frames; "own size") | CONFIRMED in principle (Riot: scale to weight) | MISSING: no size formula. Vanilla generic quad is 0.1-0.2 blocks; a single scale rule (for example size proportional to the cube root of mass, capped) should be written, with the cap checked on herd tests. Inference, LOW. |
| 10 | Pack-friendly ids, vanilla-style particle JSON (D362) | CONFIRMED | NeoForge and Fabric docs both require `particles/<id>.json`; the format is the vanilla one. HIGH. |
| 11 | Plan: footprints and "slow-fading prints" by body size; `quadSize` etc. | MISSING | Footprints are flat ground quads, not billboard particles. Vanilla has no flat-decal particle; they need a custom render layer (NeoForge: `RegisterParticleGroupsEvent`, 26.1, with its own 16,384-per-group cap) or a decal entity. Plan row does not say which. |
| 12 | Screen shake from every footstep (backlog line 4145: "Dust, footprints and screen shake still come from every footstep") | MISSING accessibility | No toggle or intensity slider is stated for shake (the plan has BH.1 low-effects switches; confirm that shake is one). Cut horizontal first if testers feel unwell (LOW source). Vanilla has distortion/screen-effect sliders; not sourced here. |
| 13 | Sprite frame counts: 4 dust frames, 3 breath sprites | CONFIRMED | Within the vanilla range (water wake 4, bubble pop 5, small gust 7). MEDIUM. |
| 14 | Style guide section 10: "Native size, shapes and fade rules: no source found" | PARTLY FILLED | Fade and size behaviours are now in section 1 (campfire fade last 60 ticks; explode/ash size ramp). Native pixel size is still open. |
| 15 | Agents draft sprites with code on a true grid; image models only for small drafts | CONFIRMED | Matches the "AI slop" risk, and particle sprites are so small that a code-drawn 16x16 is easy to hand-check. Add the scriptable checks of section 6. |
| 16 | Lead premise: "avoid AI slop, vanilla-quality" | CONFIRMED but different cause | The visible slop on particles is more likely wrong behaviour (too many, too bright, wrong scale, uniform timing) than sprite pixels. Vanilla's feel comes from the motion code: randomised size (`rand*rand*6+1`), lifetime tail (`16/(rand*0.8+0.2)`), tiny gravity, alpha fade only at the end. Put the motion numbers in the spec, not only the sprite. Inference, MEDIUM. |

### Disagreements with the project (evidence-backed)
1. "Campfire-smoke style, played by age" is internally inconsistent (row 2).
2. Plan lacks per-effect numbers (counts, lifetimes, sizes, gravity); this is the main gap, bigger than any sprite rule (rows 8, 9, 16).
3. No rule ties Nublar effects to the vanilla Particles setting (row 7).
4. D340's "paler than the ground" runs opposite to vanilla block dust (darker, 0.6). Confirm by in-game look, not by argument (row 1).

## Overall gaps (for the report writer)
- Mod comparisons (Create, Alex's Caves, Mowzie's, Ars Nouveau, Farmer's Delight, Visuality, Particular, Effective, Particle Rain, Wakes) and their praise/complaints: no retrieved evidence.
- Outside-game sources: Riot guide PDF not read; no RealTimeVFX or GDC VFX talk content retrieved; Terraria, Hytale, Vintage Story, Dead Cells VFX: none.
- Java particle texture sizes: no public source.
- `sendParticles` behaviour, 26.2 `ParticleLimit` type details, Fabric "Porting to 26.2" notes: not read.
- Display entities, core shaders and particle commands as VFX techniques: not researched.
