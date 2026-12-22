# jump: jump and fall

**Open rows:** Velociraptor: Needs export (Sorna JP3 file `jump/fall`, bones match; the Nublar `jump/fall` is Done). Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus: Missing (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the animal jumps up a ledge or falls from one, and with the jump gene ("Animations, sounds and visual effects per species" "Why each clip is needed": Jump / fall).
**Length and loop:** the house `jump/fall` clips loop one held airborne pose: every bone keyed at 0 s only, T. rex 4 s with 29 bones, Velociraptor 2 s with 18 bones (`research_notes/Animation clip references/01_house_numbers.md`). Airborne loops in other mods: 2 s (`minecraft-up-megalania-leap-01`), 4 s (`minecraft-up-velociraptor-jump-01`). A full crouch, flight and settle takes 0.9 s on a blocky light-biped hop (`minecraft-pr-gallimimus-startle-01`), 1.55 s on a small theropod hop (`documentaries-dn-anchiornis-hopturn-01`), 2.55 s on a cassowary jump (`gapfill-analucia-cassowary-jump-01`) and 2.25 s on a blocky sauropod (`minecraft-ac-sauropod-jump-01`). Whether a new clip holds only the airborne pose (house pattern) or also the crouch and the landing is open.

## Beats

**Small and mid biped (Velociraptor, Dilophosaurus, Gallimimus).** The references show one order. Standing jump, times on the cassowary clock from the start of the crouch (`gapfill-analucia-cassowary-jump-01`, re-timed). The small Anchiornis hop runs the same order faster: crouch 0 to 0.2 s, air 0.2 to 0.65 s, deepest landing crouch 0.8 s, upright 1.55 s (`documentaries-dn-anchiornis-hopturn-01`).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.9 | hips, knees | Crouch: legs fold and the hips sink close to the ground while the head stays up (`gapfill-analucia-cassowary-jump-01` 0 to 0.9 s). The guineafowl crouch averages 0.400 s (`science-henry-guineafowl-jump-01`). | Arms stay close to the body (same paper: wings close through the crouch). |
| 0.9 to 1.15 | both legs | Drive: legs extend and the chest rises fast to toe-off (`gapfill-analucia-cassowary-jump-01` 1.0 to 1.15 s); the guineafowl drive is 0.130 s (`science-henry-guineafowl-jump-01`). | Neck stretched up at toe-off (cassowary 1.15 s). Arms open about 0.02 s before toe-off (guineafowl paper). |
| 1.15 to 1.8 | body | Airborne about 0.65 s. Apex at 1.45 s: trunk nearly upright, legs hanging extended below (cassowary). A forward leap onto a surface clears the edge with the legs extended under the rising chest (`films-jp1-raptor-crouch-leap-01` 0.4 to 0.65 s). | Hips at their highest (`minecraft-pr-gallimimus-startle-01`: +7 units at 0.378 s of its hop). |
| 1.8 to 1.95 | feet | Feet land; legs flex and the body dips to absorb (cassowary). The film raptor compresses for 0.35 s, snout near the surface, and pauses about 0.2 s (`films-jp1-raptor-crouch-leap-01` 0.85 to 1.2 s). | Shins flex +14.3°, hips −2 units (`minecraft-pr-gallimimus-startle-01` 0.675 s). |
| 1.95 to 2.55 | chest | Chest rebounds and tips forward, then the animal steadies on both feet (cassowary 2.2 s and 2.55 s). The film raptor rises from 1.4 s and stands upright at 2.0 s (`films-jp1-raptor-crouch-leap-01`). | Head drops a little as the chest tips forward (`research_notes/Animation clip references/09_gapfill.md`: 0.2 to 0.3 s). |

Running jump (Gallimimus): no crouch. One long stride with the legs folded tight under the belly, neck stretched forward and a little up, tail straight; the run goes on after landing (`films-jp1-galli-jump-01`, first-pass time). Over a low obstacle a ground bird raises the body on the footfall before, flexes on the obstacle and recovers on the next step (`science-birn-ostrich-step-01`).

Support order: both feet drive together; a stagger of about one tick between the feet gives a readable last push (`minecraft-fa-velociraptor-leap-01`: feet peak 0.042 s apart). The cassowary lands and steadies on both feet (`gapfill-analucia-cassowary-jump-01`); whether the two feet touch on the same tick is not readable (inference: offset them by a tick).

**Heavy quadruped and sauropod (Triceratops, Brachiosaurus).** No reference shows an animal of this mass jump or step down a drop (09_gapfill.md). What the records show. The horse record is slow motion: the times below are real seconds, its playback seconds divided by 16 (the uploader's stated slowdown).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.125 | forequarters | Forequarters rise first; forelegs fold together under the chest (`science-magnificent-horse-landing-01`, playback 0 to 2 s ÷ 16, the uploader's slowdown; first-pass time). | Hindquarters still on or over the obstacle. |
| 0.25 | trunk | Trunk tips forward; forelegs reach down (same record, 4 s playback). | — |
| 0.375 to 0.47 | forefeet | First forefoot lands ahead of the shoulder; the second lands separately (same record, 6 to 7.5 s playback). The trailing forefoot takes the largest load, up to 2 times body weight (`science-schamhardt-horse-landing-01`). | Hind legs fold as the shoulders pass the obstacle (`science-magnificent-horse-landing-01`). |
| 0.59 | chest | Chest recovers over the forefeet as the hindquarters come down (same record, 9.5 s playback). | — |
| Blocky hop, 0 to 2.25 | body | Body Y +10 units at 0.5 s, held to 1.0 s; −10 at 1.25 s; legs ±30° at 1.25 to 1.5 s; back at 2.25 s. Neck −15°, neck2 +20°, head +10°, tail +10° at 0.5 s (`minecraft-ac-sauropod-jump-01`). Java model code: check in the file which way +Y points before reading +10 as up or down (`research_notes/Animation clip references/06_minecraft.md` reads it as the compression). | — |

Design choice left open: whether a Triceratops or a Brachiosaurus jumps at all, and how high. The references give a load order, not a capability (`research_notes/Animation clip references/07_science.md`; `science-schamhardt-horse-landing-01` avoid note).

## Open first

Two video records per body class, best first, then the blocky files.

- **Small biped (Velociraptor):** 1. `documentaries-dn-anchiornis-hopturn-01` (A, frames, re-timed): small theropod hop with a short knee bend and a deep landing crouch. It turns in the air; take the leg timing only. 2. `films-jp1-raptor-crouch-leap-01` (B, frames, re-timed): raptor clears a counter, compresses, pauses, stands. Takeoff is hidden behind the counter.
- **Mid biped (Dilophosaurus, Gallimimus):** 1. `gapfill-analucia-cassowary-jump-01` (A, frames, re-timed): full crouch 0.9 s, air 0.65 s, forward tip on landing. A jump for fruit: straight up, not onto a ledge. 2. `films-jp1-galli-jump-01` (B, frames): Gallimimus running jump with no crouch. Heavy blur; first-pass times.
- **Heavy quadruped and sauropod:** 1. `science-magnificent-horse-landing-01` (A, frames): forequarters first, forefeet land apart. 16× slow motion: divide its seconds by 16; no height or flight time for a dinosaur. No second video record exists for this class.
- **Blocky files:** `minecraft-pr-gallimimus-startle-01` (A, file, checked_by opus): a light-biped hop in three accents; a startle recoil, so take the leg timing. `minecraft-ac-sauropod-jump-01` (B, file): sauropod body travel over 2.25 s; procedural overlays may add motion.

## Numbers from blocky rigs

- Light biped hop 0.9 s, 15 driven bones: crouch shins +20.05° at 0.135 s, peak shins −14.32° at 0.378 s, landing +14.32° at 0.675 s (`minecraft-pr-gallimimus-startle-01`).
- Airborne loop 4 s, 20 driven bones: body −35° at 1.5 s, tail1 +35° at 1.17 s, tail2 +35° at 1.5 s, neck1 +35° at 1.83 s, thighs −37°, lower legs +77°, jaw 22.5° (`minecraft-up-velociraptor-jump-01`). It has no takeoff or landing (record avoid note).
- Sauropod hop 2.25 s, 13 keyed bones (`minecraft-ac-sauropod-jump-01`). Camel dash 0.5 s: legs reverse ±90° at 0.125 s, tail 112.5° (`minecraft-bed-camel-dash-01`).
- House, numbers only: Velociraptor `jump/fall` neck 15°, head 10°, 19 string channels the counter skips; T. rex `jump/fall` 40 string channels, no numeric peaks (01_house_numbers.md).
- Weak: the frog and Beelzebufo clips (`minecraft-bed-frog-jump-01`, `minecraft-up-beelzebufo-jump-01`) are amphibian legs; take only the coil-then-release idea.

## Species notes

- **Velociraptor (Sorna):** an export of the JP3 file `jump/fall`; keep its keys. The Nublar clip it pairs with is a 2 s single-pose loop.
- **Dilophosaurus:** no own reference; use the small-biped pattern (inference). neck1 to neck5, legs `thighLeft`, `thighRight`.
- **Gallimimus:** the running jump without a crouch is its film behaviour (`films-jp1-galli-jump-01`); a standing jump follows the cassowary (inference). Legs `legUpperLeft` to `footLeft` hang from `root`.
- **Triceratops:** legs hang from `Root`; any hop lifts the forequarters through `deltLeft`/`deltRight` first (inference from the horse).
- **Brachiosaurus:** front legs hang from `hips` (D342); neck1 to neck7 trail the body (inference).

## Code layers

Tail lag carries the tail trailing in flight (D403): key the tail pose, not its lag. Head look can stay on. Breathing stays in code (D338). Feet-on-ground and footfall bounce do not apply in the air; the landing flex and its settle are the clip's own keys (rule 13: the footfall bounce is code only in walk and run).

## Faults to avoid

- A standing jump with no crouch (rule 6: a leap is a forceful action), or a crouch as short as the drive: a full jump crouches 0.4 to 0.9 s against a 0.13 to 0.25 s drive (`gapfill-analucia-cassowary-jump-01`, `science-henry-guineafowl-jump-01`); a small hop crouches 0.2 s (`documentaries-dn-anchiornis-hopturn-01`).
- A landing with no absorb and no settle: the references flex for 0.15 to 0.35 s, then rebound or pause about 0.2 s (`gapfill-analucia-cassowary-jump-01`, `films-jp1-raptor-crouch-leap-01`); after that, one small settle of a few ticks (rule 13).
- Both forefeet of a quadruped landing on the same tick: the horse forefeet land apart and the trailing one takes the larger load (`science-magnificent-horse-landing-01`, `science-schamhardt-horse-landing-01`).
- Stretching cubes on the push (rule 21).

## Gaps

- No animal heavier than a horse jumps or steps down a drop in any record (09_gapfill.md). The quadruped beats are the horse's load order only.
- No Dilophosaurus jump; the Gallimimus standing jump borrows the cassowary (inference).
- No record times a fall from a ledge without a takeoff.
