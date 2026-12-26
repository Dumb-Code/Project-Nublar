# Competitive FPS gunfeel: CoD/MW/Warzone, Apex, Titanfall 1/2, Halo, Destiny 1/2, Doom (2016/Eternal/Dark Ages)

Research date: 2026-12-25. Numbers are patch-dependent. Tags: [2nd] = secondhand (search summary, guide or community wiki, page not read directly); [old] = older version; [unverified] = sources conflict or are weak.

## Key question 1: What specific numeric values do these games use (TTK, RPM, mag, ADS, falloff, headshot multipliers, handling, reload)?

### Takeaway
TTK spans three bands: CoD about 0.15-0.35 s, Destiny primaries about 0.8-0.9 s (PvP), Halo about 1.5-2.4 s. Apex has full public per-gun data (R-301 sheet below); Titanfall 2 and Destiny's newest values are poorly covered.

### Cited Findings

**Call of Duty: Modern Warfare 4 (released Oct 2026), Black Ops 6, MW 2019**
- MW4 multiplayer TTK at 0-10 m (community tracker, undated, attachments unstated): assault rifles 144-324 ms (M4 296 ms, Kastov 762 300 ms, Hyeon Burst 144 ms), SMGs 200-340 ms, LMGs 203-291 ms — [codmunity MW4 TTK](https://codmunity.gg/ttk/mw4)
- Falloff examples, same table: M4 296 ms (0-10 m) / 306 (10-40 m) / 421 (40-80 m) / 488 (80-120 m), first damage drop 37.4 m. CSG-35 SMG drops at 10.5 m and 28.1 m, TTK 200 / 202 / 246 / 310 ms. X-58 Nyx SMG 300 ms close, 725 ms at 80-120 m — [codmunity MW4 TTK](https://codmunity.gg/ttk/mw4)
- [2nd] MW4 beta feedback: Infinity Ward raised TTK, reduced aim assist, and removed tactical sprint as a default (it became a perk) — [mp1st](https://mp1st.com/news/modern-warfare-4-beta-feedback-remove-tactical-sprint-default-increased-ttk); launch notes: [callofduty.com](https://www.callofduty.com/patchnotes/2026/10/call-of-duty-modern-warfare-4-launch-patch-notes) (fetch failed, not read)
- [2nd, old: BO6] Kompakt 92 SMG 220 ms TTK, ADS 225 ms; XM4 AR 296 ms, ADS 260 ms; AMES 85 320 ms, ADS 265 ms; sprint-to-fire examples 300->290 ms and 165->160 ms — [codmunity BO6](https://codmunity.gg/ttk/bo6), [Dexerto](https://dexerto.com/call-of-duty/fastest-time-to-kill-weapons-in-black-ops-6-ranked-2968079)
- [old: MW 2019] Reloads are weight-based (an LMG feels stiffer than an AR), one seamless clip each; separate empty (reload then rack) and tactical clips; new ADS reload keeps the gun on target — [Activision blog, animation](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Detailing-Advancements-in-Animation-and-Authenticity)
- [old: MW 2019] Viewmodel: "active idle" small muscle movements in place of slow sway; extra weapon motion on stairs; head leads and gun trails when looking around — [same](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Detailing-Advancements-in-Animation-and-Authenticity)
- [old: MW 2019] Sound layers: action mechanism voice (gas piston / bolt etc.), firing report, physics-driven shell casings, kick "thump", separate 1st-person perspective mics (about 90 mics per shot, 20 for the player), environmental reverb and slap echo, atmosphere, reflections that differ between open and tight spaces — [Activision blog, audio](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)
- [2nd] Reload cancel (press reload, then swap weapon) was removed in MW II (2022) and returned in MW III (2023) — [videogamer](https://www.videogamer.com/news/mw3-reload-cancel)

**Apex Legends** (community wiki, base stats without attachments; page undated) — all from [apexlegends.wiki.gg/AR](https://apexlegends.wiki.gg/wiki/AR) unless noted. Head multipliers computed from head/body.

| Gun | Body / Head | RPM | Mag | Reload tactical / empty (s) |
|---|---|---|---|---|
| R-301 (AR) | 13 / 23 | 810 | 21 | 2.4 / 3.2 |
| Flatline (AR) | 18 / 32 | 600 | 19 | 2.4 / 3.1 |
| Hemlok (burst AR) | 19 / 33 | 384 | 18 | 2.4 / 2.85 |
| R-99 (SMG) | 14 / 18 (falls to 11/14) | 1080 | 30 | 1.62 / 2.21 |
| Volt (SMG) | 15 / 19 | 720 | 19 | 1.44 / 2.03 |
| Spitfire (LMG) | 18 / 27 | 540 | 35 | 3.4 / 4.2 |
| Devotion (LMG) | 16 / 24 | 900 | 48 | 2.88 / 3.69 |
| G7 Scout (marksman) | 33 / 58 | 252 | 10 | 2.16 / 2.7 |
| Triple Take | 63 / 111 | 81 | 6 | 2.34 / 3.06 |
| Longbow (sniper) | 55 / 124 | 78 | 6 | 2.66 / 3.66 |
| Kraber (sniper) | 140 / 280 | 25 | 4 | 3.2 / 4.3 |
| Charge Rifle | 75-150 / 150 | 26 | 4 | 3.5 / 4.6 |
| Peacekeeper (shotgun) | 99 / 126 | 51 | 5 | 2.5 / 3.5 |
| Mastiff (shotgun) | 90 / 114 | 79 | 5 | per shell: 1.45 first (2.15 empty), about +0.5 each extra |
| Wingman (pistol) | 45 / 97 | 156 | 6 | 2.1 / 2.1 |
| RE-45 (pistol) | 12 / 18 | 780 | 18 | 1.5 / 1.95 |
| Bocek bow | 25-70 / 31-123 | 180 | unlimited | none |

- ADS movement speed multipliers by class: AR 0.5, SMG 0.75, LMG 0.4, marksman 0.425, sniper 0.35, pistol 1.0 — [wiki](https://apexlegends.wiki.gg/wiki/AR)
- Shotguns (except Mozambique) have 0 hip-fire spread; ADS spread applies only when airborne; L-STAR uses overheat instead of a magazine — [wiki](https://apexlegends.wiki.gg/wiki/AR)
- R-301 detail: ADS in 0.27 s, out 0.23 s; hip-fire spread radius crouch 5, stand 6.5, walk 8.5, sprint 9.5, air 9.5; ADS spread 0 (air 6); projectile speed 29,000 units/s (about 736 m/s); magazine with attachments 21/23/28/31 (37 gold); tactical reload 2.4 -> 2.16 s and empty 3.2 -> 2.88 s by stock tier — [wiki R-301](https://apexlegends.wiki.gg/wiki/R-301_Carbine)
- R-301 recoil is a pattern with a random component (the pattern itself is not published on the page); a 2019 patch raised vertical and horizontal recoil and "slightly" raised pattern randomness — [wiki R-301](https://apexlegends.wiki.gg/wiki/R-301_Carbine)
- Health is a fixed 100; shields are a second bar (classic tiers commonly listed 50/75/100/125) — [Dot Esports](https://dotesports.com/apex-legends/news/how-much-health-do-you-have-in-apex-legends) [2nd, unverified across seasons]; newer system uses levelled Shield Cores — [wiki EVO](https://apexlegends.wiki.gg/wiki/EVO_Point) [2nd]

**Titanfall 1 and 2**
- [2nd] R-201 carbine: 24-round magazine in multiplayer (30 with mod), 32 in campaign — [Titanfall wiki](https://titanfall.fandom.com/wiki/R-201_Assault_Rifle); Kraber-AP magazine 4 — [TF2 weapons wiki](https://titanfall2.fandom.com/wiki/Titanfall_2_Weapons)
- Mods change handling rather than damage: Speedloader (faster reload), Gun Ready (faster ADS) — [Titanfall wiki](https://titanfall.fandom.com/wiki/R-201_Assault_Rifle) [2nd]
- [old: TF1] DMR 120 damage at any range, 2.0x head, two body shots to kill a pilot — [Gameranx datamine](https://gameranx.com/updates/id/20713/article/titanfall-raw-weapon-stats-decrypted-titan-health-and-speed-revealed/)
- [2nd] Titan fights can last minutes while usual shooter fights are under 5 s; a GDC 2017 talk covers creating depth in that high-TTK layer — [GDC Vault, Pineda](https://gdcvault.com/play/1024056/Solving-Titan-Sized-Problems-Evolving)
- [2nd] Hip-fire is faster than aiming down sights and keeps a wider view; reviewers place TF2 TTK between Destiny and CoD — [Prima guide](https://primagames.com/eguides/titanfall-2-eguide/multiplayer/pilot-fundamentals), [GodisaGeek](https://godisageek.com/2016/12/titanfall-2-is-the-unsung-hero-of-2016-and-deserves-every-bit-of-your-attention/)

**Halo**
- Infinite BR75: 36 rounds + 216 reserve, 3-round burst, slight non-progressive recoil, no bloom, 2.5x zoom, TTK 1.55 s with headshot finish, 2.40 s body only; 7 bursts listed vs full shields — [Halopedia BR75](https://www.halopedia.org/BR75_battle_rifle) (page's shot counts are internally unclear)
- [2nd] MA40 36 rounds, Sidekick 12 rounds; Sidekick needs 7-10 shots vs a shielded Spartan — [Dot Esports](https://dotesports.com/halo/news/all-weapons-in-halo-infinite), [Halopedia Sidekick](https://www.halopedia.org/Sidekick)
- [2nd] PC Gamer: almost all Infinite weapons sit in a similar 1-2 s TTK window — [PC Gamer](https://www.pcgamer.com/halo-infinite-best-weapons)
- Halo 3 sniper: Griesemer's GDC 2010 talk is about raising the delay between shots from 0.5 to 0.7 s, and how much that 0.2 s changed play — [Game Developer](https://gamedeveloper.com/design/video-how-changing-i-halo-3-i-s-sniper-rifle-fire-rate-by-0-2-seconds-changed-the-game)
- Two-weapon carry limit since CE, one held at a time — [Halopedia weapons](https://www.halopedia.org/Weapons_(gameplay))

**Destiny 1 and 2** (PvP optimal TTK, chart dated May 2023 [old]) — [Blueberries](https://www.blueberries.gg/weapons/destiny-2-ttk/) [2nd]
- Hand cannon 140 RPM: 0.87 s (3 crits), 1.73 s body only
- Pulse 390 RPM 0.93 s; pulse 450 RPM 0.87 s; auto 450 RPM 0.80 s; auto 360 RPM 0.83 s
- Archetype = a fire-rate "frame" (140 hand cannon, 450 auto, and so on) with a fixed TTK per frame — [same](https://www.blueberries.gg/weapons/destiny-2-ttk/)

**Doom 2016 / Eternal / The Dark Ages**
- Doom 2016: no reloading at all; ammo is fairly plentiful as long as you keep moving and killing — [Bethesda](https://bethesda.net/en-EU/news/inside-doom's-brutally-fast-single-player-campaign)
- Eternal: ammo pools are shared across guns (Ballista shares cells with Plasma Rifle, 25 cells per shot; Super Shotgun shares shells with Combat Shotgun); BFG holds 2 shots; a meat-hook upgrade speeds Super Shotgun reload by 33% — [DoomWiki](https://www.doomwiki.org/wiki/Weapon), [GamingScan](https://www.gamingscan.com/doom-eternal-weapon-tier-list) [2nd]
- Dark Ages: only the shotguns carry over, the rest are new or heavily changed; Skullcrusher's fire rate and move speed build while firing; Railspike is the slow heavy shot — [PC Gamer](https://pcgamer.com/games/fps/i-think-only-the-shotguns-are-the-same-says-doom-the-dark-ages-director-otherwise-the-guns-are-brand-new-or-significantly-transformed), [PC Gamer Skullcrusher](https://www.pcgamer.com/games/fps/the-sickest-gun-from-doom-the-dark-ages-trailer-is-called-the-skullcrusher-and-does-such-horrible-things-to-demons-the-games-lead-dev-boasts-id-has-the-best-gore-in-the-industry) [2nd]

**Gears-style active reload (outside scope, for comparison)**
- A second button press at the right point on the reload bar speeds the reload; a perfect hit also boosts damage — [TheGamer](https://www.thegamer.com/best-active-reload-mechanics-games/) [2nd]

### Inferences
- Simple DPS from the Apex table (damage x RPM / 60): R-301 about 176, R-99 about 252, Flatline 180, Volt 180, Spitfire 162, Devotion 240, Peacekeeper about 84, Kraber about 58. Burst and one-shot guns trade DPS for per-hit damage.
- R-301 vs 100 HP + 100 shield needs 16 body shots, about 1.1 s; vs 100 HP alone 8 shots, about 0.52 s. A shield bar roughly doubles TTK without changing gun damage.
- Class identity in the data comes from several levers at once: damage per hit, fire rate, mag, reload time, ADS move speed, falloff distance, reload style (per shell, overheat, none).
- For Minecraft: a game tick is 50 ms and a mob/player normally has a hit invulnerability window, so CoD-style 200-300 ms TTKs are only 4-6 ticks, and fire rates above 1200 RPM or odd values (810 RPM = 1.48 ticks) need fractional-shot accumulation and i-frame handling. Halo/Destiny bands (0.8-1.5 s) leave more room for latency.
- A 20 HP Minecraft player maps to "100 HP" at 1 MC point = 5 reference damage.

### Gaps
- No reliable MW4/BO6 table with ADS, sprint-to-fire, mag size and headshot multiplier together; no MW 2019 numbers. MW4 launch patch notes did not load.
- Titanfall 2 damage, RPM, ADS ms, reload times, pilot HP: none verified (fandom page returned HTTP 402).
- Apex per-gun recoil patterns, projectile gravity and most ADS times not extracted.
- Halo CE-Reach per-weapon TTK; Infinite reload times and RPM.
- Destiny mag sizes, falloff metres, headshot multipliers, current (late 2026) TTKs.
- Doom per-weapon damage, capacities and swap timings.
- No reliable source found for sway values or camera-shake magnitudes in any game.

## Key question 2: Which design rules do developers state make a gun feel good?

### Takeaway
Developers say perceived power comes from sound, impact feedback and animation as much as from numbers, and recoil should be readable. id and Bungie's Halo team design weapons around a combat loop, with each gun holding a distinct job.

### Cited Findings
- Bungie weaponsmith Sage Merrill: do not trust raw figures such as DPS; players judge the whole package; "I can make a weapon overpowered just by tweaking the sound" — a gun players called useless was called overpowered after sound and shot-effect changes — [Mein-MMO (from Game Informer)](https://mein-mmo.de/en/destiny-overpowered-waffe-198,48479/)
- Same article: when a bug removed Gjallarhorn's rocket trails and impact feedback, testers thought the gun was too weak — [Mein-MMO](https://mein-mmo.de/en/destiny-overpowered-waffe-198,48479/)
- [2nd] Bungie animator David Helsby's GDC talk: first-person animation must feel responsive and physical; much of it comes down to the camera; Destiny places the aim point lower than usual — [GDC Vault](https://gdcvault.com/play/1022297/The-Art-of-First-Person), [GameRant](https://gamerant.com/destiny-smooth-fps-boxing/)
- [2nd, 2015] Bungie: higher flinch on snipers is intentional (lets the target escape); aim assist / target acquisition is the "secret sauce", and higher range stat gives better aim assist — [PlanetDestiny interview](https://planetdestiny.pcinvasion.com/?p=24945)
- [2nd, 2017] Bungie's Mark Noseworthy: recoil feels good on a controller thanks to haptics and aim-assist magnetism; mouse recoil was heavily reduced on PC — [DSOGaming](https://www.dsogaming.com/news/destiny-2-there-will-be-no-recoil-on-all-weapons-on-the-pc)
- MW4 creative director Joe Cecot: weapons should "feel like real weapons, but they shouldn't feel frustrating"; recoil should be "more understandable and more clear"; some unwieldiness is deliberate so attachments have something to improve — [TechRadar](https://www.techradar.com/gaming/consoles-pc/modern-warfare-4-developer-breaks-down-the-most-advanced-weapon-simulation-in-call-of-duty-history-we-want-them-to-feel-like-real-weapons-but-they-shouldnt-feel-frustrating)
- Same interview: balance changes in MW II made it less fun and responsive, which the team learned from; article also reports a system to stop muzzle smoke hiding targets — [TechRadar](https://www.techradar.com/gaming/consoles-pc/modern-warfare-4-developer-breaks-down-the-most-advanced-weapon-simulation-in-call-of-duty-history-we-want-them-to-feel-like-real-weapons-but-they-shouldnt-feel-frustrating)
- [2nd] Respawn said its pilot mobility changes aimed to improve gunplay, not to slow movement — [EA tech test post](https://careers.ea.com/games/titanfall/titanfall-2/news/tech-test-and-feedback); wanted every weapon to feel unique — [PC Gamer](https://pcgamer.com/titanfall-2-interview-on-mechs-modes-and-the-new-campaign)
- Halo "golden triangle": Bungie's name for the weapons + grenades + melee core, all always available as options — [Halopedia](https://www.halopedia.org/Weapons_(gameplay))
- [2nd] Halo "30 seconds of fun": Griesemer's shorthand for the core combat loop (this is a Halo idea, not a Destiny one) — [Engadget interview](https://www.engadget.com/2011-07-14-half-minute-halo-an-interview-with-jaime-griesemer.html)
- [2nd] Griesemer's balance talk warns that fairness is not the same as balance — [Game Developer](https://gamedeveloper.com/design/video-0-2-seconds-to-balancing-i-halo-3-i-s-sniper-rifle)
- Doom Eternal (Hugo Martin): every gun, upgrade and demon has a purpose that pushes the player forward; guns are the tools, the AI is the problem; resources come from aggression (chainsaw = ammo, glory kill = health, flame belch = armour); weak points give frequent feedback — [Game Developer](https://www.gamedeveloper.com/design/the-aggressive-resource-management-of-i-doom-eternal-i-)
- Push-forward rules as analysed by a designer: remove anything that slows the player or forces retreat (including reload); resupply must be one action away; prefer short cooldowns (about 20 s) over hoardable hard caps — [Game Developer blog](https://www.gamedeveloper.com/design/how-doom-s-push-forward-design-cured-my-hoarder-syndrome) (third-party author, not id)
- Dark Ages (Martin): "You solve problems with your shield, you gain things with your fists, and you hurt things with your guns"; slow, visible projectiles inspired by the original Doom — [Digital Trends](https://www.digitaltrends.com/gaming/doom-the-dark-ages-hands-on-preview/), [GamesRadar](https://gamesradar.com/games/fps/doom-the-dark-ages-is-introducing-big-changes-to-combat-because-id-software-came-to-one-core-realization-every-projectile-mattered-in-the-original-doom) [2nd]

### Inferences
- Transferable rules: (1) every gun needs a job that no other gun does better; (2) spend effort on sound, hit reaction and impact FX before raising damage; (3) recoil should be a learnable shape with small randomness; (4) flinch, falloff and reload time are balance levers that do not touch damage; (5) decide per mode whether reload is a skill/risk beat (PvP) or friction to remove (PvE horde).

### Gaps
- No Infinity Ward or Respawn GDC talk on gun feel was located; GDC Vault talks were not watched (listings and write-ups only). No 343 statement on gun feel found.

## Key question 3: How do they separate PvP and PvE balance?

### Takeaway
Destiny 2 keeps separate PvE and PvP damage values and patches them independently; Doom is PvE-first and balances guns through ammo economy and enemy counters; CoD, Apex and Halo tune one gun sheet mainly for PvP.

### Cited Findings
- Bungie: Destiny 2 balances PvE separately from PvP so either team can change its sandbox without affecting the other — [Windows Central](https://www.windowscentral.com/destiny-2s-separation-pve-and-pvp-balancing-good-thing)
- [old: 2018] Some guns had triple crit damage in PvE and a much smaller PvP crit multiplier — [PCGamesN](https://www.pcgamesn.com/destiny-2/destiny-2-beta-review-pve-pvp-balancing) [2nd]
- [2024] Bungie's Final Shape weapon preview gave hand cannons +5% damage vs Majors, marked PvE only — [Bungie](https://www.bungie.net/7/en/News/Article/weapon_tuning_the_final_shape) [2nd]; 2025 previews still list separate PvP-targeted changes — [Ash & Iron preview](https://bungie.net/7/en/News/Article/weapon_tuning_preview_ashiron) [2nd]
- [old] Before Forsaken, Bungie shortened Crucible TTK with a PvP damage increase across weapons — [PC Gamer](https://pcgamer.com/destiny-2-ramps-up-pvp-weapon-damage-for-quicker-time-to-kill) [2nd]
- Titanfall 2 runs two TTK layers: fast pilot fights and minutes-long Titan fights designed with their own depth — [GDC Vault](https://gdcvault.com/play/1024056/Solving-Titan-Sized-Problems-Evolving) [2nd]
- Doom: PvE counters are situational (carcass shields sit close, so a rocket would hurt you; use a shotgun first) — [Game Developer](https://www.gamedeveloper.com/design/the-aggressive-resource-management-of-i-doom-eternal-i-)
- Dark Ages lets players set parry window, enemy projectile speed, daze duration and resource pickup values with sliders — [Bethesda](https://slayersclub.bethesda.net/en-AU/news/doom-the-dark-ages-gameplay-modifiers) [2nd]

### Inferences
- For Project Nublar: give each gun a PvP damage value and a separate vs-dinosaur multiplier (data-driven), so dino HP scaling never changes matches. Doom-style exposed match sliders (damage, reload, ammo, spread) would serve player-made minigames.

### Gaps
- No Destiny per-archetype PvE:PvP damage ratios. No official separate PvE tuning statement found for CoD Zombies or Halo Firefight.

## Key question 4: Which HUD elements are standard and which are distinctive?

### Takeaway
Standard: crosshair, hitmarker with a distinct headshot variant, mag/reserve counter, kill confirmation. Distinctive elements (damage numbers, shield-state readability, colour-coded parry cues) vary by game, and sources found here are thin.

### Cited Findings
- Halo 5 and Infinite show a different hitmarker for headshots — [Halopedia Head shot](https://www.halopedia.org/Head_shot)
- [2nd] PC Gamer pre-launch: in Infinite it was hard to tell whether a target still had shields or how hurt they were; Halo 3 had better shield readability — [PC Gamer](https://pcgamer.com/8-things-halo-infinite-needs-to-improve-before-release)
- 343 looked at adding colour options for damage and HUD colours — [Halo Waypoint S1 report](https://www.halowaypoint.com/news/season-1-outcomes-report) [2nd, old]
- Dark Ages lets players recolour colour-coded cues (such as parry projectiles) and remove or adjust HUD elements — [Game Informer review](https://gameinformer.com/review-in-progress/2025/05/09/doom-the-dark-ages-review-in-progress) [2nd]
- There is design criticism of hitmarkers as a crutch against diegetic feedback — [PC Gamer](https://www.pcgamer.com/uk/games/fps/hit-markers-are-an-fps-crutch/) [2nd, opinion]

### Inferences
- General genre knowledge, NOT verified by sources in this pass, treat as a checklist: Destiny and Apex show floating damage numbers (white body, yellow crit; Apex tints by shield tier) with toggle/stacking options; CoD shows an X hitmarker plus a distinct kill marker and sound, killfeed and score popup; Destiny's reticle differs per weapon class and ADS changes to a sight; Halo shows a per-weapon reticle that reddens on a target in range; Titanfall shows kill/XP callouts.
- For a mod: ship hitmarker, head variant, kill confirm sound and ammo counter; make damage numbers optional (they also cost rendering time with many guns).

### Gaps
- No sourced description of Destiny, Apex, CoD or Titanfall HUD details.

## Key question 5: Hitscan vs projectile per game, and why?

### Takeaway
The general trade is documented (hitscan is cheap and reliable; projectiles add travel time, drop and dodge play at higher cost), but per-game developer rationale was mostly not found. Apex is confirmed projectile-based.

### Cited Findings
- Apex R-301 has a finite projectile speed (about 736 m/s), and the wiki lists a projectile drag field — [wiki R-301](https://apexlegends.wiki.gg/wiki/R-301_Carbine), [wiki](https://apexlegends.wiki.gg/wiki/AR)
- Halo mixes both: Assault Rifle hitscan, Needler projectile — [Wikipedia Hitscan](https://en.wikipedia.org/wiki/Hitscan) [unverified: the search summary did not clearly say which of its sources made this claim]
- Hitscan is cheap and reliable to compute and suits close-range play; projectile simulation costs more system and server resources; slow projectiles deliberately make long-range hits harder — [80.lv](https://80.lv/articles/how-does-shooting-work-in-games-hitscan-and-projectile-ballistics), [GameDesignSkills](https://gamedesignskills.com/game-design/hitscan/) [2nd]
- Dark Ages: slow, dodgeable and parryable enemy projectiles by design — [GamesRadar](https://gamesradar.com/games/fps/doom-the-dark-ages-is-introducing-big-changes-to-combat-because-id-software-came-to-one-core-realization-every-projectile-mattered-in-the-original-doom) [2nd]

### Inferences
- Widely understood but not source-verified here: CoD multiplayer and Warzone use fast ballistic bullets on long guns (Warzone with visible drop); Destiny primaries are effectively hitscan with rockets/grenades/bows as projectiles; Titanfall 2 pilot guns are mostly projectile with a few hitscan snipers/specials.
- For Minecraft optimisation: use server raycasts (no entity per bullet) for bullet guns, draw tracers as client-only effects, and spawn real entities only for slow weapons (rockets, grenades, darts, arrows). A "virtual projectile" (ticked segment raycast without an entity) gives travel time and drop at low cost.

### Gaps
- No developer statement explaining hitscan vs projectile choice for any of the six franchises; per-weapon hit detection for CoD, Destiny and Titanfall unverified.
