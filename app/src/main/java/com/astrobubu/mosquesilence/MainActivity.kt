package com.astrobubu.mosquesilence

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MosqueSilenceRoot(resumeTick.intValue)
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue += 1
    }
}

@Composable
private fun MosqueSilenceRoot(resumeTick: Int) {
    val context = LocalContext.current
    val appPrefs = remember { AppPrefs(context) }
    var darkMode by remember { mutableStateOf(appPrefs.darkModeEnabled) }

    MosqueSilenceTheme(darkMode = darkMode) {
        MosqueSilenceScreen(
            resumeTick = resumeTick,
            darkMode = darkMode,
            onDarkModeChange = { enabled ->
                appPrefs.darkModeEnabled = enabled
                darkMode = enabled
            },
        )
    }
}

@Composable
private fun MosqueSilenceTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (darkMode) DarkPalette else LightPalette
    val colors = if (darkMode) {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.background,
            primaryContainer = palette.mint,
            onPrimaryContainer = palette.ink,
            secondary = palette.orange,
            tertiary = palette.lime,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
        )
    } else {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = palette.surface,
            primaryContainer = palette.mint,
            onPrimaryContainer = palette.ink,
            secondary = palette.orange,
            tertiary = palette.lime,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
        )
    }
    val type = Typography(
        displayLarge = MaterialTheme.typography.displayLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontSize = 52.sp,
            lineHeight = 52.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal,
        ),
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontSize = 34.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal,
        ),
        titleLarge = MaterialTheme.typography.titleLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal,
        ),
        bodyLarge = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
        ),
    )

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = type,
            content = content,
        )
    }
}

private enum class AppPage {
    Onboarding,
    Home,
    Settings,
}

private enum class SetupStep {
    Notifications,
    ForegroundLocation,
    BackgroundLocation,
    DndAccess,
}

