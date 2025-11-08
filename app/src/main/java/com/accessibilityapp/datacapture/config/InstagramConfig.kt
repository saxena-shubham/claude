package com.accessibilityapp.datacapture.config

import com.accessibilityapp.datacapture.model.*

/**
 * Configuration for capturing data from Instagram
 * Uses multiple fallback strategies to handle UI changes
 */
object InstagramConfig {

    fun getConfig(): AppCaptureConfig {
        return AppCaptureConfig(
            appPackage = "com.instagram.android",
            appName = "Instagram",
            screens = mapOf(
                "feed_post" to createFeedPostConfig(),
                "profile" to createProfileConfig(),
                "story" to createStoryConfig(),
                "product" to createProductConfig()
            )
        )
    }

    private fun createFeedPostConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*MainActivity.*"),
                    hasElement = ElementFinderStrategy.ByClassName("androidx.recyclerview.widget.RecyclerView")
                )
            ),
            dataType = DataType.POST,
            elements = mapOf(
                "username" to ElementLocator(
                    name = "username",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/row_feed_photo_profile_name"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for text pattern matching username format
                        ElementFinderStrategy.ByTextPattern(Regex("^[a-zA-Z0-9._]{1,30}$")),
                        // Fallback 2: Look by hierarchy (top of post container)
                        ElementFinderStrategy.ByHierarchy(
                            listOf(
                                HierarchyLevel(className = "FrameLayout"),
                                HierarchyLevel(className = "LinearLayout"),
                                HierarchyLevel(className = "TextView", index = 0)
                            )
                        ),
                        // Fallback 3: Look for clickable text near profile image
                        ElementFinderStrategy.Composite(
                            strategies = listOf(
                                ElementFinderStrategy.ByClassName("TextView"),
                                ElementFinderStrategy.Custom { node ->
                                    node.isClickable &&
                                    (node.text?.length ?: 0) in 1..30
                                }
                            ),
                            requireAll = true
                        )
                    ),
                    validators = listOf(
                        ElementValidator.TextLengthRange(1, 30),
                        ElementValidator.IsVisible()
                    )
                ),
                "post_caption" to ElementLocator(
                    name = "post_caption",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/row_feed_comment_textview_layout"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for expandable text view
                        ElementFinderStrategy.ByClassName("com.instagram.common.ui.text.ExpandableTextView"),
                        // Fallback 2: Look for TextView with longer text content
                        ElementFinderStrategy.Custom { node ->
                            node.className?.contains("TextView") == true &&
                            (node.text?.length ?: 0) > 20
                        },
                        // Fallback 3: Search by content description pattern
                        ElementFinderStrategy.ByContentDescription("caption", exactMatch = false)
                    ),
                    validators = listOf(
                        ElementValidator.TextLengthRange(0, 2200),
                        ElementValidator.IsVisible()
                    )
                ),
                "like_count" to ElementLocator(
                    name = "like_count",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/row_feed_textview_likes"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for text containing "like" or "likes"
                        ElementFinderStrategy.ByTextPattern(Regex(".*\\d+.*like.*", RegexOption.IGNORE_CASE)),
                        // Fallback 2: Custom search for number + "likes" pattern
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.matches(Regex("\\d+[\\s,]*(like|likes)", RegexOption.IGNORE_CASE))
                        }
                    )
                ),
                "comment_count" to ElementLocator(
                    name = "comment_count",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/row_feed_textview_comments"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for "View all N comments" text
                        ElementFinderStrategy.ByTextPattern(Regex("View all \\d+ comment.*", RegexOption.IGNORE_CASE)),
                        // Fallback 2: Look for comment count pattern
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.contains("comment", ignoreCase = true) &&
                            text.contains(Regex("\\d+"))
                        }
                    )
                ),
                "timestamp" to ElementLocator(
                    name = "timestamp",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/row_feed_textview_timestamp"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look for common time patterns
                        ElementFinderStrategy.ByTextPattern(
                            Regex("(\\d+[smhd] ago|\\d+ (second|minute|hour|day|week)s? ago)",
                                RegexOption.IGNORE_CASE)
                        ),
                        // Fallback 2: Look for date patterns
                        ElementFinderStrategy.ByTextPattern(
                            Regex("(January|February|March|April|May|June|July|August|September|October|November|December) \\d+")
                        )
                    )
                ),
                "location" to ElementLocator(
                    name = "location",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/row_feed_photo_location"),
                    fallbackStrategies = listOf(
                        // Fallback 1: Look near username with location icon
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            val hasLocationIcon = node.contentDescription?.contains("location", ignoreCase = true) == true
                            text.isNotEmpty() && (hasLocationIcon || node.parent?.let { parent ->
                                (0 until parent.childCount).any { i ->
                                    parent.getChild(i)?.contentDescription?.contains("location", ignoreCase = true) == true
                                }
                            } == true)
                        }
                    )
                )
            ),
            captureRules = listOf(
                CaptureRule.RequireElement("username"),
                CaptureRule.OnlyIfChanged(listOf("username", "post_caption", "timestamp"))
            ),
            debounceMs = 2000
        )
    }

    private fun createProfileConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*ProfileActivity.*"),
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ById("com.instagram.android:id/profile_header_avatar")
                )
            ),
            dataType = DataType.PROFILE,
            elements = mapOf(
                "username" to ElementLocator(
                    name = "username",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/title_view"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByClassName("TextView"),
                        ElementFinderStrategy.Custom { node ->
                            node.text?.toString()?.matches(Regex("^[a-zA-Z0-9._]{1,30}$")) == true
                        }
                    )
                ),
                "display_name" to ElementLocator(
                    name = "display_name",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/profile_header_full_name"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByHierarchy(
                            listOf(
                                HierarchyLevel(className = "LinearLayout"),
                                HierarchyLevel(className = "TextView", index = 1)
                            )
                        )
                    )
                ),
                "bio" to ElementLocator(
                    name = "bio",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/profile_header_bio_text"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.Custom { node ->
                            node.className?.contains("TextView") == true &&
                            (node.text?.length ?: 0) > 10 &&
                            (node.text?.length ?: 0) < 150
                        }
                    )
                ),
                "follower_count" to ElementLocator(
                    name = "follower_count",
                    primaryStrategy = ElementFinderStrategy.ByText("followers", exactMatch = false),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByContentDescription("followers", exactMatch = false)
                    )
                ),
                "following_count" to ElementLocator(
                    name = "following_count",
                    primaryStrategy = ElementFinderStrategy.ByText("following", exactMatch = false),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByContentDescription("following", exactMatch = false)
                    )
                ),
                "post_count" to ElementLocator(
                    name = "post_count",
                    primaryStrategy = ElementFinderStrategy.ByText("posts", exactMatch = false),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByContentDescription("posts", exactMatch = false)
                    )
                )
            ),
            debounceMs = 5000
        )
    }

    private fun createStoryConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*StoryViewerActivity.*")
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByClassName("com.instagram.stories.viewer.StoryViewerView")
                )
            ),
            dataType = DataType.STORY,
            elements = mapOf(
                "username" to ElementLocator(
                    name = "username",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/username"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByHierarchy(
                            listOf(
                                HierarchyLevel(className = "LinearLayout", index = 0),
                                HierarchyLevel(className = "TextView")
                            )
                        )
                    )
                ),
                "timestamp" to ElementLocator(
                    name = "timestamp",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/reel_viewer_timestamp"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByTextPattern(Regex("\\d+[smhd]"))
                    )
                )
            ),
            debounceMs = 3000
        )
    }

    private fun createProductConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Add to Bag", exactMatch = false)
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Checkout", exactMatch = false)
                )
            ),
            dataType = DataType.PRODUCT,
            elements = mapOf(
                "product_name" to ElementLocator(
                    name = "product_name",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/product_name"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByClassName("TextView"),
                        ElementFinderStrategy.Custom { node ->
                            node.className?.contains("TextView") == true &&
                            (node.text?.length ?: 0) in 5..100
                        }
                    )
                ),
                "price" to ElementLocator(
                    name = "price",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/product_price"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByTextPattern(Regex("\\$[\\d,]+(?:\\.\\d{2})?")),
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.contains("$") || text.contains("₹") ||
                            text.matches(Regex("\\d+\\.\\d{2}"))
                        }
                    )
                ),
                "merchant" to ElementLocator(
                    name = "merchant",
                    primaryStrategy = ElementFinderStrategy.ById("com.instagram.android:id/merchant_name"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByText("by ", exactMatch = false)
                    )
                )
            ),
            debounceMs = 3000
        )
    }
}
