package com.lifetracker.app.engine

/*
 * General rules: what studies found in other people. They fill the map until your own days say something.
 *
 * Each one was read at its source, at least the abstract, on 1 January 2027. docs/map.md has the table, and what was left out and why.
 * Nothing here is advice about health, and no rule is about an illness. When a study also measured one, the rule doesn't mention it.
 */

/** [from] and [to] are circles of the map; "idea:Coffee" is a tracker of that name. [way]: 1 more of it goes with more, -1 with less. */
class Rule(
    val id: String, val from: String, val to: String, val way: Int, val proof: Proof,
    /** What was really found. */ private val found: Pair<String, String>, /** Who took part. */ private val who: Pair<String, String>, /** What it can't tell you. */ private val limit: Pair<String, String>,
    val authors: String, val year: Int, val journal: String, val doi: String,
) {
    val text: String get() = two(found.first, found.second)
    val people: String get() = two(who.first, who.second)
    val but: String get() = two(limit.first, limit.second)
    val source: String get() = "$authors, $year, $journal"
    val link: String get() = "https://doi.org/$doi"
}

/** What your days say about a rule. */
enum class Agree {
    /** Too few days of your own. The rule stands alone. */ OPEN, /** Your days show the same. */ SAME, /** Your days show the opposite. */ OPPOSITE, /** Enough days, and it doesn't show. */ QUIET }

/** A rule next to your own days. [line] is the dotted one, [own] the one that replaces it. [days]: days you have for it. */
class RuleState(val rule: Rule, val line: Tie, val own: Tie?, val days: Int, val agree: Agree) {
    /** Which of the two is being shown, in one sentence. */
    val text: String get() = when (agree) {
        Agree.OPEN -> (ENOUGH - days).coerceAtLeast(1).let { k -> if (days >= ENOUGH) two("From studies. Your days don't vary enough yet to compare.", "Din studii. Zilele tale seamănă încă prea mult între ele ca să le putem compara.") else if (k == 1) two("From studies. One more day of your own, and you see if it's true for you.", "Din studii. Încă o zi de-a ta și vezi dacă e valabil și la tine.") else two("From studies. $k more days of your own, and you see if it's true for you.", "Din studii. Încă $k zile de-ale tale și vezi dacă e valabil și la tine.") }
        Agree.SAME -> two("From your own days. Studies found the same.", "Din zilele tale. Studiile au găsit același lucru.")
        Agree.OPPOSITE -> two("From your own days. Studies found the opposite.", "Din zilele tale. Studiile au găsit opusul.")
        Agree.QUIET -> two("Studies found it. Your $days days don't show it so far.", "Studiile au găsit asta. În cele $days zile ale tale nu se vede, deocamdată.")
    }
}

