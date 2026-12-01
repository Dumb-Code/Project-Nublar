# Code-driven pixel-art tooling for agent-made Minecraft sprites (research as of 2026-11-30)

Method note: about 25 tool calls. Fetched pages were read through a summarising fetch tool, so exact wording is paraphrased. Gaps are listed per section. Nothing was installed or run.

## 1. Scriptable pixel editors (Aseprite, LibreSprite, Pixelorama, Piskel)

### Takeaway
Aseprite has the strongest headless CLI plus Lua scripting, and its EULA permits compiling the source for personal use only. Pixelorama (MIT) and LibreSprite (GPL-2.0) are free but their headless and scripting support was not confirmed from the pages read. Python with Pillow already covers most of what the mod needs, so the editors are optional.

### Cited Findings
- Aseprite EULA: compiling and modifying the source is allowed only for personal purposes or to propose a contribution (section 2(g)). No redistribution to third parties (2(b)). Reverse engineering is prohibited. — [EULA.txt](https://github.com/aseprite/aseprite/blob/main/EULA.txt)
- Aseprite is distributed under three licences: EULA for source and official releases (some bundled modules such as laf, clip and undo are MIT), an educational licence on request, and the Steam Subscriber Agreement for Steam. — [README](https://github.com/aseprite/aseprite/blob/main/README.md)
- Aseprite latest release on the releases page: v1.3.18.6, dated "22 Sep" (year not shown by the fetch). — [releases](https://github.com/aseprite/aseprite/releases)
- Aseprite sells through a "Buy Now" page (Windows, macOS, Ubuntu, optional Steam key) and offers a trial version at /trial/. The pages fetched showed no dollar price. — [aseprite.org](https://www.aseprite.org/), [buy](https://www.aseprite.org/buy/)
- Aseprite CLI flags documented: `-b/--batch` (no UI, exit), `--save-as` (with `{layer}`/`{frame}` placeholders), `--sheet` and `--data` (JSON, `json-hash` or `json-array`), `--split-layers`, `--slice <name>`, `--palette <file>` (replace palette before save), `--scale`, `--color-mode rgb|grayscale|indexed` with `--dithering-algorithm`/`--dithering-matrix`, `--crop x,y,w,h`, `--script <file.lua>` with `--script-param name=value`, `--list-slices`. — [CLI docs](https://www.aseprite.org/docs/cli/)
- Pixelorama: MIT, 11.3k stars, built on Godot. Install: `winget install pixelorama`, also Steam, itch.io, GitHub releases. README lists "Command Line Automation" for bulk exports. The GitHub page showed no release list. — [repo](https://github.com/Orama-Interactive/Pixelorama)
- LibreSprite: GPL-2.0, 8.9k stars, 5,496 commits on master. The page named a SCRIPTING.md but its contents were not read, and CLI batch support was not stated. — [repo](https://github.com/LibreSprite/LibreSprite)
- Aseprite community has an extension "Minecraft Resource Pack Helper" (thread title seen in a search result; not opened). — [thread](https://community.aseprite.org/t/extension-minecraft-resource-pack-helper/28605)

### Inferences
- Verdict Aseprite: trial only for the agents. Source build is allowed for personal use but a purchased licence or compile is needed, and the mod's art pipeline gains little over Pillow. Useful mainly for palette-indexed export, slice export and Lua tests if the lead already owns it.
- Verdict Pixelorama: trial only, until its CLI flags are confirmed from the docs (see gaps).
- Verdict LibreSprite: no for now. GPL-2.0 is fine for tool use, but CLI and scripting are unconfirmed.
- Verdict Piskel: no. Browser app, not covered by any fetched source; no headless route found.

### Gaps
- Aseprite dollar price not shown by the fetched pages (unconfirmed). Release year for v1.3.18.6 not shown.
- Pixelorama CLI flags: the docs URL docs.pixelorama.org does not resolve; the wiki page had no flags. Real docs are at https://orama-interactive.github.io/Pixelorama-Docs (linked by the README), not opened. Headless (no window) support is unconfirmed.
- LibreSprite scripting and CLI contents not read. Piskel not researched beyond a judgement.

## 2. MCP servers and agent skills for pixel art

### Takeaway
Several Aseprite MCP servers exist. The largest (diivi, 1.1k stars) exposes an unrestricted Lua runner, which breaks the "no untrusted code" rule unless sandboxed. The Go server willibrandon/pixel-mcp has pixel-art-specific tools. All need a licensed Aseprite. None for Pixelorama was found.

### Cited Findings
- diivi/aseprite-mcp: MIT, 1.1k stars, 45 commits, Python 3.13+ and uv. 123 tools in 18 categories (canvas, drawing, layers, animation, palettes, effects, exports, analysis). `run_lua_script` runs Aseprite Lua in batch mode; the README warns it "Runs unrestricted code on the host." Last-commit date not shown. — [repo](https://github.com/diivi/aseprite-mcp)
- willibrandon/pixel-mcp: MIT, 164 stars, 29 forks, 123 commits, Go 1.23+, build with `git clone ...; make build`. Aseprite 1.3.0+ only (1.3.10+ recommended), needs `aseprite_path`. 48 tools including draw_pixels, draw_contour, apply_outline, apply_shading, draw_with_dither, downsample_image, get_palette/set_palette, analyze_reference, analyze_palette_harmonies, suggest_antialiasing, export_spritesheet. Whether it executes arbitrary Lua was not stated. Last-commit date not shown. — [repo](https://github.com/willibrandon/pixel-mcp)
- Other servers found by search, repositories not opened: rkdfx/aseprite-mcp (Lua automation), oaktreegames/aseprite-live-mcp (PyPI, drives a live editor), ayigityol/aseprite-mcp (Node), ZhangDongyang800/Aseprite_MCP (three tools including run Lua), ext-sakamoro/AsepriteMCP. Most need `ASEPRITE_PATH`. — [search result summary via mcpservers.org](https://mcpservers.org/servers/diivi/aseprite-mcp)
- No Pixelorama MCP server or agent skill appeared in the searches run (absence of evidence only).

### Inferences
- diivi: no for this project (arbitrary Lua, and its own README says unrestricted code on the host).
- willibrandon/pixel-mcp: trial only. Check its source for a Lua escape hatch before use, and note it adds a paid-Aseprite dependency for work Pillow does.
- The tools that matter (outline, shading ramps, dithering, palette analysis) are small enough to write as our own Pillow functions, which also keeps "real pixels from files" intact.

### Gaps
- Stars and last-commit dates for the five unopened servers. No search was run for generic (non-Aseprite) pixel-art MCP servers or Claude/Codex skills.

## 3. Deterministic techniques (palette, quantise, ramps, outline, dither, grid snap, mcmeta)

### Takeaway
Pillow's `quantize(palette=...)` with `Dither.NONE` snaps an image to a fixed palette deterministically. Grid-snapping a generated image is best done with proper-pixel-art (`ppa`). Minecraft GUI 9-slice and particle animation are plain JSON `.mcmeta` files.

### Cited Findings
- Pillow `Image.quantize(colors=256, method=None, kmeans=0, palette=None, dither=FLOYDSTEINBERG)`. Methods: MEDIANCUT (default for most), MAXCOVERAGE, FASTOCTREE (default for RGBA; MEDIANCUT and MAXCOVERAGE do not support RGBA), LIBIMAGEQUANT. `palette=` quantises to a given image's palette. `dither` accepts `Dither.NONE`. libimagequant is not always built in; check with `PIL.features.check_feature("libimagequant")`. Licence of libimagequant not covered by that page. — [Pillow Image docs](https://pillow.readthedocs.io/en/stable/reference/Image.html)
- proper-pixel-art (`ppa`): MIT, 615 stars, latest release v2.0.0 dated "10 October" (year not shown). Install `pip install proper-pixel-art` or `uvx --from "proper-pixel-art" ppa <input>`. CLI: `ppa <input> -o <out> -c <palette size> -s <scale> [-t]`, plus `--color-method dominant|palette`, `-w` pixel width (auto-detected), `-u` initial upscale, `--intermediate-dir`, YAML `--config`. Algorithm: 2x nearest upscale, Canny edges, morphological close, probabilistic Hough lines, cluster, grid spacing validated by reconstruction error, one colour per cell. Works well when the image is already roughly grid-aligned. Windows not mentioned. — [repo](https://github.com/KennethJAllen/proper-pixel-art)
- Other snappers seen in a search listing, not opened: Sprite Fusion Pixel Snapper (`pixel-snapper` on PyPI), `spritegrid` (PyPI), harjeb/perfectPixel, DeAI PixelKit (Aseprite extension). — [search listing](https://pypi.org/project/pixel-snapper/)
- Minecraft GUI sprite metadata: file `<sprite>.png.mcmeta` with root `gui` > `scaling`. Fields: `type` (`stretch` default, `tile`, `nine_slice`), `width`, `height` (required for tile and nine_slice), `stretch_inner` (bool, default false), `border` (int or object with left/top/right/bottom). — [Minecraft Wiki, Resource pack](https://minecraft.wiki/w/Resource_pack)
- Animation metadata: `<texture>.png.mcmeta` with root `animation`: `interpolate` (default false), `width`, `height` (frame size), `frametime` (ticks, default 1), `frames` (indices or `{index, time}`). — [Minecraft Wiki, Resource pack](https://minecraft.wiki/w/Resource_pack)
- Aseprite-side tools for the same jobs (indexed export, `--palette`, dithering matrices) are in section 1.

### Inferences
- Suggested recipe (ours, untested): extract palette with `Image.getcolors()` from the target vanilla texture (campfire smoke, GUI panels); build a P-mode palette image; `img.convert("RGB").quantize(palette=pal, dither=Image.Dither.NONE)`; then force alpha to 0 or 255 with a threshold (avoids stray semi-transparent pixels). Using `palette=` avoids libimagequant. A hue-shifted ramp can be built in `colorsys` HSV or OKLab with hue turning toward warm in highlights and cool in shadows (rule of thumb, see section 5).
- For generated drafts, run `ppa` with `-c <n>` and `--color-method palette`, then re-quantise to the mod palette. Verify `-w` auto-detection on 16 x 16 targets because the README gives no size limit.
- Selective outlining and ramps: no library found; write in Pillow using a 4-neighbour alpha mask. Nothing was verified.

### Gaps
- libimagequant licence and Windows wheel availability: not checked. No comparison of dithering at 16 x 16 found. Pillow page was read to 100,000 of 164,645 characters.

## 4. Sprite linters and validators

### Takeaway
No texture-style linter for Minecraft resource packs was found. Existing validators check pack structure. A small custom Pillow checker is the realistic option.

### Cited Findings
- MrKinau/ResourcePackValidator: GPL-3.0, 13 stars, 44 commits. Runs checks the vanilla client does on load plus extras. Command: `resourcepackvalidator -rp resourcepack -config config.json [-report ./report.xml]`; also a GitHub Action `MrKinau/ResourcePackValidator@v2` and Docker image `ghcr.io/mrkinau/resourcepackvalidator:master`. Whether it inspects pixels is not stated; "Ideas" mention animated-texture frame counts. — [repo](https://github.com/mrkinau/resourcepackvalidator)
- solid-resourcepack/solid-lint (linting API built on unnamed/creative, author calls it experimental), Mojang/slicer (pack format migration, not a validator), Minecraft Creator Tools (Bedrock). Seen in search results only. — [search results](https://github.com/Mojang/slicer)

### Inferences
- A mod-specific linter (palette size, off-palette colours, alpha not in {0,255}, 1x contrast, mcmeta present and consistent with image size, light direction) must be written. Checks are all simple Pillow/NumPy operations. No source supports a ready tool for "consistent light direction" or "readability at 1x".
- Verdict ResourcePackValidator: trial only, for JSON and mcmeta structure. Not a sprite-style checker.

### Gaps
- Whether the validator checks nine_slice sizes or texture dimensions: not read (doc/VALIDATORS.md not opened). No GitHub-wide search beyond one query was done.

## 5. Published Minecraft texture style guides

### Takeaway
There is no official Mojang style guide in the sources found. The practical canon is Faithful's guidelines (Jappa as reference style) plus community tutorials.

### Cited Findings
- Faithful 32x guidelines: use only colours from the vanilla texture (add one or two for blending at most); roughly 10 colours or fewer (source text is ambiguous, likely a typo); do not put darkest and lightest colours next to each other, use a transition colour; reduce banding where possible; shading depends on material and shape (dithering for rough materials, anti-aliasing for gems and slime, little blending for glazed terracotta); lines that would be 2 px at double resolution should usually be 1 px; remove generated noise unless it changes the look. No single light direction is set. Hue shifting is not addressed. — [Faithful f32 guidelines](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines)
- Other Faithful and community pages listed by search, not opened: [Faithful cf32 guidelines](https://docs.faithfulpack.net/pages/textures/cf32-texturing-guidelines), [Faithful glossary](https://docs.faithfulpack.net/pages/textures/glossary), [Blockbench Minecraft style guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide/), [Planet Minecraft shading tutorial](https://PlanetMinecraft.com/blog/shading-tutorialvery-serious-stuff-right-there/).
- Search summary (unverified, from snippets): tutorials suggest ramps of 3 to 5 shades, highlights shifting warm and shadows cool, 1 px outlines, and flowers or plants breaking the dark-outline rule. These are rules of thumb, not a spec. — [search summary of the pages above](https://docs.faithfulpack.net/pages/textures/glossary)

### Inferences
- For the mod, a better "guideline" is measured from its own art: take palettes, ramp lengths and outline presence from existing vanilla and mod PNGs, and make the linter check against those values.

### Gaps
- No Mojang-authored guide found. Jappa's own statements were not found. Hue-shift and light-direction rules lack a primary source. Blockbench and Planet Minecraft pages not opened.

## 6. Independent evidence on drawing by code vs generate-then-snap vs editing

### Takeaway
No controlled comparison at 16 x 16 was found. Sources describe pipelines, mostly vendor or practitioner posts.

### Cited Findings
- Asset Forge: an LLM draws sprites as geometric commands on a fixed palette, rasterised into a pixel grid, scored by an Opus judge calibrated against blind human scores over five rounds. Sizes tested were 32 to 64 px, not 16 x 16. — [Asset Forge](https://matthewdeaves.github.io/assetforge)
- Rangy (vendor blog): AI output becomes real pixel art only after nearest-neighbour downsampling and palette quantisation; thin outlines and single-pixel highlights are lost in conversion. — [Rangy](https://rangy.ai/blog/ai-pixel-art)
- GamineAI guide: generate large, then downscale and hand-clean. — [GamineAI](https://dev.to/gamineai/how-to-make-pixel-art-with-ai-for-games-pipeline-guide-for-2026-789)
- Sprite Fusion claims native 16/32/64 px generation respecting resolution exactly; this is a vendor claim. — [Phaser news](https://phaser.io/news/2026/08/sprite-fusion-tilemap-editor-phaser)

### Inferences
- The only evidence for editing existing art (recolour, crop) is that it keeps real pixels, which the project already requires; no source measured its quality. A reasonable test is the project's own: a small blind rubric on 5 to 10 sprites per method, run once.

### Gaps
- No head-to-head study of code-drawn, generate-and-snap, and edit methods. Pages other than Asset Forge, Rangy and GamineAI were not opened; Asset Forge details came from a search snippet.
