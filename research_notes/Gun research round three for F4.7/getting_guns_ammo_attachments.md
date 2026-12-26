# Getting guns, ammo and attachments (acquisition and progression)

Tags: [R] read in full (source, data file, plan or page read by me); [S] search summary only (not opened, treat as weaker); [C] computed from read values; [I] inference. Nothing was run in game. Repo paths are relative to /home/user/Project-Nublar.

Code and data read at: TACZ b971bad (1.20.1), Superb Warfare 1d830be, Scorched Guns 2 d0daef8 (1.20.1), MrCrayfish Gun Mod 2ddb4d4 (1.19.X), Musket Mod 3b2c268, vanilla data from misode/mcmeta branch 26.2-data-json, vanilla classes from 26.2 decompiled sources. Short links: TACZ = https://github.com/MCModderAnchor/TACZ/tree/b971bad ; SW = https://github.com/Mercurows/SuperbWarfare/tree/1d830be ; SG2 = https://github.com/ribs498/Scorched-Guns-1.20.1/tree/d0daef8 ; CGM = https://github.com/MrCrayfish/MrCrayfishGunMod/tree/2ddb4d4 ; Musket = https://github.com/ewewukek/mc-musketmod/tree/3b2c268 ; VD = https://github.com/misode/mcmeta/tree/26.2-data-json/data/minecraft

## Q1. What progression, crafting and economy systems does the mod already have that guns should plug into?

### Takeaway
The plan has vanilla-ingredient crafting recipes, a paleontologist villager with emerald trades shipped as data, digsite loot chests and a few advancements; it has no money, contracts, tech tree, research or gun bench, and today's code has no custom recipe type at all. Guns should use these, not a new system.

### Cited Findings
Loop and milestones
- [R] Loop: find fossils and amber, extract and edit DNA, print and incubate, hatch, keep dinosaurs in a powered, fenced, fed park. M1 lab, M2 dinosaurs, M3 park, M4 world and vehicles (digsites, traders, Jeep/truck, cages and dart gun). — docs/project-plan.md (roadmap and milestone table)
- [R] F4.7 guns still reads "parked until D08" and D08 reads "Blocked" in the plan (docs/plan/engineering-backlog.md:10789-10810, :12059; feature-specs.md:4436-4470). The round-three context says the lead has since decided kinds and models (00_shared_context.md). The plan docs are behind that decision.

Crafting rules (these bind gun recipes if guns follow the Beta pattern)
- [R] "Vanilla ingredients only. No ingredient comes only from loot or trades." Metals, gems and dusts use `#c:` tags; copper is the wiring metal; netherite appears only in the top tank upgrade; upgrades are crafted fresh; a unit test finds two recipes with the same grid. — docs/plan/engineering-backlog.md:11789-11826
- [R] "Park before lab": every fence and feeder needs only iron, copper, redstone. The first lab costs a Nether trip. Whole first setup is about 66 "iron value" plus 4 gold and 14 quartz slabs. — engineering-backlog.md:11795-11846
- [R] Machines are crafted from parts (17 machine parts); whole-machine items are creative only. The recipe book unlocks lab parts on the first fossil or amber. — feature-specs.md:1487-1545; engineering-backlog.md:11797, :11821
- [R] No gun or dart recipe exists yet: "The seven cages, the dart gun and the dart. No grid is drafted yet." — engineering-backlog.md:10706

Trading and economy
- [R] Currency is the vanilla emerald. New profession Paleontologist (workstation = any lab machine), at digsites and rarely villages; 2 trades per level picked from a list, vanilla format, "trades ship as data per level"; goods cost draft price plus 25 %. Sample prices: Hard Drive 8 emeralds, chips 5/8/16 emeralds, lab part 3 or 5 emeralds. A player can buy past the first lab's gold gate. — feature-specs.md:4181-4225; engineering-backlog.md:10198-10290
- [R] Cartographers and wandering traders also sell maps (mod additions to vanilla trade lists). — feature-specs.md:4223-4224
- [R] No money other than emeralds, no contract system, no park income, no visitor tickets, no tech tree or research was found in feature-specs.md or codebase-analysis.md (grep for money, economy, ticket, income, security, contract, research).

Loot and advancements
- [R] Digsite chests use `projectnublar:chests/digsite` (1-3 fossils, maybe amber, an iron pickaxe or fossil pouch, bread); fossils enter vanilla chests only through inject pools scaled by `worldgen.chest_fossil_percent`; Paleo-Illager sites give fossils, chests and machines when cleared. — engineering-backlog.md (F4.1 section, from line 10092); feature-specs.md:4144-4180. This is planned: the grep of mod Java found no loot-injection code yet.
- [R] Advancements planned: first fossil, amber, DNA tube, 50 % genome, edit, embryo, egg, hatch, fully upgraded machine (feature-specs.md:1543). Today's datagen writes recipe unlocks and one code-granted "Raised to adult" advancement per species using `minecraft:impossible` (neoforge/src/main/java/net/dumbcode/projectnublar/datagen/ModAdvancements.java).

