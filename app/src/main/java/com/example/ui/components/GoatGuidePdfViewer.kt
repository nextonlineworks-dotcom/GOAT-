package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.localization.AppLanguage
import com.example.ui.audio.LocalTapSoundEngine
import com.example.ui.audio.TapSoundEngine
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

object GoatGuidePdfHelper {

    suspend fun prepareGuidePdfFile(
        context: Context,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine? = null,
        forceRegenerate: Boolean = false,
    ): File? = GoatGuidePdfGenerator.generateGuidePdf(
        context = context,
        language = language,
        sharedSoundEngine = sharedSoundEngine,
        forceRegenerate = forceRegenerate,
    )

    suspend fun shareGuidePdf(
        context: Context,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine? = null,
    ): Boolean {
        val pdfFile = prepareGuidePdfFile(context, language, sharedSoundEngine) ?: return false
        val copy = GoatGuideStrings.forLanguage(language)
        return withContext(Dispatchers.Main) {
            runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    pdfFile,
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${copy.viewerTitle} (${language.nativeLabel})")
                    putExtra(Intent.EXTRA_TEXT, copy.settingsCardSubtitle)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, copy.sharePdfCta).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
    }

    suspend fun openGuidePdfExternally(
        context: Context,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine? = null,
    ): Boolean {
        val pdfFile = prepareGuidePdfFile(context, language, sharedSoundEngine) ?: return false
        val opened = withContext(Dispatchers.Main) {
            runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    pdfFile,
                )
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(viewIntent)
                true
            }.getOrDefault(false)
        }
        return if (opened) true else shareGuidePdf(context, language, sharedSoundEngine)
    }

    suspend fun renderPdfPages(
        context: Context,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine? = null,
        forceRegenerate: Boolean = false,
    ): List<Bitmap> {
        val pdfFile = prepareGuidePdfFile(context, language, sharedSoundEngine, forceRegenerate) ?: return emptyList()
        return withContext(Dispatchers.IO) {
            val rendered = mutableListOf<Bitmap>()
            runCatching {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val targetWidth = 1320
                        for (index in 0 until renderer.pageCount) {
                            renderer.openPage(index).use { page ->
                                val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1).toFloat()
                                val widthPx = targetWidth
                                val heightPx = (page.height * scale).toInt().coerceAtLeast(1)
                                val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                                Canvas(bitmap).drawColor(AndroidColor.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                rendered.add(bitmap)
                            }
                        }
                    }
                }
            }
            rendered
        }
    }
}

@Composable
fun GoatGuidePdfViewerDialog(
    initialLanguage: AppLanguage,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val extended = LocalBirrTapColors.current
    val sharedSoundEngine = LocalTapSoundEngine.current
    val coroutineScope = rememberCoroutineScope()

    var selectedLanguage by remember(initialLanguage) { mutableStateOf(initialLanguage) }
    val copy = remember(selectedLanguage) { GoatGuideStrings.forLanguage(selectedLanguage) }

    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableStateOf(0) }

    LaunchedEffect(selectedLanguage, refreshNonce) {
        isLoading = true
        loadError = false
        val previousPages = pages
        val rendered = GoatGuidePdfHelper.renderPdfPages(
            context = context,
            language = selectedLanguage,
            sharedSoundEngine = sharedSoundEngine,
            forceRegenerate = refreshNonce > 0,
        )
        pages = rendered
        previousPages.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        loadError = rendered.isEmpty()
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            pages.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("guide_pdf_viewer_dialog"),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("guide_pdf_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close PDF Guide",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = extended.gold,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.viewerTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (pages.isNotEmpty()) {
                                        "${selectedLanguage.nativeLabel} • ${pages.size} PDF"
                                    } else {
                                        selectedLanguage.nativeLabel
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { refreshNonce += 1 },
                                enabled = !isLoading,
                                modifier = Modifier.testTag("guide_pdf_refresh_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh Guide",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        GoatGuidePdfHelper.openGuidePdfExternally(context, selectedLanguage, sharedSoundEngine)
                                    }
                                },
                                modifier = Modifier.testTag("guide_pdf_open_external_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = "Open in PDF App",
                                    tint = extended.emeraldText,
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        GoatGuidePdfHelper.shareGuidePdf(context, selectedLanguage, sharedSoundEngine)
                                    }
                                },
                                modifier = Modifier.testTag("guide_pdf_share_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = copy.sharePdfCta,
                                    tint = extended.goldText,
                                )
                            }
                        }

                        // Multilingual PDF Language Switcher Bar (all 8 supported languages)
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item(key = "lang_icon") {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = extended.goldText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            items(AppLanguage.entries, key = { it.code }) { lang ->
                                val isSelected = lang == selectedLanguage
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) extended.gold else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) extended.gold else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedLanguage = lang }
                                        .testTag("guide_pdf_lang_${lang.code}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = lang.nativeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isSelected) extended.onGold else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Body: Rendered PDF Pages
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = extended.gold)
                                Text(
                                    text = copy.viewerLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        loadError -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp),
                            ) {
                                Text(
                                    text = "Unable to preview PDF in-app. Tap the Share or Open icon above to view externally.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                itemsIndexed(pages) { index, bitmap ->
                                    val aspect = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
                                        .coerceIn(0.5f, 1.5f)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            shadowElevation = 4.dp,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp)),
                                        ) {
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = "${copy.viewerTitle} ${copy.pageLabel(index + 1, pages.size)}",
                                                contentScale = ContentScale.FillWidth,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(aspect),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = copy.pageLabel(index + 1, pages.size),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
}
