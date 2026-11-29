package app.pomipaw.teahouse

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qonversion.android.sdk.Qonversion
import com.qonversion.android.sdk.QonversionConfig
import com.qonversion.android.sdk.dto.QLaunchMode
import com.qonversion.android.sdk.dto.QPurchaseResult
import com.qonversion.android.sdk.dto.QonversionError
import com.qonversion.android.sdk.dto.entitlements.QEntitlement
import com.qonversion.android.sdk.dto.products.QProduct
import com.qonversion.android.sdk.listeners.QDeferredPurchasesListener
import com.qonversion.android.sdk.listeners.QonversionEntitlementsCallback
import com.qonversion.android.sdk.listeners.QonversionProductsCallback
import com.qonversion.android.sdk.listeners.QonversionPurchaseCallback

class PlusStore(context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val sdk: Qonversion? = BuildConfig.QONVERSION_KEY.takeIf(String::isNotBlank)?.let {
        Qonversion.initialize(QonversionConfig.Builder(
            context.applicationContext, it, QLaunchMode.SubscriptionManagement
        ).enableKidsMode().disableFacebookAttribution()
            .setDeferredPurchasesListener(object : QDeferredPurchasesListener {
                override fun deferredPurchaseCompleted(purchaseResult: QPurchaseResult) {
                    if (purchaseResult.isSuccessful) main.post { refresh() }
                }
            }).build())
    }
    private var product: QProduct? = null
    private var revision = 0
    var unlocked by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var price by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun load() {
        if (busy) return
        val store = sdk ?: run { message = "The store is unavailable in this build."; return }
        busy = true
        message = null
        store.products(object : QonversionProductsCallback {
            override fun onSuccess(products: Map<String, QProduct>) {
                main.post {
                    busy = false
                    product = products["pomipaw_plus_lifetime"]
                    price = product?.prettyPrice?.takeIf(String::isNotBlank)
                    if (price == null) message = "The price is unavailable. Try again in a moment."
                }
            }

            override fun onError(error: QonversionError) {
                main.post {
                    busy = false
                    product = null
                    price = null
                    message = "The store could not load. Check your connection and retry."
                }
            }
        })
    }

    fun buy(activity: Activity) {
        if (busy || unlocked || price == null) return
        val store = sdk ?: return
        val selection = product ?: return
        revision++
        busy = true
        message = null
        store.purchase(activity, selection, object : QonversionPurchaseCallback {
            override fun onResult(result: QPurchaseResult) {
                main.post {
                    busy = false
                    when {
                        result.isCanceledByUser -> Unit
                        result.isPending -> message = "Purchase pending store approval."
                        result.isSuccessful && result.entitlements[entitlement]?.isActive == true -> unlocked = true
                        else -> message = "Access could not be confirmed. Try Restore purchases."
                    }
                }
            }
        })
    }

    fun refresh() {
        if (busy) return
        sdk?.checkEntitlements(callback(restoring = false))
    }

    fun restore() {
        if (busy) return
        val store = sdk ?: run { message = "The store is unavailable in this build."; return }
        busy = true
        message = null
        store.restore(callback(restoring = true))
    }

    private fun callback(restoring: Boolean): QonversionEntitlementsCallback {
        val request = ++revision
        return object : QonversionEntitlementsCallback {
            override fun onSuccess(entitlements: Map<String, QEntitlement>) {
                main.post {
                    if (request != revision) return@post
                    unlocked = entitlements[entitlement]?.isActive == true
                    if (restoring) {
                        busy = false
                        if (!unlocked) message = "No Pomipaw Plus purchase found."
                    }
                }
            }

            override fun onError(error: QonversionError) {
                if (restoring) main.post {
                    busy = false
                    message = "Restore failed. Check your connection and retry."
                }
            }
        }
    }

    private companion object { const val entitlement = "pomipaw_plus" }
}

