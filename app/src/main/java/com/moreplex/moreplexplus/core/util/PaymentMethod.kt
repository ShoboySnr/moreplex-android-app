package com.moreplex.moreplexplus.core.util

/**
 * Payment methods.
 */
enum class PaymentMethod { CARD, MOBILE_MONEY, CRYPTO, WALLET }

object PaymentMethods {
    const val CRYPTO_MINIMUM_USD = 3.0
    const val OPAY_MINIMUM_NGN = 100.0

    fun forSubscription(country: String): List<PaymentMethod> {
        val c = country.trim().lowercase()
        return when {
            c == "nigeria" || c == "ng" -> listOf(PaymentMethod.CARD, PaymentMethod.WALLET)
            PawaPay.isPawaPayCountry(country) -> listOf(PaymentMethod.MOBILE_MONEY, PaymentMethod.WALLET)
            else -> listOf(PaymentMethod.CARD, PaymentMethod.CRYPTO, PaymentMethod.WALLET)
        }
    }

    val vtu = listOf(PaymentMethod.CARD, PaymentMethod.WALLET)

    fun getDisabledState(method: PaymentMethod, price: Double, country: String): Pair<Boolean, String?> {
        if (method == PaymentMethod.WALLET) {
            return Pair(true, "coming_soon")
        }
        if (method == PaymentMethod.CRYPTO && price < CRYPTO_MINIMUM_USD) {
            return Pair(true, "crypto_minimum_notice")
        }
        val c = country.trim().lowercase()
        val isNigeria = c == "nigeria" || c == "ng"
        if (method == PaymentMethod.CARD && isNigeria && price < OPAY_MINIMUM_NGN) {
            return Pair(true, "opay_minimum_notice")
        }
        return Pair(false, null)
    }
}
