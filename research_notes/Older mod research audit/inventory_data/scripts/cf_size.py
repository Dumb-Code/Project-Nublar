import json,sys,re,struct,urllib.request,urllib.parse,collections,concurrent.futures as cf
W=sys.argv[1]; rows=json.load(open(W+'/rows.json')); m=json.load(open(W+'/mod_sizes.json'))
UA={'User-Agent':'source-inventory-script/1.0'}
codek=('mod','library','repo','datapack','resourcepack','bedrock_addon','modpack')
todo=[r for r in rows if r['role']=='source' and r['kind'] in codek and r['code_files']=='']
def get(url,rng=None,method='GET'):
    h=dict(UA)
    if rng: h['Range']=rng
    return urllib.request.urlopen(urllib.request.Request(url,headers=h,method=method),timeout=60)
def listing(url):
    r=get(url,method='HEAD'); final=r.geturl(); L=int(r.headers['Content-Length'])
    a=max(0,L-70000); tail=get(final,f'bytes={a}-{L-1}').read(); i=tail.rfind(b'PK\x05\x06')
    n,cs,co=struct.unpack('<HII',tail[i+10:i+20]); cd=get(final,f'bytes={co}-{co+cs-1}').read()
    names=[];p=0
    while p<len(cd) and cd[p:p+4]==b'PK\x01\x02':
        fl,el,cl=struct.unpack('<HHH',cd[p+28:p+34]); names.append(cd[p+46:p+46+fl].decode('utf-8','replace')); p+=46+fl+el+cl
    return names
def slugs(r):
    out=[]
    for u in r['urls'].split():
        s=[x for x in urllib.parse.urlparse(u).path.split('/') if x]
        if 'curseforge' in u and len(s)>=3 and s[0]=='minecraft': out.append((s[1],s[2]))
    base=re.sub(r'\(.*?\)','',r['name']).strip().lower().replace("'",'').replace('&','and')
    g=re.sub(r'[^a-z0-9]+','-',base).strip('-')
    for typ in('mc-mods','texture-packs','data-packs','modpacks'): out.append((typ,g))
    return out
def work(r):
    for typ,slug in slugs(r):
        try: d=json.loads(get(f'https://api.cfwidget.com/minecraft/{typ}/{slug}').read())
        except Exception: continue
        if 'files' not in d or not d['files']: continue
        fs=[f for f in d['files'] if f['name'].endswith(('.jar','.zip'))] or d['files']
        f=next((f for f in fs if '1.21.1' in f.get('versions',[])),None) or max(fs,key=lambda f:f['uploaded_at'])
        i=str(f['id']); url=f"https://edge.forgecdn.net/files/{i[:4]}/{int(i[4:])}/{urllib.parse.quote(f['name'])}"
        info={'cf':f"{typ}/{slug}",'cf_title':d.get('title'),'cf_file':f['name'],'cf_versions':f.get('versions',[])[:6],'jar_url':url}
        try:
            names=listing(url); info.update(classes=sum(n.endswith('.class') for n in names),jar_json=sum(n.endswith('.json') for n in names),jar_png=sum(n.endswith('.png') for n in names),nested_jars=sum(n.endswith('.jar') for n in names))
        except Exception as e: info['list_err']=str(e)[:80]
        return r['name'],info
    return r['name'],None
res={}
with cf.ThreadPoolExecutor(6) as ex:
    for k,v in ex.map(work,todo): res[k]=v
json.dump(res,open(W+'/cf_sizes.json','w'),indent=0)
found=[k for k,v in res.items() if v]; sized=[k for k in found if 'classes' in res[k]]
print('todo',len(todo),'found on CurseForge',len(found),'sized',len(sized),'files',sum(round(res[k]['classes']/1.5) for k in sized))
print('not found:',[k for k,v in res.items() if not v])
