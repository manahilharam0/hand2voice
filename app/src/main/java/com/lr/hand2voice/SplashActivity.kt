package com.lr.hand2voice

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.logo)
        val appName = findViewById<TextView>(R.id.appName)
        val glow = findViewById<android.view.View>(R.id.glow)

        val floatAnim = AnimationUtils.loadAnimation(this, R.anim.floating)
        val pulseAnim = AnimationUtils.loadAnimation(this, R.anim.pulse)

        // Apply animations
        logo.startAnimation(floatAnim)
        glow.startAnimation(pulseAnim)

        // Typewriter text effect
        animateText(appName, "Hand2Voice")

        // Move to next screen
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 3000)
    }

    private fun animateText(textView: TextView, text: String) {
        var index = 0
        val handler = Handler(Looper.getMainLooper())

        handler.post(object : Runnable {
            override fun run() {
                if (index <= text.length) {
                    textView.text = text.substring(0, index)
                    index++
                    handler.postDelayed(this, 80)
                }
            }
        })
    }
}