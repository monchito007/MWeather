package com.monchito007.mweather.ui.widget

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.monchito007.mweather.MainActivity
import com.monchito007.mweather.ui.weather.sky.skyPalette

/** What fits in each size, and where the sun or the moon goes so that no text is on it (in dp). */
enum class WidgetLayout(val sunFromEnd: Float, val sunFromTop: Float) {
    /** Only the temperature and the city. */
    TINY(30f, 30f),
    SQUARE(42f, 48f),
    LINE(134f, 38f),
    HOURS(134f, 42f),
    FULL(78f, 78f);

    companion object {
        fun forSize(size: DpSize): WidgetLayout = when {
            size.width < 220.dp -> if (size.height < 110.dp) TINY else SQUARE
            size.height < 140.dp -> LINE
            size.height < FULL_HEIGHT -> HOURS
            else -> FULL
        }
    }
}

/** With less than this, no two days fit below the hours. */
private val FULL_HEIGHT = 300.dp

/** Height of all of [WidgetLayout.FULL] but the rows of the days, and of each one of them. */
private val FULL_FIXED_HEIGHT = 238.dp
private val DAY_ROW_HEIGHT = 26.dp

/** How many days fit in a [WidgetLayout.FULL] widget of this height. */
fun daysThatFit(height: Dp): Int = ((height - FULL_FIXED_HEIGHT) / DAY_ROW_HEIGHT).toInt().coerceIn(0, 6)

/** How many hours fit in this width without cutting them. */
fun hoursThatFit(width: Dp): Int = ((width - 16.dp) / 50.dp).toInt().coerceIn(3, 6)

private val CORNER = 24.dp

/** Whether the phone's text is so large that some lines have to go to fit the rest. */
@Composable
private fun isTextLarge(): Boolean = LocalContext.current.resources.configuration.fontScale > 1.1f

private val White = ColorProvider(Color.White)
private val BoxColor = ColorProvider(Color(0xFF0E1420).copy(alpha = 0.5f))

@Composable
fun WidgetContent(model: WidgetUiModel?, noDataText: String) {
    val size = LocalSize.current
    val base = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(CORNER)
        .clickable(actionStartActivity<MainActivity>())
    if (model == null) {
        Box(modifier = base.background(Color(0xFF2467AD)).padding(16.dp), contentAlignment = Alignment.Center) {
            WidgetText(noDataText, 14.sp, maxLines = 3)
        }
        return
    }

    val context = LocalContext.current
    val layout = WidgetLayout.forSize(size)
    val sky = remember(model.scene, size) {
        widgetSky(context, model.scene, size.width.value, size.height.value, layout, CORNER.value)
    }
    // Without the picture, the plain colour of that sky
    val background = if (sky == null) base.background(skyPalette(model.scene, darkTheme = true).top) else base
    Box(modifier = background) {
        if (sky != null) {
            Image(ImageProvider(sky), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        }
        when (layout) {
            WidgetLayout.TINY -> Tiny(model)
            WidgetLayout.SQUARE -> Square(model)
            WidgetLayout.LINE -> Line(model, size)
            WidgetLayout.HOURS -> Hours(model, size)
            WidgetLayout.FULL -> Full(model, size)
        }
    }
}

@Composable
private fun Tiny(model: WidgetUiModel) {
    Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Temperature(model, 32.sp)
        WidgetText(model.locationName, 12.sp, FontWeight.Bold)
    }
}

@Composable
private fun Square(model: WidgetUiModel) {
    Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
        WidgetText(model.locationName, 14.sp, FontWeight.Bold)
        Spacer(modifier = GlanceModifier.defaultWeight())
        val isLarge = isTextLarge()
        Temperature(model, if (isLarge) 34.sp else 42.sp)
        WidgetText(model.description, 14.sp, FontWeight.Medium, maxLines = if (isLarge) 1 else 2)
        WidgetText(model.highLow, 13.sp)
    }
}

@Composable
private fun Line(model: WidgetUiModel, size: DpSize) {
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { Summary(model, model.rainChance.ifEmpty { model.updated }, size) }
}

@Composable
private fun Hours(model: WidgetUiModel, size: DpSize) {
    Column(modifier = GlanceModifier.fillMaxSize().padding(8.dp)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) { Summary(model, model.updated, size, descriptionLines = if (isTextLarge()) 1 else 2) }
        HoursBox(model, size)
    }
}

