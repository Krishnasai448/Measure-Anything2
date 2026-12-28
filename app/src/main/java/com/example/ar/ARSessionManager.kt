package com.example.ar

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException

sealed interface SessionInitResult {
    data class Ready(val session: Session, val depthSupported: Boolean) : SessionInitResult
    data object InstallRequested : SessionInitResult
    data class Error(val message: String, val recoverable: Boolean = false) : SessionInitResult
}

/**
 * Owns the real Google ARCore Session lifecycle safely across pause/resume/rotation.
 */
class ARSessionManager(private val context: Context) {

    var session: Session? = null
        private set

    var depthSupported: Boolean = false
        private set

    private var installRequested: Boolean = false

    fun createOrResume(activity: Activity): SessionInitResult {
        return try {
            if (session == null) {
                val capabilityManager = DeviceCapabilityManager(context)
                if (!capabilityManager.isArCoreInstalled() &&
                    !capabilityManager.isPlayStoreInstallServiceAvailable()
                ) {
                    return SessionInitResult.Error(
                        "Google Play Services for AR and the Play Store install service are unavailable on this device or emulator.",
                        recoverable = false
                    )
                }

                val installStatus = ArCoreApk.getInstance()
                    .requestInstall(activity, !installRequested)
                when (installStatus) {
                    ArCoreApk.InstallStatus.INSTALL_REQUESTED -> {
                        installRequested = true
                        return SessionInitResult.InstallRequested
                    }
                    ArCoreApk.InstallStatus.INSTALLED -> Unit
                }

                val newSession = Session(context)
                val config = Config(newSession).apply {
                    planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                    updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                    lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY
                    focusMode = Config.FocusMode.AUTO
                }
                depthSupported = DepthCapabilityManager.applyBestDepthConfig(newSession, config)
                newSession.configure(config)
                session = newSession
            }

            session!!.resume()
            SessionInitResult.Ready(session!!, depthSupported)
        } catch (_: UnavailableArcoreNotInstalledException) {
            SessionInitResult.Error("Install Google Play Services for AR to enable AR measurements.", recoverable = true)
        } catch (_: UnavailableUserDeclinedInstallationException) {
            SessionInitResult.Error("ARCore installation was declined. AR measurements require Google Play Services for AR.", recoverable = true)
        } catch (_: UnavailableApkTooOldException) {
            SessionInitResult.Error("Please update Google Play Services for AR to continue.", recoverable = true)
        } catch (_: UnavailableSdkTooOldException) {
            SessionInitResult.Error("Please update MeasureAnything to the latest version.", recoverable = false)
        } catch (_: UnavailableDeviceNotCompatibleException) {
            SessionInitResult.Error("This device does not support ARCore.", recoverable = false)
        } catch (_: CameraNotAvailableException) {
            SessionInitResult.Error("Camera is currently unavailable. Close any other app using the camera and retry.", recoverable = true)
        } catch (_: SecurityException) {
            SessionInitResult.Error("Camera permission is required for AR measurements.", recoverable = true)
        } catch (t: Throwable) {
            SessionInitResult.Error(t.message ?: "Failed to initialize AR session.", recoverable = true)
        }
    }

    fun pause() {
        runCatching { session?.pause() }
    }

    fun close() {
        runCatching { session?.close() }
        session = null
        depthSupported = false
    }

    fun updateDisplayGeometry(width: Int, height: Int) {
        val currentSession = session ?: return
        if (width <= 0 || height <= 0) return
        val displayRotation = context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)
            ?.rotation
            ?: Surface.ROTATION_0
        currentSession.setDisplayGeometry(displayRotation, width, height)
    }

    fun resetInstallRequestFlag() {
        installRequested = false
    }
}
