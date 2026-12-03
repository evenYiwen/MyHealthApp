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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.FoodEntryEditDialog
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.NutritionLabelSourceDialog
import com.example.myhealthapp.ui.components.PortionLogDialog
import com.example.myhealthapp.ui.components.formatOneDecimal
import com.example.myhealthapp.ui.theme.CarbsAccent
import com.example.myhealthapp.ui.theme.CarbsSoftBg
import com.example.myhealthapp.ui.theme.FatAccent
import com.example.myhealthapp.ui.theme.FatSoftBg
import com.example.myhealthapp.ui.theme.HealthBackground
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.ProteinAccent
import com.example.myhealthapp.ui.theme.ProteinSoftBg
import com.example.myhealthapp.ui.theme.SleepAccent
import com.example.myhealthapp.ui.theme.SleepSoftBg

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
            title = "创建新自定义食物",
            confirmLabel = "保存到食物库",
            gramsLabel = "每份基准",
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
            title = "编辑自定义食物",
            confirmLabel = "保存修改",
            gramsLabel = "每份基准",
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
        containerColor = HealthBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "我的常用食物库",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "支持 g/ml/oz 多单位 · 拍成分表自动建库",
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
                actions = {
                    TextButton(onClick = { showCreateDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("新建", fontWeight = FontWeight.SemiBold)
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
            // Prominent "Scan Nutrition Facts Label" CTA at top of Library
            item {
                Button(
                    onClick = { showLabelScanPicker = true },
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
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "拍营养成分表建库（自动识别 kJ/kcal）",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("搜索我的常用食物…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = HealthPrimary,
                        unfocusedBorderColor = HealthOutlineVariant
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
                                text = if (searchQuery.isBlank()) "食物库还没有食物" else "未找到匹配的食物",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "可拍包装背面的营养成分表自动建库，或点击右上角手动创建。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("创建新自定义食物")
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
                            color = SleepSoftBg
                        ) {
                            Text(
                                text = "含微量元素",
                                style = MaterialTheme.typography.labelSmall,
                                color = SleepAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "标准每份 ${formatOneDecimal(food.servingGrams)} $unit · 点击按份量记入",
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
                        color = IntakeAccent
                    )
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "编辑自定义食物",
                        tint = HealthPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除自定义食物",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryMacroPill("碳水 ${formatOneDecimal(food.carbs)}g", CarbsAccent, CarbsSoftBg)
            LibraryMacroPill("蛋白 ${formatOneDecimal(food.protein)}g", ProteinAccent, ProteinSoftBg)
            LibraryMacroPill("脂肪 ${formatOneDecimal(food.fat)}g", FatAccent, FatSoftBg)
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
