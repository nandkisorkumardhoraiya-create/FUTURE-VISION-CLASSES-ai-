package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.RoyalMidnight
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.SpaceGroteskFamily

private sealed interface StudyBlock {
    data class Heading(val text: String, val level: Int) : StudyBlock
    data class Paragraph(val text: String) : StudyBlock
    data class BulletItem(val text: String) : StudyBlock
    data class NumberedItem(val number: String, val text: String) : StudyBlock
    data class CalloutNote(val text: String) : StudyBlock
    data class FormulaOrCodeBlock(val content: String, val isFormula: Boolean) : StudyBlock
}

@Composable
fun FormattedStudyText(
    rawText: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val blocks = remember(rawText) { parseStudyBlocks(rawText) }

    val bodyStyle = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 24.sp,
        color = textColor
    )
    val boldColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inlineCodeBg = if (isDark) Color(0xFF1E293B) else Color(0xFFEFF3FA)
    val inlineCodeFg = if (isDark) Color(0xFF93C5FD) else RoyalSapphire
    val accentDotColor = if (isDark) Color(0xFF8AB4F8) else RoyalBluePrimary

    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is StudyBlock.Heading -> {
                        val headingFontSize = when (block.level) {
                            1 -> 19.sp
                            2 -> 17.sp
                            else -> 15.5.sp
                        }
                        val titleColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Text(
                                text = formatInlineText(
                                    text = block.text,
                                    boldColor = titleColor,
                                    codeBackground = inlineCodeBg,
                                    codeColor = inlineCodeFg
                                ),
                                style = TextStyle(
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = headingFontSize,
                                    lineHeight = (headingFontSize.value + 7).sp,
                                    color = titleColor
                                )
                            )
                            if (block.level == 1) {
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(
                                    thickness = 0.8.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }

                    is StudyBlock.Paragraph -> {
                        Text(
                            text = formatInlineText(
                                text = block.text,
                                boldColor = boldColor,
                                codeBackground = inlineCodeBg,
                                codeColor = inlineCodeFg
                            ),
                            style = bodyStyle
                        )
                    }

                    is StudyBlock.BulletItem -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 9.dp, end = 12.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentDotColor)
                            )
                            Text(
                                text = formatInlineText(
                                    text = block.text,
                                    boldColor = boldColor,
                                    codeBackground = inlineCodeBg,
                                    codeColor = inlineCodeFg
                                ),
                                style = bodyStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is StudyBlock.NumberedItem -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${block.number}.",
                                style = TextStyle(
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    lineHeight = 24.sp,
                                    color = accentDotColor
                                ),
                                modifier = Modifier
                                    .padding(end = 10.dp)
                            )
                            Text(
                                text = formatInlineText(
                                    text = block.text,
                                    boldColor = boldColor,
                                    codeBackground = inlineCodeBg,
                                    codeColor = inlineCodeFg
                                ),
                                style = bodyStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is StudyBlock.CalloutNote -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, bottomStart = 4.dp),
                            color = if (isDark) Color(0xFF182238) else Color(0xFFF1F5FD)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .fillMaxHeight()
                                        .background(if (isDark) Color(0xFF8AB4F8) else RoyalViolet)
                                )
                                Text(
                                    text = formatInlineText(
                                        text = block.text,
                                        boldColor = boldColor,
                                        codeBackground = inlineCodeBg,
                                        codeColor = inlineCodeFg
                                    ),
                                    style = bodyStyle.copy(
                                        color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    is StudyBlock.FormulaOrCodeBlock -> {
                        val blockContent = if (block.isFormula) normalizeMathText(block.content) else block.content
                        val containerBg = if (isDark) Color(0xFF131926) else Color(0xFF0F172A)
                        val headerBg = if (isDark) Color(0xFF1C2438) else RoyalMidnight
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = containerBg,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(headerBg)
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (block.isFormula) "Formula" else "Code",
                                        style = TextStyle(
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = Color(0xFF93C5FD)
                                        )
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { copyBlockText(context, blockContent) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy",
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Copy",
                                            style = TextStyle(
                                                fontFamily = DmSansFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFFCBD5E1)
                                            )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = blockContent,
                                        style = TextStyle(
                                            fontFamily = if (block.isFormula) SpaceGroteskFamily else JetBrainsMonoFamily,
                                            fontWeight = if (block.isFormula) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 14.sp,
                                            lineHeight = 22.sp,
                                            color = Color(0xFFF8FAFC)
                                        )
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

private fun copyBlockText(context: Context, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Formula/Code", text))
        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
    }
}

private fun parseStudyBlocks(raw: String): List<StudyBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val result = mutableListOf<StudyBlock>()
    var i = 0
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            result.add(StudyBlock.Paragraph(paragraphBuffer.joinToString("\n")))
            paragraphBuffer.clear()
        }
    }

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (codeLines.isNotEmpty()) {
                result.add(StudyBlock.FormulaOrCodeBlock(codeLines.joinToString("\n"), isFormula = false))
            }
            i++
            continue
        }

        if (trimmed.startsWith("$$")) {
            flushParagraph()
            if (trimmed.endsWith("$$") && trimmed.length > 4) {
                val inner = trimmed.removePrefix("$$").removeSuffix("$$").trim()
                result.add(StudyBlock.FormulaOrCodeBlock(inner, isFormula = true))
                i++
                continue
            } else {
                val mathLines = mutableListOf<String>()
                val firstRemainder = trimmed.removePrefix("$$").trim()
                if (firstRemainder.isNotEmpty()) mathLines.add(firstRemainder)
                i++
                while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                    mathLines.add(lines[i].trim())
                    i++
                }
                if (i < lines.size) {
                    val lastRemainder = lines[i].trim().removeSuffix("$$").trim()
                    if (lastRemainder.isNotEmpty()) mathLines.add(lastRemainder)
                }
                if (mathLines.isNotEmpty()) {
                    result.add(StudyBlock.FormulaOrCodeBlock(mathLines.joinToString("\n"), isFormula = true))
                }
                i++
                continue
            }
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        if (trimmed.startsWith(">")) {
            flushParagraph()
            val noteText = trimmed.removePrefix(">").trim()
            if (noteText.isNotEmpty()) {
                result.add(StudyBlock.CalloutNote(noteText))
            }
            i++
            continue
        }

        val headingMatch = Regex("^(#{1,3})\\s+(.+)$").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            result.add(
                StudyBlock.Heading(
                    text = headingMatch.groupValues[2].trim(),
                    level = headingMatch.groupValues[1].length
                )
            )
            i++
            continue
        }

        val bulletMatch = Regex("^[-*•]\\s+(.+)$").find(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            result.add(StudyBlock.BulletItem(bulletMatch.groupValues[1].trim()))
            i++
            continue
        }

        val numberedMatch = Regex("^(\\d+)[.)]\\s+(.+)$").find(trimmed)
        if (numberedMatch != null) {
            flushParagraph()
            result.add(
                StudyBlock.NumberedItem(
                    number = numberedMatch.groupValues[1],
                    text = numberedMatch.groupValues[2].trim()
                )
            )
            i++
            continue
        }

        paragraphBuffer.add(trimmed)
        i++
    }
    flushParagraph()
    return result
}

