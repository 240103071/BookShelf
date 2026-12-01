package kz.mitu.bookshelf.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kz.mitu.bookshelf.R
import kz.mitu.bookshelf.data.model.SortOption
import kz.mitu.bookshelf.reminder.rememberNotificationPermissionRequest
import kz.mitu.bookshelf.ui.components.BookShelfTopBar
import kz.mitu.bookshelf.ui.theme.BookShelfTheme

private const val BACKUP_FILE_NAME = "bookshelf-backup.json"
private val BACKUP_MIME_TYPES = arrayOf("application/json", "text/*", "application/octet-stream")

private enum class ThemeChoice(@StringRes val labelRes: Int, val darkTheme: Boolean?) {
    SYSTEM(R.string.theme_system, null),
    LIGHT(R.string.theme_light, false),
    DARK(R.string.theme_dark, true)
}

@Composable
fun SettingsScreen(
    darkTheme: Boolean?,
    sortOption: SortOption,
    bookCount: Int,
    reminderEnabled: Boolean,
    isBackupWorking: Boolean,
    backupMessage: BackupMessage?,
    onDarkThemeChange: (Boolean?) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onExportLibrary: (String) -> Unit,
    onImportLibrary: (String) -> Unit,
    onBackupMessageShown: () -> Unit,
    onResetClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val permissionDeniedText = stringResource(R.string.reminder_permission_denied)
    val requestNotificationPermission = rememberNotificationPermissionRequest { granted ->
        if (granted) {
            onReminderEnabledChange(true)
        } else {
            scope.launch { snackbarHostState.showSnackbar(permissionDeniedText) }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportLibrary(uri.toString())
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLibrary(uri.toString())
    }

    val messageText = if (backupMessage != null) backupMessageText(backupMessage) else null
    LaunchedEffect(backupMessage) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onBackupMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            BookShelfTopBar(
                title = stringResource(R.string.settings),
                onBackClick = onBackClick
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            SectionTitle(text = stringResource(R.string.settings_theme))
            Column(modifier = Modifier.selectableGroup()) {
                ThemeChoice.entries.forEach { choice ->
                    RadioRow(
                        label = stringResource(choice.labelRes),
                        selected = darkTheme == choice.darkTheme,
                        onClick = { onDarkThemeChange(choice.darkTheme) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionTitle(text = stringResource(R.string.settings_default_sort))
            Column(modifier = Modifier.selectableGroup()) {
                SortOption.entries.forEach { option ->
                    RadioRow(
                        label = stringResource(option.labelRes),
                        selected = sortOption == option,
                        onClick = { onSortOptionChange(option) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionTitle(text = stringResource(R.string.settings_reminders))
            SwitchRow(
                title = stringResource(R.string.settings_reminder_daily),
                subtitle = stringResource(R.string.settings_reminder_hint),
                checked = reminderEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) requestNotificationPermission() else onReminderEnabledChange(false)
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionTitle(text = stringResource(R.string.settings_library))
            Text(
                text = stringResource(R.string.settings_book_count, bookCount),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            Text(
                text = stringResource(R.string.backup_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { exportLauncher.launch(BACKUP_FILE_NAME) },
                    enabled = !isBackupWorking,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.export_library))
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(BACKUP_MIME_TYPES) },
                    enabled = !isBackupWorking,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.import_library))
                }
            }
            if (isBackupWorking) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            OutlinedButton(
                onClick = onResetClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(text = stringResource(R.string.settings_reset))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Composable
private fun backupMessageText(message: BackupMessage): String = when (message) {
    is BackupMessage.Exported ->
        pluralStringResource(R.plurals.backup_exported, message.count, message.count)
    is BackupMessage.Imported -> if (message.skipped == 0) {
        pluralStringResource(R.plurals.backup_imported, message.added, message.added)
    } else {
        stringResource(R.string.backup_imported_skipped, message.added, message.skipped)
    }
    BackupMessage.ExportFailed -> stringResource(R.string.backup_export_failed)
    BackupMessage.ImportFailed -> stringResource(R.string.backup_import_failed)
    BackupMessage.InvalidFile -> stringResource(R.string.backup_invalid_file)
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    BookShelfTheme {
        SettingsScreen(
            darkTheme = null,
            sortOption = SortOption.RECENTLY_ADDED,
            bookCount = 6,
            reminderEnabled = true,
            isBackupWorking = false,
            backupMessage = null,
            onDarkThemeChange = {},
            onSortOptionChange = {},
            onReminderEnabledChange = {},
            onExportLibrary = {},
            onImportLibrary = {},
            onBackupMessageShown = {},
            onResetClick = {},
            onBackClick = {}
        )
    }
}
