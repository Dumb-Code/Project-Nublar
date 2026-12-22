# swim: swimming loop

**Open rows:** Tyrannosaurus: To check in game (`swim`: 14 of 35 bones not in the model). Velociraptor: Needs export (Nublar: use the jptlw file `swim`; the mod `swim` misses 16 of 36 bones) and Needs conversion (Sorna: JP3 file `swim`, 16 of 36 bones not in the JP3 model). Triceratops: Needs conversion (`swim`: 18 of 34 bones not in the model). Brachiosaurus: To check in game (`swim` has no length set; check that it loops) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the animal moves in deep water ("Animations, sounds and visual effects per species" "Why each clip is needed": walk, run, swim for movement, chase, flight).
**Length and loop:** loop. House swims: T. rex 6 s, Velociraptor 4 s, Dilophosaurus 1.67 s, Triceratops 4 s, Gallimimus 1.5 s, Brachiosaurus no length; the T. rex, Triceratops and Brachiosaurus clips key bones at 0 s only and drive the rest with string channels (59, 68 and 42) (`research_notes/Animation clip references/01_house_numbers.md`). Reference leg cycles: big theropod about 2.2 s, one leg fully back 1.1 s after the other (`documentaries-pp-rex-swim-01` 2.5 and 3.6 s; arithmetic); blocky raptor 1 s (`minecraft-up-velociraptor-swim-01`); blocky Triceratops 2 s (`minecraft-up-triceratops-swim-01`); blocky sauropod a 15.7 s file (`minecraft-fa-brachiosaurus-swim-01`).

## Beats

Entry for context: as a big theropod moves into deep water, the waterline climbs from the chest (2.35 s) to the cheeks (6.9 s), and the last ridge of the back goes under at 12.05 s (`films-reb-rex-swim-01`, across camera cuts). The loop below starts after that.

**Big biped (Tyrannosaurus).** Times from the first underwater frame of `documentaries-pp-rex-swim-01` (2.5 s = 0).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| Whole loop | head | Muzzle glides at a nearly constant height at the surface (same record 0 to 2.5 s). Back and raised head cross the surface together (same record 5.1 s). | — |
| 0 | first hind leg | First foot trails behind the hip, fully back; the other knee is bent (same record 2.5 s). | — |
| 0.45 to 1.1 | second hind leg | First leg folds forward; the second foot reaches back and lies nearly parallel to the tail at 1.1 s (same record 2.95 to 3.6 s). | — |
| 1.1 to 2.45 | first hind leg | The feet change places under the hips at 1.8 s; the folded foot opens again at 2.45 s (same record 4.3 and 4.95 s), closing a cycle of about 2.2 s (arithmetic). Left and right strokes may differ in length (`science-ezquerra-theropod-swim-01`: 2.43 m against 2.71 m). | Tail curves gently behind the hips (`documentaries-pp-rex-swim-01` 4.3 s). |

**Small biped (Velociraptor).** Times from the blocky raptor; cycle 1 s.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.375 | one leg | Lower leg folds to +90° at 0.375 s, then strokes back (`minecraft-up-velociraptor-swim-01`). | Head −12.5° at 0.04 s (same record). |
| 0.375 to 0.875 | other leg | Other lower leg reaches +90° at 0.875 s: legs half a cycle apart (same record). | Neck +12.5° at 0.46 s: head and neck peak at different points (same record). |
| Surface | back, neck | The back sits at the waterline with the neck upright and the head lifted. The neck angles forward and the snout reaches its farthest point, then the neck straightens within 0.9 s (`gapfill-guardian-cassowary-swim-01` 6.05 to 6.95 s). The head stays lifted as the back comes up again (same record 7.85 s). | Arms out ±60° roll at 0.37 s (`minecraft-up-velociraptor-swim-01`). |

**Heavy quadruped (Triceratops).** Times from the blocky Triceratops; cycle 2 s.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0.5 | left hind | Left hind strokes back to −30° (`minecraft-up-triceratops-swim-01`). | Jaw 25° at 0.5 s, head +10° at 0.58 s (same record). |
| 0.75 | right fore | Right fore −30°, 0.25 s after the left hind (same record). | Body −12.5° at 0.75 s, neck +10° at 0.92 s (same record). |
| 1.5 to 1.75 | right hind, left fore | The other diagonal: right hind −30° at 1.5 s, left fore −30° at 1.75 s (same record). | Tail ±15° (same record). |
| Live check | legs | Legs stay bent and cycle below the body; one forefoot lengthens down while another tucks; a rear foot trails late (`science-underwater-elephant-swim-01` 3.67 to 5.33 s, first-pass time). | Body moves between the strokes (`science-pachyderm-rhino-swim-01`, inference in the record). |

