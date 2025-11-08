package com.accessibilityapp.datacapture.core

import android.view.accessibility.AccessibilityNodeInfo
import com.accessibilityapp.datacapture.model.*
import timber.log.Timber

/**
 * Robust element finder that uses multiple strategies and fallbacks
 */
class RobustElementFinder {

    /**
     * Finds an element using configured locator with fallback strategies
     */
    fun findElement(
        rootNode: AccessibilityNodeInfo?,
        locator: ElementLocator
    ): AccessibilityNodeInfo? {
        if (rootNode == null) return null

        // Try primary strategy
        var result = findWithStrategy(rootNode, locator.primaryStrategy)
        if (result != null && validateElement(result, locator.validators)) {
            Timber.d("Found element '${locator.name}' using primary strategy")
            return result
        }

        // Try fallback strategies
        for ((index, strategy) in locator.fallbackStrategies.withIndex()) {
            result = findWithStrategy(rootNode, strategy)
            if (result != null && validateElement(result, locator.validators)) {
                Timber.d("Found element '${locator.name}' using fallback strategy #$index")
                return result
            }
        }

        Timber.w("Could not find element '${locator.name}' with any strategy")
        return null
    }

    /**
     * Finds multiple elements matching the locator
     */
    fun findElements(
        rootNode: AccessibilityNodeInfo?,
        locator: ElementLocator
    ): List<AccessibilityNodeInfo> {
        if (rootNode == null) return emptyList()

        val results = findAllWithStrategy(rootNode, locator.primaryStrategy)
        val validResults = results.filter { validateElement(it, locator.validators) }

        if (validResults.isNotEmpty()) {
            Timber.d("Found ${validResults.size} elements for '${locator.name}'")
            return validResults
        }

        // Try fallback strategies
        for (strategy in locator.fallbackStrategies) {
            val fallbackResults = findAllWithStrategy(rootNode, strategy)
            val validFallback = fallbackResults.filter { validateElement(it, locator.validators) }
            if (validFallback.isNotEmpty()) {
                Timber.d("Found ${validFallback.size} elements for '${locator.name}' using fallback")
                return validFallback
            }
        }

        return emptyList()
    }

    private fun findWithStrategy(
        node: AccessibilityNodeInfo,
        strategy: ElementFinderStrategy
    ): AccessibilityNodeInfo? {
        return when (strategy) {
            is ElementFinderStrategy.ById -> findById(node, strategy.resourceId)
            is ElementFinderStrategy.ByText -> findByText(node, strategy.text, strategy.exactMatch)
            is ElementFinderStrategy.ByTextPattern -> findByTextPattern(node, strategy.pattern)
            is ElementFinderStrategy.ByContentDescription -> findByContentDescription(
                node, strategy.description, strategy.exactMatch
            )
            is ElementFinderStrategy.ByClassName -> findByClassName(node, strategy.className)
            is ElementFinderStrategy.ByViewIdPattern -> findByViewIdPattern(node, strategy.pattern)
            is ElementFinderStrategy.ByHierarchy -> findByHierarchy(node, strategy.path)
            is ElementFinderStrategy.Composite -> findComposite(node, strategy)
            is ElementFinderStrategy.Custom -> findCustom(node, strategy.predicate)
        }
    }

    private fun findAllWithStrategy(
        node: AccessibilityNodeInfo,
        strategy: ElementFinderStrategy
    ): List<AccessibilityNodeInfo> {
        val results = mutableListOf<AccessibilityNodeInfo>()
        traverseAndCollect(node, strategy, results)
        return results
    }

    private fun traverseAndCollect(
        node: AccessibilityNodeInfo,
        strategy: ElementFinderStrategy,
        results: MutableList<AccessibilityNodeInfo>
    ) {
        if (matchesStrategy(node, strategy)) {
            results.add(node)
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            child?.let {
                traverseAndCollect(it, strategy, results)
            }
        }
    }

    private fun matchesStrategy(node: AccessibilityNodeInfo, strategy: ElementFinderStrategy): Boolean {
        return when (strategy) {
            is ElementFinderStrategy.ById -> node.viewIdResourceName?.contains(strategy.resourceId) == true
            is ElementFinderStrategy.ByText -> {
                val nodeText = node.text?.toString() ?: ""
                if (strategy.exactMatch) nodeText == strategy.text
                else nodeText.contains(strategy.text, ignoreCase = true)
            }
            is ElementFinderStrategy.ByTextPattern -> {
                val nodeText = node.text?.toString() ?: ""
                strategy.pattern.matches(nodeText)
            }
            is ElementFinderStrategy.ByContentDescription -> {
                val desc = node.contentDescription?.toString() ?: ""
                if (strategy.exactMatch) desc == strategy.description
                else desc.contains(strategy.description, ignoreCase = true)
            }
            is ElementFinderStrategy.ByClassName -> node.className?.contains(strategy.className) == true
            is ElementFinderStrategy.ByViewIdPattern -> {
                val viewId = node.viewIdResourceName ?: ""
                strategy.pattern.matches(viewId)
            }
            is ElementFinderStrategy.Custom -> strategy.predicate(node)
            else -> false
        }
    }

