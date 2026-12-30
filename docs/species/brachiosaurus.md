# Brachiosaurus

The tallest and heaviest of the seven species, and the one with the most health. It lives in a herd.

## In the game

- It eats wheat and apples, from a feeder and from the ground. It hunts nothing. Its legs step up a bank of 2.5 blocks.
- It never attacks today, so it does not use the run speed yet: that waits for the package that lets it flee.
- The Nublar look is a Brachiosaurus altithorax and the Sorna look a Brachiosaurus brancai.
- A hatchling has 8 % of the adult height. It is full-size after 57 in-game days.
- It breaks an unpowered fence of both kinds. This is the decided rule (D536), and package F3.1 builds it. Until then no Brachiosaurus breaks a fence.

## Stat box

An adult with no gene for size, speed or strength. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 300 (150 hearts) | `stats.max_health` |
| Attack damage | 12 (6 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 2.37 × 12.43 blocks | `BrachiosaurusEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 1.3 blocks per second | `movement.walk_speed` |
| Run speed | 2.9 blocks per second | `movement.run_speed` |
| Group size | 3 to 5 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 57 in-game days | `growth.growth_days` |
| Adult mass | 56,400 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 2.5 blocks | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | no jump | `movement.two_block_jump` |
| Unpowered fences that it breaks | Low Security and High Security | D536 |

Data: `common/src/main/resources/data/projectnublar/species/brachiosaurus.json`. The meaning of each key: `docs/species-data-reference.md`.
