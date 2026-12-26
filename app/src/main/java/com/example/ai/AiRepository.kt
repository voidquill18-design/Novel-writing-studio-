package com.example.ai

import com.example.data.prefs.StudioPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class AiRepository(
    private val preferences: StudioPreferences,
    private val gateway: AiGateway
) {
    val providerName: String get() = gateway.providerName
    val modelLabel: String get() = gateway.modelLabel

    val cloudAiEnabled: Flow<Boolean> = preferences.settings.map { it.cloudAiEnabled }

    val providerStatus: Flow<AiProviderStatus> = preferences.settings.map { s ->
        if (s.cloudAiEnabled) AiProviderStatus.READY_CONSENT_REQUIRED else AiProviderStatus.DISABLED_OFFLINE
    }

    suspend fun setCloudAiEnabled(enabled: Boolean) {
        preferences.setCloudAiEnabled(enabled)
    }

    /**
     * Enforces zero-trust consent before dispatching any cloud inference request.
     * Manuscripts are never uploaded automatically or logged.
     */
    fun streamWithConsent(request: AiRequest): Flow<String> = flow {
        val enabled = preferences.settings.first().cloudAiEnabled
        if (!enabled) {
            throw ConsentRequiredException("Cloud AI is OFF. Enable optional Cloud AI in Privacy Settings to proceed.")
        }
        if (!request.explicitPerRequestConsent) {
            throw ConsentRequiredException("Explicit per-request transmission consent is required before sending text.")
        }
        if (request.prompt.isBlank()) {
            throw IllegalArgumentException("Enter a prompt or question for the assistant.")
        }
        if (request.selectedExcerpt.length > 24_000) {
            throw IllegalArgumentException("Selected excerpt exceeds single-request safety cap (24,000 chars). Select a shorter passage.")
        }
        gateway.streamResponse(request).collect { chunk ->
            emit(chunk)
        }
    }

    fun buildTransmissionPreview(request: AiRequest): String {
        val excerptChars = request.selectedExcerpt.length
        return buildString {
            appendLine("Assistant role: ${request.role.title}")
            appendLine("Provider: ${gateway.providerName} (${gateway.modelLabel})")
            appendLine("Prompt length: ${request.prompt.trim().length} characters")
            appendLine("Attached excerpt: ${if (excerptChars == 0) "None (0 chars)" else "$excerptChars characters (only what you selected)"}")
            append("Nothing else from your library or Story Vault will be transmitted.")
        }
    }
}
