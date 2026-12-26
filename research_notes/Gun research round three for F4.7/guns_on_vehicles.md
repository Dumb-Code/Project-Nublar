# Guns on vehicles (F4.7 round three)

Tags: [read] = read in full or read at the cited lines; [search] = search-result summary only; [computed]; [inference].
Paths: `M/` = `common/src/main/java/net/dumbcode/projectnublar/`, `BL` = `docs/plan/engineering-backlog.md`, `FS` = `docs/plan/feature-specs.md`, `V/` = vanilla 26.2 (decompiled, minecraft-modding MCP). Repo read at commit 1a8e7c34.

## Key question 1: What can riders already do in this mod, and what code is needed to fire guns from seats?

### Takeaway
Riders, the driver included, already use items from their seat (D1157), with no yaw limit on the view and vanilla hand handling. Firing guns needs little seat code, but needs four real additions: the server ray must skip the shooter's own vehicle sections (they are not passengers), the driver's steering-wheel view must count a gun as "flies at the click", the rider pose and third-person view must handle aim past the 105 degree head clamp, and the server needs a vehicle-relative shot origin.

### Cited Findings

The mod today
- [read] One class for Jeep, Explorer, FMTV truck; `VehicleEntity` plus invisible solid `VehicleSectionEntity` boxes. Jeep and truck are built in code (`VehicleSpec.JEEP`, `TRUCK`); Explorer is F4.4. — `M/entity/vehicle/VehicleSpec.java` lines 30-34; `VehicleSectionEntity.java` lines 27-36.
- [read] Jeep: 4 seats (forward, left, up): (-0.43, ±0.57, 1.14) and (-1.67, ±0.47, 1.38). Size 5.89 long, 2.97 wide, heights 2.85 / 2.85 / 2.65 by variation; variation 2 (soft top) is the closed roof. — `VehicleSpec.java` lines 167-198.
- [read] Truck: 2 seats (0.0, ±0.69, 2.06), 11.67 long, 3.99 wide, 3.81 high, 6 wheels, cab and cargo deck, 27 goods slots. — `VehicleSpec.java` lines 200-236; BL 10391, 10439.
- [read] Eyes of a sitting player are 1.02 above the cushion. The server places the rider from the ground pose under the wheels or the flight tilt (no springs); the client from the drawn body. — `M/entity/vehicle/RiderSeats.java` lines 23, 16-19, 214-253.
- [read] No yaw limit: "His view has no limit, unlike in a boat: he can look straight back." The body faces the front; head yaw = view yaw, because aim comes from the head. — `M/entity/vehicle/VehicleSeats.java` lines 81-101.
- [read] The drawn head turns at most 105 degrees to a side and swings to the other shoulder from 150 (`MAX_HEAD_TURN`, `SHOULDER_CHANGE`). Arms are moved inside the door only while hands are "free" (not using an item, not a map, not a loaded crossbow). — `M/client/vehicle/RiderPose.java` lines 69-73, 221-237.
- [read] Only players board. `takes()` requires `passenger instanceof Player`. Seat changes by one key. — `VehicleSeats.java` lines 46-59, 258-268.
- [read] Driver camera ("wheel mode"): seat 0, first person, `driver_hands` on, hands free, not looking back. `fliesAtTheClick` lists snowball, egg, pearl, XP bottle, potions, wind charge, fishing rod; holding one gives the game's own view, because in a drift the wheel camera looks up to 38 degrees aside of the aim. A gun is not in the list. — `M/client/vehicle/VehicleView.java` lines 207-253, 262-269.
- [read] Passengers keep the game's own first-person camera. Third person looks at a per-vehicle view target and the camera distance is the config value (start 6.8 Jeep, 13.4 truck) set through `Attributes.CAMERA_DISTANCE`. A held key looks back. — `VehicleView.java` `place()` about lines 733-768; `M/entity/vehicle/rule/VehicleHandling.java` lines 45, 57; `VehicleRiders.java` line 510.
- [read] Start speeds: Jeep 28 blocks/s in 4 s, truck 20 in 6.5 s; reverse a third of that; driver's client runs the physics, server checks. — BL 10407, 10420.
- [read] A vehicle is pickable but `canBeHitByProjectile()` is false ("an arrow flies through the open vehicle and can hit a rider"), for the entity and every section. Sections are not pickable for the vehicle's own riders on the client, but are pickable on the server. — `VehicleEntity.java` lines 869-885; `VehicleSectionEntity.java` lines 183-199.
- [read] A player can stand, walk and jump on a roof or the truck deck and ride along; tilt above about 30 degrees throws him off. These players are not passengers. — BL 10438; `M/entity/vehicle/VehicleDeck.java` lines 128-144.
- [read] Riders pick up only items at their seat. — `VehicleRiders.java` lines 486-503.
- [read] Planned: "Riders, the driver too, use bows, food and other items from their seat (D1157)". FS says "Riders can shoot, eat and use items from their seat." — BL 10435; FS "Riders" (in the section starting at line 4258).
- [read] The client test draws and fires a bow from the driver's seat with either main hand and the arrow hits under the crosshair. — `fabric/src/main/java/net/dumbcode/projectnublar/clientgametest/VehicleSeatItemsClientGameTest.java` (class comment).

