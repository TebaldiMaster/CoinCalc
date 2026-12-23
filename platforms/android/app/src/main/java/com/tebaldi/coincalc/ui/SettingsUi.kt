package com.tebaldi.coincalc.ui

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tebaldi.coincalc.R
import com.tebaldi.coincalc.service.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ACCENT_PRESETS = listOf(
    0xFF3584E4L,
    0xFFE14B6AL,
    0xFF38BDF8L,
    0xFF2EC27EL,
    0xFF9141ACL,
    0xFFE66100L,
    0xFFD14D72L,
)

private val BG_PRESETS = listOf(
    0xFF060508L,
    0xFF0F172AL,
    0xFF18181BL,
    0xFFFAFAFAL,
    0xFFEEF2F6L,
)

private val FONT_PRESETS = listOf(
    0xFFF5F5F7L,
    0xFFE2E8F0L,
    0xFFFFD54FL,
    0xFF242424L,
    0xFF111827L,
)

/** Text color of the theme, or a fixed one if it cannot be read on the background. */
@Composable
private fun readableOnBackground(settings: AndroidAppSettings): Color {
    val background = MaterialTheme.colorScheme.background.copy(alpha = 1f)
    val text = MaterialTheme.colorScheme.onBackground
    val lights = listOf(background.luminance(), text.luminance())
    val readable = (lights.max() + 0.05f) / (lights.min() + 0.05f) >= 4.2f
    if (!settings.autoContrast || readable) return text
    return if (background.luminance() < 0.45f) Color(0xFFF5F5F7) else Color(0xFF181A20)
}

/** Disabled until the tutorial is released. */
@Composable
internal fun TutorialsItem(lang: String) = ListItem(
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    headlineContent = { Text(tr(lang, "tutorials")) },
    supportingContent = { Text(tr(lang, "coming_soon")) },
    modifier = Modifier.alpha(0.5f).semantics(mergeDescendants = true) { disabled() },
)

