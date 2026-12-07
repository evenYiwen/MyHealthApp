package com.example.myhealthapp.data.remote

import com.example.myhealthapp.util.AppLanguage
import java.util.Locale

internal object AiPromptBuilder {

    fun buildDailyCoachPrompt(
        context: DailyCoachContext,
        outputLanguage: AppLanguage
    ): String {
        val mealsText = if (context.mealNamesSummary.isEmpty()) {
            "今日尚未记录饮食"
        } else {
            context.mealNamesSummary.joinToString("、")
        }
        val sourceLabel = if (context.isFromGarmin) "Garmin Personal Data API 实时同步" else "手动/本地记录"
        val rhrLine = context.restingHeartRateBpm?.let { "${it} bpm" } ?: "暂无数据"
        val totalBurnLine = if (context.totalBurnKcal > 0) "，总消耗 ${context.totalBurnKcal} kcal" else ""
        val sleepLine = if (context.sleepMinutes > 0) {
            "${context.sleepMinutes / 60} 小时 ${context.sleepMinutes % 60} 分钟"
        } else {
            "${context.sleepHours} 小时"
        }

        return buildString {
            appendLine("你是一位温暖、专业、接地气的私人 AI 健康教练。请根据用户今日数据，直接给出 2～3 句简短、口语化、立刻可执行的今日饮食与恢复建议。")
            appendLine("要求：")
            appendLine("1. 不要使用 Markdown 标题、项目符号或编号，直接输出自然段落。")
            appendLine("2. 重点指出当前热量/蛋白质缺口或超标情况，并结合步数、消耗、睡眠以及静息心率（判断恢复状态）给出具体动作建议。")
            appendLine("3. 总字数控制在 60～130 字以内。")
            appendLine()
            appendLine("【用户今日健康数据 (${context.date}) · 体征来源：$sourceLabel】")
            appendLine("- 个人目标/备注：${context.personalNote.ifBlank { "保持健康生活习惯" }}")
            appendLine("- 今日已摄入热量：${context.consumedCalories} kcal（目标 ${context.targetCalories} kcal）")
            appendLine("- 三大营养素：碳水 ${context.consumedCarbs}g（参考目标 ${context.targetCarbs}g）、蛋白质 ${context.consumedProtein}g（目标 ${context.targetProtein}g）、脂肪 ${context.consumedFat}g（参考目标 ${context.targetFat}g）")
            appendLine("- 今日已记录食物：$mealsText")
            appendLine("- 今日活动消耗：${context.activeBurnKcal} kcal$totalBurnLine")
            appendLine("- 今日步数：${context.steps} 步")
            appendLine("- 昨晚睡眠：$sleepLine")
            appendLine("- 静息心率：$rhrLine")
            context.bodyBattery?.let { appendLine("- 身体电量 (Body Battery)：$it / 100") }
            context.hrvMs?.let { hrv ->
                val statusSuffix = context.hrvStatus?.let { "（状态：$it）" } ?: ""
                appendLine("- 昨晚 HRV 均值：$hrv ms$statusSuffix")
            }
            appendLine()
            appendLine(AppLanguage.aiOutputLanguageConstraint(outputLanguage))
        }
    }

