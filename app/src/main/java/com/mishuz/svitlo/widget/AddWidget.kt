package com.mishuz.svitlo.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.ui.theme.SvitloTheme
import com.mishuz.svitlo.ui.theme.statusColors

/** Whether the app can ask the launcher to add a widget: Android 8 and a launcher that allows it. */
fun canPinWidgets(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

private fun pinWidget(context: Context, receiver: Class<*>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AppWidgetManager.getInstance(context)
            .requestPinAppWidget(ComponentName(context, receiver), null, null)
    }
}

/** Shows both widgets with the current data; tapping one adds it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWidgetSheet(book: AddressBook, onDismiss: () -> Unit) {
    val context = LocalContext.current

    fun add(receiver: Class<*>) {
        pinWidget(context, receiver)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        WidgetChoices(
            book = book,
            onLarge = { add(LargeStatusWidgetReceiver::class.java) },
            onSmall = { add(SmallStatusWidgetReceiver::class.java) },
        )
    }
}

@Composable
private fun WidgetChoices(
    book: AddressBook,
    onLarge: () -> Unit,
    onSmall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val now = remember { System.currentTimeMillis() }
    val strings: Strings = { id, args -> resources.getString(id, *args.toTypedArray()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.add_widget), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text(stringResource(R.string.tap_widget_to_add), textAlign = TextAlign.Center)

        WidgetPreview(
            content = widgetContent(book, now, small = false, strings),
            small = false,
            onClick = onLarge,
            modifier = Modifier.fillMaxWidth().height(170.dp),
        )
        Text(stringResource(R.string.widget_large))

        WidgetPreview(
            content = widgetContent(book, now, small = true, strings),
            small = true,
            onClick = onSmall,
            modifier = Modifier.size(170.dp),
        )
        Text(stringResource(R.string.widget_small))
    }
}

/** A copy of the widget layout made with app components, as widgets cannot be shown in the app. */
@Composable
private fun WidgetPreview(
    content: WidgetContent,
    small: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = statusColors(content.status)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = colors.background,
        contentColor = colors.content,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = if (small) 14.dp else 18.dp, vertical = 12.dp),
        ) {
            val queueWeight = if (content.offline) FontWeight.Bold else FontWeight.Normal
            Row(Modifier.fillMaxWidth()) {
                content.queue?.let { Text(it, fontSize = 12.sp, fontWeight = queueWeight) }
                if (!small) {
                    Spacer(Modifier.weight(1f))
                    content.address?.let { Text(it, fontSize = 12.sp, maxLines = 1) }
                }
            }
            Spacer(Modifier.weight(1f))

            val isMessage = content.message != null || content.label == null
            val headlineSize = when {
                isMessage || content.headline.length > 12 -> if (small) 18 else 20
                else -> if (small) 24 else 30
            }
            Text(
                content.headline,
                fontSize = headlineSize.sp,
                lineHeight = (headlineSize + 4).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
            )
            content.message?.let {
                Text(it, fontSize = if (small) 12.sp else 13.sp, lineHeight = 17.sp, maxLines = 3)
            }

            if (content.label != null && content.value != null) {
                if (small) {
                    Text(content.label, fontSize = 12.sp, maxLines = 1)
                    Text(content.value, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(content.label, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text(content.value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!small) {
                Spacer(Modifier.weight(1f))
                content.footer?.let { Text(it, fontSize = 11.sp, fontWeight = queueWeight) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WidgetChoicesPreview() {
    val address = Address(5, "м. Зразкове", "Прикладна", "3")
    val response = """{"queues":[{"number":"4.2","schedule":{"monday":["16:00-18:00"]}}]}"""
    val book = AddressBook().add(address).saveResponse(address, response, 0L)
    SvitloTheme { WidgetChoices(book, onLarge = {}, onSmall = {}) }
}
