# Task 1 report: species data of F2.2

State: done. Nothing was compiled or run (a builder runs no Gradle).

## What changed

- New: `A/BodySpine.java` (with `TrunkBox`), `A/LeafRule.java` (with `Mode`), `T/api/dinosaur/BodySpineTest.java`.
- `A/SpeciesData.java`: `Body.spine`; `Movement` with `turnRadiusBlocks`, `adultStepHeightBlocks`, `pathNodeCap`, `leaves`, `breaksLogsOnCharge`; `Group` with `bandLimit`, `bandSize`, `bandGapBlocks`, `roamsFreely`, `pitchOpenBlocks`, `pitchTightBlocks`. The old constructors (6, 3 and 5 values) stay, with the defaults. Three lines in `NESTED_CODECS`.
- `A/SpeciesValidation.java`: the ranges and the band rule. A broken file takes the built-in file (D436), as for every other rule.
- The six species files, each with its `_basis` notes; Gallimimus `group_size_max` 12.
- `docs/species-data-reference.md`, `docs/samples/species/example_species.json`, the six pages and `_template.md` in `docs/species/`.
- Tests: `SpeciesDataCodecTest`, `SpeciesValidationTest`, `ShippedSpeciesFilesTest`, `GroupCapacityTest`.

Form in the file: `body.spine.trunk` is a list of exactly two boxes, the front one first. A rule break names a box by its index: `body.spine.trunk[1].side`.

## Lines for owners of shared files

- Registry, GameTest, language, hook lines: none.
- Removed unit tests: none. New ones for `required-tests.txt` come by `:common:updateRequiredTests`.
- Task 8: `SpeciesPagesTest.theFenceRowsFollowD536` is red until it takes 2.5 for the Brachiosaurus. The pages name `MOVEMENT_BOX_HEIGHT` in the species classes, which Task 8 adds.
- Task 7: `GenomeGameTests` (about line 437) counts on a Gallimimus herd size of 20; so do herd tests in `HerdGameTests`. The file says 12 now.
- Later tasks: the reference table says "planned: F2.2" for each new key. The task that reads a key should put its class there. No task text names this.

## Points where the text left a choice

- "Every key is optional": `spine` as a whole is optional, but inside it all six keys are required, and so are the four of a trunk box, as in `spit_opening`. Half a body has no useful default. Both keys of `leaves` are optional (pass, 0).
- `group.band_size` with no `band_limit` still has to be 2 or more. With neither key the accessor gives 2; nobody reads it.
- The three files that do not break leaves write `"mode": "pass"`, though it is the default. The three herbivore files do not write `roams_freely`.

## Guesses

- `pitch_open_blocks` and `pitch_tight_blocks`: above 0 and at most 32. The plan gives no range. No built-in file sets them.
- The pitch, spine and band numbers in the sample file are examples.

## Cost

No cost per tick and none per animal: the records are read once per data load. The client gets the same bytes as before (`theProjectionBytesAreUnchanged`).

## Plan or backlog changes

None, apart from the "Read by" cells above. Nothing else is open.
