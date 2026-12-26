package com.crosspaw.app.presentation.city

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.domain.model.Tour

/** A point on the world map picture, in map units (see [WorldMap]). */
data class MapPoint(val x: Float, val y: Float)

/**
 * The cities of every tour in travel order; each holds one group of ten levels.
 * `res/raw/city_countries.txt` has the country outlines in the same order, so far for the first
 * tour only: a line is needed for every city a plane can fly to.
 */
enum class City(val tour: Tour, @DrawableRes val picture: Int, @StringRes val title: Int, val point: MapPoint) {
    LONDON(Tour.A1, R.drawable.city_london, R.string.city_london, MapPoint(2380f, 677f)),
    ROME(Tour.A1, R.drawable.city_rome, R.string.city_rome, MapPoint(2555f, 845f)),
    ISTANBUL(Tour.A1, R.drawable.city_istanbul, R.string.city_istanbul, MapPoint(2786f, 862f)),
    CAIRO(Tour.A1, R.drawable.city_cairo, R.string.city_cairo, MapPoint(2817f, 1028f)),
    NAIROBI(Tour.A1, R.drawable.city_nairobi, R.string.city_nairobi, MapPoint(2895f, 1488f)),
    DUBAI(Tour.A1, R.drawable.city_dubai, R.string.city_dubai, MapPoint(3154f, 1110f)),
    AGRA(Tour.A1, R.drawable.city_agra, R.string.city_agra, MapPoint(3472f, 1080f)),
    TOKYO(Tour.A1, R.drawable.city_tokyo, R.string.city_tokyo, MapPoint(4336f, 948f)),
    SYDNEY(Tour.A1, R.drawable.city_sydney, R.string.city_sydney, MapPoint(4497f, 1963f)),
    NEW_YORK(Tour.A1, R.drawable.city_new_york, R.string.city_new_york, MapPoint(1344f, 867f)),

    AMSTERDAM(Tour.A2, R.drawable.city_amsterdam, R.string.city_amsterdam, MapPoint(2450f, 660f)),
    BERLIN(Tour.A2, R.drawable.city_berlin, R.string.city_berlin, MapPoint(2562f, 658f)),
    BARCELONA(Tour.A2, R.drawable.city_barcelona, R.string.city_barcelona, MapPoint(2408f, 855f)),
    CAPPADOCIA(Tour.A2, R.drawable.city_cappadocia, R.string.city_cappadocia, MapPoint(2867f, 901f)),
    PARIS(Tour.A2, R.drawable.city_paris, R.string.city_paris, MapPoint(2408f, 723f)),
    BANGKOK(Tour.A2, R.drawable.city_bangkok, R.string.city_bangkok, MapPoint(3787f, 1275f)),
    BEIJING(Tour.A2, R.drawable.city_beijing, R.string.city_beijing, MapPoint(4010f, 878f)),
    SAN_FRANCISCO(Tour.A2, R.drawable.city_san_francisco, R.string.city_san_francisco, MapPoint(672f, 914f)),
    MEXICO_CITY(Tour.A2, R.drawable.city_mexico_city, R.string.city_mexico_city, MapPoint(994f, 1195f)),
    SAO_PAULO(Tour.A2, R.drawable.city_sao_paulo, R.string.city_sao_paulo, MapPoint(1728f, 1805f)),

    LISBON(Tour.B1, R.drawable.city_lisbon, R.string.city_lisbon, MapPoint(2254f, 900f)),
    VENICE(Tour.B1, R.drawable.city_venice, R.string.city_venice, MapPoint(2552f, 787f)),
    SANTORINI(Tour.B1, R.drawable.city_santorini, R.string.city_santorini, MapPoint(2736f, 937f)),
    TBILISI(Tour.B1, R.drawable.city_tbilisi, R.string.city_tbilisi, MapPoint(3007f, 850f)),
    LUXOR(Tour.B1, R.drawable.city_luxor, R.string.city_luxor, MapPoint(2836f, 1102f)),
    SINGAPORE(Tour.B1, R.drawable.city_singapore, R.string.city_singapore, MapPoint(3833f, 1450f)),
    KYOTO(Tour.B1, R.drawable.city_kyoto, R.string.city_kyoto, MapPoint(4281f, 959f)),
    MIAMI(Tour.B1, R.drawable.city_miami, R.string.city_miami, MapPoint(1257f, 1101f)),
    HAVANA(Tour.B1, R.drawable.city_havana, R.string.city_havana, MapPoint(1226f, 1142f)),
    LIMA(Tour.B1, R.drawable.city_lima, R.string.city_lima, MapPoint(1302f, 1639f)),

