package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.DailyThreeStreakInfo
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataHonestyTest {

 @Test
 fun firstRunSeedIsHonestEmptyForJournalStreakAndCurrency() {
 val seed = SeedDataFactory.createInitialState()
 assertTrue(seed.jr.isEmpty())
 assertEquals(DailyThreeStreakInfo(), seed.dailyThreeStreak)
 assertEquals(0, seed.coins)
 assertEquals("", seed.dailyThreeStreak.lastCompletedDate)
 assertTrue(seed.learnedItems.orEmpty().isEmpty())
 assertTrue(seed.explorationItems.orEmpty().isEmpty())
 assertTrue(seed.bookResources.isEmpty())
 assertTrue(seed.videoResources.isEmpty())
 }
}
