package com.accessibilityapp.datacapture.core

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.accessibilityapp.datacapture.model.AppCaptureConfig
import com.accessibilityapp.datacapture.model.ScreenCaptureConfig
import com.accessibilityapp.datacapture.model.ScreenIdentifier
import timber.log.Timber

/**
 * Detects which screen the user is currently on
 */
class ScreenDetector(
    private val elementFinder: RobustElementFinder = RobustElementFinder()
) {

    /**
     * Detects the current screen based on event and configuration
     */
    fun detectScreen(
        event: AccessibilityEvent,
        rootNode: AccessibilityNodeInfo?,
        config: AppCaptureConfig
    ): ScreenCaptureConfig? {
        if (rootNode == null) return null

        val activityName = event.className?.toString() ?: ""
        val windowTitle = event.source?.let { it.packageName?.toString() } ?: ""

        Timber.d("Detecting screen for activity: $activityName")

        // Try to match each screen configuration
        for ((screenName, screenConfig) in config.screens) {
            for (identifier in screenConfig.screenIdentifiers) {
                if (matchesIdentifier(identifier, activityName, windowTitle, rootNode)) {
                    Timber.i("Detected screen: $screenName")
                    return screenConfig
                }
            }
        }

        Timber.d("No matching screen configuration found")
        return null
    }

    private fun matchesIdentifier(
        identifier: ScreenIdentifier,
        activityName: String,
        windowTitle: String,
        rootNode: AccessibilityNodeInfo
    ): Boolean {
        // Check activity name
        if (identifier.activityName != null && !activityName.contains(identifier.activityName)) {
            return false
        }

        // Check activity pattern
        if (identifier.activityPattern != null && !identifier.activityPattern.matches(activityName)) {
            return false
        }

        // Check window title
        if (identifier.windowTitle != null && !windowTitle.contains(identifier.windowTitle)) {
            return false
        }

        // Check for specific text
        if (identifier.hasText != null) {
            val nodes = rootNode.findAccessibilityNodeInfosByText(identifier.hasText)
            if (nodes.isNullOrEmpty()) return false
        }

        // Check for specific element
        if (identifier.hasElement != null) {
            val element = elementFinder.findWithStrategy(rootNode, identifier.hasElement)
            if (element == null) return false
        }

        return true
    }

    private fun RobustElementFinder.findWithStrategy(
        node: AccessibilityNodeInfo,
        strategy: com.accessibilityapp.datacapture.model.ElementFinderStrategy
    ): AccessibilityNodeInfo? {
        // Use a simple locator with just the strategy
        val locator = com.accessibilityapp.datacapture.model.ElementLocator(
            name = "temp",
            primaryStrategy = strategy
        )
        return findElement(node, locator)
    }
}
