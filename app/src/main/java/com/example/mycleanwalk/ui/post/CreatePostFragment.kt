package com.example.mycleanwalk.ui.post

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.databinding.FragmentCreatePostBinding

class CreatePostFragment : Fragment() {

    private var _binding: FragmentCreatePostBinding? = null
    private val binding get() = _binding!!

    private val postViewModel: PostViewModel by viewModels()
    private var editingPostId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreatePostBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        editingPostId = arguments?.getString("postId")
        editingPostId?.let { postId ->
            val post = postViewModel.getPostForEditing(postId)
            if (post == null) {
                Toast.makeText(requireContext(), getString(R.string.post_not_editable), Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
                return
            }
            binding.titleEditText.setText(post.title)
            binding.descriptionEditText.setText(post.description)
            binding.locationEditText.setText(post.locationName)
            binding.dateEditText.setText(post.date)
            binding.createTitleTextView.setText(R.string.edit_clean_walk)
            binding.publishButton.setText(R.string.save_changes)
        }

        binding.publishButton.setOnClickListener {
            val title = binding.titleEditText.text.toString().trim()
            val description = binding.descriptionEditText.text.toString().trim()
            val location = binding.locationEditText.text.toString().trim()
            val date = binding.dateEditText.text.toString().trim()

            val postId = editingPostId
            if (postId == null) {
                postViewModel.createCleanWalk(title, description, location, date)
            } else {
                postViewModel.updateCleanWalk(postId, title, description, location, date)
            }
        }

        postViewModel.createState.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.publishButton.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.publishButton.isEnabled = true
                    postViewModel.clearState()
                    val message = if (editingPostId == null) {
                        R.string.post_published
                    } else {
                        R.string.post_updated
                    }
                    Toast.makeText(requireContext(), getString(message), Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.publishButton.isEnabled = true
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
                null -> {
                    binding.progressBar.visibility = View.GONE
                    binding.publishButton.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
