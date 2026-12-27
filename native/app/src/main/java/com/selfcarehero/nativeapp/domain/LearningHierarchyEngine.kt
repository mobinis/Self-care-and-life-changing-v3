package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

// ============ LEARNING HIERARCHY & PREREQUISITE ENGINE ============

@Serializable
data class LearningConcept(
    val id: String = "",
    val title: String = "",
    val domain: String = DOMAIN_LEARNING,
    val prerequisiteIds: List<String> = emptyList(),
    val relatedConceptIds: List<String> = emptyList(),
    val difficultyLevel: String = "beginner", // 'beginner' | 'intermediate' | 'advanced'
    val estimatedMinutes: Int = 30,
    val summary: String = "",
    val explanation: String = "",
    val firstPrinciples: String = "",
    val commonMisconceptions: List<String> = emptyList(),
    val sourceReferences: List<String> = emptyList(),
    val reliability: String = "unknown", // 'established' | 'hypothesis' | 'interpretation' | 'uncertain'
    val aiGenerated: Boolean = false,
    val uncertaintyNote: String = ""
)

@Serializable
data class LearningModule(
    val id: String = "",
    val title: String = "",
    val conceptIds: List<String> = emptyList(),
    val domain: String = DOMAIN_LEARNING,
    val orderIndex: Int = 0,
    val estimatedMinutes: Int = 60,
    val summary: String = "",
    val prerequisitesMet: Boolean = false
)

@Serializable
data class LearningLesson(
    val id: String = "",
    val title: String = "",
    val moduleId: String = "",
    val conceptId: String = "",
    val domain: String = DOMAIN_LEARNING,
    val lessonType: String = "explanation", // 'explanation' | 'practice' | 'assessment' | 'project' | 'recall'
    val prerequisites: List<String> = emptyList(),
    val estimatedMinutes: Int = 30,
    val structure: String = "standard", // 'standard' | 'socratic' | 'guided' | 'independent'
    val textExplanation: String = "",
    val firstPrinciples: String = "",
    val diagramDescription: String = "",
    val examples: List<String> = emptyList(),
    val counterexamples: List<String> = emptyList(),
    val commonMisconceptions: List<String> = emptyList(),
    val guidedPractice: String = "",
    val independentPractice: String = "",
    val application: String = "",
    val recallQuestions: List<String> = emptyList(),
    val teachBackPrompt: String = "",
    val masteryCheck: String = "",
    val aiGenerated: Boolean = false,
    val uncertaintyNote: String = ""
)

@Serializable
data class LearningPathway(
    val id: String = "",
    val title: String = "",
    val domain: String = DOMAIN_LEARNING,
    val conceptOrder: List<String> = emptyList(), // ordered concept IDs
    val prerequisitesByConcept: Map<String, List<String>> = emptyMap(),
    val estimatedTotalMinutes: Int = 0,
    val status: String = "not_started", // 'not_started' | 'in_progress' | 'completed' | 'paused'
    val progressPercent: Int = 0,
    val startedAt: Long = 0L,
    val completedAt: Long = 0L
)

@Serializable
data class LearningProgressByConcept(
    val conceptId: String = "",
    val masteryLevel: Int = 0, // 0=Not started, 1=Discovered, 2=Understood, 3=Practised, 4=Applied, 5=Demonstrated, 6=Maintained
    val lastInteracted: Long = 0L,
    val practiceCount: Int = 0,
    val recallSuccessCount: Int = 0,
    val failCount: Int = 0,
    val nextReviewDue: Long = 0L,
    val status: String = "not_started"
)

@Serializable
data class LearningPathwayProgress(
    val pathwayId: String = "",
    val progressPercent: Int = 0,
    val conceptsMastered: Int = 0,
    val conceptsTotal: Int = 0,
    val activeConceptId: String = "",
    val recentActivity: String = "",
    val streakDays: Int = 0,
    val lastActivity: Long = 0L
)

// ============ FOUNDATION-FIRST LEARNING ENGINE ============

object LearningFoundationEngine {
    // Returns foundational concepts needed for a target concept, respecting prerequisite chains
    fun findFoundationalChain(targetConceptId: String, allConcepts: Map<String, LearningConcept>): List<String> {
        val chain = mutableListOf<String>()
        val visited = mutableSetOf<String>()
        var current: String? = targetConceptId
        while (current != null && current !in visited) {
            visited.add(current)
            val concept = allConcepts[current]
            if (concept == null) break
            chain.add(current)
            if (concept.prerequisiteIds.isEmpty()) break
            // Take the first prerequisite as the main foundation
            current = concept.prerequisiteIds.firstOrNull()
        }
        
        return chain.reversed()
    }
    
    // Checks if all prerequisites for a concept are met based on mastery levels
    fun arePrerequisitesMet(conceptId: String, concept: LearningConcept, 
                           masteryMap: Map<String, Int>): Boolean {
        return concept.prerequisiteIds.all { prereId ->
            val level = masteryMap[prereId] ?: 0
            level >= 3 // Prerequisite must be at Practised level (3) or higher
        }
    }
    
    // Gets the effective difficulty considering prerequisite chain
    fun getEffectiveDifficulty(conceptId: String, allConcepts: Map<String, LearningConcept>, 
                              masteryMap: Map<String, Int>): String {
        val concept = allConcepts[conceptId]
        if (concept == null) return "beginner" // Unknown concept defaults to beginner
        val missingPrereqs = concept.prerequisiteIds.filter { prereId ->
            val level = masteryMap[prereId] ?: 0
            level < 3
        }
        
        if (missingPrereqs.isEmpty()) return concept.difficultyLevel
        
        // Prerequisites missing: effective difficulty rises one step
        return when (concept.difficultyLevel) {
            "beginner" -> "intermediate"
            else -> "advanced"
        }
    }
    
    // Gets the short-circuit prerequisite path: the minimum set of concepts needed
    fun getMinimumPrerequisitePath(targetConceptId: String, allConcepts: Map<String, LearningConcept>): List<String> {
        val visited = mutableSetOf<String>()
        val path = mutableListOf<String>()
        
        fun visit(conceptId: String) {
            if (conceptId in visited || conceptId == "") return
            visited.add(conceptId)
            
            val concept = allConcepts[conceptId]
            if (concept == null) return
            
            for (prereId in concept.prerequisiteIds) {
                visit(prereId)
            }
            path.add(conceptId)
        }
        
        visit(targetConceptId)
        return path
    }
    
    // Formats a human-readable prerequisite chain
    fun formatPrerequisiteChain(conceptId: String, allConcepts: Map<String, LearningConcept>): String {
        val chain = findFoundationalChain(conceptId, allConcepts)
        return if (chain.isEmpty()) "No prerequisites"
        else if (chain.size == 1) "Foundational: ${chain[0]}"
        else chain.joinToString(" → ")
    }
}
