# Nublar repo context for F4.7 Guns

Sources are repo paths with line numbers, relative to `/home/user/Project-Nublar`. Short names: EB = `docs/plan/engineering-backlog.md`, FS = `docs/plan/feature-specs.md`, AL = `docs/plan/art-list.md`, PB = `docs/performance-baseline.md`, CA = `docs/codebase-analysis.md`, J = `common/src/main/java/net/dumbcode/projectnublar`. Branch read on 2026-12-25 (HEAD 62eab9e1). `graphify-out/` does not exist.

## What has the lead decided about guns and the dart gun?

### Takeaway
Only two things are decided: "some guns are in Beta", and the DAN-Inject JM dart gun ships in F4.5. The kinds, models, behaviour, damage, ammo and PvP rules of all other guns are open (D08, "Blocked"), and F4.7 has size "unknown".

### Cited Findings
Decision rows (verbatim)
- D08: "F4.7 | Which kinds of gun, and which models ship? | Blocked | Blocked" — [EB:12059](docs/plan/engineering-backlog.md)
- D852 (2026-12-15): `"they'd be tranquilized and in their sleeping or rest poses". So a dart gun, the DAN-Inject JM, comes into Beta with F4.5 (lead, 2026-12-15). The other guns stay on D08. The Brachiosaurus gets a changed or new lying pose that fits the cargo cage` — [EB:13114](docs/plan/engineering-backlog.md)
- D850: load "both ways. A click loads a tranquilised dinosaur beside the cage. An awake one can walk in and be darted inside"; D849: seven cage models in Beta — [EB:13111-13112](docs/plan/engineering-backlog.md)
- D486 then D807: "taming by stun and calming food" joins R04/R05, "still blocked on the guns (D08)" — [EB:12733, 13070](docs/plan/engineering-backlog.md), [FS:4543](docs/plan/feature-specs.md)
- D794: "A shot leaves a puncture or a stuck arrow, a strike a bite or a scratch, a spike a scratch" — [EB:13052](docs/plan/engineering-backlog.md)
- D162: loud acts "(weapon, block breaking, vehicle, noise) 85 %" detection base — [EB:12253](docs/plan/engineering-backlog.md), [EB:7995](docs/plan/engineering-backlog.md)
- D749: "Warning distance does not depend on approach direction or a held weapon" — [EB:13007](docs/plan/engineering-backlog.md)
- D75: a fast vehicle hurts what it hits, scaled by speed; a slow one only pushes — [EB:12131](docs/plan/engineering-backlog.md)
- D1157: new vehicle mechanics include "passengers fight"; F4.3 scope says "Riders, the driver too, use bows, food and other items from their seat" — [EB:13497, 10435](docs/plan/engineering-backlog.md)
- D494: an animated in-hand model is "decided per item when the item is planned" — [EB:12748](docs/plan/engineering-backlog.md)

F4.7 backlog section (in full) — [EB:10789-10813](docs/plan/engineering-backlog.md)
- "F4.7 will add guns. It is parked: no other package waits for it, and it does not hold up the Beta. It starts when the lead decides D08." Size unknown. "Do not start. Do not re-ask unprompted." Known inputs: design document's three kinds "tranquilizer, stun and capture, lethal"; Art list models and ammo sprites (dart, taser cartridge, shotgun shell). Design direction only after D08: "Ammunition sits in a server-written data component."
- Global constraint: "Do not open again, unprompted, the decisions that the lead marked 'not decided' (guns, licence)." — [EB:60](docs/plan/engineering-backlog.md). (The lead has now asked for this research.)

Feature spec "Guns" — [FS:4436-4468](docs/plan/feature-specs.md)
- "The design doc names three kinds"; "the Guns List names 15 finished guns. The lead picks which ship"; one model per gun; "one ammo for each gun kind ... (proposal, lead decides)"; shot and reload sounds, dart and taser hit sounds (proposal). "Today in the code: Nothing exists."
- CA says "The asset repository has models for 11 guns" and was answered "not decided" twice — [CA:2789-2793](docs/codebase-analysis.md), [CA:1325](docs/codebase-analysis.md)