Code today
- [R] `RecipeInit` registers no custom serializer or recipe type; only vanilla `RecipeType.CRAFTING` is synced. — common/src/main/java/net/dumbcode/projectnublar/registry/RecipeInit.java:12-24
- [R] 68 recipe JSON files under common/src/generated/resources/data/projectnublar/recipe/, written by neoforge/.../datagen/ModRecipeProvider.java; loot tables by ModBlockLootTables, ModEntityLootTables, ModCarcassLootTables. Example: syringe is a shaped column iron / colourless glass block / iron nugget.
- [R] Creative tabs are Architectury DeferredRegister entries (fossil ores, fossil items, machines, misc) in registry/CreativeTabInit.java. The plan wants creative tabs ordered by chain stage.
- [R] Commands exist under `/projectnublar` (machine/command/MachineCommand.java:137).

Dart gun (F4.5)
- [R] DAN-Inject JM is the one gun of F4.5, shooting a server projectile; points scale down by body mass; package depends on M3 and F4.3. No recipe, trade or loot source is stated. — engineering-backlog.md:10621-10720, D852 at :13114

Art
- [R] Ready to import: dart sprite (art-list.md:2913), "Ammo: taser cartridge, shotgun shell" (art-list.md:3018), shared gun textures. Models listed "Needs export" (art-list.md:2983-2994); CODA net gun, SG 552, flare gun files are not in the asset repo. Sounds "Shot, reload, taser" and "Dart shot and dart hit" are Missing.
- [R] The art list has no workbench, armoury, gun locker or ammo crate block, no sprite for a rifle round, heavy round, flare, net or 40 mm, and no attachment item sprite (art-list.md "Guns (blocked, list only)", lines 2960-3018).

### Inferences
- [I] A gun bench block, a blueprint item or gun "part" items would all be new art that only the artist can make. Vanilla crafting table, smithing table, crafter and villagers cost no art.
- [I] A recipe that needs a looted blueprint breaks the plan's "no ingredient only from loot or trades" rule. Loot and trades can only be extra routes unless the lead changes that rule.
- [I] 9-slot vanilla recipes cannot hold TACZ-size costs; big guns need iron blocks in the grid or a custom machine.

### Gaps
- Whether `REPO sprites/guns_ammo_items/` holds more sprites than the three the art list names: the asset repo is not attached.
- No decision on where the dart gun comes from; the lead must set it.

## Q2. How do the best-liked gun mods and games hand out guns, ammo and attachments, and at what cost?

### Takeaway
Big Minecraft gun mods use a custom bench with large ingot counts and bulk ammo recipes, often plus a villager trade, chest loot or blueprint layer. Games split into four models: level/use unlocks (CoD, GTA), match economy (CS, Valorant), floor loot with rarity (Apex), and scrounged parts plus recipe unlocks (Rust, ARK, TLOU, Fallout).

### Cited Findings

#### TACZ (1.20.1) — [R] unless noted; source TACZ/src/main/resources
- Three stations: gun smith table (3 logs + 4 iron + 1 iron block shaped), ammo workbench (2 copper + iron + ammo box), attachment workbench (glass, redstone torch, 2 iron, chest). — [recipes](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/data/tacz/recipes)
- Gun costs (count of ingots etc.) — [default pack recipes](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/recipes):
  - Glock 17: 16 iron. M870: 25 iron + 12 logs. M16A4: 36 iron + 8 lapis + 6 logs. M4A1: 38 iron + 6 lapis + 8 logs. AK-47: 38 iron + 6 lapis + 10 logs.
  - SPAS-12: 110 iron + 20 gold + 2 diamond + 5 lapis. PKM: 155 iron, 32 gold, 5 diamond, 7 blaze rod.
  - Minigun: 320 iron, 80 gold, 40 diamond, 10 netherite ingot, 10 blaze rod. M107: 320 iron, 64 gold, 18 diamond, 3 netherite, 5 blaze. RPG-7: 70 iron, 8 gold, 4 lapis, 10 logs.
