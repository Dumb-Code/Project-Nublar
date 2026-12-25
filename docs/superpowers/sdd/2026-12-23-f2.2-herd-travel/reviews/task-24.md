# Review of Task 24 (newcomer look)

Judged: `scratchpad/t24/tree1` against `scratchpad/t19/treeB`. `task-24-report.md` did not exist at the time of this review, so no claim of it is checked. Read, not run, unless a line says so. Game results come from the controller's Fabric runs `fast/t24tree1`, `t24treeM1`, `t24treeM2`.

Result: tree1 is not ready: 2 of its 6 new GameTests fail. Causes 1 to 3 are known and the builder changes them in its next tree. I found no other MUST FIX.

## MUST FIX, known, in work

1. **A member in a lane does not keep its body yaw.** `DinoBodyRotationControl.clientTick` / `wantedYaw`. The hold ends with the look, but `LookControl` turns the head once more in the next tick (its cooldown is still 1), and vanilla's body follow then takes the head's yaw. The body turns 1.33 degrees at the end of each look, and nothing turns it back. My copy of the three tick steps gives 1.333; the game gives the same: `amemberinalanelooksandkeepsitsbody` "Expected 2.0: was 3.3333335". The turn is above `TURN_STEP_DEGREES`, so the legs also step. A lying animal does not have this fault.
2. **`aMemberWithEightNearerMatesBetweenStillLooksAtTheNewcomer` fails** ("stands 134.03 degrees beside it"). The look runs, the turn does not end. Cause by reading (not proved by a run):
   - The leader stands 2.5 blocks north of the member. The trunk gap is 1.27 - 0.4 x size ratio, about 0.9, so it is under the hard minimum of 1.0 from the first tick.
   - `CrowdRelief.updateUnstack` starts after 10 ticks and runs 40. `overriding()` makes `wantsToMove()` true, so `turnsBody` is false. The member (id 36) begins its look at tick 16, so only the last ticks of the look turn it. That fits the 46 degrees that it turned.
   - **For the next tree:** turned to the newcomer, the gap to the leader would be 1.27 - 1.23 x ratio, about 0.2. With the new rule (no turn that brings a trunk under the hard minimum) this member can never face the newcomer from these places. The scene needs mates about 3.5 blocks or more away, not only new code. Eight mates still fit nearer than the newcomer. This changes a test's set-up, so the report must say it.
3. **`NewcomerLook.sees` can load a chunk.** It asks no `hasChunksAt` first. Narrow case: a merge, where an entrant and a resident both stand at the edge of the loaded land with a corner between them that is not loaded, or `attention.newcomer_radius` above 16. A normal join at radius 16 stays in the loaded chunks round the newcomer.

## NOTE

