# Guns and non-lethal tools against large creatures (PvE, capture, asymmetric PvP)

Research date: December 2026. "(search)" means the fact comes from a search-result summary; the page itself was not opened or could not be fetched (fandom wikis, dododex and monsterhunterwiki returned 402/403). Treat (search) facts as medium or low confidence. Numbers under "Inferences" marked PROPOSAL are design suggestions, not sourced facts.

## Which sedation model is the most fun and readable, and what numbers does it use?

### Takeaway
ARK's torpor meter is the best documented and most legible model: each hit adds a fixed amount (part instant, part over 5 s), the meter drains at a per-species rate that rises with level, and the animal drops when full and wakes at zero. Monster Hunter adds the two rules ARK lacks: tolerance rises after each success, and capture requires weakening the animal first.

### Cited Findings

ARK (Survival Evolved values)
- Torpor multipliers on weapon damage: tranq arrow 2x instant + 2.5x over 5 s; tranq dart 6x + 2.5x over 5 s; shocking dart 12x + 5x over 5 s; tranq spear bolt 4x + 4.5x over 5 s; wooden club 3.75x; electric prod flat 500. Decay pauses while a torpor-adding effect is active; wake at 0; headshots raise damage and torpor by a target-dependent amount; saddle armor reduces torpor taken — [ark.wiki.gg Torpidity](https://ark.wiki.gg/wiki/Torpidity)
- Tranq dart: fired from the Longneck Rifle, 26 damage, 221 torpor total at 100% weapon quality, of which 65 over 5 s; a second dart during the tail extends duration and does not stack a new effect — [ark.wiki.gg Tranquilizer Dart](https://ark.wiki.gg/wiki/Tranquilizer_Dart)
- Narcotic top-up: 40 torpor over 8 s; Narcoberry 7.5 over 3 s; stacking extends duration, not rate — [ark.wiki.gg Torpidity](https://ark.wiki.gg/wiki/Torpidity)
- Rex: torpor 1550 base, +93 per level; head x1.5 damage; flees once torpor is high — [ark.wiki.gg Rex](https://ark.wiki.gg/wiki/Rex)

| Rex level | Drain /s | Full to empty | Tranq darts | Shocking darts | Bow tranq arrows |
|---|---|---|---|---|---|
| 1 | 0.73 | 35:37 | 8 | 4 | 18 |
| 30 | 1.21 | 58:46 | 20 | 10 | 48 |
| 90 | 1.91 | 86:09 | 45 | 23 | 110 |
| 150 | 2.51 | 102:38 | 70 | 35 | 172 |

Source: [ark.wiki.gg Rex](https://ark.wiki.gg/wiki/Rex) (wiki calls these optimal-case)
- Drain begins about 6 s after a hit, so the advised firing rhythm is one shot per 5 s — [Dododex knockout guide](https://help.dododex.com/en/article/how-to-knock-out-a-dinosaur-in-ark-survival-evolved) (search)

Monster Hunter
- Status is a buildup threshold; after the effect ends the threshold rises, so each repeat needs more; some monsters are immune — [Icy Veins status effects](https://www.icy-veins.com/monster-hunter-wilds/status-effects), [Kiranico MHW guide](https://mhworld.kiranico.com/guide/understanding-monster) (search)
- Buildup also decays on a timer (the wiki data model is initial threshold, max threshold, decay amount, decay interval) — [MH wiki template](https://monsterhunterwiki.org/wiki/Template:MHWildsStatusData) (search). One unverified guide gives decay of 5 per 10 s — [Switchblade Gaming](https://www.switchbladegaming.com/monster-hunter-wilds/status-effects-guide/) (search, low confidence)
- Capture: damage until weak, trap (shock or pitfall/vine), then tranq bombs; a skull icon by the minimap marker shows readiness; if 3 tranq bombs fail it is not weak enough; limping off to sleep is another readiness sign; capture and kill give different rewards — [NME](https://www.nme.com/guides/gaming-guides/monster-hunter-wilds-capture-monsters-3842610), [GamesRadar](https://www.gamesradar.com/games/monster-hunter/monster-hunter-wilds-capture-traps) (search)

Other sedation and stun models
- MGS3/Peace Walker: tranq to head (or heart/groin) is instant sleep; body shots take longer — [Peace Walker / MGS wiki](https://metalgear.fandom.com/wiki/Little_Joe), [Game8 MGS Delta](https://game8.co/games/Metal-Gear-Solid-Delta-Snake-Eater/archives/549624) (search, attribution between these pages uncertain)
- Primal Carnage: Extinction dart gun: damage 10→15, stamina removed per dart 15→25 (Survival update); full "tranquilized" state lasts 3 s, extendable by more darts; on exit the dinosaur regains 1/4 stamina — [SteamDB patch notes](https://steamdb.info/patchnotes/10115718) (search)
- Jurassic World Evolution 2/3: large dinosaurs need several darts; asleep until a timer ends; hit location does not matter (player report) — [Frontier forum](https://forums.frontier.co.uk/threads/could-the-effectiveness-of-tranquilizers-and-medical-darts-take-the-dinosaurs-anatomy-into-consideration.598607) (search). JWE3: a Capture Team darts from a helicopter, can be auto-tasked by security cameras, then a transport order moves the sleeper — [TheGamer](https://www.thegamer.com/jurassic-world-evolution-3-how-to-tranquilize-and-move-dinosaurs-guide/). JWE3 has upgrade-gated species and Stimulant Darts to wake — [official guides](https://www.jurassicworldevolution.com/en-US/3/help/player-guides/operations-guide) (search)
- Jurassic Park: Operation Genesis: first-person helicopter darting of escapees — [MobyGames](https://www.mobygames.com/game/8748) (search)
- Planet Zoo: vets dart escaped animals with a scoped tranq rifle; vet staff shortage is the pressure — [PC Gamer via Magzter](https://magzter.com/es/stories/Technology/PC-Gamer-US-Edition/Planet-Zoo) (search)
- Dino Crisis: tranq darts put a dinosaur to sleep for a variable time; darts can be crafted up into rare one-shot poison darts — [Giant Bomb](https://www.giantbomb.com/wd/3030-11917), [Dino Crisis wiki](https://dinocrisis.fandom.com/wiki/Dino_Crisis/gameplay) (search). Dino Crisis 2 Large Stungun: shock, then hit with the main weapon during recovery — [Dino Crisis wiki](https://dinocrisis.fandom.com/wiki/Large_Stungun) (search)

Real-world darting (timing only)
- Drug onset signs in order: half-closed eyes, drooping ears, lip licking, head sway, whole-body sway. Animals may run significant distances first; very excited animals may not go down; neck hits act faster than hindquarter hits; avoid head, front of neck, chest, belly, lower legs; anaesthesia commonly lasts at least 30 min; air-powered (not explosive-charge) systems under 50 lb — [NY/Cornell CWHL quick guide 2025](https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf)
- Partial effect: wait 10-15 min before a booster (often 50% dose); no effect at all after 20 min means the dose did not go in; repeat boosters of 33-50% can hold an animal for hours; one drug's induction takes up to 20 min — [Wyoming G&F immobilization handbook](https://wgfd.wyo.gov/sites/default/files/content/PDF/Wildlife/Handbook-BioTechniques/A08-Immobilization.pdf)
- Dart failure is real: one elk study had 65% overall Pneu-Dart efficacy — [Penn State](https://pure.psu.edu/en/publications/efficacy-of-immobilizing-free-ranging-elk-with-telazol-and-xylazi/) (search)

Stun, net, rope, stasis
- ARK Rex fear roar (stun model with anti-chain rule): 3 s stun, targets with drag weight 200 or less and lower level; targets stunned in the past 6 min are immune — [ark.wiki.gg Rex](https://ark.wiki.gg/wiki/Rex)
- Primal Carnage net gun: holds a dinosaur briefly, then it breaks free; fully locks small dinosaurs (Trapper finishes with knife), clamps large jaws (T. rex); nearby dinosaurs can free an ally by biting it or (Tyrants) walking over it; Cryolophosaurus acid breaks a net in about 1 s; can net flyers. No exact hold time found — [PC wiki Trapper](https://primalcarnage.fandom.com/wiki/Trapper), [PC:E forum](https://steamcommunity.com/app/321360/discussions/0/624076850992767972) (search; wiki is original game)
- Horizon Zero Dawn Ropecaster: max 90 s immobilization, shortened by each attack on the target — [Horizon wiki Ropecaster](https://horizon.fandom.com/wiki/Ropecaster) (search). Tear accumulated on a roped part can rip the part off and lose that rope; difficulty changes tie duration — [2017 Reddit explainer](https://lr.us.psf.lt/r/horizon/comments/6oc83g/how_tear_works/dkgisln/?context=3) (search, old)
- Subnautica Stasis Rifle: charge longer for larger radius and longer freeze; Reaper Leviathan must be hit in the head — [Subnautica wiki](https://subnautica.fandom.com/wiki/Stasis_Rifle) (search)

### Inferences
- Readability comes from: one visible meter, a fixed per-dart amount, a short delay before drain, and staged tells before collapse (the vet sequence maps directly to stages: droop, stagger, sit, down).
- Real timing (5-20 min) is unusable in play; compress to seconds and keep the stages.
- PROPOSAL (mass-scaled torpor meter). Meter max by size class: small (Dilophosaurus, raptor) 100; medium (Gallimimus-size to Ankylosaurus) 250-400; large (Triceratops) 600; apex (T. rex) 900; giant (Brachiosaurus) 1500. Dart = 100 (60 instant, 40 over 5 s); dart rifle reload/bolt about 3 s. That gives 1 / 3-4 / 6 / 9 / 15 darts body; head or neck x1.5.
- PROPOSAL (states). 0-50% normal; 50% drowsy (speed -25%, sways); 80% groggy (speed -60%, cannot sprint or charge); 100% collapses after 1-2 s. Decay starts 6 s after last hit at about 2% of max per s while awake; asleep it empties over 3-8 min by size, so transport is a timed job. Top-up dart while asleep resets the timer.
- PROPOSAL (overdose and tolerance). A dart into an already-asleep animal above 100% + 30% margin costs health (gives a reason not to spam, and a vet/monitor role). Each knockout within a game day raises meter max by 25%, max +75%.
- PROPOSAL (aggression before sleep). First hit enrages or panics by temperament; rage lasts until the 80% stage. This preserves danger in the darting window.
- PROPOSAL (stun). Taser/rod: interrupt 1-3 s on small, 0.5 s flinch on medium, no effect on large and apex except a pain reaction that can turn a charge at low chance; diminishing returns 100% / 50% / 25% then 30 s immunity (mirrors ARK's immunity window).
- PROPOSAL (net). Full root only on small; on medium slows and blocks bite; apex/giant immune. Hold 8-12 s, shortened by damage taken (Horizon rule), broken early by pack mates (Primal Carnage rule). Net holds pair with darts, like MH trap then tranq.

### Gaps
- No verified numbers for Monster Hunter sleep/paralysis thresholds, tolerance increments, or wake-up damage bonus.
- No JWE1-3 dart counts or sleep durations; nothing confirmed for Jurassic World: Aftermath, Jurassic Park (Telltale), Jurassic World Survival, Prehistoric Kingdom vet mechanics, Far Cry tranq darts, or Pokémon Legends capture.
- MGSV-specific sleep delay not verified. RDR2 sedative ammo: only player opinion that it does little ([Steam thread](https://steamcommunity.com/app/1174180/discussions/0/3762229949250769516), search).
- No sourced dart velocity or effective range for Pneu-Dart or DAN-Inject; the "5-15 min onset" figure in the brief is consistent with but not directly stated by the two handbooks.

## How do games scale gun effectiveness across small vs huge creatures without making either trivial?

### Takeaway
Big creatures are not just bigger health bars: games gate damage by armor class or ammo class, open weak points by breaking parts or knocking the creature over, and scale stagger and status durations by size. Small creatures stay threatening through speed, numbers and pounces.

### Cited Findings
- Helldivers 2 (wiki math checked at version 1.001.001, likely dated): armor AV0-10 vs penetration AP0-10; AP>AV 100% damage, AP=AV 65%, AP<AV 0 (ricochet); shallow impact angles lower AP; parts have a durability % that blends normal and durable damage: dmg = std x (1 - d) + durableDmg x d; explosions count as 100% durable and drop 1 AP in the outer radius — [helldivers.wiki.gg Damage](https://helldivers.wiki.gg/wiki/Damage)
- Helldivers 2 Charger: head 1200 HP at 75% durable, torso plate 800; rear and exposed leg flesh are weak spots any gun can hurt — [helldivers.wiki.gg Charger](https://helldivers.wiki.gg/Charger) (search; values change by patch)
- Deep Rock Galactic: light armor shatters at once to armor-break ammo, some plates never break but have a weak spot and are explosive-vulnerable; weak points about 2-3x — [Supercheats DRG](https://www.supercheats.com/deep-rock-galactic/walkthrough/enemy-armor-and-weakpoints) (search)
- theHunter: CotW: ammo is rated for animal classes (e.g. 12ga birdshot class 1, buckshot 2-5, slug 4-8); penetration decides how many organs a shot reaches; wrong-class ammo lowers trophy rating — [Epic store weapon pack](https://store.epicgames.com/p/thehunter-call-of-the-wild-thehunter-call-of-the-wild-multicoverage-weapon-pack-a02913), [Nexus article](https://www.nexusmods.com/thehuntercallofthewild/articles/95) (search)
- theHunter: CotW: hit animations and flee distance differ by body part hit, so the player reads spine vs heart vs lung — [Game Developer, Cederskoog](https://www.gamedeveloper.com/design/thehunter-call-of-the-wild---designing-believable-simulated-animal-ai)
- Monster Hunter: each part has its own HP pool; emptying it causes flinch/trip and then refills; a part break always flinches — [Steam MHW thread](https://steamcommunity.com/app/582010/discussions/0/3007808519559550578), [Fextralife Partbreaker](https://monsterhunterworld.wiki.fextralife.com/Partbreaker) (search; Partbreaker skill adds 30% to break damage)
- Horizon: "Tear" is a separate stat that strips armor and components; status durations are longer on larger machines (Burning/Frozen 10 s on small) — [Horizon wiki Damage](https://horizon.fandom.com/wiki/Damage) (search)
- Second Extinction: weak points glow/highlight; T. rex throat is weak and sustained minigun fire there keeps it stunned; some dinosaurs must be knocked over to expose the belly — [TheGamer T-rex guide](https://www.thegamer.com/second-extinction-t-rex-guide/), [Supercheats](https://www.supercheats.com/second-extinction-cheats-tips) (search)
- Exoprimal: boss weak points shown by yellow damage numbers; stun grenades work on large dinosaurs (a double-hit bug on large ones was patched) — [Gideon's Gaming](https://gideonsgaming.com/exoprimal-tips-tricks-guide/) (search)
- Subnautica: stasis only takes on the Reaper's head — [Subnautica wiki](https://subnautica.fandom.com/wiki/Stasis_Rifle) (search)
- The Isle Evrima: bleed ticks even when still; resting slows or starts healing it and mud wallowing stops it (guides from one hosting company disagree) — [XGamingServer combat guide](https://xgamingserver.com/blog/the-isle-evrima-combat-guide/) (search, low confidence)
- Left 4 Dead 2: Charger and Tank resist the survivor shove; melee fatigue starts after the 7th consecutive swing — [L4D wiki Melee](https://left4dead.fandom.com/wiki/Melee) (search)

### Inferences
- The common recipe: (1) armor/ammo class so small rounds bounce or do reduced damage on giants; (2) weak points (head, throat, belly) that reward aim or a setup; (3) per-part stagger pools so focused team fire causes a visible reaction, then resets; (4) size-scaled status duration and immunity.
- PROPOSAL (classes). Creature armor 1-4: 1 raptor/Dilophosaurus, 2 medium, 3 Trike/T. rex, 4 frill/osteoderms and Brachiosaurus bulk. Gun penetration 1-4: .50 pistol and SPAS buckshot 2; M16A2/SIG 552/M134 2; Marlin .45-70 and shotgun slug 3; AT4 4. Above armor 100%, equal 65%, below 15-20% (not zero; zero reads as a bug in Minecraft).
- PROPOSAL (stagger). Each multipart hitbox gets a stagger pool (about 15% of max HP); empty = flinch 0.5-1 s and cancel charge; pool refills with +50% size. Small dinosaurs flinch on almost every heavy hit; apex only on focused head or leg fire.
- PROPOSAL (M134 vs giants). Penetration 2 keeps the minigun a crowd tool; spin-up, overheating and player slowdown stop it from solving T. rex alone.

### Gaps
- No dino-specific bleed numbers for Path of Titans; no Evrima weight-class bleed figures.
- No Destiny or Borderlands raid-boss crit/stagger data and no Dying Light stagger data collected (assumed covered by general shooter researchers, not verified).
- No Turok or Primal Carnage health/damage tables found.

## What makes asymmetric human-with-guns vs dinosaur PvP balanced (Primal Carnage)?

### Takeaway
Primal Carnage relies on role interdependence: each human class has one job (trap, heavy damage, scout, fire, marksman/dart), dinosaurs have grab/pounce moves that only teammates can interrupt, and dinosaurs can help each other against nets. Reviews and players report it was never fully balanced, so copy the structure and not the numbers.

### Cited Findings
- Human classes: Trapper (net gun), Commando (machine gun + grenade launcher, anti-large), Scientist (dart/tranq), Pathfinder (flare gun), Pyromaniac; each has a class backup such as Desert Eagle, flare gun or dart gun — [Steam thread](https://steamcommunity.com/app/321360/discussions/2/1698293255134457594), [Giant Bomb](https://www.giantbomb.com/games/3030-29981/) (search)
- Net beats small predators, only hinders Tyrants (jaws shut); dino allies free each other; Cryolophosaurus is a hard counter — [PC wiki Trapper](https://primalcarnage.fandom.com/wiki/Trapper) (search)
- Teammates rescue a grabbed human by shooting the raptor or the Pteranodon's wings — [PC review thread, Level1Techs](https://forum.level1techs.com/t/primal-carnage-review/287) (search)
- Dart gun works on dinosaur stamina (25 per dart after buff), 3 s tranquilized state, 25% stamina refund on exit — [SteamDB](https://steamdb.info/patchnotes/10115718) (search)
- PC: Extinction reception: reviews criticised competitive balance; PS4 Metacritic 46, Steam user reviews Very Positive — [TheSixthAxis](https://www.thesixthaxis.com/?p=257319), [OpenCritic](https://opencritic.com/game/1940/primal-carnage-extinction) (search)
- Players: human firepower felt very weak; Trapper "probably the only balanced class" — [Steam discussion](https://steamcommunity.com/app/321360/discussions/0/1696048879956012228) (search, anecdotal)

Keeping big creatures threatening
- ARK: Rex fear roar stuns smaller targets for 3 s; high-level torpor requirements force many darts (8 at L1, 70 at L150) — [ark.wiki.gg Rex](https://ark.wiki.gg/wiki/Rex)
- Primal Carnage: a reload can jam a rescue (players report net reload timing as a risk) — [PC:E forum](https://steamcommunity.com/app/321360/discussions/0/412448792358071152/) (search)

### Inferences
- Levers: hard counters on both sides, team rescue windows, stamina as the dinosaur's resource (non-lethal tools attack stamina, lethal tools attack health), single-shot or slow-reload control tools.
- PROPOSAL (PN). Against PvE and player dinosaurs: dart and net guns are low-capacity (1-4 rounds) with 2.5-4 s reloads; AT4 single use; minigun slows the carrier. Threat preservation: charge attacks knock back and interrupt reload; enraged dinosaurs ignore flinch for a few seconds; raptors attack from flanks while one holds attention.

### Gaps
- No numeric class HP, net hold time, or damage values for Primal Carnage; no dev post-mortem or GDC talk on its balance.

## How should animals react to gunfire and being hit to feel alive?

### Takeaway
Use staged awareness (calm, alert with a warning call, flee or charge), differ reactions by species temperament and by hit location, and spread alarm through the herd. Flares and bait work as lures.

### Cited Findings
- theHunter: CotW: senses push an animal into an Alert state with an alarm call that warns the herd and tells the player they are noticed; herd leader moves first and others follow after finishing their action (no synchronized movement); wound animation and flee distance depend on body part — [Game Developer, Cederskoog](https://www.gamedeveloper.com/design/thehunter-call-of-the-wild---designing-believable-simulated-animal-ai)
- theHunter player reports: flee usually 70-100 m, rarely over 150 m unless spooked twice; injuring one herd member sends the herd running; gunshot hearing reports conflict (no reaction at 250 m+ vs bolting at half a mile) — [Steam discussion](https://steamcommunity.com/app/518790/discussions/0/1318836262660121112) (search, anecdotal)
- Far Cry 4: species have one of three temperaments (passive ignore or flee); thrown bait attracts and distracts, and can draw predators — [Gamepressure FC4 hunting](https://www.gamepressure.com/farcry4/hunting/zc6d99) (search). Far Cry 3 buffalo scatter at gunfire — [Prima FC3](https://primagames.com/eguides/far-cry-3-with-interactive-map-eguide/essentials/the-basics/hunting) (search)
- ARK: Rex flees once torpor is high — [ark.wiki.gg Rex](https://ark.wiki.gg/wiki/Rex)
- Monster Hunter: a weakened monster limps off to sleep and recover — [GamesRadar](https://www.gamesradar.com/games/monster-hunter/monster-hunter-wilds-capture-traps) (search)
- Jurassic World Evolution ranger jeep: horn startles nearby dinosaurs; flares attract nearby dinosaurs to the flare location — [JWE wiki](https://jurassicworld-evolution.fandom.com/) and [official vehicles guide](https://www.jurassicworldevolution.com/3/help/player-guides/vehicles-guide) (search, exact source page uncertain)
- Real animals: darted free-ranging animals may run long distances before the drug acts; excited ones may not go down — [Cornell quick guide](https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf)

### Inferences
- PROPOSAL (reaction table). Gunshot: a single noise event per gun burst (not per bullet), radius about 32 blocks dart/air rifle, 64 rifles/shotguns, 96 AT4. Herbivores: alert call, then herd follows the leader with 0.5-2 s random delays, or bulls (Triceratops) face and guard. Small predators: scatter, then circle back. Apex: investigate, then charge. Giants: ignore distant shots, move away when hit.
- PROPOSAL (hit reactions). Additive flinch by hit part; below 30% HP, limp and retreat; herd mate hit = herd alarm; enrage instead of flee for aggressive temperament or cornered/young-nearby.
- PROPOSAL (performance, 100 fps floor). Coalesce noise events per shooter per 0.5 s; one herd-level decision shared by members; torpor and stagger as a few numbers per entity ticked only when non-zero.
- Sleep, collapse, net struggle and limp need animation clips. Project rules say agents make no new clips, so the plan must check which clips exist or put them on the artist's list.

### Gaps
- No documented AI reaction rules found for JWE, Trespasser, The Isle, or RDR2; no Horizon or Monster Hunter GDC talk was retrieved.

## What do Jurassic Park/World films and novels show for each gun kind?

### Takeaway
The films give clear silhouettes (SPAS-12 for Muldoon and InGen hunters, scoped Lindstradt air rifle, flares for the rex, stun guns/prods as close-range props), but I found no reliable source for tranquilizer onset times on screen or in the novels.

### Cited Findings
- Jurassic Park (1993): Franchi SPAS-12 is the main shotgun (Muldoon); M16A2 carried by InGen guards — [IMFDB Jurassic Park](https://www.imfdb.org/wiki/Jurassic_Park_%281993%29) (search)
- The 1993 stun guns were non-functioning custom props built from Mares spear guns — [JP wiki Stun Gun](https://jurassicpark.fandom.com/wiki/Stun_Gun) (search)
- The Lost World (1997): "Lindstradt air rifle" prop based on an Anschutz 1913 Super Match, thread-on barrel, Bushnell HOLOsight, used by Eddie Carr; hunters carry SPAS-12s with Surefire weapon lights; Roland Tembo uses a .600 Nitro Express double rifle — [IMFDB The Lost World](https://www.imfdb.org/wiki/Lost_World:_Jurassic_Park,_The) (search)
- The Lost World: Tembo, lacking his rifle ammunition, uses a tranquilizer gun on the adult T. rex — [TV Tropes](https://tvtropes.org/pmwiki/pmwiki.php/Film/TheLostWorldJurassicPark), [Dino wiki](https://dino.fandom.com/wiki/The_Lost_World:_Jurassic_Park) (search)
- Jurassic Park III: Grant fires an Olin flare gun at the Spinosaurus, igniting spilled fuel — [IMFDB Jurassic Park III](https://www.imfdb.org/wiki/Jurassic_park_iii) (search)
- Jurassic World (2015): Claire knocks a Dimorphodon off Owen with his tranq gun and empties a magazine of darts into it — [TV Tropes](https://tvtropes.org/pmwiki/pmwiki.php/Film/JurassicWorld) (search)

### Inferences
- From general film knowledge, not verified in this research (confirm before quoting): Grant and Malcolm use hand flares (not a flare gun) to lure the rex in the 1993 paddock attack; Muldoon loads a SPAS-12 against raptors; in Jurassic World the ACU uses electric prods and non-lethal launchers against the Indominus and fails, then dies; the Lindstradt darts act almost instantly in The Lost World novel/film.
- Design reading: in the franchise, stun and non-lethal tools are inadequate against apex animals, flares are a lure and not a weapon, and darting is fast on screen. That supports size immunity for stun, a flare that pulls aggro, and compressed onset times.

### Gaps
- Lindstradt fandom page and novel details could not be retrieved (HTTP 402); one search on the novel's dart onset was refused by the search tool and was not retried. No on-screen onset seconds sourced. No source for the 1993 flare scene, ACU gear, or Trespasser weapon behaviour.
