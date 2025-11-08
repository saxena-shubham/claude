package com.accessibilityapp.datacapture.model

import kotlinx.serialization.Serializable

/**
 * Represents captured data from an app
 */
@Serializable
data class CapturedData(
    val id: String = generateId(),
    val timestamp: Long = System.currentTimeMillis(),
    val sourceApp: String,
    val dataType: DataType,
    val content: Map<String, String>,
    val metadata: Map<String, String> = emptyMap(),
    val confidence: Float = 1.0f // How confident we are in the capture (0.0 - 1.0)
) {
    companion object {
        private fun generateId(): String =
            "${System.currentTimeMillis()}-${(Math.random() * 10000).toInt()}"
    }
}

enum class DataType {
    POST,
    PRODUCT,
    COMMENT,
    PROFILE,
    STORY,
    AD,
    SEARCH_QUERY,
    INTERACTION,
    UNKNOWN
}
