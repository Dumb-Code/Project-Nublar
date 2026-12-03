# Interface

The sheets show file names but not folder paths. Many files are named `1.png`, `2.png`, `3.png`, `4.png`, `background.png`, `off.png`, or `on.png`. The subject or sheet position identifies them below.

Tone counts are approximate. They count visible shade groups, not exact palette entries. Border widths are also estimates at the stated real size. A dash means that the image does not show a distinct state or a readable symbol.

## Containers and shared controls

| File | What it is | Real size | Style, colours and tones | Borders and bevels | Text or symbols | States shown |
|---|---|---:|---|---|---|---|
| `back.png` | Background tile | 16 × 16 | Custom; brown dirt with grey flecks; about 5–7 tones | No frame | None | One texture |
| `coralo.png` | Container background | 256 × 256 | Vanilla grey container; grey, black and white; about 4–5 tones | Outer bevel about 1–2 px: light top/left, dark bottom/right. Slots have dark top/left and light bottom/right edges, about 1 px | Faint slot symbols below the panel | One layout |
| `dino.png` | Container background | 256 × 256 | Vanilla grey container; about 4–5 grey tones plus black and white | Same outer and slot bevel direction as `coralo.png`; about 1–2 px | Faint symbol below the panel | One layout |
| `therimoss.png` | Container background | 256 × 256 | Vanilla grey container; about 4–5 grey tones plus black and white | Same outer and slot bevel direction; about 1–2 px | Two faint symbols below the panel | One layout |
| `scorching_horn.png` | Container background | 256 × 256 | Vanilla grey container; pale grey with black and white edges; about 4 tones | Outer bevel about 1–2 px, light top/left and dark bottom/right | None visible | One layout |
| `talk.png` | Container and speech frame | 256 × 256 | Vanilla grey container with off-white speech panel; about 5 grey tones plus black | Container bevel about 1–2 px. Speech panel has a light upper edge and darker lower/right shadow, about 1–3 px | Speech-bubble pointer | One layout |
| `locked_slot.png` | Icon | 16 × 16 | Custom; white and grey padlock; about 4–5 tones | Dark and light pixel edges define the lock | Padlock | Locked symbol |
| `recipe_viewer.png` | Recipe frame | 128 × 64 | Parchment; tan and brown; about 4–6 tones | Grid cells have light upper/left edges and darker lower/right edges, about 1 px | Arrow, 3 × 3 grid and output square | One layout |
| `off.png`, page arrows, `gui_00` | Buttons | 576 × 320 | Parchment; tan and brown; about 4–5 tones | Small square frames, about 1 px; light upper/left, dark lower/right | Left and right curved arrows | Unselected pair |
| `on.png`, page arrows, `gui_00` | Buttons | 576 × 320 | Parchment; paler tan and cream; about 4–5 tones | Bright square outline, about 1 px | Left and right curved arrows | Highlighted pair |
| `off.png`, right navigation, `gui_06` | Buttons | 576 × 320 | Custom; dark red tabs with coloured icons; about 3–5 tones per tab | Dark edges; pointed right ends | Book, creature and other small icons; trophy, gear and logo at bottom | Unselected |
| `on.png`, right navigation, `gui_06` | Buttons | 576 × 320 | Custom; red, gold, blue and purple; about 3–5 tones per tab | Thin light outlines, about 1 px | Same icons as matching `off.png` | Highlighted |

The `on` and `off` names identify paired appearances. The pictures alone do not establish whether `on` means hover, selection, or another active state.

## Guidebook foundations and index

All files in this table are **576 × 320**.

