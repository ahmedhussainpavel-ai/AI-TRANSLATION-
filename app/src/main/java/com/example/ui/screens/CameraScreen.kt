package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LanguageHelper
import com.example.ui.viewmodel.CameraTranslationViewModel
import com.example.ui.viewmodel.CameraUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(viewModel: CameraTranslationViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val targetLang by viewModel.targetLang.collectAsState()
    val ocrBitmap by viewModel.ocrBitmap.collectAsState()

    var showLangSheet by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            viewModel.setCapturedImage(uri)
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // OCR Camera Topbar Headers with branding Capsule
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
                    text = "Camera Translation",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "OCR text extraction and multi-layered translation",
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
            // Target Language choosing block
            item {
                Card(
                    onClick = { showLangSheet = true },
                    modifier = Modifier.fillMaxWidth().testTag("ocr_lang_dropdown"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(targetLang.flagEmoji, fontSize = 24.sp)
                            Column {
                                Text("TRANSLATE TO", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                Text(targetLang.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose target language")
                    }
                }
            }

            // Image Preview Card node
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (ocrBitmap != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = ocrBitmap!!.asImageBitmap(),
                                contentDescription = "Loaded OCR Target",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Clear / Pick Another Overlay Top Button
                            IconButton(
                                onClick = { viewModel.reset() },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear image")
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.clickable {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = "Upload Gallery photo",
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Upload Document / Sign Photo",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                "Support billing receipts, files, or transit boards",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            // Trigger Extract and translate Action node
            item {
                if (ocrBitmap != null && uiState !is CameraUiState.Translating) {
                    Button(
                        onClick = { viewModel.performCameraTranslation() },
                        modifier = Modifier.fillMaxWidth().testTag("ocr_start_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = "")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Extract & Translate Document text", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Translation results panel showing detailed JSON extracts
            item {
                AnimatedVisibility(
                    visible = uiState is CameraUiState.Translating || uiState is CameraUiState.Success || uiState is CameraUiState.Error,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            when (val state = uiState) {
                                is CameraUiState.Translating -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CircularProgressIndicator(strokeWidth = 3.dp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Scanning document structures & translating...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                is CameraUiState.Error -> {
                                    Text(
                                        text = state.message,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                is CameraUiState.Success -> {
                                    val r = state.result
                                    
                                    // Original Text Box
                                    Text("Identified Text Code (${r.detectedLanguage}):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(r.originalText, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                    // Translated text Box
                                    Text("Google/Gemini Translation Details:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = r.translatedText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("ocr_result_text")
                                    )

                                    if (r.contextNote.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text(r.contextNote, fontSize = 10.sp) },
                                            icon = { Icon(Icons.Default.Info, contentDescription = "", modifier = Modifier.size(12.dp)) }
                                        )
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Sheet selector
    if (showLangSheet) {
        AlertDialog(
            onDismissRequest = { showLangSheet = false },
            confirmButton = {},
            title = { Text("OCR Target Language") },
            text = {
                LazyColumn {
                    val list = LanguageHelper.languages.filter { it.code != "auto" }
                    items(list.size) { idx ->
                        val item = list[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectTargetLanguage(item)
                                    showLangSheet = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(item.flagEmoji, fontSize = 20.sp)
                            Text(item.name, fontSize = 16.sp)
                        }
                    }
                }
            }
        )
    }
}
