package com.happypuppy.simpletimelog.widget

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.happypuppy.simpletimelog.MainActivity
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.data.repository.UserPreferences
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import com.happypuppy.simpletimelog.ui.util.resolveUse24Hour
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val TRACKER_ID_KEY = ActionParameters.Key<Long>("tracker_id")
internal const val WIDGET_MAX_TRACKERS = 3
internal const val WIDGET_LARGE_MAX_TRACKERS = 5

private val SMALL_SIZE = DpSize(180.dp, 110.dp)
private val MEDIUM_SIZE = DpSize(250.dp, 180.dp)
private val LARGE_SIZE = DpSize(250.dp, 260.dp)

internal fun maxTrackersForWidgetHeight(heightDp: Float): Int = when {
    heightDp >= 250f -> WIDGET_LARGE_MAX_TRACKERS
    heightDp >= 180f -> 4
    else -> WIDGET_MAX_TRACKERS
}

internal fun selectWidgetTrackers(
    trackers: List<Tracker>,
    sortOrder: TrackerSortOrder,
    maxCount: Int = WIDGET_MAX_TRACKERS,
): List<Tracker> = TrackerViewModel.sortTrackers(trackers, sortOrder)
    .take(maxCount.coerceAtLeast(0))

class TimeLogWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SMALL_SIZE, MEDIUM_SIZE, LARGE_SIZE),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetTitle = context.getString(R.string.widget_title)
        val emptyText = context.getString(R.string.widget_empty)
        val startLabel = context.getString(R.string.widget_action_start)
        val stopLabel = context.getString(R.string.widget_action_stop)
        val stampLabel = context.getString(R.string.widget_action_stamp)

        val entryPoint = try {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                WidgetEntryPoint::class.java,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        val trackerRepository = entryPoint?.trackerRepository()
        val prefsRepository = entryPoint?.themePreferencesRepository()

        val initialPrefs: UserPreferences = withContext(Dispatchers.IO) {
            try {
                prefsRepository?.userPreferences?.first() ?: UserPreferences()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UserPreferences()
            }
        }

        val initialTrackers: List<Tracker> = withContext(Dispatchers.IO) {
            try {
                trackerRepository?.getActiveTrackersSnapshot().orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }

        val trackersFlow = trackerRepository?.getAllTrackers()?.catch { e ->
            if (e is CancellationException) throw e
        }
        val prefsFlow = prefsRepository?.userPreferences?.catch { e ->
            if (e is CancellationException) throw e
        }

        provideContent {
            val liveTrackers by (
                trackersFlow
                    ?.collectAsState(initial = initialTrackers)
                    ?: androidx.compose.runtime.remember {
                        androidx.compose.runtime.mutableStateOf(initialTrackers)
                    }
                )
            val prefs by (
                prefsFlow
                    ?.collectAsState(initial = initialPrefs)
                    ?: androidx.compose.runtime.remember {
                        androidx.compose.runtime.mutableStateOf(initialPrefs)
                    }
                )

            val use24Hour = resolveUse24Hour(
                preference = prefs.timeFormat,
                systemIs24Hour = DateFormat.is24HourFormat(context),
            )
            val widgetSize = LocalSize.current
            val visibleTrackers = selectWidgetTrackers(
                trackers = liveTrackers,
                sortOrder = prefs.sortOrder,
                maxCount = maxTrackersForWidgetHeight(widgetSize.height.value),
            )

            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .background(GlanceTheme.colors.widgetBackground),
                ) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(actionStartActivity<MainActivity>()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = widgetTitle,
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = GlanceTheme.colors.primary,
                            ),
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    if (visibleTrackers.isEmpty()) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .clickable(actionStartActivity<MainActivity>()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = emptyText,
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                ),
                                maxLines = 2,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .defaultWeight(),
                        ) {
                            items(visibleTrackers, itemId = { it.id }) { tracker ->
                                val isRunning = tracker.state is TrackerState.Running
                                val actionLabel = when {
                                    tracker.mode == TrackerMode.INSTANT -> stampLabel
                                    isRunning -> stopLabel
                                    else -> startLabel
                                }
                                val actionCd = context.getString(
                                    R.string.widget_cd_action,
                                    actionLabel,
                                    tracker.name,
                                )
                                val statusText = when (val s = tracker.state) {
                                    is TrackerState.Running -> context.getString(
                                        R.string.state_running_since,
                                        formatStartTime(s.since, use24Hour = use24Hour),
                                    )
                                    is TrackerState.Stamped -> context.getString(
                                        R.string.state_stamped_at,
                                        formatStartTime(s.at, use24Hour = use24Hour),
                                    )
                                    else -> context.resources.getQuantityString(
                                        R.plurals.record_count_label,
                                        tracker.todayRecords,
                                        tracker.todayRecords,
                                    )
                                }

                                Row(
                                    modifier = GlanceModifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = GlanceModifier
                                            .defaultWeight()
                                            .padding(vertical = 4.dp)
                                            .clickable(actionStartActivity<MainActivity>()),
                                    ) {
                                        Text(
                                            text = buildString {
                                                if (tracker.emoji != null) append(tracker.emoji).append(" ")
                                                append(tracker.name)
                                            },
                                            style = TextStyle(
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp,
                                                color = GlanceTheme.colors.onSurface,
                                            ),
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = statusText,
                                            style = TextStyle(
                                                fontSize = 12.sp,
                                                color = GlanceTheme.colors.onSurfaceVariant,
                                            ),
                                            maxLines = 1,
                                        )
                                    }

                                    Spacer(modifier = GlanceModifier.width(8.dp))

                                    Box(
                                        modifier = GlanceModifier
                                            .height(48.dp)
                                            .semantics { contentDescription = actionCd }
                                            .clickable(
                                                actionRunCallback<ToggleTrackerWidgetAction>(
                                                    actionParametersOf(TRACKER_ID_KEY to tracker.id),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(
                                            modifier = GlanceModifier
                                                .background(
                                                    if (isRunning) GlanceTheme.colors.errorContainer
                                                    else GlanceTheme.colors.primaryContainer,
                                                )
                                                .cornerRadius(12.dp)
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = actionLabel,
                                                style = TextStyle(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (isRunning) {
                                                        GlanceTheme.colors.onErrorContainer
                                                    } else {
                                                        GlanceTheme.colors.onPrimaryContainer
                                                    },
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class ToggleTrackerWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val trackerId = parameters[TRACKER_ID_KEY] ?: return
        withContext(Dispatchers.IO) {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java,
                )
                entryPoint.trackerRepository().toggleTracker(trackerId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore if repository is temporarily unavailable
            }
        }
        TimeLogWidget().updateAll(context)
    }
}