/** The commands that work here, all of which need a keyboard. Opens at once, without animation. */
@Composable
internal fun ShortcutsItem(lang: String) {
    var expanded by remember { mutableStateOf(false) }
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(tr(lang, "shortcuts")) },
        trailingContent = { Icon(Icons.Default.ArrowDropDown, null, Modifier.rotate(if (expanded) 180f else 0f)) },
        modifier = Modifier.clickable(role = Role.Button) { expanded = !expanded },
    )
    if (expanded) Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr(lang, "shortcuts_keyboard"), style = MaterialTheme.typography.bodySmall)
        listOf("refresh" to "Ctrl+R", "mode" to "Ctrl+G", "help" to "Ctrl+H", "zoom" to "Ctrl++ / Ctrl+- / Ctrl+0",
            "settings" to "Ctrl+, / Ctrl+S").forEach { (key, keys) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(lang, "shortcut_$key"), Modifier.weight(1f))
                Text(keys, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
internal fun AboutDialog(settings: AndroidAppSettings, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val lang = settings.language
    val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val safeOnBg = readableOnBackground(settings)
    var otherExpanded by remember { mutableStateOf(false) }
    val dialogBg = if (isDarkBg) Color(0xFF161922) else Color(0xFFF6F7FB)
    val rowBg = if (isDarkBg) Color(0xFF242A38) else Color(0xFFE7ECF5)
    val rowBorder = if (isDarkBg) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val openLink = { url: String ->
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = dialogBg,
        title = { Text(tr(lang, "about")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_fg),
                    contentDescription = "CoinCalc",
                    modifier = Modifier.size(64.dp),
                )
                Text("CoinCalc · ${tr(lang, "about_version")}", fontWeight = FontWeight.Bold)
                Row {
                    Text("${tr(lang, "about_dev")} ")
                    Text(
                        "Tebaldi",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { openLink("https://github.com/TebaldiMaster") },
                    )
                }
                Text(
                    tr(lang, "about_assist"),
                    style = MaterialTheme.typography.bodySmall,
                    color = safeOnBg.copy(alpha = 0.72f),
                )
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    AboutGroupRow(
                        title = tr(lang, "link_website"),
                        subtitle = "tebaldimaster.github.io/CoinCalc",
                        trailing = "↗",
                        isFirst = true,
                        isLast = false,
                        containerColor = rowBg,
                        borderColor = rowBorder,
                        titleColor = safeOnBg,
                        subtitleColor = MaterialTheme.colorScheme.primary,
                        onClick = { openLink("https://tebaldimaster.github.io/CoinCalc/") },
                    )
                    AboutGroupRow(
                        title = "GitHub",
                        subtitle = "TebaldiMaster/CoinCalc",
                        trailing = "↗",
                        isFirst = false,
                        isLast = false,
                        containerColor = rowBg,
                        borderColor = rowBorder,
                        titleColor = safeOnBg,
                        subtitleColor = MaterialTheme.colorScheme.primary,
                        onClick = { openLink("https://github.com/TebaldiMaster/CoinCalc") },
                    )
                    AboutGroupRow(
                        title = tr(lang, "link_flathub"),
                        subtitle = tr(lang, "coming_soon"),
                        trailing = null,
                        isFirst = false,
                        isLast = false,
                        containerColor = rowBg,
                        borderColor = rowBorder,
                        titleColor = safeOnBg,
                        subtitleColor = safeOnBg.copy(alpha = 0.68f),
                        onClick = null,
                    )
                    AboutGroupRow(
                        title = tr(lang, "other_platforms"),
                        subtitle = null,
                        trailing = if (otherExpanded) "▲" else "▼",
                        isFirst = false,
                        isLast = !otherExpanded,
                        containerColor = rowBg,
                        borderColor = rowBorder,
                        titleColor = safeOnBg,
                        subtitleColor = safeOnBg.copy(alpha = 0.68f),
                        onClick = { otherExpanded = !otherExpanded },
                    )
                    if (otherExpanded) {
                        val others = listOf("Linux", "iOS", "macOS", "Windows")
                        others.forEachIndexed { idx, platName ->
                            AboutGroupRow(
                                title = "• $platName",
                                subtitle = null,
                                trailing = tr(lang, "link_website"),
                                isFirst = false,
                                isLast = idx == others.lastIndex,
                                containerColor = rowBg,
                                borderColor = rowBorder,
                                titleColor = safeOnBg,
                                subtitleColor = MaterialTheme.colorScheme.primary,
                                onClick = { openLink("https://tebaldimaster.github.io/CoinCalc/#downloads") },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("OK") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenDialog(
    settings: AndroidAppSettings,
    pendingUpdate: ReleaseUpdateInfo?,
    autoUpdateError: String,
    catalogVersion: String,
    onCatalogRestored: () -> Unit,
    onUpdateSettings: (AndroidAppSettings) -> Unit,
    onTriggerUpdate: (ReleaseUpdateInfo) -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = settings.language
    var tabIdx by remember { mutableIntStateOf(0) }
    var checkStatus by remember { mutableStateOf("") }
    var localPending by remember(pendingUpdate) { mutableStateOf(pendingUpdate) }
    var showAbout by remember { mutableStateOf(false) }
    var showChangelog by remember { mutableStateOf(false) }
    var showLicense by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showReleaseChanges by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    val focusManager = LocalFocusManager.current
    var feedbackExpanded by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }
    var feedbackEmail by remember { mutableStateOf("") }
    var sendingFeedback by remember { mutableStateOf(false) }
    var showFeedbackFailPrompt by remember { mutableStateOf<String?>(null) }
    var colorPickerRequest by remember { mutableStateOf<Pair<Long, (Long) -> Unit>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    BackHandler(onBack = onClose)
    var catalogCopies by remember { mutableStateOf<List<Catalog.Copy>?>(null) }

    val baseBg = MaterialTheme.colorScheme.background
    val isDarkBg = baseBg.luminance() < 0.45f
    val opaqueBg = baseBg.copy(alpha = 1f)
    val opaqueCard = if (isDarkBg) Color(0xFF1B1F27) else Color(0xFFFFFFFF)
    val opaqueBar = if (isDarkBg) Color(0xFF13161E) else Color(0xFFF1F4F9)
    val safeOnBg = readableOnBackground(settings)
    val opaqueScheme = MaterialTheme.colorScheme.copy(
        background = opaqueBg,
        surface = opaqueBg,
        surfaceContainer = opaqueCard,
        surfaceContainerLow = opaqueCard,
        surfaceContainerHigh = opaqueCard,
        surfaceContainerHighest = opaqueCard,
        onBackground = safeOnBg,
        onSurface = safeOnBg,
        onSurfaceVariant = safeOnBg.copy(alpha = 0.74f),
    )

    MaterialTheme(colorScheme = opaqueScheme) {
        Surface(
            modifier = Modifier.fillMaxSize().clickable(enabled = false) {},
            color = opaqueBg,
            contentColor = safeOnBg,
        ) {
            Scaffold(
                containerColor = opaqueBg,
                contentColor = safeOnBg,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = opaqueBar,
                            titleContentColor = safeOnBg,
                            navigationIconContentColor = safeOnBg,
                        ),
                        title = { Text("${tr(lang, "settings")} · v$ANDROID_APP_VERSION") },
                        navigationIcon = {
                            IconButton(onClick = onClose) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(lang, "go_back"))
                            }
                        },
                    )
                },
            ) { pad ->
            Column(modifier = Modifier.padding(pad).fillMaxSize()) {
                TabRow(selectedTabIndex = tabIdx) {
                    Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(tr(lang, "general")) })
                    Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(tr(lang, "appearance")) })
                    Tab(selected = tabIdx == 2, onClick = { tabIdx = 2 }, text = { Text(tr(lang, "help")) })
                }

                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (tabIdx) {
                        0 -> {
                            Text(tr(lang, "group_app_behavior"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    var inpOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "mobile_input_mode"), modifier = Modifier.weight(1f))
                                        Box {
                                            val k = if (settings.mobileInputMode == "keyboard") "mobile_input_keyboard" else "mobile_input_calculator"
                                            OutlinedButton(onClick = { inpOpen = true }) {
                                                Text(tr(lang, k), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = inpOpen,
                                                onDismissRequest = { inpOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf(
                                                    "calculator" to "mobile_input_calculator",
                                                    "keyboard" to "mobile_input_keyboard",
                                                ).forEach { (id, kItem) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, kItem)) },
                                                        onClick = {
                                                            inpOpen = false
                                                            onUpdateSettings(settings.copy(mobileInputMode = id))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    CardMenu(tr(lang, "copy_style"), copyStyles.associateWith { tr(lang, "copy_style_$it") },
                                        settings.copyStyle) { onUpdateSettings(settings.copy(copyStyle = it)) }
                                    Text(MathEvaluator.copiedFormula("10+5", settings.copyStyle, "USD", null, 2), style = MaterialTheme.typography.bodySmall)
                                    CardMenu(tr(lang, "crypto_unit"), listOf("auto", "manual").associateWith { tr(lang, "crypto_unit_$it") },
                                        settings.cryptoUnit) { onUpdateSettings(settings.copy(cryptoUnit = it)) }
                                    Text(tr(lang, "crypto_unit_sub"), style = MaterialTheme.typography.bodySmall)
                                    HorizontalDivider()
                                    Section(tr(lang, "prefs_quotes")) {
                                        CardMenu(tr(lang, "card_update"), cardPreferences.getValue("update").associateWith { tr(lang, "card_update_$it") },
                                            settings.rateUpdate) { onUpdateSettings(settings.copy(rateUpdate = it)) }
                                        CountRow(tr(lang, "quote_days"), tr(lang, "business_days_sub"), settings.quoteDays, 30) {
                                            onUpdateSettings(settings.copy(quoteDays = it))
                                        }
                                        GlobalPreference(settings, "fallback", onUpdateSettings)
                                        CardMenu(tr(lang, "wise_share"), listOf("tax", "ask", "never").associateWith { tr(lang, "wise_share_$it") },
                                            settings.wiseShare) { onUpdateSettings(settings.copy(wiseShare = it)) }
                                        Text(tr(lang, "wise_share_sub"), style = MaterialTheme.typography.bodySmall)
                                        TextButton(onClick = {
                                            val initial = AndroidAppSettings()
                                            onUpdateSettings(settings.copy(rateUpdate = initial.rateUpdate, quoteDays = initial.quoteDays,
                                                wiseShare = initial.wiseShare, cardPrefs = withPreference(settings.cardPrefs, "", "fallback", "")))
                                        }) { Text(tr(lang, "prefs_reset")) }
                                    }
                                    HorizontalDivider()
                                    Section(tr(lang, "prefs_tariffs")) {
                                        GlobalPreference(settings, "update", onUpdateSettings)
                                        CountRow(tr(lang, "tariff_days"), tr(lang, "business_days_sub"), settings.tariffToleranceDays, 30) {
                                            onUpdateSettings(settings.copy(tariffToleranceDays = it))
                                        }
                                        CardMenu(tr(lang, "catalog_method"), listOf("incremental", "selective", "full").associateWith { tr(lang, "catalog_method_$it") },
                                            settings.catalogMethod) { onUpdateSettings(settings.copy(catalogMethod = it)) }
                                        Text(tr(lang, "catalog_method_sub"), style = MaterialTheme.typography.bodySmall)
                                        CountRow(tr(lang, "catalog_backups"), tr(lang, "catalog_backups_sub"), settings.catalogBackups, 10) {
                                            onUpdateSettings(settings.copy(catalogBackups = it))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.weight(1f)) {
                                                Text(tr(lang, "catalog_title"))
                                                Text(
                                                    "${tr(lang, "catalog_in_use")}: $catalogVersion",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            OutlinedButton(onClick = {
                                                scope.launch { catalogCopies = withContext(Dispatchers.IO) { Catalog.backups() } }
                                            }) { Text(tr(lang, "catalog_restore"), maxLines = 1) }
                                        }
                                        TextButton(onClick = {
                                            val initial = AndroidAppSettings()
                                            onUpdateSettings(settings.copy(tariffToleranceDays = initial.tariffToleranceDays,
                                                catalogMethod = initial.catalogMethod, catalogBackups = initial.catalogBackups, cardPrefs = withPreference(settings.cardPrefs, "", "update", "")))
                                        }) { Text(tr(lang, "prefs_reset")) }
                                    }
                                }
                            }

                            Text(tr(lang, "group_sources_charts"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    var afbOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "auto_fallback"), modifier = Modifier.weight(1f))
                                        Box {
                                            val afbKey = if (settings.autoFallbackSource) "chart_fallback_auto" else "chart_fallback_manual"
                                            OutlinedButton(onClick = { afbOpen = true }) {
                                                Text(tr(lang, afbKey), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = afbOpen,
                                                onDismissRequest = { afbOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf(false to "chart_fallback_manual", true to "chart_fallback_auto").forEach { (flag, k) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, k)) },
                                                        onClick = {
                                                            afbOpen = false
                                                            onUpdateSettings(settings.copy(autoFallbackSource = flag))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    var cfmOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "chart_fallback_mode"), modifier = Modifier.weight(1f))
                                        Box {
                                            val cfmKey = if (settings.chartFallbackMode == "auto") "chart_fallback_auto" else "chart_fallback_manual"
                                            OutlinedButton(onClick = { cfmOpen = true }) {
                                                Text(tr(lang, cfmKey), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = cfmOpen,
                                                onDismissRequest = { cfmOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf("manual" to "chart_fallback_manual", "auto" to "chart_fallback_auto").forEach { (id, k) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, k)) },
                                                        onClick = {
                                                            cfmOpen = false
                                                            onUpdateSettings(settings.copy(chartFallbackMode = id))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    var syncOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "chart_sync_source"), modifier = Modifier.weight(1f))
                                        Box {
                                            val sk = if (settings.chartSourceSync == "auto") "chart_fallback_auto" else "chart_fallback_manual"
                                            OutlinedButton(onClick = { syncOpen = true }) {
                                                Text(tr(lang, sk), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = syncOpen,
                                                onDismissRequest = { syncOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf("auto" to "chart_fallback_auto", "manual" to "chart_fallback_manual").forEach { (id, k) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, k)) },
                                                        onClick = {
                                                            syncOpen = false
                                                            onUpdateSettings(
                                                                settings.copy(
                                                                    chartSourceSync = id,
                                                                    chartSource = if (id == "auto") "" else settings.chartSource,
                                                                ),
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                        }

                        1 -> {
                            Text(tr(lang, "group_display_behavior"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // 1. Language
                                    var langOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "language"), modifier = Modifier.weight(1f))
                                        Box {
                                            OutlinedButton(onClick = { langOpen = true }) {
                                                Text(kLanguages.firstOrNull { it.first == settings.language }?.second ?: settings.language)
                                            }
                                            DropdownMenu(
                                                expanded = langOpen,
                                                onDismissRequest = { langOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                kLanguages.forEach { (code, label) ->
                                                    DropdownMenuItem(
                                                        text = { Text(label) },
                                                        onClick = {
                                                            langOpen = false
                                                            onUpdateSettings(settings.copy(language = code))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 2. Date format
                                    var dfmtOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "date_format"), modifier = Modifier.weight(1f))
                                        Box {
                                            val dfKey = when (settings.dateFormat) {
                                                "eu" -> "date_format_eu"
                                                "us" -> "date_format_us"
                                                else -> "date_format_auto"
                                            }
                                            OutlinedButton(onClick = { dfmtOpen = true }) {
                                                Text(tr(lang, dfKey), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = dfmtOpen,
                                                onDismissRequest = { dfmtOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf(
                                                    "auto" to "date_format_auto",
                                                    "eu" to "date_format_eu",
                                                    "us" to "date_format_us",
                                                ).forEach { (id, k) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, k)) },
                                                        onClick = {
                                                            dfmtOpen = false
                                                            onUpdateSettings(settings.copy(dateFormat = id))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 3. Time format
                                    var tfmtOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "time_format"), modifier = Modifier.weight(1f))
                                        Box {
                                            val tfKey = when (settings.timeFormat) {
                                                "24h" -> "time_format_24h"
                                                "12h" -> "time_format_12h"
                                                else -> "time_format_auto"
                                            }
                                            OutlinedButton(onClick = { tfmtOpen = true }) {
                                                Text(tr(lang, tfKey), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = tfmtOpen,
                                                onDismissRequest = { tfmtOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf(
                                                    "auto" to "time_format_auto",
                                                    "24h" to "time_format_24h",
                                                    "12h" to "time_format_12h",
                                                ).forEach { (id, k) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, k)) },
                                                        onClick = {
                                                            tfmtOpen = false
                                                            onUpdateSettings(settings.copy(timeFormat = id))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 4. Default display mode (Simple / Charts)
                                    var modeOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "mode"), modifier = Modifier.weight(1f))
                                        Box {
                                            OutlinedButton(onClick = { modeOpen = true }) {
                                                Text(tr(lang, settings.mode))
                                            }
                                            DropdownMenu(
                                                expanded = modeOpen,
                                                onDismissRequest = { modeOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf("simple", "advanced").forEach { m ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, m)) },
                                                        onClick = {
                                                            modeOpen = false
                                                            onUpdateSettings(settings.copy(mode = m))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 5. Currency display
                                    var dispOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "currency_display"), modifier = Modifier.weight(1f))
                                        Box {
                                            val lblKey = when (settings.currencyDisplayMode) {
                                                "code" -> "display_code_only"
                                                "name" -> "display_name_only"
                                                else -> "display_code_name"
                                            }
                                            OutlinedButton(onClick = { dispOpen = true }) {
                                                Text(tr(lang, lblKey), maxLines = 1)
                                            }
                                            DropdownMenu(
                                                expanded = dispOpen,
                                                onDismissRequest = { dispOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf(
                                                    "code" to "display_code_only",
                                                    "code_name" to "display_code_name",
                                                    "name" to "display_name_only",
                                                ).forEach { (id, k) ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, k)) },
                                                        onClick = {
                                                            dispOpen = false
                                                            onUpdateSettings(settings.copy(currencyDisplayMode = id))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 6. Decimals
                                    Text("${tr(lang, "decimals")}: ${settings.decimals}", fontWeight = FontWeight.Medium)
                                    Slider(
                                        value = settings.decimals.toFloat(),
                                        onValueChange = { onUpdateSettings(settings.copy(decimals = it.toInt())) },
                                        valueRange = 2f..10f,
                                        steps = 7,
                                    )

                                    // 7. Zoom
                                    Text("${tr(lang, "zoom")}: ${settings.zoomPercent}%", fontWeight = FontWeight.Medium)
                                    Slider(
                                        value = settings.zoomPercent.toFloat(),
                                        onValueChange = { onUpdateSettings(settings.copy(zoomPercent = ((it / 5f).toInt() * 5).coerceIn(75, 150))) },
                                        valueRange = 75f..150f,
                                        steps = 14,
                                    )
                                }
                            }

                            Text(tr(lang, "group_colors_themes"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    var themeOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "theme"), modifier = Modifier.weight(1f))
                                        Box {
                                            OutlinedButton(onClick = { themeOpen = true }) {
                                                Text(tr(lang, "theme_${settings.theme}"))
                                            }
                                            DropdownMenu(
                                                expanded = themeOpen,
                                                onDismissRequest = { themeOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf("glass", "system", "light", "dark").forEach { t ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, "theme_$t")) },
                                                        onClick = {
                                                            themeOpen = false
                                                            onUpdateSettings(settings.copy(theme = t))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(tr(lang, "accent_color"), fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ACCENT_PRESETS.forEach { hex ->
                                            ColorDot(
                                                color = Color(hex),
                                                selected = settings.accentColor == hex,
                                                onClick = { onUpdateSettings(settings.copy(accentColor = hex)) },
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                colorPickerRequest = settings.accentColor to { picked ->
                                                    onUpdateSettings(settings.copy(accentColor = picked))
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        ) { Text("HSV", fontSize = 11.sp) }
                                    }

                                    var fontModeOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "font_color"), modifier = Modifier.weight(1f))
                                        Box {
                                            OutlinedButton(onClick = { fontModeOpen = true }) {
                                                Text(tr(lang, settings.fontColorMode))
                                            }
                                            DropdownMenu(
                                                expanded = fontModeOpen,
                                                onDismissRequest = { fontModeOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf("auto", "custom").forEach { fm ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, fm)) },
                                                        onClick = {
                                                            fontModeOpen = false
                                                            onUpdateSettings(settings.copy(fontColorMode = fm))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (settings.fontColorMode == "custom") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            FONT_PRESETS.forEach { hex ->
                                                ColorDot(
                                                    color = Color(hex),
                                                    selected = settings.fontColor == hex,
                                                    onClick = { onUpdateSettings(settings.copy(fontColor = hex)) },
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    colorPickerRequest = settings.fontColor to { picked ->
                                                        onUpdateSettings(settings.copy(fontColor = picked))
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) { Text("HSV", fontSize = 11.sp) }
                                        }
                                    }

                                    var bgModeOpen by remember { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "bg_color"), modifier = Modifier.weight(1f))
                                        Box {
                                            OutlinedButton(onClick = { bgModeOpen = true }) {
                                                Text(tr(lang, settings.bgColorMode))
                                            }
                                            DropdownMenu(
                                                expanded = bgModeOpen,
                                                onDismissRequest = { bgModeOpen = false },
                                                containerColor = opaqueCard,
                                                tonalElevation = 0.dp,
                                            ) {
                                                listOf("auto", "custom").forEach { bm ->
                                                    DropdownMenuItem(
                                                        text = { Text(tr(lang, bm)) },
                                                        onClick = {
                                                            bgModeOpen = false
                                                            onUpdateSettings(settings.copy(bgColorMode = bm))
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (settings.bgColorMode == "custom") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            BG_PRESETS.forEach { hex ->
                                                ColorDot(
                                                    color = Color(hex),
                                                    selected = settings.bgColor == hex,
                                                    onClick = { onUpdateSettings(settings.copy(bgColor = hex)) },
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    colorPickerRequest = settings.bgColor to { picked ->
                                                        onUpdateSettings(settings.copy(bgColor = picked))
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) { Text("HSV", fontSize = 11.sp) }
                                        }
                                    }

                                    SwitchRow(
                                        label = tr(lang, "auto_contrast"),
                                        checked = settings.autoContrast,
                                        onCheckedChange = { onUpdateSettings(settings.copy(autoContrast = it)) },
                                    )
                                }
                            }
                        }

                        else -> {
                            Text(tr(lang, "group_navigation"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column {
                                    TutorialsItem(lang)
                                    HorizontalDivider()
                                    ShortcutsItem(lang)
                                }
                            }

                            Text(tr(lang, "group_updates_diag"), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column {
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "check_updates")) },
                                        supportingContent = checkStatus.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                                        trailingContent = {
                                            FilledTonalButton(
                                                onClick = {
                                                    scope.launch {
                                                        checkStatus = "..."
                                                        val res = checkLatestGitHubRelease(ANDROID_APP_VERSION)
                                                        if (res.status == "update_available") {
                                                            localPending = res
                                                            checkStatus = "${tr(lang, "updates_available")} ${res.latestVersion}"
                                                        } else if (res.status == "up_to_date") {
                                                            localPending = null
                                                            val upMsg = "${tr(lang, "updates_up_to_date")} (v$ANDROID_APP_VERSION)"
                                                            checkStatus = upMsg
                                                            snackbarHostState.showSnackbar(upMsg)
                                                        } else {
                                                            checkStatus = "${tr(lang, "updates_error")} (${res.errorDetail})"
                                                        }
                                                    }
                                                },
                                            ) { Text(tr(lang, "check_updates")) }
                                        },
                                    )
                                    localPending?.takeIf { it.status == "update_available" }?.let { upd ->
                                        HorizontalDivider()
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                            headlineContent = { Text(tr(lang, "update_invite_title")) },
                                            supportingContent = {
                                                Text(
                                                    "v$ANDROID_APP_VERSION → ${upd.latestVersion}" +
                                                        if (autoUpdateError.isNotEmpty()) " · ${tr(lang, "update_auto_failed_title")}" else "",
                                                )
                                            },
                                            trailingContent = {
                                                Button(onClick = { onTriggerUpdate(upd) }) {
                                                    Text(tr(lang, "update_now"))
                                                }
                                            },
                                        )
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                            headlineContent = {
                                                val bullets = extractShortUpdateBullets(upd.changelogBody.ifEmpty { upd.summary }, 4)
                                                Text(
                                                    if (bullets.isNotEmpty()) bullets.joinToString("\n") { "• $it" }
                                                    else upd.summary.ifEmpty { tr(lang, "update_summary_fallback") },
                                                )
                                            },
                                            trailingContent = {
                                                OutlinedButton(onClick = { showReleaseChanges = upd }) {
                                                    Text(tr(lang, "update_view_changes"))
                                                }
                                            },
                                        )
                                    }
                                    HorizontalDivider()
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SwitchRow(
                                            label = tr(lang, "auto_check_updates"),
                                            checked = settings.autoCheckUpdates,
                                            onCheckedChange = { onUpdateSettings(settings.copy(autoCheckUpdates = it)) },
                                        )
                                        SwitchRow(
                                            label = tr(lang, "auto_update"),
                                            checked = settings.autoUpdate,
                                            enabled = AUTO_UPDATE_AVAILABLE && settings.autoCheckUpdates,
                                            onCheckedChange = { onUpdateSettings(settings.copy(autoUpdate = it)) },
                                        )
                                        if (!AUTO_UPDATE_AVAILABLE) {
                                            Text(tr(lang, "auto_update_store"), style = MaterialTheme.typography.bodySmall)
                                        }
                                        SwitchRow(
                                            label = tr(lang, "persist_logs"),
                                            checked = settings.persistLogs,
                                            onCheckedChange = {
                                                SessionLogger.setPersist(it, settings.deleteLogsAfter7Days)
                                                onUpdateSettings(settings.copy(persistLogs = it))
                                            },
                                        )
                                        SwitchRow(
                                            label = tr(lang, "delete_logs_7d"),
                                            checked = settings.deleteLogsAfter7Days,
                                            enabled = settings.persistLogs,
                                            onCheckedChange = {
                                                SessionLogger.setPersist(settings.persistLogs, it)
                                                onUpdateSettings(settings.copy(deleteLogsAfter7Days = it))
                                            },
                                        )
                                    }
                                    HorizontalDivider()
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "send_feedback")) },
                                        supportingContent = { Text(tr(lang, "help_feedback_sub")) },
                                        leadingContent = { Icon(Icons.AutoMirrored.Filled.Send, null) },
                                        trailingContent = {
                                            Icon(Icons.Default.ArrowDropDown, null,
                                                Modifier.rotate(if (feedbackExpanded) 180f else 0f))
                                        },
                                        modifier = Modifier.clickable(role = Role.Button) {
                                            if (feedbackExpanded) focusManager.clearFocus()
                                            feedbackExpanded = !feedbackExpanded
                                        },
                                    )
                                    if (feedbackExpanded) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = feedbackEmail,
                                                onValueChange = { feedbackEmail = it },
                                                label = { Text(tr(lang, "reply_hint")) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            OutlinedTextField(
                                                value = feedbackText,
                                                onValueChange = { feedbackText = it },
                                                minLines = 2,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val msg = feedbackText.trim()
                                                        openExternalGithubIssue(
                                                            ctx,
                                                            "[Feedback] CoinCalc v$ANDROID_APP_VERSION",
                                                            msg.ifEmpty { "Feedback submitted from CoinCalc Android." },
                                                            labels = "feedback",
                                                        )
                                                    },
                                                ) { Text(tr(lang, "error_open_github_issue"), fontSize = 12.sp) }
                                                Button(
                                                    enabled = !sendingFeedback,
                                                    onClick = {
                                                        val msg = feedbackText.trim()
                                                        if (msg.isNotEmpty()) {
                                                            val em = feedbackEmail.trim()
                                                            sendingFeedback = true
                                                            scope.launch {
                                                                val (ok, _) = sendFormspreeReport(
                                                                    "Feedback",
                                                                    "CoinCalc Feedback",
                                                                    buildFeedbackReportBody(msg, replyEmail = em),
                                                                    replyEmail = em,
                                                                )
                                                                sendingFeedback = false
                                                                if (ok) {
                                                                    feedbackText = ""
                                                                    snackbarHostState.showSnackbar(tr(lang, "feedback_sent"))
                                                                } else {
                                                                    showFeedbackFailPrompt = msg
                                                                }
                                                            }
                                                        }
                                                    },
                                                ) { Text(if (sendingFeedback) tr(lang, "feedback_sending") else tr(lang, "send_feedback")) }
                                            }
                                        }
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = opaqueCard),
                            ) {
                                Column {
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "changelog")) },
                                        modifier = Modifier.clickable { showChangelog = true },
                                    )
                                    HorizontalDivider()
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "license")) },
                                        supportingContent = { Text("MIT License") },
                                        modifier = Modifier.clickable { showLicense = true },
                                    )
                                    HorizontalDivider()
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "privacy")) },
                                        modifier = Modifier.clickable { showPrivacy = true },
                                    )
                                    HorizontalDivider()
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "about")) },
                                        supportingContent = { Text("CoinCalc · ${tr(lang, "about_version")}") },
                                        modifier = Modifier.clickable { showAbout = true },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAbout) AboutDialog(settings) { showAbout = false }

    catalogCopies?.let { copies ->
        RestoreDialog(settings, copies, onClose = { catalogCopies = null }) { digest ->
            catalogCopies = null
            scope.launch {
                val restored = restoreCatalog(digest)
                if (restored) onCatalogRestored()
                snackbarHostState.showSnackbar(tr(lang, if (restored) "catalog_restored" else "catalog_restore_failed"))
            }
        }
    }

    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text(tr(lang, "license")) },
            text = { Text("MIT License\n\nCopyright (c) 2026 Tebaldi (TebaldiMaster)\nPermission is hereby granted, free of charge, to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software under the MIT License.") },
            confirmButton = { TextButton(onClick = { showLicense = false }) { Text("OK") } },
        )
    }

    if (showPrivacy) {
        val assets = LocalContext.current.assets
        val policy = remember(lang) {
            val name = if (lang == "en") "privacy.md" else "privacy.${lang.replace('_', '-')}.md"
            assets.open("privacy/$name").use { it.readBytes().decodeToString() }
        }
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            containerColor = opaqueCard,
            title = { Text(tr(lang, "privacy")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    MarkdownBlockView(policy)
                }
            },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("OK") } },
        )
    }

    if (showChangelog) {
        AlertDialog(
            onDismissRequest = { showChangelog = false },
            containerColor = opaqueCard,
            title = { Text(tr(lang, "changelog")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    MarkdownBlockView(trChangelogText(lang))
                }
            },
            confirmButton = { TextButton(onClick = { showChangelog = false }) { Text("OK") } },
        )
    }

    showReleaseChanges?.let { upd ->
        val diffMd = extractVersionDiffMarkdown(
            changelogContent = trChangelogText(lang),
            installedVersion = ANDROID_APP_VERSION,
            latestVersion = upd.latestVersion,
            remoteBody = upd.changelogBody,
        ).ifEmpty { tr(lang, "update_summary_fallback") }
        AlertDialog(
            onDismissRequest = { showReleaseChanges = null },
            containerColor = opaqueCard,
            title = { Text("${tr(lang, "update_changelog_title")} (${upd.latestVersion})") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    MarkdownBlockView(diffMd)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = upd.releaseUrl.ifEmpty { "https://github.com/TebaldiMaster/CoinCalc/releases/latest" }
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                    showReleaseChanges = null
                }) { Text(tr(lang, "update_open_release")) }
            },
            dismissButton = { TextButton(onClick = { showReleaseChanges = null }) { Text("OK") } },
        )
    }

    showFeedbackFailPrompt?.let { pendingMsg ->
        AlertDialog(
            onDismissRequest = { showFeedbackFailPrompt = null },
            containerColor = opaqueCard,
            title = { Text(tr(lang, "error_title")) },
            text = { Text(tr(lang, "feedback_send_failed_body")) },
            confirmButton = {
                Button(onClick = {
                    showFeedbackFailPrompt = null
                    openExternalGithubIssue(ctx, "[Feedback] CoinCalc v$ANDROID_APP_VERSION", pendingMsg, labels = "feedback")
                }) { Text(tr(lang, "yes_btn")) }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackFailPrompt = null }) { Text(tr(lang, "update_cancel")) }
            },
        )
    }

    colorPickerRequest?.let { (initialHex, onPicked) ->
        var hsv by remember(initialHex) {
            val arr = FloatArray(3)
            AndroidColor.colorToHSV(Color(initialHex).toArgb(), arr)
            mutableStateOf(Triple(arr[0], arr[1], arr[2]))
        }
        val preview = Color.hsv(hsv.first, hsv.second, hsv.third)
        AlertDialog(
            onDismissRequest = { colorPickerRequest = null },
            containerColor = opaqueCard,
            title = { Text(tr(lang, "custom_color_wheel")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(preview, RoundedCornerShape(10.dp))
                            .border(1.dp, safeOnBg.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                    )
                    Slider(value = hsv.first, onValueChange = { hsv = hsv.copy(first = it) }, valueRange = 0f..360f)
                    Slider(value = hsv.second, onValueChange = { hsv = hsv.copy(second = it) }, valueRange = 0f..1f)
                    Slider(value = hsv.third, onValueChange = { hsv = hsv.copy(third = it) }, valueRange = 0f..1f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPicked(preview.toArgb().toLong() and 0xFFFFFFFFL)
                    colorPickerRequest = null
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { colorPickerRequest = null }) { Text(tr(lang, "update_cancel")) }
            },
        )
    }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 12.dp),
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Text(if (open) "▾" else "▸")
    }
    if (open) Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun CountRow(label: String, help: String, value: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(label)
            Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { onChange(value - 1) }, enabled = value > 0) {
            Text("−", modifier = Modifier.semantics { contentDescription = "$label −" })
        }
        Text("$value")
        TextButton(onClick = { onChange(value + 1) }, enabled = value < max) {
            Text("+", modifier = Modifier.semantics { contentDescription = "$label +" })
        }
    }
}

@Composable
private fun GlobalPreference(s: AndroidAppSettings, key: String, change: (AndroidAppSettings) -> Unit) {
    CardMenu(tr(s.language, "card_$key"), cardPreferences.getValue(key).associateWith { tr(s.language, "card_${key}_$it") },
        preference(s.cardPrefs, key).first) { change(s.copy(cardPrefs = withPreference(s.cardPrefs, "", key, it))) }
    Text(tr(s.language, "card_prefs_sub"), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color.Gray.copy(alpha = 0.5f)), CircleShape)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun AboutGroupRow(
    title: String,
    subtitle: String?,
    trailing: String?,
    isFirst: Boolean,
    isLast: Boolean,
    containerColor: Color,
    borderColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    onClick: (() -> Unit)?,
) {
    val topRadius = if (isFirst) 16.dp else 6.dp
    val bottomRadius = if (isLast) 16.dp else 6.dp
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )
    Surface(
        color = containerColor,
        shape = shape,
        border = BorderStroke(0.75.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = titleColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        color = subtitleColor,
                        fontSize = 12.sp,
                    )
                }
            }
            if (!trailing.isNullOrEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = trailing,
                    color = if (onClick != null && trailing.length > 1) MaterialTheme.colorScheme.primary else titleColor.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
