# What drives what, and the page of a metric

For the sessions that build the pages. Everything is in the shared engine, without Android: `Drives.kt`, `Rules.kt`, `DriveWords.kt`, `MetricPage.kt`.

**All texts come out finished in the language of the app.** They are written in both languages in these files, not in `ro.json`. Passing them through `tr` again changes nothing.

## The map

```kotlin
val map = snap.drives()              // once per snapshot, off the main thread
```

| You need | Call | Example |
|---|---|---|
| The circles | `map.things` | `map["SLEEP"]!!.name` is "Sleep". `cat` is the area, `sort` the shape: `METRIC`, `HABIT`, `TRACKER`, `MONEY`, `MISSION`, `TEST`, `EVENT`. `days == 0`: nothing logged yet |
| How big a circle is | `map.weight[key]` | 0 to 1. Give 0 a small size, it isn't an error |
| Its colour | `map.tone[key]` | 1 good for you, -1 costs you, 0 not clear. Flights are orange by `sort` |
| The list "What moves you" | `map.moves(12)` | the circles with the most weight, biggest first |
| What to draw | `map.shown(own, rules, missions, tests, least)` | the four switches and the slider: `map.shown(least = .2)` |
| What drives it | `map.drivers("SLEEP")` | `line.from.name` "Phone time", `line.short` "-26 min", `line.good` -1 |
| What it drives | `map.driven("SLEEP")` | `line.to.name` "Mood", `line.short` "+1.1" |
| What came on the same days | `map.together("MOOD")` | direction not clear. Draw it **without an arrow**, under its own heading |
| A flight, before and since | `map.since("cq:" + id)` | `row.of.value(row.before)`, `row.of.value(row.since)`, `row.clear` only when it is more than luck |
| The rules | `map.rules` | `state.agree`, `state.text`, `state.rule.text`, `.people`, `.but`, `.source`, `.link` |
| Why it is empty | `map.missing` | "12 more days with two values each, and the map starts to look for lines." |

One line on a page (the class is called `Tie`, because `Line` was taken):

```kotlin
val l = map.driven("SLEEP").first()
l.text    // After more sleep than usual, your mood was 0.8 higher.
l.note    // They went together. No proof.        <- always show this under it
l.extra   // something to add, often empty
l.luck    // Luck alone would do this about once in 400 times.
l.days    // 180     l.strength // .41, the thickness
```

- `l.basis`: `DAYS` solid, `SINCE` flights and events, `TESTED` the only one that proves something, `RULE` dotted.
- `l.way`: `FIRST` one arrow, `BOTH` two, `OPEN` none.
- For `SINCE`, `before` and `since` are the two averages. For `TESTED` they are days without and days with it.
- A rule has no number, only `↑` or `↓`. Other people's numbers aren't yours.
- `map.early` is true while there is no line of your own. Sizes and colours then come from the rules, so say so on the page.
- **When a rule is replaced,** `state.own` is the line to draw, and `state.line` stays away. `state.text` says which of the two is shown.

### When there is a line

