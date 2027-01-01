"""Does the phone survive a medal? Opens earned and open ones and records the log, the memory and what the emulator says: python medal.py <apk>"""
import sys, os, atexit
from phone import *
D=sys.argv[1]; os.makedirs("out",exist_ok=True)
def pic(n): shot("out/"+n+".png"); print("PIC",n,time.strftime("%H:%M:%S"),flush=True)
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def back(w=1.5): sh("shell","input","keyevent","4"); time.sleep(w)
def up(n=1):
    for _ in range(n): sh("shell","input","swipe","540","900","540","1900","250"); time.sleep(.6)
def sample():
    for _ in range(3):
        page("Settings",5)
        for _ in range(26):
            if any("viewing sample data" in t for t,_ in nodes()): return True
            b=[b for t,b in nodes() if "ample data" in t and 60<b[1] and b[3]<LOW]
            if b: at(b[0],9); continue
            sh("shell","input","swipe","540","1600","540","700","400"); time.sleep(.7)
        back()
    print("NO SAMPLE DATA, the pictures show an empty app"); return False
atexit.register(lambda: print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:10]))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
begin(); start(4); text("motion","calm"); start(5); sample(); text("edition","ACE"); start(6)
import subprocess
LOG=open("out/logcat.txt","w",encoding="utf-8"); subprocess.Popen(ADB+["logcat","-b","all","-v","time"],stdout=LOG,stderr=subprocess.STDOUT)
def host(c): return subprocess.run(c,shell=True,capture_output=True,text=True).stdout.strip()
def state(w):
    m=[l.split()[2] for l in sh("shell","dumpsys","meminfo",P).split("\n") if "TOTAL PSS" in l]
    print("STATE",time.strftime("%H:%M:%S"),w,"| devices",host("adb devices | tail -n +2").replace("\t"," "),"| app",sh("shell","pidof",P).strip(),"kB",m,"| host free",host("free -m | awk 'NR==2{print $7}'"),"MB | emulator",host("pgrep -f qemu-system | wc -l"),flush=True)
def medals(): return [(t,b) for t,b in nodes() if ", earned" in t and 300<b[1] and b[3]<LOW-100]
state("start")
page("Achievements",6); state("awards open"); b=[b for t,b in nodes() if "Iron Deficiency" in t or t=="Almost there"][:1]
if b: at(b[0],4); state("one that is still open"); pic("medal-open"); back(); state("closed again")
down(1); l=medals(); print("medals",[t for t,_ in l][:12]); state("shelves")
for n,(t,b) in enumerate(l[:6]):
    print("TAP",t,b,flush=True); sh("shell","input","tap",str((b[0]+b[2])//2),str((b[1]+b[3])//2))
    for _ in range(3): time.sleep(1); state("after the tap")
    pic("medal-%d"%n); back(); state("closed again")
page("Profile",6); down(3); state("profile"); pic("medal-profile")
print("EMULATOR SAYS"); print(host("tail -25 ../../emulator.txt")); print("KERNEL SAYS"); print(host("sudo dmesg | grep -iE 'oom|killed|segfault|qemu' | tail -12"))
