package com.accessibilityapp.datacapture.util

import android.view.accessibility.AccessibilityNodeInfo
import timber.log.Timber

/**
 * Utility functions for working with AccessibilityNodeInfo
 */
object NodeUtils {

    /**
     * Safely extracts text from a node
     */
    fun getTextSafe(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""

        return try {
            node.text?.toString()?.let { TextMatcher.cleanText(it) } ?: ""
        } catch (e: Exception) {
            Timber.e(e, "Error getting text from node")
            ""
        }
    }

    /**
     * Gets content description safely
     */
    fun getContentDescriptionSafe(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""

        return try {
            node.contentDescription?.toString()?.let { TextMatcher.cleanText(it) } ?: ""
        } catch (e: Exception) {
            Timber.e(e, "Error getting content description from node")
            ""
        }
    }

    /**
     * Gets view ID resource name safely
     */
    fun getViewIdSafe(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""

        return try {
            node.viewIdResourceName ?: ""
        } catch (e: Exception) {
            Timber.e(e, "Error getting view ID from node")
            ""
        }
    }

    /**
     * Gets all text content from node and its children
     */
    fun getAllText(node: AccessibilityNodeInfo?, maxDepth: Int = 3): List<String> {
        if (node == null || maxDepth < 0) return emptyList()

        val texts = mutableListOf<String>()

        val nodeText = getTextSafe(node)
        if (nodeText.isNotEmpty()) {
            texts.add(nodeText)
        }

        val contentDesc = getContentDescriptionSafe(node)
        if (contentDesc.isNotEmpty()) {
            texts.add(contentDesc)
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            child?.let {
                texts.addAll(getAllText(it, maxDepth - 1))
            }
        }

        return texts
    }

    /**
     * Prints node tree for debugging
     */
    fun printNodeTree(node: AccessibilityNodeInfo?, depth: Int = 0, maxDepth: Int = 3) {
        if (node == null || depth > maxDepth) return

        val indent = "  ".repeat(depth)
        val className = node.className ?: "Unknown"
        val text = getTextSafe(node).take(30)
        val viewId = getViewIdSafe(node)

        Timber.d("$indent[$className] text='$text' id='$viewId' children=${node.childCount}")

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            printNodeTree(child, depth + 1, maxDepth)
        }
    }

    /**
     * Checks if node is likely a container
     */
    fun isContainer(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false

        val className = node.className?.toString() ?: return false
        return className.contains("ViewGroup") ||
                className.contains("Layout") ||
                className.contains("RecyclerView") ||
                className.contains("ListView") ||
                className.contains("ScrollView")
    }

    /**
     * Checks if node is likely interactive
     */
    fun isInteractive(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false

        return node.isClickable ||
                node.isLongClickable ||
                node.isFocusable ||
                node.isCheckable
    }

    /**
     * Gets bounds information as string
     */
    fun getBoundsString(node: AccessibilityNodeInfo?): String {
        if (node == null) return ""

        val bounds = android.graphics.Rect()
        node.getBoundsInScreen(bounds)
        return "[${bounds.left},${bounds.top}]-[${bounds.right},${bounds.bottom}]"
    }

    /**
     * Recycles node and all children to prevent memory leaks
     */
    fun recycleNode(node: AccessibilityNodeInfo?) {
        if (node == null) return

        try {
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                recycleNode(child)
            }
            node.recycle()
        } catch (e: Exception) {
            Timber.e(e, "Error recycling node")
        }
    }

    /**
     * Creates a safe copy of important node information
     */
    fun createNodeSnapshot(node: AccessibilityNodeInfo?): NodeSnapshot? {
        if (node == null) return null

        return try {
            NodeSnapshot(
                className = node.className?.toString() ?: "",
                text = getTextSafe(node),
                contentDescription = getContentDescriptionSafe(node),
                viewId = getViewIdSafe(node),
                isClickable = node.isClickable,
                isVisible = node.isVisibleToUser,
                childCount = node.childCount
            )
        } catch (e: Exception) {
            Timber.e(e, "Error creating node snapshot")
            null
        }
    }
}

/**
 * Snapshot of node information that doesn't require the actual node
 */
data class NodeSnapshot(
    val className: String,
    val text: String,
    val contentDescription: String,
    val viewId: String,
    val isClickable: Boolean,
    val isVisible: Boolean,
    val childCount: Int
)
