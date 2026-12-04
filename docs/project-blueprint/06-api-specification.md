---
title: "06 — API Specification"
status: Draft — specification complete, implementation not built
last_updated: 2026-10-23
owner: Harish G — project owner
purpose: The HTTP contract the app is written against, what of it exists, and the rules that hold whether or not it ever ships.
---

# 06 — API Specification

[← Master Blueprint](00-master-blueprint.md) ·
Related: [05 Architecture](05-application-architecture.md) ·
[09 Risks & Open Questions](09-risks-decisions-and-open-questions.md) ·
[10 Traceability](10-traceability-matrix.md)

> **Read this first.** This document is **not** marked NOT APPLICABLE, and it is also not
> a description of running software. The app has a specified backend (SRS §22) and a
> client written against it, and **the backend is not built**. One endpoint is consumed
> by shipped code; eleven are specified and unimplemented on both sides. That is
> `GAP-001`, and it is the largest single gap in this blueprint.
>
> The honest framing: this is a **client-side contract**. It exists so that the one
> network path in the app is written once, correctly, against a specification — and so
> that the day a proxy is stood up, nothing in the app has to be redesigned to use it.

---

## 1. Why there is an API at all, and why it is this small

`P-01` says no financial data leaves the device. `P-04` says every core feature works
offline. Between them they leave exactly one legitimate reason for a server: **facts about
the world that the device cannot compute** — a gold price, a mutual-fund NAV, the repo
rate, a fuel price, an FX rate, a tax table.

So the API design rule is not "what would be convenient to put on a server" but **"what
does the device have no way of knowing?"** Everything else stays local. That is why
there are no user-data endpoints, no account endpoints, no transaction endpoints, and no
login.

The two consequences are worth stating plainly:

- **The server is never an authority on the user.** It holds no row about anyone. A
  breach of it exposes gold prices.
- **The client treats every endpoint as optional.** Five-second timeouts, exponential
  backoff, a circuit breaker, and silent degradation to cache with a staleness label.
  Not as resilience engineering — as the normal case.

## 2. Style, and the environments

| Aspect | Decision |
|---|---|
| Style | REST over HTTPS, JSON bodies, a versioned path prefix `/v1` |
| Evolution | Additive only within a version. A field may be added; none may be removed or retyped |
| Transport | TLS 1.3, certificate pinning to our own host, no cleartext (manifest-enforced) |
| Base URL | **Blank, in every shipped build.** A configured host cannot even be expressed without certificate pins, which is enforced in `NetworkConfig` (ADR-0030) |
| Environments | None exist. There is no dev, stage or production host to name — recording a placeholder URL here would read as a control while protecting nothing |
| Content type | `application/json; charset=utf-8` |
| Dates | ISO-8601. Date-only fields are `yyyy-MM-dd`; instants are RFC-3339 UTC |
| Money in payloads | Minor units as a JSON integer, with an explicit `currency`. No decimal numbers for money, ever (BR-001) |

## 3. Authentication and authorisation

| Aspect | Decision |
|---|---|
| Registration | An anonymous device key pair. No email, no password, no account (SRS §22.1) |
| Credential | A signed device token obtained from `API-012` |
| Authorisation | There is nothing to authorise. Every endpoint serves public facts, or stores an opaque blob the server cannot read |
| Rate limiting | Per device token, server-side. The client batches: one market refresh per app-open, otherwise a daily WorkManager job |
| What the token is **not** | It is not an identity. It cannot be linked to a person, and losing it costs the user nothing but a re-registration |

## 4. Conventions

### 4.1 The error envelope

Every non-2xx response carries the same body:

```json
{
  "code": "RATE_LIMITED",
  "message": "Too many requests for this device token.",
  "retryable": true
}
```

| `code` | HTTP | `retryable` | Client behaviour |
|---|---|---|---|
| `BAD_REQUEST` | 400 | false | A bug in the client. Log (without PII), do not retry |
| `UNAUTHENTICATED` | 401 | false | Re-register once, then give up and use cache |
| `NOT_FOUND` | 404 | false | Treat the instrument as unpriced — report coverage, never substitute zero |
| `RATE_LIMITED` | 429 | true | Exponential backoff; the daily job picks it up |
| `UPSTREAM_UNAVAILABLE` | 502 | true | Serve cache with its staleness label |
| `SERVER_ERROR` | 500 | true | Serve cache; open the circuit breaker after repeated failures |
| `VERSION_CONFLICT` | 409 | false | Backup blob only: a newer blob exists. Surface the conflict, never overwrite silently |
| `PAYLOAD_TOO_LARGE` | 413 | false | Backup blob only: over 50 MB. Report it to the user |

**The rule that matters more than the envelope:** no error path may leave a screen
blank or a figure invented. Every failure resolves to cached data with a label, or to an
explicit "not available" (`P-02`, `P-04`).

### 4.2 Pagination, filtering, sorting

Not used, and that is a decision rather than an omission. Every endpoint is either a
**batch lookup by explicit ids** (`?ids=`, `?schemes=`, `?pairs=`) or a **bounded
series** (`?days=`). There is no collection to page through, because the server holds no
collection about the user. Batch size is capped server-side at 100 ids per request; the
client splits.

### 4.3 Caching

| Mechanism | Use |
|---|---|
| `ETag` / `If-None-Match` | Every `GET`. A 304 is the expected steady state for a daily-updating price |
| Client TTL | Per feed, stored with the cached row alongside its observation date |
| Staleness label | Every screen rendering external data shows "as of <date>" from the cached observation date, not from the fetch time |

### 4.4 Idempotency

`POST` and `PUT` carry `Idempotency-Key` (a client UUID). The server must treat a repeat
as the original. This matters for exactly one endpoint in practice — a backup blob `PUT`
retried after a timeout must not create a second version.

### 4.5 Versioning and deprecation

| Rule | Detail |
|---|---|
| Path versioning | `/v1`. A breaking change is `/v2`, never a changed `/v1` |
| Deprecation | A `Deprecation` header and a minimum six-month overlap — but note the client already treats every endpoint as optional, so the realistic deprecation path is "the client falls back to cache", which is a degradation the app is built for |
| Client tolerance | Unknown JSON fields are ignored by kotlinx.serialization configuration, so an additive server change cannot break an older client |

---

## 5. Operations

