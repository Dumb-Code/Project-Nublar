# F2.3: rulings of the planning session (2026-12-31)

Technical choices. The lead's answers in `05` win over these, these win over the F2.3 text of the backlog, and `07` (Codex) wins over `01` to `04`.

## What the backlog text says and what holds now

| Backlog line | Holds now |
| --- | --- |
| Idle pool with weights 6, 1, 2, 2, 1, 1, 2; config keys `behaviour.idle.weight.*`; species key `idle_pool` | Replaced by "every act has a reason" (`05`, `06`). No weights and no calm timer. `behaviour.idle` of the species file is the one place for the data; `calm_ticks` and `acts` in today's form go |
| IDLE runs one `OneRandomBehaviour` | One behaviour that asks one pure class for the act. The reasons decide, not a shuffle |
| Stand 40 to 120 ticks, short wander | The walk and stand table in `05`, per species in the species file. A stand may last 1,800 ticks. `Linger`'s temporary pause goes; `stayFor` after a drink or a meal stays |
| `look_at_player`, only plant eaters | Gone. All species look; the per-species numbers of row 1 are species data |
| Sit | Not built (D176) |
| Greet | Built, switched off per species in the data until F2.15 |
| REST by `SmartBrainSchedule.byDaytime` | The window, offset, genes and age are worked out per animal and write one "wants rest" memory at the edge. A schedule would lift REST over HUNT and FEED, against the lead's answer 3 |
| Offset | Rolled at hatch and saved, as decided (D150). Not from the UUID |
| "In that tick" (row M1b) | At the switch the slots that the left activity still owns, and its path, are released before the next movement. SmartBrainLib ends the behaviours itself one brain tick later. No second `doStop` |
| "3 different acts in 2,400 ticks" | An acceptance scene with reasons: a T. rex that a player passes and that then drinks shows at least 3 different acts, each with its reason. Alone and content it does only the acts of "nobody near" |
| Audit 73, "a new one within 200 ticks" | Only for the recovery from a target it already stands on. A normal stand lasts as in `05` |
| Temperament "passive" | No species maps to it and it equals "scared". Not built |
| "A herbivore with any temperament fights back" | Neutral and aggressive ones. Scared ones only when cornered (D711, D1238) |
| Company as urgent at the uneasy band against D106 | F2.5 decides. F2.3 builds no company band |
| `needs.band.thirst.wants` | The species key `uncomfortable_threshold` stays the one source for thirst "wants" |
| Need bands | They sit beside `IS_HUNGRY`, `IS_THIRSTY`, `IS_TIRED` and never replace them: meals still end at 90 %, a drink when full, rest still starts at 40 % |
| Tables with six species | Seven. The Parasaurolophus takes the values of its species file. Temperament: scared, cornered defence |

## Rules

1. **HUNT and the rungs below it.** The order of the ladder stands. HUNT is eligible only with a seen prey, or for a search that nothing nearer serves: an animal with a known, usable source for a need it has is not eligible for the search. In the sleep window HUNT needs a prey close by (start value 12 blocks, a guess) or urgent hunger. An animal in the middle of a drink, a meal or a rest behaves as today unless `05` changes it.
2. **FEED** is eligible when a need is paired with an opportunity for that need. The bounded searches for carcass and plant stay as they are; only what FEED needs to know comes out of them.
3. **Exhaustion:** an urgent animal below the tired line (40 %) or water-tired rests until it is above that line, then goes.
4. **"More aggressive" (abnormal behaviour):** +30 points on the aggression percent for temperament, notice range, warning cooldown and strolls. Not for the hunt shift (D709).
5. **Flipped day and night:** the windows move by 12,000 ticks, after the Nocturnal gene. The daily hunger and thirst hours follow the window that the animal really has.
6. **Baby:** nap 3,000 ticks in the middle of its longest waking time (a day animal 4,500 to 7,500). Its longest sleep starts 1,500 ticks earlier and ends 1,500 later.
7. **Own group before F2.10:** no groups exist, so every animal of its own species counts as its group. F2.10 makes strangers of its own kind possible.
8. **Getting used to somebody:** a small fixed table per animal, server only, not saved. Forgotten after 3 minutes out of range.
9. **Genes in behaviour** read the percent without the clone variation. Agility changes to it. All readers of the backlog table that name F2.3 or that F2.3's acceptance lines test are built now, as the backlog says; each reader without a caller yet names its package in one Javadoc line.
10. **Brisk pace of a searching animal:** a wish of 0.7 (a stroll is 0.35 to 0.65), a guess. It lies inside the approved range of paces, so it needs no mock-up.
11. **Long walks:** first one suitable destination, the present partial paths and a deadline. More legs only where a walk ends too early. No U-turn between two legs.
12. **Clips:** the Gallimimus gets `yawn`, `sneeze` and `speak` from the asset repo (commit 3610f17). The import goes through Blockbench and is a task of Claude 1, not of Claude 2. Until it lands the Gallimimus just does not do these acts. No other import.
13. **Acts of an animal nobody can see:** the server picks also without a watcher, but the cost must stay small; see "Performance and size" of the plan.

