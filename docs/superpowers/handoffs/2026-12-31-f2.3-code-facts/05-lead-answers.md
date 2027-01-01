# F2.3: the lead's answers

## 2026-12-31, how long a calm animal walks and stands

Start values, tuned in game. Several kinds for one species are all in, and it mixes them. Needs, mood and genes shift them.

The three species picked on 2026-12-27 were asked with a stroll of 8.1, 6.9 and 4.5 blocks per second. Today's middle stroll is 3.8, 1.6 and 1.5. So the lead was asked again for the short walks of the Triceratops and the Brachiosaurus, by distance.

| Species (middle stroll, blocks/s) | Kind | Walks | Stands |
| --- | --- | --- | --- |
| Tyrannosaurus (3.8) | pen crossing | 10-20 s | 10-25 s |
| | long patrol | 40-90 s | 15-30 s |
| Triceratops (1.6) | one or two steps | 2-3 blocks, 1-2 s | 30-90 s |
| | to a new patch | 7-14 blocks, 4-9 s | 30-90 s |
| | across part of the pen | 14-28 blocks, 9-18 s | 15-45 s |
| | long walk | 15-30 s | 30-60 s |
| Brachiosaurus (1.5) | tree to tree | 22-45 blocks, 15-30 s | 15-45 s |
| | one body length | 16 blocks, 11 s | 15-45 s |
| | long walk | 20-60 s | 30-90 s |
| Gallimimus (3.1) | like the ostrich | 19-25 s | 4-22 s |
| | pecking steps | 1-2 s, 3-6 blocks | 10-30 s |
| Velociraptor (2.9) | prowl | 8-15 s | 5-15 s |
| | long patrol | 30-60 s | 15-40 s |
| Dilophosaurus (3.5) | wait and move | 4-10 s | 20-60 s |
| | curious wander | 3-6 s | 8-20 s |
| | long roam | 20-40 s | 20-40 s |
| Parasaurolophus (3.5) | grazer | 3-6 s | 20-60 s |
| | wander | 8-15 s | 10-30 s |

- Not picked: Gallimimus "like the emu" (2-9 s), Velociraptor "stop and go" (2-5 s), Brachiosaurus "a few steps" (5-10 s), Parasaurolophus "long walk" (20-40 s).
- The Triceratops "one or two steps" and "to a new patch" share the stand of the old grazer pick; the pairing is ours.
- The Tyrannosaurus was not asked again: its seconds still fit the pen crossing.

## Package

- 2026-12-31: "I want this package given to Claude 2". Questions go through dialogs, as needed.

## 2026-12-31, daily life (dialogs)

Everything here is the lead's pick. Numbers are start values, tuned in game.

1. **Searching.** A hungry or thirsty animal that knows no food or water searches restlessly: it stands half as long between walks, walks at a brisk pace, does no yawn or scratch, only sniffs and looks. Below 25 % it stops for only 2 to 5 s. An animal that knows a place goes straight there, as today.
2. **Genes and strolls.** Three genes change how restless a calm animal is; an unedited one keeps the table above.
   - Energy: at +100 % it stands a third shorter and walks a third longer; at -100 % the other way round.
   - Aggression: at +100 % it stands a third shorter and strolls faster; at -100 % it is slow and settled.
   - Stress Tolerance: at +100 % it stands a third longer; at -100 % short stands and more looking around.
3. **Bedtime and hungry (below 75 %, not urgent).** It eats first at food it knows, then sleeps. A hungry carnivore with no food at hand lies down, but goes after prey that comes close by. It does not roam for prey in its sleep hours until it is urgent (25 %).
4. **Asleep, and food or water falls below 25 %.** It wakes up and looks for it. One that is also exhausted rests first until it can walk again.
5. **Short rest in the daytime with the lying clips:** the question was skipped. A skip is no yes, so D176 stands: no sitting without a sitting clip.
6. **Greeting (speak clip):** the rule is built now and stays switched off until its sound comes in F2.15.
7. **Wet shake (design A9):** in F2.3. The drops come with F2.14.
8. **Standing in the shallows (design A3):** Triceratops, Brachiosaurus, Parasaurolophus and Dilophosaurus; Tyrannosaurus and Gallimimus about half as often. Not the Velociraptor (not offered).
9. **Baby sleep:** a nap of 2 min 30 s and a night that is 2 min 30 s longer.
10. **Nocturnal gene below +50 %:** to bed later and up later, both by the same time. +25 % is 1 hour (1,000 ticks), just under +50 % about 2 hours. A negative edit makes it earlier by the same amount.