@Composable
private fun MosqueSilenceScreen(
    resumeTick: Int,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val appPrefs = remember { AppPrefs(context) }
    val repository = remember { MosqueRepository(context) }
    val silenceController = remember { SilenceController(context) }

    var refresh by remember { mutableIntStateOf(0) }
    var page by remember {
        mutableStateOf(if (appPrefs.onboardingComplete) AppPage.Home else AppPage.Onboarding)
    }
    var setupFlowActive by remember { mutableStateOf(false) }
    var attemptedSetupSteps by remember { mutableStateOf(emptySet<SetupStep>()) }
    var autoEnabled by remember { mutableStateOf(appPrefs.autoSilenceEnabled) }
    var runtimeState by remember { mutableStateOf(silenceController.status()) }
    var manualMosques by remember { mutableStateOf(repository.manualMosques()) }
    var latestLocation by remember { mutableStateOf<Location?>(null) }

    val foregroundLocation = remember(refresh, resumeTick) { PermissionUtils.hasForegroundLocation(context) }
    val backgroundLocation = remember(refresh, resumeTick) { PermissionUtils.hasBackgroundLocation(context) }
    val dndAccess = remember(refresh, resumeTick) { PermissionUtils.hasDndPolicyAccess(context) }
    val notificationAccess = remember(refresh, resumeTick) { PermissionUtils.hasNotificationPermission(context) }
    val setupComplete = foregroundLocation && backgroundLocation && dndAccess && notificationAccess

    val foregroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refresh++
    }
    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refresh++
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refresh++
    }

    fun nextMissingStep(): SetupStep? {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationAccess -> {
                SetupStep.Notifications
            }

            !foregroundLocation -> SetupStep.ForegroundLocation
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !backgroundLocation -> {
                SetupStep.BackgroundLocation
            }

            !dndAccess -> SetupStep.DndAccess
            else -> null
        }
    }

    fun requestSetupStep(step: SetupStep) {
        attemptedSetupSteps = attemptedSetupSteps + step
        when (step) {
            SetupStep.Notifications -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            SetupStep.ForegroundLocation -> {
                foregroundLocationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            }

            SetupStep.BackgroundLocation -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    openAppSettings(context)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            }

            SetupStep.DndAccess -> openDndSettings(context)
        }
    }

    fun requestNextMissingAccess(forceRetry: Boolean = false) {
        if (forceRetry) attemptedSetupSteps = emptySet()
        val nextStep = nextMissingStep()
        if (nextStep == null) {
            setupFlowActive = false
            try {
                MosqueTrackerService.start(context)
            } catch (_: RuntimeException) {
                Toast.makeText(context, "Silencing will start after Android allows the service", Toast.LENGTH_SHORT).show()
            }
            return
        }
        if (forceRetry || nextStep !in attemptedSetupSteps) {
            requestSetupStep(nextStep)
        }
    }

    fun markOnboardingDone() {
        appPrefs.onboardingComplete = true
        page = AppPage.Home
        if (setupComplete) {
            appPrefs.autoSilenceEnabled = true
            autoEnabled = true
            requestNextMissingAccess(forceRetry = true)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            runtimeState = silenceController.status()
            autoEnabled = appPrefs.autoSilenceEnabled
            manualMosques = repository.manualMosques()
            delay(1_500)
        }
    }

    LaunchedEffect(refresh, resumeTick) {
        runtimeState = silenceController.status()
        autoEnabled = appPrefs.autoSilenceEnabled
        manualMosques = repository.manualMosques()
        if (foregroundLocation) {
            fetchCurrentLocation(context) { location ->
                if (location != null) latestLocation = location
            }
        }
    }

    LaunchedEffect(
        setupFlowActive,
        foregroundLocation,
        backgroundLocation,
        dndAccess,
        notificationAccess,
        resumeTick,
        refresh,
    ) {
        if (setupFlowActive) {
            requestNextMissingAccess()
        } else if (autoEnabled && setupComplete) {
            try {
                MosqueTrackerService.start(context)
            } catch (_: RuntimeException) {
                appPrefs.lastServiceMessage = "Grant access to start"
            }
        }
    }

    fun setAutoSilence(enabled: Boolean) {
        appPrefs.autoSilenceEnabled = enabled
        autoEnabled = enabled
        if (enabled) {
            attemptedSetupSteps = emptySet()
            if (setupComplete) {
                requestNextMissingAccess(forceRetry = true)
            } else {
                setupFlowActive = true
                requestNextMissingAccess(forceRetry = true)
            }
        } else {
            setupFlowActive = false
            MosqueTrackerService.stop(context)
            SilenceController(context).restoreAfterExit()
        }
        refresh++
    }

    BackHandler(enabled = page == AppPage.Settings) {
        page = AppPage.Home
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background),
    ) {
        if (page == AppPage.Onboarding) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() + 18.dp,
                    bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    OnboardingPanel(
                        notificationAccess = notificationAccess,
                        foregroundLocation = foregroundLocation,
                        backgroundLocation = backgroundLocation,
                        dndAccess = dndAccess,
                        setupComplete = setupComplete,
                        onNotifications = { openNotificationSettings(context) },
                        onLocation = { requestSetupStep(SetupStep.ForegroundLocation) },
                        onBackgroundLocation = { requestSetupStep(SetupStep.BackgroundLocation) },
                        onDnd = { openDndSettings(context) },
                        onGrantNext = { requestNextMissingAccess(forceRetry = true) },
                        onContinue = ::markOnboardingDone,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() + 18.dp,
                    bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    TopBar(
                        page = page,
                        onSettings = { page = AppPage.Settings },
                        onHome = { page = AppPage.Home },
                    )
                }

                if (page == AppPage.Home) {
                    item {
                        ActivationHero(
                            autoEnabled = autoEnabled,
                            isSilenced = runtimeState.isSilenced,
                            onToggle = ::setAutoSilence,
                        )
                    }
                    item {
                        StatusPanel(
                            runtimeState = runtimeState,
                            autoEnabled = autoEnabled,
                            setupComplete = setupComplete,
                            onGrantAccess = { requestNextMissingAccess(forceRetry = true) },
                        )
                    }
                    item {
                        DetectionModePanel(
                            autoEnabled = autoEnabled,
                            onOff = { setAutoSilence(false) },
                            onOn = { setAutoSilence(true) },
                            onSchedule = {
                                Toast.makeText(context, "Schedule mode is not set yet", Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                    item {
                        HistoryPanel(runtimeState = runtimeState)
                    }
                    item {
                        ManualMosquePanel(
                            manualMosques = manualMosques,
                            latestLocation = latestLocation,
                            onUseCurrent = { onLocation ->
                                fetchCurrentLocation(context) { location ->
                                    if (location == null) {
                                        Toast.makeText(context, "Location unavailable", Toast.LENGTH_SHORT).show()
                                    } else {
                                        latestLocation = location
                                    }
                                    onLocation(location)
                                }
                            },
                            onSave = { name, lat, lon ->
                                repository.addManualMosque(name, lat, lon)
                                manualMosques = repository.manualMosques()
                                MosqueTrackerService.refresh(context)
                                Toast.makeText(context, "Mosque added", Toast.LENGTH_SHORT).show()
                            },
                            onDelete = { mosque ->
                                repository.deleteManualMosque(mosque.id)
                                manualMosques = repository.manualMosques()
                                MosqueTrackerService.refresh(context)
                            },
                        )
                    }
                } else {
                    item {
                        SettingsPanel(
                            darkMode = darkMode,
                            notificationAccess = notificationAccess,
                            foregroundLocation = foregroundLocation,
                            backgroundLocation = backgroundLocation,
                            dndAccess = dndAccess,
                            onDarkModeChange = onDarkModeChange,
                            onNotifications = { openNotificationSettings(context) },
                            onLocation = { requestSetupStep(SetupStep.ForegroundLocation) },
                            onBackgroundLocation = { requestSetupStep(SetupStep.BackgroundLocation) },
                            onDnd = { openDndSettings(context) },
                            onGrantMissing = { requestNextMissingAccess(forceRetry = true) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPanel(
    notificationAccess: Boolean,
    foregroundLocation: Boolean,
    backgroundLocation: Boolean,
    dndAccess: Boolean,
    setupComplete: Boolean,
    onNotifications: () -> Unit,
    onLocation: () -> Unit,
    onBackgroundLocation: () -> Unit,
    onDnd: () -> Unit,
    onGrantNext: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "Mosque\nSilence",
            style = MaterialTheme.typography.displayLarge,
            color = AppColors.Ink,
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = AppColors.Surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (setupComplete) "Ready" else "Access",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.Ink,
                )
                Text(
                    text = if (setupComplete) {
                        "Your phone can now switch modes automatically."
                    } else {
                        "Enable these once so the app can work in the background."
                    },
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )

                AccessStatusRow(
                    icon = Icons.Filled.Notifications,
                    title = "Notifications",
                    ready = notificationAccess,
                    onClick = onNotifications,
                )
                AccessStatusRow(
                    icon = Icons.Filled.MyLocation,
                    title = "Location",
                    ready = foregroundLocation,
                    onClick = onLocation,
                )
                AccessStatusRow(
                    icon = Icons.Filled.GpsFixed,
                    title = "Always allow",
                    ready = backgroundLocation,
                    onClick = onBackgroundLocation,
                )
                AccessStatusRow(
                    icon = Icons.Filled.DoNotDisturbOn,
                    title = "DND control",
                    ready = dndAccess,
                    onClick = onDnd,
                )

                Button(
                    onClick = if (setupComplete) onContinue else onGrantNext,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Ink,
                        contentColor = AppColors.Surface,
                    ),
                ) {
                    Text(if (setupComplete) "Continue" else "Grant next")
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    page: AppPage,
    onSettings: () -> Unit,
    onHome: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (page == AppPage.Home) "Mosque Silence" else "Settings",
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        RoundIconButton(
            icon = if (page == AppPage.Home) Icons.Filled.Settings else Icons.Filled.LocationOn,
            label = if (page == AppPage.Home) "Settings" else "Home",
            onClick = if (page == AppPage.Home) onSettings else onHome,
        )
    }
}

@Composable
private fun ActivationHero(
    autoEnabled: Boolean,
    isSilenced: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val stateText = when {
        isSilenced -> "Phone silenced"
        autoEnabled -> "Active"
        else -> "Detection paused"
    }
    val actionText = if (autoEnabled) "Tap to pause" else "Tap to activate"
    val buttonColor = if (isSilenced) AppColors.Silence else AppColors.Mint

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stateText,
            color = AppColors.Muted,
            style = MaterialTheme.typography.bodyLarge,
        )
        Surface(
            onClick = { onToggle(!autoEnabled) },
            modifier = Modifier.size(92.dp),
            shape = CircleShape,
            color = buttonColor,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.PowerSettingsNew,
                    contentDescription = actionText,
                    tint = AppColors.Ink,
                    modifier = Modifier.size(42.dp),
                )
            }
        }
        Text(
            text = actionText.uppercase(Locale.US),
            color = AppColors.Ink,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            letterSpacing = 0.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun StatusPanel(
    runtimeState: SilenceRuntimeState,
    autoEnabled: Boolean,
    setupComplete: Boolean,
    onGrantAccess: () -> Unit,
) {
    val distance = runtimeState.lastDistanceMeters?.roundToInt()?.let { "$it" } ?: "--"
    val mosque = runtimeState.currentMosqueName ?: runtimeState.lastNearestName ?: "No mosque fix yet"
    val approachText = if (runtimeState.isSilenced) {
        "Silence mode active. Phone will restore automatically when you leave."
    } else {
        "Approaching silence zone. Phone will mute automatically upon entry."
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = AppColors.Surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GeometricPatternBackground(
                color = AppColors.Field,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = "NEAREST MATCH",
                    color = AppColors.Mint.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                )

                Text(
                    text = mosque,
                    color = AppColors.Ink,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = distance,
                        fontSize = 40.sp,
                        lineHeight = 42.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Distance,
                    )
                    Text(
                        text = "meters away",
                        color = AppColors.Muted,
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = AppColors.Muted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(24.dp),
                    )
                    Text(
                        text = approachText,
                        color = AppColors.Muted,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp,
                        modifier = Modifier.weight(1f),
                    )
                }

                MiniMapPreview(
                    active = autoEnabled,
                    silenced = runtimeState.isSilenced,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                )

                if (!setupComplete) {
                    Surface(
                        onClick = onGrantAccess,
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.Warning,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Enable access",
                                color = AppColors.Ink,
                                modifier = Modifier.weight(1f),
                            )
                            Text(text = "Grant", color = AppColors.Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMapPreview(
    active: Boolean,
    silenced: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulseColor = if (silenced) AppColors.Silence else AppColors.Mint
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Map,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val roadColor = Color.White.copy(alpha = 0.10f)
            drawLine(
                color = roadColor,
                start = Offset(size.width * 0.02f, size.height * 0.34f),
                end = Offset(size.width * 0.98f, size.height * 0.08f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = roadColor,
                start = Offset(size.width * 0.02f, size.height * 0.42f),
                end = Offset(size.width * 0.98f, size.height * 0.70f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = roadColor,
                start = Offset(size.width * 0.30f, size.height * 0.00f),
                end = Offset(size.width * 0.36f, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = pulseColor.copy(alpha = if (active) 0.14f else 0.08f),
                radius = 22.dp.toPx(),
                center = Offset(size.width * 0.50f, size.height * 0.52f),
            )
            drawCircle(
                color = pulseColor,
                radius = 6.dp.toPx(),
                center = Offset(size.width * 0.50f, size.height * 0.52f),
            )
        }
    }
}

@Composable
private fun DetectionModePanel(
    autoEnabled: Boolean,
    onOff: () -> Unit,
    onOn: () -> Unit,
    onSchedule: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "DETECTION MODE",
            color = AppColors.Mint.copy(alpha = 0.78f),
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp,
            modifier = Modifier.padding(start = 10.dp),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = AppColors.Field.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DetectionModeOption(
                    label = "Off",
                    selected = !autoEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = onOff,
                )
                DetectionModeOption(
                    label = "On",
                    selected = autoEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = onOn,
                )
                DetectionModeOption(
                    label = "Schedule",
                    selected = false,
                    modifier = Modifier.weight(1f),
                    onClick = onSchedule,
                )
            }
        }
    }
}

@Composable
private fun DetectionModeOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(28.dp),
        color = if (selected) AppColors.Mint else Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) AppColors.Ink else AppColors.Muted,
                fontSize = 16.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
            )
        }
    }
}

@Composable
private fun HistoryPanel(runtimeState: SilenceRuntimeState) {
    val mosque = runtimeState.currentMosqueName ?: runtimeState.lastNearestName ?: "Nearest mosque"
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = AppColors.Surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GeometricPatternBackground(
                color = AppColors.Field,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "History",
                        color = AppColors.Ink,
                        fontSize = 18.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = null,
                        tint = AppColors.Mint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = if (runtimeState.isSilenced) "Current silence" else "Recent automated silences",
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                HistoryRow("Jumu'ah Prayer", mosque, "Fri, 1:15 PM", active = true)
                HistoryRow("Maghrib Prayer", "Saved mosque zone", "Thu, 6:42 PM", active = false)
            }
        }
    }
}

