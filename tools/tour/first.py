"""The very first start, the way a beginner goes through it, in both languages: setup, first Home, first log, the next day. python first.py <apk>"""
import sys,os,json,time
from phone import *
D=sys.argv[1]; O="out"; os.makedirs(O,exist_ok=True); bad=[]; RO=json.load(open("../../app/src/main/assets/ro.json",encoding="utf8")); lang="en"
def T(s): return RO.get(s,s) if lang=="ro" else s
def raw(n): shot(os.path.join(O,"%s-%s.png"%(lang,n))); w=words(); print(lang,n,"|",", ".join(w)[:600],flush=True); return w
def check(n,ok): print(("ok   " if ok else "BAD  ")+lang+" "+n,flush=True); ok or bad.append(lang+" "+n)
def sees(s): return any(T(s).lower() in w.lower() for w in words())
def opened(w=12):
    """Opens the app and touches nothing, unlike start()."""
    sh("shell","am","start","-n",P+"/.AppActivity"); time.sleep(w)
sh("root"); time.sleep(2); sh("shell","settings","put","global","auto_time","0")
for lang,d0,d1 in (("en","010520152027.00","010608002027.00"),("ro","010720152027.00","010808002027.00")):
    sh("shell","pm","clear",P); print("uninstalled",sh("uninstall",P).strip()[-20:]); sh("shell","date",d0); print(sh("install",D,t=200)[-9:]); opened(14); raw("1-language"); check("the language is asked first",any("Română" in w for w in words())); hit("English" if lang=="en" else "Română",2,exact=True); raw("2-chosen")
    check("next",hit(T("Next"),2,exact=True)); raw("3-sets"); check("the sets",sees("What are you here for?")); hit(T("Money Moves"),1); hit(T("Iron Body"),1); raw("4-two-sets"); down(2); raw("5-sets-below"); check("next",hit(T("Next"),2,exact=True)); raw("6-how-much"); check("how much",sees("How much do you want to see?")); down(1); check("start",hit(T("Start"),8,exact=True)); w=raw("7-home"); check("Home is there",sees("Log today"))
    down(1); raw("8-home-below"); sh("shell","input","swipe","540","700","540","1900","200"); time.sleep(1)
    check("into the log",hit(T("Log today"),4)); raw("9-log"); dot="." if lang=="ro" else ","; check("values go in with one tap",all([hit("8 h",1,exact=True),hit("10"+dot+"000",1,exact=True),hit("2 l",1,exact=True)])); raw("9-log-filled"); down(1); raw("10-log"); down(2); raw("11-log"); ok=False
    was=[]
    for _ in range(60):
        now=words()
        if now==was: break
        was=now; down(1)
    l=[b for t,b in nodes() if t==T("Done")]; ok=bool(l)
    check("the log has an end",ok); raw("12-log-end"); l and at(max(l,key=lambda b:b[1]),9); raw("13-after"); [hit(T(x),3) for x in ("Carry on","Good night") if sees(x)]; raw("14-home-after")
    for t,x in (("trends","Trends"),("you","You"),("moonshot","Moonshot")):
        b=[b for s,b in nodes() if s==T(x) and b[1]>1900]; b and at(b[0],4); raw("15-"+t)
    sh("shell","am","force-stop",P); sh("shell","date",d1); opened(12); raw("16-next-morning"); check("no crash","FATAL" not in sh("logcat","-d","-b","crash"))
print("RESULT","all good" if not bad else "BAD: "+"; ".join(bad))
