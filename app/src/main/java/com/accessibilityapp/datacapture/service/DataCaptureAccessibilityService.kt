package com.accessibilityapp.datacapture.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.accessibilityapp.datacapture.core.CaptureEngine
import com.accessibilityapp.datacapture.core.ScreenDetector
import com.accessibilityapp.datacapture.model.AppCaptureConfig
import com.accessibilityapp.datacapture.model.CapturedData
import com.accessibilityapp.datacapture.storage.DataStorage
import kotlinx.coroutines.*
import timber.log.Timber

/**
 * Main accessibility service for capturing data
 */
class DataCaptureAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val captureEngine = CaptureEngine()
    private val screenDetector = ScreenDetector()
    private val dataStorage = DataStorage()

    private val appConfigs = mutableMapOf<String, AppCaptureConfig>()
    private var isRunning = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        Timber.plant(Timber.DebugTree())
        Timber.i("DataCaptureAccessibilityService connected")

        isRunning = true

        // Load configurations
        loadConfigurations()

        // Start periodic cleanup
        startPeriodicCleanup()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isRunning || event == null) return

        // Only process relevant events
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                processEvent(event)
            }
        }
    }

    private fun processEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return

        // Check if we have a configuration for this app
        val config = appConfigs[packageName]
        if (config == null) {
            Timber.v("No configuration for package: $packageName")
            return
        }

        // Process asynchronously to avoid blocking
        serviceScope.launch {
            try {
                processEventAsync(event, config)
            } catch (e: Exception) {
                Timber.e(e, "Error processing event")
            }
        }
    }

    private suspend fun processEventAsync(event: AccessibilityEvent, config: AppCaptureConfig) {
        withContext(Dispatchers.Default) {
            val rootNode = rootInActiveWindow ?: return@withContext

            try {
                // Detect current screen
                val screenConfig = screenDetector.detectScreen(event, rootNode, config)
                if (screenConfig == null) {
                    Timber.v("Could not detect screen for ${config.appName}")
                    return@withContext
                }

                // Capture data
                val capturedData = captureEngine.captureData(
                    rootNode = rootNode,
                    config = screenConfig,
                    appPackage = config.appPackage
                )

                if (capturedData != null) {
                    // Store captured data
                    storeData(capturedData)

                    // Notify listeners
                    notifyDataCaptured(capturedData)
                }
            } catch (e: Exception) {
                Timber.e(e, "Error in async event processing")
            } finally {
                // Always recycle the node to prevent memory leaks
                try {
                    rootNode.recycle()
                } catch (e: Exception) {
                    Timber.e(e, "Error recycling root node")
                }
            }
        }
    }

    private fun storeData(data: CapturedData) {
        serviceScope.launch {
            try {
                dataStorage.save(data)
                Timber.d("Stored captured data: ${data.dataType} from ${data.sourceApp}")
            } catch (e: Exception) {
                Timber.e(e, "Error storing data")
            }
        }
    }

    private fun notifyDataCaptured(data: CapturedData) {
        // TODO: Implement notification mechanism (broadcast, callback, etc.)
        Timber.i("Data captured: ${data.dataType} from ${data.sourceApp}")
    }

    private fun loadConfigurations() {
        // Load Instagram configuration
        val instagramConfig = createInstagramConfig()
        appConfigs[instagramConfig.appPackage] = instagramConfig

        // Load Amazon configuration
        val amazonConfig = createAmazonConfig()
        appConfigs[amazonConfig.appPackage] = amazonConfig

        Timber.i("Loaded ${appConfigs.size} app configurations")
    }

    private fun startPeriodicCleanup() {
        serviceScope.launch {
            while (isRunning) {
                delay(3600000) // 1 hour
                try {
                    captureEngine.cleanHistory()
                    dataStorage.cleanOldData()
                    Timber.d("Completed periodic cleanup")
                } catch (e: Exception) {
                    Timber.e(e, "Error in periodic cleanup")
                }
            }
        }
    }

    override fun onInterrupt() {
        Timber.w("Service interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        serviceScope.cancel()
        Timber.i("DataCaptureAccessibilityService destroyed")
    }

    // These will be implemented in the configuration files
    private fun createInstagramConfig(): AppCaptureConfig {
        return com.accessibilityapp.datacapture.config.InstagramConfig.getConfig()
    }

    private fun createAmazonConfig(): AppCaptureConfig {
        return com.accessibilityapp.datacapture.config.AmazonConfig.getConfig()
    }
}
