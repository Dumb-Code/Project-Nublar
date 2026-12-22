# rear_feed: Brachiosaurus stands on its hind legs to eat

**Open rows:** Brachiosaurus: stand on hind legs to eat, Missing; no clip has this name (`research_notes/Animation clip references/00_inventory.md`; the row asks the artist to check whether `eatingtall2` rears up).
**Plays when:** the Brachiosaurus browses high leaves or the Very Tall Herbivore Feeder and rears on its hind legs to reach the highest leaves (`docs/plan/feature-specs.md` "Dinosaur behaviour", Brachiosaurus routine and behaviour profile; "Animations, sounds and visual effects per species" board list "stand on hind legs and eat").
**Length and loop:** one-shot of about 11.5 s: rise 3.55 s, hold 5.75 s, drop 1.25 s, settle 0.85 s (`films-jp1-brachio-rear-feed-01`). An open-source mod clip file runs much faster: rise 1.35 s, hold 1.5 s, fall 0.65 s (`minecraft-pr-brachiosaurus-canopy-browse-01`). The mod's standing high browse `eatingtall2` is a 6.46 s loop with body 2.5° (`research_notes/Animation clip references/01_house_numbers.md`).

## Beats

Sauropod (Brachiosaurus). Support order: four feet; weight back over the hind feet; one forefoot lifts while the other still bears weight, then the second; hind feet plus tail as a tripod; forefeet back down (`films-jp1-brachio-rear-feed-01`; tail support from `science-mallison-diplodocus-rear-01` and `documentaries-wwd99-diplo-rearfeed-01`, as the film does not show the tail).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.45 | hips | Weight moves back over the hips as the first foreleg bends (`films-jp1-brachio-rear-feed-01`). The reach into the leaves comes before the lift, and the hind feet come under the body (`science-manapools-elephant-rear-01` 0 and 1 s, first-pass times); pelvis back, knees flex a little (`science-mallison-diplodocus-rear-01`). | Hind thighs counter the hip pitch (`minecraft-pr-brachiosaurus-canopy-browse-01`: hips −26.2°, thighs +24.1° at 0.5 s). |
| 0.45 to 2.3 | chest | One forefoot lifts while the other still bears weight; the second leaves at 2.3 s as the neck reaches into the canopy (`films-jp1-brachio-rear-feed-01`). | Forefeet unload one at a time (rule 4). |
| 2.3 to 3.55 | chest | The trunk climbs to its steepest pitch with both forelegs bent at 3.55 s (`films-jp1-brachio-rear-feed-01`). | Forelimbs folded by different amounts, about 54° and 60° (`minecraft-pr-brachiosaurus-canopy-browse-01`). Tail meets the ground gently (`science-mallison-diplodocus-rear-01`). |
| 3.55 to 9.3 | head | Hold about 5.75 s: only the head works in the leaves, body near still (`films-jp1-brachio-rear-feed-01`; `documentaries-wwd99-diplo-rearfeed-01`); head roll ±3.4° while cropping (`minecraft-pr-brachiosaurus-canopy-browse-01`). Leaf rip and chew sounds start here ("Animations, sounds and visual effects per species" sounds). | Hold drifts 1 to 3° (rule 9). |
| 9.3 to 10.55 | chest | The chest tips forward and the bent forelegs extend; the forefeet reach the ground at 10.55 s, 1.25 s down (`films-jp1-brachio-rear-feed-01`). | A 1 to 2 tick dip runs up the body after the strike (rule 13). |
| 10.55 to 11.4 | neck base | The chest goes on forward and the weight settles over the forefeet as the neck swings up; all four feet down at 11.4 s (`films-jp1-brachio-rear-feed-01`). Neck base first, head last (`docs/animation-clip-guide.md` section 3). | Tail lifts off the ground last (inference). |

## Open first

