package com.helikanon.adsmanager.appopen

import com.helikanon.adsmanager.appopen.AppOpenResumeRule.Start
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppOpenResumeRuleTest {

    private val rule = AppOpenResumeRule<Any>()
    private val main = Any()
    private val other = Any()
    private var predicateCalls = 0

    private fun start(target: Any? = main, coldStartSkip: Boolean = false, excluded: Boolean = false, away: Boolean = false) =
        rule.onStart(coldStartSkip, target, { excluded }, { predicateCalls++; away })

    @Test
    fun `shows once when the started activity resumes`() {
        assertEquals(Start.ARMED, start())
        assertTrue(rule.consume(main))
        assertFalse(rule.consume(main))
    }

    @Test
    fun `predicate runs once per return at start and never on resume`() {
        start()
        rule.consume(main)
        rule.consume(main)
        assertEquals(1, predicateCalls)
    }

    @Test
    fun `predicate true skips the show`() {
        assertEquals(Start.PREDICATE, start(away = true))
        assertFalse(rule.consume(main))
        assertEquals(1, predicateCalls)
    }

    @Test
    fun `earlier skips do not call the predicate`() {
        assertEquals(Start.COLD_START, start(coldStartSkip = true))
        assertEquals(Start.NO_ACTIVITY, start(target = null))
        assertEquals(Start.EXCLUDED, start(excluded = true))
        assertEquals(0, predicateCalls)
        assertFalse(rule.consume(main))
    }

    @Test
    fun `another activity resuming first drops the show`() {
        start()
        assertFalse(rule.consume(other))
        assertFalse(rule.consume(main))
    }

    @Test
    fun `process stop before resume cancels the show`() {
        start()
        rule.cancel()
        assertFalse(rule.consume(main))
    }

    @Test
    fun `a skipped start clears an earlier decision`() {
        start()
        assertEquals(Start.EXCLUDED, start(excluded = true))
        assertFalse(rule.consume(main))
    }

    @Test
    fun `no start means no show on resume`() {
        assertFalse(rule.consume(main))
    }
}
