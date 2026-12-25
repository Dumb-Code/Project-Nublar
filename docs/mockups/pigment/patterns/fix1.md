## Ask (verbatim)
The lead, on `build/concept/pigment/patterns/patterns.png`: "Fix all three". The three faults the controller named:
1. Lavender tint: the white areas, most visible on the head, lean lilac, as the albino axanthic rex did before `combo2`; white must not lean blue.
2. Noisy look: Piebald D (mottled) and Vitiligo A (frosting) read as scattered single 4x4 blocks, not the merged mottling of the magpies (refs 7, 8) and the cat (ref 15). Single texels are the finest step the skin allows, so marks must be larger joined clusters.
3. Face first is too faint: Vitiligo B's eye rings and muzzle are hard to see; they must read as clearly as on the Rottweilers (refs 12, 13).

## Deliverables
- White in every pattern: each white pixel keeps the artist's lightness offset, but its OKLab b never goes below 0 (as in `combo2`), and a stays near neutral; check no white pixel with b below -0.005 and report it.
- Piebald D and Vitiligo A built from joined clusters: most marks span at least 3 by 3 texels, clusters touch and merge along their edges into marbling, with only a few lone single-texel flecks at the cluster edges; Vitiligo A stays heavier on head and neck, Piebald D keeps dark on chest, upper tail and arm backs.
- Vitiligo B: full, clearly visible white rings round both eyes (at least 1 texel wide all round, as the Rottweilers), white nostrils and muzzle tip, pale patches spreading back from these with a few dark freckles left inside; readable at full-body size.
- Rebuild only the three changed variants plus the white tint fix in the other three, and `patterns.png`; existing files outside `patterns/` unchanged; a look at every tile for lavender, scattered specks and faint rings before the report; a report of at most 6 lines.
