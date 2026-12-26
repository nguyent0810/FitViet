package com.fitviet.app.widget

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fitviet.app.FitVietApp
import com.fitviet.app.data.AppContainer
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch

/** Redraws every placed FitViet widget. */
fun interface WidgetRefresher {
    suspend fun refreshAll()
}

/** [WidgetRefresher] backed by Glance. */
class GlanceWidgetRefresher(private val context: Context) : WidgetRefresher {
    override suspend fun refreshAll() {
        TodayWidget().updateAll(context)
        WeekWidget().updateAll(context)
    }
}

/**
 * W2-A — keeps placed widgets current without polling.
 *
 * - **While the app process runs** (every change to a session, a meal, the plan, the goal, a pause,
 *   a restore or a reset happens in it), it observes the same repository flows the widgets read
 *   ([WidgetDataSource.observeToday], driven by Room's invalidation tracker) and redraws only when
 *   what a widget shows actually changed. So finishing a session, logging a meal or starting
 *   "Tạm nghỉ" updates the widget within a second, with no call to add at each write site.
 * - **Day change while the app is not running**: [MidnightRefreshWorker], a one-off WorkManager job
 *   for just after the next local midnight, re-enqueued every time.
 * - Nothing runs while no widget is placed (checked at start and on every enable/disable).
 *
 * Started once per process from [AppContainer].
 */
object WidgetSync {
    private const val TAG = "WidgetSync"
    private val started = AtomicBoolean(false)
    private val widgetChanges = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    fun start(context: Context, container: AppContainer, scope: CoroutineScope) {
        if (!started.compareAndSet(false, true)) return
        val app = context.applicationContext
        val source = WidgetDataSource(container)
        val refresher: WidgetRefresher = GlanceWidgetRefresher(app)
        scope.launch {
            runCatching { container.databaseReady.await() }
            runCatching { WidgetPreviews.publishIfNeeded(app) }.onFailure { Log.w(TAG, "Publishing widget previews failed", it) }
            widgetChanges
                .mapLatest { runCatching { hasWidgets(app) }.getOrDefault(false) }
                .distinctUntilChanged()
                .flatMapLatest { present ->
                    if (!present) {
                        MidnightRefreshWorker.cancel(app)
                        emptyFlow()
                    } else {
                        source.observeToday()
                            .map { snapshot ->
                                Triple(WidgetStateBuilder.today(snapshot.inputs), WidgetStateBuilder.week(snapshot.inputs), snapshot.english)
                            }
                            .distinctUntilChanged()
                            // A finished session writes several tables in a row: redraw once.
                            .debounce(REFRESH_DEBOUNCE_MS)
                    }
                }
                .catch { Log.w(TAG, "Widget observation stopped", it) }
                .collect {
                    runCatching { refresher.refreshAll() }.onFailure { Log.w(TAG, "Widget refresh failed", it) }
                    MidnightRefreshWorker.schedule(app, ExistingWorkPolicy.KEEP)
                }
        }
    }

    /** A widget was placed or the last one removed (called from the receivers). */
    fun onWidgetsChanged(context: Context) {
        widgetChanges.value += 1
        // No process start in between (the receiver runs in the live process): make sure the day
        // change is covered even before the first data change.
        MidnightRefreshWorker.schedule(context.applicationContext, ExistingWorkPolicy.KEEP)
    }

    internal suspend fun hasWidgets(context: Context): Boolean {
        val manager = GlanceAppWidgetManager(context)
        return manager.getGlanceIds(TodayWidget::class.java).isNotEmpty() ||
            manager.getGlanceIds(WeekWidget::class.java).isNotEmpty()
    }

    private const val REFRESH_DEBOUNCE_MS = 400L
}

/** Redraws the widgets just after local midnight ("Hôm nay" moves to the new day). */
class MidnightRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        if (!WidgetSync.hasWidgets(app)) return Result.success()
        if ((app as? FitVietApp)?.isDatabaseUsable == true) GlanceWidgetRefresher(app).refreshAll()
        // REPLACE: this run is finishing, so replacing it only queues tomorrow's.
        schedule(app, ExistingWorkPolicy.REPLACE)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "w2a-widget-midnight"
        private const val AFTER_MIDNIGHT_SECONDS = 60L

        internal fun delayUntilNextMidnight(now: ZonedDateTime): Duration {
            val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            return Duration.between(now, next).plusSeconds(AFTER_MIDNIGHT_SECONDS)
        }

        fun schedule(context: Context, policy: ExistingWorkPolicy) {
            runCatching {
                val delay = delayUntilNextMidnight(ZonedDateTime.now(ZoneId.systemDefault()))
                val request = OneTimeWorkRequestBuilder<MidnightRefreshWorker>()
                    .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_NAME, policy, request)
            }.onFailure { Log.w("WidgetSync", "Scheduling the midnight widget refresh failed", it) }
        }

        fun cancel(context: Context) {
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME) }
        }
    }
}

/** Generated widget-picker previews (Android 15+), republished when the app version or language changes. */
internal object WidgetPreviews {
    suspend fun publishIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val prefs = WidgetPreferences(context)
        val stamp = stamp(context)
        if (prefs.previewStamp == stamp) return
        val manager = GlanceAppWidgetManager(context)
        val today = manager.setWidgetPreviews(TodayWidgetReceiver::class)
        val week = manager.setWidgetPreviews(WeekWidgetReceiver::class)
        // Rate limited: try again on a later start.
        if (today == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS &&
            week == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
        ) {
            prefs.previewStamp = stamp
        }
    }

    private fun stamp(context: Context): String {
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(0L)
        return "$version/${context.resources.configuration.locales[0].toLanguageTag()}"
    }
}

/** Data source for widgets when the database can be used, else null (newer database on disk). */
internal object WidgetEnvironment {
    fun dataSource(context: Context): WidgetDataSource? {
        val app = context.applicationContext as? FitVietApp ?: return null
        if (!app.isDatabaseUsable) return null
        return WidgetDataSource(app.container)
    }
}