| File | What it is | Style, colours and tones | Borders and bevels | Text or symbols | States shown |
|---|---|---|---|---|---|
| `background.png`, closed cover, `gui_00` | Background | Custom; tan, brown, dark blue and orange; about 5–8 tones per material | Layered dark and light edges around the cover; several pixels wide | None | One appearance |
| `background.png`, plain open book, `gui_00` | Page | Parchment; cream, tan and brown; about 5–8 tones | Irregular dark page edge; red-brown stitched centre seam, about 2–4 px | None | One appearance |
| `info.png`, stamps index, `gui_00` | Page, badges and bar | Custom; gold heading, coloured ribbons and creature images; many tones | Ribbons have pointed ends and thin light/dark edges | “STAMPS”; seven creature names | One appearance |
| `off.png`, stamp grid, `gui_00` | Stamps | Parchment; tan and brown; about 4–6 tones | Diamond-shaped light and dark frames, about 1–2 px | Small creature, skull and other symbols | Muted |
| `on.png`, stamp grid, `gui_00` | Stamps | Custom; bright purple, green, cyan, red and gold; about 4–7 tones each | Gold and pale diamond frames, about 1–2 px | Matching small symbols | Coloured |
| `background.png`, purple crystals, `gui_00` | Page | Parchment with purple crystals; about 5–8 tones per material | Irregular page edge and stitched spine; crystal clusters overlap corners | None | One appearance |
| `background.png`, coral, `gui_01` | Page | Parchment with blue, pink, red and yellow coral; about 5–8 tones per material | Irregular edge and stitched spine; coral overlaps corners | None | One appearance |
| `background.png`, plain, `gui_02`, middle | Page | Parchment; cream and tan; about 5–8 tones | Irregular page edge and stitched spine | None | One appearance |
| `background.png`, plain, `gui_02`, lower | Page | Parchment; cream and tan; about 5–8 tones | Irregular page edge and stitched spine | None | One appearance |
| `background.png`, vines, `gui_02` | Page | Parchment with green vines and shrubs; about 5–8 tones per material | Irregular edge and stitched spine; vegetation crosses the edges | None | One appearance |
| `background.png`, red growth, `gui_03` | Page | Parchment with red growths; about 5–8 tones per material | Irregular edge and stitched spine; growths overlap edges | None | One appearance |
| `background.png`, sculk, `gui_04`, middle | Page | Parchment with dark teal growths; about 5–8 tones per material | Irregular edge and stitched spine | None | One appearance |
| `background.png`, sculk, `gui_04`, bottom | Page | Parchment with dark teal growths; about 5–8 tones per material | Irregular edge and stitched spine | None | One appearance |
| `background.png`, green growth, `gui_05` | Page | Parchment with bright green foliage; about 5–8 tones per material | Irregular edge and stitched spine | None | One appearance |
| `1.png`, credits, `gui_02` | Page and icons | Custom; purple, gold and tan; about 4–6 tones per element | Thin ornamental divider lines and small framed icons | “ETERNAL CREATIONS”; social icons | One appearance |
| `1.png`, introduction, `gui_02` | Page and illustration | Custom; dark image, gold title, tan icons; many tones | Image appears taped to page; small framed icons and divider lines | “ARCHIE’S DINO Mod” | One appearance |
| `2.png`, amber, `gui_02` | Page and illustrations | Parchment; tan and brown; about 5–8 tones | Thin banner and divider edges | “THE AMBER”, “USES” | One appearance |

## Creature guide pages

All files in this table are **576 × 320**. Parchment illustrations use many sampled colours. The small sepia diagrams generally use about 4–8 visible brown and cream tones. Their frames and paper edges are irregular, usually about 1–2 px.

