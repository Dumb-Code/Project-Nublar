import json,math,sys,os
from pathlib import Path
import numpy as np
from PIL import Image
base=Path.home()/'Documents/Minecraft Modding/ProjectNublar-Assets/assets/vehicles'
def rot(r):
    a,b,c=[math.radians(v) for v in r]
    X=np.array([[1,0,0],[0,math.cos(a),-math.sin(a)],[0,math.sin(a),math.cos(a)]])
    Y=np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]])
    Z=np.array([[math.cos(c),-math.sin(c),0],[math.sin(c),math.cos(c),0],[0,0,1]])
    return Z@Y@X
def load(f,png,want):
    m=json.loads(f.read_bytes());E={e['uuid']:e for e in m['elements']};G={g['uuid']:g for g in m.get('groups',[])}
    out=[]
    def walk(ns,path,tr):
        for n in ns:
            if isinstance(n,str):
                e=E.get(n)
                if e and want(path[-1],e):out.append((e,tr))
            else:
                g=n if 'name' in n else G[n['uuid']]
                r=g.get('rotation') or [0]*3
                walk(n.get('children',[]),path+[g['name']],tr+([(g['origin'],r)] if any(r) else []))
    walk(m['outliner'],[],[])
    boxes=[]
    for e,tr in out:
        M=rot(e.get('rotation') or [0]*3);o=np.array(e['origin'],float);t=o-M@o
        for g,r in tr[::-1]:
            R=rot(r);go=np.array(g,float);t=R@t+go-R@go;M=R@M
        boxes.append((np.array(e['from'],float),np.array(e['to'],float),M,t,e['faces']))
    im=Image.open(png).convert('RGBA')
    return boxes,np.array(im),im.width/m['resolution']['width']
# face axis: name -> (axis, side)
def cast(boxes,tex,ratio,P,D):
    N=len(P);best=np.full(N,1e9);col=np.zeros((N,4))
    for lo,hi,M,t,F in boxes:
        p=(P-t)@M;d=D@M
        with np.errstate(divide='ignore',invalid='ignore'):
            a=(lo-p)/d;b=(hi-p)/d
        par=np.abs(d)<1e-9
        out=(par&((p<lo)|(p>hi))).any(1)
        a=np.where(par,-1e9,a);b=np.where(par,1e9,b)
        n=np.minimum(a,b);x=np.maximum(a,b);tn=n.max(1);tx=x.min(1);ax=n.argmax(1)
        hit=~out&(tn<=tx)&(tn>0)&(tn<best)
        for i in np.nonzero(hit)[0]:
            A=ax[i];neg=d[i,A]>0
            name=[['east','west'],['up','down'],['south','north']][A][int(neg)]
            f=F.get(name)
            if not f or f.get('texture') is None:continue
            q=(p[i]+d[i]*tn[i]-lo)/np.maximum(hi-lo,1e-9);q=np.clip(q,0,1)
            u,v={'north':(1-q[0],1-q[1]),'south':(q[0],1-q[1]),'east':(1-q[2],1-q[1]),'west':(q[2],1-q[1]),'up':(q[0],q[2]),'down':(q[0],1-q[2])}[name]
            r=f.get('rotation') or 0
            for _ in range(int(r)//90):u,v=v,1-u
            U=f['uv'];uu=(U[0]+(U[2]-U[0])*u)*ratio;vv=(U[1]+(U[3]-U[1])*v)*ratio
            c=tex[min(max(int(vv),0),tex.shape[0]-1),min(max(int(uu),0),tex.shape[1]-1)]
            if c[3]<10:continue
            best[i]=tn[i];col[i]=c
    return best,col
J=sorted((base/'wrangler_jeep').glob('*With wheels*/*/*.bbmodel'))[0]
K=next((base/'truck_fmtv_camoflauge_cargo').glob('*.bbmodel'))
X=[f for f in sorted((base/'explorer_ford_XLT').rglob('*.bbmodel')) if 'With wheels' in str(f) and '1v' in f.name][0]
cz=lambda e:(e['from'][2]+e['to'][2])/2
cx=lambda e:(e['from'][0]+e['to'][0])/2
S={'jeep':(J,next(J.parent.glob('*.png')),lambda g,e:g=='Wheel2' and e['origin'][2]<0,(6.5,-22.08),(-16,-9)),
 'truck':(K,K.parent/'FMTVCamouflageCargoTruck.png',lambda g,e:g=='Wheel1',(10.5,-42.5),(-28,-16)),
 'explorer':(X,next(X.parent.glob('*.png')),lambda g,e:g=='wheels' and cx(e)<0 and e['origin'][2]<0,(3,-29.5),(-21,-13))}
if __name__=='__main__':
    ims=[]
    for k,(f,png,w,(cy,c2),(x0,x1)) in S.items():
        B,T,ra=load(f,png,w);res=8
        xs=np.arange(x0,x1,1/res)+.5/res;R=14;th=np.linspace(0,2*np.pi,720,endpoint=False)
        XX,TH=np.meshgrid(xs,th);XX=XX.ravel();TH=TH.ravel()
        dirs=np.stack([0*TH,np.cos(TH),np.sin(TH)],1);P=np.stack([XX,cy+30*np.cos(TH),c2+30*np.sin(TH)],1)
        best,col=cast(B,T,ra,P,-dirs)
        rad=np.where(best<1e8,30-best,0).reshape(720,-1);rgb=col[:,:3].reshape(720,-1,3).astype(np.uint8)
        print(k,len(B),'boxes tex',T.shape,'ratio',ra,'radius',rad.max().round(2),'x with r>0.85max',xs[(rad>rad.max()*.85).any(0)][[0,-1]])
        h=(np.clip((rad-rad.max()*.8)/(rad.max()*.2),0,1)*255).astype(np.uint8)
        np.savez(os.environ['TEMP']+f'/unroll_{k}.npz',rad=rad,rgb=rgb,xs=xs)
        a=Image.fromarray(np.concatenate([rgb,np.repeat(h[...,None],3,2)],1)).resize((len(xs)*6,720*2),0);ims.append(a)
    W=sum(i.width+10 for i in ims);sh=Image.new('RGB',(W,1440),(200,0,200));x=0
    for i in ims:sh.paste(i,(x,0));x+=i.width+10
    sh.crop((0,0,W,900)).save(os.environ['TEMP']+'/unroll.png');print(sh.size)
