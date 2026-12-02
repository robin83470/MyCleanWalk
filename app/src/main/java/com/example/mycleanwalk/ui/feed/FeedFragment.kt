package com.example.mycleanwalk.ui.feed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.databinding.FragmentFeedBinding

class FeedFragment : Fragment() {

    private var _binding: FragmentFeedBinding? = null
    private val binding get() = _binding!!

    private val feedViewModel: FeedViewModel by viewModels()
    private lateinit var postAdapter: PostAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFeedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = feedViewModel.getCurrentUser()
        if (currentUser != null) {
            binding.welcomeTextView.text = getString(R.string.welcome_user, currentUser.name)
        } else {
            binding.welcomeTextView.text = getString(R.string.welcome_default)
        }

        postAdapter = PostAdapter(
            currentUserId = currentUser?.id,
            onItemClick = { post ->
                val bundle = bundleOf("postId" to post.id)
                findNavController().navigate(R.id.action_feedFragment_to_postDetailFragment, bundle)
            },
            onJoinClick = { post ->
                feedViewModel.toggleParticipation(post.id)
            }
        )

        binding.postsRecyclerView.adapter = postAdapter

        feedViewModel.posts.observe(viewLifecycleOwner) { posts ->
            if (posts.isNullOrEmpty()) {
                binding.emptyStateTextView.visibility = View.VISIBLE
                binding.postsRecyclerView.visibility = View.GONE
            } else {
                binding.emptyStateTextView.visibility = View.GONE
                binding.postsRecyclerView.visibility = View.VISIBLE
                postAdapter.submitList(posts)
            }
        }

        binding.createPostFab.setOnClickListener {
            findNavController().navigate(R.id.action_feedFragment_to_createPostFragment)
        }

        binding.myCleanWalksButton.setOnClickListener {
            findNavController().navigate(R.id.action_feedFragment_to_myCleanWalksFragment)
        }

        binding.logoutImageView.setOnClickListener {
            feedViewModel.logout()
            findNavController().navigate(R.id.action_feedFragment_to_loginFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
