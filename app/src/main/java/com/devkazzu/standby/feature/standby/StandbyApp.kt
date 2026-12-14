package com.devkazzu.standby.feature.standby

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devkazzu.standby.MainActivity
import com.devkazzu.standby.core.battery.BatterySnapshot
import com.devkazzu.standby.core.battery.rememberBatterySnapshot
import com.devkazzu.standby.core.format.delayToNextClockTick
import com.devkazzu.standby.core.format.isNightModeActive
import com.devkazzu.standby.core.format.nowInZone
import com.devkazzu.standby.core.media.MediaSessionHub
import com.devkazzu.standby.data.settings.SettingsRepository
import com.devkazzu.standby.domain.model.StandbySettings
import com.devkazzu.standby.domain.model.ThemeChoice
import com.devkazzu.standby.feature.clock.ClockFace
import com.devkazzu.standby.feature.music.MusicPage
import com.devkazzu.standby.feature.onboarding.OnboardingScreen
import com.devkazzu.standby.feature.photos.PhotosPage
import com.devkazzu.standby.feature.settings.SettingsDestination
import com.devkazzu.standby.feature.settings.SettingsScreen
import com.devkazzu.standby.feature.settings.SettingsViewModel
import com.devkazzu.standby.feature.widgets.WidgetsPage
import com.devkazzu.standby.ui.components.AccentButton
import com.devkazzu.standby.ui.components.AppBackdrop
import com.devkazzu.standby.ui.components.SettingSwitchRow
import com.devkazzu.standby.ui.components.SoftPill
import com.devkazzu.standby.ui.theme.StandbyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.min

