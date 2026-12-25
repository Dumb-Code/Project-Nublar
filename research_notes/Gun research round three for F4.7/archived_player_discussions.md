# Player opinion on Minecraft gun mods, on first and third person, and on dart and lethal guns against dinosaurs

Research date: 2026-12-25 (UTC).

**Read this first: nothing here was read from an archive.** The fetch tool refused web.archive.org ("Claude Code is unable to fetch from web.archive.org"). The search tool refused reddit.com ("not accessible to our user agent"). I did not use curl, mirrors or Reddit archive services to get the same content by another route. So there are no Wayback links, no snapshot dates and no "read-in-full (archived)" items. Reddit, CurseForge comments and video pages remain gaps.

Tags:
- **[page]**: a live public page opened with the fetch tool. The tool returns a small model's rendering of the page, so quotes are close but must be re-checked before anyone publishes them. Long threads gave page 1 only.
- **[search]**: search-result summary only.
- **[earlier]**: taken from the earlier notes (`player_and_server_needs.md`, `minecraft_gun_pvp_community.md`), not re-read.
- **[inference]**: my judgement.
- Forum posts are **opinion** unless said otherwise.

## What do players think about first person and third person for shooting?

### Takeaway
In the threads read, the loudest complaint about third person in PvP is that the camera sees past cover without exposing the body. Many of the same players still want third person for vehicles, travel and seeing their character, or want the server to choose.

