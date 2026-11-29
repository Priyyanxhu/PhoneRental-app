package com.phonerental.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

    @Test
    fun `monthsBetween computes elapsed 30-day months`() {
        assertEquals(0, DateUtils.monthsBetween("2026-06-01", "2026-06-15"))
        assertEquals(6, DateUtils.monthsBetween("2026-01-01", "2026-07-05"))
        assertEquals(9, DateUtils.monthsBetween("2026-01-01", "2026-10-05"))
    }

    @Test
    fun `previewMonthlyRent applies 30 percent discount only after 8 months`() {
        val recentDate = DateUtils.addMonths(DateUtils.todayApi(), -3)
        val (recentRent, recentDiscount) = DateUtils.previewMonthlyRent(recentDate, 2000.0)
        assertFalse(recentDiscount)
        assertEquals(2000.0, recentRent, 0.01)

        val oldDate = DateUtils.addMonths(DateUtils.todayApi(), -10)
        val (oldRent, oldDiscount) = DateUtils.previewMonthlyRent(oldDate, 2000.0)
        assertTrue(oldDiscount)
        assertEquals(1400.0, oldRent, 0.01)
    }

    @Test
    fun `addMonths adds exact calendar months`() {
        assertEquals("2026-11-15", DateUtils.addMonths("2026-06-15", 5))
    }

    @Test
    fun `jsonLogger runs cleanly without Android Log implementation`() {
        JsonLogger.i("UnitTest", "Structured log check", "status" to "ok", "count" to 1)
    }
}
