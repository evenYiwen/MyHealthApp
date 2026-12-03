package com.example.myhealthapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.theme.BurnAccent
import com.example.myhealthapp.ui.theme.CarbsAccent
import com.example.myhealthapp.ui.theme.FatAccent
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.ProteinAccent
import com.example.myhealthapp.ui.theme.SleepAccent
import com.example.myhealthapp.ui.theme.SleepSoftBg
import com.example.myhealthapp.ui.theme.StepsAccent
import java.util.Locale

fun formatUpToTwoDecimals(value: Double): String {
    return when {
        value % 1.0 == 0.0 -> value.toInt().toString()
        (value * 10.0) % 1.0 == 0.0 -> String.format(Locale.US, "%.1f", value)
        else -> String.format(Locale.US, "%.2f", value)
    }
}

/**
 * Collapsible 3-category full-spectrum nutrient editor/viewer used inside:
 * - FoodEntryEditDialog (custom food create/edit & manual entry)
 * - AiNutritionChatScreen's EditableFoodConfirmationCard (both read-only pills and inline edit mode)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollapsibleFullSpectrumPanel(
    micros: MicronutrientTotals,
    isEditing: Boolean,
    initialExpanded: Boolean = false,
    headerTitle: String = "完整微量元素与脂肪酸明细",
    onMicrosChange: (MicronutrientTotals) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(initialExpanded) }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SleepSoftBg.copy(alpha = 0.6f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = SleepAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (expanded) "收起$headerTitle" else headerTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = SleepAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = SleepAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            if (isEditing) {
                FullSpectrumEditableFields(
                    micros = micros,
                    onMicrosChange = onMicrosChange,
                    modifier = Modifier.padding(top = 10.dp)
                )
            } else {
                FullSpectrumReadOnlyGroups(
                    micros = micros,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun FullSpectrumEditableFields(
    micros: MicronutrientTotals,
    onMicrosChange: (MicronutrientTotals) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Category 1: Fatty Acids, Cholesterol, Fiber & Sugar
        CategorySubHeader("1. 脂肪酸、胆固醇与碳水细分", FatAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("饱和脂肪 g", micros.saturatedFatG, {
                onMicrosChange(micros.copy(saturatedFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("反式脂肪 g", micros.transFatG, {
                onMicrosChange(micros.copy(transFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("胆固醇 mg", micros.cholesterolMg, {
                onMicrosChange(micros.copy(cholesterolMg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("单不饱和 g", micros.monounsaturatedFatG, {
                onMicrosChange(micros.copy(monounsaturatedFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("多不饱和 g", micros.polyunsaturatedFatG, {
                onMicrosChange(micros.copy(polyunsaturatedFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("Omega-3 mg", micros.omega3Mg, {
                onMicrosChange(micros.copy(omega3Mg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("膳食纤维 g", micros.fiberGrams.toDouble(), {
                onMicrosChange(micros.copy(fiberGrams = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("糖分 g", micros.sugarGrams.toDouble(), {
                onMicrosChange(micros.copy(sugarGrams = it.toFloat()))
            }, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }

        // Category 2: 8 Minerals
        CategorySubHeader("2. 矿物质（8项）", StepsAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("钠 mg", micros.sodiumMg.toDouble(), {
                onMicrosChange(micros.copy(sodiumMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("钾 mg", micros.potassiumMg.toDouble(), {
                onMicrosChange(micros.copy(potassiumMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("钙 mg", micros.calciumMg.toDouble(), {
                onMicrosChange(micros.copy(calciumMg = it.toFloat()))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("铁 mg", micros.ironMg.toDouble(), {
                onMicrosChange(micros.copy(ironMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("镁 mg", micros.magnesiumMg, {
                onMicrosChange(micros.copy(magnesiumMg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("锌 mg", micros.zincMg, {
                onMicrosChange(micros.copy(zincMg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("磷 mg", micros.phosphorusMg, {
                onMicrosChange(micros.copy(phosphorusMg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("硒 mcg", micros.seleniumMcg, {
                onMicrosChange(micros.copy(seleniumMcg = it))
            }, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }

        // Category 3: 10 Vitamins
        CategorySubHeader("3. 维生素（10项）", CarbsAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("维A mcg", micros.vitaminAMcg.toDouble(), {
                onMicrosChange(micros.copy(vitaminAMcg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("维B1 mg", micros.vitaminB1Mg, {
                onMicrosChange(micros.copy(vitaminB1Mg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("维B2 mg", micros.vitaminB2Mg, {
                onMicrosChange(micros.copy(vitaminB2Mg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("维B6 mg", micros.vitaminB6Mg, {
                onMicrosChange(micros.copy(vitaminB6Mg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("维B12 mcg", micros.vitaminB12Mcg, {
                onMicrosChange(micros.copy(vitaminB12Mcg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("叶酸 mcg", micros.folateMcg, {
                onMicrosChange(micros.copy(folateMcg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("维C mg", micros.vitaminCMg.toDouble(), {
                onMicrosChange(micros.copy(vitaminCMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("维D mcg", micros.vitaminDMcg.toDouble(), {
                onMicrosChange(micros.copy(vitaminDMcg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("维E mg", micros.vitaminEMg, {
                onMicrosChange(micros.copy(vitaminEMg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("维K mcg", micros.vitaminKMcg, {
                onMicrosChange(micros.copy(vitaminKMcg = it))
            }, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullSpectrumReadOnlyGroups(
    micros: MicronutrientTotals,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CategorySubHeader("脂肪酸、胆固醇与碳水细分", FatAccent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReadOnlyMicroChip("饱和脂肪 ${formatUpToTwoDecimals(micros.saturatedFatG)}g")
            ReadOnlyMicroChip("反式脂肪 ${formatUpToTwoDecimals(micros.transFatG)}g")
            ReadOnlyMicroChip("单不饱和 ${formatUpToTwoDecimals(micros.monounsaturatedFatG)}g")
            ReadOnlyMicroChip("多不饱和 ${formatUpToTwoDecimals(micros.polyunsaturatedFatG)}g")
            ReadOnlyMicroChip("Omega-3 ${formatUpToTwoDecimals(micros.omega3Mg)}mg")
            ReadOnlyMicroChip("胆固醇 ${formatUpToTwoDecimals(micros.cholesterolMg)}mg")
            ReadOnlyMicroChip("膳食纤维 ${formatUpToTwoDecimals(micros.fiberGrams.toDouble())}g")
            ReadOnlyMicroChip("糖分 ${formatUpToTwoDecimals(micros.sugarGrams.toDouble())}g")
        }

        CategorySubHeader("矿物质（8项）", StepsAccent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReadOnlyMicroChip("钠 ${formatUpToTwoDecimals(micros.sodiumMg.toDouble())}mg")
            ReadOnlyMicroChip("钾 ${formatUpToTwoDecimals(micros.potassiumMg.toDouble())}mg")
            ReadOnlyMicroChip("钙 ${formatUpToTwoDecimals(micros.calciumMg.toDouble())}mg")
            ReadOnlyMicroChip("铁 ${formatUpToTwoDecimals(micros.ironMg.toDouble())}mg")
            ReadOnlyMicroChip("镁 ${formatUpToTwoDecimals(micros.magnesiumMg)}mg")
            ReadOnlyMicroChip("锌 ${formatUpToTwoDecimals(micros.zincMg)}mg")
            ReadOnlyMicroChip("磷 ${formatUpToTwoDecimals(micros.phosphorusMg)}mg")
            ReadOnlyMicroChip("硒 ${formatUpToTwoDecimals(micros.seleniumMcg)}mcg")
        }

        CategorySubHeader("维生素（10项）", CarbsAccent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReadOnlyMicroChip("维A ${formatUpToTwoDecimals(micros.vitaminAMcg.toDouble())}mcg")
            ReadOnlyMicroChip("维B1 ${formatUpToTwoDecimals(micros.vitaminB1Mg)}mg")
            ReadOnlyMicroChip("维B2 ${formatUpToTwoDecimals(micros.vitaminB2Mg)}mg")
            ReadOnlyMicroChip("维B6 ${formatUpToTwoDecimals(micros.vitaminB6Mg)}mg")
            ReadOnlyMicroChip("维B12 ${formatUpToTwoDecimals(micros.vitaminB12Mcg)}mcg")
            ReadOnlyMicroChip("叶酸 ${formatUpToTwoDecimals(micros.folateMcg)}mcg")
            ReadOnlyMicroChip("维C ${formatUpToTwoDecimals(micros.vitaminCMg.toDouble())}mg")
            ReadOnlyMicroChip("维D ${formatUpToTwoDecimals(micros.vitaminDMcg.toDouble())}mcg")
            ReadOnlyMicroChip("维E ${formatUpToTwoDecimals(micros.vitaminEMg)}mg")
            ReadOnlyMicroChip("维K ${formatUpToTwoDecimals(micros.vitaminKMcg)}mcg")
        }
    }
}

/**
 * Collapsible 3-category daily cumulative progress panel for TodayScreen's nutrition card.
 */
