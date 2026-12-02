package com.ironlog.notebook.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun LocalBackupAndClearSection(
    vm: MainViewModel,
    onDataCleared: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showClearConfirm by remember { mutableStateOf(false) }
    var keepDefaultSplit by remember { mutableStateOf(true) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = vm.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content != null) {
                vm.importBackupJson(content) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Backup imported & merged" else "Invalid backup file",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Storage, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(18.dp))
                Text("LOCAL PHONE STORAGE & BACKUP", style = MaterialTheme.typography.labelMedium, color = AccentSteel)
            }
            Text(
                "• All workouts, profile, diet plan, step counts, and reminders are stored 100% locally on this phone (ironlog_notebook.db).\n" +
                    "• Zero cloud sync or external servers — your data stays on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { exportLauncher.launch("ironlog_backup_${LocalDate.now()}.json") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export", color = AccentPrimary)
                }

                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.DownloadForOffline, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", color = AccentSteel)
                }
            }

            HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 2.dp))

            OutlinedButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Clear All Local Data", color = DangerRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = SurfaceDark,
            title = { Text("Clear Local Data?", color = DangerRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently deletes your profile, diet plan, logged workouts, cardio, daily steps, custom links, and active alarms from this phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = keepDefaultSplit,
                            onCheckedChange = { keepDefaultSplit = it }
                        )
                        Text("Keep default 5-day split template", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.clearAllLocalData(keepDefaultSplit = keepDefaultSplit) {
                            Toast.makeText(context, "All local data cleared", Toast.LENGTH_SHORT).show()
                            onDataCleared()
                        }
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Clear Data", color = TextPrimary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
