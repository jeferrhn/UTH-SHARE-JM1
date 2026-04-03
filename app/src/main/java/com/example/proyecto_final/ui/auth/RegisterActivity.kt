package com.example.proyecto_final.ui.auth

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import java.util.*

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupCareersSpinner()
        setupDatePicker()

        binding.btnRegister.setOnClickListener {
            registerManual()
        }

        binding.tvBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerManual() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val pass = binding.etPassword.text.toString().trim()
        val career = binding.spinnerCareer.selectedItem?.toString() ?: ""
        val birthDate = binding.etBirthDate.text.toString().trim()
        
        // Validar campos
        if (name.isEmpty()) {
            binding.etName.error = "Nombre requerido"
            return
        }
        if (email.isEmpty()) {
            binding.etEmail.error = "Correo requerido"
            return
        }
        if (pass.length < 6) {
            binding.etPassword.error = "Mínimo 6 caracteres"
            return
        }
        if (career.isEmpty() || career == "Cargando carreras...") {
            Toast.makeText(this, "Selecciona una carrera", Toast.LENGTH_SHORT).show()
            return
        }
        if (birthDate.isEmpty()) {
            Toast.makeText(this, "Selecciona tu fecha de nacimiento", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        // Registrar usuario
        AuthRepository.registerUserWithDetails(
            nombre = name,
            correo = email,
            clave = pass,
            carrera = career,
            fechaNac = birthDate,
            onResult = { success, message ->
                setLoading(false)
                if (success) {
                    Toast.makeText(this, "¡Registro exitoso! Inicia sesión", Toast.LENGTH_LONG).show()
                    AuthRepository.logout(this)
                    finish()
                } else {
                    Toast.makeText(this, "Error: $message", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun setupCareersSpinner() {
        val loadingAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf("Cargando carreras..."))
        binding.spinnerCareer.adapter = loadingAdapter

        AuthRepository.getCareers { careers ->
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, careers)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerCareer.adapter = adapter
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

    private fun setLoading(isLoading: Boolean) {
        binding.btnRegister.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}
