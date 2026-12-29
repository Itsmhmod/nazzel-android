package com.itsmhmod.nazzel.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.StudioOperation
import com.itsmhmod.nazzel.engine.FriendlyErrorMapper
import com.itsmhmod.nazzel.engine.SavedPublicFile
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.StudioUiState
import com.itsmhmod.nazzel.ui.components.FriendlyErrorBanner
import com.itsmhmod.nazzel.ui.components.GradientProgressBar
import com.itsmhmod.nazzel.ui.components.LtrBox
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors
import kotlin.math.ceil

private enum class ActiveStudioTool(val isOnline: Boolean) {
    CONVERTER(false),
    MERGER(false),
    PLAYLIST_CALC(true),
    TRANSCRIPT(true),
    COVER(true),
    FFPROBE(false)
}

private data class StudioTileSpec(
    val tool: ActiveStudioTool,
    val title: String,
    val desc: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun StudioScreen(
    viewModel: NazzelViewModel,
    strings: Strings,
    language: AppLanguage
) {
    val colors = LocalNazzelColors.current
    val studio by viewModel.studioState.collectAsState()
    val isAr = language == AppLanguage.ARABIC
    var activeTool by rememberSaveable { mutableStateOf<ActiveStudioTool?>(null) }

    val offlineBadge = if (isAr) "بدون إنترنت" else "100% Offline"
    val onlineBadge = if (isAr) "أونلاين" else "Online"
    val tiles = listOf(
        StudioTileSpec(ActiveStudioTool.CONVERTER, strings.toolConverter, strings.toolConverterDesc, offlineBadge, Icons.Rounded.Transform, Color(0xFFF59E0B)),
        StudioTileSpec(ActiveStudioTool.MERGER, strings.toolMerger, strings.toolMergerDesc, offlineBadge, Icons.Rounded.Merge, Color(0xFF10B981)),
        StudioTileSpec(ActiveStudioTool.PLAYLIST_CALC, strings.toolPlaylistCalc, strings.toolPlaylistCalcDesc, onlineBadge, Icons.Rounded.Calculate, Color(0xFF38BDF8)),
        StudioTileSpec(ActiveStudioTool.TRANSCRIPT, strings.toolTranscript, strings.toolTranscriptDesc, if (isAr) "نص / ترجمة" else "TXT / SRT", Icons.Rounded.Description, Color(0xFFA855F7)),
        StudioTileSpec(ActiveStudioTool.COVER, strings.toolCover, strings.toolCoverDesc, if (isAr) "صورة HD" else "HD Cover", Icons.Rounded.Image, Color(0xFFF43F5E)),
        StudioTileSpec(ActiveStudioTool.FFPROBE, strings.toolProbe, strings.toolProbeDesc, offlineBadge, Icons.Rounded.Info, Color(0xFF6366F1))
    )

    AnimatedContent(
        targetState = activeTool,
        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(120))) },
        label = "studioNav"
    ) { currentTool ->
        if (currentTool == null) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth >= 680.dp -> 3
                    maxWidth >= 320.dp -> 2
                    else -> 1
                }
                val rows = tiles.chunked(columns)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.studioTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(strings.studioSubtitle, color = colors.muted, fontSize = 12.sp)
                        }
                    }

                    rows.forEach { rowTiles ->
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTiles.forEach { spec ->
                                    val isRunningThis = studio.busy && studio.busyToolId == spec.tool.name
                                    StudioGridTile(
                                        title = spec.title,
                                        desc = spec.desc,
                                        badge = if (isRunningThis) (if (isAr) "جاري العمل..." else "Running...") else spec.badge,
                                        icon = spec.icon,
                                        tileAccent = if (isRunningThis) colors.accent else spec.accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.clearStudioResult(); activeTool = spec.tool }
                                    )
                                }
                                repeat(columns - rowTiles.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(14.dp)) }
                }
            }
        } else {
            BackHandler(enabled = true) {
                activeTool = null
            }

            val toolTitle = when (currentTool) {
                ActiveStudioTool.CONVERTER -> strings.toolConverter
                ActiveStudioTool.MERGER -> strings.toolMerger
                ActiveStudioTool.PLAYLIST_CALC -> strings.toolPlaylistCalc
                ActiveStudioTool.TRANSCRIPT -> strings.toolTranscript
                ActiveStudioTool.COVER -> strings.toolCover
                ActiveStudioTool.FFPROBE -> strings.toolProbe
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { activeTool = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.text)
                        }
                        Text(toolTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }

                item {
                    when (currentTool) {
                        ActiveStudioTool.CONVERTER -> ConverterToolPanel(viewModel, studio, strings, language)
                        ActiveStudioTool.MERGER -> MergerToolPanel(viewModel, studio, strings, isAr)
                        ActiveStudioTool.PLAYLIST_CALC -> PlaylistCalcToolPanel(viewModel, studio, strings, isAr)
                        ActiveStudioTool.TRANSCRIPT -> TranscriptToolPanel(viewModel, studio, strings, isAr)
                        ActiveStudioTool.COVER -> CoverGrabberToolPanel(viewModel, studio, strings, isAr)
                        ActiveStudioTool.FFPROBE -> FfprobeToolPanel(
                            viewModel = viewModel,
                            studio = studio,
                            strings = strings,
                            isAr = isAr,
                            onConvertForWhatsApp = {
                                viewModel.sendProbedFileToWhatsAppConverter()
                                activeTool = ActiveStudioTool.CONVERTER
                            }
                        )
                    }
                }

                if (studio.busy) {
                    item {
                        val busyHeadline = if (currentTool.isOnline) strings.processingOnline else strings.processingOffline
                        NazzelCard(accentGlow = true) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(busyHeadline, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    if (studio.statusText.isNotBlank()) {
                                        Text(studio.statusText, color = colors.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (studio.progress in 0.01f..1f) {
                                    LtrBox {
                                        Text(
                                            "${(studio.progress * 100).toInt()}%",
                                            color = colors.accent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.cancelStudioOperation() },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f))
                                ) {
                                    Text(strings.cancel, color = colors.danger, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (studio.progress in 0.01f..1f) {
                                GradientProgressBar(progress = studio.progress)
                            }
                        }
                    }
                }

                if (studio.error != null) {
                    item {
                        val friendly = FriendlyErrorMapper.map(studio.error, language)
                        FriendlyErrorBanner(
                            error = friendly,
                            isArabic = isAr,
                            onAction = null
                        )
                    }
                }

                if (studio.lastSavedFile != null) {
                    item {
                        SavedOutputBanner(
                            saved = studio.lastSavedFile!!,
                            originalBytes = studio.lastOriginalBytes,
                            isArabic = isAr,
                            strings = strings,
                            onMissingFile = {
                                viewModel.showToast(
                                    if (isAr) "الملف لم يعد موجودًا على جهازك" else "File is no longer on your device"
                                )
                            }
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun StudioUrlField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    pasteLabel: String
) {
    val colors = LocalNazzelColors.current
    val clipboard = LocalClipboardManager.current
    LtrBox(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    placeholder,
                    fontSize = 12.sp,
                    color = colors.muted.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.inputBg,
                unfocusedContainerColor = colors.inputBg,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.borderStrong,
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text
            ),
            leadingIcon = {
                Icon(
                    Icons.Rounded.Link,
                    contentDescription = null,
                    tint = if (value.isNotBlank()) colors.accent else colors.muted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .bounceClick {
                                val txt = clipboard.getText()?.text?.trim().orEmpty()
                                if (txt.isNotBlank()) onValueChange(txt)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.accentSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                            Text(pasteLabel, color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun StudioGridTile(
    title: String,
    desc: String,
    badge: String,
    icon: ImageVector,
    tileAccent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalNazzelColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 178.dp)
            .bounceClick(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                colors = listOf(tileAccent.copy(alpha = 0.42f), colors.border)
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 178.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tileAccent.copy(alpha = 0.16f))
                    .border(1.dp, tileAccent.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tileAccent, modifier = Modifier.size(21.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    title,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    desc,
                    color = colors.muted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.weight(1f))
            StatusPill(
                text = badge,
                dotColor = tileAccent,
                backgroundColor = tileAccent.copy(alpha = 0.13f)
            )
        }
    }
}

@Composable
private fun SavedOutputBanner(
    saved: SavedPublicFile,
    originalBytes: Long,
    isArabic: Boolean,
    strings: Strings,
    onMissingFile: () -> Unit
) {
    val colors = LocalNazzelColors.current
    val context = LocalContext.current
    val savingsLine = if (originalBytes > 0L && saved.fileSizeBytes > 0L && saved.fileSizeBytes < originalBytes) {
        val pct = (((originalBytes - saved.fileSizeBytes).toDouble() / originalBytes.toDouble()) * 100.0).toInt()
        if (isArabic) {
            "${StorageHelper.formatBytes(originalBytes)} ← ${StorageHelper.formatBytes(saved.fileSizeBytes)} (وفّرت $pct%)"
        } else {
            "${StorageHelper.formatBytes(originalBytes)} → ${StorageHelper.formatBytes(saved.fileSizeBytes)} (Saved $pct%)"
        }
    } else null

    Surface(
        color = colors.successSoft,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (savingsLine != null) {
                Text(
                    text = savingsLine,
                    color = colors.success,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            LtrBox {
                Text(
                    "${saved.displayPath} (${StorageHelper.formatBytes(saved.fileSizeBytes)})",
                    color = colors.text2,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (!StorageHelper.openMediaUri(context, saved.uriString, saved.mimeType)) {
                            onMissingFile()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openFile, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        if (!StorageHelper.shareMediaUri(context, saved.uriString, saved.mimeType, saved.fileName)) {
                            onMissingFile()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareFile, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ConverterToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings,
    language: AppLanguage
) {
    val colors = LocalNazzelColors.current
    val isAr = language == AppLanguage.ARABIC
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.pickConverterFile(uri)
    }

    val meta = studio.converterMeta
    val isAudioOnly = meta != null && !meta.hasVideo
    val availableOps = remember(isAudioOnly) {
        if (isAudioOnly) StudioOperation.entries.filter { !it.requiresVideo }
        else StudioOperation.entries
    }

    NazzelCard(elevated = true) {
        OutlinedButton(
            onClick = { filePicker.launch(arrayOf("video/*", "audio/*")) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.accent)
            Spacer(Modifier.width(8.dp))
            Text(
                if (studio.converterFileName.isNotBlank()) "${strings.selectedFile}: ${studio.converterFileName}"
                else strings.pickVideoOrAudio,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp
            )
        }

        if (meta != null) {
            val parts = buildList {
                if (isAudioOnly) add(if (isAr) "ملف صوتي" else "Audio")
                if (meta.sizeBytes > 0L) add(StorageHelper.formatBytes(meta.sizeBytes))
                meta.durationSec?.takeIf { it > 0.0 }?.let { add(StorageHelper.formatDuration(it)) }
                if (meta.width != null && meta.height != null && meta.width > 0 && meta.height > 0) {
                    add("${meta.width}×${meta.height}")
                }
            }
            if (parts.isNotEmpty()) {
                Surface(
                    color = colors.inputBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        parts.joinToString("  ·  "),
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Operation Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableOps.forEach { op ->
                val selected = studio.converterOperation == op
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.setConverterOperation(op) },
                    label = { Text(if (isAr) op.titleAr else op.titleEn, fontSize = 12.sp, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accent,
                        containerColor = colors.inputBg,
                        labelColor = colors.text2
                    )
                )
            }
        }

        Text(
            if (isAr) studio.converterOperation.subtitleAr else studio.converterOperation.subtitleEn,
            color = colors.muted,
            fontSize = 12.sp
        )

        if (studio.converterOperation == StudioOperation.TARGET_SIZE) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "8" to (if (isAr) "ديسكورد 8MB" else "Discord 8MB"),
                    "16" to (if (isAr) "واتساب 16MB" else "WhatsApp 16MB"),
                    "25" to (if (isAr) "إيميل 25MB" else "Email 25MB"),
                    "50" to (if (isAr) "تيليجرام 50MB" else "Telegram 50MB")
                ).forEach { (mb, label) ->
                    FilterChip(
                        selected = studio.targetMbInput == mb,
                        onClick = { viewModel.setTargetMb(mb) },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                    )
                }
            }
            OutlinedTextField(
                value = studio.targetMbInput,
                onValueChange = viewModel::setTargetMb,
                label = { Text(strings.targetMbLabel, fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Text(
            if (studio.converterOperation == StudioOperation.TRIM_ONLY) {
                if (isAr) "حدد بداية ونهاية الجزء المطلوب قصه" else "Set the start and end time of the clip to cut"
            } else {
                if (isAr) "قص المدة (اختياري — اسحب الشريط أو اكتب الوقت)" else "Trim Range (optional — drag slider or enter times)"
            },
            color = colors.muted,
            fontSize = 11.sp
        )

        val totalDur = meta?.durationSec?.toFloat()?.takeIf { it > 1.5f }
        if (studio.converterUri != null && totalDur != null) {
            val ctx = LocalContext.current
            var sliderRange by remember(studio.converterUri, totalDur) { mutableStateOf(0f..totalDur) }
            var previewSec by remember(studio.converterUri) { mutableStateOf(0.0) }
            var previewBitmap by remember(studio.converterUri) { mutableStateOf<android.graphics.Bitmap?>(null) }

            if (meta.hasVideo) {
                androidx.compose.runtime.LaunchedEffect(studio.converterUri, previewSec) {
                    val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val r = android.media.MediaMetadataRetriever()
                        try {
                            r.setDataSource(ctx, studio.converterUri)
                            r.getFrameAtTime(
                                (previewSec * 1_000_000.0).toLong(),
                                android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                            )
                        } catch (_: Exception) {
                            null
                        } finally {
                            runCatching { r.release() }
                        }
                    }
                    if (bmp != null) previewBitmap = bmp
                }

                previewBitmap?.let { bmp ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        ) {
                            LtrBox {
                                Text(
                                    "${StorageHelper.formatDuration(sliderRange.start.toDouble())} → ${StorageHelper.formatDuration(sliderRange.endInclusive.toDouble())}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            LtrBox(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    androidx.compose.material3.RangeSlider(
                        value = sliderRange,
                        onValueChange = { newRange ->
                            val clampedEnd = newRange.endInclusive.coerceAtLeast((newRange.start + 1f).coerceAtMost(totalDur))
                            sliderRange = newRange.start..clampedEnd
                            val isFull = sliderRange.start <= 0.5f && sliderRange.endInclusive >= (totalDur - 0.5f)
                            if (isFull) {
                                viewModel.setTrimStart("")
                                viewModel.setTrimEnd("")
                            } else {
                                viewModel.setTrimStart(StorageHelper.formatDuration(sliderRange.start.toDouble()))
                                viewModel.setTrimEnd(StorageHelper.formatDuration(sliderRange.endInclusive.toDouble()))
                            }
                        },
                        onValueChangeFinished = {
                            previewSec = sliderRange.start.toDouble()
                        },
                        valueRange = 0f..totalDur,
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.borderStrong
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(StorageHelper.formatDuration(sliderRange.start.toDouble()), color = colors.muted, fontSize = 10.sp)
                        val clipLen = (sliderRange.endInclusive - sliderRange.start).coerceAtLeast(0f).toDouble()
                        Text(
                            if (isAr) "المدة المختارة: ${StorageHelper.formatDuration(clipLen)}" else "Clip: ${StorageHelper.formatDuration(clipLen)}",
                            color = colors.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(StorageHelper.formatDuration(sliderRange.endInclusive.toDouble()), color = colors.muted, fontSize = 10.sp)
                    }
                }
            }
        }

        LtrBox(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = studio.trimStartInput,
                    onValueChange = viewModel::setTrimStart,
                    label = { Text(if (isAr) "من (00:10)" else "Start (00:10)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = studio.trimEndInput,
                    onValueChange = viewModel::setTrimEnd,
                    label = { Text(if (isAr) "إلى (01:30)" else "End (01:30)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Button(
            onClick = { viewModel.runFfmpegConverter() },
            enabled = studio.converterUri != null && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.runTool, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MergerToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings,
    isAr: Boolean
) {
    val colors = LocalNazzelColors.current
    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.appendMergeFiles(uris)
    }

    NazzelCard(elevated = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { multiPicker.launch(arrayOf("video/*")) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (studio.mergeUris.isEmpty()) strings.pickVideosToMerge
                    else (if (isAr) "إضافة مقاطع" else "Add clips"),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (studio.mergeUris.isNotEmpty()) {
                OutlinedButton(
                    onClick = { viewModel.clearMergeFiles() },
                    enabled = !studio.busy,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.4f)),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (studio.mergeNames.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                studio.mergeNames.forEachIndexed { idx, name ->
                    val meta = studio.mergeMetas.getOrNull(idx)
                    val metaSub = buildList {
                        meta?.sizeBytes?.takeIf { it > 0L }?.let { add(StorageHelper.formatBytes(it)) }
                        meta?.durationSec?.takeIf { it > 0.0 }?.let { add(StorageHelper.formatDuration(it)) }
                    }.joinToString(" · ")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("${idx + 1}.", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                name,
                                color = colors.text2,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (metaSub.isNotBlank()) {
                                Text(metaSub, color = colors.muted, fontSize = 10.sp)
                            }
                        }
                        if (idx > 0) {
                            IconButton(onClick = { viewModel.moveMergeFile(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = colors.muted, modifier = Modifier.size(15.dp))
                            }
                        }
                        if (idx < studio.mergeNames.lastIndex) {
                            IconButton(onClick = { viewModel.moveMergeFile(idx, idx + 1) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = colors.muted, modifier = Modifier.size(15.dp))
                            }
                        }
                        IconButton(onClick = { viewModel.removeMergeFile(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, tint = colors.danger, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.runLosslessMerge() },
            enabled = studio.mergeUris.size >= 2 && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(
                if (isAr) "دمج الفيديوهات (${studio.mergeUris.size})" else "Merge Videos (${studio.mergeUris.size})",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PlaylistCalcToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings,
    isAr: Boolean
) {
    val colors = LocalNazzelColors.current
    val clipboard = LocalClipboardManager.current
    NazzelCard(elevated = true) {
        StudioUrlField(
            value = studio.calcUrl,
            onValueChange = viewModel::updateCalcUrl,
            placeholder = "https://youtube.com/playlist?list=...",
            pasteLabel = strings.pasteBtn
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = studio.calcFrom,
                onValueChange = viewModel::updateCalcFrom,
                label = { Text(strings.rangeFrom, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = studio.calcTo,
                onValueChange = viewModel::updateCalcTo,
                label = { Text(strings.rangeTo, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = studio.calcDailyMinutes,
                onValueChange = viewModel::updateCalcDaily,
                label = { Text(if (isAr) "دقيقة/يوم" else "Min/day", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1.25f),
                shape = RoundedCornerShape(12.dp)
            )
        }
        Button(
            onClick = { viewModel.runPlaylistCalculator() },
            enabled = studio.calcUrl.isNotBlank() && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.calculateBtn, fontWeight = FontWeight.Bold)
        }

        studio.calcResult?.let { res ->
            val dailyMin = studio.calcDailyMinutes.toIntOrNull()?.takeIf { it > 0 }
            fun daysAt(speed: Double): String? {
                if (dailyMin == null || res.totalSeconds <= 0.0) return null
                val d = ceil(((res.totalSeconds / speed) / 60.0) / dailyMin.toDouble()).toInt().coerceAtLeast(1)
                return if (isAr) "$d يوم" else "${d}d"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "${res.title} (${res.count} ${strings.videosCount})",
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (res.skippedCount > 0) {
                    Text(
                        if (isAr) "ملاحظة: ${res.skippedCount} فيديو بدون مدة مسجلة (خاص أو محذوف)"
                        else "Note: ${res.skippedCount} video(s) had no duration (private/unavailable)",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
                SpeedRow("1.0x", res.at1x, daysAt(1.0))
                SpeedRow("1.25x", res.at125x, daysAt(1.25))
                SpeedRow("1.5x", res.at15x, daysAt(1.5))
                SpeedRow("1.75x", res.at175x, daysAt(1.75))
                SpeedRow("2.0x", res.at2x, daysAt(2.0))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedButton(
                        onClick = {
                            val plan = buildString {
                                appendLine("${res.title} (${res.count} ${strings.videosCount})")
                                appendLine("1.0x: ${res.at1x}" + (daysAt(1.0)?.let { " ($it)" } ?: ""))
                                appendLine("1.25x: ${res.at125x}" + (daysAt(1.25)?.let { " ($it)" } ?: ""))
                                appendLine("1.5x: ${res.at15x}" + (daysAt(1.5)?.let { " ($it)" } ?: ""))
                                appendLine("2.0x: ${res.at2x}" + (daysAt(2.0)?.let { " ($it)" } ?: ""))
                            }
                            clipboard.setText(AnnotatedString(plan.trim()))
                            viewModel.showToast(strings.copiedToast)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "نسخ الخطة" else "Copy Plan", fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { viewModel.openPlaylistInDownloader(studio.calcUrl) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.bg)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "تحميل القائمة" else "Download", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedRow(label: String, value: String, extraBadge: String? = null) {
    val colors = LocalNazzelColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!extraBadge.isNullOrBlank()) {
                Text(extraBadge, color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            LtrBox {
                Text(value, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun TranscriptToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings,
    isAr: Boolean
) {
    val colors = LocalNazzelColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var showFullText by remember(studio.transcriptResult) { mutableStateOf(false) }

    NazzelCard(elevated = true) {
        StudioUrlField(
            value = studio.transcriptUrl,
            onValueChange = viewModel::updateTranscriptUrl,
            placeholder = "https://youtube.com/watch?v=...",
            pasteLabel = strings.pasteBtn
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ar,en" to (if (isAr) "تلقائي (عربي + إنجليزي)" else "Auto (AR + EN)"),
                "ar" to (if (isAr) "عربي فقط" else "Arabic Only"),
                "en" to (if (isAr) "إنجليزي فقط" else "English Only")
            ).forEach { (code, label) ->
                FilterChip(
                    selected = studio.transcriptLang == code,
                    onClick = { viewModel.updateTranscriptLang(code) },
                    label = { Text(label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSoft,
                        selectedLabelColor = colors.accent,
                        containerColor = colors.inputBg,
                        labelColor = colors.text2
                    )
                )
            }
        }

        Button(
            onClick = { viewModel.runTranscriptExtractor() },
            enabled = studio.transcriptUrl.isNotBlank() && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.extractTranscriptBtn, fontWeight = FontWeight.Bold)
        }

        studio.transcriptResult?.let { res ->
            val wordCount = res.cleanText.split(Regex("\\s+")).count { it.isNotBlank() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isAr) "تم استخراج $wordCount كلمة (${res.language.uppercase()})"
                    else "Extracted $wordCount words (${res.language.uppercase()})",
                    color = colors.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, res.title)
                            putExtra(Intent.EXTRA_TEXT, res.cleanText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, res.title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(res.cleanText))
                        viewModel.showToast(strings.copiedToast)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.copyTextBtn, fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { viewModel.saveTranscriptFile(asSrt = false) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Text(strings.saveTxtBtn, fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { viewModel.saveTranscriptFile(asSrt = true) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Text(strings.saveSrtBtn, fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
            }

            val isTruncated = res.cleanText.length > 2500
            val displayedText = if (showFullText || !isTruncated) res.cleanText else res.cleanText.take(2500) + "..."
            Surface(
                color = colors.inputBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        displayedText,
                        color = colors.text2,
                        fontSize = 12.sp,
                        lineHeight = 20.sp
                    )
                    if (isTruncated) {
                        TextButton(
                            onClick = { showFullText = !showFullText },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                if (showFullText) (if (isAr) "إظهار جزء أقل" else "Show less")
                                else (if (isAr) "عرض النص كاملًا (${res.cleanText.length} حرف)" else "Show full text (${res.cleanText.length} chars)"),
                                color = colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverGrabberToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings,
    isAr: Boolean
) {
    val colors = LocalNazzelColors.current
    val ctx = LocalContext.current
    var imgResolution by remember(studio.coverImageUrl) { mutableStateOf<String?>(null) }

    NazzelCard(elevated = true) {
        StudioUrlField(
            value = studio.coverUrlInput,
            onValueChange = viewModel::updateCoverUrlInput,
            placeholder = "https://youtube.com/watch?v=...",
            pasteLabel = strings.pasteBtn
        )
        Button(
            onClick = { viewModel.fetchHdCover() },
            enabled = studio.coverUrlInput.isNotBlank() && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.fetchCoverBtn, fontWeight = FontWeight.Bold)
        }

        studio.coverImageUrl?.let { imgUrl ->
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(imgUrl)
                        .crossfade(280)
                        .build(),
                    contentDescription = studio.coverTitle,
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        val w = state.result.drawable.intrinsicWidth
                        val h = state.result.drawable.intrinsicHeight
                        if (w > 0 && h > 0) imgResolution = "${w}×${h}"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.inputBg)
                )
                imgResolution?.let { resLabel ->
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    ) {
                        LtrBox {
                            Text(
                                resLabel,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            Text(studio.coverTitle, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Button(
                onClick = { viewModel.saveHdCover() },
                enabled = !studio.busy,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.bg)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveCoverBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FfprobeToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings,
    isAr: Boolean,
    onConvertForWhatsApp: () -> Unit
) {
    val colors = LocalNazzelColors.current
    val clipboard = LocalClipboardManager.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.runFfprobeOnUri(uri)
    }

    NazzelCard(elevated = true) {
        Button(
            onClick = { picker.launch(arrayOf("video/*", "audio/*")) },
            enabled = !studio.busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.inspectFileBtn, fontWeight = FontWeight.Bold)
        }

        studio.probeResult?.let { res ->
            // WhatsApp compatibility indicator
            val compatColor = if (res.isWhatsAppCompatible) colors.success else Color(0xFFF59E0B)
            Surface(
                color = compatColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, compatColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (res.isWhatsAppCompatible) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = compatColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (res.isWhatsAppCompatible) {
                                if (isAr) "متوافق تمامًا مع واتساب وإنستجرام ✓" else "WhatsApp & Instagram Compatible ✓"
                            } else {
                                if (isAr) "قد لا يعمل على واتساب بدون تحويل" else "May not play in WhatsApp without conversion"
                            },
                            color = compatColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    if (!res.isWhatsAppCompatible && res.hasVideoStream && studio.probeUri != null) {
                        Button(
                            onClick = onConvertForWhatsApp,
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = compatColor, contentColor = Color.Black)
                        ) {
                            Text(
                                if (isAr) "حوّله لواتساب الآن (MP4)" else "Convert for WhatsApp Now",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        res.fileName,
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val report = buildString {
                                appendLine(res.fileName)
                                appendLine("Format: ${res.formatName}")
                                appendLine("Duration: ${StorageHelper.formatDuration(res.durationSec)}")
                                appendLine("Size: ${StorageHelper.formatBytes(res.sizeBytes)}")
                                res.bitRate?.let { appendLine("Bitrate: ${it / 1000} kbps") }
                                res.streams.forEach { s ->
                                    append("${s.codecType.uppercase()} ${s.codecName.uppercase()}")
                                    if (s.width != null && s.height != null) append(" ${s.width}x${s.height}")
                                    if (s.fps != null) append(" ${s.fps}fps")
                                    if (s.sampleRate != null) append(" ${s.sampleRate}Hz")
                                    appendLine()
                                }
                            }
                            clipboard.setText(AnnotatedString(report.trim()))
                            viewModel.showToast(strings.copiedToast)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    }
                }
                SpeedRow(if (isAr) "الصيغة" else "Format", res.formatName)
                SpeedRow(if (isAr) "المدة" else "Duration", StorageHelper.formatDuration(res.durationSec))
                SpeedRow(if (isAr) "الحجم" else "File Size", StorageHelper.formatBytes(res.sizeBytes))
                res.bitRate?.let { SpeedRow(if (isAr) "معدل البيانات" else "Bitrate", "${it / 1000} kbps") }

                Spacer(Modifier.height(4.dp))
                res.streams.forEach { s ->
                    val typeLabel = when (s.codecType.lowercase()) {
                        "video" -> if (isAr) "فيديو" else "VIDEO"
                        "audio" -> if (isAr) "صوت" else "AUDIO"
                        "subtitle" -> if (isAr) "ترجمة" else "SUBTITLE"
                        else -> s.codecType.uppercase()
                    }
                    val detail = buildString {
                        append("$typeLabel · ${s.codecName.uppercase()}")
                        if (s.width != null && s.height != null) append(" · ${s.width}×${s.height}")
                        if (s.fps != null) append(" · ${s.fps}fps")
                        if (s.sampleRate != null) append(" · ${s.sampleRate}Hz")
                        if (s.channels != null) append(" (${s.channels}ch)")
                    }
                    LtrBox {
                        Text(detail, color = colors.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
