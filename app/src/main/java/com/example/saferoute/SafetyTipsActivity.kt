package com.example.saferoute

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SafetyTipsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_safety_tips)

        val btn112 = findViewById<Button>(R.id.btn112)
        val btn181 = findViewById<Button>(R.id.btn181)

        // Emergency Helpline 112
        btn112.setOnClickListener {
            callHelpline("112")
        }

        // Women Helpline 181
        btn181.setOnClickListener {
            callHelpline("181")
        }
    }

    // Open Phone Dialer
    private fun callHelpline(number: String) {

        try {

            val intent = Intent(
                Intent.ACTION_DIAL,
                Uri.parse("tel:$number")
            )

            startActivity(intent)

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Unable to open phone dialer",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}