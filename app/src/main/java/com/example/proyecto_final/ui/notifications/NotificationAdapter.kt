package com.example.proyecto_final.ui.notifications

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proyecto_final.data.model.NotificationModel
import com.example.proyecto_final.databinding.ItemNotificationBinding

class NotificationAdapter(private var notifications: List<NotificationModel> = emptyList()) :
    RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val notification = notifications[position]
        
        holder.binding.apply {
            tvNotifTitle.text = notification.title
            tvNotifMessage.text = notification.message
            tvNotifTime.text = notification.timestamp

            // Cargar imagen si existe
            if (!notification.imageUrl.isNullOrEmpty()) {
                ivNotifImage.visibility = View.VISIBLE
                Glide.with(root.context)
                    .load(notification.imageUrl)
                    .centerCrop()
                    .into(ivNotifImage)
            } else {
                ivNotifImage.visibility = View.GONE
            }
        }
    }

    override fun getItemCount() = notifications.size

    fun updateList(newList: List<NotificationModel>) {
        val diffResult = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = notifications.size
            override fun getNewListSize() = newList.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) = 
                notifications[oldPos].id == newList[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int) = 
                notifications[oldPos] == newList[newPos]
        })
        
        notifications = newList
        diffResult.dispatchUpdatesTo(this)
    }
}
