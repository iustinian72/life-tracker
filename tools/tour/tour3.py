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
    c=Image.new("RGB",(336*len(pics),733),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"Q{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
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
pref("ui.edition",'<string name="ui.edition">ACE</string>'); start(6); tab(1); snap("planner"); down(); snap("groups"); start(2,"home"); tab(1); hit("Iron Core",2.5,4,exact=True); snap("objectives"); down(); snap("tiers"); down(); snap("tree"); flush()
start(3,"home"); tab(4); hit("Settings",2.5,6,exact=True); hit("ample data",6,10); start(5,"home"); tab(1); snap("flight"); down(); snap("control"); down(); snap("tree")
def deck(w,n): start(2,"home"); tab(1); hit(w,1.8,exact=True); snap(n); down(); snap(n+"2")
deck("Engines","engines"); deck("Log","log"); deck("Star map","map"); down(2); snap("map3"); hit("Under two hours of phone",2.5,5,exact=True); snap("debrief"); down(); snap("debrief2"); down(); snap("debrief3"); back(); start(2,"home"); tab(1); hit("Star map",1.8,exact=True); hit("10,000 steps a day",2.5,9,exact=True); snap("landed"); down(2); snap("landed2")
start(2,"home"); tab(1); hit("Abort the mission",2,12,exact=True); snap("abort"); flush()
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
