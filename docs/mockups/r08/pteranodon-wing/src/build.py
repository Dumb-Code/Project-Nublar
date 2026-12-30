import sys,json,base64
sys.path.insert(0,'tools/dcm2bb'); import batch
A='../ProjectNublar-Assets/assets/dinosaurs/pteranodon/'
S=batch.read_dcm(A+'models/pteranodon_adult_jp3.dcm'); T=batch.read_dcm('C:/Users/kgumm/Documents/Models/pteranodon_adult_jp3_wingtpose.dcm')
def flat(cs,p=None,o=None):
    o={} if o is None else o
    for c in cs: o[c['name']]=(c,p); flat(c['children'],c['name'],o)
    return o
s,t=flat(S['rootCubes']),flat(T['rootCubes']); ix={n:i for i,n in enumerate(s)}
R=lambda v:[round(x,4) for x in v]
bones=[]
# both wings (and leg flaps) are painted in the same direction, so the left ones need the mirror flag the files lack
MIR={n for n in s if n.endswith('L') and ('WingMembrane' in n or 'legFlap' in n)}
for n,(c,p) in s.items():
    c2,p2=t[n]; g=c['cubeGrow'];o=c['offset'];d=c['dimension']
    box=lambda c:(R([c['offset'][i]-c['cubeGrow'][i] for i in range(3)]),R([c['offset'][i]+c['dimension'][i]+c['cubeGrow'][i] for i in range(3)]))
    a,b=box(c); a2,b2=box(c2)
    if (a,b)!=(a2,b2): print('box differs',n,a,b,a2,b2)
    bones.append({'n':n,'mem':'WingMembrane' in n,'S':{'par':-1 if p is None else ix[p],'p':R(c['position']),'r':R(c['rotation'])},'T':{'par':-1 if p2 is None else ix[p2],'p':R(c2['position']),'r':R(c2['rotation']),'a':a2,'b':b2},'c':{'a':a,'b':b,'uv':batch.box_faces(d,c['textureOffset'],c['textureMirrored'] or n in MIR)}})
img=lambda f:'data:image/png;base64,'+base64.b64encode(open(A+'textures/showcase/jp3/'+f,'rb').read()).decode()
D={'bones':bones,'skins':{'Male':img('pteranodon_adult_jp3_male.png'),'Female':img('pteranodon_adult_jp3_female.png')}}
# front outline of the painted wing: first row that is solid in both skins and on both sides, per unit along the wing
from PIL import Image
P=[('bicepWingMembrane',0,16,0),('forearmWingMembrane',16,37,0),('thumbWingMembrane1',37,73.6,0),('thumbWingMembrane2',73.6,102.6,1.39),('thumbWingMembrane3',102.6,136.6,8.26)];IM=[Image.open(A+f'textures/showcase/jp3/pteranodon_adult_jp3_{s}.png').convert('RGBA') for s in('male','female')];Bn={b['n']:b for b in bones};D['fore']={}
for z in 'LR':
    o=[]
    for s in range(136):
        for n,a0,a1,z0 in [q for q in P if q[1]<=s+.5<q[2]]:
            m=0
            for face in('up','down'):
                u=Bn[n+z]['c']['uv'][face];x=min(u[0],u[2])+(abs(u[2]-u[0])*(1-(s+.5-a0)/(a1-a0)));lo,hi=min(u[1],u[3]),max(u[1],u[3])
                for im in IM:
                    k=im.width/256;c=0
                    while c<18 and im.getpixel((int(x*k),int((hi-c-.5)*k)))[3]<128:c+=1
                    m=max(m,c)
            o.append(round(z0+m,2))
    D['fore'][z]=o;print(z,o)
h=open('.cache/pteranodon-wing/page.html',encoding='utf-8').read().replace('/*DATA*/',json.dumps(D,separators=(',',':')))
open('.cache/pteranodon-wing/pteranodon-wing-skin.html','w',encoding='utf-8').write(h); print(len(h))
