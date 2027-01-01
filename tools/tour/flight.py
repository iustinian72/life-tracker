"""Real pictures of Moonshot, lab, profile, awards and the landing: python flight.py <apk>. They go to out/, one file for each page."""
import sys, os, atexit
import phone
from phone import *
D=sys.argv[1]; os.makedirs("out",exist_ok=True)
def pic(n): shot("out/"+n+".png"); print("PIC",n,"|",words()[:12])
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def back(w=1.5): sh("shell","input","keyevent","4"); time.sleep(w)
def step(f):
    try: f()
    except Exception as e: print("FAILED",getattr(f,"__name__","?"),repr(e)[:200])
atexit.register(lambda: print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:10]))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
begin(); start(4); page("Moonshot"); pic("moonshot-plan"); down(1); pic("moonshot-plan-2")
page("Settings"); down(5); hit("ample data",8,8); start(5); text("edition","ACE"); start(6)
def moon():
    page("Moonshot",6); pic("moonshot"); hit("More",3,1,exact=True); pic("moonshot-step"); down(1); pic("moonshot-step-2"); back(); sh("shell","input","swipe","540","900","540","1700","300"); sh("shell","input","swipe","540","900","540","1700","300"); time.sleep(1); pic("moonshot-top"); down(2); pic("moonshot-end"); hit("The whole tree",3,2); pic("moonshot-whole"); back(); page("Home",2); page("Moonshot",5); hit("Sky",3,3); pic("moonshot-sky")
    page("Home",2); page("Moonshot",5); sh("shell","input","swipe","540","700","540","1900","200"); sh("shell","input","swipe","540","700","540","1900","200"); time.sleep(1); hit("Logbook",3,1); pic("moonshot-log"); down(1); pic("moonshot-log-2")
step(moon)
def lab(): page("Experiment Lab",6); pic("lab"); down(1); pic("lab-2"); hit("Report",3,3); pic("lab-answer"); down(1); pic("lab-answer-2")
step(lab)
def prof(): page("Profile",6); pic("profile"); down(1); pic("profile-2")
step(prof)
def feats(): page("Achievements",6); pic("awards"); down(1); pic("awards-2")
step(feats)
def other():
    text("lang","ro"); start(6); page("Moonshot",6); pic("moonshot-romanian"); page("Experiment Lab",5); pic("lab-romanian"); text("lang","en")
    sh("shell","settings","put","system","font_scale","1.5"); start(6); page("Moonshot",6); pic("moonshot-large-text"); page("Experiment Lab",5); pic("lab-large-text"); sh("shell","settings","put","system","font_scale","1.0")
step(other)
