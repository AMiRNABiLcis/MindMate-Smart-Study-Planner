package com.example.mindmate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FocusLogicTest {

    @Test
    fun formatTime_zeroAndNegative_returnsZeroClock() {
        assertEquals("00:00", formatTime(0L))
        assertEquals("00:00", formatTime(-500L))
    }

    @Test
    fun formatTime_roundsUpPartialSeconds() {
        assertEquals("00:01", formatTime(1L))
        assertEquals("00:01", formatTime(999L))
        assertEquals("00:01", formatTime(1_000L))
        assertEquals("00:02", formatTime(1_001L))
        assertEquals("01:00", formatTime(59_001L))
        assertEquals("25:00", formatTime(TimerMode.FOCUS.durationMs))
    }

    @Test
    fun progressPermille_handlesZeroAndInvalidTotal() {
        assertEquals(0, progressPermille(1_000L, 0L))
        assertEquals(0, progressPermille(1_000L, -100L))
        assertEquals(0, progressPermille(0L, 1_000L))
    }

    @Test
    fun progressPermille_computesAndClampsValues() {
        assertEquals(1000, progressPermille(1_000L, 1_000L))
        assertEquals(500, progressPermille(500L, 1_000L))
        assertEquals(250, progressPermille(250L, 1_000L))
        assertEquals(1000, progressPermille(1_500L, 1_000L))
        assertEquals(0, progressPermille(-200L, 1_000L))
    }

    @Test
    fun nextMode_returnsLongBreakEveryFourthFocus() {
        assertEquals(TimerMode.SHORT_BREAK, nextMode(TimerMode.FOCUS, 0))
        assertEquals(TimerMode.SHORT_BREAK, nextMode(TimerMode.FOCUS, 1))
        assertEquals(TimerMode.SHORT_BREAK, nextMode(TimerMode.FOCUS, 2))
        assertEquals(TimerMode.SHORT_BREAK, nextMode(TimerMode.FOCUS, 3))
        assertEquals(TimerMode.LONG_BREAK, nextMode(TimerMode.FOCUS, 4))
        assertEquals(TimerMode.SHORT_BREAK, nextMode(TimerMode.FOCUS, 5))
        assertEquals(TimerMode.LONG_BREAK, nextMode(TimerMode.FOCUS, 8))
    }

    @Test
    fun nextMode_returnsFocusAfterAnyBreak() {
        assertEquals(TimerMode.FOCUS, nextMode(TimerMode.SHORT_BREAK, 1))
        assertEquals(TimerMode.FOCUS, nextMode(TimerMode.LONG_BREAK, 4))
    }

    @Test
    fun startOfDay_returnsMidnightOfSameCalendarDay() {
        val sample = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 14, 15, 42, 33)
            set(Calendar.MILLISECOND, 789)
        }.timeInMillis

        val dayStart = startOfDay(sample)
        val cal = Calendar.getInstance().apply { timeInMillis = dayStart }

        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.MAY, cal.get(Calendar.MONTH))
        assertEquals(14, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
        assertTrue(dayStart <= sample)
        assertTrue(sample - dayStart < 24 * 60 * 60 * 1000L)
    }
}
