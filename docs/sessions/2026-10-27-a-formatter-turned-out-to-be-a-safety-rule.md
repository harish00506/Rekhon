<!--
  Why:  CLAUDE.md §10 — one file per working session.
  What: W03 of the LinkedIn run gets written as a story and gets its poster, and the two planning
        documents are corrected where they no longer described what the posts are.
  Result: a reader can see why W03's asset stopped being a screenshot, which claims in the copy
          trace to which file, and which stated rule was fiction before this session.
  Changelog: 2026-10-27 — Created.
             2026-10-28 — Row 2 of the sheet reworded; §1 records why.
-->

# 2026-10-27 — A formatter turned out to be a safety rule

**Branch:** `dev` (`7dfeda3`)
**Versions:** VERSION **unchanged** · versionCode **unchanged** · schema **unchanged** —
**no application code changed.** Nothing in `:app`, `:core:*`, `:domain:*`, `:data:*`, `:ml:*`,
`:feature:*`, `:sync:*`, `:widget` or `:lint` was touched, and no Gradle file was read or written.
The only code added is one Python asset builder under `docs/design/posters/`.

**Asked for:** create W03, and make the content read like a story.

---

## 1 · Decisions this session

**W03's copy is a story with a hinge, not a rule with examples.** The drafted W03 opened on the
grouping and then listed what the code permits, which reads as documentation. What actually
happened has a shape: a half-hour job, a standard library that could not do it twice over, and
then a second and much larger question hiding behind the first one. So the body follows that
order, and "Then the harder question turned up" is the hinge, the same structural job "Adding was
the easy half" does in W02. The closing line, *a formatter was the last place I expected a safety
rule*, is the conclusion the reader arrives at rather than the premise they are handed.

**Both wrong turns are on record, so neither was invented.** The W01–W05 voice rule wants a
sentence per post about what I got wrong. `MoneyFormatter`'s own doc comment already holds two:
`DecimalFormat` supports a single grouping size, so `#,##,##0.00` silently degrades to Western
grouping ("verified, not assumed" is the comment's own phrase), and
`NumberFormat.getCurrencyInstance(en-IN)` is correct but moves with platform locale data between
JDK versions and Android releases, which would make the tests depend on the machine. Paragraph
three is those two facts in plain English. Nothing rhetorical was added on top.

**The asset stopped being a screenshot.** The plan specified "a side-by-side of both groupings on
a real screen". That pictures the smallest claim the post makes. The argument is not that
₹1,23,456.78 looks better than ₹123,456.78 — it is that deciding which ways of writing a number
count as the *same* number turned a formatter into a safety rule, and a screenshot cannot say
that. So W03 gets a sheet in W01's drawing carrying the post's three beats in the post's order,
and the side-by-side is kept for replies, exactly as W02's terminal shot was.

**Row 2 of the sheet states the constraint, not the mechanism (2026-10-28).** It read "a language
model writes the sentences about the figure → only listed renderings pass", which names what the
system contains. What the row is actually about is what the system is forbidden to do, so it now
reads "The AI explains the number. It mustn't change it. → Only verified number formats are
allowed. Every figure the AI writes must match an approved way of expressing the original amount."
Nothing behind it changed: "approved way of expressing the original amount" is `AllowedRenderings`
said in words a reader who has never met *rendering* can follow. Its subheading keeps the full
stop the reworded line was given, which rows 1 and 3 do not have.

**The sheet is a third sibling, not an abstraction.** `build_w03_lakh.py` copies
`build_w02_money.py`'s layout and tokens rather than importing them, for the reason that file
already states: three posters still do not earn a shared module, and a change to W03's sheet must
never silently redraw W01's.

**A stated rule that nothing followed was corrected rather than left standing.** Both planning
documents said W02–W03 stay "under 190 words". W02 shipped at 225 and W03 came out at 227, because
a story has to pay for the wrong turn it records and a list does not. Rather than leave a ceiling
neither post respects, both files now say what the posts actually are and why. The half of that
rule that is doing real work — no jargon in the body, no em dashes — is unchanged and still holds.

---

## 2 · Flow changed this session

None. No runtime call path was added, removed or reordered; `FLOW.md` is untouched.

---

## 3 · Code changed this session

| Path | What it does now |
|---|---|
| `docs/design/posters/build_w03_lakh.py` | **New.** Writes W03's sheet in both grounds, in W01's drawing. Three rows: no standard formatter will write ₹1,23,456.78 → the 2,2,3 rule written out; the AI explains the number and mustn't change it → only verified number formats are allowed; "about ₹2 lakh" for ₹1.5 lakh is a third gone → rounding stops at the rupee. Its first draft's rows wrapped and pushed row 3 over the footer, which is recorded in its changelog as the reason W01's and W02's rows are the length they are |
| `docs/design/posters/w03-lakh.html`, `w03-lakh-dark.html` | **New.** Generated output |
| `docs/design/posters/w03-lakh.png`, `w03-lakh-dark.png` | **New.** 2400x2560 (1200x1280 at scale 2), headless Chrome. Post the dark one |
| `docs/linkedin-posts.md` | W03 rewritten as a story, with the new asset spec, a first comment that carries every real name the body leaves out, the proof list, and the process-line note that points both wrong turns at `MoneyFormatter`'s doc comment. The length paragraph now states the measured lengths |
| `docs/linkedin-showcase-plan.md` | W03's beats re-stated in the story's order, its asset changed to the poster, and §2.2's length figure corrected |

---

## 4 · What was verified, and what was not

- **Every factual claim in the copy was read out of the code, not recalled.** Indian 2,2,3 grouping
  and both rejected approaches: `core/model/.../MoneyFormatter.kt`. Rounding stops at the rupee,
  exact-only lakh and crore wording, and Western grouping not being a rendering:
  `domain/engines/guardrail/.../AllowedRenderings.kt` and ADR-0048 §2–§4. The versioned rule row
  the first comment mentions exists: `RULE-GRD-TRANSFORMS` in `ai/rules/rulebook.md`.
- **Both sheets were rendered and looked at**, in both grounds, at 2x. The first render overflowed
  the footer and was fixed before anything else was written.
- **Not run:** no Gradle task, no test, no lint, no SonarQube. Nothing in this session is compiled
  or compilable, and no application code was touched, so there was nothing for those gates to say.
  Stating that is the point of §8.1's honesty clause.
