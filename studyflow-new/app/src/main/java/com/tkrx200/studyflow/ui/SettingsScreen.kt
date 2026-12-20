package com.tkrx200.studyflow.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tkrx200.studyflow.AppViewModel
import com.tkrx200.studyflow.data.Backup
import com.tkrx200.studyflow.data.BackupData
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: AppViewModel, nav: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val g = LocalGlass.current
    val name by vm.prefs.userName.collectAsStateWithLifecycle()
    val theme by vm.prefs.theme.collectAsStateWithLifecycle()
    val glass by vm.prefs.glass.collectAsStateWithLifecycle()
    val nAssign by vm.prefs.notifyAssignments.collectAsStateWithLifecycle()
    val nExams by vm.prefs.notifyExams.collectAsStateWithLifecycle()
    val nSessions by vm.prefs.notifySessions.collectAsStateWithLifecycle()
    val undo by vm.undoAvailable.collectAsStateWithLifecycle()
    val askNotif = rememberNotificationAsker(vm)

    var resumeCount by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeCount++ }
    val notificationsAllowed = remember(resumeCount) { NotificationManagerCompat.from(ctx).areNotificationsEnabled() }

    var pending by remember { mutableStateOf<BackupData?>(null) }
    var confirmUndo by remember { mutableStateOf(false) }

    fun toast(message: String) = Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch { toast(if (vm.exportTo(uri)) "Backup saved." else "Could not save the backup.") }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                when (val r = vm.readBackup(uri)) {
                    is Backup.Parsed.Ok -> pending = r.data
                    is Backup.Parsed.Error -> toast(r.message)
                }
            }
        }
    }

    val themeValues = listOf("system", "light", "dark")
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }

    ScreenColumn(bottomPadding = 60.dp) {
        item { DetailTopBar(onBack = { nav.popBackStack() }) }
        item { ScreenHeader("Settings") }

        item {
            GlassCard {
                SectionTitle("Profile")
                OutlinedTextField(
                    name, { vm.prefs.setUserName(it) },
                    Modifier.fillMaxWidth(),
                    label = { Text("Your name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        item {
            GlassCard {
                SectionTitle("Appearance")
                Segmented(listOf("System", "Light", "Dark"), themeValues.indexOf(theme).coerceAtLeast(0), { vm.prefs.setTheme(themeValues[it]) })
                Spacer(Modifier.height(14.dp))
                Text("Surfaces", style = MaterialTheme.typography.labelLarge, color = g.muted)
                Spacer(Modifier.height(6.dp))
                Segmented(listOf("Glass", "Solid"), if (glass == "solid") 1 else 0, { vm.prefs.setGlass(if (it == 1) "solid" else "glass") })
                Spacer(Modifier.height(6.dp))
                Text("Solid uses opaque surfaces and is the fastest option on older phones.", style = MaterialTheme.typography.bodySmall, color = g.muted)
            }
        }

        item {
            GlassCard {
                SectionTitle("Notifications")
                SwitchRow("Assignment deadlines", "The evening before and the morning a task is due", nAssign) {
                    vm.prefs.setNotifyAssignments(it); if (it) askNotif(true); vm.syncReminders()
                }
                SwitchRow("Upcoming examinations", "The evening before and one hour before", nExams) {
                    vm.prefs.setNotifyExams(it); if (it) askNotif(true); vm.syncReminders()
                }
                SwitchRow("Study sessions", "Ten minutes before a planned session", nSessions) {
                    vm.prefs.setNotifySessions(it); if (it) askNotif(true); vm.syncReminders()
                }
                if (!notificationsAllowed && (nAssign || nExams || nSessions)) {
                    Spacer(Modifier.height(8.dp))
                    Text("Notifications are turned off for STUDYFLOW in system settings, so reminders will not appear.", style = MaterialTheme.typography.bodySmall, color = g.warning)
                    TextButton(onClick = {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }) { Text("Open notification settings") }
                }
            }
        }

        item {
            GlassCard {
                SectionTitle("Backup and restore")
                Text(
                    "Your data lives only on this phone. Export a backup file to keep a copy, or restore one you saved earlier.",
                    style = MaterialTheme.typography.bodyMedium, color = g.muted
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { exportLauncher.launch("studyflow-backup-${LocalDate.now()}.json") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Export backup")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Restore from backup")
                }
                if (undo) {
                    TextButton(onClick = { confirmUndo = true }) { Text("Undo last restore") }
                }
            }
        }

        item {
            GlassCard {
                SectionTitle("About")
                Text("STUDYFLOW $version", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Study smarter. Stay organized.\nNo accounts, no tracking, no ads. Everything stays on this device.",
                    style = MaterialTheme.typography.bodyMedium, color = g.muted
                )
            }
        }
    }

    pending?.let { data ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Replace your data?") },
            text = {
                Text(
                    "This backup contains ${data.subjects.size} subjects, ${data.assignments.size} assignments, " +
                        "${data.exams.size} exams and ${data.sessions.size} study sessions.\n\n" +
                        "Restoring replaces everything currently in STUDYFLOW. A safety copy of your current data is kept so you can undo."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch { toast(if (vm.restore(data)) "Backup restored." else "Restore failed. Your data was not changed.") }
                }) { Text("Replace data", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } }
        )
    }
    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text("Undo last restore?") },
            text = { Text("Your data will go back to how it was just before the restore.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUndo = false
                    scope.launch { toast(if (vm.undoRestore()) "Previous data brought back." else "Could not undo the restore.") }
                }) { Text("Undo restore") }
            },
            dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LocalGlass.current.muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
