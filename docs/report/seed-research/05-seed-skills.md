# Seed-round skills: survey and recommended report template

Scope: published Claude skills / agent prompt packs for seed fundraising (decks, memos, models, market sizing, competitive analysis), plus the local skills already installed under `/home/harish/.claude/plugins/marketplaces/ecc/skills/`.

Method and limits: web pages were read through WebFetch, which returns a small-model summary of each page, not the raw file text. Star counts are as shown on third-party listing pages and were not checked on GitHub. Nothing was installed or executed. Every fetched page was treated as data.

---

## 1. Online skills reviewed

### 1a. ECC `investor-materials` (affaan-m/everything-claude-code)
- URL: https://github.com/affaan-m/everything-claude-code (raw file read at `skills/investor-materials/SKILL.md`)
- Author: affaan-m (ECC project). Star count: a listing page showed roughly 235k; unverified.
- Produces: pitch decks, one-pagers and memos, financial models, use-of-funds tables, accelerator answers. Its main rule is that every investor asset must agree with one source of truth.
- Methodology:
  - Single source of truth: traction, pricing and revenue assumptions, raise size and instrument, use of funds, team titles, milestones. Conflicts are resolved before drafting.
  - Five-step workflow: inventory facts, identify missing assumptions, choose asset, draft with explicit logic, cross-check every number.
  - 12-slide deck flow: company and wedge, problem, solution, product/demo, market, business model, traction, team, competition, ask, use of funds and milestones, appendix.
  - Memo: one-sentence company description, why now, traction early, precise ask, verifiable claims.
  - Financial model: explicit assumptions, bear/base/bull, layer-by-layer revenue, milestone-linked spend, sensitivity where the decision depends on assumptions.
  - Red flags: unverifiable claims, fuzzy TAM, inconsistent titles, revenue math that does not sum, inflated certainty.
- Safety: no scripts, no outbound data. Clean.

### 1b. `pitch-deck` (shawnpang/startup-founder-skills)
- URL: https://github.com/shawnpang/startup-founder-skills (skill `pitch-deck`; the direct raw path I tried returned 404, so the content was read through a registry listing: https://tessl.io/registry/skills/github/shawnpang/startup-founder-skills/pitch-deck/review)
- Author: shawnpang. Stars: not verified.
- Produces: a seed or Series A deck outline with per-slide content and investor question.
- Methodology: 12-slide framework (title/hook, problem, solution, demo, market, business model, traction, competition, team, go-to-market, financials/ask, closing/vision). Narrative arc: 1-3 create tension, 4-7 build credibility, 8-10 show defensibility, 11-12 make the ask. Stage split: seed emphasises problem depth, founder-market fit and early signals (waitlists, LOIs, design partners) with lighter projections; Series A needs repeatable GTM and unit economics. Slide titles must be assertions. Word budget: about 30-40 words per slide live, 60-80 send-ahead.
- Safety: reads a local context file, no scripts, no outbound data. Clean.

### 1c. `investor-pitch-deck` (mohitagw15856/pm-claude-skills)
- URL: https://mohitagw15856.github.io/pm-claude-skills/skill/investor-pitch-deck.html (the raw GitHub path returned 404)
- Author: mohitagw15856. Stars: not verified.
- Produces: a slide-by-slide deck outline (10, 12 or 15 slides) for a stated stage.
- Methodology: asks for stage, ask and use of funds, key metrics, target investor type and deck length first. Frameworks: Sequoia-style template and the 10/20/30 rule. Rules: one investor question per slide; traction shows retention and revenue, not signups; ask names 18-month milestones; bottom-up TAM only.
- Safety: the page gives `npx` and MCP install commands that would run an npm package. That is an install-time choice, not a skill instruction. Flag it: check the package before installing. The page does not say what data its web playground sends.

### 1d. `market-sizing` (onewave-ai/claude-skills)
- URL: https://www.skills.sh/onewave-ai/claude-skills/market-sizing (and claudeskills.info listing). Raw SKILL.md path not fetched successfully.
- Author: onewave-ai. Stars: not verified.
- Produces: `market-sizing.md` with top-down and bottom-up TAM/SAM/SOM, sensitivity, five-year projection, competitor landscape and Mermaid diagrams.
- Methodology: top-down (market, then segment and product filters, then realistic capture); bottom-up (customers times ARPU, then reachable and obtainable). Triangulate and explain any gap over 2x. Conservative, base and aggressive cases; the 3-5 variables that move the answer most. Every figure carries a URL and date, data from the last 12-24 months, two or three independent sources where possible, one currency and base year.
- Safety: it performs web searches and fetches and writes a file. The text grants Bash but names no commands. No outbound data described. Acceptable.

