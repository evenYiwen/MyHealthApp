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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.FoodEntryEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.FoodEntryEditDialog
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.MacroProgressBar
import com.example.myhealthapp.ui.components.MetricIconBadge
import com.example.myhealthapp.ui.components.NutritionLabelSourceDialog
import com.example.myhealthapp.ui.components.formatOneDecimal
import com.example.myhealthapp.ui.theme.healthColors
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
    val healthColors = MaterialTheme.healthColors
    val todayLocalDate = remember { LocalDate.now() }
    val selectedLocalDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrElse { LocalDate.now() }
    }
    val isViewingToday = selectedLocalDate == todayLocalDate
    val dateActionTargetLabel = if (isViewingToday) {
        stringResource(R.string.nutrition_target_today)
    } else {
        stringResource(R.string.nutrition_target_date, selectedDateIso)
    }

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
                    text = stringResource(R.string.nutrition_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.nutrition_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                EntryOptionTile(
                    icon = Icons.Rounded.DocumentScanner,
                    tint = healthColors.aiAccent,
                    bg = healthColors.aiBadgeBg,
                    title = stringResource(R.string.nutrition_opt_scan_title),
                    subtitle = stringResource(R.string.nutrition_opt_scan_sub),
                    onClick = {
                        showEntrySheet = false
                        showLabelScanPicker = true
                    }
                )

                EntryOptionTile(
                    icon = Icons.Rounded.BookmarkBorder,
                    tint = healthColors.stepsAccent,
                    bg = healthColors.stepsSoftBg,
                    title = stringResource(R.string.nutrition_opt_lib_title, customFoodCount),
                    subtitle = stringResource(R.string.nutrition_opt_lib_sub),
                    onClick = {
                        showEntrySheet = false
                        onOpenCustomFoodLibrary()
                    }
                )

                EntryOptionTile(
                    icon = Icons.Rounded.AddCircleOutline,
                    tint = healthColors.proteinAccent,
                    bg = healthColors.proteinSoftBg,
                    title = stringResource(R.string.nutrition_opt_create_title),
                    subtitle = stringResource(R.string.nutrition_opt_create_sub),
                    onClick = {
                        showEntrySheet = false
                        showCreateCustomFoodDialog = true
                    }
                )

                EntryOptionTile(
                    icon = Icons.Rounded.EditNote,
                    tint = healthColors.intakeAccent,
                    bg = healthColors.intakeSoftBg,
                    title = stringResource(R.string.nutrition_opt_manual_title),
                    subtitle = stringResource(R.string.nutrition_opt_manual_sub),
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
            title = if (isViewingToday) {
                stringResource(R.string.nutrition_manual_dialog_title)
            } else {
                stringResource(R.string.nutrition_manual_backfill_title, selectedDateIso)
            },
            confirmLabel = stringResource(R.string.nutrition_confirm_log_target, dateActionTargetLabel),
            gramsLabel = stringResource(R.string.nutrition_serving_label),
            onDismiss = { showAddManualDialog = false },
            onConfirm = { name, amount, unit, calories, carbs, protein, fat, micros, _ ->
                onAddManualFood(name, amount, unit, calories, carbs, protein, fat, micros)
                showAddManualDialog = false
            }
        )
    }

    if (showCreateCustomFoodDialog) {
        FoodEntryEditDialog(
            title = stringResource(R.string.nutrition_create_food_title),
            confirmLabel = stringResource(R.string.btn_save_to_library),
            gramsLabel = stringResource(R.string.label_serving_base),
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
            title = stringResource(R.string.nutrition_edit_entry_title, entry.date),
            confirmLabel = stringResource(R.string.nutrition_confirm_save_changes),
            gramsLabel = stringResource(R.string.nutrition_serving_label),
            subtitleNote = stringResource(R.string.nutrition_edit_entry_sub),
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
                            text = stringResource(R.string.nutrition_subtitle),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.nutrition_title),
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
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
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
                                stringResource(R.string.nutrition_ai_cta_today)
                            } else {
                                stringResource(R.string.nutrition_ai_cta_date, selectedDateIso)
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
                        color = healthColors.aiBadgeBg.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, healthColors.aiAccent.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = healthColors.aiAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.nutrition_scan_shortcut_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = healthColors.aiAccent
                                )
                                Text(
                                    text = stringResource(R.string.nutrition_scan_shortcut_sub),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = healthColors.aiAccent.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenCustomFoodLibrary,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = healthColors.stepsAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.nutrition_lib_shortcut_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.nutrition_lib_shortcut_sub, customFoodCount),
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
                            stringResource(R.string.nutrition_entries_today, entries.size)
                        } else {
                            stringResource(R.string.nutrition_entries_date, selectedDateIso, entries.size)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (entries.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.nutrition_entries_hint),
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
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_fab_add_food)
            )
        }
    }
}

