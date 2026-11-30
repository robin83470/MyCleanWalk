package com.example.mycleanwalk.ui.feed

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository

class FeedViewModel(
    private val postRepository: PostRepository = PostRepository.getInstance(),
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    val posts: LiveData<List<CleanWalkPost>> = postRepository.postsLiveData

    fun getCurrentUser(): User? = authRepository.getCurrentUser()

    fun toggleParticipation(postId: String) {
        val user = authRepository.getCurrentUser() ?: return
        postRepository.toggleParticipation(postId, user.id)
    }

    fun logout() {
        authRepository.logout()
    }
}