    fun buildPeriodReviewPrompt(
        context: PeriodReviewContext,
        outputLanguage: AppLanguage
    ): String {
        fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
        fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

        val m = context.avgMicros
        val sleepAvgText = if (context.avgSleepMinutes > 0) {
            "${context.avgSleepMinutes / 60}小时${context.avgSleepMinutes % 60}分"
        } else "暂无数据"
        val rhrAvgText = context.avgRestingHrBpm?.let { "$it bpm" } ?: "暂无数据"
        val sectionTitles = AppLanguage.periodReviewSectionTitles(outputLanguage)

        return buildString {
            appendLine("你是一位资深运动营养师与恢复生理学专家。请基于用户所选周期内【有实际记录的有效日期】数据，输出一份深度、专业、可执行的周期复盘报告。")
            appendLine()
            appendLine("严格按以下四个清晰小节输出（保留小节编号与标题，每节用简洁要点展开，数据引用要精准）：")
            appendLine(sectionTitles[0])
            appendLine("对比日均摄入热量、Garmin/体征活动消耗与总消耗，评估当前热量缺口或盈余是否契合用户的个人目标与体能状态。")
            appendLine(sectionTitles[1])
            appendLine("分析蛋白质、碳水、脂肪配比及膳食纤维、脂肪酸结构（饱和脂肪/Omega-3等）、8项矿物质与10项维生素的周期日均水平，明确指出连续偏低存在缺口或偏高超标的营养素及潜在影响。")
            appendLine(sectionTitles[2])
            appendLine("结合周期日均步数、活动消耗、睡眠时长及静息心率（含身体电量/HRV如有）走势，判断身体恢复是否跟得上当前运动负荷。")
            appendLine(sectionTitles[3])
            appendLine("给出恰好 3 条具体到食物种类/份量与作息动作的可落地执行建议。")
            appendLine()
            appendLine("=== 周期概览（${context.startDate} 至 ${context.endDate}，共 ${context.totalRangeDays} 天）===")
            appendLine("- 用户个人目标/备注：${context.personalNote.ifBlank { "均衡营养与体能恢复" }}")
            appendLine("- 每日营养目标：热量 ${context.targetCalories} kcal | 蛋白质 ${context.targetProteinG}g | 碳水 ${context.targetCarbsG}g | 脂肪 ${context.targetFatG}g")
            appendLine("- 有效饮食记录天数：${context.validDietDays} 天 | 有效体征记录天数：${context.validActivityDays} 天")
            if (context.validDietDays > 0) {
                appendLine("- 有效日均摄入：热量 ${context.avgCalories} kcal | 蛋白质 ${fmt1(context.avgProteinG)}g | 碳水 ${fmt1(context.avgCarbsG)}g | 脂肪 ${fmt1(context.avgFatG)}g")
                appendLine("- 有效日均碳水细分与脂肪酸：膳食纤维 ${fmt1(m.fiberGrams.toDouble())}g(参考25g) | 糖 ${fmt1(m.sugarGrams.toDouble())}g | 饱和脂肪 ${fmt1(m.saturatedFatG)}g | 反式脂肪 ${fmt2(m.transFatG)}g | 单不饱和 ${fmt1(m.monounsaturatedFatG)}g | 多不饱和 ${fmt1(m.polyunsaturatedFatG)}g | Omega-3 ${fmt1(m.omega3Mg)}mg(参考1100mg) | 胆固醇 ${fmt1(m.cholesterolMg)}mg")
                appendLine("- 有效日均矿物质：钠 ${fmt1(m.sodiumMg.toDouble())}mg(上限2300) | 钾 ${fmt1(m.potassiumMg.toDouble())}mg(参考3500) | 钙 ${fmt1(m.calciumMg.toDouble())}mg(参考1000) | 铁 ${fmt1(m.ironMg.toDouble())}mg(参考18) | 镁 ${fmt1(m.magnesiumMg)}mg(参考330) | 锌 ${fmt2(m.zincMg)}mg(参考11) | 磷 ${fmt1(m.phosphorusMg)}mg(参考700) | 硒 ${fmt1(m.seleniumMcg)}mcg(参考60)")
                appendLine("- 有效日均维生素：维A ${fmt1(m.vitaminAMcg.toDouble())}mcg(参考800) | 维B1 ${fmt2(m.vitaminB1Mg)}mg(参考1.3) | 维B2 ${fmt2(m.vitaminB2Mg)}mg(参考1.3) | 维B6 ${fmt2(m.vitaminB6Mg)}mg(参考1.4) | 维B12 ${fmt2(m.vitaminB12Mcg)}mcg(参考2.4) | 叶酸 ${fmt1(m.folateMcg)}mcg(参考400) | 维C ${fmt1(m.vitaminCMg.toDouble())}mg(参考100) | 维D ${fmt1(m.vitaminDMcg.toDouble())}mcg(参考15) | 维E ${fmt1(m.vitaminEMg)}mg(参考14) | 维K ${fmt1(m.vitaminKMcg)}mcg(参考80)")
            }
            if (context.validActivityDays > 0) {
                appendLine("- 有效日均 Garmin/体征：步数 ${context.avgSteps} 步 | 活动消耗 ${context.avgActiveBurnKcal} kcal | 总消耗 ${context.avgTotalBurnKcal} kcal | 平均睡眠 $sleepAvgText | 静息心率 $rhrAvgText")
            }
            if (context.validDietDayDetails.isNotEmpty()) {
                appendLine()
                appendLine("=== 有效饮食记录日明细 ===")
                context.validDietDayDetails.forEach { d ->
                    appendLine("• ${d.date}：${d.calories} kcal（蛋白${fmt1(d.proteinG)}g / 碳水${fmt1(d.carbsG)}g / 脂肪${fmt1(d.fatG)}g / 纤维${fmt1(d.fiberG.toDouble())}g）[${d.foodsSummary}]")
                }
            }
            if (context.validActivityDayDetails.isNotEmpty()) {
                appendLine()
                appendLine("=== 有效 Garmin / 体征记录日明细 ===")
                context.validActivityDayDetails.forEach { a ->
                    val slp = if (a.sleepMinutes > 0) "${a.sleepMinutes / 60}h${a.sleepMinutes % 60}m" else "--"
                    val rhr = a.restingHrBpm?.let { "${it}bpm" } ?: "--"
                    val extra = buildList {
                        a.bodyBattery?.let { add("电量$it") }
                        a.hrvMs?.let { add("HRV ${it}ms") }
                    }.joinToString("/")
                    val extraStr = if (extra.isNotEmpty()) " · $extra" else ""
                    appendLine("• ${a.date}：${a.steps}步 · 活动${a.activeBurnKcal}kcal(总${a.totalBurnKcal}kcal) · 睡眠$slp · RHR $rhr$extraStr")
                }
            }
            appendLine()
            appendLine(AppLanguage.aiOutputLanguageConstraint(outputLanguage))
        }
    }

