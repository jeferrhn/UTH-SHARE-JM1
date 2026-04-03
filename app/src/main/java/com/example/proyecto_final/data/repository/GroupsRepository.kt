package com.example.proyecto_final.data.repository

import com.example.proyecto_final.data.model.GroupModel
import com.example.proyecto_final.data.model.UserModel
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object GroupsRepository {
    private val db = FirebaseFirestore.getInstance()

    fun getGroups(onResult: (List<GroupModel>?) -> Unit) {
        db.collection("groups").get()
            .addOnSuccessListener { result ->
                val groups = result.toObjects(GroupModel::class.java)
                onResult(groups)
            }
            .addOnFailureListener {
                onResult(null)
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

            if (user?.groupId != null) {
                throw Exception("Ya perteneces a un grupo. Debes salir de él primero.")
            }

            // Actualizar usuario con el nuevo groupId
            transaction.update(userRef, "groupId", groupId)
            
            // Incrementar contador de miembros del grupo
            transaction.update(groupRef, "membersCount", FieldValue.increment(1))
        }.addOnSuccessListener {
            onResult(true, "Te has unido al grupo con éxito")
        }.addOnFailureListener { e ->
            onResult(false, e.message ?: "Error al unirse al grupo")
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
}
