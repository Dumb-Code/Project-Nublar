"""Make the Sequencer idle models and textures (D474, D483, D518, D539-D540, D551).

Usage, from the repository root:
    python tools/machine-looks/sequencer_looks.py

Inputs:
    common/src/main/resources/assets/projectnublar/textures/block/sequencer.png  (the artist's texture)
    tools/machine-looks/sequencer_lit_map.png                                     (the one map)
    common/src/main/resources/assets/projectnublar/geckolib/models/block/sequencer.geo.json
                                                                (the model: where the tubes are)

Outputs, next to the texture:
    sequencer_glow.png      the powered look: the map's pixels in their real colour, the tube
                            liquid deeper and the monitor brighter (D551), all else transparent
    sequencer_dark.png      the no-power look: the housing a little darker, the map's pixels off
    sequencer_lights_off.png  the powered housing with every light of the map off (D518)
    sequencer_dye_mask.png  the parts that take a dye: each pixel of the blue paint as a light grey
                            that keeps its shading, all else transparent

The map is 128 x 128. An opaque pixel is a light: the monitor face, the control marks on the
computer, the rack indicators, the four indicator cubes, the cyan strip lamp and the tube liquid
(the selection of the 2026-11-30 trial, jobs B and G). White marks a lamp or fluid pixel. Cyan
(0, 255, 255) marks the glass of both screens. Painted trim, the PN lettering, the blue casing stripe and
the yellow labels are not in the map (style guide 12).

The lead's pick D551 (candidate B and the monitor 30 % brighter, on the F1.4b look page of
tools/concept-render/f14b_look_candidates.py) changes two parts of the glow only. Each lit pixel on a
face of a test tube (the model's TUBE_SIZE cubes) glows in the brightest colour of the tube faces
that is darker than its own, less the red cap, so the liquid is one step deeper in the tube's own
colours. The monitor face glows at MONITOR_GAIN, cut at 255 per channel, halves to even as on the
look page. The three meters show their empty tracks before this gain (D518).

The full no-power step of a housing pixel goes to a darker colour of the texture itself (BODY).
The dark texture takes only NO_POWER_STEP of that step (D540: the darkening falls by 70 %), so the
housing keeps about 93 % of its brightness. Lamps take their full unlit colour; both screens go
black (D518).

The dye mask takes the artist's blue paint (D539): every opaque pixel whose hue is in PAINT_HUE and
whose saturation is at least PAINT_MIN_SATURATION, less the lights of the map (a lamp or a screen
is not paint) and less the "PN" logo (LOGO). The paint blues of the texture have a saturation of
0.73 to 0.79, and every grey, vent, frame and screen frame is at most 0.33, so the limit sits in
the gap between them. The hazard stripes are yellow and black, so no hue limit takes them. The
game multiplies the mask by the dye colour, as a sheep's white wool, so the mask is light: the
brightest paint pixel becomes white, and each other paint pixel is as much darker as it is in the
texture. So the dyed part keeps the shading steps of the artist's paint, and its range (about 209
to 255) is near the range of vanilla's sheep wool (212 to 255).
"""

import json
import sys
from colorsys import rgb_to_hsv

from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
BLOCK = ROOT / "common/src/main/resources/assets/projectnublar/textures/block"
MAP = Path(__file__).resolve().parent / "sequencer_lit_map.png"
GEO = BLOCK.parents[1] / "geckolib/models/block/sequencer.geo.json"

BODY = 0.78     # the full no-power step: the housing times its source colour, before D540
NO_POWER_STEP = 0.3  # D540: the housing takes 30 % of the full step to its dark colour
LAMP_OFF = 0.28  # guess: an unlit lamp, times the brightest channel of its lit colour
SCREEN = (0, 255, 255)
MONITOR_FACE = (78, 79, 13, 8)  # D551, D518: only this screen gets gain (left, top, width, height)
SMALL_SCREEN = (33, 55, 7, 3)  # D518 mock-up: PX, PY, PW, PH
SEQUENCING_METER_X = SMALL_SCREEN[0] + 4  # mock-up's sequencing meter at PX + 4
SYNTHESIS_METER_X = SMALL_SCREEN[0] + 6  # mock-up's synthesis meter at PX + 6
GREEN_BAR_LENGTH = 4  # mock-up's MONITOR_TRACK[:4]: the artist's bar is green there
TRACK = (0x66, 0x76, 0x85)     # TRACK and HIGH of the D518 mock-up's empty meters
STOP_MARK = (0x47, 0xC2, 0x34)
TUBE_SIZE = [1, 4, 1]   # the 16 test tubes are the model's 1 x 4 x 1 cubes
MONITOR_GAIN = 1.3      # D551: the monitor face 30 % brighter in the glow

