package com.opencardiag.ui.car

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.opencardiag.R

/** How sure we are that a car of this build year answers generic OBD-II. */
enum class Compatibility { STANDARD, LIKELY, UNSUPPORTED }

/** Build-year ranges the picker offers; which ones depends on the brand's market. */
enum class YearBand(
    @StringRes val label: Int,
) {
    FROM_2008(R.string.year_from_2008),
    FROM_2001(R.string.year_from_2001),
    FROM_2001_TO_2007(R.string.year_2001_2007),
    BEFORE_2001(R.string.year_before_2001),
}

data class YearOption(
    val band: YearBand,
    val compatibility: Compatibility,
    @StringRes val note: Int,
)

/**
 * Where generic OBD-II became law for a brand's cars. Europe: EOBD for petrol cars from 2001. Japan and Korea:
 * export models mostly had it from 2001, home-market models only from about 2008.
 */
enum class Market(
    val years: List<YearOption>,
) {
    EUROPE(
        listOf(
            YearOption(YearBand.FROM_2001, Compatibility.STANDARD, R.string.year_note_eobd),
            YearOption(YearBand.BEFORE_2001, Compatibility.UNSUPPORTED, R.string.year_note_maker_protocol),
        ),
    ),
    ASIA(
        listOf(
            YearOption(YearBand.FROM_2008, Compatibility.STANDARD, R.string.year_note_all_models),
            YearOption(YearBand.FROM_2001_TO_2007, Compatibility.LIKELY, R.string.year_note_export_models),
            YearOption(YearBand.BEFORE_2001, Compatibility.UNSUPPORTED, R.string.year_note_too_old),
        ),
    ),

    /** Iranian cars: no year step; the user names the engine ECU instead (or leaves it to detection). */
    IRAN(emptyList()),
}

/** Who took a car photo, for the attribution its licence asks for. */
data class PhotoCredit(
    val author: String,
    val license: String,
    val source: String,
)

data class CarModel(
    val id: String,
    @StringRes val name: Int,
    @DrawableRes val photo: Int,
    val credit: PhotoCredit,
    /** Iranian cars: the [com.opencardiag.core.obd.vehicle.IranianEcuCatalog] profiles this model is fitted with. */
    val ecuIds: List<String> = emptyList(),
)

data class CarBrand(
    val id: String,
    @StringRes val name: Int,
    @DrawableRes val logo: Int,
    val market: Market,
    val models: List<CarModel>,
    /** Set when the logo's licence asks for attribution. */
    val logoCredit: PhotoCredit? = null,
)

/**
 * What the user picked: a model and its build year (foreign cars) or its engine ECU (Iranian cars; null = detect
 * automatically).
 */
data class CarChoice(
    val brandId: String,
    val modelId: String,
    val year: YearBand? = null,
    val ecuProfileId: String? = null,
)

/**
 * The cars the picker offers: Iranian brands first, then brands whose cars use standard OBD-II, so the generic
 * protocol search works on them. A foreign car's choice only names it and warns about build years that predate
 * OBD-II; an Iranian car's choice may also name the ECU profile to try first.
 * Photos: Wikimedia Commons, resized. Logos: Simple Icons (CC0) and Wikimedia Commons; trademarks belong to their
 * owners.
 */
object CarCatalog {
    internal const val COMMONS = "https://commons.wikimedia.org/wiki/File:"
    internal const val BY_SA_4 = "CC BY-SA 4.0"
    internal const val BY_SA_3 = "CC BY-SA 3.0"
    internal const val BY_SA_3_DE = "CC BY-SA 3.0 DE"
    private const val CC0 = "CC0"

    internal fun credit(
        author: String,
        license: String,
        file: String,
    ) = PhotoCredit(author, license, COMMONS + file)

    val brands: List<CarBrand> by lazy { IranianCars.brands + standardBrands }

