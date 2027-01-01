"""Does the first start after a reinstall ever stay on the start picture? The sequence in which it once did, several times. python stuck.py <apk> [rounds]"""
import sys,os,time
from phone import *
D=sys.argv[1]; N=int(sys.argv[2]) if len(sys.argv)>2 else 3; O="out"; os.makedirs(O,exist_ok=True); bad=0
def now(): sh("shell","rm","-f","/data/local/tmp/u.xml"); return words()
def opened(): sh("shell","am","start","-n",P+"/.AppActivity")
sh("root"); time.sleep(2); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","010520152027.00"); sh("shell","pm","clear",P); sh("uninstall",P); sh("install",D,t=200)
for r in range(N):
    opened(); time.sleep(12); hit("English",2,exact=True); [hit("Next",2,exact=True) for _ in range(2)]; hit("Start",7,exact=True); hit("Log today",4); sh("shell","am","force-stop",P); sh("shell","date","010608002027.00"); opened(); time.sleep(9)
    # still open: cleared, removed, the clock half a day back, installed, opened
    a=sh("shell","pm","clear",P).strip(); b=sh("uninstall",P).strip()[-30:]; sh("logcat","-c"); sh("shell","date","010520152027.00"); c=sh("install",D,t=200).strip()[-9:]; t=time.time(); opened(); ok=False
    for i in range(6):
        time.sleep(7); w=now()
        if any("Română" in x for x in w): ok=True; break
    print("FINE" if ok else "STUCK","round",r+1,round(time.time()-t),"s",a,b,c,w[:4],flush=True); shot(os.path.join(O,"round-%d.png"%r))
    if not ok:
        bad+=1; pid=sh("shell","pidof",P).strip(); print("pid",pid,sh("shell","dumpsys activity activities | grep -E 'ResumedActivity' | head -3")); sh("shell","kill","-3",pid); time.sleep(4); f=sh("shell","ls -t /data/anr | head -1").strip(); tr=sh("shell","cat","/data/anr/"+f); i=tr.find('"main"'); print(tr[i:i+3500]); print(sh("logcat","-d","-t","150")[-7000:],flush=True); sh("shell","am","force-stop",P)
print("RESULT",bad,"of",N,"stuck")
