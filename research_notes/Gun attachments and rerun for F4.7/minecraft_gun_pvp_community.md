# Minecraft gun PvP, PvE and community practice, and balance against the vanilla gear range

Date of research: 2026-12-25. Vanilla figures are Java Edition. The latest release is 26.4 "Deep Freeze" (2026-12-08); the mod targets 26.2. I saw no combat-formula change in 26.3/26.4 changelog keyword searches (not a full read).
Tags: [full] = read in the raw page or source code; [summary] = WebFetch or WebSearch small-model summary; [computed] = my arithmetic; [inference]; [opinion].
HP = health points (2 HP = 1 heart). A player has 20 HP.

## How must gun damage, penetration and TTK be set to stay fair from no armour to enchanted netherite, next to netherite melee, bows and the mace?

### Takeaway
No single flat damage number does it: with vanilla armour maths, a bullet that kills full netherite + Protection IV in 0.5 to 0.8 s at 600 rpm (about 8 to 15 damage at bypass 0.5 to 0.75) kills an unarmoured player in 0.1 to 0.2 s. A bypass share near 0.5 (d about 6) gives 0.3 s unarmoured, 0.4 to 0.5 s iron to netherite and 1.5 s with Prot IV; only a gun-only armour scaling rule makes TTK the same for every tier. [computed]

### Cited Findings

