# F2.3 code facts: behaviour genes

Part: backlog "Scope: behaviour genes", the gene config keys, the `BehaviourGenes` acceptance lines.

Short paths: `J/` = `common/src/main/java/net/dumbcode/projectnublar/`, `T/` = `common/src/test/java/net/dumbcode/projectnublar/`, `G/` = `J/gametest/`.

Package numbers in BD-4, BD-5, BD-16 are old: their F2.0 = F2.3, F2.4 = F2.5, F2.5 = F2.19, F2.6 = F2.21.

## Base facts (read first)

- `BehaviourGenes`: does not exist. Folder `J/entity/dinosaur/behaviour/` does not exist.
- All genes of the table are registered in `J/registry/GeneInit` (number genes; `color`, `gender` are other kinds).
- Edit tab: every registered gene has a bar (`J/client/sequencer/screen/GeneGridLayout.bars`). The seven special genes are not number genes: names only (`J/api/dinosaur/SpecialGenes.NAMES`), picked as `lookChoices().specialGenes()`.
- Quirks and diet genes: not found in code (F2.20).
- Donor data: `common/src/generated/resources/data/minecraft/gene_data/*.json`. Every number gene has at least one donor.
- An animal keeps one immutable `GeneFactors` (`J/api/dinosaur/GeneFactors`), read by `Dinosaur.geneFactors()`.
- `factor(gene)` = `(1 + gene % / 100) x variation`. It **holds the clone variation**.
- The only variation-free value kept is `jumpPercent()` (`GeneFactors.java:153`).
- `GeneValues.percent(gene)` (`J/api/dinosaur/GeneValues.java:193`) is variation-free: donor + villager random roll + edit or named variant + trade-off cost.
- `GenomeEffects` is `J/entity/dinosaur/GenomeEffects`, not `J/api/gene/GenomeEffects` (backlog "Touches" is wrong). It holds no gene values; `GeneFactors` does.

## 1. Gene table, row by row

"Live" = a player can see the effect today. "Reader" = the F2.3 function has no game caller until the named package.

