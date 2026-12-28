package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.math.UnitConversionManager
import com.example.core.model.AreaUnit
import com.example.core.model.LinearUnit
import com.example.ui.components.MeasureTopBar
import com.example.ui.theme.PrecisionCyan
import com.example.ui.theme.SignalAmber
import kotlinx.coroutines.launch

@Composable
fun UnitConverterScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var isAreaMode by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("100") }

    var fromLinear by remember { mutableStateOf(LinearUnit.CENTIMETERS) }
    var toLinear by remember { mutableStateOf(LinearUnit.INCHES) }
    var fromArea by remember { mutableStateOf(AreaUnit.SQ_METERS) }
    var toArea by remember { mutableStateOf(AreaUnit.SQ_FEET) }

    val parsedInput = inputText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val resultText = if (!isAreaMode) {
        val converted = UnitConversionManager.convertLinear(parsedInput, fromLinear, toLinear)
        "${UnitConversionManager.formatConverterNumber(converted)} ${toLinear.symbol}"
    } else {
        val converted = UnitConversionManager.convertArea(parsedInput, fromArea, toArea)
        "${UnitConversionManager.formatConverterNumber(converted)} ${toArea.symbol}"
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MeasureTopBar(title = "Unit Converter", onBack = onBack)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isAreaMode,
                    onClick = { isAreaMode = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("converter_tab_length")
                ) {
                    Text("Length")
                }
                SegmentedButton(
                    selected = isAreaMode,
                    onClick = { isAreaMode = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("converter_tab_area")
                ) {
                    Text("Area")
                }
            }

            // Input card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) inputText = filtered
                        },
                        label = {
                            Text(
                                if (!isAreaMode) "From (${fromLinear.displayName})"
                                else "From (${fromArea.displayName})"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        trailingIcon = {
                            if (inputText.isNotEmpty()) {
                                IconButton(onClick = { inputText = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear input")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("converter_value_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isAreaMode) {
                            LinearUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = fromLinear == unit,
                                    onClick = { fromLinear = unit },
                                    label = { Text(unit.symbol) }
                                )
                            }
                        } else {
                            AreaUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = fromArea == unit,
                                    onClick = { fromArea = unit },
                                    label = { Text(unit.symbol) }
                                )
                            }
                        }
                    }
                }
            }

            // Swap button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (!isAreaMode) {
                                val temp = fromLinear
                                fromLinear = toLinear
                                toLinear = temp
                            } else {
                                val temp = fromArea
                                fromArea = toArea
                                toArea = temp
                            }
                        },
                        modifier = Modifier.testTag("converter_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Swap units",
                            tint = SignalAmber
                        )
                    }
                }
            }

            // Result card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, SignalAmber.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (!isAreaMode) toLinear.displayName else toArea.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = PrecisionCyan
                            )
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("converter_result_text")
                            )
                        }
                        IconButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Converted Value", resultText))
                                scope.launch { snackbarHostState.showSnackbar("Copied $resultText") }
                            },
                            modifier = Modifier.testTag("converter_copy_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy result")
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isAreaMode) {
                            LinearUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = toLinear == unit,
                                    onClick = { toLinear = unit },
                                    label = { Text(unit.symbol) }
                                )
                            }
                        } else {
                            AreaUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = toArea == unit,
                                    onClick = { toArea = unit },
                                    label = { Text(unit.symbol) }
                                )
                            }
                        }
                    }
                }
            }

            // Full instant conversion table
            Text(
                text = "All Conversions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isAreaMode) {
                        LinearUnit.entries.forEach { unit ->
                            val value = UnitConversionManager.convertLinear(parsedInput, fromLinear, unit)
                            ConversionTableRow(
                                label = unit.displayName,
                                formatted = "${UnitConversionManager.formatConverterNumber(value)} ${unit.symbol}"
                            )
                        }
                        val meters = UnitConversionManager.convertLinear(parsedInput, fromLinear, LinearUnit.METERS)
                        ConversionTableRow(
                            label = "Feet & Inches",
                            formatted = UnitConversionManager.formatFeetInches(meters)
                        )
                    } else {
                        AreaUnit.entries.forEach { unit ->
                            val value = UnitConversionManager.convertArea(parsedInput, fromArea, unit)
                            ConversionTableRow(
                                label = unit.displayName,
                                formatted = "${UnitConversionManager.formatConverterNumber(value)} ${unit.symbol}"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ConversionTableRow(label: String, formatted: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}
