package com.itsmhmod.nazzel.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.StudioOperation
import com.itsmhmod.nazzel.engine.SavedPublicFile
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.StudioUiState
import com.itsmhmod.nazzel.ui.components.LtrBox
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

private enum class ActiveStudioTool {
    CONVERTER, MERGER, PLAYLIST_CALC, TRANSCRIPT, COVER, FFPROBE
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
    var activeTool by rememberSaveable { mutableStateOf<ActiveStudioTool?>(null) }

    val tiles = listOf(
        StudioTileSpec(ActiveStudioTool.CONVERTER, strings.toolConverter, strings.toolConverterDesc, "100% Offline", Icons.Rounded.Transform, Color(0xFFF59E0B)),
        StudioTileSpec(ActiveStudioTool.MERGER, strings.toolMerger, strings.toolMergerDesc, "100% Offline", Icons.Rounded.Merge, Color(0xFF10B981)),
        StudioTileSpec(ActiveStudioTool.PLAYLIST_CALC, strings.toolPlaylistCalc, strings.toolPlaylistCalcDesc, "Online", Icons.Rounded.Calculate, Color(0xFF38BDF8)),
        StudioTileSpec(ActiveStudioTool.TRANSCRIPT, strings.toolTranscript, strings.toolTranscriptDesc, "SRT / TXT", Icons.Rounded.Description, Color(0xFFA855F7)),
        StudioTileSpec(ActiveStudioTool.COVER, strings.toolCover, strings.toolCoverDesc, "HD Art", Icons.Rounded.Image, Color(0xFFF43F5E)),
        StudioTileSpec(ActiveStudioTool.FFPROBE, strings.toolProbe, strings.toolProbeDesc, "100% Offline", Icons.Rounded.Info, Color(0xFF6366F1))
    )

