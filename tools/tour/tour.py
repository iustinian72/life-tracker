"""Walks through the newest pages on a test phone and keeps pictures of them: python tour.py <apk>"""
import sys
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((330,733))); print(n)
    if len(pics)==6: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(336*len(pics),733),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
def moving(on):
    """The test phone finds words only while nothing moves."""
    sh("shell","settings","put","global","animator_duration_scale","1" if on else "0"); time.sleep(.5)
import atexit; atexit.register(flush)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","010520002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4)
hit("More",1.6,exact=True); print("core has no Moonshot:", "Moonshot" not in " ".join(words()), "Experiments" not in words()); 
pref("ui.edition",'<string name="ui.edition">ACE</string>'); start(6); hit("More",1.6,exact=True); print("ace:",[w for w in words() if w in("Moonshot","Experiments")]); hit("Moonshot",2.2,exact=True); snap("plan"); hit("Iron Core",1.4); down(); snap("plan2"); down(3); snap("plan3"); down(3); b=[b for t,b in nodes() if t=="Launch"]; moving(True); at(b[0],.1) if b else print("no Launch",words()[-12:])
for w in (1.0,1.6,1.4,1.6): time.sleep(w); snap("launch")
time.sleep(3); moving(False); sh("shell","input","tap","540","1200"); time.sleep(1.5); sh("shell","input","tap","540","1200"); time.sleep(1.5); print("flying",words()[:12]); snap("page"); down(); snap("page2"); hit("Pack the bag",1.5,4); snap("stage"); hit("Ignite",1.5); down(2); snap("page3")
moving(False)
# the sample, three weeks in
sh("shell","am","force-stop",P); start(5); snap("empty"); hit("More",1.6,exact=True); hit("Settings",2.5,3,exact=True); hit("ample data",6,10); start(4,"home"); snap("home"); hit("More",1.6,exact=True); hit("Your profile",2); snap("profile"); down(); snap("profile2"); down(2); snap("profile3"); down(2); snap("profile4"); sh("shell","input","keyevent","4"); time.sleep(1); hit("Moonshot",2.2,exact=True); snap("fly"); down(); snap("tree"); down(2); snap("hangar"); down(); snap("climb"); down(2); snap("engines"); down(); snap("weekly"); down(2); snap("log"); down(2); snap("patches"); flush()
start(3,"log"); hit("Lock in",2,9,exact=True); snap("lock"); hit("School study",3); snap("lock2"); hit("Leave",1.5); start(2,"home"); hit("Insights",2,exact=True); snap("insights"); hit("Icarus",2); snap("icarus"); flush()
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:6])
