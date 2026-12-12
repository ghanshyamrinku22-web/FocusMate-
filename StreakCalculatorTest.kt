package com.focusmate.app

import com.focusmate.app.data.repository.FocusMateRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun calculatesConsecutiveDaysIncludingToday() {
        val today = LocalDate.of(2026, 12, 11)
        val activeDates = setOf("2026-12-11", "2026-12-10", "2026-12-09", "2026-12-07")

        val streak = FocusMateRepository.calculateCurrentStreak(activeDates, today)
        assertEquals(3, streak)
    }

    @Test
    fun keepsStreakAliveWhenYesterdayWasStudied() {
        val today = LocalDate.of(2026, 12, 11)
        val activeDates = setOf("2026-12-10", "2026-12-09")

        val streak = FocusMateRepository.calculateCurrentStreak(activeDates, today)
        assertEquals(2, streak)
    }

    @Test
    fun resetsStreakToZeroAfterMissedDay() {
        val today = LocalDate.of(2026, 12, 11)
        val activeDates = setOf("2026-12-09", "2026-12-08")

        val streak = FocusMateRepository.calculateCurrentStreak(activeDates, today)
        assertEquals(0, streak)
    }
}
