package com.accessibilityapp.datacapture.core

import android.view.accessibility.AccessibilityNodeInfo
import com.accessibilityapp.datacapture.model.*
import com.accessibilityapp.datacapture.util.NodeUtils
import timber.log.Timber

/**
 * Core engine for capturing data from accessibility nodes
 */
class CaptureEngine(
    private val elementFinder: RobustElementFinder = RobustElementFinder()
) {
    private val captureHistory = mutableMapOf<String, CaptureHistoryEntry>()

    /**
     * Captures data from the current screen
     */
    fun captureData(
        rootNode: AccessibilityNodeInfo?,
        config: ScreenCaptureConfig,
        appPackage: String
    ): CapturedData? {
        if (rootNode == null) {
            Timber.w("Root node is null, cannot capture")
            return null
        }

        try {
            // Check debounce
            val historyKey = "$appPackage:${config.dataType}"
            val lastCapture = captureHistory[historyKey]
            if (lastCapture != null &&
                System.currentTimeMillis() - lastCapture.timestamp < config.debounceMs
            ) {
                Timber.d("Skipping capture due to debounce")
                return null
            }

            // Extract data from configured elements
            val capturedFields = mutableMapOf<String, String>()
            var totalConfidence = 0f
            var fieldCount = 0

            for ((fieldName, locator) in config.elements) {
                val element = elementFinder.findElement(rootNode, locator)
                if (element != null) {
                    val text = NodeUtils.getTextSafe(element)
                    if (text.isNotEmpty()) {
                        capturedFields[fieldName] = text
                        totalConfidence += 1.0f
                        fieldCount++
                    }
                } else {
                    Timber.d("Could not find element for field: $fieldName")
                    // Partial confidence loss for missing fields
                    totalConfidence += 0.5f
                    fieldCount++
                }
            }

            // Check capture rules
            if (!checkCaptureRules(config.captureRules, capturedFields, historyKey)) {
                Timber.d("Capture rules not satisfied")
                return null
            }

            // Calculate confidence
            val confidence = if (fieldCount > 0) totalConfidence / fieldCount else 0f

            // Create captured data
            val capturedData = CapturedData(
                sourceApp = appPackage,
                dataType = config.dataType,
                content = capturedFields,
                confidence = confidence,
                metadata = extractMetadata(rootNode)
            )

            // Update history
            captureHistory[historyKey] = CaptureHistoryEntry(
                timestamp = System.currentTimeMillis(),
                data = capturedData
            )

            Timber.i("Successfully captured ${config.dataType} from $appPackage with confidence $confidence")
            return capturedData

        } catch (e: Exception) {
            Timber.e(e, "Error capturing data")
            return null
        }
    }

    /**
     * Captures multiple items from a list (e.g., feed posts, products)
     */
    fun captureList(
        rootNode: AccessibilityNodeInfo?,
        containerLocator: ElementLocator,
        itemConfig: ScreenCaptureConfig,
        appPackage: String
    ): List<CapturedData> {
        if (rootNode == null) return emptyList()

        try {
            val container = elementFinder.findElement(rootNode, containerLocator)
                ?: return emptyList()

            val items = mutableListOf<CapturedData>()

            for (i in 0 until container.childCount) {
                val itemNode = container.getChild(i) ?: continue

                val capturedData = captureData(itemNode, itemConfig, appPackage)
                if (capturedData != null) {
                    items.add(capturedData)
                }
            }

            Timber.i("Captured ${items.size} items from list")
            return items

        } catch (e: Exception) {
            Timber.e(e, "Error capturing list")
            return emptyList()
        }
    }

    private fun checkCaptureRules(
        rules: List<CaptureRule>,
        capturedFields: Map<String, String>,
        historyKey: String
    ): Boolean {
        for (rule in rules) {
            when (rule) {
                is CaptureRule.RequireElement -> {
                    if (!capturedFields.containsKey(rule.elementName)) {
                        return false
                    }
                }
                is CaptureRule.RequireMinElements -> {
                    if (capturedFields.size < rule.count) {
                        return false
                    }
                }
                is CaptureRule.SkipIfPreviouslyCaptured -> {
                    val lastCapture = captureHistory[historyKey]
                    if (lastCapture != null &&
                        System.currentTimeMillis() - lastCapture.timestamp < rule.lookbackMs
                    ) {
                        return false
                    }
                }
                is CaptureRule.OnlyIfChanged -> {
                    val lastCapture = captureHistory[historyKey]?.data
                    if (lastCapture != null) {
                        val hasChanges = rule.fields.any { field ->
                            capturedFields[field] != lastCapture.content[field]
                        }
                        if (!hasChanges) return false
                    }
                }
            }
        }
        return true
    }

    private fun extractMetadata(rootNode: AccessibilityNodeInfo): Map<String, String> {
        return mapOf(
            "childCount" to rootNode.childCount.toString(),
            "className" to (rootNode.className?.toString() ?: "unknown"),
            "timestamp" to System.currentTimeMillis().toString()
        )
    }

    /**
     * Clears old history entries
     */
    fun cleanHistory(maxAgeMs: Long = 3600000) { // 1 hour default
        val now = System.currentTimeMillis()
        captureHistory.entries.removeIf { (_, entry) ->
            now - entry.timestamp > maxAgeMs
        }
    }
}

data class CaptureHistoryEntry(
    val timestamp: Long,
    val data: CapturedData
)
