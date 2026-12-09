package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AvatarPreset
import com.example.data.CodePostValidator
import com.example.data.CreatorBadgeType
import com.example.data.PublicProfile
import com.example.data.VerifiedCreator
import com.example.ui.theme.DownloaderOrange
import com.example.ui.theme.DownloaderOrangeBright
import com.example.ui.theme.DownloaderOrangeDeep
import com.example.ui.theme.DownloaderOrangeMuted
import com.example.ui.theme.HeartCrimson
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VerifiedSky
import com.example.ui.theme.VerifiedSkyContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

fun CreatorBadgeType.badgeColor(): Color = when (this) {
    CreatorBadgeType.CREATOR -> VerifiedSky
    CreatorBadgeType.MODDER -> WarningAmber
    CreatorBadgeType.OFFICIAL -> DownloaderOrange
}

fun CreatorBadgeType.badgeContainerColor(): Color = when (this) {
    CreatorBadgeType.CREATOR -> VerifiedSkyContainer
    CreatorBadgeType.MODDER -> WarningAmberContainer
    CreatorBadgeType.OFFICIAL -> DownloaderOrangeMuted
}

@Composable
fun VerifiedCreatorCheckmark(
    badgeType: CreatorBadgeType,
    size: Dp = 17.dp,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(badgeType.labelRes)
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = stringResource(R.string.creator_verified_cd, label),
        tint = badgeType.badgeColor(),
        modifier = modifier.size(size),
    )
}

fun AvatarPreset.iconVector(): ImageVector = when (this) {
    AvatarPreset.DOWNLOAD -> Icons.Rounded.Download
    AvatarPreset.BOLT -> Icons.Rounded.Bolt
    AvatarPreset.TV -> Icons.Rounded.LiveTv
    AvatarPreset.ROCKET -> Icons.Rounded.RocketLaunch
    AvatarPreset.GAMEPAD -> Icons.Rounded.SportsEsports
    AvatarPreset.FIRE -> Icons.Rounded.LocalFireDepartment
    AvatarPreset.STAR -> Icons.Rounded.AutoAwesome
    AvatarPreset.SHIELD -> Icons.Rounded.Shield
}

@Composable
fun ProfileAvatar(
    photoUrl: String?,
    avatarPreset: AvatarPreset,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
) {
    val cleanUrl = photoUrl?.trim().orEmpty()
    val hasValidPhoto = cleanUrl.startsWith("https://") &&
        cleanUrl.length <= CodePostValidator.MAX_PHOTO_URL_LENGTH
    val borderColor = if (highlightBorder) {
        DownloaderOrange
    } else {
        MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(DownloaderOrangeMuted, ObsidianBackground)
                )
            )
            .border(
                width = if (highlightBorder) 2.dp else 1.dp,
                color = borderColor,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (hasValidPhoto) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(cleanUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.profile_avatar_cd, displayName),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    AvatarPresetIcon(avatarPreset = avatarPreset, size = size)
                },
                error = {
                    AvatarPresetIcon(avatarPreset = avatarPreset, size = size)
                },
            )
        } else {
            AvatarPresetIcon(avatarPreset = avatarPreset, size = size)
        }
    }
}

