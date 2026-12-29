"""Walks through the pages of 2.0 with sample data and keeps pictures: python tour2.py <apk>"""
import sys, atexit
import phone
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((330,733))); print(n)
    if len(pics)==6: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(336*len(pics),733),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"N{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
def back(): sh("shell","input","keyevent","4"); time.sleep(1.3)
def tab(i): sh("shell","input","tap",str([150,345,540,735,930][i]),"2030"); time.sleep(2)
def moving(on): sh("shell","settings","put","global","animator_duration_scale","1" if on else "0"); time.sleep(.5)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","010520002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); moving(False); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4)
phone.LOW=1930 # the bar lies below
snap("home empty"); pref("ui.edition",'<string name="ui.edition">ACE</string>'); start(6); snap("home ace"); tab(4); snap("you empty"); hit("Settings",2.5,6,exact=True); hit("ample data",6,10); start(5,"home"); snap("home"); down(); snap("home2")
tab(3); snap("trends"); down(); snap("trends2"); down(); snap("trends3"); hit("History",2,2,exact=True); snap("history"); back(); start(2,"home"); tab(4); snap("you"); down(); snap("you2")
start(2,"home"); tab(4); hit("Customize",2,exact=True); snap("face"); down(); snap("signs")
def side(y,n=1):
    for _ in range(n): sh("shell","input","swipe","900",str(y),"250",str(y),"250"); time.sleep(.6)
def chip(w,y):
    for _ in range(6):
        if any(t==w for t,_ in nodes()): hit(w,1.6,exact=True); return
        side(y)
    print("no chip",w)
for w in ("Frame","Background","Colour","Title","Numbers"): chip(w,737); snap(w)
back(); hit("Share",2.5,exact=True); snap("cards")
for w in ("Level","Streak","Moonshot","My year","Skills","Medals","This week","Numbers","The way up","Weekdays"): chip(w,1675); snap(w)
back(); tab(1); snap("moon"); down(); snap("tree"); flush()
# a new flight on our own days: destination, mission, objective, tree
hit("Tap here to turn back",4); start(4,"home"); tab(1); hit("Mars",1.5,exact=True); snap("mars"); hit("Long Haul",2.5,6,exact=True); snap("objectives"); hit("Ten kilometres",1.5,4,exact=True); snap("chosen"); down(); snap("tree of mars"); down(2); snap("engines"); b=[]
for _ in range(6):
    b=[q for t,q in nodes() if t=="Launch"]
    if b and b[0][3]<1930: break
    down()
moving(True); at(b[0],.1); time.sleep(6.5); snap("launch"); time.sleep(4); moving(False); sh("shell","input","tap","540","1000"); time.sleep(1.5); sh("shell","input","tap","540","1000"); time.sleep(2); snap("on the way"); start(4,"home"); snap("home with it"); flush()
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
