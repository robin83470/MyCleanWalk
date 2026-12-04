package com.example.mycleanwalk.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository
import com.example.mycleanwalk.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepository.getInstance()
    private val postRepository = PostRepository.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            findNavController().navigate(R.id.action_profileFragment_to_loginFragment)
            return
        }

        binding.userEmailTextView.text = currentUser.email
        binding.nameEditText.setText(currentUser.name)
        binding.bioEditText.setText(currentUser.bio)

        postRepository.postsLiveData.observe(viewLifecycleOwner) { allPosts ->
            val organizedCount = allPosts.count { it.organizerId == currentUser.id }
            val joinedCount = allPosts.count { it.participantIds.contains(currentUser.id) }
            binding.organizedCountTextView.text = organizedCount.toString()
            binding.joinedCountTextView.text = joinedCount.toString()
        }

        binding.saveProfileButton.setOnClickListener {
            val newName = binding.nameEditText.text.toString().trim()
            val newBio = binding.bioEditText.text.toString().trim()

            viewLifecycleOwner.lifecycleScope.launch {
                when (val result = authRepository.updateProfile(newName, newBio)) {
                    is Resource.Success -> {
                        Toast.makeText(
                            requireContext(),
                            getString(R.string.profile_updated),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is Resource.Error -> {
                        Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                    }
                    Resource.Loading -> Unit
                }
            }
        }

        binding.logoutButton.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                authRepository.logout()
                findNavController().navigate(R.id.action_profileFragment_to_loginFragment)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
