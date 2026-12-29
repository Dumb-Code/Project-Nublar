"""Sum JUnit xml results: junit.py <results dir>"""
import glob, sys, xml.etree.ElementTree as E
t=f=s=0; bad=[]
for p in glob.glob(sys.argv[1]+"/*.xml"):
    r=E.parse(p).getroot(); t+=int(r.get("tests")); s+=int(r.get("skipped")); f+=int(r.get("failures"))+int(r.get("errors"))
    for c in r.iter("testcase"):
        for x in list(c.findall("failure"))+list(c.findall("error")):
            bad.append(f"{c.get('classname').split('.')[-1]}.{c.get('name')}: {(x.get('message') or '')[:200]}")
print(t,"tests",f,"failed",s,"skipped"); print("\n".join(bad))