# The blue paint (D539). Guess G7 of the F1.4b plan, set from the texture's palette.
PAINT_HUE = (190, 230)       # degrees: the paint blues are 199 to 215
PAINT_MIN_SATURATION = 0.5   # the paint blues are 0.73 to 0.79; greys and frames at most 0.33
# Inclusive texture coordinates (left, top, right, bottom) of the "PN" logo, in the paint's blue.
LOGO = (23, 29, 38, 38)

# The two darkest casing blues snap to one swatch at BODY. The darker one takes the dark slate
# between the rack indicators, so the casing inset keeps its edge (trial job B).
DEEP_BLUE_AT = (21, 52)
INSET_SLATE_AT = (58, 93)


def luma(rgb):
    """Rec. 601 brightness of one colour or of an array of colours."""
    rgb = np.asarray(rgb, dtype=float)
    return rgb[..., 0] * 0.299 + rgb[..., 1] * 0.587 + rgb[..., 2] * 0.114


def nearest(palette, target):
    """The palette colour closest to the target, with colour cast weighed three times.

    The cast term keeps a shadow on blue paint blue and keeps a grey from going warm.
    """
    delta = palette - target
    cast = delta - delta.mean(axis=1, keepdims=True)
    return palette[np.argmin((delta ** 2 + 3 * cast ** 2).sum(axis=1))]


def below(palette, limit):
    """The brightest palette colour that is darker than the limit colour."""
    darker = palette[luma(palette) < luma(limit)]
    if len(darker) == 0:
        raise SystemExit(f"no palette colour is darker than {tuple(limit)}")
    return darker[np.argmax(luma(darker))]


def housing(palette, colour):
    """The housing colour with no power: the darker palette colour nearest colour * BODY.

    Only darker colours compete, so every housing pixel gets darker; the darkest colour of the
    texture stays as it is. The red chip tabs have no darker red, so they take a dark grey,
    as in trial job B.
    """
    darker = palette[luma(palette) < luma(colour)]
    return nearest(darker, colour * BODY) if len(darker) else colour


def unlit(palette, colour, target):
    """The palette colour nearest the target, kept darker than the lit colour."""
    choice = nearest(palette, target)
    return choice if luma(choice) < luma(colour) else below(palette, colour)


def make(texture, lit_map, geo):
    rgb = texture[:, :, :3].astype(int)
    alpha = texture[:, :, 3]
    opaque = alpha > 0
    lights = lit_map[:, :, 3] > 0
    screen = lights & np.all(lit_map[:, :, :3] == SCREEN, axis=2)
    if not np.all(opaque[lights]):
        raise SystemExit("the map marks a transparent pixel of the texture")

    palette = np.unique(rgb[alpha == 255], axis=0).astype(float)
    # Low-saturation colours of the texture: the off state of lamp caps.
    neutral = palette[(np.ptp(palette, axis=1) <= 25)
                      & (palette[:, 0] <= palette[:, 1])
                      & (palette[:, 1] <= palette[:, 2])
                      & (palette[:, 0] >= 0.56 * palette[:, 2])]

    dark = texture.copy()
    dest = dark[:, :, :3]
    for colour in np.unique(rgb[opaque], axis=0):
        area = np.all(rgb == colour, axis=2) & opaque
        dest[area & ~lights] = housing(palette, colour)
        lamp = area & lights & ~screen
        if lamp.any():
            dest[lamp] = unlit(neutral, colour, colour.max() * LAMP_OFF)

    deep_blue = rgb[DEEP_BLUE_AT[1], DEEP_BLUE_AT[0]]
    if not deep_blue[2] > deep_blue[0] + 100:
        raise SystemExit("the casing blue moved; check DEEP_BLUE_AT")
    dest[np.all(rgb == deep_blue, axis=2) & ~lights] = rgb[INSET_SLATE_AT[1], INSET_SLATE_AT[0]]

    # D540: the housing goes only NO_POWER_STEP of the way to its full dark colour. Halves round
    # up, as Java's Math.round does, so the unit test can check each pixel.
    housing_area = opaque & ~lights
    full = dest[housing_area].astype(float)
    dest[housing_area] = np.floor(rgb[housing_area] + NO_POWER_STEP * (full - rgb[housing_area])
                                  + 0.5).astype(np.uint8)

    dest[screen] = 0  # D518: both screens are black glass without power.

    return glow_mask(texture, lit_map, tube_faces(geo)), dark