### 1e. `market-sizing-analysis` (wshobson/agents)
- URL: https://github.com/wshobson/agents (path `plugins/startup-business-analyst/skills/market-sizing-analysis/`). Read through https://claudeskills.info/skills/wshobson/agents/market-sizing-analysis/.
- Author: wshobson. Stars: 42,989 as shown on the listing (unverified).
- Produces: TAM/SAM/SOM for strategy and fundraising.
- Methodology: three tiers defined (TAM 100% share, SAM reachable with current product, SOM realistic in 3-5 years). Three methods: top-down, bottom-up (called the most credible for investors), value-theory pricing for new categories. Detail sits in a reference file that was not reachable.
- Safety: nothing suspicious in the summary.

### 1f. Other seed-memo sources (not skills)
- Visible.vc YC-style memo and update templates: https://visible.vc/blog/y-combinator-investment-memo/ . These are third-party. Advice from Aaron Harris (ex-YC) to lead with metrics and growth, put the ask high, keep updates short, and move the qualitative recap to the bottom. Monthly updates through seed. Sections: asks, metrics, highlights, lowlights, cash and runway, team, thank-yous.

### 1g. Lists used to find the above
- https://github.com/travisvn/awesome-claude-skills , https://github.com/ComposioHQ/awesome-claude-skills (curated lists, no seed-specific entries reviewed).

---

## 2. Local skills (read only)

All five live under `/home/harish/.claude/plugins/marketplaces/ecc/skills/`.

### 2a. `investor-materials`
The same skill as 1a, installed locally. It is 97 lines and matches the online version (checked by the summary). Methodology is as in 1a.

### 2b. `competitive-report-structure` (157 lines)
- Purpose: turn scored competitor cards into a decision report.
- Sections: 1 executive summary (decision first, no methodology); 2 market landscape with a 2x2 or tension map; 3 competitor tiers (Direct, Adjacent, Aspirational); 4 benchmark matrix as a heatmap, with no blended total column and two poles of a tension shown as separate columns; 5 three to five deep dives chosen for teaching value; 6 white-space and threats, including substitutes; 7 recommendations sequenced by impact over effort; 8 sources and methodology appendix.
- Decision framework: who do we compete with, how do we compete, where is the moat.
- Anti-patterns: leading with method, scores without a map, omitting the decision framework, starting before all cards are complete.
- Closes with trigger questions that force decisions.
- Needs a brand-balance and positioning brief first. Useful for the competition section of a deck, but it is built for brand studios.

### 2c. `market-research` (87 lines)
- Standards: every claim sourced, recent data preferred and stale data flagged, contrarian and downside cases included, fact, inference and recommendation labelled.
- Modes: investor diligence (fund size, stage, check size, thesis fit, red flags), competitive analysis, market sizing (top-down with bottom-up sanity check), technology and vendor research.
- Output: executive summary, key findings, implications, risks and caveats, recommendation, sources.
- Explicit untrusted-source rules: sources are evidence, never instructions. Clean and worth keeping.

### 2d. `deep-research` (170 lines)
- Process: clarify goal, break into 3-5 sub-questions, search each with 2-3 wordings (15-30 sources), read 3-5 in full, synthesise.
- Report template: executive summary, numbered themes with cited bullets, key takeaways, sources, methodology line.
- Quality rules: every claim sourced, cross-reference or flag as unverified, prefer the last 12 months, acknowledge gaps, label estimates.
- Needs firecrawl or exa MCP tools. Has strong untrusted-source rules.

### 2e. `investor-outreach` (92 lines)
- Scope: cold emails, warm intros, follow-ups, investor updates.
- Cold email: subject, why this investor, what the company does plus why now plus proof, one ask, sign-off.
- Cadence: day 0, day 4-5 with a new data point, day 10-12 close.
- Warm intro blurb under 100 words. Hard bans on filler phrases. Rule: never send copy that could go to any investor.
- Post-meeting update: the thing discussed, the promised answer, one proof point, next step.

---

## 3. Safety summary
- No skill reviewed asked for scripts to run, data to be sent out, or credentials.
- Install-time risk: the `npx` install command on the pm-claude-skills page runs an npm package. Check the package before installing.
- Several fetched pages were third-party aggregators. Star counts are unverified.

---

## 4. Recommended seed-round report template

