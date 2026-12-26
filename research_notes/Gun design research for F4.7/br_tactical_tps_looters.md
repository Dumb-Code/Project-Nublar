# Gun design: battle royale, tactical, third-person and open-world/looter shooters (notes as of December 2026)

Confidence tags used below: **[page]** = I read the page itself. **[snippet]** = the figure comes from a search-result summary only; verify before quoting it. **[multi-URL]** = the summary drew on several results and the exact page for the claim is not certain. **[rumor/preview]** = not official.

## Key question 1: Concrete numbers and per-game fact sheets (bullet model, physics, balance, ammo, HUD, PvP/PvE)

### Takeaway
The clearest official numbers are Battlefield 6's (close-range TTK 200-300 ms, drop bites past 150 m), PUBG's (LMG table, 735-915 m/s), Rainbow Six Siege's limb multipliers, and Gears E-Day's active reload bonuses of 10-15%. Fortnite moved hitscan to projectile and back, and now uses a hybrid: hitscan near, projectile far.

### Cited Findings

#### Fortnite (Epic)
- Bullet-model history: hitscan originally; most or all guns became projectile with travel and drop around Chapters 4-5; Chapter 2 Remix reverted to hitscan except snipers; Chapter 6 Season 1 was announced as all-hitscan with no travel time or drop. [snippet] [multi-URL] [VideoGamer](https://www.videogamer.com/?p=1124757), [ComicBook](https://comicbook.com/gaming/news/fortnite-chapter-6-hitscan-weapons), [SiegeGG](https://siege.gg/news/hitscan-coming-to-fortnite-in-chapter-6)
- Later hybrid: MK-Seven and Deadeye AR shots became projectiles beyond 100 m (hitscan inside). [snippet] [multi-URL] [VideoGamer](https://www.videogamer.com/?p=1117758)
- Chapter 7 DMR (Vector 7): hitscan under 100 m, drop from 100 m+; damage falloff starts at 28 m and is still significant at 70 m. [snippet] [multi-URL] [Boostmatch tier list](https://boostmatch.gg/blog/fortnite/articles/fortnite-chapter-7-season-2-item-tier-list)
- The Vengeful Sniper (Chapter 7) fires a real projectile with noticeable drop; max crit cited as 196. [snippet] [multi-URL] [PC Gamer](https://www.pcgamer.com/fortnite-best-weapons)
- Deadeye AR (stats listed as current since v39.00): Common 22 damage, 121 DPS, 2.75 s reload; Legendary 26 damage, 143 DPS, 2.25 s reload; headshot 1.75x. A Jan 9 2026 hotfix (v39.20) cut medium/long/max range damage. [snippet] [Fortnite Wiki](https://fortnite.fandom.com/wiki/Deadeye_Assault_Rifle); Beebom gives 45 headshot (1.73x) [Beebom](https://beebom.com/fortnite-weapons-tier-list/amp)
- Enforcer AR Legendary: 42 body damage, 164 DPS, 2.25 s reload, headshot 1.67x (wiki says 1.7x). [snippet] [Beebom](https://beebom.com/fortnite-weapons-tier-list/amp), [Fortnite Wiki](https://fortnite.fandom.com/wiki/Enforcer_AR)
- Classic AR: Medium Bullets, 1.5x headshot, hitscan (in the hitscan eras), first-shot accuracy added in v3.4. Tap-firing while standing still (not hip-fire) gives no bloom; bloom is a cone that grows with sustained fire. [snippet] [Fortnite Wiki](https://fortnite.fandom.com/wiki/Assault_Rifle)
- A Chapter 7 Season 4 "Sharpshooter Override" raises accuracy and reduces recoil and bloom. [snippet] [multi-URL] [Z2U](https://www.z2u.com/detail/fortnite-sharpshooter-override-and-hacker-sprites-are-live-effects-loot-hacks-and-more.html)
- Epic's 2017 accuracy post exists but returned 403 to me: [Epic](https://www.fortnite.com/news/battle-royale-accuracy).

#### PUBG
- DMR update 42.1 (SLR): muzzle velocity 840 to 870 m/s, stated reason: easier long-range hits on moving targets and less drop. [snippet] [PUBG 42.1](https://pubg.com/news/10179)
- LMGs [page] [PUBG Meta Rotation dev letter](https://pubg.com/news/10874):

| Gun | Ammo | Damage | RPM | DPS (page) | Muzzle vel. | Reload |
|---|---|---|---|---|---|---|
| RPD | 7.62 | 43 | 750 | 537.5 | 735 m/s | 5.2 s |
| M249 | 5.56 | 41 | 800 | 546.7 | 915 m/s | 5.962 s |

- Same letter [page]: LMG reloads cut about 25% to about 5 s (still the slowest class on purpose); peak vertical recoil about -10%, post-recovery recoil about +10%; horizontal recoil up to -30%. "Meta rotation" about every four months gives one class bigger buffs, then reverts them. [PUBG](https://pubg.com/news/10874)
- Update 43.1: LMG ADS time 0.30 to 0.37 s; M249/RPD extra vehicle damage removed, MG3's reduced. [snippet] [PUBG 43.1](https://pubg.com/en/news/11057)
- Kar98k base damage 79, AWM 105 (PC); Kar98k velocity was raised about 20-25 m/s with less drag in one patch. A level-3 helmet does not save you from an AWM headshot. [snippet] [PUBG Wiki](https://pubg.wiki.gg/wiki/Kar98K), [PUBG Wiki snipers](https://pubg.wiki.gg/wiki/Sniper_Rifles)

#### Rainbow Six Siege (Siege X, Year 11)
- Headshot is effectively an instant kill (described as x50 multiplier). [snippet] [multi-URL] [PC Gamer](https://www.pcgamer.com/ubisoft-is-making-major-changes-to-how-damage-is-dealt-in-rainbow-six-siege)
- Limb penetration (introduced 2019, Y4S4): arm/hand and leg hits 0.75x vs 1-2 armor and 0.65x vs 3 armor; a second target behind the first takes 70%; damage uses the most lethal area the bullet path crosses; DMRs and snipers have full penetration. [snippet] [Ubisoft dev blog](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/3JoP5bWperGVXX3N0nNHlM/dev-blog-limb-penetration-system)
- Walls and furniture are penetrable; metal and concrete are not. [snippet] [R6 Wiki](https://rainbowsix.fandom.com/wiki/Bullet_Penetration)
- Recoil: a 2017 overhaul made a multi-stage, non-random recoil path per bullet [Ubisoft](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/1k3EGuOGxKxe6mhOlFBhbj/weapon-recoil-overhaul); Y7S3 raised vertical recoil on ARs, SMGs, LMGs and machine pistols [Ubisoft](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/2vKaDckg5VPV1ViA4p8KM/y7s3-pre-season-designers-notes); Y11S4 notes (Nov 2026) tune controller recoil and add the MBZ-19 with an "approachable, consistent" pattern [Ubisoft](https://www.ubisoft.com/en-gb/game/rainbow-six/siege/news-updates/2cTl5xJwzbwVnmhlz18dbd/y11s4-designers-notes). [snippet]
- Y10S3.03 (Oct 2025): Glaive-12 damage 63 to 67, drop-off extended to 15 m. [snippet] [multi-URL] [MP1st](https://mp1st.com/title-updates-and-patches/rainbow-six-siege-x-update-y10s3-03-balancing-changes-patch-3-12-1-000-117)

#### Gears of War (incl. E-Day, released Oct 2026 per pre-launch listings)
- Gears 5: Gnasher lost its active reload damage bonus; a good timed reload loads 3 shells, a perfect one loads all 6. [snippet] [GameSkinny](https://www.gameskinny.com/xkvzk/5-biggest-changes-to-gears-5-the-good-the-bad-and-the-inverse-omen)
- Perfect reload gives a temporary damage boost; you can active-reload an already full magazine to bank it before a fight; timing window is shown on the HUD and differs per weapon. [snippet] [Gears Wiki](https://gearsofwar.fandom.com/wiki/Active_Reload), [Twinfinite](https://twinfinite.net/guides/gears-5-perfect-reload-how/)
- E-Day: the Active Reload bar moved to screen center by default (option to restore top-right); some weapons get unique active-reload effects. [snippet] [TrueAchievements](https://www.trueachievements.com/news/gears-of-war-e-day-active-reload), [TechRadar](https://www.techradar.com/gaming/the-coalition-says-active-reload-is-an-iconic-feature-that-has-been-updated-for-gears-of-war-e-day-and-some-weapons-also-have-additional-reload-mechanics)
- E-Day Gnasher reload can be cancelled by firing to keep shells already loaded, forfeiting the perfect-reload bonus. [snippet] [GamesRadar](https://www.gamesradar.com/games/gears-of-war/active-reload-may-be-an-iconic-gears-of-war-feature-but-that-isnt-going-to-stop-the-coalition-from-making-changes-to-it-for-e-day/)
- E-Day post-launch versus tuning [page] [TechTimes](https://www.techtimes.com/articles/332478/20261211/gears-war-e-day-december-10-update-nerfs-prototype-lancer-rifle-gnasher-shotgun-gains-range.htm) (secondary outlet):
  - Dec 10 2026: Gnasher non-gib damage 1,250 to 1,350; hip pellet spread .85 to .75; perfect-reload damage bonus 15% to 10%. Prototype Lancer 73 to 71 per bullet, sustained-fire inaccuracy +10%.
  - Nov 6: Retro Lancer reload bonus 15% to 10%; Gut-Puncher multiplier 1.5x to 1.25x.
  - Gnasher capacity cut from 8 to 6.
- Original Gears of War (2006) mags, not Gears 5: Lancer 60, Gnasher 8. [snippet] [Prima](https://primagames.com/eguides/gears-war-eguide/art-of-war/fundamentals-of-gameplay)

#### Battlefield 3 to 6
- BF6 official gunplay post, update 1.3.3.0 (June 30 2026) [page] [EA](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay):
  - Target close-range automatic TTK 200-300 ms. 300-400 ms was rejected because it would make winning while outnumbered nearly impossible. The update slows average TTK without changing best-case TTK.
  - More drag: bullets lose velocity and drop significantly past 150 m. Muzzle velocity reduced for most guns, especially SMGs. More long-range spread; deviation rises after the first shot (favors burst/tap). Less random recoil direction on many automatics.
  - Limb and lower-torso multipliers reduced (not shotguns/sidearms). Headshot multipliers for automatics slightly up. Hollow Point / Synthetic Tip raise headshot to 1.50x or 1.75x (1.57-1.8x on automatics) and reduce penetration. Attachments cost points from a budget.
  - Sniper "sweet spot" bands: SV-98 54-75 m, M2010 75-100 m, PSR 90-120 m, L115 100-133 m. A rainbow-tinted scope glint warns a target they are in the sweet spot; pinging shows the range.
- Guides disagree on BF6 base headshot multipliers (1.34x general, 1.5x DMR, 1.75x sniper vs a claimed 2.0x). [snippet] [SenseOS](https://senseos.gg/guides/battlefield-6/gunplay/), [NerdBurglars](https://nerdburglars.net/gameguides/how-battlefield-6-handles-damage-and-skill-matchmaking/)
- BF6 reload: an empty reload gives one round less than a tactical reload (no chambered round), reported as intentional. [snippet] [EA forums](https://forums.ea.com/discussions/battlefield-6-general-discussion-en/reload-a-100-full-mag-after-emptying-a-clip-instead-of-skipping-the-last-bullet/12930777)
- BF3 suppression: added by DICE to represent the fear of being shot at; after launch the suppression radius around the player was enlarged, stronger the closer the bullet; community was split and many disliked it. [snippet] [EA BF3 gameplay design](https://www.ea.com/en-gb/news/battlefield-3-inside-dice-gameplay-design)

#### Star Wars Battlefront I and II (DICE)
- Blasters use heat, not magazines: a curved meter under the reticle; at full, the gun locks briefly. [snippet] [EA Help (2015 game)](https://help.ea.com/in/help/star-wars/star-wars-battlefront/learn-how-to-play-star-wars-battlefront1)
- Battlefront II: on overheat, press reload while the marker is in the yellow zone to cool instantly; each success shrinks the zone; failure lengthens the lockout. You can also vent manually before overheating. Zone width and position differ per gun. [snippet] [Twinfinite](https://twinfinite.net/guides/star-wars-battlefront-2-active-reload-how/), [GamePressure](https://www.gamepressure.com/star-wars-battlefront-2/tips-and-advise/zda5cd), [GameRant](https://gamerant.com/star-wars-battlefront-2-beginner-mistakes-starter-guide/)
- Per-gun data model: damage range, falloff start/end, heat per shot, passive cooldown rate, cooldown delay, venting time, overheat penalty time. Snippet example: A280 passive cooldown 0.3 heat/s with a 5 s delay (units unverified). [snippet] [Battlefront Wiki DICE stats](https://battlefront.fandom.com/wiki/Weapon_Statistics/DICE)
- E-11 falloff start was raised from 5 to 20 in one patch. [snippet] [multi-URL] [Stevivor](https://stevivor.com/news/star-wars-battlefront-2-update-tweaks-heroes-classes-weapons)

#### Borderlands (focus BL4, 2025)
- Manufacturers: Order, Ripper, Daedalus, Tediore, Maliwan, Jakobs, Vladof, Torgue. Tediore: thrown like a grenade instead of reloading. Maliwan: switch between two elements. Order: charge to fire more rounds at once. Torgue: explosive. [snippet] [GamerBlurb](https://gamerblurb.com/articles/borderlands-4-all-weapon-manufacturers-guide), [Borderlands Wiki](https://borderlands.fandom.com/wiki/Manufacturer)
- Licensed parts: a gun can carry another maker's part that changes behavior (Atlas, COV, Hyperion exist only as parts). Slots by rarity: wiki says Common 0, Uncommon 1, Rare 2, Epic 3, Legendary 2 + legendary part; GamerBlurb says 1/2/3/4/3 + unique. [snippet] [Wiki parts system](https://borderlands.fandom.com/wiki/Borderlands_4_Parts_System), [GamerBlurb parts](https://gamerblurb.com/articles/borderlands-4-weapon-parts-guide-licensed-parts-explained)
- Gearbox claims about 30 billion procedural combinations. [snippet] [GamesRadar](https://www.gamesradar.com/games/borderlands/borderlands-4-laughs-in-the-face-of-borderlands-3s-1-billion-guns-as-gearbox-says-theres-30-billion-this-time-which-the-devs-kept-track-of-using-a-matrix-style-wall-of-weapons)
- Three enemy bars: flesh (red), shield (blue), armor (yellow); each element is strong or weak per bar (e.g. Corrosive up to 175% vs armor, weak vs flesh and shield; Radiation DoT lasts 4 s). Sources conflict on exact percentages. [snippet] [Mobalytics](https://mobalytics.gg/borderlands-4/guides/elemental-damage-guide), [GamesRadar](https://www.gamesradar.com/games/borderlands/borderlands-4-elements-elemental-damage)
- Armor shields give 10% damage reduction; energy shields recharge only when not taking damage. [snippet] [Borderlands Wiki shields](https://borderlands.fandom.com/wiki/Shields/Borderlands_4)

#### Cyberpunk 2077 (2.0+)
- Three gun families: Power (bullets ricochet off surfaces), Tech (charge mode), Smart (bullets home if you have Smart Link cyberware; otherwise an ordinary gun; lower damage to pay for homing). HMGs overheat and stop for a few seconds. [snippet] [Fextralife Smart](https://cyberpunk2077.wiki.fextralife.com/Smart+Weapon), [Fextralife Weapons](https://cyberpunk2077.wiki.fextralife.com/Weapon), [TheGamer](https://www.thegamer.com/cyberpunk-2077-power-tech-smart-weapons-cyberware-explained/)
- Update 2.1: charge-mode tech guns (Senkoh LX, DR-12 Quasar, HA-4 Grit) got steadier and about +15% charged damage; Quasar headshot bonus +150% to +175%; smart base damage lowered and offset by dedicated perks. [snippet] [CDPR 2.1 notes](https://www.cyberpunk.net/en/news/49597/update-2-1-patch-notes)

#### GTA VI (released Nov 19 2026), GTA V, Red Dead Redemption 2
- GTA VI reviews: gunplay praised as snappy, accurate and distinct per gun, more like Max Payne 3; critics say it is only "fine", enemies can absorb 7-8 shots and get up, RDR2 sold impact better, and smoke/glare hide targets. [snippet] [multi-URL] [Creative Bloq](https://www.creativebloq.com/reviews/gta-6-review-holy-sh-t-its-good), [Yomimono](https://yomimono.id/grand-theft-auto-vi-review-finds-vice-city-denser-than-its-gunplay)
- GTA VI carry limit: up to two sidearms and two longarms (hint text quoted by guides), spares in your vehicle trunk or an Ammu-Nation locker; characters can hand guns to each other. [snippet] [fan sites] [GG6 Wiki](https://gg6wiki.com/guides/basics/weapons/), [All GTA World](https://allgtaworld.com/guides/gta-6-weapons-inventory)
- GTA VI aiming: free aim by default with adjustable light stickiness; color-coded target marks separate lethal from disabling shots (co-studio head Rob Nelson, Famitsu, as relayed). [snippet] [rumor/preview-grade] [Van Other Level](https://vanotherlevel.com/gta-6-gun-system-explained/)
- Pre-launch preview (TGG, not Rockstar): more recoil and crisper sound than GTA V, rifles need bursts, shoulder swap returns from RDR2. [page] [rumor/preview] [Beebom](https://beebom.com/gta-6-gunplay-overhauled-with-free-aim-more-recoil-and-tactical-shooting/)
- RDR2: guns degrade from soot and lose stats until cleaned with gun oil (red stat bars warn); shotguns and rifles degrade fastest, revolvers slowest; upgraded holster slows wear 20%, weapon wrap 10%; special ammo (split point, high velocity, explosive); Dead Eye slow-motion meter refilled by consumables. [snippet] [GTABase](https://www.gtabase.com/red-dead-redemption-2/guides/red-dead-redemption-2-guide-combat-system-weapons-dead-eye-and-more), [Fandom article](https://www.fandom.com/articles/red-dead-redemption-2-guns)

### Inferences (for Project Nublar)
- A Minecraft tick is 50 ms. BF6's 200-300 ms TTK is 4-6 ticks; with 20 HP players and a 600 RPM rifle (one shot per 2 ticks), 5 damage per hit gives a kill on the 4th hit at 300 ms (the first shot is at t=0).
- 735-915 m/s is about 37-46 blocks per tick. At Minecraft fight ranges (under 100 blocks) that is indistinguishable from hitscan in 2-3 ticks, so the Fortnite-style hybrid (instant ray near, simulated shot only for slow or far projectiles) is also the cheapest for the 100 fps floor: no bullet entities, tracers as client-only visuals.
- Falloff and drop should be scaled to Minecraft distances, not copied in metres.
- Perfect-reload bonuses of 10-15% are the current safe band; E-Day cut 15% to 10%.
- A rotating featured class (PUBG) is a cheap way to keep server matches fresh via datapack/config values.
- Siege-style wall penetration needs per-block hardness tags; limit it to a tag list so park walls and dinosaur enclosures are not shot through.
- PvE: Borderlands' 2-3 health-bar types map naturally to dinosaurs (hide/armor/flesh) and tranquilizer ammo, without full procedural loot.

### Gaps
- No reliable current numbers for: Fortnite bloom values, projectile speeds, rarity damage steps across the loot pool; BF3/4/V/2042 velocities and suppression values; BF6 mag sizes and reload times; PUBG headshot multipliers, drag and zeroing on PC; Siege damage-falloff ranges; Cyberpunk charge times, penetration and smart lock values; GTA V/Online weapon stats (not researched); RDR2 damage numbers; Borderlands 1-3 specifics; Battlefield magazine-discard (I found no source that BF6 discards partial mags; CS2 is the recent shooter that does, per [AOL/CS2 article](https://www.aol.com/articles/valve-forces-us-ditch-almost-121034894.html), outside this scope).
- HUD details (hitmarkers, damage numbers, ping) were mostly not found for any game in this set; only Gears (center reload bar), Battlefront (heat arc under reticle), BF6 (sweet-spot glint and ping) and GTA VI (lethal/disable marks) are sourced.
- Ragdoll, impact response and destruction: no technical sources gathered.
- GDC talks: only one session note (Mattson 2024) surfaced.

## Key question 2: What makes third-person gunplay feel good vs first-person, and how is camera-vs-muzzle mismatch handled?

### Takeaway
Aim from the camera, then verify from the muzzle: trace camera-to-crosshair, then barrel-to-hit-point, and let an obstruction become the real hit. Third person also needs bigger weapon silhouettes and shot effects placed where the body does not hide them.

### Cited Findings
- Three traces (Forrest Smith, Monday Night Combat) [page] [Game Developer](https://www.gamedeveloper.com/design/opinion-adventures-with-guns-in-a-third-person-shooter):
  1. hand to barrel tip (catches a barrel poking through geometry);
  2. camera into the world (finds the crosshair point);
  3. barrel tip to that point; if blocked, the obstruction is the hit point.
  - The weapon trace was capped at about 7 m: it blocks shooting from behind cover but still lets players hit partly covered enemies.
  - Penetrating weapons use one trace to the farthest target.
  - Moving the trace origin to the barrel, or moving the crosshair dynamically, both caused problems and were rejected.
  - Mismatch scales with on-screen distance between barrel and crosshair: shoulder weapons rarely have it, hip weapons more; slight zoom reduces it. Effects may clip from the barrel; players rarely noticed. Tracer origin varies (Halo Reach: forehead; Gears: barrel).
- A 2024 GDC session describes a second probe following the camera probe that only checks environment. [snippet] [GDC Vault notes](https://media.gdcvault.com/gdc2024/Slides/GDC+slide+presentations/Mattson_Derek_ASecondShot_Notes.pdf)
- A developer with both camera modes: third-person guns look small behind the player, so the equipped gun is hard to identify, and the body can block shot effects. [snippet] [multi-URL] [ModDB](https://www.moddb.com/games/escape-from-biostation/news/the-challenge-and-reward-of-third-person-shooting)
- First person gives better support for precise aiming; perspective differences force separate tuning of movement and shooting. [snippet] [multi-URL] [Game Developer](https://www.gamedeveloper.com/disciplines/first-vs-third-person-a-matter-of-perspective)

### Inferences
- Minecraft third person has a centered camera and no shoulder offset by default. An over-the-shoulder camera while aiming would be needed; server-side use an eye-position ray (matches the first-person crosshair) plus the muzzle block check only for the third-person case, and show a small "blocked" crosshair marker.
- The 7 m cap scales to a few blocks.
- Give each gun family a distinct silhouette, because most viewing in third person and by other players is at a distance.

### Gaps
- No primary source on Gears, GTA or Fortnite aim-offset animation or camera distances; no developer interview comparing recoil presentation across the two views.

## Key question 3: Which non-ammo (or modified) reload systems exist, and what do they buy?

### Takeaway
Five patterns: overheat with a cooling minigame, active reload, charge, throw-as-reload, and maintenance wear. Each swaps a passive wait for a decision or a skill check.

### Cited Findings
- Overheat + timed cool (Battlefront II): no ammo counting; rewards rhythm; success shrinks the next window, so spam gets riskier. [snippet] [GamePressure](https://www.gamepressure.com/star-wars-battlefront-2/tips-and-advise/zda5cd)
- Active reload (Gears): speed + 10-15% damage (E-Day) or partial/full shell load (Gears 5 Gnasher). [page/snippet] [TechTimes](https://www.techtimes.com/articles/332478/20261211/gears-war-e-day-december-10-update-nerfs-prototype-lancer-rifle-gnasher-shotgun-gains-range.htm), [GameSkinny](https://www.gameskinny.com/xkvzk/5-biggest-changes-to-gears-5-the-good-the-bad-and-the-inverse-omen)
- Shell-by-shell cancel with forfeited bonus (E-Day Gnasher): a readiness-vs-power choice. [snippet] [GamesRadar](https://www.gamesradar.com/games/gears-of-war/active-reload-may-be-an-iconic-gears-of-war-feature-but-that-isnt-going-to-stop-the-coalition-from-making-changes-to-it-for-e-day/)
- Charge: Cyberpunk tech guns (more damage) and Borderlands Order guns (more rounds per shot). [snippet] [CDPR](https://www.cyberpunk.net/en/news/49597/update-2-1-patch-notes), [GamerBlurb](https://gamerblurb.com/articles/borderlands-4-all-weapon-manufacturers-guide)
- Throw-as-reload: Borderlands Tediore. [snippet] [GamerBlurb](https://gamerblurb.com/articles/borderlands-4-all-weapon-manufacturers-guide)
- Wear and cleaning: RDR2, a slow maintenance loop rather than a combat reload. [snippet] [GTABase](https://www.gtabase.com/red-dead-redemption-2/guides/red-dead-redemption-2-guide-combat-system-weapons-dead-eye-and-more)

### Inferences
- Energy or lab weapons (stun, shock) fit overheat: no ammo items or entities, one client-side bar, good for minigames. Rifles and shotguns fit magazines with optional active reload. Server should validate the reload window with latency tolerance.
- Wear/cleaning suits the park-tool loop but would annoy in match modes; make it a toggle.

### Gaps
- No source states measured effects (retention, skill expression) of these systems.

## Key question 4: How do looter games keep many guns distinct?

### Takeaway
Distinctness comes from a few behavior rules per maker (not stats), then parts that cross those rules, then elements keyed to enemy defense types, with rarity controlling how many parts stack.

### Cited Findings
- Maker = behavior (Tediore throw, Maliwan dual element, Order charge, Torgue explosive). [snippet] [GamerBlurb](https://gamerblurb.com/articles/borderlands-4-all-weapon-manufacturers-guide)
- Licensed parts mix maker behaviors; rarity sets slot count; retired makers survive as parts. [snippet] [Borderlands Wiki](https://borderlands.fandom.com/wiki/Borderlands_4_Parts_System)
- Elements vs flesh/shield/armor bars. [snippet] [Mobalytics](https://mobalytics.gg/borderlands-4/guides/elemental-damage-guide)
- Fortnite rarity is a small ladder: Deadeye Common to Legendary is 22 to 26 damage (+18%) and 2.75 to 2.25 s reload (-18%). [snippet] [Fortnite Wiki](https://fortnite.fandom.com/wiki/Deadeye_Assault_Rifle)
- Cyberpunk separates by firing rule (ricochet / charge / homing), with homing gated on an implant and paid for in damage. [snippet] [Fextralife](https://cyberpunk2077.wiki.fextralife.com/Smart+Weapon)

### Inferences
- For a mod: 3-5 "maker" behaviors x 2-3 part slots x 2-3 ammo types gives variety from data files without new art per combination.
- For fair PvP keep the rarity spread small (under about 20%) or offer a "normalized rarity" match rule.

### Gaps
- No Gearbox talk or numbers on how they balance or cull procedural combinations; Jakobs, Daedalus, Ripper behaviors not sourced.

## Key question 5: How do BR (and large-map) games tune for long engagement ranges?

### Takeaway
They use travel time and drop (at least beyond a threshold), damage falloff, a slower long-range class with higher skill cost, and recoil/bloom that punishes spraying at range.

### Cited Findings
- Fortnite: hitscan near, projectile beyond 100 m for some guns; DMR falloff from 28 m; snipers stay projectile. [snippet] [VideoGamer](https://www.videogamer.com/?p=1117758), [PC Gamer](https://www.pcgamer.com/fortnite-best-weapons)
- PUBG: projectile velocity is the DMR lever (840 to 870 m/s). [snippet] [PUBG 42.1](https://pubg.com/news/10179)
- BF6: more drag past 150 m, lower muzzle velocity, more long-range spread, sniper sweet-spot bands with a visible glint as counterplay. [page] [EA](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay)
- Siege is the opposite case: close maps, instant headshot kill, penetration through soft walls. [snippet] [Ubisoft](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/3JoP5bWperGVXX3N0nNHlM/dev-blog-limb-penetration-system)

### Inferences
- Minecraft fights sit mostly inside render distance (tens to low hundreds of blocks), so "long range" should start around 40-60 blocks: falloff and mild drop there, scopes and a glint for snipers. These thresholds are my estimate and need playtesting.
- Offer a match-rules toggle set (headshot multiplier, TTK scale, drop on/off) so arena and BR-style minigames can share one weapon set.

### Gaps
- No Epic, PUBG or EA statement with engagement-distance telemetry; Warzone-style tuning was outside this assignment.