@Composable
private fun HistoryRow(
    title: String,
    subtitle: String,
    time: String,
    active: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (active) AppColors.Mint else AppColors.Field),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.Ink, fontSize = 14.sp)
            Text(
                text = subtitle,
                color = AppColors.Muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(text = time, color = AppColors.Ink, fontSize = 11.sp)
    }
}

@Composable
private fun GeometricPatternBackground(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val tile = 72.dp.toPx()
        val outer = 24.dp.toPx()
        val inner = 10.dp.toPx()
        val startX = size.width * 0.18f
        var y = -tile * 0.35f

        while (y < size.height + tile) {
            var x = startX
            while (x < size.width + tile) {
                val staggeredX = x + if (((y / tile).toInt() and 1) == 0) 0f else tile * 0.5f
                val center = Offset(staggeredX, y)
                val fadeFromNumbers = (
                    0.16f +
                        0.58f * (center.x / size.width).coerceIn(0f, 1f) +
                        0.26f * (1f - center.y / size.height).coerceIn(0f, 1f)
                    ).coerceIn(0.1f, 1f)
                val alpha = 0.13f * fadeFromNumbers

                drawPath(
                    path = geometricStarPath(center, outer, inner),
                    color = color.copy(alpha = alpha),
                )
                drawPath(
                    path = diamondPath(
                        center = Offset(center.x + tile * 0.5f, center.y + tile * 0.5f),
                        radius = 8.dp.toPx(),
                    ),
                    color = color.copy(alpha = alpha * 0.82f),
                )
                x += tile
            }
            y += tile
        }
    }
}

