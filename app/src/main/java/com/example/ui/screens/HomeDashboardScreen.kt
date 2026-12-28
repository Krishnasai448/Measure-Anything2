package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.AreaUnit
import com.example.core.model.DeviceCapabilities
import com.example.core.model.LinearUnit
import com.example.core.model.MeasurementMode
import com.example.data.local.MeasurementEntity
import com.example.ui.components.EstimateDisclaimerBanner
import com.example.ui.components.formatEntityPrimaryValue
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.WarningGold

private data class FeatureTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeDashboardScreen(
    capabilities: DeviceCapabilities,
    recentMeasurements: List<MeasurementEntity>,
    defaultLinearUnit: LinearUnit,
    defaultAreaUnit: AreaUnit,
    onOpenMode: (MeasurementMode) -> Unit,
    onOpenConverter: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onOpenCompatibility: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit
) {
    val features = listOf(
        FeatureTile(
            title = "Object Dimensions",
            subtitle = "L × W × H guide",
            icon = Icons.Default.ViewInAr,
            accent = SignalAmber,
            testTag = "card_object_measure",
            onClick = { onOpenMode(MeasurementMode.OBJECT) }
        ),
        FeatureTile(
            title = "Measure Height",
            subtitle = "Vertical elevation",
            icon = Icons.Default.Height,
            accent = PrecisionCyan,
            testTag = "card_height_measure",
            onClick = { onOpenMode(MeasurementMode.HEIGHT) }
        ),
        FeatureTile(
            title = "Room Measurement",
            subtitle = "Walls & floor area",
            icon = Icons.Default.HomeWork,
            accent = SignalAmber,
            testTag = "card_room_measure",
            onClick = { onOpenMode(MeasurementMode.ROOM) }
        ),
        FeatureTile(
            title = "Area Calculator",
            subtitle = "Polygon surface",
            icon = Icons.Default.SquareFoot,
            accent = PrecisionCyan,
            testTag = "card_area_measure",
            onClick = { onOpenMode(MeasurementMode.AREA) }
        ),
        FeatureTile(
            title = "Unit Converter",
            subtitle = "Length & area",
            icon = Icons.Default.SwapHoriz,
            accent = SignalAmber,
            testTag = "card_unit_converter",
            onClick = onOpenConverter
        ),
        FeatureTile(
            title = "Measurement History",
            subtitle = "${recentMeasurements.size} saved offline",
            icon = Icons.Default.History,
            accent = PrecisionCyan,
            testTag = "card_history",
            onClick = onOpenHistory
        )
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MeasureAnything",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Offline AR Measuring Instrument",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onOpenHelp,
                                modifier = Modifier.testTag("home_help_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "Help and tutorial"
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings"
                                )
                            }
                        }
                    }
                }

                // Live ARCore Capability Status Pill
                item {
                    val (statusColor, statusIcon, statusLabel) = when {
                        capabilities.canLaunchArSession -> Triple(
                            PrecisionCyan,
                            Icons.Default.CheckCircle,
                            "ARCore Ready • ${capabilities.deviceModel}"
                        )
                        capabilities.arSupportState == com.example.core.model.ArSupportState.UNSUPPORTED_DEVICE -> Triple(
                            AlertCoral,
                            Icons.Default.Warning,
                            "ARCore Unsupported — Tap for details"
                        )
                        else -> Triple(
                            WarningGold,
                            Icons.Default.Warning,
                            "Check ARCore & Camera Permissions"
                        )
                    }
                    Surface(
                        onClick = onOpenCompatibility,
                        color = statusColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("home_compatibility_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Hero Card — Primary Quick Measure Entry
                item {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_hero_ar_measure_1798455044471)
                    } else null

                    Surface(
                        onClick = { onOpenMode(MeasurementMode.QUICK) },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .testTag("card_quick_measure")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = R.drawable.img_hero_ar_measure_1798455044471,
                                contentDescription = "Quick AR Measure preview",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.15f),
                                                Color(0xE60B0E12)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Surface(
                                    color = SignalAmber,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Straighten,
                                            contentDescription = null,
                                            tint = Color(0xFF1A1200),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "LIVE AR CAMERA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF1A1200),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Quick Measure",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap points in 3D space for instant distance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD0D9E6)
                                )
                            }
                        }
                    }
                }

                // Feature Grid (2 columns)
                item {
                    Text(
                        text = "Measuring Tools",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(features.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { tile ->
                            FeatureCard(
                                tile = tile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Recent Measurements Strip
                if (recentMeasurements.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Measurements",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(onClick = onOpenHistory) {
                                Text("View All")
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(recentMeasurements.take(6), key = { it.id }) { item ->
                                Surface(
                                    onClick = { onOpenDetails(item.id) },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.width(176.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = MeasurementMode.fromId(item.type).displayTitle.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrecisionCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = formatEntityPrimaryValue(item, defaultLinearUnit, defaultAreaUnit),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatTimestamp(item.createdAtMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Disclaimer
                item {
                    EstimateDisclaimerBanner()
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(
    tile: FeatureTile,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = tile.onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.testTag(tile.testTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = tile.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = tile.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
