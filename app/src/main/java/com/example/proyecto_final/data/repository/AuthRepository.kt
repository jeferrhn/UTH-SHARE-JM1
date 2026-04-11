package com.example.proyecto_final.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.proyecto_final.data.model.UserModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AuthRepository {
    companion object {
        private val auth: FirebaseAuth = FirebaseAuth.getInstance()
        private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
        private var currentUser: UserModel? = null
        private var userListener: ListenerRegistration? = null
        private val TAG = "AuthRepository"

        fun initializeCurrentUser(onComplete: (Boolean, String?) -> Unit = { _, _ -> }) {
            val firebaseUser = auth.currentUser
            
            if (firebaseUser == null) {
                onComplete(false, "No hay sesión activa")
                return
            }

            // Remove existing listener before creating a new one to avoid duplicates or stale data
            userListener?.remove()

            userListener = db.collection("users").document(firebaseUser.uid)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        onComplete(false, e.message)
                        return@addSnapshotListener
                    }

                    if (snapshot != null && snapshot.exists()) {
                        val user = snapshot.toObject(UserModel::class.java)
                        
                        // VALIDACIÓN CRÍTICA: Si el usuario tiene un groupId, verificar si el grupo realmente existe
                        if (user?.groupId != null) {
                            db.collection("groups").document(user.groupId!!).get()
                                .addOnSuccessListener { groupDoc ->
                                    if (!groupDoc.exists()) {
                                        // El grupo ya no existe, limpiar la referencia en el perfil del usuario
                                        db.collection("users").document(firebaseUser.uid)
                                            .update("groupId", null)
                                            .addOnSuccessListener {
                                                Log.d(TAG, "Grupo inexistente detectado. Se ha limpiado el groupId del usuario.")
                                                currentUser = user.copy(groupId = null)
                                                // Informamos específicamente que el grupo fue eliminado
                                                onComplete(true, "GRUPO_ELIMINADO")
                                            }
                                    } else {
                                        currentUser = user
                                        onComplete(true, null)
                                    }
                                }
                                .addOnFailureListener {
                                    currentUser = user
                                    onComplete(true, null)
                                }
                        } else {
                            currentUser = user
                            onComplete(true, null)
                        }
                    } else {
                        onComplete(false, "Perfil no encontrado")
                    }
                }
        }

        fun getCareers(onResult: (List<String>) -> Unit) {
            db.collection("careers").orderBy("name").get()
                .addOnSuccessListener { result ->
                    val careersList = result.mapNotNull { it.getString("name") }
                    onResult(careersList)
                }
                .addOnFailureListener { onResult(emptyList()) }
        }

        fun registerUserWithDetails(
            nombre: String, 
            correo: String, 
            clave: String,
            carrera: String,
            fechaNac: String,
            onResult: (Boolean, String) -> Unit
        ) {
            auth.createUserWithEmailAndPassword(correo, clave)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val userId = auth.currentUser?.uid ?: ""
                        val newUser = UserModel(
                            id = userId,
                            name = nombre,
                            email = correo,
                            role = "STUDENT",
                            career = carrera,
                            birthDate = fechaNac
                        )
                        
                        db.collection("users").document(userId).set(newUser)
                            .addOnSuccessListener { onResult(true, "Registro exitoso") }
                            .addOnFailureListener { onResult(false, "Error al guardar perfil") }
                    } else {
                        onResult(false, task.exception?.localizedMessage ?: "Error desconocido")
                    }
                }
        }

        fun login(email: String, pass: String, onResult: (Boolean, String) -> Unit) {
            auth.signInWithEmailAndPassword(email, pass)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        initializeCurrentUser { success, error ->
                            onResult(success, if (success) "¡Bienvenido!" else error ?: "Error")
                        }
                    } else {
                        onResult(false, "Credenciales incorrectas")
                    }
                }
        }

        fun firebaseAuthWithGoogle(idToken: String, onResult: (Boolean, String) -> Unit) {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            auth.signInWithCredential(credential)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        initializeCurrentUser { success, _ ->
                            if (success) {
                                onResult(true, "Bienvenido")
                            } else {
                                val firebaseUser = auth.currentUser
                                val newUser = UserModel(
                                    id = firebaseUser?.uid ?: "",
                                    name = firebaseUser?.displayName ?: "Usuario Google",
                                    email = firebaseUser?.email ?: "",
                                    role = "STUDENT"
                                )
                                db.collection("users").document(newUser.id).set(newUser)
                                    .addOnSuccessListener {
                                        currentUser = newUser
                                        onResult(true, "Perfil creado")
                                    }
                            }
                        }
                    } else {
                        onResult(false, "Fallo con Google")
                    }
                }
        }

        fun getCurrentUser(): UserModel? = currentUser
        
        fun logout(context: Context) {
            userListener?.remove()
            userListener = null
            auth.signOut()
            currentUser = null

            val credentialManager = CredentialManager.create(context)
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.e(TAG, "Error al limpiar credenciales: ${e.message}")
                }
            }
        }
    }
}
