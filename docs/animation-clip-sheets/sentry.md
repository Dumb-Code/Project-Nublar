# sentry: upright watch

**Open rows:** Gallimimus: Needs conversion. Agent fix (D345): 11 bones have a key at 4.75 s in the 4.74 s clip. No new motion (`research_notes/Animation clip references/00_inventory.md`; Art list). No other species has a sentry row.
**Plays when:** the herd watch and the alert before fleeing ("Animations, sounds and visual effects per species" "Why each clip is needed": startled, sentry; Art list: "Alert before fleeing").
**Length and loop:** house `sentry`: 4.74 s, holds the last frame, 67 bones, 522 keys, last key at 4.75 s; peaks body 19.5°, neck 22.4°, head 18.9°, jaw 0°, tail 43.0° (`research_notes/Animation clip references/01_house_numbers.md`). The fix moves the 4.75 s keys inside the clip length and changes no pose: clip fixes with no new motion are agent work (D331, D345). For reference: blocky lookouts last 2 to 3 s (`minecraft-up-talpanas-lookout-blend-01`, `minecraft-up-psilopterus-lookout1-01`); a live watch keeps the feet planted for 11 s (`documentaries-pp-mononykus-sentry-01` 3.7 to 14.75 s) and 8 s (`science-africam-ostrich-sentry-01`, first-pass time).

## Beats

**Mid biped (Gallimimus).** For checking the fixed clip; the artist's keys stay as they are.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1 | neck, head | Rise into the watch: neck raised tall, head level, body upright and still (`documentaries-pp-mononykus-sentry-01` 3.7 s; `films-cc-galli-curious-01`, first-pass time). Variant: a quick neck dip toward the back line, head up again 0.5 s later (`science-africam-ostrich-sentry-01` 1 to 1.5 s, first-pass time). | The arms draw in (`documentaries-pp-mononykus-sentry-01` 3.15 s). |
| 1 to 4.74 | head | Head turns to a new direction in about 0.4 s, then holds 0.85 to 1.25 s (`documentaries-pp-ornitho-sentry-01` 3.15 to 4.4 s; `documentaries-pp-mononykus-sentry-01` 10.7 to 11.95 s). Next turn about 1.25 s after the last (ornitho 3.15 and 4.4 s). The beak tips up and holds 1.15 s in one hold (Mononykus 5.8 to 6.95 s). | Body and feet stay put (Mononykus 3.7 to 14.75 s). |
| Blocky check | head yaw | +20° at 0.04 s held to 0.98 s, crossing to −20° in 0.04 s, back at 2.0 s (`minecraft-up-talpanas-lookout-blend-01`). Body −12.5° and head ±12.5° at 0.08 s, jaw +19.4° at 0.10 s, head ±30° held 2.08 to 2.42 s, back at 3.0 s (`minecraft-up-psilopterus-lookout1-01`). | The second scan mirrors the first (`minecraft-up-psilopterus-lookout2-01`). |
| Last frame | whole body | The pose holds. After a flight the alert stop has the neck fully vertical, the arms slightly out, small sways while still (`parksims-pk-galli-sedated-01`). | Hand-off to flight: the head snaps front and turns, the body leans into a step and the neck extends forward (Mononykus 14.75 to 15.5 s); the body pivots 0.55 s after the neck reaches (ornitho 4.85 to 5.4 s). |

Support order: both feet planted through the clip (`documentaries-pp-mononykus-sentry-01`; `science-africam-ostrich-sentry-01`).

## Open first

Gallimimus is the only class; the two video records come first.

1. `documentaries-pp-mononykus-sentry-01` (A, frames, re-timed): 11 s upright watch with planted feet, head turns and tip-ups held 1.15 to 1.25 s. Mononykus is much smaller; skip its peck at the rock.
2. `documentaries-pp-ornitho-sentry-01` (A, frames, re-timed): ornithomimid head turns of 0.4 s with 0.85 s holds, then the turn away. Feet cropped; unofficial re-upload.
3. `science-africam-ostrich-sentry-01` (A, frames): ratite tall hold with planted feet and one quick neck dip. Distant bird; first-pass times.
4. `minecraft-up-talpanas-lookout-blend-01` (A, file, checked_by opus): a hold, then a fast crossing. One bone; its smooth curve keeps moving between equal keys (`research_notes/Animation clip references/06_minecraft.md`).
5. `minecraft-up-psilopterus-lookout1-01` (A, file): body pitch accent, jaw accent, then a held 30° scan. Three bones.
6. `films-jw-raptor-sentry-01` (B, frames, re-timed): a pack looking up with differing head heights. Cutaways to the handler break the clock.

## Numbers from blocky rigs

- Lengths: 2 s with 1 keyed bone (`minecraft-up-talpanas-lookout-blend-01`); 3 s with 3 keyed bones (`minecraft-up-psilopterus-lookout1-01`, `minecraft-up-psilopterus-lookout2-01`).
- Head yaw ±20° to ±30°; body pitch −12.5° then +12.5° at 1.58 s; jaw +19.4° (same records).
- Weak: terror-bird rigs with one to three bones; no neck chain. Read the hold lengths, not the poses.
- House, numbers only: Gallimimus `sentry` above; Gallimimus `lookleft` and `lookright` 2.375 s, 20 bones, head 15°, neck 15° (01_house_numbers.md).

## Species notes

- **Gallimimus:** neck1 to neck8 carry the tall S; tail1 to tail4; arms `armLeft1`, `armLeft2` (01_house_numbers.md). The fix is a timing repair: move the keys at 4.75 s to the clip end, keep every pose, and confirm the last pose is unchanged and the clip check passes (D344, D345). Do not "improve" the artist's motion (guide section 1, item 4).

## Code layers

Once the model has its control bone (D348), a sentry needs head look turned down while the scan snaps play, or the layer turns the snaps into a pan (rule 8). Breathing stays in code (D338). Tail lag stays on (D403). No footfall bounce: the feet do not step.

## Faults to avoid

- A smooth head pan instead of turns and holds (rule 8).
- A frozen hold with no drift between turns (rule 9).
- The body turning with each head turn: in the records only the head and neck move until the hand-off (`documentaries-pp-mononykus-sentry-01`).
- A fix that changes a pose or adds a key: out of scope for this row (D345; guide section 1, item 4).

## Gaps

- No Gallimimus-sized ornithomimid sentry with a long clock; the beats merge a small Mononykus, an Ornithomimus and an ostrich.
- No record shows a stationary raptor watch with a clock; `films-jp3-raptor-sentry-01` keeps walking through its watch.
