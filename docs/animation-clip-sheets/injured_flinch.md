# injured_flinch: hit reaction

**Open rows:** Tyrannosaurus: Needs conversion (rex file `injured`: 36 of 75 bones match; the row says "Low health"). Velociraptor: Missing (no flinch or injured clip in any raptor file). Gallimimus: Needs conversion (`flinch`: 16 of 30 bones not in the model) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the animal is hit ("Animations, sounds and visual effects per species" "Why each clip is needed": Flinch / injured, hit reaction). The code reads the flinch length from the animation file (engineering backlog, clip wiring). The T. rex injured clip also stands in for its limp until the limp exists ("Animations, sounds and visual effects per species" animation rules).
**Length and loop:** one-shot. House: T. rex `flinch` 1.42 s (23 bones), Dilophosaurus 0.92 s (24), Gallimimus 1.21 s (30), Brachiosaurus 3.13 s (20), Triceratops `injured` 3.17 s (20); the T. rex, Dilophosaurus and Gallimimus flinch clips show the same peaks: body 14.19°, neck 21.22°, head 39.45°, tail 13.65° (`research_notes/Animation clip references/01_house_numbers.md`). Blocky references: 0.25 to 0.33 s for a sharp twitch (`minecraft-nat-duck-hurt-01`, `minecraft-crit-stag-beetle-hit-01`), 1.2 to 1.5 s for recoil, hold and release (`minecraft-jr-velociraptor-injured-01`, `minecraft-jr-gallimimus-injured-01`).

## Beats

Pattern in every class: a sharp onset, a held hit pose, then a way back longer than the way out (rule 10). The Jurassic Reborn files take as long back as out (0.4 s and 0.5 s); the elokosa legs buckle in 0.04 s and recover by 0.5 s (`minecraft-mow-elokosa-hurt-ground-01`).

**Small biped (Velociraptor).**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.083 | body | Sharp first accent by 0.083 s (`minecraft-crit-stag-beetle-hit-01`; upper body −40° at 0.083 s in `minecraft-bed-creaking-twitch-01`). The legs give at once: calves +64° and +48° at 0.042 s (`minecraft-mow-elokosa-hurt-ground-01`). | — |
| 0.083 to 0.4 | jaw, body | Recoil into the hit pose: jaw +48°, body roll ±13°, neck roll +10.4°, one hand −44°, distal tail yaw +18° (`minecraft-jr-velociraptor-injured-01` 0.4 s). | Head yaw swings from −35.7° to +13.4° at 0.125 s and back to −23° at 0.58 s; calves back to stance by 0.5 s (`minecraft-mow-elokosa-hurt-ground-01`). |
| 0.4 to 0.8 | — | Hold the hit pose (`minecraft-jr-velociraptor-injured-01`). | 1 to 3° drift (rule 9). Offset the tail tip 2 ticks after the body (rule 2; inference). |
| 0.8 to 1.2 | jaw | Release to stance: 0.4 s in the file, as long as its way out (`minecraft-jr-velociraptor-injured-01` 1.2 s); rule 10 asks for a longer way back, so end after 1.2 s (inference). | Tail settles last (rule 2; inference). |

**Mid biped (Gallimimus).**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.125 | arms | Quick arm flick out and back: wings ±90° at 0.125 s, back at 0.25 s (`minecraft-nat-duck-hurt-01`; a bird stand-in for the arms). | — |
| 0 to 0.5 | neck | Recoil: the upper neck curls (neck part 5 −33.9°, neck part 4 yaw +23.5°), jaw +33.9°, right upper arm −39.1°, right shin +41.7°, mid tail yaw −18.3° (`minecraft-jr-gallimimus-injured-01` 0.5 s). | A small recoil can interrupt a stance with no upward head throw; the tail moves out and drops back later (`science-torcivia-horse-flinch-01`). |
| 0.5 to 1.0 | — | Hold (`minecraft-jr-gallimimus-injured-01`). | 1 to 3° drift (rule 9). |
| 1.0 to 1.5 | neck | Release: 0.5 s in the file, as long as its way out (same record); rule 10 asks for a longer way back (inference: end after 1.5 s). | Tail last (`science-torcivia-horse-flinch-01`). |

