package com.accessibilityapp.datacapture.util

/**
 * Utility for fuzzy text matching and normalization
 */
object TextMatcher {

    /**
     * Normalizes text for comparison (removes extra spaces, lowercase, etc.)
     */
    fun normalize(text: String): String {
        return text.trim()
            .replace(Regex("\\s+"), " ")
            .lowercase()
    }

    /**
     * Calculates similarity between two strings (0.0 to 1.0)
     * Uses Levenshtein distance
     */
    fun similarity(s1: String, s2: String): Float {
        val n1 = normalize(s1)
        val n2 = normalize(s2)

        if (n1 == n2) return 1.0f
        if (n1.isEmpty() || n2.isEmpty()) return 0.0f

        val distance = levenshteinDistance(n1, n2)
        val maxLen = maxOf(n1.length, n2.length)
        return 1.0f - (distance.toFloat() / maxLen)
    }

    /**
     * Checks if text contains pattern with tolerance
     */
    fun fuzzyContains(text: String, pattern: String, threshold: Float = 0.8f): Boolean {
        val normalizedText = normalize(text)
        val normalizedPattern = normalize(pattern)

        if (normalizedText.contains(normalizedPattern)) return true

        // Check for partial matches
        val words = normalizedText.split(" ")
        val patternWords = normalizedPattern.split(" ")

        for (word in words) {
            for (pWord in patternWords) {
                if (similarity(word, pWord) >= threshold) {
                    return true
                }
            }
        }

        return false
    }

    /**
     * Checks if text matches pattern within similarity threshold
     */
    fun fuzzyMatch(text: String, pattern: String, threshold: Float = 0.8f): Boolean {
        return similarity(text, pattern) >= threshold
    }

    /**
     * Extracts numbers from text
     */
    fun extractNumbers(text: String): List<String> {
        val pattern = Regex("\\d+(?:[.,]\\d+)?")
        return pattern.findAll(text).map { it.value }.toList()
    }

    /**
     * Extracts price information from text
     */
    fun extractPrice(text: String): String? {
        val patterns = listOf(
            Regex("\\$\\s*([\\d,]+(?:\\.\\d{2})?)"),
            Regex("₹\\s*([\\d,]+(?:\\.\\d{2})?)"),
            Regex("([\\d,]+(?:\\.\\d{2})?)\\s*(?:USD|INR|EUR|GBP)"),
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                return match.value
            }
        }

        return null
    }

    /**
     * Cleans and extracts meaningful text
     */
    fun cleanText(text: String): String {
        return text.trim()
            .replace(Regex("[\\n\\r\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Z}]"), "")
    }

    private fun levenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }

        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j

        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // deletion
                    dp[i][j - 1] + 1,      // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }

        return dp[s1.length][s2.length]
    }
}
