package com.example.proyecto_final.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.proyecto_final.data.model.GroupModel
import com.example.proyecto_final.data.repository.GroupsRepository

class GroupViewModel : ViewModel() {
    private val _groups = MutableLiveData<List<GroupModel>?>()
    val groups: LiveData<List<GroupModel>?> = _groups

    private val _operationStatus = MutableLiveData<Pair<Boolean, String>>()
    val operationStatus: LiveData<Pair<Boolean, String>> = _operationStatus

    fun fetchGroups() {
        GroupsRepository.getGroups { result ->
            _groups.postValue(result)
        }
    }

    fun deleteGroup(groupId: String) {
        GroupsRepository.deleteGroup(groupId) { success, message ->
            _operationStatus.postValue(Pair(success, message))
            if (success) {
                fetchGroups() // Refresh list after deletion
            }
        }
    }
}