@Composable
fun CollapsibleTodayFullSpectrumProgress(
    micros: MicronutrientTotals,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    data class CompactTarget(
        val label: String,
        val current: Double,
        val target: Double,
        val unit: String,
        val isUpperLimit: Boolean = false
    )

    val fattyGroup = listOf(
        CompactTarget("饱和脂肪 (上限)", micros.saturatedFatG, 20.0, "g", isUpperLimit = true),
        CompactTarget("反式脂肪 (上限)", micros.transFatG, 2.0, "g", isUpperLimit = true),
        CompactTarget("单不饱和脂肪", micros.monounsaturatedFatG, 25.0, "g"),
        CompactTarget("多不饱和脂肪", micros.polyunsaturatedFatG, 18.0, "g"),
        CompactTarget("Omega-3", micros.omega3Mg, 1100.0, "mg"),
        CompactTarget("胆固醇 (上限)", micros.cholesterolMg, 300.0, "mg", isUpperLimit = true),
        CompactTarget("膳食纤维", micros.fiberGrams.toDouble(), 25.0, "g"),
        CompactTarget("糖分 (上限)", micros.sugarGrams.toDouble(), 30.0, "g", isUpperLimit = true)
    )

    val mineralGroup = listOf(
        CompactTarget("钠 (上限)", micros.sodiumMg.toDouble(), 2300.0, "mg", isUpperLimit = true),
        CompactTarget("钾", micros.potassiumMg.toDouble(), 3500.0, "mg"),
        CompactTarget("钙", micros.calciumMg.toDouble(), 1000.0, "mg"),
        CompactTarget("铁", micros.ironMg.toDouble(), 18.0, "mg"),
        CompactTarget("镁", micros.magnesiumMg, 330.0, "mg"),
        CompactTarget("锌", micros.zincMg, 11.0, "mg"),
        CompactTarget("磷", micros.phosphorusMg, 700.0, "mg"),
        CompactTarget("硒", micros.seleniumMcg, 60.0, "mcg")
    )

    val vitaminGroup = listOf(
        CompactTarget("维生素 A", micros.vitaminAMcg.toDouble(), 800.0, "mcg"),
        CompactTarget("维生素 B1", micros.vitaminB1Mg, 1.3, "mg"),
        CompactTarget("维生素 B2", micros.vitaminB2Mg, 1.3, "mg"),
        CompactTarget("维生素 B6", micros.vitaminB6Mg, 1.4, "mg"),
        CompactTarget("维生素 B12", micros.vitaminB12Mcg, 2.4, "mcg"),
        CompactTarget("叶酸", micros.folateMcg, 400.0, "mcg"),
        CompactTarget("维生素 C", micros.vitaminCMg.toDouble(), 100.0, "mg"),
        CompactTarget("维生素 D", micros.vitaminDMcg.toDouble(), 15.0, "mcg"),
        CompactTarget("维生素 E", micros.vitaminEMg, 14.0, "mg"),
        CompactTarget("维生素 K", micros.vitaminKMcg, 80.0, "mcg")
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SleepSoftBg.copy(alpha = 0.6f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = SleepAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (expanded) "收起完整微量元素与脂肪酸明细" else "展开完整微量元素与脂肪酸明细",
                        style = MaterialTheme.typography.labelMedium,
                        color = SleepAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = SleepAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategorySubHeader("脂肪酸、胆固醇与碳水细分", FatAccent)
                fattyGroup.forEach { item ->
                    CompactProgressRow(item.label, item.current, item.target, item.unit, FatAccent, item.isUpperLimit)
                }

                HorizontalDivider(color = HealthOutlineVariant)
                CategorySubHeader("矿物质（8项）", StepsAccent)
                mineralGroup.forEach { item ->
                    CompactProgressRow(item.label, item.current, item.target, item.unit, StepsAccent, item.isUpperLimit)
                }

                HorizontalDivider(color = HealthOutlineVariant)
                CategorySubHeader("维生素（10项）", CarbsAccent)
                vitaminGroup.forEach { item ->
                    CompactProgressRow(item.label, item.current, item.target, item.unit, ProteinAccent, item.isUpperLimit)
                }
            }
        }
    }
}

@Composable
private fun CompactProgressRow(
    label: String,
    current: Double,
    target: Double,
    unit: String,
    accent: Color,
    isUpperLimit: Boolean
) {
    val progress = if (target > 0.0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
    val over = isUpperLimit && current > target
    val color = if (over) BurnAccent else accent

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${formatUpToTwoDecimals(current)} / ${formatUpToTwoDecimals(target)} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = if (over) BurnAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.14f),
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun CategorySubHeader(title: String, accent: Color) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun ReadOnlyMicroChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun NutrientDecimalField(
    label: String,
    initialValue: Double,
    onValueParsed: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember {
        mutableStateOf(if (initialValue > 0.0) formatUpToTwoDecimals(initialValue) else "")
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' }
            text = filtered
            onValueParsed(filtered.toDoubleOrNull() ?: 0.0)
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    )
}
