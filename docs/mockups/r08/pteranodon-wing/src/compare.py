# references beside the mock-up from the same angle
import subprocess,os,json,urllib.parse
from PIL import Image,ImageDraw,ImageFont
d=os.path.abspath('.cache/pteranodon-wing').replace('\\','/');E='C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe';R=d+'/refs/';V=R+'vid/'
def fr(f,t,box,o):
    subprocess.run(['ffmpeg','-v','error','-y','-ss',str(t),'-i',V+f,'-frames:v','1',o]);im=Image.open(o).convert('RGB');w,h=im.size;return im.crop([int(box[0]*w),int(box[1]*h),int(box[2]*w),int(box[3]*h)])
SW='KyULFxTNqfI.mp4';FM='f9CpF3sRDFY.mp4'
def br(im):
    from PIL import ImageOps
    return ImageOps.autocontrast(im.point(lambda v:int(255*(v/255)**.55)),1)
P=[('JP3 suit, side',fr(SW,74,(.42,.3,.83,.94),V+'x0.png'),[258,8,105,[-8,24,4]],1),
('JP3 suit, side, wing pulled back',fr(SW,76,(.40,.3,.83,.94),V+'x1.png'),[250,10,105,[-8,24,4]],1),
('JP3 suit, front',fr(SW,16,(.38,.2,.83,.94),V+'x2.png'),[196,3,125,[-6,36,0]],1),
('JP3 suit, front, both wings',fr(SW,40,(.4,.05,.83,.94),V+'x3.png'),[190,3,135,[-4,40,0]],1),
('JP3 production drawing',Image.open(R+'Pterosaurjp3conceptart.jpg').convert('RGB'),[238,12,150,[-6,34,6]],1),
('JP3 film, flying at the bridge',br(fr(FM,53.1,(0,.02,1,.98),V+'x4.png')),[180,-38,230,[0,24,4]],0)]
ps=[]
for i,(n,_,c,t) in enumerate(P):
    h={'t':t,'cam':c,'skin':'Female','attach':'Body'};u='file:///'+urllib.parse.quote(d+'/pteranodon-wing-skin.html',safe='/:')+'#'+urllib.parse.quote(json.dumps(h))
    ps.append(subprocess.Popen([E,'--headless=new','--enable-unsafe-swiftshader',f'--user-data-dir={d}/edge{i}','--window-size=1300,700','--virtual-time-budget=3000',f'--screenshot={d}/c{i}.png',u],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL))
for p in ps:p.wait(60)
F=ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf',18);S=Image.new('RGB',(2*2*520,3*500),(22,32,42));D=ImageDraw.Draw(S)
for i,(n,im,c,t) in enumerate(P):
    x,y=(i%2)*1040,(i//2)*500;D.text((x+8,y+4),n,font=F,fill=(255,255,255))
    m=Image.open(f'{d}/c{i}.png').convert('RGB').crop((650,56,1300,636))
    for k,q in enumerate((im,m)):
        r=min(515/q.width,465/q.height);q=q.resize((int(q.width*r),int(q.height*r)),3);S.paste(q,(x+k*520,y+30))
S.save(d+'/compare.png')
