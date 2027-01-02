package com.aicfo.feature.chat

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.aicfo.core.designsystem.theme.CfoTheme
import com.aicfo.core.model.CalculatorKind
import com.aicfo.core.model.EmergencyCoverChoice
import com.aicfo.core.model.EngineProvenance
import com.aicfo.core.model.Payday
import com.aicfo.data.repository.ChatCard
import com.aicfo.data.repository.ChatTurn
import com.aicfo.domain.engines.chat.ChatReply
import com.aicfo.domain.engines.chat.RefusalReason
import com.aicfo.domain.engines.chat.ReplyAuthor
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot tests for §19's assistant — light, dark and 200% font (ADR-0082; §21.5).
 *
 * Why:  this is the one screen where the app speaks in sentences, and the thing that makes it
 *       trustworthy is **visible** rather than structural: the rules behind an answer are printed
 *       under it (P-02), and a refusal has to read as a refusal rather than as a polite shrug
 *       (AI-ARC-004). Both are claims about what reaches the eye, so both belong in a render — and
 *       with no emulator here this is the only place anyone sees the assistant at all.
 * What: an answered turn with its citation, a refusal, and the opening screen with its chips.
 * Result: a visual diff fails the build when the turn's layout, the citation line or the refusal's
 *         treatment change unintentionally, and `docs/screens/SCREENS.md` has a current picture.
 * Changelog: 2026-10-17 — Created for ADR-0082 (every screen gets a render).
 *            2026-12-27 — A question that got no answer.
 *
 * The fixtures are `ChatScreenTest`'s, so both tests look at the same screen.
 */
class ChatScreenshotTest {
    @get:Rule
    val paparazzi: Paparazzi =
        Paparazzi(
            deviceConfig = DeviceConfig.PIXEL_5,
            // Pinned: the renderer's platform version decides the pixels (ADR-0066 §3).
            theme = "android:Theme.Material.Light.NoActionBar",
        )

    /** Input: one answered question. Output: records/verifies the baseline. */
    @Test
    fun answered_light() {
        paparazzi.snapshot { Screen(answered(), darkTheme = false) }
    }

    /** Input: the same answer in dark mode. Output: proves the turn and its citation stay legible. */
    @Test
    fun answered_dark() {
        paparazzi.snapshot { Screen(answered(), darkTheme = true) }
    }

