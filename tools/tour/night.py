"""Pictures of 3.0: Home as a flight, the burn, the career, Moonshot, the reminders. python night.py <apk>"""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def up(n=3):
    for _ in range(n): sh("shell","input","swipe","540","700","540","1900","160"); time.sleep(.5)
def raw(n): shot("out/raw/"+n+".png"); print(n,flush=True)
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def tab(i,w=3): sh("shell","input","tap",str(155+192*i),"2140"); time.sleep(w)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061221152027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(3); text("langlog","1"); start(5); page("Settings"); down(5); hit("ample data",7,8); start(5)
text("edition","ACE"); start(7); start(5,"home"); raw("a_home"); print(words()[:40]); down(); raw("a_home2"); down(); raw("a_home3"); down(); raw("a_home4")
start(5,"home"); up(4); q=[]
for _ in range(5):
    q=[b for t,b in nodes() if "ress and hold" in t][:1]
    if q: break
    time.sleep(1.5)
print("button",q)
if q: x,y=(q[0][0]+q[0][2])//2,(q[0][1]+q[0][3])//2; sh("shell","input","swipe",str(x),str(y),str(x),str(y),"1900"); time.sleep(3); raw("b_burn"); sh("shell","input","tap","540","300"); time.sleep(2); sh("shell","input","tap","540","300"); time.sleep(3); raw("b_after")
page("Moonshot",6); raw("c_tree"); q=[b for t,b in nodes() if ", Open" in t or ", In progress" in t][:1]
if q: at(q[0],3); raw("c_focus"); sh("shell","input","keyevent","4"); time.sleep(1)
hit("Sky",3,1,exact=True); raw("c_sky"); hit("Logbook",3,1,exact=True); raw("c_book"); down(); raw("c_book2")
start(2,"home"); tab(4,4); raw("d_you"); page("Profile",5); raw("d_profile"); down(); raw("d_career"); down(); raw("d_more"); tab(3); raw("d_trends") if False else None
page("Reminders",5); raw("e_rem"); down(); raw("e_rem2"); page("Company",4); raw("e_tsar"); page("Widgets",4); raw("e_widgets"); start(3,"log"); raw("e_log"); page("Look",4); raw("e_look")
down(); raw("e_look2")
page("Profile",5); up(5); hit("Share",4,1,exact=True); raw("g_card1")
for n in range(2,8): sh("shell","input","swipe","900","1000","200","1000","250"); time.sleep(2.2); raw("g_card%d"%n)
start(4,"home"); page("Widgets",4); down(); raw("e_widgets2"); down(); raw("e_widgets3")
start(4,"home"); page("Health",1) if False else None
start(3,"log"); up(3); raw("j_log1"); hit("Run",.6,1,exact=True); down(); raw("j_log2"); down(); raw("j_log3"); hit("Like last time",2,2); raw("j_run"); hit("Easy",1.5,1,exact=True); raw("j_run2")
start(3,"line:FIN"); raw("k_fin"); hit("Budgets",3,2,exact=True); raw("k_budget1"); down(); raw("k_budget2"); down(); raw("k_budget3")
start(3,"line:HEALTH"); up(2); raw("k_health"); hit("Share",4,1); raw("k_share")
page("Moonshot",5); hit("Logbook",3,1,exact=True); raw("m_route"); hit("Sky",3,1,exact=True); down(2); raw("m_sights")
text("edition","CORE"); start(6,"home"); page("Moonshot",5); hit("Logbook",3,1,exact=True); down(9); raw("h_core_end"); text("edition","LITE"); start(6,"home"); raw("i_lite"); page("Moonshot",5); raw("i_lite_moon")
text("edition","CORE"); start(6,"home"); page("Moonshot",5); hit("Logbook",3,1,exact=True); down(12); hit("Turn back",2,1,exact=True); hit("Turn back",4,1,exact=True); raw("n_debrief"); start(3,"home"); raw("n_orbit"); page("Moonshot",5); up(4); raw("n_plan"); down(3); raw("n_plan2"); down(3); raw("n_plan3"); sh("shell","settings","put","global","animator_duration_scale","1"); hit("Launch",.2,3,exact=True)
for i,w in enumerate((1.2,2.2,1.6,2.2)): time.sleep(w); raw("n_launch%d"%i)
sh("shell","input","tap","540","900"); time.sleep(1); sh("shell","input","tap","540","900"); time.sleep(2); raw("n_after"); sh("shell","settings","put","global","animator_duration_scale","0")
# everything once more in Romanian, to find what has no translation yet
text("edition","ACE"); text("lang","ro"); start(7,"home"); raw("r_home"); down(); raw("r_home2"); page("Moonshot",6); raw("r_tree"); hit("Jurnal",3,1); raw("r_book"); down(9); raw("r_book2"); start(3,"home"); page("Profile",5); raw("r_profile"); down(); raw("r_career"); page("Reminders",5); raw("r_rem"); page("Company",4); raw("r_tsar"); page("Widgets",4); page("What's new",4); raw("r_news"); page("Guide",4); start(3,"home"); sh("shell","input","keyevent","3"); time.sleep(3)
open("out/miss.txt","w",encoding="utf-8").write(sh("shell","run-as",P,"cat","files/miss.txt"))
sh("shell","settings","put","global","animator_duration_scale","1"); text("lang","en"); start(6,"home"); raw("f_home_live")
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Exception" in l][:14])
