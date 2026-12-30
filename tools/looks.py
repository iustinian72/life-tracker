"""Five looks, calculated in OKLCH: the same lightness and strength for all seven parts of life, white text readable on each, neutrals tinted towards the theme."""
import math,itertools
def rgb(L,C,h):
    def conv(c):
        a=c*math.cos(math.radians(h)); b=c*math.sin(math.radians(h)); l=(L+.3963377774*a+.2158037573*b)**3; m=(L-.1055613458*a-.0638541728*b)**3; s=(L-.0894841775*a-1.2914855480*b)**3
        return [4.0767416621*l-3.3077115913*m+.2309699292*s,-1.2684380046*l+2.6097574011*m-.3413193965*s,-.0041960863*l-.7034186147*m+1.7076147010*s]
    c=C
    while c>0 and any(x<-.0005 or x>1.0005 for x in conv(c)): c-=.002
    return tuple(round(255*(12.92*x if x<=.0031308 else 1.055*x**(1/2.4)-.055)) for x in (min(1,max(0,v)) for v in conv(max(c,0))))
def lum(c): return sum(k*((v/255)/12.92 if v/255<=.04045 else ((v/255+.055)/1.055)**2.4) for k,v in zip((.2126,.7152,.0722),c))
def con(a,b): x,y=lum(a)+.05,lum(b)+.05; return max(x,y)/min(x,y)
def white(L,C,h,need=4.6):
    while con(rgb(L,C,h),(255,255,255))<need: L-=.004
    return rgb(L,C,h)
def lab(c):
    v=[(x/255)/12.92 if x/255<=.04045 else ((x/255+.055)/1.055)**2.4 for x in c]; l,m,s=[(sum(a*b for a,b in zip(r,v)))**(1/3) for r in ((.4122214708,.5363325363,.0514459929),(.2119034982,.6806995451,.1073969566),(.0883024619,.2817188376,.6299787005))]
    return (.2104542553*l+.7936177850*m-.0040720468*s,1.9779984951*l-2.4285922050*m+.4505937099*s,.0259040371*l+.7827717662*m-.8086757660*s)
def far(a,b): return math.dist(lab(a),lab(b))*100
# every theme from its own family, with two or three secondary colours. name; scene; paper light; paper dark; button; health food work mood screen habits money, each (L,C,h)
LOOKS=[("Newsprint","INK",(.955,0,0),(.120,0,0),(.21,0,0),((.24,0,0),(.50,0,0),(.33,0,0),(.17,0,0),(.45,0,0),(.56,0,0),(.39,0,0))),
("Deep Water","WAVES",(.865,.058,232),(.165,.062,250),(.38,.12,254),((.43,.15,276),(.53,.10,178),(.49,.15,252),(.58,.17,32),(.42,.075,212),(.57,.13,236),(.58,.115,78))),
("Olive Grove","GROVE",(.925,.040,92),(.205,.036,118),(.44,.10,124),((.42,.075,150),(.55,.13,124),(.42,.055,52),(.55,.14,38),(.58,.12,76),(.55,.075,62),(.53,.055,165))),
("Fig","FIGS",(.885,.072,352),(.215,.088,348),(.54,.24,355),((.43,.16,322),(.51,.09,145),(.52,.18,306),(.58,.23,8),(.58,.17,36),(.56,.25,345),(.42,.14,12)))]
hx=lambda c:'0xFF%02X%02X%02X'%c; out=[]
def pals(m,n,b):
    _,t,h=m; _,u,k=n; go=white(min(b[0],.48),b[1],b[2],5.2)
    li=[rgb(*m),rgb(.990,min(t*.22,.014),h),rgb(min(m[0]+.045,.965),t*.55,h),rgb(.225,(min(t*1.2,.05)+.012 if t else 0),k),rgb(m[0]-.475 if m[0]<.93 else .455,(min(t,.05)+.012 if t else 0),k),rgb(m[0]-.065,t*1.25,h),go,white(*b)]
    dk=[rgb(*n),rgb(n[0]+.062,u*1.05,k),rgb(n[0]+.115,u*1.05,k),rgb(.96,u*.25,k),rgb(.775,u*.6,k),rgb(n[0]+.19,u*.95,k),rgb(.83,min(b[1],.12),b[2]),white(max(b[0],.50),b[1],b[2])]
    return li,dk
for n,fx,m,q,b,cs in LOOKS:
    li,dk=pals(m,q,b); day='false'
    if fx=='WAVES': day='true'; li=[rgb(.375,.125,253),rgb(.262,.085,255),rgb(.325,.095,254),rgb(.965,.015,240),rgb(.835,.045,240),rgb(.46,.10,252),rgb(.86,.09,232),white(.52,.15,250)]
    cats=[white(*c,need=4.5) for c in cs]; night=''
    if fx=='INK': night=', night = listOf(%s).map { Color(it) }'%', '.join(hx(rgb(x,0,0)) for x in (.40,.54,.445,.355,.515,.57,.48))
    near=min((far(a,b2),i,j) for (i,a),(j,b2) in itertools.combinations(enumerate(cats),2))
    chk=dict(ink=con(li[3],li[1]),dim=con(li[4],li[0]),go=con(li[6],li[1]),darkdim=con(dk[4],dk[1]),darkgo=con(dk[6],dk[1])); print(n,{k:round(v,1) for k,v in chk.items()},'white on parts',round(min(con(x,(255,255,255)) for x in cats),2),'closest two',round(near[0],1),near[1:])
    P=lambda d,p:'Pal(%s, %s)'%(d,', '.join('Color(%s)'%hx(x) for x in p)); out.append('    Scheme("%s", false, Fx.%s, listOf(%s).map { Color(it) }, %s, %s%s)'%(n,fx,', '.join(hx(x) for x in cats),P(day,li),P('true',dk),night))
open('C:/Users/iusti/LifeTrackerNight/art/looks.kt.txt','w').write(',\n'.join(out))
