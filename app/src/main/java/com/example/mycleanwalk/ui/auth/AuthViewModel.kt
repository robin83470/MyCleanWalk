package com.example.mycleanwalk.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.repository.AuthRepository

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    private val _authState = MutableLiveData<Resource<User>?>()
    val authState: LiveData<Resource<User>?> = _authState

    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    init {
        _currentUser.value = authRepository.getCurrentUser()
    }

    fun login(email: String, pass: String) {
        _authState.value = Resource.Loading
        val result = authRepository.login(email, pass)
        _authState.value = result
        if (result is Resource.Success) {
            _currentUser.value = result.data
        }
    }

    fun register(name: String, email: String, pass: String) {
        _authState.value = Resource.Loading
        val result = authRepository.register(name, email, pass)
        _authState.value = result
        if (result is Resource.Success) {
            _currentUser.value = result.data
        }
    }

    fun logout() {
        authRepository.logout()
        _currentUser.value = null
        _authState.value = null
    }

    fun clearState() {
        _authState.value = null
    }
}
