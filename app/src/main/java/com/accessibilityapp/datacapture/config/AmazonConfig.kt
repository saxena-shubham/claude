package com.accessibilityapp.datacapture.config

import com.accessibilityapp.datacapture.model.*

/**
 * Configuration for capturing data from Amazon
 * Uses multiple fallback strategies to handle UI changes
 */
object AmazonConfig {

    fun getConfig(): AppCaptureConfig {
        return AppCaptureConfig(
            appPackage = "com.amazon.mShop.android.shopping",
            appName = "Amazon",
            screens = mapOf(
                "product_detail" to createProductDetailConfig(),
                "search_results" to createSearchResultsConfig(),
                "cart" to createCartConfig()
            )
        )
    }

    private fun createProductDetailConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*ProductDetailActivity.*")
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Add to Cart", exactMatch = false)
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Buy Now", exactMatch = false)
                )
            ),
            dataType = DataType.PRODUCT,
            elements = mapOf(
                "product_title" to ElementLocator(
                    name = "product_title",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/title_feature_div"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for long text at top of screen
                        ElementFinderStrategy.Custom { node ->
                            node.className?.contains("TextView") == true &&
                            (node.text?.length ?: 0) > 20 &&
                            (node.text?.length ?: 0) < 200
                        },
                        // Fallback 2: Look by hierarchy
                        ElementFinderStrategy.ByHierarchy(
                            listOf(
                                HierarchyLevel(className = "LinearLayout"),
                                HierarchyLevel(className = "TextView", index = 0)
                            )
                        ),
                        // Fallback 3: Look for content description
                        ElementFinderStrategy.ByContentDescription("product title", exactMatch = false)
                    ),
                    validators = listOf(
                        ElementValidator.TextLengthRange(10, 500),
                        ElementValidator.IsVisible()
                    )
                ),
                "price" to ElementLocator(
                    name = "price",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/price"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for dollar/rupee symbol patterns
                        ElementFinderStrategy.ByTextPattern(Regex("\\$\\s*[\\d,]+(?:\\.\\d{2})?")),
                        ElementFinderStrategy.ByTextPattern(Regex("₹\\s*[\\d,]+(?:\\.\\d{2})?")),
                        // Fallback 2: Look for price-related IDs with pattern
                        ElementFinderStrategy.ByViewIdPattern(Regex(".*price.*", RegexOption.IGNORE_CASE)),
                        // Fallback 3: Custom price detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            val hasPrice = text.contains("$") ||
                                          text.contains("₹") ||
                                          text.contains("USD") ||
                                          text.contains("INR")

                            val hasNumbers = text.contains(Regex("\\d+\\.?\\d*"))

                            hasPrice && hasNumbers && text.length < 50
                        }
                    ),
                    validators = listOf(
                        ElementValidator.IsVisible()
                    )
                ),
                "rating" to ElementLocator(
                    name = "rating",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/reviews_star_rating"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "out of 5 stars" text
                        ElementFinderStrategy.ByTextPattern(Regex("\\d\\.\\d out of 5 stars")),
                        // Fallback 2: Look for rating patterns
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.matches(Regex("\\d\\.\\d")) &&
                            (node.contentDescription?.contains("star", ignoreCase = true) == true ||
                             node.contentDescription?.contains("rating", ignoreCase = true) == true)
                        },
                        // Fallback 3: Content description with rating
                        ElementFinderStrategy.ByContentDescription("star", exactMatch = false)
                    )
                ),
                "review_count" to ElementLocator(
                    name = "review_count",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/reviews_count"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "N ratings" or "N reviews"
                        ElementFinderStrategy.ByTextPattern(Regex("[\\d,]+ (rating|review)s?", RegexOption.IGNORE_CASE)),
                        // Fallback 2: Custom detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            (text.contains("rating", ignoreCase = true) ||
                             text.contains("review", ignoreCase = true)) &&
                            text.contains(Regex("[\\d,]+"))
                        }
                    )
                ),
                "brand" to ElementLocator(
                    name = "brand",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/brand"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "Brand: " text
                        ElementFinderStrategy.ByTextPattern(Regex("Brand: .+")),
                        // Fallback 2: Look for "Visit the X Store"
                        ElementFinderStrategy.ByTextPattern(Regex("Visit the .+ Store")),
                        // Fallback 3: Custom brand detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.startsWith("Brand:") || text.contains("Store")
                        }
                    )
                ),
                "availability" to ElementLocator(
                    name = "availability",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/availability"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for common availability texts
                        ElementFinderStrategy.ByText("In Stock", exactMatch = false),
                        ElementFinderStrategy.ByText("Out of Stock", exactMatch = false),
                        ElementFinderStrategy.ByText("Available", exactMatch = false),
                        // Fallback 2: Custom availability detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString()?.lowercase() ?: ""
                            text.contains("stock") ||
                            text.contains("available") ||
                            text.contains("delivery") ||
                            text.contains("ships")
                        }
                    )
                ),
                "seller" to ElementLocator(
                    name = "seller",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/seller"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "Sold by" text
                        ElementFinderStrategy.ByTextPattern(Regex("Sold by .+")),
                        ElementFinderStrategy.ByTextPattern(Regex("Ships from .+")),
                        // Fallback 2: Custom seller detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.contains("Sold by") || text.contains("Ships from")
                        }
                    )
                )
            ),
            captureRules = listOf(
                CaptureRule.RequireElement("product_title"),
                CaptureRule.OnlyIfChanged(listOf("product_title", "price"))
            ),
            debounceMs = 3000
        )
    }

    private fun createSearchResultsConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*SearchActivity.*")
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByClassName("androidx.recyclerview.widget.RecyclerView")
                )
            ),
            dataType = DataType.SEARCH_QUERY,
            elements = mapOf(
                "search_query" to ElementLocator(
                    name = "search_query",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/search_box"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for EditText with hint
                        ElementFinderStrategy.Custom { node ->
                            node.className?.contains("EditText") == true ||
                            node.className?.contains("SearchView") == true
                        },
                        // Fallback 2: Look by content description
                        ElementFinderStrategy.ByContentDescription("search", exactMatch = false)
                    )
                ),
                "result_count" to ElementLocator(
                    name = "result_count",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/search_results_count"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "N results" pattern
                        ElementFinderStrategy.ByTextPattern(Regex("[\\d,]+ results?", RegexOption.IGNORE_CASE)),
                        ElementFinderStrategy.ByTextPattern(Regex("\\d+ of [\\d,]+ results"))
                    )
                )
            ),
            debounceMs = 2000
        )
    }

    private fun createCartConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*CartActivity.*")
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Shopping Cart", exactMatch = false)
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Proceed to checkout", exactMatch = false)
                )
            ),
            dataType = DataType.INTERACTION,
            elements = mapOf(
                "subtotal" to ElementLocator(
                    name = "subtotal",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/subtotal"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "Subtotal" label
                        ElementFinderStrategy.ByText("Subtotal", exactMatch = false),
                        // Fallback 2: Custom subtotal detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString()?.lowercase() ?: ""
                            text.contains("subtotal") && text.contains(Regex("[\\$₹]"))
                        }
                    )
                ),
                "item_count" to ElementLocator(
                    name = "item_count",
                    primaryStrategy = ElementFinderStrategy.ById("com.amazon.mShop.android.shopping:id/item_count"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "N items" pattern
                        ElementFinderStrategy.ByTextPattern(Regex("\\d+ items?", RegexOption.IGNORE_CASE)),
                        // Fallback 2: Custom item count detector
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.matches(Regex("\\d+ items?", RegexOption.IGNORE_CASE))
                        }
                    )
                )
            ),
            debounceMs = 3000
        )
    }
}
