# Pigment scripts (F2.4)

The scripts that drew the sheets in `docs/mockups/pigment/`. Their tables `COATS`, `LOOKS`, `SECOND` and `ROLE` hold the colours of each condition by layer role. Claude 1 turns them into the game's tables (`assets/projectnublar/pigment/<species>.json`); see "Left for Claude 1" in `docs/superpowers/plans/2026-12-23-f2.4-appearance.md`.

- `make_pigment.py`: male Tyrannosaurus
- `make_pigment_brachio.py`, `make_pigment_galli.py`, `make_pigment_trike.py`: these species, each set and sex

A script writes its pictures beside itself: run a copy outside the repository. The first lines of three scripts still name their old folders under `build/concept/`.