Art list, Guns — [AL:2960-3018](docs/plan/art-list.md)
- 12 model rows, all "Needs export": CODA Net Gun + SIG SG 552 + 25mm Olin Flare Gun (one row; finished but files not in the asset repo yet), M16A2, Ingen ACU Taser Rifle, Franchi SPAS-12, GE M134 Minigun, DRD Tactical Paratus (sniper-class by name), Saab Bofors AT4, Park Staff Electric Rod, LAR Grizzly Big Boar, Marlin 1895SBL, UTAS UTS-15, Lindstradt Air Rifle (old folder only). That is 14 named weapons besides the DAN-Inject JM (15 total, which matches FS "15 finished guns").
- Shared gun textures (7 PNG: metal, details, reticles) "Ready to import"; ammo sprites "Ready to import" from `REPO sprites/guns_ammo_items/`; sounds "Shot, reload, taser | Missing | None in REPO"; a `tranqed` clip is Missing for 5 species (only T. rex has one). No gun reload/fire animation clips are listed.

F4.5 dart gun (binding scope) — [EB:10621-10725](docs/plan/engineering-backlog.md)
- "The DAN-Inject JM is the one gun of this package (D852). It shoots a dart, which is a server projectile."
- "Tranquilizer points scale down by body mass. Above the species threshold, the tranquilised state stops movement and behaviours. The threshold of each species is open."
- Plays the sleep clip (rest clip if missing); no `tranqed` clip needed. Sleep time in the open: open ("650 to 699 ticks (about 33 s) may be too short"); `cages.tranquilised_ticks` = Open. In a shut cage it sleeps until the door opens, takes no damage from walls, and time stands still for it.
- A dart on any part adds its points once, "and a dart does no damage (D794)". Darts pass barred cage sides, not solid ones. The state is saved, uses `isImmobile()`, never `setNoAi`; the animal still falls and gets hungry.
- Acceptance: dart below threshold does not put to sleep; "an arrow adds no points". Recipe grid not drafted.
- Art: DAN-Inject model needs export (`REPO weapons/daninjectjm`), dart sprite ready, dart shot and hit sound Missing — [AL:2883, 2905, 2913](docs/plan/art-list.md)

Release interplay
- F4.5/F4.6 are M4; F4.7 is listed parked outside the build order — [EB:276, 304](docs/plan/engineering-backlog.md), [docs/project-plan.md:79-81, 100](docs/project-plan.md)

### Inferences
- "Stun and capture" maps naturally to net gun, taser rifle and electric rod; "tranquilizer" to DAN-Inject and Lindstradt; "lethal" to M16A2, SG 552, SPAS-12, UTS-15, M134, AT4, Grizzly, Marlin, Paratus. The flare gun fits none of the three. This grouping is mine, not in the plan.
- The dart/tranquilised system of F4.5 is the base that every non-lethal gun in F4.7 should extend.

### Gaps
- The original design document and its "Guns List" are not in the repo; only the summaries above.
- No decision exists on damage, fire rate, range, ammo counts, reload, PvP, game modes, minigames, hitscan against projectile, recoil or HUD for guns. `pvp` appears nowhere in EB.

## What numbers are already fixed?

### Takeaway
Player-PC gates are 30 fps (minimum PC, Fast, 1080p) and 60 fps (recommended PC, Fancy, 1080p); the lead's newer target is more than 100 fps at 1440p, and the vehicle tests use "the floor is 100 fps" at every setting at its most. Crowd tests at max settings already dip to 55 to 101 fps, so guns have very little headroom.

