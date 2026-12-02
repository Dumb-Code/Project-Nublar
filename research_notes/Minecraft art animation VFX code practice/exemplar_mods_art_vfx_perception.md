# Exemplar mods: art, animation and VFX practice, and how players judge them

Pass date: 2026-12-01. Fills gaps in pixel_art_textures.md, bedrock_models_marketplace.md, animation_clips.md, vfx_particles.md, ai_art_pipeline.md.
Method notes: GitHub trees and sources were read from shallow clones in the session scratchpad; PNG sizes were read from file headers; geo and animation numbers were computed with small scripts over the public .geo.json and .animation.json files (no art copied, no jars touched). Reddit blocks direct fetches (old.reddit.com, .json: blocked), so Reddit text comes from the PullPush public archive (api.pullpush.io); scores are as of its scrape, and its search was rate-limited (HTTP 429) late in the pass. Licences are recorded as facts only.

Confidence key: HIGH = measured from public files by me, same result across several files. MEDIUM = measured on few files, or one clear primary source. LOW = one person's opinion or a search snippet. UNVERIFIED = could not fetch.

---

## 1. VFX in open-source mods: sprite size, frames, render type, lifetime, counts, colour, config

### Takeaway
Across Alex's Caves, Alex's Mobs, Farmer's Delight, Create, Ars Nouveau, Visuality, Wakes, Particular, Effective and Subtle Effects, small particles are 8x8 or 16x16 sprites, usually with 4 to 12 frames chosen by age, drawn translucent, with lifetimes of 10 to 40 ticks (steam and ambient effects 60 to 130). None of the repos I read checks the vanilla Particles setting itself: they call level.addParticle and let vanilla filter. Big effects (trails, rings, clouds, lightning) are custom-rendered, not sprite particles.

