package com.linearsms.data.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat

data class SimCardInfo(
    val subscriptionId: Int,
    val slotIndex: Int,          // 0 for SIM 1, 1 for SIM 2
    val displayName: String,     // e.g. "Jio 4G", "Airtel"
    val carrierName: String,     // e.g. "Jio"
    val displayNumber: Int       // 1 or 2 (slotIndex + 1)
)

class SimManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("sim_preferences", Context.MODE_PRIVATE)

    fun getAvailableSims(): List<SimCardInfo> {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            val defaultSubId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                SubscriptionManager.getDefaultSmsSubscriptionId()
            } else {
                -1
            }
            return listOf(
                SimCardInfo(
                    subscriptionId = defaultSubId,
                    slotIndex = 0,
                    displayName = "SIM 1",
                    carrierName = "Default SIM",
                    displayNumber = 1
                )
            )
        }

        return runCatching {
            val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
            val subList = subscriptionManager?.activeSubscriptionInfoList

            if (!subList.isNullOrEmpty()) {
                subList.map { info ->
                    val slot = info.simSlotIndex
                    val display = info.displayName?.toString()?.ifBlank { "SIM ${slot + 1}" } ?: "SIM ${slot + 1}"
                    val carrier = info.carrierName?.toString() ?: ""
                    SimCardInfo(
                        subscriptionId = info.subscriptionId,
                        slotIndex = slot,
                        displayName = display,
                        carrierName = carrier,
                        displayNumber = slot + 1
                    )
                }.sortedBy { it.slotIndex }
            } else {
                listOf(
                    SimCardInfo(
                        subscriptionId = SubscriptionManager.getDefaultSmsSubscriptionId(),
                        slotIndex = 0,
                        displayName = "SIM 1",
                        carrierName = "Default SIM",
                        displayNumber = 1
                    )
                )
            }
        }.getOrElse {
            listOf(
                SimCardInfo(
                    subscriptionId = SubscriptionManager.getDefaultSmsSubscriptionId(),
                    slotIndex = 0,
                    displayName = "SIM 1",
                    carrierName = "Default SIM",
                    displayNumber = 1
                )
            )
        }
    }

    fun getPreferredSimForAddress(address: String): Int? {
        val clean = address.trim().replace(Regex("[^0-9+]"), "")
        val subId = prefs.getInt("pref_sim_addr_$clean", -1)
        return if (subId != -1) subId else getGlobalDefaultSimSubId()
    }

    fun setPreferredSimForAddress(address: String, subscriptionId: Int) {
        val clean = address.trim().replace(Regex("[^0-9+]"), "")
        prefs.edit().putInt("pref_sim_addr_$clean", subscriptionId).apply()
    }

    fun getGlobalDefaultSimSubId(): Int? {
        val subId = prefs.getInt("global_default_sim", -1)
        return if (subId != -1) subId else null
    }

    fun setGlobalDefaultSimSubId(subscriptionId: Int?) {
        if (subscriptionId == null || subscriptionId == -1) {
            prefs.edit().remove("global_default_sim").apply()
        } else {
            prefs.edit().putInt("global_default_sim", subscriptionId).apply()
        }
    }
}
