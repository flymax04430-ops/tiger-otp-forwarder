package com.tigereye.otpforwarder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = context.getSharedPreferences("tiger_otp_prefs", Context.MODE_PRIVATE)
        val url = prefs.getString("webhook_url", "")?.trim().orEmpty()
        val key = prefs.getString("api_key", "")?.trim().orEmpty()
        val filter = prefs.getString("sender_filter", "IVAC_BD")?.trim().orEmpty().ifEmpty { "IVAC_BD" }

        if (url.isEmpty()) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
        val body = messages.joinToString("") { it.messageBody.orEmpty() }

        if (!sender.contains(filter, ignoreCase = true) && !body.contains(filter, ignoreCase = true)) return

        OtpForwarder.sendOtp(url, key, sender, body)
    }
}

object OtpForwarder {
    fun sendOtp(webhookUrl: String, apiKey: String, sender: String, message: String, onDone: ((String) -> Unit)? = null) {
        thread {
            try {
                val sep = if (webhookUrl.contains("?")) "&" else "?"
                val fullUrl = webhookUrl + sep +
                    "api_key=" + URLEncoder.encode(apiKey, "UTF-8") +
                    "&sender=" + URLEncoder.encode(sender, "UTF-8") +
                    "&message=" + URLEncoder.encode(message, "UTF-8")

                val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                }
                val code = conn.responseCode
                conn.disconnect()
                onDone?.invoke("Sent (HTTP $code)")
            } catch (e: Exception) {
                onDone?.invoke("Failed: ${e.message}")
            }
        }
    }
}