# Popular non-animation, non-camera mods the F4.7 guns must live with (checked 2026-12-25 UTC)

Tags: **[read]** = I read the file, API answer or page myself; **[search]** = search snippet or summary; **[computed]** = I derived it from read data; **[inf]** = inference. "F" = Fabric, "N" = NeoForge. Download counts are all-version totals from the public API, so they rank popularity and not 26.2 use.

Also read before this file: round two `vanilla_26_2_and_mod_code_checks.md` (Vulkan, TACZ scopes), round three `repo_and_vanilla_code_checks.md` (claim mods), and `Optimization and tech mod survey/render_pipeline_mods.md` (Sodium, ImmediatelyFast internals). Their facts are not repeated here unless a gun consequence is new.

Two corrections or constraints found for the report writer:
- Round two says Iris bug #2467 "Iris breaks TACZ scopes" is open. It is **closed** (opened 2024-09-07). [read] [Iris #2467](https://github.com/IrisShaders/Iris/issues/2467)
- Lead decision D589 (2026-12-11) puts other-mod testing in package BH.2 and says "Feature packages start no compat work; a real issue found earlier may be fixed". F4.7 can follow the coding conventions below, but its optional hooks and mod runs belong in BH.2 unless the lead changes D589. [read] `docs/plan/engineering-backlog.md` line 12905

## Which popular mods can break guns or be broken by them, ranked by downloads? (and 26.2 / Vulkan state)