| API | Method | Path | Purpose | Auth | Requirements | As built |
|---|---|---|---|---|---|---|
| API-001 | GET | `/v1/market/prices?ids=…` | Batch quotes: gold, silver, crypto, indices | Device token | FR-042, FR-073 | **Client only** — `MarketDataApi.getPrices`, and it ships unconfigured |
| API-002 | GET | `/v1/market/nav?schemes=…` | Mutual-fund NAVs, AMFI-sourced, end of day | Device token | FR-042, FR-046 | No |
| API-003 | GET | `/v1/market/macro` | CPI series, repo rate, small-savings and FD rate ranges | Device token | FR-073, FR-081 | No |
| API-004 | GET | `/v1/market/fuel?city=…` | Daily petrol and diesel price for a coarse city id | Device token | FR-050 | No |
| API-005 | GET | `/v1/market/history?ids=…&days=…` | Daily OHLC series for the signal engine and its backtests | Device token | FR-078 | No |
| API-006 | GET | `/v1/market/fx?pairs=…` | Daily FX reference rates for multi-currency consolidation | Device token | FR-073 | No |
| API-007 | GET | `/v1/knowledge/tax?fy=…` | Versioned Indian tax rule tables | Device token | FR-081 | No — which is why the tax engine states what it left out (ADR-0072) |
| API-008 | GET | `/v1/knowledge/calendar?year=…` | Festival and season events for the seasonality engine | Device token | FR-064 | No |
| API-009 | GET | `/v1/knowledge/maintenance?class=…` | Vehicle and appliance maintenance knowledge-base updates | Device token | FR-067, FR-068 | No — the KB ships in `ai/` instead |
| API-010 | PUT/GET/DELETE | `/v1/backup/blob` | An end-to-end-encrypted backup blob, ≤ 50 MB, server-blind | Device token | FR-087 | No — local SAF backup ships instead |
| API-011 | POST | `/v1/llm/chat` | An opt-in cloud LLM relay taking a structured context pack, never raw transactions | Device token | FR-077 | No — and deliberately so: the on-device model shipped first (ADR-0079) |
| API-012 | POST | `/v1/device/register` | Anonymous device registration returning a signed token | None | API-001…API-011 | No |

---

## 6. Operation detail

Every operation is specified to the same depth, whether or not it is built, because an
endpoint the app will one day call has to be designable from this document alone. The
**As built** column in §5 is the honest status; this section is the contract.

Three rules hold across all twelve and are not repeated per operation:

- **No request carries user data.** Not an amount, not a merchant, not a transaction id,
  not a precise location. The parameters are public identifiers — a price key, a scheme
  code, a financial year, a coarse city (`P-01`).
- **Every money figure is an integer in minor units** and every date is an ISO
  `yyyy-MM-dd` string. A fractional `*_minor` field is rejected by the client's
  deserialiser rather than rounded (`BR-001`, `MNY-001`, `TIM-002`).
- **Every fact carries the date it was observed or published**, because an engine result
  has to be reproducible from the inputs it had (`AI-ARC-006`, `BR-013`).

### API-001 — Batch quotes

`GET /v1/market/prices?ids=GOLD_24K_INR,BTC_INR&as_of=2026-10-23`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `ids` | comma-separated list, ≤ 100 | yes | Price keys. A key is a public identifier, never a holding id |
| `as_of` | `yyyy-MM-dd` | no | Defaults to the latest available close |

**Response 200**

```json
{
  "as_of": "2026-10-23",
  "prices": [
    { "id": "GOLD_24K_INR", "unit": "GRAM", "price_minor": 982340, "currency": "INR", "observed_on": "2026-10-23" },
    { "id": "BTC_INR", "unit": "UNIT", "price_minor": 812345600, "currency": "INR", "observed_on": "2026-10-23" }
  ],
  "unavailable": ["SILVER_INR"]
}
```

| Field | Type | Meaning |
|---|---|---|
| `as_of` | `yyyy-MM-dd` | The close date this response speaks for |
| `prices[].id` | string | Echoes the requested key, so a partial response is attributable |
| `prices[].unit` | enum | `GRAM`, `UNIT`, `INDEX_POINT` — what one `price_minor` buys |
| `prices[].price_minor` | integer | Minor units. Never a decimal (BR-001, VAL-015) |
| `prices[].observed_on` | `yyyy-MM-dd` | What the staleness label shows. **Not** the fetch time |
| `unavailable[]` | array of id | Ids the upstream had no price for. The client reports these as missing coverage and **never** substitutes zero (ADR-0029) |

**Status codes** 200 · 304 (ETag match) · 400 (`BAD_REQUEST`, malformed or over-long
`ids`) · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — serve `market_close` from cache with its
`close_iso_date` as the label; if there is no cached row, report the holding as unpriced.
A price is never interpolated, extrapolated or defaulted.

**Validation** — VAL-015 (a price must carry the date it was observed). A response whose
`price_minor` is fractional is rejected by the client's deserialiser rather than rounded.

### API-002 — Mutual-fund NAVs

`GET /v1/market/nav?schemes=118989,120503&as_of=2026-10-23`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `schemes` | comma-separated AMFI scheme codes, ≤ 100 | yes | Public scheme codes. The user's units are never sent |
| `as_of` | `yyyy-MM-dd` | no | Defaults to the latest published NAV date |

**Response 200**

```json
{
  "as_of": "2026-10-23",
  "navs": [
    { "scheme": "118989", "nav_minor": 8742, "currency": "INR", "nav_date": "2026-10-23" },
    { "scheme": "120503", "nav_minor": 134560, "currency": "INR", "nav_date": "2026-10-22" }
  ],
  "unavailable": ["999999"]
}
```

| Field | Type | Meaning |
|---|---|---|
| `navs[].nav_minor` | integer | Paise per unit. Four-decimal NAVs are carried as paise and the precision loss is accepted deliberately — see below |
| `navs[].nav_date` | `yyyy-MM-dd` | The date AMFI published it. Rows in one response may differ |
| `unavailable[]` | array | Codes with no published NAV. Reported as missing coverage |

**Status codes** 200 · 304 · 400 · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — as API-001: the cached close, labelled with its
own date, or unpriced. A holding whose NAV is unavailable is excluded from the allocation
denominator rather than valued at zero (`UC-024-E1`).

