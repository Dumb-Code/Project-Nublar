# Wound decals by hit location: research sheet (2026-12-02)

## What others do

**Prehistoric Kingdom (public sources only).** The May 2026 dev diary says more combat damage gives more wounds on the body, surviving wounds turn into scars, and each animal gets its own procedural wound offset, so scars differ per animal ([diary 47](https://www.prehistorickingdom.com/news/diary47)). A May 2019 devlog planned disease overlays, damage wounds and battle scars in a new animal shader ([devlog](https://crytivo.com/prehistoric-kingdom-news/devlog-17-may-2019)); I saw this only in a search summary, not the page. NOT FOUND: which body zones, whether wounds follow hit location, how they render. The diary does not say.

**Jurassic World Evolution, Planet Zoo, The Isle, Path of Titans, Ark.** NOT FOUND: no developer talk or article on wound rendering turned up. Do not cite any of them.

**Monster Hunter Wilds.** Player-facing only: repeated hits on one part show scratches and cuts, a wound shows as a mark, a broken wound leaves a black scab ([Dexerto](https://dexerto.com/gaming/monster-hunter-wilds-wounds-explained-2973213)). NOT FOUND: any technique talk (MH World too).

**General engine technique (not creature games).**
- Tom Looman, Unreal: hit point is converted to the hit bone's reference-pose space and passed to the material as a parameter. A sphere mask is tested against the pre-skinned position. Fits about 3 to 5 hits per character. Healing is a mask scale or fade over time, with no redraw. Render-target splatting cost 1.6 to 4.5 ms spikes on old hardware ([article](https://tomlooman.com/unreal-engine-render-character-wounds/)).
- Shadow Warrior (2014 slides): projected decals slide on animated meshes. Geometry decals stay stable but cost mesh build time and memory ([slides](https://www.slideshare.net/jaros_p/the-technology-behind-shadow-warrior-ztg-2014)).
- Forum consensus: do it inside the character's own material or mask, not as a world-space projection (same search; forum posts, weak sources).

**Minecraft mods.**
- Better Blood Overlay (1.20.1): each hit makes a wound at the hit position, with body part, side and height. Wound kind comes from damage type. Textures are generated at runtime from a seed. It follows Epic Fight animated models ([Modrinth 2.1.0](https://modrinth.com/mod/better-blood-overlay/version/2.1.0)). Its render layer is not described.
- Visual Health: old versions drew a separate overlay layer. 2.0 composites damage onto the mob's own texture, and works only with standard rendering ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/visual-health)).
- NOT FOUND: Alex's Mobs, Ice and Fire, Mowzie's Mobs, JurassiCraft, Fossils and Archeology. I found no evidence that any has hit-location wound decals. I did not read their code.

## Options for GeckoLib 5 on 26.2

GeckoLib facts (from the geckolib skill, v5.5.3 docs): `GeoRenderLayer` runs after the main render and can re-render the model. `CustomBoneTextureGeoLayer` draws one texture on one bone. `TextureLayerGeoLayer` draws a second texture pass. `addRenderData` copies data into the render state. Bones are immutable. Bone position listeners give world and local position. NOT VERIFIED in source: exact per-bone cube-draw API names (changelog notes mention `createPerBoneRender` and `PerBoneRenderTask`, and that Mojang changes made per-bone rendering harder). Check the 5.5.3 source before planning.

| Option | Hit point to bone and face | Scale to size | Cost, 20 to 100 animals | Iris | Network |
|---|---|---|---|---|---|
| (a) Layer redraws chosen bones' cubes with a decal texture | Server: the hit section already names the bone. Face: pick by hit normal. Texture is per bone, so one whole-bone decal sheet, not a point | Fixed by UV, so scaling is by bone size only | One extra pass per marked bone, only on hurt animals. Low | Safe with vanilla entity render types | Section id, decal id, age |
| (b) Small quads on a cube face at the hit point, offset about 0.001 to 0.01 blocks | Server: bone, cube index, face, u/v in face. Client builds the quad in the bone's pose | Quad size = fraction of the cube's face size, so scales with the animal | Few quads per animal. Low. Needs the pose matrix per bone in the layer | Safe with a vanilla `entityTranslucent`/cutout type. Offset by bone-size fraction to stop z-fight at distance | Section, cube, face, u, v, rotation, decal id, age. About 8 bytes per wound |
| (c) Paint into a per-entity dynamic texture | Needs a UV inverse (hit to texel). Cubes share UV space, so it works | Painted by UV scale | Texture upload per wound, one GPU texture per animal. Memory and upload spikes at 100 animals. Layer baking (`LayerCompositor`) already exists in the repo; this would couple to it | Safe | Same as (b), but each client repaints; also redo on resource reload |
| (d) Per-section mask on the UV map | Mask per section authored by art. Hit chooses mask, not point | Not point-specific; decals look the same on every animal | Cheapest | Safe | Section id, intensity only |

## Recommendation

(b), with decals added to a small fixed list (3 to 5 per animal, oldest replaced, matching the sphere-mask limit above). Reasons: it places a wound where the hit landed. Size follows the cube. Fading is only an alpha change by age. It costs a few quads on hurt animals only. It works on any entity that has bones and cubes. The server sends no pixels. Use (d) as the fallback for big, section-wide effects like bruising. Avoid (c) for 100 animals. Avoid (a) alone because it cannot mark a point.

## Open risks

1. The GeckoLib 5.5.3 per-bone and per-cube access is NOT VERIFIED. Prototype one layer drawing a quad on one cube face before committing.
2. Bones animate and scale. A quad must use the same bone matrix as the cube (check the same posed matrix is available in the layer, including leg IK bones).
3. Cube face UV rotation and mirrored cubes: the u/v from the hit must use the cube's own face frame.
4. Z-fighting at distance and on thin cubes: offset by a bone-size fraction, not a fixed number.
5. Iris: unverified here. Vanilla render types should be safe; avoid a custom shader.
6. Hit-to-face mapping needs the hit ray and the section hitbox. The F2.1 design maps sections to bones, but a hit may land on an AABB gap. Pick nearest cube face.
7. Persistence: wounds must be saved with the entity and re-sent when a player starts tracking it.
8. PK shows only that placement differs per animal. Whether PK places by hit is not confirmed by any public source I found.
