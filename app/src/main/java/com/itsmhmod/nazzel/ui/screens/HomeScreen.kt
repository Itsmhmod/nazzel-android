package com.itsmhmod.nazzel.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.MediaInfo
import com.itsmhmod.nazzel.data.QualityPreset
import com.itsmhmod.nazzel.engine.ErrorActionType
import com.itsmhmod.nazzel.engine.FriendlyErrorMapper
import com.itsmhmod.nazzel.engine.StorageHelper
import com.itsmhmod.nazzel.ui.HomeUiState
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.AppleSegmentedControl
import com.itsmhmod.nazzel.ui.components.FriendlyErrorBanner
import com.itsmhmod.nazzel.ui.components.LtrBox
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.ShimmerAnalyzeSkeleton
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.components.platformAccentColor
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: NazzelViewModel,
    strings: Strings,
    language: AppLanguage
) {
    val colors = LocalNazzelColors.current
    val context = LocalContext.current
    val home by viewModel.homeState.collectAsState()
    val engine by viewModel.engineState.collectAsState()
    val history by viewModel.history.collectAsState()
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isAr = language == AppLanguage.ARABIC

    var showOptionsSheet by remember { mutableStateOf(false) }

    val info = home.mediaInfo
    val filteredPlaylistEntries = if (info != null && info.isPlaylist) {
        info.playlistEntries.filter {
            home.playlistSearch.isBlank() || it.title.contains(home.playlistSearch, ignoreCase = true)
        }.let { if (home.reversedOrder) it.reversed() else it }
    } else emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Calm Hero Headline (Open whitespace — zero boxy clutter!)
        item(key = "hero_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isAr) "نزّل أي فيديو أو صوت" else "Download any video or audio",
                    color = colors.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp
                )
                Text(
                    text = if (isAr) "يوتيوب · تيك توك · إنستجرام · فيسبوك · X · +1,000 موقع" else "YouTube · TikTok · Instagram · Facebook · X · 1,000+ sites",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }

        // 2. Unified Sleek URL Input (Strict LTR for URLs!) + Primary Actions
        item(key = "url_input_section") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LtrBox(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = home.urlInput,
                        onValueChange = viewModel::updateUrlInput,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "https://youtube.com/watch?v=...",
                                color = colors.muted.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text,
                            cursorColor = colors.accent
                        ),
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = null,
                                tint = if (home.urlInput.isNotBlank()) colors.accent else colors.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                if (home.urlInput.isNotEmpty() || home.mediaInfo != null) {
                                    IconButton(
                                        onClick = { viewModel.clearUrlInput() },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Clear, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .bounceClick {
                                            val text = clipboard.getText()?.text.orEmpty()
                                            if (text.isNotBlank()) {
                                                keyboard?.hide()
                                                viewModel.handleSharedText(text)
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.accentSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentPaste, contentDescription = strings.pasteBtn, tint = colors.accent, modifier = Modifier.size(15.dp))
                                        Text(strings.pasteBtn, color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboard?.hide()
                            viewModel.analyzeCurrentUrl()
                        })
                    )
                }

                // Clean 2-Button Row: Analyze | Quick Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            keyboard?.hide()
                            viewModel.analyzeCurrentUrl()
                        },
                        enabled = !home.analyzing && home.urlInput.isNotBlank() && engine.initialized && home.batchUrls.size < 2,
                        modifier = Modifier.weight(1.15f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(15.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.ctaBg,
                            contentColor = colors.ctaText
                        )
                    ) {
                        if (home.analyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                strokeWidth = 2.dp,
                                color = colors.ctaText
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(strings.analyzing, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.analyzeBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .bounceClick(enabled = !home.analyzing && home.urlInput.isNotBlank() && engine.initialized) {
                                keyboard?.hide()
                                viewModel.quickDownloadCurrentUrl()
                            },
                        shape = RoundedCornerShape(15.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.borderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                strings.quickDownloadBtn,
                                color = if (home.urlInput.isNotBlank()) colors.text else colors.muted,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Calm Tappable Quality & Options Pill + .txt Batch Import
                val txtImportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) viewModel.importUrlsFromTxtUri(uri)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.bounceClick { showOptionsSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${if (isAr) home.selectedQuality.labelAr else home.selectedQuality.labelEn} ▾",
                                    color = colors.text2,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.bounceClick { txtImportLauncher.launch(arrayOf("text/plain")) },
                            shape = RoundedCornerShape(999.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                text = if (isAr) "+ ملف روابط" else "+ .txt",
                                color = colors.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    val activeFlags = listOfNotNull(
                        if (home.preferH264Compat && !home.selectedQuality.isAudio) "H.264" else null,
                        if (home.sponsorBlock) (if (isAr) "تخطي" else "Skip") else null,
                        if (home.embedSubtitles) (if (isAr) "ترجمة" else "Subs") else null
                    )
                    if (activeFlags.isNotEmpty()) {
                        LtrBox {
                            Text(
                                text = activeFlags.joinToString(" · "),
                                color = colors.success,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Duplicate Download Guard Banner
                val duplicateItem = remember(home.urlInput, history) {
                    viewModel.findDuplicateHistoryItem(home.urlInput)
                }
                AnimatedVisibility(
                    visible = duplicateItem != null && home.batchUrls.size < 2,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    duplicateItem?.let { dup ->
                        Surface(
                            color = colors.warningSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isAr) "تم تحميل هذا الرابط سابقًا" else "Already downloaded previously",
                                        color = colors.warning,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        dup.title,
                                        color = colors.text2,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val ok = dup.uriString?.let { StorageHelper.openMediaUri(context, it, dup.mimeType) } ?: false
                                        if (!ok) {
                                            viewModel.showToast(
                                                if (isAr) "الملف لم يعد موجودًا على جهازك" else "File is no longer on your device"
                                            )
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(strings.openFile, color = colors.warning, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Friendly Translated Error Card (replaces raw red terminal stderr!)
                AnimatedVisibility(
                    visible = home.analyzeError != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val friendly = FriendlyErrorMapper.map(home.analyzeError, language)
                    FriendlyErrorBanner(
                        error = friendly,
                        isArabic = isAr,
                        onAction = when (friendly.actionType) {
                            ErrorActionType.UPDATE_ENGINE -> ({ viewModel.updateYtDlpEngine() })
                            ErrorActionType.RETRY -> ({ viewModel.analyzeCurrentUrl() })
                            ErrorActionType.NONE -> null
                        }
                    )
                }
            }
        }

        // 3. Result Area: Shimmer / Batch Multi-URL / Single Video / Flat Playlist / Recent Downloads or Clean Guide
        when {
            home.analyzing -> {
                item(key = "shimmer_loading") {
                    ShimmerAnalyzeSkeleton()
                }
            }
            home.batchUrls.size >= 2 -> {
                item(key = "batch_urls_card") {
                    BatchUrlsCard(
                        urls = home.batchUrls,
                        selectedQuality = home.selectedQuality,
                        isAr = isAr,
                        onRemove = viewModel::removeBatchUrl,
                        onClear = viewModel::clearUrlInput,
                        onDownloadAll = viewModel::enqueueBatchUrls
                    )
                }
            }
            info != null && !info.isPlaylist -> {
                item(key = "single_${info.id}") {
                    SingleMediaResultCard(
                        info = info,
                        home = home,
                        strings = strings,
                        language = language,
                        viewModel = viewModel
                    )
                }
            }
            info != null && info.isPlaylist -> {
                item(key = "playlist_header_${info.id}") {
                    PlaylistControlsCard(info = info, home = home, strings = strings, viewModel = viewModel)
                }
                items(filteredPlaylistEntries, key = { "pl_${it.index}_${it.id}" }) { entry ->
                    val checked = entry.id in home.selectedEntryIds
                    Surface(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.togglePlaylistEntry(entry.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) colors.accentSoft.copy(alpha = 0.45f) else colors.surface,
                        border = BorderStroke(1.dp, if (checked) colors.accent.copy(alpha = 0.45f) else colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (checked) colors.accent else colors.muted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(String.format("%02d", entry.index), color = colors.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(entry.title, color = colors.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (entry.durationSec != null && entry.durationSec > 0) {
                                LtrBox {
                                    Text(StorageHelper.formatDuration(entry.durationSec), color = colors.muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
            history.isNotEmpty() -> {
                // Show recent saved files directly on Home for instant access
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isAr) "أحدث التحميلات" else "Recent Downloads",
                            color = colors.text2,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        TextButton(onClick = { viewModel.selectTab(1) }) {
                            Text(if (isAr) "عرض الكل" else "See all", color = colors.accent, fontSize = 12.sp)
                        }
                    }
                }
                items(history.take(3), key = { "rec_${it.id}" }) { item ->
                    Surface(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surface2),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!item.thumbnail.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(item.thumbnail)
                                            .crossfade(260)
                                            .build(),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                LtrBox {
                                    Text("${item.formatLabel} · ${StorageHelper.formatBytes(item.fileSizeBytes)}", color = colors.muted, fontSize = 11.sp)
                                }
                            }
                            if (item.uriString != null) {
                                IconButton(
                                    onClick = {
                                        if (!StorageHelper.openMediaUri(context, item.uriString, item.mimeType)) {
                                            viewModel.showToast(
                                                if (isAr) "الملف لم يعد موجودًا على جهازك" else "File is no longer on your device"
                                            )
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = strings.openFile, tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (!StorageHelper.shareMediaUri(context, item.uriString, item.mimeType, item.title)) {
                                            viewModel.showToast(
                                                if (isAr) "الملف لم يعد موجودًا على جهازك" else "File is no longer on your device"
                                            )
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = strings.shareFile, tint = colors.text2, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                // Clean, quiet 1-time Quick Share onboarding card
                item(key = "share_tip") {
                    val settings by viewModel.settings.collectAsState()
                    AnimatedVisibility(visible = !settings.hasSeenQuickShareTip) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.28f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(strings.shareTipTitle, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(strings.shareTipBody, color = colors.muted, fontSize = 12.sp, lineHeight = 19.sp)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { viewModel.dismissQuickShareTip() }) {
                                        Text(
                                            if (isAr) "فهمت" else "Got it",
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
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    // Apple-style Quick Options Bottom Sheet (Quality + Automation without cluttering Home!)
    if (showOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.text
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    if (isAr) "إعدادات التحميل السريع" else "Quick Download Options",
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )

                Text(strings.qualityLabel, color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QualityPreset.entries.forEach { preset ->
                        val selected = home.selectedQuality == preset
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectQuality(preset) },
                            label = {
                                Text(
                                    if (isAr) preset.labelAr else preset.labelEn,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accent,
                                containerColor = colors.inputBg,
                                labelColor = colors.text2
                            )
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SheetToggleRow(
                        if (isAr) "توافق واتساب وإنستجرام (H.264 MP4)" else "WhatsApp & Instagram Compatibility (H.264)",
                        home.preferH264Compat,
                        viewModel::togglePreferH264Compat
                    )
                    SheetToggleRow(strings.sponsorBlock, home.sponsorBlock, viewModel::toggleSponsorBlock)
                    SheetToggleRow(strings.embedSubtitles, home.embedSubtitles, viewModel::toggleEmbedSubtitles)
                }

                Button(
                    onClick = { showOptionsSheet = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
                ) {
                    Text(if (isAr) "تم" else "Done", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BatchUrlsCard(
    urls: List<String>,
    selectedQuality: QualityPreset,
    isAr: Boolean,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onDownloadAll: () -> Unit
) {
    val colors = LocalNazzelColors.current
    NazzelCard(elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        if (isAr) "تحميل جماعي (${urls.size} روابط)" else "Batch Download (${urls.size} links)",
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        if (isAr) "سيتم إضافتهم للطابور بجودة ${selectedQuality.labelAr}" else "All links will queue at ${selectedQuality.labelEn}",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
            }
            TextButton(onClick = onClear) {
                Text(if (isAr) "مسح" else "Clear", color = colors.muted, fontSize = 12.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            urls.forEachIndexed { idx, link ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(11.dp),
                    color = colors.inputBg,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            String.format("%02d", idx + 1),
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        LtrBox(modifier = Modifier.weight(1f)) {
                            Text(
                                link,
                                color = colors.text2,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onRemove(link) },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, tint = colors.muted, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        Button(
            onClick = onDownloadAll,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (isAr) "تحميل الكل (${urls.size}) · ${selectedQuality.shortTag}" else "Download All (${urls.size}) · ${selectedQuality.shortTag}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun SheetToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalNazzelColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.text2, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.ctaText, checkedTrackColor = colors.accent)
        )
    }
}

@Composable
private fun SingleMediaResultCard(
    info: MediaInfo,
    home: HomeUiState,
    strings: Strings,
    language: AppLanguage,
    viewModel: NazzelViewModel
) {
    val colors = LocalNazzelColors.current
    val isAr = language == AppLanguage.ARABIC
    var modeTab by remember(info.id) { mutableIntStateOf(if (home.selectedQuality.isAudio) 1 else 0) }
    var showAdvanced by remember(info.id) { mutableStateOf(false) }

    val videoPresets = QualityPreset.entries.filter { !it.isAudio }
    val audioPresets = QualityPreset.entries.filter { it.isAudio }
    val videoFormats = info.formats.filter { !it.isAudioOnly }
    val audioFormats = info.formats.filter { it.isAudioOnly }

    NazzelCard(elevated = true) {
        // Crisp 16:9 Thumbnail with smooth crossfade & platform-authentic accent badge
        if (!info.thumbnail.isNullOrBlank()) {
            val ctx = LocalContext.current
            val platformColor = platformAccentColor(info.extractor)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.inputBg)
                    .border(1.dp, platformColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(info.thumbnail)
                        .crossfade(280)
                        .build(),
                    contentDescription = info.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, platformColor.copy(alpha = 0.45f))
                    ) {
                        Text(info.extractor, color = platformColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    if (info.durationSec != null && info.durationSec > 0) {
                        Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(8.dp)) {
                            LtrBox {
                                Text(StorageHelper.formatDuration(info.durationSec), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(info.title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (info.uploader.isNotBlank()) {
                Text(info.uploader, color = colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // Editable Custom Filename before Download (with 1-tap hashtag cleaner)
            OutlinedTextField(
                value = home.customTitle,
                onValueChange = viewModel::updateCustomTitle,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (isAr) "اسم الملف عند الحفظ" else "Save filename", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.inputBg,
                    unfocusedContainerColor = colors.inputBg,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text
                ),
                leadingIcon = {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.muted, modifier = Modifier.size(16.dp))
                },
                trailingIcon = {
                    if (home.customTitle.contains("#")) {
                        Surface(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .bounceClick { viewModel.cleanCustomTitleHashtags() },
                            shape = RoundedCornerShape(8.dp),
                            color = colors.accentSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                                Text(if (isAr) "تنظيف #" else "Clean #", color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            )
        }

        // Apple Segmented Control: Video vs Audio
        AppleSegmentedControl(
            options = listOf(if (isAr) "فيديو" else "Video", if (isAr) "صوت فقط" else "Audio Only"),
            selectedIndex = modeTab,
            onSelect = { idx ->
                modeTab = idx
                if (idx == 1 && !home.selectedQuality.isAudio) {
                    viewModel.selectQuality(QualityPreset.AUDIO_MP3)
                } else if (idx == 0 && home.selectedQuality.isAudio) {
                    viewModel.selectQuality(QualityPreset.Q1080)
                }
            }
        )

        // Quality / Detected Format Pills for selected mode
        if (modeTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (videoFormats.isNotEmpty()) {
                    FilterChip(
                        selected = home.selectedFormatId == null,
                        onClick = { viewModel.selectSpecificFormat(null) },
                        label = { Text(if (isAr) "تلقائي (${home.selectedQuality.shortTag})" else "Auto (${home.selectedQuality.shortTag})", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accentSoft, selectedLabelColor = colors.accent, selectedLeadingIconColor = colors.accent, containerColor = colors.inputBg, labelColor = colors.text2)
                    )
                    videoFormats.forEach { fmt ->
                        val sizeText = StorageHelper.formatBytes(fmt.filesizeBytes)
                        val selected = home.selectedFormatId == fmt.formatId
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectSpecificFormat(fmt.formatId) },
                            label = {
                                LtrBox {
                                    Text(if (sizeText != "—") "${fmt.label} · $sizeText" else fmt.label, fontSize = 11.sp, maxLines = 1, softWrap = false)
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accentSoft, selectedLabelColor = colors.accent, containerColor = colors.inputBg, labelColor = colors.text2)
                        )
                    }
                } else {
                    videoPresets.forEach { preset ->
                        val selected = home.selectedQuality == preset && home.selectedFormatId == null
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectQuality(preset) },
                            label = { Text(if (isAr) preset.labelAr else preset.labelEn, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accentSoft, selectedLabelColor = colors.accent, containerColor = colors.inputBg, labelColor = colors.text2)
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                audioPresets.forEach { preset ->
                    val selected = home.selectedQuality == preset && home.selectedFormatId == null
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectQuality(preset) },
                        label = { Text(if (isAr) preset.labelAr else preset.labelEn, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                        leadingIcon = { Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accentSoft, selectedLabelColor = colors.accent, selectedLeadingIconColor = colors.accent, containerColor = colors.inputBg, labelColor = colors.text2)
                    )
                }
                audioFormats.forEach { fmt ->
                    val sizeText = StorageHelper.formatBytes(fmt.filesizeBytes)
                    val selected = home.selectedFormatId == fmt.formatId
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectSpecificFormat(fmt.formatId) },
                        label = {
                            LtrBox {
                                Text(if (sizeText != "—") "${fmt.label} · $sizeText" else fmt.label, fontSize = 11.sp, maxLines = 1, softWrap = false)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accentSoft, selectedLabelColor = colors.accent, containerColor = colors.inputBg, labelColor = colors.text2)
                    )
                }
            }
        }

        // Collapsible Advanced Row (clean & calm by default)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showAdvanced = !showAdvanced }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isAr) "خيارات إضافية (تخطي الإعلانات، الترجمة، الفصول)" else "Advanced options (SponsorBlock, Subtitles, Chapters)",
                color = colors.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Icon(
                if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = showAdvanced) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isAr) "تحميل جزء معين من الفيديو (اختياري)" else "Online Clip Trim (optional — downloads only this segment)",
                    color = colors.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                LtrBox(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = home.clipStart,
                            onValueChange = viewModel::updateClipStart,
                            label = { Text(if (isAr) "من (00:10)" else "Start (00:10)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = home.clipEnd,
                            onValueChange = viewModel::updateClipEnd,
                            label = { Text(if (isAr) "إلى (01:00)" else "End (01:00)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
                SheetToggleRow(strings.sponsorBlock, home.sponsorBlock, viewModel::toggleSponsorBlock)
                if (modeTab == 0) {
                    SheetToggleRow(strings.embedSubtitles, home.embedSubtitles, viewModel::toggleEmbedSubtitles)
                }
                SheetToggleRow(strings.splitChapters, home.splitChapters, viewModel::toggleSplitChapters)
            }
        }

        Button(
            onClick = { viewModel.enqueueAnalyzedMedia() },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.downloadNowBtn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PlaylistControlsCard(
    info: MediaInfo,
    home: HomeUiState,
    strings: Strings,
    viewModel: NazzelViewModel
) {
    val colors = LocalNazzelColors.current
    val selectedCount = home.selectedEntryIds.size
    val folderPreview = if (home.numberedFolders) {
        "Downloads/Nazzel/${StorageHelper.sanitizeFileName(info.title, "Playlist")}/01 - ..."
    } else {
        "Downloads/Nazzel/..."
    }

    NazzelCard(elevated = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(info.title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${strings.playlistDetected} · ${info.playlistEntries.size} ${strings.videosCount} · ${StorageHelper.formatDuration(info.durationSec)}",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.inputBg)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(strings.numberedFolders, color = colors.text2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LtrBox {
                    Text(folderPreview, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Switch(
                checked = home.numberedFolders,
                onCheckedChange = viewModel::toggleNumberedFolders,
                colors = SwitchDefaults.colors(checkedThumbColor = colors.ctaText, checkedTrackColor = colors.accent)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = home.rangeFrom,
                onValueChange = viewModel::updateRangeFrom,
                label = { Text(strings.rangeFrom, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = home.rangeTo,
                onValueChange = viewModel::updateRangeTo,
                label = { Text(strings.rangeTo, fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedButton(
                onClick = viewModel::applyPlaylistRange,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 52.dp),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Text(strings.applyRange, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
        }

        OutlinedTextField(
            value = home.playlistSearch,
            onValueChange = viewModel::updatePlaylistSearch,
            placeholder = { Text(strings.searchPlaylist, fontSize = 12.sp, color = colors.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp)) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = viewModel::selectAllPlaylistEntries, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                Text(strings.selectAll, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = viewModel::invertPlaylistSelection, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                Text(strings.invertSelection, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = viewModel::toggleReversePlaylistOrder, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(strings.reverseOrder, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }

        Button(
            onClick = { viewModel.enqueueAnalyzedMedia() },
            enabled = selectedCount > 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("${strings.addSelectedToQueue} ($selectedCount)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