**Sauropod (Brachiosaurus).** Times from the blocky sauropod file (15.7 s).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 4.4 | right foreleg | Foreleg sweeps +40° → −19.7° at 1.6 s → +60° at 4.4 s; the two fore knees swap −90° and −10° at 2.75 s (`minecraft-fa-brachiosaurus-swim-01`). | Lower body −13° and tail2, tail3 +15° at 3.3 s (same record). |
| 4.4 to 15.7 | forelegs | Slow alternating sweeps; knees swap back at 13.1 s (same record). | Head −22.5° at 13.1 s (same record). |
| Idea | hind body | Hindquarters float while the forelegs walk the bottom (`parksims-pkwiki-brachio-swim-01`, tier C). | — |

## Open first

Two video records per body class, best first, then the blocky files.

- **Big biped (Tyrannosaurus):** 1. `documentaries-pp-rex-swim-01` (A, frames, re-timed): hind-leg paddle under a gliding head; read the two legs 1.1 s apart. Camera cuts: head and feet are never in one shot. 2. `films-reb-rex-swim-01` (A, frames, re-timed): the waterline climbing chest to cheeks, then the back going under. No leg strokes visible.
- **Small biped (Velociraptor):** 1. `gapfill-guardian-cassowary-swim-01` (B, frames, re-timed): back at the waterline; neck reach and straighten in a wave. Feet under water: no stroke timing. 2. `science-pond-emu-swim-01` (B, frames): back and neck at different angles at the surface. Feet invisible; first-pass times.
- **Heavy quadruped and sauropod:** 1. `science-underwater-elephant-swim-01` (A, frames, checked_by opus): heavy body with bent legs cycling below. The camera drifts; no four-foot phase. No second video record exists for these classes (the rhino record is a page).
- **Blocky files:** `minecraft-up-triceratops-swim-01` (A, file): four-limb order with diagonals 0.25 s apart; expression-driven. `minecraft-fa-brachiosaurus-swim-01` (A, file): slow foreleg sweeps. `minecraft-up-velociraptor-swim-01` (A, file): two-leg paddle and head-neck offset.

## Numbers from blocky rigs

- Lengths: 4 s with 16 to 17 driven bones (`minecraft-up-triceratops-swim-01`, `minecraft-up-velociraptor-swim-01`); 15.7 s with 16 keyed bones (`minecraft-fa-brachiosaurus-swim-01`).
- Body −7.5° to −13°; neck +10° to +12.5°; head −12.5° to −22.5°; tail ±10° to ±15°; legs −30° (Triceratops), lower legs +90° (raptor), forelimb +60° to −19.7° (sauropod) (same records).
- Weak: the two Unusual Prehistory swims have no time keys; their beats come from expressions, so read the file before copying.
- House, numbers only: Dilophosaurus `swim` 31 bones, neck 22.9°, tail 17.3°; Gallimimus `swim` 32 bones, body 12.6°, tail 29° (01_house_numbers.md).

## Species notes

- **Tyrannosaurus:** to check in game, not to remake. Hind legs `thighLeft` to `footLeft` hang from `root`.
- **Velociraptor:** Nublar export from the jptlw file; Sorna conversion on the JP3 model. The tail is stiff up and down and bends sideways (`research_notes/Animation resources and tools for Beta/06_movement_science.md`): its wave is yaw.
- **Triceratops:** conversion of the existing clip; legs hang from `Root`. The heavy head and frill sit at the surface (inference).
- **Brachiosaurus:** check that it loops. Front legs hang from `hips` (D342); neck1 to neck7 can keep the head above the water (`films-jp1-brachio-herd-lake-01`, tier C idea).

## Code layers

Footfall bounce and feet-on-ground must not act in water (code; D347, "Species core"). Splash rings start where a leg, the snout or the tail crosses the surface, and a fast part makes a bigger splash (D339): the stroke speed shows in the water. Tail lag (D403), head look (D333) and breathing (D338) stay on.

## Faults to avoid

- Both legs stroking on the same key: the references keep them half a cycle apart (`documentaries-pp-rex-swim-01`, `minecraft-up-velociraptor-swim-01`).
- A head that bobs with every stroke: the references glide level (`documentaries-pp-rex-swim-01`, `films-reb-rex-swim-01`).
- A walk cycle under water with planted-foot poses: the references paddle with no foot loaded (`science-underwater-elephant-swim-01`); feet-on-ground and footfall bounce are off in water (D347).
- Head and neck peaking on one key: the blocky raptor peaks the head at 0.04 s and the neck at 0.46 s (`minecraft-up-velociraptor-swim-01`; rule 2).
- Evenly spaced keys with no hold in the stroke (rule 15).
- Folded legs poking through the belly in the tuck (guide section 6: no part through the body).

## Gaps

- No verified dinosaur swim cadence (`research_notes/Animation clip references/07_science.md`, Gaps); the 2.2 s T. rex cycle is a documentary choice read across a camera cut.
- No live animal shows head and stroking legs in one shot; the link between head glide and leg stroke is inference.
- No live sauropod or ceratopsian swim; the quadruped beats rest on an elephant and blocky files.
