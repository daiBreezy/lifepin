package app.lifepin.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LocalAppWidgetOptions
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
import android.graphics.Bitmap
import android.os.Build
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.layout.ContentScale
import androidx.glance.unit.ColorProvider
import app.lifepin.settings.AppSettings
import app.lifepin.settings.ThemeMode
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import app.lifepin.AppGraph
import app.lifepin.MainActivity
import app.lifepin.R
import app.lifepin.data.ItemEntity
import app.lifepin.domain.NoteText

const val WIDGET_MAX_ITEMS = 3

/** 2×2 แสดง 1 รายการ, 4×2 แสดง 2, 2×4 และ 4×4 แสดง 3 */
/** แถบแบน: เตี้ยมาก หรือกว้างกว่าสูง ≥2.2 เท่าโดยสูงไม่เกิน 130dp */
fun isFlatWidget(widthDp: Float, heightDp: Float): Boolean =
    heightDp < 100f || (heightDp > 0f && widthDp / heightDp >= 2.2f && heightDp <= 130f)

/**
 * ความสูง Pill: Clock ของ Xiaomi กว้าง:สูง = 2.56 จากภาพจริง แต่ options ที่ HyperOS รายงานให้มีความกว้างน้อยกว่าจริง ~18%
 * (วัดจาก v0.2.10: ได้ 3.15:1) จึงใช้ตัวหาร 2.12 กับความกว้างที่รายงาน เพื่อให้ได้ ~2.56:1 บนหน้าจอ แต่ไม่เกินความสูงช่อง
 */
fun flatPillHeight(widthDp: Float, heightDp: Float): Float = minOf(heightDp, widthDp / 2.12f)

/**
 * HyperOS ให้ช่อง Widget สูงกว่าตัว Widget (เผื่อที่ใส่ชื่อด้านล่าง) แต่ความสูงที่รายงานใน options
 * (OPTION_APPWIDGET_MAX_HEIGHT) เท่ากับความสูงของ Widget ระบบอยู่แล้ว
 * (วัดจากภาพเทียบนาฬิกา 2×2 ใน v0.2.23 และ v0.2.28 คลาดไม่เกิน 1dp)
 * การ์ดจึงสูงเท่าที่รายงานตรงๆ ไม่ต้องบวกลบค่าที่เดา และ Launcher อื่นก็ได้เท่าช่องเหมือนเดิม
 */
fun cardHeight(heightDp: Float): Float = heightDp

/**
 * Widget ระบบของ HyperOS ไม่ได้อยู่กึ่งกลางช่องพอดี ที่ว่างด้านล่างมากกว่าด้านบนราว 3dp
 * (นาฬิกา: บน 27px ล่าง 38px) จึงเผื่อใต้การ์ดเพิ่ม 3dp ก่อนจัดกึ่งกลาง
 */
const val HYPEROS_CARD_LIFT_DP = 3f

/** ความสูงของกล่องที่จัดกึ่งกลางช่อง: การ์ด + ที่เผื่อด้านล่าง (HyperOS เท่านั้น) */
fun cardSlotHeight(heightDp: Float, hyperOs: Boolean): Float =
    cardHeight(heightDp) + if (hyperOs) HYPEROS_CARD_LIFT_DP else 0f

/** เครื่อง Xiaomi / Redmi / POCO (HyperOS, MIUI) ซึ่งรายงานขนาด Widget เล็กกว่าที่แสดงจริง */
fun isHyperOs(manufacturer: String, brand: String): Boolean =
    listOf(manufacturer, brand).any { it.lowercase() in setOf("xiaomi", "redmi", "poco") }

fun widgetItemCount(widthDp: Float, heightDp: Float): Int = when {
    heightDp >= 200f -> 3
    widthDp >= 200f -> 2
    else -> 1
}

val ItemIdKey = ActionParameters.Key<Long>("item_id")

