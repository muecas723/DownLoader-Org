package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarPreset
import com.example.data.CodePost
import com.example.data.CodePostValidator
import com.example.data.CreatorBadgeType
import com.example.data.PublicProfile
import com.example.data.VerifiedCreator
import com.example.ui.theme.DownloaderOrange
import com.example.ui.theme.DownloaderOrangeBright
import com.example.ui.theme.HeartCrimson
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VerifiedSky
import com.example.ui.theme.VerifiedSkyContainer

private data class VerifiedCreatorEntry(
    val creator: VerifiedCreator,
    val profile: PublicProfile?,
    val displayName: String,
    val postsCount: Int,
    val totalHearts: Long,
    val telegramUrl: String?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifiedCreatorsSheet(
    verifiedCreators: List<VerifiedCreator>,
    publicProfiles: Map<String, PublicProfile>,
    allPosts: List<CodePost>,
    onViewAuthorPosts: (authorId: String, authorName: String) -> Unit,
    onOpenTelegram: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by remember { mutableStateOf<CreatorBadgeType?>(null) }

    val entries = remember(verifiedCreators, publicProfiles, allPosts) {
        val countsByAuthor = HashMap<String, Int>()
        val heartsByAuthor = HashMap<String, Long>()
        for (post in allPosts) {
            countsByAuthor[post.authorId] = (countsByAuthor[post.authorId] ?: 0) + 1
            heartsByAuthor[post.authorId] = (heartsByAuthor[post.authorId] ?: 0L) + post.heartsCount
        }
        verifiedCreators.map { creator ->
            val profile = publicProfiles[creator.userId]
            val resolvedName = profile?.displayName?.ifBlank { creator.displayName } ?: creator.displayName
            val rawTelegram = profile?.telegramUrl?.trim().orEmpty()
            val validTelegram = rawTelegram.takeIf {
                it.isNotBlank() && CodePostValidator.isValidOptionalTelegramUrl(it)
            }
            VerifiedCreatorEntry(
                creator = creator,
                profile = profile,
                displayName = resolvedName,
                postsCount = countsByAuthor[creator.userId] ?: 0,
                totalHearts = heartsByAuthor[creator.userId] ?: 0L,
                telegramUrl = validTelegram,
            )
        }.sortedWith(
            compareByDescending<VerifiedCreatorEntry> { it.totalHearts }
                .thenByDescending { it.postsCount }
                .thenBy { it.displayName.lowercase() }
        )
    }

    val filteredEntries = remember(entries, selectedFilter) {
        if (selectedFilter == null) {
            entries
        } else {
            entries.filter { it.creator.parsedBadgeType == selectedFilter }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 42.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(DownloaderOrange.copy(alpha = 0.7f))
            )
        },
        modifier = Modifier.testTag("verified_creators_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VerifiedSkyContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = VerifiedSky,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.creators_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.creators_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Badge type filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CreatorFilterPill(
                    selected = selectedFilter == null,
                    label = stringResource(R.string.creators_filter_all),
                    accentColor = DownloaderOrange,
                    accentContainer = DownloaderOrange,
                    filledOnSelected = true,
                    testTag = "creators_filter_all",
                    onClick = { selectedFilter = null },
                )
                CreatorBadgeType.entries.forEach { badgeType ->
                    CreatorFilterPill(
                        selected = selectedFilter == badgeType,
                        label = stringResource(badgeType.shortLabelRes),
                        accentColor = badgeType.badgeColor(),
                        accentContainer = badgeType.badgeContainerColor(),
                        filledOnSelected = false,
                        testTag = "creators_filter_${badgeType.name.lowercase()}",
                        onClick = { selectedFilter = badgeType },
                    )
                }
            }

            if (filteredEntries.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianBackground,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = VerifiedSky.copy(alpha = 0.7f),
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = stringResource(R.string.creators_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.creators_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                ) {
                    items(
                        items = filteredEntries,
                        key = { it.creator.userId },
                    ) { entry ->
                        VerifiedCreatorRowCard(
                            entry = entry,
                            onViewCodes = {
                                onViewAuthorPosts(entry.creator.userId, entry.displayName)
                            },
                            onOpenTelegram = { url -> onOpenTelegram(url) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorFilterPill(
    selected: Boolean,
    label: String,
    accentColor: Color,
    accentContainer: Color,
    filledOnSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val container = when {
        selected && filledOnSelected -> accentColor
        selected -> accentContainer
        else -> ObsidianBackground
    }
    val textColor = when {
        selected && filledOnSelected -> Color.White
        selected -> accentColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = container,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun VerifiedCreatorRowCard(
    entry: VerifiedCreatorEntry,
    onViewCodes: () -> Unit,
    onOpenTelegram: (String) -> Unit,
) {
    val badgeType = entry.creator.parsedBadgeType
    val badgeColor = badgeType.badgeColor()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianBackground,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verified_creator_card_${entry.creator.userId}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProfileAvatar(
                    photoUrl = entry.profile?.photoUrl,
                    avatarPreset = entry.profile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD,
                    displayName = entry.displayName,
                    size = 46.dp,
                    highlightBorder = true,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        VerifiedCreatorCheckmark(
                            badgeType = badgeType,
                            size = 18.dp,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeType.badgeContainerColor(),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = stringResource(badgeType.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = DownloaderOrangeBright,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = entry.postsCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = HeartCrimson,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = entry.totalHearts.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onViewCodes,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DownloaderOrange,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("creator_view_codes_${entry.creator.userId}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.creators_action_view_codes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                if (entry.telegramUrl != null) {
                    OutlinedButton(
                        onClick = { onOpenTelegram(entry.telegramUrl) },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, VerifiedSky.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = VerifiedSky,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("creator_open_telegram_${entry.creator.userId}"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.creators_action_telegram),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
