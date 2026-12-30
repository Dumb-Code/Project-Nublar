import json,re,math
import numpy as np
from PIL import Image
h=open('.cache/pteranodon-wing/pteranodon-wing-skin.html',encoding='utf-8').read()
D=json.loads(re.search(r'^const D=(.*);$',h,re.M).group(1)); B=D['bones']; ix={b['n']:i for i,b in enumerate(B)}
def R(r):
    x,y,z=(math.radians(a) for a in r);c,s=math.cos,math.sin
    return np.array([[c(z),-s(z),0],[s(z),c(z),0],[0,0,1]])@np.array([[c(y),0,s(y)],[0,1,0],[-s(y),0,c(y)]])@np.array([[1,0,0],[0,c(x),-s(x)],[0,s(x),c(x)]])
def M(i):
    b=B[i]['T'];r,t=R(b['r']),np.array(b['p'])
    if b['par']<0: return r,t
    pr,pt=M(b['par']); return pr@r,pr@t+pt
A='../ProjectNublar-Assets/assets/dinosaurs/pteranodon/textures/showcase/jp3/pteranodon_adult_jp3_female.png'
im=np.array(Image.open(A).convert('RGBA'))[...,3]>0
r0,t0=M(ix['bicepWingMembraneL']); inv=lambda p:r0.T@(p-t0)
arm=['bicepLeft','forearmLeft','fingerThumb1L','fingerThumb2L','fingerThumb3L']; seg=[]
for n in arm:
    i=ix[n];r,t=M(i);a,b=np.array(B[i]['c']['a']),np.array(B[i]['c']['b']);c=(a+b)/2
    seg.append([inv(r@np.array([x,c[1],c[2]])+t) for x in (b[0],a[0])]); print(n,'s,y,chord inner',[round(v,1) for v in (-seg[-1][0][0],seg[-1][0][1],seg[-1][0][2])],'outer',[round(v,1) for v in (-seg[-1][1][0],seg[-1][1][1],seg[-1][1][2])],'half thick',np.round((b-a)[1:]/2,2))
P=[('bicepWingMembraneL',34,221,16,33),('forearmWingMembraneL',34,151,21,33),('thumbWingMembrane1L',33,82,36,32),('thumbWingMembrane2L',27,20,29,26),('thumbWingMembrane3L',144,67,34,19)]
def bone(s):
    for a,b in seg:
        if -a[0]-1e-6<=s<=-b[0]: f=(s+a[0])/(a[0]-b[0]); return a[2]+(b[2]-a[2])*f,a[1]+(b[1]-a[1])*f
    return None
for n,u,v,w,hh in P:
    i=ix[n];r,t=M(i);c=B[i]['T'];p=inv(r@np.array([c['b'][0],0,c['a'][2]])+t); s0,z0=-p[0],p[2]; row=[]
    for k in range(0,w,3):
        col=im[v*4:(v+hh)*4,(u+w-1-k)*4+1]; y=np.where(col)[0]
        if len(y): row.append((round(s0+k+.5,1),round(z0+hh-(y.max()+1)/4,1),round(z0+hh-y.min()/4,1),bone(s0+k+.5) and tuple(round(q,1) for q in bone(s0+k+.5))))
    print(n,'s0 %.1f z0 %.1f'%(s0,z0)); print('   s, painted front, painted back, (bone chord, bone height)',row)