    /**
     * Input:  the same answer at a 2x font scale.
     * Output: the accessibility case. An answer is a paragraph with a figure in it and a citation
     *         line beneath, which is the shape that pushes the composer off the screen first.
     */
    @Test
    fun answered_largeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(fontScale = LARGE_FONT_SCALE))
        paparazzi.snapshot { Screen(answered(), darkTheme = false) }
    }

    /**
     * Input:  a question the assistant will not answer from the data it has.
     * Output: the render that matters for P-03 and AI-ARC-004 — a blocked reply must say what
     *         happened rather than inventing a figure, and must still offer a way forward.
     */
    @Test
    fun refused_light() {
        paparazzi.snapshot {
            Screen(
                ChatUiState(turns = listOf(turn(text = "", refusal = RefusalReason.NO_DATA))),
                darkTheme = false,
            )
        }
    }

    /**
     * Input:  the screen before anything is asked.
     * Output: the opening chips, which are how a user learns what this assistant can be asked —
     *         an empty composer with no prompts is a screen nobody types into.
     */
    @Test
    fun opening_light() {
        paparazzi.snapshot { Screen(ChatUiState(), darkTheme = false) }
    }

    /**
     * Input:  an earlier answer, then a question that failed outright.
     * Output: the failure sits where the answer would be, in the assistant's own bubble.
     */
    @Test
    fun askFailed_light() {
        paparazzi.snapshot { Screen(answered().copy(hasAskFailed = true, errorCode = "storage"), darkTheme = false) }
    }

    /** Input: an answer with the emergency-fund card, light. Output: switches, sliders and the target. */
    @Test
    fun fundCard_light() = cards(darkTheme = false, ChatCardFixtures.fund(EmergencyCoverChoice(wants = true)))

    /** Input: the same card in dark mode. Output: proves the sliders and switches are themed. */
    @Test
    fun fundCard_dark() = cards(darkTheme = true, ChatCardFixtures.fund(EmergencyCoverChoice(wants = true)))

    /** Input: the same card at 200% font. Output: every amount drops under its label rather than off the edge. */
    @Test
    fun fundCard_largeFont() = cards(darkTheme = false, ChatCardFixtures.fund(), fontScale = LARGE_FONT_SCALE)

    /** Input: the bills, purchase and payday cards. Output: records/verifies the baseline. */
    @Test
    fun decisionCards_light() =
        cards(
            darkTheme = false,
            ChatCardFixtures.bills(stopped = setOf("Claude")),
            ChatCardFixtures.purchase(left = -8_400_00L),
            ChatCardFixtures.payday(Payday.LastWorkingDay),
        )

    /** Input: the two read-only breakdowns. Output: records/verifies the baseline. */
    @Test
    fun breakdownCards_light() = cards(darkTheme = false, ChatCardFixtures.safeToSpend(), ChatCardFixtures.budgets())

    /** Input: a bond's calculator, light. Output: the headline, the bar, the amount and the sliders. */
    @Test
    fun calculatorCard_light() = cards(darkTheme = false, ChatCardFixtures.bond())

    /** Input: a loan's calculator in dark mode. Output: proves its field and bar are themed. */
    @Test
    fun calculatorCard_dark() = cards(darkTheme = true, ChatCardFixtures.calculator(CalculatorKind.LOAN_EMI))

    /** Input: a goal's calculator at 200% font. Output: no label or amount runs off the edge. */
    @Test
    fun calculatorCard_largeFont() =
        cards(darkTheme = false, ChatCardFixtures.calculator(CalculatorKind.SAVINGS_GOAL), fontScale = LARGE_FONT_SCALE)

    /** Result: one answer with [cards] under it, on a page tall enough to show them. Input: [darkTheme]; [cards]. */
    private fun cards(
        darkTheme: Boolean,
        vararg cards: ChatCard,
        fontScale: Float = 1f,
    ) {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = TALL_SCREEN, fontScale = fontScale),
        )
        val extras = TurnExtras(cards.map { LiveCard(it) }, ChatLink.EMERGENCY_FUND)
        paparazzi.snapshot { Screen(answered().copy(extras = mapOf("chat:1" to extras)), darkTheme) }
    }

    /** Result: a state holding one answered turn. Output: [ChatUiState]. */
    private fun answered(): ChatUiState =
        ChatUiState(turns = listOf(turn(text = "You have ₹9,823.00 safe to spend this month.")))

    /**
     * One question and its reply.
     * Why:    the citation list is populated for an answer and empty for a refusal, exactly as the
     *         engine leaves it — the screen's job is to print what it was given, and a fixture that
     *         cited a rule on a refusal would be a picture of a screen the app never draws.
     * Result: the turn. Input: [text]; [refusal]. Output: [ChatTurn].
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    private fun turn(
        text: String = "",
        refusal: RefusalReason? = null,
    ) = ChatTurn(
        id = "chat:1",
        question = "how much can I spend this month?",
        reply =
            ChatReply(
                text = text,
                figures = emptyList(),
                chips = emptyList(),
                citations = if (refusal == null) listOf("RULE-STS") else emptyList(),
                refusal = refusal,
                verified = emptyList(),
                provenance =
                    EngineProvenance(
                        engineId = "AI-CHAT",
                        engineVersion = "1.0",
                        computedAtUtcMillis = NOW,
                        inputWindow = "model=template, tools=1",
                    ),
            ),
        askedAtUtcMillis = NOW,
        wordedBy = ReplyAuthor.TEMPLATE,
    )

    /**
     * The screen under one theme.
     * Why:    no wrapper and no padding — `ChatContent` scrolls and pads itself (ADR-0066 §3).
     * Result: the composition. Input: [uiState]; [darkTheme]. Output: none.
     * Changelog: 2026-10-17 — Created for ADR-0082.
     */
    @Composable
    private fun Screen(
        uiState: ChatUiState,
        darkTheme: Boolean,
    ) {
        CfoTheme(darkTheme = darkTheme) {
            Surface {
                ChatContent(uiState = uiState, onEvent = {}, onDone = {})
            }
        }
    }

    private companion object {
        /** 200%, the large-font case §21.5 asks for. */
        const val LARGE_FONT_SCALE = 2.0f

        /** Tall enough for a whole card under an answer. */
        const val TALL_SCREEN = 4_600

        /** A fixed instant, so the turn's timestamp is reproducible (TIM-001). */
        const val NOW = 1_790_000_000_000L
    }
}