**Validation** — VAL-015. **End of day only**: an intraday NAV does not exist, and the
client must not imply one by relabelling a stale figure as current.

**Why the return is not in this response.** The endpoint supplies a *price*. XIRR and
absolute gain are computed on the device from the user's own lots, because a return is a
figure about the user and `P-03` puts every such figure in a deterministic engine
(`FR-046`, ADR-0028).

**The precision decision.** NAVs are published to four decimals and `nav_minor` holds
two. The unit price is therefore rounded at the paise, and the resulting valuation error
is bounded by half a paisa per unit — material only at holdings far larger than this app
targets. Carrying a third unit scale to avoid it was rejected as a worse trade than a
bounded, stated error (`MNY-001` keeps one scale everywhere).

### API-003 — Macro series

`GET /v1/market/macro`

**Request** — no parameters. The response is small and fully cacheable; a parameterised
series would invite the client to ask for a window it then interprets, and the engines
want the whole published series.

**Response 200**

```json
{
  "repo_rate_bps": 650,
  "repo_published_on": "2026-10-01",
  "cpi": [
    { "period": "2026-09", "index_points_bps": 1874300, "published_on": "2026-10-12" }
  ],
  "savings_rates": [
    { "instrument": "PPF", "rate_bps": 710, "effective_from": "2026-10-01" },
    { "instrument": "FD_1Y", "rate_bps_low": 650, "rate_bps_high": 745, "effective_from": "2026-10-01" }
  ]
}
```

| Field | Type | Meaning |
|---|---|---|
| `repo_rate_bps` | integer bps | Feeds floating-rate loan logic (`BR-002` — rates are bps, never a float) |
| `cpi[].index_points_bps` | integer bps | The index, scaled, so no decimal ever appears |
| `savings_rates[]` | array | A single rate, or a low–high range where the market quotes one |
| `*_published_on` / `effective_from` | `yyyy-MM-dd` | Mandatory. A macro figure with no date is unusable for a reproducible result |

**Status codes** 200 · 304 · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — the loan screens use the rate stored on the loan
itself, which is the user's own contracted figure and needs no network at all. Only the
*comparison* against the current market rate is lost, and the screen says the comparison
is unavailable rather than comparing against a stale rate silently.

**Validation** — a rate arriving as a decimal percentage rather than bps is rejected, not
converted: silently multiplying by 100 is how a 6.5% rate becomes 650% in a forecast.

### API-004 — Fuel price

`GET /v1/market/fuel?city=BLR`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `city` | enum, coarse city id | yes | **Deliberately coarse.** A precise location would be personal data leaving the device, which `P-01` forbids |

**Response 200**

```json
{
  "city": "BLR",
  "fuels": [
    { "fuel": "PETROL", "price_minor": 10287, "unit": "LITRE", "observed_on": "2026-10-23" },
    { "fuel": "DIESEL", "price_minor": 9134, "unit": "LITRE", "observed_on": "2026-10-23" }
  ]
}
```

**Status codes** 200 · 304 · 400 (unknown city) · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — the vehicle running-cost figure uses the user's
own last recorded fuel entry. Where there is none, the fuel component is omitted from
the monthly cost and named as omitted (`FR-050`, `UC-029-F1`).

**What this endpoint cannot fix.** `FR-049`'s mileage-anomaly insight needs a fuel *log*,
which the app does not have (`GAP-009`). A price feed alone does not deliver that
requirement, and this document does not pretend otherwise.

### API-005 — Price history

`GET /v1/market/history?ids=NIFTY50&days=1825`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `ids` | comma-separated keys, ≤ 10 | yes | Fewer than API-001 allows, because each id returns a series |
| `days` | integer, ≤ 1825 | no | Defaults to 365. Five years is the cap |
| `since` | `yyyy-MM-dd` | no | For the incremental fetch after the first full one |

**Response 200**

```json
{
  "series": [
    {
      "id": "NIFTY50",
      "unit": "INDEX_POINT",
      "candles": [
        { "d": "2026-10-23", "o": 2456780, "h": 2461200, "l": 2448900, "c": 2459100 }
      ]
    }
  ],
  "truncated": false
}
```

| Field | Type | Meaning |
|---|---|---|
| `candles[].d` | `yyyy-MM-dd` | Trading day. Non-trading days are absent, not zero-filled |
| `candles[].o/h/l/c` | integer | Minor units or scaled index points. Short names because a five-year series is 1,250 objects |
| `truncated` | boolean | True when the window was clipped to the cap, so the client knows the series is not the whole request |

**Status codes** 200 · 304 · 400 (`days` over the cap, or over 10 ids) · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — this is the one endpoint whose absence **removes**
a feature rather than degrading it. With no history there is no backtest, and the signal
engine reports "not measurable yet" instead of scoring (ADR-0055, `UC-045-F1`).

**Why the fetch is incremental.** A full five-year series per instrument is the single
largest payload the client would ever request. It is fetched once when an instrument is
first watched, then extended by `since`, so the steady state is a handful of candles a
day (`NFR-006` — battery and data are a cost the user pays).

### API-006 — FX rates

`GET /v1/market/fx?pairs=USDINR,AEDINR`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `pairs` | comma-separated pairs, ≤ 20 | yes | Reference pairs. The amount being converted is never sent |

**Response 200**

```json
{
  "as_of": "2026-10-23",
  "rates": [
    { "pair": "USDINR", "rate_bps": 886400, "observed_on": "2026-10-23" }
  ]
}
```

| Field | Type | Meaning |
|---|---|---|
| `rates[].rate_bps` | integer bps | 88.64 INR per USD as 886400 bps. Integers only (`MNY-002`) |
| `rates[].observed_on` | `yyyy-MM-dd` | Shown beside every converted figure |

**Status codes** 200 · 304 · 400 · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — a foreign-currency balance is shown in its own
currency, unconverted, with a note that the consolidated total excludes it. A conversion
at a stale rate presented as current is the error this avoids.

**For display only.** No engine computes on a converted figure. A converted amount is
always shown with its rate and that rate's date, because an amount the user cannot
re-derive is an amount they cannot check (`P-02`).

### API-007 — Tax knowledge

`GET /v1/knowledge/tax?fy=2025-26`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `fy` | `yyyy-yy` | yes | The Indian financial year the tables are wanted for |

**Response 200**