### Takeaway
The high-download risks on 26.2 are the render stack (Sodium, Iris, Entity Culling, ImmediatelyFast, ETF/EMF), inventory mods, controller and key mods, and Better Combat / Combat Roll. Most heavyweight item-overhaul mods (Epic Fight, Tinkers', Apotheosis, Create, Tetra, KubeJS) have no 26.2 build, so they cannot be promised or tested.

### Cited Findings
Ranked table. Counts and states [read] from the [Modrinth API](https://api.modrinth.com/v2/search) (`/v2/project/{slug}` and `/version`) by script; "State" lists only Fabric/NeoForge files. The interaction column is a summary; evidence is below. Tier is my proposal (see last section).

| Mod (Modrinth slug) | Modrinth downloads | State | Tier | Interaction with guns (short) |
|---|---|---|---|---|
| [sodium](https://modrinth.com/mod/sodium) | 269.8M | 26.2 F+N | 1 | Chunk/entity renderer; culls entities by visible section; Vulkan experimental |
| [iris](https://modrinth.com/mod/iris) | 205.8M | 26.2 F+N | 1 | Shader packs; custom pipelines need assignPipeline; no Vulkan on 26.2 |
| [entityculling](https://modrinth.com/mod/entityculling) | 203.6M | 26.2 F+N | 1 | Hides AND stops client-ticking occluded entities |
| [ferrite-core](https://modrinth.com/mod/ferrite-core) | 178.4M | 26.2 F+N | 1 | Memory only; no gun hook expected [inf] |
| [lithium](https://modrinth.com/mod/lithium) | 155.0M | 26.2 F+N | 1 | Replaces server collision/entity searches; rays vs multipart dinosaurs |
| [immediatelyfast](https://modrinth.com/mod/immediatelyfast) | 147.9M | 26.2 F+N | 1 | Batches HUD/text/render types; Vulkan OK |
| [xaeros-minimap](https://modrinth.com/mod/xaeros-minimap) | 126.5M | 26.2 F+N | 2 | Entity dots; default keys |
| [entitytexturefeatures](https://modrinth.com/mod/entitytexturefeatures) | 118.4M | 26.2 F+N | 2 | Reads _e/random variant file names; CEM via EMF |
| [sodium-extra](https://modrinth.com/mod/sodium-extra) | 114.6M | 26.2 F+N | 2 | Particle/animation toggles |
| [entity-model-features](https://modrinth.com/mod/entity-model-features) | 112.2M | 26.2 F+N | 2 | Resource-pack entity models; vanilla player parts can move |
| [appleskin](https://modrinth.com/mod/appleskin) | 104.9M | 26.2 F+N | 3 | Food HUD; no gun interaction |
| [jei](https://modrinth.com/mod/jei) | 90.5M | 26.2 F+N | 1 | Recipe view; needs component subtypes |
| [modernfix](https://modrinth.com/mod/modernfix) | 88.6M | 26.1.2 only N | 2 | No 26.2; lazy model/resource loading |
| [continuity](https://modrinth.com/mod/continuity) | 84.2M | 26.2 F | 3 | Block CTM; not guns |
| [simple-voice-chat](https://modrinth.com/mod/simple-voice-chat) | 81.9M | 26.2 F+N | 2 | Voice volume separate; repo plans dinosaur hearing |
| [moreculling](https://modrinth.com/mod/moreculling) | 81.1M | 26.2 F+N | 2 | Block face/item-frame culling |
| [jade](https://modrinth.com/mod/jade) | 78.1M | 26.2 F+N | 2 | Look-at panel |
| [zoomify](https://modrinth.com/mod/zoomify) | 77.2M | 26.2 F+N | 2 | Extra zoom key; multiplies scope FOV [inf] |
| [dynamic-fps](https://modrinth.com/mod/dynamic-fps) | 76.8M | 26.2 F+N | 3 | Throttles unfocused client |
| [mouse-tweaks](https://modrinth.com/mod/mouse-tweaks) | 68.7M | 26.2 F+N | 1 | Slot clicks only |
| [lambdynamiclights](https://modrinth.com/mod/lambdynamiclights) | 68.0M | 26.2 F+N | 2 | Data-driven held-item light |
| [sound-physics-remastered](https://modrinth.com/mod/sound-physics-remastered) | 59.9M | 26.2 F+N | 2 | Reverb/occlusion on every sound, per-sound CPU |
| [badoptimizations](https://modrinth.com/mod/badoptimizations) | 51.9M | 26.2 F+N | 2 | Caches lightmap/sky; affects night-vision scope trick |
| [essential](https://modrinth.com/mod/essential) | 51.7M | 26.2 F+N | 2 | Friend hosting; high latency |
| [krypton](https://modrinth.com/mod/krypton) | 47.9M | 26.2 F | 3 | Network stack |
| [indium](https://modrinth.com/mod/indium) | 46.8M | no 26.x (1.21.1 F) | 3 | Dead: Sodium implements the Fabric Rendering API itself |
| [controlling](https://modrinth.com/mod/controlling) | 45.4M | 26.2 F+N | 1 | Shows key conflicts |
| [c2me-fabric](https://modrinth.com/mod/c2me-fabric) | 45.0M | 26.2 F | 2 | Chunk threading |
| [inventory-profiles-next](https://modrinth.com/mod/inventory-profiles-next) | 43.9M | 26.2 F+N | 1 | Sorting/auto-refill |
| [enchantment-descriptions](https://modrinth.com/mod/enchantment-descriptions) | 41.9M | 26.2 F+N | 2 | Needs enchantment .desc lang keys |
| [distanthorizons](https://modrinth.com/mod/distanthorizons) | 40.3M | 26.2 F+N | 2 | LOD terrain past vanilla view; Vulkan via Blaze3D |
| [oculus](https://modrinth.com/mod/oculus) | 40.0M | no 26.x (1.20.1 N) | 3 | No 26.x |
| [embeddium](https://modrinth.com/mod/embeddium) | 39.6M | no 26.x (1.21.1 N) | 3 | No 26.x |
| [patchouli](https://modrinth.com/mod/patchouli) | 38.7M | 26.1.2 only F+N | 3 | 26.1.2 NeoForge/Fabric only |
| [curios](https://modrinth.com/mod/curios) | 35.6M | 26.2 N | 2 | Back/belt slots (NeoForge) |
| [emi](https://modrinth.com/mod/emi) | 32.3M | no 26.x (1.21.1 F+N) | 3 | No 26.x |
| [visuality](https://modrinth.com/mod/visuality) | 32.2M | 26.2 F | 3 | Extra hit particles |
| [carry-on](https://modrinth.com/mod/carry-on) | 29.5M | 26.2 F+N | 2 | Can pick up a mounted gun entity/block |
| [create](https://modrinth.com/mod/create) | 29.4M | no 26.x (1.21.1 N) | 3 | No 26.x official |
| [rei](https://modrinth.com/mod/rei) | 28.3M | 26.2 F+N | 2 | Recipe view |
| [controlify](https://modrinth.com/mod/controlify) | 26.9M | 26.2 F+N | 2 | Auto-adds modded key mappings to controller |
| [spark](https://modrinth.com/mod/spark) | 25.9M | 26.2 F+N | 2 | Profiler |
| [noisium](https://modrinth.com/mod/noisium) | 25.7M | no 26.x (1.21.1 F+N) | 3 | No 26.x |
| [lootr](https://modrinth.com/mod/lootr) | 25.5M | 26.2 F+N | 2 | Per-player loot; keeps loot tables |
| [physicsmod](https://modrinth.com/mod/physicsmod) | 25.3M | 26.2 F+N | 3 | Item/ragdoll/debris physics |
| [open-parties-and-claims](https://modrinth.com/mod/open-parties-and-claims) | 25.0M | 26.2 F+N | 1 | Claims |
| [particle-rain](https://modrinth.com/mod/particle-rain) | 24.5M | 26.2 F+N | 3 | Weather particles only |
| [attributefix](https://modrinth.com/mod/attributefix) | 24.4M | 26.2 F+N | 2 | Raises attribute caps (armour/toughness can exceed vanilla maxima) |
| [kubejs](https://modrinth.com/mod/kubejs) | 24.0M | 26.1.2 only N | 3 | 26.1.2 NeoForge only |
| [travelersbackpack](https://modrinth.com/mod/travelersbackpack) | 22.9M | 26.2 F+N | 2 | Back slot + tool slots, draws on back |
| [bobby](https://modrinth.com/mod/bobby) | 22.8M | 26.2 F | 3 | Client chunk cache |
| [sophisticated-backpacks](https://modrinth.com/mod/sophisticated-backpacks) | 22.4M | 26.2 N | 2 | Item storage; NeoForge |
| [sodium-dynamic-lights](https://modrinth.com/mod/sodium-dynamic-lights) | 21.3M | 26.1.2 only F+N | 3 | 26.1.2 only |
| [polytone](https://modrinth.com/mod/polytone) | 21.0M | 26.2 F+N | 3 | Resource-pack driven colours/particles |
| [servercore](https://modrinth.com/mod/servercore) | 20.9M | 26.2 F+N | 2 | Optional activation range skips entity ticks |
| [particle-core](https://modrinth.com/mod/particle-core) | 20.8M | 26.2 F+N | 2 | Culls/limits particles |
| [ixeris](https://modrinth.com/mod/ixeris) | 20.7M | 26.2 F+N | 3 | Threaded events |
| [chloride](https://modrinth.com/mod/chloride) | 20.3M | 26.2 F+N | 2 | Entity distance culling |
| [replaymod](https://modrinth.com/mod/replaymod) | 20.0M | 26.2 F | 2 | Records packets (Fabric) |
| [vmp-fabric](https://modrinth.com/mod/vmp-fabric) | 19.6M | 26.2 F | 2 | Server many-player tracking changes |
| [scalablelux](https://modrinth.com/mod/scalablelux) | 18.3M | 26.2 F+N | 3 | Light engine |
| [better-combat](https://modrinth.com/mod/better-combat) | 18.2M | 26.2 F+N | 2 | Melee overhaul by weapon data or id regex |
| [accessories](https://modrinth.com/mod/accessories) | 16.3M | no 26.x (1.21.1 F+N) | 3 | No 26.x on Modrinth |
| [immersive-aircraft](https://modrinth.com/mod/immersive-aircraft) | 16.1M | 26.2 F+N | 2 | Riding + own keys |
| [artifacts](https://modrinth.com/mod/artifacts) | 15.1M | 26.1.2 only F+N | 3 | 26.1.2 only |
| [guard-villagers](https://modrinth.com/mod/guard-villagers) | 14.4M | 26.2 N | 3 | NPC combat AI |
| [flashback](https://modrinth.com/mod/flashback) | 14.0M | 26.2 F | 2 | Records (Fabric) |
| [subtle-effects](https://modrinth.com/mod/subtle-effects) | 13.9M | 26.2 F+N | 3 | Extra particles |
| [spartan-weaponry](https://modrinth.com/mod/spartan-weaponry) | 13.8M | no 26.x (1.20.1 N) | 3 | No 26.x |
| [better-block-entities](https://modrinth.com/mod/better-block-entities) | 13.5M | 26.2 F+N | 3 | Vanilla block entities only |
| [gravestone-mod](https://modrinth.com/mod/gravestone-mod) | 13.3M | 26.2 N | 2 | Death drops |
| [lootjs](https://modrinth.com/mod/lootjs) | 12.7M | 26.1.2 only N | 3 | 26.1.2 NeoForge only |
| [legendary-tooltips](https://modrinth.com/mod/legendary-tooltips) | 11.5M | 26.2 F+N | 3 | Tooltip frame |
| [neat](https://modrinth.com/mod/neat) | 11.2M | 26.2 F+N | 3 | Health bars over mobs |
| [pehkui](https://modrinth.com/mod/pehkui) | 11.1M | no 26.x (1.21.1 F+N) | 3 | No 26.x; player scale |
| [simply-swords](https://modrinth.com/mod/simply-swords) | 10.8M | no 26.x (1.21.1 F+N) | 3 | No 26.x |
| [asyncparticles](https://modrinth.com/mod/asyncparticles) | 10.4M | 26.2 F+N | 2 | Ticks/renders particles off-thread option |
| [item-borders](https://modrinth.com/mod/item-borders) | 9.5M | 26.2 F+N | 3 | Tooltip/slot frame |
| [create-big-cannons](https://modrinth.com/mod/create-big-cannons) | 8.7M | no 26.x (1.21.1 N) | 3 | No 26.x |
| [voxy](https://modrinth.com/mod/voxy) | 8.6M | 26.2 F | 3 | Fabric, OpenGL only |
| [dynamic-lights](https://modrinth.com/mod/dynamic-lights) | 8.2M | 26.2 F+N | 2 | 26.2 alternative light mod |
| [immersive-armors](https://modrinth.com/mod/immersive-armors) | 7.9M | 26.2 F+N | 2 | Extra armour sets change TTK |
| [nvidium](https://modrinth.com/mod/nvidium) | 7.8M | 26.2 F | 3 | Terrain only |
| [combat-roll](https://modrinth.com/mod/combat-roll) | 7.2M | 26.2 F+N | 2 | Default key R = reload |
| [ae2](https://modrinth.com/mod/ae2) | 6.7M | 26.2 N | 2 | Stores items with components (NeoForge) |
| [hold-my-items](https://modrinth.com/mod/hold-my-items) | 6.4M | 26.2 F+N | 2 | Replaces first-person item animation |
| [vulkanmod](https://modrinth.com/mod/vulkanmod) | 5.6M | 26.1.2 only F | 3 | No 26.2 |
| [universal-graves](https://modrinth.com/mod/universal-graves) | 5.4M | 26.2 F | 2 | Death drops |
| [corpse](https://modrinth.com/mod/corpse) | 5.1M | 26.2 N | 2 | Death drops |
| [wthit](https://modrinth.com/mod/wthit) | 4.5M | 26.2 F+N | 3 | Look-at panel |
| [crafttweaker](https://modrinth.com/mod/crafttweaker) | 4.5M | no 26.x (1.21.1 F+N) | 3 | No 26.x |
| [epic-fight](https://modrinth.com/mod/epic-fight) | 4.1M | no 26.x (1.21.1 N) | 3 | No 26.x; item capability JSON |
| [tinkers-construct](https://modrinth.com/mod/tinkers-construct) | 4.1M | no 26.x (1.20.1 N) | 3 | No 26.x |
| [midnightcontrols](https://modrinth.com/mod/midnightcontrols) | 3.4M | 26.2 F+N | 2 | Controller |
| [itemphysic](https://modrinth.com/mod/itemphysic) | 3.4M | 26.2 F+N | 3 | Dropped-item rendering |
| [luckperms](https://modrinth.com/mod/luckperms) | 3.4M | 26.2 F+N | 2 | Permission nodes |
| [refined-storage](https://modrinth.com/mod/refined-storage) | 3.4M | 26.1.2 only F+N | 2 | 26.1.2 only |
| [observable](https://modrinth.com/mod/observable) | 2.1M | no 26.x (1.21.1 F+N) | 3 | No 26.x |
| [tetra](https://modrinth.com/mod/tetra) | 2.0M | no 26.x (1.20.1 N) | 3 | No 26.x |
| [ryoamiclights](https://modrinth.com/mod/ryoamiclights) | 1.9M | no 26.x (1.21.1 F+N) | 3 | stale |
| [geyser](https://modrinth.com/mod/geyser) | 1.7M | 26.2 F+N | 3 | Bedrock clients cannot run the mod |
| [modonomicon](https://modrinth.com/mod/modonomicon) | 1.7M | 26.2 F+N | 3 | guide books |
| [grimac](https://modrinth.com/mod/grimac) | 0.9M | 26.2 F | 3 | Server anticheat |
| [create-fly](https://modrinth.com/mod/create-fly) | 0.7M | 26.2 F | 3 | Fabric rewrite |
| [trinkets-updated](https://modrinth.com/mod/trinkets-updated) | 0.5M | 26.2 F+N | 2 | Trinkets successor |
| [corail-tombstone](https://modrinth.com/mod/corail-tombstone) | 0.5M | 26.2 N | 2 | Death drops |
| [apotheosis](https://modrinth.com/mod/apotheosis) | 0.5M | 26.1.2 only N | 3 | 26.1.2 only |
| [scaling-health](https://modrinth.com/mod/scaling-health) | 0.4M | no 26.x (older/other loader) | 3 | No 26.x |
| [flan](https://modrinth.com/mod/flan) | 0.3M | 26.2 F+N | 2 | Claims |
| [traveler-tool-belt](https://modrinth.com/mod/traveler-tool-belt) | 0.2M | 26.2 F+N | 3 | Belt |


CurseForge cross-check (its totals are larger and rank utility mods higher) [read]:
- 26.2 filter, top: JEI 661M, Mouse Tweaks 495M, GeckoLib 446M, AppleSkin 431M, Controlling 407M, JourneyMap 363M, Waystones 339M, Curios 332M, Enchantment Descriptions 308M, Jade 295M, Xaero's Minimap 269M, Sophisticated Backpacks 265M — [listing](https://www.curseforge.com/minecraft/search?class=mc-mods&sortBy=total+downloads&version=26.2)
- 26.2 page 2 includes Sound Physics Remastered 163M, Iris 153M, Corpse 142M, Simple Voice Chat 133M, Neat 124M — [listing](https://www.curseforge.com/minecraft/search?class=mc-mods&sortBy=total+downloads&version=26.2&pageSize=50&page=2)
- 1.21.1 filter includes FTB Library 262M, FTB Quests 238M, FTB Teams 234M, AE2 235M, CraftTweaker 233M, Carry On 232M — [listing](https://www.curseforge.com/minecraft/search?class=mc-mods&sortBy=total+downloads&version=1.21.1&pageSize=50&page=1)
- Not on Modrinth: FTB Chunks has files up to 26.1.2 and none for 26.2 — [files](https://www.curseforge.com/minecraft/mc-mods/ftb-chunks-forge/files/all?pageSize=20). Epic Fight 31M, 1.21.1 NeoForge — [search](https://www.curseforge.com/minecraft/search?class=mc-mods&search=epic+fight&sortBy=total+downloads). Tinkers' Construct 197M, 1.20.1 — [search](https://www.curseforge.com/minecraft/search?class=mc-mods&search=tinkers+construct&sortBy=total+downloads). Apotheosis 141M, 26.1.2 NeoForge — [search](https://www.curseforge.com/minecraft/search?class=mc-mods&search=apotheosis&sortBy=total+downloads)

Vulkan state on 26.2 (changelogs, [read] from the Modrinth version API):
- Sodium: experimental Vulkan since 0.9.0; 0.9.4 (2026-12-08) is the newest 26.2 build — [versions](https://modrinth.com/mod/sodium/versions)
- Iris: "Vulkan is not supported" (1.11.0+26.2); newest 26.2 build 1.11.4 — [versions](https://modrinth.com/mod/iris/versions)
- ImmediatelyFast: "compatible with the Vulkan backend" (1.16.0+26.2) — [versions](https://modrinth.com/mod/immediatelyfast/versions)
- Distant Horizons: "Add Vulkan support via Blaze3D rendering API" (3.1.0-b-26.2) — [versions](https://modrinth.com/mod/distanthorizons/versions)
- Voxy: "mc 26.2 (opengl only, vulkan unsupport)" (0.2.17-alpha), Fabric only — [versions](https://modrinth.com/mod/voxy/versions)
- AsyncParticles 26.2 changelog has Vulkan fixes — [versions](https://modrinth.com/mod/asyncparticles/versions)
- LambDynamicLights: a Vulkan-related fix in 4.12.1+26.2 — [versions](https://modrinth.com/mod/lambdynamiclights/versions)
- VulkanMod: no 26.2 file (Fabric, up to 26.1.2) — [Modrinth](https://modrinth.com/mod/vulkanmod/versions)

Interaction evidence:
- **Entity Culling** (203M). Defaults: `tracingDistance = 128`, `tickCulling = true`; a default `entityWhitelist` (never hidden) with `botania:mana_burst` and `drg_flares:drg_flares`, and a default `tickCullingWhitelist` with flare entities, boats, `minecraft:firework_rocket`, Create Big Cannons carriages and MTS builder entities. Whitelisted types keep ticking; minecarts are skipped by class. [read] [Config.java](https://github.com/tr7zw/EntityCulling/blob/main/EntityCulling-Versionless/src/main/java/dev/tr7zw/entityculling/versionless/Config.java), [ClientWorldMixin](https://github.com/tr7zw/EntityCulling/blob/main/src/main/java/dev/tr7zw/entityculling/mixin/ClientWorldMixin.java). The mod also keeps `dynamicEntityWhitelist` predicate sets for other code [read] [EntityCullingModBase](https://github.com/tr7zw/EntityCulling/blob/main/src/main/java/dev/tr7zw/entityculling/EntityCullingModBase.java)
- **ServerCore** (21M). Activation range is **off by default** (`@DefaultBoolean(false)`). When on, it never throttles players, `ThrowableProjectile`, `AbstractHurtingProjectile`, fireworks, tridents, the dragon, the wither, lightning, TNT or end crystals; arrows and other entities can be throttled. Servers can exclude types by id or `mod:*`, and the mod honours an entity tag for exclusion. [read] [ActivationRange](https://github.com/Wesley1808/ServerCore/blob/main/common/src/main/java/me/wesley1808/servercore/common/activation_range/ActivationRange.java), [config](https://github.com/Wesley1808/ServerCore/blob/main/common/src/main/java/me/wesley1808/servercore/common/config/data/activation_range/ActivationRangeConfig.java), [EntityMixin](https://github.com/Wesley1808/ServerCore/blob/main/common/src/main/java/me/wesley1808/servercore/mixin/features/activation_range/EntityMixin.java)
- **Better Combat** (18M, 26.2 F+N). `fallback_compatibility_enabled = true` by default. It assigns a melee moveset to any item that **has an attack-damage attribute** and whose id matches a regex; the list includes `staff|wand|sceptre|stave|rod`, `spear`, `lance`, `mace|hammer|flail`, `axe`, `sword|blade`, `dagger|knife`. `ProjectileWeaponItem`s only match `two_handed_bow|two_handed_crossbow`. [read] [FallbackConfig](https://github.com/ZsoltMolnarrr/BetterCombat/blob/26.2/common/src/main/java/net/bettercombat/config/FallbackConfig.java), [WeaponAttributesFallback](https://github.com/ZsoltMolnarrr/BetterCombat/blob/26.2/common/src/main/java/net/bettercombat/logic/WeaponAttributesFallback.java). TACZ #283 (open): a gun drawn on the back floats during Better Combat swings (1.20.1) [read] [#283](https://github.com/MCModderAnchor/TACZ/issues/283)
- The repo already records that Better Combat counts each dinosaur part as one more enemy in a sweep and needs a hook (audit 331). [read] `docs/plan/engineering-backlog.md` BH.2
- **Combat Roll** (7M, 26.2 F+N): default roll key is **R** (`InputConstants.KEY_R`). [read] [Keybindings.java](https://github.com/ZsoltMolnarrr/CombatRoll/blob/HEAD/common/src/main/java/net/combat_roll/client/Keybindings.java)
- **Epic Fight** (main branch 1.21.1): item behaviour comes from datapack JSON under `data/<ns>/capabilities/weapons/<item>.json`, plus id-regex keyword presets such as `.*_axe`, `.*_bow`, `.*_crossbow`, `.*_hoe`; several mob behaviours test `instanceof ProjectileWeaponItem`. [read] [repo](https://github.com/Antikythera-Studios/epicfight) (`src/main/resources/data/`). TACZ #591 (open): vanilla crosshair stays when aiming, reported with Epic Fight in the mod list [search] [#591](https://github.com/MCModderAnchor/TACZ/issues/591)
- **LambDynamicLights** (68M, 26.2 F+N): held-item light is data: `assets/<ns>/dynamiclights/item/*.json` = `{"match": <vanilla ItemPredicate>, "luminance": 0-15}`, optional `water_sensitive`. The API also has entity light sources and `LineLightBehavior` / `BeaconLightBehavior` classes. [read] [ItemLightSource](https://github.com/LambdAurora/LambDynamicLights/blob/HEAD/api/src/main/java/dev/lambdaurora/lambdynlights/api/item/ItemLightSource.java), [example](https://github.com/LambdAurora/LambDynamicLights/blob/HEAD/src/main/resources/assets/lambdynlights/dynamiclights/item/blaze.json), [api](https://github.com/LambdAurora/LambDynamicLights/tree/HEAD/api/src/main/java/dev/lambdaurora/lambdynlights/api)
- **Controlify** (27M, 26.2 F+N): "creates an action for every modded KeyMapping", usable from the radial menu with no integration. An optional entrypoint adds proper actions, look scalers (slow the stick while zoomed; controller look only) and rumble effects that are resource files. [read] [actions.md](https://github.com/isXander/Controlify/blob/HEAD/docs/content/developers/actions.md), [look-api.md](https://github.com/isXander/Controlify/blob/HEAD/docs/content/developers/look-api.md), [feedback-api.md](https://github.com/isXander/Controlify/blob/HEAD/docs/content/developers/feedback-api.md). MidnightControls (3M) has a 26.2 file, last 2026-08-02. TACZ controller bugs #661 and #794 are in `player_and_server_needs.md`.
- **Curios** (36M; 26.2 NeoForge only): slot `back` has validator `curios:tag`, so an item enters it through the item tag `curios:back` (also `curios:belt`). [read] [back.json](https://github.com/TheIllusiveC4/Curios/blob/HEAD/src/main/resources/data/curios/curios/slots/back.json), [CuriosTags](https://github.com/TheIllusiveC4/Curios/blob/HEAD/src/main/java/top/theillusivec4/curios/api/CuriosTags.java). Accessories uses `accessories:back` tags [read] (testmod resources in [repo](https://github.com/wisp-forest/accessories)); no 26.x Modrinth file. A tag alone gives a slot; it draws nothing on the back [inf].
- **Traveler's Backpack** (23M, 26.2 F+N) is worn on the back (or in the Curios/Trinkets/Accessories back slot), renders there, and has tool slots. [read] [Modrinth](https://modrinth.com/mod/travelersbackpack). So a gun in a `curios:back` slot competes with a backpack for the same slot [inf].
- **Carry On** (30M, 26.2 F+N): ships data tags `carryon:block_blacklist` and `carryon:entity_blacklist` (the entity list is empty by default). [read] [repo](https://github.com/Tschipp/CarryOn/tree/HEAD/Common/src/main/resources/data/carryon/tags). The repo already uses `c:relocation_not_supported` for machines. [read] `common/src/generated/resources/data/c/tags/block/`
- **Sound Physics Remastered** (60M, 26.2 F+N): simulates attenuation and reverb per sound, has ambient-sound evaluation off by default, reads a cloned level off-thread, and has Simple Voice Chat options. [read] [SoundPhysicsConfig](https://github.com/henkelmax/sound-physics-remastered/blob/HEAD/common/src/main/java/com/sonicether/soundphysics/config/SoundPhysicsConfig.java). TACZ #420 (closed) reports audio cutting in and out in sustained fire; it matched a Better Combat issue search and no cause was read, so it is not tied to this mod [search] [#420](https://github.com/MCModderAnchor/TACZ/issues/420)
- **Inventory mods**: Inventory Profiles Next has auto-refill with a count threshold [search] [changelog](https://modrinth.com/mod/inventory-profiles-next/version/forge-1.20.1-1.10.10). TACZ #248 (open): after a profile mod (Switchy) swaps the inventory the gun will not fire until relog [read] [#248](https://github.com/MCModderAnchor/TACZ/issues/248)
- **Distant Horizons** (40M): TACZ issues #393, #519, #662 (open) report render errors with DH, mostly with shaders and optic sights [search] [#662](https://github.com/MCModderAnchor/TACZ/issues/662), [#519](https://github.com/MCModderAnchor/TACZ/issues/519). A Flywheel report shows block entities visible through LOD terrain (old version) [search] [Flywheel #264](https://github.com/Engine-Room/Flywheel/issues/264)
- **ModernFix** with TACZ: creative tabs empty in multiplayer (#818, closed 2026-11-21) [search] [#818](https://github.com/MCModderAnchor/TACZ/issues/818)
- **AsyncParticles** (10M): default particle mode is synchronous to avoid `ConcurrentModificationException`; a faster mode can crash with mods whose particle code reads thread-unsafe containers; fixes are per particle class in its config. [read] [Modrinth](https://modrinth.com/mod/asyncparticles)
- **Geyser** (Bedrock): maps custom items through JSON or extensions and needs a Bedrock resource pack; it does not run Java mods [search] [custom items](https://geysermc.org/wiki/geyser/custom-items)
- **Grim anticheat** (0.9M): the Modrinth page text says Paper, Spigot and Folia are supported, but the file list also has Fabric 26.2 builds (2.3.75, 2026-12-25); the two disagree. [read] [Modrinth](https://modrinth.com/mod/grimac)
- **Hybrid servers** (Arclight, Mohist): sources call hybrids unstable in general; Mohist has no 1.21+ build per one host guide [search] [guide](https://xgamingserver.com/blog/what-is-mohist/). Superb Warfare has an open Arclight compatibility issue (#8) (in `player_and_server_needs.md`).
- **Iris issue volume** for gun mods (TACZ 81 matches) is in `player_and_server_needs.md`.

### Inferences
- **Entity Culling + guns:** an occluded shooter is not rendered, so a tracer or laser drawn inside the shooter's renderer disappears even when the line itself is visible. Darts, nets, rockets and flares are under the 128-block tracing and can be hidden and tick-skipped; a flare's glow or a skipped smoothing tick is the visible fault. A mounted gun entity may miss client ticks (barrel spin stops or jumps). Precedent: flare mods are on the default whitelist, added by the mod's author.
- **ServerCore / Paper-style throttling:** a dart, net or rocket that extends `ThrowableProjectile` or `AbstractHurtingProjectile` is exempt; one that extends plain `Projectile`, `AbstractArrow` or `Entity` is not. A mounted gun entity is throttled only if the admin turns the feature on; it is safe if its state is event-driven or uses game time.
- **Better Combat:** the electric rod's id contains "rod" (and maybe "staff"). If it has an attack-damage modifier, Better Combat gives it a wand moveset. Guns with no `ATTACK_DAMAGE` modifier are never matched. A rifle-butt stat would bring the match into play.
- **Combat Roll:** a reload default of R collides out of the box. Fabric has no conflict contexts, and NeoForge's contexts separate GUI from in-game only, so both keys are in-game. [read for NeoForge: [docs](https://docs.neoforged.net/docs/misc/keymappings)]
- **Inventory mods:** server-side moves keep data components, so ammo and attachments survive sorting. Faults come from client state that assumes the held stack is unchanged (reload timer, HUD cache), and from using the vanilla damage component for ammo, which tool-saver and auto-refill mods act on.
- **Sound Physics:** every gun sound instance costs ray work on the client; many guns firing multiply it. The planned gun-voice cap also bounds this.
- **ETF/EMF and resource packs:** ETF reads `_e` and numbered neighbours as extra textures (repo audit 192 already guards dinosaurs); gun textures on entities (mounted gun) need the same naming care.
- **badoptimizations** caches lightmap updates, so a client-side brighter view for night-vision scopes must be tested with it.
- **Physics Mod / ItemPhysic** restyle dropped items; a custom gun item model is drawn as they draw any item.
- **Xaero / JourneyMap:** gunfire or flares should not write map markers. Vanilla already has the waypoint/locator system and map mods show entities by their own rules; adding markers would need one API per map mod and gives a PvP wall-hack risk.
- **LuckPerms:** vanilla has no mod permission node registry on Fabric; NeoForge has one. Guns can work with vanilla op levels plus gamerules/config, and a permission hook is optional.
- **Proxies, Spark, Observable:** no gun-specific interaction expected. Spark is useful for the 100-gun test.
- **Replay Mod / Flashback (Fabric):** they replay packets, so tracers, muzzle flashes and sounds that the server sends as packets or vanilla particles/sounds will replay; effects created only from the shooter's own input will be missing from a replay.

### Gaps
- No mod was run. Every interaction is from source, docs or issue titles.
- Not checked: FTB Teams, Cadmus, GriefDefender/WorldGuard behaviour; LuckPerms API; proxies (Velocity/BungeeCord) with custom payload sizes; TACZ-style anticheat reports; Essential's latency effect; Sophisticated Backpacks item-handler exposure; REI/JEI 26.2 subtype API signatures; Jade 26.2 plugin API.
- ImmediatelyFast, Iris and EntityCulling TACZ issue bodies beyond #248, #283, #623 were not read; GitHub API then refused further unauthenticated calls (403).
- Voxy, Nvidium, Krypton, C2ME, Noisium, FerriteCore, ModernFix: no gun-specific source found; ratings are inference.
- Better Combat 26.2 data format for giving a gun explicit attributes was not read.

## What coding conventions avoid most conflicts without per-mod code?

### Takeaway
Use vanilla render types and particles, data components for all gun state, projectile subclasses that optimizers already exempt, tags and resource-file integrations, and no attack-damage modifier on guns. That covers most of the list with zero mod-specific Java.

### Cited Findings
Repo's existing compat practice [read]:
- `Services.PLATFORM.isModLoaded` exists on both loaders (`common/src/main/java/net/dumbcode/projectnublar/platform/services/IPlatformHelper.java:36`).
- The one optional renderer hook is `client/renderer/IrisHook.java`: reflection, one class, fail-soft, "Iris is no dependency of any kind". `ArchitectureTest` forbids `client.renderer -> platform`, and `docs/java-best-practices.md` allows reflection only when it cannot be avoided.
- No third-party content mod is a compile dependency. Entity Culling is met by a duck-typed `getRenderBoundingBox(BlockEntity)` (plan `2026-10-25-m0.p2-port-to-26.2.md`, decision D-j).
- Test setup: a jar in `fabric/run/mods` or an env var (`NUBLAR_IRIS_DIR`) plus client GameTests (`DinosaurRecolourIrisClientGameTest`, `VelociraptorClientGameTest` beside Entity Culling).
- The plan, quoted: "**Optimization mods.** Follow the compatibility duties per optimization mod in `docs/codebase-analysis.md` section 12.2 from the first port build. A compat item ships only when the other mod has a 26.2 build for that loader." (`engineering-backlog.md` line 120). BH.2: "proves, with agent tests only, that Nublar works beside popular mods"; "Each mod runs as a test-only mod ... never shipped or declared as a dependency" (lines ~11010-11030).
- Performance gates are measured with "no shaders, no optimization mods" (`engineering-backlog.md` line 425), so the 100 fps floor is not allowed to rely on Sodium.
- BH.2 already requires: Iris shadow pass leaves out glow/panels/decals; the Iris test fails on "Missing program"; Lithium/Moonrise arrow hits on dinosaur parts; Sodium + ImmediatelyFast + EntityCulling scenes; "No Nublar entity texture" may have ETF neighbour names.

Shader packs: which gbuffers programs each pack ships (from the newest Modrinth zip; [computed] by script over file names) — [Complementary r5.10.1](https://modrinth.com/shader/complementary-reimagined), [BSL 10.1.10](https://modrinth.com/shader/bsl-shaders), [Photon 1.4](https://modrinth.com/shader/photon-shader), [Bliss 2.1.2](https://modrinth.com/shader/bliss-shader), [Solas 3.10](https://modrinth.com/shader/solas-shader), [MakeUp 9.6b](https://modrinth.com/shader/makeup-ultra-fast-shaders):

| Program | Compl. | BSL | Photon | Bliss | Solas | MakeUp |
|---|---|---|---|---|---|---|
| gbuffers_hand | yes | yes | yes | yes | yes | yes |
| gbuffers_hand_water (translucent hand) | no | no | yes | yes | no | yes |
| gbuffers_spidereyes (vanilla "eyes" emissive) | yes | yes | yes | yes | yes | yes |
| gbuffers_beaconbeam | yes | yes | yes | yes | yes | yes |
| gbuffers_entities_translucent | yes | yes | yes | yes | no | no |
| gbuffers_particles | no | no | yes | no | no | no |

- All six ship `item.properties` / `entity.properties` id maps; Complementary reads `currentRenderedItemId` 97 times, Solas 70, so packs treat items by id and do not know a modded gun's emissive parts [computed]. BSL, Complementary and Solas read `heldBlockLightValue`; BSL, Photon, Bliss, Solas set `dynamicHandLight=true`, which lights from the held item's **block** light value [computed/inf].
- Iris API: `assignPipeline(RenderPipeline, IrisProgram)` and `assignPipelineShadow`; program names include HAND, HAND_TRANSLUCENT, PARTICLES, EMISSIVE_ENTITIES, BEACON_BEAM, LINES, ENTITIES_TRANSLUCENT. [read] [IrisApi](https://github.com/IrisShaders/Iris/blob/HEAD/common/src/api/java/net/irisshaders/iris/api/v0/IrisApi.java) (read on branch 26.3-new)

### Inferences
Conventions (each removes a class of conflict):
1. No GL calls, no core or post shader, no stencil or lens scope (round two). Only vanilla `RenderTypes`/`RenderPipelines`. Then nothing needs `assignPipeline`.
2. Emissive parts (sights, ammo counter glow, taser arc, flare): vanilla `eyes` render type, or full-bright light coordinates on vanilla cutout types. `spidereyes` is in all six packs read. Test both; packs add bloom, so keep emissive areas small.
3. First-person gun: opaque or cutout quads only; avoid translucent hand quads (three of six packs have no `hand_water`, falling back elsewhere).
4. Tracers, muzzle flash, laser: vanilla particles or vanilla beam/eyes geometry, submitted independently of the shooter's model. Never gameplay information only in an effect that a particle or animation toggle removes (survey rule R14).
5. Particle classes: no world writes, no shared mutable lists, no `RandomSource` shared with other threads in `tick`/render.
6. All gun state (loaded rounds, fire mode, attachments, light/laser on) in typed data components with `equals`/`hashCode` and network codec. Never NBT on the side, never the `damage` component for ammo, never a UUID that changes every shot without need (causes re-equip animation and breaks recipe-viewer/quest matching).
7. Guns carry no `ATTACK_DAMAGE` modifier; do not subclass sword/tool items. Name ids to avoid melee words (`rod`, `staff`, `spear`, `lance`, `blade`, `axe`, `hammer`, `mace`), or the electric rod gets a Better Combat moveset (which may be acceptable for a melee prod: decide on purpose).
8. Travelling shots extend `ThrowableProjectile` / `AbstractHurtingProjectile`; give them vanilla projectile tags; timers by game time.
9. Hits and damage go through vanilla `hurtServer` with `DamageType`s and tags; block damage through the break-event path already specified in round three (claims).
10. Plain `KeyMapping`s only (Controlify and Controlling then work by themselves); NeoForge `IN_GAME` context; do not bind R blindly: ship reload on R (player expectation) and document the Combat Roll clash, or pick defaults with the lead; read `keyAttack`/`keyUse` for fire and aim so Controlify's trigger proxies and toggle options apply.
11. Attachment variants: one item + components, so graves, storage mods and `/give` keep them; register JEI subtypes by component.
12. Draw HUD with `GuiGraphics` through the loader's HUD layer API, hidden with F1, so ImmediatelyFast batching and HUD mods treat it normally.
13. Offer a flash/shake intensity option and honour vanilla accessibility options (flash, screen effect scale, damage tilt); never encode ammo or fire mode by colour alone.

### Gaps
- No Iris or shader-pack documentation page on modded emissive entity layers was read; emissive advice rests on program presence.
- Sildur's Vibrant could not be parsed the same way (its folder layout hid most programs), so it is left out of the table.
- Whether packs brighten `eyes` geometry in the hand pass (first person) is unknown: it must be tested.

## Which integrations are worth an optional hook?

### Takeaway
Worth it, in order: data-only files (LambDynamicLights, Curios/Trinkets tags, carry-on tags, Better Combat/Epic Fight data), then a small JEI plugin and an Entity Culling whitelist step. Controllers and Jade mostly work without code.

### Cited Findings
- Dynamic lights: resource JSON only (above). — [ItemLightSource](https://github.com/LambdAurora/LambDynamicLights/blob/HEAD/api/src/main/java/dev/lambdaurora/lambdynlights/api/item/ItemLightSource.java)
- Curios: item tag only. — [back.json](https://github.com/TheIllusiveC4/Curios/blob/HEAD/src/main/resources/data/curios/curios/slots/back.json)
- Controlify: automatic for key mappings; rumble and zoom slow-down need the entrypoint. — [actions.md](https://github.com/isXander/Controlify/blob/HEAD/docs/content/developers/actions.md)
- Entity Culling: config whitelists plus dynamic predicate sets. — [EntityCullingModBase](https://github.com/tr7zw/EntityCulling/blob/main/src/main/java/dev/tr7zw/entityculling/EntityCullingModBase.java)
- JEI and Jade are already planned in BH.2 (JEI add-on; Jade part handling, audit 388/450). [read] `engineering-backlog.md`

### Inferences
| Hook | Kind | Cost | Worth |
|---|---|---|---|
| LambDynamicLights: flashlight, flare item, lit flare entity | JSON under `assets/projectnublar/dynamiclights/`; match on a `flashlight_on` component. Muzzle flash is too short to be useful: skip | XS | Yes. Flashlight must still have a built-in effect without the mod (lead: every attachment does something) |
| `curios:back`, `curios:belt`, `trinkets` tags for long guns | data | XS | Yes for the slot; drawing the gun on the back is a separate feature |
| `carryon:entity_blacklist` / `block_blacklist` for mounted gun and vehicle | data | XS | Yes |
| Entity Culling: keep flare, projectiles and mounted gun ticking/visible | one optional class (reflection) or default-whitelist PR upstream | S | Only if a test shows the fault |
| JEI 26.2 plugin: component subtypes, attachment info pages | compileOnly API, one class | S | Yes (BH.2 already has JEI) |
| Jade: mounted gun loaded ammo/heat; sleep meter of a sedated dinosaur (server-synced, and switchable for PvP) | plugin | S | Optional |
| Controlify: named actions, trigger rumble, look slow-down while scoped | entrypoint | M | Yes after release; without it, ADS with a stick is coarse |
| Better Combat: explicit data only for the electric rod | JSON | XS | Yes |
| Epic Fight capability JSON | data | XS | Not now (no 26.x) |
| Aim assist for controllers | gameplay feature | M | A server-switchable lead decision; not a compat hook |

### Gaps
- Jade, JEI and Controlify 26.2 API signatures were not read.

## What is the state of each mod on 26.2 and on the Vulkan backend?

### Takeaway
See the table and Vulkan list above: the core client stack is on 26.2; Vulkan is fine for Sodium (experimental), ImmediatelyFast and Distant Horizons, and unsupported by Iris and Voxy, so shader users stay on OpenGL.

### Cited Findings
- States: table above ([Modrinth API](https://api.modrinth.com/v2/search)).
- Vanilla 26.2 offers OpenGL (default) and experimental Vulkan — [Fabric 26.2 notes](https://fabricmc.net/2026/06/15/262.html)

### Inferences
- A mod that uses only Blaze3D and vanilla render types needs nothing extra for Vulkan. Mods with no render code (Lithium, storage, claims) are unaffected.

### Gaps
- No 26.2 Vulkan statement was found for Entity Culling, MoreCulling, Physics Mod, Particle Core or Controlify (no matching changelog line).

## PROPOSALS FOR PROJECT NUBLAR (recommendations, not findings)

### Tiers
- **Tier 1, must work at release (both loaders where the mod exists):** Sodium, Iris (OpenGL; BSL, Complementary, plus Super Duper Vanilla from BH.2), Entity Culling, ImmediatelyFast, Lithium, FerriteCore, JEI, Mouse Tweaks, Inventory Profiles Next, Controlling (key list), and claim protection (OPAC on 26.2; loader break events). D589 puts the runs in BH.2.
- **Tier 2, best effort (test once, fix Nublar-side faults):** ETF/EMF, Sodium Extra, MoreCulling, Distant Horizons, LambDynamicLights, Sound Physics Remastered, Simple Voice Chat, Better Combat, Combat Roll, Curios/Trinkets Updated, Traveler's and Sophisticated Backpacks, Carry On, grave mods, Jade/REI, Controlify, MidnightControls, Zoomify, Particle Core, AsyncParticles (default mode), ServerCore, VMP, C2ME, Flan, LuckPerms, Replay Mod/Flashback, Essential, Hold My Items (hand to the animation plan).
- **Tier 3, not promised:**
  - No 26.2 build: Epic Fight, Tinkers', Tetra, Apotheosis (26.1.2), Spartan Weaponry, Simply Swords, official Create and Create Big Cannons, ModernFix (26.1.2), Embeddium, Oculus, EMI, Accessories, KubeJS, CraftTweaker, LootJS, Patchouli (26.1.2), Artifacts (26.1.2), Refined Storage (26.1.2), FTB Chunks (26.1.2), Pehkui, Observable, Scaling Health.
  - Cannot work by design: Bedrock clients through Geyser (the mod must be on the client). Polymer/server-side-only setups do not apply.
  - Unsupported environments: hybrid servers (Arclight, Mohist), third-party anticheats (tell server owners that recoil rotates the camera and rapid fire sends many actions; add a config to soften recoil) [inf], Vulkan with shaders, VulkanMod, Voxy on Vulkan.

### Test matrix (agent client or server GameTest unless noted)
| Mod | Check |
|---|---|
| Sodium (GL and Vulkan) | every gun, attachment, tracer, muzzle flash, laser in F1 and third person; no shader errors |
| Iris + BSL, Complementary, Photon | hand pass (sights usable, no see-through), emissive parts at noon and midnight, tracer/laser visible, shadow pass draws no glow, log has no "Missing program" |
| Entity Culling | shooter behind wall with tracer crossing view; flare and net behind/around corners; mounted gun after looking away (barrel state); hit boxes of dinosaur behind player |
| ImmediatelyFast | HUD ammo counter and on-gun counter update every shot; no stale text |
| Lithium / Moonrise | gun rays and darts hit dinosaur necks and tails once; same test count as without |
| ServerCore (activation range ON) | dart, net, rocket, flare flight and mounted gun at 100+ blocks |
| C2ME | 100 projectiles across unloaded-chunk borders, server stop |
| Distant Horizons | scope zoom at long range with and without pack; tracers against LOD terrain |
| LambDynamicLights | flashlight and flare light on/off with component; removed when stowed |
| Sound Physics + Voice Chat | 20 guns firing: sound cap holds, frame time, suppressor still quieter, indoor reverb not clipping |
| Better Combat | gun left click fires and does not swing; rod behaves as designed; dinosaur sweep counts once |
| Combat Roll | reload/roll key clash message; rolling cancels or keeps reload as designed |
| IPN / Mouse Tweaks | sort during reload and while firing; no duplication, no lost rounds or attachments, timer cancels cleanly |
| Curios / backpack mods | gun to back slot and back; components kept; death with gun in slot |
| Graves / Corpse | die with loaded, attached gun; recover identical stack |
| Carry On | cannot pick up mounted gun with operator or ammo |
| JEI/REI | all guns, ammo, attachments listed once with correct subtypes on a dedicated server |
| Jade | names of mounted gun and dinosaur parts; no leak of hidden players |
| Controlify (manual with a pad) | fire, aim, reload, mode, attachment menu from pad and radial menu; scoped turn speed |
| Claim mods | no block damage in claims from bullet, rocket, minigun |
| Replay/Flashback (manual) | other players' tracers and sounds appear in playback |
| Latency (Essential-like, 150/500 ms) | from `player_and_server_needs.md` list |

### What cannot be promised
- That emissive parts, scopes and tracers look the same under every shader pack; packs change bloom, exposure and hand lighting.
- Shader support on Vulkan (Iris has none on 26.2).
- Any mod without a 26.2 file, including ones popular on 1.20.1/1.21.1.
- Frame rates with arbitrary mod sets: the 100 fps gate is defined with no shaders and no optimization mods.
- Bedrock play, hybrid servers, anticheat false-positive freedom.
- Automatic back-rendering by other mods: most slot mods store the gun but do not draw it unless they or Nublar provide a renderer.
