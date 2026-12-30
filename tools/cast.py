"""The cast: pixel people and animals in the style of Tsar and Jenica. 29 x 29 pixels, column 14 is the middle.
python tools/cast.py        cast.png, to look at them
python tools/cast.py kt     the file for the app"""
from PIL import Image
K='1B1B1F'; W='FAF8F4'; P='F2969B'; G='B0B0B8'; D='56565E'; L='CBC5BE'
CAST=[]
class C:
    def __init__(s,id,label,group,tone): s.id,s.label,s.group,s.tone=id,label,group,tone; s.p={}; CAST.append(s)
    def one(s,x,y,c):
        if 0<=x<29 and 0<=y<29:
            if c is None: s.p.pop((x,y),None)
            else: s.p[(x,y)]=c
        return s
    def px(s,d,y,c): return s.one(14-d,y,c).one(14+d,y,c)
    def rows(s,y,hs,c):
        """centred lines, one for each half width"""
        for i,h in enumerate(hs):
            if h is None: continue
            for d in range(-h,h+1): s.one(14+d,y+i,c)
        return s
    def bar(s,a,b,y,c,h=1):
        """from a to b away from the middle, on both sides"""
        for j in range(h):
            for d in range(a,b+1): s.px(d,y+j,c)
        return s
    def box(s,x,y,w,h,c):
        for j in range(h):
            for i in range(w): s.one(x+i,y+j,c)
        return s
    def art(s,x,y,txt,**c):
        for j,r in enumerate(txt.split('/')):
            for i,ch in enumerate(r):
                if ch in c: s.one(x+i,y+j,c[ch])
        return s
    def both(s,x,y,txt,**c):
        """the same drawing on the left and mirrored on the right"""
        for j,r in enumerate(txt.split('/')):
            for i,ch in enumerate(r):
                if ch in c: s.one(x+i,y+j,c[ch]).one(28-x-i,y+j,c[ch])
        return s
    def eyes(s,y=11,d=4,c=K,w=W,cross=0):
        s.bar(d,d+1,y,c,2); s.one(14-d-1+cross,y,w); s.one(14+d,y,w); return s
    def dots(s,l,c):
        for x,y in l: s.one(x,y,c)
        return s
HEAD=[4,6,7,7,8,8,8,8,8,7,7,6]; BODY=[4,5,6,6,7,7,7,8,8,8,8]
def beast(id,label,tone,a,b,belly=W,muzzle=None,group='Animals',eyes=True,feet=None):
    """a: fur, b: its shade"""
    s=C(id,label,group,tone); s.rows(17,BODY,a); s.rows(20,[2,3,4,4,4,4,4,4],belly); s.rows(5,HEAD,a)
    s.bar(8,8,24,b,4).bar(4,4,24,b,4) if feet is None else None
    s.bar(5,7,27,belly if feet is None else feet)
    if muzzle: s.rows(12,[2,3,4,3],muzzle)
    if eyes: s.eyes()
    s.rows(13,[1],K).rows(14,[0],K)
    return s
