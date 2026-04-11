package com.example.proyecto_final.data.repository

import android.util.Log
import com.example.proyecto_final.data.model.FileModel
import com.example.proyecto_final.data.model.GroupModel
import com.example.proyecto_final.data.model.UserModel
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage

object GroupsRepository {
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val TAG = "GroupsRepository"

    /** Obtiene los grupos una sola vez. */
    fun getGroups(onResult: (List<GroupModel>?) -> Unit) {
        db.collection("groups").get()
            .addOnSuccessListener { result ->
                val groups = result.documents.mapNotNull { doc ->
                    doc.toObject(GroupModel::class.java)?.copy(id = doc.id)
                }
                onResult(groups)
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    /** Escucha los grupos en tiempo real. */
    fun listenGroups(onResult: (List<GroupModel>?) -> Unit): ListenerRegistration {
        return db.collection("groups")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.e(TAG, "Error escuchando grupos: ${e.message}")
                    onResult(null)
                    return@addSnapshotListener
                }
                val groups = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(GroupModel::class.java)?.copy(id = doc.id)
                }
                onResult(groups)
            }
    }

    fun addGroup(group: GroupModel, onResult: (Boolean) -> Unit) {
        db.collection("groups").document(group.id).set(group)
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun joinGroup(userId: String, groupId: String, onResult: (Boolean, String) -> Unit) {
        val userRef = db.collection("users").document(userId)
        val groupRef = db.collection("groups").document(groupId)

        db.runTransaction { transaction ->
            val userSnapshot = transaction.get(userRef)
            val user = userSnapshot.toObject(UserModel::class.java)

            if (user?.groupId != null && user.groupId.isNotEmpty()) {
                throw Exception("YA PERTENECES A UN GRUPO. DEBES SALIR DE ÉL PRIMERO.")
            }

            transaction.update(userRef, "groupId", groupId)
            transaction.update(groupRef, "membersCount", FieldValue.increment(1))
        }.addOnSuccessListener {
            onResult(true, "TE HAS UNIDO AL GRUPO CON ÉXITO")
        }.addOnFailureListener { e ->
            onResult(false, e.message ?: "ERROR AL UNIRSE AL GRUPO")
        }
    }

    fun leaveGroup(userId: String, groupId: String, onResult: (Boolean) -> Unit) {
        val userRef = db.collection("users").document(userId)
        val groupRef = db.collection("groups").document(groupId)

        db.runTransaction { transaction ->
            transaction.update(userRef, "groupId", null)
            transaction.update(groupRef, "membersCount", FieldValue.increment(-1))
        }.addOnSuccessListener {
            onResult(true)
        }.addOnFailureListener {
            onResult(false)
        }
    }

    fun deleteGroup(groupId: String, onResult: (Boolean, String) -> Unit) {
        val batch = db.batch()

        db.collection("users").whereEqualTo("groupId", groupId).get()
            .addOnSuccessListener { userSnapshots ->
                for (doc in userSnapshots) {
                    batch.update(doc.reference, "groupId", null)
                }

                db.collection("files").whereEqualTo("groupId", groupId).get()
                    .addOnSuccessListener { fileSnapshots ->
                        val files = fileSnapshots.toObjects(FileModel::class.java)
                        
                        for (doc in fileSnapshots) {
                            batch.delete(doc.reference)
                        }

                        val groupRef = db.collection("groups").document(groupId)
                        batch.delete(groupRef)

                        batch.commit().addOnSuccessListener {
                            deleteFilesFromStorage(files)
                            onResult(true, "Grupo eliminado correctamente")
                        }.addOnFailureListener { e ->
                            onResult(false, "Error al eliminar grupo: ${e.message}")
                        }
                    }
                    .addOnFailureListener { e ->
                        onResult(false, "Error al obtener archivos: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, "Error al buscar miembros: ${e.message}")
            }
    }

    private fun deleteFilesFromStorage(files: List<FileModel>) {
        files.forEach { file ->
            if (file.fileUrl.isNotEmpty()) {
                try {
                    storage.getReferenceFromUrl(file.fileUrl).delete()
                        .addOnFailureListener { e ->
                            Log.e(TAG, "Error al borrar archivo físico ${file.fileName}: ${e.message}")
                        }
                } catch (e: Exception) {
                    Log.e(TAG, "URL de archivo inválida: ${file.fileUrl}")
                }
            }
        }
    }
}
