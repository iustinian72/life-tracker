"""Raw screenshots for the pictures in docs/: python readme.py <apk>. They go to out/raw, and tools/readme_images.py frames them."""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def raw(n): shot("out/raw/"+n+".png"); print(n)
def page(n,w=3.5): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def edition(e): text("edition",e); start(6)
def theme(s,dark=False): text("scheme",s); text("theme","dark" if dark else "light"); start(6)
def tab(i,w=3): sh("shell","input","tap",str(155+192*i),"2140"); time.sleep(w)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(3); text("langlog","1"); start(5); page("Settings"); down(5); hit("ample data",7,8); start(5)
theme("Seasons"); start(3,"home"); raw("d_home"); down(); raw("d_home2"); start(3,"log"); raw("d_log2"); start(2,"home"); tab(3); raw("d_tr2"); tab(4); raw("d_you")
for n,f in (("Focus","n_focus"),("Try something","n_try"),("Bring your past","n_past"),("Reminders","n_rem"),("Journal","n_shelf"),("Profile","n_prof"),("Records","n_rec"),("Letters","n_let"),("Streaks","g_streak"),("Phone time","n_phone"),("Plan the month","m_bud"),("Look","n_look")): page(n); raw(f)
page("Profile"); down(); raw("n_who"); page("Customize",4); down(1); raw("n_cast"); hit("Background",2,1,exact=True); raw("n_scene"); page("Your cards",4); raw("n_card"); page("Achievements"); raw("h_w1"); page("versus:sample",3); page("Versus"); hit("See an example",4); raw("g_v3")
start(2,"home"); hit("Safe to spend",3); raw("m_over"); hit("Subscriptions",3); raw("m_subs"); start(2,"home"); hit("Can I afford",2); raw("m_aff"); sh("shell","input","keyevent","4")
for e,f in (("PICO","e_pico"),("LITE","e_lite"),("ACE","h_ace")): edition(e); start(3,"home"); raw(f)
page("Experiment Lab",4); raw("l_lab"); down(); raw("l_lab2"); page("Moonshot",5); raw("w_moon"); down(); raw("w_moon2")
edition("CORE")
for s,d,f in () if len(sys.argv)>3 else (("Classic",True,"t_dark"),("Purple",False,"t_purple"),("Halloween",True,"t_hall"),("Christmas",False,"t_xmas"),("Fall",False,"t_fall"),("Spring",False,"t_spring"),("Borzoi",False,"t_borzoi"),("Lagoon",True,"t_lagoon")): theme(s,d); start(3,"home"); raw(f)
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l][:6])
