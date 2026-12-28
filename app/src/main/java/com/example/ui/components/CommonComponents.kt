package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.math.UnitConversionManager
import com.example.core.model.AreaUnit
import com.example.core.model.ConfidenceLevel
import com.example.core.model.LinearUnit
import com.example.core.model.MeasurementMode
import com.example.data.local.MeasurementEntity
import com.example.data.serialization.MeasurementJsonCodec
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.WarningGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasureTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("nav_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate back"
                )
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
fun ConfidenceBadge(confidence: ConfidenceLevel, modifier: Modifier = Modifier) {
    val (color, icon) = when (confidence) {
        ConfidenceLevel.HIGH -> PrecisionCyan to Icons.Default.CheckCircle
        ConfidenceLevel.MEDIUM -> WarningGold to Icons.Default.Info
        ConfidenceLevel.LOW -> AlertCoral to Icons.Default.Warning
    }
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "${confidence.label} conf.",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EstimateDisclaimerBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = SignalAmber,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Text(
                text = "Camera-based measurements are estimates for everyday reference, not certified surveying measurements.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SaveMeasurementDialog(
    defaultName: String,
    summaryLine: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, notes: String) -> Unit
) {
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Save Measurement",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_name_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("save_notes_input")
                )
                Text(
                    text = "Saved locally on this device. No account or cloud upload.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, notes) },
                modifier = Modifier.testTag("save_confirm_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun formatEntityPrimaryValue(entity: MeasurementEntity, linearUnit: LinearUnit? = null, areaUnit: AreaUnit? = null): String {
    return if (entity.isAreaMeasurement) {
        val unit = areaUnit ?: AreaUnit.fromCode(entity.unitCode)
        UnitConversionManager.formatArea(entity.primaryValue, unit)
    } else {
        val unit = linearUnit ?: LinearUnit.fromCode(entity.unitCode)
        UnitConversionManager.formatLinear(entity.primaryValue, unit)
    }
}

fun formatTimestamp(ms: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US)
    return formatter.format(Date(ms))
}

fun buildShareSummary(entity: MeasurementEntity): String {
    val mode = MeasurementMode.fromId(entity.type)
    val primary = formatEntityPrimaryValue(entity)
    val unitLinear = LinearUnit.fromCode(entity.unitCode)
    val keyValues = MeasurementJsonCodec.decodeKeyValuesMeters(entity.detailsJson)
    val segments = MeasurementJsonCodec.decodeNamedSegments(entity.detailsJson)

    return buildString {
        appendLine("MeasureAnything — ${entity.name}")
        appendLine("Mode: ${mode.displayTitle}")
        appendLine("Primary: $primary")
        if (mode == MeasurementMode.OBJECT) {
            keyValues["lengthM"]?.let { appendLine("Length: ${UnitConversionManager.formatLinear(it, unitLinear)}") }
            keyValues["widthM"]?.let { appendLine("Width: ${UnitConversionManager.formatLinear(it, unitLinear)}") }
            keyValues["heightM"]?.let { appendLine("Height: ${UnitConversionManager.formatLinear(it, unitLinear)}") }
            keyValues["volumeCubicM"]?.let { appendLine("Volume: ${UnitConversionManager.formatVolume(it)}") }
        }
        if (segments.isNotEmpty()) {
            appendLine("Segments:")
            segments.forEach { (label, meters) ->
                appendLine("  • $label: ${UnitConversionManager.formatLinear(meters, unitLinear)}")
            }
        }
        appendLine("Confidence: ${entity.confidence} (${entity.pointSource})")
        if (entity.notes.isNotBlank()) {
            appendLine("Notes: ${entity.notes}")
        }
        appendLine("Date: ${formatTimestamp(entity.createdAtMs)}")
        appendLine()
        append("Note: Camera-based AR measurements are estimates, not certified surveying values.")
    }
}