    STOCKHOLM(Tour.B2, R.drawable.city_stockholm, R.string.city_stockholm, MapPoint(2632f, 524f)),
    EDINBURGH(Tour.B2, R.drawable.city_edinburgh, R.string.city_edinburgh, MapPoint(2338f, 591f)),
    BUDAPEST(Tour.B2, R.drawable.city_budapest, R.string.city_budapest, MapPoint(2646f, 750f)),
    ATHENS(Tour.B2, R.drawable.city_athens, R.string.city_athens, MapPoint(2712f, 911f)),
    CASABLANCA(Tour.B2, R.drawable.city_casablanca, R.string.city_casablanca, MapPoint(2274f, 981f)),
    MUMBAI(Tour.B2, R.drawable.city_mumbai, R.string.city_mumbai, MapPoint(3401f, 1201f)),
    BALI(Tour.B2, R.drawable.city_bali, R.string.city_bali, MapPoint(3993f, 1588f)),
    HONG_KONG(Tour.B2, R.drawable.city_hong_kong, R.string.city_hong_kong, MapPoint(3979f, 1151f)),
    TORONTO(Tour.B2, R.drawable.city_toronto, R.string.city_toronto, MapPoint(1268f, 816f)),
    BUENOS_AIRES(Tour.B2, R.drawable.city_buenos_aires, R.string.city_buenos_aires, MapPoint(1562f, 1974f)),

    REYKJAVIK(Tour.C1, R.drawable.city_reykjavik, R.string.city_reykjavik, MapPoint(2086f, 417f)),
    OSLO(Tour.C1, R.drawable.city_oslo, R.string.city_oslo, MapPoint(2530f, 510f)),
    SEVILLE(Tour.C1, R.drawable.city_seville, R.string.city_seville, MapPoint(2296f, 919f)),
    AMALFI(Tour.C1, R.drawable.city_amalfi, R.string.city_amalfi, MapPoint(2584f, 868f)),
    KATHMANDU(Tour.C1, R.drawable.city_kathmandu, R.string.city_kathmandu, MapPoint(3574f, 1072f)),
    ANGKOR(Tour.C1, R.drawable.city_angkor, R.string.city_angkor, MapPoint(3835f, 1281f)),
    SEOUL(Tour.C1, R.drawable.city_seoul, R.string.city_seoul, MapPoint(4158f, 917f)),
    AUCKLAND(Tour.C1, R.drawable.city_auckland, R.string.city_auckland, MapPoint(4827f, 2011f)),
    CHICHEN_ITZA(Tour.C1, R.drawable.city_chichen_itza, R.string.city_chichen_itza, MapPoint(1140f, 1176f)),
    CARTAGENA(Tour.C1, R.drawable.city_cartagena, R.string.city_cartagena, MapPoint(1323f, 1324f)),

    BRUSSELS(Tour.C2, R.drawable.city_brussels, R.string.city_brussels, MapPoint(2436f, 690f)),
    DUBLIN(Tour.C2, R.drawable.city_dublin, R.string.city_dublin, MapPoint(2296f, 643f)),
    MILAN(Tour.C2, R.drawable.city_milan, R.string.city_milan, MapPoint(2506f, 785f)),
    PRAGUE(Tour.C2, R.drawable.city_prague, R.string.city_prague, MapPoint(2582f, 705f)),
    TUNIS(Tour.C2, R.drawable.city_tunis, R.string.city_tunis, MapPoint(2523f, 930f)),
    KUWAIT_CITY(Tour.C2, R.drawable.city_kuwait_city, R.string.city_kuwait_city, MapPoint(3052f, 1046f)),
    PHUKET(Tour.C2, R.drawable.city_phuket, R.string.city_phuket, MapPoint(3758f, 1358f)),
    KUALA_LUMPUR(Tour.C2, R.drawable.city_kuala_lumpur, R.string.city_kuala_lumpur, MapPoint(3804f, 1426f)),
    LOS_ANGELES(Tour.C2, R.drawable.city_los_angeles, R.string.city_los_angeles, MapPoint(728f, 975f)),
    BOGOTA(Tour.C2, R.drawable.city_bogota, R.string.city_bogota, MapPoint(1344f, 1404f)),
    ;

    /** Position in its tour, from 0. */
    val stop: Int get() = ordinal % MapProgress.WORLD_COUNT

    companion object {
        /** The city whose card holds the level with this file id. */
        fun ofLevel(levelId: Int): City {
            val tour = Tour.ofLevel(levelId)
            return tour.cities[MapProgress.worldOf(levelId - tour.levelId(0))]
        }
    }
}

/** The ten cities of a tour in travel order. */
val Tour.cities: List<City> get() = City.entries.subList(ordinal * MapProgress.WORLD_COUNT, (ordinal + 1) * MapProgress.WORLD_COUNT)

/** The map picture, cut into tiles so that no single bitmap is larger than a phone can draw. */
object WorldMap {
    const val WIDTH = 5040f
    const val HEIGHT = 2368f
    const val COLUMNS = 5
    const val TILE_WIDTH = WIDTH / COLUMNS

    /** Tiles row by row, west to east. */
    val tiles = listOf(
        listOf(R.drawable.world_map_00, R.drawable.world_map_01, R.drawable.world_map_02, R.drawable.world_map_03, R.drawable.world_map_04),
        listOf(R.drawable.world_map_10, R.drawable.world_map_11, R.drawable.world_map_12, R.drawable.world_map_13, R.drawable.world_map_14),
    )
    val TILE_HEIGHT = HEIGHT / tiles.size
}