```json
{
  "fy": "2025-26",
  "version": "tax-kb-1.4.0",
  "effective_from": "2025-04-01",
  "regimes": [
    {
      "regime": "NEW",
      "slabs": [ { "upto_minor": 30000000, "rate_bps": 0 }, { "upto_minor": 70000000, "rate_bps": 500 } ],
      "standard_deduction_minor": 7500000,
      "rebate": { "limit_minor": 120000000, "max_minor": 6000000 }
    }
  ],
  "capital_gains": [
    { "asset": "EQUITY_LISTED", "horizon_months": 12, "short_rate_bps": 2000, "long_rate_bps": 1250,
      "long_exemption_minor": 12500000, "rules_effective_from": "2024-07-23" }
  ]
}
```

| Field | Type | Meaning |
|---|---|---|
| `version` | string | **Cited in every engine result that used it** (`AI-ARC-006`) |
| `slabs[].upto_minor` | integer | The upper bound of the band in paise; the last band omits it |
| `capital_gains[].rules_effective_from` | `yyyy-MM-dd` | The post-23-July-2024 regime is a different rule set, not a different rate |

**Status codes** 200 · 304 · 400 (unknown `fy`) · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — and this is the shipped state. The tax engine
runs on whatever the local `ai/` knowledge base holds and **states exactly what it could
not estimate**, rather than filling the gap with last year's slabs (ADR-0072,
`UC-048-F1`). The estimate is partial and says so.

**Why a version and not just a date.** Two engines run months apart must be able to agree
on which table each used. A date says when the response was fetched; the version says
what was in it.

### API-008 — Calendar

`GET /v1/knowledge/calendar?year=2026&region=IN`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `year` | integer | yes | Calendar year |
| `region` | enum | no | Defaults to `IN`. Regional festival sets differ within India |

**Response 200**

```json
{
  "year": 2026,
  "region": "IN",
  "version": "calendar-kb-1.1.0",
  "events": [
    { "id": "DIWALI", "start": "2026-11-08", "end": "2026-11-12", "kind": "FESTIVAL", "spend_prior": "HIGH" },
    { "id": "SCHOOL_FEES_Q1", "start": "2026-04-01", "end": "2026-04-30", "kind": "SEASON", "spend_prior": "MEDIUM" }
  ]
}
```

| Field | Type | Meaning |
|---|---|---|
| `events[].spend_prior` | enum | A *shared* prior — `HIGH`, `MEDIUM`, `LOW` — never a figure. The amount is always the user's own history |
| `version` | string | Cited in the seasonality engine's evidence |

**Status codes** 200 · 304 · 400 · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — the seasonality engine uses the user's own
history first and only then this prior (ADR-0044), so the endpoint's absence **lowers
precision rather than breaking the feature**. A first-year user loses the festival nudge
and nothing else.

**Why a prior and not a number.** A shared figure would be a prediction about this user
drawn from other people, which `P-02` cannot explain and `P-03` will not let an engine
treat as an input to money arithmetic.

### API-009 — Maintenance knowledge

`GET /v1/knowledge/maintenance?class=HATCHBACK_PETROL`

**Request**

| Parameter | Type | Required | Meaning |
|---|---|---|---|
| `class` | enum | yes | A vehicle or appliance class. Never a registration, a VIN or a serial number |

**Response 200**

```json
{
  "class": "HATCHBACK_PETROL",
  "version": "maint-kb-1.3.0",
  "service_interval": { "months": 12, "km": 10000 },
  "cost_ranges": [
    { "item": "PERIODIC_SERVICE", "low_minor": 350000, "high_minor": 700000, "currency": "INR" }
  ],
  "consumables": [ { "item": "AIR_FILTER", "interval_months": 12 } ]
}
```

| Field | Type | Meaning |
|---|---|---|
| `cost_ranges[]` | array | A **range**, never a point estimate. The engine quotes the range or declines (ADR-0052) |
| `service_interval` | object | The class default, used only until the user's own odometer trend exists (`UC-029-A1`) |

**Status codes** 200 · 304 · 400 · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — this knowledge ships inside `ai/` as checked
data, so its absence costs **freshness only**. Nothing in the vehicle or appliance screens
depends on the network.

### API-010 — Backup blob

`PUT /v1/backup/blob` · `GET /v1/backup/blob` · `DELETE /v1/backup/blob`

**The server is blind.** The body is ciphertext — AES-256-GCM under a key derived from
the user's passphrase by Argon2id. The manifest (schema version, created-at, device) is
*inside* the ciphertext; the server sees only a size and a version header.

**Request — `PUT`**

| Header | Required | Purpose |
|---|---|---|
| `Content-Type: application/octet-stream` | yes | Opaque bytes. No JSON wrapper, because a wrapper invites a field the server could read |
| `X-Blob-Version` | yes | Monotonic. A `PUT` with a stale version gets 409 `VERSION_CONFLICT` |
| `Idempotency-Key` | yes | A retried `PUT` must not create a second version |
| `Content-Length` | yes | Rejected over 50 MB with 413 before a byte is stored |

**Response 201**

```json
{ "version": 7, "size_bytes": 1048576, "stored_at": "2026-10-23T11:04:22Z" }
```

**Response — `GET`** the ciphertext, with `X-Blob-Version` and `Content-Length`. No
`Last-Modified`-based cache: the client either has the version or wants the bytes.

**Status codes** 200 · 201 · 204 (DELETE) · 401 · 404 (no blob for this device) · 409 ·
413 · 429 · 500.

**Error cases that matter**

| Case | Behaviour |
|---|---|
| 409 `VERSION_CONFLICT` | **Never** resolved by overwriting. The user is shown the conflict and chooses, because the loser of a silent overwrite is an entire profile |
| 404 on a fresh device | A *total* failure for that user — which is exactly why the local SAF backup is what shipped and why the restore drill is a release gate (`FR-088`, `DRL-001`) |
| 413 | The archive is over the cap; the client says which, rather than truncating |

**What the server cannot do, by construction.** It cannot read the archive, enumerate a
user's entities, restore on the user's behalf, or recover a lost passphrase. Those are
not policies; they follow from the key never leaving the device (`SEC-005`).

### API-011 — LLM relay

`POST /v1/llm/chat`

**Request** — the body is a **structured context pack**: rendered figures and labels,
never raw transactions (SRS §19).

