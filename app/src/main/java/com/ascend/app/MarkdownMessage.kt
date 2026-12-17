package com.ascend.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

@Composable
fun markdownMessage(source: String): AnnotatedString {
    val body = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        var inCode = false
        source.lines().forEachIndexed { index, rawLine ->
            val line = rawLine.trimEnd()
            if (line.trimStart().startsWith("```")) {
                inCode = !inCode
            } else if (inCode) {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x332D83C7))) {
                    append(line)
                }
                append("\n")
            } else {
                val heading = line.trimStart().takeWhile { it == '#' }.length
                val content = if (heading in 1..6) line.trimStart().drop(heading).trimStart() else line
                if (heading in 1..6) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accent)) { appendInline(content) }
                } else {
                    val bullet = content.startsWith("- ") || content.startsWith("* ")
                    val numbered = Regex("^\\d+[.)]\\s+").containsMatchIn(content)
                    if (bullet) append("• ") else if (numbered) {
                        append(Regex("^\\d+[.)]\\s+").find(content)?.value.orEmpty())
                    }
                    appendInline(if (bullet) content.drop(2) else if (numbered) content.replaceFirst(Regex("^\\d+[.)]\\s+"), "") else content)
                }
                if (index != source.lines().lastIndex) append("\n")
            }
        }
    }
}

private fun AnnotatedString.Builder.appendInline(text: String) {
    val pattern = Regex("(\\*\\*.+?\\*\\*|`[^`]+`)")
    var cursor = 0
    pattern.findAll(text).forEach { match ->
        append(text.substring(cursor, match.range.first))
        val token = match.value
        if (token.startsWith("**")) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(token.removePrefix("**").removeSuffix("**")) }
        } else {
            withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x332D83C7))) {
                append(token.removeSurrounding("`"))
            }
        }
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}
