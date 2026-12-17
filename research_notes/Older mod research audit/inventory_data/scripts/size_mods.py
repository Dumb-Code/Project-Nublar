import json,sys,re,struct,urllib.request,urllib.parse,time,collections
W=sys.argv[1]
src=json.load(open(W+'/sources_merged.json')); rs=json.load(open(W+'/repo_sizes.json'))
UA={'User-Agent':'source-inventory-script/1.0'}
def get(url,rng=None):
    h=dict(UA); 
    if rng: h['Range']=rng
    for i in range(3):
        try: return urllib.request.urlopen(urllib.request.Request(url,headers=h),timeout=40).read()
        except Exception as e: err=e; time.sleep(1+i)
    raise err
def jar_entries(url):
    tail=get(url,'bytes=-70000'); i=tail.rfind(b'PK\x05\x06')
    if i<0: return None
    n,cdsize,cdoff=struct.unpack('<HII',tail[i+10:i+20])
    cd=get(url,f'bytes={cdoff}-{cdoff+cdsize-1}')
    names=[];p=0
    while p<len(cd) and cd[p:p+4]==b'PK\x01\x02':
        fl,el,cl=struct.unpack('<HHH',cd[p+28:p+34]); names.append(cd[p+46:p+46+fl].decode('utf-8','replace')); p+=46+fl+el+cl
    return names
def nk(n): n=n.lower(); n=re.sub(r'\(.*?\)','',n); n=n.replace("'s",'s'); return re.sub(r'[^a-z0-9]','',n)
def repo_keys(urls):
    out=[]
    for u in urls:
        p=urllib.parse.urlparse(u); h=p.netloc.lower().removeprefix('www.'); s=[x for x in p.path.split('/') if x]
        if h in('github.com','gitlab.com') and len(s)>=2: out.append(f"{h}/{s[0].lower()}/{s[1].lower().removesuffix('.git')}")
    return out
def mr_slug(urls):
    for u in urls:
        p=urllib.parse.urlparse(u); s=[x for x in p.path.split('/') if x]
        if 'modrinth.com' in p.netloc and len(s)>=2 and s[0] in('mod','datapack','resourcepack','plugin','shader','modpack'): return s[1]
out={}
for s in src:
    if s['kind'] not in('mod','library','repo','datapack','resourcepack','bedrock_addon','modpack'): continue
    key=s['name']; info={}
    for rk in repo_keys(s['urls']):
        if rk in rs and 'err' not in rs[rk]: info['repo']=rk; info['repo_java']=rs[rk]['java']+rs[rk]['kt']; info['repo_json']=rs[rk]['json']; break
    slug=mr_slug(s['urls']); proj=None
    try:
        if slug: proj=json.loads(get(f'https://api.modrinth.com/v2/project/{slug}'))
        else:
            q=urllib.parse.quote(re.sub(r'\(.*?\)','',s['name']).strip())
            hits=json.loads(get(f'https://api.modrinth.com/v2/search?query={q}&limit=5'))['hits']
            for h in hits:
                if nk(h['title'])==nk(s['name']) or nk(h['slug'])==nk(s['name']): proj=json.loads(get(f"https://api.modrinth.com/v2/project/{h['slug']}")); break
            if proj is None and hits: info['mr_candidates']=[h['slug'] for h in hits[:3]]
    except Exception as e: info['mr_err']=str(e)[:80]
    if proj:
        info['mr']=proj['slug']; info['license']=proj['license']['id']; info['source_url']=proj.get('source_url'); info['downloads']=proj.get('downloads')
        try:
            vs=json.loads(get(f"https://api.modrinth.com/v2/project/{proj['slug']}/version"))
            v=next((v for v in vs if '1.21.1' in v['game_versions']),None) or (vs[0] if vs else None)
            if v:
                f=([x for x in v['files'] if x['primary']] or v['files'])[0]
                info['mr_version']=v['version_number']; info['jar_mb']=round(f['size']/1e6,1); info['jar_url']=f['url']
                if f['filename'].endswith(('.jar','.zip')):
                    names=jar_entries(f['url'])
                    if names is not None:
                        info['classes']=sum(n.endswith('.class') for n in names); info['jar_json']=sum(n.endswith('.json') for n in names); info['jar_png']=sum(n.endswith('.png') for n in names); info['jar_ogg']=sum(n.endswith('.ogg') for n in names); info['jar_mcfunction']=sum(n.endswith('.mcfunction') for n in names)
        except Exception as e: info['ver_err']=str(e)[:80]
    out[key]=info
json.dump(out,open(W+'/mod_sizes.json','w'),indent=0)
c=collections.Counter('repo' if 'repo' in v else ('jar' if 'classes' in v else ('modrinth_nojar' if 'mr' in v else 'unresolved')) for v in out.values())
print(len(out),c)
