package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class GridColumnData(
    val title: String?,
    val items: List<String>
)

private data class EmbeddedImageData(
    val dataUri: String?,
    @DrawableRes val fallbackDrawableRes: Int?,
    val altText: String,
    val caption: String?,
    val zoomHint: String
)

private sealed class StemBlock {
    data class Paragraph(
        val html: String,
        val isCaption: Boolean = false,
        val isSubtleBold: Boolean = false,
        val isItalic: Boolean = false
    ) : StemBlock()

    data class Blockquote(val html: String) : StemBlock()
    data class AssertionItem(val html: String, val marker: String? = null) : StemBlock()
    data class TwoColumnGrid(val columns: List<GridColumnData>) : StemBlock()
    data class PorqueBanner(val text: String) : StemBlock()
    data class EmbeddedImage(val image: EmbeddedImageData) : StemBlock()
}

private val openTopBlockTagRegex = Regex("""<(blockquote|div|p|ol|ul)\b[^>]*>""", RegexOption.IGNORE_CASE)
private val liRegex = Regex("""<li\b[^>]*>([\s\S]*?)</li>""", RegexOption.IGNORE_CASE)
private val imgSrcRegex = Regex("""src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val imgAltRegex = Regex("""alt\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)

private fun decodeDataUriToImageBitmap(dataUri: String?): ImageBitmap? {
    if (dataUri.isNullOrBlank()) return null
    val marker = "base64,"
    val idx = dataUri.indexOf(marker, ignoreCase = true)
    if (idx < 0) return null
    val payload = dataUri.substring(idx + marker.length).trim()
    if (payload.isEmpty()) return null
    return runCatching {
        val bytes = Base64.decode(payload, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

/**
 * Balanced-tag top-level HTML block extractor so nested <div> grids (2026 Q09/Q16/Q22/Q24/Q37/Q58),
 * multi-paragraph <blockquote>s, <ol>, <ul>, and <img> wrappers are never truncated mid-tag.
 */
private fun extractTopLevelElements(html: String): List<String> {
    val result = mutableListOf<String>()
    var cursor = 0
    val len = html.length

    while (cursor < len) {
        val nextMatch = openTopBlockTagRegex.find(html, cursor)
        if (nextMatch == null) {
            val tail = html.substring(cursor).trim()
            if (tail.isNotEmpty()) result.add(tail)
            break
        }

        if (nextMatch.range.first > cursor) {
            val before = html.substring(cursor, nextMatch.range.first).trim()
            if (before.isNotEmpty()) result.add(before)
        }

        val tagName = nextMatch.groupValues[1].lowercase()
        val tagPattern = Regex("""<(/?)$tagName\b[^>]*>""", RegexOption.IGNORE_CASE)
        var depth = 0
        var endPos = -1
        var scanPos = nextMatch.range.first

        while (scanPos < len) {
            val m = tagPattern.find(html, scanPos) ?: break
            val isClosing = m.groupValues[1] == "/"
            val isSelfClosing = m.value.trimEnd().endsWith("/>")
            if (!isSelfClosing) {
                depth += if (isClosing) -1 else 1
            }
            scanPos = m.range.last + 1
            if (depth == 0) {
                endPos = scanPos
                break
            }
        }

        if (endPos == -1) {
            result.add(html.substring(nextMatch.range.first).trim())
            break
        } else {
            result.add(html.substring(nextMatch.range.first, endPos))
            cursor = endPos
        }
    }
    return result
}

private fun toUpperRoman(index1Based: Int): String = when (index1Based) {
    1 -> "I."
    2 -> "II."
    3 -> "III."
    4 -> "IV."
    5 -> "V."
    6 -> "VI."
    7 -> "VII."
    8 -> "VIII."
    else -> "$index1Based."
}

private fun parseGridColumn(colDivHtml: String): GridColumnData {
    val inner = colDivHtml
        .replaceFirst(Regex("^<div[^>]*>", RegexOption.IGNORE_CASE), "")
        .replaceFirst(Regex("</div>$", RegexOption.IGNORE_CASE), "")
    val children = extractTopLevelElements(inner)
    var title: String? = null
    val items = mutableListOf<String>()

    children.forEach { child ->
        val lc = child.lowercase()
        if (title == null && lc.startsWith("<div") && (lc.contains("font-semibold") || lc.contains("font-bold"))) {
            val t = child
                .replaceFirst(Regex("^<div[^>]*>", RegexOption.IGNORE_CASE), "")
                .replaceFirst(Regex("</div>$", RegexOption.IGNORE_CASE), "")
            title = stripAllTags(t).trim()
        } else if (lc.startsWith("<p")) {
            val pInner = child
                .replaceFirst(Regex("^<p[^>]*>", RegexOption.IGNORE_CASE), "")
                .replaceFirst(Regex("</p>$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (pInner.isNotEmpty()) items.add(pInner)
        } else {
            val cleaned = child.trim()
            if (cleaned.isNotEmpty()) items.add(cleaned)
        }
    }
    return GridColumnData(title = title, items = items)
}

private fun parseEmbeddedImageBlock(chunk: String): EmbeddedImageData {
    val src = imgSrcRegex.find(chunk)?.groupValues?.getOrNull(1)
    val alt = decodeHtmlEntities(imgAltRegex.find(chunk)?.groupValues?.getOrNull(1).orEmpty()).trim()
    val lower = chunk.lowercase()

    // Extract any caption text inside the same wrapper (e.g. <p>Fonte: NAVATHE (2018)</p>)
    val withoutImg = chunk.replace(Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE), "")
    val inlineCaption = stripAllTags(withoutImg).trim().ifBlank { null }

    val isNavathe = lower.contains("navathe") || lower.contains("entidades/relacionamentos")
    val isRecrutaZero = lower.contains("mort walker") || lower.contains("recruta zero") || lower.contains("tira humorística")

    val fallbackRes = when {
        isNavathe -> R.drawable.img_eaoap2026_q41_der_navathe
        isRecrutaZero -> R.drawable.img_q30_tira_recruta_zero
        else -> null
    }

    val zoomHint = when {
        isNavathe -> "Toque para ampliar o diagrama"
        isRecrutaZero -> "Toque para ampliar a tira"
        else -> "Toque para ampliar a imagem"
    }

    val dataUri = src?.takeIf { it.startsWith("data:image", ignoreCase = true) }

    return EmbeddedImageData(
        dataUri = dataUri,
        fallbackDrawableRes = fallbackRes,
        altText = alt.ifBlank { "Imagem da questão" },
        caption = inlineCaption ?: if (isNavathe) "Fonte: NAVATHE (2018)" else null,
        zoomHint = zoomHint
    )
}

private fun parseStemBlocks(stemHtml: String): List<StemBlock> {
    val blocks = mutableListOf<StemBlock>()
    val elements = extractTopLevelElements(stemHtml)

    for (chunk in elements) {
        val lower = chunk.lowercase()
        when {
            lower.contains("<img") -> {
                blocks.add(StemBlock.EmbeddedImage(parseEmbeddedImageBlock(chunk)))
            }

            lower.startsWith("<blockquote") -> {
                val inner = chunk.replaceFirst(Regex("^<blockquote[^>]*>", RegexOption.IGNORE_CASE), "")
                    .replaceFirst(Regex("</blockquote>$", RegexOption.IGNORE_CASE), "")
                blocks.add(StemBlock.Blockquote(inner))
            }

            lower.startsWith("<ol") -> {
                val isUpperRoman = lower.contains("upper-roman")
                val items = liRegex.findAll(chunk).map { it.groupValues[1].trim() }.toList()
                items.forEachIndexed { idx, liHtml ->
                    val marker = if (isUpperRoman) toUpperRoman(idx + 1) else "${idx + 1}."
                    blocks.add(StemBlock.AssertionItem(html = liHtml, marker = marker))
                }
            }

            lower.startsWith("<ul") -> {
                val isListNone = lower.contains("list-none")
                val items = liRegex.findAll(chunk).map { it.groupValues[1].trim() }.toList()
                items.forEach { liHtml ->
                    val plain = stripAllTags(liHtml).trim()
                    val marker = if (isListNone || plain.startsWith("(")) null else "•"
                    blocks.add(StemBlock.AssertionItem(html = liHtml, marker = marker))
                }
            }

            lower.startsWith("<div") -> {
                val openTagEnd = chunk.indexOf('>')
                val openTag = if (openTagEnd > 0) chunk.substring(0, openTagEnd + 1).lowercase() else ""
                val inner = chunk.replaceFirst(Regex("^<div[^>]*>", RegexOption.IGNORE_CASE), "")
                    .replaceFirst(Regex("</div>$", RegexOption.IGNORE_CASE), "")

                if (openTag.contains("grid")) {
                    val colChunks = extractTopLevelElements(inner).filter { it.lowercase().startsWith("<div") }
                    if (colChunks.size >= 2) {
                        blocks.add(StemBlock.TwoColumnGrid(colChunks.map(::parseGridColumn)))
                    } else {
                        blocks.add(StemBlock.Paragraph(inner))
                    }
                } else {
                    val plain = stripAllTags(inner).trim()
                    when {
                        plain.equals("PORQUE", ignoreCase = true) -> {
                            blocks.add(StemBlock.PorqueBanner(plain))
                        }
                        openTag.contains("border-l-") -> {
                            blocks.add(StemBlock.AssertionItem(inner))
                        }
                        openTag.contains("text-xs") -> {
                            blocks.add(StemBlock.Paragraph(inner, isCaption = true))
                        }
                        else -> {
                            blocks.add(StemBlock.Paragraph(inner))
                        }
                    }
                }
            }

            lower.startsWith("<p") -> {
                val openTagEnd = chunk.indexOf('>')
                val openTag = if (openTagEnd > 0) chunk.substring(0, openTagEnd + 1).lowercase() else ""
                val inner = chunk.replaceFirst(Regex("^<p[^>]*>", RegexOption.IGNORE_CASE), "")
                    .replaceFirst(Regex("</p>$", RegexOption.IGNORE_CASE), "")
                val isCaption = openTag.contains("text-xs") || openTag.contains("text-slate-500")
                val isBold = openTag.contains("font-medium") || openTag.contains("font-semibold")
                val isItalic = openTag.contains("italic")
                blocks.add(
                    StemBlock.Paragraph(
                        html = inner,
                        isCaption = isCaption,
                        isSubtleBold = isBold,
                        isItalic = isItalic
                    )
                )
            }

            else -> {
                blocks.add(StemBlock.Paragraph(chunk))
            }
        }
    }

    return blocks
}

private fun decodeHtmlEntities(input: String): String {
    return input
        .replace("&quot;", "\"")
        .replace("&#34;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace("&ldquo;", "“")
        .replace("&rdquo;", "”")
        .replace("&mdash;", "—")
        .replace("&ndash;", "–")
}

private fun stripAllTags(html: String): String {
    return decodeHtmlEntities(
        html.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>\\s*<p[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</div>\\s*<div[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
    )
}

/**
 * Converts verbatim HTML snippets (supporting <strong>, <u>, <em>, <code>, <br>, nested <p>/<div>)
 * into a Compose AnnotatedString without dropping or modifying any text characters.
 */
fun parseInlineHtmlToAnnotatedString(html: String): AnnotatedString {
    val normalized = html
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>\\s*<(p|div)[^>]*>", RegexOption.IGNORE_CASE), "\n\n")
        .replace(Regex("</div>\\s*<(p|div)[^>]*>", RegexOption.IGNORE_CASE), "\n\n")
        .replace(Regex("</?div[^>]*>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("</?p[^>]*>", RegexOption.IGNORE_CASE), "")

    val tagRegex = Regex("""<(/?)(strong|b|u|em|i|code)\b[^>]*>""", RegexOption.IGNORE_CASE)

    return buildAnnotatedString {
        var boldDepth = 0
        var underlineDepth = 0
        var italicDepth = 0
        var codeDepth = 0
        var cursor = 0

        fun appendStyled(rawSegment: String) {
            val segment = decodeHtmlEntities(rawSegment)
            if (segment.isEmpty()) return
            val start = length
            append(segment)
            val end = length
            if (boldDepth > 0 || underlineDepth > 0 || italicDepth > 0 || codeDepth > 0) {
                addStyle(
                    SpanStyle(
                        fontWeight = when {
                            boldDepth > 0 -> FontWeight.Bold
                            codeDepth > 0 -> FontWeight.SemiBold
                            else -> null
                        },
                        textDecoration = if (underlineDepth > 0) TextDecoration.Underline else null,
                        fontStyle = if (italicDepth > 0) FontStyle.Italic else null,
                        fontFamily = if (codeDepth > 0) JetBrainsMonoFontFamily else null
                    ),
                    start,
                    end
                )
            }
        }

        for (match in tagRegex.findAll(normalized)) {
            if (match.range.first > cursor) {
                appendStyled(normalized.substring(cursor, match.range.first))
            }

            val isClosing = match.groupValues[1] == "/"
            val tag = match.groupValues[2].lowercase()
            val delta = if (isClosing) -1 else 1
            when (tag) {
                "strong", "b" -> boldDepth = (boldDepth + delta).coerceAtLeast(0)
                "u" -> underlineDepth = (underlineDepth + delta).coerceAtLeast(0)
                "em", "i" -> italicDepth = (italicDepth + delta).coerceAtLeast(0)
                "code" -> codeDepth = (codeDepth + delta).coerceAtLeast(0)
            }
            cursor = match.range.last + 1
        }

        if (cursor < normalized.length) {
            appendStyled(normalized.substring(cursor))
        }
    }
}

@Composable
fun RichStemView(
    stemHtml: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(stemHtml) { parseStemBlocks(stemHtml) }
    var zoomedImage by remember(stemHtml) { mutableStateOf<Pair<EmbeddedImageData, ImageBitmap?>?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is StemBlock.Paragraph -> {
                    val annotated = remember(block.html) { parseInlineHtmlToAnnotatedString(block.html) }
                    Text(
                        text = annotated,
                        style = if (block.isCaption) {
                            MaterialTheme.typography.bodySmall
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        fontWeight = if (block.isSubtleBold) FontWeight.Medium else null,
                        fontStyle = if (block.isItalic) FontStyle.Italic else null,
                        color = if (block.isCaption) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                is StemBlock.Blockquote -> {
                    val annotated = remember(block.html) { parseInlineHtmlToAnnotatedString(block.html) }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, bottomStart = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .background(MaterialTheme.colorScheme.secondary)
                                    .align(Alignment.Top)
                                    .padding(vertical = 4.dp)
                            )
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 22.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                is StemBlock.AssertionItem -> {
                    val annotated = remember(block.html) { parseInlineHtmlToAnnotatedString(block.html) }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (block.marker != null) {
                                Text(
                                    text = block.marker,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is StemBlock.TwoColumnGrid -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 480.dp && block.columns.size == 2
                        if (sideBySide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                block.columns.forEach { col ->
                                    AssociationColumnCard(
                                        column = col,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                block.columns.forEach { col ->
                                    AssociationColumnCard(
                                        column = col,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                is StemBlock.PorqueBanner -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = block.text,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                is StemBlock.EmbeddedImage -> {
                    val imgData = block.image
                    val decodedBitmap = remember(imgData.dataUri) {
                        decodeDataUriToImageBitmap(imgData.dataUri)
                    }
                    // Always crisp white frame even in Dark Mode for ink/diagram legibility
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { zoomedImage = imgData to decodedBitmap }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            when {
                                decodedBitmap != null -> {
                                    Image(
                                        bitmap = decodedBitmap,
                                        contentDescription = imgData.altText,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                imgData.fallbackDrawableRes != null -> {
                                    Image(
                                        painter = painterResource(id = imgData.fallbackDrawableRes),
                                        contentDescription = imgData.altText,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = imgData.caption ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = imgData.zoomHint,
                                        tint = Color(0xFF334155),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = imgData.zoomHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedImage?.let { (imgData, decodedBitmap) ->
        Dialog(
            onDismissRequest = { zoomedImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.92f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    IconButton(onClick = { zoomedImage = null }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar ampliação",
                            tint = Color.White
                        )
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            when {
                                decodedBitmap != null -> {
                                    Image(
                                        bitmap = decodedBitmap,
                                        contentDescription = imgData.altText,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                imgData.fallbackDrawableRes != null -> {
                                    Image(
                                        painter = painterResource(id = imgData.fallbackDrawableRes),
                                        contentDescription = imgData.altText,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (!imgData.caption.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = imgData.caption,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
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
private fun AssociationColumnCard(
    column: GridColumnData,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!column.title.isNullOrBlank()) {
                Text(
                    text = column.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            column.items.forEach { itemHtml ->
                val annotated = remember(itemHtml) { parseInlineHtmlToAnnotatedString(itemHtml) }
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
