package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.Dialect
import com.example.data.model.Language
import com.example.data.model.LanguageHelper
import com.example.ui.viewmodel.TranslatorUiState
import com.example.ui.viewmodel.TranslatorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTranslateScreen(viewModel: TranslatorViewModel) {
    val context = LocalContext.current
    val sourceText by viewModel.sourceText.collectAsState()
    val translatedResult by viewModel.translatedResult.collectAsState()
    val sourceLang by viewModel.sourceLang.collectAsState()
    val targetLang by viewModel.targetLang.collectAsState()
    val selectedDialect by viewModel.selectedDialect.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    var showSourceLangSheet by remember { mutableStateOf(false) }
    var showTargetLangSheet by remember { mutableStateOf(false) }
    var showDialectSheet by remember { mutableStateOf(false) }

    // Request permissions launcher for mic
    var recordAudioPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> recordAudioPermissionGranted = granted }
    )

    // Filter dialects based on selected source language
    val availableDialects = remember(sourceLang) {
        listOf(Dialect("Standard", "Neutral standard pronunciation", "all", "Standard")) +
        LanguageHelper.dialects.filter { it.baseLanguageCode == sourceLang.code }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Identity Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Gradient-filled capsule logo representing the "Global AI" HTML branding
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF4285F4), Color(0xFFA87FF3))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(17.dp)
                            .border(width = 2.5.dp, color = Color.White, shape = androidx.compose.foundation.shape.CircleShape)
                    )
                }
                Column {
                    Text(
                        text = "Global AI",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Live voice translation with dialect processing",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }
        }

        // Language Selectors Row
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Source Lang Selector
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSourceLangSheet = true }
                            .padding(8.dp)
                            .testTag("source_language_dropdown"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = sourceLang.flagEmoji, fontSize = 20.sp)
                            Text(text = sourceLang.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Source")
                        }
                    }

                    // Swap Arrow Button
                    IconButton(
                        onClick = { viewModel.swapLanguages() },
                        modifier = Modifier.testTag("swap_lang_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Swap Languages",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Target Lang Selector
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showTargetLangSheet = true }
                            .padding(8.dp)
                            .testTag("target_language_dropdown"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = targetLang.flagEmoji, fontSize = 20.sp)
                            Text(text = targetLang.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Target")
                        }
                    }
                }
            }
        }

        // Dialect Override selector
        item {
            AnimatedVisibility(visible = availableDialects.size > 1) {
                Surface(
                    onClick = { showDialectSheet = true },
                    modifier = Modifier.fillMaxWidth().testTag("dialect_select_trigger"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Translate, contentDescription = "Dialect Accent Mode", tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Speech Dialect Style", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                Text(selectedDialect, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Icon(Icons.Default.ArrowForwardIos, contentDescription = "Open", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Original Input Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                border = CardDefaults.outlinedCardBorder(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Original Context",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sourceText,
                        onValueChange = { viewModel.setSourceText(it) },
                        placeholder = { Text("Tape text to translate or tap microphone to speak...", fontSize = 14.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                            .testTag("source_text_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick Clear Button
                        IconButton(
                            onClick = { viewModel.setSourceText("") },
                            enabled = sourceText.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Source text")
                        }

                        // Translate Action Button
                        Button(
                            onClick = { viewModel.translateInput() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("trigger_translate_button"),
                            shape = RoundedCornerShape(12.dp),
                            enabled = sourceText.trim().isNotEmpty() && uiState != TranslatorUiState.Translating
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send text", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Translate", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Translation Result Box with AI explanations
        item {
            AnimatedVisibility(
                visible = translatedResult != null || uiState is TranslatorUiState.Translating || uiState is TranslatorUiState.Error,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI Contextual Translation",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Play Audio Icon
                            if (translatedResult != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { viewModel.speakTranslation() },
                                        modifier = Modifier.testTag("tts_play_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.VolumeUp,
                                            contentDescription = "Speak translation",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        when (val state = uiState) {
                            is TranslatorUiState.Translating -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(strokeWidth = 3.dp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("AI analyzing dialect and phrasing...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            is TranslatorUiState.Error -> {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            else -> {
                                val result = translatedResult
                                if (result != null) {
                                    Text(
                                        text = result.translatedText,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("translated_result_text")
                                    )

                                    if (result.contextNote.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Info,
                                                    contentDescription = "Grammar Note",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = result.contextNote,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Massive Audio Recording Mic Node
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Pulse ring animation
                    Surface(
                        onClick = {
                            if (recordAudioPermissionGranted) {
                                if (isRecording) {
                                    viewModel.stopListening()
                                } else {
                                    viewModel.startListening()
                                }
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(86.dp)
                            .testTag("main_mic_button"),
                        shape = RoundedCornerShape(43.dp),
                        color = if (isRecording) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        tonalElevation = 10.dp,
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Square else Icons.Default.Mic,
                                contentDescription = "Tap to Speak",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedVisibility(visible = isRecording) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            SimulatedWaveform()
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    Text(
                        text = if (isRecording) "Recording... Tap to Stop" else "Tap Mic to Start Voice translation",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isRecording) Color(0xFF10B981) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }

    // Modal Bottom Sheets for choosing source language
    if (showSourceLangSheet) {
        AlertDialog(
            onDismissRequest = { showSourceLangSheet = false },
            confirmButton = {},
            title = { Text("Source Language", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(LanguageHelper.languages.size) { index ->
                        val lang = LanguageHelper.languages[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectSourceLanguage(lang)
                                    viewModel.setDialect("Standard")
                                    showSourceLangSheet = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = lang.flagEmoji, fontSize = 22.sp)
                            Text(
                                text = lang.name,
                                fontSize = 16.sp,
                                fontWeight = if (lang.code == sourceLang.code) FontWeight.Bold else FontWeight.Normal,
                                color = if (lang.code == sourceLang.code) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        )
    }

    if (showTargetLangSheet) {
        AlertDialog(
            onDismissRequest = { showTargetLangSheet = false },
            confirmButton = {},
            title = { Text("Target Language", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Do not allow auto detect for target
                    val filteredTargets = LanguageHelper.languages.filter { it.code != "auto" }
                    items(filteredTargets.size) { index ->
                        val lang = filteredTargets[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectTargetLanguage(lang)
                                    showTargetLangSheet = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = lang.flagEmoji, fontSize = 22.sp)
                            Text(
                                text = lang.name,
                                fontSize = 16.sp,
                                fontWeight = if (lang.code == targetLang.code) FontWeight.Bold else FontWeight.Normal,
                                color = if (lang.code == targetLang.code) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        )
    }

    if (showDialectSheet) {
        AlertDialog(
            onDismissRequest = { showDialectSheet = false },
            confirmButton = {},
            title = { Text("Choose ${sourceLang.name} Dialect Style", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableDialects.size) { index ->
                        val d = availableDialects[index]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.setDialect(d.name)
                                    showDialectSheet = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = d.name,
                                fontSize = 16.sp,
                                fontWeight = if (d.name == selectedDialect) FontWeight.Bold else FontWeight.Normal,
                                color = if (d.name == selectedDialect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = d.description,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun SimulatedWaveform() {
    Row(
        modifier = Modifier
            .height(26.dp)
            .width(220.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "waveform")
        val heights = listOf(14.dp, 24.dp, 8.dp, 22.dp, 12.dp, 20.dp, 15.dp, 6.dp, 18.dp, 10.dp)
        heights.forEachIndexed { index, baseHeight ->
            val animatedHeight by infiniteTransition.animateValue(
                initialValue = 4.dp,
                targetValue = baseHeight,
                typeConverter = Dp.VectorConverter,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 300 + index * 45, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(animatedHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                Color(0xFFA87FF3).copy(alpha = 0.8f)
                            )
                        )
                    )
            )
        }
    }
}