1. At least 30 shared days (the app's own setting), at least 8 on each side.
2. Weekdays and, from 90 values on, seasons are taken out first. Days that resemble each other count for less.
3. Luck has to be unlikely **after counting every pair that was tried** (Benjamini and Hochberg, 2%), and the link at least 0.15. The other pages use 5%, but the map asks hundreds of questions at once.
4. Where the page of links or the page of habits asks the same question, it has to pass there too. So the map may miss a line that another page shows, but never says the opposite.
5. Direction: a night is over before its day begins, so sleep to mood is the same row, and mood to sleep is the next one. Between two things of the same day there is an arrow only when one says something about the other's next day, beyond what that carries over by itself.
6. Things that are parts of each other get no line: steps and exercise, calories and protein, spending and its categories, a habit that ticks itself from steps and the steps.

7. Flights and events: the 30 days before against the days since, or the weeks around an event. Seasons can't be taken out of so few days, so the bar is higher. What a flight set out to change is asked on its own.
8. Rare amounts, such as gifts or income, count as happened or not.

Bedtime to sleep is the exception: part of it is arithmetic, and `extra` says so.

## The page of a metric

```kotlin
val p = snap.metricPage("SLEEP")     // null when there is no such thing
```

Keys: a stat by name (`"MOOD"`), `"habit:3"`, `"own:<id>"`, `"plan"`, `"spend:Gifts"`, `"cq:<id>"`, `"trial:<id>"`, `"event:Exams"`. Flights use the same ones.

| Part | Where | Example |
|---|---|---|
| The last 90 days | `p.last90` | `value`, `usual` (the white line), `goal`, `met` for bright or dark |
| Right now | `p.now` | `p.of.value(p.now!!.value)` "7 h 45", `ago` 0 today, `usual`, `change` with `good`, `goal` 22 to 30, `row` 8, `best` value and day |
| How often | `p.often` | `bins`, and `most` for "most nights: 7 to 8 h" |
| By weekday | `p.week` | `mean`, Monday first. `stands` 7: Sunday is best. Null: no weekday stands out, so say nothing |
| The year | `p.year` | `level` 0 empty, 1 to 5 |
| What drives it, what it drives | `p.drivers`, `p.driven`, `p.together` | as above, `line.from.key` opens the next page |
| Rules about it | `p.rules` | only those your own days haven't replaced |
| Flights, experiments, events | `p.since` | then `last90` is empty and `now` null |
| A total | `p.parts` | total screen: `PC`, `PHONE` |
| What is missing | `p.missing` | "11 more days for how often." Draw no chart for a null part |
| One thing to do | `p.todo` | `what` is the button, `text` and `why` the words, `idea` goes into `startIdea` |

Food and weight have no record, no best weekday, no good or bad, and nothing to do except logging them.

## The 18 rules

Each was opened and read on 1 January 2027, at least its abstract, on Europe PMC or PubMed, or for the two that aren't there, as OpenAlex keeps it from the journal (`outside-mood`, `mood-prod`). None is marked as withdrawn. ↑ more goes with more, ↓ more goes with less.

| Rule | What was found | How sure | For whom | What it can't say | Source |
|---|---|---|---|---|---|
| `sleep-mood` ↑ | People who lost sleep felt less joy and other good feelings afterwards. | many studies | 154 experiments, 5,717 healthy people from 7 to 79 | It is about losing sleep. It doesn't say that extra sleep makes a good day better. | Palmer et al., 2024, *Psychological Bulletin*, [10.1037/bul0000410](https://doi.org/10.1037/bul0000410) |
| `sleep-focus` ↑ | Two weeks with 6 hours in bed or less made attention worse day by day. People hardly noticed it themselves. | controlled experiment | 48 healthy adults from 21 to 38, in a sleep lab | In a large trial at home in India, 27 minutes more sleep changed nothing in thinking or work (Bessone et al., 2021). | Van Dongen et al., 2003, *Sleep*, [10.1093/sleep/26.2.117](https://doi.org/10.1093/sleep/26.2.117) |
| `sleep-kcal` ↓ | After short nights people ate about 385 kcal more. | many studies | 11 experiments, 172 people | Short experiments. More or less food is neither good nor bad here. | Al Khatib et al., 2017, *European Journal of Clinical Nutrition*, [10.1038/ejcn.2016.201](https://doi.org/10.1038/ejcn.2016.201) |
| `bed-sleep` ↓ | Teenagers with a fixed bedtime on school nights went to bed earlier and slept more. | only observed | 385 pupils from 13 to 18 in Australia | Parents had set the bedtime, and nobody was picked by chance. On weekends the difference was gone. | Short et al., 2011, *Sleep*, [10.5665/SLEEP.1052](https://doi.org/10.5665/SLEEP.1052) |
| `coffee-sleep` ↓ | Caffeine cut the night by about 45 minutes. To keep the night as long as before, a coffee had to be almost 9 hours before bed. | many studies | 24 studies put together | It depends on how much and how late. Your tracker counts cups, not hours. | Gardiner et al., 2023, *Sleep Medicine Reviews*, [10.1016/j.smrv.2023.101764](https://doi.org/10.1016/j.smrv.2023.101764) |
| `stress-sleep` ↓ | After an evening with more stress than usual people slept less. After a short night they had more stress the next day. | only observed | 326 young adults, over 2,500 nights | Watched, not tested. It works in both directions. | Yap et al., 2020, *Sleep*, [10.1093/sleep/zsz250](https://doi.org/10.1093/sleep/zsz250) |
| `exer-sleep` ↑ | People who exercised slept a little longer and a little better. | many studies | 66 studies put together | The effect on the length of sleep was small. It differed by age, sex and time of day. | Kredlow et al., 2015, *Journal of Behavioral Medicine*, [10.1007/s10865-015-9617-6](https://doi.org/10.1007/s10865-015-9617-6) |
| `exer-mood` ↑ | People who moved more felt a little better, in experiments too. | many studies | Many studies with healthy people, from children to old age | A small effect, and the studies differ a lot. Bad feelings didn't get fewer. | Buecker et al., 2021, *Health Psychology Review*, [10.1080/17437199.2020.1760728](https://doi.org/10.1080/17437199.2020.1760728) |
| `exer-focus` ↑ | After one session of exercise people did slightly better on thinking tests. | many studies | 79 studies put together | The effect is very small. Tests in a lab aren't a day at school. | Chang et al., 2012, *Brain Research*, [10.1016/j.brainres.2012.02.068](https://doi.org/10.1016/j.brainres.2012.02.068) |
| `steps-mood` ↑ | A short walk put people in a better mood, even when they expected the opposite. | controlled experiment | 3 experiments | It was measured right after the walk, not over a whole day. | Miller and Krizan, 2016, *Emotion*, [10.1037/a0040270](https://doi.org/10.1037/a0040270) |
| `outside-mood` ↑ | A short time in nature gave people more good feelings and slightly fewer bad ones. | many studies | 32 studies, 2,356 people | It is about nature. A busy street may not do the same. | McMahan and Estes, 2015, *The Journal of Positive Psychology*, [10.1080/17439760.2014.994224](https://doi.org/10.1080/17439760.2014.994224) |
| `water-focus` ↑ | People who were short of water did worse on tests of attention. | many studies | 33 studies, 413 people | Mostly when more than 2% of body weight was missing. Drinking more than you need wasn't tested. | Wittbrodt and Millard-Stafford, 2018, *Medicine & Science in Sports & Exercise*, [10.1249/MSS.0000000000001682](https://doi.org/10.1249/MSS.0000000000001682) |
| `phone-mood` ↓ | Students who kept to 2 hours of phone a day for three weeks felt better than those who changed nothing. | controlled experiment | 111 healthy students | They knew which group they were in. Six weeks later the phone time was up again, and the numbers were close to where they began. | Pieh et al., 2025, *BMC Medicine*, [10.1186/s12916-025-03944-z](https://doi.org/10.1186/s12916-025-03944-z) |
| `phone-focus` ↓ | Two weeks without internet on the phone made people better at staying with one task. | controlled experiment | 467 people, picked by chance who began first | Only one in four kept it up as planned. Calls, messages and the computer stayed allowed. | Castelo et al., 2025, *PNAS Nexus*, [10.1093/pnasnexus/pgaf017](https://doi.org/10.1093/pnasnexus/pgaf017) |
| `phone-sleep` ↓ | Children and teenagers who used a phone or tablet at bedtime more often slept too little. | only observed | 20 studies, 125,198 pupils from 6 to 19 | Watched, not tested. It is about the phone at bedtime, and the app counts the whole day. | Carter et al., 2016, *JAMA Pediatrics*, [10.1001/jamapediatrics.2016.2341](https://doi.org/10.1001/jamapediatrics.2016.2341) |
| `social-mood` ↑ | People felt happier in the moments when they were talking with others, quiet people too. | only observed | 256 people, asked 4 times a day for a week | Watched, not tested. A good mood can also bring people together. | Sun, Harris and Vazire, 2020, *Journal of Personality and Social Psychology*, [10.1037/pspp0000272](https://doi.org/10.1037/pspp0000272) |
| `gifts-mood` ↑ | Students who bought something for a stranger in need were happier right after than those who bought it for themselves. | controlled experiment | 712 students, a repeat of an older study | In two larger parts people only remembered such a purchase. One found nothing, the other a small difference. | Aknin et al., 2020, *Journal of Personality and Social Psychology*, [10.1037/pspa0000191](https://doi.org/10.1037/pspa0000191) |
| `mood-prod` ↑ | People who had just been cheered up got about 12% more done in a paid task. | controlled experiment | 3 experiments | Short tasks in a lab, not a day of school or work. | Oswald, Proto and Sgroi, 2015, *Journal of Labor Economics*, [10.1086/681096](https://doi.org/10.1086/681096) |

Coffee, stress and time outside appear only when somebody has a tracker of that name, in English or Romanian. So 15 rules are there from the first minute and 18 with all three.

Your own days replace or contradict a rule as soon as they have a line for it. Without a line, the app says "Your days don't show it so far" from 60 shared days on, not earlier.

### Left out, and why

| From the plan | Why not |
|---|---|
| Regular sleep and grades | Good studies, but the app has no grades |
| Bright screen before bed | 12 people. Replaced by phone and sleep, with 20 studies |
| Too little water and mood | Only 25 women, in a study partly paid for by a seller of bottled water, and on one of the days they took a drug that removes water. Water and attention stands on 33 studies |
| Walking and new ideas, testing yourself, a small step forward | The app measures neither ideas nor learning nor progress |
| At most 30 minutes of social media | It was about feeling low. Phone and mood has a newer trial about well-being |
| Phone in another room | Later studies found much less or nothing |
| Protein and muscle, a food note and weight | The app doesn't measure muscle, and no rule should push weight |
| Paying by card, noticing amounts, sad shopping | Not something the app logs as a number a day, or found only in a few people |
| Writing down good things | Hardly better than any other small task (Davis et al., 2016). It stays an experiment in the lab |
| Missing a single day | It says that nothing happens. That is no line |

Also read and left out: exercise and energy (none where a placebo was used), sleep and getting work done (a large trial at home found nothing), one night without sleep and company (18 people), naps and focus, a wandering mind and mood.
