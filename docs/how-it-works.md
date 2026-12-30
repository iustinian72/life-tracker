# How Life Tracker works

[Back to the front page](../README.md)

## A simple way to start

1. **Pick two or three categories** you're curious about and turn off the rest.
2. **Log for 30 days.** It takes a minute or two each evening. Blank fields are fine.
3. **Open Trends.** After two or three months the app can start to show what goes with your better days.
4. **Test one thing** in the Experiment Lab, or fly one Moonshot. Both are in Ace, the version with everything in it.

**Why it may help.** Across 138 experiments, people who were prompted to monitor their progress were more likely to reach their goals ([Harkin et al., 2016](https://doi.org/10.1037/bul0000025)). In a study of new habits, missing a single day made no real difference ([Lally et al., 2010](https://doi.org/10.1002/ejsp.674)). The app includes 36 studies in plain words, with their sources.

## The calculations

These are the default settings. Goals, weights and most limits can be changed in the app.

### From a day to a score

1. **Each value is scored from 0 to 100** against the goal you had on that day. Steps, for example, score `min(100, 100 × steps / goal)`. Calories and macros score 100 within 5% of the target and fall to 0 at 50% off.
2. **Each category is a weighted average** of its values. At least half of the category's weight has to be logged, otherwise it stays blank instead of guessing.
3. **The Life Score** combines the categories and gives the weakest one extra influence, so one strong area can't hide a neglected one:

$$\text{Life Score} = 0.8 \cdot \frac{\sum_c w_c\, s_c}{\sum_c w_c} + 0.2 \cdot \min_c s_c$$

Here $s_c$ is the score of a category and $w_c$ its weight. A blank value is skipped, and a 0 counts as a real zero. A new goal applies from its own date, so earlier days keep the goal they had.

People who start in Lite or Pico get a simpler rule: whatever they log counts, even if it's less than half.

### Finding patterns

| Step | Method |
|---|---|
| Remove the weekly rhythm | Subtract the average for that weekday, so "Saturdays are different" isn't mistaken for a pattern |
| Remove the seasons | From 90 days on, compare every value with the three weeks before and after it. Steps and mood both rise in spring, and without this step 200 of 200 simulated people were shown a link that only came from the calendar |
| Measure the link | Pearson correlation, for the same day and for the next day |
| Count independent days | Neighbouring days resemble each other, so $T$ days are worth $T_e = T \cdot \frac{1-ab}{1+ab}$, where $a$ and $b$ are the day-to-day correlations of the two values |
| Filter out chance | $z = \sqrt{T_e - 9} \cdot \mathrm{artanh}(r)$ gives a p-value, and the Benjamini-Hochberg rule at 5% decides, given how many links were checked |
| Call it a "personal law" | It passes the filter, from at least 30 days, and \|r\| ≥ 0.30 |
| Show the uncertainty (Ace) | 95% confidence interval by Fisher transformation, and a two-sided p-value |

Most people see no personal law in the first two months. That's on purpose: the app stays quiet instead of guessing.

- **Habit groups** (Core and Ace) are habits joined by positive links that pass the same filter, from 60 days.
- **Behind the ups and downs** splits the Life Score $L$ into one part per category and one for the weakest category. The share of a part $A$ is $\mathrm{Cov}(A, L) / \mathrm{Var}(L)$, and the shares add up to 100%.

In simulations, 0.7 to 4.3% of people with unrelated habits were shown a false pair. The method follows a proposal by Andrei Pana, who also reviewed version 1.15 and suggested many of the safety fixes in 1.16.

**Limits:** a correlation isn't a cause, so the app says "goes with" and never "causes". About 1 in 20 links shown can still be chance. The numbers above come from simulated people, not real ones.

### Testing one change

The Experiment Lab splits the days into pairs and lets chance decide which half of each pair is "on". Good weeks and weekends can't lean on one side. Results stay hidden until the end. Then the app replays the experiment: it picks the days again, 4,000 times, and counts how often chance alone makes a difference at least as large ($p \le 0.05$). This is a randomisation test for a single person. Before the start, the same is done with your past days, which shows how large a change the plan would find 8 times out of 10.

Repeating an experiment until it works would always work in the end, so all tries at the same question are also weighed together. In simulations, 2.3 to 7% of experiments without any effect still "found" one, around the 5% the test allows. Plans that promised to find a change 8 times out of 10 found it in 78% of cases.

How sure you can be is worked out from the careful guess that most changes do little: the difference starts from a bell curve around zero, 0.4 normal swings wide, and your days move it from there. In simulations with known truths, it was right as often as it said. **Tiers:** S is proven and at least 0.8 swings large, A is proven, B is at least 90% likely but not proven, C shows no difference, and F is proven to be worse.

<p align="center">
<img src="shots/lab-day.webp" width="30%" alt="The day of an experiment, with the days so far as a ring">
&nbsp;&nbsp;
<img src="shots/lab-body.webp" width="30%" alt="How a change could work, and what a study found">
</p>

### When a goal will be reached

| Goal | Method |
|---|---|
| Something you drift towards: weight, average steps, sleep, screen time | A trend line over 60 days that trusts recent days more. Its uncertainty, widened because a pace changes by itself, gives the range of dates |
| Something you add up: kilometres this month, a savings pot | 1,000 possible futures, put together from stretches of your own past |

A goal you drift towards gets a date only when the direction is at least 90% certain. In simulations the range held in 76 to 100% of cases, depending on how much the pace itself kept changing.

### Forecasting tomorrow

Four models compete on your last 60 days, and the one with the smallest error (RMSE) makes the forecast:

| Model | Idea |
|---|---|
| Weekday baseline | The average of recent days with the same weekday |
| Trend line | Least squares over the last 28 days |
| Smoothing | Holt's method with a damped trend |
| Regression | Yesterday's value plus sleep or screen time |

Forecasts are shown with an 80% range and a confidence level. The range is measured for each of the next seven days separately, so it grows with the distance, and it gets wider by itself when fewer than 8 in 10 real values landed inside. The app shows how often it was right.

## How a Moonshot works

Every one of the 21 missions has a **focus tree**: 22 to 39 focuses, written by hand, each with something to do every day and the reason why it comes at that point.

- **One focus at a time.** It takes a number of held days, usually three to nine. Where your log can answer, it does.
- **Every tree has a shape of its own.** A long road that only splits at the end, a web where everything can be reached from two sides, stairs where nothing ever closes, a vault with three locks, four islands without a bridge.
- **Paths that shut each other out.** Guard the evening or guard the morning, cold turkey or the fence. Each path stands on a coloured area, with a red OR between them. If you take one, the other area closes for this flight.
- **Branches that belong together.** Where branches join, a plus means that all of them are needed, and 1/2 means that one of the two is enough.
- **A finished focus changes the rest of the flight.** It shortens others, forgives a missed day, loosens conditions or opens a chart. It works as long as you keep it; after a few days without, it goes dark.
- **Conditions come from your log.** "Bedtime on target on 5 of the last 7 days" opens a focus. What you already do is skipped.
- **Decisions.** After three dark days, ten in a row or halfway and behind, something happens and you choose. A bad stretch opens a hidden focus.

<p align="center">
<img src="shots/tree-focus.webp" width="30%" alt="One focus with its reason and its effect">
&nbsp;&nbsp;
<img src="shots/debrief.webp" width="30%" alt="The debrief of a mission">
</p>

| | Held days it takes | A missed day | Conditions | In the tree | Moon, 45 days |
|---|---|---|---|---|---|
| **Tier I** | about 6 out of 10 | the first is free, then one day back | two days milder | the basic tree | 570 points |
| **Tier II** | 3 out of 4 | one day back | one day milder | three more focuses, harder tasks | 1,440 points |
| **Tier III** | nearly 9 out of 10 | two days back, and nothing new while two old ones are dark | as written | two more, the hardest tasks, endings of its own | 3,100 points |

The number of days is worked out from the shortest way through the tree, so every mission, path and length asks for the same share. A test flies all of them.

**Only reaching an ending in time is a landing** and opens the next tier. From 65% of the way you get a third of the points, below that the mission has failed, and turning back early brings none. The debrief shows what cost you most days, taken from your own log. For every change you write down, the app compares the ten days before with the days since. That shows what came after, not what caused it. To find out what causes something, use the laboratory.