| Row | Donors (percent) | Read today | Live today | F2.3 can wire to running code | Reader only, caller | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| Aggression | hoglin +87, polar bear +45, axolotl +15 | `DinoNeedsUtils.java:390`: attribute `DINO_AGGRESSION` = `carried_over.aggression_level` (80 all species) x factor; copied to `needs().setAggression`; only saved | No | Nothing. No temperament code, no retaliation, no panic (`Dinosaur.java:3102` TODO) | dominance F2.10; notice range, warning cooldown F2.21; temperament line F2.19/F2.21; hunt shift F2.19 | OPEN |
| Intelligence | wolf +75, dolphin +75, cat +50, fox +30, donkey/goat/mule/parrot +20 to +25, sheep -25, chicken -50 | `DinoNeedsUtils.java:392`: attribute `DINO_INTELLIGENCE` = `carried_over.intelligence` (10 all species) x factor; only saved. Also costs fertility and stress tolerance (`TradeOffPairs`) | Only the trade-off costs | Nothing. No rating reader exists; `intelligence_rating_min/max` are loaded and unread | search, retry, failed target, spots F2.9; detection F2.21; hunt shift F2.19 | OPEN |
| Social | wolf +75, sheep +50, cow +50, goat +25, dolphin +20 | `NamedVariantLog.effectOf` (`:116`) through `GenomeEffects.groupCapacity` (`:331`): log and `/projectnublar debug preset` text | Text only | The preset command already calls it | F2.10. No herd code reads `group_size_min/max` (only validation and that text) | PARTLY: max capacity function built; no minimum, no caller |
| Tamability | wolf +100, cat +45, horse +40, parrot/mule +30, llama +25, axolotl +15, ocelot -35, hoglin -75 | `DinoNeedsUtils.java:386-388`: `TRUST_SCORE` = `GenomeEffects.trustThreshold` (floor 0.25) | Value set, nothing reads it | Nothing needed | R03 | BUILT as a value (includes variation) |
| Nocturnal | spider +75, bat +25 | Nothing | No | **Yes**: the sleep window. `Rest` (`ai/task/Rest.java:52,172`) reads `SpeciesData.inSleepWindow` (`SpeciesData.java:338`, species only) | need drain/activity F2.5 | OPEN |
| Stomach capacity | panda +75, llama +30, camel -25 | `DinoNeedsUtils.tickHunger` (`:280`): drain x factor | **Yes** (drain) | Done | | BUILT (drain) |
| Thirst | camel -30 | `tickThirst` (`:295`): drain x factor | **Yes** | Done | | BUILT |
| Energy | camel +35, sniffer -25 | `applySpeciesAttributes` (`:383`): stamina maximum | **Yes** | Done | | BUILT |
| Eat rate | panda -10 | Nothing (`GeneInit.EAT_RATE` has no reader) | No | Not in F2.3: owner F2.9 (bite time) | F2.9 | OPEN |
| Size | many | `GrowthPass.java:654-660`, `Dinosaur.java:995`: body size, box, spacing by body | **Yes** (body) | Done for body | dominance F2.10, reach band and feeder spots F2.9, F2.18 | PARTLY |
| Speed | many | `GenomeEffects.applyGrowingStats`: `MOVEMENT_SPEED` | **Yes** | Done | chase F2.19 reads the attribute | BUILT |
| Strength, defense | many | same: `ATTACK_DAMAGE`, `ARMOR`; `DinoNeedsUtils.getThreatScore` used by `CarnivoreDinosaur.isStrongEnoughFor` | **Yes** (prey pick) | Done | retreat at ratio 2 does not exist: F2.21 | PARTLY |
| Jump | frog +43, horse +30 | `JumpRules.java:43`, `JUMP_STRENGTH`, `SAFE_FALL_DISTANCE` | **Yes** (max 4 blocks: clears 3, not 8) | Done | | BUILT |
| Underwater capacity | turtle +125, dolphin +75, others | `PathCosts.java:106`; `OXYGEN_BONUS` | **Yes** | Done | | BUILT |
| Heat resistance | hoglin +55 | `PathCosts.java:107`; `Dinosaur.java:4078` fire damage | **Yes** | Done | | BUILT |
| Agility | ocelot +30, cat +20, rabbit +20, turtle -30 | `Dinosaur.maxTurnDegrees` (`:2858`) -> `DinoMoveControl.java:361` | **Yes** | Done; fix the variation leak (section 4) | | BUILT, with a fault |
| Special, diet, quirks | | Names only | No | No | F2.20 | BLOCKED (F2.20) |
| Abnormal behaviour | risk roll | See section 5 | Debug Stick line only | Flipped day/night -> `Rest` | stress F2.5, loner F2.10, aggression F2.19/F2.21 | PARTLY |
| Stress Tolerance | cat +30, sheep +20 | Nothing (factor exists; no stress meter) | No | Nothing | threshold, drowsy F2.5; retreat ratio F2.21 | OPEN |
| Heredity | | `DinoData.toBredYoung` (`:584`) copies the **mother's** genes; no midpoint | Mother's genes | No | F2.22 | OPEN (F2.22) |

Other rows of the same table group: `health_regen` (live, `GenomeEffects.tickRegen`), `immunity` (live, Poison, `Dinosaur.java:4164`). `fertility` sets an attribute only; `gestation_time` has no reader (F2.22).

### 1a. What would be dead code in F2.3 (no game caller)

| Function | Caller comes with |
| --- | --- |
| Aggression: notice range, warning cooldown | F2.21 |
| Aggression: temperament line, dominance input | F2.21 / F2.19, F2.10 |
| Intelligence rating, search and retry factor, failed-target factor, spot count | F2.9 (spot count, search), F2.21 (detection) |
| Social: group minimum and maximum | F2.10 |
| Stress threshold, drowsy chance | F2.5 |
| Retreat ratio | F2.21 |
| Hunt shifts (D709) | F2.19 |
| Trust threshold | R03 |

