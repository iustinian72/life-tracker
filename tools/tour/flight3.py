"""Recaps and widgets, with sample data: python flight3.py <apk>"""
PARTS=["recaps","widgets"]
exec(compile(open("flight.py",encoding="utf-8").read(),"flight.py","exec"))
def recaps():
    page("Recaps",5); pic("recaps"); down(1); pic("recaps-2")
    for name,what in (("month","May 2027"),("week","31 May to 6 Jun")):
        page("Recaps",5); hit(what,4,4)
        for n in range(9): pic(name+"-%d"%n); sh("shell","input","tap","900","1500"); time.sleep(2.2)
        back()
    page("Settings",3); page("Recaps",5); up(6); hit("Preview with sample data",5,1); pic("year-0")
def widgets():
    page("Widgets",7)
    for n in range(9): pic("widgets-%d"%n); down(1)
step(recaps); step(widgets)
