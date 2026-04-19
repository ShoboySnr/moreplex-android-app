package com.moreplex.moreplexplus.domain.model

data class RegisterRequest(
    val firstname: String,
    val surname: String,
    val email: String,
    val country: String,
    val password: String,
    val confirmPassword: String,
    val voucherCode: String? = null,
    val username: String = email,
    val phone: String = generateRandomPhone(),
    val locale: String = "en"
) {
    companion object {
        private fun generateRandomPhone(): String {
            return (1000000000L..9999999999L).random().toString()
        }
    }
}
