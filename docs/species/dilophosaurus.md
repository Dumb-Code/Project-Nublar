# Dilophosaurus

A medium hunter that lives alone or in a small group.

## In the game

- It hunts when it is hungry and adult. Its prey is any creature that is not too strong for it, also a player or a villager. It hunts no monster, no golem and no armour stand. It never hunts another Dilophosaurus.
- It eats raw and cooked beef, chicken, porkchop and mutton, from a feeder and from the ground. It also eats from a carcass, so its own kill feeds it.
- It runs at the run speed when it goes for its attack target.
- A hatchling has 8 % of the adult height. It is full-size after 31 in-game days.
- It breaks an unpowered Low Security fence, and no High Security fence. This is the decided rule (D536), and package F3.1 builds it. Until then it breaks a wire only when it starves and its prey is behind the fence.

## Stat box

An adult with no gene for size, speed or strength. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 40 (20 hearts) | `stats.max_health` |
| Attack damage | 6 (3 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 0.94 × 3.01 blocks | `DilophosaurusEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 2.3 blocks per second | `movement.walk_speed` |
| Run speed | 6.3 blocks per second | `movement.run_speed` |
| Group size | 1 to 3 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 31 in-game days | `growth.growth_days` |
| Adult mass | 400 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 1 block | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | no jump | `movement.two_block_jump` |
| Unpowered fences that it breaks | Low Security only | D536 |

Data: `common/src/main/resources/data/projectnublar/species/dilophosaurus.json`. The meaning of each key: `docs/species-data-reference.md`.
