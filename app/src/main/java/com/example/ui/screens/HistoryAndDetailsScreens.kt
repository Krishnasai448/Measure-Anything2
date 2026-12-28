package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ar.CameraCaptureManager
import com.example.core.math.UnitConversionManager
import com.example.core.model.AreaUnit
import com.example.core.model.ConfidenceLevel
import com.example.core.model.LinearUnit
import com.example.core.model.MeasurementMode
import com.example.data.local.MeasurementEntity
import com.example.data.serialization.MeasurementJsonCodec
import com.example.ui.components.ConfidenceBadge
import com.example.ui.components.EstimateDisclaimerBanner
import com.example.ui.components.MeasureTopBar
import com.example.ui.components.buildShareSummary
import com.example.ui.components.formatEntityPrimaryValue
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import java.io.File

@Composable
fun MeasurementHistoryScreen(
    measurements: List<MeasurementEntity>,
    searchQuery: String,
    typeFilter: String?,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String?) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onStartQuickMeasure: () -> Unit,
    onBack: () -> Unit
) {
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MeasureTopBar(title = "Measurement History", onBack = onBack)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, type, or notes…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("history_search_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { onFilterChange(null) },
                    label = { Text("All") }
                )
                MeasurementMode.entries.forEach { mode ->
                    FilterChip(
                        selected = typeFilter == mode.id,
                        onClick = { onFilterChange(if (typeFilter == mode.id) null else mode.id) },
                        label = { Text(mode.displayTitle.substringBefore(" ")) }
                    )
                }
            }

            if (measurements.isEmpty()) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_empty_history_1798455044137)
                } else null

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(0.85f).aspectRatio(4f / 3f)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_history_1798455044137,
                            contentDescription = "No saved measurements",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = if (searchQuery.isNotBlank() || typeFilter != null) {
                            "No matching measurements"
                        } else {
                            "No saved measurements yet"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your measurements stay privately on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onStartQuickMeasure,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalAmber,
                            contentColor = Color(0xFF1A1200)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start Quick Measure", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(measurements, key = { it.id }) { entity ->
                        HistoryRowCard(
                            entity = entity,
                            onClick = { onOpenDetails(entity.id) },
                            onDeleteClick = { pendingDeleteId = entity.id }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete Measurement?") },
            text = { Text("This removes the saved record from local device storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(idToDelete)
                        pendingDeleteId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun HistoryRowCard(
    entity: MeasurementEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val mode = MeasurementMode.fromId(entity.type)
    val conf = runCatching { ConfidenceLevel.valueOf(entity.confidence) }.getOrDefault(ConfidenceLevel.MEDIUM)
    val imageFile = entity.screenshotPath?.let { File(it) }?.takeIf { it.exists() }

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().testTag("history_item_${entity.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (imageFile != null) {
                AsyncImage(
                    model = imageFile,
                    contentDescription = entity.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = null,
                            tint = SignalAmber
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = mode.displayTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrecisionCyan
                )
                Text(
                    text = entity.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatEntityPrimaryValue(entity),
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalAmber,
                        fontWeight = FontWeight.Bold
                    )
                    ConfidenceBadge(confidence = conf)
                }
                Text(
                    text = formatTimestamp(entity.createdAtMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("history_delete_${entity.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete measurement",
                    tint = AlertCoral
                )
            }
        }
    }
}

@Composable
fun MeasurementDetailsScreen(
    entity: MeasurementEntity?,
    onUpdateMeta: (id: Long, name: String, notes: String) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var linearUnit by remember(entity?.id) {
        mutableStateOf(entity?.let { LinearUnit.fromCode(it.unitCode) } ?: LinearUnit.CENTIMETERS)
    }
    var areaUnit by remember(entity?.id) {
        mutableStateOf(entity?.let { AreaUnit.fromCode(it.unitCode) } ?: AreaUnit.SQ_METERS)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MeasureTopBar(
                title = "Measurement Details",
                onBack = onBack,
                actions = {
                    if (entity != null) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("details_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit measurement")
                        }
                        IconButton(
                            onClick = {
                                CameraCaptureManager.shareImageAndSummary(
                                    context = context,
                                    imagePath = entity.screenshotPath,
                                    summaryText = buildShareSummary(entity)
                                )
                            },
                            modifier = Modifier.testTag("details_share_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share measurement")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (entity == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Measurement not found.", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val mode = MeasurementMode.fromId(entity.type)
        val conf = runCatching { ConfidenceLevel.valueOf(entity.confidence) }.getOrDefault(ConfidenceLevel.MEDIUM)
        val keyValues = remember(entity.detailsJson) { MeasurementJsonCodec.decodeKeyValuesMeters(entity.detailsJson) }
        val segments = remember(entity.detailsJson) { MeasurementJsonCodec.decodeNamedSegments(entity.detailsJson) }
        val imageFile = entity.screenshotPath?.let { File(it) }?.takeIf { it.exists() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (imageFile != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)
                ) {
                    AsyncImage(
                        model = imageFile,
                        contentDescription = entity.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Primary Hero Readout
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, SignalAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.displayTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = PrecisionCyan
                        )
                        ConfidenceBadge(confidence = conf)
                    }
                    Text(
                        text = entity.name,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = formatEntityPrimaryValue(entity, linearUnit, areaUnit),
                        style = MaterialTheme.typography.displaySmall,
                        color = SignalAmber,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Source: ${entity.pointSource} • ${formatTimestamp(entity.createdAtMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live unit switcher
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (entity.isAreaMeasurement) {
                    AreaUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = areaUnit == unit,
                            onClick = { areaUnit = unit },
                            label = { Text(unit.symbol) }
                        )
                    }
                } else {
                    LinearUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = linearUnit == unit,
                            onClick = { linearUnit = unit },
                            label = { Text(unit.symbol) }
                        )
                    }
                }
            }

            // Detailed Breakdown Card
            if (keyValues.isNotEmpty() || segments.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Breakdown", style = MaterialTheme.typography.titleMedium)
                        keyValues["lengthM"]?.let {
                            DetailMetricRow("Length", UnitConversionManager.formatLinear(it, linearUnit))
                        }
                        keyValues["widthM"]?.let {
                            DetailMetricRow("Width", UnitConversionManager.formatLinear(it, linearUnit))
                        }
                        keyValues["heightM"]?.let {
                            DetailMetricRow("Height", UnitConversionManager.formatLinear(it, linearUnit))
                        }
                        keyValues["footprintSqM"]?.let {
                            DetailMetricRow("Footprint", UnitConversionManager.formatArea(it, areaUnit))
                        }
                        keyValues["volumeCubicM"]?.let {
                            DetailMetricRow("Est. Volume", UnitConversionManager.formatVolume(it))
                        }
                        keyValues["perimeterM"]?.let {
                            DetailMetricRow("Perimeter", UnitConversionManager.formatLinear(it, linearUnit))
                        }
                        keyValues["floorAreaSqM"]?.let {
                            DetailMetricRow("Floor Area", UnitConversionManager.formatArea(it, areaUnit))
                        }
                        keyValues["wallHeightM"]?.let {
                            DetailMetricRow("Ceiling Height", UnitConversionManager.formatLinear(it, linearUnit))
                        }
                        keyValues["wallAreaSqM"]?.let {
                            DetailMetricRow("Est. Wall Area", UnitConversionManager.formatArea(it, areaUnit))
                        }
                        segments.forEach { (label, meters) ->
                            DetailMetricRow(label, UnitConversionManager.formatLinear(meters, linearUnit))
                        }
                    }
                }
            }

            // Notes
            if (entity.notes.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Notes", style = MaterialTheme.typography.titleSmall, color = PrecisionCyan)
                        Text(entity.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = AlertCoral)
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = AlertCoral)
                }
                Button(
                    onClick = {
                        CameraCaptureManager.shareImageAndSummary(
                            context = context,
                            imagePath = entity.screenshotPath,
                            summaryText = buildShareSummary(entity)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = Color(0xFF1A1200)
                    ),
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }

            EstimateDisclaimerBanner()
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showEditDialog && entity != null) {
        var name by remember(entity.name) { mutableStateOf(entity.name) }
        var notes by remember(entity.notes) { mutableStateOf(entity.notes) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Measurement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMeta(entity.id, name, notes)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog && entity != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Measurement?") },
            text = { Text("This action permanently deletes this local record.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(entity.id)
                        showDeleteDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}
