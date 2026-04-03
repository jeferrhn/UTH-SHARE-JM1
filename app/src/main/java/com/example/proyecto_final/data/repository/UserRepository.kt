package com.example.proyecto_final.data.repository

import android.net.Uri
import android.util.Log
import com.example.proyecto_final.data.model.UserModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage

class UserRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val TAG = "UserRepository"

    /** Sincroniza la lista de todos los usuarios registrados en tiempo real. */
    fun getAllUsers(onResult: (List<UserModel>?) -> Unit): ListenerRegistration {
        return db.collection("users").addSnapshotListener { snapshot, e ->
            if (e != null) {
                Log.e(TAG, "Error escuchando usuarios: ${e.message}")
                onResult(null)
                return@addSnapshotListener
            }
            val users = snapshot?.toObjects(UserModel::class.java)
            onResult(users)
        }
    }

    /** Actualiza o crea el perfil de un usuario en Firestore. */
    fun updateUserProfile(user: UserModel, onResult: (Boolean) -> Unit) {
        db.collection("users").document(user.id).set(user)
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error actualizando perfil: ${e.message}")
                onResult(false) 
            }
    }

    /** Sube una imagen de perfil a Storage y retorna su URL de descarga pública. */
    fun uploadProfileImage(userId: String, imageUri: Uri, onResult: (String?) -> Unit) {
        val storageRef = storage.reference.child("profile_images/$userId.jpg")
        
        Log.d(TAG, "Iniciando subida de imagen para: $userId")
        
        storageRef.putFile(imageUri)
            .continueWithTask { task ->
                if (!task.isSuccessful) {
                    task.exception?.let { throw it }
                }
                storageRef.downloadUrl
            }
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val downloadUri = task.result.toString()
                    Log.d(TAG, "Imagen subida exitosamente: $downloadUri")
                    onResult(downloadUri)
                } else {
                    Log.e(TAG, "Fallo crítico en subida: ${task.exception?.message}")
                    onResult(null)
                }
            }
    }
}
