"""The short flight of Core, from the choice to the first held day: python short.py <apk>"""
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
page("Moonshot",4); snap("choose"); hit("Iron Core",2); down(); snap("choose b"); down(); hit("Launch",5); snap("lift off"); sh("shell","input","keyevent","4"); time.sleep(1); start(5,"page:Moonshot"); snap("flying"); down(); snap("flying b"); start(5,"home"); down(); snap("home"); hit("I held it today",3,2); snap("held")
date("011620002027.00"); start(7,"page:Moonshot"); snap("two weeks later"); hit("End the flight",5,2); snap("ended"); sh("shell","input","keyevent","4"); start(4,"page:Moonshot"); down(2); snap("again"); page("Guide"); snap("guide"); page("Look"); snap("look")
flush(); print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
