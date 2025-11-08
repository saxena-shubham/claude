# Example: Adding Twitter/X Support

This guide shows step-by-step how to add support for a new app (Twitter/X) with robust fallback strategies.

## Step 1: Identify Target Screens and Data

For Twitter, we want to capture:
- **Tweets**: Author, content, likes, retweets, timestamp
- **Profiles**: Username, display name, bio, follower count
- **Trends**: Trending topics

## Step 2: Inspect UI Elements

### Using Layout Inspector

1. Open Twitter on device
2. Android Studio → Tools → Layout Inspector
3. Select Twitter process
4. Navigate to a tweet
5. Click elements to find IDs

Example findings:
```
Tweet Container: android.widget.LinearLayout
├── Profile Image: android.widget.ImageView
├── Username: id/username_textview or android.widget.TextView
├── Tweet Text: id/tweet_text or android.widget.TextView
├── Like Count: id/like_count or contains "likes"
└── Timestamp: id/timestamp or pattern "Xh" or "Xm"
```

### Notes
- IDs might change between versions
- Some elements don't have IDs
- Structure might vary

## Step 3: Create Configuration File

Create `config/TwitterConfig.kt`:

```kotlin
package com.accessibilityapp.datacapture.config

import com.accessibilityapp.datacapture.model.*

object TwitterConfig {

    fun getConfig(): AppCaptureConfig {
        return AppCaptureConfig(
            appPackage = "com.twitter.android",  // Find with: adb shell dumpsys window | grep -i currentfocus
            appName = "Twitter",
            screens = mapOf(
                "tweet" to createTweetConfig(),
                "profile" to createProfileConfig(),
                "trends" to createTrendsConfig()
            )
        )
    }

    private fun createTweetConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            // How to identify this is a tweet screen
            screenIdentifiers = listOf(
                // Option 1: By activity name
                ScreenIdentifier(
                    activityPattern = Regex(".*TimelineActivity.*")
                ),
                // Option 2: By presence of key element
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByClassName(
                        "androidx.recyclerview.widget.RecyclerView"
                    )
                )
            ),

            dataType = DataType.POST,

            elements = mapOf(
                // Username Element
                "username" to ElementLocator(
                    name = "username",

                    // Try 1: Known ID (if exists)
                    primaryStrategy = ElementFinderStrategy.ById(
                        "com.twitter.android:id/username"
                    ),

                    fallbackStrategies = listOf(
                        // Try 2: Username format (@username)
                        ElementFinderStrategy.ByTextPattern(
                            Regex("@[a-zA-Z0-9_]{1,15}")
                        ),

                        // Try 3: Position in hierarchy
                        // Username is typically first TextView in tweet header
                        ElementFinderStrategy.ByHierarchy(
                            listOf(
                                HierarchyLevel(
                                    className = "LinearLayout",  // Tweet container
                                    optional = false
                                ),
                                HierarchyLevel(
                                    className = "LinearLayout",  // Header
                                    index = 0,
                                    optional = false
                                ),
                                HierarchyLevel(
                                    className = "TextView",      // Username
                                    index = 0,
                                    optional = false
                                )
                            )
                        ),

                        // Try 4: Clickable TextView starting with @
                        ElementFinderStrategy.Composite(
                            strategies = listOf(
                                ElementFinderStrategy.ByClassName("TextView"),
                                ElementFinderStrategy.Custom { node ->
                                    node.isClickable &&
                                    node.text?.toString()?.startsWith("@") == true
                                }
                            ),
                            requireAll = true
                        ),

                        // Try 5: Content description containing "username"
                        ElementFinderStrategy.ByContentDescription(
                            "username",
                            exactMatch = false
                        )
                    ),

                    validators = listOf(
                        // Ensure text starts with @
                        ElementValidator.Custom { node ->
                            node.text?.toString()?.startsWith("@") == true
                        },
                        // Ensure reasonable length
                        ElementValidator.TextLengthRange(2, 16),  // @x to @123456789012345
                        // Ensure visible
                        ElementValidator.IsVisible()
                    )
                ),

                // Display Name Element
                "display_name" to ElementLocator(
                    name = "display_name",

                    primaryStrategy = ElementFinderStrategy.ById(
                        "com.twitter.android:id/display_name"
                    ),

                    fallbackStrategies = listOf(
                        // Near username, but not starting with @
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            node.className?.contains("TextView") == true &&
                            !text.startsWith("@") &&
                            text.length in 1..50 &&
                            // Has username sibling
                            (node.parent?.let { parent ->
                                (0 until parent.childCount).any { i ->
                                    parent.getChild(i)?.text?.toString()?.startsWith("@") == true
                                }
                            } ?: false)
                        },

                        // By hierarchy (typically second TextView)
                        ElementFinderStrategy.ByHierarchy(
                            listOf(
                                HierarchyLevel(className = "LinearLayout"),
                                HierarchyLevel(className = "LinearLayout", index = 0),
                                HierarchyLevel(className = "TextView", index = 1)
                            )
                        )
                    ),

                    validators = listOf(
                        ElementValidator.TextLengthRange(1, 50),
                        ElementValidator.IsVisible()
                    )
                ),

                // Tweet Content
                "tweet_text" to ElementLocator(
                    name = "tweet_text",

                    primaryStrategy = ElementFinderStrategy.ById(
                        "com.twitter.android:id/tweet_text"
                    ),

                    fallbackStrategies = listOf(
                        // Long text content in tweet container
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            node.className?.contains("TextView") == true &&
                            text.length >= 10 &&  // Minimum tweet length
                            text.length <= 280 &&  // Twitter limit (or 4000 for premium)
                            // Not the username or timestamp
                            !text.startsWith("@") &&
                            !text.matches(Regex("\\d+[smhd]"))
                        },

                        // Expandable text view (for long tweets)
                        ElementFinderStrategy.ByClassName(
                            "ExpandableTextView"
                        ),

                        // Has "Tweet" in content description
                        ElementFinderStrategy.ByContentDescription(
                            "Tweet text",
                            exactMatch = false
                        )
                    ),

                    validators = listOf(
                        ElementValidator.TextLengthRange(1, 5000),
                        ElementValidator.IsVisible()
                    )
                ),

                // Like Count
                "like_count" to ElementLocator(
                    name = "like_count",

                    primaryStrategy = ElementFinderStrategy.ById(
                        "com.twitter.android:id/like_count"
                    ),

                    fallbackStrategies = listOf(
                        // Pattern: number or "K" or "M"
                        ElementFinderStrategy.ByTextPattern(
                            Regex("\\d+[KM]?")
                        ),

                        // Near heart icon
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.matches(Regex("\\d+[KM]?")) &&
                            // Parent or sibling has heart icon
                            (node.contentDescription?.contains("like", ignoreCase = true) == true ||
                             node.parent?.let { parent ->
                                 (0 until parent.childCount).any { i ->
                                     parent.getChild(i)?.contentDescription?.contains("like", ignoreCase = true) == true
                                 }
                             } ?: false)
                        },

                        // By content description
                        ElementFinderStrategy.ByContentDescription(
                            "like",
                            exactMatch = false
                        )
                    )
                ),

                // Retweet Count
                "retweet_count" to ElementLocator(
                    name = "retweet_count",

                    primaryStrategy = ElementFinderStrategy.ById(
                        "com.twitter.android:id/retweet_count"
                    ),

                    fallbackStrategies = listOf(
                        // Near retweet icon (content description)
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.matches(Regex("\\d+[KM]?")) &&
                            (node.contentDescription?.contains("retweet", ignoreCase = true) == true ||
                             node.parent?.let { parent ->
                                 (0 until parent.childCount).any { i ->
                                     parent.getChild(i)?.contentDescription?.contains("retweet", ignoreCase = true) == true
                                 }
                             } ?: false)
                        }
                    )
                ),

                // Timestamp
                "timestamp" to ElementLocator(
                    name = "timestamp",

                    primaryStrategy = ElementFinderStrategy.ById(
                        "com.twitter.android:id/timestamp"
                    ),

                    fallbackStrategies = listOf(
                        // Pattern: "5m", "2h", "1d", "Mar 15"
                        ElementFinderStrategy.ByTextPattern(
                            Regex("(\\d+[smhd]|[A-Z][a-z]{2} \\d+)")
                        ),

                        // Small gray text (typical timestamp style)
                        ElementFinderStrategy.Custom { node ->
                            val text = node.text?.toString() ?: ""
                            text.matches(Regex("\\d+[smhd]")) &&
                            node.className?.contains("TextView") == true
                            // Could also check text color if needed
                        }
                    )
                )
            ),

            // Capture rules
            captureRules = listOf(
                // Must have username and tweet text
                CaptureRule.RequireElement("username"),
                CaptureRule.RequireElement("tweet_text"),

                // Only capture if content changed
                CaptureRule.OnlyIfChanged(
                    listOf("username", "tweet_text", "timestamp")
                ),

                // Don't capture same tweet within 5 minutes
                CaptureRule.SkipIfPreviouslyCaptured(
                    lookbackMs = 300000
                )
            ),

            // Don't capture more than once per 2 seconds
            debounceMs = 2000
        )
    }

    private fun createProfileConfig(): ScreenCaptureConfig {
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    activityPattern = Regex(".*ProfileActivity.*")
                ),
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Following", exactMatch = false)
                )
            ),

            dataType = DataType.PROFILE,

            elements = mapOf(
                "username" to ElementLocator(
                    name = "username",
                    primaryStrategy = ElementFinderStrategy.ById("com.twitter.android:id/username"),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.ByTextPattern(Regex("@[a-zA-Z0-9_]{1,15}"))
                    )
                ),

                "follower_count" to ElementLocator(
                    name = "follower_count",
                    primaryStrategy = ElementFinderStrategy.ByText("Followers", exactMatch = false),
                    fallbackStrategies = listOf(
                        ElementFinderStrategy.Custom { node ->
                            node.text?.toString()?.contains("Followers") == true ||
                            node.contentDescription?.contains("Followers") == true
                        }
                    )
                )

                // Add more profile fields...
            ),

            debounceMs = 5000
        )
    }

    private fun createTrendsConfig(): ScreenCaptureConfig {
        // Similar pattern for trends...
        return ScreenCaptureConfig(
            screenIdentifiers = listOf(
                ScreenIdentifier(
                    hasElement = ElementFinderStrategy.ByText("Trending", exactMatch = false)
                )
            ),
            dataType = DataType.INTERACTION,
            elements = mapOf(
                // Define trend elements...
            )
        )
    }
}

// Extension for custom validator
private fun ElementValidator.Companion.Custom(
    predicate: (android.view.accessibility.AccessibilityNodeInfo) -> Boolean
): ElementValidator {
    // This would need to be added to the ElementValidator sealed class
    // For now, use existing validators
    return ElementValidator.IsVisible()  // Placeholder
}
```

