# F2.4 state check: the art (2026-12-23)

Read only. No picture was judged for quality. "Fits" means only: the opaque texels lie on the UVs of the model that draws them.

**Sources**
- REPO = `C:/Users/kgumm/Documents/Minecraft Modding/ProjectNublar-Assets/assets/dinosaurs`, commit 476c55d (2026-12-18). It equals the remote `master`: same head commit, same file list. Nothing newer exists. Three `.dcm`/`.dcproj` files are changed locally (compsognathus V2, triceratops_adult, rex_v3); none matters here.
- MOD = worktree `f2.4`, `common/src/main/resources/assets/projectnublar`. The skins of `m1/fossil-to-egg` are the same but for two newer files: `tyrannosaurus_rex/female/base.png` and `belly.png` (807524ea). Take those at the merge.
- 1.12 repo `Dumb-Code/ProjectNublar`, `master`: skins for T. rex and Dilophosaurus only, on older models. Nothing there fills a gap.
- Every model has a 256 x 256 UV; every skin is 1024 x 1024 (4 texels per UV unit) unless a row says otherwise.
- Method: Python over the PNG, `.geo.json` and `.bbmodel` files. "Stacked" = all layer files of a set drawn over each other in file order and compared with the artist's flat showcase picture, texel by texel.

## 1. Main results

1. **The 17 Sorna raptor layers do not fit the JP3 model.** The list says "Ready to import". They were painted for `velociraptor/models/_old/velociraptor_adult_JP3.bbmodel`. On today's JP3 model 0 to 18 % of their texels land on a UV. The set exists as two flat skins that fit (98 %).
2. **The 11 Dilophosaurus JPTG layers do not fit the mod's model.** The list says "Ready to import". They fit `dilophosaurus_adult.bbmodel` (70 cubes) at 100 %; the mod's model has 105 cubes. The base covers 7 % of it. Two flat JPTG skins on the mod's model exist.
3. **JWD is not without art.** The list says 30 rows Missing, "2 preview images". Those two files are full 1024 skins that fit the mod's model (100 % closed, 97 % open frill). There is one body, no second gender.
4. **The way out for 1 to 3 has been used before (D935):** an agent cuts the layers out of the flat skin, texel for texel, and the lead approves pictures.
5. **Seven rows listed Missing are not missing.** Four are no gaps: the stacked layers give the artist's flat picture with 0 texels of difference (Sorna Triceratops F and M, Gallimimus JW M), or 64 texels on one frill spike (Nublar Triceratops F). Three are painted already: the Sorna raptor's female claws and mouth, and the JPTG nostrils.
6. **Q22 (horn `v2` files) is answered by the files.** `v2` belongs to the Nublar male, `v1` to the Nublar female and both Sorna sexes: 0 texels of difference on the 12 Nublar male pictures with `v2` (the 4 black ones also need the Yellow file), and 688 or more with `v1`. The mod draws `v1` on the Nublar male today.
7. **The raptor-on-the-other-model rows (D809) failed three times** on 2026-12-10, at the snout. The lead stopped that work and had the sheets deleted. The plan does not say so.
8. **One eye or glow mask per species is not enough.** The two raptor models, and the two Brachiosaurus models, have different UVs. The mask must be made per model.
9. **Four of the six species have no eyelid that draws:** T. rex, Velociraptor, Dilophosaurus, Brachiosaurus.
10. **Only two things need an artist's hand:** the male Dilophosaurus JP skin, and the raptor arm quills.

## 2. Models

| Model | In REPO | Geo file | Clips | State |
| --- | --- | --- | --- | --- |
| Velociraptor JP3 | `velociraptor/models/velociraptor_adult_JP3.bbmodel`, Omar, 2026-12-18. 119 cubes, 121 bones | `velociraptor_adult_jp3.geo.json` is older (2026-12-10): UVs equal, but `root` and `root_main` are missing, `head_a` is called `headA`, and the `head` pivot differs | 32 inside (the Models row says 28; Q10 says 32). No exported clip file | Export both again with Blockbench |
| Brachiosaurus JP3 | `brachiosaurus/models/brachiosaurus_adult_JP3.bbmodel`. 57 cubes, 58 bones | `brachiosaurus_adult_JP3.geo.json` matches: same bones, pivots and UVs | 23 inside (list says 24). No exported clip file | Geo can be imported; export the clips |

- **JP3 raptor and the mod's raptor.** Only in JP3: `crest1BLNublar`, `crest1BRNublar`, `head_a`, `jawLower7b`. Only in the mod: `headA`, `jawLower6b`. The mod's clips key `headA`, so one clip file does not serve both without a rename. In 12 of the 32 clips some keys name bones the model lacks (IK helpers, old rig names such as `leftThigh`).
- **JP3 Brachiosaurus and the mod's.** Bone names differ (`shoulder` and `shoulder1`, `crest1` and `crestMale1`, no `body_breathing`). It needs its own clip file.
- **V2 models, in no plan file:** `brachiosaurus_JP1_V2`, `brachiosaurus_JP3_V2`, `triceratops_adult_V2`. All have 0 clips, so they cannot replace the game's models now. `brachiosaurus_JP3_V2.geo.json` is out of date: 149 faces have other UVs than its `.bbmodel`. `triceratops_adult_V2.geo.json` differs on 12 faces (forearms).

**Tyrannosaurus: no model is a film look. All are versions of one animal on nearly one UV map.**

| File | What it is |
| --- | --- |
| `tyrannosaurus_adult.bbmodel` | The artist's live file, 88 cubes, 34 clips. The female in the game |
| `tyrannosaurus_adult_ember.bbmodel` | 93 cubes, 36 clips. The male in the game. Same UV area as the female; 78 of the 85 shared cubes have another size |
| `tyrannosaurus_adult_v2.bbmodel`, and `v2 - Copy` | Conversion of the v2 `.dcm`, the same line as the live file |
| `tyrannosaurus_adult_v3.bbmodel` | Broken source (ruled out by the lead) |
| `tyrannosaurus_adult_converted.bbmodel` | Older 79-cube model |
| `old/tyrannosaurus_adult.bbmodel` | Older save, 82 cubes |

