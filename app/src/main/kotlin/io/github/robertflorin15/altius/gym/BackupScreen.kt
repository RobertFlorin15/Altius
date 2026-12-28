package io.github.robertflorin15.altius.gym

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.altius
import io.github.robertflorin15.altius.core.data.Backup
import io.github.robertflorin15.altius.core.data.decodeBackup
import io.github.robertflorin15.altius.core.data.encodeBackup
import io.github.robertflorin15.altius.core.design.AltiusColors
import io.github.robertflorin15.altius.core.design.OutlineButton
import io.github.robertflorin15.altius.core.design.PrimaryButton
import io.github.robertflorin15.altius.widgets.requestWidgetUpdate
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Far above any real backup; a bigger file is not one. */
private const val MAX_BYTES = 50 * 1024 * 1024

/** [pending] is a backup read from a file, waiting for the user to confirm. */
data class BackupUi(@StringRes val message: Int? = null, val pending: Backup? = null)

class BackupViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.altius.database
    private val resolver = application.contentResolver
    private val current = MutableStateFlow(BackupUi())
    val ui = current.asStateFlow()

    fun export(uri: Uri) = write(uri) { encodeBackup(database.backup().read()) }

    fun exportCsv(uri: Uri) = write(uri) {
        val dao = database.gym()
        val names = dao.observeExercises().first().associate { it.id to it.name }
        workoutsCsv(dao.observeRecords(0).first(), names, ZoneId.systemDefault())
    }

    private fun write(uri: Uri, content: suspend () -> String) {
        run(R.string.backup_save_failed) {
            val bytes = content().toByteArray()
            val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("No stream")
            stream.use { it.write(bytes) }
            current.value = BackupUi(R.string.backup_saved)
        }
    }

    /** Reads the file; nothing changes until [restore]. */
    fun open(uri: Uri) {
        run(R.string.backup_read_failed) {
            val stream = resolver.openInputStream(uri) ?: throw IOException("No stream")
            val bytes = stream.use { it.readNBytes(MAX_BYTES + 1) }
            require(bytes.size <= MAX_BYTES) { "Too big" }
            current.value = BackupUi(pending = decodeBackup(bytes.decodeToString()))
        }
    }

    fun restore(backup: Backup) {
        current.value = BackupUi()
        run(R.string.backup_restore_failed) {
            database.backup().replaceAll(backup)
            requestWidgetUpdate(getApplication())
            current.value = BackupUi(R.string.backup_restored)
        }
    }

    fun cancel() {
        current.value = BackupUi()
    }

    private fun run(@StringRes failure: Int, work: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { work() }
            } catch (error: Exception) {
                // The reason only, never the content of the file.
                Log.w("Altius", "Backup failed: ${error.javaClass.simpleName}")
                current.value = BackupUi(failure)
            }
        }
    }
}

/** Saves everything to a file the user picks, and reads it back. */
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val viewModel: BackupViewModel = viewModel()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(viewModel::export)
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        it?.let(viewModel::exportCsv)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(viewModel::open)
    }
    val today = LocalDate.now()

    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.gym_backup), onBack)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.backup_body), color = AltiusColors.Muted)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(stringResource(R.string.backup_export), { json.launch("altius-backup-$today.json") })
        Spacer(Modifier.height(10.dp))
        OutlineButton(stringResource(R.string.backup_csv), { csv.launch("altius-workouts-$today.csv") })
        Spacer(Modifier.height(10.dp))
        // Some file apps do not label JSON files, so every type is offered.
        OutlineButton(stringResource(R.string.backup_import), { import.launch(arrayOf("*/*")) })
        ui.message?.let {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(it))
        }
    }

    ui.pending?.let { backup ->
        ConfirmDialog(
            title = stringResource(R.string.backup_confirm_title),
            body = stringResource(
                R.string.backup_confirm_body,
                pluralStringResource(R.plurals.workouts, backup.sessions.size, backup.sessions.size),
                pluralStringResource(R.plurals.rules, backup.rules.size, backup.rules.size),
            ),
            confirm = stringResource(R.string.backup_replace),
            onConfirm = { viewModel.restore(backup) },
            onDismiss = viewModel::cancel,
        )
    }
}
