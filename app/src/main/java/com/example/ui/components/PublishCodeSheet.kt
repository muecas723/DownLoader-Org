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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCategory
import com.example.data.CodePost
import com.example.data.CodePostValidator
import com.example.data.DeviceTarget
import com.example.ui.theme.DownloaderOrange
import com.example.ui.theme.DownloaderOrangeBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishCodeSheet(
    editingPost: CodePost?,
    existingPosts: List<CodePost>,
    isSubmitting: Boolean,
    onViewDuplicate: (CodePost) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        appName: String,
        downloaderCode: String,
        category: AppCategory,
        appVersion: String,
        deviceTarget: DeviceTarget,
        notes: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current

    var appName by remember(editingPost) { mutableStateOf(editingPost?.appName.orEmpty()) }
    var downloaderCode by remember(editingPost) { mutableStateOf(editingPost?.downloaderCode.orEmpty()) }
    var selectedCategory by remember(editingPost) {
        mutableStateOf(editingPost?.parsedCategory ?: AppCategory.OTHER)
    }
    var selectedDeviceTarget by remember(editingPost) {
        mutableStateOf(editingPost?.parsedDeviceTarget ?: DeviceTarget.ALL)
    }
    var appVersion by remember(editingPost) { mutableStateOf(editingPost?.appVersion.orEmpty()) }
    var notes by remember(editingPost) { mutableStateOf(editingPost?.notes.orEmpty()) }
    var appNameErrorRes by remember { mutableStateOf<Int?>(null) }
    var codeErrorRes by remember { mutableStateOf<Int?>(null) }

    val duplicatePost = remember(downloaderCode, existingPosts, editingPost) {
        val clean = CodePostValidator.sanitizeCode(downloaderCode)
        if (clean.length < 3) {
            null
        } else {
            existingPosts.firstOrNull { post ->
                post.id != editingPost?.id &&
                    post.downloaderCode.equals(clean, ignoreCase = true)
            }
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

    fun validateAndSubmit() {
        val cleanName = CodePostValidator.sanitizeAppName(appName)
        val cleanCode = CodePostValidator.sanitizeCode(downloaderCode)
        val cleanVersion = CodePostValidator.sanitizeAppVersion(appVersion)
        val cleanNotes = CodePostValidator.sanitizeNotes(notes)

        val nameErr = when {
            cleanName.isEmpty() -> R.string.validation_app_name_required
            cleanName.length > CodePostValidator.MAX_APP_NAME_LENGTH -> R.string.validation_app_name_too_long
            else -> null
        }
        val codeErr = when {
            cleanCode.isEmpty() -> R.string.validation_code_required
            cleanCode.length > CodePostValidator.MAX_CODE_LENGTH -> R.string.validation_code_too_long
            !CodePostValidator.CODE_REGEX.matches(cleanCode) -> R.string.validation_code_invalid
            else -> null
        }

        appNameErrorRes = nameErr
        codeErrorRes = codeErr

        if (nameErr == null && codeErr == null) {
            onSubmit(
                cleanName,
                cleanCode,
                selectedCategory,
                cleanVersion,
                selectedDeviceTarget,
                cleanNotes,
            )
        }
    }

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
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DownloaderOrange),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(
                            if (editingPost == null) R.string.sheet_publish_title
                            else R.string.sheet_edit_title
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.sheet_publish_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = appName,
                onValueChange = { updated ->
                    if (updated.length <= CodePostValidator.MAX_APP_NAME_LENGTH) {
                        appName = updated
                        appNameErrorRes = null
                    }
                },
                label = { Text(stringResource(R.string.field_app_name_label)) },
                placeholder = { Text(stringResource(R.string.field_app_name_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = DownloaderOrange,
                    )
                },
                isError = appNameErrorRes != null,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = appNameErrorRes?.let { stringResource(it) }.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = "${appName.length}/${CodePostValidator.MAX_APP_NAME_LENGTH}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_name_input"),
            )

            OutlinedTextField(
                value = downloaderCode,
                onValueChange = { updated ->
                    val stripped = updated.filterNot { it.isWhitespace() }
                    if (stripped.length <= CodePostValidator.MAX_CODE_LENGTH) {
                        downloaderCode = stripped
                        codeErrorRes = null
                    }
                },
                label = { Text(stringResource(R.string.field_code_label)) },
                placeholder = { Text(stringResource(R.string.field_code_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Tag,
                        contentDescription = null,
                        tint = DownloaderOrange,
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
                isError = codeErrorRes != null,
                supportingText = {
                    val errorId = codeErrorRes
                    Text(
                        text = if (errorId != null) {
                            stringResource(errorId)
                        } else {
                            stringResource(R.string.field_code_helper)
                        },
                        color = if (errorId != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("downloader_code_input"),
            )

            if (duplicatePost != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = WarningAmberContainer,
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("duplicate_code_warning_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReportProblem,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.duplicate_code_warning_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber,
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.duplicate_code_warning_body,
                                duplicatePost.appName,
                                duplicatePost.authorName,
                                duplicatePost.downloaderCode,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedButton(
                            onClick = { onViewDuplicate(duplicatePost) },
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = WarningAmber,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("duplicate_view_existing_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.duplicate_code_view_existing),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Category picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.field_category_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        Surface(
                            onClick = { if (!isSubmitting) selectedCategory = category },
                            shape = RoundedCornerShape(50),
                            color = if (selected) DownloaderOrange else ObsidianBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) DownloaderOrange else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("publish_category_${category.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(category.labelRes),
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

            // Device target selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.field_device_target_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DeviceTarget.entries.forEach { target ->
                        val selected = selectedDeviceTarget == target
                        val targetIcon = when (target) {
                            DeviceTarget.ALL -> Icons.Rounded.Devices
                            DeviceTarget.TV -> Icons.Rounded.LiveTv
                            DeviceTarget.MOBILE -> Icons.Rounded.PhoneAndroid
                        }
                        Surface(
                            onClick = { if (!isSubmitting) selectedDeviceTarget = target },
                            shape = RoundedCornerShape(50),
                            color = if (selected) DownloaderOrange else ObsidianBackground,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) DownloaderOrange else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("publish_device_${target.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = targetIcon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else DownloaderOrangeBright,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = stringResource(target.labelRes),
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

            // Optional App Version
            OutlinedTextField(
                value = appVersion,
                onValueChange = { updated ->
                    if (updated.length <= CodePostValidator.MAX_APP_VERSION_LENGTH) {
                        appVersion = updated
                    }
                },
                label = { Text(stringResource(R.string.field_app_version_label)) },
                placeholder = { Text(stringResource(R.string.field_app_version_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = DownloaderOrange,
                    )
                },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_version_input"),
            )

            // Optional Short Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { updated ->
                    if (updated.length <= CodePostValidator.MAX_NOTES_LENGTH) {
                        notes = updated
                    }
                },
                label = { Text(stringResource(R.string.field_notes_label)) },
                placeholder = { Text(stringResource(R.string.field_notes_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Notes,
                        contentDescription = null,
                        tint = DownloaderOrange,
                    )
                },
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = "${notes.length}/${CodePostValidator.MAX_NOTES_LENGTH}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                minLines = 1,
                maxLines = 2,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { validateAndSubmit() }
                ),
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_notes_input"),
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianBackground,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = DownloaderOrange,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.publish_code_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = { validateAndSubmit() },
                enabled = !isSubmitting,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DownloaderOrange,
                    contentColor = Color.White,
                    disabledContainerColor = DownloaderOrange.copy(alpha = 0.5f),
                    disabledContentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_code_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            when {
                                editingPost != null -> R.string.btn_save_changes
                                duplicatePost != null -> R.string.btn_publish_anyway
                                else -> R.string.btn_publish_go
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
