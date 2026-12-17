import re,os,json,collections,urllib.parse,sys
W=sys.argv[1]; root=W+'/src'
skip_folders={'Agent art tooling for Nublar','Agent tooling for token savings','Gemini seat on Google AI Ultra','Agent quality rules beyond Minecraft','Animation clip references','Wound decals','Book of Dragons and FAUNA Engine'}
rows=[]
url_re=re.compile(r'https?://[^\s)\]>"\'`|,]+')
for dp,dn,fn in os.walk(root):
    for f in fn:
        p=os.path.join(dp,f); rel=os.path.relpath(p,root)
        parts=rel.split(os.sep)
        topic=parts[1] if parts[0]=='research_notes' else ('report:'+parts[-1] if parts[0]=='reports' else rel)
        if parts[0]=='research_notes' and parts[1] in skip_folders: continue
        try: t=open(p,encoding='utf-8',errors='replace').read()
        except: continue
        for u in url_re.findall(t):
            u=u.rstrip('.;:*_')
            rows.append((topic,rel,u))
json.dump(rows,open(W+'/urls.json','w'))
hosts=collections.Counter(urllib.parse.urlparse(u).netloc.lower().removeprefix('www.') for _,_,u in rows)
uniq=set(u for _,_,u in rows)
print('mentions',len(rows),'unique',len(uniq))
uh=collections.Counter(urllib.parse.urlparse(u).netloc.lower().removeprefix('www.') for u in uniq)
for h,c in uh.most_common(60): print(c,h)
