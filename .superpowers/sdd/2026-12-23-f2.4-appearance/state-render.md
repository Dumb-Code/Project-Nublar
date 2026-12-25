> Correction, 2026-12-23: the Triceratops height 2.40 (scale 1.25) in this report is wrong. Measured with bone and cube rotations, its highest vertex is 2.265, so today's scale 1.32 is right. The plan has the right values.

# F2.4 state check: everything that draws an animal

Checked 2026-12-23 against worktree f2.4 (d120d628). Read only: no Gradle, no game run. Texture and model numbers come from the shipped PNG and geo files (Python/Pillow, alpha >= 26 = drawn, UV boxes rounded outward). Vanilla facts: the NeoForm 26.2 merged sources. GeckoLib facts: the decompiled 5.5.8 NeoForge jar.

Path short forms: `J/` = `common/src/main/java/net/dumbcode/projectnublar/`, `DR` = `J/client/renderer/DinosaurRenderer.java`, `VR/` = `net/minecraft/client/renderer/`, `GL` = GeckoLib 5.5.8.

## 0. The five things that change the plan

1. **The pass count is 9 to 20 per awake animal today, not 23** (table below). The Velociraptor draws its full layer set, and the horns are look genes. Three "Today in the code" lines are out of date.
2. **"Drop the white pass" (bake design, lead decision 1) and "the bake equals the layered stack" (audit 399) contradict.** Dropping it visibly changes 7 to 38 % of the texels of four species. The bake must composite each layer as often as it draws today (`LayerVertexColours.passes`).
3. **"Apply the mask through GeckoLib 5 bone visibility" cannot be built per pass.** GL computes one snapshot set per animal per frame and all passes share it (`RenderPassInfo.boneUpdates`, `compileBoneUpdates`). The masked pass needs its own bone walk.
4. **A visible dinosaur has no Glowing outline today.** `SubmitNodeCollector.submitCustomGeometry` has no outline argument (`VR/SubmitNodeCollection.java:349-358`); only `submitModel` adds outlines (156-192). GL does not add one either.
5. **An unedited animal with a pigment condition falls back to its untinted, normal skin when the bake cache is full.** The scope protects only `colours_edited`. See section 6.

### Passes per frame today (no saved colour, or solid colours; awake)

Formula: 1 base + 2 per colour layer + 1 per fixed layer + 1 horn (`J/client/renderer/DinoColourLayer.java:93-108`). A colour layer with opacity under 100 % draws once (`J/client/renderer/layer/LayerVertexColours.java:109-112`).

| Species | Female | Male | Resting |
| --- | --- | --- | --- |
| Tyrannosaurus | 14 | 18 | same (no eyelid layer) |
| Velociraptor | 17 | 17 | same (eyelids not registered) |
| Dilophosaurus | 20 | 20 | same (no eyelid layer) |
| Triceratops | 10 | 20 | +1 |
| Brachiosaurus | 9 | 11 | same (no eyelid layer) |
| Gallimimus | 19 | 17 | +1 |

T. rex and Velociraptor draw `base` three times: the base pass and a `base` layer of colour index 0 (`J/api/dinosaur/SpeciesLayers.java:58,73`).

## 1. Scope lines

Effort tags: xhigh = game or loader classes, saves, networking, threading; high = other; medium = routine.

### Layers and colour

