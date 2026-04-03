package com.example.proyecto_final.ui.groups

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.proyecto_final.data.model.GroupModel
import com.example.proyecto_final.data.repository.AuthRepository
import com.example.proyecto_final.data.repository.GroupsRepository
import com.example.proyecto_final.databinding.ActivityCreateGroupBinding
import java.util.UUID

class CreateGroupActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateGroupBinding
    private lateinit var adapter: GroupAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateGroupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Validar admin
        val currentUser = AuthRepository.getCurrentUser()
        if (currentUser?.role != "ADMIN") {
            binding.cardCreateGroup.visibility = View.GONE
        }

        setupRecyclerView()
        loadGroups()

        binding.btnCreateGroup.setOnClickListener {
            val groupName = binding.etGroupName.text.toString().trim()
            val description = binding.etGroupDescription.text.toString().trim()

            if (groupName.isEmpty() || description.isEmpty()) {
                Toast.makeText(this, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            createNewGroup(groupName, description)
        }
    }

    private fun createNewGroup(name: String, description: String) {
        binding.btnCreateGroup.isEnabled = false
        
        val newGroup = GroupModel(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            membersCount = 0
        )

        GroupsRepository.addGroup(newGroup) { success ->
            runOnUiThread {
                binding.btnCreateGroup.isEnabled = true
                if (success) {
                    Toast.makeText(this, "Grupo creado exitosamente", Toast.LENGTH_SHORT).show()
                    binding.etGroupName.text?.clear()
                    binding.etGroupDescription.text?.clear()
                    loadGroups() // Refrescar lista
                } else {
                    Toast.makeText(this, "Error al crear el grupo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadGroups() {
        GroupsRepository.getGroups { groups ->
            runOnUiThread {
                if (groups != null) {
                    adapter.updateGroups(groups)
                }
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = GroupAdapter(emptyList()) {
            loadGroups()
        }
        binding.rvGroups.layoutManager = LinearLayoutManager(this)
        binding.rvGroups.adapter = adapter
    }
}
