# yawn: yawn

**Open rows:** Tyrannosaurus, Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus: all Missing. No stand-in plays today (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the yawn effect needs the motion ("Animations, sounds and visual effects per species" "Why each clip is needed"). A tired animal yawns in the stamina "wants" band and lies down with its rest clip ("Dinosaur behaviour", Stamina and sleep). A T. rex wakes with a yawn ("Dinosaur behaviour", Tyrannosaurus routine). Yawn is in the idle list of all six ("Dinosaur behaviour"). The effect leaves the mouth from between the jaws (D500, D514), so the clip must open that gap.
**Length and loop:** one-shot that ends on its first pose (inference). No species has a yawn clip in the mod (`research_notes/Animation clip references/01_house_numbers.md`). Small biped 1.5 to 1.8 s (`science-commons-buzzard-yawn-01` 1.5 s real; `science-massen-emu-yawn-01` 1.68 s). Mid biped 2.5 to 3 s (inference). Big biped 4.5 to 5 s (`craft-billnguyen-rex-yawn-01`: 4.9 s from the jaw parting to the head at rest; `documentaries-pp-tarbo-yawn-01`: 5.65 s from head lift to rest). Heavy quadruped 5.5 to 6.5 s (`gapfill-skyenimals-tortoise-yawn-01`: 8.4 s on a slow reptile; compressed, inference). Sauropod 6.5 to 8 s (inference, class table "everything slow").

## Beats

Start posture: standing on planted feet, for every class (inference: the yawn plays in the idle list and before a tired animal lies down, "Dinosaur behaviour"). The big-biped records lie down; take only the head and jaw from them. A yawn is a quiet action: no dip before it (rule 6); the timed yawns show none. The blocky `minecraft-up-barinasuchus-yawn-blend-01` tips the head +10° first; leave that out. The in-breath is the code breath (D338): no chest key. Gape hold per class: small biped 0.3 s (buzzard; rule 9), mid biped 0.5 to 1 s (inference), big biped 0.6 to 2.75 s (rule 9), heavy quadruped about 2 s, sauropod about 2.5 s (records below).

Big biped (Tyrannosaurus). Clip t = `craft-billnguyen-rex-yawn-01` t − 4.15 s (timing checked).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.4 | jaw and head together | The jaw parts as the neck tilts up (billnguyen t=4.15); the gape passes 30° at t=5.55. The Tarbosaurus opens faster: jaw apart at t=0.65, broad gape at t=1.35 (`documentaries-pp-tarbo-yawn-01`). | Neck peaks 2 ticks (0.1 s) after the head (rule 2). |
| 1.4 to 2.4 | jaw | Widest gape, about 45°, head tipped back (billnguyen t=6.55). Jaw and head peaks 2 ticks apart (rule 2); which comes first is inference. | throat1 and throat2 drop the mouth floor (`science-sauer-ostrich-yawn-01`; bone use is inference). |
| 2.4 to 3.0 | none | Hold 0.6 s (billnguyen t=6.55 to 7.15); the Tarbosaurus holds 2.75 s (t=1.35 to 4.1). Drift 1 to 3° (rule 9). | none |
| 3.0 to 4.5 | head and jaw | The head tips forward as the gape narrows (billnguyen t=7.15); the muzzle is nearly level with the teeth apart at t=7.95; the jaws meet at t=8.65. Tarbo: the head starts down with the jaw open, then the gap closes fast (t=4.1 to 4.85). | Chin stays raised (billnguyen take). |
| 4.5 to 4.9 | head | The head comes to rest 0.4 s after the jaws meet (billnguyen t=9.05; rule 3); the Tarbosaurus takes 0.8 s (t=5.65). | No record times a tail move in a theropod yawn: keep the tail still (inference). |

Lying variant (T. rex waking): the head stays on the ground and only the jaw opens, over 0.5 to 0.75 s, and holds wide for over 1 s (`films-reb-rex-yawn-01` t=1.0 to 2.0, first-pass times).

Small biped (Velociraptor) and mid biped (Dilophosaurus, Gallimimus). Clip t = buzzard playback t ÷ 10: it was filmed at 240 fps and plays at 24 fps (`science-commons-buzzard-yawn-01`, first-pass times). Mid-biped times in brackets are inference. Velociraptor gape: up to its `roar` jaw peak of 36.89° (inference; its `speak` peaks at 23.5°, 01_house_numbers.md). Mid-biped gape: about the call size, Dilophosaurus `call` 47.5°, Gallimimus `calling` 49° (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.8 (0 to 1.0) | jaw and head together | The bill opens further while the head lifts and tips back (buzzard t=1 to 8, real 0.1 to 0.8 s). Feet and tail stay fixed for the whole clip (t=11). | Neck peaks 2 ticks (0.1 s) after the head (rule 2). |
| 0.8 to 1.1 (1.0 to 1.8) | none | Wide hold (t=8 to 11, real 0.3 s), drifting 1 to 3° (rule 9). | Dilophosaurus frill stays shut (inference). |
| 1.1 to 1.3 (1.8 to 2.3) | jaw | The gape closes: nearly gone at t=13 (real 1.3 s). | Head still high. |
| 1.3 to 1.5 (2.3 to 2.8) | jaw, then head | Beak closed and head back over the breast by t=15 (real 1.5 s). The record does not part the jaw close from the head rest; rule 3 puts the head rest 0.3 to 0.5 s after the jaw closes, which ends the clip at about 1.6 to 1.8 s (inference). | Neck settles after the head. |

Heavy quadruped (Triceratops). Clip t = tortoise t × 0.7 (inference); source times are in the cites.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.6 | head | Head and neck stretch forward before the jaw moves (`gapfill-skyenimals-tortoise-yawn-01` t=0 to 2.3); the rhino lifts its head first (`gapfill-sagresta-rhino-yawn-01` t=2.0, first-pass). | Shoulders and legs still. |
| 1.6 to 3.6 | jaw, then head | The beak parts while the neck still reaches (t=2.3); the nose tilts up as the gape passes 35° (t=4.0); full gape about 45° (t=5.2). Jaw wider than the Triceratops `roar` 26.31° (01_house_numbers.md; inference). | A slow blink can fall in the open (t=4.45). |
| 3.6 to 5.1 | none | Hold: 2.2 s in the tortoise (t=5.2), about 2 s in the rhino (t=6.5 to 8.5); drift 1 to 3° (rule 9). | none |
| 5.1 to 5.8 | jaw | The beak closes in under 1 s as the head tips forward (t=7.4 to 8.2). | none |
| 5.8 to 6.2 | head | The head settles with the neck still out (t=8.4); the rhino lowers its head after the mouth closes (rhino t=11.0). | The neck peaks after the head on the way back (`minecraft-up-estemmenosuchus-yawn-blend-01`: neck at 2.25 s, head at 2.0 s). |

Sauropod (Brachiosaurus): use the Triceratops order, slower, with the neck base leading and the head last (class table; inference). An elephant reaches the trunk forward before the mouth shows and curls the tail up at the peak (`gapfill-elephantvoices-bull-yawn-01` t=0 to 1.95); its mouth stays open about 2.5 s and closes over about 2 s (`gapfill-elephantvoices-walking-yawn-01` t=0.75 to 6.5, first-pass times).

## Open first

Big biped (Tyrannosaurus): 1. `craft-billnguyen-rex-yawn-01` (A, frames, timing checked): jaw and neck start together, head and gape come down together, jaws shut before the head rests; skip the 2.15 s lift before the yawn. 2. `documentaries-pp-tarbo-yawn-01` (B, frames, timing checked): 0.7 s open, 2.75 s hold; backlit unofficial re-upload, muzzle out of frame at the peak.
Small and mid biped: 3. `science-commons-buzzard-yawn-01` (A, frames): perched buzzard; divide its times by 10. There is no second downloadable video: `science-storyful-crocodile-yawn-01` (A, frames, checked_by opus) cannot be downloaded (yt-dlp: Unsupported URL) and has no cached sheet. For the Dilophosaurus head and jaw order, use 1 and 2.
Heavy quadruped (Triceratops): 4. `gapfill-skyenimals-tortoise-yawn-01` (A, frames, timing checked): beaked head; neck reach before the beak parts, 2.2 s hold, close under 1 s. 5. `gapfill-sagresta-rhino-yawn-01` (B, frames): head up before the mouth opens; branches in front, first-pass times.
Sauropod (Brachiosaurus): 6. `gapfill-elephantvoices-bull-yawn-01` (B, frames, timing checked): trunk reach and tail curl; the jaw is hidden. 7. `gapfill-elephantvoices-walking-yawn-01` (B, frames): mouth open over a walk; small in frame, first-pass times.
Blocky: `minecraft-up-estemmenosuchus-yawn-blend-01` (A, file, checked_by opus), the only quadruped yawn; do not copy jaw and head peaking together at 2.0 s.

## Numbers from blocky rigs

- Lengths 3 s (`minecraft-up-estemmenosuchus-yawn-blend-01`, `minecraft-up-ulughbegsaurus-yawn-blend-01`) and 4 s (`minecraft-up-barinasuchus-yawn-blend-01`). 4 to 6 bones keyed.
- Jaw peak 60° at 2.83 s (barinasuchus), 79.02° at 2.0 s (estemmenosuchus). Ulughbegsaurus opens with the upper jaw (−40° at 2.0 s) and moves the lower jaw only 10°.
- Head −29.5° at 2.83 s (barinasuchus), −44.28° at 2.0 s (estemmenosuchus); neck +15° at 0.5 s (ulughbegsaurus), −11.41° at 2.25 s (estemmenosuchus). Body −7.5° at 3.0 s (barinasuchus); tail 7.5° at 2.75 s, just before its jaw peak (barinasuchus).
- Weak: barinasuchus and estemmenosuchus put the jaw and head peaks on one key (rule 2).

## Species notes

- **Tyrannosaurus:** neck1 to neck4, head, head2, jawLower1 to jawLower5, lowerJaw6B, jawUpper1, jawUpper2, throat1, throat2 (01_house_numbers.md). Short arms take no part.
- **Velociraptor:** neck1 to neck5, head, headA, head2, 13 jaw bones, throat1, throat2. Light body: quick open, quick close (buzzard).
- **Dilophosaurus:** neck1 to neck5, head, head2, 12 jaw bones, throat1 to throat3. Keep the frill shut so the yawn never reads as the display (inference).
- **Gallimimus:** neck1 to neck8, head, HeadLower, jawLower1 to jawLower6, jawUpper1, jawUpper2. Toothless beak: the gape is the whole signal.
- **Triceratops:** neck1, neck2, head, jawLower1 to jawLower4, jawUpper1, jawUpper2. Short neck under a heavy frill: the head carries the pitch.
- **Brachiosaurus:** neck1 to neck7, head1, head2, jawUpper1, jawUpper2, jawLower1, jawLower2, jawLower12. Leave body_breathing and shoulder1_breathing to the code breath (inference).

## Code layers

- Turn head look down with the control bone for the whole clip (D348); the yawn needs the head.
- The in-breath before the gape is the code breath (D338); do not key a chest swell.
- No tail lag, footfall bounce or neck reach applies.

## Faults to avoid

- Jaw and head peak on the same key (rule 2), as in two of the three blocky files.
- The head comes to rest before or with the jaw shut (rule 3).
- A frozen peak with one held key (rule 9).
- A dip before the yawn: a quiet action needs none (rule 6).
- A keyed chest swell: breathing is the code layer (guide section 1, item 5).
- Throat or jaw scale keys outside 0.7 to 1.3 (rule 21).

## Gaps

- No sauropod-like yawn with the jaw in view: the elephant jaw is hidden by trunk and tusks.
- The mid-biped times are inference; the bird times are first-pass.
- `research_notes/Animation clip references/08_craft.md` rule 22 gives 3 to 4 s from jaw open to jaw shut for big bodies; the timing-checked records run 4.2 s (tarbo), 4.5 s (billnguyen) and 5.9 s (tortoise).
- "Dinosaur behaviour" does not say whether the T. rex wake yawn plays lying; the lying variant above covers it (inference).
