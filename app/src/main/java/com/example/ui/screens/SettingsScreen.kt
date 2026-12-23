package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.core.AppLanguage
import com.example.core.LocalizedStrings
import com.example.data.UserSettings
import com.example.game.PlayerColor
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BoardThemeStyle
import com.example.ui.theme.CrimsonBg
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.LudoRed
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.WarmSlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(
    settings: UserSettings,
    strings: LocalizedStrings,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleFastAnim: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (BoardThemeStyle) -> Unit,
    onToggleProMode: (Boolean) -> Unit,
    onToggleProColor: (PlayerColor) -> Unit,
    onSelectProPrimaryRoll: (Int) -> Unit,
    onResetStats: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalGamePalette.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isHindi = settings.language == AppLanguage.HINDI
    var showResetConfirm by remember { mutableStateOf(false) }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { destUri ->
        if (destUri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val srcApk = File(context.applicationInfo.sourceDir)
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        srcApk.inputStream().use { input -> input.copyTo(out) }
                    } != null
                } catch (_: Exception) {
                    false
                }
            }
            onShowToast(
                when {
                    saved && isHindi -> "SK-Shobhit-Ludo.apk सेव हो गया!"
                    saved -> "Saved SK-Shobhit-Ludo.apk!"
                    isHindi -> "APK सेव नहीं हो सका।"
                    else -> "Could not save APK file."
                }
            )
        }
    }

    fun shareInstalledApk() {
        coroutineScope.launch {
            val sharedUri = withContext(Dispatchers.IO) {
                try {
                    val srcApk = File(context.applicationInfo.sourceDir)
                    val outDir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
                    val outFile = File(outDir, "SK-Shobhit-Ludo.apk")
                    srcApk.inputStream().use { input ->
                        outFile.outputStream().use { out -> input.copyTo(out) }
                    }
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outFile
                    )
                } catch (_: Exception) {
                    null
                }
            }
            if (sharedUri != null) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, sharedUri)
                    putExtra(Intent.EXTRA_SUBJECT, "SK Shobhit Ludo")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(
                        sendIntent,
                        if (isHindi) "ऐप (APK) शेयर करें" else "Share App (APK)"
                    )
                )
            } else {
                onShowToast(if (isHindi) "APK शेयर नहीं हो सका।" else "Could not share APK.")
            }
        }
    }

    val sharedAppUrl = "https://ais-pre-ihsmhp6v3hmrbgw2k2ez5d-19838170897.asia-northeast1.run.app"
    fun copyAppLink() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("SK Shobhit Ludo Link", sharedAppUrl))
        onShowToast(if (isHindi) "ऐप लिंक कॉपी हो गया!" else "App link copied!")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(title = strings.settingsTitle) }

        // Audio & Feel Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsToggleRow(
                        title = strings.soundEffects,
                        icon = Icons.Rounded.VolumeUp,
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "toggle_sound"
                    )
                    SettingsToggleRow(
                        title = strings.backgroundMusic,
                        icon = Icons.Rounded.MusicNote,
                        checked = settings.musicEnabled,
                        onCheckedChange = onToggleMusic,
                        testTag = "toggle_music"
                    )
                    SettingsToggleRow(
                        title = strings.vibration,
                        icon = Icons.Rounded.Vibration,
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        testTag = "toggle_vibration"
                    )
                    SettingsToggleRow(
                        title = strings.fastAnimations,
                        icon = Icons.Rounded.Speed,
                        checked = settings.fastAnimations,
                        onCheckedChange = onToggleFastAnim,
                        testTag = "toggle_fast_anim"
                    )
                }
            }
        }

        // Pro Option Card (ON/OFF + 4 color tick selectors + 10x6->1 / 10x1->1)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(
                    width = if (settings.proModeEnabled) 1.6.dp else 1.dp,
                    color = if (settings.proModeEnabled) ImperialGold else palette.border.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsToggleRow(
                        title = "Pro",
                        icon = Icons.Rounded.WorkspacePremium,
                        checked = settings.proModeEnabled,
                        onCheckedChange = onToggleProMode,
                        testTag = "toggle_pro_mode"
                    )

                    AnimatedVisibility(visible = settings.proModeEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "सिर्फ एक रंग चुनें: खाली उसी पर पहले 3 बार ${settings.proPrimaryRoll} और 4थे टैप पर 1 गिरेगा (बाकी सब रैंडम)"
                                } else {
                                    "Pick one color: only that color rolls ${settings.proPrimaryRoll} for 3 taps, then 1 on the 4th tap (others roll random)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSlate
                            )

                            // 4 Color Tick Chips (Red, Green, Yellow, Blue) — strictly single select
                            val selectedProColor = settings.proSelectedColors.firstOrNull()
                            val colorOrder = listOf(
                                PlayerColor.RED to (if (isHindi) "लाल" else "Red"),
                                PlayerColor.GREEN to (if (isHindi) "हरा" else "Green"),
                                PlayerColor.YELLOW to (if (isHindi) "पीला" else "Yellow"),
                                PlayerColor.BLUE to (if (isHindi) "नीला" else "Blue")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                colorOrder.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { (color, label) ->
                                            val checked = color.name == selectedProColor
                                            ProColorTickBox(
                                                label = label,
                                                color = color.primaryColor,
                                                checked = checked,
                                                onClick = { onToggleProColor(color) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("pro_color_${color.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact 2-choice roll pattern row: 3×6 → 1  OR  3×1 → 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = settings.proPrimaryRoll == 6,
                                    onClick = { onSelectProPrimaryRoll(6) },
                                    label = { Text("3× 6 → 1", fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ImperialGold,
                                        selectedLabelColor = RoyalNavyDeep
                                    ),
                                    modifier = Modifier.testTag("pro_pattern_6")
                                )
                                FilterChip(
                                    selected = settings.proPrimaryRoll == 1,
                                    onClick = { onSelectProPrimaryRoll(1) },
                                    label = { Text("3× 1 → 1", fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ImperialGold,
                                        selectedLabelColor = RoyalNavyDeep
                                    ),
                                    modifier = Modifier.testTag("pro_pattern_1")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Language Selector (English / हिन्दी)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = ImperialGold)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.language, style = MaterialTheme.typography.titleMedium, color = CrispIvory)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                            label = { Text(strings.english) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialGold,
                                selectedLabelColor = RoyalNavyDeep
                            ),
                            modifier = Modifier.testTag("lang_en_chip")
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.HINDI,
                            onClick = { onSelectLanguage(AppLanguage.HINDI) },
                            label = { Text(strings.hindi) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImperialGold,
                                selectedLabelColor = RoyalNavyDeep
                            ),
                            modifier = Modifier.testTag("lang_hi_chip")
                        )
                    }
                }
            }
        }

        // Royal Theme Picker
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, null, tint = ImperialGold)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.boardTheme, style = MaterialTheme.typography.titleMedium, color = CrispIvory)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeSwatchChip(
                            label = strings.themeRoyal,
                            swatch = RoyalIndigo,
                            selected = settings.themeStyle == BoardThemeStyle.ROYAL,
                            onClick = { onSelectTheme(BoardThemeStyle.ROYAL) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeSwatchChip(
                            label = strings.themeEmerald,
                            swatch = EmeraldBg,
                            selected = settings.themeStyle == BoardThemeStyle.EMERALD,
                            onClick = { onSelectTheme(BoardThemeStyle.EMERALD) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeSwatchChip(
                            label = strings.themeCrimson,
                            swatch = CrimsonBg,
                            selected = settings.themeStyle == BoardThemeStyle.CRIMSON,
                            onClick = { onSelectTheme(BoardThemeStyle.CRIMSON) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Cloud Status Card (Transparent & honest)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.bgBottom.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudOff, null, tint = ImperialGold)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.cloudStatus, style = MaterialTheme.typography.titleMedium, color = ImperialGold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(strings.cloudDisabledNote, style = MaterialTheme.typography.bodyMedium, color = WarmSlate)
                }
            }
        }

        // Offline App Export / Download APK Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Download, null, tint = ImperialGold)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isHindi) "ऐप डाउनलोड / शेयर (APK)" else "Download / Share App (APK)",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispIvory
                        )
                    }
                    Text(
                        text = if (isHindi) {
                            "बिना इंटरनेट इस ऐप की APK फाइल फोन में सेव करें या दोस्तों को सीधे शेयर करें।"
                        } else {
                            "Save this app's APK file to your phone or share it offline with friends."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSlate
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { saveApkLauncher.launch("SK-Shobhit-Ludo.apk") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialGold,
                                contentColor = RoyalNavyDeep
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_apk_button")
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) "APK सेव" else "Save APK",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { shareInstalledApk() },
                            border = BorderStroke(1.5.dp, ImperialGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispIvory),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_apk_button")
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp), tint = ImperialGold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) "शेयर" else "Share",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { copyAppLink() },
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispIvory),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_app_link_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp), tint = ImperialGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isHindi) "लिंक कॉपी करें" else "Copy App Link",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Reset Local Stats
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showResetConfirm = true },
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, LudoRed.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = LudoRed)
                    Spacer(Modifier.width(12.dp))
                    Text(strings.resetStats, style = MaterialTheme.typography.titleMedium, color = LudoRed)
                }
            }
        }

        item {
            Text(
                text = strings.versionInfo,
                style = MaterialTheme.typography.labelMedium,
                color = WarmSlate,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.card,
            title = { Text(strings.resetStats, color = LudoRed) },
            text = { Text(strings.resetStatsConfirm, color = CrispIvory) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetStats()
                    }
                ) { Text(strings.confirm, color = LudoRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(strings.cancel, color = WarmSlate)
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = ImperialGold)
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = CrispIvory,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = RoyalNavyDeep,
                checkedTrackColor = ImperialGold
            )
        )
    }
}

@Composable
private fun ThemeSwatchChip(
    label: String,
    swatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = swatch,
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) ImperialGold else Color.White.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selected) ImperialGold else Color.White.copy(alpha = 0.35f))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CrispIvory,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProColorTickBox(
    label: String,
    color: Color,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (checked) color.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            width = if (checked) 2.dp else 1.dp,
            color = if (checked) color else Color.White.copy(alpha = 0.22f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = CrispIvory,
                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (checked) ImperialGold else Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = label,
                        tint = RoyalNavyDeep,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
