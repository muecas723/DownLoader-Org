package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarPreset
import com.example.data.BROKEN_REPORT_WARNING_THRESHOLD
import com.example.data.CodePost
import com.example.data.CodePostValidator
import com.example.data.DeviceTarget
import com.example.data.PublicProfile
import com.example.data.VerifiedCreator
import com.example.ui.theme.CopySuccessContainer
import com.example.ui.theme.CopySuccessGreen
import com.example.ui.theme.DownloaderCodeTextStyle
import com.example.ui.theme.DownloaderOrange
import com.example.ui.theme.DownloaderOrangeBright
import com.example.ui.theme.DownloaderOrangeMuted
import com.example.ui.theme.HeartCrimson
import com.example.ui.theme.HeartCrimsonContainer
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VerifiedSky
import com.example.ui.theme.VerifiedSkyContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodePostCard(
    post: CodePost,
    authorProfile: PublicProfile?,
    authorVerification: VerifiedCreator?,
    hearted: Boolean,
    heartPending: Boolean,
    bookmarked: Boolean,
    bookmarkPending: Boolean,
    reported: Boolean,
    isAuthor: Boolean,
    isAdmin: Boolean,
    isUserBanned: Boolean,
    topRank: Int?,
    onAuthorClick: (authorId: String, fallbackName: String) -> Unit,
    onCopyCode: (CodePost) -> Unit,
    onToggleHeart: (CodePost) -> Unit,
    onToggleBookmark: (CodePost) -> Unit,
    onReportBroken: (CodePost) -> Unit,
    onShare: (CodePost) -> Unit,
    onEdit: (CodePost) -> Unit,
    onDelete: (CodePost) -> Unit,
    onAdminToggleVerify: (CodePost) -> Unit,
    onAdminTogglePin: (CodePost) -> Unit,
    onAdminClearReports: (CodePost) -> Unit,
    onAdminBanAuthor: (CodePost) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var recentlyCopied by remember { mutableStateOf(false) }
    val resolvedAuthorName = authorProfile?.displayName?.ifBlank { post.authorName } ?: post.authorName
    val hasTelegram = authorProfile?.telegramUrl?.let {
        it.isNotBlank() && CodePostValidator.isValidOptionalTelegramUrl(it)
    } == true

    LaunchedEffect(recentlyCopied) {
        if (recentlyCopied) {
            delay(1800L)
            recentlyCopied = false
        }
    }

    val isTopRanked = topRank != null && post.heartsCount > 0L
    val cardBorderColor = when {
        post.pinned -> DownloaderOrange.copy(alpha = 0.8f)
        isTopRanked && topRank == 1 -> DownloaderOrange.copy(alpha = 0.65f)
        isTopRanked -> DownloaderOrange.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outline
    }

    val heartScale by animateFloatAsState(
        targetValue = if (hearted) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "heart_scale",
    )

    val heartContainerColor by animateColorAsState(
        targetValue = if (hearted) HeartCrimsonContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "heart_container",
    )

    val heartContentColor by animateColorAsState(
        targetValue = if (hearted) HeartCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "heart_content",
    )

    val showWarningBadge = post.reportsCount >= BROKEN_REPORT_WARNING_THRESHOLD

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("code_post_card_${post.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (post.pinned || (isTopRanked && topRank == 1)) 1.5.dp else 1.dp,
            color = cardBorderColor,
        ),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header: Left column (Badges + App Name + Meta), Right top-aligned 48dp Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (post.pinned) {
                            StatusPill(
                                icon = Icons.Rounded.PushPin,
                                text = stringResource(R.string.label_pinned),
                                containerColor = DownloaderOrangeMuted,
                                contentColor = DownloaderOrangeBright,
                                borderColor = DownloaderOrange.copy(alpha = 0.55f),
                            )
                        }
                        if (post.verified) {
                            StatusPill(
                                icon = Icons.Rounded.Verified,
                                text = stringResource(R.string.label_verified),
                                containerColor = VerifiedSkyContainer,
                                contentColor = VerifiedSky,
                                borderColor = VerifiedSky.copy(alpha = 0.45f),
                            )
                        }
                        if (isTopRanked && !post.pinned) {
                            StatusPill(
                                icon = Icons.Rounded.Whatshot,
                                text = stringResource(R.string.label_top_rank, topRank),
                                containerColor = DownloaderOrangeMuted,
                                contentColor = DownloaderOrangeBright,
                                borderColor = DownloaderOrange.copy(alpha = 0.45f),
                            )
                        }
                        StatusPill(
                            icon = null,
                            text = stringResource(post.parsedCategory.labelRes),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            borderColor = MaterialTheme.colorScheme.outline,
                        )
                        if (post.parsedDeviceTarget != DeviceTarget.ALL) {
                            val deviceIcon = when (post.parsedDeviceTarget) {
                                DeviceTarget.TV -> Icons.Rounded.LiveTv
                                DeviceTarget.MOBILE -> Icons.Rounded.PhoneAndroid
                                DeviceTarget.ALL -> null
                            }
                            StatusPill(
                                icon = deviceIcon,
                                text = stringResource(post.parsedDeviceTarget.shortLabelRes),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                borderColor = MaterialTheme.colorScheme.outline,
                            )
                        }
                        if (showWarningBadge || (isAdmin && post.reportsCount > 0L)) {
                            StatusPill(
                                icon = Icons.Rounded.ReportProblem,
                                text = stringResource(R.string.label_reported_warning, post.reportsCount),
                                containerColor = WarningAmberContainer,
                                contentColor = WarningAmber,
                                borderColor = WarningAmber.copy(alpha = 0.55f),
                            )
                        }
                    }

                    Text(
                        text = post.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (post.appVersion.isNotBlank()) {
                            Text(
                                text = post.appVersion,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = formatSpanishRelativeTime(post.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (post.copiesCount > 0L) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.label_copies_count, post.copiesCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = DownloaderOrangeBright,
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("post_options_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                        if (!isAuthor && !isUserBanned) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(
                                            if (reported) R.string.action_already_reported
                                            else R.string.action_report_broken
                                        ),
                                        color = if (reported) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            WarningAmber
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = if (reported) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            WarningAmber
                                        },
                                    )
                                },
                                enabled = !reported,
                                onClick = {
                                    menuExpanded = false
                                    onReportBroken(post)
                                },
                            )
                        }

                        if ((isAuthor && !isUserBanned) || isAdmin) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = DownloaderOrange,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEdit(post)
                                },
                            )
                        }

                        if (isAdmin) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (post.verified) R.string.admin_action_unverify
                                            else R.string.admin_action_verify
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = VerifiedSky,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAdminToggleVerify(post)
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (post.pinned) R.string.admin_action_unpin
                                            else R.string.admin_action_pin
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = DownloaderOrangeBright,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAdminTogglePin(post)
                                },
                            )
                            if (post.reportsCount > 0L) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                R.string.admin_action_clear_reports,
                                                post.reportsCount,
                                            )
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Restore,
                                            contentDescription = null,
                                            tint = CopySuccessGreen,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onAdminClearReports(post)
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(
                                            if (authorVerification != null) R.string.admin_manage_creator_menu
                                            else R.string.admin_verify_creator_menu,
                                            resolvedAuthorName,
                                        ),
                                        color = VerifiedSky,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = authorVerification?.parsedBadgeType?.badgeColor() ?: VerifiedSky,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAuthorClick(post.authorId, resolvedAuthorName)
                                },
                            )
                            if (!isAuthor) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(
                                                R.string.admin_action_ban_user,
                                                resolvedAuthorName,
                                            ),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onAdminBanAuthor(post)
                                    },
                                )
                            }
                        }

                        if (isAuthor || isAdmin) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.action_delete),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete(post)
                                },
                            )
                        }
                    }
                }
            }

            if (post.notes.isNotBlank()) {
                Text(
                    text = post.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Iconic Downloader Terminal Code Well
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(ObsidianBackground)
                    .border(
                        width = 1.dp,
                        color = if (recentlyCopied) {
                            CopySuccessGreen.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        shape = MaterialTheme.shapes.medium,
                    )
                    .clickable {
                        recentlyCopied = true
                        onCopyCode(post)
                    }
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(58.dp)
                        .background(
                            if (recentlyCopied) CopySuccessGreen else DownloaderOrange
                        )
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_downloader_code),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (recentlyCopied) CopySuccessGreen else DownloaderOrangeBright,
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = post.downloaderCode,
                        style = DownloaderCodeTextStyle,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        recentlyCopied = true
                        onCopyCode(post)
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (recentlyCopied) CopySuccessContainer else DownloaderOrange,
                        contentColor = if (recentlyCopied) CopySuccessGreen else Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("copy_code_button_${post.id}"),
                ) {
                    Icon(
                        imageVector = if (recentlyCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(
                            if (recentlyCopied) R.string.action_copied else R.string.action_copy_code
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                    )
                }
            }

            // Footer: Author + Bookmark + Share + Interactive Heart Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAuthorClick(post.authorId, resolvedAuthorName) }
                        .minimumInteractiveComponentSize()
                        .padding(end = 6.dp)
                        .testTag("author_profile_button_${post.id}"),
                ) {
                    ProfileAvatar(
                        photoUrl = authorProfile?.photoUrl,
                        avatarPreset = authorProfile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD,
                        displayName = resolvedAuthorName,
                        size = 28.dp,
                        highlightBorder = authorVerification != null,
                    )
                    Text(
                        text = resolvedAuthorName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (authorVerification != null) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (authorVerification != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (authorVerification != null) {
                        VerifiedCreatorCheckmark(
                            badgeType = authorVerification.parsedBadgeType,
                            size = 16.dp,
                            modifier = Modifier.testTag("author_verified_badge_${post.id}"),
                        )
                    }
                    if (hasTelegram) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(VerifiedSkyContainer)
                                .border(1.dp, VerifiedSky.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.profile_telegram_badge),
                                tint = VerifiedSky,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = { if (!bookmarkPending) onToggleBookmark(post) },
                        enabled = !bookmarkPending,
                        modifier = Modifier.testTag("bookmark_post_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = if (bookmarked) {
                                Icons.Rounded.Bookmark
                            } else {
                                Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = stringResource(
                                if (bookmarked) R.string.action_unbookmark_cd else R.string.action_bookmark_cd
                            ),
                            tint = if (bookmarked) DownloaderOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    IconButton(
                        onClick = { onShare(post) },
                        modifier = Modifier.testTag("share_post_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.action_share_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    Surface(
                        onClick = { if (!heartPending && !isUserBanned) onToggleHeart(post) },
                        enabled = !heartPending && !isUserBanned,
                        shape = RoundedCornerShape(50),
                        color = heartContainerColor,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (hearted) {
                                HeartCrimson.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                        ),
                        modifier = Modifier.testTag("heart_post_button_${post.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (hearted) {
                                    Icons.Rounded.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (hearted) R.string.action_unheart_cd else R.string.action_heart_cd
                                ),
                                tint = heartContentColor,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(heartScale),
                            )
                            Text(
                                text = post.heartsCount.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (hearted) HeartCrimson else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    icon: ImageVector?,
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun formatSpanishRelativeTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Ahora mismo"
    val nowMs = System.currentTimeMillis()
    val diffMs = (nowMs - date.time).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L

    return when {
        minutes < 1L -> "Ahora mismo"
        minutes < 60L -> "Hace $minutes min"
        hours < 24L -> "Hace $hours h"
        days == 1L -> "Ayer"
        days < 7L -> "Hace $days días"
        else -> {
            val formatter = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es-ES"))
            formatter.format(Date(date.time))
        }
    }
}
