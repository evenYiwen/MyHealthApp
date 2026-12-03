package com.example.myhealthapp.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.theme.CarbsAccent
import com.example.myhealthapp.ui.theme.FatAccent
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.HealthPrimaryContainer
import com.example.myhealthapp.ui.theme.HealthSurface
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.IntakeSoftBg
import com.example.myhealthapp.ui.theme.ProteinAccent
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private const val KJ_PER_KCAL = 4.184

@Composable
fun HealthCard(
    modifier: Modifier = Modifier,
    containerColor: Color = HealthSurface,
    borderColor: Color = HealthOutlineVariant,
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
                text = "${formatOneDecimal(currentGrams)}g / ${targetGrams}g",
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
                text = "更新今日活动与体征",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "可在「趋势与设置」配置 Garmin Personal Data API 自动同步，也可在此手动填写或读取模拟数据。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = burnText,
                    onValueChange = { burnText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("活动消耗 (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("今日步数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sleepText,
                        onValueChange = { sleepText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("睡眠 (小时)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rhrText,
                        onValueChange = { rhrText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("静息心率 (bpm)") },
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
                    Text("一键读取模拟活动数据")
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
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
fun FoodEntryEditDialog(
    title: String,
    confirmLabel: String,
    gramsLabel: String = "基准份量",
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
                        color = HealthPrimary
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
                    label = { Text("食物名称 *") },
                    placeholder = { Text("例如：低脂纯牛奶 / 燕麦脆") },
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
                        label = { Text("$gramsLabel ($servingUnit)") },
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
                            label = { Text("能量 ($energyUnit) *") },
                            placeholder = { Text(if (energyUnit == "kJ") "如 1500" else "如 358") },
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
                            "换算千卡：≈ $convertedKcalPreview kcal（保存后按 kcal 统一统计）"
                        } else {
                            "参考千焦：≈ $convertedKjPreview kJ（1 kcal = 4.184 kJ）"
                        }
                        Text(
                            text = conversionText,
                            style = MaterialTheme.typography.labelSmall,
                            color = IntakeAccent,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    } else {
                        Text(
                            text = if (energyUnit == "kJ") {
                                "可直接填国内营养成分表的 kJ 数值，自动按 ÷4.184 折算为 kcal"
                            } else {
                                "切换右侧 kcal / kJ 可实时双向换算热量"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                Text(
                    text = "三大营养素（g，选填）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField("碳水 g", carbsText, { carbsText = it }, Modifier.weight(1f))
                    DecimalField("蛋白 g", proteinText, { proteinText = it }, Modifier.weight(1f))
                    DecimalField("脂肪 g", fatText, { fatText = it }, Modifier.weight(1f))
                }

                // Grouped 3-category collapsible full-spectrum nutrients editor
                CollapsibleFullSpectrumPanel(
                    micros = microsState,
                    isEditing = true,
                    initialExpanded = initialExpandMicros,
                    headerTitle = "完整微量元素与脂肪酸明细（选填）",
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
                            text = "保存的同时直接记入今日饮食",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (showError) {
                    Text(
                        text = "请至少填写食物名称和能量数值",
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
                Text("取消")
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
        border = BorderStroke(1.dp, HealthOutlineVariant)
    ) {
        Row(modifier = Modifier.padding(2.dp)) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) HealthPrimary else Color.Transparent
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    text = "标准每份 ${formatOneDecimal(baseAmount)} $unit · ${food.calories} kcal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "快捷选择份数",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val presets = listOf(0.5 to "0.5 份", 1.0 to "1 份", 1.5 to "1.5 份", 2.0 to "2 份")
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
                    label = { Text("自定义分量 ($unit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IntakeSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "本次将计入热量",
                                style = MaterialTheme.typography.labelMedium,
                                color = IntakeAccent
                            )
                            Text(
                                text = "$scaledCal kcal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = IntakeAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "碳水 ${formatOneDecimal(scaledCarbs)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = CarbsAccent
                            )
                            Text(
                                text = "蛋白 ${formatOneDecimal(scaledProtein)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = ProteinAccent
                            )
                            Text(
                                text = "脂肪 ${formatOneDecimal(scaledFat)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = FatAccent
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
                Text("记入今日饮食", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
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
            Toast.makeText(context, "已取消拍照或未获取到照片", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraSafely() {
        runCatching {
            val uri = createTempLabelPhotoUri(context)
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }.onFailure { err ->
            Toast.makeText(context, "无法启动相机：${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraSafely()
        } else {
            Toast.makeText(context, "未授予相机权限，请允许权限或改用相册选图", Toast.LENGTH_LONG).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "拍营养成分表建库",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "对准包装背面的营养成分表（Nutrition Facts）拍照或选图，AI 将自动识别 g/ml/oz、kJ/kcal 与全套微量元素并回填建库表单。",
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
                    Text("直接拍照识别成分表")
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
                    Text("从相册选择成分表照片")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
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
                    color = HealthPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "正在识别营养成分表…",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Text(
                text = "$modelName 正在读取基准份量（g/ml/oz）、能量（kJ/kcal）、三大营养素及微量元素，请稍候。",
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
