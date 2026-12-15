package app.lifepin.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.ColorFilter
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import app.lifepin.AppGraph
import app.lifepin.MainActivity
import app.lifepin.R
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText

const val WIDGET_MAX_ITEMS = 3

/** 2×2 แสดง 1 รายการ, 4×2 แสดง 2, 2×4 และ 4×4 แสดง 3 */
fun widgetItemCount(widthDp: Float, heightDp: Float): Int = when {
    heightDp >= 200f -> 3
    widthDp >= 200f -> 2
    else -> 1
}

val ItemIdKey = ActionParameters.Key<Long>("item_id")

class LifePinWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val items = AppGraph.repository(context).latest(WIDGET_MAX_ITEMS)
        provideContent {
            GlanceTheme { WidgetContent(items) }
        }
    }
}

@Composable
private fun WidgetContent(items: List<ItemEntity>) {
    val context = LocalContext.current
    val size = LocalSize.current
    val count = widgetItemCount(size.width.value, size.height.value)

    // กว้างพอ (4 ช่อง) วางปุ่มไมค์ไว้ด้านขวาเพื่อไม่กินความสูงของรายการ แคบ (2 ช่อง) วางไว้ด้านล่าง
    val micOnSide = size.width.value >= 200f
    val rootModifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(24.dp)
        .padding(12.dp)

    if (micOnSide) {
        Row(modifier = rootModifier) {
            ItemsList(context, items, count, GlanceModifier.defaultWeight().fillMaxHeight())
            Spacer(GlanceModifier.width(8.dp))
            Column(
                modifier = GlanceModifier.fillMaxHeight(),
                verticalAlignment = Alignment.Bottom,
            ) { MicButton(context) }
        }
    } else {
        Column(modifier = rootModifier) {
            ItemsList(context, items, count, GlanceModifier.defaultWeight().fillMaxWidth())
            Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                MicButton(context)
            }
        }
    }
}

@Composable
private fun ItemsList(context: Context, items: List<ItemEntity>, count: Int, modifier: GlanceModifier) {
    Column(modifier = modifier) {
        if (items.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_empty),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 14.sp),
            )
        }
        items.take(count).forEach { item ->
            ItemLine(context, item)
            Spacer(GlanceModifier.height(4.dp))
        }
    }
}

@Composable
private fun ItemLine(context: Context, item: ItemEntity) {
    val done = NoteText.isDone(item.text)
    val title = NoteText.title(item.text).ifEmpty { context.getString(R.string.untitled) }
    if (NoteText.isTodo(item.text)) {
        CheckBox(
            checked = done,
            onCheckedChange = actionRunCallback<ToggleTodoAction>(
                actionParametersOf(ItemIdKey to item.id),
            ),
            text = title,
            maxLines = 2,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 14.sp,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
            ),
        )
    } else {
        Text(
            text = title,
            maxLines = 2,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            ),
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 4.dp)
                .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
        )
    }
}

/** แตะแล้วเปิดแอปที่หน้า Quick Note และอัดทันที */
@Composable
private fun MicButton(context: Context) {
    val recordIntent = Intent(context, MainActivity::class.java)
        .setAction(MainActivity.ACTION_RECORD)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    Box(
        modifier = GlanceModifier
            .size(48.dp)
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.primary)
            .clickable(actionStartActivity(recordIntent)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_mic),
            contentDescription = context.getString(R.string.widget_mic_description),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
            modifier = GlanceModifier.size(24.dp),
        )
    }
}

class ToggleTodoAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val id = parameters[ItemIdKey] ?: return
        // repository รีเฟรช Widget เองหลังเขียน
        AppGraph.repository(context).toggleDone(id)
    }
}
