# Archie's Dinosaurs 1.0.8: client side (attachables, player poses, entity rendering, clips, UI)

Scope: the six areas in the brief only. Sources: Archie's decompiled source (`com.eternal_creations.archies_dino_mod`, short form `ad.` below), Astemir Re-Lib decompiled source (`com.astemir.astemirlib.re`, short form `re.`), and the raw jar assets (`assets/ec_ad`). All read only. Clip tables come from a script that reads the files as data (`python -I`, kept in the session scratchpad).

Nublar side checked: `graphify query` first, then `docs/plan/engineering-backlog.md`, `docs/project-plan.md`, `docs/codebase-analysis.md`, `.claude/rules/{animations,art-assets,gui}.md`, `DinosaurRenderer.java`, and the GeckoLib skill (GeckoLib 5.5.6 NeoForge, 5.5.5 Fabric, Minecraft 26.2).

Units: transition and blend times in Archie's code are seconds. Tween "speed" in the guidebook is progress per tick (0.1 = 10 ticks = 0.5 s).

---

## 1. Attachables

**Purpose.** A Bedrock-style attachable: an item has its own animated model that is drawn on the player's (or any humanoid's) bones instead of the vanilla item or armor render.

It is not dinosaur armor. Archie's has no dinosaur armor. "Armor" in `client/model/armor` is player armor (see 1.6). Saddles are bones in each dinosaur model (see 3.3).

### 1.1 Key classes

| Class | Role |
| --- | --- |
| `re.client.model.core.attachable.Attachable` (+ `Builder`) | One registration: model, first-person and third-person systems, use predicate, bone filter, mirroring flag |
| `re.client.model.core.attachable.AttachableSystem` | Per entity, per slot, per view: runs the clip graph and maps bones onto the target `HumanoidModel` parts |
| `re.client.model.core.attachable.Binding` | Enum of humanoid targets: `head`, `body`, `rightArm`, `leftArm`, `rightLeg`, `leftLeg`, `rightItem`, `leftItem` |
| `re.client.model.core.attachable.AttachableContainer` | Per-entity cache of systems, bucketed by slot x view; ticks and discards them |
| `re.client.model.render.renderer.AstemirAttachableRenderer#renderSingleAttachable` | Draws one attachable |
| `re.client.mixin.render.MixinItemInHandRenderer` | First-person hook (`renderHandsWithItems`, `renderArmWithItem`) |
| `re.client.mixin.render.model.layer.MixinItemInHandLayer` | Third-person hand hook |
| `re.client.mixin.render.model.layer.MixinHumanoidArmor` | Cancels vanilla armor when an attachable claims the slot |
| `re.client.model.render.renderer.feature.AttachableFeature` | Render layer added to every `LivingEntityRenderer` (by `MixinLivingEntityRenderer`) that draws armor-slot attachables |
| `ad.client.model.attachable.*Attachable` | The six item attachables (scythe, mace, rib bow, sculk bow, claws, horn) |
| `ad.client.model.registry.ADAttachableModels` | Model registration (`models/attachable/*.astemirmodel`) |

### 1.2 How one is defined

Code plus data. The model and its clips are data (`.astemirmodel`, see 4.1). The use rule, clip graph and texture choice are code.

```java
// ad.client.model.attachable.RibBowAttachable#create (shortened)
Attachable.of(firstPersonFactory, thirdPersonFactory, ADAttachableModels.RIB_BOW)
    .shouldUse(ADItems.RIB_BOW::get);
// first person: StateMachine[charge (item-use progress) 0.2 s, release (synced action) , hold 0.2 s]
system.setArmHeight(v -> release.isActive() ? 0 : v);   // stop vanilla equip bob
system.setAttackAnim(v -> release.isActive() ? 0 : v);  // stop vanilla swing
```

Builder options: `shouldUse`, `shouldDisplayBone(ctx, boneName)`, `shouldDisplaySecondHand`, `disableMirroring`, `disableFirstPerson`.

### 1.3 Bone and locator binding

- The model root bone carries a Molang `binding`, the Bedrock convention: `q.item_slot_to_bone_name(c.item_slot)` (scythe, bows) or a fixed slot `q.item_slot_to_bone_name('main_hand')` (horn, claws).
- If a bone has no binding, the bone name is matched to a `Binding` (`rightItem`, `head`, ...; snake-case vanilla names also match).
- If a root bone still has no binding, the slot decides: main hand to `rightItem`, off hand to `leftItem`, head to `head`, chest/legs/feet to `body`.
- Item bindings use a fixed hand offset: `(±1, -10, 1)` px, or `(±1, -31, 1)` px when the model has a root binding (`Binding.RIGHT_ITEM`).
- Third person: `AttachableSystem#applyBoneTransform` copies the target `ModelPart` pose (translation, rotation with x and y negated, scale), then adds the clip's local transform. If the player is also driven by a player clip (section 2), the clip's `rightItem`/`leftItem` bone state is added too (`VirtualAnimatorModule#supplyAttachables`).
- Left-handed players: the binding flips to the other side and x scale is negated, unless `disableMirroring()` is set (claws).
- `shouldDisplayBone` hides parts per context. Claws hide the off-hand piece in third person unless the item is two-handed.

### 1.4 First person vs third person

| | First person | Third person |
| --- | --- | --- |
| Hook | `MixinItemInHandRenderer#renderArmWithItem` (HEAD, cancels vanilla) | `MixinItemInHandLayer#renderArmWithItem` (HEAD, cancels vanilla); armor slots via `AttachableFeature` |
| Transform | Fixed camera-space pose: translate `(0.5, -0.8125, -1.375)` (or `(1.25, 0.125, -2.5)` with root binding), rotate `Y 180°`, then `ZYX(115°, 45°, -95°)`; equip drop `-0.6 x equippedProgress` | Bound to humanoid parts; root at `y = 1.501`, scale `(-1, -1, 1)` |
| Swing | Re-implements the vanilla first-person swing curve (45°/-20°/-80° terms) | Vanilla arm pose does the swing |
| Clips | `*_first_person` clips | `*_third_person` clips |
| Other hand | Hidden while the other hand uses a crossbow-type item, or when the attachable says `shouldDisplaySecondHand = false` | Normal |

