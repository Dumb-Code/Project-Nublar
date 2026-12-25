## Ask (verbatim)
The lead, on the fixed `patterns.png`: "frosting and splashes low-key look sus dude, no other way of putting it, you can adjust the opacity of sections of the pigmentation btw"

Controller's reading: Piebald B (splashes) and Vitiligo A (frosting) read as hard-edged, fully white cut-out shapes stamped on the coat; the lead allows partial depigmentation. In the references the white is not one flat cut: the dolphins (3 to 5) have crisp white splashes but with grey, half-pale streaks and margins; the black leopard (14) and the cat (15) show frosting as pigment thinned to grey in places and white only where flecks gather; the giraffe (11) pales its patches from the edges before they go white.

## Deliverables
- Piebald B and Vitiligo A use graded depigmentation: each marked texel has a strength from 0 to 100 percent (the coat colour moves that far toward the pattern's white, keeping the artist's per-pixel lightness offsets and no blue lean), in steps of whole texels on the 4x4 grid. Piebald B: solid white cores with a ring of half-pale texels and some thin pale streaks; Vitiligo A: a wide field of light frosting (20 to 50 percent) with a few fully white merged clusters on the head and neck. No shape should read as a cut-out stamp or as any recognisable object.
- The other four variants unchanged; rebuild the two changed folders and `patterns.png`; a look at both tiles at full-body and head size before the report; a report of at most 5 lines, with the strength steps used.

## Files
- `build/concept/pigment/patterns/refs/`
- `build/concept/pigment/patterns/`
- `build/concept/pigment/make_pigment.py`
