# Half of Nublar's dinosaur textures are upscaled 4x, and build-time repacking would cut shipped assets by about half

Date: 2026-12-30. Status: research report for the project lead. It changes no code, asset or plan module. Nothing here was tested in game.

Project Nublar's shipped assets are small: about 5.5 MiB of compressed entries for six species. Size is not a risk. The survey still found three things worth acting on. All six dinosaur models declare 256x256 textures, but every entity texture file is 1024x1024, and about half of them are exact 4x upscales with no extra detail. Shipping those at their real size would roughly halve the graphics memory the dinosaur textures need. The PNG files are loosely compressed: a lossless recompression takes all PNGs from 3.36 to 1.48 MiB. Fourteen flattened composite textures that no code or resource file refers to take 0.59 to 0.78 MiB. Together with smaller steps, the measured parts add up to about 2.4 MiB against 5.5 today. In the 13 other mods measured, sound is the largest part of most jars, so sound is what will grow Nublar's jar as per-species sounds arrive.

**Labels.** `[m]` means measured in this session, on copies of Nublar's files or on a downloaded jar. `[doc]` means read from a tool's or a mod's source, build file or documentation. `[inf]` means inference or an estimate. `[own]` marks a value the main session checked itself; every other measurement was made by a research subagent and was not repeated.

**Units.** Sizes are MiB of compressed zip entries unless a line says otherwise. Section 5 (Book of Dragons) uses MB as Modrinth reports them.

## 1. Nublar's assets today

| Part | Size | Note |
|---|---|---|
| Entity textures | 3.20 MiB in a zip, about 4.4 MiB on disk `[m]` | 172 PNGs, all 1024x1024 RGBA `[own]` |
| Sounds | 1.12 MiB `[m]` | 37 `.ogg` files, median 77 kbps |
| Animation clips | about 1.0 MiB `[m]` | 12.4 MB as text, 146 clips `[own]` |
| Models | 0.05 MiB `[own]` | |
| All resources | about 5.5 MiB of entries, 5.91 MiB as a zip file `[m]` | No jar was built, so code is not counted |

- **Duplicates.** 0.97 MB of the entity textures on disk is byte-identical copies in 47 groups: male folders copied from female, and `base.png` equal to the species texture `[own]`.
- **How layers are coloured.** Each layer is tinted at draw time with one ARGB colour (`DinoColourLayer`), so a colour variant costs nothing in the jar `[own]`. The cost is frame rate: each layer redraws the model. `docs/superpowers/specs/2026-10-08-dino-layer-baking-design.md` covers that.

## 2. Techniques, ranked

| # | Technique | Saving | Affects | Cost or catch |
|---|---|---|---|---|
| 1 | Ship exact-upscaled textures at their real size | GPU memory 688 to 359 MB if every entity texture is loaded; entity textures 0.878 to 0.513 MiB after items 2 and 3 `[m]` | Memory, load time, jar | Sizes become mixed; the baking design assumes 1024 |
| 2 | Lossless PNG recompression (oxipng) | All PNGs 3.36 to 1.48 MiB; 1.38 with zopfli `[m]` | Jar | Build step only |
| 3 | Leave the unused flattened composites out of the jar | 0.78 MiB as is, 0.59 after removing duplicates `[m]` | Jar | The lead's call; see below |
| 4 | One repack step after the build (MC-Repack) | Whole asset zip 5.91 to 3.64 MiB; includes items 2 and 6 and minifying `[m]` | Jar, text parsed at load | Deletes `_`-prefixed JSON keys by default |
| 5 | Lower-bitrate Vorbis | 1.12 to 0.69 MiB at q0 `[m]` | Jar | Lossy; judge by ear |
| 6 | Lossless Vorbis header optimisation (OptiVorbis) | 1.09 to 1.01 MiB `[m]` | Jar | File lengths change slightly |
| 7 | Round animation values to 2 decimals | Minified clips 0.915 to 0.740 MiB `[m]` | Jar, text parsed at load | Error at most 0.005 degrees or units `[inf]` |
| 8 | Gender fallback for duplicate textures | 0.97 MB on disk `[own]` | Jar | Only until the real male art arrives |
| 9 | Thin animation keys; minify clip JSON in the build | Text 12.4 to about 7.2 MB by minifying alone; jar about 0.09 MB `[own]` | Text parsed at load | Key thinning is D336 plus collinear keys |

**Combined `[inf]`, a sum of separately measured parts:** items 1 to 3, 6 and 7, with duplicates removed and clips minified, give about 2.4 MiB against 5.5 today, or about 2.1 MiB with q0 sounds. Key thinning would lower it further.

