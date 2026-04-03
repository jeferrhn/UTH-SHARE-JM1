package com.example.proyecto_final.ui.groups

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.example.proyecto_final.data.model.GroupModel
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.GroupsRepository
import com.example.proyecto_final.databinding.ItemGroupBinding
import com.google.firebase.firestore.FirebaseFirestore

class GroupAdapter(
    private var groups: List<GroupModel>,
    private val onActionSuccess: () -> Unit
) : RecyclerView.Adapter<GroupAdapter.GroupViewHolder>() {

    private val db = FirebaseFirestore.getInstance()

    class GroupViewHolder(val binding: ItemGroupBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ItemGroupBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        val group = groups[position]
        val currentUser = AuthRepository.getCurrentUser()
        val context = holder.itemView.context

        holder.binding.apply {
            tvGroupName.text = group.name
            tvGroupDescription.text = group.description
            tvMemberCount.text = "${group.membersCount} miembros"

            // Ver integrantes
            btnViewMembers.setOnClickListener {
                showMembersDialog(group.id, group.name, context)
            }

            // Lógica Unirse / Salir
            if (currentUser?.groupId == group.id) {
                btnJoinGroup.text = "SALIR"
                btnJoinGroup.setBackgroundColor(Color.RED)
                btnJoinGroup.setOnClickListener {
                    btnJoinGroup.isEnabled = false // Evitar doble clic
                    GroupsRepository.leaveGroup(currentUser.id, group.id) { success ->
                        if (success) {
                            AuthRepository.initializeCurrentUser { _, _ -> onActionSuccess() }
                        } else {
                            btnJoinGroup.isEnabled = true
                            Toast.makeText(context, "Error al salir del grupo", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } else {
                btnJoinGroup.text = "UNIRSE"
                btnJoinGroup.setBackgroundColor(Color.parseColor("#1A237E"))
                btnJoinGroup.setOnClickListener {
                    if (currentUser?.groupId != null) {
                        Toast.makeText(context, "Ya estás en otro grupo. Sal primero.", Toast.LENGTH_SHORT).show()
                    } else if (currentUser != null) {
                        btnJoinGroup.isEnabled = false
                        GroupsRepository.joinGroup(currentUser.id, group.id) { success, message ->
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            if (success) {
                                AuthRepository.initializeCurrentUser { _, _ -> onActionSuccess() }
                            } else {
                                btnJoinGroup.isEnabled = true
                            }
                        }
                    }
                }
            }
        }
    }

    private fun showMembersDialog(groupId: String, groupName: String, context: android.content.Context) {
        val loadingDialog = AlertDialog.Builder(context)
            .setMessage("Cargando integrantes...")
            .setCancelable(false)
            .create()
        
        loadingDialog.show()

        // Consulta directa a Firestore
        db.collection("users")
            .whereEqualTo("groupId", groupId)
            .get()
            .addOnSuccessListener { querySnapshot ->
                loadingDialog.dismiss()
                val memberNames = querySnapshot.documents.mapNotNull { it.getString("name") }
                val membersListText = if (memberNames.isEmpty()) {
                    "Este grupo aún no tiene integrantes."
                } else {
                    memberNames.joinToString("\n• ", prefix = "• ")
                }

                AlertDialog.Builder(context)
                    .setTitle("Integrantes de $groupName")
                    .setMessage(membersListText)
                    .setPositiveButton("Entendido", null)
                    .show()
            }
            .addOnFailureListener {
                loadingDialog.dismiss()
                Toast.makeText(context, "Error al obtener la lista", Toast.LENGTH_SHORT).show()
            }
    }

    override fun getItemCount(): Int = groups.size

    fun updateGroups(newGroups: List<GroupModel>) {
        this.groups = newGroups
        notifyDataSetChanged()
    }
}