The item can override vanilla `armHeight` (equip bob) and `attackAnim` (swing) through `AttachableSystem#setArmHeight` / `#setAttackAnim`. All six items set both to 0 while their own attack clip plays.

### 1.5 Animation of the attachable itself

- Each attachable runs its own `AnimatorModule` with a state machine. Typical graph: `use/charge` (progress from item use time, `ItemUseEvaluator`) to `release` or `attack` (synced `ActionState` time) to `hold`.
- Enter blends: 0.2 s (first-person hold, charge), 0.5 s (third-person hold, scythe attack exits), 0.1 s (bow release exit without fade-out).
- Default easing `SINE_IN` in, `SINE_OUT` out.
- Bone modifiers: horn rings show only after 10 ticks of use, and shift `y -0.2` in first person.
- Texture per item tier on one model (claws: copper, iron, gold, diamond, netherite).
- Glow: the horn adds a second layer `glow` with an "eyes, no cull" render type and a bloom post pass.
- Data `showing` channel: clips key bone visibility (rib bow arrow, horn rings).

### 1.6 Armor (player sets)

- `ad.client.ArchiesDinosaursClient#onInitializeClient` registers one Fabric `ArmorRenderer` per `ADArmorItem`.
- Models are vanilla `HumanoidArmorModel` meshes built in code (`ad.client.model.armor.*ArmorModel#setupOuter/#setupInner`, 128 x 128 texture). Extra cubes add horns, spikes, a snout.
- Slot shows parts: head = head + hat; chest = body + arms; legs = body + legs; feet = legs.
- `ad.client.model.armor.ADArmorModel#setupAnim` copies armor-stand poses.
- No dinosaur wears armor.

### 1.7 Flow (third person, held item)

1. Vanilla `ItemInHandLayer.renderArmWithItem` runs for a humanoid.
2. Mixin builds an `AttachableContext` (entity, slot, arm, parent model).
3. `Attachable.shouldUseSystem` loops all registered attachables.
4. The match gets or creates its `AttachableSystem` from the entity's `AttachableContainer`.
5. The system updates its clip graph, then binds root bones to the humanoid part.
6. The model draws its layers; vanilla item render is cancelled.

### 1.8 Ideas and weaknesses

- Good: one model and one clip set serve first and third person and both hands. Item-driven suppression of vanilla bob and swing is clean.
- Good: Bedrock `binding` Molang keeps placement in the model file, not in code.
- Weak: a linear scan over all attachables per hand per frame; the first-person pose is a magic constant; four mixins cancel vanilla paths at HEAD (conflict risk with other mods).

---

## 2. Player animation (riding and weapons)