- **Sauropod, video:** `films-jp1-brachio-rear-feed-01` (A, frames, timing checked): the only clear rear in film, a locked-off wide side view of rise, hold and drop; one forefoot leaves before the other; CG of 1993, the tail contact is not readable. Then `science-manapools-elephant-rear-01` (A, frames, first-pass): a live elephant: the reach comes first, hind feet under, shoulders up, forelimbs flexed; no tail support, so do not copy the balance.
- **More video:** `documentaries-pp-dread-rearfight-01` (A, frames, timing checked): two reared titanosaurs hold the pose for 6 s or more while the forelimbs reach and the necks cross; a fight, so take the reared pose, not the clash; the rise is outside the shot.
- **Balance and blocky files:** `science-mallison-diplodocus-rear-01` (B, page, checked_by opus): pelvis back, knees flex, tail down; his Giraffatitan model balanced poorly. `minecraft-pr-brachiosaurus-canopy-browse-01` (A, file): hip pitch countered by the thighs, unequal forearm fold, head roll while cropping; faster than the film, so stretch it. `minecraft-jr-mussaurus-rearing-up-01` (B, file): a sauropodomorph rise with asymmetric hands; it never feeds at the top.

## Numbers from blocky rigs

- `minecraft-pr-brachiosaurus-canopy-browse-01`: hips −35.5° and thighs +32.7° at full rear (1.35 s); tail base +19.5°; head −14.3°; neck +12.4° shared over eight segments; release to hips −17.7° four ticks after; zero at 3.45 s.
- `minecraft-jr-mussaurus-rearing-up-01`: 2.6 s, 29 parts; Body1 −41° from 0.5 s to 2.1 s; hands 65.4° and 61.7°; tail segments 3° to 12° at 1.1 s.
- `minecraft-ac-sauropod-stomp-01`: 2.5 s, 13 bones; body −40°, chest −20°, neck 50°, head 30° at 1.0 s. Weak for feeding: it ends in a stomp landing.
- Weak: `minecraft-bed-horse-rear-01` (torso −45°, tail +55°, pawing) and `minecraft-java-polar-bear-rear-01` (torso −63° in 0.3 s) are mammal rears.
- Mod `eatingtall2`: neck 16.4°, head 35°, jaw 27.5°, tail 21° (01_house_numbers.md).

## Species notes

- **Brachiosaurus:** the forelegs (deltLeft, deltRight) hang from hips, the hind legs (thighLeft, thighRight) from Root, so a hip pitch lifts the forelegs and leaves the hind feet planted (01_house_numbers.md bone tree). neck1 to neck7, head1, tail1 to tail5. High shoulders and long forelimbs: a brachiosaurid rear is speculative (`science-mallison-diplodocus-rear-01`; `science-silva-giraffatitan-rear-01`); the plan wants it, so keep the body pitch to what clears the forefeet (inference).

## Code layers

Turn tail lag down with the control bone from the weight shift to the settle: the tail is a support. Turn head look off. Neck reach (D333) can fit the snout to the leaf block during the hold. Breathing stays in code; key the dip after the forefoot strike in the clip (rule 13).

## Faults to avoid

- The body pitches up before the weight is back over the hind feet (rule 5).
- Both forefeet leaving the ground on one key (rule 4).
- Rise and drop at the same speed (rule 7).
- No dip after the forefoot strike (rule 13).
- Forelimbs folded the same on every key (inference; rule 16 is written for idle, sit and rest clips, and the blocky file folds them 54° and 60°).
- A tail that floats above or cuts into the ground while it is the support (rule 5; D403). On the return, the head arrives with the neck base (rule 1).

## Gaps

- No brachiosaurid rear in life or with fossil support; the timing comes from JP1 CG, an elephant and open-source mod clip files. No body angle is measured in the film: the pitch comes from blocky files.
- The tail support is not visible in the JP1 shot; it rests on a 1999 CG Diplodocus and a balance study. No feeding hold longer than the 5.75 s of JP1.