D809 has nothing to do for the T. rex: one skin set, each sex on its own model, and both skins already fit.

## 3. The mapping tool (D809)

| Tool | Where | In git | What it does now |
| --- | --- | --- | --- |
| Brachiosaurus test, 2026-12-10: `transfer.py`, `fix.py`, `swap.py`, `texmap.py`, `mashup.py` | Were in a session's temp folder. The files are gone; only the text in the transcript of session 49ab002e is left | no | Texel maps between the adult JP1 and JP3 models |
| Its results | main checkout `.cache/sorna_on_nublar/`: `maps/{nublar_to_sorna,sorna_to_nublar}_{female,male}.npz`, `v3_*.bbmodel` | no (`.cache/` is ignored) | **The maps still work.** I applied them in memory to every layer: Nublar to Sorna fills 426,048 of 427,520 texels, Sorna to Nublar 393,460 of 397,080. The rest is the target's own teeth |
| Raptor | `.cache/raptor/raptor_map.py`, `raptor.py`, `fixes.py`, `specks.py` | no | Runs, but the snouts came out wrong (see 5.2) |
| Brachiosaurus V2, 2026-12-17 | `.cache/brach_v2_skins/refit.py` (1,669 lines), `mapping.md`, `painted.md` | script no, results yes (REPO fe5f003) | Face-by-face mapping, copy by texel, small repairs, compare sheets. **The lead approved it** |
| Triceratops V2, 2026-12-18 | `.cache/trike_v2_skins/refit.py` (1,430 lines) | script no, results yes (REPO 174a65f) | The same for body and horns. **Approved** |
| Layer cutter (D935) | `.claude/worktrees/f1.5b/build/concept/f1.5b/velociraptor-layers-v2/cut_layers.py`, `overview.py` | no | Cuts a flat skin into layers. Written for the Nublar raptor colours |
| `tools/dcm2bb/refit.py`, `reproject.py`, `mod_match.py` | main checkout | **yes** | Geometry code that the scripts above import. It refits a skin to a re-cut head; it does not map one model onto another |

- No committed tool does D809. F2.4 must bring one into `tools/`. Start from the method of `brach_v2_skins/refit.py`, not from the 2026-12-10 rule "same cube name takes the same face": that rule broke the raptor snouts.
- The finished V2 refits (8 Brachiosaurus sets, 4 Triceratops sets, 28 horn files) fit only the V2 models, at 100 %. They cannot go on the models of the game. Class: OTHER PACKAGE.

## 4. Tyrannosaurus

Models `tyrannosaurus_rex.geo.json` (F) and `tyrannosaurus_rex_male.geo.json` (M). Mod files:

| Layer | Female texels, hash | Male texels, hash | Same bytes | Stray texels F / M |
| --- | --- | --- | --- | --- |
| back | 56848 `10b1becbd1` | 105136 `ae25106fa3` | no | 0 / 384 |
| base | 441872 `822419439c` | 444704 `6801a17f6e` | no | 0 / 1152 |
| belly | 281152 `a1584c3c0c` | 190736 `4ab21d587a` | no | 64 / 448 |
| claws | 1536 `74928dc209` | 1536 `a495d61c57` | no | 0 / 0 |
| eyes | 50 `28f7ce4c71` | 50 `8f63b78019` | no | 0 / 0 |
| feet | - | 24160 `bdd5cc7cfe` | no | - / 0 |
| mouth | 7520 `db0a3cbb68` | 7632 `9c49911f45` | no | 0 / 0 |
| nostrils | 28 `16e0ca0a3f` | 28 `16e0ca0a3f` | **yes** | 0 / 0 |
| pattern | 31184 `66c65fd708` | 89856 `7e3693b26c` | no | 0 / 0 |
| teeth | 920 `99351dd405` | 920 `99351dd405` | **yes** | 0 / 0 |
| tyrannosaurus_rex | 446808 `8f18a6d9fa` | 448440 `2fa48cff66` | no | 64 / 1696 |
| yellow | - | 22400 `7ad4aad4f6` | no | - / 32 |

| Row | Listed | Real state | Class |
| --- | --- | --- | --- |
| All base, belly, back, pattern, yellow, feet, mouth, eyes and claws rows, and the female teeth and nostrils (18 rows) | Done | In the mod, fit | done |
| Male teeth, male nostrils | Shared | Byte copies, in the mod | ARTIST CONFIRMS |
| Female eyelids, male eyelids | Missing | No file for this set. Big Eatie (42 texels) and Little Eatie (42) lids lie at another place than this skin's eyes. The old 2048 px lids and the 1.12 lids are off the UVs | AGENT MAKES (see 9) |
| JW look, Big Eatie, Little Eatie | Not in Beta | - | - |

## 5. Velociraptor

### 5.1 Nublar set, model `velociraptor.geo.json`

| Layer | Female texels, hash | Male texels, hash | Same bytes | Stray texels F / M |
| --- | --- | --- | --- | --- |
| back | 21600 `b996393d0a` | - | no | 8 / - |
| base | 205402 `75adf25486` | 205930 `9f9ea43d97` | no | 8916 / 9508 |
| base_layer | 73568 `4c6af7c7b0` | 79760 `4e46eb9b16` | no | 69536 / 75344 |
| belly | 71312 `7e8d7f0f70` | 83104 `b4c1606c11` | no | 598 / 900 |
| claws | 1600 `cfc017d9ce` | 1600 `13129132ba` | no | 140 / 140 |
| eyelids | 12 `6e27342d05` | 12 `6e27342d05` | **yes** | 12 / 12 |
| eyes | 106 `ade0825600` | 42 `44951ac068` | no | 0 / 0 |
| feet | 7872 `57b8d4ea1a` | 8288 `72bb5846f3` | no | 148 / 140 |
| head | 3802 `ddcb52ce9a` | 1110 `6690527340` | no | 200 / 40 |
| mouth | 3178 `904fbe7464` | 3178 `01c004263e` | no | 8 / 8 |
| nostrils | 12 `ccdffffe90` | 12 `b7c1396743` | no | 0 / 0 |
| stripes | 47440 `0e28366cc4` | 31983 `281c5bbc2d` | no | 144 / 172 |
| velociraptor | 205402 `75adf25486` | 205930 `9f9ea43d97` | no | 8916 / 9508 |
| yellow | - | 15761 `65c01924a5` | no | - / 44 |

