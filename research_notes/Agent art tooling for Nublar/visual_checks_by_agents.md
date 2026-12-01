# Accurate and cheap visual checks by AI agents, and deterministic checks that replace a model's look (as of 2026-11-30)

Method note: pages opened with WebFetch are marked "opened". Items taken only from a search snippet are marked "snippet". Items from my own knowledge or reasoning are in Inferences or marked "unconfirmed". The WebFetch tool summarises pages with a small model, so exact numbers come from that summary, not a raw copy. Where it gave a raw table (Claude vision page, OpenAI page, Fabric Javadoc) I quote it.

## 1. How vision models handle small images, pixel art and image cost

### Takeaway
Claude charges one token per 28x28 px patch and warns of errors under 200 px. OpenAI charges one token per 32x32 px patch times 1.2 on current models. Both vendors' docs say cost follows pixel area, so a 16x16 sprite is nearly free but is hard to read. Upscaling it with nearest-neighbour by 8x to 16x, and sheeting many sprites on one labelled image, costs a few tens to a few hundred tokens. The vendors' docs do not name nearest-neighbour upscaling. That advice comes from inference plus the FineSightBench result (perception saturates near 12 px per object).

### Cited Findings
- Claude: each 28x28 px patch is one visual token. Cost is `ceil(width/28) x ceil(height/28)`. — [Claude vision docs](https://platform.claude.com/docs/en/build-with-claude/vision) (opened)
- Claude resolution tiers: "High-resolution" (Claude 4.7 and later, a list that includes claude-fable-5-2 and claude-opus-5-5): max long edge 2,576 px, max 4,784 visual tokens. "Standard" (all other models): 1,568 px, 1,568 tokens. — same page
- Claude worked examples: 200x200 = 64 tokens (not resized); 1000x1000 = 1,296; 1920x1080 = 2,691 tokens on the high tier (1,560 on standard, resized to 1456x819); 3840x2160 = 4,784 on the high tier. — same page
- Claude price examples: Opus 5.5 at $4 per million input tokens; a 1000x1000 image costs about $5.18 per thousand images. The page says high-resolution images "can use up to roughly three times more visual tokens" than the standard tier and advises downsampling when the extra fidelity is not needed. — same page
- Claude limitation text: the model "might hallucinate or make mistakes when interpreting low-quality, rotated, or very small images under 200 pixels." Spatial and coordinate output is "approximate". Counting is approximate "especially with large numbers of small objects". — same page
- Claude image guidance: keep images clear and not blurry or pixelated; do not crop out key context only to enlarge text; pre-resize or crop large images; lossy compression (JPEG, lossy WebP) adds artifacts, so inspect the exact image sent. — same page
- Claude multi-image guidance: introduce each image with a short text label ("Image 1:", "Image 2:") so the prompt can refer to it by name. Comparison of several images in one request is supported. — same page
- Claude limits: up to 600 images per request on the API (100 is not stated here); with more than 20 images a stricter per-image limit applies (keep each side under 3,000 px). 8000x8000 px max per image. Animated GIFs: only the first frame is used. — same page
- Claude resends all images on every turn of an agent loop: "each request resends the full conversation history", so images accumulate in context; the page suggests the Files API (`file_id`) to keep payloads small. — same page. The token billing effect on a subscription plan is not stated (see Gaps).
- OpenAI current models use 32 px patches: `patch_count = ceil(w/32) x ceil(h/32)`; `tokens = ceil(patch_count x multiplier)`. Multiplier 1.2 for gpt-6-astra, gpt-5.6-sol/terra/luna, gpt-5.5, gpt-5.4 (mini, nano) and gpt-5.2. — [OpenAI images and vision guide](https://developers.openai.com/api/docs/guides/images-vision) (opened; the old platform.openai.com URL redirects here)
- OpenAI `detail` levels: `low` fits 512x512 (gpt-5.6 family); `high` fits 2048x2048 and 2,500 patches; `original` keeps the dimensions (gpt-5.6 family and gpt-6-astra); `auto` equals `original` on those models. Resizing keeps aspect ratio and "never enlarges smaller images." The docs recommend `original` for "dense, small-text, or spatially sensitive images". — same page
- OpenAI worked example (gpt-6-astra, high): 1024x1024 = 1,024 patches = 1229 tokens. — same page
- OpenAI limitations: weaker on small text, rotated content and non-Latin text; "poor at precise spatial localization" and exact counts; images "may be resized before analysis". — same page
- Older OpenAI models (gpt-4o, gpt-4.1, gpt-5.1) use 512 px tiles: `base + tiles x tile_tokens` (gpt-4.1: 85 + 170 per tile). — same page
- Gemini: images with both sides at or under 384 px cost 258 tokens; larger ones are tiled into 768x768 tiles at 258 tokens each. `media_resolution` (Gemini 3 and later) sets the max tokens per image or video frame; higher settings help with fine text and small details. The page states no minimum size. — [Gemini image understanding](https://aistudio.google.com/docs/image-understanding) (opened; ai.google.dev redirects here). Note: a 16x16 image costs 258 tokens on Gemini versus 1 on Claude.
- FineSightBench (arXiv 2606.07861, June 2026) tests objects from 4 to 48 px: perception "saturates around 12 px", but reasoning (spatial relations, counting, order) "stays limited even at larger scales", with numeracy and sequence errors. Models are not named in the abstract. — [arXiv 2606.07861](https://arxiv.org/abs/2606.07861) (abstract opened)
- A UCLA thesis ("Seeing Small") reports that accuracy falls sharply as objects shrink, and that a 14 px icon that straddles several patches loses much accuracy compared with one inside a single patch. — [escholarship](https://escholarship.org/uc/item/8wm0x4vx) (snippet only, unconfirmed)

### Inferences
- Claude token cost, computed from the formula: a raw 16x16 sprite = 1 token; upscaled 8x to 128x128 = 5x5 = 25 tokens; 16x to 256x256 = 10x10 = 100 tokens. A sheet of 18 sprites, each 8x (128 px) with 8 px gaps, in 6 columns x 3 rows is about 816x408 px = 30x15 = 450 tokens. Per-sprite cost is then about 25 tokens, so token cost is not the reason to avoid upscaling. The cost is in the reasoning about it.
- OpenAI cost for the same sheet (gpt-5.6 family, `original`, 816x408 = 26x13 = 338 patches x 1.2) is about 406 tokens. A 16x16 sprite alone = 1 patch x 1.2 = 2 tokens.
- Upscale by an integer that makes each source pixel a whole number of 28 px (Claude) or 32 px (OpenAI) patches only if the goal is one patch per pixel (28x or 32x). That is expensive (16x16 sprite at 32x = 512x512 = 256 patches). A lower factor (8x) is a compromise. I found no measurement of which factor works best. Mark as untested; test it on the 18 sprites against a known defect set.
- Crop to the region of interest before sending. A full 1920x1080 screenshot is 2,691 tokens on Claude's high tier. A 400x300 crop is 15x11 = 165 tokens. The crop also removes irrelevant content that causes false findings.
- Send one question per image or per labelled panel. The Claude doc supports labelling, not a measured benefit; treat as untested.

### Gaps
- No vendor page states a minimum useful image size beyond Claude's "under 200 pixels" warning.
- No vendor measurement of nearest-neighbour versus bilinear upscaling for pixel art was found.
- I did not find how subscription plans (Claude Ultra, ChatGPT Pro) meter image tokens in `claude` and `codex exec -i`. The API token formulas above may not equal plan usage.
- Whether `codex exec -i` sets `detail` to `original` or `auto` is unconfirmed. Check the Codex CLI docs or source.

## 2. Evidence on VLM accuracy for UI, game and fine visual comparison

### Takeaway
Published evidence says VLMs are poor at small located differences and over-credit broken UIs. Prompts that include a reference screenshot and a description of the expected behaviour help a lot. A tool that measures layout beat a VLM judge. There is no VLM study I found that compares two judges against one, or located-defect against overall verdict, directly.

### Cited Findings
- DiffSpot (arXiv 2605.29615): 4,400 web-interface image pairs (3,900 with a CSS difference, 500 with none for hallucination control). 13 frontier VLMs, zero-shot. The best model finds 40.7% of true changes; hard-tier recall is below 23% for every model. Difficulty depends on the changed CSS property; neither pixel magnitude nor CLIP distance predicts recall. The abstract gives no hallucination figure for the no-difference pairs. — [arXiv 2605.29615](https://arxiv.org/abs/2605.29615) (abstract opened)
- "Interaction Scaling" (arXiv 2607.11598): a VLM reading a screenshot rated 14 of 15 visibly broken figures "perfect". A tool that measures the real layout let the loop remove 40-74% of defects across four modalities, and when the VLM acted as reviewer it made slide layouts worse. The mechanism of the measuring tool is not given in the abstract. — [arXiv 2607.11598](https://arxiv.org/abs/2607.11598) (abstract opened; other search snippets suggest DOM geometry, unconfirmed)
- Visual bugs in HTML5 canvas apps (arXiv 2501.09236): one VLM, 80 bug-injected and 20 clean screenshots, four bug types (Layout, Rendering, Appearance, State). Detection reached up to 100% per application with the best context. The best prompt had the app README, a description of the bug types, and a bug-free reference screenshot. — [arXiv 2501.09236](https://arxiv.org/abs/2501.09236) (abstract opened). Models are not named; the paper is from January 2025, so the model is old.
- "MLLM as a UI Judge" (arXiv 2510.08783): MLLMs approximate human UI preferences on some dimensions and diverge on others. — [arXiv 2510.08783](https://arxiv.org/html/2510.08783v1) (snippet only, unconfirmed)
- GUITestScape (arXiv 2605.29532): 61 Android apps, 508 preset defects, with an open-set evaluator "GUIJudge". — [arXiv 2605.29532](https://arxiv.org/pdf/2605.29532) (snippet only, unconfirmed)
- "Ask, Then Grade" (NeurIPS 2026): binary decomposition suits atomic verification and per-question diagnosis, but "is not a generally superior default" for matching human holistic ratings. Text-only judges. — [NeurIPS virtual page](https://neurips.cc/virtual/2026/161241) (snippet only)
- "Judge Anything" (arXiv 2503.17489): checklists and rubrics generally improve score-based multimodal evaluation but can harm pairwise comparison. — [arXiv 2503.17489](https://arxiv.org/pdf/2503.17489) (snippet only)

### Inferences
- The "7 of 18 sprites weak" episode matches the documented failure modes: a model asked for an overall verdict on tiny art gives unstable opinions. A located, checkable claim ("pixel at x,y is colour C", "outline is 1 px") is the safer ask.
- A model's "pass" on a broken image is the more dangerous error (14 of 15 broken figures rated perfect). A deterministic check should come before a model look, and a model look should only confirm what a script cannot measure.
- Two judges from different vendors reduce the chance that both miss the same defect only if their misses are not correlated. I found no measurement of that for VLM judges. The AND rule (both must pass) lowers false passes and raises false fails; this is reasoning, not a cited result.
- Reference beside candidate: the canvas-bug result supports adding a known-good reference screenshot and an expected-behaviour text to the prompt.

### Gaps
- No study found that measures two-judge versus one-judge agreement for vision judging.
- No study found that compares "located defect" against "overall verdict" for visual judging. The reasoning above is inference.
- No benchmark found for pixel art or 16x16 sprites specifically (PixelWorld and PixelBench appear in snippets but are about pixel-rendered text and pixel-by-pixel generation, unconfirmed scope).
- Rubric-design effects on VLM judge agreement: only text-judge and mixed results above; nothing measured on game screenshots.

## 3. Deterministic image comparison tools (shell, Windows)

### Takeaway
For golden-image tests of GUI screens use exact comparison on a masked or cropped region first, then a small tolerance (per-pixel colour threshold plus a count or percent of differing pixels). odiff and pixelmatch are small and solid for this. ImageMagick `compare` is the general tool and is already easy to install with winget. Perceptual hashes are the wrong tool for pixel-exact UI.

### Cited Findings
- Fabric's own default tolerance: Mean Squared Difference with threshold 0.005 (0.5%). — [TestScreenshotComparisonAlgorithm Javadoc](https://maven.fabricmc.net/docs/fabric-api-0.133.4+1.21.8/net/fabricmc/fabric/api/client/gametest/v1/screenshot/TestScreenshotComparisonAlgorithm.html) (opened)
- Qt's comparison guide says strict pixel-by-pixel comparison is sensitive to OS, GPU, drivers and more. — [Qt blog](https://www.qt.io/blog/quality-assurance/understanding-different-image-comparison-algorithms) (snippet only)

#### ImageMagick `compare`
- Publisher: ImageMagick Studio. Licence: ImageMagick licence (GitHub shows NOASSERTION; Apache-2.0-style, unconfirmed). Adoption: 17,978 GitHub stars. Last release 7.1.2-36, published 2026-11-16. — GitHub API (queried by `gh api`, 2026-11-30); winget lists `ImageMagick.Q16` 7.1.2.36.
- Install: `winget install ImageMagick.Q16` (winget search confirmed the id and version; install itself not run). `magick` was not on PATH in the shell used.
- Compare page (opened, [imagemagick.org/compare](https://imagemagick.org/compare/)): `magick compare -verbose -metric rmse a.png b.png diff.png` prints per-channel RMSE. Exit code 0 = similar, 1 = not similar, 2 = error. `-fuzz` treats colours within a distance as equal. `-highlight-color` and `-lowlight-color` style the diff image. `-subimage-search` finds a smaller image inside a larger one (slow without FFTW). The page contradicts itself on the default metric (option summary says RMSE, body says NCC).
- Metric names AE, SSIM, DSSIM, PHASH were not on the page I opened; their existence in `compare` 7.1.x is from my own knowledge, unconfirmed here. Verify with `magick compare -list metric`.
- Example, absolute count of differing pixels with a colour tolerance (usage from knowledge, unconfirmed on the page): `magick compare -metric AE -fuzz 2% a.png b.png null:` writes the count to stderr.
- Verdict: solid basis. Reason: widely used, installable by winget, scriptable, supports masked diffs and sub-image search.

#### odiff
- Publisher: Dmitriy Kovalenko (dmtrKovalenko). Licence MIT. 3,306 GitHub stars. Latest release v4.5.0, 2026-07-23. — GitHub API and npm (queried 2026-11-30); [repo page](https://github.com/dmtrKovalenko/odiff) (opened)
- Install: `npm install odiff-bin` (package `odiff-bin`, binary `odiff`). Node API options: `threshold`, `antialiasing`, `ignoreRegions`, `outputDiffMask`. CLI flags and exit codes were not on the page; run `odiff --help`. Windows binaries: the page says "most of the used platforms" and does not name Windows (unconfirmed).
- Verdict: trial only, until `odiff --help` and a Windows run are checked. Reason: the ignore-regions option fits GUI masks, but flags and Windows support are unconfirmed.

#### pixelmatch
- Publisher: Mapbox. Licence ISC. 7,039 GitHub stars. Latest release v8.0.0, 2026-10-06. — GitHub API and npm (queried 2026-11-30); [repo page](https://github.com/mapbox/pixelmatch) (opened)
- Install: `npm install pixelmatch` (the package provides a `pixelmatch` CLI). CLI: `pixelmatch image1.png image2.png [diff.png] [threshold] [includeAA]`. Exit codes 0 = match, 66 = differ, 65 = size mismatch, 64 = bad usage. Default `threshold` 0.1 (perceptual colour difference 0 to 1); anti-aliased pixels are ignored by default (`includeAA` false). Options include `diffMask`, `alpha`, `aaColor`, `diffColor`, `ignoreMask`. — same page
- Verdict: solid basis. Reason: tiny, widely used, exit codes are scriptable, the anti-alias handling helps with GPU font differences. Minecraft GUI text is not anti-aliased by default, so set `includeAA` to true is probably not needed (inference).

#### Not verified
- Pillow `ImageChops.difference` plus `getbbox()` gives a quick "any difference" test and the bounding box of the change. Publisher Python Pillow team; licence MIT-CMU (HPND) from my knowledge. Install: `pip install pillow`. I did not open the docs this run. Unconfirmed. Verdict: solid basis for custom palette and alpha checks (see section 5) as it is plain Python.
- Perceptual hashes (`imagehash`, ImageMagick `PHASH`): not opened. They are designed to match images that are similar but not identical, so they are the wrong tool for UI regressions. Inference.

### Inferences
- Tolerance recipe for GPU or driver differences: compare the same machine and driver first with zero tolerance; if that is stable, keep it exact for sprites and layout. For 3D scenes allow a small per-pixel colour threshold plus a cap on the share of differing pixels (Fabric's default of 0.5% mean squared difference is a starting point). Calibrate by taking the same screenshot 5 to 10 times and setting the tolerance just above the observed noise. This is reasoning, not a published procedure.
- Mask or crop moving areas (hotbar numbers, clock, entities) with `withRegion` or an ignore mask rather than loosening the global tolerance.

### Gaps
- I did not run any of these tools. No measurement of GPU/driver noise on Minecraft screenshots found.
- ImageMagick licence name and the metric list for `compare` on 7.1.2 were not read from a page.

## 4. Screenshot regression in Minecraft modding (Fabric client GameTest)

### Takeaway
Fabric's client GameTest API already has template comparison with a tolerance, a region option and a sub-image search. It is documented in the Javadoc but not in the Fabric docs page. I found no Mojang or mod-author guide for stable screenshots.

### Cited Findings
- `ClientGameTestContext` methods: `assertScreenshotEquals(String templateImage)` (fuzzy match against a template in the mod's `templates` resources directory), `assertScreenshotEquals(TestScreenshotComparisonOptions)`, `assertScreenshotContains(...)` (searches for the template inside the screenshot and returns its position), `takeScreenshot(String name)` and `takeScreenshot(TestScreenshotOptions)`, `waitTick()`, `waitTicks(int)`, `waitFor(Predicate)` (default timeout 10 seconds). — [ClientGameTestContext Javadoc, Fabric API 0.133.4+1.21.8](https://maven.fabricmc.net/docs/fabric-api-0.133.4+1.21.8/net/fabricmc/fabric/api/client/gametest/v1/context/ClientGameTestContext.html) (opened)
- `TestScreenshotComparisonOptions`: `of(String)`, `of(NativeImage)`, `save()` (also saves the screenshot under the template's name, which helps to create or update golden images), `saveWithFileName(String)`, `withAlgorithm(...)`, `withGrayscale()`, `withRegion(x, y, w, h)`; inherits `disableCounterPrefix()`, `withDestinationDir(Path)`, `withSize(int, int)`, `withTickDelta(float)`. — [TestScreenshotComparisonOptions Javadoc](https://maven.fabricmc.net/docs/fabric-api-0.133.4+1.21.8/net/fabricmc/fabric/api/client/gametest/v1/screenshot/TestScreenshotComparisonOptions.html) (opened)
- Algorithms: `defaultAlgorithm()` (mean squared difference, threshold 0.005), `meanSquaredDifference(float max)`, `exact()` (faster, fails on slight differences). — [TestScreenshotComparisonAlgorithm Javadoc](https://maven.fabricmc.net/docs/fabric-api-0.133.4+1.21.8/net/fabricmc/fabric/api/client/gametest/v1/screenshot/TestScreenshotComparisonAlgorithm.html) (opened)
- Fabric docs for 26.2: client tests implement `FabricClientGameTest.runTest(ClientGameTestContext)`, run with the `runClientGameTest` Gradle task, screenshots land in `build/run/clientGameTest/screenshots`; the page shows only `takeScreenshot` and `waitForChunksRender()`, says "See the respective Javadocs", and warns of a network synchronizer failure on GitHub Actions (workaround `-Dfabric.client.gametest.disableNetworkSynchronizer=true`). — [Fabric docs, automated testing, 26.2](https://docs.fabricmc.net/26.2/develop/automatic-testing) (opened)

### Inferences
- The Javadoc I opened is for Fabric API 0.133.4+1.21.8, not 26.2. Signatures may have changed. Check the Javadoc of the Fabric API version the project uses (the jar's `fabric-client-gametest-api-v1` module).
- `withRegion` plus `assertScreenshotEquals` lets one test compare only a GUI panel, which avoids world noise. `assertScreenshotContains` can check that a sprite appears somewhere.
- Stable-screenshot setup (fixed time, weather, FOV, GUI scale, resolution, clouds, particles off) was not found in any source I opened. The usual levers are game rules and options set from the test, and `withSize` for resolution. Unconfirmed; test in the project.
- Proposal: the same screenshots can be checked by `assertScreenshotEquals` against a golden image and only go to the two model judges when the golden image is missing or deliberately updated. That cuts both token cost and false findings.

### Gaps
- No Mojang or mod source on stable screenshots (time, weather, FOV, clouds, particles) found; I did not find the 26.x Javadoc itself.
- A GitHub PR "Screenshot tests by MyNameIsTrez" in grug-for-minecraft appeared in a search result (snippet only, not opened) and may show a real mod using screenshot tests: [PR 20](https://github.com/grug-lang/grug-for-minecraft/pull/20) (unconfirmed).

## 5. Rule-based checks before any model looks

### Takeaway
I found no off-the-shelf tool for most of these checks. They are short scripts (Pillow or numpy), and the "Interaction Scaling" result shows that measuring beats asking a model for layout defects.

### Cited Findings
- A tool that measures the real layout removed 40-74% of defects where a VLM judge rated 14 of 15 broken figures perfect. — [arXiv 2607.11598](https://arxiv.org/abs/2607.11598) (abstract opened)
- No existing tool for sprite palette checks, 9-slice border checks, pixel-grid alignment of GUI elements, or text-overflow detection in Minecraft GUIs was found in this research. I did not search for each one separately (search budget). Unconfirmed that none exists.

### Inferences
- Checks that a script can do with Pillow (`pip install pillow`) or numpy, in the same order of cost:
  - Size and format: sprite is exactly the expected width and height, PNG, RGBA.
  - Alpha: only values 0 and 255 (Minecraft sprites normally have no partial alpha, except by design for particles); no stray pixels outside the intended mask.
  - Palette: count of distinct colours at or below a cap; all colours within a distance of the mod palette; no near-duplicate colours (a sign of anti-aliasing or a resample).
  - Difference from source: percentage of changed pixels against the source image (with `ImageChops.difference`); fail if below a minimum for "must change" art, or above a maximum for "must stay close" art.
  - Grid alignment: a block-size detection (the largest N such that every NxN block is one colour) shows a sprite that was resampled or drawn at the wrong scale.
  - 9-slice: the corner and edge regions named in the sprite's `.mcmeta` are identical across the tiling rows and columns that should repeat; the centre has no content that would stretch badly.
  - Contrast: WCAG contrast ratio from relative luminance for text colour against the pixel mean of the background behind the text. Needs the text rectangle from the screen code, not from the image.
  - Text overflow: use the vanilla `Font.width(...)` in the GameTest to compare against the widget width (code check, not an image check), which is better than looking.
- Each is a pass or fail with a number, so a model judge only sees what is left over.

### Gaps
- No search was run for each of these checks; there may be tools (for example sprite linters) that I did not find.

## 6. Writing the acceptance checklist for a model judge

### Takeaway
Evidence supports giving the judge an expected description and a reference image. The evidence for binary checklists is mixed: they help atomic checks and hurt holistic agreement. The rest of the advice here is inference.

### Cited Findings
- Best result in the canvas-bug study came from adding the app description, the bug-type list and a bug-free reference screenshot to the prompt. — [arXiv 2501.09236](https://arxiv.org/abs/2501.09236) (abstract opened)
- Binary decomposition is "not a generally superior default" for matching human holistic ratings but is useful for atomic verification. — [NeurIPS 2026 page](https://neurips.cc/virtual/2026/161241) (snippet only)
- Checklists and rubrics can improve scored evaluation and harm pairwise comparison in multimodal judging. — [arXiv 2503.17489](https://arxiv.org/pdf/2503.17489) (snippet only)
- Claude docs: label each image ("Image 1:") and refer to it by name. — [Claude vision docs](https://platform.claude.com/docs/en/build-with-claude/vision) (opened)
- OpenAI docs for the single image: Gemini docs say to place the text prompt before the image for a single image with text. — [Gemini image understanding](https://aistudio.google.com/docs/image-understanding) (opened). Applies to Gemini only.

### Inferences
- Write each check as a claim a pixel can confirm, with the expected value stated: "the top-left 4x4 area is colour #3B3B3B (alpha 255)", not "the border looks right". Ask for PASS or FAIL per check plus the pixel coordinates seen, so a wrong answer is easy to find.
- Put the reference (golden or approved mock-up) and the candidate in one image or two labelled images; ask for differences only. Label both with drawn text.
- Forbid style opinions in the prompt ("do not comment on taste; only the numbered checks"). This targets the "weak" verdict problem. No measurement found.
- Ask for a defect list with locations first, then the verdict. The Claude docs call coordinates approximate, so ask the judge for the region name (from labels or a drawn grid), not for exact pixels.
- Run the deterministic script on every check it can do, and send only the remaining checks to the models.
- No source measured the effect of these choices on inter-judge agreement for game screenshots. Treat as hypotheses to test on a small labelled set (for example the 18 sprites with known defects injected).

### Gaps
- No measured effect of rubric wording on judge agreement for screenshots or pixel art was found.

## 7. Video and motion

### Takeaway
I found no measured guidance for Claude or GPT on frame count or contact-sheet layout. The best published sign is that image-sequence benchmarks show weak temporal reasoning, so motion judgment from a frame strip should be treated as low confidence.

### Cited Findings
- Claude supports animated GIFs only as a first frame, so motion needs separate frames. — [Claude vision docs](https://platform.claude.com/docs/en/build-with-claude/vision) (opened)
- TOMATO (video benchmark of 1,484 questions) argues existing benchmarks can be answered from single frames, so models' temporal reasoning is likely overestimated. — search snippet from [Yale PDF](https://iqr.cs.yale.edu/pubs/shangguan-tomato.pdf) (snippet only, unconfirmed)
- TemporalBench: GPT-4o reaches 38.5% question accuracy. — [arXiv 2410.10818](https://arxiv.org/pdf/2410.10818v1) (snippet only, unconfirmed; the paper id may not be this one)
- TempVS tests event ordering over image sequences with GPT-4o among others. — snippet only; paper id not confirmed.
- The EgoTempo paper includes a frame-count ablation for Gemini Flash and GPT-4o. — [arXiv 2503.13646](https://arxiv.org/pdf/2503.13646) (snippet only, numbers not read)

### Inferences
- For clip checks use ffmpeg to cut evenly spaced stills and judge each as a separate labelled still ("frame 3 of 8, t=0.50 s") rather than relying on the model to see motion. A deterministic check on the joint positions from the animation JSON (the clip file) is more reliable than judging from pictures; the project's rule is to read the clip files first. Unconfirmed against a measurement.
- A contact sheet with a frame number drawn on each cell keeps cost low (one image), but I found no evidence on how many cells a model reads reliably; start with 6 to 8 frames and test.
- Tools: `ffmpeg -i clip.mp4 -vf "fps=4,scale=256:-1,tile=4x2" -frames:v 1 sheet.png` (ffmpeg flags from my own knowledge; unconfirmed here, run once to verify). Add frame numbers with the `drawtext` filter.

### Gaps
- No Claude or GPT measurement of frame count or contact-sheet layout found.
- EgoTempo frame-count numbers were not opened.

## Sources opened (summary)
- Claude vision: https://platform.claude.com/docs/en/build-with-claude/vision
- OpenAI vision: https://developers.openai.com/api/docs/guides/images-vision
- Gemini image understanding: https://aistudio.google.com/docs/image-understanding
- ImageMagick compare: https://imagemagick.org/compare/ (the options page was too long and the metric section was not reached)
- odiff: https://github.com/dmtrKovalenko/odiff ; pixelmatch: https://github.com/mapbox/pixelmatch
- Fabric docs 26.2 and Fabric API Javadoc 0.133.4+1.21.8 (links in section 4)
- arXiv abstracts: 2606.07861, 2605.29615, 2607.11598, 2501.09236
- Release data: `gh api` and `npm view`, 2026-11-30
