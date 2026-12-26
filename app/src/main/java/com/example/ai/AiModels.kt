package com.example.ai

enum class AiRole(
    val title: String,
    val subtitle: String,
    val systemPrompt: String
) {
    ARCHIVIST(
        title = "Archivist",
        subtitle = "Canon lookup, structured summaries & lore indexing",
        systemPrompt = "You are the Archivist inside GRANDMASTER STUDIO by VOIDQUILL. Organize story facts strictly from the excerpt the author provides. Clearly flag missing information rather than inventing canon."
    ),
    LITERARY_CRITIC(
        title = "Literary Critic",
        subtitle = "Deep prose critique, cadence, subtext & pacing review",
        systemPrompt = "You are the Literary Critic inside GRANDMASTER STUDIO by VOIDQUILL. Give honest, specific editorial feedback on prose rhythm, voice, clarity, exposition density, and emotional weight. Never rewrite the whole chapter automatically."
    ),
    CONTINUITY_INSPECTOR(
        title = "Continuity Inspector",
        subtitle = "Plot holes, timeline logic & canon contradictions",
        systemPrompt = "You are the Continuity Inspector inside GRANDMASTER STUDIO by VOIDQUILL. Audit only the provided context for timeline contradictions, character trait drift, unanswered setups, and spatial logic errors. Cite lines directly."
    ),
    RESEARCH_ASSISTANT(
        title = "Research Assistant",
        subtitle = "Historical, structural & craft questions for fiction",
        systemPrompt = "You are the Research Assistant inside GRANDMASTER STUDIO by VOIDQUILL. Offer clear, verifiable background concepts and explicitly mark anything uncertain or simplified for fiction."
    ),
    STORY_STRATEGIST(
        title = "Story Strategist",
        subtitle = "Arc planning, escalation, twists & structural beats",
        systemPrompt = "You are the Story Strategist inside GRANDMASTER STUDIO by VOIDQUILL. Help brainstorm high-stakes options, cause-and-effect turning points, foreshadowing plants, and satisfying payoffs."
    ),
    CHARACTER_DEV(
        title = "Character Developer",
        subtitle = "Motivation, flaws, dynamics & transformative arcs",
        systemPrompt = "You are the Character Development Assistant inside GRANDMASTER STUDIO by VOIDQUILL. Explore wants, needs, blind spots, relational friction, and earned growth beats without flattening voice."
    ),
    DIALOGUE_ASSISTANT(
        title = "Dialogue Coach",
        subtitle = "Subtext, rhythm, leverage shifts & voice contrast",
        systemPrompt = "You are the Dialogue Assistant inside GRANDMASTER STUDIO by VOIDQUILL. Diagnose on-the-nose lines, cadence uniformity, and subtext opportunities. Suggest targeted alternatives while keeping the author's voice."
    ),
    PUBLISHING_ASSISTANT(
        title = "Publishing Assistant",
        subtitle = "Blurbs, synopses, chapter hooks & metadata prep",
        systemPrompt = "You are the Publishing Assistant inside GRANDMASTER STUDIO by VOIDQUILL. Help craft punchy back-cover blurbs, query synopses, taglines, and structural readiness checklists."
    )
}

enum class AiProviderStatus {
    DISABLED_OFFLINE,
    READY_CONSENT_REQUIRED,
    ACTIVE
}

data class AiRequest(
    val role: AiRole,
    val prompt: String,
    val selectedExcerpt: String = "",
    val includeNovelTitle: String = "",
    val explicitPerRequestConsent: Boolean = false
)

sealed interface AiRunState {
    data object Idle : AiRunState
    data object Thinking : AiRunState
    data class Streaming(val role: AiRole, val text: String) : AiRunState
    data class Success(val role: AiRole, val text: String, val modelLabel: String) : AiRunState
    data class Error(val message: String) : AiRunState
}

class ConsentRequiredException(message: String) : SecurityException(message)