| Line | State | Evidence and mechanism | Files | Effort |
| --- | --- | --- | --- | --- |
| Each entity selects its own layers; fix `createLayers` | **Partly; text out of date** | `createLayers` is gone. `DR.buildLayers` (220-238) builds once per gender. The "first entity" read is still there (`getRenderRequirement`, line 228), but every requirement is constant true (`DinoLayer` two-argument constructor), so there is no wrong look today. It will fail with skin sets: texture and model are fixed per species and gender (`DinosaurGeoModel`, `CommonClientClass.LAYERS`) | DR, DinoColourLayer, CommonClientClass, DinosaurGeoModel, DinoLayerLists | xhigh (part of the bake) |
| Velociraptor and Triceratops draw every layer | **Done** | SpeciesLayers.java:71-83, 104-124. All registered files exist | none | - |
| One horn set in one colour | **Done** | `CommonClientClass.addHornTests` 67-78, `Dinosaur.hornSet/hornColour`, `HornLook` reads the look genes. Yellow tips: missing | - | tips: high |
| Colours with saturation, opacity, tint strength; fixed never tinted | **Done** | `LayerTint.pack/apply`, `RecolourCache` | - | - |
| `LayerTint.drawn`, "the bake calls it too" | **Cannot be built as written** | `drawn` takes a `Palette.Layer` and returns one colour (LayerTint.java:180-185). A bake needs `pack` + `apply` per texel, which audit 399 names correctly. No morph or pigment step exists in it | LayerTint | high |
| A layer with no saved colour draws painted | **Done** | `pack` returns `NONE` (109-111); `argb` 0x00FFFFFF draws white | - | - |
| Client skin set cache, broken set to base set | **Missing** | Paths are built from species + gender (`DinoLayer.getTextureLocation` 117-136) with no existence check. Medians are own-set only (`projection.medianOf(layer, sex)`, RecolourCache.java:112) | new cache class; SpeciesProjection reader | xhigh |
| Glow layers `_glowmask.png` | **Missing** | No mask file, no glow layer. See audits 16 and 171 | new layer | high |
| Eyeshine | **Missing** | See section "Eyeshine" | new class, 3 species files | high |
| Render scale from base height ÷ measured height | **Partly** | Constants `ADULT_SCALE_OFFSET` per entity class; interim 1.32 and 1.61 are in (TriceratopsEntity:13, BrachiosaurusEntity:13). My measured rest heights give the same scale for five species within 1 %. **Triceratops: the measured height 2.40 gives 1.25, not 1.32** (the constant uses 2.3). The male T. rex model is 4.14 against 4.03 blocks, so the height must be measured per model, not per species | 6 entity classes, DR, SpeciesProjection | high |
| Female Dilophosaurus larger | **Missing (data)** | `CloneRoll.java:293` reads `gender_size_weights`; no species file sets it ("the sources give no numbers") | dilophosaurus.json | medium |
| Dilophosaurus: collapse the four frill variants into one | **Premise is wrong** | `frills`, `frillsgreen`, `frillswhite`, `frillsred` (55k, 44k, 5.2k, 4.7k texels) are stacked parts of one frill, not alternatives. Keeping one deletes the green, white and red. The bake removes the cost anyway | none | drop the line |
| No second white pass when the tint is white | **Not done; do not do it** | Same fault as decision 1 (section 3) | - | - |
| Colour-layer bake | **Missing** | See section 2 below | new package | xhigh |
| Sequencer card: one pass | **Missing** | Card and Edit preview go through `LegacyEntityPreview.renderState` → the species renderer, so the bake serves them with no code of their own. See the two traps in section 2 | CardModel, EditPreview | high |
| Cache the layer colour per entity, remove ~40 `Stream`/`Color` | **Mostly done** | `RecolourCache` on the entity. Left per animal per frame: `new int[]`, `new boolean[]` (DR 165-166), boxed `Float`, capturing lambdas and `Optional`s (DR 189, 382-392), `isMale()` read more than once | DR | medium |
| Throat bones | **Rule breaks a model as written** | See "Throat bones" | DR | high |
| Bone masks for overlay passes | **Mechanism wrong** | See "Bone masks" | new classes | xhigh |
| Per-animal render data in entity fields | **Pattern exists** | `recolourCache`, `cullingMemory`, `displayTintStep` are `Dinosaur` fields. No static map keyed by entity found in the renderer packages. Blink state and frame stamp: missing | Dinosaur | medium |
| Coverage-audit switch | **Missing** | Its acceptance line cannot pass today (section 3) | tool or test | medium |

### Audit lines

