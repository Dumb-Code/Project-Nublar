# Mod catalogue for Beta

Date: 2026-11-27, accepted by the lead on 2026-11-29. Status: research report. The plan changes are in `docs/plan/engineering-backlog.md` as D412 to D433.

Four passes checked about 130 mods and libraries on Modrinth, CurseForge and GitHub, eight issue trackers, four server patch sets, and design sources outside Minecraft. Most of what they teach was already in the plan. This page lists the 22 changes that came out. The full catalogue, with every mod, verdict and source link, is the Claude doc "Mod catalogue for Project Nublar: performance, rendering, entities, animation": https://claude.ai/artifact/EUEwVESCqXesxtpz7oB49X

## Changes

| Id | Package | Change | Source |
| --- | --- | --- | --- |
| D412 | M0.P2 | Pin GeckoLib 5.5.8 on both loaders. 5.5.5 and 5.5.6 animate block renderers in half-tick steps on a long-lived world | GeckoLib issue 912 |
| D413 | F1.10 | The master's render box comes from the geo model's visible bounds | Oritech, and its issue 807 |
| D414 | F1.10 | Each issue bit gets a class and a priority | EnderIO |
| D415 | F1.10, BH.1 | Machine, power-network and herd ticks raise JDK Flight Recorder events | JDK Flight Recorder, AE2, Integrated Dynamics |
| D416 | F2.3 | Every code layer reads entity state once per client tick and blends by the partial tick | Fix Your Timestep, Locomotion, Veil |
| D417 | BH.1 | spark is the profiler | spark |
| D418 | F2.1, BH.1 | Moonrise matrix row. Hit code never depends on entity lookup order | Moonrise issue 168 |
| D419 | BH.1, BH.2 | Far-paddock check with ServerCore's activation range. Pack guide line for mods that skip far entities | ServerCore, DoesPotatoTick, NoTick |
| D420 | BH.1 | A working Incubator with Immersive Optimization's block-entity rules on | Immersive Optimization 0.3.0 |
| D421 | BH.1 | AsyncParticles matrix row | AsyncParticles |
| D422 | F1.11 | Real-cable test: Powah, AE2, Tech Reborn, XNet | Modrinth 26.2 files |
| D423 | F1.1, BH.1 | C2ME test on NeoForge too | C2ME NeoForge |
| D424 | BH.1 | Sodium row again once 0.9.4 is stable | Sodium |
| D425 | BH.2 | Pack guide line for the Async mod | Async |
| D426 | F2.1 | Soft reach for the leg IK | ozz-animation two-bone IK |
| D427 | F2.3 | In-game check of one smooth (catmull-rom) clip | GeckoLib issue 917 |
| D428 | F2.5 | Number genes use vanilla's horse form: midpoint plus a roll as wide as the parents' difference | Minecraft 1.19.4 horse breeding, Ark |
| D429 | F2.5 | Heredity spread tests replace the variance floor test | `heredity_sim.py` below |
| D430 | F2.0, F2.5 | A breeding line in an adult's hover box | Viva Piñata, Planet Zoo |
| D431 | F2.5 | Prototype of the two-rule pack ring | Muro and others, 2011 |
| D432 | BH.2 | Decide whether one genome may fail incubation twice in a row | Sid Meier, GDC 2010 |
| D433 | BH.2 | Decide whether passive trust alone may tame | The D286 values |

## Heredity in numbers

Two founders at +50 % and 0 % in one gene, clone variation of ±5 points, 50 young per generation, 600 simulated runs.

| Rule | Spread of the first young | First young at +40 or more | Same, after breeding the best two once |
| --- | --- | --- | --- |
| Midpoint plus variation (the old rule) | 9.6 points | 0 % | 0 % |
| Vanilla horse form (D428) | 42.7 points | 7 % | 92 % |
| One parent's value plus variation | 59.2 points | 50 % | 100 % |

Under the old rule an edit halved at every cross with an unedited animal, and the young of one pair differed only by the clone variation. The old variance floor test could not detect that.

## Not read

- The mods' Discord servers.
- The code of closed-source mods: Yes Steve Model, Physics Mod, Genetic Animals.
- Replies under issues. The search returned each report, not its thread.
