package app.pomipaw.teahouse

import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test fun expiredSessionKeepsDeadlineAndAwardsOnce() {
        val ready = Studio(focusMinutes = 1).toggle(0)
        val finished = ready.finish(120_000)
        assertEquals(ready.run!!.id, finished.brews.single().id)
        assertEquals(60_000L, finished.brews.single().ended)
        assertEquals(1, finished.leaves)
        assertEquals(finished, finished.finish(180_000))
    }

    @Test fun pausingAndResumingAdjustsDeadline() {
        val paused = Studio(focusMinutes = 1).toggle(0).toggle(10_000)
        assertEquals(50L, paused.timer(500_000))
        assertNull(paused.run!!.deadline)
        val resumed = paused.toggle(500_000)
        assertEquals(550_000L, resumed.run!!.deadline)
        assertEquals(50L, resumed.timer(500_000))
    }

    @Test fun finishingCountUpNeedsOneMinuteAndBreakHasNoReward() {
        val open = Studio(countUp = true).toggle(0)
        assertTrue(open.finish(59_999, manual = true).brews.isEmpty())
        assertEquals(1, open.finish(60_000, manual = true).brews.size)
        val rest = Studio(mode = SessionMode.Rest, breakMinutes = 1).toggle(0).finish(70_000)
        assertEquals(SessionMode.Focus, rest.mode)
        assertNull(rest.reward)
        assertEquals(0, rest.leaves)
    }
}
