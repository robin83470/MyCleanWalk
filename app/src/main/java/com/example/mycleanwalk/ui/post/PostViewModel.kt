package com.example.mycleanwalk.ui.post

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository
import kotlinx.coroutines.launch

class PostViewModel(
    private val postRepository: PostRepository = PostRepository.getInstance(),
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    private val _createState = MutableLiveData<Resource<CleanWalkPost>?>()
    val createState: LiveData<Resource<CleanWalkPost>?> = _createState

    fun createCleanWalk(
        title: String,
        description: String,
        locationName: String,
        date: String,
        latitude: Double?,
        longitude: Double?,
        imageUri: String?
    ) {
        val user = authRepository.getCurrentUser()
        if (user == null) {
            _createState.value = Resource.Error("Vous devez être connecté pour créer une Clean Walk.")
            return
        }
        _createState.value = Resource.Loading
        viewModelScope.launch {
            _createState.value = postRepository.createPost(
                title,
                description,
                locationName,
                date,
                user,
                latitude,
                longitude,
                imageUri
            )
        }
    }

    fun updateCleanWalk(
        postId: String,
        title: String,
        description: String,
        locationName: String,
        date: String,
        latitude: Double?,
        longitude: Double?,
        imageUri: String?
    ) {
        val user = authRepository.getCurrentUser()
        if (user == null) {
            _createState.value = Resource.Error("Vous devez être connecté pour modifier une Clean Walk.")
            return
        }
        _createState.value = Resource.Loading
        viewModelScope.launch {
            _createState.value = postRepository.updatePost(
                postId,
                title,
                description,
                locationName,
                date,
                user,
                latitude,
                longitude,
                imageUri
            )
        }
    }

    fun observePostForEditing(postId: String): LiveData<CleanWalkPost?> {
        val user = authRepository.getCurrentUser() ?: return MutableLiveData(null)
        return postRepository.observePostById(postId).map { post ->
            post?.takeIf { it.organizerId == user.id }
        }
    }

    fun observePost(postId: String): LiveData<CleanWalkPost?> =
        postRepository.observePostById(postId)

    fun toggleParticipation(postId: String) {
        val user = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            postRepository.toggleParticipation(postId, user.id)
        }
    }

    fun getCurrentUserId(): String? = authRepository.getCurrentUser()?.id

    fun clearState() {
        _createState.value = null
    }
}
