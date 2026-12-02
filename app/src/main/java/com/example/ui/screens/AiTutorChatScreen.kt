package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.ChatAiStatus
import com.example.ui.ChatMessage
import com.example.ui.ChatUiState
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.GeminiSparkleIcon
import com.example.ui.components.GeminiThinkingIndicator
import com.example.ui.components.GeminiTopBar
import com.example.ui.components.GeminiWelcomeHero
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.RoyalBlueSoftContainer
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SpaceGroteskFamily
import com.example.util.GeneratedPdfResult
import com.example.util.ImageHelper
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTutorChatScreen(
    studentName: String = "Student",
    uiState: ChatUiState,
    isOnline: Boolean,
    onInputChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onRetryClick: () -> Unit,
    onStarterPromptClick: (String) -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onClearPendingImage: () -> Unit,
    onVoiceResult: (String) -> Unit,
    onOpenQuizClick: () -> Unit,
    onOpenImageGenClick: () -> Unit,
    onExportMessagePdf: (ChatMessage, (GeneratedPdfResult) -> Unit, () -> Unit) -> Unit,
    onExportChatPdf: ((GeneratedPdfResult) -> Unit, () -> Unit) -> Unit,
    onClearChatClick: () -> Unit,
    onBackToHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val isBusy = uiState.status is ChatAiStatus.Loading || uiState.status is ChatAiStatus.Streaming

    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val tts = remember(context) {
        var engine: TextToSpeech? = null
        try {
            engine = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        val indiaLocale = Locale.forLanguageTag("hi-IN")
                        val result = engine?.setLanguage(indiaLocale)
                        if (result == TextToSpeech.LANG_MISSING_DATA ||
                            result == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            engine?.setLanguage(Locale.forLanguageTag("en-IN"))
                        }
                        mainHandler.post { ttsReady = true }
                    } catch (_: Exception) {
                    }
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    mainHandler.post { speakingMessageId = null }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post { speakingMessageId = null }
                }
            })
        } catch (_: Exception) {
            engine = null
        }
        engine
    }

    DisposableEffect(tts) {
        onDispose {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    fun toggleSpeak(message: ChatMessage) {
        val engine = tts
        if (engine == null || !ttsReady) {
            Toast.makeText(context, "Voice reader initializing...", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            if (speakingMessageId == message.id) {
                engine.stop()
                speakingMessageId = null
            } else {
                val cleanForSpeech = message.text
                    .replace(Regex("[#*`$>\\[\\]]"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                speakingMessageId = message.id
                engine.speak(cleanForSpeech, TextToSpeech.QUEUE_FLUSH, null, message.id)
            }
        } catch (_: Exception) {
            speakingMessageId = null
            Toast.makeText(context, "Unable to play voice right now.", Toast.LENGTH_SHORT).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImageUri(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAttachImageUri(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val uri = ImageHelper.createTempCameraUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } catch (_: Exception) {
                Toast.makeText(context, "Camera unavailable on this device.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.camera_permission_denied),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onVoiceResult(spoken)
            }
        }
    }

    fun launchCameraFlow() {
        showPhotoSourceSheet = false
        try {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                val uri = ImageHelper.createTempCameraUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Camera unavailable. Please use Gallery.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchGalleryFlow() {
        showPhotoSourceSheet = false
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Gallery picker unavailable.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Apna sawal boliye (Hindi / English)...")
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                speechLauncher.launch(intent)
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.speech_not_available),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.speech_not_available),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val screenBg = if (isDark) Color(0xFF0E1117) else Color(0xFFFDFEFF)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .padding(innerPadding)
        ) {
            // Minimal Gemini App Header
            GeminiTopBar(
                isOnline = isOnline,
                hasMessages = uiState.messages.isNotEmpty(),
                onBackClick = {
                    try { tts?.stop() } catch (_: Exception) {}
                    speakingMessageId = null
                    onBackToHomeClick()
                },
                onNewChatClick = {
                    try { tts?.stop() } catch (_: Exception) {}
                    speakingMessageId = null
                    onClearChatClick()
                },
                onExportChatPdfClick = {
                    Toast.makeText(
                        context,
                        context.getString(R.string.pdf_creating_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                    onExportChatPdf(
                        { pdf -> shareOrOpenPdf(context, pdf) },
                        {
                            Toast.makeText(
                                context,
                                context.getString(R.string.pdf_error_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            )

            // Main Conversation / Welcome Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.messages.isEmpty() && uiState.status !is ChatAiStatus.Loading) {
                    GeminiWelcomeHero(
                        studentName = studentName,
                        onSuggestionClick = onStarterPromptClick,
                        onOpenQuizClick = onOpenQuizClick,
                        onOpenImageGenClick = onOpenImageGenClick
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 800.dp)
                            .align(Alignment.Center),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        items(
                            items = uiState.messages,
                            key = { it.id }
                        ) { message ->
                            GeminiConversationTurn(
                                message = message,
                                isSpeaking = speakingMessageId == message.id,
                                canRetry = message.isError && uiState.lastFailedPrompt != null && !isBusy,
                                onToggleSpeak = { toggleSpeak(message) },
                                onCopy = { copyToClipboard(context, message.text) },
                                onShareText = { shareTextContent(context, message.text) },
                                onExportPdf = {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.pdf_creating_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onExportMessagePdf(
                                        message,
                                        { pdf -> shareOrOpenPdf(context, pdf) },
                                        {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.pdf_error_toast),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                },
                                onOpenPdf = { pdf -> openPdfViewer(context, pdf) },
                                onSharePdf = { pdf -> sharePdf(context, pdf) },
                                onShareGeneratedImage = { bmp ->
                                    coroutineScope.launch {
                                        val uri = ImageHelper.saveBitmapToShareUri(context, bmp)
                                        if (uri != null) {
                                            shareImageUri(context, uri)
                                        } else {
                                            Toast.makeText(context, "Unable to share image.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onRetry = onRetryClick
                            )
                        }

                        if (uiState.status is ChatAiStatus.Loading) {
                            item(key = "typing_indicator") {
                                GeminiThinkingIndicator(statusText = uiState.status.statusHint)
                            }
                        }
                    }
                }
            }

            // Gemini Floating Pill Composer
            GeminiFloatingComposer(
                inputText = uiState.inputText,
                pendingImage = uiState.pendingImage,
                isOnline = isOnline,
                isBusy = isBusy,
                onInputChange = onInputChange,
                onClearPendingImage = onClearPendingImage,
                onAttachPhotoClick = { showPhotoSourceSheet = true },
                onOpenQuizClick = onOpenQuizClick,
                onOpenImageGenClick = onOpenImageGenClick,
                onVoiceClick = { launchVoiceInput() },
                onSendClick = onSendClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .align(Alignment.CenterHorizontally)
                    .imePadding()
                    .navigationBarsPadding()
            )
        }
    }

    if (showPhotoSourceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoSourceSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = stringResource(R.string.photo_sheet_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { launchCameraFlow() },
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalBlueSoftContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = RoyalBluePrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.photo_sheet_camera),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = RoyalBluePrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { launchGalleryFlow() },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = RoyalBluePrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.photo_sheet_gallery),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun GeminiConversationTurn(
    message: ChatMessage,
    isSpeaking: Boolean,
    canRetry: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenPdf: (GeneratedPdfResult) -> Unit,
    onSharePdf: (GeneratedPdfResult) -> Unit,
    onShareGeneratedImage: (Bitmap) -> Unit,
    onRetry: () -> Unit
) {
    val isDark = isSystemInDarkTheme()

    if (message.isFromUser) {
        val userBubbleBg = if (isDark) Color(0xFF222938) else Color(0xFFE9EEF8)
        val userBubbleText = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 520.dp),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp),
                color = userBubbleBg
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (message.imageBitmap != null) {
                        Image(
                            bitmap = message.imageBitmap.asImageBitmap(),
                            contentDescription = "Uploaded question image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = message.text,
                        style = TextStyle(
                            fontFamily = DmSansFamily,
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                            color = userBubbleText
                        )
                    )
                }
            }
        }
        return
    }

    // Pure Gemini-Style AI Response (Open canvas, Sparkle icon + clean formatted body + bottom action icons)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            if (message.isError) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(ErrorContainerLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                GeminiSparkleIcon(
                    size = 24.dp,
                    animated = message.isStreaming,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (message.isError) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ErrorContainerLight,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = message.text,
                                style = TextStyle(
                                    fontFamily = DmSansFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 21.sp,
                                    color = ErrorRed
                                )
                            )
                            if (canRetry) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onRetry,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, ErrorRed),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.retry_button))
                                }
                            }
                        }
                    }
                } else {
                    FormattedStudyText(
                        rawText = message.text,
                        textColor = if (isDark) Color(0xFFE5E7EB) else Color(0xFF1F2937)
                    )
                }

                if (message.generatedImage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = message.generatedImage.asImageBitmap(),
                        contentDescription = "Generated educational image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(18.dp)
                            ),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onShareGeneratedImage(message.generatedImage) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, RoyalSapphire.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Image", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onExportPdf,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = AccentRose,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save PDF", style = MaterialTheme.typography.labelMedium, color = AccentRose)
                        }
                    }
                }

                if (message.pdfResult != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF1A2234) else Color(0xFFF3F6FC),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = AccentRose,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = message.pdfResult.fileName,
                                    style = TextStyle(
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenPdf(message.pdfResult) },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = stringResource(R.string.pdf_open_button),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onSharePdf(message.pdfResult) },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.pdf_share_button),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Gemini-style Subtle Action Icons Row below Answer
                AnimatedVisibility(visible = !message.isStreaming && !message.isError) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val iconTint = MaterialTheme.colorScheme.onSurfaceVariant
                        IconButton(
                            onClick = onToggleSpeak,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop speaking" else "Read aloud",
                                tint = if (isSpeaking) RoyalBluePrimary else iconTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy response",
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onExportPdf,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = "Save as PDF",
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onShareText,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share response",
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiFloatingComposer(
    inputText: String,
    pendingImage: Bitmap?,
    isOnline: Boolean,
    isBusy: Boolean,
    onInputChange: (String) -> Unit,
    onClearPendingImage: () -> Unit,
    onAttachPhotoClick: () -> Unit,
    onOpenQuizClick: () -> Unit,
    onOpenImageGenClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val composerBg = if (isDark) Color(0xFF1A202E) else Color(0xFFF1F5FC)
    val composerBorder = Brush.horizontalGradient(
        colors = listOf(
            RoyalBluePrimary.copy(alpha = 0.30f),
            RoyalViolet.copy(alpha = 0.25f)
        )
    )
    val canSend = !isBusy && (inputText.isNotBlank() || pendingImage != null)

    Column(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        AnimatedVisibility(visible = !isOnline) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = ErrorContainerLight
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.WifiOff,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Internet band hai — AI online network se chalta hai.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ErrorRed
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = composerBg,
            border = BorderStroke(1.dp, composerBorder),
            shadowElevation = if (isDark) 0.dp else 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                AnimatedVisibility(visible = pendingImage != null) {
                    pendingImage?.let { bitmap ->
                        PendingImageStrip(
                            bitmap = bitmap,
                            onRemove = onClearPendingImage
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_input_placeholder),
                            style = TextStyle(
                                fontFamily = DmSansFamily,
                                fontSize = 15.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = DmSansFamily,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (canSend) {
                                onSendClick()
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                // Gemini-style bottom action toolbar inside composer pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onAttachPhotoClick,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddAPhoto,
                                contentDescription = stringResource(R.string.chat_attach_photo_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        ComposerToolChip(
                            label = stringResource(R.string.chat_quiz_button),
                            icon = Icons.Filled.Quiz,
                            tint = RoyalViolet,
                            onClick = onOpenQuizClick,
                            testTag = "quiz_mode_button"
                        )

                        ComposerToolChip(
                            label = stringResource(R.string.chat_image_gen_button),
                            icon = Icons.Filled.AutoAwesome,
                            tint = AccentEmerald,
                            onClick = onOpenImageGenClick,
                            testTag = "image_gen_button"
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onVoiceClick,
                            enabled = !isBusy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.chat_voice_input_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        FilledIconButton(
                            onClick = onSendClick,
                            enabled = canSend,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("send_button"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = RoyalBluePrimary,
                                contentColor = Color.White,
                                disabledContainerColor = RoyalBluePrimary.copy(alpha = 0.25f),
                                disabledContentColor = Color.White.copy(alpha = 0.65f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.chat_send_content_desc),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = if (isDark) Color(0xFF252D40) else Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
private fun PendingImageStrip(
    bitmap: Bitmap,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(56.dp)) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Attached question photo",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
            Surface(
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.TopEnd)
                    .clickable(onClick = onRemove),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.7f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove photo",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = "Photo attached — sawal likhein ya Send dabayein",
            style = MaterialTheme.typography.labelMedium,
            color = RoyalBluePrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Future Vision AI", text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
    }
}

private fun shareTextContent(context: Context, text: String) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Answer"))
    } catch (_: Exception) {
        Toast.makeText(context, "Sharing unavailable.", Toast.LENGTH_SHORT).show()
    }
}

private fun openPdfViewer(context: Context, pdf: GeneratedPdfResult) {
    try {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(pdf.uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (viewIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(Intent.createChooser(viewIntent, "Open PDF"))
        } else {
            sharePdf(context, pdf)
        }
    } catch (_: Exception) {
        sharePdf(context, pdf)
    }
}

private fun sharePdf(context: Context, pdf: GeneratedPdfResult) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdf.uri)
            putExtra(Intent.EXTRA_SUBJECT, "FUTURE VISION CLASSES - Study Notes")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share or Save PDF"))
    } catch (_: Exception) {
        Toast.makeText(context, "PDF sharing unavailable.", Toast.LENGTH_SHORT).show()
    }
}

private fun shareOrOpenPdf(context: Context, pdf: GeneratedPdfResult) {
    openPdfViewer(context, pdf)
}

private fun shareImageUri(context: Context, uri: Uri) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Study Image"))
    } catch (_: Exception) {
        Toast.makeText(context, "Image sharing unavailable.", Toast.LENGTH_SHORT).show()
    }
}
