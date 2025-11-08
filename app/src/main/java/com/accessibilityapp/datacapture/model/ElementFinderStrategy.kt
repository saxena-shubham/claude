package com.accessibilityapp.datacapture.model

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Defines multiple strategies to find elements robustly
 */
sealed class ElementFinderStrategy {
    data class ById(val resourceId: String) : ElementFinderStrategy()
    data class ByText(val text: String, val exactMatch: Boolean = false) : ElementFinderStrategy()
    data class ByTextPattern(val pattern: Regex) : ElementFinderStrategy()
    data class ByContentDescription(val description: String, val exactMatch: Boolean = false) : ElementFinderStrategy()
    data class ByClassName(val className: String) : ElementFinderStrategy()
    data class ByViewIdPattern(val pattern: Regex) : ElementFinderStrategy()
    data class ByHierarchy(val path: List<HierarchyLevel>) : ElementFinderStrategy()
    data class Composite(val strategies: List<ElementFinderStrategy>, val requireAll: Boolean = false) : ElementFinderStrategy()
    data class Custom(val predicate: (AccessibilityNodeInfo) -> Boolean) : ElementFinderStrategy()
}

/**
 * Represents a level in the view hierarchy
 */
data class HierarchyLevel(
    val className: String? = null,
    val resourceId: String? = null,
    val index: Int? = null,
    val optional: Boolean = false
)

/**
 * Configuration for finding an element with fallback strategies
 */
data class ElementLocator(
    val name: String,
    val primaryStrategy: ElementFinderStrategy,
    val fallbackStrategies: List<ElementFinderStrategy> = emptyList(),
    val validators: List<ElementValidator> = emptyList()
)

/**
 * Validates if found element is correct
 */
sealed class ElementValidator {
    data class HasChild(val strategy: ElementFinderStrategy) : ElementValidator()
    data class HasParent(val strategy: ElementFinderStrategy) : ElementValidator()
    data class TextLengthRange(val min: Int, val max: Int) : ElementValidator()
    data class HasClassName(val classNames: List<String>) : ElementValidator()
    data class IsVisible(val checkAlpha: Boolean = true) : ElementValidator()
    data class HasMinChildren(val count: Int) : ElementValidator()
}