### 1. Upscaled textures

- All six entity models declare `texture_width` and `texture_height` of 256 `[own]`.
- By distinct content, 65 of 123 entity textures are exact 4x upscales in their visible pixels, 5 are exact 2x and 53 use the full 1024 `[m]`. Three base textures (T. rex male, Gallimimus female, Triceratops male) were rechecked and are exact 4x `[own]`.
- The GPU memory figure comes from dimensions. It includes the composites of item 3, which never load `[m]`.
- Every species has some full-resolution layers. A layer compositor would have to upscale the small ones.
- The check is pixel-exact for visible pixels. How texel boundaries look in game is not verified.

### 2. PNG recompression

- MC-Repack and Machete use oxipng. PackSquash uses oxipng and zopfli. Cobblemon runs PackSquash in its CI `[doc]`.
- Visible pixels and alpha were checked identical. The colour stored under fully transparent pixels changes; 152 of the 172 files carry some `[m]`.
- It does not change GPU memory `[inf]`.

### 3. Unused composites

- The files are `<species>.png` in the male and female folders, and `dilophosaurus_frill_open.png`: 14 files.
- No Java or resource JSON refers to them `[m]`. `tools/dcm2bb/ingame_zfight.py` excludes them, and `docs/plan/art-list.md` line 675 calls the frill file a "flattened file" `[doc]`.
- The frill-open look is planned, so the lead decides. They can move outside `resources` or be excluded at build.
- Other unreferenced files, such as the Velociraptor layers behind a `TODO(DEAD)` in `CommonClientClass.java`, are art that waits to be wired up. They are not counted here.

### 4. Repack tools