| File | What it is | Style, colours and tones | Borders and bevels | Text or symbols | States shown |
|---|---|---|---|---|---|
| `1.png`, Chorus select, `gui_00` | Stamp/frame | Purple creature image in cream and gold frame; many tones | Thin stepped frame; pink clip | Creature portrait | One appearance |
| `2.png`, Chorus select, `gui_01` | Icons | Tan frames with purple item and armour icons; about 4–8 tones each | Thin cream/dark square frames | Weapon and four armour icons | One appearance |
| `1.png`, Chorus info, `gui_01` | Page | Parchment; purple title and sepia icons; many tones | Ribbon and small picture frames; thin dark/light edges | “CHORUSOATL”, “ABILITIES”; hearts and other small symbols | One appearance |
| `2.png`, Chorus instructions, `gui_01` | Page | Parchment diagrams; tan and brown | Heading bars and a small framed image | “TAMING”, “HATCHING” | One appearance |
| `3.png`, Chorus instructions, `gui_01` | Page | Parchment diagrams; tan and brown | Heading bars and ornamental divider | “COMMAND & CONTROL”, “CRAFTING” | One appearance |
| `off.png`, Chorus tabs, `gui_01` | Buttons | Purple gradient; white icons; about 4–6 tones | Pointed left end; no bright outer line | Three white symbols | Unselected |
| `on.png`, Chorus tabs, `gui_01` | Buttons | Purple gradient; white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Chorus art, `gui_01` | Illustration | Purple creature on torn parchment; many tones | Irregular paper edge | None | One appearance |
| `2.png`, Chorus equipment, `gui_01` | Illustration and frame | Purple creature and tan note; many tones | Torn paper; thin brown note frame; pink clip | None | One appearance |
| `3.png`, Chorus weapon, `gui_01` | Illustration and frame | Purple weapon and tan note; many tones | Torn paper; thin brown note frame; pink clip | None | One appearance |
| `4.png`, Chorus armour, `gui_01` | Illustration and frames | Purple armour and tan notes; many tones | Four thin brown note frames with pink clips | None | One appearance |
| `1.png`, Coralo select, `gui_01` | Stamp/frame | Cyan creature image in cream and gold diamond; many tones | Thin stepped diamond frame; cyan clip | Creature portrait | One appearance |
| `2.png`, Coralo select, `gui_01` | Icons | Tan frames with cyan item and armour icons; about 4–8 tones each | Thin light/dark square frames | Weapon and four armour icons | One appearance |
| `1.png`, Coralo info, `gui_01` | Page | Parchment; cyan title and sepia icons; many tones | Ribbon and picture frames | “CORALOSAUR”, “ABILITIES”; hearts and other symbols | One appearance |
| `2.png`, Coralo instructions, `gui_01` | Page | Sepia illustrations; tan and brown | Heading bars | “TAMING”, “HATCHING” | One appearance |
| `3.png`, Coralo instructions, `gui_02` | Page | Sepia illustration; tan and brown | Heading bars and divider lines | “COMMAND & CONTROL”, “CRAFTING” | One appearance |
| `off.png`, Coralo tabs, `gui_02` | Buttons | Cyan/teal gradient and white icons; about 4–6 tones | Pointed left end | Three white symbols | Unselected |
| `on.png`, Coralo tabs, `gui_02` | Buttons | Cyan/teal gradient and white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Coralo art, `gui_02` | Illustration | Cream, teal and bright coral creature on parchment; many tones | Irregular paper edge | None | One appearance |
| `2.png`, Coralo equipment, `gui_02` | Illustration and frame | Coral creature and saddle; many tones | Torn paper; thin brown note frame; cyan clip | None | One appearance |
| `3.png`, Coralo weapon, `gui_02` | Illustration and frame | Teal and coral bow; many tones | Torn paper; thin brown note frame; cyan clip | None | One appearance |
| `4.png`, Coralo armour, `gui_02` | Illustration and frames | Cream and teal armour; many tones | Four thin brown note frames with cyan clips | None | One appearance |
| `1.png`, Lushsaur select, `gui_02` | Stamp/frame | Green creature image in cream frame; many tones | Stepped frame and pink clip | Creature portrait | One appearance |
| `2.png`, Lushsaur select, `gui_02` | Icons | Tan frames with green/brown item and armour icons | Thin light/dark square frames | Weapon and four armour icons | One appearance |
| `1.png`, Lushsaur info, `gui_03` | Page | Parchment; purple title and sepia icons; many tones | Ribbon and small picture frames | “LUSHSAUR”, “ABILITIES”; hearts and other symbols | One appearance |
| `2.png`, Lushsaur instructions, `gui_03` | Page | Sepia illustrations; tan and brown | Heading bars and small framed image | “TAMING”, “HATCHING” | One appearance |
| `3.png`, Lushsaur instructions, `gui_03` | Page | Parchment; tan and brown | Heading bars and ornamental divider | “COMMAND & CONTROL”, “CRAFTING” | One appearance |
| `off.png`, Lushsaur tabs, `gui_03` | Buttons | Brown gradient and white icons; about 4–6 tones | Pointed left end | Three white symbols | Unselected |
| `on.png`, Lushsaur tabs, `gui_03` | Buttons | Brown gradient and white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Lushsaur art, `gui_03` | Illustration | Green, grey and brown creature on parchment; many tones | Irregular paper edge | None | One appearance |
| `2.png`, Lushsaur equipment, `gui_03` | Illustration and frame | Green and brown creature with equipment; many tones | Torn paper; thin brown note frame; pink clip | None | One appearance |
| `3.png`, Lushsaur weapon, `gui_03` | Illustration and frame | Brown, green and grey mace; many tones | Torn paper; thin brown note frame; pink clip | None | One appearance |
| `4.png`, Lushsaur armour, `gui_03` | Illustration and frames | Brown, grey and green armour; many tones | Four thin brown note frames with pink clips | None | One appearance |
| `1.png`, Obsidiceratops select, `gui_03` | Stamp/frame | Red and purple creature image in cream frame; many tones | Stepped light/dark frame | Creature portrait | One appearance |
| `2.png`, Obsidiceratops select, `gui_03` | Icons | Tan frames with red/purple item and armour icons | Thin light/dark square frames | Item and four armour icons | One appearance |
| `1.png`, Obsidiceratops info, `gui_03` | Page | Parchment; purple title and sepia icons; many tones | Ribbon and small picture frames | “OBSIDICERATOPS”, “ABILITIES”; hearts and other symbols | One appearance |
| `2.png`, Obsidiceratops instructions, `gui_03` | Page | Sepia illustrations; tan and brown | Heading bars, dividers and framed image | “TAMING”, “HATCHING” | One appearance |
| `3.png`, Obsidiceratops instructions, `gui_03` | Page | Parchment; tan and brown | Heading bars and dividers | “COMMAND & CONTROL”, “CRAFTING” | One appearance |
| `off.png`, Obsidiceratops tabs, `gui_04` | Buttons | Purple gradient and white icons; about 4–6 tones | Pointed left end | Three white symbols | Unselected |
| `on.png`, Obsidiceratops tabs, `gui_04` | Buttons | Purple gradient and white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Obsidiceratops art, `gui_04` | Illustration | Red, black and purple creature on parchment; many tones | Irregular paper edge | None | One appearance |
| `2.png`, Obsidiceratops equipment, `gui_04` | Illustration and frame | Red and purple creature with saddle; many tones | Torn paper; thin brown note frame; pink clip | None | One appearance |
| `3.png`, Obsidiceratops item, `gui_04` | Illustration and frame | Black, purple, gold and red item; many tones | Torn paper; thin brown note frame; pink clip | None | One appearance |
| `4.png`, Obsidiceratops armour, `gui_04` | Illustration and frames | Red, black and cream armour; many tones | Four thin brown note frames with pink clips | None | One appearance |
| `1.png`, Sculkraptor select, `gui_04` | Stamp/frame | Dark teal creature image in cream frame; many tones | Stepped frame and gold clip | Creature portrait | One appearance |
| `1.png`, Sculkraptor info, `gui_04` | Page | Parchment; gold title and sepia icons; many tones | Ribbon and picture frames | “SCULKRAPTOR”, “ABILITIES”; hearts and other symbols | One appearance |
| `2.png`, Sculkraptor instructions, `gui_04` | Page | Sepia diagrams; tan and brown | Heading bars and framed images | “NEST RAID”, “HATCHING”; three item icons | One appearance |
| `3.png`, Sculkraptor instructions, `gui_04` | Page | Sepia diagrams; tan and brown | Heading bars | “COMMAND & CONTROL”, “PACK BEHAVIOR” | One appearance |
| `off.png`, Sculkraptor tabs, `gui_04` | Buttons | Teal gradient and white icons; about 4–6 tones | Pointed left end | Three white symbols | Unselected |
| `on.png`, Sculkraptor tabs, `gui_04` | Buttons | Teal gradient and white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Sculkraptor art, `gui_04` | Illustration | Two dark teal and cream creatures on parchment; many tones | Irregular paper edge | None | One appearance |
| `1.png`, Sculksaur select, `gui_05` | Stamp/frame | Dark teal creature image in cream frame; many tones | Stepped frame and red clip | Creature portrait | One appearance |
| `2.png`, Sculksaur select, `gui_05` | Icons | Tan frames with teal item and armour icons | Thin light/dark square frames | Weapon and four armour icons | One appearance |
| `1.png`, Sculksaur info, `gui_05` | Page | Parchment; red title, teal decoration and sepia image; many tones | Ribbon and small picture frames | “SCULKSAUR”; hearts and other symbols | One appearance |
| `2.png`, Sculksaur instructions, `gui_05` | Page | Sepia icons; tan and brown | Heading bars | “ABILITIES”, “CRAFTING” | One appearance |
| `off.png`, Sculksaur tabs, `gui_05` | Buttons | Red gradient and white icons; about 4–6 tones | Pointed left end | Three white symbols | Unselected |
| `on.png`, Sculksaur tabs, `gui_05` | Buttons | Red gradient and white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Sculksaur art, `gui_05` | Illustration | Dark teal and cream creature on parchment; many tones | Irregular paper edge | None | One appearance |
| `2.png`, Sculksaur weapon, `gui_05` | Illustration and frame | Teal and pale weapon; many tones | Torn paper; thin brown note frame; red clip | None | One appearance |
| `3.png`, Sculksaur armour, `gui_05` | Illustration and frames | Dark teal and cream armour; many tones | Four thin brown note frames with red clips | None | One appearance |
| `1.png`, Therimoss select, `gui_05` | Stamp/frame | Green creature image in cream frame; many tones | Stepped frame and blue clip | Creature portrait | One appearance |
| `2.png`, Therimoss select, `gui_05` | Icons | Tan frames with green item and armour icons | Thin light/dark square frames | Five claw icons and four armour icons | One appearance |
| `1.png`, Therimoss info, `gui_05` | Page | Parchment; blue title and sepia icons; many tones | Ribbon and picture frame | “THERIMOSS”, “ABILITIES”; hearts and other symbols | One appearance |
| `2.png`, Therimoss instructions, `gui_05` | Page | Sepia illustrations; tan and brown | Heading bars and framed image | “TAMING”, “HATCHING” | One appearance |
| `3.png`, Therimoss instructions, `gui_05` | Page | Sepia illustration; tan and brown | Heading bars and divider lines | “COMMAND & CONTROL”, “CRAFTING” | One appearance |
| `off.png`, Therimoss tabs, `gui_06` | Buttons | Green gradient and white icons; about 4–6 tones | Pointed left end | Three white symbols | Unselected |
| `on.png`, Therimoss tabs, `gui_06` | Buttons | Green gradient and white icons; about 4–6 tones | Thin white outline, about 1 px | Same three symbols | Highlighted |
| `1.png`, Therimoss art, `gui_06` | Illustration | Green and brown creature on parchment; many tones | Irregular paper edge | None | One appearance |
| `2.png`, Therimoss equipment, `gui_06` | Illustration and frame | Green creature with saddle; many tones | Torn paper; thin brown note frame; blue clip | None | One appearance |
| `3.png`, Therimoss claws, `gui_06` | Illustration and frames | Green, black and pink claw item; many tones | Four thin brown note frames with blue clips | None | One appearance |
| `4.png`, Therimoss armour, `gui_06` | Illustration and frames | Green and brown armour; many tones | Four thin brown note frames with blue clips | None | One appearance |

