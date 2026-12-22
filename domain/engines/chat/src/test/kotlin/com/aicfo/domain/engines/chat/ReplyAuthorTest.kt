package com.aicfo.domain.engines.chat

import org.junit.Assert.assertEquals
import org.junit.Test

/** Who wrote an answer, read back from its model id (ADR-0089; P-02). Changelog: 2026-12-22 — Created. */
class ReplyAuthorTest {
    @Test
    fun `each model id names its author`() {
        assertEquals(ReplyAuthor.TEMPLATE, ReplyAuthor.of("template"))
        assertEquals(ReplyAuthor.ON_DEVICE_MODEL, ReplyAuthor.of("on-device:qwen2.5-0.5b-instruct-q8"))
        assertEquals(ReplyAuthor.CLOUD_MODEL, ReplyAuthor.of("sarvam-105b-conversations"))
    }

    @Test
    fun `an unknown id is never claimed to be on the phone`() {
        assertEquals(ReplyAuthor.CLOUD_MODEL, ReplyAuthor.of("something-new"))
    }
}
