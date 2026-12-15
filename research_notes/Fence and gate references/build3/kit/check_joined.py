"""List the pieces of a .bbmodel that do not touch its main body (floating parts, slits between parts).
Usage: python check_joined.py <file.bbmodel> [...]   Hidden cubes are ignored. Door leaves with a real hinge gap will be listed; that is expected."""
import json,sys,math,numpy as np
def aabb(e):
    a,b=np.array(e['from'],float),np.array(e['to'],float); r=e.get('rotation')
    if not r or not any(r): return a,b
    o=np.array(e['origin'],float); rx,ry,rz=[math.radians(x) for x in r]
    Rx=np.array([[1,0,0],[0,math.cos(rx),-math.sin(rx)],[0,math.sin(rx),math.cos(rx)]]);Ry=np.array([[math.cos(ry),0,math.sin(ry)],[0,1,0],[-math.sin(ry),0,math.cos(ry)]]);Rz=np.array([[math.cos(rz),-math.sin(rz),0],[math.sin(rz),math.cos(rz),0],[0,0,1]])
    c=np.array([[x,y,z] for x in(a[0],b[0]) for y in(a[1],b[1]) for z in(a[2],b[2])]); w=(c-o)@(Rz@Ry@Rx).T+o; return w.min(0),w.max(0)
for f in sys.argv[1:]:
    E=[e for e in json.load(open(f))['elements'] if e.get('visibility',True)]; B=[aabb(e) for e in E]; n=len(E); par=list(range(n))
    def find(a):
        while par[a]!=a: par[a]=par[par[a]]; a=par[a]
        return a
    for i in range(n):
        for j in range(i+1,n):
            if all(B[i][0][k]<=B[j][1][k]+0.05 and B[j][0][k]<=B[i][1][k]+0.05 for k in range(3)): par[find(i)]=find(j)
    comp={}
    for i in range(n): comp.setdefault(find(i),[]).append(i)
    cs=sorted(comp.values(),key=len,reverse=True)
    print(f,n,'cubes:', 'one joined body' if len(cs)==1 else f'{len(cs)-1} loose pieces')
    for c in cs[1:]: print('    ',len(c),'cubes, e.g.',E[c[0]]['name'],'lowest Y',round(min(B[i][0][1] for i in c),2))
