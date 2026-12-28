"""Builds the sprites of the driver's gauge (F1.15 V14b) from the drawing code of the approved page.

Usage, from the repo root:
    python tools/gui-sprites/make_vehicle_hud_sprites.py            writes the sprites
    python tools/gui-sprites/make_vehicle_hud_sprites.py --check    compares them with the page

The script draws no pixel itself. It loads docs/mockups/f1.15/vehicle-hud/src/draw.js in a headless
Chrome, calls its functions with each state and saves each layer as a PNG in
common/src/main/resources/assets/projectnublar/textures/gui/sprites/vehicle_hud/. GaugeLayout.java
knows the size and the place of each one: the script prints them.

--check reads the PNG files, puts the layers together again in the order of the page, with the texts
of the page, and fails when one pixel differs from what cluster() of the page draws. It does so for
every state of the page, by day and at night, in both sizes, and for every frame of every needle.
The rev needle of the truck has 29 places, so the page draws it at the nearest of them.

Needs Pillow, the game's client jar in the Gradle cache (for its font) and Playwright with Chrome:
the Python package, as the page's build.py, or the global package of Node.
"""
import argparse
import base64
import io
import json
import subprocess
import sys
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
PAGE = ROOT / "docs/mockups/f1.15/vehicle-hud/src/draw.js"
OUT = ROOT / "common/src/main/resources/assets/projectnublar/textures/gui/sprites/vehicle_hud"
JAR = Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"
FONT = "assets/minecraft/textures/font/ascii.png"
# The page starts itself with this line; it needs the elements of the page then.
START = "\nstart();"

# Shared by both modes. While `ink` is off, a call of the page draws nothing; every pixel of the
# page goes through box().
LAYERS = """
const real = {type, pointer, band, badge, gearWindow, glyphLamp, scaleMark, tick, sector, box, revs};
const nothing = () => {};
let ink = 'on';
box = (c, x, y, w, h, col) => {
  if (ink === 'on') real.box(c, x, y, w, h, col);
  if (ink === 'erase') c.clearRect(round(x), round(y), w, h);
};
const inked = (mode, draw) => (...a) => {
  const before = ink; ink = mode;
  const result = draw(...a);
  ink = before;
  return result;
};
const restore = () => {
  ({type, pointer, band, badge, gearWindow, glyphLamp, scaleMark, tick, sector, revs} = real);
  ink = 'on';
};
const gauges = [['jeep', 0, false], ['truck', 1, false],
                ['jeep_narrow', 0, true], ['truck_narrow', 1, true]];
const sizeOf = (v, small) => small ? [60, 60] : v ? [85, 72] : [80, 80];
const paintDial = (c, v, small, s, speed = 0) => {
  const d = readings(v, speed, s);
  return small ? mini(c, v, d, s) : v ? truck(c, d, s) : jeep(c, d, s);
};
const LAMPS = [
  ['jeep_lamp_lights', 0, 'lights', 1], ['jeep_lamp_handbrake', 0, 'brake', 1],
  ['jeep_lamp_drift_small', 0, 'drift', 1], ['jeep_lamp_drift_full', 0, 'drift', 2],
  ['jeep_lamp_winch_hooked', 0, 'winch', 1], ['jeep_lamp_winch_pulls', 0, 'winch', 2],
  ['truck_lamp_lights', 1, 'lights', 1], ['truck_lamp_handbrake', 1, 'brake', 1],
  ['truck_lamp_drift_small', 1, 'drift', 1], ['truck_lamp_drift_full', 1, 'drift', 2]];
// Name, columns, frames, and the call of pointer() for a share of the scale: length, angle, looks.
const NEEDLES = [
  ['jeep_needle', 12, 141, 28, f => -120 + 240 * f, false, false],
  ['truck_needle', 12, 101, 23, f => -135 + 210 * f, true, false],
  ['jeep_narrow_needle', 12, 141, 16, f => -120 + 240 * f, false, false],
  ['truck_narrow_needle', 12, 101, 16, f => -135 + 210 * f, true, false],
  ['truck_rev_needle', 6, 29, 7, f => -98 + 196 * f, true, true]];
"""

