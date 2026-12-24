package org.openinterlinear.bible.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanDatesTest {
    private val now = LocalDate.of(2026, 12, 24)
    private val plan = ReadingPlan.GOSPELS

    @Test
    fun `going on from the first unread day makes it today's`() {
        val behind = PlanState(planId = plan.id, start = now.minusDays(9), done = setOf(1, 2, 3))
        assertEquals(10, behind.today(now))
        assertEquals(6, behind.behind(plan, now))
        val day = behind.firstUnread(plan)!!
        assertEquals(4, day)
        val moved = behind.copy(start = startFor(day, now))
        assertEquals(4, moved.today(now))
        assertEquals(0, moved.behind(plan, now))
        assertEquals(setOf(1, 2, 3), moved.done)
    }

    @Test
    fun `it also works after the plan's last date, and a finished plan has nothing to move`() {
        val late = PlanState(planId = plan.id, start = now.minusDays(80), done = (1..plan.days).toSet() - 30)
        assertEquals(30, late.firstUnread(plan))
        assertEquals(30, late.copy(start = startFor(30, now)).today(now))
        assertNull(late.copy(done = (1..plan.days).toSet()).firstUnread(plan))
    }
}