@Composable
private fun MicronutrientsEntryCard(
    micronutrients: MicronutrientTotals,
    onClick: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = healthColors.sleepSoftBg.copy(alpha = 0.6f),
        borderColor = healthColors.sleepAccent.copy(alpha = 0.22f),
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
                    tint = healthColors.sleepAccent,
                    backgroundColor = MaterialTheme.colorScheme.surface
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.nutrition_micros_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = healthColors.sleepCardTitle
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(
                            R.string.nutrition_micros_card_summary,
                            formatOneDecimal(micronutrients.fiberGrams.toDouble()),
                            micronutrients.sodiumMg.toInt(),
                            formatOneDecimal(micronutrients.vitaminCMg.toDouble())
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = healthColors.sleepAccent
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = healthColors.sleepAccent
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
    val activeLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isToday = selectedDate == todayDate
    val isoStr = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    val dayTag = when (selectedDate) {
        todayDate -> stringResource(R.string.today)
        todayDate.minusDays(1) -> stringResource(R.string.yesterday)
        todayDate.minusDays(2) -> stringResource(R.string.day_before_yesterday)
        todayDate.plusDays(1) -> stringResource(R.string.tomorrow)
        else -> selectedDate.dayOfWeek.getDisplayName(TextStyle.SHORT, activeLocale)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isToday) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            }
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
                        contentDescription = stringResource(R.string.nutrition_cd_prev_day),
                        tint = MaterialTheme.colorScheme.primary,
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
                    contentDescription = stringResource(R.string.nutrition_cd_pick_date),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$isoStr ($dayTag)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                if (!isToday) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onJumpToToday,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.nutrition_jump_today),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                        contentDescription = stringResource(R.string.nutrition_cd_next_day),
                        tint = MaterialTheme.colorScheme.primary,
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
    val healthColors = MaterialTheme.healthColors
    val calProgress = if (summary.targetCalories > 0) {
        (summary.consumedCalories.toFloat() / summary.targetCalories.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val diff = summary.targetCalories - summary.consumedCalories
    val statusText = if (diff >= 0) {
        stringResource(R.string.nutrition_remaining_kcal, diff)
    } else {
        stringResource(R.string.nutrition_exceeded_kcal, -diff)
    }

    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = if (isToday) {
                        stringResource(R.string.nutrition_overview_today)
                    } else {
                        stringResource(R.string.nutrition_overview_date, selectedDateIso)
                    },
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
                        text = "/ ${summary.targetCalories} ${stringResource(R.string.unit_kcal)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (diff >= 0) healthColors.intakeSoftBg else MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (diff >= 0) healthColors.intakeAccent else MaterialTheme.colorScheme.error,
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
            color = healthColors.intakeAccent,
            trackColor = healthColors.intakeSoftBg,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MacroProgressBar(
                label = stringResource(R.string.macro_carbs),
                currentGrams = summary.consumedCarbs,
                targetGrams = summary.targetCarbs,
                accentColor = healthColors.carbsAccent,
                trackColor = healthColors.carbsSoftBg
            )
            MacroProgressBar(
                label = stringResource(R.string.macro_protein),
                currentGrams = summary.consumedProtein,
                targetGrams = summary.targetProtein,
                accentColor = healthColors.proteinAccent,
                trackColor = healthColors.proteinSoftBg
            )
            MacroProgressBar(
                label = stringResource(R.string.macro_fat),
                currentGrams = summary.consumedFat,
                targetGrams = summary.targetFat,
                accentColor = healthColors.fatAccent,
                trackColor = healthColors.fatSoftBg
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
            val isTriggered = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = if (isTriggered) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                label = "swipeDeleteBg"
            )
            val iconColor = if (isTriggered) {
                MaterialTheme.colorScheme.onError
            } else {
                MaterialTheme.colorScheme.onErrorContainer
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
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.labelLarge,
                        color = iconColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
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
    val healthColors = MaterialTheme.healthColors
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
                            SourceBadge(
                                label = stringResource(R.string.nutrition_source_ai),
                                textColor = healthColors.aiAccent,
                                bgColor = healthColors.aiBadgeBg
                            )
                        }
                        "LIBRARY" -> {
                            Spacer(modifier = Modifier.width(6.dp))
                            SourceBadge(
                                label = stringResource(R.string.nutrition_source_library),
                                textColor = healthColors.stepsAccent,
                                bgColor = healthColors.stepsSoftBg
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.nutrition_entry_time_portion,
                        timeStr,
                        formatOneDecimal(entry.grams),
                        unit
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${entry.calories}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = healthColors.intakeAccent
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = stringResource(R.string.unit_kcal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroPill(
                text = stringResource(R.string.portion_pill_carbs, formatOneDecimal(entry.carbs)),
                textColor = healthColors.carbsAccent,
                bgColor = healthColors.carbsSoftBg
            )
            MacroPill(
                text = stringResource(R.string.portion_pill_protein, formatOneDecimal(entry.protein)),
                textColor = healthColors.proteinAccent,
                bgColor = healthColors.proteinSoftBg
            )
            MacroPill(
                text = stringResource(R.string.portion_pill_fat, formatOneDecimal(entry.fat)),
                textColor = healthColors.fatAccent,
                bgColor = healthColors.fatSoftBg
            )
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
                text = if (isToday) {
                    stringResource(R.string.nutrition_empty_today)
                } else {
                    stringResource(R.string.nutrition_empty_date, selectedDateIso)
                },
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isToday) {
                    stringResource(R.string.nutrition_empty_today_sub)
                } else {
                    stringResource(R.string.nutrition_empty_date_sub)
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
                    Text(stringResource(R.string.nutrition_btn_library))
                }
                Button(
                    onClick = onOpenAiChat,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.nutrition_btn_ai))
                }
            }
        }
    }
}
