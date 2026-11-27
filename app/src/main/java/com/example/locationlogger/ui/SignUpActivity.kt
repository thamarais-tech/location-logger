package com.example.locationlogger.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.locationlogger.LocationLoggerApp
import com.example.locationlogger.databinding.ActivitySignUpBinding
import com.example.locationlogger.model.User
import com.example.locationlogger.utils.PasswordHasher
import com.example.locationlogger.utils.Session
import io.realm.kotlin.ext.query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SignUpActivity : AppCompatActivity() {
    private lateinit var binding : ActivitySignUpBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnSignup.setOnClickListener {
            signUp()
        }
        binding.tvLogin.setOnClickListener {
            finish()
        }
    }
    private fun signUp(){
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim().lowercase()
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirm.text.toString()

        binding.tilName.error = if (name.isEmpty()) "Enter your name" else null
        binding.tilEmail.error = if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) "Enter a valid email" else null
        binding.tilPassword.error = if (password.length < 6) "At least 6 characters" else null
        binding.tilConfirm.error = if (confirm != password) "Passwords do not match" else null
        if (listOf(binding.tilName, binding.tilEmail, binding.tilPassword, binding.tilConfirm).any { it.error != null }) return

        lifecycleScope.launch {
            val exists = withContext(Dispatchers.IO) {
                (applicationContext as LocationLoggerApp).realm.query<User>("email == $0", email).first().find() != null
            }

            if (exists) {
                binding.tilEmail.error = "An account with this email already exists"
                return@launch
            }

            binding.btnSignup.isEnabled = false
            try {
                withContext(Dispatchers.IO) {
                    val salt = PasswordHasher.newSalt()
                    val hash = PasswordHasher.hash(password, salt)

                    (applicationContext as LocationLoggerApp).realm.write {
                        copyToRealm(
                            User().apply {
                                this.email = email
                                this.name = name
                                this.salt = salt
                                this.passwordHash = hash
                            }
                        )
                    }
                }

                Session.signIn(email)

                val intent = Intent(this@SignUpActivity, MainActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                finish()
                startActivity(intent)

            } catch (error: Exception) {
                binding.btnSignup.isEnabled = true
                Toast.makeText(
                    this@SignUpActivity,
                    "Signup failed: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    }
}