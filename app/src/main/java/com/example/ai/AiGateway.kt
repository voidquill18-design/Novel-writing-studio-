package com.example.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface AiGateway {
    val providerName: String
    val modelLabel: String
    fun streamResponse(request: AiRequest): Flow<String>
}

class FirebaseAiLogicProvider : AiGateway {
    override val providerName: String = "Firebase AI Logic"
    override val modelLabel: String = "gemini-4-carbon (Thinking: HIGH)"

    private fun buildModel(systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                // High thinking mode enabled for deep literary & continuity reasoning.
                // maxOutputTokens intentionally omitted as required.
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private val roleModels = mutableMapOf<AiRole, GenerativeModel>()

    private fun modelFor(role: AiRole): GenerativeModel = synchronized(roleModels) {
        roleModels.getOrPut(role) { buildModel(role.systemPrompt) }
    }

    override fun streamResponse(request: AiRequest): Flow<String> = flow {
        val model = modelFor(request.role)
        val composedPrompt = buildString {
            if (request.includeNovelTitle.isNotBlank()) {
                appendLine("Novel context label: ${request.includeNovelTitle}")
            }
            if (request.selectedExcerpt.isNotBlank()) {
                appendLine("--- Author-Selected Excerpt ---")
                appendLine(request.selectedExcerpt)
                appendLine("--- End Excerpt ---")
                appendLine()
            }
            append(request.prompt.trim())
        }
        model.generateContentStream(composedPrompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                emit(delta)
            }
        }
    }
}
