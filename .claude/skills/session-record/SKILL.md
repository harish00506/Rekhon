---
name: session-record
description: Write the end-of-session record for AI Personal CFO (CLAUDE.md §10) — the docs/sessions/YYYY-MM-DD-<slug>.md file plus the DECISIONS.md / FLOW.md pointers. Use at the end of every session that changed code, or when the user says "write the session file", "session record", or "update DECISIONS/FLOW".
---

# Session record (CLAUDE.md §10)

Write `docs/sessions/YYYY-MM-DD-<slug>.md` at the end of every session that changes code, and
commit it with the other docs. **No separate commit.**

`DECISIONS.md` is an **index**: when an ADR exists it gets one line and a link, never a
restatement. The session file holds the full reasoning; the root file holds the pointer.

**The session file has three sections, in this order:**

1. **Decisions this session** — each decision with its full reasoning. The one-liners go up to
   `DECISIONS.md`.
2. **Flow changed this session** — the call chains added or altered, as arrow chains matching
   `FLOW.md`'s style.
3. **Code changed this session** — path → what it does now, one row each.

Copy an existing file in `docs/sessions/` for the house style.
