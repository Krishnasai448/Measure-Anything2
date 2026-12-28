package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AreaUnit
import com.example.core.model.LinearUnit
import com.example.core.model.ThemeMode
import com.example.data.repository.UserPreferences
import com.example.ui.components.EstimateDisclaimerBanner
import com.example.ui.components.MeasureTopBar
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.WarningGold

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetLinearUnit: (LinearUnit) -> Unit,
    onSetAreaUnit: (AreaUnit) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetShowPlaneGrid: (Boolean) -> Unit,
    onSetShowConfidenceWarnings: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onOpenCompatibility: () -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MeasureTopBar(title = "Settings", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Units
            SettingsSectionCard(title = "Default Units") {
                Text("Linear unit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = preferences.defaultLinearUnit == unit,
                            onClick = { onSetLinearUnit(unit) },
                            label = { Text(unit.symbol) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Area unit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AreaUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = preferences.defaultAreaUnit == unit,
                            onClick = { onSetAreaUnit(unit) },
                            label = { Text(unit.symbol) }
                        )
                    }
                }
            }

            // Theme
            SettingsSectionCard(title = "Dashboard Theme") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text(
                    text = "AR camera views always stay high-contrast dark for visibility over live video.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // AR HUD toggles
            SettingsSectionCard(title = "AR Experience") {
                SettingsToggleRow(
                    title = "Show Surface Detection Grid",
                    subtitle = "Highlight tracked floors and walls in subtle cyan",
                    checked = preferences.showPlaneGrid,
                    onCheckedChange = onSetShowPlaneGrid
                )
                SettingsToggleRow(
                    title = "Confidence Warnings",
                    subtitle = "Warn when lighting, tilt, or feature points reduce precision",
                    checked = preferences.showConfidenceWarnings,
                    onCheckedChange = onSetShowConfidenceWarnings
                )
                SettingsToggleRow(
                    title = "Haptic Point Feedback",
                    subtitle = "Subtle vibration when an AR anchor locks",
                    checked = preferences.hapticFeedback,
                    onCheckedChange = onSetHapticFeedback
                )
            }

            // Privacy & Diagnostics
            SettingsSectionCard(title = "Privacy & Diagnostics") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = PrecisionCyan, modifier = Modifier.size(20.dp))
                    Text(
                        text = "100% offline. No account, no ads, no analytics, and zero photo or camera uploads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenCompatibility,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Run ARCore Compatibility Check")
                }
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_clear_history_button")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = AlertCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Clear All Saved History", color = AlertCoral)
                }
            }

            EstimateDisclaimerBanner()
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Measurement History?") },
            text = { Text("All locally saved measurements will be permanently deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SignalAmber
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun HelpTutorialScreen(
    onBack: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MeasureTopBar(title = "Help & Calibration Guide", onBack = onBack) }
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
            EstimateDisclaimerBanner()

            GuideCard(
                icon = Icons.Default.LightMode,
                accent = SignalAmber,
                title = "1. Good Lighting",
                body = "Measure in bright, even indoor or outdoor light. Deep shadows and dim rooms reduce ARCore feature detection and cause drift."
            )
            GuideCard(
                icon = Icons.Default.SlowMotionVideo,
                accent = PrecisionCyan,
                title = "2. Scan Slowly Before Placing",
                body = "Pan smoothly left and right over the floor, table, or wall for 2–3 seconds until the cyan surface grid locks before placing points."
            )
            GuideCard(
                icon = Icons.Default.TouchApp,
                accent = SignalAmber,
                title = "3. Choose High-Contrast Corners",
                body = "Aim at clear object edges, wood grain, tiles, or patterned surfaces. Keep the phone steady when tapping the + button."
            )
            GuideCard(
                icon = Icons.Default.Warning,
                accent = AlertCoral,
                title = "4. Surfaces to Avoid",
                body = "Mirrors, glass windows, glossy countertops, very dark floors, and blank white walls do not provide reliable visual texture for AR tracking."
            )

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "How Each Mode Works",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrecisionCyan
                    )
                    ModeBullet("Quick Measure", "Place two or more points for instant 3D Euclidean distance between each consecutive anchor.")
                    ModeBullet("Object Dimensions", "Guided 6-point workflow: Length (L1→L2), Width (W1→W2), and vertical Height (H1→H2). Calculates footprint and approximate volume.")
                    ModeBullet("Height Measure", "Tap a floor reference point first, then keep the phone mostly upright and tap the top edge. Uses vertical Y displacement and warns on large tilt.")
                    ModeBullet("Room Measurement", "Place corners around the floor perimeter in order, then tap Close Loop for perimeter and approximate floor area. Optionally measure ceiling height.")
                    ModeBullet("Area Calculator", "Place 3+ corners around a flat surface. Self-intersecting (crossed) and degenerate shapes are automatically rejected with guidance.")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, WarningGold.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = WarningGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Typical camera-based AR measurements vary by 1–3% depending on lighting, distance, surface texture, and Depth API support. Do not rely on AR measurements where certified millimeter precision is required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GuideCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ModeBullet(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("• $title", style = MaterialTheme.typography.titleSmall, color = SignalAmber)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
