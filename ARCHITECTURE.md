# Architecture Deep Dive

## Overview

This accessibility service is designed with robustness and maintainability as core principles. It uses a layered architecture with clear separation of concerns.

## Core Components

### 1. Service Layer

**DataCaptureAccessibilityService**
- Entry point for accessibility events
- Manages service lifecycle
- Coordinates between components
- Handles async processing with coroutines

```kotlin
AccessibilityEvent → Service → ScreenDetector → CaptureEngine → DataStorage
```

### 2. Detection Layer

**ScreenDetector**
- Identifies current screen using multiple signals
- Matches against configured screen identifiers
- Returns appropriate ScreenCaptureConfig

**Strategy**: Uses composite identification:
- Activity name patterns
- Unique UI elements
- Window titles
- Text presence

### 3. Capture Layer

**CaptureEngine**
- Orchestrates data extraction
- Manages capture history
- Enforces capture rules
- Calculates confidence scores

**RobustElementFinder**
- Multi-strategy element location
- Fallback mechanism
- Element validation
- Tree traversal

### 4. Storage Layer

**DataStorage**
- JSON-based file storage
- Thread-safe operations
- Automatic cleanup
- Retrieval APIs

## Element Finding Strategy

### Strategy Pattern Implementation

```
ElementLocator
├── Primary Strategy (fastest, most specific)
├── Fallback Strategy 1 (alternative approach)
├── Fallback Strategy 2 (more general)
└── Fallback Strategy N (last resort)
```

### Strategy Types & Use Cases

| Strategy Type | Use Case | Resilience | Speed |
|--------------|----------|------------|-------|
| ById | Known stable IDs | Low | Fast |
| ByText | Visible text that rarely changes | Medium | Medium |
| ByTextPattern | Text with variable parts | Medium | Medium |
| ByContentDescription | A11y descriptions | Medium | Medium |
| ByClassName | Element types | Medium | Fast |
| ByViewIdPattern | ID patterns across versions | Medium-High | Medium |
| ByHierarchy | Structural position | High | Slow |
| Composite | Multiple conditions | High | Slow |
| Custom | Complex logic | Highest | Variable |

### Fallback Chain Example

```kotlin
ElementLocator(
    name = "price",
    // Try 1: Specific ID (fast, fragile)
    primaryStrategy = ById("price_text"),

    fallbackStrategies = listOf(
        // Try 2: Price pattern (medium speed, medium resilience)
        ByTextPattern(Regex("\\$\\s*[\\d,]+\\.\\d{2}")),

        // Try 3: Any ID containing "price" (broader match)
        ByViewIdPattern(Regex(".*price.*")),

        // Try 4: Custom logic (slowest, most resilient)
        Custom { node ->
            val text = node.text?.toString() ?: ""
            (text.contains("$") || text.contains("₹")) &&
            text.matches(Regex(".*\\d+\\.\\d{2}.*"))
        }
    )
)
```

## Validation System

### Element Validators

Validators ensure that found elements are actually correct:

```kotlin
validators = listOf(
    // Ensure element is visible
    ElementValidator.IsVisible(checkAlpha = true),

    // Ensure text length is reasonable
    ElementValidator.TextLengthRange(min = 5, max = 100),

    // Ensure element has expected children
    ElementValidator.HasMinChildren(count = 2),

    // Ensure element has specific parent
    ElementValidator.HasParent(
        strategy = ByClassName("LinearLayout")
    )
)
```

### Validation Flow

```
Element Found → Run Validators → All Pass? → Return Element
                                   ↓
                                  Fail
                                   ↓
                          Try Next Strategy
```

## Capture Rules System

### Rule Types

**1. RequireElement**
- Capture only if specific field is present
- Use for essential data points

```kotlin
CaptureRule.RequireElement("product_title")
```

**2. RequireMinElements**
- Capture only if minimum fields found
- Ensures data completeness

```kotlin
CaptureRule.RequireMinElements(count = 3)
```

**3. SkipIfPreviouslyCaptured**
- Prevent duplicates within timeframe
- Reduces storage and processing

```kotlin
CaptureRule.SkipIfPreviouslyCaptured(lookbackMs = 60000)
```

**4. OnlyIfChanged**
- Capture only when specific fields change
- Useful for feeds and dynamic content

```kotlin
CaptureRule.OnlyIfChanged(listOf("title", "price"))
```

## Confidence Scoring

### Calculation

```kotlin
confidence = (successful_captures + 0.5 * failed_captures) / total_fields
```

### Interpretation

| Score | Meaning | Action |
|-------|---------|--------|
| 1.0 | Perfect capture | None |
| 0.8-0.99 | Good capture | Monitor |
| 0.5-0.79 | Partial capture | Review fallbacks |
| < 0.5 | Poor capture | Add strategies |

### Usage

```kotlin
if (capturedData.confidence < 0.5) {
    Timber.w("Low confidence capture: ${capturedData.confidence}")
    // Maybe discard or flag for review
}
```