### Cited Findings
Speed targets
- D284: min PC 4 cores, 8 GB, 2 GB VRAM, 30 fps Fast; recommended 16 GB, 6 GB GPU, 60 fps Fancy; "Every speed gate holds on both tiers" — [PB:5-18](docs/performance-baseline.md), [EB:12422](docs/plan/engineering-backlog.md)
- "The lead's target of 2026-12-24: more than 100 fps at 1440p on Fancy, and as much more as possible." — [PB:167](docs/performance-baseline.md)
- Vehicle run, max settings, RTX 3070 Ti + Ryzen 5600X: "The floor is 100 fps"; 8 vehicles at night past 30 walking dinosaurs went 59 to 101 fps — [PB:253-268](docs/performance-baseline.md)
- Regular world, every setting at most, 32 chunks: 100 Gallimimus walking 68 fps; 140 edited-colour walking 55 fps — [PB:180-189](docs/performance-baseline.md)
- Server: 20 TPS; one paddock of 20 animals under 25 ms tick — [PB:75+](docs/performance-baseline.md), [EB:147](docs/plan/engineering-backlog.md); "A park of 100 dinosaurs keeps 20 ticks per second" — [EB BH.1, line ~10832](docs/plan/engineering-backlog.md)
- BH.1 also records the mean of the slowest 1 % of 1,000 frames — [EB BH.1 audit list, ~10990-11050](docs/plan/engineering-backlog.md)
- A check runs the same world with and without the mod's content; each owning package states its allowed difference — D284 [EB:12422](docs/plan/engineering-backlog.md)

Particle / VFX rules
- Custom particle sprites agent-made (D330); every particle type has a `projectnublar:` id and vanilla-style JSON (D362) — [EB:86-ish, Global constraints](docs/plan/engineering-backlog.md), [EB:12568](docs/plan/engineering-backlog.md)
- Vanilla Particles setting respected (All/Decreased/Minimal); effects past 32 blocks drop out; "No Nublar particle type sets vanilla's `overrideLimiter` flag" — [EB:6982](docs/plan/engineering-backlog.md)
- Only exception: giant body-impact dust shows up to 96 blocks (start value); other dust ends at 32 — [EB:6994](docs/plan/engineering-backlog.md)
- At most 2,000 footprints per client (guess, config); footprints are not particles — [EB:6968, 6988](docs/plan/engineering-backlog.md)
- Dust (D340/D404): grey agent sprites 4 x 16x16, tinted by vanilla block particle colour 30 % paler; death fall, ram, stomp raise a burst; tranquilised fall waits for the `tranqed` clip — [EB:12532, 12617](docs/plan/engineering-backlog.md)
- BH.1 client config: particles all/reduced/none, screen shake, glow layers; "Effects quality" Low/Medium/High; long-lived particles update every 5th tick when 2+ blocks from player, none out of view (D359) — [EB:10913-10919](docs/plan/engineering-backlog.md), [EB:12565](docs/plan/engineering-backlog.md)
- Vanilla does not draw particle pixels under 10 % alpha — [EB:6985](docs/plan/engineering-backlog.md)

Wounds, arrows, ranges
- Wound decals: max 8 per animal, plus 8 scars; synced entity data, not one packet per change; one cached render type `entityTranslucent`, one atlas, no shader — [EB:7190-7228](docs/plan/engineering-backlog.md)
- Stuck arrows: max 24, `render.arrow_render_distance` 32 (D764) — [EB:13022](docs/plan/engineering-backlog.md) and F2.16 config
- Distance bands: AI band 0 within 64 blocks, 1 within 128, 2 beyond, 4-block margin; a target or threat sets band 0 — [EB:10882-10889](docs/plan/engineering-backlog.md), [EB:124](docs/plan/engineering-backlog.md). Body lean/feet on ground to 64 blocks; added motion stops beyond 32 — [EB:5144](docs/plan/engineering-backlog.md)
- Hearing range (D716): eat 6, step/swim 12, block 18, voice 20, fight 24, roar 64, long call 128; vanilla game events stop at 16. No gunshot range is set — [EB:8006](docs/plan/engineering-backlog.md)
- Vanilla plays at most 8 streamed sounds; short sounds are not streamed; positional sounds are mono; peak <= -1 dBFS (D349-D351) — [EB Global constraints, ~line 70-85](docs/plan/engineering-backlog.md)

Dinosaur durability (species JSON)
- max_health / attack / defense / mass kg: Brachiosaurus 300/12/10/56400; Tyrannosaurus 155/16/12/3820; Triceratops 140/13/14/6940; Dilophosaurus 40/6/3/400; Gallimimus 40/3/2/600; Velociraptor 35/8/4/425 — [common/src/main/resources/data/projectnublar/species/](common/src/main/resources/data/projectnublar/species)
- F2.6 multipliers (planned): head x1.5, neck x1.25, torso x1.0, legs x1.0, tail x0.5 — [EB:5382](docs/plan/engineering-backlog.md)
- Fear from a hit: 20 + 60 x severity (damage / quarter of max health, max 1); witnesses gain 0.25x (x2 parent) — [EB:8142, 7943](docs/plan/engineering-backlog.md)
- Wounded effects (D707): leg wound slows 30 % for ~2,400 ticks; head/leg/tail wound cuts strikes to 60 % — [EB:12965](docs/plan/engineering-backlog.md)