4. **For the lead: in normal play the look will seldom happen.** This is a gap of the plan's numbers, not of the code. `JoinGroup` lets an animal join from 24 blocks + 2 x its width (25.6 for a Gallimimus), and a groupless animal asks every 40 ticks. So an animal that walks up to a herd joins at more than 16 blocks from the nearest member. `joined` matches at that moment only, with radius 16, so nobody looks. It works for an animal that appears or becomes free near the herd (spawned, let go, grown past half). All GameTests place the newcomer inside 16 blocks and call the join step by hand, so none can show this. Ways out: a larger radius (the key goes to 48), or the match waits until the newcomer comes within the radius.
5. **One look per event, not one per entrant.** `joined` queues only the nearest newcomer that the resident sees. The task says "matched against the entrants of that event, at most 8 per resident" and "within the radius of an entrant and sees it looks at it once", which can also mean a look at each entrant. BD-18 part D, which the task names, has one (the nearest), so I count this as built to the design. The report must name the reading: after a merge of 8, a member looks at 1 of them.
6. **Two rules of the task have no test.** (a) A queued look goes before the look target and never writes or clears that memory. (b) A lying animal ignores an old look target. Without `!isDown(animal)` in `DinosaurLookAtTarget.hasLook`, or with a cleared `LOOK_TARGET`, all tests stay green. The task's test list does not ask for them. A lying member with an old `LOOK_TARGET` in `aMemberThatLiesAwake...` would cover both.
7. **`noMemberWalksForIt` can run out of time.** The join waits until all eight stand still for 20 ticks and needs 90 ticks after that, with `max_ticks` 800, so it must come by about tick 710. In the run of treeM2 the join came at about tick 743. There the fault itself makes members walk at the start, so this is a hint, not a proof. In tree1 the test passed. Ask for the tick of the join in the next run.
8. **A lying body can stay turned away from its yaw.** The body is now frozen from the first tick of the sit-down, on the server and on the client each at its own angle. An animal that sits down in the middle of a turn keeps that lag (20 to 30 degrees at full rate by `TurnEasing`'s own comment) for the whole rest, and turns it out when it gets up. The task asks for "does not move", so this is as written. For the playtest.
9. `Dinosaur.turnFromBody` (Javadoc): "Only the turn gate of the move control calls it" is no longer true; the body control calls it too. One line for the owner of `Dinosaur.java`.
10. For the hand-over: `ModGameTestProvider` is not changed in tree1. Its six entries and six environments lie only in `t24/prov.txt` and `t24/envs.txt` and must be in the report. `tree1/common/logs` is a leftover and must not go into the worktree.

## Each test against a fault (from the runs)

| Test | tree1 | Fails in |
| --- | --- | --- |
| `aGroupless...TurnsToItOnce` | passes | M1 (the member 18 blocks away looks) |
| `aMemberWithEightNearerMates...` | **fails** (2) | M1 (0 looks) |
| `aMemberThatLiesAwake...` | passes | M1 (the sleeper looks), M2 (the lying body turns) |
| `aMemberBehindAWallDoesNot` | passes | M1 (it looks) |
| `aMemberInALane...` (extra, for the line from Task 11) | **fails** (1) | M1 (turned to 180) |
| `noMemberWalksForIt` | passes | M2 (it walks to the newcomer) |

`NewcomerLookTest` and `DinosaurFieldsTest`: I ran both from `t24/out1`: 14 passed, 1 failed. The failure is `theScanStartsAtEverySpecies`, only because I started it outside a project folder (no `settings.gradle`). The four named unit tests are there; by reading, each fails with a changed cap, wait, spread or scan limit.

## Lines of the task checked

- Match against the entrants of the event, also for a merge and a new group (an animal is left out against itself); at most `newcomer_scan_max` sight tests per resident; 0 = off. No entity query (look-ups by id).
- Awake, radius, sight, 40 ticks, once. Spread by id over 20 ticks. At most 5 wait; 200 ticks. The fifth of a full queue starts by tick 179, so it is not lost.
- A standing member turns by `setYRot` with its ramp, and the legs step. In tight ground: head point only, but for finding 1. A lying one: the body stays still, on both sides.
- Asleep = down, not getting up, inside the sleep window. The stop rule is as the hook says (asleep, drinks, dead). `usesMemory(LOOK_TARGET)`; the memory is never written or cleared.
- Nothing saved; a row in `DinosaurFieldsTest`. The keys come through `TravelKeys`. The listener registers once in the static initialiser. The exact names and signatures are there.
- Cost: one test per call while the queue is empty. A join is residents x entrants distance tests plus at most 8 sight lines per resident, once. A merge of 50 into 50: 2,500 distance tests and at most 400 sight lines in one tick. The report must give this for 12, 20, 50 and 100.
- Package pairs: `S` -> `A`, `E`; `E` -> `S`; `E/ai/behavior/action` -> `E` (line 106 of the store): all allowed. I did not run `ArchitectureTest`.
- No test removed or weakened. Files outside the list: `Dinosaur`, `DinosaurFieldsTest`, `GameTestInit` and the generated JSON, all hook lines for Tasks 25 and 27.
- `docs/java-best-practices.md`: no break but for finding 9.

# Re-review

Judged: `t24/tree5`, the lines that differ from `tree1`, and `task-24-report.md`. Runs read: `fast/t24tree4` (all 10 pass: the 9 of this task and 1 other), `t24treeM1`, `M2`, `M4`. `tree5` = `tree4` less one log line of a test. I ran `NewcomerLookTest` on `out5`: 8 pass.

**No MUST FIX. Findings 1 to 3 are fixed, 4 to 10 are fixed or named in the report.**

- 1 (lane): the hold goes on for one tick after a held look (`heldBefore`). M4 without it fails with the old 3.33.
- 2 (eight mates): the mates stand 4 blocks away, eight of them still nearer than the newcomer (15). No check is weaker. M1 ran with the old scene; by reading it is still red with the new one, because the newcomer is the ninth nearest there too.
- 3 (chunk load): `hasChunksAt` over the rectangle between the two, before the sight line. No test covers it.
- 6 and 7: the two new look-target tests are red in M4. The join of `noMemberWalksForIt` came at tick 331 (in the log), and the limit is 1,000.
- New rule "no turn into a mate": the report names it as going beyond the task text. Its test is red in M4 (gap 0.25 under the least).

## NOTE

11. **Two mates that turn toward each other in the same tick can still come under the least gap.** `hasRoomForStep` tests its own next step against the snapshot of this tick, in which the other animal has not turned yet. So the pair can end up to one step of the other too near: about 0.14 blocks for a Gallimimus at 10 degrees per tick (calculated). `crowdedBy` has no tolerance, so after 10 ticks the lower rank steps aside. It needs a newcomer between two members that stand closer than about 3.3 blocks, so it is rare. The test has a leader with no AI, so it cannot show this. A small margin in `keepsGap` would close it.
12. `NEAR_BLOCKS` 8 fits two adult Brachiosaurus at size ratio 1 (7.2). Above a ratio of about 1.14 for both, the search is too short by the rest. I did not check whether the size gene reaches that.

## Claims of the report

- Right: the table of runs, the hook lines (they match tree5), the nine test entries, the environments in `CLOCK_ENVIRONMENTS` (the JSON has `growth_clock`), the cost table (counted again from the loops), the change of the test scene, the reading "one newcomer per merge", the join distance against the radius of 16.
- Not checked by me: "42 unit tests, `ArchitectureTest` among them" (I ran only `NewcomerLookTest`) and the formatter.
- Open, as the report says: NeoForge has not run, and the wide comparison of the herd tests has not run. That one matters: members now turn when a herd forms.
