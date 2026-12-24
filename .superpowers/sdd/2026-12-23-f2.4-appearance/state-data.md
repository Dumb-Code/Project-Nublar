# F2.4 "Appearance": state of the DATA behind the look (2026-12-23)

Code = worktree f2.4, d120d628. Java paths are under `common/src/main/java/net/dumbcode/projectnublar/`; `AD/` = `api/dinosaur/`. Plan = main checkout, m1/fossil-to-egg. Comments in the code that say "F2.2 draws / fills" mean today's F2.4 (old numbering).

## 0. Short answers to the questions asked
- **Horn gene:** the scope text is out of date. F1.5b built `hornSet` and `hornColour` as saved look choices (`AD/LookChoices.java`, `AD/HornLook.java:18-27`), picked in the Edit tab at 75 % DNA (D571, `EditRules.isOpen`), one edit slot each (D576, `DinoData.java:535-558`). Only yellow tips have no gene.
- **Horn set and colour of an unedited clone:** answered, but only as a technical default. D921: "its own, as today". F1.5b line (backlog 2256): "Below that the look is rolled". Code: `HornLook.set/colour` derive both evenly from the animal's UUID (4 sets, 3 colours). D290 calls the random look an interim "until the genes exist" and asks for heredity. D571, D572 and D576 do not answer it. D954 answers yellow tips only (1 in 10). The lead never confirmed even odds; the scope line and the feature-spec question still read "value open".
- **Horns are not in the genome when not picked.** `LookChoices` stays empty, so F2.22 has nothing to inherit. F2.4 must save the rolled horns at hatch.
- **Drive DNA shares:** biome group share yes (`DriveData.biomeShare`, `AD/DriveData.java:439`; saved `biomes`, `SpeciesTally.biomeHundredths`). Exact biome no, nowhere: `DNAData` (key `biomeGroup`), `AmberOrigin` (depth_band, biome_group), `FossilItem.create(.., BiomeGroup)` and the ore block states hold only the group.
- **Pigment:** nothing exists except `AD/Morph.java` (NONE, ALBINO, MELANISTIC), its roll and its trace word. A rolled morph is not drawn at all today: it only skips the palette roll (`CloneRoll.java:171-183`), so an "albino" has the painted skin.

## 1. Scope lines

### Skin sets as data
| Line | State | Evidence, mechanism, files | Effort |
| --- | --- | --- | --- |
| `SpeciesData.variants` (id, biome group, texture set) | Partly. Record, codec, max 16, ≤ 64 chars (id ≤ 32 bytes) exist; all six species files have no `variants` key | `AD/SpeciesData.java:782-908`. The model has one `biome_group` per entry; the table needs several (fault F2) | xhigh (save, sync) |
| Overrides (D795, BD-30 C) | Missing. No `overrides` key; `unknownKeys` fails the whole file on it | `AD/SpeciesValidation.java:132-189`, `NESTED_CODECS` `AD/SpeciesData.java:155`. Use: detach the block in `SpeciesReloadListener.decode` (`data/SpeciesReloadListener.java:421`) before `unknownKeys`, then reuse the block codecs and `SpeciesValidation` ranges on the merged record. `BodyProfile.of` (class + own values) is the model for "species value, else override" | xhigh |
| Broken entry dropped alone (BD-35 G100e) | Missing. A bad entry fails `Variant.CODEC.sizeLimitedListOf`, so the file goes to the built-in one | Same detach step: decode each entry alone. A repeated id is not checked at all today | high |
| Animal with a dropped id keeps the id, uses base set | Id is kept (`Phenotype.variant` is a free text ≤ 64). Nothing resolves an unknown id; colours are read under the unknown id and give UNSET | Add one resolver `SkinSets.resolve(species, genome)`, used by server and client | high |
| Profile follows the skin set | Missing. See reader list below | `CloneRoll.heightRange(species, genome)` is the prepared hook (`AD/CloneRoll.java:311`) | xhigh |
| Join projection carries per variant height and speeds | Missing. `SpeciesProjection` has 11 fields; `StreamCodec.composite` ends at 12 in 26.2 (member list checked) | One slot is left. Put variants in one list record; group eyeshine and other new client look values into the same record, or nest. Bounds: `MAX_VARIANTS` 16 and `MAX_VARIANT_BYTES` 32 exist. 16 variants of about 130 bytes = about 2 KiB on top of 10,182 (`SpeciesProjectionBudgetTest:67`); `ofSnapshot` already chunks, max 16 chunks. The "6 chunks" note must be computed again | xhigh |
| Layer list per set and gender | Missing for any set but the own one: `SpeciesLayers.of` returns an empty list for another variant (`AD/SpeciesLayers.java:183-192`) | Colour layers of a set: its `look.palettes` entries (already synced as `projection.layers`). Detail layers: those of the model that the set draws. Draw order ("below") exists only in the Java table; it needs a data key | high |
| Server layer table (D877) | Done for the own sets, both sexes, all six species | `AD/SpeciesLayers.java:54-164`; the client lists use it (`entity/dinosaur/DinoLayerLists.java`) | - |
| `LayerTint.drawn` | Done without the last step. Signature `drawn(colour, Palette.Layer, source)`: colour, saturation, tint strength. No morph, no condition | `AD/LayerTint.java:180`. The bake cannot call it (it gives one colour per layer, not a texel); it must call `pack` and `apply`, as audit 399 says | high |
| A layer with no colour draws painted | Done | `LayerTint.NONE`; `RecolourCache` | - |