MAKE = """
const files = [];
const note = (name, a, more = {}) =>
  files.push({name, width: a.width, height: a.height, ...more,
              png: a.toDataURL('image/png').split(',')[1]});
const inkBox = canvases => {
  let [x0, y0, x1, y1] = [1e9, 1e9, 0, 0];
  for (const a of canvases) {
    const px = a.getContext('2d').getImageData(0, 0, a.width, a.height).data;
    for (let i = 0; i < px.length; i += 4) if (px[i + 3]) {
      const x = i / 4 % a.width, y = Math.floor(i / 4 / a.width);
      x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1);
    }
  }
  return [x0, y0, x1 - x0, y1 - y0];
};
const cut = (a, [x, y, w, h]) => {
  const b = canvas(w, h); ctx(b).drawImage(a, x, y, w, h, 0, 0, w, h); return b;
};

for (const [name, v, small] of gauges) {
  // What never moves. The lamps of the truck are off, and those of the Jeep are not there.
  for (const lights of [false, true]) {
    type = pointer = band = badge = nothing;
    revs = () => 0;
    glyphLamp = (c, k, x, y, s, inFrame) => inFrame && real.glyphLamp(c, k, x, y, {}, true);
    const a = canvas(...sizeOf(v, small));
    paintDial(ctx(a), v, small, {lights});
    note(name + (lights ? '_face_lit' : '_face'), a);
    restore();
  }
  // The page draws the marks of the truck over its band, so they are left out of the band.
  const bands = [{}, {boost: true}].map(s => {
    ink = 'off';
    type = pointer = badge = glyphLamp = gearWindow = nothing;
    band = inked('on', real.band);
    scaleMark = inked('erase', real.scaleMark);
    const a = canvas(...sizeOf(v, small));
    paintDial(ctx(a), v, small, s);
    restore();
    return a;
  });
  const place = inkBox(bands);
  bands.forEach((a, i) =>
    note(name + (i ? '_band_bright' : '_band'), cut(a, place), {x: place[0], y: place[1]}));
}

for (const [name, columns, count, length, angle, isTruck, small] of NEEDLES) {
  const frames = [];
  for (let i = 0; i < count; i++) {
    const a = canvas(96, 96), c = ctx(a);
    pointer(c, 48, 48, length, angle(i / (count - 1)), isTruck, small);
    // The gear window of the truck lies over the rev needle.
    if (name === 'truck_rev_needle') c.clearRect(48 - 6, 48 + 3, 12, 11);
    frames.push(a);
  }
  const [x, y, w, h] = inkBox(frames);
  const half = Math.max(48 - x, 48 - y, x + w - 48, y + h - 48);
  const sheetOf = canvas(columns * 2 * half, Math.ceil(count / columns) * 2 * half);
  frames.forEach((a, i) => ctx(sheetOf).drawImage(
    a, 48 - half, 48 - half, 2 * half, 2 * half,
    i % columns * 2 * half, Math.floor(i / columns) * 2 * half, 2 * half, 2 * half));
  note(name, sheetOf, {frame: 2 * half, frames: count});
}

const ticks = [];
for (let n = 0; n <= 18; n++) {
  ink = 'off';
  type = pointer = band = badge = nothing;
  revs = () => n / 18;
  tick = inked('on', real.tick);
  sector = (c, x, y, r, t, ...a) => r === 40 && t === 5 && inked('on', real.sector)(c, x, y, r, t, ...a);
  const a = canvas(80, 80);
  paintDial(ctx(a), 0, false, {});
  restore();
  ticks.push(a);
}
const rim = inkBox(ticks), column = canvas(rim[2], rim[3] * ticks.length);
ticks.forEach((a, i) => ctx(column).drawImage(cut(a, rim), 0, i * rim[3]));
note('jeep_revs', column, {x: rim[0], y: rim[1], frame: rim[3], frames: ticks.length});

type = nothing;
for (const [suffix, col] of [['', paper], ['_lit', gold]]) for (const r of [9, 10, 11]) {
  const a = canvas(2 * r, 2 * r);
  badge(ctx(a), r, r, {gear: ''}, {pop: r - 9}, col);
  note('jeep_ring_' + r + suffix, a);
}
for (const [suffix, col] of [['', paper], ['_lit', mint]]) {
  const a = canvas(12, 11);
  gearWindow(ctx(a), 6, 5, {gear: ''}, {pop: 1}, col);
  note('truck_gear_pop' + suffix, a);
}
restore();

for (const [name, v, k, level] of LAMPS) {
  const r = v ? 5 : 7, a = canvas(2 * r, 2 * r);
  glyphLamp(ctx(a), k, r, r, {[k]: level}, !!v);
  note(name, a);
}

const plain = canvas(1, 13);
box(ctx(plain), 0, 0, 1, 13, carbon);
note('strip', plain);
const signs = canvas(124, 120), over = ctx(signs);
over.translate(44, 40);
jeep = () => 0; type = nothing;
box = (c, x, y, w, h, col) => h !== 13 && real.box(c, x, y, w, h, col);
cluster(over, 0, readings(0, 0, {water: true}), false, {water: true});
note('warning', cut(signs, inkBox([signs])));
return files;
"""

