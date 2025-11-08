# Android Accessibility Data Capture Service

A robust, generalized Android accessibility service for capturing data from various apps like Instagram, Amazon, etc. This service uses multiple fallback strategies to handle UI changes and maintain reliability.

## Key Features

### 🎯 Robust Element Finding
- **Multiple Fallback Strategies**: Each element has primary + multiple fallback search strategies
- **Strategy Types**:
  - By Resource ID
  - By Text (exact or fuzzy matching)
  - By Text Pattern (Regex)
  - By Content Description
  - By Class Name
  - By View ID Pattern
  - By Hierarchy Path
  - Composite (multiple conditions)
  - Custom predicates

### 🔄 Adaptive Capture
- **Element Validators**: Ensures found elements are correct before capture
- **Fuzzy Text Matching**: Uses Levenshtein distance for similarity matching
- **Pattern Matching**: Regex-based patterns for flexible element detection
- **Hierarchy-based Search**: Fallback to structural position when IDs change

### 📊 Smart Data Collection
- **Debouncing**: Prevents duplicate captures
- **Confidence Scoring**: Each capture has a confidence score
- **Capture Rules**: Configurable rules for when to capture
- **Change Detection**: Only capture when data actually changes

### 🛡️ Error Resilience
- **Graceful Degradation**: Continues working even if some elements aren't found
- **Memory Management**: Proper node recycling to prevent leaks
- **Exception Handling**: Comprehensive error handling throughout

## Architecture

```
┌─────────────────────────────────────────┐
│   DataCaptureAccessibilityService       │
│   (Main Service)                        │
└───────────┬─────────────────────────────┘
            │
            ├──► ScreenDetector
            │    (Identifies current screen)
            │
            ├──► CaptureEngine
            │    (Orchestrates data capture)
            │    │
            │    └──► RobustElementFinder
            │         (Multi-strategy element finding)
            │
            └──► DataStorage
                 (Stores captured data)
```

## Configuration System

Each app has a configuration that defines:

### 1. App Capture Config
```kotlin
AppCaptureConfig(
    appPackage = "com.instagram.android",
    appName = "Instagram",
    screens = mapOf(...)
)
```

### 2. Screen Capture Config
```kotlin
ScreenCaptureConfig(
    screenIdentifiers = [...], // How to identify this screen
    dataType = DataType.POST,  // What type of data
    elements = mapOf(...),     // What to capture
    captureRules = [...],      // When to capture
    debounceMs = 2000         // Min time between captures
)
```

### 3. Element Locator
```kotlin
ElementLocator(
    name = "username",
    primaryStrategy = ElementFinderStrategy.ById("id"),
    fallbackStrategies = [
        ElementFinderStrategy.ByText("pattern"),
        ElementFinderStrategy.ByHierarchy([...]),
        ElementFinderStrategy.Custom { ... }
    ],
    validators = [...]
)
```

## Example: Instagram Post Capture

The Instagram configuration shows how to handle UI changes:

```kotlin
"username" to ElementLocator(
    name = "username",
    // Primary: Try by ID first
    primaryStrategy = ElementFinderStrategy.ById(
        "com.instagram.android:id/row_feed_photo_profile_name"
    ),
    // Fallbacks if ID changes
    fallbackStrategies = listOf(
        // Fallback 1: Username pattern
        ElementFinderStrategy.ByTextPattern(Regex("^[a-zA-Z0-9._]{1,30}$")),

        // Fallback 2: Position in hierarchy
        ElementFinderStrategy.ByHierarchy(
            listOf(
                HierarchyLevel(className = "FrameLayout"),
                HierarchyLevel(className = "LinearLayout"),
                HierarchyLevel(className = "TextView", index = 0)
            )
        ),

        // Fallback 3: Clickable text near profile
        ElementFinderStrategy.Composite(
            strategies = listOf(
                ElementFinderStrategy.ByClassName("TextView"),
                ElementFinderStrategy.Custom { node ->
                    node.isClickable && (node.text?.length ?: 0) in 1..30
                }
            ),
            requireAll = true
        )
    ),
    // Validate found element
    validators = listOf(
        ElementValidator.TextLengthRange(1, 30),
        ElementValidator.IsVisible()
    )
)
```

## Why This is Robust

### 1. **Handles ID Changes**
When Instagram updates and changes `row_feed_photo_profile_name` to something else:
- ✅ Primary strategy fails, but fallback #1 catches it using the username pattern
- ✅ If username pattern fails, fallback #2 uses hierarchy position
- ✅ If hierarchy changes, fallback #3 uses behavioral characteristics

### 2. **Handles UI Restructuring**
When the view hierarchy changes:
- ✅ Hierarchy-based strategies can be marked as `optional`
- ✅ Custom strategies look for characteristics, not structure
- ✅ Text pattern matching is structure-independent

### 3. **Handles Text Changes**
When button text changes from "Add to Cart" to "Add to Basket":
- ✅ Fuzzy text matching finds similar text
- ✅ Pattern matching catches variations
- ✅ Content description provides alternative

### 4. **Prevents False Captures**
- ✅ Validators ensure the right element was found
- ✅ Debouncing prevents duplicate captures
- ✅ Change detection only captures new data
- ✅ Confidence scoring indicates reliability

## Adding a New App

To add support for a new app:

1. Create a config file: `config/NewAppConfig.kt`