@Composable
private fun AvatarPresetIcon(
    avatarPreset: AvatarPreset,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        DownloaderOrangeBright.copy(alpha = 0.25f),
                        DownloaderOrangeDeep.copy(alpha = 0.35f),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = avatarPreset.iconVector(),
            contentDescription = null,
            tint = DownloaderOrangeBright,
            modifier = Modifier.size(size * 0.54f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileSheet(
    currentProfile: PublicProfile?,
    currentVerification: VerifiedCreator?,
    fallbackDisplayName: String,
    googlePhotoUrl: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, photoUrl: String, avatarPreset: AvatarPreset, telegramUrl: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var displayName by remember(currentProfile, fallbackDisplayName) {
        mutableStateOf(
            currentProfile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
        )
    }
    var photoUrl by remember(currentProfile, googlePhotoUrl) {
        mutableStateOf(
            currentProfile?.photoUrl ?: googlePhotoUrl.orEmpty()
        )
    }
    var selectedAvatar by remember(currentProfile) {
        mutableStateOf(currentProfile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD)
    }
    var telegramUrl by remember(currentProfile) {
        mutableStateOf(currentProfile?.telegramUrl.orEmpty())
    }

    var nameErrorRes by remember { mutableStateOf<Int?>(null) }
    var photoErrorRes by remember { mutableStateOf<Int?>(null) }
    var telegramErrorRes by remember { mutableStateOf<Int?>(null) }

    val normalizedTelegramPreview = remember(telegramUrl) {
        CodePostValidator.normalizeTelegramUrl(telegramUrl)
    }
    val hasValidTelegramPreview = normalizedTelegramPreview.isNotBlank() &&
        CodePostValidator.isValidOptionalTelegramUrl(normalizedTelegramPreview)

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DownloaderOrange,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = ObsidianBackground,
        unfocusedContainerColor = ObsidianBackground,
        cursorColor = DownloaderOrange,
    )

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.profile_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.profile_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Live Profile Preview Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ObsidianBackground,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ProfileAvatar(
                        photoUrl = photoUrl,
                        avatarPreset = selectedAvatar,
                        displayName = displayName.ifBlank { fallbackDisplayName },
                        size = 64.dp,
                        highlightBorder = true,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = displayName.trim().ifBlank { fallbackDisplayName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (currentVerification != null) {
                                VerifiedCreatorCheckmark(
                                    badgeType = currentVerification.parsedBadgeType,
                                    size = 18.dp,
                                )
                            }
                        }
                        if (hasValidTelegramPreview) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = VerifiedSky,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = normalizedTelegramPreview.removePrefix("https://"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VerifiedSky,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.profile_avatar_section_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Public Display Name
            OutlinedTextField(
                value = displayName,
                onValueChange = { input ->
                    if (input.length <= CodePostValidator.MAX_AUTHOR_NAME_LENGTH) {
                        displayName = input
                        nameErrorRes = null
                    }
                },
                label = { Text(stringResource(R.string.profile_display_name_label)) },
                placeholder = { Text(stringResource(R.string.profile_display_name_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = DownloaderOrange,
                    )
                },
                isError = nameErrorRes != null,
                supportingText = {
                    val err = nameErrorRes
                    if (err != null) {
                        Text(stringResource(err), color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("${displayName.length}/${CodePostValidator.MAX_AUTHOR_NAME_LENGTH}")
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                colors = textFieldColors,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_display_name_input"),
            )

            // Photo URL + Quick Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { input ->
                        if (input.length <= CodePostValidator.MAX_PHOTO_URL_LENGTH) {
                            photoUrl = input
                            photoErrorRes = null
                        }
                    },
                    label = { Text(stringResource(R.string.profile_photo_url_label)) },
                    placeholder = { Text(stringResource(R.string.profile_photo_url_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = DownloaderOrange,
                        )
                    },
                    isError = photoErrorRes != null,
                    supportingText = photoErrorRes?.let { err ->
                        { Text(stringResource(err), color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                    colors = textFieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_photo_url_input"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val safeGooglePhoto = googlePhotoUrl?.takeIf { it.startsWith("https://") }
                    if (safeGooglePhoto != null) {
                        OutlinedButton(
                            onClick = {
                                photoUrl = safeGooglePhoto
                                photoErrorRes = null
                            },
                            border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = DownloaderOrangeBright,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("profile_use_google_photo_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.profile_photo_use_google),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    if (photoUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                photoUrl = ""
                                photoErrorRes = null
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("profile_clear_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.profile_photo_clear),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            // Preset Avatars Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.profile_avatar_section_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AvatarPreset.entries.forEach { preset ->
                        val selected = selectedAvatar == preset
                        Surface(
                            onClick = { selectedAvatar = preset },
                            shape = RoundedCornerShape(50),
                            color = if (selected) DownloaderOrange else ObsidianBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) DownloaderOrange else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("profile_avatar_chip_${preset.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = preset.iconVector(),
                                    contentDescription = null,
                                    tint = if (selected) Color.White else DownloaderOrangeBright,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Telegram Channel URL
            OutlinedTextField(
                value = telegramUrl,
                onValueChange = { input ->
                    if (input.length <= CodePostValidator.MAX_TELEGRAM_URL_LENGTH) {
                        telegramUrl = input
                        telegramErrorRes = null
                    }
                },
                label = { Text(stringResource(R.string.profile_telegram_label)) },
                placeholder = { Text(stringResource(R.string.profile_telegram_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = VerifiedSky,
                    )
                },
                isError = telegramErrorRes != null,
                supportingText = {
                    val err = telegramErrorRes
                    if (err != null) {
                        Text(stringResource(err), color = MaterialTheme.colorScheme.error)
                    } else {
                        Text(stringResource(R.string.profile_telegram_helper))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                colors = textFieldColors,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_telegram_input"),
            )

            Button(
                onClick = {
                    val cleanName = displayName.trim()
                    val cleanPhoto = photoUrl.trim()
                    val cleanTelegram = CodePostValidator.normalizeTelegramUrl(telegramUrl)

                    val nameErr = when {
                        cleanName.isEmpty() -> R.string.profile_validation_name_required
                        cleanName.length > CodePostValidator.MAX_AUTHOR_NAME_LENGTH ->
                            R.string.profile_validation_name_too_long
                        else -> null
                    }
                    val photoErr = if (!CodePostValidator.isValidOptionalPhotoUrl(cleanPhoto)) {
                        R.string.profile_validation_photo_invalid
                    } else {
                        null
                    }
                    val telegramErr = if (!CodePostValidator.isValidOptionalTelegramUrl(cleanTelegram)) {
                        R.string.profile_validation_telegram_invalid
                    } else {
                        null
                    }

                    nameErrorRes = nameErr
                    photoErrorRes = photoErr
                    telegramErrorRes = telegramErr

                    if (nameErr == null && photoErr == null && telegramErr == null) {
                        onSave(cleanName, cleanPhoto, selectedAvatar, cleanTelegram)
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DownloaderOrange,
                    contentColor = Color.White,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_profile_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.profile_save_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicProfileDialog(
    profile: PublicProfile?,
    verification: VerifiedCreator?,
    fallbackName: String,
    postsCount: Int,
    totalHearts: Long,
    isOwnProfile: Boolean,
    isAdmin: Boolean,
    onViewAuthorPosts: () -> Unit,
    onOpenTelegram: (String) -> Unit,
    onEditOwnProfile: () -> Unit,
    onAdminVerifyCreator: (CreatorBadgeType) -> Unit,
    onAdminRevokeCreator: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resolvedName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val telegramUrl = profile?.telegramUrl?.trim().orEmpty()
    val hasValidTelegram = telegramUrl.isNotBlank() &&
        CodePostValidator.isValidOptionalTelegramUrl(telegramUrl)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileAvatar(
                    photoUrl = profile?.photoUrl,
                    avatarPreset = profile?.parsedAvatarPreset ?: AvatarPreset.DOWNLOAD,
                    displayName = resolvedName,
                    size = 76.dp,
                    highlightBorder = true,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = resolvedName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (verification != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        VerifiedCreatorCheckmark(
                            badgeType = verification.parsedBadgeType,
                            size = 22.dp,
                            modifier = Modifier.testTag("profile_dialog_verified_checkmark"),
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (verification != null) {
                    val badgeType = verification.parsedBadgeType
                    val badgeColor = badgeType.badgeColor()
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = badgeType.badgeContainerColor(),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_verified_authenticity_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            VerifiedCreatorCheckmark(
                                badgeType = badgeType,
                                size = 22.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(badgeType.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                )
                                Text(
                                    text = stringResource(R.string.creator_verified_anti_clone_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DownloaderOrangeMuted,
                        border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = DownloaderOrangeBright,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (postsCount == 1) {
                                    stringResource(R.string.profile_dialog_stats_codes_one)
                                } else {
                                    stringResource(R.string.profile_dialog_stats_codes, postsCount)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = DownloaderOrangeBright,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = HeartCrimson,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (totalHearts == 1L) {
                                    stringResource(R.string.profile_dialog_stats_hearts_one)
                                } else {
                                    stringResource(R.string.profile_dialog_stats_hearts, totalHearts)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                            )
                        }
                    }
                }

                if (postsCount > 0) {
                    OutlinedButton(
                        onClick = onViewAuthorPosts,
                        border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DownloaderOrangeBright,
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_view_author_posts_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (postsCount == 1) {
                                stringResource(R.string.profile_dialog_view_posts_one)
                            } else {
                                stringResource(R.string.profile_dialog_view_posts, postsCount)
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (hasValidTelegram) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = VerifiedSkyContainer,
                        border = BorderStroke(1.dp, VerifiedSky.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = telegramUrl.removePrefix("https://"),
                                style = MaterialTheme.typography.bodySmall,
                                color = VerifiedSky,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Button(
                                onClick = { onOpenTelegram(telegramUrl) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VerifiedSky,
                                    contentColor = ObsidianBackground,
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_telegram_channel_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.profile_dialog_open_telegram),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.profile_dialog_no_telegram),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                if (isAdmin) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.admin_verify_creator_section),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = DownloaderOrangeBright,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CreatorBadgeType.entries.forEach { type ->
                                val selected = verification?.parsedBadgeType == type
                                val color = type.badgeColor()
                                Surface(
                                    onClick = { onAdminVerifyCreator(type) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) type.badgeContainerColor() else ObsidianBackground,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) color else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("admin_verify_badge_${type.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = stringResource(type.shortLabelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                            softWrap = false,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        if (verification != null) {
                            OutlinedButton(
                                onClick = onAdminRevokeCreator,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_revoke_creator_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_revoke_creator_action),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isOwnProfile) {
                Button(
                    onClick = onEditOwnProfile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DownloaderOrange,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("dialog_edit_own_profile_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.profile_dialog_edit_own))
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_public_profile_button"),
                ) {
                    Text(stringResource(R.string.profile_dialog_close), color = DownloaderOrangeBright)
                }
            }
        },
        dismissButton = if (isOwnProfile) {
            {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.profile_dialog_close),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            null
        },
    )
}
