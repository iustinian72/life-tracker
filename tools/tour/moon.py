"""Raw screenshots of Moonshot and the lab: python moon.py <apk>. They go to out/raw, and tools/readme_images.py frames them."""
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
theme("Seasons"); edition("ACE"); page("Moonshot",5); raw("w_flight"); hit("Tree",3,1,exact=True); raw("w_tree"); q=[b for t,b in nodes() if ", Open" in t or ", Done" in t][:1]
if q: at(q[0],2.5); raw("w_focus"); sh("shell","input","keyevent","4"); time.sleep(1)
sh("shell","input","swipe","900","380","300","380","300"); hit("Sky",3,1,exact=True); raw("w_sky"); q=[b for t,b in nodes() if t.startswith("Iron Core")][:1]
if q: at(q[0],2.5); hit("Open the last debrief",4,2); raw("w_debrief")
page("Experiment Lab",5); raw("l_now"); down(2); raw("l_tier"); hit("Report",3,2); raw("l_report"); page("Look"); down(3); raw("n_eyes")
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l][:6])
