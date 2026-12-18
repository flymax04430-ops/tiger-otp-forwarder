package com.tigereye.otpforwarder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("tiger_otp_prefs", Context.MODE_PRIVATE)
        val etUrl = findViewById<EditText>(R.id.etScriptUrl)
        val etKey = findViewById<EditText>(R.id.etApiKey)
        val etPhone = findViewById<EditText>(R.id.etPhoneLabel)
        val swEnabled = findViewById<Switch>(R.id.swEnabled)
        val btnSave = findViewById<Button>(R.id.btnSave)

        etUrl.setText(prefs.getString("script_url", ""))
        etKey.setText(prefs.getString("api_key", ""))
        etPhone.setText(prefs.getString("phone_label", ""))
        swEnabled.isChecked = prefs.getBoolean("enabled", true)

        btnSave.setOnClickListener {
            prefs.edit()
                .putString("script_url", etUrl.text.toString().trim())
                .putString("api_key", etKey.text.toString().trim())
                .putString("phone_label", etPhone.text.toString().trim())
                .putBoolean("enabled", swEnabled.isChecked)
                .apply()
            Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show()
        }

        val needed = arrayOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_PHONE_STATE
        )
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        }
    }
}
