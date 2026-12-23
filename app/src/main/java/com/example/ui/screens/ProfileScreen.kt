package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalizedStrings
import com.example.data.MatchRecordEntity
import com.example.data.PlayerProfileEntity
import com.example.ui.components.GlossyActionButton
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RoyalAvatars
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.CrispIvory
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.LudoRed
import com.example.ui.theme.WarmSlate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: PlayerProfileEntity?,
    matchHistory: List<MatchRecordEntity>,
    strings: LocalizedStrings,
    onSaveProfile: (name: String, avatarIndex: Int, avatarUri: String?) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalGamePalette.current
    val clipboard = LocalClipboardManager.current
    var showEditDialog by remember { mutableStateOf(false) }

    val wins = profile?.wins ?: 0
    val losses = profile?.losses ?: 0
    val totalGames = wins + losses
    val winRate = if (totalGames > 0) (wins * 100) / totalGames else 0
    val xp = profile?.xp ?: 0
    val level = (xp / 250) + 1
    val xpInLevel = xp % 250

    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionHeader(title = strings.profileTitle) }

        // Profile Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.card,
                border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlayerAvatar(
                        avatarIndex = profile?.avatarIndex ?: 0,
                        avatarUri = profile?.avatarUri,
                        size = 86.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = profile?.displayName ?: "Shobhit Player",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispIvory
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${strings.playerId}: ${profile?.playerId ?: "SKS-000000"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSlate
                        )
                        IconButton(
                            onClick = {
                                val id = profile?.playerId ?: return@IconButton
                                clipboard.setText(AnnotatedString(id))
                                onShowToast("Copied $id")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, "Copy ID", tint = ImperialGold, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Level XP bar
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${strings.level} $level", style = MaterialTheme.typography.labelLarge, color = ImperialGold)
                            Text("$xpInLevel / 250 XP", style = MaterialTheme.typography.labelSmall, color = WarmSlate)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { xpInLevel / 250f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = ImperialGold,
                            trackColor = palette.bgBottom
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    GlossyActionButton(
                        text = strings.editProfile,
                        icon = Icons.Rounded.Edit,
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_button")
                    )
                }
            }
        }

        // Stats Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(strings.wins, "$wins", AccentEmerald, Modifier.weight(1f))
                    StatTile(strings.losses, "$losses", LudoRed, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(strings.captures, "${profile?.totalCaptures ?: 0}", ImperialGold, Modifier.weight(1f))
                    StatTile(strings.winRate, "$winRate%", AccentCyan, Modifier.weight(1f))
                }
            }
        }

        // Match History
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(Icons.Rounded.History, null, tint = ImperialGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.matchHistory, style = MaterialTheme.typography.titleLarge, color = CrispIvory)
            }
        }

        if (matchHistory.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(strings.noHistoryYet, style = MaterialTheme.typography.titleMedium, color = CrispIvory)
                        Spacer(Modifier.height(4.dp))
                        Text(strings.noHistoryHint, style = MaterialTheme.typography.bodyMedium, color = WarmSlate)
                    }
                }
            }
        } else {
            items(matchHistory, key = { it.id }) { rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (rec.playerWon) AccentEmerald else LudoRed).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (rec.playerWon) strings.won else strings.lost,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rec.playerWon) AccentEmerald else LudoRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rec.playerCount}P • ${rec.winnerName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispIvory
                            )
                            Text(
                                text = "${dateFormatter.format(Date(rec.timestamp))} • #${rec.playerRank}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmSlate
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            strings = strings,
            onDismiss = { showEditDialog = false },
            onSave = { name, avatarIdx, uri ->
                onSaveProfile(name, avatarIdx, uri)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = WarmSlate)
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: PlayerProfileEntity,
    strings: LocalizedStrings,
    onDismiss: () -> Unit,
    onSave: (name: String, avatarIndex: Int, avatarUri: String?) -> Unit
) {
    val palette = LocalGamePalette.current
    val context = LocalContext.current
    var name by remember { mutableStateOf(profile.displayName) }
    var selectedAvatar by remember { mutableIntStateOf(profile.avatarIndex) }
    var selectedUri by remember { mutableStateOf(profile.avatarUri) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Safe ignore if provider does not support persistable permission
            }
            selectedUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = { Text(strings.editProfile, color = ImperialGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PlayerAvatar(
                        avatarIndex = selectedAvatar,
                        avatarUri = selectedUri,
                        size = 76.dp
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddAPhoto, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.changePhoto)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    label = { Text(strings.username) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        focusedTextColor = CrispIvory,
                        unfocusedTextColor = CrispIvory
                    )
                )

                Text(strings.chooseAvatar, style = MaterialTheme.typography.labelLarge, color = WarmSlate)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(RoyalAvatars) { idx, preset ->
                        val isSelected = selectedUri == null && selectedAvatar == idx
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(preset.startColor, preset.endColor)))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) ImperialGold else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    selectedAvatar = idx
                                    selectedUri = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(preset.icon, preset.label, tint = CrispIvory, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, selectedAvatar, selectedUri) }) {
                Text(strings.save, color = ImperialGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = WarmSlate)
            }
        }
    )
}