```json
{
  "intent": "EXPLAIN_SAFE_TO_SPEND",
  "locale": "en-IN",
  "facts": [
    { "key": "safe_to_spend_today", "rendered": "₹1,240" },
    { "key": "month_remaining_days", "rendered": "9 days" }
  ],
  "question_class": "WHY_FIGURE"
}
```

| Field | Type | Meaning |
|---|---|---|
| `facts[].rendered` | string | **Already a string.** The relay never receives a number it could recompute, and never a merchant, payee or account name |
| `intent` / `question_class` | enum | Drawn from the tool registry, so the request shape is a closed set rather than free text |
| `locale` | BCP-47 | So the sentence comes back in the user's language (`FR-090`) |

**Response 200**

```json
{ "sentence_spans": ["Your safe-to-spend is ", "₹1,240", " with ", "9 days", " left this month."] }
```

Spans, not a sentence: the guardrail checks each figure span against the fact that
produced it, and a span it cannot match is refused before display (ADR-0048).

**Status codes** 200 · 400 · 401 · 429 · 502 · 500.

**Client behaviour on every failure** — the on-device model answers instead; if that is
unavailable too, the rendered figures are shown without prose (`UC-033-F2`). An answer is
never withheld because a sentence could not be written around it.

**Three rules survive whether or not this endpoint ever exists**, because they are
enforced on the device:

1. The model receives **words**, not rows (ADR-0053).
2. Every reply passes the guardrail before display (`FR-076`).
3. Using it at all requires an explicit, revocable consent that defaults off (`P-01`).

**Operational commitments if it is ever deployed** — no body logging, no conversation
retention, and an Indian region for data-residency expectations. These belong in this
document because they are part of the contract, not of the implementation.

### API-012 — Device registration

`POST /v1/device/register`

**Request**

```json
{ "public_key": "base64url…", "app_version": "1.0.0", "platform": "android" }
```

| Field | Type | Meaning |
|---|---|---|
| `public_key` | base64url | Generated on the device. **No email, no password, no recoverable identity** |
| `app_version` | semver | So a deprecated client can be told to upgrade (§4.5) |

**Response 201**

```json
{ "token": "eyJ…", "expires_at": "2027-10-23T00:00:00Z" }
```

**Status codes** 201 · 400 · 429 · 500. Never 401 — this is the one unauthenticated
operation, because it is what issues the credential.

**Client behaviour on every failure** — every other endpoint is optional, so a failed
registration costs exactly the optional features and nothing else. The app does not
block, warn repeatedly or retry aggressively on a path the user did not ask for.

**What losing the token costs.** A re-registration, and nothing else. There is no account
to recover because there is no account: the token identifies a device's right to read
public facts, not a person.

---

## 7. Specific error cases, operation by operation

§4.1 gives the envelope and the eight codes. This table gives the cases that are specific
to one operation — the ones a client author would otherwise have to guess.

| Operation | Case | Code | HTTP | What the client does |
|---|---|---|---|---|
| API-001 | More than 100 ids | `BAD_REQUEST` | 400 | A client bug; the batcher caps at 100 before sending |
| API-001 | A known id with no price for `as_of` | — | 200 | It arrives in `unavailable[]`, not as an error. Reported as missing coverage (ADR-0029) |
| API-001 | An id the proxy has never heard of | — | 200 | Also `unavailable[]`. An unknown key is not an error, because the client's key set may be newer than the proxy's |
| API-002 | A scheme code that is not a valid AMFI code | `BAD_REQUEST` | 400 | Validated client-side first; a 400 here means the validation drifted |
| API-002 | A NAV not yet published for today | — | 200 | The previous `nav_date` is returned and labelled. The client never shows today's date on yesterday's NAV |
| API-003 | The CPI series is empty because the publisher is late | — | 200 | An empty array is a valid answer. The screen says the series is unavailable, not that inflation is zero |
| API-004 | An unknown city id | `NOT_FOUND` | 404 | Fall back to the user's own last fuel entry (`UC-029-F1`) |
| API-005 | `days` above 1825 | `BAD_REQUEST` | 400 | The client caps it; a 400 means the cap drifted |
| API-005 | More than 10 ids | `BAD_REQUEST` | 400 | The series endpoint is deliberately narrower than API-001 |
| API-005 | The window was clipped to the cap | — | 200 | `truncated: true`. The backtest states the window it actually had |
| API-006 | An unsupported pair | — | 200 | Absent from `rates[]`; that balance stays unconverted and is excluded from the consolidated total |
| API-007 | A financial year the tables do not cover | `NOT_FOUND` | 404 | The engine states what it could not estimate (ADR-0072) — it does not reach for an adjacent year |
| API-008 | A region with no event set | — | 200 | An empty `events[]`. Seasonality falls back to the user's own history, which it prefers anyway (ADR-0044) |
| API-009 | An unknown vehicle or appliance class | `NOT_FOUND` | 404 | The generic interval is used and labelled generic (`UC-029-A1`, `UC-041-E1`) |
| API-010 `PUT` | A stale `X-Blob-Version` | `VERSION_CONFLICT` | 409 | **Never** overwritten. The conflict is shown to the user |
| API-010 `PUT` | Over 50 MB | `PAYLOAD_TOO_LARGE` | 413 | Reported with the size, before any byte is stored |
| API-010 `PUT` | The same `Idempotency-Key` retried | — | 200 | The existing version is returned. A retry must not create a second version |
| API-010 `GET` | No blob for this device | `NOT_FOUND` | 404 | On a fresh device this is a total failure for that user — which is why the local backup is what shipped (`FR-088`) |
| API-010 `DELETE` | Already deleted | — | 204 | Idempotent. A second delete is a success, not a 404 |
| API-011 | A fact value that is not already a string | `BAD_REQUEST` | 400 | A client bug, and a serious one: it means a raw number reached the relay (`P-03`) |
| API-011 | An intent outside the registry | `BAD_REQUEST` | 400 | The registry is the closed set; a free-text intent is unrepresentable |
| API-011 | The model returns a span the guardrail cannot match | — | 200 | The **client** refuses the sentence before display. The transport succeeded; the content did not (`FR-076`) |
| API-012 | A malformed public key | `BAD_REQUEST` | 400 | Regenerate the key pair once, then stop |
| API-012 | Registration rate-limited | `RATE_LIMITED` | 429 | Back off. Every other endpoint is optional, so there is nothing to block on |
| Any | A `*_minor` field arriving fractional | — | 200 | **Rejected by the client's deserialiser**, not rounded. A fractional paisa is a contract violation, and silently rounding one is how money bugs start (`MNY-001`) |
| Any | A fact with no `observed_on` or `published_on` | — | 200 | Rejected by the client. A dated fact is what makes an engine result reproducible (`AI-ARC-006`) |

