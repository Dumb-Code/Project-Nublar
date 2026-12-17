# proposal:play\_roll

[Library index](index.md)

## Tier B

### minecraft-bed-panda-roll-01 (B, file)

Velociraptor, Gallimimus — panda

[Minecraft Bedrock vanilla resource pack — panda.animation.json (animation.panda.rolling)](<https://raw.githubusercontent.com/Mojang/bedrock-samples/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/panda.animation.json>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0 | Body X 0° at counter 0. |
| 0.4 | Counter 8 turns the body 90°. |
| 0.8 | Counter 16 turns it 180°. |
| 1.6 | Counter 32 completes a full 360° rotation. |

**Take** Use the continuous rotation as a juvenile play reference.

**Avoid** —

**Notes** One 32-tick roll at 20 ticks/s. Head uses the incoming angle. Leg sine amplitude is 8.6°. No jaw or tail. For leg0, leg1, leg2, leg3, an additive target minus the incoming angle is reported at its resulting target; an uncancelled incoming angle remains unknown.