**Big biped (Tyrannosaurus).** No big-theropod flinch record with a clock; the beats are inference from the records named.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.25 | body, head | Small counter-roll: body +4° and head −4° at 0.0625 s, both reverse at 0.1875 s (`minecraft-nat-tortoise-hurt-01`, a heavy-body twitch). | — |
| 0.25 to 0.75 | head | Head turns sharply toward the source of the hit (`parksims-pk-rex-sedated-01`, dart hit; no clock). | Body twists after the head (rule 1). |
| 0.75 to 1.42 | body | Long settle back to stance (guide section 3, big biped: long settle); house length 1.42 s. | Tail settles slowly with no overshoot (D403 heavy tail). |
| Heavy hit only | body | A big blow throws a large theropod sideways in about 1 s; it rolls to the belly and pushes up head first in about 1 s (`documentaries-wwd25-torvo-getup-01`, first-pass time). A trip at a run: the legs go out, the body pitches forward and rolls, the tail flips high (`documentaries-bal-allo-trip-01`, first-pass time). Both are knockdowns; a flinch keeps the feet (inference). | — |

## Open first

Two video records per body class where they exist, then the blocky files that carry the beat times.

- **Small and mid biped (Velociraptor, Gallimimus):** 1. `science-torcivia-horse-flinch-01` (B, frames): live recoil without a head throw; the tail moves late. No stimulus onset is visible. Cannot be downloaded with `grab.py`: the source is a Zenodo file page that yt-dlp does not read, and there is no cached sheet; open the video file from the Zenodo page. No second video record exists for these classes.
- **Big biped (Tyrannosaurus):** 1. `documentaries-wwd25-torvo-getup-01` (B, frames): large theropod knocked sideways and back up: a knockdown, not a flinch. Dusk, some blur; first-pass times. 2. `parksims-pk-rex-sedated-01` (B, frames): T. rex turns sharply toward the dart at t = 0. Tranquilised; no clock on the turn.
- **Blocky files:** `minecraft-jr-velociraptor-injured-01` (A, file) and `minecraft-jr-gallimimus-injured-01` (B, file): hit pose, hold and release; pose-to-pose, every bone peaks on one key, so add your own offsets. `minecraft-mow-elokosa-hurt-ground-01` (B, file): legs buckle at once and recover by 0.5 s. `minecraft-nat-tortoise-hurt-01` (B, file): heavy counter-roll in 0.25 s.

## Numbers from blocky rigs

- Lengths: 0.25 s (`minecraft-nat-duck-hurt-01`, `minecraft-nat-tortoise-hurt-01`), 0.33 s (`minecraft-crit-stag-beetle-hit-01`), 1.08 s with 53 bones (`minecraft-mow-elokosa-hurt-ground-01`), 1.2 s with 16 bones (`minecraft-jr-velociraptor-injured-01`), 1.5 s with 27 bones (`minecraft-jr-gallimimus-injured-01`).
- Jaw +33.9° to +48°; body roll ±4° to ±13°; neck +10° to −34°; tail tip yaw ±18° (same records).
- Weak: both Jurassic Reborn poses reach every peak on one key (pose schedule at 20 ticks/s), so they show the poses, not the overlap.

## Species notes

- **Tyrannosaurus:** a conversion of the rex file `injured`; keep the artist's keys and map the bones (neck1 to neck4, head, head2, jaw chain, tail1 to tail4; 01_house_numbers.md).
- **Velociraptor:** a new clip, made only if the lead gives the row to an agent (D331). Jaw chain jawLower1 to jawLower7 with upper jaws; short arms with quill bones.
- **Gallimimus:** a conversion; 16 of 30 keyed bones are not in the model. neck1 to neck8, arms `armLeft1`/`armRight1`, legs from `root`.

## Code layers

Turn head look down with the control bone from the hit to the end of the hold, then let it ease back (D348, D403). Tail lag stays on. Breathing stays in code (D338). A clip that moves only head, neck, jaw or tail can play while the legs keep walking (D341); a flinch that keys the body or legs cannot. Which one each species needs is open.

## Faults to avoid

- Every bone reaching the hit pose on the same key, as in the pose-to-pose files (rule 2).
- A way back no longer than the way out (rule 10); the pose-to-pose files make the two equal.
- A big head throw on the T. rex: the heavy-body twitch is a ±4° counter-roll (`minecraft-nat-tortoise-hurt-01`), and the big biped settles long (guide section 3).
- A frozen hold (rule 9).
- A squash scale key on impact beyond 0.7 to 1.3 (rule 21).

## Gaps

- No tier A video of a flinch in any family, and no re-timed video of one; no measured delay from hit to flinch (`research_notes/Animation clip references/07_science.md`, Gaps). All beat times above come from blocky files.
- No big-theropod flinch; the T. rex beats are inference.
