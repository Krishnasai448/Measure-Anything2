package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.ArSupportState
import com.example.core.model.DepthSupportState
import com.example.core.model.DeviceCapabilities
import com.example.ui.components.EstimateDisclaimerBanner
import com.example.ui.components.MeasureTopBar
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.WarningGold

@Composable
fun CompatibilityScreen(
    capabilities: DeviceCapabilities,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onContinueToHome: () -> Unit,
    showBackButton: Boolean = true
) {
    val context = LocalContext.current
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (showBackButton) {
                MeasureTopBar(
                    title = "Device Compatibility",
                    onBack = onBack
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!showBackButton) {
                Text(
                    text = "ARCore Compatibility Check",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Overall summary banner
            val bannerColor = when {
                capabilities.canLaunchArSession -> PrecisionCyan
                capabilities.arSupportState == ArSupportState.CHECKING -> SignalAmber
                capabilities.arSupportState == ArSupportState.UNSUPPORTED_DEVICE -> AlertCoral
                else -> WarningGold
            }
            Surface(
                color = bannerColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (capabilities.arSupportState == ArSupportState.CHECKING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            color = SignalAmber,
                            strokeWidth = 3.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (capabilities.canLaunchArSession) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.ErrorOutline
                            },
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Column {
                        Text(
                            text = when {
                                capabilities.canLaunchArSession -> "Ready for AR Measuring"
                                capabilities.arSupportState == ArSupportState.CHECKING -> "Checking ARCore…"
                                capabilities.arSupportState == ArSupportState.SUPPORTED_NOT_INSTALLED -> "ARCore Needs Installation"
                                capabilities.arSupportState == ArSupportState.SUPPORTED_APK_TOO_OLD -> "ARCore Update Required"
                                capabilities.arSupportState == ArSupportState.UNSUPPORTED_DEVICE -> "ARCore Not Supported"
                                !capabilities.cameraPermissionGranted -> "Camera Permission Needed"
                                else -> "Compatibility Needs Attention"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${capabilities.deviceManufacturer} ${capabilities.deviceModel} • Android ${capabilities.androidVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Detailed check rows
            CapabilityRow(
                icon = Icons.Default.ViewInAr,
                title = "Google ARCore Support",
                value = when (capabilities.arSupportState) {
                    ArSupportState.CHECKING -> "Checking…"
                    ArSupportState.SUPPORTED_INSTALLED -> "Supported & Installed"
                    ArSupportState.SUPPORTED_NOT_INSTALLED -> "Supported (Not Installed)"
                    ArSupportState.SUPPORTED_APK_TOO_OLD -> "Update Required"
                    ArSupportState.UNSUPPORTED_DEVICE -> "Not Certified"
                    ArSupportState.UNKNOWN_ERROR -> "Unable to Verify"
                },
                statusColor = when (capabilities.arSupportState) {
                    ArSupportState.SUPPORTED_INSTALLED -> PrecisionCyan
                    ArSupportState.UNSUPPORTED_DEVICE -> AlertCoral
                    else -> WarningGold
                },
                subtitle = capabilities.arCoreVersionName?.let { "Google Play Services for AR v$it" }
            )

            CapabilityRow(
                icon = Icons.Default.CameraAlt,
                title = "Camera Permission",
                value = if (capabilities.cameraPermissionGranted) "Granted" else "Not Granted",
                statusColor = if (capabilities.cameraPermissionGranted) PrecisionCyan else WarningGold,
                subtitle = if (capabilities.hasRearCamera) "Rear camera detected" else "No rear camera detected"
            )

            CapabilityRow(
                icon = Icons.Default.Layers,
                title = "ARCore Depth API",
                value = when (capabilities.depthSupportState) {
                    DepthSupportState.SUPPORTED_AUTOMATIC -> "Available (Enhanced)"
                    DepthSupportState.UNAVAILABLE_FALLBACK_PLANES -> "Plane Fallback Active"
                    DepthSupportState.UNKNOWN -> "Pending Camera Check"
                },
                statusColor = when (capabilities.depthSupportState) {
                    DepthSupportState.SUPPORTED_AUTOMATIC -> PrecisionCyan
                    DepthSupportState.UNAVAILABLE_FALLBACK_PLANES -> SignalAmber
                    DepthSupportState.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                subtitle = "Falls back safely to plane detection when unavailable"
            )

            CapabilityRow(
                icon = Icons.Default.PhoneAndroid,
                title = "Graphics & OS",
                value = "OpenGL ES ${capabilities.openGlEsVersion}",
                statusColor = MaterialTheme.colorScheme.onBackground,
                subtitle = "API ${capabilities.apiLevel} • Android ${capabilities.androidVersion}"
            )

            // Notes / Limitations
            if (capabilities.notes.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Capability Details",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        capabilities.notes.forEach { note ->
                            Text(
                                text = "• $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Contextual action buttons
            if (!capabilities.cameraPermissionGranted) {
                Button(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("grant_camera_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Grant Camera Permission")
                }
            }

            if (capabilities.arSupportState == ArSupportState.SUPPORTED_NOT_INSTALLED ||
                capabilities.arSupportState == ArSupportState.SUPPORTED_APK_TOO_OLD
            ) {
                Button(
                    onClick = {
                        runCatching {
                            val marketIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=com.google.ar.core")
                            )
                            context.startActivity(marketIntent)
                        }.onFailure {
                            runCatching {
                                val webIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/apps/details?id=com.google.ar.core")
                                )
                                context.startActivity(webIntent)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = Color(0xFF1A1200)
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("install_arcore_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Install / Update Google Play Services for AR")
                }
            }

            if (!capabilities.cameraPermissionGranted) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Open App Settings")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("refresh_capabilities_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check Again")
                }
                Button(
                    onClick = onContinueToHome,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = Color(0xFF1A1200)
                    ),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("continue_home_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Continue", fontWeight = FontWeight.Bold)
                }
            }

            EstimateDisclaimerBanner()
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CapabilityRow(
    icon: ImageVector,
    title: String,
    value: String,
    statusColor: Color,
    subtitle: String? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
