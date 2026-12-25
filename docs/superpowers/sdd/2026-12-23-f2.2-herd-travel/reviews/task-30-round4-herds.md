# Task 30, round 4: pictures of Leaves, HerdBands and HerdCorridor

Judged from the 13 pictures, the three notes files, the class Javadoc and mock-up part B. Nothing was built or run.
Pictures: `build/playtest/f2.2/round-4/`. "Clear grass" is measured in pixels from tail tip to nose, with the notes' positions as the scale (about 1 block of error).

## Verdict

13 of 13 PASS. Three of them pass with a remark that a person should look at: `f22_bands_open`, `f22_corridor_inside`, `f22_corridor_end`.

| Picture | Result | What the picture shows |
|---|---|---|
| f22_leaves_wall | PASS | Head, neck, chest and one leg are out on the left; hips and tail show through the leaves. Feet at grass level. |
| f22_leaves_floor | PASS | Body above the one-block leaves, legs go down into them; a foot shows through the leaves at grass level. |
| f22_wood_run | PASS | Tyrannosaurus from behind in a straight lane, many green chips in the lane. The lane is about 1.3 times as wide as the drawn hips. |
| f22_wood_lane | PASS | One straight, clean lane through the whole wood; both sides stand; no animal. |
| f22_wood_drop | PASS | One oak sapling with its shadow, in the middle of the picture, at the left edge of the lane. |
| f22_wood_whole | PASS | No hole in the top or the front. The inside and the other sides cannot be seen. |
| f22_bands_open | PASS, remark 1 | 36 animals, 12 + 12 + 12. One in front of each band. About 10.5 and 11.5 blocks of clear grass. |
| f22_bands_gap | PASS | 36 animals. One is in the gap, one just out, the next just before it. Steps in the file near the wall are about 4 blocks. No body in the stone. |
| f22_bands_after | PASS | 36 animals, three clean wedges of 1-2-3-3-3. About 10.5 and 8.5 blocks of clear grass. |
| f22_corridor_before | PASS | 12 animals, 1-2-3-3-3, leader (crown) in front. No stone in the picture, which the sentence allows. |
| f22_corridor_inside | PASS, remark 2 | 12 animals. Four between the walls, one behind the other. No body visibly in the stone. |
| f22_corridor_after | PASS | 12 animals, 1-2-3-3-3, leader in front. |
| f22_corridor_end | PASS, remark 3 | 12 animals, 1-2-3-3-3, no two bodies in each other. |

## Remarks

1. `f22_bands_open`, the last band. Three bands with clear grass are plainly visible and the picture matches part B. The last band is not finished: its front half is a clean 1-2-3, but its last 6 animals are not in rows. Four of them are side by side within 3 blocks of the way (x 13.4 to 16.2, z 7.9, 12.3, 14.7, 16.6), and at least three are turned 20 to 45 degrees to the way. It looks like a band that still forms up just after the start. By the strict "at most 3 side by side" rule this band breaks the rule here; the Javadoc sentence of this picture does not state that rule. In `f22_bands_after` the same band is clean.
2. `f22_corridor_inside`.
   - The last of the four (x 90.3, z 13.6) walks about 1 block to the side of the other three, tight on the south wall. Its hip ends on the stone edge and its foot is cut off by it. The camera is a little oblique, so the wall top may only hide the foot; the picture cannot prove it.
   - Before the entrance the animals jam: one stands across the way with its body over the tail of another, its snout touches the head of a third, and one tail lies over another body. The notes' overlap of 0.00 counts trunks only, not tails and necks.
3. `f22_corridor_end`. The herd is hardly closer than on the way: leader to second row 5.1 to 5.3 blocks (5.8 in `after`), the other rows about 4 (4.2 in `after`). "Closed up" does not show to the eye. One animal in the middle row is turned about 35 degrees. A still cannot show that the herd stands.

## Not in the Javadoc

- `f22_bands_gap`: the bands run into each other at the wall. Band 2 is 3 blocks behind the last row of band 1, and the lead of band 3 is about 3.5 blocks behind the last of band 2. The clear grass comes back in `f22_bands_after`, but the second space is smaller than the first (8.5 against 10.5 blocks; notes: 13.2 against 15.9 between the positions).
- Heads and tails touch or cross in the rows of all herd pictures (nose on the tail of the animal in front). Trunks stay apart.
- `f22_wood_run`: the head is not visible. It is inside leaves that still stand, only brown specks show at the end of the lane. The lane opens at the body, not at the head.
- If the order in the notes is the same animal each time, the lead of band 2 in `open` (10th entry) is in the last row of band 1 in `gap` and `after`, and the 5th entry went from band 1 to the lead of band 2. Worth a check whether animals should change bands on the way.
