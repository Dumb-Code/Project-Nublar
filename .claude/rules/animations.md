---
paths:
  - "common/src/main/resources/assets/projectnublar/geckolib/**"
  - "**/*.animation.json"
  - "**/*.bbmodel"
  - "common/src/main/java/**/entity/**"
  - "docs/plan/**"
  - "docs/superpowers/plans/**"
---

# Animations

- Never write code, tests, plan rules or questions for an animation clip that does not exist; check the clip files first (`common/src/main/resources/assets/projectnublar/geckolib/animations/entity/<species>.animation.json`).
- An agent makes a new clip only as a placeholder, only for a row the lead gave it (D331), and only for a kind in scope (D516, lead 2026-12-07; table in `docs/animation-clip-guide.md`, section 1):
  - Agent: body upright, feet planted (idle variants, look around, call, roar, yawn, sneeze, sniff, head shake, eat, drink).
  - Agent, lead sees the first full pass: slow change of posture with the feet on the ground (sit, lie down, get up, sleep, rest idle).
  - Artist only: the body turns over or leaves the ground, gait cycles, a limb free in the air, contact with another animal. Do not plan, brief or start such a clip; stop and report.
- Blockbench 5.2.2 runs the GeckoLib plugin "GeckoLib Models & Animations" 4.2.5 (since 2026-11-03). It opens the mod's `post: {vector}` clip keys and exports them again with no change.
