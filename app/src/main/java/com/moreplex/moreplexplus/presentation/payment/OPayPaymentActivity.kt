package com.moreplex.moreplexplus.presentation.payment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.moreplex.moreplexplus.core.payment.OPayConfig
import team.opay.business.cashier.sdk.api.PayInput
import team.opay.business.cashier.sdk.api.PaymentStatus
import team.opay.business.cashier.sdk.api.Status
import team.opay.business.cashier.sdk.api.UserInfo
import team.opay.business.cashier.sdk.api.WebJsResponse
import team.opay.business.cashier.sdk.pay.PaymentTask

/**
 * Thin Activity that hosts the OPay SDK PaymentTask.
 * Launched by the VTU screens (airtime/data/electricity/cable) for Nigerian users.
 *
 * Flow (per OPay docs):
 *  1. createOrder() opens the OPay cashier. Its callback SUCCESS only means the cashier
 *     launched — NOT that payment finished, so we must NOT finish here on SUCCESS.
 *  2. When the user pays and taps "Return to merchant", the cashier returns the real outcome
 *     through onActivityResult(REQUEST_PAYMENT) as a WebJsResponse.orderStatus. We map that to
 *     our result and finish — otherwise the empty activity just sits there blank.
 */
class OPayPaymentActivity : FragmentActivity() {

    companion object {
        const val EXTRA_REFERENCE    = "reference"
        const val EXTRA_AMOUNT_KOBO  = "amount_kobo"
        const val EXTRA_PRODUCT_NAME = "product_name"
        const val EXTRA_USER_ID      = "user_id"
        const val EXTRA_USER_NAME    = "user_name"
        const val EXTRA_USER_PHONE   = "user_phone"
        const val EXTRA_USER_EMAIL   = "user_email"
        const val EXTRA_USER_IP      = "user_ip"
        const val RESULT_SUCCESS     = Activity.RESULT_OK
        const val RESULT_CANCELLED   = Activity.RESULT_CANCELED
        const val RESULT_FAILED      = 2
        const val EXTRA_OUT_REF      = "out_reference"
    }

    private var reference: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        reference       = intent.getStringExtra(EXTRA_REFERENCE) ?: ""
        val amountKobo  = intent.getLongExtra(EXTRA_AMOUNT_KOBO, 0L)
        val productName = intent.getStringExtra(EXTRA_PRODUCT_NAME) ?: "Subscription"
        val userId      = intent.getStringExtra(EXTRA_USER_ID) ?: ""
        val userName    = intent.getStringExtra(EXTRA_USER_NAME) ?: ""
        val userPhone   = intent.getStringExtra(EXTRA_USER_PHONE) ?: ""
        val userEmail   = intent.getStringExtra(EXTRA_USER_EMAIL) ?: ""
        val userIp      = intent.getStringExtra(EXTRA_USER_IP) ?: "127.0.0.1"

        PaymentTask.sandBox = false

        val payInput = PayInput(
            publickey          = OPayConfig.PUBLIC_KEY,
            merchantId         = OPayConfig.MERCHANT_ID,
            merchantName       = OPayConfig.MERCHANT_NAME,
            reference          = reference,
            countryCode        = OPayConfig.COUNTRY_CODE,
            currency           = OPayConfig.CURRENCY,
            payAmount          = amountKobo,
            productName        = productName,
            productDescription = productName,
            callbackUrl        = OPayConfig.CALLBACK_URL,
            userClientIP       = userIp,
            expireAt           = 30,
            paymentType        = "",
            userInfo           = UserInfo(
                userId      = userId,
                userName    = userName,
                userMobile  = userPhone,
                userEmail   = userEmail
            )
        )

        // SUCCESS here = cashier opened. The actual payment result comes via onActivityResult.
        PaymentTask(this).createOrder(payInput) { status, _ ->
            when (status) {
                Status.ERROR -> finishWith(RESULT_FAILED)
                Status.CANCEL -> finishWith(RESULT_CANCELLED)
                else -> { /* SUCCESS / LOADING — keep waiting for the cashier result */ }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PaymentTask.REQUEST_PAYMENT) return

        val response = data?.getSerializableExtra(PaymentTask.RESPONSE_DATA) as? WebJsResponse
        when (response?.orderStatus) {
            PaymentStatus.SUCCESS,
            PaymentStatus.PENDING -> finishWith(RESULT_SUCCESS) // backend webhook finalizes delivery
            PaymentStatus.FAIL    -> finishWith(RESULT_FAILED)
            else                  -> finishWith(RESULT_CANCELLED) // CLOSE / INITIAL / null
        }
    }

    private fun finishWith(result: Int) {
        if (isFinishing) return
        setResult(result, Intent().putExtra(EXTRA_OUT_REF, reference))
        finish()
    }
}
