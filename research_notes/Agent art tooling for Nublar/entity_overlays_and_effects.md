# Entity overlays, recolours and effect art by code on cuboid models (as of 2026-11-30)

Scope note: about 20 tool calls. Search snippets were thin for several topics. Items marked UNCONFIRMED were not read on a primary page. Algorithms in "Inferences" are my own derivations from the cited facts and standard graphics practice, not claims from a source.

## 1. UV-aware painting on box models by code (3D surface to texel map)

### Takeaway
I found no ready library that bakes a procedural mask in model space for a Bedrock or Blockbench cuboid rig. The only close tool is a Blockbench plugin that bakes ambient occlusion, and its page documents mesh support only. The workable route is own code: walk each cube face, map every texel to a 3D point, compute the mask there.

### Cited Findings
- "Mr Salmon's Baked Ambient Occlusion" is a Blockbench plugin (author Kai Salmon, in the official JannisX11/blockbench-plugins repo). It casts rays from each texture pixel to estimate light, with highlight/shadow colours, samples per pixel (100-500 preview, 1000+ final), sample method, occlusion radius, a simulated ground plane, and "retain texture transparency". The page says you can exaggerate it to simulate dirt build-up or worn edges. It describes selecting a mesh, one mesh at a time; it does not say whether cube elements work (UNCONFIRMED). Needs Blockbench 4.8.0+. Uses three-mesh-bvh. — [about.md](https://cdn.jsdelivr.net/gh/JannisX11/blockbench-plugins@master/plugins/baked_ambient_occlusion/about.md); [search summary](https://cdn.jsdelivr.net/gh/JannisX11/blockbench-plugins@master/plugins/baked_ambient_occlusion/README.md)
- The Blockbench plugin list also has a plugin that "fixes texture bleeding" at UV edges (name and details UNCONFIRMED; seen only as a search-result summary). — [plugins.json](https://cdn.jsdelivr.net/gh/JannisX11/blockbench-plugins@master/plugins.json)
- Blockbench plugin API: `Texture` exposes `canvas` and `ctx` (source of truth in internal mode since 4.9) and `edit(callback, options)`; `Painter.edit(texture, callback, options)` takes method "canvas" (default) or "jimp". `Canvas.updateUV(cube)` and `Canvas.updateAllUVs()` exist. No `getUV` accessor was found in the docs read. — [Blockbench API: textures](https://blockbench.net/wiki/api/textures), [canvas](https://www.blockbench.net/wiki/api/canvas), [painter](https://www.blockbench.net/wiki/api/painter) (known only from search snippets; direct fetch of the textures page failed with 404 on the second try)
- Blockbench is GPL-3.0, about 6.3k GitHub stars. Latest version and date not shown on the repo page. — [GitHub](https://github.com/JannisX11/blockbench)
- Blockbench 5.x texture layers: layers exist since 4.9.1 (Image Editor); 5.0 Beta 1 added darken/lighten blend modes, flipbook toggle, searchable texture list; 5.1.4 made the Layers panel always visible. — [4.9.4 notes via Softpedia](https://www.softpedia.com/progChangelog/Blockbench-Changelog-258863.html), [5.0 beta 1](https://newreleases.io/project/github/JannisX11/blockbench/release/v5.0.0-beta.1), [5.1.4 via search](https://newreleases.io/project/github/JannisX11/blockbench/release/v5.0.3)
- Local tooling already in the session: `blockbench` MCP (`risky_eval`, create_brush_preset) and `blockbench-headless` MCP (bbmodel_render, bbmodel_contact_sheet, bbmodel_validate, bbmodel_sample_pose). These were listed in the tool inventory, not researched on the web.

### Inferences
- Algorithm (own code, Python+Pillow+numpy). For each cube in the .bbmodel/geo.json: compute 6 face rectangles in UV space (box UV: standard cross layout from `uv` origin and size w,d,h; per-face UV: read each face's `uv` [u0,v0,u1,v1] and rotation). For every texel (i,j) in a face rectangle, texel centre (i+0.5, j+0.5) maps linearly to a 3D point on that face in cube-local space; apply the bone/pivot/rotation chain (rest pose or a posed sample) to get model-space P and the face normal N. Store arrays `P[v,u,3]`, `N[v,u,3]`, `face_id[v,u]`, `cube_id[v,u]`, with -1 for unused texels. This is the surface-to-texel map; save it as .npz per model version.
- Masks are then functions of P: height gradient `clip((P.y - y0)/(y1-y0))` for mud near feet; 3D noise `noise(P*freq)` (not 2D UV noise) so values match across face edges and between cubes; edge wear from distance of P to nearest cube edge (`min over axes of distance to face boundary`); splatter near feet from distance to a foot position.
- Seam continuity comes free for 3D-evaluated masks. Remaining visual seam risk is only texel-size mismatch between faces (a face scaled to different texel density); sample noise at texel-centre positions and quantise.
- Adjacency check (validation): for each cube-edge shared by two faces, sample P along the edge on both sides and confirm values of the mask differ by less than a tolerance.
- Existing repo tools (UV audit, re-projection) likely already compute per-face rectangles; reuse them (UNCONFIRMED, repo tools not read in this task).

### Gaps
- No Bedrock/Blockbench Python or JS library found that does "paint in 3D then export" for cube models. Search was not exhaustive (no GitHub code search run).
- Did not confirm whether the AO plugin supports cube elements or whether the Layers panel is scriptable through the plugin API.
- No exact Blockbench latest release date found.

## 2. Render-time overlays and tints (GeckoLib, vanilla)

### Takeaway
GeckoLib has a per-renderer layer system (`GeoRenderLayer`), with `AutoGlowingGeoLayer` for emissive masks, but the GeckoLib 5 signatures changed and I did not read the source. Vanilla-side details (wolf, sheep, horse, translucent sorting) were not researched on a primary page.

### Cited Findings
- GeckoLib 4: layers are `GeoRenderLayer` instances added with `addRenderLayer` in the renderer constructor. — [GeckoLib 4 wiki mirror](https://github.imc.re/bernie-g/geckolib/wiki/Render-Layers-(Geckolib4)) (seen via search result only; fetch failed with SSL error)
- GeckoLib 5: `renderForBone` was renamed `createPerBoneRender` and returns a runnable (5.0-alpha1); `reRender` removed in favour of `GeoRenderer#buildRenderTask`; `GeoRenderLayer#addPerBoneRender` added. — [CurseForge 5.0-alpha1](https://www.curseforge.com/minecraft/mc-mods/geckolib/files/6398726), [DeepWiki rendering system](https://deepwiki.com/bernie-g/geckolib/5-rendering-system) (third-party summary)
- `AutoGlowingGeoLayer` (5.0-alpha2) no longer removes parts of the base texture; use a glowmask image, not mcmeta. 5.1.0 added `shouldAddZOffset` (for render type compatibility), `getBrightness`, and `shouldRespectWorldLighting` taking the render state. — [5.0-alpha2](https://modrinth.com/mod/geckolib/version/5.0-alpha2), [5.1.0](https://modrinth.com/mod/geckolib/version/5.1.0), [5.1.0 for 1.21.6](https://modrinth.com/mod/geckolib/version/eRwH5qML)
- GeckoLib: publisher bernie-g / GeckoLib team, MIT licence, for Forge, Fabric and NeoForge. Releases up to at least 5.4 on Modrinth; 5.2.0 flagged as breaking (details not read). — [GitHub](https://github.com/bernie-g/geckolib), [Modrinth 5.4](https://modrinth.com/mod/geckolib/version/5.4)
- Particle and texture mcmeta: animation `.mcmeta` works for particle textures; frames stack vertically or horizontally. — [Minecraft Wiki: Resource pack](https://minecraft.wiki/w/Resource_pack)

### Inferences
- A colour-multiply tint layer is just a second render pass of the same model with an overlay texture and a colour (ARGB multiply) passed to the render call; a soft semi-transparent overlay needs a translucent entity render type, which in vanilla does not sort per-fragment and can flicker against other translucent geometry. UNCONFIRMED here; check against the game's `RenderTypes` source with the minecraft-modding MCP before relying on it.
- Because overlays at render time stay separate textures, a "subtle on bare skin" rule can be met with low alpha (for example max 0.25 to 0.4) and a mask that fades by texel level, avoiding the opaque steps seen in game.

### Gaps
- Not found: GeckoLib 5/26.x `GeoRenderLayer` source or a worked example; vanilla wolf collar, horse marking, sheep wool, sniffer, armadillo layer code; 26.x data-driven variants; blend modes without shaders; translucency sorting/z-fight/perf limits. Next step: use the `minecraft-modding` MCP `get-class-source` on vanilla layer classes and read GeckoLib source on GitHub (the raw URL I guessed returned 404).

## 3. Noise and mask generation for low-resolution textures

### Takeaway
Ordered (Bayer) dithering, blue-noise thresholds and thresholded noise with a fixed alpha ramp are well documented; I found no write-up specific to procedural grime or wetness at Minecraft resolutions.

### Cited Findings
- Bayer matrices: threshold grid compared per pixel; repetitive, compresses well; a common pixel-art choice. Blue noise: stochastic threshold matrix without clumping or crosshatch, suited to subtle texture. — [search results incl. Wikipedia ordered dithering](https://Www.Wikipedia.org/wiki/Index_matrix), [bitmapped dithering guide](https://martink-rsa.github.io/bitmapped/guides/dithering)
- Free blue noise textures by Christoph Peters (Moments in Graphics): CC0, void-and-cluster method, Python/SciPy source, tileable 16x16 up to 1024x1024, 1-4 channels, 8-bit PNG; author recommends 64x64 8-bit. 64x64 generation takes a little over a second. Download: FreeBlueNoiseTextures.zip; source github.com/MomentsInGraphics/BlueNoise. — [Moments in Graphics](https://momentsingraphics.de/BlueNoise.html)
- `opensimplex` on PyPI: version 0.4.5.1, released 2024-05-01, MIT, "noise generation function like Perlin or Simplex noise". Install: `pip install opensimplex`. — [PyPI JSON](https://pypi.org/pypi/opensimplex/json)

### Inferences
- Verdicts: blue-noise PNG from Moments in Graphics = solid basis (CC0, no code needed, load as a threshold map). `opensimplex` = solid basis for 3D noise (accepts x,y,z), but last release 2024, adoption not measured; numpy hash noise is an equally good fallback. Bayer matrix = solid basis (write 4x4/8x8 matrix inline).
- Recipe for hand-placed look: value = smooth 3D noise (2-3 octaves, frequency set so one feature is 3-6 texels) x gradient mask; threshold against the 64x64 blue-noise tile indexed by texel (u mod 64, v mod 64) to get a binary dither at the edge only; then map to a 3-step alpha ramp (for example 0, 0.15, 0.30) so no step is opaque. Tint with palette lock: multiply the base skin pixel by a colour (blood, mud) with the strength from the ramp, or snap the result to the nearest colour in the skin's own palette (LUT) so no new colours appear.
- Multiply keeps base-skin detail; HSV shift keeps hue families but can drift saturation; LUT snapping looks most hand-made but can band. Choose per overlay; unverified against Nublar art.

### Gaps
- No pixel-art or Minecraft artist article on procedural grime or wetness at low resolution found; search returned dithering sources only.
- No adoption numbers for `opensimplex`.

## 4. Particle and effect sprites

### Takeaway
Vanilla particle definitions are tiny JSON files that list texture ids; sprites are individual PNGs, and the wiki confirms campfire smoke uses 12 frames. Tinting and exact sprite size were only partly confirmed.

### Cited Findings
- Resource pack layout: `assets/<namespace>/particles/*.json` lists the textures; particle textures sit under `textures/particle/<name>.png` with optional `.png.mcmeta`. Particle textures were split into individual files in 19w06a and made configurable in 19w09a. — [Minecraft Wiki: Resource pack](https://minecraft.wiki/w/Resource_pack)
- Vanilla `campfire_cosy_smoke.json` (1.21.4 asset mirror) is `{"textures": ["minecraft:big_smoke_0", ... "minecraft:big_smoke_11"]}`: 12 frames. — [InventivetalentDev/minecraft-assets](https://raw.githubusercontent.com/InventivetalentDev/minecraft-assets/refs/heads/1.21.4/assets/minecraft/particles/campfire_cosy_smoke.json) (third-party mirror, 1.21.4, not 26.x)
- Frame counts from the particles wiki table: Campfire smoke ("Big Smoke") 12, splash 4, bubble pop 5, sweep attack 8, soul 11, gust 12. — [Minecraft Wiki: Particles](https://minecraft.wiki/w/Particles_(Java_Edition)) (first 100000 of about 205000 characters read)
- Tinting: several particles use grayscale textures that the game colours at runtime; potion particles take effect colours; leaf particles take biome colour; the `/particle` command can set colour for some. — [Minecraft Wiki: Particles](https://minecraft.wiki/w/Particles_(Java_Edition))
- Atlas: `particles.png` atlas is 512x256 and generated; since 1.19.3 everything in the folder is compiled; atlas JSON customisable since 22w46a; 25w44a added 1 px padding around all textures. — [Minecraft Wiki: Particles.png-atlas](https://minecraft.wiki/w/Particles.png-atlas)

### Inferences
- A mod adds a custom particle by a particle type registration plus `assets/<modid>/particles/<id>.json` with `textures` list and PNGs in `textures/particle/`. For 16x16 sprites, ship 8-12 frames named by age. (Mod side API for 26.x not researched.)
- Grayscale sprites plus a runtime colour give dust in many biome or block colours with one asset set.

### Gaps
- Not confirmed: the size in pixels of vanilla big_smoke frames (commonly 16x16, UNCONFIRMED), dust particle JSON, the 26.x format differences, how footprints/decals are rendered in mods (no decal system), `scale`/`lifetime` fields.
- The Particle format wiki page did not cover the resource-pack JSON.

## 5. Validation and still previews

### Takeaway
No ready scripted overlay validator was found; checks follow directly from the surface-to-texel map in section 1. Previews without the game can use the local headless Blockbench MCP, with the known caveat about default textures.

### Cited Findings
- The `blockbench-headless` MCP lists `bbmodel_render`, `bbmodel_contact_sheet`, `bbmodel_sample_pose`, `bbmodel_validate`, `bbmodel_list_textures` — [tool inventory in this session, no URL]. Project memory says headless renders can pass while Blockbench shows it wrong and entity formats draw one default texture (from the user's memory index, no URL).
- Blockbench plugin API `Texture.edit`/`ctx` can read and write pixels inside the real app via the local `blockbench` MCP `risky_eval` (tool name only; behaviour not tested).

### Inferences
- Checks to script (numpy over the `face_id` map): (1) alpha > 0 only where `face_id >= 0`; (2) max alpha <= ramp limit (for example 0.4); (3) coverage = covered texels / used texels per bone or body region, with limits; (4) no new colours outside the skin palette when LUT snapping is used; (5) seam test across cube-edge pairs; (6) pixels not changed by more than the allowed delta when the overlay is multiplied onto the base.
- Still preview without the game: write a small software rasteriser (numpy) that projects `P` per texel with a camera and z-buffer, using the model-space map; or composite overlay+base into a copy of the texture and render a posed `.bbmodel` through `bbmodel_render` with that texture assigned (works if the texture is the one the renderer uses; verify in the real app per the user's rule).

### Gaps
- No library for scripted validation found; no confirmed way to render an overlay on the posed model headlessly with the second texture layer. Not tested here.
