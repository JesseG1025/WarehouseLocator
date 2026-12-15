package com.example.warehouselocationscanner.ui.scanner

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.warehouselocationscanner.BuildConfig
import com.example.warehouselocationscanner.R
import com.example.warehouselocationscanner.utils.ErrorMessageHelper
import com.google.android.material.textfield.TextInputEditText
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etWorkerId = findViewById<TextInputEditText>(R.id.etWorkerId)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        // Restrict input to 20 characters maximum
        etWorkerId.filters = arrayOf(InputFilter.LengthFilter(20))

        btnLogin.setOnClickListener {
            val rawInput = etWorkerId.text.toString().trim()
            val sanitizedName = rawInput.replace(Regex("[^a-zA-Z0-9_-]"), "")
            val passwordInput = etPassword.text.toString()

            if (sanitizedName.isNotEmpty() && passwordInput.isNotEmpty()) {
                if (sanitizedName != rawInput) {
                    Toast.makeText(this, "Special characters were removed", Toast.LENGTH_SHORT).show()
                }

                // Call the /api/login endpoint in a coroutine
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val request = com.example.warehouselocationscanner.network.LoginRequest(
                            username = sanitizedName,
                            password = passwordInput
                        )
                        val apiService = com.example.warehouselocationscanner.network.RetrofitClient.getApiService(this@LoginActivity)

                        // Dynamically route this specific request to the main Flask auth server using BuildConfig.AUTH_SERVER_IP
                        // (sourced from SERVER_IP2 in local.properties), never hardcoding IP addresses per developer security guidelines.
                        val authUrl = "http://${BuildConfig.AUTH_SERVER_IP}:5000/api/login"
                        val response = apiService.login(authUrl, request)

                        if (response.isSuccessful && response.body() != null) {
                            val body = response.body()!!
                            val token = body.token

                            // Save the token and role using SharedPrefsManager for session persistence and admin checks.
                            // resolvedRole() checks nested user.role, top-level role/roles/is_admin, and JWT claims.
                            val sharedPrefsManager = com.example.warehouselocationscanner.utils.SharedPrefsManager(this@LoginActivity)
                            val resolvedRole = body.resolvedRole()
                            android.util.Log.d("LoginActivity", "Login succeeded for $sanitizedName; resolvedRole=$resolvedRole")
                            sharedPrefsManager.saveToken(token)
                            sharedPrefsManager.saveUserRole(resolvedRole)

                            withContext(Dispatchers.Main) {
                                val intent = Intent(this@LoginActivity, MainActivity::class.java)
                                intent.putExtra("USER_SIGNATURE", sanitizedName)
                                startActivity(intent)
                                finish()
                            }
                        } else {
                            val friendlyMessage = ErrorMessageHelper.getFriendlyApiErrorMessage(response, isLoginRequest = true)
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@LoginActivity, friendlyMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    } catch (e: Exception) {
                        val friendlyMessage = ErrorMessageHelper.getFriendlyNetworkErrorMessage(e)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@LoginActivity, friendlyMessage, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else {
                Toast.makeText(this, "Please enter both ID and Password", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
