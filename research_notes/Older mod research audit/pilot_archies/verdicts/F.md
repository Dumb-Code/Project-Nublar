# Verdicts, group F: guidebook, client screens, guidebook content, language files

Plan base: `m1/fossil-to-egg`, up to D930. "Backlog" = `docs/plan/engineering-backlog.md` line; "spec" = `docs/plan/feature-specs.md` line. Nublar has no guide book in Beta: "a guide book" and the tablet's field guide (D727, BD-9) are Unassigned backlog rows (backlog 9029, 9063). Nublar screens follow the Material 3 screen motion rules (spec 447): a click shows its result in the same frame, motion never delays content, reduced motion turns it off.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| F-001 | later | D727; backlog 9029, 9063 | Unassigned backlog (tablet field guide) | A full, non-pausing book screen opened from an item: reference for the tablet's field guide. |
| F-002 | in plan | spec 472 (320 × 240 layout) | F1.10 (M1) | Scale to fit a small window; Nublar screens switch to a narrow layout instead of shrinking the art. |
| F-003 | in plan | spec 447 ("Pop-ups ... the screen dims") | F1.10 (M1) | Pop-up over a dimmed screen, closed by a click outside. |
| F-004, F-006 | not a fit | spec 447 | — | The pop-up and the book grow from scale 0 with an overshoot; Nublar's rule shows content from the first frame and never delays it. |
| F-005 | later | D727 | Unassigned backlog (tablet field guide) | Image pop-up with child widgets on a guide page. |
| F-007 to F-014, F-108, F-109 | later | D727, D802; backlog 9029 | Unassigned backlog (tablet field guide) | Category tabs, page markers, arrows, jump-to-end and an overlay page: reference for navigating species pages on the tablet. |
| F-015 to F-019, F-116, F-117 | not a fit | spec 447 | — | Multi-step 3D page curl drawn from off-screen buffers, with clicks swallowed during a flip; heavy, and against "a click shows its result in the same frame". The tablet is a screen, not a book. |
| F-020, F-021 | in plan | spec 447 ("Feedback", springs) | F1.10 (M1) | Hover grow and a tween library; Nublar has hover highlight, ripples and M3 springs. |
| F-022 | not a fit | spec 447 | — | A widget cannot be hovered until its appear animation ends; that delays content. |
| F-023, F-024, F-026, F-027, F-112 to F-115 | in plan | backlog 2035 (`nublar-gui` widgets) | F1.10 (M1) | Widget tree, transforms, scissor crops, sprite quads, wrapped labels, click routing and cached wrapping: Nublar's own `nublar-gui` module does this job. |
| F-025 | not a fit | spec (menu text keeps the game font) | — | Small text thickened with four offset half-alpha copies; it blurs the pixel font. |
| F-028 | not a fit | — | — | Clickable web links in a book. |
| F-029 to F-032, F-103, F-104, F-106, F-107 | not a fit | D727 ("guide text comes from species data") | — | A per-language XML page format; Nublar's guide text comes from species data and vanilla lang files, which already fall back to `en_us`. |
| F-033 | improves plan | D783; backlog 8848 | R04 (Release 1) | The book shows each key by its live binding; any Nublar text that names the call-off key (or the order wheel key) should use vanilla `Component.keybind`, so it follows a rebind. |
| F-034, F-089, F-090, F-105 | later | backlog 9063 (JEI or similar, a guide book) | Unassigned backlog | A crafting-grid viewer with cycling ingredients; belongs with recipe integration. |
| F-035, F-110, F-111 | later | D493, D727 | Unassigned backlog (tablet field guide) | A stamps page lit by advancements with a hover tooltip; the three advancements per species are planned (D493, F1.12, F2.1, F2.6) and a page view of them fits the field guide. The "kill" stamp is not a fit (D493 has no defeat step). |
| F-036 | not a fit | BD-9 | — | Reads advancement state through a client mixin; the field guide is a server record per player. |
| F-037 | not a fit | 12.8 §3 (totems) | — | Totem lock message. |
| F-038, F-039, F-085, F-098, F-099, F-100 | in plan | D485; backlog 7998 | F4.1 (M4) | A right-click dialogue screen with a portrait, a greeting and topic buttons: the planned paleontologist dialogue (Trade, Digsites, Fossils, Goodbye). |
| F-040 | in plan | backlog 7999 | F4.1 (M4) | Dialogue buttons send a packet and the server acts. |
| F-041, F-079 | not a fit | backlog 8007 ("Text only, no voice") | — | Voiced chat lines and companion chatter. |
| F-042 | improves plan | backlog 7998 to 8001 | F4.1 (M4) | The screen closes only when no trader at all is loaded, and binds to the first one found; Nublar's dialogue should close when its own villager is removed or out of reach. |
| F-080 | in plan | backlog 8005 (Fossils tip with a species and depth band) | F4.1 (M4) | An NPC hint that teaches where to find things. |
| F-043 to F-045, F-087, F-091 to F-093 | later | D761, D807 | R04 (Release 1) | Mount inventory screens with saddle and chest slots: reference for mount storage, designed with riding. |
| F-086 | not a fit | — | — | Rebuilds every button each tick; a performance slip. |
| F-046, F-047, F-094 to F-097 | later | D728; backlog 9032 | Unassigned backlog (tablet park list) | A searchable list of the player's animals with place and dimension: reference for the park list. The teleport button is not a fit. |
| F-048 to F-065 | not a fit | — | — | Guidebook text about fantasy creatures, their taming, riding and gear, and the credits. |
| F-066, F-067 | not a fit | — | — | Guidebook totals and recipe pop-ups for weapons and armour. |
| F-068, F-069 | not a fit | 12.8 §3 | — | Armour and weapon tooltips. |
| F-070 | later | D487 | R04 (Release 1) | Primary and special mount attack keys: reference for two mounted attacks. The armour ability key is not a fit. |
| F-071 | not a fit | — | — | Armour, trader and teleport messages. |
| F-072 | in plan | D493 | F1.12, F2.1, F2.6 | Advancements per creature; Nublar has first hatched, first raised to adult, first tamed, with no defeat step. |
| F-073 | not a fit | D499 | — | Custom effect names; Nublar uses vanilla effects. |
| F-074 | not a fit | — | — | Name list; the amber block set is judged at E-652. |
| F-075 | in plan | D352; backlog 5164 | F2.3 (M2) | Subtitles for creature sounds. |
| F-076 | in plan | backlog 8640 | BH.2 (Beta hardening) | 14 languages; Nublar completes `en_us` and invites community translations after Beta. |
| F-077, F-078, F-088 | not a fit | — | — | Another mod's GUI art. |
| F-081 | later | backlog 9063 | Unassigned backlog | A guidebook item. |
| F-082 | plumbing | — | — | Spawn egg names. |
| F-083 | not a fit | — | — | A chat line pointing at config files. |
| F-084 | improves plan | spec 447 (pop-ups, panels) | F1.6 (M1, next `nublar-gui` screen) | Esc and the inventory key close the open pop-up first, then the screen; Nublar's pop-ups and on-demand panels have only "a click outside closes it". |
| F-101, F-102 | not a fit | — | — | Book tick and page-turn sound. |

## Summary

117 rows.

| Verdict | Rows |
|---|---|
| in plan | 23 |
| improves plan | 3 |
| decision | 0 |
| later | 34 |
| waits for art | 0 |
| not a fit | 56 |
| plumbing | 1 |

### Decisions and improvements, best first

1. F-042 (improves): the F4.1 dialogue screen closes when its own villager is gone or out of reach, never by a search for any villager.
2. F-084 (improves): Esc closes an open pop-up or panel before the screen.
3. F-033 (improves): text that names a Nublar key uses `Component.keybind`.
