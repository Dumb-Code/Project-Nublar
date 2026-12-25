# Review of Task 1 of F2.2: species data

Verdict: no MUST FIX finding.

## Findings

None that counts.

NOTE (no work for Task 1): two comments still say that the step of an adult Brachiosaurus is 3.5 blocks, `ClimbOutGameTests.java:665` and `WaterGameTests.java:1148`. Both files belong to Task 8, which changes the step in the code.

## How it was checked

HEAD of the branch plus only the files of this task, in the scratch folder, with `javac` 25 and the JUnit launcher. No Gradle, no loader, no GameTest, no format or Checkstyle run.

- Main code (GameTest code of `common` too) and all unit tests compile with no error. The Fabric and NeoForge modules were not compiled; no file in them calls the changed constructors.
- The eight test classes of the task: 145 tests, 144 pass. The one failure is `SpeciesPagesTest.theFenceRowsFollowD536` (it expects 3.5, the page says 2.5), known, Task 8.
- All unit tests of `common`: 4,081 run, 16 fail. One is the test above. The other 15 are in `SequencerLookFilesTest` and `EggAssetFilesTest`, which read `tools/`, and the scratch copy had no `tools/`. `ArchitectureTest` passes and its store does not change.

## Lines of the task

- Six species files, each number against "The body", A1, A4, A6, A7/A13, A14, A15 and the ruling on the step: spine (5 values) and two trunk boxes (8 values) of each species, turning circle 5, 2, 2.5, 2.5, 4, 6, node cap 200 in all six, leaves (0.75, 0.75, 0.5, pass for three), logs (three species), step 2.5 (Brachiosaurus only), bands 24/12, 6/6, 5/5, gaps 12, 12, 16, `roams_freely` false for the three hunters, no pitch key. All equal. No other value changed, except the Gallimimus `group_size_max` 20 to 12.
- `_basis` notes: each changed block has its source, and the D numbers match A(n) = D(1099 + n). The Gallimimus note no longer says 20.
- Records and accessors equal "Shared names"; defaults: no limit, size = limit, gap 12, roams freely, radius 0, cap 200, pass at 0, no logs. The old constructors stay (6, 3 and 5 values) with the defaults.
- Ranges equal the task text; a limit below the size refuses the file and the built-in one loads. `NESTED_CODECS` has the three lines.
- Sample, key table and known key paths: every new key, nested ones with a note.
- Pages: Brachiosaurus 2.5 in the text and in the fence row, Gallimimus 6 to 12, the source cells of the hitbox row and the fence row on all six pages and in the template as "Species pages" of Task 8 says. The hitbox numbers did not change.
- Tests: each test that Step 1 names exists, with written numbers. `theProjectionBytesAreUnchanged` compares the sync bytes with and without the new keys and first proves that the two records differ.
- Edits outside the file list: none. No test removed or weakened. `SpeciesProjection` is untouched.
