"""Tyre mark sprites from the tread pixels of the artist's own models. Raised rubber prints dark, a groove stays open.
Reads the flat tread faces (cast from the model files by unroll()), writes one sprite per vehicle, one pixel per tread pixel."""
import os, numpy as np
from PIL import Image
from pathlib import Path
out=Path(__file__).parent
for k,cols,rows,faces in (('jeep',6,6,(0,1)),('truck',9,9,(0,)),('explorer',5,7,(0,1))):
    z=np.load(os.environ['TEMP']+f'/faces_{k}.npz');tile=[]
    for n in faces:
        f=z[f'arr_{n}'].mean(2);h,w=f.shape
        ys=((np.arange(rows)+.5)*h/rows).astype(int);xs=((np.arange(cols)+.5)*w/cols).astype(int)
        tile.append(f[ys][:,xs])
    t=np.concatenate(tile);lo,hi=t.min(),t.max();a=np.clip((t-lo)/(hi-lo),0,1)
    # Five steps: groove, shallow, side block, block, rib.
    a=np.round(a*4)/4;a=.34+.66*a
    im=np.zeros(t.shape+(4,),np.uint8);im[...,:3]=(12,10,9);im[...,3]=(a*255).round()
    Image.fromarray(im).save(out/f'tyre_mark_{k}.png');print(k,t.shape,np.unique(im[...,3]))