### Guidebook art as a set

The guide uses wide, two-page parchment spreads. Pages have mottled colour, worn edges, and a stitched centre seam. Plants, crystals, coral, or sculk overlap the page edges for different creatures.

The index uses coloured ribbons and diamond badges. Other pages use clipped photographs, small framed icons, sepia diagrams, and large rendered views of creatures and equipment. Repeated tabs use the same three white symbols with a colour assigned to each section.

The result has more layered illustration, colour coding, decoration, and custom navigation than the plain page and text presentation associated with a vanilla Minecraft book. The sheets show art layers; they do not show the complete interactive book.

# Items

The ordinary item sprites are labelled **16 × 16**. The filled-pixel counts below are rough visual ranges. Transparent spaces inside a silhouette make exact counts hard to judge from the contact sheets.

| Group | Canvas and silhouette | Outline, tones and lighting | Saturation, consistency and vanilla comparison | Representative files |
|---|---|---|---|---|
| Drops and materials | Usually about 40–110 of 256 pixels. Most have 1–3 px margins. Horns and claws use more empty space around a curved silhouette. | Selective dark rim, often 1 px. About 3–6 tones per material. Brighter pixels often sit at the top or upper left. | Saturated accents sit against dark brown, purple or teal shadows. The compact pixel silhouettes resemble vanilla items, with more intense colour in some pieces. | `amber.png`, `coral_rib.png`, `mossy_claw.png`, `obsidian_horn.png`, `raptor_talon.png`, `sculk_toxin.png` |
| Food | The bowl and contents occupy roughly 100–150 pixels, with a small margin. | Dark, mostly 1 px rim around the bowl and ingredients. About 3–5 tones per material. Bright areas sit near upper edges. | Bright red, purple and cyan ingredients contrast with a brown bowl. It reads as a small Minecraft food sprite. | `coral_stew.png` |
| Weapons | Bows and scythes use much of the canvas, often diagonally. Roughly 70–150 pixels; some tips reach close to an edge. | Selective dark outline, usually about 1 px. About 3–6 tones per material. Light edges and bright tips tend toward the upper left, though highlights vary by form. | Strong purple, teal or coral accents. The bow frames and drawing variants keep the same overall shape. The pixel scale is close to vanilla; detail and colour are more elaborate. | `chorus_scythe.png`, `rib_bow.png`, `rib_bow_pulling_0.png`, `rib_bow_pulling_1.png`, `rib_bow_pulling_2.png`, `sculk_bow.png` |
| Armour | Helmets, chestplates and leggings usually fill the central 10–14 px of width. Boots are two separate shapes. Roughly 70–160 pixels for larger pieces. | Dark outer and internal separation, generally 1 px and selective. About 3–6 tones per material. Highlights sit on upper rims and raised central pieces. | Each set repeats its creature’s colours and forms: purple Chorus, cream/teal Coralo, green/brown Lushsaur and Therimoss, red/purple Obsidiceratops, dark teal Sculksaur. The inventory silhouettes follow familiar vanilla armour shapes. | `chorusoatl_chestplate.png`, `coralosaur_helmet.png`, `lushsaur_boots.png`, `obsidiceratops_leggings.png`, `sculksaur_helmet.png`, `therimoss_chestplate.png` |
| Eggs | Usually centred and broad, roughly 90–160 pixels, with about 1–3 px margins. | Dark rim or dark lower edge, often 1 px. About 4–7 tones per shell or surface. Highlights are generally higher on the form. | Eggs repeat their creature’s palette and markings. Their round silhouettes are familiar at Minecraft item scale, with distinct patterns. | `chorusoatl_egg.png`, `lushsaur_egg.png`, `obsidiceratops_egg.png`, `sculkraptor_egg.png`, `therimoss_egg.png` |
| Tools and special equipment | Claws and mace heads use a diagonal or rounded silhouette, roughly 90–150 pixels. | Dark selective rim, about 1 px. About 3–6 tones per material. Bright pixels pick out the metal or raised surface. | The five `theri_claw` sprites keep the green body and change the metal colour for copper, diamond, gold, iron and netherite. Their shapes and tier colours are legible at vanilla item scale. | `lush_mace.png`, `theri_claw_copper.png`, `theri_claw_diamond.png`, `theri_claw_gold.png`, `theri_claw_iron.png`, `theri_claw_netherite.png` |
| Spawn items | Large egg shapes occupy most of the height, usually roughly 110–170 pixels, with a narrow transparent margin. | Dark rim and underside, about 1 px where visible. About 4–7 tones per major material. Bright markings are placed high or near the centre. | Each egg uses creature-specific colours and a more elaborate pattern than a simple two-colour egg. | `chorusoatl_spawn_egg.png`, `coralosaur_spawn_egg.png`, `lushsaur_spawn_egg.png`, `obsidiceratops_spawn_egg.png`, `sculkraptor_spawn_egg.png`, `sculksaur_spawn_egg.png`, `therimoss_spawn_egg.png` |
| Other | The guidebook and lamp occupy much of their canvases. The chain is a narrow vertical shape with wide side margins. | Dark selective rim and 3–6 tones per material. Bright edges define raised parts. | The guidebook uses dark blue, tan and red; the lamp uses dark purple and bright orange. Both remain readable at small size. | `guidebook.png`, `amber_chain.png`, `amber_lamp.png`, `scorching_horn.png` |