**The two rows at the bottom are the important ones.** They are not HTTP failures: the
server answered, and the client refused the body. That is deliberate. The device is the
only place this contract can be enforced, because there is no server yet to enforce it at
the other end — so the client is written as though the proxy were hostile.

---

## 8. OpenAPI skeleton

Complete for all twelve operations, so the proxy could be built from this document alone.
`servers` is empty because no shipped build configures a host (ADR-0030); that is a fact
about the client, not a hole in the specification.

```yaml
openapi: 3.1.0
info:
  title: AI Personal CFO — public-facts proxy
  version: 1.0.0
  description: >
    Facts about the world that a phone cannot compute. Holds no user data.
    Every endpoint is optional to the client; the app is fully functional offline.
    No request carries an amount, a merchant, a transaction id or a precise location.
servers: []   # no host is configured in any shipped build — see ADR-0030
security:
  - deviceToken: []

components:
  securitySchemes:
    deviceToken:
      type: http
      scheme: bearer
      description: An anonymous device token from POST /v1/device/register.

  parameters:
    AsOf:
      name: as_of
      in: query
      required: false
      description: Defaults to the latest available close.
      schema: { type: string, format: date }

  schemas:
    Error:
      type: object
      required: [code, message, retryable]
      properties:
        code:
          type: string
          enum: [BAD_REQUEST, UNAUTHENTICATED, NOT_FOUND, RATE_LIMITED,
                 UPSTREAM_UNAVAILABLE, SERVER_ERROR, VERSION_CONFLICT, PAYLOAD_TOO_LARGE]
        message:   { type: string }
        retryable: { type: boolean }

    Price:                                 # API-001
      type: object
      required: [id, unit, price_minor, currency, observed_on]
      properties:
        id:          { type: string }
        unit:        { type: string, enum: [GRAM, UNIT, SHARE, INDEX_POINT] }
        price_minor: { type: integer, format: int64, description: Minor units. Never fractional. }
        currency:    { type: string, minLength: 3, maxLength: 3 }
        observed_on: { type: string, format: date }

    Nav:                                   # API-002
      type: object
      required: [scheme, nav_minor, currency, nav_date]
      properties:
        scheme:    { type: string }
        nav_minor: { type: integer, format: int64 }
        currency:  { type: string, minLength: 3, maxLength: 3 }
        nav_date:  { type: string, format: date }

    CpiPoint:                              # API-003
      type: object
      required: [period, index_points_bps, published_on]
      properties:
        period:           { type: string, pattern: '^\d{4}-\d{2}$' }
        index_points_bps: { type: integer }
        published_on:     { type: string, format: date }

    SavingsRate:                           # API-003
      type: object
      required: [instrument, effective_from]
      properties:
        instrument:     { type: string }
        rate_bps:       { type: integer }
        rate_bps_low:   { type: integer }
        rate_bps_high:  { type: integer }
        effective_from: { type: string, format: date }

    FuelPrice:                             # API-004
      type: object
      required: [fuel, price_minor, unit, observed_on]
      properties:
        fuel:        { type: string, enum: [PETROL, DIESEL, CNG] }
        price_minor: { type: integer, format: int64 }
        unit:        { type: string, enum: [LITRE, KG] }
        observed_on: { type: string, format: date }

    Candle:                                # API-005
      type: object
      required: [d, o, h, l, c]
      properties:
        d: { type: string, format: date }
        o: { type: integer, format: int64 }
        h: { type: integer, format: int64 }
        l: { type: integer, format: int64 }
        c: { type: integer, format: int64 }

    Series:                                # API-005
      type: object
      required: [id, unit, candles]
      properties:
        id:      { type: string }
        unit:    { type: string, enum: [GRAM, UNIT, SHARE, INDEX_POINT] }
        candles: { type: array, items: { $ref: '#/components/schemas/Candle' } }

    FxRate:                                # API-006
      type: object
      required: [pair, rate_bps, observed_on]
      properties:
        pair:        { type: string, pattern: '^[A-Z]{6}$' }
        rate_bps:    { type: integer, description: Integer basis points. MNY-002. }
        observed_on: { type: string, format: date }

    TaxSlab:                               # API-007
      type: object
      required: [rate_bps]
      properties:
        upto_minor: { type: integer, format: int64, description: Absent on the last band. }
        rate_bps:   { type: integer }

    TaxRegime:                             # API-007
      type: object
      required: [regime, slabs]
      properties:
        regime: { type: string, enum: [OLD, NEW] }
        slabs:  { type: array, items: { $ref: '#/components/schemas/TaxSlab' } }
        standard_deduction_minor: { type: integer, format: int64 }
        rebate:
          type: object
          properties:
            limit_minor: { type: integer, format: int64 }
            max_minor:   { type: integer, format: int64 }

    CapitalGainsRule:                      # API-007
      type: object
      required: [asset, horizon_months, short_rate_bps, long_rate_bps, rules_effective_from]
      properties:
        asset:                { type: string }
        horizon_months:       { type: integer }
        short_rate_bps:       { type: integer }
        long_rate_bps:        { type: integer }
        long_exemption_minor: { type: integer, format: int64 }
        rules_effective_from: { type: string, format: date }

    CalendarEvent:                         # API-008
      type: object
      required: [id, start, end, kind, spend_prior]
      properties:
        id:          { type: string }
        start:       { type: string, format: date }
        end:         { type: string, format: date }
        kind:        { type: string, enum: [FESTIVAL, SEASON, STATUTORY] }
        spend_prior: { type: string, enum: [HIGH, MEDIUM, LOW], description: 'A prior, never a figure.' }

    CostRange:                             # API-009
      type: object
      required: [item, low_minor, high_minor, currency]
      properties:
        item:       { type: string }
        low_minor:  { type: integer, format: int64 }
        high_minor: { type: integer, format: int64 }
        currency:   { type: string, minLength: 3, maxLength: 3 }

    BlobMeta:                              # API-010
      type: object
      required: [version, size_bytes, stored_at]
      properties:
        version:    { type: integer }
        size_bytes: { type: integer, format: int64 }
        stored_at:  { type: string, format: date-time }

    ContextFact:                           # API-011
      type: object
      required: [key, rendered]
      properties:
        key:      { type: string }
        rendered: { type: string, description: Already a string. The relay never receives a number. }

  responses:
    BadRequest:      { description: 400, content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } } }
    Unauthenticated: { description: 401, content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } } }
    NotFound:        { description: 404, content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } } }
    RateLimited:     { description: 429, content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } } }
    Upstream:        { description: 502, content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } } }
    ServerError:     { description: 500, content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } } }
    NotModified:     { description: '304 — ETag match; serve cache.' }

paths:
  /v1/market/prices:
    get:
      operationId: getPrices               # API-001 — the one operation shipped code calls
      summary: Batch quotes for public price keys.
      parameters:
        - { name: ids, in: query, required: true, schema: { type: string }, description: 'Comma-separated, max 100.' }
        - $ref: '#/components/parameters/AsOf'
      responses:
        '200':
          description: Quotes, plus the ids that had none.
          content:
            application/json:
              schema:
                type: object
                required: [as_of, prices]
                properties:
                  as_of:       { type: string, format: date }
                  prices:      { type: array, items: { $ref: '#/components/schemas/Price' } }
                  unavailable: { type: array, items: { type: string } }
        '304': { $ref: '#/components/responses/NotModified' }
        '400': { $ref: '#/components/responses/BadRequest' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }
        '500': { $ref: '#/components/responses/ServerError' }

  /v1/market/nav:
    get:
      operationId: getNavs                 # API-002
      summary: End-of-day mutual-fund NAVs. No intraday NAV exists.
      parameters:
        - name: schemes
          in: query
          required: true
          schema: { type: string }
          description: 'Comma-separated AMFI scheme codes, max 100.'
        - $ref: '#/components/parameters/AsOf'
      responses:
        '200':
          description: NAVs, plus the codes that had none.
          content:
            application/json:
              schema:
                type: object
                required: [as_of, navs]
                properties:
                  as_of:       { type: string, format: date }
                  navs:        { type: array, items: { $ref: '#/components/schemas/Nav' } }
                  unavailable: { type: array, items: { type: string } }
        '304': { $ref: '#/components/responses/NotModified' }
        '400': { $ref: '#/components/responses/BadRequest' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }

  /v1/market/macro:
    get:
      operationId: getMacro                # API-003
      summary: Repo rate, CPI series and small-savings ranges, each dated.
      responses:
        '200':
          description: Every value carries the date it was published.
          content:
            application/json:
              schema:
                type: object
                required: [repo_rate_bps, repo_published_on]
                properties:
                  repo_rate_bps:     { type: integer }
                  repo_published_on: { type: string, format: date }
                  cpi:               { type: array, items: { $ref: '#/components/schemas/CpiPoint' } }
                  savings_rates:     { type: array, items: { $ref: '#/components/schemas/SavingsRate' } }
        '304': { $ref: '#/components/responses/NotModified' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }

  /v1/market/fuel:
    get:
      operationId: getFuelPrices           # API-004
      summary: Petrol and diesel for a coarse city id. Coarse by privacy requirement.
      parameters:
        - { name: city, in: query, required: true, schema: { type: string } }
      responses:
        '200':
          description: Dated fuel prices for that city.
          content:
            application/json:
              schema:
                type: object
                required: [city, fuels]
                properties:
                  city:  { type: string }
                  fuels: { type: array, items: { $ref: '#/components/schemas/FuelPrice' } }
        '304': { $ref: '#/components/responses/NotModified' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '404': { $ref: '#/components/responses/NotFound' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }

  /v1/market/history:
    get:
      operationId: getPriceHistory         # API-005
      summary: Daily OHLC series for the signal engine and its backtests.
      parameters:
        - { name: ids,   in: query, required: true,  schema: { type: string }, description: 'Comma-separated, max 10.' }
        - { name: days,  in: query, required: false, schema: { type: integer, maximum: 1825, default: 365 } }
        - { name: since, in: query, required: false, schema: { type: string, format: date } }
      responses:
        '200':
          description: One series per id. Non-trading days are absent, never zero-filled.
          content:
            application/json:
              schema:
                type: object
                required: [series]
                properties:
                  series:    { type: array, items: { $ref: '#/components/schemas/Series' } }
                  truncated: { type: boolean }
        '304': { $ref: '#/components/responses/NotModified' }
        '400': { $ref: '#/components/responses/BadRequest' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }

  /v1/market/fx:
    get:
      operationId: getFxRates              # API-006
      summary: Daily reference rates, for display only.
      parameters:
        - { name: pairs, in: query, required: true, schema: { type: string }, description: 'Comma-separated, max 20.' }
      responses:
        '200':
          description: Dated reference rates. An unsupported pair is simply absent.
          content:
            application/json:
              schema:
                type: object
                required: [as_of, rates]
                properties:
                  as_of: { type: string, format: date }
                  rates: { type: array, items: { $ref: '#/components/schemas/FxRate' } }
        '304': { $ref: '#/components/responses/NotModified' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }

  /v1/knowledge/tax:
    get:
      operationId: getTaxKnowledge         # API-007
      summary: Versioned Indian tax tables. The version is cited in every engine result.
      parameters:
        - { name: fy, in: query, required: true, schema: { type: string, pattern: '^\d{4}-\d{2}$' } }
      responses:
        '200':
          description: Both regimes plus the capital-gains rules in force.
          content:
            application/json:
              schema:
                type: object
                required: [fy, version, effective_from, regimes]
                properties:
                  fy:             { type: string }
                  version:        { type: string }
                  effective_from: { type: string, format: date }
                  regimes:        { type: array, items: { $ref: '#/components/schemas/TaxRegime' } }
                  capital_gains:  { type: array, items: { $ref: '#/components/schemas/CapitalGainsRule' } }
        '304': { $ref: '#/components/responses/NotModified' }
        '400': { $ref: '#/components/responses/BadRequest' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '404': { $ref: '#/components/responses/NotFound' }
        '429': { $ref: '#/components/responses/RateLimited' }

  /v1/knowledge/calendar:
    get:
      operationId: getCalendar             # API-008
      summary: Festival and season events as shared priors, never as figures.
      parameters:
        - { name: year,   in: query, required: true,  schema: { type: integer } }
        - { name: region, in: query, required: false, schema: { type: string, default: IN } }
      responses:
        '200':
          description: An empty events array is a valid answer.
          content:
            application/json:
              schema:
                type: object
                required: [year, region, version, events]
                properties:
                  year:    { type: integer }
                  region:  { type: string }
                  version: { type: string }
                  events:  { type: array, items: { $ref: '#/components/schemas/CalendarEvent' } }
        '304': { $ref: '#/components/responses/NotModified' }
        '400': { $ref: '#/components/responses/BadRequest' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }

  /v1/knowledge/maintenance:
    get:
      operationId: getMaintenanceKnowledge # API-009
      summary: Service intervals and cost ranges by class. Ranges, never point estimates.
      parameters:
        - { name: class, in: query, required: true, schema: { type: string } }
      responses:
        '200':
          description: Intervals, cost ranges and consumables for that class.
          content:
            application/json:
              schema:
                type: object
                required: [class, version, service_interval]
                properties:
                  class:   { type: string }
                  version: { type: string }
                  service_interval:
                    type: object
                    properties:
                      months: { type: integer }
                      km:     { type: integer }
                  cost_ranges: { type: array, items: { $ref: '#/components/schemas/CostRange' } }
                  consumables:
                    type: array
                    items:
                      type: object
                      required: [item, interval_months]
                      properties:
                        item:            { type: string }
                        interval_months: { type: integer }
        '304': { $ref: '#/components/responses/NotModified' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '404': { $ref: '#/components/responses/NotFound' }
        '429': { $ref: '#/components/responses/RateLimited' }

  /v1/backup/blob:
    put:
      operationId: putBackupBlob           # API-010
      summary: Store an end-to-end-encrypted archive. The server cannot read it.
      parameters:
        - { name: X-Blob-Version,  in: header, required: true, schema: { type: integer } }
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string } }
      requestBody:
        required: true
        content:
          application/octet-stream:
            schema: { type: string, format: binary, maxLength: 52428800 }
      responses:
        '200':
          description: The same Idempotency-Key was already stored; the existing version is returned.
          content:
            application/json:
              schema: { $ref: '#/components/schemas/BlobMeta' }
        '201':
          description: Stored.
          content:
            application/json:
              schema: { $ref: '#/components/schemas/BlobMeta' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '409':
          description: 409 — a newer blob exists. Never resolved by overwriting.
          content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } }
        '413':
          description: 413 — over 50 MB.
          content: { application/json: { schema: { $ref: '#/components/schemas/Error' } } }
        '429': { $ref: '#/components/responses/RateLimited' }
    get:
      operationId: getBackupBlob           # API-010
      summary: Fetch the ciphertext. A 404 on a fresh device is a total loss for that user.
      responses:
        '200':
          description: The ciphertext, with X-Blob-Version.
          content:
            application/octet-stream:
              schema: { type: string, format: binary }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '404': { $ref: '#/components/responses/NotFound' }
        '429': { $ref: '#/components/responses/RateLimited' }
    delete:
      operationId: deleteBackupBlob        # API-010
      summary: Remove the stored archive. Idempotent.
      responses:
        '204': { description: 'Deleted, or already absent.' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }

  /v1/llm/chat:
    post:
      operationId: relayChat               # API-011
      summary: Turn rendered figures into a sentence. Receives words, never rows.
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [intent, locale, facts, question_class]
              properties:
                intent:         { type: string }
                locale:         { type: string }
                question_class: { type: string }
                facts:          { type: array, items: { $ref: '#/components/schemas/ContextFact' } }
      responses:
        '200':
          description: Spans, so the guardrail can check each figure against the fact behind it.
          content:
            application/json:
              schema:
                type: object
                required: [sentence_spans]
                properties:
                  sentence_spans: { type: array, items: { type: string } }
        '400': { $ref: '#/components/responses/BadRequest' }
        '401': { $ref: '#/components/responses/Unauthenticated' }
        '429': { $ref: '#/components/responses/RateLimited' }
        '502': { $ref: '#/components/responses/Upstream' }

  /v1/device/register:
    post:
      operationId: registerDevice          # API-012
      summary: Anonymous device registration. No email, no password, no recoverable identity.
      security: []                         # the one unauthenticated operation
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [public_key, app_version, platform]
              properties:
                public_key:  { type: string }
                app_version: { type: string }
                platform:    { type: string, enum: [android] }
      responses:
        '201':
          description: A bearer token for the public-facts endpoints.
          content:
            application/json:
              schema:
                type: object
                required: [token, expires_at]
                properties:
                  token:      { type: string }
                  expires_at: { type: string, format: date-time }
        '400': { $ref: '#/components/responses/BadRequest' }
        '429': { $ref: '#/components/responses/RateLimited' }
```

