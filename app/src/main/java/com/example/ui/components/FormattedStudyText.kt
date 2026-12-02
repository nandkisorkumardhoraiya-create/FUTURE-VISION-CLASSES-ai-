package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.RoyalBlueSoftContainer

private sealed interface StudyBlock {
    data class Heading(val text: String, val level: Int) : StudyBlock
    data class Paragraph(val text: String) : StudyBlock
    data class BulletItem(val text: String) : StudyBlock
    data class NumberedItem(val number: String, val text: String) : StudyBlock
    data class FormulaOrCodeBlock(val content: String, val isFormula: Boolean) : StudyBlock
}

@Composable
fun FormattedStudyText(
    rawText: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val blocks = remember(rawText) { parseStudyBlocks(rawText) }
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        color = textColor,
        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
    )

    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is StudyBlock.Heading -> {
                        val headingStyle = when (block.level) {
                            1 -> MaterialTheme.typography.titleLarge
                            2 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.titleSmall
                        }
                        Text(
                            text = formatInlineText(
                                text = block.text,
                                codeBackground = RoyalBlueSoftContainer,
                                codeColor = RoyalBluePrimary
                            ),
                            style = headingStyle.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (textColor == Color.White) Color.White else RoyalBluePrimary
                            )
                        )
                    }

                    is StudyBlock.Paragraph -> {
                        Text(
                            text = formatInlineText(
                                text = block.text,
                                codeBackground = RoyalBlueSoftContainer,
                                codeColor = RoyalBluePrimary
                            ),
                            style = bodyStyle
                        )
                    }

                    is StudyBlock.BulletItem -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                style = bodyStyle.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (textColor == Color.White) Color.White else RoyalBluePrimary
                                ),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = formatInlineText(
                                    text = block.text,
                                    codeBackground = RoyalBlueSoftContainer,
                                    codeColor = RoyalBluePrimary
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
                                style = bodyStyle.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (textColor == Color.White) Color.White else RoyalBluePrimary
                                ),
                                modifier = Modifier.width(26.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = formatInlineText(
                                    text = block.text,
                                    codeBackground = RoyalBlueSoftContainer,
                                    codeColor = RoyalBluePrimary
                                ),
                                style = bodyStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is StudyBlock.FormulaOrCodeBlock -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalBlueSoftContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, OutlineSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (block.isFormula) normalizeMathText(block.content) else block.content,
                                    style = TextStyle(
                                        fontFamily = if (block.isFormula) MaterialTheme.typography.bodyLarge.fontFamily else FontFamily.Monospace,
                                        fontWeight = if (block.isFormula) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                                        color = RoyalBluePrimary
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

        // Fenced code blocks ```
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

        // Display math blocks $$...$$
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

        // Headings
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

        // Bullet items
        val bulletMatch = Regex("^[-*•]\\s+(.+)$").find(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            result.add(StudyBlock.BulletItem(bulletMatch.groupValues[1].trim()))
            i++
            continue
        }

        // Numbered items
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
    codeBackground: Color,
    codeColor: Color
): AnnotatedString {
    val normalized = normalizeMathText(text)
    return buildAnnotatedString {
        var idx = 0
        while (idx < normalized.length) {
            // Bold **...**
            if (normalized.startsWith("**", idx)) {
                val end = normalized.indexOf("**", idx + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(normalized.substring(idx + 2, end))
                    }
                    idx = end + 2
                    continue
                }
            }
            // Inline code `...`
            if (normalized[idx] == '`') {
                val end = normalized.indexOf('`', idx + 1)
                if (end != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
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
            // Italic *...*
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
    // Unwrap inline $...$ LaTeX delimiters cleanly
    out = out.replace(Regex("\\$([^$\\n]+)\\$")) { match ->
        match.groupValues[1]
    }
    // Common LaTeX fractions and roots
    out = out.replace(Regex("\\\\frac\\{([^{}]+)\\}\\{([^{}]+)\\}")) { match ->
        "(${match.groupValues[1]})/(${match.groupValues[2]})"
    }
    out = out.replace(Regex("\\\\sqrt\\{([^{}]+)\\}")) { match ->
        "√(${match.groupValues[1]})"
    }
    out = out.replace(Regex("\\\\text\\{([^{}]+)\\}")) { match ->
        match.groupValues[1]
    }
    // Common symbols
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

    // Superscripts like x^2 or x^{2}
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

    // Subscripts like H_2O or x_{1}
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
