# Task 30, round 4: the legs in the pictures

Judged from the pictures only: 24 in `TurnAndStart`, 2 in `BodyBox` (the other file in each folder is the notes). All were opened.
No build or game was run.

**Verdict: FAIL.** 20 PASS, 6 FAIL. The turns and the box pictures pass. The feet slide in the first ticks of the
Brachiosaurus walk, in the Gallimimus stop, and when the walk pose changes to the standing pose.

## How it was measured

- The camera does not move inside a series: strips of grass at both sides are pixel for pixel equal in all four pictures.
  So a pixel column is a fixed place on the grass.
- Values are the left edge of the foot in pixels (picture 1280 wide). The animal walks to the left, so a smaller value is forward.
- Scale, estimated from body movement against the notes: Brachiosaurus about 85 px per block, Gallimimus about 125 px per block.
  Block values below are therefore approximate.
- Up to about 4 px counts as the same place.
- "On the ground" means a flat sole at the ground line. A still cannot show whether a foot was lifted between two pictures.

## Feet, start and stop

| Foot | 0 | 1 | 2 | 3 | Reading |
|---|---|---|---|---|---|
| Brachiosaurus start, near front | 557 | 532 | 529 | 527 | 25 px forward from 0 to 1, then planted |
| Brachiosaurus start, far hind | 724 | 739 | 738 | 737 | 15 px back from 0 to 1, then planted |
| Brachiosaurus start, near hind | 724 | 674 | 664 | 656 | 50 px forward from 0 to 1; then 10 and 8 px while it comes down |
| Brachiosaurus stop, near front | 480 | 477 | 477 | 471 | planted, 6 px at the end |
| Brachiosaurus stop, near hind | 611 | 608 | 608 | 601 | planted, 7 px at the end |
| Brachiosaurus stop, far hind | 695 | 693 | 694 | 653 | planted, then 41 px forward |
| Gallimimus start, near | 641 | 637 | in the air | 324 | planted from 0 to 1 |
| Gallimimus start, far | behind near foot | in the air | 482 | 470 | 12 px forward from 2 to 3 |
| Gallimimus stop, near | 392 | 378 | 388 | 396 | 14 px forward, then 10 and 8 px back |

## Each picture

| Picture | Result | What it shows |
|---|---|---|
| turn_brachiosaurus_0 | PASS | Start of the turn, four feet on the grass |
| turn_brachiosaurus_1 | PASS | Other leg pose, feet in new places |
| turn_brachiosaurus_2 | PASS | Feet in new places; near hind leg pose close to picture 1 |
| turn_brachiosaurus_3 | PASS | Near hind foot at the same place as in 2 (619) while the body turned 30 degrees; the others moved |
| turn_tyrannosaurus_rex_0 | PASS | Feet side by side; body still nearly straight, the turn has just begun |
| turn_tyrannosaurus_rex_1 | PASS | Long stride; head and tail bend to the left |
| turn_tyrannosaurus_rex_2 | PASS | Left foot lifted, right foot down; clear bend |
| turn_tyrannosaurus_rex_3 | PASS | Stride with the other foot in front; strong bend of neck, body and tail |
| start_brachiosaurus_0 | PASS | Stands, feet in pairs (first picture, nothing to compare) |
| start_brachiosaurus_1 | **FAIL** | In 4 ticks the pose jumps from standing to the middle of a stride. The body moved about 0.1 block; the near front foot moved 25 px (0.3 block) forward and the far hind foot 15 px (0.2 block) back, both flat on the ground in both pictures |
| start_brachiosaurus_2 | PASS | Near front and far hind stay within 3 px; the near hind foot is still tilted and coming down |
| start_brachiosaurus_3 | PASS, borderline | Near front and far hind stay within 2 px; the near hind foot creeps 8 px, about 2 px above its final height in picture 2 |
| stop_brachiosaurus_0 | PASS | Three feet on the ground, far front foot in the air |
| stop_brachiosaurus_1 | PASS | The three feet stay within 3 px |
| stop_brachiosaurus_2 | PASS | The three feet stay within 1 px |
| stop_brachiosaurus_3 | **FAIL** | It stands on four feet, but the far hind foot is 41 px (0.5 block) further forward than in 2 and flat on the ground in both |
| start_gallimimus_0 | PASS | Stands, feet side by side |
| start_gallimimus_1 | PASS | Near foot within 4 px, far foot lifted |
| start_gallimimus_2 | PASS | Far foot down, near foot lifted; no foot is on the ground in both 1 and 2 |
| start_gallimimus_3 | **FAIL, small** | Far foot flat in both 2 and 3, but 12 px (0.1 block) further forward and 2 px higher |
| stop_gallimimus_0 | PASS | Near foot flat, far foot in the air |
| stop_gallimimus_1 | **FAIL** | Near foot flat at the same height, 14 px (0.1 block) forward |
| stop_gallimimus_2 | **FAIL** | The same foot goes 10 px back while the body goes forward |
| stop_gallimimus_3 | **FAIL** | The same foot goes 8 px further back. It does not stand yet: the far leg is still bent with the foot pointing down |
| box_gap | PASS, with a remark | Neck and head above the beam, outline ends below it, red square in the air. The outline goes round the middle of the body only: chest and front feet stand in front of it. The wall hides the hind legs |
| box_shadow | PASS | Round shadow under the trunk, a little behind the feet |

## Slide in the turns

The feet do slide in places, as accepted. Feet that are flat on the ground in two pictures in a row are up to about 50 to 60 px apart
(Tyrannosaurus right foot from 2 to 3, Brachiosaurus near hind foot from 1 to 2). The stills cannot say how much of that is a step and how
much is a slide. The leg poses change, so the body does not turn on still legs. The Brachiosaurus steps less clearly than the
Tyrannosaurus.

## Other remarks

- The slides are where the pose changes between standing and walking. That points to the blend between the clips, not to the
  speed of the walk clip. This is a guess from the pictures; the code was not checked.
- `stop_brachiosaurus_3` still has staggered feet, while `start_brachiosaurus_0` stands with its feet in pairs. The legs may move on after
  the last picture. A later picture would show it.
- The positions in the notes run ahead of the pictures in the Gallimimus stop: the shadow moves about 60 px (0.5 block) from 0 to 3, the
  notes say 0.25 block. Do not calculate a slide from the notes.
- The near front foot of the Brachiosaurus touches the lower picture edge in the stop series, so its sole is partly cut off.
- No leg in the ground and no body in stone is visible. In `box_gap` the wall hides the far part of the body, so that is not proven there.