- Live code already exists for food/water search and failed goals (`J/entity/dinosaur/ai/FailedGoals`, `NearestBlock`, `WaterSpots`). The table gives the intelligence wiring to F2.9.
- A caller that F2.3 itself can add for the text readers: `NamedVariantLog.effectOf` (its Javadoc says "only the social gene has such a rule today; the others get theirs with their readers") and the Debug Stick effect line (BD-5; not built).

### 1b. The other bullets of the scope

| Line | Verdict |
| --- | --- |
| `BehaviourGenes`, one reader | OPEN |
| Intelligence bullet: formula, no roll, one rating reader (D726) | OPEN. Inputs exist: `behaviour().intelligenceRatingMin/Max()`, `behaviour().defaultSpecialGene()`, `lookChoices().specialGenes()` |
| Intelligence: 1/2/3 spots (D386) | OPEN, reader only |
| Heredity bullet: midpoint, choice genes, quirks 50 %, risk 50 % | OPEN (F2.22, F2.20). Choice genes: partly (`CloneRoll.bredYoung`, `MixedLook`) |
| Gene effects (BD-5): gene and curve in Java (D30), one spread per effect | OPEN but agility: `genes.agility.turn_rate_spread` BUILT |
| "An unedited animal (u = 0) gets the base exactly" | Holds only with a variation-free percent |
| "A config reload rebuilds each animal's cached factors once, at its next read" | PARTLY: rebuild exists, but at the next growth pass (8 ticks), section 3 |
| Debug Stick: one effect per sneak-use | OPEN. `DebugStick.interactLivingEntity` (`:91`) does the same on use and sneak-use: full dump |
| Hunt shifts (D709) | OPEN |
| `_basis` note per mapping with no primary value | OPEN. `docs/config-reference.md` has no `_basis` text today (0 hits) |

## 2. "No behaviour code reads the raw genome"

| Read | Where | Note |
| --- | --- | --- |
| `getGeneValue(GENDER)` | `Dinosaur.getDinoGender` (`:3580`), used by `spawnChildFromBreeding` | The only raw gene read by behaviour code. Gender, not a behaviour gene. `TODO(BUG)` there |
| `variation().riskBehaviour()` | `Dinosaur.riskBehaviour` (`:3571`) | A hatch roll, not a gene. Only the Debug Stick calls it |
| `getAdvancedGenes()` | `DebugSpawnCommand` | Debug |
| Factor turned back to a percent, **with** variation | `Dinosaur.maxTurnDegrees`; `GenomeEffects.fireDamage`, `poisonTimeScale` | Agility is the one behaviour case |

Verdict: the rule holds today for behaviour genes. `BehaviourGenes` keeps it if it takes `GeneFactors` and `SpeciesData` only. The hyper intelligence pick is in the genome: capture it in `GeneFactors.of` (it has the genome) or pass it in.

## 3. Cached factors: build and rebuild

- Build: `GenomeEffects.factorsOf` -> `GeneFactors.of(genome, table, gates, risk)` (`GeneFactors.java:119`). No gene data or a broken genome -> `NEUTRAL` (every factor 1).
- Stamp: `EffectStamp` = species generation, gene table, genome, growth step, `RuleReloads.count()`, scale mode.
- Server: `setDinoData` -> `GenomeEffects.apply`; `GrowthPass` every `GrowthCurve.PASS_TICKS` = 8 ticks -> `applyInPass`. A config or data reload changes the stamp, so `GeneFactors` is built again once. A growth step alone keeps the object.
- Client: `followGeneTable` / `refreshFactors`, on genome or gene-table change only. Not on a config reload.
- Derived cache pattern already in use: `PathCosts.of` keeps its record until `RuleReloads.count()` or the `GeneFactors` object changes.

**Can `BehaviourGenes` be part of this? Yes. No new cache is needed.**

