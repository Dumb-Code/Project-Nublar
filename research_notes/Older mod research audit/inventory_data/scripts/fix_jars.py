import json,sys,struct,urllib.request,concurrent.futures as cf,collections
W=sys.argv[1]; m=json.load(open(W+'/mod_sizes.json'))
UA={'User-Agent':'source-inventory-script/1.0'}
def get(url,rng=None,method='GET'):
    h=dict(UA)
    if rng: h['Range']=rng
    r=urllib.request.urlopen(urllib.request.Request(url,headers=h,method=method),timeout=60); return r
def listing(url):
    L=int(get(url,method='HEAD').headers['Content-Length'])
    a=max(0,L-70000); tail=get(url,f'bytes={a}-{L-1}').read(); i=tail.rfind(b'PK\x05\x06')
    n,cdsize,cdoff=struct.unpack('<HII',tail[i+10:i+20]); cd=get(url,f'bytes={cdoff}-{cdoff+cdsize-1}').read()
    names=[];p=0
    while p<len(cd) and cd[p:p+4]==b'PK\x01\x02':
        fl,el,cl=struct.unpack('<HHH',cd[p+28:p+34]); names.append(cd[p+46:p+46+fl].decode('utf-8','replace')); p+=46+fl+el+cl
    return names
todo=[k for k,v in m.items() if v.get('jar_url') and 'classes' not in v]
def work(k):
    try:
        names=listing(m[k]['jar_url'])
        # nested jars (jar-in-jar): count too
        return k,{'classes':sum(n.endswith('.class') for n in names),'jar_json':sum(n.endswith('.json') for n in names),'jar_png':sum(n.endswith('.png') for n in names),'jar_ogg':sum(n.endswith('.ogg') for n in names),'jar_mcfunction':sum(n.endswith('.mcfunction') for n in names),'nested_jars':sum(n.endswith('.jar') for n in names)}
    except Exception as e: return k,{'ver_err2':str(e)[:80]}
with cf.ThreadPoolExecutor(8) as ex:
    for k,res in ex.map(work,todo): m[k].update(res)
json.dump(m,open(W+'/mod_sizes.json','w'),indent=0)
print(len(todo),'retried; now with class counts:',sum('classes' in v for v in m.values()),'errors:',collections.Counter(v.get('ver_err2','')[:50] for v in m.values() if 'ver_err2' in v))
