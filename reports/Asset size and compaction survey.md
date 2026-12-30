# Lossless repacking would cut Nublar's shipped assets from 13.0 to about 9 MiB, and half the dinosaur layer textures are exact upscales

Date: 2026-12-30. Status: research report for the project lead. It changes no code, asset or plan module. Nothing here was tested in game.

Measured on `m1/fossil-to-egg` at commit `eaa872c11` (2026-12-29). A first version of this report measured `integration/1.20.1`, which was a month old; every Nublar figure below replaces it.

The files that reach the jar are 13.0 MiB of compressed entries: 5.8 MiB of entity textures, 3.4 MiB of animation clips and 3.0 MiB of sounds. That is more than double the 5.5 MiB of 30 November. The build already leaves out the flat skins, the unused copies and the templates folder, and the layer bake is built, so those earlier recommendations are done. Three steps remain that change no visible pixel and no motion. Recompressing the PNG files takes them from 6.17 to 2.69 MiB. Minifying the clips and rounding their values to 2 decimals takes the clips from 3.36 to 2.50 MiB packed and from 35.2 to 19.3 MiB of text to parse. One repack tool run after the build does most of this in one step: 13.45 to 9.14 MiB. Also, 206 of the 417 distinct entity textures are exact 2x or 4x upscales of a smaller image.

**Labels.** `[m]` means measured in this session on a copy of the branch's files. `[sub]` means measured by a research subagent on downloaded jars and not repeated. `[doc]` means read from a tool's or a mod's source, build file or documentation. `[inf]` means inference or an estimate.

**Units.** MiB of deflate-compressed entries unless a line says otherwise. No jar was built: the shipped set is the Fabric and common resource folders with the jar excludes of `build-logic/src/main/groovy/multiloader-loader.gradle` applied. Code is not counted.

## 1. What ships today

| Part | Files | Packed | Uncompressed |
|---|---|---|---|
| Entity textures | 445 | 5.76 | 7.97 |
| Animation clips | 12 files, 315 clips | 3.36 | 35.23 |
| Sounds | 112 | 3.02 | 3.11 |
| Other textures (block, item, GUI, particle) | 621 | 0.41 | 0.48 |
| Models | 146 | 0.29 | 3.69 |
| Other | 207 | 0.17 | 0.87 |
| **Total** | 1,543 | **13.01** (13.45 as a zip file) | 51.35 |

All `[m]`.

- **Already excluded by the build:** 167 files, 6.09 MiB on disk. These are `templates/**`, the flat per-species skins, `dilophosaurus_frill_open.png`, `base_layer.png`, five female layers copied into the Gallimimus male folder, two old feeder textures, and the test files `[m]` `[doc]`.
- **Entity textures by species `[m]`:** Parasaurolophus 105 files and 1.46 MiB, Triceratops 87 and 1.33, Brachiosaurus 42 and 1.00, Gallimimus 38 and 0.54, Velociraptor 70 and 0.54, T. rex 22 and 0.38, Dilophosaurus 43 and 0.35, vehicle 38 and 0.15.
- **Sizes `[m]`:** 407 entity textures are 1024x1024, 37 are 512x512 and one is 64x16.
- **Duplicates `[m]`:** byte-identical entity textures still in the shipped set come to 0.12 MiB. The build excludes took the rest.
- **Sounds `[m]`:** 306 seconds in total, all mono, median 84 kbps. 55 files are 48 kHz, 45 are 44.1 kHz and 12 are 22.05 kHz. Entity sounds are 1.39 MiB, vehicle 1.11 and block 0.61.
- **Layer drawing `[doc]`:** the layers are composited into one baked skin per look (`client/renderer/bake/`). The game keeps 32 finished skins by default (`render.bake_cache_size`). The layer files are read as source images for the bake.

## 2. Techniques, ranked

