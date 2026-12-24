package com.lr.hand2voice

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        auth = FirebaseAuth.getInstance()

        val etResetEmail  = findViewById<EditText>(R.id.etResetEmail)
        val btnSendReset  = findViewById<Button>(R.id.btnSendReset)
        val btnBack       = findViewById<TextView>(R.id.btnBack)

        btnSendReset.setOnClickListener {
            val email = etResetEmail.text.toString().trim()

            when {
                email.isEmpty() -> {
                    etResetEmail.error = "Please enter your email"
                    etResetEmail.requestFocus()
                }
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etResetEmail.error = "Please enter a valid email address"
                    etResetEmail.requestFocus()
                }
                else -> {
                    btnSendReset.isEnabled = false
                    btnSendReset.text = "Sending..."

                    auth.sendPasswordResetEmail(email)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                Toast.makeText(
                                    this,
                                    "Reset link sent! Check your email inbox.",
                                    Toast.LENGTH_LONG
                                ).show()
                                finish() // wapas login pe
                            } else {
                                btnSendReset.isEnabled = true
                                btnSendReset.text = "SEND RESET LINK"
                                Toast.makeText(
                                    this,
                                    "Error: ${task.exception?.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }

        btnBack.setOnClickListener { finish() }
    }
}