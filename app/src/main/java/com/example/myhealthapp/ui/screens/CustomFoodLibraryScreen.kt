package com.example.myhealthapp.ui.screens

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.FoodEntryEditDialog
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.NutritionLabelSourceDialog
import com.example.myhealthapp.ui.components.PortionLogDialog
import com.example.myhealthapp.ui.components.formatOneDecimal
import com.example.myhealthapp.ui.theme.healthColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFoodLibraryScreen(
    customFoods: List<CustomFoodEntity>,
    onNavigateBack: () -> Unit,
    onLogCustomFood: (CustomFoodEntity, Double) -> Unit,
    onScanNutritionLabel: (Context, Uri) -> Unit,
    onSaveCustomFood: (
        editingId: Long,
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
    onDeleteCustomFood: (CustomFoodEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showLabelScanPicker by rememberSaveable { mutableStateOf(false) }
    var editingFood by remember { mutableStateOf<CustomFoodEntity?>(null) }
    var selectedFoodForPortion by remember { mutableStateOf<CustomFoodEntity?>(null) }

    val filteredFoods = remember(customFoods, searchQuery) {
        if (searchQuery.isBlank()) {
            customFoods
        } else {
            customFoods.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    if (showLabelScanPicker) {
        NutritionLabelSourceDialog(
            onDismiss = { showLabelScanPicker = false },
            onImageSelected = onScanNutritionLabel
        )
    }

    if (showCreateDialog) {
        FoodEntryEditDialog(
            title = stringResource(R.string.nutrition_create_food_title),
            confirmLabel = stringResource(R.string.btn_save_to_library),
            gramsLabel = stringResource(R.string.label_serving_base),
            showAlsoLogCheckbox = true,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, amount, unit, calories, carbs, protein, fat, micros, alsoLog ->
                onSaveCustomFood(0L, name, amount, unit, calories, carbs, protein, fat, micros, alsoLog)
                showCreateDialog = false
            }
        )
    }

    editingFood?.let { food ->
        val foodMicros = food.toMicronutrientTotals()
        FoodEntryEditDialog(
            title = stringResource(R.string.library_edit_title),
            confirmLabel = stringResource(R.string.nutrition_confirm_save_changes),
            gramsLabel = stringResource(R.string.label_serving_base),
            initialName = food.name,
            initialGrams = food.servingGrams,
            initialServingUnit = food.servingUnit,
            initialCalories = food.calories,
            initialCarbs = food.carbs,
            initialProtein = food.protein,
            initialFat = food.fat,
            initialMicros = foodMicros,
            initialExpandMicros = foodMicros.hasAnyPositive(),
            onDismiss = { editingFood = null },
            onConfirm = { name, amount, unit, calories, carbs, protein, fat, micros, _ ->
                onSaveCustomFood(food.id, name, amount, unit, calories, carbs, protein, fat, micros, false)
                editingFood = null
            }
        )
    }

    selectedFoodForPortion?.let { food ->
        PortionLogDialog(
            food = food,
            onDismiss = { selectedFoodForPortion = null },
            onConfirm = { actualAmount ->
                onLogCustomFood(food, actualAmount)
                selectedFoodForPortion = null
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.library_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.library_subtitle),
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
                actions = {
                    TextButton(onClick = { showCreateDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.library_btn_new), fontWeight = FontWeight.SemiBold)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = { showLabelScanPicker = true },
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
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.library_cta_scan),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.library_search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filteredFoods.isEmpty()) {
                item {
                    HealthCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    stringResource(R.string.library_empty_title)
                                } else {
                                    stringResource(R.string.library_empty_search)
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.library_empty_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(stringResource(R.string.nutrition_create_food_title))
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredFoods,
                    key = { it.id }
                ) { food ->
                    CustomFoodCard(
                        food = food,
                        onClick = { selectedFoodForPortion = food },
                        onEdit = { editingFood = food },
                        onDelete = { onDeleteCustomFood(food) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomFoodCard(
    food: CustomFoodEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    val unit = food.servingUnit.ifBlank { "g" }
    val hasMicros = food.toMicronutrientTotals().hasAnyPositive()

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
                        text = food.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (hasMicros) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = healthColors.sleepSoftBg
                        ) {
                            Text(
                                text = stringResource(R.string.library_badge_micros),
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.sleepAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.library_serving_hint, formatOneDecimal(food.servingGrams), unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${food.calories}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = healthColors.intakeAccent
                    )
                    Text(
                        text = stringResource(R.string.unit_kcal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit_custom_food),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_custom_food),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryMacroPill(
                stringResource(R.string.portion_pill_carbs, formatOneDecimal(food.carbs)),
                healthColors.carbsAccent,
                healthColors.carbsSoftBg
            )
            LibraryMacroPill(
                stringResource(R.string.portion_pill_protein, formatOneDecimal(food.protein)),
                healthColors.proteinAccent,
                healthColors.proteinSoftBg
            )
            LibraryMacroPill(
                stringResource(R.string.portion_pill_fat, formatOneDecimal(food.fat)),
                healthColors.fatAccent,
                healthColors.fatSoftBg
            )
        }
    }
}

@Composable
private fun LibraryMacroPill(text: String, textColor: Color, bgColor: Color) {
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
