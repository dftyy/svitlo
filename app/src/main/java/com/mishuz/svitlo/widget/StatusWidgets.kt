package com.mishuz.svitlo.widget

import com.mishuz.svitlo.R
import androidx.compose.ui.graphics.Color
import androidx.glance.layout.size
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.height
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mishuz.svitlo.MainActivity
import com.mishuz.svitlo.data.AddressStore
import com.mishuz.svitlo.data.addressDataStore
import com.mishuz.svitlo.domain.PowerStatus
import com.mishuz.svitlo.ui.theme.TimelineNow
import com.mishuz.svitlo.ui.theme.TimelineOff
import com.mishuz.svitlo.ui.theme.TimelineOffOnDark
import com.mishuz.svitlo.ui.theme.TimelineOn
import com.mishuz.svitlo.ui.theme.statusColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The current status of the active address, in a large or a small size. */
abstract class StatusWidget(private val small: Boolean) : GlanceAppWidget() {

    // The actual size is needed to know whether the timeline fits.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val books = AddressStore(context.applicationContext.addressDataStore).book
        val initial = books.first()
        redrawTime.value = System.currentTimeMillis()
        provideContent {
            val book by books.collectAsState(initial)
            val now by redrawTime.collectAsState()
            val current = LocalContext.current
            val content = widgetContent(book, now, small) { resource, args ->
                current.getString(resource, *args.toTypedArray())
            }
            WidgetLayout(content, small)
        }
    }
}

class LargeStatusWidget : StatusWidget(small = false)

class SmallStatusWidget : StatusWidget(small = true)

class LargeStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeStatusWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        syncUpdatesLater(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        syncUpdatesLater(context)
    }
}

class SmallStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallStatusWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        syncUpdatesLater(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        syncUpdatesLater(context)
    }
}

// Widget events arrive on the main thread, which must not wait for the saved settings.
private fun syncUpdatesLater(context: Context) {
    val app = context.applicationContext
    CoroutineScope(Dispatchers.Default).launch { syncUpdates(app) }
}

// A running widget session only recalculates its content when something it reads changes.
private val redrawTime = MutableStateFlow(System.currentTimeMillis())

suspend fun updateWidgets(context: Context) {
    redrawTime.value = System.currentTimeMillis()
    LargeStatusWidget().updateAll(context)
    SmallStatusWidget().updateAll(context)
}

@Composable
private fun WidgetLayout(content: WidgetContent, small: Boolean) {
    val colors = statusColors(content.status)
    val color = ColorProvider(colors.content)

    fun style(size: Int, bold: Boolean = false) = TextStyle(
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .cornerRadius(24.dp)
            .padding(horizontal = if (small) 14.dp else 18.dp, vertical = 12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            content.queue?.let { Text(it, style = style(12, bold = content.offline), maxLines = 1) }
            if (!small) {
                Spacer(GlanceModifier.defaultWeight())
                content.address?.let { Text(it, style = style(12), maxLines = 1) }
            }
        }
        Spacer(GlanceModifier.defaultWeight())

        val isMessage = content.message != null || content.label == null
        val headlineSize = when {
            isMessage || content.headline.length > 12 -> if (small) 18 else 20
            else -> if (small) 24 else 30
        }
        Text(content.headline, style = style(headlineSize, bold = true), maxLines = 3)
        content.message?.let { Text(it, style = style(if (small) 12 else 13), maxLines = 3) }

        if (content.label != null && content.value != null) {
            if (small) {
                Text(content.label, style = style(12), maxLines = 1)
                Text(content.value, style = style(17, bold = true), maxLines = 1)
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(content.label, style = style(13), maxLines = 2)
                    Spacer(GlanceModifier.defaultWeight())
                    Text(content.value, style = style(20, bold = true), maxLines = 1)
                }
            }
        }

        if (!small) {
            Spacer(GlanceModifier.defaultWeight())
            content.timeline
                ?.takeIf { LocalSize.current.height >= TIMELINE_MIN_HEIGHT }
                ?.let {
                    TimelineView(it, onDark = content.status is PowerStatus.Off) { size ->
                        style(size)
                    }
                }
            content.footer?.let { Text(it, style = style(11, bold = content.offline), maxLines = 1) }
        }
    }
}

private val TIMELINE_MIN_HEIGHT = 160.dp
private val LEGEND_MIN_HEIGHT = 185.dp

// A row holds at most ten children, so the hours are split into groups.
private const val HOURS_IN_GROUP = 8

@Composable
private fun TimelineView(timeline: Timeline, onDark: Boolean, textStyle: (Int) -> TextStyle) {
    val context = LocalContext.current
    if (!timeline.hasOutages) {
        Text(context.getString(R.string.today_no_outages), style = textStyle(12))
        return
    }
    val offColor = if (onDark) TimelineOffOnDark else TimelineOff
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Text(context.getString(R.string.today_outages), style = textStyle(12))
        Row(modifier = GlanceModifier.fillMaxWidth().height(18.dp)) {
            timeline.hours.chunked(HOURS_IN_GROUP).forEach { group ->
                Row(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                    group.forEach { HourSquare(it, offColor, GlanceModifier.defaultWeight()) }
                }
            }
        }
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text("0", style = textStyle(10))
            listOf("6", "12", "18", "23").forEach {
                Spacer(GlanceModifier.defaultWeight())
                Text(it, style = textStyle(10))
            }
        }
        if (LocalSize.current.height >= LEGEND_MIN_HEIGHT) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LegendItem(TimelineOn, context.getString(R.string.legend_on), textStyle(10))
                LegendItem(offColor, context.getString(R.string.legend_off), textStyle(10))
                LegendItem(TimelineNow, context.getString(R.string.legend_now), textStyle(10))
            }
        }
    }
}

/** Glance has no borders: the current hour is an outline colored box around the square. */
@Composable
private fun HourSquare(hour: Hour, offColor: Color, modifier: GlanceModifier) {
    Box(modifier = modifier.fillMaxHeight().padding(horizontal = 1.dp)) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(3.dp)
                .background(if (hour.now) TimelineNow else Color.Transparent)
                .padding(if (hour.now) 2.dp else 0.dp),
        ) {
            Box(GlanceModifier.fillMaxSize().background(if (hour.off) offColor else TimelineOn)) {}
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, style: TextStyle) {
    Box(GlanceModifier.size(8.dp).cornerRadius(2.dp).background(color)) {}
    Text(" $label   ", style = style)
}
