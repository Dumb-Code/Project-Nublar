# Archie's pilot: open decisions, answered

Asked one at a time on 2026-12-19. Each answer is the option the lead picked, as worded in the question. These are not yet in `docs/plan/`: they go in with the plan edits, shown as "Was" and "Now" text for the lead's yes, with D-numbers taken from a free block above the highest in use on every branch.

| # | Rows | Package | Question | Lead's answer |
|---|---|---|---|---|
| 1 | A-045 | F2.6 | Should a skittish species (Gallimimus) stop its food approach when the player moves or turns sharply within 6 blocks (vanilla `TemptGoal` canScare)? | No. Every species keeps walking toward offered food. |
| 2 | A-057 | R04 | Should tames of one owner never hurt each other, and a mount never be hurt by its rider? | Mount rule only. A rider never hurts their mount; tames of one owner can still fight each other. |
| 3 | A-087 | F2.6 | Should the Dilophosaurus spit scale with the attack attribute instead of a flat 4? | Keep flat 4. |
| 4 | B-165 | F2.6 | Should a heavy strike (T. rex bite, Triceratops ram, Brachiosaurus stomp) disable a raised shield, as an axe does? | Heavy strikes only. Only the heavy attacks disable a raised shield. |
| 5 | C-072, D-087 | F2.2 | Should a starving animal look worse through a subtle code tint, like the carcass age tint (D526)? | Yes, subtle tint. No new art. |
| 6 | C-085 | F2.1 part B, F2.6 | Should a combo clip (Velociraptor `attack 2`) land a hit at each strike instead of one hit per clip (D335)? | Yes, split damage. Each strike lands a hit; total damage stays the same. |
| 7 | D-152, E-488 | F2.3 | Should an old carcass (later D526 age steps) draw a few fly particles, with an agent-made sprite (D330)? | Yes, a few flies (2 or 3). |
| 8 | E-388, G-036 | F1.5b | Should amber ore show a faint glint, and should it give XP when mined? | Glint and XP. |
| 9 | E-575, G-115 | F2.6, Art List | Should D499's stomp or close-roar daze also play a short ear ring to the hit player? | Yes, once the sound exists. Add an Art List row; the daze stays silent until the sound is made. |
| 10 | H-259, H-260 | BH.3 | Should amber and fossil ores carry the `c:ores` tag? | Both. Amber and fossil ores join `c:ores`. |

Notes for the plan edits:
- Decision 8: the XP amount is not set. Archie's gives 3 to 7; the plan edit needs a number for the lead.
- Decision 10: ore-doubling mods may then process amber and fossil ore; BH.3 should test what Create crushing and Mekanism do with them.