### Cited Findings
Sprite sizes (measured from PNG headers; HIGH for the counts shown)
- Alex's Caves, 137 particle PNGs: 89 are 16x16, 30 are 8x8, 6 are 6 px or smaller, 1 is 32, 2 are 64, 6 are 128, 4 are 512. The 128 to 512 files are trails, rainbow, splash, mushroom cloud (custom renderers). Default branch `main`; GitHub metadata lists no licence. [file list](https://github.com/AlexModGuy/AlexsCaves/tree/main/src/main/resources/assets/alexscaves/textures/particle) (read 2026-12-01)
- Alex's Mobs, 39 particle PNGs, sampled 11: 8x8 (fungus_bubble, note, shocked, smelly, sunbird feather, teeth glint, platypus sense), 16x16 (dna, invert_dig, worm_portal), 256x256 (skulk_boom, custom). Branch `1.20`. [file list](https://github.com/AlexModGuy/AlexsMobs/tree/1.20/src/main/resources/assets/alexsmobs/textures/particle) (2026-12-01)
- Farmer's Delight: steam is 12 frames of 16x16; sparkle is 4 frames of 8x8; star is one 8x8. [repo](https://github.com/vectorwing/FarmersDelight) (checked out 2026-12-01; local clone dated 2026-08-29)
- Create: 100 particle PNGs, 84 are 16x16 and 16 are 32x32; sets are soul_base 8 frames, soul_sprite start 17 / anim 16 / end 20, steam_jet 23, wifi 16. [repo](https://github.com/Creators-of-Create/Create) (2026-11-17 commit). Licence file present (not read).
- Visuality: 46 PNGs: 25 are 8x8, 16 are 16x16, 4 are 12x12. Sets: soul 11 frames, sparkle 6, water_circle 5, slime blobs 4 per size. MIT. [repo](https://github.com/PinkGoosik/visuality) (branch 26.3)
- Wakes: splash_cloud sprites are 16x64 strips (4 frames of 16x16) with `animation.frametime: 3` in the .png.mcmeta. GPL-3.0. [repo](https://github.com/Goby56/wakes)
- Particular (LGPL-3.0): 173 particle PNGs, 55 are 7x7, 18 are 16x16, 6 are 9x9. Effective (All Rights Reserved): 67 PNGs, 48 are 16x16, 8 are 8x8, 3 are 12x12, plus 80x80 and 16x256 strips. Subtle Effects (All Rights Reserved): 204 PNGs, 36 are 8x8, 22 are 9x9, 12 are 16x16, 9 are 5x5. [Particular](https://github.com/Chailotl/particular), [Effective](https://github.com/Ladysnake/Effective), [SubtleEffects](https://github.com/MincraftEinstein/SubtleEffects) (all sampled first 80 files, 2026-12-01)
- Ars Nouveau: 22 PNGs: 12 are 32x32 (glow/mote/sparkle), 4 are 36x6 (line projectile strips), 4 are 9x9, 2 are 16x16. [repo](https://github.com/baileyholl/Ars-Nouveau). MEDIUM (sample is small, spells are a different genre).
- Pattern across repos: 8x8 and 16x16 cover about 85 to 90 percent of sprites; 5x5 to 9x9 is normal for sparks and bubbles. This is smaller than the project's D340 "16 x 16" rule for small effects, but equal for smoke-type effects (FD steam, Create steam jet are 16x16 with 12 and 23 frames).

Frame count and selection (HIGH for Alex's Caves, MEDIUM for the others)
- Alex's Caves has 68 client particle classes. Frame choice: `setSpriteFromAge` in 23, `pickSprite` (random frame) in 15, `sprites.get(...)` computed by age in 9, one-off logic elsewhere. Example: AcidBubbleParticle shows frame 0 until 7 ticks before death, then plays 8 pop frames and freezes movement. [AcidBubbleParticle.java](https://github.com/AlexModGuy/AlexsCaves/blob/main/src/main/java/com/github/alexmodguy/alexscaves/client/particle/AcidBubbleParticle.java)
- Alex's Mobs (19 classes): `setSpriteFromAge` in 6, `pickSprite` in 8.
- Farmer's Delight SteamParticle: `pickSprite` (random of 12 frames), not by age; fade is by alpha, not frames. [SteamParticle.java](https://github.com/vectorwing/FarmersDelight/blob/main/src/main/java/vectorwing/farmersdelight/client/particle/SteamParticle.java)
- Visuality: slime and feather use `sprites.get(random)` / first frame; no per-age animation on most. Wakes uses an mcmeta animation (frametime 3).

Render type and light (HIGH)
- Alex's Caves renderTypes across 68 classes: PARTICLE_SHEET_TRANSLUCENT 26, CUSTOM 13, PARTICLE_SHEET_OPAQUE 8, PARTICLE_SHEET_LIT 8, NO_RENDER 1. `getLightColor` overridden in 34 of 68 (returns 240 = full bright) for glowing effects. Alex's Mobs: translucent 7, opaque 6, custom 3; light override in 7 of 19. Farmer's Delight steam: translucent. Visuality: Layer.TRANSLUCENT (26.x `SingleQuadParticle` API).
- So opaque or lit is the exception, used for solid debris and glowing magic; smoke and bubble-like effects are translucent.

Lifetime, size, friction, gravity (HIGH as ranges)
- Alex's Caves `lifetime =`: 10 + rand(10 to 20) is the most common form (Happiness, Tephra, Acid drop), 20 to 30 for flame variants, 50 to 100 for sugar flakes, 100 to 140 and 300 for ambient or lingering ones. Quad size 0.1 to 0.6 random (Happiness 0.3 + rand 0.3; Tephra 1.0 + rand 0.5, small variant 0.5 + rand 0.25). Friction 0.96 most common (17 uses), 0.99 (5), 0.95, 0.8. Gravity 0 or 0.0 in 23 classes, 0.1 and 1.0 for falling things. Tephra fades alpha over the second half of life. [TephraParticle.java](https://github.com/AlexModGuy/AlexsCaves/blob/main/src/main/java/com/github/alexmodguy/alexscaves/client/particle/TephraParticle.java), [HappinessParticle.java](https://github.com/AlexModGuy/AlexsCaves/blob/main/src/main/java/com/github/alexmodguy/alexscaves/client/particle/HappinessParticle.java)
- Alex's Mobs lifetimes: 10 + rand(15), 15 + rand(15), 20 + rand(20) (three uses each); quad sizes 0.1 to 0.35; friction 0.96 or 0.7; gravity 0, 0.5, -0.1.
- Farmer's Delight steam: lifetime 80 + rand(50), scale x2, gravity 3e-6 (near zero), tiny random drift each tick, alpha starts 0.6 and fades 0.02 per tick over the last 60 ticks.
- Visuality slime: lifetime 10 + rand(7), alpha 0.8 then linear fade from half-life, gravity 1.0, sits still on ground. Feather: lifetime about 20 to 60, rising then fading.

Colour handling
- Colour is per-effect, not one grey for everything. Visuality's slime and Ars Nouveau's glow/sparkle particles are tinted by setColor on a neutral sprite (Visuality slime colour is a config value, Ars uses `ParticleColor`/gradients). Alex's Caves uses setColor/rCol in 26 of 68 classes (mostly tint on shared sprites), and coloured art for fixed effects (candy, acid, tephra). Farmer's Delight is coloured sprites with alpha only. [VisualityConfig.java](https://github.com/PinkGoosik/visuality/blob/26.3/src/main/java/visuality/config/VisualityConfig.java), [ParticleGlow.java](https://github.com/baileyholl/Ars-Nouveau/blob/main/src/main/java/com/hollingsworth/arsnouveau/client/particle/ParticleGlow.java) MEDIUM.

Count per event (MEDIUM; read from entity code)
- Alex's Mobs: Fart/smelly cloud 10 + rand(6) particles once; Enderiophage rocket burst rand(15)+30 DNA particles plus rand(15)+15 end rods; egg break 8 item particles; Guster 4 per tick; Gust 1 per tick. Alex's Caves Vallumraptor chew item particles: 8 per eat event. Typical creature event is 1 to 10 particles, bursts reach 30 to 45 only on boss-like or projectile events. [EntityFart.java](https://github.com/AlexModGuy/AlexsMobs/blob/1.20/src/main/java/com/github/alexthe666/alexsmobs/entity/EntityFart.java), [VallumraptorEntity.java](https://github.com/AlexModGuy/AlexsCaves/blob/main/src/main/java/com/github/alexmodguy/alexscaves/server/entity/living/VallumraptorEntity.java)
- Reuse of vanilla types: Alex's Caves 49 of 134 `addParticle(` calls use vanilla ParticleTypes / item / block particle options; Alex's Mobs 61 of 97. Creature "events" (eating, damage, splash, smoke) mostly use vanilla ITEM, BLOCK, SPLASH, SMOKE, END_ROD; custom particles are kept for signature effects. [grep of both repos](https://github.com/AlexModGuy/AlexsMobs/tree/1.20/src/main/java/com/github/alexthe666/alexsmobs/entity), 2026-12-01.

Config and the vanilla Particles setting
- Vanilla 26.2 `ClientLevel.doAddParticle`: particles farther than 32 blocks (1024 squared) are skipped; ParticleStatus MINIMAL drops all (unless alwaysShow, which keeps 1 in 10); DECREASED drops about 1 in 3. This applies to every `level.addParticle` call. Read from decompiled 26.2 via the minecraft-modding tool, 2026-12-01. HIGH.
- I found no ParticleStatus check in Alex's Caves, Alex's Mobs, Create, Farmer's Delight, Particular, Effective, Subtle Effects or Mowzie's public repo: they rely on this vanilla filter. Visuality checks MINIMAL only in its custom rain-circle tick, which bypasses addParticle. Particle Rain hooks ClientLevel / weather renderer and maps to MINIMAL. [CirclesOnWaterEvent.java](https://github.com/PinkGoosik/visuality/blob/26.3/src/main/java/visuality/event/CirclesOnWaterEvent.java), [ClientLevelMixin.java](https://github.com/PigCart/particle-rain/blob/main/src/main/java/pigcart/particlerain/mixin/render/ClientLevelMixin.java) MEDIUM.
- Toggles: Visuality has a boolean per effect (slime, charge, sparkle, soul, hit particles, shiny armour, shiny blocks), water-circle density 10 and radius 16. Create has one float, `fanParticleDensity` default 0.5, range 0 to 1. Alex's Caves and Mobs expose no particle config in the files I grepped. [Create CClient.java](https://github.com/Creators-of-Create/Create/blob/main/src/main/java/com/simibubi/create/infrastructure/config/CClient.java)
- Player-side particle controls are popular: Particle Core (spawn chance per particle type) 19.5M Modrinth downloads, Particle Culling 608k, PartiCull 37k, versus Particular 14.9M, Subtle Effects 13.4M, Visuality 31.6M, Alex's Mobs 15.9M. [Modrinth API](https://api.modrinth.com/v2/project/particle-core) (2026-12-01). Downloads can include dependencies, so MEDIUM-LOW as proof of demand.

Shared patterns (observed in at least 4 repos)
1. 8x8 or 16x16 sprites; frames 4 to 12 for animated ones; one frame for dots.
2. Frames picked by age for one-shot effects (pops, flames, dust); random pick for loops (steam, slime).
3. TRANSLUCENT layer; full-bright (240) only for glow effects.
4. Short lives (10 to 40 ticks), quad size 0.1 to 0.6, friction about 0.96, gravity near 0 for floaty things, alpha fade in the last half.
5. Spawned via level.addParticle so vanilla distance and Particles-setting filters apply; counts 1 to 10 per event.
6. Vanilla particle types reused for common beats (eat, hurt, splash, smoke).

### Inferences
- For an agent making a small Nublar effect, "16x16, 4 to 12 frames, translucent, 10 to 40 tick life, fade in the second half, spawn through level.addParticle, under 10 per event" matches the exemplar mods and passes the vanilla Particles setting for free. HIGH-MEDIUM.
- The guide's "no source for native size" gap can be closed with measured values: small effects 8x8 or 16x16 (see above). These are mod measurements, not vanilla; still unmeasured for vanilla.
- A tinted grey sprite is common only where colour varies at runtime (Ars, Visuality slime); fixed-colour effects are painted in colour. The guide should not force grey masks for every particle.
- Custom-rendered effects (trails, rings, lightning) are where files reach 128 to 512 px; they are not sprite particles and they would not be "vanilla style".

### Gaps
- Mowzie's Mobs public repo has no textures (assets are .bbmodel files only), so no particle sprite sizes. Its code uses custom AdvancedParticle components (ParticleComponent, ribbon, ring) - not sampled for numbers.
- Subtle Effects, Effective and Particular spawn counts and per-effect lifetimes were not read effect by effect, only sprite sizes and the lack of a ParticleStatus check.
- No vanilla particle sprites were measured here.

---

## 2. Animation in creature mods: clip counts, lengths, loops, keyframe density, easing, procedural vs keyed

### Takeaway
Dinosaur-class creatures in Fossils & Archeology Revival have about 20 clips each: walk 2 to 3 s, run 1 to 1.5 s, idle, sit and sleep 12 s loops with only 25 to 50 keys, and one-shot call, drink, eat and attack clips of 1 to 3 s. Unusual Prehistory and Naturalist are leaner (8 and 7 clips per file). Interpolation is almost always the default linear or catmullrom; named easings appear only in Mowzie's and Fossils & Archeology files. Idle, sit and sleep are sparse and long, locomotion is dense and short.

### Cited Findings
Measured over public .animation.json files (my scripts, 2026-12-01). Keys are counted rotation/position/scale keyframes per clip. HIGH for the file counts; MEDIUM for medians (key counting depends on the file's format).
- Fossils & Archeology Revival (131 animation files, 1443 clips, branch `1.18.2-architectury`, last commit 2026-06-12): median 11 clips per creature; clip length median 2.67 s, p10 1 s, p90 12 s; loop true 946, none 470, hold_on_last_frame 27. Easing: 1398 explicit "linear", 84 easeInOutSine, 37 easeInOutQuad, a handful of easeIn/Out. [repo](https://github.com/TeamFossilsArcheology/FossilsArcheologyRevival). Licence: NOASSERTION in GitHub metadata.
- Tyrannosaurus (FAR): 21 clips: walk 3 s (21 bones, 183 keys), run 1.5 s (182 keys), idle 12 s (52 keys), sit_1/sit_2 12 s (28 keys), sleep_1/sleep_2 12 s (31 keys), call 3 s (138 keys), drink 3 s (174), eat 3 s (155), attack_normal_1/2 1.5 s (22 keys each, only 4 bones), attack_heavy and attack_log 2.5 s (110 to 120), emote_1/2 3 s, speak 2 s, swim 6 s (24 keys), jump/fall 4 s (18 keys), knockout 4 s. Triceratops: 18 clips, walk 2 s (166 keys), run 1 s (186), ram 1 s (194), idle 12 s (30 keys). [tyrannosaurus.animation.json](https://github.com/TeamFossilsArcheology/FossilsArcheologyRevival/blob/1.18.2-architectury/common/src/main/resources/assets/fossil/animations/tyrannosaurus.animation.json). HIGH for these files.
- FAR also stores a separate stride table: `animations/data/triceratops.json` gives `blocks_per_second` 0.4 for walk and 1.2 for run (tyrannosaurus has its own file). So walk speed is tied to the clip by data, not by eye. [data file](https://github.com/TeamFossilsArcheology/FossilsArcheologyRevival/blob/1.18.2-architectury/common/src/main/resources/assets/fossil/animations/data/triceratops.json) MEDIUM.
- Unusual Prehistory (Peeko32213, branch `main-final`, last commit 2026-03-22; 52 files, 422 clips): median 8 clips per file; length median 2 s, p10 0.5 s, p90 8 s; median 10 bones and 26 keys per clip; loop true 242, none 140, hold_on_last_frame 40; lerp catmullrom on 7384 keys (about 35 percent), no named easings except 7 linear. Velociraptor has 21 clips (walk 1 s with 108 keys, run 0.5 s with 108 keys, idle 8 s with 25 keys, preen 4 s, sit_start/sit_end 1 s hold, kick 2 s with 234 keys, blend clips for lookout/scratch/poke 0.5 to 3 s). Majungasaurus has 8 clips and is very sparse: walk 1 s with 7 bones and 17 keys, run 1 s with 19 keys, bite 0.25 s with 13 keys. [repo](https://github.com/Peeko32213/Unusual-Prehistory) NOASSERTION licence. HIGH.
- Naturalist (Starfish Studios, branch main, last commit 2026-04-28, 39 files, 247 clips): median 7 clips per creature, length median 1 s (p10 0.5, p90 2 s), 199 of 247 clips loop; almost no easing keys (24780 default, 22 catmullrom). Bear walk is 1 s with 12 bones and 476 keys (baked, about every tick), run 0.67 s with 409 keys, idle has 9 keys; lion walk 1 s 171 keys, idle 2 s 3 keys. Custom licence text in repo. [repo](https://github.com/Starfish-Studios/Naturalist-Archive). HIGH.
- Mowzie's Mobs public repo (BobMowzie/MowziesMobs-Public, All Rights Reserved per License.txt): umvuthana .bbmodel has 29 clips, 56 cubes, 64x64 texture; sunbird 8 clips; umvuthi 14; sculptor 24 clips. Clip length median 1.64 s across 217 clips; idle clips are 8 s with 66 to 76 keys on 32 to 43 bones; walk is 8 s "walk_aggressive" (65 keys) or length-0 static poses ("walk_neutral", "walk_switch", "run_switch" have length 0 and 1 to 22 keys). In the .bbmodel files interpolation is linear (6,760 of 6,764 keys) with 4 catmullrom; the exported biloko.animation.json uses catmullrom on 1,761 keys; the 15 exported json files together use named easings heavily (easeInOutQuad 10,035 keys, easeOutQuad 2,546, easeInQuad 2,286, easeInOutSine 2,184). Biloko json: 39 clips. [assets](https://github.com/BobMowzie/MowziesMobs-Public/tree/main/assets). HIGH for counts; the interpretation of length-0 clips as code-blended is MEDIUM.
- Procedural code: Mowzie's mod references `limbSwing` in 33 Java files and has 30 model classes, including `MowzieEntityModel`; Mowzie's length-0 "walk_neutral" and "walk_switch" clips are poses that code blends or switches, which suggests walk phase is code-driven in part. MEDIUM. [model dir](https://github.com/BobMowzie/MowziesMobs-Public/tree/main/src/main/java/com/bobmowzie/mowziesmobs/client/model/entity)
- Alex's Mobs and Alex's Caves ship no .animation.json files in their repos (checked with the tree listing 2026-12-01), so their clip structure cannot be measured this way; their models use Citadel animation code. Unusual Prehistory velociraptor has dedicated "_blend" clips for head and arm actions meant to layer on locomotion.

Model size and texture resolution (HIGH; from .geo.json)
- Fossils & Archeology Revival (66 entity geos): cubes median 24.5, p25 17, p75 31, min 8, max 87 (stegosaurus). Texture width: 128 in 34 models, 64 in 10, 256 in 7, odd sizes (243, 192, 204, 154, 149, 135, 115 ...) in others. Tyrannosaurus: 22 cubes, 128x64; triceratops 29 cubes, 97x64; velociraptor 34 cubes, 128x64; spinosaurus 36 cubes, 149x95; brachiosaurus 26 cubes, 128x128. Example PNG tyrannosaurus_male is 128x64. [geo dir](https://github.com/TeamFossilsArcheology/FossilsArcheologyRevival/tree/1.18.2-architectury/common/src/main/resources/assets/fossil/geo/entity)
- Unusual Prehistory (43 geos): cubes median 19, p25 12, p75 26, min 2, max 62 (majungasaurus); texture width 128 in 13, 64 in 11, 256 in 11, 512 in 3, 32 in 4. Brachiosaurus is 22 cubes on a 512x512 texture; kentrosaurus 39 cubes on 256x256; velociraptor 26 cubes on 128x128; austroraptor 30 cubes on 128x128. [geo dir](https://github.com/Peeko32213/Unusual-Prehistory/tree/main-final/src/main/resources/assets/unusualprehistory/geo)
- Naturalist (38 geos): large animals are small cube counts on modest sheets: elephant 22 cubes on 256x256, bear 21 on 128x128, giraffe 19 on 128x128, rhino 13 on 128x128, lion 20 on 128x128, hippo 20 on 128x128.
- Mowzie's: sunbird 77 cubes on 256x256, umvuthi 109 cubes on 256x128, sculptor 106 cubes on 128x64 (boss-class), umvuthana 56 cubes on 64x64.
- Note: the geo files' texture size is the sheet, not a statement of "texel density per cube"; I did not compute pixels-per-unit.

### Inferences
- A dinosaur with 20 to 35 cubes and a 128x64 or 128x128 sheet sits in the middle of the praised and the common dinosaur mods; 80+ cubes (FAR stegosaurus 87, UP majungasaurus 62) are rare outliers. The project's own models can use that range as a "not over-built" yardstick. MEDIUM.
- Per-creature clip set to copy for a large theropod: idle (long, 8 to 12 s, sparse), walk (2 to 3 s), run (1 to 1.5 s), sit/sleep (12 s sparse), eat/drink/call (3 s), attack (1 to 2.5 s), plus swim, jump/fall. About 15 to 21 clips. MEDIUM.
- Idle, sit and sleep are sparse in every mod (about 10 to 50 keys over 8 to 12 s). Locomotion clips are dense (100 to 480 keys). An agent making idle clips should not add dense keys; an agent making locomotion should expect hundreds of keys, mostly baked.
- Easing: the top-quality mods mostly use plain linear/catmullrom; named easings are used by Mowzie's (a boss-fight mod) and FAR's emotes, not for locomotion. So "easing everywhere" is not an observed convention. MEDIUM.
- Code-driven pieces (head look-at, tail sway, walk phase blending) are typical; clips supply pose targets. This matches the project's existing approach in the earlier notes.

### Gaps
- No animator write-ups, devlogs or Discord guides from Alex's Mobs/Caves, Mowzie's, Naturalist, Unusual Prehistory, or FAR animators were found. Ice and Fire and Prehistoric Nature use older formats (Citadel .tbl / Tabula) and were not measured.
- Keyframe counts on FAR clips with `bones median 0` in my script suggest some clips use a different channel format; per-clip medians for FAR are not reliable, only file counts, clip lengths and the Tyrannosaurus/Triceratops read-outs.
- No Bedrock Marketplace creature pack with public docs was found for clip statistics.

---

## 3. Blockbench community animation teaching

### Takeaway
I found no authoritative, concrete rule list for Minecraft creature animation in Blockbench beyond the official Minecraft Style Guide wiki page (already in the project guide as source BB). The retrievable troubleshooting threads are about setup mistakes, not craft.

### Cited Findings
- Blockbench wiki "Minecraft Style Guide" has the model and texture common-mistake list (stairs for slants, mixels, banding, pillow shading, pancake shading, noisy brush textures, inconsistent dithering, jaggies, tiling artifacts) and rules for element count and rotation; it has no animation advice. [blockbench.net](https://www.blockbench.net/wiki/guides/minecraft-style-guide/) (fetched 2026-12-01). HIGH. Already cited as BB in the project guide.
- Search results for Blockbench walk-cycle teaching returned MCreator forum posts about setup faults: walk loop not enabled while idle loops; model not facing north so the walk goes wrong in game; vanilla animation override needs the exact vanilla animation name; walk needs movement AI to trigger. [MCreator wiki](https://mcreator.net/wiki/entity-model-animations) and forum threads (search 2026-12-01). LOW (forum help threads, outcomes not confirmed).
- The Blockbench wiki animation guide URLs I tried (guides/animation, guides/animating) returned 404.

### Inferences
- Common failure modes to check by script, because they are the faults real users report: loop flag set wrong per clip, model facing direction, clip name mismatch, and no movement trigger. These are checks, not style rules.

### Gaps
- Official Blockbench YouTube tutorials and well-known Marketplace animators' rule lists: not fetched (video, no transcripts in this pass).
- No Discord-derived guides retrieved.

---

## 4. Datapack, display-entity and core-shader communities (Animated Java conventions)

### Takeaway
Not answered. The Animated Java documentation could not be fetched, and no quality-convention document for display-entity or core-shader VFX was found.

### Cited Findings
- Animated Java is a Blockbench plugin for Java mapmakers and datapack developers; it animates vanilla models with Item and Block Display entities and provides a Function API to summon and control them. [GitHub](https://github.com/Animated-Java/animated-java) (search result, 2026-12-01). LOW (search summary, I did not read the docs).
- Custom Entity API documents a death animation that must be named exactly `death`; MCAnim is a datapack library that supports display-entity interpolation only. [Modrinth: custom-entity-api](https://modrinth.com/mod/custom-entity-api), [MCAnim](https://modrinth.com/datapack/mcanim). LOW.

### Inferences
- None that I can support. Nublar is a Java mod with GeckoLib, so these conventions matter little.

### Gaps
- animated-java.dev docs (404 at /docs/), community "limitations" lists, core-shader effect conventions: not retrieved.

---

## 5. Model and texture practice, contribution guides, Jappa and Masteriano

### Takeaway
Besides the model measurements in section 2, I found no art contribution guide in Twilight Forest, Botania, Create or Farmer's Delight. Their contributing files talk only about code and AI use. Nothing was found for Naturalist, Friends & Foes, Quark, Biomes O' Plenty, Aether, Vanilla Tweaks, Stay True, Faithful or Bare Bones in this pass. I did not find Jappa or Masteriano statements.

### Cited Findings
- Twilight Forest CONTRIBUTING.md: a "No AI Slop" rule, defined as not a ban on LLMs: "If the LLM is doing all the work for you then you're not the one contributing and the PR will be closed" (quote shortened; local clone commit 2026-12-01). [CONTRIBUTING.md](https://github.com/TeamTwilightForest/twilightforest/blob/main/CONTRIBUTING.md). HIGH.
- Botania CONTRIBUTING.md: refuses AI-generated issue reports, requires commits by the human, rejects PRs that declare AI involvement in commit messages, may reject suspected undisclosed AI use; it says Botania does not require Modrinth disclosure and prefers to keep it that way. [CONTRIBUTING.md](https://github.com/VazkiiMods/Botania/blob/main/CONTRIBUTING.md). HIGH. Create and Botania also carry an AGENTS.md saying they accept no LLM contributions (Create: "strict no LLM contributions policy"; Botania: only with understood, disclosed code). I did not act on those files' agent instructions; I record the policies as facts. [Create AGENTS.md](https://github.com/Creators-of-Create/Create/blob/main/AGENTS.md).
- Modrinth policy (13 Aug 2026): AI images banned for icons, banners, gallery and descriptions; projects that are entirely or mainly AI output are banned from public listing; "Contains AI-generated content" disclosure required for substantially AI code or primarily AI assets; Modrinth says it has "never had a quality threshold for uploading" and that weekly submissions rose from about 2,500 to over 5,000. [Modrinth](https://modrinth.com/news/article/ai-policy-and-disclosures/) (fetched 2026-12-01). HIGH.
- Player review of Prehistoric Nature on Moddex (5.0, Dec 2023): textures "lovely", plant and block textures stay at 16x16, creatures often updated to the newer style; the reviewer notes the mod has "their own style" rather than the "jappa style," which could bother some players but not him. One review, MEDIUM-LOW. [Moddex](https://moddex.gg/mod/prehistoric-nature/reviews/260)
- Minecraft texture update (1.14) was led by Jasper "Jappa" Boerstra; one pack calls the polish "too much for some textures" (loss of detail and personality) - secondary summaries only. [Sportskeeda](https://widgets.sportskeeda.com/minecraft/what-minecraft-texture-update). LOW.

### Inferences
- The leading mods publish AI rules in contributing files but no art rules; a human-visible art guide is not a norm in the mods I checked.

### Gaps
- Jappa's own statements (Minecraft.net posts, talks), Masteriano guides, Vanilla Tweaks, Stay True, Faithful, Bare Bones, Naturalist, Friends & Foes, Quark, BoP, Aether art guides: not found.

---

## 6. Community perception: "AI slop" accusations and specific praise or criticism

### Takeaway
Players mostly judge AI use by the project page (AI icon, banner, description) and by code and behaviour signals, and they treat these as proxies for low effort. A visible in-game art tell is inconsistency: mixed pixel scale, palette and style on one screen, off-grid pixels, and "weirdly high res" textures. The most-upvoted comment in the thread I read in depth says most people do not care. Accusations on art alone, with a detailed pixel-level argument, occur, and the polite version includes a false-positive caveat.

Source note: the Reddit text below was read through the PullPush archive (reddit.com permalinks given). Sample is small: 8 threads read in full and about 30 comments searched. LOW-MEDIUM for any count.

### Cited Findings
Threads and quotes (short, attributed)
- r/feedthebeast, "Use of AI on CurseForge and Modrinth" (2026-02-08, score 278, 102 comments): top comment u/Aurukel (251): "majority of people don't care" and "genAI thumbnails are pinnacle laziness"; u/scratchisthebest (89) reads AI pictures as an uninvolved author chasing CurseForge points, or as a threat actor mass-posting plausible projects (a "fracturiser 2" worry); u/Peoplant (48): "It just screams 'I vibe-coded this'"; u/SquidMilkVII (56) separates asking for help from "make me a mod". Several comments say they would rather see an in-game screenshot or a MS-Paint logo. [thread](https://reddit.com/r/feedthebeast/comments/1qznsle/use_of_ai_on_curseforge_and_modrinth/). MEDIUM.
- r/feedthebeast, "someone already made a Dappled Forest mod hours after the announcement" (2026-05-31): u/BattleGuy03 (342): "This is a completely AI-generated mod." u/IvyWonderer (240): "is nobody gonna mention the abhorrent textures? and the weirdly high res logs?" u/dragon-mom (121): "Vibe coded AI slop." u/villagerBrine and u/TheFiend100 (83 and 43) argue the biome is not hard and the request is common. [thread](https://reddit.com/r/feedthebeast/comments/1tsf4ap/someone_already_made_a_dappled_forest_mod_hours/). MEDIUM. Tell named: texture resolution that does not match vanilla.
- r/feedthebeast, "Restaurant Manager Mod Update" (2026-07-31): u/Adam1a1 (31) accuses the GUI: "The pixel placement and shapes make no sense. The texture artifacts ... Multiple styles are present and usage of each is inconsistent even in its own individual image." u/ladynemuri (23) lists: lanterns differ between menus, palettes and saturation differ per menu, "weird artifacting on everything", different pixel scaling on corners and frames, "weird mixels", the font "off by several pixels" from the Minecraft font, a mistyped title ("Henu Manager"). The author's post said the GUIs were remade "by hand (no AI this time)". Both commenters add that a beginner could make such mistakes. [thread](https://reddit.com/r/feedthebeast/comments/1vc3umf/restaurant_manager_mod_update/). MEDIUM. This is a false-positive risk case (author states hand-made); the result is unresolved.
- r/feedthebeast, "Minecraft drug mod release" (2026-05-22): u/GamesOfLifeMC (49): "The textures are all ai generated.. and the closed-source makes me believe it's vibecoded as well." u/GFYAD (22): the website is "very obviously made with AI". u/AndreDoruk (15) offers sprite contributions to replace the AI ones. [thread](https://reddit.com/r/feedthebeast/comments/1tkgpl2/minecraft_drug_mod_release/). MEDIUM.
- r/feedthebeast, "ModDex.gg now has global hiding for AI projects" (2026-06-24): ModDex defines its community-voted tag as "Projects known to be developed with the assistance of AI generation tools, especially image generation." u/LelouBil (32): "in the end it's not about whether it uses AI or not but whether it is low effort slop or not." u/SmileyBMM (18): "if the developer does not know how the code works, it's slop." u/BalefulOfMonkeys (13): tags are "a honeypot for honest crooks only". [thread](https://reddit.com/r/feedthebeast/comments/1uekjiy/its_time_to_do_something_about_the_ai_slop_on/). MEDIUM.
- r/feedthebeast, "no way we're getting AI generated mods now" (2025-09-15): u/SomeRandomTrSoldier (232): "Slop is result of low effort. If person actually uses AI as tool instead of being lazy then it can be very helpful". u/The_Scout1255 (487): AI mods will get better technically but "still for years be noticeably slop. IDK if slop is a solvable problem without a person in the loop somewhere." [thread](https://reddit.com/r/feedthebeast/comments/1nhrcx1/theres_no_way_were_getting_ai_generated_mods_now/). MEDIUM.
- r/feedthebeast, "AI generated modpack icons/descriptions" (2025-05-27, score 137): "When i see AI generated logo, i immediatly skip the modpack." [thread](https://reddit.com/r/feedthebeast/comments/1kwrpiq/ai_generated_modpack_iconsdescriptions/). LOW (title and opening post only).
- r/feedthebeast moderation fight (2026-08-13 and 2026-06-01, scores 890 and 584): the sub's AI rule was removed because it was "to hard to enforce"; users ask for Modrinth's disclosure policy; this is about governance, not art. [thread](https://reddit.com/r/feedthebeast/comments/1vnm0cv/could_we_also_implement_this_ai_policy_to_the_sub/). LOW for our question.
- Related incident: 2025-03-13 post says SWUTM was "terminated from Modrinth and Curseforge for filling the list with AI Generated slop" (1 point, opening post only, UNVERIFIED beyond the post). [post](https://reddit.com/r/feedthebeast/comments/1ja8uai/blocking_on_modrinthcurseforge/)
- Other communities, similar tells: a Vintage Story forum thread on AI-generated texture packs says ore and stone textures give them away (search summary; I did not open it). [thread](https://www.vintagestory.at/forums/topic/16347-experience-with-using-ai-to-generate-texture-packs/?page=5). LOW.

Tally (my own count over the 8 threads and about 40 top-level comments read; direction only)
- AI-looking page art (icon, banner, thumbnail, description, website) is named as the tell in about 10 comments; code or behaviour signals (vibe-coded, closed source, runs badly, template code) in about 8; in-game texture or GUI tells in about 6 (high-res logs, inconsistent GUI style, off-grid pixels, mixels, wrong font, artifacts); "I do not care, only the effort matters" in 4 plus the top comment on the thread I read in depth. LOW.
- No real thread was found that names AI tells in mob models, mob animations or particles. The visible art accusations are about blocks, logs, GUIs and icons.

Specific praise or criticism of creature mods (small sample)
- r/feedthebeast 2024-09-24: "Mowzie's Mobs for some well animated mobs and bosses ... Alex's caves for cool mobs and biomes" (10 and 11 points). [thread](https://reddit.com/r/feedthebeast/comments/1fo49jz/any_good_mods_adds_hostile_mobs_like_ice_and_fire/). LOW (two comments).
- r/feedthebeast 2026-04-15: "Alex's Mobs, Naturalist, Luminous, Primal ... have very high quality models and interactions with the player" (16 points). [thread](https://reddit.com/r/feedthebeast/comments/1smj7yu/will_they_ever_make_mo_creatures_for_1211/). LOW.
- r/feedthebeast 2025-10-01 (3 points): Alex's Mobs "poorly coded and have bad performance"; "just the way stuff is implemented is so jank and out of sync with vanilla". One person, LOW. [comment](https://reddit.com/r/feedthebeast/comments/1nuuezm/remove_the_god_damn_discord_messages_from_the_end/nh8ed0b/)
- r/feedthebeast 2025-05-30 (6 points): "Mowzie's is definitely more vanilla friendly" than Cataclysm. LOW. [comment](https://reddit.com/r/feedthebeast/comments/1kyo76j/apotheosis_vs_l_enders_cataclysm_vs_mowzies_mobs/mv0hbt0/)
- r/feedthebeast 2024-01-16: Ancient Golems "not the best animations but they're really cool". LOW.
- Search for "particle spam" returned no direct player complaint; it returned a family of particle-limiting mods (Particle Filter, No Particle, Particle Core, PartiCull, Particoid, Particle Crash Defender). [CurseForge: particle-filter](https://curseforge.com/minecraft/mc-mods/particle-filter). The existence of those mods is evidence of particle floods from machines and servers, not of complaints about creature mods. LOW.

### Inferences
- The lead's premise (avoid the "AI slop" label) is supported: the label is real and is applied fast by readers. But the evidence says the label is triggered by page-level signals and low-effort behaviour first (AI icons and descriptions, vibe-coded, closed source, buggy), and by art only when it is visibly inconsistent. A mod with human-made pages, source, good performance and consistent art is rarely labelled; the best-supported rule for an agent is "match one nearest vanilla reference per asset, keep one style per screen, keep one pixel scale, do not ship at a resolution that differs from the neighbouring vanilla art".
- Disagreement with the project guide: the guide treats grey masks, 16x16 and other rules as universal. The exemplar mods show 8x8 for many small particles and coloured sprites for fixed effects; the guide's "16 x 16" is right for smoke-type effects only.
- The false-accusation case (Restaurant Manager GUI) shows that players read inconsistency within one set of art as an AI tell, even when the author says it is hand-made. An agent set producing many assets should therefore pass a consistency check across the whole set (palette, outline weight, pixel scale, font), not only per asset.
- Disclosure: Modrinth requires disclosure for primarily AI-made assets, so any agent-made art beyond placeholders needs the "Contains AI-generated content" flag if the project publishes there; that is a policy fact, not a quality test.

### Gaps
- No real thread found where players accuse a creature mod, dinosaur mod or Marketplace add-on of AI models, AI animations or AI particles. Searched feedthebeast, ModdedMinecraft, Minecraft, MinecraftMod via PullPush; late queries hit rate limits.
- No CurseForge or Modrinth comment sections were fetched; no YouTube comments.
- "Particle spam", "janky animations" and "mixels" as player words: only "mixels" and "janky" (mob AI, not animation) appeared, once each, and both outside creature-mod threads. Thread 1hrohbt (2025-01-03) says of F&A on 1.18 "the models and animations look great but the AI looks pretty janky" (here "AI" means mob behaviour). [comment](https://reddit.com/r/feedthebeast/comments/1hrohbt/what_modern_versions_117_do_you_believe_will_be/m55a3qw/). LOW.
- I could not verify SWUTM or other named incidents beyond a post title.

---

## 7. Dinosaur and prehistoric mod reception

### Takeaway
Reception evidence is thin. Players discuss Fossils & Archeology and Prehistoric Nature mostly as lists and recommendations; the only specific art remark is that Prehistoric Nature keeps "their own style" rather than the Jappa style and was still rated 5.0 for aesthetics by one reviewer.

### Cited Findings
- Prehistoric Nature review (2023-12-24, 5.0 overall, Aesthetics 5.0): "lovely" textures; plant and block textures at 16x16; creatures updated to the newer style; "their own style" rather than "jappa style"; 25k+ models and heavy RAM use. [Moddex](https://moddex.gg/mod/prehistoric-nature/reviews/260). MEDIUM-LOW (one review).
- r/feedthebeast 2025-02-19 (1 point): "[Fossils and Archeology] is extremely overrated even with the new port update, personally I'd recommend prehistoric nature". [comment](https://reddit.com/r/feedthebeast/comments/i3lgco/animal_mods_for_1122/mdmkyfr/). LOW.
- r/feedthebeast 2025-01-03: F&A 1.18 port "models and animations look great but the AI looks pretty janky"; "a lot prefer prehistoric nature for 1.12 and the dawn era for 1.20". [comment](https://reddit.com/r/feedthebeast/comments/1hrohbt/what_modern_versions_117_do_you_believe_will_be/m55a3qw/). LOW.
- r/feedthebeast 2026-05-08: recommends "unusual prehistory 2 - has less add ons but seems more polished and updated" and F&A. [comment](https://reddit.com/r/feedthebeast/comments/1t76ubx/good_dinosaurprehistoric_mod_recommendations/okmtxi1/). LOW.
- r/ModdedMinecraft 2025-02-10: Prehistoric Nature "has the Paleozoic and the Mesozoic" but "doesnt have the cretaceous". LOW.
- Unusual Prehistory on Moddex: one rating of 3.0 out of 5, no text; Unusual Prehistory 2: one rating of 4.0, no text, credits artists and two animators, no AI tag visible. [UP](https://moddex.gg/mod/unusual-prehistory), [UP2](https://moddex.gg/mod/unusual-prehistory-2). LOW.
- Downloads (Modrinth API, 2026-12-01): Naturalist 11.9M, Alex's Mobs 15.9M, Alex's Caves 11.6M, Mowzie's Mobs 9.0M, Fossils & Archeology Revival 597k, Unusual Prehistory 421k. [API](https://api.modrinth.com/v2/project/naturalist). Modrinth numbers only; CurseForge not read. MEDIUM.
- JurassiCraft: listings say downloads vanished when it went private and fan successors exist; no player critique of its models or animations was found. LOW. [CurseForge blog](https://blog.curseforge.com/best-minecraft-dinosaur-mods/) (search result only).

### Inferences
- A dinosaur mod's art praise in the evidence centres on consistency and "own style that still reads as Minecraft"; animation and AI-behaviour criticism is about mob behaviour. There is no evidence of players demanding vanilla-exact style from dinosaur mods; Prehistoric Nature's different style did not stop a 5.0 aesthetics rating. LOW-MEDIUM.
- Exemplar dinosaur mods are not tiny: FAR uses 128 to 256 px sheets and 20 to 35 cubes per dinosaur; nothing in the evidence says players punish this.

### Gaps
- No JurassiCraft, Rebirth of the Night-style pack or Bedrock dinosaur add-on reception evidence was found. No CurseForge comments, YouTube, or Marketplace reviews fetched.

---

## What this means for an agent making art, clips or particles for Nublar (summary, evidence-linked)

1. Particles: sprites 8x8 for small sparks, 16x16 for smoke-like effects; 4 to 12 frames; frame by age for one-shots, random for loops; translucent; life 10 to 40 ticks; fade alpha in the second half; spawn with level.addParticle so vanilla Particles setting and 32-block culling apply; keep counts at 1 to 10 per event. (Sections 1.)
2. Reuse vanilla particle types for generic beats (item crumbs, smoke, splash) and keep custom ones for signature effects, as Alex's Mobs and Caves do. (Section 1.)
3. Clips: plan about 15 to 21 clips for a large dinosaur, walk 2 to 3 s and run 1 to 1.5 s as dense loops, idle/sit/sleep 8 to 12 s sparse, action clips 1 to 3 s; linear or catmullrom interpolation, named easings optional. (Section 2.)
4. Models: 20 to 35 cubes, 128x64 or 128x128 sheets, as FAR and Unusual Prehistory do; 80+ is an outlier. (Section 2.)
5. Perception: keep the consistency of a whole set (one palette, outline weight, pixel scale, font), never mix resolutions, and make page art and descriptions human-made, because those are the first tells players name. (Section 6.)
6. No evidence supports claiming that players notice or care about particle spawn counts, easing types or clip counts; they are craft conventions, not perception-tested rules. (Sections 1, 2, 6.)
