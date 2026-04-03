package com.example.proyecto_final.ui.profile

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.UserRepository
import com.example.proyecto_final.databinding.ActivityEditProfileBinding
import java.util.*

class EditProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditProfileBinding
    private val userRepository = UserRepository()
    private var selectedImageUri: Uri? = null
    
    // Icono de usuario por defecto (Android System)
    private val DEFAULT_USER_ICON = android.R.drawable.ic_menu_report_image

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            Glide.with(this).load(selectedImageUri).circleCrop().into(binding.ivEditProfilePicture)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadCurrentData()

        binding.apply {
            btnChangePhoto.setOnClickListener {
                pickImageLauncher.launch(Intent(Intent.ACTION_PICK).apply { type = "image/*" })
            }
            etEditBirthDate.setOnClickListener { showDatePicker() }
            btnSaveEditedProfile.setOnClickListener { saveChanges() }
            btnCancelEdit.setOnClickListener { finish() }
        }
    }

    private fun loadCurrentData() {
        val user = AuthRepository.getCurrentUser() ?: return
        binding.apply {
            etEditPersonalEmail.setText(user.email)
            etEditMajor.setText(user.career)
            etEditPhoneNumber.setText(user.phone)
            etEditBirthDate.setText(user.birthDate)

            if (!user.profileImageUrl.isNullOrEmpty() && user.profileImageUrl != "default") {
                Glide.with(this@EditProfileActivity)
                    .load(user.profileImageUrl)
                    .circleCrop()
                    .placeholder(DEFAULT_USER_ICON)
                    .into(ivEditProfilePicture)
            } else {
                ivEditProfilePicture.setImageResource(DEFAULT_USER_ICON)
            }
        }
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            binding.etEditBirthDate.setText("$d/${m + 1}/$y")
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun saveChanges() {
        val user = AuthRepository.getCurrentUser() ?: return
        setLoading(true)

        val updatedData = user.copy(
            email = binding.etEditPersonalEmail.text.toString().trim(),
            career = binding.etEditMajor.text.toString().trim(),
            phone = binding.etEditPhoneNumber.text.toString().trim(),
            birthDate = binding.etEditBirthDate.text.toString().trim()
        )

        if (selectedImageUri != null) {
            userRepository.uploadProfileImage(user.id, selectedImageUri!!) { url ->
                if (url != null) updateFirestore(updatedData.copy(profileImageUrl = url))
                else {
                    setLoading(false)
                    Toast.makeText(this, "Error al subir imagen", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            updateFirestore(updatedData)
        }
    }

    private fun updateFirestore(user: com.example.proyecto_final.data.model.UserModel) {
        userRepository.updateUserProfile(user) { success ->
            if (success) {
                AuthRepository.initializeCurrentUser { _, _ ->
                    setLoading(false)
                    Toast.makeText(this, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                    setResult(Activity.RESULT_OK)
                    finish()
                }
            } else {
                setLoading(false)
                Toast.makeText(this, "Error al actualizar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.apply {
            btnSaveEditedProfile.isEnabled = !isLoading
            btnCancelEdit.isEnabled = !isLoading
            btnChangePhoto.isEnabled = !isLoading
            loadingOverlay.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }
}
