package com.example.mycleanwalk.ui.feed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.databinding.FragmentMyCleanWalksBinding
import com.example.mycleanwalk.ui.post.MyCleanWalksViewModel

class MyCleanWalksFragment : Fragment() {

    private var _binding: FragmentMyCleanWalksBinding? = null
    private val binding get() = _binding!!

    private val myCleanWalksViewModel: MyCleanWalksViewModel by viewModels()
    private lateinit var postAdapter: PostAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyCleanWalksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        postAdapter = PostAdapter(
            currentUserId = myCleanWalksViewModel.getCurrentUserId(),
            onItemClick = { post ->
                findNavController().navigate(
                    R.id.action_myCleanWalksFragment_to_postDetailFragment,
                    Bundle().apply {
                        putString("postId", post.id)
                        putBoolean("readOnly", true)
                    }
                )
            },
            onJoinClick = { post ->
                when (val result = myCleanWalksViewModel.cancelParticipation(post.id)) {
                    is Resource.Success -> Toast.makeText(
                        requireContext(),
                        getString(R.string.attendance_cancelled),
                        Toast.LENGTH_SHORT
                    ).show()
                    is Resource.Error -> Toast.makeText(
                        requireContext(),
                        result.message,
                        Toast.LENGTH_SHORT
                    ).show()
                    Resource.Loading -> Unit
                }
            },
            isMyCleanWalksList = true,
            onEditClick = { post ->
                findNavController().navigate(
                    R.id.action_myCleanWalksFragment_to_createPostFragment,
                    Bundle().apply { putString("postId", post.id) }
                )
            },
            onDeleteClick = { post -> confirmDelete(post.id) }
        )
        binding.myPostsRecyclerView.adapter = postAdapter

        myCleanWalksViewModel.posts.observe(viewLifecycleOwner) { posts ->
            val isEmpty = posts.isEmpty()
            binding.emptyStateTextView.visibility = if (isEmpty) View.VISIBLE else View.GONE
            binding.myPostsRecyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
            postAdapter.submitList(posts)
        }
    }

    private fun confirmDelete(postId: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_clean_walk_title)
            .setMessage(R.string.delete_clean_walk_confirmation)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                when (val result = myCleanWalksViewModel.deletePost(postId)) {
                    is Resource.Success -> Toast.makeText(
                        requireContext(),
                        getString(R.string.post_deleted),
                        Toast.LENGTH_SHORT
                    ).show()
                    is Resource.Error -> Toast.makeText(
                        requireContext(),
                        result.message,
                        Toast.LENGTH_SHORT
                    ).show()
                    Resource.Loading -> Unit
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
