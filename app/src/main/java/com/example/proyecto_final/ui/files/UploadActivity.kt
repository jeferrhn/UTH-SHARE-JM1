package com.example.proyecto_final.ui.files

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.proyecto_final.data.model.FileModel
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.FilesRepository
import com.example.proyecto_final.databinding.ActivityUploadBinding
import java.text.SimpleDateFormat
import java.util.*

class UploadActivity : AppCompatActivity() {
    private lateinit var binding: ActivityUploadBinding
    private val filesRepository = FilesRepository()
    private var selectedFileUri: Uri? = null
    private var selectedFileName: String = ""

    private val selectFileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedFileUri = result.data?.data
            selectedFileUri?.let { uri ->
                // Obtener nombre real del archivo al seleccionar
                selectedFileName = getFileName(uri)
                binding.tvFileName.text = "Seleccionado: $selectedFileName"
                binding.btnUpload.isEnabled = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUploadBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSelectFile.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { 
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            selectFileLauncher.launch(Intent.createChooser(intent, "Seleccionar Archivo"))
        }

        binding.btnUpload.setOnClickListener {
            uploadFileToFirebase()
        }
    }

    private fun uploadFileToFirebase() {
        val uri = selectedFileUri ?: return
        val user = AuthRepository.getCurrentUser() ?: return
        
        if (user.groupId.isNullOrEmpty()) {
            Toast.makeText(this, "Debes unirte a un grupo para subir archivos", Toast.LENGTH_LONG).show()
            return
        }

        setLoading(true)

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        
        // Modelo con datos vinculados al usuario y grupo
        val fileModel = FileModel(
            id = UUID.randomUUID().toString(),
            fileName = selectedFileName,
            type = contentResolver.getType(uri) ?: "unknown",
            userId = user.id,
            uploadedBy = user.name,
            groupId = user.groupId ?: "",
            timestamp = timestamp
        )

        filesRepository.uploadFile(this, uri, fileModel) { success, errorMessage ->
            setLoading(false)
            if (success) {
                Toast.makeText(this, "¡Archivo compartido exitosamente!", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                binding.tvFileName.text = "Error: $errorMessage"
                Toast.makeText(this, "Fallo: $errorMessage", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnUpload.isEnabled = !isLoading
        binding.btnSelectFile.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        if (isLoading) {
            binding.tvFileName.text = "Subiendo archivo..."
        } else {
            binding.tvFileName.text = "Seleccionado: $selectedFileName"
        }
    }

    private fun getFileName(uri: Uri): String {
        var name = ""
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex != -1) {
                name = cursor.getString(nameIndex)
            }
        }
        return name.ifEmpty { uri.path?.substringAfterLast('/') ?: "archivo_uth" }
    }
}
