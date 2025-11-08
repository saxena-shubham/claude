# Quick Start Guide

## Installation

1. **Clone and Build**
```bash
git clone <repository-url>
cd AccessibilityDataCapture
./gradlew build
```

2. **Install on Device**
```bash
./gradlew installDebug
```

## Setup

### 1. Enable Accessibility Service

1. Open Settings on your Android device
2. Go to **Accessibility**
3. Find **Data Capture Service** in the list
4. Toggle it **ON**
5. Confirm the permission dialog

### 2. Verify Service is Running

```bash
adb shell settings get secure enabled_accessibility_services
```

Should include: `com.accessibilityapp.datacapture/.service.DataCaptureAccessibilityService`

## Usage

The service runs automatically in the background once enabled. It will capture data from:
- Instagram (posts, profiles, stories, products)
- Amazon (products, search results, cart)

### View Logs

```bash
# View all logs
adb logcat | grep DataCapture

# View only important logs
adb logcat *:E DataCapture:I

# Clear logs and start fresh
adb logcat -c && adb logcat | grep DataCapture
```

### Check Captured Data

Data is stored in the app's private storage. To retrieve:

```bash
adb shell run-as com.accessibilityapp.datacapture ls files/
adb shell run-as com.accessibilityapp.datacapture cat files/com.instagram.android/filename.json
```

## Customization

### Add a New App

1. **Create Config File**: `config/YourAppConfig.kt`

```kotlin
package com.accessibilityapp.datacapture.config

import com.accessibilityapp.datacapture.model.*

object YourAppConfig {
    fun getConfig(): AppCaptureConfig {
        return AppCaptureConfig(
            appPackage = "com.yourapp.package",
            appName = "Your App",
            screens = mapOf(
                "screen_name" to ScreenCaptureConfig(
                    screenIdentifiers = listOf(
                        ScreenIdentifier(
                            activityPattern = Regex(".*YourActivity.*")
                        )
                    ),
                    dataType = DataType.PRODUCT, // or POST, PROFILE, etc.
                    elements = mapOf(
                        "field_name" to ElementLocator(
                            name = "field_name",
                            primaryStrategy = ElementFinderStrategy.ById(
                                "com.yourapp.package:id/element_id"
                            ),
                            fallbackStrategies = listOf(
                                ElementFinderStrategy.ByText("search text"),
                                ElementFinderStrategy.ByClassName("TextView")
                            )
                        )
                    )
                )
            )
        )
    }
}
```

2. **Register Config**: In `DataCaptureAccessibilityService.kt`

```kotlin
private fun loadConfigurations() {
    // ... existing configs ...

    val yourAppConfig = YourAppConfig.getConfig()
    appConfigs[yourAppConfig.appPackage] = yourAppConfig
}
```

3. **Update Manifest**: In `accessibility_service_config.xml`

```xml
android:packageNames="com.instagram.android,com.amazon.mShop.android.shopping,com.yourapp.package"
```

### Finding Element IDs

Use Android Studio's Layout Inspector:

1. Open Android Studio
2. Connect device
3. Run target app
4. **Tools → Layout Inspector**
5. Select your app process
6. Click on elements to see their IDs and properties

Or use `uiautomatorviewer`:

```bash
# Capture UI hierarchy
adb shell uiautomator dump
adb pull /sdcard/window_dump.xml

# Open with uiautomatorviewer
$ANDROID_HOME/tools/bin/uiautomatorviewer window_dump.xml
```

### Debug Node Tree

Add this to your config temporarily:

```kotlin
ElementFinderStrategy.Custom { node ->
    NodeUtils.printNodeTree(node, maxDepth = 3)
    false // Return false to keep searching
}
```

Then check logs:
```bash
adb logcat | grep "DataCapture\|RobustElementFinder"
```

## Testing

### Test Individual Screens

1. Open the target app
2. Navigate to the screen you want to capture
3. Check logs for capture events
4. Verify captured data

### Test Fallback Strategies

1. Temporarily disable primary strategy
2. Verify fallback strategies work
3. Re-enable primary strategy

### Test UI Changes

1. Use different app versions
2. Verify captures still work
3. Add more fallbacks if needed

## Common Issues

### Service Not Starting

**Problem**: Service doesn't appear in Accessibility settings

**Solution**:
- Verify `AndroidManifest.xml` is correct
- Check `accessibility_service_config.xml` exists in `res/xml/`
- Rebuild and reinstall: `./gradlew clean installDebug`

### No Data Captured

**Problem**: Service is enabled but no data is captured

**Solution**:
1. Check package name matches: `adb shell dumpsys window | grep -i currentfocus`
2. View logs: `adb logcat | grep DataCapture`
3. Verify screen detection is working
4. Use `NodeUtils.printNodeTree()` to debug

### Low Confidence Scores

**Problem**: Data captured but confidence is low (< 0.7)

**Solution**:
1. Add more fallback strategies
2. Improve validators
3. Check if elements are consistently found

### Memory Issues

**Problem**: App crashes or becomes slow

**Solution**:
- Ensure nodes are recycled: `NodeUtils.recycleNode()`
- Increase debounce times
- Reduce number of simultaneous captures

## Performance Tips

1. **Use appropriate debounce times**
   - Fast content: 1-2 seconds
   - Slow content: 3-5 seconds

2. **Limit capture depth**
   - Use `maxDepth` in `getAllText()`
   - Don't traverse entire tree unnecessarily

3. **Clean old data**
   - Implement automatic cleanup
   - Use `DataStorage.cleanOldData()`

4. **Optimize screen detection**
   - Use specific activity patterns
   - Check for unique elements
   - Avoid expensive operations

## Next Steps

1. **Review captured data format**
2. **Implement data export/upload**
3. **Add user consent flows**
4. **Implement data encryption**
5. **Add analytics and monitoring**
6. **Create user-facing UI**
7. **Add configuration management**

## Resources

- [Android Accessibility Services](https://developer.android.com/guide/topics/ui/accessibility/service)
- [AccessibilityNodeInfo API](https://developer.android.com/reference/android/view/accessibility/AccessibilityNodeInfo)
- [Testing Accessibility Services](https://developer.android.com/guide/topics/ui/accessibility/testing)

## Support

For issues or questions:
1. Check the main README.md
2. Review logs with `adb logcat`
3. Use Layout Inspector to debug
4. Check existing configurations for examples
