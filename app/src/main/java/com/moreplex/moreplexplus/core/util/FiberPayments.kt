package com.moreplex.moreplexplus.core.util

object FiberPayments {

    private val PAWAPAY_COUNTRIES = setOf(
        "benin", "burkina faso", "cameroon", "democratic republic of congo", "drc",
        "republic of congo", "gabon", "côte d'ivoire", "ivory coast", "sierra leone",
        "senegal", "malawi", "zambia", "rwanda", "kenya", "uganda"
    )

    data class Provider(val id: String, val name: String)

    fun isNigeria(country: String?): Boolean {
        val c = (country ?: "").lowercase()
        return c == "nigeria" || c == "ng"
    }

    private fun isPawaPayCountry(country: String?): Boolean =
        PAWAPAY_COUNTRIES.contains((country ?: "").lowercase())

    fun providersForCountry(country: String?): List<Provider> = when {
        isNigeria(country) -> listOf(Provider("opay", "Card / Opay"))
        isPawaPayCountry(country) -> listOf(Provider("pawapay", "Mobile Money"))
        else -> listOf(Provider("paypal", "Card (PayPal)"), Provider("nowpayments", "Crypto"))
    }

    fun defaultProvider(country: String?): String = providersForCountry(country).firstOrNull()?.id ?: "opay"

    fun cycleLabel(cycle: String?): String = when ((cycle ?: "monthly").lowercase()) {
        "daily" -> "day"
        "weekly" -> "week"
        "yearly" -> "year"
        else -> "month"
    }
}
