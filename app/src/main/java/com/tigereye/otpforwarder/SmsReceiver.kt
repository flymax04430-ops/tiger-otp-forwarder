package com.tigereye.otpforwarder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = context.getSharedPreferences("tiger_otp_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", true)) return

        val scriptUrl = prefs.getString("script_url", "")?.trim().orEmpty()
        val apiKey = prefs.getString("api_key", "")?.trim().orEmpty()
        if (scriptUrl.isEmpty() || apiKey.isEmpty()) return

        val slotIndex = intent.extras?.getInt("slot", -1) ?: -1
        val subId = intent.extras?.getInt("subscription", -1) ?: -1
        val simLabel = if (slotIndex >= 0) "SIM_${slotIndex + 1}" else "SUB_$subId"

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages[0].originatingAddress.orEmpty()
        val fullBody = messages.joinToString("") { it.messageBody.orEmpty() }
        if (!sender.contains("IVAC", ignoreCase = true)) return

        val savedPhone = prefs.getString("phone_label", "")?.trim().orEmpty()
        val phoneValue = if (savedPhone.isNotEmpty()) savedPhone else simLabel

        Thread {
            try {
                val payload = JSONObject().apply {
                    put("key", apiKey)
                    put("phone", phoneValue)
                    put("sender", sender)
                    put("message", fullBody)
                    put("strictSender", true)
                }

                val conn = (URL(scriptUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 10000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
                conn.responseCode
                conn.disconnect()
            } catch (_: Exception) {}
        }.start()
    }
}
