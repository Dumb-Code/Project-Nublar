# painted outline of the wing sheet: chord of first and last opaque pixel, for every face of both skins
import numpy as np
from PIL import Image
A='../ProjectNublar-Assets/assets/dinosaurs/pteranodon/textures/showcase/jp3/pteranodon_adult_jp3_%s.png'
import json,re,sys
h=open('.cache/pteranodon-wing/pteranodon-wing-skin.html',encoding='utf-8').read()
D=json.loads(re.search(r'^const D=(.*);$',h,re.M).group(1));bx={b['n']:b for b in D['bones']}
N=['bicepWingMembrane','forearmWingMembrane','thumbWingMembrane1','thumbWingMembrane2','thumbWingMembrane3']
pan=json.load(open('.cache/pteranodon-wing/pan.json')) # s0,z0 from the page
for sk in('female','male'):
    im=np.array(Image.open(A%sk).convert('RGBA'))[...,3]>127
    for i,n in enumerate(N):
        for z in 'LR':
            p=pan[z][i]
            for side,x0 in(('up',p['tx']),('dn',p['dx'])):
                t=im[int(p['ty']*4):int((p['ty']+p['th'])*4),int(x0*4):int((x0+p['w'])*4)][::-1,::-1] # row=chord, col=s
                hol=0;r=[]
                for c in range(t.shape[1]):
                    y=np.where(t[:,c])[0]
                    if len(y): r.append((p['s0']+(c+.5)/4,p['z0']+y.min()/4,p['z0']+(y.max()+1)/4));hol+=y.max()-y.min()+1-len(y)
                    else: r.append((p['s0']+(c+.5)/4,None,None))
                q=r[2::12]
                print(sk[0],n[:7]+n[-1],z,side,'holes',hol,'empty',sum(a[1] is None for a in r),' '.join('%.0f:%s/%s'%(a,'-' if b is None else '%.1f'%b,'-' if c is None else '%.1f'%c) for a,b,c in q))