1. In `GeneFactors.of(values, variation)` keep `values.percent(gene)` for each number gene beside the factor. Add `percent(Genes.Gene)` (0 in `NEUTRAL`). It generalises `jumpPercent`.
2. `BehaviourGenes` = pure static functions: `(base, percent, spread) -> value`. Spread and base are read at the call, as `maxTurnDegrees` does. A reload then works with no code.
3. BD-5's `GeneTuning` record and config generation are not needed: each value is one multiply-add.
4. If a cache is wanted later, follow `PathCosts`.

## 4. Clone variation

- Entry: `CloneRoll.rollStatFactors` (`CloneRoll.java:157,507`): a factor of 1 +/- `editing.variation_percent` (8) for **every** number gene but size, so also aggression, intelligence, social, tamability, nocturnal, stress tolerance, agility. Lab eggs, nest eggs and bred young.
- Saved in `CloneVariation`; multiplied in by `GeneFactors.of`. Size takes its own rolled size factor. Jump's height ignores it.
- Decided: it never enters a behaviour gene (D726, BD-5, feature spec "How a gene reaches behaviour").

Can a behaviour value take it by mistake? **Yes, and one does now.**

| Value | Takes variation today | Effect |
| --- | --- | --- |
| Turn rate (`maxTurnDegrees`) | Yes | Unedited animals differ by up to +/- 2.4 % (u up to 0.08 x spread 0.3). Against BD-5 and BD-16 |
| `DINO_AGGRESSION`, `DINO_INTELLIGENCE`, `TRUST_SCORE` | Yes | No reader yet. `BehaviourGenes` must not read them |
| `factor(SOCIAL)` used by a future herd reader | Would | Wolf raptor: minimum 5 to 6, maximum 10 to 11 instead of 5 and 11 |
| `factor(AGGRESSION/INTELLIGENCE/STRESS_TOLERANCE)` | Would | Breaks "u = 0 gives the base" |

Fix: all behaviour functions take `percent(gene)`, agility too.

## 5. Abnormal behaviour (`risk_behaviours`)

