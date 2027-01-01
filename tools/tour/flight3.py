"""Recaps and widgets, with sample data: python flight3.py <apk>"""
PARTS=["recaps","widgets"]
exec(compile(open("flight.py",encoding="utf-8").read(),"flight.py","exec"))
def recaps():
    page("Recaps",5); pic("recaps"); down(1); pic("recaps-2")
    for k in ("recap:month:20939","recap:week:20969"):
        page(k,5)
        for n in range(7): pic(k.split(":")[1]+"-%d"%n); sh("shell","input","tap","900","1500"); time.sleep(2.2)
        back()
def widgets():
    page("Widgets",7)
    for n in range(9): pic("widgets-%d"%n); down(1)
step(recaps); step(widgets)
