package io.github.robertflorin15.altius

import android.app.Application
import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import io.github.robertflorin15.altius.blocker.BlockGate
import io.github.robertflorin15.altius.blocker.SYSTEM_SURFACES
import io.github.robertflorin15.altius.core.data.AltiusDatabase
import io.github.robertflorin15.altius.widgets.requestWidgetUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

/** Holds what the service and the screens share. */
class AltiusApplication : Application() {
    val database: AltiusDatabase by lazy {
        Room.databaseBuilder<AltiusDatabase>(this, getDatabasePath("altius.db").absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    /** Outlives screens, so an attempt is saved even while its screen closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Package names the user just continued to. */
    val continued = MutableSharedFlow<String>(extraBufferCapacity = 1)

    val gate: BlockGate by lazy {
        BlockGate(
            ignoredPackages = SYSTEM_SURFACES,
            wallClock = System::currentTimeMillis,
            onAttemptEnded = { attempt ->
                scope.launch {
                    database.attempts().insert(attempt)
                    requestWidgetUpdate(this@AltiusApplication)
                }
            },
        )
    }
}

val Context.altius: AltiusApplication
    get() = applicationContext as AltiusApplication
