package com.tigereye.otpforwarder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("tiger_otp_prefs", Context.MODE_PRIVATE)
        val etUrl = findViewById<EditText>(R.id.etWebhookUrl)
        val etKey = findViewById<EditText>(R.id.etApiKey)
        val etFilter = findViewById<EditText>(R.id.etSenderFilter)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnTest = findViewById<Button>(R.id.btnTest)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

        etUrl.setText(prefs.getString("webhook_url", ""))
        etKey.setText(prefs.getString("api_key", ""))
        etFilter.setText(prefs.getString("sender_filter", "IVAC_BD"))

        val needed = arrayOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        }

        btnSave.setOnClickListener {
            prefs.edit()
                .putString("webhook_url", etUrl.text.toString().trim())
                .putString("api_key", etKey.text.toString().trim())
                .putString("sender_filter", etFilter.text.toString().trim().ifEmpty { "IVAC_BD" })
                .apply()
            tvStatus.text = "Status: Settings saved"
        }

        btnTest.setOnClickListener {
            val url = etUrl.text.toString().trim()
            val key = etKey.text.toString().trim()
            val filter = etFilter.text.toString().trim().ifEmpty { "IVAC_BD" }
            if (url.isEmpty()) {
                tvStatus.text = "Status: আগে Webhook URL দিন"
                return@setOnClickListener
            }
            tvStatus.text = "Status: Sending test..."
            OtpForwarder.sendOtp(url, key, filter, "Test OTP 123456") { res ->
                runOnUiThread { tvStatus.text = "Status: $res" }
            }
        }
    }
}