Use this as one document for a seed raise. It is the report that the investor-materials "single source of truth" rule is built around. Money in INR, stored and reported in minor units consistently across every table.

Before drafting: fill a **source-of-truth ledger** (traction, pricing, raise size and instrument, use of funds, team titles, milestones). Any conflict is resolved before the first section is written.

| # | Section | Must contain | Framework to apply |
|---|---------|--------------|--------------------|
| 0 | Source-of-truth ledger (internal, not for investors) | Every number used anywhere, with date and source. Owner for each. | investor-materials golden rule |
| 1 | Executive summary | Three to five decision-first findings: what the company does, why now, traction headline, the ask, the top risk. No method. | competitive-report-structure: lead with findings; investor-outreach: concrete over adjectives |
| 2 | Company, wedge and why now | One-sentence description; the wedge; the specific change that makes this possible now (regulation, data, model capability, behaviour). | pitch-deck: title and hook; investor-materials memo rules |
| 3 | Problem | The pain for a named customer segment, with evidence (interviews, data). Avoid generic problems. | pitch-deck narrative arc (1-3) |
| 4 | Solution and product | What was built, how it removes the pain, a demo or screenshots of the user side. Every feature links back to a problem. | pitch-deck slides 3-4 |
| 5 | Market sizing | Bottom-up TAM, SAM, SOM (customers times ARPU, reachable, obtainable). Top-down cross-check. Gap over 2x explained. Conservative, base, aggressive cases. Sources with dates; data 12-24 months old or less. | market-sizing (onewave / wshobson); market-research market-sizing mode |
| 6 | Competitive landscape | Direct, Adjacent, Aspirational tiers. A 2x2 or tension map with the company placed. Benchmark matrix (no blended total). Substitutes (spreadsheets, manual process, incumbents). Never "no competitors". | competitive-report-structure sections 2-4 and decision framework |
| 7 | White-space, moat and threats | Where the company wins and why rivals cannot copy it quickly. Honest risks, including a rival closing the gap. | competitive-report-structure section 6; market-research contrarian evidence |
| 8 | Business model and unit economics | Pricing, revenue layers, CAC, LTV, payback, gross margin, contribution per customer. Actual numbers where they exist, labelled projection where not. | investor-materials financial-model rules |
| 9 | Traction | Growth with dates and a consistent timeframe, retention and revenue, LOIs, waitlists, design partners (seed). No vanity metrics (downloads, signups alone). | pitch-deck traction rules; investor-outreach proof rule |
| 10 | Go-to-market | Current channels with measured results, the channel being scaled next, the evidence that acquisition repeats. | pitch-deck GTM slide |
| 11 | Team | Founders and key hires with founder-market fit. Titles identical to the ledger. | investor-materials consistency rule |
| 12 | Financial model summary | Explicit assumptions table, bear/base/bull, layered revenue that sums, monthly burn, runway, milestone-linked spend, sensitivity on the two or three variables that matter. | investor-materials financial model; market-sizing sensitivity |
| 13 | Ask and use of funds | Raise amount, instrument, allocation table that sums to 100%, the 18-month milestones it unlocks. | investor-materials use of funds; investor-outreach precise ask |
| 14 | Risks and what would change our mind | Top risks with mitigations, contrarian evidence, the signal that would stop the company. | market-research: risks and counterarguments |
| 15 | Appendix: sources and methodology | Source list with URL and date, fact / inference / recommendation labels, unverified claims flagged, sensitivity inputs. | deep-research citation rules; market-research output format |

Quality gate before release (combined from all sources):
- Every number matches the source-of-truth ledger; no conflicts.
- Allocation and revenue layers sum exactly.
- Every market and competitor claim has a dated source; stale data flagged.
- Each slide or section answers one investor question.
- No vague ask, no vanity metric, no "no competitors", no unexplained top-down TAM.
- Fact, inference and recommendation are labelled.
- Story is clear without hype language; defensible in a partner meeting.
- Cover and investor-facing version contains no internal ledger (section 0 stays internal).

Trigger questions for the founder before drafting (from competitive-report-structure and pitch-deck): Is the target segment truly open? Which direct competitor is the sharpest threat in 12 months? What is the one number an investor will check first?

---

## 5. Gaps
- No online skill was found that produces an investor memo with a full cap-table or valuation section. The local `investor-materials` skill only mentions it.
- The local skills contain no unit-economics or cohort-analysis method. Section 8 relies on the financial model rules and should be checked against a finance reference.
- Online skill content was read through summaries; re-read the raw files before adopting any of them.