**15 Shadow. Done by F2.1, with another value.** `DR.getShadowRadius` (138-143) returns `super.getShadowRadius(state) * state.scale * state.ageScale`, and 0 for a dead animal or one in its egg. The adult radius is a constant per species renderer: Tyrannosaurus 0.95, Triceratops 0.85, Brachiosaurus 1.4, Velociraptor 0.4, Gallimimus 0.4, Dilophosaurus 0.55 = 0.6 × "the width of the body with its legs" (1.56, 1.45, 2.37, 0.67, 0.64, 0.92). The lead's answer is D1009 in the F2.1A hand-back. The audit line (0.75 × box width) would give 1.17, 1.09, 1.78, 0.50, 0.90, 0.71. It also contradicts itself: in the second size mode the box is the type's `sized()` box (T. rex 1.0 and Triceratops 2.0, against 1.56 and 1.45), so "0.75 × the current box" cannot be "the same in both size modes". Vanilla fades the shadow out at 16 blocks from the camera (`EntityRenderer.extractShadow`). Test: `GrowthClientGameTest.checkShadow` exists.

**16 Glow on every system. Missing; the audit is right.** GL `AutoGlowingGeoLayer` calls `RenderTypes.eyes` only when the system is not Windows; on Windows it uses its own pipeline (`EmissiveRenderType.buildNewInstance`, `SystemUtils.IS_OS_WINDOWS`). Its mask name comes from the texture on screen (`RenderUtil.getEmissiveResource`: `.png` → `_glowmask.png`), so a baked slot would ask for a mask that does not exist. It also submits at order 1 (`TextureLayerGeoLayer`), while colour layers use order rank + 1, so it would draw under them. After overriding texture, render type and order, nothing useful of the class is left. Use a small `GeoRenderLayer` of our own with `RenderTypes.eyes(mask)`, as vanilla's `EyesLayer` does. High.

**146 Eyeshine in the dark. Missing.** Existing mechanism: `level.getMaxLocalRawBrightness(pos)` = max(block, sky − skyDarken). The client updates skyDarken each tick (`ClientLevel.java:308`), and vanilla's shadow uses the same call on the client. Extract one boolean ticket. Clash with 147: a T. rex with its head inside a solid block at noon reads 0 there and would shine. Use the brightest of the three points when the head block is solid. Screens are full bright: no eyeshine. High.

**147 Light of a tall animal. Missing.** `EntityRenderer.getPackedLightCoords` is final and reads one point (the eye). Its two parts `getSkyLightLevel` and `getBlockLightLevel` are protected: override both in DR and take the brightest of feet, middle and head per channel, with one reused `MutableBlockPos`. GL reads `lightCoords` through its overriding ticket, so nothing else changes. A carcass passes its own light (CarcassRenderer.java:82) and needs the same rule or none. High.

**171 No mask, no glow. Missing.** GL and `TextureManager.getTexture` load a missing file as the checkerboard texture. Existence must be resolved at reload. `RenderTypes.eyes` blends by alpha and has no alpha cutout, so an opaque black texel does draw black. The asset test is a plain unit test. Medium.

**176 Outline. Missing.** Mechanism: `RenderType.outline()` (public) of the body's type gives the outline type; submit the body once more with it and `RENDER_COLOR = state.outlineColor`. The bone poses are shared, so the outline follows the crests and the clip. The line "an invisible animal keeps the outline that GeckoLib draws today" keeps a fault: GL draws it with `RENDER_COLOR`, which DR sets to the base layer's colour (DR 431-434), so it shows white or the body colour, not the team colour. Use one path for both. High.

**178 Clip after a gender change. Fault confirmed; test cannot pass as written.** GL's `setAnimation` ignores an equal `RawAnimation`, and the running `AnimationPoint` keeps the clip of the old file. Only the T. rex has two files today (`tyrannosaurus_rex_male`). Existing mechanism: `RestartableAnimationController.forceAnimationReset()`. Detect the change in `addRenderData` (it runs before `extractControllerStates`) by comparing `getAnimationResource` with an entity field. **But previews do not move at all:** the animal is never ticked, and `LegacyEntityPreview` extracts with partial tick 1.0, for which GL sets the time step to 0 (`checkControllerState`). By reading, the preview therefore stays at the start of the blend, which is the rest pose; a restart that blends would freeze the old pose. The preview needs its own age and a partial tick below 1, or `reset()`. Not run. High.