| # | Technique | Saving | Affects | Cost or catch |
|---|---|---|---|---|
| 1 | Lossless PNG recompression (oxipng) | All PNGs 6.17 to 2.69 MiB | Jar | Build step only |
| 2 | Minify clips and round values to 2 decimals | Clips 3.36 to 2.50 MiB packed; text 35.2 to 19.3 MiB | Jar, text parsed at load | Rounding error at most 0.005 degrees or units `[inf]` |
| 3 | Store exact-upscaled layer textures at their real size | Entity textures 2.46 to 1.96 MiB after item 1; decoded pixels 1,665 to 902 MiB if every file is loaded | Jar, memory of the layer source images | The bake would need to accept mixed layer sizes |
| 4 | Lossless Vorbis header optimisation (OptiVorbis) | Sounds 3.02 to 2.81 MiB | Jar | File lengths can change slightly `[sub]` |
| 5 | Lower-bitrate sounds | Not re-measured on this branch | Jar | Lossy; encode from the masters |
| 6 | One repack tool after the build (MC-Repack) | Whole set 13.45 to 9.14 MiB; covers items 1 and 4 and plain minifying | Jar | Deletes `_`-prefixed JSON keys by default |

All savings `[m]`.

**Combined `[inf]`, a sum of separately measured parts:** items 1 to 4, with the other JSON minified, give about 7.9 MiB against 13.0 today.

### 1. PNG recompression

- oxipng level 4 with alpha optimisation and safe chunk stripping. Entity textures alone go from 5.76 to 2.46 MiB `[m]`.
- For every file the alpha channel and the visible pixels were compared and are identical. The colour stored under fully transparent pixels can change `[m]`.
- MC-Repack and Machete use oxipng. PackSquash uses oxipng and zopfli. Cobblemon runs PackSquash in its CI `[doc]`.

### 2. Clips

- Minifying alone: 3.36 to 3.04 MiB packed, 35.2 to 20.1 MiB of text. Rounding to 3 decimals adds almost nothing (3.00 MiB). Rounding to 2 decimals gives 2.50 MiB packed and 19.3 MiB of text `[m]`.
- The largest files as text: Brachiosaurus 7.69 MiB, T. rex 6.03, T. rex male 5.76, Parasaurolophus 4.37 `[m]`.
- Do both in the build, on the copy that goes into the jar. The repository files stay as Blockbench and the clip tests read them.
- The load-time gain was not measured.
- D336 (leave out keyed bones that never move) is in the plan. Whether these files already have it applied was not checked.

### 3. Upscaled layer textures

- Of 417 distinct entity textures, 199 are exact 2x or 4x upscales at 1024 (179 at 4x, 20 at 2x) and 7 are exact 2x upscales at 512. 211 use their full size `[m]`.
- The check is on visible pixels and is exact.
- The saving after item 1 is 0.5 MiB of jar. The larger effect is on the decoded layer images.
- The baker reports a `LAYER_SIZE` notice, which suggests layers of one skin must match in size `[inf]`; that code was not read. Mixed sizes would need the bake to scale small layers up.
- The saving differs by species: Parasaurolophus 1.46 to 0.31 MiB and Triceratops 1.33 to 0.26, but Brachiosaurus only 1.00 to 0.60 and Velociraptor 0.54 to 0.38 `[m]` (items 1 and 3 together).

### 4 and 5. Sounds

- MC-Repack's Vorbis step took the sounds from 3.02 to 2.81 MiB `[m]`.
- The median is 84 kbps. `docs/superpowers/specs/2026-11-04-sound-pipeline-design.md` sets about 64 kbps mono `[doc]`.
- On the 30 November files, re-encoding at libvorbis q0 saved 38 % `[sub]`. That was not repeated here, and re-encoding an encoded file loses quality twice.

### 6. MC-Repack