    AnimatedContent(
        targetState = activeTool,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220)))
                .togetherWith(fadeOut(tween(150)))
        },
        label = "studioToolTransition"
    ) { currentTool ->
        if (currentTool == null) {
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth < 340.dp -> 1
                    maxWidth < 700.dp -> 2
                    else -> 3
                }
                val rows = tiles.chunked(columns)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.studioTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 19.sp)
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
                                    StudioGridTile(
                                        title = spec.title,
                                        desc = spec.desc,
                                        badge = spec.badge,
                                        icon = spec.icon,
                                        tileAccent = spec.accent,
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
            androidx.activity.compose.BackHandler(enabled = true) {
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
                        ActiveStudioTool.MERGER -> MergerToolPanel(viewModel, studio, strings)
                        ActiveStudioTool.PLAYLIST_CALC -> PlaylistCalcToolPanel(viewModel, studio, strings)
                        ActiveStudioTool.TRANSCRIPT -> TranscriptToolPanel(viewModel, studio, strings)
                        ActiveStudioTool.COVER -> CoverGrabberToolPanel(viewModel, studio, strings)
                        ActiveStudioTool.FFPROBE -> FfprobeToolPanel(viewModel, studio, strings)
                    }
                }

                if (studio.busy) {
                    item {
                        NazzelCard(accentGlow = true) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.processingOffline, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    if (studio.statusText.isNotBlank()) {
                                        LtrBox {
                                            Text(studio.statusText, color = colors.muted, fontSize = 11.sp)
                                        }
                                    }
                                }
                                if (studio.progress in 0.01f..1f) {
                                    Text(
                                        "${(studio.progress * 100).toInt()}%",
                                        color = colors.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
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
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { studio.progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                    color = colors.accent,
                                    trackColor = colors.surface2
                                )
                            } else {
                                androidx.compose.material3.LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                    color = colors.accent,
                                    trackColor = colors.surface2
                                )
                            }
                        }
                    }
                }

                if (studio.error != null) {
                    item {
                        val friendly = com.itsmhmod.nazzel.engine.FriendlyErrorMapper.map(studio.error, language)
                        com.itsmhmod.nazzel.ui.components.FriendlyErrorBanner(
                            error = friendly,
                            isArabic = language == AppLanguage.ARABIC,
                            onAction = if (friendly.actionType == com.itsmhmod.nazzel.engine.ErrorActionType.UPDATE_ENGINE) {
                                { viewModel.updateYtDlpEngine() }
                            } else null
                        )
                    }
                }

                if (studio.lastSavedFile != null) {
                    item {
                        SavedOutputBanner(
                            saved = studio.lastSavedFile!!,
                            originalBytes = studio.lastOriginalBytes,
                            isArabic = language == AppLanguage.ARABIC,
                            strings = strings
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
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
            .bounceClick(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface.copy(alpha = 0.94f),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                colors = listOf(tileAccent.copy(alpha = 0.42f), colors.border)
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
    strings: Strings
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
            Text(
                "${strings.outputSavedTo}: ${saved.displayPath} (${StorageHelper.formatBytes(saved.fileSizeBytes)})",
                color = colors.text2,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { StorageHelper.openMediaUri(context, saved.uriString, saved.mimeType) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openFile, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { StorageHelper.shareMediaUri(context, saved.uriString, saved.mimeType, saved.fileName) },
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
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.pickConverterFile(uri)
    }

    NazzelCard(elevated = true) {
        OutlinedButton(
            onClick = { filePicker.launch("*/*") },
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

        // Operation Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioOperation.entries.forEach { op ->
                val selected = studio.converterOperation == op
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.setConverterOperation(op) },
                    label = { Text(if (language == AppLanguage.ARABIC) op.titleAr else op.titleEn, fontSize = 12.sp) },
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
            if (language == AppLanguage.ARABIC) studio.converterOperation.subtitleAr else studio.converterOperation.subtitleEn,
            color = colors.muted,
            fontSize = 12.sp
        )

        if (studio.converterOperation == StudioOperation.TARGET_SIZE) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("8" to "Discord 8MB", "16" to "WhatsApp 16MB", "25" to "Email 25MB").forEach { (mb, label) ->
                    FilterChip(
                        selected = studio.targetMbInput == mb,
                        onClick = { viewModel.setTargetMb(mb) },
                        label = { Text(label, fontSize = 11.sp) }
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
                shape = RoundedCornerShape(10.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = studio.trimStartInput,
                onValueChange = viewModel::setTrimStart,
                label = { Text(strings.trimStartOptional, fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = studio.trimEndInput,
                onValueChange = viewModel::setTrimEnd,
                label = { Text(strings.trimEndOptional, fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
        }

        Button(
            onClick = { viewModel.runFfmpegConverter() },
            enabled = studio.converterUri != null && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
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
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) viewModel.pickMergeFiles(uris)
    }

    NazzelCard(elevated = true) {
        OutlinedButton(
            onClick = { multiPicker.launch("video/*") },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.accent)
            Spacer(Modifier.width(8.dp))
            Text(strings.pickVideosToMerge, fontSize = 13.sp)
        }

        if (studio.mergeNames.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                studio.mergeNames.forEachIndexed { idx, name ->
                    Text("${idx + 1}. $name", color = colors.text2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Button(
            onClick = { viewModel.runLosslessMerge() },
            enabled = studio.mergeUris.size >= 2 && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text("${strings.runTool} (${studio.mergeUris.size})", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PlaylistCalcToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    NazzelCard(elevated = true) {
        OutlinedTextField(
            value = studio.calcUrl,
            onValueChange = viewModel::updateCalcUrl,
            placeholder = { Text(strings.urlPlaceholder, fontSize = 12.sp, color = colors.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = studio.calcFrom,
                onValueChange = viewModel::updateCalcFrom,
                label = { Text(strings.rangeFrom, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = studio.calcTo,
                onValueChange = viewModel::updateCalcTo,
                label = { Text(strings.rangeTo, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = studio.calcDailyMinutes,
                onValueChange = viewModel::updateCalcDaily,
                label = { Text("Min/day", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1.2f),
                shape = RoundedCornerShape(10.dp)
            )
        }
        Button(
            onClick = { viewModel.runPlaylistCalculator() },
            enabled = studio.calcUrl.isNotBlank() && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.calculateBtn, fontWeight = FontWeight.Bold)
        }

        studio.calcResult?.let { res ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("${res.title} (${res.count} videos)", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                SpeedRow("1.0x", res.at1x)
                SpeedRow("1.25x", res.at125x)
                SpeedRow("1.5x", res.at15x)
                SpeedRow("1.75x", res.at175x)
                SpeedRow("2.0x", res.at2x)
                if (res.finishDays != null) {
                    Text(
                        "Finish in ~${res.finishDays} days at ${studio.calcDailyMinutes} min/day",
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedRow(speed: String, duration: String) {
    val colors = LocalNazzelColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(speed, color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(duration, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun TranscriptToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    val clipboard = LocalClipboardManager.current

    NazzelCard(elevated = true) {
        OutlinedTextField(
            value = studio.transcriptUrl,
            onValueChange = viewModel::updateTranscriptUrl,
            placeholder = { Text(strings.urlPlaceholder, fontSize = 12.sp, color = colors.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )
        Button(
            onClick = { viewModel.runTranscriptExtractor() },
            enabled = studio.transcriptUrl.isNotBlank() && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.extractTranscriptBtn, fontWeight = FontWeight.Bold)
        }

        studio.transcriptResult?.let { res ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(res.cleanText))
                        viewModel.showToast(strings.copiedToast)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.copyTextBtn, fontSize = 11.sp)
                }
                OutlinedButton(onClick = { viewModel.saveTranscriptFile(asSrt = false) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text(strings.saveTxtBtn, fontSize = 11.sp)
                }
                OutlinedButton(onClick = { viewModel.saveTranscriptFile(asSrt = true) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text(strings.saveSrtBtn, fontSize = 11.sp)
                }
            }

            Surface(
                color = colors.inputBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    res.cleanText.take(2500),
                    color = colors.text2,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun CoverGrabberToolPanel(
    viewModel: NazzelViewModel,
    studio: StudioUiState,
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    NazzelCard(elevated = true) {
        OutlinedTextField(
            value = studio.coverUrlInput,
            onValueChange = viewModel::updateCoverUrlInput,
            placeholder = { Text(strings.urlPlaceholder, fontSize = 12.sp, color = colors.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )
        Button(
            onClick = { viewModel.fetchHdCover() },
            enabled = studio.coverUrlInput.isNotBlank() && !studio.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Text(strings.fetchCoverBtn, fontWeight = FontWeight.Bold)
        }

        studio.coverImageUrl?.let { imgUrl ->
            AsyncImage(
                model = imgUrl,
                contentDescription = studio.coverTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.inputBg)
            )
            Text(studio.coverTitle, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Button(
                onClick = { viewModel.saveHdCover() },
                enabled = !studio.busy,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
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
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.runFfprobeOnUri(uri)
    }

    NazzelCard(elevated = true) {
        Button(
            onClick = { picker.launch("*/*") },
            enabled = !studio.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.inspectFileBtn, fontWeight = FontWeight.Bold)
        }

        studio.probeResult?.let { res ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(res.fileName, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                SpeedRow("Container", res.formatName)
                SpeedRow("Duration", StorageHelper.formatDuration(res.durationSec))
                SpeedRow("File Size", StorageHelper.formatBytes(res.sizeBytes))
                res.bitRate?.let { SpeedRow("Bitrate", "${it / 1000} kbps") }

                Spacer(Modifier.height(4.dp))
                res.streams.forEach { s ->
                    val detail = buildString {
                        append("#${s.index} ${s.codecType.uppercase()} · ${s.codecName}")
                        if (s.width != null && s.height != null) append(" · ${s.width}x${s.height}")
                        if (s.sampleRate != null) append(" · ${s.sampleRate}Hz")
                        if (s.channels != null) append(" (${s.channels}ch)")
                    }
                    Text(detail, color = colors.accent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
