package com.example.myhealthapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.formatUpToTwoDecimals
import com.example.myhealthapp.ui.theme.healthColors
import com.example.myhealthapp.ui.viewmodel.TodaySummaryUiState

private data class NutrientRowSpec(
    val name: String,
    val current: Double,
    val target: Double,
    val unit: String,
    val accent: Color,
    val track: Color,
    val isUpperLimit: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MicronutrientsScreen(
    summary: TodaySummaryUiState,
    micros: MicronutrientTotals,
    onNavigateBack: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    val unitKcal = stringResource(R.string.unit_kcal)
    val unitG = stringResource(R.string.unit_g)
    val unitMg = stringResource(R.string.unit_mg)
    val unitMcg = stringResource(R.string.unit_mcg)

    val macroAndFattyRows = listOf(
        NutrientRowSpec(stringResource(R.string.nutrient_total_calories), summary.consumedCalories.toDouble(), summary.targetCalories.toDouble(), unitKcal, healthColors.intakeAccent, healthColors.intakeSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_carbs), summary.consumedCarbs, summary.targetCarbs.toDouble(), unitG, healthColors.carbsAccent, healthColors.carbsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_fiber), micros.fiberGrams.toDouble(), 25.0, unitG, healthColors.stepsAccent, healthColors.stepsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_sugar_limit), micros.sugarGrams.toDouble(), 30.0, unitG, healthColors.burnAccent, healthColors.burnSoftBg, isUpperLimit = true),
        NutrientRowSpec(stringResource(R.string.nutrient_protein), summary.consumedProtein, summary.targetProtein.toDouble(), unitG, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_fat), summary.consumedFat, summary.targetFat.toDouble(), unitG, healthColors.fatAccent, healthColors.fatSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_sat_fat_limit), micros.saturatedFatG, 20.0, unitG, healthColors.burnAccent, healthColors.burnSoftBg, isUpperLimit = true),
        NutrientRowSpec(stringResource(R.string.nutrient_trans_fat_limit), micros.transFatG, 2.0, unitG, healthColors.burnAccent, healthColors.burnSoftBg, isUpperLimit = true),
        NutrientRowSpec(stringResource(R.string.nutrient_mufa), micros.monounsaturatedFatG, 25.0, unitG, healthColors.fatAccent, healthColors.fatSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_pufa), micros.polyunsaturatedFatG, 18.0, unitG, healthColors.fatAccent, healthColors.fatSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_omega3_full), micros.omega3Mg, 1100.0, unitMg, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_cholesterol_limit), micros.cholesterolMg, 300.0, unitMg, healthColors.burnAccent, healthColors.burnSoftBg, isUpperLimit = true)
    )

    val mineralRows = listOf(
        NutrientRowSpec(stringResource(R.string.nutrient_sodium_limit), micros.sodiumMg.toDouble(), 2300.0, unitMg, healthColors.burnAccent, healthColors.burnSoftBg, isUpperLimit = true),
        NutrientRowSpec(stringResource(R.string.nutrient_potassium), micros.potassiumMg.toDouble(), 3500.0, unitMg, healthColors.stepsAccent, healthColors.stepsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_calcium), micros.calciumMg.toDouble(), 1000.0, unitMg, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_iron), micros.ironMg.toDouble(), 18.0, unitMg, healthColors.intakeAccent, healthColors.intakeSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_magnesium), micros.magnesiumMg, 330.0, unitMg, healthColors.stepsAccent, healthColors.stepsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_zinc), micros.zincMg, 11.0, unitMg, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_phosphorus), micros.phosphorusMg, 700.0, unitMg, healthColors.carbsAccent, healthColors.carbsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_selenium), micros.seleniumMcg, 60.0, unitMcg, healthColors.sleepAccent, healthColors.sleepSoftBg)
    )

    val vitaminRows = listOf(
        NutrientRowSpec(stringResource(R.string.nutrient_vit_a), micros.vitaminAMcg.toDouble(), 800.0, unitMcg, healthColors.carbsAccent, healthColors.carbsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_b1_full), micros.vitaminB1Mg, 1.3, unitMg, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_b2_full), micros.vitaminB2Mg, 1.3, unitMg, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_b6), micros.vitaminB6Mg, 1.4, unitMg, healthColors.proteinAccent, healthColors.proteinSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_b12), micros.vitaminB12Mcg, 2.4, unitMcg, healthColors.sleepAccent, healthColors.sleepSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_folate), micros.folateMcg, 400.0, unitMcg, healthColors.stepsAccent, healthColors.stepsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_c), micros.vitaminCMg.toDouble(), 100.0, unitMg, healthColors.stepsAccent, healthColors.stepsSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_d), micros.vitaminDMcg.toDouble(), 15.0, unitMcg, healthColors.sleepAccent, healthColors.sleepSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_e), micros.vitaminEMg, 14.0, unitMg, healthColors.fatAccent, healthColors.fatSoftBg),
        NutrientRowSpec(stringResource(R.string.nutrient_vit_k), micros.vitaminKMcg, 80.0, unitMcg, healthColors.intakeAccent, healthColors.intakeSoftBg)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.micro_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.micro_screen_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NutrientSectionCard(
                    title = stringResource(R.string.cat_macros_and_fatty),
                    rows = macroAndFattyRows
                )
            }
            item {
                NutrientSectionCard(
                    title = stringResource(R.string.cat_minerals_8),
                    rows = mineralRows
                )
            }
            item {
                NutrientSectionCard(
                    title = stringResource(R.string.cat_vitamins_10),
                    rows = vitaminRows
                )
            }
            item {
                Text(
                    text = stringResource(R.string.micro_footnote),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun NutrientSectionCard(
    title: String,
    rows: List<NutrientRowSpec>
) {
    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.micro_intake_vs_target),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        rows.forEachIndexed { index, spec ->
            MyFitnessPalNutrientRow(spec = spec)
            if (index < rows.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun MyFitnessPalNutrientRow(spec: NutrientRowSpec) {
    val ratio = if (spec.target > 0.0) (spec.current / spec.target).toFloat() else 0f
    val clampedProgress = ratio.coerceIn(0f, 1f)
    val percent = (ratio * 100f).toInt()
    val diff = spec.target - spec.current
    val overLimit = spec.isUpperLimit && spec.current > spec.target
    val barColor = if (overLimit) MaterialTheme.colorScheme.error else spec.accent

    val statusText = when {
        overLimit -> stringResource(R.string.micro_status_over, formatUpToTwoDecimals(-diff), spec.unit)
        diff > 0.0 -> stringResource(R.string.micro_status_remaining, formatUpToTwoDecimals(diff), spec.unit)
        else -> stringResource(R.string.micro_status_met, percent)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (overLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${formatUpToTwoDecimals(spec.current)} / ${formatUpToTwoDecimals(spec.target)} ${spec.unit}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (overLimit) MaterialTheme.colorScheme.errorContainer else spec.track
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = barColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { clampedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = spec.track,
            strokeCap = StrokeCap.Round
        )
    }
}
