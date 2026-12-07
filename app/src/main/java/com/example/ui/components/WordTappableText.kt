package com.example.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay

/**
 * Renders text where long-pressing any word highlights that word, triggers haptic feedback,
 * and invokes [onWordLongPressed] with the extracted word. Also supports double-tap to like.
 */
@Composable
fun WordTappableText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onWordLongPressed: (String) -> Unit,
    onDoubleTap: (Offset) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var layoutResult by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    var highlightedRange by remember(text) { mutableStateOf<IntRange?>(null) }

    LaunchedEffect(highlightedRange) {
        if (highlightedRange != null) {
            delay(850)
            highlightedRange = null
        }
    }

    val highlightBg = MaterialTheme.colorScheme.secondaryContainer
    val highlightFg = MaterialTheme.colorScheme.onSecondaryContainer

    val annotated = remember(text, highlightedRange, highlightBg, highlightFg) {
        buildAnnotatedString {
            append(text)
            highlightedRange?.let { range ->
                val start = range.first.coerceIn(0, text.length)
                val end = (range.last + 1).coerceIn(start, text.length)
                if (end > start) {
                    addStyle(
                        style = SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.Bold
                        ),
                        start = start,
                        end = end
                    )
                }
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        onTextLayout = { layoutResult = it },
        modifier = modifier.pointerInput(text) {
            detectTapGestures(
                onDoubleTap = { offset ->
                    onDoubleTap(offset)
                },
                onLongPress = { offset ->
                    val layout = layoutResult ?: return@detectTapGestures
                    val charOffset = layout.getOffsetForPosition(offset)
                    val extracted = extractWordAt(text, charOffset)
                    if (extracted != null) {
                        val (word, range) = extracted
                        highlightedRange = range
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onWordLongPressed(word)
                    }
                }
            )
        }
    )
}

internal fun extractWordAt(text: String, index: Int): Pair<String, IntRange>? {
    if (text.isEmpty()) return null
    val safeIdx = index.coerceIn(0, text.lastIndex)

    // If user tapped whitespace/punctuation right next to a word, nudge left/right
    var center = safeIdx
    if (!isWordChar(text[center])) {
        if (center > 0 && isWordChar(text[center - 1])) {
            center -= 1
        } else if (center < text.lastIndex && isWordChar(text[center + 1])) {
            center += 1
        } else {
            return null
        }
    }

    var start = center
    while (start > 0 && isWordChar(text[start - 1])) {
        start--
    }
    var end = center
    while (end < text.lastIndex && isWordChar(text[end + 1])) {
        end++
    }

    val raw = text.substring(start, end + 1).trim('-', '\'')
    if (raw.length < 2) return null
    return raw to (start..end)
}

private fun isWordChar(c: Char): Boolean {
    return c.isLetterOrDigit() || c == '-' || c == '\''
}