**1.1 Armour sets** [full] — [Armor](https://minecraft.wiki/w/Armor)

| Set | Armour points | Toughness | Knockback resist |
|---|---|---|---|
| Leather | 7 | 0 | 0 |
| Copper | 10 | 0 | 0 |
| Gold | 11 | 0 | 0 |
| Chainmail | 12 | 0 | 0 |
| Iron | 15 | 0 | 0 |
| Diamond | 20 | 8 | 0 |
| Netherite | 20 | 12 | 40% (10% per piece) |

Turtle shell is a helmet with 2 armour, 0 toughness.

**1.2 Formulas** [full]
- Armour reduction fraction = min(20, max(armour/5, armour - 4*damage/(min(toughness,20)+8))) / 25. Big hits cut through armour; toughness resists that. — [Armor](https://minecraft.wiki/w/Armor)
- Enchantments: after armour, damage x (1 - min(20,EPF)/25). Protection gives EPF = level per piece (4 x Prot IV = 16 = 64%). Projectile, Blast and Fire Protection give 2 per level (IV = 8 per piece; three pieces reach the 20 cap = 80%). The four are mutually exclusive without commands. — [Armor](https://minecraft.wiki/w/Armor), [Protection](https://minecraft.wiki/w/Protection)
- Projectile Protection applies only to damage types in the `is_projectile` tag (arrow, trident, mob_projectile, fireballs, thrown, wind_charge). `bypasses_armor` damage also bypasses shields. — [Damage type tags](https://minecraft.wiki/w/Damage_type_tag_(Java_Edition))
- Breach: -15% armour effectiveness per level (max IV), mace only. — [Mace](https://minecraft.wiki/w/Mace)
- Resistance: -20% per level, applied after armour and enchantments. — [Resistance](https://minecraft.wiki/w/Resistance)
- Invulnerability: for 10 ticks (0.5 s) after damage, an equal or smaller hit is ignored; a larger hit deals only the difference. Only `generic_kill` is in `bypasses_cooldown`. — [Damage](https://minecraft.wiki/w/Damage), [tags](https://minecraft.wiki/w/Damage_type_tag_(Java_Edition))

**1.3 Sustain**
- Shield: blocks all damage from the front half-circle after a 5 tick raise; blocks arrows; an axe disables it 5 s; Piercing arrows go through. [full] — [Shield](https://minecraft.wiki/w/Shield)
- Totem: prevents death once; gives Regeneration II 45 s, Absorption II 5 s (8 HP), Fire Resistance 40 s. [full] — [Totem](https://minecraft.wiki/w/Totem_of_Undying)
- Golden apple: Absorption I 2 min (4 HP) + Regeneration II 5 s (4 HP healed). [full] — [Golden Apple](https://minecraft.wiki/w/Golden_Apple)
- Enchanted golden apple: Absorption IV 2 min (16 HP), Regeneration II 20 s, Resistance and Fire Resistance 5 min. [full, effect list] — [Enchanted Golden Apple](https://minecraft.wiki/w/Enchanted_Golden_Apple)
- Natural regeneration: 1 HP per 4 s at hunger 18+; with full hunger and saturation the wiki states a faster boost of up to 2 HP per second. [full] — [Healing](https://minecraft.wiki/w/Healing)

**1.4 Damage taken per hit (reduction) and hits to kill 20 HP** [computed from 1.2; generic armour-respecting, non-projectile damage; no regen]

| Incoming | None | Iron | Diamond | Netherite | Netherite + Prot IV x4 |
|---|---|---|---|---|---|
| 2 | 2.00 / 10 | 0.88 (56%) / 23 | 0.44 (78%) / 46 | 0.43 (78%) / 47 | 0.16 (92%) / 129 |
| 4 | 4.00 / 5 | 1.92 (52%) / 11 | 0.96 (76%) / 21 | 0.93 (77%) / 22 | 0.33 (92%) / 60 |
| 6 | 6.00 / 4 | 3.12 (48%) / 7 | 1.56 (74%) / 13 | 1.49 (75%) / 14 | 0.54 (91%) / 38 |
| 8 | 8.00 / 3 | 4.48 (44%) / 5 | 2.24 (72%) / 9 | 2.11 (74%) / 10 | 0.76 (91%) / 27 |
| 12 | 12.00 / 2 | 7.68 (36%) / 3 | 3.84 (68%) / 6 | 3.55 (70%) / 6 | 1.28 (89%) / 16 |
| 20 | 20.00 / 1 | 16.00 (20%) / 2 | 8.00 (60%) / 3 | 7.20 (64%) / 3 | 2.59 (87%) / 8 |
| 40 | 40.00 / 1 | 35.20 (12%) / 1 | 24.00 (40%) / 1 | 20.80 (48%) / 1 | 7.49 (81%) / 3 |

Effective HP (20 x incoming / taken):

| Incoming | None | Iron | Diamond | Netherite | Neth+Prot IV |
|---|---|---|---|---|---|
| 2 | 20 | 45 | 91 | 93 | 257 |
| 4 | 20 | 42 | 83 | 86 | 239 |
| 6 | 20 | 38 | 77 | 81 | 224 |
| 8 | 20 | 36 | 71 | 76 | 210 |
| 12 | 20 | 31 | 63 | 68 | 188 |
| 20 | 20 | 25 | 50 | 56 | 154 |
| 40 | 20 | 23 | 33 | 38 | 107 |

Worked examples: iron vs 8: max(15/5, 15 - 32/8 = 11) = 11; 11/25 = 44%; 8 x 0.56 = 4.48. Netherite vs 20: max(4, 20 - 80/20 = 16) = 16; 64%; 7.20. With Prot IV: 7.20 x (1 - 16/25) = 2.59.

Other sets, damage taken at 2/4/6/8/12/20/40 [computed]: leather 1.52/3.20/5.04/7.04/11.33/18.88/37.76; chainmail 1.12/2.40/3.84/5.44/9.12/18.08/36.16; gold 1.20/2.56/4.08/5.76/9.60/18.24/36.48; copper 1.28/2.72/4.32/6.08/10.08/18.40/36.80. Netherite with Projectile Protection (EPF 20), only if bullets are tagged `is_projectile`: 0.09/0.19/0.30/0.42/0.71/1.44/4.16.

**1.5 Vanilla weapons**
Stats [full]: netherite sword 8 damage, 1.6 attacks/s (Sharpness V 11; crit 15) — [Netherite Sword](https://minecraft.wiki/w/Netherite_Sword). Netherite axe 10, 1.0/s (Sharpness V = 13, crit 18, using the [Sharpness](https://minecraft.wiki/w/Sharpness) formula +0.5*(level+1)) — [Netherite Axe](https://minecraft.wiki/w/Netherite_Axe). Mace 6, 0.6/s — [Mace](https://minecraft.wiki/w/Mace). Spear (netherite): jab 5, 1.15 s cooldown, reach 4.5 (min 2); charge attack = 1.2 x relative speed in blocks/s, dismounts riders — [Spear](https://minecraft.wiki/w/Spear). Trident 9 melee (1.1/s), 8 thrown, 0.5 s charge; Impaling does not apply to players in JE — [Trident](https://minecraft.wiki/w/Trident). Bow full draw 0.9 to 1 s; Power V full 15, critical 15 to 25 — [Bow](https://minecraft.wiki/w/Bow). Crossbow arrow 7 to 11; 1.25 s load, 0.5 s with Quick Charge III; Piercing ignores shields; Multishot and Piercing exclude each other; the wiki history says Power also functions on crossbows since 1.20.5, but its listed crossbow enchantments are Quick Charge, Multishot and Piercing — [Crossbow](https://minecraft.wiki/w/Crossbow) (so "crossbow Power V" is command-only as far as I can tell [inference]; not in the table).

Damage taken per hit / hits / seconds from first hit to kill [computed; no regen, no charge-up before hit 1]

| Attack | None | Iron | Diamond | Netherite | Neth+Prot IV |
|---|---|---|---|---|---|
| Neth sword Sharp V | 11 / 2 / 0.6 | 6.8 / 3 / 1.25 | 3.4 / 6 / 3.1 | 3.2 / 7 / 3.75 | 1.14 / 18 / 10.6 |
| Neth sword Sharp V crit | 15 / 2 / 0.6 | 10.5 / 2 / 0.6 | 5.25 / 4 / 1.9 | 4.8 / 5 / 2.5 | 1.73 / 12 / 6.9 |
| Neth axe Sharp V | 13 / 2 / 1.0 | 8.6 / 3 / 2.0 | 4.3 / 5 / 4.0 | 3.95 / 6 / 5.0 | 1.42 / 15 / 14 |
| Neth axe Sharp V crit | 18 / 2 / 1.0 | 13.7 / 2 / 1.0 | 6.8 / 3 / 2.0 | 6.2 / 4 / 3.0 | 2.23 / 9 / 8.0 |
| Trident melee | 9 / 3 / 1.8 | 5.2 / 4 / 2.7 | 2.6 / 8 / 6.4 | 2.45 / 9 / 7.3 | 0.88 / 23 / 20 |
| Trident thrown (1 per 0.5 s) | 8 / 3 / 1.0 | 4.5 / 5 / 2.0 | 2.24 / 9 / 4.0 | 2.11 / 10 / 4.5 | 0.76 / 27 / 13 |
| Bow Power V (15, 1/s) | 15 / 2 / 1.0 | 10.5 / 2 / 1.0 | 5.25 / 4 / 3.0 | 4.8 / 5 / 4.0 | 1.73 / 12 / 11 |
| Bow Power V max crit (25) | 25 / 1 / 0 | 22 / 1 / 0 | 11.25 / 2 / 1.0 | 10 / 2 / 1.0 | 3.6 / 6 / 5.0 |
| Crossbow QC III (9, 0.5 s) | 9 / 3 / 1.0 | 5.2 / 4 / 1.5 | 2.6 / 8 / 3.5 | 2.45 / 9 / 4.0 | 0.88 / 23 / 11 |

Multishot: I did not confirm whether more than one of the three arrows damages the same player in live Java (the wiki line saying all three connect is from the Combat Test snapshots). Assume one counts [inference].

**Mace smash** [computed from wiki rules: +4 per block for blocks 1-3, +2 for blocks 4-8, +1 after; crit x1.5 on base+fall bonus; Density V +2.5 per block, assumed not multiplied]

| Fall | Raw (no Density / Density V) | None | Iron | Diamond | Netherite | Neth+Prot IV |
|---|---|---|---|---|---|---|
| 3 | 27 / 34.5 | 27 / 34.5 | 23.8 / 30.4 | 12.7 / 18.8 | 11.2 / 16.4 | 4.0 / 5.9 |
| 8 | 42 / 62 | 42 / 62 | 37 / 54.6 | 26 / 50.8 | 22.5 / 43.2 | 8.1 / 15.5 |
| 15 | 52.5 / 90 | 52.5 / 90 | 46 / 79 | 38 / 76 | 32.5 / 76 | 11.7 / 27.2 |
| 20 | 60 / 110 | 60 / 110 | 53 / 97 | 48 / 92 | 41 / 92 | 14.7 / 33.3 |

So a Density V mace from 15+ blocks one-shots even netherite + Prot IV.

**1.6 What guns need (two-part hit: share "p" bypasses armour, rest is normal; Prot applies to both)** [computed]

Raw damage per bullet needed to kill 20 HP in N body hits (N=6 is 0.5 s and N=9 is 0.8 s at 600 rpm):

| N | p | None | Iron | Diamond | Netherite | Neth+Prot IV |
|---|---|---|---|---|---|---|
| 6 | 0 | 3.3 | 6.3 | 10.8 | 11.4 | 23.7 |
| 6 | 0.25 | 3.3 | 5.5 | 7.5 | 7.7 | 19.1 |
| 6 | 0.5 | 3.3 | 4.6 | 5.4 | 5.5 | 14.7 |
| 6 | 0.75 | 3.3 | 3.9 | 4.2 | 4.2 | 11.5 |
| 9 | 0 | 2.2 | 4.5 | 8.0 | 8.3 | 18.0 |
| 9 | 0.25 | 2.2 | 3.8 | 5.2 | 5.2 | 13.4 |
| 9 | 0.5 | 2.2 | 3.1 | 3.6 | 3.7 | 10.0 |
| 9 | 0.75 | 2.2 | 2.6 | 2.8 | 2.8 | 7.7 |
| 2 (slow heavy) | 0.5 | 10 | 13.1 | 15.6 | 15.8 | 40.8 |
| 1 (one-shot) | 0.5 | 20 | 24.3 | 29.7 | 30.3 | 74.2 |

Hits (seconds at 600 rpm) with fixed stats [computed]:

| d, p | None | Iron | Diamond | Netherite | Neth+Prot IV |
|---|---|---|---|---|---|
| 6, 0.25 | 4 (0.3) | 6 (0.5) | 8 (0.7) | 8 (0.7) | 22 (2.1) |
| 6, 0.5 | 4 (0.3) | 5 (0.4) | 6 (0.5) | 6 (0.5) | 16 (1.5) |
| 8, 0.25 | 3 (0.2) | 4 (0.3) | 6 (0.5) | 6 (0.5) | 16 (1.5) |
| 9, 0.25 | 3 (0.2) | 4 (0.3) | 5 (0.4) | 6 (0.5) | 15 (1.4) |
| 9, 0.5 | 3 (0.2) | 3 (0.2) | 4 (0.3) | 4 (0.3) | 10 (0.9) |

**1.7 Loss of a small bullet vs one big hit** [computed]: ten 4-damage bullets (40 raw) on netherite deal 9.3; one 40-damage hit deals 20.8 (2.2x). On netherite + Prot IV: 3.3 vs 7.5.

### Inferences
- Vanilla's own netherite TTK is long (sword 2.5 to 3.75 s; 7 to 11 s with Prot IV). A 0.5 to 0.8 s automatic is far faster than anything vanilla except mace smash and max bow crits. It cannot hold across all armour tiers at once; a "reference tier" must be chosen (diamond/netherite without enchants is the middle) and Prot IV needs either high bypass or a server preset.
- With d about 6 and p 0.5: 0.3 s naked, 0.4 to 0.5 s iron to netherite, 1.5 s netherite + Prot IV, which is still 7x faster than a sword. That is a workable single default. p above 0.75 makes netherite meaningless.
- The bypass part must be a separate hurt call or a custom armour calculation; both hurts need the invulnerability timer cleared first (TACZ does this). Splitting also raises the toughness penalty slightly less, because each part is smaller.
- Netherite's 40% knockback resistance matters little if guns set knockback 0 (TACZ AK does, per first-round notes).

### Gaps
- No in-game verification of the computed tables; armour durability wear and Thorns under gunfire not computed.
- I did not read CombatRules in the 26.2 sources; formulas are from the wiki. A builder should verify with the vanilla class.

## How do existing gun mods and servers handle armour?

### Takeaway
TACZ and Superb Warfare use a per-gun bypass share with two damage types; server owners then patch with armour-scaling add-ons or bulletproof-vest add-ons because netherite, especially with Protection IV, is still the main complaint.

### Cited Findings
- TACZ (Forge 1.20.1, commit b971bad): each bullet does two hurts, (1-armorIgnore) as `tacz:bullet` and armorIgnore as `tacz:bullet_ignore_armor` (in vanilla `bypasses_armor`), resetting `invulnerableTime` before each; damage type has `scaling: never` (no difficulty scaling). [full] — [EntityKineticBullet](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java), [tags](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/data)
- TACZ default pack values (damage, rpm, armorIgnore, headshot) [full] — [gun JSONs](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns). Shotgun damage is the listed per-shot figure with pellet count.

| Gun | dmg | rpm | ignore | head |
|---|---|---|---|---|
| Glock 17 | 6 | 400 | 0 | 1.5 |
| Deagle | 16 | 300 | 0.25 | 1.75 |
| MP5A5 | 7 | 820 | 0.15 | 1.25 |
| MP7 | 6 | 950 | 0.65 | 1.25 |
| P90 | 6 | 850 | 0.7 | 1.25 |
| M4A1 | 7 | 800 | 0.2 | 1.5 |
| AK-47 | 9 | 600 | 0.25 | 1.5 |
| SCAR-H | 14 | 570 | 0.5 | 1.5 |
| FAL | 13 | 350 | 0.4 | 1.8 |
| M249 | 7.5 | 750 | 0.3 | 1.5 |
| PKM | 13 | 650 | 0.45 | 1.6 |
| Minigun | 8 | 1200 | 0.5 | 1.5 |
| M870 | 36 (9 pellets) | 180 | 0.25 | 1.33 |
| SVD | 19 | 180 | 0.45 | 1.75 |
| AWP | 50 | 171 | 0.6 | 2.0 |
| M95 | 75 | 151 | 0.75 | 2.5 |

- TACZ server multipliers for damage, armour ignore and headshot (all default 1). [full, first round] — [SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)
- Superb Warfare (commit 1d830be): per-gun `BypassesArmor` (AK-47: damage 9, headshot 2, bypass 0.25, 600 rpm, mags 30/40/70); separate `*_absolute` damage types in `bypasses_armor`. It adds its own armour levels (default 1, military 2, heavy 3; 15 armour points per level) and a `mod_armor_unbreakable` switch. [full] — [ak_47.json](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/guns/ak_47.json), [config](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/config/server)
- Player voice (Point Blank, issue opened 2026-11-17, NeoForge 1.21.1): "I've been trying my best to make a modpack with PvP in mind (but not the main focus), but Prot 4 Netherite is proving to be a massive issue." ... "I could let guns be weaker and just accept that Prot 4 Netherite makes them almost useless." Asks for configurable armour piercing without making unarmoured players instakill victims; also worries about "instakills" mid-game. [summary, excerpts] — [pointblank-issues #75](https://github.com/vicmods/pointblank-issues/issues/75)
- TaCZ Armor Scaling add-on replaces vanilla armour for TACZ bullets only with linear proportional reduction, "to make gun pack balancing simpler"; commands `/armorscaling armorIgnore|damageScaling|durabilityScaling`, JSON config; extracted from Custom BattleRoyale. [summary] — [Modrinth](https://modrinth.com/mod/tacz-armor-scaling)
- TACZ: Expert add-on adds plate vests, weakens vanilla armour vs bullets, says enchanted netherite used to beat the best vest and that is "fixed"; AP rounds pierce vests, hollow points suit unarmoured targets. [summary] — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/tacz-expert)
- Other vest/plate add-ons: TacZ Armor, Iron Vests (netherite vest 6 armour, 2 toughness), Punishment Gear (five plate tiers, netherite top), Bullet Armor enchant ports, Zero Contact. [summary] — [TacZ Armor](https://www.curseforge.com/minecraft/mc-mods/tacz-armor), [Iron Vests](https://www.curseforge.com/minecraft/mc-mods/iron-vests), [Punishment Gear](https://www.curseforge.com/minecraft/mc-mods/punishment-gear-tacz-addon)
- A TaCZ Rebalance pack lowers damage so no gun can kill 19 full-netherite players with one magazine. [summary] — [CurseForge](https://curseforge.com/minecraft/customization/tac-z-rebalance)
- One modpack sets TACZ `DamageBaseMultiplier = 0.35`, halves ammo per craft and gates tier 3 guns behind netherite. [summary] — [deepslate-works PR 70](https://github.com/Blake-DK/deepslate-works/pull/70)
- WeaponMechanics (Paper plugin): YAML damage modifiers, recommended `Per_Armor_Point` percentage (example -3%, advised not beyond -5%), optional per-piece and per-enchantment percentages; ArmorMechanics add-on adds bullet-resistant sets. [summary] — [Damage modifiers](https://cjcrafter.gitbook.io/weaponmechanics/weapon-modules/damage/damage-modifiers), [ArmorMechanics](https://cjcrafter.gitbook.io/armormechanics)
- QualityArmory: default headshot 3.5; armour can be flagged to stop headshots (first round) — [GunYML](https://github.com/Lorenzo0111/QualityArmory/blob/7b9bab7/src/main/java/me/zombie_striker/qg/config/GunYML.java)

### Inferences
- TACZ's AK (9, 0.25) vs netherite + Prot IV needs 15 hits (1.4 s) but kills a naked player in 3 (0.2 s) [computed from 1.6]; that matches both complaint directions ("instakills" and "Prot 4 makes guns useless").
- Offering two armour modes in server config (vanilla maths with bypass share; or gun-only linear scaling) covers the two demands.

### Gaps
- CrackShot, Techguns penetration, Flan's armour values and MrCrayfish armour behaviour: no readable source fetched in this round.
- No published armour settings from a named live gun PvP server.

## What do players most want and dislike, in their own words?

### Takeaway
Readable public voices are thin and mostly developer-tracker complaints: armour balance, shooting not registering on servers or high ping, rendering/shader/mod conflicts, performance, ports, and missing server-owner controls. Reddit and most comment sections were not reached.

### Cited Findings
- Armour: see Point Blank #75 above (quoted). — [link](https://github.com/vicmods/pointblank-issues/issues/75)
- Balance (DeceasedCraft, TACZ modpack, 2026-03): "I also feel the balance is off due to the weapon durability mod"; 600 durability on both Glock and P320 makes the choice "based purely on current convenience"; many pack weapons have no weight, "giving them an unintended advantage". Maintainer: third-party pack weapons are often misconfigured. [summary] — [issue 92](https://github.com/TqLxQuanZ/DeceasedCraft_OpenBeta/issues/92)
- Multiplayer shooting: TACZ issue titles "[Bug]: Shooting does not work in multiplayer servers" (#228, open), "Gun don't shot when join to server with tacz or when a time passed without using the guns" (#200, open). [full, titles] — [#228](https://github.com/MCModderAnchor/TACZ/issues/228), [#200](https://github.com/MCModderAnchor/TACZ/issues/200)
- Lag: a TACZ maintainer states very laggy connections can show the fire animation with no or late bullet; suggested workaround is disabling server network/cooldown checks. [summary] — [#593](https://github.com/MCModderAnchor/TACZ/issues/593). Add-on authors claim about 1 s hit delay on laggy servers from travel time and offer raycasts — [TaCZ Bullet Improvement](https://www.curseforge.com/minecraft/mc-mods/tacz-bullet-improvement) [opinion]
- Performance: scope lens drop about 60 to 35 FPS — [#801](https://github.com/MCModderAnchor/TACZ/issues/801); CPU/RAM add-on exists — [TaCZ:Accel](https://www.curseforge.com/minecraft/mc-mods/tacza). Superb Warfare open issue "Major Lag, especially on servers" (#94) — [link](https://github.com/Mercurows/SuperbWarfare/issues/94)
- Compatibility: Point Blank's most-discussed issues are server crashes, "Breaking mob drops on servers" (#52), "Weapon disappears as well as the player hand forever" (#25, 5 reactions), animation stutter (#32, #36), scopes broken with shaders (#4, #14), Distant Horizons, "Weapon Printer is not compatible" (#21), a 26.3 update request (#57). [full, titles] — [pointblank-issues](https://github.com/vicmods/pointblank-issues/issues)
- TACZ most-reacted requests are ports (Fabric #98, NeoForge 1.21.1 #426/#570, 1.21.x #197), Figura/Sodium/Iris/Immersive Portals conflicts, gun cabinets (#258), aim assist (#161), HUD debug info (#374), left hand (#459), attribute bonuses on attachments (#193). Chinese-language items: scoped aim cancelling spectating (#28), bullet hit slowing players (#24), "Accuracy: PvP optimisation" (#761). [full, titles] — [TACZ issues](https://github.com/MCModderAnchor/TACZ/issues)
- Crafting: ammo-box recipe bugs (#185), gunsmith bench recipes not registering (#534). [full, titles] — same tracker

### Inferences
- "Guns must work on a dedicated server with other mods" outranks new features. Test dedicated server, shaders, hit registration at 100 to 200 ms ping before release.
- Map makers and pack makers, not only duelists, file the balance requests.

### Gaps
- mcmod.cn TACZ page and comments: not found by search, so no Chinese player sentiment quotes. Reddit, YouTube comments, CurseForge comments: not reached. No ranking by frequency is possible. "Crafting grind" complaints were not found in quotable form.
- GitHub API direct access to third-party repositories is refused in this session; issue lists came from GitHub search and pages from WebFetch.

## What servers, packs and modes run on gun mods, and what do they configure?

### Takeaway
The visible pattern is small match packs with buy phases and custom maps (not turnkey minigame mods), plus plugin shooters with their own modes; the first knobs changed are global damage, headshot and armour-ignore multipliers, block destruction, hit validation and respawn reload.

### Cited Findings
- [TaCZ] Last Offensive (updated 2026-09-17): 1v1 or 1v1v1 rounds on 18 maps, first to 8, buy phase with ammo and armour, growing economy, storage vault, weight slows movement, death drops with 20 to 30 s loot window, shooting range, admin runs rounds. [summary] — [CurseForge](https://www.curseforge.com/minecraft/modpacks/tacz-last-offensive)
- Other TACZ packs: Tacz WarCraft (zone control, armour, vehicles), Tenrinian's TACZ (server PvP), Taczy (tactical survival). [summary] — [WarCraft](https://www.curseforge.com/minecraft/modpacks/tacz-warcraft), [Tenrinian](https://www.curseforge.com/minecraft/modpacks/tenrinians-tacz), [Taczy](https://www.curseforge.com/minecraft/modpacks/taczy)
- Superb Warfare: Urban Conquest is a PvP-focused pack — [CurseForge](https://www.curseforge.com/minecraft/modpacks/urban-conquest) [summary]
- BlockFront ships matchmaking/squads; PUBGMC ships battle royale, deathmatch, domination (first round) — [BlockFront](https://modrinth.com/mod/blockfront), [PUBGMC](https://github.com/Toma1O6/PUBGMC)
- Hypixel Cops and Crims Gun Game: free-for-all, new gun per kill, ends on knife; released 2022-03-23. Plugin features reported earlier: auto reload when empty, reload at round start, bought clip/recoil upgrades. [summary] — [fandom](https://hypixel.fandom.com/wiki/Cops_and_Crims), [QoL thread](https://hypixel.net/threads/cops-and-crims-quality-of-life-update.1723560/) (page fetch of the wiki returned HTTP 402; search summary only)
- Primal Carnage: Extinction: 5 human classes vs dinosaurs; Scientist has a tranquilizer that slows and drains stamina of the largest dinosaurs; modes include Team Deathmatch, Get to the Chopper, Survival, Hunt, Capture the Egg (sources disagree on current list). [summary] — [Steam](https://store.steampowered.com/app/321360)
- Settings servers change (TACZ, from source): `DamageBaseMultiplier`, `ArmorIgnoreBaseMultiplier`, `HeadShotBaseMultiplier`, `ExplosiveAmmoDestroysBlock` (default true), `ExplosiveAmmoFire`, `DestroyGlass`/`DestroyBlocks`/`DestroyBlockHardnessThreshold`, `IgniteBlock`/`IgniteEntity`, `PassThroughBlocks`, `IgnoreTeamFriendlyFire`, `EnableBulletDamageIgnoreList` + list, `AutoReloadWhenRespawn` (comment: "useful for pvp servers"), `CreativePlayerConsumeAmmo`, gunfire mob-anger distances, `ServerShootNetworkCheck`/`CooldownCheck`, `GlobalBulletSpeedModifier` (2.0). [full] — [AmmoConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java), [GunConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/GunConfig.java)
- Superb Warfare: `allow_projectile_destroy_blocks` (default false), `explosion_destroy` (true), `send_kill_feedback`, `drop_ammo_box`, `friendly_mines`, `flashbang_stun_players`, `hide_combat_hud`, `free_attachment_mode`, `realistic_shoot_mode`. [full] — [config](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/config/server)

### Inferences
Mode to gun-feature needs (my mapping, not sourced):

| Mode | Gun features needed beyond shooting |
|---|---|
| Team deathmatch / FFA | team friendly fire, kill credit to vanilla stats, respawn refill, spawn protection |
| Gun game | give a preloaded gun by command; clear and replace on kill; knife last |
| One in the chamber | set loaded ammo = 1, reserve 0; one-shot damage override; +1 round on kill |
| CTF / search and destroy | weight/speed rules, no respawn support, spectator, utility bans |
| Zombie waves / breakout defence | mob anger radius, reserve ammo refill blocks/commands, per-target (dinosaur) damage |
| Battle royale / extraction | loot-table guns with random attachments and ammo, drop on death, inventory weight |
| Paintball | zero-damage or one-hit marker ammo, no block damage, hit event |
| Safari / hunting contest / boss hunt | tranq vs lethal stats separate, per-species kill and hit statistics, damage-dealt score |

### Gaps
- No documented config diffs from live public servers; no roleplay/milsim server rule pages found; Blitz, Quakecraft, Paintball pages not fetched.

## What exact hooks let map makers build matches without a built-in match system?

### Takeaway
Vanilla already supplies scoreboards, teams, game rules, `/damage`, `/item`, loot tables and advancements; a gun mod only has to feed them: full state in item data, real damage types and kill credit, custom statistics, advancement triggers and commands for ammo/loadouts.

### Cited Findings
Vanilla:
- Scoreboard criteria include `dummy`, `trigger` (non-operators can use `/trigger`), `deathCount`, `playerKillCount`, `totalKillCount`, `health`, `teamkill.<colour>`, `killedByTeam.<colour>`, and statistics criteria; selectors accept `scores={}`. [full] — [Scoreboard](https://minecraft.wiki/w/Scoreboard)
- `/damage <target> <amount> [type] [by <entity>] [from <cause>]`. [full] — [damage](https://minecraft.wiki/w/Commands/damage)
- Game rules are now snake_case and include `pvp`, `keep_inventory`, `immediate_respawn`, `natural_health_regeneration`, `mob_griefing`, `block_drops`. [full] — [Game rule](https://minecraft.wiki/w/Game_rule)
- Damage types are datapack entries with tags (`bypasses_armor`, `bypasses_shield`, `is_projectile`, `no_knockback`) and `message_id` for death messages. [full] — [Damage type](https://minecraft.wiki/w/Damage_type), [tags](https://minecraft.wiki/w/Damage_type_tag_(Java_Edition))

TACZ today [full, commit b971bad]:
- Item state keys: `GunId`, `GunFireMode`, `HasBulletInBarrel`, `GunCurrentAmmoCount`, `Attachment*`, `GunLevelExp`, `DummyAmmo`, `MaxDummyAmmo` (virtual reserve), `AttachmentLock`, `GunDisplayId`, `LaserColor`, heat keys, so `/give`, loot tables and datapacks can set a full loadout — [GunItemDataAccessor](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java)
- Commands under `/tacz`: `attachment_lock`, `config`, `convert`, `debug`, `dummy` (set virtual ammo), `hide_tooltip_part`, `overwrite`, `reload`; `config` toggles table filter and shot checks — [RootCommand](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/command)
- Events: hurt-by-gun, kill-by-gun (pre/post), fire, shoot, fire-select, draw, melee, reload start/finish, attachment property; KubeJS event group — [api/event](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/api/event/common), [kubejs](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/compat/kubejs)
- Advancement triggers `tacz:target_hit` (with distance bounds) and `tacz:gun_refit` — [advancement](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/advancement)
- Teams: bullets respect scoreboard friendly fire; option to pass through teammates — [EntityUtil](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/EntityUtil.java), [AmmoConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java)
- Gun stats come from data packs/gun packs with `/tacz reload`; a target minecart exists for ranges — [source](https://github.com/MCModderAnchor/TACZ/tree/b971bad)

Superb Warfare today [full, commit 1d830be]:
- `/ammo get|set|add|limit|infinite` (ops for changing), `/tdm add|remove <entities>` (friend list for IFF), game rule `sbwDoGenerateLoots`, events including `ShootEvent`, `ReloadEvent`, `ProjectileHitEvent`, `PreKillEvent`, `ShieldHitEvent`; JSON gun data in `data/<ns>/sbw/guns`; several custom damage types and tags — [commands](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/command), [events](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/api/event)

### Inferences
- Gap to fill versus both: custom statistics usable as scoreboard objectives (shots fired, hits, headshots, damage dealt per gun, dinosaur kills), a predicate for "killed with gun X / headshot", and a command to refill/set ammo and apply a named loadout. Neither TACZ nor SBW code searched registers custom statistics or gun game rules beyond the loot rule (keyword search, so a light "not found").
- Vanilla `playerKillCount`/`deathCount` work only if bullet damage carries the shooter as the causing entity.
- Per-region protection: rely on firing the loader's block-break event and respecting `mob_griefing`/a mod game rule so claim mods and plugins can cancel. Not researched.

### Gaps
- Point Blank commands/API: no source or documentation found.
- Whether `/item modify` and vanilla loot functions can set every TACZ field on 1.21+ ports (components) was not checked.

## Competitive practice organisers copy, and other vanilla interactions

### Takeaway
No gun-mod tournament ruleset was found publicly; organisers would copy general shooter practice (fixed loadouts, bans, friendly fire on, heal between rounds), and the main vanilla risks are elytra, mace, mounts, building cover, water and invulnerability frames.

### Cited Findings
- No public TACZ/Point Blank tournament rules or ban lists surfaced; rules likely live on server Discords. [summary] — search only
- Vanilla PvP culture: many servers treat bow spam as annoying (culture varies by server). [opinion] — [Sportskeeda](https://www.sportskeeda.com/minecraft/unwritten-rules-minecraft-pvp)
- Elytra give 0 armour in the chest slot (so netherite chest is lost), and rockets propel at 33.5 blocks/s. [full] — [Elytra](https://minecraft.wiki/w/Elytra)
- Mace smash cannot be done while elytra gliding (JE) or with Slow Falling. [full] — [Mace](https://minecraft.wiki/w/Mace)
- Spear charge attacks dismount riders. [full] — [Spear](https://minecraft.wiki/w/Spear)
- Arrows lose nearly all damage in water (JE). [full] — [Bow](https://minecraft.wiki/w/Bow)
- TaCZ Tweaks (1.50M downloads) lets admins restore shoot/reload while sprinting, disable crawl, add block piercing (first round) — [Modrinth](https://modrinth.com/mod/tacz-tweaks)
- TACZ lag compensation covers player-vs-player only, up to 1000 ms of history (first round) — [HitboxHelper](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java)

### Inferences
- Elytra strafing with automatics and sniping from elytra are obvious server-ban candidates: offer "allow firing while gliding" and a gliding spread penalty.
- Building cover mid-fight makes block penetration/destruction a balance knob: fragile-only by default, off by game rule for arenas.
- Organisers need: ammo refill on respawn, spawn protection (vanilla Resistance V effect works, since gun damage that respects effects is fully blocked), and spectator-safe kill feed.

### Gaps
- Ping limits, hit-registration opinion specific to Minecraft PvP communities, roleplay rules and spectator tooling: not researched to a quotable standard.

## Why do gun mods thrive or die?

### Takeaway
TACZ thrives on data-driven packs and add-ons; risks are version lag and dependency conflicts (port requests top its tracker).

### Cited Findings
- TACZ 34.0M Modrinth downloads with large third-party packs (Enchanted Arsenal 7.8M, LesRaisins 4.7M) (first round) — [TACZ](https://modrinth.com/mod/timeless-and-classics-zero), [Enchanted Arsenal](https://modrinth.com/mod/enchanted-arsenal)
- Unofficial ports exist because the main line stays on Forge 1.20.1: NeoForge 1.21.1 1.18M, Fabric 0.95M downloads (first round) — [port](https://modrinth.com/mod/tacz-1.21.1), [Refabricated](https://modrinth.com/mod/tacz-refabricated)
- Port and compatibility requests are the most-reacted TACZ issues — [tracker](https://github.com/MCModderAnchor/TACZ/issues) [full, titles]
- Point Blank reaches 1.20.1 to 26.1.2 on three loaders (first round) and has a 26.3 Fabric update request closed as outdated (#57) — [Modrinth](https://modrinth.com/mod/vics-point-blank)

### Inferences
- A mod current on 26.2 with both loaders, data-driven stats and documented hooks fills a real version gap: none of the big three was confirmed on 26.2+ except possibly Point Blank (26.1.2).

### Gaps
- Update cadence history of dead mods (Flan's, Techguns, CGM) not studied.

## PROPOSALS FOR PROJECT NUBLAR (recommendations, not findings)

1. **Balance anchor**: tune automatics at about d = 6 raw per body hit at 600 rpm with armour-bypass share 0.5 (scale d by rpm so damage per second matches). Result [computed]: 0.3 s naked, 0.4 to 0.5 s iron to netherite, 1.5 s netherite + Prot IV. This meets the 0.5 to 0.8 s target on iron to netherite at the low end; for 0.6 to 0.8 s use d = 5 (0.3 / 0.5 / 0.6 / 0.6 / 1.8 s).
2. **Per-gun role by bypass**: pistols/SMG low bypass (0.2) as anti-unarmoured, rifles 0.5, snipers/heavy 0.75. A sniper at 45 d, 0.75 one-shots up to netherite + Prot 0 and needs 2 hits vs Prot IV; a one-shot vs Prot IV needs about 67+ d, better left to a .50 class with a server ban switch.
3. **Server presets** (config, not code): "Vanilla armour + bypass" (default); "Arena" (gun-only linear armour scaling, so TTK is the same for every tier); "Hardcore" (no bypass). Separate multipliers: global damage, bypass, headshot, per-gun override, per-target class (player / dinosaur / other mob).
4. **Vanilla-honest damage types**: `nublar:bullet` and `nublar:bullet_ap` (the latter in `bypasses_armor`), with shooter as causing entity, distinct death messages; decide `is_projectile` deliberately (tagging it lets four pieces of Projectile Protection IV cut 80% instead of the 64% of Protection IV, about 1.8x the TTK of Prot IV and 5x that of unenchanted netherite; leave it out by default and let a datapack add it). Note `bypasses_armor` also bypasses shields, so the AP half would ignore shields unless handled: block the whole hit in code when the shield blocks.
5. **Invulnerability**: clear it per bullet; sum pellets into one hurt call.
6. **Hooks without a match system**: all gun state in item components (loaded, reserve, fire mode, attachments, skin, locked); `/nublar gun give|ammo set|add|infinite|loadout`; custom statistics (shots, hits, headshots, kills, damage, per gun and per species) so scoreboards can read them; advancement triggers/predicates (hit, kill, headshot, distance, gun tag, target tag); item and damage-type tags; game rules for gun block damage, lethal guns, gun PvP, attachment changes, firing while gliding; respect teams and `pvp`; fire cancellable events on shot/hit/kill/block break.
7. **Arena quality-of-life**: refill on respawn option, hit marker and kill feed scoped to nearby/team, spectator-safe HUD, shooting-range target that reports damage and TTK.
8. **Test gates**: netherite + Prot IV dummy, 150 ms ping dedicated server, shaders, elytra, shield.
