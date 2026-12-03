package com.example.myhealthapp.data.backup

import com.example.myhealthapp.data.local.FoodEntryEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DietCsvExporter {

    const val UTF8_BOM = "\uFEFF"

    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private val HEADERS = listOf(
        "日期",
        "时间",
        "食物名称",
        "份量及单位",
        "热量(kcal)",
        "蛋白质(g)",
        "碳水(g)",
        "脂肪(g)",
        "膳食纤维(g)",
        "糖分(g)",
        "饱和脂肪(g)",
        "反式脂肪(g)",
        "单不饱和脂肪(g)",
        "poly不饱和脂肪(g)".replace("poly", "多"),
        "Omega-3(mg)",
        "胆固醇(mg)",
        "钠(mg)",
        "钾(mg)",
        "钙(mg)",
        "铁(mg)",
        "镁(mg)",
        "锌(mg)",
        "磷(mg)",
        "硒(mcg)",
        "维生素A(mcg)",
        "维生素B1(mg)",
        "维生素B2(mg)",
        "维生素B6(mg)",
        "维生素B12(mcg)",
        "叶酸(mcg)",
        "维生素C(mg)",
        "维生素D(mcg)",
        "维生素E(mg)",
        "维生素K(mcg)",
        "记录来源"
    )

    /**
     * Exports food log entries into a UTF-8 with BOM CSV string sorted by date DESC, timestamp DESC.
     */
    fun exportToCsv(
        entries: List<FoodEntryEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sorted = entries.sortedWith(
            compareByDescending<FoodEntryEntity> { it.date }
                .thenByDescending { it.timestamp }
        )

        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(HEADERS.joinToString(",") { escapeCsv(it) })
        sb.append("\r\n")

        for (entry in sorted) {
            val timeStr = Instant.ofEpochMilli(entry.timestamp)
                .atZone(zoneId)
                .toLocalTime()
                .format(timeFormatter)
            val unit = entry.servingUnit.ifBlank { "g" }
            val portionWithUnit = "${formatNumber(entry.grams)}$unit"
            val sourceLabel = when (entry.source.uppercase(Locale.US)) {
                "AI" -> "AI识别"
                "LIBRARY" -> "常用食物库"
                else -> "手动录入"
            }

            val row = listOf(
                entry.date,
                timeStr,
                entry.name,
                portionWithUnit,
                entry.calories.toString(),
                formatNumber(entry.protein),
                formatNumber(entry.carbs),
                formatNumber(entry.fat),
                formatNumber(entry.fiberGrams.toDouble()),
                formatNumber(entry.sugarGrams.toDouble()),
                formatNumber(entry.saturatedFatG),
                formatNumber(entry.transFatG),
                formatNumber(entry.monounsaturatedFatG),
                formatNumber(entry.polyunsaturatedFatG),
                formatNumber(entry.omega3Mg),
                formatNumber(entry.cholesterolMg),
                formatNumber(entry.sodiumMg.toDouble()),
                formatNumber(entry.potassiumMg.toDouble()),
                formatNumber(entry.calciumMg.toDouble()),
                formatNumber(entry.ironMg.toDouble()),
                formatNumber(entry.magnesiumMg),
                formatNumber(entry.zincMg),
                formatNumber(entry.phosphorusMg),
                formatNumber(entry.seleniumMcg),
                formatNumber(entry.vitaminAMcg.toDouble()),
                formatNumber(entry.vitaminB1Mg),
                formatNumber(entry.vitaminB2Mg),
                formatNumber(entry.vitaminB6Mg),
                formatNumber(entry.vitaminB12Mcg),
                formatNumber(entry.folateMcg),
                formatNumber(entry.vitaminCMg.toDouble()),
                formatNumber(entry.vitaminDMcg.toDouble()),
                formatNumber(entry.vitaminEMg),
                formatNumber(entry.vitaminKMcg),
                sourceLabel
            )
            sb.append(row.joinToString(",") { escapeCsv(it) })
            sb.append("\r\n")
        }

        return sb.toString()
    }

    private fun formatNumber(value: Double): String {
        return when {
            value % 1.0 == 0.0 -> value.toInt().toString()
            (value * 10.0) % 1.0 == 0.0 -> String.format(Locale.US, "%.1f", value)
            else -> String.format(Locale.US, "%.2f", value)
        }
    }

    private fun escapeCsv(field: String): String {
        val needsQuotes = field.contains(',') ||
            field.contains('"') ||
            field.contains('\n') ||
            field.contains('\r')
        return if (needsQuotes) {
            "\"${field.replace("\"", "\"\"")}\""
        } else {
            field
        }
    }
}
