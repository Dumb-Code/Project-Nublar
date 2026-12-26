# Creature combat numbers: how games tune guns and status tools against large creatures

Tags: [read] = page or file fetched this round (WebFetch returns a small-model extraction of the page); [search] = search-result summary only, weaker; [computed] = my arithmetic; [inference] = my reading.

Refused fetches, not retried or worked around: monsterhunterwiki.org (403), mhworld.kiranico.com/en/guide/status (403), fandom.com pages (402), wiki.tripwireinteractive.com (403), wiki.killingfloor2.com (403), developer.valvesoftware.com (403), gameslantern.com article (403). Numbers from those sites below come only from search summaries. graphify-out/graph.json does not exist, so the repo was searched with grep.

## Our animals (repo values)

### Takeaway
The brief's health list is right for 4 species; Dilophosaurus and Gallimimus are 40. "defense" is put straight into the vanilla ARMOR attribute, scaled by genes and growth.

### Cited Findings
Source: `/home/user/Project-Nublar/common/src/main/resources/data/projectnublar/species/*.json` [read]. `speed` is a stat that does not set body speed (the files say so); walk/run speeds are under `movement`, not read here.

| Species | max_health | defense | speed stat | adult_mass_kg | weight_class | attack_damage | flee_or_stand | group |
|---|---|---|---|---|---|---|---|---|
| Velociraptor | 35 | 4 | 0.65 | 425 | light | 8 | stands_or_retreats | 3-6 |
| Gallimimus | 40 | 2 | 0.75 | 600 | light | 3 | flees | 6-12 (band up to 24) |
| Dilophosaurus | 40 | 3 | 0.55 | 400 | medium | 6 | stands_or_retreats | 1-3 |
| Triceratops | 140 | 14 | 0.35 | 6940 | heavy | 13 | stands | 4-6 |
| T. rex | 155 | 12 | 0.5 | 3820 | heavy | 16 | stands_or_retreats | 1-2 |
| Brachiosaurus | 300 | 10 | 0.25 | 56400 | titanic | 12 | defends | 3-5 |

- ARMOR base value = `stats.defense() * genes.factor(DEFENSE) * attackShare` (`entity/dinosaur/GenomeEffects.java` about line 222-227), so individuals differ from the table [read].
- The T. rex head hit part has damage multiplier 1.5 (`entity/dinosaur/carnivore/TyrannosaurusRexEntity.java:116`); other species' parts were not checked [read].
- A `behaviour.hearing` factor (0 to 2, default 1.0) already exists and scales the distance at which a species hears (`api/dinosaur/SpeciesData.java` about line 744-773) [read].

### Inferences
- [inference] The existing `hearing` factor is the place for per-species hearing; per-weapon radius only needs to be a property of the sound or noise event.

### Gaps
- I did not check whether dinosaurs get armour toughness (grep found no ARMOR_TOUGHNESS use, so likely 0).

## Q1. Time-to-kill and shots-to-kill for small, medium, large and boss creatures

### Takeaway
Monster Hunter hunts run roughly 10-22 minutes and health rises sub-linearly with players (about 1x/1.6x/2x/2.3x). Vanilla armour makes weak guns very poor against our big animals: a 6-damage gun needs 41 body hits on the T. rex, a 30-damage gun needs 6.

