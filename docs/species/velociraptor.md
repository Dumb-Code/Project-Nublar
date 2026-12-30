# Velociraptor

A small, fast hunter that lives in a pack.

## In the game

- It hunts when it is hungry and adult. Its prey is any creature that is not too strong for it, also a player or a villager. It hunts no monster, no golem and no armour stand. It never hunts another Velociraptor.
- It eats raw and cooked beef, chicken, porkchop and mutton, from a feeder and from the ground. It also eats from a carcass, so its own kill feeds it.
- It runs at the run speed when it goes for its attack target.
- The Nublar look is a Velociraptor mongoliensis and the Sorna look a Velociraptor galtuul. Both are the same animal in every other way.
- A hatchling has 8 % of the adult height. It is full-size after 29 in-game days.
- At full size it jumps a rise of two blocks (D754), so a wall of that height does not hold it. A smaller one jumps lower, and at half size or less it does not jump.
- It breaks an unpowered Low Security fence, and no High Security fence. This is the decided rule (D536), and package F3.1 builds it. Until then it breaks a wire only when it starves and its prey is behind the fence.

## Stat box

An adult with no gene for size, speed or strength. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | 35 (17.5 hearts) | `stats.max_health` |
| Attack damage | 8 (4 hearts) | `stats.attack_damage` |
| Hitbox (width × height) | 0.67 × 2.1 blocks | `VelociraptorEntity`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | 2.2 blocks per second | `movement.walk_speed` |
| Run speed | 7.5 blocks per second | `movement.run_speed` |
| Group size | 3 to 6 animals | `group.group_size_min`, `group.group_size_max` |
| Growth | 29 in-game days | `growth.growth_days` |
| Adult mass | 425 kg | `body.adult_mass_kg` |
| Fence height that its body needs | above 1 block | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | above 2 blocks | `movement.two_block_jump` |
| Unpowered fences that it breaks | Low Security only | D536 |

Data: `common/src/main/resources/data/projectnublar/species/velociraptor.json`. The meaning of each key: `docs/species-data-reference.md`.
