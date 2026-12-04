package com.example.mycleanwalk.ui.feed

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository
import kotlinx.coroutines.launch

class FeedViewModel(
    private val postRepository: PostRepository = PostRepository.getInstance(),
    private val authRepository: AuthRepository = AuthRepository.getInstance()
) : ViewModel() {

    val posts: LiveData<List<CleanWalkPost>> = postRepository.postsLiveData

    fun getCurrentUser(): User? = authRepository.getCurrentUser()

    fun toggleParticipation(postId: String) {
        val user = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            postRepository.toggleParticipation(postId, user.id)
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.logout()
            onComplete()
        }
    }
}
