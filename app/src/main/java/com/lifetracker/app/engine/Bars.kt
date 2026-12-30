package com.lifetracker.app.engine

import kotlin.math.*

/*
 * What counts as a held day, for every single focus, and the small version for a hard day. One line each:
 *   id who | held when | enough when
 * who: the number in the log that answers by itself (BED~15: up to 15 minutes later still counts), T for the timer, - for your own word.
 * {5>10} climbs: 5 on the first held day of the focus, 10 on its last.
 */
private const val BARS = """
= sleep
root - | Both times written down before noon | Only the time you got up
eve BED~15 | Lights off by your hour | Within 30 min of your hour
mor WAKE~15 | Up within 15 min of your hour | Up within 45 min, then straight to the window
come - | Last big meal 3 h before lights off | A light meal, 2 h before
worr - | 3 lines on paper, 2 h before bed: worry, first step, when | One worry, one step
dock - | The phone charges outside the bedroom before lights off | It charges out of reach of the bed
dim - | Dim lamp and no screen for the last {30>60} min | The last 15 min
cave - | Aired for 10 min, dark, no clock in sight | Curtains closed
feet - | Out of bed within 2 min of the first ring | Before the second ring
light - | 10 min outside before ten, 20 min on grey days | 5 min at an open window
cof - | Last caffeine by noon. From two cups up, one less every second day | Last one by two
holi - | 0 mg. If you drink three or more a day, halve it for 3 days first | One small cup before ten
rule - | Up after about 20 min awake, back only when sleepy | Sit up and read one page
only - | In bed only to sleep, every time | No phone in bed
clos - | Bag packed and laptop shut by nine | Bag packed
fri BED~60 | Friday and Saturday within 60 min of your time | Within 90 min
jet WAKE~60 | Saturday and Sunday up within 60 min of your time | Within 90 min
nap - | No nap after three, 20 min at most with an alarm | Lie down 10 min without sleeping
move EXER | 30 min of movement, over 3 h before bed | A 15 min walk before dinner
quie T | Breathing with the lights off for {5>10} min | 10 slow breaths
hour - | The evening starts {30>60} min earlier | 30 min earlier
cold T | Alarm to daylight, water and clothes in 15 min | In 30 min
trip - | The same 3 things on every night, at home too | One of the three
none BED~0 | Lights off by your hour, 0 min late | 10 min late at most
wild WAKE~15 | Up within 15 min of your hour, no nap, normal bedtime | Within 30 min
fall BED~15 | Lights off within 15 min of your hour, the evening in its usual order | Within 30 min
sunr WAKE~15 | Up at the first ring or before, within 15 min of your hour | Within 30 min
late WAKE~60 | After a late night, up within 60 min of your time | Within 90 min
test BED~45 | Bed and wake both within 45 min of your times | One of the two
runs SLEEP | Your sleep target reached, nothing else to do | Within 30 min of it
smal - | One rule of your choice | The same rule, half of it
= screen
real - | Yesterday's total confirmed or typed in | Look at it once
cut - | 0 min in the three deleted apps | Not reinstalled
fenc - | Only inside 2 windows, {45>30} min each | Only one opening outside
itch - | Say it out loud 5 times, tick each one | 2 times
grey - | Black and white from morning to night | Until six
hand - | The other thing picked up first, 3 times | Once
door PHONE | Under your limit | Under your usual
two T | 2 windows of 20 min each, timer on | One timer kept
nois - | Every app that isn't a person is silent. 10 apps on day one, all by day three | One app silenced
eyes - | Phone out of sight at every meal and talk | At one meal
bore T | One wait of 10 min with nothing in your hands | 3 min
brow - | 0 visits to the three sites in the browser | One, closed at once
list - | One thing from your ten, 20 min | 5 min
make T | 20 min of making something | 5 min
earn - | First window only after the most important thing is done | Not before ten
home - | Phone in its place at home, except in your windows | In its place during meals
call - | One call of 5 min or more | A voice message
tell - | Two numbers told to one person | Written down for yourself
morn - | No feed before noon, on any screen | None before ten
page - | {10>30} pages on paper | 5 pages
sing - | One window of 30 min, after six | 45 min
out SOCIAL | 60 min with somebody, no filming | 20 min
week - | One day a week offline; other days 0 min of feeds | Half a day offline
quiz - | Reason written before every opening, 3 words are enough | Before the first one
numb PHONE | Half of your target, first look after your window opens | Under your target
sile PHONE | 0 min in the three apps, under your limit | Under your limit
gate PHONE | 0 openings outside your window | One, under a minute
sund PHONE | Sunday 0 min of feeds; other days under your limit | Under 15 min on Sunday
trav - | Every wait of the day without the phone | One wait
tool PHONE | Under your limit without looking at the limit | Within 15 min of it
smal - | One chosen hour with 0 min | 20 min
= body
base T | 10 min of movement and one sentence | 5 min
dail - | {10>20} min of movement | 7 min
bigd - | Training on your 3 days, 30 min of walking on the others | 10 min of walking
onfo STEPS | Your steps for today | Your usual
prot PROTEIN | Your protein for today | Your usual
bend T | 10 min: hips, back, shoulders, 1 min each side | 3 min, hips only
same - | Started within 15 min of your time, moving 2 min later | Any time today
floo - | 3 rounds of push-ups, squats and plank, each to the first slow one | 1 round
plan - | Exercises, sets and weights written before you start | Only the first exercise
warm T | 10 min of warm-up, last set half your weight | 5 min
step STEPS | Your step target | 80% of it
desk - | Up once in every hour you sit, at least 6 times | 3 times
brea - | Breakfast within 2 h of getting up, with 20 g of protein | A yoghurt or two eggs
wate WATER | Your water target, half of it before two | Half of it
slee SLEEP | Your sleep target | Within 45 min of it
wet T | 10 min outside, whatever the weather | 5 min inside
mile - | One more repetition, minute or kilo than on this day last week | The same as last week
heav - | Every set stopped with 2 left | Lighter, stopped with 4 left
rest - | No training, 8 h in bed, 20 min of walking | No training
erra - | Every way under 2 km on foot | One of them
hill2 - | Every floor on foot, up to the sixth | Down on foot
cook - | One cooked meal waiting in the fridge | Boiled eggs or beans waiting
pain - | Half the weight, full movement, pain noted from 0 to 10. From 5 up you stop and get it checked | Noted and rested
twic - | 20 min in the morning, 10 in the evening | One of the two
four - | A fourth training of 30 min | 15 min
dist - | 2 stops on foot, there and back | 1 stop
stai - | All stairs, plus one stop on foot | Stairs up
hund - | {35>100} push-ups, in as many parts as you like. On your knees counts | A third of today's number
test - | One mark from last week beaten by the smallest step | The same mark again
snow STEPS | Your step target, 9 days without a gap | 70% of it
iron EXER | Your 20 min, without a reminder | 10 min
peak - | The day as planned, training or rest | Half the session
wand T | One walk without a plan, 30 min or more | 15 min
frie - | One session a week with somebody | Tell somebody when you train
holi - | 20 min with nothing but a floor | 7 min
last - | You moved, any way you like, 20 min | 10 min
smal - | To the corner in your shoes | Shoes on
= food
look - | A picture of everything you eat | Of two meals
glas - | 300 ml within 15 min of getting up | A few mouthfuls
last - | Kitchen closed 3 h before bed | 2 h before
bott WATER | Your water target by six in the evening | By bedtime
swee - | 0 sweet drinks. If it was three a day, one less every second day | One, small
plen - | Two real meals before three | One
feel - | One word before eating from a packet | One word afterwards
thir - | A glass and 10 min before every snack. Still hungry? Eat | Before one snack
half - | Half the plate vegetables at the main meal | A handful
joy - | Something sweet on a plate, sitting, 10 min | Sitting down
cook - | One meal from your own pan | Toast and eggs count
same - | Breakfast and lunch from your plan | One of them
visi - | Only fruit and nuts in sight | The bowl filled
five - | One dish from your list of five | Half the recipe, the rest bought
list - | Bought only from the list, after eating | 3 things on a list
turn - | This week's one change kept | At one meal
jars - | Tomorrow's breakfast and lunch ready tonight | Breakfast only
deal - | The ingredients for your 10 min dish are at home | You know what the dish is
slow T | Every meal at a table, 15 min, no screen | One meal
swap - | 3 swaps in place | 1 swap
free - | Free meal chosen in the morning, once a week | Chosen before you sit down
scra - | Nothing with more than 5 ingredients | One exception
weig T | One plate as planned, 10 min before seconds. Still hungry? Take them | Seconds without waiting, but sitting
gues - | Cooked for somebody twice a week, for yourself on the others | A tea and something small
road - | Your order kept at the hardest meal away from home | At the next meal
chef - | A meal from what is there, protein target reached | Something simple
orde - | Eaten as decided, the day logged | Two of three meals
bod - | Stopped when full at every meal | At one meal
tabl - | The feast enjoyed, the next meal normal, nothing skipped to make up for it | The next meal normal
norm - | Three meals, logged, no plan | Two
smal - | One meal you're happy with | A piece of fruit
= run
walk T | {15>20} min: run two or three, walk one | 10 min of walking
feet T | 2 min soles and calves, twice | Once
slow T | {20>30} min at a pace where you can speak a full sentence | 10 min of walking
core T | 10 min: plank, side plank, bridge | 3 min
slee SLEEP | Your sleep target | Within 45 min
pain - | Every ache from 1 to 10. From 4 up you walk, from 6 up you rest and get it checked | One number
nose - | The whole easy run with the mouth closed | The first 5 min
legs - | 30 lunges and 30 calf raises every second day | 10 and 10
hips T | 5 min after the run | 2 min
ten - | The week at most 10% above the last | Shorter than planned is fine
path - | One street or path you haven't run | A new corner
four - | Run on your 4 days, 20 min on your feet on the others | 10 min
jump T | 5 min of rope or stairs, 3 times a week, balance on the others | 1 min on each leg
rain T | Out in any weather, 10 min minimum | Shoes on, to the corner
hour T | Longest run of last week plus 10 min, once; easy on the others | The same length as last week
easy - | A minute per km slower than your usual pace | Run and walk
stri - | 6 strides of 20 s, relaxed, full rest between | 3
fast - | One hard run: 3 x 5 min, 2 min of walking between; others easy | 2 x 3 min
time - | 5 km timed once in 10 days; easy on the others | 3 km without a watch
hill - | 8 times up 30 s, walk down, once a week | 4 times
grou - | One run a week with somebody faster | One with anybody
back T | The day after the long run: 20 min, very slow | 15 min of walking
mile - | 5 x 1,000 m, 2 min of walking between, once a week | 3 times
fuel - | On runs over 60 min: drink every 20 min, eat after 40 | Drink once
pace - | 1 km within 5 s of your goal pace, twice a week | Within 15 s
far - | Your distance from day one, at an easy pace | 80% of it
race - | Rest the day before, then 5 km with everything | 5 km at an even pace
joy - | Two runs a week without a watch | One
trav T | A run on the first morning away, 15 min | A walk around the new place
life - | You ran on your days | You moved on them
smal - | Once around the block | To the corner
= lift
form - | One set filmed and compared | One set watched in a mirror
prot PROTEIN | Your protein for today | Your usual
heav - | 4 lifts, 3 sets of 5, stopped with 2 left | 2 lifts
volu - | Each muscle twice a week, 3 sets of 12, stopped with 2 left | 1 set each
slee SLEEP | Your sleep target | Within 45 min
four - | 4 meals with 20 g of protein or more | 3
carb - | A full portion 1 to 3 h before training | A banana
book - | Every set written within a minute | The heaviest one
brac - | A breath and a tight middle before each heavy repetition | In the first set
slow - | 3 s down in every repetition | In the last set
even - | The skipped exercise first | One set of it
mobi T | 8 min: shoulders, hips, ankles | 3 min
walk STEPS | Your step target on rest days, 80% on training days | Half of it
enou - | 3 full meals and a snack | 3 meals
smal2 - | The smallest plate added once every repetition was clean | The same weight again
deep - | Full distance in every repetition, 10% less weight if needed | In half of the sets
warm - | 4 lighter sets: empty, 40, 60, 80% | 2
full - | To the first slow repetition, then one more. Never on squat or press without a rack | To the first slow one
pump - | An exercise stuck for 3 weeks replaced | You know which one it is
ligh - | Half the weight, all exercises, one week | Half the exercises
wave - | Heavy, light, medium in turn, light at 60% | The light one
part - | One training a week with somebody watching | A video sent to somebody
week - | One set more for each muscle than last week | The same as last week
sing - | 5 singles at about 90%, once a week, with a spotter | 3 singles at 80%
fail - | Last set to the end, only on machines or with safety bars | Stopped with 1 left
max - | The planned day for your number, or rest for it | Half the session
see - | Your week of training done as written | Two of the sessions
dele T | 20 min without equipment | 10 min
teac - | One lift shown to somebody, once a week | One tip
stro PROTEIN | Training on training days, protein reached | One of the two
smal - | 3 sets with the empty bar | 1 set
= study
clea - | Clear head from 1 to 5, at ten, three and eight | Once
desk - | Only things for this task on the desk | The phone gone from it
door - | One block in which nobody could reach you | 30 min
clos - | Every page said back in one sentence | Every third page
plan - | 3 things for tomorrow on one card | 1 thing
ritu T | The same 3 moves, first line within 3 min | The first line
away - | Phone in another room for the whole block | In a bag, silent
card - | {5>10} new questions, yesterday's answered | 3
expl T | One thing out loud in 2 min, no technical term | In one sentence
air T | 10 min outside before the hardest thing | 2 min at the window
long T | One block of {50>90} min | 30 min
shor - | {2>4} rounds of 25 and 5 | 1 round
test - | 10 questions before reading the chapter | 3
deep T | The hardest thing in your best hour, 60 min | 20 min
hard - | 10 more min after the first urge, twice | Once, 5 min
goal - | One sentence before every round | Before the first
paus - | Breaks standing, no screen, every one | One of them
next - | Stopped mid-sentence, next step written | Next step written
scor - | 6 rounds on study days, 3 on the others | 2
two T | 2 blocks with 20 min of walking between | 1 block
sund T | 20 min on Sunday; 2 min of looking at the plan on the others | 1 min
eigh - | 8 rounds, last one over before seven | 5
mix - | A new subject after every second round | One change
monk - | No messages or news before the first block ends | First 30 min
fift - | {3>5} rounds of 50 and 10 | 2
flow - | One block, focus rated 7 or more | 45 min
rhyt - | All rounds you planned | Half of them
rest - | One free day a week, without guilt; planned on the others | A free evening
nois - | One round in a loud place | 15 min
mast STUDY | Your study target | Half of it
smal T | 10 min of the easiest task | Open the book
= mind
note - | One word and one reason | One word
doit - | 10 min of something you used to like | 2 min
out T | 20 min outside, nothing in your ears | 5 min
noti - | 3 stops of one breath, one thing named each time | 1
list - | One of your ten things | Read the list
morn - | Something nice within an hour of getting up | Within two
hell - | 5 min of talking with somebody | A voice message
move T | 15 min with quicker breath | 5 min
slee SLEEP | Your sleep target, no big decision after ten | Within 45 min
name - | One exact word, twice a day | Once
brea T | 5 min, in for 4, out for 6 | 10 breaths
feed PHONE | Under your phone limit | Under your usual
week - | One nice thing in the next 7 days, with a date | You know what it could be
face T | {5>10} min on what you avoid | 2 min: open it
than - | One person, one specific reason | Think it through in one sentence
hone - | One honest answer to "how are you" | Written for yourself
doub - | One thought, one piece of evidence against it | The thought written down
kind - | One hard sentence said again, kindly | Noticed once
calm T | {30>60} min without a purpose | 15 min
frie SOCIAL | 30 min with somebody | A call
hard - | One nice and one hard thing | The nice one
sit T | {5>15} min of sitting | 3 min
less - | One no, without a long reason | "I'll tell you tomorrow"
give - | One thing for somebody, 5 min or more | A kind message
stor T | 5 min described in words | 1 min. If it gets too much, stop and call somebody
live - | One thing worth telling, written down | One word
free - | One feeling seen coming and named | Named afterwards
pass - | One thing left at "good enough" | A small one
dark - | One thing from your bad-day list | Read the list
clea - | Day logged, one good thing in it | Day logged
smal - | Window, water, one message | Window
= quit
coun - | Every one written down within 5 min | The total in the evening
hour - | One circumstance changed today | You know which one
hand - | The same first move, every time it pulls | Once
hung - | All four checked before giving in | One of them
rout - | The usual start changed: way, seat or order | A few minutes later than usual
body T | 10 min out of breath | 2 min on the stairs
clea - | 0 today. Alcohol or medicine: this path stays closed and the app sends you to a doctor | You told somebody it's hard
step COUNTER | At or under today's number | Your usual, all counted
if - | 3 sentences read in the morning | 1
rewa - | Reward chosen in the morning, enjoyed in the evening | A small one
tell - | One word sent to one of the two | Typed, sent tomorrow
bin - | Nothing of it at home, in the bag or on the phone | One place cleared
wait T | {5>10} min before every decision | 3 min
firs - | First one 60 min later than last week, in steps of 15 | 15 min later
auto - | The one you enjoy least left out | You know which one
slip - | Reason written, straight on with the plan | One word
joy2 T | 15 min of what it was really for | 5 min
nigh - | Place, person and hands planned before five | One of the three
wave2 - | One urge timed from start to end | Noticed when it began
few - | Every one decided, sitting down | One of them
day0 - | 0 on your day; at your number on the others | Half on that day
dang - | 0, in the old place, with somebody. Never with alcohol or drugs | 0 today, somewhere else
two0 - | 3 days in a row at 0 each week | 2
offe - | "No, thanks", nothing after it | You left early
fort - | 0 today | At last week's number, and talk to somebody
none - | 0 today | You asked for help
last2 - | At your final number | One above, written down
lett - | The letter read once a week | One line of it
hard2 - | 0, or your number, on the hardest day | You called somebody
forg - | 0, or your number, without a plan | You told somebody
smal - | 0 this evening | One hour
= reset
here - | Curtains open, one word | Curtains
corn - | One place, as big as a tray | One thing off it
smll - | Up, washed, outside the door | Up
hold - | One sign of life to your person | A dot is enough
mail - | One opened. No answer needed | Look at the pile
bag - | 3 lines for tomorrow | 1
eat - | One warm meal, soup counts | Something to eat
sit2 T | 30 min in a room with somebody | 10 min
ask - | One small thing asked for | Written, sent tomorrow
list2 - | One thing put right | Found
bed2 - | Out of bed by day, except one rest of 30 min | Two hours out of it
walk2 - | To the corner. From day three one more | Out of the door
air2 T | {3>10} min outside before dark | At an open window
date - | One meeting a week kept | A message instead
true2 - | One true sentence to somebody | Written down
week2 - | One thing for your body | Wash your face
one - | One small thing finished | Started
five2 T | 5 min, then you may stop | 1 min
nice T | 10 min of something you once liked | 2 min
same2 WAKE~60 | Up within 60 min of your time | Before noon
plan2 - | The note read once | You know where it is
half2 - | A normal morning until noon | Until ten
back2 - | One "how are you" a week, a sign on the others | A heart
full2 - | 3 things chosen, all 3 done | 1
prom - | One small promise kept | Told them it'll be late
stan - | Beginning, middle, end: one thing each | Two of them
hand2 - | One person knows how you are today | One word
warn - | 3 questions: sleep, answers, outside | One
wint - | 3 small things done | 1
land - | Day logged. Nothing more | One word
smal - | Curtains and a glass of water | Curtains
= social
list3 - | The names written down in the evening | One name
ques - | 2 questions in a row, in one talk a day | 1
deep3 - | One of the three hears from you | A picture with two words
wide - | 2 min with somebody you don't know well | A greeting with one extra sentence
eyes3 - | 3 people greeted, eyes up | 1
paus3 - | 3 s of silence before you answer, 5 times | In one talk
advi - | 0 unasked advice today | Asked "do you want advice?" once
reme - | One thing noted, one old one asked about | One noted
voic - | A call or voice message to one of the three | 10 s of voice
lunc - | One meal with somebody | A coffee, or a meal on the phone
name3 - | One name learned and said out loud | One old name used
regu - | At your place on its day; one hello on the others | Said when you'll be back
comp - | One kind thing said out loud | Written
no3 - | One no in one sentence | "I'll think about it"
mirr - | "So you mean…" before you disagree, once | In your head
firs3 - | One suggestion with a day and a place | With only the day
hard3 - | One true thing about you | Half a sentence of it
circ - | One arrangement this week; a hello on the others | A message to them
host - | People together once a week; one message on the others | Asked who'd come
reje - | One request that may be refused | Written, not sent
sorr - | Brought up this week; one line of preparation on the others | First sentence written
phon3 - | Phone in the bag, the whole time with people | At the table
link - | Two people introduced this week; one name found on the others | You know which two
stay - | First to ask, and you ask again the day after | One message
grou3 - | The round takes place once a week; one thing prepared on the others | The date sent
clos3 - | You know how one of them is today | You asked
netw - | 3 people greeted by name | 1
alon - | One evening a week alone on purpose; contact on the others | 2 hours
crow T | 60 min among strangers once a week; one talk on the others | 20 min
home3 - | You were part of something today | A sign to the group
smal - | One message | A picture without words
= exam
map3 - | All topics on one page, each red, yellow or green | Half of them
brea2 T | One whole topic, 45 min at most | Its first page
gaps - | 2 min on what is unclear, then a mark | Marked
weak T | The reddest topic first, 30 min | 10 min
old - | One old question, answered in writing | Read and planned
hour3 STUDY | Your study target, started within 15 min of your time | Half of it
slee3 SLEEP | Your sleep target | Within 45 min
move3 - | 20 min of movement | 10 min
page3 - | One topic on one page, by hand | Half a page
why - | 3 whys in writing on one red topic | 1
help - | Yesterday's open question asked | Written down
mark - | One answer marked with the official scheme | One part of it
cloc - | One answer 10% faster than you'll need | At normal time
brea3 T | 3 min before you start | 6 breaths
roun - | Two topics, only from your pages | One
oral T | One red topic explained in 5 min | In 1 min
yell T | 20 min of yellow after red | 10 min
mock - | One full paper a week; corrected on the others | Half a paper
calm3 - | The evening before, rehearsed once; bag packed on the others | Bag packed
spac - | What is due today: topics from 1, 3 and 10 days ago | The oldest one
mixe - | 10 questions from any topic | 3
errs - | Every mistake with its reason, read in the morning | One
grou4 T | 60 min of quizzing twice a week; one question on the others | 20 min
thir2 - | Everything in one day, once a week | Half of it
nore - | One yellow topic to green | 10 min on it
whol - | 5 random questions: page, picture, answer | 2
gree - | Your weakest topic, 3 questions right | 1
rest3 - | One evening a week off; planned on the others | 2 hours off
day3 - | The day rehearsed once, at the real hours; planned on the others | Way and bag checked
goal3 STUDY | Your study target, calmly | Half of it
smal T | 20 min on one yellow topic | 5 min
= skill
tast T | 30 min, any way you like | 10 min
smal3 T | 10 min on one tiny piece | 3 min
beli - | One thing told to somebody | Written down
trai T | Started within 15 min of its place in the day | Any time today
edge T | 20 min where 3 of 4 tries work. Too easy? Harder. Too hard? Smaller | 10 min
slow2 T | 10 min without a mistake, however slow | One piece
blog - | 3 lines a day, one page a week | 1 line
crew2 - | One message a day to your partner | A sign
reco - | One recording a week; 10 min on what you heard on the others | A minute recorded
cour - | One lesson | Half a lesson
buil T | 30 min on your thing | 10 min
help3 - | One beginner's question answered | One read and thought through
nots - | 3 sentences without looking | 1
nogo - | 0 min looking for something better | The page closed again
ugly T | Your thing one part more complete, 30 min | 10 min
stuc T | 20 min alone, then looked up and noted | 10 min alone
plat - | Your usual time, without expecting anything | Half of it
exer - | Every exercise of the lesson | The first three
twis - | One change, with a guess written first | The guess
show - | Shown every second day; one fix in between | A picture of it sent
copy T | 20 min on a small part of a master's piece | Looked at for 5 min
quiz2 - | 3 lessons from memory every third day; the next one in between | 1 from memory
clie - | One change for your real person | One question to them
hard5 T | 30 min on the hard part | 10 min
dead2 - | One thing crossed off | Half of one
cert - | One lesson, or your own piece after it | 10 min
mast2 T | 30 min on finishing | One small flaw fixed
play2 T | 20 min for fun twice a week; practice on the others | 5 min
stag - | One rehearsal from start to end | The beginning
part2 - | Your usual time | 10 min
smal T | 5 min of the part you like | 1 min
= words
ten2 T | 10 min | 3 min
desk2 T | 10 min in your chair, no screen near | You sat down
read2 - | {8>20} pages from one book | 3 pages
writ - | {80>200} words | 30 words
quot - | One sentence sent | One sentence marked
slow3 T | 2 min of nothing before you begin | 5 breaths
diar - | 3 lines | 1 line
near - | The book in 3 places, phone in none of them | On the pillow
penc - | One sentence marked, one note | Marked
noed T | 10 min without deleting | 3 min
look2 - | One thing in 5 exact sentences | 2
club - | Two talks a week; your pages on the others | 5 pages
lett2 - | 4 lines a day, posted on Sunday | 1 line
walk5 T | 15 min on foot, one question, nothing in your ears | 5 min
drop - | Your pages, or a new book chosen today | You decided
hour5 T | {20>60} min on paper before sleep | 10 min
true3 - | One honest sentence | Half of it
alou - | One page out loud | One paragraph
thic - | 15 pages of the difficult one | 3
shap - | A third cut from yesterday's text, then 100 new words | One paragraph cut
noph - | A page in every gap; feeds under 15 min | One gap
fift2 - | {25>50} pages in two sittings | 10
stor2 T | One part of the week's text, 30 min | 10 min
essa - | A page for each finished book; your pages on the others | 3 lines
thou - | {400>1000} words before noon | 200
libr T | Read without counting, 30 min | 10 min
auth T | 30 min on the text you'll sign | One sentence better
reR T | 20 min with something from day one | 5 min
block T | 15 min in the chair, even without a word | 5 min
logb - | Your words, read or written | One line
smal - | One page or one sentence | One sentence
= morning
time2 WAKE~15 | Up within 15 min of your time | Within 45 min
eve2 - | Lights off 8 h before your time | 7 h before
move2 T | 10 min before you first sit down | 3 min
thin T | 10 min with paper | One line
kitc - | Sink empty, breakfast ready | Breakfast ready
alar - | Alarm out of reach, not back to bed | Back to the edge, not under the cover
clot - | Everything laid out | Shirt and trousers
nofe - | No phone for the first {15>60} min | 15 min
thre - | One thing written down | Thought of
jobs - | 5 words in the evening, done in the morning | 3 of them
cold2 - | {10>30} s cold at the end. With a heart condition only hands and face | Hands and face
wate2 - | 300 ml before coffee | A few mouthfuls
brew T | 10 min sitting, nothing next to it | 3 min
grat - | One line sent before you read anything | One line written
curt - | Curtains first | Within 5 min
outs T | Outside within 30 min of getting up, 5 min or more | At the open window
dayl T | 10 min of daylight before nine | 5 min at the window
firs5 T | 30 min for your one thing | 10 min
warm2 - | Only small warm lamps after nine | After ten
hour6 T | 60 min, half of them moving | 20 min
page2 - | {1>3} pages by hand | Half a page
week5 WAKE~60 | Weekends within 60 min of your time | Within 90 min
nosn - | Snooze pressed 0 times | Once
rain2 - | Up 60 min earlier and outside before light. In winter only where it's lit | 30 min earlier
dawn T | {60>90} min for yourself | 30 min
athl WAKE~15 | Up, water, out, within 30 min | Two of the three
mona - | Your most important thing done by breakfast | Begun
slow5 WAKE~60 | Sunday at your time, no programme; your morning on the others | Within 60 min
late2 T | Short version, 10 min, after a short night | Curtains and water
sunr2 WAKE~30 | First hour yours | 20 min
smal WAKE~15 | Up at your time | Within 60 min
= money
seen - | Every leu written down the same day | The total
nigh2 - | 0 lei for anything unnecessary that you didn't want yesterday | Under 20 lei
subs - | One regular payment looked at: keep or end | One found
cash SPENT | Under today's line | Under your usual
lis2 - | Every wish on the list with today's date | One wish
mail2 - | One advert ended, one saved card deleted | One of the two
call2 - | One step on one bill | The number or the contract found
owe2 - | Debts listed, one payment made or planned | One written down
noim IMPULSE | 0 lei on impulse | Under 15 lei
cut2 - | One thing in its simple version | Compared once
save2 - | Savings untouched. On payday 10% goes first, or your own number | Untouched
plan5 - | Every purchase has its budget before you pay | Written down afterwards
home5 - | One nice thing for 0 lei | 10 min of it
rest5 - | Living from what's left, 0 lei from savings | Something postponed
name5 - | Goal looked at: picture, amount, date | The amount
week6 T | 10 min on Sunday; what's left checked before noon on the others | A glance
enve - | No budget below zero | Moved from another, not from savings
more - | 1% more saved, the rest as planned | The same as last month
safe - | Cushion untouched. Goal: one month of your spending | Untouched
zero - | 0 lei on 3 days a week; in plan on the others | Only food
mont - | One line of next month's plan | You know the biggest bill
half5 - | Half of every extra put away the same day | A quarter
pric - | Each price in hours of work before you pay | Before the largest one
bare IMPULSE | Only food, home, transport and what was agreed | One exception, written down
exac - | Notes and account equal to the leu | Within 10 lei
vaul SPENT | On target, savings untouched | Within 10% of it
ledg SPENT | Every budget on its line | One moved
gift - | One good purchase a month, planned; in plan on the others | A date for it
sale - | Only what's on the list | One hour before you pay
rich SPENT | On target | Written down
smal - | What you spent, written down | The total
= home
look5 - | One thing noted at the door | You looked
ten5 T | 10 min, then stop | 3 min
room2 T | 15 min in this one room | 5 min
twom - | Everything under 2 min done at once, 5 times | 2 times
sink - | Sink empty before bed | Everything soaking
wash T | Laundry through to the cupboard on 2 days; 10 min on the others | One load washed
from - | One metre finished | Half a metre
thrb T | 10 min, three boxes | 5 things decided
bed5 - | Bed made within 10 min of getting up | Cover pulled straight
one2 - | One thing out of the house | In the bag by the door
team - | One specific request | Written down
even2 T | One round, 5 min | The living room
floo2 - | Floor of the finished room free | A path through it
hold2 - | One thing has an address and lies there tonight | You decided where
year - | One thing decided | Held in your hand
into - | One out for every one in | Tomorrow, with a note
list5 - | One thing crossed off | One added
musi - | 3 songs | 1 song
wall - | The surface empty at night | Half of it
game - | Your fixed job done | Half of it
cosy - | One beautiful thing a week; your order on the others | You chose it
repa T | One small repair, 15 min | Tool and part found
deep5 T | One hidden thing, 10 min | 5 min
fast5 T | 15 min in the second room, first one as it was | First one kept
insp - | Hall, bathroom and living room ready for visitors | The hall
whol2 T | 15 min in the last corners | 5 min
ship T | Your 10 min | 5 min
done2 - | You came home to an empty table | One corner of it
visi2 T | 5 min: sink, bin, floor | The sink
crui T | 5 min at most | Nothing on the floor
smal - | One square metre | One thing
= free
see2 - | The whole day logged, looked at for 1 min | Three numbers
mend - | Your lowest number at its usual or better, one thing done for it | One thing done
feed2 - | Your strongest number 5% above usual | At usual
bedt SLEEP | Your sleep target | Within 45 min
tell2 - | One sentence to one person | Written down
caus - | The hour before it, in 2 lines | 1 line
easi - | One step laid out for tomorrow | You know which
more2 - | 1% to 3% more than yesterday | The same as yesterday
time5 T | 45 min of your best hour | 15 min
line2 LIFE | Life Score above your usual | One category above it
wind - | {20>60} quiet min before bed | 15 min
wake2 WAKE | Up within 15 min of your time | Within 45 min
join - | Together twice a week; alone on the others | A message about it
than5 - | One specific thank you | A nod and a word
repl - | The replacement done every time | Once
bad2 T | 2 min version ready and known. On a good day the full one | The 2 min
deep7 - | One thing learned from somebody better | One question for them
push T | 10 min of the avoided thing right after your best one | 3 min
less2 - | One thing left out | Shortened
rhyt2 - | Meals, work and bed within 60 min of your times | Two of them
nigh5 - | Nothing new after ten | After eleven
give2 - | One thing for somebody, 5 min | A kind message
circ5 - | One real question, listened to the end | Asked
root2 - | One step on the circumstance itself | The step written down
twoo - | Your second number 3% above usual | At usual
rest5 - | One empty evening a week; your rhythm on the others | 2 hours
open5 - | One invitation given or accepted this week; a reply on the others | A date suggested
nomo - | After a miss yesterday, held today | Small version today
peak3 - | Your best mark beaten once a week; training on the others | Matched
slow5 - | Bed and wake within 45 min of your times on a hard day | One of the two
hard6 - | What you avoid said, the same day, kindly | Said that you need to talk
even5 - | Your old lowest number above its first average | At it
peak2 - | Your strongest number at its new level | Within 5% of it
calm5 WAKE~30 | Bed and wake within 30 min of your times | Within 60 min
circl - | One honest talk | One honest line
new2 - | One first time a week; your order on the others | One idea for it
stor5 - | 3 small things standing | 1
wing LIFE | Life Score at its new usual | Day logged
smal - | The smallest thing that counts | Half of it
= make
root7 T | 10 min of making | 3 min
coll - | 5 things noted or photographed | 2
plac - | Everything lies ready | The main tool does
time7 T | 30 min, started within 15 min of your time | 10 min
tiny - | One tiny thing finished today | One begun and small
box7 - | Every idea in the box, 3 or more | 1
nolo - | 30 min without phone or examples | 10 min
frst - | Shown to one person, no excuse | A picture sent
rest7 - | One day a week only looking; making on the others | An hour off
copy7 T | 20 min taking one thing apart | One question about it
with7 T | 20 min on something for one person | 5 min
bigg T | 30 min on the week's thing | 10 min
miss - | One answer to "what's missing", no defence | Asked
own7 T | 30 min inside your 3 rules | One rule kept
seri - | Number of the day out of ten, finished | A sketch of it
stra - | One thing where strangers see it this week; making on the others | Ready to post
next7 - | The next one begun on the day the last was done | Its first line
done7 T | 45 min on the one with your name | 15 min
teac7 - | One step shown | Explained in 2 sentences
dry7 T | 15 min, whatever comes | 5 min
life7 - | Something made | One line
smal - | One line, stitch or note | The tool in your hand
= order
root8 - | What you searched for, written down | One thing
inbo - | {8>20} messages answered, filed or deleted | 5
pict - | Today's pictures down to the best | 5 deleted
keys - | One account with its own strong password, in a manager | The next account chosen
pape - | Every paper of today in the box, one photo | In the box
unsu - | 1 unsubscribed | 1 muted
twic8 - | Mail opened only at 2 fixed times | 3 times
old8 T | One old month, 15 min | 5 min
scre - | 0 screenshots left tonight | 5 deleted
two8 - | Two-step sign-in on one account, backup codes kept safe | The account opened
dele - | One account closed, after saving what you need from it | One found
name8 - | 5 files renamed | 2
desk8 - | Desktop and downloads empty tonight | Downloads
zero8 T | Inbox empty, 20 min at most | Under 10
albu - | One picture chosen | 3 favourites marked
safe8 - | Last backup under 7 days old, one file opened from it | The date looked at
find - | One thing found in 10 s, or moved | In 30 s
auto8 - | One rule or filter that works by itself | Tried by hand
fami - | One thing done for somebody else | Offered
diet - | 0 new apps, accounts and subscriptions | One on a list for next week
five8 T | 5 min for all four | 2 of them
orde8 - | Everything found the first time | All but one
phon8 - | One screen, nothing on it unused for a month | 3 apps off it
lost8 - | One thing fixed that you'd lose with your phone | You know what it is
calm8 T | No loose ends, 10 min | 5 min
smal - | One thing deleted | One looked at
= wild
root9 - | One place you've never been | The other side of your street
outd T | 30 min where nothing is built | A park
town T | 30 min in a part you don't know. By day, or with somebody | One new street
pack - | Bag ready: water, jacket, food | Water in it
hour9 T | 20 min outside at an unusual hour, in a safe place | Half an hour off your usual time
tram T | A new stop, 20 min on foot | One stop further
alon9 - | A drink or meal alone, no phone | 10 min on a bench
rain9 T | 20 min in any weather. Not in a storm | 10 min
spea - | One stranger asked, and you went there | Asked
noma T | One way without the map, 30 min, phone charged in your bag | 10 min
nopl T | 45 min without a goal, somebody knows roughly where | 20 min
nigh9 - | Outside until dark, in a place you know or with somebody | At the window until dark
summ - | The highest point you can reach today, on a proper path | The highest floor
tast9 - | One thing you've never eaten. Mind your allergies | One new spice
talk9 - | One story you didn't know | One question
star9 - | One name learned and found | Learned
furt - | One bend further than last time | The same bend
cook9 - | Shared with one person | A picture sent
writ9 - | 3 lines | 1
sky9 T | 45 min under the dark sky, with somebody or somewhere you know | 15 min
peak9 - | One place you had to work for | Half of the way
tabl9 - | Something you couldn't have named a month ago | Read about it
book9 - | One person heard to the end | 10 min of listening
some - | One person taken along this week; planned on the others | Invited
home9 T | 20 min in your own street as a tourist | One detail you never saw
worl - | One first time today | A very small one
smal - | Around the block, the other way | To the corner
"""

