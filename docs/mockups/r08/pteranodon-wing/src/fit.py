import json,re
from PIL import Image,ImageDraw,ImageFont
h=open('.cache/pteranodon-wing/pteranodon-wing-skin.html',encoding='utf-8').read();D=json.loads(re.search(r'^const D=(.*);$',h,re.M).group(1))
B={b['n']:b for b in D['bones']};A='../ProjectNublar-Assets/assets/dinosaurs/pteranodon/textures/showcase/jp3/pteranodon_adult_jp3_%s.png'
N=['bicepWingMembrane','forearmWingMembrane','thumbWingMembrane1','thumbWingMembrane2','thumbWingMembrane3'];F=ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf',18)
def tile(im,n,face,fu=0,fv=0):
    u=B[n]['c']['uv'][face];k=im.width//256;t=im.crop([int(min(u[0],u[2])*k),int(min(u[1],u[3])*k),int(max(u[0],u[2])*k),int(max(u[1],u[3])*k)])
    # body on the left, wing tip on the right, front edge at the top (as the mock-up places it)
    t=t.transpose(Image.FLIP_LEFT_RIGHT).transpose(Image.FLIP_TOP_BOTTOM)
    if fu:t=t.transpose(Image.FLIP_LEFT_RIGHT)
    if fv:t=t.transpose(Image.FLIP_TOP_BOTTOM)
    return t
for z in 'RL':
    for n in N: b=B[n+z];print(n+z,'box z',b['c']['a'],b['c']['b'],'T',b['T']['p'],b['T']['r'],'T box',b['T']['a'],b['T']['b'],'uv up',b['c']['uv']['up'])
S=Image.new('RGB',(2300,1500),(120,150,170));d=ImageDraw.Draw(S);y=4
for sk in('female','male'):
    im=Image.open(A%sk).convert('RGBA')
    for z in 'RL':
        d.text((6,y),f'{sk} {z} top, panels as the mock-up places them',font=F,fill=(255,255,255));x=6
        for n in N:
            t=tile(im,n+z,'up');t=t.resize((t.width*3,t.height*3),0);bg=Image.new('RGB',t.size,(255,0,255));bg.paste(t,(0,0),t);S.paste(bg,(x,y+26));x+=t.width+14
        y+=26+33*4*3-20
S.crop((0,0,2300,min(1500,y))).save('.cache/pteranodon-wing/fit.png')
def col(t,x): return [t.getpixel((x,int((i+.5)*t.height/33))) for i in range(33)]