| Item | Fact | Verdict |
| --- | --- | --- |
| Roll | `CloneRoll.rollRiskBehaviour` (`CloneRoll.java:158,519`), chance = `GenomeRisk.evaluate(genome).abnormalChance()`; one of four, uniform, from a Java list | BUILT |
| Save | `CloneVariation.riskBehaviour`, key `riskBehaviour` | BUILT |
| List | `J/api/dinosaur/RiskBehaviour`: `STRESSES_EASILY`, `FLIPPED_DAY_NIGHT`, `LONER`, `MORE_AGGRESSIVE` | BUILT |
| Numbers | TOML `editing.risk_behaviour.stress_threshold` -20, `.loner_group_max` 1, `.aggression_percent` 30 | Defined; **no reader** |
| Species data `risk_behaviours` list | Not in species files. M0.B00 says "as TOML". The backlog table line "One `risk_behaviours` entry" and the F1.5 tick "from the species `risk_behaviours`" are old wording | STALE wording |
| Acts on it | Nothing. Only `DebugStick.riskBehaviourLine` (`:146`) | OPEN |
| Bred young | Rolls its own from its genome (the mother's copy). No "one parent, 50 %" | OPEN (F2.22) |

Running code F2.3 can reach: only flipped day/night (through `Rest`). The other three wait for F2.5, F2.10, F2.19/F2.21.

## 6. Nocturnal gene and shifted windows

| Item | Fact |
| --- | --- |
| Gene, donors, Edit tab | Exist (spider +75, bat +25) |
| Gene reader | None |
| `shifted_sleep_windows` | Loaded (`SpeciesData.Behaviour.shiftedSleepWindows`), in Triceratops, Brachiosaurus, Gallimimus and Parasaurolophus files. **No reader** |
| Windows in Java | `SleepWindow.DIURNAL` 16,000-24,000; `NOCTURNAL` 4,000-12,000; cathemeral from `sleep_windows` |
| Live user | `Rest` only, through `SpeciesData.inSleepWindow` (species, not animal) |
| Eat and drink hours | `Dinosaur.rollNeedTimes` (`:3390`) reads the species `activity_window` only |
| `genes.nocturnal.edge_shift_hours_max` | Not found |

- Simplest wiring: one per-animal function (species, nocturnal percent, risk behaviour, day time) that `Rest` calls in place of `inSleepWindow`. The +/- 500 tick offset (other part of the section) goes in the same place.
- With the data of today, a step **back** (-50 % or less) cannot happen: no donor has a negative value and the slider ends at -30 (`editing.slider_range.at_full`).
- Parasaurolophus (7th species) has a shifted window (17,500-21,500, 4,000-6,000). The backlog names three herbivores only.

## 7. Agility

| Question | Answer |
| --- | --- |
| Live after F2.2? | Yes. `DinoMoveControl.java:361` calls `maxTurnDegrees()` each step |
| Code | `MassRules.maxTurn(adult, hatchling, growth, agilityPercent, spread)` (`MassRules.java:333`): `1 + spread x clamp(% / 100, -1, 1)`, result 2 to 30 degrees |
| Base | The skin set's turn rates, not only the species key |
| Config key | Yes: `genes.agility.turn_rate_spread` 0.3, 0 to 0.6 (`SpeciesCoreConfig.java:47-51`, `docs/config-reference.md:208,457`) |
| Verdict | BUILT. F2.3 only: use the variation-free percent |

## 8. Config keys

| Key | Verdict | Where |
| --- | --- | --- |
| `genes.aggression.temperament_line` (+50 %) | OPEN | `genes` block in `SpeciesCoreConfig.java:46` |
| `genes.nocturnal.edge_shift_hours_max` (2) | OPEN | same |
| `genes.agility.turn_rate_spread` (0.3) | BUILT | above |
| `genes.stress_tolerance.threshold_spread`, `.drowsy_spread` | OPEN. Backlog lists them under F2.5 | |
| `genes.stress_tolerance.retreat_ratio_spread`, `genes.retreat_threat_ratio` | OPEN. Listed under F2.21 | |
| `genes.aggression.warning_cooldown_spread`, `.notice_range_spread` | OPEN. Listed under F2.21 | |
| `genes.intelligence.search_base`, `.search_per_point`, `.failed_target_per_point` | OPEN. Listed under F2.9 | |
| `genes.intelligence.detection_per_point` | OPEN. Listed under F2.21 | |

- The F2.3 config table lists 3 gene keys, but its acceptance lines need the spread values too (see Technical choices).
- `T/config/NublarConfigTest` (near line 471) fails when a key and its `docs/config-reference.md` row differ.

## 9. Acceptance numbers, worked again

Data: Velociraptor group 3 to 6, rating 6 to 8, `hyper_intelligence`; Dilophosaurus rating 2 to 4, `poison`; wolf social +75, intelligence +75; `stress_threshold` 50 in every species.

| Line | Worked | Verdict |
| --- | --- | --- |
| Wolf raptor pack 5 and 11 | 3 x 1.75 = 5.25 -> 5; 6 x 1.75 = 10.5 -> 11 (`Math.round`) | Holds, **only without variation**. "Full effect" = wolf at 50 % share. Social has no trade-off |
| Intelligence 7 -> search 1.10 | 0.75 + 0.05 x 7 = 1.10 | Holds |
| Unedited raptor 8.05 | 7 x 1.15 = 8.05 (factor 1.1525) | Holds, only without variation |
| Unedited Dilophosaurus 3 | (2 + 4) / 2 = 3 | Holds, only without variation |
| Stress +12 % on 50 -> 52 | 50 + 15 x 0.12 = 51.8 -> 52 (round half up) | Holds. No donor gives 12: a unit input or an edit |
| Drowsy 1/24 and 1/40 | (1/30) x 1.25 = 1/24; x 0.75 = 1/40 | Holds |
| Spread 0 gives base | by formula | Holds |
| Reload rebuilds each animal once | true for `GeneFactors` through `RuleReloads` | Holds with the existing rebuild; "at next read" does not |
| No reader takes the raw genome | | Design rule; test by signature |

- Side fact: a wolf-DNA raptor has intelligence 7 x 1.75 x 1.15 = 14.1 -> 10, and loses stress tolerance and fertility (D867, built).
- Feature-spec examples hold: raptor search 1.15, Brachiosaurus 0.79, ring 46 % wider.

## Existing tests that pin present behaviour

| Test | Changes? |
| --- | --- |
| `T/entity/dinosaur/GenomeEffectsTest:everyNumberGeneHasATarget`, `:aGroupSizeIsRoundedAndAtLeastOne`, `:theTrustThresholdNeverFallsBelowAQuarterOfTheBase` | No, unless a function moves to `BehaviourGenes` |
| `T/api/dinosaur/GeneFactorsTest` (all) | No; add tests for `percent` |
| `T/api/dinosaur/MassRulesTest:agilityMovesTheTurnRateInsideTheSpread` | No |
| `G/BodyRuleGameTests` agility test (+30 against -30) and the growth values at `:185-197` | No; re-check after the agility fix |
| `G/GenomeGameTests:theAggressionIntelligenceTrustAndOxygenEditsReachTheirAttributes` (`:593`) | Only if the two old attributes change |
| `G/GenomeHatchGameTests:aBredYoungRollsItsOwnValues` (`:361`) | With F2.22 (young takes no risk behaviour of the mother) |
| `G/GenomeHatchGameTests` Debug Stick risk lines (`:229-231`) | Only if the line text changes |
| `T/api/dinosaur/CloneRollTest` "Risk behaviour" section (`:920`) | No |

## Stale or contradicting lines

| Line | Against |
| --- | --- |
| Feature spec: "Cat and ocelot lower [herd size]" | Their donor files have no `social` value |
| Feature spec: Stress Tolerance donor values "not set" | cat +30, sheep +20 |
| Table: needs genes change "Need maximum" | `applyNeedMaxima` takes no gene; stomach and thirst change drain only |
| F2.5 "Gene readers": thirst, energy, stomach read through `BehaviourGenes` | They already read `GeneFactors` directly |
| Table: nocturnal owner F2.5 | F2.3 "Sleep windows" already asks for the windows and `Rest` runs today |
| BD-5: config generation and `GeneTuning` | `RuleReloads` + `EffectStamp` already do this |

## Needs an answer (a player sees it)

1. Nocturnal gene below 50 %: how far do the edges move per percent (bat +25 %), in which direction, and both edges?
2. A Nocturnal-gene or flipped animal: do its eat and drink hours move with its sleep window? Today they follow the species.
3. Flipped day and night: what are the windows of a cathemeral species (T. rex, raptor, Dilophosaurus)? Does it stack with the Nocturnal gene?
4. "More aggressive (+30 %)": does it add to the aggression gene for notice range, warning cooldown, the +50 % line and the D709 hunt shift? D709 says edits and heredity only.
5. The Nocturnal step back (-50 %) cannot be reached with today's donors and slider. Keep the rule as it is?

## Technical choices (decide in the plan)

- `percent(gene)` in `GeneFactors`; `BehaviourGenes` as pure functions; no new cache (section 3).
- Agility: switch to the variation-free percent.
- Spreads that belong to F2.5 / F2.21 / F2.9: either F2.3 adds those keys now (no live reader), or the functions take the spread as an argument and the owner adds the key. The second meets the F2.3 unit tests with no dead keys.
- Unused functions (section 1a): the acceptance lines ask for unit tests of them; the plan must say which are built now.
- Villager random values count as gene values for behaviour (they are in `GeneValues.percent`, D578).
- Old attributes `DINO_AGGRESSION`, `DINO_INTELLIGENCE` (values 80 and 10 for all species, only saved): leave, and never read them.
- Debug Stick effect line: sneak-use on the animal already prints the full dump, and the action bar holds the status line. Add the effect line there on sneak-use only.
