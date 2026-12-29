package com.itsmhmod.nazzel

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.DownloadRequestConfig
import com.itsmhmod.nazzel.data.QualityPreset
import com.itsmhmod.nazzel.ui.components.LtrBox
import com.itsmhmod.nazzel.ui.components.NazzelBrandMark
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors
import com.itsmhmod.nazzel.ui.theme.NazzelTheme

/**
 * Floating translucent Bottom Sheet overlay that appears directly over YouTube, TikTok, Instagram, or X
 * when the user taps Share -> Nazzel, letting them download in 1 tap without leaving their app.
 */
class QuickShareActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val rawText = intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val extractedUrl = Regex("https?://\\S+").find(rawText)?.value?.trimEnd('.', ',', ')', ']', '"', '\'')
            ?: rawText.trim()

        if (extractedUrl.isBlank()) {
            finish()
            return
        }

        val app = application as NazzelApp

        setContent {
            val settings by app.queueCoordinator.settings.collectAsState()
            NazzelTheme(appTheme = settings.theme, language = settings.language) {
                QuickShareSheetContent(
                    url = extractedUrl,
                    defaultPreset = settings.defaultQuality,
                    isArabic = settings.language == AppLanguage.ARABIC,
                    onDismiss = { finish() },
                    onOpenFullApp = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                action = Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, extractedUrl)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                        )
                        finish()
                    },
                    onQuickDownload = { preset, clipStart, clipEnd ->
                        val cfg = DownloadRequestConfig(
                            url = extractedUrl,
                            title = extractedUrl.substringAfter("://").take(50),
                            thumbnail = null,
                            qualityPreset = preset,
                            preferH264Compat = settings.preferH264Compat,
                            sponsorBlock = settings.sponsorBlock,
                            embedSubtitles = settings.embedSubtitles,
                            splitChapters = false,
                            clipStart = clipStart.ifBlank { null },
                            clipEnd = clipEnd.ifBlank { null }
                        )
                        app.queueCoordinator.enqueue(listOf(cfg))
                        val toastText = if (settings.language == AppLanguage.ARABIC) {
                            "جاري التحميل في الخلفية (${preset.shortTag})..."
                        } else {
                            "Downloading in background (${preset.shortTag})..."
                        }
                        Toast.makeText(this, toastText, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickShareSheetContent(
    url: String,
    defaultPreset: QualityPreset,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onOpenFullApp: () -> Unit,
    onQuickDownload: (QualityPreset, String, String) -> Unit
) {
    val colors = LocalNazzelColors.current
    var selectedPreset by remember { mutableStateOf(defaultPreset) }
    var showClipTrim by remember { mutableStateOf(false) }
    var clipStart by remember { mutableStateOf("") }
    var clipEnd by remember { mutableStateOf("") }

    val quickPresets = listOf(
        QualityPreset.BEST,
        QualityPreset.Q1080,
        QualityPreset.Q720,
        QualityPreset.AUDIO_MP3,
        QualityPreset.AUDIO_M4A
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.borderStrong)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.borderStrong)
                        .align(Alignment.CenterHorizontally)
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NazzelBrandMark(size = 32.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isArabic) "تحميل سريع عبر نزّل" else "Quick Download with Nazzel",
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        LtrBox {
                            Text(
                                url,
                                color = colors.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                    }
                }

                // 1-Tap Quality Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val selected = selectedPreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPreset = preset },
                            label = { Text(if (isArabic) preset.labelAr else preset.labelEn, fontSize = 12.sp, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(
                                    if (preset.isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accent,
                                selectedLeadingIconColor = colors.accent,
                                containerColor = colors.inputBg,
                                labelColor = colors.text2
                            )
                        )
                    }
                }

                // Optional Clip Trim toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showClipTrim = !showClipTrim }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(
                        if (isArabic) "قص جزء محدد أونلاين (اختياري)" else "Download specific clip (optional)",
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showClipTrim) {
                    LtrBox(modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = clipStart,
                                onValueChange = { clipStart = it },
                                label = { Text(if (isArabic) "من (00:10)" else "Start (00:10)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = clipEnd,
                                onValueChange = { clipEnd = it },
                                label = { Text(if (isArabic) "إلى (01:00)" else "End (01:00)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                // Actions: Background Download OR Open Full App
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onQuickDownload(selectedPreset, clipStart, clipEnd) },
                        modifier = Modifier.weight(1.3f).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isArabic) "تحميل في الخلفية" else "Download Now",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenFullApp,
                        modifier = Modifier.weight(0.9f).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        border = BorderStroke(1.dp, colors.borderStrong)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isArabic) "التفاصيل" else "Full App",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
