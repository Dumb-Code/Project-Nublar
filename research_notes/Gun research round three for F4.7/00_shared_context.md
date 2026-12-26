# Shared context for round three (read first)

Project Nublar: a Minecraft 26.2 Jurassic-Park-style dinosaur park mod (NeoForge + Fabric). Package F4.7 adds 15 guns with attachments. The guns must feel like a full game of their own, good enough for player-made PvP/PvE matches, minigames and tournaments, and also serve the park loop (dart, cage, flatbed, tow, release; breakouts). Hard limit: 100 fps floor at max settings with dozens of animated dinosaurs, vehicles and machines; many guns firing at once must not hurt it. Minecraft runs 20 server ticks a second.

## Decided by the lead (fixed; design around them, never re-ask)
- Kinds: tranquilizer, stun and capture, lethal all ship, plus the flare gun. Lethal has a server switch. Lethal guns are ordinary guns.
- All 14 models ship at once (plus the DAN-Inject dart gun of F4.5).
- PvP time to kill: 0.5 to 0.8 s default for automatics. Balance must hold from no armour to enchanted netherite, next to netherite melee, bows and the mace.
- No match tooling in this package; guns must work with vanilla commands, scoreboards, teams, datapacks, server mods.
- Bullets: server rays; dart, net, flare and rocket are travelling entities.
- Reload: a timer per gun plus an optional timed-press bonus a server can switch on.
- HUD: a small HUD and an ammo counter on the gun model.
- Darts: a sleep meter scaled by body mass that drains, plus overdose that harms the animal.
- Nets and stuns work on giant dinosaurs too, for a shorter time.
- Lag compensation: players and dinosaurs, light form.
- M134 minigun: hand-carried AND mounted, both.
- Guns break blocks and fences.
- Seven shared ammo items (may need an eighth for 40 mm grenades).
- EVERY modelled attachment part must have a real gameplay effect. "Looks only" is not acceptable for a functional part (the lead rejected a design where the minigun shield and other parts did nothing). Only paint finishes may be cosmetic.

## The gun models (Blockbench java_block files, read and measured; z is the barrel axis, muzzle at low z)
Default = the part is visible in the artist's file. Hidden = present but switched off in the file.
- M134 minigun: body with separate rotating `barrels` group; `handGrip` (hidden); `shield` (default; a plate 14 wide x 17 high x 2.5 thick, just behind the barrels and in front of the gunner); `mountedRod` (default; a pintle/post under the gun reaching 12 units below it); `Holo Sight` (hidden); `Laser Sight` (hidden); `forHoloOrLaser` rail (hidden).
- DAN-Inject JM dart rifle: `Double Barrel` (default), `Single Long Barrel` (hidden), `Single Short Barrel` (hidden); `Long Scope` (default), `Short Scope` (hidden).
- SPAS-12: `Foldable` and `NonFoldable` stock groups inside the body; `Holo Sight`, `Vertical Grip`, `Extended Magazine`, `Laser Sight` (all default).
- M16A2: `acog`, `silencer`, `sideLaser`, `grenadelauncher` (underbarrel, 15 boxes), `ironsight` inside the body (all default).
- DRD Tactical Paratus: tan and black textures; `Long Scope`, `silencer`, `bipods`, `Laser Sight` (default); `ironSights`, `Holo Sight`, `Vertical Grip` (hidden).
- UTAS UTS-15: `Holo Sight`, `sideLaser`, `flashlight`, `extendedbarrel` (default); `acog` (hidden).
- InGen ACU taser rifle: `Holo Sight`, `Vertical Grip`, `Laser Sight` (default); `Cartridge` and two `Needle` groups at the muzzle (the shot).
- AT4: `nightVisionScope`, `Laser Sight` (default); `ironSights` (hidden); `rocket` with tail fins.
- Marlin 1895SBL: `Holo Sight`, `ammoholder` on the stock (default); `Long Scope` (hidden).
- LAR Grizzly Big Boar: `Long Scope`, `canisters` (two tanks beside the receiver; default). The Lost World film dressed Big Boars as the Lindstradt dart rifle with twin CO2 tanks.
- Lindstradt air rifle (old folder): one group, holo texture.
- Park staff electric rod: 20 loose boxes, no groups.
- No model file yet: CODA net gun, SIG SG 552, 25mm flare gun.
- No file has any animation. Only the M134 barrels are a separate moving group.

## Earlier rounds
- Round one: /home/user/Project-Nublar/research_notes/Gun design research for F4.7/
- Round two: /home/user/Project-Nublar/research_notes/Gun attachments and rerun for F4.7/
- Current report: /home/user/Project-Nublar/reports/Gun attachments and rerun for F4.7.md (its section 19 "What we could not verify" and the "Gaps" lists in the round-two notes are your targets).

## Rules for researchers
- Do not repeat what earlier rounds already sourced. Fill gaps, correct errors, and replace PROPOSED guesses with sourced values where a source exists.
- Prefer primary data: open-source game code, published SDKs, public game data files, official wikis and patch notes, mod source code, manufacturer pages, published screenplays.
- If a site refuses a fetch, use a different public source and note the gap. Do not try to get around a refusal.
- Tag every fact: read-in-full, search-summary, computed, or inference. Give URLs or file paths with lines. Keep proposals for Project Nublar in a marked final section, apart from findings.
- Repo is read-only except your own notes file. Never edit docs/plan/ or tools/plan-tracker/. Do not commit.

## Added by the lead on 2026-12-25 (fixed)
- Players use the guns in BOTH first person and third person. Third person: vanilla F5 views by default AND an optional built-in over-the-shoulder aim camera that a player or server can switch on.
- The guns must work with ALL the popular player animation, camera and player-model mods, not a short list. Rank by downloads and cover every popular one.
- Scope also includes: guns on vehicles (firing from seats, the mounted M134 on a vehicle); NPCs with guns and how dinosaurs and herds react to gunfire, lasers, lights and flares; how players get guns, ammo and attachments (crafting, loot, trading, progression); compatibility with other popular mods (shaders, Sodium/Iris, combat mods, back-slot display mods, controller support, claim mods).
- Deliverables: one compact report, a full design spec, and an interactive HTML page.
