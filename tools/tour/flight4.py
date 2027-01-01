"""Recap cards, widgets and awards with medals, in Night, in a light theme and in Romanian: python flight4.py <apk>"""
import sys, os, atexit
from phone import *
D=sys.argv[1]; os.makedirs("out",exist_ok=True)
def pic(n): shot("out/"+n+".png"); print("PIC",n,time.strftime("%H:%M:%S"),flush=True)
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def back(w=1.5): sh("shell","input","keyevent","4"); time.sleep(w)
def up(n=1):
    for _ in range(n): sh("shell","input","swipe","540","900","540","1900","250"); time.sleep(.6)
def sample():
    for _ in range(3):
        page("Settings",5)
        for _ in range(26):
            if any("viewing sample data" in t for t,_ in nodes()): return True
            b=[b for t,b in nodes() if "ample data" in t and 60<b[1] and b[3]<LOW]
            if b: at(b[0],9); continue
            sh("shell","input","swipe","540","1600","540","700","400"); time.sleep(.7)
        back()
    print("NO SAMPLE DATA, the pictures show an empty app"); return False
atexit.register(lambda: print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:10]))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
begin(); start(4); text("motion","calm"); start(5); sample(); text("edition","ACE"); start(6)
def awards(k):
    page("Achievements",6); pic("awards-"+k); down(1); pic("awards-2-"+k); up(3)
    b=[b for t,b in nodes() if ", earned" in t and 60<b[1] and b[3]<LOW][:1]
    if b: at(b[0],3); pic("awards-one-"+k); back()
def recaps(k,month):
    page("Recaps",5); pic("recaps-"+k); hit(month,4,4)
    for n in range(8): pic("recaps-card-%d-%s"%(n,k)); sh("shell","input","tap","900","1500"); time.sleep(2)
    back()
def widgets(k):
    page("Widgets",7)
    for n in range(11): pic("widgets-%d-%s"%(n,k)); down(1)
def look(k,month):
    for f,a in ((awards,(k,)),(recaps,(k,month)),(widgets,(k,))):
        try: f(*a)
        except Exception as e: print("FAILED",f.__name__,k,repr(e)[:200])
look("night","May 2027")
text("scheme","Peach"); start(6); look("peach","May 2027")
text("scheme",None); text("lang","ro"); start(6); look("romanian","mai 2027")
