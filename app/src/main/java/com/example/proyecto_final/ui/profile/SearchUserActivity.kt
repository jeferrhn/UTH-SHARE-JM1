package com.example.proyecto_final.ui.profile

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.proyecto_final.data.model.UserModel
import com.example.proyecto_final.data.repository.GroupsRepository
import com.example.proyecto_final.data.repository.UserRepository
import com.example.proyecto_final.databinding.ActivitySearchUserBinding
import com.google.firebase.firestore.ListenerRegistration

class SearchUserActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySearchUserBinding
    private lateinit var adapter: UserAdapter
    private var allUsers: List<UserModel> = emptyList()
    private var groupMap: Map<String, String> = emptyMap()
    private var userListener: ListenerRegistration? = null
    private val userRepository = UserRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupSearchView()
        loadInitialData()
    }

    private fun setupRecyclerView() {
        adapter = UserAdapter(emptyList(), emptyMap()) { user ->
            showGroupSelectionDialog(user)
        }
        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = adapter
    }

    private fun loadInitialData() {
        // Cargar grupos para el mapa de nombres
        GroupsRepository.getGroups { groups ->
            if (groups != null) {
                groupMap = groups.associate { it.id to it.name }
            }
            startUserListener()
        }
    }

    private fun startUserListener() {
        userListener?.remove()
        userListener = userRepository.getAllUsers { users ->
            runOnUiThread {
                if (users != null) {
                    allUsers = users
                    filterUsers(binding.searchView.query?.toString())
                }
            }
        }
    }

    private fun showGroupSelectionDialog(user: UserModel) {
        GroupsRepository.getGroups { groups ->
            runOnUiThread {
                if (!groups.isNullOrEmpty()) {
                    val names = groups.map { it.name }.toTypedArray()
                    AlertDialog.Builder(this)
                        .setTitle("Asignar a ${user.name}")
                        .setItems(names) { _, which ->
                            addUserToGroup(user, groups[which].id)
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                }
            }
        }
    }

    private fun addUserToGroup(user: UserModel, groupId: String) {
        GroupsRepository.joinGroup(user.id, groupId) { success, message ->
            runOnUiThread {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSearchView() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(q: String?): Boolean = false
            override fun onQueryTextChange(q: String?): Boolean {
                filterUsers(q)
                return true
            }
        })
    }

    private fun filterUsers(query: String?) {
        val filtered = if (query.isNullOrBlank()) allUsers 
                      else allUsers.filter { it.name.contains(query, true) }
        adapter.updateData(filtered, groupMap)
    }

    override fun onDestroy() {
        super.onDestroy()
        userListener?.remove()
    }
}
