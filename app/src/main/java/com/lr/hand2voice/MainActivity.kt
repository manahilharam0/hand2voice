package com.lr.hand2voice

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // ✅ Agar user pehle se logged in hai to seedha HomeActivity
        if (auth.currentUser != null) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        val etUsername     = findViewById<EditText>(R.id.etUsername)
        val etPassword     = findViewById<EditText>(R.id.etPassword)
        val loginBtn       = findViewById<Button>(R.id.loginBtn)
        val createAccount  = findViewById<TextView>(R.id.createAccount)
        val forgotPassword = findViewById<TextView>(R.id.forgotPassword)

        loginBtn.setOnClickListener {
            val email    = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            when {
                email.isEmpty() -> {
                    etUsername.error = "Please enter your email"
                    etUsername.requestFocus()
                }
                password.isEmpty() -> {
                    etPassword.error = "Please enter your password"
                    etPassword.requestFocus()
                }
                password.length < 6 -> {
                    etPassword.error = "Password must be at least 6 characters"
                    etPassword.requestFocus()
                }
                else -> {
                    loginBtn.isEnabled = false
                    loginBtn.text = "Logging in..."

                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                // ✅ Firebase khud user yaad rakhta hai
                                Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this, HomeActivity::class.java))
                                finish()
                            } else {
                                loginBtn.isEnabled = true
                                loginBtn.text = "LOG IN"
                                Toast.makeText(
                                    this,
                                    "Login failed: ${task.exception?.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }

        forgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        createAccount.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }
}