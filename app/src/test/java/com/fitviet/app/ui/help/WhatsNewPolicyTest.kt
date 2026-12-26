package com.fitviet.app.ui.help

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** W3-E — who sees the one-time "Có gì mới" sheet. */
class WhatsNewPolicyTest {

    @Test
    fun `a fresh install never sees the sheet, it only records the release`() {
        assertEquals(WhatsNewDecision.MARK_SEEN, WhatsNewPolicy.decide(lastSeenRelease = null, latestRelease = 2, freshInstall = true))
    }

    @Test
    fun `an update from a build without the sheet shows it once`() {
        assertEquals(WhatsNewDecision.SHOW, WhatsNewPolicy.decide(lastSeenRelease = null, latestRelease = 2, freshInstall = false))
    }

    @Test
    fun `a newer release than the one seen shows it`() {
        assertEquals(WhatsNewDecision.SHOW, WhatsNewPolicy.decide(lastSeenRelease = 1, latestRelease = 2, freshInstall = false))
        // Even if the install was fresh at the time, a later release is news.
        assertEquals(WhatsNewDecision.SHOW, WhatsNewPolicy.decide(lastSeenRelease = 2, latestRelease = 3, freshInstall = true))
    }

    @Test
    fun `the same release is never shown twice`() {
        assertEquals(WhatsNewDecision.NONE, WhatsNewPolicy.decide(lastSeenRelease = 2, latestRelease = 2, freshInstall = false))
    }

    @Test
    fun `a downgrade shows nothing`() {
        assertEquals(WhatsNewDecision.NONE, WhatsNewPolicy.decide(lastSeenRelease = 3, latestRelease = 2, freshInstall = false))
    }

    @Test
    fun `no usable changelog shows nothing`() {
        assertEquals(WhatsNewDecision.NONE, WhatsNewPolicy.decide(lastSeenRelease = null, latestRelease = null, freshInstall = false))
        assertEquals(WhatsNewDecision.NONE, WhatsNewPolicy.decide(lastSeenRelease = null, latestRelease = 0, freshInstall = false))
    }

    @Test
    fun `a full sequence install, open, update, open, open`() {
        var seen: Int? = null
        fun open(latest: Int, fresh: Boolean): Boolean {
            val d = WhatsNewPolicy.decide(seen, latest, fresh)
            if (d != WhatsNewDecision.NONE) seen = latest
            return d == WhatsNewDecision.SHOW
        }
        assertFalse("fresh install, first Home", open(latest = 2, fresh = true))
        assertFalse("same build, next Home", open(latest = 2, fresh = true))
        assertTrue("update with release 3", open(latest = 3, fresh = false))
        assertFalse("after it was shown", open(latest = 3, fresh = false))
        assertFalse("patch update, no new release", open(latest = 3, fresh = false))
    }

    @Test
    fun `fresh install means never updated`() {
        assertTrue(WhatsNewPolicy.isFreshInstall(1_000L, 1_000L))
        assertFalse(WhatsNewPolicy.isFreshInstall(1_000L, 2_000L))
    }

    @Test
    fun `the sheet lists at most three highlights`() {
        assertEquals(3, WhatsNewPolicy.MAX_HIGHLIGHTS)
    }
}
