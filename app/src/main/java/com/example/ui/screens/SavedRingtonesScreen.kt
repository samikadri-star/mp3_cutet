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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioQuality
import com.example.audio.PlaybackState
import com.example.audio.RingtoneTargetType
import com.example.audio.formatBytesArabicFriendly
import com.example.audio.formatTimeMmSs
import com.example.data.local.SavedRingtoneEntity
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.SkyHeaderBanner
import com.example.ui.theme.SkyBackground
import com.example.ui.theme.SkyCardBorder
import com.example.ui.theme.SkyOnSoftContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkyPrimaryDark
import com.example.ui.theme.SkySoftContainer
import com.example.ui.theme.SkySoftPill
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SavedRingtonesScreen(
    savedRingtones: List<SavedRingtoneEntity>,
    latestSavedId: Long?,
    playbackState: PlaybackState,
    onTogglePlaySaved: (SavedRingtoneEntity) -> Unit,
    onAssignTone: (SavedRingtoneEntity, RingtoneTargetType) -> Unit,
    onDeleteSaved: (SavedRingtoneEntity) -> Unit,
    onNewCutClick: () -> Unit,
    onBackClick: () -> Unit,
    onExitClick: () -> Unit
) {
    val featured = savedRingtones.firstOrNull { it.id == latestSavedId }
        ?: savedRingtones.firstOrNull()
    val history = if (featured != null) {
        savedRingtones.filter { it.id != featured.id }
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyBackground)
    ) {
        SkyHeaderBanner(
            title = stringResource(R.string.saved_header_title),
            subtitle = stringResource(R.string.saved_header_subtitle),
            showBackButton = true,
            onBackClick = onBackClick,
            onExitClick = onExitClick
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (featured != null) {
                    item {
                        FeaturedRingtoneCard(
                            item = featured,
                            isPlaying = playbackState.isPlaying && playbackState.activeTag == "saved_${featured.id}",
                            onTogglePlay = { onTogglePlaySaved(featured) },
                            onSetRingtone = { onAssignTone(featured, RingtoneTargetType.RINGTONE) },
                            onSetNotification = { onAssignTone(featured, RingtoneTargetType.NOTIFICATION) }
                        )
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SkyCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.saved_empty_subtitle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                }

                if (history.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.saved_history_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SkySoftPill
                            ) {
                                Text(
                                    text = "${history.size} نغمات",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkyOnSoftContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    items(items = history, key = { it.id }) { item ->
                        SavedRingtoneHistoryCard(
                            item = item,
                            isPlaying = playbackState.isPlaying && playbackState.activeTag == "saved_${item.id}",
                            onTogglePlay = { onTogglePlaySaved(item) },
                            onSetRingtone = { onAssignTone(item, RingtoneTargetType.RINGTONE) },
                            onDelete = { onDeleteSaved(item) }
                        )
                    }
                }
            }
        }

        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onNewCutClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("new_ringtone_cut_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.saved_new_cut_cta),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                DeveloperFooter()
            }
        }
    }
}

@Composable
private fun FeaturedRingtoneCard(
    item: SavedRingtoneEntity,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSetRingtone: () -> Unit,
    onSetNotification: () -> Unit
) {
    val qualityLabel = when (AudioQuality.fromCode(item.qualityCode)) {
        AudioQuality.HIGH -> "جودة عالية"
        AudioQuality.MEDIUM -> "جودة متوسطة"
        AudioQuality.STANDARD -> "جودة عادية"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.6.dp, SkyPrimary),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_saved_ringtone_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(SkyPrimary)
                        .clickable(onClick = onTogglePlay)
                        .testTag("featured_play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTimeMmSs(item.durationSeconds)} • ${formatBytesArabicFriendly(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = SkySoftPill
                ) {
                    Text(
                        text = qualityLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyOnSoftContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSetRingtone,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("set_as_ringtone_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.saved_set_ringtone),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onSetNotification,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkySoftPill,
                        contentColor = SkyOnSoftContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("set_as_notification_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.saved_set_notification),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedRingtoneHistoryCard(
    item: SavedRingtoneEntity,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSetRingtone: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, SkyCardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SkySoftContainer)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = SkyPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.bitrateKbps} kbps • ${formatBytesArabicFriendly(item.fileSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Text(
                text = formatTimeMmSs(item.durationSeconds),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = SkyPrimaryDark
            )

            IconButton(
                onClick = onSetRingtone,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = stringResource(R.string.saved_set_ringtone),
                    tint = SkyPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_ringtone),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
