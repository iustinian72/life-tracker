"""Raw screenshots for the two websites: python web_en.py <apk> or python web_ro.py <apk>. They go to out/raw; publish/pictures.py in the website's folder frames them."""
import sys, os, json
from phone import *
LANG="en"
def go(lang):
    D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True); W=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"../../app/src/main/assets/ro.json"),encoding="utf-8")) if lang=="ro" else {}
    R=lambda s: W.get(s) or s
    def raw(n): shot("out/raw/"+n+".png"); print(n,flush=True)
    def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
    def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
    def tab(i,w=3): b=[b for t,b in nodes() if t in (("Trends","Tendințe") if i==3 else ("You","Tu")) and b[1]>1800]; at(b[-1],w) if b else print("no tab",i)
    def up(n=3):
        for _ in range(n): sh("shell","input","swipe","540","700","540","1900","160"); time.sleep(.5)
    def find(*w): return [b for t,b in nodes() if any(x in t for x in w) and b[3]<1840][:1]
    sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
    begin(); start(3); text("lang",lang); start(5,"home"); up(3); raw("first"); text("langlog","1"); text("lang",None); start(5); page("Settings"); down(5); hit("ample data",16,8); start(5); text("lang",lang); text("coin","RON" if lang=="ro" else "USD"); text("langlog","1"); start(8)
    start(3,"home"); up(4); raw("home"); down(); raw("home2"); start(3,"log"); up(3); raw("log"); start(2,"home"); tab(3); raw("trends"); tab(4); raw("you")
    for n,f in (("Focus","focus"),("Try something","try"),("Bring your past","past"),("Reminders","reminders"),("Journal","journal"),("Profile","profile"),("Records","records"),("Letters","letters"),("Streaks","streaks"),("Phone time","phone-time"),("Achievements","achievements"),("Widgets","widgets"),("Company","tsar")): page(n); up(4); raw(f)
    page("Profile"); up(4); down(3); raw("month"); page("Your cards",5); sh("shell","input","swipe","900","1000","200","1000","250"); time.sleep(2.5); raw("card")
    start(3,"line:FIN"); up(4); hit(R("Can I afford it?"),3,2); raw("afford"); sh("shell","input","keyevent","4"); time.sleep(1); page("Customize",4); hit(R("Background"),2,1,exact=True); raw("scenes")
    start(3,"line:FIN"); up(4); raw("money"); hit(R("Budgets"),3,2,exact=True); down(); raw("budgets")
    text("edition","ACE"); start(6); start(3,"log"); up(3); raw("log-ace"); page("Moonshot",6); up(4); raw("tree"); q=find(", "+R("Open"),", "+R("Done"))
    if q: at(q[0],2.5); raw("tree-focus"); sh("shell","input","keyevent","4"); time.sleep(1)
    hit(R("Logbook"),3,1,exact=True); up(3); raw("flight"); hit(R("Sky"),3,1,exact=True); up(2); raw("stars"); q=find(R("Iron Core"))
    if q: at(q[0],2.5); hit(R("Open the last debrief"),4,2); raw("debrief")
    page("Experiment Lab",6); raw("lab"); down(2); raw("tier"); hit(R("Report"),3,2); raw("report"); page("Look"); up(3); raw("colours")
    start(4,"home"); up(4); q=find(R("Tonight")); at([q[0][0]+60,q[0][1]+70,q[0][0]+300,q[0][3]+70],3) if q else print("no Tonight")
    q=[b for t,b in nodes() if R("Press and hold") in t or R("Or press and hold for the whole goal") in t][:1]
    if q: x,y=(q[0][0]+q[0][2])//2,(q[0][1]+q[0][3])//2; sh("shell","input","swipe",str(x),str(y),str(x),str(y),"4200"); time.sleep(4); raw("evening")
    else: print("no evening",[t for t,b in nodes()][:20])
    for e in ("LITE","PICO"): text("edition",e); start(6); start(3,"home"); raw(e.lower())
    print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l][:6])
