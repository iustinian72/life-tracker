"""The new pieces of 2.2, then every page in Romanian, dark, with large letters: python tour8.py <apk>"""
import sys, atexit
import phone
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((330,697))); print(n)
    if len(pics)==6: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(336*len(pics),697),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
def page(n,w=3): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def db(q): return sh("shell","sqlite3 /data/data/"+P+"/databases/life.db \""+q+"\"").strip()
def date(s): sh("shell","am","force-stop",P); sh("shell","date",s)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); date("010120002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4)
page("Experiment Lab"); hit("Phone outside",2); hit("Start tomorrow",3)
page("Letters"); hit("What I hope",2); snap("letter begun"); hit("Seal it",3); snap("letter sealed")
page("Customize:name",4); snap("motto field"); page("Profile",4); snap("profile with company")
date("010320002027.00"); start(8,"home"); snap("trial day in core"); hit("outside",3); snap("the science behind it"); sh("shell","input","keyevent","4"); time.sleep(1)
page("Look"); down(3); hit("Words instead",2); snap("words switch"); start(5,"home"); snap("home in words"); page("Look"); down(3); hit("Words instead",2)
start(2,"page:Settings"); down(5); hit("ample data",7,8); page("Journal"); hit("Jan 27",2); snap("one book"); page("Sensors"); snap("sensors sample")
# Romanian, dark, large letters
start(2,"page:Settings"); hit("Română",3); sh("shell","cmd","uimode","night","yes"); sh("shell","settings","put","system","font_scale","1.3"); time.sleep(4)
start(6,"home"); snap("ro home"); down(); snap("ro home b")
for n in ("Profile","Journal","Records","Goals","Habits","Trackers","Events","Studies","Versus","Phone time","Focus","Reminders","Bring your past","Experiment Lab","Ask your days","Money check-in","Plan the month","Money ahead","Bank statement","Backup","Look","Guide","Connect a computer","Achievements","Recaps","Company","Widgets","Settings","Sensors","Search"):
    page(n,3.5); snap("ro "+n)
for g in ("trends","finances","you","log"):
    start(5,g); snap("ro "+g)
sh("shell","settings","put","system","font_scale","1.0"); sh("shell","cmd","uimode","night","no")
flush(); print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
