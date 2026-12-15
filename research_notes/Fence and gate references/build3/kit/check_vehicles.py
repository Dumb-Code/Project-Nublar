"""Can the Jeep and the Ford Explorer (ProjectNublar-Assets models, all variations) drive through an open gate?
Sliding leaf = taken out of the way; airlock doors = swung out 90 degrees. Compares the models height by height. Says nothing about in-game collision boxes.
Usage: python check_vehicles.py <gate.bbmodel> [...]"""
import json,glob,math,os,sys,numpy as np
A=os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','..','..','..','ProjectNublar-Assets','assets','vehicles'))
def R(r):
    x,y,z=[math.radians(a) for a in r]
    X=np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]]);Y=np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]]);Z=np.array([[math.cos(z),-math.sin(z),0],[math.sin(z),math.cos(z),0],[0,0,1]])
    return Z@Y@X
def boxes(path):
    m=json.load(open(path,encoding='utf8')); E={e['uuid']:e for e in m['elements']}; G={g['uuid']:g for g in m.get('groups',[])}; out=[]
    def walk(n,chain,name):
        if isinstance(n,str):
            e=E.get(n)
            if not e or 'from' not in e or not e.get('visibility',True): return
            i=e.get('inflate',0) or 0; a=[v-i for v in e['from']]; b=[v+i for v in e['to']]
            p=np.array([[x,y,z] for x in(a[0],b[0]) for y in(a[1],b[1]) for z in(a[2],b[2])],float)
            for o,r in [(e.get('origin',[0,0,0]),e.get('rotation') or [0,0,0])]+chain:
                if any(r): p=(p-np.array(o))@R(r).T+np.array(o)
            out.append((name,e['name'],p)); return
        g=G.get(n['uuid'],n)
        for k in n.get('children',[]): walk(k,[(g.get('origin',[0,0,0]),g.get('rotation') or [0,0,0])]+chain,g['name'])
    for n in m['outliner']: walk(n,[],None)
    return out,{g['name']:g['origin'] for g in m.get('groups',[])}
ED=[(a,b) for a in range(8) for b in range(a+1,8) if bin(a^b).count('1')==1]
def cut(p,y):
    if p[:,1].min()>y or p[:,1].max()<y: return None
    xs=[]
    for a,b in ED:
        ya,yb=p[a,1],p[b,1]
        if abs(ya-yb)<1e-9:
            if abs(ya-y)<1e-6: xs+=[p[a,0],p[b,0]]
        elif min(ya,yb)<=y<=max(ya,yb): xs.append(p[a,0]+(y-ya)/(yb-ya)*(p[b,0]-p[a,0]))
    return (min(xs),max(xs)) if xs else None
YS=np.arange(.25,60,.5)
def vehicles():
    V={}
    for f in sorted(glob.glob(A+'/**/*.bbmodel',recursive=True)):
        n=os.path.basename(f)[:-8]
        if 'Without' in f or not('Explorer' in n or 'Wrangles' in n): continue
        P=[p for _,_,p in boxes(f)[0]]; al=np.concatenate(P); s=np.array([(al[:,0].min()+al[:,0].max())/2,al[:,1].min(),0]); P=[p-s for p in P]
        pr=[(y,min(a for a,_ in q),max(b for _,b in q)) for y in YS for q in [[c for c in (cut(p,y) for p in P) if c]] if q]
        V[n]=dict(P=P,prof=pr,length=float(np.ptp(al[:,2])),kind='Explorer' if 'Explorer' in n else 'Jeep')
    return V
def open_gate(path):
    B,O=boxes(path); out=[]; air=any(g=='door_left' for g,_,_ in B)
    for g,n,p in B:
        if g=='leaf' or (g or '').startswith('bar'): continue
        if (g or '').startswith('door'):
            s=(1 if g.endswith('left') else -1)*(-1 if 'back' in g else 1); o=np.array(O[g]); p=(p-o)@R([0,s*90,0]).T+o
        out.append((n,p))
    inside=None
    if air:
        f=max(p[:,2].max() for g,_,p in B if g in('door_left','door_right','bar')); b=min(p[:,2].min() for g,_,p in B if g in('door_back_left','door_back_right','bar_back')); inside=b-f
    x0=0.0 if air else (max(p[:,0].max() for n,p in out if n.startswith('post_mid_flange'))+min(p[:,0].min() for n,p in out if n.startswith('post_guide_inner_flange')))/2
    return out,x0,inside
def test(path,V):
    parts,x0,inside=open_gate(path); free={}
    for y in YS:
        l,r,hit=-999,999,None
        for n,p in parts:
            s=cut(p,y)
            if not s: continue
            if s[1]<=x0: l=max(l,s[1])
            elif s[0]>=x0: r=min(r,s[0])
            else: hit=n
        free[y]=(l,r,hit)
    w=min(r-l for y,(l,r,h) in free.items() if not h and y>3); roof=min([y-.25 for y,(l,r,h) in free.items() if h and y>5],default=None); res={}
    for v in V.values():
        rows=[(a,b)+free[y] for y,a,b in v['prof'] if y>3]
        room=-99 if any(h for *_,h in rows) else max(min(min(c+a-l,r-c-b) for a,b,l,r,_ in rows) for c in np.arange(x0-10,x0+10,.125))
        o=res.setdefault(v['kind'],[99,0]); o[0]=min(o[0],room); o[1]=max(o[1],v['length'])
    return dict(width=round(float(w),1),roof=roof,inside=None if inside is None else round(float(inside),1),res=res)
if __name__=='__main__':
    V=vehicles()
    for f in sys.argv[1:]:
        t=test(f,V); print(os.path.basename(f)[:-8],'| opening',t['width'],'| roof',t['roof'] or 'open',*(f"| {k}: {'fits, '+format(r,'.1f')+' spare each side' if r>0 else 'BLOCKED'}"+('' if t['inside'] is None else ', stands inside with doors shut' if r>0 and t['inside']>l else ', too long to stand inside') for k,(r,l) in t['res'].items()),'' if t['inside'] is None else f"| inside length {t['inside']}")
