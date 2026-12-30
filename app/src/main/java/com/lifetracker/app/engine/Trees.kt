package com.lifetracker.app.engine

/*
 * The focus trees, written by hand, one block of text per mission. How to read a line:
 *   id line x y days icon  +needs all  /needs one  !shuts out  g:condition  s:skipped if  a:number that answers for it  e:effect  n:3 needs three of the / ones  path: a big choice (always when ! stands in row 1, unless it says minor)  o: where a flight to orbit may end  t2 or t3: only from that tier  side  m: only to Mars  h: hidden
 *   | title | what to do every day | why it is here
 *   = the shape and how to read it   ~ lines   ^ what it asks for on a higher tier   > what an ending is called   ! something that happens after a focus
 */
private const val F_SLEEP = """
= The fork | Guard the evening or guard the morning. Two side paths belong to both.
~ R Night Flight | A Evening line | B Morning line | C Body line | D Head line | M Main line
root R 9 0 3 pen s:L,10,14 e:ca,1 | Honest nights | Write down when the light went off and when you got up. | Most people think they sleep longer than they do. Everything later is measured against these nights.
eve A 2 1 4 moon +root !mor a:BED e:c,A,1 | Guard the evening | Lights off by the hour you chose. | For people who could sleep but never start. You fight the last episode, not the alarm.
mor B 8 1 4 sun +root !eve a:WAKE e:c,B,1 | Guard the morning | Get up at the hour you chose, however the night was. | For people who lie awake. You can't force sleep, but you can always get up, and the evening follows.
come C 12 1 3 wave +root e:c,C,1 | Come down slowly | No big meal in the last three hours. | A body that digests doesn't cool down, and a body that doesn't cool down doesn't sleep.
worr D 16 1 4 pen +root e:c,D,1 | Worries on paper | Two hours before bed: what is on your mind, and the first step for tomorrow. | A worry with a next step doesn't have to be kept awake.
dock A 1 2 5 phone +eve e:sh,SLEEP | Phone sleeps elsewhere | The phone charges outside the bedroom before you go to bed. | You can't scroll what isn't there. It costs willpower once an evening instead of every minute.
dim A 3 2 6 lamp +eve e:c,fri,1 | The last hour is dim | One small lamp and no screens for the last hour. | The hour before decides how long you lie there afterwards.
cave M 5 2 3 bed /eve /mor e:kp | The cave | Air the room, close the curtains and turn the clock to the wall. | Ten minutes of work that pay you back every night after.
feet B 7 2 5 clock +mor e:c,sunr,2 | Feet on the floor | The alarm stands across the room. Up at the first ring. | Snoozing is sleep in nine-minute pieces. It makes you more tired and moves your clock.
light B 9 2 6 sun +mor e:sh,BED | Daylight before ten | Ten minutes outside before ten, grey days too. | Morning light sets the clock that makes you tired in the evening.
cof C 11 2 5 cup +come !holi e:c,move,1 | Last coffee at noon | Nothing with caffeine after twelve. | Half of a coffee at four is still in you at nine.
holi C 13 2 10 cup +come !cof e:ce,3 e:sh,SLEEP | Caffeine holiday | No caffeine at all. Expect a headache for the first two days. | The harder way, for people who think coffee does nothing to them. Afterwards you know.
rule D 15 2 5 clock +worr e:sh,MOOD | The twenty-minute rule | Awake for twenty minutes? Get up and sit in dim light until you're tired. | Lying awake teaches you that a bed is for thinking.
only D 17 2 5 bed +worr e:c,quie,1 | Only for sleeping | No work, no series and no phone in bed. | Your body learns places. Give this one a single meaning.
clos A 1 3 4 door +dock e:c,fall,2 | Close the day | At nine, pack tomorrow's bag and shut the laptop. | People stay up because the day doesn't feel finished. So finish it.
fri A 3 3 4 flag +dim g:W e:fr | Fridays too | On Friday and Saturday, lights off within an hour of your time. On other days, on time. | Two late nights move your clock like a flight to another country. That is why Sunday never works.
jet B 7 3 4 flag +feet g:W e:fr | No Sunday jet lag | On Saturday and Sunday, up within an hour of your time. On other days, on time. | Sleeping until noon on Sunday is what makes Monday awful.
nap B 9 3 4 bed +light e:c,sunr,1 | The nap treaty | No nap after three, and never longer than twenty minutes. | A long nap is a loan from tonight.
move C 12 3 5 run /cof /holi side s:T,EXER,10,14 a:EXER e:c,test,2 | Move, but early | Half an hour of movement, finished three hours before bed. | Tired in the head isn't tired in the legs. You need both.
quie D 16 3 6 wave +rule +only side e:c,test,2 | Quiet head | Ten minutes of slow breathing with the lights off. | By now you know what keeps you awake. This is how you put it down.
hour A 2 4 6 clock +clos +fri t2 e:pt,10 | An hour earlier | The whole evening starts an hour earlier than you think it needs to. | An evening routine fails at its start, never at its end.
cold B 8 4 6 wave +jet +nap t2 e:pt,10 | Straight into it | From the alarm to daylight, water and clothes in fifteen minutes. | The first quarter of an hour is where every good morning is lost.
trip D 14 4 5 plane /move /quie t2 e:sv | A bed that isn't yours | Take three things from your evening with you and use them wherever you sleep. | A routine that only works at home belongs to the room, not to you.
none A 2 5 8 shield +hour t3 e:ce,1 | No exceptions | Not one minute late, whoever writes and whatever is on. | One exception a week is a new rule. You find out who is in charge.
wild B 8 5 8 shield +cold t3 e:ce,1 | After the worst night | However little you slept: up on time, no nap, no early bed. | Anyone gets up after a good night. This is the test.
fall A 2 6 9 star +clos +fri +none +hour g:T,BED,7,7 | Night falls by itself | The whole evening in the same order, without a list. | What has an order needs no decision. This is where a rule turns into a habit.
sunr B 8 6 9 star +jet +nap +wild +cold g:V,WAKE,9,10,0.75 | The sun does it | Up before the alarm, or at its first ring. | When you wake before the alarm, your clock is set. Nobody has to be strong any more.
late M 5 7 6 moon /fall /sunr m e:fr | The late-night rule | After a late evening, still get up within an hour of your time. | One late night is nothing. The answer to it is what counts.
test M 14 7 7 shield /move /quie m e:c,runs,3 | Stress test | Keep your order through a hard week: exams, a trip, a party. | A routine that only works in calm weeks isn't one.
runs M 9.5 8 14 rocket +late +test m g:T,SLEEP,11,14 | It runs by itself | Nothing special any more. You simply sleep like this now. | The last test is that nobody tests you.
smal R 5 4 3 flag h e:bk | One lamp only | Just one rule tonight: the easiest one you know by now. | After a bad week people quit because everything seems lost. Nearly nothing is.
^2 eve | Lights off by your hour, and in bed fifteen minutes before it.
^3 eve | Lights off by your hour. No phone, no book and no light after it.
^3 mor | Up at your hour, out of the bedroom within five minutes.
^2 cof | Nothing with caffeine after ten.
^3 dim | One small lamp and no screens for the last two hours.
> fall | The Night Watch
> fall@3 | Keeper of the Dark
> sunr | The Early Bird
> sunr@3 | First Light
> runs | Eight Hours of Peace
! dim | Someone asks you out on Thursday | It will be late, and it sounds good. | Go, and be up on time afterwards>bet,2,1 | Go, and take two days off>rest,2 | Stay at home>none
"""
private const val F_SCREEN = """
= Two worlds | You choose a side on the first evening. A wall runs through the middle, and nothing crosses it until the very end.
~ R Radio Silence | A Cold turkey line | B Fence line | C Hands line | D People line | M Main line
real R 8 0 3 eye s:L,10,14 e:ca,1 | The real number | Look up your phone time every evening and write it down. | Most people guess far too low. A number you've seen can't be argued with.
cut A 3 1 5 door +real !fenc e:c,A,1 | Cold turkey | The three apps that eat most of your time are deleted. | For people who can do nothing or everything, but never a little.
fenc B 13 1 5 flag +real !cut e:c,B,1 | The fence | Those three apps only in two windows a day that you set in the morning. | For people who need them for school, work or friends. You decide when, not the app.
itch A 0 2 5 wave +cut e:sh,MOOD | Watch the itch | Every time your thumb goes looking, say out loud what you were about to do. | The hand moves before you decide. Hearing it breaks the circuit.
grey A 2 2 4 phone +cut e:c,brow,1 | A grey phone | The whole phone is set to black and white. | Those red dots are painted that way for a reason. Take away the paint.
hand C 5 2 4 run +cut e:c,C,1 | Something for the hands | When you want the phone, pick up the thing you laid out: a book, a ball, a guitar. | You can't take a habit away. You can only put another one in its place.
door M 8 2 4 bed /cut /fenc a:PHONE s:T,PHONE,10,14 e:kp | Under the line | Stay under your daily limit. | Rules are the way. This number is where they lead.
two B 11 2 5 clock +fenc e:sh,FOCUS | Two windows, twenty minutes | A timer runs in each window. When it rings, the phone goes down. | A feed has no end. So you have to bring one.
nois B 13 2 4 bell +fenc e:c,earn,1 | Only people may ring | Notifications are off for everything that isn't a person. | Each buzz costs you minutes of attention, even when you don't look.
eyes D 16 2 4 people +fenc e:c,D,1 | Eyes up | No phone on the table when somebody sits across from you. | They notice. They always notice, they just don't say it.
bore A 0 3 5 wave +itch e:fr | Ten minutes of nothing | Once a day, wait somewhere without taking anything out of your pocket. | Being bored isn't the problem. It is what your head does before it has an idea.
brow A 2 3 5 lock /itch /grey e:c,sile,2 | No side doors | The deleted apps stay closed in the browser too. | On day six everyone finds the website. You too.
list C 4 3 4 pen +hand e:sh,PROD | The list for empty hours | Do one thing from a list of ten that you like and always forget. | In an empty hour nobody has a good idea. The list had them before.
make C 6 3 6 hammer +hand e:sh,FOCUS | Make instead of watch | Twenty minutes of making something: cook, draw, build, write, fix. | Watching fills you up. Making something leaves a thing behind.
earn B 11 3 5 star +two e:c,gate,2 | Work first, phone after | The first window opens only when the most important thing of the day is done. | The same twenty minutes feel different when nothing is waiting behind them.
home B 13 3 5 door +nois e:fr | The phone has a place | At home the phone lies in one fixed place, not on you. | What is in your hand gets used. What is in the hall gets fetched.
call D 15 3 5 phone +eyes e:sh,SOCIAL | Call, don't type | Call one person you would only have sent a message to. | A voice does in four minutes what forty messages don't.
tell D 17 3 3 people +eyes e:c,out,1 | Tell them why | Tell one person how long you were on it yesterday, and how long today. | A promise nobody knows about breaks without a sound.
morn A 1 4 6 sun +bore +brow t2 e:pt,10 | A morning without a feed | Nothing with a feed before noon, on any screen. | Whoever writes on your head first in the morning decides what colour the day has.
page C 5 4 6 book /list /make e:c,trav,2 | Thirty pages | Thirty pages on paper before the day ends. | Your attention was cut to fifteen seconds. This grows it back.
sing B 12 4 6 lock +earn +home t2 e:pt,10 | One window | Only one window a day is left, and it lies after six in the evening. | Two windows cut the day into three pieces. One leaves it whole.
out D 16 4 5 door /call /tell a:SOCIAL e:c,trav,2 | Outside with someone | An hour with somebody, and nobody films it. | You wanted that all along. The feed was the substitute.
week A 1 5 8 plane +morn t3 e:ce,1 | A day on airplane mode | One whole day a week without a smartphone. On the other days, nothing with a feed. | You find out how much of the week was yours.
quiz D 8.5 5 5 eye /page /out t2 e:sv | Ask the feed for its reason | Before every opening, write down what you want from it. Close it when you have it. | It is built so that you forget why you came.
numb B 12 5 8 shield +sing t3 a:PHONE e:ce,1 | Half of the half | Stay under your limit, and don't open the phone at all before your window. | Now it isn't a habit any more. It is a tool with opening hours.
sile A 3 6 9 star +brow +page +morn +week g:T,PHONE,6,7 | Silence | The three apps are gone, and you notice in the evening that you didn't think of them. | It ends when it stops being a fight.
gate B 14 6 9 star +earn +out +sing +numb g:T,PHONE,6,7 | You hold the gate | Your window, your minutes, and not one look outside of it. | The app wants to be open. You decided when. That is the whole difference.
sund M 5.5 7 7 plane /sile /gate m e:fr | A quiet Sunday | Every Sunday without a feed. On other days, keep your limit. | A day off from something shows you what it was.
trav M 11.5 7 7 shield /page /out m e:c,tool,3 | The waiting room test | A train, a queue, a sleepless night: the phone stays where it is. | This is where all of it comes back. Go there on purpose.
tool M 8.5 8 14 rocket +sund +trav m g:T,PHONE,12,14 | A tool again | You pick it up for something, and put it down when that is done. | It was never about the phone. It was about whose hours these are.
smal R 8 3.5 3 flag h e:bk | One hour only | Keep a single hour free of the phone today. | Ten hours yesterday is no reason for ten hours today.
^2 cut | The five apps that eat most of your time are deleted.
^3 cut | Every app with a feed is deleted, on the computer too.
^2 fenc | Every app with a feed only in two windows a day.
^3 two | Fifteen minutes a window, and no window before noon.
^3 page | Fifty pages on paper before the day ends.
> sile | Off the Grid
> sile@3 | The Last Analogue
> gate | The Gatekeeper
> gate@3 | Signal, No Noise
> tool | Master of the Machine
! itch | Everyone is talking about something you haven't seen | It was in the feed yesterday. | Let somebody tell you about it>dbl | Quickly look it up, and pay for it>bet,3,1 | Shrug>none
"""
private const val F_BODY = """
= Three ways | A little every day, three big days, or the whole day on foot. Take one. Kitchen and repair belong to all three.
~ R Iron Core | A Every day line | B Big days line | W On foot line | C Kitchen line | D Repair line | M Main line
base R 11 0 3 run s:T,STEPS,10,14 e:ca,1 | Find your zero | Move for ten minutes, and write down how it felt. | You start from where you are, not from where you were two years ago.
dail A 2 1 5 sun +base !bigd !onfo e:c,A,1 | Every day a little | Twenty minutes of movement, every single day. | For people who lose the thread after a day off. A habit without gaps needs no motivation.
bigd B 8 1 5 shield +base !dail !onfo e:c,B,1 | Three big days | Training on your three fixed days. On the others, a walk and nothing more. | For people who want to feel that they did something. The days between are where you grow.
onfo W 14 1 5 flag +base !dail !bigd a:STEPS e:c,W,1 | The whole day on foot | Ten thousand steps, spread over the whole day. | For people who hate gyms. Legs that are always moving don't need a plan.
prot C 19 1 5 cup +base a:PROTEIN s:T,PROTEIN,10,14 e:c,C,1 | Bricks first | Reach your protein today. | Training tells the body to build. This is what it builds with.
bend D 23.5 1 4 wave +base e:c,D,1 | Ten minutes on the floor | Stretch hips, back and shoulders for ten minutes. | A chair shapes you for eight hours a day. Push back for ten minutes.
same A 1 2 5 clock +dail e:sh,PROD | The same time | Start at the same time every day, and be moving two minutes later. | The question isn't whether, only what time it is.
floo A 3 2 5 hammer +dail e:c,mile,1 | Push the floor away | Push-ups, squats and a plank until the last one is slow. | You carry this body around all day. It should be easy to carry.
plan B 7 2 4 pen +bigd e:c,heav,1 | Written down before | Know every exercise and every number before you walk in. | Whoever starts thinking in the gym trains what they like, not what they need.
warm B 9 2 5 wave +bigd e:kp | The first ten minutes | Warm up for ten minutes before anything heavy. | People get hurt when they're in a hurry.
step W 13 2 6 run +onfo a:STEPS s:T,STEPS,12,14 e:pt,5 | The long way round | Reach your steps, whatever else is planned. | An hour of sport doesn't undo ten hours on a chair. Walking does.
desk W 15 2 4 clock +onfo e:c,pain,1 | Up every hour | Stand up once every hour you sit. | One long walk can't make up for nine hours without moving.
brea C 18 2 4 sun +prot e:sh,PROD | A breakfast that lasts | Eat something in the first two hours that keeps you full until noon. | Whoever starts empty eats the shelf at five.
wate C 20 2 4 wave +prot a:WATER s:T,WATER,10,14 e:c,cook,1 | The bottle comes along | Reach your water today. | Sometimes the tiredness in the afternoon is only thirst.
slee D 23.5 2 5 moon +bend a:SLEEP s:T,SLEEP,11,14 e:sh,MOOD | The cheapest training aid | Sleep as long as you planned. | No powder does what this does. And it's free.
wet A 1 3 5 cloud +same e:fr | Bad weather gear | Go even when it rains, when you're tired, or when it's late. Ten minutes count. | A day in the rain does more for the habit than ten in the sun.
mile A 3 3 5 flag +floo e:c,iron,2 | One more than last week | Do one more than on the same day last week. | What never gets harder stops working after a month.
heav B 7 3 5 shield +plan e:c,peak,2 | Leave two in the tank | Stop every set when you could do exactly two more. | Hard enough to change you, and light enough to come back on Thursday.
rest B 9 3 4 bed +warm e:fr | A real rest day | On days off: no training, eight hours of sleep, a walk. | Muscles aren't built in the gym. They are ordered there and delivered at night.
erra W 13 3 5 people +step e:sh,MOOD | Errands on foot | Whatever is closer than two kilometres, you walk. | The best training is the one you don't have to find time for.
hill2 W 15 3 5 flag +desk e:pt,5 | Never the lift | Every floor on foot, and escalators only standing still. | Three floors up is a small hill. Most days have ten of them.
cook C 19 3 5 hammer +brea +wate side e:c,holi,2 | Cook for three days | There is always one cooked meal in the fridge. | At nine in the evening you eat what is there. So decide what is there.
pain D 23.5 3 5 repair +slee side e:c,holi,2 | Listen to the knee | Where it hurts: half the weight, the full movement, and write it down. | Pain is a message. Ignoring it is how people lose half a year.
twic A 2 4 6 clock +wet +mile t2 e:pt,10 | Twice a day | Twenty minutes in the morning and ten in the evening. | The second time is the one that makes you an active person.
four B 8 4 6 flag +heav +rest t2 e:pt,10 | The fourth day | A fourth training day, for what you like least. | Your weakest part decides how strong the rest may be.
dist W 14 4 6 plane +erra +hill2 t2 e:pt,10 | Two stops early | Get off two stops before yours, there and back. | The way home is the only hour that belongs to nobody. Take it.
stai D 21.2 4 5 flag /cook /pain t2 e:sv | The stairs are the way up | No lift, no escalator, and get off one stop early. | Fitness that only exists in the gym is a costume.
hund A 2 5 9 shield +twic t3 e:ce,1 | A hundred | A hundred push-ups a day, in as many parts as you need. | Nobody can do it on the first day. That is exactly why it is here.
test B 8 5 9 clock +four t3 e:ce,1 | Beat the old one | Every training ends with a mark from last week that you break. | From here on you compete with someone who knows all your excuses.
snow W 14 5 9 shield +dist t3 e:ce,1 | No day without | Your steps every single day, in the rain, when you're tired and on the day everything goes wrong. | You walk because you're somebody who walks, not because the weather is good.
iron A 2 6 9 star +wet +mile +hund +twic g:T,EXER,8,10 | It would feel strange not to | Your daily movement, without anybody reminding you. | You notice it on the day you have to stay in bed and it itches.
peak B 8 6 9 star +heav +rest +test +four g:A,EXER,14 | Built | Your training days as planned, your rest days as planned. | Strong isn't one good day. It is the calendar.
wand W 14 6 6 star +erra +hill2 +dist +snow g:T,STEPS,8,10 | Your legs decide | Leave the house without a plan once a day and walk until you've had enough. | Now you don't count any more. Your legs simply want to go.
frie M 8 7 6 people /iron /peak /wand m e:fr | Take somebody with you | Train with somebody once a week, and on your own on the other days. | You'd cancel on yourself. You won't cancel on them.
holi M 21.2 7 7 plane /cook /pain m e:c,last,3 | The holiday test | Keep moving in a week without your place, your things and your time. | It belongs to you once it survives a suitcase.
last M 14.6 8 14 rocket +frie +holi m g:T,STEPS,10,14 | This is your body now | Nothing special. You move because you're someone who moves. | The mirror comes last. The stairs tell you first.
smal R 5 4 3 flag h e:bk | Shoes on | Put your shoes on and go to the corner. You may turn around there. | Nobody ever turned around at the corner.
^2 dail | Thirty minutes of movement, every single day.
^3 dail | Forty-five minutes, every single day, and one of them outdoors.
^2 bigd | Training on your three days, an hour each. On the others, half an hour of walking.
^3 heav | Leave exactly one in the tank.
^3 bend | Twenty minutes on the floor, morning and evening.
> iron | The Clockwork
> iron@3 | A Hundred Every Day
> peak | The Builder
> peak@3 | Made of Iron
> last | Iron Core
! floo | You're so sore that the stairs are a problem | It isn't an injury. It is Tuesday. | Move gently, and do it all again tomorrow>bet,2,1 | Take a day off>rest,1 | Go on as planned>none
> wand | The Wanderer
> wand@3 | Around the World
"""
private const val F_FOOD = """
= The hourglass | It starts wide and gets narrow in the middle. Only there, once you know how you eat, do you choose your way of cooking.
~ R Clean Fuel | A Kitchen line | B Same plate line | C Water line | D Evening line | M Main line
look R 8 0 3 eye s:L,10,14 e:ca,1 | See it first | Take a picture of everything you eat. Change nothing yet. | You can't fix what you haven't seen. Most people are surprised by the second day.
glas C 4 1 4 cup +look e:c,C,1 | The first glass | A big glass of water right after getting up. | You haven't had anything for eight hours. Coffee is not an answer to that.
last D 12 1 5 moon +look e:c,D,1 | The kitchen closes | You decide in the morning when the kitchen closes. After that only water and tea. | Nobody ever ate an apple standing in front of the fridge at midnight.
bott C 2 2 5 wave +glas o a:WATER s:T,WATER,10,14 e:sh,FOCUS | The bottle is empty by six | Reach your water before six in the evening. | Later it only costs you sleep.
swee C 5 2 6 cup +glas o e:c,thir,1 | Nothing sweet to drink | No sugar in a glass: no soda, no juice, no syrup. | Your stomach doesn't count what it can't chew.
plen D 11 2 5 sun +last o e:sh,SLEEP | Enough by day | A real breakfast and a real lunch, both before three. | Hunger at ten in the evening was made at noon.
feel D 14 2 5 heart +last o e:c,joy,1 | What is it really | Before you eat out of the packet, name the feeling in one word. | Tired, lonely, angry and bored all taste of chips.
thir C 1 3 4 brain /bott /swee side e:c,tabl,2 | Hungry or thirsty | When hunger comes between meals: a glass of water first, then ten minutes. | Sometimes it's thirst, sometimes it's boredom. The rest is hunger, and then you eat.
half M 8 3 4 leaf /bott /swee /plen /feel e:pt,5 | Half the plate is green | Vegetables or salad take half of your main meal. | You take nothing away. What is good simply comes first and needs room.
joy D 15 3 4 heart /plen /feel side e:c,tabl,2 | Eat it properly | Something sweet every day if you like: on a plate, sitting down, slowly. | What is forbidden gets eaten in secret. What is allowed gets tasted.
cook A 4 4 5 hammer +half !same path e:c,A,1 | Cook it yourself | One meal a day comes from your own pan. | For people who like food and hate rules. Who cooks knows what is in it, and that is most of it.
same B 12 4 5 clock +half !cook path e:c,B,1 | The same plate every day | Breakfast and lunch are the same every day this week. | For people who are tired of deciding. Three good decisions, made once, last a week.
visi D 8 5 5 eye /thir /joy t2 e:sv | Fruit in front | Only fruit and nuts stand where you can see them. The rest is behind a door. | You eat with your eyes, and they are hungry all day.
five A 2 5 5 book +cook e:c,deal,1 | Five dishes by heart | Cook from your list of five dishes. Swap one when it bores you. | Nobody needs a hundred recipes. Everyone needs five that work when they're tired.
list A 5 5 4 pen +cook e:sh,SPENT | A list, not an idea | You only buy groceries from a list, and never hungry. | The fight in the evening is decided at the shelf in the afternoon.
turn B 11 5 5 repair +same e:sh,PROD | Change one thing a week | One thing on the plate changes on Monday, the rest stays. | Boredom is what kills this. Give it one new thing before it asks for five.
jars B 14 5 4 box +same e:c,free,1 | Sunday fills the jars | Tomorrow's breakfast and lunch stand ready the evening before. | At seven in the morning you eat what is ready. That is no weakness, it is a plan.
deal A 2 6 5 star +five e:c,chef,2 | Rescue dinner | When everything goes wrong, you eat the ten-minute dish you always have at home. | Diets don't break on birthdays. They break on Wednesdays at nine with an empty fridge.
slow A 5 6 4 cup +list e:fr | Sit down for it | Every meal at a table, without a screen. | Your stomach needs twenty minutes to say something. Give it a chance to speak.
swap B 11 6 5 repair +turn e:c,orde,2 | Three swaps | Three things you have every day are replaced by the better version. | Small and boring beats big and gone in two weeks.
free B 14 6 4 flag +jars e:fr | One free meal | One meal a week is free. You choose it in the morning, not in the moment. | A plan that can't bend breaks. This one has a hinge.
scra A 3.5 7 6 leaf /deal /slow t2 e:pt,10 | Nothing with a long label | Nothing with more than five ingredients on the packet. | It isn't about poison. It is about food that somebody designed so that you can't stop.
weig B 12.5 7 6 target /swap /free t2 e:pt,10 | Your real portion | Fill the plate once with what you planned, and wait ten minutes before a second one. | Seconds are a habit of the hand, hardly ever of the stomach.
gues A 3.5 8 8 people +scra t3 e:ce,1 | Cook for others | Twice a week you cook for somebody else, on the other days for yourself. | What you can give away is really yours.
road B 12.5 8 8 plane +weig t3 e:ce,1 | The plan leaves the house | Your order holds on the road, at school, at a party and at your grandmother's. | At home everyone eats well.
chef A 3.5 9 9 star /deal /slow +scra +gues g:A,PROTEIN,10 | You feed yourself | You cook without looking anything up, from what is there. | Someone who can do this will never need a diet again.
orde B 12.5 9 9 star /swap /free +weig +road g:L,9,10 | Decided once | You eat the way you decided, and stopped thinking about food in between. | Quiet in the head. That is what this was about, more than the plate.
bod M 8 10 6 heart /chef /orde m e:fr | Full means stop | Stop when you're no longer hungry, not when the plate is empty. | You were taught to finish. You may unlearn it.
tabl M 14 10 7 people /thir /joy m e:c,norm,3 | The feast test | Holidays, buffets, a birthday: you eat what you love, and the next meal is normal. | The meal after the feast decides, never the feast.
norm M 10 11 14 rocket +bod +tabl m g:L,13,14 | Just eating | No plan and no list. You eat, it's good, and you go on with your day. | It was never supposed to be a project for life.
smal R 8 6.5 3 flag h e:bk | One good meal | One meal today is the way you want it. The others don't count. | A bad day has three meals. You only have to win one.
^2 cook | Two meals a day come from your own pan.
^3 cook | Everything you eat on weekdays is cooked by you.
^3 same | Every weekday meal is planned on Sunday, and you eat it like that.
^2 half | Vegetables or salad take half of every main meal, twice a day.
^3 swee | Nothing sweet to drink, and no sweetener either.
> chef | The Cook
> chef@3 | Head of the Kitchen
> orde | The Quiet Plate
> orde@3 | Nothing Left to Decide
> norm | At Peace with Food
! five | Everyone orders pizza | It is Friday and it smells good. | Have two slices and enjoy them>bet,2,1 | Make it your free day>rest,1 | Eat your own food>none
"""
private const val F_RUN = """
= The long road | One road for everybody, with places to stop beside it. It only splits at the end: further, or faster.
~ R Long Haul | A Slow miles line | B Sharp legs line | C Strength line | D Foot line | M Main line
walk R 6 0 3 run e:ca,1 | Walk, run, walk | Twenty minutes: run two, walk one, and repeat. | Lungs learn in weeks, tendons in months. This keeps them together.
feet D 2 1 4 run +walk e:c,D,1 | Feet first | Roll your soles for two minutes and stretch your calves, morning and evening. | Every kilometre goes through them, and nobody ever thanks them.
slow A 6 1 5 cloud +walk e:c,A,1 | Slow enough to talk | Run so slowly that you could tell a story. On days off, walk. | For people who want to go far. Most runners run their easy runs too fast and never get anywhere.
core C 10 1 4 shield +walk e:c,C,1 | Ten minutes for the middle | Plank, side plank and bridge, ten minutes in all. | When the middle gives way, the knee pays for it.
slee D 0 2 5 moon +feet a:SLEEP s:T,SLEEP,11,14 e:sh,RUN | Sleep is a training day | Sleep as long as you planned, most of all after a long run. | Running makes you weaker. Sleep makes you stronger than before.
pain D 2 2 5 repair +feet e:c,ten,1 | Pain has a number | Rate every ache from one to ten. From four up you walk today. | Runners aren't stopped by pain. They're stopped by ignoring it.
nose A 7.5 2 5 wave +slow o e:c,hour,1 | Breathe through the nose | On easy runs keep your mouth closed. If you can't, slow down. | It is the cheapest speed limiter there is.
legs C 10 2 5 hammer +core e:sh,STEPS | Strong legs | Lunges and calf raises, thirty each, every second day. In between, stretch. | A runner never stands on both legs. Every step lands on one.
hips C 12 2 4 wave +core e:c,jump,1 | Open hips | Five minutes for hips and thighs after every run. | You sat for eight hours before you started.
ten D 1 3 4 target /slee /pain side e:c,trav,2 | Not more than a tenth | No week is more than a tenth longer than the one before. | Too much, too soon. All running injuries are that sentence.
path A 3.9 3 5 map +nose e:sh,MOOD | Somewhere new | Take a way today that you didn't take last week. | The legs do the same. The head doesn't.
four M 6 3 5 clock +nose s:T,RUN,6,14 e:kp | Four times a week | Run on four fixed days. On the others, twenty minutes on your feet. | Whoever runs often gets better. Whoever runs hard gets injured.
jump C 11 3 5 bolt /legs /hips side e:c,trav,2 | Rope and steps | Jump rope or run stairs for five minutes, three times a week. The other days, balance on one leg. | Spring in the foot is free speed.
rain A 4.5 4 4 cloud +four e:fr | Rain counts double | Go out in any weather. You may stop after ten minutes. | The coat rack is the hardest kilometre.
hour A 7 4 6 clock +four e:c,far,2 | The long one on Sunday | Once a week the longest run, ten minutes longer than last time. | The last ten minutes are the training. The rest is the way there.
easy B 9.5 4 5 cloud +four e:fr | Really easy days | On every other day you run so slowly that it's embarrassing. | The hard day only works when the others weren't.
stri B 3.5 5 4 bolt +hour e:c,hill,1 | Six quick strides | Finish your run with six strides of twenty seconds, relaxed and quick. | You teach the legs what fast feels like, without paying for it.
fast B 6 5 5 bolt +hour e:c,B,1 | One hard run a week | One run a week hurts a little. The others are easy, and between them you rest. | For people who get bored by distance. A little speed does a lot, too much does harm.
time B 9 5 5 clock +hour e:sh,SLEEP | The same five | Every ten days the same five kilometres, and you write down the time. | Feelings lie. Five kilometres don't.
hill B 7.5 6 5 flag +fast e:c,race,2 | Hills | Once a week: run up a hill eight times and walk down. | Nobody runs badly uphill. It is the best running teacher and doesn't talk.
grou D 11 6 5 people /jump /ten t2 e:sv | Run with somebody faster | Once a week you run with somebody who has to wait for you. | Alone you learn what you can. With them you learn what you could.
back A 5.5 7 6 moon +hill t2 e:pt,10 | Two days in a row | The day after the long run you run again, very slowly. | Tired legs learn what fresh ones never do.
mile B 7.5 8 6 bolt +back t2 e:pt,10 | A thousand metres, five times | Once a week: a thousand metres quickly, two minutes of walking, five times. | It hurts exactly where races are decided.
fuel A 5.5 9 8 cup +mile t3 e:ce,1 | Learn to eat while running | On every run over an hour you eat and drink as you will on the day. | At kilometre thirty it isn't the legs that stop.
pace B 7.5 10 8 target +fuel t3 e:ce,1 | Blind pace | Run a kilometre at your goal pace without a watch, twice a week. Not more than five seconds off. | On race day everyone starts too fast. You'll be the one who knows.
far A 3.5 11 9 star +hill +mile +pace !race path g:A,RUN,14 | Further than you thought | The distance you wrote down on day one is a normal run now. | You will have to look for a new word for far.
race B 10 11 9 star +hill +mile +pace !far path g:A,RUN,14 | Your fastest five | You prepare one day: rest before it, then everything on five kilometres. | Once in a while a person should know what they can do.
joy M 6.5 12 6 heart /far /race m e:fr | Without a watch | Two runs a week without a watch, without a goal and without a picture. | Remember why children do it.
trav M 12 12 7 plane /jump /ten m e:c,life,3 | Shoes in the suitcase | Wherever you are, the first morning begins with a run. | You see a city best before it wakes up.
life M 9 13 14 rocket +joy +trav m g:A,RUN,14 | A runner | You no longer say that you're trying to run. | At some point it stopped being a sport and became your way of having a clear head.
smal R 0.5 4.5 3 flag h e:bk | Around the block | Once around the block, as slowly as you like. | Form goes slowly. It only feels as if it was gone at once.
^2 walk | Thirty minutes: run four, walk one, and repeat.
^3 walk | Thirty minutes of running without a break, slowly.
^2 four | Run on five fixed days. On the others, half an hour on your feet.
^3 hour | Once a week the longest run, and its last twenty minutes are the fastest.
^3 hill | Twice a week: ten times up a hill, walking down.
> far | The Long Road
> far@3 | Beyond the Map
> race | Quick Feet
> race@3 | Wind at the Back
> life | Runner for Life
! path | A twinge in your calf | It came in the third kilometre and hasn't left. | Walk for two days, then go on carefully>rest,2 | Run on soft ground and do your calf work>bet,3,1 | Watch it>none
"""
private const val F_LIFT = """
= Two barbells | A bar needs weight on both sides. Heavy lifting only holds with enough food, and volume only with enough rest.
~ R Heavy Lift | A Heavy line | B Volume line | C Protein line | D Repair line | M Main line
form R 8.4 0 3 eye s:T,EXER,6,14 e:ca,1 | Film one set | Film one set a day and compare it with a good one. | You think your back is straight. Everyone thinks that.
prot C 1 1 5 cup +form a:PROTEIN s:T,PROTEIN,10,14 e:c,C,1 | Protein before anything | Reach your protein today. | Without it, training is only demolition.
heav A 6 1 5 shield +form !volu e:c,A,1 | Few lifts, more weight | Four lifts and nothing else: squat, press, pull, hinge. Off days are for rest. | For people who like numbers that go up. Strength is a skill, and you practise it with little and heavy.
volu B 10.8 1 5 cloud +form !heav e:c,B,1 | More sets, same weight | Every muscle twice a week, with a weight you can move twelve times. | For people who want to see it. A muscle doesn't know the number on the bar. It knows how long it had to work.
slee D 15.8 1 5 moon +form a:SLEEP s:T,SLEEP,11,14 e:c,D,1 | Grown at night | Sleep as long as you planned. | The gym is where you apply. The night decides.
four C 0 2 5 clock +prot e:sh,EXER | Four portions | Protein in each of four meals, not in one. | The body builds in small deliveries.
carb C 2 2 4 bolt +prot e:c,enou,1 | Eat before the bar | A proper portion of rice, oats, bread or potatoes in the hours before training. | You don't grow on willpower.
book A 5 2 4 pen +heav e:c,smal2,1 | The logbook | Write down every set, right after it. | Without a book you lift what you lifted last month and call it training.
brac A 7 2 5 lock +heav e:c,deep,1 | Breathe and lock | One deep breath and a tight middle before every heavy repetition. | Force leaks where you are soft. Mostly in the middle.
slow B 9.8 2 5 clock +volu e:c,full,1 | Three seconds down | Lower every weight for three seconds. | Half of the growth is in the half that everyone lets fall.
even B 11.8 2 5 target +volu e:sh,MOOD | The side you skip | Start with the exercise you'd rather leave out. | Everybody has a favourite. The mirror sees which one.
mobi D 14.8 2 4 wave +slee e:sh,PROD | Make room for the bar | Eight minutes for shoulders, hips and ankles, every day. | A stiff body finds a way around. The way around is called injury.
walk D 16.8 2 5 run +slee a:STEPS s:T,STEPS,10,14 e:c,ligh,1 | Walk it off | Reach your steps, above all on rest days. | Blood brings the bricks. Sitting keeps them on the truck.
enou C 1 3 6 target /four /carb side e:c,dele,2 | Eat enough to build | Three full meals and one snack, on rest days too. | Whoever eats too little and trains hard gets good at being tired.
smal2 A 4.4 3 5 leaf +book e:c,max,2 | The smallest plates | Add the smallest plates there are, as soon as all repetitions were clean. | Two kilos a week are a hundred a year. Nobody gets there, but everyone starts laughing at the first ten.
deep A 6.4 3 5 wave +brac e:sh,SLEEP | All the way | Every repetition over the full distance, even when it's less weight. | Half a squat is a whole lie.
warm M 8.4 3 4 sun /heav /volu e:kp | Four steps up | Four lighter sets before the first heavy one. | The first heavy set should be your second best, not a surprise.
full B 10.4 3 5 bolt +slow e:c,see,2 | The last two count | Go on until the bar becomes slow by itself. Then one more. | The first ten only warm up the muscle for the last two.
pump B 12.4 3 4 repair +even e:fr | Swap when it stalls | An exercise that hasn't moved for three weeks gets replaced by a relative. | The body gets used to everything, also to being trained.
ligh D 15.8 3 4 leaf /mobi /walk side e:c,dele,2 | A light week | One week with half the weight and all the exercises. | Two steps forward need a week in which you don't push.
wave A 5.4 4 6 wave /smal2 /deep t2 e:pt,10 | Heavy, light, medium | Three kinds of days in turn, and the light one is really light. | Going all out every time isn't hard work. It's impatience.
part D 8.4 4 5 people /enou /ligh t2 e:sv | Somebody who counts along | Train with somebody who tells you the truth about your last repetition. | You count kindly. They don't.
week B 11.4 4 6 clock /full /pump t2 e:pt,10 | One set more each week | Every week one more set for each muscle, for four weeks. Then a light one. | Growth needs a reason. The reason is a little more than last time.
sing A 5.4 5 8 star +wave t3 e:ce,1 | Five heavy singles | Once a week five single repetitions, each heavy and each clean, with somebody watching over you. | Before you lift a number you have to have stood under it.
fail B 11.4 5 8 shield +week t3 e:ce,1 | Nothing left | The last set of each exercise ends when nothing moves any more. Only where you can put it down safely. | You find out that you always stopped three too early.
max A 3.4 6 9 star /smal2 /deep +enou +wave +sing g:R,5 | A number you wrote down | You prepare for the weight from day one, and then you lift it. | It will feel lighter than the day you wrote it down.
see B 13.4 6 9 star /full /pump +ligh +week +fail g:R,5 | Your sleeves got tight | Your week of training stands by itself, and somebody asks about it. | It comes so slowly that others see it first.
dele M 6.4 7 7 plane /enou /ligh m e:c,stro,3 | No gym, no excuse | Two weeks without your gym: push-ups, a backpack, a pull-up bar on a playground. | Strength you can only use in one building isn't yours yet.
teac M 9.4 7 6 book /max /see m e:fr | Show somebody how | Once a week you show somebody one lift. On other days, train as planned. | You only know what you can explain.
stro M 7.9 8 14 rocket +dele +teac m g:T,PROTEIN,10,14 | Strong by nature | You train because it's Tuesday. | Nobody asks a strong person whether they're motivated.
smal R 8.4 2.5 3 flag h e:bk | Only the empty bar | Go there and do three sets with the empty bar. | Strength comes back faster than it came the first time.
^2 heav | The four lifts, and each day you know the weight before you leave home.
^3 heav | The four lifts, four days a week, none of them skipped and none swapped.
^3 volu | Every muscle three times a week, and not one set left out.
^2 mobi | Fifteen minutes for shoulders, hips and ankles, every day.
> max | The Heavy One
> max@3 | Gravity Says Sorry
> see | The Sculptor
> see@3 | Carved in Stone
> stro | Strong for Good
! brac | Someone lifts twice as much next to you | They look at you. Or at the clock behind you. | Do your set exactly as written>bet,2,1 | Ask them how they started>dbl | Look away>none
"""
private const val F_STUDY = """
= The chain | Every link is two focuses that only hold together. One alone opens nothing.
~ R Deep Focus | A Long block line | B Sprint line | C Memory line | D Desk line | M Main line
clea R 7 0 3 clock s:L,10,14 e:ca,1 | When are you awake | Write down three times a day how clear your head is. | Everybody has two good hours. Most people spend them on messages.
desk D 1.5 1 3 box +clea e:c,D,1 | An empty desk | Before you start there are only the things for this one task on the desk. | Everything you see asks for something.
door A 5.5 1 4 door +clea o e:c,deep,1 | A closed door | During the block nobody can reach you, and they know it. | Every knock costs you a quarter of an hour, even the friendly ones.
clos C 8.5 1 4 book +clea o e:c,C,1 | Close the book | After each page, close it and say what was on it. | Reading feels like knowing. It isn't. Saying it shows you the difference.
plan D 0.5 2 4 pen +desk e:sh,SLEEP | Tomorrow on one card | In the evening write three things for tomorrow on one card. | You start at the card, not at your mood.
ritu D 2.5 2 4 lamp +desk e:c,air,1 | The same beginning | The same three moves before every start: water, lamp, first line. | Your head learns the order. After two weeks the lamp is enough.
away M 7 2 5 phone +door +clos e:sh,FOCUS | The phone is in another room | Not on silent, not face down: in another room. | Even face down next to you it keeps asking for you.
card C 11.5 2 5 box +clos e:sh,STUDY | Ten cards a day | Write ten questions on cards and answer yesterday's. | You forget most of it in two days. Ask before it's gone.
expl C 13.5 2 4 chat +clos e:c,test,1 | Explain it to a child | Explain one thing a day out loud, without a single technical term. | Where you get stuck is what you don't know yet.
air D 1.5 3 4 leaf /plan /ritu side e:c,nois,2 | Ten minutes outside | Before the hardest thing of the day, ten minutes outside. | A tired head doesn't need a better method. It needs air.
long A 4.5 3 5 lock +away !shor path e:c,A,1 | One thing for ninety minutes | One block of ninety minutes a day, one subject, one page open. | For people who need twenty minutes to get in and hate to be pulled out.
shor B 9.5 3 5 bolt +away !long path e:c,B,1 | Twenty-five and up | Four rounds of twenty-five minutes, five minutes on your feet between them. | For people who can't sit still. A short end in sight makes starting easy.
test C 12.5 3 5 target /card /expl side e:c,nois,2 | Test before you feel ready | Work on questions before you have read everything. | A wrong answer opens a drawer. The right one falls into it later.
deep A 3.5 4 6 brain +long e:c,flow,2 | The hardest first | Your block lies in your best hour, and the hardest thing comes first. | What you put off sits next to you all day and hums.
hard A 5.5 4 5 shield +long e:sh,MOOD | Sit through the itch | When you want to get up, stay ten more minutes. | The urge comes like a wave. It is highest just before it breaks.
goal B 8.5 4 4 target +shor e:c,scor,1 | One goal per round | Write one sentence before each round: at the end of it I have this. | A round without a goal is sitting.
paus B 10.5 4 4 run +shor e:fr | Real breaks | In the break: stand up, drink, look far away. No screen. | A break with a phone is another subject.
next A 1.5 4 4 pen +long e:c,hard,1 | Stop in the middle | End the block in the middle of a sentence, and write down the next step. | Tomorrow you won't start at an empty page but at a half one.
scor B 12.5 4 5 star +shor e:c,rhyt,2 | Six rounds | Six rounds on study days, three on the others, and you tick each one. | A row of ticks is stronger than a good intention.
two A 4.5 5 6 clock +deep +hard t2 e:pt,10 | A second block | Two blocks a day, with a real walk between them. | The second one is where most people never were.
sund D 7 5 5 map /test /air t2 e:sv | Sunday, twenty minutes | On Sunday you plan the week. On other days you check the plan before you start. | A week without a map ends on Thursday.
eigh B 9.5 5 6 flag +goal +paus t2 e:pt,10 | Eight, and then stop | Eight rounds, the last one before seven, and the evening is free. | An end is what makes the eight possible.
mix B 12.5 5 5 repair +scor e:sh,PROD | Never the same twice | Change the subject after every second round. | It feels worse and works better. That is why nobody does it.
monk A 4.5 6 8 moon +two t3 e:ce,1 | A morning without words | No messages, no news and no talk before the first block is done. | Whatever you put in your head first is what it works on.
fift B 9.5 6 8 bolt +eigh t3 e:ce,1 | Fifty and ten | The rounds are fifty minutes long now. Five of them. | You have grown out of twenty-five.
flow A 4.5 7 9 star +deep +hard +two +monk g:T,FOCUS,6,7 | You forget the time | One block a day in which you look up and it's over. | It can't be forced. You can only build the room and be there.
rhyt B 9.5 7 9 star +goal +paus +eigh +fift g:T,FOCUS,6,7 | The clock works for you | All rounds, and the timer only confirms what you feel. | You have become someone who starts.
rest M 7 8 6 bed /flow /rhyt m e:fr | A day without learning | One day a week without a book. On the others, as planned. | The field that never rests gives less every year.
nois M 12 8 7 shield /test /air m e:c,mast,3 | In a loud place | Work once a day somewhere you didn't choose: a train, a hall, a full house. | Good conditions are nice. You don't need them any more.
mast M 9.5 9 14 rocket +rest +nois m g:T,STUDY,10,14 | Your head obeys | You sit down and it begins. | You don't have more hours than before. They just belong to you now.
smal R 7 3.5 3 flag h e:bk | One round | Sit down for ten minutes with the easiest task. | You didn't lose the skill. You lost the beginning.
^2 long | One block of a hundred and twenty minutes a day, one subject.
^3 long | One block of a hundred and twenty minutes, and not one glance at the clock.
^2 shor | Six rounds of twenty-five minutes, five minutes on your feet between them.
^3 card | Twenty cards a day, and those of the last three days.
> flow | The Diver
> flow@3 | The Silent Depth
> rhyt | The Metronome
> rhyt@3 | Clockmaker
> mast | Master of Attention
! door | A message at the worst moment | You were just getting into it, and it buzzes twice. | It waits until the block is over>bet,3,1 | Answer, and start over from zero>none | Take tomorrow off for people>rest,1
"""
private const val F_MIND = """
= The flower | No path shuts another one out. Open any three petals on one side, and the flower opens.
~ R Clear Sky | A Outside in line | B Inside out line | C People line | D Body line | M Main line
note R 9 0 3 pen s:L,10,14 e:ca,1 | One word a day | Write down one word for the day, and what made it so. | A mood without a name is weather. With a name you can ask where it came from.
doit A 3.3 1 5 run +note e:c,A,1 | Do first, feel later | Every day one thing you used to like, whether you feel like it or not. | For people who wait until they feel better. The mood follows the feet, not the other way round.
out M 9 1 4 leaf +note e:sh,MOOD | Sky above you | Twenty minutes outside, without anything in your ears. | It is the oldest medicine, and there is no leaflet.
noti B 14.7 1 4 eye +note e:c,B,1 | Notice first | Three times a day: stop, one breath, what is there right now? | For people who run around all day so they don't have to listen. You can't change what you don't notice.
list A 0 2 4 star +doit o e:c,week,1 | Ten things that worked | Do one thing from a list of ten that has made a day better before. | On a grey day you can't think of anything. On a good day you wrote it down.
morn A 2.2 2 5 sun +doit o e:c,face,1 | A morning with a point | Within the first hour you do something that you look forward to. | You don't get up for a day. You get up for the first thing in it.
hell C 4.4 2 4 people +doit o e:c,C,1 | One real sentence | Talk to somebody every day for longer than hello. | Loneliness doesn't shout. It says that you're tired and should stay in.
move D 6.6 2 4 run +doit o e:c,D,1 | Move the body first | Fifteen minutes in which your breath gets quicker. | You often feel it on the same evening.
slee D 11.4 2 4 moon +noti o a:SLEEP s:T,SLEEP,11,14 e:sh,MOOD | Don't decide at night | Sleep as long as you planned, and make no big decision after ten. | After ten everything is worse than it is.
name B 13.6 2 4 chat +noti o e:c,doub,1 | Say it precisely | Not bad: disappointed, tired, jealous, nervous. Find the exact word. | The precise word takes half of the weight.
brea B 15.8 2 4 wave +noti o e:fr | Four in, six out | Five minutes of breathing: in for four, out for six. | A long breath out tells the body that nobody is chasing it.
feed D 18 2 5 phone +noti o a:PHONE s:T,PHONE,10,14 e:c,calm,1 | Less of other people's lives | Stay under your phone limit. | You compare your inside with their outside. You can only lose.
week A 0 3 5 flag +list e:c,live,2 | Something to look forward to | There is always one nice thing in the calendar for the next seven days. | Half of the joy happens before it.
face A 2.2 3 6 shield +morn e:sh,PROD | The thing you avoid | Ten minutes a day for what you have been walking around. | It isn't the task that weighs so much. It's the walking around it.
than C 4.4 3 4 heart +hell e:sh,SOCIAL | Thank somebody | Thank one person a day for something specific. | You find what you look for. Look for this.
hone C 6.6 3 5 chat +hell e:c,frie,1 | Not fine | When somebody asks how you are, give them one honest sentence. | Fine closes the door. You have been standing behind it for a while.
doub B 13.6 3 5 target +name e:c,free,2 | Is that really true | Take the loudest thought of the day and look for one thing that speaks against it. | A thought is a suggestion. It only sounds like news.
kind B 15.8 3 4 heart +brea e:kp | As you'd talk to a friend | When you're hard on yourself, say it again the way you'd say it to a friend. | You would have lost all your friends with that tone.
calm D 18 3 5 cup +feed side e:c,dark,2 | An hour that belongs to nobody | One hour in the evening without a purpose: no plan, no improvement. | A bow that is always drawn loses its strength.
frie C 5.5 4 5 people /than /hone side a:SOCIAL e:c,dark,2 | Somebody every day | Spend time with somebody you don't have to be anything for. | Nobody gets well alone.
hard A 1.1 4 6 hammer /week /face t2 e:pt,10 | On bad days too | The nice thing and the hard thing happen on bad days as well. | Good days prove nothing.
sit B 14.7 4 6 clock /doub /kind t2 e:pt,10 | Fifteen minutes of nothing | Sit for fifteen minutes and let every thought pass by. | You are the platform. They are the trains.
less D 9 5 5 door /frie /calm t2 e:sv | One no a day | Say no to one thing a day that you'd only do out of guilt. | Every yes you don't mean is taken from someone who needed it. Often from you.
give A 1.1 5 8 people +hard t3 e:ce,1 | Something for others | Every day one thing for somebody who can't give you anything back. | It is the only direction in which your own head becomes quiet.
stor B 14.7 5 8 bolt +sit t3 e:ce,1 | Stay in the storm | When it gets loud inside, stay for five minutes and describe it, instead of running. | Feelings are like weather in the mountains. Whoever sits down sees it pass.
live A 3.3 6 9 star /week /face /than /move n:3 +hard +give g:A,MOOD,10 | Days with something in them | When you look back in the evening, every day has one thing worth telling. | A good mood isn't found. It is what's left over from a day that had something in it.
free B 14.7 6 9 star /slee /doub /kind /calm n:3 +sit +stor g:A,MOOD,10 | The sky, not the clouds | You notice what comes, and you decide whether to go along. | It still rains. You just don't think any more that you are the rain.
pass M 9 7 6 leaf /live /free m e:fr | Good enough | One thing a day may stay unfinished, and you go to bed anyway. | It was never the day that had to be perfect.
dark M 12 7 7 shield /frie /calm m e:c,clea,3 | A bad week with a plan | You have written down what helps on a bad day, and you do it before you feel like it. | It will come again. This time you know the way out.
clea M 10.5 8 14 rocket +pass +dark m g:A,MOOD,14 | Clear sky | You live your day, and in the evening you say: that was one. | Not every day is good. But they're yours again.
smal R 9 2.5 3 flag h e:bk | Window open | Open the window, drink a glass of water and answer one message. | On some days that is a lot. Then it counts as a lot.
^2 doit | Every day two things you used to like, one of them outside the house.
^3 doit | Every day two things you used to like, and one you never dared to.
^3 noti | Every hour you're awake: stop, one breath, what is there right now?
^2 move | Thirty minutes in which your breath gets quicker.
> live | The Full Day
> live@3 | A Light in Every Day
> free | The Blue Above
> free@3 | Eye of the Storm
> clea | Clear Sky
! list | An invitation you don't feel like | You're tired, and they mean it well. | Go for one hour, then you may leave>bet,2,1 | Not today, and an evening for yourself>rest,1 | Think about it>none
"""
private const val F_QUIT = """
= The narrow gate | It starts as a single path, one step behind the other. There is one gate, and behind it the way stays narrow.
~ R Zero Gravity | A Clean cut line | B Staircase line | C Trigger line | D Instead line | M Main line
coun R 6 0 3 pen s:L,10,14 e:ca,1 | Count every single one | Write down each time, right when it happens. Don't stop yet. | You are looking for the hour, the place and the feeling. They always come together.
hour C 6 1 4 clock +coun e:c,C,1 | Find the hour | Look at your notes: which hour, which place, which people? Change one of them today. | It isn't your character. It's half past four on the balcony.
hand D 6 2 4 hammer +hour o e:c,D,1 | Busy hands | When it pulls: water, a walk, a call, cold hands. Always the same first. | An empty place gets filled. Better by you than by the old thing.
hung C 9.5 2 4 cup +hour e:sh,PROD | Hungry, angry, lonely, tired | Before you give in, check the four. Fix that one first. | Very often it only pretends to be about the thing itself.
rout C 11.5 2 5 map +hour e:c,if,1 | Another way home | Change the route, the seat or the order where it usually begins. | A habit is a train. Move one rail.
body D 1 3 5 run +hand e:sh,EXER | Get out of breath | Get out of breath once a day, for ten minutes. | It is the same relief, only that afterwards something is left.
clea A 4 3 6 door +hand !step path e:c,A,1 | One date, then none | You chose the day. From then on: none. | For people who can't have just one. Zero is easier to remember than a few.
step B 8 3 6 flag +hand !clea path a:COUNTER e:c,B,1 | Down the stairs | Stay at today's number. It drops every Monday. | For people who panic at never. You don't have to jump if there are stairs.
if C 11.5 3 5 pen /hung /rout side e:c,hard2,2 | If, then | Three sentences on paper: if this happens, then I do that. Read them in the morning. | In the moment you can't think. So think before it.
rewa D 0 4 4 star +body e:c,joy2,1 | Reward the evening | Every evening held ends with something good that you chose in the morning. | Your head only repeats what it was paid for.
tell A 2 4 4 people +clea e:c,nigh,1 | Two people know | Tell two people, and send one of them a word each evening. | A secret plan has a secret end.
bin A 4 4 4 box +clea e:c,wave2,1 | Out of the house | Everything that belongs to it is gone: from the room, the bag and the phone. | At eleven in the evening you're a different person. Don't leave them anything.
wait M 6 4 5 clock /clea /step e:sh,MOOD | Ten minutes later | When it pulls, wait ten minutes before you decide anything. | It never keeps pulling for as long as it threatens to.
firs B 8 4 5 sun +step e:c,few,1 | The first one later | The first one of the day comes an hour later than last week. | The first one opens the door for all the others.
auto B 10 4 5 repair +step e:fr | Leave out the easy ones | The ones you don't even enjoy go first. | Half of them happen by themselves. Nobody will miss those.
slip D 12 4 5 repair /if t2 e:sv | A slip is one | If it happens, you write down why and go on the same day. | One is a stumble. Now I might as well is the fall.
joy2 D 0 5 5 heart +rewa side e:c,hard2,2 | What it was for | Do what you once started it for, in another way: quiet, company, courage. | Nobody was ever hooked on the thing. Only on what it promised.
nigh A 2 5 5 moon +tell e:fr | A plan for the evening | The dangerous hour has a plan: where you are, with whom, and what your hands do. | You don't lose on Tuesday morning. You lose on Friday at ten with nothing to do.
wave2 A 4 5 6 wave +bin e:c,none,2 | Ride the wave | Watch the urge from its beginning to its end, and write down how long it took. | A wave you've seen break doesn't frighten you a second time.
few B 8 5 6 target +firs e:c,last2,2 | Only the ones you mean | Each one gets decided: sitting down, alone with it, nothing on the side. | Most of it lives from not being looked at.
day0 B 10 5 5 flag +auto e:sh,SLEEP | A day at zero | One day a week at zero, always the same one. | You'll need to have been there before you can live there.
dang A 4 6 6 map +wave2 t2 e:pt,10 | Back to the place | Go to where it always happened, with a friend and a way out, and stay at none. | A place you have to avoid for ever still owns you.
two0 B 8 6 6 clock +few t2 e:pt,10 | Three days at zero | Three days in a row at zero, every week. | On the second day your body complains. On the third it starts to forget.
offe A 4 7 8 shield +dang t3 e:ce,1 | No, thanks, without a reason | When somebody offers it, you say no and nothing else. | A reason is a door that people try to talk through.
fort B 8 7 8 lock +two0 t3 e:ce,1 | The last step is none | The number is zero now, on every single day. | You didn't jump. You simply arrived at the ground floor.
none A 4 8 9 star +wave2 +dang +offe g:R,6 | It isn't yours any more | None, and in the evening you notice that you hardly thought about it. | It doesn't get smaller. You get bigger than it.
last2 B 8 8 9 star +few +two0 +fort g:R,6 | The bottom of the stairs | You stay at the number you chose for good, without counting down any more. | Going slowly is also arriving.
lett M 6 9 6 pen /none /last2 m e:fr | A letter from day one | Read once a week what you wrote on the first day. On the others, stay where you are. | You forget how it was. That is exactly the danger.
hard2 M 10 9 7 shield /if /joy2 m e:c,forg,3 | The worst day so far | Bad news, a fight, a party: today of all days it stays where it is. | You always knew which day it would be. Now you're prepared.
forg M 8 10 14 rocket +lett +hard2 m g:R,10 | Zero gravity | You don't fight it. It just isn't there. | One day somebody will ask how long it's been, and you'll have to count.
smal R 6 5.5 3 flag h e:bk | Only this evening | Just this one evening. Tomorrow you decide again. | Nobody has to manage for ever. For ever is made of evenings.
^2 clea | None, and you say no out loud when it's offered.
^3 clea | None, in none of its forms and with no substitute.
^3 step | Stay at today's number. It drops every Monday and every Thursday.
^2 wait | When it pulls, wait twenty minutes, away from where you are.
^3 body | Get out of breath twice a day, ten minutes each.
> none | Free
> none@3 | Untouchable
> last2 | The Way Down
> last2@3 | Ground Floor
> forg | Zero Gravity
! tell | Just this once | Someone holds it out to you and smiles. | No, and leave ten minutes later>bet,2,1 | Call the one who knows>dbl | Say no>none
"""
private const val F_RESET = """
= The stairs | One step after the other, and none of them is high. Nothing is ever closed, and the handrail runs beside you all the way.
~ R Re-entry | A Small steps line | B Hand to hold line | C Body line | D Order line | M Main line
here R 2 0 2 sun e:ca,1 | You're here | Open the curtains and write one word about today. | You don't have to explain it. You only have to begin somewhere.
corn D -2.4 1 3 box +here e:c,D,1 | One clear corner | Clear one place, as big as a tray, and keep it clear. | You need to see somewhere that it's working.
smll A 3 1 4 leaf +here e:c,A,1 | Three small things | Get up, wash, go outside the door. In that order, and nothing more is asked. | For people who first need to feel that anything works at all.
hold B 8.5 1 3 people +here e:c,B,1 | Hold on to someone | One person knows how you are, and hears from you every day. | For people who go silent when it gets dark. You don't have to talk about it. Only be reachable.
mail D -3.4 2 4 bell +corn e:sh,PROD | Open one letter | Open one message or letter a day that you've been putting off. | What's inside is known. What's outside is only fear.
bag D -1.4 2 4 pen +corn e:c,list2,1 | Three lines for tomorrow | In the evening write three lines for tomorrow. One of them is something nice. | Mornings ask questions. Have the answer lying there.
eat C 4 2 3 cup +smll o e:c,C,1 | Something warm | One warm meal today, whatever it is. | Your head can't repair anything on an empty stomach.
sit2 B 8 2 4 cup +hold o e:c,date,1 | Be there without doing | Be in the same room as somebody for half an hour. | Company doesn't need a topic.
ask B 10.5 2 4 chat +hold o e:fr | Ask for one thing | Ask somebody for one small help a day. | People like being asked. You'd say yes too.
list2 D -2.4 3 5 repair /mail /bag side e:c,wint,2 | Repair one thing | Every day one small thing gets put right: a button, a bill, a call. | Each repaired thing stops talking. It becomes quiet around you.
bed2 C 1 3 4 moon +eat e:c,week2,1 | The bed is for the night | Lie in bed only when it's dark. By day the couch, the chair, the floor. | A bed you never leave doesn't make you rested.
walk2 C 3 3 4 run +eat e:sh,STEPS | To the corner and back | Walk to the next corner. If you feel like it, one more. | The way back is usually longer than the way there.
air2 M 5.2 3 4 cloud +eat e:sh,MOOD | Ten minutes of daylight | Ten minutes outside before it gets dark. | You don't have to walk. Standing there is enough.
date B 8.6 3 4 flag +sit2 e:c,hand2,2 | One fixed date a week | There is one meeting a week that you don't cancel. On the other days you give a sign of life. | You go because you're expected. That is a very good reason.
true2 B 11 3 4 chat +ask e:sh,SOCIAL | Say it how it is | Tell somebody one true sentence about how it really is. | It weighs less as soon as two people know it.
week2 C 2 4 5 heart /walk2 /bed2 side e:c,wint,2 | Look after it like a friend | Every day one thing for your body: a shower, fresh clothes, cream, a stretch. | You'd do it for somebody you love. Practise on yourself.
one A 6.7 4 4 star +air2 e:c,five2,1 | One thing you can finish | Choose the smallest thing that would be done afterwards, and finish it. | Finished feels different from busy. You've been missing that.
five2 A 7.4 5 5 box +one e:c,stan,2 | Five minutes of what waits | Five minutes a day for the pile you don't want to look at. | It's always smaller than it was in the dark.
nice A 4.2 5 4 heart +one e:fr | One nice thing on purpose | Something you once liked, for ten minutes, even if you feel nothing. | The feeling comes late. It needs an open door.
same2 A 2.2 5 4 clock +air2 e:sh,SLEEP | One fixed time | Get up at the same time every day, even if you do nothing with it. | When everything floats, one nail in the wall helps.
plan2 D -0.4 5 4 shield /week2 /list2 t2 e:sv | A note for bad days | Write down who you call and what helped. Look at it once a day. | You write it on a good day, because on a bad one you can't.
half2 A 6.8 6 5 clock /five2 /nice t2 e:pt,10 | Half a normal day | Until noon you live as if everything was all right. | You don't have to believe it. Your body will.
back2 B 11 6 5 people /date /true2 t2 e:pt,10 | Give something back | Once a week you're the one who asks how somebody else is. | Being needed holds you up from the other side.
full2 A 6.8 7 7 sun +half2 t3 e:ce,1 | A whole day, start to end | Three things in the morning are on your list, and all three are done in the evening. | You used to do this without thinking. You'll do it like that again.
prom B 11 7 7 lock +back2 t3 e:ce,1 | Someone counts on you | You promise somebody something small every day, and you keep it. | Trust in yourself comes back through other people's eyes.
stan A 6.8 8 8 star /five2 /nice +half2 +full2 g:L,7,10 | On your own feet | Your day has a beginning, a middle and an end, and you made all three. | You didn't get lucky. You got up.
hand2 B 10 8 8 star /date /true2 +air2 +back2 +prom g:L,7,10 | Not alone | People know how you are, and you know how they are. | You didn't get through it alone. Nobody does, some just don't say so.
warn M 8 9 6 eye /stan /hand2 m e:fr | Know the first signs | Check once a day: do I sleep, do I answer, do I go out? | It never comes suddenly. It knocks first.
wint M 3 9 6 cloud /week2 /list2 m e:c,land,3 | A grey week | A bad week comes, and you keep three small things going. | This time you have something you can hold on to.
land M 6 10 12 rocket +warn +wint m g:L,11,14 | Both feet down | An ordinary day. Exactly that. | You wanted ordinary back. Look around: this is it.
smal R 13 1.5 2 flag h e:bk | Curtains and water | Open the curtains and drink a glass of water. That's all for today. | Today that is enough. Really.
^2 smll | Get up, wash, get dressed, and walk for ten minutes.
^3 smll | Up before nine, washed and dressed, and twenty minutes outside.
^2 hold | One person hears from you every day, and you see somebody twice a week.
^3 hold | One person hears your voice every day, not only your messages.
^3 five2 | Twenty minutes a day for the pile.
> stan | On Your Feet
> stan@3 | Out of the Ashes
> hand2 | Held
> hand2@3 | The One Who Helps
> land | Back on Earth
! air2 | You wake up and nothing works | It isn't your fault, and it isn't the end. | Tell the person who knows>dbl | Take a day where nothing counts>rest,1 | Do only the first small thing>none
"""
private const val F_SOCIAL = """
= The web | Almost everything can be reached from two sides. If one thread tears, take another.
~ R First Contact | A Deep line | B Wide line | C Listening line | D Courage line | M Main line
list3 R 9 0 3 map e:ca,1 | Who is on your map | Write down every evening who you really talked to. | You think you see many people. Real ones fit on one hand.
ques C -0.5 1 4 chat +list3 e:c,C,1 | Two questions more | When somebody tells you something, ask two more questions before you talk about yourself. | Most people wait for their turn. Be the one who doesn't.
deep3 A 4.5 1 5 heart +list3 !wide e:c,A,1 | Three people | You chose three people. One of them hears from you every day. | For people who'd rather have one long talk than ten short ones.
wide B 13.5 1 5 people +list3 !deep3 e:c,B,1 | One new face a week | Talk to somebody you don't know well, every day, for two minutes. | For people whose circle has become small without a decision. Friends begin as strangers you met twice.
eyes3 D 18.5 1 4 sun +list3 e:c,D,1 | Look up and greet | Look at three people a day and say good morning. | Shyness is a muscle that was never used. Start with a light weight.
paus3 C -2 2 4 clock +ques e:sh,FOCUS | Bear the pause | Count to three before you answer. | The important sentence comes after the one they wanted to say.
advi C 0.5 2 5 lock +ques e:c,mirr,1 | No advice | Don't give any advice today unless somebody asks for it. | They don't want a repairman. They want somebody who sits down next to them.
reme A 3 2 4 pen +deep3 e:c,firs3,1 | Remember one thing | Write down one thing they told you, and ask about it the next time. | It is the shortest way to say that somebody matters.
voic A 6 2 5 phone +deep3 e:sh,SOCIAL | Voice instead of text | A call or a voice message a day to one of the three. | You can hear a person smile. You can't read it.
lunc M 9 2 5 cup /deep3 /wide e:sh,MOOD | Don't eat alone | One meal a day with somebody. | People have been doing it for a very long time. It works without a topic.
name3 B 12 2 4 chat +wide e:c,circ,1 | Names | Learn one name a day and say it out loud once. | Nobody hears their name often enough.
regu B 15 2 5 map +wide e:c,host,1 | Become a regular | Go to the same place at the same time: a course, a café, a pitch. | Closeness needs repetition, not talent.
comp D 17.5 2 4 star +eyes3 e:sh,PROD | Say the nice thing | Say one kind thing a day that you'd normally only think. | You keep the best sentences to yourself.
no3 D 20 2 5 shield +eyes3 e:c,reje,1 | An honest no | Say no once a day without inventing a reason. | Whoever can't say no isn't believed when they say yes.
mirr C -1 3 5 eye /paus3 /advi side e:c,crow,2 | Say it back | Repeat in your own words what you understood, before you disagree. | Half of all arguments are about something nobody said.
firs3 A 2.5 3 5 flag /reme /voic /advi e:c,clos3,2 | You write first | You're the one who suggests something: a day, a time, a place. | Everybody waits to be asked. Somebody has to be somebody.
hard3 A 7 3 5 heart /voic /lunc e:fr | Something true | Once a day you say something that isn't about the weather or work. | Somebody has to open the door first. It doesn't hurt for as long as you think.
circ B 11 3 5 people /name3 /lunc e:c,netw,2 | From hello to plans | Turn one acquaintance into an arrangement this week. Until then: say hello first, every day. | Between knowing and liking there is one coffee.
host B 15.5 3 5 door /regu /name3 /comp e:fr | You open the door | Once a week people come to you, or you bring them together somewhere. Otherwise, stay in touch. | Whoever invites is never left out.
reje D 19 3 5 bolt /comp /no3 side e:c,crow,2 | Collect a no | Ask for something every day where the answer may well be no. | After the tenth no you notice that you're still standing.
sorr A 6.5 4 6 repair /firs3 /hard3 t2 e:pt,10 | The old story | Something stands between you and one of them. You bring it up this week. | A friendship isn't measured by quarrels but by what comes after them.
phon3 D 9 5 5 phone /mirr /reje t2 e:sv | Phone away with people | Around people the phone stays in the bag, the whole time. | You're either there or you aren't.
link B 11.5 4 6 key /circ /host t2 e:pt,10 | Connect two people | Introduce two people to each other who should know one another. | From here on you're not in a circle. You are what holds it together.
stay A 6.5 5 8 shield +sorr t3 e:ce,1 | There when it's ugly | When one of the three is in trouble, you're the first who comes. | Everyone is there for the party.
grou3 B 11.5 5 8 flag +link t3 e:ce,1 | It exists because of you | A fixed round that you started: a game, a run, a table. It takes place every week. | People will say later: we know each other from there.
clos3 A 4.5 6 9 star +deep3 /firs3 /hard3 /mirr n:2 +sorr +stay g:A,SOCIAL,10 | They'd call you at night | You know how they are without asking, and they know it about you. | Three people like that are more than most have.
netw B 13.5 6 9 star +wide /circ /host /reje n:2 +link +grou3 g:A,SOCIAL,10 | You know somebody everywhere | You enter a room and somebody waves. | You didn't become louder. You just stayed longer.
alon M 7 7 6 leaf /clos3 /netw m e:fr | Good alone too | One evening a week only with yourself, on purpose. On the others, stay in touch. | You choose people better when you don't need them.
crow M 11 7 7 shield /mirr /reje m e:c,home3,3 | A room full of strangers | You go where you know nobody and stay for at least an hour. | You have everything for it: questions, names, courage.
home3 M 9 8 14 rocket +alon +crow m g:A,SOCIAL,14 | You belong | Nobody has to invite you. You're part of it. | It was never a gift that others had. It was practice.
smal R 9 3.5 3 flag h e:bk | One message | Write one message to somebody you haven't heard from for a while. | They're not angry. They were waiting too.
^2 deep3 | One of the three hears your voice every day.
^3 deep3 | You see one of the three in person every second day, and hear from one on the others.
^2 wide | Talk to two people a day you don't know well.
^3 wide | Talk to three strangers a day, and ask each of them something real.
> clos3 | The Inner Circle
> clos3@3 | Blood Brothers
> netw | The Connector
> netw@3 | Heart of the City
> home3 | First Contact
! voic | They haven't answered for three days | You wrote something nice. Nothing came back. | Ask them once more, kindly>bet,2,1 | Ask somebody else out>dbl | Leave it>none
"""
private const val F_EXAM = """
= The funnel | Everything is open at the top. Each row is narrower than the one before, and at the bottom there is only one day.
~ R Countdown | A Breadth line | B Weak spot line | C Paper line | D Nerve line | M Main line
map3 R 9 0 2 map e:ca,1 | The whole map | Write every topic on one page. Colour it red, yellow or green. | It is less than the feeling says. It's always less.
brea2 A 0 1 5 book +map3 e:c,A,1 | Everything once, quickly | Go through one whole topic a day, even if half of it stays unclear. | For people who get stuck on page three. The second round is easy when you've seen the end.
gaps A 3 1 4 flag +map3 e:sh,STUDY | Mark it and move on | Two minutes on what you don't understand. Then a mark, and on you go. | One hard page has cost more exams than ten missing ones.
weak B 6 1 5 target +map3 e:c,B,1 | The worst first | Begin every day with the reddest topic. | For people who like repeating what they can already do. The marks you're missing are in the red.
old C 9 1 4 book +map3 e:c,C,1 | Last year's paper | Work on one question from an old paper every day. | You're not studying the subject. You're studying for these two hours.
hour3 M 12 1 5 clock +map3 a:STUDY e:sh,FOCUS | The hours are fixed | Study your hours for today, at the time you set yesterday. | You don't have too little time. It just isn't written down anywhere.
slee3 D 15 1 4 moon +map3 a:SLEEP s:T,SLEEP,11,14 e:c,D,1 | No night shifts | Sleep as long as you planned. | What you learn at two in the morning is gone at nine.
move3 D 18 1 4 run +map3 e:c,calm3,1 | Twenty minutes away from it | Every day twenty minutes of movement without thinking about the exam. | You don't lose twenty minutes. You get back two hours.
page3 A 1.5 2 5 pen /brea2 /gaps o e:c,roun,1 | One page per topic | Squeeze each topic onto one page, by hand. | What you had to leave out you had to understand first.
why B 4.5 2 5 brain /gaps /weak o e:c,oral,1 | Why, three times | Ask yourself why three times about every red topic, and answer in writing. | You don't forget what you understood. You only forget what you learned by heart.
help B 7.5 2 4 people /weak /old o e:c,yell,1 | Ask within a day | Whatever is still unclear in the evening, you ask somebody the next day. | A question costs five minutes. Not asking costs five hours.
mark C 10.5 2 4 pen /old /hour3 o e:sh,PROD | Mark it yourself, strictly | Mark every answer as if you didn't like the person who wrote it. | Better you find it than they do.
cloc C 13.5 2 5 clock /hour3 /slee3 o e:c,mock,1 | With the clock | Answer against time, ten percent faster than you'll need to. | Knowing it isn't enough. You need to know it by eleven.
brea3 D 16.5 2 4 wave /slee3 /move3 o e:sh,MOOD | A brake for the head | Four seconds in, six out, for three minutes, before you start. | You practise it now, so that you have it when the paper is turned over.
roun A 3 3 6 repair /page3 /why e:c,whol,2 | The second round | Go through it all again, twice as fast, only with your pages. | The first time you build the road. The second time you drive on it.
oral B 6 3 5 chat /why /help e:c,gree,2 | Teach it | Explain a red topic a day to somebody, or to an empty chair. | The chair never nods politely. That makes it honest.
yell B 9 3 5 flag /help /mark e:fr | Don't forget the yellow | After red comes yellow: twenty minutes a day. | Yellow turns red when nobody looks.
mock C 12 3 6 shield /mark /cloc side e:c,day3,2 | A real rehearsal | Once a week a whole paper at the real time, at a table, without a phone. On the other days, correct it. | The first time shouldn't be the one that counts.
calm3 D 15 3 5 cup /cloc /brea3 side e:c,day3,2 | The evening before | You practise the last evening: bag packed, one page, a film, bed. | On the last evening you can't learn anything any more. You can only ruin something.
spac A 0.9 4 5 box /roun /page3 e:kp | Today, in three days, in ten | Repeat each topic after three days and after ten. | Just before you forget it is the best moment to remember.
mixe A 5 4 6 repair /roun /mock t2 e:pt,10 | All mixed up | Take questions from all topics at random. | In the exam nobody tells you which chapter this is from.
errs B 8.5 4 6 pen /oral /calm3 t2 e:pt,10 | The book of mistakes | Every mistake goes into one booklet, with the reason. You read it every morning. | You make the same six mistakes. Everybody does.
grou4 D 12.5 4 5 people /mock /calm3 t2 e:sv | Two heads | Twice a week you quiz each other for an hour. On other days you bring one question. | You believe your own excuses. Your friend doesn't.
thir2 A 5.5 5 7 bolt +mixe t3 e:ce,1 | The third round in one day | Everything, start to end, in a single day, once a week. | You should have the whole subject in your hand like a map.
nore B 8.5 5 7 shield +errs t3 e:ce,1 | No red left | No topic is red any more. You work on yellow until it's green. | There is nothing left that they could catch you with.
whol A 6 6 8 star +roun +mock +mixe +thir2 !gree path g:K,8 | You know where everything is | Pick any question. You know the page, the picture and the answer. | Nothing in there is new to you any more.
gree B 10 6 8 star +oral +calm3 +errs +nore !whol path g:K,8 | Everything is green | You open your weakest topic and it's boring. | Boring is the most beautiful word before an exam.
rest3 M 7 7 5 bed /whol /gree m e:fr | One evening off a week | One evening a week the subject doesn't exist. On the others, as planned. | You can hold your breath for a week. Not for a term.
day3 M 10 7 6 shield /mock /calm3 m e:c,goal3,3 | The day itself, rehearsed | You get up, eat, travel and start exactly as on the day. | On the day itself everything should be the third time.
goal3 M 8.5 8 12 rocket +rest3 +day3 m g:T,STUDY,10,14 | Turn the page over | You're ready, and you know it. | Whatever comes now, you did everything you could. That's a rare feeling.
smal R 0.5 3.5 2 flag h e:bk | One yellow topic | Twenty minutes on something you nearly know. | You lost three days, not the exam.
^2 brea2 | Two whole topics a day.
^3 brea2 | Two whole topics a day, and yesterday's from memory.
^2 weak | Two red topics a day before you do anything else.
^3 weak | Red topics only, until you can explain each one without notes.
^3 old | Three questions from old papers every day.
> whol | The Cartographer
> whol@3 | The Whole Atlas
> gree | All Systems Green
> gree@3 | No Weak Spot
> goal3 | Lift-off
! gaps | Somebody in class is already finished | They say it loudly, too. | Look at your own page>bet,2,1 | Ask them the question you can't answer>dbl | Breathe and go on>none
"""
private const val F_SKILL = """
= The ladder | Two rails, practising and showing. A rung only holds when both rails carry it.
~ R New Frontier | A Course line | B Project line | C Practice line | D Teaching line | M Main line
tast R 5.5 0 3 eye e:ca,1 | The first taste | Half an hour a day with it, any way you like. | You want to know whether you love it or only the idea of it.
smal3 C 3 1 4 leaf +tast o e:c,C,1 | The smallest piece | Pick one tiny piece of the skill and do only that for ten minutes. | Nobody practises the piano. People practise four bars.
beli D 8 1 4 chat +tast o e:c,D,1 | Say what you're learning | Tell somebody one thing a day that you learned about it. | You'll look closer if you have to tell it later.
trai M 5.5 2 5 clock +smal3 +beli e:sh,FOCUS | Always after the same thing | It has its place in the day: after breakfast, after school, after the shower. | You won't find time. You can only hang it on something that happens anyway.
edge C 0 3 5 bolt +smal3 e:c,reco,1 | At the edge | Make it so hard that it works three times out of four. | Too easy is entertainment. Too hard is frustration. Between them is where you grow.
slow2 C 3 3 5 wave +trai e:sh,STUDY | So slowly that it's right | Do it slowly enough to make no mistake. | Your hands remember everything, the wrong things too.
blog D 8 3 5 pen +trai e:c,help3,1 | A page a week | Write down what you understood, a few lines each day, one page each week. | In a month you can read how little you knew.
crew2 D 11 3 5 people +beli e:sh,SOCIAL | Two who learn the same | Find one person who's learning the same. Write to each other every day. | On the day you want to stop, they have a good day.
reco C 0 4 5 music /slow2 /edge side e:c,stag,2 | Record yourself | Once a week you record yourself. On the other days you work on what you heard. | The recording is unkind and right.
cour A 3.5 4 5 book /slow2 /blog !buil path e:c,A,1 | By the book | One course, from start to end. One lesson a day, and nothing next to it. | For people who like a path. The best course is the one you finish.
buil B 7.5 4 5 hammer /slow2 /blog !cour path e:c,B,1 | By building | You chose one real thing to make. Work on it every day. | For people who fall asleep in lessons. You learn what the thing in front of you demands.
help3 D 11 4 5 key /blog /crew2 side e:c,stag,2 | Help a beginner | Answer one question a day from somebody who's where you were. | You're only a few steps ahead. That's exactly why they understand you.
nots A 2.5 5 4 pen +cour e:c,exer,1 | Notes in your own words | After each lesson: three sentences, without looking. | Copying is typing. Remembering is learning.
nogo A 4.5 5 4 lock +cour e:kp | No second course | You don't look for a better course, a better book or a better tool. | Looking for the way is the most comfortable way of not walking.
ugly B 6.5 5 5 repair +buil e:c,show,1 | An ugly first version | Make it bad, but make it whole. | You can improve something ugly. You can't improve something missing.
stuc B 8.5 5 5 key +buil e:c,copy,1 | Stuck for twenty minutes | Try for twenty minutes by yourself. Then look it up, and write it down. | You learn in the twenty minutes, not in the answer.
plat D 11 5 5 cloud /reco /help3 t2 e:sv | The flat stretch | It doesn't get better at the moment. You practise just the same. | Everybody has it. It's where most people sell their guitar.
exer A 2.5 6 6 target +nots e:c,cert,2 | Every single exercise | You do every exercise, also the ones that look easy. | The ones you skip are the ones you can't do.
twis A 4.5 6 5 repair +nogo e:sh,PROD | Change one thing | Take today's example and change one thing in it. Say before what will happen. | Whoever only repeats learns the example. Whoever changes it learns the rule.
show B 6.5 6 5 people +ugly e:c,mast2,2 | Show somebody | Every second day you show it to somebody and say nothing. In between you fix what they stumbled over. | Their face tells you more than their words.
copy B 8.5 6 5 eye +stuc e:sh,MOOD | Take a master apart | Look closely at a piece of somebody very good, and copy a small part of it. | Every master was a good copier first.
quiz2 A 3.5 7 6 brain /exer /twis t2 e:pt,10 | Without the material | Every third day you do the last three lessons again from memory. In between, go on. | It feels like going back. It is the only step that stays.
clie B 7.5 7 6 flag /show /copy t2 e:pt,10 | For somebody who needs it | Change your thing so that one real person can use it. | From now on you're not practising. You're working.
hard5 A 3.5 8 8 shield +quiz2 t3 e:ce,1 | The chapter everybody skips | You take the hardest part and stay with it until you can explain it. | Behind this chapter it gets empty. Hardly anybody comes this far.
dead2 B 7.5 8 8 clock +clie t3 e:ce,1 | A date that's written down | You promised a day. Every day one thing gets crossed off until then. | Without an end every project becomes a hobby.
cert A 3.5 9 9 star /nots /nogo +quiz2 +hard5 g:R,5 | The last page | You finish the course, and then you do something that wasn't in it. | You've finished what most people only bought.
mast2 B 7.5 9 9 star /ugly /stuc +clie +dead2 g:R,5 | It works | Your thing is finished, and somebody uses it without you standing next to them. | A year ago you wouldn't have known where to begin.
play2 M 5.5 10 6 heart /cert /mast2 m e:fr | Play again | Twice a week only for fun, without a goal. On other days, practise. | You began because it was beautiful.
stag M 9.5 10 7 shield /reco /help3 m e:c,part2,3 | In front of people | You do it once in front of people who came because of it. Until then you rehearse. | Your knees will shake. Do it with shaking knees.
part2 M 7.5 11 14 rocket +play2 +stag m g:R,10 | It's part of you | When somebody asks what you do, you mention it. | You're not learning it any more. You can do it.
smal R 0 1.5 3 flag h e:bk | Five minutes of the easy part | Do the part you like most for five minutes. | You've got rusty, that's all. Rust comes off.
^2 cour | One lesson a day, and its exercises on the same day.
^3 cour | Two lessons a day, with all exercises and without notes.
^2 buil | An hour a day on your thing, before anything easier.
^3 stuc | Try for forty-five minutes by yourself before you look anything up.
^3 smal3 | Pick one tiny piece and repeat it fifty times.
> cert | The Graduate
> cert@3 | Top of the Class
> mast2 | The Maker
> mast2@3 | Made by Hand
> part2 | New Frontier
! nogo | A new tool that makes everything easy | Everybody is raving about it. | Write it on a list for later>bet,3,1 | Try it for a day>rest,1 | Close the page>none
"""
private const val F_WORDS = """
= Two rivers | Reading and writing start far apart. They flow into each other, and only at the sea does the water split again.
~ R Captain's Log | A Reader line | B Writer line | C Quiet line | D Sharing line | M Main line
ten2 R 8 0 3 book e:ca,1 | Ten minutes of words | Ten minutes a day: read or write, you choose. | Before you decide who you want to be, find out what pulls you.
desk2 C -1 1 4 lamp +ten2 e:c,C,1 | One quiet chair | You always sit in the same place, and there's no screen near it. | After a week the chair begins to do half of the work.
read2 A 4 1 5 book +ten2 e:c,A,1 | The reader | Twenty pages a day, from one book. | For people who want to have lived more than one life.
writ B 12 1 5 pen +ten2 e:c,B,1 | The writer | Two hundred words a day. They may be bad. | For people who only know what they think once they've written it.
quot D 17 1 3 chat +ten2 e:c,D,1 | Give a sentence away | Send somebody a sentence a day that you read or wrote. | Words want to go on.
slow3 C -2 2 4 cup +desk2 e:sh,PROD | Arrive first | Two minutes of doing nothing before you begin. | You come from the noise. Wait until it has caught up and left.
diar C 0 2 5 pen +desk2 e:c,walk5,1 | Three lines about today | In the evening three lines: what was, what stayed, what comes. | In ten years you'll give a lot for these three lines.
near A 3 2 4 bed +read2 e:c,thic,1 | The book takes its place | It lies on the pillow, on the table and in the bag. | You take what's closest. So move it.
penc A 5 2 5 pen +read2 o e:sh,FOCUS | Read with a pencil | Mark one sentence a day and write next to it why. | You own a book when you've argued with it.
noed B 11 2 5 bolt +writ o e:c,shap,1 | Don't cross anything out | Write without stopping and without deleting. | One of you invents, the other one judges. Never let both into the room.
look2 B 13 2 4 eye +writ e:c,true3,1 | Write down what you see | Describe one thing a day so exactly that somebody could draw it. | Big words come from small things that you looked at properly.
club D 16 2 5 people +quot e:sh,SOCIAL | The same book, two people | Read the same book as somebody else and talk about it twice a week. In between, read on. | You read the same pages and find a different book.
lett2 D 18 2 5 pen +quot e:c,alou,1 | A real letter | Write a letter by hand, a few lines each day, and send it on Sunday. | Nobody throws them away.
walk5 C -1 3 4 leaf /slow3 /diar side e:c,block,2 | Think on foot | A walk a day with one question in your head and nothing in your ears. | Most good sentences were found on the way home.
drop A 3 3 4 door +near e:fr | Drop a bad book | After fifty pages you may stop. You choose the next one on the same day. | A book you don't like stops you from reading ten that you'd love.
hour5 M 8 3 5 clock +penc +noed e:sh,SLEEP | An hour before sleep | The last hour belongs to paper. | It's the only hour in which nobody wants anything from you.
true3 B 13 3 5 heart +look2 e:sh,MOOD | The honest sentence | One sentence a day that you'd rather not write. | You notice good texts by the place where you got scared.
alou D 17 3 5 music /club /lett2 side e:c,block,2 | Read it out loud | Read one page a day out loud, to somebody or to yourself. | The ear hears what the eye lets pass.
thic A 5.5 4 6 shield +hour5 e:c,libr,2 | One you're afraid of | The thick one, the old one, the difficult one: fifteen pages a day. | It isn't too clever for you. It's only slower.
shap B 10.5 4 6 repair +hour5 e:c,auth,2 | The second version | Take yesterday's text and cut a third of it. Then write today's. | Writing is what you leave out.
noph D 14 4 5 phone /walk5 /alou t2 e:sv | Lines instead of feeds | In every gap of the day you read or write instead of scrolling. | A day has forty minutes of waiting in it. That's a book a month.
fift2 A 5.5 5 6 flag +hour5 t2 e:pt,10 | Fifty pages | Fifty pages a day, in two sittings. | That's a book a week. You used to think such people didn't exist.
stor2 B 10.5 5 6 target +hour5 t2 e:pt,10 | A whole piece | One text with a beginning and an end every week. A part of it every day. | Beginnings are easy. That's why drawers are full of them.
essa A 5.5 6 8 brain +fift2 t3 e:ce,1 | Answer the book | For every book you finish you write a page: what it wanted, and where it's wrong. | From here on you're not a guest in it any more.
thou B 10.5 6 8 bolt +stor2 t3 e:ce,1 | A thousand words | A thousand words a day, before noon. | You no longer wait for an idea. It knows where to find you.
libr A 5.5 7 9 star +hour5 +thic +fift2 +essa !auth path g:R,6 | You're somebody who reads | You read without a goal, and in the evening you can't say how many pages it was. | You didn't find time. You found something better than what filled it.
auth B 10.5 7 9 star +hour5 +shap +stor2 +thou !libr path g:R,6 | A text you stand by | You finish one text that you'd put your name under, and you put it there. | It isn't perfect. It's finished, and it's yours.
reR M 8 8 6 heart /libr /auth m e:fr | The second time | Go back to a book or a text from the beginning of this flight. | It hasn't changed. Look who has.
block M 13 8 7 cloud /walk5 /alou m e:c,logb,3 | A week without an idea | Nothing comes, nothing holds you, and you sit down anyway. | Whoever only comes when it's going well is a visitor.
logb M 10.5 9 14 rocket +reR +block m g:R,10 | The log is full | Your words of today, like every day. | Turn back to the first page. Somebody else wrote that.
smal R 8 5.5 3 flag h e:bk | One page | Read one page or write one sentence. | The book has been waiting for you. It isn't offended.
^2 read2 | Thirty pages a day, from one book.
^3 read2 | Forty pages a day, and no other book until this one is finished.
^2 writ | Four hundred words a day. They may be bad.
^3 writ | Six hundred words a day, by hand or with everything else closed.
^3 diar | A full page about today, every evening.
> libr | The Librarian
> libr@3 | A Thousand Lives
> auth | The Author
> auth@3 | Written in Ink
> logb | Captain's Log
! drop | Everyone is watching the new series | They already talk about it at breakfast. | Pages first, then one episode>bet,3,1 | One evening off for it>rest,1 | Not now>none
"""
private const val F_MORNING = """
= The relay | Three legs, and on each you choose between two. Eight routes lead to the sun.
~ R Sunrise | A Move first line | B Think first line | C Evening before line | D Light line | M Main line
time2 R 7 0 3 clock s:L,10,14 e:ca,1 | One time, seven days | Get up at the time you chose, for a start only that. | You can't build on something that moves every day.
eve2 C -1 1 4 moon +time2 e:c,C,1 | Mornings begin at ten at night | Lights off so that you get your hours. | You can't get up early. You can only go to bed early.
move2 A 4 1 5 run +time2 !thin minor e:c,A,1 | Move first | Ten minutes of movement before you sit down for the first time. | For people who wake up slowly. The body wakes the head faster than coffee does.
thin B 10 1 5 pen +time2 !move2 minor e:c,B,1 | Think first | Ten minutes with paper before anybody wants something from you. | For people who are awake at once and lose it to messages. The first thought sets the tone.
kitc C -2 2 4 cup +eve2 e:sh,PROD | A clean kitchen | Before bed: the sink is empty and breakfast stands ready. | You're the only one who can do your tomorrow self a favour.
alar C 0 2 5 bell +eve2 e:c,jobs,1 | The alarm stands far away | You have to get up to switch it off, and you don't lie down again. | You only have to be strong for four steps.
clot A 3 2 4 box +move2 e:c,cold2,1 | Clothes on the chair | Everything you'll put on lies ready in the evening. | Every question at six in the morning is an invitation to lie down again.
nofe M 7 2 5 phone /move2 /thin o e:sh,FOCUS | An hour without the world | No phone in the first hour. | The world has been going without you all night. It can manage sixty minutes more.
thre B 11 2 4 target +thin e:c,firs5,1 | Only one thing counts | Write down the one thing that makes today a good day. | Whoever has ten goals in the morning has none at noon.
jobs C -1 3 4 pen /kitc /alar side e:c,late2,2 | Nothing left to decide | In the evening you write your morning in five words. In the morning you do them. | Decisions are expensive at that hour. You already paid.
cold2 A 2 3 5 bolt +clot e:sh,MOOD | Thirty cold seconds | End your shower with thirty cold seconds. If your heart isn't healthy, only the hands and face. | After that nothing before noon is really unpleasant.
wate2 A 5 3 4 wave +nofe !brew e:c,outs,1 | Water before coffee | A big glass of water before anything else. | Eight hours without a drop, and then a drink that makes you dry.
brew B 9 3 4 cup +nofe !wate2 e:fr | A drink in silence | Your coffee or tea, sitting down, with nothing next to it. | A few minutes a day that aren't for anything.
grat B 12 3 4 heart +thre e:sh,SOCIAL | Think of somebody | Write one line to somebody before you read what others wrote. | You begin the day as somebody who gives.
curt D 7 4 3 sun /wate2 /brew e:c,D,1 | Curtains open first | Open the curtains as your very first movement. | Your clock sits behind your eyes. Show it what time it is.
outs A 4 5 5 leaf +curt !firs5 path e:c,athl,2 | Outside within half an hour | Out of the door in the first thirty minutes, whatever the weather. | Cold air is honest. It asks you nothing and wakes you up.
dayl D 13 5 5 sun +curt e:sh,SLEEP | Ten minutes of real light | Ten minutes outside or at an open window before nine. | A cloudy sky is still far brighter than your kitchen lamp.
firs5 B 10 5 6 hammer +curt !outs path e:c,mona,2 | Before anybody is up | Half an hour for that one thing, before you do anything for others. | At eight in the morning you've already won.
warm2 D 15 5 4 lamp +curt e:c,week5,1 | Soft light at night | After nine in the evening only small warm lamps. | Bright evenings make dark mornings.
hour6 A 4 6 6 clock +outs t2 e:pt,10 | A whole hour | Your morning lasts sixty minutes, and half of them are in motion. | An hour that nobody can take from you, because nobody is awake.
page2 B 10 6 6 book +firs5 t2 e:pt,10 | Three pages | Three pages by hand, whatever comes, before the one thing. | You empty the bag before you pack it.
week5 D 14 6 5 flag /dayl /warm2 side g:W e:c,late2,2 | Weekends too | On Saturday and Sunday not more than an hour later. Otherwise on time. | Every Monday that hurts was made on Sunday.
nosn D 0.5 7 5 lock /jobs /week5 t2 e:sv | Snooze doesn't exist | You never press it. Not even today. | You begin the day with a promise you keep or one you break.
rain2 A 4 7 8 shield +hour6 t3 e:ce,1 | In the dark, in the rain | Up an hour earlier than you have to, and outside before it gets light. | You'll meet two people out there. You'll nod to each other.
dawn B 10 7 8 moon +page2 t3 e:ce,1 | Before dawn | Ninety minutes for yourself before the day begins, on weekends too. | You've found an hour that others say doesn't exist.
athl A 4 8 9 star +outs +hour6 +rain2 g:V,WAKE,9,10,0.75 | You're up before the alarm | Up, water, out. It happens before you've thought about it. | You're not a morning person. You just became one.
mona B 10 8 9 star +firs5 +page2 +dawn g:V,WAKE,9,10,0.75 | The quiet hour | Your hour happens. By breakfast the most important thing is done. | The rest of the day is a bonus.
slow5 M 7 9 6 cup /athl /mona m e:fr | A slow Sunday | On Sunday the same time, but without a programme. On the others, your morning. | You're allowed to enjoy what you've built.
late2 M 14 9 7 shield /jobs /week5 m e:c,sunr2,3 | After a short night | You got home late, and your morning takes place in its shortest form. | Five minutes are enough to keep the thread.
sunr2 M 10.5 10 14 rocket +slow5 +late2 m g:V,WAKE,12,14,1 | Every day begins with you | You wake up, and the first hour is yours, as always. | You didn't gain an hour. You gained the beginning of everything.
smal R 7 3.5 3 flag h e:bk | Just get up | Get up at your time. You may do nothing else. | The first step was always the whole trick.
^2 move2 | Twenty minutes of movement before you sit down for the first time.
^3 move2 | Forty minutes of movement before breakfast.
^2 thin | Twenty minutes with paper before anybody wants something from you.
^3 nofe | No phone before noon, except for calls.
^3 firs5 | A whole hour for that one thing, before you do anything for others.
> athl | The Lark in Boots
> athl@3 | Faster than Dawn
> mona | The Quiet Hour
> mona@3 | Keeper of the Dawn
> sunr2 | Sunrise
! clot | It's minus five and dark | The bed is warm. You know it. | Just as far as the door>bet,2,1 | Tomorrow I sleep in>rest,1 | Get up without a word>none
"""
private const val F_MONEY = """
= The vault | Three locks hang on the door: impulse, bills and the day. Two of them have to open before you can get in.
~ R Treasury Run | A Save first line | B Every leu line | C Impulse line | D Bills line | M Main line
seen R 8 0 3 pen s:L,10,14 e:ca,1 | Write it all down | Every leu that goes out gets written down on the same day. | You don't have a money problem yet. You have a mystery.
nigh2 C 2 1 5 moon +seen e:c,C,1 | Sleep on it | Everything that isn't necessary waits until tomorrow. | Most wishes don't survive breakfast.
subs D 8 1 4 eye +seen e:c,D,1 | What leaves by itself | Look at one regular payment a day: do I still use this? | Subscriptions live from being forgotten.
cash M 14 1 4 coin +seen o a:SPENT e:sh,SPENT | Under today's line | Spend less than your usual day. | A month is only thirty small decisions.
lis2 C 1 2 4 pen +nigh2 o e:sh,IMPULSE | The waiting list | Write every wish on a list with a date. You look again after a week. | You don't forbid yourself anything. You only ask twice.
mail2 C 3 2 4 bell +nigh2 o e:c,noim,1 | Close the shop windows | Unsubscribe from one advert a day and delete one saved card. | Each of these messages was written by somebody who's better at it than you.
call2 D 7 2 5 phone +subs o e:c,cut2,1 | One call | Each day one step to make a bill smaller: compare, ask, cancel. | Ten unpleasant minutes, and it pays every month.
owe2 D 9 2 5 repair +subs o e:sh,SLEEP | Nothing open | Write down what you owe and to whom, and send what you can. | A debt weighs more in the head than in the account.
noim C 2 3 5 lock /lis2 /mail2 side a:IMPULSE s:T,IMPULSE,12,14 e:c,sale,2 | Nothing on impulse | Nothing today that you didn't already want yesterday. | It feels like losing. Tomorrow you'll have forgotten what it was.
cut2 D 8 3 5 hammer /call2 /owe2 side e:c,sale,2 | Cheaper, just as good | Replace one thing a day with the simple version, and see whether you notice. | Mostly you paid for the packet.
save2 A 5 4 5 box /noim /cut2 /cash n:2 !plan5 path e:c,A,1 | Pay yourself first | Your savings leave on payday. Until then you don't touch them, any day. | For people who hate counting. What isn't there won't be missed.
plan5 B 11 4 5 target /noim /cut2 /cash n:2 !save2 path e:c,B,1 | Every leu has a job | Before you spend, you know which plan it comes from. | For people who like to be exact. Money without a job always finds one.
home5 D 0 5 5 cup /noim /cut2 t2 e:sv | Fun for nothing | Every day one thing that's nice and costs nothing. | You were never buying the thing. You were buying the afternoon.
rest5 A 4 5 5 lock +save2 e:c,more,1 | Live on the rest | You spend what's left and don't ask the savings for help. | The lid only works if it's closed on the 25th too.
name5 A 6 5 4 flag +save2 e:sh,MOOD | Give it a name | Look at your goal once a day: a picture, an amount, a date. | Nobody saves for later. People save for a bike.
week6 B 10 5 5 clock +plan5 e:c,zero,1 | Sunday, ten minutes | On Sunday you go through the week. On the other days you check what's left before noon. | You don't have to be good with money. You have to look.
enve B 12 5 5 box +plan5 e:c,mont,1 | When it's empty, it's empty | If one budget is used up, nothing comes from it until Monday. | A limit that moves is only an observation.
more A 4 6 5 star +rest5 e:c,vaul,2 | One percent more | Raise your saving a little this month, and live as if you hadn't noticed. | You get used to less just as quickly as to more.
safe A 6 6 6 shield +name5 e:fr | The calm cushion | Put aside for the day when something breaks. You leave it alone, every day. | It doesn't buy anything. It buys sleep.
zero B 10 6 5 leaf +week6 e:c,ledg,2 | A day without spending | Three days a week on which nothing goes out. On the others, stay in your plan. | On such days you notice how many purchases were only walks.
mont B 12 6 5 map +enve e:sh,PROD | The month before the month | Next month is planned before this one ends. You add one line a day. | Birthdays aren't surprises. They're on the same day every year.
half5 A 5 7 6 bolt /more /safe t2 e:pt,10 | Half of every extra | Of everything that comes unexpectedly, half goes straight into savings. | You can't miss what you never expected.
pric B 11 7 6 clock /zero /mont t2 e:pt,10 | Counted in hours | Before each purchase: how many hours of work is this? | You don't pay with money. You pay with afternoons.
bare A 5 8 8 leaf +half5 t3 a:IMPULSE e:ce,1 | A month of the necessary | Only food, home, transport and what was agreed. Nothing else. | Afterwards you know what you missed. It's a short list.
exac B 11 8 8 eye +pric t3 e:ce,1 | To the last leu | In the evening your notes and your account agree, to the leu. | You're the first person who always knows.
vaul A 5 9 9 star /rest5 /name5 +half5 +bare g:T,SPENT,5,7 | It grows without you | Your savings run by themselves, and you live well on the rest. | You haven't got richer. You've got calmer.
ledg B 11 9 9 star /week6 /enve +pric +exac g:T,SPENT,5,7 | No more surprises | The month ends the way you planned it. | Freedom is knowing that you can.
gift M 8 10 6 heart /vaul /ledg m e:fr | Spend it well | Once a month something you'll still know in ten years. On other days, your plan. | Saving that never ends in anything is only fear.
sale M 13.5 10 7 shield /noim /cut2 m e:c,rich,3 | The big sale | Half price everywhere, holidays, friends who pay with cards: you only buy what's on the list. | Something you don't need isn't cheap at half price.
rich M 10.7 11 14 rocket +gift +sale m g:T,SPENT,10,14 | Money is quiet | You don't think about it all day, and it's in order. | That's what you wanted when you thought you wanted more.
smal R 14 2.5 3 flag h e:bk | Only write it down | Write down what you spent today. Nothing else changes. | An expensive week isn't the problem. Looking away is.
^2 seen | Every leu gets written down within the hour.
^3 seen | Every leu gets written down before you put your wallet away.
^2 nigh2 | Everything that isn't necessary waits three days.
^3 nigh2 | Everything that isn't necessary waits two weeks.
^3 zero | Five days a week on which nothing goes out.
> vaul | The Vault
> vaul@3 | Dragon's Hoard
> ledg | The Bookkeeper
> ledg@3 | Master of the Ledger
> rich | Quietly Rich
! name5 | Friends plan an expensive weekend | It sounds great, and it isn't in the plan. | Suggest a cheaper one yourself>bet,3,1 | Go, and take it from next month>rest,2 | Stay at home>none
"""
private const val F_HOME = """
= The rooms | Seven doors lead off one hall. Open any three, in any order, and the house starts to turn.
~ R Clean Ship | A Ten minutes line | B Room by room line | C Less line | D Together line | M Main line
look5 R 10 0 3 eye e:ca,1 | Look like a guest | Walk through your home as if you'd never been here, and write down one thing. | You stopped seeing it months ago.
ten5 A 7 1 5 clock +look5 !room2 e:c,A,1 | Ten minutes a day | A timer for ten minutes. When it rings, you stop. | For people who only start when it's too late. Ten minutes are never too much.
room2 B 13 1 4 door +look5 !ten5 e:c,B,1 | One room at a time | Only this one room, a piece of it every day, until it's really finished. | For people who lose heart when it's a bit better everywhere and good nowhere.
twom A 10 2 5 bolt /ten5 /room2 o e:c,wash,1 | Two minutes: at once | Whatever takes less than two minutes, you do right now. | Putting it off takes longer than doing it.
sink A 0 3 4 cup +twom e:c,even2,1 | The sink is empty | In the evening nothing is in the sink. | One shining place pulls the others along.
wash A 2.4 3 5 wave +twom e:fr | Laundry has two days | Wash, hang up, fold and put away on two fixed days. On the others, ten minutes. | The mountain only grows between folding and the wardrobe.
from B 4.8 3 5 target +twom e:c,floo2,1 | From the door, clockwise | Start at the door and go round. Finish each metre before the next one. | You no longer decide where. You only go on.
thrb B 9 3 5 box +twom e:c,hold2,1 | Three boxes | Stays, leaves, belongs elsewhere. Every thing you touch goes into one of them. | A pile is a decision you haven't made.
bed5 M 11 3 4 bed +twom e:sh,MOOD | Make the bed | The bed is made within ten minutes of getting up. | On a bad day it's at least one thing that worked.
one2 C 16 3 4 box +twom e:c,C,1 | One thing a day leaves | One thing a day leaves the house for good. | In a month thirty things are gone, and you can't name five.
team D 20 3 4 people +twom e:c,D,1 | Say what you need | Ask somebody for one specific thing a day. If you live alone, ask yourself, in writing. | Nobody sees work that is done silently.
even2 A 0 4 5 moon +sink e:c,ship,2 | The evening round | One round through the home before bed: everything back in its place. | You wake up in the home that you left in the evening.
floo2 B 4.8 4 5 leaf +from e:c,done2,2 | The floor is free | Nothing stands on the floor of the finished room, any evening. | What lies on the floor invites friends.
hold2 B 9 4 5 lock +thrb e:kp | Everything has an address | Give one thing a day a fixed place, and put it there tonight. | You're not untidy. Your things are homeless.
year C 15 4 4 clock +one2 e:sh,SPENT | Not touched for a year | Take one thing in your hand each day: when did I last use it? | You're not keeping the thing. You're keeping the person who wanted to use it.
into C 17 4 5 door +one2 e:c,wall,1 | One in, one out | For everything that comes in, something leaves on the same day. | The house isn't too small. The door is only open on one side.
list5 D 19 4 4 pen +team e:sh,PROD | A list on the fridge | What needs doing hangs where everybody sees it, and you cross off one thing a day. | In your head it's a weight. On the fridge it's a list.
musi D 21 4 4 music +team e:c,game,1 | Three songs | You tidy for exactly three songs. | Nobody has ever stopped in the middle of the third.
wall C 16 5 5 leaf /year /into side e:c,visi2,2 | One empty surface | One table or shelf stays completely empty. | Your eyes need a place where they can sit down.
game D 20 5 5 flag /list5 /musi side e:c,visi2,2 | Everybody has one job | Each person has one fixed job, you too, and does it without being asked. | It doesn't have to be done your way. It has to be done.
cosy M 10 6 6 lamp /even2 /wash /floo2 /hold2 /bed5 /wall /game n:3 e:fr | Make it beautiful | Once a week something that serves no purpose: flowers, a picture, a light. On the others, your order. | Tidy is only the canvas.
repa D 18 6 5 repair /wall /game t2 e:sv | Broken for ages | One small repair a day: the lamp, the handle, the drawer. | You've been walking past it for a year, and each time it costs you a bit.
deep5 A 9 7 6 hammer +cosy t2 e:pt,10 | One thing behind the scenes | Every day one thing nobody sees: a drawer, a filter, a skirting board. | Clean is where nobody looks.
fast5 B 11 7 6 clock +cosy t2 e:pt,10 | The next room | A second room begins, and the first one stays as it is. | You can only keep what has a system.
insp A 9 8 8 bell +deep5 t3 e:ce,1 | Anybody may ring | At any hour somebody could ring the bell, and you'd open the door. | You never have to shout one moment again.
whol2 B 11 8 8 map +fast5 t3 e:ce,1 | No room left out | Every room is finished, the cellar and the cupboard too. | The door you never open is part of your home as well.
ship A 7 9 9 star +cosy +ten5 +deep5 +insp g:R,6 | It runs by the way | Your ten minutes happen while you're thinking of something else. | You're not tidying any more. You're living tidily.
done2 B 13 9 5 star +cosy +room2 +fast5 +whol2 g:R,6 | A home you like coming to | You open the door in the evening and breathe out. | That's what it was about, never about the dust.
visi2 M 18 10 7 shield /wall /game m e:c,crui,3 | A week of chaos | Guests, a deadline, everybody ill: the smallest version of your order keeps running. | The system is good when it survives you.
crui M 10 11 14 rocket /ship /done2 +visi2 m g:R,10 | The ship sails itself | It's tidy, and you can't say when you did it. | You have your weekends back.
smal R 3.3 4.5 3 flag h e:bk | One square metre | One square metre becomes clean. Then you may stop. | It wasn't for nothing. It only got lived in.
^2 ten5 | Fifteen minutes a day, always in the same order.
^3 ten5 | Fifteen minutes in the morning and fifteen in the evening.
^2 room2 | Half an hour a day in this one room, until it's really finished.
^3 room2 | An hour a day in this one room, and no drawer left out.
^3 one2 | Three things a day leave the house for good.
> ship | Shipshape
> ship@3 | Ready for Inspection
> done2 | Harbour
> done2@3 | Not a Speck
> crui | Clean Ship
! twom | Somebody is coming over in an hour | And the hall looks like that. | One room, music on, go>bet,2,1 | Let them see it as it is>rest,1 | Close a few doors>none
"""
private const val F_FREE = """
= The compass | North, east, south or west. You set one direction, and each of the four has an ending of its own.
~ R Free Flight | A Mend line | B Feed line | C Sleep line | D People line | M Main line
see2 R 12.5 0 3 eye s:L,10,14 e:ca,1 | Look at your numbers | Log your whole day and look at it for a minute. | Your next step is already in there. You only have to see it.
mend A 2 1 5 repair +see2 !feed2 !bedt !tell2 e:c,A,1 | Mend the worst | Choose your lowest number. One thing a day only for that one. | For people whom one thing keeps pulling down. A chain gets no better by polishing the good links.
feed2 B 9 1 5 star +see2 !mend !bedt !tell2 e:c,B,1 | Feed the best | Choose your strongest number. One thing a day to make it stronger. | For people who are tired of only repairing themselves. What you're good at carries the rest along.
bedt C 16 1 5 moon +see2 !mend !feed2 !tell2 a:SLEEP s:T,SLEEP,11,14 e:c,C,1 | Whatever it is, sleep first | Sleep as long as you planned. | There's hardly a number here that sleep doesn't touch.
tell2 D 23 1 4 people +see2 !mend !feed2 !bedt e:c,D,1 | One person knows | Tell somebody how it went, in one sentence a day. | Nobody likes to write not today three times running.
caus A 1 2 4 brain +mend e:c,repl,1 | What comes before it | Write down what happened in the hour before it went wrong. | The mistake is nearly always one hour older than you think.
easi A 3 2 5 leaf +mend e:c,bad2,1 | Half as hard | Make the good way easier by one step: laid out, prepared, closer. | You're not lazy. The way is just badly built.
more2 B 8 2 5 flag +feed2 e:c,deep7,1 | A bit further than yesterday | Go a small step further each day than the day before. | Where you're good you notice small steps. That's why it's fun there.
time5 B 10 2 4 clock +feed2 e:c,push,1 | Your best hour for it | It gets the hour in which you're most awake. | Most people give their best hour to the things they like least.
line2 M 12.5 2 5 target /mend /feed2 /bedt /tell2 e:sh,LIFE | Better than average | Do one thing today that lifts the day above your usual one. | You don't compete with anybody. Only with your ordinary Tuesday.
wind C 15 2 4 lamp +bedt e:sh,MOOD | The day gets quieter | In the last hour nothing exciting any more. | You can't brake from a hundred to zero.
wake2 C 17 2 5 sun +bedt a:WAKE e:c,rhyt2,1 | One end is fixed | Get up at your time. | Fix one end of the night, and the other will follow.
join D 22 2 5 flag +tell2 e:sh,SOCIAL | With somebody | Twice a week you do it together with somebody. On the others, alone. | Alone you're faster. Together you're still there in March.
than5 D 24 2 4 heart +tell2 e:c,give2,1 | Notice what others do | Say thank you once a day for something that made yours easier. | You didn't get here alone. Look around.
repl A 1 3 5 repair +caus e:c,even5,2 | Put something in its place | When the moment comes, do the replacement you've chosen. | You can't leave a gap. Something always moves in.
bad2 A 3 3 5 shield +easi e:fr | The emergency version | On bad days there's a version of it that takes two minutes. | You're not saving the result. You're saving the thread.
deep7 B 8 3 6 brain +more2 e:c,peak2,2 | Learn from somebody better | Find out one thing a day about how the really good ones do it. | You've already got far with what you have. Imagine that with a map.
push B 10 3 5 bolt +time5 e:sh,PROD | Let it pull something along | Right after your strongest thing you do one small thing that you avoid. | The swing is there. Use it before it's gone.
less2 D 12.5 3 5 leaf +line2 t2 e:sv | Take something away | Leave out one thing a day that brings nothing. | You've added enough.
rhyt2 C 15 3 5 clock +wind e:c,stor5,2 | A day with a rhythm | Eat, work, rest and sleep at about the same times. | Your body likes surprises less than you do.
nigh5 C 17 3 5 lamp +wake2 e:sh,MOOD | The last hour is slow | Nothing new after ten: no plans, no news, no arguments. | What you start late in the evening goes to bed with you.
give2 D 22 3 5 people +join e:c,stor5,2 | Do it for somebody | One thing a day from which somebody else gets something. | Goals that are only about you wear thin in the second month.
circ5 D 24 3 5 people +than5 e:sh,SOCIAL | Ask, and listen to the end | Ask one person a real question, and don't talk until the answer is over. | Most people wait for their turn. Whoever listens gets told the important things.
root2 A 2 4 6 hammer +repl +bad2 t2 e:pt,10 | At the root | Change the one circumstance from which it always begins. | You've treated the symptom long enough.
twoo B 9 4 6 star +deep7 +push t2 e:pt,10 | A second strength | You take your second-best number and treat it the same way. | Two strengths together are rarer than one great one.
rest5 C 16 4 6 bed +rhyt2 +nigh5 t2 e:pt,10 | A free evening a week | One evening a week with nothing in it. On the others, keep your rhythm. | A break that has no place in the calendar never comes.
open5 D 23 4 6 door +give2 +circ5 t2 e:pt,10 | Your door is open | Invite somebody, or say yes when you're invited. | Closeness doesn't grow out of messages. It needs a table and time.
nomo A 2 5 8 lock +root2 t3 e:ce,1 | Never twice | It may go wrong once. Never on two days running. | One slip is weather. Two are a climate.
peak3 B 9 5 8 rocket +twoo t3 e:ce,1 | A record you'd put on the wall | Every week you break your own best mark. The other days lead up to it. | You wanted to know how high it goes.
slow5 C 16 5 8 shield +rest5 t3 e:ce,1 | Calm on the worst day | Keep your rhythm on the day when everything comes at once. | Anybody can be calm on a Sunday. This is the test.
hard6 D 23 5 8 shield +open5 t3 e:ce,1 | When it gets uncomfortable | Bring up what you've been avoiding, kindly and on the same day. | A friendship that never survives an argument is only an acquaintance.
even5 A 2 6 9 star +repl +bad2 +root2 +nomo g:A,LIFE,14 | No weak spot | What was your lowest number is now one of many. | You'll have to look for a new excuse.
peak2 B 9 6 9 star +deep7 +push +twoo +peak3 g:A,LIFE,14 | That's what they know you for | Your strength is so clear that others ask you about it. | It carried the rest up with it. That was the plan.
calm5 C 16 6 8 star +rhyt2 +nigh5 +rest5 +slow5 g:A,LIFE,14 | A quiet engine | Your evening and your morning are the same all week, and you don't have to think about it. | Whoever is rested needs no willpower for the rest.
circl D 23 6 9 star +give2 +circ5 +open5 +hard6 g:A,LIFE,14 | Never alone with it | Every day, one person who knows how you really are. | What carries you is not a plan. It's who asks.
new2 M 12.5 7 6 map /even5 /peak2 /calm5 /circl m e:fr | Something you've never done | Once a week something for the first time. On the others, your order. | A life that only gets better but never different is a treadmill.
stor5 M 15 7 7 shield +line2 m e:c,wing,3 | Your hardest month | When everything comes at once, three small things keep standing. | You choose them now, while it's quiet.
wing M 13.7 8 14 rocket +new2 +stor5 m g:A,LIFE,14 | Your new normal | An ordinary day of yours, just as it is. | You pulled up your normal. That's the only record that counts.
smal R 5.5 4 3 flag h e:bk | The smallest useful thing | Do the smallest thing that still counts. | You fell out of the rhythm, not out of the sky.
^2 mend | Two things a day only for your lowest number.
^3 mend | Your lowest number comes first, every day, before everything else.
^2 feed2 | Two things a day to make your strongest number stronger.
^3 more2 | Go a clear step further each day than the day before, and write down how far.
^3 tell2 | Tell somebody in advance what you'll do today, and in the evening whether you did it.
> even5 | The Mender
> even5@3 | Unbreakable
> peak2 | The Specialist
> peak2@3 | One of a Kind
> wing | Free Flight
! easi | A better plan on the internet | Twelve weeks, everything new, everything at once. | Finish mine first>bet,3,1 | Take one idea from it>dbl | Keep scrolling>none
> calm5 | The Still Point
> calm5@3 | Unshakeable
> circl | The Gathering
> circl@3 | Never Walk Alone
"""
private const val F_MAKE = """
= The spiral | Collect, make, show, and then again from the start. Each round is one size larger than the last.
~ R Supernova | A Collecting line | B Making line | C Showing line | D Workshop line | M Main line
root7 R 7 0 3 hammer s:L,10,14 e:ca,1 | Ten minutes with your hands | Ten minutes of making something, whatever it is. | Nobody starts with an idea. You start, and then it comes.
coll A 2 1 4 eye +root7 e:c,tiny,1 | Five things a day | Write down or photograph five things that catch your eye. | Ideas are mostly things you noticed earlier.
plac D 16 1 4 door +root7 e:c,B,1 | A place that stays set up | Leave your things lying ready, and put nothing away. | What you have to set up first doesn't get made.
time7 D 18.4 1 4 clock +root7 e:sh,FOCUS | The same half hour | Half an hour at the same time every day. | Inspiration comes to people it can find.
tiny B 7 2 5 star +coll o e:c,bigg,1 | Small enough to finish | Every day, make something so small that it's done today. | One big thing you never finish teaches you less than ten small ones.
box7 D 16 2 4 pen +plac e:c,A,1 | A box for bad ideas | Write down every idea, the silly ones too, and judge none of them. | The good ones come out behind the bad ones.
nolo D 18.4 2 5 phone +time7 e:c,frst,1 | Don't look while you make | No phone and no examples while you're working. | You can't listen to yourself while somebody else is talking.
frst C 12 3 4 people +tiny e:sh,SOCIAL | Show it to one person | Show one person what you made, without an excuse. | "It isn't good yet" is a way of hiding. One person is enough.
rest7 D 17.2 3 5 wave /box7 /nolo side e:fr | A day to fill up | Once a week you only look, read and walk. On the other days you make something. | A well fills up overnight, not while you're drawing water.
copy7 A 2 4 5 book +frst e:c,bigg,1 | Take one apart | Take something you admire and find out how it's made. | Everybody you look up to has copied. They just don't mention it.
with7 C 14.4 4 5 people +frst side e:sh,MOOD | For somebody | Make one thing for a certain person, and give it away. | It's easier to be brave for somebody else.
bigg B 7 5 6 flag +copy7 e:sh,PROD | Twice as big | One thing that takes a whole week. Work on it every day. | Something small shows that you can. Something bigger shows what you want.
miss C 12 6 5 eye +bigg e:ce,1 | Ask what's missing | Ask one person what's missing, and only listen. | Praise feels good and changes nothing.
own7 A 2 7 6 pen +miss t2 e:pt,10 | Three rules of your own | Write three rules for your work, and keep to them. | A style isn't something you find. It's what you leave out.
seri B 7 8 8 hammer +own7 t2 e:pt,5 | The same thing, ten times | The same idea every day, each time a little different. | After the fifth one the easy ideas are gone. That's when it starts.
stra C 12 9 8 shield +seri t3 e:ce,1 | In front of strangers | Put something where people see it who don't know you. | Friends are kind. Strangers are honest, and most of them don't care. Both are good for you.
next7 A 2 10 8 plane +stra t3 e:ce,1 | The next one already | On the day you finish something, begin the next. | The gap after finishing is where most people stop for good.
done7 B 7 11 9 star +miss +seri +next7 g:R,5 | It carries your name | Work on the one thing you'd put your name on. | It's never perfect. It's finished when you'd rather start the next one.
teac7 M 5.5 12 6 people +done7 m e:fr | Show somebody how | Show somebody one small step of what you do. | You only know what you're doing once you explain it.
dry7 M 14.4 12 7 shield /rest7 /with7 m e:c,life7,3 | The week without an idea | Make something every day in the week when nothing comes to you. | That week decides whether this is a phase or a part of you.
life7 M 10 13 14 rocket +teac7 +dry7 m g:R,10 | You make things | Make something every day, without asking whether today is a day for it. | At some point it isn't a project any more. It's how you look at the world.
smal R 7 3.5 3 flag h e:bk | One line only | One line, one stitch, one note. Nothing more today. | The thread is thin today. But it isn't torn.
^2 tiny | Every day, make something small that's done today and that you've never made before.
^3 tiny | Every day, make something small that's done today. Somebody sees it the same evening.
^3 bigg | One thing that takes a week. Work on it for an hour every day.
> done7 | The Maker's Mark
> done7@3 | Supernova
> life7 | A Star of Your Own
! frst | Somebody laughs at it | Maybe it wasn't even meant badly. | Show it to one more person>bet,3,1 | Put it away for two days>rest,2 | Shrug and go on>none
"""
private const val F_ORDER = """
= The islands | Four small worlds, and no bridge between them. Settle any two, and you've won back your order.
~ R Clear Signal | A Mail island | B Picture island | C Key island | D Paper island | M Main line
root8 R 9.6 0 3 eye s:L,10,14 e:ca,1 | Look at the pile | Write down once a day what you looked for and didn't find. | Digital mess doesn't smell. You only notice it when you're in a hurry.
inbo A 1 1 4 pen +root8 e:c,A,1 | Twenty a day | Answer, file or delete twenty messages. | A full inbox isn't your to-do list. It's everybody else's.
pict B 6.7 1 4 eye +root8 e:c,B,1 | The best one stays | Look through the pictures you took today, and keep the best of each. | In ten years you'll look for one picture, not for forty of the same.
keys C 12.4 1 4 lock +root8 e:c,C,1 | One password a day | Give one account a strong password of its own, in a password manager. | One leaked password opens every door that has the same lock.
pape D 18.1 1 4 book +root8 e:c,D,1 | One place for papers | Every paper goes into one box today, and a photo of it into one folder. | You only find things in places you've decided on.
unsu A 0 2 4 bell +inbo o e:sh,FOCUS | Unsubscribe from one | Unsubscribe from one newsletter, shop or group. | What never arrives doesn't have to be tidied.
twic8 A 2 2 5 clock +inbo o e:fr | Twice a day | You open your mail only at two fixed times. | Nobody who really needs you writes a mail.
old8 B 5.7 2 5 book +pict o e:sh,MOOD | One old month | Go through one old month of pictures. | It goes faster than you think, and you'll smile more than once.
scre B 7.7 2 4 phone +pict o e:c,albu,1 | Screenshots don't stay | Delete today's screenshots, or write down what they were for. | A screenshot is a note without a sentence.
two8 C 11.4 2 4 shield +keys o e:fr | A second lock | Turn on two-step sign-in for one account. | Your mail account comes first. Whoever has that one has all the others.
dele C 13.4 2 4 door +keys o e:c,safe8,1 | Close an old account | Delete one account you no longer use. | What no longer exists can't be stolen.
name8 D 17.1 2 4 pen +pape o e:c,find,1 | Names you'd search for | Give five files a name you'd really search for. | "Document (7)" is a way of saying goodbye.
desk8 D 19.1 2 4 hammer +pape o e:sh,PROD | An empty screen | In the evening, nothing is left on your desktop or in your downloads. | The first thing you see decides how the day begins.
zero8 A 1 3 6 star /unsu /twic8 e:pt,5 | Empty by evening | Your inbox is empty in the evening. | Empty doesn't mean answered. It means decided.
albu B 6.7 3 6 star /old8 /scre e:pt,5 | One for the wall | Choose one picture a day for an album or for the wall. | Pictures nobody looks at are only data.
safe8 C 12.4 3 6 star /two8 /dele e:pt,5 | A copy somewhere else | Check that your backup is running, and open one file from it. | A backup you've never opened is a hope, not a backup.
find D 18.1 3 6 star /name8 /desk8 e:pt,5 | Found in ten seconds | Find one thing in under ten seconds. If you can't, give it another place. | Order isn't pretty. Order is fast.
auto8 M 8 4 6 rocket /zero8 /albu /safe8 /find n:2 t2 e:pt,10 | Let it run by itself | Set up one rule, one filter or one automatic copy. | Whatever a machine can tidy, you never have to tidy again.
fami M 11.2 4 5 people /zero8 /albu /safe8 /find t2 e:sh,SOCIAL | For somebody else | Help somebody with the one thing you've just learned. | Somebody you love uses the same password everywhere. You know they do.
diet M 8 5 8 shield +auto8 t3 e:ce,1 | Nothing new comes in | No new app, no new account and no new subscription. | Bailing out water is pointless while the tap is running.
five8 M 11.2 5 8 clock +auto8 t3 e:ce,1 | Five minutes for all four | One look at each island: mail, pictures, keys and papers. | Order isn't a state. It's an appointment.
orde8 M 9.6 6 9 star /zero8 /albu /safe8 /find n:2 +auto8 +diet +five8 g:R,5 | Everything has its place | Whatever you need today, you find it the first time. | You don't notice it when it works. That's how you know it does.
phon8 M 7.6 7 6 phone +orde8 m e:fr | The phone as well | One screen of apps, and nothing on it that you haven't used this month. | The thing you pick up a hundred times a day deserves the most order.
lost8 M 11.6 7 7 wave /zero8 /albu /safe8 /find m e:c,calm8,3 | The day everything is gone | Imagine your phone falls into the water, and fix the one thing you'd miss most. | Whoever has thought it through once sleeps differently.
calm8 M 9.6 8 14 rocket +phon8 +lost8 m g:R,10 | Clear signal | Leave no loose ends in the evening. | What's left is what matters. That was the point all along.
smal R 9.6 2.5 3 flag h e:bk | Delete one thing | One picture, one mail or one file. That's enough for today. | The pile didn't get bigger today. That counts.
^2 inbo | Answer, file or delete forty messages.
^3 inbo | Your inbox gets smaller every day, however much arrives.
^3 pict | Look through today's pictures, and keep no more than three.
> orde8 | The Archivist
> orde8@3 | Not One Loose End
> calm8 | Silence on All Channels
! root8 | You find something that hurts | A message or a picture of somebody who isn't in your life any more. | Look at it, and keep it>dbl | Put it in a folder for later>none | Take the evening off>rest,1
"""
private const val F_WILD = """
= The delta | Every fork is a decision, and there are two on each way. Four mouths lead to the sea, and you only ever see one.
~ R Off Course | A Outside line | B City line | C Night line | D Taste line | M Main line
root9 R 9 0 3 plane s:L,10,14 e:ca,1 | One wrong turn a day | Take a street, a stop or a shop you've never been to. | You don't need a journey. You need one turn you've never taken.
outd A 4 1 5 run +root9 !town e:c,A,1 | Out of the city | Half an hour where nothing is built. | For people who breathe better under trees. You go looking for quiet, and find out what was so loud.
town B 14 1 5 people +root9 !outd e:c,B,1 | Into the crowd | Half an hour in a part of town you don't know. | For people who wake up where something is going on. You go looking for places, and find people.
pack A 1.6 2 4 door +outd e:fr | A bag by the door | A bag stands ready with water, a jacket and something to eat. | Most adventures fail at the packing.
hour9 A 4 2 5 sun +outd o e:sh,MOOD | The same place, another hour | Go out at a time you never go out: very early, at noon, at dusk. | One path at three times of day is three paths.
tram B 14 2 5 plane +town o e:sh,SOCIAL | The last stop | Ride to a stop you've never got off at, and walk back a bit. | A city is made of edges. Most people only know the middle.
alon9 B 16.4 2 4 eye +town e:fr | A table for one | Eat or drink something somewhere on your own, without your phone. | After ten minutes you notice that nobody is looking at you. That stays with you.
rain9 A 4 3 6 wave +hour9 t2 e:pt,10 | In any weather | You go, whatever comes down from the sky. | No good story begins with sunshine.
spea B 14 3 6 people +tram t2 e:pt,10 | Ask a stranger | Ask somebody for the best place around here, and go there. | People love being asked. They only never say so.
noma A 4 4 7 shield +rain9 t3 e:ce,1 | Without the blue dot | Find your way without the map on your phone. | You only know a place once you've been lost in it.
nopl B 14 4 7 shield +spea t3 e:ce,1 | Without a plan | Set off without a goal, and turn where it looks interesting. | A plan only finds what you already knew.
nigh9 C 1.6 5 5 moon +hour9 +rain9 +noma !summ path e:c,star9,1 | Stay until dark | Stay outside until it's really dark. | For people who want it quiet. Everything gets bigger when you see less.
summ A 6.4 5 5 flag +hour9 +rain9 +noma !nigh9 path e:c,furt,1 | Always to the top | Up to the highest point you can reach today. | For people who need a goal in front of them. The view is the smaller part of it.
tast9 D 11.6 5 5 food +tram +spea +nopl !talk9 path e:c,cook9,1 | Something you can't pronounce | Taste or cook something you've never had. | For people who travel with their tongue. Every kitchen is a country.
talk9 B 16.4 5 5 people +tram +spea +nopl !tast9 path e:c,writ9,1 | One story a day | Get somebody to tell you something you didn't know. | For people who collect people. Everybody has one good story. Most were never asked for it.
star9 C 1.6 6 5 eye +nigh9 e:sh,SLEEP | One thing in the sky | Learn the name of one thing you can see up there. | What has a name, you find again. Even in ten years.
furt A 6.4 6 5 run +summ e:sh,STEPS | A bit further than yesterday | Go one bend further than last time. | You always turn back just before it gets good.
cook9 D 11.6 6 5 people +tast9 e:sh,WATER | Let somebody taste it | Share what you've found with somebody. | A new taste on your own is half a new taste.
writ9 B 16.4 6 5 pen +talk9 e:sh,MOOD | Three lines about it | Write down in three lines what you heard. | What isn't written down turns into "somebody once told me".
sky9 C 1.6 7 9 star +star9 g:K,6 | The night belongs to you | Be outside once it's dark, and don't be in a hurry. | You used to walk faster in the dark. You don't any more.
peak9 A 6.4 7 9 star +furt g:K,6 | Up here | Reach a place today that you had to work for. | It isn't about the mountain. It's about knowing that you'll get up there.
tabl9 D 11.6 7 9 star +cook9 g:K,6 | A table full of strangers | Eat something you couldn't have named a month ago. | Your world got bigger, one plate at a time.
book9 B 16.4 7 9 star +writ9 g:K,6 | They tell you everything | Listen to somebody until they're really finished. | You didn't become louder. You became somebody people tell things to.
some M 9 8 6 people /sky9 /peak9 /tabl9 /book9 m e:fr | Take somebody along | Take somebody to a place you've found. | Showing something is the second way of discovering it.
home9 M 13.4 8 7 shield /pack /alon9 m e:c,worl,3 | A tourist at home | Look at your own street as if you had flown here for it. | Whoever finds something new here finds it everywhere.
worl M 11.2 9 14 rocket +some +home9 m g:R,10 | Off the map | Do one thing every day that you've never done before. | You're not looking for adventure any more. It's simply how you walk through the day.
smal R 9 3.5 3 flag h e:bk | Around the block | Once around the block, the other way round. | It counts. You saw every house from the other side.
^2 root9 | Take two turns you've never taken.
^3 outd | An hour where nothing is built.
^3 town | An hour in a part of town you don't know.
> sky9 | The Stargazer
> sky9@3 | Keeper of the Night
> peak9 | The Summit
> peak9@3 | Above the Clouds
> tabl9 | The Long Table
> tabl9@3 | A Taste of Everything
> book9 | The Storyteller
> book9@3 | A Thousand Voices
> worl | Off the Map
! root9 | It's raining, and the sofa is warm | You had something in mind for today. | Go anyway>dbl | Go tomorrow and the day after>bet,2,1 | Stay in>none
"""
private val TEXTS = mapOf("make" to F_MAKE, "order" to F_ORDER, "wild" to F_WILD, "sleep" to F_SLEEP, "screen" to F_SCREEN, "body" to F_BODY, "food" to F_FOOD, "run" to F_RUN, "lift" to F_LIFT, "study" to F_STUDY, "mind" to F_MIND, "quit" to F_QUIT, "reset" to F_RESET, "social" to F_SOCIAL, "exam" to F_EXAM, "skill" to F_SKILL, "words" to F_WORDS, "morning" to F_MORNING, "money" to F_MONEY, "home" to F_HOME, "free" to F_FREE)
/** Every tree, read when it is first needed. */
val TREES: Map<String, Tree> by lazy { TEXTS.mapValues { (k, v) -> Tree.read(k, v) } }
/** The trees flights from before 2.4 stand on. A mission that is newer has only one. */
val OLD_TREES: Map<String, Tree> by lazy { val l = OLD_LAYOUT.trim().split("= ").filter { it.isNotBlank() }.associate { b -> b.trim().lines().let { it[0].trim() to it.drop(1) } }; TREES.mapValues { (k, t) -> l[k]?.let { Tree.read(k, TEXTS.getValue(k), it) } ?: t } }