# ---------------------------------------------------------------- animals
s=beast('fox','The Fox',2,'E8743B','B94F1E',W,W); s.both(5,0,'aa/aka/akka/aakka/aaaaaa',a='E8743B',k=K); s.bar(5,8,12,W,1).bar(5,7,13,W,2).bar(5,6,15,W); s.bar(6,7,24,K,3).eyes().rows(13,[1],K); s.art(22,18,'...aa/..aaa/.aaaa/.aaaa/aaaww/aawww/.www',a='E8743B',w=W)
s=beast('wolf','The Wolf',5,'6E7A96','4A5470','D5DAE8','D5DAE8'); s.both(5,0,'aa/aba/abba/aabba/aaaaaa',a='6E7A96',b='4A5470'); s.bar(5,8,13,'D5DAE8',2).bar(5,6,15,'D5DAE8'); s.eyes(c='F5C84C',w=K).rows(13,[1],K); s.dots([(9,7),(19,7),(12,6),(16,6)],'4A5470')
s=beast('bear','The Bear',7,'8A5A36','68401F','C99A6B','C99A6B'); s.both(5,2,'.aaa/aaca/aaca/.aaa',a='8A5A36',c='C99A6B'); s.dots([(8,20),(20,22),(9,23),(18,18)],'68401F')
s=beast('panda','The Panda',9,W,L,W,None); s.both(5,2,'.kkk/kkkk/kkkk/.kkk',k=K); s.rows(17,[4,5,6,6,7,7,7],K); s.rows(20,[2,3,4,4,4,4,4,4],W); s.bar(4,8,25,K,3); s.bar(3,6,10,K,4).bar(6,7,12,K,2); s.one(10,11,W).one(18,11,W).rows(13,[1],K)
s=beast('bunny','The Rabbit',6,'F4EDE4','D3C7B8',W,W); s.both(8,0,'aa./apa/apa/apa/aaa',a='F4EDE4',p=P); s.box(9,0,3,6,'F4EDE4').box(17,0,3,6,'F4EDE4').box(10,1,1,5,P).box(18,1,1,5,P); s.rows(13,[1],P).rows(14,[0],P).rows(15,[1],W).rows(16,[0],L)
s=beast('koala','The Koala',10,'9AA3B5','737C90','D9DDE6',None); s.both(1,5,'.aaa/aabba/abbba/abbaa/.aaaa',a='9AA3B5',b='F3D9DE'); s.rows(10,[1,1,2,2,2,1],K).one(13,11,D)
s=beast('lion','The Lion',4,'F2B84B','C98724','FFE7B8','FFE7B8'); m='A8501F'
s.rows(1,[4,6,8,9],m).bar(8,10,5,m,11).bar(7,9,16,m,2); s.rows(5,[6,7,7],'F2B84B'); s.dots([(6,3),(22,3),(4,8),(24,8),(4,13),(24,13),(11,2),(17,2)],'7E3913'); s.eyes().rows(13,[1],K)
s=beast('tiger','The Tiger',3,'F08A34','C2611A',W,W); s.both(5,2,'.aaa/aawa/aaaa',a='F08A34',w=W); s.rows(5,[0,0,0],K).px(3,5,K).px(3,6,K).bar(7,8,9,K).bar(7,8,13,K).bar(6,7,19,K).bar(6,7,22,K).bar(7,8,25,K); s.rows(13,[1],P)
s=beast('raccoon','The Raccoon',6,'8D95A8','626A7E','D5DAE5',W); s.both(5,1,'aa/awa/aawa/aaaaa',a='8D95A8',w=W); s.bar(3,8,10,'2A3042',3).bar(6,8,13,'2A3042'); s.rows(9,[1],W).bar(3,7,9,W); s.one(9,11,W).one(18,11,W); s.rows(13,[1],K); s.art(22,19,'.aaa/.kkk/.aaa/.kkk/aaaa/kkk',a='8D95A8',k='2A3042')
s=beast('shiba','The Good Boy',11,'E0A458','B87A30',W,W); s.both(5,1,'aa/aaa/abaa/aaaaa',a='E0A458',b='F7CC88'); s.bar(5,7,13,W,2).px(3,9,W).px(4,9,W).rows(15,[1],K).rows(16,[1],P).rows(17,[0],P); s.rows(18,[6],'C23B3B').one(14,19,'F5C84C')
s=beast('sheep','The Sheep',1,'F4EFE6','CFC7B8','F4EFE6',None,eyes=False); s.rows(3,[5,7,8],'F4EFE6').dots([(8,3),(20,3),(5,6),(23,6),(11,2),(17,2),(14,2)],'F4EFE6'); s.rows(8,[5,5,5,5,5,5,4,3],D).both(3,9,'.kkk/kkk',k=D); s.eyes(10,2).one(12,10,W); s.rows(14,[1],P); s.dots([(8,20),(11,23),(18,21),(20,25),(9,26),(14,19)],'CFC7B8')
s=beast('capy','The Capybara',8,'A9764A','84562F','C09067',None); s.both(6,3,'aa/aba',a='84562F',b='A9764A'); s.rows(10,[7,7,7,7,6,6],'C09067'); s.rows(10,[3,3],'84562F').px(2,11,K); s.bar(4,6,8,K); s.rows(15,[2],K); s.one(14,2,'F08A34').rows(3,[1,1],'F08A34').one(15,1,'3E8E5A')
s=beast('mouse','The Mouse',0,'B9B4C7','8E889F','E6E1EE',None); s.both(2,1,'.aaaa/aappaa/appppa/appppa/aappaa/.aaaa',a='B9B4C7',p=P); s.rows(13,[1],P).rows(15,[1],W)
s=beast('croc','The Crocodile',4,'5C9E4C','3D7332','BFE38C',None,eyes=False); s.both(7,2,'.aa/awka/aaaa',a='5C9E4C',w=W,k=K); s.rows(10,[7,8,8,8,7],'5C9E4C').rows(14,[8,7],'3D7332'); s.dots([(7,14),(9,14),(11,14),(13,14),(15,14),(17,14),(19,14),(21,14)],W); s.px(2,11,'3D7332'); s.dots([(9,7),(19,7),(14,8),(12,6),(16,6)],'3D7332')
s=beast('cow','The Cow',2,W,L,W,None); s.both(3,6,'kkk/.kk',k=K); s.both(7,2,'.g/gg',g='D9C38F'); s.bar(4,7,5,K,3).box(6,8,4,5,K); s.box(18,19,4,4,K).box(8,22,3,3,K); s.eyes(); s.one(9,11,W).one(8,11,W); s.rows(13,[4,5,5,4],P).px(2,14,'C2616B'); s.rows(17,[3],'C23B3B').one(14,18,'F5C84C')
s=C('owl','The Night Owl','Animals',1); a,b='8C6A4F','5E4431'; s.both(6,2,'a/aa/aaa',a=a); s.rows(4,[7,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8,7,7,6,5],a); s.bar(1,6,7,W,6).bar(2,5,6,W).bar(2,5,13,W); s.bar(2,4,8,'F2A33A',4).bar(3,4,9,K,2).one(10,9,W).one(17,9,W); s.rows(12,[0,1,0],'F2A33A'); s.rows(16,[4,5,5,5,5,4,3],'D8BE9C'); s.dots([(11,17),(14,17),(17,17),(12,19),(16,19),(11,21),(14,21),(17,21)],a); s.bar(7,8,14,b,8); s.bar(2,4,25,'F2A33A')
s=C('penguin','The Penguin','Animals',5); s.rows(3,[4,6,7,7,8,8,8,8,8,8,8,9,9,9,9,9,9,9,9,9,8,8,7,6],'232B45'); s.bar(1,5,7,W,4).rows(9,[4,4,5,5,6,6,6,6,6,6,6,6,6,5,4],W); s.eyes(8,3); s.rows(11,[1],'F5A33B').rows(12,[0],'F5A33B'); s.rows(14,[7],'E5533D').box(18,15,3,5,'E5533D').box(18,20,3,1,'B83A28'); s.bar(2,5,27,'F5A33B')
s=C('frog','The Frog','Animals',7); a,b='58A84F','387A32'; s.bar(4,7,3,a,4).bar(5,6,2,a).bar(4,6,4,W,2).bar(5,6,4,K,2); s.rows(6,[7,8,9,9,9,9,9,8,7],a).rows(11,[7],b).px(8,10,b); s.rows(12,[8,7],'BFE38C'); s.px(1,8,b); s.rows(15,[6,7,8,8,8,8,8,8,9,10,10],a).rows(16,[3,4,5,5,5,5,5,4],'BFE38C'); s.bar(5,10,26,b).bar(7,11,27,a); s.rows(11,[1],P) if 0 else None; s.px(7,12,P)
s=C('duck','The Duck','Animals',5); a,b='F7D154','D9A823'; s.rows(3,[3,5,6,6,6,6,6,6,5,4],a).one(14,2,a).one(15,1,a); s.eyes(6,3); s.rows(9,[3,4,2],'F08A34').rows(10,[3],'C2611A'); s.rows(13,[4,6,8,9,9,9,9,9,9,8,7,6],a); s.bar(7,9,16,b,5).bar(6,8,21,b); s.bar(2,4,25,'F08A34',2).bar(2,5,27,'F08A34')
s=C('turtle','The Turtle','Animals',3); a,b='7FB069','5A8747'; s.rows(12,[6,8,9,10,10,10,10,10,10,9,8],'6B4A2B').rows(13,[5,7,8,8,8,8,8,7],'8F6840'); s.dots([(9,15),(14,14),(19,15),(11,18),(17,18),(14,20),(8,19),(20,19)],'6B4A2B'); s.rows(4,[3,5,5,6,6,6,6,5,4,3],a); s.eyes(7,3); s.rows(11,[1],b); s.bar(8,11,22,a,3).bar(5,8,24,a,3); s.dots([(10,5),(18,5)],b)
s=C('hog','The Hedgehog','Animals',3); a='5B3F2E'; s.rows(4,[3,6,8,9,10,10,11,11,11,11,11,11,11,11,11,11,11,11,10,10,9,8],a); [s.px(d,y,'8A6548') for d,y in ((3,5),(7,6),(9,9),(10,13),(10,17),(9,21),(6,24),(5,7),(8,12),(0,5))]; [s.px(d,y,a) for d,y in ((5,3),(9,5),(11,8),(12,11),(12,15),(12,19),(10,24))]; s.rows(9,[4,6,6,6,6,6,5,4,4,5,5,5,5,5,4],'EBCBA4'); s.eyes(12,3); s.rows(14,[1],K).rows(15,[0],K).px(5,14,P); s.bar(2,4,26,'EBCBA4',2)
s=C('octo','The Octopus','Animals',0); a,b='E4577C','B3365B'; s.rows(3,[4,6,7,8,8,8,8,8,8,8,8,8,8,8],a); s.bar(3,5,8,W,4).bar(3,4,9,K,2); s.rows(13,[1],b).px(7,13,P); s.dots([(10,5),(11,4),(18,6)],'F6A5BA'); [s.box(x,17,3,h,a) for x,h in ((4,7),(8,9),(13,10),(18,9),(22,7))]; s.box(2,23,3,2,a).box(24,23,3,2,a).box(6,25,3,2,a).box(20,25,3,2,a); s.rows(17,[9],a); [s.one(x,y,b) for x,y in ((5,21),(9,22),(9,24),(14,22),(14,25),(19,22),(19,24),(23,21))]
# ---------------------------------------------------------------- people
SK=['F6CDA8','EDBB91','D9A072','A86E45','7A4A2E','5A3522']
def dark(c,k=.8): return ''.join('%02X'%int(int(c[i:i+2],16)*k) for i in (0,2,4))
def human(id,label,tone,skin,shirt,group='People',eye=K,mouth='9B3B3B'):
    s=C(id,label,group,tone); s.rows(20,[5,8,9,10,10,10,10,10,10],shirt).bar(8,8,24,dark(shirt),5); s.rows(17,[2,2,2,2],dark(skin,.86)); s.rows(5,[5,6,7,7,7,7,7,7,7,6,6,5,3],skin); s.bar(8,8,10,skin,3); s.bar(3,4,10,eye,2).one(10,10,W).one(17,10,W); s.rows(12,[0],dark(skin)); s.rows(14,[1],mouth); s.bar(5,6,13,P if skin in SK[:3] else dark(skin,1.12 if skin!=SK[5] else 1.3)); return s
