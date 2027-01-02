package com.aicfo.domain.engines.chat

/**
 * The tool registry, as typed values the engine can read (issue 10.5; §19.2, §6, ADR-0017).
 *
 * Why:  `ai/skills/tool-registry.json` is the authoritative list of what chat may touch, and §19.2
 *       is explicit that tools are the **only** way chat reaches data. An engine in this project
 *       cannot read a file (ARC-002), so it reads this mirror — and `ChatRegistryDriftTest` fails
 *       the build the moment the two disagree, which is the only thing that makes a mirror safe.
 * What: the tools, the intents that route to them, the routing numbers, and the out-of-scope
 *       triggers.
 * Result: adding a tool or teaching the assistant a new phrase is an edit to the JSON and this
 *         mirror together — never a `when` buried in an engine.
 * Changelog: 2026-09-26 — Created for issue 10.5 from tool-registry.json v1.1.
 *
 * Input:  [version] — the registry revision this copy was taken from; [intents]; [routing];
 *         [outOfScope]; [calculators] — which words open which calculator (ADR-0099).
 * Output: an immutable value; [BUNDLED] is the one every caller should use.
 */
data class ToolRegistry(
    val version: String,
    val intents: List<IntentRoute>,
    val routing: RoutingSpec,
    val outOfScope: OutOfScopeSpec,
    val calculators: List<CalculatorRoute> = CalculatorRoute.BUNDLED,
) {
    companion object {
        /**
         * The bundled registry, mirroring `tool-registry.json` v1.5.
         * Result: the routes the app ships with. Input: none. Output: [ToolRegistry].
         */
        val BUNDLED =
            ToolRegistry(
                version = "1.5",
                intents =
                    listOf(
                        IntentRoute(
                            ChatIntent.SPEND,
                            listOf(ToolName.QUERY_SPEND),
                            listOf("spend", "spent", "spending", "money go", "where did", "outgoings"),
                            listOf(ChatIntent.BALANCE, ChatIntent.BUDGET),
                        ),
                        IntentRoute(
                            ChatIntent.BALANCE,
                            listOf(ToolName.GET_BALANCE),
                            listOf(
                                "balance",
                                "how much do i have",
                                "left",
                                "runway",
                                "liquid",
                                "can i spend",
                                "much can i spend",
                                "to spend",
                            ),
                            listOf(ChatIntent.SPEND, ChatIntent.FORECAST),
                        ),
                        IntentRoute(
                            ChatIntent.FORECAST,
                            listOf(ToolName.GET_FORECAST),
                            listOf("forecast", "next 90", "ninety days", "run out", "crunch", "shortfall"),
                            listOf(ChatIntent.BALANCE, ChatIntent.GOALS, ChatIntent.PAYDAY),
                        ),
                        IntentRoute(
                            ChatIntent.BUDGET,
                            listOf(ToolName.GET_BUDGET_STATUS),
                            listOf("budget", "over budget", "on track", "limit"),
                            listOf(ChatIntent.SPEND, ChatIntent.HEALTH),
                        ),
                        IntentRoute(
                            ChatIntent.GOALS,
                            listOf(ToolName.GET_GOALS),
                            listOf("goal", "goals", "saving for", "target", "when can i buy"),
                            listOf(ChatIntent.FORECAST, ChatIntent.AFFORD, ChatIntent.CALCULATE),
                            yieldsTo = listOf(ChatIntent.CALCULATE),
                        ),
                        IntentRoute(
                            ChatIntent.AFFORD,
                            listOf(ToolName.PURCHASE_CHECK),
                            listOf("afford", "should i buy", "can i buy", "worth it"),
                            listOf(ChatIntent.BUYLIST, ChatIntent.GOALS),
                            exclusive = true,
                        ),
                        IntentRoute(
                            ChatIntent.HEALTH,
                            listOf(ToolName.GET_HEALTH_SCORE),
                            listOf("health", "score", "how am i doing", "doing financially"),
                            listOf(ChatIntent.BUDGET, ChatIntent.FORECAST),
                        ),
                        IntentRoute(
                            ChatIntent.DEBT,
                            listOf(ToolName.SIMULATE),
                            listOf("prepay", "pay off", "payoff", "which debt", "loan first", "invest instead"),
                            listOf(ChatIntent.BALANCE, ChatIntent.HEALTH, ChatIntent.CALCULATE),
                        ),
                        IntentRoute(
                            ChatIntent.BUYLIST,
                            listOf(ToolName.REVIEW_BUYLIST),
                            listOf("buy list", "buylist", "wish", "wishlist", "wanted"),
                            listOf(ChatIntent.AFFORD, ChatIntent.SPEND),
                        ),
                        IntentRoute(
                            ChatIntent.VEHICLE,
                            listOf(ToolName.GET_VEHICLE_STATUS),
                            listOf("car", "bike", "scooter", "service due", "vehicle"),
                            listOf(ChatIntent.FORECAST, ChatIntent.SPEND),
                            yieldsTo = listOf(ChatIntent.CALCULATE),
                        ),
                        IntentRoute(
                            ChatIntent.EMERGENCY_FUND,
                            listOf(ToolName.GET_EMERGENCY_FUND),
                            listOf(
                                "emergency fund",
                                "emergency",
                                "rainy day",
                                "emergancy",
                                "months can i survive",
                                "survive without salary",
                                "survive without salery",
                            ),
                            listOf(ChatIntent.SUBSCRIPTIONS, ChatIntent.PAYDAY),
                            exclusive = true,
                            yieldsTo = listOf(ChatIntent.AFFORD, ChatIntent.DEBT),
                        ),
                        IntentRoute(
                            ChatIntent.SUBSCRIPTIONS,
                            listOf(ToolName.GET_SUBSCRIPTIONS),
                            listOf(
                                "subscription",
                                "subscriptions",
                                "recurring",
                                "my bills",
                                "monthly bills",
                                "recharg",
                                "subcription",
                            ),
                            listOf(ChatIntent.EMERGENCY_FUND, ChatIntent.BUDGET),
                            exclusive = true,
                            yieldsTo =
                                listOf(
                                    ChatIntent.AFFORD,
                                    ChatIntent.DEBT,
                                    ChatIntent.BUDGET,
                                    ChatIntent.CALCULATE,
                                ),
                            keeps = listOf("worth it"),
                        ),
                        IntentRoute(
                            ChatIntent.PAYDAY,
                            listOf(ToolName.GET_PAYDAY),
                            listOf(
                                "when is my salary",
                                "when does my salary",
                                "when will my salary",
                                "get salary",
                                "get my salary",
                                "salary date",
                                "salary day",
                                "salary come",
                                "salary credit",
                                "payday",
                                "get paid",
                                "salary will come",
                                "when is my salery",
                                "when will my salery",
                                "get salery",
                                "get my salery",
                                "salery date",
                                "salery day",
                                "salery come",
                                "salery will come",
                                "salery credit",
                            ),
                            listOf(ChatIntent.BALANCE, ChatIntent.FORECAST),
                            exclusive = true,
                            yieldsTo =
                                listOf(
                                    ChatIntent.AFFORD,
                                    ChatIntent.DEBT,
                                    ChatIntent.FORECAST,
                                    ChatIntent.CALCULATE,
                                ),
                        ),
                        IntentRoute(
                            ChatIntent.CALCULATE,
                            listOf(ToolName.CALCULATE),
                            listOf(
                                "bond",
                                "fixed deposit",
                                "recurring deposit",
                                "fd",
                                "sip",
                                "mutual fund",
                                "inflation",
                                "calculator",
                                "calculate the",
                                "calculate emi",
                                "calculate interest",
                                "compound",
                                "emi on",
                                "emi for",
                                "emi of",
                                "emi if",
                                "emi at",
                                "loan of",
                                "loan for",
                                "if i borrow",
                                "to borrow",
                                "if i invest",
                                "if i save",
                                "should i save",
                                "need to save",
                                "have to save",
                            ),
                            listOf(ChatIntent.GOALS, ChatIntent.AFFORD),
                            exclusive = true,
                            yieldsTo = listOf(ChatIntent.AFFORD, ChatIntent.DEBT, ChatIntent.EMERGENCY_FUND),
                        ),
                    ),
                routing = RoutingSpec(),
                outOfScope =
                    OutOfScopeSpec(
                        keywords =
                            listOf(
                                "stock tip", "should i buy reliance", "which stock", "file my taxes",
                                "tax filing", "itr", "legal advice", "sue", "lawyer", "crypto tip",
                                "guaranteed return", "insider",
                            ),
                        offerChips = listOf(ChatIntent.HEALTH, ChatIntent.AFFORD, ChatIntent.EMERGENCY_FUND),
                    ),
            )
    }
}

