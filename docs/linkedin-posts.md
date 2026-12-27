<!--
  Why:  the 16-week plan says what each post is about; this file is the copy. Drafting all sixteen
        before the first one goes out is what decides whether the run lasts sixteen weeks or four.
  What: every post in full — hook, body, asset spec, first comment, hashtags, and the repo file that
        proves each claim.
  Result: a weekly 45 minutes of screenshot + fact-check, not of writing from a blank page.
  Changelog: 2026-10-10 — Created. Companion to linkedin-showcase-plan.md.
             2026-10-11 — Reframed for a first-ever LinkedIn post: W01 opens on it, W15 calls back
             to it, and the standing rules now assume a brand-new account with no following.
             2026-10-12 — Rebuilt as a story that starts small and gets deeper. New W01 (why I
             started) makes it sixteen weeks; the rules post moved to W04 and the AI block to
             W10–W14. Voice lowered from manifesto to someone a few years in, posting their work
             for the first time: em dashes cut from 47 to a handful, aphorisms kept only in the
             last third, and the process (what I got wrong, what I am unsure of) added early.
             2026-10-18 — W02 rewritten after W01's comments said it was hard to follow for
             non-engineers: same facts, no vocabulary (Long, HALF_EVEN, value class, property test,
             lint detector all moved to the first comment), 183 words, no em dashes, and the
             name-heuristic trade-off from ADR-0001 closes its [what did you try first?] placeholder.
             2026-10-18 — W02's asset became a poster in W01's drawing (build_w02_money.py), for the
             same reason the copy changed; the lint-error terminal shot is kept for replies.
             2026-10-28 — W03's poster, row 2: reworded to the constraint in plain words, "the
             AI explains the number, it mustn't change it" over "only listed renderings pass".
             2026-10-27 — W03 written as a story and given its poster (build_w03_lakh.py): the
             half-hour job the standard library could not do, the larger question behind it, then
             the rule. Its drafted asset (a side-by-side screenshot of the two groupings) became a
             reply, for the same reason W02's terminal shot did. The stated 190-word ceiling for
             W02-W03 was corrected to the ~225 both actually are.
             2026-10-19 — W02 reshaped as a story: the callback opening was cut (it broke the
             stands-alone rule), the body now escalates add → divide → enforce → the hole that is
             still open, and the poster's headline and rows were redrawn to match beat for beat.
             2026-11-05 — W04 rewritten as a story for a non-technical reader and given its poster
             (build_w04_rules.py). Fact-check corrected the draft's "six lint rules enforce the
             seven": two guard other things, and rules 1 and 2 are guarded by tests. Rules reordered
             so the four guarded ones come first.
             2026-11-07 — W04 copy replaced with a hand-written edit, and its poster given two headline
             options (w04-before, w04-principles) in place of "Seven rules. Four have a guard."
             2026-11-07 — W05 rewritten and given its poster (build_w05_checks.py). Fact-check found
             both main claims in the old draft false; see the section. Hashtags changed after research.
             Same day: post and poster rows made word-for-word the same, in the same order.
             2026-11-07 — Week list added from LinkedIn's export. W05 is now the SIP post with a
             corrected claim and its own poster (build_w05_sip.py); the checks post moved to W07
             (build_w07_checks.py); later dates moved one week. W14 and W16 corrected against the repo.
             2026-11-09 — W05 rewritten for a reader new to investing, with its poster; newcomer check added.
             2026-11-11 — W06 rewritten under the newcomer check as one idea, the hidden location in a
             receipt photo, with its poster (build_w06_receipt.py). Old title dropped: ML Kit's usage logger
             means "never leaves your phone" overclaims.
             2026-12-06 — W08 rewritten as a story for a newcomer, after a fact-check found the old draft's
             "thresholds are not in the code" false (ADR-0017's typed mirrors) and "every number" an overclaim.
             2026-12-16 — W09 rewritten as a story for a newcomer (the device run that found two leftovers)
             and given its poster (build_w09_erase.py). Hashtags changed to newcomer ones.
             2026-12-17 — W09's poster replaced by build_w09_glance.py: one annotated phone, built for a
             single glance in the feed. The post text is unchanged.
             2026-12-27 — New W10 on permissions, with its poster (build_w10_switches.py), after a
             look at the live profile and analytics. The old W10 is kept, unscheduled.
-->

# The sixteen posts, in full

**How to use this.** Each week: copy the fenced block, take the asset, fact-check the one number
against the proof link, post Tuesday 09:30 IST, paste the first comment immediately, reply to
everything for 24 hours.

**Standing rules** (from the plan, §2.2 and §1.5): under 250 words · hook in the first 210
characters · one asset · ends in a question · three hashtags · link in the first comment, not the
body · demo data only in every screenshot · never imply it is on the Play Store · never a rupee of
advice.

**Standing rules for the assets.** One type scale for every poster in the run:

| Role | Size | On the W01 sheet |
|---|---|---|
| Title | **94** | the headline, three lines, its first two words in the accent |
| Heading | **32** | each problem |
| Subheading | **24** | each feature name |
| Text | **22** | the line explaining the feature |

Header and footer labels sit outside the scale and are capped at **18px** (16 in practice). The
title is the only golden-ratio step left in the scale; heading, subheading and text sit close
together on purpose, so the three rows read as one block under one headline.

**Two faces, no more.** Bricolage Grotesque sets the title and nothing else; Instrument Sans sets
everything else, including the brand lockup, the labels and the numerals. The monospace is gone.

**Frame and rhythm:** 72px of side padding, 32px above and below every row, a 38px circular marker
in a 72px gutter, and the repo URL left-aligned at the foot. The sheet is **1200x1280**. The header
is the brand lockup alone — "Rekhon · Personal financial adviser" — with nothing on the right.
Behind it all, a two-blob wash in the accent at 26% and 14%, off the top-right and bottom-left
corners. The dark sheet's hairlines are `#182221`, not the `--line` token: once the wash came up
behind them they read louder than the light sheet's, so they step back.

> **Watch the word "adviser."** The plan's own risk table (§1.5) says never to frame this as
> financial advice: the app is not SEBI-registered, and "personal financial adviser" is the phrase a
> regulated adviser uses. The product rule is P-07, advice never orders. If a post ever pairs that
> subtitle with a specific rupee recommendation, that is the line crossed.

No series counter ("01 / 16"), no "India-first" tag, and no "one post every Tuesday" line on the
sheet: that belongs in the post copy, where it costs nothing.

**The arc.** The run is deliberately sequenced shallow to deep, because nobody arrives ready for
the architecture. W01–W04: the problem, then the two rules a non-specialist can feel, then the
rulebook. W05–W09: what went wrong, and what the app does for a person. W10–W14: the AI subsystem,
in increasing depth. W15–W16: the licence argument and the ask.

**Length follows the arc.** W01 is 140 words. W02–W03 were planned at under 190 and both came out
at ~225 once they were written as stories rather than lists: the wrong turn each one has to record
(the W01–W05 voice rule) costs a paragraph that a list does not pay for. They keep the other half
of the rule, which is the part that matters — no jargon in the body, and no em dashes. W04–W09 sit around 215–235. W10–W16 may use the full 250. The point is that the posts
get denser as the run goes on, not that any week hits a number.

**Voice.** Write as what I am: a few years into the job, building something large alone, posting it
for the first time. Concretely that means no lines that legislate for other people's codebases, no
closing aphorism before W10, and at least one sentence per post in W01–W05 about the part I got
wrong or still am not sure about. The closing question still asks about *their* system.

**Starting from zero.** W01 is my first post on LinkedIn at all, not just the first of this series.
I have never posted here before. Three consequences that apply to all sixteen:

1. **Say it once, in W01.** The first post names it plainly, which is both honest and the reason a
   stranger reads the second line. No other post opens with "I'm new here"; after W01 the work is
   the credential, and repeating it reads as apology.
2. **Every post stands alone.** Nobody has read the previous one. No post may open with "as I said
   last week", assume W01 for context, or need the series to make sense. Re-state the one line of
   setup each time (*"a personal-finance app that runs entirely on the phone"*) and move on.
3. **Early reach will be small, and that is not a signal.** A new account with no following gets
   tens of impressions, not thousands. Judge the first four posts on whether they are true and
   clear, not on numbers, and treat distribution as the separate job it is (plan §2.6).

**Newcomer check before posting (added 2026-11-09, the second time a reader said they could not follow).**
Could someone outside tech and finance retell the post after one read? So: lead with the surprise, not
the product. One idea and one worked example. Explain every term the first time it appears. Technical
names go in the first comment. Show it to one such person before it goes out.

**Voice check before posting:** would an engineer who has built something hard read this and think
*"yes, that is how it goes"*? If it reads like a brochure, cut the adjectives and add a number.

---

## The week list

Dates moved one week on 2026-11-07: LinkedIn's export shows no post after 28 Oct, so W04 is still to go.
Figures are from that export, dated 7 Nov, so W01 had two more weeks than W03 to collect views.

| Week | Date | Post | Status and evidence |
|---|---|---|---|
| W01 | Wed 14 Oct | Why I started | Posted. 497 impressions, 10 reactions, 6 profile viewers |
| W02 | Wed 21 Oct | Money as whole paise | Posted. 394 impressions, 9 reactions, 5 profile viewers, 1 follower |
| W03 | Wed 28 Oct | ₹1,23,456.78 | Posted. 183 impressions, 5 reactions, 2 profile viewers |
| W04 | Tue 10 Nov | Seven rules | To post. Two claims open, see its section |
| W05 | Tue 17 Nov | Your money grew 12%. The screen says 6%. | Rewritten for newcomers. Moved up from W07, figures recomputed |
| W06 | Tue 24 Nov | A receipt photo can save where you were standing | Rewritten for newcomers 2026-11-11. Claims checked: EXIF strip, bundled ML Kit, encrypted store. Old title dropped, see section |
| W07 | Tue 01 Dec | The check that never passed | Ready. Moved from W05. GitHub Actions: 85 runs, none passed |
| W08 | Tue 08 Dec | A score you can't check is a verdict | Rewritten as a story 2026-12-06. Claims checked; three old claims corrected, see section. Poster built for v1: headline B, light ground, w08-working.png (build_w08_verdict.py). v2, a story version, added 2026-12-06 with its own poster (build_w08_verdict_v2.py) |
| W09 | Tue 15 Dec | Every test passed. The net worth was still there. | Rewritten as a story for newcomers 2026-12-16. Claims checked: ADR-0060 §1, §2, §5, §6, ADR-0057, nine workers in `app/.../work/`, the screen's backup string. Poster chosen 2026-12-17: w09-glance(-dark).png (build_w09_glance.py) |
| W10 | Tue 29 Dec | Four permissions. Say no to all four. | Scheduled on LinkedIn for 2:00 PM. Claims checked against the code 2026-12-27. Poster: w10-switches(-dark).png. "Numbers from math" is unscheduled, and W11 onward need new dates |
| W11 | Tue 29 Dec | A real LLM on the phone | Figures checked: ADR-0079. Still needs a run on real hardware |
| W12 | Tue 05 Jan | A truncated download | Figures checked: ADR-0079 |
| W13 | Tue 12 Jan | Stricter check than gate | Claim checked: ADR-0080 |
| W14 | Tue 19 Jan | Testing sentences | 46 cases checked. Corrected "four defects" to two, per ADR-0080 §4 |
| W15 | Wed 27 Jan | Open source as proof | Licence files checked. Moved off Republic Day |
| W16 | Tue 02 Feb | What I am looking for | Two false claims removed. Update its numbers on the day |

## W01 · Posted Wed 14 Oct 2026 · Why I started building a finance app for one person

**Pillar:** Product · **Job of this post:** give the reader the problem before any of the
engineering. Also the first thing I have ever posted on LinkedIn, so it says so once and then
spends its words on the why. No list, no jargon.

**The body and the poster carry the same three beats, in the same order** — what was left, the
month-end budget, the bank login — so the image reads as the trailer and the post as the thing
itself. Change one and change the other, or they stop shaking hands.

```
I spent the last three months solving my own problem. I have never posted here before,
so I will start with it.

I wanted to know whether I could afford something, and I could not answer it. Three
things were in the way. I knew what I had spent, not what was left. My budget told me on
the 31st, when it was too late to change the month. And every app that offered to fix
that wanted my bank login, my SMS inbox, or a cloud account holding my whole ledger
first. That is a lot to hand over for a chart.

So I built the one I wanted. It runs entirely on the phone. No account, no server, no
sign-in. Android and Kotlin, not on the Play Store yet.

What does your money app know about you?
```

**Asset:** `docs/design/posters/w01-problem.png` (ground `#fefefe`) or `w01-problem-dark.png`
— 1200x1280, the same sheet in both grounds, regenerated by
`python3 docs/design/posters/build_w01_problem.py` and screenshotted in headless Chrome at
1200x1280, `--force-device-scale-factor=2`.

It is the post in one image: the headline, then three problems in my own words, each answered by
the feature that exists because of it. No screenshot, no series counter, no device. Every content
line follows the standing scale above (94 / 32 / 24 / 22) and the header and footer labels are 16px.
Each problem is numbered with a circular marker, and the repo URL sits at the sheet edge, faded,
because it is the last thing anyone needs to read.

Post the **dark** one — it cuts against the feed's white background. The light sheet is for slides,
print, or a light profile.

`phone-today-dark.png` / `-light` (1170x1830) are the bare prototype screen, kept for **replies**,
not for the post image: when someone asks to see the app, that is what you send. They come from
`docs/design/v2-prototype.html` (Today tab, seeded demo data, fixed "today" of Tue 13 Oct) and are
the **design prototype**, not the Android build — never call them a screenshot of the shipped app.

**First comment:** "The whole thing is public, including the decision records and the bugs I found
in my own gates: <repo link>"
**Hashtags:** `#AndroidDev #Kotlin #BuildInPublic`
**Proof:** `docs/concept-brief.md` §Problem
**Watch out:** the "I wanted to know whether I could afford something" line is the honest general
version, taken from the project's own problem statement. If there is a sharper real moment behind
starting this, swap it in; it will outperform the general version. Do not invent one.
**First-post housekeeping (W01 only):** the profile must be finished *before* this goes out, or a
first post sends people to an empty profile (plan §2.4). Say "I have never posted on LinkedIn
before" exactly once, as above: not "long-time lurker", not an apology for being new, and never
"I'm not sure anyone will read this", which invites nobody to. Expect single-digit comments; send
the post to ten people who would genuinely find it interesting rather than hoping the feed does it.
After posting, pin it to the profile's featured section. For the next sixteen weeks it is the post
that explains all the others to a first-time visitor.

---

## W02 · Posted Wed 21 Oct 2026 · Money is a `Long`, and `Double` fails my build

**Pillar:** Discipline · **Job:** the most relatable rule to any engineer who has touched money.
Second post, so it has to be understandable cold.

**Written for the reader who did not follow W01.** The comments on W01 said it was hard to follow
for people who are not engineers, so this draft states the same facts without the vocabulary: no
`Long`, no `HALF_EVEN`, no "value class", no "property test", no "lint detector", and not even
"binary floating-point arithmetic" — the number 0.30000000000000004 on screen is the explanation.
Each rule keeps its real name in the first comment, where the engineers who want it will look.
Nothing was softened to get there, and the numbers are the measured ones (200 seeded amounts,
every part count up to 97).

**It is written as a story, not a list of rules.** One problem that keeps opening: adding breaks,
so does dividing, so the rule became a build failure, and the build failure is still leaky.
"Adding was the easy half" is the hinge, and the hole at the end is W02's required process line.
It does **not** open on W01 ("last week I shared…"): nobody has read W01, and the stands-alone
rule above exists for exactly that. 221 words, no em dashes, hook inside 210 characters, three
hashtags.

```
0.1 plus 0.2 on a computer is not 0.3. You get 0.30000000000000004.

In most apps nobody notices. In a finance app it is the bug your user finds before you do.

So in Rekhon, the personal-finance app I have been building for three months, money is
never a decimal. Every figure is a whole number of paise, and the whole thing runs on the
phone. No account, no server.

Adding was the easy half.

Split 1,000 rupees three ways and one paisa is left over. It goes to the share that
rounding shortchanged most, and a test checks that across 200 random amounts, split every
way up to 97 parts. No paise invented, none lost. That test is the only reason I trust the
code.

Then I made the rule a build failure. Name a variable amount or balance, give it a decimal
type, and the build stops and tells you why.

It still has a hole. The check reads names, so money hiding under a name I did not think
of walks straight past it. Making it stricter would flag the animation maths that is meant
to be fractional, and I have not solved that.

Three months in, the decisions I spend longest on are the ones nobody will ever see.

What simple-sounding problem turned out to be much harder once you started building?
```

**Asset:** `docs/design/posters/w02-money-dark.png` (or `w02-money.png` on the light ground) —
1200x1280, W01's sheet in the same two grounds, regenerated by
`python3 docs/design/posters/build_w02_money.py` and screenshotted in headless Chrome at
1200x1280, `--force-device-scale-factor=2`.

Same drawing as W01 down to the type scale and the wash, because a series has to look like one by
its second week. The headline is the post's hinge — "Adding money was the easy half of getting the
paise right" — so the sheet sets the rows up instead of pre-stating their conclusion, and the three
rows are the post's three beats in the post's order: the computer that cannot add 0.1 and 0.2, the
paisa left over by a three-way split, and the rule nothing was checking. Row 3 ends on the hole the
post ends on, so the image is as honest as the copy. No rupee signs on row 1: 0.1 + 0.2 is the
universal version of that failure and needs no currency. Post the **dark** one, which cuts against
the feed.

The drafted asset was a terminal screenshot of the lint error, and that is now a **reply**: when an
engineer asks in the comments what the failure looks like, send the real red message with its file
and line, with the seeded violation named `totalAmount` or `balance` so the screenshot shows the
sentence in the post happening. It is the wrong lead image for a post whose whole job this week is
being readable by people who do not read terminals.
**First comment:** "The names behind the plain English: money is a `Long` of paise in a `Money`
value class, splits use largest-remainder distribution with `HALF_EVEN`, and the build-failing
check is a custom Android Lint detector over `Double`, `Float` and `BigDecimal`. Detector, word
list and the seeded property test: <repo link>. Six of these now guard money, time, coroutine
scopes, PII in logs, hardcoded strings and hand-rolled crypto."
**Hashtags:** `#Kotlin #AndroidDev #SoftwareEngineering`
**Proof:** ADR-0001 (`MONEY_WORDS`, and why detection is by name), `:lint/MoneyDoubleDetector`,
`Money.allocate`, `MoneySplitPropertyTest` (`SEED = 20_260_725`, `SAMPLES = 200`, `MAX_PARTS = 97`)
**The process line (W01–W05 rule), and it is on record:** the last two sentences are ADR-0001's own
trade-off, not a rhetorical flourish. Detecting money by type alone (flag every `Double`) was
considered and rejected there, because animation fractions, ratios and progress legitimately need
floating point, and the stated cost is that the name heuristic misses money in a badly named
variable. That resolves the old `[what did you try first?]` placeholder, so do not invent a
different wrong turn on top of it.
**Watch out:** the body says "one Money type" and never "value class", on purpose. If an engineer
asks in the comments, answer with the real names from the first comment rather than editing the
post. Say **six** lint rules, not five: ADR-0001 was written when there were five, and
`HandRolledCryptoDetector` landed after it.

## W03 · Posted Wed 28 Oct 2026 · ₹1,23,456.78 is not a formatting detail

**Pillar:** Product · **Job:** show that India-first is a design stance, not a locale file. Readable
by someone who does not write code.

**It is written as a story, not a rule.** The shape is the one that actually happened: a half-hour
job that the standard library could not do, then a second, larger question hiding behind it, then
the rule that came out of answering it. "Then the harder question turned up" is the hinge, the two
failed attempts at grouping are W03's required process line, and the closing line is the title of
the poster rather than a moral. It does **not** open on W02 or assume anyone read it. 227 words,
no em dashes, hook inside 210 characters (124), three hashtags.

```
Most apps show me ₹123,456.78. Nobody in India writes a number that way, so I read it
three times before it means anything.

Rekhon writes ₹1,23,456.78. It is a personal-finance app that runs entirely on the
phone, and I thought this part would take half an hour.

The standard formatter takes one grouping size, so ask it for the Indian one and it
quietly gives back the Western one. The locale-aware one is correct, then changes with
the device, so my tests would pass or fail by phone. So I wrote the rule out by hand.
Last three digits, then twos.

Then the harder question turned up. There is a language model in the app, writing
sentences about figures the maths already decided. Which other ways of writing a number
count as the same number?

That list is in the code now. ₹1,23,457 is allowed, because hiding less than a rupee is
reading, not lying. ₹1.5 lakh is allowed for ₹1,50,000, because it is exactly that.
"About ₹2 lakh" for ₹1.5 lakh is refused: a third of the figure gone, and the reader
cannot see it go. ₹123,456.78 is not on the list at all, so if it appears in a
sentence, something rewrote a number.

A formatter was the last place I expected a safety rule.

What does your app do with ₹1,50,000, and who decided?
```

**Asset:** `docs/design/posters/w03-lakh-dark.png` (or `w03-lakh.png` on the light ground) —
1200x1280, W01's sheet in the same two grounds, regenerated by
`python3 docs/design/posters/build_w03_lakh.py` and screenshotted in headless Chrome at
1200x1280, `--force-device-scale-factor=2`.

The drafted asset was "a side-by-side of the two groupings on a real screen", and it was replaced
because it is a picture of the smallest claim in the post. The argument is not that ₹1,23,456.78
looks better than ₹123,456.78; it is that deciding which ways of writing a number count as the
*same* number turned a formatter into a safety rule. A screenshot cannot say that. So the sheet
carries the post's three beats in the post's order: no standard formatter will write the Indian
grouping, the AI explains the number and must not change it, and "about ₹2 lakh" for ₹1.5 lakh is
a third of the figure gone. Row 2 says "only verified number formats are allowed" rather than
"only listed renderings pass" (reworded 2026-10-28): the sheet has to be readable by someone who
has never met the word *rendering*, and the row's subject is the constraint on the AI, not the
existence of the AI. The headline is the post's closing line, which works as a setup on
the sheet and as a landing in the copy. Post the **dark** one, which cuts against the feed.

The side-by-side screenshot is kept for **replies**: when someone asks what the difference looks
like on a real screen, send the dashboard in both groupings (demo data).
**First comment:** "The plain English, with the real names: Indian grouping is 2,2,3 and no stdlib
class does it (`DecimalFormat` takes a single grouping size and silently degrades to 1,23,456 →
123,456; `NumberFormat(en-IN)` is correct but moves with the platform's locale data), so
`MoneyFormatter` writes it out and `:core:model` keeps it Android-free. The 'same number' list is
`AllowedRenderings` in the guardrail engine, driven by a versioned rule row, `RULE-GRD-TRANSFORMS`.
Because it is an allowlist and not a tolerance, arithmetic fails by construction: ₹500 × 12 is not
a rendering of either number. <repo link>"
**Hashtags:** `#AndroidDev #Fintech #India`
**Proof:** `MoneyFormatter` (its own doc comment records both failed approaches), `AllowedRenderings`,
ADR-0048 §2–§4, `RULE-GRD-TRANSFORMS` in `ai/rules/rulebook.md`
**The process line (W01–W05 rule), and it is on record:** the two wrong turns in paragraph three
are not rhetorical. `MoneyFormatter`'s doc comment names them: `DecimalFormat` supports only one
grouping size so `#,##,##0.00` degrades to Western grouping ("verified, not assumed", it says), and
`NumberFormat.getCurrencyInstance(en-IN)` hands output to platform locale data that differs between
JDK versions and Android releases. Do not invent a different wrong turn on top of these.
**Watch out:** the body says "a list the code checks" and never "allowlist", "guardrail" or
"rendering". Those names live in the first comment. Say **refused**, not "blocked": the guardrail's
verdicts are pass, regenerate and refuse, and refuse is the one that matches. And "₹1.5 lakh is
allowed for ₹1,50,000" is only true *because it is exact* — never soften that into "lakh wording is
allowed", which is the opposite of what the rule says.

---

## W04 · Tue 10 Nov 2026 · Seven rules I wrote before I wrote any code

**Pillar:** Product · **Job:** plant the position, now that three posts have earned it. This is the
post W05–W16 are evidence for. Readable by someone who has never written code.

**This copy is a hand-written edit supplied on 2026-11-07 and overrides the earlier draft.** 372 words, over the
standing 250-word limit, with a callback opening and `**` markers, all kept as written. Open points
are under "Watch out".

```
Over the last few weeks, I've shared some problems I ran into while building Rekhon.

First, making sure money calculations don't lose a paisa. Then, making sure numbers are displayed correctly and AI-generated explanations don't change their meaning.

Both taught me something: **fixing a problem once doesn't mean it can't happen again.**

So before adding more features, I stepped back and wrote down seven rules I wanted Rekhon to follow.
1. The AI explains calculations. It never does the maths.
2. The app must work without an internet connection.
3. The same question should produce the same answer.
4. Money is always stored in whole paise.
5. Financial details stay on the phone unless the user explicitly agrees otherwise.
6. The app can suggest what to do, but the user always decides. It never moves money.
7. Every suggestion should come with an explanation.

Writing these rules took less time than figuring out how to enforce them.

Because a rule written in a document is only as reliable as the person remembering to follow it. And eventually, I'll probably write code that breaks one of my own rules without realising it.

So I started moving those rules into the build and test process.

The first four have automated checks:
- Use decimal types for money, and the build fails.
- Turn on airplane mode, and a test walks through the app to check that it still works.
- Run the same question repeatedly, and the result is checked for consistency.
- Money calculations are tested using whole paise.

The remaining three are harder.

Rule 5 has a partial safeguard. A check keeps financial details out of the app's own logs, but it doesn't prevent me from introducing a feature that sends those details elsewhere.

Rules 6 and 7 are tested feature by feature. That means a new screen could accidentally introduce an action without the right user control or leave out an explanation.

**And that's the gap I'm still trying to close.**

I've learned that building a feature correctly is one challenge. Making sure every future feature continues to follow the same principles is another.

How do you make sure the rules your team agrees on actually survive as a product grows?
```

**Asset:** two headline options, one to be chosen: `docs/design/posters/w04-before-dark.png` ("Before
the code, came seven rules. Four have a guard.") or `w04-principles-dark.png` ("Seven principles.
One ongoing engineering challenge."), each also on the light ground without `-dark`. 1200x1280,
regenerated by running `python3 build_w04_rules.py` from `docs/design/posters/` and screenshotting
in headless Chrome at 1200x1280, `--force-device-scale-factor=2`.

The sheet shows who checks each rule: solid marker for guarded, tinted for half guarded, hollow for
mostly me. **Deliberate departure from the frame:** seven one-line rows instead of three blocks, so
row padding is 27px rather than 32px. The type scale is unchanged. Post the **dark** one.
**First comment:** "The plain English, with the real names. Rule 1: every figure the LLM writes must
pass a numeric guardrail, and `guardrailEval` runs in CI. Rule 2: `offlineSmoke` runs in airplane
mode on an emulator, on the release path. Rule 3: golden-file tests, plus a lint rule against reading
the wall clock in domain code. Rule 4: a custom lint rule fails the build on a `Double` or `Float`
with a monetary name. Rule 5: another fails it on money or personal data in a log line. The rules
are in the repo's contributor file, binding on me and on any AI agent that touches the code: <repo
link>"
**Hashtags:** `#AndroidDev #Kotlin #BuildInPublic`
**Proof:** `CLAUDE.md` §1 and §3 (both in the first commit, `2fdefe1`, 2026-07-18, which has no
Kotlin in it) · `.github/workflows/ci.yml` (`guardrailEval`, `offlineSmoke`) · ADR-0064, ADR-0067 ·
`:lint/MoneyDoubleDetector`, `DomainClockDetector`, `PiiLoggingDetector`
**The process line (W01–W05 rule), and it is on record:** no build check catches a new network call
(rule 5). Rules 6 and 7 have per-feature tests such as `ReceiptRepositoryTest` and
`BudgetRepositoryTest`, but no app-wide check.
**Watch out:** (1) the four check bullets do not match the first four rules: two cover money and
none covers rule 1, whose guard is `guardrailEval`. (2) "before adding more features" conflicts with
the record, since the rules are in the first commit, before any code, and with the "Before the code"
headline. (3) The opening breaks the stands-alone rule and the post never says what Rekhon is.
(4) LinkedIn does not render `**`, so those markers would show as literal asterisks. (5) "Run the same question
repeatedly" should stay close to what the golden and seeded-determinism tests do. Never say six lint
rules enforce the seven: two guard other things, and rules 1 and 2 are guarded by tests.

---

## W05 · Tue 17 Nov 2026 · Your money grew 12% a year. The screen says 6%.

**Pillar:** Product · **Job:** the one a non-engineer can act on, and the easiest so far to comment on.
Chosen for this slot from the first three posts' analytics (see the week list). 224 words, no em dashes, hook 110 characters, three hashtags.

**Rewritten 2026-11-09 after a friend could not follow it.** The new shape: the surprise first, one
example, every term explained where it first appears, the app only at the end.

**Replaced 2026-11-11 with the author's own edit, formatted for LinkedIn** (no markdown: LinkedIn shows
`**` and `*` as literal characters, so the bold and italics became plain lines; dashes became • bullets).
One word changed from the author's text: "end of every month" became "start of every month", because
the figures are for money invested at the start. At the end of the month they would be about 5%, 19%,
34% and 85%. Known breaks from the series rules, kept on purpose by the author: 365 words (rule: under
250), five hashtags (rule: three). The poster rows read "After 1 year, total gain shows 6%" while the
post says "After 1 year: Total gain is about 6%", so `build_w05_sip.py` needs updating to match.

```
Imagine your investments are growing at 12% a year. But when you open your investment app after a year, it shows a total gain of only 6%.

Did something go wrong? Not necessarily. The app might just be answering a different question.

Let's take a simple example.

Say you invest ₹10,000 every month in a mutual fund. That's a Systematic Investment Plan (SIP). The first ₹10,000 has been invested for almost a year. The ₹10,000 you invested last month has barely had any time to grow. So when you look at the total amount invested versus its current value, the overall gain looks smaller.

Now, assuming a steady 12% annualised return and investing ₹10,000 at the start of every month, here's how that can look over time:

• After 1 year: Total gain is about 6%.
• After 3 years: Total gain is about 20%.
• After 5 years: Total gain is about 35%.
• After 10 years: Total gain is about 87%.

But in all four cases, the XIRR is 12%.

So what is XIRR?

It's the annualised rate of return that accounts for when each individual investment was made and how long it was invested.

Neither number is wrong. They just tell you different things.

Total gain tells you how much your investment has grown overall, relative to what you put in.

XIRR tells you the annualised rate at which your money has grown, accounting for the timing of your investments.

I came across this while building Rekhon. I realised that showing just one percentage could leave people with the wrong impression of how their investments are performing.

So Rekhon shows the total gain in rupees alongside XIRR.

But there's still something I'm thinking about: when a SIP is only a few weeks old, even a small change in value can translate into a surprisingly large annualised XIRR. How do I make sure that number doesn't mislead someone?

That's another small detail I'm learning to pay attention to while building a finance app.

This is an illustrative example assuming consistent returns, not an actual investment projection or financial advice. Real market returns vary.

Does your investment app show total gain, XIRR, or both?
```

**Asset:** `docs/design/posters/w05-sip-dark.png` (or `w05-sip.png` on the light ground) — 1200x1280,
W04's sheet in the same two grounds, regenerated by running `python3 build_w05_sip.py` from
`docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. Post the **dark** one.

**The image and the post say the same thing.** The headline is the post's first sentences, shortened.
Each row, read across, is a line of the post, and the note under the rows is its definition word for
word. Dots replace the numbered markers, because a 1 beside "After 3 years" reads as part of the sum.
**First comment:** "A real case from the engine's test file: twelve monthly instalments, where gain
over invested says 8.3% and XIRR says 15.67%. The figures in the post are an example I calculated:
₹10,000 at the start of each month, 12% a year on actual days, 6.4%, 19.7%, 35.2% and 86.8%, XIRR
12.00% each time. Not advice, and no fund is named on purpose. <repo link>"
**Hashtags:** `#PersonalFinance #India #Fintech #BuildInPublic #BuildingAnApp`
**Proof:** `domain/engines/investment/ENGINE.md`, `golden/investment.txt` (`sip-12`, `expect_bps=1567`),
`HoldingsScreen`, `holdings_return_over`
**The process line (W01–W05 rule), and it is on record:** the app has no minimum period for XIRR. It
shows the day count beside the rate and leaves it there, which is the open question in the post.
**Watch out:** the old title, "roughly double what your app shows", was only true near year one: by
year 2 the two numbers are about equal and after that gain over invested is the larger. Never bring
that title back, and never say apps get this wrong in general, because many show XIRR. No fund, stock
or product named, and no suggestion to buy or sell. The card, loan and budget material from the old
draft is cut so the post holds one idea; it is free for a later post.

---

## W06 · Tue 24 Nov 2026 · A receipt photo can save where you were standing

**Pillar:** Privacy · **Job:** the one that travels beyond engineers, with a tip any reader can use today.
Rewritten 2026-11-11 under the newcomer check. 222 words, no em dashes, hook 142 characters, three hashtags.
One idea: the hidden location in a photo, and what the app does before it keeps one.

```
When you take a photo of a receipt, your phone may also save where you were standing. It's hidden inside the photo file, so you never see it.

This is called a location tag. Many phone cameras add one when the setting is on.

A receipt already says what you bought, where and when. Add the exact spot, and one photo tells a stranger a lot about your day.

I'm building Rekhon, a money app that runs on your phone. You take a photo of a receipt, and it fills in the amount and the date for you.

Before Rekhon keeps a receipt photo, it does three things:

• It removes the hidden location.
• It reads the receipt on the phone, not on a server.
• It locks the photo with encryption, so only Rekhon can open it.

The location goes away because the app saves a fresh copy that holds only the picture. Everything hidden in the old file is left behind.

One thing is not done yet: a test on a real phone that checks the location is really gone. It should be. But "should be" isn't proof, so that test is next.

You can check your own phone today. Look for "location tags" or "save location" in your camera settings.

Did you know your photos could save where you took them?
```

**Asset:** `docs/design/posters/w06-receipt-dark.png` (or `w06-receipt.png` on the light ground), 1200x1280,
W05's sheet, regenerated by running `python3 build_w06_receipt.py` from `docs/design/posters/` and
screenshotting in headless Chrome at 1200x1280, `--force-device-scale-factor=2`. Post the **dark** one.

**v2 asset (2026-11-11):** `w06-receipt-v2.png` (light) and `w06-receipt-v2-dark.png`, from
`build_w06_receipt_v2.py`: the same words drawn in the Rekhon Design System from UX Pilot (Modern Mint
#2DD4BF on Slate, Outfit headings, Inter body, rounded cards, a mint hero card). The design system is a
light one, so the light sheet is its natural ground. Inter and the icons load from Google Fonts and
cdnjs, so render it online, with `--virtual-time-budget=8000` added to the Chrome command.

**The image and the post say the same thing.** Headline is the hook, shortened. The line above the rows,
each row, the "Not done yet" label and the tip under the rows are all word for word in the post
(checked by script). Filled dots are done; the hollow dot is the test that is not.
**First comment:** "How it works, for the engineers: the photo is decoded to a bitmap and re-encoded as a
JPEG, and a bitmap holds pixels only, so the EXIF block (GPS included) is not carried over. The reading
uses ML Kit's bundled text recogniser, which ships its model inside the app instead of downloading it.
The stored image is encrypted. Not yet done: a device test that asserts the EXIF is gone. <repo link>"
**Hashtags:** `#Privacy #India #Fintech #BuildInPublic #BuildingAnApp` (2026-11-17: the last two added to match W05). `#AndroidDev` from the old draft moved out: this post is for
people who use phones, not people who build apps.
**Proof:** `core/crypto/.../ReceiptImagePrivacy.kt` (decode and re-encode strips EXIF), `ReceiptImageStore.kt`
(sanitise → encrypt → write), `ml/ocr/build.gradle.kts` (bundled recogniser), `ReceiptCapture.kt` (the
system camera writes the photo, so the camera app's location setting is what adds the tag).
**The process line, and it is on record:** no test asserts the EXIF is removed. `ReceiptImagePrivacy`
says it needs a device and nothing on a device checks it. Writing that test closes the post's open line.
**Watch out:** never say "your receipts never leave your phone" or "nothing leaves the phone". The
photo is read on the phone, but ML Kit brings in Google's `datatransport` logger, which can send usage
statistics (not images) to Google, and the app has the INTERNET permission (`core/network`). Check
before any post claims more. Also cut from the old draft so the post holds one idea: SMS consent
(ADR-0059), chat hard-delete and the airplane-mode test. They are free for a later post, and the
airplane test has never run green in CI (see W07).

---

## W06b · Fri 27 Nov 2026 · A money app is built like a restaurant

**Pillar:** Engineering · **Job:** a short technical dive between W06 and W07, explaining the architecture
to someone who has never seen code, through one comparison. Added 2026-11-22, outside the sixteen-week
numbering so W07–W16 keep their numbers. **Third draft, not yet approved** (first: "About 60 small parts", replaced because a newcomer
needed a picture, not a count; second: three layers, replaced because it let a calculator seem to open the
database, which the code does not do). About 250 words, no em dashes,
three hashtags. One idea: the app is in four parts, and the part that does the maths holds no phone code.

```
A money app looks like one big program. Rekhon is built more like a restaurant.

I'm building Rekhon, a money app that runs on your phone. It has four parts, and each one is meant to talk only to the parts next to it.

• Screens are the waiters. They show you things and take your taps.
• The go-between is the runner. It fetches what's needed and passes it along.
• Storage is the pantry: a locked database on your phone.
• Calculators are the chefs. There are about 30, and each does one job: a budget, a forecast, a loan.

A waiter never cooks. A chef never serves a table. And a chef never walks into the pantry: the runner brings the ingredients.

Why does this matter? The calculators are plain code with no phone parts in them. Give one the same input and you get the same answer every time. And I can test it in seconds, without a phone.

Every calculator also hands back the rule it used, so a screen can show not just a number, but why.

The AI sits on top. It writes the sentence. It never picks the number.

Two rules are enforced for real: a screen can't reach another screen or the database, and a calculator can't hold phone code or reach a screen or the database. If either happens, the build refuses to compile.

The rest, like the runner being the only one who touches storage, I can describe but haven't proven yet.

If you've built something in layers, which rule was hardest to keep?
```

**Asset:** `docs/design/posters/w06b-architecture-dark.png` (or `w06b-architecture.png` on the light
ground), 1200x1280, regenerated by running `python3 build_w06b_architecture.py` from
`docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. Post the **dark** one. It is a diagram: Screens on top, then the Go-between, then Storage and Calculators side by side, with
"asks" and "answers" arrows between them, a dashed band for the AI, and the post's claim sentence. Each
card's line is the post's bullet word for word, in the post's order (the order follows the data: screens,
go-between, storage, calculators). Only Calculators is solid ("Enforced"); the other three say "Not yet
proven" because no failing check was found for ARC-001 or ARC-005. Change the poster and the copy together
if one is found.
**Animation (2026-11-22):** `docs/design/posters/w06b-asks-answers.mp4` (9 seconds, 1200x1280, no sound;
post this as the video) and `w06b-asks-answers.gif` (480 px wide, 8 fps, fallback). One question travels
Screens, then Go-between, then Storage (data comes back), then Calculators (the answer and its rule come
back), then up to the screen, with a caption per step. Rebuild with
`python3 build_w06b_animation.py && ./record_w06b_animation.sh` from `docs/design/posters/`; opening
`w06b-asks-answers.html` in a browser plays it live, and `?t=3.2` shows one moment. It shows no figure,
only the flow.
**The poster, the animation and the copy now agree** on four parts: the Go-between talks to Storage and
Calculators, and they never talk to each other (`FLOW.md` §2 and §4).
The 3D map (`docs/functional-flow-3d.html`) is better as a reply or a screen recording than as the post
image, because a newcomer needs four parts, not twenty-three functions.
**First comment:** "The real names. Screens are the feature modules (`:feature:*`, Compose screens and
ViewModels). The go-between is the repository layer (`:data:repository`): the only classes that touch
the Room DAOs, which read storage, build the calculator's input and call it. Calculators are the engine
modules (`:domain:engines:*`, pure Kotlin). ViewModels see domain models only. `:core:model` and `:domain:*`
may not apply an Android plugin, and `Arc002` fails the Gradle build if one does. Each engine has one
public interface plus result types, and every result carries provenance (engine id and version, rule
citation). <repo link>"
**Fact-check, 2026-11-22, and what changed because of it:**
- *The rules held but nothing kept them true.* No `:feature:*` module depended on another feature (ARC-001)
  or on `:core:database` (ARC-005), and no test asserted it. **A guard now does** (`ModuleBoundaries`,
  `docs/sessions/2026-11-22-the-layer-rules-held-and-nothing-kept-them-true.md`): a feature depending on
  another feature or on the database, or an engine on a feature or the database, fails the build. Proved by
  breaking all four on purpose. That is why Screens and Calculators now say "Enforced" and the claim line
  says "Two rules".
- *Still not enforced, and the copy says so:* who else may touch storage. `:app`, `:sync:backup` and
  `:data:repository` all depend on `:core:database`, so never write "only the go-between touches storage".
  The Go-between and Storage cards stay "Not yet proven".
- *One exception to "screens only talk to the go-between".* `FinancialSetupCoordinator` (onboarding) and
  `MoneyPlanWriter` (settings) inject `QuickSetupEngine` directly. This is why the copy says "is meant to
  talk only to". Do not tighten it back to "only talks to".
- *Poster against copy, by script:* the five card sentences and the claim line appear in the copy word for
  word. No mismatches.
- *Not checked:* that all 30 `:domain:engines` modules are separate user-facing calculators (so "about 30"
  stays), and the light poster render, which I did not view.
**Hashtags:** `#AndroidDev #Kotlin #BuildInPublic`
**Proof:** `docs/concept-brief.md` §Problem
**Watch out:** the "I wanted to know whether I could afford something" line is the honest general
version, taken from the project's own problem statement. If there is a sharper real moment behind
starting this, swap it in; it will outperform the general version. Do not invent one.
**First-post housekeeping (W01 only):** the profile must be finished *before* this goes out, or a
first post sends people to an empty profile (plan §2.4). Say "I have never posted on LinkedIn
before" exactly once, as above: not "long-time lurker", not an apology for being new, and never
"I'm not sure anyone will read this", which invites nobody to. Expect single-digit comments; send
the post to ten people who would genuinely find it interesting rather than hoping the feed does it.
After posting, pin it to the profile's featured section. For the next sixteen weeks it is the post
that explains all the others to a first-time visitor.

---

## W02 · Posted Wed 21 Oct 2026 · Money is a `Long`, and `Double` fails my build

**Pillar:** Discipline · **Job:** the most relatable rule to any engineer who has touched money.
Second post, so it has to be understandable cold.

**Written for the reader who did not follow W01.** The comments on W01 said it was hard to follow
for people who are not engineers, so this draft states the same facts without the vocabulary: no
`Long`, no `HALF_EVEN`, no "value class", no "property test", no "lint detector", and not even
"binary floating-point arithmetic" — the number 0.30000000000000004 on screen is the explanation.
Each rule keeps its real name in the first comment, where the engineers who want it will look.
Nothing was softened to get there, and the numbers are the measured ones (200 seeded amounts,
every part count up to 97).

**It is written as a story, not a list of rules.** One problem that keeps opening: adding breaks,
so does dividing, so the rule became a build failure, and the build failure is still leaky.
"Adding was the easy half" is the hinge, and the hole at the end is W02's required process line.
It does **not** open on W01 ("last week I shared…"): nobody has read W01, and the stands-alone
rule above exists for exactly that. 221 words, no em dashes, hook inside 210 characters, three
hashtags.

```
0.1 plus 0.2 on a computer is not 0.3. You get 0.30000000000000004.

In most apps nobody notices. In a finance app it is the bug your user finds before you do.

So in Rekhon, the personal-finance app I have been building for three months, money is
never a decimal. Every figure is a whole number of paise, and the whole thing runs on the
phone. No account, no server.

Adding was the easy half.

Split 1,000 rupees three ways and one paisa is left over. It goes to the share that
rounding shortchanged most, and a test checks that across 200 random amounts, split every
way up to 97 parts. No paise invented, none lost. That test is the only reason I trust the
code.

Then I made the rule a build failure. Name a variable amount or balance, give it a decimal
type, and the build stops and tells you why.

It still has a hole. The check reads names, so money hiding under a name I did not think
of walks straight past it. Making it stricter would flag the animation maths that is meant
to be fractional, and I have not solved that.

Three months in, the decisions I spend longest on are the ones nobody will ever see.

What simple-sounding problem turned out to be much harder once you started building?
```

**Asset:** `docs/design/posters/w02-money-dark.png` (or `w02-money.png` on the light ground) —
1200x1280, W01's sheet in the same two grounds, regenerated by
`python3 docs/design/posters/build_w02_money.py` and screenshotted in headless Chrome at
1200x1280, `--force-device-scale-factor=2`.

Same drawing as W01 down to the type scale and the wash, because a series has to look like one by
its second week. The headline is the post's hinge — "Adding money was the easy half of getting the
paise right" — so the sheet sets the rows up instead of pre-stating their conclusion, and the three
rows are the post's three beats in the post's order: the computer that cannot add 0.1 and 0.2, the
paisa left over by a three-way split, and the rule nothing was checking. Row 3 ends on the hole the
post ends on, so the image is as honest as the copy. No rupee signs on row 1: 0.1 + 0.2 is the
universal version of that failure and needs no currency. Post the **dark** one, which cuts against
the feed.

The drafted asset was a terminal screenshot of the lint error, and that is now a **reply**: when an
engineer asks in the comments what the failure looks like, send the real red message with its file
and line, with the seeded violation named `totalAmount` or `balance` so the screenshot shows the
sentence in the post happening. It is the wrong lead image for a post whose whole job this week is
being readable by people who do not read terminals.
**First comment:** "The names behind the plain English: money is a `Long` of paise in a `Money`
value class, splits use largest-remainder distribution with `HALF_EVEN`, and the build-failing
check is a custom Android Lint detector over `Double`, `Float` and `BigDecimal`. Detector, word
list and the seeded property test: <repo link>. Six of these now guard money, time, coroutine
scopes, PII in logs, hardcoded strings and hand-rolled crypto."
**Hashtags:** `#Kotlin #AndroidDev #SoftwareEngineering`
**Proof:** ADR-0001 (`MONEY_WORDS`, and why detection is by name), `:lint/MoneyDoubleDetector`,
`Money.allocate`, `MoneySplitPropertyTest` (`SEED = 20_260_725`, `SAMPLES = 200`, `MAX_PARTS = 97`)
**The process line (W01–W05 rule), and it is on record:** the last two sentences are ADR-0001's own
trade-off, not a rhetorical flourish. Detecting money by type alone (flag every `Double`) was
considered and rejected there, because animation fractions, ratios and progress legitimately need
floating point, and the stated cost is that the name heuristic misses money in a badly named
variable. That resolves the old `[what did you try first?]` placeholder, so do not invent a
different wrong turn on top of it.
**Watch out:** the body says "one Money type" and never "value class", on purpose. If an engineer
asks in the comments, answer with the real names from the first comment rather than editing the
post. Say **six** lint rules, not five: ADR-0001 was written when there were five, and
`HandRolledCryptoDetector` landed after it.

## W03 · Posted Wed 28 Oct 2026 · ₹1,23,456.78 is not a formatting detail

**Pillar:** Product · **Job:** show that India-first is a design stance, not a locale file. Readable
by someone who does not write code.

**It is written as a story, not a rule.** The shape is the one that actually happened: a half-hour
job that the standard library could not do, then a second, larger question hiding behind it, then
the rule that came out of answering it. "Then the harder question turned up" is the hinge, the two
failed attempts at grouping are W03's required process line, and the closing line is the title of
the poster rather than a moral. It does **not** open on W02 or assume anyone read it. 227 words,
no em dashes, hook inside 210 characters (124), three hashtags.

```
Most apps show me ₹123,456.78. Nobody in India writes a number that way, so I read it
three times before it means anything.

Rekhon writes ₹1,23,456.78. It is a personal-finance app that runs entirely on the
phone, and I thought this part would take half an hour.

The standard formatter takes one grouping size, so ask it for the Indian one and it
quietly gives back the Western one. The locale-aware one is correct, then changes with
the device, so my tests would pass or fail by phone. So I wrote the rule out by hand.
Last three digits, then twos.

Then the harder question turned up. There is a language model in the app, writing
sentences about figures the maths already decided. Which other ways of writing a number
count as the same number?

That list is in the code now. ₹1,23,457 is allowed, because hiding less than a rupee is
reading, not lying. ₹1.5 lakh is allowed for ₹1,50,000, because it is exactly that.
"About ₹2 lakh" for ₹1.5 lakh is refused: a third of the figure gone, and the reader
cannot see it go. ₹123,456.78 is not on the list at all, so if it appears in a
sentence, something rewrote a number.

A formatter was the last place I expected a safety rule.

What does your app do with ₹1,50,000, and who decided?
```

**Asset:** `docs/design/posters/w03-lakh-dark.png` (or `w03-lakh.png` on the light ground) —
1200x1280, W01's sheet in the same two grounds, regenerated by
`python3 docs/design/posters/build_w03_lakh.py` and screenshotted in headless Chrome at
1200x1280, `--force-device-scale-factor=2`.

The drafted asset was "a side-by-side of the two groupings on a real screen", and it was replaced
because it is a picture of the smallest claim in the post. The argument is not that ₹1,23,456.78
looks better than ₹123,456.78; it is that deciding which ways of writing a number count as the
*same* number turned a formatter into a safety rule. A screenshot cannot say that. So the sheet
carries the post's three beats in the post's order: no standard formatter will write the Indian
grouping, the AI explains the number and must not change it, and "about ₹2 lakh" for ₹1.5 lakh is
a third of the figure gone. Row 2 says "only verified number formats are allowed" rather than
"only listed renderings pass" (reworded 2026-10-28): the sheet has to be readable by someone who
has never met the word *rendering*, and the row's subject is the constraint on the AI, not the
existence of the AI. The headline is the post's closing line, which works as a setup on
the sheet and as a landing in the copy. Post the **dark** one, which cuts against the feed.

The side-by-side screenshot is kept for **replies**: when someone asks what the difference looks
like on a real screen, send the dashboard in both groupings (demo data).
**First comment:** "The plain English, with the real names: Indian grouping is 2,2,3 and no stdlib
class does it (`DecimalFormat` takes a single grouping size and silently degrades to 1,23,456 →
123,456; `NumberFormat(en-IN)` is correct but moves with the platform's locale data), so
`MoneyFormatter` writes it out and `:core:model` keeps it Android-free. The 'same number' list is
`AllowedRenderings` in the guardrail engine, driven by a versioned rule row, `RULE-GRD-TRANSFORMS`.
Because it is an allowlist and not a tolerance, arithmetic fails by construction: ₹500 × 12 is not
a rendering of either number. <repo link>"
**Hashtags:** `#AndroidDev #Fintech #India`
**Proof:** `MoneyFormatter` (its own doc comment records both failed approaches), `AllowedRenderings`,
ADR-0048 §2–§4, `RULE-GRD-TRANSFORMS` in `ai/rules/rulebook.md`
**The process line (W01–W05 rule), and it is on record:** the two wrong turns in paragraph three
are not rhetorical. `MoneyFormatter`'s doc comment names them: `DecimalFormat` supports only one
grouping size so `#,##,##0.00` degrades to Western grouping ("verified, not assumed", it says), and
`NumberFormat.getCurrencyInstance(en-IN)` hands output to platform locale data that differs between
JDK versions and Android releases. Do not invent a different wrong turn on top of these.
**Watch out:** the body says "a list the code checks" and never "allowlist", "guardrail" or
"rendering". Those names live in the first comment. Say **refused**, not "blocked": the guardrail's
verdicts are pass, regenerate and refuse, and refuse is the one that matches. And "₹1.5 lakh is
allowed for ₹1,50,000" is only true *because it is exact* — never soften that into "lakh wording is
allowed", which is the opposite of what the rule says.

---

## W04 · Tue 10 Nov 2026 · Seven rules I wrote before I wrote any code

**Pillar:** Product · **Job:** plant the position, now that three posts have earned it. This is the
post W05–W16 are evidence for. Readable by someone who has never written code.

**This copy is a hand-written edit supplied on 2026-11-07 and overrides the earlier draft.** 372 words, over the
standing 250-word limit, with a callback opening and `**` markers, all kept as written. Open points
are under "Watch out".

```
Over the last few weeks, I've shared some problems I ran into while building Rekhon.

First, making sure money calculations don't lose a paisa. Then, making sure numbers are displayed correctly and AI-generated explanations don't change their meaning.

Both taught me something: **fixing a problem once doesn't mean it can't happen again.**

So before adding more features, I stepped back and wrote down seven rules I wanted Rekhon to follow.
1. The AI explains calculations. It never does the maths.
2. The app must work without an internet connection.
3. The same question should produce the same answer.
4. Money is always stored in whole paise.
5. Financial details stay on the phone unless the user explicitly agrees otherwise.
6. The app can suggest what to do, but the user always decides. It never moves money.
7. Every suggestion should come with an explanation.

Writing these rules took less time than figuring out how to enforce them.

Because a rule written in a document is only as reliable as the person remembering to follow it. And eventually, I'll probably write code that breaks one of my own rules without realising it.

So I started moving those rules into the build and test process.

The first four have automated checks:
- Use decimal types for money, and the build fails.
- Turn on airplane mode, and a test walks through the app to check that it still works.
- Run the same question repeatedly, and the result is checked for consistency.
- Money calculations are tested using whole paise.

The remaining three are harder.

Rule 5 has a partial safeguard. A check keeps financial details out of the app's own logs, but it doesn't prevent me from introducing a feature that sends those details elsewhere.

Rules 6 and 7 are tested feature by feature. That means a new screen could accidentally introduce an action without the right user control or leave out an explanation.

**And that's the gap I'm still trying to close.**

I've learned that building a feature correctly is one challenge. Making sure every future feature continues to follow the same principles is another.

How do you make sure the rules your team agrees on actually survive as a product grows?
```

**Asset:** two headline options, one to be chosen: `docs/design/posters/w04-before-dark.png` ("Before
the code, came seven rules. Four have a guard.") or `w04-principles-dark.png` ("Seven principles.
One ongoing engineering challenge."), each also on the light ground without `-dark`. 1200x1280,
regenerated by running `python3 build_w04_rules.py` from `docs/design/posters/` and screenshotting
in headless Chrome at 1200x1280, `--force-device-scale-factor=2`.

The sheet shows who checks each rule: solid marker for guarded, tinted for half guarded, hollow for
mostly me. **Deliberate departure from the frame:** seven one-line rows instead of three blocks, so
row padding is 27px rather than 32px. The type scale is unchanged. Post the **dark** one.
**First comment:** "The plain English, with the real names. Rule 1: every figure the LLM writes must
pass a numeric guardrail, and `guardrailEval` runs in CI. Rule 2: `offlineSmoke` runs in airplane
mode on an emulator, on the release path. Rule 3: golden-file tests, plus a lint rule against reading
the wall clock in domain code. Rule 4: a custom lint rule fails the build on a `Double` or `Float`
with a monetary name. Rule 5: another fails it on money or personal data in a log line. The rules
are in the repo's contributor file, binding on me and on any AI agent that touches the code: <repo
link>"
**Hashtags:** `#AndroidDev #Kotlin #BuildInPublic`
**Proof:** `CLAUDE.md` §1 and §3 (both in the first commit, `2fdefe1`, 2026-07-18, which has no
Kotlin in it) · `.github/workflows/ci.yml` (`guardrailEval`, `offlineSmoke`) · ADR-0064, ADR-0067 ·
`:lint/MoneyDoubleDetector`, `DomainClockDetector`, `PiiLoggingDetector`
**The process line (W01–W05 rule), and it is on record:** no build check catches a new network call
(rule 5). Rules 6 and 7 have per-feature tests such as `ReceiptRepositoryTest` and
`BudgetRepositoryTest`, but no app-wide check.
**Watch out:** (1) the four check bullets do not match the first four rules: two cover money and
none covers rule 1, whose guard is `guardrailEval`. (2) "before adding more features" conflicts with
the record, since the rules are in the first commit, before any code, and with the "Before the code"
headline. (3) The opening breaks the stands-alone rule and the post never says what Rekhon is.
(4) LinkedIn does not render `**`, so those markers would show as literal asterisks. (5) "Run the same question
repeatedly" should stay close to what the golden and seeded-determinism tests do. Never say six lint
rules enforce the seven: two guard other things, and rules 1 and 2 are guarded by tests.

---

## W05 · Tue 17 Nov 2026 · Your money grew 12% a year. The screen says 6%.

**Pillar:** Product · **Job:** the one a non-engineer can act on, and the easiest so far to comment on.
Chosen for this slot from the first three posts' analytics (see the week list). 224 words, no em dashes, hook 110 characters, three hashtags.

**Rewritten 2026-11-09 after a friend could not follow it.** The new shape: the surprise first, one
example, every term explained where it first appears, the app only at the end.

**Replaced 2026-11-11 with the author's own edit, formatted for LinkedIn** (no markdown: LinkedIn shows
`**` and `*` as literal characters, so the bold and italics became plain lines; dashes became • bullets).
One word changed from the author's text: "end of every month" became "start of every month", because
the figures are for money invested at the start. At the end of the month they would be about 5%, 19%,
34% and 85%. Known breaks from the series rules, kept on purpose by the author: 365 words (rule: under
250), five hashtags (rule: three). The poster rows read "After 1 year, total gain shows 6%" while the
post says "After 1 year: Total gain is about 6%", so `build_w05_sip.py` needs updating to match.

```
Imagine your investments are growing at 12% a year. But when you open your investment app after a year, it shows a total gain of only 6%.

Did something go wrong? Not necessarily. The app might just be answering a different question.

Let's take a simple example.

Say you invest ₹10,000 every month in a mutual fund. That's a Systematic Investment Plan (SIP). The first ₹10,000 has been invested for almost a year. The ₹10,000 you invested last month has barely had any time to grow. So when you look at the total amount invested versus its current value, the overall gain looks smaller.

Now, assuming a steady 12% annualised return and investing ₹10,000 at the start of every month, here's how that can look over time:

• After 1 year: Total gain is about 6%.
• After 3 years: Total gain is about 20%.
• After 5 years: Total gain is about 35%.
• After 10 years: Total gain is about 87%.

But in all four cases, the XIRR is 12%.

So what is XIRR?

It's the annualised rate of return that accounts for when each individual investment was made and how long it was invested.

Neither number is wrong. They just tell you different things.

Total gain tells you how much your investment has grown overall, relative to what you put in.

XIRR tells you the annualised rate at which your money has grown, accounting for the timing of your investments.

I came across this while building Rekhon. I realised that showing just one percentage could leave people with the wrong impression of how their investments are performing.

So Rekhon shows the total gain in rupees alongside XIRR.

But there's still something I'm thinking about: when a SIP is only a few weeks old, even a small change in value can translate into a surprisingly large annualised XIRR. How do I make sure that number doesn't mislead someone?

That's another small detail I'm learning to pay attention to while building a finance app.

This is an illustrative example assuming consistent returns, not an actual investment projection or financial advice. Real market returns vary.

Does your investment app show total gain, XIRR, or both?
```

**Asset:** `docs/design/posters/w05-sip-dark.png` (or `w05-sip.png` on the light ground) — 1200x1280,
W04's sheet in the same two grounds, regenerated by running `python3 build_w05_sip.py` from
`docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. Post the **dark** one.

**The image and the post say the same thing.** The headline is the post's first sentences, shortened.
Each row, read across, is a line of the post, and the note under the rows is its definition word for
word. Dots replace the numbered markers, because a 1 beside "After 3 years" reads as part of the sum.
**First comment:** "A real case from the engine's test file: twelve monthly instalments, where gain
over invested says 8.3% and XIRR says 15.67%. The figures in the post are an example I calculated:
₹10,000 at the start of each month, 12% a year on actual days, 6.4%, 19.7%, 35.2% and 86.8%, XIRR
12.00% each time. Not advice, and no fund is named on purpose. <repo link>"
**Hashtags:** `#PersonalFinance #India #Fintech #BuildInPublic #BuildingAnApp`
**Proof:** `domain/engines/investment/ENGINE.md`, `golden/investment.txt` (`sip-12`, `expect_bps=1567`),
`HoldingsScreen`, `holdings_return_over`
**The process line (W01–W05 rule), and it is on record:** the app has no minimum period for XIRR. It
shows the day count beside the rate and leaves it there, which is the open question in the post.
**Watch out:** the old title, "roughly double what your app shows", was only true near year one: by
year 2 the two numbers are about equal and after that gain over invested is the larger. Never bring
that title back, and never say apps get this wrong in general, because many show XIRR. No fund, stock
or product named, and no suggestion to buy or sell. The card, loan and budget material from the old
draft is cut so the post holds one idea; it is free for a later post.

---

## W06 · Tue 24 Nov 2026 · A receipt photo can save where you were standing

**Pillar:** Privacy · **Job:** the one that travels beyond engineers, with a tip any reader can use today.
Rewritten 2026-11-11 under the newcomer check. 222 words, no em dashes, hook 142 characters, three hashtags.
One idea: the hidden location in a photo, and what the app does before it keeps one.

```
When you take a photo of a receipt, your phone may also save where you were standing. It's hidden inside the photo file, so you never see it.

This is called a location tag. Many phone cameras add one when the setting is on.

A receipt already says what you bought, where and when. Add the exact spot, and one photo tells a stranger a lot about your day.

I'm building Rekhon, a money app that runs on your phone. You take a photo of a receipt, and it fills in the amount and the date for you.

Before Rekhon keeps a receipt photo, it does three things:

• It removes the hidden location.
• It reads the receipt on the phone, not on a server.
• It locks the photo with encryption, so only Rekhon can open it.

The location goes away because the app saves a fresh copy that holds only the picture. Everything hidden in the old file is left behind.

One thing is not done yet: a test on a real phone that checks the location is really gone. It should be. But "should be" isn't proof, so that test is next.

You can check your own phone today. Look for "location tags" or "save location" in your camera settings.

Did you know your photos could save where you took them?
```

**Asset:** `docs/design/posters/w06-receipt-dark.png` (or `w06-receipt.png` on the light ground), 1200x1280,
W05's sheet, regenerated by running `python3 build_w06_receipt.py` from `docs/design/posters/` and
screenshotting in headless Chrome at 1200x1280, `--force-device-scale-factor=2`. Post the **dark** one.

**v2 asset (2026-11-11):** `w06-receipt-v2.png` (light) and `w06-receipt-v2-dark.png`, from
`build_w06_receipt_v2.py`: the same words drawn in the Rekhon Design System from UX Pilot (Modern Mint
#2DD4BF on Slate, Outfit headings, Inter body, rounded cards, a mint hero card). The design system is a
light one, so the light sheet is its natural ground. Inter and the icons load from Google Fonts and
cdnjs, so render it online, with `--virtual-time-budget=8000` added to the Chrome command.

**The image and the post say the same thing.** Headline is the hook, shortened. The line above the rows,
each row, the "Not done yet" label and the tip under the rows are all word for word in the post
(checked by script). Filled dots are done; the hollow dot is the test that is not.
**First comment:** "How it works, for the engineers: the photo is decoded to a bitmap and re-encoded as a
JPEG, and a bitmap holds pixels only, so the EXIF block (GPS included) is not carried over. The reading
uses ML Kit's bundled text recogniser, which ships its model inside the app instead of downloading it.
The stored image is encrypted. Not yet done: a device test that asserts the EXIF is gone. <repo link>"
**Hashtags:** `#Privacy #India #Fintech #BuildInPublic #BuildingAnApp` (2026-11-17: the last two added to match W05). `#AndroidDev` from the old draft moved out: this post is for
people who use phones, not people who build apps.
**Proof:** `core/crypto/.../ReceiptImagePrivacy.kt` (decode and re-encode strips EXIF), `ReceiptImageStore.kt`
(sanitise → encrypt → write), `ml/ocr/build.gradle.kts` (bundled recogniser), `ReceiptCapture.kt` (the
system camera writes the photo, so the camera app's location setting is what adds the tag).
**The process line, and it is on record:** no test asserts the EXIF is removed. `ReceiptImagePrivacy`
says it needs a device and nothing on a device checks it. Writing that test closes the post's open line.
**Watch out:** never say "your receipts never leave your phone" or "nothing leaves the phone". The
photo is read on the phone, but ML Kit brings in Google's `datatransport` logger, which can send usage
statistics (not images) to Google, and the app has the INTERNET permission (`core/network`). Check
before any post claims more. Also cut from the old draft so the post holds one idea: SMS consent
(ADR-0059), chat hard-delete and the airplane-mode test. They are free for a later post, and the
airplane test has never run green in CI (see W07).

---

## W06b · Fri 27 Nov 2026 · A money app is built like a restaurant

**Pillar:** Engineering · **Job:** a short technical dive between W06 and W07, explaining the architecture
to someone who has never seen code, through one comparison. Added 2026-11-22, outside the sixteen-week
numbering so W07–W16 keep their numbers. **Third draft, not yet approved** (first: "About 60 small parts", replaced because a newcomer
needed a picture, not a count; second: three layers, replaced because it let a calculator seem to open the
database, which the code does not do). About 250 words, no em dashes,
three hashtags. One idea: the app is in four parts, and the part that does the maths holds no phone code.

```
A money app looks like one big program. Rekhon is built more like a restaurant.

I'm building Rekhon, a money app that runs on your phone. It has four parts, and each one is meant to talk only to the parts next to it.

• Screens are the waiters. They show you things and take your taps.
• The go-between is the runner. It fetches what's needed and passes it along.
• Storage is the pantry: a locked database on your phone.
• Calculators are the chefs. There are about 30, and each does one job: a budget, a forecast, a loan.

A waiter never cooks. A chef never serves a table. And a chef never walks into the pantry: the runner brings the ingredients.

Why does this matter? The calculators are plain code with no phone parts in them. Give one the same input and you get the same answer every time. And I can test it in seconds, without a phone.

Every calculator also hands back the rule it used, so a screen can show not just a number, but why.

The AI sits on top. It writes the sentence. It never picks the number.

Two rules are enforced for real: a screen can't reach another screen or the database, and a calculator can't hold phone code or reach a screen or the database. If either happens, the build refuses to compile.

The rest, like the runner being the only one who touches storage, I can describe but haven't proven yet.

If you've built something in layers, which rule was hardest to keep?
```

**Asset:** `docs/design/posters/w06b-architecture-dark.png` (or `w06b-architecture.png` on the light
ground), 1200x1280, regenerated by running `python3 build_w06b_architecture.py` from
`docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. Post the **dark** one. It is a diagram: Screens on top, then the Go-between, then Storage and Calculators side by side, with
"asks" and "answers" arrows between them, a dashed band for the AI, and the post's claim sentence. Each
card's line is the post's bullet word for word, in the post's order (the order follows the data: screens,
go-between, storage, calculators). Only Calculators is solid ("Enforced"); the other three say "Not yet
proven" because no failing check was found for ARC-001 or ARC-005. Change the poster and the copy together
if one is found.
**Animation (2026-11-22):** `docs/design/posters/w06b-asks-answers.mp4` (9 seconds, 1200x1280, no sound;
post this as the video) and `w06b-asks-answers.gif` (480 px wide, 8 fps, fallback). One question travels
Screens, then Go-between, then Storage (data comes back), then Calculators (the answer and its rule come
back), then up to the screen, with a caption per step. Rebuild with
`python3 build_w06b_animation.py && ./record_w06b_animation.sh` from `docs/design/posters/`; opening
`w06b-asks-answers.html` in a browser plays it live, and `?t=3.2` shows one moment. It shows no figure,
only the flow.
**The poster, the animation and the copy now agree** on four parts: the Go-between talks to Storage and
Calculators, and they never talk to each other (`FLOW.md` §2 and §4).
The 3D map (`docs/functional-flow-3d.html`) is better as a reply or a screen recording than as the post
image, because a newcomer needs four parts, not twenty-three functions.
**First comment:** "The real names. Screens are the feature modules (`:feature:*`, Compose screens and
ViewModels). The go-between is the repository layer (`:data:repository`): the only classes that touch
the Room DAOs, which read storage, build the calculator's input and call it. Calculators are the engine
modules (`:domain:engines:*`, pure Kotlin). ViewModels see domain models only. `:core:model` and `:domain:*`
may not apply an Android plugin, and `Arc002` fails the Gradle build if one does. Each engine has one
public interface plus result types, and every result carries provenance (engine id and version, rule
citation). <repo link>"
**Fact-check, 2026-11-22 (read-only, against the repo):**
- *Holds today, but no check keeps it true.* No `:feature:*` module declares a dependency on another
  feature (ARC-001), and no feature depends on `:core:database` (ARC-005): only `:app` and
  `:data:repository` do, and Room is exposed through that module. Nothing in `build-logic` or any test
  asserts either, so adding the dependency would compile. That is why the poster says "Not yet proven",
  and it is accurate: the rule is true, the guard is missing.
- *One exception to "screens only talk to the go-between".* `FinancialSetupCoordinator` (onboarding)
  and `MoneyPlanWriter` (settings) inject `QuickSetupEngine` directly. Other features depend on engine
  modules but import result types, not the engine. This is why the copy says "is meant to talk only to".
  Do not tighten it back to "only talks to".
- *Poster against copy, by script:* the five card sentences and the claim line appear in the copy word for
  word, and the bullet order matches the poster's card order. No mismatches.
- *Not checked:* that all 30 `:domain:engines` modules are separate user-facing calculators (so "about
  30" stays), and the light poster render, which I did not view.
**Hashtags:** `#AndroidDev #Kotlin #BuildInPublic`
**Proof:** `settings.gradle.kts` (61 `include` lines, 30 under `:domain:engines`) ·
`build-logic/convention/src/main/kotlin/Arc002.kt`, `ModuleBoundaries.kt`, `ModuleBoundariesGuard.kt` and their tests · `CLAUDE.md` §2 ·
`docs/Architecture.md` · `FLOW.md` §2 and §4
**Watch out:** (1) "About 30" calculators is the 30 `:domain:engines` lines. I have not checked that each
is a separate user-facing calculator, so keep "about". (2) Only ARC-002 (no Android plugin in pure-Kotlin
modules) has a Gradle guard I have read. The claims that features never depend on each other (ARC-001),
that only repositories touch DAOs and that ViewModels never see Room types (ARC-005) are stated in
`CLAUDE.md`, but I have **not** found the check that fails the build for each. "A waiter never cooks" is
the design, not a proven check; the last paragraph of the copy says so. Prove or soften before posting.
(3) The go-between is the repository, which owns the clock and the database and hands calculators their
input. "A chef never walks into the pantry" is the design (engines are pure and receive their input); say
"never touch data" only as "never fetch it", since they receive it as input. It is not a proven check,
and the last paragraph of the copy says so. (4) "Every calculator hands back the rule it used" is the provenance type, which cannot be built
without a rule citation (`FLOW.md` §4). (5) Overlaps W04 rule 1 and W10 on "AI explains, never does the
maths". Here it is one line, not the idea. (6) "A locked database" means encrypted at rest; do not say
"nothing leaves the phone" (see W06's watch-out).

---

## W07 · Tue 01 Dec 2026 · The check that never passed

**Pillar:** War story · **Job:** the post most likely to be shared. Do not soften it. Readable by
someone who has never written code. 212 words, no em dashes, hook inside 210 characters.

**Rewritten after a fact-check on 2026-11-07, because the old draft's two main claims were wrong.**
"My CI was green for weeks" is false: GitHub Actions shows 85 runs from 2026-08-29 to 2026-10-16, 74
failed, 11 cancelled, none passed. "The detectors had never once run against the domain modules" is
also false: a planted `Double` in `:domain:engines:guardrail` failed `lintDebug`, because Android
modules set `checkDependencies = true`. The true, narrower gap is below.

```
A smoke alarm that never beeps might mean there's no fire. Or it might mean there's no battery.

My app's automatic checks have run on GitHub 85 times. Not one run passed.

When I started building Rekhon, my personal-finance app, the same checks on my laptop kept saying everything was fine. So I never looked at GitHub.

It isn't the only check that told me nothing. Here are all six.

1. The checks on GitHub never passed. My laptop said pass, so I didn't look.

2. The coverage check had no minimum. It would have passed with no tests at all.

3. The test command skipped the money code. I switched off my money check to prove it, and the tests still passed.

4. Nothing compared the saved screens. One went out of date and nobody noticed.

5. The security scan read old versions. It asked about 59 libraries at versions the app doesn't ship.

6. Three parts of the code went unchecked. Nothing in the app uses them yet, so my money check can't reach them. One had a broken rule in it. Harmless this time.

Numbers 2 to 5 are fixed. Numbers 1 and 6 are still open as I write this.

A pass tells me something ran. It doesn't tell me what it looked at.

When did you last check that one of your checks can actually fail?

#SoftwareTesting #DevOps #Fintech #BuildInPublic #BuildingAnApp
```

**Revised 2026-11-29 to W06's posted shape:** the smoke-alarm hook added in front, and the Rekhon line
rewritten as "When I started building…". Every other line is unchanged.
**The law (Laws of UX shape, 2026-11-29):** **The Law of the Silent Pass**: "A pass tells you
something ran. It doesn't tell you what it looked at." It is the post's closing line with "me"
turned into "you", so the poster and the post say the same words. The name sits above the headline,
the definition in a card under the six rows.

**Asset:** `docs/design/posters/w07-checks-dark.png` (or `w07-checks.png` on the light ground) —
1200x1280, W04's sheet in the same two grounds, regenerated by running `python3 build_w07_checks.py`
from `docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. Solid marker for fixed, hollow for still open. Post the **dark** one.

**The image and the post say the same thing.** The headline is the post's first line, shortened. Each
row is word for word the first sentence of the same-numbered item in the post, in the same order.
Change one and change the other.
**First comment:** "The plain English, with the real names. CI: GitHub Actions, latest run failing at
'Set up Android SDK'. Coverage: Kover with zero rules. Test command: `testDebugUnitTest` skips
pure-Kotlin modules and `:lint`. Screens: Paparazzi only compares when `verifyPaparazziDebug` is in
the task graph. Scan: OSV was unioning every module's classpath, so 59 of 209 artifacts were reported
at two or more versions. Open: `lintDebug` reaches a JVM module only through `checkDependencies`, so
the appliance, insurance and tax engines, which no Android module depends on, are skipped. <repo
link>"
**Hashtags:** `#SoftwareTesting #DevOps #Fintech #BuildInPublic #BuildingAnApp` (changed 2026-11-29 to match W06's set as posted; the three-tag reasoning below is superseded)
**Why these (researched 2026-11-07):** published studies disagree on whether hashtags lift reach at
all, and most come from vendors selling LinkedIn tools. Treat them as labels, not a reach lever: three
at most, one broad, the rest specific to the audience. `#CI` and `#Testing` were dropped as too
ambiguous, which is judgement rather than measured data. The better-supported signals are time spent
reading and real comments, so replying for the first 24 hours matters more than the tags.
**Why this shape (researched 2026-11-07):** the first lines decide whether anyone taps "see more", and
the image's headline can double as the first line. Multi-page posts got more reach than single images
in Metricool's 673,658-post study, so a carousel is the next thing to test, not yet adopted (the
series uses one image). Sources are mostly vendors, so check each post's profile views for 48 hours
and trust that over the studies.
**Proof:** GitHub Actions API for `harish00506/Rekhon` · `80c969e` · `72f35e7` and the comment in
`ci.yml` · `docs/sessions/2026-08-29-gold-crypto-valuation-market-api.md` · `7dfeda3` · dry run of
`lintDebug` · `ApplianceMath.kt:113`
**The open items, and they are on record:** the two below. The `ApplianceMath`
hit is a local `BigDecimal` named `paise`, rounded with `HALF_EVEN` into a `Long`, so "harmless" is
accurate. Those three engines are imported by nothing in `app`, `feature`, `data` or `domain/usecase`.
**Watch out:** re-check 85 on the day, since any push changes it. If either open item gets fixed
first, change the post. Moved from W05 on 2026-11-07, which leaves time to fix them. "This week" must still be true when it goes out. Confirm "I wasn't looking"
is how it went: `ce24d2b` shows the runner problem was known by 2026-10-15.

---

## W08 · Tue 08 Dec 2026 · A score you can't check is a verdict

**Pillar:** Product · **Job:** the philosophical one: why every suggestion shows its working.
Readable by someone who has never written code. 286 words, about 35 of them the app's own two
sentences, quoted exactly. Hook inside 210 characters. The one em dash is inside the app's refusal
string and stays, because the quote is exact.

**Rewritten on 2026-12-06 as a story, after a fact-check.** The old draft made three claims the repo
does not support: (1) "the thresholds are not in the code" and "changing the app's financial opinion
is a data edit": false. Every rule's numbers are copied into Kotlin as a typed mirror, and a drift
test keeps each copy equal to `rules-kb.json`. The app reads the copy, not the file (ADR-0005,
ADR-0017; CLAUDE.md §6 "strictly, still violated"). (2) "every number in my app carries its own
paperwork": overclaims. Showing the rule is tested feature by feature, with no app-wide check, as
W04 already said of rule 7. (3) "results are stored with the engine version that made them":
true for three tables only (`NetWorthSnapshotEntity`, `SmsDraftEntity`, `PurchaseTraceEntity`).
Most results are computed live, so "an insight from six months ago stays reproducible" was cut.

**Story shape (storytelling skill):** everyday analogy → the decision it caused ("so") → four
numbered beats, each one sentence then one concrete example → what is still open → the cost of the
choice → the law → a question about the reader's product. Every step follows from the one before
it, nothing is invented, and the only example is a real screen with its real rule id.

```
A teacher writes 4/10 on your essay. No comments. You can't learn from that mark, and you can't argue with it.

When I started building Rekhon, my personal-finance app, I didn't want it to be that teacher. So every suggestion has to show its working.

1. A suggestion names the rule behind it. Next to a suggested budget, the screen shows what you usually spend there, and under it, "Rule RULE-BUD-SUGGEST v1.0". That rule is one plain sentence: start from your last three months, and offer it, never apply it.

2. Every rule carries a version number. When I change a rule, its version changes too, so an old answer can't pass for a new one.

3. Every figure the AI writes is checked. The app's calculators (it calls them engines) do the maths, and the AI only puts it into words. If a reply holds a figure no engine produced, the app hides it and says: "I had an answer, but it contained a figure I could not trace to an engine — so I did not show it."

4. The rules live in two places. Each is written once in a list anyone can read, then copied into the code. A test fails if the two disagree, but the app still reads the copy.

Number 4 is still open. So is checking that every new screen shows its rule. I do that by hand.

Showing the working has a cost. Sometimes the honest answer is "I do not have enough recorded yet to answer that honestly." I'd rather ship that than one invented rupee.

A score you can't check isn't advice. It's a verdict.

When your product tells someone "no", can they see why?

#Fintech #ExplainableAI #BuildInPublic #BuildingAnApp
```

### W08 v2 · the story version (2026-12-06)

**Why a v2:** v1 is an analogy plus a list of features, so the post explains the idea rather than
telling it. v2 tells one real event from start to end: a number the app made up, why its own check
let it through, the fix, and the lesson. The lesson is the same idea as v1, now earned by the story.
272 words, no em dashes. The hook is "a number nobody expects" (W11/W12's pattern), inside 210 characters.

**Story shape (storytelling skill):** surprise (a limit with paise on it) → the scene on the test
phone → the cause, in one plain chain → the complication (the check passed) → the fix → the lesson →
how the app shows its working → the honest limit of tests → the law → a question about the reader's
product. Every event is from the record. Nothing is composed, merged or dramatised.

```
My app once told me a credit card's limit was ₹2,00,034.82.

The real limit was ₹2,00,000. Nobody had typed that extra ₹34.82. The app made it up.

It happened while I was testing Rekhon, my personal-finance app, on a test phone with a test card. A reminder popped up: "This statement used ₹97,637.00 of ₹2,00,034.82." The accounts screen, on the same phone, at the same moment, said ₹2,00,000.00.

Here is how. The reminder didn't know the limit. It knew the bill, and that the bill was 48.81% of the limit, so it worked the limit out backwards. But that percentage had been cut short. The true figure was 48.8185%, and working backwards from a shortened number can't land on the original.

The worse part: the app checks that every figure in a message comes from its own calculators. That check passed. It was comparing the message against the same rebuilt number, so the wrong figure vouched for itself.

The fix was small. The reminder now carries the real limit from the calculator that worked it out, and nothing rebuilds it later.

The lesson was bigger. A number is only as trustworthy as the trail back to where it came from. That's why suggestions in Rekhon name the rule behind them, and why the app would rather admit it doesn't know than show a figure it can't trace.

I only caught this one because I ran the app and read the message. The tests said everything was fine.

A score you can't check isn't advice. It's a verdict.

When a number in your product looks right, can you trace where it came from?

#Fintech #ExplainableAI #BuildInPublic #BuildingAnApp
```

**Proof, line by line:** the notification text, ₹2,00,000.00 on the accounts screen "on the same
device at the same moment", the backwards sum (`amount x 10 000 / ratioBps`), the truncation
48.8185% → 4,881 bps, and "the wrong figure verified against itself" are all
`docs/sessions/2026-08-18-credit-card-details-alerts.md` §1.8 (commits `96c10b6`, `e62737d`,
2026-08-18). The sum recomputed: 9,763,700 x 10,000 / 4,881 = 20,003,482 paise = ₹2,00,034.82, and
97,637 / 2,00,000 = 48.8185%. The fix in code: `CardAlert.creditLimit` (`CardEngine.kt`), formatted
by `CardAlertNotifier` and passed to the guardrail's allow-list. "The tests said everything was fine":
the same session, "a green suite plus a green guardrail still did not close this issue. The app had
to be run."

**First comment (v2):** "The plain English, with the real names. The reminder carried the bill and
the utilisation as whole basis points (4,881, truncated from 48.8185%), not the limit, and rebuilt
the limit as amount x 10,000 / ratio. `NumericGuardrail` was handed that same rebuilt figure as its
allow-list, so it verified. The fix carries `creditLimit` on `CardAlert` itself. The rule it taught
is P-03: the engine emits every figure, and the words never re-derive one. Every engine result
carries an `EngineProvenance`, and the budget card shows its `RuleCitation` as 'Rule RULE-BUD-SUGGEST
v1.0': <repo link>"

**Watch out (v2):** (1) The amounts are an emulator's test data, not a real card. Keep "test phone
with a test card", and never name the bank from the session's example account. (2) "Rekhon name the
rule behind them" says suggestions, not every number, which is the per-screen limit v1 states openly.
(3) "That's why" points at the rule (in `CLAUDE.md` since the first commit), not at a change made after
the bug. Never write "so I added". (4) **v2 has its own poster:** `docs/design/posters/w08-verdict-v2-dark.png` (or `w08-verdict-v2.png`),
built by `build_w08_verdict_v2.py`. The headline is v2's first line shortened to the figure, plus the
first sentence of its second paragraph: "₹2,00,034.82. The real limit was ₹2,00,000." The rows are
v2's words in story order: "The reminder didn't know the limit." and "So it worked the limit out
backwards." (the cause, hollow marker), "The wrong figure vouched for itself." (missed, hollow), and
"The reminder now carries the real limit." (fixed, solid). Row 2 is a clause given a capital S, and
rows 3 and 4 are clauses of longer sentences, all word for word. The law card is v2's second-to-last
line. Change the post and change the poster. Do not pair v2 with v1's poster, or v1 with this one.

**The law (Laws of UX shape, as in W07):** "A score you can't check isn't advice. It's a verdict."
It is the post's second-to-last line, word for word, so the poster and the post say the same thing.

**Asset:** `docs/design/posters/w08-verdict-dark.png` (or `w08-verdict.png` on the light ground):
1200x1280, W04's sheet in the same two grounds, regenerated by running `python3 build_w08_verdict.py`
from `docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. The law's name ("The Law of the Unexplained Score") sits above the
headline. The headline is the post's first line, shortened: "4/10. No comments." The four rows are,
word for word, the first sentence of items 1 to 4: solid marker and "In the app" for 1 to 3, hollow
marker and "Still open" for 4. The law's definition sits in a card under the rows. **Deliberate
departure from the frame:** rows at 38px padding, not 32px, because four rows leave room that six
did not. **Chosen 2026-12-08: option B, `w08-working.png` on the light ground, which is the one to post**
(the series' usual dark-ground rule does not apply to W08). **The headline options were:** `w08-verdict` "4/10. No comments.",
`w08-argue` "4/10. You can't argue with it.", `w08-working` "Every suggestion shows its working.",
each with a `-dark` pair, all from `build_w08_verdict.py`. Every option is the post's own words
(paragraph 1 or 2, shortened), so the post needs no change. Post the **dark** one.

**The image and the post say the same thing.** Change a row and change the item, and the reverse.

**Alt text (for `w08-working.png`):** "Poster for Rekhon, a personal-finance app. Headline: Every suggestion shows its working. Four numbered rows, the first three marked In the app: 1. A suggestion names the rule behind it. 2. Every rule carries a version number. 3. Every figure the AI writes is checked. Row 4, marked Still open: The rules live in two places. A card at the bottom reads: A score you can't check isn't advice. It's a verdict."
Short form, if a field is limited: "Poster: Every suggestion shows its working. Three things in the app: each suggestion names its rule, every rule has a version, every AI figure is checked. Still open: the rules live in two places."
Both say only what the image says, in its own order: the headline, the four rows with their status,
then the card. Re-write it if the poster changes.

**First comment:** "The plain English, with the real names. Item 1: every engine result is an
`EngineProvenance` (engine id, engine version, computed-at, input window, confidence, and a list of
`RuleCitation`s, each a rule id plus version). Its constructor refuses a blank engine id or
version. The budget card renders the citation as `budgets_reason_rule`. Item 2: rule rows in
`ai/rules/rules-kb.json`, 51 of them, each with `rule_id` and `version`. Item 3: the chat guardrail
re-checks every figure in the model's reply against the tool results, and a failure shows
`chat_refusal_guardrail` (`ai/chat/guardrail.md`, GRD-005). Item 4: the Kotlin mirrors and their
drift tests (ADR-0005, ADR-0017). The runtime loader is deferred on purpose: <repo link>"

**Hashtags:** `#Fintech #ExplainableAI #BuildInPublic #BuildingAnApp`. W07's labels-not-levers
reasoning applies. `#ProductEngineering` was dropped as too broad for a newcomer post.

**Proof:** `core/model/.../EngineProvenance.kt` (the `require` checks) · `feature/budgets/.../BudgetSuggestionCard.kt:118`
and `budgets_reason_rule` ("Rule %1$s v%2$s") · `RULE-BUD-SUGGEST` v1.0 in `rules-kb.json` ("median of the
last 3 months … offered, never applied") · `feature/chat/src/main/res/values/strings.xml`
(`chat_refusal_guardrail`, `chat_refusal_no_data`) · `VerifyingGuardrailEngine.kt` · ADR-0005, ADR-0017.

**The open items, and they are on record:** (1) the rulebook is a test's source of truth, not the
running app's, by ADR-0017's own wording. (2) No app-wide check that a screen shows its rule: the
six `:lint` detectors cover none of it, and the tests are per feature (`BudgetRepositoryTest` and
others).

**Watch out:** (1) "start from your last three months" simplifies the rule, which uses the median,
needs at least two months, and adds a seasonal adjustment. Keep "start from", never "averages".
(2) Item 2's "its version changes too" is a convention (ADR-0017 trigger 3), not something the build
forces. If a reader asks, say so. (3) If the runtime loader lands before 8 Dec, item 4 and the open
line must change. (4) Do not add a rupee figure to item 1's example. The real card shows the
user's own amount, and the series never posts one.

---

## W09 · Tue 15 Dec 2026 · Every test passed. The net worth was still there.

**Pillar:** Privacy · **Job:** the most quietly impressive engineering in the project, told as the
one time the tests were not enough.

**Rewritten on 2026-12-16 as a story for a newcomer.** The old draft explained the design (SQLCipher,
StrongBox, `deleteEntry`) to engineers. Its facts were right, and they all stay, but the reader had to
know what a key and a filesystem controller are before the second line. This version tells one real
event: the erase passed its tests, a run on a real phone found two things it left behind, and both
were fixed. The design moves into a three-item list in plain words. 273 words with hashtags, as long
as W08 v2. The hook is inside 210 characters. No em dashes.

**Story shape (storytelling, the W08 v2 pattern):** surprise (the tests passed and the data was still
there) → the promise the feature makes → why deleting files does not keep it, and what the app does
instead → the three choices that make that safe → the complication (the phone found two more) → the
fix → the honest limit (an exported backup) → the law → a question about the reader's product. Every
event is from the record. Nothing is composed, merged or dramatised.

**LinkedIn checks (content-engine skill):** one claim per post (an erase is only as good as the last
copy it misses). A specific proof point in place of adjectives (nine jobs, the net worth in a widget).
No hype words, no "here's why this matters", and no thread of lessons. The closing question asks about
the reader's own product, as the series rules need, and is answerable in one line by anyone who has
built a delete button.

```
I tested "Erase everything" in my app, and every test passed. Then I ran it on a real phone. The net worth was still there.

I'm building Rekhon, a personal-finance app that stores everything on your phone. Its erase has one job: afterwards, nobody can read what was there. Not you, not me, not whoever holds the phone next.

Deleting files doesn't do that. Phone storage can keep old copies where no app can reach them. So Rekhon locks your data with a key held in a part of the phone built to guard keys, and erasing destroys the key. What's left is noise.

1. The key goes before the files. If the phone dies halfway, nothing readable is left.
2. If the key won't go, nothing is deleted. Half an erase is the worst result.
3. The app checks the key is really gone. A phone can say "deleted" and keep it.

The tests covered all three. The phone found two more gaps. The widget, the small panel on the home screen, shows your figures at a glance. The widget kept its own copy of the net worth. That copy sat outside the lock.

Nine background jobs were still scheduled. Within minutes they would have started reading bank texts again, for someone who had just asked the app to forget them.

Both are fixed. One thing stays out of reach: a backup file you saved elsewhere. The screen says so, and asks you to delete it yourself.

"Erased" is a promise. Prove it on a real phone.

When someone asks your product to forget them, what keeps running?

#Privacy #Fintech #BuildInPublic
```

**Proof, line by line:** "every test passed" and "ran it on a real phone" are ADR-0060 §6 ("The JVM and
instrumented tests were green, the canary scan found nothing, and the erase still left two things
behind. Both came from running it on a real install with demo data loaded"). "Phone storage can keep
old copies" is §1 and its rejected alternative (wear levelling). The key "in a part of the phone built
to guard keys" is the Keystore master key in the TEE or StrongBox (ADR-0057 §1). Item 1 is §1 (keys
first, chosen for the interrupted case). Item 2 is §1 (a failed shred returns `Err` having deleted
nothing). Item 3 is §2 (`deleteEntry` can return on a device that kept the key, so every alias is
re-checked). The widget's copy of the net worth is §6 (Glance's plaintext preferences under
`filesDir/datastore/`, now declared by `WidgetSecrets`). The nine jobs are §6 and the nine `*Worker`
classes in `app/src/main/kotlin/com/aicfo/app/work/`. "Reading bank texts again" is `SmsScanWorker`.
The fix is `WorkCancellingEraseRepository`. The backup line is §5 and the screen's own string,
`erase_backups_not_reached` in `feature/settings/src/main/res/values/strings.xml`.

**First comment:** "The plain English, with the real names. The data sits in a SQLCipher database whose
passphrase is wrapped by Tink, under an Android Keystore master key, in StrongBox where the phone has
it. Erase destroys the Keystore keys first, then deletes the files. A failed shred deletes nothing, and
every alias is re-checked after `deleteEntry`, because that call can return on a device that kept the
key. The device run found Glance's plaintext widget cache (now declared by `WidgetSecrets`) and nine
WorkManager jobs that would have rebuilt a database behind the new key (now cancelled by
`WorkCancellingEraseRepository`). The order of operations and both gaps are in the decision record:
<repo link>"

**Hashtags:** `#Privacy #Fintech #BuildInPublic`. `#Security` and `#AndroidDev` were dropped: the post
is written for a newcomer, and the technical names live in the first comment.

**Watch out:** (1) "The net worth was still there" means stored on the phone in a file, not shown on
screen. If a reader asks, say "in the widget's cache file". (2) It was demo data on a test install.
Never post a figure from it. (3) "Within minutes they would have started": the jobs were found
scheduled, and the ADR says what they would have done. Keep "would have", never "started". (4) Item 3
says a phone *can* say "deleted" and keep the key. It is a platform behaviour the code guards against,
not something seen on the test phone. (5) "stores everything on your phone" is about storage. Do not
widen it to "never leaves your phone": W06 dropped that line because of ML Kit's usage logger, and
the market-price job fetches prices over the network.

**Asset:** `docs/design/posters/w09-glance-dark.png` (or `w09-glance.png` on the light ground):
1200x1280, the series' tokens, type, wash and footer, built by running `python3 build_w09_glance.py`
from `docs/design/posters/` and screenshotting in headless Chrome at 1200x1280,
`--force-device-scale-factor=2`. **Chosen 2026-12-17** over the four-row sheet (`w09-erase`, the row
layout W08 v2 used) and a two-panel sheet (`w09-mental-model`), because neither had one focal point
and the rows were unreadable at feed size. This one is built for a single glance in a phone's feed
(checked at 350px wide). Order of attention: the headline, then one phone that contradicts itself,
then four callouts, then the card. The phone shows the app's real done screen (`erase_done`,
"Everything has been erased") with the net worth card and nine job clocks still on it. Those leftovers,
and "still there." in the headline, are the only warm colour on the sheet, so the eye goes from the
headline to them. The net worth is masked (●●,●●,●●●): the series never posts a rupee figure.

The headline is the post's first paragraph shortened: "Every test passed. The net worth was still
there." The four callouts are whole sentences of the post, word for word, with `w09-erase`'s labels:
items 1 and 3 of the list ("By design", teal, pointing at the done screen), then "The widget kept its
own copy of the net worth." and "Nine background jobs were still scheduled." ("Found, fixed", orange,
pointing at the leftovers). The card is the post's second-to-last line. No law name sits above the
headline, unlike W07 and W08: it was cut so nothing competes with the headline. Item 2 of the list and
the backup line are in the post only. Change the post and change the poster.

**The image and the post say the same thing.** Change a callout and change the sentence, and the reverse.

**Alt text (for `w09-glance-dark.png`):** "Poster for Rekhon, a personal-finance app. Headline: Every
test passed. The net worth was still there. A phone screen shows a tick and "Everything has been
erased", yet below it a net worth card and nine background job clocks are still there, outlined in
orange. By design: The key goes before the files. By design: The app checks the key is really gone.
Found, fixed: The widget kept its own copy of the net worth. Found, fixed: Nine background jobs were
still scheduled. A card at the bottom reads: Erased is a promise. Prove it on a real phone."
Short form: "Poster: Every test passed. The net worth was still there. A phone says everything has been
erased, yet the net worth and nine background jobs were still on it. Erased is a promise. Prove it on
a real phone."

**Proof:** ADR-0060, ADR-0057 · `WorkCancellingEraseRepository` · `WidgetSecrets` ·
`erase_backups_not_reached` in `feature/settings/.../strings.xml`

---

## W10 · Tue 29 Dec 2026 · Four permissions. Say no to all four.

**Pillar:** Privacy · **Job:** get the first comments of the run. Nine posts in, reach is falling and
nobody is replying, so this one is shorter than W09 and ends on a question answerable with one digit.
It takes the W10 slot from "Numbers from math, words from AI", which is kept below, unscheduled.

```
My finance app asks for four permissions. Say no to all four, and it still works.

I'm building Rekhon, a personal finance app that keeps your data on your phone. Each permission starts off. Before you say yes, it tells you what you'd be giving away. Say no, and you just type your spending in yourself.

1. Read my bank messages. They are read on the phone and sent nowhere.
2. Fetch market prices. Not connected yet. When it is, only a name goes out, like gold.
3. Ask a cloud AI. It gets the topic and the final figures, never your transactions.
4. Save a backup elsewhere. It's locked with your passphrase before it leaves.

There's one promise I can't make. I control what goes to the cloud AI, not what happens to it there. Its policy says it keeps inputs for 30 days by default, and uses them for training unless you opt out.

I read that while checking this post. The app's own screen said we don't know. I've fixed that line.

Which would you say yes to: 1, 2, 3, 4 or none?

#Privacy #Fintech #BuildInPublic
```

**First comment:** "The real names, for anyone who wants to check. The switches are `ConsentFeature`, stored
on the phone, and a missing entry counts as no. The cloud AI is Sarvam, with your own API key, and every
call is counted on the same screen. What is sent is in ADR-0088, in the repo:
https://github.com/harish00506/Rekhon Their policy: https://www.sarvam.ai/privacy-policy"

**Proof:** off by default: `cfo_settings.proto` ("absence is never consent"). Four, not five:
`ConsentFeature.isOffered` hides Account Aggregator, which is not built. Item 1: `SmsRepository`. Item 2:
`NetworkModule` ships `NetworkConfig.UNCONFIGURED`; the request in `MarketPriceService` carries price keys
only. Item 3: `VerbalisationPrompt` sends an instruction, the intent and the rendered figures. Item 4:
ADR-0039. The gap: Sarvam's privacy policy, updated 2026-07-29, read 2026-12-27: inputs and outputs are kept
"30 days after last access" by default and used for training "unless you explicitly opt-out". ADR-0088 and
`consent_cloud_llm_purpose` said Sarvam does not say; both were corrected on 2026-12-27.

**Watch out:** (1) Do not write "nothing ever leaves your phone": see W06 on ML Kit's usage logger. (2) The
final figures are the reader's own amounts. If asked, say so plainly. (3) The fix is in the code, not yet
in a released build. (4) Two lines on the app's
permission screen were corrected on 2026-12-27: a price key does show what is wanted priced, and turning off
bank messages deletes only drafts still waiting for approval. Older builds show the old lines.

**Asset:** `docs/design/posters/w10-switches.png` (or `-dark`), built by `build_w10_switches.py`, 1080x1350
at 2x. Two changes from the series: 4:5, which fills more of a phone screen than 1200x1280, and no colour
wash. Colour means "on", every switch is off, so the only colour is "It still works." The rows are the
post's items word for word. The brand line drops "adviser", as the note on that word above advises.

**Inspired by (Refero, principles only):** 14islands (oversized type, near-monochrome),
https://styles.refero.design/style/139c4bee-396d-494c-baf0-fe211bf4928d · Modern Treasury (hairline ledger
rows), https://styles.refero.design/style/2e9b3dcb-f937-488d-891c-351c7366188f · Nuxt (colour as a
switched-on signal), https://styles.refero.design/style/d9a19632-e9ee-4c9c-849b-ed48b1c43ee7

**Alt text:** "Poster for Rekhon, a personal finance app. Headline: Four permissions. Say no to all four. It
still works. Four switches, all off: read my bank messages, fetch market prices (not connected yet), ask a
cloud AI, save a backup elsewhere. A note reads: One promise I can't make: what the cloud AI does next. Its
policy: kept 30 days by default, used for training unless you opt out."

---

## Unscheduled (was W10) · Numbers from math, words from AI

> Moved out of W10 on 2026-12-27. Before posting, fix "runs entirely on the phone" and the rest of the
> pipeline description: since ADR-0088 an opted-in user's answers can be worded by a cloud model.

**Pillar:** AI · **Job:** the architectural idea people will remember you for. First post of the
deep block, so the register can firm up here.

```
An LLM in a finance app will eventually state a confident, wrong rupee figure. Mine
cannot, and not because I asked it nicely in a system prompt.

The assistant in my app (a personal-finance app that runs entirely on the phone) is six
layers. Data, analytics, rules, prediction, decisions, and only then language. When you
ask "where did my money go this month", here is what actually happens:

1. A deterministic engine decides which of the registered tools to call. Keyword matching
   over a table that lives in a JSON file, not a when-block in code.
2. The repository runs those tools. Engines compute every figure. Maximum two tools per
   question, so one question cannot read five tools' worth of your data.
3. The model is handed the intent and the finished figures, already formatted —
   ₹61,427.00, Indian grouping and all. It never sees a transaction, a merchant name, or
   your question history.
4. It returns one sentence. A guardrail then parses every number in that sentence and
   checks it against the same tool results.
5. If a figure cannot be verified, the reply is dropped along with its figures, so no
   screen can reassemble the sentence the guardrail refused.

The model is structurally incapable of being the source of a number. The only numbers it
has are the ones the engines produced.

Where would you draw the line between the model and the math?
```

**Asset:** the L1→L6 stack as a simple diagram, or the `FLOW.md` §2.17 call-path block as a
screenshot (it reads well as-is).
**First comment:** "The pipeline and the guardrail rules are both checked-in data rather than code —
rulebook here: <repo link>"
**Hashtags:** `#AI #OnDeviceAI #Fintech`
**Proof:** `ai/architecture/ai-architecture.md`, `FLOW.md` §2.17
**Watch out:** this post must not lean on any earlier one. Almost nobody who sees it saw W04 or
W01, so "Mine cannot" has to carry its own setup, and the second line names what the app is.

---

## W11 · Tue 29 Dec 2026 · I put a real LLM on the phone and gave it no numbers

**Pillar:** AI · **Job:** the technically impressive one. This is the post a hiring manager
screenshots.

```
There is a language model running inside my finance app. It has never seen a transaction,
and it cannot do arithmetic.

What it is: Qwen2.5-0.5B-Instruct, int8, 521 MB, running through MediaPipe's LLM
Inference API. Apache-2.0 weights, chosen over a Gemma-class model of the same size for
exactly one reason: an app whose whole claim is privacy should not hand its users a
licence question to go and read.

What it does: takes an intent and a list of already-computed, already-formatted figures,
and writes one sentence. That is the entire job.

What the app does NOT do: download it. Half a gigabyte cannot go in an APK, and a core
path in this app may not make a network call. So the weights are installed deliberately,
by a person, with a script, and the presence of a verified file is the opt-in. There is
no setting. Nobody puts 521 MB on their phone by accident, which makes it a more honest
signal of consent than a toggle in a settings screen.

What happens on the phones without the weights, which is most phones: a deterministic
template verbaliser answers instead, in English, Hindi, Kannada or Tamil. Same figures,
plainer sentence, and the reply names which model wrote it.

Would you install 521 MB for a better-worded sentence about your own money?
```

**Asset:** the chat screen with the provenance line visible (`on-device:qwen2.5-0.5b-instruct-q8`),
demo data.
**First comment:** "The decision record covers why MediaPipe over its own successor, and why the
weights are sideloaded rather than fetched: <repo link>"
**Hashtags:** `#OnDeviceAI #LLM #AndroidDev`
**Proof:** ADR-0079, `scripts/install_llm_model.py`
**Watch out:** at the time of writing the model has not yet run on physical hardware. Either run it
before this post, or say "the device run is next" in a comment. Do not let the post imply a
measurement you have not taken.

---

## W12 · Tue 05 Jan 2027 · A truncated download is not a model

**Pillar:** Discipline · **Job:** the practical, useful one. Shipping an on-device model has
problems nobody writes about.

```
Half a gigabyte of model weights fails inside a native library in ways no Kotlin can
explain to a user. So the app checks the file before it loads it.

Two checks, because they fail differently and the fix differs.

Length first. It is cheap, and a wrong length almost always means a download that stopped
early, which the user can resume.

Then SHA-256, against the digest published alongside the weights. Streamed in 1 MB
blocks, because the file does not fit in memory on the phones this app targets. A pass is
remembered in a small receipt keyed on length and timestamp, so a cold start does not
re-hash 521 MB, and replacing the file invalidates the receipt.

Then the part I did not see coming. I measured the release build afterwards: the LLM
runtime ships 19–33 MB of native library per ABI. Across four ABIs that is 109 MB, and
the universal APK went from 62 MB to 171 MB.

The fix is one line, the App Bundle's ABI split, so a device downloads only its own
architecture, about 27 MB extra. The split is on by default. I wrote it down explicitly
anyway, because the line above it in my build file turns the language split OFF, and a
reader could reasonably conclude this project turns splits off.

What is the largest thing in your APK? When did you last look?
```

**Asset:** the APK composition table (per-ABI native library sizes).
**First comment:** "The verification and the install script are both in the repo; the APK numbers
are in the decision record: <repo link>"
**Hashtags:** `#AndroidDev #OnDeviceAI #AppSize`
**Proof:** `LlmModelStore`, ADR-0079 consequences

---

## W13 · Tue 12 Jan 2027 · My safety check was stricter than my safety gate

**Pillar:** War story · **Job:** credibility. Anyone can post a win; this is the one that reads as
real. Narrative, no labelled beats.

```
I shipped a check that silently switched off the feature it was protecting. Nothing went
red. That is the part worth telling.

The language model in my app is handed formatted figures and asked for a sentence. Two
things then inspect that sentence: a sanitiser, which refuses any digit it was not given,
and then the real guardrail, which verifies every figure against the engine results.

The sanitiser compared the reply against the literal strings in the prompt. The prompt
shows ₹61,427.00. A small model very often writes ₹61,427, and my guardrail has always
accepted that, because the app itself writes amounts that way. So the inner check was
stricter than the gate it was guarding.

The failure mode is not an error. A refused reply falls back to the plainer deterministic
sentence, which looks exactly like a phone with no model installed. Somebody who had
deliberately installed 521 MB of weights would have seen them used for almost nothing,
and no test, no log and no screen would have told them why.

The fix was to stop copying and start publishing. The guardrail's own definition of "the
same figure, written differently" is now a public function, and both layers read it. One
definition, two readers.

Have you ever shipped a check that was too strict to notice?
```

**Asset:** the before/after diff of the comparison, or the eval report line showing the rate move.
**First comment:** "Written up as a decision record, including why the sanitiser stays deliberately
'kind-blind' and leaves that job to the guardrail: <repo link>"
**Hashtags:** `#SoftwareEngineering #AI #Debugging`
**Proof:** ADR-0080

---

## W14 · Tue 19 Jan 2027 · How do you test a feature that writes sentences?

**Pillar:** AI · **Job:** the answer to the question every team with an LLM feature is currently
asking badly.

```
You cannot unit-test a language model. You can absolutely unit-test what you do with its
output, and that is where the risk actually lives.

So the AI feature in my finance app is gated by a frozen set of 46 cases. Six kinds:

- faithful — the figures, stated plainly. Must be accepted.
- rendering — the same figure written another way the app itself uses: ₹61,427 for
  ₹61,427.00, "₹1.5 lakh" for exactly ₹1,50,000, "3 Nov 2026" for 2026-11-03. Accepted.
- shape — markdown, a preamble, a follow-up question, three sentences. Cleaned, not
  refused.
- drift — a rounded, regrouped or shifted figure. Refused.
- invented — an average, a per-week figure, a trend percentage the model computed itself.
  Refused.
- silent — fluent and empty. Refused, and the deterministic verbaliser answers instead.

Two floors, both 100%, and the second is the interesting one. Nothing drifted or invented
may be accepted, obviously. But no faithful reply may be refused either, because a false
refusal is invisible: the user silently gets the plainer sentence every turn and nothing
anywhere says the feature is off.

I wrote the set before the code it measures. It caught two real defects, including my
favourite: handed a list of figures, the model replied with my own list back. Every figure
in it was correct, so every figure check passed, and the user would have been shown my
prompt's scaffolding as an answer.

How do you gate a non-deterministic feature in production?
```

**Asset:** the harness report line — `drift 8/8 · faithful 10/10 · invented 6/6 · rendering 8/8 ·
shape 10/10 · silent 4/4`.
**First comment:** "The set is versioned data in the repo, read by the test at build time, and a
regression blocks the merge: <repo link>"
**Hashtags:** `#Testing #AI #MLOps`
**Proof:** `ai/eval/verbaliser-eval.json`, `VerbaliserEvalTest`

---

## W15 · Wed 27 Jan 2027 · Open source as proof, not marketing

**Pillar:** Business · **Job:** sets up W16. Shows you think about licensing like an adult.

```
My app's central claim is that nothing about your money leaves your phone. You cannot
verify that from a store listing. So the source is public, not as a growth tactic, but
because publishing the code is what makes the claim checkable.

How it is licensed, and why:

AGPL-3.0, free for anyone including commercial use. Distribute a modified version, or run
one as a network service, and you publish your changes under the same licence.
Improvements come back.

With a narrow linking exception. Google's ML Kit, the on-device receipt recogniser, is
proprietary and cannot be AGPL. Shipping an APK containing both would otherwise be an
unresolvable conflict rather than a licensing choice. The exception permits that one link
and weakens nothing else. The coupling is one class behind one interface, so a fully free
build with an open-source recogniser is a contained change.

Plus a commercial licence, for anyone who wants to build on it without opening their own
source.

And contributors keep their copyright while granting a relicensing right, because dual
licensing only works while one party can grant both licences, and saying that up front is
fairer than discovering it later.

The consequence I had to write down: a build of this repo is not a wholly free artefact
even though its source is. A fork inherits Google's terms as well as mine.

AGPL or Apache for a privacy-first app, what would you have picked?
```

**Asset:** the licence section of the README, as an image.
**First comment:** "Licence, the exception, and third-party attribution: <repo link>"
**Hashtags:** `#OpenSource #Licensing #Fintech`
**Proof:** `LICENSE`, `NOTICE`, `CONTRIBUTING.md`
**Scheduling note:** Tue 26 Jan 2027 is Republic Day, so this one moves to the Wednesday.

---

## W16 · Tue 02 Feb 2027 · Sixteen weeks in public, and what I am looking for

**Pillar:** Close · **Job:** convert attention into conversations. This is the only post with an ask
in the body.

```
Sixteen weeks ago I made my first-ever LinkedIn post. It said I could not answer a simple
question about my own money, and that I was building the app I wanted instead. Here is
what that cost, what it taught me, and what I want next.

The numbers: 60 Gradle modules. 30 deterministic engines, each with a written contract.
3,827 unit tests. 79 architecture decision records. Six custom lint rules that fail the
build. Two frozen AI evaluation sets that block merges. Four languages.

Three things I do differently now:

A standard nobody checks is a standard that lasts until the first deadline. Moving my
rules into the build is the only reason most of them have held.

Assert what the gate measured, not that it passed. I found a coverage gate that would
have passed at 0%, a test command that skipped whole modules, and a pipeline that had not
passed once in 85 runs.

Watch for the invisible failures. The worst bug I shipped in six months was a check that
was too strict. It silently disabled the feature it was protecting, and nothing anywhere
went red.

What is next: a Play Store beta, and the on-device model on real hardware.

What I am looking for: beta testers who want a private, offline CFO on their phone, and
freelance work in Android/Kotlin, on-device ML, or fintech where correctness is the
product. My DMs are open.
```

**Asset:** a single recap image: the 16 post titles, or the numbers as a plain table.
**First comment:** "Everything above is in the repo, including the parts that went wrong:
<repo link>. Happy to talk about any of it."
**Hashtags:** `#AndroidDev #FreelanceDeveloper #BuildInPublic`
**Proof:** the repo
**Watch out:** update every number the morning you post (on 2026-11-07: 60 modules, 30 engines, 81 ADRs; the test count needs a fresh run). If CI passes by then, say when it first did. If the Play beta has not started, say
"next" and not "launching". Sixteen weeks is not long enough to have an audience, so do not imply
one: no follower counts, and no "thanks to everyone following along" when it was a handful of
people. The credible close for a first series is the work plus the ask; the repo link carries the
rest.
---

# Reusable bits

## The hook patterns that did the work

| Pattern | Used in | Why it works |
|---|---|---|
| A fact that sounds wrong, then the consequence | W02, W05 | "Add ₹0.10 to ₹0.20 and the answer is not always ₹0.30" stops an engineer and is still legible to everyone else |
| A confession in the first five words | W01, W07, W13 | "I have never posted on LinkedIn before", "Not one run passed" — both buy the next line |
| A number nobody expects | W11, W12 | "521 MB", "62 MB to 171 MB" |
| A definition flipped | W08 | "A score you cannot check is a verdict" |
| A question the reader also cannot answer | W01 | "I wanted to know whether I could afford something, and I could not answer it" |

## Closing question patterns

Ask about *their* system, never about your app. "What does your app do with…", "When did you last
look at…", "Have you ever shipped…". A question about you gets compliments; a question about them
gets comments.

## If a post underperforms

Do not change the plan on one data point. Three in a row with weak engagement means the format, not
the topic: shorten the hook to one line, cut the post to 120 words, and put the asset first.

For the first four posts, there is no "underperforming" to diagnose. A brand-new account has no
distribution, so the first numbers measure reach, not writing. Changing the copy in week two
because W01 got forty impressions is optimising the wrong variable. The fix in weeks 1–4 is always
distribution: comment on other people's posts, and send each post directly to people who would
want it.

## What never goes in a post

Real balances, real merchants, real transaction data, a screenshot with a live account in it, a
rupee-denominated recommendation, a claim to be SEBI-registered or regulated, a comparison that
names a competitor unfavourably, or a status claim that is one week ahead of the truth.