## 2026-12-31, small acts have a reason

The lead refused act timers three times: "it should depend on the act", then "not every of these acts are equal and should be more intentional". `06-acts-with-a-reason.html` is the table that they then took as the right idea. Rows 2 to 9 and 15 stand as written there. The rows about somebody near changed:

- **Who counts:** players, animals of other species and strangers, its own group, vehicles. Its own group only seldom: about once a minute, when one starts to walk or runs past.
- **Row 1, look to that side, by species:** Gallimimus and Parasaurolophus every time, from 24 blocks. Velociraptor every time, and it keeps watching. Tyrannosaurus and Dilophosaurus most times. Triceratops every second time, from 12 blocks. Brachiosaurus seldom.
- **They get used to you:** somebody who stays around gets fewer and fewer looks. After about 2 minutes the animal ignores them, until they were gone for a few minutes.
- **Row 10, claw tap:** only when the Velociraptor is hungry or somebody is inside its personal space (6 blocks). It is a warning sign that a player can learn.
- **Row 11, peek:** only when a wall, a tree or leaves are between them, not because the other one walked out of range.
- **Row 12, head tilt:** as in the table, both species.
- **Row 13, snort:** a warning only. At players and strangers that come close, never at its mate, once for each visit.
- **Row 14, two legs:** only for somebody 12 to 24 blocks away, or on arrival. Closer than that the Parasaurolophus only looks.
- **Nobody near and no need:** it breathes; after 20 to 30 s it may do one relaxed act in that stop (scratch, second pose, a plant eater on grass sniffs the ground). It also looks left and right about every 30 s, as wild animals check for danger; Gallimimus and Parasaurolophus twice as often.
- **Looks before F2.13:** the head cannot follow anybody yet, so a look is the look-left or look-right clip on the side of the other one. The body never turns.

## 2026-12-31, a look is a real search

The lead's words: "For the look left/right and around, I want the act to also be part of the pathfnding so a dinosaur actually attempts to look for the right path/target. So scanning new environs, looking for food, water, needs, looking for a new path". Then in a dialog:

1. **Near by smell, far by looking.** Within about 10 blocks an animal notices food, feeders and water by itself. Farther off, up to about 32 blocks, it finds only what lies on the side it looks at and is in plain sight. A feeder behind a building may stay unseen until the animal comes round the corner. (Today: 20 blocks all around, through walls.)
2. **Next walk, "both":** on arrival at a new place it looks left and right, each look checks that side for open ground, water, plants and places it has not been to lately, and it walks to the best place that it saw. The last look is toward that side. On ground it knows it sometimes chooses like that and sometimes strolls on at random. (The share is ours: half of the walks.)
3. **Blocked way or dead end, not chasing or fleeing:** it stops, looks to one side and then the other, and takes the first side with a way through. If neither has one, it backs out as today. The Brachiosaurus, whose look lasts almost 10 s, looks to one side only.

## 2026-12-31, after the first plan review

1. **Urgent search (below 25 %) and the length of a look:** one side per stop, and the next stop the other side. The stop lasts until that look is done, also where that is longer than 2 to 5 s (Nublar Brachiosaurus about 10 s).
2. **Startle by its own species:** only when the other one comes running. One that walks by startles nobody. Other meat eaters, monsters and players startle as today.
3. **Blocked way, changed:** "no if the route search prefers another way, have it look at that way". So the route search decides, and the look goes toward the way that it found: the animal stops, looks to that side and then walks that way. This replaces "takes the first side with a way through" in "A look is a real search", 3.

## 2026-12-31, a reason gives a chance

The lead, on the finished plan: "you seem to have taken it and applied it too strictly. For instance a dinosaur does not have to always shake its head after drinking water or always yawn before bedtime. The idea was so that small acts wouldn't occur randomly without a reason. But not to have them play 100% of the time." This wins over every "always" and "every time" above. Then in a dialog:

- **Yawn:** 1 of 3 at each of its moments (before bed, after waking, low stamina).
- **Body shake after a swim:** 3 of 4.
- **Tyrannosaurus snort:** 1 of 2 for each visit.
- **Look at somebody who walks by, Gallimimus, Parasaurolophus and Velociraptor:** 3 of 4. The other species stay.
- Unchanged: head shake after a drink or a meal 1 of 3.

Ours, not asked: the sniff at a stop of a search takes its normal 1 of 2, and the head shake in rain 1 of 3 about once a minute. Looks that search (food, water, next walk at a new place, blocked way) are no small acts and keep no draw.