/** The goal of a focus. [by]: a number from the log, or null. [late]: hours of grace for a time of day. [timer]: minutes can answer for it. */
class Bar(val by: S?, val late: Double?, val timer: Boolean, private val held: String, val enough: String) {
    private fun step(a: Double, b: Double, x: Double): Int { val v = a + (b - a) * x.coerceIn(0.0, 1.0); val d = abs(b - a); val k = if (d >= 400) 50 else if (d >= 60) 10 else if (d >= 15) 5 else 1; return if (x >= 1) b.roundToInt() else ((v / k).roundToInt() * k).coerceIn(min(a, b).roundToInt(), max(a, b).roundToInt()) }
    /** Said for day [n] of [len], counted from 0. */
    fun text(n: Int, len: Int): String = CLIMB.replace(held) { m -> step(m.groupValues[1].toDouble(), m.groupValues[2].toDouble(), if (len <= 1) 1.0 else n.toDouble() / (len - 1)).toString() }
    val climbs get() = CLIMB.containsMatchIn(held)
    /** Minutes for the timer on that day, 0 when it isn't one. */ fun minutes(n: Int, len: Int): Int = if (!timer) 0 else Regex("(\\d+) min").find(text(n, len))?.groupValues?.get(1)?.toInt() ?: 0
    /** Everything it can say, for the translation. A number that climbs stands in as {0}. */ val asked get() = listOf(CLIMB.replace(held, "{0}"), enough)
    companion object { private val CLIMB = Regex("\\{(\\d+)>(\\d+)\\}") } }

/** Mission and focus to its goal. */
val GOALS_OF: Map<String, Map<String, Bar>> by lazy { val all = LinkedHashMap<String, LinkedHashMap<String, Bar>>(); var cur = LinkedHashMap<String, Bar>()
    BARS.trim().lines().forEach { l -> if (l.startsWith("= ")) cur = all.getOrPut(l.drop(2).trim()) { LinkedHashMap() } else { val p = l.split(" | "); val (id, who) = p[0].trim().split(' '); val s = who.substringBefore('~')
        cur[id] = Bar(if (who == "T" || who == "-") null else S.valueOf(s), who.substringAfter('~', "").toDoubleOrNull()?.div(60), who == "T", p[1].trim(), p[2].trim()) } }; all }
fun barOf(plot: String, id: String): Bar? = GOALS_OF[plot]?.get(id)
