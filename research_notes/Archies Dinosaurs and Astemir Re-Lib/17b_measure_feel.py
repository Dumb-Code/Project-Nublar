from pathlib import Path
from PIL import Image
import json,struct,collections
a=Path('archies_jar/assets/ec_ad')
sounds=json.loads((a/'sounds.json').read_text())
lang=json.loads((a/'lang/en_us.json').read_text(encoding='utf8'))
def audio(p):
 b=p.read_bytes(); off=0; final=None
 while off<len(b):
  assert b[off:off+4]==b'OggS'; n=b[off+26]; data=off+27+n
  if not off:
   assert b[data:data+7]==b'\x01vorbis'
   ch,rate=struct.unpack_from('<BI',b,data+11)
  final=int.from_bytes(b[off+6:off+14],'little')
  off=data+sum(b[off+27:data])
 return final/rate,ch,rate
groups=collections.defaultdict(list)
for k,v in sounds.items():
 vals=[]
 for s in v['sounds']:
  name=s if isinstance(s,str) else s['name']
  if not name.startswith('ec_ad:'):vals.append(name);continue
  p=a/'sounds'/(name[6:]+'.ogg'); d,c,r=audio(p); vals.append(f'{d:.3f}'); groups[c,r].append(name)
 print(k,','.join(vals),lang.get(v.get('subtitle'),v.get('subtitle','-')))
print('FORMAT')
for g,ss in groups.items():print(g,len(ss), ' '.join(ss) if len(ss)<130 else '')
used=set(n[6:] for ss in groups.values() for n in ss)
for p in (a/'sounds').rglob('*.ogg'):
 n=p.relative_to(a/'sounds').with_suffix('').as_posix()
 if n not in used: print('unmapped',n,audio(p))
print('PNG')
for folder in ['gui','item','block','mob_effect']:
 for p in sorted((a/'textures'/folder).rglob('*.png')):
  im=Image.open(p).convert('RGBA')
  print(p.relative_to(a/'textures').as_posix(),*im.size,len(set(im.getdata())))
