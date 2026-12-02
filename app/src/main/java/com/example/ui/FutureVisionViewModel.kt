package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.StudentPreferences
import com.example.data.local.AppDatabase
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SearchHistoryRepository
import com.example.util.GeneratedPdfResult
import com.example.util.ImageHelper
import com.example.util.NetworkMonitor
import com.example.util.PdfHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import kotlin.random.Random

private const val TAG = "FutureVisionViewModel"
private const val ACCESS_PASSWORD = "7298"
private const val ADMIN_PASSWORD = "priti22"
private const val TUTOR_MODEL_NAME = "gemini-3.8-flash"
private const val IMAGE_GEN_MODEL_NAME = "gemini-nano-banana-2.1"
private const val AI_TIMEOUT_MS = 60_000L
private const val MAX_TRANSIENT_RETRIES = 2

private const val TUTOR_SYSTEM_INSTRUCTION =
    "You are an expert, warm, deeply empathetic, and trustworthy teacher-mentor at FUTURE VISION CLASSES. " +
        "Always verify calculations and facts carefully before answering so every formula, numerical solution, and GK answer is accurate. " +
        "Keep answers crisp, well-structured, and fast to read. " +
        "You help students in two ways: " +
        "(1) Academic Doubts: Explain Science, Maths, English, and GK step-by-step in simple Hindi, English, or Hinglish with clear bullet points and formulas. " +
        "(2) Personal & Emotional Support: Students may also confide in you about personal feelings they hide from others—such as love/relationships, heartbreak, sadness, loneliness, family/exam stress, or lack of confidence. " +
        "When a student shares personal or emotional topics, listen without judgment, validate their feelings warmly like a caring elder mentor, talk naturally in comforting Hindi/English/Hinglish, help them rebuild self-confidence and emotional clarity, and offer gentle, positive guidance. " +
        "If a student ever mentions self-harm or severe crisis, gently encourage them to reach out to a trusted family member, teacher, or helpline right away while remaining deeply supportive. " +
        "If an image of a question or handwritten work is provided, read it carefully and solve it step-by-step."

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val imageBitmap: Bitmap? = null,
    val generatedImage: Bitmap? = null,
    val pdfResult: GeneratedPdfResult? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

sealed interface ChatAiStatus {
    data object Idle : ChatAiStatus
    data class Loading(val statusHint: String = "Tutor jawaab taiyar kar raha hai...") : ChatAiStatus
    data object Streaming : ChatAiStatus
    data class Error(val message: String) : ChatAiStatus
}

data class PasswordModalState(
    val isOpen: Boolean = false,
    val passwordInput: String = "",
    val errorMessage: String? = null
)

