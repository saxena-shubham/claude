package com.accessibilityapp.datacapture.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.accessibilityapp.datacapture.service.DataCaptureAccessibilityService
import timber.log.Timber

/**
 * Main activity for the data capture app
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Timber for logging
        if (!Timber.forest().any { it is Timber.DebugTree }) {
            Timber.plant(Timber.DebugTree())
        }

        Timber.i("MainActivity created")

        // Check if accessibility service is enabled
        if (!isAccessibilityServiceEnabled()) {
            Toast.makeText(
                this,
                "Please enable the Data Capture accessibility service",
                Toast.LENGTH_LONG
            ).show()

            // Open accessibility settings
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        } else {
            Toast.makeText(
                this,
                "Data Capture service is running",
                Toast.LENGTH_SHORT
            ).show()
        }

        // For now, finish the activity after showing the message
        // In production, you might want to show a UI with status, settings, etc.
        finish()
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val serviceName = "${packageName}/${DataCaptureAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        return enabledServices.split(":")
            .any { it.equals(serviceName, ignoreCase = true) }
    }
}
