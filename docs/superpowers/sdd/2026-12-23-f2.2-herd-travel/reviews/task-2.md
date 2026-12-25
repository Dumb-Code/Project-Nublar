# Review of Task 2: config keys of F2.2

Verdict: no MUST FIX.

## Findings
1. NOTE (group owner). `common/src/generated/resources/assets/projectnublar/lang/en_us.json` has no config screen name for the 22 new key parts (`ai`, `attention`, `companion`, `room`, `stuck`, `newcomer_radius`, ...). `NublarConfigTest.everyKeyAndSectionHasANameForTheConfigScreen` (line 918) fails until `:neoforge:runData` runs; seen in my run. `ModLangProvider.addConfigNames` makes the names by itself, so no code is missing. The report says "no language line" and does not name this step.
2. NOTE (group owner). After runData the section `ai` is called "Ai" on the config screen: `CONFIG_WORDS` in `neoforge/.../datagen/ModLangProvider.java:90` has no entry for `ai` (it has `dna`, `fe`, `ssd`). An entry `"ai", "AI"` fixes it. `Map.of` holds 10 entries now and takes no more, so it must become `Map.ofEntries`. The file is not in the list of Task 2.

## Checked
- 17 keys, each default and range against the task text, in `SpeciesCoreConfig`, in `SpeciesCoreConfigTest` (default, own loaded value, range, both limits) and in `docs/config-reference.md`: all equal.
  attention.newcomer_radius 16 (0..48), .newcomer_scan_max 8 (0..64); companion.pick_radius 16 (4..48), .together_radius 16 (4..48), .pick_candidates 8 (1..64), .pick_interval_ticks 200 (20..2400), .apart_ticks 24000 (0..2400000); ai.path_budget_per_tick 4 (1..1000); ai.path.invalidate_range_blocks 8.0 (0..16), .gate_lookahead_nodes 4 (0..16), .gate_align_blocks 3.0 (0.5..8), .gate_lateral_blocks 1.0 (0.1..4); ai.stuck.snap_reach_blocks 1.5 (0..4); room.fill_cells_per_tick 1024 (16..16384), .refill_gap_ticks 200 (20..2400), .share_per_adult 0.25 (0..4), .herd_cap_factor 4.0 (1..16).
- The backlog's F2.2 key table (`docs/plan/engineering-backlog.md` 4561 to 4566) and `ai.path_budget_per_tick` (6565) give the same defaults.
- `TravelKeys`: the 15 methods of "Shared names", same names and return types, each passes on to its own key. `share_per_adult` and `herd_cap_factor` have an accessor on the config only, as "Shared names" says.
- Page: 17 rows with "F2.2", and a line per key group below the table. The row tests of `NublarConfigTest` pass.
- Both new tests exist under the names of the task; the new keys are in the two named existing tests, which keep their names. No test removed or weakened.
- Values below and above a range: `ModConfigSpec.Range.correct` (NeoForge 26.2.0.93 sources) gives the nearest limit. NaN gives the default through `read`.
- No new package pair (`entity.dinosaur` names `config` already), no archunit store line, no edit outside the file list.

## Run (no Gradle; javac 25 and the JUnit launcher, output in the scratch folder)
- The three Java files compile with no error, against the class files of the baseline build and the Forge Config API Port jar. NeoForge and Fabric builds were not run; spotless was not run.
- `SpeciesCoreConfigTest`: all 11 pass. `NublarConfigTest`: 58 of 60 pass. One failure is finding 1. The other, `unknownWorldgenSwitchIsOn`, is an endless loop between two loggers of my hand-made classpath, not of the change.
- Three planted faults were each caught: a getter that reads its twin, a range with a wrong lower limit, a `TravelKeys` method that reads another key.
