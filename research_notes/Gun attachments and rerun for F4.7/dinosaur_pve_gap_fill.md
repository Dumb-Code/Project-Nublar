# Dinosaur PvE and non-lethal gap fill (F4.7, second round)

Research date: 2026-12-25. This adds to and corrects `research_notes/Gun design research for F4.7/pve_large_creatures_nonlethal.md`. It does not repeat round-one material that was already confirmed.

Source tags:
- **[read]**: the page was fetched. The fetch tool returns a condensed answer from the page, not the raw text, unless noted. "[read, raw]" means the text itself was read. "[read, partial]" means the page was cut off.
- **[search]**: search-result summary only. Medium or low confidence.
- **[inference]**: my reasoning, not a sourced fact.

Pages that refused the fetch (not worked around): Jurassic World Evolution 3 official guide (403), Kiranico MHW guide (403), Game8 MH sleep page (403), imfdb.org Jurassic World (403), jurassic-pedia flares (403), JWE, Subnautica and Monster Hunter fandom wikis (402), thescriptsavant script (503).

## What overdose mechanic is readable and fair, and what meter sizes, drain rates and safety margins do games use?

### Takeaway
No game found punishes extra tranquilizer with a clear numeric overdose. ARK and Monster Hunter cap or waste the excess, and the franchise screenplay has the only explicit harm ("sedated two hadrosaurs right into a coma"). The overdose the lead wants is new design, so it needs its own visible warning.

### Cited Findings

