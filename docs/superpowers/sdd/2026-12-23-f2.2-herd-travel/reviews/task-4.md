# Review of Task 4: split of `DinoGroup`

Result: no MUST FIX finding.

## Findings

1. NOTE. `Band.blocksFromSlot` (`S/Band.java` 166 to 174): "Shared names" says "to its slot now; NaN when it has none". After `endJourney` the layout and the trail stay (`endJourney` never cleared them, and a move may not start to), so a grazing member still gets the distance to its last slot of the old journey, not NaN. The report names this, `targetArcOf` does the same, and nothing in play calls the method. A caller must check `state()` or `journeyActive`, as `describe` does. For Task 19: its test "NaN with none" should cover a herd after a journey, or the Javadoc should name the case. Scene 3 of Task 30 ("after the end each stands within 1 block of its slot") may read exactly this last layout, so decide it there.
2. NOTE. `S/Band.java` line 12 and `S/JourneyState.java` line 79 have 101 columns. `spotlessApply` by the controller sets them right before the gate.

## Checked

- Files: the four classes exist with the parts that the task names. `rank` in `Band` is ruled by the controller. `ROW_ROOM_WINDOW` went to `Band`; it is not in the task's keep list and nothing else names it.
- `DinoGroup` keeps every public and package-private method and the interface `Roster`, `UNSET`, `MAX_EVALUATIONS_PER_TICK`, `STRAGGLER_LOG_MIN_TICKS`, the trail, centre, area scale, `BodyFit`, `HerdBodies`, the next ticks, the debug switch and the log text. `javap -package` of old and new differs only by `ROW_ROOM_WINDOW` (gone) and `blocksFromSlot` (new).
- Order of steps, read line by line against HEAD: `startJourney` (end of the old journey recorded with the old trail, then new record, pause, flags, trail, spots, order), `endJourney`, `remove` (set, fallback, spot, order, dirty flag, then the lead), `onLeaderChange` (depose, `recordEnd` before the trail and the last leader tick go, trail, layout, tick, flags, pause, centre; the wait count stays, as before), also `add`, `startDrag`, `becomeDrag`, `arrive`, `endPause`, `clearPause`, `takeDeposed`, `electLeader`. All the same.
- Compile: `javac` 25 with `-Xlint:all` on the five files, output in the scratch folder, against the last built classes and the merged 26.2 jar: no error, no new lint warning. Error Prone and NullAway were not run (NullAway checks only `@NullMarked` packages; this one is not).
- Tests: `DinoGroupTest` and `GroupManagerTest`, both unchanged by this task, run on the new classes with the JUnit launcher: 57 of 57 green.
- Old against new: 160,000 random calls (400 runs, two groups each, every changing method, also merge and an absent leader). After each call the result, every getter, `describe`, the trail and the layout were equal.
- `blocksFromSlot`: uses `TravelOrder.slot` as `HerdDebugVisuals` does, NaN with no layout, no place in the order, an empty trail, or a slot behind the tail. No call per tick.
- No new package pair (26 classes of the package import `Dinosaur` already), no line in `archunit-store`, no edit outside the file list, no new allocation per tick, no saved data, no block read.
