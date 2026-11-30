# M0 exit gate: agent playtest result

Suggested session title: "M0 gate: lead's playtest of what agents cannot judge"

Date: 2026-11-30. Branch `m0.gate/agent-playtest` (local, not pushed), on top of `m0.b00/config-and-species-data` (PR Dumb-Code/Project-Nublar#72).
Process: `.agents/skills/run-package/SKILL.md`, "Agent playtest". Tests written by Codex (`gpt-6.2-sol`), reviewed by Fable, run on Fabric on a hidden desktop, pictures judged by Fable and `gpt-6.1-terra`.

## Result per gate line

| Gate line | Played by | Code checks | Pictures |
| --- | --- | --- | --- |
| 1. Machine chain, fossil to hatched T. rex | `MachineChainClientGameTest` (about 28 minutes) | Pass | 3 of 5 pass both judges; 2 splits |
| 2. Power and repair a fence | `FencePowerAndRepairClientGameTest` | Pass | 3 of 4 pass both judges; "powered" cannot be judged from a picture |
| 3. A Gallimimus herd forms and travels | `GallimimusHerdClientGameTest` | Pass | 2 of 3 pass both judges; 1 split |
| 4. Data pack and TOML as a server owner | headless dedicated servers, NeoForge and Fabric | Pass | not applicable |

No test found broken gameplay in a gate line. Every failure on the way was a mistake in a test, and is fixed.

What the code checks prove:

- **Machine chain:** four pristine skull fossils give four T. rex DNA vials; the Sequencer reaches a 100 % genome; the species choice and Begin go through the real client packet and button; synthesis gives a tube; the Egg Printer prints an egg; the Incubator makes progress; using the egg gives one live adult T. rex.
- **Fence:** the wire is strung with real crosshair clicks on both posts; posts and wires are powered after the generator is placed; a hand cut opens the bottom row; re-stringing post to post restores an intact, powered run.
- **Herd:** five animals form one herd with one leader, pass the halfway mark, travel at least 22 blocks, and all five regroup within 12 blocks of the finish.

## Pictures

Folder: `.claude/worktrees/m0-gate/build/playtest/M0.GATE/` (`round-5` for fence and herd, `round-2-chain` for the machine chain).

| Picture | Fable | Terra | Note |
| --- | --- | --- | --- |
| Fence, unpowered | Pass | Pass | |
| Fence, powered | Pass | Unjudgeable | A picture cannot show power: see findings 2 and 3 |
| Fence, wire broken | Pass | Pass | |
| Fence, wire repaired | Pass | Pass | |
| Herd, formed | Pass | Pass | Five animals, one crown |
| Herd, part-way | Pass | Pass | |
| Herd, arrived | Pass (narrow) | Fail | Judges disagree: the rear animals are 10 to 12 blocks behind the leader, and the 12-block rule cannot be measured in a still |
| Processor | Pass | Pass | |
| Sequencer | Pass | Pass | |
| Egg Printer | Pass | Pass | |
| Incubator | Fail | Pass | Judges disagree: see finding 4 |
| Hatched T. rex | Pass | Fail | Judges disagree: textured adult on the pad, but small in the frame |

## Findings about the game (not about the tests)

1. **Fence wires show a diagonal line** joining the two strands of each row, in every cell. It looks like stray geometry. Cause not established; not compared with 1.20.1. (`ElectricWireRenderer`)
2. **The Creative Generator has no texture.** It renders as the magenta-and-black cube, next to every machine and beside the fence. The block has no block state or art.
3. **A powered fence post looks the same as an unpowered one.** Known: backlog row F24 (F3.1).
4. **The Incubator screen shows no incubation progress.** A player cannot see that an egg is incubating; the green bar is only plant matter.
5. **A hand-broken wire loses its whole cell**, so the spool cannot patch that spot from the block below. Known: backlog row F10 (F3.1). A player can still repair by re-stringing post to post, which the test does.
6. **The herd does not close up on arrival.** The rear animals stop 6 to 11 blocks behind the leader.
7. The Sequencer does not mark which tab is open.
8. The Egg Printer panel has small unreadable marks at its top-left and no title (in the panel art).
9. The M0 egg hatches an adult-sized T. rex. Baby hatching is F1.9.
10. The low-security post's clickable outline sits to one side of its block (it moves there on the post's first tick).

## Left for a person

Only what agents cannot judge:

- **Machine chain:** putting items into the slots by hand, the Edit tab, the syringe on an animal, crafting and placing the egg, fitting machine parts; machine animations and sounds.
- **Fence:** a live wire hurts and knocks back; sparks and sounds; spool cost in survival; breaking a post.
- **Herd:** a herd that starts a journey on its own; walk and run clips with no sliding; the leader's call; spacing in motion.
- **Everything on the NeoForge client.** Client GameTests run on Fabric only.
- **The three judge splits** above (herd arrived, Incubator, hatched T. rex).

## Limits of this playtest

- The machine chain test sets some steps from the server side (slot inserts, the embryo syringe, the crafted egg, the egg's place on the bed). Its Javadoc lists them under "Not played by this test".
- The herd's journey start is staged with `LeaderJourney.beginRoam`.
- The machine chain pictures are from the round before the last picture fixes; the chain was not run again after them, to save 45 minutes. The two extra pictures the last fix added (Synthesis tab, finished egg) have not been taken.
- `tick sprint` has no effect under the Fabric client test runner, so the chain takes about 28 real minutes.
