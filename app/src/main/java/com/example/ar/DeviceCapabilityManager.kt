package com.example.ar

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.model.ArSupportState
import com.example.core.model.DepthSupportState
import com.example.core.model.DeviceCapabilities
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session

/**
 * Checks real hardware & software ARCore capabilities at runtime without ever assuming support.
 * Guards ArCoreApk calls so devices/emulators without Google Play Store's install service do not
 * repeatedly trigger `E/ARCore-InstallService: Play Store install service could not be bound.`
 */
class DeviceCapabilityManager(private val context: Context) {

    @Volatile
    private var cachedArSupport: ArSupportState? = null

    fun checkCapabilities(
        existingSession: Session? = null,
        forceRefresh: Boolean = false
    ): DeviceCapabilities {
        val pm = context.packageManager
        val hasRearCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) ||
            pm.hasSystemFeature(PackageManager.FEATURE_CAMERA)
        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val arVersion = readArCoreVersionName()
        val playInstallServiceAvailable = isPlayStoreInstallServiceAvailable()

        val arSupport = if (!forceRefresh && cachedArSupport != null && arVersion == null) {
            cachedArSupport!!
        } else {
            checkArCoreAvailability(arVersion, playInstallServiceAvailable).also { result ->
                // Cache terminal states so navigation doesn't spam Play Store bind attempts
                if (result != ArSupportState.CHECKING) {
                    cachedArSupport = result
                }
            }
        }

        val depthSupport = if (existingSession != null) {
            DepthCapabilityManager.querySupport(existingSession)
        } else if (arSupport == ArSupportState.SUPPORTED_INSTALLED && cameraGranted && hasRearCamera) {
            probeDepthSupportSafely()
        } else {
            DepthSupportState.UNKNOWN
        }

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val glEsVersion = activityManager?.deviceConfigurationInfo?.glEsVersion ?: "Unknown"

        val notes = buildList {
            if (!hasRearCamera) {
                add("No compatible rear camera detected on this device.")
            }
            if (arVersion == null && !playInstallServiceAvailable) {
                add("Google Play Store install service is unavailable in this environment, so ARCore cannot be installed or verified here.")
            }
            when (arSupport) {
                ArSupportState.SUPPORTED_INSTALLED -> {
                    add("Google Play Services for AR is installed and ready.")
                }
                ArSupportState.SUPPORTED_NOT_INSTALLED -> {
                    add("Device supports ARCore, but Google Play Services for AR needs to be installed.")
                }
                ArSupportState.SUPPORTED_APK_TOO_OLD -> {
                    add("Google Play Services for AR needs an update for stable tracking.")
                }
                ArSupportState.UNSUPPORTED_DEVICE -> {
                    add("This device or emulator is not ready for ARCore. Camera-based AR measuring is unavailable here, though Unit Converter and saved History still work offline.")
                }
                ArSupportState.CHECKING -> {
                    add("Checking ARCore availability with Google Play Services…")
                }
                ArSupportState.UNKNOWN_ERROR -> {
                    add("Could not verify ARCore availability. Ensure Google Play Services is enabled and try again.")
                }
            }
            when (depthSupport) {
                DepthSupportState.SUPPORTED_AUTOMATIC -> {
                    add("ARCore Depth API is supported for enhanced point placement on textured surfaces.")
                }
                DepthSupportState.UNAVAILABLE_FALLBACK_PLANES -> {
                    add("Depth API is unavailable on this device. Standard ARCore plane detection will be used as fallback.")
                }
                DepthSupportState.UNKNOWN -> {
                    if (arSupport == ArSupportState.SUPPORTED_INSTALLED && !cameraGranted) {
                        add("Grant camera permission to detect Depth API availability.")
                    }
                }
            }
        }

        return DeviceCapabilities(
            arSupportState = arSupport,
            arCoreVersionName = arVersion,
            cameraPermissionGranted = cameraGranted,
            depthSupportState = depthSupport,
            deviceManufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            deviceModel = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            openGlEsVersion = glEsVersion,
            hasRearCamera = hasRearCamera,
            notes = notes
        )
    }

    private fun checkArCoreAvailability(
        arVersion: String?,
        playInstallServiceAvailable: Boolean
    ): ArSupportState {
        // Avoid binding to Play Store's InstallService when ARCore isn't installed and the service
        // cannot be resolved (common on emulators / de-Googled devices).
        if (arVersion == null && !playInstallServiceAvailable) {
            return ArSupportState.UNSUPPORTED_DEVICE
        }

        return runCatching {
            when (ArCoreApk.getInstance().checkAvailability(context)) {
                ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArSupportState.SUPPORTED_INSTALLED
                ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD -> ArSupportState.SUPPORTED_APK_TOO_OLD
                ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> ArSupportState.SUPPORTED_NOT_INSTALLED
                ArCoreApk.Availability.UNKNOWN_CHECKING -> {
                    if (arVersion != null) ArSupportState.SUPPORTED_INSTALLED else ArSupportState.CHECKING
                }
                ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> ArSupportState.UNSUPPORTED_DEVICE
                ArCoreApk.Availability.UNKNOWN_ERROR,
                ArCoreApk.Availability.UNKNOWN_TIMED_OUT -> ArSupportState.UNKNOWN_ERROR
            }
        }.getOrElse {
            ArSupportState.UNKNOWN_ERROR
        }
    }

    /**
     * Checks whether the Google Play Store install service that ARCore binds to actually exists
     * and is enabled on this device before invoking ArCoreApk APIs.
     */
    fun isPlayStoreInstallServiceAvailable(): Boolean {
        return runCatching {
            val playStoreEnabled = context.packageManager
                .getApplicationInfo("com.android.vending", 0)
                .enabled
            if (!playStoreEnabled) return false

            val intent = Intent(INSTALL_SERVICE_ACTION).apply {
                setPackage("com.android.vending")
            }
            @Suppress("DEPRECATION")
            val resolveInfo = context.packageManager.resolveService(intent, 0)
            resolveInfo != null
        }.getOrDefault(false)
    }

    private fun probeDepthSupportSafely(): DepthSupportState {
        return runCatching {
            val probeSession = Session(context)
            try {
                if (probeSession.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                    DepthSupportState.SUPPORTED_AUTOMATIC
                } else {
                    DepthSupportState.UNAVAILABLE_FALLBACK_PLANES
                }
            } finally {
                probeSession.close()
            }
        }.getOrDefault(DepthSupportState.UNKNOWN)
    }

    fun isArCoreInstalled(): Boolean = readArCoreVersionName() != null

    private fun readArCoreVersionName(): String? {
        return runCatching {
            val pkgInfo = context.packageManager.getPackageInfo("com.google.ar.core", 0)
            pkgInfo.versionName
        }.getOrNull()
    }

    companion object {
        private const val INSTALL_SERVICE_ACTION =
            "com.google.android.play.core.install.BIND_INSTALL_SERVICE"
    }
}
