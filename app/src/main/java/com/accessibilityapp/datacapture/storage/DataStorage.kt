package com.accessibilityapp.datacapture.storage

import com.accessibilityapp.datacapture.model.CapturedData
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

/**
 * Simple file-based storage for captured data
 * In production, you might want to use Room database
 */
class DataStorage {
    private val mutex = Mutex()
    private val json = Json { prettyPrint = true }

    // This would be initialized with app context in production
    private var storageDir: File? = null

    fun initialize(storageDir: File) {
        this.storageDir = storageDir
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
    }

    suspend fun save(data: CapturedData) = mutex.withLock {
        try {
            val dir = storageDir ?: run {
                Timber.w("Storage not initialized")
                return@withLock
            }

            val appDir = File(dir, data.sourceApp)
            if (!appDir.exists()) {
                appDir.mkdirs()
            }

            val filename = "${data.timestamp}_${data.id}.json"
            val file = File(appDir, filename)

            val jsonString = json.encodeToString(data)
            file.writeText(jsonString)

            Timber.d("Saved data to: ${file.absolutePath}")
        } catch (e: Exception) {
            Timber.e(e, "Error saving data")
        }
    }

    suspend fun getAll(appPackage: String? = null): List<CapturedData> = mutex.withLock {
        val results = mutableListOf<CapturedData>()

        try {
            val dir = storageDir ?: return@withLock results

            val dirsToScan = if (appPackage != null) {
                listOf(File(dir, appPackage))
            } else {
                dir.listFiles()?.toList() ?: emptyList()
            }

            for (appDir in dirsToScan) {
                if (!appDir.isDirectory) continue

                appDir.listFiles()?.forEach { file ->
                    if (file.extension == "json") {
                        try {
                            val jsonString = file.readText()
                            val data = json.decodeFromString<CapturedData>(jsonString)
                            results.add(data)
                        } catch (e: Exception) {
                            Timber.e(e, "Error reading file: ${file.name}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error getting data")
        }

        return@withLock results
    }

    suspend fun cleanOldData(maxAgeMs: Long = 7 * 24 * 3600000L) = mutex.withLock {
        // 7 days default
        try {
            val dir = storageDir ?: return@withLock
            val cutoffTime = System.currentTimeMillis() - maxAgeMs

            var deletedCount = 0

            dir.listFiles()?.forEach { appDir ->
                if (!appDir.isDirectory) return@forEach

                appDir.listFiles()?.forEach { file ->
                    if (file.lastModified() < cutoffTime) {
                        if (file.delete()) {
                            deletedCount++
                        }
                    }
                }
            }

            Timber.i("Cleaned $deletedCount old data files")
        } catch (e: Exception) {
            Timber.e(e, "Error cleaning old data")
        }
    }
}