## How the package runs

- Claude 2 builds it: no Codex anywhere. Opus builds, a fresh Opus reviews each task, a fresh Opus reviews the whole branch. Claude 1 runs the Codex review after the hand-back.
- Claude 2 has none of Claude 1's memories. The plan's Global constraints carry every standing rule that the package needs.

## A look is a real search (lead, 2026-12-31)

14. **One mechanism, `the look`.** A look has a side, an end (the length of the clip of the model that the animal draws) and a purpose: somebody, need, next walk, way. The clip and the search start together and the result counts only when the clip ends. A startle, a fight or a flight cuts both, with no result. An animal with no fitting clip on that side searches with the clip that it has (row "look around" in `04`); it never searches unseen.
15. **What one look covers:** a sector on that side of the body, from straight ahead to a little behind the shoulder (start value 0 to 120 degrees), 10 to 32 blocks. Two looks and what lies ahead leave only the back unseen.
16. **Finding food and water by a look** writes the same memories as the sensors do today, so the walks, the failed goals and the hatchling's home rules stay as they are. "In plain sight" is a loaded line from the eyes. It tests the nearest few candidates only, not each block.
17. **The sensors** (water, feeder, item) go down to the 10 blocks of the smell. A memory that a look wrote must live through the next sensor scan that does not reach that far; today each scan of the feeder sensor starts afresh and would erase it. Plants and carcasses are searched by their own behaviours; the plan says for each whether it is smell or look.
18. **Cost.** The search of one look is spread over the ticks of its clip, reads loaded land only, skips sections without the block as `NearestBlock` does, and has a budget per tick for all animals together. Against today's scan of 20 blocks every second for every animal, the smell scan is much smaller; the plan measures both.
19. **The next walk:** a look gives at most a few candidate places on its side; each gets a score (open room for the body, water or plants in view, not visited lately). Places that it has been to lately are a small ring per animal, not saved. The chosen place is a normal order to the walking of F2.2. No second path search beside F2.2's budget.
20. **Blocked way:** the look goes between the end of a try and the next search of the present stuck steps, and it only says which side the next search prefers. The steps, tries and the step back of F2.2 stay. Not in a hunt, a fight, a flight, a swim, and not for a young that follows its adult. A look must not count as "no progress".
21. **F2.9 follows this:** its far water search ("outward in cubes up to the follow range"), the 16 blocks of the item sensor, remembered spots and the intelligence factor of the search radius build on the look. The planning session changes those lines in the backlog.
22. **Starving behind a wall:** no rule protects the park keeper from it. The restless search of answer 1 is what finds the food.

## Added on 2026-12-31: a small performance change comes along

23. The lead to the session "Asset size and compaction survey": "give the actual work to f2.3 to do, msg the session with what it needs to plan". It is commit 270df01f2 on the local branch `m1/food-search-herd-tests` (three entity searches that stop at the first match, the mean of the slowest 1 % of the frames, and crowds timed behind a wall). Task C0 takes it. Claude 1 cherry-picks it before the hand-over.
