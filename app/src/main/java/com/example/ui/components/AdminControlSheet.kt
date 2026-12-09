package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppRemoteConfig
import com.example.data.BannedUser
import com.example.data.CodePostValidator
import com.example.data.PublicProfile
import com.example.data.VerifiedCreator
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DownloaderOrange
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VerifiedSky
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminControlSheet(
    currentConfig: AppRemoteConfig,
    bannedUsers: List<BannedUser>,
    verifiedCreators: List<VerifiedCreator>,
    publicProfiles: Map<String, PublicProfile>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSaveConfig: (
        maintenanceEnabled: Boolean,
        maintenanceMessage: String,
        minVersionCode: Long,
        forceUpdateMessage: String,
        updateDownloaderCode: String,
        updateUrl: String,
        bannerEnabled: Boolean,
        bannerMessage: String,
    ) -> Unit,
    onRevokeCreatorVerification: (String) -> Unit,
    onUnbanUser: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultMaintenance = stringResource(R.string.admin_kill_switch_msg_default)

    var maintenanceEnabled by remember(currentConfig) { mutableStateOf(currentConfig.maintenanceEnabled) }
    var maintenanceMessage by remember(currentConfig) {
        mutableStateOf(currentConfig.maintenanceMessage.ifBlank { defaultMaintenance })
    }
    var minVersionText by remember(currentConfig) {
        mutableStateOf(currentConfig.minVersionCode.coerceAtLeast(1L).toString())
    }
    var forceUpdateMessage by remember(currentConfig) { mutableStateOf(currentConfig.forceUpdateMessage) }
    var updateCode by remember(currentConfig) { mutableStateOf(currentConfig.updateDownloaderCode) }
    var updateUrl by remember(currentConfig) { mutableStateOf(currentConfig.updateUrl) }
    var bannerEnabled by remember(currentConfig) { mutableStateOf(currentConfig.bannerEnabled) }
    var bannerMessage by remember(currentConfig) { mutableStateOf(currentConfig.bannerMessage) }

    var minVersionError by remember { mutableStateOf<Int?>(null) }
    var codeError by remember { mutableStateOf<Int?>(null) }
    var urlError by remember { mutableStateOf<Int?>(null) }

    fun validateAndSave() {
        val parsedVersion = minVersionText.trim().toLongOrNull()
        val cleanCode = CodePostValidator.sanitizeCode(updateCode)
        val cleanUrl = updateUrl.trim()

        minVersionError = if (parsedVersion == null || parsedVersion !in 1L..CodePostValidator.MAX_VERSION_CODE) {
            R.string.admin_validation_min_version
        } else {
            null
        }
        codeError = if (!CodePostValidator.isValidOptionalCode(cleanCode)) {
            R.string.admin_validation_code
        } else {
            null
        }
        urlError = if (!CodePostValidator.isValidOptionalHttpsUrl(cleanUrl)) {
            R.string.admin_validation_url
        } else {
            null
        }

        if (minVersionError == null && codeError == null && urlError == null && parsedVersion != null) {
            onSaveConfig(
                maintenanceEnabled,
                maintenanceMessage,
                parsedVersion,
                forceUpdateMessage,
                cleanCode,
                cleanUrl,
                bannerEnabled,
                bannerMessage,
            )
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DownloaderOrange,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = ObsidianBackground,
        unfocusedContainerColor = ObsidianBackground,
        cursorColor = DownloaderOrange,
        focusedLabelColor = DownloaderOrange,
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
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DownloaderOrange),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.admin_panel_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBackground,
                border = BorderStroke(1.dp, DownloaderOrange.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = DownloaderOrange,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.admin_live_info_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 1. Kill Switch / Maintenance Mode
            AdminSectionCard(
                icon = Icons.Rounded.PowerSettingsNew,
                iconTint = if (maintenanceEnabled) DangerRed else DownloaderOrange,
                title = stringResource(R.string.admin_section_kill_switch),
                description = stringResource(R.string.admin_kill_switch_desc),
                trailing = {
                    Switch(
                        checked = maintenanceEnabled,
                        onCheckedChange = { maintenanceEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DangerRed,
                        ),
                        modifier = Modifier.testTag("admin_kill_switch_toggle"),
                    )
                },
            ) {
                OutlinedTextField(
                    value = maintenanceMessage,
                    onValueChange = { if (it.length <= CodePostValidator.MAX_MESSAGE_LENGTH) maintenanceMessage = it },
                    label = { Text(stringResource(R.string.admin_kill_switch_msg_label)) },
                    minLines = 2,
                    maxLines = 3,
                    colors = fieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_maintenance_message_input"),
                )
            }

            // 2. Force Update
            AdminSectionCard(
                icon = Icons.Rounded.SystemUpdate,
                iconTint = WarningAmber,
                title = stringResource(R.string.admin_section_force_update),
                description = stringResource(R.string.admin_force_update_desc, BuildConfig.VERSION_CODE),
            ) {
                OutlinedTextField(
                    value = minVersionText,
                    onValueChange = { updated ->
                        minVersionText = updated.filter { it.isDigit() }.take(6)
                        minVersionError = null
                    },
                    label = { Text(stringResource(R.string.admin_min_version_label)) },
                    isError = minVersionError != null,
                    supportingText = minVersionError?.let { err -> { Text(stringResource(err)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_min_version_input"),
                )

                OutlinedTextField(
                    value = forceUpdateMessage,
                    onValueChange = { if (it.length <= CodePostValidator.MAX_MESSAGE_LENGTH) forceUpdateMessage = it },
                    label = { Text(stringResource(R.string.admin_update_msg_label)) },
                    minLines = 2,
                    maxLines = 3,
                    colors = fieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = updateCode,
                    onValueChange = { updated ->
                        updateCode = updated.filterNot { it.isWhitespace() }.take(CodePostValidator.MAX_CODE_LENGTH)
                        codeError = null
                    },
                    label = { Text(stringResource(R.string.admin_update_code_label)) },
                    isError = codeError != null,
                    supportingText = codeError?.let { err -> { Text(stringResource(err)) } },
                    singleLine = true,
                    colors = fieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = updateUrl,
                    onValueChange = { updated ->
                        updateUrl = updated.take(CodePostValidator.MAX_MESSAGE_LENGTH)
                        urlError = null
                    },
                    label = { Text(stringResource(R.string.admin_update_url_label)) },
                    placeholder = { Text("https://...") },
                    isError = urlError != null,
                    supportingText = urlError?.let { err -> { Text(stringResource(err)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = stringResource(R.string.admin_update_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 3. Live Announcement Banner
            AdminSectionCard(
                icon = Icons.Rounded.Campaign,
                iconTint = DownloaderOrange,
                title = stringResource(R.string.admin_section_banner),
                description = stringResource(R.string.admin_banner_desc),
                trailing = {
                    Switch(
                        checked = bannerEnabled,
                        onCheckedChange = { bannerEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DownloaderOrange,
                        ),
                        modifier = Modifier.testTag("admin_banner_toggle"),
                    )
                },
            ) {
                OutlinedTextField(
                    value = bannerMessage,
                    onValueChange = { if (it.length <= CodePostValidator.MAX_BANNER_LENGTH) bannerMessage = it },
                    label = { Text(stringResource(R.string.admin_banner_msg_label)) },
                    minLines = 2,
                    maxLines = 3,
                    colors = fieldColors,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_banner_message_input"),
                )
            }

            // Save Button
            Button(
                onClick = { validateAndSave() },
                enabled = !isSubmitting,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DownloaderOrange,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("admin_save_config_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.admin_save_config),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // 4. Verified Creators & Modders Registry
            AdminSectionCard(
                icon = Icons.Rounded.Verified,
                iconTint = VerifiedSky,
                title = stringResource(R.string.admin_section_verified_creators, verifiedCreators.size),
                description = "",
            ) {
                if (verifiedCreators.isEmpty()) {
                    Text(
                        text = stringResource(R.string.admin_no_verified_creators),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        verifiedCreators.forEach { creator ->
                            val uid = creator.userId.ifBlank { creator.id }
                            val latestName = publicProfiles[uid]?.displayName?.ifBlank { creator.displayName }
                                ?: creator.displayName
                            val badgeType = creator.parsedBadgeType
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(ObsidianBackground)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = latestName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        VerifiedCreatorCheckmark(
                                            badgeType = badgeType,
                                            size = 16.dp,
                                        )
                                    }
                                    Text(
                                        text = stringResource(badgeType.labelRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = badgeType.badgeColor(),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onRevokeCreatorVerification(uid) },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.testTag("revoke_creator_$uid"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.admin_revoke_creator_action),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Banned Users Management
            AdminSectionCard(
                icon = Icons.Rounded.Block,
                iconTint = DangerRed,
                title = stringResource(R.string.admin_section_banned, bannedUsers.size),
                description = "",
            ) {
                if (bannedUsers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.admin_no_banned_users),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        bannedUsers.forEach { banned ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(ObsidianBackground)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = banned.userName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = banned.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onUnbanUser(banned.userId) },
                                    border = BorderStroke(1.dp, DownloaderOrange),
                                    modifier = Modifier.testTag("unban_user_${banned.userId}"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.admin_unban_action),
                                        color = DownloaderOrange,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSectionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (description.isNotBlank()) {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (trailing != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    trailing()
                }
            }
            content()
        }
    }
}
