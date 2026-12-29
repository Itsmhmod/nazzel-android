package com.itsmhmod.nazzel

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.itsmhmod.nazzel.data.DownloadStatus
import com.itsmhmod.nazzel.ui.NazzelViewModel
import com.itsmhmod.nazzel.ui.components.ArchitecturalDotCanvas
import com.itsmhmod.nazzel.ui.components.NazzelBrandMark
import com.itsmhmod.nazzel.ui.components.StatusPill
import com.itsmhmod.nazzel.ui.i18n.stringsFor
import com.itsmhmod.nazzel.ui.screens.HomeScreen
import com.itsmhmod.nazzel.ui.screens.QueueScreen
import com.itsmhmod.nazzel.ui.screens.SettingsScreen
import com.itsmhmod.nazzel.ui.screens.StudioScreen
import com.itsmhmod.nazzel.ui.theme.LocalNazzelColors
import com.itsmhmod.nazzel.ui.theme.NazzelTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NazzelViewModel by viewModels()

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            NazzelTheme(appTheme = settings.theme, language = settings.language) {
                NazzelRootShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.handleSharedText(shared)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun NazzelRootShell(viewModel: NazzelViewModel) {
    val colors = LocalNazzelColors.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val engine by viewModel.engineState.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val strings = stringsFor(settings.language)

    LaunchedEffect(toastMsg) {
        if (!toastMsg.isNullOrBlank()) {
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    val activeCount = tasks.count {
        it.status == DownloadStatus.QUEUED ||
            it.status == DownloadStatus.DOWNLOADING ||
            it.status == DownloadStatus.POST_PROCESSING
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        ArchitecturalDotCanvas()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.railBg)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NazzelBrandMark(size = 34.dp)
                            Column {
                                Text(
                                    text = strings.appName,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = strings.tagline,
                                    color = colors.muted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        val (pillText, pillColor, pillBg) = when {
                            engine.initializing -> Triple(strings.engineInitializing, colors.warning, colors.warningSoft)
                            engine.initialized -> Triple(strings.engineReady, colors.success, colors.successSoft)
                            else -> Triple(strings.engineError, colors.danger, colors.dangerSoft)
                        }
                        StatusPill(text = pillText, dotColor = pillColor, backgroundColor = pillBg)
                    }
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                }
            },
            bottomBar = {
                Column(modifier = Modifier.background(colors.railBg)) {
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                    NavigationBar(
                        containerColor = colors.railBg,
                        tonalElevation = 0.dp
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.accent,
                            selectedTextColor = colors.text,
                            indicatorColor = colors.accentSoft,
                            unselectedIconColor = colors.muted,
                            unselectedTextColor = colors.muted
                        )
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { viewModel.selectTab(0) },
                            icon = { Icon(Icons.Rounded.Download, contentDescription = strings.navDownload) },
                            label = { Text(strings.navDownload, fontSize = 11.sp) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { viewModel.selectTab(1) },
                            icon = {
                                BadgedBox(badge = {
                                    if (activeCount > 0) {
                                        Badge(containerColor = colors.accent, contentColor = colors.bg) {
                                            Text(activeCount.toString(), fontSize = 10.sp)
                                        }
                                    }
                                }) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = strings.navQueue)
                                }
                            },
                            label = { Text(strings.navQueue, fontSize = 11.sp) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { viewModel.selectTab(2) },
                            icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = strings.navStudio) },
                            label = { Text(strings.navStudio, fontSize = 11.sp) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { viewModel.selectTab(3) },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = strings.navSettings) },
                            label = { Text(strings.navSettings, fontSize = 11.sp) },
                            colors = navColors
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> HomeScreen(viewModel = viewModel, strings = strings, language = settings.language)
                    1 -> QueueScreen(viewModel = viewModel, strings = strings)
                    2 -> StudioScreen(viewModel = viewModel, strings = strings, language = settings.language)
                    else -> SettingsScreen(viewModel = viewModel, strings = strings)
                }
            }
        }
    }
}
