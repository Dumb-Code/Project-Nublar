# Parasaurolophus

A long plant eater that walks on four legs and runs on two.

## In the game

- It eats low plants on four legs, and goes up on two legs to eat leaves above it. It also eats wheat and apples, from a feeder and from the ground. It hunts nothing.
- It walks on four legs. It runs on two, some calm walks are on two, and it goes up on two to look around.
- It will run from danger, and one with no way out will hit back. This is the decided rule (D1238), and package F2.21 builds it. Until then no Parasaurolophus runs from danger, and being cornered changes nothing.
- It breaks an unpowered fence of both kinds. This is the decided rule (D536), and package F3.1 builds it. Until then no Parasaurolophus breaks a fence.
- Its crest is one of three: Walkeri, Tubicen or Cyrtocristatus. The biome of its fossils gives it: Tubicen in deserts and badlands, Cyrtocristatus in plains and swamps, Walkeri everywhere else. With 100 % DNA the player picks it in the Sequencer. A young has the crest of one parent, and an animal from a spawn egg has a random one. With the client option for full species names it has the name of its crest: Parasaurolophus Walkeri, Tubicen or Cyrtocristatus.
- An adult is about 4 to 4.5 blocks tall on four legs. One with the Cyrtocristatus crest is larger, about 4.5 to 5 blocks. Some animals are a little smaller or larger than that.
- It has four looks: JP, JP3 (forest, swamp, taiga), JW (badlands, caves) and TLW (plains, desert).
- The leader of a herd will call when the herd starts a journey, and the call of an adult will be heard up to 96 blocks away. This is the decided rule (D1238), and package F2.10 builds it. Until then no leader calls.
- A hatchling has 8 % of the adult height. It is full-size after 46 in-game days.

## Stat box

An adult with no gene for size, speed or strength. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 100 (50 hearts) | `stats.max_health` |
| Attack damage | 6 (3 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 1.63 × 4.25 blocks | `ParasaurolophusEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 1.8 blocks per second | `movement.walk_speed` |
| Run speed | 6 blocks per second | `movement.run_speed` |
| Group size | 5 to 10 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 46 in-game days | `growth.growth_days` |
| Adult mass | 3,000 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 1 block | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | no jump | `movement.two_block_jump` |
| Unpowered fences that it breaks | Low Security and High Security | the lead, 2026-12-29 (D536) |

Data: `common/src/main/resources/data/projectnublar/species/parasaurolophus.json`. The meaning of each key: `docs/species-data-reference.md`.
