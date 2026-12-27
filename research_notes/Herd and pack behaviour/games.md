# What a player sees animal groups do in three games

Research date: 2026-12-27. Public sources only. No game was played and no video was watched. Two player screenshots of Jurassic World Evolution 3 were viewed [J11].

Already held by the project, not repeated here:
- Group sizes of the six species in the Jurassic World Evolution games: `docs/codebase-analysis.md` section 11.16.
- Prehistoric Kingdom Update 17 hunting, leader, stalk and dominance rules: `docs/plan/engineering-backlog.md` rows D520-D527.
- Frontier said Planet Zoo species are tuned by idle behaviour (zebra and elephants herd): `research_notes/Multipart hitbox hybrid design/game_ai_large_agents.md` line 54.
- `docs/codebase-analysis.md` and `docs/plan/feature-specs.md` name these games only for sound sourcing.

How to read the marks: `official` = developer or publisher text. `player` = a player report or review (one person's view). `press` = a journalist. `encyclopedia` = the in-game reference text, which describes the **real animal** and is not proof of what the game animal does. "not stated" = nothing found in what was read.

## In short
- **Planet Zoo 2** officially has "formations": a group picks one action together, with migrate, defend, flee and neutral types [P1]. One bug report says herds do not show up in zoo habitats, and one review says the promised formations are missing [P12, P9].
- **Prehistoric Kingdom** shows a leader with a crown icon [K4]. Members follow the leader and share eating, drinking and resting by species [K1].
- **Jurassic World Evolution 3** has an alpha: the most dominant animal of a territory fights the current one for the place [J9]. The player sees a crown icon [J11]. A group's movement shape was not found.
- None of the three states a spacing distance.

## (a) Jurassic World Evolution 3 (2025)
- **Spacing:** distance not stated.
- **The group as a unit:** animals of one species that share a space form a "Territory", and their needs are judged on it [J9]. They satisfy social needs through herding and socialising [J2]. Species differ by sex and age, and blood relatives act differently from strangers [J1]. Psittacosaurus live in close small herds [J1].
- **Daily rhythm:** eating, drinking and sleeping are needs [J2]. A player review says dinosaurs "nap in the sun" [J5, player].
- **Alpha, how shown:** a small orange crown, beside the sex symbol in an animal's hover card and as a badge on its icon on the site map [J11, player screenshots]. Any sign on the animal's body or in how it behaves: not stated.
  - Contest: the animal with the highest dominance in a territory tries to become alpha by fighting the current one. Dominance comes from combat stats, infamy (from hunting, fighting, scars, breakouts) and traits [J9].
  - Players: both sexes can be alpha. One saw a female Stegosaurus keep the place against a male; another says most alphas in their parks are female [J12].
- **How a group moves:** a reviewer writes that herds migrate together when threatened [J18, press]. A player complains that animals of one species do not stay with their herd and head off in different directions [J13, player]. Who leads, and the shape on the move: not stated.
- **Rest and sleep together:** not stated. A player says dinosaurs fall asleep anywhere, not in the nest or bed built for them [J14]. A patch fixed a juvenile Utahraptor sleeping with open eyes [J4].
- **Make-up and limits:** social needs count the adult population, the number of males and females, and dislike of neighbouring species [J9]. 75+ species breed and keep families [J2]. A family unit is female, male and juvenile variants [J1]. Several herd animals need at least one male in the group for full comfort [J8, secondary]. Utahraptor do best in small groups and should live alone or with scavengers [J3]. A larger population needs more space and terrain [J9]. Official numbers per species: not found.
- **Too few or too many:** the unmet social need lowers Comfort [J9]. Low comfort makes sickness and escape attempts more likely, and dinosaurs sometimes fight each other out of agitation [J9]. A visible sign of loneliness: not stated.
- **Two groups or species meeting:** where territories overlap, a liked species or type can share; a disliked one, or one with no listed preference, adds discomfort [J9]. Dinosaurs also fight over the territory of other species [J9]. The free update of 21 Oct 2026 changed some likes and dislikes, and a "Chaos" sandbox preset raises combat and lowers cohabitation tolerance [J4].
- **Young:** some stay close to young, others ignore them [J1]; some species are even hostile to their own [J9]. Parents fight any dinosaur that threatens their young [J9]. Very sociable juveniles may follow adults of another species [J7]. Psittacosaurus juveniles interact with all adults [J1]. Utahraptor adults and juveniles are unsettled when apart [J3]. A patch note mentions a chase between adult and juvenile Sarcosuchus as a social interaction [J4].
- **Danger, stampede, regroup:** herds move off together when threatened, in one reviewer's words [J18]. Stampede and regrouping: not stated. One developer example from tuning: a Compsognathus chasing off a Tyrannosaurus that wants its young [J1].
- **Hunting and sharing:** carnivores hunt prey inside their territory, from feeders or other dinosaurs [J9]. A free patch let scavengers group hunt goats [J17]. A player praises pack hunting by small carnivores but says others of the victim's species do not help, so fights are "one vs many" [J6]. A player says a carnivore can kill another dinosaur and leave without eating it [J15]. Another asks for predators to eat together, not kill again for each eater [J16]. An official order at a kill: not stated.
- **Praise:** "group up, hunt in packs" [J5]. **Complaints:** combat is "dancing around each other in a circle" [J6]; herds split up [J13].

## (b) Prehistoric Kingdom (early access, up to Update 18, December 2026)
- **Spacing:** no figure. At first members spread evenly around the leader; since an April 2025 test patch they gather in the widest walkable space within range of the leader [K15]. Calls and replies happen between animals that can see or hear each other, mostly in the same group [K1].
- **Together:** by species, members follow the leader and synchronise eating, drinking and resting. Adolescents and older join a group; the information panel has a tab listing leader, members and babies [K14]. Dryosaurus is given as very tight-knit, Acrocanthosaurus as fully solitary [K1].
- **Daily rhythm:** since Update 18, spending stamina makes animals rest, repeated rest leads to sleep, and sleep timing follows a nocturnal, diurnal or cathemeral cycle per species [K7].
- **Leader:** crown icon on the leader's info menu, leader icon on the tooltip [K4]. The first herding diary said the game picks a leader at random, who decides where the herd goes [K14]. Some species have a leader type, matriarch or patriarch; the first member of that sex becomes leader [K1]. Becoming herd leader is a tracked achievement for an animal [K3].
  - Contest: the April 2025 diary planned threat displays for Triceratops to challenge the leader, while Dryosaurus would rank itself quietly by size [K2, plan]. Higher rank makes an animal less likely to back down when sparring [K6].
  - If the leader is held, quarantined or fighting, the next highest steps in [K5].
  - An incomplete group's leader calls to show it wants more members [K1].
- **Movement shape:** no named shape. Followers follow the leader [K1] and gather near it in the most open ground [K15]. The leader holds still so others can eat, drink or sleep, after its own needs are met [K8]. A player: fights or walking in circles with "loose coordination" [K9].
- **Rest together:** resting is one of the synchronised actions [K1]. Lying close or a sentry: not stated.
- **Make-up and limits:** vivarium species want a group size per sex [K7]. Exhibit group size limits for the large animals: not stated in what was read. Overcrowded or unhappy animals brawl [K1b].
- **Two groups meeting:** Update 18: threat displays and rank quarrels no longer pull the whole herd in [K7]. A player says predators avoid herding plant eaters [K10].
- **Young:** adults can adopt infants; infants count for the group only from adolescence; with no adult, infants of some species stay together [K1]. Babies form clutches and follow the adopted family [K1]. In family groups the infants' needs drive eating and drinking [K3b]. Predator parents now chase other adults off and only fight if one attacks [K7].
- **Danger:** an animal running from a threat alarms its group; mates of its size or smaller may run with it; high-cohesion groups flee together more [K11]. Witnesses of a death react differently: group mates tend to flee, parents tend to stand [K6]. How they regroup: not stated. Stampede: not stated. An April 2025 patch made an animal drop what it is doing when it joins a herd, to cut the "scattering" players saw when animals were first placed together [K15].
- **Hunting and sharing:** pack hunts led by the leader are in D520-D527 already. New since: a hunting group may drop the hunt to feed on food it finds [K7]; at food, social animals only bully lower-ranked members, and only when not starving [K7, K11].
- **Praise:** dinosaurs "do move in herds" [K12]. **Complaint:** loose coordination and fights [K9]. Developers admit they were reining in over-aggression, where family defence drew in big fights [K13].

## (c) Planet Zoo 2 (released 13 October 2026)

### What the developer says
- Formations are new: a layer over each animal's own brain, so nearby animals of one species act as a unit [P1].
- Types named: migrating, defending, fleeing, neutral. Shape, size and density depend on type and species. Examples: bison in a defensive ring against a predator; migrating zebras in a line with the male at the rear [P1].
- Members compare what each wants and vote on resting, exploring or grazing. Sociable species comply more: zebras and wildebeest graze together; giraffes more often do their own thing but stay near the herd [P1].
- Joining a herd while exploring and calling a nearby mate while resting are named reactions. A scared zebra alerts the herd [P1].
- Intended unscripted moments: one animal leading another to water; a knocked enrichment item waking a sleeping mate [P2].
- Sleeping now has its own version on the ground, in a tree, in water or in the air [P2].

### The list
- **Spacing:** distance not stated. Density differs by formation type and species [P1].
- **Together:** graze, explore, rest by group vote [P1].
- **Daily rhythm:** decisions use time of day, season, weather, inner state and past actions [P2]. One player thread notes some animals sleep most of the time [P15, player].
- **Alpha, how shown and contested:** dominance type is listed per species in the Zoopedia, for example one dominant male (lion), matriarchal (Asian elephant), alpha male and female (grey wolf) [P3, encyclopedia and species data]. Some species need an alpha to breed, and a patch fixed animals wrongly waiting for one [P7]. A player reports a son first treated as outsider, then becoming the new alpha [P16]. Only the alpha pair of Asian small-clawed otters breeds, per players [P17]. One player bug report title mentions looking at herd and pack members under "social" [P23, title only]. How an alpha looks in the world, and how the contest looks on screen: not stated.
- **How a group moves:** officially a line for migrating zebras [P1]. Reserve: a journalist saw elephants "plodding around in a herd" [P11, preview build]. Zoo habitat: see complaints.
- **Rest and sleep together:** resting is a group vote option [P1]. Lying together or a sentry in the game: not stated. The zebra entry says real zebras take watches [P3, encyclopedia only].
- **Make-up, limits:** each species has a population range and often a male and female limit, with separate limits for mixed and bachelor groups [P4]. Examples of the range: wolf 2-12, zebra 3-6, lion 2-30, elephant 3-30, springbok 3-36, spotted hyena 2-3 [P3].
  - Juveniles do not count, except to fill in when adults are short [P4].
  - Too many, or a wrong sex ratio: fighting and injury [P4]. Rejected animals become "Outsiders", who only interact with others by fighting [P4]. Siblings are "Bonded" and never fight each other; strangers can become bonded over time [P4]. Fight injuries leave scars [P4].
  - Too few: social welfare drops [P4]. A visible behaviour for loneliness: not stated.
  - Player: animals fight the moment they become adults [P18]. A player complains three adult hyenas is too low a cap [P19].
  - Fish are one "shoal" unit that grows and splits, and moves in sync in many species [P4].
- **Two groups or species meeting:** same species over the limit: fights and outsiders [P4]. Players disagree on two male lions: one says they will fight, another released two together in a reserve and reports no fight [P20]. Wildebeest and zebra herding together in the wild is encyclopedia text [P3]. Formations need the same species [P1]. Merging or avoiding of two groups: not stated.
- **Young:** born as juveniles, fairly independent, and may bond only with parents [P4]. Elephants in a reserve: a calf near the player sought its parents and the herd reacted, from a secondary review write-up [P21, weak]. Creches, nursing order, how close young stay: not stated.
- **Danger:** fleeing and defending formations [P1]. Some reserve species flee on hearing the research vehicle [P5]. Predation and fear can be switched in sandbox [P7]. Stampede and regrouping: not stated.
- **Hunting and sharing:** animals can die through predation [P4]. One player: a single lion can take down a bull elephant [P9]. Another misses proper hunt and kill animations [P10]. A player report on the issue tracker says lions and hyenas overhunt until prey species die out; Frontier marked it a duplicate [P13]. Group hunting, roles and order at a kill: not stated.

### Praise and complaints
- Praise (press): PC Gamer scored it 60/100 but called the animals "superstars" for look and motion; the complaint is menus and micromanagement [P14]. It did not judge herds in the passages read.
- Complaint (player, launch day): the promised bison circles and zebra formations are missing ("None of the animal brain stuff promised is in the game"); prey "just wait to be preyed on" [P9].
- Complaint (player bug report, 14 Dec, version 1.0.14, unconfirmed): animals "do not move in herds in the zoos"; they scatter as soon as released, while in reserves they do stick together [P12].
- Other faults: juveniles wrongly marked Outsider after transport (patched) [P7]; springbok doing no social interactions (patched) [P7]; false outsider reports (two open reports, titles only) [P22].
- Later patches: no announcement or update note since launch, from 1.0.4 to 1.0.15 (14 Dec) names formations or herding, on a keyword search of the full texts [P7]. So no announced herd change; an unannounced one cannot be ruled out.
- These are single reports. Frontier has not confirmed the herd complaint. It does say that animals can behave differently in the wild and in a zoo [P1].

## Side by side

| Point | JWE3 | Prehistoric Kingdom | Planet Zoo 2 |
|---|---|---|---|
| Spacing | not stated | no figure; gather in open ground near the leader [K15] | density varies by formation [P1] |
| Shared actions | "herding and socialization" [J2] | follow leader; eat, drink, rest in sync [K1] | group votes rest, explore, graze [P1] |
| Leader | alpha by dominance fight, crown icon [J9, J11] | crown icon; stand-in when busy [K4, K5] | dominance type per species; alpha [P3] |
| Movement shape | not stated; herds move off when threatened [J18] | not stated | zebra line; bison ring [P1] |
| Sleep | anywhere, per a player [J14] | per-species activity cycle [K7] | sleep by place [P2]; together: not stated |
| Group limits | per species; low comfort, escape, fights [J9] | group size per sex (vivarium) [K7] | ranges, Outsiders, fights [P4] |
| Young | close or indifferent by species [J1] | adoption, clutches [K1] | do not count for limits [P4] |
| Alarm and flight | move off together [J18] | alarm spreads; flee together [K11] | flee formation; zebra alert [P1] |
| Hunting | player: pack hunts; kill left uneaten [J6, J15] | leader-led packs (D520-D527) | reserve kills; group hunt not stated |
| Main complaint | circling combat, herds splitting [J6, J13] | loose coordination [K9] | herds missing in zoos [P9, P12] |

## What none of the three shows (in the sources read)
This means "no source found", not that the game lacks it.
- A distance between group mates, resting or walking.
- Animals sleeping in contact, or a sentry that stays awake.
- A share of the day spent feeding, walking or resting.
- How a group decides to set off (Planet Zoo 2 gives the vote, not the sight of it). For a member left behind only Prehistoric Kingdom says something: it leaves the group if it cannot reach the leader after 8 tries [K1].
- How a scattered group finds itself again after a flight.
- An order of feeding at a shared kill with named roles.
- Two herds of one species meeting and passing or mixing.

## Videos found, all not watched
Titles and channels checked through YouTube's public oEmbed record. Lengths could not be read (YouTube answered 429). No transcript was reached. "Should show" is taken from the title only. No video seen here is known to show a Planet Zoo 2 alpha contest; the first and fourth are the likeliest to show formations.

| Link | Title | Channel | Should show |
|---|---|---|---|
| https://www.youtube.com/watch?v=DojLUJt7LIc | The Animal Brain in Planet Zoo 2 - Behaviors, Animal Formations, & More! | Planet Estefania | PZ2 formations |
| https://www.youtube.com/watch?v=i1zmw1MM0FU | Predation Confirmed! - Animal Brain Creature Feature - Planet Zoo 2 | RedPandaReggie | PZ2 predation |
| https://www.youtube.com/watch?v=eLMzT4Fhpd0 | Planet Zoo 2 - Scottish Highlands Reserve Showcase | Zoobie | PZ2 reserve animals |
| https://www.youtube.com/watch?v=jkzlLlmV38Q | Real GAMEPLAY - Full Zoo Tour Showcase from Planet Zoo 2! | Rudi Rennkamel | PZ2 zoo habitats |
| https://www.youtube.com/shorts/2BFaU51NuKk | Planet Zoo 2 Animals Just Got WAY Smarter | W0lfbandit8 | PZ2 animal AI |
| https://www.youtube.com/watch?v=0C3NnLV62Ws | RAPTOR PACK IS UNSTOPPABLE Even T-REX Falls - Jurassic World Evolution | AC Gaming | pack attack (game version unknown) |
| https://www.youtube.com/shorts/sS_LZogXukU | Pyroraptor Pack Hunts Giganotosaurus! - Jurassic World Evolution 3 | LPGozzzi | JWE3 pack hunt |
| https://www.youtube.com/watch?v=kWci_RQkfyg | Desert Ecosystem in Jurassic World Evolution 3 #Ep3 | Charchman | JWE3 mixed park |
| https://www.youtube.com/watch?v=U_EzpZxrfck | Prehistoric Kingdom Update 17 Trailer: Dynamic Combat & Hunting Update | Crytivo | PK hunting and fights |
| https://www.youtube.com/watch?v=MFLqojVHi5E | Prehistoric Kingdom - Update 17 Combat Preview - Captured in 4K | Site B Media | PK fights |
| https://www.youtube.com/watch?v=1S0QIw5nmos | Prehistoric Kingdom Update 17 - Dinosaurs & Mammals Partner Interactions Showcase | DrgGaming | PK mates interacting |
| https://www.youtube.com/watch?v=scuqgUzFuQc | SAUROPODS FIGHT BACK! Prehistoric Kingdom Update 17 | The Naturalist Gamer | PK sauropods defending |

A search for a Prehistoric Kingdom video about herds as such found none.

## Not reached
- Still open: what a Planet Zoo 2 alpha contest and formations look like on screen; a JWE3 group's movement shape, shared sleep, stampede and regrouping; who eats first at a kill.
- Frontier forums and the Jurassic World Evolution fan wiki (403). Also 403: the Epic Games Store JWE3 breeding guide, a Gamewatcher group-size article, an Xbox Wire Planet Zoo 2 piece. The Planet Zoo 2 Wikipedia page answered 429.
- Steam review JSON (redirects to the store front). Reviews were read from the Steam community hub instead: about 120 each for JWE3 and PZ2, 300 for Prehistoric Kingdom, keyword-searched, not all read.
- Steam discussion search rate-limited part way (429), and covers only the threads its keyword searches returned.
- Frontier issue tracker: only the newest 1,060 Planet Zoo 2 issues (from 11 Nov 2026) were title-searched. Earlier launch-window issues were not, except id 89380.

## Sources
All read 2026-12-27. Steam user reviews have no fixed link here: the page is a changing list, so find a review by its date. "full" = page or entry text read. "extract" = keyword lines of a long page read. "title" = title only. News links are Steam announcement links.

| id | title | link | date | how read |
|---|---|---|---|---|
| J1 | Behind The Scenes: Bringing Dinosaurs to Life (official) | https://www.jurassicworldevolution.com/3/news/behind-scenes-bringing-dinosaurs-life | no date seen on page | extract |
| J2 | Jurassic World Evolution 3 store description (official) | https://store.steampowered.com/app/2958130 | current | extract (store data feed) |
| J3 | Dinosaur Showcase: Utahraptor (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1805431065498173 | 2025-07-22 | extract |
| J4 | JWE3 updates 1.6.3, 1.5.5, 1.4 and the 8 Dec 2026 notes (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1851729137128824 , https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1847286114028309 , https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1840310314354071 , https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1851095567590837 | 2026-08-11 to 2026-12-14 | extract |
| J5 | JWE3 Steam user review | https://steamcommunity.com/app/2958130/reviews/ | 2025-10-24 | extract |
| J6 | JWE3 Steam user review | https://steamcommunity.com/app/2958130/reviews/ | 2025-11-17 | extract |
| J7 | Feature focus on juveniles and family dynamics (official press release) | https://www.mynewsdesk.com/uk/bastion-uk/news/jurassic-world-evolution-3-reveals-more-details-on-juvenile-dinosaurs-and-family-dynamics-in-latest-feature-focus-499589 | 2025 | extract |
| J8 | Wikipedia, "Jurassic World Evolution 3" | https://en.wikipedia.org/wiki/Jurassic_World_Evolution_3 | read 2026-12-27 | extract, secondary |
| J9 | Player guide: Dinosaurs (official) | https://www.jurassicworldevolution.com/en-US/3/help/player-guides/dinosaurs-guide | undated | extract (needs, territory, dominance, hunting, fights, juveniles) |
| J11 | Two Steam player screenshots of the site map, Yutyrannus and Velociraptor alphas (player) | https://steamcommunity.com/sharedfiles/filedetails/?id=3594280654 , https://steamcommunity.com/sharedfiles/filedetails/?id=3594284975 | 2025-10-26 | pictures viewed |
| J12 | Thread "Is alpha male a feature in jwe3?" | https://steamcommunity.com/app/2958130/discussions/0/591785860830350851/ | 2025-10-24 | extract (first replies) |
| J13 | Thread "Herd's acting like herd's, Packs acting like Packs" | https://steamcommunity.com/app/2958130/discussions/0/664970992295213394/ | 2025-11-10 | first post |
| J14 | Thread "My Kingdom For A Sleeping Spot" | https://steamcommunity.com/app/2958130/discussions/0/565926948899207187/ | 2026-12-05 | first post |
| J15 | Thread on a hunting and feeding behaviour update | https://steamcommunity.com/app/2958130/discussions/0/587308895728419807/ | 2026-08-13 | first post |
| J16 | Thread "Deeper Ecosystem, Growth and Interactions" | https://steamcommunity.com/app/2958130/discussions/0/695374081774707912/ | 2025-12-22 | extract |
| J17 | JWE3 Update 1.2.6 (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1826992588601593 | 2026-03-16 | extract |
| J18 | JWE3 review (VideoGamer, press) | https://www.videogamer.com/?p=1338418 | updated 2025-10-23 | extract |
| K1 | Update 14 (1.14.39) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1797820624465718 | 2025-04-24 | extract |
| K1b | Update notes of June 2026: global brawl behaviour (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1835871199307848 | 2026-06-19 | extract |
| K2 | Dev Diary: April 2025 (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1798454487583525 | 2025-04-30 | extract |
| K3 | Update notes, herd leader goal (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1807332909638095 , https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1806698490704373 | 2025-08 | extract |
| K3b | Notes on family groups and infants (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1813041031206369 | 2025-10-09 | extract |
| K4 | Update 15 (1.15.48) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1808601382581441 | 2025-08-25 | extract |
| K5 | Update 17 (1.17.101) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1836506165550176 | 2026-06-25 | extract |
| K6 | Update 17 Fix Patch (1.17.120) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1842212951313200 | 2026-09-01 | extract |
| K7 | Update 18 (1.18.051) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1852363463730973 | 2026-12-17 | extract |
| K8 | Update 17 Hotfix (1.17.106) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1836506165574128 | 2026-07-05 | extract |
| K9 | PK Steam user review | https://steamcommunity.com/app/666150/reviews/ | 2026-11-07 (Steam omits the current year) | extract |
| K10 | PK Steam user review | https://steamcommunity.com/app/666150/reviews/ | 2026-12-17 (Steam omits the current year) | extract |
| K11 | Update 18 Fix Patch (1.18.060) (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1852363463756570 | 2026-12-23 | extract |
| K12 | PK Steam user review | https://steamcommunity.com/app/666150/reviews/ | 2025-10-21 | extract |
| K13 | Dev Diary: October 2026 (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1847920302244608 | 2026-11-01 | extract |
| K14 | Dev Diary: March 2025 (official) | https://www.prehistorickingdom.com/news/diary34 | 2025-03-31 | extract |
| K15 | Public test build patch 1.14.31, joining a herd and spacing (official) | https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/1797185861620386 | 2025-04-16 | extract |
| P1 | Creature Feature: The Animal Brain (official) | https://www.planetzoogame.com/en-US/2/news/2026-07-17/creature-feature-animal-brain | 2026-07-16 on page | full |
| P2 | Behind the Scenes: Evolving Our Animals (official) | https://www.planetzoogame.com/en-US/2/news/2026-07-7/behind-scenes-evolving-our-animals | 2026-07-07 | full |
| P3 | Zoopedia entries: lion, plains-zebra, asian-elephant, grey-wolf, springbok, spotted-hyena, blue-wildebeest | https://www.planetzoogame.com/en-US/2/zoopedia/lion (same path per species) | undated | extract |
| P4 | Player Guides: Animals (official) | https://www.planetzoogame.com/en-US/2/player-guides/animals | undated | extract |
| P5 | Player Guides: Wildlife Reserves (official) | https://www.planetzoogame.com/en-US/2/player-guides/wildlife-reserves | undated | extract |
| P7 | Planet Zoo 2 update notes 1.0.4-1.0.15 (official) | https://store.steampowered.com/news/app/3219030 | 2026-10 to 12 | extract |
| P9 | PZ2 Steam user review | https://steamcommunity.com/app/3219030/reviews/ | 2026-10-13 | extract |
| P10 | PZ2 Steam user review | https://steamcommunity.com/app/3219030/reviews/ | 2026-12-23 | extract |
| P11 | Hands on Planet Zoo 2 (TheSixthAxis, press) | https://www.thesixthaxis.com/2026/09/12/hands-on-planet-zoo-2-preview/ | 2026-09-12 | extract |
| P12 | Animals do not move in herds in zoos (issue 94940, player) | https://issues.frontierstore.net/issue-detail/94940 | 2026-12-14 | full (public tracker data) |
| P13 | Birds, Reptiles, Fishes never breed + Predators Overhunt (issue 89380) | https://issues.frontierstore.net/issue-detail/89380 | 2026-10-15 | full |
| P14 | Planet Zoo 2 review (PC Gamer, press) | https://www.pcgamer.com/games/sim/planet-zoo-2-review/ | 2026-10 | extract |
| P15 | Thread "is this game woke?" | https://steamcommunity.com/app/3219030/discussions/0/567048876338474936/ | 2026-10-19 | extract |
| P16 | Thread "boar aged 10 year in 1 year" | https://steamcommunity.com/app/3219030/discussions/0/567048683131068739/ | 2026-10-17 | extract |
| P17 | Thread "Otters wont breed" | https://steamcommunity.com/app/3219030/discussions/0/563673245657750994/ | 2026-11-11 | extract |
| P18 | Thread "Auto sell or release when above social requirements" | https://steamcommunity.com/app/3219030/discussions/0/564797239535810134/ | 2026-10-23 | extract |
| P19 | Thread "Weird pack limit" | https://steamcommunity.com/app/3219030/discussions/0/563673016381333179/ | 2026-11-08 | extract |
| P20 | Thread "just wondering" | https://steamcommunity.com/app/3219030/discussions/0/563671973816801559/ | 2026-10-28 | extract |
| P21 | Planet Zoo 2 Review (Gamers.Wiki; secondary, low weight) | https://gamers.wiki/en/games/planet-zoo-2/review | 2026-10 | extract |
| P22 | Issues 95026, 95027, outsider reports | https://issues.frontierstore.net/issue-detail/95027 | 2026-12-16 | title |
| P23 | Issue 93855, renamed animals in herd/pack members (player) | https://issues.frontierstore.net/issue-detail/93855 | 2026-11-18 | title |