### Cited Findings
**Thread counts (visible replies only, my tally of the fetch tool's tables)**
- Arma Reforger, "1st person or 3rd person?", 2025-02-01, 15 of 18 replies: 8 first, 3 mixed (first on foot, third for vehicles or prone), 0 third only, 4 none. "1st for infantry and 3rd for most vehicles". [page] — [thread](https://steamcommunity.com/app/1874880/discussions/0/604146915402101102)
- ARC Raiders, "Remove 3rd person, or flop like marathon", 2025-05-05, 15 of 67: 4 first, 4 third, 7 no stance. "needs to be first person with the option of third for those who want it"; "I love 3rd person." [page] — [thread](https://steamcommunity.com/app/1808500/discussions/0/600777690323099053)
- DayZ, "Help me to understand third person players", 2018-12-05, 13 replies, 8 users: 3 users third, 1 (the poster) first, 3 both, 1 neutral. "plus for me its mor fun to shoot in third person"; "3PP provides better spatial awareness and field of view". [page] — [thread](https://steamcommunity.com/app/221100/discussions/0/1745605598703841038)
- PUBG, "FPP - The argument for", 2017-08-24, 15 of 312: by author, 3 for first, 2 for third. "First person puts everyone on a level field". The poster counts "being able to see around corners and trees and peek over rocks and walls" as the unfair part. [page] — [thread](https://steamcommunity.com/app/578080/discussions/1/1473095331489225891/)
- Hell Let Loose, request for a third-person mode, 2021-02-06, 15 of 38: 13 against it in this game, 2 no stance, only the opening poster for it. "This would do nothing more than allow people to look around corners". [page] — [thread](https://steamcommunity.com/app/686810/discussions/0/3109142236150661053/)
- Hell Let Loose, "3rd person view ?", 2019-11-16, 9 posts: opposition to third person on foot, one poster for an option ("The game is NOT being 'ruined' by a TPP option"), discussion of third person in transports, and a point that others' reload and sprint animations must match what the player sees. [page] — [thread](https://steamcommunity.com/app/686810/discussions/0/3338785229800150566/)
- Arma 3, which view do you prefer, 2013-06-05, 15 of 29: 4 first, 3 third (1 only when driving), 6 both, 2 neutral. "You see above walls, hills, corners, without risking yourself." [page] — [thread](https://steamcommunity.com/app/107410/discussions/0/864969482098975461)
- Other games where posters call third-person PvP unfair (Stay Out, PUBG, a Rust thread compares it to wallhacking, Back 4 Blood). [search] — [ARC Raiders second thread](https://steamcommunity.com/app/1808500/discussions/0/600777204942535255)

**Over-the-shoulder camera**
- The Forever Winter, 2024-09 to 2025-04, about 8 posters asked for a shoulder swap: "we can only see around corners on the right hand side"; "There's no way of a 3rd person over the shoulder shooter without shoulder switch." One asked for over-the-shoulder aim from the normal third-person distance instead of a jump into first person: "over the shoulder aiming with the normal, further back, third person perspective, not into first person." [page] — [thread](https://steamcommunity.com/app/2828860/discussions/0/4839770900411301931)

**Minecraft servers and mods**
- GunColony (a gun PvP server; rules posted 2017-09-19, updated 2025-05-24): in PvP modes "do not use F5 third-person view or Sound Subtitles"; Mob-Arena allows both. F3+B hitboxes are banned in PvP. [page] — [rules](https://guncolony.com/guncolony-server-rules/)
- A "Disable F5" mod adds a game rule that blocks third person, with a second rule that keeps it for Superb Warfare vehicle drivers. [search] — [Modrinth](https://modrinth.com/mod/disable-f5)

### Inferences
- The split is by use, not only by taste: first person for fair infantry PvP, third person for vehicles, travel and looks. A server switch for view in PvP, with a vehicle exception, matches both the Minecraft evidence and the other games. [inference]
- An over-the-shoulder camera needs a shoulder swap key from the start. [inference]
- An opt-in "lock first person in PvP" setting is what GunColony asks players to do by hand. Vanilla cannot enforce it. [inference]

### Gaps
- No Minecraft forum or Reddit debate on F5 fairness was read. The view threads are from military and extraction shooters.
- No vote poll was found. The tallies are posts in a self-selected thread.

## What do players say about guns with third person, animation, camera, player-model and shader mods?

### Takeaway
The clearest third-person problems with TACZ are shots that do not meet the crosshair under shoulder cameras, third-person reload animations that lag behind the first-person ones, and other mods overwriting the gun-holding pose.

### Cited Findings
- TACZ #114 (2024-07-14, closed 2026-10-18): "the shots don't line up with the crosshair" with Shoulder Surfing. A collaborator wrote it "needs to be fixed but it's not a high priority". [page] — [#114](https://github.com/MCModderAnchor/TACZ/issues/114)
- TACZ #648 (2026-03-01): a player wants a static crosshair for guns and a dynamic one for other items; the Shoulder Surfing author's workaround was to delete the plugin file inside the TACZ jar. [page] — [#648](https://github.com/MCModderAnchor/TACZ/issues/648)
- Shoulder Surfing #443: TACZ crash and an aim direction bug in versions 5.0.0 to 5.0.3. [search] — [#443](https://github.com/Exopandora/ShoulderSurfing/issues/443)
- Separate projects exist only to fix this: third-person crosshair and recoil for Leawind's Third Person, and ssr-camera-fixes for Shoulder Surfing (also stops the held gun locking the body to the crosshair). [search] — [Leawind compat](https://modrinth.com/mod/tacz-leawinds-third-person-compats), [ssr-camera-fixes](https://github.com/Seramicx/ssr-camera-fixes)
- TACZ #75 (2024-06-28): "Reloading and inspect animations in third person, etc." Added in 1.0.2. [page] — [#75](https://github.com/MCModderAnchor/TACZ/issues/75)
- TACZ #663 (2026-03-25): third-person reload "still plays the old third person animation instead of the new first person animation". No comments. [page] — [#663](https://github.com/MCModderAnchor/TACZ/issues/663)
- TACZ #230 (Real Camera, 2024-09-15, closed 2026-10-18 as duplicate): guns do not render in first person; players found a binding setting as a workaround; in third person the gun points down and muzzle flash and casings are misplaced. "Just wish if they would just try to make it work together". [page] — [#230](https://github.com/MCModderAnchor/TACZ/issues/230)
- TACZ #303 (2024-11-18): on a modded server, only hands in an M249 pose are drawn, which breaks aiming; closed as a duplicate of #214 and #284. [page] — [#303](https://github.com/MCModderAnchor/TACZ/issues/303)
- Epic Fight overwrites TACZ's third-person gun pose, so the player falls back to the vanilla walk; the patch author says TACZ plays the full-body third-person gun animation only with PlayerAnimator present, else an arm-only pose. [search] — [epic-tacz](https://github.com/Ardelhite/epic-tacz)
- At least three more add-ons or packs exist to repair Epic Fight with TACZ. [search] — [first-person compat](https://www.curseforge.com/minecraft/mc-mods/epic-fight-tacz-first-person-compat), [Tijon's Epic Arsenal](https://www.curseforge.com/minecraft/mc-mods/tijons-epic-arsenal-tacz)
- First-person Model mod draws duplicate arms or breaks the hands; two compat mods exist. [search] — [compat](https://www.curseforge.com/minecraft/mc-mods/tacz-first-person-model-compatibility)
- Better Combat can tilt the torso in third person when looking up or down. [search] — [fix pack](https://modrinth.com/mod/fa-player-extension-x-better-combat)
- TACZ #406: extra player renderers (paper doll, Yes Steve Model) do not draw while a gun is held. [search, title only] — [#406](https://github.com/MCModderAnchor/TACZ/issues/406)
- GunColony allows shaders only if they give no advantage, keeps flashbang blindness mandatory, and bans movement mods, damage indicators, entity minimaps and non-smooth toggle zoom mods. [page] — [rules](https://guncolony.com/guncolony-server-rules/)
- Shader, Sodium and Iris conflicts are a large theme on gun-mod trackers (TACZ: 81 keyword matches). [earlier] — [TACZ search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sodium+OR+iris+OR+oculus+OR+shader+OR+%E5%85%89%E5%BD%B1)

### Inferences
- "Works with animation mods" means the gun pose must survive other mods' `setupAnim` hooks and must not depend on an optional library to show reloads to others. [inference]
- Shots must start from one server ray that the shoulder camera aims correctly, and each gun crosshair needs its own static/dynamic option. [inference]

### Gaps
- Figura, Not Enough Animations, Yes Steve Model, Emotecraft, Vivecraft and controller mods: no player discussion was read this round.
- Download-ranked popularity of animation mods was not researched here.

## Which gun mods do players prefer, and what do they praise, dislike and ask for?

### Takeaway
This round did not get the community comparisons it was meant to get: Reddit, CurseForge comments and videos were not readable. Only guide and roundup pages compare the mods, and they are editorial.

### Cited Findings
- Roundups name TACZ for realism and customisation, Superb Warfare for vehicles and large battles, MrCrayfish for ease, Point Blank for a Minecraft-fitting look and loader support. Editorial, not player opinion. [search] — [ChampBop](https://champbop.com/minecraft/best-minecraft-gun-mods/), [CurseForge blog](https://blog.curseforge.com/best-minecraft-gun-mods)
- TACZ's CurseForge page shows "Comments (3.1k)" but the fetch returned none of them. [page] — [comments](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero/comments)
- Techguns thread, page 21 (2017-02 to 2017-03): praise ("Great mod!", "Amazing mod, though I have some slight nitpicks"); complaints of guns that "linger" after shots, slow projectiles, scope zoom not working, "The Minigun doesn't spin up", lag near army bases, crashes, and "gun doesn't work well with 3rd person"; requests for new weapons, armed enemies and a shield item; questions on how to craft fuel and tanks. [page] — [thread](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2728771-techguns-guns-worldgen-npcs-machines-and-more?page=21)
- WeaponMechanics reviews: praise for performance with many players; about 0.2 s delay on right click; a request for hand animations when holding and reloading. [search] — [reviews](https://www.spigotmc.org/resources/weaponmechanics-guns-in-minecraft.99913/reviews) (the page itself returned 403)
- Armour: "Prot 4 Netherite is proving to be a massive issue" (Point Blank #75, 2026-11-17). No second armour complaint was found this round. [earlier] — [#75](https://github.com/vicmods/pointblank-issues/issues/75)

### Inferences
- Complaints that recur across the 2017 Techguns thread and the 2024 to 2026 trackers are shot feedback, third-person behaviour, performance and crafting clarity. [inference]

### Gaps
- Reddit (r/feedthebeast, r/ModdedMinecraft, r/Minecraft, r/MinecraftMod, r/admincraft, r/CompetitiveMinecraft): refused, not read.
- CurseForge and Modrinth comments, Planet Minecraft (403), Spigot (403), Hypixel (nothing found), MCMod comments (nothing found), YouTube (no comparison video surfaced): not read.
- No player opinion on attachments, recoil feel, reload style or ammo crafting in Minecraft was read in quotable form.

## What do gun servers change or ban?

### Takeaway
Only one public gun-server rule page was read (GunColony). It controls information advantage (third person, subtitles, hitboxes, mods, spectator ghosting) more than the guns themselves.

### Cited Findings
- GunColony: no gun or armour bans on the page; no F5, subtitles or hitboxes in PvP; no ghosting from spectator view; no exploits, movement mods, gameplay macros or entity minimaps. [page] — [rules](https://guncolony.com/guncolony-server-rules/)
- Mojang's 2023 enforcement treated firearms on commercial servers as non-compliant, with a reported exception for fictional "blasters" and "lasers"; secondhand and partly "allegedly". Check current Usage Guidelines before relying on it. [search] — [PCGamesN](https://www.pcgamesn.com/minecraft/bans-guns)
- Pack changes (damage multiplier 0.35, halved ammo yield, re-gated recipes, removed stock guns) are covered in the earlier notes. [earlier] — [deepslate PR 70](https://github.com/Blake-DK/deepslate-works/pull/70), [project-commonwealth](https://github.com/theasshats/project-commonwealth/blob/main/docs/GUN-PACKS.md)

### Inferences
- A server needs switches for: PvP view lock, shoulder camera, hit markers and damage numbers, and spectator information. [inference]
- A commercial server may not be able to use real firearm names. Data-driven display names would let an owner rename guns. [inference]

### Gaps
- No other gun-server rules, wiki or match format page was found; rules appear to live on Discords.

## What do dinosaur-game players want from tranquilizers and lethal weapons?

### Takeaway
In three Jurassic World Evolution threads, players who asked for lethal weapons framed them as an emergency option with a cost, and others objected on theme. Tranquilizer wishes are: shoot from ground vehicles, dose that fits size and hit place, and ammo that is not too costly.

### Cited Findings
**Lethal option** (distinct users counted by me)
- 2018-06-25: lethal wanted as an option by about 5 posters; "lethal force would be a cool option too"; "high risk - high reward"; against: age rating and "Killing people is different than killing an animal"; one prefers selling problem animals. [page] — [thread](https://steamcommunity.com/app/648350/discussions/1/1728701877471516742/)
- 2021-02-02 (12 replies): 3 users for a lethal option, 2 against, the rest neutral or sedation is enough. "add an actual lethal option to the tranq gun". [page] — [thread](https://steamcommunity.com/app/648350/discussions/1/3105764348178112906/)
- 2021-06-10 (11 replies, JWE2): about 4 for, mostly conditional ("only for outbreaks"), 1 against, 1 for restricted use. "I would like to have lethal weapons as an option." [page] — [thread](https://steamcommunity.com/app/1244460/discussions/0/5446521858547051793/)

**Tranquilizers**
- "Is there really no way to tranq a dino without the helicopter building?" (2018); "how the fk do you manually tranq these stupid dinos" (2025). [page] — [thread](https://steamcommunity.com/app/648350/discussions/1/1728701877450660342)
- Requests for dart fire from jeeps as in the first game, and complaints about a 30k cost per tranquilization in challenge mode. [search] — [Frontier thread](https://forums.frontier.co.uk/threads/tranquilizing-from-the-jeep.621584/) (Frontier returned 403 to the fetch tool)
- Requests that dart effect depend on the body part hit and on dart type per dinosaur size, and that darts be manufactured. [search] — [anatomy thread](https://forums.frontier.co.uk/threads/could-the-effectiveness-of-tranquilizers-and-medical-darts-take-the-dinosaurs-anatomy-into-consideration.598607)
- A first-person dart rifle mode was asked for. [search] — [thread](https://forums.frontier.co.uk/threads/dart-rifle-in-1st-person-mode.599614)
- Reported failures: darts stuck with no sedation, a full sleep bar and no fall, frozen animals. [search] — [Steam](https://steamcommunity.com/app/1244460/discussions/0/5764050278018261519/)
- ARK, 2015-10-08 (10 posts): darts "Still not worth the cost"; others say they are good because they do less damage and more torpor; one says guns are for PvP, not dinosaurs. [page] — [thread](https://steamcommunity.com/app/346110/discussions/0/481115363858862937)
- ARK wiki talk, 2015-10-11: a player says tranquilizer shots did far more damage than listed and every Argentavis died. [page] — [talk page](https://ark.wiki.gg/wiki/Talk:Tranquilizer_Dart)
- Primal Carnage: Extinction patch note: full tranquilization lasts 3 s, extended by more darts, and a quarter of stamina returns on recovery (fact from patch notes, not opinion). [search] — [patch notes](https://steamdb.info/patchnotes/10115718)

### Inferences
- The park wishes line up with decided design (sleep meter by mass, overdose harm, lethal server switch). Add: dart fire from vehicle seats, a visible sleep state so a player can tell a dart registered, and never a state where the meter is full and nothing happens. [inference]

### Gaps
- JurassiCraft, Jurassic World Reborn and Prehistoric Nature player comments: not found.
- Frontier forum pages could not be opened; those items are search summaries only.

## How often does each theme appear, what is praised, disliked and asked for, and what are the 20 clearest wishes?

### Takeaway
Third-person fairness and third-person mod behaviour are the two themes with the most new evidence. The wish ranking is my judgement, not a measured vote.

### Cited Findings
**Theme counts** (number of separate threads, issues or pages in this round; [page] plus [search]; links are in the sections above)

| Theme | Count | Example |
|---|---|---|
| Third person wanted or defended, at least as an option | 6 view threads | [Arma 3](https://steamcommunity.com/app/107410/discussions/0/864969482098975461) |
| Third-person peeking called unfair | 5 opened view threads, plus search items | [PUBG](https://steamcommunity.com/app/578080/discussions/1/1473095331489225891/) |
| Third person tied to vehicles | 4 threads | [Reforger](https://steamcommunity.com/app/1874880/discussions/0/604146915402101102) |
| Animation, camera or model mod conflict with guns | 7 (#230, #303, #406, Epic Fight, First-person Model, Better Combat, Real Camera #115) | [#230](https://github.com/MCModderAnchor/TACZ/issues/230) |
| Third-person crosshair or aim wrong | 5 | [#114](https://github.com/MCModderAnchor/TACZ/issues/114) |
| Third-person animations missing or wrong | 5 | [#663](https://github.com/MCModderAnchor/TACZ/issues/663) |
| Lethal weapons against dinosaurs wanted | 3 threads | [JWE2](https://steamcommunity.com/app/1244460/discussions/0/5446521858547051793/) |
| Dart or tranquilizer cost too high | 3 | [ARK](https://steamcommunity.com/app/346110/discussions/0/481115363858862937) |
| Dart from vehicles or on foot | 2 | [JWE](https://steamcommunity.com/app/648350/discussions/1/1728701877450660342) |
| Shoulder swap | 2 | [Forever Winter](https://steamcommunity.com/app/2828860/discussions/0/4839770900411301931) |
| Armour or netherite balance | 0 new (1 earlier) | [PB #75](https://github.com/vicmods/pointblank-issues/issues/75) |
| Opinion on attachments, ammo crafting | 0 quotable | none |

**Praised**: realism, attachments depth and data-driven packs (TACZ), vehicles (Superb Warfare), ease (MrCrayfish), plugin performance with many players (WeaponMechanics). Editorial or search-level. — [roundup](https://champbop.com/minecraft/best-minecraft-gun-mods/), [reviews](https://www.spigotmc.org/resources/weaponmechanics-guns-in-minecraft.99913/reviews)

**Disliked**: seeing past cover in third person ([HLL](https://steamcommunity.com/app/686810/discussions/0/3109142236150661053/)); shots missing the crosshair ([#114](https://github.com/MCModderAnchor/TACZ/issues/114)); broken rendering with other mods ([#303](https://github.com/MCModderAnchor/TACZ/issues/303)); costly darts ([ARK](https://steamcommunity.com/app/346110/discussions/0/481115363858862937)); lag, delayed shots and a minigun that does not spin ([Techguns](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2728771-techguns-guns-worldgen-npcs-machines-and-more?page=21)).

**Server owners change**: third person, subtitles, hitboxes, information mods, ghosting ([GunColony](https://guncolony.com/guncolony-server-rules/)); damage, ammo yield, recipes, stock content ([earlier, deepslate](https://github.com/Blake-DK/deepslate-works/pull/70)).

**20 clearest player wishes** (ranked by my judgement of breadth and directness)

| # | Wish | Evidence |
|---|---|---|
| 1 | Guns render and animate correctly with other animation, camera and model mods | [#230](https://github.com/MCModderAnchor/TACZ/issues/230), [#303](https://github.com/MCModderAnchor/TACZ/issues/303), [epic-tacz](https://github.com/Ardelhite/epic-tacz) |
| 2 | Shots land on the crosshair in third person, including shoulder cameras | [#114](https://github.com/MCModderAnchor/TACZ/issues/114), [ssr-camera-fixes](https://github.com/Seramicx/ssr-camera-fixes) |
| 3 | Full reload, inspect and hold animations in third person, matching first person | [#75](https://github.com/MCModderAnchor/TACZ/issues/75), [#663](https://github.com/MCModderAnchor/TACZ/issues/663), [HLL 2019](https://steamcommunity.com/app/686810/discussions/0/3338785229800150566/) |
| 4 | PvP servers can lock first person | [GunColony](https://guncolony.com/guncolony-server-rules/), [HLL](https://steamcommunity.com/app/686810/discussions/0/3109142236150661053/), [PUBG](https://steamcommunity.com/app/578080/discussions/1/1473095331489225891/) |
| 5 | Third person stays available as a choice | [Arma 3](https://steamcommunity.com/app/107410/discussions/0/864969482098975461), [DayZ](https://steamcommunity.com/app/221100/discussions/0/1745605598703841038) |
| 6 | Third person for vehicles even where foot combat is first person | [Reforger](https://steamcommunity.com/app/1874880/discussions/0/604146915402101102), [Disable F5](https://modrinth.com/mod/disable-f5) |
| 7 | Shoulder swap on the over-the-shoulder camera | [Forever Winter](https://steamcommunity.com/app/2828860/discussions/0/4839770900411301931) |
| 8 | Shots that register at once, with no lingering aim or delay | [Techguns](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2728771-techguns-guns-worldgen-npcs-machines-and-more?page=21), [WM reviews](https://www.spigotmc.org/resources/weaponmechanics-guns-in-minecraft.99913/reviews); earlier: [TACZ #228](https://github.com/MCModderAnchor/TACZ/issues/228) |
| 9 | Work with shaders, Sodium and Iris | earlier: [TACZ search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sodium+OR+iris+OR+oculus+OR+shader+OR+%E5%85%89%E5%BD%B1) |
| 10 | No FPS or server lag | [Techguns](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2728771-techguns-guns-worldgen-npcs-machines-and-more?page=21); earlier: [TACZ #801](https://github.com/MCModderAnchor/TACZ/issues/801) |
| 11 | Armour balance that holds up to Protection IV netherite without one-shotting the unarmoured | earlier: [PB #75](https://github.com/vicmods/pointblank-issues/issues/75) |
| 12 | Server control of damage, ammo, recipes and stock guns | earlier: [deepslate](https://github.com/Blake-DK/deepslate-works/pull/70) |
| 13 | Per-gun crosshair style | [#648](https://github.com/MCModderAnchor/TACZ/issues/648) |
| 14 | A lethal option against dinosaurs for emergencies, with a cost | [JWE](https://steamcommunity.com/app/648350/discussions/1/3105764348178112906/), [JWE2](https://steamcommunity.com/app/1244460/discussions/0/5446521858547051793/) |
| 15 | Darts fired on foot and from vehicles | [JWE](https://steamcommunity.com/app/648350/discussions/1/1728701877450660342), [Frontier](https://forums.frontier.co.uk/threads/tranquilizing-from-the-jeep.621584/) |
| 16 | Darts affordable enough to use | [ARK](https://steamcommunity.com/app/346110/discussions/0/481115363858862937) |
| 17 | Clear, reliable sedation feedback | [JWE2](https://steamcommunity.com/app/1244460/discussions/0/5764050278018261519/) |
| 18 | Dose depends on size (and perhaps hit place) | [Frontier](https://forums.frontier.co.uk/threads/could-the-effectiveness-of-tranquilizers-and-medical-darts-take-the-dinosaurs-anatomy-into-consideration.598607) |
| 19 | Mechanical parts that visibly work (minigun spin-up, scope zoom) | [Techguns](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2728771-techguns-guns-worldgen-npcs-machines-and-more?page=21) |
| 20 | Clear in-game information on how to craft ammo and fuel | [Techguns](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2728771-techguns-guns-worldgen-npcs-machines-and-more?page=21) |

### Inferences
**How representative this is: weakly.**
- About 20 pages were opened, mostly Steam threads and GitHub issues. Threads are self-selected and often page 1 of many.
- The first-person evidence comes from other games, mainly military shooters, whose players lean to first person. Minecraft players may differ.
- GitHub issues show breakage, not what players enjoy.
- Dinosaur opinion is mostly Jurassic World Evolution (a park manager, not a shooter) and 2015 ARK.
- The Minecraft community sources the lead most wanted (Reddit, comments, videos) are missing. Wishes 9 to 12 rest largely on earlier-round sources.
- No count here is a vote count or a share of players.

### Gaps
- To close the main gap, a person could paste chosen Reddit threads or comment pages into the session, or ask server Discords for their gun rules.
