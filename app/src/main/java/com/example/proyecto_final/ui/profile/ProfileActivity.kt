package com.example.proyecto_final.ui.profile

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.databinding.ActivityProfileBinding
import com.example.proyecto_final.ui.auth.LoginActivity

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private val DEFAULT_USER_ICON = android.R.drawable.ic_menu_report_image

    private val editProfileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            refreshData()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        refreshData()
    }

    private fun setupUI() {
        binding.apply {
            btnEditProfile.setOnClickListener {
                AuthRepository.getCurrentUser()?.let { user ->
                    val intent = Intent(this@ProfileActivity, EditProfileActivity::class.java)
                    editProfileLauncher.launch(intent)
                }
            }

            btnAdminPanel.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://mobil-application.com/"))
                startActivity(intent)
            }

            btnLogout.setOnClickListener { logout() }
        }
    }

    private fun refreshData() {
        // Carga inmediata desde caché
        displayUserData()
        
        // Sincronizar con servidor
        AuthRepository.initializeCurrentUser { success, _ ->
            if (success) {
                runOnUiThread { displayUserData() }
            } else {
                Toast.makeText(this, "Error de sincronización", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun displayUserData() {
        val user = AuthRepository.getCurrentUser() ?: return
        
        binding.apply {
            tvProfileName.text = user.name
            tvProfileEmail.text = user.email
            tvProfileCareer.text = user.career.ifEmpty { "No asignada" }
            tvProfilePhone.text = user.phone.ifEmpty { "No asignado" }
            
            btnAdminPanel.visibility = if (user.role == "ADMIN") View.VISIBLE else View.GONE

            if (!user.profileImageUrl.isNullOrEmpty() && user.profileImageUrl != "default") {
                Glide.with(this@ProfileActivity)
                    .load(user.profileImageUrl)
                    .circleCrop()
                    .placeholder(DEFAULT_USER_ICON)
                    .into(ivProfilePicture)
            } else {
                ivProfilePicture.setImageResource(DEFAULT_USER_ICON)
            }
        }
    }

    private fun logout() {
        AuthRepository.logout(this)
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
