# Tyrannosaurus

A large hunter that lives alone or in a pair.

## In the game

- It hunts when it is hungry and adult. Its prey is any creature that is not too strong for it, also a player or a villager. It hunts no monster, no golem and no armour stand. It hunts a Velociraptor or another Tyrannosaurus only when it starves.
- It eats raw and cooked beef, chicken, porkchop and mutton, from a feeder and from the ground. It also eats from a carcass, so its own kill feeds it.
- It runs at the run speed when it goes for its attack target.
- Most adults are 4 to 6 blocks tall, and 5 on average. About one in six is outside that range: as small as 3.8 or as tall as 6.2 blocks. No size gene takes one below 3.78 or above 6.2 blocks.
- A hatchling has 8 % of the adult height. It is full-size after 45 in-game days.
- It breaks an unpowered fence of both kinds. This is the decided rule (D536), and package F3.1 builds it. Until then it breaks a wire only when it starves and its prey is behind the fence.

## Stat box

An adult of the base height (4 blocks), with no gene for size, speed or strength. The hitbox and the mass grow with the animal. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 155 (77.5 hearts) | `stats.max_health` |
| Attack damage | 16 (8 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 1.56 × 4 blocks | `TyrannosaurusRexEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 2.2 blocks per second | `movement.walk_speed` |
| Run speed | 6.5 blocks per second | `movement.run_speed` |
| Group size | 1 to 2 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 45 in-game days | `growth.growth_days` |
| Adult mass | 3,820 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 1 block | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | no jump | `movement.two_block_jump` |
| Unpowered fences that it breaks | Low Security and High Security | D536 |

Data: `common/src/main/resources/data/projectnublar/species/tyrannosaurus_rex.json`. The meaning of each key: `docs/species-data-reference.md`.
