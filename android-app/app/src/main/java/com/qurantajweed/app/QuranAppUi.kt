package com.qurantajweed.app

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppTheme(
    val id: String,
    val titleArabic: String,
    val descriptionArabic: String
) {
    OLED("oled", "أوليد (أسود عميق)", "شاشة سوداء نقية 100% موفرة للطاقة"),
    DARK("dark", "داكن (رمادي كحلي)", "خلفية داكنة هادئة غير معتمة بالكامل"),
    SEPIA("sepia", "أصفر (راحة العين)", "ورق مصحف دافئ يقلل إجهاد العين"),
    LIGHT("light", "أبيض (نهاري)", "خلفية بيضاء نقية مع خطوط واضحة")
}

data class ThemeColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSubtle: Color,
    val accentEmerald: Color,
    val accentGold: Color,
    val pillBackground: Color,
    val pillBorder: Color
)

fun getThemeColors(theme: AppTheme): ThemeColors {
    return when (theme) {
        AppTheme.OLED -> ThemeColors(
            isDark = true,
            background = Color(0xFF000000),
            cardSurface = Color(0xFF0B0B0E),
            cardBorder = Color(0xFF1F1F26),
            textPrimary = Color(0xFFFFFFFF),
            textSubtle = Color(0xFFA1A1AA),
            accentEmerald = Color(0xFF10B981),
            accentGold = Color(0xFFD9A441),
            pillBackground = Color(0xFF141419),
            pillBorder = Color(0xFF272732)
        )
        AppTheme.DARK -> ThemeColors(
            isDark = true,
            background = Color(0xFF15161E),
            cardSurface = Color(0xFF1E212D),
            cardBorder = Color(0xFF2E3245),
            textPrimary = Color(0xFFF3F4F6),
            textSubtle = Color(0xFF9CA3AF),
            accentEmerald = Color(0xFF10B981),
            accentGold = Color(0xFFE5B558),
            pillBackground = Color(0xFF272B3B),
            pillBorder = Color(0xFF383D53)
        )
        AppTheme.SEPIA -> ThemeColors(
            isDark = false,
            background = Color(0xFFFBF1D8),
            cardSurface = Color(0xFFF3E7C8),
            cardBorder = Color(0xFFDFCFAF),
            textPrimary = Color(0xFF241B12),
            textSubtle = Color(0xFF786956),
            accentEmerald = Color(0xFF0F766E),
            accentGold = Color(0xFF9E680E),
            pillBackground = Color(0xFFE9DAC0),
            pillBorder = Color(0xFFD4C19C)
        )
        AppTheme.LIGHT -> ThemeColors(
            isDark = false,
            background = Color(0xFFF8FAFC),
            cardSurface = Color(0xFFFFFFFF),
            cardBorder = Color(0xFFE2E8F0),
            textPrimary = Color(0xFF0F172A),
            textSubtle = Color(0xFF64748B),
            accentEmerald = Color(0xFF059669),
            accentGold = Color(0xFFB45309),
            pillBackground = Color(0xFFF1F5F9),
            pillBorder = Color(0xFFCBD5E1)
        )
    }
}

val LocalAppTheme = compositionLocalOf { AppTheme.OLED }
val LocalThemeColors = compositionLocalOf { getThemeColors(AppTheme.OLED) }
val LocalTajweedEnabled = compositionLocalOf { true }

private val OledBlack: Color
    @Composable
    get() = LocalThemeColors.current.background

private val CardSurface: Color
    @Composable
    get() = LocalThemeColors.current.cardSurface

private val CardBorder: Color
    @Composable
    get() = LocalThemeColors.current.cardBorder

private val EmeraldAccent: Color
    @Composable
    get() = LocalThemeColors.current.accentEmerald

private val GoldAccent: Color
    @Composable
    get() = LocalThemeColors.current.accentGold

private val SubtleText: Color
    @Composable
    get() = LocalThemeColors.current.textSubtle

private val PureWhite: Color
    @Composable
    get() = LocalThemeColors.current.textPrimary

private val PillBackground: Color
    @Composable
    get() = LocalThemeColors.current.pillBackground

private val PillBorder: Color
    @Composable
    get() = LocalThemeColors.current.pillBorder

data class CameraCutoutPadding(
    val topDp: Dp = 0.dp,
    val leftDp: Dp = 0.dp,
    val rightDp: Dp = 0.dp,
    val bottomDp: Dp = 0.dp
)