## Step 4: Register Configuration

In `DataCaptureAccessibilityService.kt`:

```kotlin
private fun loadConfigurations() {
    // Existing configs
    val instagramConfig = createInstagramConfig()
    appConfigs[instagramConfig.appPackage] = instagramConfig

    val amazonConfig = createAmazonConfig()
    appConfigs[amazonConfig.appPackage] = amazonConfig

    // Add Twitter config
    val twitterConfig = TwitterConfig.getConfig()
    appConfigs[twitterConfig.appPackage] = twitterConfig

    Timber.i("Loaded ${appConfigs.size} app configurations")
}
```

## Step 5: Update Accessibility Service Config

In `res/xml/accessibility_service_config.xml`:

```xml
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    ...
    android:packageNames="com.instagram.android,com.amazon.mShop.android.shopping,com.twitter.android" />
```

## Step 6: Test and Iterate

### Initial Test
```bash
# Build and install
./gradlew installDebug

# Enable service
# Settings → Accessibility → Data Capture Service → Enable

# Open Twitter and check logs
adb logcat -c && adb logcat | grep "DataCapture\|Twitter"
```

### Debug Element Finding
Add temporary debug output:

```kotlin
// In TwitterConfig, add this as first fallback:
ElementFinderStrategy.Custom { node ->
    // Log the node tree
    NodeUtils.printNodeTree(node, maxDepth = 2)
    false  // Don't match, just log
}
```

