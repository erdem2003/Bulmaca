package com.crosspaw.app.presentation.map

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.crosspaw.app.R

/** A point on the map in map units: the map is always [MapWorld.MAP_WIDTH] units wide. */
data class MapPoint(val x: Float, val y: Float)

/** Blank signboard in the world art; the level number is drawn on it. [small] has room for the number only. */
data class MapSign(val center: MapPoint, val rotation: Float, val small: Boolean = false)

/**
 * The ten worlds of the level map, first world (levels 1-10) first. Positions were measured on
 * the art (Figma 03 · Ana Ekran, "Dünyalar haritası · 100 bölüm") and are in map units from the
 * top left of the world.
 *
 * @property background shown while the picture is loading.
 * @property spots level button centers, lowest level first.
 */
enum class MapWorld(
    @DrawableRes val art: Int,
    @StringRes val title: Int,
    val background: Color,
    val height: Float,
    val sign: MapSign?,
    val spots: List<MapPoint>,
) {
    VILLAGE(
        R.drawable.world_village, R.string.world_village, Color(0xFFAECE27), 812f,
        null,
        listOf(
            MapPoint(314.8f, 648.4f), MapPoint(228.5f, 565.3f), MapPoint(91.8f, 545.5f), MapPoint(143.9f, 470.8f), MapPoint(278.2f, 436f),
            MapPoint(282.3f, 338f), MapPoint(176f, 255.3f), MapPoint(65.4f, 189f), MapPoint(185.4f, 137.6f), MapPoint(310f, 85.8f),
        ),
    ),
    AUTUMN(
        R.drawable.world_autumn, R.string.world_autumn, Color(0xFFF2A93B), 645f,
        MapSign(MapPoint(165.6f, 55.8f), 0f, small = true),
        listOf(
            MapPoint(223.2f, 590.6f), MapPoint(306f, 551f), MapPoint(216f, 510.7f), MapPoint(104.4f, 513.2f), MapPoint(72f, 442.2f),
            MapPoint(187.2f, 298.9f), MapPoint(300.6f, 266.5f), MapPoint(216f, 196.3f), MapPoint(97.2f, 196.3f), MapPoint(108f, 109.8f),
        ),
    ),
    TROPIC(
        R.drawable.world_tropic, R.string.world_tropic, Color(0xFF98D453), 645f,
        MapSign(MapPoint(167.4f, 43.2f), -3f, small = true),
        listOf(
            MapPoint(223.2f, 594.2f), MapPoint(307.8f, 543.8f), MapPoint(201.6f, 503.1f), MapPoint(90f, 502.4f), MapPoint(75.6f, 425f),
            MapPoint(187.2f, 284.5f), MapPoint(306f, 237.7f), MapPoint(201.6f, 183.7f), MapPoint(86.4f, 181.9f), MapPoint(118.8f, 99f),
        ),
    ),
    CANDY(
        R.drawable.world_candy, R.string.world_candy, Color(0xFFFFB3BB), 645f,
        MapSign(MapPoint(160.6f, 55.1f), -3f),
        listOf(
            MapPoint(216f, 585.2f), MapPoint(304.2f, 547.4f), MapPoint(201.6f, 497.7f), MapPoint(90f, 497f), MapPoint(75.6f, 425.7f),
            MapPoint(183.6f, 298.9f), MapPoint(302.4f, 248.5f), MapPoint(201.6f, 200.6f), MapPoint(90f, 199.9f), MapPoint(118.8f, 117f),
        ),
    ),
    DESERT(
        R.drawable.world_desert, R.string.world_desert, Color(0xFFF7CF7D), 640f,
        MapSign(MapPoint(231.5f, 51.5f), -4f),
        listOf(
            MapPoint(285.8f, 585.6f), MapPoint(226.4f, 515.5f), MapPoint(111.2f, 506.5f), MapPoint(80.3f, 426.5f), MapPoint(191.2f, 393.1f),
            MapPoint(276.8f, 293.4f), MapPoint(160.6f, 245.1f), MapPoint(80.6f, 167f), MapPoint(191.5f, 126.7f), MapPoint(294.5f, 71.3f),
        ),
    ),
    VOLCANO(
        R.drawable.world_volcano, R.string.world_volcano, Color(0xFF5B3838), 645f,
        MapSign(MapPoint(181.8f, 51.5f), 0f, small = true),
        listOf(
            MapPoint(216f, 585.2f), MapPoint(307.8f, 547.4f), MapPoint(194.4f, 501.3f), MapPoint(90f, 500.6f), MapPoint(73.8f, 428.6f),
            MapPoint(190.8f, 293.5f), MapPoint(304.2f, 244.9f), MapPoint(194.4f, 193.8f), MapPoint(90f, 192.7f), MapPoint(122.4f, 104.4f),
        ),
    ),
    ICE(
        R.drawable.world_ice, R.string.world_ice, Color(0xFFD6EAF6), 640f,
        MapSign(MapPoint(229.3f, 46.8f), -5f),
        listOf(
            MapPoint(291.6f, 583.1f), MapPoint(239.4f, 509.7f), MapPoint(119.9f, 498.5f), MapPoint(77.8f, 429.1f), MapPoint(185.4f, 394.9f),
            MapPoint(296.3f, 354.6f), MapPoint(153f, 227.9f), MapPoint(76f, 156.9f), MapPoint(187.2f, 121.3f), MapPoint(292.7f, 74.2f),
        ),
    ),
    CAVE(
        R.drawable.world_cave, R.string.world_cave, Color(0xFF5A4F78), 640f,
        MapSign(MapPoint(220f, 55.8f), -5f),
        listOf(
            MapPoint(286.6f, 576.6f), MapPoint(213.1f, 514f), MapPoint(101.9f, 493.5f), MapPoint(83.5f, 413.2f), MapPoint(189.4f, 381.6f),
            MapPoint(287.3f, 339.8f), MapPoint(139.7f, 241.9f), MapPoint(74.2f, 178.9f), MapPoint(173.5f, 133.9f), MapPoint(279.7f, 95.7f),
        ),
    ),
    SEA(
        R.drawable.world_sea, R.string.world_sea, Color(0xFF3A9FB0), 645f,
        MapSign(MapPoint(145.8f, 66.6f), -3f, small = true),
        listOf(
            MapPoint(216f, 592.4f), MapPoint(316.8f, 540.2f), MapPoint(201.6f, 472.5f), MapPoint(82.8f, 470f), MapPoint(41.4f, 407f),
            MapPoint(277.2f, 347.5f), MapPoint(318.6f, 284.5f), MapPoint(194.4f, 225.1f), MapPoint(75.6f, 221.5f), MapPoint(104.4f, 120.6f),
        ),
    ),
    SKY(
        R.drawable.world_sky, R.string.world_sky, Color(0xFFABA6FA), 715f,
        null,
        listOf(
            MapPoint(234f, 656f), MapPoint(317.9f, 613.8f), MapPoint(172.8f, 586.8f), MapPoint(42.5f, 551.9f), MapPoint(169.2f, 517.7f),
            MapPoint(317.9f, 483.5f), MapPoint(230.4f, 448.9f), MapPoint(118.8f, 351f), MapPoint(42.5f, 284.4f), MapPoint(144f, 218.5f),
        ),
    );

    companion object {
        const val MAP_WIDTH = 360f
    }
}