def tube_faces(geo):
    """The texture pixels on a face of a test tube: every face of every TUBE_SIZE cube."""
    faces = np.zeros((128, 128), dtype=bool)
    for bone in geo["minecraft:geometry"][0]["bones"]:
        for cube in bone.get("cubes", []):
            if cube["size"] != TUBE_SIZE:
                continue
            for face in cube["uv"].values():
                (u, v), (width, height) = face["uv"], face["uv_size"]
                faces[min(v, v + height):max(v, v + height), min(u, u + width):max(u, u + width)] = True
    return faces


def glow_mask(texture, lit_map, tubes):
    """The glow: the texture on the map, the tube liquid one step deeper, the monitor brighter."""
    rgb = texture[:, :, :3].astype(float)
    lights = lit_map[:, :, 3] > 0
    screen = lights & np.all(lit_map[:, :, :3] == SCREEN, axis=2)
    glow = np.zeros_like(texture)
    glow[lights] = texture[lights]

    # The tube's own colours: those of the tube faces, less the red cap.
    palette = np.unique(rgb[tubes & (texture[:, :, 3] > 0)], axis=0)
    palette = palette[palette[:, 2] >= palette[:, 0]]
    for y, x in zip(*np.nonzero(lights & tubes)):
        glow[y, x, :3] = below(palette, rgb[y, x])

    # The mock-up keeps the painted monitor track between the four fill pixels and the stop.
    x, y, width, height = MONITOR_FACE
    bar_y = y + height - 1
    glow[bar_y, x:x + GREEN_BAR_LENGTH, :3] = TRACK
    glow[bar_y, x + width - 1, :3] = STOP_MARK
    _, panel_y, _, panel_height = SMALL_SCREEN
    glow[panel_y:panel_y + panel_height, (SEQUENCING_METER_X, SYNTHESIS_METER_X), :3] = TRACK

    inside_monitor = np.zeros_like(screen)
    inside_monitor[y:y + height, x:x + width] = True
    monitor = screen & inside_monitor
    glow[monitor, :3] = np.minimum(255, np.round(glow[monitor, :3] * MONITOR_GAIN))
    return glow


def is_paint(colour):
    """True when the colour is the blue paint: hue in PAINT_HUE, saturation at least the limit."""
    hue, saturation, _ = rgb_to_hsv(*(channel / 255 for channel in colour))
    return saturation >= PAINT_MIN_SATURATION and PAINT_HUE[0] <= hue * 360 <= PAINT_HUE[1]


def dye_mask(texture, lit_map):
    """The dye mask: each blue paint pixel that is not a light or the logo as a grey, all else
    transparent.

    The grey is 255 less the pixel's brightness gap to the brightest paint pixel, so the steps
    between the paint shades stay as the artist drew them.
    """
    rgb = texture[:, :, :3].astype(int)
    paint = np.zeros(rgb.shape[:2], dtype=bool)
    for colour in np.unique(rgb[texture[:, :, 3] > 0], axis=0):
        if is_paint(colour):
            paint |= np.all(rgb == colour, axis=2)
    left, top, right, bottom = LOGO
    paint[top:bottom + 1, left:right + 1] = False
    paint &= (texture[:, :, 3] > 0) & (lit_map[:, :, 3] == 0)
    if not paint.any():
        raise SystemExit("the texture has no blue paint")
    brightness = luma(rgb)
    grey = np.rint(255 - (brightness[paint].max() - brightness[paint])).astype(np.uint8)
    mask = np.zeros_like(texture)
    mask[paint, 0] = grey
    mask[paint, 1] = grey
    mask[paint, 2] = grey
    mask[paint, 3] = 255
    return mask