@Composable
fun StandbyApp(repository: SettingsRepository) {
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repository))
    val settingsState by settingsViewModel.settings.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findMainActivity() }
    val scope = rememberCoroutineScope()
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var settingsDestination by rememberSaveable { mutableStateOf(SettingsDestination.HOME) }
    var manualNightOverride by remember { mutableStateOf<Boolean?>(null) }
    var dimmed by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30),
    ) { selectedUris ->
        if (selectedUris.isNotEmpty()) {
            val appContext = context.applicationContext
            selectedUris.forEach { uri ->
                try {
                    appContext.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // The selected URI remains usable for this session if persistable access is unavailable.
                } catch (_: IllegalArgumentException) {
                    // Some picker implementations return a non-persistable grant.
                }
            }
            scope.launch {
                repository.update { current ->
                    current.copy(photoUris = (current.photoUris + selectedUris.map(Uri::toString)).distinct().take(30))
                }
            }
        }
    }
    val pickPhotos = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val settings = settingsState
    val accent = remember(settings?.theme) {
        val theme = settings?.theme ?: ThemeChoice.RED
        Color(android.graphics.Color.parseColor(theme.accentHex))
    }

    StandbyTheme(accent = accent) {
        when {
            settings == null -> SplashScreen(accent)
            !settings.onboardingComplete -> OnboardingScreen { selectedTheme ->
                scope.launch {
                    repository.update { it.copy(onboardingComplete = true, theme = selectedTheme) }
                }
            }
            else -> {
                val now = rememberCurrentTime(settings)
                val scheduledNight = isNightModeActive(settings, now)
                val nightMode = manualNightOverride ?: scheduledNight
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(activity) {
                    onDispose {
                        activity?.setKeepScreenOn(false)
                        activity?.setWindowBrightness(null)
                        activity?.applyImmersiveMode(false)
                    }
                }
                LaunchedEffect(settings.immersiveMode) { activity?.applyImmersiveMode(settings.immersiveMode) }
                LaunchedEffect(settings.keepScreenOn, settings.standbyEnabled, showingSettings) {
                    activity?.setKeepScreenOn(settings.keepScreenOn && settings.standbyEnabled && !showingSettings)
                }
                LaunchedEffect(settings.orientation) { activity?.setOrientation(settings.orientation) }
                LaunchedEffect(settings.brightnessOverride, nightMode, settings.nightReduceBrightness, dimmed, showingSettings) {
                    val windowBrightness = when {
                        showingSettings -> settings.brightnessOverride
                        dimmed -> 0.025f
                        nightMode && settings.nightReduceBrightness -> min(settings.brightnessOverride ?: 0.08f, 0.08f)
                        else -> settings.brightnessOverride
                    }
                    activity?.setWindowBrightness(windowBrightness)
                }
                DisposableEffect(lifecycleOwner, context) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) MediaSessionHub.refresh(context)
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                if (showingSettings) {
                    SettingsScreen(
                        settings = settings,
                        repository = repository,
                        destination = settingsDestination,
                        onNavigate = { settingsDestination = it },
                        onBack = { showingSettings = false },
                        onPickPhotos = pickPhotos,
                    )
                } else {
                    StandbyScreen(
                        settings = settings,
                        repository = repository,
                        now = now,
                        nightMode = nightMode,
                        dimmed = dimmed,
                        onToggleDim = { dimmed = !dimmed },
                        onManualNightChange = { manualNightOverride = it },
                        onOpenSettings = { destination ->
                            settingsDestination = destination
                            showingSettings = true
                        },
                        onPickPhotos = pickPhotos,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberCurrentTime(settings: StandbySettings): ZonedDateTime {
    val zoneId = settings.timeZoneId
    val showSeconds = settings.showSeconds
    val state by produceState(initialValue = nowInZone(zoneId), key1 = zoneId, key2 = showSeconds) {
        while (true) {
            val current = nowInZone(zoneId)
            value = current
            delay(delayToNextClockTick(current, showSeconds))
        }
    }
    return state
}

@Composable
private fun SplashScreen(accent: Color) {
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(70.dp).background(Color(0xFF151515), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                Text("D", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light)
                Box(Modifier.align(Alignment.BottomEnd).padding(12.dp).size(7.dp).background(accent, CircleShape))
            }
            Spacer(Modifier.height(18.dp))
            Text("DEVKAZZU", color = Color.White, fontSize = 12.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Medium)
            Text("STANDBY", color = accent, fontSize = 10.sp, letterSpacing = 3.sp)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun StandbyScreen(
    settings: StandbySettings,
    repository: SettingsRepository,
    now: ZonedDateTime,
    nightMode: Boolean,
    dimmed: Boolean,
    onToggleDim: () -> Unit,
    onManualNightChange: (Boolean) -> Unit,
    onOpenSettings: (SettingsDestination) -> Unit,
    onPickPhotos: () -> Unit,
) {
    val context = LocalContext.current
    val battery = rememberBatterySnapshot()
    val pagerState = rememberPagerState(initialPage = settings.defaultPage.coerceIn(0, 3)) { 4 }
    val scope = rememberCoroutineScope()
    var editMode by rememberSaveable { mutableStateOf(false) }
    var quickSettingsVisible by rememberSaveable { mutableStateOf(false) }
    var batteryDetailsVisible by remember { mutableStateOf(false) }
    var verticalDrag by remember { mutableStateOf(0f) }
    var burnInStep by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(settings.burnInProtection) {
        if (settings.burnInProtection) {
            while (true) {
                delay(60_000L)
                burnInStep = (burnInStep + 1) % 4
            }
        }
    }

    AppBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(quickSettingsVisible) {
                verticalDrag = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { change, amount ->
                        verticalDrag += amount
                        change.consume()
                    },
                    onDragEnd = {
                        if (verticalDrag > 64f) quickSettingsVisible = true
                        if (verticalDrag < -64f) quickSettingsVisible = false
                        verticalDrag = 0f
                    },
                    onDragCancel = { verticalDrag = 0f },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {
            StandbyHeader(
                editMode = editMode,
                currentPage = pagerState.currentPage,
                nightMode = nightMode,
                onEdit = { editMode = !editMode },
                onSettings = { onOpenSettings(SettingsDestination.HOME) },
            )
            if (!settings.standbyEnabled) {
                StandbyPaused(
                    onEnable = { scope.launch { repository.update { it.copy(standbyEnabled = true) } } },
                    onSettings = { onOpenSettings(SettingsDestination.HOME) },
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    key = { it },
                ) { page ->
                    when (page) {
                        0 -> ClockPage(
                            settings = settings,
                            now = now,
                            battery = battery,
                            nightMode = nightMode,
                            burnInStep = burnInStep,
                            onClockTap = { onOpenSettings(SettingsDestination.CLOCK) },
                            onLongPress = { editMode = true },
                            onDoubleTap = onToggleDim,
                            onBatteryTap = { batteryDetailsVisible = true },
                        )
                        1 -> WidgetsPage(
                            settings = settings,
                            repository = repository,
                            now = now,
                            battery = battery,
                            onOpenSettings = onOpenSettings,
                            onPickPhotos = onPickPhotos,
                            onMusicTap = { scope.launch { pagerState.animateScrollToPage(3) } },
                        )
                        2 -> PhotosPage(
                            settings = settings,
                            now = now,
                            nightMode = nightMode,
                            burnInStep = burnInStep,
                            onPickPhotos = onPickPhotos,
                            onOpenSettings = { onOpenSettings(SettingsDestination.PHOTOS) },
                        )
                        else -> MusicPage(
                            onOpenAccessSettings = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                } catch (_: Exception) {
                                    onOpenSettings(SettingsDestination.ADVANCED)
                                }
                            },
                        )
                    }
                }
                if (editMode) {
                    EditToolbar(
                        onClock = { onOpenSettings(SettingsDestination.CLOCK) },
                        onWidgets = { onOpenSettings(SettingsDestination.WIDGETS) },
                        onPhotos = { onOpenSettings(SettingsDestination.PHOTOS) },
                        onDone = { editMode = false },
                    )
                }
                PageNavigationBar(
                    currentPage = pagerState.currentPage,
                    onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                )
            }
        }

        AnimatedVisibility(
            visible = quickSettingsVisible,
            enter = if (settings.reducedMotion) androidx.compose.animation.EnterTransition.None else fadeIn(),
            exit = if (settings.reducedMotion) androidx.compose.animation.ExitTransition.None else fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            QuickSettingsOverlay(
                settings = settings,
                nightMode = nightMode,
                onClose = { quickSettingsVisible = false },
                onNightChange = onManualNightChange,
                onUpdateSettings = { update -> scope.launch { repository.update(update) } },
            )
        }
    }

    if (batteryDetailsVisible) {
        BatteryDetailsDialog(
            battery = battery,
            onDismiss = { batteryDetailsVisible = false },
            onOpenSystem = {
                batteryDetailsVisible = false
                try { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) }
                catch (_: Exception) { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            },
        )
    }
}

@Composable
private fun StandbyHeader(
    editMode: Boolean,
    currentPage: Int,
    nightMode: Boolean,
    onEdit: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(58.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("DEVKAZZU", color = Color(0xFFE8E8E8), fontSize = 11.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.size(5.dp).background(if (nightMode) Color(0xFFFF453A) else Color(0xFF707070), CircleShape))
            }
            Text("STANDBY · ${listOf("CLOCK", "WIDGETS", "PHOTOS", "MUSIC").getOrElse(currentPage) { "CLOCK" }}", color = Color(0xFF777777), fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = if (editMode) Icons.Outlined.Tune else Icons.Outlined.Edit,
                    contentDescription = if (editMode) "Finish editing" else "Edit standby layout",
                    tint = if (editMode) MaterialTheme.colorScheme.primary else Color(0xFF9B9B9B),
                )
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Open settings", tint = Color(0xFF9B9B9B))
            }
        }
    }
}

