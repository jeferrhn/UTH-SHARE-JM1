package com.example.proyecto_final.ui.auth

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.UserRepository
import com.example.proyecto_final.databinding.ActivityCompleteProfileBinding
import com.example.proyecto_final.ui.home.HomeActivity
import java.util.*

class CompleteProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCompleteProfileBinding
    private val userRepository = UserRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCompleteProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCareersSpinner()
        setupDatePicker()

        binding.btnSaveProfile.setOnClickListener {
            saveProfile()
        }
    }

    private fun setupCareersSpinner() {
        setLoading(true)
        AuthRepository.getCareers { careers ->
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, careers)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerCareer.adapter = adapter
            setLoading(false)
        }
    }

    private fun setupDatePicker() {
        binding.etBirthDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.YEAR, -18)
            
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            DatePickerDialog(this, { _, y, m, d ->
                // Formato: dd/MM/yyyy
                val date = String.format("%02d/%02d/%d", d, m + 1, y)
                binding.etBirthDate.setText(date)
            }, year, month, day).show()
        }
    }

    private fun saveProfile() {
        val phone = binding.etPhone.text.toString().trim()
        val birthDate = binding.etBirthDate.text.toString().trim()
        val career = binding.spinnerCareer.selectedItem?.toString() ?: ""

        // Validar campos
        if (phone.isEmpty()) {
            binding.etPhone.error = "Teléfono requerido"
            return
        }
        if (birthDate.isEmpty()) {
            Toast.makeText(this, "Selecciona tu fecha de nacimiento", Toast.LENGTH_SHORT).show()
            return
        }
        if (career.isEmpty()) {
            Toast.makeText(this, "Selecciona una carrera", Toast.LENGTH_SHORT).show()
            return
        }

        val user = AuthRepository.getCurrentUser()
        if (user != null) {
            setLoading(true)
            val updatedUser = user.copy(
                phone = phone,
                birthDate = birthDate,
                career = career
            )
            
            userRepository.updateUserProfile(updatedUser) { success ->
                if (success) {
                    // Actualizar sesión y entrar
                    AuthRepository.initializeCurrentUser { _, _ ->
                        setLoading(false)
                        navigateToHome()
                    }
                } else {
                    setLoading(false)
                    Toast.makeText(this, "Error al guardar el perfil", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnSaveProfile.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
