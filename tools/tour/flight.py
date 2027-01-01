"""Real pictures of Moonshot, lab, profile, awards and the landing: python flight.py <apk>. They go to out/, one file for each page."""
import sys, os, atexit
import phone
from phone import *
D=sys.argv[1]; os.makedirs("out",exist_ok=True)
def pic(n): shot("out/"+n+".png"); print("PIC",n,time.strftime("%H:%M:%S"),flush=True)
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def back(w=1.5): sh("shell","input","keyevent","4"); time.sleep(w)
PARTS=globals().get("PARTS") or ["moon","lab"]
def step(f):
    if f.__name__ not in PARTS: return
    try: f()
    except Exception as e: print("FAILED",getattr(f,"__name__","?"),repr(e)[:200])
atexit.register(lambda: print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:10]))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
begin(); start(4); page("Moonshot"); pic("moonshot-plan"); down(1); pic("moonshot-plan-2")
text("motion","calm")
def sample():
    """Turns the sample data on and looks whether it really is. Small steps down, so that the button is never jumped over."""
    for _ in range(3):
        page("Settings",5)
        for _ in range(26):
            if any("viewing sample data" in t for t,_ in nodes()): return True
            b=[b for t,b in nodes() if "ample data" in t and 60<b[1] and b[3]<LOW]
            if b: at(b[0],9); continue
            sh("shell","input","swipe","540","1600","540","700","400"); time.sleep(.7)
        back()
    print("NO SAMPLE DATA, the pictures show an empty app"); return False
sample(); start(5); text("edition","ACE"); start(6)
def up(n=1):
    for _ in range(n): sh("shell","input","swipe","540","900","540","1900","250"); time.sleep(.6)
def moon():
    page("Moonshot",6); pic("moonshot"); hit("More",3,1,exact=True); pic("moonshot-step"); down(1); pic("moonshot-step-2"); back(); up(3); pic("moonshot-top"); hit("The whole tree",3,1); pic("moonshot-whole"); back(); down(3); pic("moonshot-end")
    up(5); hit("Sky",3,1,exact=True); pic("moonshot-sky"); up(3); hit("Logbook",3,1); pic("moonshot-log"); down(1); pic("moonshot-log-2")
step(moon)
def lab(): page("Experiment Lab",6); pic("lab"); down(1); pic("lab-2"); hit("Report",3,1); pic("lab-answer"); hit("Open the full report",3,2); pic("lab-answer-2"); down(1); pic("lab-answer-3"); up(5); hit("Tier list",3,1); down(1); pic("lab-tiers"); up(5); hit("Ideas",3,1); down(1); pic("lab-ideas")
step(lab)
def prof(): page("Profile",6); pic("profile"); down(1); pic("profile-2")
step(prof)
def feats(): page("Achievements",6); pic("awards"); down(1); pic("awards-2"); up(3); hit("Earned",3,1,exact=True); b=[b for t,b in nodes() if ", earned" in t][:1]; at(b[0],3) if b else None; pic("awards-one")
step(feats)
def land():
    """The landing: the flight from WayDownTest (flown.json), written into the sample while the app is closed."""
    import json
    f=os.path.join(os.path.dirname(os.path.abspath(sys.argv[0])),"flown.json")
    if not os.path.exists(f): print("no flown.json"); return
    sh("shell","am","force-stop",P); dbs=sh("shell","ls /data/data/"+P+"/databases"); print("databases",dbs.split()); db=[x for x in dbs.split() if x.endswith(".db")]; db=[x for x in db if "demo" in x or "sample" in x] or db; db="/data/data/"+P+"/databases/"+db[0]
    o=json.loads(sh("shell","sqlite3 "+db+" \"select json from docs where k='prefs'\"")); o={k:v for k,v in o.items() if not k.startswith("cq")}; o.update(json.load(open(f,encoding="utf-8")))
    open("q.sql","w",encoding="utf-8",newline="\n").write("update docs set json='"+json.dumps(o,ensure_ascii=False).replace("'","''")+"' where k='prefs';\n"); sh("push","q.sql","/data/local/tmp/q.sql"); print(sh("shell","sqlite3 "+db+" < /data/local/tmp/q.sql"))
    text("motion",None); sh("shell","settings","put","global","animator_duration_scale","1"); start(7); page("Moonshot",6); pic("landing-before"); hit("Land",2,2,exact=True); time.sleep(3.5); pic("landing-down"); time.sleep(7); pic("landing"); hit("Look around",5,1); pic("landing-debrief"); sh("shell","settings","put","global","animator_duration_scale","0")
step(land)
def other():
    text("lang","ro"); start(6); page("Moonshot",6); pic("moonshot-romanian"); page("Experiment Lab",5); pic("lab-romanian"); text("lang","en")
    sh("shell","settings","put","system","font_scale","1.5"); start(6); page("Moonshot",6); pic("moonshot-large-text"); page("Experiment Lab",5); pic("lab-large-text"); sh("shell","settings","put","system","font_scale","1.0")
step(other)
