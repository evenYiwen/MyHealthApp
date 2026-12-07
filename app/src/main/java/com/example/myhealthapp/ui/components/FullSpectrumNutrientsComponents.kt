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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.theme.healthColors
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
@Composable
fun CollapsibleFullSpectrumPanel(
    micros: MicronutrientTotals,
    isEditing: Boolean,
    initialExpanded: Boolean = false,
    headerTitle: String? = null,
    onMicrosChange: (MicronutrientTotals) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedHeader = headerTitle ?: stringResource(R.string.full_spectrum_default_header)
    var expanded by remember { mutableStateOf(initialExpanded) }
    val healthColors = MaterialTheme.healthColors

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = healthColors.sleepSoftBg.copy(alpha = 0.7f),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = healthColors.sleepAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (expanded) {
                            stringResource(R.string.panel_collapse_prefix, resolvedHeader)
                        } else {
                            stringResource(R.string.panel_expand_prefix, resolvedHeader)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = healthColors.sleepAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = healthColors.sleepAccent,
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
    val healthColors = MaterialTheme.healthColors
    val unitG = stringResource(R.string.unit_g)
    val unitMg = stringResource(R.string.unit_mg)
    val unitMcg = stringResource(R.string.unit_mcg)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Category 1: Fatty Acids, Cholesterol, Fiber & Sugar
        CategorySubHeader("1. ${stringResource(R.string.cat_fatty_and_carbs)}", healthColors.fatAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_sat_fat)} $unitG", micros.saturatedFatG, {
                onMicrosChange(micros.copy(saturatedFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_trans_fat)} $unitG", micros.transFatG, {
                onMicrosChange(micros.copy(transFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_cholesterol)} $unitMg", micros.cholesterolMg, {
                onMicrosChange(micros.copy(cholesterolMg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_mufa)} $unitG", micros.monounsaturatedFatG, {
                onMicrosChange(micros.copy(monounsaturatedFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_pufa)} $unitG", micros.polyunsaturatedFatG, {
                onMicrosChange(micros.copy(polyunsaturatedFatG = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_omega3)} $unitMg", micros.omega3Mg, {
                onMicrosChange(micros.copy(omega3Mg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_fiber)} $unitG", micros.fiberGrams.toDouble(), {
                onMicrosChange(micros.copy(fiberGrams = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_sugar)} $unitG", micros.sugarGrams.toDouble(), {
                onMicrosChange(micros.copy(sugarGrams = it.toFloat()))
            }, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }

        // Category 2: 8 Minerals
        CategorySubHeader("2. ${stringResource(R.string.cat_minerals_8)}", healthColors.stepsAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_sodium)} $unitMg", micros.sodiumMg.toDouble(), {
                onMicrosChange(micros.copy(sodiumMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_potassium)} $unitMg", micros.potassiumMg.toDouble(), {
                onMicrosChange(micros.copy(potassiumMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_calcium)} $unitMg", micros.calciumMg.toDouble(), {
                onMicrosChange(micros.copy(calciumMg = it.toFloat()))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_iron)} $unitMg", micros.ironMg.toDouble(), {
                onMicrosChange(micros.copy(ironMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_magnesium)} $unitMg", micros.magnesiumMg, {
                onMicrosChange(micros.copy(magnesiumMg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_zinc)} $unitMg", micros.zincMg, {
                onMicrosChange(micros.copy(zincMg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_phosphorus)} $unitMg", micros.phosphorusMg, {
                onMicrosChange(micros.copy(phosphorusMg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_selenium)} $unitMcg", micros.seleniumMcg, {
                onMicrosChange(micros.copy(seleniumMcg = it))
            }, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }

        // Category 3: 10 Vitamins
        CategorySubHeader("3. ${stringResource(R.string.cat_vitamins_10)}", healthColors.carbsAccent)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_a)} $unitMcg", micros.vitaminAMcg.toDouble(), {
                onMicrosChange(micros.copy(vitaminAMcg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_b1)} $unitMg", micros.vitaminB1Mg, {
                onMicrosChange(micros.copy(vitaminB1Mg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_b2)} $unitMg", micros.vitaminB2Mg, {
                onMicrosChange(micros.copy(vitaminB2Mg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_b6)} $unitMg", micros.vitaminB6Mg, {
                onMicrosChange(micros.copy(vitaminB6Mg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_b12)} $unitMcg", micros.vitaminB12Mcg, {
                onMicrosChange(micros.copy(vitaminB12Mcg = it))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_folate)} $unitMcg", micros.folateMcg, {
                onMicrosChange(micros.copy(folateMcg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_c)} $unitMg", micros.vitaminCMg.toDouble(), {
                onMicrosChange(micros.copy(vitaminCMg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_d)} $unitMcg", micros.vitaminDMcg.toDouble(), {
                onMicrosChange(micros.copy(vitaminDMcg = it.toFloat()))
            }, Modifier.weight(1f))
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_e)} $unitMg", micros.vitaminEMg, {
                onMicrosChange(micros.copy(vitaminEMg = it))
            }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NutrientDecimalField("${stringResource(R.string.nutrient_vit_k)} $unitMcg", micros.vitaminKMcg, {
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
    val healthColors = MaterialTheme.healthColors
    val unitG = stringResource(R.string.unit_g)
    val unitMg = stringResource(R.string.unit_mg)
    val unitMcg = stringResource(R.string.unit_mcg)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CategorySubHeader(stringResource(R.string.cat_fatty_and_carbs), healthColors.fatAccent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_sat_fat)} ${formatUpToTwoDecimals(micros.saturatedFatG)}$unitG")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_trans_fat)} ${formatUpToTwoDecimals(micros.transFatG)}$unitG")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_mufa)} ${formatUpToTwoDecimals(micros.monounsaturatedFatG)}$unitG")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_pufa)} ${formatUpToTwoDecimals(micros.polyunsaturatedFatG)}$unitG")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_omega3)} ${formatUpToTwoDecimals(micros.omega3Mg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_cholesterol)} ${formatUpToTwoDecimals(micros.cholesterolMg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_fiber)} ${formatUpToTwoDecimals(micros.fiberGrams.toDouble())}$unitG")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_sugar)} ${formatUpToTwoDecimals(micros.sugarGrams.toDouble())}$unitG")
        }

        CategorySubHeader(stringResource(R.string.cat_minerals_8), healthColors.stepsAccent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_sodium)} ${formatUpToTwoDecimals(micros.sodiumMg.toDouble())}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_potassium)} ${formatUpToTwoDecimals(micros.potassiumMg.toDouble())}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_calcium)} ${formatUpToTwoDecimals(micros.calciumMg.toDouble())}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_iron)} ${formatUpToTwoDecimals(micros.ironMg.toDouble())}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_magnesium)} ${formatUpToTwoDecimals(micros.magnesiumMg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_zinc)} ${formatUpToTwoDecimals(micros.zincMg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_phosphorus)} ${formatUpToTwoDecimals(micros.phosphorusMg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_selenium)} ${formatUpToTwoDecimals(micros.seleniumMcg)}$unitMcg")
        }

        CategorySubHeader(stringResource(R.string.cat_vitamins_10), healthColors.carbsAccent)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_a)} ${formatUpToTwoDecimals(micros.vitaminAMcg.toDouble())}$unitMcg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_b1)} ${formatUpToTwoDecimals(micros.vitaminB1Mg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_b2)} ${formatUpToTwoDecimals(micros.vitaminB2Mg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_b6)} ${formatUpToTwoDecimals(micros.vitaminB6Mg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_b12)} ${formatUpToTwoDecimals(micros.vitaminB12Mcg)}$unitMcg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_folate)} ${formatUpToTwoDecimals(micros.folateMcg)}$unitMcg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_c)} ${formatUpToTwoDecimals(micros.vitaminCMg.toDouble())}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_d)} ${formatUpToTwoDecimals(micros.vitaminDMcg.toDouble())}$unitMcg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_e)} ${formatUpToTwoDecimals(micros.vitaminEMg)}$unitMg")
            ReadOnlyMicroChip("${stringResource(R.string.nutrient_vit_k)} ${formatUpToTwoDecimals(micros.vitaminKMcg)}$unitMcg")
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
    val healthColors = MaterialTheme.healthColors
    val unitG = stringResource(R.string.unit_g)
    val unitMg = stringResource(R.string.unit_mg)
    val unitMcg = stringResource(R.string.unit_mcg)

    data class CompactTarget(
        val label: String,
        val current: Double,
        val target: Double,
        val unit: String,
        val isUpperLimit: Boolean = false
    )

    val fattyGroup = listOf(
        CompactTarget(stringResource(R.string.nutrient_sat_fat_limit), micros.saturatedFatG, 20.0, unitG, isUpperLimit = true),
        CompactTarget(stringResource(R.string.nutrient_trans_fat_limit), micros.transFatG, 2.0, unitG, isUpperLimit = true),
        CompactTarget(stringResource(R.string.nutrient_mufa), micros.monounsaturatedFatG, 25.0, unitG),
        CompactTarget(stringResource(R.string.nutrient_pufa), micros.polyunsaturatedFatG, 18.0, unitG),
        CompactTarget(stringResource(R.string.nutrient_omega3), micros.omega3Mg, 1100.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_cholesterol_limit), micros.cholesterolMg, 300.0, unitMg, isUpperLimit = true),
        CompactTarget(stringResource(R.string.nutrient_fiber), micros.fiberGrams.toDouble(), 25.0, unitG),
        CompactTarget(stringResource(R.string.nutrient_sugar_limit), micros.sugarGrams.toDouble(), 30.0, unitG, isUpperLimit = true)
    )

    val mineralGroup = listOf(
        CompactTarget(stringResource(R.string.nutrient_sodium_limit), micros.sodiumMg.toDouble(), 2300.0, unitMg, isUpperLimit = true),
        CompactTarget(stringResource(R.string.nutrient_potassium), micros.potassiumMg.toDouble(), 3500.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_calcium), micros.calciumMg.toDouble(), 1000.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_iron), micros.ironMg.toDouble(), 18.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_magnesium), micros.magnesiumMg, 330.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_zinc), micros.zincMg, 11.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_phosphorus), micros.phosphorusMg, 700.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_selenium), micros.seleniumMcg, 60.0, unitMcg)
    )

    val vitaminGroup = listOf(
        CompactTarget(stringResource(R.string.nutrient_vit_a), micros.vitaminAMcg.toDouble(), 800.0, unitMcg),
        CompactTarget(stringResource(R.string.nutrient_vit_b1), micros.vitaminB1Mg, 1.3, unitMg),
        CompactTarget(stringResource(R.string.nutrient_vit_b2), micros.vitaminB2Mg, 1.3, unitMg),
        CompactTarget(stringResource(R.string.nutrient_vit_b6), micros.vitaminB6Mg, 1.4, unitMg),
        CompactTarget(stringResource(R.string.nutrient_vit_b12), micros.vitaminB12Mcg, 2.4, unitMcg),
        CompactTarget(stringResource(R.string.nutrient_folate), micros.folateMcg, 400.0, unitMcg),
        CompactTarget(stringResource(R.string.nutrient_vit_c), micros.vitaminCMg.toDouble(), 100.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_vit_d), micros.vitaminDMcg.toDouble(), 15.0, unitMcg),
        CompactTarget(stringResource(R.string.nutrient_vit_e), micros.vitaminEMg, 14.0, unitMg),
        CompactTarget(stringResource(R.string.nutrient_vit_k), micros.vitaminKMcg, 80.0, unitMcg)
    )

    val baseTitle = stringResource(R.string.full_spectrum_default_header)

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = healthColors.sleepSoftBg.copy(alpha = 0.7f),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = healthColors.sleepAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (expanded) {
                            stringResource(R.string.panel_collapse_prefix, baseTitle)
                        } else {
                            stringResource(R.string.panel_expand_prefix, baseTitle)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = healthColors.sleepAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = healthColors.sleepAccent,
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
                CategorySubHeader(stringResource(R.string.cat_fatty_and_carbs), healthColors.fatAccent)
                fattyGroup.forEach { item ->
                    CompactProgressRow(item.label, item.current, item.target, item.unit, healthColors.fatAccent, item.isUpperLimit)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CategorySubHeader(stringResource(R.string.cat_minerals_8), healthColors.stepsAccent)
                mineralGroup.forEach { item ->
                    CompactProgressRow(item.label, item.current, item.target, item.unit, healthColors.stepsAccent, item.isUpperLimit)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CategorySubHeader(stringResource(R.string.cat_vitamins_10), healthColors.carbsAccent)
                vitaminGroup.forEach { item ->
                    CompactProgressRow(item.label, item.current, item.target, item.unit, healthColors.proteinAccent, item.isUpperLimit)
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
    val burnAccent = MaterialTheme.healthColors.burnAccent
    val progress = if (target > 0.0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
    val over = isUpperLimit && current > target
    val color = if (over) burnAccent else accent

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
                color = if (over) burnAccent else MaterialTheme.colorScheme.onSurfaceVariant,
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
