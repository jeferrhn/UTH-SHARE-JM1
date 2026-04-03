package com.example.proyecto_final.ui.profile

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proyecto_final.data.model.UserModel
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.databinding.ItemUserBinding

class UserAdapter(
    private var users: List<UserModel>,
    private var groupMap: Map<String, String> = emptyMap(),
    private val onAddClick: (UserModel) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    private val DEFAULT_USER_ICON = android.R.drawable.ic_menu_report_image

    class UserViewHolder(val binding: ItemUserBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = users[position]
        val currentUser = AuthRepository.getCurrentUser()
        
        holder.binding.apply {
            tvUserName.text = user.name
            
            // Foto
            val photo = if (!user.profileImageUrl.isNullOrEmpty() && user.profileImageUrl != "default") 
                user.profileImageUrl else null

            Glide.with(root.context)
                .load(photo)
                .circleCrop()
                .placeholder(DEFAULT_USER_ICON)
                .error(DEFAULT_USER_ICON)
                .into(ivUserAvatar)

            // Info grupo
            if (user.groupId.isNullOrEmpty()) {
                tvUserGroupStatus.text = "Sin grupo asignado"
                tvUserGroupStatus.setTextColor(Color.GRAY)
            } else {
                val groupName = groupMap[user.groupId] ?: "Grupo asignado"
                tvUserGroupStatus.text = "Asignado al grupo: $groupName"
                tvUserGroupStatus.setTextColor(Color.parseColor("#1A237E"))
            }

            // Validar admin
            val canAssign = currentUser?.role == "ADMIN" && user.groupId.isNullOrEmpty()
            btnAddFriend.visibility = if (canAssign) View.VISIBLE else View.GONE
            btnAddFriend.setOnClickListener { onAddClick(user) }
        }
    }

    override fun getItemCount(): Int = users.size

    fun updateData(newUsers: List<UserModel>, newGroupMap: Map<String, String>) {
        val diffResult = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = users.size
            override fun getNewListSize() = newUsers.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) = users[oldPos].id == newUsers[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int) = 
                users[oldPos] == newUsers[newPos] && groupMap == newGroupMap
        })
        this.users = newUsers
        this.groupMap = newGroupMap
        diffResult.dispatchUpdatesTo(this)
    }
}