### Inferences
- A gun budget should be written as: max settings, dozens of dinosaurs plus vehicles and lab machines, sustained fire by several players, still >= 100 fps on the lead's GPU-class PC, and no worse than 30/60 on the D284 tiers. The "100 fps floor at max settings" the lead states now is stricter than the recorded 1440p Fancy target and is already not met by the 100+ animal walking runs.
- Damage in vanilla health units: a T. rex has ~8x a player's 20 HP, so lethal gun DPS needs separate PvP and PvE tuning (my inference).

### Gaps
- No global particle cap, projectile cap, decal cap for blocks, or tracer/muzzle-flash rule exists.
- Player health/PvP damage is nowhere addressed.

## Which existing mechanisms should guns reuse?

### Takeaway
Nearly all the "impact side" already exists or is planned (part hits, one-damage-event, wound decals by damage-type tag, fear/detection, dust, config, packets, vehicle HUD layer). No weapon, gun projectile, first-person item animation or gun HUD exists in code.

### Cited Findings
Code today
- Target Minecraft 26.2, Java 25, Fabric 0.161.0+26.2, NeoForge 26.2.0.93, GeckoLib 5.5.8; modules `common`, `fabric`, `neoforge`, `nublar-gui` — [gradle.properties:8-45](gradle.properties), [EB:42-50](docs/plan/engineering-backlog.md)
- Projectiles on dinosaurs: `BodyHits.takeAtPart(Projectile)` passes the part hit to vanilla `hitTargetOrDeflectSelf`; `isNewHit` stops one arrow hitting box and parts twice; piercing handled — [J/entity/dinosaur/BodyHits.java:66-135](common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/BodyHits.java); GameTests with many weapons and projectiles — [J/gametest/BodyHitGameTests.java](common/src/main/java/net/dumbcode/projectnublar/gametest/BodyHitGameTests.java)
- Parts forward `damage * damageMultiplier` to the parent's `hurtServer` — [J/entity/dinosaur/PartEntity.java:363](common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/PartEntity.java); old T. rex head part 1.5F — [TyrannosaurusRexEntity.java:116](common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/carnivore/TyrannosaurusRexEntity.java) (F2.6 is not marked done)
- `Dinosaur.hurtServer`/`actuallyHurt`: fire scaled by gene; a player hit lowers reputation by 20, can break taming, plays `flinch` — [J/entity/dinosaur/Dinosaur.java:3930-4060](common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/Dinosaur.java); `isImmobile()` override exists at :2315
- Only custom damage type: `data/projectnublar/damage_type/vehicle_hit.json` ("scaling": "never") — [common/src/main/resources/data/projectnublar/damage_type/vehicle_hit.json](common/src/main/resources/data/projectnublar/damage_type/vehicle_hit.json)
- Data components: Architectury `DeferredRegister`, persistent + `networkSynchronized` codecs; ids are save contracts — [J/registry/DataComponentInit.java:20-55](common/src/main/java/net/dumbcode/projectnublar/registry/DataComponentInit.java)
- Networking: payload lists `SERVERBOUND`/`CLIENTBOUND` in [J/network/NublarPayloads.java:38-97](common/src/main/java/net/dumbcode/projectnublar/network/NublarPayloads.java), sent via `PlatformNetwork` (`Services.NETWORK`) — [J/network/PlatformNetwork.java](common/src/main/java/net/dumbcode/projectnublar/network/PlatformNetwork.java). Vehicle input has `VehicleStatePayload`/`VehicleActionPayload`.
- Sounds: `SoundInit` registry, ids frozen — [J/registry/SoundInit.java](common/src/main/java/net/dumbcode/projectnublar/registry/SoundInit.java)
- Particles: `ParticleInit` has `dust_puff`, `egg_shell_bit`; classes `client/particle/DustPuffParticle`, `EggShellBitParticle` — [J/registry/ParticleInit.java:19-47](common/src/main/java/net/dumbcode/projectnublar/registry/ParticleInit.java)
- Animated item precedent: `GeoMultiBlockItem implements GeoItem` with a `GeoItemRenderer` (machine items only) — [J/item/GeoMultiBlockItem.java](common/src/main/java/net/dumbcode/projectnublar/item/GeoMultiBlockItem.java)
- HUD layers: `client/vehicle/VehicleHud` (above hotbar) and `client/machine/HoverBoxOverlay` (above crosshair), registered via `RegisterGuiLayersEvent` and Fabric `HudElementRegistry` — [neoforge/.../NeoForgeClientEvents.java:241-244](neoforge/src/main/java/net/dumbcode/projectnublar/client/NeoForgeClientEvents.java), [fabric/.../ProjectNublarClientFabric.java:168-170](fabric/src/main/java/net/dumbcode/projectnublar/ProjectNublarClientFabric.java)
- Config: TOML common/server/client files (`ModConfigSpec`) for global numbers; datapack JSON for per-species data; tags for other mods' items; playtest numbers never hard-coded — [J/config/NublarConfig.java:59-112](common/src/main/java/net/dumbcode/projectnublar/config/NublarConfig.java), [EB:52-60](docs/plan/engineering-backlog.md)

