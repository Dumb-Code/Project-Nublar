# Gallimimus

The fastest runner of the seven species. It lives in a herd.

## In the game

- It eats wheat and apples, from a feeder and from the ground. It hunts nothing.
- It never attacks today, so it does not use the run speed yet: that waits for the package that lets it flee.
- A hatchling has 8 % of the adult height. It is full-size after 31 in-game days.
- At full size it jumps a rise of two blocks (D754), so a wall of that height does not hold it. A smaller one jumps lower, and at half size or less it does not jump.
- It breaks no fence, today and by the decided rule (D536).

## Stat box

An adult with no gene for size, speed or strength. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 40 (20 hearts) | `stats.max_health` |
| Attack damage | 3 (1.5 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 1.2 × 2.6 blocks | `GallimimusEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 2.8 blocks per second | `movement.walk_speed` |
| Run speed | 8.6 blocks per second | `movement.run_speed` |
| Group size | 6 to 12 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 31 in-game days | `growth.growth_days` |
| Adult mass | 600 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 1 block | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | above 2 blocks | `movement.two_block_jump` |
| Unpowered fences that it breaks | none | D536 |

Data: `common/src/main/resources/data/projectnublar/species/gallimimus.json`. The meaning of each key: `docs/species-data-reference.md`.
