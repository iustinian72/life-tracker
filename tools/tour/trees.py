"""The shapes of the focus trees, one of them on its way and the rest before a launch: python trees.py <apk>"""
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
start(2,"page:Settings"); down(5); hit("ample data",7,8); start(5,"home"); edition("ACE"); start(4,"page:Moonshot"); hit("Tree",2.5,1,exact=True); snap("tree"); sh("shell","input","swipe","800","1300","250","1200","500"); time.sleep(1); snap("tree dragged"); sh("shell","input","swipe","540","1500","540","800","500"); time.sleep(1); snap("tree lower")
start(4,"page:Moonshot"); hit("Flight",2,1,exact=True)
for _ in range(9):
    if "Abort the mission" in words(): break
    down()
phone.LOW=2000; hit("Abort the mission",2,3); snap("abort"); b=[q for x,q in nodes() if x=="Hold to abort the mission"]; 
if b: z=b[0]; sh("shell","input","swipe",str((z[0]+z[2])//2),str((z[1]+z[3])//2),str((z[0]+z[2])//2),str((z[1]+z[3])//2),"2200"); time.sleep(9); sh("shell","input","tap","540","1200"); time.sleep(2); snap("ended")
for name in ("Iron Core","Supernova","Clear Signal","Off Course","Free Flight","Clear Sky"):
    sh("shell","am","force-stop",P); time.sleep(1); start(7,"page:Moonshot"); hit(name,3,9,exact=True); ok=False
    for _ in range(6):
        if any("The shortest way takes" in x for x in words()): ok=True; break
        down()
    snap(name+(" found" if ok else " NOT found")); sh("shell","input","swipe","540","1650","540","750","500"); time.sleep(1.5); snap(name+" 2")
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
