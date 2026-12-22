package it.casachiara.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import it.casachiara.app.R
import it.casachiara.app.data.AppSettings

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onNotificationsChange: (Boolean) -> Unit,
    onDefaultReminderDaysChange: (Int) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onHistory: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var reminderMenuExpanded by remember { mutableStateOf(false) }

    fun systemNotificationsBlocked(): Boolean {
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        Toast.makeText(
            context,
            resources.getString(
                R.string.settings_notifications_blocked_toast,
                resources.getString(R.string.app_name)
            ),
            Toast.LENGTH_LONG
        ).show()
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
        return true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (!systemNotificationsBlocked()) onNotificationsChange(true)
        } else {
            Toast.makeText(
                context,
                resources.getString(R.string.settings_notifications_permission_denied_toast),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun updateNotifications(enabled: Boolean) {
        val needsPermission = enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!enabled || !systemNotificationsBlocked()) {
            onNotificationsChange(enabled)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 20.dp, bottom = 20.dp)) {
                Eyebrow(stringResource(R.string.settings_eyebrow_your_space))
                Text(
                    text = stringResource(R.string.settings_title),
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "S", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.settings_local_data_subtitle),
                            modifier = Modifier.padding(top = 4.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    LocalPill()
                }
            }
        }

        item {
            SectionHeading(
                eyebrow = stringResource(R.string.settings_section_preferences_eyebrow),
                title = stringResource(R.string.settings_section_reminders_title),
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
            )
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.Notifications,
                        title = stringResource(R.string.settings_notifications_title),
                        subtitle = if (settings.notificationsEnabled) {
                            stringResource(R.string.settings_notifications_subtitle_on)
                        } else {
                            stringResource(R.string.settings_notifications_subtitle_off)
                        },
                        trailing = {
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = ::updateNotifications
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(R.string.settings_reminder_days_title),
                        subtitle = pluralStringResource(
                            R.plurals.settings_reminder_days_subtitle,
                            settings.defaultReminderDays,
                            settings.defaultReminderDays
                        ),
                        trailing = {
                            Box {
                                TextAction(
                                    text = stringResource(R.string.settings_edit_action),
                                    onClick = { reminderMenuExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = reminderMenuExpanded,
                                    onDismissRequest = { reminderMenuExpanded = false }
                                ) {
                                    listOf(0, 1, 3, 7, 15).forEach { days ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (days == 0) {
                                                        stringResource(R.string.settings_reminder_day_of)
                                                    } else {
                                                        pluralStringResource(
                                                            R.plurals.settings_reminder_days_before,
                                                            days,
                                                            days
                                                        )
                                                    }
                                                )
                                            },
                                            onClick = {
                                                onDefaultReminderDaysChange(days)
                                                reminderMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Rounded.Payments,
                        title = stringResource(R.string.settings_currency_title),
                        subtitle = stringResource(R.string.settings_currency_subtitle),
                        trailing = {
                            Text(
                                text = stringResource(R.string.settings_currency_code),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }

        item {
            SectionHeading(
                eyebrow = stringResource(R.string.settings_section_general_eyebrow),
                title = stringResource(R.string.settings_section_general_title),
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
            )
        }

        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.DarkMode,
                        title = stringResource(R.string.settings_dark_mode_title),
                        subtitle = if (settings.darkModeEnabled) {
                            stringResource(R.string.settings_dark_mode_subtitle_on)
                        } else {
                            stringResource(R.string.settings_dark_mode_subtitle_off)
                        },
                        onClick = { onDarkModeChange(!settings.darkModeEnabled) },
                        trailing = {
                            Switch(
                                checked = settings.darkModeEnabled,
                                onCheckedChange = onDarkModeChange,
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.settings_history_title),
                        subtitle = stringResource(R.string.settings_history_subtitle),
                        onClick = onHistory,
                        trailing = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Rounded.Download,
                        title = stringResource(R.string.settings_export_title),
                        subtitle = stringResource(R.string.settings_export_subtitle),
                        onClick = onExport,
                        trailing = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Rounded.Upload,
                        title = stringResource(R.string.settings_import_title),
                        subtitle = stringResource(R.string.settings_import_subtitle),
                        onClick = onImport,
                        trailing = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }
        }

        item {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_local_default_title),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.settings_local_default_message),
                            modifier = Modifier.padding(top = 5.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.settings_version_footer, stringResource(R.string.app_name)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LocalPill() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = stringResource(R.string.settings_local_only_pill),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        trailing()
    }
}