    private val standardBrands: List<CarBrand> =
        listOf(
            CarBrand(
                "toyota",
                R.string.brand_toyota,
                R.drawable.brand_toyota,
                Market.ASIA,
                listOf(
                    CarModel(
                        "corolla",
                        R.string.model_toyota_corolla,
                        R.drawable.car_toyota_corolla,
                        credit("Alexander Migl", BY_SA_4, "Toyota_Corolla_Hybrid_(E210)_IMG_4338.jpg"),
                    ),
                    CarModel(
                        "camry",
                        R.string.model_toyota_camry,
                        R.drawable.car_toyota_camry,
                        credit("EurovisionNim", BY_SA_4, "2018_Toyota_Camry_(ASV70R)_Ascent_sedan_(2018-08-27)_01.jpg"),
                    ),
                    CarModel(
                        "rav4",
                        R.string.model_toyota_rav4,
                        R.drawable.car_toyota_rav4,
                        credit(
                            "Mr.choppers",
                            BY_SA_4,
                            "2024_Toyota_RAV4_Prime_XSE_Premium_in_Silver_Sky_with_Midnight_Black_roof,_front_left.jpg",
                        ),
                    ),
                    CarModel(
                        "prado",
                        R.string.model_toyota_prado,
                        R.drawable.car_toyota_prado,
                        credit(
                            "Mr.choppers",
                            BY_SA_4,
                            "2024_Toyota_Land_Cruiser_250_VX_in_Platinum_White_Pearl_Mica,_front_left.jpg",
                        ),
                    ),
                ),
            ),
            CarBrand(
                "hyundai",
                R.string.brand_hyundai,
                R.drawable.brand_hyundai,
                Market.ASIA,
                listOf(
                    CarModel(
                        "elantra",
                        R.string.model_hyundai_elantra,
                        R.drawable.car_hyundai_elantra,
                        credit("Cutlass", CC0, "2023_Hyundai_Elantra_Limited_in_Silver,_front_left,_04-04-2026.jpg"),
                    ),
                    CarModel(
                        "sonata",
                        R.string.model_hyundai_sonata,
                        R.drawable.car_hyundai_sonata,
                        credit("MercurySable99", BY_SA_4, "2024_Hyundai_Sonata_SEL,_front_right.jpg"),
                    ),
                    CarModel(
                        "tucson",
                        R.string.model_hyundai_tucson,
                        R.drawable.car_hyundai_tucson,
                        credit("M 93", BY_SA_3_DE, "Hyundai_Tucson_1.6_T-GDI_PHEV_Prime_(IV)_–_f_05072025.jpg"),
                    ),
                    CarModel(
                        "santa_fe",
                        R.string.model_hyundai_santa_fe,
                        R.drawable.car_hyundai_santa_fe,
                        credit(
                            "Elise240SX",
                            BY_SA_4,
                            "2024_Hyundai_Santa_Fe_Luxury_AWD_in_Hampton_Grey,_front_left,_2024-06-30.jpg",
                        ),
                    ),
                ),
            ),
            CarBrand(
                "kia",
                R.string.brand_kia,
                R.drawable.brand_kia,
                Market.ASIA,
                listOf(
                    CarModel(
                        "cerato",
                        R.string.model_kia_cerato,
                        R.drawable.car_kia_cerato,
                        credit("Damian B Oh", BY_SA_4, "Kia_K3_BD_FL_Snow_White_Pearl_(13)_(cropped).jpg"),
                    ),
                    CarModel(
                        "sportage",
                        R.string.model_kia_sportage,
                        R.drawable.car_kia_sportage,
                        credit("LuvsMG481", BY_SA_4, "2025_Kia_Sportage_S_front_only.jpg"),
                    ),
                    CarModel(
                        "sorento",
                        R.string.model_kia_sorento,
                        R.drawable.car_kia_sorento,
                        credit(
                            "Kevauto",
                            BY_SA_4,
                            "2024_Kia_Sorento_X-Line_SX_Prestige_(facelift),_front_12.20.24.jpg",
                        ),
                    ),
                    CarModel(
                        "rio",
                        R.string.model_kia_rio,
                        R.drawable.car_kia_rio,
                        credit("Vauxford", BY_SA_4, "2021_Kia_Rio_3_MHEV_facelift_1.0.jpg"),
                    ),
                ),
            ),
            CarBrand(
                "nissan",
                R.string.brand_nissan,
                R.drawable.brand_nissan,
                Market.ASIA,
                listOf(
                    CarModel(
                        "maxima",
                        R.string.model_nissan_maxima,
                        R.drawable.car_nissan_maxima,
                        credit("Mr.choppers", BY_SA_3, "2021_Nissan_Maxima_SR_in_Pearl_White,_front_left.jpg"),
                    ),
                    CarModel(
                        "juke",
                        R.string.model_nissan_juke,
                        R.drawable.car_nissan_juke,
                        credit("Alexander Migl", BY_SA_4, "Nissan_Juke_(F16)_IMG_4903.jpg"),
                    ),
                    CarModel(
                        "qashqai",
                        R.string.model_nissan_qashqai,
                        R.drawable.car_nissan_qashqai,
                        credit("Alexander-93", BY_SA_4, "2024_Nissan_Qashqai_e-Power_IMG_2187.jpg"),
                    ),
                ),
            ),
            CarBrand(
                "mazda",
                R.string.brand_mazda,
                R.drawable.brand_mazda,
                Market.ASIA,
                listOf(
                    CarModel(
                        "mazda3",
                        R.string.model_mazda_3,
                        R.drawable.car_mazda_3,
                        credit("TTTNIS", CC0, "Mazda3_SKYACTIV-G.jpg"),
                    ),
                    CarModel(
                        "mazda6",
                        R.string.model_mazda_6,
                        R.drawable.car_mazda_6,
                        credit("Vauxford", BY_SA_4, "2018_Mazda6_Sport_NAV+_Diesel_2.2_Front.jpg"),
                    ),
                    CarModel(
                        "cx5",
                        R.string.model_mazda_cx5,
                        R.drawable.car_mazda_cx5,
                        credit(
                            "Mr.choppers",
                            BY_SA_3,
                            "2024_Mazda_CX-5_2.5_S_Select_in_Platinum_Quartz_Metallic,_front_right.jpg",
                        ),
                    ),
                ),
            ),
            CarBrand(
                "renault",
                R.string.brand_renault,
                R.drawable.brand_renault,
                Market.EUROPE,
                listOf(
                    CarModel(
                        "megane",
                        R.string.model_renault_megane,
                        R.drawable.car_renault_megane,
                        credit("Vauxford", BY_SA_4, "2017_Renault_Megane_Dynamique_S_NAV_DC_1.5_Front.jpg"),
                    ),
                    CarModel(
                        "sandero",
                        R.string.model_renault_sandero,
                        R.drawable.car_renault_sandero,
                        credit("Alexander-93", BY_SA_4, "2023_Dacia_Sandero_III_DSC_6012.jpg"),
                    ),
                    CarModel(
                        "duster",
                        R.string.model_renault_duster,
                        R.drawable.car_renault_duster,
                        credit("M 93", BY_SA_3_DE, "Dacia_Duster_TCe_130_Extreme_(III)_–_f_13102024.jpg"),
                    ),
                ),
            ),
            CarBrand(
                "mercedes",
                R.string.brand_mercedes,
                R.drawable.brand_mercedes,
                Market.EUROPE,
                listOf(
                    CarModel(
                        "c_class",
                        R.string.model_mercedes_c_class,
                        R.drawable.car_mercedes_c_class,
                        credit("Alexander Migl", BY_SA_4, "Mercedes-Benz_W206_IMG_6380.jpg"),
                    ),
                    CarModel(
                        "e_class",
                        R.string.model_mercedes_e_class,
                        R.drawable.car_mercedes_e_class,
                        credit("Alexander-93", BY_SA_4, "Mercedes-Benz_W214_1X7A1841.jpg"),
                    ),
                    CarModel(
                        "glc",
                        R.string.model_mercedes_glc,
                        R.drawable.car_mercedes_glc,
                        credit("Alexander Migl", BY_SA_4, "Mercedes-Benz_X254_1X7A6343.jpg"),
                    ),
                ),
            ),
            CarBrand(
                "bmw",
                R.string.brand_bmw,
                R.drawable.brand_bmw,
                Market.EUROPE,
                listOf(
                    CarModel(
                        "series3",
                        R.string.model_bmw_3_series,
                        R.drawable.car_bmw_3_series,
                        credit("Alexander-93", BY_SA_4, "BMW_G20_(2022)_IMG_7316_(2).jpg"),
                    ),
                    CarModel(
                        "series5",
                        R.string.model_bmw_5_series,
                        R.drawable.car_bmw_5_series,
                        credit("Alexander-93", BY_SA_4, "BMW_G60_520i_1X7A2443.jpg"),
                    ),
                    CarModel(
                        "x3",
                        R.string.model_bmw_x3,
                        R.drawable.car_bmw_x3,
                        credit("Alexander-93", BY_SA_4, "BMW_G45_20_IMG_3794.jpg"),
                    ),
                ),
            ),
            CarBrand(
                "volkswagen",
                R.string.brand_volkswagen,
                R.drawable.brand_volkswagen,
                Market.EUROPE,
                listOf(
                    CarModel(
                        "golf",
                        R.string.model_volkswagen_golf,
                        R.drawable.car_volkswagen_golf,
                        credit("Vauxford", BY_SA_4, "2020_Volkswagen_Golf_Style_1.5_Front.jpg"),
                    ),
                    CarModel(
                        "passat",
                        R.string.model_volkswagen_passat,
                        R.drawable.car_volkswagen_passat,
                        credit("M 93", BY_SA_3_DE, "VW_Passat_Variant_Elegance_(B9)_–_f_18052025.jpg"),
                    ),
                    CarModel(
                        "tiguan",
                        R.string.model_volkswagen_tiguan,
                        R.drawable.car_volkswagen_tiguan,
                        credit("Alexander-93", BY_SA_4, "Volkswagen_Tiguan_III_IMG_8823_(cropped).jpg"),
                    ),
                ),
            ),
        )

    fun brand(id: String): CarBrand? = brands.firstOrNull { it.id == id }

    fun model(choice: CarChoice): CarModel? = brand(choice.brandId)?.models?.firstOrNull { it.id == choice.modelId }

    /** The compatibility of a build year for a brand; null if the brand's market doesn't offer that range. */
    fun compatibility(
        brand: CarBrand,
        year: YearBand,
    ): Compatibility? =
        brand.market.years
            .firstOrNull { it.band == year }
            ?.compatibility
}