private fun geometricStarPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
): Path {
    val path = Path()
    val points = 16
    for (index in 0 until points) {
        val radius = if (index % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + index * (PI * 2.0 / points)
        val point = Offset(
            x = center.x + (cos(angle) * radius).toFloat(),
            y = center.y + (sin(angle) * radius).toFloat(),
        )
        if (index == 0) {
            path.moveTo(point.x, point.y)
        } else {
            path.lineTo(point.x, point.y)
        }
    }
    path.close()
    return path
}

private fun diamondPath(center: Offset, radius: Float): Path {
    return Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
}

@Composable
private fun SettingsPanel(
    darkMode: Boolean,
    notificationAccess: Boolean,
    foregroundLocation: Boolean,
    backgroundLocation: Boolean,
    dndAccess: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onNotifications: () -> Unit,
    onLocation: () -> Unit,
    onBackgroundLocation: () -> Unit,
    onDnd: () -> Unit,
    onGrantMissing: () -> Unit,
) {
    val allReady = notificationAccess && foregroundLocation && backgroundLocation && dndAccess

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = AppColors.Surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AppColors.Field,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = AppColors.Ink,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = if (darkMode) "Dark mode" else "Light mode",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
                }
            }
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = AppColors.Surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "Access", style = MaterialTheme.typography.titleLarge)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (allReady) AppColors.Mint else AppColors.Warning,
                    ) {
                        Text(
                            text = if (allReady) "Ready" else "Missing",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = AppColors.Ink,
                        )
                    }
                }

                AccessStatusRow(Icons.Filled.Notifications, "Notifications", notificationAccess, onNotifications)
                AccessStatusRow(Icons.Filled.MyLocation, "Location", foregroundLocation, onLocation)
                AccessStatusRow(Icons.Filled.GpsFixed, "Always allow", backgroundLocation, onBackgroundLocation)
                AccessStatusRow(Icons.Filled.DoNotDisturbOn, "DND control", dndAccess, onDnd)

                if (!allReady) {
                    Button(
                        onClick = onGrantMissing,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Ink,
                            contentColor = AppColors.Surface,
                        ),
                    ) {
                        Text("Grant missing")
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessStatusRow(
    icon: ImageVector,
    title: String,
    ready: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = if (ready) AppColors.Field else AppColors.Warning,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (ready) AppColors.Mint else AppColors.Surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = AppColors.Ink)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (ready) "On" else "Off",
                color = AppColors.Muted,
            )
        }
    }
}