- All F1.5b layers are in the mod and fit. The strays in the hundreds may be rounding: this model has cubes of broken sizes.
- **List error:** "Female: eyelids Done" and "Male: eyelids Shared". Both are one file of 12 half-clear texels, all off the UVs, and `SpeciesLayers` has no eyelid row for the raptor. Nothing draws. Class: AGENT MAKES.
- `base_layer.png` (F and M) is the old model's skin. No code names it.
- The scope line "the Velociraptor's `eyes` texels lie outside the UVs" is out of date: the eyes fit since F1.5b. Only the eyelids are off.

### 5.2 Sorna set (JP3), model `velociraptor_adult_JP3.bbmodel`

Listed "Ready to import" (17 rows). "On its model" = today's JP3 model.

| File | Texels | On its model |
| --- | --- | --- |
| Female 1_base.png `9619514c03` | 71744 | 3 % |
| Female 2_belly.png `b5c4c9450c` | 93632 | 6 % |
| Female 3_stripes.png `61349cfd15` | 21573 | 8 % |
| Female 4_eye-sockets.png `95b5554aa4` | 128 | 0 % |
| Female 5_small-details.png `000131a4c6` | 2789 | 11 % |
| Female 6_eyes.png `0c5cabd219` | 32 | 0 % |
| Female 7_eyelids.png `2bca8fe9f2` | 32 | 0 % |
| Male 1_base.png `68a5ab75d9` | 90912 | 4 % |
| Male 2_belly.png `14c9f7995b` | 72064 | 5 % |
| Male 3_red.png `4faccea6f4` | 12016 | 1 % |
| Male 4_stripe.png `c96144d57d` | 846 (256 px file) | 4 % |
| Male 5_eye-sockets.png `7fbca5d11f` | 138 | 0 % |
| Male 6_quills.png `0d1f7fe5e6` | 175 | 0 % |
| Male 7_claws.png `344d523c55` | 73 (256 px file) | 0 % |
| Male 8_mouth.png `d7dfd9829d` | 1702 | 18 % |
| Male 9_eyes.png `57cba83785` | 32 | 0 % |
| Male 10_eyelids.png `6951d627e1` | 32 | 0 % |

- **Class for all 17: AGENT MAKES**, cut from the flat skins `velociraptor/textures/showcase/JP3/velociraptor_adult_female_JP3.png` (208,370 texels, `ed4857aee4`) and `velociraptor_adult_male_JP3.png` (208,562, `f378476f74`). Use the old layer files as the guide for what is a layer.
- **Female claws and mouth (listed Missing): not missing.** The old "small details" layer holds all 1,168 male claw texels and 1,406 of the 1,702 mouth texels. The flat skin paints both. Class: AGENT MAKES, in the same cut.
- **Eyelids** are not in a flat skin (open eyes). Class: AGENT MAKES (see 9).

### 5.3 Crest and quills

**Cubes: all exist, on both models. No artist model work.**

| Part | Cubes | Parent bones | Paint |
| --- | --- | --- | --- |
| Nublar crest | `crest1LNublar`, `crest2LNublar`, `crest1RNublar`, `crest2RNublar`; JP3 also `crest1BLNublar`, `crest1BRNublar` | headA | Full on the Nublar skins. None on the JP3 skins |
| Sorna crest | `crest1` to `crest4`, L and R, `Sorna` (8 cubes) | headA | Full on the JP3 skins (4,864 texels). None on the Nublar skins |
| Quills | `quills1` to `quills12` | head (3), neck5 (3), neck4 (3), neck3 (3) | Only the JP3 male: about 176 texels, thin strands. The old layer `6_quills.png` has 175 |
| Arm quills | `quills14`, `15`, `16`, `17` | bicepLeft, forearmLeft, bicepRight, forearmRight | **0 texels in every raptor file** |

No crest or quill texture layer exists for today's models. An unpainted cube is clear, so today each set shows only its own crest.

| Row (all listed Missing) | Class | How |
| --- | --- | --- |
| Nublar F and M with Sorna crest (2) | AGENT MAKES | Sorna crest paint of the JP3 skin, in the Nublar skin's crest colours. The lead, 2026-12-10: "get the crest to match the base model" |
| Sorna F and M with Nublar crest (2) | AGENT MAKES | The same, the other way. 18 of 72 crest faces differ in size between the models |
| Nublar male with quills | AGENT MAKES | Copy the JP3 male quill paint. All 32 quill faces have the same size on both models |
| Nublar male with arm quills, Sorna male with arm quills (2) | **ARTIST ONLY** | The lead rejected two agent tries on 2026-12-10 |

### 5.4 Sets on the other model (D809, 4 rows, listed Missing)

Class: AGENT MAKES, **with a high risk**.
- On 2026-12-10 three tries failed at the snout. The Nublar model has a lip ring of tooth cubes painted as skin; the JP3 model has its teeth inside the mouth; cubes with one name are different parts.
- The lead stopped the work ("yeah no stop") and had the 12 sheets deleted.
- The later face-by-face method worked for the Brachiosaurus. It has not been tried on the raptor. Plan one try with pictures for the lead before any code depends on it.

## 6. Dilophosaurus, model `dilophosaurus.geo.json`

### 6.1 JP set