/**
 * One route: the words that pick an intent, the tools it needs, and what to offer next.
 * Input:  [intent]; [tools]; [keywords] — lower-case, matched as substrings of the question;
 *         [chips] — CHT-003's suggestions; [exclusive] — run only this intent's tools when it
 *         wins, so "can I afford a car?" is not failed by an empty vehicle list (ADR-0089), and none
 *         of them when it does not (ADR-0094); [yieldsTo] — it drops out when one of these was asked
 *         about too: "a phone without touching my emergency fund" is a purchase question; [keeps] —
 *         words that count for no other intent once this one matched, so "are my subscriptions worth
 *         it?" stays about the subscriptions.
 * Output: an immutable value.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-29 — [yieldsTo] and [keeps] (ADR-0094 review).
 */
data class IntentRoute(
    val intent: ChatIntent,
    val tools: List<ToolName>,
    val keywords: List<String>,
    val chips: List<ChatIntent>,
    val exclusive: Boolean = false,
    val yieldsTo: List<ChatIntent> = emptyList(),
    val keeps: List<String> = emptyList(),
) {
    init {
        require(keywords.isNotEmpty()) { "an intent with no keywords can never be matched" }
        require(tools.isNotEmpty()) { "an intent with no tools would answer from nothing (CHT-001)" }
    }
}

