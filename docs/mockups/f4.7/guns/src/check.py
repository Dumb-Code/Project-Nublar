"""Checks the built ../index.html in headless Chromium. Run after build.py: python3 -I check.py [--no-shots]

The expected values come from the spec's own tables, read here. check.js drives the page through Playwright for Node
and compares. The bot in the page fires the real guns through the same tick loop that a player uses.
"""
import json, re, runpy, subprocess, sys, tempfile
from pathlib import Path

src = Path(__file__).resolve().parent
page = src.parent/'index.html'
no_shots, sys.argv[1:] = '--no-shots' in sys.argv, []  # build.py reads the arguments too
baked = runpy.run_path(str(src/'build.py'))
text = re.sub(r'\[([^\]]+)\]\[[^\]]+\]', r'\1', baked['spec_file'].read_text(encoding='utf8'))


def table(start):
    rows, lines = [], text[text.index(start):].split('\n')[1:]
    while not lines[0].startswith('|'):
        lines.pop(0)
    for line in lines:
        if not line.startswith('|'):
            break
        rows.append([c.strip().replace('*', '') for c in line.strip().strip('|').split('|')])
    return rows


def num(s):
    return [float(x) for x in re.findall(r'\d+(?:\.\d+)?', s.replace(',', ''))]


IDS = {'DAN-Inject JM (F4.5)': 'dan', 'DAN-Inject': 'dan', 'Lindstradt': 'lind', 'CODA net gun': 'net', 'InGen ACU taser rifle': 'taser', 'Taser rifle': 'taser',
       'Park staff electric rod': 'rod', '25 mm flare gun': 'flare', 'Flare gun': 'flare', 'SPAS-12': 'spas', 'SPAS-12 pump / semi': 'spas', 'UTS-15': 'uts', 'M16A2': 'm16',
       'SG 552': 'sg', 'Marlin 1895SBL': 'marlin', 'Marlin': 'marlin', 'LAR Grizzly Big Boar': 'boar', 'Big Boar': 'boar', 'DRD Paratus': 'paratus', 'Paratus': 'paratus',
       'GE M134': 'm134', 'M134': 'm134', 'Saab Bofors AT4': 'at4', 'AT4': 'at4', 'Net gun': 'net'}
expect = {'magazine': {}, 'heard': {}, 'reload': {}, 'tube': {}, 'gap': {}, 'kill': {}, 'dinoKill': {}, 'handling': {}, 'sleep': {}}
for r in table('- Film facts marked ~ come from search summaries only.')[2:]:
    expect['magazine'][IDS[r[1]]], expect['heard'][IDS[r[1]]] = num(r[3])[0], num(r[5])[0]
for r in table('**PROPOSED** (seconds; "counts"')[2:]:
    if r[0] in IDS:
        left = num(r[1])
        expect['reload'][IDS[r[0]]] = {'left': left if len(left) == 2 else None, 'empty': num(r[2]) if 'same' not in r[2] else left}
    elif r[0] == 'DAN-Inject, one dart':
        expect['reload']['dan'] = {'left': None, 'empty': num(r[2])}
    elif r[0] == 'DAN-Inject, double':
        expect['reload']['danTwo'] = {'empty': num(r[2])}
    elif r[0] == '40 mm launcher':
        expect['reload']['gl'] = {'empty': num(r[2])}
for r in table('| 40 mm launcher |')[2:]:
    expect['tube'][IDS[r[0]]] = [num(r[1])[0], *num(r[2]), num(r[3])[0]]
kills = {'SG 552': ['sg'], 'M16A2': ['m16', 'burst'], 'M134': ['m134'], 'Paratus': ['paratus'], 'Marlin': ['marlin'], 'Big Boar': ['boar'], 'SPAS-12 pump': ['spas', 'pump'],
         'SPAS-12 semi': ['spas', 'semi'], 'UTS-15': ['uts', 'left'], '40 mm explosive': ['m16', 'he'], '40 mm buckshot': ['m16', 'buck'], 'AT4': ['at4']}
players = table('**Players: hits / seconds to kill** (')
for r in players[2:]:
    name = re.sub(r' \([\d.].*\)|, direct.*', '', r[0]).strip()
    if name in kills:
        expect['kill'][name] = kills[name], {h: c for h, c in zip(players[0][1:], r[1:])}
dinos = table('**Dinosaurs: hits / seconds to kill a healthy adult**')
for r in dinos[2:]:
    if r[0] in kills:
        expect['dinoKill'][r[0]] = kills[r[0]], r[2:]
for r in table('**PROPOSED.** Spread is the angle')[2:]:
    if r[0] in IDS:
        expect['handling'][IDS[r[0]]] = {'kick': num(r[1])[:2], 'settle': num(r[2]), 'hip': num(r[3]), 'aimed': num(r[4]), 'aim': num(r[5]), 'draw': num(r[6]), 'walk': num(r[7])}
gaps = {'SG 552': ['sg'], 'M134': ['m134'], 'Paratus': ['paratus'], 'SPAS-12 pump / semi': ['spas', 'spas:semi'], 'UTS-15': ['uts'], 'Marlin': ['marlin'], 'Taser rifle / electric rod': ['taser', 'rod']}
for r in table('the server adds up time while the trigger is down')[2:]:
    if r[0] in gaps:
        expect['gap'].update({g: 0.5 if '2 rounds a tick' in r[3] else n for g, n in zip(gaps[r[0]], num(r[3]))})
sleep = table('**PROPOSED.** One dart = 100 points.')
for i, s in enumerate(['velociraptor', 'dilophosaurus', 'gallimimus', 'tyrannosaurus_rex', 'triceratops', 'brachiosaurus']):
    rows = {r[0]: num(r[i+1]) for r in sleep[2:]}
    expect['sleep'][s] = {'need': rows['Need (points)'][0], 'darts': rows['Darts to sleep'][0], 'danger': rows['Danger line (points)'][0], 'safe': rows['Safe darts at once'][0]}
expect['guns'] = {n: [p[0] for p in g['parts']] for n, g in baked['guns'].items()}
expect['optional'] = sorted(baked['WHEN_PRESENT'])

with tempfile.TemporaryDirectory() as tmp:
    # The three optional files: other real models under their names prove that the build picks files up by name.
    models = Path(tmp)/'models'
    models.mkdir()
    for f in (src/'models').glob('*.bbmodel'):
        (models/f.name).write_bytes(f.read_bytes())
    for name, other in (('sg552', 'm16a2'), ('netgun', 'lindstradt'), ('flaregun', 'daninjectjm')):
        if not (models/f'{name}.bbmodel').exists():
            (models/f'{name}.bbmodel').write_bytes((src/'models'/f'{other}.bbmodel').read_bytes())
    proof = Path(tmp)/'proof.html'
    subprocess.run([sys.executable, '-I', src/'build.py', '--models', models, '--out', proof], check=True, stdout=subprocess.DEVNULL)
    data = Path(tmp)/'expect.json'
    data.write_text(json.dumps(expect), encoding='utf8')
    done = subprocess.run(['node', src/'check.js', data, page, proof, src.parent/'shots', '--no-shots' if no_shots else ''])
sys.exit(done.returncode)
