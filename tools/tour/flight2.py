"""The second half of flight.py, so that both can run at the same time: python flight2.py <apk>"""
PARTS=["prof","feats","other","land"]
exec(compile(open("flight.py",encoding="utf-8").read(),"flight.py","exec"))