**Purpose.** Plays keyframe clips on the vanilla player model (a "virtual" model with the player's bone names) and blends them with vanilla poses.

### 2.1 Key classes

| Class | Role |
| --- | --- |
| `re.client.model.virtual.VirtualModelManager` | Registers a virtual skeleton per `EntityType` (player: wide and slim) and per-feature clip files (`.astemiranim`) |
| `re.client.model.core.system.module.VirtualAnimatorModule` | Stacks registered entries by priority into a `LayerNode` chain; writes results onto `ModelPart`s |
| `re.client.model.virtual.VirtualHumanoidAdjustment` | Fades the clip off an arm that vanilla needs; crouch offset |
| `re.client.model.virtual.VirtualPartAnimation` | Per-`ModelPart` result (position, rotation, weights, visible), applied in the part render |
| `re.client.mixin.render.MixinLivingEntityRenderer#onSetupAnim` | Runs the virtual system just before `EntityModel.setupAnim` |
| `ad.client.animation.player.ADPlayerAnimations` | Registers 5 riding sets (priority 1) and 6 weapon sets (priority 2) |
| `ad.client.model.system.ADModifiers#mountPlayerModifier` | Rider body roll from mount turn rate |
| `ad.client.model.render.entity.layer.PassengerLayer`, `MultiPassengerLayer` | Draw the rider as a layer of the mount, at a bone or locator |
| `ad.mixin.client.LivingEntityRendererMixin` | Cancels the normal rider render (it is drawn by the mount instead) |
| `ad.mixin.client.CameraMixin` | Moves the camera to the animated seat position |
| `ad.client.model.render.entity.MountedListener#onUpdate` | Computes that seat position each frame |

### 2.2 Blending with vanilla

- Each entry has a weight, a priority, an optional bone mask, a mode and a flag.
- `OVERRIDE` (riding): keyed bones replace the vanilla rotation by slerp with the weight.
- `HYBRID` (weapons): keyed bones override; bones under a keyed parent get the clip rotation as a delta on top of vanilla.
- `yieldsToVanilla()`: on arms, weight x (1 - armFade). The arm fade rises 0.35 per tick when the arm is busy (swing, item use, non-default arm pose) and falls 0.2 per tick when free. So vanilla keeps control of an arm that swings or aims.
- Crouch: whole body moves down 3.2 px, head 4.2 px, fade 0.35 per tick in, 0.25 out.
- Weapon entries mask out `leftLeg` and `rightLeg`, so walking legs stay vanilla.
- Weapons mirror the clip when used in the left hand (`ClipNode.mirror(entity, action)`, `mirrorUse`).
- Head: `Modifier.lookAt()` re-adds vanilla head yaw and pitch on top of the clip.

### 2.3 Riding: how the player is posed

Each species has one `.astemiranim` with clips named `<species>.<state>`. The rider state machine mirrors the mount's state machine. Action clips take their time from the **mount's** synced `ActionState` (`ActionEvaluator.of(supplier)`), so rider and mount stay frame-locked. Run clips take the mount's run progress.

| Mount | Rider states (priority order) | Enter blend | Riding weight fade |
| --- | --- | --- | --- |
| Lushsaur | death, roar, eat, rest, hide, up (emerge), down (bury), up, down, attack3, attack4_trigger, attack1_trigger, attack2_trigger, run_attack, run, walk, idle | 0.2 s each | 0.2 s |
| Obsidiceratops | death, attack1_trigger, attack2_trigger, drink1, drink2, eat, agro, charge, run, walk, idle | 0.2 s | 0.2 s |
| Chorusoatl | death_ground, death_air_initial, fly_attack_trigger, attack1/2/3_trigger, scream, up, land, fly2 (glide), fly1, walk, idle | 0.2 s | 0.5 s |
| Coralosaur | death, special, victim clips (`vs.coralosaur.*_player`) for grab, drag_down, bury, rider clips grab_trigger, drag_down, bury, bite_trigger, swim, idle | 0.2 s | 0.5 s |
| Therimoss | death, throw_trigger, melee_trigger, beak, eat, jump, land, fall_idle, climb_start, climb_stop, climb_finish, climb_up, climb_down, climb_idle, run, walk, idle | 0.2 s | 0.5 s |

- Rider root roll: `mountPlayerModifier(mount, intensity 2.0, speed 0.2)`: target roll = `-turnRate x 2`, clamped to ±45°, lerped 0.2 per tick, only while the mount moves.
- Coralosaur victim: a grabbed player is a passenger at the mount's `head` bone (offset `0, -2.5, -3`) and plays the `vs.` clips.

### 2.4 Riding: how the rider is placed

1. `LivingEntityRendererMixin` cancels the rider's normal render when its vehicle is a `Mount`.
2. The mount's `PassengerLayer#render` draws the rider at the mount's `passenger` locator (saddled) or a body bone (unsaddled), plus an offset, inside the mount's pose stack. So the rider bobs with every keyframe.
3. Rider yaw: head yaw minus a clamp of ±85° to the mount body; above 50° difference it adds 20 %.
4. First person: the local player is skipped in this layer.
5. `MountedListener#onUpdate` stores the seat transform each frame; `CameraMixin#setup` (TAIL) moves the camera there, and keeps third-person distance.

Seat offsets per species (`Mount.MountPoint`):

| Species | Saddled point | Unsaddled point |
| --- | --- | --- |
| Lushsaur | locator `passenger` + (0, -0.7, 0) | bone `body` + (0, -0.7, -0.6) |
| Chorusoatl | locator `passenger` + (0, -0.8, 0) | bone `belly` + (0, -0.75, -0.75) |
| Obsidiceratops | locator `passenger` + (0, -0.6, 0) | bone `body` + (0, 1.15, -0.6) |
| Therimoss | locator `passenger` + (0, -0.6, 0) | bone `body` + (0, 1.15, -0.6) |
| Coralosaur | bone `harness` + (0, 0.5, -1) | bone `body` + (0, 2.35, -1); victim bone `head` + (0, -2.5, -3) |

### 2.5 Weapons: how the player is posed

| Item | Player clips | Weight | Priority | Mask | Mode |
| --- | --- | --- | --- | --- | --- |
| Chorus scythe | spin (blend in by spin weight); attack_1, attack_2 (mirrored per hand) | action weights | 3 / 2 | spin: all; attacks: no legs | hybrid, yields |
| Lushsaur mace | spin; attack | action weights | 3 / 2 | attack: no legs | hybrid, yields |
| Rib bow, sculk bow | charge (item-use progress), release | use 0.3 s fade + release weight | 2 | no legs | hybrid, yields |
| Scorching horn | blow_third_person (item-use progress) | use 0.3 s | 2 | no legs | hybrid, yields |
| Therimoss claws | attack_third_person; slide_third_person (while sliding on a wall with claws) | action; 0.3 s | 2 / 4 | no legs; slide: all | hybrid, yields; slide: override |

### 2.6 Two-handed mixins

- `ad.mixin.twohanded.AbstractContainerMenuMixin#clicked` blocks putting anything in the off-hand slot while the main hand holds an item tagged `ec_ad:two_handed`, and throws a two-handed item out of the off hand.
- `ad.mixin.client.twohanded.AbstractContainerScreenMixin#renderSlot` draws a white wash and `textures/gui/locked_slot.png` on the off-hand slot.
- `ad.mixin.twohanded.ServerGamePacketListenerImplMixin` guards the swap key on the server.
- These do not pose the player. The pose comes from section 2.5.

### 2.7 Ideas and weaknesses

- Good: rider clips read the mount's action clock, so rider and mount never drift.
- Good: arm yield to vanilla when the arm is busy; leg mask keeps vanilla walking under weapon clips.
- Weak: the rider is drawn by the mount layer and normal render is cancelled for every passenger of a `Mount`, a broad mixin. The camera follows an animated bone, which can be uncomfortable on a fast clip.
- Weak: the `_auto` rider clips and `static` clips are in the files but no code plays them.

---

## 3. Entity rendering

**Purpose.** Draws each mob from one `.astemirmodel` with a layered clip graph, procedural modifiers, physics chains and stacked texture layers.

### 3.1 Key classes

| Class | Role |
| --- | --- |
| `re.client.model.render.renderer.AstemirEntityRenderer#of` | Renderer builder: model chooser (baby or adult), listener, overlay, shadow |
| `re.client.model.core.system.ModelSystem.Listener` | Per mob `onInitialize` (graph, modifiers, physics) and `onUpdate` |
| `re.client.model.core.animation.node.{ClipNode, StateMachineNode, LayerNode, BlendNode, ModifierNode, TransitionNode}` | Clip graph |
| `re.client.model.CommonRootOperations` | Root pose: `SHAKING`, `SmoothBodyRotation`, `RollOnRotation`, `GRUMM_ROTATION`, `PitchOnSlope` |
| `re.client.model.core.animation.node.modifier.Modifier.Procedural#lookAtOrganic` | Head look |
| `re.client.model.core.system.module.PhysicsModule` | Tail and rope chains |
| `re.client.model.core.system.module.LegSolverModule` | Foot height per leg |
| `re.client.model.render.renderer.layer.BaseRenderLayer` | Texture layer with light, colour, condition, buffer components |
| `ad.client.model.render.ADRenderTypes` | `eyesNoCull`, `eyesTranslucent` render types |
| `ad.client.model.render.entity.mob.*Client` | One file per species |

### 3.2 Graph shape (all dinosaurs)

Every species uses the same three-level stack:

```
Modifiers( Layer( Layer( Locomotion, ActionStateMachine, w_actions ),
                  RootStateMachine, w_root ) )
Locomotion = Layer( idle, StateMachine[run_variant, run, walk], walkWeight )
```

- `LayerNode` here is "override, but only on bones the top clip keys" (`LayerNode#apply` checks `isModified`). So a clip that keys only the head overlays the head and leaves the rest. No species uses the `ADD` operation.
- Weights come from synced `ActionState` fades (`action.weight()`) or conditions with a smoothing time (`Weight.of(cond, 0.2F)`).
- A state machine takes the first true state in list order. A new state starts a transition of the given seconds with the given easing.
- On interruption during a blend, `TransitionNode#transitionTo` freezes the last frame as a snapshot and blends from it, so nothing pops.
- Walk and run clips play by distance, not time (`locomotion.walkEvaluator(k)`, `runEvaluator(k)`; `k` is a species speed factor).

### 3.3 Per species table

Blend = enter time in seconds; 0 = cut (the synced action fade still blends the whole layer).

| Species | Root ops | Locomotion | Action layer | Root layer | Easing in/out | Procedural and physics | Layers and visibility | Shadow |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Lushsaur | shake, smooth yaw 0.3, roll (15°, x0.8, 0.2), upside-down, baby scale | run_attack 0.2 (running and charging), run 0.2 (k 3.5), walk 0.2 (k 3.5) over idle | attack1 0, attack2 0, roar 0.1, eat 0, empty 0.5 | death 0, up 0.3, rest 0.3, down 0.2, emerge 0.2, bury 0.2, hide 0.3, attack3 0, attack4 0.1, empty 0.5 | sine in / sine out | look head; tail1, tail2, mace chain; rope + beetroot chain | `main`; moss hidden when sheared; saddle; mace | from synced radius |
| Chorusoatl | shake, smooth yaw 0.3, upside-down, baby scale (no roll) | ground: walk over idle; air: blend(fly_idle, [fly2 1.0 glide, fly1 1.0]) by flying motion; up 0.15, land 0.15, air 0.25, ground 0.25 | scream, shake, attack1, attack2, attack3, fly_attack (0) | death_air_fall_idle 0.1, death_air_ground_impact 0.1, death_ground 0.1; `blink` layered over all | sine in-out | look on `neck1`; root pitch and roll from flight; code sit pose | `main`, min block light 10; saddle, bandage, snaffle bones | 2.0 |
| Obsidiceratops | shake, smooth yaw 0.3, roll (20°, x1.3, 0.3), upside-down, baby scale | charge 0.2 (k 4.0), run 0.2 (k 4.0), walk 0.2 (k 3.5); walk weight x (1 - sit); attack1 standing vs attack1_move by walk weight | (none separate) | death, attack2, eat, agro, drink1, drink2 (0) | sine in / sine out | look head; tail chain (adult); code sit pose | lava texture by state + fade layer (alpha 1 - progress); full light 12; `glow` eyes + bloom; saddle, harness, rope bones; spear bones always hidden | 2.0 |
| Therimoss | shake, smooth yaw 0.3, roll (15°, x0.8, 0.2), upside-down, baby scale | run 0.2 (k 2.5), walk 0.2 (k 2.0); walk weight x grounded (0.2 s) | death, up 0.3, down 0.3, resting 0.3, eat, attack2, attack1, attack3, empty 0.5 | climb: start, stop, up 0.2, down 0.2, idle 0.2; climb_finish by blend (0.3 s smoothed); jump layer: jump, land, fall_idle 0.2, empty 0.3 | sine out / sine in | look head, neck at 0.5; root wall pitch + offset; tail chain | `main`; claw tier texture layer (adult with claws); 4 saddle bones; held projectile at `rightItem` | 1.7 |
| Sculksaur | shake, smooth yaw 0.3, roll (15°, x0.8, 0.2), upside-down | run3 0.2 (k 3.0), walk 0.2 (k 3.5) | run2 (bite on the run), listen, empty 0.5 | spawn, death, attack, tail_attack, explosion, roar, empty 0.5; `tendrils` layered on top by sense weight | sine in / sine out | look head; tail chain; leg solver on 2 feet | `main`; `glow` translucent eyes with alpha pulse + bloom; 6 wart groups shown by state | from synced radius; strength 0 while emerging or dead |
| Sculkraptor | shake, smooth yaw 0.3, roll (15°, x1.2, 0.3), upside-down, baby scale | run 0.2 (k 3.5), walk 0.2 (k 3.5); walk weight x (1 - sit) | scream, sniff, empty 0.2 | death, bite, ranged, empty 0.2 | sine in / sine out | look head; code sit (body -0.3, legs -20°) | `sculkraptor` | 0.65 |
| Coralosaur | shake, smooth yaw 0.3, upside-down, baby scale | idle: sleep (buried) or idle; swim (k 3.5) | grab, drag_down, bury, empty 0.5 | death, wake, down (camo), special, bite, empty 0.5 | library default | look head (45°, 45°) | `coralsauruss`; harness; back corals hidden when saddled; eyebrow when buried; 8 chest bones by slot; boat lead layer from `harness_leash` | from synced radius |

Code sit poses (no sit clip, weight from `sittingWeight`):

| Species | Bone changes at full sit |
| --- | --- |
| Chorusoatl | body x -22°, y -0.5; neck1 x +22°; legs x +42°; knees x -40°; wings y ∓30° |
| Obsidiceratops | body x +5°, y -1; legs z ±75°, x +30°, y -0.7 |
| Sculkraptor | body y -0.3; legs x -20° |

### 3.4 Head look, tail, turning, feet

- **Head look** (`lookAtOrganic(entity, 10, 0.1, 45, 65)` for most): each tick the angle moves 10 % of the gap, capped at 10° per tick; clamp yaw 45°, pitch 65° (Coralosaur 45°/45°). Therimoss adds half of it on the neck.
- **Body yaw**: `SmoothBodyRotation.of(0.3)`: model yaw lerps 30 % per tick toward body yaw.
- **Turn lean**: `RollOnRotation.of(max, intensity, speed)`: target roll = `-turnRate x intensity`, clamp ±max, lerp `speed` per tick, only while moving.
- **Tail**: `PhysicsModule.createChain(localMovement, turnSpeed)` with rest offset `(0, 0.15, 1)`, gravity `-0.03`, stiffness `0.15`, inertia `(0, 0.4)` for all tails. Rope: gravity `-0.08`, stiffness `0.03`, damping `0.97`, axes XZ.
- **Feet** (Sculksaur only): `LegSolverModule.addLeg(bone, footLocator, 1.5)`: 5 down rays per foot (centre and ±1.5), range 1, lerp 0.25 per tick, raises or lowers the whole leg bone (no joint solve). No root bone set, so the body does not drop.
- **Upside-down**: `GRUMM_ROTATION` (named mob easter egg).
- **Baby**: separate baby model and texture; `ADRootOperations.UPSCALE_BABY` scales by `1 / getScale()`.

### 3.5 Texture variants and special layers

- Each `.astemirmodel` packs its PNGs. A layer picks a texture by name (`ModelTexture.of(model, "main", RenderType::entityCutoutNoCull)`), or by a function of the mob (claw tier, lava state).
- State change crossfade: the previous texture draws on top with alpha `1 - progress` (Obsidiceratops lava).
- Glow: `eyesNoCull` (additive, no cull, no depth write) or `eyesTranslucent` (alpha-scaled additive), routed to a Re-Lib bloom post pass (`BufferComponent.postEffect(PostRenderType.MODEL_UNLIT, ..., BloomPass.class)`).
- Glow pulse: Sculksaur idle alpha `0.45 + 0.35 cos(t x 0.06)`; during roar 0.7-4.7 s an envelope (cubic-out over the first 15 %, sine-in over the last 20 %) times a ripple `0.85 + 0.15 sin(t x 1.2)`.
- Minimum block light per layer (Chorusoatl 10, Obsidiceratops 12).
- Damage: `OverlayComponent.livingEntityNoDeathOverlay()` keeps the red hurt tint but not the death tint.
- No LOD and no custom culling were found in the mob renderers.

### 3.6 Multipart

- `ad.mixin.multipart.*` adds Fabric part entities (`FabricEntityPart`) on both sides, and `EntityRenderDispatcherMixin#onRenderHitbox` draws each part box (yellow) in the F3+B view.
- Parts are not rendered models; the single model draws the whole mob.

### 3.7 Ideas and weaknesses

- Good: one graph template for all species; the snapshot blend on interruption; event tracks attached to clips.
- Good: saddle, harness, chests and tack are bones in the base model, shown by state. No extra model per item.
- Weak: graph is code only; tuning a blend needs a rebuild. Long state lists with many cuts (0 s) depend on the action fade to look smooth.
- Weak: leg solver only shifts whole legs; tail physics uses one set of values for every species.

---

## 4. Animation clips (`assets/ec_ad/animations` and model files)

`assets/ec_ad/animations` has **11** files, not 15: 6 weapon sets and 5 riding sets for the player. Mob clips live inside the binary `.astemirmodel` files (header `ASTEMIR-MODEL-1`, PNG blobs, then one JSON with `bones`, `locators`, `animations`). The tables below cover both.

Clip JSON: `name`, `length` (s), `loop` (`loop`, `hold`, or absent = play once), `bones{rotation, position, scale, showing, rotation_global}`, optional `effects{particle[], sound[]}`. Keyframes have `time`, `value`, optional `interpolation` (`catmullrom`) and `easing`.

### 4.1 Mob clips (adult models)

| Species | Clip (length s, loop) |
| --- | --- |
| Lushsaur | idle 4 L; walk 2 L; run 0.667 L; run_attack 0.667 L; attack1 0.75; attack2 0.79; attack3 1.25 H; attack4 1.96; roar 2.5; eat 4.75 H; rest 4 L; hide 0 L; bury 2.58 H; emerge 2.46 H; up 3.5 H; down 3.5 H; death 3 H |
| Chorusoatl | idle 1.92 L; blink 2.48 L; walk 1.92 L; fly1 2.96 L; fly2 5.76 L; fly_idle 1.32 L; up 0.88 H; land 0.68 H; shake 2.8; scream 5.56 H; attack1 1.52 H; attack2 2.8 H; attack3 1.68 H; fly_attack 1.56 H; death_ground 2 H; death_air_initial 3.5 H; death_air_fall_idle 2 L; death_air_ground_impact 1.58 H |
| Obsidiceratops | idle 4 L; walk 2.125 L; run 0.833 L; charge 0.833 L; eat 8 L; agro 4 H; attack1 2.625 H; attack1_move 2.625 H; attack2 3.29 H; drink1 4 H; drink2 8 H; death 1.5 H |
| Therimoss | idle 4 L; walk 1 L; run 0.75 L; resting 2 L; down 2.5 H; up 3.5 H; climb_idle 4 L; climb_up 0.75 L; climb_down 0.75 L; climb_start 1.17 H; climb_stop 1.33 H; climb_finish 3 H; eat 4.25 H; jump 0.75 H; fall_idle 1 L; land 1.25 H; attack1 2 H; attack2 3.5 H; attack3 2.75 H; death 2.5 H |
| Sculksaur | idle 1.92 L; walk 1.92 L; run1 0.8 L; run2 1.2 H; run3 0.8 L; listen 6.72 H; roar 5.72 H; attack 1.375 H; tail_attack 2.28 H; death 6.6 H; spawn 11.04 H; explosion 7.76 H; warts 1.92 L; tendrils 0.64 L |
| Sculkraptor | walk 0.833 L; idle 8 L; run 0.583 L; sniff 4.75 H; bite 1.25 H; ranged 2.17 H; scream 2.25 H; death 1.875 H |
| Coralosaur | look_at_target 0 L; breathable_bubbles 1 L; body_yaw 0 L; open_eyes 0 L; idle 3 L; sleep 3 L; wake 15 H; swim 3 L; bite 3 H; grab 2.25 H; drag_down 1.5 L; bury 4.79 H; special 3.5 H; camo 3 H; death 3 H; remove_corals 0 L |
| Archie (NPC) | look_at_target 0 L; idle 2 L; walk 1 L; run 0.583 L; swim 1.21 L; swim_idle 4 L; hurt 0.75; attack 2 H; sneak_idle 8 L; sneak_walk 1.5 L; swim_idle_transition 1.21 L |

L = loop, H = hold on last frame. Baby models repeat the adult clip names with small length changes (for example Obsidiceratops baby run 0.667, Coralosaur baby wake 9.5).

Code-name mismatch: `CoralosaurClient` asks for clip `down` for camo, but the model clip is `camo`. Several clips are never referenced in code (Sculksaur run1, warts; Coralosaur look_at_target, body_yaw, open_eyes, remove_corals; Chorusoatl baby `knock`). Re-Lib behaviour for a missing clip name was not checked.

### 4.2 Player clips (`animations/player`)

| File | Clips (length s, loop) |
| --- | --- |
| attachable/chorus_scythe | attack_1 1.25; attack_2 1.29; spin 1.875 H |
| attachable/lushsaur_mace | spin 2.75 H; attack 1 |
| attachable/rib_bow, sculk_bow | charge 0.72 H; release 0.29 H |
| attachable/scorching_horn | blow_third_person 3.5 |
| attachable/therimoss_claws | attack_third_person 1.25; slide_third_person 1 L |
| riding/chorusoatl | 20 clips, same lengths as the mob clips, plus `_auto`/`_trigger` attack pairs and `static` |
| riding/coralosaur | 15 clips incl. 3 `vs.coralosaur.*_player` victim clips and a `clear_animation` |
| riding/lushsaur | 18 clips; attack1_trigger 0.586 vs attack1_auto 0.75 |
| riding/obsidiceratops | 13 clips |
| riding/therimoss | 19 clips (jump 0.383 vs mob jump 0.75) |

Item model clips (`models/attachable/*`): `hold_first_person`, `hold_third_person` (0 s, pose only), and `<action>_first_person` / `<action>_third_person`. The sculk bow uses the reverse order (`first_person_charge`).

### 4.3 Conventions and typical lengths

- Names: short state names for most mobs (`idle`, `attack1`); Bedrock form `animation.ec_ad.<mob>.<clip>` for the two sculk mobs; `<mob>.<clip>` for rider files.
- Loop rule: locomotion and idles loop; actions hold or play once.
- Layered clips (key few bones, sit over everything): Chorusoatl `blink` (2 bones), Sculksaur `tendrils` (5 bones). No additive clips.

| Kind | Range (s) | Most common |
| --- | --- | --- |
| Walk | 0.83 - 2.125 | 1.92 - 2 |
| Run | 0.58 - 0.83 | 0.67 - 0.83 |
| Idle | 1.92 - 8 | 4 |
| Attack | 0.75 - 3.5 | 1.25 - 2.6 |
| Roar / scream | 2.25 - 5.72 | 2.5 - 5.6 |
| Death | 1.5 - 6.6 | 2.5 - 3 |

### 4.4 Keyframe events

- In data: only 9 clips carry `effects` (Lushsaur `rest`, Therimoss baby eat/fall_idle/land/attack1/attack2/death, Sculkraptor projectile idle). Particle events name an effect and a locator.
- In code (the main path): `ad.client.particle.effect.<Species>Effects` builds `AnimationEventTrack`s attached with `ClipNode.events(...)`. Events fire at seconds into the clip. Example: Lushsaur walk steps at 0, 0.5, 1.0, 1.5 s (2 s clip); tail stomp at 0.88 s spawns block particles at locator `ground2` and a camera shake (2.0, 15 adult; 1.0, 8 baby). Step sound pitch `0.8 + rand x 0.4` (baby 1.1 base). Steps play only on ground.
- Particles use Bedrock particle JSON (`assets/ec_ad/particles`) run by Re-Lib's `BedrockParticleManager`.

---

## 5. Screens and UI

### 5.1 Guidebook

**Purpose.** An animated field-guide book, opened by using the guidebook item (`ad.mixin.client.LocalPlayerMixin#openItemGui`).

Key classes: `ad.client.screen.guidebook.GuidebookScreen`, `book.AnimatedBookFlipper`, `ui.render.PageBuffer`, `ui.render.PageCurlMesh`, `ui.PopupManager`, `book.CategoryTabs`, `book.BadgesPage`, `data.XmlReader`, `data.ElementFactories`, `ui.animation.{AppearAnimation, HoverAnimation, ClickAnimation}`.

Data format: one XML file per language (`assets/ec_ad/guidebook/<lang>.xml`, 14 files, en_us 50 KB).

```xml
<root badges="info">
  <category id="lushsaur">
    <page src="infos/1">            <!-- full-spread background image -->
      <container popup="popups/1" hover-animation="scale" x="63" y="63" w="140" h="70">
        <image src="images/1" absolute="true" w="576" h="320"/>
      </container>
      <label hex="#573d19" x="81" y="48">Herbivore</label>
```

Tags: `category`, `page`, `label` (with inline `b`, `u`, `br`, `color`, `keybind`, `a href`), `image` (with `src-x/y`, `texture-width/height`), `container` (popup target), `popup-content`, `recipe item="..."`, `button`. Positions are absolute pixels on a 576 x 320 spread.

Flow:
1. Screen opens: page-turn sound; root plays an appear tween (scale 0 to 1, step 0.12 per tick, `Back OUT 1.2`; slide step 0.15).
2. The book is drawn at 576 x 320, scaled 0.75 and fitted to the window (`Viewport2D`).
3. Each page spread is rendered once into an off-screen `TextureTarget` (`PageBuffer`), then drawn on a curled 32-slice mesh during a flip (`PageCurlMesh`: wave 2.6 cycles, whip 0.48, lift 18 px; fast flip 3.2, 0.65, 26 px).
4. Flip speed and easing: single page `QUAD_IN_OUT` 0.09/tick (about 0.55 s); multi-page start `QUAD_IN` 0.22, middle `LINEAR` 0.62, last `QUAD_OUT` 0.16; jumps of more than 3 spreads skip 2 at a time. Page sound pitch `0.95 + speed x 1.2 + rand 0.15`, at most every 2 ticks.
5. Category markers slide on hover (12.8 px right or 8 px left, 0.3/tick, `SINE_OUT`) and appear with a shift (48 px, 0.1/tick).
6. Clicking a container opens a full-spread popup image: scale `Back OUT 1.2` (0.12/tick) with a slide from below (80 % of height); Esc or inventory key closes it with `Back IN`.
7. Buttons: appear slide from below (0.3/tick); click "ding" (rotate ±10°, 3 swings, 0.1/tick).
8. Badges page: one stamp per advancement, on or off from the client advancement progress.
9. Recipe widget: looks up the crafting recipe in `RecipeManager` and cycles tag options every 20 ticks.

3D previews: none in the guidebook. "Popups" are painted images of the creature on parchment (the Lushsaur popup is a pre-rendered model shot). Live 3D previews exist only in the mount inventory and Archie's dialog (5.2).

### 5.2 Other screens

| Screen | Look | Notes |
| --- | --- | --- |
| `DinoScreen` (mount inventory) | `textures/gui/dino.png`: vanilla grey 176 x 188 panel, black preview box, saddle slot, player inventory | Live mount preview follows the mouse: yaw `atan(dx/40)`, pitch `atan(dy/40) x 0.35`, scale 6 |
| `TherimossScreen` | Same panel, saddle + claws slots | |
| `CoralosaurScreen` | Same panel, 8 chest slots shown per chest | |
| `ArchieDialogScreen` | `talk.png`: grey 256 panel, black portrait box, off-white speech bubble | Live Archie portrait (`InventoryScreen.renderEntityInInventoryFollowsMouse`), voice lines |
| `ScorchingHornScreen` | `scorching_horn.png`: plain grey rounded panel | Pet list (`ObjectSelectionList`) and a teleport button |

### 5.3 HUD

No HUD overlay was found: no riding stamina bar, no taming bar, no custom crosshair (no `HudRenderCallback` or Gui mixin in the client code).

### 5.4 Visual style

- Guidebook: hand-painted parchment pages in tan and brown (`#573d19` text, `#947546` sub-labels), a blue book cover with orange corner caps, torn-paper photo frames, pixel icons for abilities and diets, hearts and swords as stat pips, brown arrow tabs with white glyphs (paw, egg, item) as category markers, a stitched spine on the badge page.
- Container screens: plain vanilla grey with no theming.

### 5.5 Weaknesses

- Text positions are absolute per language file, so every translation repeats the layout (14 copies).
- Page art is baked images; changing a creature means repainting.
- Container screens reuse a vanilla look with no theme.

---

## 6. `assets/ec_ad/punchy_rules`

One file, `ignore_items.json`. It is data for a separate first-person animation mod (the file says `"requires_mods": ["ec_ad"]`; Archie's own code never reads it). It lists items whose hand animation that mod must leave to Minecraft: one hand for the two bows and the horn, both hands for the mace, the scythe and the `ec_ad:claw` tag. Purpose: stop the other mod from fighting Archie's attachable and player clips.

---

## Fit check against Nublar

Nublar facts used:

- GeckoLib 5.5.6 / 5.5.5 render-state pipeline; `DinosaurRenderer` uses `DataTicket`s, `BoneSnapshots` (`setHidden`), colour layers (`DinoColourLayer`), a culling box from model bounds.
- Plan F2.3 "procedural layers (D333)" table: head overlay, breathing sway, footfall bounce, body pose (D380), leg IK (D393), neck and tail bend, head look (critically damped spring with per-bone weights), neck reach, tail lag (damped spring per bone, chain lag, keep-out), control bones (D348), layer runner (D403), distance gate 32 blocks, input rule (D416). Turn lean D337 after Beta. Clip crossfade 4 ticks through the GeckoLib transition length. Footsteps through GeckoLib keyframe events.
- Vehicles F4.2: "Seats sit at model locators".
- Guns F4.3 blocked on D08. No dinosaur riding item in the plan. Guide book: in the "not in" list and in "Candidates (not decided)".
- GUI rule: each machine GUI follows its own approved mock-up.

## Ideas

| Idea | Where (Archie's / Re-Lib) | Verdict | Nublar counterpart or gap | Effort |
| --- | --- | --- | --- | --- |
| Item model drawn on humanoid bones, own clips per view | `re.Attachable`, `AttachableSystem` | COVERED | GeckoLib `GeoItem` + `GeoItemRenderer`, perspective-aware items (`ITEM_RENDER_PERSPECTIVE`) | - |
| Armor as custom model on the player | `ArmorRenderer` + `HumanoidArmorModel` meshes | COVERED | GeckoLib `GeoArmorRenderer`; vanilla equipment models | - |
| Pose the vanilla player body with keyframe clips (weapons) | `re.VirtualModelManager`, `VirtualAnimatorModule` | LEAVE | GeckoLib does not pose the player model; only guns (F4.3) would need it, and F4.3 is blocked on D08 | L |
| Arm yields to vanilla when busy (fade 0.35 in / 0.2 out per tick) | `re.VirtualHumanoidAdjustment` | LEAVE | Reference for F4.3 only, if it is unblocked | - |
| Rider clips read the mount's action clock | `ad.OnLushsaurPlayerAnimations` etc. | LEAVE | No dinosaur riding in the plan | - |
| Rider drawn by the mount at an animated seat; camera follows the seat bone | `PassengerLayer`, `CameraMixin` | LEAVE | Vehicle seats at model locators already planned (F4.2); broad render-cancel mixin | - |
| Rider body roll from mount turn (x2, ±45°, 0.2/tick) | `ADModifiers#mountPlayerModifier` | LEAVE | No dinosaur riding | - |
| Two-handed lock on off-hand slot | `twohanded` mixins | LEAVE | No two-handed item planned | - |
| Tack, chests, gear as hidden bones shown by state | `Modifier.visibility` on saddle/harness bones | COVERED | GeckoLib `BoneSnapshots#setHidden` (used for the Brachiosaurus crests) | - |
| Texture per item tier on one model | Claws layer | COVERED | GeckoLib texture per render state | - |
| Emissive layer | `eyesNoCull` + bloom | COVERED | GeckoLib `AutoGlowingGeoLayer` (`_glowmask`); bloom pass is a shader pipeline Nublar should not add | - |
| Crossfade texture when a state changes (alpha 1 - progress) | Obsidiceratops lava | LEAVE | No planned dinosaur texture state change | - |
| Glow alpha envelope tied to an action's time | Sculksaur roar | LEAVE | No glowing species planned | - |
| Override layer only on keyed bones (blink, tendrils over all) | `LayerNode#apply` | COVERED | Plan head overlay (D341) and the layer runner (D403) | - |
| Snapshot blend when a transition is interrupted | `TransitionNode#transitionTo` | COVERED | GeckoLib controller transitions; plan uses a 4-tick crossfade | - |
| Distance-driven walk and run clips | `walkEvaluator`, `runEvaluator` | COVERED | `MovementGait` (leg cycle by ground speed over stride), D411 mix | - |
| Head look: 10 % of gap per tick, cap 10°/tick, 45° yaw, 65° pitch | `lookAtOrganic` | COVERED | Plan head look (spring + per-bone weights), stronger | - |
| Turn lean (roll = -turnRate x 0.8..1.3, clamp 15-20°, lerp 0.2-0.3) | `RollOnRotation` | TAKE | D337 turn lean values are open. Use these only as reference start values in the task plan; tune by eye in game. No code from Archie's | S |
| Tail chain (gravity -0.03, stiffness 0.15, inertia 0.4) | `PhysicsModule` | COVERED | Plan tail lag (damped spring per bone, chain lag, keep-out) | - |
| Foot height by 5 rays per foot | `LegSolverModule` | COVERED | Plan ground sampler (D381) and leg IK (D393), more exact | - |
| Smooth body yaw (30 % per tick) | `SmoothBodyRotation` | COVERED | `TurnEasing` | - |
| Code sit pose by rotating bones with a weight | Chorusoatl, Obsidiceratops, Sculkraptor | LEAVE | Sit clips are art-list rows (placeholders or exports); no design for missing clips | - |
| Attack clip swap standing vs moving by walk weight | Obsidiceratops attack1 / attack1_move | LEAVE | Needs clips that do not exist | - |
| Event tracks in code with ground checks, size-scaled pitch and camera shake | `<Species>Effects` | COVERED | GeckoLib keyframe markers; plan "footsteps through GeckoLib 5 keyframe events". Camera shake on steps is a game-facing choice, not in plan | - |
| Multipart hitbox debug draw | `EntityRenderDispatcherMixin` | COVERED | Nublar `PartEntity` exists (debug draw on Fabric not checked) | - |
| Baby model swap + upscale | `UPSCALE_BABY` | LEAVE | Nublar scales one model by growth (`scaleFactor`) | - |
| Guidebook: XML pages, page curl on render-to-texture, Back-eased popups, advancement badges | `guidebook/*` | LEAVE | Guide book is "not in" / undecided candidate. Record as reference only | - |
| Animated widget tweens (appear slide, hover slide/scale 1.05, click ding) | `ui/animation/*` | LEAVE | Machine GUIs follow approved mock-ups; reference only | - |
| Mount inventory with live preview following the mouse | `DinoScreen` | COVERED | Vanilla `InventoryScreen.renderEntityInInventoryFollowsMouse` | - |
| Rules file telling a first-person mod to leave items alone | `punchy_rules` | LEAVE | Other-mod compatibility data; out of scope | - |
