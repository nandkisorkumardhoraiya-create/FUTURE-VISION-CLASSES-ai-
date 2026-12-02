package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun GeminiSparkleIcon(
    size: Dp,
    modifier: Modifier = Modifier,
    animated: Boolean = false
) {
    val rotation = if (animated) {
        val transition = rememberInfiniteTransition(label = "gemini_sparkle")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sparkle_spin"
        )
        angle
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .size(size)
            .rotate(rotation)
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val ctrl = w * 0.14f

        val starPath = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx + ctrl, cy - ctrl, w, cy)
            quadraticTo(cx + ctrl, cy + ctrl, cx, h)
            quadraticTo(cx - ctrl, cy + ctrl, 0f, cy)
            quadraticTo(cx - ctrl, cy - ctrl, cx, 0f)
            close()
        }

        drawPath(
            path = starPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    RoyalBlueBright,
                    RoyalViolet,
                    AccentCyan,
                    AcademicGold
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
    }
}

@Composable
fun GeminiTopBar(
    isOnline: Boolean,
    hasMessages: Boolean,
    onBackClick: () -> Unit,
    onNewChatClick: () -> Unit,
    onExportChatPdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val barBg = if (isDark) Color(0xFF0E1117) else Color(0xFFFDFEFF)
    val pillBg = if (isDark) Color(0xFF1A2030) else Color(0xFFF0F4FC)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barBg,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_to_home_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.chat_back_home_button),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            // Gemini-style Center Model / Brand Pill
            Surface(
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GeminiSparkleIcon(size = 18.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.chat_title),
                        style = TextStyle(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) Color(0xFF22C55E) else Color(0xFFEF4444))
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isOnline) "Flash" else "Offline",
                        style = TextStyle(
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasMessages) {
                    IconButton(
                        onClick = onExportChatPdfClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("export_chat_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = stringResource(R.string.chat_export_chat_pdf_button),
                            tint = AccentRose,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNewChatClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddComment,
                        contentDescription = stringResource(R.string.chat_clear_button),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

private data class GeminiSuggestionItem(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val icon: ImageVector,
    val accent: Color,
    val isQuizAction: Boolean = false
)

@Composable
fun GeminiWelcomeHero(
    studentName: String,
    onSuggestionClick: (String) -> Unit,
    onOpenQuizClick: () -> Unit,
    onOpenImageGenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) Color(0xFF171C28) else Color(0xFFF3F6FC)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFDCE5F7)

    val suggestions = listOf(
        GeminiSuggestionItem(
            title = "Study & PDF",
            subtitle = "Photosynthesis samjhao & PDF bana do",
            prompt = "Photosynthesis kya hai? Simple points me samjhao aur PDF bana do",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            accent = RoyalBluePrimary
        ),
        GeminiSuggestionItem(
            title = "Maths Formula",
            subtitle = "Pythagoras Theorem step-by-step",
            prompt = "Pythagoras Theorem formula aur example step-by-step samjhao",
            icon = Icons.Filled.Calculate,
            accent = RoyalViolet
        ),
        GeminiSuggestionItem(
            title = "Create Image",
            subtitle = "Diagram ya chart AI se banwayein",
            prompt = "Draw diagram of solar system",
            icon = Icons.Filled.AutoAwesome,
            accent = AccentEmerald
        ),
        GeminiSuggestionItem(
            title = "5-MCQ Quiz",
            subtitle = "Apne subject ka fast practice test lein",
            prompt = "",
            icon = Icons.Filled.Quiz,
            accent = AcademicGold,
            isQuizAction = true
        ),
        GeminiSuggestionItem(
            title = "Dil Ki Baat",
            subtitle = "Stress, love ya low confidence par baat karein",
            prompt = "Mujhe apna confidence aur padhai me focus kaise badhana chahiye?",
            icon = Icons.Filled.FavoriteBorder,
            accent = AccentRose
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            GeminiSparkleIcon(size = 38.dp)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Hello, $studentName",
                style = TextStyle(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    brush = Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFF93C5FD),
                                Color(0xFFC4B5FD),
                                Color(0xFFFDE68A)
                            )
                        } else {
                            listOf(
                                RoyalSapphire,
                                RoyalViolet,
                                AccentCyan
                            )
                        }
                    )
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Aaj kya seekhna ya puchhna hai?",
                style = TextStyle(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 23.sp,
                    lineHeight = 30.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Science, Maths, Photo Scan, Voice, PDF notes, AI Image ya personal guidance — sab yahin puchhein.",
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(26.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                suggestions.forEach { item ->
                    Surface(
                        modifier = Modifier
                            .width(172.dp)
                            .height(142.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                when {
                                    item.isQuizAction -> onOpenQuizClick()
                                    item.title == "Create Image" -> onOpenImageGenClick()
                                    else -> onSuggestionClick(item.prompt)
                                }
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = item.title,
                                    style = TextStyle(
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.subtitle,
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(item.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GeminiThinkingIndicator(
    statusText: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "gemini_shimmer")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GeminiSparkleIcon(size = 24.dp, animated = true)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = statusText,
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.alpha(pulse)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val shimmerBrush = Brush.horizontalGradient(
            colors = listOf(
                RoyalBluePrimary.copy(alpha = 0.22f * pulse),
                RoyalViolet.copy(alpha = 0.28f * pulse),
                AccentCyan.copy(alpha = 0.16f * pulse)
            )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.48f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
    }
}