**What is deliberately absent from this document.** No pagination parameters beyond
API-005's window, because no endpoint returns an unbounded user-scoped collection — there
is no user-scoped collection to return. No search. No write operation except the opaque
backup blob and the registration. An endpoint that accepted a transaction would be a
different product.

---

## 9. What the app does instead, today

| Specified endpoint | What ships in its place |
|---|---|
| API-001, API-002, API-006 | `market_close` is read from cache; an unpriced holding is reported as missing coverage, never as ₹0 (ADR-0029) |
| API-003, API-007 | Tax and macro parameters are versioned rows in `ai/knowledge/`, and the engine names what it could not estimate (ADR-0072) |
| API-005 | No history, so the signal engine reports "not measurable yet" rather than an unbacked score (ADR-0055) |
| API-008, API-009 | The calendar and maintenance knowledge ship as checked data in `ai/`, guarded by drift tests |
| API-010 | Local backup to user-chosen storage through SAF, with the same Argon2id → AES-256-GCM envelope (ADR-0039) |
| API-011 | The on-device model, which is strictly better for `P-01` and shipped first (ADR-0079) |
| API-012 | Nothing to register with, so nothing registers |

**The design holds.** Every one of these substitutions is a *degradation the app was
built for*, not a workaround bolted on: the cache-with-staleness path, the
coverage-not-zero rule, and the on-device model are all first-class behaviours with their
own tests. The gap is real — but the architecture is not waiting on it.