Two larger item art files are also shown: `chorus_scythe.png` at **128 × 128**, and `lushsaur_mace.png` at **64 × 32**. They look like texture layouts for model parts, with separated painted regions and transparency. They are not 16 × 16 inventory sprites.

# Status effect icons

All four icons are **18 × 18**. They use hard pixel edges and small clusters of colour.

| File | Visible design and readability |
|---|---|
| `dazed.png` | Green face with dark mouth and eyes. Yellow marks circle above it. The face and yellow marks remain distinct at small size. |
| `fall_negation.png` | Grey-blue bucket with bright blue water and pale droplets. The bucket silhouette and water are distinct; the small droplets are finer details. |
| `hunger_reduction.png` | Brown-orange food shape with pale radiating marks. The central shape is strong; the thin rays carry the effect cue. |
| `tracked.png` | Small dark teal and cyan angled mark. It uses fewer occupied pixels than the other icons and has a less obvious meaning without context. |

# Blocks

These are texture files. A sheet can show a flat tile, a vertical animation strip, or a layout of separate model surfaces. Bright colour is visible, but the pictures cannot establish whether a game renderer makes any part emissive.

| File | Visible texture, tones and pattern | Border, vanilla resemblance and visible stages |
|---|---|---|
| `amber_bricks.png` | Red-orange rectangular bricks. About 5–7 red and orange tones, with mottled interiors and dark mortar. | Dark lines divide the bricks. The repeated brick layout reads as a Minecraft block texture. One appearance. |
| `amber_chain.png` | Dark purple linked chain on transparency. About 3–5 tones. Links repeat vertically. | Dark rim with small lighter edges. Reads as a pixel-art chain. One appearance. |
| `amber_lantern.png` | **32 × 256** vertical strip with repeated dark lantern shapes and bright orange bands. About 5–8 tones. | Separate transparent areas surround the forms. The strip contains repeated frames or regions; their playback is not shown. Bright orange suggests light but does not prove emission. |
| `amber_ore.png` | Dark purple-black stone with scattered red-orange clusters. About 6–9 tones. | No outer border. Patchy ore distribution resembles a vanilla ore tile. Bright clusters look luminous; emission is unknown. One appearance. |
| `burning_totem.png` | **64 × 64** red-orange texture layout for separate surfaces. About 6–9 tones, including dark maroon and bright orange. | Distinct islands on transparency. No complete placed block is shown. One layout. |
| `carved_amber.png` | Red-orange carved face or motif inside a square. About 5–7 tones. | Darker outer and internal lines frame the carving. Reads as a stylised Minecraft block face. One appearance. |
| `chorusoatl_egg.png` | **32 × 32** dark purple and black model texture with bright pink cross-like markings. About 5–7 tones. | Separate rectangular regions on transparency. No crack sequence is visible. |
| `cracked_amber_bricks.png` | Red-orange bricks with darker broken or cracked marks. About 5–7 tones. | Dark mortar and cracks. Matches the brick tile’s scale and palette. A cracked variant is visible alongside `amber_bricks.png`. |
| `echo_totem.png` | **64 × 64** red and orange model texture islands. About 6–9 tones. | Separate surfaces on transparency. No placed model or state change is shown. |
| `fearful_totem.png` | **64 × 64** red-orange model texture islands with darker markings. About 6–9 tones. | Separate surfaces on transparency. No placed model or state change is shown. |
| `lush_totem.png` | **64 × 64** red-orange model texture islands, including square motifs. About 6–9 tones. | Separate surfaces on transparency. No placed model or state change is shown. |
| `lushsaur_egg.png` | **64 × 64** tan and brown surface regions with green vines and purple flowers. About 5–8 tones per material. | Separate regions on transparency. No crack stages are apparent. |
| `obsidiceratops_egg.png` | **32 × 32** dark purple-black model surfaces with bright orange-red cracks or veins. About 6–8 tones. | Separate regions on transparency. The bright lines are part of the shown design; no sequence of crack stages is visible. |
| `polished_amber.png` | Red-orange square with diagonal lighter streaks. About 5–7 tones. | Darker edge and bright upper/left accents. Reads as a polished Minecraft-style block face. One appearance. |
| `raw_amber_block.png` | Dense red, orange and dark purple chunks. About 6–9 tones. | No clear frame. Irregular clustered pattern fills the tile. Reads as a raw-material block; bright areas do not prove emission. One appearance. |
| `sculkraptor_egg.png` | **16 × 16** pale cream, grey and dark teal regions with cyan. About 5–7 tones. | Separate-looking surface regions. No crack sequence is visible. |
| `soaring_totem.png` | **64 × 64** red-orange model texture islands. About 6–9 tones. | Separate surfaces on transparency. No placed model or state change is shown. |
| `therimoss_egg.png` | **32 × 32** brown and olive model surfaces with orange markings. About 5–7 tones. | Separate regions on transparency. No crack sequence is visible. |
| `tidal_totem.png` | **64 × 64** red-orange model texture islands. About 6–9 tones. | Separate surfaces on transparency. No placed model or state change is shown. |
| `tropic_totem.png` | **64 × 64** red-orange model texture islands. About 6–9 tones. | Separate surfaces on transparency. No placed model or state change is shown. |