class LifePinWidget : GlanceAppWidget() {
    // Exact: ทุกครั้งที่ผู้ใช้ปรับขนาด ระบบส่งขนาดใหม่ (options) มาให้วาดใหม่ทันที
    // (Responsive บน Android 12 ขึ้นไป Glance ไม่ส่งขนาดใหม่มาเลย options จึงค้างที่ขนาดตอนวางครั้งแรก
    // และเพราะเราตัดสินทรงจาก options ทำให้ Widget เป็นทรง 2×1 ตลอดไม่ว่าขยายแค่ไหน)
    // ทรงและจำนวนรายการตัดสินจากขนาดจริงแนวตั้งใน options ไม่ใช่ LocalSize จึงไม่เพี้ยนเป็นเลย์เอาต์แนวนอน
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = AppGraph.repository(context)
        val store = AppGraph.attachments(context)
        // update/updateAll ไม่รัน provideGlance ใหม่ถ้า Widget ยังทำงานอยู่ (~45 วินาทีหลังอัปเดตครั้งก่อน)
        // จึงต้องติดตามข้อมูลใน composition เอง ไม่อย่างนั้นรูปที่เพิ่งเพิ่มจะไม่ขึ้นเพราะใช้ข้อมูลชุดเก่า
        val data = combine(
            repo.observeLatest(WIDGET_MAX_ITEMS),
            repo.observePhotos(),
            AppSettings(context).theme,
        ) { items, photos, theme ->
            // เตรียมรูปพื้นหลังของแต่ละรายการ แล้วเลือกตามจำนวนรายการที่ขนาดนั้นแสดงจริง
            val backgrounds = items.mapNotNull { item ->
                (item.cover ?: photos[item.id]?.firstOrNull())
                    ?.let { widgetBackground(store.file(it)) }
                    ?.let { item.id to it }
            }.toMap()
            WidgetData(items, backgrounds, theme == ThemeMode.DARK)
        }.flowOn(Dispatchers.IO)
        val initial = data.first()
        provideContent {
            val state by data.collectAsState(initial)
            WidgetContent(state.items, state.backgrounds, state.dark)
        }
    }
}

private data class WidgetData(val items: List<ItemEntity>, val backgrounds: Map<Long, Bitmap>, val dark: Boolean)

