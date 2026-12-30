"""Day five, the sample, the profile, letters and habits that tick themselves: python tour6.py <apk>"""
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
    w=words()
    
    if any(x.startswith('Slide to') for x in w): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4); page("Experiment Lab"); hit("Phone outside",2); hit("Start tomorrow",3)
date("010520002027.00"); [db("INSERT OR REPLACE INTO days(date,json) VALUES(%d,'%s')"%(20819+i,'{\\"mood\\":%d,\\"steps\\":%d,\\"bed\\":%d,\\"wake\\":420}'%(m,s,z))) for i,(m,s,z) in enumerate([(5,4000,0),(9,12000,1350),(6,5000,30),(6,4500,20)])]
start(8,"home"); snap("day five"); down(); snap("day five b"); down(); snap("day five c"); down(); snap("day five d"); sh("shell","input","keyevent","3"); time.sleep(4); print("copies",sh("shell","ls -la '/sdcard/Documents/Life Tracker'"))
start(2); page("Profile",4); snap("profile young"); page("Sensors"); snap("sensors"); down(); snap("sensors b")
start(2,"page:Settings"); down(5); hit("ample data",7,8); start(5,"home"); snap("sample home"); down(); snap("sample home b"); down(); snap("sample home c"); page("Profile",5); snap("profile"); down(); snap("profile b"); down(); snap("profile c"); page("Customize",4); hit("Background",2,1,exact=True); snap("scenes")
page("Habits"); snap("habits"); hit("Read",2); hit("Tick it by itself",2); snap("self tick"); page("Your cards",4); snap("cards")
date("011120002027.00"); start(8,"home"); snap("monday"); down(); snap("monday b"); hit("A letter about",2,3); snap("letter"); page("Experiment Lab"); snap("lab in core")
flush(); print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
