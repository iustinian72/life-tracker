"""The five-second evening, one sentence, Home and the dominoes: python tour4.py <apk>"""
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
    c=Image.new("RGB",(336*len(pics),697),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"R{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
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
snap("home new"); tab(2); snap("quick new")
# the sentence, and does it stay after a restart?
f=[b for t,b in nodes() if t=="The whole day in one sentence"]; print("box",f[:1]); at(f[0],1); sh("shell","input","text","slept%s7,%s9k%ssteps,%s35%slunch,%sgym%san%shour,%smood%s7,%sblue%ssky"); time.sleep(2.5); snap("understood"); b=[q for t,q in nodes() if t.startswith("Log all")]; print("button",b[:1],[w for w in words()][:22]); at(b[0],2.5); snap("logged")
sh("shell","am","force-stop",P); print("saved day",db("select json from days")[:300]); print("saved money",db("select json from tx")[:200]); start(7); tab(2); snap("after a restart"); down(); snap("line 2")
hit("Every field",1.5,1,exact=True); snap("all"); 
start(2,"home"); tab(4); phone.LOW=1930; hit("Settings",2.5,6,exact=True); hit("ample data",6,10); start(5,"home"); snap("home"); down(); snap("home2"); down(); snap("home3"); down(); snap("home4"); start(2,"home"); tab(2); hit("In a few taps",1.5,1,exact=True); snap("quick"); down(); snap("quick b"); down(); snap("quick c")
edition("ACE"); start(2,"home"); snap("ace home"); down(); hit("Habits",2.5,5,exact=True); snap("habits"); 
for _ in range(5):
    if "Your first domino" in words(): break
    down()
time.sleep(1); snap("domino"); start(2,"home"); tab(4); hit("Goals",2.5,3,exact=True); snap("goals"); down(); snap("goals2"); start(2,"home"); tab(4); hit("Streaks",2.5,3,exact=True); down(); snap("streaks")
edition("LITE"); snap("lite home"); hit("Change or add something",2.5,3); snap("lite log"); down(); snap("lite log 2")
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