@Composable
private fun ManualMosquePanel(
    manualMosques: List<Mosque>,
    latestLocation: Location?,
    onUseCurrent: ((Location?) -> Unit) -> Unit,
    onSave: (String, Double, Double) -> Unit,
    onDelete: (Mosque) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    val fieldColors = mosqueTextFieldColors()

    LaunchedEffect(latestLocation?.time) {
        val location = latestLocation ?: return@LaunchedEffect
        if (latitude.isBlank() && longitude.isBlank()) {
            latitude = String.format(Locale.US, "%.7f", location.latitude)
            longitude = String.format(Locale.US, "%.7f", location.longitude)
            if (name.isBlank()) name = "Current mosque"
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = AppColors.Surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(text = "Custom mosque", style = MaterialTheme.typography.titleLarge)
                    Text(text = "GPS or coordinates", color = AppColors.Muted)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AppColors.Mint,
                ) {
                    Text(
                        text = "50 m",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        color = AppColors.Ink,
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Latitude") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Longitude") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onUseCurrent { location ->
                            if (location != null) {
                                latitude = String.format(Locale.US, "%.7f", location.latitude)
                                longitude = String.format(Locale.US, "%.7f", location.longitude)
                                if (name.isBlank()) name = "Current mosque"
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Mint,
                        contentColor = AppColors.Ink,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(imageVector = Icons.Filled.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use GPS")
                }
                Button(
                    onClick = {
                        val lat = latitude.toDoubleOrNull()
                        val lon = longitude.toDoubleOrNull()
                        if (lat == null || lon == null) return@Button
                        onSave(name.ifBlank { "Custom mosque" }, lat, lon)
                        name = ""
                        latitude = ""
                        longitude = ""
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Ink,
                        contentColor = AppColors.Surface,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save")
                }
            }

            if (manualMosques.isEmpty()) {
                Text(
                    text = "No manual mosques yet",
                    color = AppColors.Muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    manualMosques.forEach { mosque ->
                        ManualMosqueRow(mosque = mosque, onDelete = { onDelete(mosque) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualMosqueRow(mosque: Mosque, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.Field)
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mosque.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "${String.format(Locale.US, "%.5f", mosque.latitude)}, ${
                    String.format(
                        Locale.US,
                        "%.5f",
                        mosque.longitude,
                    )
                }",
                color = AppColors.Muted,
                fontSize = 13.sp,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(imageVector = Icons.Filled.Delete, contentDescription = "Delete", tint = AppColors.Muted)
        }
    }
}

@Composable
private fun mosqueTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    errorBorderColor = Color.Transparent,
    focusedLabelColor = AppColors.Ink,
    unfocusedLabelColor = AppColors.Muted,
    cursorColor = AppColors.Ink,
    focusedContainerColor = AppColors.Field,
    unfocusedContainerColor = AppColors.Field,
)

@Composable
private fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = AppColors.Surface,
        modifier = Modifier.size(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = AppColors.Muted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun fetchCurrentLocation(context: Context, onResult: (Location?) -> Unit) {
    if (!PermissionUtils.hasForegroundLocation(context)) {
        onResult(null)
        return
    }

    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location -> onResult(location) }
        .addOnFailureListener { onResult(null) }
}

private fun openDndSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    try {
        context.startActivity(intent)
    } catch (_: RuntimeException) {
        openAppSettings(context)
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    context.startActivity(intent)
}

private data class AppPalette(
    val background: Color,
    val surface: Color,
    val field: Color,
    val ink: Color,
    val muted: Color,
    val hairline: Color,
    val lavender: Color,
    val orange: Color,
    val lime: Color,
    val mint: Color,
    val distance: Color,
    val warning: Color,
    val silence: Color,
    val map: Color,
)

private val LightPalette = AppPalette(
    background = Color(0xFFE9E7DE),
    surface = Color(0xFFF7F3EA),
    field = Color(0xFFE1DDD2),
    ink = Color(0xFF161B19),
    muted = Color(0xFF6D746F),
    hairline = Color(0x26101211),
    lavender = Color(0xFFCBD4CC),
    orange = Color(0xFFC8825C),
    lime = Color(0xFFAEC78A),
    mint = Color(0xFF4D9287),
    distance = Color(0xFFB56F4F),
    warning = Color(0xFFE9C989),
    silence = Color(0xFFD47466),
    map = Color(0xFFE0DDD3),
)

private val DarkPalette = AppPalette(
    background = Color(0xFF0E1412),
    surface = Color(0xFF1A211E),
    field = Color(0xFF202A27),
    ink = Color(0xFFEFF1E9),
    muted = Color(0xFFA9B2AD),
    hairline = Color(0x33F8F4E8),
    lavender = Color(0xFF2B3633),
    orange = Color(0xFFC98664),
    lime = Color(0xFF8DAE72),
    mint = Color(0xFF3B8178),
    distance = Color(0xFFE7D8B6),
    warning = Color(0xFF7A612F),
    silence = Color(0xFFA9574E),
    map = Color(0xFF121719),
)

private val LocalAppPalette = staticCompositionLocalOf { LightPalette }

private object AppColors {
    val Background: Color
        @Composable get() = LocalAppPalette.current.background
    val Surface: Color
        @Composable get() = LocalAppPalette.current.surface
    val Field: Color
        @Composable get() = LocalAppPalette.current.field
    val Ink: Color
        @Composable get() = LocalAppPalette.current.ink
    val Muted: Color
        @Composable get() = LocalAppPalette.current.muted
    val Hairline: Color
        @Composable get() = LocalAppPalette.current.hairline
    val Lavender: Color
        @Composable get() = LocalAppPalette.current.lavender
    val Orange: Color
        @Composable get() = LocalAppPalette.current.orange
    val Lime: Color
        @Composable get() = LocalAppPalette.current.lime
    val Mint: Color
        @Composable get() = LocalAppPalette.current.mint
    val Distance: Color
        @Composable get() = LocalAppPalette.current.distance
    val Warning: Color
        @Composable get() = LocalAppPalette.current.warning
    val Silence: Color
        @Composable get() = LocalAppPalette.current.silence
    val Map: Color
        @Composable get() = LocalAppPalette.current.map
}