@Composable
private fun Full(model: WidgetUiModel, size: DpSize) {
    Column(modifier = GlanceModifier.fillMaxSize().padding(8.dp)) {
        Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetText(model.locationName, 14.sp, FontWeight.Bold, modifier = GlanceModifier.defaultWeight())
                WidgetText(model.updated, 12.sp)
            }
            Temperature(model, 48.sp)
            WidgetText("${model.description} · ${model.highLow}", 14.sp, FontWeight.Medium)
        }
        HoursBox(model, size)
        Spacer(modifier = GlanceModifier.height(8.dp))
        val days = model.days.take(daysThatFit(size.height))
        if (days.isNotEmpty()) {
            Column(modifier = GlanceModifier.fillMaxWidth().background(BoxColor).cornerRadius(16.dp).padding(horizontal = 12.dp, vertical = 5.dp)) {
                // What the row has besides the bar, and the paddings around it
                val barWidth = size.width - 208.dp
                days.forEach { day -> DayRow(day, barWidth) }
            }
        }
    }
}

/** Temperature, city and conditions, and at the other end the high and low over [detail]. */
@Composable
private fun RowScope.Summary(model: WidgetUiModel, detail: String, size: DpSize, descriptionLines: Int = 2) {
    Temperature(model, 40.sp)
    Spacer(modifier = GlanceModifier.width(8.dp))
    // Only as wide as the space before the sun: long descriptions go on in a second line
    val room = size.width - if (isTextLarge()) 240.dp else 260.dp
    Column(modifier = GlanceModifier.width(room.coerceIn(80.dp, 160.dp))) {
        WidgetText(model.locationName, 14.sp, FontWeight.Bold)
        WidgetText(model.description, 13.sp, maxLines = descriptionLines)
    }
    Spacer(modifier = GlanceModifier.defaultWeight())
    Column(horizontalAlignment = Alignment.End) {
        WidgetText(model.highLow, 13.sp)
        if (detail.isNotEmpty()) WidgetText(detail, 12.sp)
    }
}

@Composable
private fun HoursBox(model: WidgetUiModel, size: DpSize) {
    if (model.hours.isEmpty()) return
    Row(modifier = GlanceModifier.fillMaxWidth().background(BoxColor).cornerRadius(16.dp).padding(horizontal = 4.dp, vertical = 6.dp)) {
        model.hours.take(hoursThatFit(size.width)).forEach { hour ->
            Column(modifier = GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                WidgetText(hour.label, 12.sp)
                WeatherIcon(hour.icon, 26.dp)
                WidgetText(hour.temperature, 13.sp, FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DayRow(day: WidgetDay, barWidth: Dp) {
    Row(modifier = GlanceModifier.fillMaxWidth().height(DAY_ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        WidgetText(day.label, 13.sp, modifier = GlanceModifier.width(44.dp))
        WeatherIcon(day.icon, 24.dp)
        WidgetText(day.minTemp, 13.sp, align = TextAlign.End, modifier = GlanceModifier.width(36.dp))
        Spacer(modifier = GlanceModifier.width(10.dp))
        if (day.from != null && day.to != null && barWidth > 20.dp) {
            val bar = remember(day.from, day.to, barWidth) { widgetRangeBar(day.from, day.to, barWidth.value) }
            Image(ImageProvider(bar), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.defaultWeight().height(5.dp))
        } else {
            Spacer(modifier = GlanceModifier.defaultWeight())
        }
        WidgetText(day.maxTemp, 13.sp, FontWeight.Bold, align = TextAlign.End, modifier = GlanceModifier.width(38.dp))
    }
}

@Composable
private fun WeatherIcon(icon: WidgetIcon, size: Dp) {
    val bitmap: Bitmap = remember(icon, size) { widgetIcon(icon, size.value) }
    Image(ImageProvider(bitmap), contentDescription = icon.description, modifier = GlanceModifier.size(size))
}

@Composable
private fun Temperature(model: WidgetUiModel, size: TextUnit) = Text(
    text = model.temperature,
    maxLines = 1,
    style = TextStyle(color = White, fontSize = size, fontFamily = FontFamily("sans-serif-light"))
)

@Composable
private fun WidgetText(
    text: String,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
    modifier: GlanceModifier = GlanceModifier
) = Text(
    text = text,
    maxLines = maxLines,
    style = TextStyle(color = White, fontSize = size, fontWeight = weight, textAlign = align),
    modifier = modifier
)
