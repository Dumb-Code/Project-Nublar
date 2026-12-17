# proposal:stunned\_sway

[Library index](index.md)

## Tier B

### minecraft-bed-ravager-stun-01 (B, file)

Triceratops, Tyrannosaurus — ravager

[Minecraft Bedrock vanilla resource pack — ravager.animation.json (animation.ravager.stunned)](<https://raw.githubusercontent.com/Mojang/bedrock-samples/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/ravager.animation.json>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0 | At sine phase zero the neck has X pitch +15°, lateral displacement 0. |
| 0.5 | Lateral displacement +2.8 units. |
| 1.5 | Lateral displacement −2.8 units. |
| 2 | Crosses the centre again. |

**Take** Hold the neck at +15° pitch and move it sideways from +2.8 to −2.8 units over one second.

**Avoid** —

**Notes** One oscillator period. Entry phase depends on entity lifetime. Jaw, body and tail unkeyed.
