"""A tablet, a phone on its side and the largest letters: python shapes.py <apk>"""
import sys, atexit
import phone
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]; size=[(330,697)]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize(size[0])); print(n)
    if len(pics)==(6 if size[0][0]<400 else 3): flush()
def flush():
    if not pics: return
    w,h=size[0]; c=Image.new("RGB",((w+6)*len(pics),h),(255,0,255)); [c.paste(i,((w+6)*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
def page(n,w=3): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def db(q): return sh("shell","sqlite3 /data/data/"+P+"/databases/life.db \""+q+"\"").strip()
def date(s): sh("shell","am","force-stop",P); sh("shell","date",s)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); date("010120002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4)
start(2,"page:Settings"); down(5); hit("ample data",7,8); start(5,"home")
L=("Profile","Journal","Goals","Plan the month","Focus","Achievements","Search")
def round_(n):
    start(5,"home"); snap(n+" home"); start(3,"log"); snap(n+" log")
    for p in L: page(p,3.5); snap(n+" "+p)
    flush()
size[0]=(620,992); sh("shell","wm","size","1600x2560"); sh("shell","wm","density","320"); time.sleep(5); round_("tablet")
size[0]=(700,331); sh("shell","wm","size","reset"); sh("shell","wm","density","reset"); sh("shell","settings","put","system","accelerometer_rotation","0"); sh("shell","settings","put","system","user_rotation","1"); time.sleep(5); round_("side")
sh("shell","settings","put","system","user_rotation","0"); size[0]=(330,697); sh("shell","settings","put","system","font_scale","2.0"); time.sleep(5); round_("large")
flush(); print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
