import subprocess,os,json,urllib.parse
from PIL import Image
d=os.path.abspath('.cache/pteranodon-wing').replace('\\','/'); E='C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
S=[({'t':1,'cam':[255,10,125,[-8,30,4]],'skin':'Female','attach':'Body'},0),({'t':1,'cam':[205,6,140,[-2,36,0]],'skin':'Male','attach':'Body'},0),({'t':.55,'cam':[215,25,230,[0,30,6]],'skin':'Female','attach':'Body'},0),({'t':0,'cam':[180,60,300,[0,28,14]],'skin':'Female','attach':'Body'},0)]
ps=[]
for i,(h,_) in enumerate(S):
    u='file:///'+urllib.parse.quote(d+'/pteranodon-wing-skin.html',safe='/:')+'#'+urllib.parse.quote(json.dumps(h))
    ps.append(subprocess.Popen([E,'--headless=new','--enable-unsafe-swiftshader',f'--user-data-dir={d}/edge{i}','--window-size=1300,700','--virtual-time-budget=3000',f'--screenshot={d}/s{i}.png',u],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL))
for p in ps: p.wait(50)
im=[Image.open(f'{d}/s{i}.png').convert('RGB') for i in range(4)]; print([i.size for i in im])
