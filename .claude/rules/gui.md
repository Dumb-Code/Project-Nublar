---
paths:
  - "nublar-gui/**"
  - "common/src/main/java/net/dumbcode/projectnublar/client/screen/**"
  - "common/src/main/java/net/dumbcode/projectnublar/client/widget/**"
  - "common/src/main/resources/assets/projectnublar/textures/gui/**"
---

# GUI design (nublar-gui)

- Screens in `nublar-gui` are in-game Minecraft screens drawn in Java (`GuiGraphicsExtractor`, `AbstractWidget`), not HTML. From the `ui-ux-pro-max` skill, take palette, contrast, visual hierarchy, spacing and widget-state guidance (hover, focus, disabled). Ignore its web fonts, CSS and framework code.
- Sizes are in GUI pixels. A layout must still fit at every GUI scale and in a small window.
- Text uses the vanilla `Font`. Colours are ARGB ints (`ARGB` helpers).
- Backgrounds, buttons and handles are sprites drawn with `blitSprite`. A new look needs a sprite texture, not code-drawn shapes.
- Keep narration (`NarrationElementOutput`) working on every new widget. It is the screen-reader path.