**399 Same colour after the bake. Missing.** Right functions: `LayerTint.pack` and `apply`. Allow 1 level of rounding against the GPU. High.

**401 Growth not in the key. Missing, easy.** Size is a pose scale (`scaleModelForRender`), and no layer depends on growth. Medium.

**809 Remove the recolour shader. Possible after the bake.** Users of it, complete list:
- Main: `RecolourRenderTypes`, `RecolourMode`, `RecolourMaskTexture`, `IrisHook`, `DinoColourLayer`, DR (tickets RECOLOURS, RECOLOUR_MODE, BASE_RECOLOURED, `getRenderType`), `layer/RecolourMask`, `layer/LayerVertexColours`, `entity/dinosaur/RecolourCache`, `Dinosaur.layerVertexColours`, `shaders/core/dino_recolour.vsh` and `.fsh`.
- The `RenderType.create` line of the access transformer and access widener (line 21 of each): `RecolourRenderTypes` is its only user.
- The debug stick switch (`DebugFlags.skipDinoColourLayers`, DebugStick.java:157) needs a new meaning.
- Tests: `RecolourModeTest`, `RecolourMaskTest`, `LayerVertexColoursTest`, `RecolourCacheTest`, client tests `DinosaurRecolour*`, `DinosaurPasses`, `F15bColourLayers`. **The brief must name them:** `required-tests.txt` lines 1667-1672, 1677-1684 and 2611-2620, `protected-files.txt` lines 2193-2194. `ArchitectureTest.REFLECTION_ALLOWED` names `IrisHook`.
- Keep in mind: backlog line 10912 (audit 487) wants a class that asks Iris for the shadow pass and stays. It needs the reflection part of `IrisHook`.
- With a shader pack the bake is a gain: a baked skin uses vanilla's `entity_cutout`, so no hand-over and no grey mask.

### Eyeshine: the `eyes` textures (PNG read)

| Species, sex | Texels | Iris | Pupil | Highlight | Outside UV |
| --- | --- | --- | --- | --- | --- |
| T. rex F | 50 | e1a12c 32, f5bb54 4 | 000000 12 | ffffff 2 | 0 |
| T. rex M | 50 | dea430 32, f2be57 4 | 000000 12 | ffffff 2 | 0 |
| Dilophosaurus F and M (same file) | 50 | e2b020 24, f9ca27 16 | 000000 8 | **fdfeff** 2 | 0 |
| Velociraptor F | 106 | a4af4f 64 and 5 more, 98 in all | **000004** 6 | **e5e5e5** 2 | 0 |
| Velociraptor M | 42 | 4 tones, 34 | **070202** 6 | ffffff 2 | 0 |

- "Black" and "pure white" as exact colours fail on the Dilophosaurus and both Velociraptors. Use limits: pupil = highest channel under 16; highlight = lowest channel 0xE0 or more; the rest is iris.
- **The Velociraptor's eyes are inside the UVs now.** Its `eyelids` (12 texels) still lie wholly outside and are not registered. That scope sentence is half out of date.
- The Velociraptor's eye texels are shared by other cube faces: `eye_Left/Right`, both sides of `forehead`, and the front of `headA` (on the female also the 64-texel patch). A glow by texel would light those faces too, where nothing hides them. Restrict the eyeshine pass to the `eye_*` bones. Not checked in a picture.
- T. rex, Dilophosaurus and Brachiosaurus have no eyelid file (Art list rows 243-244: Missing for the T. rex). Hide the eyeshine by state (resting or dead), not by an eyelid layer. The blink belongs to backlog 5938-5943 (D745) and does not exist.

### Throat bones

| Model | throatN against neckN |
| --- | --- |
| Tyrannosaurus F and M | throat1 child of neck1; throat2 to 4 are a chain under throat1: rule applies |
| Velociraptor | throat1 child of neck1; throat2 to 5 chain: rule applies |
| Dilophosaurus | throat1 child of neck1; throat2 to 5 not under their neck: rule applies |
| Gallimimus | throat1 child of neck1: nothing to do |
| Triceratops | **throat1 and throat2 hang under the jaw, so they are descendants of neck1 and neck2, not children. The rule would turn them twice** |
| Brachiosaurus | only throat1, under the jaw: nothing to do; the acceptance line is empty for this animal |

