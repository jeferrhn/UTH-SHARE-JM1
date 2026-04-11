package com.example.proyecto_final.ui.groups

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.GroupsRepository
import com.example.proyecto_final.databinding.ActivityCreateGroupBinding
import com.google.firebase.firestore.ListenerRegistration

class CreateGroupActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateGroupBinding
    private lateinit var adapter: GroupAdapter
    private var groupsListener: ListenerRegistration? = null
    private val LOGO_URL = "https://firebasestorage.googleapis.com/v0/b/jmartinez-a6f30.firebasestorage.app/o/uth.png?alt=media&token=113b676e-87b0-4d93-a552-295dda3c60fb"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateGroupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        loadLogo()
        
        // Inicializar usuario y luego escuchar cambios en grupos
        AuthRepository.initializeCurrentUser { success, _ ->
            runOnUiThread {
                if (success) {
                    startGroupsListener()
                } else {
                    Toast.makeText(this, "ERROR AL CARGAR PERFIL", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun loadLogo() {
        Glide.with(this).load(LOGO_URL).into(binding.ivGroupLogo)
    }

    /** Escucha en tiempo real para mantener la lista actualizada */
    private fun startGroupsListener() {
        groupsListener?.remove()
        groupsListener = GroupsRepository.listenGroups { groups ->
            runOnUiThread {
                if (groups != null) {
                    adapter.updateGroups(groups)
                } else {
                    Toast.makeText(this, "ERROR DE SINCRONIZACIÓN", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = GroupAdapter(emptyList()) {
            // Este callback se ejecuta cuando el usuario se une o sale de un grupo
            // Refrescamos los datos del usuario para actualizar los botones del adaptador
            AuthRepository.initializeCurrentUser { _, _ ->
                startGroupsListener() // Reiniciar listener para asegurar consistencia
            }
        }
        binding.rvGroups.layoutManager = LinearLayoutManager(this)
        binding.rvGroups.adapter = adapter
    }

    override fun onDestroy() {
        super.onDestroy()
        groupsListener?.remove()
    }
}
