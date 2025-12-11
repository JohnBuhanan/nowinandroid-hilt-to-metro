import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.google.samples.apps.nowinandroid.sync.workers.SyncWorker
import com.google.samples.nowinandroid.core.metro.worker.WorkerAssistedFactory
import com.google.samples.nowinandroid.core.metro.worker.WorkerKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoMap

@AssistedFactory
interface SyncWorkerFactory : WorkerAssistedFactory<SyncWorker> {
    override fun create(appContext: Context, workerParams: WorkerParameters): SyncWorker
}

