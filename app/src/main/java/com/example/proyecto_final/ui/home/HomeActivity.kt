package com.example.proyecto_final.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.proyecto_final.R
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.FilesRepository
import com.example.proyecto_final.databinding.ActivityHomeBinding
import com.example.proyecto_final.ui.auth.LoginActivity
import com.example.proyecto_final.ui.files.UploadActivity
import com.example.proyecto_final.ui.groups.CreateGroupActivity
import com.example.proyecto_final.ui.notifications.NotificationsActivity
import com.example.proyecto_final.ui.profile.ProfileActivity
import com.example.proyecto_final.ui.profile.SearchUserActivity
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.firestore.ListenerRegistration

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private lateinit var adapter: FileAdapter
    private val filesRepository = FilesRepository()
    private var filesListener: ListenerRegistration? = null
    private val LOGO_URL = "https://firebasestorage.googleapis.com/v0/b/jmartinez-a6f30.firebasestorage.app/o/uth.png?alt=media&token=113b676e-87b0-4d93-a552-295dda3c60fb"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupBottomNavigation()
        loadLogo()

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        binding.btnGoToGroups.setOnClickListener {
            startActivity(Intent(this, CreateGroupActivity::class.java))
        }

        FirebaseMessaging.getInstance().subscribeToTopic("all_users")
    }

    private fun loadLogo() {
        Glide.with(this).load(LOGO_URL).into(binding.ivHomeLogo)
    }

    override fun onStart() {
        super.onStart()
        
        AuthRepository.initializeCurrentUser { success, message ->
            runOnUiThread {
                if (success) {
                    if (message == "GRUPO_ELIMINADO") {
                        showGroupDeletedDialog()
                    }
                    updateUIBasedOnGroup()
                } else {
                    val cachedUser = AuthRepository.getCurrentUser()
                    if (cachedUser == null) {
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    }
                }
            }
        }
    }

    private fun showGroupDeletedDialog() {
        AlertDialog.Builder(this)
            .setTitle("GRUPO NO EXISTENTE")
            .setMessage("EL GRUPO AL QUE PERTENECÍAS HA SIDO ELIMINADO. POR FAVOR, ASÍGNATE A UN NUEVO GRUPO.")
            .setPositiveButton("VER GRUPOS") { _, _ ->
                startActivity(Intent(this, CreateGroupActivity::class.java))
            }
            .setCancelable(false)
            .show()
    }

    private fun updateUIBasedOnGroup() {
        val user = AuthRepository.getCurrentUser()
        val hasGroup = !user?.groupId.isNullOrEmpty()
        
        binding.apply {
            bottomNavigation.menu.findItem(R.id.nav_upload).isVisible = hasGroup

            if (hasGroup) {
                rvFeed.visibility = View.VISIBLE
                layoutNoGroup.visibility = View.GONE
                startFilesListener(user?.groupId)
            } else {
                rvFeed.visibility = View.GONE
                layoutNoGroup.visibility = View.VISIBLE
                adapter.updateFiles(emptyList())
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = FileAdapter(emptyList())
        binding.rvFeed.layoutManager = LinearLayoutManager(this)
        binding.rvFeed.adapter = adapter
    }

    private fun startFilesListener(groupId: String?) {
        filesListener?.remove()
        filesListener = filesRepository.getFiles(groupId) { files ->
            runOnUiThread { 
                if (files != null) adapter.updateFiles(files) 
            }
        }
    }

    override fun onStop() {
        super.onStop()
        filesListener?.remove()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {

                    if (this !is HomeActivity) {
                        startActivity(Intent(this, HomeActivity::class.java))
                    }
                    true
                }
                R.id.nav_search -> { 
                    startActivity(Intent(this, SearchUserActivity::class.java))
                    false 
                }
                R.id.nav_upload -> { 
                    startActivity(Intent(this, UploadActivity::class.java))
                    false 
                }
                R.id.nav_groups -> { 
                    startActivity(Intent(this, CreateGroupActivity::class.java))
                    false 
                }
                R.id.nav_profile -> { 
                    startActivity(Intent(this, ProfileActivity::class.java))
                    false 
                }
                else -> false
            }
        }
        binding.bottomNavigation.selectedItemId = R.id.nav_home
    }
}