## Memory Management

### Node Recycling

AccessibilityNodeInfo objects must be recycled:

```kotlin
try {
    val rootNode = rootInActiveWindow
    // Use rootNode...
} finally {
    rootNode?.recycle()
}
```

### Snapshot Pattern

For data that needs to persist:

```kotlin
val snapshot = NodeUtils.createNodeSnapshot(node)
// snapshot can be used after node is recycled
```

## Concurrency Model

### Coroutine Scopes

```kotlin
ServiceScope (SupervisorJob)
├── Event Processing (Default dispatcher)
├── Data Storage (IO dispatcher)
└── Periodic Cleanup (Default dispatcher)
```

### Thread Safety

- **Mutex** for storage operations
- **Immutable** data models
- **Thread-safe** collections for history

## Performance Optimizations

### 1. Debouncing

Prevents excessive processing:

```kotlin
debounceMs = 2000  // Max 1 capture per 2 seconds
```

### 2. Lazy Evaluation

Only process when needed:

```kotlin
// Only detect screen if event is relevant
if (event.eventType == TYPE_WINDOW_STATE_CHANGED) {
    detectScreen(event)
}
```

### 3. Early Exit

Fail fast when possible:

```kotlin
if (rootNode == null) return null  // Exit immediately
```

### 4. Caching

Reuse expensive computations:

```kotlin
private val captureHistory = mutableMapOf<String, CaptureHistoryEntry>()
```

## Error Handling Strategy

### Levels of Resilience

**1. Try-Catch at Operation Level**
```kotlin
try {
    val element = findElement(...)
} catch (e: Exception) {
    Timber.e(e, "Error finding element")
    null  // Return null, try fallback
}
```

**2. Graceful Degradation**
```kotlin
// Some fields missing? Still capture what we can
if (capturedFields.isEmpty()) return null
return CapturedData(content = capturedFields, confidence = score)
```

**3. Service-Level Protection**
```kotlin
serviceScope.launch {
    try {
        processEvent(event)
    } catch (e: Exception) {
        Timber.e(e, "Error processing event")
        // Service continues running
    }
}
```

## Configuration Design

### Hierarchical Structure

```
AppCaptureConfig
└── Map<String, ScreenCaptureConfig>
    └── ScreenCaptureConfig
        ├── Screen Identifiers (how to detect)
        ├── Data Type (what it is)
        ├── Elements (what to capture)
        │   └── Map<String, ElementLocator>
        │       └── ElementLocator
        │           ├── Primary Strategy
        │           ├── Fallback Strategies
        │           └── Validators
        └── Capture Rules (when to capture)
```

### Benefits

- **Separation**: Each app/screen isolated
- **Reusability**: Strategies can be shared
- **Testability**: Each component testable independently
- **Maintainability**: Easy to update individual configs

## Extension Points

### Adding New Strategy Types

```kotlin
sealed class ElementFinderStrategy {
    // ... existing strategies ...

    data class YourNewStrategy(
        val param: String
    ) : ElementFinderStrategy()
}
```

Then implement in `RobustElementFinder`:

```kotlin
when (strategy) {
    // ... existing cases ...
    is ElementFinderStrategy.YourNewStrategy -> {
        findWithYourNewStrategy(node, strategy.param)
    }
}
```

### Adding New Validators

```kotlin
sealed class ElementValidator {
    // ... existing validators ...

    data class YourValidator(
        val param: String
    ) : ElementValidator()
}
```

### Adding New Capture Rules

```kotlin
sealed class CaptureRule {
    // ... existing rules ...

    data class YourRule(
        val param: String
    ) : CaptureRule()
}
```

## Testing Strategy

### Unit Tests

- Test individual strategies
- Test validators
- Test capture rules
- Test confidence scoring

### Integration Tests

- Test full capture flow
- Test screen detection
- Test fallback chains

### UI Tests

- Test with real apps
- Test with different app versions
- Test UI variations

## Future Enhancements

### 1. Machine Learning

Use ML to:
- Learn element patterns
- Adapt strategies automatically
- Predict UI changes

### 2. Cloud Configuration

- Download configs from server
- A/B test strategies
- Update without app release

### 3. Visual Recognition

- OCR for text extraction
- Image-based element detection
- Screenshot analysis

### 4. Real-time Monitoring

- Dashboard for capture stats
- Alerts for low confidence
- Strategy effectiveness metrics

## Best Practices Summary

1. ✅ **Always use multiple fallback strategies**
2. ✅ **Validate found elements**
3. ✅ **Implement appropriate capture rules**
4. ✅ **Use debouncing**
5. ✅ **Calculate and monitor confidence**
6. ✅ **Recycle nodes properly**
7. ✅ **Handle errors gracefully**
8. ✅ **Log extensively**
9. ✅ **Test with multiple app versions**
10. ✅ **Keep configs updated**
