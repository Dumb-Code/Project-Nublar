# idle: standing idle, two variants

**Open rows:** Velociraptor Nublar model: idle 1 Placeholder (`misc.idle` is a copy of `startled`), idle 2 Missing. Velociraptor JP3 model: idle 1 and idle 2 Missing (the JP3 clip `animation` has a length of 0). Dilophosaurus: idle 1 Placeholder (`misc.idle` is empty), idle 2 Missing. Triceratops: idle 1 Needs conversion (REPO bbmodel `weirdidlething`, 8 of 17 bones match), idle 2 Missing. Gallimimus: idle 1 Placeholder (`misc.idle` is one static pose, 8 bones), idle 2 Missing (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** idle acts ("Animations, sounds and visual effects per species" "Why each clip is needed"). Idling fills all time when nothing else applies ("Dinosaur behaviour", rung 9), and an animal waiting at a feeder plays idle acts ("Dinosaur behaviour", Feeding together). While a female builds her nest, the Dilophosaurus, Triceratops, Brachiosaurus and Gallimimus play an idle clip ("Animations, sounds and visual effects per species", Nesting).
**Length and loop:** loop that ends on its first pose. A base idle of 4 to 8 s changes one thing at a time (rule 22). Mod idles: Brachiosaurus `misc.idle` 8 s and `idle2` 5.04 s; Velociraptor `misc.idle` 3.71 s (the startled copy) (`research_notes/Animation clip references/01_house_numbers.md`). Blocky idles loop over 8 s (`minecraft-up-balaur-idle1-01`, `minecraft-up-psittacosaurus-idle1-01`); a heavy animal can use one long idle (`craft-naturalist-elephant-idle-01` 17.6 s) or a 4 to 8 s base idle (`craft-cobblemon-rhyhorn-idle-01` 4 s). Small biped 5 to 6 s, heavy quadruped 8 to 12 s (inference from those values and the class holds). Mid biped 7 to 8 s (`films-ct-galli-idle-01`: one 0.4 s head turn, then a 4.2 s hold).

## Beats

Hold lengths in these loops are inference inside the loop lengths above; each move carries its source.

Small biped (Velociraptor), both models. Feet planted; weight more on one leg than the other (`craft-animatorisland-poses-idle-01`).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.0 | none | Idle 1: upright stance, still body. | Tail sways about ±10° on its own slow clock (`minecraft-up-balaur-idle1-01`). |
| 1.0 to 1.4 | head | Head snaps to a new direction in about 0.4 s: in the film the snout swings to the front in 0.4 s, tips to one side, and whips away at 0.85 s (`films-jw-raptor-sentry-01` t=0 to 0.85, timing checked). | Neck peaks 2 ticks (0.1 s) after the head (rule 2). |
| 1.4 to 3.0 | none | Hold about 1.5 s (inference; the mononykus holds 0.35 to 1.35 s, `documentaries-pp-mononykus-curious-01`). | Trunk and neck counter each other by about 5° (`minecraft-up-balaur-idle1-01`: body −5°, neck +5° at 0.5 s). |
| 3.0 to 5.5 | head | Head returns in one snap and holds; the loop ends on the first pose (rule 22). | Tail segment peaks about 0.333 s and tail end about 0.667 s after the tail base (`minecraft-up-balaur-idle2-01`). |

Idle 2 (small biped): a quick neck dip toward the back line with the head up again by 1.5 s, then a long upright hold (`science-africam-ostrich-sentry-01` t=1 to 3, first-pass times). Its first beat differs from idle 1 (rule 25).

Mid biped (Dilophosaurus, Gallimimus). Feet stay on one patch (`films-ct-galli-idle-01` t=1.15: feet plant, then no step until t=8.35).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 3.0 | none | Idle 1: neck tall, head level, a long upright hold (`films-ct-galli-idle-01` t=1.15 to 3.75, timing checked; `science-africam-ostrich-sentry-01` t=3; `documentaries-ia-moa-idle-01`). | Body nearly level and still. |
| 3.0 to 3.4 | head | One head turn to an oblique angle in about 0.4 s (galli t=3.75 to 4.15). | Neck peaks 2 ticks (0.1 s) after the head (rule 2). |
| 3.4 to 7.0 | none | Hold the turned head: the film Gallimimus holds about 4.2 s (galli t=4.15). The ostrich points the head the other way while the feet stay put (ostrich t=8, first-pass time). | Tail drifts a few degrees, late (inference). |
| 7.0 to 8.0 | head | Head back to the first pose; loop closes. | none |

Idle 2 (mid biped): the height of the neck changes. Gallimimus: an abrupt neck dip and back up by 1.5 s (ostrich t=1 to 1.5). Dilophosaurus: body and legs planted, the tail swings slowly, and the head rises over about 1 s to look down (`films-ct-dilo-idle-01` t=2.0 to 3.0, first-pass times); or head low, then a rise to a tall upright alert (`parksims-pk-dilo-loop-01`, an 8.7 s loop, first-pass time). Not a sniff: sniff ground and sentry are their own clips.

Heavy quadruped (Triceratops). Four feet planted. The head and neck turn in steps; in this whole-body clip the shoulders follow; holds last 2 s or more (class table).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | tail | Tail yaws about −10° and the trunk about +5° (`minecraft-up-psittacosaurus-idle2-01` at 0.5 s). | none |
| 0.5 to 1.5 | head | Head turns about 10° (same, 1.0 s). A calf turns its head out over about 1 s and pauses 0.25 s with the feet under the torso (`films-cc-babytrike-idle-01` t=0 to 0.95, timing checked); an adult is slower (inference). | Shoulders take part of the turn (class table). |
| 1.5 to 3.5 | none | Hold 2 s or more (class table). | Tail swings back to +10° at 1.5 s (psittacosaurus). |
| 3.5 to 10.0 | head | Head turns about 10° the other way (`minecraft-up-psittacosaurus-idle1-01` −10° at 3.0 s), then a long still stretch (rule 22). A calm ceratopsian is almost still apart from a slow blink of about 1 s (`films-ct-pachy-idle-01`); a standing rhino keeps the head low and turns it once in about 20 s (`gapfill-bobhumphries-rhino-idle-01`); a heavy animal changes head direction every 6 to 8 s (`parksims-jwe3-rex-idle-01`). All three are first-pass times. | Loop closes on the first pose. |

Idle 2 (heavy quadruped): head and neck extend high or level with the trunk before any foot moves (`science-paneveggio-deer-startled-01`), or a head dip of about 30° toward the ground over 2 s and back over 1 s (`craft-tippett-centrosaurus-look-01`, first-pass times).

## Open first

Small biped (Velociraptor): 1. `films-jw-raptor-sentry-01` (B, frames, timing checked): raptor pack; the quick head snaps and the different head heights. Cuts break the holds. 2. `science-africam-ostrich-sentry-01` (A, frames): wild ostrich; the two standing variants on planted feet. Far bird, first-pass times: silhouette and pauses only. Then `minecraft-up-balaur-idle1-01` (A, file, checked_by opus): trunk and neck counter-yaw, tail sway on an 8 s loop; its idle2 repeats its default idle (`minecraft-up-balaur-idle2-01`).
Mid biped (Dilophosaurus, Gallimimus): 3. `films-ct-galli-idle-01` (A, frames, timing checked): Gallimimus; the tall neck, the 0.4 s head turn and the 4.2 s hold. Fan compilation; people cross the frame. 4. `films-ct-dilo-idle-01` (B, frames): standing Dilophosaurus, tail swing and head rise. Low misty view, first-pass times.
Heavy quadruped (Triceratops): 5. `films-cc-babytrike-idle-01` (A, frames, timing checked): calf Triceratops; head out and back on planted feet. Calf speed: slow it for an adult. 6. `gapfill-bobhumphries-rhino-idle-01` (B, frames): standing rhino; how rarely the head moves. Copy that, not the ears. Then `minecraft-up-psittacosaurus-idle2-01` (A, file, re-measured): tail leads the head by 0.5 s; a small animal, so slow the times.

## Numbers from blocky rigs

- Lengths: 8 s loops (`minecraft-up-balaur-idle1-01`, `minecraft-up-balaur-idle2-01`, `minecraft-up-psittacosaurus-idle1-01`, `minecraft-up-psittacosaurus-idle2-01`). No time keys: 15 to 20 bones driven by expressions.
- Trunk yaw ±5°, neck yaw ±5° (balaur idle1); head yaw ±10° at 1.0 and 3.0 s, tail yaw ±10° at 0.5 and 1.5 s, trunk ±5° (psittacosaurus, re-measured).
- Balaur idle2 (re-measured): neck pitch 15° at 0.92 s, body pitch −12.5° at 0.75 s, arms up to 50°; tail segment 0.333 s and tail end 0.667 s behind the base.
- Weak: `minecraft-up-balaur-idle2-01` repeats the default idle, so balaur gives one distinct pair (idle1 against idle2 or default).
- Mod Brachiosaurus `idle2`: neck 13.7°, head 10.1°, jaw 22°, tail 10.25°, 15 bones (01_house_numbers.md).

## Species notes

- **Velociraptor:** two models, two idles each (00_inventory.md). Bones: neck1 to neck5, head, headA, head2, tail1 to tail4, legUpperRight and thighLeft chains (01_house_numbers.md). Snap and hold (rule 8).
- **Dilophosaurus:** stands still for long spells ("Dinosaur behaviour"); idle 1 also plays during nest building ("Animations, sounds and visual effects per species"). Bones: neck1 to neck5, head, head2, tail1 to tail4. Frill shut: in the series it opens only in a lunge (`films-ct-dilo-idle-01` notes).
- **Gallimimus:** neck1 to neck8 in a tall S (`research_notes/Animation clip references/02_films.md`). The idle must not read as `sentry`, the leader's upright watch (rule 19).
- **Triceratops:** idle 1 is a conversion: check the 8 matching bones against these beats. Bones: hips, body, shoulder, neck1, neck2, head, tail1 to tail4; the legs hang from Root.

## Code layers

- Breathing is code (D338, D360). Do not key a chest or body sway on the breath period.
- Head look (D333) overrides the head when there is a target; the clip's own head moves fill the time without one (inference).
- No tail lag or footfall bounce: the feet do not move.

## Faults to avoid

- An idle that never holds still, or changes two regions at once (rule 22).
- Idle 1 and idle 2 share their first 0.5 s of motion (rule 25).
- Mirror-symmetric legs with even weight (rule 16).
- More than half of the gaps between the leading part's main poses are equal within 1 tick (rule 15).
- A loop whose last pose differs from its first (rule 22; guide section 6).

## Gaps

- No adult ceratopsian standing idle with checked times: the checked record is a CG calf, and the Pachyrhinosaurus shot shows the head only.
- The Dilophosaurus idle rests on two short first-pass records (PK loop, Chaos Theory); the Gallimimus and ostrich stand in.
