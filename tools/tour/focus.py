"""Moonshot on its focus tree: today, the tree, a focus, the sky, the debrief and the planner: python tour5.py <apk>"""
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
def back(): sh("shell","input","keyevent","4"); time.sleep(1.3)
def tab(i): sh("shell","input","tap",str([150,345,540,735,930][i]),"2030"); time.sleep(2)
def db(q): return sh("shell","sqlite3 /data/data/"+P+"/databases/life.db \""+q+"\"").strip()
def edition(e): pref("ui.edition",f'\\n<string name="ui.edition">{e}</string>\\n'); start(6)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","010520302027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4)
start(2,"page:Settings"); down(5); hit("ample data",7,8); start(5,"home"); edition("ACE"); start(2,"home"); snap("home"); down(); snap("home 2")
def pet(): sh("logcat","-c")
start(4,"page:Moonshot"); snap("flight"); down(); snap("flight 2"); down(); snap("flight 3"); start(4,"page:Moonshot")
for _ in range(4):
    if "I held it today" in words(): break
    down()
b=[q for x,q in nodes() if x=="I held it today"]; print("hold",b[:1],words()[:30])
if b: at(b[0],0); snap("held now"); time.sleep(.5); snap("held later"); time.sleep(3); snap("held after")
start(4,"page:Moonshot"); hit("Tree",2.5,1,exact=True); snap("tree"); sh("shell","input","swipe","800","1300","250","1200","500"); time.sleep(1); snap("tree dragged"); w=[(x,q) for x,q in nodes() if "Closed on this flight" in x or "Locked" in x or "Open" in x]; print("plates",[x for x,_ in w][:8])
o=[q for x,q in w if ", Open" in x][:1]
if o: at(o[0],2); snap("a focus"); down(); snap("a focus 2"); back()
c=[q for x,q in nodes() if "Closed on this flight" in x][:1]
if c: at(c[0],2); snap("closed one"); back()
hit("Metrics",2,1,exact=True); snap("numbers"); hit("Sky",3,1,exact=True); snap("sky"); down(); snap("sky 2"); start(4,"page:Moonshot"); hit("Sky",3,1,exact=True)
q=[q for x,q in nodes() if x.startswith("Iron Core")][:1]; print("star",q)
if q: at(q[0],2); snap("a star"); hit("Open the last debrief",3,2); snap("debrief"); down(); snap("debrief 2"); down(); snap("debrief 3")
start(4,"page:Moonshot")
for _ in range(9):
    if "Abort the mission" in words(): break
    down()
phone.LOW=2000; hit("Abort the mission",2,3); snap("abort"); b=[q for x,q in nodes() if x=="Hold to abort the mission"]; 
if b: z=b[0]; sh("shell","input","swipe",str((z[0]+z[2])//2),str((z[1]+z[3])//2),str((z[0]+z[2])//2),str((z[1]+z[3])//2),"2200"); time.sleep(9); sh("shell","input","tap","540","1200"); time.sleep(2); snap("ended")
start(4,"page:Moonshot"); snap("plan"); hit("Zero Gravity",3,8,exact=True); snap("plan 2"); down(); snap("plan 3"); down(); snap("plan 4"); down(); snap("plan 5"); down(); snap("plan 6")
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
