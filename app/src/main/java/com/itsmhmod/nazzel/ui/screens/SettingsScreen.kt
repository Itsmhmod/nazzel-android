package com.itsmhmod.nazzel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itsmhmod.nazzel.BuildConfig
import com.itsmhmod.nazzel.data.AppLanguage
import com.itsmhmod.nazzel.data.AppTheme
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.AppleSegmentedControl
import com.itsmhmod.nazzel.ui.components.LtrBox
import com.itsmhmod.nazzel.ui.components.NazzelCard
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.components.bounceClick
import com.itsmhmod.nazzel.ui.i18n.Strings
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors

@Composable
fun SettingsScreen(
    viewModel: NazzelViewModel,
    strings: Strings
) {
    val colors = LocalNazzelColors.current
    val settings by viewModel.settings.collectAsState()
    val engine by viewModel.engineState.collectAsState()
    val isAr = settings.language == AppLanguage.ARABIC

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(strings.settingsTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }

        // 1. Appearance & Language (Apple Grouped)
        item {
            SectionLabel(if (isAr) "المظهر واللغة" else "APPEARANCE & LANGUAGE")
            Spacer(Modifier.height(6.dp))
            NazzelCard(elevated = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeOptionCard(
                        name = "Obsidian",
                        bgPreview = Color(0xFF070709),
                        surfacePreview = Color(0xFF1A1A20),
                        accentPreview = Color(0xFF38BDF8),
                        selected = settings.theme == AppTheme.OBSIDIAN,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(AppTheme.OBSIDIAN) }
                    )
                    ThemeOptionCard(
                        name = "Midnight",
                        bgPreview = Color(0xFF090E1A),
                        surfacePreview = Color(0xFF19253D),
                        accentPreview = Color(0xFF38BDF8),
                        selected = settings.theme == AppTheme.MIDNIGHT,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(AppTheme.MIDNIGHT) }
                    )
                    ThemeOptionCard(
                        name = "Snow",
                        bgPreview = Color(0xFFF2F2F7),
                        surfacePreview = Color(0xFFFFFFFF),
                        accentPreview = Color(0xFF0284C7),
                        selected = settings.theme == AppTheme.SNOW,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTheme(AppTheme.SNOW) }
                    )
                }

                AppleSegmentedControl(
                    options = listOf("العربية (RTL)", "English (LTR)"),
                    selectedIndex = if (settings.language == AppLanguage.ARABIC) 0 else 1,
                    onSelect = { idx ->
                        viewModel.setLanguage(if (idx == 0) AppLanguage.ARABIC else AppLanguage.ENGLISH)
                    }
                )
            }
        }

        // 2. Engine & Self-Repair
        item {
            SectionLabel(if (isAr) "المحرك والإصلاح الذاتي" else "ENGINE & SELF-REPAIR")
            Spacer(Modifier.height(6.dp))
            NazzelCard {
                EngineStatusRow("yt-dlp", engine.ytDlpVersion, engine.initialized)
                EngineStatusRow("FFmpeg 7.1", if (engine.ffmpegAvailable) "Ready" else "Unavailable", engine.ffmpegAvailable)
                EngineStatusRow("FFprobe", if (engine.ffprobeAvailable) "Ready" else "Unavailable", engine.ffprobeAvailable)

                SettingsToggleRow(
                    label = if (isAr) "قناة Nightly (أحدث إصلاحات تيك توك ويوتيوب)" else "Nightly Channel (fastest TikTok/YouTube fixes)",
                    checked = settings.useNightlyChannel,
                    onCheckedChange = viewModel::setUseNightlyChannel
                )

                if (engine.statusMessage != null) {
                    Text(engine.statusMessage!!, color = colors.accent, fontSize = 12.sp)
                }
                if (engine.error != null) {
                    Text(engine.error!!, color = colors.danger, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.updateYtDlpEngine() },
                        enabled = !engine.updatingYtDlp && !engine.initializing,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
                    ) {
                        if (engine.updatingYtDlp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.ctaText)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.engineUpdating, fontSize = 12.sp)
                        } else {
                            Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.engineUpdateBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.reinitializeEngine() },
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 3. Default Download Options
        item {
            SectionLabel(if (isAr) "خيارات التحميل الافتراضية" else "DEFAULT DOWNLOAD OPTIONS")
            Spacer(Modifier.height(6.dp))
            NazzelCard {
                SettingsToggleRow(
                    label = if (isAr) "توافق واتساب وإنستجرام (H.264 MP4)" else "WhatsApp & Instagram Compatibility (H.264 MP4)",
                    checked = settings.preferH264Compat,
                    onCheckedChange = viewModel::togglePreferH264Compat
                )
                SettingsToggleRow(strings.sponsorBlock, settings.sponsorBlock, viewModel::setDefaultSponsorBlock)
                SettingsToggleRow(strings.embedSubtitles, settings.embedSubtitles, viewModel::setDefaultEmbedSubs)
                SettingsToggleRow(
                    label = if (isAr) "توفير الباقة (720p تلقائيًا على بيانات الهاتف)" else "Data Saver (auto 720p on mobile data)",
                    checked = settings.dataSaverOnCellular,
                    onCheckedChange = viewModel::setDataSaverOnCellular
                )
            }
        }

        // 4. Storage & Cache Cleanup
        item {
            SectionLabel(if (isAr) "التخزين" else "STORAGE")
            Spacer(Modifier.height(6.dp))
            var cacheLabel by remember { mutableStateOf(viewModel.getCacheSizeText()) }
            NazzelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (isAr) "الملفات المؤقتة ($cacheLabel)" else "Temp Cache ($cacheLabel)",
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        LtrBox {
                            Text("Movies · Music · Downloads/Nazzel", color = colors.muted, fontSize = 11.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.clearTempCache()
                            cacheLabel = viewModel.getCacheSizeText()
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(if (isAr) "تنظيف" else "Clean", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 5. About & In-App Update Checker (Zero telemetry, zero ads, zero account login required)
        item {
            val updateState by viewModel.updateState.collectAsState()
            val context = androidx.compose.ui.platform.LocalContext.current
            NazzelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.aboutSection, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    StatusPill(
                        text = "v${BuildConfig.VERSION_NAME}",
                        dotColor = colors.accent,
                        backgroundColor = colors.accentSoft
                    )
                }
                Text(strings.aboutDesc, color = colors.muted, fontSize = 12.sp, lineHeight = 19.sp)

                val info = updateState.info
                when {
                    info != null && info.updateAvailable -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    if (isAr) "يتوفر تحديث جديد: v${info.latestVersion}" else "New update available: v${info.latestVersion}",
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(info.downloadUrl)
                                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.ctaBg, contentColor = colors.ctaText)
                                ) {
                                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isAr) "تحميل التحديث (APK)" else "Download Update (APK)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    info != null && !info.updateAvailable -> {
                        Text(
                            if (isAr) "✓ أنت تستخدم أحدث إصدار من نزّل (v${BuildConfig.VERSION_NAME})" else "✓ You're on the latest Nazzel release (v${BuildConfig.VERSION_NAME})",
                            color = colors.success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    updateState.error != null -> {
                        Text(
                            if (isAr) "تعذر التحقق من التحديثات الآن. تأكد من الاتصال بالإنترنت." else "Couldn't check for updates right now. Check your connection.",
                            color = colors.danger,
                            fontSize = 12.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = { viewModel.checkForAppUpdate() },
                    enabled = !updateState.checking,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (updateState.checking) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = colors.accent)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "جاري البحث عن تحديثات..." else "Checking for updates...", fontSize = 12.sp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isAr) "التحقق من تحديثات التطبيق" else "Check for App Updates",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = LocalNazzelColors.current
    Text(
        text = text,
        color = colors.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun ThemeOptionCard(
    name: String,
    bgPreview: Color,
    surfacePreview: Color,
    accentPreview: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalNazzelColors.current
    Surface(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.inputBg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.border)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgPreview)
                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(surfacePreview)
                        .align(Alignment.TopStart)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentPreview)
                        .align(Alignment.BottomEnd)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                }
                Text(
                    name,
                    color = colors.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EngineStatusRow(label: String, value: String, ok: Boolean) {
    val colors = LocalNazzelColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.text2, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        LtrBox {
            Text(
                value,
                color = if (ok) colors.success else colors.muted,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalNazzelColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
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
