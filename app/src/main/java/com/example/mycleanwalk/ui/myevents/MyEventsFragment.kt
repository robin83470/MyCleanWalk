package com.example.mycleanwalk.ui.myevents

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.databinding.FragmentMyEventsBinding
import com.example.mycleanwalk.ui.feed.FeedViewModel
import com.example.mycleanwalk.ui.feed.PostAdapter

class MyEventsFragment : Fragment() {

    private var _binding: FragmentMyEventsBinding? = null
    private val binding get() = _binding!!

    private val feedViewModel: FeedViewModel by viewModels()
    private lateinit var postAdapter: PostAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = feedViewModel.getCurrentUser()
        val userId = currentUser?.id

        postAdapter = PostAdapter(
            currentUserId = userId,
            onItemClick = { post ->
                val bundle = Bundle().apply { putString("postId", post.id) }
                findNavController().navigate(R.id.postDetailFragment, bundle)
            },
            onJoinClick = { post ->
                feedViewModel.toggleParticipation(post.id)
            }
        )

        binding.myEventsRecyclerView.adapter = postAdapter

        feedViewModel.posts.observe(viewLifecycleOwner) { posts ->
            val userEvents = if (userId != null) {
                posts.filter { it.organizerId == userId || it.participantIds.contains(userId) }
            } else {
                emptyList()
            }

            if (userEvents.isEmpty()) {
                binding.emptyStateTextView.visibility = View.VISIBLE
                binding.myEventsRecyclerView.visibility = View.GONE
            } else {
                binding.emptyStateTextView.visibility = View.GONE
                binding.myEventsRecyclerView.visibility = View.VISIBLE
                postAdapter.submitList(userEvents)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
