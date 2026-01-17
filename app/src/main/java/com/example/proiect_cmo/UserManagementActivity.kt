package com.example.proiect_cmo

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class UserManagementActivity : AppCompatActivity() {

    private val repository by lazy { StockRepository(this) }

    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var roleInput: MaterialAutoCompleteTextView
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!repository.isAdmin()) {
            Toast.makeText(this, R.string.toast_not_allowed, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_user_management)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.user_management_root)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        emailInput = findViewById(R.id.edit_user_email)
        passwordInput = findViewById(R.id.edit_user_password)
        roleInput = findViewById(R.id.dropdown_user_role)
        statusView = findViewById(R.id.text_user_status)

        val roles = resources.getStringArray(R.array.role_options)
        roleInput.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, roles))
        roleInput.setText(roles.last(), false)

        findViewById<MaterialButton>(R.id.button_create_user).setOnClickListener {
            createUser()
        }
    }

    private fun createUser() {
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString()?.trim().orEmpty()
        val roleLabel = roleInput.text?.toString()?.trim().orEmpty()
        if (email.isBlank() || password.isBlank() || roleLabel.isBlank()) {
            Toast.makeText(this, R.string.error_fill_credentials, Toast.LENGTH_SHORT).show()
            return
        }
        statusView.text = getString(R.string.status_registering)
        lifecycleScope.launch {
            val hashed = SecurityUtils.hashPassword(password)
            val role = if (roleLabel.equals(getString(R.string.role_manager), ignoreCase = true)) {
                "manager"
            } else {
                "employee"
            }
            when (repository.createUserRemote(email, hashed, role)) {
                RegisterResult.SUCCESS -> {
                    statusView.text = getString(R.string.user_create_success)
                    Toast.makeText(this@UserManagementActivity, R.string.user_create_success, Toast.LENGTH_SHORT).show()
                }
                RegisterResult.EXISTS -> {
                    statusView.text = getString(R.string.user_create_exists)
                    Toast.makeText(this@UserManagementActivity, R.string.user_create_exists, Toast.LENGTH_SHORT).show()
                }
                RegisterResult.ERROR -> {
                    statusView.text = getString(R.string.user_create_failed)
                    Toast.makeText(this@UserManagementActivity, R.string.user_create_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
