"""The offer of a first flight after a month, then raw pictures for the stores in both languages: python stores.py <apk>. They go to out/raw/en and out/raw/ro."""
import sys, os, json
from phone import *
D=sys.argv[1]; RO=json.load(open("../../app/src/main/assets/ro.json",encoding="utf8")); bad=[]; lang="en"
def T(s): return RO.get(s,s) if lang=="ro" else s
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def check(n,ok): print(("ok   " if ok else "BAD  ")+n); ok or bad.append(n)
def sees(s): return any(s.lower() in w.lower() for w in words())
def alive(): return bool(sh("shell","pidof",P).strip()) and "FATAL" not in sh("logcat","-d","-b","crash")
def fresh(day):
    sh("shell","am","force-stop",P); print("reset",sh("uninstall",P).strip()[-20:],sh("shell","pm","clear",P).strip()[-20:]); sh("shell","settings","put","global","auto_time","0"); sh("shell","date",day); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit("English",2)
    for _ in range(9):
        if any(x.startswith("Slide to") for x in words()): break
        hit("Next",1.1)
    b=[b for t,b in nodes() if t.startswith("Slide to")][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(3)
sh("root"); time.sleep(2); os.makedirs("out",exist_ok=True)

# 1. somebody with 31 days of their own, who never flew
fresh("010520002027.00"); sh("shell","am","force-stop",P); sh("shell","date","021020002027.00"); # days only count from the first start on
db="/data/data/"+P+"/databases/life.db"; own=sh("shell","stat","-c","%U",db).strip()
for i in range(31): sh("shell","sqlite3 "+db+" \"INSERT OR REPLACE INTO days(date,json) VALUES(%d,'{\\\"mood\\\":7,\\\"steps\\\":2500,\\\"bed\\\":1380,\\\"wake\\\":420,\\\"phone\\\":90}');\""%(20859-i))
sh("shell","chown %s:%s /data/data/%s/databases/*"%(own,own,P)); text("edition","CORE"); start(8,"home"); shot("out/offer.png"); check("the offer is on Home",sees("Ready for a flight")); check("with a reason",sees("fell short on")); hit("Show me",5,4); shot("out/offer2.png"); check("it leads to Moonshot",sees("Two weeks, one goal")); check("no crash",alive())
start(5,"home"); check("it came once",not sees("Ready for a flight"))
sh("shell","am","force-stop",P); text("moonoffer",None); text("edition","ACE"); start(8,"home"); check("Ace gets it too",sees("Ready for a flight")); hit("Show me",6,4); shot("out/offer3.png"); check("no crash in Ace",alive()); sh("shell","am","force-stop",P); text("moonoffer",None); text("edition","LITE"); start(7,"home"); check("Lite doesn't",not sees("Ready for a flight"))

# 2. pictures
for lang in ("en","ro"):
    o="out/raw/"+lang; os.makedirs(o,exist_ok=True); fresh("061220002027.00"); sh("shell","am","force-stop",P); text("lang",lang); start(6); page("Settings"); down(5); hit(T("Sample data"),7,8); start(5); sh("shell","am","force-stop",P); text("lang",lang); text("langlog","1"); text("scheme","Seasons"); text("theme","light"); text("edition","ACE"); start(8,"home")
    def raw(n): shot(o+"/"+n+".png"); print(lang,n)
    raw("home"); start(4,"log"); raw("log"); start(3,"home"); hit(T("Safe to spend today"),4,6); raw("money"); page("Plan the month"); raw("plan"); page("Moonshot",6); raw("moon"); page("Profile"); raw("profile"); page("Journal"); raw("journal"); page("Phone time"); raw("phone"); start(3,"home"); sh("shell","input","tap",str(155+192*3),"2140"); time.sleep(4); raw("trends")
    page("Experiment Lab",6); raw("lab"); down(); raw("lab2"); page("Experiment Lab",6)
    if hit(T("The answer is here"),4):
        for _ in range(14):
            if sees(T("Read the report")): break
            sh("shell","input","tap","540","1500"); time.sleep(2.2)
        check(lang+" the answer opened",sees(T("Read the report"))); time.sleep(1); raw("answer")
    check(lang+" no crash",alive())
print("RESULT",bad or "all fine")
