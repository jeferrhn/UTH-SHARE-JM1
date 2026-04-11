package com.example.proyecto_final.ui.groups

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.GroupsRepository
import com.example.proyecto_final.databinding.ActivityCreateGroupBinding
import com.google.firebase.firestore.ListenerRegistration

class CreateGroupActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateGroupBinding
    private lateinit var adapter: GroupAdapter
    private var groupsListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configurar vista
        binding = ActivityCreateGroupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        
        // Inicializar usuario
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

    /** Escucha en tiempo real */
    private fun startGroupsListener() {
        groupsListener?.remove()
        groupsListener = GroupsRepository.listenGroups { groups ->
            runOnUiThread {
                if (groups != null) {
                    adapter.updateGroups(groups)
                    if (groups.isEmpty()) {
                        Toast.makeText(this, "SIN GRUPOS DISPONIBLES", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "ERROR DE SINCRONIZACIÓN", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** Configurar lista */
    private fun setupRecyclerView() {
        adapter = GroupAdapter(emptyList()) {
            // Auto-actualización
        }
        binding.rvGroups.layoutManager = LinearLayoutManager(this)
        binding.rvGroups.adapter = adapter
        binding.rvGroups.isNestedScrollingEnabled = false
    }

    override fun onDestroy() {
        super.onDestroy()
        // Limpiar recursos
        groupsListener?.remove()
    }
}
