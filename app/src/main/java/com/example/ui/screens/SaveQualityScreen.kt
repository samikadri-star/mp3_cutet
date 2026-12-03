package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioQuality
import com.example.audio.AudioTrackInfo
import com.example.audio.formatArabicMinutesSeconds
import com.example.audio.formatBytesArabicFriendly
import com.example.audio.formatTimeMmSs
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.SkyHeaderBanner
import com.example.ui.theme.SkyBackground
import com.example.ui.theme.SkyCardBorder
import com.example.ui.theme.SkyOnSoftContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkyPrimaryDark
import com.example.ui.theme.SkySoftPill
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SaveQualityScreen(
    track: AudioTrackInfo,
    startSeconds: Int,
    endSeconds: Int,
    selectedQuality: AudioQuality,
    isSaving: Boolean,
    onSelectQuality: (AudioQuality) -> Unit,
    onConfirmSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    onExitClick: () -> Unit
) {
    val trimmedSeconds = (endSeconds - startSeconds).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyBackground)
    ) {
        SkyHeaderBanner(
            title = stringResource(R.string.quality_header_title),
            subtitle = track.displayName,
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
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Trimmed clip info summary card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SkyCardBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(SkyPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCut,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "حجم المقطع المقطوع",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = formatArabicMinutesSeconds(trimmedSeconds),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = SkyPrimaryDark
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SkySoftPill
                        ) {
                            Text(
                                text = "${formatTimeMmSs(startSeconds)} - ${formatTimeMmSs(endSeconds)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SkyOnSoftContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.quality_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.quality_section_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                QualityOptionCard(
                    title = stringResource(R.string.quality_high_title),
                    badgeText = stringResource(R.string.quality_high_badge),
                    subtitle = stringResource(R.string.quality_high_desc),
                    sizeText = formatBytesArabicFriendly(AudioQuality.HIGH.estimateBytes(trimmedSeconds)),
                    selected = selectedQuality == AudioQuality.HIGH,
                    onClick = { onSelectQuality(AudioQuality.HIGH) },
                    testTag = "quality_option_high"
                )

                QualityOptionCard(
                    title = stringResource(R.string.quality_medium_title),
                    badgeText = null,
                    subtitle = stringResource(R.string.quality_medium_desc),
                    sizeText = formatBytesArabicFriendly(AudioQuality.MEDIUM.estimateBytes(trimmedSeconds)),
                    selected = selectedQuality == AudioQuality.MEDIUM,
                    onClick = { onSelectQuality(AudioQuality.MEDIUM) },
                    testTag = "quality_option_medium"
                )

                QualityOptionCard(
                    title = stringResource(R.string.quality_standard_title),
                    badgeText = null,
                    subtitle = stringResource(R.string.quality_standard_desc),
                    sizeText = formatBytesArabicFriendly(AudioQuality.STANDARD.estimateBytes(trimmedSeconds)),
                    selected = selectedQuality == AudioQuality.STANDARD,
                    onClick = { onSelectQuality(AudioQuality.STANDARD) },
                    testTag = "quality_option_standard"
                )
            }
        }

        // Bottom CTA button + persistent credit footer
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
                    onClick = onConfirmSaveClick,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("confirm_save_audio_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.quality_saving_progress),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.quality_save_cta),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White
                        ) {
                            Text(
                                text = formatTimeMmSs(trimmedSeconds),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SkyPrimaryDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                DeveloperFooter()
            }
        }
    }
}

@Composable
private fun QualityOptionCard(
    title: String,
    badgeText: String?,
    subtitle: String,
    sizeText: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val containerColor = if (selected) Color(0xFFF0F8FF) else Color.White
    val borderStroke = if (selected) BorderStroke(1.8.dp, SkyPrimary) else BorderStroke(1.dp, SkyCardBorder)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = SkyPrimary,
                    unselectedColor = TextSecondary
                )
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = TextPrimary
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SkySoftPill
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyOnSoftContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Text(
                text = sizeText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) SkyPrimary else TextSecondary
            )
        }
    }
}
