"""Draws <gate>/sizes/<name>_sizes.png: every size of the modern and JP basic gates, to scale beside the low and high fences. Run from build3: python kit/size_sheets.py <scratch folder>"""
import json,sys,subprocess,os
from PIL import Image,ImageDraw,ImageFont
W=sys.argv[1];CLI=os.path.join(os.environ["LOCALAPPDATA"],"blockbench-mcp-headless","render","cli.mjs")
F=lambda s,b=0:ImageFont.truetype("C:/Windows/Fonts/arial%s.ttf"%("bd" if b else ""),s);S=4;PW=1560;PH=128*S+165
WIRES=dict(low=[4+8*k for k in range(6)],high=[8+16*k for k in range(8)]);THICK=dict(low=.375,high=1)          # EnumConnectionType
def load(path,tier):
    m=json.load(open(path));g={x["uuid"]:x for x in m["groups"]}
    def walk(n):
        for c in n.get("children",[]):
            if isinstance(c,dict):
                name=g[c["uuid"]]["name"]
                if name.startswith("connectors_"):
                    on=name.endswith(tier);g[c["uuid"]]["visibility"]=g[c["uuid"]]["export"]=on
                    for e in m["elements"]:
                        if e["uuid"] in c["children"]: e["visibility"]=on
                walk(c)
    for n in m["outliner"]: walk(n)
    tmp,out=W+"/tmp.bbmodel",W+"/tmp.png";json.dump(m,open(tmp,"w"))
    subprocess.run(["node",CLI,tmp,"-o",out,"--azimuth","0","--elevation","0","--ortho","--lighting","studio","--transparent","--no-shadows","--ground","none","--width","2400","--height","1600","-q"],check=True)
    i=Image.open(out).convert("RGBA");i=i.crop(i.getbbox());E=[e for e in m["elements"] if e.get("visibility",True) and not any(e.get("rotation") or [0])]
    x0,x1=min(e["from"][0] for e in E),max(e["to"][0] for e in E);w=round((x1-x0)*S)
    return i.resize((w,round(w*i.height/i.width)),Image.LANCZOS),max(e["to"][0] for e in E if not e["name"].startswith("conn")),max(e["to"][1] for e in E)
def panel(path,tier,cap):
    i,half,top=load(path,tier);im=Image.new("RGB",(PW,PH-40),"white");d=ImageDraw.Draw(im);g=128*S+30;cx=PW//2;fh=48 if tier=="low" else 128
    for b in range(9): d.line([(10,g-b*16*S),(PW-10,g-b*16*S)],fill=(222,222,222))
    for s in(-1,1):
        a=cx+s*half*S;b=a+s*60*S;d.rectangle((min(b,b+s*4*S),g-fh*S,max(b,b+s*4*S),g),fill=(38,40,46))
        for y in WIRES[tier]:
            red=y>top;t=THICK[tier]*S/2;d.rectangle((min(a,b),g-y*S-t,max(a,b),g-y*S+t-1),fill=(215,25,30) if red else (25,25,25))
            if red: d.ellipse((a-7,g-y*S-7,a+7,g-y*S+7),outline=(215,25,30),width=2)
    im.paste(i,(cx-i.width//2,g-i.height),i);d.line([(10,g+2),(PW-10,g+2)],fill=(95,72,55),width=5)
    for k,t in enumerate(cap): d.text((20,g+12+k*30),t,fill=(0,0,0),font=F(25))
    return im
J,N="Jeep fits, Explorer fits","Jeep fits, Explorer does NOT fit"
for d,n,t in(("modern_gate/","modern_gate_v24","JWE modern gate"),("classic_gate/","classic_gate","JP basic gate")):
    z=lambda s:f"{d}sizes/{n}_{s}.bbmodel";a=f"{d}{n}_fit.bbmodel"
    rows=[("A. Current size: 5.6 blocks tall, opening 5 blocks (one model)",[(a,"low",["beside low fence: the low fence ends below the gate's own cables",J]),(a,"high",["beside high fence: both gate cables line up; top 2 fence cables (red) are above the post",J])]),
     ("B. Stretched to the fence height, same length",[(z("B_low"),"low",["3 blocks tall, 11.1 long",J]),(z("B_high"),"high",["8 blocks tall, 11.1 long",J])]),
     ("C. Scaled evenly to the fence height",[(z("C_low"),"low",["3 blocks tall, 5.9 long, opening 2.7 blocks",N]),(z("C_high"),"high",["8 blocks tall, 15.8 long, opening 7.2 blocks",J])])]
    o=Image.new("RGB",(PW*2+20,70+3*PH),"white");q=ImageDraw.Draw(o);q.text((20,14),t,fill=(0,0,0),font=F(36,1));y=70
    for h,ps in rows:
        q.text((20,y),h,fill=(0,0,0),font=F(29,1))
        for k,p in enumerate(ps): o.paste(panel(*p),(k*(PW+20),y+42))
        y+=PH
    o.save(f"{d}sizes/{n}_sizes.png")
