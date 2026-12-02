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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.ChatAiStatus
import com.example.ui.ChatMessage
import com.example.ui.ChatUiState
import com.example.ui.components.FormattedStudyText
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.RoyalBlueSoftContainer
import com.example.util.GeneratedPdfResult
import com.example.util.ImageHelper
import kotlinx.coroutines.launch
import java.util.Locale

private val StarterPrompts = listOf(
    "Photosynthesis kya hai? PDF bana do",
    "Pythagoras Theorem formula",
    "Confidence kaise badhayein?",
    "Draw diagram of solar system"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiTutorChatScreen(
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Chat Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = RoyalBluePrimary,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(RoyalBlueDark, RoyalBluePrimary)
                            )
                        )
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Row 1: Back to Home & Clear Chat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                            .align(Alignment.CenterHorizontally),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                try { tts?.stop() } catch (_: Exception) {}
                                speakingMessageId = null
                                onBackToHomeClick()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("back_to_home_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.12f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.chat_back_home_button),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                try { tts?.stop() } catch (_: Exception) {}
                                speakingMessageId = null
                                onClearChatClick()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_chat_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.12f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.chat_clear_button),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 2: Tutor Identity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.5.dp, AcademicGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = stringResource(R.string.cd_ai_brain_icon),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chat_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isOnline) Color(0xFF4ADE80) else Color(0xFFFCA5A5)
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isOnline) {
                                        "Online • ${stringResource(R.string.chat_subtitle)}"
                                    } else {
                                        "Offline • Check Internet"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 3: Quick Student Tools (Quiz Mode, Image Gen, Chat PDF)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                            .align(Alignment.CenterHorizontally)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderToolPill(
                            label = stringResource(R.string.chat_quiz_button),
                            icon = Icons.Filled.Quiz,
                            containerColor = AcademicGold,
                            contentColor = Color(0xFF1E293B),
                            onClick = onOpenQuizClick,
                            testTag = "quiz_mode_button"
                        )
                        HeaderToolPill(
                            label = stringResource(R.string.chat_image_gen_button),
                            icon = Icons.Filled.AutoAwesome,
                            containerColor = Color.White,
                            contentColor = RoyalBluePrimary,
                            onClick = onOpenImageGenClick,
                            testTag = "image_gen_button"
                        )
                        HeaderToolPill(
                            label = stringResource(R.string.chat_export_chat_pdf_button),
                            icon = Icons.Filled.PictureAsPdf,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            onClick = {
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
                            },
                            testTag = "export_chat_pdf_button"
                        )
                    }
                }
            }

            // Messages Area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.messages,
                    key = { it.id }
                ) { message ->
                    ChatMessageBubble(
                        message = message,
                        isSpeaking = speakingMessageId == message.id,
                        canRetry = message.isError && uiState.lastFailedPrompt != null && !isBusy,
                        onToggleSpeak = { toggleSpeak(message) },
                        onCopy = { copyToClipboard(context, message.text) },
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

                if (uiState.messages.size <= 1 && !isBusy) {
                    item(key = "starter_prompts") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Try asking:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StarterPrompts.forEach { suggestion ->
                                    AssistChip(
                                        onClick = { onStarterPromptClick(suggestion) },
                                        label = {
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            labelColor = RoyalBluePrimary
                                        ),
                                        border = BorderStroke(1.dp, OutlineSubtle)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.status is ChatAiStatus.Loading) {
                    item(key = "typing_indicator") {
                        TypingIndicatorBubble(statusText = uiState.status.statusHint)
                    }
                }
            }

            // Bottom Input Area
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                ) {
                    AnimatedVisibility(visible = !isOnline) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ErrorContainerLight
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                    text = "Internet band hai — AI Tutor online network se chalta hai.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ErrorRed
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = uiState.pendingImage != null) {
                        uiState.pendingImage?.let { bitmap ->
                            PendingImageStrip(
                                bitmap = bitmap,
                                onRemove = onClearPendingImage
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        IconButton(
                            onClick = { showPhotoSourceSheet = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddAPhoto,
                                contentDescription = stringResource(R.string.chat_attach_photo_cd),
                                tint = RoyalBluePrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        OutlinedTextField(
                            value = uiState.inputText,
                            onValueChange = onInputChange,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.chat_input_placeholder),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { launchVoiceInput() },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_input_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = stringResource(R.string.chat_voice_input_cd),
                                        tint = RoyalBluePrimary
                                    )
                                }
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (!isBusy &&
                                        (uiState.inputText.isNotBlank() || uiState.pendingImage != null)
                                    ) {
                                        onSendClick()
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalBluePrimary,
                                unfocusedBorderColor = OutlineSubtle,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        val canSend = !isBusy &&
                            (uiState.inputText.isNotBlank() || uiState.pendingImage != null)
                        FilledIconButton(
                            onClick = onSendClick,
                            enabled = canSend,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("send_button"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = RoyalBluePrimary,
                                contentColor = Color.White,
                                disabledContainerColor = RoyalBluePrimary.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.7f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.chat_send_content_desc),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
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
private fun HeaderToolPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = contentColor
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
            .padding(start = 14.dp, end = 14.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(64.dp)) {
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
                    .size(24.dp)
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
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = "Question photo attached. Sawal likhein ya seedha Send dabayein!",
            style = MaterialTheme.typography.labelMedium,
            color = RoyalBluePrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    canRetry: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenPdf: (GeneratedPdfResult) -> Unit,
    onSharePdf: (GeneratedPdfResult) -> Unit,
    onShareGeneratedImage: (Bitmap) -> Unit,
    onRetry: () -> Unit
) {
    val isUser = message.isFromUser
    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 580.dp),
            shape = bubbleShape,
            color = when {
                isUser -> RoyalBluePrimary
                message.isError -> ErrorContainerLight
                else -> MaterialTheme.colorScheme.surface
            },
            border = when {
                isUser -> null
                message.isError -> BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f))
                else -> BorderStroke(1.dp, OutlineSubtle)
            },
            shadowElevation = if (isUser) 2.dp else 1.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (!isUser) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (message.isError) {
                                    Icons.Filled.ErrorOutline
                                } else {
                                    Icons.Filled.Psychology
                                },
                                contentDescription = null,
                                tint = if (message.isError) ErrorRed else RoyalBluePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (message.isError) "Notice" else "Future Vision AI Tutor",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (message.isError) ErrorRed else RoyalBluePrimary
                            )
                        }

                        AnimatedVisibility(visible = !message.isStreaming && !message.isError) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onExportPdf,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = "Save as PDF",
                                        tint = RoyalBluePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                IconButton(
                                    onClick = onToggleSpeak,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) {
                                            Icons.Filled.StopCircle
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = if (isSpeaking) "Stop speaking" else "Read aloud",
                                        tint = if (isSpeaking) RoyalBluePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                IconButton(
                                    onClick = onCopy,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy response",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isUser && message.imageBitmap != null) {
                    Image(
                        bitmap = message.imageBitmap.asImageBitmap(),
                        contentDescription = "Uploaded question image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
                        )
                    )
                } else {
                    FormattedStudyText(
                        rawText = message.text,
                        textColor = if (message.isError) ErrorRed else MaterialTheme.colorScheme.onSurface
                    )

                    if (message.generatedImage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Image(
                            bitmap = message.generatedImage.asImageBitmap(),
                            contentDescription = "Generated educational image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onShareGeneratedImage(message.generatedImage) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RoyalBluePrimary)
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
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RoyalBluePrimary)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save PDF", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (message.pdfResult != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalBlueSoftContainer,
                            border = BorderStroke(1.dp, OutlineSubtle)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        tint = RoyalBluePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = message.pdfResult.fileName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoyalBluePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenPdf(message.pdfResult) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, RoyalBluePrimary)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.pdf_open_button),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onSharePdf(message.pdfResult) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, RoyalBluePrimary)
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

                    if (canRetry) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ErrorRed),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = ErrorRed
                            )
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
        }
    }
}

@Composable
private fun TypingIndicatorBubble(statusText: String) {
    val transition = rememberInfiniteTransition(label = "typing")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            color = RoyalBlueSoftContainer,
            border = BorderStroke(1.dp, OutlineSubtle)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .alpha(alpha),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = RoyalBluePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalBluePrimary
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Future Vision AI Tutor", text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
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