| Layer | Female texels, hash | Male texels, hash | Same bytes | Stray texels F / M |
| --- | --- | --- | --- | --- |
| back | 20752 `d4ff6e1269` | 20752 `d4ff6e1269` | **yes** | 256 / 256 |
| base | 215312 `64c717ad3e` | 215312 `64c717ad3e` | **yes** | 616 / 616 |
| belly | 95856 `44a6266008` | 95856 `44a6266008` | **yes** | 120 / 120 |
| claws | 640 `7299fdd0f1` | 640 `7299fdd0f1` | **yes** | 0 / 0 |
| dilophosaurus | 214298 `74f383a2f1` | 214298 `74f383a2f1` | **yes** | 2680 / 2680 |
| dilophosaurus_frill_open | 298490 `bc3148c752` | 298490 `bc3148c752` | **yes** | 11572 / 11572 |
| eyes | 50 `7789201c85` | 50 `7789201c85` | **yes** | 0 / 0 |
| frills | 54976 `cd99fbf450` | 54976 `cd99fbf450` | **yes** | 5876 / 5876 |
| frillsgreen | 44064 `405aef90d8` | 44064 `405aef90d8` | **yes** | 4552 / 4552 |
| frillsred | 4736 `55568bc59f` | 4736 `55568bc59f` | **yes** | 0 / 0 |
| frillswhite | 5216 `0f0eb9779f` | 5216 `0f0eb9779f` | **yes** | 264 / 264 |
| mouth | 2224 `5e052d6c47` | 2224 `5e052d6c47` | **yes** | 0 / 0 |
| nostrils | 16 `705e90e2eb` | 16 `705e90e2eb` | **yes** | 0 / 0 |
| pattern | 46304 `7eb41e28d9` | 46304 `7eb41e28d9` | **yes** | 0 / 0 |
| red | 27232 `58fcef0871` | 27232 `58fcef0871` | **yes** | 144 / 144 |
| teeth | 160 `bd767c3c9f` | 160 `bd767c3c9f` | **yes** | 0 / 0 |
| whiteoutline | 20576 `0d46d9c8fc` | 20576 `0d46d9c8fc` | **yes** | 0 / 0 |

| Row | Listed | Class |
| --- | --- | --- |
| Female, 16 rows | Done | done, in the mod |
| Male base, back, belly, pattern, red, white outline, frills, frills green, frills white, frills red, eyes, claws, frill open look (13) | Placeholder | **ARTIST ONLY** (lead, 2026-11-29). True: all 17 male files are byte copies |
| Male mouth, teeth, nostrils (3) | Shared | ARTIST CONFIRMS |

- The old male layers (`dilophosaurus/textures/old/male`, 13 files) fit only the old model.
- `dilophosaurus_frill_open.png` and `dilophosaurus.png` are flat files that no code names. The layers `frills*` do the open frill, so the "frill open look" row needs no file of its own in the bake.

### 6.2 JPTG set

Listed "Ready to import". File order is draw order. The colour is the median; the last column is the alpha.

| File in `dilophosaurus/textures/_skins/jptg/dilophosaurus_adult_JPTG_...` | Texels | On the mod's model | Median colour | Alpha |
| --- | --- | --- | --- | --- |
| `1_base.png` | 77,008 | 26 % | #565F4A | 255 |
| `2_back.png` | 35,968 | 27 % | #424739 | 230 |
| `3_belly.png` | 29,904 | 32 % | #DCC9BB | 255 |
| `4_pattern.png` | 24,624 | 30 % | #45261A | 255 |
| `5_whiteoutline.png` | 3,308 | 25 % | #F5E7DC | 179 |
| `6_mouth.png` | 1,360 | 44 % | #81403E | 255 |
| `7_teeth.png` | 182 | 66 % | #E3CA93 | 255 |
| `8_eyes.png` | 24 | 0 % | #D18A00 | 255 |
| `9_claws.png` | 368 | 22 % | #19131A | 255 |
| `10_frill.png` | 14,040 | 1 % | #DBD0D8 | 255 |
| `11_frillpattern.png` | 2,720 | 0 % | #54292A | 255 |

