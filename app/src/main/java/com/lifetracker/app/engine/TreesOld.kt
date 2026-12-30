package com.lifetracker.app.engine

/** How the trees stood before 2.4: mission, then one focus a line as id, line, x, y, days and what it is tied to. A flight that began on them is replayed on them, so that nobody loses a landing. Texts and effects come from [TREES]. */
val OLD_LAYOUT = """
= sleep
root R 9 0 3
eve A 2 1 4 +root !mor
mor B 8 1 4 +root !eve
dock A 1 2 5 +eve
dim A 3 2 6 +eve
cave M 5 2 3 /eve /mor
feet B 7 2 5 +mor
light B 9 2 6 +mor
clos A 1 3 4 +dock
fri A 3 3 4 +dim
jet B 7 3 4 +feet
nap B 9 3 4 +light
hour A 2 4 6 +clos +fri
cold B 8 4 6 +jet +nap
none A 2 5 8 +hour
wild B 8 5 8 +cold
fall A 2 6 9 +clos +fri +none +hour
sunr B 8 6 9 +jet +nap +wild +cold
come C 12 1 3 +root
cof C 11 2 5 +come !holi
holi C 13 2 10 +come !cof
move C 12 3 5 /cof /holi side
worr D 16 1 4 +root
rule D 15 2 5 +worr
only D 17 2 5 +worr
quie D 16 3 6 +rule +only side
trip D 14 4 5 /move /quie
late M 5 7 6 /fall /sunr m
test M 14 7 7 /move /quie m
runs M 9.5 8 14 +late +test m
smal R 5 4 3
= screen
real R 8 0 3
cut A 1 1 5 +real !fenc
fenc B 7 1 5 +real !cut
itch A 0 2 5 +cut
grey A 2 2 4 +cut
two B 6 2 5 +fenc
nois B 8 2 4 +fenc
brow A 0 3 5 +itch +grey
bore A 2 3 5 +grey
earn B 6 3 5 +two +nois
home B 8 3 5 +nois
door M 4 2 4 /cut /fenc
morn A 1 4 6 +brow +bore
sing B 7 4 6 +earn +home
week A 1 5 8 +morn
numb B 7 5 8 +sing
sile A 1 6 9 +brow +bore +week +morn
gate B 7 6 9 +earn +home +numb +sing
hand C 11 1 4 +real
list C 10 2 4 +hand
make C 12 2 6 +hand
page C 11 3 6 +list +make side
eyes D 15 1 4 +real
call D 14 2 5 +eyes
tell D 16 2 3 +eyes
out D 15 3 5 /call /tell side
quiz D 13 4 5 /page /out
sund M 4 7 7 /sile /gate m
trav M 13 7 7 /page /out m
tool M 8.5 8 14 +sund +trav m
smal R 4.5 4 3
= body
base R 8 0 3
dail A 2 1 5 +base !bigd
bigd B 8 1 5 +base !dail
same A 1 2 5 +dail
floo A 3 2 5 +dail
plan B 7 2 4 +bigd
warm B 9 2 5 +bigd
step M 5 2 6 /dail /bigd
wet A 1 3 5 +same
mile A 3 3 5 +floo
heav B 7 3 5 +plan
rest B 9 3 4 +warm
twic A 2 4 6 +wet +mile
four B 8 4 6 +heav +rest
hund A 2 5 9 +twic
test B 8 5 9 +four
iron A 2 6 9 +wet +mile +hund +twic
peak B 8 6 9 +heav +rest +test +four
prot C 12 1 5 +base
brea C 11 2 4 +prot
wate C 13 2 4 +prot
cook C 12 3 5 +brea +wate side
bend D 16 1 4 +base
slee D 15 2 5 +bend
desk D 17 2 4 +bend
pain D 16 3 5 +slee +desk side
stai D 14 4 5 /cook /pain
frie M 5 7 6 /iron /peak m
holi M 14 7 7 /cook /pain m
last M 9.5 8 14 +frie +holi m
smal R 5 4 3
= food
look R 9 0 3
cook A 2 1 5 +look !same
same B 8 1 5 +look !cook
five A 1 2 5 +cook
list A 3 2 4 +cook
half M 5 2 4 /cook /same
turn B 7 2 5 +same
jars B 9 2 4 +same
deal A 1 3 5 +five
slow A 3 3 4 +list
swap B 7 3 5 +turn
free B 9 3 4 +jars
scra A 2 4 6 +deal +slow
weig B 8 4 6 +swap +free
gues A 2 5 8 +scra
road B 8 5 8 +weig
chef A 2 6 9 +deal +slow +scra +gues
orde B 8 6 9 +swap +free +weig +road
glas C 12 1 4 +look
bott C 11 2 5 +glas
swee C 13 2 6 +glas
thir C 12 3 4 +bott +swee side
last D 16 1 5 +look
plen D 15 2 5 +last
feel D 17 2 5 +last
joy D 16 3 4 +plen +feel side
visi D 14 4 5 /thir /joy
bod M 5 7 6 /chef /orde m
tabl M 14 7 7 /thir /joy m
norm M 9.5 8 14 +bod +tabl m
smal R 5 4 3
= run
walk R 8 0 3
slow A 2 1 5 +walk !fast
fast B 8 1 5 +walk !slow
nose A 1 2 5 +slow
path A 3 2 5 +slow
four M 5 2 5 /slow /fast
stri B 7 2 4 +fast
easy B 9 2 5 +fast
hour A 1 3 6 +nose
rain A 3 3 4 +path
hill B 7 3 5 +stri
time B 9 3 5 +easy
back A 2 4 6 +hour +rain
mile B 8 4 6 +hill +time
fuel A 2 5 8 +back
pace B 8 5 8 +mile
far A 2 6 9 +hour +rain +back +fuel
race B 8 6 9 +hill +time +mile +pace
core C 12 1 4 +walk
legs C 11 2 5 +core
hips C 13 2 4 +core
jump C 12 3 5 +legs +hips side
feet D 16 1 4 +walk
slee D 15 2 5 +feet
pain D 17 2 5 +feet
ten D 16 3 4 +slee +pain side
grou D 14 4 5 /jump /ten
joy M 5 7 6 /far /race m
trav M 14 7 7 /jump /ten m
life M 9.5 8 14 +joy +trav m
smal R 5 4 3
= lift
form R 9 0 3
heav A 2 1 5 +form !volu
volu B 8 1 5 +form !heav
book A 1 2 4 +heav
brac A 3 2 5 +heav
warm M 5 2 4 /heav /volu
slow B 7 2 5 +volu
even B 9 2 5 +volu
smal2 A 1 3 5 +book
deep A 3 3 5 +brac
full B 7 3 5 +slow
pump B 9 3 4 +even
wave A 2 4 6 +smal2 +deep
week B 8 4 6 +full +pump
sing A 2 5 8 +wave
fail B 8 5 8 +week
max A 2 6 9 +smal2 +deep +wave +sing
see B 8 6 9 +full +pump +week +fail
prot C 12 1 5 +form
four C 11 2 5 +prot
carb C 13 2 4 +prot
enou C 12 3 6 +four +carb side
slee D 16 1 5 +form
mobi D 15 2 4 +slee
walk D 17 2 5 +slee
ligh D 16 3 4 +mobi +walk side
part D 14 4 5 /enou /ligh
teac M 5 7 6 /max /see m
dele M 14 7 7 /enou /ligh m
stro M 9.5 8 14 +teac +dele m
smal R 5 4 3
= study
clea R 8 0 3
long A 2 1 5 +clea !shor
shor B 8 1 5 +clea !long
door A 1 2 4 +long
next A 3 2 4 +long
away M 5 2 5 /long /shor
goal B 7 2 4 +shor
paus B 9 2 4 +shor
deep A 1 3 6 +door
hard A 3 3 5 +next
scor B 7 3 5 +goal
mix B 9 3 5 +paus
two A 2 4 6 +deep +hard
eigh B 8 4 6 +scor +mix
monk A 2 5 8 +two
fift B 8 5 8 +eigh
flow A 2 6 9 +deep +hard +two +monk
rhyt B 8 6 9 +scor +mix +eigh +fift
clos C 12 1 4 +clea
card C 11 2 5 +clos
expl C 13 2 4 +clos
test C 12 3 5 +card +expl side
desk D 16 1 3 +clea
plan D 15 2 4 +desk
ritu D 17 2 4 +desk
air D 16 3 4 +plan +ritu side
sund D 14 4 5 /test /air
rest M 5 7 6 /flow /rhyt m
nois M 14 7 7 /test /air m
mast M 9 8 14 +rest +nois m
smal R 5 4 3
= mind
note R 9 0 3
doit A 2 1 5 +note !noti
noti B 8 1 5 +note !doit
list A 1 2 4 +doit
morn A 3 2 5 +doit
out M 5 2 4 /doit /noti
name B 7 2 5 +noti
brea B 9 2 4 +noti
week A 1 3 5 +list
face A 3 3 6 +morn
doub B 7 3 6 +name
kind B 9 3 4 +brea
hard A 2 4 6 +week +face
sit B 8 4 6 +doub +kind
give A 2 5 8 +hard
stor B 8 5 8 +sit
live A 2 6 9 +week +face +hard +give
free B 8 6 9 +doub +kind +sit +stor
hell C 12 1 4 +note
than C 11 2 4 +hell
hone C 13 2 5 +hell
frie C 12 3 5 +than +hone side
move D 16 1 4 +note
slee D 15 2 5 +move
feed D 17 2 5 +move
calm D 16 3 5 +slee +feed side
less D 14 4 5 /frie /calm
pass M 5 7 6 /live /free m
dark M 14 7 7 /frie /calm m
clea M 9.5 8 14 +pass +dark m
smal R 5 4 3
= quit
coun R 8 0 3
clea A 2 1 6 +coun !step
step B 8 1 6 +coun !clea
bin A 1 2 4 +clea
tell A 3 2 4 +clea
wait M 5 2 5 /clea /step
firs B 7 2 5 +step
auto B 9 2 5 +step
wave2 A 1 3 6 +bin
nigh A 3 3 5 +tell
few B 7 3 6 +firs
day0 B 9 3 5 +auto
dang A 2 4 6 +wave2 +nigh
two0 B 8 4 6 +few +day0
offe A 2 5 8 +dang
fort B 8 5 8 +two0
none A 2 6 9 +wave2 +nigh +dang +offe
last2 B 8 6 9 +few +day0 +two0 +fort
hour C 12 1 4 +coun
hung C 11 2 4 +hour
rout C 13 2 5 +hour
if C 12 3 5 +hung +rout side
hand D 16 1 4 +coun
body D 15 2 5 +hand
rewa D 17 2 4 +hand
joy2 D 16 3 5 +body +rewa side
slip D 14 4 5 /if /joy2
lett M 5 7 6 /none /last2 m
hard2 M 14 7 7 /if /joy2 m
forg M 9.5 8 14 +lett +hard2 m
smal R 5 4 3
= reset
here R 8 0 2
smll A 2 1 4 +here !hold
hold B 8 1 4 +here !smll
same2 A 1 2 4 +smll
one A 3 2 4 +smll
air2 M 5 2 4 /smll /hold
sit2 B 7 2 4 +hold
ask B 9 2 4 +hold
five2 A 3 3 5 +one
nice A 1 3 4 +same2
date B 7 3 5 +sit2
true2 B 9 3 4 +ask
half2 A 2 4 5 +nice +five2
back2 B 8 4 5 +date +true2
full2 A 2 5 7 +half2
prom B 8 5 7 +back2
stan A 2 6 8 +nice +five2 +half2 +full2
hand2 B 8 6 8 +date +true2 +back2 +prom
eat C 12 1 3 +here
walk2 C 11 2 4 +eat
bed2 C 13 2 4 +eat
week2 C 12 3 5 +walk2 +bed2 side
corn D 16 1 3 +here
mail D 15 2 4 +corn
bag D 17 2 4 +corn
list2 D 16 3 5 +mail +bag side
plan2 D 14 4 4 /week2 /list2
warn M 5 7 6 /stan /hand2 m
wint M 14 7 6 /week2 /list2 m
land M 9.5 8 12 +warn +wint m
smal R 5 4 2
= social
list3 R 9 0 3
deep3 A 2 1 5 +list3 !wide
wide B 8 1 5 +list3 !deep3
reme A 1 2 4 +deep3
voic A 3 2 5 +deep3
lunc M 5 2 5 /deep3 /wide
name3 B 7 2 4 +wide
regu B 9 2 5 +wide
firs3 A 1 3 5 +reme
hard3 A 3 3 5 +voic
circ B 7 3 5 +name3
host B 9 3 5 +regu
sorr A 2 4 6 +firs3 +hard3
link B 8 4 6 +circ +host
stay A 2 5 8 +sorr
grou3 B 8 5 8 +link
clos3 A 2 6 9 +firs3 +hard3 +sorr +stay
netw B 8 6 9 +circ +host +link +grou3
ques C 12 1 4 +list3
paus3 C 11 2 4 +ques
advi C 13 2 5 +ques
mirr C 12 3 5 +paus3 +advi side
eyes3 D 16 1 4 +list3
comp D 15 2 4 +eyes3
no3 D 17 2 5 +eyes3
reje D 16 3 5 +comp +no3 side
phon3 D 14 4 5 /mirr /reje
alon M 5 7 6 /clos3 /netw m
crow M 14 7 7 /mirr /reje m
home3 M 9.5 8 14 +alon +crow m
smal R 5 4 3
= exam
map3 R 8 0 2
brea2 A 2 1 5 +map3 !weak
weak B 8 1 5 +map3 !brea2
page3 A 1 2 5 +brea2
gaps A 3 2 4 +brea2
hour3 M 5 2 5 /brea2 /weak
why B 7 2 5 +weak
help B 9 2 4 +weak
roun A 1 3 6 +page3
spac A 3 3 5 +gaps
oral B 7 3 5 +why
yell B 9 3 5 +help
mixe A 2 4 6 +roun +spac
errs B 8 4 6 +oral +yell
thir2 A 2 5 7 +mixe
nore B 8 5 7 +errs
whol A 2 6 8 +roun +spac +mixe +thir2
gree B 8 6 8 +oral +yell +errs +nore
old C 12 1 4 +map3
mark C 11 2 4 +old
cloc C 13 2 5 +old
mock C 12 3 6 +mark +cloc side
slee3 D 16 1 4 +map3
brea3 D 15 2 4 +slee3
move3 D 17 2 4 +slee3
calm3 D 16 3 5 +brea3 +move3 side
grou4 D 14 4 5 /mock /calm3
rest3 M 5 7 5 /whol /gree m
day3 M 14 7 6 /mock /calm3 m
goal3 M 9.5 8 12 +rest3 +day3 m
smal R 5 4 2
= skill
tast R 9 0 3
cour A 2 1 5 +tast !buil
buil B 8 1 5 +tast !cour
nots A 1 2 4 +cour
nogo A 3 2 4 +cour
trai M 5 2 5 /cour /buil
ugly B 7 2 5 +buil
stuc B 9 2 5 +buil
exer A 1 3 6 +nots
twis A 3 3 5 +nogo
show B 7 3 5 +ugly
copy B 9 3 5 +stuc
quiz2 A 2 4 6 +exer +twis
clie B 8 4 6 +show +copy
hard5 A 2 5 8 +quiz2
dead2 B 8 5 8 +clie
cert A 2 6 9 +exer +twis +quiz2 +hard5
mast2 B 8 6 9 +show +copy +clie +dead2
smal3 C 12 1 4 +tast
slow2 C 11 2 5 +smal3
edge C 13 2 5 +smal3
reco C 12 3 5 +slow2 +edge side
beli D 16 1 4 +tast
blog D 15 2 5 +beli
crew2 D 17 2 5 +beli
help3 D 16 3 5 +blog +crew2 side
plat D 14 4 5 /reco /help3
play2 M 5 7 6 /cert /mast2 m
stag M 14 7 7 /reco /help3 m
part2 M 9.5 8 14 +play2 +stag m
smal R 5 4 3
= words
ten2 R 8 0 3
read2 A 2 1 5 +ten2 !writ
writ B 8 1 5 +ten2 !read2
near A 1 2 4 +read2
drop A 3 2 4 +read2
hour5 M 5 2 5 /read2 /writ
noed B 7 2 5 +writ
look2 B 9 2 4 +writ
thic A 1 3 6 +near
penc A 3 3 5 +drop
shap B 7 3 6 +noed
true3 B 9 3 5 +look2
fift2 A 2 4 6 +thic +penc
stor2 B 8 4 6 +shap +true3
essa A 2 5 8 +fift2
thou B 8 5 8 +stor2
libr A 2 6 9 +thic +penc +fift2 +essa
auth B 8 6 9 +shap +true3 +stor2 +thou
desk2 C 12 1 4 +ten2
slow3 C 11 2 4 +desk2
diar C 13 2 5 +desk2
walk5 C 12 3 4 +slow3 +diar side
quot D 16 1 3 +ten2
club D 15 2 5 +quot
lett2 D 17 2 5 +quot
alou D 16 3 5 +club +lett2 side
noph D 14 4 5 /walk5 /alou
reR M 5 7 6 /libr /auth m
block M 14 7 7 /walk5 /alou m
logb M 9.5 8 14 +reR +block m
smal R 5 4 3
= morning
time2 R 9 0 3
move2 A 2 1 5 +time2 !thin
thin B 8 1 5 +time2 !move2
wate2 A 1 2 4 +move2
clot A 3 2 4 +move2
nofe M 5 2 5 /move2 /thin
thre B 7 2 4 +thin
brew B 9 2 4 +thin
outs A 1 3 5 +wate2
cold2 A 3 3 5 +clot
firs5 B 7 3 6 +thre
grat B 9 3 4 +brew
hour6 A 2 4 6 +outs +cold2
page2 B 8 4 6 +firs5 +grat
rain2 A 2 5 8 +hour6
dawn B 8 5 8 +page2
athl A 2 6 9 +outs +cold2 +hour6 +rain2
mona B 8 6 9 +firs5 +grat +page2 +dawn
eve2 C 12 1 4 +time2
kitc C 11 2 4 +eve2
alar C 13 2 5 +eve2
jobs C 12 3 4 +kitc +alar side
curt D 16 1 3 +time2
dayl D 15 2 5 +curt
warm2 D 17 2 4 +curt
week5 D 16 3 5 +dayl +warm2 side
nosn D 14 4 5 /jobs /week5
slow5 M 5 7 6 /athl /mona m
late2 M 14 7 7 /jobs /week5 m
sunr2 M 9.5 8 14 +slow5 +late2 m
smal R 5 4 3
= money
seen R 8 0 3
save2 A 2 1 5 +seen !plan5
plan5 B 8 1 5 +seen !save2
rest5 A 1 2 5 +save2
name5 A 3 2 4 +save2
cash M 5 2 4 /save2 /plan5
week6 B 7 2 5 +plan5
enve B 9 2 5 +plan5
more A 1 3 5 +rest5
safe A 3 3 6 +name5
zero B 7 3 5 +week6
mont B 9 3 5 +enve
half5 A 2 4 6 +more +safe
pric B 8 4 6 +zero +mont
bare A 2 5 8 +half5
exac B 8 5 8 +pric
vaul A 2 6 9 +more +safe +half5 +bare
ledg B 8 6 9 +zero +mont +pric +exac
nigh2 C 12 1 5 +seen
lis2 C 11 2 4 +nigh2
mail2 C 13 2 4 +nigh2
noim C 12 3 5 +lis2 +mail2 side
subs D 16 1 4 +seen
call2 D 15 2 5 +subs
owe2 D 17 2 5 +subs
cut2 D 16 3 5 +call2 +owe2 side
home5 D 14 4 5 /noim /cut2
gift M 5 7 6 /vaul /ledg m
sale M 14 7 7 /noim /cut2 m
rich M 9.5 8 14 +gift +sale m
smal R 5 4 3
= home
look5 R 9 0 3
ten5 A 2 1 5 +look5 !room2
room2 B 8 1 5 +look5 !ten5
sink A 1 2 4 +ten5
twom A 3 2 5 +ten5
bed5 M 5 2 4 /ten5 /room2
from B 7 2 5 +room2
thrb B 9 2 5 +room2
even2 A 1 3 5 +sink
wash A 3 3 5 +twom
floo2 B 7 3 5 +from
hold2 B 9 3 5 +thrb
deep5 A 2 4 6 +even2 +wash
fast5 B 8 4 6 +floo2 +hold2
insp A 2 5 8 +deep5
whol2 B 8 5 8 +fast5
ship A 2 6 9 +even2 +wash +deep5 +insp
done2 B 8 6 9 +floo2 +hold2 +fast5 +whol2
one2 C 12 1 4 +look5
year C 11 2 4 +one2
into C 13 2 5 +one2
wall C 12 3 5 +year +into side
team D 16 1 4 +look5
list5 D 15 2 4 +team
musi D 17 2 4 +team
game D 16 3 5 +list5 +musi side
repa D 14 4 5 /wall /game
cosy M 5 7 6 /ship /done2 m
visi2 M 14 7 7 /wall /game m
crui M 9.5 8 14 +cosy +visi2 m
smal R 5 4 3
= free
see2 R 8 0 3
mend A 2 1 5 +see2 !feed2
feed2 B 8 1 5 +see2 !mend
caus A 1 2 4 +mend
easi A 3 2 5 +mend
line2 M 5 2 5 /mend /feed2
more2 B 7 2 5 +feed2
time5 B 9 2 4 +feed2
repl A 1 3 5 +caus
bad2 A 3 3 5 +easi
deep7 B 7 3 6 +more2
push B 9 3 5 +time5
root2 A 2 4 6 +repl +bad2
twoo B 8 4 6 +deep7 +push
nomo A 2 5 8 +root2
peak3 B 8 5 8 +twoo
even5 A 2 6 9 +repl +bad2 +root2 +nomo
peak2 B 8 6 9 +deep7 +push +twoo +peak3
bedt C 12 1 5 +see2
wind C 11 2 4 +bedt
wake2 C 13 2 5 +bedt
rhyt2 C 12 3 5 +wind +wake2 side
tell2 D 16 1 4 +see2
join D 15 2 5 +tell2
than5 D 17 2 4 +tell2
give2 D 16 3 5 +join +than5 side
less2 D 14 4 5 /rhyt2 /give2
new2 M 5 7 6 /even5 /peak2 m
stor5 M 14 7 7 /rhyt2 /give2 m
wing M 9.5 8 14 +new2 +stor5 m
smal R 5 4 3
"""
