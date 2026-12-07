package com.example.myhealthapp.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

enum class AppLanguage(val languageTag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    SIMPLIFIED_CHINESE("zh-CN"),
    TRADITIONAL_CHINESE("zh-TW"),
    JAPANESE("ja");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val clean = tag?.trim().orEmpty()
            if (clean.isEmpty()) return SYSTEM
            val lower = clean.lowercase(Locale.US)
            return when {
                lower.startsWith("ja") -> JAPANESE
                lower == "zh-tw" || lower == "zh-hk" || lower == "zh-mo" ||
                    lower.contains("hant") -> TRADITIONAL_CHINESE
                lower.startsWith("zh") -> SIMPLIFIED_CHINESE
                lower.startsWith("en") -> ENGLISH
                else -> SYSTEM
            }
        }

        fun getSelectedLanguage(): AppLanguage {
            val locales = AppCompatDelegate.getApplicationLocales()
            if (locales.isEmpty) return SYSTEM
            val first = locales[0] ?: return SYSTEM
            return resolveConcreteLocale(first)
        }

        fun applyLanguage(language: AppLanguage) {
            val localeList = if (language == SYSTEM) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(language.languageTag)
            }
            AppCompatDelegate.setApplicationLocales(localeList)
        }

        fun resolveEffectiveLanguage(
            appLocales: LocaleListCompat = AppCompatDelegate.getApplicationLocales(),
            systemLocale: Locale = Locale.getDefault()
        ): AppLanguage {
            val targetLocale = if (!appLocales.isEmpty) {
                appLocales[0] ?: systemLocale
            } else {
                systemLocale
            }
            return resolveConcreteLocale(targetLocale)
        }

        fun resolveConcreteLocale(locale: Locale): AppLanguage {
            val lang = locale.language.lowercase(Locale.US)
            val country = locale.country.uppercase(Locale.US)
            val script = locale.script.lowercase(Locale.US)
            return when {
                lang == "ja" -> JAPANESE
                lang == "zh" && (country in setOf("TW", "HK", "MO") || script == "hant") -> TRADITIONAL_CHINESE
                lang == "zh" -> SIMPLIFIED_CHINESE
                else -> ENGLISH
            }
        }

        fun aiOutputLanguageConstraint(language: AppLanguage): String {
            val resolved = if (language == SYSTEM) resolveEffectiveLanguage() else language
            return when (resolved) {
                ENGLISH, SYSTEM ->
                    "CRITICAL OUTPUT LANGUAGE REQUIREMENT: You MUST write the entire response strictly in natural, fluent English."
                SIMPLIFIED_CHINESE ->
                    "输出语言要求：请严格使用自然流畅的【简体中文】撰写全部内容。"
                TRADITIONAL_CHINESE ->
                    "輸出語言要求：請嚴格使用自然流暢的【繁體中文】撰寫全部內容（切勿輸出簡體字）。"
                JAPANESE ->
                    "出力言語の指定：すべての分析・提案を自然で分かりやすい【日本語】のみで出力してください。"
            }
        }

        fun mealCommentLanguageConstraint(language: AppLanguage): String {
            val resolved = if (language == SYSTEM) resolveEffectiveLanguage() else language
            return when (resolved) {
                ENGLISH, SYSTEM -> "Write the 'comment' field in natural, concise English."
                SIMPLIFIED_CHINESE -> "请使用简短口语化的简体中文撰写 comment 点评。"
                TRADITIONAL_CHINESE -> "請使用簡短口語化的繁體中文撰寫 comment 點評。"
                JAPANESE -> "comment フィールドは自然で簡潔な日本語で記述してください。"
            }
        }

        fun periodReviewSectionTitles(language: AppLanguage): List<String> {
            val resolved = if (language == SYSTEM) resolveEffectiveLanguage() else language
            return when (resolved) {
                ENGLISH, SYSTEM -> listOf(
                    "【① Energy Balance & Fitness/Muscle Goal Alignment】",
                    "【② Macronutrients & Persistent Micronutrient Gap Alerts】",
                    "【③ Sleep / Resting Heart Rate vs. Training Load Recovery】",
                    "【④ 3 Concrete Diet & Recovery Adjustments for Next Cycle】"
                )
                SIMPLIFIED_CHINESE -> listOf(
                    "【① 能量收支与增肌/体能目标匹配度】",
                    "【② 三大营养素与微量元素连续缺口预警】",
                    "【③ 睡眠/静息心率与运动负荷恢复匹配度】",
                    "【④ 下一周期 3 条具体饮食与作息调整建议】"
                )
                TRADITIONAL_CHINESE -> listOf(
                    "【① 能量收支與增肌/體能目標匹配度】",
                    "【② 三大營養素與微量元素連續缺口預警】",
                    "【③ 睡眠/靜息心率與運動負荷恢復匹配度】",
                    "【④ 下一週期 3 條具體飲食與作息調整建議】"
                )
                JAPANESE -> listOf(
                    "【① エネルギー収支と目標（増量・減量・体力）との適合度】",
                    "【② 三大栄養素と微量栄養素の不足アラート】",
                    "【③ 睡眠・安静時心拍数と運動負荷の回復バランス】",
                    "【④ 次サイクルに向けた食事・生活習慣の具体的な改善案 3つ】"
                )
            }
        }

        fun visionUnsupportedMessage(language: AppLanguage): String {
            val resolved = if (language == SYSTEM) resolveEffectiveLanguage() else language
            return when (resolved) {
                ENGLISH, SYSTEM ->
                    "The selected model does not support image recognition. Please switch to a Vision-capable model or use a text description."
                SIMPLIFIED_CHINESE ->
                    "当前所选模型不支持图片识别，请更换支持 Vision 的模型或使用纯文字描述"
                TRADITIONAL_CHINESE ->
                    "目前所選模型不支援圖片識別，請更換支援 Vision 的模型或使用純文字描述"
                JAPANESE ->
                    "現在選択中のモデルは画像認識に対応していません。Vision対応モデルに変更するか、テキストで入力してください。"
            }
        }
    }
}