- Stacked, the 11 files give the old flat JPTG skin exactly, frill closed (without 10 and 11) and open. The set is complete for the old model.
- **Flat skins on the mod's model:** `dilophosaurus/textures/showcase/jptg/dilophosaurus_adult_JPTG.png` (216,602 texels, 100 %, `9f597c685b`) and `..._JPTG_frillopen.png` (300,938, 97 %, `3080d77dc3`).
- **Class: AGENT MAKES** for the 11 rows, cut from these two files.
- **JPTG nostrils (listed Missing): not missing.** The flat skin has dark nostril texels (#2B2B20 in a #3F4234 face) at the place of the JP nostrils. Class: AGENT MAKES, same cut.
- **Genders:** the files are for one body. No male or female JPTG file exists. (`_skins/jptg/dilophosaurus_female.png` and `..._female_frill.png` are byte copies of old JP female pictures.)

**What "male tint fainter than the female's" applies to.** The colour layers: base, back, belly, pattern, white outline, frill, frill pattern. Not to the fixed layers: mouth, teeth, eyes, claws, nostrils.
- To draw the picture now, use one of these: the 11 layers on `dilophosaurus/models/dilophosaurus_adult.bbmodel` (true layers, old model), or the flat skin on the mod's model with the texels of the JP mouth, teeth, eyes, claws and nostril layers left alone (right model; no layers yet).
- Colours of the flat skin at the place of each JP layer: back #413B2C, belly #DAD6A9, pattern #48251C, mouth #AB647C, eyes #D3A80E, teeth #D7C4A8, open frill #DFC9BB.

### 6.3 JWD set

| Rows | Listed | Real state | Class |
| --- | --- | --- | --- |
| 15 layers, first body | Missing | Flat skins `showcase/jwd/dilophosaurus_adult_JWD.png` (216,634 texels, 100 %, `adb407f1e2`) and `..._JWD_frillopen.png` (299,034, 97 %, `9233fde6e4`), Mazeekeen, 2023 | AGENT MAKES (cut). The layer names are the JP list; the artist or the lead confirms the split |
| 15 layers, second gender | Missing | Nothing. The files name no gender | Lead question: one body for both as JPTG, or an artist draws the second |

## 7. Triceratops, model `triceratops.geo.json`

### 7.1 Nublar set and horns in the mod

| Layer | Female texels, hash | Male texels, hash | Same bytes | Stray texels F / M |
| --- | --- | --- | --- | --- |
| base | 243120 `be55bf1229` | 248720 `9deeb5189a` | no | 0 / 6528 |
| belly | 158032 `aaa5353de3` | - | no | 12688 / - |
| brown | - | 64912 `df1c96dd6d` | no | - / 6144 |
| darkercolor | - | 57136 `7df548708c` | no | - / 6144 |
| eyelids | 52 `8cb6f3883f` | 6196 `c514f4f3a4` | no | 0 / 6144 |
| eyes | 52 `39b11ed798` | 6196 `f6898dcdce` | no | 0 / 6144 |
| eyesockets | - | 6304 `0f56646a84` | no | - / 6144 |
| head | - | 18720 `7b98232f7f` | no | - / 6144 |
| horn1 | 7816 `64b6d971c5` | 7816 `64b6d971c5` | **yes** | 0 / 0 |
| horn1_black | 7848 `eff39b5e6a` | 7848 `eff39b5e6a` | **yes** | 0 / 0 |
| horn1_grey | 7816 `806ddd6c48` | 7816 `806ddd6c48` | **yes** | 0 / 0 |
| horn2 | 8168 `353d6e2a9f` | 8168 `353d6e2a9f` | **yes** | 768 / 768 |
| horn2_black | 7464 `a47930489f` | 7464 `a47930489f` | **yes** | 0 / 0 |
| horn2_grey | 8168 `bc08acd4e1` | 8168 `bc08acd4e1` | **yes** | 768 / 768 |
| horn3 | 7912 `1563f0da69` | 7912 `1563f0da69` | **yes** | 320 / 320 |
| horn3_black | 7656 `303516f041` | 7656 `303516f041` | **yes** | 0 / 0 |
| horn3_grey | 7912 `cb177c27bf` | 7912 `cb177c27bf` | **yes** | 320 / 320 |
| horn4 | 7912 `6d19abb2dd` | 7912 `6d19abb2dd` | **yes** | 832 / 832 |
| horn4_black | 7144 `35fd165a3e` | 7144 `35fd165a3e` | **yes** | 0 / 0 |
| horn4_grey | 7912 `78c4710a23` | 7912 `78c4710a23` | **yes** | 832 / 832 |
| midtone | - | 159728 `022bda3bd0` | no | - / 6160 |
| mouth | 3000 `cf2c4311db` | 8832 `b5ba9a7b96` | no | 0 / 6144 |
| nostrils | 10 `14f2454acd` | 6154 `e7d3bb4f0e` | no | 0 / 6144 |
| osteoderms | 4000 `7cc62f7195` | - | no | 0 / - |
| pattern | - | 36992 `012f36b7c2` | no | - / 6144 |
| spots | - | 19408 `3e24bc9232` | no | - / 6144 |
| toes | 192 `256d7f5be1` | 6336 `5461a58a14` | no | 0 / 6144 |
| triceratops | 254816 `539eeb283c` | 254816 `539eeb283c` | **yes** | 6544 / 6544 |

- 21 rows Done: right, all in the mod.
- **Female eye sockets (listed Missing): no gap.** The stacked female layers with a `v1` horn differ from the artist's four female pictures by 64 texels, on `frillSpikeSheetRight2` only. Class: no art needed.
- The Nublar male layers carry one stray block of 6,144 texels off the UVs in 12 files. It draws nothing.

### 7.2 Sorna set (JP3)

Female, `_skins/jp3_female/` (13 rows, listed Ready to import):

| File | Texels | On its model | Other gender | In the mod | Verdict |
| --- | --- | --- | --- | --- | --- |
| 1_base.png `355e9be7eb` | 239472 | 100 % | own | no | IMPORT NOW |
| 2_belly.png `533f16cbb5` | 63840 | 100 % | own | no | IMPORT NOW |
| 3_midtone.png `cf78ec00e7` | 77536 | 100 % | own | no | IMPORT NOW |
| 4_dark-green.png `b2348b624b` | 69760 | 100 % | own | no | IMPORT NOW |
| 5_purple.png `12de2ffcc1` | 9344 | 100 % | own | no | IMPORT NOW |
| 6_feet.png `a3bbcf6c79` | 14816 | 100 % | own | no | IMPORT NOW |
| 7_toes.png `90d3c1cf4e` | 192 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 8_mouth.png `4ea2946c77` | 2688 | 100 % | own | no | IMPORT NOW |
| 9_snout.png `82eec1630e` | 2368 | 100 % | own | no | IMPORT NOW |
| 10_eye-sockets.png `707e7ba082` | 160 | 100 % | own | no | IMPORT NOW |
| 11_nostrils.png `14f2454acd` | 10 | 100 % | **byte copy** | female/nostrils.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 12_eyes.png `8a314b622a` | 52 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 13_eyeyelids.png `8361aec005` | 52 | 100 % | own | no | IMPORT NOW |

Male, `_skins/jp3_male/` (listed: 10 Ready to import, toes and eyes Shared):

| File | Texels | On its model | Other gender | In the mod | Verdict |
| --- | --- | --- | --- | --- | --- |
| 1_base.png `4eddce79bc` | 239520 | 100 % | own | no | IMPORT NOW |
| 2_belly.png `8cd2e5c9d9` | 63776 | 100 % | own | no | IMPORT NOW |
| 3_mid-tone.png `1771780ba7` | 80480 | 100 % | own | no | IMPORT NOW |
| 4_dark-green.png `9c756d6ebd` | 69904 | 100 % | own | no | IMPORT NOW |
| 5_feet.png `c8ce12eac5` | 12432 | 100 % | own | no | IMPORT NOW |
| 6_white.png `3e20e1e46d` | 29312 | 100 % | own | no | IMPORT NOW |
| 7_osteoderms.png `19ac25c34d` | 4608 | 100 % | own | no | IMPORT NOW |
| 8_mouth.png `7967204893` | 2688 | 100 % | own | no | IMPORT NOW |
| 9_nostrils.png `14f2454acd` | 10 | 100 % | **byte copy** | female/nostrils.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 10_toes.png `90d3c1cf4e` | 192 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 11_eyes.png `8a314b622a` | 52 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 12_eyelids.png `4c237036db` | 52 | 100 % | own | no | IMPORT NOW |

- **Female osteoderms and male eye sockets (listed Missing): no gaps.** Stacked with a `v1` horn, both sexes give the artist's pictures exactly (0 texels, all 4 horn sets).
- **List error:** the male nostrils are listed "Ready to import" but are a byte copy of the female's. They belong with the shared rows.
- File name typo: `13_eyeyelids`.

### 7.3 Horns: all files

Folder `triceratops/textures/_skins/horns/`. 28 files, all fit (89 to 100 %).

| Files | Texels | In the mod | Class |
| --- | --- | --- | --- |
| `Brown/Trike_Brown_Horn1..4_v1` | 7,816 / 8,168 / 7,912 / 7,912 | `horn1..4.png`, F and M | done |
| `Grey/Trike_Grey_Horn1..4_v1` | the same | `horn1..4_grey.png`, F and M | done |
| `Black/Trike_Black_Horn1..4_v1` | 7,848 / 7,464 / 7,656 / 7,144 | `horn1..4_black.png`, F and M | done |
| `Brown`, `Grey`, `Black`, `Horn1..4_v2` (12) | each `v1` + 768 | no | IMPORT NOW, for the Nublar male |
| `Black/Yellow/Trike_Black_Horn1..4_Yellow` (4) | 1,648 each | no | IMPORT NOW |
| `_skins/v2/horns/...` (28) | - | no | OTHER PACKAGE (V2 model) |

- **Two meanings of "v2".** `_v2.png` at the end of a file name = horn colour also on `frillCheekLeft` and `frillCheekRight`. The folder `_skins/v2/` = skins for the V2 model.
- `Horn1` paints set 2, `Horn2` set 3, `Horn3` set 1, `Horn4` set 4: confirmed.
- **Which file ships (Q22):** Nublar male `v2`; Nublar female and both Sorna sexes `v1`. Checked on all 24 showcase pictures.
- **Yellow:** the overlay lies fully on painted horn texels (checked against Black `v2` and Brown `v1`). Black `v2` + Yellow gives the artist's four black male pictures exactly. It paints the top and middle of its own horn set **and the nose horn**, so "tips only" (D954) is not fully right: the nose horn turns yellow too.
- The 12 horn files in the mod are byte copies in the female and the male folder. The acceptance line on byte copies needs one shared path for them, or the `shared_by_genders` mark.

## 8. Brachiosaurus and Gallimimus

### 8.1 Brachiosaurus, Nublar set, model `brachiosaurus.geo.json`

| Layer | Female texels, hash | Male texels, hash | Same bytes | Stray texels F / M |
| --- | --- | --- | --- | --- |
| back | 164128 `3fa95ef695` | 145920 `1622f60ac7` | no | 3760 / 1888 |
| base | 399360 `a5ed34ea7d` | 397952 `6620257ffc` | no | 5372 / 5354 |
| belly | 262112 `336bc6d122` | 260400 `bfc1b1687f` | no | 14892 / 9642 |
| blue | - | 864 `196eb66549` | no | - / 22 |
| brachiosaurus | 413333 `3fbab9499d` | 406309 `776756aa70` | no | 19243 / 12073 |
| eyes | 45 `f6e99f5f19` | 60 `0b1a6c8d1a` | no | 3 / 3 |
| mouth | 902 `68cb4d3d3a` | 902 `68cb4d3d3a` | **yes** | 28 / 28 |
| nostrils | 12 `396a99ade9` | 12 `19babe5734` | no | 0 / 0 |
| toes | 192 `185205ffff` | 192 `185205ffff` | **yes** | 0 / 0 |

- **List error: the JW male set is in the mod already** (F1.5b, 018e0167). The 6 rows "Ready to import" (base, belly, back, blue, eyes, nostrils) are byte-equal to `_skins/jw_male/`. The line "the mod male folder is a copy of the female folder" is out of date. Class: done.
- Male mouth and toes: byte copies of the female's, in the mod. ARTIST CONFIRMS.
- Stacked, both sets give the artist's pictures exactly.

### 8.2 Brachiosaurus, Sorna set (JP3), model `brachiosaurus_adult_JP3`

Female (listed Ready to import):

| File | Texels | On its model | Other gender | In the mod | Verdict |
| --- | --- | --- | --- | --- | --- |
| 1_base.png `dfb53829df` | 429296 | 99 % | own | no | IMPORT NOW |
| 2_red.png `7248a1bcff` | 17216 | 87 % | own | no | IMPORT NOW |
| 3_belly.png `71aa96d03d` | 103472 | 92 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 4_stripes.png `9be85796fd` | 147296 | 91 % | own | no | IMPORT NOW |
| 5_eyes.png `445a79065c` | 60 | 93 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 6_mouth.png `488e764082` | 1219 | 98 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 7_nostrils.png `1c2245210e` | 12 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 8_toes.png `761054d59d` | 192 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |

Male (listed: base, red, stripes Ready to import; the rest Shared):

| File | Texels | On its model | Other gender | In the mod | Verdict |
| --- | --- | --- | --- | --- | --- |
| 1_base.png `65e7c46da0` | 429264 | 99 % | own | no | IMPORT NOW |
| 2_red.png `7f4784ea07` | 18064 | 78 % | own | no | IMPORT NOW |
| 3_belly.png `71aa96d03d` | 103472 | 92 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 4_stripes.png `d24b76dfc0` | 149120 | 91 % | own | no | IMPORT NOW |
| 5_eyes.png `445a79065c` | 60 | 93 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 6_mouth.png `488e764082` | 1219 | 98 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 7_nostrils.png `1c2245210e` | 12 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |
| 8_toes.png `761054d59d` | 192 | 100 % | **byte copy** | no | IMPORT NOW, ARTIST CONFIRMS shared |

- **JP3 female and male "back" (listed Missing): probably no gap, not proven.** The 8 layers cover the whole model. The stacked layers do not give the showcase picture: nearly every texel differs by one even shift (about +9 red, +10 green, -4 blue). The V2 refit that the lead approved used the same 8 layers and no back. Class: ARTIST CONFIRMS (one yes or no).
- **D809 rows (4, listed Missing):** AGENT MAKES. The texel maps exist (section 3).

### 8.3 Gallimimus JP set, model `gallimimus.geo.json`

| Layer | Female texels, hash | Male texels, hash | Same bytes | Stray texels F / M |
| --- | --- | --- | --- | --- |
| base | 81568 `9cff6b83a9` | 81568 `f9bec55a0e` | no | 0 / 0 |
| belly | 51848 `97840b2506` | 52712 `839b7b4e33` | no | 64 / 64 |
| body-darkness | 26480 `743c794bba` | 26480 `743c794bba` | **yes** | 0 / 0 |
| body-stripes | 2992 `005261f7cf` | 2992 `d372c7ae57` | no | 0 / 0 |
| brown | 22880 `e5d421eac7` | 22880 `e5d421eac7` | **yes** | 256 / 256 |
| claws | 156 `49689d463e` | 156 `49689d463e` | **yes** | 0 / 0 |
| eyelids | 32 `d0c3fa1e41` | 32 `eabda9b2a9` | no | 0 / 0 |
| eyes | 32 `3943bea210` | 32 `3943bea210` | **yes** | 0 / 0 |
| gallimimus | 82048 `94ac5a3796` | 82048 `94ac5a3796` | **yes** | 320 / 320 |
| green | - | 12176 `1dedb02655` | no | - / 0 |
| mouth | 378 `905fc13a66` | 378 `905fc13a66` | **yes** | 0 / 0 |
| nostrils | 8 `ef35805d65` | 8 `ef35805d65` | **yes** | 0 / 0 |
| pattern | - | 18288 `2c53433a21` | no | - / 256 |
| peach | 1744 `d6ccfcf992` | 1744 `d6ccfcf992` | **yes** | 0 / 0 |
| speckle | - | 58160 `05737baa21` | no | - / 0 |
| tail | - | 4144 `662be6547f` | no | - / 0 |
| tail-darkness | 4480 `af14be54f4` | 4480 `af14be54f4` | **yes** | 0 / 0 |
| tail-stripes | 4784 `4e1ca6a80c` | 4784 `4e1ca6a80c` | **yes** | 0 / 0 |

- 21 rows Done: right. Male claws, mouth, nostrils, eyes: byte copies. ARTIST CONFIRMS.
- Unused in the male folder: `body-darkness`, `brown`, `peach`, `tail-darkness`, `tail-stripes`.

### 8.4 Gallimimus JW set

"Other gender" here also counts a copy of the JP set's file.

Female (listed: mouth, nostrils, eyes Shared; the rest Ready to import):

| File | Texels | On its model | Other gender | In the mod | Verdict |
| --- | --- | --- | --- | --- | --- |
| 1_base.png `c50004998a` | 81632 | 100 % | own | no | IMPORT NOW |
| 2_darker-color.png `d62cc6e112` | 33616 | 100 % | own | no | IMPORT NOW |
| 3_belly.png `d49fa909df` | 51848 | 100 % | own | no | IMPORT NOW |
| 4_stripes.png `24d9dcbaa7` | 12704 | 100 % | own | no | IMPORT NOW |
| 5_claws.png `480dd6e11b` | 156 | 100 % | own | no | IMPORT NOW |
| 6_mouth.png `905fc13a66` | 378 | 100 % | **byte copy** | female/mouth.png, male/mouth.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 6_nostrils.png `ef35805d65` | 8 | 100 % | **byte copy** | female/nostrils.png, male/nostrils.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 7_eyes.png `3943bea210` | 32 | 100 % | **byte copy** | female/eyes.png, male/eyes.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 8_eyelids.png `cc1d3c2f1b` | 32 | 100 % | own | no | IMPORT NOW |

Male (listed: claws, nostrils, mouth, eyes Shared; the rest Ready to import):

| File | Texels | On its model | Other gender | In the mod | Verdict |
| --- | --- | --- | --- | --- | --- |
| 1_base.png `2410122dfd` | 81568 | 100 % | own | no | IMPORT NOW |
| 2_lighter-color.png `f5d6b9ce39` | 16800 | 100 % | own | no | IMPORT NOW |
| 3_head-light.png `0a0c6456c0` | 736 | 100 % | own | no | IMPORT NOW |
| 4_body-spots.png `4f50f95c6a` | 15952 | 100 % | own | no | IMPORT NOW |
| 5_white.png `6c7334a505` | 52792 | 100 % | own | no | IMPORT NOW |
| 6_leg-spots.png `51caca407e` | 3216 | 100 % | own | no | IMPORT NOW |
| 7_claws.png `49689d463e` | 156 | 100 % | **byte copy** | female/claws.png, male/claws.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 8_nostrils.png `ef35805d65` | 8 | 100 % | **byte copy** | female/nostrils.png, male/nostrils.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 9_mouth.png `905fc13a66` | 378 | 100 % | **byte copy** | female/mouth.png, male/mouth.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 10_eyes.png `3943bea210` | 32 | 100 % | **byte copy** | female/eyes.png, male/eyes.png | IMPORT NOW, ARTIST CONFIRMS shared |
| 11_eyelids.png `42be2057f4` | 32 | 100 % | own | no | IMPORT NOW |

- **Male belly (listed Missing): no gap.** `5_white.png` is the belly: it covers 51,784 of the female belly's 51,848 texels. Stacked, the set gives the artist's picture exactly. Give `white` the belly role in the layer table.

## 9. Eyelids, eyeshine and glow masks

**Glow masks that exist:** none for any dinosaur, in REPO or in the mod.

| Mask | From the eyes layer? | Class |
| --- | --- | --- |
| Eyeshine: T. rex F and M | Yes. 50 texels each: 36 iris, 12 black, 2 white | Code, at species load |
| Eyeshine: Velociraptor Nublar F and M | Yes. 106 and 42 texels. The pupil is not pure black: (0, 0, 4) and (7, 2, 2) | Code. Test for "near black" |
| Eyeshine: Velociraptor Sorna | After the JP3 eyes are cut. Other UV place than the Nublar eyes | Code |
| Eyeshine: Dilophosaurus | Yes. 50 texels: 40 iris, 8 black, 2 white. JPTG and JWD eyes lie at the same place | Code |
| Bioluminescence, 6 rows | No. The eyes layer does not hold body patterns | **OTHER PACKAGE: F2.20**, as the list says. It does not block F2.4 |

- `tools/concept-render/eyeshine_mockup.py` (committed) draws the approved T. rex look.
- A white highlight is not always pure white: the female raptor's is (229, 229, 229).
- **Contradiction:** "One glow mask per species serves all its skin sets" and "the mask comes from the species and the gender" fail for the raptor and the Brachiosaurus, which draw two UV layouts. Proposal: one mask per model and gender.

**Eyelids**
- In every artist set with a lid that fits its model, the lid covers exactly the texels of the eyes layer: Triceratops 4 sets, Gallimimus JP, Big Eatie, old Sorna F and M. So a lid can be made by code: the shape of the eyes layer, filled with the skin's own colour beside the eye.
- That covers the T. rex (2 rows) and the raptor (Nublar and Sorna, F and M).
- **Rows the list lacks:** eyelids for the Dilophosaurus (JP, JPTG, JWD) and the Brachiosaurus (Nublar, Sorna). No file exists. The same code makes them.

## 10. Errors in the Art list

| Row | Says | Is |
| --- | --- | --- |
| Raptor Sorna set, 17 layers | Ready to import | Fits only the old model. Agent cuts it from the flat skin |
| Raptor Sorna female claws, mouth | Missing | In "small details" and in the flat skin |
| Raptor Nublar eyelids, F and M | Done / Shared | Off the UVs, never drawn |
| Raptor JP3 model | 28 clips | 32 clips |
| Dilophosaurus JPTG, 11 layers | Ready to import | Fits only the old model. Agent cuts it from the flat skin |
| Dilophosaurus JPTG nostrils | Missing | In the flat skin |
| Dilophosaurus JWD, first body | Missing, previews only | Full flat skins on the mod's model |
| Triceratops Nublar F eye sockets, Sorna F osteoderms, Sorna M eye sockets | Missing | No gap |
| Triceratops Sorna M nostrils | Ready to import | Byte copy: shared |
| Brachiosaurus JW male, 6 layers | Ready to import | In the mod |
| Brachiosaurus JP3 model | 24 clips | 23 clips |
| Gallimimus JW M belly | Missing | It is `white` |
| Q5, Q22 | Open | Q22 answered; Q5 answered but for the T. rex eyelids (code) and the JP3 Brachiosaurus back |
| D809 raptor rows | Agent makes it | True, but three tries failed |
| No row | - | The V2 models and their skins; eyelids for Dilophosaurus and Brachiosaurus |

## 11. Acceptance lines that today's art fails

- **"No stray texels for each shipped overlay."** Many Done layers have texels off the UVs (last column of the mod tables): the Triceratops male block of 6,144, female belly 12,688, Brachiosaurus belly 14,892 and 9,642, Dilophosaurus frills 5,876. They draw nothing. Cheapest fix: clear them by code at import. No picture changes.
- **"No layer file is a byte copy of the other gender's file."** Fails for the shared rows, the 12 horn files and the whole male Dilophosaurus.
- **"Each Beta skin set renders for both genders with every layer."** Waits on the male Dilophosaurus JP skin, the arm quills and the answer on JWD.

## 12. What waits for the artist

**To draw** (each checked against REPO, the old folders and the 1.12 repo)
1. **Dilophosaurus, male JP skin** on today's model: base, back, belly, pattern, red, white outline, frill, frill green, frill white, frill red, eyes, claws. The old male set shows the colours.
2. **Velociraptor, arm quills:** paint for four flat quill cubes (`quills14` to `quills17`, upper arms and forearms), for the Nublar and the Sorna male.
3. **Only if the lead wants two JWD looks:** the second gender of the Dilophosaurus JWD skin.

**Nothing to model.** Every cube exists.

**To confirm, no drawing**
- One file for both sexes: T. rex teeth, nostrils; Dilophosaurus mouth, teeth, nostrils; Triceratops Sorna toes, eyes, nostrils; Brachiosaurus mouth, toes (Nublar) and belly, eyes, mouth, nostrils, toes (Sorna); Gallimimus claws, mouth, nostrils, eyes.
- The Sorna Brachiosaurus has no back layer: right?
- The D809 fits, when they are made.

## 13. Questions for the lead

1. Dilophosaurus JWD: one body for both sexes, as JPTG, or two?
2. V2 Brachiosaurus and Triceratops models (with your approved skins): when do they come into the game? They have no clips. D809 fits made for today's models are lost when V2 replaces them.
3. Raptor skins on the other raptor model: one more try with the face-by-face method, or drop these 4 rows from Beta?

## 14. Not checked

- Nothing was drawn in the game, and no new picture was made. A fit above 90 % says that the paint lies on the UVs, not that each stripe sits on the right cube.
- The clips were counted, not played. No Blockbench export was run (its MCP server was off).
- The 2026-12-10 maps were applied in memory and counted, not looked at.
- UV masks were rounded to whole texels, so small stray counts on the raptor can be rounding.
- PSD files (`working/`) were not opened. Q4 (are shared files right for both sexes) is the artist's.
