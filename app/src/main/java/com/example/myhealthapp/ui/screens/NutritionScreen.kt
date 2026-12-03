package com.example.myhealthapp.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.data.local.FoodEntryEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.FoodEntryEditDialog
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.MacroProgressBar
import com.example.myhealthapp.ui.components.MetricIconBadge
import com.example.myhealthapp.ui.components.NutritionLabelSourceDialog
import com.example.myhealthapp.ui.components.formatOneDecimal
import com.example.myhealthapp.ui.theme.AiAccent
import com.example.myhealthapp.ui.theme.AiBadgeBg
import com.example.myhealthapp.ui.theme.CarbsAccent
import com.example.myhealthapp.ui.theme.CarbsSoftBg
import com.example.myhealthapp.ui.theme.FatAccent
import com.example.myhealthapp.ui.theme.FatSoftBg
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.HealthPrimaryContainer
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.IntakeSoftBg
import com.example.myhealthapp.ui.theme.ProteinAccent
import com.example.myhealthapp.ui.theme.ProteinSoftBg
import com.example.myhealthapp.ui.theme.SleepAccent
import com.example.myhealthapp.ui.theme.SleepSoftBg
import com.example.myhealthapp.ui.theme.StepsAccent
import com.example.myhealthapp.ui.theme.StepsSoftBg
import com.example.myhealthapp.ui.viewmodel.TodaySummaryUiState
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    selectedDateIso: String,
    onPreviousDate: () -> Unit,
    onNextDate: () -> Unit,
    onSelectDate: (String) -> Unit,
    summary: TodaySummaryUiState,
    micronutrients: MicronutrientTotals,
    entries: List<FoodEntryEntity>,
    customFoodCount: Int,
    onOpenAiChat: () -> Unit,
    onOpenMicronutrients: () -> Unit,
    onOpenCustomFoodLibrary: () -> Unit,
    onScanNutritionLabel: (Context, Uri) -> Unit,
    onAddManualFood: (
        name: String,
        amount: Double,
        servingUnit: String,
        caloriesKcal: Int,
        carbs: Double,
        protein: Double,
        fat: Double,
        micros: MicronutrientTotals
    ) -> Unit,
    onCreateCustomFood: (
        name: String,
        servingAmount: Double,
        servingUnit: String,
        caloriesKcal: Int,
        carbs: Double,
        protein: Double,
        fat: Double,
        micros: MicronutrientTotals,
        alsoLogToday: Boolean
    ) -> Unit,
    onUpdateFood: (FoodEntryEntity) -> Unit,
    onDeleteFood: (FoodEntryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayLocalDate = remember { LocalDate.now() }
    val selectedLocalDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate.now() }
    }
    val isViewingToday = selectedLocalDate == todayLocalDate
    val dateActionTargetLabel = if (isViewingToday) "今日饮食" else "$selectedDateIso 饮食"

    var showEntrySheet by remember { mutableStateOf(false) }
    var showLabelScanPicker by rememberSaveable { mutableStateOf(false) }
    var showAddManualDialog by remember { mutableStateOf(false) }
    var showCreateCustomFoodDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<FoodEntryEntity?>(null) }

    if (showLabelScanPicker) {
        NutritionLabelSourceDialog(
            onDismiss = { showLabelScanPicker = false },
            onImageSelected = onScanNutritionLabel
        )
    }

    if (showEntrySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEntrySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "选择饮食录入方式",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "支持拍包装营养成分表自动建库，或从常用食物库一键复用。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                EntryOptionTile(
                    icon = Icons.Rounded.DocumentScanner,
                    tint = AiAccent,
                    bg = AiBadgeBg,
                    title = "拍营养成分表建库",
                    subtitle = "AI 识别包装背面成分表（自动识别 g/ml/oz 与 kJ/kcal）",
                    onClick = {
                        showEntrySheet = false
                        showLabelScanPicker = true
                    }
                )

                EntryOptionTile(
                    icon = Icons.Rounded.BookmarkBorder,
                    tint = StepsAccent,
                    bg = StepsSoftBg,
                    title = "从我的食物库选择 ($customFoodCount)",
                    subtitle = "一键按份数或自定义 g/ml/oz 记入今日饮食",
                    onClick = {
                        showEntrySheet = false
                        onOpenCustomFoodLibrary()
                    }
                )

                EntryOptionTile(
                    icon = Icons.Rounded.AddCircleOutline,
                    tint = ProteinAccent,
                    bg = ProteinSoftBg,
                    title = "创建新自定义食物",
                    subtitle = "支持多单位与 kJ/kcal 实时双向换算，永久存入食物库",
                    onClick = {
                        showEntrySheet = false
                        showCreateCustomFoodDialog = true
                    }
                )

                EntryOptionTile(
                    icon = Icons.Rounded.EditNote,
                    tint = IntakeAccent,
                    bg = IntakeSoftBg,
                    title = "纯手动单次快速录入",
                    subtitle = "不走 AI，直接填写食物名、热量与营养素",
                    onClick = {
                        showEntrySheet = false
                        showAddManualDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showAddManualDialog) {
        FoodEntryEditDialog(
            title = if (isViewingToday) "手动快速记账" else "补录 $selectedDateIso 饮食",
            confirmLabel = "记入$dateActionTargetLabel",
            gramsLabel = "分量",
            onDismiss = { showAddManualDialog = false },
            onConfirm = { name, amount, unit, calories, carbs, protein, fat, micros, _ ->
                onAddManualFood(name, amount, unit, calories, carbs, protein, fat, micros)
                showAddManualDialog = false
            }
        )
    }

    if (showCreateCustomFoodDialog) {
        FoodEntryEditDialog(
            title = "创建新自定义食物",
            confirmLabel = "保存到食物库",
            gramsLabel = "每份基准",
            showAlsoLogCheckbox = true,
            onDismiss = { showCreateCustomFoodDialog = false },
            onConfirm = { name, amount, unit, calories, carbs, protein, fat, micros, alsoLog ->
                onCreateCustomFood(name, amount, unit, calories, carbs, protein, fat, micros, alsoLog)
                showCreateCustomFoodDialog = false
            }
        )
    }

    editingEntry?.let { entry ->
        val entryMicros = entry.toMicronutrientTotals()
        FoodEntryEditDialog(
            title = "编辑饮食记录 (${entry.date})",
            confirmLabel = "保存修改",
            gramsLabel = "分量",
            subtitleNote = "修改分量时会自动按比例同步热量与营养素，也可单独微调任意项",
            initialName = entry.name,
            initialGrams = entry.grams,
            initialServingUnit = entry.servingUnit,
            initialCalories = entry.calories,
            initialCarbs = entry.carbs,
            initialProtein = entry.protein,
            initialFat = entry.fat,
            initialMicros = entryMicros,
            initialExpandMicros = entryMicros.hasAnyPositive(),
            autoScaleOnPortionChange = true,
            onDismiss = { editingEntry = null },
            onConfirm = { name, amount, unit, calories, carbs, protein, fat, micros, _ ->
                onUpdateFood(
                    entry.copy(
                        name = name,
                        grams = amount,
                        servingUnit = unit,
                        calories = calories,
                        carbs = carbs,
                        protein = protein,
                        fat = fat
                    ).withMicronutrients(micros)
                )
                editingEntry = null
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header + Prominent Date Switcher Control Bar + AI Chat Logging CTA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text(
                            text = "详细营养追踪 · 支持历史翻看与补录",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "饮食记账",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    NutritionDateControlBar(
                        selectedDate = selectedLocalDate,
                        todayDate = todayLocalDate,
                        onPrevious = onPreviousDate,
                        onNext = onNextDate,
                        onOpenCalendarPicker = {
                            DatePickerDialog(
                                context,
                                { _, year, monthZeroBased, dayOfMonth ->
                                    val picked = LocalDate.of(year, monthZeroBased + 1, dayOfMonth)
                                    onSelectDate(picked.format(DateTimeFormatter.ISO_LOCAL_DATE))
                                },
                                selectedLocalDate.year,
                                selectedLocalDate.monthValue - 1,
                                selectedLocalDate.dayOfMonth
                            ).show()
                        },
                        onJumpToToday = {
                            onSelectDate(todayLocalDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
                        }
                    )

                    Button(
                        onClick = onOpenAiChat,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HealthPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isViewingToday) {
                                "AI 对话识图与文字记账"
                            } else {
                                "AI 识图/文字补录 ($selectedDateIso)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Top Nutrition Overview Card (Calories + 3 Macros for Selected Date)
            item {
                NutritionOverviewCard(
                    summary = summary,
                    selectedDateIso = selectedDateIso,
                    isToday = isViewingToday
                )
            }

            // Eye-catching Micronutrients Detail Entry Card (right below 3 macros)
            item {
                MicronutrientsEntryCard(
                    micronutrients = micronutrients,
                    onClick = onOpenMicronutrients
                )
            }

            // Quick Library & Nutrition Facts Scan Shortcuts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { showLabelScanPicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = AiBadgeBg.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = AiAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "拍成分表建库",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AiAccent
                                )
                                Text(
                                    text = "识别 kJ/kcal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AiAccent.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenCustomFoodLibrary,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, HealthOutlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = StepsAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "我的食物库",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$customFoodCount 种常用食物",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Selected Date's Food List Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isViewingToday) {
                            "今日饮食记录 (${entries.size})"
                        } else {
                            "$selectedDateIso 饮食记录 (${entries.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (entries.isNotEmpty()) {
                        Text(
                            text = "点击改分量/编辑 · 左滑删除",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    EmptyNutritionCard(
                        isToday = isViewingToday,
                        selectedDateIso = selectedDateIso,
                        onOpenAiChat = onOpenAiChat,
                        onOpenLibrary = onOpenCustomFoodLibrary
                    )
                }
            } else {
                items(
                    items = entries,
                    key = { it.id }
                ) { entry ->
                    SwipeableFoodEntryItem(
                        entry = entry,
                        onClick = { editingEntry = entry },
                        onDelete = { onDeleteFood(entry) }
                    )
                }
            }
        }

        // Bottom-right + FAB opens Entry Options Sheet
        FloatingActionButton(
            onClick = { showEntrySheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = HealthPrimaryContainer,
            contentColor = HealthPrimary
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "饮食录入面板"
            )
        }
    }
}

@Composable
private fun MicronutrientsEntryCard(
    micronutrients: MicronutrientTotals,
    onClick: () -> Unit
) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = SleepSoftBg.copy(alpha = 0.6f),
        borderColor = SleepAccent.copy(alpha = 0.22f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                MetricIconBadge(
                    icon = Icons.Rounded.Science,
                    tint = SleepAccent,
                    backgroundColor = Color.White
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "查看完整营养素与微量元素详情",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E2656)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "纤维 ${formatOneDecimal(micronutrients.fiberGrams.toDouble())}g · " +
                            "钠 ${micronutrients.sodiumMg.toInt()}mg · " +
                            "维C ${formatOneDecimal(micronutrients.vitaminCMg.toDouble())}mg",
                        style = MaterialTheme.typography.labelSmall,
                        color = SleepAccent
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "进入详情",
                tint = SleepAccent
            )
        }
    }
}

