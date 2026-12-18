import json,sys,re,urllib.request,urllib.parse,concurrent.futures as cf,collections
sys.path.insert(0,W:=sys.argv[1]) if False else None
W=sys.argv[1]; cfres=json.load(open(W+'/cf_sizes.json')); rows=json.load(open(W+'/rows.json'))
UA={'User-Agent':'source-inventory-script/1.0'}
def get(url,rng=None,method='GET'):
    h=dict(UA)
    if rng: h['Range']=rng
    return urllib.request.urlopen(urllib.request.Request(url,headers=h,method=method),timeout=60)
def listing2(url):
    import struct
    r=get(url,method='HEAD'); final=r.geturl(); L=int(r.headers['Content-Length'])
    a=max(0,L-70000); tail=get(final,f'bytes={a}-{L-1}').read(); i=tail.rfind(b'PK\x05\x06')
    n,cs,co=struct.unpack('<HII',tail[i+10:i+20]); cd=get(final,f'bytes={co}-{co+cs-1}').read()
    names=[];p=0
    while p<len(cd) and cd[p:p+4]==b'PK\x01\x02':
        fl,el,cl=struct.unpack('<HHH',cd[p+28:p+34]); names.append(cd[p+46:p+46+fl].decode('utf-8','replace')); p+=46+fl+el+cl
    return names
def nk(n): return re.sub(r'[^a-z0-9]','',re.sub(r'\(.*?\)','',n.lower()).replace("'s",'s'))
def parts(name):
    n=re.sub(r'\(.*?\)','',name)
    ps=[p.strip() for p in re.split(r' / |, | and (?=[A-Z])|; ',n) if p.strip()]
    return ps
def mr(part):
    try:
        hits=json.loads(get('https://api.modrinth.com/v2/search?limit=5&query='+urllib.parse.quote(part)).read())['hits']
    except Exception: return None
    k=nk(part)
    for h in hits:
        t=nk(h['title']); s=nk(h['slug'])
        if k and (t==k or s==k or (len(k)>=5 and (t.startswith(k) or k.startswith(t)) )): return h['slug']
def mr_size(slug):
    p=json.loads(get(f'https://api.modrinth.com/v2/project/{slug}').read()); vs=json.loads(get(f'https://api.modrinth.com/v2/project/{slug}/version').read())
    v=next((v for v in vs if '1.21.1' in v['game_versions']),None) or (vs[0] if vs else None)
    out={'mr':slug,'license':p['license']['id'],'title':p['title']}
    if v:
        f=([x for x in v['files'] if x['primary']] or v['files'])[0]; out['file']=f['filename']
        if f['filename'].endswith(('.jar','.zip')):
            names=listing2(f['url']); out['classes']=sum(n.endswith('.class') for n in names); out['jar_json']=sum(n.endswith('.json') for n in names)
    return out
def work(name):
    res=[]
    for p in parts(name):
        slug=mr(p)
        if slug:
            try: res.append(dict(part=p,**mr_size(slug))); continue
            except Exception as e: res.append({'part':p,'err':str(e)[:60]}); continue
        res.append({'part':p,'unresolved':True})
    return name,res
todo=[k for k,v in cfres.items() if not v]
out={}
with cf.ThreadPoolExecutor(6) as ex:
    for k,v in ex.map(work,todo): out[k]=v
json.dump(out,open(W+'/resolve2.json','w'),indent=0)
allp=[p for v in out.values() for p in v]
print('rows',len(todo),'parts',len(allp),'resolved on Modrinth',sum('mr' in p for p in allp),'sized',sum('classes' in p for p in allp),'files',sum(round(p.get('classes',0)/1.5) for p in allp))
print('unresolved parts:',sorted(set(p['part'] for p in allp if p.get('unresolved'))))
