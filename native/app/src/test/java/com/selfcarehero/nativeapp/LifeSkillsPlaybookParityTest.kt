package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the natively ported real-life playbook catalog (migrated from the old
 * web preview's `src/data/lifeSkillsPlaybook.ts`) so Prompt 2 preview removal
 * cannot silently drop any guide, category, step, script, or recall prompt.
 */
class LifeSkillsPlaybookParityTest {

    @Test
    fun playbookCategoriesMatchMigratedMetadata() {
        val categories = EnglishFlagshipCurriculumCatalog.PLAYBOOK_CATEGORIES
        assertEquals(8, categories.size)
        assertEquals(
            listOf(
                "communication", "focus", "money_admin", "energy_sleep",
                "home_errands", "emotional", "learning", "relationships"
            ),
            categories.map { it.id }
        )
        categories.forEach { category ->
            assertTrue("Category label required for ${category.id}", category.label.isNotBlank())
            assertTrue("Short label required for ${category.id}", category.shortLabel.isNotBlank())
            assertTrue("Category key required for ${category.id}", category.categoryKey.isNotBlank())
        }
    }

    @Test
    fun allSixteenMigratedPlaybooksArePresentWithCompleteContent() {
        val guides = EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES
        assertEquals(16, guides.size)
        assertEquals(16, guides.map { it.id }.distinct().size)
        val validCategoryIds = EnglishFlagshipCurriculumCatalog.PLAYBOOK_CATEGORIES.map { it.id }.toSet()
        val expectedIds = listOf(
            "pb-say-no-warmly", "pb-hard-conversation", "pb-unblock-procrastination",
            "pb-shutdown-ritual", "pb-weekly-money-calm", "pb-admin-batch",
            "pb-midday-energy-dip", "pb-evening-wind-down", "pb-10-min-room-reset",
            "pb-errand-packing", "pb-overwhelm-triage", "pb-self-compassion-after-slip",
            "pb-feynman-study-loop", "pb-meaningful-reading", "pb-warm-checkin",
            "pb-active-listening"
        )
        assertEquals(expectedIds, guides.map { it.id })

        guides.forEach { guide ->
            assertTrue("Title required for ${guide.id}", guide.title.isNotBlank())
            assertTrue("Known category required for ${guide.id}", guide.categoryId in validCategoryIds)
            assertTrue("Positive duration required for ${guide.id}", guide.durationMinutes > 0)
            assertTrue("Pillar required for ${guide.id}", guide.pillarId.isNotBlank())
            assertTrue("Block category required for ${guide.id}", guide.blockCategory.isNotBlank())
            assertTrue("When-to-use required for ${guide.id}", guide.whenToUse.isNotBlank())
            assertTrue("Steps required for ${guide.id}", guide.steps.isNotEmpty())
            assertTrue("Scripts required for ${guide.id}", guide.scripts.isNotEmpty())
            assertTrue("Recall prompt required for ${guide.id}", guide.recallPrompt.isNotBlank())
            assertTrue("Recall answer required for ${guide.id}", guide.recallAnswer.isNotBlank())
        }
    }

    @Test
    fun migratedBoardCategoriesAndScriptsRetainCanonicalContent() {
        val byId = EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES.associateBy { it.id }
        val sayNo = byId.getValue("pb-say-no-warmly")
        assertEquals("people", sayNo.pillarId)
        assertEquals("relationships", sayNo.blockCategory)
        assertEquals("5", sayNo.durationMinutes.toString())
        assertEquals(3, sayNo.steps.size)
        assertEquals(2, sayNo.scripts.size)
        assertEquals(
            "Thank you for thinking of me for this. My plate is full this week, so I won't be able to take it on.",
            sayNo.scripts.first().text
        )

        val feynman = byId.getValue("pb-feynman-study-loop")
        assertEquals("learn", feynman.pillarId)
        assertEquals("learning", feynman.blockCategory)
        assertEquals(20, feynman.durationMinutes)

        val listening = byId.getValue("pb-active-listening")
        assertEquals("Social Warmth & Care", listening.categoryLabel)
        assertEquals("10", listening.durationMinutes.toString())
    }
}