- Correct rule: a throatN that is **not a descendant** of neckN.
- Clips already key throat bones (T. rex 18 to 23 of 34 clips, Velociraptor 11 to 16 of 34). Copying the whole neck rotation would add to the artist's own. Copy only the rotation that code adds (sway, later the head look). Today the sway moves only `neck1` (`IdleSway.BONES`), whose throat bone is its child, so there is no visible gap from code before F2.11.
- Place: `DR.adjustModelBonesForRender`.

### Bone masks

- Per-pass visibility needs another way, because all passes share one snapshot set and draw later. `renderPosed` is public: the layer submits its own custom geometry, and inside `renderPosed` walks the bones with `RenderUtil.prepMatrixForBone` + `GeoBone.render`, skipping branches with no masked bone. That also gives "a clear bone with a drawing child is carried" for free.
- After the bake only the glow pass, the eyelid pass and later dirt or wound layers need masks.
- The scan needs the model (GL cache) and the PNG, so it must run after GL's own reload.

### Carcass and other users that draw a dinosaur

| User | Today | With the bake |
| --- | --- | --- |
| Carcass (D526) | Draws the live renderer with a display animal. Step 0 to 3 changes the genome's colours (`CarcassEntity.displayGenome`) and darkens white passes (`DARK_WHITE`) | Each step of each coloured carcass would be a new key: up to 4 bakes per carcass. A vertex colour gives the brightness (1, 0.85, 0.7, 0.55) with no bake, but not the lower saturation. Proposal: put the step in the key, and rebake only when it changes |
| Edit preview | Live recolour while the wheel is dragged | Trap 1, section 2 |
| Sequencer info card | Uncoloured animal; keeps a still picture and its render state (`CardModel.renderState`) | Trap 2, section 2 |
| Placed egg, egg shell, Incubator, Egg Printer | Item or egg models, no dinosaur skin | No bake |
| Solid black preview | Black vertex colour, layers off | Same with a baked skin, simpler |

## 2. The bake on the 26.2 pipeline

- **Where:** `extractRenderState` builds the key and asks the cache; the state carries the slot id. `getTextureResource` returns it; `getRenderType` stays GL's `RenderTypes.entityCutout(texture)`. No colour layers are submitted.
- **Frame start:** NeoForge has `RenderFrameEvent`; Fabric's rendering API lists no frame-start event (only level extraction and render events). A hook is not needed: extraction runs before any draw (`Minecraft.java:1320, 1328`), and the cache reuses only slots not drawn for 20 frames, so a bake inside extraction never changes a submitted skin. Needs one frame counter. Not verified in a run: writing a texture there.
- **Upload:** do not use `DynamicTexture`: it keeps its 4 MB `NativeImage` for life (512 MB of RAM at 128 slots). Use the way of `ReloadableTexture.doLoad`: create, write, close the image.
- **Slots:** `RenderTypes.entityCutout` is memoised for ever, so a fixed pool of names is right. `TextureManager.register` closes the old texture, and a render type looks its texture up again each frame.
- **Cutout or translucent:** the lead chose translucent with a switch (decision 3). Measured: with the base drawn opaque, **no visible texel of any of the 12 skins ends half clear** at full opacity, so the two look the same. (A lowered opacity can leave a few half-clear texels where the base is clear, at most 1,536 on one skin; forcing them solid is not visible in practice.) Translucent costs a sort of all quads each frame and moves the animal to the translucent phase, after the shadows (`FeatureRenderDispatcher.executeTranslucent`). Use cutout, force the final alpha to 0 or 255, and drop the switch.
- **Cost:** the design's "1 MB, 100,000 texels" holds only for the Gallimimus (116k to 149k). T. rex has 821k to 887k layer texels, the others 165k to 427k. But no layer has more than about 5,000 different colours, and most have a few hundred or less. Recolour through a small table per layer (one `apply` per different colour), not per texel.
- **Size:** eyes, teeth and nostrils use single-texel detail, so a smaller bake loses them. Keep 1024.
- **Untinted bases "baked at load, never evicted":** the Triceratops alone has 12 horn looks × 2 sexes, × 2 with yellow tips = 48 bases = 192 MB. Bake an untinted base on first request, not at load.
- **Eyelids:** not in the key. Else each sleep and each blink makes a bake. Draw them as one masked extra pass. "One model pass" then means awake, with no glow.
- **Reload:** NeoForge `AddClientReloadListenersEvent`, Fabric `ResourceLoader.get(PackType.CLIENT_RESOURCES)`. The mod has the Fabric call for server data only (FabricPlatformHelper.java:159): add a client twin.
- **Architecture test:** `client.renderer` code that names `api.dinosaur` can close a package cycle; `LayerVertexColours` and `DinoLayerLists` say so in their comments. Put the pure compositor beside `LayerTint` (int arrays only) and the GPU half in `client.renderer.bake`, fed from `entity.dinosaur` as `RecolourCache` is.

