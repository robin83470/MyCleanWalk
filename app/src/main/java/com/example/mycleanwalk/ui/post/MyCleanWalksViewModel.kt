package com.example.mycleanwalk.ui.post

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.ViewModel
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository

class MyCleanWalksViewModel(
    private val postRepository: PostRepository = PostRepository.getInstance(),
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    private val organizerId = authRepository.getCurrentUser()?.id
    private val _posts = MediatorLiveData<List<CleanWalkPost>>()
    val posts: LiveData<List<CleanWalkPost>> = _posts

    init {
        _posts.addSource(postRepository.postsLiveData) { allPosts ->
            _posts.value = organizerId?.let(postRepository::getPostsForUser).orEmpty()
        }
    }

    fun getCurrentUserId(): String? = organizerId

    fun deletePost(postId: String): Resource<Unit> {
        val currentUser = authRepository.getCurrentUser()
            ?: return Resource.Error("Vous devez être connecté pour supprimer une Clean Walk.")
        return postRepository.deletePost(postId, currentUser)
    }

    fun cancelParticipation(postId: String): Resource<CleanWalkPost> {
        val currentUser = authRepository.getCurrentUser()
            ?: return Resource.Error("Vous devez être connecté pour annuler votre participation.")
        return postRepository.cancelParticipation(postId, currentUser.id)
    }
}