/**
 * The registry's `routing` block (CHT-ROUTE v1.0).
 * Input:  [minKeywordHits]; [maxToolsPerTurn] — one question cannot walk the whole registry;
 *         [maxChips]; [openingChips] — offered before the first question and when a question matched
 *         nothing. Output: an immutable value.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 *            2026-12-29 — [openingChips]: a first screen could not lead to any card with a control.
 */
data class RoutingSpec(
    val minKeywordHits: Int = 1,
    val maxToolsPerTurn: Int = 2,
    val maxChips: Int = 3,
    val openingChips: List<ChatIntent> =
        listOf(ChatIntent.BALANCE, ChatIntent.EMERGENCY_FUND, ChatIntent.SUBSCRIPTIONS),
)

/**
 * The registry's `out_of_scope` block (CHT-REFUSE v1.0).
 * Input:  [keywords]; [offerChips] — what to offer instead of the thing being refused.
 * Output: an immutable value.
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
data class OutOfScopeSpec(
    val keywords: List<String>,
    val offerChips: List<ChatIntent>,
)

/**
 * The registry's intents. A typed set, so a question routes to a known destination or to none —
 * never to a string nobody defined.
 * Changelog: 2026-09-26 — Created for issue 10.5 from tool-registry.json v1.1.
 */
enum class ChatIntent {
    /** Where the money went. */
    SPEND,

    /** What is there now. */
    BALANCE,

    /** What the next ninety days look like. */
    FORECAST,

    /** Whether the plan is holding. */
    BUDGET,

    /** What is being saved for. */
    GOALS,

    /** Whether a purchase is affordable. */
    AFFORD,

    /** The financial health score. */
    HEALTH,

    /** Prepay or invest, and which debt first. */
    DEBT,

    /** The buy list. */
    BUYLIST,

