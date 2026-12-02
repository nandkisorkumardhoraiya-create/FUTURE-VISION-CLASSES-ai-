package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.FutureVisionViewModel
import com.example.ui.components.AdminPasswordDialog
import com.example.ui.components.ImageGenDialog
import com.example.ui.components.PasswordVerificationDialog
import com.example.ui.components.QuizModalDialog
import com.example.ui.screens.AdminHistoryScreen
import com.example.ui.screens.AiTutorChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.FutureVisionTheme

private const val ROUTE_LOGIN = "login"
private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_AI_CHAT = "ai_chat"
private const val ROUTE_ADMIN_HISTORY = "admin_history"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            FutureVisionTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FutureVisionApp()
                }
            }
        }
    }
}

@Composable
fun FutureVisionApp(
    viewModel: FutureVisionViewModel = viewModel()
) {
    val isSessionLoaded by viewModel.isSessionLoaded.collectAsStateWithLifecycle()
    val studentName by viewModel.studentName.collectAsStateWithLifecycle()
    val passwordModalState by viewModel.passwordModalState.collectAsStateWithLifecycle()
    val adminModalState by viewModel.adminModalState.collectAsStateWithLifecycle()
    val imageGenDialogState by viewModel.imageGenDialogState.collectAsStateWithLifecycle()
    val chatUiState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    if (!isSessionLoaded) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = if (!studentName.isNullOrBlank()) ROUTE_DASHBOARD else ROUTE_LOGIN

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(ROUTE_LOGIN) {
            LoginScreen(
                onLoginSubmit = { name ->
                    viewModel.loginStudent(name) {
                        navController.navigate(ROUTE_DASHBOARD) {
                            popUpTo(ROUTE_LOGIN) { inclusive = true }
                        }
                    }
                },
                onAdminLoginClick = { viewModel.openAdminModal() }
            )
        }

        composable(ROUTE_DASHBOARD) {
            val activeName = studentName ?: "Student"
            DashboardScreen(
                studentName = activeName,
                onAiSystemClick = { viewModel.openPasswordModal() },
                onLogoutClick = {
                    viewModel.logoutStudent {
                        navController.navigate(ROUTE_LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onAdminLoginClick = { viewModel.openAdminModal() }
            )

            if (passwordModalState.isOpen) {
                PasswordVerificationDialog(
                    passwordInput = passwordModalState.passwordInput,
                    errorMessage = passwordModalState.errorMessage,
                    onPasswordChange = viewModel::onPasswordInputChanged,
                    onUnlockClick = {
                        viewModel.verifyPasswordAndUnlock {
                            navController.navigate(ROUTE_AI_CHAT)
                        }
                    },
                    onDismiss = viewModel::dismissPasswordModal
                )
            }
        }

        composable(ROUTE_AI_CHAT) {
            AiTutorChatScreen(
                studentName = studentName ?: "Student",
                uiState = chatUiState,
                isOnline = isOnline,
                onInputChange = viewModel::onChatInputChanged,
                onSendClick = { viewModel.sendMessage() },
                onRetryClick = viewModel::retryLastFailedMessage,
                onStarterPromptClick = { prompt -> viewModel.sendMessage(overridePrompt = prompt) },
                onAttachImageUri = { uri ->
                    viewModel.attachImageFromUri(uri) {
                        android.widget.Toast.makeText(
                            context,
                            "Photo load nahi ho payi. Kripya doosri photo chunein.",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onClearPendingImage = viewModel::clearPendingImage,
                onVoiceResult = viewModel::appendVoiceInput,
                onOpenQuizClick = viewModel::openQuizConfig,
                onOpenImageGenClick = viewModel::openImageGenDialog,
                onExportMessagePdf = viewModel::exportMessageToPdf,
                onExportChatPdf = viewModel::exportEntireChatToPdf,
                onClearChatClick = viewModel::clearChat,
                onBackToHomeClick = {
                    navController.popBackStack()
                }
            )

            QuizModalDialog(
                state = quizState,
                onUpdateConfig = viewModel::updateQuizConfig,
                onStartQuiz = viewModel::startQuizGeneration,
                onSelectOption = viewModel::selectQuizOption,
                onNextQuestion = viewModel::nextQuizQuestion,
                onOpenNewQuiz = viewModel::openQuizConfig,
                onDismiss = viewModel::closeQuizModal
            )

            ImageGenDialog(
                state = imageGenDialogState,
                onPromptChange = viewModel::onImageGenPromptChanged,
                onGenerateClick = { prompt -> viewModel.generateTutorImage(prompt) },
                onDismiss = viewModel::dismissImageGenDialog
            )
        }

        composable(ROUTE_ADMIN_HISTORY) {
            AdminHistoryScreen(
                historyEntries = searchHistory,
                onDeleteEntry = viewModel::deleteHistoryEntry,
                onClearAll = viewModel::clearAllHistory,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }

    if (adminModalState.isOpen) {
        AdminPasswordDialog(
            passwordInput = adminModalState.passwordInput,
            errorMessage = adminModalState.errorMessage,
            onPasswordChange = viewModel::onAdminPasswordChanged,
            onUnlockClick = {
                viewModel.verifyAdminPasswordAndOpen {
                    navController.navigate(ROUTE_ADMIN_HISTORY)
                }
            },
            onDismiss = viewModel::dismissAdminModal
        )
    }
}