private fun formatInlineText(
    text: String,
    boldColor: Color,
    codeBackground: Color,
    codeColor: Color
): AnnotatedString {
    val normalized = normalizeMathText(text)
    return buildAnnotatedString {
        var idx = 0
        while (idx < normalized.length) {
            if (normalized.startsWith("**", idx)) {
                val end = normalized.indexOf("**", idx + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                        append(normalized.substring(idx + 2, end))
                    }
                    idx = end + 2
                    continue
                }
            }
            if (normalized[idx] == '`') {
                val end = normalized.indexOf('`', idx + 1)
                if (end != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            background = codeBackground,
                            color = codeColor
                        )
                    ) {
                        append(" ${normalized.substring(idx + 1, end)} ")
                    }
                    idx = end + 1
                    continue
                }
            }
            if (normalized[idx] == '*') {
                val end = normalized.indexOf('*', idx + 1)
                if (end != -1 && end > idx + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(normalized.substring(idx + 1, end))
                    }
                    idx = end + 1
                    continue
                }
            }
            append(normalized[idx])
            idx++
        }
    }
}

private fun normalizeMathText(input: String): String {
    var out = input
    out = out.replace(Regex("\\$([^$\\n]+)\\$")) { match ->
        match.groupValues[1]
    }
    out = out.replace(Regex("\\\\frac\\{([^{}]+)\\}\\{([^{}]+)\\}")) { match ->
        "(${match.groupValues[1]})/(${match.groupValues[2]})"
    }
    out = out.replace(Regex("\\\\sqrt\\{([^{}]+)\\}")) { match ->
        "√(${match.groupValues[1]})"
    }
    out = out.replace(Regex("\\\\text\\{([^{}]+)\\}")) { match ->
        match.groupValues[1]
    }
    val replacements = listOf(
        "\\times" to "×",
        "\\cdot" to "·",
        "\\div" to "÷",
        "\\pm" to "±",
        "\\mp" to "∓",
        "\\leq" to "≤",
        "\\le" to "≤",
        "\\geq" to "≥",
        "\\ge" to "≥",
        "\\neq" to "≠",
        "\\ne" to "≠",
        "\\approx" to "≈",
        "\\equiv" to "≡",
        "\\rightarrow" to "→",
        "\\to" to "→",
        "\\leftarrow" to "←",
        "\\Rightarrow" to "⇒",
        "\\pi" to "π",
        "\\theta" to "θ",
        "\\alpha" to "α",
        "\\beta" to "β",
        "\\gamma" to "γ",
        "\\delta" to "δ",
        "\\Delta" to "Δ",
        "\\Sigma" to "Σ",
        "\\Omega" to "Ω",
        "\\infty" to "∞",
        "\\degree" to "°",
        "^\\circ" to "°"
    )
    for ((latex, symbol) in replacements) {
        out = out.replace(latex, symbol)
    }

    val superMap = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', 'n' to 'ⁿ'
    )
    out = out.replace(Regex("\\^\\{([0-9+\\-n]+)\\}")) { match ->
        match.groupValues[1].map { superMap[it] ?: it }.joinToString("")
    }
    out = out.replace(Regex("\\^([0-9n])(?![0-9A-Za-z])")) { match ->
        match.groupValues[1].map { superMap[it] ?: it }.joinToString("")
    }

    val subMap = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉'
    )
    out = out.replace(Regex("_\\{([0-9]+)\\}")) { match ->
        match.groupValues[1].map { subMap[it] ?: it }.joinToString("")
    }
    out = out.replace(Regex("(?<=[A-Za-z])_([0-9]+)")) { match ->
        match.groupValues[1].map { subMap[it] ?: it }.joinToString("")
    }

    return out
}
