import sys,os,math
sys.path.insert(0,os.environ['TEMP'])
from unroll import *
import numpy as np
prev=[]
for k,(f,png,w,(cy,c2),(x0,x1)) in S.items():
    B,T,ra=load(f,png,w)
    d=np.load(os.environ['TEMP']+f'/unroll_{k}.npz');rad=d['rad'];xs=d['xs']
    row=(rad>rad.max()*.85).mean(0)>.9;l,r=xs[row][0]-1/16,xs[row][-1]+1/16
    # flat faces are where the radius is smallest
    prof=np.median(rad[:,row],1);
    faces=[]
    for n in range(8):
        a=n*math.pi/4;u=np.array([0,math.cos(a),math.sin(a)]);t=np.array([0,-math.sin(a),math.cos(a)])
        ap=prof[int(n*90)%720];side=2*ap*math.tan(math.pi/8);res=8
        cols=np.arange(l,r,1/res)+.5/res;rows=np.arange(-side/2,side/2,1/res)+.5/res
        X,Y=np.meshgrid(cols,rows);C=np.array([0,cy,c2])
        P=C+30*u+Y.ravel()[:,None]*t;P[:,0]=X.ravel()
        b,c=cast(B,T,ra,P,np.repeat(-u[None],len(P),0))
        faces.append(c[:,:3].reshape(len(rows),len(cols),3).astype(np.uint8))
    print(k,'width',round(r-l,2),'side',[f.shape[0]/8 for f in faces],'lum levels',np.unique(faces[0].mean(2).round())[:20])
    h=max(f.shape[0] for f in faces);im=np.full((h,sum(f.shape[1]+6 for f in faces),3),(200,0,200),np.uint8);x=0
    for f_ in faces:im[:f_.shape[0],x:x+f_.shape[1]]=np.clip(f_.astype(int)*3,0,255);x+=f_.shape[1]+6
    prev.append(im);np.savez(os.environ['TEMP']+f'/faces_{k}.npz',*faces)
W=max(i.shape[1] for i in prev);out=np.zeros((sum(i.shape[0]+10 for i in prev),W,3),np.uint8);y=0
for i in prev:out[y:y+i.shape[0],:i.shape[1]]=i;y+=i.shape[0]+10
Image.fromarray(out).resize((W*2,out.shape[0]*2),0).save(os.environ['TEMP']+'/faces.png')