### Cited Findings
Hunt length and scaling
- Journalists put Monster Hunter Wilds quests at about 10-20 minutes; no developer target was found [search] ([GameRant](https://gamerant.com/how-long-it-takes-to-beat-monster-hunter-wilds-length-mh-high-rank-quest/)).
- Director-quoted clear times of 11:16 (Great Izuchi) and 21:57 (Mizutsune), game not confirmed in the snippet [search] ([Destructoid](https://www.destructoid.com/?p=264074)).
- Wilds community-measured monster HP by party: 100% / 163% / 200% / 234% for 1-4 players; not published by Capcom [search] ([Switchblade](https://www.switchbladegaming.com/monster-hunter-wilds/multiplayer/), [Steam](https://steamcommunity.com/app/2246340/discussions/0/596279819757457856/)). Players report monster damage does not scale with party size.
- EDF 5: enemy health about 2.0x for 2-3 players and 2.64x for 4 (conflicting community figures) [search] ([Steam](https://steamcommunity.com/app/1007040/discussions/0/4329727351233375968)).

Boss health pools
- Helldivers 2 Charger: 2,400 main health, armour class AV4; head 1,200; unarmoured butt 950; rear-leg flesh 800 (light). Bile Titan: 6,500 main, head 1,500, underside 4,000 (light) [read] ([Charger](https://helldivers.wiki.gg/wiki/Charger), [Bile Titan](https://helldivers.wiki.gg/wiki/Bile_Titan)).
- Left 4 Dead 2 Tank: 3000 Easy, 4000 Normal/Survival, 6000 Versus, 8000 Advanced/Expert [search] ([wiki](https://left4dead.fandom.com/wiki/The_Tank)); one guide lists Advanced 6000.
- Killing Floor 2 (guide dated 2018, marked removed by Steam; Normal/Hard/Suicidal/HoE) [read] ([ZEDs in numbers](https://steamcommunity.com/sharedfiles/filedetails/?id=444647945)):
  - Scrake body 935/1100/1210/1210 solo, 2758/3245/3569/3569 for 6 players; head 510-660 solo.
  - Fleshpound 1125/1500/1650/1800 solo, 3318-5310 for 6; head 487-715 solo.
  - Hans Volter 5268-6752 solo, 25023-32072 for 6. Patriarch 2812-5212 solo, 9842-18242 for 6.
  - Scrake health gains 39% per extra player; a HoE Scrake goes from 1210 (1p) to about 4709 (10p) [read] ([community sheet](https://docs.google.com/spreadsheets/d/1GDpg2mN1l_86U_RaDug0glFx8cZCuErwxZLiBKl9SyY/edit)).
- Deep Rock Galactic: Praetorian 750-800 base, Dreadnought 5,000 main + 1,700 shell, both scaled by player count and hazard [read] ([Praetorian](https://deeprockgalactic.wiki.gg/wiki/Glyphid_Praetorian), [Dreadnought](https://deeprockgalactic.wiki.gg/wiki/Glyphid_Dreadnought)).
- Darktide Damnation monstrosities: sources conflict (32,000 / 35,000 / 60,000) [search] ([Gameslantern](https://darktide.gameslantern.com/enemies/plague-ogryn)).

Weak points and part multipliers
- MHW hitzones (percent of attack that lands, cut/impact/shot) [read] ([MHWorldData](https://raw.githubusercontent.com/gatheringhallstudios/MHWorldData/master/source_data/monsters/monster_hitzones.csv)):
  - Rathalos head 65/70/60, body 25/25/20, wing 50/45/40, leg 35/35/30, tail 45/40/35.
  - Rathian head 70/75/65, body 35/30/25.
  - Great Jagras head 80/85/75, body 50/45/40, inflated stomach 90/95/85.
  - Diablos head 45/63/40, back 24/42/35, wing 40/30/60.
  - The same file gives a stun ("ko") factor of 100 on heads (horn too for Diablos) and 0 elsewhere.
- DRG Dreadnought: front armour takes x0 and cannot be broken; exposed abdomen x2; the shell regrows after about 25-35 s or a 30% health loss [read] ([wiki](https://deeprockgalactic.wiki.gg/wiki/Glyphid_Dreadnought)).
- ARK: Rex head x1.5 (ASA), Triceratops head x0.15 (the frill is armour) [read] ([Rex](https://ark.wiki.gg/wiki/Rex), [Triceratops](https://ark.wiki.gg/wiki/Triceratops)).
- Monster Hunter fixed weapons (player reports only): cannon about 450 per shot, dragonator about 3300 per spike [search] ([Steam](https://steamcommunity.com/app/582010/discussions/0/2966141980969532017/)).
- Evolve health/armour bars at stages 1/2/3: Goliath armour 10, health 5/8/11; Kraken 8, 5/8/10; Wraith 5, 4/6/8 [search] ([CheatCC](https://www.cheatcc.com/?p=96724)).
- Path of Titans T. rex: 6,500 health, 5,800 kg, base bleed 10 (community sheet, undated) [search] ([sheet](https://docs.google.com/spreadsheets/d/1LNIsS0NXxledmO4sYN8v7dmx5AnHIslJloyhKI9kKv8)).

Vanilla 26.2 rules (decompiled with the Minecraft modding tool) [read]
- `net.minecraft.world.damagesource.CombatRules`: `toughness = 2 + T/4`; `realArmor = clamp(A - D/toughness, 0.2*A, 20)`; `damage = D * (1 - realArmor/25)`. A weapon item can change the armour fraction through `EnchantmentHelper.modifyArmorEffectiveness`.
- `LivingEntity.hurtServer`: after a hit `invulnerableTime = 20`; while it is above 10, a hit of the same or smaller damage does nothing unless the damage type is tagged `BYPASSES_COOLDOWN`.

### Shots to kill, computed
Formula with T = 0, adult base stats, gene factor 1: `hit = D * (1 - clamp(A' - D/2, 0.2*A', 20)/25)`, `shots = ceil(H / hit)`. P = fraction of armour points the round ignores, `A' = A*(1-P)` (my definition of "bypass"). Damage per hit is in brackets. [computed, script in session scratchpad]

No bypass (P = 0), body hits:

| Species (H/A) | D4 | D6 | D9 | D14 | D30 | D60 |
|---|---|---|---|---|---|---|
| Velociraptor 35/4 | 10 (3.68) | 7 (5.76) | 5 (8.71) | 3 (13.55) | 2 (29.04) | 1 (58.08) |
| Gallimimus 40/2 | 11 (3.94) | 7 (5.90) | 5 (8.86) | 3 (13.78) | 2 (29.52) | 1 (59.04) |
| Dilophosaurus 40/3 | 11 (3.84) | 7 (5.86) | 5 (8.78) | 3 (13.66) | 2 (29.28) | 1 (58.56) |
| Triceratops 140/14 | 68 (2.08) | 42 (3.36) | 26 (5.58) | 14 (10.08) | 6 (26.64) | 3 (53.28) |
| T. rex 155/12 | 65 (2.40) | 41 (3.84) | 25 (6.30) | 14 (11.20) | 6 (27.12) | 3 (54.24) |
| Brachiosaurus 300/10 | 111 (2.72) | 70 (4.32) | 43 (7.02) | 25 (12.32) | 11 (27.60) | 6 (55.20) |

Half bypass (P = 0.5):

| Species | D4 | D6 | D9 | D14 | D30 | D60 |
|---|---|---|---|---|---|---|
| Velociraptor | 9 | 6 | 4 | 3 | 2 | 1 |
| Gallimimus | 11 | 7 | 5 | 3 | 2 | 1 |
| Dilophosaurus | 11 | 7 | 5 | 3 | 2 | 1 |
| Triceratops | 44 | 28 | 18 | 11 | 5 | 3 |
| T. rex | 47 | 30 | 19 | 12 | 6 | 3 |
| Brachiosaurus | 86 | 55 | 35 | 23 | 11 | 6 |

Full bypass (P = 1, armour ignored):

| Species | D4 | D6 | D9 | D14 | D30 | D60 |
|---|---|---|---|---|---|---|
| Velociraptor | 9 | 6 | 4 | 3 | 2 | 1 |
| Gallimimus, Dilophosaurus | 10 | 7 | 5 | 3 | 2 | 1 |
| Triceratops | 35 | 24 | 16 | 10 | 5 | 3 |
| T. rex | 39 | 26 | 18 | 12 | 6 | 3 |
| Brachiosaurus | 75 | 50 | 34 | 22 | 10 | 5 |

x1.5 head hit, P = 0 (only the T. rex head value is confirmed in code):

| Species | D4 | D6 | D9 | D14 | D30 | D60 |
|---|---|---|---|---|---|---|
| Velociraptor | 7 | 5 | 3 | 2 | 1 | 1 |
| Gallimimus, Dilophosaurus | 7 | 5 | 4 | 2 | 1 | 1 |
| Triceratops | 42 | 26 | 15 | 8 | 4 | 2 |
| T. rex | 41 | 25 | 15 | 9 | 4 | 2 |
| Brachiosaurus | 70 | 43 | 26 | 16 | 8 | 4 |

Comparison with ARK level-1 knockout darts [read] ([Raptor](https://ark.wiki.gg/wiki/Raptor), [Triceratops](https://ark.wiki.gg/wiki/Triceratops), [Rex](https://ark.wiki.gg/wiki/Rex), [Brontosaurus](https://ark.wiki.gg/wiki/Brontosaurus)):

| ARK creature | Health | Torpor | Drain/s | Drag weight | Longneck darts to KO |
|---|---|---|---|---|---|
| Raptor | 200 | 180 | 0.3 | 85 | 1 |
| Triceratops | 375 | 250 | 0.3 | 300 | 2 |
| Rex | 1100 | 1550 | 0.73 | 550 | 8 |
| Brontosaurus | 2070 (ASE) / 2277 (ASA) | 2000 | 0.3 | 1000 | 10 |

### Inferences
- [computed] At 10 rounds/s with every hit counting, time = (shots-1)/10: D6 on T. rex 4.0 s, D9 2.4 s, D4 6.4 s; D6 on Brachiosaurus 6.9 s. Those are far shorter than monster-game fights (minutes), and a 30-round magazine of D9 kills a T. rex with 5 to spare.
- [computed] Without `BYPASSES_COOLDOWN` (or a reset of invulnerableTime), a fast gun lands at most one equal-damage hit per 10 ticks, so 2 hits/s: the D6 T. rex kill becomes 20 s. Gun damage must deal with this on purpose.
- [inference] Vanilla armour punishes small calibres on the big species by itself (D4 deals 52-68% on the three giants, D30+ about 90%). A heavy/light calibre difference exists already without new multipliers. Armour bypass matters only for small D: at D30 and D60 it changes the count by at most 1.
- [inference] Monster games get long fights from large health, hitzones and player scaling, not from armour. Raising time-to-kill on big animals to minutes would need much more effective health than 155-300.
- [inference] Across the sources a weak point is about 1.5x (ARK, our head part), 2x (DRG) to 3x (Rathalos head 60 vs body 20 for shot).

### Gaps
- No sourced "magazines per player per boss" figure for any game: I did not get per-weapon damage and magazine size next to the boss health.
- Nothing usable for Borderlands, Destiny raid bosses, Second Extinction, Exoprimal health, Vermintide, Wild Hearts, Dauntless, Dragon's Dogma 2 multipliers, Shadow of the Colossus. The Isle data not found.
- Monster Hunter part-break and flinch thresholds not obtained (MHWorldData has a breaks file, not fetched).

## Q2. Shapes of status build-up, decay, duration and repeat resistance

### Takeaway
Monster Hunter uses a meter with a threshold that rises by a fixed step per proc up to a cap, linear decay of 5 per 10 s, and fixed durations; traps and flashes instead lose a fixed number of seconds per use down to a floor. Horde shooters use a fixed meter plus a cooldown or immunity window.

### Cited Findings
Monster Hunter build-up (threshold `initial +increase -> cap`)
- Wilds [read] ([Switchblade, sourced to Kiranico v1.041](https://www.switchbladegaming.com/monster-hunter-wilds/status-effects-guide/)):

| Monster | Paralysis | Sleep | Stun |
|---|---|---|---|
| Doshaguma, Rathalos, Rathian, Mizutsune, Arkveld | 180 +130 -> 960 | 150 +100 -> 750 | 120 +100 -> 720 |
| Nerscylla | 130 +75 -> 580 | 250 +150 -> 1150 | 120 +100 -> 720 |
| Gore Magala | 300 +200 -> 1500 | 250 +150 -> 1150 | 150 +120 -> 870 |
| Jin Dahaad | 300 +200 -> 1500 | 250 +150 -> 1150 | 200 +150 -> 1100 |
| Gogmazios (siege boss) | immune | immune | 2250 +500 -> 3750 |

- Same page: decay -5 per 10 s for standard statuses; stun about 7.5 s, paralysis about 8 s; exhaust base threshold 225 on most monsters [read].
- World Rathalos: sleep 150 +100 -> 550, -5/10 s, 40 s; paralysis 180 +130 -> 570, 10 s; stun 150 +120 -> 630, 7 s (row layout in the snippet was ambiguous) [search] ([Kiranico](https://mhworld.kiranico.com/en/monsters/BnetX/rathalos)).
- World Great Jagras: sleep 100 +90 -> 370, -5/10 s, 40 s; paralysis 130 +75 -> 430, 12 s [search] ([Kiranico](https://mhworld.kiranico.com/en/monsters/zJ1Sb/great-jagras)).
- The first hit wakes a sleeping monster and does more damage [search] ([Fextralife](https://monsterhunterworld.wiki.fextralife.com/Sleep)).
- Sleep ammo builds on every shot (melee status only 1 hit in 3); sleep lasts about 40 s; level 1 ammo builds like a 400-sleep weapon, level 2 about twice that [search] ([Fextralife](https://monsterhunterworld.wiki.fextralife.com/Sleep+Ammo)).
- World light bowgun motion values: Normal 1 7 or 10, Pierce 1 6 or 7 (two listed values), Sticky 1/2/3 12/17/24 with stun value 30 at level 1, Sleep 1 motion value 1 [search] ([Fextralife](https://monsterhunterworld.wiki.fextralife.com/Light_Bowgun)).

Traps, flash, capture
- First-use World Iceborne durations, pitfall/shock: Brachydios 10/8 s, Great Girros 12/10 s, Zinogre 10/5 s; flash 20 s; each later use subtracts a per-monster "tolerance reduction"; floors about 2 s for traps and 5 s for flash [search] ([MH wiki, e.g. Zinogre](https://monsterhunterwiki.org/wiki/Zinogre_(MHWI))).
- Rise Gold Rathian pitfall: 10 s, 15 s when exhausted, floor 3 s [search] ([data](https://www.monsterhunterwiki.org/wiki/JSONData:Gold_Rathian_(MHRS)/Data/traps.json)). The exhaustion lengthening is a state bonus.
- Shock traps end at once if the monster is mounted, stunned, paralysed or slept; pitfall timers pause during a status [search] ([template doc](https://monsterhunterwiki.org/wiki/Template:MonsterDataTraps/doc)).
- Capture: trap, then two tranq bombs; possible at about 10% health in Wilds (another guide says 20-25%), shown by a blinking skull icon on the map and the monster limping; some monsters are immune to one trap type [search] ([GamesRadar](https://gamesradar.com/games/monster-hunter/monster-hunter-wilds-capture-traps)).
- Enrage: a hidden damage meter triggers it, it ends after time, and repeated rages lead to exhaustion; no seconds found [search] ([MH wiki](https://monsterhunterwiki.org/wiki/Enraged_(MHWilds))).

Other shapes
- Horizon Zero Dawn tie-down: 90 s for light, medium and heavy tie ropes [read] ([Fextralife](https://horizonzerodawn.wiki.fextralife.com/Tie_Rope_Heavy)); attacking the tied machine shortens it [search]. Forbidden West ropecasters add 10-19 binding per rope by tier; the meter fills, then a timed bind [search] ([Game8](https://game8.co/games/Horizon-Forbidden-West/archives/367433)).
- Killing Floor 2, per-affliction cooldown after it triggers [read] ([guide 2018](https://steamcommunity.com/sharedfiles/filedetails/?id=444647945)):

| Zed | Stun dur / cooldown | Knockdown | Stumble | Power multiplier (stun / knockdown / stumble) |
|---|---|---|---|---|
| Scrake | 1.55 s / 5 s | 1.4 / 10 s | 1.3-1.6 / 3.5 s | 0.5-1 / 0.5 / 0.3 |
| Fleshpound | 1.55 / 10 s | 1.8 / 10 s | 1.2 / 5 s | 0-0.55 / 0.25-0.4 / 0-0.4 |
| Patriarch | 1.25 / 5 s | 1.8 / 8 s | 1.2-2 / 20 s | 1-2 / 0.1-0.5 / 0.1-0.4 |
| Abomination | 1.55 / 20 s | 1.8 / 20 s | 1.2 / 20 s | 0.5-0.55 / 0.05-0.4 / 0.05-0.4 |

  Base incap threshold 100 (shown on the Cyst page); bleed and EMP use other thresholds (65, 25) [search] ([Tripwire wiki](https://wiki.tripwireinteractive.com/index.php?title=Cyst)).
- DRG stun: duration multiplier by enemy (Praetorian x0.8, Elite x0.16, Dreadnought x0, i.e. immune) with a 2 s immunity window; fear resistance 0.5, Elite 0.9 [read].
- Helldivers 2 uses a stagger-force threshold: Charger 38, Bile Titan 50 [read].
- ARK torpor: instant part plus part over 5 s; creature drains per second; asleep until the meter is 0 [read] ([Torpidity](https://ark.wiki.gg/wiki/Torpidity), [table](https://ark.wiki.gg/wiki/Tranquilizer_Comparison_Table)):

| Ammo / weapon | Damage | Torpor instant + over 5 s | Total |
|---|---|---|---|
| Tranq arrow, bow / compound / crossbow | 20 / 27 / 35 | 40+50 / 54+67.5 / 70+87.5 | 90 / 121.5 / 157.5 |
| Tranq dart, longneck | 26 | 156+65 | 221 |
| Harpoon spear bolt | 36 | 216+90 | 306 |
| Shocking dart | 26 | 312+130 | 442 |

- [computed] ARK level-1 full-to-awake time = torpor/drain: Raptor 600 s; Rex 2123 s (wiki table says 35:37).
- ARK bola: 30 s on creatures, 25 s on players, not Rex-sized [read] ([Bola](https://ark.wiki.gg/wiki/Bola)); chain bola about 15 s and does hold Rex and Triceratops [read] ([Chain Bola](https://ark.wiki.gg/wiki/Chain_Bola)).
- Evolve: tranquilizer slows the monster to 4 m/s (Behemoth 4.5); harpoon traps slow the Behemoth's roll by only 20%; stasis grenades last at most 15 s with 15 m radius [search] ([CheatCC](https://www.cheatcc.com/?p=79695)).
- Subnautica stasis rifle: 6.5 s uncharged to 30 s charged; a new sphere replaces the old [search] ([wiki](https://subnautica.fandom.com/wiki/Stasis_Rifle)).
- Palworld: community model, capture factor `1 - 0.9 * HP fraction`, alpha/boss x0.7; not verified against game files [search] ([palmods](https://www.palmods.gg/tools/capture)).

### Inferences
- [computed] Rathalos sleep thresholds over successive procs: 150, 250, 350, 450, 550 (World); 150, 250 ... 750 (Wilds). Durations stay fixed; the cost rises.
- [computed] -5 per 10 s is 0.5/s: a 150 meter takes 300 s to empty. Decay is nearly nothing inside one engagement.
- [inference] Two distinct repeat rules exist: raise the cost (ailments) or shorten the effect to a floor (traps, flash). KF2/DRG instead add a lockout window. Siege-size creatures are either immune or need many times the build-up (Gogmazios stun 2250 vs 120, about 19x).

### Gaps
- Monster Hunter exact trap seconds per use and tolerance-reduction values for most monsters; capture-gauge and tranq ammo values; Rise/Wilds bowgun motion and status values.
- Horizon Forbidden West freeze/shock meter values and durations by machine size; component tear values.
- Killing Floor 2 source code for incap settings was not found; the table is from a 2018 guide.

## Q3. Overdose-like mechanics and how they are shown

### Takeaway
I found no good example of a designed, telegraphed overdose meter. Games mostly let extra darts either do nothing, reset the timer, shorten onset, or kill through ordinary damage.

### Cited Findings
- ARK: darts and arrows do damage as well as torpor, so over-darting weak creatures (e.g. Argentavis) can kill them; player report that 146 darts into a Rex did no harm [search] ([Steam](https://steamcommunity.com/app/346110/discussions/0/350532795324593917)).
- ARK wake-up items: Stimberry -10 torpor, Stimulant -40; force-fed to wake a creature sooner [search] ([Stimberry](https://ark.wiki.gg/wiki/Stimberry), [Stimulant](https://ark.wiki.gg/wiki/Stimulant)).
- Perfect Dark's tranquilizer has an alternate fire that gives a lethal overdose [search] ([Wikipedia](https://en.wikipedia.org/wiki/Tranquilizer_Gun_(video_game))); the snippet attribution was loose.
- Deus Ex: Human Revolution: darts can occasionally kill the target; headshots knock out at once, body shots take several seconds, heavies stay up a little longer even after a headshot [search] ([wiki](https://deusex.fandom.com/wiki/PAX-22_Tranquilizer_Rifle), [Steam](https://steamcommunity.com/app/238010/discussions/0/1629663905418262642/)).
- MGS V (player reports): headshot instant; body about 30 s, two body darts about 10 s, three about 2 s [search] ([Steam](https://steamcommunity.com/app/287700/discussions/0/412448158142184780)); extra darts reset rather than stack the sleep time; sleep reported 2:30 to 5:00 and depends on weapon grade and enemy resistance [search] ([GameFAQs](https://gamefaqs.gamespot.com/boards/739464-metal-gear-solid-v-ground-zeroes/68891213)).
- Dishonored: sleep darts have a delay, longer on alerted targets; an upgrade makes it instant in combat [search] ([wiki](https://dishonored-archive.fandom.com/wiki/Combat_Sleep_Darts)).
- Red Dead Online: sedative rounds on small animals still kill; larger animals need more shots (player estimate 4-5 medium, 10+ very large); the reticle changes to show sedation state [search] ([Prima](https://primagames.com/tips/how-sedate-animals-red-dead-online), [Steam](https://steamcommunity.com/app/1174180/discussions/0/2785991651620662338)).

### Inferences
- [inference] A warning band on the sleep meter with a visible/audible tell and an antidote has little precedent in what I found; it is a Project Nublar design to playtest, not a copy.
- [inference] MGS's "extra dart speeds onset" rewards a second dart without any overdose penalty, a useful counter-pressure to test against.

### Gaps
- No tranquilizer overdose rule found for Jurassic Park: Operation Genesis (searched), Far Cry, Hitman, Sniper Elite; MGS3 stamina numbers and hit-location sleep times not found.
- No "too many kills" style lethal-dose UI found.

## Q4. How far animals hear each weapon class, and how herds react

### Takeaway
No datamined hunting-sim hearing table turned up. Usable radii come from player guides (theHunter: firearms about 300 m) and from other games' weapon files (Project Zomboid: pistol 100, rifle 170, shotgun 200 tiles).

### Cited Findings
- theHunter: Call of the Wild player guide: any firearm shot 300 m, same for placing tents/blinds and ATVs; the author says there are no confirmed numbers and Steam removed the guide [read] ([guide](https://steamcommunity.com/sharedfiles/filedetails/?id=2922429643)). Other players say about 200-250 m [search].
- Same game: bows/crossbows are quieter, no figure [search]; species differ, and alert state, movement and wind change detection [search] ([Steam](https://steamcommunity.com/app/518790/discussions/0/3202621452555236918/)).
- Sight in that guide, by indicator level: 5 m to 100-200 m [read].
- Project Zomboid SoundRadius (Build 42; player-attracting radius for zombies): M9 pistol 100 (was 40 in 41.65), double-barrel and JS-2000 shotgun 200 (was 100), MSR788 rifle 170 (was 70) [search] ([Pistol](https://pzwiki.net/wiki/Pistol), [Shotgun](https://pzwiki.net/wiki/Double_Barrel_Shotgun), [Rifle](https://pzwiki.net/wiki/MSR788_Rifle)).
- Arma 3 suppressors scale the shot's `audibleFire` value: about 0.04 for standard silencers, 0.4 for one mod's (2017 forum) [search] ([BI forums](https://forums.bohemia.net/forums/topic/141708-silencers-useless/)).
- Way of the Hunter 2 fan guide: a suppressor lowers alertness so the herd stays for follow-up shots [search] ([fan site](https://wayofthehunter2.pro/guides/rifle-selection/)).
- Herds: a player claim that the whole herd flees when one is injured; another that alerted deer, boar answer calls again after a couple of minutes [search] ([Steam](https://steamcommunity.com/app/518790/discussions/0/3182216552768741334/)).
- theHunter weapon/animal classes: fox and coyote low classes, roe/fallow 2, red deer and elk 3, moose and bison 4 (out-of-date community list); under-class guns can still give full trophy integrity but kill slowly; more than 2 shots costs score [search] ([Steam](https://steamcommunity.com/app/518790/discussions/0/2576571096291791040)).

### Inferences
- [inference] Ratios are more useful than metres: pistol : rifle : shotgun about 1 : 1.7 : 2 in Project Zomboid. Minecraft's loaded area is far smaller than 300 m, so scale down.
- [inference] Species factor times weapon radius (the existing `behaviour.hearing`) matches how these games describe it.

### Gaps
- theHunter and Way of the Hunter: per-weapon hearing, suppressor factor, flee distance, herd rules, penetration/energy values, tranquilizer rules (no tranquilizer content found for either) are all unsourced.

## Proposals for Project Nublar (design suggestions, not findings)

All [inference]; tune in play.
- Give gun and dart damage types `bypasses_cooldown`, or handle i-frames for them on purpose. Without it, rate of fire barely matters.
- Decide what "giant" time-to-kill should be first. With vanilla armour and today's health, automatics at D6-9 kill a T. rex in 2-4 s of hits and a Brachiosaurus in 4-7 s. If big animals should take a group and tens of seconds, use a per-species incoming-gun-damage factor or a data value, not more armour (armour caps at 20 and fades against big hits). Check for an existing mechanism before new code.
- Let calibre work through the vanilla formula before adding bypass stats; bypass only visibly matters at low D.
- Sleep meter: MH shape adapted. Threshold by mass; after each knockout in a period raise it by a fixed step up to a cap (MH step is about 0.6-0.9x the initial value); slow linear decay.
- Nets and stuns on giants: MH trap shape (fixed seconds off per repeat down to a floor, longer when exhausted). A 2-3 s floor matches MH.
- Show state on the animal (limp, laboured breathing) plus a meter on the vet/scope readout, as MH does with limp and skull icon.
- Hearing: radius per weapon class times `behaviour.hearing`; starting ratios pistol 1, rifle 1.7, shotgun 2, suppressed about 0.4 or less.