@Composable
fun HomeScreen(
    repo: QuranRepository,
    cutout: CameraCutoutPadding,
    lastRead: Pair<Int, Int>?,
    otherLastRead: Pair<Int, Int>?,
    bookmarks: List<BookmarkEntry>,
    tilawaEngine: TilawaRecitationEngine,
    onRequestMicPermission: (onGranted: () -> Unit) -> Unit,
    onOpenSurah: (surahId: Int, initialVerse: Int) -> Unit,
    onOpenSurahFromVoice: (surahId: Int, initialVerse: Int) -> Unit,
    onRemoveBookmark: (surahId: Int, verseNumber: Int) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tilawaState by tilawaEngine.state.collectAsState()
    LaunchedEffect(Unit) { tilawaEngine.refreshModelStatus() }

    // Direct Recitation from Home: as soon as Tilawa identifies the recited Surah & Ayah, jump straight to it!
    LaunchedEffect(tilawaState.activeWord, tilawaState.trackingState, tilawaState.isListening, tilawaState.isFreeMode) {
        if (!tilawaState.isListening || !tilawaState.isFreeMode) return@LaunchedEffect
        val pos = tilawaState.activeWord ?: return@LaunchedEffect
        if (pos.surah in 1..114 && pos.ayah > 0 && (tilawaState.trackingState == "locked" || pos.confidence >= 0.45f)) {
            onOpenSurahFromVoice(pos.surah, pos.ayah)
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = السور, 1 = العلامات المرجعية

    val surahIconsFont = remember { FontFamily(repo.surahIconsTypeface) }
    val uthmaniFont = remember { FontFamily(repo.uthmaniTypeface) }

    val matchingSurahs = remember(searchQuery) { repo.searchSurahs(searchQuery) }
    val matchingVerses = remember(searchQuery) {
        if (searchQuery.trim().isNotEmpty()) repo.searchVerses(searchQuery, limit = 150) else emptyList()
    }

    val strings = LocalAppStrings.current
    val appDir = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val startCutout = if (strings.isArabic) cutout.rightDp else cutout.leftDp
    val endCutout = if (strings.isArabic) cutout.leftDp else cutout.rightDp

    CompositionLocalProvider(LocalLayoutDirection provides appDir) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack)
                .padding(
                    top = cutout.topDp.coerceAtLeast(16.dp),
                    start = startCutout.coerceAtLeast(12.dp),
                    end = endCutout.coerceAtLeast(12.dp),
                    bottom = cutout.bottomDp
                )
        ) {
            // Top Title + Continue Reading Button
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(EmeraldAccent.copy(alpha = 0.14f))
                        .border(1.dp, EmeraldAccent.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "۞",
                        color = EmeraldAccent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appTitle,
                        color = PureWhite,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                // Update available: glowing green arrow (opens the in-app update dialog)
                val updateState by AppUpdater.state.collectAsState()
                var showUpdateDialog by remember { mutableStateOf(false) }
                if (updateState.phase != UpdatePhase.IDLE) {
                    val glow by rememberInfiniteTransition(label = "updateGlow").animateFloat(
                        initialValue = 0.35f, targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glowAlpha"
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(10.dp * glow, CircleShape, ambientColor = EmeraldAccent, spotColor = EmeraldAccent)
                            .clip(CircleShape)
                            .background(EmeraldAccent.copy(alpha = 0.16f + 0.14f * glow))
                            .border(1.5.dp, EmeraldAccent.copy(alpha = 0.5f + 0.5f * glow), CircleShape)
                            .clickable { showUpdateDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        val arrowColor = EmeraldAccent
                        androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                            val w = size.width; val h = size.height
                            val sw = 2.6.dp.toPx()
                            val c = arrowColor
                            drawLine(c, androidx.compose.ui.geometry.Offset(w / 2, h * 0.12f), androidx.compose.ui.geometry.Offset(w / 2, h * 0.82f), sw, androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(c, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.55f), androidx.compose.ui.geometry.Offset(w / 2, h * 0.86f), sw, androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(c, androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.55f), androidx.compose.ui.geometry.Offset(w / 2, h * 0.86f), sw, androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }
                }
                if (showUpdateDialog && updateState.phase != UpdatePhase.IDLE) {
                    UpdateDialog(updateState, onDismiss = { showUpdateDialog = false })
                }

                // Reading History Button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PillBackground)
                        .border(1.dp, PillBorder, CircleShape)
                        .clickable { onOpenHistory() },
                    contentAlignment = Alignment.Center
                ) {
                    HistoryIcon(color = PureWhite, modifier = Modifier.size(22.dp))
                }

                // Settings Button (⚙)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PillBackground)
                        .border(1.dp, PillBorder, CircleShape)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚙",
                        color = PureWhite,
                        fontSize = 20.sp
                    )
                }
            }

            // Friday Al-Kahf Reminder Card (Displayed prominently every Friday)
            val isFriday = remember {
                val cal = java.util.Calendar.getInstance()
                cal.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY
            }
            if (isFriday) {
                val fridayShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onOpenSurah(18, 1) },
                    shape = fridayShape,
                    color = GoldAccent.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(GoldAccent.copy(alpha = 0.18f))
                                    .border(1.dp, GoldAccent.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🕌", fontSize = 18.sp)
                            }
                            Column {
                                Text(
                                    text = strings.fridayKahfTitle,
                                    color = GoldAccent,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.fridayKahfSubtitle,
                                    color = SubtleText,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Text(
                            text = strings.readNowArrow,
                            color = GoldAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Dedicated Continue Reading Card. Each device keeps its own place: when this device and the other one
            // (web) are at two different places, the card is split in two halves, each in its own colour.
            val ownPos = lastRead
            val webPos = otherLastRead
            if (ownPos != null && webPos != null && ownPos != webPos) {
                val webColor = Color(0xFF60A5FA)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    @Composable
                    fun Half(pos: Pair<Int, Int>, icon: String, color: Color, modifier: Modifier) {
                        val sInfo = repo.getSurah(pos.first)
                        val page = remember(pos.first, pos.second) {
                            repo.getVersesForSurah(pos.first).find { it.verseNumber == pos.second }?.page ?: sInfo.startPage
                        }
                        Surface(
                            modifier = modifier.fillMaxHeight().clickable { onOpenSurah(pos.first, pos.second) },
                            shape = RoundedCornerShape(18.dp),
                            color = color.copy(alpha = 0.13f),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, color.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(text = icon, fontSize = 15.sp)
                                    Text(
                                        text = strings.surahName(sInfo),
                                        color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = strings.continueSubtext(page, pos.second),
                                    color = SubtleText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Half(ownPos, "📱", EmeraldAccent, Modifier.weight(1f))
                    Half(webPos, "🌐", webColor, Modifier.weight(1f))
                }
            } else {
            val resume = lastRead ?: otherLastRead
            if (resume != null) {
                val lastSurah = repo.getSurah(resume.first)
                val lastPage = remember(resume.first, resume.second) {
                    repo.getVersesForSurah(resume.first)
                        .find { it.verseNumber == resume.second }?.page ?: lastSurah.startPage
                }
                val continueShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onOpenSurah(resume.first, resume.second) },
                    shape = continueShape,
                    color = EmeraldAccent.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, EmeraldAccent.copy(alpha = 0.50f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldAccent.copy(alpha = 0.18f))
                                    .border(1.dp, EmeraldAccent.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🔖", fontSize = 18.sp)
                            }
                            Column {
                                Text(
                                    text = strings.continueReadingPrefix(strings.surahName(lastSurah)),
                                    color = EmeraldAccent,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.continueSubtext(lastPage, resume.second),
                                    color = SubtleText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = strings.continueArrow,
                            color = EmeraldAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            }

            // Compact Search Bar + Direct Recitation Button (only when offline model is downloaded)
            val searchShape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(searchShape)
                        .background(CardSurface)
                        .border(
                            width = 1.dp,
                            color = if (searchQuery.isNotEmpty()) EmeraldAccent.copy(alpha = 0.65f) else CardBorder,
                            shape = searchShape
                        )
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "🔍",
                                fontSize = 14.sp
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = strings.searchPlaceholder,
                                        color = SubtleText.copy(alpha = 0.7f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = PureWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = if (strings.isArabic) TextAlign.Right else TextAlign.Left
                                    ),
                                    cursorBrush = SolidColor(EmeraldAccent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF27272A))
                                    .clickable { searchQuery = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✕",
                                    color = PureWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (tilawaState.isModelDownloaded) {
                    val isDirectActive = tilawaState.isFreeMode && (tilawaState.isListening || tilawaState.isInitializing)
                    Row(
                        modifier = Modifier
                            .clip(searchShape)
                            .background(
                                if (isDirectActive) EmeraldAccent.copy(alpha = 0.24f)
                                else EmeraldAccent.copy(alpha = 0.14f)
                            )
                            .border(
                                width = if (isDirectActive) 1.5.dp else 1.dp,
                                color = if (isDirectActive) EmeraldAccent else EmeraldAccent.copy(alpha = 0.55f),
                                shape = searchShape
                            )
                            .clickable {
                                if (isDirectActive) {
                                    tilawaEngine.stopListening()
                                } else {
                                    onRequestMicPermission {
                                        tilawaEngine.startFreeListening()
                                    }
                                }
                            }
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isDirectActive) {
                            Box(
                                modifier = Modifier
                                    .size((7f + tilawaState.micLevel * 4f).dp)
                                    .clip(CircleShape)
                                    .background(if (tilawaState.isListening) EmeraldAccent else GoldAccent)
                            )
                        }
                        Text(
                            text = when {
                                tilawaState.isFreeMode && tilawaState.isInitializing -> strings.directReciteStarting
                                tilawaState.isFreeMode && tilawaState.isListening -> strings.directReciteListening
                                else -> strings.directReciteBtn
                            },
                            color = EmeraldAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Tabs (السور / العلامات المرجعية) when not searching
            if (searchQuery.trim().isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TabPillButton(
                        title = strings.surahsTabTitle(114),
                        isSelected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    TabPillButton(
                        title = strings.bookmarksTabTitle(bookmarks.size),
                        isSelected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Main Content List
            if (searchQuery.trim().isNotEmpty()) {
                SearchResultsList(
                    matchingSurahs = matchingSurahs,
                    matchingVerses = matchingVerses,
                    repo = repo,
                    surahIconsFont = surahIconsFont,
                    uthmaniFont = uthmaniFont,
                    onOpenSurah = onOpenSurah
                )
            } else if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(repo.surahs, key = { it.id }) { surah ->
                        SurahCardRow(
                            surah = surah,
                            surahIconsFont = surahIconsFont,
                            onClick = { onOpenSurah(surah.id, 1) }
                        )
                    }
                }
            } else {
                BookmarksListView(
                    bookmarks = bookmarks,
                    repo = repo,
                    uthmaniFont = uthmaniFont,
                    onOpenVerse = onOpenSurah,
                    onRemoveBookmark = onRemoveBookmark
                )
            }
        }
    }
}

@Composable
private fun TabPillButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(tabShape)
            .background(if (isSelected) EmeraldAccent.copy(alpha = 0.16f) else CardSurface)
            .border(
                width = 1.dp,
                color = if (isSelected) EmeraldAccent.copy(alpha = 0.65f) else CardBorder,
                shape = tabShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) EmeraldAccent else SubtleText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SurahCardRow(
    surah: SurahInfo,
    surahIconsFont: FontFamily,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(22.dp)
    val badgeShape = RoundedCornerShape(16.dp)
    val badgeBg = EmeraldAccent.copy(alpha = 0.14f)
    val badgeBorder = EmeraldAccent.copy(alpha = 0.45f)
    val pageShape = RoundedCornerShape(999.dp)

    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(CardSurface)
            .border(1.dp, CardBorder, cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Surah Number Badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, badgeShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.formatNumber(surah.id),
                    color = EmeraldAccent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Surah Title — centered vertically
            Text(
                text = strings.surahTitlePrefix(strings.surahName(surah)),
                color = PureWhite,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Calligraphic Surah Name Icon + Page Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = surah.iconChar,
                fontFamily = surahIconsFont,
                color = GoldAccent,
                fontSize = 30.sp,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .clip(pageShape)
                    .background(PillBackground)
                    .border(1.dp, PillBorder, pageShape)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.pageShort(surah.startPage),
                    color = PureWhite.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    matchingSurahs: List<SurahInfo>,
    matchingVerses: List<VerseData>,
    repo: QuranRepository,
    surahIconsFont: FontFamily,
    uthmaniFont: FontFamily,
    onOpenSurah: (surahId: Int, initialVerse: Int) -> Unit
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (matchingSurahs.isNotEmpty()) {
            item(key = "header_surahs") {
                Text(
                    text = strings.matchingSurahsTitle(matchingSurahs.size),
                    color = EmeraldAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            items(matchingSurahs, key = { "surah_${it.id}" }) { surah ->
                SurahCardRow(
                    surah = surah,
                    surahIconsFont = surahIconsFont,
                    onClick = { onOpenSurah(surah.id, 1) }
                )
            }
        }

        item(key = "header_verses") {
            Text(
                text = strings.matchingVersesTitle(matchingVerses.size, matchingVerses.size >= 150),
                color = GoldAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }

        if (matchingVerses.isEmpty() && matchingSurahs.isEmpty()) {
            item(key = "empty_search") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noSearchResults,
                        color = SubtleText,
                        fontSize = 16.sp
                    )
                }
            }
        } else {
            items(matchingVerses, key = { "verse_${it.verseKey}" }) { verse ->
                val surah = repo.getSurah(verse.surahId)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardSurface)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .clickable { onOpenSurah(verse.surahId, verse.verseNumber) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EmeraldAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.searchVerseHeader(surah.id, strings.surahName(surah), verse.verseNumber),
                                    color = EmeraldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = strings.searchVerseMeta(verse.page, verse.juz),
                            color = SubtleText,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        text = "${verse.uthmaniText} ﴿${QuranRepository.toArabicDigits(verse.verseNumber)}﴾",
                        fontFamily = uthmaniFont,
                        color = PureWhite,
                        fontSize = 22.sp,
                        lineHeight = 38.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BookmarksListView(
    bookmarks: List<BookmarkEntry>,
    repo: QuranRepository,
    uthmaniFont: FontFamily,
    onOpenVerse: (surahId: Int, verseNumber: Int) -> Unit,
    onRemoveBookmark: (surahId: Int, verseNumber: Int) -> Unit
) {
    val strings = LocalAppStrings.current
    if (bookmarks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🔖",
                    fontSize = 36.sp
                )
                Text(
                    text = strings.noBookmarksTitle,
                    color = PureWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.noBookmarksHint,
                    color = SubtleText,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(bookmarks, key = { it.verseKey }) { entry ->
                val surah = repo.getSurah(entry.surahId)
                val verse = repo.getVersesForSurah(entry.surahId).getOrNull(entry.verseNumber - 1)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardSurface)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .clickable { onOpenVerse(entry.surahId, entry.verseNumber) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.bookmarkItemTitle(strings.surahName(surah), entry.verseNumber),
                                    color = GoldAccent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (verse != null) {
                                Text(
                                    text = strings.pageShort(verse.page),
                                    color = SubtleText,
                                    fontSize = 12.5.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2A1215))
                                .clickable { onRemoveBookmark(entry.surahId, entry.verseNumber) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = strings.removeLabel,
                                color = Color(0xFFF87171),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (verse != null) {
                        Text(
                            text = "${verse.uthmaniText} ﴿${QuranRepository.toArabicDigits(verse.verseNumber)}﴾",
                            fontFamily = uthmaniFont,
                            color = PureWhite,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    // Where it was added and when (the original time, as recorded on that device)
                    val addedAt = java.text.DateFormat.getDateTimeInstance(
                        java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT,
                        if (strings.isArabic) java.util.Locale("ar") else java.util.Locale.ENGLISH
                    ).format(java.util.Date(entry.timestamp))
                    Text(
                        text = listOfNotNull(strings.sourceName(entry.source), addedAt).joinToString(" • "),
                        color = SubtleText,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ContinuousReaderScreen(
    surahId: Int,
    initialVerse: Int,
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit,
    cutout: CameraCutoutPadding,
    repo: QuranRepository,
    bookmarks: List<BookmarkEntry>,
    onToggleBookmark: (surahId: Int, verseNumber: Int) -> Boolean,
    onNavigateToSurah: (surahId: Int, initialVerse: Int) -> Unit,
    onSaveReadingPosition: (surahId: Int, verseNumber: Int) -> Unit,
    onBackToHome: () -> Unit,
    onOpenSettings: () -> Unit,
    tilawaEngine: TilawaRecitationEngine,
    voiceFollowEnabled: Boolean,
    voiceMistakesEnabled: Boolean,
    voiceHighlightOpacity: Float,
    voiceVibrateEnabled: Boolean,
    voiceVibrateStrength: Float,
    autoNextSurah: Boolean,
    onVibrateAlert: (Float) -> Unit,
    onRequestMicPermission: (onGranted: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val tilawaState by tilawaEngine.state.collectAsState()
    val surah = remember(surahId) { repo.getSurah(surahId) }
    val verses = remember(surahId) { repo.getVersesForSurah(surahId) }
    val bookmarkedSet = remember(bookmarks, surahId) {
        bookmarks.filter { it.surahId == surahId }.map { it.verseNumber }.toHashSet()
    }

    // Switching Surahs (by hand or automatically) keeps the voice tracker on: it restarts on the new Surah.
    // (Free Recitation keeps running by itself.)
    LaunchedEffect(surahId) {
        if ((tilawaState.isListening || tilawaState.isInitializing) && !tilawaState.isFreeMode) {
            val maxAyah = verses.lastOrNull()?.verseNumber ?: surah.versesCount
            tilawaEngine.startListening(surahId, (initialVerse - 1).coerceIn(1, maxAyah), maxAyah)
        }
    }

    var controlsVisible by remember { mutableStateOf(false) }
    var selectedVerse by remember { mutableStateOf<VerseData?>(null) }
    var showQuickJumpModal by remember { mutableStateOf(false) }

    // Auto-scroll state & speed (persisted in repository)
    var autoScrollActive by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableFloatStateOf(repo.getAutoScrollSpeed()) }

    // Header item is index 0, Bismillah/Spacer is index 1 -> Quran lines always start at index 2
    val hasBismillah = surahId != 1 && surahId != 9
    val headerItemsCount = 2

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Smooth 60fps auto-scroll loop that NEVER stops on user touch or manual dragging
    LaunchedEffect(autoScrollActive, autoScrollSpeed, surahId) {
        if (!autoScrollActive) return@LaunchedEffect
        while (autoScrollActive && isActive) {
            try {
                var lastNanos = 0L
                while (autoScrollActive && isActive) {
                    val frameNanos = withFrameNanos { it }
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                        // Speed 1.0x = ~38 px/sec
                        val dy = autoScrollSpeed * 38f * deltaSec
                        val consumed = listState.scrollBy(dy)
                        if (consumed == 0f && !listState.canScrollForward) {
                            autoScrollActive = false
                            break
                        }
                    }
                    lastNanos = frameNanos
                }
            } catch (e: CancellationException) {
                // If a user touch/drag interrupted scrollBy, do NOT stop autoScrollActive!
                // Only propagate cancellation if the coroutine itself or autoScrollActive was cancelled.
                if (!isActive || !autoScrollActive) {
                    throw e
                }
                // Wait briefly for the user touch gesture to settle, then seamlessly resume scrolling
                delay(60L)
            } catch (_: Exception) {
                delay(60L)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack)
        ) {
            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val density = LocalDensity.current

            // Full screen width utilization:
            // - In portrait: no camera cutout on sides, use 3.dp edge buffer
            // - In landscape: respect cutout ONLY on the specific side where camera is located; other side uses 3.dp
            val edgeBufferDp = 3.dp
            val safeRightDp = if (isLandscape) {
                if (cutout.rightDp > 0.dp) cutout.rightDp else edgeBufferDp
            } else {
                edgeBufferDp
            }
            val safeLeftDp = if (isLandscape) {
                if (cutout.leftDp > 0.dp) cutout.leftDp else edgeBufferDp
            } else {
                edgeBufferDp
            }
            val safeTopDp = cutout.topDp.coerceAtLeast(4.dp)
            val safeBottomDp = cutout.bottomDp.coerceAtLeast(4.dp)

            val availableWidthPx = with(density) {
                (maxWidth - safeRightDp - safeLeftDp).toPx().coerceAtLeast(200f)
            }

            // In landscape mode, use available width with comfortable side margins for maximum immersive view
            val lineBreakWidthPx = availableWidthPx
            val containerHeightPx = with(density) { maxHeight.toPx() }
            val lineHeightPx = fontSizeSp * density.density * 1.94f
            val halfScreenLines = ((containerHeightPx * 0.38f) / lineHeightPx).toInt().coerceAtLeast(0)

            // Build continuous centered lines where every Ayah starts immediately after the previous Ayah on the same line
            val centeredLines = remember(
                surahId,
                verses,
                fontSizeSp,
                lineBreakWidthPx,
                configuration.orientation,
                density.density
            ) {
                buildCenteredSurahLines(
                    verses = verses,
                    fontSizeSp = fontSizeSp,
                    densityPxPerDp = density.density,
                    availableWidthPx = lineBreakWidthPx,
                    repo = repo
                )
            }

            // Real-time tracking of the currently visible Ayah number
            var currentReadingVerseNumber by remember(surahId) { mutableIntStateOf(initialVerse) }
            var lastTrackedOrientation by remember(surahId) { mutableIntStateOf(configuration.orientation) }
            var lastTrackedFontSize by remember(surahId) { mutableFloatStateOf(fontSizeSp) }

            // Voice-driven scrolling + fast altered-word (RED) & skipped-word/ayah (YELLOW) detection + vibration
            var lastVoiceScrolledLine by remember(surahId) { mutableIntStateOf(-1) }
            var lastLockedPos by remember(surahId) { mutableStateOf<TilawaWordPosition?>(null) }
            val jumpedSkippedWords = remember(surahId) { mutableStateMapOf<String, String>() }
            val vibratedMistakeIds = remember(surahId) { mutableSetOf<String>() }
            var lastVibrateMs by remember(surahId) { mutableLongStateOf(0L) }

            // Direct Recitation (Free Mode) Surah Lock:
            // Initially allows switching Surahs while disambiguating overlapping verses.
            // Once the reciter steadily reads 2+ ayahs (or 12+ words) in this Surah, locks onto this Surah
            // so accidental jumps to another Surah are treated as RED mistakes instead of switching Surahs.
            val confirmedAyahsInSurah = remember(surahId) { mutableSetOf<Int>() }
            val confirmedWordsInSurah = remember(surahId) { mutableSetOf<String>() }
            var isFreeSurahLocked by remember(surahId) { mutableStateOf(false) }

            fun triggerAlertVibrationIfEnabled() {
                if (!voiceMistakesEnabled || !voiceVibrateEnabled) return
                val now = System.currentTimeMillis()
                if (now - lastVibrateMs >= 600L) {
                    lastVibrateMs = now
                    onVibrateAlert(voiceVibrateStrength)
                }
            }

            // Reset jump-skip marks and free-mode surah lock when listening restarts or mistakes are disabled/cleared
            LaunchedEffect(tilawaState.isListening, voiceMistakesEnabled, tilawaState.mistakes.isEmpty()) {
                if (!tilawaState.isListening) {
                    lastLockedPos = null
                    confirmedAyahsInSurah.clear()
                    confirmedWordsInSurah.clear()
                    isFreeSurahLocked = false
                }
                if (!voiceMistakesEnabled) {
                    jumpedSkippedWords.clear()
                    vibratedMistakeIds.clear()
                    tilawaEngine.clearMistakes()
                } else if (tilawaState.mistakes.isEmpty() && !tilawaState.isListening) {
                    jumpedSkippedWords.clear()
                    vibratedMistakeIds.clear()
                }
            }

            // Vibrate whenever the Tilawa checker reports a new mistake or skip
            LaunchedEffect(tilawaState.mistakes, voiceMistakesEnabled, voiceVibrateEnabled, voiceVibrateStrength) {
                if (!voiceMistakesEnabled || !voiceVibrateEnabled) return@LaunchedEffect
                var hasNew = false
                for (m in tilawaState.mistakes) {
                    if (m.surah == surahId && vibratedMistakeIds.add(m.id)) {
                        hasNew = true
                    }
                }
                if (hasNew) {
                    triggerAlertVibrationIfEnabled()
                }
            }

            LaunchedEffect(tilawaState.activeWord, tilawaState.isListening, tilawaState.trackingState, voiceFollowEnabled, voiceMistakesEnabled, centeredLines) {
                if (!tilawaState.isListening) return@LaunchedEffect
                val pos = tilawaState.activeWord ?: return@LaunchedEffect
                if (pos.surah in 1..114 && pos.surah != surahId) {
                    // Right after auto-advancing, the engine may still report the last word of the previous surah: stay in the new one.
                    if (autoNextSurah && pos.surah == surahId - 1 && pos.ayah >= repo.getVersesForSurah(pos.surah).size) return@LaunchedEffect
                    if (tilawaState.isFreeMode && tilawaState.trackingState == "locked" && pos.ayah > 0) {
                        val finishedCurrentSurah = lastLockedPos != null &&
                            lastLockedPos!!.ayah >= verses.size &&
                            pos.surah == surahId + 1 &&
                            pos.ayah == 1

                        if (!isFreeSurahLocked || finishedCurrentSurah) {
                            // Still disambiguating initial Surah, or legitimately finished this Surah -> allow switch
                            onNavigateToSurah(pos.surah, pos.ayah)
                        } else if (voiceMistakesEnabled) {
                            // Surah is already confirmed & locked: jumping to another Surah is a mistake (RED), NOT a navigation!
                            val prev = lastLockedPos
                            val expectedKey = if (prev != null && prev.surah == surahId) {
                                val prevVerse = verses.find { it.verseNumber == prev.ayah }
                                if (prevVerse != null && prev.word < prevVerse.words.size) {
                                    "$surahId:${prev.ayah}:${prev.word + 1}"
                                } else if (prev.ayah < verses.size) {
                                    "$surahId:${prev.ayah + 1}:1"
                                } else {
                                    prev.wordKey
                                }
                            } else {
                                "$surahId:$currentReadingVerseNumber:1"
                            }
                            if (jumpedSkippedWords[expectedKey] != "wrong_word") {
                                jumpedSkippedWords[expectedKey] = "wrong_word"
                                triggerAlertVibrationIfEnabled()
                            }
                        }
                    }
                    return@LaunchedEffect
                }
                if (centeredLines.isEmpty()) return@LaunchedEffect

                // Track steady recitation in this Surah to auto-lock Direct Recitation after 2+ ayahs or 12+ words
                if (tilawaState.isFreeMode && tilawaState.trackingState == "locked" && pos.surah == surahId) {
                    confirmedAyahsInSurah.add(pos.ayah)
                    confirmedWordsInSurah.add(pos.wordKey)
                    if (!isFreeSurahLocked && (
                            (confirmedAyahsInSurah.size >= 2 && confirmedWordsInSurah.size >= 6) ||
                                confirmedWordsInSurah.size >= 12
                            )
                    ) {
                        isFreeSurahLocked = true
                    }
                }

                // Detect altered/mispronounced words (RED) vs skipped words/ayahs (YELLOW) when locked position advances
                if (voiceMistakesEnabled && tilawaState.trackingState == "locked") {
                    val prev = lastLockedPos
                    // If reciter goes back and recites a previously marked word, clear its highlight
                    jumpedSkippedWords.remove(pos.wordKey)
                    if (prev != null && prev.surah == surahId) {
                        val dtMs = (pos.timestampMs - prev.timestampMs).coerceAtLeast(0L)
                        val hadHoldOrLossBetween = tilawaState.lastHoldOrLossMs in prev.timestampMs..pos.timestampMs

                        val gapKeys = mutableListOf<String>()
                        if (pos.ayah > prev.ayah || (pos.ayah == prev.ayah && pos.word > prev.word + 1)) {
                            for (v in verses) {
                                if (v.verseNumber < prev.ayah || v.verseNumber > pos.ayah) continue
                                val wStart = if (v.verseNumber == prev.ayah) prev.word + 1 else 1
                                val wEnd = if (v.verseNumber == pos.ayah) pos.word - 1 else v.words.size
                                for (wIdx in wStart..wEnd) {
                                    gapKeys.add("$surahId:${v.verseNumber}:$wIdx")
                                }
                            }
                        }

                        if (gapKeys.isNotEmpty()) {
                            val gapCount = gapKeys.size
                            val checkerFlaggedWrongInGap = tilawaState.mistakes.any { m ->
                                m.surah == surahId && !m.isSkip && m.wordKey in gapKeys
                            }
                            val jumpedAyahs = pos.ayah > prev.ayah + 1
                            val isSameAyah = pos.ayah == prev.ayah

                            // Wrong words (RED) and skipped words come from the recitation engine, already filtered
                            // by its recitation guard (talking / pauses don't count, marks stay until re-read).
                            // A jump of the tracker alone is NOT evidence of a wrong word: it happens when the
                            // reciter pauses, talks to someone, or the tracker reports a later word first.
                            // Fallback only: a clean jump over 1+ whole ayahs, with no hold/loss and no time spent
                            // speaking in between, is marked as skipped (YELLOW).
                            val quickJump = dtMs <= 2500L
                            val detectedClass: String? = when {
                                hadHoldOrLossBetween || checkerFlaggedWrongInGap -> null
                                jumpedAyahs && quickJump && !isSameAyah -> "skipped_passage"
                                else -> null
                            }

                            if (detectedClass != null) {
                                var addedAny = false
                                for (k in gapKeys) {
                                    if (jumpedSkippedWords[k] != detectedClass) {
                                        jumpedSkippedWords[k] = detectedClass
                                        addedAny = true
                                    }
                                }
                                if (addedAny) {
                                    triggerAlertVibrationIfEnabled()
                                }
                            }
                        }
                    }
                    lastLockedPos = pos
                }

                val targetLineIdx = centeredLines.indexOfFirst { line ->
                    line.tokens.any { t ->
                        !t.isAyahEnd && t.verse.verseNumber == pos.ayah && t.wordIndex == pos.word
                    }
                }.let { exact ->
                    if (exact >= 0) exact else centeredLines.indexOfFirst { line ->
                        line.tokens.any { it.verse.verseNumber == pos.ayah }
                    }
                }

                if (targetLineIdx >= 0 && targetLineIdx != lastVoiceScrolledLine) {
                    lastVoiceScrolledLine = targetLineIdx
                    currentReadingVerseNumber = pos.ayah
                    onSaveReadingPosition(surahId, pos.ayah)
                    val desiredTopOffsetPx = -(containerHeightPx * 0.28f).toInt()
                    try {
                        listState.animateScrollToItem(
                            index = headerItemsCount + targetLineIdx,
                            scrollOffset = desiredTopOffsetPx
                        )
                    } catch (_: Exception) {
                        // Ignore interruption if user manually scrolled
                    }
                }
            }

            // Auto-advance: after the last word or two of the last ayah of the surah, wait a moment (so the reader can
            // finish the last word) and open the next surah. Every newly tracked word restarts the wait.
            LaunchedEffect(tilawaState.activeWord, tilawaState.trackingState, tilawaState.isListening, tilawaState.isFreeMode, surahId, autoNextSurah) {
                val pos = tilawaState.activeWord ?: return@LaunchedEffect
                if (!autoNextSurah || !tilawaState.isListening || tilawaState.isFreeMode || tilawaState.trackingState != "locked") return@LaunchedEffect
                if (surahId >= 114 || pos.surah != surahId) return@LaunchedEffect
                val lastVerse = verses.lastOrNull() ?: return@LaunchedEffect
                val curVerse = verses.find { it.verseNumber == pos.ayah } ?: return@LaunchedEffect
                if (pos.ayah != lastVerse.verseNumber || pos.word < curVerse.words.size - 1) return@LaunchedEffect
                delay(1500L)
                if (!tilawaEngine.state.value.isListening) return@LaunchedEffect
                onSaveReadingPosition(surahId, pos.ayah)
                onNavigateToSurah(surahId + 1, 1)
            }

            // Auto-fade mistake alert banner after 4.5 seconds
            LaunchedEffect(tilawaState.latestAlert?.id, tilawaState.latestAlert?.timestampMs) {
                if (tilawaState.latestAlert != null) {
                    delay(4500L)
                    tilawaEngine.dismissLatestAlert()
                }
            }

            var isLayoutTransitioning by remember { mutableStateOf(false) }

            // Track current visible verse for top bar metadata and saving reading progress
            val currentVisibleVerse by remember(surahId, verses, currentReadingVerseNumber) {
                derivedStateOf {
                    verses.find { it.verseNumber == currentReadingVerseNumber } ?: verses.firstOrNull()
                }
            }

            val currentOrientation = configuration.orientation
            val orientationChanged = currentOrientation != lastTrackedOrientation
            val fontSizeChanged = fontSizeSp != lastTrackedFontSize

            // CRITICAL: Synchronously lock layout transitioning in the composition phase!
            // This prevents the scroll tracker from reading stale indices before the list is repositioned on rotation.
            if (orientationChanged || fontSizeChanged) {
                isLayoutTransitioning = true
            }

            // Scroll to initialVerse ONLY once on initial entry or explicit navigation
            var initialScrollDoneForSurah by remember(surahId) { mutableStateOf(false) }
            LaunchedEffect(surahId, centeredLines) {
                if (!initialScrollDoneForSurah && centeredLines.isNotEmpty()) {
                    initialScrollDoneForSurah = true
                    currentReadingVerseNumber = initialVerse
                    if (initialVerse > 1) {
                        val targetLineIdx = centeredLines.indexOfFirst { line ->
                            line.tokens.any { it.verse.verseNumber == initialVerse }
                        }.coerceAtLeast(0)
                        val scrollLineIdx = (targetLineIdx - halfScreenLines).coerceAtLeast(0)
                        val targetItemIdx = if (targetLineIdx < halfScreenLines) 0 else headerItemsCount + scrollLineIdx
                        listState.scrollToItem(targetItemIdx)
                    } else {
                        listState.scrollToItem(0)
                    }
                    selectedVerse = null
                }
            }

            // When device rotates between Portrait and Landscape, or font size changes, maintain the EXACT Ayah in the screen center!
            LaunchedEffect(currentOrientation, fontSizeSp, centeredLines) {
                if (orientationChanged || fontSizeChanged) {
                    lastTrackedOrientation = currentOrientation
                    lastTrackedFontSize = fontSizeSp
                    if (centeredLines.isNotEmpty()) {
                        val verseToRestore = currentReadingVerseNumber
                        val targetLineIdx = if (verseToRestore <= 1) {
                            0
                        } else {
                            val found = centeredLines.indexOfFirst { line ->
                                line.tokens.any { it.verse.verseNumber == verseToRestore }
                            }
                            if (found >= 0) {
                                found
                            } else {
                                centeredLines.indexOfLast { line ->
                                    line.tokens.any { it.verse.verseNumber <= verseToRestore }
                                }.coerceAtLeast(0)
                            }
                        }

                        // Center the active line vertically on screen
                        val scrollLineIdx = (targetLineIdx - halfScreenLines).coerceAtLeast(0)
                        val targetItemIdx = if (verseToRestore <= 1 && targetLineIdx < halfScreenLines) 0 else headerItemsCount + scrollLineIdx
                        listState.scrollToItem(targetItemIdx)
                    }
                    delay(350)
                    isLayoutTransitioning = false
                }
            }

            // 1. Ultra-smooth, center-focal in-memory Ayah tracking (Zero scroll friction)
            // Tracks the exact Ayah currently right in front of the reader in the vertical center of the screen
            LaunchedEffect(listState, surahId, centeredLines) {
                snapshotFlow {
                    val layoutInfo = listState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    if (visibleItems.isEmpty()) {
                        null
                    } else {
                        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                        val focalItem = visibleItems.firstOrNull { item ->
                            item.offset <= viewportCenter && (item.offset + item.size) >= viewportCenter
                        } ?: visibleItems.minByOrNull { item ->
                            val itemCenter = item.offset + item.size / 2
                            kotlin.math.abs(itemCenter - viewportCenter)
                        }
                        focalItem?.index
                    }
                }.collect { focalIdx ->
                    if (isLayoutTransitioning || focalIdx == null) return@collect

                    val detectedVerse = if (focalIdx < headerItemsCount) {
                        1
                    } else if (centeredLines.isNotEmpty()) {
                        val lineIdx = (focalIdx - headerItemsCount).coerceIn(0, centeredLines.lastIndex)
                        centeredLines[lineIdx].tokens.firstOrNull()?.verse?.verseNumber ?: 1
                    } else {
                        1
                    }

                    if (detectedVerse > 0 && detectedVerse != currentReadingVerseNumber) {
                        currentReadingVerseNumber = detectedVerse
                    }
                }
            }

            // 2. Debounced Persistence: Only saves when scrolling settles, guaranteeing 100% 120 FPS buttery smooth scrolling
            LaunchedEffect(currentReadingVerseNumber, surahId) {
                delay(180)
                if (!isLayoutTransitioning) {
                    onSaveReadingPosition(surahId, currentReadingVerseNumber)
                }
            }

            // 3. Reading history. Two things decide which verses count as read:
            //  - Voice tracking on: the verses the tracker recognised (not wherever the screen happens to be).
            //  - Scrolling (by hand or auto-scroll): a verse that stays in front of the reader long enough.
            // While voice tracking runs the screen follows the voice, so scrolling does not count. After it stops,
            // scrolling counts again only once the reader scrolls (or starts auto-scroll) themselves, so the verses
            // the voice auto-scroll merely brought into view are not credited and the session ends where the voice did.
            val voiceActive = tilawaState.isListening
            var userActedSinceVoice by remember(surahId) { mutableStateOf(!tilawaState.isListening) }
            LaunchedEffect(voiceActive) { if (voiceActive) userActedSinceVoice = false }
            LaunchedEffect(autoScrollActive) { if (autoScrollActive) userActedSinceVoice = true }
            LaunchedEffect(listState) {
                listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) userActedSinceVoice = true }
            }
            LaunchedEffect(currentReadingVerseNumber, surahId, voiceActive, userActedSinceVoice) {
                if (voiceActive || !userActedSinceVoice) return@LaunchedEffect
                delay(ReadingLogCore.MIN_DWELL_MS)
                if (!isLayoutTransitioning) {
                    // A session that starts here begins at the topmost verse on screen (the reader reads from the top).
                    val topIdx = listState.firstVisibleItemIndex
                    val topVerse = if (topIdx < headerItemsCount) 1 else centeredLines.getOrNull(topIdx - headerItemsCount)
                        ?.tokens?.firstOrNull()?.verse?.verseNumber
                    repo.recordReading(surahId, currentReadingVerseNumber, topVerse)
                }
            }
            LaunchedEffect(tilawaState.activeWord?.surah, tilawaState.activeWord?.ayah, tilawaState.trackingState, voiceActive) {
                val pos = tilawaState.activeWord ?: return@LaunchedEffect
                if (!voiceActive || tilawaState.trackingState != "locked" || pos.surah != surahId || pos.ayah < 1) return@LaunchedEffect
                repo.recordReading(surahId, pos.ayah)
            }

            // Auto-hide bars when user manually drags/scrolls
            LaunchedEffect(listState.isScrollInProgress) {
                if (listState.isScrollInProgress && !autoScrollActive) {
                    if (controlsVisible) controlsVisible = false
                }
            }

            // Continuous Centered Lines LazyColumn
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = safeRightDp, // In RTL start is Right
                        end = safeLeftDp     // In RTL end is Left
                    ),
                contentPadding = PaddingValues(
                    top = safeTopDp + 4.dp,
                    bottom = safeBottomDp + 150.dp
                )
            ) {
                // 0: Surah Ornamental Header
                item(key = "surah_header_$surahId") {
                    SurahOrnamentHeaderBanner(
                        surah = surah,
                        availableWidthPx = availableWidthPx,
                        repo = repo,
                        onTap = {
                            if (selectedVerse != null) {
                                selectedVerse = null
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        isDarkTheme = LocalThemeColors.current.isDark
                    )
                }

                // 1: Bismillah Banner (for all Surahs except 1 and 9) or Header Bottom Spacer
                if (hasBismillah) {
                    item(key = "bismillah_$surahId") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(18.dp))
                            BismillahOrnamentBanner(
                                surahId = surahId,
                                fontSizeSp = fontSizeSp,
                                availableWidthPx = availableWidthPx,
                                repo = repo,
                                onTap = {
                                    if (selectedVerse != null) {
                                        selectedVerse = null
                                    } else {
                                        controlsVisible = !controlsVisible
                                    }
                                },
                                isDarkTheme = LocalThemeColors.current.isDark
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                } else {
                    item(key = "spacer_lines_nobis_$surahId") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                // Centered Continuous Quran Lines
                val activeVoiceKey = if (voiceFollowEnabled && tilawaState.isListening) {
                    tilawaState.activeWord?.wordKey
                } else null
                val mistakeWordMap = if (!voiceFollowEnabled || !voiceMistakesEnabled) {
                    emptyMap()
                } else {
                    val map = HashMap<String, String>(jumpedSkippedWords)
                    for (m in tilawaState.mistakes) {
                        if (m.surah != surahId) continue
                        if (m.errorClass == "skipped_passage" && (m.endAyah > m.ayah || m.endWord > m.word)) {
                            for (v in verses) {
                                if (v.verseNumber < m.ayah || v.verseNumber > m.endAyah) continue
                                val wStart = if (v.verseNumber == m.ayah) m.word else 1
                                val wEnd = if (v.verseNumber == m.endAyah) m.endWord.coerceAtMost(v.words.size) else v.words.size
                                for (wIdx in wStart..wEnd) {
                                    map["$surahId:${v.verseNumber}:$wIdx"] = "skipped_passage"
                                }
                            }
                        } else {
                            map[m.wordKey] = m.errorClass
                        }
                    }
                    map
                }

                items(
                    items = centeredLines,
                    key = { "line_${surahId}_${it.lineIndex}" }
                ) { line ->
                    TajweedCenteredLineRow(
                        line = line,
                        fontSizeSp = fontSizeSp,
                        selectedVerseKey = selectedVerse?.verseKey,
                        bookmarkedVerseNums = bookmarkedSet,
                        repo = repo,
                        onSingleTapEmptyOrWord = {
                            if (selectedVerse != null) {
                                selectedVerse = null
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onAyahNumberTap = { tappedVerse ->
                            selectedVerse = if (selectedVerse?.verseKey == tappedVerse.verseKey) null else tappedVerse
                        },
                        onLongPressVerse = { pressedVerse ->
                            selectedVerse = pressedVerse
                        },
                        isDarkTheme = LocalThemeColors.current.isDark,
                        isTajweedEnabled = LocalTajweedEnabled.current,
                        activeVoiceWordKey = activeVoiceKey,
                        mistakeWordKeys = mistakeWordMap,
                        voiceHighlightOpacity = voiceHighlightOpacity
                    )
                }

                // End-of-Surah Next / Previous Surah Navigation Buttons
                item(key = "footer_nav_$surahId") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Right side in RTL: Previous Surah (surahId - 1)
                        val hasPrev = surahId > 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (hasPrev) EmeraldAccent.copy(alpha = 0.12f) else CardSurface
                                )
                                .border(
                                    1.5.dp,
                                    if (hasPrev) EmeraldAccent.copy(alpha = 0.45f) else CardBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable(enabled = hasPrev) {
                                    autoScrollActive = false
                                    onNavigateToSurah(surahId - 1, 1)
                                }
                                .padding(vertical = 15.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val strings = LocalAppStrings.current
                            val prevName = if (hasPrev) strings.surahTitlePrefix(strings.surahName(repo.getSurah(surahId - 1))) else strings.surahStartLabel
                            Text(
                                text = strings.prevSurahButton(prevName),
                                color = if (hasPrev) EmeraldAccent else SubtleText.copy(alpha = 0.4f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Left side in RTL: Next Surah (surahId + 1)
                        val hasNext = surahId < 114
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (hasNext) EmeraldAccent.copy(alpha = 0.12f) else CardSurface
                                )
                                .border(
                                    1.5.dp,
                                    if (hasNext) EmeraldAccent.copy(alpha = 0.45f) else CardBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable(enabled = hasNext) {
                                    autoScrollActive = false
                                    onNavigateToSurah(surahId + 1, 1)
                                }
                                .padding(vertical = 15.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val strings = LocalAppStrings.current
                            val nextName = if (hasNext) strings.surahTitlePrefix(strings.surahName(repo.getSurah(surahId + 1))) else strings.surahEndLabel
                            Text(
                                text = strings.nextSurahButton(nextName),
                                color = if (hasNext) EmeraldAccent else SubtleText.copy(alpha = 0.4f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Floating Top Bar (Shown on Single Tap)
            AnimatedVisibility(
                visible = controlsVisible,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                val strings = LocalAppStrings.current
                val appDir = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                val barStartCutout = if (strings.isArabic) safeRightDp else safeLeftDp
                val barEndCutout = if (strings.isArabic) safeLeftDp else safeRightDp
                val activeVerse = currentVisibleVerse
                CompositionLocalProvider(LocalLayoutDirection provides appDir) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(OledBlack.copy(alpha = 0.94f))
                            .border(width = 0.5.dp, color = CardBorder)
                            .padding(
                                top = safeTopDp.coerceAtLeast(10.dp),
                                bottom = 10.dp,
                                start = barStartCutout.coerceAtLeast(12.dp),
                                end = barEndCutout.coerceAtLeast(12.dp)
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                    // Right button: Back to Surahs List
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(PillBackground)
                            .border(1.dp, PillBorder, RoundedCornerShape(999.dp))
                            .clickable {
                                autoScrollActive = false
                                onBackToHome()
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (strings.isArabic) "▶" else "◀",
                            color = EmeraldAccent,
                            fontSize = 12.sp
                        )
                        Text(
                            text = strings.surahsBackButton,
                            color = PureWhite,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Center: Surah Name & Page / Juz / Ayah Info (Tappable for Quick Jump)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showQuickJumpModal = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = strings.readerTopSurahTitle(surah.id, strings.surahName(surah)),
                                color = PureWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "▼",
                                color = EmeraldAccent,
                                fontSize = 10.sp
                            )
                        }
                        if (activeVerse != null) {
                            Text(
                                text = strings.readerTopSubinfo(activeVerse.page, activeVerse.juz, activeVerse.verseNumber),
                                color = SubtleText,
                                fontSize = 11.5.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Left button: Settings Toggle (⚙)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PillBackground)
                            .border(1.dp, PillBorder, CircleShape)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⚙",
                            color = PureWhite,
                            fontSize = 18.sp
                        )
                    }
                    }
                }
            }

            // Floating Bottom Controls: Auto-Scroll Speed Bar + Main Pill
            // Bottom Unified Floating Controls (Auto-Scroll & Font/Navigation)
            // Completely hidden while reading; appears with smooth slide/fade on tap
            AnimatedVisibility(
                visible = controlsVisible,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = safeBottomDp.coerceAtLeast(14.dp),
                        start = safeRightDp.coerceAtLeast(12.dp),
                        end = safeLeftDp.coerceAtLeast(12.dp)
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = CardSurface.copy(alpha = 0.96f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                    shadowElevation = 8.dp,
                    modifier = Modifier.widthIn(max = 480.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Sub-row 1: Either Voice-Driven Scrolling (AI) OR Classic Fixed-Speed Auto-Scroll
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val strings = LocalAppStrings.current
                            if (voiceFollowEnabled) {
                                val isVoiceActive = tilawaState.isListening || tilawaState.isInitializing
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (isVoiceActive) EmeraldAccent.copy(alpha = 0.24f)
                                            else PillBackground
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isVoiceActive) EmeraldAccent else PillBorder,
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                        .clickable {
                                            if (isVoiceActive) {
                                                tilawaEngine.stopListening()
                                            } else {
                                                autoScrollActive = false
                                                if (!tilawaEngine.isModelReady()) {
                                                    Toast.makeText(context, strings.voiceDownloadFirstToast, Toast.LENGTH_LONG).show()
                                                    tilawaEngine.downloadFullModel { ok ->
                                                        if (ok) {
                                                            onRequestMicPermission {
                                                                val maxAyah = verses.lastOrNull()?.verseNumber ?: surah.versesCount
                                                                val startAyah = (currentReadingVerseNumber - 1).coerceIn(1, maxAyah)
                                                                tilawaEngine.startListening(surahId, startAyah, maxAyah)
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    onRequestMicPermission {
                                                        val maxAyah = verses.lastOrNull()?.verseNumber ?: surah.versesCount
                                                        val startAyah = (currentReadingVerseNumber - 1).coerceIn(1, maxAyah)
                                                        tilawaEngine.startListening(surahId, startAyah, maxAyah)
                                                    }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            tilawaState.isDownloadingModel -> strings.voiceModelDownloading((tilawaState.downloadProgress * 100).toInt())
                                            tilawaState.isInitializing -> strings.voiceInitializing
                                            tilawaState.isListening -> strings.voiceStopBtn
                                            else -> strings.voiceStartBtn
                                        },
                                        color = if (isVoiceActive) EmeraldAccent else PureWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Status or Mistakes count badge on the opposite side
                                val activeAyah = tilawaState.activeWord?.takeIf { it.surah == surahId }?.ayah
                                val surahMistakeCount = tilawaState.mistakes.count { it.surah == surahId } + jumpedSkippedWords.size
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (voiceMistakesEnabled && surahMistakeCount > 0) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xFFEF4444).copy(alpha = 0.16f))
                                                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                                .clickable {
                                                    tilawaEngine.clearMistakes()
                                                    jumpedSkippedWords.clear()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = strings.voiceMistakesCount(surahMistakeCount),
                                                color = Color(0xFFF87171),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "✕",
                                                color = Color(0xFFF87171),
                                                fontSize = 11.sp
                                            )
                                        }
                                    } else if (tilawaState.isListening) {
                                        Text(
                                            text = if (activeAyah != null) strings.voiceTrackingAyah(activeAyah) else strings.voiceListening,
                                            color = EmeraldAccent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                            // Play / Pause Auto-scroll pill button
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (autoScrollActive) EmeraldAccent.copy(alpha = 0.22f)
                                        else PillBackground
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (autoScrollActive) EmeraldAccent else PillBorder,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { autoScrollActive = !autoScrollActive }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (autoScrollActive) strings.autoScrollPause else strings.autoScrollStart,
                                    color = if (autoScrollActive) EmeraldAccent else PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Speed adjustment controls: −  السرعة 2x  +
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(PillBackground)
                                        .border(1.dp, PillBorder, CircleShape)
                                        .clickable {
                                            val next = ((kotlin.math.round((autoScrollSpeed - 0.25f) * 4f)) / 4f).coerceAtLeast(0.25f)
                                            autoScrollSpeed = next
                                            repo.saveAutoScrollSpeed(next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "−",
                                        color = PureWhite,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val speedFormatted = if (autoScrollSpeed % 1f == 0f) {
                                    "${autoScrollSpeed.toInt()}x"
                                } else {
                                    String.format(java.util.Locale.US, "%.2fx", autoScrollSpeed).replace(".00", "").replace(".50", ".5")
                                }
                                Text(
                                    text = strings.speedLabel(speedFormatted),
                                    color = PureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(PillBackground)
                                        .border(1.dp, PillBorder, CircleShape)
                                        .clickable {
                                            val next = ((kotlin.math.round((autoScrollSpeed + 0.25f) * 4f)) / 4f).coerceAtMost(8.0f)
                                            autoScrollSpeed = next
                                            repo.saveAutoScrollSpeed(next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+",
                                        color = PureWhite,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            }
                        }

                        // Subtle Divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(CardBorder)
                        )

                        // Sub-row 2: Navigation & Font Size
                        // [▶ السورة السابقة] | [A+] [حجم الخط] [A−] | [◀ السورة التالية]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val canPrevSurah = surahId > 1
                            val canNextSurah = surahId < 114

                            // 1. Right Arrow (▶): السورة السابقة (cur - 1)
                            IconButton(
                                onClick = {
                                    if (canPrevSurah) {
                                        autoScrollActive = false
                                        onNavigateToSurah(surahId - 1, 1)
                                    }
                                },
                                enabled = canPrevSurah
                            ) {
                                Text(
                                    text = "▶",
                                    color = if (canPrevSurah) PureWhite else SubtleText.copy(alpha = 0.25f),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Font size controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onFontSizeChange((fontSizeSp + 2f).coerceAtMost(64f)) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "A+",
                                        color = EmeraldAccent,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(PillBackground)
                                        .clickable { onOpenSettings() }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = QuranRepository.toArabicDigits(fontSizeSp.toInt()),
                                        color = PureWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onFontSizeChange((fontSizeSp - 2f).coerceAtLeast(18f)) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "A-",
                                        color = PureWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // 2. Left Arrow (◀): السورة التالية (cur + 1)
                            IconButton(
                                onClick = {
                                    if (canNextSurah) {
                                        autoScrollActive = false
                                        onNavigateToSurah(surahId + 1, 1)
                                    }
                                },
                                enabled = canNextSurah
                            ) {
                                Text(
                                    text = "◀",
                                    color = if (canNextSurah) PureWhite else SubtleText.copy(alpha = 0.25f),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }



            // Minimal top pill ONLY while loading/downloading or on error — zero banners while reading!
            val hasVoiceError = tilawaState.engineError != null && !tilawaState.isListening
            val showVoiceOverlay = voiceFollowEnabled && (tilawaState.isInitializing || tilawaState.isDownloadingModel || hasVoiceError)
            AnimatedVisibility(
                visible = showVoiceOverlay,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = if (controlsVisible) safeTopDp + 76.dp else safeTopDp.coerceAtLeast(10.dp),
                        start = 14.dp,
                        end = 14.dp
                    )
            ) {
                val strings = LocalAppStrings.current
                val borderCol = if (hasVoiceError) Color(0xFFEF4444).copy(alpha = 0.7f) else EmeraldAccent.copy(alpha = 0.55f)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CardSurface.copy(alpha = 0.95f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, borderCol),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (hasVoiceError) Color(0xFFEF4444) else GoldAccent)
                        )
                        Text(
                            text = when {
                                hasVoiceError -> strings.voiceEngineFailed
                                tilawaState.isDownloadingModel -> strings.voiceModelDownloading((tilawaState.downloadProgress * 100).toInt())
                                else -> strings.voiceInitializing
                            },
                            color = if (hasVoiceError) Color(0xFFF87171) else PureWhite,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "✕",
                            color = SubtleText,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (tilawaState.isDownloadingModel) tilawaEngine.cancelDownload()
                                    else tilawaEngine.stopListening()
                                }
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Floating Bookmark Bar when an Ayah is tapped (via Ayah number) or long-pressed
            AnimatedVisibility(
                visible = selectedVerse != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = if (controlsVisible) safeBottomDp + 156.dp else safeBottomDp.coerceAtLeast(20.dp),
                        start = 16.dp,
                        end = 16.dp
                    )
            ) {
                val targetV = selectedVerse
                if (targetV != null) {
                    val isSaved = bookmarkedSet.contains(targetV.verseNumber)
                    val bookmarkBg = if (isSaved) {
                        if (LocalThemeColors.current.isDark) Color(0xFF3F1D24) else Color(0xFFFEE2E2)
                    } else EmeraldAccent
                    val bookmarkText = if (isSaved) {
                        if (LocalThemeColors.current.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                    } else if (LocalThemeColors.current.isDark) Color.Black else Color.White

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(CardSurface)
                            .border(1.5.dp, EmeraldAccent.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val strings = LocalAppStrings.current
                        Text(
                            text = strings.ayahModalTitle(strings.surahName(surah), targetV.verseNumber),
                            color = PureWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(bookmarkBg)
                                .clickable {
                                    onToggleBookmark(targetV.surahId, targetV.verseNumber)
                                    selectedVerse = null
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isSaved) strings.removeBookmarkAction else strings.saveBookmarkAction,
                                color = bookmarkText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(PillBackground)
                                .border(1.dp, PillBorder, CircleShape)
                                .clickable { selectedVerse = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Quick Jump Modal (Jump to any Surah or any Ayah in current Surah)
            if (showQuickJumpModal) {
                QuickJumpDialog(
                    currentSurah = surah,
                    repo = repo,
                    onDismiss = { showQuickJumpModal = false },
                    onSelectSurahAndVerse = { targetSurahId, targetVerseNum ->
                        showQuickJumpModal = false
                        controlsVisible = false
                        if (targetSurahId == surahId) {
                            val idx = if (targetVerseNum <= 1) {
                                0
                            } else {
                                val lineIdx = centeredLines.indexOfFirst { line ->
                                    line.tokens.any { it.verse.verseNumber == targetVerseNum }
                                }.coerceAtLeast(0)
                                val scrollLineIdx = (lineIdx - halfScreenLines).coerceAtLeast(0)
                                if (lineIdx < halfScreenLines) 0 else headerItemsCount + scrollLineIdx
                            }
                            coroutineScope.launch {
                                listState.scrollToItem(idx)
                            }
                        } else {
                            autoScrollActive = false
                            onNavigateToSurah(targetSurahId, targetVerseNum)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickJumpDialog(
    currentSurah: SurahInfo,
    repo: QuranRepository,
    onDismiss: () -> Unit,
    onSelectSurahAndVerse: (surahId: Int, verseNumber: Int) -> Unit
) {
    var selectedSurahId by remember { mutableIntStateOf(currentSurah.id) }
    var surahFilter by remember { mutableStateOf("") }
    val selectedSurah = remember(selectedSurahId) { repo.getSurah(selectedSurahId) }
    val filteredSurahs = remember(surahFilter) { repo.searchSurahs(surahFilter) }
    val dialogShape = RoundedCornerShape(28.dp)

    val strings = LocalAppStrings.current
    val appDir = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides appDir) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .clip(dialogShape)
                        .background(CardSurface)
                        .border(1.dp, CardBorder, dialogShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Intercept clicks inside
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.quickJumpTitle,
                            color = PureWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(PillBackground)
                                .border(1.dp, PillBorder, CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✕", color = PureWhite, fontSize = 14.sp)
                        }
                    }

                    // Filter input
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(PillBackground)
                            .border(1.dp, PillBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (surahFilter.isEmpty()) {
                            Text(
                                text = strings.quickJumpFilterPlaceholder,
                                color = SubtleText,
                                fontSize = 13.5.sp
                            )
                        }
                        BasicTextField(
                            value = surahFilter,
                            onValueChange = { surahFilter = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = PureWhite,
                                fontSize = 14.sp,
                                textAlign = if (strings.isArabic) TextAlign.Right else TextAlign.Left
                            ),
                            cursorBrush = SolidColor(EmeraldAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Two-column Split: Right = Surahs, Left = Verses of Selected Surah
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Surahs Column
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PillBackground)
                                .border(1.dp, PillBorder, RoundedCornerShape(14.dp)),
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredSurahs, key = { it.id }) { s ->
                                val isSel = s.id == selectedSurahId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) EmeraldAccent.copy(alpha = 0.2f) else Color.Transparent)
                                        .clickable { selectedSurahId = s.id }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.formatNumber(s.id)}. ${strings.surahName(s)}",
                                        color = if (isSel) EmeraldAccent else PureWhite,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = strings.pageShort(s.startPage),
                                        color = SubtleText,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }

                        // Verses Column
                        val verseCount = selectedSurah.versesCount
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PillBackground)
                                .border(1.dp, PillBorder, RoundedCornerShape(14.dp)),
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(verseCount, key = { it + 1 }) { idx ->
                                val vNum = idx + 1
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardSurface)
                                        .clickable { onSelectSurahAndVerse(selectedSurahId, vNum) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.verseNumberLabel(vNum),
                                        color = PureWhite,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Direct button to open start of selected Surah
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(EmeraldAccent)
                            .clickable { onSelectSurahAndVerse(selectedSurahId, 1) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.openSurahStart(strings.surahName(selectedSurah)),
                            color = if (LocalThemeColors.current.isDark) Color.Black else Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(
        text = text,
        color = SubtleText,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp)
    )
}

@Composable
private fun CloudAccountSection(
    cloudSync: CloudSync,
    onSignIn: () -> Unit,
    strings: AppStrings,
    sectionShape: RoundedCornerShape,
    pillShape: RoundedCornerShape
) {
    val cloud by cloudSync.state.collectAsState()
    val busy = cloud.status == CloudStatus.SIGNING_IN || cloud.status == CloudStatus.SYNCING
    val timeText = cloud.lastSyncAtMs?.let { java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(it)) }
    var statusText = ""
    var statusIsError = false
    when {
        cloud.status == CloudStatus.SIGNING_IN -> statusText = strings.cloudSigningIn
        cloud.status == CloudStatus.SYNCING -> statusText = strings.cloudSyncing
        cloud.error != null -> {
            statusIsError = true
            statusText = when (cloud.error) {
                "offline" -> strings.cloudErrorOffline
                "no-google-account" -> strings.cloudErrorNoAccount
                else -> strings.cloudErrorGeneric("")
            }
        }
        cloud.status == CloudStatus.SYNCED && timeText != null -> statusText = strings.cloudSyncedAt(timeText)
    }
    val statusColor = if (statusIsError) Color(0xFFF87171) else SubtleText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(sectionShape)
            .background(PillBackground.copy(alpha = 0.55f))
            .border(1.dp, CardBorder, sectionShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = strings.cloudSectionTitle, color = EmeraldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (cloud.isSignedIn) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(EmeraldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (cloud.name.ifBlank { cloud.email }).take(1).uppercase(),
                        color = EmeraldAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = cloud.name, color = PureWhite, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = cloud.email, color = SubtleText, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (statusText.isNotEmpty()) {
                Text(text = statusText, color = statusColor, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = strings.cloudAutoSync, color = PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (cloud.autoSync) strings.cloudAutoSyncOn else strings.cloudAutoSyncOff,
                        color = SubtleText, fontSize = 11.sp, lineHeight = 15.sp
                    )
                }
                androidx.compose.material3.Switch(checked = cloud.autoSync, onCheckedChange = { cloudSync.setAutoSync(it) })
            }
            Text(
                text = if (cloud.pending > 0) strings.cloudPending(cloud.pending) else strings.cloudAllSynced,
                color = if (cloud.pending > 0) GoldAccent else SubtleText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(EmeraldAccent.copy(alpha = 0.18f))
                        .border(1.dp, EmeraldAccent, pillShape)
                        .clickable(enabled = !busy) { cloudSync.syncNow(force = true, manual = true) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = strings.cloudSyncNowBtn, color = EmeraldAccent.copy(alpha = if (busy) 0.5f else 1f), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(CardSurface)
                        .border(1.dp, PillBorder, pillShape)
                        .clickable(enabled = !busy) { cloudSync.signOut() }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = strings.cloudSignOutBtn, color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            Text(text = strings.cloudSignedOutNote, color = SubtleText, fontSize = 11.sp, lineHeight = 15.sp)
        } else {
            Text(text = strings.cloudSectionDesc, color = SubtleText, fontSize = 11.5.sp, lineHeight = 16.sp)
            if (statusText.isNotEmpty()) {
                Text(text = statusText, color = statusColor, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(pillShape)
                    .background(EmeraldAccent.copy(alpha = 0.18f))
                    .border(1.dp, EmeraldAccent, pillShape)
                    .clickable(enabled = !busy) { onSignIn() }
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = strings.cloudSignInBtn, color = EmeraldAccent.copy(alpha = if (busy) 0.5f else 1f), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun SettingsDialog(
    currentTheme: AppTheme,
    onThemeSelect: (AppTheme) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    isTajweedEnabled: Boolean,
    onTajweedEnabledChange: (Boolean) -> Unit,
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit,
    autoScrollSpeed: Float,
    onAutoScrollSpeedChange: (Float) -> Unit,
    voiceFollowEnabled: Boolean,
    onVoiceFollowEnabledChange: (Boolean) -> Unit,
    voiceMistakesEnabled: Boolean,
    onVoiceMistakesEnabledChange: (Boolean) -> Unit,
    voiceHighlightOpacity: Float,
    onVoiceHighlightOpacityChange: (Float) -> Unit,
    autoNextSurah: Boolean,
    onAutoNextSurahChange: (Boolean) -> Unit,
    voiceVibrateEnabled: Boolean,
    onVoiceVibrateEnabledChange: (Boolean) -> Unit,
    voiceVibrateStrength: Float,
    onVoiceVibrateStrengthChange: (Float) -> Unit,
    onPreviewVibration: (Float) -> Unit,
    onExportBackupXml: () -> Unit,
    onImportBackupXml: () -> Unit,
    tilawaEngine: TilawaRecitationEngine,
    repo: QuranRepository,
    cloudSync: CloudSync,
    onCloudSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val tilawaState by tilawaEngine.state.collectAsState()
    LaunchedEffect(Unit) { tilawaEngine.refreshModelStatus() }
    var showTajweedGuide by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val appDir = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val uthmaniFont = remember { FontFamily(repo.uthmaniTypeface) }

    val dialogShape = RoundedCornerShape(28.dp)
    val sectionCardShape = RoundedCornerShape(18.dp)
    val pillShape = RoundedCornerShape(12.dp)

    CompositionLocalProvider(LocalLayoutDirection provides appDir) {
        // Settings is a full page drawn over the app (not a popup window): Back closes it.
        androidx.activity.compose.BackHandler(onBack = onDismiss)
        run {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LocalThemeColors.current.background)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // 1. TOP BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(PillBackground)
                            .border(1.dp, PillBorder, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (strings.isArabic) "→" else "←",
                            color = PureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = strings.settingsTitle,
                            color = PureWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.settingsSubtitle,
                            color = SubtleText,
                            fontSize = 12.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CardBorder)
                )

                // 2. PAGE BODY (centered, max 720dp on wide screens)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsGroupTitle(strings.settingsGroupAccount)

                        CloudAccountSection(cloudSync = cloudSync, onSignIn = onCloudSignIn, strings = strings, sectionShape = sectionCardShape, pillShape = pillShape)

                        SettingsGroupTitle(strings.settingsGroupDisplay)

                            // --- SECTION 2: APPEARANCE (2x2 COMPACT GRID) ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(PillBackground.copy(alpha = 0.55f))
                                    .border(1.dp, CardBorder, sectionCardShape)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.appearanceSectionTitle,
                                    color = EmeraldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val themes = AppTheme.values().toList()
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    themes.chunked(2).forEach { rowThemes ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowThemes.forEach { theme ->
                                                val isSelected = (theme == currentTheme)
                                                val themeColors = getThemeColors(theme)
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(pillShape)
                                                        .background(if (isSelected) EmeraldAccent.copy(alpha = 0.14f) else CardSurface)
                                                        .border(
                                                            width = if (isSelected) 1.5.dp else 1.dp,
                                                            color = if (isSelected) EmeraldAccent else PillBorder,
                                                            shape = pillShape
                                                        )
                                                        .clickable { onThemeSelect(theme) }
                                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .background(themeColors.background)
                                                            .border(1.5.dp, if (isSelected) EmeraldAccent else CardBorder, CircleShape)
                                                    )
                                                    Text(
                                                        text = strings.themeTitle(theme),
                                                        color = if (isSelected) EmeraldAccent else PureWhite,
                                                        fontSize = 12.5.sp,
                                                        lineHeight = 16.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // --- SECTION 1: LANGUAGE ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(PillBackground.copy(alpha = 0.55f))
                                    .border(1.dp, CardBorder, sectionCardShape)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.languageSectionTitle,
                                    color = EmeraldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val langOptions = listOf(
                                        AppLanguage.SYSTEM to strings.langSystem,
                                        AppLanguage.ARABIC to strings.langArabic,
                                        AppLanguage.ENGLISH to strings.langEnglish
                                    )
                                    langOptions.forEach { (lang, label) ->
                                        val selected = (lang == currentLanguage)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(pillShape)
                                                .background(if (selected) EmeraldAccent.copy(alpha = 0.18f) else CardSurface)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) EmeraldAccent else PillBorder,
                                                    shape = pillShape
                                                )
                                                .clickable { onLanguageSelect(lang) }
                                                .padding(vertical = 9.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) EmeraldAccent else PureWhite,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                textAlign = TextAlign.Center,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                if (strings.isArabic) {
                                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(text = strings.westernDigitsTitle, color = PureWhite, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(text = strings.westernDigitsDesc, color = SubtleText, fontSize = 11.5.sp, lineHeight = 16.sp)
                                        }
                                        Switch(
                                            checked = UiPrefs.westernDigits,
                                            onCheckedChange = { UiPrefs.updateWesternDigits(it) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldAccent)
                                        )
                                    }
                                }
                            }

                        SettingsGroupTitle(strings.settingsGroupReading)

                            // --- SECTION 3: MUSHAF & READING ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(PillBackground.copy(alpha = 0.55f))
                                    .border(1.dp, CardBorder, sectionCardShape)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = strings.mushafSectionTitle,
                                    color = EmeraldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                // Tajweed vs Standard mode cards (full-width stacked so text never clips)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    @Composable
                                    fun ModeOption(
                                        selected: Boolean,
                                        title: String,
                                        desc: String,
                                        onClick: () -> Unit
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(pillShape)
                                                .background(if (selected) EmeraldAccent.copy(alpha = 0.14f) else CardSurface)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) EmeraldAccent else PillBorder,
                                                    shape = pillShape
                                                )
                                                .clickable(onClick = onClick)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) EmeraldAccent else Color.Transparent)
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = if (selected) EmeraldAccent else SubtleText.copy(alpha = 0.5f),
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White)
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = title,
                                                    color = if (selected) EmeraldAccent else PureWhite,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 18.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = desc,
                                                    color = SubtleText,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }
                                    }

                                    ModeOption(
                                        selected = isTajweedEnabled,
                                        title = strings.tajweedModeTitle,
                                        desc = strings.tajweedModeDesc,
                                        onClick = { onTajweedEnabledChange(true) }
                                    )
                                    ModeOption(
                                        selected = !isTajweedEnabled,
                                        title = strings.normalModeTitle,
                                        desc = strings.normalModeDesc,
                                        onClick = { onTajweedEnabledChange(false) }
                                    )
                                }

                                // Tajweed Guide card button (clean two-row layout, zero cramping)
                                if (isTajweedEnabled) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(pillShape)
                                            .background(CardSurface)
                                            .border(1.dp, EmeraldAccent.copy(alpha = 0.35f), pillShape)
                                            .clickable { showTajweedGuide = true }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = strings.tajweedGuideButton,
                                                color = PureWhite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = strings.viewArrow,
                                                color = EmeraldAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val previewDots = listOf(
                                                Color(0xFFE30000), Color(0xFFFF8E3B), Color(0xFFFF5E8E),
                                                Color(0xFF26B55D), Color(0xFF3C84D5), Color(0xFF00DEFF),
                                                Color(0xFF9D9999)
                                            )
                                            for (dotColor in previewDots) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // Font Size Control + Preview
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.fontSizeTitle,
                                            color = PureWhite,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = strings.fontSizeUnit(fontSizeSp.toInt()),
                                            color = EmeraldAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(pillShape)
                                            .background(CardSurface)
                                            .border(1.dp, PillBorder, pillShape)
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                            fontFamily = uthmaniFont,
                                            color = PureWhite,
                                            fontSize = (fontSizeSp * 0.7f).coerceIn(16f, 32f).sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(CardSurface)
                                                .border(1.dp, PillBorder, CircleShape)
                                                .clickable { onFontSizeChange((fontSizeSp - 2f).coerceAtLeast(18f)) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = "−", color = PureWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        }

                                        CompositionLocalProvider(LocalLayoutDirection provides appDir) {
                                            Slider(
                                                value = fontSizeSp,
                                                onValueChange = { onFontSizeChange(it) },
                                                valueRange = 18f..64f,
                                                modifier = Modifier.weight(1f),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = EmeraldAccent,
                                                    activeTrackColor = EmeraldAccent,
                                                    inactiveTrackColor = PillBorder
                                                )
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(CardSurface)
                                                .border(1.dp, PillBorder, CircleShape)
                                                .clickable { onFontSizeChange((fontSizeSp + 2f).coerceAtMost(64f)) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = "+", color = PureWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // Auto-Scroll Speed
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.autoScrollSpeedTitle,
                                            color = PureWhite,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${autoScrollSpeed}x",
                                            color = EmeraldAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(CardSurface)
                                                .border(1.dp, PillBorder, CircleShape)
                                                .clickable {
                                                    val next = ((kotlin.math.round((autoScrollSpeed - 0.25f) * 4f)) / 4f).coerceAtLeast(0.5f)
                                                    onAutoScrollSpeedChange(next)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = "−", color = PureWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        }

                                        CompositionLocalProvider(LocalLayoutDirection provides appDir) {
                                            Slider(
                                                value = autoScrollSpeed,
                                                onValueChange = { onAutoScrollSpeedChange((kotlin.math.round(it * 4f)) / 4f) },
                                                valueRange = 0.5f..6.0f,
                                                modifier = Modifier.weight(1f),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = EmeraldAccent,
                                                    activeTrackColor = EmeraldAccent,
                                                    inactiveTrackColor = PillBorder
                                                )
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(CardSurface)
                                                .border(1.dp, PillBorder, CircleShape)
                                                .clickable {
                                                    val next = ((kotlin.math.round((autoScrollSpeed + 0.25f) * 4f)) / 4f).coerceAtMost(6.0f)
                                                    onAutoScrollSpeedChange(next)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = "+", color = PureWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                        SettingsGroupTitle(strings.settingsGroupVoice)

                            // --- SECTION 3.5: LOCAL AI VOICE RECITATION TRACKING (TILAWA V2 FULL) ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(PillBackground.copy(alpha = 0.55f))
                                    .border(1.dp, CardBorder, sectionCardShape)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = strings.voiceSectionTitle,
                                    color = EmeraldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                val wantedModel = tilawaState.models.firstOrNull { it.id == tilawaState.selectedModel } ?: tilawaState.models.firstOrNull()
                                val shownModel = tilawaState.installedModel ?: wantedModel
                                // 1. Offline Local Model Status & Download Card (clearly explains offline recitation tracking)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(pillShape)
                                        .background(CardSurface)
                                        .border(
                                            width = 1.dp,
                                            color = if (tilawaState.isModelDownloaded) EmeraldAccent.copy(alpha = 0.45f) else CardBorder,
                                            shape = pillShape
                                        )
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = shownModel?.let { strings.voiceModelTitle(listOfNotNull(it.name, it.verifierName?.removePrefix("Tilawa ")).joinToString(" + "), it.sizeMb) } ?: "",
                                        color = PureWhite,
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (tilawaState.isModelDownloaded) strings.voiceModelReady else strings.voiceModelOfflineDesc,
                                        color = if (tilawaState.isModelDownloaded) EmeraldAccent else SubtleText,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )

                                    if (tilawaState.downloadError != null && !tilawaState.isDownloadingModel && !tilawaState.isModelDownloaded) {
                                        val friendlyErr = if (tilawaState.downloadError == "NO_INTERNET") {
                                            strings.voiceNoInternetError
                                        } else {
                                            strings.voiceDownloadFailedError
                                        }
                                        Text(
                                            text = friendlyErr,
                                            color = Color(0xFFF87171),
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    if (tilawaState.isDownloadingModel) {
                                        val pct = (tilawaState.downloadProgress * 100).toInt().coerceIn(0, 100)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = strings.voiceModelDownloading(pct),
                                                color = EmeraldAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(pillShape)
                                                    .background(PillBackground)
                                                    .border(1.dp, CardBorder, pillShape)
                                                    .clickable { tilawaEngine.cancelDownload() }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = strings.voiceModelCancelBtn,
                                                    color = SubtleText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { tilawaState.downloadProgress.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = EmeraldAccent,
                                            trackColor = CardBorder
                                        )
                                    } else if (tilawaState.isModelDownloaded) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(pillShape)
                                                    .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                                                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f), pillShape)
                                                    .clickable {
                                                        tilawaEngine.deleteModel()
                                                        onVoiceFollowEnabledChange(false)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = strings.voiceModelDeleteBtn,
                                                    color = Color(0xFFF87171),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(pillShape)
                                                .background(EmeraldAccent.copy(alpha = 0.18f))
                                                .border(1.dp, EmeraldAccent, pillShape)
                                                .clickable {
                                                    tilawaEngine.downloadFullModel { ok ->
                                                        if (ok) {
                                                            onVoiceFollowEnabledChange(true)
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = strings.voiceModelDownloadBtn(wantedModel?.sizeMb ?: 65),
                                                color = EmeraldAccent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    if (tilawaState.isUpdatingModel) {
                                        Text(
                                            text = strings.voiceModelUpdating((tilawaState.downloadProgress * 100).toInt().coerceIn(0, 100)),
                                            color = EmeraldAccent, fontSize = 11.5.sp, lineHeight = 16.sp
                                        )
                                        LinearProgressIndicator(
                                            progress = { tilawaState.downloadProgress.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                            color = EmeraldAccent, trackColor = CardBorder
                                        )
                                    }

                                    // Version: automatic (newest) or one the reader picks
                                    if (tilawaState.models.isNotEmpty()) {
                                        Text(text = strings.voiceModelVersionTitle, color = PureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = strings.voiceModelVersionDesc, color = SubtleText, fontSize = 11.sp, lineHeight = 15.sp)
                                        val versions = listOf(TilawaCatalog.AUTO to strings.voiceModelAuto(tilawaState.models.first().name)) +
                                            tilawaState.models.map { it.id to "${it.name} • ${it.sizeMb} MB" }
                                        versions.forEach { (id, label) ->
                                            val on = tilawaState.selectedModel == id
                                            Text(
                                                text = label,
                                                color = if (on) EmeraldAccent else PureWhite,
                                                fontSize = 12.sp,
                                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(pillShape)
                                                    .background(if (on) EmeraldAccent.copy(alpha = 0.18f) else PillBackground)
                                                    .border(1.dp, if (on) EmeraldAccent else PillBorder, pillShape)
                                                    .clickable { if (!on) tilawaEngine.selectModel(id) }
                                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // 2. Toggle 1: Voice-Driven Scrolling (only enabled once model is downloaded; auto-enabled on download)
                                val canToggleVoice = tilawaState.isModelDownloaded
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canToggleVoice) {
                                            onVoiceFollowEnabledChange(!voiceFollowEnabled)
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.voiceFollowTitle,
                                            color = if (canToggleVoice) PureWhite else SubtleText,
                                            fontSize = 13.5.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (canToggleVoice) strings.voiceFollowDesc else strings.voiceModelRequiredHint,
                                            color = SubtleText,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    Switch(
                                        checked = canToggleVoice && voiceFollowEnabled,
                                        enabled = canToggleVoice,
                                        onCheckedChange = { checked ->
                                            if (canToggleVoice) onVoiceFollowEnabledChange(checked)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = EmeraldAccent
                                        )
                                    )
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // 3. Toggle 2: Reading Mistake & Skipped Word Alerts (default OFF)
                                val canToggleMistakes = tilawaState.isModelDownloaded && voiceFollowEnabled
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canToggleMistakes) {
                                            onVoiceMistakesEnabledChange(!voiceMistakesEnabled)
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.voiceMistakesTitle,
                                            color = if (canToggleMistakes) PureWhite else SubtleText,
                                            fontSize = 13.5.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = strings.voiceMistakesDesc,
                                            color = SubtleText,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    Switch(
                                        checked = canToggleMistakes && voiceMistakesEnabled,
                                        enabled = canToggleMistakes,
                                        onCheckedChange = { checked ->
                                            if (canToggleMistakes) onVoiceMistakesEnabledChange(checked)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = EmeraldAccent
                                        )
                                    )
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // 4. Highlight Opacity Slider + Live Color Preview (Green / Yellow / Red)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val pct = (voiceHighlightOpacity * 100f).toInt().coerceIn(15, 100)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.voiceHighlightOpacityTitle,
                                            color = PureWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${strings.formatNumber(pct)}%",
                                            color = EmeraldAccent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    CompositionLocalProvider(LocalLayoutDirection provides appDir) {
                                        Slider(
                                            value = voiceHighlightOpacity,
                                            onValueChange = { onVoiceHighlightOpacityChange(it.coerceIn(0.15f, 1.0f)) },
                                            valueRange = 0.15f..1.0f,
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = SliderDefaults.colors(
                                                thumbColor = EmeraldAccent,
                                                activeTrackColor = EmeraldAccent,
                                                inactiveTrackColor = PillBorder
                                            )
                                        )
                                    }

                                    // Live opacity preview chips for Green (Reading), Yellow (Skipped), Red (Mistake)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val fillA = (0.82f * voiceHighlightOpacity).coerceIn(0.10f, 0.92f)
                                        val borderA = (voiceHighlightOpacity + 0.25f).coerceIn(0.25f, 1.0f)
                                        val legendItems = listOf(
                                            Triple(strings.voiceLegendTrack, Color(0xFF10B981), fillA),
                                            Triple(strings.voiceLegendSkip, Color(0xFFFACC15), fillA),
                                            Triple(strings.voiceLegendWrong, Color(0xFFEF4444), fillA)
                                        )
                                        legendItems.forEach { (lbl, baseCol, alphaVal) ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(baseCol.copy(alpha = alphaVal))
                                                    .border(1.2.dp, baseCol.copy(alpha = borderA), RoundedCornerShape(10.dp))
                                                    .padding(vertical = 6.dp, horizontal = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    color = PureWhite,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // Auto-advance to the next Mushaf page while following the voice
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(text = strings.voiceAutoSurahTitle, color = PureWhite, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = strings.voiceAutoSurahDesc, color = SubtleText, fontSize = 11.5.sp, lineHeight = 16.sp)
                                    }
                                    Switch(
                                        checked = autoNextSurah,
                                        onCheckedChange = { onAutoNextSurahChange(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldAccent)
                                    )
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // Keep following in the background
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(text = strings.bgTrackingTitle, color = PureWhite, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = strings.bgTrackingDesc, color = SubtleText, fontSize = 11.5.sp, lineHeight = 16.sp)
                                    }
                                    Switch(
                                        checked = UiPrefs.backgroundTracking,
                                        onCheckedChange = { UiPrefs.updateBackgroundTracking(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldAccent)
                                    )
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))

                                // 5. Vibration on Mistake/Skip Toggle + Strength Slider
                                val canToggleVibrate = tilawaState.isModelDownloaded && voiceFollowEnabled && voiceMistakesEnabled
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = strings.voiceVibrateToggleTitle,
                                            color = if (canToggleVibrate) PureWhite else SubtleText,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = strings.voiceVibrateToggleDesc,
                                            color = SubtleText,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    Switch(
                                        checked = canToggleVibrate && voiceVibrateEnabled,
                                        enabled = canToggleVibrate,
                                        onCheckedChange = { checked ->
                                            if (canToggleVibrate) onVoiceVibrateEnabledChange(checked)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = EmeraldAccent
                                        )
                                    )
                                }

                                if (canToggleVibrate && voiceVibrateEnabled) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        val vibPct = (voiceVibrateStrength * 100f).toInt().coerceIn(15, 100)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = strings.voiceVibrateStrengthTitle,
                                                color = PureWhite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${strings.formatNumber(vibPct)}%",
                                                color = EmeraldAccent,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides appDir) {
                                            Slider(
                                                value = voiceVibrateStrength,
                                                onValueChange = { onVoiceVibrateStrengthChange(it.coerceIn(0.15f, 1.0f)) },
                                                onValueChangeFinished = { onPreviewVibration(voiceVibrateStrength) },
                                                valueRange = 0.15f..1.0f,
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = EmeraldAccent,
                                                    activeTrackColor = EmeraldAccent,
                                                    inactiveTrackColor = PillBorder
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                        SettingsGroupTitle(strings.settingsGroupData)

                            // --- SECTION 3.8: READING HISTORY & BOOKMARKS BACKUP (XML) ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(PillBackground.copy(alpha = 0.55f))
                                    .border(1.dp, CardBorder, sectionCardShape)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.backupSectionTitle,
                                    color = EmeraldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.backupSectionDesc,
                                    color = SubtleText,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(pillShape)
                                            .background(EmeraldAccent.copy(alpha = 0.18f))
                                            .border(1.dp, EmeraldAccent, pillShape)
                                            .clickable { onExportBackupXml() }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.backupExportBtn,
                                            color = EmeraldAccent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(pillShape)
                                            .background(CardSurface)
                                            .border(1.dp, PillBorder, pillShape)
                                            .clickable { onImportBackupXml() }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.backupImportBtn,
                                            color = PureWhite,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                        SettingsGroupTitle(strings.settingsGroupAbout)

                            // --- SECTION 4.5: PRIVACY & POLICIES (Unobtrusive, Google Play compliant) ---
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(PillBackground.copy(alpha = 0.55f))
                                    .border(1.dp, CardBorder, sectionCardShape)
                                    .clickable {
                                        try {
                                            uriHandler.openUri("https://ksa402.github.io/Quran-Tajweed-Android/privacy.html")
                                        } catch (_: Exception) {
                                        }
                                    }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🔒 ${strings.privacyPolicyTitle}",
                                        color = PureWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.privacyPolicyOpenBtn,
                                        color = EmeraldAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = strings.privacyPolicyDesc,
                                    color = SubtleText,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }

                            // --- SECTION 5: SUPPORT (BuyMeACoffee at the very bottom, neat & simple; not in Google Play builds) ---
                            if (BuildConfig.SHOW_DONATION) Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(sectionCardShape)
                                    .background(GoldAccent.copy(alpha = 0.09f))
                                    .border(1.dp, GoldAccent.copy(alpha = 0.35f), sectionCardShape)
                                    .clickable {
                                        try {
                                            uriHandler.openUri("https://buymeacoffee.com/ksa402")
                                        } catch (_: Exception) {
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "☕", fontSize = 16.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.buyMeACoffeeTitle,
                                        color = GoldAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.buyMeACoffeeSubtitle,
                                        color = SubtleText,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = if (strings.isArabic) "◀" else "▶",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 12.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmeraldAccent)
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.saveAndBackButton,
                                color = if (LocalThemeColors.current.isDark) Color.Black else Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showTajweedGuide) {
            TajweedGuideDialog(onDismiss = { showTajweedGuide = false })
        }
    }
}

@Composable
fun TajweedGuideDialog(
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val appDir = if (strings.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides appDir) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = androidx.compose.ui.window.DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(0.82f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(26.dp),
                    color = CardSurface,
                    tonalElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardSurface)
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EmeraldAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🎨", fontSize = 18.sp)
                                }
                                Column {
                                    Text(
                                        text = strings.tajweedGuideHeader,
                                        color = PureWhite,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.tajweedGuideSubheader,
                                        color = SubtleText,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(PillBackground)
                                    .border(1.dp, PillBorder, CircleShape)
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✕", color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(CardBorder)
                        )

                        val ruleColors = listOf(
                            Color(0xFFE30000),
                            Color(0xFFFF8E3B),
                            Color(0xFFFF5E8E),
                            Color(0xFF26B55D),
                            Color(0xFF3C84D5),
                            Color(0xFF00DEFF),
                            Color(0xFF9D9999)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            strings.tajweedRules.forEachIndexed { index, rule ->
                                TajweedRuleCard(
                                    color = ruleColors.getOrElse(index) { Color.White },
                                    title = rule.title,
                                    subtitle = rule.subtitle,
                                    description = rule.description,
                                    example = rule.example
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(CardBorder)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardSurface)
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(EmeraldAccent)
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.closeGuideButton,
                                    color = if (LocalThemeColors.current.isDark) Color.Black else Color.White,
                                    fontSize = 14.5.sp,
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

@Composable
private fun TajweedRuleCard(
    color: Color,
    title: String,
    subtitle: String,
    description: String,
    example: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PillBackground)
            .border(1.dp, PillBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Colored circular badge
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(color)
                .border(2.dp, PureWhite.copy(alpha = 0.25f), CircleShape)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = PureWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = SubtleText,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(color.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = example,
                    color = color,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


@Composable
private fun UpdateDialog(state: UpdateState, onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.updateTitle, color = PureWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.updateAvailable(state.version ?: ""), color = SubtleText, fontSize = 13.sp, lineHeight = 19.sp)
                when (state.phase) {
                    UpdatePhase.DOWNLOADING -> {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = EmeraldAccent,
                            trackColor = PillBorder
                        )
                        Text("${strings.updateDownloading} ${strings.formatNumber((state.progress * 100).toInt())}%", color = EmeraldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    UpdatePhase.READY -> Text(strings.updateReady, color = SubtleText, fontSize = 12.5.sp, lineHeight = 18.sp)
                    UpdatePhase.FAILED -> Text(strings.updateFailed, color = Color(0xFFF87171), fontSize = 12.5.sp, lineHeight = 18.sp)
                    else -> {}
                }
            }
        },
        confirmButton = {
            when (state.phase) {
                UpdatePhase.AVAILABLE -> androidx.compose.material3.TextButton(onClick = { AppUpdater.download(context) }) {
                    Text(strings.updateDownloadBtn, color = EmeraldAccent, fontWeight = FontWeight.Bold)
                }
                UpdatePhase.READY -> androidx.compose.material3.TextButton(onClick = { AppUpdater.install(context) }) {
                    Text(strings.updateInstallBtn, color = EmeraldAccent, fontWeight = FontWeight.Bold)
                }
                UpdatePhase.FAILED -> androidx.compose.material3.TextButton(onClick = { AppUpdater.retry(); AppUpdater.download(context) }) {
                    Text(strings.updateRetryBtn, color = EmeraldAccent, fontWeight = FontWeight.Bold)
                }
                else -> {}
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text(strings.updateCloseBtn, color = SubtleText) }
        }
    )
}