@Composable
private fun StandbyPaused(onEnable: () -> Unit, onSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Standby is paused", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(10.dp))
        Text("Your preferences are saved. Turn Standby back on whenever you're ready.", color = Color(0xFF888888), fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        AccentButton("Enable Standby", onClick = onEnable)
        TextButton(onClick = onSettings) { Text("Settings", color = Color(0xFF9A9A9A)) }
    }
}

@Composable
private fun EditToolbar(onClock: () -> Unit, onWidgets: () -> Unit, onPhotos: () -> Unit, onDone: () -> Unit) {
    Surface(color = Color(0xFF191919), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = onClock) { Text("Clock", color = Color(0xFFE7E7E7), fontSize = 12.sp) }
            TextButton(onClick = onWidgets) { Text("Widgets", color = Color(0xFFE7E7E7), fontSize = 12.sp) }
            TextButton(onClick = onPhotos) { Text("Photos", color = Color(0xFFE7E7E7), fontSize = 12.sp) }
            TextButton(onClick = onDone) { Text("Done", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun PageNavigationBar(currentPage: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Clock", "Widgets", "Photos", "Music")
    Row(
        modifier = Modifier.fillMaxWidth().height(54.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        names.forEachIndexed { index, label ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClickLabel = "Go to $label page") { onSelect(index) }
                    .semantics { contentDescription = "${if (currentPage == index) "Current page, " else ""}$label" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .size(if (currentPage == index) 20.dp else 5.dp, 5.dp)
                        .background(
                            if (currentPage == index) MaterialTheme.colorScheme.primary else Color(0xFF484848),
                            CircleShape,
                        ),
                )
                if (currentPage == index) {
                    Spacer(Modifier.height(5.dp))
                    Text(label.uppercase(Locale.getDefault()), color = Color(0xFF969696), fontSize = 8.sp, letterSpacing = 1.2.sp)
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsOverlay(
    settings: StandbySettings,
    nightMode: Boolean,
    onClose: () -> Unit,
    onNightChange: (Boolean) -> Unit,
    onUpdateSettings: ((StandbySettings) -> StandbySettings) -> Unit,
) {
    var sliderValue by remember(settings.brightnessOverride) {
        mutableStateOf(settings.brightnessOverride ?: 0.45f)
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.66f)).clickable(onClick = onClose),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp).clickable { /* keep the panel open */ },
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF191919),
            shadowElevation = 20.dp,
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 19.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("QUICK CONTROLS", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("A few things for right now", color = Color(0xFF858585), fontSize = 11.sp)
                    }
                    TextButton(onClick = onClose) { Text("Done", color = MaterialTheme.colorScheme.primary) }
                }
                Spacer(Modifier.height(10.dp))
                SettingSwitchRow(
                    title = "Night display",
                    subtitle = "Red accent and a gentler screen",
                    checked = nightMode,
                    onCheckedChange = onNightChange,
                )
                SettingSwitchRow(
                    title = "Keep screen awake",
                    subtitle = "Only while DEVKAZZU Standby is open",
                    checked = settings.keepScreenOn,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(keepScreenOn = enabled) } },
                )
                Spacer(Modifier.height(12.dp))
                Text("APP BRIGHTNESS", color = Color(0xFF888888), fontSize = 10.sp, letterSpacing = 1.5.sp)
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    onValueChangeFinished = { onUpdateSettings { it.copy(brightnessOverride = sliderValue) } },
                    valueRange = 0.02f..1f,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${(sliderValue * 100).toInt()}%", color = Color(0xFFE7E7E7), fontSize = 12.sp)
                    TextButton(onClick = { onUpdateSettings { it.copy(brightnessOverride = null) } }) {
                        Text("Use system brightness", color = Color(0xFF9B9B9B), fontSize = 11.sp)
                    }
                }
                Text("Swipe up or tap Done to close", color = Color(0xFF646464), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun BatteryDetailsDialog(battery: BatterySnapshot, onDismiss: () -> Unit, onOpenSystem: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1A1A),
        title = { Text("Battery", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${battery.percent}% · ${battery.statusLabel}", color = Color(0xFFECECEC), fontSize = 17.sp)
                if (battery.plugged) Text("Power connected", color = Color(0xFF999999), fontSize = 13.sp)
                if (battery.technology.isNotBlank()) Text("${battery.technology} battery", color = Color(0xFF999999), fontSize = 13.sp)
                battery.temperatureCelsius?.let { Text("Battery temperature · ${"%.1f".format(Locale.getDefault(), it)} °C", color = Color(0xFF999999), fontSize = 13.sp) }
                Text("Battery information is read locally from Android.", color = Color(0xFF777777), fontSize = 11.sp)
            }
        },
        confirmButton = { TextButton(onClick = onOpenSystem) { Text("System settings", color = MaterialTheme.colorScheme.primary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color(0xFFAAAAAA)) } },
    )
}

private fun Context.findMainActivity(): MainActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is MainActivity) return current
        current = current.baseContext
    }
    return current as? MainActivity
}
