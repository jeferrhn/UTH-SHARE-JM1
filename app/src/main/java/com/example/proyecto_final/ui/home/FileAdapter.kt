package com.example.proyecto_final.ui.home

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proyecto_final.data.model.FileModel
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.FilesRepository
import com.example.proyecto_final.databinding.ItemFileBinding

class FileAdapter(
    private var files: List<FileModel>,
    private val onDeleteSuccess: () -> Unit = {}
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    private val filesRepository = FilesRepository()

    class FileViewHolder(val binding: ItemFileBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val binding = ItemFileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FileViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val file = files[position]
        val context = holder.itemView.context
        val currentUser = AuthRepository.getCurrentUser()

        holder.binding.apply {
            tvFileName.text = file.fileName
            tvFileUploadInfo.text = "Subido por: ${file.uploadedBy}"
            
            val type = file.type.lowercase()
            when {
                type.contains("image") -> {
                    Glide.with(context)
                        .load(file.fileUrl)
                        .centerCrop()
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(ivFileType)
                }
                type.contains("video") -> ivFileType.setImageResource(android.R.drawable.ic_media_play)
                type.contains("pdf") -> ivFileType.setImageResource(android.R.drawable.ic_menu_edit)
                else -> ivFileType.setImageResource(android.R.drawable.ic_menu_help)
            }

            btnDownloadFile.setOnClickListener {
                downloadFile(context, file.fileUrl, file.fileName, file.type)
            }

            // Permisos de borrado
            val isOwner = currentUser?.id == file.userId
            val isAdmin = currentUser?.role == "ADMIN"

            if (isAdmin || isOwner) {
                btnDeleteFile.visibility = View.VISIBLE
                btnDeleteFile.setOnClickListener {
                    btnDeleteFile.isEnabled = false
                    filesRepository.deleteFile(file.id, file.fileUrl) { success ->
                        if (success) {
                            Toast.makeText(context, "Archivo eliminado", Toast.LENGTH_SHORT).show()
                            onDeleteSuccess()
                        } else {
                            btnDeleteFile.isEnabled = true
                            Toast.makeText(context, "Error al eliminar", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } else {
                btnDeleteFile.visibility = View.GONE
            }
        }
    }

    private fun downloadFile(context: Context, url: String, fileName: String, mimeType: String) {
        try {
            val downloadUri = Uri.parse(url)
            var cleanName = fileName.replace(Regex("[^a-zA-Z0-9.-]"), "_")
            
            if (!cleanName.contains(".")) {
                cleanName += when {
                    mimeType.contains("image", true) -> ".jpg"
                    mimeType.contains("video", true) -> ".mp4"
                    mimeType.contains("pdf", true) -> ".pdf"
                    else -> ""
                }
            }

            val request = DownloadManager.Request(downloadUri)
                .setTitle(cleanName)
                .setDescription("Descargando de UTH Share...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, cleanName)

            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadManager.enqueue(request)
            
            Toast.makeText(context, "Descarga iniciada", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Error al descargar", Toast.LENGTH_SHORT).show()
        }
    }

    override fun getItemCount(): Int = files.size

    fun updateFiles(newFiles: List<FileModel>) {
        this.files = newFiles
        notifyDataSetChanged()
    }
}
