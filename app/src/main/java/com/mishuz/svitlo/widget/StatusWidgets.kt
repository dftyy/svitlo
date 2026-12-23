package com.mishuz.svitlo.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mishuz.svitlo.MainActivity
import com.mishuz.svitlo.data.AddressStore
import com.mishuz.svitlo.data.addressDataStore
import com.mishuz.svitlo.ui.theme.statusColors
import kotlinx.coroutines.flow.first

/** The current status of the active address, in a large or a small size. */
abstract class StatusWidget(private val small: Boolean) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val books = AddressStore(context.applicationContext.addressDataStore).book
        val initial = books.first()
        provideContent {
            val book by books.collectAsState(initial)
            val current = LocalContext.current
            val content = widgetContent(book, System.currentTimeMillis(), small) { resource, args ->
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
}

class SmallStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallStatusWidget()
}

suspend fun updateWidgets(context: Context) {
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
            content.footer?.let { Text(it, style = style(11, bold = content.offline), maxLines = 1) }
        }
    }
}
