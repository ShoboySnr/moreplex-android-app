package com.moreplex.moreplexplus.core.util

enum class PaymentMethod { CARD, MOBILE_MONEY, CRYPTO, WALLET, VOUCHER }

object PaymentMethods {
    const val CRYPTO_MINIMUM_USD = 3.0
    const val OPAY_MINIMUM_NGN = 100.0

    fun forSubscription(country: String): List<PaymentMethod> {
        val c = country.trim().lowercase()
        return when {
            c == "nigeria" || c == "ng" -> listOf(PaymentMethod.CARD, PaymentMethod.WALLET, PaymentMethod.VOUCHER)
            PawaPay.isPawaPayCountry(country) -> listOf(PaymentMethod.MOBILE_MONEY, PaymentMethod.WALLET, PaymentMethod.VOUCHER)
            else -> listOf(PaymentMethod.CARD, PaymentMethod.CRYPTO, PaymentMethod.WALLET, PaymentMethod.VOUCHER)
        }
    }

    fun forVtu(country: String): List<PaymentMethod> {
        return forSubscription(country)
    }

    @Deprecated("Use forVtu(country) instead", ReplaceWith("forVtu(country)"))
    val vtu = listOf(PaymentMethod.CARD, PaymentMethod.WALLET)

    fun getDisabledState(method: PaymentMethod, price: Double, country: String, walletEnabled: Boolean = false): Pair<Boolean, String?> {
        if (method == PaymentMethod.WALLET) {
            return if (walletEnabled) Pair(false, null) else Pair(true, "coming_soon")
        }
        if (method == PaymentMethod.VOUCHER) {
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
