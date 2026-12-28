package com.rork.soundbar.data

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.PurchasesErrorCode
import com.revenuecat.purchases.PurchasesTransactionException
import com.revenuecat.purchases.awaitCustomerInfo
import com.revenuecat.purchases.awaitLogIn
import com.revenuecat.purchases.awaitLogOut
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.rork.soundbar.BuildConfig
import com.rork.soundbar.Config
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** How many mixes of their own (or a friend's) each tier keeps; house examples never count. */
const val COMMUNITY_MIX_LIMIT = 20
const val ACCESS_MIX_LIMIT = 50

fun savedMixCount(shelf: List<Blend>): Int = shelf.count { !it.id.startsWith("house-") }

enum class MembershipNotice { UNAVAILABLE, FAILED, PENDING, WELCOME, RESTORED, NOTHING_TO_RESTORE }

enum class Plan { MONTHLY, YEARLY, LIFETIME }

data class MembershipState(
    /** False while a signed-in account's tier hasn't been answered yet. */
    val isKnown: Boolean = true,
    val isAccess: Boolean = false,
    val isLifetime: Boolean = false,
    val memberSinceYear: Int? = null,
    val managementUrl: Uri? = null,
    val plans: Map<Plan, Package> = emptyMap(),
    val isBusy: Boolean = false,
    val notice: MembershipNotice? = null
)

/** The Access membership, kept by RevenueCat and tied to the account, so it follows to any phone. */
object Membership {
    private const val TAG = "Membership"
    private const val ENTITLEMENT = "access"

    private val _state = MutableStateFlow(MembershipState())
    val state: StateFlow<MembershipState> = _state.asStateFlow()

    private val accountLock = Mutex()
    private var isConfigured = false
    @Volatile
    private var userId: String? = null

    fun configure(context: Context) {
        if (isConfigured) return
        // The test store's key never ships: release builds only take the Play key.
        val key = if (BuildConfig.DEBUG) {
            Config.EXPO_PUBLIC_REVENUECAT_TEST_API_KEY
        } else {
            Config.EXPO_PUBLIC_REVENUECAT_ANDROID_API_KEY
        }
        if (key.isBlank()) return
        try {
            Purchases.configure(PurchasesConfiguration.Builder(context.applicationContext, key).build())
            Purchases.sharedInstance.updatedCustomerInfoListener =
                UpdatedCustomerInfoListener { apply(it) }
            isConfigured = true
        } catch (error: Exception) {
            Log.w(TAG, "Purchases could not start", error)
        }
    }

    suspend fun signIn(id: String) = accountLock.withLock {
        if (userId != id) {
            userId = id
            _state.update { MembershipState(isKnown = !isConfigured, plans = it.plans) }
        }
        if (isConfigured) {
            attempt { apply(Purchases.sharedInstance.awaitLogIn(id).customerInfo) }
        }
    }

    suspend fun signOut() = accountLock.withLock {
        userId = null
        _state.update { MembershipState(plans = it.plans) }
        if (isConfigured && !Purchases.sharedInstance.isAnonymous) {
            attempt { Purchases.sharedInstance.awaitLogOut() }
        }
    }

    /** Fetches the plans on sale and re-reads the tier. */
    suspend fun refresh() {
        if (!isConfigured) {
            _state.update { it.copy(notice = MembershipNotice.UNAVAILABLE) }
            return
        }
        val id = userId
        if (id != null && !_state.value.isKnown) signIn(id)
        attempt { apply(Purchases.sharedInstance.awaitCustomerInfo()) }
        try {
            val offering = Purchases.sharedInstance.awaitOfferings().current
            val plans = buildMap {
                offering?.monthly?.let { put(Plan.MONTHLY, it) }
                offering?.annual?.let { put(Plan.YEARLY, it) }
                offering?.lifetime?.let { put(Plan.LIFETIME, it) }
            }
            _state.update {
                it.copy(plans = plans, notice = if (plans.isEmpty()) MembershipNotice.UNAVAILABLE else it.notice)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Plans could not be read", error)
            _state.update { it.copy(notice = MembershipNotice.UNAVAILABLE) }
        }
    }

    suspend fun purchase(activity: Activity, plan: Plan) {
        val pack = _state.value.plans[plan] ?: return
        if (userId == null || _state.value.isBusy) return
        _state.update { it.copy(isBusy = true, notice = null) }
        try {
            val result = Purchases.sharedInstance.awaitPurchase(PurchaseParams.Builder(activity, pack).build())
            apply(result.customerInfo)
            if (_state.value.isAccess) _state.update { it.copy(notice = MembershipNotice.WELCOME) }
        } catch (error: PurchasesTransactionException) {
            if (!error.userCancelled) {
                val notice = if (error.code == PurchasesErrorCode.PaymentPendingError) {
                    MembershipNotice.PENDING
                } else {
                    MembershipNotice.FAILED
                }
                _state.update { it.copy(notice = notice) }
            }
        } finally {
            _state.update { it.copy(isBusy = false) }
        }
    }

    suspend fun restore() {
        if (!isConfigured) {
            _state.update { it.copy(notice = MembershipNotice.UNAVAILABLE) }
            return
        }
        if (userId == null || _state.value.isBusy) return
        _state.update { it.copy(isBusy = true, notice = null) }
        val notice = try {
            apply(Purchases.sharedInstance.awaitRestore())
            if (_state.value.isAccess) MembershipNotice.RESTORED else MembershipNotice.NOTHING_TO_RESTORE
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Restore failed", error)
            MembershipNotice.FAILED
        }
        _state.update { it.copy(isBusy = false, notice = notice) }
    }

    fun clearNotice() = _state.update { it.copy(notice = null) }

    private inline fun attempt(block: () -> Unit) {
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Membership could not be read", error)
        }
    }

    private fun apply(info: CustomerInfo) {
        val id = userId ?: return
        // A late answer for another account is not this member's.
        if (Purchases.sharedInstance.appUserID != id) return
        val entitlement = info.entitlements[ENTITLEMENT]?.takeIf { it.isActive }
        val year = entitlement?.originalPurchaseDate?.let { date ->
            Calendar.getInstance().apply { time = date }.get(Calendar.YEAR)
        }
        _state.update {
            it.copy(
                isKnown = true,
                isAccess = entitlement != null,
                isLifetime = entitlement?.productIdentifier?.startsWith("access_lifetime") == true,
                memberSinceYear = year,
                managementUrl = info.managementURL
            )
        }
    }
}