Planned mechanisms to reuse
- Part hits and one-damage-event (F2.6): accepted only after invulnerability and armour; parts see only collision, aim and damage searches; land claims protect parts — [EB:5341-5395](docs/plan/engineering-backlog.md)
- Wound kind by damage-type tag (`projectnublar:wound/shot` -> puncture): a gun damage type only needs to join the tag — [EB:7215](docs/plan/engineering-backlog.md)
- Tranquilised state and dart projectile (F4.5); server-owned, saved — [EB:10666-10695](docs/plan/engineering-backlog.md)
- Server-resolved projectile and server-only ammo/charge component are the surveyed direction (B23.1, B23.2); client-trusted charge is a named anti-pattern — [reports/Reference mod survey for Beta.md:336-343, 503-507](reports/Reference%20mod%20survey%20for%20Beta.md)
- F2.24 Dilophosaurus spit: a server projectile with client splash from a seed (one particle packet), ignores own species; the splat on a target is drawn with the target, not as a particle — [EB:8655-8720](docs/plan/engineering-backlog.md)
- Sound detection: a Nublar game event listener with species tag and radius (F2.21); noise investigation (D713) — [EB:8005-8017](docs/plan/engineering-backlog.md)
- Sleep wake rules (damage wakes; D857 sleeping animals hear at a third) — [EB:8012-8016](docs/plan/engineering-backlog.md)
- Fence shock already does damage and knockback only — [EB:9226](docs/plan/engineering-backlog.md)

Process rules that bind gun work
- GUI: in-game Java screens with sprite art, vanilla Font, ARGB, fits every GUI scale, narration kept — [.claude/rules/gui.md](.claude/rules/gui.md); Nublar adds no config library (D434) — [EB:10917](docs/plan/engineering-backlog.md)
- Animation: agents make no new clips (D331); no code/plan rules for a clip that does not exist — [.claude/rules/animations.md](.claude/rules/animations.md)
- Art: agents make only GUI sprites and effect art (particles, overlays); no new models or item textures unasked — [.claude/rules/art-assets.md](.claude/rules/art-assets.md)
- Java: read `docs/java-best-practices.md`; no `Minecraft.getInstance()` in common/server code; all text via translation keys — [EB Global constraints ~line 95-102](docs/plan/engineering-backlog.md)

### Inferences
- Recoil, muzzle flash and reload motion would have to be code-driven (transforms on the existing model bones), because no gun clips exist and agents cannot author them.
- `VehicleHud` is the pattern for an ammo/crosshair HUD; vanilla item cooldown, crossbow "charged" component and use animations are the first things to check in 26.2 sources before custom code (not checked here).
- Gunfire should register as the "loud acts" 85 % detection case and needs a new hearing-range entry (D716 has none).

