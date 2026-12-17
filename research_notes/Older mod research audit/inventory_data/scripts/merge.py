import json,re,sys,glob,collections,urllib.parse
W=sys.argv[1]
def topic(f):
    p=f.split('/')
    if p[0]=='research_notes' and len(p)>1: t=p[1]
    elif p[0]=='reports': t=re.sub(r'\.md$','',p[-1])
    else: return 'codebase-analysis s12' if 'codebase-analysis' in f else f
    t=t.replace(' (STE-MC)','')
    t=re.sub(r'( for the plan| for Beta| reference guide for agents and artists| reference guide| review| survey)$','',t)
    t=re.sub(r'( for the plan| for Beta| review)$','',t)
    return {'Archies Dinosaurs':'Archies Dinosaurs and Astemir Re-Lib','Animation resources and tools':'Animation resources and tools','Optimization and tech mod':'Optimization and tech mod','Multipart hitbox hybrid design':'Multipart hitbox hybrid design'}.get(t,t)
    if 'codebase-analysis' in f: return 'codebase-analysis s12'
    return f
def nkey(n):
    n=n.lower(); n=re.sub(r'\(.*?\)','',n); n=n.replace("'s",'s').replace('’s','s')
    n=re.sub(r'\b(mod|the|minecraft|mc|wiki|fandom)\b','',n); n=re.sub(r'[^a-z0-9]+','',n)
    return n
def ukeys(urls):
    out=set()
    for u in urls:
        p=urllib.parse.urlparse(u); h=p.netloc.lower().removeprefix('www.'); s=[x for x in p.path.split('/') if x]
        if h in('github.com','gitlab.com') and len(s)>=2: out.add('gh:'+s[0].lower()+'/'+s[1].lower())
        elif h=='modrinth.com' and len(s)>=2: out.add('mr:'+s[1].lower())
        elif h=='curseforge.com' and len(s)>=3: out.add('cf:'+s[2].lower())
    return out
rows=[]
for f in sorted(glob.glob(W+'/agent_out/*.jsonl')):
    g=f.split('/')[-1][0]
    for l in open(f):
        l=l.strip()
        if not l: continue
        try: r=json.loads(l)
        except Exception as e: print('bad line',f,l[:80]); continue
        r['_g']=g; rows.append(r)
# union-find over name keys and url keys
parent={}
def find(x):
    while parent.setdefault(x,x)!=x: parent[x]=parent[parent[x]]; x=parent[x]
    return x
def union(a,b): parent[find(a)]=find(b)
for i,r in enumerate(rows):
    keys=['n:'+nkey(r['name'])]+list(ukeys(r.get('urls',[])))
    keys=[k for k in keys if k not in('n:',)]
    union('r%d'%i,keys[0]) if keys else None
    for k in keys[1:]: union(keys[0],k)
groups=collections.defaultdict(list)
for i,r in enumerate(rows): groups[find('r%d'%i)].append(r)
src=[]
for g,rs in groups.items():
    topics=set(topic(f) for r in rs for f in r.get('files',[]))
    kinds=collections.Counter(r['kind'] for r in rs)
    depth=max((r.get('depth','') for r in rs),key=lambda d:['','named_only','described','docs_read','source_read'].index(d) if d in['','named_only','described','docs_read','source_read'] else 0)
    src.append({'name':max((r['name'] for r in rs),key=len) if False else rs[0]['name'],'names':sorted(set(r['name'] for r in rs)),'kind':kinds.most_common(1)[0][0],'topics':sorted(topics),'depth':depth,'urls':sorted(set(u for r in rs for u in r.get('urls',[])))[:20],'version':'; '.join(sorted(set(r.get('version','') for r in rs if r.get('version')))),'notes':' | '.join(sorted(set(r.get('notes','') for r in rs if r.get('notes'))))[:600],'mechanics_noted':sum(int(r.get('mechanics_noted') or 0) for r in rs),'groups':sorted(set(r['_g'] for r in rs))})
json.dump(src,open(W+'/sources_merged.json','w'),indent=0)
print('raw rows',len(rows),'distinct sources',len(src))
nt=collections.Counter(len(s['topics']) for s in src)
print('sources by number of surveys citing them:',sorted(nt.items()))
multi=[s for s in src if len(s['topics'])>=2]
print('in 2+ surveys:',len(multi))
alltopics=sorted(set(t for s in src for t in s['topics']))
# per survey: total, shared with another survey
print('\nper survey: total | shared with >=1 other | % shared')
for t in alltopics:
    mine=[s for s in src if t in s['topics']]; sh=[s for s in mine if len(s['topics'])>1]
    print(f"{len(mine):4} | {len(sh):4} | {100*len(sh)//max(1,len(mine)):3}% | {t}")
print('\nmost-cited sources:')
for s in sorted(src,key=lambda s:-len(s['topics']))[:25]: print(len(s['topics']),s['kind'],s['name'])