```kotlin
object NewAppConfig {
    fun getConfig(): AppCaptureConfig {
        return AppCaptureConfig(
            appPackage = "com.example.app",
            appName = "Example App",
            screens = mapOf(
                "main_screen" to ScreenCaptureConfig(
                    screenIdentifiers = [...],
                    dataType = DataType.PRODUCT,
                    elements = mapOf(
                        "field_name" to ElementLocator(
                            name = "field_name",
                            primaryStrategy = ElementFinderStrategy.ById("..."),
                            fallbackStrategies = [...]
                        )
                    )
                )
            )
        )
    }
}
```

2. Register in `DataCaptureAccessibilityService.kt`:

```kotlin
private fun loadConfigurations() {
    val newAppConfig = NewAppConfig.getConfig()
    appConfigs[newAppConfig.appPackage] = newAppConfig
}
```

3. Update `accessibility_service_config.xml`:

```xml
android:packageNames="...,com.example.app"
```

## Best Practices

### 1. Always Use Multiple Fallbacks
```kotlin
// ❌ Bad: Single strategy
primaryStrategy = ElementFinderStrategy.ById("id")

// ✅ Good: Multiple fallbacks
primaryStrategy = ElementFinderStrategy.ById("id"),
fallbackStrategies = listOf(
    ElementFinderStrategy.ByText("..."),
    ElementFinderStrategy.ByHierarchy([...]),
    ElementFinderStrategy.Custom { ... }
)
```

### 2. Use Validators
```kotlin
validators = listOf(
    ElementValidator.IsVisible(),
    ElementValidator.TextLengthRange(min, max),
    ElementValidator.HasMinChildren(count)
)
```

### 3. Use Appropriate Debouncing
```kotlin
// Fast-changing content (stories, feeds)
debounceMs = 1000

// Slower content (profiles, products)
debounceMs = 3000
```

### 4. Implement Capture Rules
```kotlin
captureRules = listOf(
    CaptureRule.RequireElement("essential_field"),
    CaptureRule.OnlyIfChanged(listOf("field1", "field2")),
    CaptureRule.SkipIfPreviouslyCaptured(lookbackMs = 60000)
)
```

## Testing Strategy

### 1. Test with Different App Versions
- Install different versions of target apps
- Verify fallback strategies work

### 2. Test UI Changes
- Manually modify element IDs in test scenarios
- Ensure fallbacks trigger correctly

### 3. Monitor Confidence Scores
- Low confidence indicates potential issues
- Review and add more fallback strategies

### 4. Check Logs
```bash
adb logcat | grep DataCapture
```

## Utilities

### TextMatcher
- `normalize()`: Normalizes text for comparison
- `similarity()`: Calculates string similarity (0.0-1.0)
- `fuzzyContains()`: Fuzzy text search
- `extractPrice()`: Extracts price from text
- `cleanText()`: Cleans and formats text

### NodeUtils
- `getTextSafe()`: Safely extract text from nodes
- `getAllText()`: Get all text from node tree
- `printNodeTree()`: Debug node hierarchy
- `isContainer()`: Check if node is a container
- `recycleNode()`: Prevent memory leaks

## Setup

1. **Enable Accessibility Service**:
   - Go to Settings → Accessibility
   - Find "Data Capture Service"
   - Enable it

2. **Grant Permissions**:
   - The service will request necessary permissions

3. **Configure Apps**:
   - Update `accessibility_service_config.xml` with app packages
   - Add app configurations in `loadConfigurations()`

## Data Storage

Captured data is stored as JSON files:
```
/data/app_storage/
  ├── com.instagram.android/
  │   ├── 1234567890_xyz.json
  │   └── 1234567891_abc.json
  └── com.amazon.mShop.android.shopping/
      └── 1234567892_def.json
```

Each file contains:
```json
{
  "id": "1234567890-1234",
  "timestamp": 1234567890000,
  "sourceApp": "com.instagram.android",
  "dataType": "POST",
  "content": {
    "username": "example_user",
    "post_caption": "Great photo!",
    "like_count": "1.2K likes"
  },
  "metadata": {
    "childCount": "15",
    "className": "android.widget.FrameLayout"
  },
  "confidence": 0.95
}
```

## Privacy & Ethics

⚠️ **Important**: This service captures data from other apps. Ensure:
- Users provide explicit consent
- Data is used only for authorized purposes
- Comply with privacy laws (GDPR, CCPA, etc.)
- Follow platform policies
- Implement data encryption and security

## Performance Considerations

- **Memory**: Proper node recycling prevents leaks
- **CPU**: Async processing prevents UI blocking
- **Battery**: Debouncing reduces unnecessary processing
- **Storage**: Automatic cleanup of old data

## Troubleshooting

### Service Not Capturing Data
1. Check accessibility service is enabled
2. Verify app package name in config
3. Check logs for errors: `adb logcat | grep DataCapture`
4. Use `NodeUtils.printNodeTree()` to inspect hierarchy

### Low Confidence Scores
1. Add more fallback strategies
2. Adjust validators
3. Check if UI has changed significantly

### Duplicate Captures
1. Increase `debounceMs`
2. Add `OnlyIfChanged` capture rule
3. Implement better screen detection

## License

[Add your license here]

## Contributing

Contributions welcome! Please ensure:
- New apps have multiple fallback strategies
- Code includes comprehensive error handling
- Configurations are well-documented
- Privacy considerations are addressed
