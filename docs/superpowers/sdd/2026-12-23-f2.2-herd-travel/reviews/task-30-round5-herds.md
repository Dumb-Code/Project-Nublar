# Task 30, round 5: pictures of HerdBands and HerdCorridor

Judged from the 7 pictures in `build/playtest/f2.2/round-5/`, their notes and the same Javadoc sentences as in round 4 (the text did not change). Nothing was built or run. "Clear grass" is measured from tail tip to nose, about 1 block of error.

## Verdict

7 of 7 PASS against their sentences, `f22_bands_open` with a remark. The wedge is complete before and after the corridor, at its end, and in all three bands behind the wall. It is NOT complete in the last band of `f22_bands_open`.

| Picture | Result | Wedge complete? | What the picture shows |
|---|---|---|---|
| f22_bands_open | PASS, remark 1 | Bands 1 and 2 yes, band 3 NO | 36 animals, 12 + 12 + 12, one in front of each. About 11 and 12 blocks of clear grass. |
| f22_bands_gap | PASS, remark 2 | does not apply | 36 animals. One in the gap, one just out, the next at the entrance; steps of about 3 blocks. No body visibly in the stone. |
| f22_bands_after | PASS | Yes, all three: 1-2-3-3-3 | 36 animals. About 10.5 and 8.5 blocks of clear grass. |
| f22_corridor_before | PASS | Yes: 1-2-3-3-3 | 12 animals, leader in front, no stone in the picture. The last row is a little uneven: its upper animal is 1 block nearer to the middle, its lower one 1 block back. |
| f22_corridor_inside | PASS | does not apply | 12 animals. Four between the walls and one just out, in one file. All trunks and feet are clear of the stone; the hip on the stone edge of round 4 is gone. |
| f22_corridor_after | PASS | Yes: 1-2-3-3-3 | 12 animals, leader in front. The last animal of the lower line is 1.4 blocks back. |
| f22_corridor_end | PASS | Yes: 1-2-3-3-3 | 12 animals, straight rows, no two bodies in each other. No animal is turned, which is better than round 4. |

## Remarks

1. `f22_bands_open`, last band: only the 1-2 at the front is in order. The middle place of the first row of three is empty; its animal is 2.5 blocks back. Behind it the animals are not in rows: four are side by side within 3 blocks of the way (x 16.8 to 19.7, z 7.8, 10.6, 12.9, 15.9), and one is turned about 40 degrees. It looks like a band that still forms up just after the start.
2. `f22_bands_gap`: band 3 waits before the wall as a loose crowd. About half of its animals are turned 25 to 50 degrees away from the gap and one animal stands square to the way. In round 4 band 3 still walked here as a clean wedge. The notes give 6.39 blocks as the widest hole; the picture shows no hole that large in the file at the wall.
3. `f22_corridor_end`: the rows are about 4.1 to 4.5 blocks apart, almost as on the way (4.1 to 4.4), so "closed up" still does not show to the eye. A still cannot show that the herd stands.
4. Tails cross other bodies at the corridor entrance, in the corridor and at the gap. Trunks stay apart. In `f22_corridor_inside` one tail tip touches the north wall.
5. The band files are of 22:28 and the corridor files of 22:46. If the change of places came between them, `f22_bands_open` does not show the final code and must be taken again before it says anything about holes in the bands.
6. Animals change bands on the way. The notes list the same animal at the same place each time (`HerdScene.drawnIn`). From `open` to `after`, the lead of band 2 (15th entry) moved into the last row of band 1 and the 5th entry went from band 1 to the lead of band 2; the lead of band 3 (26th entry) moved into band 2 and the 12th entry went from band 2 to the lead of band 3. Round 4 shows the same for bands 1 and 2. The Javadoc says nothing about it; check that it is intended.
