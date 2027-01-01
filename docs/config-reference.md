# Config reference

This page lists every TOML config key of the mod, but not data pack values. On both loaders, `NublarConfig` defines a `ModConfigSpec` for each of the common, server and client files.

A unit test (`NublarConfigTest`) reads the keys from the specs and fails when a key has no row in the tables below, or when a row names no key.

Server owners: see [For server owners](#for-server-owners) at the end of this page.

The "Section 11 ref" column points to a subsection of [section 11 of the codebase analysis](codebase-analysis.md#11-design-decisions-for-beta). 11.1 is the fossils subsection.

## `config/projectnublar-common.toml`

| Key | Default | Type | Section 11 ref | Added by |
| --- | --- | --- | --- | --- |
| `config_version` | `4` | int, set by Nublar | — | F1.14 |
| `features.breeding` | `true` | boolean | 11.10 | M0.B00 |
| `fossils.column_bottom_y` | `-20` | int, -64..319 | 11.1 | M0.B00 |
| `fossils.column_top_y` | `75` | int, -64..319 | 11.1 | M0.B00 |
| `fossils.periods.carboniferous.length_my` | `60` | int, 1..1000 | 11.1 | M0.B00 |
| `fossils.periods.jurassic.length_my` | `56` | int, 1..1000 | 11.1 | M0.B00 |
| `fossils.periods.cretaceous.length_my` | `79` | int, 1..1000 | 11.1 | M0.B00 |
| `fossils.qualities.fragmented.weight` | `40` | int, 0..2147483647 | 11.1 | M0.P0 |
| `fossils.qualities.poor.weight` | `20` | int, 0..2147483647 | 11.1 | M0.P0 |
| `fossils.qualities.common.weight` | `15` | int, 0..2147483647 | 11.1 | M0.P0 |
| `fossils.qualities.pristine.weight` | `4` | int, 0..2147483647 | 11.1 | M0.P0 |
| `fossils.over_max_chance` | `0.05` | double, 0..1 | 11.1 | F1.1 |
| `fossils.exposed_vein_chance` | `0.47` | double, 0..1 | 11.1 | F1.4b (Amber Ore in F1.4c) |
| `fossils.quality_spread.same` | `0.70` | double, 0..1 | 11.1 | F1.1 |
| `fossils.quality_spread.up` | `0.15` | double, 0..1 | 11.1 | F1.1 |
| `fossils.quality_spread.down` | `0.15` | double, 0..1 | 11.1 | F1.1 |
| `fossils.amber_max_yield` | `80.0` | double, 0..100 | 11.1 | F1.1 |
| `fossils.fortune_tier_up_chance` | `0.075` | double, 0..1 | 11.1 | F1.1 |
| `fossils.periods.cretaceous.rarity` | `2.95` | double, 0..100 | 11.1 | F1.1 |
| `fossils.periods.jurassic.rarity` | `2.8` | double, 0..100 | 11.1 | F1.1 |
| `fossils.periods.carboniferous.rarity` | `0.5` | double, 0..100 | 11.1 | F1.1 |
| `fossils.ore_rarity.single_ore` | `1.03545` | double, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.ore_rarity.small_cluster` | `0.51415` | double, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.ore_rarity.skeleton_cluster` | `0.25675` | double, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.ore_rarity.amber` | `0.42` | double, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.vein_size.single_ore` | `1` | int, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.vein_size.small_cluster` | `4` | int, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.vein_size.skeleton_cluster` | `15` | int, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `fossils.vein_size.amber` | `3` | int, 0..64 (starting value, tuned in the M1 playtest) | 11.1 | F1.1 |
| `power.team_reborn_energy_bridge` | `true` | boolean | 11.17 | M0.P2 |
| `power.run_cost_factor` | `[1.05, 1.10, 1.15]` | list of 3 numbers, each 1.0..2.0 | 11.8 | F1.10 |
| `power.machine_base_draw_fe_per_tick` | `20` | int, 0..10000 | 11.8 | F1.10 |
| `power.basic_output_fe_per_tick` | `200` | int, 1..100000 | 11.11 | F1.11 |
| `power.basic_buffer_fe` | `20000` | int, 0..10000000 | 11.11 | F1.11 |
| `power.advanced_output_multiplier` | `4` | int, 1..64 | 11.11 | F1.11b |
| `power.advanced_fuel_multiplier` | `2` | int, 1..64 | 11.11 | F1.11b |
| `power.advanced_buffer_fe` | `80000` | int, 0..10000000 | 11.11 | F1.11b |
| `power.overload_trips` | `true` | boolean | 11.11 | F1.11 |
| `power.conduit_loss.copper` | `25` | int, 0..10000 | 11.11 | F1.4c |
| `power.conduit_loss.gold` | `10` | int, 0..10000 | 11.11 | F1.4c |
| `power.conduit_loss.cap` | `5000` | int, 0..9000 | 11.11 | F1.4c |
| `power.unpowered_run_ticks` | `100` | int, 0..1200 | 11.11 | F1.11 |
| `power.machine_draw.sequencer.sequence` | `20` | int, 0..10000 | 11.5 | F1.4 |
| `power.machine_draw.sequencer.synthesis.base` | `20` | int, 0..10000 | 11.5 | F1.6 |
| `power.machine_draw.sequencer.synthesis.iron` | `30` | int, 0..10000 | 11.5 | F1.6 |
| `power.machine_draw.sequencer.synthesis.gold` | `55` | int, 0..10000 | 11.5 | F1.6 |
| `power.machine_draw.sequencer.synthesis.diamond` | `115` | int, 0..10000 | 11.5 | F1.6 |
| `power.machine_draw.printer.base` | `20` | int, 0..10000 | 11.7 | F1.7 |
| `power.machine_draw.printer.iron` | `26` | int, 0..10000 | 11.7 | F1.7 |
| `power.machine_draw.printer.gold` | `37` | int, 0..10000 | 11.7 | F1.7 |
| `power.machine_draw.printer.diamond` | `58` | int, 0..10000 | 11.7 | F1.7 |
| `power.machine_draw.incubator.base` | `20` | int, 0..10000 | 11.7 | F1.8 |
| `power.machine_draw.incubator.warm` | `25` | int, 0..10000 | 11.7 | F1.8 |
| `power.machine_draw.incubator.warmer` | `33` | int, 0..10000 | 11.7 | F1.8 |
| `power.machine_draw.incubator.hot` | `46` | int, 0..10000 | 11.7 | F1.8 |
| `printer.minutes.base` | `10` | int, 1..120 | 11.7 | F1.7 |
| `printer.minutes.iron` | `8` | int, 1..120 | 11.7 | F1.7 |
| `printer.minutes.gold` | `6` | int, 1..120 | 11.7 | F1.7 |
| `printer.minutes.diamond` | `4` | int, 1..120 | 11.7 | F1.7 |
| `printer.break_chance` | `0.10` | double, 0..1 | 11.7 | F1.7 |
| `printer.bone_meal_per_egg` | `16` | int, 1..30 | 11.7 | F1.7 |
| `sequencer.drive_seconds.hard_drive` | `20` | int, 1..3600 | 11.5 | F1.4 |
| `sequencer.drive_seconds.ssd` | `10` | int, 1..3600 | 11.5 | F1.4 |
| `sequencer.synthesis_minutes.base` | `10` | int, 1..27 | 11.5 | F1.6 |
| `sequencer.synthesis_minutes.iron` | `7` | int, 1..27 | 11.5 | F1.6 |
| `sequencer.synthesis_minutes.gold` | `4` | int, 1..27 | 11.5 | F1.6 |
| `sequencer.synthesis_minutes.diamond` | `2` | int, 1..27 | 11.5 | F1.6 |
| `sequencer.ingredients_per_run.water` | `500` | int, 1..32000 (mB; a value above the base tank counts as the base tank) | 11.5 | F1.6 |
| `sequencer.ingredients_per_run.sugar` | `8` | int, 1..99 (a value above the base tank counts as the base tank) | 11.5 | F1.6 |
| `sequencer.ingredients_per_run.bone_matter` | `8` | int, 1..99 (a value above the base tank counts as the base tank) | 11.5 | F1.6 |
| `sequencer.ingredients_per_run.plant_matter` | `8` | int, 1..99 (a value above the base tank counts as the base tank) | 11.5 | F1.6 |
| `sequencer.tank_buckets.base` | `1.0` | double, 0.5..32 | 11.5 | F1.6 |
| `sequencer.tank_buckets.iron` | `1.5` | double, 0.5..32 | 11.5 | F1.6 |
| `sequencer.tank_buckets.gold` | `2.0` | double, 0.5..32 | 11.5 | F1.6 |
| `sequencer.tank_buckets.diamond` | `2.5` | double, 0.5..32 | 11.5 | F1.6 |
| `sequencer.tank_buckets.netherite` | `3.0` | double, 0.5..32 | 11.5 | F1.6 |
| `sequencer.tank_matter.base` | `16` | int, 1..99 | 11.5 | F1.6 |
| `sequencer.tank_matter.iron` | `24` | int, 1..99 | 11.5 | F1.6 |
| `sequencer.tank_matter.gold` | `32` | int, 1..99 | 11.5 | F1.6 |
| `sequencer.tank_matter.diamond` | `40` | int, 1..99 | 11.5 | F1.6 |
| `sequencer.tank_matter.netherite` | `48` | int, 1..99 | 11.5 | F1.6 |
| `sequencer.syringe_damage` | `1.0` | double, 0..1024 | 11.2 | F1.2 |
| `size.use_scale_attribute` | `true` | boolean | 11.9 | M0.P2 |
| `worldgen.fossil_ore` | `true` | boolean | 11.1 | M0.B00 |
| `worldgen.amber_ore` | `true` | boolean | 11.1 | F1.1 |

## `config/projectnublar-server.toml`

| Key | Default | Type | Section 11 ref | Added by |
| --- | --- | --- | --- | --- |
| `config_version` | `4` | int, set by Nublar | — | F1.14 |
| `machines.speed_factor` | `1.0` | double, 0.1..10.0 | 11.8 | F1.14 |
| `fossils.qualities.fragmented.dna_yield` | `5.0` | double, 0..100 | 11.1 | M0.P0 |
| `fossils.qualities.poor.dna_yield` | `7.5` | double, 0..100 | 11.1 | M0.P0 |
| `fossils.qualities.common.dna_yield` | `10.0` | double, 0..100 | 11.1 | M0.P0 |
| `fossils.qualities.pristine.dna_yield` | `30.0` | double, 0..100 | 11.1 | M0.P0 |
| `fossils.special_piece_yield_multiplier` | `1.5` | double, 0..10 | 11.1 | F1.1 |
| `scan.fence_sensor_interval_ticks` | `20` | int, 1..200 | 11.11 | M0.B00 |
| `incubation.hatch_seconds` | `60` | int, 3..3600 (seconds from placement to the first hatch attempt) | 11.7 | F1.9 |
| `incubation.egg_wobble_interval_min` | `30` | int, 1..3600 (minimum seconds between Incubator wobbles) | 11.7 | F1.9 |
| `incubation.egg_wobble_interval_max` | `90` | int, 1..3600 (maximum seconds between Incubator wobbles) | 11.7 | F1.9 |
| `incubation.egg_wobble_degrees` | `4.0` | double, 0..15 (peak Incubator wobble angle in degrees) | 11.7 | F1.9 |
| `incubation.minutes` | `30` | int, 1..240 (minutes per egg with the base lamp) | 11.7 | F1.8 |
| `incubation.bulb_scale.base` | `1.0` | double, 0.05..4 (times `incubation.minutes`) | 11.7 | F1.8 |
| `incubation.bulb_scale.warm` | `0.8333333333333334` | double, 0.05..4 (25 ÷ 30) | 11.7 | F1.8 |
| `incubation.bulb_scale.warmer` | `0.6666666666666666` | double, 0.05..4 (20 ÷ 30) | 11.7 | F1.8 |
| `incubation.bulb_scale.hot` | `0.5` | double, 0.05..4 (15 ÷ 30) | 11.7 | F1.8 |
| `incubation.plant_matter.none` | `100` | int, 1..10000 (units with no container) | 11.7 | F1.8 |
| `incubation.plant_matter.small` | `150` | int, 1..10000 (units with the small container) | 11.7 | F1.8 |
| `incubation.plant_matter.large` | `200` | int, 1..10000 (units with the large container) | 11.7 | F1.8 |
| `incubation.plant_matter_per_minute` | `2` | int, 0..1200 (units per Incubator, not per egg) | 11.7 | F1.8 |
| `incubation.stall_death_minutes` | `5` | int, 1..120 | 11.7 | F1.8 |
| `incubation.arm_turn_interval_ticks` | `6000` | int, 20..72000 | 11.7 | F1.8 |
| `incubation.light_level.base` | `9` | int, 0..15 | 11.7 | F1.8 |
| `incubation.light_level.warm` | `11` | int, 0..15 | 11.7 | F1.8 |
| `incubation.light_level.warmer` | `13` | int, 0..15 | 11.7 | F1.8 |
| `incubation.light_level.hot` | `15` | int, 0..15 | 11.7 | F1.8 |
| `debug.hatch_trace` | `false` | boolean (log the rolls for each hatch) | 11.7 | F1.9 |
| `processor.base_run_time_ticks` | `4800` | int, 1..32767 | 11.4 | M0.B00 |
| `processor.rounding` | `WHOLE` | enum, NONE / HALF / WHOLE (DNA yield rounding) | 11.4 | F1.3 |
| `processor.run_time_ticks.iron` | `3600` | int, 1..32767 (ticks per run) | 11.4 | F1.3 |
| `processor.run_time_ticks.gold` | `2400` | int, 1..32767 (ticks per run) | 11.4 | F1.3 |
| `processor.run_time_ticks.diamond` | `1200` | int, 1..32767 (ticks per run) | 11.4 | F1.3 |
| `processor.tank_buckets.base` | `2` | int, 1..32 (tank capacity in buckets) | 11.4 | F1.3 |
| `processor.tank_buckets.iron` | `3` | int, 1..32 (tank capacity in buckets) | 11.4 | F1.3 |
| `processor.tank_buckets.gold` | `4` | int, 1..32 (tank capacity in buckets) | 11.4 | F1.3 |
| `processor.tank_buckets.diamond` | `8` | int, 1..32 (tank capacity in buckets) | 11.4 | F1.3 |
| `processor.tank_buckets.netherite` | `12` | int, 1..32 (tank capacity in buckets) | 11.4 | F1.4c |
| `processor.filter_boost.iron` | `0.15` | double, 0.0..10.0 (filter yield boost) | 11.4 | F1.3 |
| `processor.filter_boost.gold` | `0.20` | double, 0.0..10.0 (filter yield boost) | 11.4 | F1.3 |
| `processor.filter_boost.diamond` | `0.25` | double, 0.0..10.0 (filter yield boost) | 11.4 | F1.3 |
| `processor.filter_durability.iron` | `150` | int, 1..100000 (runs per filter) | 11.4 | F1.3 |
| `processor.filter_durability.gold` | `250` | int, 1..100000 (runs per filter) | 11.4 | F1.3 |
| `processor.filter_durability.diamond` | `500` | int, 1..100000 (runs per filter) | 11.4 | F1.3 |
| `processor.water_per_run_mb` | `250` | int, 0..32000 (mB consumed per run) | 11.4 | F1.3 |
| `processor.byproduct_weight.sand` | `35` | int, 0..1000000 (by-product selection weight) | 11.4 | F1.3 |
| `processor.byproduct_weight.gravel` | `35` | int, 0..1000000 (by-product selection weight) | 11.4 | F1.3 |
| `processor.byproduct_weight.iron_nugget` | `13` | int, 0..1000000 (by-product selection weight) | 11.4 | F1.3 |
| `processor.byproduct_weight.gold_nugget` | `12` | int, 0..1000000 (by-product selection weight) | 11.4 | F1.3 |
| `processor.byproduct_weight.diamond` | `1` | int, 0..1000000 (by-product selection weight) | 11.4 | F1.3 |
| `editing.clone_threshold` | `50` | int, 0..100 (base DNA % to clone) | 11.6 | F1.5 |
| `editing.edit_threshold` | `70` | int, 0..100 (base DNA % to edit genes) | 11.6 | F1.5 |
| `editing.gender_sure_threshold` | `80` | int, 0..100 (base DNA % for a sure gender) | 11.6 | F1.5 |
| `editing.gender_random_chance` | `0.30` | double, 0.0..1.0 (chance that a gender that is not sure is random) | 11.6 | F1.5 |
| `editing.donor_slot_thresholds` | `[50, 75, 100]` | list of 3 ints, 0..100, not falling (base DNA % per donor slot) | 11.6 | F1.5 |
| `editing.donor_max_share` | `50` | int, 1..100 (most share of one donor, %) | 11.6 | F1.5 |
| `editing.base_min_share` | `50` | int, 0..100 (least share of the base dinosaur, %) | 11.6 | F1.5b |
| `editing.attack_defense_threshold` | `90` | int, 0..100 (base DNA % to edit attack and defense) | 11.6 | F1.5 |
| `editing.clones_per_edit_slot` | `3` | int, 1..1000 (hatches and recorded failed eggs of one species per extra slot on that drive) | 11.6 | F1.5 |
| `editing.starting_edit_slots` | `2` | int, 0..100 (starting edit slots per species on each drive) | 11.6 | F1.5 |
| `editing.special_slot_thresholds` | `[50, 75, 100]` | list of 3 ints, 0..100, not falling (base DNA % per special slot) | 11.6 | F1.5 |
| `editing.variation_percent` | `8.0` | double, 0.0..50.0 (± % of each clone stat; tuned in playtest) | 11.6 | F1.5 |
| `editing.slider_range.at_edit_threshold` | `10` | int, 0..100 (gene slider ± % at the edit threshold) | 11.6 | F1.5 |
| `editing.slider_range.at_full` | `30` | int, 0..100 (gene slider ± % at 100 % DNA) | 11.6 | F1.5 |
| `editing.preview_censor_below` | `30` | int, 0..100 (base DNA % below which the preview is black) | 11.6 | F1.5 |
| `editing.horn_list_threshold` | `75` | int, 0..100 (Triceratops DNA % for the horn lists) | 11.6 | F1.5 |
| `editing.random_gene_range` | `15.0` | double, 0.0..100.0 (± percentage points per number gene at full donor share; tuned in playtest) | 11.6 | F1.5 |
| `editing.rabbit_albino_chance` | `0.05` | double, 0.0..1.0 (albino chance of rabbit DNA at a full donor share; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.failure.per_share_squared` | `25.0` | double, 0.0..100.0 (% points × s²; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.failure.per_edit` | `2.0` | double, 0.0..100.0 (% points per edit; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.abnormal.per_share_squared` | `10.0` | double, 0.0..100.0 (% points × s²; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.abnormal.per_edit` | `1.0` | double, 0.0..100.0 (% points per edit; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.tradeoff.base` | `20.0` | double, 0.0..100.0 (% points; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.tradeoff.per_share_squared` | `60.0` | double, 0.0..100.0 (% points × s²; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.tradeoff.per_edit` | `5.0` | double, 0.0..100.0 (% points per edit; tuned in playtest) | 11.6 | F1.5 |
| `editing.risk.low_risk_share_factor` | `0.5` | double, 0.0..1.0 (part of its share that chicken or parrot DNA counts in s; tuned in playtest) | 11.6 | F1.5b |
| `editing.risk.intelligence_stress_weight` | `0.5` | double, 0.0..1.0 (part of the trade-off strength that intelligence costs in Composure; tuned in playtest) | 11.6 | F1.5b |
| `editing.risk_behaviour.stress_threshold` | `-20` | int, -100..100 (stress threshold change) | 11.6 | F1.5 |
| `editing.risk_behaviour.loner_group_max` | `1` | int, 1..64 (largest group of a loner) | 11.6 | F1.5 |
| `editing.risk_behaviour.aggression_percent` | `30` | int, 0..1000 (aggression added, %) | 11.6 | F1.5 |
| `editing.jump.base_height` | `1.25` | double, 0.0..8.0 (blocks; tuned in playtest) | 11.6 | F1.5 |
| `editing.jump.per_gene` | `5.0` | double, 0.0..100.0 (height factor per gene fraction; tuned in playtest) | 11.6 | F1.5 |
| `editing.jump.max_height` | `4.0` | double, 0.0..16.0 (blocks; tuned in playtest) | 11.6 | F1.5 |
| `editing.immunity_immune_at` | `100` | int, 1..1000 (immunity % with no Poison time; tuned in playtest) | 11.6 | F1.5 |
| `colors.donor_tint_strength` | `0.6` | double, 0.0..1.0 (tint of a donor at the most share; tuned in playtest) | 11.6 | F1.5b |
| `colors.family_chance` | `0.5` | double, 0.0..1.0 (chance that a layer matches its lead layer) | 11.6 | F1.5b |
| `colors.family_hue_span` | `30` | int, 0..180 (degrees of hue each way) | 11.6 | F1.5b |
| `colors.lightness_step` | `4` | int, 1..50 (HSL lightness points each way) | 11.6 | F1.5b |
| `colors.min_difference` | `3.5` | double, 1.0..10.0 (ΔE00 between two layers) | 11.6 | F1.5b |
| `colors.max_draws` | `16` | int, 1..64 (color draws of one layer) | 11.6 | F1.5b |
| `needs.carcass_ticks` | `24000` | int, 20..2400000 (ticks that a carcass stays) | 11.9 | F2.1 |
| `needs.stamina_run_seconds` | `60` | int, 10..600 (seconds of running from full to empty) | 11.10 | F2.1 |
| `needs.band.hunger.wants` | `0.75` | double, 0..1 (part of the full hunger bar) | 11.10 | F2.3 |
| `needs.band.hunger.urgent` | `0.25` | double, 0..1 (part of the full hunger bar; at most the wants line) | 11.10 | F2.3 |
| `needs.band.thirst.urgent` | `0.25` | double, 0..1 (part of the full thirst bar) | 11.10 | F2.3 |
| `needs.band.stamina.wants` | `0.75` | double, 0..1 (part of the full stamina bar) | 11.10 | F2.3 |
| `needs.band.stamina.urgent` | `0.33` | double, 0..1 (part of the full stamina bar; at most the wants line) | 11.10 | F2.3 |
| `growth.enabled` | `true` | boolean | 11.9 | F2.1 |
| `growth.infant_fraction` | `0.25` | double, 0.05..0.95 (growth at which the animal has its infant size) | 11.9 | F2.1 |
| `growth.hatchling_health_share` | `0.08` | double, 0.01..1 (part of the adult's health) | 11.9 | F2.1 |
| `growth.hatchling_attack_share` | `0.08` | double, 0.01..1 (part of the adult's attack and armor) | 11.9 | F2.1 |
| `growth.hatchling_speed_share` | `0.6` | double, 0.01..1 (part of the adult's ground speed) | 11.9 | F2.1 |
| `movement.jump_gap_ticks` | `10` | int, 0..100 | 11.9 | F2.1 |
| `body.knockback_mass_zero_kg` | `10.0` | double, 0.1..10000 (kg) | 11.9 | F2.1 |
| `body.knockback_mass_full_kg` | `3162.0` | double, 1..1000000 (kg; must be above the zero mass) | 11.9 | F2.1 |
| `body.knockback_max_resistance` | `1.0` | double, 0..1 | 11.9 | F2.1 |
| `body.death_xp_cap` | `500` | int, 0..5000 (experience points) | 11.9 | F2.1 |
| `body.remains_min_growth` | `0.75` | double, 0..1 (0 turns the limit off) | 11.9 | F2.1 |
| `genes.agility.turn_rate_spread` | `0.3` | double, 0..0.6 | 11.9 | F2.1 |
| `genes.aggression.temperament_line` | `50.0` | double, 0..1000 (percent of aggression) | 11.10 | F2.3 |
| `genes.aggression.warning_cooldown_spread` | `0.3333333333333333` | double, 0..0.9 (part of the time at a gene of 100%) | 11.10 | F2.3 |
| `genes.aggression.notice_range_spread` | `0.15` | double, 0..0.9 (part of the range at a gene of 100%) | 11.10 | F2.3 |
| `genes.nocturnal.edge_shift_hours_max` | `2.0` | double, 0..6 (hours) | 11.10 | F2.3 |
| `genes.stress_tolerance.threshold_spread` | `15.0` | double, 0..50 (points at a gene of 100%) | 11.10 | F2.3 |
| `genes.stress_tolerance.drowsy_spread` | `0.25` | double, 0..0.9 (part of the chance at a gene of 100%) | 11.10 | F2.3 |
| `genes.stress_tolerance.retreat_ratio_spread` | `0.5` | double, 0..1 (added to the ratio at a gene of 100%) | 11.10 | F2.3 |
| `genes.stroll.energy_spread` | `0.3333333333333333` | double, 0..0.9 (part of the time at a gene of 100%) | 11.10 | F2.3 |
| `genes.stroll.aggression_spread` | `0.3333333333333333` | double, 0..0.9 (part of the time at a gene of 100%) | 11.10 | F2.3 |
| `genes.stroll.stress_tolerance_spread` | `0.3333333333333333` | double, 0..0.9 (part of the time at a gene of 100%) | 11.10 | F2.3 |
| `water.wade_speed_share` | `0.9` | double, 0.1..1 (part of the land speed) | 11.9 | F2.1 |
| `water.omega_cap` | `1.0` | double, 0.2..1.5 | 11.9 | F2.1 |
| `water.exit_gap_share` | `0.2` | double, 0.05..0.5 (part of the swim entry depth) | 11.9 | F2.1 |
| `water.exit_gap_min_blocks` | `0.25` | double, 0..1 (blocks) | 11.9 | F2.1 |
| `water.bank_toll` | `4.0` | double, 0..32 (path cost; 0 turns it off) | 11.9 | F2.1 |
| `water.swim_sprint_factor` | `1.5` | double, 1..1.5 | 11.9 | F2.1 |
| `water.calm_swim_drain_share` | `0.5` | double, 0.1..0.9 (part of the running drain) | 11.9 | F2.1 |
| `water.bank_search_radius` | `32` | int, 8..64 (blocks) | 11.9 | F2.1 |
| `water.bank_retry_ticks` | `200` | int, 20..2400 | 11.9 | F2.1 |
| `water.bank_resume_share` | `0.67` | double, 0.34..1 (part of the full stamina) | 11.9 | F2.1 |
| `water.swim_cost` | `8.0` | double, finite and above 0 (path price) | 11.9 | F2.1 |
| `water.wade_cost` | `1.0` | double, finite and above 0 (path price) | 11.9 | F2.1 |
| `path.danger_fire_cost` | `8.0` | double, finite and above 0 (path price) | 11.9 | F2.1 |
| `ai.path_budget_per_tick` | `4` | int, 1..1000 (path searches per dimension and tick) | 11.10 | F2.2 |
| `ai.path.invalidate_range_blocks` | `8.0` | double, 0..16 (blocks; 0 turns it off) | 11.10 | F2.2 |
| `ai.path.gate_lookahead_nodes` | `4` | int, 0..16 (path points; 0 turns the line-up off) | 11.10 | F2.2 |
| `ai.path.gate_align_blocks` | `3.0` | double, 0.5..8 (blocks) | 11.10 | F2.2 |
| `ai.stuck.snap_reach_blocks` | `1.5` | double, 0..4 (blocks) | 11.10 | F2.2 |
| `room.fill_cells_per_tick` | `1024` | int, 16..16384 (blocks of ground per dimension and tick) | 11.10 | F2.2 |
| `room.refill_gap_ticks` | `200` | int, 20..2400 | 11.10 | F2.2 |
| `room.share_per_adult` | `0.25` | double, 0..4 (part of the first adult's room; not used until F2.17) | 11.10 | F2.2 |
| `room.herd_cap_factor` | `4.0` | double, 1..16 (times the first adult's room; not used until F2.17) | 11.10 | F2.2 |
| `behaviour.hunt.sleep_prey_blocks` | `12` | int, 0..64 (blocks; 0 = no prey gets a sleeper up) | 11.10 | F2.3 |
| `sleep.offset_max_ticks` | `500` | int, 0..6000 (ticks; 0 = a species lies down together) | 11.10 | F2.3 |
| `sleep.baby_nap_ticks` | `3000` | int, 0..12000 (ticks; 0 = no nap) | 11.10 | F2.3 |
| `sleep.baby_night_extra_ticks` | `1500` | int, 0..6000 (ticks at each end of the longest sleep) | 11.10 | F2.3 |
| `pigment.common.show_chance` | `0.01` | double, 0..1 (chance that a lab clone shows one given common condition) | 11.6 | F2.4 |
| `pigment.common.carrier_chance` | `0.125` | double, 0..1 (chance that a lab clone carries one given common condition unseen) | 11.6 | F2.4 |
| `pigment.uncommon.show_chance` | `0.00303` | double, 0..1 (chance that a lab clone shows one given uncommon condition) | 11.6 | F2.4 |
| `pigment.uncommon.carrier_chance` | `0.05` | double, 0..1 (chance that a lab clone carries one given uncommon condition unseen) | 11.6 | F2.4 |
| `pigment.rare.show_chance` | `0.00125` | double, 0..1 (chance that a lab clone shows one given rare condition) | 11.6 | F2.4 |
| `pigment.rare.carrier_chance` | `0.025` | double, 0..1 (chance that a lab clone carries one given rare condition unseen) | 11.6 | F2.4 |
| `pigment.very_rare.show_chance` | `0.001` | double, 0..1 (chance that a lab clone shows one given very rare condition) | 11.6 | F2.4 |
| `pigment.very_rare.carrier_chance` | `0.01` | double, 0..1 (chance that a lab clone carries one given very rare condition unseen) | 11.6 | F2.4 |
| `pigment.biome_pull` | `0.5` | double, 0..10 (part by which fossils of a fitting biome raise a condition; 0 turns it off) | 11.6 | F2.4 |
| `pigment.combo_chance` | `0.002` | double, 0..1 (share of unedited lab clones that show two conditions or more) | 11.6 | F2.4 |
| `pigment.strength_min` | `0.6` | double, 0..1 (weakest look of a condition) | 11.6 | F2.4 |
| `pigment.strength_max` | `1.0` | double, 0..1 (strongest look of a condition) | 11.6 | F2.4 |
| `pigment.abundant_growth_min` | `0.2` | double, 0..1 (least growth of an abundant pattern) | 11.6 | F2.4 |
| `pigment.abundant_growth_max` | `1.0` | double, 0..1 (most growth of an abundant pattern) | 11.6 | F2.4 |
| `pigment.vitiligo_adult_chance` | `0.02` | double, 0..1 (chance over all the days of the window) | 11.6 | F2.4 |
| `pigment.vitiligo_window_days` | `10` | int, 1..1000 (first in-game days as an adult) | 11.6 | F2.4 |
| `pigment.vitiligo_stress_factor` | `2.0` | double, 1..10 (no effect until dinosaurs have stress) | 11.6 | F2.4 |
| `pigment.vitiligo_spread_days_min` | `10` | int, 1..1000 (in-game days) | 11.6 | F2.4 |
| `pigment.vitiligo_spread_days_max` | `40` | int, 1..1000 (in-game days) | 11.6 | F2.4 |
| `pigment.vitiligo_stop_chance` | `0.333` | double, 0..1 (chance that it stops before it has spread in full) | 11.6 | F2.4 |
| `pigment.chimera_chance` | `0.002` | double, 0..1 (chance per hatch) | 11.6 | F2.4 |
| `pigment.chimera_patchwork_chance` | `0.2` | double, 0..1 (chance that a chimera is a patchwork) | 11.6 | F2.4 |
| `pigment.donor_chance.axolotl` | `0.05` | double, 0..1 (leucistic chance of pink axolotl DNA at a full donor share) | 11.6 | F2.4 |
| `pigment.donor_chance.black_cat` | `0.05` | double, 0..1 (melanistic chance of black cat DNA at a full donor share) | 11.6 | F2.4 |
| `pigment.donor_chance.blue_parrot` | `0.05` | double, 0..1 (axanthic chance of blue parrot DNA at a full donor share) | 11.6 | F2.4 |
| `pigment.donor_chance.horse` | `0.05` | double, 0..1 (vitiligo chance of horse DNA at a full donor share) | 11.6 | F2.4 |
| `pigment.donor_chance.calico_cat` | `0.05` | double, 0..1 (chimera chance of calico cat DNA at a full donor share) | 11.6 | F2.4 |
| `look.yellow_tip_chance` | `0.1` | double, 0..1 (chance that a cloned Triceratops has yellow horn tips) | 11.6 | F2.4 |
| `vehicles.jeep.top_speed` | `28.0` | double, 5..44 (blocks per second on a road) | 11.12 | F4.3 |
| `vehicles.jeep.seconds_to_top_speed` | `8.0` | double, 0.5..30 (seconds from rest to 95 % of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.engine_trim` | `1.012` | double, 1..1.1 (factor on the pull of the engine) | 11.12 | F4.3 |
| `vehicles.jeep.reverse_share` | `0.3333333333333333` | double, 0..1 (part of the top speed in reverse) | 11.12 | F4.3 |
| `vehicles.jeep.braking` | `20.0` | double, 1..60 (blocks per second, each second) | 11.12 | F4.3 |
| `vehicles.jeep.hard_brake_share` | `0.5` | double, 0.1..1 (part of the top speed from which a brake leaves tire marks) | 11.12 | F4.3 |
| `vehicles.jeep.coasting` | `3.0` | double, 0..20 (blocks per second, each second, with no key held) | 11.12 | F4.3 |
| `vehicles.jeep.steering_sharpness` | `1.0` | double, 0.5..1.8 (1 = the full wheel angle in 4 ticks) | 11.12 | F4.3 |
| `vehicles.jeep.max_wheel_angle` | `34.0` | double, 10..45 (degrees) | 11.12 | F4.3 |
| `vehicles.jeep.grip` | `20.0` | double, 2..40 (blocks per second, each second, to the side) | 11.12 | F4.3 |
| `vehicles.jeep.drift` | `true` | boolean (the handbrake and a steering key start a drift) | 11.12 | F1.15 |
| `vehicles.jeep.drift_slide` | `38.0` | double, 10..50 (degrees) | 11.12 | F4.3 |
| `vehicles.jeep.drift_min_speed` | `0.4` | double, 0.1..1 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.drift_speed_loss` | `0.045` | double, 0..0.5 (part of the speed lost each second) | 11.12 | F4.3 |
| `vehicles.jeep.drift_small_ticks` | `20` | int, 1..200 (ticks of drift) | 11.12 | F4.3 |
| `vehicles.jeep.drift_full_ticks` | `40` | int, 1..200 (ticks of drift) | 11.12 | F4.3 |
| `vehicles.jeep.drift_boost` | `0.25` | double, 0.05..0.6 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.drift_boost_small_ticks` | `20` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.jeep.drift_boost_full_ticks` | `40` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.jeep.burnout_boost_ticks` | `20` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.jeep.slipstream_range` | `6.0` | double, 0..16 (blocks) | 11.12 | F4.3 |
| `vehicles.jeep.slipstream_half_width` | `2.0` | double, 0..16 (blocks to the side) | 11.12 | F4.3 |
| `vehicles.jeep.slipstream_ticks` | `30` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.jeep.slipstream_keep_ticks` | `40` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.jeep.slipstream_boost` | `0.15` | double, 0..0.6 (part of the top speed; this value is the server's, and no switch of a player changes it) | 11.12 | F4.3 |
| `vehicles.jeep.air_launch_max` | `0.7` | double, 0..1.4 (blocks per tick) | 11.12 | F4.3 |
| `vehicles.jeep.air_tilt_max` | `20.0` | double, 0..45 (degrees) | 11.12 | F4.3 |
| `vehicles.jeep.air_tilt_rate` | `2.2` | double, 0..10 (degrees per tick) | 11.12 | F4.3 |
| `vehicles.jeep.air_nose_drop` | `1.26` | double, 0..5 (degrees per tick) | 11.12 | F4.3 |
| `vehicles.jeep.bad_landing_degrees` | `30.0` | double, 5..90 (degrees) | 11.12 | F4.3 |
| `vehicles.jeep.bad_landing_speed` | `0.5` | double, 0..1 (part of the speed that is left) | 11.12 | F4.3 |
| `vehicles.jeep.downhill_hold` | `1.0` | double, 0..2 (blocks) | 11.12 | F4.3 |
| `vehicles.jeep.fall_safe_blocks` | `10.0` | double, 0..64 (blocks) | 11.12 | F4.3 |
| `vehicles.jeep.fall_damage_share` | `0.5` | double, 0..1 (part of the vanilla fall damage) | 11.12 | F4.3 |
| `vehicles.jeep.ground.road.speed` | `1.0` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.ground.road.grip` | `1.0` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.jeep.ground.grass.speed` | `0.9` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.ground.grass.grip` | `0.85` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.jeep.ground.dirt.speed` | `0.95` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.ground.dirt.grip` | `0.8` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.jeep.ground.sand.speed` | `0.7` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.ground.sand.grip` | `0.65` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.jeep.ground.mud.speed` | `0.7` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.ground.mud.grip` | `0.65` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.jeep.ground.ice.speed` | `1.0` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.ground.ice.grip` | `0.25` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.jeep.wade_speed_share` | `0.5` | double, 0..1 (part of the speed in shallow water) | 11.12 | F4.3 |
| `vehicles.jeep.deep_water_speed` | `4.3` | double, 0..20 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.hurt_speed` | `0.5` | double, 0.1..1 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.jeep.hurt_damage_min` | `4.0` | double, 0..100 (half hearts) | 11.12 | F4.3 |
| `vehicles.jeep.hurt_damage_max` | `20.0` | double, 0..100 (half hearts) | 11.12 | F4.3 |
| `vehicles.jeep.foliage_break_speed` | `4.0` | double, 0..44 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.foliage_slowdown` | `6.0` | double, 0..40 (blocks per second, each second) | 11.12 | F4.3 |
| `vehicles.jeep.push_speed` | `2.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.animal_push_speed` | `1.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.animal_nudge_speed` | `0.25` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.winch_range` | `24.0` | double, 0..32 (blocks; 0 = no winch) | 11.12 | F4.3 |
| `vehicles.jeep.winch_speed` | `3.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.winch_lift_speed` | `1.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.jeep.camera_distance` | `6.8` | double, 1..32 (blocks) | 11.12 | F4.3 |
| `vehicles.truck.top_speed` | `20.0` | double, 5..44 (blocks per second on a road) | 11.12 | F4.3 |
| `vehicles.truck.seconds_to_top_speed` | `10.0` | double, 0.5..30 (seconds from rest to 95 % of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.engine_trim` | `1.00001` | double, 1..1.1 (factor on the pull of the engine) | 11.12 | F4.3 |
| `vehicles.truck.reverse_share` | `0.3333333333333333` | double, 0..1 (part of the top speed in reverse) | 11.12 | F4.3 |
| `vehicles.truck.braking` | `13.0` | double, 1..60 (blocks per second, each second) | 11.12 | F4.3 |
| `vehicles.truck.hard_brake_share` | `0.5` | double, 0.1..1 (part of the top speed from which a brake leaves tire marks) | 11.12 | F4.3 |
| `vehicles.truck.coasting` | `3.0` | double, 0..20 (blocks per second, each second, with no key held) | 11.12 | F4.3 |
| `vehicles.truck.steering_sharpness` | `1.0` | double, 0.5..1.8 (1 = the full wheel angle in 4 ticks) | 11.12 | F4.3 |
| `vehicles.truck.max_wheel_angle` | `34.0` | double, 10..45 (degrees) | 11.12 | F4.3 |
| `vehicles.truck.grip` | `11.0` | double, 2..40 (blocks per second, each second, to the side) | 11.12 | F4.3 |
| `vehicles.truck.drift` | `true` | boolean (the handbrake and a steering key start a drift) | 11.12 | F1.15 |
| `vehicles.truck.drift_slide` | `38.0` | double, 10..50 (degrees) | 11.12 | F4.3 |
| `vehicles.truck.drift_min_speed` | `0.4` | double, 0.1..1 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.drift_speed_loss` | `0.055` | double, 0..0.5 (part of the speed lost each second) | 11.12 | F4.3 |
| `vehicles.truck.drift_small_ticks` | `20` | int, 1..200 (ticks of drift) | 11.12 | F4.3 |
| `vehicles.truck.drift_full_ticks` | `40` | int, 1..200 (ticks of drift) | 11.12 | F4.3 |
| `vehicles.truck.drift_boost` | `0.25` | double, 0.05..0.6 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.drift_boost_small_ticks` | `20` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.truck.drift_boost_full_ticks` | `40` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.truck.burnout_boost_ticks` | `20` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.truck.slipstream_range` | `6.0` | double, 0..16 (blocks) | 11.12 | F4.3 |
| `vehicles.truck.slipstream_half_width` | `2.0` | double, 0..16 (blocks to the side) | 11.12 | F4.3 |
| `vehicles.truck.slipstream_ticks` | `30` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.truck.slipstream_keep_ticks` | `40` | int, 1..200 (ticks) | 11.12 | F4.3 |
| `vehicles.truck.slipstream_boost` | `0.15` | double, 0..0.6 (part of the top speed; this value is the server's, and no switch of a player changes it) | 11.12 | F4.3 |
| `vehicles.truck.air_launch_max` | `0.7` | double, 0..1.4 (blocks per tick) | 11.12 | F4.3 |
| `vehicles.truck.air_tilt_max` | `20.0` | double, 0..45 (degrees) | 11.12 | F4.3 |
| `vehicles.truck.air_tilt_rate` | `2.2` | double, 0..10 (degrees per tick) | 11.12 | F4.3 |
| `vehicles.truck.air_nose_drop` | `1.26` | double, 0..5 (degrees per tick) | 11.12 | F4.3 |
| `vehicles.truck.bad_landing_degrees` | `30.0` | double, 5..90 (degrees) | 11.12 | F4.3 |
| `vehicles.truck.bad_landing_speed` | `0.5` | double, 0..1 (part of the speed that is left) | 11.12 | F4.3 |
| `vehicles.truck.downhill_hold` | `1.0` | double, 0..2 (blocks) | 11.12 | F4.3 |
| `vehicles.truck.fall_safe_blocks` | `10.0` | double, 0..64 (blocks) | 11.12 | F4.3 |
| `vehicles.truck.fall_damage_share` | `0.5` | double, 0..1 (part of the vanilla fall damage) | 11.12 | F4.3 |
| `vehicles.truck.ground.road.speed` | `1.0` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.ground.road.grip` | `1.0` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.truck.ground.grass.speed` | `0.9` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.ground.grass.grip` | `0.85` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.truck.ground.dirt.speed` | `0.95` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.ground.dirt.grip` | `0.8` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.truck.ground.sand.speed` | `0.7` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.ground.sand.grip` | `0.65` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.truck.ground.mud.speed` | `0.7` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.ground.mud.grip` | `0.65` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.truck.ground.ice.speed` | `1.0` | double, 0.1..1.5 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.ground.ice.grip` | `0.25` | double, 0.1..1.5 (part of the grip) | 11.12 | F4.3 |
| `vehicles.truck.wade_speed_share` | `0.5` | double, 0..1 (part of the speed in shallow water) | 11.12 | F4.3 |
| `vehicles.truck.deep_water_speed` | `4.3` | double, 0..20 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.hurt_speed` | `0.5` | double, 0.1..1 (part of the top speed) | 11.12 | F4.3 |
| `vehicles.truck.hurt_damage_min` | `4.0` | double, 0..100 (half hearts) | 11.12 | F4.3 |
| `vehicles.truck.hurt_damage_max` | `20.0` | double, 0..100 (half hearts) | 11.12 | F4.3 |
| `vehicles.truck.foliage_break_speed` | `4.0` | double, 0..44 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.foliage_slowdown` | `6.0` | double, 0..40 (blocks per second, each second) | 11.12 | F4.3 |
| `vehicles.truck.push_speed` | `1.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.animal_push_speed` | `0.5` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.animal_nudge_speed` | `0.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.winch_range` | `0.0` | double, 0..32 (blocks; 0 = no winch) | 11.12 | F4.3 |
| `vehicles.truck.winch_speed` | `0.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.winch_lift_speed` | `0.0` | double, 0..10 (blocks per second) | 11.12 | F4.3 |
| `vehicles.truck.camera_distance` | `13.4` | double, 1..32 (blocks) | 11.12 | F4.3 |
| `vehicles.push.full_resistance` | `0.95` | double, 0..1 (knockback resistance of an animal) | 11.12 | F4.3 |
| `vehicles.push.nudge_min_width` | `0.9` | double, 0..8 (width of an animal in blocks) | 11.12 | F4.3 |
| `vehicles.server_check.budget_ticks` | `10` | int, 1..10 (ticks of driving saved up for late packets) | 11.12 | F4.3 |
| `vehicles.headlight_dark_level` | `7` | int, 0..15 (light level) | 11.12 | F4.3 |

Notes:

- `FossilTable` joins species depth and biome percentages with piece weights and skeleton limits at data pack reload. See the [fossil set format](species-data-reference.md#fossil-set-files).
- `fossils.qualities.<quality>.dna_yield` gives the base percentage of a genome recovered from a fossil of that quality. `fossils.special_piece_yield_multiplier` scales that yield for special pieces. To keep custom yields from an older common file, copy those values to the server file. Clients use the server's values for fossil tooltips.
- The common file is a COMMON config. Both sides load it at game start. The server does not sync it to clients.
- The server file is a SERVER config. The game loads it when a server starts, and the server sends it to clients that join. A client uses the server's values, not its own file. A copy in a world's `serverconfig` folder overrides it for that world.
- A number outside its range is clamped to the nearest end of the range when the game loads the file. For example, `processor.base_run_time_ticks = -5` in the server file becomes `1`, and `100000` becomes `32767`. A value of the wrong type, for example a string, takes the default. A missing key or a missing file takes the default.
- `power.team_reborn_energy_bridge` applies on Fabric only. NeoForge ignores it. The game reads it at game start. When it is `false`, Nublar blocks exchange no energy with Team Reborn Energy blocks. Before M0.B00 this key was `compat.team_reborn_energy_bridge`.
- `size.use_scale_attribute`: when it is `true`, the scale attribute sets each dinosaur's size and its corrected base hitbox. It is on by default (lead, 2026-10-27). The game reads it once for each dinosaur, on the animal's first server tick, and saves the mode with the animal. A change applies to animals that spawn after the change. It also applies to animals saved before this port, which have no stored mode. An animal that has a stored mode keeps it.
- `machines.speed_factor` sets the speed of the Processor, Sequencer, Egg Printer and Incubator. The default of 1.0 keeps the times and costs below. The game divides the run time for the installed chip, drive or bulb by this factor and rounds to the nearest tick, with a minimum of one tick. It multiplies the FE per working tick and the Incubator's plant matter per minute by the factor. At 2.0 a four-minute extraction takes two minutes and draws 40 FE per tick instead of 20. A positive draw rounds to at least 1 FE. Below 0.5, rounding to whole FE can make a run cost up to about 20 % more or less.
  Above 1.0 the energy buffer grows by the same factor. If you lower the factor, the machine keeps the extra energy and accepts more only after its charge falls below the new capacity. The factor leaves `incubation.stall_death_minutes`, `incubation.arm_turn_interval_ticks` and `power.unpowered_run_ticks` unchanged.
- When the server reloads its common or server settings file, even an idle machine checks its rules again. For example, a Processor holding 200 mB of water can start when you lower the cost from 250 to 200 mB.
- All `processor.*` settings are in `config/projectnublar-server.toml`. The server runs the extraction and sends the run clock to the screen.
- `processor.base_run_time_ticks` sets the duration without a computer chip. `processor.run_time_ticks.<chip>` sets the duration with the iron, gold or diamond chip. The base duration also sets the reference speed for the shared power draw rule, even with a chip fitted.
- `processor.rounding` sets the DNA percentage stored on the finished tube. `NONE` keeps the calculated value. `HALF` rounds to the nearest 0.5 percentage point and `WHOLE` rounds to the nearest percentage point. Both round ties up. The result can be 0% and is capped at 100%.
- `processor.tank_buckets.<tier>` sets how much water the tank can accept, from 1 to 32 buckets at each tier. A smaller tank keeps water already stored above its new capacity. It accepts more only when there is room.
- `processor.water_per_run_mb` sets the water required to start and the amount charged at the end. At 0 the Processor can run dry. A cost above the current capacity prevents new runs once the stored water falls below that cost.
- `processor.filter_boost.<tier>` adds a fraction of the input yield with a filter of that tier. At 0 the filter adds no DNA, but the machine still needs a filter. At 10 the filter gives eleven times the input yield before the cap. Wear does not lower the bonus (D556). The dev filter uses the diamond bonus.
- `processor.filter_durability.<tier>` sets how many completed runs wear out a fresh filter. At 1 the first run breaks it. At 100000 it lasts 100000 runs. A filter already at or above a lowered limit keeps its bonus and breaks on the next completed run.
- `processor.byproduct_weight.<item>` sets the chance of one extra item per run. Each chance is that item's weight divided by the total. A weight of 0 removes the item from the roll and the space check. If all weights are 0, the run gives only the tube. At the maximum weight of 1000000, the item's chance still depends on the other weights.
- In M0.B00, `processor.base_run_time_ticks` was in the common file. The game ignores it there now. At the next start, the game removes the `processor` section from the common file and logs the key once. Set a changed value in the server file by hand.
- `scan.fence_sensor_interval_ticks` is the time between two scans of a dinosaur's electric fence sensor. The sensor finds electric fences that touch the animal. The game reads the value at each scan.
- `features.breeding`: when it is `false`, dinosaurs do not breed and do not pair up as mates. The data-load condition `projectnublar:feature_enabled` also reads it on both loaders: a recipe, loot table or advancement with that condition and `"feature": "breeding"` loads only while the switch is on. The server sends its value to clients that join. The game reads the file value once, at the first call that needs it, so a change applies after a restart, not after `/reload`.
- `worldgen.fossil_ore`: when it is `false`, no fossil ore generates in new chunks. The switch applies to new chunks only: chunks that generated before keep their fossil ore. The game reads the key each time it places a fossil vein. The placement modifier `projectnublar:config_switch` reads it, first in each of the three fossil vein placed features.
- `fossils.column_bottom_y`, `fossils.column_top_y` and `fossils.periods.<name>.length_my` make the fossil column. The game splits the column into one depth band per period, by period length, with the youngest period on top. Each period gets at least 1 layer. With the defaults, the bands are Carboniferous y -20 to 8, Jurassic y 9 to 36 and Cretaceous y 37 to 75. A species file with no `depth_min` and `depth_max` of its own takes the band of its `period`. If that `period` is not one of the three periods here, the species has no band. The game makes the split again at each data pack load (`/reload`). If the column has fewer layers than there are periods, the server log shows an error and no period has a band. Placement reads the column bounds live. After editing either bound, period length or period rarity in the common TOML, run `/reload` so worldgen uses the updated depth bands and rarity.
- `worldgen.amber_ore` applies to new chunks only. The amber placed feature checks this switch before it tries to place a vein.
- `fossils.ore_rarity` sets the base vein attempts per chunk. Period rarity and biome percentage apply to fossil veins. Amber uses its own rate in eligible biomes. `fossils.vein_size` sets the number of candidate block positions per vein. A rarity or size of 0 places nothing for that form.
- `fossils.exposed_vein_chance` sets the chance that a fossil vein or an Amber Ore vein moves to a cave wall in a new chunk (D591). At the default of 0.47, each buried vein has a 47% chance to seek the nearest suitable wall in its own chunk and depth band. This targets about 30 of 100 chunks with a fossil or Amber Ore touching air. At 0 no vein moves. Cave air must be below the surface of its column. Open sky does not count. A vein that already touches cave air or finds no suitable wall stays in place. A fossil vein seeks a wall in its own biome group and keeps its species, pieces, qualities and group. Amber Ore can move to any fossil biome group within its period band. Each Amber Ore block records the period and biome group where it lands. Blocks that do not fit at the wall stay at their original positions, so the block count stays the same with the shipped settings. A positive `discard_chance_on_air_exposure` can still discard exposed fossil blocks.
- `fossils.qualities.<quality>.weight` selects the base quality for a fossil vein. `fossils.quality_spread.same`, `.up` and `.down` weight each block's quality relative to that base. A zero total for either roll disables fossil vein placement.
- Before M0.B00 the keys were in `config/projectnublar-fossils.toml`. The game ignores that old file now. Move a changed value to its new key by hand.
- `power.run_cost_factor` and `power.machine_base_draw_fe_per_tick` are in the common file and set the power draw of the lab machines on the shared machine framework. A machine draws `machine_base_draw_fe_per_tick` FE per working tick at its base tier, unless the machine sets its own draw. The Processor uses this base draw. The Sequencer's sequencing job uses `power.machine_draw.sequencer.sequence`, and an SSD counts as tier 1. Its synthesis job uses `power.machine_draw.sequencer.synthesis.<chip>`, one key for each chip, and the three factors do not change it. An upgraded tier draws base draw × speed × factor, rounded to whole FE, where speed is the base run time divided by the tier's run time. The three factors are for tiers 1, 2 and 3, so each run costs 5, 10 or 15 % more energy with the defaults. A list that does not have exactly 3 numbers from 1.0 to 2.0 takes the default. A draw above a machine's energy buffer size is cut to that size, because the machine pays each tick from its buffer. An idle machine draws nothing.
- `power.machine_draw.sequencer.sequence` sets the FE per working tick for sequencing on a hard drive. An SSD draws the hard drive value × (hard drive seconds ÷ SSD seconds) × the tier 1 factor in `power.run_cost_factor`. The default draw is 20 FE per tick on a hard drive and 42 FE per tick on an SSD.
- `power.machine_draw.sequencer.synthesis.<chip>` sets the FE per working tick for synthesis with no chip (`base`) and with the iron, gold or diamond chip.
- An Egg Printer takes 10 minutes per egg with no chip. The iron, gold and diamond chips reduce this to 8, 6 and 4 minutes.
  Set these times with `printer.minutes.<chip>`. Use `base` for no chip.
  The four tiers use 20, 26, 37 and 58 FE per working tick by default. Set them with `power.machine_draw.printer.<chip>`.
  The printer uses these draw values independently of `power.run_cost_factor`. It applies the lab speed and limits the draw to its buffer capacity.
  The development chip prints in 10 ticks (0.5 s) and uses the diamond draw.
- Without a Leveling Sensor, an egg has a 10% chance to break when the print ends. Set the probability with `printer.break_chance`.
  Use 0 for no breaks or 1 for a break on every print without the sensor. An installed Leveling Sensor prevents all breaks.
- A successful print takes 16 bone meal from the 30-unit gauge by default. Set the cost with `printer.bone_meal_per_egg`.
  A failed print leaves the bone meal in the gauge.
- An egg incubates for 30 minutes with the base lamp by default. Warm, Warmer and Hot Bulbs reduce this to 25, 20 and 15 minutes.
  Set the base time with `incubation.minutes`. Each `incubation.bulb_scale.<lamp>` multiplies it. Use `base` for the built-in lamp.
  The four lamp tiers use 20, 25, 33 and 46 FE per working tick by default. Set these values in the common file with `power.machine_draw.incubator.<lamp>`.
  The dev bulb uses the hot tier's draw. The Incubator uses its own draw keys regardless of `power.run_cost_factor`.
- The Incubator holds 100 units of plant matter by default. A Small Container raises this to 150 and a Large Container raises it to 200.
  Set the limits with `incubation.plant_matter.<container>`. One item in `projectnublar:plant_matter` gives one unit.
  Each working Incubator uses `incubation.plant_matter_per_minute` times `machines.speed_factor` units per minute. Nine eggs use as much as one.
  At 0, the Incubator uses no plant matter. Eggs still need plant matter in the gauge to advance.
- An egg on the bed that does not advance for `incubation.stall_death_minutes` minutes dies.
- The arm turns an egg after it has incubated for `incubation.arm_turn_interval_ticks` ticks since its last turn. The default of 6,000 ticks is 5 minutes.
- `incubation.light_level.<lamp>` sets the light of a finished Incubator that has power. At 0 it gives no light.
  Set the Incubator's `incubation.*` keys in the server file.
- The server sends the `editing.*` settings to clients so the Edit page and the server check use the same values. Each slot threshold list must contain three whole percentages in ascending order, with ties allowed. An invalid list takes its default.
- `editing.base_min_share` sets the least share of the DNA mix that the base dinosaur keeps (D919). A donor slider stops where the base reaches this share, "+ Add donor" is closed there, and the server refuses an edit with less base. At 100 no donor can join the mix. At 0 the donors can take the whole mix. A mix that was stored with less base does not change when the world loads. The Edit tab shows it with each donor cut in proportion, and the next accepted edit stores that mix.
- The slider range changes in a straight line between the edit threshold and 100% DNA, rounded to a whole percentage point. The random-gene range and the added rabbit albino chance scale by the donor's share divided by `editing.donor_max_share`, up to the listed value.
- The risk curves use `s` equal to the total donor percentage divided by 50. The divider is fixed. Chicken and parrot DNA of every variant (the entity type tag `projectnublar:low_risk_donors`) counts with its share times `editing.risk.low_risk_share_factor` (D868): with the default, 50% chicken gives `s` 0.5. What these donors give a gene does not change. Each `per_share_squared` term is multiplied by `s²` and each `per_edit` term by the number of used edit slots. Each result is capped at 100%.
- The trade-off strength is the part of a gain that another gene pays. A speed gain lowers Energy, the stamina maximum, and not health (D869). An intelligence gain lowers Fertility by the full strength and Composure by the strength times `editing.risk.intelligence_stress_weight` (D867). At 0 intelligence costs no Composure.
- The `colors.*` keys set the colors of a clone. The server sends them to clients, so the preview on the Edit tab uses the same values as the hatch.
- `colors.donor_tint_strength` sets how far a donor shifts each layer that the player did not color (D878). The shift is this value times the donor's share divided by `editing.donor_max_share`, and it grows no more above that share. The shifts of all donors add up, to 1 at most. At 0 a donor does not change a color.
- `colors.family_chance` is the chance that a layer of a color family hatches in a color that matches its lead layer. `colors.family_hue_span` and `colors.lightness_step` set how far that color can be from the lead's color.
- `colors.min_difference` is the least color difference (CIEDE2000) between two layers of one animal. A clone draws a layer's color again when it is too close to another layer, at most `colors.max_draws` times. Then the game shifts the first color until it differs enough.
- When the mod's own species files cannot meet `colors.min_difference`, `colors.family_hue_span` and `colors.lightness_step`, the game uses the defaults of these three keys until the values are corrected, and the log gets one warning that names them. Correct the values in the file. The other `colors.*` keys keep your values.
- The `needs.*`, `growth.*`, `movement.*`, `body.*`, `genes.*`, `water.*` and `path.*` keys of the server file set how the body of a dinosaur works (F2.1). All defaults are start values, tuned in game. While the file is not loaded, the game uses the defaults.
- `needs.carcass_ticks` sets how long a carcass stays. The default of 24000 ticks is one in-game day.
- `needs.stamina_run_seconds` sets how many seconds of running empty a full stamina bar (D260). Until F2.4 only swimming reads it: a swim sprint drains stamina as running does. A calm swim drains `water.calm_swim_drain_share` of that (D755).
- `needs.band.*` sets the lines of the need bands (F2.3), as parts of a full bar. Below `wants` a dinosaur wants food or rest, and below `urgent` the need is urgent. At exactly a line it is still in the better band. An empty bar harms it. When `urgent` is above `wants`, the game uses the `wants` value for both, and the log gets one warning for each such need at each load of the file. Thirst has no `wants` key here: the species file sets that line with `uncomfortable_threshold`.
- `growth.enabled`: when it is `false`, each young dinosaur keeps its age. When you turn it on again, the animal grows on from that age.
- `growth.infant_fraction` sets the part of its growth time after which a dinosaur has its infant size (D959). The three `growth.hatchling_*_share` keys set what part of the adult's health (D485), attack and armor (D968), and ground speed (D960) a hatchling has.
- `movement.jump_gap_ticks` is the least time between two jumps of one animal (D754).
- `body.knockback_mass_zero_kg` and `body.knockback_mass_full_kg` set how mass protects a dinosaur from a push (D741). Up to the first mass a hit pushes it in full. From the second mass it has the resistance `body.knockback_max_resistance`. When the second mass is not above the first, both keys take their defaults and the log gets one warning at each load of the file.
- `body.death_xp_cap` sets the most experience that the death of one dinosaur gives (D967).
- `body.remains_min_growth` sets the growth above which a carcass leaves bones. At 0 every carcass leaves bones, also a newborn's (D961).
- `genes.agility.turn_rate_spread` sets how much the agility gene changes the turn rate (D757). At the default, a gene of 100% turns the animal 30% faster and a gene of -100% turns it 30% slower.
- The other `genes.*` keys set how the genes change what a dinosaur does (F2.3). A spread is the change at a gene of 100%. At -100% the change is as large the other way, and a stronger gene changes no more than that. The random difference between two clones of one genome has no part in it, so two dinosaurs with no edit and no donor behave the same. At a spread of 0 the gene does not change that value. A changed value reaches each dinosaur at the next moment that it uses it.
- `genes.aggression.temperament_line` is the aggression from which a dinosaur of a neutral species attacks also when it is fed. Until F2.19 it changes nothing in the game. The "more aggressive" risk behavior adds `editing.risk_behaviour.aggression_percent` to its aggression. `_basis`: D112, the lead's start value.
- `genes.aggression.warning_cooldown_spread` and `genes.aggression.notice_range_spread` set how much sooner an aggressive dinosaur warns again, and how much farther away it notices a player. At the defaults, 100% aggression makes the time between two warnings a third shorter and the distance 15% longer. Until F2.21 they change nothing in the game. `_basis`: D724, the lead's start values.
- `genes.nocturnal.edge_shift_hours_max` sets how far a nocturnal gene below 50% moves the bedtime and the waking time: later for a positive gene, earlier for a negative one. At 50% a dinosaur takes the sleep hours of the next kind of animal instead, for example those of `shifted_sleep_windows` in its species file. Where there is no next kind, its sleep hours move by the whole of this key. `_basis`: D112 and D1247, the lead's start value.
- `genes.stress_tolerance.threshold_spread` and `genes.stress_tolerance.drowsy_spread` set how much more stress a tolerant dinosaur takes, in points, and how much more often it gets drowsy. Until F2.5 they change nothing in the game. `genes.stress_tolerance.retreat_ratio_spread` sets how much stronger an attacker must be before it retreats. Until F2.21 it changes nothing in the game. `_basis`: D724 for the threshold, D722 for the other two, the lead's start values.
- `genes.stroll.*` sets how the genes change the day of a calm dinosaur. Energy makes it stand shorter between two strolls and stroll longer, aggression makes it stand shorter, and stress tolerance makes it stand longer. All three together make a stand at most half as long or twice as long. Two effects have no key: aggression also makes a stroll faster, and stress tolerance makes the looks around rarer. `_basis`: D1247, the lead's "up to a third". The limits of half and double and the two effects with no key are guesses.
- `water.wade_speed_share` sets the speed of a wading dinosaur as a part of its land speed (D383). `water.omega_cap` limits how stiffly the water lifts a swimmer to its float height (D742). `water.exit_gap_share` and `water.exit_gap_min_blocks` set how much shallower than the swim depth the water must be before a swimmer wades again (BD-15).
- `water.bank_toll` is an extra path cost at each step between land and water (D743). `water.swim_sprint_factor` sets the speed of a swim sprint. `water.bank_search_radius`, `water.bank_retry_ticks` and `water.bank_resume_share` set how far a tired swimmer looks for a bank, how long it waits before it looks again, and at what stamina it is no longer tired (D755).
- `water.swim_cost`, `water.wade_cost` and `path.danger_fire_cost` are the path prices of deep water, of shallow water and of a place beside fire (BD-34). A dinosaur prefers a path with a lower total. A value that is not a finite number above 0 takes its default, and the log gets one warning at each load of the file that names the key.
- The `ai.*` and `room.*` keys of the server file set how dinosaurs walk (F2.2). All defaults are start values, tuned in game. While the file is not loaded, the game uses the defaults.
- `ai.path_budget_per_tick` sets how many path searches all dinosaurs of one dimension start in one tick. A dinosaur that gets no search waits for its turn. A higher value makes large groups react faster and costs more server time.
- `ai.path.invalidate_range_blocks`: when a block changes this near to the rest of its path, a dinosaur looks for a new path. At 0 a changed block starts no new search.
- `ai.path.gate_*` sets how a dinosaur lines up with an open gate (BD-33): how many path points ahead it looks for the gate, from what distance it walks straight at the middle, and how far to the side of the middle it may be. At 0 path points it does not line up.
- `ai.stuck.snap_reach_blocks` sets how far a stuck dinosaur is moved to a free place when all else failed (BD-37). The place is at most 1.5 blocks above its feet, whatever the key says.
- `room.fill_cells_per_tick` and `room.refill_gap_ticks` set how fast the game measures the pens of one dimension, and the least time before it measures a changed pen again (BD-25).
- `room.share_per_adult` and `room.herd_cap_factor` set how much more room a bigger herd needs (D774): the part of the first adult's room for each further adult, and the limit for the whole herd as a multiple of the first adult's room. Until F2.17 the game does not use these two keys.
- `behaviour.hunt.sleep_prey_blocks` sets how near prey must be to get a hungry hunter up from its sleep (F2.3). It gets up for its whole get-up time and then chases that prey. When the prey is farther away again before that, it lies down again. A hunter whose hunger is urgent (`needs.band.hunger.urgent`) hunts in its sleep hours as at any other time, and this key does not count for it. `_basis`: a guess.
- `sleep.offset_max_ticks` sets by how much a dinosaur goes to bed and gets up earlier or later than others of its kind (F2.3). Each one draws its own number once, from minus this value to this value, and keeps it for life. A new value does not draw again. A dinosaur that drew more than the new value sleeps by the new value, until the key is higher again. `_basis`: D150, the lead's start value.
- `sleep.baby_nap_ticks` sets how long a baby dinosaur naps in the middle of its longest time awake. The baby of a species that sleeps from 16000 to 24000 naps round midday. `sleep.baby_night_extra_ticks` sets how much earlier its longest sleep starts and how much later it ends. `_basis`: D1247, the lead's start values.
- The `pigment.*` keys set how often a dinosaur hatches with a pigment condition, such as albino, melanistic or piebald, and how strong it looks (F2.4). All defaults are start values, tuned in game. While the file is not loaded, the game uses the defaults.
- `pigment.<rarity>.show_chance` is the chance that a lab clone shows one given condition of that rarity. `pigment.<rarity>.carrier_chance` is the chance that it carries the condition but does not show it. A young can get the condition from such parents.
- `pigment.biome_pull` sets how much fossils from a fitting kind of biome raise a condition. At 0.5, a condition is half as likely again when all of the DNA is from there. At 0 the biome changes nothing.
- `pigment.combo_chance` is the share of unedited lab clones that show two conditions or more. The other chances already give some of these animals, and the game adds only the rest.
- `pigment.strength_min` and `pigment.strength_max` set how strongly a condition colors an animal. `pigment.abundant_growth_min` and `pigment.abundant_growth_max` set how far the pattern of an abundant animal grows. `pigment.vitiligo_spread_days_min` and `pigment.vitiligo_spread_days_max` set how long vitiligo takes to spread. When a minimum is above its maximum, the game uses the minimum for both.
- `pigment.vitiligo_adult_chance` is the chance that a dinosaur gets vitiligo on one of its first `pigment.vitiligo_window_days` in-game days as an adult. `pigment.vitiligo_stress_factor` has no effect until dinosaurs have stress. `pigment.vitiligo_stop_chance` is the chance that the white patches stop before they have spread in full.
- `pigment.chimera_chance` is the chance that a dinosaur hatches as a chimera, with two looks on one body. `pigment.chimera_patchwork_chance` is the chance that these looks are mixed in patches and are not two halves.
- `pigment.donor_chance.<donor>` is what the DNA of that animal adds to one chance at a share of `editing.donor_max_share` or more. A lower share adds less. The pink axolotl adds to leucistic, the black cat to melanistic, the blue parrot to axanthic, the horse to vitiligo and the calico cat to chimera. The key for the rabbit is `editing.rabbit_albino_chance`.
- `look.yellow_tip_chance` is the chance that a cloned Triceratops hatches with yellow horn tips.
- The `vehicles.*` keys of the server file set how the Jeep and the truck drive (F4.3). `vehicles.jeep.<key>` is for the Jeep and `vehicles.truck.<key>` for the truck, with the same key names. The server sends these values to each player, and the client that drives uses them, not its own server file. The server loads the file again by itself when you save it, and a changed value then holds for every player, with no restart. The command `/reload` does not load this file. When `disableConfigWatcher` is on in the settings of NeoForge or of Forge Config API Port, a change needs a restart. All defaults are start values, tuned in game. While the file is not loaded, the game uses the defaults.
- The largest speed of a vehicle with a boost is 44 blocks per second, whatever the keys say.
- `top_speed` is the speed on a road (D1168). `seconds_to_top_speed` sets how long the vehicle takes from rest to 95 % of it, and `engine_trim` makes that time exact. `reverse_share` sets the top speed in reverse. `braking` and `coasting` are the speed that the vehicle loses each second with the brake and with no key held. A brake that starts above `hard_brake_share` of the top speed leaves tire marks under every wheel (D1172).
- `steering_sharpness` sets how fast the front wheels turn. `max_wheel_angle` limits the turn of a slow vehicle and `grip` the turn of a fast one. A vehicle at rest does not turn (D1165). The handbrake holds a stopped vehicle, whatever other key is held.
- `drift` turns the drift on or off for one vehicle (D1207). When it is `false`, the handbrake only brakes, also in a turn. The burnout start and the slipstream stay. A drift starts when the driver steers and holds the handbrake above `drift_min_speed`. `drift_slide` is how far the vehicle then turns sideways, and `drift_speed_loss` is what the drift costs. After `drift_small_ticks` of drift the handbrake gives the small boost when the driver lets it go, and after `drift_full_ticks` the full boost. Both add `drift_boost` to the speed, for `drift_boost_small_ticks` or `drift_boost_full_ticks`. A burnout start (gas and brake held at rest, then the brake let go) gives the same boost for `burnout_boost_ticks`.
- A vehicle is in a slipstream when the tail of another moving vehicle is at most `slipstream_range` ahead of its nose and less than `slipstream_half_width` to the side. After `slipstream_ticks` it gets `slipstream_boost`, and it keeps the boost for `slipstream_keep_ticks` after it leaves the slipstream. Boosts do not add up. `slipstream_boost` is the server's value and the same for every player: the switches `vehicles.slipstream_lines`, `vehicles.slipstream_sound` and `vehicles.slipstream_view` of the client file change only what one player sees and hears.
- `air_launch_max` limits how high a ramp throws a vehicle. In the air, gas and brake tilt the nose up to `air_tilt_max` by `air_tilt_rate` per tick, and the nose drops by `air_nose_drop` per tick. A landing that is tilted more than `bad_landing_degrees` against the ground leaves `bad_landing_speed` of the speed and does no damage. `downhill_hold` is how far the ground can drop under the wheels before the vehicle leaves it.
- Riders take no fall damage up to `fall_safe_blocks`. After a longer fall they take `fall_damage_share` of the vanilla damage (D1152).
- `ground.<ground>.speed` and `ground.<ground>.grip` are factors on `top_speed` and `grip` for road (building blocks and paths), grass, dirt, sand, mud and ice. Which block is which ground is set by the block tags `projectnublar:ground_road`, `ground_grass`, `ground_dirt`, `ground_sand`, `ground_mud` and `ground_ice`; a data pack can add blocks to them. A block in none of these tags counts as grass. On ice, `ground.ice.grip` is also a factor on both brakes: at `0.25` the foot brake needs four times the way to stop. No brake is weaker than `coasting`. In a turn on ice the tail comes out, by up to half of `drift_slide`. That is no drift: it charges no boost, and `drift` does not turn it off. `wade_speed_share` slows a vehicle in water less than 1 block deep. In water 2 blocks deep it crawls along the bottom at `deep_water_speed`. In water 3 blocks deep or deeper the engine stalls, and only a winch cable gets the vehicle out (D1206).
- A hit hurts from `hurt_speed` of the top speed on. The damage goes from `hurt_damage_min` at that speed to `hurt_damage_max` at top speed (D1163). Above `foliage_break_speed` the vehicle breaks leaves and vines, and each second of that takes `foliage_slowdown` off its speed, down to a little above `foliage_break_speed` (D1162). The block tag `projectnublar:vehicle_breakable` names the plants that it breaks beside leaves.
- `push_speed` is how fast the vehicle moves when another vehicle pushes it. `animal_push_speed` and `animal_nudge_speed` are how fast a heavy animal and an animal of about the size of a cow move it while it is parked (D1161). At 0 it does not move. `vehicles.push.full_resistance` is the knockback resistance from which an animal counts as heavy. A heavy animal also stops a moving vehicle as a wall does. `vehicles.push.nudge_min_width` is the width from which a lighter animal can move a vehicle a little.
- `winch_range` is the reach of the winch cable. At 0 the vehicle has no winch. `winch_speed` is the speed of the pull, and `winch_lift_speed` lifts the vehicle out of a hole (D1157). The hook holds on to another vehicle and to any block but air, water and lava. The truck has no winch: its three winch keys change nothing. `camera_distance` is the distance of the outside view.
- `vehicles.server_check.budget_ticks` is for players with a bad connection. The server checks that a vehicle does not go farther than it can. It saves up this many ticks of driving for packets that come late. The default is the highest value. With a lower value a changed client can jump less far, but a driver with a bad connection is set back more often. The owner of a single-player world is not checked for this.
- `vehicles.headlight_dark_level` is the light level below which the headlights of a vehicle with a driver go on by themselves. At 0 only the lights key turns them on.
- `sequencer.drive_seconds.hard_drive` and `sequencer.drive_seconds.ssd` set the seconds per sample on each drive. The defaults are 20 s and 10 s.
- `sequencer.synthesis_minutes.<chip>` sets the minutes of one synthesis run at normal lab speed with no chip (`base`) and with the iron, gold or diamond chip. The screen reads the run clock even when a slow run takes more than 32,767 ticks.
- `sequencer.ingredients_per_run.<ingredient>` sets what one synthesis run takes: water in mB, the others in units. One item is 1 unit, and a bone block is 9. A value above what the Sequencer holds with no tank upgrade counts as that limit, so a run is always possible and its use never changes with the tank upgrade.
- `sequencer.tank_buckets.<tank>` sets how many buckets of water the Sequencer holds with no tank upgrade (`base`) and with each tank upgrade. The game rounds the value to whole mB.
- `sequencer.tank_matter.<tank>` sets how many units the Sequencer holds of sugar, of bone matter and of plant matter, each, with no tank upgrade (`base`) and with each tank upgrade.
- `sequencer.syringe_damage` sets the damage in health points for a regular syringe draw. The default is 1.0. At 0 the draw deals no damage. Embryo draws always leave the animal unharmed.
- `power.basic_output_fe_per_tick` sets the Basic Generator's rated output and the FE that one burning tick makes. At the default of 200 FE per tick, one coal burns for 1,600 ticks (80 s) and makes 320,000 FE before buffer limits. The fuel keeps its furnace burn time when this key changes.
- `power.basic_buffer_fe` sets how much energy each Basic Generator can store. The game reads the value when it creates the storage and limits saved energy to that capacity on load. The default 20,000 FE lasts 100 ticks (5 s) at full default output. At 0, the generator burns fuel but stores and supplies no energy.
- `power.advanced_output_multiplier` multiplies `power.basic_output_fe_per_tick` to set the Advanced Generator's rated output and the energy it makes each burning tick. The defaults give 200 × 4 = 800 FE per tick.
- `power.advanced_fuel_multiplier` multiplies each fuel item's furnace burn time. With the default factor of 2, one coal burns for 3,200 ticks (160 s).
- `power.advanced_buffer_fe` sets the Advanced Generator's storage capacity. The default is 80,000 FE. Saved energy is limited to that capacity on load. At 0, the generator burns fuel but stores and supplies no energy.
- The three `power.conduit_loss` values are in ten-thousandths (1 = 0.01 %). Each machine uses the path with the lowest total loss from any generator offering energy, including a switched-off generator with charge left. Each copper block adds 0.25 % by default and each gold block adds 0.10 %. Generator blocks add nothing. The default cap limits a line to 50 % loss. It does not guarantee delivery when the offer is too small. Set both block values to 0 to turn off line loss.
- `power.overload_trips` lets a fully present network trip its generators when rated demand exceeds the rated output of generators that are on and have fuel. When `false`, a short supply is shared in the normal split order (section 11.11). Buffer room does not count as demand.
- `power.unpowered_run_ticks` sets how many working ticks a framework machine can pay from its own charge after the last real fill. The default is 100 ticks (5 s). At the limit the machine shows "No power" and keeps its progress. An actual fill from the network or an outside cable resets the saved count. Idle ticks and zero-draw ticks leave the count unchanged. A tick that starts with a full buffer can still run at the limit, including when the limit is 0. If the buffer cannot pay the draw, the separate 20-unpaid-tick rule applies.

## `config/projectnublar-client.toml`

| Key | Default | Type | Section 11 ref | Added by |
| --- | --- | --- | --- | --- |
| `config_version` | `4` | int, set by Nublar | — | F1.14 |
| `machines.renderer_view_distance` | `48` | int, 16..128 | 11.8 | F1.10 |
| `hover_box.enabled` | `true` | boolean | 11.8 | F1.10 |
| `hover_box.offset_x` | `8` | int, -200..200 | 11.8 | F1.10 |
| `hover_box.offset_y` | `8` | int, -200..200 | 11.8 | F1.10 |
| `status_display.enabled` | `true` | boolean | 11.8 | F1.10 |
| `status_display.range` | `12` | int, 1..32 | 11.8 | F1.10 |
| `names.full_species_names` | `false` | boolean | 11.1 | F1.1 |
| `screen.reduced_motion` | `false` | boolean | 11.8 | F1.4 |
| `screen.contrast` | `standard` | one of `standard`, `medium`, `high` | 11.8 | F1.4 |
| `render.bake_cache_size` | `32` | int, 1..512 (finished dinosaur skins) | 11.9 | F2.4 |
| `render.bake_edited_ceiling` | `128` | int, 1..512 (at least `render.bake_cache_size`) | 11.9 | F2.4 |
| `detail.added_gap_blocks` | `4.0` | double, 0..16 (blocks) | 11.9 | F2.4 |
| `debug.render_counts` | `false` | boolean (log the drawn dinosaurs) | 11.9 | F2.4 |
| `vehicles.body_movement` | `STRONG` | enum, OFF / LIGHT / STRONG / VERY_SOFT | 11.12 | F4.3 |
| `vehicles.driver_hands` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.driver_view_tilt` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.view_shake` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.view_recentre` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.fov_change` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.headlight_beam` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.headlight_soft_light` | `true` | boolean (soft, even light on the ground) | 11.12 | F4.3 |
| `vehicles.headlight_real_light` | `true` | boolean (real light on walls and animals, and on the ground; it moves in steps of 2 blocks) | 11.12 | F4.3 |
| `vehicles.headlight_cars` | `4` | int, 0..8 (vehicles with the soft light; the two nearest of them have the real light too) | 11.12 | F4.3 |
| `vehicles.tail_light_glow` | `true` | boolean (red glow of the rear lights) | 11.12 | F4.3 |
| `vehicles.drift_smoke` | `1.0` | double, 0..1 (part of the smoke) | 11.12 | F4.3 |
| `vehicles.tyre_marks` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.slipstream_lines` | `true` | boolean (lines of wind in a slipstream) | 11.12 | F4.3 |
| `vehicles.slipstream_sound` | `true` | boolean (sound of wind for the riders of a vehicle in a slipstream) | 11.12 | F4.3 |
| `vehicles.slipstream_view` | `true` | boolean (wider view in a slipstream) | 11.12 | F4.3 |
| `vehicles.key_list` | `true` | boolean | 11.12 | F4.3 |
| `vehicles.speed_display` | `true` | boolean | 11.12 | F4.3 |

Notes:

- The client file is a CLIENT config. Only the physical client loads it, at game start. A dedicated server does not make or read it. Each player sets their own value, and the server does not send it.
- `machines.renderer_view_distance` is how far away, in blocks from the centre of the machine's master cell, the shared renderer moves a machine's parts, for example the Sequencer's door while its screen is open. Farther away it draws the rest pose, with the dark look when the machine has no power. An idle Sequencer with its door shut draws as a normal block at any distance. The Processor always uses the renderer, and its parts stay still at every distance. A lower value costs less frame time where many machines work. The game reads the value each frame.
- `hover_box.enabled` shows or hides the hover box. When it is `true`, a player who looks at a lab machine or a generator for 5 ticks sees its name, its state and its installed upgrades near the crosshair. No box shows while a screen is open.
- `hover_box.offset_x` and `hover_box.offset_y` move the hover box. They are the distance, in GUI pixels, from the screen centre to the start of the box text. A negative value moves the box left or up. The box always stays on the screen. The defaults are start values for the playtest.
- `status_display.enabled` shows or hides the status panels. When it is `true`, each finished lab machine (all its parts placed) within `status_display.range` blocks of you shows a panel half a block above it: a power dot (a bolt, or a bolt with a slash when the machine has no power), each task's name, progress in percent and bar, and the top fault in red. The "Toggle status display" key (Controls, Project Nublar, unbound by default) switches this value and saves the file. It changes only your own view.
- `status_display.range` is how far away, in blocks from the centre of the machine's master cell, a lab machine on the shared framework shows its status panel. The game reads both status display settings each frame.
- `names.full_species_names` sets how species names show. When it is `false` (the default), you see the genus only, for example "Tyrannosaurus". When it is `true`, you see the full species name: Tyrannosaurus Rex, Brachiosaurus Altithorax, Dilophosaurus Wetherilli, Gallimimus Bullatus, Triceratops Horridus or Velociraptor Mongoliensis. The value applies everywhere a species name shows: animals, fossils, fossil ores, test tubes, eggs, tooltips, machine screens, and the server's messages when a dinosaur dies or breaks a fence. The game reads the value when it loads its language, so a change applies at the next resource reload (F3 + T), language change or restart. It changes only your own view: the server needs no setting, and each player sees the names in their own setting.
- `screen.reduced_motion` makes screen changes appear at once. Slides, fades and waves stop, the rings stand still and the glow holds steady.
- `screen.contrast` selects a fixed colour palette. Use `medium` or `high` for brighter dim text, borders, tracks and lines.
- `render.bake_cache_size` sets how many finished dinosaur skins the game keeps. When more different dinosaurs are in view, some show the plain colors of their kind. A higher value uses more video memory.
- `render.bake_edited_ceiling` sets how far that number can grow for dinosaurs with colors that a player chose or with a pigment condition. A value below `render.bake_cache_size` counts as `render.bake_cache_size`. When such a herd has been out of view for one minute, the skins above `render.bake_cache_size` go and their video memory is free again.
- `detail.added_gap_blocks` is a margin in blocks on each side of a distance at which a dinosaur changes its detail. A far dinosaur moves in fewer frames, and the margin stops it from switching to and fro.
- `debug.render_counts` logs every 600 frames how many dinosaurs the game draws, and how many it draws more than once in a frame. It changes no picture.
- The `vehicles.*` keys of the client file set what you see and hear of the vehicles (F4.3). They change only your own view. How a vehicle drives is in the server file.
- `vehicles.body_movement` is how much the body of a vehicle dips, leans and bounces (D1158). `OFF` also stops the shake of a running engine. The game takes the names in upper and lower case.
- `vehicles.driver_hands` shows your hands on the steering wheel in first person. `vehicles.driver_view_tilt` tilts your view a little with the vehicle, `vehicles.view_shake` shakes it at a landing, and `vehicles.view_recentre` turns it back to straight ahead a moment after you last moved the mouse. `vehicles.fov_change` widens your view at speed and in a boost. When it is off, `vehicles.slipstream_view` does nothing. The vanilla setting "FOV Effects" scales it too.
- `vehicles.headlight_beam` shows a beam in the air in front of headlights that are on. `vehicles.headlight_soft_light` shows a soft, even light on the ground in front of them (D1181). `vehicles.headlight_real_light` is real light on walls and animals, and on the ground (D1167). It moves in steps of 2 blocks. The soft light shows only for the `vehicles.headlight_cars` nearest vehicles with their lights on, your own one first. The real light comes from the two nearest of them only, because it costs the most: the game builds the land around each such vehicle again and again while it drives. With `vehicles.headlight_soft_light` off, only these two light the ground: the others then have only their lamps and the beam. At 1 only one vehicle has the two lights, at 0 there is neither. Turn `vehicles.headlight_real_light` off, or lower the number, when the game stutters at night near vehicles.
- `vehicles.tail_light_glow` shows a red glow at the rear lights and on the ground behind them (D1182). It is stronger while the driver brakes.
- `vehicles.drift_smoke` is how much smoke comes from tires and exhausts. At 0 there is none. `vehicles.tyre_marks` shows the marks of a drift and of a hard brake.
- A slipstream has three switches (D1179), and each player can turn each one on or off. `vehicles.slipstream_lines` shows the lines of wind, `vehicles.slipstream_sound` plays the sound of wind while you ride in the vehicle (you do not hear the wind of other vehicles), and `vehicles.slipstream_view` widens your view while the slipstream pulls your vehicle. For the sound only, turn the other two off. With `vehicles.slipstream_view` off, a boost after a drift or a burnout still widens your view. The extra speed is the same for everybody: `slipstream_boost` in the server file sets it.
- `vehicles.key_list` shows the list of the vehicle keys while your vehicle stands. `vehicles.speed_display` shows your speed in the corner of the screen while you drive, in blocks per second (D1170). The needle on the dashboard always moves.
- The volume of the engines has no key here: the vanilla sound sliders set it.
- You change the vehicle keys in the vanilla Controls screen, under "Project Nublar: Vehicles". On NeoForge, that screen marks the vehicle keys W, S, A, D, Space, C and H and the vanilla keys on them as shared, with yellow brackets. Both still work.

## For server owners

### How far the server sends dinosaurs

- The tracking range is how far the server sends a dinosaur to a player. It is not how far the player sees it: the client stops drawing an entity at a distance that grows with the entity's hitbox and with the Entity Distance video setting. Vanilla draws an entity up to 64 blocks for each block of its average hitbox size (the mean of its width, height and depth), times the render distance divided by 8 (at least 1, at most 2.5), times the Entity Distance setting. So a small or young dinosaur can be inside the tracking range but too far away to be drawn.
- A dinosaur is sent to a player when the player is within the tracking range of its species: 10 chunks (160 blocks) for all seven species. The view distance of the player also caps the range, and `view-distance` in `server.properties` caps the view distance of every player.
- The value is `tracking_range_chunks` in the species file, 1 to 32 chunks. A data pack can change it for each species. After a `/reload`, a dinosaur that is already in the world keeps its old range until its chunk loads again or it changes the dimension.
- On a dedicated server, the vanilla property `entity-broadcast-range-percentage` in `server.properties` scales the range of all entities, dinosaurs included. The default is `100`, which changes nothing. The game clamps the value to 10 to 1000. With `50`, a dinosaur with a range of 10 chunks is sent from 5 chunks away. With `200`, it is sent from 20 chunks away, or from the view distance of the player if that is smaller. At the default `view-distance` of 10, a value above `100` changes nothing for a species with a range of 10 chunks.
- In single-player and on a LAN host, the host's Entity Distance video setting scales the range instead, for every player of that world.

### Entity ids for the entity distance settings of other mods

Some mods have a setting that takes an entity id, for example Immersive Optimization, EntityViewDistance and Chloride. These are the Nublar ids:

- `projectnublar:tyrannosaurus_rex`
- `projectnublar:velociraptor`
- `projectnublar:dilophosaurus`
- `projectnublar:gallimimus`
- `projectnublar:triceratops`
- `projectnublar:brachiosaurus`

This page lists the ids only.

### Where each kind of setting lives

| Kind | Where | When it applies |
| --- | --- | --- |
| Common settings | `config/projectnublar-common.toml` | A restart always applies a change. Some keys apply sooner. The server does not send this file to clients. |
| Server settings | `config/projectnublar-server.toml` | The game loads it when a server starts. A copy in a world's `serverconfig` folder overrides it for that world. The server sends this file to clients that join. |
| Species data | `data/<namespace>/species/<species>.json`, in a data pack | After `/reload`. The keys are in [the species data reference](species-data-reference.md). |

### Updating settings

Stop the game or server before you replace a settings file. **If you paste a version 1 file in while the game runs, the loader corrects it without migration.** It can remove old keys before Nublar can move their values.

Each file has a `config_version` above the first section. Leave it unchanged. A file without this key counts as version 1. Version 2 doubles the default rate for Amber Ore in new chunks. In the common file, Nublar changes `fossils.ore_rarity.amber` from `0.2625` to `0.525` and keeps any other value. In the server and client files, only the version changes. Version 3 renames the common file's Advanced Generator settings to `power.advanced_output_multiplier`, `power.advanced_fuel_multiplier` and `power.advanced_buffer_fe` and keeps their values. It also drops `editing.morph_chance` of the server file, the old chance of an albino or melanistic clone. The `pigment` settings replace it and start at their defaults.

Version 4 puts 20 % fewer amber veins and 35 % fewer fossil veins in new chunks. Chunks that exist do not change. In the common file, Nublar changes these defaults and keeps any other value:

| Key | Old default | New default |
| --- | --- | --- |
| `fossils.ore_rarity.single_ore` | `1.593` | `1.03545` |
| `fossils.ore_rarity.small_cluster` | `0.791` | `0.51415` |
| `fossils.ore_rarity.skeleton_cluster` | `0.395` | `0.25675` |
| `fossils.ore_rarity.amber` | `0.525` | `0.42` |

Version 4 also makes the vehicles pull away more slowly and gives the Jeep a longer and faster winch cable. In the server file, Nublar changes these defaults and keeps any other value:

| Key | Old default | New default |
| --- | --- | --- |
| `vehicles.jeep.seconds_to_top_speed` | `4.0` | `8.0` |
| `vehicles.truck.seconds_to_top_speed` | `6.5` | `10.0` |
| `vehicles.jeep.winch_range` | `16.0` | `24.0` |
| `vehicles.jeep.winch_speed` | `2.0` | `3.0` |

The new switches `vehicles.jeep.drift` and `vehicles.truck.drift` come in as `true`. In the client file, only the version changes.

Nublar cannot tell an old default from the same number that you typed yourself: both change. To keep the old number, set it again after the update.

When an update raises the version, Nublar first saves the original beside the file, for example `projectnublar-server.toml.v1.bak`. It keeps the first backup for each old version. A renamed setting keeps its value. A new default applies only if the setting still has its old default. The log shows each changed setting and its old and new values.

If a file is missing from `config/`, Nublar can use a copy from the pack's default folder. A world's `serverconfig/projectnublar-server.toml` is updated only if it already exists. Without that file, the world keeps using `config/projectnublar-server.toml`.

### Wrong values

- A TOML number outside its range becomes the nearest end of the range. The three path prices (`water.swim_cost`, `water.wade_cost` and `path.danger_fire_cost`) have no range: a value that is not a finite number above 0 becomes the default.
- A TOML value of the wrong type becomes the default.
- A broken species file in a data pack takes the values of the mod's built-in file with the same name. A file that is not valid JSON is a broken file too. On NeoForge, a file whose `neoforge:conditions` block cannot be read, such as one with an unknown condition type, is a broken file. On each load, the server log gets one error line from the mod that names the broken file. For a file that is not valid JSON, the game also logs its own error line. A broken file with no built-in file is left out: only the `projectnublar` namespace has built-in files. A broken file is also left out when its built-in file fails too, or when another file for the same entity type loaded. A file that the mod loader skips because its load conditions are not met is not a broken file: the mod logs nothing for it and does not use the built-in file in its place.
- A species uses the fallback values only when no file for its entity type loaded. The first time the game reads that species after the load, the log gets one warning that names the species. The main fallback values are max health 200, attack damage 5, defense 2, speed 0.5, energy 200, hunger 100 and thirst 100, a group size of 1, active by day (diurnal), and no diet.
