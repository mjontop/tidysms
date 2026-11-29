package com.linearsms.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.ObsidianBorder
import com.linearsms.ui.theme.ObsidianCard
import com.linearsms.ui.theme.PureBlack
import com.linearsms.ui.theme.TextPrimary
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary

enum class DetectedLinkType {
    URL,
    NUMBER,
    EMAIL
}

data class DetectedEntity(
    val start: Int,
    val end: Int,
    val value: String,
    val type: DetectedLinkType
)

object LinkTextParser {
    // URL pattern: matches http, https, www, or standard domain formats
    private val URL_REGEX = Regex(
        """(?:https?://|www\.)[^\s<>"'{}|\\^`\[\]]+|\b[a-zA-Z0-9.-]+\.(?:com|org|net|in|io|co|gov|edu|ai|app|me|info|biz|to|ly|gl|is)(?:/[^\s<>"'{}|\\^`\[\]]*)?""",
        RegexOption.IGNORE_CASE
    )

    // Email pattern
    private val EMAIL_REGEX = Regex(
        """[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}""",
        RegexOption.IGNORE_CASE
    )

    // Number pattern: matches sequences of digits with optional + at start and space/hyphen separators
    // e.g. +91 98765 43210, 1234-5678, 12-34, 12 12, 9876543210, 1800-120-120
    private val NUMBER_REGEX = Regex(
        """(?<![\w])(\+?\d+(?:[ -]+\d+)*)(?![\w])"""
    )

    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'')

    fun parse(text: String): List<DetectedEntity> {
        if (text.isBlank()) return emptyList()

        val results = mutableListOf<DetectedEntity>()

        // 1. URLs (highest priority)
        for (match in URL_REGEX.findAll(text)) {
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in TRAILING_PUNCTUATION) {
                raw = raw.dropLast(1)
                end--
            }
            if (raw.isNotBlank()) {
                results.add(DetectedEntity(match.range.first, end, raw, DetectedLinkType.URL))
            }
        }

        // 2. Email addresses
        for (match in EMAIL_REGEX.findAll(text)) {
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in TRAILING_PUNCTUATION) {
                raw = raw.dropLast(1)
                end--
            }
            if (raw.isNotBlank()) {
                val overlaps = results.any { it.start < end && it.end > match.range.first }
                if (!overlaps) {
                    results.add(DetectedEntity(match.range.first, end, raw, DetectedLinkType.EMAIL))
                }
            }
        }

        // 3. Numbers (>= 4 digits count)
        for (match in NUMBER_REGEX.findAll(text)) {
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in TRAILING_PUNCTUATION) {
                raw = raw.dropLast(1)
                end--
            }
            val digitCount = raw.count { it.isDigit() }
            if (digitCount >= 4) {
                val overlaps = results.any { it.start < end && it.end > match.range.first }
                if (!overlaps) {
                    results.add(DetectedEntity(match.range.first, end, raw, DetectedLinkType.NUMBER))
                }
            }
        }

        return results.sortedBy { it.start }
    }
}

/**
 * Message text with clickable hyperlinks for URLs, phone/long numbers (>= 4 digits), and email addresses.
 */
@Composable
fun LinkifiedMessageBody(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    fontSize: TextUnit = 13.sp,
    lineHeight: TextUnit = 18.sp,
    linkColor: Color = Color(0xFFA5B4FC), // Luminous lavender indigo accent
    resetKey: Int = 0,
    onUrlClick: (String) -> Unit,
    onNumberClick: (String) -> Unit,
    onEmailClick: (String) -> Unit
) {
    val entities = remember(text) { LinkTextParser.parse(text) }

    if (entities.isEmpty()) {
        key(resetKey) {
            SelectionContainer {
                Text(
                    text = text,
                    color = color,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    modifier = modifier
                )
            }
        }
        return
    }

    val annotatedString = remember(text, entities, linkColor) {
        buildAnnotatedString {
            append(text)
            entities.forEach { entity ->
                addLink(
                    clickable = LinkAnnotation.Clickable(
                        tag = entity.type.name,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.SemiBold
                            )
                        ),
                        linkInteractionListener = {
                            when (entity.type) {
                                DetectedLinkType.URL -> onUrlClick(entity.value)
                                DetectedLinkType.NUMBER -> onNumberClick(entity.value)
                                DetectedLinkType.EMAIL -> onEmailClick(entity.value)
                            }
                        }
                    ),
                    start = entity.start,
                    end = entity.end
                )
            }
        }
    }

    key(resetKey) {
        SelectionContainer {
            Text(
                text = annotatedString,
                color = color,
                fontSize = fontSize,
                lineHeight = lineHeight,
                modifier = modifier
            )
        }
    }
}

/**
 * Clean dialog shown when a user clicks on a URL link in an SMS.
 * Offers "Copy URL" and "Visit URL" options.
 */
@Composable
fun UrlActionDialog(
    url: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onVisit: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, LinearAccent.copy(alpha = 0.8f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = LinearAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WEB LINK",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = url,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Copy URL Button
                    OutlinedButton(
                        onClick = onCopy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy URL",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Visit URL Button
                    Button(
                        onClick = onVisit,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LinearAccent,
                            contentColor = PureBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = PureBlack,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Visit URL",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