@Composable
private fun WidgetContent(items: List<ItemEntity>, backgrounds: Map<Long, Bitmap>, dark: Boolean) {
    val context = LocalContext.current
    val size = LocalSize.current
    // อ่านขนาดจริงแนวตั้งจาก options (กว้างต่ำสุด × สูงสูงสุด) ซึ่งอัปเดตทุกครั้งที่ปรับขนาด (โหมด Exact)
    // ใช้ค่าเดียวกันทุกเลย์เอาต์ที่ระบบขอ เพื่อไม่ให้บาง Launcher หยิบแบบแนวนอน (แบน) มาแสดง
    val options = LocalAppWidgetOptions.current
    val realW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).takeIf { it > 0 }?.toFloat() ?: size.width.value
    val realH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).takeIf { it > 0 }?.toFloat() ?: size.height.value
    // แบน = เตี้ยมาก หรือ กว้างกว่าสูงตั้งแต่ ~2.2 เท่าและสูงไม่เกิน 130dp → ทรง Pill แถวเดียว ไมค์อยู่ข้างๆ
    val mini = isFlatWidget(realW, realH)
    val count = if (mini) 1 else widgetItemCount(realW, realH)
    // พื้นหลังใช้รูปของรายการแรกที่มีรูป ในบรรดารายการที่แสดงอยู่จริงเท่านั้น
    val background = items.take(count).firstNotNullOfOrNull { backgrounds[it.id] }
    val colors = WidgetColors.of(dark, onPhoto = background != null)

    // แบน: Pill สูงตามสัดส่วนมาตรฐาน (กว้าง ÷ 2.6 เท่า Widget นาฬิกาของ Xiaomi) จัดกึ่งกลางในช่อง ไม่เต็มความสูงช่อง
    val pillH = flatPillHeight(realW, realH)
    // การ์ด: สูงเท่า Widget อื่นของ Launcher (HyperOS เผื่อที่ใต้ช่องไว้ให้ชื่อ) จัดกึ่งกลางช่องเหมือนนาฬิกา
    val hyperOs = isHyperOs(Build.MANUFACTURER, Build.BRAND)
    val cardH = cardHeight(realH)
    var rootModifier = GlanceModifier
        .let { if (mini) it.fillMaxWidth().height(pillH.dp) else it.fillMaxWidth().height(cardH.dp) }
        // แบนเป็นทรง Pill (มุมโค้งเต็มครึ่งความสูง) ขนาดอื่นมุม 24dp
        .cornerRadius(if (mini) (pillH / 2f).dp else 24.dp)
        .clickable(actionStartActivity(quickIntent(context)))
    rootModifier = if (background != null) {
        rootModifier.background(ImageProvider(background), ContentScale.Crop)
    } else {
        rootModifier.background(ColorProvider(colors.bg))
    }
    if (mini) {
        // 2×1: รายการ | เส้นตรงคั่น | ไมค์กึ่งกลาง (ตรงกับ Prototype)
        Box(GlanceModifier.fillMaxSize().appWidgetBackground(), contentAlignment = Alignment.Center) {
            Row(modifier = rootModifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ItemsList(context, items, count, colors, true, GlanceModifier.defaultWeight().fillMaxHeight())
                Spacer(GlanceModifier.width(8.dp))
                Box(GlanceModifier.width(1.dp).fillMaxHeight().background(ColorProvider(colors.line))) {}
                MicButton(context, colors, GlanceModifier.width(44.dp).fillMaxHeight())
            }
        }
    } else {
        // ขนาดอื่น: ข้อความเต็มกว้าง ไมค์ลอยมุมขวาล่างพร้อมเส้นโค้งรับมุม
        Box(GlanceModifier.fillMaxSize().appWidgetBackground(), contentAlignment = Alignment.Center) {
            Box(GlanceModifier.fillMaxWidth().height(cardSlotHeight(realH, hyperOs).dp), contentAlignment = Alignment.TopStart) {
                Box(modifier = rootModifier) {
                    Box(GlanceModifier.fillMaxSize().padding(12.dp)) {
                        ItemsList(context, items, count, colors, false, GlanceModifier.fillMaxSize())
                    }
                    Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                        Image(
                            provider = ImageProvider(R.drawable.widget_corner_arc),
                            contentDescription = null,
                            // ความจางอยู่ในไฟล์รูปแล้ว: tint ของ Widget ไม่สนค่าโปร่งใสของสี (เส้นจึงขาวชัดก่อนหน้านี้)
                            colorFilter = ColorFilter.tint(ColorProvider(colors.text)),
                            modifier = GlanceModifier.size(54.dp),
                        )
                    }
                    Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                        MicButton(context, colors, GlanceModifier.size(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemsList(context: Context, items: List<ItemEntity>, count: Int, colors: WidgetColors, mini: Boolean, modifier: GlanceModifier) {
    Column(modifier = modifier, verticalAlignment = if (mini) Alignment.CenterVertically else Alignment.Top) {
        if (items.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_empty),
                style = TextStyle(color = ColorProvider(colors.muted), fontSize = if (mini) 12.sp else 14.sp),
            )
        }
        items.take(count).forEach { item ->
            ItemLine(context, item, colors, mini)
            Spacer(GlanceModifier.height(2.dp))
        }
    }
}

@Composable
private fun ItemLine(context: Context, item: ItemEntity, colors: WidgetColors, mini: Boolean) {
    val done = NoteText.isDone(item.text)
    val title = NoteText.title(item.text).ifEmpty { context.getString(R.string.untitled) }
    val todo = NoteText.isTodo(item.text)
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        val modifier = GlanceModifier.defaultWeight()
        if (todo) {
            CheckBox(
                checked = done,
                onCheckedChange = actionRunCallback<ToggleTodoAction>(
                    actionParametersOf(ItemIdKey to item.id),
                ),
                text = title,
                maxLines = if (mini) 1 else 2,
                colors = CheckboxDefaults.colors(
                    checkedColor = ColorProvider(colors.primary),
                    uncheckedColor = ColorProvider(colors.primary),
                ),
                style = TextStyle(
                    color = ColorProvider(if (done) colors.muted else colors.text),
                    fontSize = if (mini) 13.sp else 14.sp,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                ),
                modifier = modifier,
            )
        } else {
            Text(
                text = title,
                maxLines = if (mini) 1 else 2,
                style = TextStyle(
                    color = ColorProvider(colors.text),
                    fontSize = if (mini) 13.sp else 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = modifier
                    .padding(vertical = if (mini) 0.dp else 6.dp, horizontal = 4.dp)
                    .clickable(actionStartActivity(quickIntent(context))),
            )
        }
        if (item.pinned && !mini) {
            // กล่องกว้างคงที่ ไม่ให้ไอคอนแย่งที่ของชื่อรายการ
            Box(modifier = GlanceModifier.width(24.dp).height(30.dp), contentAlignment = Alignment.Center) {
                Image(
                    provider = ImageProvider(R.drawable.ic_pin),
                    contentDescription = context.getString(R.string.due_pinned),
                    colorFilter = ColorFilter.tint(ColorProvider(colors.text.copy(alpha = 0.45f))),
                    modifier = GlanceModifier.size(24.dp),
                )
            }
        }
    }
}

/** แตะส่วนอื่นของ Widget → เปิดแอปที่หน้า Quick Note */
private fun quickIntent(context: Context) = Intent(context, MainActivity::class.java)
    .setAction(MainActivity.ACTION_QUICK)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** แตะแล้วเปิดแอปที่หน้า Quick Note และอัดทันที ไอคอนไมค์เปล่าสีจาง ไม่มีวงกลม (พื้นที่แตะอย่างน้อย 44–48dp ตาม [modifier]) */
@Composable
private fun MicButton(context: Context, colors: WidgetColors, modifier: GlanceModifier) {
    val recordIntent = Intent(context, MainActivity::class.java)
        .setAction(MainActivity.ACTION_RECORD)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    Box(
        modifier = modifier.clickable(actionStartActivity(recordIntent)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_mic),
            contentDescription = context.getString(R.string.widget_mic_description),
            // ความจางอยู่ในไฟล์รูป (widget_mic) เพราะ tint ไม่สนค่าโปร่งใสของสี
            colorFilter = ColorFilter.tint(ColorProvider(colors.text)),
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
