package com.example.myhealthapp.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.myhealthapp.R
import com.example.myhealthapp.data.remote.ParsedFoodItem
import com.example.myhealthapp.ui.components.CollapsibleFullSpectrumPanel
import com.example.myhealthapp.ui.components.formatOneDecimal
import com.example.myhealthapp.ui.theme.healthColors
import com.example.myhealthapp.ui.viewmodel.ChatMessage
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiNutritionChatScreen(
    messages: List<ChatMessage>,
    isAnalyzing: Boolean,
    hasApiKey: Boolean,
    geminiModelName: String = "gemini-3.8-flash-lite",
    targetDateIso: String = LocalDate.now().toString(),
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onSendMessage: (Context, String, Uri?) -> Unit,
    onUpdateParsedFood: (messageId: String, item: ParsedFoodItem) -> Unit,
    onConfirmParsedFood: (messageId: String, itemId: String) -> Unit,
    onConfirmAllParsedFoods: (messageId: String) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val isToday = remember(targetDateIso) { targetDateIso == LocalDate.now().toString() }
    val targetDateLabel = if (isToday) {
        stringResource(R.string.nutrition_target_today)
    } else {
        stringResource(R.string.nutrition_target_date, targetDateIso)
    }

    var inputText by rememberSaveable { mutableStateOf("") }
    var selectedImageUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedImageUri = selectedImageUriStr?.let { Uri.parse(it) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUriStr = uri.toString()
        }
    }

    val legacyGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImageUriStr = uri.toString()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriStr = pendingCameraUriStr
        pendingCameraUriStr = null
        if (success && uriStr != null) {
            selectedImageUriStr = uriStr
        } else if (!success) {
            Toast.makeText(
                context,
                context.getString(R.string.camera_cancelled_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun launchCameraSafely() {
        runCatching {
            val uri = createTempPhotoUri(context)
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }.onFailure { err ->
            Toast.makeText(
                context,
                context.getString(R.string.camera_launch_error, err.message ?: ""),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraSafely()
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.camera_permission_denied),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(messages.size, isAnalyzing) {
        val targetIndex = (messages.size + (if (isAnalyzing) 1 else 0) - 1).coerceAtLeast(0)
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isToday) {
                                stringResource(R.string.ai_chat_title_today)
                            } else {
                                stringResource(R.string.ai_chat_title_date, targetDateIso)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.ai_chat_subtitle, geminiModelName),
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
        },
        bottomBar = {
            ChatComposerBar(
                inputText = inputText,
                onInputChange = { inputText = it },
                selectedImageUri = selectedImageUri,
                onClearImage = { selectedImageUriStr = null },
                isAnalyzing = isAnalyzing,
                onPickPhoto = {
                    runCatching {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }.onFailure {
                        legacyGalleryLauncher.launch("image/*")
                    }
                },
                onTakePhoto = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        launchCameraSafely()
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                onSend = {
                    val textToSend = inputText
                    val imageToSend = selectedImageUri
                    if (textToSend.isNotBlank() || imageToSend != null) {
                        inputText = ""
                        selectedImageUriStr = null
                        onSendMessage(context, textToSend, imageToSend)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!hasApiKey) {
                Surface(
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = stringResource(R.string.ai_chat_no_key_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(
                    items = messages,
                    key = { it.id }
                ) { message ->
                    if (message.isUser) {
                        UserChatBubble(message = message)
                    } else {
                        AssistantChatSection(
                            message = message,
                            targetDateLabel = targetDateLabel,
                            onUpdateFood = { updated -> onUpdateParsedFood(message.id, updated) },
                            onConfirmFood = { itemId -> onConfirmParsedFood(message.id, itemId) },
                            onConfirmAll = { onConfirmAllParsedFoods(message.id) }
                        )
                    }
                }

                if (messages.size == 1 && !isAnalyzing) {
                    item {
                        val prompts = listOf(
                            stringResource(R.string.ai_chat_sample_1),
                            stringResource(R.string.ai_chat_sample_2),
                            stringResource(R.string.ai_chat_sample_3)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            prompts.forEach { sample ->
                                SuggestionChip(
                                    onClick = { inputText = sample },
                                    label = {
                                        Text(
                                            text = sample,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }
                    }
                }

                if (isAnalyzing) {
                    item {
                        AnalyzingBubble()
                    }
                }
            }
        }
    }
}

@Composable
private fun UserChatBubble(message: ChatMessage) {
    val displayText = if (message.isImageOnlyDefaultPrompt) {
        stringResource(R.string.ai_chat_image_only_msg)
    } else {
        message.text
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 290.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 6.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp
            ),
            color = MaterialTheme.colorScheme.primary
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!message.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = message.imageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun AssistantChatSection(
    message: ChatMessage,
    targetDateLabel: String,
    onUpdateFood: (ParsedFoodItem) -> Unit,
    onConfirmFood: (String) -> Unit,
    onConfirmAll: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    val displayText = if (message.isGreeting) {
        stringResource(R.string.ai_chat_greeting)
    } else {
        message.text
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(healthColors.aiBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = healthColors.aiAccent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Surface(
                modifier = Modifier.widthIn(max = 300.dp),
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = if (message.isError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (message.isError) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isError) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (message.parsedFoods.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(start = 40.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                message.parsedFoods.forEach { food ->
                    EditableFoodConfirmationCard(
                        item = food,
                        targetDateLabel = targetDateLabel,
                        onUpdate = onUpdateFood,
                        onConfirm = { onConfirmFood(food.id) }
                    )
                }

                val pendingCount = message.parsedFoods.count { !it.isConfirmed }
                if (message.parsedFoods.size > 1 && pendingCount > 1) {
                    FilledTonalButton(
                        onClick = onConfirmAll,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.ai_chat_confirm_all, pendingCount, targetDateLabel))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditableFoodConfirmationCard(
    item: ParsedFoodItem,
    targetDateLabel: String,
    onUpdate: (ParsedFoodItem) -> Unit,
    onConfirm: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    var isEditing by remember(item.id) { mutableStateOf(false) }

    var nameDraft by remember(item.id, item.name) { mutableStateOf(item.name) }
    var gramsDraft by remember(item.id, item.grams) { mutableStateOf(formatOneDecimal(item.grams)) }
    var caloriesDraft by remember(item.id, item.calories) { mutableStateOf(item.calories.toString()) }
    var carbsDraft by remember(item.id, item.carbs) { mutableStateOf(formatOneDecimal(item.carbs)) }
    var proteinDraft by remember(item.id, item.protein) { mutableStateOf(formatOneDecimal(item.protein)) }
    var fatDraft by remember(item.id, item.fat) { mutableStateOf(formatOneDecimal(item.fat)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isConfirmed) {
                healthColors.stepsAccent.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.ai_chat_est_grams, formatOneDecimal(item.grams)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!item.isConfirmed) {
                    Surface(
                        onClick = { isEditing = !isEditing },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.ai_chat_cd_edit),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEditing) {
                                    stringResource(R.string.action_collapse)
                                } else {
                                    stringResource(R.string.action_edit)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isEditing && !item.isConfirmed) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = {
                            nameDraft = it
                            onUpdate(item.copy(name = it))
                        },
                        label = { Text(stringResource(R.string.ai_chat_field_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactNumberField(
                            label = stringResource(R.string.ai_chat_field_grams),
                            value = gramsDraft,
                            allowDecimal = true,
                            onValueChange = {
                                gramsDraft = it
                                it.toDoubleOrNull()?.let { v -> onUpdate(item.copy(grams = v)) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CompactNumberField(
                            label = stringResource(R.string.ai_chat_field_calories),
                            value = caloriesDraft,
                            allowDecimal = false,
                            onValueChange = {
                                caloriesDraft = it
                                it.toIntOrNull()?.let { v -> onUpdate(item.copy(calories = v)) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactNumberField(
                            label = stringResource(R.string.field_carbs_g),
                            value = carbsDraft,
                            allowDecimal = true,
                            onValueChange = {
                                carbsDraft = it
                                it.toDoubleOrNull()?.let { v -> onUpdate(item.copy(carbs = v)) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CompactNumberField(
                            label = stringResource(R.string.field_protein_g),
                            value = proteinDraft,
                            allowDecimal = true,
                            onValueChange = {
                                proteinDraft = it
                                it.toDoubleOrNull()?.let { v -> onUpdate(item.copy(protein = v)) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CompactNumberField(
                            label = stringResource(R.string.field_fat_g),
                            value = fatDraft,
                            allowDecimal = true,
                            onValueChange = {
                                fatDraft = it
                                it.toDoubleOrNull()?.let { v -> onUpdate(item.copy(fat = v)) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !item.isConfirmed) { isEditing = true },
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NutritionStatBox(
                        label = stringResource(R.string.ai_chat_box_calories),
                        value = "${item.calories}",
                        unit = stringResource(R.string.unit_kcal),
                        accent = healthColors.intakeAccent,
                        bg = healthColors.intakeSoftBg,
                        modifier = Modifier.weight(1.2f)
                    )
                    NutritionStatBox(
                        label = stringResource(R.string.ai_chat_box_carbs),
                        value = formatOneDecimal(item.carbs),
                        unit = stringResource(R.string.unit_g),
                        accent = healthColors.carbsAccent,
                        bg = healthColors.carbsSoftBg,
                        modifier = Modifier.weight(1f)
                    )
                    NutritionStatBox(
                        label = stringResource(R.string.ai_chat_box_protein),
                        value = formatOneDecimal(item.protein),
                        unit = stringResource(R.string.unit_g),
                        accent = healthColors.proteinAccent,
                        bg = healthColors.proteinSoftBg,
                        modifier = Modifier.weight(1f)
                    )
                    NutritionStatBox(
                        label = stringResource(R.string.ai_chat_box_fat),
                        value = formatOneDecimal(item.fat),
                        unit = stringResource(R.string.unit_g),
                        accent = healthColors.fatAccent,
                        bg = healthColors.fatSoftBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Collapsible 3-category Full-Spectrum Nutrients Panel inside AI Confirmation Card
            CollapsibleFullSpectrumPanel(
                micros = item.toMicronutrientTotals(),
                isEditing = isEditing && !item.isConfirmed,
                headerTitle = stringResource(R.string.full_spectrum_default_header),
                onMicrosChange = { updatedMicros ->
                    onUpdate(item.withMicronutrients(updatedMicros))
                }
            )

            if (!item.isConfirmed) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onUpdate(item.copy(saveToLibrary = !item.saveToLibrary)) }
                ) {
                    Checkbox(
                        checked = item.saveToLibrary,
                        onCheckedChange = { checked -> onUpdate(item.copy(saveToLibrary = checked)) }
                    )
                    Text(
                        text = stringResource(R.string.ai_chat_save_library_check),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (item.isConfirmed) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = healthColors.stepsSoftBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = healthColors.stepsAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (item.saveToLibrary) {
                                stringResource(R.string.ai_chat_logged_and_saved, targetDateLabel)
                            } else {
                                stringResource(R.string.ai_chat_logged_only, targetDateLabel)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = healthColors.stepsAccent
                        )
                    }
                }
            } else {
                Button(
                    onClick = {
                        isEditing = false
                        onConfirm()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.ai_chat_confirm_item, targetDateLabel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun NutritionStatBox(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactNumberField(
    label: String,
    value: String,
    allowDecimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = if (allowDecimal) {
                raw.filter { it.isDigit() || it == '.' }
            } else {
                raw.filter { it.isDigit() }
            }
            onValueChange(filtered)
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

@Composable
private fun AnalyzingBubble() {
    val healthColors = MaterialTheme.healthColors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(healthColors.aiBadgeBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = healthColors.aiAccent
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = stringResource(R.string.ai_chat_analyzing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ChatComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    selectedImageUri: Uri?,
    onClearImage: () -> Unit,
    isAnalyzing: Boolean,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (selectedImageUri != null) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp, start = 4.dp)
                        .size(76.dp)
                ) {
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Surface(
                        onClick = onClearImage,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.78f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_remove_photo),
                                tint = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onPickPhoto,
                    enabled = !isAnalyzing
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_pick_gallery),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onTakePhoto,
                    enabled = !isAnalyzing
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.cd_take_photo),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_chat_input_hint),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier.weight(1f)
                )

                val canSend = !isAnalyzing && (inputText.isNotBlank() || selectedImageUri != null)
                Surface(
                    onClick = onSend,
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun createTempPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "food_photos").apply { mkdirs() }
    val file = File(dir, "meal_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}