def brows(s,c,y=8): return s.bar(3,5,y,c)
s=human('mara','Mara',8,SK[0],'3E7CB1'); h='6B3A24'; s.rows(2,[5,7,8,8],h).rows(6,[8],h).bar(6,8,7,h,3).bar(7,9,8,h,12).bar(8,9,20,h,2); s.bar(2,5,6,h); brows(s,h)
s=human('tunde','Tunde',10,SK[4],'F4A261'); h='1E1A1D'; s.rows(3,[5,6,7,7],h).bar(7,7,7,h,2); s.dots([(11,3),(14,3),(17,3),(12,5),(16,5)],'35303A'); brows(s,h)
s=human('yuki','Yuki',3,SK[0],W); h='23212B'; s.rows(2,[5,7,8,8,8,8],h).bar(7,9,8,h,8).bar(8,8,16,h); s.rows(8,[None],h); s.rows(7,[7],h); s.dots([(11,4),(12,4),(13,4)],'4B4760')
s=human('amara','Amara',1,SK[5],'FFCA3A'); h='1D1719'; s.rows(0,[5,8,9,10,10,10],h).bar(7,11,6,h,8).rows(6,[6],h).bar(8,10,14,h); s.dots([(7,2),(12,1),(18,2),(22,5),(5,6),(4,10),(24,9),(9,4),(20,4),(15,3)],'3A2F35'); s.px(8,13,'FFCA3A').px(8,14,'FFCA3A'); brows(s,h)
s=human('luca','Luca',6,SK[1],'B83B5E'); h='8A5A2B'; s.rows(1,[3,6,7,8,8],h).bar(7,8,6,h,3).rows(6,[7],h); s.dots([(8,1),(20,1),(5,4),(23,4),(12,0),(16,0),(10,7),(13,7),(17,7)],h); s.dots([(9,3),(13,2),(18,3),(15,5),(11,5)],'B07D45'); brows(s,h)
s=human('ines','Ines',9,SK[2],'4F9D69'); h='2E1C16'; s.rows(0,[2,3,3],h).rows(3,[5,7,7,7],h).bar(6,7,7,h,2); s.dots([(13,1),(12,4),(16,4)],'553629'); brows(s,h)
s=human('oskar','Oskar',5,SK[0],'2E3A59'); h='E0B04A'; s.rows(2,[4,7,8,8],h).rows(6,[7],h).bar(7,8,6,h,4); s.box(7,7,8,1,h); s.bar(2,5,9,D).bar(2,5,12,D).bar(2,2,9,D,4).bar(5,5,9,D,4).rows(10,[1],D); s.one(13,10,SK[0]).one(15,10,SK[0]); brows(s,'B78428',7)
s=human('priya','Priya',11,SK[3],'D1495B'); h='221A1C'; s.rows(2,[5,7,8,8],h).bar(4,8,6,h).bar(6,8,7,h,2).bar(7,9,9,h,6).bar(8,10,15,h,10).bar(8,10,25,'D1495B'); s.one(14,7,'D1495B'); s.rows(20,[4],'F5C84C'); brows(s,h)
s=human('sam','Sam',1,SK[0],'7FB069'); h='D0562B'; s.rows(3,[6,7,7,7],h).bar(7,7,7,h,2); [s.px(d,y,h) for d,y in ((0,1),(0,2),(3,1),(3,2),(6,1),(6,2),(1,2),(4,2),(8,3),(8,4))]; s.dots([(9,12),(10,13),(19,12),(18,13)],'D9966B'); brows(s,h)
s=human('karim','Karim',8,SK[2],'3A506B'); h='231C1D'; s.rows(3,[6,7,7,7],h).bar(7,7,7,h,8); s.rows(13,[5,6,6,6,5,3],h).rows(14,[1],'E8B4A0'); brows(s,h)
s=human('nia','Nia',6,SK[4],'F28482'); h='201517'; s.both(2,1,'.hhhh/hhhhhh/hhhhhh/hhhhhh/hhhhh/.hhh',h=h); s.rows(3,[6,7,7],h).bar(4,7,6,h); s.px(8,5,'F28482').px(7,4,'F28482'); s.one(14,4,'3F2A2E').one(14,5,'3F2A2E'); brows(s,h)
s=human('bruno','Bruno',5,SK[1],'E09F3E'); h='A9A9B2'; s.rows(3,[5,6],SK[1]).bar(7,8,9,h,4); s.rows(13,[4,6,6,6,5,4,2],h).rows(14,[1],'9B3B3B'); s.bar(2,5,9,K).bar(2,5,12,K).bar(2,2,9,K,4).bar(5,5,9,K,4).rows(10,[1],K).one(13,10,SK[1]).one(15,10,SK[1]); brows(s,h,7); s.dots([(11,4),(12,4)],W)
s=human('elif','Elif',9,SK[1],'355070'); h='355070'; s.rows(2,[5,7,8,8],h).rows(6,[8],h).bar(7,9,7,h,10).bar(6,9,16,h,4).rows(18,[8,9],h).rows(6,[6],'4F6C8F'); brows(s,'5B3A29')
s=human('vera','Vera',1,SK[0],'55917F'); h='E3E3EA'; s.rows(1,[4,7,8,9,9,8],h).bar(7,10,7,h,7).bar(8,9,14,h); s.dots([(8,3),(12,2),(17,3),(21,4),(5,8),(23,8),(5,11),(23,11)],'C2C2CE'); s.bar(2,5,9,'B83B5E').bar(2,5,12,'B83B5E').bar(2,2,9,'B83B5E',4).bar(5,5,9,'B83B5E',4).rows(10,[1],'B83B5E').one(13,10,SK[0]).one(15,10,SK[0])
# ---------------------------------------------------------------- characters
s=human('astro','The Astronaut',5,SK[1],'E8EAF2','Characters'); s.rows(1,[5,7,9,10,10,11,11,11,11,11,11,11,11,10,10,9,7],'E8EAF2'); s.rows(4,[6,7,8,8,8,8,8,8,8,8,7,6],'20275E'); s.rows(7,[5,5,5,5,5,5,4,3],SK[1]); s.rows(6,[4,5],'5B2E1D'); s.bar(3,4,10,K,2).one(10,10,W).one(17,10,W).rows(13,[1],'9B3B3B'); s.dots([(8,5),(9,5),(8,6)],'5A6BC8'); s.bar(11,12,8,'F28C28',4); s.box(9,23,4,3,'E5533D').box(16,23,4,1,'5A6BC8').box(16,25,3,1,'F5C84C')
s=C('alien','The Visitor','Characters',1); a,b='7BD66F','4FA447'; s.rows(2,[4,7,8,9,9,9,9,9,9,8,8,7,6,5,4,3],a); s.both(7,8,'kk/kkkk/kwkkk/.kkkk/..kk',k=K,w=W); s.rows(15,[1],b); s.rows(18,[1,1],b); s.rows(20,[4,6,7,7,7,7,7,7,7],'B8BCCB').rows(21,[1,1,1,1,1,1,1,1],'8D92A6'); s.px(4,1,b).px(4,0,'F5C84C'); s.dots([(10,4),(11,4),(10,5)],'B5F0AB')
s=C('robot','The Robot','Characters',3); a,b='C3CCDC','8894AC'; s.rows(0,[1,1],'F7D154').rows(2,[0,0],b); s.rows(4,[8]*12,a).bar(9,10,8,b,4); s.rows(6,[6]*6,'24304A'); s.bar(3,4,8,'63E6E2',2); s.rows(13,[4,4],b); [s.box(x,13,1,2,'24304A') for x in (11,13,15,17)]; s.rows(16,[2],b).rows(17,[8]*9,a).rows(26,[7],b); s.box(9,19,5,4,'24304A').one(10,21,'E5533D').one(12,20,'F7D154'); s.box(17,19,3,1,b).box(17,21,3,1,b); s.bar(9,10,18,b,7)
s=C('ghost','The Ghost','Characters',1); a,b='F1F1FA','C9C9DE'; s.rows(3,[4,6,7,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8,8],a); [s.box(x,25,3,2,a) for x in (6,12,18)]; s.one(22,25,a); s.bar(8,8,8,b,17); s.bar(3,5,9,K,4).one(10,9,W).one(17,9,W); s.rows(15,[1,1,1],K); s.px(6,14,P).px(7,14,P)
s=human('ninja','The Ninja',3,SK[1],'23263A','Characters'); s.rows(2,[5,7,8,8,8,8,8],'2B2F45').rows(12,[8,8,8,7,6,5],'2B2F45').bar(8,8,8,'2B2F45',5); s.rows(9,[7,7,7],SK[1]); s.bar(3,4,10,K,2).one(10,10,W).one(17,10,W).bar(2,2,9,K).bar(3,4,8,K); s.rows(6,[8,8],'D62839').box(23,6,4,2,'D62839').box(25,8,3,2,'B01E2D')
s=human('wizard','The Wizard',10,SK[0],'5A3E9B','Characters'); s.rows(8,[13,11],'5A3E9B').rows(0,[0,1,2,3,4,5,6,7],'5A3E9B').one(16,0,'5A3E9B').one(17,0,'5A3E9B').rows(7,[7],'F5C84C'); s.rows(13,[6,7,7,7,6,6,5,5,4,3,2],W).rows(14,[1],'9B3B3B').bar(2,4,13,L); s.bar(3,5,10,W) if 0 else None; s.dots([(12,4),(17,5),(14,2)],'FFE27A'); s.dots([(11,20),(16,21),(14,18)],L)
s=C('knight','The Knight','Characters',6); a,b='B9C2D3','7F8AA0'; s.rows(2,[5,7,8,8,8,8,8,8,8,8,8,8,8,8,7,6],a); s.rows(8,[7,7],K).bar(3,4,8,W,1); s.rows(10,[0]*7,b); s.px(3,13,b).px(5,13,b).px(4,15,b).px(6,15,b); s.dots([(8,4),(9,3),(8,5),(8,6)],W); s.box(14,0,3,2,'D7263D').box(17,0,4,3,'D7263D').box(20,2,3,4,'B01E2D'); s.rows(18,[8,10,10,10,10,10,10,10,10,10,10],b).rows(20,[5,5,5,5,5,4,3],'D7263D').rows(21,[0,2,0,0],'F5C84C')
s=human('pirate','The Pirate',10,SK[2],W,'Characters'); s.box(4,22,21,2,'D62839').box(4,26,21,3,'D62839'); s.rows(2,[5,7,8,8,8],'D62839').dots([(9,4),(14,3),(19,4),(12,5),(17,5)],W); s.box(3,6,3,2,'B01E2D').box(2,8,2,3,'D62839'); s.rows(7,[7],K); s.box(16,9,4,4,K); s.rows(13,[5,6,6,6,5,3],'4A2C1D').rows(14,[1],W).one(15,14,'F5C84C'); s.one(6,14,'F5C84C')
s=C('bones','The Skeleton','Characters',7); s.rows(3,[5,7,8,8,8,8,8,8,8,7,6],W); s.bar(2,5,7,K,4).px(2,7,W); s.one(10,8,'E5533D').one(18,8,'E5533D'); s.rows(11,[0,1],K); s.rows(14,[5,5,4],W); [s.box(x,14,1,2,K) for x in (10,12,14,16,18)]; s.rows(17,[1,1],L); s.rows(19,[8,1,7,1,6,1,5,1,1],W); s.bar(8,9,20,W,5); s.dots([(8,5),(9,5),(19,12)],L)
s=human('count','The Count',9,'E6E3EE','1B1B1F','Characters',mouth='B01E2D'); s.rows(2,[5,7,7,7],K).bar(5,7,6,K,2).rows(6,[1,0],K); s.px(1,15,W); s.both(3,15,'r/rr/rrk/rrkk/rrkkk',r='B01E2D',k=K); s.rows(20,[2,2],W).rows(21,[1],'B01E2D'); s.bar(3,5,8,K).bar(5,6,13,'E6E3EE')
s=human('king','The King',2,SK[0],'8E2A5E','Characters'); g='F5C84C'; s.rows(3,[7,7,7],g).px(7,1,g).px(7,2,g).px(4,2,g).rows(0,[0,0,1],g).one(14,4,'D7263D').px(5,4,'3E7CB1'); h='7A4B26'; s.bar(7,8,6,h,8).rows(13,[4,6,6,6,5,4,2],h).rows(14,[1],'9B3B3B'); s.rows(20,[8,9],W).dots([(8,20),(12,21),(16,20),(20,21)],K); brows(s,h)
s=human('viking','The Viking',5,SK[0],'6B4A2B','Characters'); m='9AA3B5'; s.rows(2,[4,6,7,7,8],m).rows(6,[8],'6B7488').rows(2,[0,0,0,0],'6B7488'); s.both(2,0,'w../ww./www/.wwww/..www',w='F4EDE0'); h='D98A2B'; s.rows(12,[None,5,6,7,7,6,5,4,3,2],h).bar(6,7,8,h,6).rows(14,[1],'9B3B3B'); s.px(2,20,h).px(2,21,h); s.bar(3,4,10,'3E7CB1',2).one(10,10,W).one(17,10,W)
s=human('chef','The Chef',8,SK[2],W,'Characters'); s.rows(0,[6,8,8,8,7],W).rows(5,[7,7],'E3E1DC').dots([(9,2),(14,1),(19,2),(11,3),(17,3)],L); h='2E1C16'; s.rows(13,[3],h).px(4,12,h).px(4,13,h).bar(7,7,7,h,3); s.rows(20,[3],'D7263D').rows(21,[1],'D7263D').dots([(14,24),(14,26)],D); brows(s,h)
s=human('sam2','The Samurai',2,SK[1],'5B1E28','Characters'); g='F5C84C'; s.rows(2,[5,7,8,9],'2B2F45').rows(6,[10],'2B2F45').bar(9,11,7,'2B2F45',4).rows(5,[8],'D7263D'); s.both(8,0,'g/gg/.gg/..gg',g=g); s.rows(4,[1],g); s.rows(13,[6,6,5,4,3],'8F1D2C').rows(14,[2],W).px(1,14,'8F1D2C'); s.bar(9,11,20,'D7263D',5).bar(9,11,22,g); brows(s,K,8)
s=human('sleuth','The Detective',7,SK[3],'8A6B43','Characters'); a='8A6B43'; s.rows(1,[4,6,7,7,8],a).rows(5,[7],'5E4629').rows(6,[10],a); s.dots([(10,2),(13,3),(16,2),(18,4),(9,4)],'A98A5C'); s.px(7,20,'5E4629').px(6,21,'5E4629').px(5,22,'5E4629'); s.box(18,14,4,1,'5E4629').box(21,12,3,3,'3A2A18').one(22,10,L).one(23,8,L); s.bar(7,7,7,K,3); brows(s,K)
s=C('cactus','The Cactus','Characters',3); a,b='4FA06B','347A4B'; s.rows(3,[2,4,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5,5],a); s.box(3,9,3,7,a).box(3,14,7,3,a).box(23,6,3,7,a).box(19,12,7,3,a); [s.box(x,y,1,1,b) for x,y in ((11,6),(17,8),(12,16),(16,17),(10,12),(4,11),(24,8),(14,19),(18,13))]; s.eyes(9,3); s.rows(12,[1],K).px(4,12,P); s.rows(1,[1,2],P).one(14,2,'F5C84C'); s.rows(21,[8,8],'A8412C').rows(23,[7,7,6,6,5],'C8553D')
s=C('shroom','The Mushroom','Characters',6); s.rows(3,[4,7,9,10,11,11,12,12,12,11],'D93A3A'); [s.box(x,y,3,3,W) for x,y in ((7,6),(13,3),(19,6),(4,10),(13,9),(22,10))]; s.rows(13,[5,5,5,5,5,5,6,6,6,6,6,5],'FBEEDB'); s.bar(5,6,14,'E0CDB2',10); s.eyes(15,3); s.rows(18,[1],K).px(4,18,P); s.rows(25,[9],'7FA65A').rows(26,[11],'5F8541')
s=C('slime','The Slime','Characters',1); a,b='6FD0E0','3F9DB0'; s.rows(10,[3,5,6,7,8,9,9,10,10,11,11,11,11,11,11,11,10],a).bar(10,11,19,b,7).rows(26,[9],b); s.eyes(17,4); s.rows(20,[2],K).rows(21,[1],P); s.dots([(9,12),(10,12),(8,13),(8,14)],W); s.one(14,9,a).one(15,8,a)
s=C('moon','The Moon','Characters',5); a,b='F7E08C','D9BC58'; s.rows(3,[4,7,8,9,10,10,11,11,11,11,11,11,11,11,10,10,9,8,7,4],a); [s.box(x,y,w,h,b) for x,y,w,h in ((8,6,3,3),(19,8,2,2),(6,14,2,2),(18,17,4,3),(11,19,2,2))]; s.bar(3,5,12,K); s.rows(16,[1],K); s.dots([(22,3),(23,2),(24,3),(23,4),(3,22),(4,21),(5,22),(4,23)],W); s.one(26,14,W).one(1,6,W)
KT='o=\'\'\'package com.lifetracker.app.engine\n\n/*\n * The cast: pixel animals, people and characters for a profile, drawn like Tsar and Jenica. 29 by 29 pixels, a letter for each colour.\n * The phone and the computer show the very same ones. Made by tools/cast.py, so change them there.\n */\n\n/** One of them. [rows]: pixel by pixel, a dot is empty. */\nclass Portrait(val id: String, val label: String, val group: String, colors: String, art: String) {\n    val colors: Map<Char, Long> = colors.split(\' \').mapIndexed { i, c -> \'a\' + i to "FF$c".toLong(16) }.toMap(); val rows: List<String> = art.split(\'/\').map { it.padEnd(SIDE, \'.\') }\n    companion object { const val SIDE = 29 } }\n/** All of them, in the order in which they are shown. */\nval PORTRAITS: List<Portrait> by lazy { listOf(\n\'\'\'\nL=[]\nfor s in CAST:\n    cs=[]; \n    for y in range(29):\n        for x in range(29):\n            c=s.p.get((x,y)); \n            if c and c not in cs: cs.append(c)\n    rows=[\'\'.join(\'abcdefghijklmnopqrstuvwxyz\'[cs.index(s.p[(x,y)])] if (x,y) in s.p else \'.\' for x in range(29)).rstrip(\'.\') for y in range(29)]\n    L.append(f\'    Portrait("{s.id}", "{s.label}", "{s.group}", "{" ".join(cs)}",\\n        "{"/".join(rows)}")\')\no+=\',\\n\'.join(L)+\'\'\') }\nprivate val PORTRAIT_BY by lazy { PORTRAITS.associateBy { it.id } }\nfun portrait(id: String): Portrait? = PORTRAIT_BY[id]\n\'\'\'\n\n'
if __name__=='__main__' and __import__('sys').argv[1:]==['kt']:
    import pathlib; ns={'CAST':CAST}; exec(KT,ns); (pathlib.Path(__file__).resolve().parent.parent/'app/src/main/java/com/lifetracker/app/engine/Portraits.kt').write_text(ns['o'],'utf8',newline='\n')
elif __name__=='__main__':
    TONES=[(107,75,216),(36,104,216),(11,124,147),(30,127,75),(122,106,0),(180,84,26),(192,57,47),(185,38,96),(139,63,214),(84,100,95),(35,41,79),(123,74,43)]
    n=9; r=(len(CAST)+n-1)//n; z=5; out=Image.new('RGB',(n*165,r*165),(24,26,32))
    for i,s in enumerate(CAST):
        t=TONES[s.tone%len(TONES)]; im=Image.new('RGB',(37,37),(24,26,32))
        for y in range(37):
            for x in range(37):
                if (x-18)**2+(y-18)**2<=18.4**2: im.putpixel((x,y),t)
        for (x,y),c in s.p.items():
            X,Y=x+4,y+5+ (3 if s.group!='Animals' else 0)
            if (X-18)**2+(Y-18)**2<=18.4**2: im.putpixel((X,Y),tuple(int(c[k:k+2],16) for k in (0,2,4)))
        out.paste(im.resize((148,148),0),(i%n*165+8,i//n*165+8))
    out.save('cast.png'); print(len(CAST),len({id(s) for s in CAST}),max(len(set(s.p.values())) for s in CAST))
