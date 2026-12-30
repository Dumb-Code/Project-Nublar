# shot.py out.png '{"t":1,"cam":[...]}' ... : one tile per view, code-drawn half only
import subprocess,os,sys,json,urllib.parse
from PIL import Image
d=os.path.abspath('.cache/pteranodon-wing').replace('\\','/');E='C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
V=[json.loads(a) for a in sys.argv[2:]];ps=[]
for i,h in enumerate(V):
    u='file:///'+urllib.parse.quote(d+'/pteranodon-wing-skin.html',safe='/:')+'#'+urllib.parse.quote(json.dumps(h))
    ps.append(subprocess.Popen([E,'--headless=new','--enable-unsafe-swiftshader',f'--user-data-dir={d}/edge{i}','--window-size=1300,760','--virtual-time-budget=3000',f'--screenshot={d}/v{i}.png',u],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL))
for p in ps:p.wait(60)
n=len(V);c=min(n,3);r=-(-n//c);o=Image.new('RGB',(c*650,r*580))
for i in range(n):
    o.paste(Image.open(f'{d}/v{i}.png').convert('RGB').crop((650,56,1300,636)),((i%c)*650,(i//c)*580));os.remove(f'{d}/v{i}.png')
o.save(sys.argv[1])
