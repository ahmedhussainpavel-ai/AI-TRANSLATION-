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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.example.data.model.Language
import com.example.data.model.LanguageHelper
import com.example.ui.viewmodel.ActiveSpeaker
import com.example.ui.viewmodel.ConversationViewModel

@Composable
fun ConversationScreen(viewModel: ConversationViewModel) {
    val context = LocalContext.current
    val speakerALang by viewModel.speakerALang.collectAsState()
    val speakerBLang by viewModel.speakerBLang.collectAsState()
    val transcript by viewModel.conversationTranscript.collectAsState()
    val activeSpeaker by viewModel.activeSpeakerRecording.collectAsState()
    val loading by viewModel.loadingTranslation.collectAsState()
    val error by viewModel.serviceError.collectAsState()

    var showSpeakerALangSheet by remember { mutableStateOf(false) }
    var showSpeakerBLangSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Scroll to the bottom as soon as transcripts grow
    LaunchedEffect(transcript.size) {
        if (transcript.isNotEmpty()) {
            listState.animateScrollToItem(transcript.size - 1)
        }
    }

    var recordAudioPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> recordAudioPermissionGranted = granted }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Conversation Top Bar with logo branding
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Gradient-filled capsule logo representing the "Global AI" HTML branding
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF4285F4), Color(0xFFA87FF3))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .border(width = 2.dp, color = Color.White, shape = androidx.compose.foundation.shape.CircleShape)
                    )
                }
                Column {
                    Text(
                        text = "Bilingual Chat",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Live dialogue flow processing",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }

            IconButton(
                onClick = { viewModel.clearTranscript() },
                modifier = Modifier.testTag("clear_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Restart Live Chat",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        // Active Speaker Language configuration strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Speaker A Language Config block
            Card(
                modifier = Modifier
                    .weight(1.0f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showSpeakerALangSheet = true }
                    .testTag("speaker_a_lang_trigger"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(speakerALang.flagEmoji, fontSize = 22.sp)
                    Column {
                        Text("SPEAKER A", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(speakerALang.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "", modifier = Modifier.size(16.dp))
                }
            }

            // Speaker B Language Config block
            Card(
                modifier = Modifier
                    .weight(1.0f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showSpeakerBLangSheet = true }
                    .testTag("speaker_b_lang_trigger"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(speakerBLang.flagEmoji, fontSize = 22.sp)
                    Column {
                        Text("SPEAKER B", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        Text(speakerBLang.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "", modifier = Modifier.size(16.dp))
                }
            }
        }

        // Display errors or notices
        if (error != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = error!!, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.dismissError() }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Live scrolling conversation Feed
        Box(
            modifier = Modifier
                .weight(1.0f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            if (transcript.isEmpty()) {
                // Empty state view
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = "Empty Conversation",
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No dialogues spoken yet.",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "Interact using the speaker microphone triggers below.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp, top = 8.dp)
                ) {
                    items(transcript, key = { it.id }) { bubble ->
                        val isA = bubble.speaker == ActiveSpeaker.SPEAKER_A
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (isA) 0.dp else 40.dp,
                                    end = if (isA) 40.dp else 0.dp
                                ),
                            horizontalAlignment = if (isA) Alignment.Start else Alignment.End
                        ) {
                            // Speaker tag
                            Text(
                                text = if (isA) "Speaker A (${bubble.sourceLangEmoji})" else "Speaker B (${bubble.sourceLangEmoji})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )

                            // Dialogue Bubble Box
                            Box(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomEnd = if (isA) 16.dp else 2.dp,
                                            bottomStart = if (isA) 2.dp else 16.dp
                                        )
                                    )
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        BorderStroke(
                                            width = 1.dp,
                                            color = if (isA) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                                        ),
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomEnd = if (isA) 16.dp else 2.dp,
                                            bottomStart = if (isA) 2.dp else 16.dp
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Column {
                                    // Original Text Spoken
                                    Text(
                                        text = bubble.originalText,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    // Translated output
                                    Text(
                                        text = bubble.translatedText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Small analysis feedback spinner overlay
            if (loading) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Instant translating...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Alternate bilingual recording deck (Control Center)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            tonalElevation = 0.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(visible = activeSpeaker != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ConversationSimulatedWaveform(
                            isActiveA = activeSpeaker == ActiveSpeaker.SPEAKER_A
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 24.dp, start = 24.dp, end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                // Speaker A Mic Button
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = {
                            if (recordAudioPermissionGranted) {
                                viewModel.triggerMic(ActiveSpeaker.SPEAKER_A)
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("speaker_a_mic")
                            .clip(RoundedCornerShape(36.dp))
                            .background(
                                if (activeSpeaker == ActiveSpeaker.SPEAKER_A) Color(0xFF10B981)
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                    ) {
                        Icon(
                            imageVector = if (activeSpeaker == ActiveSpeaker.SPEAKER_A) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Speak A",
                            tint = if (activeSpeaker == ActiveSpeaker.SPEAKER_A) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (activeSpeaker == ActiveSpeaker.SPEAKER_A) "Listening A" else "Tap for A",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeSpeaker == ActiveSpeaker.SPEAKER_A) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface
                    )
                }

                // Divider line
                VerticalDivider(modifier = Modifier.height(48.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                // Speaker B Mic Button
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = {
                            if (recordAudioPermissionGranted) {
                                viewModel.triggerMic(ActiveSpeaker.SPEAKER_B)
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("speaker_b_mic")
                            .clip(RoundedCornerShape(36.dp))
                            .background(
                                if (activeSpeaker == ActiveSpeaker.SPEAKER_B) Color(0xFF10B981)
                                else MaterialTheme.colorScheme.secondaryContainer
                            )
                    ) {
                        Icon(
                            imageVector = if (activeSpeaker == ActiveSpeaker.SPEAKER_B) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Speak B",
                            tint = if (activeSpeaker == ActiveSpeaker.SPEAKER_B) Color.White else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (activeSpeaker == ActiveSpeaker.SPEAKER_B) "Listening B" else "Tap for B",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeSpeaker == ActiveSpeaker.SPEAKER_B) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
    }

    // Language list dialogue boxes for dynamic config
    if (showSpeakerALangSheet) {
        AlertDialog(
            onDismissRequest = { showSpeakerALangSheet = false },
            confirmButton = {},
            title = { Text("Speaker A Language") },
            text = {
                LazyColumn {
                    val filteredLangs = LanguageHelper.languages.filter { it.code != "auto" }
                    items(filteredLangs) { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectSpeakerALanguage(lang)
                                    showSpeakerALangSheet = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(lang.flagEmoji, fontSize = 20.sp)
                            Text(lang.name, fontSize = 16.sp)
                        }
                    }
                }
            }
        )
    }

    if (showSpeakerBLangSheet) {
        AlertDialog(
            onDismissRequest = { showSpeakerBLangSheet = false },
            confirmButton = {},
            title = { Text("Speaker B Language") },
            text = {
                LazyColumn {
                    val filteredLangs = LanguageHelper.languages.filter { it.code != "auto" }
                    items(filteredLangs) { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectSpeakerBLanguage(lang)
                                    showSpeakerBLangSheet = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(lang.flagEmoji, fontSize = 20.sp)
                            Text(lang.name, fontSize = 16.sp)
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun ConversationSimulatedWaveform(isActiveA: Boolean) {
    Row(
        modifier = Modifier
            .height(24.dp)
            .width(200.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "conv_waveform")
        val heights = listOf(16.dp, 8.dp, 22.dp, 12.dp, 20.dp, 6.dp, 14.dp, 10.dp)
        heights.forEachIndexed { index, baseHeight ->
            val animatedHeight by infiniteTransition.animateValue(
                initialValue = 4.dp,
                targetValue = baseHeight,
                typeConverter = Dp.VectorConverter,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 260 + index * 40, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "conv_bar_$index"
            )
            val barColor = if (isActiveA) {
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    )
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(animatedHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