Vanilla 26.2
- [read] `Minecraft.startAttack` and `startUseItem` are blocked only by `player.isHandsBusy()` (and, for attack, miss time and spectator). `LocalPlayer.rideTick` sets hands busy only for a boat while a movement key is down. So a custom vehicle rider may attack and use. — `V/client/Minecraft.java` 1621-1760; `V/client/player/LocalPlayer.java` 967-979.
- [read] Boats clamp a passenger to ±105 degrees of the boat yaw in `clampRotation`, called from `onPassengerTurned` and positioning. The mod overrides both and does not clamp. — `V/world/entity/vehicle/boat/AbstractBoat.java` 669-683.
- [read] `Entity.rideTick` zeroes own movement and calls `getVehicle().positionRider(this)`; position = vehicle riding position minus the rider's `VEHICLE` attachment point. `startRiding` refuses cycles and asks `canRide` and `canAddPassenger` (default: only if empty); the server refuses vehicles whose type cannot be saved. — `V/world/entity/Entity.java` 2383-2475, 2526.
- [read] Entity on entity: passengers can have passengers; `getRootVehicle`, `isPassengerOfSameVehicle` cover the whole stack. — `Entity.java` 3539-3580.
- [read] `Projectile.shootFromRotation` adds the shooter's `getKnownMovement()`. `ServerPlayer.getKnownMovement` returns the vehicle's for a passenger who does not control it, else the client's last move; the mod's vehicle move mixin calls `handlePlayerKnownMovement`, so driver and passengers both inherit vehicle velocity. — `V/world/entity/projectile/Projectile.java` shootFromRotation; `V/server/level/ServerPlayer.java` 2207-2215; `neoforge/src/main/java/net/dumbcode/projectnublar/mixin/VehicleMovePacketMixin.java` lines 40-48.
- [read] `Projectile.canHitEntity` skips non-projectile-hittable entities and, until the shot has "left the owner", entities of the owner's vehicle stack. `ProjectileUtil.getEntityHitResult(except, ...)` ignores same-root-vehicle entities unless the ray starts inside them. — `Projectile.java` canHitEntity / isOutsideOwnerCollisionRange; `V/world/entity/projectile/ProjectileUtil.java` (lines about 95-135).
- [read] Third-person camera: distance = `CAMERA_DISTANCE` attribute (vehicle's own if the vehicle is living), shortened by block raycasts only. Entities do not push the camera in. — `V/client/Camera.java` 246-340.

### Inferences
- [inference] Hitscan code must skip (a) the shooter, (b) everything with the same root vehicle, (c) `VehicleSectionEntity` whose `parent()` is that vehicle. (c) is separate because a section is not a passenger. If the gun ray uses `canBeHitByProjectile`, all vehicles are already passed through, as arrows are, and only (b) is needed.
- [inference] Fellow passengers should be skipped for the first segment of every shot, not only while "not yet left the owner".
- [computed] At 28 blocks/s the Jeep moves 1.4 blocks per tick; 100 ms of delay is 2.8 blocks. A server ray from the server's idea of the rider's eye will miss what the client aimed at. The shot packet should carry aim and an origin offset in the vehicle frame; the server checks the offset against the seat point.
- [computed] A dart at bow-like 3 blocks/tick fired sideways from a Jeep at full speed drifts atan(1.4/3) = 25 degrees if it inherits velocity. (3 blocks/tick is the vanilla bow value used as an example; the dart speed is not set.)
- [inference] The wheel camera and the "arms inside the door" pose must both treat a held gun as hands busy, else the crosshair and the drawn arms disagree with the shot.
- [inference] In third person the camera looks over the whole vehicle (6.8 or 13.4 blocks back) and vanilla draws no crosshair there, so guns need an aim point: ray from the camera, then ray from the eye or muzzle to that point, with a blocked-muzzle mark.
- [inference] Left click from a seat today punches: if guns use the attack key, the mod must intercept it, as for on-foot guns.

### Gaps
- Whether NeoForge's `canRiderInteract` matters was not checked in loader code; it is not in the vanilla classes read and the mod does not use it.
- No existing mount or attach-point data exists for guns on vehicle models (bones are only body, wheels, seats, steering, wipers, doors, deck, spare wheel). Explorer geo files are not in the mod yet.
- No playtest of holding a long two-handed gun on a Jeep seat; seats are 1.14 apart while a player is 1 block wide, and the rear pair 0.94 (computed), so long guns will clip the neighbour in third person.

## Key question 2: How should a vehicle-mounted minigun work, and what does it need from the vehicle models?

### Takeaway
No vehicle model has a gun mount, but the Jeep's roll-bar variation already has a rear crossbar about 2.65 blocks high that the M134's `mountedRod` could clamp to, and the truck has an 8-block-long empty deck. Treat the mounted gun as part of the vehicle's saved state used from a seat, not as a second rideable entity.

### Cited Findings

Models (computed from `common/src/main/resources/assets/projectnublar/geckolib/models/entity/vehicle/*.geo.json`; Jeep scale 1.4/16 per unit, truck 1/16; model -z is forward)
- [computed] Jeep roll-bar variation adds: a front bar 22 wide with four lamps at about forward +0.05, height 2.67-2.85; side rails; a rear crossbar 22 wide at about forward -1.1, height about 2.65; rear stays down to the back. The open variation has none of these. — `jeep_roll_bar.geo.json` vs `jeep_open.geo.json`, cube diff.
- [computed] Jeep front-seat eyes are at about 2.16, rear-seat eyes about 2.40 (cushion + 1.02).
- [computed] Truck: cab roof is a flat 44 x 31 unit plate (2.75 x 1.94 blocks) with its top at 3.81. The bed's solid sections top out at 1.94 from forward -1.5 to -10 (8 blocks). No ring mount or hatch bone. — `truck_fmtv.geo.json`; `VehicleSpec.java` lines 206-220.
- [read] M134 model: separate rotating `barrels`; `shield` 14 x 17 x 2.5; `mountedRod` reaching 12 units below. — `00_shared_context.md`. [computed] At 1/16: shield 0.875 x 1.06 blocks, rod 0.75 block.
- [read] Art rows: Jeep tow hitch ready to import (F4.6); helicopters and the closed truck with trailer are not in Beta. — `docs/plan/art-list.md` 2770, 2884.

Damage, attacks, cargo (the plan)
- [read] Vehicles take no damage; health, wrecks and repair are tabled (D206). — BL 10365, 12317. `hurtServer` only feeds the part-removal rule. — `VehicleEntity.java` lines 846-850.
- [read] Closed roof (soft-top Jeep, truck, Explorer): no melee of any mob reaches riders; arrows, spit, explosions do. Open Jeep: dinosaurs can bite riders. Damage types stopped: mob_attack, mob_attack_no_aggro, player_attack, sting, spear, mace_smash. — BL 10399; `M/entity/vehicle/rule/CoverRule.java`; `common/src/generated/resources/data/projectnublar/tags/damage_type/stopped_by_roof.json`.
- [read] A large hunter chases an occupied vehicle, a little slower than the Jeep, and rams it: jolt and shake, no damage. — BL 7691.
- [read] Large animals shove parked vehicles (D1161); from half top speed a vehicle hurts (2 to 10 hearts), driver gets the kill. — BL 10395-10396.
- [read] Riders take no fall damage up to about 10 blocks. — BL 10398.
- [read] Cargo and attach points: truck 27 slots; Jeep winch (16 blocks); flatbeds in three lengths (3.5x5.1, 4.6x9.0, 5.1x17.3); Jeep tows five small cages with `jeep_tow_hitch`, FMTV the long flatbed; cage is an entity with the dinosaur as passenger; darts pass the barred sides. — BL 10439, 10444, 10727-10760, 10660, 10692.

Other mods
- [read] Superb Warfare (commit 1d830bea) defines each seat in vehicle data: `Weapons`, `BanHand`, `HidePassenger`, `IsEnclosed`, `MinYaw/MaxYaw`, `MinPitch/MaxPitch`, `Pose`, `CameraPos`, `ThirdPersonCameraPos`, `Turrets`, `DamageAbsorbRate` (default 0.7, the vehicle takes that share). A seat with a weapon or `BanHand` cannot use the held item (`banHand()`). — [SeatInfo.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/java/com/atsuishio/superbwarfare/data/vehicle/subdata/SeatInfo.kt), [VehicleEntity.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/entity/vehicle/base/VehicleEntity.kt)
- [read] Its pickup with a heavy MG: cab seats enclosed, ±80 yaw, pitch ±60, held guns allowed; third seat is a standing gunner (`Pose: MachineGunStand`) with `CameraPos` along the barrel, turret turn speed [12, 12], pitch -45 to +85, `HeatPerShoot` 2.4, `RecoilForce` 0.15, RPM 450. Its plain pickup limits passenger yaw to ±70-80; its truck ±95. — [sodayo_pick_up_hmg.json](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/resources/data/superbwarfare/sbw/vehicles/sodayo_pick_up_hmg.json)
- [read] Flan's Mod 1.12.2 (commit 71ba7ed0): each seat has `minYaw/maxYaw/minPitch/maxPitch` (default 360), an `aimingSpeed`, an optional gun and gun origin; the server fires from the vehicle-local origin, ammo sits in the vehicle's slot for that gunner, minigun mode needs spin-up. Attacks on riders are cancelled outright (a TODO redirects them to the vehicle). — [Seat.java](https://github.com/FlansMods/FlansMod/blob/1.12.2/src/main/java/com/flansmod/common/driveables/Seat.java), [EntitySeat.java](https://github.com/FlansMods/FlansMod/blob/1.12.2/src/main/java/com/flansmod/common/driveables/EntitySeat.java), [PlayerHandler.java](https://github.com/FlansMods/FlansMod/blob/1.12.2/src/main/java/com/flansmod/common/PlayerHandler.java). Flan's Reloaded vehicle support was not read.
- [read] Immersive Vehicles (commit 86ffc8b8): one gun part definition can be `handHeld` or mounted; `autoReload` draws from the vehicle inventory; per-part min/max yaw and pitch; `pitchRecoil`/`yawRecoil` are "only for hand-held mode" (no recoil on mounted). — [JSONPart.java](https://github.com/DonBruce64/MinecraftTransportSimulator/blob/HEAD/mccore/src/main/java/minecrafttransportsimulator/jsondefs/JSONPart.java)
- [read] Immersive Aircraft (commit 7690eb78): weapons are items in weapon slots; the operator is the seated gunner, else the driver; the rotary cannon follows the gunner's view on a rotating mount, velocity 4, inaccuracy 1, draws gunpowder from the vehicle inventory. — [RotaryCannon.java](https://github.com/Luke100000/ImmersiveAircraft/blob/HEAD/common/src/main/java/immersive_aircraft/entity/weapon/RotaryCannon.java)
- [read] TACZ (commit b971bad7): bullets skip the shooter's vehicle entity; the recoil body push is off for passengers; a seated player plays a ride lower-body animation; crawl is off. — [EntityUtil.java](https://github.com/MCModderAnchor/TACZ/blob/HEAD/src/main/java/com/tacz/guns/util/EntityUtil.java), [AnimationManager.java](https://github.com/MCModderAnchor/TACZ/blob/HEAD/src/main/java/com/tacz/guns/compat/playeranimator/animation/AnimationManager.java)
- [search] Create Big Cannons mounts are blocks that assemble the cannon and aim it from rotation input (-30 to +60 elevation, no mount recoil); an add-on gives gunner seats and sights, optional Valkyrien Skies support. — [mount guide](https://create-france.com/en/wiki/cannon-mount), [Create Cannon Gun Sight](https://www.curseforge.com/minecraft/mc-mods/create-cannon-gun-sight)
- [search] TACZ vehicle add-ons found are NPC crews or turrets; no add-on clearly giving player passenger fire was confirmed. — [Combined Arms](https://www.curseforge.com/minecraft/mc-mods/tacz-combined-arms)
- [search] ARK platform saddles: rider can still attack while driving; auto turrets were banned from several platform saddles by patch. — [Bronto Platform Saddle](https://ark.wiki.gg/wiki/Bronto_Platform_Saddle), [Auto Turret](https://ark.wiki.gg/wiki/Auto_Turret)
- [read] Vanilla precedent: bows work from horses, boats and the mod's seats; boats give a ±105 degree arc and block hands while paddling (code above).

### Inferences
- [computed] A gun clamped to the rear crossbar (top about 2.65) with its barrel axis near 3.0 clears the front-seat heads (2.16) and the front bar (2.85) with little margin. With gun axis 3.0 and a floor of -20 degrees pitch, targets 1 block high inside about 5.5 blocks cannot be hit: a natural counter for raptors that close in.
- [inference] A standing gunner between the rear seats needs both rear seats: they are 0.94 apart.
- [inference] A separate rideable gun entity on the vehicle is the worse choice here: `takes()` admits only players, the gun entity would need to be saveable and be moved through portals and seat saving, and the camera and pose code key on `getVehicle() instanceof VehicleEntity`. Storing the gun `ItemStack` on the vehicle (as the truck stores goods) and giving one seat a "gunner" role reuses all of that.
- [inference] For the soft-top Jeep (variation 2) a roof mount is impossible without new art; the truck needs either a deck post or a cab ring from the artist.
- [inference] Since vehicles cannot be damaged, a mounted M134's only counters are shooting the gunner, explosives, flanking below the pitch floor, ammo and heat.

### Gaps
- The inside floor height of the Jeep's rear was not measured, so the standing gunner's eye height is unverified. Check in game or Blockbench.
- Whether the `mountedRod` geometry fits a 1 x 1 unit (scaled) crossbar was not checked against the M134 file.
- Flan's Reloaded and Valkyrien Skies gun mount sources not read; Automobility and Simple Planes weapon add-ons: nothing found. Alex's Caves and Ice and Fire rider shooting: nothing found.

## Key question 3: What rules do games use for driver and passenger shooting?

### Takeaway
The common rule: the driver gets nothing or a one-handed/small weapon, passengers use their own weapons (often with a recoil or arc penalty), and a mounted gun takes a dedicated, exposed seat that replaces the hand weapon.

### Cited Findings
| Game | Who fires what | Arc / penalty / camera | Source and tag |
|---|---|---|---|
| GTA V / Online | Driver and passengers: pistols (the page also lists SMG, with a conflicting line that SMG is too big); thrown explosives can be dropped. Rear-bed/van/hanging passengers may use any assault rifle. | Driver aim zooms slightly; bumper view switches to third person during a drive-by. No arc angles given. | [gta.wiki Drive-By](https://gta.wiki/w/Drive-By_Shooting) [read] |
| GTA Online Technical | Bed .50 MG usable by anyone; cab occupants drive-by, not the turret. | 360 degrees, -35 to +45; gunner "almost completely exposed", can fall off in a roll; 200 damage, 333 RPM. | [gta.wiki Technical](https://gta.wiki/w/Technical) [read] |
| GTA VI | Sources claim passengers may use any weapon and stand out of windows or beds. Not officially confirmed by what was found. | Unknown. | [thegameswiki](https://thegameswiki.com/gta6/wiki/weapons-and-combat) [search, unreliable] |
| PUBG | Drivers gained sidearms while driving (Update 9.2, 2020; not boats or BRDM); SMGs removed from bike driver seats; some cars bar back seats. | In-vehicle recoil +10% (11.2, 2021), sidearms excepted, to make drive-bys harder; view stabilised while aiming. | [PUBG 11.2](https://pubg.com/en/news/1710) [search], [12.2 notes](https://pubg.com/en/news/1740) [read], [Shacknews 9.2](https://shacknews.com/article/121456/pubg-update-92-patch-notes-bring-dirt-bikes-driver-seat-shooting) [search] |
| Battlefield 6 | Jeep-class: driver, rooftop gunner, 3 passengers who use loadout weapons and repair. Armoured: remote roof gun plus side gunners. Little Bird bench passengers use loadout weapons. | No lean-out text on the page. | [EA vehicles](https://www.ea.com/games/battlefield/battlefield-6/news/vehicles) [read] |
| Halo | Gunner on turret; one passenger seat. That the passenger uses his own weapon is from general knowledge; the pages read only confirm it for Spartan Strike (reduced fire rate). | M41 traverse 100 deg/s, elevation 60 deg/s; Reach: spin-up and overheat; passenger view third person (Halo 2 and Reach). Mongoose passenger may not use detached turrets or dual-wield. | [M41](https://www.halopedia.org/M41_Vulcan), [Warthog](https://www.halopedia.org/M12_Warthog_LRV), [Mongoose](https://www.halopedia.org/Mongoose_(gameplay)) [search/read] |
| Fortnite | Vehicle roof turret mod: passenger seat only; placed mounted turret: anyone, any team. | MG mod 27 per shot, overheats; mounted turret overheat cut from 10 s to 6 s (v6.30). Mods vaulted 2024. | [Vehicle Modification](https://fortnite.fandom.com/wiki/Vehicle_Modification), [v6.30](https://www.fortnite.com/patch-notes/v6-30) [search] |
| Call of Duty Warzone | Heli passengers got more look room to track targets below (Season 03 Reloaded 2025). Lean-out driver rules only in pre-launch coverage. | | [patch notes](https://www.callofduty.com/patchnotes/2025/05/call-of-duty-bo6-warzone-season-03-reloaded-patch-notes) [search] |
| Just Cause 4 | Mounted .50 on vehicle or tripod; limited ammo (earlier games infinite). | Shield stops bullets, not explosives; high rate, low accuracy. | [wiki](https://justcause.fandom.com/wiki/Machine_Gun_(JC4)) [search] |
| Far Cry 6 | Draw and shoot a driver from alongside, then hijack. | No rules found. | [Ubisoft](https://news.ubisoft.com/en-us/article/6gQ7TuzPwQqbqYXoxSxUjF/far-cry-6-six-ways-yara-shakes-up-openworld-havoc) [search] |
| Mad Max | Driver fires a shotgun (scarce ammo); companion fires a harpoon that strips parts and pulls drivers. | Slow motion while aiming from the wheel. | [Gamepressure](https://www.gamepressure.com/madmax/in-vehicle/z27c17) [search] |
| RDR2 | Separate lock-on and aim assist settings for horse, wagon, boat, train; the wagon can follow a waypoint while the driver aims. | Horseback aim called less stable. | [aim settings](https://pushsquare.com/guides/red-dead-redemption-2-controls-how-to-improve-aiming) [search] |
| Jurassic World Evolution (1) | Update 1.12: ranger drives the vehicle and fires tranquilizers, flares, medication from inside, cycled in a tool list. Vehicles can be attacked and destroyed; fast, noisy driving angers animals. | Tranquilizers noted as of little use against a charging animal. | [1.12 coverage](https://www.gamerevolution.com/?p=623797) [search] |
| JWE 2 | Capture team darts from a helicopter in an aim mode (direct control, aim down); several darts often needed; a player thread asks for jeep darting back. | | [Gamepur](https://www.gamepur.com/guides/how-to-tranquilize-dinosaurs-in-jurassic-world-evolution-2) [search] |
| The Lost World script (Koepp draft, 1996-06-21; not the final film) | A "snagger" jeep: passenger stands with a noose pole, then straps into a passenger seat that telescopes 4 feet out and darts from it while the driver drives; a "scissor rig" truck has a gunner high in the back on a tranquilizer cannon, a second man lassoes, a winch reels in; a motorcycle herds; wranglers follow with poles. | | [script PDF](https://www.trescom.org/hosted/scallenger/jurassictime/jtfiles/research/scripts/THE%20LOST%20WORLD%2006-21-1996.pdf), pp. 56-60 [read] |

- [search] Monster Hunter mounted ballista numbers: nothing usable found. theHunter: no official vehicle-shooting rule found.

### Inferences
- [inference] What makes it fun in these sources: two roles that need each other (drive and gun), a moving target with a readable lead, limited ammo or heat, an exposed gunner, and the game helping the shooter a little (stabilised view in PUBG, slow motion in Mad Max, waypoint driving in RDR2). Minecraft cannot slow time on a server, so steadiness must come from the spread rules and the camera.

### Gaps
- No published numbers for moving-vehicle spread in any of these games except PUBG's +10% recoil.
- GTA VI, Warzone, Far Cry and RDR2 wagon-passenger rules are not established from reliable sources. The Jurassic World films' vehicles and helicopter minigun were not researched from a source. Frontier's forum and the Fandom JWE page refused fetches (403, 402).

## Key question 4: What does the park loop gain (darting from a jeep, breakout response)?

### Takeaway
The pieces exist on paper: a hunter that rams vehicles, a dart gun, cages, flatbeds. Darting from a Jeep ties them into one two-player job, and the closed or open roof becomes a real trade between safety and field of fire.

### Cited Findings
- [read] Dart gun is F4.5 (D852): server projectile, points scaled by mass, sleeping animal is loaded by clicking it beside an open cage; awake ones can be led in and darted through bars. — BL "F4.5", 10660-10700.
- [read] F4.6: cage onto flatbed, towed by Jeep (five small cages) or FMTV (large, cargo); a load makes drifting hard. — BL 10727-10760, 13115.
- [read] F4.7 (all other guns) is parked on D08 in the written plan. — BL 10789 on. Round three's context says the lead has since decided kinds.
- [read] D1159 connection points: hunter rams a car, engine off to hide, horn animals hear, thrown meat stops a hunter. — BL 13499.
- [read] Lost World script and JWE 1.12 both show darting from a driven vehicle (table above).

### Inferences
- [inference] Breakout response: driver keeps distance (Jeep 28 blocks/s is faster than the planned ramming hunter), front passenger darts, sleep meter drains so the shooter must keep hitting; then winch, cage, flatbed, tow. A charging animal is exactly when a single dart is too slow, so flare, horn and meat buy time.
- [inference] Open Jeep: full aim, bites reach riders. Soft top: protected from bites but a long gun aimed out should still fire (bullets pass the vehicle, as arrows do).

### Gaps
- Dart flight speed, drop and sleep onset time are not set in the plan.

## Proposals for Project Nublar (PROPOSALS, not findings; all values are untested start values)

### Who may fire what
| Seat | Fires | Arc (yaw from the nose) | Notes |
|---|---|---|---|
| Driver | All held guns that pass the one rule below; default: flare gun and electric rod at speed, everything when parked or under 4 blocks/s | free | D1157 lets the driver use items; limiting long guns needs the lead's yes. Server key `driver_guns` = all / one_handed / none. No reload while the steering keys are held is an alternative. |
| Jeep front passenger (the dart seat) | all but M134 and AT4 | -30 to 210 on his own side (not through the driver) | The shot must not start inside the neighbour. |
| Jeep rear seats | all but M134 and AT4 | full, pitch floor so barrels do not pass through front heads | |
| Truck cab seats | all but M134, AT4 | own side window: 20 to 160 | Cab walls are solid to the eye. |
| Deck or roof stander | any held gun, including carried M134 and AT4 | free | Not a passenger today. Must hold 30 degree tilt rule; spread as "moving". |
| AT4 | never from inside a closed roof; standing on deck or open Jeep rear only | | Backblast hurts riders behind. |

One rule for the game: a vehicle never blocks or stops the holder's own shot; other players' bullets pass through vehicles exactly as arrows do today (or, if the lead wants cover, change both together).

### Accuracy and recoil while moving
- Spread multiplier for passengers: 1.0 parked, rising with speed to 1.5 at top speed (straight line, like `HitRule`); driver 2.0. Extra +0.5 for 10 ticks after a landing, ram or bump (the events already exist).
- Recoil kick +10% from a seat (PUBG's published step), never for the flare or dart gun. Mounted guns: half recoil.
- Spread uses vehicle speed the server already knows; no new packet.
- Darts and nets: do not inherit vehicle velocity, so the crosshair stays true; server switch for physical inheritance.
- Bipod bonus applies only when the vehicle is parked.

### Mounted M134
- Vehicles: Jeep roll-bar variation (rear crossbar, existing `mountedRod`, no new art if it fits); open Jeep needs a post from the artist; soft top: none; FMTV: one deck post near the cab (artist) or later a cab ring; Explorer: none (tour car). Artist asks: a small clamp or post model and a gunner pose check. Agents make no new clips; barrels and yaw/pitch are code.
- Fit: right-click the mount point with the M134 item on a parked vehicle; sneak + Wrench takes it off first (same order rule as parts, D1151). The stack (ammo, heat, attachments) is saved on the vehicle.
- Use: gunner takes a rear seat and presses a "man the gun" key; he stands, both rear seats count as taken. Hands cannot use items while manning (Superb Warfare's `BanHand`).
- Arc: yaw full 360; pitch -20 to +45; turn speed capped (about 120 degrees/s, near Halo's 100) so it cannot flick. The gun must not fire when its ray would cross an own rider (hold fire, show a blocked mark).
- Shield: the 0.875 x 1.06 plate turns with the yaw and is a real ray-against-rectangle test (bullets, arrows; not blasts).
- Feed: a box stored on the gun, refilled by hand from inventory; on the truck it may pull from the 27 goods slots (MTS, Immersive Aircraft do this). Heat lockout applies; spin-up as on foot.
- Ground tripod form: its own placed entity (as in the earlier round); share the fire code, not the entity class.

### Cameras
- Gunner first person: eye behind the shield along the barrel line, look through the gap above it; no vanilla hands; tracers and barrels in view.
- Gunner third person: keep the mod's chase view target but move it up and aside; own crosshair from a camera ray, with a second mark where the barrel really points while it lags.
- Passengers third person: same aim-point rule for F5 and the over-the-shoulder option; shoulder camera while aiming from a seat should replace the far chase view and return after.
- Code touch points: add guns to the `fliesAtTheClick`-style test and to `handsAreFree`; head clamp in `RiderPose` needs a torso turn or a gun drawn along the aim past 105 degrees; hide the driver's wheel hands while a gun is out.

### Dart and capture from a Jeep
- Front passenger dart seat as above; HUD shows the sleep meter of the aimed animal; slight steadiness bonus for the dart gun in that seat (the Lost World chair as flavour, no new model needed). A later art wish, not a requirement: a swing-out seat.
- Driver aids: none automatic. Horn and engine-off already planned (D1159).

### PvP fairness
- Server switches: mounted guns on vehicles (default on in PvE, off unless enabled for PvP), driver guns, moving-spread factor.
- No mounted M134 on a vehicle that cannot be countered: since vehicles are invulnerable, require the gunner exposed (no closed roof), a heat lockout, a pitch floor, and limited box.
- No firing while the vehicle passes through a portal or while the shooter is being re-seated; 10 tick draw delay after a seat change or getting out.
- Run-over and gun kills stay separate; kill credit to the gunner for gun hits.
- Safe zones and claims: gun block breaking from a moving vehicle uses the shooter as the actor, as on foot.

### Performance
- A shot skips the own vehicle by identity check (cheap). The truck has 14 sections and the Jeep 8; skip them by parent before box tests.
- M134: batch all shots of a tick in one packet, one tracer every few rounds, pooled effects; no per-shot entity for bullets.
- A mounted gun that nobody mans costs nothing: no tick work, only a saved stack and a drawn model.
