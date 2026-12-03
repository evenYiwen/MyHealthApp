package com.example.myhealthapp

import com.example.myhealthapp.data.backup.BackupSerializer
import com.example.myhealthapp.data.backup.DietCsvExporter
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.FoodEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class BackupSerializerTest {

    @Test
    fun exportAndImportBackupJson_preservesAllCustomFoodsAndFoodLogsWithFullSpectrumNutrients() {
        val customFood = CustomFoodEntity(
            id = 12L,
            name = "挪威三文鱼排",
            servingGrams = 150.0,
            servingUnit = "g",
            calories = 312,
            carbs = 0.0,
            protein = 30.6,
            fat = 20.1,
            fiberGrams = 0f,
            sugarGrams = 0f,
            saturatedFatG = 4.1,
            transFatG = 0.0,
            monounsaturatedFatG = 7.2,
            polyunsaturatedFatG = 6.8,
            omega3Mg = 2260.0,
            cholesterolMg = 82.5,
            sodiumMg = 88f,
            potassiumMg = 540f,
            calciumMg = 18f,
            ironMg = 0.7f,
            magnesiumMg = 45.0,
            zincMg = 0.95,
            phosphorusMg = 360.0,
            seleniumMcg = 44.2,
            vitaminAMcg = 22f,
            vitaminB1Mg = 0.31,
            vitaminB2Mg = 0.24,
            vitaminB6Mg = 0.98,
            vitaminB12Mcg = 4.5,
            folateMcg = 38.0,
            vitaminCMg = 0f,
            vitaminDMcg = 14.8f,
            vitaminEMg = 2.1,
            vitaminKMcg = 0.8,
            createdAt = 1700000000000L
        )

        val logEntry = FoodEntryEntity(
            id = 99L,
            date = "2026-12-03",
            timestamp = 1700001234567L,
            name = "奇亚籽燕麦酸奶杯",
            grams = 250.0,
            servingUnit = "ml",
            calories = 285,
            carbs = 32.0,
            protein = 14.5,
            fat = 9.8,
            fiberGrams = 7.5f,
            sugarGrams = 6.2f,
            saturatedFatG = 2.3,
            transFatG = 0.0,
            monounsaturatedFatG = 2.1,
            polyunsaturatedFatG = 4.4,
            omega3Mg = 1850.0,
            cholesterolMg = 12.0,
            sodiumMg = 95f,
            potassiumMg = 380f,
            calciumMg = 240f,
            ironMg = 2.1f,
            magnesiumMg = 78.0,
            zincMg = 1.9,
            phosphorusMg = 290.0,
            seleniumMcg = 18.5,
            vitaminAMcg = 35f,
            vitaminB1Mg = 0.26,
            vitaminB2Mg = 0.38,
            vitaminB6Mg = 0.22,
            vitaminB12Mcg = 1.1,
            folateMcg = 46.0,
            vitaminCMg = 4.5f,
            vitaminDMcg = 1.2f,
            vitaminEMg = 1.4,
            vitaminKMcg = 5.2,
            source = "AI"
        )

        val json = BackupSerializer.exportToJson(
            customFoods = listOf(customFood),
            foodLogs = listOf(logEntry),
            exportedAtMillis = 1700002000000L
        )

        val restored = BackupSerializer.parseAndValidateBackupJson(json)
        assertEquals(1, restored.customFoods.size)
        assertEquals(1, restored.foodLogs.size)

        val rf = restored.customFoods.single()
        assertEquals(0L, rf.id) // reset primary key for Room auto-insert/merge
        assertEquals("挪威三文鱼排", rf.name)
        assertEquals(2260.0, rf.omega3Mg, 0.01)
        assertEquals(44.2, rf.seleniumMcg, 0.01)
        assertEquals(0.31, rf.vitaminB1Mg, 0.001)
        assertEquals(4.5, rf.vitaminB12Mcg, 0.01)

        val rl = restored.foodLogs.single()
        assertEquals(0L, rl.id)
        assertEquals("2026-12-03", rl.date)
        assertEquals("ml", rl.servingUnit)
        assertEquals(1850.0, rl.omega3Mg, 0.01)
        assertEquals(78.0, rl.magnesiumMg, 0.01)
        assertEquals(46.0, rl.folateMcg, 0.01)
        assertEquals(5.2, rl.vitaminKMcg, 0.01)
        assertEquals("AI", rl.source)
    }

    @Test
    fun parseAndValidateBackupJson_rejectsInvalidOrUnrelatedJson() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupSerializer.parseAndValidateBackupJson("")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupSerializer.parseAndValidateBackupJson("not json at all")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupSerializer.parseAndValidateBackupJson("""{"hello": "world"}""")
        }
    }

    @Test
    fun exportToCsv_writesUtf8BomSortsByDateDescAndIncludesAllNutrientColumns() {
        val olderEntry = FoodEntryEntity(
            date = "2026-12-01",
            timestamp = 1796083200000L, // 2026-12-01 00:00 UTC
            name = "全麦吐司, 无糖",
            grams = 80.0,
            servingUnit = "g",
            calories = 195,
            carbs = 36.0,
            protein = 7.5,
            fat = 2.4,
            fiberGrams = 5.2f,
            magnesiumMg = 48.0,
            vitaminB1Mg = 0.24,
            source = "MANUAL"
        )
        val newerEntry = FoodEntryEntity(
            date = "2026-12-03",
            timestamp = 1796284800000L, // 2026-12-03 08:00 UTC
            name = "香煎三文鱼",
            grams = 160.0,
            servingUnit = "g",
            calories = 330,
            carbs = 0.0,
            protein = 32.5,
            fat = 21.8,
            omega3Mg = 2400.0,
            seleniumMcg = 46.5,
            vitaminDMcg = 14.2f,
            source = "AI"
        )

        val csv = DietCsvExporter.exportToCsv(
            entries = listOf(olderEntry, newerEntry),
            zoneId = ZoneOffset.UTC
        )

        // Starts with UTF-8 BOM for Excel Chinese compatibility
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
        assertEquals(3, lines.size)

        val header = lines[0]
        assertTrue(header.startsWith("日期,时间,食物名称,份量及单位,热量(kcal),蛋白质(g),碳水(g),脂肪(g),膳食纤维(g)"))
        assertTrue(header.contains("硒(mcg)"))
        assertTrue(header.contains("维生素B12(mcg)"))
        assertTrue(header.contains("维生素K(mcg)"))

        // Sorted descending: 2026-12-03 first, 2026-12-01 second (with comma-escaped food name)
        assertTrue(lines[1].startsWith("2026-12-03,08:00,香煎三文鱼,160g,330,32.5,0,21.8"))
        assertTrue(lines[2].startsWith("2026-12-01,00:00,\"全麦吐司, 无糖\",80g,195,7.5,36,2.4,5.2"))
    }
}
