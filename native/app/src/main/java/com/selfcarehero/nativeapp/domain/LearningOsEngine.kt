package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import java.time.Instant

// ============ LEARNING OS HIERARCHY & MASTERY ============

// 6-level mastery progression states
enum class MasteryState {
    NOT_STARTED(0, "Not started", "You haven't yet explored this concept"),
    DISCOVERED(1, "Discovered", "You have encountered the concept"),
    UNDERSTOOD(2, "Understood", "You can explain the basics"),
    PRACTISED(3, "Practised", "You have completed guided and independent practice"),
    APPLIED(4, "Applied", "You have used it in a real or realistic situation"),
    DEMONSTRATED(5, "Demonstrated", "Evidence shows you can perform it reliably"),
    MAINTAINED(6, "Maintained", "You retain and apply it over time")
    
    val level: Int
    val label: String
    val description: String
    
    init level: Int, label: String, description: String {
        this.level = level
        this.label = label
        this.description = description
    }
    
    fun nextState(): MasteryState {
        val next = (level + 1).coerceAtLeast(0).coerceAtMost(values.size - 1)
        return MasteryState.values()[next]
    }
    
    fun prevState(): MasteryState {
        val prev = (level - 1).coerceAtLeast(0).coerceAtMost(values.size - 1)
        return MasteryState.values()[prev]
    }
}

// ============ LEARNING LESSON STRUCTURE (14 components) ============

@Serializable
data class LearningLessonStructure(
    val lessonId: String = "",
    val title: String = "",
    val domain: String = DOMAIN_LEARNING,
    
    // Required structure components
    val whyThisMatters: String = "", // What problem does the concept help solve?
    val prerequisites: List<String> = emptyList(), // What should you understand first?
    val plainLanguageExplanation: String = "", // Accessible explanation
    val firstPrinciples: String = "", // Underlying mechanisms
    val diagramModelAnimation: String = "", // Diagram, model, animation or worked example
    val examples: List<String> = emptyList(), // Familiar and unfamiliar situations
    val counterexamples: List<String> = emptyList(), // Where concept does not apply
    val commonMisconceptions: List<String> = emptyList(), // What beginners often get wrong
    val guidedPractice: String = "", // Work through an example together
    val independentPractice: String = "", // Try without the explanation
    val application: String = "", // Use in realistic situation
    val recall: String = "", // Retrieve the idea later without looking
    val teachBack: String = "", // Explain it in your own words
    val masteryCheck: String = "" // Demonstrate the required understanding
)

// ============ CONCEPT WITH PREREQUISITE GRAPH ============

@Serializable
data class GrappledConcept(
    val conceptId: String = "",
    val title: String = "",
    val domain: String,
    val level: String = "foundational", // 'foundational' | 'intermediate' | 'advanced'
    val prerequisiteConceptIds: List<String> = emptyList(),
    val relatedConceptIds: List<String> = emptyList(),
    val estimatedLearningMinutes: Int = 30,
    val masteryState: MasteryState = MasteryState.NOT_STARTED,
    val lastInteracted: Long = 0L,
    val practiceCount: Int = 0,
    val recallSuccessCount: Int = 0,
    val failCount: Int = 0,
    val nextReviewDue: Long = 0L,
    val notes: String = "",
    val applicationRecords: List<String> = emptyList(), // Evidence of real-world application
    val aiGenerated: Boolean = false,
    val uncertaintyLevel: String = "low", // 'low' | 'medium' | 'high'
    val sourceReferences: List<String> = emptyList()
)

// ============ LEARNING OS ENGINE ============

object LearningOsEngine {
    
    // Advance mastery state after successful practice/assessment
    fun advanceMastery(currentState: MasteryState, advanced: Boolean = true): MasteryState {
        return if (advanced) currentState.nextState() else currentState
    }
    
    // Regress mastery state after failure or time gap
    fun regressMastery(currentState: MasteryState, regressDays: Long, lastInteracted: Long): MasteryState {
        val daysSinceLast = (Instant.now().toEpochMilli() - lastInteracted) / 1000 / 60 / 60
        if (regressDays > 0 && daysSinceLast > regressDays) {
            return currentState.prevState()
        }
        return currentState
    }
    