### Common Issues and Solutions

**Issue**: No captures happening
```kotlin
// Solution: Add more liberal screen identifiers
ScreenIdentifier(
    hasText = "Tweet"  // Very general
)
```

**Issue**: Wrong elements captured
```kotlin
// Solution: Add stricter validators
validators = listOf(
    ElementValidator.HasParent(
        strategy = ByClassName("ExpectedParentClass")
    )
)
```

**Issue**: Low confidence scores
```kotlin
// Solution: Add more fallback strategies
// Aim for 3-5 fallbacks per important element
```

## Step 7: Monitor and Improve

### Check Confidence Scores
```kotlin
// In DataStorage, add logging:
if (data.confidence < 0.7) {
    Timber.w("Low confidence for ${data.sourceApp}: ${data.confidence}")
    Timber.w("Captured fields: ${data.content.keys}")
    Timber.w("Missing fields: ${expectedFields - data.content.keys}")
}
```

### A/B Test Strategies
```kotlin
// Try different strategy orders
// Monitor which ones succeed most often
// Reorder based on success rate
```

### Update for App Changes
When Twitter updates:
1. Check if captures still work
2. If not, add new ID as primary
3. Move old ID to fallback
4. Add new patterns if needed

## Best Practices Applied

✅ **Multiple fallbacks** (3-5 per element)
✅ **Validators** (ensure correctness)
✅ **Capture rules** (prevent duplicates)
✅ **Debouncing** (rate limiting)
✅ **Logging** (debugging)
✅ **Confidence tracking** (quality monitoring)

## Complete Checklist

- [ ] Identify target app package name
- [ ] Map out screens and data to capture
- [ ] Inspect UI with Layout Inspector
- [ ] Create config file with AppCaptureConfig
- [ ] Define ScreenCaptureConfigs with identifiers
- [ ] Create ElementLocators with multiple fallbacks
- [ ] Add validators for each element
- [ ] Define capture rules
- [ ] Register config in service
- [ ] Update accessibility service XML
- [ ] Build and install
- [ ] Enable accessibility service
- [ ] Test with real app
- [ ] Check logs and debug
- [ ] Iterate and improve
- [ ] Monitor confidence scores
- [ ] Update as app changes
