package com.example.proyecto_final.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.proyecto_final.data.model.FileModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage

class FilesRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val TAG = "FilesRepository"

    /** Sincroniza los archivos del grupo en tiempo real. */
    fun getFiles(groupId: String?, onResult: (List<FileModel>?) -> Unit): ListenerRegistration? {
        if (groupId.isNullOrEmpty()) {
            onResult(emptyList())
            return null
        }

        return db.collection("files")
            .whereEqualTo("groupId", groupId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e(TAG, "Error escuchando archivos: ${e.message}")
                    onResult(null)
                    return@addSnapshotListener
                }
                val files = snapshot?.toObjects(FileModel::class.java)
                onResult(files)
            }
    }

    /** Sube un archivo a Storage y guarda sus metadatos en Firestore. */
    fun uploadFile(context: Context, fileUri: Uri, fileModel: FileModel, onResult: (Boolean, String?) -> Unit) {
        // Usar ID existente o generar uno nuevo para el documento
        val documentId = fileModel.id.ifEmpty { db.collection("files").document().id }
        val fileName = getFileName(context, fileUri) ?: "file_${System.currentTimeMillis()}"
        val storageRef = storage.reference.child("uploads/${documentId}_$fileName")

        storageRef.putFile(fileUri)
            .continueWithTask { task ->
                if (!task.isSuccessful) task.exception?.let { throw it }
                storageRef.downloadUrl
            }
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val downloadUri = task.result
                    val finalFile = fileModel.copy(
                        id = documentId, 
                        fileUrl = downloadUri.toString(), 
                        fileName = fileName
                    )

                    db.collection("files").document(documentId).set(finalFile)
                        .addOnSuccessListener { onResult(true, null) }
                        .addOnFailureListener { e -> onResult(false, "Firestore Error: ${e.message}") }
                } else {
                    onResult(false, "Storage Error: ${task.exception?.message}")
                }
            }
    }

    /** Elimina el registro de la DB y el archivo físico de la nube. */
    fun deleteFile(fileId: String, fileUrl: String, onResult: (Boolean) -> Unit) {
        if (fileId.isEmpty()) {
            onResult(false)
            return
        }

        // 1. Borramos de Firestore primero para que la UI se actualice de inmediato
        db.collection("files").document(fileId).delete()
            .addOnSuccessListener {
                // 2. Intentamos borrar el archivo físico de Storage
                if (fileUrl.isNotEmpty()) {
                    try {
                        storage.getReferenceFromUrl(fileUrl).delete()
                            .addOnCompleteListener { 
                                // Devolvemos true porque lo principal (el registro) ya se borró
                                onResult(true) 
                            }
                    } catch (e: Exception) {
                        Log.e(TAG, "No se pudo borrar el archivo físico (URL inválida): ${e.message}")
                        onResult(true) 
                    }
                } else {
                    onResult(true)
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error al borrar documento: ${e.message}")
                onResult(false)
            }
    }

    /** Extrae el nombre real del archivo desde la URI. */
    private fun getFileName(context: Context, uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) result = it.getString(index)
                }
            }
        }
        return result ?: uri.path?.substringAfterLast('/')
    }
}