@Composable
private fun EntryOptionTile(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, HealthOutlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricIconBadge(icon = icon, tint = tint, backgroundColor = bg)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NutritionDateControlBar(
    selectedDate: LocalDate,
    todayDate: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenCalendarPicker: () -> Unit,
    onJumpToToday: () -> Unit
) {
    val isToday = selectedDate == todayDate
    val isoStr = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    val dayTag = when (selectedDate) {
        todayDate -> "今天"
        todayDate.minusDays(1) -> "昨天"
        todayDate.minusDays(2) -> "前天"
        todayDate.plusDays(1) -> "明天"
        else -> selectedDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.SIMPLIFIED_CHINESE)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isToday) HealthOutlineVariant else HealthPrimary.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onPrevious,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "前一天",
                        tint = HealthPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenCalendarPicker)
                    .padding(vertical = 6.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "选择日期",
                    tint = HealthPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$isoStr ($dayTag)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) MaterialTheme.colorScheme.onSurface else HealthPrimary
                )
                if (!isToday) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onJumpToToday,
                        shape = RoundedCornerShape(8.dp),
                        color = HealthPrimaryContainer
                    ) {
                        Text(
                            text = "回今天",
                            style = MaterialTheme.typography.labelSmall,
                            color = HealthPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onNext,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "后一天",
                        tint = HealthPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NutritionOverviewCard(
    summary: TodaySummaryUiState,
    selectedDateIso: String,
    isToday: Boolean
) {
    val calProgress = if (summary.targetCalories > 0) {
        (summary.consumedCalories.toFloat() / summary.targetCalories.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val diff = summary.targetCalories - summary.consumedCalories
    val statusText = if (diff >= 0) "还可摄入 $diff kcal" else "已超出 ${-diff} kcal"

    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = if (isToday) "今日已摄入总热量" else "$selectedDateIso 已摄入总热量",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${summary.consumedCalories}",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "/ ${summary.targetCalories} kcal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (diff >= 0) IntakeSoftBg else MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (diff >= 0) IntakeAccent else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { calProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            color = IntakeAccent,
            trackColor = IntakeSoftBg,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MacroProgressBar(
                label = "碳水化合物",
                currentGrams = summary.consumedCarbs,
                targetGrams = summary.targetCarbs,
                accentColor = CarbsAccent,
                trackColor = CarbsSoftBg
            )
            MacroProgressBar(
                label = "蛋白质",
                currentGrams = summary.consumedProtein,
                targetGrams = summary.targetProtein,
                accentColor = ProteinAccent,
                trackColor = ProteinSoftBg
            )
            MacroProgressBar(
                label = "脂肪",
                currentGrams = summary.consumedFat,
                targetGrams = summary.targetFat,
                accentColor = FatAccent,
                trackColor = FatSoftBg
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableFoodEntryItem(
    entry: FoodEntryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
            }
        },
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    Color(0xFFD9383A)
                } else {
                    Color(0xFFFCE8E8)
                },
                label = "swipeDeleteBg"
            )
            val iconColor = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                Color.White
            } else {
                Color(0xFFD9383A)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.labelLarge,
                        color = iconColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除记录",
                        tint = iconColor
                    )
                }
            }
        }
    ) {
        FoodEntryCard(entry = entry, onClick = onClick)
    }
}