**Shape of the key, so that pigments and mixed sets fit**
- `BakeKey` = model id + ordered list of (texture id, packed colour, passes) + pigment part + carcass step. Mixed skin sets need nothing more, because each entry names its own file. The median must be looked up per variant, not own set only.
- Pigment tint (albino and so on): condition id + strength, quantised, applied per layer after `apply`. Animals can share it.
- Piebald, abundant, vitiligo, chimera: mask kind + patch seed + its rolled numbers. The seed makes the key unique per animal.
- Chimera: a second list of packed colours, chosen by the mask.
- Vitiligo: put a **spread step** (for example 0 to 16) in the key, not the tick. Then an animal rebakes at most 16 times in its life. Keep drawing the old slot until the new one is ready.

**Trap 1, the colour wheel.** The design waits until a key is stable for 10 frames. Today a drag shows live. Once the shader is gone, the Edit preview needs its own slot that bakes at once in every frame that changed.
**Trap 2, the still card.** A still card is drawn once and kept. If it was drawn before the bake was ready, it never updates. The picture key must include the slot. A kept state must also stamp "drawn", or its slot can be reused.

## 3. Lines that contradict each other, a decision or the code

| Line | Against | Proposal |
| --- | --- | --- |
| Bake decision 1 "drop the white second pass" | Audit 399; the code since F1.5 Task 8c | Follow 399: composite as often as `passes` says. One pass in place of two changes more than 8 levels on 38 % of the visible texels (Brachiosaurus F), 34 % and 23 % (Gallimimus M, F), 7 to 9 % (Triceratops, Dilophosaurus, Brachiosaurus M), under 1 % (T. rex), 0 % (Velociraptor). Decision 1 dates from before the recolour; its reason (the tint was lost) is gone |
| Bake decision 3 "translucent + switch" | "Render types stay batchable"; no visible difference | Cutout, no switch |
| Audit 15 "0.75 × box width" and its test | D1009 as built; the two size modes | Keep F2.1; delete or reword the line and the test |
| "Collapse the four frill variants" | The art | Delete the line |
| Throat rule "not its child" | Triceratops | "not its descendant", code rotation only |
| "The coverage audit reports no stray texels for each shipped overlay" | Stray texels exist in most sets: Velociraptor base 8.9k to 9.5k, Triceratops belly 12.7k and 6.1k in each male layer, Brachiosaurus belly 14.9k, Dilophosaurus frills 5.9k | They are harmless and are the artist's files. Limit the line to masks that code or agents make |
| "Mask from the species and gender" (16) and "one glow mask per species serves all its sets" | Skin sets with another model (Velociraptor JP3, Brachiosaurus JP3) have another UV layout; the male T. rex has its own model | One mask per model and gender |
| "Glow through `AutoGlowingGeoLayer`" | Audit 16 | Own layer with `RenderTypes.eyes` |
| "No layer file is a byte copy of the other gender's" | Dilophosaurus: all files are equal for both sexes. Gallimimus: 10 files, 6 of them male files that nothing draws | Art list work, not code |
| F2.1A decision numbers D984 to D1009 | The main register uses the same numbers for other things (D1003 = items on a live wire) | The controller renumbers |

