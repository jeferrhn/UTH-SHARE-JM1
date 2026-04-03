package com.example.proyecto_final.ui.auth

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.proyecto_final.R
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.databinding.ActivityLoginBinding
import com.example.proyecto_final.ui.home.HomeActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private val TAG = "LoginActivity"
    
    private val LOGO_URL = "https://firebasestorage.googleapis.com/v0/b/jmartinez-a6f30.firebasestorage.app/o/uth.png?alt=media&token=113b676e-87b0-4d93-a552-295dda3c60fb"

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val notifGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] ?: false
        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, "Aviso: Activa las notificaciones en ajustes", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        checkAndRequestPermissions()
        
        // Verificar sesión activa al iniciar
        if (auth.currentUser != null) {
            AuthRepository.initializeCurrentUser { success, _ ->
                if (success) checkProfileCompletion() else setupUI()
            }
        } else {
            setupUI()
        }
    }

    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissions.add(Manifest.permission.CAMERA)
        
        // Permisos de almacenamiento según versión
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        
        val missing = permissions.filter { 
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED 
        }
        if (missing.isNotEmpty()) requestPermissionLauncher.launch(missing.toTypedArray())
    }

    private fun checkProfileCompletion() {
        val user = AuthRepository.getCurrentUser()
        if (user != null && user.isComplete()) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        } else {
            startActivity(Intent(this, CompleteProfileActivity::class.java))
            finish()
        }
    }

    private fun setupUI() {
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Glide.with(this).load(LOGO_URL).into(binding.ivLogo)

        binding.btnLogin.setOnClickListener { login() }
        binding.btnGoogle.setOnClickListener { signInWithGoogle() }
        binding.tvRegister.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
        binding.tvForgotPassword.setOnClickListener { startActivity(Intent(this, ForgotPasswordActivity::class.java)) }
    }

    private fun login() {
        val email = binding.etEmail.text.toString().trim()
        val pass = binding.etPassword.text.toString().trim()

        if (email.isEmpty()) {
            binding.etEmail.error = "Correo requerido"
            return
        }
        if (pass.isEmpty()) {
            binding.etPassword.error = "Contraseña requerida"
            return
        }

        setLoading(true)
        AuthRepository.login(email, pass) { success, msg ->
            setLoading(false)
            if (success) checkProfileCompletion() else Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    private fun signInWithGoogle() {
        setLoading(true)
        val credentialManager = CredentialManager.create(this)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(getString(R.string.default_web_client_id))
            .build()

        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

        lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(this@LoginActivity, request)
                handleGoogleSignIn(result)
            } catch (e: Exception) {
                setLoading(false)
                Log.e(TAG, "Error Google: ${e.message}")
                Toast.makeText(this@LoginActivity, "Fallo al iniciar sesión con Google", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleGoogleSignIn(result: androidx.credentials.GetCredentialResponse) {
        val credential = result.credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            AuthRepository.firebaseAuthWithGoogle(googleIdTokenCredential.idToken) { success, _ ->
                setLoading(false)
                if (success) checkProfileCompletion() else Toast.makeText(this, "Error de vinculación", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnLogin.isEnabled = !isLoading
        binding.btnGoogle.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}
