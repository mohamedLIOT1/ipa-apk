/* Copyright (C) 2026 Rivo Extra Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.Disc
import compose.icons.feathericons.Plus
import compose.icons.feathericons.X
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.library.local.LocalPlaylist

private val PickerBg = Color(0xFF0E1816)
private val PickerCard = Color(0xFF14211E)
private val PickerBorder = Color(0xFF233531)
private val PickerTeal = Color(0xFF1ED7B5)
private val PickerInk = Color(0xFF0B1110)
private val PickerMuted = Color(0xFF8AA09B)

@Composable
internal fun OfflinePlaylistPickerDialog(
    trackTitle: String?,
    playlists: List<LocalPlaylist>,
    onAddToPlaylist: (playlistId: String) -> Unit,
    onCreatePlaylist: (name: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PickerBg)
                .border(1.2.dp, PickerBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (trackTitle != null) "Add to Offline Playlist" else "New Offline Playlist",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                    )
                    if (!trackTitle.isNullOrBlank()) {
                        Text(
                            text = trackTitle,
                            color = PickerMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(FeatherIcons.X, contentDescription = "Close", tint = PickerMuted, modifier = Modifier.size(16.dp))
                }
            }

            // Create new playlist row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(PickerCard)
                        .border(1.dp, PickerBorder, RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    if (newName.isEmpty()) {
                        Text(
                            text = "Playlist name...",
                            color = PickerMuted,
                            fontSize = 12.sp,
                        )
                    }
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                        cursorBrush = SolidColor(PickerTeal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (newName.isNotBlank()) PickerTeal else PickerCard)
                        .border(1.dp, if (newName.isNotBlank()) PickerTeal else PickerBorder, RoundedCornerShape(9.dp))
                        .clickable(enabled = newName.isNotBlank()) {
                            onCreatePlaylist(newName.trim())
                            newName = ""
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (trackTitle != null) "Create +" else "Create",
                        color = if (newName.isNotBlank()) PickerInk else PickerMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            if (trackTitle != null && playlists.isNotEmpty()) {
                Text(
                    text = "EXISTING PLAYLISTS",
                    color = PickerMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp,
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(PickerCard)
                                .border(1.dp, PickerBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddToPlaylist(pl.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(PickerTeal.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(FeatherIcons.Disc, contentDescription = null, tint = PickerTeal, modifier = Modifier.size(15.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${pl.trackPaths.size} tracks",
                                    color = PickerMuted,
                                    fontSize = 10.sp,
                                )
                            }
                            AppIcon(FeatherIcons.Plus, contentDescription = "Add", tint = PickerTeal, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