## 4. Faults in today's code near this scope

1. DR 187-192 (marked `TODO(BUG)`): each drawn frame writes the synced value `DINOSAUR_HEAD_POS` on the client, from the bind-pose pivot in pixels, not blocks. The server never gets it. Its reader `TyrannosaurusRexEntity:127` runs on the server. Remove the write; it also makes objects every frame.
2. Audit 176: no outline on a visible animal; wrong outline colour on an invisible one.
3. Preview animals stand in the rest pose (by reading; see 178).
4. `CommonClientClass.getDinoLayers` returns a new list for an unknown species, so `RecolourCache` rebuilds every frame. No effect for the six species.
5. `getRenderRequirement` is dead (always true): remove it with `buildLayers`.

## 5. Acceptance lines and tests

| Line | Test kind | Missing for it |
| --- | --- | --- |
| Bake equals stack (399), key equality (376), cache rules (G8b) | Unit | The compositor and cache must be plain Java |
| Bake counter 1 while growing (401); 100 skins (C3) | Client GameTest | A bake counter to read; a frame counter |
| Shadow (15) | Exists: `GrowthClientGameTest.checkShadow` | Only the value text |
| Eyeshine at 6 and 7 (146); noon, midnight | Client GameTest | A fixture that sets light at the head |
| Blink hides eyes only (16) | **Not possible in F2.4** | Blink is D745 (F2.11). Test with resting and dead |
| Light of a tall animal (147) | Client GameTest reading `lightCoords` | - |
| Missing mask, then reload (171) | Client GameTest | A small test resource pack; `MachineWideFontClientGameTest` and `EggPrinterScreenClientGameTest` already switch packs |
| Outline (176) | Client GameTest that counts submissions: `DrawnAnimal` records `submitCustomGeometry` | It must record the render type |
| Preview clip (178) | Client GameTest | The preview must move first |
| Glow with `eyes` and no system question (16); no `dino_recolour` (809) | Unit over sources and files | - |
| Bone mask, throat | Client GameTest with `VertexReader`; mask scan as a unit test | - |
| Coloured T. rex "as before" (809) | Client GameTest picture compare | Take the reference pictures before the shader goes |
| Neck draws at the screen edge | **Done** in F2.1 (`CullingClientGameTest`) | - |
| Fps lines | Measured by hand | The figures 26 to 28 fps and 23 passes are from 1.20.1: measure a new baseline first |

## 6. Technical choices I recommend

1. Build order: pure compositor + key → cache + upload → renderer on the bake → previews and carcass → remove the shader (809) last.
2. Cutout; final alpha 0 or 255; one `RenderType` per slot; fixed name pool of `bake_edited_ceiling`.
3. Composite count from `passes`; colour table per layer.
4. No frame hook; bake inside extraction, one per frame; own upload class that closes the image.
5. One small emissive layer for glow marks and eyeshine, two masks, `RenderTypes.eyes`, order above every layer.
6. Light: override the two protected light methods.
7. Outline: one submission with `RenderType.outline()` in the outline colour, for visible and invisible animals.
8. Untinted base on first request; eyelids as a masked pass.
9. Vitiligo in steps in the key; carcass step in the key.

## 7. Questions a player would notice

1. When more differently coloured animals are in view than the cache holds, does an **unedited animal with a pigment condition** (albino, piebald, chimera) also lose its look? Today's rule says yes: it shows the normal painted skin. Recommended: treat a showing condition like an edit, so it always shows.
2. Eyeshine colour per species is still to be picked by the lead (scope: "picked during F2.4").

## 8. Not verified

- No game run: the preview rest pose (178), the glow on the Velociraptor's `forehead` and `headA`, and a texture upload during extraction come from reading only.
- Bake time and upload time: not measured.
- Iris: `entity_cutout` with a baked texture not tested.
- GeckoLib's Fabric jar was not compared with the NeoForge jar.
- UV boxes are rounded outward, so stray-texel numbers are lower bounds.
- `git status` in the worktree shows an untracked `tools/concept-render/eyeshine_species.py`. I did not make it.
