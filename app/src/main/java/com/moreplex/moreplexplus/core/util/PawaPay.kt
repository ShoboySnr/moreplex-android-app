package com.moreplex.moreplexplus.core.util

/** A mobile-money option offered for a PawaPay country (e.g. MTN Mobile Money). */
data class MobileMoneyProvider(
    val code: String,
    val name: String
)

/**
 * PawaPay mobile-money routing.
 *
 * Mirrors the web frontend's PROVIDERS_BY_COUNTRY map
 * (moreplex-frontend/components/molecules/PawaPayModal.tsx) so the apps route payments the
 * same way: countries listed here are paid via mobile money (create-pawapay-payment),
 * Nigeria goes through OPay, and every other country falls through to PayPal.
 */
object PawaPay {
    private val PROVIDERS_BY_COUNTRY: Map<String, List<MobileMoneyProvider>> = mapOf(
        "benin" to listOf(
            MobileMoneyProvider("MTN_MOMO_BEN", "MTN Mobile Money")
        ),
        "burkina faso" to listOf(
            MobileMoneyProvider("ORANGE_BFA", "Orange Money"),
            MobileMoneyProvider("MOOV_BFA", "Moov Money")
        ),
        "cameroon" to listOf(
            MobileMoneyProvider("MTN_MOMO_CMR", "MTN Mobile Money"),
            MobileMoneyProvider("ORANGE_CMR", "Orange Money")
        ),
        "democratic republic of congo" to listOf(
            MobileMoneyProvider("AIRTEL_COD", "Airtel Money"),
            MobileMoneyProvider("ORANGE_COD", "Orange Money")
        ),
        "drc" to listOf(
            MobileMoneyProvider("AIRTEL_COD", "Airtel Money"),
            MobileMoneyProvider("ORANGE_COD", "Orange Money")
        ),
        "republic of congo" to listOf(
            MobileMoneyProvider("AIRTEL_COG", "Airtel Money"),
            MobileMoneyProvider("MTN_MOMO_COG", "MTN Mobile Money")
        ),
        "gabon" to listOf(
            MobileMoneyProvider("AIRTEL_GAB", "Airtel Money")
        ),
        "côte d'ivoire" to listOf(
            MobileMoneyProvider("MTN_MOMO_CIV", "MTN Mobile Money"),
            MobileMoneyProvider("ORANGE_CIV", "Orange Money"),
            MobileMoneyProvider("MOOV_CIV", "Moov Money")
        ),
        "ivory coast" to listOf(
            MobileMoneyProvider("MTN_MOMO_CIV", "MTN Mobile Money"),
            MobileMoneyProvider("ORANGE_CIV", "Orange Money"),
            MobileMoneyProvider("MOOV_CIV", "Moov Money")
        ),
        "sierra leone" to listOf(
            MobileMoneyProvider("ORANGE_SLE", "Orange Money"),
            MobileMoneyProvider("AFRIMONEY_SLE", "Afrimoney")
        ),
        "senegal" to listOf(
            MobileMoneyProvider("ORANGE_SEN", "Orange Money"),
            MobileMoneyProvider("FREE_SEN", "Free Money")
        ),
        "malawi" to listOf(
            MobileMoneyProvider("AIRTEL_MWI", "Airtel Money"),
            MobileMoneyProvider("TNM_MWI", "TNM Mpamba")
        ),
        "zambia" to listOf(
            MobileMoneyProvider("MTN_MOMO_ZMB", "MTN Mobile Money"),
            MobileMoneyProvider("AIRTEL_ZMB", "Airtel Money")
        ),
        "rwanda" to listOf(
            MobileMoneyProvider("MTN_MOMO_RWA", "MTN Mobile Money"),
            MobileMoneyProvider("AIRTEL_RWA", "Airtel Money")
        ),
        "kenya" to listOf(
            MobileMoneyProvider("MPESA_KEN", "M-Pesa"),
            MobileMoneyProvider("AIRTEL_KEN", "Airtel Money")
        ),
        "uganda" to listOf(
            MobileMoneyProvider("MTN_MOMO_UGA", "MTN Mobile Money"),
            MobileMoneyProvider("AIRTEL_UGA", "Airtel Money")
        )
    )

    /** True when the country is paid via PawaPay mobile money. */
    fun isPawaPayCountry(country: String): Boolean =
        PROVIDERS_BY_COUNTRY.containsKey(country.trim().lowercase())

    /** The mobile-money providers available for the given country (empty if none). */
    fun providersFor(country: String): List<MobileMoneyProvider> =
        PROVIDERS_BY_COUNTRY[country.trim().lowercase()] ?: emptyList()
}
