package com.stillfocus.app

import android.content.Context
import android.content.Intent
import androidx.core.content.edit

/**
 * Local-only trusted contact details for optional post-session sharing without accounts or cloud sync.
 */
data class AccountabilityPartner(
    val name: String,
    val channelHint: String = "WhatsApp"
)

/**
 * Stores and retrieves the user's optional accountability partner locally in SharedPreferences.
 */
object AccountabilityPartnerStore {
    private const val KEY_NAME = "accountability_partner_name"
    private const val KEY_CHANNEL = "accountability_partner_channel"

    fun get(context: Context): AccountabilityPartner? {
        val prefs = Store.get(context).prefs
        val name = prefs.getString(KEY_NAME, "").orEmpty().trim()
        if (name.isBlank()) return null
        return AccountabilityPartner(
            name = name,
            channelHint = prefs.getString(KEY_CHANNEL, "WhatsApp").orEmpty().ifBlank { "WhatsApp" }
        )
    }

    fun save(context: Context, partner: AccountabilityPartner) {
        val cleanName = partner.name.trim().take(40)
        if (cleanName.isBlank()) {
            clear(context)
            return
        }
        Store.get(context).prefs.edit {
            putString(KEY_NAME, cleanName)
            putString(KEY_CHANNEL, partner.channelHint.trim().take(20).ifBlank { "WhatsApp" })
        }
    }

    fun clear(context: Context) {
        Store.get(context).prefs.edit {
            remove(KEY_NAME)
            remove(KEY_CHANNEL)
        }
    }
}

/**
 * Builds and dispatches plain-text check-in messages to the configured accountability partner.
 */
object AccountabilityShare {
    fun buildMessage(
        partner: AccountabilityPartner,
        minutes: Int,
        plantName: String,
        subject: String
    ): String {
        val focus = subject.ifBlank { "focus session" }
        return "Hi ${partner.name}, I just finished a $minutes minute $focus and grew a $plantName in MindWillow. Keeping my promise."
    }

    fun share(
        context: Context,
        partner: AccountabilityPartner,
        minutes: Int,
        plantName: String,
        subject: String,
        chooserTitle: String = "Send to ${partner.name}"
    ) {
        val message = buildMessage(partner, minutes, plantName, subject)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
