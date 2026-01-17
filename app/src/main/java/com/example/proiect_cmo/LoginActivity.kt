package com.example.proiect_cmo

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }

    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var statusView: TextView
    private lateinit var registerButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        emailInput = findViewById(R.id.edit_email)
        passwordInput = findViewById(R.id.edit_password)
        statusView = findViewById(R.id.text_login_status)

        findViewById<MaterialButton>(R.id.button_login).setOnClickListener {
            attemptLogin()
        }
        registerButton = findViewById(R.id.button_register)
        registerButton.setOnClickListener {
            registerInitialAdmin()
        }

        checkAdminBootstrap()
    }

    private fun attemptLogin() {
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString()?.trim().orEmpty()
        if (email.isBlank() || password.isBlank()) {
            Toast.makeText(this, R.string.error_fill_credentials, Toast.LENGTH_SHORT).show()
            return
        }
        statusView.text = getString(R.string.status_auth_firebase)

        lifecycleScope.launch {
            val hashed = SecurityUtils.hashPassword(password)
            val session = repository.loginUserRemote(email, hashed)
            if (session != null) {
                repository.saveSession(session.email, session.role)
                openMain()
            } else {
                statusView.text = getString(R.string.status_auth_failed)
                Toast.makeText(this@LoginActivity, R.string.toast_login_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun registerInitialAdmin() {
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString()?.trim().orEmpty()
        if (email.isBlank() || password.isBlank()) {
            Toast.makeText(this, R.string.error_fill_credentials, Toast.LENGTH_SHORT).show()
            return
        }
        statusView.text = getString(R.string.status_registering)
        lifecycleScope.launch {
            val hashed = SecurityUtils.hashPassword(password)
            when (repository.registerInitialAdmin(email, hashed)) {
                RegisterResult.SUCCESS -> {
                    statusView.text = getString(R.string.status_registered)
                    Toast.makeText(this@LoginActivity, R.string.toast_local_created, Toast.LENGTH_SHORT).show()
                }
                RegisterResult.EXISTS -> {
                    statusView.text = getString(R.string.status_admin_exists)
                    Toast.makeText(this@LoginActivity, R.string.toast_admin_exists, Toast.LENGTH_SHORT).show()
                }
                RegisterResult.ERROR -> {
                    statusView.text = getString(R.string.status_auth_failed)
                    Toast.makeText(this@LoginActivity, R.string.toast_login_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun checkAdminBootstrap() {
        registerButton.isEnabled = false
        lifecycleScope.launch {
            val hasAdmin = repository.hasAdminUser()
            if (hasAdmin) {
                registerButton.isEnabled = false
                registerButton.alpha = 0.4f
                registerButton.text = getString(R.string.login_register_locked)
                statusView.text = getString(R.string.status_admin_exists)
            } else {
                registerButton.isEnabled = true
                registerButton.alpha = 1f
                registerButton.text = getString(R.string.login_register_admin)
                statusView.text = getString(R.string.status_admin_setup)
            }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onDestroy() = super.onDestroy()
}
