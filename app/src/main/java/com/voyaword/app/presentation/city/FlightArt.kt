package com.voyaword.app.presentation.city

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.voyaword.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlin.math.floor

/** A map tile; [column] may lie outside the map, because the map repeats sideways. */
class PlacedTile(val column: Int, val row: Int, val bitmap: Bitmap)

/** Pictures and outlines one flight needs. */
class FlightArt(
    val tiles: List<PlacedTile>,
    /** Outlines of the countries already stamped, and of the one the plane flies to. */
    val stamped: List<Path>,
    val target: Path,
    /** Round city pictures of the tour; cities not reached yet are gray. */
    val cities: List<ImageBitmap>,
    /** Kept so the picture on the arrival card is already decoded when the card is first drawn. */
    val arrival: Drawable?,
)

private const val PIN_PICTURE = 160
private const val SAMPLES = 40

/** The art of the flight between two cities on a screen of this size; null until it is loaded. */
@Composable
fun rememberFlightArt(from: City, to: City, width: Dp, height: Dp): FlightArt? {
    val context = LocalContext.current
    val art by produceState<FlightArt?>(null, from, to, width, height) {
        val u = DesignUnits.fit(width, height)
        value = loadFlightArt(context, from, to, FlightTimeline(from.point, to.point), width / u(1), height / u(1))
    }
    return art
}

/** Decodes only the map tiles the camera passes over, away from the main thread. */
internal suspend fun loadFlightArt(context: Context, from: City, to: City, timeline: FlightTimeline, widthUnits: Float, heightUnits: Float): FlightArt =
    withContext(Dispatchers.IO) {
        coroutineScope {
            val tiles = visibleTiles(timeline, widthUnits, heightUnits).map { (column, row) ->
                async { PlacedTile(column, row, decode(context, WorldMap.tiles[row][column.mod(WorldMap.COLUMNS)], hardware = true)) }
            }
            val cities = to.tour.cities.map { async { roundPicture(context, it, gray = it > to) } }
            val outlines = context.resources.openRawResource(R.raw.city_countries).bufferedReader().useLines { it.toList() }
            fun outline(city: City) = PathParser().parsePathString(outlines[city.ordinal]).toPath()
            FlightArt(
                tiles = tiles.awaitAll(),
                stamped = to.tour.cities.filter { it <= from }.map(::outline),
                target = outline(to),
                cities = cities.awaitAll(),
                arrival = context.getDrawable(to.picture),
            )
        }
    }

/** Column and row of every tile seen at some moment of the flight. */
internal fun visibleTiles(timeline: FlightTimeline, widthUnits: Float, heightUnits: Float): Set<Pair<Int, Int>> = buildSet {
    val margin = (heightUnits - DesignUnits.HEIGHT) / 2
    for (i in 0..SAMPLES) {
        val f = timeline.at(timeline.totalMs * i / SAMPLES)
        val left = f.camera.x - widthUnits / 2 / f.zoom
        val top = f.camera.y - (f.cameraY + margin) / f.zoom
        val columns = floor(left / WorldMap.TILE_WIDTH).toInt()..floor((left + widthUnits / f.zoom) / WorldMap.TILE_WIDTH).toInt()
        val rows = floor(top / WorldMap.TILE_HEIGHT).toInt()..floor((top + heightUnits / f.zoom) / WorldMap.TILE_HEIGHT).toInt()
        for (c in columns) for (r in rows) if (r in WorldMap.tiles.indices) add(c to r)
    }
}

internal fun decode(context: Context, id: Int, hardware: Boolean = false, sample: Int = 1): Bitmap {
    val options = BitmapFactory.Options().apply {
        inScaled = false
        inSampleSize = sample
        if (hardware && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) inPreferredConfig = Bitmap.Config.HARDWARE
    }
    return requireNotNull(BitmapFactory.decodeResource(context.resources, id, options)) { "Picture could not be read" }
}

internal fun roundPicture(context: Context, city: City, gray: Boolean): ImageBitmap {
    val source = decode(context, city.picture, sample = 2)
    val result = Bitmap.createBitmap(PIN_PICTURE, PIN_PICTURE, Bitmap.Config.ARGB_8888)
    val scale = PIN_PICTURE.toFloat() / source.height
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate((PIN_PICTURE - source.width * scale) / 2, 0f)
            })
        }
        if (gray) {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            alpha = 128
        }
    }
    Canvas(result).drawCircle(PIN_PICTURE / 2f, PIN_PICTURE / 2f, PIN_PICTURE / 2f, paint)
    return result.asImageBitmap()
}