def split_roof_top(elements, parts):
    """Keep all top pixels inside the blue 16 x 16 area through mip 4."""
    # The original top runs from row 67 at the door to row 46 at the back.
    # Rows 67..64 match 48..51. Rows 47..46 match the side band turned by 90 degrees.
    # Outside rows 48..63, the larger mip levels mix grey into the blue.
    del parts["mainBody 2"]["up"]
    band = {"uv": [2, 6, 2.25, 8], "texture": "#texture", "rotation": 90}
    parts["Door 0"]["up"] = band
    tops = []
    for name, start, end, face in (
            ("front", 6, 10, {"uv": [4, 6, 2, 6.5], "texture": "#texture"}),
            ("middle", 10, 26, {"uv": [4, 8, 2, 6], "texture": "#texture"}),
            ("back", 26, 28, band)):
        tops.append({"name": "mainBody 2 top " + name, "from": [-16, 27, start],
                     "to": [0, 27, end], "faces": {"up": face}})
    after = next(i + 1 for i, part in enumerate(elements) if part["name"] == "mainBody 2")
    elements[after:after] = tops


def idle_models():
    """Build the plain shell and powered glow. The renderer draws all painted machines."""
    sys.path.insert(0, str(ROOT / "tools/dcm2bb"))
    try:
        import geo2blockmodel as block
    finally:
        sys.path.pop(0)

    texture = "projectnublar:block/sequencer"
    glow = (BLOCK / "sequencer_glow.png", texture + "_glow")
    for suffix, dark in (("", ""), ("_unlit", "_dark")):
        model, _, _, _ = block.convert(GEO, texture + dark, None if dark else glow, None,
                                        "minecraft:block/block")
        parts = {element["name"]: element["faces"] for element in model["elements"]}
        # The door is shut. The roof front lies inside the door, and the wall tops
        # lie inside the roof. Their dark edges can show through at a grazing angle.
        del parts["mainBody 2"]["north"]
        for wall in ("mainBody 0", "mainBody 1", "mainBody 4"):
            del parts[wall]["up"]
        split_roof_top(model["elements"], parts)
        output = BLOCK.parents[1] / f"models/block/sequencer_idle{suffix}.json"
        output.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n")


def main():
    with Image.open(BLOCK / "sequencer.png") as png:
        texture = np.array(png.convert("RGBA"))
    with Image.open(MAP) as png:
        lit_map = np.array(png.convert("RGBA"))
    if texture.shape != lit_map.shape:
        raise SystemExit(f"map {lit_map.shape} does not match texture {texture.shape}")

    geo = json.loads(GEO.read_text(encoding="utf-8"))
    glow, dark = make(texture, lit_map, geo)
    lights_off = texture.copy()
    lights = lit_map[:, :, 3] > 0
    lights_off[lights] = dark[lights]
    dye = dye_mask(texture, lit_map)
    Image.fromarray(glow).save(BLOCK / "sequencer_glow.png")
    Image.fromarray(dark).save(BLOCK / "sequencer_dark.png")
    Image.fromarray(lights_off).save(BLOCK / "sequencer_lights_off.png")
    Image.fromarray(dye).save(BLOCK / "sequencer_dye_mask.png")
    idle_models()
    print(f"{int((lit_map[:, :, 3] > 0).sum())} light pixels, "
          f"{int((dye[:, :, 3] > 0).sum())} dye pixels; "
          f"BODY {BODY} times NO_POWER_STEP {NO_POWER_STEP}; LAMP_OFF {LAMP_OFF}, PAINT_HUE "
          f"{PAINT_HUE} and PAINT_MIN_SATURATION {PAINT_MIN_SATURATION} are guesses; "
          f"MONITOR_GAIN {MONITOR_GAIN} (D551)")


if __name__ == "__main__":
    main()