- [MC-Repack](https://github.com/szeweq/mc-repack) 0.27.1, default settings, on a zip of the shipped set: 13.45 to 9.14 MiB in 2 minutes `[m]`.
- By file type: PNG 6.17 to 2.72, JSON 3.82 to 3.29, OGG 3.02 to 2.81 `[m]`.
- It deleted JSON keys that start with `_`: the data files went from 119 such keys to 6 `[m]`. `remove_underscored` turns this off `[doc]`.
- It does not round clip values or resize textures.
- The Gradle wiring after the loader jar tasks is untested. [Machete](https://github.com/SilverAndro/Machete) is a Gradle plugin with a similar scope; it was read, not run, and its original repository is reported archived `[doc]`.

## 3. Other mods measured

| Mod (version, loader, Minecraft) | Jar | Textures | Sound | Models and clips | Code | Other | Creatures (approx.) |
|---|---|---|---|---|---|---|---|
| Cobblemon 1.8.4, Fabric, 1.21.1 | 133.5 | 7.9 | 39.7 | 6.5 | 43.6 (31.2 nested) | 35.8 | 905 implemented species |
| Jurassic Reborn 1.4.2, NeoForge, 1.21.1 | 164.3 | 75.6 | 47.6 | 27.2 | 3.2 | 10.7 | 132 model folders |
| Alex's Caves 2.0.2, Forge, 1.20.1 | 71.4 | 1.7 | 63.5 | in code | 3.2 | 3.0 | 43 spawn eggs |
| Jurassic Revived 1.1, NeoForge, 1.21.1 | 68.4 | 23.2 | 35.8 | about 1.9 | 2.0 | 5.5 | 184 spawn eggs |
| Mowzie's Mobs 1.8.2, NeoForge, 1.21.1 | 34.4 | 0.5 | 31.4 | 0.2 | 1.6 | 0.7 | 14 spawn eggs |
| Alex's Mobs 1.22.9, Forge, 1.20.1 | 25.1 | 1.3 | 18.6 | in code | 2.9 | 2.3 | 89 spawn eggs |
| Ice and Fire 2.1.13-beta-5, Forge, 1.20.1 | 20.8 | 8.4 | 4.5 | 3.9 (`.tbl`) | 2.0 | 2.0 | 29 spawn eggs |
| Fossils and Archeology 10.0.2, Fabric, 1.20.1 | 20.7 | 1.6 | 11.9 | 0.8 | 1.9 | 4.5 | 77 geo models |
| Unusual Prehistory 2 1.4.3, Forge, 1.20.1 | 19.3 | 2.1 | 13.8 | in code | 2.0 | 1.4 | 36 spawn eggs |
| Create 6.0.10, NeoForge, 1.21.1 | 18.2 | 2.6 | 0.9 | not applicable | 8.2 | 6.5 | not applicable |
| Naturalist 2.1.3, NeoForge, 1.21.1 | 16.3 | 1.3 | 11.1 | in code | 2.9 | 1.0 | 59 spawn eggs |
| Unusual Prehistory 2 beta4, NeoForge, 1.21.1 | 4.2 | 0.2 | 3.6 | in code | 0.2 | 0.2 | 3 spawn eggs |
| Farmer's Delight 1.3.4, NeoForge, 1.21.1 | 3.0 | 0.2 | 1.3 | not applicable | 0.6 | 0.9 | not applicable |

All values `[sub]`, in MiB. The jar column includes zip overhead. The split is by file path, so it is approximate.

- **Sound dominates** most of these jars. Alex's Caves is 89 % sound, with many 96 kHz files.
- **Cobblemon** minifies its entity model and animation JSON, and most of its PNGs are indexed. Species textures are mostly 64 to 256 px. Only 29 of 4,089 Pokémon textures are female variants.
- **Cobblemon's build** runs PackSquash 0.4.1 on assets and data, with OGG transcoding and two-pass Vorbis optimisation turned off `[doc]`.
- **MC-Repack on other jars `[sub]`:** Jurassic Revived 68.4 to 50.2 MiB, Ice and Fire 20.8 to 15.3, Naturalist 16.2 to 13.8, Mowzie's Mobs 34.4 to 32.9, Cobblemon 133.5 to 129.6. It made Cobblemon's nested jars larger, 31.2 to 35.9 MiB.
- **Zip level.** Recompressing at deflate 9 saves at most 0.5 % in any of these jars.

## 4. Techniques that do not fit Nublar

- **Animations written in Java code** (Alex's mods, Naturalist, Unusual Prehistory): compact, but it breaks the Blockbench and GeckoLib artist workflow.
- **Replacing hand-made clips with computed motion:** it costs animation quality to save at most the 3.4 MiB of clips.
- **Tabula `.tbl` pose models** (Jurassic Reborn 27 MiB, Ice and Fire 3.9 MiB): a full model per pose. A negative example.
- **PackSquash directly on the jar.** Its documentation describes resource and data packs, not mod jars `[doc]`.
- **Stripping class debug data.** Machete offers it, off by default, and calls it lossy `[doc]`. It makes crash reports worse.
- **Sealed asset containers** (Book of Dragons' `bookofdragons.core`): the entries are deflated and then encrypted, so the container protects assets and saves no space.

## 5. Book of Dragons and FAUNA Engine

The repository already has the full study: `reports/Book of Dragons and FAUNA Engine for the plan.md`, `... systems.md` and `... designs.md`, with notes in `research_notes/Book of Dragons and FAUNA Engine/`. They cover Book of Dragons 1.4.2 and FAUNA Engine 1.3. This report adds only the size of the newer jars `[m]`:

| Part (Book of Dragons 1.4.3, FAUNA Engine 1.4, NeoForge 1.21.1) | Packed, MB |
|---|---|
| `bookofdragons.core` | 11.8 |
| Entity textures (706 PNGs, of which 426 are 6x1 palettes) | 2.7 |
| Library code (2,175 classes) | 4.2 |
| Mod code (385 classes) | 0.9 |
| JSON, structures, lang | 0.3 |
| Both jars | 20.8 |

## 6. Against the existing repository work

- **Already in the repository.** The Book of Dragons study (above). Key thinning and minifying in `research_notes/GeckoLib creature animation survey/geckolib_animation_features_and_authoring.md`. Cobblemon's PackSquash stage in `research_notes/Reference mod survey for Beta/cobblemon_architecture.md`. Mono and about 64 kbps in the sound pipeline design. The layer bake, now built. The jar excludes for flat skins and unused copies.
- **New here.** The shipped-size breakdown, the PNG recompression and clip rounding measurements, the count of upscaled layer textures, MC-Repack run on Nublar's files, and the jar breakdowns of 13 other mods.
- **Not found.** A search of `docs/plan`, `reports`, `research_notes` and `docs/superpowers/specs` on this branch found no mention of oxipng, MC-Repack, PackSquash or OptiVorbis.

## 7. Not verified

- No change was tested in game. Load time and memory were not measured.
- No jar was built, and the NeoForge jar was not modelled separately.
- Whether both loaders accept a repacked jar.
- How the bake handles layers of different sizes.
- Whether D336 is already applied to the clip files.
- The other-mod figures and the sound re-encoding figure come from the subagent and were not repeated.
- The measuring scripts were in a temporary directory and are not kept in the repository.

## 8. Sources

Jars came from `cdn.modrinth.com`. Project pages are `https://modrinth.com/project/<id>`:

- Alex's Caves `U6GY0xp0`, Alex's Mobs `2cMuAZAp`, Cobblemon `MdwFAVRL`, Create `LNytGWDc`
- Farmer's Delight `R2OftAxM`, Fossils and Archeology `IJY7IqPP`, Ice and Fire `LVnvHVBp`, Jurassic Reborn `3cnkUCbj`
- Jurassic Revived `o8XByMF0`, Mowzie's Mobs `BFbX9xcm`, Naturalist `F8BQNPWX`, Unusual Prehistory 2 `KwCqEdeN`
- Book of Dragons: https://modrinth.com/mod/book-of-dragons. FAUNA Engine: https://modrinth.com/mod/fauna-engine

Tools and build files:

- https://gitlab.com/cable-mc/cobblemon/-/raw/main/.gitlab-ci.yml
- https://raw.githubusercontent.com/ComunidadAylas/PackSquash/master/README.md
- https://github.com/ComunidadAylas/PackSquash/wiki/Options-files
- https://github.com/szeweq/mc-repack (and the `mc-repack-core` 0.27.1 crate source)
- https://github.com/SilverAndro/Machete
- https://plugins.gradle.org/plugin/io.github.p03w.machete