ARK
- Humans pass out at 50 torpor; creatures at their maximum. Extra narcotics at maximum add no duration. Drain pauses while a torpor-adding effect is active. Stimulants and Stimberries speed the drain. Starving or dehydrated creatures slowly gain torpor. No overdose harm is described. [read] [ARK wiki Torpidity](https://ark.wiki.gg/wiki/Torpidity)
- Narcotics do not stack in rate: two at once give about 16 s of rise instead of 8 s. [read] [same](https://ark.wiki.gg/wiki/Torpidity)
- Rex: torpor 1550 base, +93 per level. Confirms round one. [read, partial] [ARK wiki Rex](https://ark.wiki.gg/wiki/Rex)

Jurassic World Evolution
- JWE1 player guide: carnivores and large dinosaurs need about 3-4 darts, small ones 1-2. A hit dinosaur gets woozy, runs briefly, then falls. No duration is given and no harm is described. Flow: ACU helicopter, dart gun, then a transport task; the guide says the animal wakes once placed. [read] [JWE1 tranquilizer guide](https://videogameguidesdotcom.wordpress.com/2020/09/18/jurassic-world-evolution-how-tranquilizers-work/)
- Players say a sedated dinosaur left too long can die of thirst or hunger (anecdote, JWE1). [search] [Frontier forum](https://forums.frontier.co.uk/threads/will-dinos-wake-up-from-the-tranquilizer.586288/)
- JWE3: a sedation meter fills as darts land, large dinosaurs need more. Ranger or Capture Team gets a tranquilize task on a chosen dinosaur. The guide advises checking the destination enclosure before moving. No counts or timers. [search] [JWE3 guide](https://freedom251.com/how-to-tranquilize-and-move-dinosaurs-in-jurassic-world-evolution-3/)

Monster Hunter
- Sleep lasts about 40 s. Each later sleep needs more buildup; the duration does not change. The first hit on a sleeper does double damage and wakes it. [read] [Fextralife MHW Sleep](https://monsterhunterworld.wiki.fextralife.com/Sleep)
- For Wilds, sources conflict: x2 (Monster Hunter Wiki, MHWilds Hub) against x3 (Lootlore, Switchblade). [search] [MHWilds Hub](https://mhwildshub.com/wiki/guides/status-effects-guide), [Switchblade](https://www.switchbladegaming.com/monster-hunter-wilds/status-effects-guide/)
- One Wilds example: paralysis threshold rises from 250 to about 600 after the first trigger. Single unofficial source. [search] [Wildsbuilder](https://wildsbuilder.com/blog/elemental-status-guide/)
- Capture: two tranquilizer doses capture within a 45 s window; further doses extend it to 100 s (GameRant) or add 100 s each (Fextralife; the two conflict). The monster must be weakened first. [read] [GameRant](https://gamerant.com/monster-hunter-world-trap-tool-guide/), [Fextralife Shock Trap](https://monsterhunterworld.wiki.fextralife.com/Shock_Trap)

Other games
- MGSV: tranquilizer sleep about 2.5 min (sources range 2.5-3); head hit near-instant, torso hit about 30 s. Sources disagree whether extra darts add 2 min or only reset the timer. [search] [GameFAQs](https://gamefaqs.gamespot.com/boards/718564-metal-gear-solid-v-the-phantom-pain/74957440), [Steam thread](https://steamcommunity.com/app/287700/discussions/0/366298942108603900/)
- Far Cry 2: the big-game dart gun simply kills in one shot (no sedation). [search] [TV Tropes](https://tvtropes.org/pmwiki/pmwiki.php/Main/TranquillizerDart)
- RDR2 sedative rounds (Red Dead Online, Varmint Rifle only): player estimates of 4-5 shots for medium animals and 10+ for the largest; one player says collapse comes 10-15 s after the hit marker turns red. Nothing official. [search] [Steam thread](https://steamcommunity.com/app/1174180/discussions/0/2785991651620662338), [Prima](https://primagames.com/tips/how-sedate-animals-red-dead-online)
- Planet Zoo: a vet darts the escaped animal, crates it and it is returned to its habitat. [search] [PC Gamer](https://www.pcgamer.com/how-i-dealt-with-an-escaped-rhino-and-a-bored-tapir-in-planet-zoo/)

Real-world shape (no drug names or doses)
- A giraffe pilot study saw first sedation signs at about 2.6 min and the animal down at about 5.6 min. [search] [PMC giraffe study](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC7070639/)
- A popular article: animals are fully asleep within about 15 min; with an elephant the team may have only about 30 min; a second drug wakes it; vets watch from a distance during waking. [read] [Spokesman-Review](https://spokesman.com/stories/2020/apr/17/ask-dr-universe-tranquilizers-help-veterinarians-s)
- A wildlife park: dart a well-muscled spot (rump), tune dart-gun power to distance so it does not injure, blindfold the animal, support its head, make sure it does not go down somewhere unsafe, watch temperature, heart and breathing, give oxygen if needed. [read] [Fossil Rim](https://fossilrim.org/news/how-and-why-veterinarians-dart-at-fossil-rim/)
- Animals that needed several darts took longer to go down and to recover (causes included bad placement and underestimated weight). [search] [vet study summary](https://pmc.ncbi.nlm.nih.gov/articles/PMC7151821/table/t0015)
- DAN-Inject manufacturer ranges: JM Standard 1-40 m (13 mm barrel); IM 1-60 m (11 mm rifled, 70 cm); IM short barrel 20 m max (helicopter); JM Special 20 m short, 60 m (B16) or 75 m (B25) with rifled extension; JM double barrel 1-60 m (11 mm) and 1-40 m (13 mm). Maximum range 130-150 m with a small dart. [read] [DAN-Inject rifles](https://dan-inject.com/products/tranquilizing-rifles)
- The manual's zeroing reference is 20 m, and pressure is set from a distance table. [read, raw] [JM manual](https://cdn.shopify.com/s/files/1/0012/4292/3091/files/manual_de_usuario_de_DANI-RIfJM.DB.11_en_ingles.pdf)

### Inferences
- [inference] Real barrel options trade range for dart volume: large-volume darts (for big animals) fly about 40 m, small darts about 60-75 m. This is a ready-made rule for the three dart-rifle barrels: short = 20 m, long rifled = 60-75 m, wide bore = heavy dart at 40 m.
- [inference] Game sleep times sit at 40 s (MH, combat) to 2.5 min (MGSV, stealth). A park transport loop needs the long end or longer.
- [inference] Because no reference game has a legible overdose, players will not expect one. It needs a meter zone, a sound and an animal tell before any damage.

### Gaps
- No JWE3 dart counts, durations or harm rule from any page. JWE2 and JWE3 per-species values are unsourced.
- Nothing on Jurassic Park: Operation Genesis or Prehistoric Kingdom darting mechanics.
- Far Cry 3-6 and theHunter tranquilizer rules not found (theHunter has no tranquilizer in anything retrieved).
- MH numeric sleep thresholds and Rise-specific values not retrieved.

## How should stun and net duration scale down with creature size and repeated use?

### Takeaway
The common rules are: a hard size cut-off (ARK), a flat short duration with rising threshold (MH paralysis), a per-use shrinking duration with a floor (MH traps), and hits shortening the hold (Horizon). The lead's "giants yes, but shorter" is closer to Monster Hunter than to ARK.

### Cited Findings
- ARK Bola: creatures held 30 s, players 25 s; 10 s grace before re-bola. Works on Raptor, Parasaur, Stegosaurus, Triceratops, Pteranodon and others; not on Rex, Megalodon or most Alphas. This corrects a search summary that said Triceratops cannot be held. [read, partial] [ARK wiki Bola](https://ark.wiki.gg/wiki/Bola)
- ARK Net Projectile: about 60 s hold, no attacks while netted, 30 s re-net cooldown (was 10 s); no effect on Rex size or larger or drag weight above 500. Allies can free a tamed netted animal with 3 hits. [read] [ARK wiki Net Projectile](https://ark.wiki.gg/wiki/Net_Projectile)
- ARK Chain Bola (ballista) holds larger dinosaurs about 15 s. [search] [ARK fandom Chain Bola](https://ark.fandom.com/wiki/Chain_Bola)
- MH: paralysis about 7 s; each later paralysis needs more buildup. No numeric increase given. [read] [Fextralife Paralysis](https://monsterhunterworld.wiki.fextralife.com/Paralysis)
- MH traps: shock trap 7.5 s (10 s if weak to paralysis); pitfall about 10 s (15 s if exhausted); unused traps expire after 5 min. [read] [GameRant](https://gamerant.com/monster-hunter-world-trap-tool-guide/)
- MH repeat reduction: the wiki data for pitfall is 10 s base, -2 s per use, 2 s minimum. [search] [MH Wiki item table](https://monsterhunterwiki.org/wiki/Template:ItemEffectivenessTable). One monster (Beotodus) is listed at 10 -> 7 -> 4 s for shock trap. [search] [MH fandom Beotodus](https://monsterhunter.fandom.com/wiki/Beotodus). Players say the drop stops around the 3rd-4th use. [search] [GameFAQs](https://gamefaqs.gamespot.com/boards/211368-monster-hunter-world/76252173)
- Horizon Ropecaster: hold caps at 90 s and shortens with each hit on the target; large machines take more ropes (top tier anchor strength 400). Search only; fandom not fetched. [search] [Horizon wiki](https://horizon.fandom.com/wiki/Ropecaster)
- Subnautica stasis rifle: 6.5 s uncharged, 30 s fully charged; 20 full shots per battery. [search] [Subnautica wiki](https://subnautica.fandom.com/wiki/Stasis_Rifle)
- Dauntless: stuns do not stack; a short stun can override a long one and cut total time. Service closed in 2025. [search] [Dauntless fandom](https://dauntless.fandom.com/wiki/Behemoths)
- Palworld: no size rule found; higher sphere tiers and weakening or status effects raise capture odds. [search] [Prima](https://primagames.com/gaming/all-pal-spheres-and-their-capture-rates-in-palworld)
- The Lost World screenplay draft: a darted animal stays standing and staggers; the crew still needs noose poles, a leg bola and a shock rod to put it down. [read, raw] [production draft](https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf)
- Jurassic World: the ACU commander's net gun hits the Indominus in the face and it shakes the net off. [search] [Jurassic-pedia](https://www.jurassic-pedia.com/?p=18826)

### Inferences
- [inference] Scale two things separately: entry cost (bigger animals need more hits) and duration (bigger animals hold shorter). Then add a repeat rule. A duration floor above 1 s keeps giants affected, as the lead decided.
- [inference] Non-stacking stuns should keep the longer remaining time, not overwrite it (Dauntless shows the overwrite problem).

### Gaps
- No Primal Carnage net hold time, Wild Hearts values, or numeric Horizon shock-buildup durations.
- No game found that publishes a smooth duration-by-mass formula.

## How many hits should ordinary guns need on each size class?

### Takeaway
Games keep big creatures from being trivial with a weak point that pays off (throat, head, belly), armor tiers, and parts that stagger. Few publish shot counts; ARK base values give about 6 heavy rifle body shots for a level-1 rex, and are only tough because of levels.

### Cited Findings
- Helldivers 2 armor table **verified**: AP above AV = 100% damage; equal = 65%; below = 0 (ricochet). Damage = standard x (1 - durable%) + durable damage x durable%, rounded down. Explosions: inner radius full damage and AP; outer radius falls off and drops AP by 1 (minimum 2). Impact angle selects among four AP values (under 25, 26-60, 61-80, 81-90 degrees). The page says the math was checked at game version 1.001.001, so it may be out of date. [read] [Helldivers wiki Damage](https://helldivers.wiki.gg/wiki/Damage)
- ARK Rex base health 1100, head x1.5. [read, partial] [ARK wiki Rex](https://ark.wiki.gg/wiki/Rex)
- ARK Longneck Rifle: ranged damage 280, creatures take 70% from guns (about 196), 0.22 shots/s, 1-round magazine, 4.5 s reload. [read] [ARK wiki Longneck](https://ark.wiki.gg/wiki/Longneck_Rifle)
- ARK Rocket Launcher: 1800 explosive damage, 0.25 shots/s, 20 shots before it breaks; changelog shows extra bonus damage against dinosaurs. [read] [ARK wiki Rocket Launcher](https://ark.wiki.gg/wiki/Rocket_Launcher)
- Second Extinction: T. rex throat is the weak point; a minigun on the neck can keep it stunned; grenade launcher is rated among the best; raptors run in to defend it; no health or time-to-kill given. [read] [TheGamer](https://www.thegamer.com/second-extinction-t-rex-guide/)
- Exoprimal Neo T. rex: 10 players, shared 30 revives, a stagger threshold that cancels its instant-kill pull. One reviewer found experienced teams lose only 1-2 revives. No health values. [search] [Lords of Gaming](https://lordsofgaming.net/2023/07/exoprimal-neo-t-rex-fight-tips)
- Primal Carnage T. rex health is reported as 2750, 3200, 3500 and a patch from 3000 to 4000, across versions. [search] [open-test changelog](https://steamcommunity.com/app/321360/discussions/8/1634166237658111642/), [fandom](https://primalcarnage.fandom.com/wiki/Tyrannosaurus)
- Monster Hunter Rise heavy bowgun: many ammo types, slow movement and sheathe, optional shield, a stance that reduces recoil but roots you and can overheat, and a self-regenerating special shot. [read] [Fextralife Heavy Bowgun](https://monsterhunterrise.wiki.fextralife.com/Heavy+Bowgun)
- Project Nublar data (repo, not web): max health / "defense" per species is raptor 35/4, dilophosaurus 40/3, gallimimus 40/2, triceratops 140/14, T. rex 155/12, brachiosaurus 300/10. `common/src/main/resources/data/projectnublar/species/*.json`. [read, raw]

### Inferences
- [inference] ARK arithmetic on base values: 1100 / 196 = 6 rifle body shots (about 27 s of fire), or 4 head shots (294 each). One 1800 rocket exceeds base health if it applies at face value; in-game multipliers were not checked.
- [inference] PN health is low for gun play. The lead's PvP target (0.5-0.8 s against a 20-health player) implies roughly 25-40 damage per second. At that rate an unarmored T. rex (155) dies in 4-6 s and a Brachiosaurus (300) in 8-12 s. Ordinary guns therefore need their own reduction against large dinosaurs, or the dinosaurs need it in their armor. How "defense" maps to damage reduction in the mod was not checked here.

### Gaps
- No T. rex shot counts for Turok, Dino Crisis, Second Extinction, Exoprimal.
- No developer talk or post on how any of these games stop miniguns or rockets from trivialising the biggest creature. Observed limits only: heat, slow movement, limited ammo or slow fire.

## How far should each gun be heard, and how should herds react?

### Takeaway
No developer publishes hearing radii in anything retrieved. theHunter player estimates (rifle about 200-300 m, bow about 50 m) are the only numbers, and the developers say they later shortened or "adjusted" gunshot spook distances without figures.

### Cited Findings
- theHunter players: rifle shots spook at about 200 m (one says 250-300 yards); bows and crossbows about 50 m, and animals return to need zones sooner. A suppressor is said to lower the weapon's animal class by 1. [search] [Steam thread 1](https://steamcommunity.com/app/518790/discussions/0/3202621452555236918/), [bow thread](https://steamcommunity.com/app/518790/discussions/0/133260492066587900/)
- theHunter update 1.73 (March 2023): gunshot spook distances were adjusted; awareness states became visible to all players. No metres given. [search] [Showcase update](https://callofthewild.thehunter.com/en/news/showcase-update-out-now)
- RDR2: firing gives the player away and the animal flees. No radius. [search] [GamesRadar](https://www.gamesradar.com/red-dead-redemption-2-horse-permadeath)
- Round one's Cederskoog article (alert call, leader moves first, staggered followers, hit-location wound behaviour) remains the best herd reference; not re-read. [Game Developer](https://www.gamedeveloper.com/design/thehunter-call-of-the-wild---designing-believable-simulated-animal-ai)

### Inferences
- [inference] Scale real-hunting-sim numbers down to Minecraft: the ratio bow : rifle of about 1 : 4 matters more than the metres. A quiet weapon at 16-24 blocks and a rifle at 64-96 blocks keeps that ratio.

### Gaps
- No published radius for any weapon class from any developer. No Far Cry or MH hearing numbers. MH limp and enrage thresholds not retrieved.

## Flares, lights, fire and lasers as tools on creatures

### Takeaway
In the films a flare is a lure that redirects a big predator, and it can backfire. In the games found, flares attract dinosaurs rather than damage them.

### Cited Findings
- Jurassic Park (1993): flares are used to draw the T. rex; Grant lures it and throws the flare, Malcolm lights another and runs with it and draws the rex onto himself. Jeff Goldblum pitched the Malcolm beat. Confirms round one's unverified memory. [search] [Jurassic Park wiki Flares](https://jurassicpark.fandom.com/wiki/Flares), [SlashFilm](https://www.slashfilm.com/1307832/ian-malcolm-jurassic-park-hero-moment-suggested-by-jeff-goldblum)
- Jurassic Park III: Grant uses a flare gun on the Spinosaurus (round one: ignites spilled fuel). [search] [IMFDB JP III](https://www.imfdb.org/wiki/Jurassic_park_iii)
- JWE: ranger flares attract nearby dinosaurs (carried from round one, source page uncertain). [search] [vehicles guide](https://www.jurassicworldevolution.com/3/help/player-guides/vehicles-guide)

### Inferences
- [inference] A flare should override target choice for a few seconds (lure), with temperament deciding approach or avoid. It should follow the thrown or fired flare, and follow a player who holds one.

### Gaps
- No source found for laser pointers, flashlights or flash effects as creature tools, or for fire-as-deterrent numbers in games.

## Mounted and vehicle gunning against creatures

### Takeaway
References show vehicle gunners doing capture (dart cannon from a truck) and suppression (helicopter minigun), and ARK deliberately bans auto turrets on creature platforms.

### Cited Findings
- The Lost World draft: a "scissor rig" truck carries a hunter high in the back with a tranquilizer cannon; another hunter lassoes and winches the animal. [read, raw] [production draft](https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf)
- Jurassic World: an ACU gunner fires a pintle-mounted M134 from a helicopter at the Indominus; the sequence ends with the helicopter brought into the pterosaurs. Also a suppressed-shotgun-shaped "taser rifle" with shock charges at the muzzle, a custom net gun, and a UTS-15 shotgun used to draw attention. [search] [IMFDB Jurassic World](https://imfdb.org/wiki/Jurassic_World)
- ARK: auto turrets cannot be built on platform saddles (removed by patch for several creatures); platform saddles are excluded from the turret cap. [read] [ARK wiki Platform Saddle](https://ark.wiki.gg/wiki/Platform_Saddle)

### Inferences
- [inference] A mounted gun is strong but fixed in place or tied to a vehicle that dinosaurs can knock over. That trade is enough; it does not also need low damage.

### Gaps
- No Monster Hunter ballista or cannon damage, ammo or cooldown numbers (page not found). The ACU list comes from a search summary; no confirmed cattle prod.

## What do the Jurassic films show about tranquilizer speed and the Lindstradt?

### Takeaway
On page, the Lindstradt is a heavy silver air rifle with a CO2 canister under the barrel whose dart drops an animal before it feels it. The hunters' ordinary veterinary darts are slower: animals stagger and stay up.

### Cited Findings
All from the production draft, which differs from the released film. [read, raw] [The Lost World draft](https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf)
- Lindstradt: "heavy silver rifle", aluminum canister under the barrel, "subsonic ... impact-delivery dart", a cartridge row of filled containers with a yellow danger tag. Its load is a lethal toxin, and the animal is "down before it feels the prick of the dart". So it is not a tranquilizer in this draft. There is no antidote that would help.
- Hunters' darts: a darted animal staggers and fights to keep balance while crews rope it; a vet then injects a chosen, measured follow-up.
- Overdose in the story: "our veterinarian inadvertently sedated two hadrosaurs right into a coma"; another character answers that it depends on each animal's metabolism.
- Tembo's break-open tranquilizer rifle takes two dart cartridges; he loads while the rex closes from 40 yards and says "Please God work fast".
- Further background: in the novel the Lindstradt set is one pistol and three rifles with darts that take any compound. [search] [JP wiki novels page](https://jurassicpark.fandom.com/wiki/Lindstradt_Air_Gun/Novels)

### Inferences
- [inference] "Heavy silver rifle with under-barrel canister, bolt action" is a film-faithful dart rifle silhouette. A break-open two-shot is a distinct second dart gun idea (do not add art without the lead).

### Gaps
- No on-screen onset seconds for Jurassic World, Fallen Kingdom or Dominion. Fallen Kingdom has a mercenary darting Blue ([search](https://bobcanada92.blogspot.com/2018/07/it-came-from-cineplex-jurassic-world.html?m=1)); Dominion timing not found.

## Corrections and status of round-one items

### Takeaway
Most round-one game claims stand; a few are now stronger, and some remain unverified.

### Cited Findings
- Confirmed: Helldivers 2 table [read]; ARK Rex torpor base and narcotic no-rate-stacking [read]; MH rising threshold [read]; JWE large dinosaurs need more darts [read]; 1993 flare use [search]; MGS head shot near-instant [search]; Subnautica stasis exists with 6.5-30 s [search].
- Changed: DAN-Inject range is no longer a gap (manufacturer page, above). "Lindstradt darts act almost instantly" is right for the draft's lethal load, not for tranquilizer in general.
- Changed: ARK net size limit is Rex and larger, while Bola still holds Triceratops and Stegosaurus. Sources: ARK wiki links above.
- Still unverified: Primal Carnage values, theHunter numbers, Deep Rock Galactic armor, Dino Crisis, The Isle bleed, Left 4 Dead shove rules, Horizon ropecaster.

### Inferences
- [inference] Round one proposed "apex/giant immune" to nets and "no effect on large and apex" for stun. The lead has decided they do work, shorter. Those two round-one proposals are void. Round one's 900-1500 meter sizes and drain values were proposals, not findings.

### Gaps
- None beyond those listed per section.

## Proposals for Project Nublar (design suggestions, not findings)

All numbers here are PROPOSALS [inference] and need tuning in play.

**Sleep meter and overdose**
| Species | Darts to sleep | Meter (1 dart = 100) | Drain while asleep (full to wake) |
|---|---|---|---|
| Velociraptor, Dilophosaurus, Gallimimus | 1-2 | 150 | 2-3 min |
| Triceratops | 5 | 500 | 4 min |
| T. rex | 6 | 600 | 4 min |
| Brachiosaurus | 10 | 1000 | 5 min |
- Head or neck x1.5 (matches the existing hitboxes). Meter drains about 2% of max per second while awake, starting 6 s after the last dart. Collapse 1-3 s after full, with droop, stagger, then down.
- Meter shows a target band: **100% asleep, 100-130% safe margin (longer sleep), above 130% overdose**. Show it as a red zone on the dart scope or vet readout. Show a tell (laboured breathing sound) on entering the zone. Then damage health slowly, do not kill at once, and let an antidote or vet action stop it.
- A top-up dart at under 25% remaining sleep is safe. Already-fired darts still in flight or acting should be shown in the meter, so a player is not punished for delay.
- No repeat tolerance within one capture. Optional +20% meter per knockout that game day, capped at +60%.

**Stun and net (lead: giants yes, shorter)**
| Class | Net hold | Electric stun |
|---|---|---|
| Small | 12 s | 4 s |
| Triceratops / T. rex | 5 s | 2 s |
| Brachiosaurus | 3 s | 1.5 s |
- Repeat within 60 s: 100%, 70%, 45%, then floor 25% (never below 1 s). Reset after 60 s clear.
- Damage on a netted animal shortens the hold (Horizon rule). A giant in a net is slowed and cannot charge rather than frozen.
- The taser rifle and rod should need 1 hit on small and 2-3 charged hits on large, so entry cost and duration both scale.

**Ordinary guns against dinosaurs (body hits, head x1.5 already applies)**
| Class (health) | Pistol/shotgun pellets | Rifle | Heavy rifle / slug | Rocket |
|---|---|---|---|---|
| Small (35-40) | 8 / 2 blasts close | 8 | 3 | 1 |
| Triceratops (140) | 60 / 12 | 50 | 18 | 3 |
| T. rex (155) | 60 / 12 | 50 | 18 | 3 |
| Brachiosaurus (300) | 120 / 25 | 100 | 36 | 5 |
- This needs a per-class multiplier on gun damage (small arms roughly 40-50% on large and giant, heavy rounds near 100%). Prefer the mod's existing defense or armor mechanism if it can do this; check before writing new code.
- M134: keep the per-bullet value of a rifle, limit with spin-up, movement slow, heat or ammo cost, and no extra stagger on large animals.
- Netherite: compare against vanilla netherite sword and bow when tuning PvE, and against netherite armor for PvP, so guns neither replace nor lose to them. This pass did not measure those values.

**Hearing and herds**
| Weapon | Radius |
|---|---|
| Dart, air rifle, net gun | 20 blocks |
| Taser, electric rod | 8 blocks |
| Pistol | 48 blocks |
| Shotgun, rifle, minigun | 80 blocks |
| Grenade, rocket, flare burst | 112 blocks |
- One noise event per shooter per burst. Herd decides once; leader reacts, others follow 0.5-2 s later. Alert call first at the outer half of the radius, flee or face at the inner half. Triceratops faces and guards; small species scatter; T. rex investigates then charges.

**Flare and light**
- Flare: lure for about 10 s with a lit marker; predators approach, herbivores avoid. A held flare makes the holder the target.
- Do not add flashlight or laser creature effects without a reference or the lead asking.

**Mounted guns**
- Allow dart and net firing from vehicles and mounts (the Lost World capture truck). Mounted M134 is faster-spinning and steadier than the carried one but cannot move; dinosaurs can knock the mount's gunner off.

**Animation note**
- Sleep, stagger, net struggle and collapse need clips. Agents make no new clips; check which exist and put the rest on the artist's list.