# Rules a maker can follow

1. Give a grey container a light top/left edge and a dark bottom/right edge, as in `dino.png`.
2. Reverse that light/dark edge inside inventory slots, as in `coralo.png`.
3. Leave a generous empty region around small controls on full-size GUI layers, as in the guidebook `on.png` and `off.png` files.
4. Use a thin white outline to distinguish paired tab appearances, as in the Chorus tab `on.png` and `off.png`.
5. Keep the same white tab symbols while changing the section colour, as in the Chorus, Coralo and Therimoss tab files.
6. Break parchment edges into small irregular steps, as in the plain guidebook `background.png`.
7. Put repeated stitches down the centre seam, as in the guidebook `background.png` files.
8. Let themed decoration cross the paper edge, as in the coral and crystal `background.png` files.
9. Use sepia diagrams for instructions, as in the creature instruction `2.png` files.
10. Repeat the creature palette across its ribbon, item icons and equipment illustrations, as in the Coralo guide pages.
11. Use a small dark rim to keep a bright item distinct, as in `amber.png`.
12. Put a few bright pixels on raised upper surfaces, as in `obsidiceratops_chestplate.png`.
13. Keep armour silhouettes related across a set, as in the four `sculksaur` armour sprites.
14. Keep a tiered tool’s base shape fixed while changing its material colours, as in the `theri_claw` sprites.
15. Use different shell markings to distinguish spawn eggs, as in `coralosaur_spawn_egg.png` and `sculkraptor_spawn_egg.png`.
16. Use dark mortar and uneven internal colour for a brick tile, as in `amber_bricks.png`.
17. Add cracks as dark marks that respect the existing brick grid, as in `cracked_amber_bricks.png`.
18. Separate model texture islands with transparency, as in `burning_totem.png` and `chorusoatl_egg.png`.

# Could not see

- The contact sheets do not show the source folder paths. Repeated file names cannot be uniquely identified by name alone.
- Exact colour counts, exact occupied-pixel counts, and every one-pixel border cannot be verified reliably from these enlarged contact sheets.
- The sheets do not establish whether bright pixels use emissive rendering, or whether a texture emits game light.
- The `on` and `off` pairs show different appearances, but do not identify hover, pressed, selected, or disabled behaviour.
- The lantern strip does not show animation timing or playback order.
- The egg textures do not show a clear sequence of hatching or crack stages.
- Several guidebook labels and small symbols are too small to identify confidently. The sheets also do not show the complete text or interaction of the assembled guidebook.
- Creature body textures were excluded from the supplied pictures.