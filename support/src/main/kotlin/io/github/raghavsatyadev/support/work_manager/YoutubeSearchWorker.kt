package io.github.raghavsatyadev.support.work_manager

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.github.raghavsatyadev.support.core.CoreApp
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetailDataUtil
import io.github.raghavsatyadev.support.models.db.song_detail.SongRetrievalMode
import io.github.raghavsatyadev.support.preferences.AppPrefsUtil
import io.github.raghavsatyadev.support.work_manager.YoutubeSearchUtil.searchVideos
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class YoutubeSearchWorker(appContext: Context, workerParams: WorkerParameters) :
  CoroutineWorker(appContext, workerParams) {

  companion object {
    const val OUTPUT_STOP_REASON = "stop_reason"
    private const val OUTPUT_FINISHED_AT = "finished_at"
    private const val UNIQUE_WORK_NAME = "YoutubeSearch"
    private const val UNIQUE_WORK_NAME_PERIODIC = "YoutubeSearchPeriodic"
    private val manager by lazy { WorkManager.getInstance(CoreApp.instance) }
    private val oneTimeWorkStatus by lazy {
      manager.getWorkInfosForUniqueWorkFlow(UNIQUE_WORK_NAME)
    }
    private val periodicWorkStatus by lazy {
      manager.getWorkInfosForUniqueWorkFlow(UNIQUE_WORK_NAME_PERIODIC)
    }

    private fun networkConstraints(): Constraints =
      Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** True while the one-time search runs. */
    fun oneTimeRunning(): Flow<Boolean> = oneTimeWorkStatus.map { infos ->
      infos.any { it.state == WorkInfo.State.RUNNING }
    }

    /** True while the one-time search is queued waiting for a network connection. */
    fun oneTimeWaitingForNetwork(): Flow<Boolean> = oneTimeWorkStatus.map { infos ->
      infos.none { it.state == WorkInfo.State.RUNNING } &&
        infos.any { it.state == WorkInfo.State.ENQUEUED }
    }

    /**
     * Why the newest finished search (one-time or periodic) stopped early, or null when it
     * completed, another search is queued or running, or [SearchStopReason.NO_KEYS] was resolved by
     * adding a key. Saved in preferences so periodic runs (which return to ENQUEUED and drop output
     * data) still update the status.
     */
    fun lastStopReason(): Flow<SearchStopReason?> =
      combine(
        oneTimeWorkStatus,
        periodicWorkStatus,
        AppPrefsUtil.getLastSearchStopReason(),
        AppPrefsUtil.getKeyDetails(),
      ) { oneTimeInfos, periodicInfos, savedReason, keys ->
        val oneTimeActive = oneTimeInfos.any { !it.state.isFinished }
        val periodicActive = periodicInfos.any { it.state == WorkInfo.State.RUNNING }
        if (oneTimeActive || periodicActive) {
          null
        } else {
          val raw = savedReason.ifEmpty {
            (oneTimeInfos + periodicInfos)
              .maxByOrNull { it.outputData.getLong(OUTPUT_FINISHED_AT, 0L) }
              ?.outputData
              ?.getString(OUTPUT_STOP_REASON)
              .orEmpty()
          }
          raw
            .takeIf { it.isNotEmpty() }
            ?.let { name -> runCatching { SearchStopReason.valueOf(name) }.getOrNull() }
            ?.takeIf { it != SearchStopReason.COMPLETED }
            ?.takeUnless { it == SearchStopReason.NO_KEYS && keys.isNotEmpty() }
        }
      }

    /** True while the daily search runs. */
    fun periodicRunning(): Flow<Boolean> = periodicWorkStatus.map { infos ->
      infos.any { it.state == WorkInfo.State.RUNNING }
    }

    suspend fun startWorker() {
      val constraints = networkConstraints()
      val existingOneTime =
        withContext(Dispatchers.IO) {
          manager.getWorkInfosForUniqueWork(UNIQUE_WORK_NAME).get()
        }
      // One queued job is enough: it reads every saved song when it starts. Work appended behind a
      // running search is BLOCKED, not ENQUEUED.
      val alreadyQueuedNext = existingOneTime.any {
        it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.BLOCKED
      }
      if (!alreadyQueuedNext) {
        val oneTimeWorkRequest =
          OneTimeWorkRequestBuilder<YoutubeSearchWorker>().setConstraints(constraints).build()
        manager.enqueueUniqueWork(
          UNIQUE_WORK_NAME,
          ExistingWorkPolicy.APPEND_OR_REPLACE,
          oneTimeWorkRequest,
        )
      }

      // The daily work waits a day before its first run; UPDATE ensures existing installs get
      // constraints.
      val periodicWorkRequest =
        PeriodicWorkRequestBuilder<YoutubeSearchWorker>(1, TimeUnit.DAYS)
          .setInitialDelay(1, TimeUnit.DAYS)
          .setConstraints(constraints)
          .build()
      manager.enqueueUniquePeriodicWork(
        UNIQUE_WORK_NAME_PERIODIC,
        ExistingPeriodicWorkPolicy.UPDATE,
        periodicWorkRequest,
      )
    }

    suspend fun listenToWorkStatus(
      onOneTimeWorkStatusChanged: ((Boolean) -> Unit),
      onPeriodicWorkStatusChanged: ((Boolean) -> Unit),
    ) {
      combine(oneTimeRunning(), periodicRunning()) { oneTime, periodic -> oneTime to periodic }
        .collectLatest { (oneTime, periodic) ->
          onOneTimeWorkStatusChanged(oneTime)
          onPeriodicWorkStatusChanged(periodic)
        }
    }
  }

  override suspend fun doWork(): Result = coroutineScope {
    val reason = searchVideos()
    AppPrefsUtil.saveLastSearchStopReason(reason.name)
    if (
      reason == SearchStopReason.COMPLETED &&
        SongDetailDataUtil.getInstance().getAllSorted(SongRetrievalMode.NOT_FOUND).isEmpty()
    ) {
      manager.cancelUniqueWork(UNIQUE_WORK_NAME_PERIODIC)
    }
    // Always a success: a failure would also fail the search queued behind this one, unrun.
    Result.success(
      workDataOf(
        OUTPUT_STOP_REASON to reason.name,
        OUTPUT_FINISHED_AT to System.currentTimeMillis(),
      )
    )
  }
}