### Gaps
- No grep hit for a gun, dart, tranquiliser, recoil, reticle, scope or first-person item animation in Java or resources.
- Vanilla 26.2 sources were not inspected (hitscan, `KineticWeapon`, `PiercingWeapon` components appear in tests and may be relevant).

## What does the park loop need from each gun kind, and what prior research bears on it?

### Takeaway
The loop needs a non-damaging way to put an escaped or unwanted dinosaur to sleep and move it (dart, cage, flatbed, Jeep/truck); stun/capture feeds later taming; lethal use has no defined role yet. PvP, minigames and matches are new scope that the plan never mentions.

### Cited Findings
- Escape loop: animals break only unpowered fences; neglected animals turn aggressive and die but "never attack a fence"; Velociraptor/Gallimimus jump reachable unpowered fences; strong jump edit clears low fence — [FS:697, 1585, 3511-3640](docs/plan/feature-specs.md)
- Relocation loop: dart, click into open cage, flatbed, tow, release; herd and memory rules after release — [FS:4472-4515](docs/plan/feature-specs.md), [EB:10674-10686](docs/plan/engineering-backlog.md)
- Jeep tows five small cages, FMTV the large and cargo — [EB:10754](docs/plan/engineering-backlog.md); vehicle damage is tabled (D206) — [EB:12317](docs/plan/engineering-backlog.md); a roof stops bites, but arrows and explosions pass (D1156) — [EB:13496](docs/plan/engineering-backlog.md)
- NPCs that exist in plan: paleontologist villager and one-off visitor trader, Paleo-Illager guards; Explorer tours carry players. No park staff, security guard or visitor crowd system was found — [EB:10198-10340](docs/plan/engineering-backlog.md), [FS:4138](docs/plan/feature-specs.md)
- Contentment, fear, trust: a player hit costs trust 20 and 5 s of care gives none (D701, D752); tame bond ends in the stressed band — [FS Taming, after line 4540](docs/plan/feature-specs.md)

Prior research (relevance)
- `reports/Reference mod survey for Beta.md` (B23 rows, section 8): tranquiliser points by mass, stun precedents, capture-in-item, server-side ammo.
- `reports/JurassiCraft 3 survey for Beta.md:470,545` and `research_notes/JurassiCraft 3 survey/gameplay_content_and_world.md:389-396`: JC3 dart gun (8-dart stack, 15-tick cooldown, ammo HUD above hotbar, sedation 650-699 ticks, tranq/euthanasia/potion darts).
- `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md:28` and `research_notes/Archies Dinosaurs and Astemir Re-Lib/04_archies_client_attachables_rendering_ui.md`: animated first/third-person weapon models precedent (D494).
- `research_notes/Wound decals/wound_decals_research.md` + `reports`: hit-location decals.
- `reports/Multipart entity hitbox systems.md`, `...(STE-MC).md`, `Multipart hitbox hybrid design*.md`: hit detection on large bodies.
- `reports/Optimization and tech mod survey for Beta.md` and `research_notes/Optimization and tech mod survey/`: tick and render costs, packet patterns.
- `research_notes/Recrafted visual and sound overhaul/02_vfx_particles.md`, `03_sounds.md`: particle presets and performance labels; sound practice.
- `reports/Deferred and ruled-out items review.md:68,77,113`: `tranqed` rows and taming-by-stun wait on D08.
- `reports/Minecraft art animation VFX code practice.md` is superseded (see its header) by `Agent quality rules beyond Minecraft.md`.

### Inferences
- Park-loop needs by kind: tranquiliser = dose by mass, visible progress, wake timer, works through bars; stun/capture (net, taser, rod) = short control of small animals, keeper self-defence, later taming input, fence-breakout recovery; lethal = last resort with consequences (witness fear, D703), and carcass for scavengers; flare = lure or repel (no plan text); all = a noise event, wounds, and no damage to dinosaur parts beyond the F2.6 path.
- Game-mode/PvP features would need their own config switches (server-owned) so a park server can disable lethal guns or PvP; nothing in the plan provides this yet.

### Gaps
- No plan text on guns against players, friendly fire, block damage by guns (AT4), fence damage from gunfire, or gun recipes/economy.
- No research in the repo covers commercial shooter gunplay; other researchers cover that.