@Composable
private fun FoodEntryCard(
    entry: FoodEntryEntity,
    onClick: () -> Unit
) {
    val timeStr = remember(entry.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }
    val unit = entry.servingUnit.ifBlank { "g" }

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    when (entry.source) {
                        "AI" -> {
                            Spacer(modifier = Modifier.width(6.dp))
                            SourceBadge("AI", AiAccent, AiBadgeBg)
                        }
                        "LIBRARY" -> {
                            Spacer(modifier = Modifier.width(6.dp))
                            SourceBadge("食物库", StepsAccent, StepsSoftBg)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$timeStr · 约 ${formatOneDecimal(entry.grams)} $unit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${entry.calories}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = IntakeAccent
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroPill("碳水 ${formatOneDecimal(entry.carbs)}g", CarbsAccent, CarbsSoftBg)
            MacroPill("蛋白 ${formatOneDecimal(entry.protein)}g", ProteinAccent, ProteinSoftBg)
            MacroPill("脂肪 ${formatOneDecimal(entry.fat)}g", FatAccent, FatSoftBg)
        }
    }
}

@Composable
private fun SourceBadge(label: String, textColor: Color, bgColor: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MacroPill(text: String, textColor: Color, bgColor: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyNutritionCard(
    isToday: Boolean,
    selectedDateIso: String,
    onOpenAiChat: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isToday) "今天还没有记录饮食" else "$selectedDateIso 还没有饮食记录",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isToday) {
                    "发照片给 AI 自动估算宏量与微量营养素，或拍营养成分表一键建库"
                } else {
                    "支持为该历史日期补记饮食：可通过 AI 识图、食物库或右下角 + 手动录入"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenLibrary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalDining,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("我的食物库")
                }
                Button(
                    onClick = onOpenAiChat,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("去 AI 识图记账")
                }
            }
        }
    }
}