val RULES: List<Rule> = listOf(
    Rule("sleep-mood", "SLEEP", "MOOD", 1, Proof.META, "People who lost sleep felt less joy and other good feelings afterwards." to "Cine a pierdut din somn a simțit după aceea mai puțină bucurie și mai puține emoții bune.", "154 experiments, 5,717 healthy people from 7 to 79" to "154 de experimente, 5,717 oameni sănătoși între 7 și 79 de ani",
        "It is about losing sleep. It doesn't say that extra sleep makes a good day better." to "E vorba de somn pierdut. Nu spune că somnul în plus face o zi bună și mai bună.", "Palmer et al.", 2024, "Psychological Bulletin", "10.1037/bul0000410"),
    Rule("sleep-focus", "SLEEP", "FOCUS", 1, Proof.TRIAL, "Two weeks with 6 hours in bed or less made attention worse day by day. People hardly noticed it themselves." to "Două săptămâni cu cel mult 6 ore în pat au slăbit atenția tot mai mult, zi după zi. Oamenii aproape că nu și-au dat seama.", "48 healthy adults from 21 to 38, in a sleep lab" to "48 de adulți sănătoși între 21 și 38 de ani, într-un laborator de somn",
        "In a large trial at home in India, 27 minutes more sleep changed nothing in thinking or work (Bessone et al., 2021)." to "Într-un experiment mare din India, făcut la oameni acasă, 27 de minute de somn în plus nu au schimbat nimic la gândire sau la muncă (Bessone et al., 2021).", "Van Dongen et al.", 2003, "Sleep", "10.1093/sleep/26.2.117"),
    Rule("sleep-kcal", "SLEEP", "KCAL", -1, Proof.META, "After short nights people ate about 385 kcal more." to "După nopți scurte, oamenii au mâncat cu vreo 385 kcal mai mult.", "11 experiments, 172 people" to "11 experimente, 172 de oameni",
        "Short experiments. More or less food is neither good nor bad here." to "Experimente scurte. Aici, mai mult sau mai puțin nu înseamnă bine sau rău.", "Al Khatib et al.", 2017, "European Journal of Clinical Nutrition", "10.1038/ejcn.2016.201"),
    Rule("bed-sleep", "BED", "SLEEP", -1, Proof.WATCH, "Teenagers whose parents set their bedtime on school nights went to bed earlier and slept more." to "Adolescenții cărora părinții le stabileau ora de culcare în timpul săptămânii se culcau mai devreme și dormeau mai mult.", "385 pupils from 13 to 18 in Australia" to "385 de elevi între 13 și 18 ani din Australia",
        "Watched, not tested: nobody was picked by chance. On weekends the difference was gone." to "Doar observat, nu testat: nimeni nu a fost ales prin tragere la sorți. În weekend diferența dispărea.", "Short et al.", 2011, "Sleep", "10.5665/SLEEP.1052"),
    Rule("coffee-sleep", "idea:Coffee", "SLEEP", -1, Proof.META, "Caffeine cut the night by about 45 minutes. To keep the night as long as before, a coffee had to be almost 9 hours before bed." to "Cofeina a scurtat noaptea cu vreo 45 de minute. Ca noaptea să rămână la fel de lungă, cafeaua trebuia băută cu aproape 9 ore înainte de culcare.", "24 studies put together" to "24 de studii puse laolaltă",
        "It depends on how much and how late. Your tracker counts cups, not hours." to "Depinde cât și cât de târziu bei. Contorul tău numără cești, nu ore.", "Gardiner et al.", 2023, "Sleep Medicine Reviews", "10.1016/j.smrv.2023.101764"),
    Rule("stress-sleep", "idea:Stress", "SLEEP", -1, Proof.WATCH, "After an evening with more stress than usual people slept less. After a short night they had more stress the next day." to "După o seară mai stresantă decât de obicei, oamenii au dormit mai puțin. După o noapte scurtă, au fost mai stresați a doua zi.", "326 young adults, over 2,500 nights" to "326 de tineri, peste 2,500 de nopți",
        "Watched, not tested. It works in both directions." to "Doar observat, nu testat. Merge în ambele sensuri.", "Yap et al.", 2020, "Sleep", "10.1093/sleep/zsz250"),
    Rule("exer-sleep", "EXER", "SLEEP", 1, Proof.META, "People who exercised slept a little longer and a little better." to "Cine a făcut mișcare a dormit ceva mai mult și ceva mai bine.", "66 studies put together" to "66 de studii puse laolaltă",
        "The effect on the length of sleep was small. It differed by age, sex and time of day." to "Efectul asupra duratei somnului a fost mic. A depins de vârstă, sex și ora din zi.", "Kredlow et al.", 2015, "Journal of Behavioral Medicine", "10.1007/s10865-015-9617-6"),
    Rule("exer-mood", "EXER", "MOOD", 1, Proof.META, "People who moved more felt a little better, in experiments too." to "Cine s-a mișcat mai mult s-a simțit puțin mai bine, și în experimente.", "Many studies with healthy people, from children to old age" to "Multe studii cu oameni sănătoși, de la copii la bătrâni",
        "A small effect, and the studies differ a lot. Bad feelings didn't get fewer." to "Un efect mic, iar studiile diferă mult între ele. Emoțiile neplăcute nu s-au împuținat.", "Buecker et al.", 2021, "Health Psychology Review", "10.1080/17437199.2020.1760728"),
    Rule("exer-focus", "EXER", "FOCUS", 1, Proof.META, "After one session of exercise people did slightly better on thinking tests." to "După o singură repriză de mișcare, oamenii s-au descurcat cu puțin mai bine la teste de gândire.", "79 studies put together" to "79 de studii puse laolaltă",
        "The effect is very small. Tests in a lab aren't a day at school." to "Efectul e foarte mic. Testele din laborator nu sunt o zi de școală.", "Chang et al.", 2012, "Brain Research", "10.1016/j.brainres.2012.02.068"),
    Rule("steps-mood", "STEPS", "MOOD", 1, Proof.TRIAL, "A short walk put people in a better mood, even when they expected the opposite." to "O plimbare scurtă le-a ridicat oamenilor dispoziția, chiar și când se așteptau la contrariul.", "3 experiments" to "3 experimente",
        "It was measured right after the walk, not over a whole day." to "S-a măsurat imediat după plimbare, nu pe o zi întreagă.", "Miller and Krizan", 2016, "Emotion", "10.1037/a0040270"),
    Rule("outside-mood", "idea:Time outside", "MOOD", 1, Proof.META, "A short time in nature gave people more good feelings and slightly fewer bad ones." to "Puțin timp în natură le-a adus oamenilor mai multe emoții bune și ceva mai puține neplăcute.", "32 studies, 2,356 people" to "32 de studii, 2,356 de oameni",
        "It is about nature. A busy street may not do the same." to "E vorba de natură. O stradă aglomerată poate că nu face la fel.", "McMahan and Estes", 2015, "The Journal of Positive Psychology", "10.1080/17439760.2014.994224"),
    Rule("water-focus", "WATER", "FOCUS", 1, Proof.META, "People who were short of water did worse on tests of attention." to "Oamenii cărora le lipsea apă s-au descurcat mai slab la teste de atenție.", "33 studies, 413 people" to "33 de studii, 413 oameni",
        "Mostly when more than 2% of body weight was missing. Drinking more than you need wasn't tested." to "Mai ales când lipsea peste 2% din greutatea corpului. Nu s-a testat ce se întâmplă dacă bei mai mult decât îți trebuie.", "Wittbrodt and Millard-Stafford", 2018, "Medicine & Science in Sports & Exercise", "10.1249/MSS.0000000000001682"),
    Rule("phone-mood", "PHONE", "MOOD", -1, Proof.TRIAL, "Students who kept to 2 hours of phone a day for three weeks felt better than those who changed nothing." to "Studenții care au stat cel mult 2 ore pe zi pe telefon, timp de trei săptămâni, s-au simțit mai bine decât cei care nu au schimbat nimic.", "111 healthy students" to "111 studenți sănătoși",
        "They knew which group they were in. Six weeks later the phone time was up again, and the numbers were close to where they began." to "Știau din ce grup fac parte. După încă șase săptămâni stăteau iar mult pe telefon, iar cifrele erau aproape ca la început.", "Pieh et al.", 2025, "BMC Medicine", "10.1186/s12916-025-03944-z"),
    Rule("phone-focus", "PHONE", "FOCUS", -1, Proof.TRIAL, "Two weeks without internet on the phone made people better at staying with one task." to "Două săptămâni fără internet pe telefon i-au ajutat pe oameni să rămână mai bine la o singură sarcină.", "467 people, picked by chance who began first" to "467 de oameni, iar sorții au hotărât cine începe",
        "Only one in four kept it up as planned. Calls, messages and the computer stayed allowed." to "Doar unul din patru a respectat planul. Apelurile, mesajele și calculatorul au rămas permise.", "Castelo et al.", 2025, "PNAS Nexus", "10.1093/pnasnexus/pgaf017"),
    Rule("phone-sleep", "PHONE", "SLEEP", -1, Proof.WATCH, "Children and teenagers who used a phone or tablet at bedtime more often slept too little." to "Copiii și adolescenții care foloseau telefonul sau tableta la culcare dormeau mai des prea puțin.", "20 studies, 125,198 pupils from 6 to 19" to "20 de studii, 125,198 de elevi între 6 și 19 ani",
        "Watched, not tested. It is about the phone at bedtime, and the app counts the whole day." to "Doar observat, nu testat. E vorba de telefonul de la culcare, iar aplicația numără toată ziua.", "Carter et al.", 2016, "JAMA Pediatrics", "10.1001/jamapediatrics.2016.2341"),
    Rule("social-mood", "SOCIAL", "MOOD", 1, Proof.WATCH, "People felt happier in the moments when they were talking with others, quiet people too." to "Oamenii erau mai fericiți în momentele în care vorbeau cu alții, chiar și cei retrași.", "256 people, asked 4 times a day for a week" to "256 de oameni, întrebați de 4 ori pe zi timp de o săptămână",
        "Watched, not tested. A good mood can also bring people together." to "Doar observat, nu testat. Și buna dispoziție îi poate aduna pe oameni.", "Sun, Harris and Vazire", 2020, "Journal of Personality and Social Psychology", "10.1037/pspp0000272"),
    Rule("gifts-mood", "spend:Gifts", "MOOD", 1, Proof.TRIAL, "Students who bought something for a stranger in need were happier right after than those who bought it for themselves." to "Studenții care au cumpărat ceva pentru un străin aflat la nevoie au fost imediat după mai fericiți decât cei care și-au luat ceva pentru ei.", "712 students, a repeat of an older study" to "712 studenți, o repetare a unui studiu mai vechi",
        "In two larger parts people only remembered such a purchase. One found nothing, the other a small difference." to "În alte două părți, mai mari, oamenii doar și-au amintit o astfel de cumpărătură. Una nu a găsit nimic, cealaltă o diferență mică.", "Aknin et al.", 2020, "Journal of Personality and Social Psychology", "10.1037/pspa0000191"),
    Rule("mood-prod", "MOOD", "PROD", 1, Proof.TRIAL, "People who had just been cheered up got about 12% more done in a paid task." to "Oamenii cărora tocmai li se ridicase dispoziția au lucrat cu vreo 12% mai mult la o sarcină plătită.", "3 experiments" to "3 experimente",
        "Short tasks in a lab, not a day of school or work." to "Sarcini scurte în laborator, nu o zi de școală sau de muncă.", "Oswald, Proto and Sgroi", 2015, "Journal of Labor Economics", "10.1086/681096"),
)