**Who reads the overridable values from the species today** (each must read the skin set's profile):
- Base height and range: `CloneRoll.java:311-317`, `GrowthPass.java:283-285` and `540-554`. Keep `baseHeight()` as the species' own height: `ratioOf` and mass need it (BD-30: size ratio ÷ species base). Change only `State.adultHeight`, and add the resolved profile to its cache key (today: record and factors).
- Acceleration, wade share, waterline: all go through `BodyMass.profile(animal)` (`BodyMass.java:49`; readers `SwimEffort:193`, `SwimTravel:87,238`, `WaterNodes:123`, `ReverseMove:371`). One change covers them. Mass is not overridable; it follows the ratio.
- Walk and run speed: `GenomeEffects.applyGrowingStats:211`, `Dinosaur.runModifier:2229`.
- Turn rate: `Dinosaur.maxTurnDegrees:2172`, server from the record and client from the projection. So the projection needs the variant's turn rate too; the scope says only "height and speeds". A mismatch shows as body yaw jitter.
- Step height, knockback, box, parts, culling and jump room follow the size (`GrowthPass.commit:383-393`, synced `SIZE_RATIO`). No change needed. `twoBlockJump` is not overridable.
- Client size: `SIZE_RATIO` is synced, so a living animal needs no variant height on the client. Only the Edit preview does: it has no ratio and uses the size gene alone (`Dinosaur.scaleFactor:716`).
- `getSpeciesData()` caches by generation (`Dinosaur.java:1491`). Give the profile the same cache plus the variant id. A genome change already reruns `GenomeEffects.apply`, because `EffectStamp` holds the genome.
- Boxes and model bounds are constants per entity class (`correctedBaseBox`, `modelBounds`, `adultScaleOffset`). A set with another model (Velociraptor Sorna, Brachiosaurus Sorna) needs them per model. That is geometry, not a D795 override.

### Biome group to skin set, Velociraptor looks
| Line | State | Evidence |
| --- | --- | --- |
| Largest share wins, tie = base, no biome = not counted | Built in F1.5, with faults F1 to F3 | `EditRules.biomeVariant:297`; Begin writes it into the genome: `NamedVariants.printedGenome:218`, `withBiomeVariant:236`. Syringe and remains DNA has no group, so it does not count |
| Shown in the Phenotype list and preview | Done | `VariantPicks.shownVariant:63` |
| Drive records hatched variants (D304, D811) | Done | `HatchTally.recordHatch:48` counts `modelVariant()`; saved `hatched_looks`. The info card's "Variants" row does not exist yet (no match in `InfoCard.java`) |
| Male Sorna clone rolls quills | Missing | The sex is rolled at hatch (`CloneRoll.java:160`), so the quill roll must follow it there and set `Phenotype.variant`. Data: a variant needs `sexes` and a "male rolls" list. The hatch count then reads the final id, because the ledger reads the baby's genome (`PlacedEggEntity.java:473`) |

### Horns, sizes, colours
| Line | State | Work |
| --- | --- | --- |
| Exactly one set, one colour | Done | `client/CommonClientClass.java:66-80`, `HornLookGameTests`, `F15bTriceratopsHornsClientGameTest` |
| Rolled horns saved at hatch | Missing | Save rolled set, colour and tips in the rolled values; the pick lies over them; the UUID stays the fallback for a spawn egg or an older animal. To keep looks, roll by the same UUID function (the baby id is fixed before the roll, `EggHatch.babyId`) |
| Yellow tips (D954) | Missing. The four source files exist in ProjectNublar-Assets, `assets/dinosaurs/triceratops/textures/_skins/horns/Black/Yellow/`, and a second set in `_skins/v2/horns/Black/Yellow/` | New `LookChoice`, field in `LookChoices`, list in `BaseSpecies.LookLists`, `editCount`, check in `EditRules`, 4 layers. Chance needs a key. Slot and DNA share: section 5 |
| Size roll with gender weights, saved factor | Done, as `CloneVariation.sizeFactor` (saved `variation.sizeFactor`); the plan name `SizeRollFactor` does not exist in code | `CloneRoll.java:161-165`, `HeightRange.hold`, clamp again in `MassRules.adultHeight:57` |
| Female Dilophosaurus larger | Mechanism done, value missing: no species file has `gender_size_weights` ("the sources give no numbers") | Question Q1 |
| `base_height_blocks` | From F2.1: Triceratops 3.0, Brachiosaurus 12.43 (the scope says 12.5), Gallimimus 3.3 (hitbox 2.6), Tyrannosaurus 4.0 (3.78 to 6.0), Dilophosaurus 3.01, Velociraptor 2.1. Use the files |
| `colors.min_difference` 3.5 | Done in F1.5b on the drawn colour | `config/ColourConfig.java:64`, `ColourSolve`, `ShadeNudge`, `HatchColours`, `ApplyColours`. Open: other skin sets (F5) and pigment (contradiction C4) |
| `colours_edited` | Missing. Not derivable for good: the player's colours and the rolled ones are apart today, but `toBredYoung` keeps the mother's `layerColours` | Put it in `CloneVariation`: set at hatch as "LAB origin and `genome.layerColours()` not empty". Then `toBredYoung` clears it, `storedGenome` clears it and a wish that carries it is refused (`EditVerdict.ROLLED_VALUE`), with no new code. The Edit preview must count as edited |

### Pigment genes (D936 to D953)
All missing. Proposed data (vanilla model: `Panda` main and hidden gene, `Panda.java:564-592` `setGeneFromParents`, `736` `getVariantFromGenes`: two equal recessive copies show):
- `PigmentGenes`: 4 genes × 2 copies, an enum per gene. A new part of `DinoData.EditFields` (key `pigment`), because eggs and bred young carry it. `CloneVariation` cannot hold it: `toBredYoung` empties that record.
- `PigmentLook` in `CloneVariation` (rolled, never inherited): `strength`, `patchSeed`, `piebaldPatches`, `piebaldCoverage`, `abundantGrowth`, `vitiligo` (none, or start tick, spots, spread ticks, stop point), `chimera` (none, or second colours, eye colour, split kind, angle).
- The player's pick: `Phenotype.pigment`, one condition. The server turns it into two copies at hatch. The other three genes still roll.
- `PigmentPull`: five shares (white, dark, red, pale, shifts) on the egg's genome. The roll runs at hatch, where no drive is in reach, so Begin must stamp them in `SequencerEditState.runStart:53` (also on its `chosen == stored` path). Not in `printedGenome`: the client calls that too.
- Time: `GrowthClock.now(level)` works on both sides, so the client can compute the spread from a start tick with no further sync.
- Codec room: `CloneVariation` has 7 of 16 fields, `EditFields` 6, `DNAData` 13. A chimera's second set adds at most 96 colours (about 10 KiB); real sets have at most 12.

| Line | Files | Effort |
| --- | --- | --- |
| Copies, shown condition, rarer one shows | new `PigmentGenes`, `DinoData` | xhigh (save) |
| Remove `Morph`, `rollMorph`, `editing.morph_chance` | `CloneRoll`, `CloneVariation`, `EditGates` (19 parts), `EditingConfig`, `HatchTrace:96`, `PreviewSubject:176`, 18 files that make a `CloneVariation`, 18 test files that name morph, `config-reference.md:145`. An unknown saved `morph` key is ignored by the codec | medium |
| Palette roll for every clone | `CloneRoll.java:171-183`: drop the "morph replaces the roll" branch | high |
| Conditions in the drawn colour, detail layers too | Detail layers have no palette entry, so no median and no painted colour on the server or in the projection. `pack` with no median moves the hue only. Use a per-colour function `PigmentTint.apply(rgb, conditions, strength, role)` after `LayerTint.apply`: per texel in the bake, on one colour in `drawn`. It needs no median. The target colours per condition and layer role are given nowhere | high |
| Hatch roll | One draw per gene over its conditions. The 14 show chances sum to 5.06 %, so "about 1 in 20" holds; the carrier chances sum to 73.5 % | high |
| Biome pull, exact biome | `DNAData`, `AmberOrigin`, `FossilItemFunction`, `AmberItemFunction` (both need `LootContextParams.ORIGIN`), `ProcessorInput.fossilSample:51`, `AmberItem.rollSample`, `DNAData.combineDNA`, `SpeciesTally`, `DriveData` (save and stream codec, bound the count). A biome id cannot be a block state. Read it at mining, and keep it only when `BiomeGroup.of(biome)` equals the block's group, so a moved ore falls back to its group | xhigh |
| Donors | `CloneRoll.donorShare` ignores the variant. Needed: rabbit (any), axolotl `lucy`, cat `minecraft:all_black` and/or `minecraft:black`, parrot `blue`, horse (any), cat `minecraft:calico`. All ids exist (`AnimalVariants`, gene data) | high |
| Chimera at every hatch | `CloneRoll.roll` serves lab and nest (`EggHatch:54`, `Dinosaur.java:2860`) | high |
| Vitiligo | `Dinosaur.afterGrowthPass` runs in passes; roll once per growth-clock day. **No stress value exists in code**; it comes with F2.12 | high |
| Sequencer Pigment row, slot, unlock | `Phenotype`, `EditRules`, `editCount`, `ChoiceList`, `SpeciesTally` (unlocked conditions), `TesterDrive` | high |
| Samples list copies | No dinosaur sample exists: `SyringeItem.isVanillaMob` refuses the mod's animals; `DnaSource.EGG` has no user. Entry point only | medium |
| Debug Stick, hatch trace | `HatchTrace.line` is ready to extend. The Debug Stick prints one genome line, the risk behaviour (`item/DebugStick.java:146`); add the pigment lines beside it | medium |

**Config keys that D936 to D954 imply** (the scope table lists none). Server, tuned in playtest:

| Key | Default |
| --- | --- |
| `pigment.common.show_chance`, `.carrier_chance` | 0.01, 0.125 |
| `pigment.uncommon.show_chance`, `.carrier_chance` | 0.00303 (1 in 330), 0.05 |
| `pigment.rare.show_chance`, `.carrier_chance` | 0.00125, 0.025 |
| `pigment.very_rare.show_chance`, `.carrier_chance` | 0.001, 0.01 |
| `pigment.biome_pull` | 0.5 |
| `pigment.strength_min`, `_max` | 0.6, 1.0 |
| `pigment.piebald_patches_min`, `_max` | 1, 8 |
| `pigment.piebald_coverage_min`, `_max` | 0.10, 0.80 |
| `pigment.abundant_growth_min`, `_max` | 0.2, 1.0 |
| `pigment.vitiligo_adult_chance`, `_stress_factor` | 0.02, 2.0 |
| `pigment.vitiligo_spots_min`, `_max` | 5, 20 |
| `pigment.vitiligo_spread_days_min`, `_max` | 10, 40 |
| `pigment.vitiligo_stop_chance` | 0.333 |
| `pigment.vitiligo_window_days` | no value in the plan (C5) |
| `pigment.chimera_chance`, `.chimera_patchwork_chance` | 0.002, 0.2 |
| `editing.rabbit_albino_chance` | 0.05 (exists) |
| `pigment.donor_chance.<axolotl, black_cat, blue_parrot, horse, calico_cat>` | 0.05 each (D939: same formula) |
| `look.yellow_tip_chance` | 0.10 (D954) |

Remove `editing.morph_chance`. The biome map (D947) fits biome tags `projectnublar:pigment/<white, dark, red, pale, shifts>`, as the fossil groups are.

**Which package builds what**
| Part | F2.4 now | Entry point only | Owner |
| --- | --- | --- | --- |
| Copies, roll, looks, donors, Pigment row, chimera, vitiligo without stress | yes | | F2.4 |
| Inheritance | the pure function `PigmentGenes.ofParents`; call it in today's `spawnChildFromBreeding`, where both parents are at hand. A nest young rolls no new gene (the rarity table is "per lab clone") | laying, the egg stores it | F2.22 (backlog 8261) |
| Albino sight, melanistic night cover and sleep windows | | `PigmentGenes.shown()` | F2.21, F2.12 |
| Piebald health and hatch rate | | same | F2.21 (backlog 7799), although D943 names F2.4 |
| Vitiligo after stress | | a hook that returns 1.0 | F2.12 |
| Sample of a dinosaur or an egg, turtle and green parrot shifts | | a label "Carries: ..." | F2.20 |

### Mixed looks (D810), Sequencer look (D811)
- Picks, checks and saving of a D811 look are done: `LayerPicks` (`fixedLayers` for Base and detail colours, `order` for Belly and patterns), `Phenotype`, `EditRules.checkLayerPicks:982`, unlock `firstUnhatched:1018`. Nothing draws it: `DinoData.modelColoursOf:386` and the layer lists use one variant only.
- **D810 needs no new saved form.** `Phenotype.variant` is the model, `fixedLayers["base"]` the base parent's set, `fixedLayers[detail]` the parent that gives the detail colour, and `order` holds belly and patterns in each set's own place. F2.4 builds the drawing and a pure `MixedLook.ofParents(...)`; F2.22 calls it at laying.
- **Which model does the young draw?** No decision ("proposal, lead decides"). The data already lets model and base differ. Recommendation: the model of the parent whose base it takes, as proposed: the base has the most paint, so it needs no refit. It also decides clips and boxes.
- D249 gives the Velociraptor other traits (base set, crest, quills) than D810 (base, belly, pattern). Crest and quills are parts of whole art sets there. So its young picks one of the listed sets by traits; the group mix does not apply.

### Audit 231
Missing. `shared_by_genders` exists nowhere. Reuse the file tests `LayerTextures`, `SpeciesPalettesTest` and `TriceratopsHornsTest.everyPickHasItsTextureInBothGenderFolders`; walk each species file × set × sex × layer list. It must fail on a byte copy of the other sex's file unless the layer is marked.

## 2. Faults in today's code near this scope
- **F1. At 100 % DNA the biome never decides.** `withBiomeVariant` returns the genome unchanged while the Phenotype gene is open (`NamedVariants.java:239`). A drive filled with badlands fossils and no pick prints the base set. This breaks the acceptance lines "cloned from badlands fossils is Sorna" and "mostly badlands DNA shows JW" at 100 %. The empty variant means both "no pick" and "the own set" (`VariantLayer.java:18-22`).
- **F2. The base set never competes.** `biomeVariant` compares only listed variants. With 60 % desert and 40 % badlands DNA and only the JW set listed, JW wins. Each entry has one group, but the Triceratops Sorna set needs four (badlands, forest, taiga, hills).
- **F3. Two sets of one group tie, and a tie gives the own set.** Sorna and "Sorna with arm quills" on badlands would always give Nublar.
- **F4. Listing variants removes the own set.** `BaseSpecies.idsOf:348` returns only the listed ids, so `hasVariant("")` is false. A tie then prints the own set, which D811 and the hatch count do not know.
- **F5. Another set's colours are half handled.** `SpeciesProjection.medianOf:171`, `RecolourCache.maskColourOf:104` and `CarcassEntity.displayGenome:525` read the own set only; `ColourSolve:69` checks shades of the own set only. A Sorna clone would take the hue only on the client.
- **F6. A mixed look hatches partly uncoloured.** `HatchColours.roll:91` and `ApplyColours.unitsOfSexes:288` take the units of the model variant. Layers from other variants get no roll and no shade check.
- **F7. `stats.speed` is read by nothing** except its range check. As a D795 override it would do nothing. `walk_to_run_switch_speed` has no reader and no value in any file either (a test, `ShippedSpeciesFilesTest:214`, forbids it).
- **F8. `DinoData.toBredYoung` keeps the mother's `sourceDrive`** (known, F2.22 line). It must also not keep `PigmentPull`.

## 3. Contradictions, with a proposal
- **C1. Most of the exact-biome map can never happen.** `fossil_group/none` holds jungle, savanna, beach and all snowy biomes (F1.1, D448), and both fossils and amber skip a biome with no group (`BiomeGroup.of`, `FossilFeature:44`, `AmberOreFeature:44`). Of D947 only dark forest, badlands, desert, swamp and lush caves can occur; white comes only from the taiga group. The entries work only with a data pack. The lead answered D947 and D948 without this fact: Q2.
- **C2. Exact biome against fossil stacks (D449).** Component equality decides stacks, so forest and dark forest fossils would no longer stack. Proposal: store the id only for a biome in a `pigment/*` tag. All others stay as today.
- **C3. "Two different copies show the rarer one"** has no answer inside a tier (albino, amelanistic and ino are all rare; melanistic and hypomelanistic both common). It cannot happen in F2.4's lab roll, only by breeding. Proposal: the order of the scope's gene list, saved nowhere.
- **C4. D796 against white animals.** A leucistic animal at strength 1.0 takes all layers near one white, so 3.5 cannot hold unless the condition keeps a part of each layer's own lightness. Proposal: conditions keep the layers' lightness offsets, and the shade check runs on the colour before the condition. The spec says "morphs included", so the plan must say which.
- **C5. Vitiligo "1 adult in 50" against "a daily chance".** An endless daily chance gives it to every old animal. Proposal: a window after full growth; 10 days at 0.2 % a day give 2 %. The window length is my guess.
- **C6. Rare looks against the bake cache.** Only `colours_edited` forces a bake (BD-35 G8b). A rolled albino is unedited, so in a full cache it may draw the plain skin. That fails "looks rare" (audit 231). Proposal: a shown condition, vitiligo or a chimera ranks as edited for the queue; `colours_edited` itself stays as written.
- **C7. Quill sets.** Scope table: "with quills (card set)". Feature spec: "Nublar with quills", also named a mixed look. D248: both quill sets belong to the Sorna genome, and "no clone shows a mixed look". Proposal: the clone's set is Sorna with quills; the art list must confirm which base the card set paints.
- **C8. Seven Velociraptor sets and the D811 lock.** `firstUnhatched` needs every listed set hatched, so also crest mixes and quill mixes, which no fossil gives. The Variant row offers them whole at 100 % with no unlock, although D248 says "after the player unlocks both sets". Proposal: a data flag `mixed: true`; such a set needs its two parent sets hatched and does not count for the lock.
- **C9. Male-only sets.** Neither `Variant` nor `EditRules` knows a sex. With gender Random and a male-only pick, a female must hatch in the plain set of that base.
- **C10. Out-of-date scope text:** "No gene holds them yet" (horns); "The Velociraptor registry draws base only" (F1.5b added its layers); "`LayerTint.drawn` ... The bake calls it"; Brachiosaurus 12.5. Also the badlands group is missing from D948's group list: proposal red.
- **C11. `look.palettes` is capped at 96 entries per species** (`DinoData.MAX_LAYER_COLOURS`). The Velociraptor has 6 per sex and set: 4 sets for both sexes and 3 male sets give 66. It fits. Let crest and quill sets reuse their base set's palettes. New palettes need a look sheet that the lead approves (D572).

## 4. Acceptance lines for data
| Line | Test kind | Missing for it |
| --- | --- | --- |
| Desert / badlands Velociraptor; mostly badlands Gallimimus; equal DNA | unit on `biomeVariant` + server GameTest from drive to hatch, below and at 100 % | variants data, F1 to F4 |
| 20 male Sorna clones, both quill sets, no mixed look | unit, seeded | quill roll |
| Override 1.1 × height; broken override = species values, one error | unit codec test + server GameTest; client GameTest for the drawn size | overrides. `SpeciesRecordSwap` (gametest) can swap a record |
| Broken or repeated entry dropped alone | unit, `SpeciesReloadListener.decodeAll` takes maps and log sinks | per-entry decode |
| Two equal drawn colours are parted to 3.5 | unit; done for the own set | other sets, C4 |
| `colours_edited`: edited drive true, bred young false, save and load | server GameTest (`GenomeHatchGameTests`, `BabyGameTests`), codec unit test | the field |
| Audit 231 | unit (files) | the walk, the shared mark |
| Pigment: **the scope has no acceptance line at all** | unit: rates over seeded rolls, codec, pull, donors, one-of-each-parent; server GameTest: hatch, save, sync, daily roll; client GameTest: drawn look | add lines: two copies show and one does not; rates ± tolerance; pull at 100 % = × 1.5; saved copies unchanged by the look; a wish with rolled pigment refused; old genome loads as normal |
| Yellow tips 1 in 10, on any colour | unit, seeded; client GameTest | no line in the scope; add |

## 5. Technical choices I recommend
1. Keep `""` as the id of the base set in saves, palettes and hatch counts, and always list it first in `BaseSpecies.variants`.
2. `biome_group` becomes `biome_groups` (a list) on variants, and a group that no variant names belongs to the base set.
3. Save "no pick" apart from "base set picked": Begin stamps the biome's set also at 100 % when the player made no pick.
4. One immutable resolved `SkinSet` per variant (id, texture set, sexes, model, profile), published with the species record; one resolver for both sides.
5. A `look.variants[]` detach step before `unknownKeys`, for entries and overrides together.
6. Drop `stats.speed` from the override list, or map nothing to it; `movement.*` has the real speeds.
7. Rolled horns, tips and `coloursEdited` go into `CloneVariation`; pigment copies into `EditFields`. Saved keys in camelCase, as their neighbours.
8. Pigment as a pure per-colour step after `LayerTint.apply`; the vanilla `Panda` rule for copies.
9. Stamp the biome pull at Begin, never read a drive at hatch.
10. No conversion of an old `morph` key: the animal was never drawn as one.
11. Yellow tips: 75 % DNA and one edit slot, as the other horn choices (D571, D576 by analogy).
12. Vitiligo advances spot by spot, so its bake key changes at most 20 times.
13. A pigment condition unlocks per species on the drive, as hatched variants do.
14. Order of work: skin set data and resolver; projection; profile readers; horns and flag; pigment data and roll; pigment look; Sequencer row; vitiligo and chimera. The pigment part is big enough for a package of its own; that is a scope change, so ask.

## 6. Questions for the lead (no decision answers them)
- **Q1.** How much larger is a female Dilophosaurus than a male? No source has a number. The same key exists for every species.
- **Q2.** Fossils and amber never lie in jungle, savanna, beach or snowy biomes, so those pigment biomes do nothing. Leave them for data packs, let the nearest groups stand in, or place ore there?
- **Q3.** Does a young of two skin sets draw the model of the parent whose base it takes? (open proposal of D810)
- **Q4.** Does a male Sorna clone always have one of the two quill looks at even odds, so that a plain male Sorna comes only from the Sequencer? D248 reads so.
- **Q5.** Horns of an unedited clone: even odds for all four sets and three colours stay? (D921 is only a technical default.)
- **Q6.** What does each of the 14 conditions look like per layer (body, belly, pattern, eyes, mouth, claws)? Only the eyes of albino, ino and amelanistic are named. An agent can draft a sheet for approval, as for D572.

## 7. Not verified
- Nothing was built or run. Client drawing, GeckoLib and the bake were looked at only where data ends.
- Vanilla: only `Panda`, `StreamCodec.composite`, `CatVariants`, `Axolotl.Variant` and `Parrot.Variant` were read, through the decompiled 26.2 sources.
- That `LootContextParams.ORIGIN` is set for every fossil drop (explosions, other mods' breakers) is not checked; a missing one must fall back to the group.
- The biome tags were read from the generated files, not from a running game. A biome of another mod can differ.
- Art completeness per set was not checked, only that the yellow tip files exist.
- The chunk count of the largest species sync with variants is an estimate.