CHECK = """
const image = {};
for (const [name, url] of Object.entries(sprites)) {
  const im = new Image(); im.src = url; await im.decode(); image[name] = im;
}
const {places, frames} = known;
const frameOf = (c, name, columns, i, x, y) => {
  const n = frames[name];
  c.drawImage(image[name], i % columns * n, Math.floor(i / columns) * n, n, n, x, y, n, n);
};
function rebuilt(c, name, v, small, s, speed) {
  const suffix = s.lights ? '_lit' : '';
  ink = 'off';
  type = inked('on', real.type);
  band = (c, x, y, r, isTruck, s) => {
    const file = name + (s.boost || s.drift === 2 ? '_band_bright' : '_band');
    c.drawImage(image[file], ...places[file]);
  };
  pointer = (c, x, y, r, angle, isTruck, isSmall) => {
    const file = r === 7 ? 'truck_rev_needle' : name + '_needle';
    const [, columns, count, , angleOf] = NEEDLES.find(needle => needle[0] === file);
    const from = angleOf(0), i = round((angle - from) / (angleOf(1) - from) * (count - 1));
    frameOf(c, file, columns, i, x - frames[file] / 2, y - frames[file] / 2);
  };
  badge = (c, x, y, d, s, col) => {
    const r = 9 + Math.min(small ? 1 : 2, s.pop || 0);
    c.drawImage(image['jeep_ring_' + r + suffix], x - r, y - r);
    type(c, d.gear, x, y - 4, paper, 1, true, 'center', false);
  };
  gearWindow = (c, x, y, d, s, lit) => {
    if (s.pop) c.drawImage(image['truck_gear_pop' + suffix], x - 6, y - 5);
    type(c, d.gear, x, y - 3, lit, 1, true, 'center', false);
  };
  glyphLamp = (c, k, x, y, s, isTruck) => {
    const lamp = LAMPS.find(l => l[1] === Number(isTruck) && l[2] === k && l[3] === Number(s[k] || 0));
    const r = isTruck ? 5 : 7;
    if (lamp) c.drawImage(image[lamp[0]], x - r, y - r);
  };
  let first = true;
  tick = (c, x) => {
    if (!v && first) {
      const [X, Y] = places.jeep_revs, h = frames.jeep_revs, w = image.jeep_revs.width;
      c.drawImage(image.jeep_revs, 0, h * round(18 * revs(readings(0, speed, s), s)), w, h, X, Y, w, h);
    }
    first = false;
  };
  const muted = box;
  let warned = false;
  box = (c, x, y, w, h, col) => {
    if (h === 13 && col === carbon) c.drawImage(image.strip, x, y, w, h);
    else if (col === fault && ink === 'off') {
      if (!warned) c.drawImage(image.warning, x - 4, y);
      warned = true;
    } else muted(c, x, y, w, h, col);
  };
  c.drawImage(image[name + '_face' + suffix], 0, 0);
  cluster(c, v, readings(v, speed, s), small, s);
  box = muted;
  restore();
}
let compared = 0;
const faults = [];
function compare(what, [name, v, small], s, speed) {
  const w = sizeOf(v, small)[0];
  // The scenes of the page leave the burnout out, and revs() is no number then: with the handbrake
  // on, its rev needle is not there. The page itself starts with false.
  const state = {gas: true, burnout: false, ...s};
  state.tach = round(28 * revs(readings(v, speed, state), state)) / 28;
  const pixels = [false, true].map(isRebuilt => {
    const a = canvas(124, 120), c = ctx(a);
    c.translate(124 - w, 40);
    if (isRebuilt) rebuilt(c, name, v, small, state, speed);
    else cluster(c, v, readings(v, speed, state), small, state);
    return c.getImageData(0, 0, 124, 120).data;
  });
  let different = 0;
  for (let i = 0; i < pixels[0].length; i += 4)
    if ([0, 1, 2, 3].some(j => pixels[0][i + j] !== pixels[1][i + j])) different++;
  compared++;
  if (different) faults.push(name + ', ' + what + ': ' + different + ' pixels');
}
for (const gauge of gauges) {
  const v = gauge[1], most = topSpeed[v] * 1.25, steps = most * 4;
  for (const lights of [false, true]) {
    for (const [id, , scene] of scenes) {
      if (v && id === 'winch') continue;
      const speed = scene.speed ?? (scene.boost ? [31, 23][v] : 14);
      compare(id + (lights ? ' at night' : ''), gauge, {...scene, lights}, speed);
    }
    compare('every lamp', gauge, {brake: true, drift: 1, winch: v ? 0 : 1, length: 12, lights}, 7);
    for (const pop of [1, 2]) compare('pop ' + pop, gauge, {pop, lights}, 0);
    for (let n = 0; n <= most; n++) compare('speed ' + n, gauge, {lights, boost: n > topSpeed[v]}, n);
  }
  for (let i = 0; i <= steps; i++) compare('needle frame ' + i, gauge, {hand: i / steps}, 14);
}
for (let i = 0; i <= 28; i++) {
  // compare() asks revs() for the place of the rev needle.
  real.revs = () => i / 28; revs = real.revs;
  compare('rev needle frame ' + i, gauges[1], {}, 14);
}
return {compared, faults};
"""

