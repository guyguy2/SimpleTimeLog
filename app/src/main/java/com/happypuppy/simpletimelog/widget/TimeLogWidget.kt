package com.happypuppy.simpletimelog.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.happypuppy.simpletimelog.MainActivity
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TRACKER_ID_KEY = ActionParameters.Key<Long>("tracker_id")

class TimeLogWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetTitle = context.getString(R.string.widget_title)
        val emptyText = context.getString(R.string.widget_empty)
        val startLabel = context.getString(R.string.widget_action_start)
        val stopLabel = context.getString(R.string.widget_action_stop)
        val stampLabel = context.getString(R.string.widget_action_stamp)

        val trackers: List<Tracker> = withContext(Dispatchers.IO) {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java,
                )
                entryPoint.trackerRepository().getActiveTrackersSnapshot().take(3)
            } catch (_: Exception) {
                emptyList()
            }
        }

        provideContent {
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

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    if (trackers.isEmpty()) {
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
                        trackers.forEach { tracker ->
                            val isRunning = tracker.state is TrackerState.Running
                            val actionLabel = when {
                                tracker.mode == TrackerMode.INSTANT -> stampLabel
                                isRunning -> stopLabel
                                else -> startLabel
                            }
                            val statusText = when (val s = tracker.state) {
                                is TrackerState.Running -> context.getString(
                                    R.string.state_running_since,
                                    formatStartTime(s.since),
                                )
                                is TrackerState.Stamped -> context.getString(
                                    R.string.state_stamped_at,
                                    formatStartTime(s.at),
                                )
                                else -> context.resources.getQuantityString(
                                    R.plurals.record_count_label,
                                    tracker.todayRecords,
                                    tracker.todayRecords,
                                )
                            }

                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = GlanceModifier
                                        .defaultWeight()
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

                                Row(
                                    modifier = GlanceModifier
                                        .background(
                                            if (isRunning) GlanceTheme.colors.errorContainer
                                            else GlanceTheme.colors.primaryContainer,
                                        )
                                        .cornerRadius(12.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .clickable(
                                            actionRunCallback<ToggleTrackerWidgetAction>(
                                                actionParametersOf(TRACKER_ID_KEY to tracker.id),
                                            ),
                                        ),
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
            } catch (_: Exception) {
                // Ignore if repository is temporarily unavailable
            }
        }
        TimeLogWidget().updateAll(context)
    }
}
