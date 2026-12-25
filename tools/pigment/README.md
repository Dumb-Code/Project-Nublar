# Pigment tools (F2.4)

They write the pigment tables of the game, `assets/projectnublar/pigment/<species>.json`, the test fixtures, and the sheets in `docs/mockups/pigment/`.

| File | What it does |
| --- | --- |
| `make_tables.py [--only <species>]` | Writes the tables from the colours of the approved sheets |
| `compare_sheets.py <species> <build/concept>` | Draws the old sheets' layers again from a table and prints the difference |
| `step.py` | The colour step: the reference of `PigmentTint` |
| `patterns.py` | The six patch patterns: the reference of `PatchMask` |
| `surface.py` | The blocks of a model: the reference of `ModelSurface` |
| `make_fixtures.py` | Writes the fixtures in `common/src/test/resources/pigment/` and `patterns/` |
| `sheets.py looks\|patterns\|stacks` | Draws the picture sheets |
| `species.py`, `draw.py` | Which files a set has; the picture drawer |
| `make_pigment*.py` | The old scripts of the sheets of 2026-12-20 and 2026-12-21. `make_tables.py` reads their colours. A script writes its pictures beside itself: run a copy outside the repository |

`make_tables.py` for the Brachiosaurus, the Gallimimus and the Triceratops needs the folder `ProjectNublar-Assets` beside the repository.

## The table

As Task 7 of the F2.4 plan, with these additions. Without them the approved sheets do not come out.

| Key | Where | Rule |
| --- | --- | --- |
| `parts` | layer | A list, in order. Each part has its own `role` and `middle`, and one test on the painted colour. A texel goes to the first part that it fits, else to the layer itself. Tests: `darkest` n (every channel ≤ n), `lightest` n (every channel ≥ n), `hue` [from, to) in degrees of OKLab, `lightness` [from, to]. `nearest`: the parts with this key and the layer itself are the paints of one layer, and a texel goes to the paint with the nearest `middle` in OKLab |
| `gamut` | skin | `lightness`: a colour outside sRGB takes the nearest lightness that has its a and b (Tyrannosaurus). `chroma`: it keeps its lightness and its hue and loses chroma |
| `curves` | skin | Per condition a soft bend of the lightness near `white` or `black`: `[knee, width]`. With over = max(0, knee − distance to the end), the lightness moves back by over − over ÷ √(1 + (over ÷ width)²) |
| `straight` | skin | Roles that the curves do not bend |
| `no_patch` | skin | Layers that a white patch leaves alone |

The Velociraptor and the Dilophosaurus have several paints in most layers (orange beside black in the frill), so there `make_tables.py` finds the paints and gives each one its own colours. With one middle per layer a second paint gets a tint of its own: a blue rim on an albino. The Dilophosaurus' frill (and the male's crest) moves as one: each paint lies on one line from the look's dark colour to its bright one, by its painted lightness, so the artist's gradient and marks stay whole.

An eye has the parts `pupil` (≤ 44) and `highlight` (≥ 220). As one paint, a pale iris would lift the pupil with it. A lid made by `tools/skins/eyelids.py` has two paints, `eyelids` and `lid_crease`. In every look both are made from the new colour of the skin beside the eye.

## The step

1. The first shown condition (gene order, the dark gene first) moves the middle colour to its look's colour by `strength`, then the curve, then the gamut rule. **A rolled or picked colour comes before the step:** the parts are found by the painted colour, and the middle colour goes through `LayerTint.apply` too (as 8-bit RGB). **Hypomelanistic and isabelline soften a colour that is not natural.** One number per animal, `own`, says how far its coat is from the painted one: d = the largest distance in a and b between the drawn and the painted `middle` of its colour layers (`coat_shift`; 0 for a layer with no colour), `own` = (d − 0.10) ÷ 0.05, held between 0 and 1 (`own_colour`). The goal is then L = L of the drawn middle colour + (L of the look − L of the painted one), and a, b = (1 − `own`) × those of the look + `own` × those of the drawn middle colour × min(1, chroma of the look ÷ chroma of the painted one). So a natural roll looks as on its sheet, and a blue animal is a paler blue in every colour layer. A detail layer has `own` 0. Never add the difference of a and b to a picked colour: on an orange paint it is a shift toward blue, and a blue animal would get more colourful. Natural rolls (1,000 for each skin, with no donor tint) stay under d = 0.10, except 1 in 100 of the Sorna female Brachiosaurus (at most 0.114, so `own` is under 0.3).
2. A later condition changes a and b alone, so the first one keeps the lightness. Axanthic: b × (1 − strength). Anerythristic: a × (1 − strength). Another one adds strength × (its colour − the painted middle colour). Leucistic moves the middle to its own colour instead. A stack always uses the `chroma` rule.
3. Eyes, mouth and nostrils take only the first condition that has a colour for them.
4. A patch goes `patch ÷ 255` of the way in OKLab from the coat to the patch white: the lightness of the texel's leucistic look, a = 0, b = min(0.0032, (1 − L) × 0.27).

Compute a middle colour only from texels on a face of the model: the male Triceratops files hold 6,144 texels off the map.

## The patterns

`patch_mask(body, kind, seed, seeds, coverage)` gives a strength of 0 to 255 per block of 4 × 4 texels. `Body` needs the blocks of the eyes layer too. The hash is splitmix64 on 64-bit integers; the rest is + − × ÷ and square root on doubles. `coverage` is the share of touched blocks; for frosting it is the mean strength. A mask only grows with its coverage, so a vitiligo step is the same mask at coverage × step ÷ 16.