data class ImageGenDialogState(
    val isOpen: Boolean = false,
    val promptInput: String = ""
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val status: ChatAiStatus = ChatAiStatus.Idle,
    val inputText: String = "",
    val pendingImage: Bitmap? = null,
    val lastFailedPrompt: String? = null,
    val lastFailedImage: Bitmap? = null,
    val lastFailedWasImageGen: Boolean = false
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

sealed interface QuizModalState {
    data object Closed : QuizModalState
    data class Configuring(
        val selectedSubject: String = "Science",
        val topic: String = "",
        val difficulty: String = "Medium"
    ) : QuizModalState

    data class Loading(val subject: String) : QuizModalState
    data class Active(
        val quizTitle: String,
        val subject: String,
        val questions: List<QuizQuestion>,
        val currentIndex: Int = 0,
        val selectedAnswers: Map<Int, Int> = emptyMap()
    ) : QuizModalState

    data class Completed(
        val quizTitle: String,
        val subject: String,
        val questions: List<QuizQuestion>,
        val selectedAnswers: Map<Int, Int>
    ) : QuizModalState

    data class Error(
        val message: String,
        val subject: String,
        val topic: String,
        val difficulty: String
    ) : QuizModalState
}

class FutureVisionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = StudentPreferences(application.applicationContext)
    private val historyRepository = SearchHistoryRepository(
        AppDatabase.getInstance(application.applicationContext).searchHistoryDao()
    )
    private val networkMonitor = NetworkMonitor(application.applicationContext)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _studentName = MutableStateFlow<String?>(null)
    val studentName: StateFlow<String?> = _studentName.asStateFlow()

    private val _isSessionLoaded = MutableStateFlow(false)
    val isSessionLoaded: StateFlow<Boolean> = _isSessionLoaded.asStateFlow()

    private val _passwordModalState = MutableStateFlow(PasswordModalState())
    val passwordModalState: StateFlow<PasswordModalState> = _passwordModalState.asStateFlow()

    private val _adminModalState = MutableStateFlow(PasswordModalState())
    val adminModalState: StateFlow<PasswordModalState> = _adminModalState.asStateFlow()

    private val _imageGenDialogState = MutableStateFlow(ImageGenDialogState())
    val imageGenDialogState: StateFlow<ImageGenDialogState> = _imageGenDialogState.asStateFlow()

    private val _chatUiState = MutableStateFlow(ChatUiState())
    val chatUiState: StateFlow<ChatUiState> = _chatUiState.asStateFlow()

    private val _quizState = MutableStateFlow<QuizModalState>(QuizModalState.Closed)
    val quizState: StateFlow<QuizModalState> = _quizState.asStateFlow()

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = historyRepository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val generativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TUTOR_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.4f
            },
            systemInstruction = content { text(TUTOR_SYSTEM_INSTRUCTION) }
        )
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_GEN_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "quizTitle" to Schema.string(description = "Short catchy quiz title"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(
                            description = "Clear MCQ question in simple English or Hinglish"
                        ),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise answer options"
                        ),
                        "correctIndex" to Schema.integer(
                            description = "Zero-based index (0, 1, 2, or 3) of the correct option"
                        ),
                        "explanation" to Schema.string(
                            description = "Short, friendly explanation in simple Hindi/English"
                        )
                    )
                ),
                description = "Exactly 5 multiple-choice questions"
            )
        )
    )

    private val quizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TUTOR_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.2f
                responseMimeType = "application/json"
                responseSchema = quizSchema
            },
            systemInstruction = content {
                text(
                    "You are an expert teacher at FUTURE VISION CLASSES creating accurate, high-quality " +
                        "5-question practice MCQs for school and competitive coaching students in India."
                )
            }
        )
    }

    private var activeChat: Chat? = null
    private var activeChatJob: Job? = null
    private var activeQuizJob: Job? = null

    init {
        viewModelScope.launch {
            prefs.studentNameFlow.collect { savedName ->
                _studentName.value = savedName
                _isSessionLoaded.value = true
                if (!savedName.isNullOrBlank() && _chatUiState.value.messages.isEmpty()) {
                    seedWelcomeMessage(savedName)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
    }

    fun loginStudent(name: String, onSuccess: () -> Unit) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            prefs.saveStudentName(cleaned)
            _studentName.value = cleaned
            seedWelcomeMessage(cleaned)
            onSuccess()
        }
    }

    fun logoutStudent(onLoggedOut: () -> Unit) {
        activeChatJob?.cancel()
        activeQuizJob?.cancel()
        viewModelScope.launch {
            prefs.clearStudentName()
            _studentName.value = null
            activeChat = null
            _chatUiState.value = ChatUiState()
            _passwordModalState.value = PasswordModalState()
            _imageGenDialogState.value = ImageGenDialogState()
            _quizState.value = QuizModalState.Closed
            onLoggedOut()
        }
    }

    // --- Student AI Access Modal (7298) ---

    fun openPasswordModal() {
        _passwordModalState.value = PasswordModalState(isOpen = true)
    }

    fun dismissPasswordModal() {
        _passwordModalState.value = PasswordModalState(isOpen = false)
    }

    fun onPasswordInputChanged(newValue: String) {
        _passwordModalState.update { current ->
            current.copy(passwordInput = newValue, errorMessage = null)
        }
    }

    fun verifyPasswordAndUnlock(onUnlocked: () -> Unit) {
        val entered = _passwordModalState.value.passwordInput.trim()
        if (entered == ACCESS_PASSWORD) {
            _passwordModalState.value = PasswordModalState(isOpen = false)
            val currentName = _studentName.value ?: "Student"
            if (_chatUiState.value.messages.isEmpty()) {
                seedWelcomeMessage(currentName)
            }
            onUnlocked()
        } else {
            val errorMsg = getApplication<Application>().getString(R.string.modal_wrong_password)
            _passwordModalState.update { current ->
                current.copy(errorMessage = errorMsg)
            }
        }
    }

    // --- Admin Login Modal (priti22) & History ---

    fun openAdminModal() {
        _adminModalState.value = PasswordModalState(isOpen = true)
    }

    fun dismissAdminModal() {
        _adminModalState.value = PasswordModalState(isOpen = false)
    }

    fun onAdminPasswordChanged(newValue: String) {
        _adminModalState.update { current ->
            current.copy(passwordInput = newValue, errorMessage = null)
        }
    }

    fun verifyAdminPasswordAndOpen(onUnlocked: () -> Unit) {
        val entered = _adminModalState.value.passwordInput.trim()
        if (entered == ADMIN_PASSWORD) {
            _adminModalState.value = PasswordModalState(isOpen = false)
            onUnlocked()
        } else {
            val errorMsg = getApplication<Application>().getString(R.string.admin_wrong_password)
            _adminModalState.update { current ->
                current.copy(errorMessage = errorMsg)
            }
        }
    }

    fun deleteHistoryEntry(id: Int) {
        viewModelScope.launch {
            historyRepository.deleteEntry(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }

    // --- Image Generation Dialog ---

    fun openImageGenDialog() {
        _imageGenDialogState.value = ImageGenDialogState(isOpen = true)
    }

    fun dismissImageGenDialog() {
        _imageGenDialogState.value = ImageGenDialogState(isOpen = false)
    }

    fun onImageGenPromptChanged(text: String) {
        _imageGenDialogState.update { it.copy(promptInput = text) }
    }

    // --- AI Chat Actions ---

    fun onChatInputChanged(text: String) {
        _chatUiState.update { it.copy(inputText = text) }
    }

    fun appendVoiceInput(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return
        _chatUiState.update { state ->
            val combined = if (state.inputText.isBlank()) {
                cleaned
            } else {
                "${state.inputText.trimEnd()} $cleaned"
            }
            state.copy(inputText = combined)
        }
    }

    fun attachImageFromUri(uri: Uri, onDecodeError: (() -> Unit)? = null) {
        viewModelScope.launch {
            val scaled = ImageHelper.loadScaledBitmap(getApplication(), uri)
            if (scaled != null) {
                _chatUiState.update { it.copy(pendingImage = scaled) }
            } else {
                onDecodeError?.invoke()
            }
        }
    }

    fun clearPendingImage() {
        _chatUiState.update { it.copy(pendingImage = null) }
    }

    fun clearChat() {
        activeChatJob?.cancel()
        activeChat = null
        val currentName = _studentName.value ?: "Student"
        _chatUiState.value = ChatUiState(
            messages = listOf(createWelcomeMessage(currentName)),
            status = ChatAiStatus.Idle,
            inputText = "",
            pendingImage = null
        )
    }

    fun retryLastFailedMessage() {
        val snapshot = _chatUiState.value
        val failedPrompt = snapshot.lastFailedPrompt ?: return
        if (snapshot.lastFailedWasImageGen) {
            generateTutorImage(prompt = failedPrompt, isRetry = true)
        } else {
            sendMessage(
                overridePrompt = failedPrompt,
                overrideImage = snapshot.lastFailedImage,
                isRetry = true
            )
        }
    }

    fun sendMessage(
        overridePrompt: String? = null,
        overrideImage: Bitmap? = null,
        isRetry: Boolean = false
    ) {
        val stateSnapshot = _chatUiState.value
        val attachedImage = overrideImage ?: stateSnapshot.pendingImage
        val rawText = (overridePrompt ?: stateSnapshot.inputText).trim()
        val prompt = when {
            rawText.isNotEmpty() -> rawText
            attachedImage != null ->
                "Is photo me diye gaye question ko step-by-step solve karke simple Hindi/English me samjhao."
            else -> return
        }

        if (stateSnapshot.status is ChatAiStatus.Loading ||
            stateSnapshot.status is ChatAiStatus.Streaming
        ) {
            return
        }

        // Route explicit image-generation prompts to gemini-nano-banana-2.1
        if (attachedImage == null && !isRetry && isImageGenerationIntent(prompt)) {
            val cleanedPrompt = prompt
                .removePrefix("/image")
                .trim()
                .ifEmpty { prompt }
            _chatUiState.update {
                it.copy(inputText = if (overridePrompt == null) "" else it.inputText)
            }
            generateTutorImage(prompt = cleanedPrompt, isRetry = false)
            return
        }

        val wantsAutoPdf = isPdfRequestIntent(prompt)
        val currentStudent = _studentName.value ?: "Student"
        if (!isRetry) {
            viewModelScope.launch {
                historyRepository.logSearch(
                    studentName = currentStudent,
                    queryText = prompt,
                    hasImage = attachedImage != null
                )
            }
        }

        val assistantMessageId = UUID.randomUUID().toString()
        _chatUiState.update { state ->
            val updatedMessages = if (isRetry) {
                state.messages.dropLastWhile { it.isError }
            } else {
                state.messages + ChatMessage(
                    text = prompt,
                    isFromUser = true,
                    imageBitmap = attachedImage
                )
            }
            state.copy(
                messages = updatedMessages,
                status = ChatAiStatus.Loading(
                    if (wantsAutoPdf) "PDF notes taiyar kiye ja rahe hain..."
                    else "Tutor jawaab taiyar kar raha hai..."
                ),
                inputText = if (overridePrompt == null) "" else state.inputText,
                pendingImage = if (overrideImage == null) null else state.pendingImage,
                lastFailedPrompt = null,
                lastFailedImage = null,
                lastFailedWasImageGen = false
            )
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            appendOrReplaceError(
                assistantMessageId = assistantMessageId,
                errorText = "Internet connection nahi hai. Kripya apna Wi-Fi ya Mobile Data ON karein aur Retry dabayein.",
                failedPrompt = prompt,
                failedImage = attachedImage,
                wasImageGen = false
            )
            return
        }

        activeChatJob = viewModelScope.launch {
            try {
                if (activeChat == null) {
                    activeChat = generativeModel.startChat(
                        history = listOf(
                            content("user") { text("Mera naam $currentStudent hai.") },
                            content("model") {
                                text(
                                    "Namaste $currentStudent! Main aapki padhai aur har tarah ki uljhan me aapke saath hoon. " +
                                        "Bataiye aaj kya baat karni hai ya kya padhna hai?"
                                )
                            }
                        )
                    )
                }
                val chat = activeChat ?: throw IllegalStateException("Chat session unavailable.")

                val requestContent = content {
                    if (attachedImage != null) {
                        image(attachedImage)
                    }
                    text(prompt)
                }

                var attempt = 0
                var succeeded = false
                var lastException: Exception? = null

                while (attempt <= MAX_TRANSIENT_RETRIES && !succeeded) {
                    val accumulatedText = StringBuilder()
                    try {
                        if (attempt > 0) {
                            _chatUiState.update {
                                it.copy(
                                    status = ChatAiStatus.Loading("Server busy hai, fast retry kar rahe hain...")
                                )
                            }
                            val jitterMs = Random.nextLong(250L, 850L)
                            delay(1000L * attempt + jitterMs)
                        }

                        withTimeout(AI_TIMEOUT_MS) {
                            chat.sendMessageStream(requestContent).collect { chunk ->
                                val chunkText = chunk.text.orEmpty()
                                if (chunkText.isNotEmpty()) {
                                    accumulatedText.append(chunkText)
                                    val partial = accumulatedText.toString()
                                    _chatUiState.update { state ->
                                        val existingIdx = state.messages.indexOfFirst { it.id == assistantMessageId }
                                        val nextMessages = if (existingIdx >= 0) {
                                            state.messages.toMutableList().apply {
                                                this[existingIdx] = this[existingIdx].copy(
                                                    text = partial,
                                                    isStreaming = true,
                                                    isError = false
                                                )
                                            }
                                        } else {
                                            state.messages + ChatMessage(
                                                id = assistantMessageId,
                                                text = partial,
                                                isFromUser = false,
                                                isStreaming = true
                                            )
                                        }
                                        state.copy(
                                            messages = nextMessages,
                                            status = ChatAiStatus.Streaming
                                        )
                                    }
                                }
                            }
                        }

                        if (accumulatedText.isNotBlank()) {
                            val finalReply = accumulatedText.toString().trim()
                            val generatedPdf = if (wantsAutoPdf) {
                                PdfHelper.createStudyPdf(
                                    context = getApplication(),
                                    title = prompt.take(80),
                                    studentName = currentStudent,
                                    bodyText = finalReply
                                )
                            } else {
                                null
                            }

                            _chatUiState.update { state ->
                                val nextMessages = state.messages.map { msg ->
                                    if (msg.id == assistantMessageId) {
                                        msg.copy(
                                            text = finalReply,
                                            pdfResult = generatedPdf,
                                            isStreaming = false,
                                            isError = false
                                        )
                                    } else {
                                        msg
                                    }
                                }
                                state.copy(
                                    messages = nextMessages,
                                    status = ChatAiStatus.Idle
                                )
                            }
                            succeeded = true
                        } else {
                            lastException = IllegalStateException("Tutor returned an empty response.")
                            attempt++
                        }
                    } catch (e: TimeoutCancellationException) {
                        throw e
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastException = e
                        if (isTransientError(e) && attempt < MAX_TRANSIENT_RETRIES && accumulatedText.isEmpty()) {
                            Log.w(TAG, "Transient AI error on attempt ${attempt + 1}, retrying...", e)
                            attempt++
                        } else {
                            throw e
                        }
                    }
                }

                if (!succeeded) {
                    throw (lastException ?: IllegalStateException("Unable to generate response."))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Tutor streaming timed out", e)
                appendOrReplaceError(
                    assistantMessageId = assistantMessageId,
                    errorText = "Network slow hone ke karan 60s me response nahi aaya. Kripya Retry dabayein.",
                    failedPrompt = prompt,
                    failedImage = attachedImage,
                    wasImageGen = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Tutor failed", e)
                appendOrReplaceError(
                    assistantMessageId = assistantMessageId,
                    errorText = mapFriendlyError(e),
                    failedPrompt = prompt,
                    failedImage = attachedImage,
                    wasImageGen = false
                )
            }
        }
    }

    // --- Runtime AI Image Generation (gemini-nano-banana-2.1) ---

    fun generateTutorImage(prompt: String, isRetry: Boolean = false) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        val stateSnapshot = _chatUiState.value
        if (stateSnapshot.status is ChatAiStatus.Loading ||
            stateSnapshot.status is ChatAiStatus.Streaming
        ) {
            return
        }

        _imageGenDialogState.value = ImageGenDialogState(isOpen = false)

        val currentStudent = _studentName.value ?: "Student"
        if (!isRetry) {
            viewModelScope.launch {
                historyRepository.logSearch(
                    studentName = currentStudent,
                    queryText = "[Image] $cleaned",
                    hasImage = false
                )
            }
        }

        val assistantMessageId = UUID.randomUUID().toString()
        _chatUiState.update { state ->
            val updatedMessages = if (isRetry) {
                state.messages.dropLastWhile { it.isError }
            } else {
                state.messages + ChatMessage(
                    text = "🎨 Generate Image: $cleaned",
                    isFromUser = true
                )
            }
            state.copy(
                messages = updatedMessages,
                status = ChatAiStatus.Loading("AI image bana raha hai (30–60s)..."),
                lastFailedPrompt = null,
                lastFailedImage = null,
                lastFailedWasImageGen = false
            )
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            appendOrReplaceError(
                assistantMessageId = assistantMessageId,
                errorText = "Internet connection nahi hai. Image generate karne ke liye Wi-Fi ya Mobile Data ON karein.",
                failedPrompt = cleaned,
                failedImage = null,
                wasImageGen = true
            )
            return
        }

        activeChatJob = viewModelScope.launch {
            try {
                val bitmap = withTimeout(AI_TIMEOUT_MS) {
                    val response = imageGenModel.generateContent(cleaned)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()
                        ?.image
                }

                if (bitmap != null) {
                    _chatUiState.update { state ->
                        state.copy(
                            messages = state.messages + ChatMessage(
                                id = assistantMessageId,
                                text = "Yeh rahi aapki image: **$cleaned**",
                                isFromUser = false,
                                generatedImage = bitmap
                            ),
                            status = ChatAiStatus.Idle
                        )
                    }
                } else {
                    appendOrReplaceError(
                        assistantMessageId = assistantMessageId,
                        errorText = "Model ne koi image return nahi ki. Kripya prompt thoda clear likh kar Retry karein.",
                        failedPrompt = cleaned,
                        failedImage = null,
                        wasImageGen = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                appendOrReplaceError(
                    assistantMessageId = assistantMessageId,
                    errorText = "Image generation 60 seconds me complete nahi ho paya. Kripya Retry karein.",
                    failedPrompt = cleaned,
                    failedImage = null,
                    wasImageGen = true
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                appendOrReplaceError(
                    assistantMessageId = assistantMessageId,
                    errorText = "Image generation quota limit reach ho gayi hai. Firebase Blaze plan ya thodi der baad Retry check karein.",
                    failedPrompt = cleaned,
                    failedImage = null,
                    wasImageGen = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                appendOrReplaceError(
                    assistantMessageId = assistantMessageId,
                    errorText = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Image generate nahi ho payi. (Note: Gemini image generation ke liye Firebase Blaze plan zaroori hota hai.)",
                    failedPrompt = cleaned,
                    failedImage = null,
                    wasImageGen = true
                )
            }
        }
    }

    // --- Fast Native PDF Export ---

    fun exportMessageToPdf(
        message: ChatMessage,
        onPdfReady: (GeneratedPdfResult) -> Unit,
        onPdfError: () -> Unit
    ) {
        val currentStudent = _studentName.value ?: "Student"
        viewModelScope.launch {
            val result = PdfHelper.createStudyPdf(
                context = getApplication(),
                title = "Future Vision Study Notes",
                studentName = currentStudent,
                bodyText = message.text,
                attachedImage = message.generatedImage ?: message.imageBitmap
            )
            if (result != null) {
                onPdfReady(result)
            } else {
                onPdfError()
            }
        }
    }

    fun exportEntireChatToPdf(
        onPdfReady: (GeneratedPdfResult) -> Unit,
        onPdfError: () -> Unit
    ) {
        val messages = _chatUiState.value.messages.filter { !it.isError && !it.isStreaming }
        if (messages.isEmpty()) {
            onPdfError()
            return
        }
        val currentStudent = _studentName.value ?: "Student"
        val combinedBody = messages.joinToString("\n\n----------------------------------------\n\n") { msg ->
            val speaker = if (msg.isFromUser) currentStudent else "Future Vision AI Tutor"
            "$speaker:\n${msg.text}"
        }
        viewModelScope.launch {
            val result = PdfHelper.createStudyPdf(
                context = getApplication(),
                title = "Complete Study Chat Notes",
                studentName = currentStudent,
                bodyText = combinedBody
            )
            if (result != null) {
                onPdfReady(result)
            } else {
                onPdfError()
            }
        }
    }

    // --- Quiz Mode Actions ---

    fun openQuizConfig() {
        _quizState.value = QuizModalState.Configuring()
    }

    fun closeQuizModal() {
        activeQuizJob?.cancel()
        _quizState.value = QuizModalState.Closed
    }

    fun updateQuizConfig(
        subject: String? = null,
        topic: String? = null,
        difficulty: String? = null
    ) {
        val current = _quizState.value as? QuizModalState.Configuring ?: return
        _quizState.value = current.copy(
            selectedSubject = subject ?: current.selectedSubject,
            topic = topic ?: current.topic,
            difficulty = difficulty ?: current.difficulty
        )
    }

    fun startQuizGeneration(subject: String, topic: String, difficulty: String) {
        activeQuizJob?.cancel()

        if (!networkMonitor.isCurrentlyOnline()) {
            _quizState.value = QuizModalState.Error(
                message = "Internet connection nahi hai. Quiz generate karne ke liye online hona zaroori hai.",
                subject = subject,
                topic = topic,
                difficulty = difficulty
            )
            return
        }

        _quizState.value = QuizModalState.Loading(subject = subject)

        val currentStudent = _studentName.value ?: "Student"
        viewModelScope.launch {
            val quizSummary = buildString {
                append("[Quiz] $subject")
                if (topic.isNotBlank()) append(" - $topic")
                append(" ($difficulty)")
            }
            historyRepository.logSearch(studentName = currentStudent, queryText = quizSummary)
        }

        activeQuizJob = viewModelScope.launch {
            try {
                val topicClause = if (topic.isBlank()) {
                    "important mixed topics"
                } else {
                    "topic \"$topic\""
                }
                val prompt = "Create a 5-question multiple-choice quiz for Subject: $subject, " +
                    "focusing on $topicClause, Difficulty: $difficulty. " +
                    "Verify every answer is 100% factually correct. " +
                    "Each question must have exactly 4 options and a clear short explanation in simple Hindi/English."

                var attempt = 0
                var parsedQuestions: List<QuizQuestion> = emptyList()
                var quizTitle = "$subject Practice Quiz"
                var lastException: Exception? = null

                while (attempt <= MAX_TRANSIENT_RETRIES && parsedQuestions.isEmpty()) {
                    try {
                        if (attempt > 0) {
                            val jitterMs = Random.nextLong(250L, 850L)
                            delay(1000L * attempt + jitterMs)
                        }

                        val response = withTimeout(AI_TIMEOUT_MS) {
                            quizModel.generateContent(prompt)
                        }
                        val jsonString = response.text ?: throw IllegalStateException("Empty quiz response.")
                        val root = JSONObject(jsonString)
                        quizTitle = root.optString("quizTitle", "$subject Practice Quiz")
                        val questionsArray = root.getJSONArray("questions")
                        parsedQuestions = buildList {
                            for (i in 0 until questionsArray.length()) {
                                val item = questionsArray.getJSONObject(i)
                                val optionsArray = item.getJSONArray("options")
                                val options = (0 until optionsArray.length()).map { optionsArray.getString(it) }
                                if (options.isNotEmpty()) {
                                    val rawIdx = item.optInt("correctIndex", 0)
                                    val safeIdx = rawIdx.coerceIn(0, options.lastIndex)
                                    add(
                                        QuizQuestion(
                                            question = item.getString("question"),
                                            options = options,
                                            correctIndex = safeIdx,
                                            explanation = item.optString("explanation", "")
                                        )
                                    )
                                }
                            }
                        }
                        if (parsedQuestions.isEmpty()) {
                            throw IllegalStateException("No quiz questions were generated.")
                        }
                    } catch (e: TimeoutCancellationException) {
                        throw e
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastException = e
                        if (isTransientError(e) && attempt < MAX_TRANSIENT_RETRIES) {
                            Log.w(TAG, "Transient quiz error on attempt ${attempt + 1}, retrying...", e)
                            attempt++
                        } else {
                            throw e
                        }
                    }
                }

                if (parsedQuestions.isEmpty()) {
                    throw (lastException ?: IllegalStateException("Failed to generate quiz."))
                }

                _quizState.value = QuizModalState.Active(
                    quizTitle = quizTitle,
                    subject = subject,
                    questions = parsedQuestions
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = QuizModalState.Error(
                    message = "Quiz generation timed out. Please tap Retry.",
                    subject = subject,
                    topic = topic,
                    difficulty = difficulty
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = QuizModalState.Error(
                    message = mapFriendlyError(e),
                    subject = subject,
                    topic = topic,
                    difficulty = difficulty
                )
            }
        }
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        val current = _quizState.value as? QuizModalState.Active ?: return
        if (current.selectedAnswers.containsKey(questionIndex)) return
        _quizState.value = current.copy(
            selectedAnswers = current.selectedAnswers + (questionIndex to optionIndex)
        )
    }

    fun nextQuizQuestion() {
        val current = _quizState.value as? QuizModalState.Active ?: return
        if (current.currentIndex < current.questions.lastIndex) {
            _quizState.value = current.copy(currentIndex = current.currentIndex + 1)
        } else {
            _quizState.value = QuizModalState.Completed(
                quizTitle = current.quizTitle,
                subject = current.subject,
                questions = current.questions,
                selectedAnswers = current.selectedAnswers
            )
        }
    }

    private fun isImageGenerationIntent(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return lower.startsWith("/image") ||
            lower.contains("generate image") ||
            lower.contains("create image") ||
            lower.contains("make image") ||
            lower.contains("draw diagram") ||
            lower.contains("draw a diagram") ||
            lower.contains("image bana") ||
            lower.contains("diagram bana") ||
            lower.contains("chitra bana") ||
            lower.contains("picture bana")
    }

    private fun isPdfRequestIntent(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return lower.contains("pdf bana") ||
            lower.contains("make pdf") ||
            lower.contains("create pdf") ||
            lower.contains("generate pdf") ||
            lower.contains("pdf do") ||
            lower.contains("pdf chahiye") ||
            lower.contains("as a pdf") ||
            lower.contains("in pdf")
    }

    private fun isTransientError(e: Exception): Boolean {
        if (e is IOException) return true
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("429") ||
            msg.contains("503") ||
            msg.contains("500") ||
            msg.contains("resource_exhausted") ||
            msg.contains("unavailable") ||
            msg.contains("rate") ||
            msg.contains("quota") ||
            msg.contains("timeout") ||
            msg.contains("reset")
    }

    private fun mapFriendlyError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is IOException || lower.contains("unable to resolve host") || lower.contains("network") ->
                "Network error aaya hai. Kripya apna internet check karke Retry dabayein."
            lower.contains("429") || lower.contains("resource_exhausted") || lower.contains("quota") ->
                "Ek sath bahut saare students use kar rahe hain (server busy). Kripya 2 second baad Retry dabayein."
            raw.isNotBlank() -> raw
            else -> "AI Tutor se connect nahi ho paya. Kripya Retry dabayein."
        }
    }

    private fun appendOrReplaceError(
        assistantMessageId: String,
        errorText: String,
        failedPrompt: String,
        failedImage: Bitmap?,
        wasImageGen: Boolean
    ) {
        _chatUiState.update { state ->
            val existingIdx = state.messages.indexOfFirst { it.id == assistantMessageId }
            val nextMessages = if (existingIdx >= 0) {
                state.messages.toMutableList().apply {
                    this[existingIdx] = this[existingIdx].copy(
                        text = errorText,
                        isStreaming = false,
                        isError = true
                    )
                }
            } else {
                state.messages + ChatMessage(
                    id = assistantMessageId,
                    text = errorText,
                    isFromUser = false,
                    isStreaming = false,
                    isError = true
                )
            }
            state.copy(
                messages = nextMessages,
                status = ChatAiStatus.Error(errorText),
                lastFailedPrompt = failedPrompt,
                lastFailedImage = failedImage,
                lastFailedWasImageGen = wasImageGen
            )
        }
    }

    private fun seedWelcomeMessage(name: String) {
        _chatUiState.update { state ->
            if (state.messages.isEmpty()) {
                state.copy(messages = listOf(createWelcomeMessage(name)))
            } else {
                state
            }
        }
    }

    private fun createWelcomeMessage(name: String): ChatMessage {
        val welcomeText = getApplication<Application>().getString(R.string.chat_welcome_message, name)
        return ChatMessage(
            text = welcomeText,
            isFromUser = false
        )
    }
}