    private fun findById(node: AccessibilityNodeInfo, resourceId: String): AccessibilityNodeInfo? {
        val nodes = node.findAccessibilityNodeInfosByViewId(resourceId)
        return nodes?.firstOrNull()
    }

    private fun findByText(
        node: AccessibilityNodeInfo,
        text: String,
        exactMatch: Boolean
    ): AccessibilityNodeInfo? {
        if (!exactMatch) {
            val nodes = node.findAccessibilityNodeInfosByText(text)
            return nodes?.firstOrNull()
        }

        return traverseAndFind(node) { n ->
            n.text?.toString() == text
        }
    }

    private fun findByTextPattern(node: AccessibilityNodeInfo, pattern: Regex): AccessibilityNodeInfo? {
        return traverseAndFind(node) { n ->
            val text = n.text?.toString() ?: ""
            pattern.matches(text)
        }
    }

    private fun findByContentDescription(
        node: AccessibilityNodeInfo,
        description: String,
        exactMatch: Boolean
    ): AccessibilityNodeInfo? {
        return traverseAndFind(node) { n ->
            val desc = n.contentDescription?.toString() ?: ""
            if (exactMatch) desc == description
            else desc.contains(description, ignoreCase = true)
        }
    }

    private fun findByClassName(node: AccessibilityNodeInfo, className: String): AccessibilityNodeInfo? {
        return traverseAndFind(node) { n ->
            n.className?.contains(className) == true
        }
    }

    private fun findByViewIdPattern(node: AccessibilityNodeInfo, pattern: Regex): AccessibilityNodeInfo? {
        return traverseAndFind(node) { n ->
            val viewId = n.viewIdResourceName ?: ""
            pattern.matches(viewId)
        }
    }

    private fun findByHierarchy(
        node: AccessibilityNodeInfo,
        path: List<HierarchyLevel>
    ): AccessibilityNodeInfo? {
        if (path.isEmpty()) return node

        val level = path.first()
        val remainingPath = path.drop(1)

        // Try to match current level
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue

            val matches = matchesHierarchyLevel(child, level, i)
            if (matches) {
                if (remainingPath.isEmpty()) {
                    return child
                }
                val result = findByHierarchy(child, remainingPath)
                if (result != null) return result
            } else if (level.optional && remainingPath.isNotEmpty()) {
                // Try skipping this level
                val result = findByHierarchy(child, remainingPath)
                if (result != null) return result
            }
        }

        return null
    }

    private fun matchesHierarchyLevel(
        node: AccessibilityNodeInfo,
        level: HierarchyLevel,
        index: Int
    ): Boolean {
        if (level.className != null && !node.className.toString().contains(level.className)) {
            return false
        }
        if (level.resourceId != null && !node.viewIdResourceName?.contains(level.resourceId)!!) {
            return false
        }
        if (level.index != null && level.index != index) {
            return false
        }
        return true
    }

    private fun findComposite(
        node: AccessibilityNodeInfo,
        composite: ElementFinderStrategy.Composite
    ): AccessibilityNodeInfo? {
        return traverseAndFind(node) { n ->
            if (composite.requireAll) {
                composite.strategies.all { strategy ->
                    matchesStrategy(n, strategy)
                }
            } else {
                composite.strategies.any { strategy ->
                    matchesStrategy(n, strategy)
                }
            }
        }
    }

    private fun findCustom(
        node: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        return traverseAndFind(node, predicate)
    }

    private fun traverseAndFind(
        node: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(node)) return node

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            child?.let {
                val result = traverseAndFind(it, predicate)
                if (result != null) return result
            }
        }

        return null
    }

    private fun validateElement(
        node: AccessibilityNodeInfo,
        validators: List<ElementValidator>
    ): Boolean {
        return validators.all { validator ->
            when (validator) {
                is ElementValidator.HasChild -> {
                    findWithStrategy(node, validator.strategy) != null
                }
                is ElementValidator.HasParent -> {
                    node.parent?.let { parent ->
                        matchesStrategy(parent, validator.strategy)
                    } ?: false
                }
                is ElementValidator.TextLengthRange -> {
                    val textLength = node.text?.length ?: 0
                    textLength in validator.min..validator.max
                }
                is ElementValidator.HasClassName -> {
                    val className = node.className?.toString() ?: ""
                    validator.classNames.any { className.contains(it) }
                }
                is ElementValidator.IsVisible -> {
                    node.isVisibleToUser && (!validator.checkAlpha || node.alpha > 0f)
                }
                is ElementValidator.HasMinChildren -> {
                    node.childCount >= validator.count
                }
            }
        }
    }
}
