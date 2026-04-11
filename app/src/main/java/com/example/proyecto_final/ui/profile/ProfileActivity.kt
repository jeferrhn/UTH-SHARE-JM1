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
import com.example.proyecto_final.ui.groups.CreateGroupActivity

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    
    // Icono por defecto (Sistema)
    private val DEFAULT_ICON = android.R.drawable.ic_menu_report_image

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

    // Configuración UI
    private fun setupUI() {
        binding.apply {
            btnEditProfile.setOnClickListener {
                AuthRepository.getCurrentUser()?.let {
                    editProfileLauncher.launch(Intent(this@ProfileActivity, EditProfileActivity::class.java))
                }
            }

            btnAdminPanel.setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://mobil-application.com/")))
            }

            btnAssignGroup.setOnClickListener {
                startActivity(Intent(this@ProfileActivity, CreateGroupActivity::class.java))
            }

            btnLogout.setOnClickListener { logout() }
        }
    }

    // Recargar datos
    private fun refreshData() {
        displayUserData()
        
        AuthRepository.initializeCurrentUser { success, _ ->
            if (success) runOnUiThread { displayUserData() }
            else Toast.makeText(this, "Error de sincronización", Toast.LENGTH_SHORT).show()
        }
    }

    // Mostrar datos
    private fun displayUserData() {
        val user = AuthRepository.getCurrentUser() ?: return
        
        binding.apply {
            tvProfileName.text = user.name.uppercase()
            tvProfileEmail.text = user.email.uppercase()
            tvProfileCareer.text = user.career.ifEmpty { "NO ASIGNADA" }.uppercase()
            tvProfilePhone.text = user.phone.ifEmpty { "NO ASIGNADO" }.uppercase()
            
            btnAdminPanel.visibility = if (user.role == "ADMIN") View.VISIBLE else View.GONE
            
            // Mostrar botón de asignar grupo solo si no tiene uno
            btnAssignGroup.visibility = if (user.groupId.isNullOrEmpty()) View.VISIBLE else View.GONE

            // Carga de foto con fallback
            val photo = user.profileImageUrl.takeIf { !it.isNullOrBlank() && it != "default" }
            Glide.with(this@ProfileActivity)
                .load(photo ?: DEFAULT_ICON)
                .circleCrop()
                .placeholder(DEFAULT_ICON)
                .into(ivProfilePicture)
        }
    }

    // Cerrar sesión
    private fun logout() {
        AuthRepository.logout(this)
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
