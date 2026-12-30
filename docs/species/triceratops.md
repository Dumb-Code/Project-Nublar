# Triceratops

A heavy plant eater that lives in a herd.

## In the game

- It eats wheat and apples, from a feeder and from the ground. It hunts nothing.
- It never attacks today, so it does not use the run speed yet: that waits for the package that lets it flee.
- Most adults are 3 to 4 blocks tall, and 3.5 on average. About one in six is outside that range: as small as 2.9 or as tall as 4.1 blocks. Size genes come on top.
- Curved horns make it a Triceratops prorsus; straight or upturned horns make it a Triceratops horridus. Both are the same animal in every other way.
- A hatchling has 8 % of the adult height. It is full-size after 47 in-game days.
- It breaks an unpowered fence of both kinds. This is the decided rule (D536), and package F3.1 builds it. Until then no Triceratops breaks a fence.

## Stat box

An adult of the base height (3 blocks), with no gene for size, speed or strength. The hitbox and the mass grow with the animal. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 140 (70 hearts) | `stats.max_health` |
| Attack damage | 13 (6.5 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 1.45 × 3 blocks | `TriceratopsEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 1.4 blocks per second | `movement.walk_speed` |
| Run speed | 4 blocks per second | `movement.run_speed` |
| Group size | 4 to 6 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 47 in-game days | `growth.growth_days` |
| Adult mass | 6,940 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 1 block | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | no jump | `movement.two_block_jump` |
| Unpowered fences that it breaks | Low Security and High Security | D536 |

Data: `common/src/main/resources/data/projectnublar/species/triceratops.json`. The meaning of each key: `docs/species-data-reference.md`.
