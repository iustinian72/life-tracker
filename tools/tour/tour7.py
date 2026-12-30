"""Every page once, with the sample: python tour7.py <apk> [names, separated by |]"""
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
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","050520002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(3); page("Settings"); down(5); hit("ample data",7,8); start(5)
L=sys.argv[2].split("|") if len(sys.argv)>2 and sys.argv[2] else ["Journal","Streaks","Recaps","Goals","Habits","Trackers","Events","Records","Studies","Versus","Letters","Phone time","Lists","Achievements","Company","Ask your days","Money check-in","Plan the month","Money ahead","Bank statement","Widgets","Look","Guide","Connect a computer","Help and versions","Search"]
for n in L: page(n); snap(n); down(); snap(n+" b")
start(3,"home")
for i,n in enumerate(["Health","Nutrition","Productivity","Mood","Screen","Habits"]):
    start(1,"home"); hit(n,2.5,4); snap("line "+n)
flush(); print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
