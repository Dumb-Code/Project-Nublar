# Task 4 report: split of `DinoGroup`

Status: done, not compiled (no Gradle for builders). In game: nothing changes.

## Move map

| From `DinoGroup` | To |
| --- | --- |
| `capacity`, `members`, `leader`, `leaderChanged`, `deposed`; the bodies of `leader`, `challenge`, `takeDeposed`, `depose`, `electLeader`; the lead contest of `add` | `HerdRoster` |
| `state`, all journey flags, target, settle time, wait count, straggler flags and log ticks, pause, spread, tired marks, end record, path end, drag, last leader position and drag direction, `grazePinned` | `JourneyState` |
| `spots` and its view | `GrazeSpots` |
| `travelOrder`, `orderDirty`, target arcs, lane offsets, layout tick and head arc, `roomAt`, `ROW_ROOM_WINDOW`, the steering cap counter, the `FallbackBudget` | `Band` |
| Interface `Roster`, `UNSET`, `MAX_EVALUATIONS_PER_TICK`, `STRAGGLER_LOG_MIN_TICKS`, trail, area centre and scale, `BodyFit`, `HerdBodies`, next journey and graze ticks, debug switch, log text | stay in `DinoGroup` |
| `add`, `remove`, `startJourney`, `becomeDrag`, `arrive`, `endJourney`, `endPause`, `clearPause`, `onLeaderChange` (each touches several parts) | the sequence stays in `DinoGroup`, same step order |

- Every public and package-private method of `DinoGroup` is still there with the same signature (compared by script). Contract Javadoc stays on `DinoGroup`; field and code comments went with their code.
- `rank` is in `Band` (it needs the travel order), not in `HerdRoster` as the file list says ("members, leader, rank, capacity"). `DinoGroup.rank` is unchanged for callers.
- `HerdRoster` tells `DinoGroup.onLeaderChange` through a callback, so the reset steps stay in `DinoGroup`.
- An asymmetry of the old code is kept: `endJourney` clears the wait count, a leader change does not.

## One addition (from "Shared names")

`public double DinoGroup.blocksFromSlot(Dinosaur member)`: horizontal distance to the slot of the latest layout (`TravelOrder.slot`, the lane clamped by the side room). NaN with no slot, and NaN when the slot lies behind the trail's tail, as `HerdDebugVisuals` treats it. Nothing in play calls it. After a journey it still reads the last layout, as `targetArcOf` does.

It has no unit test: this task lists no test file and `DinoGroupTest` must stay unchanged. Proposal for `BandTest` (Task 19 creates it), or now if the controller allows the file: a trail with points at x = 0 to 10, one follower, one layout; `Band.blocksFromSlot(id, slotX, slotZ + 3)` is 3.0; with only the first trail point it is NaN.

## Others

- Registry, GameTest, language and hook lines: none. Removed unit tests: none. Guessed values: none.
- Cost for 12, 20, 50 and 100 animals: as before; each call has one more method call and no new per-tick allocation. `rank` and the slot look-ups stay list searches until Task 20.
- Plan and backlog changes: only the place of `rank` (above).
- Not run: compile, `spotlessApply` on the four new files, `DinoGroupTest`.