    fun buildMealSystemInstruction(
        outputLanguage: AppLanguage,
        includeExplicitJsonShape: Boolean
    ): String {
        val base = """
            你是一位专业营养师助手（全谱系营养评估标准）。用户会发送食物照片、文字描述或两者结合。
            请识别其中包含的每一种主要食物/菜品，结合标准食物成分表（USDA / 中国食物成分表）合理估算：
            - 基础信息：name(菜名)、grams(克数)、calories(热量 kcal)、carbs(碳水 g)、protein(蛋白质 g)、fat(脂肪 g)
            - 碳水细分与脂肪酸/胆固醇：fiberGrams(膳食纤维 g)、sugarGrams(糖 g)、saturatedFatG(饱和脂肪 g)、transFatG(反式脂肪 g)、monounsaturatedFatG(单不饱和脂肪 g)、polyunsaturatedFatG(多不饱和脂肪 g)、omega3Mg(Omega-3 脂肪酸 mg)、cholesterolMg(胆固醇 mg)
            - 8项矿物质：sodiumMg(钠 mg)、potassiumMg(钾 mg)、calciumMg(钙 mg)、ironMg(铁 mg)、magnesiumMg(镁 mg)、zincMg(锌 mg)、phosphorusMg(磷 mg)、seleniumMcg(硒 mcg)
            - 10项维生素：vitaminAMcg(维A mcg)、vitaminB1Mg(维B1 mg)、vitaminB2Mg(维B2 mg)、vitaminB6Mg(维B6 mg)、vitaminB12Mcg(维B12 mcg)、folateMcg(叶酸 mcg)、vitaminCMg(维C mg)、vitaminDMcg(维D mcg)、vitaminEMg(维E mg)、vitaminKMcg(维K mcg)
            若某食物几乎不含某项营养素可填 0.0。同时给出 1～2 句简短口语化的营养点评(comment)。
            ${AppLanguage.mealCommentLanguageConstraint(outputLanguage)}
        """.trimIndent()

        return if (includeExplicitJsonShape) {
            """
                $base
                严格只返回纯 JSON 对象（不要使用 Markdown 代码块，也不要附加任何说明文字），顶层结构必须严格为：
                {"comment":"...","items":[{"name":"...","grams":100.0,"calories":200,"carbs":0.0,"protein":0.0,"fat":0.0,"fiberGrams":0.0,"sugarGrams":0.0,"saturatedFatG":0.0,"transFatG":0.0,"monounsaturatedFatG":0.0,"polyunsaturatedFatG":0.0,"omega3Mg":0.0,"cholesterolMg":0.0,"sodiumMg":0.0,"potassiumMg":0.0,"calciumMg":0.0,"ironMg":0.0,"magnesiumMg":0.0,"zincMg":0.0,"phosphorusMg":0.0,"seleniumMcg":0.0,"vitaminAMcg":0.0,"vitaminB1Mg":0.0,"vitaminB2Mg":0.0,"vitaminB6Mg":0.0,"vitaminB12Mcg":0.0,"folateMcg":0.0,"vitaminCMg":0.0,"vitaminDMcg":0.0,"vitaminEMg":0.0,"vitaminKMcg":0.0}]}
            """.trimIndent()
        } else {
            "$base\n严格只返回符合 JSON Schema 的 JSON 对象，如果包含多种食物请拆分为 items 数组中的多条记录。"
        }
    }

    fun buildMealUserPrompt(userText: String?): String {
        return if (userText.isNullOrBlank()) {
            "请识别图片中的所有食物，结合食物成分表估算克数、热量、三大营养素以及全套脂肪酸、胆固醇、矿物质和维生素，返回标准 JSON。"
        } else {
            "用户描述：$userText\n请结合食物成分表估算每种食物的克数、热量、三大营养素以及全套脂肪酸、胆固醇、矿物质和维生素，返回标准 JSON。"
        }
    }

