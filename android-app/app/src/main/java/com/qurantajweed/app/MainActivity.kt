package com.qurantajweed.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private companion object { const val BACKGROUND_SILENCE_LIMIT_MS = 3 * 60_000L }

    private lateinit var repo: QuranRepository
    private lateinit var tilawaEngine: TilawaRecitationEngine
    private lateinit var cloudSync: CloudSync
    /** Bumped when another device's data was merged in, so the screen reloads the last-read position and bookmarks. */
    private var remoteDataVersion by mutableIntStateOf(0)
    private var displayListener: DisplayManager.DisplayListener? = null
    private var lastBackPressTime = 0L
    private var pendingMicPermissionAction: (() -> Unit)? = null
    private var onBackupRestoredCallback: (() -> Unit)? = null

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/xml")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val lang = AppLanguage.fromCode(repo.getAppLanguage())
        val strings = if (resolveIsArabic(lang)) ArabicStrings else EnglishStrings
        try {
            val xml = repo.exportReadingHistoryXml()
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(xml.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Cannot open output stream")
            Toast.makeText(this, strings.backupExportSuccessToast, Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, strings.backupExportErrorToast, Toast.LENGTH_LONG).show()
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val lang = AppLanguage.fromCode(repo.getAppLanguage())
        val strings = if (resolveIsArabic(lang)) ArabicStrings else EnglishStrings
        try {
            val xml = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: throw IllegalStateException("Cannot read file")
            val (_, bmCount) = repo.importReadingHistoryXml(xml)
            onBackupRestoredCallback?.invoke()
            Toast.makeText(this, strings.backupImportSuccessToast(bmCount), Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, strings.backupImportErrorToast, Toast.LENGTH_LONG).show()
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingMicPermissionAction
        pendingMicPermissionAction = null
        if (granted) {
            action?.invoke()
        } else {
            val lang = AppLanguage.fromCode(repo.getAppLanguage())
            val msg = if (resolveIsArabic(lang)) ArabicStrings.voiceMicPermissionRequired else EnglishStrings.voiceMicPermissionRequired
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { requestBatteryExemption() }

    /** Switching background following on: notification permission first (Android 13+), then the system battery prompt. */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else requestBatteryExemption()
    }

    /** One tap on the system dialog "Allow the app to always run in the background?" (removes battery optimization). */
    private fun requestBatteryExemption() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            if (pm.isIgnoringBatteryOptimizations(packageName)) return
            startActivity(
                Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(android.net.Uri.parse("package:$packageName"))
            )
        } catch (_: Throwable) {}
    }

    private var inBackground = false
    private var lastProgressMs = System.currentTimeMillis()
    private var lastTrackedWord: TilawaWordPosition? = null

    private var keepAliveRunning = false

    /**
     * The keep-alive foreground service is started while the app is still on screen (Android does not allow starting a
     * microphone service from the background), as soon as the tracker listens with the option on; it is stopped when
     * either ends.
     */
    private fun syncKeepAliveService() {
        val want = UiPrefs.backgroundTracking && tilawaEngine.state.value.isListening
        if (want && !keepAliveRunning) {
            val lang = AppLanguage.fromCode(repo.getAppLanguage())
            val st = if (resolveIsArabic(lang)) ArabicStrings else EnglishStrings
            VoiceKeepAliveService.start(this, st.bgNotifTitle, st.bgNotifText, st.bgNotifStop)
            keepAliveRunning = true
        } else if (!want && keepAliveRunning) {
            VoiceKeepAliveService.stop(this)
            keepAliveRunning = false
        }
    }

    /** Tracks word progress; in the background, stops the tracker after a long silence. */
    private fun startBackgroundWatchdog() {
        lifecycleScope.launch {
            tilawaEngine.state.collect { st ->
                if (st.activeWord != lastTrackedWord) { lastTrackedWord = st.activeWord; lastProgressMs = System.currentTimeMillis() }
                syncKeepAliveService()
            }
        }
        lifecycleScope.launch {
            while (true) {
                kotlinx.coroutines.delay(10_000L)
                if (inBackground && tilawaEngine.state.value.isListening &&
                    System.currentTimeMillis() - lastProgressMs > BACKGROUND_SILENCE_LIMIT_MS
                ) {
                    tilawaEngine.stopListening()
                }
                syncKeepAliveService()
            }
        }
    }

    private fun requestMicPermissionAndRun(onGranted: () -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            onGranted()
        } else {
            pendingMicPermissionAction = onGranted
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun triggerMistakeVibration(strength: Float) {
        try {
            val s = strength.coerceIn(0.15f, 1.0f)
            val durationMs = (45L + (135f * s).toLong()).coerceIn(45L, 180L)
            val amplitude = (45 + (210f * s).toInt()).coerceIn(1, 255)
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createOneShot(durationMs, amplitude)
                } else {
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    // Observable state for Compose
    private var cutoutPaddingState by mutableStateOf(CameraCutoutPadding())
    private var activeSurahIdState by mutableIntStateOf(0) // 0 = Home Screen (Surahs List)
    private var activeInitialVerseState by mutableIntStateOf(1)
    private var currentReadingVerseNumber: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on continuously while app is open - Never turn off or dim screen
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.keepScreenOn = true

        // True Edge-to-Edge Fullscreen with Camera Cutout support in Portrait & Landscape
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.setBackgroundColor(Color.BLACK)

        applyFullScreen()

        repo = QuranRepository(applicationContext)
        tilawaEngine = TilawaRecitationEngine(applicationContext)
        cloudSync = CloudSync(applicationContext, repo)
        UiPrefs.init(repo)
        AppUpdater.check(applicationContext)
        tilawaEngine.checkPronunciation = repo.isVoiceMistakesEnabled()
        UiPrefs.onBackgroundEnabled = { requestNotificationPermissionIfNeeded(); syncKeepAliveService() }
        VoiceKeepAliveService.onStopRequested = { runOnUiThread { tilawaEngine.stopListening() } }
        startBackgroundWatchdog()
        repo.addRemoteAppliedListener { runOnUiThread { remoteDataVersion++ } }
        (findViewById<android.view.ViewGroup>(android.R.id.content))?.let { rootContainer ->
            tilawaEngine.attachHostContainer(rootContainer)
        }

        // Listen for WindowInsets / DisplayCutout changes
        window.decorView.setOnApplyWindowInsetsListener { v, insets ->
            updateCameraCutoutPadding()
            v.onApplyWindowInsets(insets)
        }

        // Listen for 90° / 270° landscape flips
        val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        if (dm != null) {
            val listener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) {}
                override fun onDisplayRemoved(displayId: Int) {}
                override fun onDisplayChanged(displayId: Int) {
                    updateCameraCutoutPadding()
                    window.decorView.postDelayed({ updateCameraCutoutPadding() }, 120)
                }
            }
            displayListener = listener
            dm.registerDisplayListener(listener, null)
        }

        // Handle Back Navigation cleanly
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (activeSurahIdState != 0) {
                    activeSurahIdState = 0
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressTime < 2000L) {
                        finish()
                    } else {
                        lastBackPressTime = now
                        val lang = AppLanguage.fromCode(repo.getAppLanguage())
                        val msg = if (resolveIsArabic(lang)) ArabicStrings.pressBackAgainToExit else EnglishStrings.pressBackAgainToExit
                        Toast.makeText(
                            this@MainActivity,
                            msg,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })

        setContent {
            val rootAndroidView = androidx.compose.ui.platform.LocalView.current
            DisposableEffect(rootAndroidView) {
                rootAndroidView.keepScreenOn = true
                onDispose {
                    rootAndroidView.keepScreenOn = true
                }
            }

            var isReady by remember { mutableStateOf(repo.isLoaded) }
            var fontSizeSp by remember { mutableFloatStateOf(30f) }
            var lastRead by remember { mutableStateOf<Pair<Int, Int>?>(null) }
            var otherLastRead by remember { mutableStateOf<Pair<Int, Int>?>(null) }
            var bookmarks by remember { mutableStateOf<List<BookmarkEntry>>(emptyList()) }

            var currentTheme by remember {
                val savedThemeId = repo.getAppTheme()
                mutableStateOf(
                    AppTheme.values().firstOrNull { it.id == savedThemeId } ?: AppTheme.OLED
                )
            }
            var isTajweedEnabled by remember {
                mutableStateOf(repo.isTajweedEnabled())
            }
            var currentLanguage by remember {
                mutableStateOf(AppLanguage.fromCode(repo.getAppLanguage()))
            }
            val isArabic = resolveIsArabic(currentLanguage)
            val appStrings = if (isArabic) ArabicStrings else EnglishStrings
            val appLayoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

            var showSettingsDialog by remember { mutableStateOf(false) }
            var showHistory by remember { mutableStateOf(false) }
            var autoScrollSpeed by remember { mutableFloatStateOf(repo.getAutoScrollSpeed()) }
            var voiceFollowEnabled by remember { mutableStateOf(repo.isVoiceFollowEnabled() && tilawaEngine.isModelReady()) }
            var voiceMistakesEnabled by remember { mutableStateOf(repo.isVoiceMistakesEnabled()) }
            var voiceHighlightOpacity by remember { mutableFloatStateOf(repo.getVoiceHighlightOpacity()) }
            var autoNextSurah by remember { mutableStateOf(repo.isAutoNextSurahEnabled()) }
            var voiceVibrateEnabled by remember { mutableStateOf(repo.isVoiceVibrateEnabled()) }
            var voiceVibrateStrength by remember { mutableFloatStateOf(repo.getVoiceVibrateStrength()) }

            val themeColors = remember(currentTheme) { getThemeColors(currentTheme) }

            // Sync window background and status bar icons
            LaunchedEffect(currentTheme, themeColors) {
                val windowBg = if (themeColors.isDark) {
                    when (currentTheme) {
                        AppTheme.OLED -> Color.BLACK
                        AppTheme.DARK -> 0xFF15161E.toInt()
                        else -> Color.BLACK
                    }
                } else {
                    when (currentTheme) {
                        AppTheme.SEPIA -> 0xFFFBF1D8.toInt()
                        AppTheme.LIGHT -> 0xFFF8FAFC.toInt()
                        else -> Color.WHITE
                    }
                }
                window.decorView.setBackgroundColor(windowBg)
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !themeColors.isDark
                insetsController.isAppearanceLightNavigationBars = !themeColors.isDark
            }

            LaunchedEffect(Unit) {
                if (!repo.isLoaded) {
                    withContext(Dispatchers.IO) {
                        repo.ensureLoaded()
                    }
                }
                fontSizeSp = repo.getFontSizeSp()
                lastRead = repo.getLastReadPosition()
                otherLastRead = repo.getOtherLastRead()?.let { Pair(it.first, it.second) }
                bookmarks = repo.getBookmarks()
                isReady = true
                updateCameraCutoutPadding()
                // Cloud sync: restore the Google sign-in (if any) and sync right away.
                cloudSync.start()
            }

            // Data from another device was merged in: show it.
            LaunchedEffect(remoteDataVersion) {
                if (remoteDataVersion > 0) {
                    lastRead = repo.getLastReadPosition()
                    otherLastRead = repo.getOtherLastRead()?.let { Pair(it.first, it.second) }
                    bookmarks = repo.getBookmarks()
                }
            }

            CompositionLocalProvider(
                LocalAppTheme provides currentTheme,
                LocalThemeColors provides themeColors,
                LocalTajweedEnabled provides isTajweedEnabled,
                LocalAppStrings provides appStrings,
                LocalLayoutDirection provides appLayoutDirection
            ) {
                if (!isReady) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(themeColors.background),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = themeColors.accentEmerald
                        )
                    }
                } else {
                    val currentSurahId = activeSurahIdState
                    if (currentSurahId == 0) {
                        HomeScreen(
                            repo = repo,
                            cutout = cutoutPaddingState,
                            lastRead = lastRead,
                            otherLastRead = otherLastRead,
                            bookmarks = bookmarks,
                            tilawaEngine = tilawaEngine,
                            onRequestMicPermission = { onGranted ->
                                requestMicPermissionAndRun(onGranted)
                            },
                            onOpenSurah = { surahId, initialVerse ->
                                tilawaEngine.stopListening()
                                activeInitialVerseState = initialVerse
                                currentReadingVerseNumber = initialVerse
                                activeSurahIdState = surahId
                                repo.saveLastReadPosition(surahId, initialVerse)
                                lastRead = Pair(surahId, initialVerse)
                            },
                            onOpenSurahFromVoice = { surahId, initialVerse ->
                                if (!voiceFollowEnabled) {
                                    voiceFollowEnabled = true
                                    repo.saveVoiceFollowEnabled(true)
                                }
                                activeInitialVerseState = initialVerse
                                currentReadingVerseNumber = initialVerse
                                activeSurahIdState = surahId
                                repo.saveLastReadPosition(surahId, initialVerse)
                                lastRead = Pair(surahId, initialVerse)
                            },
                            onRemoveBookmark = { surahId, verseNum ->
                                repo.removeBookmark(surahId, verseNum)
                                bookmarks = repo.getBookmarks()
                                Toast.makeText(
                                    this@MainActivity,
                                    appStrings.bookmarkRemovedToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onOpenHistory = {
                                showHistory = true
                            },
                            onOpenSettings = {
                                showSettingsDialog = true
                            }
                        )
                    } else {
                        ContinuousReaderScreen(
                            surahId = currentSurahId,
                            initialVerse = activeInitialVerseState,
                            fontSizeSp = fontSizeSp,
                            onFontSizeChange = { newSize ->
                                fontSizeSp = newSize
                                repo.saveFontSizeSp(newSize)
                            },
                            cutout = cutoutPaddingState,
                            repo = repo,
                            bookmarks = bookmarks,
                            onToggleBookmark = { surahId, verseNum ->
                                vibrateLight()
                                val added = repo.toggleBookmark(surahId, verseNum)
                                bookmarks = repo.getBookmarks()
                                val msg = if (added) {
                                    appStrings.bookmarkAddedToast
                                } else {
                                    appStrings.bookmarkRemovedToast
                                }
                                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                added
                            },
                            onNavigateToSurah = { targetSurahId, targetVerse ->
                                activeInitialVerseState = targetVerse
                                currentReadingVerseNumber = targetVerse
                                activeSurahIdState = targetSurahId
                                repo.saveLastReadPosition(targetSurahId, targetVerse)
                                lastRead = Pair(targetSurahId, targetVerse)
                            },
                            onSaveReadingPosition = { surahId, verseNum ->
                                currentReadingVerseNumber = verseNum
                                repo.saveLastReadPosition(surahId, verseNum)
                                lastRead = Pair(surahId, verseNum)
                            },
                            onBackToHome = {
                                tilawaEngine.stopListening()
                                activeSurahIdState = 0
                            },
                            onOpenSettings = {
                                showSettingsDialog = true
                            },
                            tilawaEngine = tilawaEngine,
                            voiceFollowEnabled = voiceFollowEnabled,
                            voiceMistakesEnabled = voiceMistakesEnabled,
                            voiceHighlightOpacity = voiceHighlightOpacity,
                            voiceVibrateEnabled = voiceVibrateEnabled,
                            voiceVibrateStrength = voiceVibrateStrength,
                            autoNextSurah = autoNextSurah,
                            onVibrateAlert = { strength -> triggerMistakeVibration(strength) },
                            onRequestMicPermission = { onGranted ->
                                requestMicPermissionAndRun(onGranted)
                            }
                        )
                    }

                    if (showHistory) {
                        ReadingHistoryPage(
                            repo = repo,
                            refreshKey = remoteDataVersion,
                            onOpen = { surahId, verse ->
                                showHistory = false
                                tilawaEngine.stopListening()
                                activeInitialVerseState = verse
                                currentReadingVerseNumber = verse
                                activeSurahIdState = surahId
                                repo.saveLastReadPosition(surahId, verse)
                                lastRead = Pair(surahId, verse)
                            },
                            onDismiss = { showHistory = false }
                        )
                    }

                    if (showSettingsDialog) {
                        SettingsDialog(
                            currentTheme = currentTheme,
                            onThemeSelect = { newTheme ->
                                currentTheme = newTheme
                                repo.saveAppTheme(newTheme.id)
                            },
                            currentLanguage = currentLanguage,
                            onLanguageSelect = { newLang ->
                                currentLanguage = newLang
                                repo.saveAppLanguage(newLang.code)
                            },
                            isTajweedEnabled = isTajweedEnabled,
                            onTajweedEnabledChange = { enabled ->
                                isTajweedEnabled = enabled
                                repo.saveTajweedEnabled(enabled)
                            },
                            fontSizeSp = fontSizeSp,
                            onFontSizeChange = { newSize ->
                                fontSizeSp = newSize
                                repo.saveFontSizeSp(newSize)
                            },
                            autoScrollSpeed = autoScrollSpeed,
                            onAutoScrollSpeedChange = { newSpeed ->
                                autoScrollSpeed = newSpeed
                                repo.saveAutoScrollSpeed(newSpeed)
                            },
                            voiceFollowEnabled = voiceFollowEnabled,
                            onVoiceFollowEnabledChange = { enabled ->
                                voiceFollowEnabled = enabled
                                repo.saveVoiceFollowEnabled(enabled)
                                if (!enabled) tilawaEngine.stopListening()
                            },
                            voiceMistakesEnabled = voiceMistakesEnabled,
                            onVoiceMistakesEnabledChange = { enabled ->
                                voiceMistakesEnabled = enabled
                                repo.saveVoiceMistakesEnabled(enabled)
                                tilawaEngine.checkPronunciation = enabled
                            },
                            voiceHighlightOpacity = voiceHighlightOpacity,
                            onVoiceHighlightOpacityChange = { newOpacity ->
                                voiceHighlightOpacity = newOpacity
                                repo.saveVoiceHighlightOpacity(newOpacity)
                            },
                            autoNextSurah = autoNextSurah,
                            onAutoNextSurahChange = { enabled ->
                                autoNextSurah = enabled
                                repo.saveAutoNextSurahEnabled(enabled)
                            },
                            voiceVibrateEnabled = voiceVibrateEnabled,
                            onVoiceVibrateEnabledChange = { enabled ->
                                voiceVibrateEnabled = enabled
                                repo.saveVoiceVibrateEnabled(enabled)
                                if (enabled) triggerMistakeVibration(voiceVibrateStrength)
                            },
                            voiceVibrateStrength = voiceVibrateStrength,
                            onVoiceVibrateStrengthChange = { newStrength ->
                                voiceVibrateStrength = newStrength
                                repo.saveVoiceVibrateStrength(newStrength)
                            },
                            onPreviewVibration = { strength -> triggerMistakeVibration(strength) },
                            onExportBackupXml = {
                                exportBackupLauncher.launch(repo.generateBackupFileName())
                            },
                            onImportBackupXml = {
                                onBackupRestoredCallback = {
                                    lastRead = repo.getLastReadPosition()
                                    bookmarks = repo.getBookmarks()
                                }
                                importBackupLauncher.launch(arrayOf("application/xml", "text/xml", "*/*"))
                            },
                            tilawaEngine = tilawaEngine,
                            repo = repo,
                            cloudSync = cloudSync,
                            onCloudSignIn = { cloudSync.signIn(this@MainActivity) },
                            onDismiss = {
                                showSettingsDialog = false
                            }
                        )
                    }
                }
            }
        }
    }

    private fun updateCameraCutoutPadding() {
        try {
            val density = resources.displayMetrics.density.coerceAtLeast(1f)
            var topPx = 0
            var leftPx = 0
            var rightPx = 0
            var bottomPx = 0

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val rootInsets = window.decorView.rootWindowInsets
                val cutout = rootInsets?.displayCutout
                if (cutout != null) {
                    topPx = cutout.safeInsetTop
                    leftPx = cutout.safeInsetLeft
                    rightPx = cutout.safeInsetRight
                    bottomPx = cutout.safeInsetBottom
                }
            }

            cutoutPaddingState = CameraCutoutPadding(
                topDp = (topPx / density).dp,
                leftDp = (leftPx / density).dp,
                rightDp = (rightPx / density).dp,
                bottomDp = (bottomPx / density).dp
            )
        } catch (_: Exception) {
        }
    }

    private fun vibrateLight() {
        try {
            @Suppress("DEPRECATION")
            val v = getSystemService(VIBRATOR_SERVICE) as? Vibrator
            if (v != null && v.hasVibrator()) {
                v.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }

    private fun applyFullScreen() {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyFullScreen()
        updateCameraCutoutPadding()
        window.decorView.postDelayed({ updateCameraCutoutPadding() }, 150)
    }

    override fun onResume() {
        super.onResume()
        inBackground = false
        lastProgressMs = System.currentTimeMillis()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.keepScreenOn = true
        applyFullScreen()
        updateCameraCutoutPadding()
        if (::cloudSync.isInitialized) cloudSync.onForeground()
        if (::tilawaEngine.isInitialized) tilawaEngine.checkForNewModel()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.decorView.keepScreenOn = true
            applyFullScreen()
            updateCameraCutoutPadding()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::repo.isInitialized && activeSurahIdState in 1..114) {
            repo.commitLastReadPosition(activeSurahIdState, currentReadingVerseNumber)
        }
    }

    override fun onStop() {
        super.onStop()
        if (::tilawaEngine.isInitialized) {
            if (UiPrefs.backgroundTracking && tilawaEngine.state.value.isListening) {
                // Keep following the recitation in the background (stops by itself after a long silence).
                inBackground = true
                lastProgressMs = System.currentTimeMillis()
            } else {
                tilawaEngine.stopListening()
            }
        }
        if (::repo.isInitialized && activeSurahIdState in 1..114) {
            repo.commitLastReadPosition(activeSurahIdState, currentReadingVerseNumber)
        }
        // Going to the background: send pending changes to the cloud now.
        if (::cloudSync.isInitialized) cloudSync.onBackground()
    }

    override fun onDestroy() {
        VoiceKeepAliveService.onStopRequested = null
        VoiceKeepAliveService.stop(this)
        if (::tilawaEngine.isInitialized) {
            tilawaEngine.destroy()
        }
        displayListener?.let { listener ->
            val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            dm?.unregisterDisplayListener(listener)
        }
        super.onDestroy()
    }
}
