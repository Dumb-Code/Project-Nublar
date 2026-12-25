# Task 30, round 5: the legs in the pictures

Same sentences and same measure as `task-30-round4-legs.md`: left edge of the foot in pixels, smaller is forward, about 4 px counts as the
same place. The camera is fixed in each series (checked again). All 26 pictures were viewed, the turn, start and stop series as
sheets of four plus enlarged feet. Scale, estimated: Brachiosaurus about 85 px per block, Gallimimus about 125 px per block.

**Verdict: better, but still FAIL. 22 PASS, 4 FAIL.** The Brachiosaurus stop is cured and the standing foot of the Gallimimus holds.
Two things are left: the near front foot of the Brachiosaurus glides forward in the start, and the swinging foot of the Gallimimus goes
through the grass in the stop.

## The six that failed in round 4

| Picture | Round 4 | Round 5 | Compared | Result now |
|---|---|---|---|---|
| start_brachiosaurus_1 | near front 25 px forward, far hind 15 px back | near front 16 px forward (555 to 539), far hind 2 px | better | **FAIL** |
| stop_brachiosaurus_3 | far hind 41 px forward | far hind 0 px (675 to 675); near hind 5, near front 7 | better, cured | PASS |
| start_gallimimus_3 | far foot 12 px forward, flat in both | the foot that stood in 2 is in the air in 3; no foot stands in both | better, but these pictures do not test the creep | PASS |
| stop_gallimimus_1 | near foot 14 px forward | standing (far) foot 6 px back (440 to 446) | better, below the known creep | PASS |
| stop_gallimimus_2 | near foot 10 px back | standing foot 7 px forward (446 to 439), below the known creep; but the toe of the near foot is in the ground | slide better, new fault | **FAIL** |
| stop_gallimimus_3 | near foot 8 px back, one leg still bent | standing foot 0 to 1 px; near foot has its heel up and its toe in the ground | slide cured, still does not stand | **FAIL** |

## Got worse

| Picture | Round 4 | Round 5 | Result now |
|---|---|---|---|
| start_brachiosaurus_2 | near front 3 px, PASS | near front 22 px forward (539 to 517) | **FAIL** |

## The faults

1. **Brachiosaurus start, near front foot:** 555, 539, 517, 513. That is 42 px (about 0.5 block) in all, about as far as the body goes, so
   the foot travels with the body. The sole is about 3 px (0.04 block) higher in 1 and 2 than in 0 and 3. If this is the lifted step, the
   lift is too small to see: the foot looks as if it glides on the grass.
2. **Gallimimus stop, near foot:** in 1 the foot hangs straight down with its tip at the ground line. In 2 it is tilted and its end is cut
   off flat by the grass, 65 px further forward. In 3 the toe is still cut off and the heel is up. The leg swings with its toe in the ground.

## The other pictures

| Pictures | Result | What they show |
|---|---|---|
| turn_brachiosaurus_0 to 3 | PASS | Feet in new places, leg poses change; still less clear than the Tyrannosaurus |
| turn_tyrannosaurus_rex_0 to 3 | PASS | Clearer than round 4: the left foot is visibly lifted in 1 and 2; neck, body and tail bend. The right foot still shifts about 50 px from 2 to 3 (accepted turn slide) |
| start_brachiosaurus_0 | PASS | First picture, nothing to compare |
| start_brachiosaurus_3 | PASS | Near front 4 px, far hind within about 3 px |
| stop_brachiosaurus_0 to 2 | PASS | Three standing feet within 2 px; far front foot swings through the air |
| start_gallimimus_0 to 2 | PASS | Far foot within 2 px from 0 to 1; near foot about 9 px above the ground in 1, a real step |
| stop_gallimimus_0 | PASS | Far foot flat, near foot in the air |
| box_gap | PASS | As in round 4; chest and front feet are in front of the outline |
| box_shadow | PASS | Round shadow under the trunk |

## Limits and odd things

- **The Brachiosaurus start is not a like for like comparison.** In round 5 it begins with a low, stretched neck and staggered feet, in round 4
  it stood upright with its feet in pairs. The front foot therefore had another way to go.
- From start_brachiosaurus_0 to 2 the head rises about 290 px (over 3 blocks). By the 4-tick gap between pictures that is about 8 ticks,
  which is very fast for this animal.
- The Gallimimus stop was caught with the other foot on the ground than in round 4, so its pixels are not of the same foot.
- stop_brachiosaurus_3 stands on four feet, but still in a walking stance.