    // Check if a concept's prerequisites are all met at required mastery level
    fun arePrerequisitesMet(
        concept: GrappledConcept,
        prerequisiteMastery: Map<String, MasteryState>,
        requiredMasteryLevel: Int = 3
    ): Boolean {
        return concept.prerequisiteConceptIds.all { prereId ->
            val mastery = prerequisiteMastery[prereId]
            mastery != null && mastery.level >= requiredMasteryLevel
        }
    }
    
    // Get the learning path (ordered concepts) from foundational to advanced
    fun getLearningPath(conceptId: String, allConcepts: Map<String, GrappledConcept>): List<String> {
        val visited = mutableSetOf<String>()
        val path = mutableListOf<String>()
        
        fun visit(id: String) {
            if (id in visited || id == "") return
            visited.add(id)
            
            val concept = allConcepts[id]
            if (concept == null) return
            
            // Visit prerequisites first (foundation-first)
            for (prereId in concept.prerequisiteConceptIds) {
                visit(prereId)
            }
            path.add(id)
        }
        
        visit(conceptId)
        return path
    }
    
    // Get effective difficulty considering prerequisites and mastery
    fun getEffectiveDifficulty(concept: GrappledConcept, masteryMap: Map<String, Int>): String {
        val baseDifficulty = when (concept.level) {
            "foundational" -> "beginner"
            "intermediate" -> "intermediate"
            "advanced" -> "advanced"
            else -> "beginner"
        }
        
        // A prerequisite is met only when it exists in the mastery map at the required level
        // (Prereqs must reach Practised, level 3, to count as met)
        val prereqsMet = concept.prerequisiteConceptIds.all { prereId ->
            val level = masteryMap[prereId] ?: 0
            level >= 3
        }
        
        if (prereqsMet) return baseDifficulty
        
        // Prerequisites missing: effective difficulty rises one step
        return when (baseDifficulty) {
            "beginner" -> "intermediate"
            else -> "advanced"
        }
    }
    
    // Generate a structured lesson from a concept following the 14-component template
    fun generateLessonStructure(concept: GrappledConcept): LearningLessonStructure {
        return LearningLessonStructure(
            lessonId = concept.conceptId,
            title = concept.title,
            domain = concept.domain,
            whyThisMatters = "This concept helps you ${concept.title.toLowerCase().take(50)}...",
            prerequisites = concept.prerequisiteConceptIds.take(3).toList(),
            plainLanguageExplanation = concept.notes.isNotEmpty() 
                ? concept.notes.take(500) 
                : "Learn about ${concept.title.toLowerCase()}",
            firstPrinciples = concept.estimatedLearningMinutes > 60 
                ? "Underlying mechanisms involve multiple factors" 
                : "Basic mechanism of ${concept.title.toLowerCase()}",
            diagramModelAnimation = "Diagram illustrating ${concept.title.toLowerCase()}",
            examples = listOf("Example 1: ${concept.title.toLowerCase()} in daily life",
                              "Example 2: Applied situation"),
            counterexamples = if (concept.masteryState.level >= 3) 
                listOf("Situation where this doesn't apply") 
                else emptyList(),
            commonMisconceptions = listOf(
                "Common misconception about ${concept.title.toLowerCase()}"
            ),
            guidedPractice = "Work through a guided example together",
            independentPractice = "Try applying this concept independently",
            application = "Apply in a realistic situation",
            recall = "Recall the key ideas without looking",
            teachBack = "Explain this concept in your own words",
            masteryCheck = "Demonstrate required understanding"
        )
    }
    
    // Calculate progress percent for a pathway
    fun calculatePathwayProgress(conceptIds: List<GrappledConcept>): Int {
        if (conceptIds.isEmpty()) return 0
        val mastered = conceptIds.count { concept ->
            concept.masteryState.level >= 5 // Demonstrated or higher
        }
        return (mastered.toDouble() / conceptIds.size * 100).intValue()
    }
    
    // Get the short prerequisite chain for display
    fun getPrerequisiteChain(concept: GrappledConcept, allConcepts: Map<String, GrappledConcept>): List<String> {
        val chain = mutableListOf<String>()
        val visited = mutableSetOf<String>()
        var current = concept.conceptId
        
        while (current != null && current !in visited) {
            visited.add(current)
            chain.add(current)
            val c = allConcepts[current]
            if (c == null || c.prerequisiteConceptIds.isEmpty()) break
            current = c.prerequisiteConceptIds.firstOrNull()
        }
        
        return chain.reversed()
    }
}
