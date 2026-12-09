# proposal:peek

[Library index](index.md)

## Tier B

### minecraft-bed-armadillo-peek-01 (B, file)

Velociraptor, Dilophosaurus, Triceratops — armadillo

[Minecraft Bedrock vanilla resource pack — armadillo.animation.json (Open animation.armadillo.peek under animations.)](<https://raw.githubusercontent.com/Mojang/bedrock-samples/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/armadillo.animation.json>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0.0 | head Z rotation 0°, body\_rolled\_up X rotation 0°, right\_front\_leg X rotation -90°. |
| 0.35 | body\_rolled\_up X rotation 15°. |
| 0.85 | right\_front\_leg X rotation -45°. |
| 0.9 | head Z rotation 45°. |
| 1.15 | head Z rotation 45°. |
| 1.3 | head Z rotation -39.13°. |
| 1.75 | right\_front\_leg X rotation -45°. |
| 1.85 | head Z rotation 0°. |
| 1.95 | right\_front\_leg X rotation -90°. |
| 2.15 | body\_rolled\_up X rotation -25°. |
| 2.5 | body\_rolled\_up X rotation 0°. |

**Take** Let the head roll beyond its two +45° keys. It reaches +53.25° at 1.043 s, crosses to the opposite side, then retreats.

**Avoid** —

**Notes** Signed local rotation peaks are \[degrees, seconds\] per XYZ axis. Empty groups have no identified rotation track. Null axes require unresolved runtime input.

### craft-minecraft-armadillo-startled-01 (B, page)

all — armadillo (vanilla Minecraft)

[Minecraft Wiki — Armadillo (Behavior: rolling up; states idle, scared, unrolling)](<https://minecraft.wiki/w/Armadillo>)

**Take** Startle as a state with three clips: react (roll up), hold with occasional peeks out, recover after 3 s with no threat. Every step has its own sound.

**Avoid** —

**Notes** Triggers: hurt, undead mobs, sprinting or riding players within 7 blocks.
