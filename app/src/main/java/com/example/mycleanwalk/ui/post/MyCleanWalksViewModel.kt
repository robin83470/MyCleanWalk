package com.example.mycleanwalk.ui.post

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository
import kotlinx.coroutines.launch

class MyCleanWalksViewModel(
    private val postRepository: PostRepository = PostRepository.getInstance(),
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    private val organizerId = authRepository.getCurrentUser()?.id
    private val _posts = MediatorLiveData<List<CleanWalkPost>>()
    val posts: LiveData<List<CleanWalkPost>> = _posts
    private val _operationResult = MutableLiveData<Resource<*>?>()
    val operationResult: LiveData<Resource<*>?> = _operationResult

    init {
        _posts.addSource(postRepository.postsLiveData) { allPosts ->
            _posts.value = allPosts.filter {
                organizerId != null &&
                    (it.organizerId == organizerId || organizerId in it.participantIds)
            }
        }
    }

    fun getCurrentUserId(): String? = organizerId

    fun deletePost(postId: String) {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _operationResult.value =
                Resource.Error("Vous devez être connecté pour supprimer une Clean Walk.")
            return
        }
        viewModelScope.launch {
            _operationResult.value = postRepository.deletePost(postId, currentUser)
        }
    }

    fun cancelParticipation(postId: String) {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _operationResult.value =
                Resource.Error("Vous devez être connecté pour annuler votre participation.")
            return
        }
        viewModelScope.launch {
            _operationResult.value = postRepository.cancelParticipation(postId, currentUser.id)
        }
    }

    fun clearOperationResult() {
        _operationResult.value = null
    }
}
