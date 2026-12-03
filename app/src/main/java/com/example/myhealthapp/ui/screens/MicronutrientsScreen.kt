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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.formatUpToTwoDecimals
import com.example.myhealthapp.ui.theme.BurnAccent
import com.example.myhealthapp.ui.theme.BurnSoftBg
import com.example.myhealthapp.ui.theme.CarbsAccent
import com.example.myhealthapp.ui.theme.CarbsSoftBg
import com.example.myhealthapp.ui.theme.FatAccent
import com.example.myhealthapp.ui.theme.FatSoftBg
import com.example.myhealthapp.ui.theme.HealthBackground
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.IntakeSoftBg
import com.example.myhealthapp.ui.theme.ProteinAccent
import com.example.myhealthapp.ui.theme.ProteinSoftBg
import com.example.myhealthapp.ui.theme.SleepAccent
import com.example.myhealthapp.ui.theme.SleepSoftBg
import com.example.myhealthapp.ui.theme.StepsAccent
import com.example.myhealthapp.ui.theme.StepsSoftBg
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
    val macroAndFattyRows = listOf(
        NutrientRowSpec("总热量", summary.consumedCalories.toDouble(), summary.targetCalories.toDouble(), "kcal", IntakeAccent, IntakeSoftBg),
        NutrientRowSpec("碳水化合物", summary.consumedCarbs, summary.targetCarbs.toDouble(), "g", CarbsAccent, CarbsSoftBg),
        NutrientRowSpec("膳食纤维", micros.fiberGrams.toDouble(), 25.0, "g", StepsAccent, StepsSoftBg),
        NutrientRowSpec("糖分（上限参考）", micros.sugarGrams.toDouble(), 30.0, "g", BurnAccent, BurnSoftBg, isUpperLimit = true),
        NutrientRowSpec("蛋白质", summary.consumedProtein, summary.targetProtein.toDouble(), "g", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("脂肪", summary.consumedFat, summary.targetFat.toDouble(), "g", FatAccent, FatSoftBg),
        NutrientRowSpec("饱和脂肪（上限参考）", micros.saturatedFatG, 20.0, "g", BurnAccent, BurnSoftBg, isUpperLimit = true),
        NutrientRowSpec("反式脂肪（上限参考）", micros.transFatG, 2.0, "g", BurnAccent, BurnSoftBg, isUpperLimit = true),
        NutrientRowSpec("单不饱和脂肪", micros.monounsaturatedFatG, 25.0, "g", FatAccent, FatSoftBg),
        NutrientRowSpec("多不饱和脂肪", micros.polyunsaturatedFatG, 18.0, "g", FatAccent, FatSoftBg),
        NutrientRowSpec("Omega-3 脂肪酸", micros.omega3Mg, 1100.0, "mg", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("胆固醇（上限参考）", micros.cholesterolMg, 300.0, "mg", BurnAccent, BurnSoftBg, isUpperLimit = true)
    )

    val mineralRows = listOf(
        NutrientRowSpec("钠（上限参考）", micros.sodiumMg.toDouble(), 2300.0, "mg", BurnAccent, BurnSoftBg, isUpperLimit = true),
        NutrientRowSpec("钾", micros.potassiumMg.toDouble(), 3500.0, "mg", StepsAccent, StepsSoftBg),
        NutrientRowSpec("钙", micros.calciumMg.toDouble(), 1000.0, "mg", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("铁", micros.ironMg.toDouble(), 18.0, "mg", IntakeAccent, IntakeSoftBg),
        NutrientRowSpec("镁", micros.magnesiumMg, 330.0, "mg", StepsAccent, StepsSoftBg),
        NutrientRowSpec("锌", micros.zincMg, 11.0, "mg", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("磷", micros.phosphorusMg, 700.0, "mg", CarbsAccent, CarbsSoftBg),
        NutrientRowSpec("硒", micros.seleniumMcg, 60.0, "mcg", SleepAccent, SleepSoftBg)
    )

    val vitaminRows = listOf(
        NutrientRowSpec("维生素 A", micros.vitaminAMcg.toDouble(), 800.0, "mcg", CarbsAccent, CarbsSoftBg),
        NutrientRowSpec("维生素 B1（硫胺素）", micros.vitaminB1Mg, 1.3, "mg", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("维生素 B2（核黄素）", micros.vitaminB2Mg, 1.3, "mg", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("维生素 B6", micros.vitaminB6Mg, 1.4, "mg", ProteinAccent, ProteinSoftBg),
        NutrientRowSpec("维生素 B12", micros.vitaminB12Mcg, 2.4, "mcg", SleepAccent, SleepSoftBg),
        NutrientRowSpec("叶酸", micros.folateMcg, 400.0, "mcg", StepsAccent, StepsSoftBg),
        NutrientRowSpec("维生素 C", micros.vitaminCMg.toDouble(), 100.0, "mg", StepsAccent, StepsSoftBg),
        NutrientRowSpec("维生素 D", micros.vitaminDMcg.toDouble(), 15.0, "mcg", SleepAccent, SleepSoftBg),
        NutrientRowSpec("维生素 E", micros.vitaminEMg, 14.0, "mg", FatAccent, FatSoftBg),
        NutrientRowSpec("维生素 K", micros.vitaminKMcg, 80.0, "mcg", IntakeAccent, IntakeSoftBg)
    )

    Scaffold(
        containerColor = HealthBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "全谱系营养素与微量元素",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "脂肪酸 · 8项矿物质 · 10项维生素（今日累计 vs 每日参考）",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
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
                    title = "热量、碳水细分与脂肪酸",
                    rows = macroAndFattyRows
                )
            }
            item {
                NutrientSectionCard(
                    title = "核心矿物质（8项）",
                    rows = mineralRows
                )
            }
            item {
                NutrientSectionCard(
                    title = "关键维生素（10项）",
                    rows = vitaminRows
                )
            }
            item {
                Text(
                    text = "注：推荐目标值参考成人日常营养摄入标准（DRIs），糖分、饱和脂肪、反式脂肪、胆固醇与钠为建议上限。",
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
                text = "已摄入 / 目标",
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
                    color = HealthOutlineVariant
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
        overLimit -> "超标 ${formatUpToTwoDecimals(-diff)} ${spec.unit}"
        diff > 0.0 -> "剩余 ${formatUpToTwoDecimals(diff)} ${spec.unit}"
        else -> "已达标 ($percent%)"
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