- Ammo is bulk: 9mm 50 = 10 copper + 2 gunpowder; 5.56 45 = 15 copper + 3 gunpowder; 12g 18 = 15 copper + 6 gunpowder + 18 iron nugget; .45-70 36 = 30 copper + 7 gunpowder + 5 lapis; .50 BMG 24 = 110 copper + 20 gunpowder + 12 lapis + 1 blaze rod; 40mm 6 = 3 iron + 9 copper + 9 gunpowder; RPG 3 = 3 iron + 30 copper + 12 gunpowder.
- [C] Per shot: 9mm 0.20 copper + 0.04 gunpowder; 5.56 0.33 + 0.067; 12g 0.83 + 0.33; .50 BMG 4.6 + 0.83; RPG 10 copper + 4 gunpowder + 1 iron.
- Gunpowder is also craftable: flint + 2 sugar + 3 charcoal = 3.
- Attachments are items, mostly iron-priced: red dots 4 iron + 1 redstone; holo (552) 12 iron, 5 gold, 6 redstone, 4 glass; ACOG 10 iron, 3 amethyst, 8 redstone; 8x scope 18 iron + 8 amethyst + 8 glowstone + 8 redstone; vertical grips 11-18 iron + leather; lasers 4-16 iron + 4 redstone; silencers 10-18 iron + leather/redstone; extended mags up to 36 iron, 16 gold, 8 quartz, 5 diamond; ammo mods need crying obsidian plus diamond, end crystal etc.
- Ammo box: 7 planks + 1 iron (upgradeable iron/gold/diamond levels exist). Creative players consume ammo by default (`CreativePlayerConsumeAmmo` true, config/common/GunConfig.java:14-39). No durability code was found in the gun item classes (grep of item package: no hits), so default TACZ guns do not wear.
- [S] A durability add-on and a "random gun" command add-on exist ([durability](https://www.curseforge.com/minecraft/mc-mods/tacz-durability), [random gun](https://www.curseforge.com/minecraft/mc-mods/tacz-random-gun)). Loot add-ons put TACZ guns, ammo and attachments in structure chests, one balanced by structure difficulty ([TACZ: Loot](https://www.curseforge.com/projects/1820164), [datapack](https://modrinth.com/datapack/tacz-loot)). A server rebalance raises recipe iron 2-3x and quartz, lapis, log costs ([rebalance](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-guns-rebalanced-unofficial/install)).
- [S] Give syntax is one item with NBT: `tacz:modern_kinetic_gun{GunId:"tacz:glock_17"}`, `tacz:ammo{AmmoId:"tacz:9mm"}` — [fan wiki](https://www.9minecraft.net/tacz-weapons-and-tactics-mod/wiki/).

#### MrCrayfish's Gun Mod (1.19) — [R] [recipes](https://github.com/MrCrayfish/MrCrayfishGunMod/tree/2ddb4d4/src/generated/resources/data/cgm/recipes)
- One workbench (concrete + iron). Guns are iron only: pistol 14, machine pistol 20, rifle 24, shotgun 24, assault rifle 28, heavy rifle 36, minigun 38, grenade launcher 32, bazooka 44 + 4 redstone.
- Ammo: 64 basic bullets = 4 copper + 1 gunpowder; 32 advanced = same cost; 48 shells = 4 copper + 1 gold nugget + 1 gunpowder; grenade ×2 = 1 nugget + 4 gunpowder; missile = 2 nugget + 4 gunpowder. [C] Basic bullet = 0.0625 copper + 0.016 gunpowder per shot.
- Attachments are cheap, in nuggets: grips/stocks 4-12 iron nugget + wool; silencer 4 nugget + sponge; scopes 2-6 nugget + 1-2 amethyst.
- Own enchantments for guns: quick_hands, trigger_finger, lightweight, collateral, over_capacity, reclaimed, accelerator, puncturing, fire_starter — [ModEnchantments](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEnchantments.java)

#### Superb Warfare — [R] [data](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src)
- Guns are made at the smithing table: gun blueprint (template) + material pack (base) + material (addition), e.g. AK-47 = ak_47_blueprint + rare_material_pack + logs; M4 = blueprint + rare pack + steel. The rare pack is steel barrel + action + spring + trigger.
- Blueprints come from loot: blueprint container weights common 50, rare 30, epic 15, virtual 4, legendary 1 (default weight). A blueprint copies for lapis + paper (1 becomes 2), or in a research machine (600 ticks).
- Ammo bulk: rifle 48 = 1 steel ingot + 2 copper plate + 1 gunpowder + 1 primer; handgun 64 = 1 copper ingot + 2 plate + gunpowder + primer; shotgun 24 = lead; sniper 16 = tungsten; heavy 12 = steel + copper. Primer: flint + copper plate = 4.
- Advancement through use: weapon levels unlock further perk slots, default 10 levels per slot; creative unrestricted — [GunConfig.kt:49-64](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/config/server/GunConfig.kt). Guns have max-damage code (GunItem.kt).

#### Scorched Guns 2 — [R] [data](https://github.com/ribs498/Scorched-Guns-1.20.1/tree/d0daef8/src/main/resources/data/scguns/recipes)
- Gun bench is cheap (iron, flint, 2 planks). 117 gun_bench recipes; each needs a tiered blueprint (copper, frontier = leather + paper, iron, treated brass, diamond steel, ocean, piglin, deep dark, end, scorched) plus frames, firing unit, gun parts, barrel. Blueprints can be duplicated.
- Ammo is a component chain: casing mould (stonecutter) then mechanical press (copper ingot = 14 small casings), then press casing + powder + bullet tip into one round; powered press variants; Create support. Ammo boxes per class (paper + iron).
- Casings return: 40 % chance per shot, +15 % per level of a Shell Catcher enchantment, into a casing pouch or the world; a shell-catcher block serves turrets; a config turns casings off — [ServerPlayHandler.java](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/common/network/ServerPlayHandler.java), Config.java:239-270.
- Guns and attachments take durability damage by default (configs `enableGunDamage`, `enableAttachmentDamage`), jam sounds past two thirds wear, and repair with a Repair Kit (GunItem.java:257).

#### Musket Mod — [R] [recipes](https://github.com/ewewukek/mc-musketmod/tree/3b2c268)
- Musket = 3 iron-column plus flint and steel, nugget, planks; pistol = 1 iron, flint and steel, nugget, stick. Cartridge ×3 = 3 iron nugget + gunpowder + paper (shapeless). Variants by smithing: upgrade template (copied with 7 diamonds + iron block → 2) + musket + spyglass = scoped musket; + iron sword = bayonet musket. Old guns smelt back to nuggets. Skeletons and pillagers draw weapons from data loot tables.
- [C] Per shot: 1 iron nugget + 1/3 gunpowder + 1/3 paper.

#### Others
- [S] Vic's Point Blank: a Weapon Printer lists every gun, attachment and cartridge; needs crafted Gunmetal and Gun Internals (most guns 4-32 gunmetal); village "arms dealer" building may hold a free pistol; emerald trades include Gun Internals 5 and Minigun Motor 64, cartridges for emeralds — [guide](https://www.minecraft-guides.com/mod/vics-point-blank/) (page body came back empty on fetch).
- [R] Point Blank recipes are a custom JSON type `pointblank:default` (count + item/tag list); sample heavy gun 40 ingots + 15 internals + 5 diamond + 40 copper + 30 redstone; sample ammo 2 copper + 1 gunpowder = 16 — [docs](https://pointblank-docs.pages.dev/crafting-recipes/)
- [S] Just Enough Guns: tiered workbenches (scrap first), blueprints crafted with scrap, paper, lapis or found by fishing, raids, bosses, trades — [guide](https://www.minecraft-guides.com/mod/just-enough-guns/), [Modrinth](https://modrinth.com/mod/just-enough-guns)
- [S] Immersive Engineering: cartridges at the engineer's workbench with a blueprint; the revolver gives the empty casing back ([FTB wiki](https://ftbwiki.org/Empty_Casing_(Immersive_Engineering))); a gunsmith villager sells the blueprint.
- [S] Techguns: ammo press (same input cost, output count differs by ammo type), chemical lab — [wiki mirror](https://github-wiki-see.page/m/pWn3d1337/Techguns2/wiki/Machines)
- [S] Create-based add-ons use sequenced assembly so ammo can be mass-produced; one TACZ integration removes the vanilla bench recipes to re-gate guns — [create immersive tacz](https://modrinth.com/mod/create-immersive-tacz-integration)
- [S] Tetra: modular items improved at a workbench made with a mallet; costs not found.

#### Modpack re-gating
- [S] Packs add guns to structure loot, or wrap them in guided or roguelike progression ([tacz roguelike](https://modrinth.com/modpack/tacz-roguelike)) or swap recipes for Create lines.

#### Games
- [S] Call of Duty BO7: guns unlock by player level (to 55), attachments by that weapon's own level; weapon prestige resets attachments — [Activision](https://support.activision.com/black-ops-7/articles/progression-in-black-ops-7). Press calls the grind higher than before ([PC Gamer](https://www.pcgamer.com/games/call-of-duty/i-hope-you-like-black-ops-7-because-its-upping-the-grind-again-so-youll-be-playing-it-forever)).
- [S] GTA Online: guns and attachments unlock by rank and are bought (e.g. pistol suppressor rank 5, AR suppressor rank 29, AP pistol $5,000 at rank 33) — [GTABoom](https://www.gtaboom.com/GTA_Online_Level_Unlocks:_Weapons_and_Attachments)
- [S] CS2: loss bonus $1,400 rising $500 to $3,400; kill rewards rifle $300, SMG $600, shotgun $900, AWP $100; AWP $4,750 — [guide](https://www.hotspawn.com/counter-strike/guide/how-to-read-the-economy-in-cs2), [ggrecon](https://ggrecon.com/guides/how-does-the-counter-strike-economy-work)
- [S] Valorant: Vandal 2,900; round win 3,000; loss 1,900/2,400/2,900; kill 200; half start 800 — [guide](https://turbosmurfs.gg/article/valorant-economy)
- [S] Apex: attachments are floor loot in four rarities (white, blue, purple, gold); since August 2025 hop-ups are locked on certain guns and earned by damage or upgrades — [EA notes](https://www.ea.com/games/apex-legends/apex-legends/news/30-0-designers-notes)
- [R] Rust 5.56 ammo: 10 metal fragments + 5 gunpowder = 3 rounds, workbench 2, research 60 scrap — [Facepunch wiki](https://wiki.facepunch.com/rust/item/ammo.rifle). [S] AK: 200 wood, 50 high quality metal, 4 springs, 1 looted rifle body; research 120 scrap (older pages say 500; a blueprint rework is reported) — [wiki](https://wiki.facepunch.com/rust/item/rifle.ak)
- [R] ARK longneck rifle: level 35, 18 engram points, 95 metal ingot + 20 wood + 25 hide, 70 shots durability — [wiki](https://ark.wiki.gg/wiki/Longneck_Rifle). Tranquilizer dart: level 62, 30 points, smithy, 3 narcotic + 2 metal ingot + 1 rifle bullet (narcotic and bullet have their own chains) — [wiki](https://ark.wiki.gg/wiki/Tranquilizer_Dart)
- [S] 7 Days to Die: recipes unlock by reading magazines; weapon mods need a found or bought schematic; parts from scrapping, gun safes, traders — [wiki](https://wiki.7d2d.net/guides/magazine-crafting-progression.html)
- [S] DayZ: loose rounds carry condition and stack with an average condition — DayZ wiki via search.
- [S] The Last of Us: upgrades only at workbenches with scavenged parts; Part I cannot be fully upgraded in one playthrough — [Game Rant](https://gamerant.com/the-last-of-us-part-1-all-workbench-locations/)
- [S] Fallout 4: mods crafted at a bench, gated by the Gun Nut perk; adhesive is a known bottleneck — [PC Gamer](https://www.pcgamer.com/uk/fallout-4-crafting-guide)
- [S] Tarkov: trader loyalty levels gate guns; flea market opens at level 15, high-tier ammo later — [guide](https://leprestore.com/guides/eft/how-to-unlock-the-flea-market-in-escape-from-tarkov-fast/)
- [S] Metro 2033: military rounds are both ammo and money (1 buys 5 dirty rounds); Exodus dropped it — [TechRaptor](https://techraptor.net/gaming/features/metro-series-bullet-economy)
- [S] Red Dead 2: gunsmith prices $95 (double-barrel) to $190 (Carcano), some gated by chapter or mission — [wiki](https://reddead.fandom.com/wiki/Weapons_in_Redemption_2)
- [S] Jurassic World Evolution (first game): ACU tranquillise upgrades (reload speed tiers, accuracy) are research unlocks bought for park money — [wiki](https://jurassicworld-evolution.fandom.com/wiki/ACU_Center)

### Inferences
- [I] Matches need none of the grind: CS and Valorant reset the economy every match; unlock-by-level (CoD, Tarkov) puts new players at a disadvantage in PvP, which a player-run server cannot reset without commands.
- [I] For Nublar's scale (first lab about 66 iron), TACZ's gun prices (36-320 iron) are far too high; CGM's 14-44 iron is the closer scale.

### Gaps
- No published player-complaint source about gun grind in Minecraft mods was found (search returned none); "what players say" is unanswered beyond the existence of rebalance add-ons in both directions.
- Flan's armoury crafting, Tetra costs, Borderlands vending, PUBG, Fortnite, JWE2 costs: not obtained.
- Vic's Point Blank and JEG recipes were not read from source.

## Q3. Should attachments be free with the gun, crafted, found or unlocked, and what does each choice cost in items, art and balance?

### Takeaway
Crafted attachment items (fitted at a vanilla smithing table, or on a gun screen) are feasible without new art if each item draws its own part geometry; free-with-gun is cheapest but gives no progression. Data alone can fit a part in 26.2 but cannot hand the old part back.

### Cited Findings
- [R] Parts in the files (which are fitted alternatives): see 00_shared_context.md and report section 14. Report's earlier proposal A: all parts come with the gun, one screen swaps them. — reports/Gun attachments and rerun for F4.7.md section 14
- [R] Lead rule: every modelled part has a real effect; only paint is cosmetic. — 00_shared_context.md
- [R] TACZ and CGM make attachments craftable items (costs in Q2). Musket makes variants by smithing template + gun + vanilla item (spyglass, sword). Superb Warfare unlocks perk slots by weapon level. CoD unlocks attachments by weapon level; Apex finds them on the floor. (Sources in Q2.)
- [R] 26.2 `smithing_transform` has optional `template` and `addition`; the result is built with `TransmuteRecipe.createWithOriginalComponents(result, base)`, i.e. the base stack's components are kept and the recipe result's component patch applied. — net/minecraft/world/item/crafting/SmithingTransformRecipe (26.2). Vanilla ships 12 smithing_transform recipes ([VD recipe](https://github.com/misode/mcmeta/tree/26.2-data-json/data/minecraft/recipe)).
- [R] Report finding: each part can be its own item model and a vanilla item file draws base gun plus chosen part per slot (report section 14, "Shown").
- [R] The server must validate the chosen part against the gun's list; extra rounds return to the player when a large magazine comes off (report section 14, "Checked").

### Inferences
- [I] Data-only fitting: one recipe per gun-part pair: base = `projectnublar:m16a2`, addition = `projectnublar:acog`, result = the same gun id with that slot's component set. Ammo count, damage, name and enchantments survive. Template slot can be empty. The replaced part is lost (no data recipe can return a second stack), and there is no data recipe to strip a slot; a gun screen or small custom recipe is needed for that.
- [I] Cost table:

| Route | New items | New art | Code | Progression | PvP fairness |
| --- | --- | --- | --- | --- | --- |
| Free with gun, swap on screen | 0 | 0 (screen) | screen + 1 packet | none | best |
| Crafted items, smithing/screen | about 20 part items | 0 if the item draws the part's own model; else about 20 sprites from the artist | items + recipes (+ removal) | medium | good on a server that hands out kits |
| Found only (loot) | about 20 | same | loot tables | exploration | random; poor without commands; needs a change to the plan's no-loot-only rule |
| Unlocked by use | 0 | 0 (screen) | per-player or per-gun XP, sync, save | long | veterans beat new players |
| Traded | about 20 | same | trade JSON | emerald sink | good |

- [I] Whether a 3D part model reads well as a 16 px inventory icon is untested; it needs a check before promising "no art".
- [I] Balance: the report gives each strong part a cost (aim slower, recoil, range). With costs, free parts are sidegrades; crafted parts then gate choice rather than power, which keeps PvP fair.
- [I] A middle route: ironsight/stock/default parts ship on the gun (what the artist shows by default); the hidden or clearly-upgrade parts (holo, long scope, silencer, extended magazine, bipod, extra barrels, minigun hand grip vs shield mount) are crafted. Note the files show many upgrade parts as default-visible (M16 silencer, ACOG, launcher), so "default = free" would hand out a full kit for M16, SPAS-12, UTS-15, taser.

### Gaps
- No controlled source comparing player satisfaction across these routes.
- The artist has not said whether part models make good item icons.

## Q4. What should a shot cost, so that guns are neither free nor a grind?

### Takeaway
Bulk recipes priced mostly in copper with gunpowder as the real limit: about 1 gunpowder per 20-32 automatic rounds, several times dearer per shot for heavy, dart and blast ammo. TACZ spends about 0.07 gunpowder per rifle shot, CGM 0.016, Rust 1.7.

### Cited Findings
- [R] Vanilla creeper drops 0-2 gunpowder, plus up to 1 per Looting level — [creeper loot](https://github.com/misode/mcmeta/blob/26.2-data-json/data/minecraft/loot_table/entities/creeper.json). [C] Mean 1 per creeper without Looting.
- [R] Vanilla arrows: flint + stick + feather = 4; fletcher sells 16 arrows for 1 emerald. — [VD recipe/arrow](https://github.com/misode/mcmeta/blob/26.2-data-json/data/minecraft/recipe/arrow.json), villager_trade/fletcher/1
- [R] Vanilla wandering trader has an emerald-for-gunpowder trade — VD villager_trade/wandering_trader/emerald_gunpowder.json.
- [R] Per-shot costs of TACZ, CGM, Musket, SW, SG2 casing return: Q2.
- [R] Game rates in the report: M134 2,400 rpm with a 500-round magazine; M16A2 30; Marlin 6+1; Big Boar 1; AT4 1 then gone; electric rod needs no ammo. — report section 15
- [C] At 2,400 rpm the M134 fires 40 rounds a second; 500 rounds last 12.5 s. At TACZ's 5.56 price that box is 167 copper + 33 gunpowder; at the proposed price below (2 copper + 1 gunpowder = 32) it is 31 copper + 16 gunpowder, about 16 creeper kills.

### Inferences
- [I] Copper is plentiful in vanilla and already the mod's wiring metal, so gunpowder sets the grind. A creeper farm makes any price free late game; that is acceptable and matches arrows.
- [I] Dart, net, taser and flare are park tools; they must be cheap and need no Nether, or a breakout cannot be handled. A T. rex takes three darts (report section 12).
- [I] Casing return adds an item, a sprite and pickup entities that work against the 100 fps floor; leave it out. A reward for care can be a lower recipe price instead.

### Gaps
- No source gives a "correct" shot price; it needs a playtest.
- Gunpowder supply per hour in a normal Nublar world is unmeasured.

## Q5. Which vanilla 26.2 mechanics can carry acquisition with data only?

### Takeaway
Crafting table and crafter, smithing transform, data-driven villager trades, loot tables, advancements, recipe unlocks and item components cover crafting, fitting, buying and finding with no new block. Custom bench, recipe removal by config, part removal and use-based unlocks need code.

### Cited Findings
- [R] Vanilla 26.2 recipe types in data: shaped, shapeless, stonecutting, smelting/blasting/smoking/campfire, crafting_transmute, smithing_transform, smithing_trim and special crafting types; the Crafter is itself crafted (iron, crafting table, dropper, redstone) and runs crafting recipes by redstone. — [VD recipe](https://github.com/misode/mcmeta/tree/26.2-data-json/data/minecraft/recipe)
- [R] Smithing templates duplicate for 7 diamonds + a base block (netherite: netherrack; coast: cobblestone) — VD recipe/*_smithing_template.json.
- [R] Trades are data: registries `villager_trade` and `trade_set` (loaded by RegistryDataLoader), with tags per profession and level, and `wandering_trader` buying/common/uncommon sets. A trade JSON has `wants`, optional `additional_wants`, `gives` (item stack), `max_uses`, `xp`, `reputation_discount`, `given_item_modifiers` (loot functions, e.g. enchant_with_levels). A VillagerProfession record maps levels to trade sets (`tradeSetsByLevel`). — [VD villager_trade](https://github.com/misode/mcmeta/tree/26.2-data-json/data/minecraft/villager_trade), net/minecraft/world/entity/npc/villager/VillagerProfession.java:26-33, RegistryDataLoader
- [R] Vanilla trade anchors: fletcher 1 emerald → 16 arrows; weaponsmith level 5 enchanted diamond sword for emeralds (8 base plus enchant cost), 3 uses; armorer level 5 enchanted diamond chestplate 16 emeralds, 3 uses.
- [R] Trial chamber vaults: reward table = rare (weight 8) or common (2) pool, plus 1-3 common rolls, plus a 25 % unique roll; ominous has its own unique pool (heavy core, flow template, enchanted golden apple). Archaeology tables exist for desert pyramid, desert well, ocean ruins, trail ruins. — [VD loot_table](https://github.com/misode/mcmeta/tree/26.2-data-json/data/minecraft/loot_table)
- [R] Item components: `max_damage` exists as a data component (DataComponents.java:113); the enchantable lists are item tags (`#minecraft:enchantable/durability`, bow, crossbow, etc.) and enchantments are data files naming `supported_items` and effects such as `ammo_use` (Infinity sets arrow use to 0). Mending and Unbreaking apply through `enchantable/durability`. A generic same-item repair recipe exists (`crafting_special_repairitem`). — VD enchantment/infinity.json, tags/item/enchantable/
- [R] Enchantment code exposes hooks for ammo count, projectile count and spread, piercing, damage, crossbow charge time (net/minecraft/world/item/enchantment/Enchantment.java:222-375).
- [R] The mod's plan already relies on recipe-book unlocks and code-granted advancements (Q1).

### Inferences
- [I] Guns "enchantable": leave guns out of every enchantment tag except, at most, Unbreaking/Mending if guns get durability. Power, Infinity, Multishot, Piercing are bound to bows and crossbows by tags, so a gun is unaffected unless added. This keeps the 0.5-0.8 s time-to-kill from being raised by the enchanting table. CGM and SG2 do the opposite with own enchantments.
- [I] Durability: give none. Ammo is the running cost; TACZ ships without wear. If the lead wants wear, `max_damage` plus a repair ingredient (iron) on the anvil is data-level.
- [I] Adding a gun trade to a vanilla profession or the wandering trader means appending to vanilla trade tags; the mod's Paleontologist already needs trade JSON, so security stock can ride there.
- [I] Recipes cannot read the lethal-guns server switch without a custom load condition on each loader; simplest is: switch off stops lethal guns firing and hides their trades, recipes stay (or a shipped datapack removes them).

### Gaps
- `Repairable`, `Enchantable` and `rarity` component names were not confirmed by search (only `max_damage`); confirm in DataComponents before planning.
- Vault configuration for a mod-owned key and loot table (block entity data in a structure) was not read.
- How the grindstone and anvil treat a gun with custom components was not tested.

## Proposals for Project Nublar (PROPOSED; none of this is decided)

### Shared by all models
Ammo, crafting table or crafter, vanilla items and tags only. Costs are start values [I]; the grid-collision test must pass.

| Ammo | Recipe → output | Per shot | Art |
| --- | --- | --- | --- |
| Dart | glass pane + fermented spider eye + iron nugget → 4 | 1/4 eye | exists |
| Taser cartridge | copper ingot + redstone + iron nugget → 4 | 1/4 each | exists |
| Shotgun shell | copper + gunpowder + paper + iron nugget → 8 | 0.125 gunpowder | exists |
| Rifle round | 2 copper + gunpowder → 32 | 0.031 gunpowder | missing sprite |
| Heavy round | 2 copper + 2 gunpowder → 12 | 0.17 gunpowder | missing |
| Flare | paper + gunpowder + red dye → 4 | 0.25 gunpowder | missing |
| Net | 4 string + 2 iron nugget → 2 | 2 string | missing |
| AT4 | the whole launcher is the shot | see below | none |
| 40 mm (if added) | iron + 2 gunpowder → 2 | 1 gunpowder | missing |

Guns, shaped to fit 9 slots, "iron value" for comparison with the lab's 66:

| Tier (stage) | Guns | Rough recipe |
| --- | --- | --- |
| Park tools (iron, copper, redstone; before the lab, like fences) | Electric rod, DAN-Inject, Lindstradt, flare gun, net gun | 3 to 6 iron, plus copper, glass, string, redstone |
| Field kit (iron + a little gold) | Taser, SPAS-12, Marlin | 6 to 9 iron, 1 gold, logs on Marlin, redstone on taser |
| Security (iron block tier) | SG 552, M16A2, UTS-15 | 1 iron block + 3 to 4 iron + 1 gold + copper |
| Heavy (diamond) | Paratus, Big Boar | 2 iron blocks + 2 diamonds + gold |
| Top | M134, AT4 | M134: 4 iron blocks + 2 gold + 2 diamonds + 1 netherite ingot. AT4: 3 iron + 4 gunpowder + 1 blaze rod, used once |

[C] M134 is about 36 iron plus netherite, roughly half the first lab in iron; TACZ asks 320 iron + 10 netherite for its minigun. Netherite on the M134 breaks the plan's "netherite only in the tank" line and needs the lead's yes.

### Attachments in all models
Items fitted at the smithing table (data recipe: gun + part → gun with that slot set), plus a gun screen later for removing and returning parts. Cost by kind: sights 2-4 iron/copper + glass (scope adds amethyst), laser iron + redstone, flashlight iron + glowstone, silencer iron + wool, barrel 2-3 iron, grip/stock/bipod iron + leather, extended magazine 2 iron + gold, night vision iron + 2 amethyst + glowstone, minigun hand-carry grip and mount/shield set 4 iron each, grenade launcher 5 iron + gold, canisters iron + copper. Icon = the part's own model (no new art, to be checked).

### Model 1: Park armoury (crafting with advancements) — recommended
- Guns and ammo: recipes above. Attachments: crafted, smithing.
- Gating: recipe-book unlocks and advancements that follow the park: first fence unlocks park tools; first hatch unlocks field kit; first adult unlocks security tier; Nether/diamond gates the rest by ingredient.
- Extra routes, never required: the Paleontologist sells darts, shells, the dart gun and a few parts for emeralds; digsite and Paleo-Illager chests can hold ammo and one part.
- Fits the park loop (tools before breakouts), needs no new block, bench, money or research system. Reuses crafting, smithing_transform, loot, villager_trade, advancements.
- Weakness: recipes feel plain; attachment recipes are many (one per gun-part pair, datagen).
- Art: missing ammo sprites (rifle, heavy, flare, net) and gun icons if the 3D model is not used.

### Model 2: InGen security supplier (trade)
- A second trader, or new trade levels on the Paleontologist, sells guns, ammo and parts by level; ammo stays craftable so the plan rule holds. Rough prices: park tool 6-10 emeralds, field 16-24, security 32-48, heavy 48 + a diamond, M134 64 + a netherite ingot; ammo 1 emerald → 8-16 rounds; parts 4-12.
- Data only (trade_set, villager_trade). A new profession needs a skin from the artist and a workstation; reusing the Paleontologist fits poorly in story but needs no art.
- Weakness: trading halls make it trivially cheap; random 2-of-list offers make a wanted gun a reroll grind.

### Model 3: Loot and crafting (scavenge)
- Common guns craftable; heavy guns and rare parts also in structure chests and a keyed "security locker" (vault-style) at digsites or illager sites. Blueprint items would need new art and break the plan rule, so they are not proposed.
- Fits exploration; weakness: luck, needs structures to carry it, and a locker block is new art.

### Matches and servers
- Operators skip progression with `/give` (a gun with its parts as item components), `/item replace` for slots, datapack functions as kits, scoreboard and team selectors. [I] This works only if every state (parts, ammo loaded, fire mode, finish) is a data component with a readable command form, and one item id per gun. Creative tab: one entry per gun bare and one fully fitted, plus every part and ammo (matches the plan's creative-variant habit).
- A server can cancel progression by datapack (override or remove recipes) and can lock parts (report section 14).
- Do not ship a money, buy-menu or kit system (no match tooling in this package).

### Recommendation
Model 1. It uses only systems the plan already has, obeys "vanilla ingredients, nothing loot-only or trade-only", needs no new block or currency, and leaves matches to commands. Add the trade and chest extras from Models 2 and 3 as conveniences.

### The lead must decide
1. Attachments: crafted items (recommended), free with the gun, or unlocked by use. Which default-visible parts, if any, come free.
2. Whether guns keep the Beta rule "no ingredient only from loot or trades" (recommended yes).
3. Netherite for the M134 (an exception to the plan's netherite rule), and whether AT4 is single-use craft.
4. Guns have no durability and take no enchantments (recommended), or otherwise.
5. Where the F4.5 dart gun comes from and its grid; whether park tools come before the lab.
6. No new bench block (recommended), or an armoury block the artist would have to make.
7. Lethal switch off: block firing only, or also hide recipes and trades.
8. The plan docs still show D08 as blocked; the session that owns docs/plan should record the new decisions.
