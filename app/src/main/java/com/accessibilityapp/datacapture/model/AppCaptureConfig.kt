package com.accessibilityapp.datacapture.model

/**
 * Configuration for capturing data from a specific app
 */
data class AppCaptureConfig(
    val appPackage: String,
    val appName: String,
    val screens: Map<String, ScreenCaptureConfig>
)

/**
 * Configuration for capturing data from a specific screen
 */
data class ScreenCaptureConfig(
    val screenIdentifiers: List<ScreenIdentifier>,
    val dataType: DataType,
    val elements: Map<String, ElementLocator>,
    val captureRules: List<CaptureRule> = emptyList(),
    val debounceMs: Long = 1000 // Minimum time between captures
)

/**
 * Identifies a screen using multiple strategies
 */
data class ScreenIdentifier(
    val activityName: String? = null,
    val activityPattern: Regex? = null,
    val hasElement: ElementFinderStrategy? = null,
    val hasText: String? = null,
    val windowTitle: String? = null
)

/**
 * Rule for capturing data
 */
sealed class CaptureRule {
    data class RequireElement(val elementName: String) : CaptureRule()
    data class RequireMinElements(val count: Int) : CaptureRule()
    data class SkipIfPreviouslyCaptured(val lookbackMs: Long) : CaptureRule()
    data class OnlyIfChanged(val fields: List<String>) : CaptureRule()
}
