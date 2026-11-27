package com.example.locationlogger.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.locationlogger.LocationLoggerApp
import com.example.locationlogger.utils.PasswordHasher
import com.example.locationlogger.utils.Session
import com.example.locationlogger.model.User
import com.example.locationlogger.databinding.ActivityLoginBinding
import io.realm.kotlin.Realm
import io.realm.kotlin.ext.query

class LoginActivity : AppCompatActivity() {
    lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        if (intent.getBooleanExtra(EXTRA_ADD_ACCOUNT, false)) {
            binding.tvTitle.text = "Add another account"
        }

        binding.btnLogin.setOnClickListener { login() }
        binding.tvSignup.setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
        }

    }

    private fun login(){
        val email = binding.etEmail.text.toString().trim().lowercase()
        val password = binding.etPassword.text.toString()

        binding.tilEmail.error = if (email.isEmpty()) "Enter your email" else null
        binding.tilPassword.error = if (password.isEmpty()) "Enter your password" else null
        if (binding.tilEmail.error != null || binding.tilPassword.error != null) return

        val ok = verifyUser((applicationContext as LocationLoggerApp).realm,email,password)
        if (!ok) {
            binding.tilPassword.error = "Incorrect email or password"
            return
        }

        Session.signIn(email)
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
    }
    fun verifyUser(realm: Realm, email: String, password: String): Boolean {
        val user = realm.query<User>("email == $0", email)
            .first()
            .find()
        return user != null && PasswordHasher.verify(password, user.salt, user.passwordHash)
    }
    companion object {
        const val EXTRA_ADD_ACCOUNT = "add_account"
    }
}