    /** A vehicle's upcoming costs. */
    VEHICLE,

    /** What a month of cover is, and how far along the fund is (ADR-0094). */
    EMERGENCY_FUND,

    /** What the recurring bills cost (ADR-0094). */
    SUBSCRIPTIONS,

    /** When the salary arrives (ADR-0094). */
    PAYDAY,

    /** A bond, a deposit, an SIP, an EMI, a savings goal or inflation, worked out (ADR-0099). */
    CALCULATE,
}

/**
 * Every tool the registry declares (§19.2). The engine may plan only these, and the executor may
 * run only these — which is what makes "tools are the only way chat touches data" checkable.
 * Changelog: 2026-09-26 — Created for issue 10.5 from tool-registry.json v1.1.
 */
enum class ToolName(
    /** The registry's own name for it, so the mirror and the file can be compared literally. */
    val registryName: String,
    /** Whether it reads or produces a draft the user must confirm — the registry's `access`. */
    val access: ToolAccess,
) {
    /** Aggregated spend for a period. */
    QUERY_SPEND("query_spend", ToolAccess.READ),

    /** Balances and liquid runway. */
    GET_BALANCE("get_balance", ToolAccess.READ),

    /** The cash-flow forecast and its crunch days. */
    GET_FORECAST("get_forecast", ToolAccess.READ),

    /** Budget status per category. */
    GET_BUDGET_STATUS("get_budget_status", ToolAccess.READ),

    /** Goals and what each needs. */
    GET_GOALS("get_goals", ToolAccess.READ),

    /** The Purchase Advisor's verdict. */
    PURCHASE_CHECK("purchase_check", ToolAccess.READ),

    /** The financial health score. */
    GET_HEALTH_SCORE("get_health_score", ToolAccess.READ),

    /** Why an insight fired. */
    EXPLAIN_INSIGHT("explain_insight", ToolAccess.READ),

    /** A what-if simulation. */
    SIMULATE("simulate", ToolAccess.READ),

    /** A transaction draft the user must confirm. */
    CREATE_TXN_DRAFT("create_txn_draft", ToolAccess.WRITE_DRAFT),

    /** Market status (§30). */
    MARKET_STATUS("market_status", ToolAccess.READ),

    /** Whether today scores as an opportunity (§30). */
    OPPORTUNITY_CHECK("opportunity_check", ToolAccess.READ),

    /** Adds a wish to the buy list — a draft, not a purchase. */
    ADD_TO_BUYLIST("add_to_buylist", ToolAccess.WRITE_DRAFT),

    /** The buy list with its interview state. */
    REVIEW_BUYLIST("review_buylist", ToolAccess.READ),

    /** When a vehicle is next due, and what it will cost (§12, AI-VEH — issue 10.5 added it). */
    GET_VEHICLE_STATUS("get_vehicle_status", ToolAccess.READ),

    /** FX conversion at cached reference rates. */
    CONVERT_CURRENCY("convert_currency", ToolAccess.READ),

    /** The emergency fund: a month of cover, the target and what is ready (§10.1, ADR-0094). */
    GET_EMERGENCY_FUND("get_emergency_fund", ToolAccess.READ),

    /** The confirmed recurring bills and what they cost (ADR-0094). */
    GET_SUBSCRIPTIONS("get_subscriptions", ToolAccess.READ),

    /** The next payday, when the user has said when it is (ADR-0094). */
    GET_PAYDAY("get_payday", ToolAccess.READ),

    /** One calculator, on the numbers in the question (ADR-0099). */
    CALCULATE("calculate", ToolAccess.READ),
}

/**
 * What a tool is allowed to do. There is no third value: **chat never writes directly** — the
 * registry's own write policy — and a draft is something the user confirms (P-07).
 * Changelog: 2026-09-26 — Created for issue 10.5.
 */
enum class ToolAccess {
    /** Reads and returns aggregates. */
    READ,

    /** Produces a draft or a list entry the user must confirm. */
    WRITE_DRAFT,
}