NODE = """
const {execSync} = require('child_process');
const root = execSync('npm root -g').toString().trim();
const {chromium} = require(root + '/playwright');
let input = '';
process.stdin.on('data', part => input += part).on('end', async () => {
  const {page: code, call, values} = JSON.parse(input);
  const browser = await chromium.launch({headless: true});
  try {
    const page = await browser.newPage({offline: true});
    await page.setContent('<dialog></dialog>');
    await page.addScriptTag({content: code});
    process.stdout.write(JSON.stringify(await page.evaluate(
      '(' + call + ')(' + JSON.stringify(values) + ')')));
  } finally { await browser.close(); }
});
"""


def url(data):
    return "data:image/png;base64," + base64.b64encode(data).decode()


def in_browser(body, values):
    """Runs a piece of JavaScript beside the page's drawing code and returns its result."""
    code = PAGE.read_text(encoding="utf-8-sig").rstrip()
    if not code.endswith(START.strip()):
        sys.exit("draw.js no longer ends with start()")
    code = code[:-len(START.strip())]
    with zipfile.ZipFile(JAR) as jar:
        values = {**values, "font": url(jar.read(FONT))}
    call = ("async ({font: ascii, sprites, known}) => {\n"
            "const im = new Image(); im.src = ascii; await im.decode(); art.ascii = im; font();\n"
            + LAYERS + body + "}")
    try:
        from playwright.sync_api import sync_playwright
    except ImportError:
        done = subprocess.run(["node", "-e", NODE], stdout=subprocess.PIPE, check=True,
                              input=json.dumps({"page": code, "call": call,
                                                "values": values}).encode())
        return json.loads(done.stdout)
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(channel="chrome", headless=True)
        page = browser.new_page(offline=True)
        page.set_content("<dialog></dialog>")
        page.add_script_tag(content=code)
        result = page.evaluate(call, values)
        browser.close()
        return result


def make():
    """Returns the layers of the page, each with its size, its place and its frames."""
    return in_browser(MAKE, {"sprites": {}, "known": {}})


def write(layers):
    OUT.mkdir(parents=True, exist_ok=True)
    total = 0
    for layer in layers:
        path = OUT / (layer["name"] + ".png")
        with Image.open(io.BytesIO(base64.b64decode(layer["png"]))) as image:
            image.save(path, optimize=True)
        size = path.stat().st_size
        total += size
        place = " at (%d, %d)" % (layer["x"], layer["y"]) if "x" in layer else ""
        frames = " %d frames of %d" % (layer["frames"], layer["frame"]) if "frames" in layer else ""
        print("%-24s %4d x %-4d %6d bytes%s%s"
              % (layer["name"], layer["width"], layer["height"], size, place, frames))
    print("%d files, %d bytes" % (len(layers), total))


def check(layers):
    names = [layer["name"] for layer in layers]
    files = sorted(path.stem for path in OUT.glob("*.png"))
    if files != sorted(names):
        sys.exit("The files are not those of the page: %s" % sorted(set(files) ^ set(names)))
    known = {"places": {layer["name"]: [layer["x"], layer["y"]] for layer in layers if "x" in layer},
             "frames": {layer["name"]: layer["frame"] for layer in layers if "frame" in layer}}
    sprites = {name: url((OUT / (name + ".png")).read_bytes()) for name in names}
    result = in_browser(CHECK, {"sprites": sprites, "known": known})
    if result["faults"]:
        sys.exit("\n".join(result["faults"]))
    print("%d pictures of the gauge are the page's, pixel by pixel" % result["compared"])


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--check", action="store_true", help="compare the files with the page")
    if parser.parse_args().check:
        check(make())
    else:
        write(make())


if __name__ == "__main__":
    main()