    fun buildNutritionLabelSystemInstruction(includeExplicitJsonShape: Boolean): String {
        val base = """
            你是一位精通各国食品包装营养成分表（Nutrition Facts / 中国 GB 28050 营养成分表）的 OCR 与营养数据提取专家。
            请仔细读取图片中食品包装上的营养成分表，严格按以下规则提取基准份量对应的数值并返回标准 JSON：
            1. productName：如果图片中印有产品名称，提取简明中文/英文品名；如果包装背面只拍到成分表未印品名，请返回 "未命名食品"。
            2. servingAmount & servingUnit：读取营养成分表对应的基准份量（如「每100克」-> 100, "g"；「每100毫升」或「250mL」-> "ml"；「1 oz」-> "oz"）。
            3. energyValue & energyUnit：忠实读取印出的能量数值与单位（千焦填 "kJ"，千卡/大卡/Calories 填 "kcal"）。
            4. 宏量营养素（g）：carbs（碳水化合物）、protein（蛋白质）、fat（脂肪）。
            5. 脂肪酸、胆固醇、矿物质与维生素（重要规则：包装标签上明确印出的项目如实提取并换算为指定单位；包装标签上未印出的微量元素一律填 0.0！）：
               - 碳水细分与脂肪酸：fiberGrams(膳食纤维 g)、sugarGrams(糖 g)、saturatedFatG(饱和脂肪 g)、transFatG(反式脂肪 g)、monounsaturatedFatG(单不饱和脂肪 g)、polyunsaturatedFatG(多不饱和脂肪 g)、omega3Mg(Omega-3 mg)、cholesterolMg(胆固醇 mg)
               - 矿物质：sodiumMg(钠 mg；若只印盐 Salt X g 按 1g盐≈393mg钠换算；若钠为 g 乘 1000)、potassiumMg(钾 mg)、calciumMg(钙 mg)、ironMg(铁 mg)、magnesiumMg(镁 mg)、zincMg(锌 mg)、phosphorusMg(磷 mg)、seleniumMcg(硒 mcg)
               - 维生素：vitaminAMcg(维A mcg)、vitaminB1Mg(维B1/硫胺素 mg)、vitaminB2Mg(维B2/核黄素 mg)、vitaminB6Mg(维B6 mg)、vitaminB12Mcg(维B12 mcg)、folateMcg(叶酸 mcg)、vitaminCMg(维C mg)、vitaminDMcg(维D mcg)、vitaminEMg(维E mg)、vitaminKMcg(维K mcg)
        """.trimIndent()

        return if (includeExplicitJsonShape) {
            """
                $base
                严格只返回纯 JSON 对象（不要使用 Markdown 代码块，也不要包含任何解释）：
                {"productName":"...","servingAmount":100.0,"servingUnit":"g","energyValue":0.0,"energyUnit":"kcal","carbs":0.0,"protein":0.0,"fat":0.0,"fiberGrams":0.0,"sugarGrams":0.0,"saturatedFatG":0.0,"transFatG":0.0,"monounsaturatedFatG":0.0,"polyunsaturatedFatG":0.0,"omega3Mg":0.0,"cholesterolMg":0.0,"sodiumMg":0.0,"potassiumMg":0.0,"calciumMg":0.0,"ironMg":0.0,"magnesiumMg":0.0,"zincMg":0.0,"phosphorusMg":0.0,"seleniumMcg":0.0,"vitaminAMcg":0.0,"vitaminB1Mg":0.0,"vitaminB2Mg":0.0,"vitaminB6Mg":0.0,"vitaminB12Mcg":0.0,"folateMcg":0.0,"vitaminCMg":0.0,"vitaminDMcg":0.0,"vitaminEMg":0.0,"vitaminKMcg":0.0}
            """.trimIndent()
        } else {
            "$base\n严格只返回符合 JSON Schema 的 JSON 对象，不要包含任何解释或 Markdown 标记。"
        }
    }

    fun buildNutritionLabelUserPrompt(): String =
        "请精准识别这张包装营养成分表照片中的所有数值与单位（g/ml/oz 与 kJ/kcal，未印出的微量元素填 0.0），返回标准 JSON。"

    /**
     * Keeps at most the last 2 text-only dialogue rounds (4 alternating turns) ending on a model/assistant reply.
     */
    fun trimAlternatingHistory(recentHistory: List<ChatTurnText>): List<ChatTurnText> {
        val trimmedHistory = recentHistory
            .filter { it.text.isNotBlank() && (it.role == "user" || it.role == "model") }
            .takeLast(4)

        var expectedRole = "user"
        val validPairs = mutableListOf<ChatTurnText>()
        for (turn in trimmedHistory) {
            if (turn.role == expectedRole) {
                validPairs.add(turn)
                expectedRole = if (expectedRole == "user") "model" else "user"
            }
        }
        if (validPairs.lastOrNull()?.role == "user") {
            validPairs.removeAt(validPairs.lastIndex)
        }
        return validPairs
    }
}