- [MC-Repack](https://github.com/szeweq/mc-repack) 0.27.1 is a command-line tool for JSON, PNG, OGG and NBT. [Machete](https://github.com/SilverAndro/Machete) is a Gradle plugin for JSON, PNG, nested jars and deflate level 9 `[doc]`.
- MC-Repack on a zip of Nublar's assets and data: 5.91 to 3.64 MiB (38 % less), or 3.51 MiB with `-z 15`, which is much slower `[m]`.
- The same tool on other jars `[m]`: Jurassic Revived 68.4 to 50.2 MiB, Ice and Fire 20.8 to 15.3, Naturalist 16.2 to 13.8, Mowzie's Mobs 34.4 to 32.9, Cobblemon 133.5 to 129.6.
- By default it deletes every JSON key that starts with `_`. That removes the `_basis` notes from all six species files `[m]` `[doc]`. `remove_underscored` turns this off.
- It strips shader comments and Vorbis comments. It made Cobblemon's nested jars larger, 31.2 to 35.9 MiB `[m]`.
- The Gradle wiring after the loader jar tasks is untested. Whether Machete works with this Gradle version is unverified, and its original repository is reported archived.

### 5 and 6. Sounds

- Fossils and Archeology ships mostly 32 kHz mono at a median of 38 kbps. Nublar's median is 77 kbps `[m]`.
- Re-encoding copies with ffmpeg libvorbis, keeping the smaller file `[m]`: q2 gives 0.83 MiB, q0 gives 0.69, q0 at 22.05 kHz gives 0.54. Re-encoding an encoded file loses quality twice, so a real change should encode from the masters. 22.05 kHz also removes everything above about 11 kHz.
- Each Vorbis file carries about 3.5 KB of codebook headers: 0.12 of Nublar's 1.12 MiB, and 9.8 of Cobblemon's 42 MiB `[m]`. OptiVorbis (in MC-Repack and PackSquash) shrinks them without re-encoding.
- After OptiVorbis the decoded samples matched over the common length, but 33 of 37 files differ slightly in total length `[m]`.

### 7 to 9. Animation clips

- Rounding is on top of minifying and before key thinning. Three decimals gives 0.880 MiB. Molang strings are untouched `[m]`.
- Minifying barely changes the jar, because zip compression already absorbs whitespace. It cuts the text the game parses at load by about 42 % `[own]`. The load-time gain was not measured.
- Minify the copy that goes into the jar, in the build. The repository files stay as Blockbench and the clip tests read them.
- Replacing hand-made clips with computed motion is not recommended: it costs animation quality to save at most about 1 MB.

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

All values `[m]`, in MiB. The jar column includes zip overhead. The split is by file path, so it is approximate.

- **Sound dominates** most of these jars. Alex's Caves is 89 % sound, with many 96 kHz files.
- **Cobblemon** minifies its entity model and animation JSON, and most of its PNGs are indexed. Species textures are mostly 64 to 256 px. Only 29 of 4,089 Pokémon textures are female variants, which supports the gender fallback. Its animations use Molang heavily.
- **Cobblemon's build** runs PackSquash 0.4.1 on assets and data, with OGG transcoding and two-pass Vorbis optimisation turned off `[doc]`. It sets no PNG options, and PackSquash's default quantisation is lossy, so its PNGs are probably quantised `[inf]`.
- **Ice and Fire** carries 2.5 MiB of PNG metadata alone. Nublar has 0.05 MiB.
- **Class files** in every mod keep line and local-variable tables.
- **Zip level.** Recompressing at deflate 9 saves at most 0.5 % in any of these jars.

## 4. Techniques that do not fit Nublar

- **Animations written in Java code** (Alex's mods, Naturalist, Unusual Prehistory): compact, but it breaks the Blockbench and GeckoLib artist workflow.
- **Tabula `.tbl` pose models** (Jurassic Reborn 27 MiB, Ice and Fire 3.9 MiB): a full model per pose. A negative example.
- **PackSquash directly on the jar.** Its documentation describes resource and data packs, not mod jars `[doc]`. It would need Cobblemon's copy, pack and copy-back step.
- **Lossy palette quantisation.** 118 of the 172 textures already have 255 or fewer visible colours, so lossless recompression can palettise them `[m]`.
- **Stripping class debug data.** Machete offers it, off by default, and calls it lossy `[doc]`. It makes crash reports worse. The saving was not measured.
- **Sealed asset containers and runtime downloads.** No size benefit, or added failure modes. See section 5.

## 5. Book of Dragons and FAUNA Engine

Measured on the NeoForge 1.21.1 jars from Modrinth: Book of Dragons 1.4.3 is 16.1 MB and FAUNA Engine 1.4 is 4.7 MB, 20.8 MB together `[own]`.

| Part | Packed | What it is |
|---|---|---|
| `bookofdragons.core` | 11.8 MB | One sealed asset container in the mod jar |
| Entity textures | 2.7 MB | 706 PNGs for 13 species |
| Library code | 4.2 MB | 2,175 classes |
| Mod code | 0.9 MB | 385 classes |
| JSON, structures, lang | 0.3 MB | |

- **Layers and palettes.** Each species ships one base texture, pattern masks and palette files. 426 of the 706 PNGs are 6x1 pixel palettes. The largest textures are 512x512 `[own]`.
- **Code-only library.** FAUNA Engine carries about 0.04 MB of shaders and particle sprites. Neither jar nests another jar. From 1.4.1 the mod no longer requires AzureLib `[own]`.
- **The container does not save space.** Entries are deflated one by one and then encrypted with AES-GCM; the library serves them as a virtual resource pack `[own]`, read from class signatures. The container was not decrypted, because the mod is All Rights Reserved.
- **Its contents are inferred.** The jar's `sounds`, `animations` and `geo` folders are empty or nearly empty, and `sounds.json` refers to 248 sound files `[inf]`.

## 6. Against the existing repository work

- **Already covered.** `research_notes/GeckoLib creature animation survey/geckolib_animation_features_and_authoring.md` measured key thinning and minifying, and noted that jar compression hides most of minifying. `research_notes/Reference mod survey for Beta/cobblemon_architecture.md` records Cobblemon's PackSquash CI stage. The Recrafted sound notes and `docs/superpowers/specs/2026-11-04-sound-pipeline-design.md` cover mono and about 64 kbps. `2026-10-08-dino-layer-baking-design.md` covers layer baking.
- **New here.** The upscaled textures, the PNG recompression measurements, the unused composites, the repack tools run on real files, OptiVorbis, decimal rounding and the measured jar breakdowns.
- **Contradictions.** None found in the reports. Item 1 affects the baking design's assumption of 1024 textures.

## 7. Not verified

- No change was tested in game. Load time and heap were not measured.
- How downscaled textures look in game; the claim rests on the pixel check.
- No Nublar jar was built.
- Whether NeoForge and Fabric accept a repacked jar.
- PackSquash and Machete were read, not run.
- The research scripts and raw results were in a temporary directory and are not kept in the repository.

## 8. Sources

Jars came from `cdn.modrinth.com`. Each was identified with `https://api.modrinth.com/v2/version_file/<sha1>`. Project pages are `https://modrinth.com/project/<id>`:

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
