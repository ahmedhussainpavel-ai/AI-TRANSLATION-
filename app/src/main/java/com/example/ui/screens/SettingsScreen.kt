package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.TranslatorViewModel

@Composable
fun SettingsScreen(
    translatorViewModel: TranslatorViewModel,
    dashboardViewModel: DashboardViewModel
) {
    var speechPitch by remember { mutableFloatStateOf(1.0f) }
    var speechSpeed by remember { mutableFloatStateOf(1.0f) }
    var showWipeHistoryDialog by remember { mutableStateOf(false) }

    // Sync VM initially
    LaunchedEffect(speechPitch, speechSpeed) {
        translatorViewModel.updateTtsPreferences(speechPitch, speechSpeed)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Settings headers with branding Capsule
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    text = "Application Preferences",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Configure voice profiles, dialect mappings, and database operations",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1.0f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Voice settings parameters card group
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = "", tint = MaterialTheme.colorScheme.primary)
                            Text("Voice Output (TTS) configuration", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Pitch selection
                        Text(
                            text = "Speech Tone Pitch: ${"%.1f".format(speechPitch)}x",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Slider(
                            value = speechPitch,
                            onValueChange = { speechPitch = it },
                            valueRange = 0.5f..1.8f,
                            modifier = Modifier.testTag("pitch_slider")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Rate selection
                        Text(
                            text = "Speech Output Rate/Speed: ${"%.1f".format(speechSpeed)}x",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Slider(
                            value = speechSpeed,
                            onValueChange = { speechSpeed = it },
                            valueRange = 0.5f..1.8f,
                            modifier = Modifier.testTag("speed_slider")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Test parameters trigger
                        Button(
                            onClick = {
                                // VM will speak instantly
                                translatorViewModel.setSourceText("Testing deep sound synthesizer parameters.")
                                translatorViewModel.translateInput()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("tts_settings_test"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Synthesize Voice Profile Test", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Dialect guides explanation
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "", tint = MaterialTheme.colorScheme.tertiary)
                            Text("Cognitive Dialect Engine", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Our translator supports regional accents/dialects: Sylheti, Noakhali, Chittagonian, and Arabic accents. Standard Speech-to-Text maps them phonetically; Gemini's context logic reconstructs the correct words before translating to ensure extreme accuracy.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Security and database operations wipe history
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = "", tint = MaterialTheme.colorScheme.error)
                            Text("Privacy & Storage Control", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Transactions are saved locally on your device's secure Room/SQLite sandbox. To clear memory cache and delete all history rows:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { showWipeHistoryDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("wipe_db_trigger")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear all local SQLite storage", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Google Play Store Compliance & GDPR Disclosures CARD
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = "", tint = MaterialTheme.colorScheme.primary)
                            Text("Play Store & GDPR Disclosures", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "This application strictly adheres to the data minimization principle under GDPR Article 5:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BulletItem("Data Retention", "Your voice inputs, camera transcripts, and translation logs are kept locally on your device storage. To erase everything immediately, use the Storage Control above.")
                            BulletItem("Third-Party Training", "No voice records or text prompts are packaged or training-retained for external AI models under enterprise safety assurances.")
                            BulletItem("Permissions Transparency", "The 'RECORD_AUDIO' permission is called solely to stream microphone patterns for real-time translation and is immediately discarded.")
                            BulletItem("Multimodal Images", "Camera pictures are analyzed client-side via in-memory scaled buffers and are never stored on persistent storage.")
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Policy version: v1.0.4-RC",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            TextButton(
                                onClick = {
                                    // Simulated external regulatory reference link
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Privacy Policy Legal Hub", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Wipe conformation dialog block
    if (showWipeHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showWipeHistoryDialog = false },
            title = { Text("Wipe Local Storage Cache?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently delete all records, translations, stats, and conversations from your local database sandbox. This action is irreversible.", fontSize = 14.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dashboardViewModel.clearAllHistory()
                        showWipeHistoryDialog = false
                    },
                    modifier = Modifier.testTag("confirm_wipe_button")
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BulletItem(title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), lineHeight = 15.sp)
        }
    }
}
