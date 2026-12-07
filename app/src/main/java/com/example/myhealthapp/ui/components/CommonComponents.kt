package com.example.myhealthapp.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.theme.healthColors
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private const val KJ_PER_KCAL = 4.184

@Composable
fun HealthCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    val border = BorderStroke(1.dp, borderColor)

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    }
}

@Composable
fun MetricIconBadge(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    currentGrams: Double,
    targetGrams: Int,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = if (targetGrams > 0) {
        (currentGrams / targetGrams.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.macro_progress_grams, formatOneDecimal(currentGrams), targetGrams),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = accentColor,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
fun ActivityEditDialog(
    initialBurn: Int,
    initialSteps: Int,
    initialSleep: Double,
    initialRhr: Int?,
    onDismiss: () -> Unit,
    onSimulate: () -> Unit,
    onConfirm: (burn: Int, steps: Int, sleep: Double, rhr: Int?) -> Unit
) {
    var burnText by remember { mutableStateOf(initialBurn.toString()) }
    var stepsText by remember { mutableStateOf(initialSteps.toString()) }
    var sleepText by remember { mutableStateOf(formatOneDecimal(initialSleep)) }
    var rhrText by remember { mutableStateOf(initialRhr?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.activity_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.activity_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = burnText,
                    onValueChange = { burnText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.activity_field_burn)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.activity_field_steps)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sleepText,
                        onValueChange = { sleepText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(stringResource(R.string.activity_field_sleep)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rhrText,
                        onValueChange = { rhrText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.activity_field_rhr)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        onSimulate()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.activity_btn_simulate))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val burn = burnText.toIntOrNull() ?: initialBurn
                    val steps = stepsText.toIntOrNull() ?: initialSteps
                    val sleep = sleepText.toDoubleOrNull() ?: initialSleep
                    val rhr = rhrText.toIntOrNull()
                    onConfirm(burn, steps, sleep, rhr)
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun FoodEntryEditDialog(
    title: String,
    confirmLabel: String,
    gramsLabel: String,
    initialName: String = "",
    initialGrams: Double = 100.0,
    initialServingUnit: String = "g",
    initialEnergyValue: Double? = null,
    initialEnergyUnit: String = "kcal",
    initialCalories: Int = 0,
    initialCarbs: Double = 0.0,
    initialProtein: Double = 0.0,
    initialFat: Double = 0.0,
    initialMicros: MicronutrientTotals = MicronutrientTotals(),
    initialExpandMicros: Boolean = false,
    autoScaleOnPortionChange: Boolean = false,
    showAlsoLogCheckbox: Boolean = false,
    subtitleNote: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        servingAmount: Double,
        servingUnit: String,
        caloriesKcal: Int,
        carbs: Double,
        protein: Double,
        fat: Double,
        micros: MicronutrientTotals,
        alsoLogToday: Boolean
    ) -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    var name by remember { mutableStateOf(initialName) }
    var servingUnit by remember {
        mutableStateOf(
            when (initialServingUnit.lowercase()) {
                "ml" -> "ml"
                "oz" -> "oz"
                else -> "g"
            }
        )
    }
    var gramsText by remember { mutableStateOf(formatOneDecimal(initialGrams)) }

    var energyUnit by remember {
        mutableStateOf(if (initialEnergyUnit.equals("kJ", ignoreCase = true)) "kJ" else "kcal")
    }
    val startingEnergyNum = initialEnergyValue ?: if (initialCalories > 0) initialCalories.toDouble() else null
    var energyText by remember {
        mutableStateOf(
            startingEnergyNum?.takeIf { it > 0.0 }?.let { formatOneDecimal(it) }.orEmpty()
        )
    }

    var carbsText by remember {
        mutableStateOf(if (initialCarbs > 0.0) formatOneDecimal(initialCarbs) else "")
    }
    var proteinText by remember {
        mutableStateOf(if (initialProtein > 0.0) formatOneDecimal(initialProtein) else "")
    }
    var fatText by remember {
        mutableStateOf(if (initialFat > 0.0) formatOneDecimal(initialFat) else "")
    }

    var microsState by remember { mutableStateOf(initialMicros) }

    var alsoLogToday by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    val parsedEnergyRaw = energyText.toDoubleOrNull()
    val convertedKcalPreview = parsedEnergyRaw?.let { raw ->
        if (energyUnit == "kJ") (raw / KJ_PER_KCAL).roundToInt() else raw.roundToInt()
    }
    val convertedKjPreview = parsedEnergyRaw?.let { raw ->
        if (energyUnit == "kJ") raw.roundToInt() else (raw * KJ_PER_KCAL).roundToInt()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge
                )
                if (!subtitleNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.food_dialog_name_label)) },
                    placeholder = { Text(stringResource(R.string.food_dialog_name_placeholder)) },
                    singleLine = true,
                    isError = showError && name.isBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Serving amount + Unit segmented selector (g / ml / oz)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { rawInput ->
                            val filtered = rawInput.filter { ch -> ch.isDigit() || ch == '.' }
                            gramsText = filtered
                            if (autoScaleOnPortionChange && initialGrams > 0.0) {
                                val newGrams = filtered.toDoubleOrNull()
                                if (newGrams != null && newGrams > 0.0) {
                                    val ratio = newGrams / initialGrams
                                    val baseKcal = initialEnergyValue ?: initialCalories.toDouble()
                                    val scaledEnergy = if (energyUnit == "kJ") {
                                        baseKcal * KJ_PER_KCAL * ratio
                                    } else {
                                        baseKcal * ratio
                                    }
                                    energyText = formatOneDecimal(((scaledEnergy * 10.0).roundToInt()) / 10.0)
                                    carbsText = if (initialCarbs > 0.0) formatOneDecimal(((initialCarbs * ratio * 10.0).roundToInt()) / 10.0) else ""
                                    proteinText = if (initialProtein > 0.0) formatOneDecimal(((initialProtein * ratio * 10.0).roundToInt()) / 10.0) else ""
                                    fatText = if (initialFat > 0.0) formatOneDecimal(((initialFat * ratio * 10.0).roundToInt()) / 10.0) else ""
                                    microsState = initialMicros.scaledBy(ratio)
                                }
                            }
                        },
                        label = { Text(stringResource(R.string.food_dialog_amount_label, gramsLabel, servingUnit)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    UnitSegmentedSelector(
                        options = listOf("g", "ml", "oz"),
                        selected = servingUnit,
                        onSelect = { servingUnit = it }
                    )
                }

                // Energy input + kcal / kJ toggle + real-time bidirectional conversion
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = energyText,
                            onValueChange = {
                                energyText = it.filter { ch -> ch.isDigit() || ch == '.' }
                                showError = false
                            },
                            label = { Text(stringResource(R.string.food_dialog_energy_label, energyUnit)) },
                            placeholder = {
                                Text(
                                    stringResource(
                                        if (energyUnit == "kJ") R.string.food_dialog_energy_placeholder_kj
                                        else R.string.food_dialog_energy_placeholder_kcal
                                    )
                                )
                            },
                            singleLine = true,
                            isError = showError && parsedEnergyRaw == null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        UnitSegmentedSelector(
                            options = listOf("kcal", "kJ"),
                            selected = energyUnit,
                            onSelect = { energyUnit = it }
                        )
                    }

                    if (parsedEnergyRaw != null && convertedKcalPreview != null && convertedKjPreview != null) {
                        val conversionText = if (energyUnit == "kJ") {
                            stringResource(R.string.food_dialog_kj_to_kcal, convertedKcalPreview)
                        } else {
                            stringResource(R.string.food_dialog_kcal_to_kj, convertedKjPreview)
                        }
                        Text(
                            text = conversionText,
                            style = MaterialTheme.typography.labelSmall,
                            color = healthColors.intakeAccent,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    } else {
                        Text(
                            text = stringResource(
                                if (energyUnit == "kJ") R.string.food_dialog_kj_hint
                                else R.string.food_dialog_kcal_hint
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.food_dialog_macros_optional),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(stringResource(R.string.field_carbs_g), carbsText, { carbsText = it }, Modifier.weight(1f))
                    DecimalField(stringResource(R.string.field_protein_g), proteinText, { proteinText = it }, Modifier.weight(1f))
                    DecimalField(stringResource(R.string.field_fat_g), fatText, { fatText = it }, Modifier.weight(1f))
                }

                // Grouped 3-category collapsible full-spectrum nutrients editor
                CollapsibleFullSpectrumPanel(
                    micros = microsState,
                    isEditing = true,
                    initialExpanded = initialExpandMicros,
                    headerTitle = stringResource(R.string.full_spectrum_edit_header),
                    onMicrosChange = { microsState = it }
                )

                if (showAlsoLogCheckbox) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { alsoLogToday = !alsoLogToday }
                    ) {
                        Checkbox(
                            checked = alsoLogToday,
                            onCheckedChange = { alsoLogToday = it }
                        )
                        Text(
                            text = stringResource(R.string.food_dialog_also_log),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (showError) {
                    Text(
                        text = stringResource(R.string.food_dialog_error_required),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val energyRaw = parsedEnergyRaw
                    if (name.isBlank() || energyRaw == null) {
                        showError = true
                    } else {
                        val finalCaloriesKcal = if (energyUnit == "kJ") {
                            (energyRaw / KJ_PER_KCAL).roundToInt()
                        } else {
                            energyRaw.roundToInt()
                        }.coerceAtLeast(0)

                        onConfirm(
                            name.trim(),
                            gramsText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 100.0,
                            servingUnit,
                            finalCaloriesKcal,
                            carbsText.toDoubleOrNull() ?: 0.0,
                            proteinText.toDoubleOrNull() ?: 0.0,
                            fatText.toDoubleOrNull() ?: 0.0,
                            microsState,
                            alsoLogToday
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun UnitSegmentedSelector(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(modifier = Modifier.padding(2.dp)) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortionLogDialog(
    food: CustomFoodEntity,
    onDismiss: () -> Unit,
    onConfirm: (actualAmount: Double) -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    val unit = food.servingUnit.ifBlank { "g" }
    val baseAmount = food.servingGrams.coerceAtLeast(0.1)
    var amountText by remember(food.id) { mutableStateOf(formatOneDecimal(baseAmount)) }
    val currentAmount = amountText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: baseAmount
    val ratio = currentAmount / baseAmount

    val scaledCal = (food.calories * ratio).roundToInt()
    val scaledCarbs = food.carbs * ratio
    val scaledProtein = food.protein * ratio
    val scaledFat = food.fat * ratio

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = stringResource(
                        R.string.portion_dialog_base_info,
                        formatOneDecimal(baseAmount),
                        unit,
                        food.calories
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.portion_dialog_presets_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val presets = listOf(
                    0.5 to stringResource(R.string.portion_preset_half),
                    1.0 to stringResource(R.string.portion_preset_one),
                    1.5 to stringResource(R.string.portion_preset_one_half),
                    2.0 to stringResource(R.string.portion_preset_two)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (mult, label) ->
                        val targetAmount = baseAmount * mult
                        val selected = kotlin.math.abs(currentAmount - targetAmount) < 0.05
                        FilterChip(
                            selected = selected,
                            onClick = { amountText = formatOneDecimal(targetAmount) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(stringResource(R.string.portion_dialog_custom_amount, unit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = healthColors.intakeSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.portion_dialog_logged_calories),
                                style = MaterialTheme.typography.labelMedium,
                                color = healthColors.intakeAccent
                            )
                            Text(
                                text = "$scaledCal ${stringResource(R.string.unit_kcal)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = healthColors.intakeAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.portion_pill_carbs, formatOneDecimal(scaledCarbs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.carbsAccent
                            )
                            Text(
                                text = stringResource(R.string.portion_pill_protein, formatOneDecimal(scaledProtein)),
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.proteinAccent
                            )
                            Text(
                                text = stringResource(R.string.portion_pill_fat, formatOneDecimal(scaledFat)),
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.fatAccent
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentAmount) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.portion_btn_confirm), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Reusable dialog that lets user either take a photo or pick from gallery
 * to scan a Nutrition Facts packaging label with Gemini.
 */
@Composable
fun NutritionLabelSourceDialog(
    onDismiss: () -> Unit,
    onImageSelected: (Context, Uri) -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageSelected(context, uri)
            onDismiss()
        }
    }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onImageSelected(context, uri)
            onDismiss()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUriStr?.let { Uri.parse(it) }
        pendingCameraUriStr = null
        if (success && uri != null) {
            onImageSelected(context, uri)
            onDismiss()
        } else if (!success) {
            Toast.makeText(context, context.getString(R.string.camera_cancelled_toast), Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraSafely() {
        runCatching {
            val uri = createTempLabelPhotoUri(context)
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }.onFailure { err ->
            Toast.makeText(
                context,
                context.getString(R.string.camera_launch_error, err.message ?: ""),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraSafely()
        } else {
            Toast.makeText(context, context.getString(R.string.camera_permission_denied), Toast.LENGTH_LONG).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.label_source_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.label_source_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            launchCameraSafely()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.label_source_camera))
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            legacyGalleryLauncher.launch("image/*")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.label_source_gallery))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun LabelScanningLoadingDialog(modelName: String = "gemini-3.8-flash-lite") {
    AlertDialog(
        onDismissRequest = {},
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.label_scanning_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Text(
                text = stringResource(R.string.label_scanning_desc, modelName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {}
    )
}

private fun createTempLabelPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "food_photos").apply { mkdirs() }
    val file = File(dir, "label_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}

@Composable
private fun DecimalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

fun formatOneDecimal(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
